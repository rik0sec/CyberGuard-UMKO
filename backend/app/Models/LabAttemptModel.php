<?php

namespace App\Models;

use CodeIgniter\Model;

class LabAttemptModel extends Model
{
    protected $table            = 'lab_attempts';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'user_id',
        'scenario_id',
        'current_step_id',
        'status',
        'jumlah_percobaan',
        'jumlah_petunjuk',
        'skor',
        'started_at',
        'finished_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
