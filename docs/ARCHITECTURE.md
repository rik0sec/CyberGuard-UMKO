# Arsitektur Sistem — CyberGuard UMKO

Dokumen ini menjelaskan komponen, alur data, struktur database, dan keputusan keamanan CyberGuard UMKO.

---

## 1. Gambaran Umum

```text
┌──────────────────────────────┐        HTTPS/HTTP (JSON)        ┌──────────────────────────────┐
│  Aplikasi Android (Java)     │  Authorization: Bearer <token>  │  REST API (CodeIgniter 4)    │
│  com.rikonugroho.cyberguardumko │ ─────────────────────────────▶ │  PHP 8.2+ / public/index.php │
│                              │                                 │                              │
│  - 5 tab utama               │ ◀───────────────────────────── │  Controllers → Services →    │
│  - ApiClient (HttpURLConnection) │         JSON response       │  Models → MariaDB            │
│  - SessionManager (token)    │                                 │                              │
│  - SecurityTipsData (statis) │                                 │  SMTP (email OTP)            │
└──────────────────────────────┘                                 └──────────────────────────────┘
                                                                                 │
                                                                                 ▼
                                                                       ┌──────────────────┐
                                                                       │ MariaDB          │
                                                                       │ cyberguard_umko  │
                                                                       └──────────────────┘
```

- **Android** tidak pernah mengakses database secara langsung. Semua data dinamis diambil melalui REST API.
- **Tips Keamanan** (12 artikel, 4 kategori) dibundel statis di aplikasi (`data/SecurityTipsData.java`) sehingga tetap dapat dibaca meski backend tidak tersedia.
- **Backend** memakai CodeIgniter 4 dengan pola Controller → Service → Model. Tidak ada panel admin web yang dibuat.

---

## 2. Struktur Aplikasi Android

Lokasi: `app/src/main/java/com/rikonugroho/cyberguardumko/`

| Kelas | Peran |
|---|---|
| `MainActivity` | Layar login (email/NIM + password), tautan ke registrasi & lupa password |
| `RegisterActivity` | Formulir registrasi mahasiswa (nama, email, NIM, prodi, semester, password) |
| `VerifyOtpActivity` | Input OTP 6 digit, hitung mundur kirim ulang 60 detik |
| `RecoveryActivity` | Alur lupa password (minta OTP reset, verifikasi, password baru) |
| `DashboardActivity` | Beranda: salam, ringkasan progres, modul lanjutan, lab berikutnya, aktivitas kuis, kartu edukasi "Tingkatkan Keamanan Digitalmu" + tombol "Jelajahi Tips", footer edukasi |
| `ModulesActivity` | Daftar modul, pencarian lokal (judul/kategori/deskripsi), filter kategori |
| `ModuleDetailActivity` | Detail materi, tujuan pembelajaran, konten, tombol kuis & tandai selesai |
| `QuizActivity` / `QuizResultActivity` / `QuizHistoryActivity` | Pengerjaan kuis, hasil, riwayat kuis |
| `LabActivity` | Daftar lab simulasi dengan filter status & progres |
| `LabDetailActivity` | Detail guided lab, langkah interaktif, petunjuk, panel sandbox (SQLi/IDOR/XSS) |
| `TipsActivity` | Daftar Tips Keamanan dengan filter 4 kategori |
| `TipsDetailActivity` | Detail artikel: ringkasan, 2 paragraf, 3 poin penting, disclaimer etika |
| `ProfileActivity` | Profil pengguna, ubah data diri, ganti foto, ubah password, logout |
| `ReportActivity` | Kode lama laporan insiden dipertahankan di source/manifest, namun **tidak dapat diakses dari UI** |
| `network/ApiClient`, `network/ApiConfig` | Klien HTTP JSON dan satu sumber alamat API (`BuildConfig.API_BASE_URL`) |
| `util/SessionManager` | Menyimpan Bearer token & data pengguna di SharedPreferences |
| `util/BottomNavHelper` | Navigasi 5 tab dengan `FLAG_ACTIVITY_REORDER_TO_FRONT` agar state tab terjaga |
| `ui/CgActivity`, `ui/Ui` | Scaffold edge-to-edge, app bar, bottom navigation, helper design system |

### Navigasi

- 5 tab bawah: **Beranda**, **Modul**, **Lab**, **Tips Keamanan**, **Profil**.
- Kembali ke tab sebelumnya memakai `FLAG_ACTIVITY_REORDER_TO_FRONT` sehingga state Activity (mis. filter Tips) tidak hilang.
- Tombol "Jelajahi Tips" di Beranda membuka `TipsActivity`.

