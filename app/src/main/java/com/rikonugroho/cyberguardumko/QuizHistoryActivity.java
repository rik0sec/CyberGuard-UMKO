package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Daftar seluruh hasil kuis mahasiswa dari endpoint /quiz/history. */
public class QuizHistoryActivity extends CgActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(false, "Riwayat kuis");
        showLoading();
        load();
    }

    private void load() {
        String token = new SessionManager(this).getToken();
        ApiClient.get(ApiConfig.BASE_URL + "quiz/history", token, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                render(response.optJSONArray("data"));
            }

            @Override
            public void onError(int statusCode, String message) {
                if (isFinishing() || isDestroyed()) return;
                if (statusCode == 401) {
                    new SessionManager(QuizHistoryActivity.this).expire(QuizHistoryActivity.this);
                    return;
                }
                showError(message);
            }
        });
    }

    private void showLoading() {
        content.removeAllViews();
        for (int i = 0; i < 4; i++) {
            LinearLayout block = new LinearLayout(this);
            block.setOrientation(LinearLayout.VERTICAL);
            block.setBackground(bg(col(R.color.surface_container), 14));
            block.setPadding(dp(16), dp(16), dp(16), dp(16));
            block.addView(skeletonLine(14));
            block.addView(skeletonLine(10));
            block.addView(skeletonLine(8));
            content.addView(block, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, i == 0 ? 4 : 12, 0));
        }
    }

    private View skeletonLine(float heightDp) {
        View line = new View(this);
        line.setBackground(bg(col(R.color.surface_high), 6));
        line.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return line;
    }

    private void showError(String message) {
        content.removeAllViews();
        LinearLayout card = card();
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.addView(iconTile(R.drawable.ic_warning, col(R.color.status_error_text), 44));
        card.addView(title("Riwayat tidak dapat dimuat", 18), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        card.addView(body(message != null ? message
                        : "Periksa koneksi internet dan coba lagi.", 12,
                        col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        MaterialButton retry = secondary("Coba lagi");
        retry.setOnClickListener(v -> {
            showLoading();
            load();
        });
        card.addView(retry, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        content.addView(card);
    }

    private void render(JSONArray data) {
        content.removeAllViews();

        content.addView(body("Skor dan ringkasan dari semua kuis materi yang sudah kamu kerjakan.",
                12, col(R.color.text_muted)), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));

        if (data == null || data.length() == 0) {
            LinearLayout card = card();
            card.setPadding(dp(20), dp(24), dp(20), dp(24));
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.addView(iconTile(R.drawable.ic_trophy, col(R.color.text_muted), 48));
            card.addView(title("Belum ada hasil kuis", 17), lp(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
            TextView desc = body("Kerjakan kuis pada materi pembelajaran untuk melihat hasilnya di sini.",
                    12, col(R.color.text_muted));
            desc.setGravity(Gravity.CENTER);
            card.addView(desc, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
            content.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));
            return;
        }

        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null) continue;
            content.addView(resultRow(item), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, i == 0 ? 18 : 10, 0));
        }
    }

    private LinearLayout resultRow(JSONObject item) {
        String id = str(item, "id");
        String moduleTitle = str(item, "judul_materi");
        if (moduleTitle.isEmpty()) moduleTitle = "Kuis materi";

        int score = (int) Math.round(item.optDouble("skor", 0));
        LinearLayout row = card();
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        row.setBackground(ripple(col(R.color.surface_container), 14,
                col(R.color.border_subtle)));
        row.setClickable(true);
        row.setOnClickListener(v -> {
            Intent intent = new Intent(this, QuizResultActivity.class);
            intent.putExtra("result_id", id);
            intent.putExtra("result_json", item.toString());
            startActivity(intent);
        });

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(text("KUIS MATERI", 9f, col(R.color.brand_cyan), true));
        TextView name = text(moduleTitle, 14f, col(R.color.text_primary), true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        text.addView(name, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        text.addView(body(item.optInt("jumlah_benar") + "/" + item.optInt("jumlah_soal")
                        + " benar  ·  " + formatDate(str(item, "submitted_at")),
                11, col(R.color.text_muted)), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        row.addView(text, weight(12));

        TextView value = text(score + "", 22f,
                score >= 70 ? col(R.color.status_success_text) : col(R.color.brand_cyan), true);
        value.setGravity(Gravity.CENTER);
        row.addView(value, lp(dp(46), ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        row.addView(Ui.icon(this, R.drawable.ic_chevron_right,
                col(R.color.text_muted), 18), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 4, 0));
        return row;
    }

    private String str(JSONObject object, String key) {
        if (object == null || object.isNull(key)) return "";
        return object.optString(key, "").trim();
    }

    private String formatDate(String raw) {
        if (raw.isEmpty()) return "-";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = in.parse(raw);
            if (date == null) return raw;
            return new SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(date);
        } catch (Exception e) {
            return raw;
        }
    }
}
