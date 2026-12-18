<?php

namespace App\Database\Seeds;

use CodeIgniter\Database\Seeder;
use App\Models\LabScenarioModel;
use App\Models\LabStepModel;

class IdorLabSeeder extends Seeder
{
    public function run()
    {
        $scenarioModel = new LabScenarioModel();
        $stepModel = new LabStepModel();

        $scenario = $scenarioModel
            ->where('id', 1)
            ->where('kategori_kerentanan', 'Broken Access Control')
            ->first();

        if (!$scenario) {
            echo "Skenario id 1 (Broken Access Control) tidak ditemukan. Seeder dihentikan.\n";
            return;
        }

        $scenarioModel->update(1, [
            'judul' => 'Simulasi Broken Access Control (IDOR)',
            'deskripsi' => 'Aplikasi pesanan menampilkan detail pesanan lewat ID di URL tanpa memeriksa pemiliknya. Pelajari bagaimana mengubah ID dapat membuka data milik pengguna lain, lalu tentukan perbaikannya.',
            'tingkat' => 'pemula',
            'estimasi_menit' => 12,
            'status_publikasi' => 'terbit',
            'updated_at' => date('Y-m-d H:i:s'),
        ]);

        $steps = [
            [
                'urutan' => 1,
                'judul' => 'Skenario',
                'tipe_langkah' => 'baca',
                'instruksi' => 'Anda login sebagai pengguna "alice" di aplikasi toko online. Aplikasi menampilkan detail pesanan lewat ID, misalnya /orders/101. Server memeriksa bahwa Anda sudah login, tetapi belum tentu memeriksa apakah pesanan itu milik Anda. Kelemahan ini disebut IDOR (Insecure Direct Object Reference), salah satu bentuk Broken Access Control. Lab berjalan dengan data palsu.',
                'petunjuk' => null,
                'jawaban_diharapkan' => null,
                'respons_simulasi' => null,
                'penjelasan' => 'IDOR terjadi ketika aplikasi memakai ID objek dari pengguna tanpa memverifikasi hak aksesnya.',
            ],
            [
                'urutan' => 2,
                'judul' => 'Lihat Pesanan Sendiri',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Tekan "Lihat Pesanan Saya" di panel. Berapa jumlah pesanan milik alice? Jawab dengan angka saja.',
                'petunjuk' => 'Hitung baris pada daftar pesanan. Perhatikan juga pola ID-nya.',
                'jawaban_diharapkan' => '2',
                'respons_simulasi' => 'Alice memiliki 2 pesanan dengan ID berurutan (101 dan 102).',
                'penjelasan' => 'ID yang berurutan dan mudah ditebak membuat penyerang mudah mencoba ID lain.',
            ],
            [
                'urutan' => 3,
                'judul' => 'Ubah ID Pesanan',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Masukkan ID 103 di panel lalu tekan "Buka Pesanan". Siapa pemilik pesanan tersebut? Jawab dengan nama saja.',
                'petunjuk' => 'Lihat kolom pemilik pada hasil.',
                'jawaban_diharapkan' => 'bob',
                'respons_simulasi' => 'Server mengembalikan pesanan milik bob padahal Anda login sebagai alice.',
                'penjelasan' => 'Server tidak memeriksa kepemilikan, sehingga data pengguna lain dapat dibaca hanya dengan mengubah angka ID.',
            ],
            [
                'urutan' => 4,
                'judul' => 'Temukan Pesanan Admin',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Coba ID lain sampai menemukan pesanan milik admin. Catatan pesanan itu memuat sebuah flag. Masukkan flag tersebut sebagai jawaban.',
                'petunjuk' => 'ID pesanan berada di rentang 101 sampai 105. Flag berbentuk CG{...}.',
                'jawaban_diharapkan' => 'CG{idor_admin_order_9c21}',
                'respons_simulasi' => 'Pesanan milik admin berhasil dibaca melalui IDOR.',
                'penjelasan' => 'Pada aplikasi nyata, celah ini dapat membocorkan data pribadi, transaksi, atau dokumen pengguna lain.',
            ],
            [
                'urutan' => 5,
                'judul' => 'Tentukan Perbaikan',
                'tipe_langkah' => 'mitigasi',
                'instruksi' => 'Perbaikan mana yang paling tepat untuk kerentanan ini?' . "\n"
                    . 'A. Mengganti ID berurutan dengan ID acak saja' . "\n"
                    . 'B. Memeriksa di server bahwa pesanan milik pengguna yang login sebelum menampilkannya' . "\n"
                    . 'C. Menyembunyikan ID pesanan dari tampilan' . "\n"
                    . 'D. Memakai HTTPS agar ID terenkripsi',
                'petunjuk' => 'Pilih perbaikan yang memverifikasi hak akses di sisi server.',
                'jawaban_diharapkan' => 'B',
                'respons_simulasi' => 'Dengan pemeriksaan kepemilikan, permintaan ke pesanan milik orang lain ditolak.',
                'penjelasan' => 'ID acak hanya mempersulit penebakan, bukan menutup celah. Perbaikan utamanya adalah otorisasi di server pada setiap permintaan.',
            ],
        ];

        $existing = $stepModel
            ->where('scenario_id', 1)
            ->orderBy('urutan', 'ASC')
            ->findAll();

        foreach ($steps as $i => $data) {
            $data['scenario_id'] = 1;
            if (isset($existing[$i])) {
                $stepModel->update((int) $existing[$i]['id'], $data);
            } else {
                $stepModel->insert($data);
            }
        }

        echo "Lab IDOR berhasil dipasang (scenario 1, 5 langkah).\n";
    }
}
