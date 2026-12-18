# Laporan Pengujian — CyberGuard UMKO

Dokumen ini merangkum pengujian yang dilakukan terhadap backend REST API, aplikasi Android (UI pada perangkat fisik), serta pemeriksaan keamanan. Semua pengujian menggunakan data uji sementara yang kemudian dibersihkan; tidak ada akun mahasiswa asli yang diubah atau dihapus.

- **Tanggal pengujian:** 18 Desember 2026
- **Perangkat uji:** HP Android fisik melalui ADB (identitas perangkat disamarkan)
- **Backend:** CodeIgniter 4.7.6 + MariaDB lokal (`192.168.1.20:8080`)
- **APK diuji:** debug build `com.rikonugroho.cyberguardumko` v1.0 (versionCode 1)

---

## 1. Ringkasan Hasil

| Area | Hasil | Catatan |
|---|---|---|
| Uji API E2E (registrasi, OTP, login, profil, password, modul, kuis, lab, sandbox, logout) | **Lulus** | 87/87 pemeriksaan lulus (lihat bagian 2) |
| Uji UI Android pada perangkat | **Lulus** | Lihat bagian 3 |
| Build APK debug | **Berhasil** | `assembleDebug` sukses, APK terpasang & berjalan |
| Pemeriksaan crash | **0 FATAL EXCEPTION** | Logcat dibersihkan sebelum tiap sesi uji |
| Pemeriksaan kebocoran rahasia di repo | **Bersih** | Tidak ada `.env`, token, OTP, keystore, atau foto pengguna di repo |
| Penerimaan OTP di kotak masuk email | **Tidak dapat diverifikasi** | SMTP menerima pengiriman (API sukses), tetapi kotak masuk tidak dapat diakses dari lingkungan pengujian |

---

## 2. Pengujian Backend / API E2E

Skrip uji API menjalankan alur nyata terhadap backend lokal dengan akun demo sementara. Kata sandi, OTP, dan token tidak dicetak ke log.

### 2.1 Registrasi & Validasi
- Registrasi dengan payload kosong, email tidak valid, password < 8 karakter, program studi tidak dikenal, semester 0/15, NIM > 20 karakter, nama > 100 karakter, email > 100 karakter → **ditolak (HTTP 400)** dan tidak membuat akun.
- Registrasi valid → **HTTP 201**, akun tersimpan dengan status `belum_terverifikasi`.
- Password tersimpan sebagai hash bcrypt (`$2y$...`), bukan plaintext.
- OTP tersimpan sebagai hash bcrypt dengan `attempt_count = 0`, `used_at = NULL`, TTL ± 300 detik (terukur 300–301 detik).

### 2.2 OTP & Pengiriman Email
- Pengiriman OTP saat registrasi melalui SMTP berhasil pada level API (server SMTP menerima pengiriman). **Isi kotak masuk tidak dapat diverifikasi** karena tidak ada akses ke inbox email uji.
- Login sebelum verifikasi → **ditolak** ("Akun belum aktif atau belum terverifikasi").
- Permintaan kirim ulang dalam cooldown 60 detik → **ditolak** dengan pesan "Tunggu … detik".
- 5 kali OTP salah → **ditolak**, `attempt_count` menjadi 5; percobaan ke-6 → **diblokir** ("Batas percobaan OTP tercapai").
- Untuk melanjutkan pengujian secara terkontrol (transparan), kode OTP pada baris verifikasi akun uji di-reset ke kode uji yang diketahui, lalu:
  - OTP salah → ditolak, `attempt_count` naik.
  - OTP benar → **berhasil**, akun menjadi `aktif`, `email_verified_at` terisi, OTP ditandai `used_at`.
  - Verifikasi ulang (replay) → **ditolak** ("Email sudah terverifikasi").
  - Kirim ulang OTP untuk akun aktif → **ditolak** ("Akun sudah terverifikasi").
