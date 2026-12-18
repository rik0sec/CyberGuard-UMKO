<?php

namespace App\Models;

use CodeIgniter\Model;

class LearningModuleModel extends Model
{
    protected $table            = 'learning_modules';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'created_by',
        'judul',
        'slug',
        'kategori',
        'ringkasan',
        'konten',
        'tingkat',
        'estimasi_menit',
        'urutan',
        'status_publikasi',
        'created_at',
        'updated_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
