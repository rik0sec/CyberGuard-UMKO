# CyberGuard UMKO — Backend API

REST API CodeIgniter 4 untuk aplikasi Android CyberGuard UMKO.

- Framework: CodeIgniter 4.7.6 (PHP 8.2+)
- Database: MariaDB/MySQL (`database/schema.sql`)
- Autentikasi: Bearer token (hash SHA-256), password & OTP bcrypt
- Email OTP: SMTP STARTTLS (konfigurasi via `.env`)

## Menjalankan

```bash
composer install
cp .env.example .env    # isi kredensial database & SMTP
mysql -u root -p cyberguard_umko < database/schema.sql
php spark serve --host 0.0.0.0 --port 8080
```

Dokumentasi lengkap ada di root repositori: `README.md` dan `docs/` (terutama `docs/INSTALLATION.md`, `docs/ARCHITECTURE.md`, `docs/API_CONFIGURATION.md`, `docs/TESTING.md`).
