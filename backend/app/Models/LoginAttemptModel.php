<?php

namespace App\Models;

use CodeIgniter\Model;

class LoginAttemptModel extends Model
{
    protected $table            = 'login_attempts';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'user_id',
        'email',
        'ip_address',
        'is_success',
        'attempted_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
