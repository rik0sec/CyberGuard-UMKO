# Naskah Video Demo — CyberGuard UMKO

**Durasi target:** 5–8 menit (estimasi total ± 7 menit 45 detik)  
**Format:** screen recording perangkat Android (HP) + narasi suara (voice over)  
**Rekaman layar:** gunakan `scrcpy` + OBS Studio, atau screen recorder bawaan HP.  
**Narasi:** Bahasa Indonesia yang natural, tenang, dan jelas. Jangan terburu-buru saat berpindah layar.

> **Aturan produksi (wajib):**
> - Gunakan **akun demo** (bukan akun pribadi mahasiswa asli) agar nama/email/NIM yang tampil tidak membocorkan data pribadi.
> - Matikan notifikasi masuk (mode Jangan Ganggu) dan jangan menampilkan aplikasi chat/email pribadi.
> - Jangan merekam atau membacakan kata sandi, kode OTP, token, atau kredensial SMTP.
> - Jangan mengklaim email OTP sudah masuk inbox jika tidak ditampilkan bukti inbox-nya. Cukup jelaskan bahwa OTP dikirim ke email dan diverifikasi di layar OTP.
> - Rekaman harus menampilkan aplikasi nyata (bukan animasi/mockup palsu).

---

## Ringkasan Urutan & Durasi

| No | Segmen | Estimasi |
|---|---|---|
| 1 | Pembukaan & identitas | 0:00 – 0:30 (30 dtk) |
| 2 | Pengenalan aplikasi | 0:30 – 1:10 (40 dtk) |
| 3 | Registrasi akun | 1:10 – 1:55 (45 dtk) |
| 4 | Verifikasi OTP | 1:55 – 2:40 (45 dtk) |
| 5 | Login | 2:40 – 3:15 (35 dtk) |
| 6 | Dashboard / Beranda | 3:15 – 4:00 (45 dtk) |
| 7 | Modul pembelajaran | 4:00 – 4:55 (55 dtk) |
| 8 | Guided Lab | 4:55 – 6:00 (65 dtk) |
| 9 | Tips Keamanan | 6:00 – 6:45 (45 dtk) |
| 10 | Profil | 6:45 – 7:25 (40 dtk) |
| 11 | Penutup | 7:25 – 7:55 (30 dtk) |

---

## 1. Pembukaan & Identitas (0:00 – 0:30)

**Tampilan:** Layar pembuka aplikasi (logo CyberGuard UMKO / layar login) atau title card singkat berisi judul, nama, NIM, program studi, dan universitas.

**Yang ditampilkan:**
- Judul: **CyberGuard UMKO — Platform Edukasi Keamanan Siber**
- Identitas pembuat: nama, NIM, program studi, Universitas Muhammadiyah Kotabumi.

**Narasi (contoh):**
> "Halo, semuanya. Perkenalkan, saya [Nama], mahasiswa [Program Studi] Universitas Muhammadiyah Kotabumi. Pada video singkat ini saya akan mendemonstrasikan aplikasi **CyberGuard UMKO**, sebuah platform edukasi keamanan siber yang saya kembangkan. Aplikasi ini terdiri dari aplikasi Android dan backend REST API, dan dalam beberapa menit ke depan kita akan mencoba fitur-fitur utamanya secara langsung."

**Catatan:** Pastikan nama/NIM yang dibacakan adalah milik pembuat video (identitas diri sendiri), bukan data mahasiswa lain.

---

## 2. Pengenalan Aplikasi (0:30 – 1:10)

**Tampilan:** Layar login (`CyberGuard UMKO — Portal Edukasi & Lab Keamanan Siber Kampus`).

**Yang ditampilkan:**
- Nama aplikasi, tagline, form login (email/NIM & kata sandi), tombol **Masuk ke Platform**, tautan **Lupa kata sandi?** dan **Daftar sekarang**.
- Footer identitas kampus.

**Narasi (contoh):**
> "CyberGuard UMKO punya dua komponen utama: aplikasi Android yang berjalan di ponsel, dan backend REST API berbasis CodeIgniter 4 dengan database MariaDB. Semua data seperti akun, progres belajar, kuis, dan lab diambil dari backend melalui API. Aplikasi memiliki lima menu utama di bagian bawah: Beranda, Modul, Lab, Tips Keamanan, dan Profil. Untuk mulai, kita perlu membuat akun mahasiswa terlebih dahulu."

