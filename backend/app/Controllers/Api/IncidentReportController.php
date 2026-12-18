<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Models\IncidentReportModel;
use App\Models\ReportCategoryModel;
use App\Models\ReportAttachmentModel;
use App\Models\ReportStatusHistoryModel;
use App\Services\AuthService;

class IncidentReportController extends ResourceController
{
    protected $format = 'json';

    private IncidentReportModel $reportModel;
    private ReportCategoryModel $categoryModel;
    private ReportAttachmentModel $attachmentModel;
    private ReportStatusHistoryModel $historyModel;
    private AuthService $authService;

    public function __construct()
    {
        $this->reportModel = new IncidentReportModel();
        $this->categoryModel = new ReportCategoryModel();
        $this->attachmentModel = new ReportAttachmentModel();
        $this->historyModel = new ReportStatusHistoryModel();
        $this->authService = new AuthService();
    }

    private function authenticatedUser(): ?array
    {
        $header = $this->request->getHeaderLine('Authorization');

        if (!preg_match('/^Bearer\s+(.+)$/i', $header, $matches)) {
            return null;
        }

        return $this->authService->findUserByToken(trim($matches[1]));
    }

    private function unauthorized()
    {
        return $this->respond([
            'success' => false,
            'message' => 'Token tidak valid atau kedaluwarsa.'
        ], 401);
    }

    private function requireAdmin(array $user)
    {
        if (($user['role'] ?? '') !== 'admin') {
            return $this->respond([
                'success' => false,
                'message' => 'Akses khusus administrator.'
            ], 403);
        }

        return null;
    }

    /**
     * GET /api/v1/reports/categories
     */
    public function categories()
    {
        if (!$this->authenticatedUser()) {
            return $this->unauthorized();
        }

        $categories = $this->categoryModel
            ->select('id, nama, deskripsi')
            ->where('is_active', 1)
            ->orderBy('nama', 'ASC')
            ->findAll();

        return $this->respond([
            'success' => true,
            'message' => 'Kategori laporan berhasil diambil.',
            'data' => $categories
        ]);
    }

    /**
     * POST /api/v1/reports
     */
    public function create()
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        $data = $this->request->getJSON(true) ?? [];

        $rules = [
            'category_id' => 'required|is_natural_no_zero',
            'judul' => 'required|min_length[5]|max_length[150]',
            'deskripsi' => 'required|min_length[20]',
            'tanggal_kejadian' => 'required|valid_date[Y-m-d]',
            'url_terkait' => 'permit_empty|max_length[255]|valid_url_strict',
            'tingkat_keparahan' => 'required|in_list[rendah,sedang,tinggi]'
        ];

        if (!$this->validateData($data, $rules)) {
            return $this->failValidationErrors($this->validator->getErrors());
        }

        $category = $this->categoryModel
            ->where('id', (int) $data['category_id'])
            ->where('is_active', 1)
            ->first();

        if (!$category) {
            return $this->failValidationErrors('Kategori laporan tidak valid.');
        }

        $reportCode = 'CG-' . date('ymd') . '-' . strtoupper(bin2hex(random_bytes(3)));

        $db = \Config\Database::connect();
        $db->transBegin();

        $reportId = $this->reportModel->insert([
            'user_id' => (int) $user['id'],
            'category_id' => (int) $data['category_id'],
            'kode_laporan' => $reportCode,
            'judul' => trim($data['judul']),
            'deskripsi' => trim($data['deskripsi']),
            'tanggal_kejadian' => $data['tanggal_kejadian'],
            'url_terkait' => $data['url_terkait'] ?? null,
            'tingkat_keparahan' => $data['tingkat_keparahan'],
            'status' => 'menunggu_pemeriksaan'
        ], true);

        if (!$reportId) {
            $db->transRollback();
            return $this->fail('Gagal menyimpan laporan.', 500);
        }

        $this->historyModel->insert([
            'report_id' => $reportId,
            'changed_by' => (int) $user['id'],
            'status_lama' => null,
            'status_baru' => 'menunggu_pemeriksaan',
            'catatan' => 'Laporan dibuat.'
        ]);