- Uji OTP kedaluwarsa (akun sementara dengan `expires_at` di masa lalu) → **ditolak** ("OTP sudah kedaluwarsa").

### 2.3 Login, Token & Logout
- Login dengan email + password → **HTTP 200**, mengembalikan Bearer token.
- Token di database disimpan sebagai hash SHA-256 (bukan token mentah).
- `GET /auth/me` dengan token valid → data pengguna tanpa `password_hash`; tanpa token → **401**.
- Login dengan NIM → **berhasil**.
- Login password salah → **ditolak**.
- Logout → **berhasil**; token yang sudah logout → **401**.

### 2.4 Profil & Ubah Password
- `GET /profile` → data pengguna.
- `PUT /profile` (nama, program studi, semester) → **berhasil** dan tersimpan di database.
- `PUT /profile` invalid (semester 99, field asing `foo`, nama kosong) → **HTTP 400**.
- Ubah password: password lama salah, konfirmasi tidak cocok, password < 8 karakter, password baru sama dengan lama → semuanya **ditolak (400)**.
- Ubah password valid → **berhasil**; login dengan password lama **ditolak**, login dengan password baru **berhasil**.

### 2.5 Modul & Progres
- `GET /modules` → 6 modul; detail semua modul dapat dimuat; ID tidak ada → **404**.
- `GET /modules/1/progress` → berhasil.
- `PUT /progress` status `berjalan` lalu `selesai` → berhasil; `completed_at` terisi.
- Status tidak valid (`ngawur`) dan field asing → **ditolak (400)**.

### 2.6 Kuis
- `GET /modules/1/quiz` → 5 soal, masing-masing 4 opsi; kunci jawaban tidak dikirim ke klien.
- Submit jawaban tidak lengkap → **ditolak (400)**.
- Submit 5 jawaban benar → **skor 100**, tersimpan di `quiz_results`.
- Riwayat kuis memuat hasil baru; detail hasil dapat diambil; ID tidak ada → **404**.

### 2.7 Lab Simulasi
- `GET /labs` → 3 lab; detail lab 1 memuat 5 langkah dan **tidak membocorkan** `jawaban_diharapkan`.
- Mulai lab → attempt baru dibuat (`berjalan`), langkah aktif urutan 1.
- Langkah baca → selesai dan lanjut ke langkah 2.
- Jawaban salah → umpan balik "belum tepat" dan `jumlah_percobaan` bertambah.
- Minta petunjuk → petunjuk dikembalikan dan `jumlah_petunjuk` bertambah.
- Jawaban benar langkah 2–5 (IDOR) → lanjut langkah, semua langkah selesai.
- `finish` → status `selesai`, skor 100, `jumlah_percobaan = 6`, `jumlah_petunjuk = 1`.
- `finish` dua kali → **ditolak (400)**.

### 2.8 Sandbox Lab
- `GET /sandbox/labs` → 2 lab sandbox (SQLi, IDOR) + XSS.
- Query SQLi normal, daftar pesanan IDOR → berhasil.
- Pencarian XSS dengan payload `<script>alert(1)</script>` → `xss_terpicu = true` dan flag simulasi dikembalikan (hanya di lingkungan simulasi).
- Submit flag SQLi benar → **berhasil**.

### 2.9 Pembersihan Data Uji
- Akun demo dihapus dari database; karena foreign key cascade, data verifikasi, token, progres, hasil kuis, dan attempt lab milik akun uji ikut terhapus.
- Jumlah baris database kembali ke kondisi awal: **3 user**, **3 email_verifications**, **39 api_tokens** (38 token baseline + 1 token sesi login aktif mahasiswa pemilik perangkat yang dipulihkan setelah pengujian), **5 module_progress**, **8 quiz_results**, **23 lab_attempts**, **0 login_attempts**, **0 audit_logs**.

**Hasil eksekusi akhir skrip:** `SUMMARY: 87 passed, 0 failed, total 87`.

