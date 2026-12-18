<?php

namespace App\Services;

use App\Models\UserModel;
use App\Models\PasswordResetModel;
use App\Models\ApiTokenModel;
use DateTimeImmutable;
use DateTimeZone;
use RuntimeException;

class PasswordResetService
{
    private UserModel $users;
    private PasswordResetModel $resets;
    private ApiTokenModel $tokens;
    private OtpService $otp;
    private OtpEmailService $mailer;

    public function __construct()
    {
        $this->users = new UserModel();
        $this->resets = new PasswordResetModel();
        $this->tokens = new ApiTokenModel();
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

    /**
     * Tahap 1: Meminta OTP reset password.
     */
    public function forgotPassword(string $email): array
    {
        $email = strtolower(trim($email));

        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            return [
                'success' => false,
                'message' => 'Format email tidak valid.',
            ];
        }

        $user = $this->users
            ->where('email', $email)
            ->where('status', 'aktif')
            ->first();

        // Mencegah enumerasi akun.
        if (!$user) {
            return [
                'success' => true,
                'message' => 'Jika email terdaftar, instruksi reset password akan dikirim.',
            ];
        }

        $now = $this->now();

        $latest = $this->resets
            ->where('user_id', $user['id'])
            ->where('used_at', null)
            ->orderBy('id', 'DESC')
            ->first();

        // Cooldown berdasarkan pengiriman OTP terakhir.
        if ($latest) {
            $lastSent = $latest['last_sent_at'] ?? $latest['created_at'];

            $elapsed = (new DateTimeImmutable(
                $now,
                new DateTimeZone('Asia/Jakarta')
            ))->getTimestamp() - (new DateTimeImmutable(
                $lastSent,
                new DateTimeZone('Asia/Jakarta')
            ))->getTimestamp();

            if ($elapsed < OtpService::RESEND_COOLDOWN_SECONDS) {
                return [
                    'success' => false,
                    'message' => 'Tunggu ' .
                        (OtpService::RESEND_COOLDOWN_SECONDS - $elapsed) .
                        ' detik sebelum meminta OTP baru.',
                ];
            }
        }

        $db = db_connect();
        $db->transBegin();

        try {
            // Nonaktifkan OTP dan token reset yang masih aktif.
            $this->resets
                ->where('user_id', $user['id'])
                ->where('used_at', null)
                ->set(['used_at' => $now])
                ->update();

            $code = $this->otp->generateCode();

            $this->resets->insert([
                'user_id' => $user['id'],
                'token_hash' => 'OTP:' . $this->otp->hashCode($code),
                'expires_at' => $this->otp->getExpiryDateTime(),
                'used_at' => null,
                'attempt_count' => 0,
                'last_sent_at' => $now,
                'created_at' => $now,
            ]);

            $resetId = $this->resets->getInsertID();

            if (!$resetId) {
                throw new RuntimeException('Gagal menyimpan OTP reset.');
            }

            if (!$this->mailer->sendOtp($email, $code, 'reset')) {
                throw new RuntimeException('Gagal mengirim email OTP.');
            }

            $db->transCommit();

        } catch (\Throwable $e) {
            $db->transRollback();

            log_message(
                'error',
                'CyberGuard forgot password error: ' . $e->getMessage()
            );

            return [
                'success' => false,
                'message' => 'Permintaan reset password gagal diproses.',
            ];
        }

        return [
            'success' => true,
            'message' => 'Jika email terdaftar, instruksi reset password akan dikirim.',
        ];
    }

