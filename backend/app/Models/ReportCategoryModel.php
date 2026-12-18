<?php

namespace App\Models;

use CodeIgniter\Model;

class ReportCategoryModel extends Model
{
    protected $table            = 'report_categories';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'nama',
        'deskripsi',
        'is_active'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
