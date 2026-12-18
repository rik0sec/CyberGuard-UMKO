package com.rikonugroho.cyberguardumko;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.ProgressRingView;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Detail satu hasil kuis dari endpoint /quiz/results/{id}. */
public class QuizResultActivity extends CgActivity {

    private String resultId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(false, "Detail hasil kuis");

        resultId = getIntent().getStringExtra("result_id");
        if (resultId == null || resultId.trim().isEmpty()) {
            showError("Hasil kuis tidak ditemukan.");
            return;
        }

        showLoading();
        load();
    }

    private void load() {
        String token = new SessionManager(this).getToken();
        ApiClient.get(ApiConfig.BASE_URL + "quiz/results/" + resultId, token,
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        if (isFinishing() || isDestroyed()) return;
                        render(response.optJSONObject("data"));
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        if (statusCode == 401) {
                            new SessionManager(QuizResultActivity.this)
                                    .expire(QuizResultActivity.this);
                            return;
                        }
                        showError(message);
                    }
                });
    }

    private void showLoading() {
        content.removeAllViews();
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setBackground(bg(col(R.color.surface_container), 16));
        block.setPadding(dp(20), dp(24), dp(20), dp(24));
        block.addView(skeletonLine(80));
        block.addView(skeletonLine(16));
        block.addView(skeletonLine(12));
        block.addView(skeletonLine(12));
        content.addView(block, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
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
        card.addView(title("Detail tidak dapat dimuat", 18), lp(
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

    private void render(JSONObject data) {
        if (data == null) {
            showError("Data hasil kuis tidak tersedia.");
            return;
        }
        content.removeAllViews();

        int score = (int) Math.round(data.optDouble("skor", 0));
        int total = data.optInt("jumlah_soal");
        int correct = data.optInt("jumlah_benar");
        int wrong = Math.max(0, total - correct);

        LinearLayout hero = card();
        hero.setPadding(dp(20), dp(22), dp(20), dp(22));
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        ProgressRingView ring = new ProgressRingView(this);
        ring.setProgress(score / 100f);
        ring.setValue(score + "%");
        ring.setCaption("SKOR KUIS");
        ring.setColors(col(R.color.surface_high), col(R.color.brand_cyan),
                col(R.color.text_primary), col(R.color.text_muted));
        hero.addView(ring, new LinearLayout.LayoutParams(dp(150), dp(150)));

        String moduleTitle = str(data, "judul_materi");
        hero.addView(title(moduleTitle.isEmpty() ? "Kuis materi" : moduleTitle, 18), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        hero.addView(pill(score >= 70 ? "LULUS" : "PERLU LATIHAN",
                score >= 70 ? col(R.color.status_success_text) : col(R.color.status_warning_text)),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));

        LinearLayout details = card();
        details.setPadding(dp(18), dp(18), dp(18), dp(18));
        details.addView(section("Ringkasan"));
        details.addView(infoRow("Jumlah soal", String.valueOf(total)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        details.addView(infoRow("Jawaban benar", String.valueOf(correct)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        details.addView(infoRow("Jawaban salah", String.valueOf(wrong)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        details.addView(infoRow("Dikerjakan", formatDate(str(data, "submitted_at"))), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        content.addView(details, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        MaterialButton back = primary("Kembali ke riwayat");
        back.setOnClickListener(v -> finish());
        content.addView(back, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
    }

    private LinearLayout infoRow(String label, String value) {
        LinearLayout row = row();
        row.addView(body(label, 12, col(R.color.text_muted)));
        TextView valueView = text(value, 13f, col(R.color.text_primary), true);
        row.addView(valueView, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        row.setGravity(Gravity.CENTER_VERTICAL);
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
