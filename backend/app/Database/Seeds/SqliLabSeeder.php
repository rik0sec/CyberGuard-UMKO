<?php

namespace App\Database\Seeds;

use CodeIgniter\Database\Seeder;
use App\Models\LabScenarioModel;
use App\Models\LabStepModel;

class SqliLabSeeder extends Seeder
{
    public function run()
    {
        $scenarioModel = new LabScenarioModel();
        $stepModel = new LabStepModel();

        $scenario = $scenarioModel
            ->where('id', 2)
            ->where('kategori_kerentanan', 'Social Engineering')
            ->first();

        if (!$scenario) {
            echo "Skenario id 2 (Social Engineering) tidak ditemukan. Seeder dihentikan.\n";
            return;
        }

        $scenarioModel->update(2, [
            'judul' => 'Simulasi SQL Injection pada Filter Produk',
            'slug' => 'simulasi-sql-injection',
            'kategori_kerentanan' => 'SQL Injection',
            'deskripsi' => 'Toko online menyaring produk berdasarkan kategori dan menyembunyikan produk yang belum dirilis. Pelajari bagaimana input yang digabung langsung ke query SQL dapat melewati filter tersebut, lalu tentukan perbaikannya.',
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
                'instruksi' => 'Toko online "CyberShop" menampilkan produk berdasarkan kategori. Server menyusun query dengan menggabungkan input langsung ke dalam teks SQL, lalu menambahkan filter "AND released = 1" agar produk yang belum dirilis tidak tampil. Karena input tidak dipisahkan dari perintah SQL, penyerang dapat mengubah makna query. Ini disebut SQL Injection. Lab berjalan di database simulasi dengan data palsu.',
                'petunjuk' => null,
                'jawaban_diharapkan' => null,
                'respons_simulasi' => null,
                'penjelasan' => 'SQL Injection terjadi ketika input pengguna diperlakukan sebagai bagian dari perintah SQL, bukan sebagai data.',
            ],
            [
                'urutan' => 2,
                'judul' => 'Uji Input Biasa',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Kirim kategori "Gadgets" lewat panel. Perhatikan "QUERY YANG DIEKSEKUSI". Berapa jumlah produk yang tampil? Jawab dengan angka saja.',
                'petunjuk' => 'Lihat baris "Total produk" pada hasil.',
                'jawaban_diharapkan' => '3',
                'respons_simulasi' => 'Query berjalan normal: kategori Gadgets dengan filter released = 1 menghasilkan 3 produk.',
                'penjelasan' => 'Memahami bentuk query normal adalah langkah pertama. Input Anda berada di dalam tanda kutip tunggal pada bagian category.',
            ],
            [
                'urutan' => 3,
                'judul' => 'Lewati Filter',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Kirim input yang menutup tanda kutip, membuat kondisi selalu benar, lalu mengabaikan sisa query dengan komentar SQL. Setelah berhasil, berapa total produk yang tampil? Jawab dengan angka saja.',
                'petunjuk' => 'Tutup kutip dengan tanda petik tunggal, tambahkan kondisi OR yang selalu benar, lalu akhiri dengan tanda -- untuk mengomentari sisa query.',
                'jawaban_diharapkan' => '6',
                'respons_simulasi' => 'Filter released = 1 tidak lagi berlaku. Seluruh produk, termasuk yang belum dirilis, ikut tampil.',
                'penjelasan' => 'Tanda -- membuat sisa query (AND released = 1) dianggap komentar. Karena itu filter yang seharusnya melindungi data menjadi tidak berfungsi.',
            ],
            [
                'urutan' => 4,
                'judul' => 'Temukan Produk Tersembunyi',
                'tipe_langkah' => 'praktik',
                'instruksi' => 'Di antara produk yang tampil, ada satu produk prototipe yang seharusnya tidak terlihat. Nama produk itu memuat sebuah flag. Masukkan flag tersebut sebagai jawaban.',
                'petunjuk' => 'Cari produk dengan nama diawali PROTOTYPE. Flag berbentuk CG{...}.',
                'jawaban_diharapkan' => 'CG{sqli_hidden_product_7f3a}',
                'respons_simulasi' => 'Data produk yang belum dirilis berhasil dibaca melalui SQL Injection.',
                'penjelasan' => 'Pada serangan nyata, teknik yang sama dapat membaca data sensitif seperti akun pengguna atau data pribadi.',
            ],
            [
                'urutan' => 5,
                'judul' => 'Tentukan Perbaikan',
                'tipe_langkah' => 'mitigasi',
                'instruksi' => 'Perbaikan mana yang paling tepat untuk kerentanan ini?' . "\n"
                    . 'A. Menghapus tanda kutip tunggal dari input saja' . "\n"
                    . 'B. Memakai prepared statement (query berparameter) sehingga input diperlakukan sebagai data' . "\n"
                    . 'C. Menyembunyikan pesan error dari pengguna saja' . "\n"
                    . 'D. Memakai HTTPS agar input terenkripsi',
                'petunjuk' => 'Pilih perbaikan yang memisahkan perintah SQL dari data input.',
                'jawaban_diharapkan' => 'B',
                'respons_simulasi' => 'Dengan query berparameter, input dibaca sebagai teks biasa dan tidak dapat mengubah struktur query.',
                'penjelasan' => 'Filter karakter mudah dilewati. Prepared statement adalah perbaikan utama. Menyembunyikan error dan HTTPS berguna, tetapi tidak menutup celah injeksi.',
            ],
        ];

        $existing = $stepModel
            ->where('scenario_id', 2)
            ->orderBy('urutan', 'ASC')
            ->findAll();

        foreach ($steps as $i => $data) {
            $data['scenario_id'] = 2;
            if (isset($existing[$i])) {
                $stepModel->update((int) $existing[$i]['id'], $data);
            } else {
                $stepModel->insert($data);
            }
        }

        echo "Lab SQLi berhasil dipasang (scenario 2, 5 langkah).\n";
    }
}
