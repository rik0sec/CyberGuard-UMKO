<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Services\AuthService;

/**
 * SANDBOX LATIHAN XSS: sengaja rentan, data palsu.
 * Payload TIDAK PERNAH dieksekusi. Server hanya membangun HTML sebagai teks
 * dan menganalisis apakah payload akan menjalankan JavaScript di browser.
 */
class XssSandboxController extends ResourceController
{
    protected $format = 'json';

    private const FLAG = 'CG{xss_reflected_4b8e}';

    private function authed(): bool
    {
        $h = $this->request->getHeaderLine('Authorization');
        if (!preg_match('/^Bearer\s+(.+)$/i', $h, $m)) {
            return false;
        }
        return (new AuthService())->findUserByToken(trim($m[1])) !== null;
    }

    private function triggersJs(string $q): bool
    {
        $js = '(alert|prompt|confirm)\s*\(';

        // <script>alert(1)</script>
        if (preg_match('/<\s*script[^>]*>.*?' . $js . '/is', $q)) {
            return true;
        }
        // <img src=x onerror=alert(1)>, <svg onload=alert(1)>
        if (preg_match('/<\s*[a-z][a-z0-9]*[^>]*\son[a-z]+\s*=\s*["\']?[^>]*?' . $js . '/is', $q)) {
            return true;
        }
        return false;
    }

    // GET /api/v1/sandbox/xss/search?q=...
    public function search()
    {
        if (!$this->authed()) {
            return $this->respond(['success' => false, 'message' => 'Token tidak valid atau kedaluwarsa.'], 401);
        }

        $q = (string) $this->request->getGet('q');

        if (mb_strlen($q) > 200) {
            return $this->failValidationErrors('Input maksimal 200 karakter.');
        }

        // SENGAJA RENTAN: input dimasukkan ke HTML tanpa di-encode.
        $html = '<h2>Hasil pencarian untuk: ' . $q . '</h2>';

        // Versi aman sebagai pembanding belajar.
        $htmlAman = '<h2>Hasil pencarian untuk: '
            . htmlspecialchars($q, ENT_QUOTES, 'UTF-8') . '</h2>';

        $triggered = $this->triggersJs($q);

        $res = [
            'success' => true,
            'query' => $q,
            'html_dihasilkan' => $html,
            'html_aman_pembanding' => $htmlAman,
            'xss_terpicu' => $triggered,
            'total_hasil' => 0,
            'message' => $triggered
                ? 'Browser korban akan menjalankan JavaScript dari input ini. XSS berhasil!'
                : 'Input ditampilkan apa adanya. Belum ada JavaScript yang terpicu.',
        ];

        if ($triggered) {
            $res['flag'] = self::FLAG;
        }

        return $this->respond($res);
    }
}
