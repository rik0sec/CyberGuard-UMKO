<?php

namespace App\Controllers\Api;

use App\Controllers\BaseController;
use App\Services\AuthService;

class DashboardController extends BaseController
{
    private function getAuthenticatedUser()
    {
        $header = $this->request->getHeaderLine('Authorization');

        if (!preg_match('/Bearer\s+(.+)/i', $header, $matches)) {
            return null;
        }

        return (new AuthService())->findUserByToken(trim($matches[1]));
    }

    public function index()
    {
        $user = $this->getAuthenticatedUser();

        if (!$user) {
            return $this->response
                ->setStatusCode(401)
                ->setJSON([
                    'success' => false,
                    'message' => 'Token tidak valid atau kedaluwarsa.'
                ]);
        }

        $db = \Config\Database::connect();
        $userId = (int) $user['id'];

        // Statistik modul pembelajaran
        $totalModul = $db->table('learning_modules')
            ->where('status_publikasi', 'terbit')
            ->countAllResults();

        $progress = $db->table('module_progress mp')
            ->select("
                COUNT(*) AS total_diikuti,
                SUM(CASE WHEN mp.status = 'selesai' THEN 1 ELSE 0 END) AS selesai,
                SUM(CASE WHEN mp.status = 'berjalan' THEN 1 ELSE 0 END) AS berjalan
            ")
            ->join('learning_modules lm', 'lm.id = mp.module_id')
            ->where('mp.user_id', $userId)
            ->where('lm.status_publikasi', 'terbit')
            ->get()
            ->getRowArray();

        $modulSelesai = (int) ($progress['selesai'] ?? 0);
        $modulBerjalan = (int) ($progress['berjalan'] ?? 0);
        $totalDiikuti = (int) ($progress['total_diikuti'] ?? 0);

        // Persentase progres pembelajaran
        $persentase = $totalModul > 0
            ? round(($modulSelesai / $totalModul) * 100, 2)
            : 0;

        // Statistik kuis
        $quiz = $db->table('quiz_results')
            ->select('COUNT(*) AS total_kuis, AVG(skor) AS rata_rata_skor')
            ->where('user_id', $userId)
            ->get()
            ->getRowArray();

        // Statistik laporan insiden
        $laporan = $db->table('incident_reports')
            ->select("
                COUNT(*) AS total_laporan,
                SUM(CASE WHEN status = 'menunggu_pemeriksaan' THEN 1 ELSE 0 END) AS menunggu,
                SUM(CASE WHEN status = 'diproses' THEN 1 ELSE 0 END) AS diproses,
                SUM(CASE WHEN status = 'selesai' THEN 1 ELSE 0 END) AS selesai,
                SUM(CASE WHEN status = 'ditolak' THEN 1 ELSE 0 END) AS ditolak
            ")
            ->where('user_id', $userId)
            ->get()
            ->getRowArray();

        return $this->response->setJSON([
            'success' => true,
            'message' => 'Dashboard berhasil diambil.',
            'user' => [
                'id' => $user['id'],
                'nama_lengkap' => $user['nama_lengkap'],
                'nim' => $user['nim'],
                'program_studi' => $user['program_studi'],
                'semester' => $user['semester'],
                'foto_profil' => $user['foto_profil']
            ],
            'pembelajaran' => [
                'total_modul_tersedia' => $totalModul,
                'total_modul_diikuti' => $totalDiikuti,
                'modul_selesai' => $modulSelesai,
                'modul_berjalan' => $modulBerjalan,
                'persentase_progres' => $persentase
            ],
            'kuis' => [
                'total_dikerjakan' => (int) ($quiz['total_kuis'] ?? 0),
                'rata_rata_skor' => round((float) ($quiz['rata_rata_skor'] ?? 0), 2)
            ],
            'laporan_insiden' => [
                'total_laporan' => (int) ($laporan['total_laporan'] ?? 0),
                'menunggu_pemeriksaan' => (int) ($laporan['menunggu'] ?? 0),
                'diproses' => (int) ($laporan['diproses'] ?? 0),
                'selesai' => (int) ($laporan['selesai'] ?? 0),
                'ditolak' => (int) ($laporan['ditolak'] ?? 0)
            ]
        ]);
    }
}