---

## 3. Struktur Backend

Lokasi: `backend/`

```text
backend/
├── app/
│   ├── Config/            # Konfigurasi CI4 (Routes, Database, Email, dll.)
│   ├── Controllers/Api/   # Auth, Profile, Dashboard, LearningModule, Quiz, Lab, IncidentReport, LabSandbox, XssSandbox
│   ├── Models/            # Model tabel (User, ApiToken, EmailVerification, Quiz, Lab, Report, dll.)
│   ├── Services/          # AuthService, RegistrationService, OtpService, OtpEmailService, PasswordResetService
│   ├── Commands/          # Perintah CLI uji SMTP (email:test, otp:test)
│   └── Database/          # Seeder sandbox SQLi/IDOR/XSS
├── database/schema.sql    # DDL skema database (tanpa data)
├── public/                # Document root (index.php, .htaccess, uploads)
├── tests/                 # PHPUnit bawaan
├── writable/              # Cache, log, sesi, upload runtime (diabaikan Git)
├── .env.example           # Contoh konfigurasi (placeholder)
└── composer.json          # Dependensi: codeigniter4/framework ^4.7, PHP ^8.2
```

### Pembagian tanggung jawab

- **Controller** (`App\Controllers\Api\*`): validasi request/autentikasi Bearer token, memanggil service/model, mengembalikan JSON.
- **Service**:
  - `AuthService` — login email/NIM, pembuatan & validasi Bearer token (disimpan sebagai SHA-256), logout (revoke).
  - `RegistrationService` — validasi pendaftaran, pembuatan user + OTP, pengiriman email, verifikasi OTP, kirim ulang OTP.
  - `OtpService` — pembuatan kode 6 digit, hash bcrypt, TTL 5 menit, batas percobaan, cooldown.
  - `OtpEmailService` — menyusun & mengirim email OTP melalui SMTP.
  - `PasswordResetService` — alur lupa password berbasis OTP.
- **Model**: akses tabel melalui Query Builder CI4.

### Daftar endpoint utama (`/api/v1`)

| Method | Path | Auth | Fungsi |
|---|---|---|---|
| POST | `/auth/register` | — | Registrasi akun + kirim OTP |
| POST | `/auth/verify-otp` | — | Verifikasi email dengan OTP |
| POST | `/auth/resend-otp` | — | Kirim ulang OTP verifikasi |
| POST | `/auth/login` | — | Login email/NIM + password → Bearer token |
| GET | `/auth/me` | Bearer | Data pengguna yang sedang login |
| POST | `/auth/logout` | Bearer | Cabut token |
| POST | `/auth/forgot-password` | — | Minta OTP reset password |
| POST | `/auth/verify-reset-otp` | — | Verifikasi OTP reset password |
| POST | `/auth/reset-password` | — | Menyimpan password baru |
| GET/PUT | `/profile` | Bearer | Ambil / ubah data profil |
| POST | `/profile/photo` | Bearer | Unggah foto profil |
| POST | `/profile/change-password` | Bearer | Ganti password (verifikasi password lama) |
| GET | `/dashboard` | Bearer | Ringkasan dashboard |
| GET | `/modules` | Bearer | Daftar modul + progres |
| GET | `/modules/{id}` | Bearer | Detail modul |
| GET/PUT | `/modules/{id}/progress` | Bearer | Ambil / ubah progres modul |
| GET | `/modules/{id}/quiz` | Bearer | Soal kuis modul (tanpa kunci jawaban) |
| POST | `/modules/{id}/quiz/submit` | Bearer | Kumpulkan jawaban kuis |
| GET | `/quiz/history` | Bearer | Riwayat hasil kuis pengguna |
| GET | `/quiz/results/{id}` | Bearer | Detail hasil kuis |
| GET | `/labs` | Bearer | Daftar lab + progres |
| GET | `/labs/{id}` | Bearer | Detail skenario lab + langkah |
| POST | `/labs/{id}/start` | Bearer | Mulai percobaan lab |
| GET | `/labs/attempts/{id}` | Bearer | Progres percobaan lab |
| POST | `/labs/attempts/{id}/steps/{stepId}` | Bearer | Kirim jawaban / minta petunjuk |
| POST | `/labs/attempts/{id}/finish` | Bearer | Selesaikan lab |
| GET | `/sandbox/labs`, `/sandbox/sqli/products`, `/sandbox/idor/orders/{id}`, `/sandbox/xss/search` | Bearer | Endpoint sandbox rentan terkendali (data simulasi) |
| POST | `/sandbox/flag` | Bearer | Validasi flag sandbox |
| GET/POST/PUT | `/reports*` | Bearer | Endpoint laporan insiden dipertahankan (tidak dipakai UI saat ini) |

