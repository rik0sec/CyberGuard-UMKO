<?php

namespace App\Services;

use App\Models\UserModel;
use App\Models\EmailVerificationModel;
use DateTimeImmutable;
use DateTimeZone;
use RuntimeException;

class RegistrationService
{
    private const ALLOWED_PRODI = [
        'Sistem Teknologi Informasi',
        'Informatika Medis',
        'Pendidikan Bahasa dan Sastra Indonesia',
        'Pendidikan Bahasa Inggris',
        'Pendidikan Matematika',
        'Pendidikan Guru Sekolah Dasar (PGSD)',
        'Pendidikan Jasmani',
        'Hukum',
        'Ilmu Komunikasi',
        'Agribisnis',
        'Agroteknologi',
        'Nutrisi dan Teknologi Pakan Ternak',
    ];

    private UserModel $users;
    private EmailVerificationModel $verifications;
    private OtpService $otp;
    private OtpEmailService $mailer;

    public function __construct()
    {
        $this->users = new UserModel();
        $this->verifications = new EmailVerificationModel();
        $this->otp = new OtpService();
        $this->mailer = new OtpEmailService();
    }

    private function now(): string
    {
        return (new DateTimeImmutable(
            'now',
            new DateTimeZone('Asia/Jakarta')
        ))->format('Y-m-d H:i:s');
    }

    private function deliverOtp(string $email, string $code): bool
    {
        try {
            return $this->mailer->sendOtp($email, $code);
        } catch (\Throwable $e) {
            // Jangan pernah mencatat OTP, email, atau kredensial SMTP ke log.
            log_message('error', 'CyberGuard OTP email delivery failed (' . get_class($e) . ').');

            return false;
        }
    }

    public function register(array $data): array
    {
        $nim = trim((string) ($data['nim'] ?? ''));
        $name = trim((string) ($data['nama_lengkap'] ?? ''));
        $email = strtolower(trim((string) ($data['email'] ?? '')));
        $password = (string) ($data['password'] ?? '');
        $program = trim((string) ($data['program_studi'] ?? ''));
        $semester = filter_var(
            $data['semester'] ?? null,
            FILTER_VALIDATE_INT
        );

        if (
            $nim === '' || $name === '' || $email === '' ||
            $password === '' || $program === '' || $semester === false
        ) {
            return ['success' => false, 'message' => 'Semua data wajib diisi dengan benar.'];
        }

        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            return ['success' => false, 'message' => 'Format email tidak valid.'];
        }

        if (strlen($password) < 8) {
            return ['success' => false, 'message' => 'Password minimal 8 karakter.'];
        }

        if (!in_array($program, self::ALLOWED_PRODI, true)) {
            return ['success' => false, 'message' => 'Program studi tidak termasuk program studi UMKO.'];
        }

        if ($semester < 1 || $semester > 14) {
            return ['success' => false, 'message' => 'Semester harus antara 1 sampai 14.'];
        }

        if (strlen($nim) > 20) {
            return ['success' => false, 'message' => 'NIM maksimal 20 karakter.'];
        }

        if (strlen($name) > 100) {
            return ['success' => false, 'message' => 'Nama lengkap maksimal 100 karakter.'];
        }

        if (strlen($email) > 100) {
            return ['success' => false, 'message' => 'Email maksimal 100 karakter.'];
        }

        if ($this->users->where('nim', $nim)->first()) {
            return ['success' => false, 'message' => 'NIM sudah terdaftar.'];
        }

        if ($this->users->where('email', $email)->first()) {
            return ['success' => false, 'message' => 'Email sudah terdaftar.'];
        }

        $now = $this->now();
        $code = $this->otp->generateCode();

        $db = db_connect();
        $db->transBegin();

        try {
            $this->users->insert([
                'nim' => $nim,
                'nama_lengkap' => $name,
                'email' => $email,
                'password_hash' => password_hash($password, PASSWORD_DEFAULT),
                'role' => 'mahasiswa',
                'status' => 'belum_terverifikasi',
                'program_studi' => $program,
                'semester' => $semester,
                'email_verified_at' => null,
                'created_at' => $now,
                'updated_at' => $now,
            ]);

            $userId = (int) $this->users->getInsertID();

            $this->verifications->insert([
                'user_id' => $userId,
                'kode_hash' => $this->otp->hashCode($code),
                'expires_at' => $this->otp->getExpiryDateTime(),
                'used_at' => null,
                'attempt_count' => 0,
                'last_sent_at' => $now,
                'created_at' => $now,
            ]);

            if ($db->transStatus() === false) {
                throw new RuntimeException('Gagal menyimpan data registrasi.');
            }

            $db->transCommit();
        } catch (\Throwable $e) {
            $db->transRollback();
            log_message('error', 'CyberGuard registration error: ' . $e->getMessage());

            return [
                'success' => false,
                'message' => 'Registrasi gagal diproses. Periksa kembali data dan koneksi database.',
            ];
        }

        if (!$this->deliverOtp($email, $code)) {
            // Izinkan pengguna meminta pengiriman ulang segera jika email gagal.
            $this->verifications
                ->where('user_id', $userId)
                ->where('used_at', null)
                ->set(['last_sent_at' => null])
                ->update();

            return [
                'success' => false,
                'message' => 'Akun tersimpan, tetapi email OTP gagal dikirim. Silakan coba kirim ulang OTP.',
                'email_pending' => true,
            ];
        }