**Aksi:** Tunjukkan sekilas elemen pada layar login, lalu arahkan kursor ke tautan **Daftar sekarang**.

---

## 3. Registrasi Akun (1:10 – 1:55)

**Tampilan:** Halaman **Registrasi — Buat akun mahasiswa**.

**Yang ditampilkan:**
- Formulir: Nama lengkap, Email, NIM, Program studi, Semester, Kata sandi, Ulangi kata sandi.
- Validasi sederhana (mis. tampilkan sekilas password < 8 karakter atau konfirmasi tidak sama — opsional).
- Isi data akun demo, lalu tekan **Daftar**.

**Narasi (contoh):**
> "Di halaman registrasi, mahasiswa mengisi nama lengkap, email, NIM, program studi, semester, dan kata sandi minimal delapan karakter. Aplikasi dan backend sama-sama memvalidasi input, termasuk format email, panjang NIM, serta program studi yang tersedia di UMKO. Setelah data valid, tombol Daftar akan mengirim permintaan ke endpoint registrasi. Backend menyimpan akun dengan status belum terverifikasi dan mengirimkan kode OTP enam digit ke email yang didaftarkan."

**Aksi:** Isi field demo, lalu tekan **Daftar** dan tunggu layar verifikasi OTP muncul.

---

## 4. Verifikasi OTP (1:55 – 2:40)

**Tampilan:** Halaman **Verifikasi email**.

**Yang ditampilkan:**
- Email tujuan pada layar, input **Kode OTP**, tombol **Verifikasi**, tombol **Kirim ulang kode** dengan hitung mundur, dan catatan keamanan "jangan bagikan OTP".
- Masukkan kode OTP yang valid → muncul pesan berhasil → diarahkan ke layar login.

**Narasi (contoh):**
> "Setelah registrasi, aplikasi membuka layar verifikasi email. Kode OTP dikirim ke email yang didaftarkan dan berlaku selama lima menit. Di sisi backend, OTP tidak disimpan dalam bentuk teks biasa, melainkan di-hash. Ada juga batas maksimal lima kali percobaan salah, dan tombol kirim ulang baru bisa digunakan setelah jeda enam puluh detik. Jika OTP benar, akun langsung aktif dan kita diarahkan kembali ke halaman login."

**Aksi:** Masukkan 6 digit OTP (jangan tampilkan kode asli dari email pribadi; gunakan akun demo). Tekan **Verifikasi**.  
**Opsional:** Tunjukkan hitung mundur tombol kirim ulang tanpa menekannya.

**Catatan kejujuran:** Bila video tidak menampilkan inbox email, cukup katakan OTP dikirim ke email; jangan mengklaim "sudah masuk kotak masuk" tanpa bukti di rekaman.

---

## 5. Login (2:40 – 3:15)

**Tampilan:** Halaman login.

**Yang ditampilkan:**
- Isi email (atau NIM) dan kata sandi akun demo.
- (Opsional) Tekan ikon mata untuk menunjukkan fitur tampilkan/sembunyikan kata sandi.
- Tekan **Masuk ke Platform** → Beranda muncul.

**Narasi (contoh):**
> "Sekarang kita login menggunakan email atau NIM dan kata sandi yang baru saja dibuat. Setelah login berhasil, backend membuat token akses yang disimpan dengan aman di perangkat untuk mengakses fitur-fitur berikutnya. Pengguna juga bisa login memakai NIM, dan tersedia fitur lupa kata sandi apabila diperlukan."

**Catatan:** Jangan menampilkan atau membacakan kata sandi yang sebenarnya di layar; gunakan password field tertutup.

---

## 6. Dashboard / Beranda (3:15 – 4:00)

**Tampilan:** Tab **Beranda**.

**Yang ditampilkan:**
- Sapan "Halo, [Nama]" dan informasi program studi/semester.
- Ringkasan **Progres belajar** (jumlah modul, lab, rata-rata kuis).
- Kartu **Lanjutkan belajar** dan **Lab berikutnya**.
- **Aktivitas terbaru** (riwayat kuis) dan tautan "Lihat seluruh riwayat kuis".
- Geser ke bawah: kartu edukasi **"Tingkatkan Keamanan Digitalmu"** dengan tombol **"Jelajahi Tips"**.
- Footer **"CyberGuard UMKO · Platform Edukasi Keamanan Siber"**.

