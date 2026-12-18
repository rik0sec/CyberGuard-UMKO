package com.rikonugroho.cyberguardumko.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

import com.rikonugroho.cyberguardumko.MainActivity;
import com.rikonugroho.cyberguardumko.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Satu pintu untuk membaca dan menulis sesi login. */
public class SessionManager {

    private static final String PREFS = "CyberGuardSession";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER = "user";
    private static final String KEY_EXPIRES = "expires_at";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(String token, JSONObject user, String expiresAt) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USER, user != null ? user.toString() : "{}")
                .putString(KEY_EXPIRES, expiresAt == null ? "" : expiresAt)
                .apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, "");
    }

    public JSONObject getUser() {
        try {
            return new JSONObject(prefs.getString(KEY_USER, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    /** True jika token ada dan belum lewat masa berlakunya (waktu server: Asia/Jakarta). */
    public boolean isLoggedIn() {
        if (getToken().isEmpty()) return false;

        String expiresAt = prefs.getString(KEY_EXPIRES, "");
        if (expiresAt.isEmpty()) return true;

        try {
            SimpleDateFormat format =
                    new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
            Date expiry = format.parse(expiresAt);
            return expiry != null && expiry.after(new Date());
        } catch (ParseException e) {
            // Format tidak dikenal: biarkan server yang menolak (401).
            return true;
        }
    }

    public void clear() {
        prefs.edit().clear().apply();
    }

    public void redirectToLogin(Activity from) {
        Intent intent = new Intent(from, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }

    /** Dipanggil saat server membalas 401: hapus sesi lalu kembali ke login. */
    public void expire(Activity from) {
        clear();
        Toast.makeText(from, R.string.session_expired, Toast.LENGTH_LONG).show();
        redirectToLogin(from);
    }
}
