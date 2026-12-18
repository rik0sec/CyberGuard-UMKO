<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Models\LabAttemptModel;
use App\Models\LabScenarioModel;
use App\Models\LabStepModel;
use App\Services\AuthService;

class LabController extends ResourceController
{
    protected $format = 'json';

    private LabAttemptModel $attemptModel;
    private LabScenarioModel $scenarioModel;
    private LabStepModel $stepModel;
    private AuthService $authService;

    public function __construct()
    {
        $this->attemptModel = new LabAttemptModel();
        $this->scenarioModel = new LabScenarioModel();
        $this->stepModel = new LabStepModel();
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

    private function publishedScenario(int $id): ?array
    {
        return $this->scenarioModel
            ->where('id', $id)
            ->where('status_publikasi', 'terbit')
            ->first();
    }

    private function ownedAttempt(int $id, int $userId): ?array
    {
        return $this->attemptModel
            ->where('id', $id)
            ->where('user_id', $userId)
            ->first();
    }

    private function safeStep(array $step): array
    {
        return [
            'id' => $step['id'],
            'urutan' => $step['urutan'],
            'judul' => $step['judul'],
            'tipe_langkah' => $step['tipe_langkah'],
            'instruksi' => $step['instruksi'],
            'petunjuk' => $step['petunjuk'],
        ];
    }

    /**
     * GET /api/v1/labs
     */
    public function index()
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        $labs = $this->scenarioModel
            ->select('id, judul, slug, kategori_kerentanan, deskripsi, tingkat, estimasi_menit')
            ->where('status_publikasi', 'terbit')
            ->orderBy('id', 'DESC')
            ->findAll();

        $attempts = $this->attemptModel
            ->where('user_id', (int) $user['id'])
            ->findAll();

        $progress = [];
        foreach ($attempts as $a) {
            $sid = (int) $a['scenario_id'];
            if (!isset($progress[$sid])) {
                $progress[$sid] = ['status' => 'berjalan', 'skor' => null];
            }
            if ($a['status'] === 'selesai') {
                $progress[$sid]['status'] = 'selesai';
                $skor = (float) $a['skor'];
                if ($progress[$sid]['skor'] === null || $skor > $progress[$sid]['skor']) {
                    $progress[$sid]['skor'] = $skor;
                }
            }
        }

        foreach ($labs as &$lab) {
            $p = $progress[(int) $lab['id']] ?? null;
            $lab['status_pengerjaan'] = $p ? $p['status'] : 'belum';
            $lab['skor_terbaik'] = $p ? $p['skor'] : null;
        }
        unset($lab);

        return $this->respond([
            'success' => true,
            'message' => 'Daftar lab berhasil diambil.',
            'total' => count($labs),
            'data' => $labs
        ]);
    }

    /**
     * GET /api/v1/labs/{id}
     */
    public function detail($id = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID lab tidak valid.');
        }

        $scenario = $this->publishedScenario((int) $id);

        if (!$scenario) {
            return $this->failNotFound('Skenario lab tidak ditemukan.');
        }

        $steps = $this->stepModel
            ->where('scenario_id', (int) $id)
            ->orderBy('urutan', 'ASC')
            ->findAll();