Catatan keamanan sandbox: endpoint sandbox sengaja rentan untuk pembelajaran, hanya beroperasi pada data simulasi (produk/order palsu), dibatasi autentikasi Bearer, dan tidak menyentuh data pengguna nyata. Payload XSS tidak dieksekusi di perangkat; server hanya menganalisis pola sebagai teks.

---

## 4. Alur Autentikasi & OTP

```text
Registrasi:
Client → POST /auth/register → validasi → INSERT users (belum_terverifikasi)
                                      → INSERT email_verifications (hash OTP, expires_at = now+5m)
                                      → SMTP kirim OTP
                                      → respons 201 (atau email_pending bila SMTP gagal)

Verifikasi:
Client → POST /auth/verify-otp {email, otp}
       → cari akun & verifikasi aktif
       → cek kedaluwarsa, cek attempt_count < 5
       → password_verify(otp, kode_hash)
         ├─ salah: attempt_count++ → 400 "Kode OTP salah."
         └─ benar: users.status='aktif', email_verified_at=now, email_verifications.used_at=now
                   → 200 "Email berhasil diverifikasi..."
                   → OTP tidak dapat dipakai ulang

Login:
Client → POST /auth/login {identifier, password}
       → cari user by email atau NIM → password_verify → cek status='aktif'
       → buat token acak (disimpan hash SHA-256, TTL 7 hari)
       → 200 {token, expires_at, user}
```

Aturan OTP (`App\Services\OtpService`):

| Parameter | Nilai |
|---|---|
| Panjang OTP | 6 digit numerik acak (`random_int`) |
| Penyimpanan | `password_hash()` (bcrypt) — tidak pernah plaintext |
| Masa berlaku (TTL) | 5 menit (zona waktu Asia/Jakarta) |
| Maksimal percobaan salah | 5 kali; percobaan berikutnya diblokir sampai kirim ulang |
| Jeda kirim ulang | 60 detik (kecuali pengiriman terakhir gagal, `last_sent_at = NULL`) |
| Replay | Ditolak untuk akun yang sudah aktif / OTP yang sudah dipakai |

Logging: kegagalan pengiriman OTP hanya mencatat nama kelas exception; password, OTP, token, dan kredensial SMTP tidak ditulis ke log.

---

## 5. Database

Skema lengkap tanpa data tersedia di [`backend/database/schema.sql`](../backend/database/schema.sql). Tabel utama:

| Kelompok | Tabel |
|---|---|
| Akun & autentikasi | `users`, `api_tokens`, `email_verifications`, `password_resets`, `login_attempts`, `audit_logs` |
| Pembelajaran | `learning_modules`, `module_progress`, `quiz_questions`, `quiz_options`, `quiz_results` |
| Lab simulasi | `lab_scenarios`, `lab_steps`, `lab_attempts` |
| Laporan (dipertahankan) | `incident_reports`, `report_categories`, `report_attachments`, `report_status_history` |

Karakteristik penting:
- Foreign key `ON DELETE CASCADE` pada data milik pengguna (token, verifikasi, progres, hasil kuis, attempt lab) sehingga penghapusan akun uji membersihkan data terkait.
- Hash password/OTP memakai bcrypt; token disimpan dalam bentuk hash SHA-256.
- Kolom `email_verifications.last_sent_at` nullable agar pengiriman ulang dapat segera dilakukan bila SMTP gagal.
- Waktu aplikasi ditulis dalam zona Asia/Jakarta oleh PHP; MariaDB memakai UTC untuk `DEFAULT current_timestamp()`, sehingga logika waktu OTP dibandingkan di sisi PHP dengan zona yang konsisten.

---

## 6. Keamanan Transport & Build

- Build debug menggunakan HTTP ke backend lokal untuk pengembangan (`http://192.168.1.20:8080/api/v1/`).
- Build release wajib HTTPS publik. Properti Gradle `cgReleaseApiBaseUrl` diverifikasi task `verifyReleaseApiConfig`: menolak kosong, non-HTTPS, localhost, IP privat (`10.*`, `172.16-31.*`, `192.168.*`, `127.*`), dan domain `.local`.
- `network_security_config.xml` mengizinkan cleartext hanya untuk kebutuhan pengembangan lokal; release diarahkan ke HTTPS.
- Tidak ada kredensial yang dibundel dalam APK; token sesi hanya tersimpan di perangkat setelah login berhasil.
