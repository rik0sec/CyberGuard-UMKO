# Konfigurasi API — CyberGuard UMKO

Dokumen ini menjelaskan cara mengatur alamat backend yang dipakai aplikasi Android untuk setiap jenis build, serta aturan keamanannya.

---

## 1. Prinsip

1. **Satu sumber alamat API** di Android: `ApiConfig.BASE_URL`, yang bersumber dari `BuildConfig.API_BASE_URL`.
2. Alamat diatur **saat build** melalui `app/build.gradle.kts` atau properti Gradle, bukan dengan mengedit banyak file.
3. **Build debug** boleh memakai backend lokal (HTTP) untuk pengembangan.
4. **Build release** wajib HTTPS publik; build otomatis ditolak jika URL kosong, HTTP, localhost, IP privat, atau domain `.local`.
5. **Tidak ada kredensial** (password database, SMTP, token API, keystore) di dalam source maupun repositori.

---

## 2. Konfigurasi Build Debug

Nilai default di `app/build.gradle.kts`:

```kotlin
val localApiBaseUrl = "http://192.168.1.20:8080/api/v1/"
```

Cara mengubah alamat tanpa mengedit source:

```bash
./gradlew :app:assembleDebug \
  -PcgDebugApiBaseUrl=http://192.168.1.20:8080/api/v1/
```

Hasilnya tertanam di `BuildConfig.API_BASE_URL` untuk build debug. `ApiConfig` menormalkan URL agar selalu berakhiran `/`.

Contoh skenario debug:
- **Wi-Fi lokal**: `http://192.168.1.20:8080/api/v1/` (default saat pengujian di perangkat fisik).
- **Emulator Android**: `http://10.0.2.2:8080/api/v1/`.
- **Tunnel HTTPS untuk demo**: isi `-PcgDebugApiBaseUrl=https://...` (tanpa perlu mengubah source).

`AndroidManifest.xml` memuat `android:networkSecurityConfig="@xml/network_security_config"`. Konfigurasi ini diperlukan agar koneksi HTTP ke backend lokal pada build pengembangan dapat berjalan.

---

## 3. Konfigurasi Build Release

Release wajib diisi lewat properti Gradle:

```bash
./gradlew :app:assembleRelease \
  -PcgReleaseApiBaseUrl=https://api.domain-anda.ac.id/api/v1/
```

Task `verifyReleaseApiConfig` berjalan sebelum `preReleaseBuild` dan memeriksa:

| Pemeriksaan | Aturan |
|---|---|
| Properti diisi | Kosong → build gagal |
| Skema | Harus diawali `https://` |
| Host | Tidak boleh `localhost`, `127.*`, `10.*`, `172.16–31.*`, `192.168.*`, atau berakhiran `.local` |
| Domain | Harus mengandung titik (domain publik) |

Jika validasi gagal, Gradle menghentikan build sebelum kompilasi release. Placeholder `https://invalid.invalid/api/v1/` hanya dipakai jika properti belum diisi dan tidak akan pernah lolos verifikasi.

### 3.1 Keystore release (opsional, lokal saja)

Jika ingin APK release bertanda tangan, buat keystore di luar repositori dan file `keystore.properties` di root proyek (keduanya sudah di-`.gitignore`):

```properties
storeFile=/path/aman/release-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

`app/build.gradle.kts` membaca `keystore.properties` hanya jika file tersebut ada. **Jangan pernah** meng-commit keystore, `keystore.properties`, atau kata sandinya.

---

## 4. Konfigurasi Backend

Backend membaca konfigurasi dari `backend/.env` (tidak ikut Git; contoh placeholder ada di `backend/.env.example`).

| Kunci | Keterangan |
|---|---|
| `CI_ENVIRONMENT` | `development` untuk lokal, `production` untuk server publik |
| `app.baseURL` | URL dasar backend (mis. `http://localhost:8080/` atau `https://api.domain-anda.ac.id/`) |
| `database.default.*` | Host, nama database, username, password, driver (`MySQLi`), port |
| `email.fromEmail`, `email.fromName` | Identitas pengirim email OTP |
| `email.protocol`, `email.SMTPHost`, `email.SMTPPort` | Konfigurasi SMTP (`smtp`, `smtp.gmail.com`, `587`) |
| `email.SMTPUser`, `email.SMTPPass` | Akun SMTP & App Password (rahasia) |
| `email.SMTPCrypto`, `email.SMTPTimeout` | `tls` (STARTTLS) untuk port 587; timeout 10 detik |

