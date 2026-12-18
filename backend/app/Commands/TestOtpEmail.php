<?php

namespace App\Commands;

use App\Services\OtpService;
use App\Services\OtpEmailService;
use CodeIgniter\CLI\BaseCommand;
use CodeIgniter\CLI\CLI;

class TestOtpEmail extends BaseCommand
{
    protected $group = 'CyberGuard';
    protected $name = 'otp:test';
    protected $description = 'Menguji pengiriman email OTP CyberGuard UMKO.';

    public function run(array $params)
    {
        $recipient = trim($params[0] ?? '');

        if (!filter_var($recipient, FILTER_VALIDATE_EMAIL)) {
            CLI::error('Format email tujuan tidak valid.');
            CLI::write('Contoh: php spark otp:test nama@gmail.com');
            return;
        }

        $otpService = new OtpService();
        $emailService = new OtpEmailService();

        $code = $otpService->generateCode();

        CLI::write('Mengirim email OTP ke: ' . $recipient);

        $result = $emailService->sendOtp($recipient, $code);

        if ($result) {
            CLI::write('BERHASIL: Email OTP berhasil dikirim.', 'green');
            CLI::write('Silakan periksa inbox atau folder spam.');
            CLI::write('Kode OTP tidak ditampilkan di terminal.');
        } else {
            CLI::error('GAGAL: Email OTP tidak berhasil dikirim.');
            CLI::write('Periksa konfigurasi SMTP dan layanan email.');
        }
    }
}
