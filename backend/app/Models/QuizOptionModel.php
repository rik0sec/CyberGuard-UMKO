<?php

namespace App\Models;

use CodeIgniter\Model;

class QuizOptionModel extends Model
{
    protected $table            = 'quiz_options';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'question_id',
        'teks_opsi',
        'is_correct',
        'urutan'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
