<?php

namespace App\Commands;

use CodeIgniter\CLI\BaseCommand;
use CodeIgniter\CLI\CLI;
use Config\Services;

class TestSmtp extends BaseCommand
{
    protected $group       = 'CyberGuard';
    protected $name        = 'email:test';
    protected $description = 'Menguji pengiriman email SMTP CyberGuard UMKO.';

    public function run(array $params)
    {
        $recipient = $params[0] ?? null;

        if (!$recipient || !filter_var($recipient, FILTER_VALIDATE_EMAIL)) {
            CLI::error('Format email tujuan tidak valid.');
            CLI::write('Contoh: php spark email:test nama@gmail.com');
            return;
        }

        $email  = Services::email();
        $config = config('Email');

        $email->clear(true);
        $email->setFrom($config->fromEmail, $config->fromName);
        $email->setTo($recipient);
        $email->setSubject('Tes SMTP - CyberGuard UMKO');

        $email->setMessage('
            <div style="font-family: Arial, sans-serif;">
                <h2>CyberGuard UMKO</h2>
                <p>Halo!</p>
                <p>Email ini merupakan pesan pengujian SMTP dari backend CyberGuard UMKO.</p>
                <p>Jika kamu menerima email ini, integrasi SMTP berhasil.</p>
                <hr>
                <small>CyberGuard UMKO - Sistem Edukasi Keamanan Siber</small>
            </div>
        ');

        CLI::write('Mengirim email pengujian ke: ' . $recipient);

        $result = $email->send(false);

        if ($result) {
            CLI::write('BERHASIL: Email pengujian berhasil dikirim.', 'green');
        } else {
            CLI::error('GAGAL: Email tidak berhasil dikirim.');
            CLI::write($email->printDebugger(['headers', 'subject']));
        }

        $email->clear(true);
    }
}
