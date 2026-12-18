# CyberGuard UMKO

**Repositori:** https://github.com/rik0sec/CyberGuard-UMKO

**CyberGuard UMKO** adalah platform edukasi keamanan siber untuk mahasiswa Universitas Muhammadiyah Kotabumi (UMKO). Proyek ini terdiri dari aplikasi Android native (Java) dan REST API backend (CodeIgniter 4 + MariaDB) dengan verifikasi akun melalui kode OTP email.

Aplikasi berfokus pada pembelajaran yang aman dan etis: materi terstruktur, kuis, simulasi lab di lingkungan sandbox, serta **Tips Keamanan** yang dapat dibaca tanpa bergantung pada server.

---

## Preview Aplikasi

Screenshot berikut diambil dari aplikasi Android CyberGuard UMKO menggunakan akun demo fiktif:

<table>
  <tr>
    <td align="center" width="33%">
      <img src="screenshots/03_beranda.png" width="260" alt="Beranda CyberGuard UMKO"><br>
      <b>Beranda</b>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/08_modul_pembelajaran.png" width="260" alt="Daftar Modul Pembelajaran"><br>
      <b>Modul</b>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/12_lab_langkah.png" width="260" alt="Langkah Guided Lab"><br>
      <b>Guided Lab</b>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="screenshots/05_tips_keamanan.png" width="260" alt="Daftar Tips Keamanan"><br>
      <b>Tips Keamanan</b>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/13_profil.png" width="260" alt="Profil Pengguna"><br>
      <b>Profil</b>
    </td>
    <td align="center" width="33%"></td>
  </tr>
</table>

Screenshot lengkap (login, registrasi, detail modul, detail lab, detail tips, edit profil, dan dialog keluar) tersedia di folder [`screenshots/`](screenshots/).

---

## 1. Fitur Utama

| Area | Fitur |
|---|---|
| Akun | Registrasi mahasiswa (NIM, nama, email, program studi, semester), verifikasi OTP email, kirim ulang OTP, login email/NIM, lupa & reset password, logout |
| Beranda | Ringkasan progres belajar, modul yang perlu dilanjutkan, lab berikutnya, aktivitas terbaru, kartu edukasi **"Tingkatkan Keamanan Digitalmu"** dengan tombol **"Jelajahi Tips"** |
| Modul | 6 modul keamanan siber, pencarian materi, filter kategori, detail materi, tandai selesai, progres belajar |
| Kuis | 5 soal per modul, penilaian otomatis, riwayat kuis, detail hasil |
| Lab Simulasi | 3 skenario guided lab (Broken Access Control/IDOR, SQL Injection, Reflected XSS) di sandbox dengan data simulasi, petunjuk, langkah praktik, mitigasi, dan flag |
| Tips Keamanan | 12 artikel statis dalam 4 kategori (Keamanan Akun, Keamanan Web, Keamanan Perangkat, Keamanan Jaringan), filter kategori, halaman detail, poin penting |
| Profil | Lihat/ubah data diri (nama, program studi, semester), unggah foto profil, ubah kata sandi, keluar akun |

Navigasi utama aplikasi terdiri dari **5 tab**: Beranda, Modul, Lab, Tips Keamanan, dan Profil.

---

## 2. Teknologi

- **Android**: Java, Android SDK (compileSdk/targetSdk 37, minSdk 24), Material Components, Gradle Kotlin DSL.
- **Backend**: PHP 8.4 (syarat minimal PHP 8.2), CodeIgniter 4.7.6, MariaDB/MySQL, SMTP (STARTTLS port 587).
- **Autentikasi**: Bearer token acak (disimpan sebagai hash SHA-256 di database), kata sandi & OTP di-hash dengan `password_hash()` (bcrypt), OTP 6 digit berlaku 5 menit.
- **Konten Tips**: statis di aplikasi (`SecurityTipsData.java`) sehingga tetap bisa dibaca tanpa koneksi ke server.

---

## 3. Struktur Repositori

```text
CyberGuardUMKO/
├── app/                      # Source aplikasi Android (Java, resource, manifest)
├── backend/                  # Source REST API CodeIgniter 4
│   ├── app/                  # Controller, Model, Service, Config, Routes
│   ├── database/schema.sql   # Skema DDL MariaDB (tanpa data pengguna)
│   ├── public/               # Document root backend
│   ├── tests/                # PHPUnit bawaan CodeIgniter
│   └── .env.example          # Contoh konfigurasi environment (placeholder)
├── apk/                      # APK debug final hasil build
├── screenshots/              # Screenshot layar utama untuk dokumentasi/pengumpulan
├── docs/                     # Dokumentasi proyek
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
└── README.md
```

Dokumentasi lengkap tersedia di folder [`docs/`](docs/):

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — arsitektur aplikasi, backend, database, dan alur autentikasi.
- [docs/INSTALLATION.md](docs/INSTALLATION.md) — panduan instalasi & menjalankan Android dan backend dari nol.
- [docs/API_CONFIGURATION.md](docs/API_CONFIGURATION.md) — konfigurasi alamat API debug/release dan build APK.
- [docs/FEATURES.md](docs/FEATURES.md) — rincian fitur dan perilaku tiap layar.
- [docs/TESTING.md](docs/TESTING.md) — ringkasan pengujian API, UI, dan keamanan beserta hasilnya.
- [docs/SCRIPT_VIDEO_DEMO.md](docs/SCRIPT_VIDEO_DEMO.md) — naskah video demo 5–8 menit (urutan 1–11).
- [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md) — status proyek, batasan, dan hal yang belum dilakukan.

---

## 4. Status Proyek

