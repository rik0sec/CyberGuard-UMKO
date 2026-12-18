<?php

namespace App\Models;

use CodeIgniter\Model;

class ReportAttachmentModel extends Model
{
    protected $table            = 'report_attachments';
    protected $primaryKey       = 'id';
    protected $returnType       = 'array';
    protected $useAutoIncrement = true;

    protected $protectFields    = true;
    protected $allowedFields    = [
        'report_id',
        'nama_file',
        'path_file',
        'mime_type',
        'ukuran_byte',
        'uploaded_at'
    ];

    // Timestamp dikelola oleh controller/service.
    protected $useTimestamps = false;
}
