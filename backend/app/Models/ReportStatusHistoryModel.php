<?php

namespace App\Models;

use CodeIgniter\Model;

class ReportStatusHistoryModel extends Model
{
    protected $table            = 'report_status_history';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'report_id',
        'changed_by',
        'status_lama',
        'status_baru',
        'catatan',
        'changed_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
