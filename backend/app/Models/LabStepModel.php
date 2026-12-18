<?php

namespace App\Models;

use CodeIgniter\Model;

class LabStepModel extends Model
{
    protected $table            = 'lab_steps';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'scenario_id',
        'urutan',
        'judul',
        'tipe_langkah',
        'instruksi',
        'petunjuk',
        'jawaban_diharapkan',
        'respons_simulasi',
        'penjelasan'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
