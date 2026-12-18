<?php

namespace App\Models;

use CodeIgniter\Model;

class IncidentReportModel extends Model
{
    protected $table            = 'incident_reports';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'user_id',
        'category_id',
        'kode_laporan',
        'judul',
        'deskripsi',
        'tanggal_kejadian',
        'url_terkait',
        'tingkat_keparahan',
        'status',
        'created_at',
        'updated_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
