# Panduan Instalasi — CyberGuard UMKO

Panduan ini menjelaskan cara menyiapkan lingkungan pengembangan, menjalankan backend, dan membangun/memasang aplikasi Android dari source di repositori ini.

> **Catatan:** Repositori ini **tidak** menyertakan file `.env`, kredensial, `vendor/`, maupun APK release bertanda tangan. Semua nilai rahasia harus diisi sendiri di komputer/server Anda.

---

## 1. Prasyarat

### Backend
- PHP **8.2+** (diuji dengan PHP 8.4) dengan ekstensi: `intl`, `mbstring`, `mysqli`, `openssl`, `curl`, `json`.
- Composer 2.x.
- MariaDB 10.x / MySQL 8.x.
- Akun SMTP untuk pengiriman email OTP (contoh: Gmail dengan App Password dan STARTTLS port 587).

### Android
- Android Studio (versi dengan dukungan compileSdk 37) **atau** Android SDK Command-line Tools + JDK 11+.
- Perangkat Android 7.0+ (minSdk 24) dengan USB debugging, atau emulator.
- ADB (Android Platform Tools).

---

## 2. Menyiapkan Backend

### 2.1 Ambil source & dependensi

```bash
cd backend
composer install
```

### 2.2 Buat database

```bash
mysql -u root -p -e "CREATE DATABASE cyberguard_umko CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p cyberguard_umko < database/schema.sql
```

Skema berisi 18 tabel (akun, pembelajaran, kuis, lab, dan laporan). Tidak ada data pengguna yang disertakan.

Contoh membuat pengguna database khusus (ganti password dengan nilai kuat Anda):

```sql
CREATE USER 'cyberguard_app'@'localhost' IDENTIFIED BY 'GANTI_PASSWORD_DATABASE';
GRANT SELECT, INSERT, UPDATE, DELETE ON cyberguard_umko.* TO 'cyberguard_app'@'localhost';
FLUSH PRIVILEGES;
```

### 2.3 Konfigurasi environment

```bash
cp .env.example .env
```

Edit `backend/.env` dan isi:

```ini
CI_ENVIRONMENT = development

database.default.hostname = 127.0.0.1
database.default.database = cyberguard_umko
database.default.username = cyberguard_app
database.default.password = GANTI_PASSWORD_DATABASE
database.default.DBDriver = MySQLi
database.default.DBPrefix =
database.default.port = 3306

email.fromEmail = alamat_pengirim@example.com
email.fromName = CyberGuard UMKO
email.protocol = smtp
email.SMTPHost = smtp.gmail.com
email.SMTPUser = alamat_pengirim@example.com
email.SMTPPass = GANTI_APP_PASSWORD_SMTP
email.SMTPPort = 587
email.SMTPTimeout = 10
email.SMTPCrypto = tls
```

Catatan SMTP:
- Untuk Gmail, aktifkan verifikasi 2 langkah lalu buat **App Password** khusus aplikasi; jangan memakai kata sandi akun utama.
- `email.SMTPCrypto = tls` untuk port 587 (STARTTLS), atau `ssl` untuk port 465.
- `fromEmail`/`SMTPUser` harus alamat pengirim yang diizinkan oleh penyedia SMTP.

### 2.4 Jalankan server

```bash
php spark serve --host 0.0.0.0 --port 8080
```

- Uji kesehatan: `curl http://127.0.0.1:8080/` → halaman sambutan CodeIgniter 4 (HTTP 200).
- Uji endpoint API: `curl -X POST http://127.0.0.1:8080/api/v1/auth/login -H "Content-Type: application/json" -d '{"identifier":"...","password":"..."}'`.
- Pastikan `backend/writable/` dapat ditulis oleh proses PHP (log, cache, sesi, upload).
- Pastikan document root web server mengarah ke `backend/public/`, bukan folder root backend.

### 2.5 Uji email (opsional)

Perintah CLI bawaan untuk menguji konfigurasi SMTP tanpa mencetak OTP ke terminal:

```bash
php spark email:test alamat_tujuan@example.com
php spark otp:test alamat_tujuan@example.com
```

