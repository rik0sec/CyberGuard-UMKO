<?php

namespace App\Services;

use DateTimeImmutable;
use DateTimeZone;
use RuntimeException;

class OtpService
{
    public const OTP_LENGTH = 6;
    public const OTP_TTL_MINUTES = 5;
    public const MAX_ATTEMPTS = 5;
    public const RESEND_COOLDOWN_SECONDS = 60;

    /**
     * Membuat kode OTP numerik 6 digit.
     */
    public function generateCode(): string
    {
        return str_pad(
            (string) random_int(0, 999999),
            self::OTP_LENGTH,
            '0',
            STR_PAD_LEFT
        );
    }

    /**
     * Mengubah OTP menjadi hash sebelum disimpan ke database.
     */
    public function hashCode(string $code): string
    {
        $hash = password_hash($code, PASSWORD_DEFAULT);

        if ($hash === false) {
            throw new RuntimeException('Gagal membuat hash OTP.');
        }

        return $hash;
    }

    /**
     * Memeriksa OTP yang dimasukkan pengguna.
     */
    public function verifyCode(string $code, string $hash): bool
    {
        return password_verify($code, $hash);
    }

    /**
     * Menghasilkan waktu kedaluwarsa OTP.
     * Menggunakan zona waktu Asia/Jakarta.
     */
    public function getExpiryDateTime(): string
    {
        $now = new DateTimeImmutable(
            'now',
            new DateTimeZone('Asia/Jakarta')
        );

        return $now
            ->modify('+' . self::OTP_TTL_MINUTES . ' minutes')
            ->format('Y-m-d H:i:s');
    }

    /**
     * Memeriksa apakah OTP sudah kedaluwarsa.
     */
    public function isExpired(string $expiresAt): bool
    {
        $expiry = new DateTimeImmutable(
            $expiresAt,
            new DateTimeZone('Asia/Jakarta')
        );

        $now = new DateTimeImmutable(
            'now',
            new DateTimeZone('Asia/Jakarta')
        );

        return $now >= $expiry;
    }
}