- **APK final**: [`apk/CyberGuard-UMKO-v1.0-debug.apk`](apk/CyberGuard-UMKO-v1.0-debug.apk) — build debug `com.rikonugroho.cyberguardumko`, versionCode 1, versionName 1.0, ukuran **7.625.696 byte**, SHA-256 `2fbfaf79092ec3a47e574dca6ad43fa157cf70e6c205965ca5166224728f673c`, API URL debug `http://192.168.1.20:8080/api/v1/`, izin `INTERNET`. Detail di `docs/PROJECT_STATUS.md`.
- **Backend**: berjalan lokal di laptop pengembang (`192.168.1.20:8080`) dengan MariaDB aktif. **Belum ada deployment** ke hosting/domain publik.
- **Release signing**: belum tersedia; build release disiapkan untuk HTTPS publik dan akan menolak alamat lokal/HTTP.
- **Verifikasi OTP**: alur API registrasi → penyimpanan hash OTP → verifikasi → aktivasi → login telah diuji end-to-end. Pengiriman SMTP terverifikasi pada level koneksi/autentikasi server (STARTTLS + AUTH berhasil), namun **penerimaan email di kotak masuk tidak dapat diverifikasi** dari lingkungan pengujian. Detail ada di `docs/TESTING.md`.

---

## 5. Menjalankan Proyek

### 5.1 Aplikasi Android

Prasyarat: Android Studio (atau Android SDK + JDK 11+) dan perangkat/emulator Android 7.0+.

```bash
# Build APK debug (alamat API default: http://192.168.1.20:8080/api/v1/)
./gradlew :app:assembleDebug

# Install ke perangkat yang terhubung ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Alamat API debug dapat diubah tanpa mengedit source:

```bash
./gradlew :app:assembleDebug -PcgDebugApiBaseUrl=http://192.168.1.20:8080/api/v1/
```

### 5.2 Backend (CodeIgniter 4 + MariaDB)

Prasyarat: PHP 8.2+ (ekstensi `intl`, `mbstring`, `mysqli`, `openssl`), Composer, MariaDB/MySQL.

```bash
cd backend
composer install
cp .env.example .env
# Edit .env: isi kredensial database dan SMTP (jangan pernah commit .env)
mysql -u root -p -e "CREATE DATABASE cyberguard_umko CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p cyberguard_umko < database/schema.sql
php spark serve --host 0.0.0.0 --port 8080
```

Detail konfigurasi database, SMTP, dan pembuatan database pengguna ada di [docs/INSTALLATION.md](docs/INSTALLATION.md).

---

## 6. Konfigurasi API & Keamanan

- Satu sumber alamat API di Android: `ApiConfig.BASE_URL` (berasal dari `BuildConfig.API_BASE_URL`).
- Build **debug** memakai backend lokal; dapat dioverride lewat properti Gradle.
- Build **release** wajib memakai URL `https://` publik. Gradle task `verifyReleaseApiConfig` menggagalkan build bila URL kosong, HTTP, localhost, IP privat, atau `.local`.
- **Tidak ada kredensial** (password database, SMTP, token, keystore) yang disimpan di repositori. File `.env`, `local.properties`, keystore, log runtime, dan upload pengguna sudah masuk `.gitignore`.
- Kata sandi & OTP hanya disimpan sebagai hash; token Bearer disimpan sebagai hash SHA-256; log aplikasi tidak mencatat password, OTP, token, atau kredensial SMTP.

Lihat [docs/API_CONFIGURATION.md](docs/API_CONFIGURATION.md) untuk skenario build dan konfigurasi production.

---

## 7. Alur Singkat Registrasi & OTP

1. Pengguna mengisi formulir pendaftaran (NIM, nama lengkap, email, program studi, semester, password minimal 8 karakter).
2. Backend memvalidasi input, memastikan NIM/email belum terdaftar, lalu menyimpan akun dengan status `belum_terverifikasi` dan mengirim OTP 6 digit ke email.
3. OTP disimpan sebagai hash, berlaku **5 menit**, maksimal **5 percobaan salah**, dan pengiriman ulang memiliki jeda **60 detik**.
4. Verifikasi OTP yang benar mengaktifkan akun (`aktif`) dan menandai OTP terpakai. OTP tidak dapat dipakai ulang; akun aktif tidak dapat meminta OTP verifikasi lagi.
5. Pengguna login menggunakan email atau NIM dan password, lalu mendapat Bearer token untuk mengakses API.

Detail teknis dan hasil pengujian ada di [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) dan [docs/TESTING.md](docs/TESTING.md).

---

## 8. Catatan Fitur Laporan Insiden

Kode dan endpoint laporan insiden (`api/v1/reports*`, tabel `incident_reports`) **tetap dipertahankan di backend** beserta data yang sudah ada untuk menjaga kompatibilitas dan mencegah kehilangan data. Namun fitur pelaporan insiden **tidak ditampilkan di UI aplikasi** saat ini; Beranda menampilkan kartu edukasi Tips Keamanan sebagai gantinya.

---

## 9. Paket Pengumpulan

Paket ZIP pengumpulan berisi:

- Source Android (`app/`, Gradle wrapper, konfigurasi build)
- Source backend (`backend/`, tanpa `.env`, vendor, log, atau upload pengguna)
- APK final (`apk/`)
- `README.md` dan folder `docs/` (termasuk naskah video demo)
- `screenshots/`

Paket tidak menyertakan `.git/`, cache Gradle, build sementara, file rahasia, dump data pengguna, maupun file screenshot pribadi.

---

## 10. Lisensi & Kredit

Proyek akademik **CyberGuard UMKO** — Universitas Muhammadiyah Kotabumi.  
Kerangka backend menggunakan CodeIgniter 4 (lisensi MIT, lihat `backend/LICENSE`).