---

## 3. Pengujian UI Android (Perangkat Fisik)

**Perangkat:** HP Android fisik melalui ADB (identitas perangkat disamarkan)  
**APK diuji:** `apk/CyberGuard-UMKO-v1.0-debug.apk` (7.625.696 byte, SHA-256 `2fbfaf79092ec3a47e574dca6ad43fa157cf70e6c205965ca5166224728f673c`)  
**Lingkungan:** backend lokal aktif di `192.168.1.20:8080`; sesi mahasiswa existing (pemilik perangkat) dipakai untuk uji Beranda/Tips/Modul/Lab tanpa mengubah data; akun demo sementara (data fiktif) dibuat untuk uji registrasi–logout dan kemudian dihapus.

### 3.1 Beranda
- Teks/unsur laporan insiden, CSIRT, "Buat laporan", dan ajakan pelaporan **tidak ditemukan** di Beranda maupun navigasi.
- Kartu **PUSAT EDUKASI — "Tingkatkan Keamanan Digitalmu"** dengan deskripsi dan tombol **"Jelajahi Tips"** tampil; footer "CyberGuard UMKO · Platform Edukasi Keamanan Siber".
- Menekan **Jelajahi Tips** membuka `TipsActivity`.

### 3.2 Tips Keamanan
- Daftar memuat **12 tips** dalam 4 kategori (Keamanan Akun, Keamanan Web, Keamanan Perangkat, Keamanan Jaringan).
- Filter "Keamanan Web" menampilkan **3 tips** ("3 TIPS · KEAMANAN WEB"); kategori Akun/Perangkat/Jaringan masing-masing 3 tips.
- Detail artikel "Kenali HTTPS dan tanda situs aman" menampilkan ringkasan, 2 paragraf, poin penting, dan disclaimer etika.
- Kembali dari detail mempertahankan filter "Keamanan Web"; perpindahan tab lalu kembali ke Tips tetap mempertahankan state filter.

### 3.3 Modul & Kuis
- Daftar menampilkan 6 modul, ringkasan progres, dan filter kategori.
- Pencarian "phishing" menampilkan modul "Mengenali Phishing"; detail modul menampilkan tujuan pembelajaran, materi, tombol **Mulai kuis/Buka kuis** (5 soal, 4 opsi, tanpa kunci jawaban).
- Dengan akun demo: menekan **Tandai selesai** mengubah tombol menjadi "Materi selesai" dan "Buka kuis", serta menyimpan `module_progress` modul 2 berstatus `selesai` dengan `completed_at` di database.

### 3.4 Lab Simulasi
- Daftar menampilkan 3 lab; filter status "Semua (3)", "Belum (3)", "Berjalan (0)" berfungsi.
- Detail "Simulasi Reflected XSS pada Pencarian Toko" menampilkan 4 langkah dan tombol **Mulai Lab**.
- Menekan **Mulai Lab** membuat attempt (`scenario_id=3`, status `berjalan`) dan membuka **LANGKAH 1 DARI 4** (BACA); menekan **Lanjut** memajukan ke langkah berikutnya (`current_step_id=10`, `jumlah_percobaan=1`); daftar lab menampilkan "Berjalan (1)".

### 3.5 Registrasi, OTP, Login, Profil, Ubah Password, Logout (Akun Demo)
- **Validasi lokal registrasi:** konfirmasi kata sandi tidak cocok (14 vs 13 karakter) → permintaan ditolak, tetap di `RegisterActivity`, tidak ada akun terbuat.
- **Registrasi valid via UI:** data akun demo fiktif (nama, email `@example.com`, dan NIM sementara), prodi Sistem Teknologi Informasi, semester 1 → akun tersimpan `belum_terverifikasi` dan layar **Verifikasi email** tampil dengan tombol "Kirim ulang kode (…)"; email tujuan tampil sesuai.
- **Verifikasi OTP via UI:**
  - Kode OTP salah → ditolak, tetap di `VerifyOtpActivity`, `attempt_count` naik menjadi 1.
  - Kode OTP benar (kode uji terkontrol) → **berhasil**; akun menjadi `aktif`, `email_verified_at` dan `used_at` terisi, aplikasi kembali ke layar login.
  - *Catatan transparansi:* kode OTP benar pada akun demo disetel secara terkontrol di database (hash bcrypt) karena inbox email tidak dapat diakses dari lingkungan pengujian. Pengiriman SMTP saat registrasi tetap dipanggil dan diterima server SMTP.