**Narasi (contoh):**
> "Ini adalah Beranda CyberGuard UMKO. Di bagian atas terlihat sapaan, ringkasan progres belajar, modul yang bisa dilanjutkan, dan lab berikutnya. Di bawahnya ada aktivitas terbaru dari hasil kuis. Lalu ada kartu edukasi '*Tingkatkan Keamanan Digitalmu*' yang berisi tombol '*Jelajahi Tips*' untuk langsung membuka halaman Tips Keamanan. Tampilan Beranda ini dirancang fokus pada pembelajaran dan edukasi keamanan siber."

**Aksi:** Scroll perlahan dari atas ke bawah, lalu kembali ke atas. (Opsional: tunjukkan tombol "Jelajahi Tips" sebagai jembatan ke segmen 9, atau lanjut ke tab Modul dulu.)

---

## 7. Modul Pembelajaran (4:00 – 4:55)

**Tampilan:** Tab **Modul** → detail modul → kuis (opsional).

**Yang ditampilkan:**
- Header **Modul Pembelajaran**, ringkasan progres belajar, kolom pencarian, filter kategori.
- Daftar modul: Pengenalan Keamanan Web, Mengenali Phishing, Membuat Password yang Kuat, Autentikasi 2 Faktor (2FA), Cross-Site Scripting (XSS), SQL Injection.
- Ketik pencarian (mis. "phishing" atau "password") → daftar terfilter.
- Buka salah satu modul → detail materi, tujuan pembelajaran, isi materi, tombol **Tandai selesai** dan **Mulai kuis/Buka kuis**.
- Tandai selesai → status berubah "Materi selesai".
- (Opsional) Buka kuis untuk memperlihatkan soal pilihan ganda.

**Narasi (contoh):**
> "Di tab Modul, tersedia enam modul keamanan siber yang sudah terbit. Ada fitur pencarian materi berdasarkan judul, kategori, atau topik, serta filter kategori. Misalnya saya cari 'phishing', maka aplikasi langsung menampilkan modul yang relevan. Di dalam detail modul kita bisa membaca tujuan pembelajaran dan materi, lalu menandai modul sebagai selesai. Progres ini tersimpan di backend dan mengubah ringkasan belajar di Beranda. Setiap modul juga dilengkapi kuis untuk mengukur pemahaman."

**Aksi:** Ketik di pencarian (bila keyboard muncul, pastikan tidak ada notifikasi pribadi), buka modul, tekan **Tandai selesai**, kembali ke daftar.

---

## 8. Guided Lab (4:55 – 6:00)

**Tampilan:** Tab **Lab** → detail lab → langkah percobaan.

**Yang ditampilkan:**
- Daftar 3 lab simulasi: Broken Access Control (IDOR), SQL Injection pada Filter Produk, Reflected XSS pada Pencarian Toko; progres & filter status.
- Buka salah satu lab → ringkasan skenario, kategori kerentanan, tingkat, estimasi waktu, alur langkah.
- Tekan **Mulai Lab** → halaman langkah (mis. "LANGKAH 1 DARI 5").
- Tunjukkan langkah baca/langkah praktik, tombol petunjuk, input jawaban, umpan balik jawaban benar/salah.
- (Opsional) Tunjukkan panel sandbox (SQLi/IDOR/XSS) yang memakai data simulasi.

**Narasi (contoh):**
> "Tab Lab berisi tiga skenario latihan interaktif: IDOR, SQL Injection, dan Reflected XSS. Semua praktik dijalankan di lingkungan simulasi yang aman—data yang dipakai adalah data palsu dan tidak ada serangan ke sistem nyata. Setiap lab memiliki beberapa langkah. Kita mulai dengan menekan Mulai Lab. Di setiap langkah terdapat instruksi, dan kita bisa meminta petunjuk bila kesulitan. Jawaban yang benar akan menampilkan output simulasi dan penjelasan konsepnya, lalu kita lanjut ke langkah berikutnya hingga lab selesai dan mendapat skor."

**Aksi:** Buka Lab → pilih lab → tekan **Mulai Lab** → tampilkan langkah 1 → isi/tunjukkan satu langkah (gunakan jawaban benar untuk memperlihatkan umpan balik). Jangan merekam data pengguna nyata.

---

## 9. Tips Keamanan (6:00 – 6:45)

**Tampilan:** Tab **Tips Keamanan** → filter kategori → detail artikel → kembali.

