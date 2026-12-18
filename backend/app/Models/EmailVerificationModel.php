<?php

namespace App\Models;

use CodeIgniter\Model;

class EmailVerificationModel extends Model
{
    protected $table            = 'email_verifications';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields = true;

    protected $allowedFields = [
        'user_id',
        'kode_hash',
        'expires_at',
        'used_at',
        'attempt_count',
        'last_sent_at',
        'created_at'
    ];

    protected $useTimestamps = false;
}

