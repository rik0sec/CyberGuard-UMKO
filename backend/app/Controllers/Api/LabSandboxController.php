<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;
use App\Services\AuthService;
use PDO;

/**
 * SANDBOX LATIHAN: endpoint di bawah ini SENGAJA rentan untuk belajar.
 * Semua data palsu, berjalan di SQLite in-memory, tidak menyentuh database asli.
 * Jangan pernah menyalin pola kode ini ke endpoint produksi.
 */
class LabSandboxController extends ResourceController
{
    protected $format = 'json';

    private const FLAGS = [
        'sqli' => 'CG{sqli_hidden_product_7f3a}',
        'idor' => 'CG{idor_admin_order_9c21}',
    ];

    private function authed(): bool
    {
        $h = $this->request->getHeaderLine('Authorization');
        if (!preg_match('/^Bearer\s+(.+)$/i', $h, $m)) {
            return false;
        }
        return (new AuthService())->findUserByToken(trim($m[1])) !== null;
    }

    private function deny()
    {
        return $this->respond(['success' => false, 'message' => 'Token tidak valid atau kedaluwarsa.'], 401);
    }

    // GET /api/v1/sandbox/labs
    public function labs()
    {
        if (!$this->authed()) return $this->deny();

        return $this->respond([
            'success' => true,
            'data' => [
                [
                    'id' => 'sqli',
                    'judul' => 'SQL Injection: Produk Tersembunyi',
                    'kategori' => 'SQL Injection',
                    'tingkat' => 'pemula',
                    'estimasi_menit' => 10,
                    'skenario' => 'Toko online menampilkan produk berdasarkan kategori. Produk yang belum dirilis disembunyikan lewat filter di query. Tujuan Anda: tampilkan produk yang disembunyikan, lalu ambil flag dari namanya.',
                    'method' => 'GET',
                    'endpoint' => 'sandbox/sqli/products',
                    'param' => 'category',
                    'contoh' => 'Gadgets',
                    'petunjuk' => [
                        'Perhatikan "query yang dieksekusi" pada respons.',
                        'Input Anda berada di dalam tanda kutip tunggal.',
                        'Bagian "AND released = 1" adalah yang menyembunyikan produk. Bagaimana membuatnya tidak berlaku?',
                    ],
                ],
                [
                    'id' => 'idor',
                    'judul' => 'IDOR: Pesanan Milik Orang Lain',
                    'kategori' => 'Broken Access Control',
                    'tingkat' => 'pemula',
                    'estimasi_menit' => 10,
                    'skenario' => 'Anda login sebagai pengguna "alice". Aplikasi menampilkan detail pesanan lewat ID. Tujuan Anda: baca pesanan milik admin dan ambil flag dari catatannya.',
                    'method' => 'GET',
                    'endpoint' => 'sandbox/idor/orders',
                    'param' => 'id',
                    'contoh' => '101',
                    'petunjuk' => [
                        'Lihat ID pesanan milik alice, lalu amati polanya.',
                        'Server memeriksa apakah Anda login, tetapi apakah memeriksa pemilik pesanan?',
                    ],
                ],
            ],
        ]);
    }

    // GET /api/v1/sandbox/sqli/products?category=...
    public function sqliProducts()
    {
        if (!$this->authed()) return $this->deny();

        $pdo = new PDO('sqlite::memory:');
        $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
        $pdo->exec('CREATE TABLE products (id INTEGER PRIMARY KEY, name TEXT, category TEXT, price INTEGER, released INTEGER)');

        $rows = [
            ['Smartwatch Pro', 'Gadgets', 1200000, 1],
            ['Earbuds Nano', 'Gadgets', 450000, 1],
            ['Power Bank 20K', 'Gadgets', 300000, 1],
            ['Kaos Hacker', 'Fashion', 120000, 1],
            ['Topi CyberGuard', 'Fashion', 80000, 1],
            ['PROTOTYPE ' . self::FLAGS['sqli'], 'Gadgets', 9999999, 0],
        ];
        $ins = $pdo->prepare('INSERT INTO products (name, category, price, released) VALUES (?,?,?,?)');
        foreach ($rows as $r) $ins->execute($r);

        $cat = (string) $this->request->getGet('category');

        // SENGAJA RENTAN: input digabung langsung ke query.
        $sql = "SELECT id, name, category, price FROM products WHERE category = '" . $cat . "' AND released = 1";

        try {
            $data = $pdo->query($sql)->fetchAll(PDO::FETCH_ASSOC);
            return $this->respond([
                'success' => true,
                'query_dieksekusi' => $sql,
                'total' => count($data),
                'data' => $data,
            ]);
        } catch (\Throwable $e) {
            return $this->respond([
                'success' => false,
                'query_dieksekusi' => $sql,
                'message' => 'Database error: ' . $e->getMessage(),
            ], 500);
        }
    }

    private function orders(): array
    {
        return [
            101 => ['id' => 101, 'pemilik' => 'alice', 'item' => 'Keyboard Mekanik', 'total' => 650000, 'catatan' => 'Kirim sore hari'],
            102 => ['id' => 102, 'pemilik' => 'alice', 'item' => 'Mouse Gaming', 'total' => 350000, 'catatan' => ''],
            103 => ['id' => 103, 'pemilik' => 'bob', 'item' => 'Monitor 24 inci', 'total' => 1800000, 'catatan' => 'Hubungi sebelum kirim'],
            104 => ['id' => 104, 'pemilik' => 'carol', 'item' => 'Webcam HD', 'total' => 500000, 'catatan' => ''],
            105 => ['id' => 105, 'pemilik' => 'admin', 'item' => 'Server Rack', 'total' => 25000000, 'catatan' => 'Kode internal: ' . self::FLAGS['idor']],
        ];
    }

    // GET /api/v1/sandbox/idor/orders  (daftar milik alice)
    public function idorOrders()
    {
        if (!$this->authed()) return $this->deny();

        $mine = array_values(array_filter($this->orders(), fn ($o) => $o['pemilik'] === 'alice'));

        return $this->respond([
            'success' => true,
            'login_sebagai' => 'alice',
            'data' => array_map(fn ($o) => ['id' => $o['id'], 'item' => $o['item'], 'total' => $o['total']], $mine),
        ]);
    }

    // GET /api/v1/sandbox/idor/orders/{id}
    public function idorOrder($id = null)
    {
        if (!$this->authed()) return $this->deny();

        $orders = $this->orders();

        if (!isset($orders[(int) $id])) {
            return $this->failNotFound('Pesanan tidak ditemukan.');
        }

        // SENGAJA RENTAN: tidak memeriksa apakah pesanan milik "alice".
        return $this->respond([
            'success' => true,
            'login_sebagai' => 'alice',
            'data' => $orders[(int) $id],
        ]);
    }

    // POST /api/v1/sandbox/flag  {"lab":"sqli","flag":"CG{...}"}
    public function submitFlag()
    {
        if (!$this->authed()) return $this->deny();

        $p = $this->request->getJSON(true) ?? [];
        $lab = (string) ($p['lab'] ?? '');
        $flag = trim((string) ($p['flag'] ?? ''));

        if (!isset(self::FLAGS[$lab])) {
            return $this->failValidationErrors('Lab tidak dikenal.');
        }

        $ok = hash_equals(self::FLAGS[$lab], $flag);

        return $this->respond([
            'success' => true,
            'benar' => $ok,
            'message' => $ok ? 'Flag benar! Lab selesai.' : 'Flag salah. Coba lagi.',
        ]);
    }
}
