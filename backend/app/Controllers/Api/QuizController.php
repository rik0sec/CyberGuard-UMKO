<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Models\QuizQuestionModel;
use App\Models\QuizOptionModel;
use App\Models\QuizResultModel;
use App\Services\AuthService;

class QuizController extends ResourceController
{
    protected $format = 'json';

    private QuizQuestionModel $questionModel;
    private QuizOptionModel $optionModel;
    private QuizResultModel $resultModel;
    private AuthService $authService;

    public function __construct()
    {
        $this->questionModel = new QuizQuestionModel();
        $this->optionModel   = new QuizOptionModel();
        $this->resultModel   = new QuizResultModel();
        $this->authService   = new AuthService();
    }

    private function authenticatedUser(): ?array
    {
        $header = $this->request->getHeaderLine('Authorization');

        if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $header, $matches)) {
            return null;
        }

        return $this->authService->findUserByToken(strtolower($matches[1]));
    }

    private function publishedModule(int $moduleId): ?array
    {
        return db_connect()->table('learning_modules')
            ->where('id', $moduleId)
            ->where('status_publikasi', 'terbit')
            ->get()
            ->getRowArray();
    }

    private function unauthorized()
    {
        return $this->respond([
            'success' => false,
            'message' => 'Token tidak valid atau kedaluwarsa.'
        ], 401);
    }

    /**
     * GET /api/v1/modules/{id}/quiz
     */
    public function index($moduleId = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $moduleId) || (int) $moduleId < 1) {
            return $this->failValidationErrors('ID materi tidak valid.');
        }

        $moduleId = (int) $moduleId;

        if (!$this->publishedModule($moduleId)) {
            return $this->failNotFound('Materi tidak ditemukan.');
        }

        $questions = $this->questionModel
            ->where('module_id', $moduleId)
            ->where('jenis', 'materi')
            ->orderBy('urutan', 'ASC')
            ->findAll();

        $data = [];

        foreach ($questions as $question) {
            $options = $this->optionModel
                ->select('id, teks_opsi, urutan')
                ->where('question_id', $question['id'])
                ->orderBy('urutan', 'ASC')
                ->findAll();

            $data[] = [
                'id' => (int) $question['id'],
                'pertanyaan' => $question['pertanyaan'],
                'urutan' => (int) $question['urutan'],
                'opsi' => $options
            ];
        }

        return $this->respond([
            'success' => true,
            'message' => 'Soal kuis berhasil diambil.',
            'total' => count($data),
            'data' => $data
        ]);
    }

    /**
     * POST /api/v1/modules/{id}/quiz/submit
     */
    public function submit($moduleId = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $moduleId) || (int) $moduleId < 1) {
            return $this->failValidationErrors('ID materi tidak valid.');
        }

        $moduleId = (int) $moduleId;

        if (!$this->publishedModule($moduleId)) {
            return $this->failNotFound('Materi tidak ditemukan.');
        }

        $payload = $this->request->getJSON(true);

        if (!is_array($payload) || !isset($payload['answers']) || !is_array($payload['answers'])) {
            return $this->failValidationErrors('Format jawaban tidak valid.');
        }

        $questions = $this->questionModel
            ->where('module_id', $moduleId)
            ->where('jenis', 'materi')
            ->orderBy('urutan', 'ASC')
            ->findAll();

        $totalQuestions = count($questions);

        if ($totalQuestions === 0) {
            return $this->failNotFound('Kuis belum memiliki soal.');
        }

        if (count($payload['answers']) !== $totalQuestions) {
            return $this->failValidationErrors(
                'Semua soal wajib dijawab tepat satu kali.'
            );
        }

        $answersByQuestion = [];

        foreach ($payload['answers'] as $answer) {
            if (
                !is_array($answer) ||
                !isset($answer['question_id'], $answer['option_id']) ||
                !filter_var($answer['question_id'], FILTER_VALIDATE_INT) ||
                !filter_var($answer['option_id'], FILTER_VALIDATE_INT) ||
                (int) $answer['question_id'] < 1 ||
                (int) $answer['option_id'] < 1
            ) {
                return $this->failValidationErrors('Format jawaban tidak valid.');
            }

            $questionId = (int) $answer['question_id'];

            if (isset($answersByQuestion[$questionId])) {
                return $this->failValidationErrors('Soal tidak boleh dijawab lebih dari satu kali.');
            }

            $answersByQuestion[$questionId] = (int) $answer['option_id'];
        }

        $jumlahBenar = 0;
        $review = [];

        foreach ($questions as $question) {
            $questionId = (int) $question['id'];

            if (!isset($answersByQuestion[$questionId])) {
                return $this->failValidationErrors('Jawaban tidak lengkap atau soal tidak sesuai.');
            }

            $selectedOption = $this->optionModel
                ->where('id', $answersByQuestion[$questionId])
                ->where('question_id', $questionId)
                ->first();

            if (!$selectedOption) {
                return $this->failValidationErrors('Pilihan jawaban tidak sesuai dengan soal.');
            }

            $correctOption = $this->optionModel
                ->where('question_id', $questionId)
                ->where('is_correct', 1)
                ->first();

            if (!$correctOption) {
                return $this->failServerError('Soal belum memiliki jawaban benar yang valid.');
            }

            $isCorrect = (int) $selectedOption['is_correct'] === 1;

            if ($isCorrect) {
                $jumlahBenar++;
            }

            $review[] = [
                'question_id' => $questionId,
                'jawaban_dipilih' => (int) $selectedOption['id'],
                'jawaban_benar' => (int) $correctOption['id'],
                'is_correct' => $isCorrect,
                'penjelasan' => $question['penjelasan']
            ];
        }

        $skor = round(($jumlahBenar / $totalQuestions) * 100, 2);

        $db = db_connect();
        $db->transBegin();

        try {
            $this->resultModel->insert([
                'user_id' => (int) $user['id'],
                'module_id' => $moduleId,
                'scenario_id' => null,
                'jenis' => 'materi',
                'jumlah_soal' => $totalQuestions,
                'jumlah_benar' => $jumlahBenar,
                'skor' => $skor,
                'submitted_at' => date('Y-m-d H:i:s')
            ]);

            $resultId = $this->resultModel->getInsertID();

            if ($db->transStatus() === false) {
                throw new \RuntimeException('Gagal menyimpan hasil kuis.');
            }

            $db->transCommit();
        } catch (\Throwable $e) {
            $db->transRollback();
            log_message('error', 'Quiz submission error: ' . $e->getMessage());

            return $this->failServerError('Hasil kuis gagal disimpan.');
        }

        return $this->respond([
            'success' => true,
            'message' => 'Kuis berhasil diselesaikan.',
            'data' => [
                'result_id' => (int) $resultId,
                'module_id' => $moduleId,
                'jumlah_soal' => $totalQuestions,
                'jumlah_benar' => $jumlahBenar,
                'jumlah_salah' => $totalQuestions - $jumlahBenar,
                'skor' => $skor,
                'review' => $review
            ]
        ]);
    }

    /**
     * GET /api/v1/quiz/history
     */
    public function history()
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        $results = $this->resultModel
            ->select('quiz_results.*, learning_modules.judul AS judul_materi')
            ->join('learning_modules', 'learning_modules.id = quiz_results.module_id', 'left')
            ->where('quiz_results.user_id', (int) $user['id'])
            ->where('quiz_results.jenis', 'materi')
            ->orderBy('quiz_results.submitted_at', 'DESC')
            ->findAll();

        return $this->respond([
            'success' => true,
            'message' => 'Riwayat kuis berhasil diambil.',
            'total' => count($results),
            'data' => $results
        ]);
    }

    /**
     * GET /api/v1/quiz/results/{id}
     */
    public function result($resultId = null)
    {
        $user = $this->authenticatedUser();

        if (!$user) {
            return $this->unauthorized();
        }

        if (!ctype_digit((string) $resultId) || (int) $resultId < 1) {
            return $this->failValidationErrors('ID hasil kuis tidak valid.');
        }

        $result = $this->resultModel
            ->select('quiz_results.*, learning_modules.judul AS judul_materi')
            ->join('learning_modules', 'learning_modules.id = quiz_results.module_id', 'left')
            ->where('quiz_results.id', (int) $resultId)
            ->where('quiz_results.user_id', (int) $user['id'])
            ->where('quiz_results.jenis', 'materi')
            ->first();

        if (!$result) {
            return $this->failNotFound('Hasil kuis tidak ditemukan.');
        }

        return $this->respond([
            'success' => true,
            'message' => 'Detail hasil kuis berhasil diambil.',
            'data' => $result
        ]);
    }
}