        return [
            'success' => true,
            'message' => 'Registrasi berhasil. Kode OTP telah dikirim ke email Anda.',
            'email' => $email,
        ];
    }

    public function verify(string $email, string $code): array
    {
        $email = strtolower(trim($email));
        $code = trim($code);

        if (!filter_var($email, FILTER_VALIDATE_EMAIL) || !preg_match('/^\d{6}$/', $code)) {
            return ['success' => false, 'message' => 'Email atau kode OTP tidak valid.'];
        }

        $user = $this->users->where('email', $email)->first();

        if (!$user) {
            return ['success' => false, 'message' => 'Data verifikasi tidak ditemukan.'];
        }

        if ($user['status'] === 'aktif') {
            // OTP yang sudah terpakai tidak boleh dianggap valid kembali.
            return ['success' => false, 'message' => 'Email sudah terverifikasi. Silakan langsung masuk.'];
        }

        $verification = $this->verifications
            ->where('user_id', $user['id'])
            ->where('used_at', null)
            ->orderBy('id', 'DESC')
            ->first();

        if (!$verification) {
            return ['success' => false, 'message' => 'OTP tidak ditemukan. Silakan minta OTP baru.'];
        }

        if ($this->otp->isExpired($verification['expires_at'])) {
            return ['success' => false, 'message' => 'OTP sudah kedaluwarsa. Silakan kirim ulang OTP.'];
        }

        if ((int) $verification['attempt_count'] >= OtpService::MAX_ATTEMPTS) {
            return ['success' => false, 'message' => 'Batas percobaan OTP tercapai. Silakan kirim ulang OTP.'];
        }

        if (!$this->otp->verifyCode($code, $verification['kode_hash'])) {
            $this->verifications->update($verification['id'], [
                'attempt_count' => (int) $verification['attempt_count'] + 1,
            ]);

            return ['success' => false, 'message' => 'Kode OTP salah.'];
        }

        $now = $this->now();
        $db = db_connect();
        $db->transBegin();

        try {
            $this->verifications->update($verification['id'], [
                'used_at' => $now,
            ]);

            $this->users->update($user['id'], [
                'status' => 'aktif',
                'email_verified_at' => $now,
                'updated_at' => $now,
            ]);

            if ($db->transStatus() === false) {
                throw new RuntimeException('Gagal mengaktifkan akun.');
            }

            $db->transCommit();
        } catch (\Throwable $e) {
            $db->transRollback();
            log_message('error', 'CyberGuard OTP verification error: ' . $e->getMessage());

            return ['success' => false, 'message' => 'Verifikasi gagal diproses. Silakan coba lagi.'];
        }

        return ['success' => true, 'message' => 'Email berhasil diverifikasi. Akun Anda sudah aktif.'];
    }

    public function resend(string $email): array
    {
        $email = strtolower(trim($email));

        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            return ['success' => false, 'message' => 'Format email tidak valid.'];
        }

        $user = $this->users->where('email', $email)->first();

        if (!$user) {
            return ['success' => false, 'message' => 'Akun tidak ditemukan.'];
        }

        if ($user['status'] === 'aktif') {
            return ['success' => false, 'message' => 'Akun sudah terverifikasi.'];
        }

        $latest = $this->verifications
            ->where('user_id', $user['id'])
            ->where('used_at', null)
            ->orderBy('id', 'DESC')
            ->first();

        $now = $this->now();

        if ($latest && !empty($latest['last_sent_at'])) {
            $lastSent = new DateTimeImmutable(
                $latest['last_sent_at'],
                new DateTimeZone('Asia/Jakarta')
            );
            $elapsed = $now ? (new DateTimeImmutable($now, new DateTimeZone('Asia/Jakarta')))->getTimestamp() - $lastSent->getTimestamp() : 0;

            if ($elapsed < OtpService::RESEND_COOLDOWN_SECONDS) {
                $remaining = OtpService::RESEND_COOLDOWN_SECONDS - $elapsed;

                return [
                    'success' => false,
                    'message' => "Tunggu {$remaining} detik sebelum meminta OTP baru.",
                ];
            }
        }

        $code = $this->otp->generateCode();

        if ($latest) {
            $this->verifications->update($latest['id'], [
                'kode_hash' => $this->otp->hashCode($code),
                'expires_at' => $this->otp->getExpiryDateTime(),
                'attempt_count' => 0,
                'last_sent_at' => $now,
            ]);
        } else {
            $this->verifications->insert([
                'user_id' => $user['id'],
                'kode_hash' => $this->otp->hashCode($code),
                'expires_at' => $this->otp->getExpiryDateTime(),
                'used_at' => null,
                'attempt_count' => 0,
                'last_sent_at' => $now,
                'created_at' => $now,
            ]);
        }

        if (!$this->deliverOtp($email, $code)) {
            $this->verifications
                ->where('user_id', $user['id'])
                ->where('used_at', null)
                ->set(['last_sent_at' => null])
                ->update();

            return ['success' => false, 'message' => 'Email OTP gagal dikirim. Silakan coba lagi.'];
        }

        return ['success' => true, 'message' => 'OTP baru berhasil dikirim ke email Anda.'];
    }
}
