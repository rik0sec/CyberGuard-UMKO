<?php

namespace App\Models;

use CodeIgniter\Model;

class UserModel extends Model
{
    protected $table            = 'users';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'nim',
        'nama_lengkap',
        'email',
        'password_hash',
        'role',
        'status',
        'program_studi',
        'semester',
        'foto_profil',
        'email_verified_at',
        'created_at',
        'updated_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
