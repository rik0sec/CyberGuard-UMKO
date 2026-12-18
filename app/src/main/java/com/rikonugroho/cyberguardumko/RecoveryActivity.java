package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;

import org.json.JSONObject;

/** Alur pemulihan kata sandi: email -> kode OTP + kata sandi baru -> berhasil. */
public class RecoveryActivity extends CgActivity {

    private static final int RESEND_SECONDS = 60;

    private String email = "";
    private TextView errorView;
    private MaterialButton resend;
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(false, null);

        String extra = getIntent().getStringExtra("email");
        email = extra != null ? extra : "";
        renderEmailStage();
    }

    // =========================
    // TAHAP 1 — EMAIL
    // =========================

    private void renderEmailStage() {
        clearContent();
        cancelTimer();
        content.addView(backLink("Kembali ke login", this::goLogin));
        addErrorView();

        LinearLayout hero = hero(R.drawable.ic_mail, "Lupa kata sandi?",
                "Masukkan email kampus yang terdaftar. Kode verifikasi akan dikirim ke email tersebut.");
        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));

        LinearLayout card = card();
        card.setPadding(dp(18), dp(20), dp(18), dp(20));
        card.addView(label("Email kampus"), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));

        final EditText etEmail = input("nama@email.com", 0, email);
        etEmail.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(etEmail, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 10, 0));

        final MaterialButton submit = primary("Kirim kode verifikasi");
        card.addView(submit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        content.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        submit.setOnClickListener(v -> {
            hideError();
            String value = etEmail.getText().toString().trim().toLowerCase();
            if (!Patterns.EMAIL_ADDRESS.matcher(value).matches()) {
                showError("Masukkan email kampus yang valid.");
                return;
            }

            JSONObject body = new JSONObject();
            try {
                body.put("email", value);
            } catch (Exception ex) {
                return;
            }

            setBusy(submit, "Mengirim kode...", false);
            ApiClient.post(ApiConfig.BASE_URL + "auth/forgot-password", null, body,
                    new ApiClient.Callback() {
                        @Override
                        public void onSuccess(JSONObject res) {
                            if (isFinishing() || isDestroyed()) return;
                            email = value;
                            renderResetStage();
                        }

                        @Override
                        public void onError(int code, String message) {
                            if (isFinishing() || isDestroyed()) return;
                            setBusy(submit, "Kirim kode verifikasi", true);
                            showError(message != null ? message
                                    : "Kode tidak dapat dikirim. Coba lagi beberapa saat.");
                        }
                    });
        });
    }

    // =========================
    // TAHAP 2 — OTP + PASSWORD
    // =========================

    private void renderResetStage() {
        clearContent();
        content.addView(backLink("Ubah email", this::renderEmailStage));
        addErrorView();

        LinearLayout hero = hero(R.drawable.ic_shield_check, "Verifikasi kode",
                "Kode verifikasi dikirim ke " + email);
        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));

        LinearLayout card = card();
        card.setPadding(dp(18), dp(20), dp(18), dp(20));
        card.addView(label("Kode verifikasi"), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));

        final EditText etOtp = new EditText(this);
        etOtp.setHint("••••••");
        etOtp.setHintTextColor(col(R.color.text_hint));
        etOtp.setTextColor(col(R.color.text_primary));
        etOtp.setTextSize(24f);
        etOtp.setTypeface(Ui.mono(this));
        etOtp.setGravity(Gravity.CENTER);
        etOtp.setSingleLine(true);
        etOtp.setInputType(InputType.TYPE_CLASS_NUMBER);
        etOtp.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        etOtp.setLetterSpacing(0.3f);
        etOtp.setBackgroundResource(R.drawable.bg_field_input);
        etOtp.setPadding(dp(16), 0, dp(16), 0);
        card.addView(etOtp, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(60), 10, 0));

        resend = ghost("Kirim ulang kode");
        card.addView(resend, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        startCountdown();

        card.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                1, 20, 18));

        card.addView(label("Kata sandi baru (minimal 8 karakter)"),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));
        final EditText etPass = input("Kata sandi baru", 0, "");
        etPass.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(etPass, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 10, 0));

        card.addView(label("Ulangi kata sandi baru"),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        final EditText etPass2 = input("Ulangi kata sandi baru", 0, "");
        etPass2.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(etPass2, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 10, 0));

        final boolean[] shown = {false};
        final TextView toggle = text("Tampilkan kata sandi", 12f,
                col(R.color.brand_cyan), true);
        toggle.setPadding(0, dp(10), 0, dp(2));
        toggle.setOnClickListener(v -> {
            shown[0] = !shown[0];
            int type = InputType.TYPE_CLASS_TEXT | (shown[0]
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPass.setInputType(type);
            etPass2.setInputType(type);
            etPass.setSelection(etPass.getText().length());
            etPass2.setSelection(etPass2.getText().length());
            toggle.setText(shown[0] ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
        });
        card.addView(toggle);

        final MaterialButton submit = primary("Simpan kata sandi");
        card.addView(submit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
        content.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        resend.setOnClickListener(v -> resendCode());

        submit.setOnClickListener(v -> {
            hideError();
            final String otp = etOtp.getText().toString().trim();
            final String pass = etPass.getText().toString();
            String pass2 = etPass2.getText().toString();

            if (otp.length() < 4) {
                showError("Masukkan kode verifikasi yang dikirim ke email kamu.");
                return;
            }
            if (pass.length() < 8) {
                showError("Kata sandi baru minimal 8 karakter.");
                return;
            }
            if (!pass.equals(pass2)) {
                showError("Konfirmasi kata sandi tidak sama.");
                return;
            }

            setBusy(submit, "Memverifikasi...", false);
            verifyThenReset(submit, otp, pass);
        });
    }

    private void verifyThenReset(MaterialButton submit, String otp, String password) {
        JSONObject verify = new JSONObject();
        try {
            verify.put("email", email);
            verify.put("otp", otp);
        } catch (Exception ex) {
            setBusy(submit, "Simpan kata sandi", true);
            return;
        }

        ApiClient.post(ApiConfig.BASE_URL + "auth/verify-reset-otp", null, verify,
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject res) {
                        if (isFinishing() || isDestroyed()) return;
                        String token = res.optString("reset_token", "");
                        if (token.isEmpty()) {
                            setBusy(submit, "Simpan kata sandi", true);
                            showError("Token verifikasi tidak diterima. Minta kode baru.");
                            return;
                        }
                        setBusy(submit, "Menyimpan...", false);
                        sendReset(submit, token, password);
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(submit, "Simpan kata sandi", true);
                        showError(message != null ? message : "Kode tidak valid atau sudah kedaluwarsa.");
                    }
                });
    }

    private void sendReset(MaterialButton submit, String token, String password) {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("reset_token", token);
            body.put("password", password);
            body.put("password_confirmation", password);
        } catch (Exception ex) {
            setBusy(submit, "Simpan kata sandi", true);
            return;
        }

        ApiClient.post(ApiConfig.BASE_URL + "auth/reset-password", null, body,
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject res) {
                        if (isFinishing() || isDestroyed()) return;
                        renderSuccess();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(submit, "Simpan kata sandi", true);
                        showError(message != null ? message
                                : "Kata sandi gagal disimpan. Coba lagi.");
                    }
                });
    }

    private void resendCode() {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
        } catch (Exception ex) {
            return;
        }
        resend.setEnabled(false);
        resend.setText("Mengirim...");
        ApiClient.post(ApiConfig.BASE_URL + "auth/resend-otp", null, body,
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject res) {
                        if (isFinishing() || isDestroyed()) return;
                        startCountdown();
                    }

                    @Override
                    public void onError(int code, String message) {
                        if (isFinishing() || isDestroyed()) return;
                        if (resend != null) startCountdown();
                        showError(message != null ? message
                                : "Kode baru belum bisa dikirim. Coba lagi.");
                    }
                });
    }

    // =========================
    // BERHASIL
    // =========================

    private void renderSuccess() {
        clearContent();
        cancelTimer();

        LinearLayout hero = hero(R.drawable.ic_check_circle, "Kata sandi diperbarui",
                "Kata sandi akun kamu sudah berubah. Semua sesi login sebelumnya telah dicabut.");
        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        LinearLayout note = row();
        note.setPadding(dp(14), dp(14), dp(14), dp(14));
        note.setBackground(bg(col(R.color.tint_cyan), 14,
                col(R.color.border_cyan), 1));
        note.addView(Ui.icon(this, R.drawable.ic_info,
                col(R.color.brand_cyan), 20));
        note.addView(body("Gunakan kata sandi baru saat masuk ke aplikasi.", 12,
                        col(R.color.text_secondary)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        content.addView(note, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));

        MaterialButton login = primary("Kembali ke login");
        content.addView(login, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
        login.setOnClickListener(v -> goLogin());
    }

    // =========================
    // UI HELPERS
    // =========================

    private LinearLayout hero(int icon, String heading, String description) {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(0, dp(20), 0, 0);
        hero.addView(iconTile(icon, col(R.color.brand_cyan), 64));
        hero.addView(title(heading, 23), lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        TextView desc = body(description, 13, col(R.color.text_muted));
        desc.setGravity(Gravity.CENTER);
        hero.addView(desc, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        return hero;
    }

    private void addErrorView() {
        errorView = new TextView(this);
        errorView.setVisibility(View.GONE);
        errorView.setTextSize(12f);
        errorView.setTextColor(col(R.color.status_error_text));
        errorView.setTypeface(Ui.body(this));
        errorView.setBackground(bg(col(R.color.tint_error), 10,
                col(R.color.border_error), 1));
        errorView.setPadding(dp(12), dp(10), dp(12), dp(10));
        content.addView(errorView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
    }

    private void showError(String message) {
        if (errorView == null) return;
        errorView.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        if (errorView != null) errorView.setVisibility(View.GONE);
    }

    private EditText input(String hint, int flags, String value) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setHintTextColor(col(R.color.text_hint));
        field.setTextColor(col(R.color.text_primary));
        field.setTextSize(14f);
        field.setTypeface(Ui.body(this));
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | flags);
        field.setText(value);
        field.setBackgroundResource(R.drawable.bg_field_input);
        field.setPadding(dp(14), 0, dp(14), 0);
        return field;
    }

    private void setBusy(MaterialButton button, String label, boolean enabled) {
        button.setText(label);
        button.setEnabled(enabled);
    }

    private void startCountdown() {
        if (timer != null) timer.cancel();
        if (resend == null) return;
        resend.setEnabled(false);
        timer = new CountDownTimer(RESEND_SECONDS * 1000L, 1000) {
            @Override
            public void onTick(long ms) {
                if (resend != null) {
                    resend.setText("Kirim ulang kode (" + (ms / 1000) + "d)");
                }
            }

            @Override
            public void onFinish() {
                if (resend != null) {
                    resend.setEnabled(true);
                    resend.setText("Kirim ulang kode");
                }
            }
        }.start();
    }

    private void cancelTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    private void clearContent() {
        hideError();
        content.removeAllViews();
    }

    private void goLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelTimer();
    }
}
