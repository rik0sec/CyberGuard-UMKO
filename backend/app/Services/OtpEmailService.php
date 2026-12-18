<?php

namespace App\Services;

use Config\Services;

class OtpEmailService
{
    public function sendOtp(
        string $recipient,
        string $code,
        string $purpose = 'verification'
    ): bool {
        $email = Services::email();
        $email->clear(true);

        $config = config('Email');

        $email->setFrom(
            $config->fromEmail,
            $config->fromName
        );

        $email->setTo($recipient);

        $safeCode = esc($code);

        if ($purpose === 'reset') {
            $subject = 'Kode Reset Password CyberGuard UMKO';
            $heading = 'Reset Password CyberGuard UMKO';
            $description = 'Gunakan kode berikut untuk melanjutkan proses reset password.';
            $warning = 'Jika Anda tidak meminta reset password, abaikan email ini.';
        } else {
            $subject = 'Kode Verifikasi CyberGuard UMKO';
            $heading = 'Verifikasi Email CyberGuard UMKO';
            $description = 'Gunakan kode berikut untuk memverifikasi akun Anda.';
            $warning = 'Jika Anda tidak merasa melakukan pendaftaran, abaikan email ini.';
        }

        $email->setSubject($subject);

        $message = "
            <div style='font-family: Arial, sans-serif; max-width: 520px; margin: auto;'>
                <h2>{$heading}</h2>
                <p>{$description}</p>

                <div style='font-size: 30px; font-weight: bold;
                    letter-spacing: 8px; padding: 20px;
                    background: #f1f5f9; text-align: center;'>
                    {$safeCode}
                </div>

                <p>Kode berlaku selama 5 menit.</p>
                <p>Jangan bagikan kode ini kepada siapa pun.</p>
                <p>{$warning}</p>

                <hr>
                <small>CyberGuard UMKO</small>
            </div>
        ";

        $email->setMessage($message);

        $result = $email->send(false);

        $email->clear(true);

        return $result;
    }
}
