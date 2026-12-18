<?php

namespace App\Models;

use CodeIgniter\Model;

class LabScenarioModel extends Model
{
    protected $table            = 'lab_scenarios';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'created_by',
        'judul',
        'slug',
        'kategori_kerentanan',
        'deskripsi',
        'tingkat',
        'estimasi_menit',
        'status_publikasi',
        'created_at',
        'updated_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