        return $this->respond([
            'success' => true,
            'message' => 'Detail lab berhasil diambil.',
            'data' => [
                'id' => $scenario['id'],
                'judul' => $scenario['judul'],
                'kategori_kerentanan' => $scenario['kategori_kerentanan'],
                'deskripsi' => $scenario['deskripsi'],
                'tingkat' => $scenario['tingkat'],
                'estimasi_menit' => $scenario['estimasi_menit'],
                'total_langkah' => count($steps),
                'langkah' => array_map(
                    fn ($step) => $this->safeStep($step),
                    $steps
                )
            ]
        ]);
    }

    /**
     * POST /api/v1/labs/{id}/start
     */
    public function start($id = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID lab tidak valid.');
        }

        $scenario = $this->publishedScenario((int) $id);

        if (!$scenario) {
            return $this->failNotFound('Skenario lab tidak ditemukan.');
        }

        $firstStep = $this->stepModel
            ->where('scenario_id', (int) $id)
            ->orderBy('urutan', 'ASC')
            ->first();

        if (!$firstStep) {
            return $this->fail('Skenario lab belum memiliki langkah.', 400);
        }

        $attemptId = $this->attemptModel->insert([
            'user_id' => (int) $user['id'],
            'scenario_id' => (int) $id,
            'current_step_id' => (int) $firstStep['id'],
            'status' => 'berjalan',
            'jumlah_percobaan' => 0,
            'jumlah_petunjuk' => 0,
            'skor' => 0,
            'started_at' => date('Y-m-d H:i:s'),
        ], true);

        if (!$attemptId) {
            return $this->fail('Gagal memulai percobaan lab.', 500);
        }

        return $this->respondCreated([
            'success' => true,
            'message' => 'Lab berhasil dimulai.',
            'data' => [
                'attempt_id' => $attemptId,
                'scenario_id' => (int) $id,
                'status' => 'berjalan',
                'langkah_pertama' => $this->safeStep($firstStep)
            ]
        ]);
    }

    /**
     * GET /api/v1/labs/attempts/{id}
     */
    public function attempt($id = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID percobaan tidak valid.');
        }

        $attempt = $this->ownedAttempt((int) $id, (int) $user['id']);

        if (!$attempt) {
            return $this->failNotFound('Percobaan lab tidak ditemukan.');
        }

        $scenario = $this->scenarioModel
            ->find((int) $attempt['scenario_id']);

        $currentStep = null;

        if (!empty($attempt['current_step_id'])) {
            $step = $this->stepModel
                ->where('id', (int) $attempt['current_step_id'])
                ->where('scenario_id', (int) $attempt['scenario_id'])
                ->first();

            if ($step) {
                $currentStep = $this->safeStep($step);
            }
        }

        return $this->respond([
            'success' => true,
            'message' => 'Progres percobaan berhasil diambil.',
            'data' => [
                'id' => $attempt['id'],
                'scenario_id' => $attempt['scenario_id'],
                'judul_lab' => $scenario['judul'] ?? null,
                'status' => $attempt['status'],
                'current_step_id' => $attempt['current_step_id'],
                'jumlah_percobaan' => $attempt['jumlah_percobaan'],
                'jumlah_petunjuk' => $attempt['jumlah_petunjuk'],
                'skor' => $attempt['skor'],
                'started_at' => $attempt['started_at'],
                'finished_at' => $attempt['finished_at'],
                'langkah_aktif' => $currentStep
            ]
        ]);
    }

    /**
     * POST /api/v1/labs/attempts/{id}/steps/{stepId}
     */
    public function submitStep($id = null, $stepId = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (
            !ctype_digit((string) $id) ||
            (int) $id < 1 ||
            !ctype_digit((string) $stepId) ||
            (int) $stepId < 1
        ) {
            return $this->failValidationErrors('ID percobaan atau langkah tidak valid.');
        }

        $attempt = $this->ownedAttempt((int) $id, (int) $user['id']);

        if (!$attempt) {
            return $this->failNotFound('Percobaan lab tidak ditemukan.');
        }

        if ($attempt['status'] !== 'berjalan') {
            return $this->fail('Percobaan lab sudah selesai.', 400);
        }

        if ((int) $attempt['current_step_id'] !== (int) $stepId) {
            return $this->fail('Langkah tidak sesuai dengan progres percobaan.', 400);
        }

        $step = $this->stepModel
            ->where('id', (int) $stepId)
            ->where('scenario_id', (int) $attempt['scenario_id'])
            ->first();

        if (!$step) {
            return $this->failNotFound('Langkah lab tidak ditemukan.');
        }

        $payload = $this->request->getJSON(true) ?? [];
        $answer = trim((string) ($payload['jawaban'] ?? ''));
        $useHint = (bool) ($payload['gunakan_petunjuk'] ?? false);

        if ($useHint) {
            $this->attemptModel->update((int) $id, [
                'jumlah_petunjuk' => (int) $attempt['jumlah_petunjuk'] + 1
            ]);

            return $this->respond([
                'success' => true,
                'message' => 'Petunjuk berhasil digunakan.',
                'data' => [
                    'petunjuk' => $step['petunjuk'],
                    'langkah_id' => (int) $stepId
                ]
            ]);
        }

        $expected = trim((string) ($step['jawaban_diharapkan'] ?? ''));

        // Langkah baca/praktik tanpa jawaban wajib dapat diselesaikan.
        $isCorrect = ($expected === '')
            || (mb_strtolower($answer) === mb_strtolower($expected));

        $attemptCount = (int) $attempt['jumlah_percobaan'] + 1;

        $totalSteps = $this->stepModel
            ->where('scenario_id', (int) $attempt['scenario_id'])
            ->countAllResults();

        $nextStep = null;

        if ($isCorrect) {
            $nextStep = $this->stepModel
                ->where('scenario_id', (int) $attempt['scenario_id'])
                ->where('urutan >', (int) $step['urutan'])
                ->orderBy('urutan', 'ASC')
                ->first();

            $completedSteps = $totalSteps -
                ($nextStep ? $this->stepModel
                    ->where('scenario_id', (int) $attempt['scenario_id'])
                    ->where('urutan >=', (int) $nextStep['urutan'])
                    ->countAllResults() : 0);

            $score = $totalSteps > 0
                ? round(($completedSteps / $totalSteps) * 100, 2)
                : 0;

            $this->attemptModel->update((int) $id, [
                'current_step_id' => $nextStep ? (int) $nextStep['id'] : null,
                'jumlah_percobaan' => $attemptCount,
                'skor' => $score
            ]);
        } else {
            $this->attemptModel->update((int) $id, [
                'jumlah_percobaan' => $attemptCount
            ]);
        }

        return $this->respond([
            'success' => true,
            'message' => $isCorrect
                ? 'Jawaban benar. Silakan lanjut ke langkah berikutnya.'
                : 'Jawaban belum tepat. Silakan coba kembali.',
            'data' => [
                'is_correct' => $isCorrect,
                'respons_simulasi' => $isCorrect
                    ? $step['respons_simulasi']
                    : null,
                'penjelasan' => $isCorrect
                    ? $step['penjelasan']
                    : null,
                'langkah_berikutnya' => $nextStep
                    ? $this->safeStep($nextStep)
                    : null,
                'semua_langkah_selesai' => $isCorrect && !$nextStep
            ]
        ]);
    }

    /**
     * POST /api/v1/labs/attempts/{id}/finish
     */
    public function finish($id = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $id) || (int) $id < 1) {
            return $this->failValidationErrors('ID percobaan tidak valid.');
        }

        $attempt = $this->ownedAttempt((int) $id, (int) $user['id']);

        if (!$attempt) {
            return $this->failNotFound('Percobaan lab tidak ditemukan.');
        }

        if ($attempt['status'] === 'selesai') {
            return $this->fail('Percobaan lab sudah diselesaikan.', 400);
        }

        if (!empty($attempt['current_step_id'])) {
            return $this->fail('Selesaikan semua langkah sebelum mengakhiri lab.', 400);
        }

        $this->attemptModel->update((int) $id, [
            'status' => 'selesai',
            'finished_at' => date('Y-m-d H:i:s')
        ]);

        $finished = $this->ownedAttempt((int) $id, (int) $user['id']);

        return $this->respond([
            'success' => true,
            'message' => 'Lab berhasil diselesaikan.',
            'data' => [
                'attempt_id' => (int) $finished['id'],
                'status' => $finished['status'],
                'jumlah_percobaan' => (int) $finished['jumlah_percobaan'],
                'jumlah_petunjuk' => (int) $finished['jumlah_petunjuk'],
                'skor' => (float) $finished['skor'],
                'finished_at' => $finished['finished_at']
            ]
        ]);
    }
}
