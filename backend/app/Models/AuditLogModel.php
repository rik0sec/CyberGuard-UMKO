<?php

namespace App\Models;

use CodeIgniter\Model;

class AuditLogModel extends Model
{
    protected $table            = 'audit_logs';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'admin_id',
        'aksi',
        'entitas',
        'entitas_id',
        'detail',
        'ip_address',
        'created_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