**Yang ditampilkan:**
- Header **Pusat Edukasi — Tips Keamanan Siber**, ringkasan 12 tips & 4 kategori.
- Chip kategori: **Semua**, **Keamanan Akun**, **Keamanan Web**, **Keamanan Perangkat**, **Keamanan Jaringan**.
- Pilih kategori (mis. Keamanan Web) → daftar menyesuaikan ("3 TIPS · KEAMANAN WEB").
- Buka artikel (mis. "Kenali HTTPS dan tanda situs aman") → ringkasan, 2 paragraf pembahasan, **Poin Penting**, disclaimer etika.
- Tekan kembali → daftar tetap pada filter yang sama.
- Pindah ke tab lain lalu kembali ke Tips → filter tetap terjaga.

**Narasi (contoh):**
> "Salah satu fitur unggulan CyberGuard UMKO adalah Tips Keamanan. Ada dua belas tips praktis yang dibagi ke dalam empat kategori: Keamanan Akun, Keamanan Web, Keamanan Perangkat, dan Keamanan Jaringan. Konten ini dibundel langsung di aplikasi sehingga tetap bisa dibaca kapan saja. Kita bisa memfilter kategori, membuka detail artikel untuk membaca panduan singkat, poin-poin penting, dan tetap kembali ke daftar dengan filter yang sama. Materinya bersifat defensif dan mengajak pengguna melindungi akun serta perangkatnya."

**Aksi:** Buka tab Tips → pilih kategori Web → buka artikel → scroll isi → kembali → kembali ke tab Beranda atau langsung ke Profil.

---

## 10. Profil (6:45 – 7:25)

**Tampilan:** Tab **Profil**.

**Yang ditampilkan:**
- Foto/avatar, nama, NIM, program studi & semester, status verifikasi email, statistik belajar.
- Tombol **Perbarui data diri** → form edit nama/prodi/semester → simpan (tampilkan singkat pesan berhasil).
- Bagian **Ganti password** (tunjukkan form tanpa merekam isi password; opsional uji ganti password).
- Tombol **Keluar dari akun** → dialog konfirmasi → kembali ke layar login.

**Narasi (contoh):**
> "Di tab Profil, pengguna dapat melihat identitas akun, status verifikasi email, dan statistik belajarnya. Data seperti nama, program studi, dan semester dapat diperbarui, sedangkan NIM dan email tetap. Tersedia juga fitur ganti kata sandi yang memverifikasi kata sandi lama terlebih dahulu. Terakhir, tersedia tombol keluar dari akun yang akan mencabut token sesi di server."

**Catatan:** Jangan tampilkan atau membacakan kata sandi/OTP. Ketika menampilkan email, gunakan akun demo.

---

## 11. Penutup (7:25 – 7:55)

**Tampilan:** Kembali ke Beranda atau layar login, lalu title card penutup.

**Yang ditampilkan:**
- Ringkasan fitur: registrasi & OTP, login, Beranda edukatif, 6 modul + kuis, 3 guided lab, 12 tips 4 kategori, profil.
- Terima kasih dan identitas pembuat.

**Narasi (contoh):**
> "Itulah demonstrasi aplikasi CyberGuard UMKO: mulai dari registrasi dan verifikasi OTP, login, Beranda, modul pembelajaran, guided lab simulasi, Tips Keamanan, hingga pengelolaan profil. Aplikasi ini dibangun dengan Android Java dan backend CodeIgniter 4 berbasis MariaDB. Semoga video ini memberikan gambaran yang jelas. Terima kasih sudah menonton."

**Aksi:** Hentikan rekaman layar setelah narasi selesai.

---

## Checklist Rekaman

- [ ] Mode Jangan Ganggu aktif; tidak ada notifikasi pribadi muncul.
- [ ] Akun yang dipakai adalah akun demo (nama/email/NIM fiktif).
- [ ] Tidak ada kata sandi, kode OTP, token, atau kredensial yang terbaca di layar/narasi.
- [ ] Backend lokal aktif dan HP terhubung ke jaringan yang sama selama rekaman.
- [ ] Resolusi video minimal 720p, audio jelas, durasi total 5–8 menit.
- [ ] Tidak mengklaim OTP masuk inbox tanpa bukti yang direkam.
- [ ] Semua segmen 1–11 berurutan dan fitur yang ditampilkan benar-benar berfungsi.
