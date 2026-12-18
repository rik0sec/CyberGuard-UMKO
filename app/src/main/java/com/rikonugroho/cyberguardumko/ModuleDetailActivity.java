package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONObject;

import java.util.Locale;

public class ModuleDetailActivity extends CgActivity {

    private JSONObject module;
    private boolean done = false;
    private boolean loaded = false;
    private boolean saving = false;

    private MaterialButton quizButton;
    private MaterialButton completeButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            module = new JSONObject(getIntent().getStringExtra("module_json"));
        } catch (Exception e) {
            finish();
            return;
        }

        done = "selesai".equalsIgnoreCase(module.optString("progres_status", "belum"));

        scaffold(false, "Materi");
        buildActionBar();
        render();
        loadDetail();
    }

    // =========================
    // ACTION BAR
    // =========================

    private void buildActionBar() {
        LinearLayout bar = addBottomBar();

        quizButton = primary("Mulai kuis");
        quizButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, QuizActivity.class);
            intent.putExtra("module_id", module.optInt("id", 0));
            intent.putExtra("module_title", module.optString("judul", ""));
            startActivity(intent);
        });
        bar.addView(quizButton, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        completeButton = secondary("Tandai selesai");
        completeButton.setOnClickListener(v -> markComplete());
        LinearLayout.LayoutParams completeParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        completeParams.leftMargin = dp(10);
        bar.addView(completeButton, completeParams);

        updateActionBar();
    }

    private void updateActionBar() {
        if (quizButton == null || completeButton == null) return;

        quizButton.setText(done ? "Buka kuis" : "Mulai kuis");

        if (saving) {
            completeButton.setText("Menyimpan...");
            completeButton.setEnabled(false);
            return;
        }

        if (done) {
            completeButton.setText("Materi selesai");
            completeButton.setEnabled(false);
            completeButton.setBackgroundTintList(
                    ColorStateList.valueOf(col(R.color.tint_success)));
            completeButton.setTextColor(col(R.color.status_success_text));
            completeButton.setStrokeColor(
                    ColorStateList.valueOf(col(R.color.border_cyan)));
            completeButton.setIconResource(R.drawable.ic_check);
            completeButton.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
            completeButton.setIconTint(ColorStateList.valueOf(
                    col(R.color.status_success_text)));
        } else {
            completeButton.setText("Tandai selesai");
            completeButton.setEnabled(true);
            completeButton.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
            completeButton.setTextColor(col(R.color.brand_cyan));
            completeButton.setStrokeColor(
                    ColorStateList.valueOf(col(R.color.border_cyan)));
            completeButton.setIcon(null);
        }
    }

    // =========================
    // RENDER
    // =========================

    private void render() {
        content.removeAllViews();

        if (!loaded) {
            content.addView(skeletonBlock(100, 12, 4));
            content.addView(skeletonBlock(240, 26, 10));
            content.addView(skeletonBlock(180, 12, 10));
            content.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 120, 18));
            content.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 120, 12));
            return;
        }

        String category = module.optString("kategori", "Umum");
        String title = module.optString("judul", "Tanpa judul");
        String level = module.optString("tingkat", "Umum");
        int minutes = module.optInt("estimasi_menit", 0);

        TextView categoryPill = pill(category, col(R.color.brand_cyan));
        content.addView(categoryPill, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(title(title, 25), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        LinearLayout meta = row();
        meta.addView(pill(level, levelColor(level)));
        meta.addView(Ui.icon(this, R.drawable.ic_clock, col(R.color.text_muted), 14),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 4));
        meta.addView(text(minutes + " menit baca", 11f, col(R.color.text_muted), false));
        if (done) {
            meta.addView(Ui.icon(this, R.drawable.ic_check_circle,
                            col(R.color.status_success_text), 14),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 4));
            meta.addView(text("Selesai", 11f, col(R.color.status_success_text), true));
        }
        content.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        String summary = module.optString("ringkasan", "");
        if (!summary.isEmpty()) {
            TextView summaryView = body(summary, 14, col(R.color.text_secondary));
            content.addView(summaryView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        }

        String raw = module.isNull("konten") ? "" : module.optString("konten", "").trim();
        if (raw.isEmpty()) {
            content.addView(Ui.emptyState(this, R.drawable.ic_book,
                    "Isi materi belum tersedia",
                    "Materi ini belum memiliki konten. Coba lagi nanti atau hubungi pengajar.",
                    null, null),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
            return;
        }

        renderMarkup(raw);

        if (done) {
            LinearLayout finished = card();
            LinearLayout row = row();
            row.addView(Ui.icon(this, R.drawable.ic_check_circle,
                    col(R.color.status_success_text), 22));
            row.addView(text("Materi ini sudah kamu selesaikan", 14f,
                            col(R.color.status_success_text), true),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
            finished.addView(row);
            finished.addView(body("Uji pemahamanmu lewat kuis, atau baca ulang kapan saja.",
                    12, col(R.color.text_muted)), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
            content.addView(finished, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));
        }
    }

    private View skeletonBlock(int width, int heightDp, int topDp) {
        View block = new View(this);
        block.setBackground(bg(col(R.color.surface_container), 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, dp(heightDp));
        params.topMargin = dp(topDp);
        block.setLayoutParams(params);
        return block;
    }

    /*
     * Format "konten" (blok dipisahkan baris kosong):
     *   TUJUAN:
     *   - poin
     *
     *   ## Judul bagian
     *   Paragraf...
     *   - poin
     *
     *   TIPS: ...
     *   WASPADA: ...
     */
    private void renderMarkup(String raw) {
        String[] blocks = raw.replace("\r\n", "\n").split("\n\\s*\n");

        for (String block : blocks) {
            String trimmed = block.trim();
            if (trimmed.isEmpty()) continue;

            String[] lines = trimmed.split("\n");
            String first = lines[0].trim();

            if (first.startsWith("TUJUAN:")) {
                content.addView(section("Tujuan pembelajaran"), lp(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 28, 0));

                LinearLayout box = card();
                for (int i = 1; i < lines.length; i++) {
                    String line = cleanBullet(lines[i]);
                    if (line.isEmpty()) continue;
                    LinearLayout item = row();
                    item.addView(Ui.icon(this, R.drawable.ic_check,
                            col(R.color.brand_cyan), 16));
                    TextView textView = body(line, 14, col(R.color.text_secondary));
                    item.addView(textView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
                    box.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            box.getChildCount() == 0 ? 0 : 10, 0));
                }
                content.addView(box, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

            } else if (first.startsWith("TIPS:") || first.startsWith("WASPADA:")) {
                boolean isTip = first.startsWith("TIPS:");
                int accent = isTip ? col(R.color.brand_cyan) : col(R.color.status_warning_text);
                int icon = isTip ? R.drawable.ic_lightbulb : R.drawable.ic_warning;

                String head = first.substring(first.indexOf(':') + 1).trim();
                StringBuilder bodyText = new StringBuilder(head);
                for (int i = 1; i < lines.length; i++) {
                    String line = cleanBullet(lines[i]);
                    if (line.isEmpty()) continue;
                    if (bodyText.length() > 0) bodyText.append("\n");
                    bodyText.append("•  ").append(line);
                }

                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(16), dp(16), dp(16), dp(16));
                box.setBackground(bg(Color.argb(22, Color.red(accent), Color.green(accent),
                        Color.blue(accent)), 16,
                        Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent)), 1));

                LinearLayout headRow = row();
                headRow.addView(Ui.icon(this, icon, accent, 18));
                headRow.addView(text(isTip ? "TIPS KEAMANAN" : "PERHATIAN", 11f, accent, true),
                        lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
                box.addView(headRow);

                TextView bodyView = body(bodyText.toString(), 13,
                        col(R.color.text_secondary));
                box.addView(bodyView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

                content.addView(box, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

            } else if (first.startsWith("## ")) {
                LinearLayout heading = row();
                View accent = new View(this);
                accent.setBackgroundColor(col(R.color.brand_cyan));
                heading.addView(accent, new LinearLayout.LayoutParams(dp(3), dp(18)));
                TextView headingView = title(first.substring(3).trim(), 18);
                heading.addView(headingView, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
                content.addView(heading, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

                if (lines.length > 1) {
                    content.addView(blockBody(lines, 1), lp(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
                }

            } else {
                content.addView(blockBody(lines, 0), lp(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
            }
        }
    }

    /** Paragraf + daftar butir dengan indentasi yang rapi. */
    private LinearLayout blockBody(String[] lines, int from) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        StringBuilder paragraph = new StringBuilder();
        for (int i = from; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("- ")) {
                flushParagraph(box, paragraph);
                LinearLayout item = row();
                View dot = new View(this);
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);
                dotBg.setColor(col(R.color.brand_cyan));
                dot.setBackground(dotBg);
                LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                        dp(5), dp(5));
                dotParams.topMargin = dp(7);
                item.addView(dot, dotParams);
                TextView textView = body(line.substring(2).trim(), 14,
                        col(R.color.text_secondary));
                item.addView(textView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));
                box.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
            } else {
                if (paragraph.length() > 0) paragraph.append(" ");
                paragraph.append(line);
            }
        }
        flushParagraph(box, paragraph);
        return box;
    }

    private void flushParagraph(LinearLayout box, StringBuilder paragraph) {
        if (paragraph.length() == 0) return;
        TextView paragraphView = body(paragraph.toString(), 15,
                col(R.color.text_secondary));
        paragraphView.setLineSpacing(dp(5), 1f);
        box.addView(paragraphView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));
        paragraph.setLength(0);
    }

    private String cleanBullet(String raw) {
        String line = raw == null ? "" : raw.trim();
        if (line.startsWith("- ")) line = line.substring(2).trim();
        return line;
    }

    // =========================
    // DATA
    // =========================

    private void loadDetail() {
        int id = module.optInt("id", 0);
        if (id == 0) {
            loaded = true;
            render();
            return;
        }

        ApiClient.get(ApiConfig.BASE_URL + "modules/" + id,
                new SessionManager(this).getToken(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject body) {
                        if (isFinishing() || isDestroyed()) return;
                        JSONObject data = body.optJSONObject("data");
                        if (data != null) {
                            module = data;
                            JSONObject progress = data.optJSONObject("progres");
                            if (progress != null && "selesai".equalsIgnoreCase(
                                    progress.optString("status", ""))) {
                                done = true;
                            }
                        }
                        loaded = true;
                        render();
                        updateActionBar();
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        if (statusCode == 401) {
                            new SessionManager(ModuleDetailActivity.this)
                                    .expire(ModuleDetailActivity.this);
                            return;
                        }
                        loaded = true;
                        render();
                        updateActionBar();
                        if (message != null && !message.isEmpty()) {
                            Toast.makeText(ModuleDetailActivity.this, message,
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void markComplete() {
        if (done || saving) return;

        int id = module.optInt("id", 0);
        if (id == 0) return;

        saving = true;
        updateActionBar();

        JSONObject body = new JSONObject();
        try {
            body.put("status", "selesai");
        } catch (Exception ignored) {
        }

        ApiClient.put(ApiConfig.BASE_URL + "modules/" + id + "/progress",
                new SessionManager(this).getToken(), body, new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        if (isFinishing() || isDestroyed()) return;
                        saving = false;
                        done = true;
                        Toast.makeText(ModuleDetailActivity.this,
                                "Materi ditandai selesai.", Toast.LENGTH_SHORT).show();
                        render();
                        updateActionBar();
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        saving = false;
                        if (statusCode == 401) {
                            new SessionManager(ModuleDetailActivity.this)
                                    .expire(ModuleDetailActivity.this);
                            return;
                        }
                        updateActionBar();
                        Toast.makeText(ModuleDetailActivity.this,
                                message == null || message.isEmpty()
                                        ? "Gagal menyimpan progres." : message,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // =========================
    // UTIL
    // =========================

    private int levelColor(String level) {
        if (level == null) return col(R.color.text_muted);
        switch (level.toLowerCase(Locale.US)) {
            case "pemula":
                return col(R.color.status_success_text);
            case "menengah":
                return col(R.color.status_warning_text);
            case "lanjut":
            case "mahir":
                return col(R.color.status_error_text);
            default:
                return col(R.color.text_muted);
        }
    }
}
