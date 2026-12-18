package com.rikonugroho.cyberguardumko.network;

import com.rikonugroho.cyberguardumko.BuildConfig;

/**
 * Satu-satunya sumber alamat API untuk seluruh aplikasi.
 *
 * <p>Nilai berasal dari {@code BuildConfig.API_BASE_URL} yang diisi per build type:
 * <ul>
 *     <li>{@code debug}  : backend lokal (dapat dioverride lewat properti Gradle
 *         {@code -PcgDebugApiBaseUrl=...}).</li>
 *     <li>{@code release}: domain HTTPS production. Build release akan ditolak
 *         apabila properti {@code -PcgReleaseApiBaseUrl=...} belum diisi.</li>
 * </ul>
 * Jangan menulis alamat server langsung di kelas ini atau di activity mana pun.
 */
public final class ApiConfig {

    /** Selalu berakhiran "/" agar penggabungan path konsisten. */
    public static final String BASE_URL = normalize(BuildConfig.API_BASE_URL);

    public static final String LOGIN_URL = BASE_URL + "auth/login";

    private ApiConfig() {
        // Kelas konstanta, tidak untuk diinstansiasi.
    }

    private static String normalize(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalStateException(
                    "API_BASE_URL belum dikonfigurasi untuk build ini.");
        }

        String value = raw.trim();
        return value.endsWith("/") ? value : value + "/";
    }
}
