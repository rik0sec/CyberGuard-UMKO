# Fitur Aplikasi — CyberGuard UMKO

Dokumen ini merinci fitur yang tersedia di aplikasi Android dan backend, termasuk perilaku tiap layar utama.

---

## 1. Autentikasi & Akun

### 1.1 Login (`MainActivity`)
- Input: **Email kampus atau NIM** dan **kata sandi**.
- Tersedia tombol tampilkan/sembunyikan kata sandi, tautan "Lupa kata sandi?", dan "Daftar sekarang".
- Validasi lokal: email/NIM dan password wajib diisi.
- Mengirim `POST /auth/login`; token & data pengguna disimpan melalui `SessionManager`; pengguna diarahkan ke Beranda.
- Menangani kekurangan koneksi, pembatasan percobaan, dan pesan kesalahan dari server.

### 1.2 Registrasi (`RegisterActivity`)
- Field: Nama lengkap, Email, NIM, Program studi (spinner 12 prodi UMKO), Semester (1–14), Kata sandi & Ulangi kata sandi.
- Validasi lokal: nama maks. 100, format email, email maks. 100, NIM maks. 20, password minimal 8 karakter, konfirmasi harus sama.
- Backend memvalidasi ulang, menolak NIM/email duplikat, menyimpan akun `belum_terverifikasi`, dan mengirim OTP ke email.
- Jika email gagal dikirim, pengguna tetap diarahkan ke layar OTP untuk meminta kirim ulang.

### 1.3 Verifikasi OTP (`VerifyOtpActivity`)
- Menampilkan email tujuan, input 6 digit, tombol **Verifikasi**, dan tombol **Kirim ulang kode** dengan hitung mundur 60 detik.
- OTP berlaku 5 menit; maksimal 5 percobaan salah; OTP tidak dapat dipakai ulang.
- Jika berhasil, akun menjadi `aktif` dan pengguna diarahkan kembali ke layar login.

### 1.4 Lupa Password (`RecoveryActivity`)
- Meminta OTP reset password ke email terdaftar, verifikasi OTP, lalu menyimpan password baru (minimal 8 karakter).
- Menggunakan `PasswordResetService` di backend.

### 1.5 Logout
- Tombol "Keluar dari akun" di Profil dengan dialog konfirmasi.
- Memanggil `POST /auth/logout` untuk mencabut token di server dan membersihkan sesi lokal.

---

## 2. Beranda (`DashboardActivity`)

- Menampilkan sapan berdasarkan pengguna, program studi & semester.
- Ringkasan **Progres belajar** (modul selesai, lab selesai, rata-rata kuis) dan tombol lanjut belajar.
- **Lanjutkan belajar**: modul berikutnya yang belum selesai.
- **Lab berikutnya**: status lab; bila semua selesai menampilkan ajakan mengulang dari tab Lab.
- **Aktivitas terbaru**: riwayat kuis terbaru dan tautan "Lihat seluruh riwayat kuis".
- **Kartu edukasi** (menggantikan kartu laporan/CSIRT lama):
  - Judul: **"Tingkatkan Keamanan Digitalmu"**
  - Deskripsi singkat panduan keamanan digital sehari-hari
  - Tombol **"Jelajahi Tips"** → membuka tab **Tips Keamanan**
- Footer: *"CyberGuard UMKO · Platform Edukasi Keamanan Siber"*.
- Tidak ada lagi teks, kartu, tombol, atau tautan pelaporan insiden/CSIRT di Beranda maupun navigasi.

---

## 3. Modul Pembelajaran (`ModulesActivity`, `ModuleDetailActivity`)

- Daftar 6 modul terbit:
  1. Pengenalan Keamanan Web (Web Security, pemula)
  2. Mengenali Phishing (Social Engineering, pemula)
  3. Membuat Password yang Kuat (Akun & Password, pemula)
  4. Autentikasi 2 Faktor (2FA) (Akun & Password, pemula)
  5. Cross-Site Scripting (XSS) (Web Security, menengah)
  6. SQL Injection (Web Security, menengah)
- Ringkasan progres belajar (jumlah selesai & persentase).
- **Pencarian materi** lokal berdasarkan judul, kategori, dan deskripsi.
- Filter kategori (Semua, Web Security, Social Engineering, dll.).
- Detail modul: kategori, tingkat, estimasi waktu, status selesai, deskripsi, tujuan pembelajaran, konten materi.
- Tombol **Tandai selesai / Materi selesai** (memperbarui progres via API) dan **Mulai kuis / Buka kuis**.

---

## 4. Kuis (`QuizActivity`, `QuizResultActivity`, `QuizHistoryActivity`)

