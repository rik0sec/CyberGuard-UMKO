package com.rikonugroho.cyberguardumko.data;

import com.rikonugroho.cyberguardumko.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Konten edukasi Tips Keamanan yang dibundel di aplikasi.
 *
 * <p>Data bersifat statis agar halaman edukasi tetap dapat dibuka tanpa
 * bergantung pada server atau panel admin.
 */
public final class SecurityTipsData {

    public static final String CATEGORY_ALL = "semua";

    public static final class Category {
        public final String id;
        public final String title;
        public final String description;
        public final int iconRes;

        private Category(String id, String title, String description, int iconRes) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.iconRes = iconRes;
        }
    }

    public static final class Tip {
        public final String id;
        public final String categoryId;
        public final String title;
        public final String summary;
        public final String readTime;
        public final String[] paragraphs;
        public final String[] checklist;

        private Tip(String id, String categoryId, String title, String summary,
                    String readTime, String[] paragraphs, String[] checklist) {
            this.id = id;
            this.categoryId = categoryId;
            this.title = title;
            this.summary = summary;
            this.readTime = readTime;
            this.paragraphs = paragraphs;
            this.checklist = checklist;
        }
    }

    private static final List<Category> CATEGORIES;
    private static final List<Tip> TIPS;

    static {
        List<Category> categories = new ArrayList<>();
        categories.add(new Category(
                "akun",
                "Keamanan Akun",
                "Lindungi akun kampus dan akun pribadi dari pengambilalihan.",
                R.drawable.ic_lock));
        categories.add(new Category(
                "web",
                "Keamanan Web",
                "Kenali risiko saat menjelajah situs dan membangun aplikasi web.",
                R.drawable.ic_tips_web));
        categories.add(new Category(
                "perangkat",
                "Keamanan Perangkat",
                "Jaga ponsel dan komputer agar tidak mudah disalahgunakan.",
                R.drawable.ic_tips_device));
        categories.add(new Category(
                "jaringan",
                "Keamanan Jaringan",
                "Bersikap aman saat terhubung ke Wi-Fi kampus maupun publik.",
                R.drawable.ic_tips_network));
        CATEGORIES = Collections.unmodifiableList(categories);

        List<Tip> tips = new ArrayList<>();

        tips.add(new Tip(
                "akun-kata-sandi",
                "akun",
                "Buat kata sandi panjang yang unik",
                "Gunakan frasa sandi minimal 12 karakter dan jangan pakai ulang di layanan lain.",
                "2 menit baca",
                new String[]{
                        "Kata sandi yang kuat bukan hanya sulit ditebak, tetapi juga cukup panjang dan tidak dipakai di lebih dari satu akun. Rangkaian beberapa kata acak lebih mudah diingat dan lebih sulit ditebak daripada kata sandi pendek seperti tanggal lahir atau NIM.",
                        "Jika satu layanan mengalami kebocoran data, kata sandi yang sama di layanan lain ikut berisiko. Gunakan pengelola kata sandi untuk membuat dan menyimpan kata sandi unik untuk setiap akun."
                },
                new String[]{
                        "Minimal 12 karakter dan tidak memakai data pribadi yang mudah ditebak.",
                        "Jangan menggunakan kata sandi yang sama untuk akun kampus dan akun pribadi.",
                        "Aktifkan verifikasi dua langkah bila layanan menyediakannya."
                }));

        tips.add(new Tip(
                "akun-otp",
                "akun",
                "Jaga kode OTP tetap rahasia",
                "Kode OTP hanya untuk Anda dan tidak boleh dibagikan kepada siapa pun.",
                "2 menit baca",
                new String[]{
                        "Kode OTP berfungsi sebagai bukti bahwa Anda memegang akses ke email atau perangkat tertentu. Di CyberGuard UMKO, kode OTP berlaku selama 5 menit dan hanya dapat digunakan satu kali.",
                        "Penipu sering mengaku sebagai admin atau petugas kampus lalu meminta kode OTP dengan alasan verifikasi. Petugas resmi tidak akan pernah meminta kode OTP, kata sandi, atau kode pemulihan milik Anda."
                },
                new String[]{
                        "Jangan membagikan OTP melalui chat, telepon, atau formulir apa pun.",
                        "Periksa kembali alamat situs atau aplikasi sebelum memasukkan kode.",
                        "Minta kirim ulang OTP hanya melalui aplikasi resmi jika kode belum diterima."
                }));

        tips.add(new Tip(
                "akun-perangkat-bersama",
                "akun",
                "Amankan sesi di perangkat bersama",
                "Biasakan keluar akun dan tidak menyimpan kata sandi di komputer lab.",
                "2 menit baca",
                new String[]{
                        "Komputer laboratorium dan perangkat pinjaman dipakai oleh banyak orang. Sesi yang masih terbuka dapat dilanjutkan oleh pengguna berikutnya, termasuk untuk melihat data pribadi atau mengubah pengaturan akun.",
                        "Selalu akhiri sesi setelah selesai, terutama ketika mengakses layanan kampus. Hindari mencentang opsi yang meminta browser menyimpan kata sandi pada perangkat yang bukan milik pribadi."
                },
                new String[]{
                        "Keluar dari akun dan tutup semua jendela browser setelah selesai.",
                        "Jangan menyimpan kata sandi di browser pada perangkat bersama.",
                        "Kunci layar setiap kali meninggalkan perangkat."
                }));

        tips.add(new Tip(
                "web-https",
                "web",
                "Kenali HTTPS dan tanda situs aman",
                "HTTPS melindungi koneksi, tetapi tetap periksa nama domain sebelum login.",
                "2 menit baca",
                new String[]{
                        "HTTPS mengenkripsi data yang dikirim antara browser dan situs sehingga lebih sulit disadap di jaringan. Namun, ikon gembok tidak menjamin bahwa situs tersebut dikelola oleh pihak yang tepercaya.",
                        "Situs palsu juga dapat memakai HTTPS. Karena itu, perhatikan nama domain dengan saksama dan jangan memasukkan kata sandi pada halaman yang dibuka dari tautan mencurigakan atau yang meminta data di luar keperluan."
                },
                new String[]{
                        "Ketik sendiri alamat situs resmi atau gunakan bookmark yang sudah disimpan.",
                        "Jangan melanjutkan koneksi jika browser menampilkan peringatan sertifikat.",
                        "Hindari mengirim kata sandi atau data pribadi melalui situs tanpa HTTPS."
                }));

        tips.add(new Tip(
                "web-tautan",
                "web",
                "Hati-hati dengan tautan dan lampiran",
                "Periksa tujuan tautan sebelum mengklik dan waspadai lampiran tak terduga.",
                "2 menit baca",
                new String[]{
                        "Tautan palsu sering disamarkan dengan nama domain yang mirip, tautan pendek, atau ajakan mendesak seperti \"akun akan diblokir\". Lampiran dari pengirim yang tidak dikenal juga dapat menyebarkan malware atau memancing korban.",
                        "Jika ragu, jangan langsung mengklik. Hubungi pengirim melalui kanal lain yang Anda ketahui resmi, lalu laporkan pesan tersebut kepada pengelola layanan atau tim keamanan kampus."
                },
                new String[]{
                        "Arahkan kursor atau tekan lama tautan untuk melihat alamat tujuannya.",
                        "Jangan mengaktifkan makro atau membuka lampiran mencurigakan.",
                        "Laporkan pesan phishing kepada tim TI atau CSIRT kampus."
                }));

        tips.add(new Tip(
                "web-input",
                "web",
                "Pahami risiko input di aplikasi web",
                "Validasi input di server dan jangan menyimpan rahasia di kode frontend.",
                "3 menit baca",
                new String[]{
                        "Aplikasi web yang menampilkan input pengguna tanpa pengodean yang benar dapat rentan terhadap Cross-Site Scripting (XSS). Input juga harus divalidasi di server karena pemeriksaan di browser mudah dilewati.",
                        "Saat membangun aplikasi, gunakan query berparameter untuk database, lakukan escaping pada output, dan simpan token atau kredensial di sisi server. Uji kerentanan hanya di lingkungan lab yang telah diizinkan, bukan pada sistem milik orang lain."
                },
                new String[]{
                        "Validasi dan batasi input di server, bukan hanya di JavaScript.",
                        "Gunakan query berparameter dan escaping output sesuai konteksnya.",
                        "Jangan menaruh API key, token, atau kata sandi di kode frontend."
                }));

        tips.add(new Tip(
                "perangkat-update",
                "perangkat",
                "Perbarui sistem dan aplikasi secara rutin",
                "Pembaruan keamanan menutup celah yang bisa dimanfaatkan penyerang.",
                "2 menit baca",
                new String[]{
                        "Sistem operasi, browser, dan aplikasi sering menerima pembaruan yang memperbaiki celah keamanan. Menunda pembaruan membuat perangkat lebih rentan terhadap serangan yang sudah diketahui.",
                        "Aktifkan pembaruan otomatis bila tersedia, lalu hapus aplikasi yang sudah tidak digunakan. Unduh aplikasi hanya dari toko resmi agar tidak membawa kode berbahaya."
                },
                new String[]{
                        "Nyalakan pembaruan otomatis untuk sistem dan aplikasi penting.",
                        "Segera pasang pembaruan keamanan saat tersedia.",
                        "Hapus aplikasi yang tidak lagi digunakan."
                }));

        tips.add(new Tip(
                "perangkat-kunci",
                "perangkat",
                "Kunci layar dan amankan data pribadi",
                "Gunakan PIN atau biometrik yang kuat serta aktifkan fitur cari perangkat.",
                "2 menit baca",
                new String[]{
                        "Kunci layar adalah lapisan pertama jika ponsel atau laptop hilang. Gunakan PIN atau kata sandi yang tidak mudah ditebak dan atur waktu kunci otomatis yang singkat.",
                        "Aktifkan fitur cari perangkat dan pencadangan data agar ponsel yang hilang dapat dilacak, dikunci, atau dihapus dari jarak jauh. Simpan cadangan di tempat yang juga terlindungi."
                },
                new String[]{
                        "Gunakan PIN atau kata sandi, bukan pola sederhana.",
                        "Aktifkan kunci otomatis setelah layar tidak digunakan.",
                        "Nyalakan fitur cari perangkat dan cadangkan data penting."
                }));

        tips.add(new Tip(
                "perangkat-izin",
                "perangkat",
                "Periksa izin aplikasi dan sumber unduhan",
                "Hanya pasang aplikasi dari sumber resmi dan berikan izin seperlunya.",
                "2 menit baca",
                new String[]{
                        "Aplikasi yang meminta akses ke kontak, mikrofon, kamera, atau lokasi padahal fiturnya tidak membutuhkan izin tersebut patut dicurigai. Berikan izin hanya saat fitur benar-benar diperlukan.",
                        "Hindari memasang berkas APK dari tautan tidak resmi atau situs yang menjanjikan fitur berbayar secara gratis. Aplikasi modifikasi seperti itu sering menyisipkan iklan berbahaya atau pencuri data."
                },
                new String[]{
                        "Tinjau izin aplikasi secara berkala dan cabut izin yang tidak perlu.",
                        "Unduh aplikasi hanya dari toko aplikasi resmi.",
                        "Hapus aplikasi tak dikenal yang tiba-tiba terpasang."
                }));

        tips.add(new Tip(
                "jaringan-wifi-publik",
                "jaringan",
                "Bijak menggunakan Wi-Fi publik",
                "Hindari mengakses layanan sensitif melalui Wi-Fi publik tanpa perlindungan tambahan.",
                "2 menit baca",
                new String[]{
                        "Jaringan Wi-Fi publik seperti di kafe, stasiun, atau tempat wisata bisa dipantau oleh pihak yang tidak berwenang. Tanpa enkripsi yang memadai, data yang Anda kirim lebih mudah terlihat atau dimodifikasi.",
                        "Gunakan data seluler atau VPN resmi kampus untuk mengakses layanan penting. Tanyakan nama jaringan yang benar kepada pengelola tempat, dan matikan sambungan otomatis ke Wi-Fi publik."
                },
                new String[]{
                        "Jangan login ke layanan penting melalui Wi-Fi publik tanpa VPN tepercaya.",
                        "Matikan opsi tersambung otomatis ke jaringan Wi-Fi publik.",
                        "Lupakan jaringan publik setelah selesai digunakan."
                }));

        tips.add(new Tip(
                "jaringan-mitm",
                "jaringan",
                "Waspadai penyadapan dan titik akses palsu",
                "Peringatan sertifikat bisa menjadi tanda koneksi sedang dicegat.",
                "2 menit baca",
                new String[]{
                        "Serangan man-in-the-middle terjadi ketika penyerang berada di antara perangkat Anda dan tujuan lalu memantau atau mengubah komunikasi. Salah satu bentuknya adalah titik akses Wi-Fi palsu dengan nama yang menyerupai jaringan kampus.",
                        "Jangan mengabaikan peringatan sertifikat di browser, dan jangan memasang sertifikat atau profil VPN dari sumber tidak dikenal. Pastikan alamat situs yang Anda kunjungi benar serta perbarui browser secara rutin."
                },
                new String[]{
                        "Jangan menonaktifkan peringatan keamanan browser.",
                        "Jangan memasang sertifikat atau profil jaringan dari sumber tak dikenal.",
                        "Pastikan nama jaringan kampus sesuai informasi resmi."
                }));

        tips.add(new Tip(
                "jaringan-vpn",
                "jaringan",
                "Gunakan VPN resmi dan kebiasaan aman",
                "VPN melindungi jalur koneksi, tetapi tetap memerlukan kewaspadaan.",
                "2 menit baca",
                new String[]{
                        "VPN membuat jalur komunikasi terenkripsi sehingga lebih sulit disadap di jaringan publik. Namun VPN tidak melindungi Anda dari situs palsu, malware, atau kata sandi yang lemah.",
                        "Gunakan hanya layanan VPN resmi kampus atau penyedia yang sudah diverifikasi. Ketika mengakses layanan internal kampus dari jarak jauh, ikuti panduan IT dan jangan membagikan akun VPN kepada orang lain."
                },
                new String[]{
                        "Gunakan aplikasi VPN resmi dari kampus atau sumber terpercaya.",
                        "Tetap periksa domain dan aktifkan verifikasi dua langkah.",
                        "Jangan berbagi akun atau kredensial VPN dengan siapa pun."
                }));

        TIPS = Collections.unmodifiableList(tips);
    }

    private SecurityTipsData() {
    }

    public static List<Category> categories() {
        return CATEGORIES;
    }

    public static List<Tip> tips() {
        return TIPS;
    }

    public static Category category(String id) {
        if (id == null) return null;
        for (Category category : CATEGORIES) {
            if (category.id.equals(id)) return category;
        }
        return null;
    }

    public static Tip tip(String id) {
        if (id == null) return null;
        for (Tip tip : TIPS) {
            if (tip.id.equals(id)) return tip;
        }
        return null;
    }

    public static List<Tip> tipsFor(String categoryId) {
        if (categoryId == null || CATEGORY_ALL.equals(categoryId)) {
            return TIPS;
        }
        List<Tip> filtered = new ArrayList<>();
        for (Tip tip : TIPS) {
            if (tip.categoryId.equals(categoryId)) {
                filtered.add(tip);
            }
        }
        return Collections.unmodifiableList(filtered);
    }
}
