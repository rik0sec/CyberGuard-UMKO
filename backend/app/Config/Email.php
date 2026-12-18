<?php

namespace Config;

use CodeIgniter\Config\BaseConfig;

class Email extends BaseConfig
{
    public string $fromEmail = '';
    public string $fromName = 'CyberGuard UMKO';
    public string $recipients = '';

    public string $userAgent = 'CodeIgniter';
    public string $protocol = 'smtp';
    public string $mailPath = '/usr/sbin/sendmail';

    public string $SMTPHost = '';
    public string $SMTPAuthMethod = 'login';
    public string $SMTPUser = '';
    public string $SMTPPass = '';

    public int $SMTPPort = 587;
    public int $SMTPTimeout = 10;
    public bool $SMTPKeepAlive = false;
    public string $SMTPCrypto = 'tls';

    public bool $wordWrap = true;
    public int $wrapChars = 76;
    public string $mailType = 'html';
    public string $charset = 'UTF-8';
    public bool $validate = true;
    public int $priority = 3;

    public string $CRLF = "\r\n";
    public string $newline = "\r\n";

    public bool $BCCBatchMode = false;
    public int $BCCBatchSize = 200;
    public bool $DSN = false;

    public function __construct()
    {
        parent::__construct();

        $this->fromEmail = (string) env('email.fromEmail', '');
        $this->fromName = (string) env('email.fromName', 'CyberGuard UMKO');

        $this->protocol = (string) env('email.protocol', 'smtp');
        $this->SMTPHost = (string) env('email.SMTPHost', '');
        $this->SMTPUser = (string) env('email.SMTPUser', '');
        $this->SMTPPass = (string) env('email.SMTPPass', '');

        $this->SMTPPort = (int) env('email.SMTPPort', 587);
        $this->SMTPTimeout = (int) env('email.SMTPTimeout', 10);
        $this->SMTPCrypto = (string) env('email.SMTPCrypto', 'tls');
    }
}