- Setiap modul memiliki 5 soal pilihan ganda (30 soal untuk 6 modul, masing-masing 4 opsi).
- Pengguna memilih satu jawaban per soal, lalu mengumpulkan kuis.
- Backend menilai jawaban, mengembalikan skor, jumlah benar/salah, dan pembahasan; kunci jawaban tidak dikirim sebelum submit.
- Hasil tersimpan di `quiz_results` dan dapat dilihat di riwayat kuis.

---

## 5. Lab Simulasi (`LabActivity`, `LabDetailActivity`)

- 3 skenario guided lab:
  1. Simulasi Broken Access Control (IDOR) — 5 langkah
  2. Simulasi SQL Injection pada Filter Produk — 5 langkah
  3. Simulasi Reflected XSS pada Pencarian Toko — 4 langkah
- Daftar lab dengan progres, filter status (Semua/Belum/Berjalan/Selesai), dan skor terbaik.
- Alur detail lab:
  - Melihat ringkasan, kategori, tingkat, estimasi waktu, dan alur langkah.
  - **Mulai Lab** membuat attempt baru (`POST /labs/{id}/start`).
  - Langkah bertipe `baca` cukup lanjut; langkah `praktik` menerima jawaban (tidak peka huruf besar/kecil); langkah `mitigasi` pilihan ganda.
  - **Petunjuk** dapat diminta (jumlah petunjuk digunakan tercatat).
  - Jawaban salah memberi umpan balik tanpa membuka kunci; jawaban benar menampilkan output simulasi & penjelasan.
  - Setelah semua langkah selesai, pengguna dapat **Selesaikan Lab**; skor dihitung dari proporsi langkah yang diselesaikan.
  - Panel sandbox khusus (SQLi/IDOR/XSS) tersedia untuk mencoba input secara aman; data yang dipakai adalah data simulasi, bukan data nyata.

---

## 6. Tips Keamanan (`TipsActivity`, `TipsDetailActivity`)

Konten statis di `data/SecurityTipsData.java`:

| Kategori | Jumlah artikel | Contoh topik |
|---|---|---|
| Keamanan Akun | 3 | Kata sandi panjang & unik, menjaga OTP, sesi di perangkat bersama |
| Keamanan Web | 3 | HTTPS & tanda situs aman, tautan/lampiran mencurigakan, input & XSS |
| Keamanan Perangkat | 3 | Pembaruan sistem/aplikasi, kunci layar & enkripsi, izin aplikasi |
| Keamanan Jaringan | 3 | Wi-Fi publik, kata sandi router, verifikasi situs sebelum login |

Perilaku layar:
- Kartu ringkasan berisi **12 tips praktis** dan 4 kategori.
- Chip filter kategori: **Semua**, **Keamanan Akun**, **Keamanan Web**, **Keamanan Perangkat**, **Keamanan Jaringan** (dapat digeser horizontal).
- Header daftar menampilkan jumlah tips sesuai filter (mis. "3 TIPS · KEAMANAN WEB").
- Detail artikel menampilkan kategori, estimasi waktu baca, judul, ringkasan, 2 paragraf pembahasan, **Poin Penting** (3 butir), dan disclaimer etika.
- Tombol kembali mengembalikan ke daftar dengan filter yang sama; state filter tetap terjaga saat berpindah tab (`FLAG_ACTIVITY_REORDER_TO_FRONT`).

---

## 7. Profil (`ProfileActivity`)

- Menampilkan foto profil (dapat diunggah/diganti), nama, NIM, program studi & semester, status verifikasi email, dan statistik belajar (modul selesai, rata-rata kuis).
- **Perbarui data diri**: ubah nama lengkap, program studi, semester (1–14); NIM dan email tidak dapat diubah.
- **Ganti password**: password lama, password baru (min. 8 karakter), konfirmasi; password baru tidak boleh sama dengan yang lama.
- **Keluar dari akun** dengan dialog konfirmasi.

---

## 8. Backend — Fitur yang Dipertahankan

- Endpoint laporan insiden (`/api/v1/reports*`) dan tabel `incident_reports`, `report_categories`, `report_attachments`, `report_status_history` **tetap ada** di backend beserta data yang sudah tersimpan.
- Fitur laporan **tidak ditampilkan di UI Android saat ini**; akses dari Beranda dan menu bawah sudah dihapus/diganti.

---

## 9. Batasan Fitur Saat Ini

- Konten Tips bersifat statis di aplikasi (tidak ada panel admin untuk mengubah tips).
- Belum ada deployment backend publik; aplikasi build debug memerlukan akses ke backend lokal.
- Verifikasi email OTP bergantung pada konfigurasi SMTP yang valid; penerimaan email di inbox bergantung pada penyedia email pengguna.
- APK release bertanda tangan belum dibuat karena keystore dan domain produksi belum tersedia.
