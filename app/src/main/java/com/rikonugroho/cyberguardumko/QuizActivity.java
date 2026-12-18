package com.rikonugroho.cyberguardumko;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.ProgressRingView;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuizActivity extends CgActivity {

    private int moduleId;
    private String moduleTitle = "";

    private JSONArray questions = new JSONArray();
    private int[] selected = new int[0];
    private final Map<Integer, String> optionText = new HashMap<>();
    private final Map<Integer, String> questionText = new HashMap<>();
    private final List<OptionRow> optionRows = new ArrayList<>();
    private final List<View> questionCards = new ArrayList<>();

    private MaterialButton submitButton;
    private View actionBarWrap;
    private TextView answeredView;
    private ProgressBar answeredBar;
    private boolean submitting = false;

    private static class OptionRow {
        LinearLayout container;
        TextView letter;
        TextView label;

        void setSelected(boolean on) {
            int radius = 12;
            if (on) {
                container.setBackground(Ui.ripple(container.getContext(),
                        Ui.color(container.getContext(), R.color.tint_cyan), radius,
                        Ui.color(container.getContext(), R.color.border_cyan)));
                letter.setBackground(letterBackground(true));
                letter.setTextColor(Ui.color(container.getContext(), R.color.text_on_accent));
                label.setTextColor(Ui.color(container.getContext(), R.color.text_primary));
            } else {
                container.setBackground(Ui.ripple(container.getContext(),
                        Ui.color(container.getContext(), R.color.surface_container), radius,
                        Ui.color(container.getContext(), R.color.divider)));
                letter.setBackground(letterBackground(false));
                letter.setTextColor(Ui.color(container.getContext(), R.color.text_muted));
                label.setTextColor(Ui.color(container.getContext(), R.color.text_secondary));
            }
        }

        private GradientDrawable letterBackground(boolean on) {
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            if (on) {
                shape.setColor(Ui.color(container.getContext(), R.color.brand_cyan));
            } else {
                shape.setColor(Color.TRANSPARENT);
                shape.setStroke(Ui.dp(container.getContext(), 1),
                        Ui.color(container.getContext(), R.color.border_input));
            }
            return shape;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        moduleId = getIntent().getIntExtra("module_id", 0);
        moduleTitle = getIntent().getStringExtra("module_title");
        if (moduleTitle == null) moduleTitle = "";

        scaffold(false, "Kuis");
        buildActionBar();
        loadQuiz();
    }

    // =========================
    // ACTION BAR
    // =========================

    private void buildActionBar() {
        LinearLayout bar = addBottomBar();
        actionBarWrap = (View) bar.getParent();

        submitButton = primary("Kirim jawaban");
        submitButton.setEnabled(false);
        submitButton.setOnClickListener(v -> confirmSubmit());
        bar.addView(submitButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    // =========================
    // LOAD
    // =========================

    private void loadQuiz() {
        showSkeleton();

        ApiClient.get(ApiConfig.BASE_URL + "modules/" + moduleId + "/quiz",
                new SessionManager(this).getToken(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject body) {
                        if (isFinishing() || isDestroyed()) return;
                        JSONArray data = body.optJSONArray("data");
                        questions = data == null ? new JSONArray() : data;

                        optionText.clear();
                        questionText.clear();
                        for (int i = 0; i < questions.length(); i++) {
                            JSONObject question = questions.optJSONObject(i);
                            if (question == null) continue;
                            questionText.put(question.optInt("id"),
                                    question.optString("pertanyaan"));
                            JSONArray options = question.optJSONArray("opsi");
                            if (options == null) continue;
                            for (int j = 0; j < options.length(); j++) {
                                JSONObject option = options.optJSONObject(j);
                                if (option != null) {
                                    optionText.put(option.optInt("id"),
                                            option.optString("teks_opsi"));
                                }
                            }
                        }

                        if (questions.length() == 0) {
                            showEmpty();
                        } else {
                            renderQuiz();
                        }
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        if (statusCode == 401) {
                            new SessionManager(QuizActivity.this).expire(QuizActivity.this);
                            return;
                        }
                        showError(message);
                    }
                });
    }

    // =========================
    // STATE TAMPILAN
    // =========================

    private void showSkeleton() {
        if (actionBarWrap != null) actionBarWrap.setVisibility(View.VISIBLE);
        content.removeAllViews();
        content.addView(skeletonBlock(90, 12, 4));
        content.addView(skeletonBlock(240, 24, 10));
        content.addView(skeletonBlock(180, 12, 10));
        content.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 190, 20));
        content.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 190, 12));
    }

    private View skeletonBlock(int width, int heightDp, int topDp) {
        View block = new View(this);
        block.setBackground(bg(col(R.color.surface_container), 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, dp(heightDp));
        params.topMargin = dp(topDp);
        block.setLayoutParams(params);
        return block;
    }

    private void showEmpty() {
        if (actionBarWrap != null) actionBarWrap.setVisibility(View.GONE);
        content.removeAllViews();
        content.addView(section("Kuis materi"));
        content.addView(title(moduleTitle, 22), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(Ui.emptyState(this, R.drawable.ic_trophy,
                        "Kuis belum tersedia",
                        "Materi ini belum memiliki soal kuis. Coba lagi nanti.",
                        "Kembali ke materi", v -> finish()),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
    }

    private void showError(String message) {
        if (actionBarWrap != null) actionBarWrap.setVisibility(View.GONE);
        content.removeAllViews();
        content.addView(section("Kuis materi"));
        content.addView(title(moduleTitle, 22), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(Ui.emptyState(this, R.drawable.ic_refresh,
                        "Kuis gagal dimuat",
                        message == null || message.isEmpty()
                                ? "Periksa koneksi internet lalu coba lagi." : message,
                        "Coba lagi", v -> loadQuiz()),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
    }

    // =========================
    // SOAL
    // =========================

    private void renderQuiz() {
        if (actionBarWrap != null) actionBarWrap.setVisibility(View.VISIBLE);
        content.removeAllViews();
        optionRows.clear();
        questionCards.clear();

        int total = questions.length();
        selected = new int[total];

        content.addView(section("Kuis materi"));
        content.addView(title(moduleTitle.isEmpty() ? "Kuis" : moduleTitle, 22),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        LinearLayout progressHeader = row();
        answeredView = text("Terjawab 0 dari " + total, 12f,
                col(R.color.text_muted), false);
        progressHeader.addView(answeredView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        progressHeader.addView(text(total + " soal", 12f,
                col(R.color.brand_cyan), true));
        content.addView(progressHeader, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        answeredBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        answeredBar.setMax(total);
        answeredBar.setProgress(0);
        answeredBar.setProgressTintList(ColorStateList.valueOf(col(R.color.brand_cyan)));
        answeredBar.setProgressBackgroundTintList(
                ColorStateList.valueOf(col(R.color.surface_high)));
        content.addView(answeredBar, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(6), 8, 0));

        for (int i = 0; i < total; i++) {
            JSONObject question = questions.optJSONObject(i);
            if (question == null) continue;
            content.addView(questionCard(question, i, total), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        }

        content.addView(body("Jawaban bisa diubah sebelum dikirim. Setelah dikirim, hasil dan pembahasan akan ditampilkan.",
                12, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        updateAnsweredState();
    }

    private LinearLayout questionCard(JSONObject question, int index, int total) {
        LinearLayout card = card();
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        LinearLayout head = row();
        TextView number = text(String.valueOf(index + 1), 12f,
                col(R.color.brand_cyan), true);
        number.setGravity(Gravity.CENTER);
        GradientDrawable numberBg = new GradientDrawable();
        numberBg.setShape(GradientDrawable.OVAL);
        numberBg.setColor(col(R.color.tint_cyan));
        numberBg.setStroke(dp(1), col(R.color.border_cyan));
        number.setBackground(numberBg);
        head.addView(number, new LinearLayout.LayoutParams(dp(28), dp(28)));

        TextView questionView = text(question.optString("pertanyaan"), 15f,
                col(R.color.text_primary), true);
        questionView.setLineSpacing(dp(3), 1f);
        head.addView(questionView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        card.addView(head);

        JSONArray options = question.optJSONArray("opsi");
        if (options != null) {
            for (int i = 0; i < options.length(); i++) {
                JSONObject option = options.optJSONObject(i);
                if (option == null) continue;
                card.addView(optionRow(option, index, i), lp(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
            }
        }

        questionCards.add(card);
        return card;
    }

    private LinearLayout optionRow(JSONObject option, int questionIndex, int optionIndex) {
        final int optionId = option.optInt("id");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setGravity(Gravity.CENTER_VERTICAL);
        container.setPadding(dp(12), dp(12), dp(14), dp(12));
        container.setClickable(true);
        container.setFocusable(true);

        TextView letter = text(String.valueOf((char) ('A' + optionIndex)), 11f,
                col(R.color.text_muted), true);
        letter.setGravity(Gravity.CENTER);
        container.addView(letter, new LinearLayout.LayoutParams(dp(26), dp(26)));

        TextView label = body(option.optString("teks_opsi"), 14,
                col(R.color.text_secondary));
        container.addView(label, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

        final OptionRow row = new OptionRow();
        row.container = container;
        row.letter = letter;
        row.label = label;
        row.setSelected(false);
        optionRows.add(row);

        container.setOnClickListener(v -> {
            selected[questionIndex] = optionId;
            for (OptionRow other : optionRows) {
                // Reset hanya baris pada kartu soal yang sama.
                if (isDescendantOf(other.container, (View) container.getParent())) {
                    other.setSelected(false);
                }
            }
            row.setSelected(true);
            updateAnsweredState();
        });

        return container;
    }

    private boolean isDescendantOf(View child, View ancestor) {
        View current = child;
        while (current != null) {
            if (current == ancestor) return true;
            if (!(current.getParent() instanceof View)) return false;
            current = (View) current.getParent();
        }
        return false;
    }

    private void updateAnsweredState() {
        int answered = 0;
        for (int value : selected) {
            if (value != 0) answered++;
        }
        if (answeredView != null) {
            answeredView.setText("Terjawab " + answered + " dari " + questions.length());
        }
        if (answeredBar != null) answeredBar.setProgress(answered);
        if (submitButton != null) {
            submitButton.setEnabled(answered == questions.length() && !submitting);
            submitButton.setText(answered == questions.length()
                    ? "Kirim jawaban" : "Lengkapi " + (questions.length() - answered) + " jawaban lagi");
        }
    }

    // =========================
    // KIRIM
    // =========================

    private void confirmSubmit() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Kirim jawaban?")
                .setMessage("Pastikan seluruh jawaban sudah sesuai. Nilai kuis tidak dapat diubah setelah dikirim.")
                .setNegativeButton("Periksa lagi", null)
                .setPositiveButton("Kirim sekarang", (dialog, which) -> submitAnswers())
                .show();
    }

    private void submitAnswers() {
        int firstUnanswered = -1;
        for (int i = 0; i < selected.length; i++) {
            if (selected[i] == 0) {
                firstUnanswered = i;
                break;
            }
        }
        if (firstUnanswered >= 0) {
            Toast.makeText(this, "Masih ada soal yang belum dijawab.",
                    Toast.LENGTH_SHORT).show();
            if (firstUnanswered < questionCards.size()) {
                final View target = questionCards.get(firstUnanswered);
                scroll.post(() -> scroll.smoothScrollTo(0, target.getTop()));
            }
            return;
        }

        JSONArray answers = new JSONArray();
        try {
            for (int i = 0; i < questions.length(); i++) {
                JSONObject answer = new JSONObject();
                answer.put("question_id", questions.getJSONObject(i).getInt("id"));
                answer.put("option_id", selected[i]);
                answers.put(answer);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyusun jawaban.", Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("answers", answers);
        } catch (Exception e) {
            return;
        }

        submitting = true;
        submitButton.setEnabled(false);
        submitButton.setText("Mengirim...");

        ApiClient.post(ApiConfig.BASE_URL + "modules/" + moduleId + "/quiz/submit",
                new SessionManager(this).getToken(), body, new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        if (isFinishing() || isDestroyed()) return;
                        submitting = false;
                        JSONObject data = response.optJSONObject("data");
                        if (data == null) {
                            Toast.makeText(QuizActivity.this,
                                    "Respons kuis tidak valid.", Toast.LENGTH_LONG).show();
                            updateAnsweredState();
                            return;
                        }
                        renderResult(data);
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        submitting = false;
                        if (statusCode == 401) {
                            new SessionManager(QuizActivity.this).expire(QuizActivity.this);
                            return;
                        }
                        updateAnsweredState();
                        Toast.makeText(QuizActivity.this,
                                message == null || message.isEmpty()
                                        ? "Gagal mengirim jawaban." : message,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // =========================
    // HASIL
    // =========================

    private void renderResult(JSONObject data) {
        if (actionBarWrap != null) actionBarWrap.setVisibility(View.GONE);
        content.removeAllViews();

        int total = data.optInt("jumlah_soal", questions.length());
        int correct = data.optInt("jumlah_benar");
        double score = data.optDouble("skor", 0);
        int accent = score >= 70 ? col(R.color.status_success_text)
                : col(R.color.status_warning_text);

        content.addView(section("Hasil kuis"));
        content.addView(title(moduleTitle.isEmpty() ? "Hasil kuis" : moduleTitle, 22),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        LinearLayout scoreCard = card();
        scoreCard.setGravity(Gravity.CENTER_HORIZONTAL);

        ProgressRingView ring = new ProgressRingView(this);
        ring.setProgress((float) (score / 100f));
        ring.setValue(String.valueOf(Math.round(score)));
        ring.setCaption("SKOR");
        ring.setColors(col(R.color.surface_high), accent,
                col(R.color.text_primary), col(R.color.text_muted));
        scoreCard.addView(ring, new LinearLayout.LayoutParams(dp(132), dp(132)));

        TextView status = text(score >= 70 ? "Lulus" : "Perlu belajar lagi", 16f,
                accent, true);
        scoreCard.addView(status, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        scoreCard.addView(body(correct + " dari " + total + " soal benar", 13,
                col(R.color.text_muted)), lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        scoreCard.addView(body(score >= 70
                        ? "Pemahamanmu sudah baik. Lanjutkan ke materi berikutnya."
                        : "Baca ulang bagian yang belum dikuasai, lalu ulangi kuis.",
                12, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        content.addView(scoreCard, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        LinearLayout stats = row();
        stats.addView(miniStat(String.valueOf(correct), "Benar",
                        col(R.color.status_success_text)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gap.leftMargin = dp(10);
        stats.addView(miniStat(String.valueOf(Math.max(0, total - correct)), "Salah",
                col(R.color.status_error_text)), gap);
        LinearLayout.LayoutParams gap2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gap2.leftMargin = dp(10);
        stats.addView(miniStat(String.valueOf(total), "Total soal",
                col(R.color.brand_cyan)), gap2);
        content.addView(stats, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        content.addView(section("Pembahasan"), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 28, 0));

        JSONArray review = data.optJSONArray("review");
        if (review != null) {
            for (int i = 0; i < review.length(); i++) {
                JSONObject item = review.optJSONObject(i);
                if (item == null) continue;
                content.addView(reviewCard(item, i), lp(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
            }
        }

        MaterialButton retry = secondary("Ulangi kuis");
        retry.setOnClickListener(v -> renderQuiz());
        content.addView(retry, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        MaterialButton back = primary("Kembali ke materi");
        back.setOnClickListener(v -> finish());
        content.addView(back, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
    }

    private LinearLayout reviewCard(JSONObject item, int index) {
        boolean correct = item.optBoolean("is_correct");
        int accent = correct ? col(R.color.status_success_text)
                : col(R.color.status_error_text);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(bg(Color.argb(18, Color.red(accent), Color.green(accent),
                        Color.blue(accent)), 14,
                Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent)), 1));

        LinearLayout head = row();
        head.addView(Ui.icon(this, correct ? R.drawable.ic_check_circle : R.drawable.ic_close,
                accent, 18));
        TextView question = text((index + 1) + ". "
                        + questionText.get(item.optInt("question_id")),
                14f, col(R.color.text_primary), true);
        question.setLineSpacing(dp(3), 1f);
        head.addView(question, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        card.addView(head);

        String chosen = optionText.get(item.optInt("jawaban_dipilih"));
        card.addView(text((correct ? "Jawaban kamu benar" : "Jawaban kamu")
                        + (chosen == null ? "" : ": " + chosen),
                13f, accent, false), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        if (!correct) {
            String right = optionText.get(item.optInt("jawaban_benar"));
            card.addView(text("Jawaban benar: " + (right == null ? "-" : right),
                    13f, col(R.color.status_success_text), true), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        }

        String explanation = item.isNull("penjelasan")
                ? "" : item.optString("penjelasan", "").trim();
        if (!explanation.isEmpty()) {
            card.addView(body(explanation, 12, col(R.color.text_muted)), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }
        return card;
    }

    private LinearLayout miniStat(String value, String label, int accent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.setBackground(bg(col(R.color.surface_container), 12));
        box.addView(title(value, 20));
        box.addView(text(label, 10f, accent, true), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
        return box;
    }
}
