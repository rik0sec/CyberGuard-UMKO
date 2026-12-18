<?php

namespace App\Models;

use CodeIgniter\Model;

class QuizQuestionModel extends Model
{
    protected $table            = 'quiz_questions';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'module_id',
        'scenario_id',
        'jenis',
        'pertanyaan',
        'penjelasan',
        'urutan',
        'created_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