        if ($db->transStatus() === false) {
            $db->transRollback();
            return $this->fail('Gagal menyimpan riwayat laporan.', 500);
        }

        $db->transCommit();

        return $this->respondCreated([
            'success' => true,
            'message' => 'Laporan insiden berhasil dibuat.',
            'data' => [
                'id' => $reportId,
                'kode_laporan' => $reportCode,
                'status' => 'menunggu_pemeriksaan'
            ]
        ]);
    }

    /**
     * GET /api/v1/reports
     */
    public function index()
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        $builder = $this->reportModel
            ->select('incident_reports.*, report_categories.nama AS kategori')
            ->join('report_categories', 'report_categories.id = incident_reports.category_id');

        if (($user['role'] ?? '') !== 'admin') {
            $builder->where('incident_reports.user_id', (int) $user['id']);
        }

        $reports = $builder
            ->orderBy('incident_reports.created_at', 'DESC')
            ->findAll();

        return $this->respond([
            'success' => true,
            'message' => 'Daftar laporan berhasil diambil.',
            'total' => count($reports),
            'data' => $reports
        ]);
    }

    /**
     * GET /api/v1/reports/{id}
     */
    public function detail($id = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID laporan tidak valid.');
        }

        $builder = $this->reportModel
            ->select('incident_reports.*, report_categories.nama AS kategori')
            ->join('report_categories', 'report_categories.id = incident_reports.category_id')
            ->where('incident_reports.id', (int) $id);

        if (($user['role'] ?? '') !== 'admin') {
            $builder->where('incident_reports.user_id', (int) $user['id']);
        }

        $report = $builder->first();

        if (!$report) {
            return $this->failNotFound('Laporan tidak ditemukan.');
        }

        $attachments = $this->attachmentModel
            ->select('id, nama_file, mime_type, ukuran_byte, uploaded_at')
            ->where('report_id', (int) $id)
            ->findAll();

        $history = $this->historyModel
            ->select('id, changed_by, status_lama, status_baru, catatan, changed_at')
            ->where('report_id', (int) $id)
            ->orderBy('changed_at', 'ASC')
            ->findAll();

        return $this->respond([
            'success' => true,
            'message' => 'Detail laporan berhasil diambil.',
            'data' => [
                'laporan' => $report,
                'lampiran' => $attachments,
                'riwayat_status' => $history
            ]
        ]);
    }

    /**
     * PUT /api/v1/reports/{id}/status
     */
    public function updateStatus($id = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if ($response = $this->requireAdmin($user)) {
            return $response;
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID laporan tidak valid.');
        }

        $report = $this->reportModel->find((int) $id);

        if (!$report) {
            return $this->failNotFound('Laporan tidak ditemukan.');
        }

        $data = $this->request->getJSON(true) ?? [];

        if (!$this->validateData($data, [
            'status' => 'required|in_list[diproses,selesai,ditolak]',
            'catatan' => 'permit_empty|max_length[2000]'
        ])) {
            return $this->failValidationErrors($this->validator->getErrors());
        }

        if ($report['status'] === $data['status']) {
            return $this->failValidationErrors('Status laporan tidak berubah.');
        }

        $db = \Config\Database::connect();
        $db->transBegin();

        $this->reportModel->update((int) $id, [
            'status' => $data['status']
        ]);

        $this->historyModel->insert([
            'report_id' => (int) $id,
            'changed_by' => (int) $user['id'],
            'status_lama' => $report['status'],
            'status_baru' => $data['status'],
            'catatan' => $data['catatan'] ?? null
        ]);

        if ($db->transStatus() === false) {
            $db->transRollback();
            return $this->fail('Gagal memperbarui status laporan.', 500);
        }

        $db->transCommit();

        return $this->respond([
            'success' => true,
            'message' => 'Status laporan berhasil diperbarui.',
            'data' => [
                'id' => (int) $id,
                'status_sebelumnya' => $report['status'],
                'status_sekarang' => $data['status']
            ]
        ]);
    }
}
