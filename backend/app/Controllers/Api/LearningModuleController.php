<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Models\LearningModuleModel;
use App\Models\ModuleProgressModel;
use App\Services\AuthService;

class LearningModuleController extends ResourceController
{
    private function getAuthenticatedUser(): ?array
    {
        $header = $this->request->getHeaderLine('Authorization');

        if (!preg_match('/Bearer\s+(.+)/i', $header, $matches)) {
            return null;
        }

        return (new AuthService())->findUserByToken(trim($matches[1]));
    }

    private function getPublishedModule(int $moduleId): ?array
    {
        return (new LearningModuleModel())
            ->where('id', $moduleId)
            ->where('status_publikasi', 'terbit')
            ->first();
    }

    // GET /api/v1/modules
    public function index()
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        $db = \Config\Database::connect();
        $userId = (int) $user['id'];

        $modules = $db->table('learning_modules lm')
            ->select([
                'lm.id',
                'lm.judul',
                'lm.slug',
                'lm.kategori',
                'lm.ringkasan',
                'lm.tingkat',
                'lm.estimasi_menit',
                'lm.urutan',
                'mp.status AS progres_status',
                'mp.completed_at'
            ])
            ->join(
                'module_progress mp',
                'mp.module_id = lm.id AND mp.user_id = ' . $userId,
                'left'
            )
            ->where('lm.status_publikasi', 'terbit')
            ->orderBy('lm.urutan', 'ASC')
            ->orderBy('lm.id', 'ASC')
            ->get()
            ->getResultArray();

        foreach ($modules as &$module) {
            $module['progres_status'] = $module['progres_status'] ?? 'belum';
        }
        unset($module);

        return $this->respond([
            'success' => true,
            'message' => 'Daftar materi berhasil diambil.',
            'total' => count($modules),
            'data' => $modules
        ]);
    }

    // GET /api/v1/modules/{id}
    public function detail($id = null)
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID materi tidak valid.');
        }

        $module = $this->getPublishedModule((int) $id);

        if (!$module) {
            return $this->failNotFound('Materi tidak ditemukan.');
        }

        $progress = (new ModuleProgressModel())
            ->where('user_id', (int) $user['id'])
            ->where('module_id', (int) $id)
            ->first();

        $module['progres'] = [
            'status' => $progress['status'] ?? 'belum',
            'completed_at' => $progress['completed_at'] ?? null
        ];

        return $this->respond([
            'success' => true,
            'message' => 'Detail materi berhasil diambil.',
            'data' => $module
        ]);
    }

    // GET /api/v1/modules/{id}/progress
    public function getProgress($id = null)
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID materi tidak valid.');
        }

        if (!$this->getPublishedModule((int) $id)) {
            return $this->failNotFound('Materi tidak ditemukan.');
        }

        $progress = (new ModuleProgressModel())
            ->where('user_id', (int) $user['id'])
            ->where('module_id', (int) $id)
            ->first();

        return $this->respond([
            'success' => true,
            'message' => 'Progres materi berhasil diambil.',
            'data' => [
                'module_id' => (int) $id,
                'status' => $progress['status'] ?? 'belum',
                'completed_at' => $progress['completed_at'] ?? null
            ]
        ]);
    }

    // PUT /api/v1/modules/{id}/progress
    public function updateProgress($id = null)
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->failUnauthorized('Token tidak valid atau kedaluwarsa.');
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID materi tidak valid.');
        }

        if (!$this->getPublishedModule((int) $id)) {
            return $this->failNotFound('Materi tidak ditemukan.');
        }

        $data = $this->request->getJSON(true);

        if (!is_array($data)) {
            return $this->failValidationErrors('Format JSON tidak valid.');
        }

        $unknownFields = array_diff(array_keys($data), ['status']);

        if (!empty($unknownFields)) {
            return $this->failValidationErrors(
                'Field tidak diizinkan: ' . implode(', ', $unknownFields)
            );
        }

        if (
            !isset($data['status']) ||
            !is_string($data['status']) ||
            !in_array($data['status'], ['belum', 'berjalan', 'selesai'], true)
        ) {
            return $this->failValidationErrors(
                'Status harus berupa belum, berjalan, atau selesai.'
            );
        }

        $userId = (int) $user['id'];
        $moduleId = (int) $id;
        $now = date('Y-m-d H:i:s');

        $progressModel = new ModuleProgressModel();

        $existing = $progressModel
            ->where('user_id', $userId)
            ->where('module_id', $moduleId)
            ->first();

        $updateData = [
            'status' => $data['status'],
            'completed_at' => $data['status'] === 'selesai' ? $now : null,
            'updated_at' => $now
        ];

        if ($existing) {
            $saved = $progressModel->update((int) $existing['id'], $updateData);
        } else {
            $saved = $progressModel->insert([
                'user_id' => $userId,
                'module_id' => $moduleId,
                'status' => $data['status'],
                'completed_at' => $updateData['completed_at'],
                'updated_at' => $now
            ]);
        }

        if (!$saved) {
            return $this->failServerError('Gagal memperbarui progres materi.');
        }

        return $this->respond([
            'success' => true,
            'message' => 'Progres materi berhasil diperbarui.',
            'data' => [
                'module_id' => $moduleId,
                'status' => $updateData['status'],
                'completed_at' => $updateData['completed_at']
            ]
        ]);
    }
}
