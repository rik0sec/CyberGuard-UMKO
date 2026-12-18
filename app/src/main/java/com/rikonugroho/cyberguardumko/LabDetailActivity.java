package com.rikonugroho.cyberguardumko;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.ProgressRingView;
import com.rikonugroho.cyberguardumko.ui.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LabDetailActivity extends CgActivity {

    private static final Pattern OPT = Pattern.compile("^([A-Da-d])[.)]\\s+(.+)$");

    private int labId;
    private JSONObject lab;
    private JSONObject step;
    private int totalSteps = 0;
    private int stepNo = 0;
    private int attemptId = 0;
    private final ArrayList<JSONObject> doneSteps = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        labId = getIntent().getIntExtra("lab_id", 0);
        scaffold(false, "Lab Simulasi");

        loadDetail();
    }

    // =========================
    // UTIL
    // =========================

    private String str(JSONObject o, String key) {
        if (o == null || o.isNull(key)) return "";
        return o.optString(key, "").trim();
    }

    private void header() {
        content.removeAllViews();
    }

    private void showLoading(String message) {
        header();
        LinearLayout box = card();
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(20), dp(28), dp(20), dp(28));

        ProgressBar spinner = new ProgressBar(this);
        spinner.setIndeterminateTintList(
                ColorStateList.valueOf(col(R.color.brand_cyan)));
        box.addView(spinner, new LinearLayout.LayoutParams(dp(34), dp(34)));
        box.addView(text(message, 14f, col(R.color.text_muted), false),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        content.addView(box, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));
    }

    private void showMessage(String message) {
        header();
        content.addView(Ui.emptyState(this, R.drawable.ic_warning,
                        "Terjadi kendala", message, null, null),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));
    }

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

    // =========================
    // 1. DETAIL LAB
    // =========================

    private void loadDetail() {
        showLoading("Memuat lab...");

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("GET", "labs/" + labId, null);
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                if (e != null) { showMessage(e); return; }
                if (r.optInt("_code") == 200 && r.optJSONObject("data") != null) {
                    lab = r.optJSONObject("data");
                    totalSteps = lab.optInt("total_langkah", 0);
                    setAppBarTitle(str(lab, "judul"));
                    renderIntro();
                } else {
                    showMessage(r.optString("message", "Gagal memuat lab."));
                }
            });
        }).start();
    }

    private void renderIntro() {
        header();
        setAppBarTitle(str(lab, "judul"));

        String category = str(lab, "kategori_kerentanan");
        String level = str(lab, "tingkat");
        String description = str(lab, "deskripsi");

        LinearLayout hero = softCard();
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));

        LinearLayout pills = row();
        pills.addView(pill(category.isEmpty() ? "Umum" : category,
                col(R.color.brand_cyan)));
        if (!level.isEmpty()) {
            pills.addView(pill(level, levelColor(level)),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        }
        hero.addView(pills);

        hero.addView(title(str(lab, "judul"), 24), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        if (!description.isEmpty()) {
            hero.addView(body(description, 14, col(R.color.text_secondary)), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }

        LinearLayout meta = row();
        meta.addView(Ui.icon(this, R.drawable.ic_clock, col(R.color.text_muted), 15));
        meta.addView(text(lab.optInt("estimasi_menit", 0) + " menit", 12f,
                        col(R.color.text_muted), false),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));
        meta.addView(text("•", 12f, col(R.color.text_muted), false),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        meta.addView(text(totalSteps + " langkah", 12f, col(R.color.text_muted), false));
        hero.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        content.addView(hero);

        JSONArray steps = lab.optJSONArray("langkah");
        if (steps != null && steps.length() > 0) {
            content.addView(section("Alur latihan"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

            LinearLayout flow = card();
            flow.setPadding(dp(16), dp(6), dp(16), dp(6));
            int visibleIndex = 0;
            for (int i = 0; i < steps.length(); i++) {
                JSONObject s = steps.optJSONObject(i);
                if (s == null) continue;

                LinearLayout item = row();
                item.setPadding(0, dp(12), 0, dp(12));

                TextView number = text(String.valueOf(i + 1), 12f,
                        col(R.color.brand_cyan), true);
                number.setGravity(Gravity.CENTER);
                number.setBackground(bg(col(R.color.tint_cyan), 50,
                        col(R.color.border_cyan), 1));
                item.addView(number, new LinearLayout.LayoutParams(dp(30), dp(30)));

                TextView stepTitle = text(str(s, "judul"), 14f,
                        col(R.color.text_primary), false);
                stepTitle.setMaxLines(2);
                stepTitle.setEllipsize(TextUtils.TruncateAt.END);
                item.addView(stepTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

                flow.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        visibleIndex == 0 ? 0 : 1, 0));
                visibleIndex++;
            }
            content.addView(flow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        LinearLayout note = row();
        note.setPadding(dp(14), dp(14), dp(14), dp(14));
        note.setBackground(bg(col(R.color.tint_cyan), 14,
                col(R.color.border_cyan), 1));
        note.addView(Ui.icon(this, R.drawable.ic_shield_check,
                col(R.color.brand_cyan), 20));
        note.addView(body("Latihan berjalan di lingkungan simulasi. Semua input hanya diproses di sandbox server.",
                        12, col(R.color.text_secondary)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        content.addView(note, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        MaterialButton start = primary("Mulai Lab");
        start.setIconResource(R.drawable.ic_play);
        start.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        start.setIconTint(ColorStateList.valueOf(col(R.color.text_on_accent)));
        start.setOnClickListener(v -> startLab(start));
        content.addView(start, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
    }

    // =========================
    // 2. MULAI LAB
    // =========================

    private void startLab(MaterialButton btn) {
        btn.setEnabled(false);
        btn.setText("Memulai...");
        btn.setIcon(null);

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("POST", "labs/" + labId + "/start", "{}");
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                JSONObject d = (r == null) ? null : r.optJSONObject("data");
                int code = (r == null) ? 0 : r.optInt("_code");

                if (e == null && (code == 200 || code == 201) && d != null
                        && d.optJSONObject("langkah_pertama") != null) {
                    attemptId = d.optInt("attempt_id");
                    step = d.optJSONObject("langkah_pertama");
                    stepNo = 1;
                    renderStep();
                } else {
                    btn.setEnabled(true);
                    btn.setText("Mulai Lab");
                    btn.setIconResource(R.drawable.ic_play);
                    Toast.makeText(this,
                            e != null ? e : (r == null ? "Gagal memulai lab."
                                    : r.optString("message", "Gagal memulai lab.")),
                            Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    // =========================
    // 3. LANGKAH
    // =========================

    private void renderStep() {
        header();

        content.addView(text("LANGKAH " + stepNo + " DARI " + totalSteps,
                        11f, col(R.color.brand_cyan), true),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));

        ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(Math.max(totalSteps, stepNo));
        bar.setProgress(stepNo);
        bar.setProgressTintList(ColorStateList.valueOf(col(R.color.brand_cyan)));
        bar.setProgressBackgroundTintList(
                ColorStateList.valueOf(col(R.color.surface_high)));
        content.addView(bar, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(6), 12, 0));

        content.addView(title(str(step, "judul"), 22), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        String tipe = str(step, "tipe_langkah");
        String tipeLabel;
        int tipeColor;
        switch (tipe) {
            case "praktik":
                tipeLabel = "Praktik";
                tipeColor = col(R.color.brand_cyan);
                break;
            case "pilihan_ganda":
                tipeLabel = "Pilihan ganda";
                tipeColor = col(R.color.status_warning_text);
                break;
            case "mitigasi":
                tipeLabel = "Mitigasi";
                tipeColor = col(R.color.status_success_text);
                break;
            default:
                tipeLabel = "Baca";
                tipeColor = col(R.color.text_muted);
                break;
        }
        content.addView(pill(tipeLabel, tipeColor), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        // Pisahkan teks soal dan pilihan (baris "A. ...", "B. ...")
        StringBuilder body = new StringBuilder();
        ArrayList<String> letters = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();

        for (String line : str(step, "instruksi").replace("\r\n", "\n").split("\n")) {
            Matcher m = OPT.matcher(line.trim());
            if (m.matches()) {
                letters.add(m.group(1).toUpperCase(Locale.US));
                labels.add(m.group(2));
            } else {
                if (body.length() > 0) body.append("\n");
                body.append(line);
            }
        }

        LinearLayout instruction = card();
        instruction.setBackground(ripple(col(R.color.surface_elevated), 16,
                col(R.color.divider)));
        TextView instructionText = body(body.toString().trim(), 14,
                col(R.color.text_primary));
        instruction.addView(instructionText);
        content.addView(instruction, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        if (str(lab, "kategori_kerentanan").contains("XSS") && tipe.equals("praktik")) {
            addPayloadPanel();
        }
        if (str(lab, "kategori_kerentanan").contains("SQL") && tipe.equals("praktik")) {
            addSqliPanel();
        }
        if (str(lab, "kategori_kerentanan").contains("Access Control") && tipe.equals("praktik")) {
            addIdorPanel();
        }

        final boolean reading = tipe.equals("baca");
        final boolean hasOptions = !letters.isEmpty();
        final String[] selected = {""};
        final ArrayList<LinearLayout> optionRows = new ArrayList<>();
        final ArrayList<TextView> optionBadges = new ArrayList<>();
        final ArrayList<TextView> optionLabels = new ArrayList<>();
        EditText inputRef = null;

        if (hasOptions) {
            for (int i = 0; i < letters.size(); i++) {
                final int index = i;
                final String letter = letters.get(i);

                LinearLayout option = row();
                option.setPadding(dp(14), dp(14), dp(14), dp(14));
                option.setBackground(ripple(col(R.color.surface_elevated), 14,
                        col(R.color.divider)));
                option.setClickable(true);

                TextView badge = text(letter, 12f, col(R.color.text_muted), true);
                badge.setGravity(Gravity.CENTER);
                badge.setBackground(bg(col(R.color.surface_container), 50));
                option.addView(badge, new LinearLayout.LayoutParams(dp(30), dp(30)));

                TextView label = text(labels.get(i), 14f,
                        col(R.color.text_primary), false);
                label.setLineSpacing(dp(3), 1f);
                option.addView(label, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

                optionRows.add(option);
                optionBadges.add(badge);
                optionLabels.add(label);

                option.setOnClickListener(v -> {
                    selected[0] = letter;
                    for (int j = 0; j < optionRows.size(); j++) {
                        boolean on = j == index;
                        optionRows.get(j).setBackground(on
                                ? ripple(col(R.color.tint_cyan), 14,
                                col(R.color.border_cyan))
                                : ripple(col(R.color.surface_elevated), 14,
                                col(R.color.divider)));
                        optionBadges.get(j).setBackground(bg(on
                                        ? col(R.color.brand_cyan)
                                        : col(R.color.surface_container), 50));
                        optionBadges.get(j).setTextColor(on
                                ? col(R.color.text_on_accent)
                                : col(R.color.text_muted));
                        optionLabels.get(j).setTextColor(on
                                ? col(R.color.brand_cyan)
                                : col(R.color.text_primary));
                    }
                });

                content.addView(option, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
            }
        } else if (!reading) {
            inputRef = field("Ketik jawaban Anda...", InputType.TYPE_CLASS_TEXT);
            content.addView(inputRef, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(52), 16, 0));
        }
        final EditText input = inputRef;

        // Kotak umpan balik (jawaban salah)
        final TextView feedback = text("", 13f, col(R.color.status_error_text), true);
        feedback.setPadding(dp(14), dp(12), dp(14), dp(12));
        feedback.setBackground(bg(col(R.color.tint_error), 12,
                col(R.color.border_error), 1));
        feedback.setVisibility(View.GONE);
        content.addView(feedback, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        // Kotak petunjuk
        final LinearLayout hintBox = new LinearLayout(this);
        hintBox.setOrientation(LinearLayout.VERTICAL);
        hintBox.setPadding(dp(16), dp(14), dp(16), dp(14));
        hintBox.setBackground(bg(col(R.color.tint_warning), 14,
                col(R.color.border_error), 1));
        hintBox.setVisibility(View.GONE);

        LinearLayout hintHead = row();
        hintHead.addView(Ui.icon(this, R.drawable.ic_lightbulb,
                col(R.color.status_warning_text), 18));
        hintHead.addView(text("PETUNJUK", 11f,
                        col(R.color.status_warning_text), true),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        hintBox.addView(hintHead);

        final TextView hintText = body("", 13, col(R.color.text_secondary));
        hintBox.addView(hintText, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(hintBox, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        if (!reading && !str(step, "petunjuk").isEmpty()) {
            MaterialButton hintButton = secondary("Gunakan petunjuk");
            hintButton.setIconResource(R.drawable.ic_lightbulb);
            hintButton.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
            hintButton.setIconTint(ColorStateList.valueOf(
                    col(R.color.brand_cyan)));
            hintButton.setOnClickListener(v -> requestHint(hintBox, hintText));
            content.addView(hintButton, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        }

        final MaterialButton submit = primary(reading ? "Lanjut" : "Kirim jawaban");
        submit.setOnClickListener(v -> {
            String answer = "";
            if (!reading) {
                answer = hasOptions ? selected[0]
                        : (input == null ? "" : input.getText().toString().trim());
                if (answer.isEmpty()) {
                    Toast.makeText(this, hasOptions ? "Pilih salah satu jawaban."
                            : "Isi jawaban dulu.", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            sendAnswer(answer, submit, feedback);
        });
        content.addView(submit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        if (!doneSteps.isEmpty()) {
            MaterialButton prev = ghost("←  Langkah sebelumnya");
            prev.setOnClickListener(v -> renderReview(doneSteps.size() - 1));
            content.addView(prev, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        }
    }

    private EditText field(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setHintTextColor(col(R.color.text_hint));
        input.setTextColor(col(R.color.text_primary));
        input.setTextSize(14f);
        input.setSingleLine(true);
        input.setInputType(inputType);
        input.setBackgroundResource(R.drawable.bg_field_input);
        input.setPadding(dp(14), 0, dp(14), 0);
        return input;
    }

    private void requestHint(LinearLayout hintBox, TextView hintText) {
        final int sid = step.optInt("id");

        new Thread(() -> {
            JSONObject res = null;
            try {
                res = call("POST", "labs/attempts/" + attemptId + "/steps/" + sid,
                        "{\"gunakan_petunjuk\":true}");
            } catch (Exception ignored) {
            }
            final JSONObject r = res;

            runOnUiThread(() -> {
                JSONObject d = (r == null) ? null : r.optJSONObject("data");
                if (d != null && !str(d, "petunjuk").isEmpty()) {
                    hintText.setText(str(d, "petunjuk"));
                    hintBox.setVisibility(View.VISIBLE);
                } else {
                    Toast.makeText(this, "Petunjuk tidak tersedia.",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void sendAnswer(String answer, MaterialButton submit, TextView feedback) {
        final String body;
        try {
            body = new JSONObject().put("jawaban", answer).toString();
        } catch (Exception e) {
            return;
        }

        submit.setEnabled(false);
        submit.setText("Mengirim...");
        final int sid = step.optInt("id");

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("POST", "labs/attempts/" + attemptId + "/steps/" + sid, body);
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                submit.setEnabled(true);
                submit.setText(str(step, "tipe_langkah").equals("baca")
                        ? "Lanjut" : "Kirim jawaban");

                if (e != null) {
                    Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                    return;
                }

                JSONObject d = r.optJSONObject("data");
                if (r.optInt("_code") != 200 || d == null) {
                    Toast.makeText(this, r.optString("message",
                            "Gagal mengirim jawaban."), Toast.LENGTH_LONG).show();
                    return;
                }

                if (d.optBoolean("is_correct")) {
                    renderFeedback(d);
                } else {
                    feedback.setText("Jawaban belum tepat. Coba lagi atau gunakan petunjuk.");
                    feedback.setVisibility(View.VISIBLE);
                }
            });
        }).start();
    }

    // =========================
    // 4. HASIL LANGKAH
    // =========================

    private void renderFeedback(JSONObject d) {
        final String sim = str(d, "respons_simulasi");
        final String exp = str(d, "penjelasan");
        final boolean allDone = d.optBoolean("semua_langkah_selesai");
        final JSONObject next = d.optJSONObject("langkah_berikutnya");
        recordDone(step, sim, exp);

        // Langkah baca tanpa isi umpan balik: langsung lanjut
        if (sim.isEmpty() && exp.isEmpty()) {
            advance(allDone, next);
            return;
        }

        header();

        LinearLayout success = row();
        success.addView(Ui.icon(this, R.drawable.ic_check_circle,
                col(R.color.status_success_text), 22));
        success.addView(text("Jawaban benar", 14f,
                        col(R.color.status_success_text), true),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        content.addView(success, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));

        content.addView(title(str(step, "judul"), 20), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        if (!sim.isEmpty()) {
            content.addView(section("Hasil simulasi"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
            content.addView(terminal(sim), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        if (!exp.isEmpty()) {
            content.addView(section("Penjelasan"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
            LinearLayout explanation = card();
            explanation.addView(body(exp, 14, col(R.color.text_secondary)));
            content.addView(explanation, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        MaterialButton button = primary(allDone
                ? "Selesaikan Lab" : "Langkah berikutnya");
        if (!allDone) {
            button.setIconResource(R.drawable.ic_chevron_right);
            button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_END);
            button.setIconTint(ColorStateList.valueOf(col(R.color.text_on_accent)));
        } else {
            button.setIconResource(R.drawable.ic_check);
            button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
            button.setIconTint(ColorStateList.valueOf(col(R.color.text_on_accent)));
        }
        button.setOnClickListener(v -> advance(allDone, next));
        content.addView(button, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
    }

    private LinearLayout terminal(String output) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        box.setBackgroundResource(R.drawable.bg_terminal);

        LinearLayout head = row();
        head.addView(Ui.icon(this, R.drawable.ic_terminal,
                col(R.color.status_success_text), 14));
        head.addView(text("OUTPUT", 10f,
                        col(R.color.status_success_text), true),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        box.addView(head);

        TextView textView = Ui.monoText(this, output, 12,
                col(R.color.status_success_text));
        textView.setTextIsSelectable(true);
        box.addView(textView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        return box;
    }

    // =========================
    // NAVIGASI: TINJAU LANGKAH SEBELUMNYA (hanya baca)
    // =========================

    private void recordDone(JSONObject st, String sim, String exp) {
        try {
            int sid = st.optInt("id");
            for (JSONObject o : doneSteps) {
                if (o.optInt("id") == sid) return;
            }
            JSONObject o = new JSONObject();
            o.put("id", sid);
            o.put("judul", str(st, "judul"));
            o.put("instruksi", str(st, "instruksi"));
            o.put("sim", sim);
            o.put("exp", exp);
            doneSteps.add(o);
        } catch (Exception ignored) {
        }
    }

    private void renderReview(final int idx) {
        header();
        JSONObject o = doneSteps.get(idx);

        content.addView(text("LANGKAH " + (idx + 1) + " DARI " + totalSteps
                        + "  •  SUDAH SELESAI", 11f,
                        col(R.color.status_success_text), true),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        content.addView(title(str(o, "judul"), 22), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        LinearLayout instruction = card();
        instruction.addView(body(str(o, "instruksi"), 14,
                col(R.color.text_secondary)));
        content.addView(instruction, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        String sim = str(o, "sim");
        if (!sim.isEmpty()) {
            content.addView(section("Hasil simulasi"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
            content.addView(terminal(sim), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        String exp = str(o, "exp");
        if (!exp.isEmpty()) {
            content.addView(section("Penjelasan"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
            LinearLayout explanation = card();
            explanation.addView(body(exp, 14, col(R.color.text_secondary)));
            content.addView(explanation, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        LinearLayout nav = row();
        if (idx > 0) {
            MaterialButton prev = secondary("←  Sebelumnya");
            prev.setOnClickListener(v -> renderReview(idx - 1));
            nav.addView(prev, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        final boolean last = idx >= doneSteps.size() - 1;
        MaterialButton next = primary(last ? "Ke langkah saat ini" : "Selanjutnya");
        next.setOnClickListener(v -> {
            if (last) renderStep();
            else renderReview(idx + 1);
        });
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (idx > 0) nextParams.leftMargin = dp(10);
        nav.addView(next, nextParams);

        content.addView(nav, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
    }

    private void advance(boolean allDone, JSONObject next) {
        if (allDone || next == null) {
            finishLab();
        } else {
            step = next;
            stepNo++;
            renderStep();
        }
    }

    // =========================
    // 5. SELESAI
    // =========================

    private void finishLab() {
        showLoading("Menyelesaikan lab...");

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("POST", "labs/attempts/" + attemptId + "/finish", "{}");
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                JSONObject d = (r == null) ? null : r.optJSONObject("data");
                if (e == null && r.optInt("_code") == 200 && d != null) {
                    renderResult(d);
                } else {
                    showMessage(e != null ? e
                            : r.optString("message", "Gagal menyelesaikan lab."));
                }
            });
        }).start();
    }

    private void renderResult(JSONObject d) {
        header();
        setAppBarTitle("Hasil Lab");

        int score = (int) Math.round(d.optDouble("skor", 0));

        LinearLayout hero = card();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(20), dp(24), dp(20), dp(24));

        ProgressRingView ring = new ProgressRingView(this);
        ring.setLayoutParams(new LinearLayout.LayoutParams(dp(150), dp(150)));
        ring.setProgress(score / 100f);
        ring.setValue(String.valueOf(score));
        ring.setCaption("SKOR");
        ring.setColors(col(R.color.surface_high),
                score >= 70 ? col(R.color.status_success_text)
                        : col(R.color.brand_cyan),
                col(R.color.text_primary), col(R.color.text_muted));
        hero.addView(ring);

        hero.addView(title("Lab selesai", 20), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        hero.addView(body("Kerja bagus! Kamu telah menyelesaikan seluruh langkah lab ini.",
                        13, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));

        LinearLayout stats = card();
        stats.addView(statRow(R.drawable.ic_refresh, "Percobaan jawaban",
                String.valueOf(d.optInt("jumlah_percobaan"))));
        stats.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 12, 0));
        stats.addView(statRow(R.drawable.ic_lightbulb, "Petunjuk digunakan",
                String.valueOf(d.optInt("jumlah_petunjuk"))),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        content.addView(stats, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        MaterialButton back = primary("Kembali ke daftar lab");
        back.setOnClickListener(v -> finish());
        content.addView(back, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
    }

    private LinearLayout statRow(int icon, String label, String value) {
        LinearLayout item = row();
        item.addView(iconTile(icon, col(R.color.brand_cyan), 36));
        item.addView(text(label, 13f, col(R.color.text_secondary), false),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));
        item.addView(text(value, 16f, col(R.color.text_primary), true));
        return item;
    }

    // =========================
    // PANEL COBA PAYLOAD (LAB XSS)
    // Payload hanya dikirim ke server sandbox dan hasilnya ditampilkan sebagai TEKS.
    // Tidak ada WebView, tidak ada eksekusi di perangkat.
    // =========================

    private void addPayloadPanel() {
        content.addView(section("Coba payload"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        LinearLayout panel = card();

        LinearLayout head = row();
        head.addView(iconTile(R.drawable.ic_terminal, col(R.color.brand_cyan), 38));
        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        headText.addView(text("Uji XSS Reflected", 14f,
                col(R.color.text_primary), true));
        headText.addView(body("Masukkan input untuk melihat hasilnya di sandbox.",
                11, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
        head.addView(headText, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));
        panel.addView(head);

        final EditText et = field("Ketik kata kunci pencarian...",
                InputType.TYPE_CLASS_TEXT);
        panel.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(50), 14, 0));

        final MaterialButton send = secondary("Kirim ke sandbox");
        send.setIconResource(R.drawable.ic_play);
        send.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        send.setIconTint(ColorStateList.valueOf(col(R.color.brand_cyan)));
        panel.addView(send, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        final TextView status = text("", 13f,
                col(R.color.status_success_text), true);
        status.setVisibility(View.GONE);
        panel.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        final TextView out = Ui.monoText(this, "", 11,
                col(R.color.text_secondary));
        out.setTextIsSelectable(true);
        out.setVisibility(View.GONE);
        panel.addView(out, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        panel.addView(body("Hasil ditampilkan sebagai teks. Payload tidak dijalankan di perangkat Anda.",
                        11, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        content.addView(panel, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        send.setOnClickListener(v -> {
            final String q = et.getText().toString();
            if (q.trim().isEmpty()) {
                Toast.makeText(this, "Isi input dulu.", Toast.LENGTH_SHORT).show();
                return;
            }
            send.setEnabled(false);
            send.setText("Mengirim...");
            send.setIcon(null);

            new Thread(() -> {
                JSONObject res = null;
                String err = null;
                try {
                    res = call("GET", "sandbox/xss/search?q="
                            + URLEncoder.encode(q, "UTF-8"), null);
                } catch (Exception e) {
                    err = "Koneksi gagal: " + e.getMessage();
                }
                final JSONObject r = res;
                final String e = err;

                runOnUiThread(() -> {
                    send.setEnabled(true);
                    send.setText("Kirim ke sandbox");
                    send.setIconResource(R.drawable.ic_play);

                    if (e != null) {
                        Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (r.optInt("_code") != 200) {
                        Toast.makeText(this, r.optString("message",
                                "Gagal mengirim input."), Toast.LENGTH_LONG).show();
                        return;
                    }

                    boolean triggered = r.optBoolean("xss_terpicu");
                    String flag = str(r, "flag");

                    if (triggered) {
                        status.setTextColor(col(R.color.status_warning_text));
                        status.setText("XSS terpicu! Flag: " + flag
                                + "\nSalin flag ini ke kolom jawaban di bawah.");
                    } else {
                        status.setTextColor(col(R.color.status_success_text));
                        status.setText("Belum ada JavaScript yang terpicu.");
                    }
                    status.setVisibility(View.VISIBLE);

                    out.setText("HTML YANG DIHASILKAN (rentan):\n"
                            + str(r, "html_dihasilkan")
                            + "\n\nVERSI AMAN (di-encode):\n"
                            + str(r, "html_aman_pembanding"));
                    out.setVisibility(View.VISIBLE);
                });
            }).start();
        });
    }

    // =========================
    // PANEL COBA INPUT (LAB SQL INJECTION)
    // Input hanya dikirim ke sandbox (SQLite in-memory, data palsu).
    // Hasil ditampilkan sebagai teks.
    // =========================

    private void addSqliPanel() {
        content.addView(section("Coba input kategori"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        LinearLayout panel = card();

        LinearLayout head = row();
        head.addView(iconTile(R.drawable.ic_terminal, col(R.color.brand_cyan), 38));
        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        headText.addView(text("Uji SQL Injection", 14f,
                col(R.color.text_primary), true));
        headText.addView(body("Query dijalankan pada database simulasi.",
                11, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
        head.addView(headText, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));
        panel.addView(head);

        final EditText et = field("Ketik kategori, misalnya Gadgets",
                InputType.TYPE_CLASS_TEXT);
        panel.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(50), 14, 0));

        final MaterialButton send = secondary("Kirim ke sandbox");
        send.setIconResource(R.drawable.ic_play);
        send.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        send.setIconTint(ColorStateList.valueOf(col(R.color.brand_cyan)));
        panel.addView(send, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        final TextView status = text("", 13f,
                col(R.color.status_success_text), true);
        status.setVisibility(View.GONE);
        panel.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        final TextView out = Ui.monoText(this, "", 11,
                col(R.color.text_secondary));
        out.setTextIsSelectable(true);
        out.setVisibility(View.GONE);
        panel.addView(out, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        panel.addView(body("Berjalan di database simulasi dengan data palsu. Hasil ditampilkan sebagai teks.",
                        11, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        content.addView(panel, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        send.setOnClickListener(v -> {
            final String q = et.getText().toString();
            if (q.trim().isEmpty()) {
                Toast.makeText(this, "Isi input dulu.", Toast.LENGTH_SHORT).show();
                return;
            }
            send.setEnabled(false);
            send.setText("Mengirim...");
            send.setIcon(null);

            new Thread(() -> {
                JSONObject res = null;
                String err = null;
                try {
                    res = call("GET", "sandbox/sqli/products?category="
                            + URLEncoder.encode(q, "UTF-8"), null);
                } catch (Exception e) {
                    err = "Koneksi gagal: " + e.getMessage();
                }
                final JSONObject r = res;
                final String e = err;

                runOnUiThread(() -> {
                    send.setEnabled(true);
                    send.setText("Kirim ke sandbox");
                    send.setIconResource(R.drawable.ic_play);

                    if (e != null) {
                        Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                        return;
                    }

                    String query = str(r, "query_dieksekusi");
                    StringBuilder sb = new StringBuilder();

                    if (!query.isEmpty()) {
                        sb.append("QUERY YANG DIEKSEKUSI:\n").append(query).append("\n\n");
                    }

                    if (r.optBoolean("success")) {
                        status.setTextColor(col(R.color.status_success_text));
                        status.setText("Total produk: " + r.optInt("total"));

                        JSONArray data = r.optJSONArray("data");
                        sb.append("HASIL:\n");
                        if (data == null || data.length() == 0) {
                            sb.append("(tidak ada produk)");
                        } else {
                            for (int i = 0; i < data.length(); i++) {
                                JSONObject o = data.optJSONObject(i);
                                if (o == null) continue;
                                sb.append(o.optInt("id")).append(" | ")
                                        .append(o.optString("name")).append(" | ")
                                        .append(o.optString("category")).append(" | ")
                                        .append(o.optInt("price")).append("\n");
                            }
                        }
                    } else if (!query.isEmpty()) {
                        status.setTextColor(col(R.color.status_error_text));
                        status.setText("Query gagal dijalankan.");
                        sb.append("PESAN DATABASE:\n").append(str(r, "message"));
                    } else {
                        Toast.makeText(this, r.optString("message",
                                "Gagal mengirim input."), Toast.LENGTH_LONG).show();
                        return;
                    }

                    status.setVisibility(View.VISIBLE);
                    out.setText(sb.toString().trim());
                    out.setVisibility(View.VISIBLE);
                });
            }).start();
        });
    }

    // =========================
    // PANEL COBA (LAB IDOR)
    // Permintaan hanya ke sandbox dengan data palsu. Hasil ditampilkan sebagai teks.
    // =========================

    private void addIdorPanel() {
        content.addView(section("Coba pesanan"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        LinearLayout panel = card();

        LinearLayout head = row();
        head.addView(iconTile(R.drawable.ic_terminal, col(R.color.brand_cyan), 38));
        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        headText.addView(text("Uji IDOR", 14f, col(R.color.text_primary), true));
        headText.addView(body("Login simulasi sebagai: alice",
                11, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
        head.addView(headText, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));
        panel.addView(head);

        final MaterialButton listBtn = secondary("Lihat pesanan saya");
        listBtn.setIconResource(R.drawable.ic_search);
        listBtn.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        listBtn.setIconTint(ColorStateList.valueOf(col(R.color.brand_cyan)));
        panel.addView(listBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        final EditText et = field("ID pesanan, misalnya 101",
                InputType.TYPE_CLASS_NUMBER);
        panel.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(50), 12, 0));

        final MaterialButton openBtn = secondary("Buka pesanan");
        openBtn.setIconResource(R.drawable.ic_arrow_up_right);
        openBtn.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        openBtn.setIconTint(ColorStateList.valueOf(col(R.color.brand_cyan)));
        panel.addView(openBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        final TextView out = Ui.monoText(this, "", 11,
                col(R.color.text_secondary));
        out.setTextIsSelectable(true);
        out.setVisibility(View.GONE);
        panel.addView(out, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        panel.addView(body("Data simulasi (palsu). Hasil ditampilkan sebagai teks.",
                        11, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        content.addView(panel, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        listBtn.setOnClickListener(v -> runIdor("sandbox/idor/orders", false,
                listBtn, "Lihat pesanan saya", out));
        openBtn.setOnClickListener(v -> {
            String id = et.getText().toString().trim();
            if (id.isEmpty()) {
                Toast.makeText(this, "Isi ID pesanan dulu.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            runIdor("sandbox/idor/orders/" + id, true, openBtn,
                    "Buka pesanan", out);
        });
    }

    private void runIdor(final String path, final boolean detail,
                         final MaterialButton btn, final String label,
                         final TextView out) {
        btn.setEnabled(false);
        btn.setText("Mengirim...");
        btn.setIcon(null);

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("GET", path, null);
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                btn.setEnabled(true);
                btn.setText(label);
                btn.setIconResource(detail
                        ? R.drawable.ic_arrow_up_right : R.drawable.ic_search);

                if (e != null) {
                    Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                    return;
                }

                StringBuilder sb = new StringBuilder();
                sb.append("GET /").append(path).append("\n\n");

                if (r.optInt("_code") == 404) {
                    sb.append("Pesanan tidak ditemukan.");
                } else if (!r.optBoolean("success")) {
                    sb.append(r.optString("message", "Permintaan gagal."));
                } else if (detail) {
                    JSONObject o = r.optJSONObject("data");
                    if (o != null) {
                        sb.append("ID      : ").append(o.optInt("id")).append("\n")
                          .append("Pemilik : ").append(o.optString("pemilik")).append("\n")
                          .append("Item    : ").append(o.optString("item")).append("\n")
                          .append("Total   : ").append(o.optInt("total")).append("\n")
                          .append("Catatan : ").append(o.optString("catatan"));
                    }
                } else {
                    JSONArray data = r.optJSONArray("data");
                    sb.append("Login sebagai: ").append(r.optString("login_sebagai")).append("\n");
                    if (data != null) {
                        for (int i = 0; i < data.length(); i++) {
                            JSONObject o = data.optJSONObject(i);
                            if (o == null) continue;
                            sb.append(o.optInt("id")).append(" | ")
                              .append(o.optString("item")).append(" | ")
                              .append(o.optInt("total")).append("\n");
                        }
                    }
                }

                out.setText(sb.toString().trim());
                out.setVisibility(View.VISIBLE);
            });
        }).start();
    }

    private JSONObject call(String method, String path, String body) throws Exception {
        String token = getSharedPreferences("CyberGuardSession", MODE_PRIVATE)
                .getString("token", "");

        HttpURLConnection c = (HttpURLConnection) new URL(ApiConfig.BASE_URL + path)
                .openConnection();
        try {
            c.setRequestMethod(method);
            c.setRequestProperty("Authorization", "Bearer " + token);
            c.setRequestProperty("Accept", "application/json");
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);

            if (body != null) {
                c.setRequestProperty("Content-Type", "application/json");
                c.setDoOutput(true);
                try (OutputStream os = c.getOutputStream()) {
                    os.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = c.getResponseCode();
            InputStream is = (code >= 200 && code < 300)
                    ? c.getInputStream() : c.getErrorStream();

            StringBuilder sb = new StringBuilder();
            if (is != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(is));
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
            }

            JSONObject o = new JSONObject(sb.length() == 0 ? "{}" : sb.toString());
            o.put("_code", code);
            return o;
        } finally {
            c.disconnect();
        }
    }
}