    /**
     * Tahap 2: Verifikasi OTP dan menghasilkan token reset.
     */
    public function verifyResetOtp(string $email, string $code): array
    {
        $email = strtolower(trim($email));
        $code = trim($code);

        if (
            !filter_var($email, FILTER_VALIDATE_EMAIL) ||
            !preg_match('/^\d{6}$/', $code)
        ) {
            return [
                'success' => false,
                'message' => 'Email atau kode OTP tidak valid.',
            ];
        }

        $user = $this->users
            ->where('email', $email)
            ->where('status', 'aktif')
            ->first();

        if (!$user) {
            return [
                'success' => false,
                'message' => 'OTP tidak valid atau sudah kedaluwarsa.',
            ];
        }

        $reset = $this->resets
            ->where('user_id', $user['id'])
            ->where('used_at', null)
            ->orderBy('id', 'DESC')
            ->first();

        if (!$reset || !str_starts_with($reset['token_hash'], 'OTP:')) {
            return [
                'success' => false,
                'message' => 'OTP tidak ditemukan atau sudah digunakan.',
            ];
        }

        if ($this->otp->isExpired($reset['expires_at'])) {
            return [
                'success' => false,
                'message' => 'OTP sudah kedaluwarsa. Silakan meminta OTP baru.',
            ];
        }

        $attempts = (int) ($reset['attempt_count'] ?? 0);

        if ($attempts >= OtpService::MAX_ATTEMPTS) {
            return [
                'success' => false,
                'message' => 'Batas percobaan OTP tercapai. Silakan meminta OTP baru.',
            ];
        }

        $storedHash = substr($reset['token_hash'], 4);

        if (!$this->otp->verifyCode($code, $storedHash)) {
            $this->resets->update($reset['id'], [
                'attempt_count' => $attempts + 1,
            ]);

            return [
                'success' => false,
                'message' => 'Kode OTP salah.',
            ];
        }

        // Membuat token reset acak 256-bit.
        $resetToken = bin2hex(random_bytes(32));

        $db = db_connect();
        $db->transBegin();

        try {
            $updated = $this->resets->update($reset['id'], [
                'token_hash' => hash('sha256', $resetToken),
                'expires_at' => (new DateTimeImmutable(
                    '+10 minutes',
                    new DateTimeZone('Asia/Jakarta')
                ))->format('Y-m-d H:i:s'),
            ]);

            if (!$updated || $db->transStatus() === false) {
                throw new RuntimeException('Gagal menyimpan token reset.');
            }

            $db->transCommit();

        } catch (\Throwable $e) {
            $db->transRollback();

            log_message(
                'error',
                'CyberGuard reset verification error: ' . $e->getMessage()
            );

            return [
                'success' => false,
                'message' => 'Verifikasi gagal diproses.',
            ];
        }

        return [
            'success' => true,
            'message' => 'OTP berhasil diverifikasi.',
            'reset_token' => $resetToken,
            'expires_in' => 600,
        ];
    }

    /**
     * Tahap 3: Mengubah password menggunakan token reset.
     */
    public function resetPassword(
        string $email,
        string $token,
        string $password,
        string $confirmation
    ): array {
        $email = strtolower(trim($email));

        if (
            !filter_var($email, FILTER_VALIDATE_EMAIL) ||
            !preg_match('/^[a-f0-9]{64}$/i', $token)
        ) {
            return [
                'success' => false,
                'message' => 'Data reset password tidak valid.',
            ];
        }

        if (strlen($password) < 8) {
            return [
                'success' => false,
                'message' => 'Password minimal 8 karakter.',
            ];
        }

        if ($password !== $confirmation) {
            return [
                'success' => false,
                'message' => 'Konfirmasi password tidak cocok.',
            ];
        }

        $user = $this->users
            ->where('email', $email)
            ->where('status', 'aktif')
            ->first();

        if (!$user) {
            return [
                'success' => false,
                'message' => 'Token reset tidak valid.',
            ];
        }

        $reset = $this->resets
            ->where('user_id', $user['id'])
            ->where('token_hash', hash('sha256', $token))
            ->where('used_at', null)
            ->orderBy('id', 'DESC')
            ->first();

        if (!$reset || $this->otp->isExpired($reset['expires_at'])) {
            return [
                'success' => false,
                'message' => 'Token reset tidak valid atau sudah kedaluwarsa.',
            ];
        }

        $db = db_connect();
        $now = $this->now();

        $db->transBegin();

        try {
            $updated = $this->users->update($user['id'], [
                'password_hash' => password_hash($password, PASSWORD_DEFAULT),
                'updated_at' => $now,
            ]);

            if (!$updated) {
                throw new RuntimeException('Gagal memperbarui password pengguna.');
            }

            $this->resets->update($reset['id'], [
                'used_at' => $now,
            ]);

            // Cabut seluruh token login yang masih aktif.
            $this->tokens
                ->where('user_id', $user['id'])
                ->where('revoked_at', null)
                ->set(['revoked_at' => $now])
                ->update();

            if ($db->transStatus() === false) {
                throw new RuntimeException('Gagal memperbarui password.');
            }

            $db->transCommit();

        } catch (\Throwable $e) {
            $db->transRollback();

            log_message(
                'error',
                'CyberGuard password reset error: ' . $e->getMessage()
            );

            return [
                'success' => false,
                'message' => 'Reset password gagal diproses.',
            ];
        }

        return [
            'success' => true,
            'message' => 'Password berhasil diperbarui. Silakan login kembali.',
        ];
    }
}