### 2.6 Menjalankan pengujian backend

```bash
# Hanya tes unit/sesi bawaan yang tidak membutuhkan database khusus
vendor/bin/phpunit tests/unit/HealthTest.php tests/session/ExampleSessionTest.php
```

`tests/database/ExampleDatabaseTest.php` membutuhkan konfigurasi database tes terpisah dan **jangan** dijalankan pada database produksi/pengembangan yang berisi data nyata.

---

## 3. Menyiapkan Aplikasi Android

### 3.1 Konfigurasi SDK

Buat `local.properties` (tidak ikut Git) berisi lokasi Android SDK:

```properties
sdk.dir=/path/ke/Android/Sdk
```

Atau buka folder proyek di Android Studio dan biarkan sinkronisasi Gradle membuatnya.

### 3.2 Atur alamat API debug

Alamat default build debug ada di `app/build.gradle.kts`:

```kotlin
val localApiBaseUrl = "http://192.168.1.20:8080/api/v1/"
```

Ubah nilai tersebut, atau override saat build tanpa mengedit source:

```bash
./gradlew :app:assembleDebug \
  -PcgDebugApiBaseUrl=http://IP_LAPTOP:8080/api/v1/
```

Pastikan HP dan laptop berada di jaringan yang sama, backend mendengarkan di `0.0.0.0:8080`, dan firewall mengizinkan port 8080.

### 3.3 Build & pasang APK debug

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Atau gunakan **Run ▶** di Android Studio.

Spesifikasi build saat ini:
- `applicationId`: `com.rikonugroho.cyberguardumko`
- `versionCode`: `1`, `versionName`: `1.0`
- `minSdk`: 24, `compileSdk`/`targetSdk`: 37
- Izin: `android.permission.INTERNET`

### 3.4 Build release (untuk produksi)

Build release **wajib** memakai URL HTTPS publik dan keystore sendiri:

```bash
./gradlew :app:assembleRelease \
  -PcgReleaseApiBaseUrl=https://api.domain-anda.ac.id/api/v1/
```

Tanpa `keystore.properties`, APK release akan unsigned. Lihat [API_CONFIGURATION.md](API_CONFIGURATION.md) untuk detail keystore dan verifikasi build.

---

## 4. Menjalankan Pengujian Android

```bash
./gradlew :app:testDebugUnitTest
```

Tes instrumen bawaan (jika perangkat/emulator tersedia):

```bash
./gradlew :app:connectedDebugAndroidTest
```

Pengujian manual UI menggunakan perangkat nyata dijelaskan di [TESTING.md](TESTING.md).

---

## 5. Pemecahan Masalah

| Gejala | Kemungkinan penyebab & solusi |
|---|---|
| Aplikasi menampilkan pesan gagal terhubung ke server | HP dan laptop tidak satu jaringan, IP salah, backend tidak listen `0.0.0.0`, atau firewall memblokir port 8080 |
| Registrasi gagal "email OTP gagal dikirim" | Kredensial SMTP/App Password salah, port/crypto tidak cocok, atau layanan SMTP memblokir; periksa konfigurasi `.env` tanpa mencetak password |
| OTP selalu ditolak/kedaluwarsa | Jam perangkat/server tidak sinkron atau OTP sudah lewat 5 menit / melewati 5 percobaan; minta kirim ulang setelah 60 detik |
| `composer install` gagal | Ekstensi PHP belum lengkap atau tidak ada koneksi ke Packagist |
| Build Gradle gagal `SDK location not found` | Buat `local.properties` dengan `sdk.dir` yang benar |
| `verifyReleaseApiConfig` menggagalkan build | URL release bukan HTTPS publik; gunakan domain publik, bukan IP lokal |

---

## 6. Catatan Deployment

Repositori ini **belum** melakukan deployment ke hosting publik. Langkah deployment (domain, HTTPS, hosting PHP/MariaDB, SMTP terverifikasi, signing release) merupakan pekerjaan terpisah yang harus disetujui pemilik proyek. Panduan konfigurasi API production ada di [API_CONFIGURATION.md](API_CONFIGURATION.md).
