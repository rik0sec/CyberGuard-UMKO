<?php

namespace App\Models;

use CodeIgniter\Model;

class ModuleProgressModel extends Model
{
    protected $table            = 'module_progress';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'user_id',
        'module_id',
        'status',
        'completed_at',
        'updated_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
