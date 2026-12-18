package com.rikonugroho.cyberguardumko.network;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Klien HTTP sederhana: request di thread latar, callback selalu di main thread. */
public final class ApiClient {

    /** Kode khusus untuk kegagalan koneksi (server mati, tidak ada jaringan, timeout). */
    public static final int ERROR_NETWORK = -1;

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ApiClient() {}

    public interface Callback {
        void onSuccess(JSONObject body);

        /** message bisa null (mis. gagal koneksi); tampilkan teks bawaan di UI. */
        void onError(int statusCode, String message);
    }

    public static void get(String url, String token, Callback callback) {
        request("GET", url, token, null, callback);
    }

    public static void post(String url, String token, JSONObject body, Callback callback) {
        request("POST", url, token, body, callback);
    }

    public static void put(String url, String token, JSONObject body, Callback callback) {
        request("PUT", url, token, body, callback);
    }

    private static void request(final String method, final String url, final String token,
                                final JSONObject requestBody, final Callback callback) {
        EXECUTOR.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("Accept", "application/json");

                if (token != null && !token.isEmpty()) {
                    connection.setRequestProperty("Authorization", "Bearer " + token);
                }

                if ("POST".equals(method) || "PUT".equals(method)) {
                    JSONObject payload = requestBody != null ? requestBody : new JSONObject();
                    byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                    connection.setDoOutput(true);
                    connection.setRequestProperty(
                            "Content-Type", "application/json; charset=UTF-8");
                    connection.setFixedLengthStreamingMode(bytes.length);
                    try (OutputStream out = connection.getOutputStream()) {
                        out.write(bytes);
                    }
                }

                final int code = connection.getResponseCode();
                InputStream stream = code >= 400
                        ? connection.getErrorStream()
                        : connection.getInputStream();

                final JSONObject json = parse(readAll(stream));
                final boolean ok = code >= 200 && code < 300
                        && json != null && json.optBoolean("success", true);

                if (ok) {
                    MAIN.post(() -> callback.onSuccess(json));
                } else {
                    String found = json != null ? extractMessage(json) : null;
                    final String message = found != null
                            ? found
                            : "Respons server tidak valid (kode " + code + ").";
                    MAIN.post(() -> callback.onError(code, message));
                }

            } catch (IOException e) {
                MAIN.post(() -> callback.onError(ERROR_NETWORK, null));
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static JSONObject parse(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return null;
        }
    }

    /** Mendukung format "message" (API kita) dan "messages.error" (respons bawaan CI4). */
    private static String extractMessage(JSONObject json) {
        String message = json.optString("message", "");
        if (!message.isEmpty() && !"null".equals(message)) return message;

        Object messages = json.opt("messages");
        if (messages instanceof JSONObject) {
            JSONObject obj = (JSONObject) messages;
            Iterator<String> keys = obj.keys();
            if (keys.hasNext()) {
                String first = obj.optString(keys.next(), "");
                if (!first.isEmpty()) return first;
            }
        } else if (messages instanceof String) {
            return (String) messages;
        }
        return null;
    }
}
