package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;

import org.json.JSONObject;

public class VerifyOtpActivity extends CgActivity {

    private static final int RESEND_SECONDS = 60;

    private String email = "";
    private MaterialButton resend;
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(false, null);

        email = getIntent().getStringExtra("email");
        if (email == null) email = "";

        buildScreen();
    }

    private void buildScreen() {
        content.addView(backLink("Kembali ke login", this::goLogin));

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(0, dp(22), 0, 0);
        hero.addView(iconTile(R.drawable.ic_mail, col(R.color.brand_cyan), 64));
        hero.addView(title("Verifikasi email", 24), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        TextView subtitle = body("Masukkan kode OTP yang dikirim ke", 13,
                col(R.color.text_muted));
        subtitle.setGravity(Gravity.CENTER);
        hero.addView(subtitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        TextView emailView = text(email, 14f, col(R.color.brand_cyan), true);
        emailView.setGravity(Gravity.CENTER);
        hero.addView(emailView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));

        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));

        LinearLayout card = card();
        card.setPadding(dp(18), dp(20), dp(18), dp(20));

        card.addView(label("Kode OTP"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));

        final EditText etOtp = new EditText(this);
        etOtp.setHint("••••••");
        etOtp.setHintTextColor(col(R.color.text_hint));
        etOtp.setTextColor(col(R.color.text_primary));
        etOtp.setTextSize(26f);
        etOtp.setTypeface(Ui.mono(this));
        etOtp.setGravity(Gravity.CENTER);
        etOtp.setSingleLine(true);
        etOtp.setInputType(InputType.TYPE_CLASS_NUMBER);
        etOtp.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        etOtp.setLetterSpacing(0.3f);
        etOtp.setBackgroundResource(R.drawable.bg_field_input);
        etOtp.setPadding(dp(16), 0, dp(16), 0);
        card.addView(etOtp, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(64), 10, 0));

        final MaterialButton submit = primary("Verifikasi");
        card.addView(submit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        resend = ghost("Kirim ulang kode");
        card.addView(resend, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        content.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        LinearLayout note = row();
        note.setPadding(dp(14), dp(14), dp(14), dp(14));
        note.setBackground(bg(col(R.color.tint_cyan), 14,
                col(R.color.border_cyan), 1));
        note.setGravity(Gravity.TOP);
        note.addView(Ui.icon(this, R.drawable.ic_shield_check,
                col(R.color.brand_cyan), 20));
        note.addView(body("Kode OTP bersifat rahasia. Jangan bagikan kode ini kepada siapa pun, termasuk yang mengaku dari CyberGuard UMKO.",
                        12, col(R.color.text_secondary)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        content.addView(note, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        startCountdown();

        submit.setOnClickListener(v -> {
            String otp = etOtp.getText().toString().trim();
            if (otp.length() < 4) {
                Toast.makeText(this, "Masukkan kode OTP.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            JSONObject body = new JSONObject();
            try {
                body.put("email", email);
                body.put("otp", otp);
            } catch (Exception ex) {
                return;
            }
            submit.setEnabled(false);
            submit.setText("Memverifikasi...");

            ApiClient.post(ApiConfig.BASE_URL + "auth/verify-otp", null, body,
                    new ApiClient.Callback() {
                        @Override
                        public void onSuccess(JSONObject res) {
                            Toast.makeText(VerifyOtpActivity.this,
                                    "Email terverifikasi. Silakan masuk.",
                                    Toast.LENGTH_LONG).show();
                            goLogin();
                        }

                        @Override
                        public void onError(int code, String message) {
                            submit.setEnabled(true);
                            submit.setText("Verifikasi");
                            Toast.makeText(VerifyOtpActivity.this,
                                    message == null
                                            ? "Tidak dapat terhubung ke server." : message,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });

        resend.setOnClickListener(v -> {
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
                            Toast.makeText(VerifyOtpActivity.this,
                                    "Kode baru telah dikirim.",
                                    Toast.LENGTH_SHORT).show();
                            startCountdown();
                        }

                        @Override
                        public void onError(int code, String message) {
                            Toast.makeText(VerifyOtpActivity.this,
                                    message == null
                                            ? "Tidak dapat terhubung ke server." : message,
                                    Toast.LENGTH_LONG).show();
                            startCountdown();
                        }
                    });
        });
    }

    private void startCountdown() {
        if (timer != null) timer.cancel();
        if (resend == null) return;
        resend.setEnabled(false);
        timer = new CountDownTimer(RESEND_SECONDS * 1000L, 1000) {
            @Override
            public void onTick(long ms) {
                resend.setText("Kirim ulang kode (" + (ms / 1000) + "d)");
            }

            @Override
            public void onFinish() {
                resend.setEnabled(true);
                resend.setText("Kirim ulang kode");
            }
        }.start();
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
        if (timer != null) timer.cancel();
    }
}