`app/Config/Email.php` membaca nilai tersebut melalui `env()`. Jangan menuliskan kredensial langsung di file Config.

### 4.1 Daftar endpoint

Semua endpoint berada di bawah `/api/v1`. Endpoint bertanda Bearer membutuhkan header:

```http
Authorization: Bearer <token>
Content-Type: application/json
```

| Metode | Endpoint | Bearer | Keterangan |
|---|---|---|---|
| GET | `/` | — | Halaman sambutan/health check |
| POST | `/auth/register` | — | Registrasi + kirim OTP |
| POST | `/auth/verify-otp` | — | Verifikasi email dengan OTP |
| POST | `/auth/resend-otp` | — | Kirim ulang OTP |
| POST | `/auth/login` | — | Login (`identifier`: email/NIM, `password`) |
| GET | `/auth/me` | Ya | Data pengguna login |
| POST | `/auth/logout` | Ya | Cabut token |
| POST | `/auth/forgot-password` | — | Kirim OTP reset password |
| POST | `/auth/verify-reset-otp` | — | Verifikasi OTP reset password |
| POST | `/auth/reset-password` | — | Simpan password baru |
| GET, PUT | `/profile` | Ya | Ambil / ubah profil (nama, prodi, semester) |
| POST | `/profile/photo` | Ya | Unggah foto profil (multipart) |
| POST | `/profile/change-password` | Ya | Ganti password |
| GET | `/dashboard` | Ya | Ringkasan dashboard |
| GET | `/modules` | Ya | Daftar modul |
| GET | `/modules/{id}` | Ya | Detail modul |
| GET, PUT | `/modules/{id}/progress` | Ya | Progres modul (`belum`/`berjalan`/`selesai`) |
| GET | `/modules/{id}/quiz` | Ya | Soal kuis |
| POST | `/modules/{id}/quiz/submit` | Ya | Kumpulkan jawaban kuis |
| GET | `/quiz/history` | Ya | Riwayat kuis |
| GET | `/quiz/results/{id}` | Ya | Detail hasil kuis |
| GET | `/labs` | Ya | Daftar lab |
| GET | `/labs/{id}` | Ya | Detail lab |
| POST | `/labs/{id}/start` | Ya | Mulai lab |
| GET | `/labs/attempts/{id}` | Ya | Progres percobaan |
| POST | `/labs/attempts/{id}/steps/{stepId}` | Ya | Kirim jawaban/petunjuk |
| POST | `/labs/attempts/{id}/finish` | Ya | Selesaikan lab |
| GET | `/sandbox/labs` | Ya | Daftar lab sandbox |
| GET | `/sandbox/sqli/products?category=...` | Ya | Sandbox SQLi (data simulasi) |
| GET | `/sandbox/idor/orders`, `/sandbox/idor/orders/{id}` | Ya | Sandbox IDOR (data simulasi) |
| GET | `/sandbox/xss/search?q=...` | Ya | Sandbox XSS (analisis teks) |
| POST | `/sandbox/flag` | Ya | Validasi flag sandbox |
| GET | `/reports/categories`, `/reports`, `/reports/{id}` | Ya | Laporan insiden — dipertahankan, tidak dipakai UI saat ini |
| POST | `/reports`, `/reports/{id}/status` | Ya | Buat / ubah status laporan — dipertahankan |

---

## 5. Checklist Sebelum Rilis/Serah Terima

- [ ] `app/build.gradle.kts` debug mengarah ke backend yang benar (atau override via `-PcgDebugApiBaseUrl`).
- [ ] Build release memakai domain HTTPS publik dan lolos `verifyReleaseApiConfig`.
- [ ] Tidak ada `.env`, keystore, `local.properties`, log, atau kredensial di repositori (`git status`, `git ls-files`).
- [ ] `backend/.env.example` hanya berisi placeholder.
- [ ] APK final diverifikasi: `applicationId`, `versionCode`, `versionName`, `API_BASE_URL`, izin `INTERNET`.
- [ ] Backend production memakai `CI_ENVIRONMENT = production` dan tidak menampilkan debug error.
