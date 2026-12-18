# Status Proyek — CyberGuard UMKO

**Terakhir diperbarui:** 18 Desember 2026  
**Versi aplikasi:** 1.0 (versionCode 1)  
**Status keseluruhan:** Siap pengumpulan akademik & repositori (backend lokal, belum deployment)

---

## 1. Ringkasan Status per Komponen

| Komponen | Status | Keterangan |
|---|---|---|
| Source Android (Java) | **Selesai** | 5 tab: Beranda, Modul, Lab, Tips Keamanan, Profil |
| Beranda baru | **Selesai** | Kartu edukasi "Tingkatkan Keamanan Digitalmu" + tombol "Jelajahi Tips"; tidak ada UI laporan/CSIRT |
| Tips Keamanan | **Selesai** | 12 artikel statis, 4 kategori, filter, detail, kembali mempertahankan state |
| Modul & Kuis | **Selesai** | 6 modul, pencarian, detail, progres, kuis 5 soal |
| Guided Lab | **Selesai** | 3 skenario + panel sandbox simulasi |
| Profil | **Selesai** | Lihat/ubah profil, ganti foto, ubah password, logout |
| Backend REST API | **Selesai (lokal)** | CodeIgniter 4.7.6 + MariaDB, 18 tabel, berjalan di `192.168.1.20:8080` |
| Fitur laporan insiden | **Dipertahankan di backend** | Endpoint `/api/v1/reports*` & tabel tetap ada; UI dihapus dari aplikasi |
| Dokumentasi | **Selesai** | `README.md` + 7 dokumen di `docs/` + `backend/README.md` |
| APK debug final | **Selesai** | `apk/CyberGuard-UMKO-v1.0-debug.apk` |
| Repositori GitHub | **Selesai** | `rik0sec/CyberGuard-UMKO` (lihat README untuk tautan/status) |
| Deployment hosting publik | **Belum dilakukan** | Sesuai instruksi, tidak ada deployment/DNS/hosting yang diubah |
| Release signing / APK release | **Belum tersedia** | Keystore privat & domain HTTPS produksi belum ada |

---

## 2. Yang Sudah Dikerjakan

### 2.1 Perubahan UI
- `DashboardActivity.java`: menghapus seluruh sisa UI laporan insiden/CSIRT (kartu laporan, tombol buat laporan, footer CSIRT, penyebutan "Laporkan insiden"). Menambahkan kartu edukasi dan mengganti teks footer.
- `ProfileActivity.java`: menghapus statistik "Laporan" (menyisakan 2 statistik belajar: modul selesai & rata-rata kuis).
- `strings.xml`: footer login menjadi identitas platform edukasi.
- `SecurityTipsData.java`: 4 kategori × 3 artikel = 12 tips defensif dengan ringkasan, 2 paragraf, 3 poin penting, dan disclaimer.

### 2.2 Backend (tidak dipindah, disalin bersih ke repo)
- Validasi registrasi: NIM maks. 20, email maks. 100, nama maks. 100; format email; program studi UMKO; semester 1–14; password min. 8.
- `verify-otp` menolak verifikasi ulang untuk akun yang sudah aktif.
- `OtpEmailService`: kegagalan kirim tidak me-log OTP/kredensial; `email_verifications.last_sent_at` nullable agar kirim ulang dapat segera dilakukan.
- Mode SMTP Gmail port 587 STARTTLS terverifikasi pada level koneksi/TLS/AUTH (respons `235`).
- Salinan bersih backend di `backend/` (tanpa `.env`, `vendor/`, log, upload foto, backup) + `database/schema.sql` (DDL 18 tabel, tanpa data) + `.env.example`.

### 2.3 Pengujian
- E2E API nyata: **87/87 pemeriksaan lulus** (validasi, registrasi, OTP, login, token, profil, ubah password, modul, kuis, lab, sandbox, logout).
- UI Android pada HP fisik: lihat `docs/TESTING.md` bagian 3.
- Logcat: **0 `FATAL EXCEPTION`**.
- Data akun demo uji dihapus; database kembali ke jumlah baris baseline. Akun mahasiswa asli tidak diubah/dihapus.

---

## 3. Batasan & Hal yang Belum Diverifikasi

| Hal | Status | Penjelasan |
|---|---|---|
| Penerimaan OTP di kotak masuk email | **Tidak terverifikasi** | Server SMTP menerima pengiriman (API sukses), tetapi inbox email tidak dapat diakses dari lingkungan pengujian. Verifikasi OTP diuji terkontrol dengan kode yang diketahui pada akun uji sementara. |
| Deployment publik | Belum | Backend hanya berjalan lokal; APK debug membutuhkan jaringan yang sama. |
| Build release bertanda tangan | Belum | Memerlukan keystore privat dan domain HTTPS publik. |
| Panel admin | Tidak dibuat | Sesuai instruksi; konten Tips statis di aplikasi. |
| Foto profil unggahan | Tidak di-commit | Gambar profil pengguna tidak masuk repositori/ZIP. |

---

## 4. Kondisi Database Saat Ini

Baseline setelah pembersihan data uji:

| Tabel | Jumlah baris |
|---|---|
| `users` | 3 (1 akun uji lama belum terverifikasi + 2 mahasiswa aktif existing) |
| `email_verifications` | 3 |
| `api_tokens` | 39 (38 token baseline + 1 token sesi login aktif mahasiswa pemilik perangkat yang dipulihkan setelah pengujian) |
| `module_progress` | 5 |
| `quiz_results` | 8 |
| `lab_attempts` | 23 |
| `login_attempts` | 0 |
| `audit_logs` | 0 |

Tabel laporan (`incident_reports`, `report_categories`, dll.) dan datanya **tidak diubah**.

---

## 5. Checklist Serah Terima

- [x] UI laporan dihapus dari Beranda/Profil; kartu edukasi Tips menggantikan.
- [x] Tips Keamanan 12 artikel/4 kategori berfungsi (daftar, filter, detail, kembali).
- [x] Backend & endpoint laporan tetap dipertahankan; tidak ada reset database.
- [x] Dokumentasi wajib lengkap (`README.md`, 7 dokumen `docs/`, `backend/README.md`).
- [x] `.env.example` placeholder dibuat; `.env` asli tidak pernah masuk repo.
- [x] `.gitignore` root & backend mencakup `.env`, keystore, log, cache, vendor, build, upload pengguna.
- [x] Audit keamanan repo (tanpa kredensial/email pribadi/token/OTP/keystore/dump data).
- [x] APK debug final diverifikasi (`applicationId`, versionCode 1, versionName 1.0, API URL debug, izin `INTERNET`).
- [x] Screenshot final tanpa data pribadi.
- [x] ZIP pengumpulan bersih dibuat.
- [x] Repositori GitHub `rik0sec/CyberGuard-UMKO` berisi source bersih.
- [ ] Deployment hosting publik (di luar lingkup).
- [ ] Release signing/APK release (keystore & domain belum tersedia).

---

## 6. Rekomendasi Langkah Lanjut (Opsional)

1. Siapkan domain HTTPS + hosting PHP 8.2+/MariaDB, deploy backend dengan `CI_ENVIRONMENT=production`.
2. Konfigurasikan SMTP produksi dan verifikasi pengiriman ke inbox nyata.
3. Buat keystore release di luar repositori, build release dengan `-PcgReleaseApiBaseUrl=https://domain/api/v1/` dan `keystore.properties` lokal.
4. Uji instalasi APK release di perangkat nyata dan distribusikan melalui kanal resmi kampus.