- **Login via UI:**
  - Password salah → pesan **"Email/NIM atau password tidak sesuai."** tampil, tetap di `MainActivity`.
  - Password benar → masuk `DashboardActivity`: sapaan pengguna, ringkasan 0/6 modul, 0/3 lab.
- **Edit profil via UI:** semester diubah 1 → 2 lalu **Simpan perubahan** → profil menampilkan "Sistem Teknologi Informasi • Semester 2" dan database menyimpan `semester=2`.
- **Ubah password via UI:** password lama → password baru (minimal 8 karakter, konfirmasi sama) → **Ganti password** berhasil. Verifikasi API: login dengan password lama **401**, login dengan password baru **200**; token sementara di-logout kembali.
- **Logout via UI:** tombol "Keluar dari akun" membuka dialog konfirmasi "Keluar dari akun?" dengan tombol Batal/Keluar; konfirmasi Keluar membersihkan sesi lokal dan mencabut token di server.
- **Pemulihan sesi:** setelah pengujian, sesi mahasiswa pemilik perangkat aktif kembali di `DashboardActivity` dengan token login baru yang valid; data mahasiswa asli tidak diubah.

### 3.6 Pemeriksaan Crash
- Crash buffer perangkat diperiksa: **0 kejadian** `Process: com.rikonugroho.cyberguardumko` / FATAL EXCEPTION dari aplikasi CyberGuard UMKO.
- Terdapat 1 laporan crash pada crash buffer dari **alat uji `uiautomator`** (`UiAutomationService ... already registered!`), bukan dari aplikasi. Hal ini tidak memengaruhi aplikasi.

### 3.7 Screenshot
Screenshot final (akun demo, tanpa data pribadi) tersedia di folder [`screenshots/`](../screenshots/): login, registrasi, beranda, kartu edukasi, daftar & filter & detail Tips, daftar & detail Modul, daftar & detail & langkah Lab, profil, edit profil, dan dialog keluar.

---

## 4. Pemeriksaan Keamanan & Kebersihan Repositori

- File `.env` asli tidak disalin ke repositori; hanya `.env.example` berisi placeholder.
- Keystore, `keystore.properties`, `local.properties`, log runtime, cache, `vendor/`, dan foto profil pengguna tidak masuk repositori.
- `backend/database/schema.sql` hanya berisi DDL (tanpa `INSERT` data pengguna).
- Log backend tidak memuat password, OTP, token, atau kredensial SMTP.
- `.gitignore` root dan backend mengabaikan `.env`, keystore, build/cache, log, dan upload pengguna.
- APK debug final tidak memuat kredensial; hanya alamat API debug dan izin `INTERNET`.

---

## 5. Cara Mengulang Pengujian

```bash
# Backend unit/session (aman, tanpa database khusus)
cd backend
vendor/bin/phpunit tests/unit/HealthTest.php tests/session/ExampleSessionTest.php

# Android unit test
./gradlew :app:testDebugUnitTest

# Build & install APK debug
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Pengujian UI manual: gunakan akun demo (jangan akun asli), jalankan backend lokal, lalu ikuti urutan fitur pada bagian 3 dokumen ini atau naskah video di [SCRIPT_VIDEO_DEMO.md](SCRIPT_VIDEO_DEMO.md).
