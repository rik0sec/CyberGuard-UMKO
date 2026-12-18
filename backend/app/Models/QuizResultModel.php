<?php

namespace App\Models;

use CodeIgniter\Model;

class QuizResultModel extends Model
{
    protected $table            = 'quiz_results';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'user_id',
        'module_id',
        'scenario_id',
        'jenis',
        'jumlah_soal',
        'jumlah_benar',
        'skor',
        'submitted_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
