<?php

namespace App\Database\Seeds;

use CodeIgniter\Database\Seeder;
use App\Models\LabScenarioModel;
use App\Models\LabStepModel;

class XssLabSeeder extends Seeder
{
    public function run()
    {
        $scenarioModel = new LabScenarioModel();
        $stepModel = new LabStepModel();

        $scenario = $scenarioModel
            ->where('id', 3)
            ->where('kategori_kerentanan', 'Autentikasi')
            ->first();

        if (!$scenario) {
            echo "Skenario id 3 (Autentikasi) tidak ditemukan. Seeder dihentikan.\n";
            return;
        }

        $scenarioModel->update(3, [
            'judul' => 'Simulasi Reflected XSS pada Pencarian Toko',
            'slug' => 'simulasi-reflected-xss',
            'kategori_kerentanan' => 'Cross-Site Scripting (XSS)',
            'deskripsi' => 'Sebuah toko online menampilkan kembali kata kunci pencarian tanpa di-encode. Pelajari bagaimana input pengguna dapat berubah menjadi JavaScript, lalu tentukan perbaikannya.',
            'tingkat' => 'pemula',
            'estimasi_menit' => 10,
            'status_publikasi' => 'terbit',
            'updated_at' => date('Y-m-d H:i:s'),
        ]);

        $steps = [
            [
                'urutan' => 1,
                'judul' => 'Skenario',
                'tipe_langkah' => 'baca',
                'instruksi' => 'Toko online "CyberShop" punya kolom pencarian. Setelah Anda mencari, halaman menampilkan: "Hasil pencarian untuk: <kata kunci Anda>". Kata kunci dimasukkan langsung ke HTML tanpa pemeriksaan. Ini disebut Reflected XSS: input dipantulkan kembali oleh server dan dijalankan oleh browser korban.',
                'petunjuk' => null,
                'jawaban_diharapkan' => null,
                'respons_simulasi' => null,
                'penjelasan' => 'Reflected XSS biasanya disebarkan lewat tautan berisi payload. Korban yang membuka tautan itu menjalankan skrip penyerang di sesi miliknya.',
            ],
            [
                'urutan' => 2,
                'judul' => 'Uji Input Biasa',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Kirim kata kunci biasa, misalnya "laptop", lewat kolom pencarian di lab. Perhatikan bagian "HTML yang dihasilkan". Di dalam tag HTML apa kata kunci Anda ditempatkan? Jawab dengan nama tag saja (tanpa tanda < >).',
                'petunjuk' => 'Cari tag pembuka tepat sebelum tulisan "Hasil pencarian untuk".',
                'jawaban_diharapkan' => 'h2',
                'respons_simulasi' => 'Input "laptop" tampil sebagai teks biasa di dalam tag h2.',
                'penjelasan' => 'Mengetahui tempat input dimasukkan (konteks HTML) menentukan jenis payload yang bisa dipakai.',
            ],
            [
                'urutan' => 3,
                'judul' => 'Picu JavaScript',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Kirim input yang membuat browser menjalankan fungsi alert. Contoh pola: tag script yang memanggil alert, atau tag gambar dengan atribut onerror. Jika berhasil, sistem menampilkan sebuah flag. Masukkan flag tersebut sebagai jawaban. Payload hanya dianalisis, tidak dijalankan di perangkat Anda.',
                'petunjuk' => 'Input Anda masuk ke dalam HTML. Apa yang terjadi jika input itu berisi tag HTML yang bisa menjalankan skrip?',
                'jawaban_diharapkan' => 'CG{xss_reflected_4b8e}',
                'respons_simulasi' => 'XSS terpicu: browser korban akan menjalankan JavaScript dari input Anda.',
                'penjelasan' => 'Karena server tidak meng-encode input, tanda < dan > dianggap sebagai tag sungguhan. Penyerang nyata dapat mencuri cookie atau sesi, bukan hanya menampilkan alert.',
            ],
            [
                'urutan' => 4,
                'judul' => 'Tentukan Perbaikan',
                'tipe_langkah' => 'mitigasi',
                'instruksi' => 'Perbaikan mana yang paling tepat untuk kerentanan ini?' . "\n"
                    . 'A. Menghapus kata "script" dari input saja' . "\n"
                    . 'B. Melakukan output encoding (misalnya htmlspecialchars) saat menampilkan input' . "\n"
                    . 'C. Menyembunyikan kolom pencarian dari pengguna' . "\n"
                    . 'D. Memakai HTTPS agar input terenkripsi',
                'petunjuk' => 'Pilih perbaikan yang membuat tanda < dan > tidak dianggap sebagai tag.',
                'jawaban_diharapkan' => 'B',
                'respons_simulasi' => 'Dengan output encoding, input ditampilkan sebagai teks dan tidak dijalankan.',
                'penjelasan' => 'Filter kata (blacklist) mudah dilewati, misalnya lewat atribut onerror. Output encoding sesuai konteks adalah perbaikan utama. HTTPS melindungi pengiriman data, bukan penampilannya di halaman.',
            ],
        ];

        $existing = $stepModel
            ->where('scenario_id', 3)
            ->orderBy('urutan', 'ASC')
            ->findAll();

        foreach ($steps as $i => $data) {
            $data['scenario_id'] = 3;
            if (isset($existing[$i])) {
                $stepModel->update((int) $existing[$i]['id'], $data);
            } else {
                $stepModel->insert($data);
            }
        }

        echo "Lab XSS berhasil dipasang (scenario 3, 4 langkah).\n";
    }
}
