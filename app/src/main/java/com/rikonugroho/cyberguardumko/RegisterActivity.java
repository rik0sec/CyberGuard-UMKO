package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;

import org.json.JSONObject;

public class RegisterActivity extends CgActivity {

    // Tambahkan program studi kampus lain di sini.
    private static final String[] PRODI = {
            "Sistem Teknologi Informasi",
            "Informatika Medis",
            "Pendidikan Bahasa dan Sastra Indonesia",
            "Pendidikan Bahasa Inggris",
            "Pendidikan Matematika",
            "Pendidikan Guru Sekolah Dasar (PGSD)",
            "Pendidikan Jasmani",
            "Hukum",
            "Ilmu Komunikasi",
            "Agribisnis",
            "Agroteknologi",
            "Nutrisi dan Teknologi Pakan Ternak"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(false, null);
        buildForm();
    }

    private void buildForm() {
        content.addView(backLink("Kembali ke login", this::finish));

        LinearLayout brandRow = row();
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.addView(brandMark(20));
        TextView brandLabel = section("CyberGuard UMKO");
        brandLabel.setPadding(dp(8), 0, 0, 0);
        brandRow.addView(brandLabel);
        content.addView(brandRow, lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        content.addView(section("Registrasi"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        content.addView(title("Buat akun mahasiswa", 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(body("Daftar dengan data mahasiswa UMKO. Kode verifikasi akan dikirim ke email Anda.",
                13, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        content.addView(section("Data diri"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

        content.addView(label("Nama lengkap"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        final EditText etName = input("Nama sesuai KTM",
                InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        content.addView(etName, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Email"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etEmail = input("nama@email.com", 0);
        etEmail.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        content.addView(etEmail, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("NIM"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etNim = input("Nomor Induk Mahasiswa", 0);
        etNim.setInputType(InputType.TYPE_CLASS_NUMBER);
        content.addView(etNim, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Program studi"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final Spinner spProdi = spinner(PRODI);
        content.addView(spProdi, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Semester"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        String[] semesters = new String[14];
        for (int i = 0; i < 14; i++) semesters[i] = String.valueOf(i + 1);
        final Spinner spSem = spinner(semesters);
        content.addView(spSem, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(section("Keamanan akun"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 28, 0));

        content.addView(label("Kata sandi (minimal 8 karakter)"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        final EditText etPass = input("Kata sandi", 0);
        etPass.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        content.addView(etPass, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Ulangi kata sandi"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etPass2 = input("Ulangi kata sandi", 0);
        etPass2.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        content.addView(etPass2, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        final boolean[] shown = {false};
        final TextView toggle = text("Tampilkan kata sandi", 12f,
                col(R.color.brand_cyan), true);
        toggle.setPadding(0, dp(10), 0, dp(4));
        toggle.setOnClickListener(v -> {
            shown[0] = !shown[0];
            int type = InputType.TYPE_CLASS_TEXT | (shown[0]
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPass.setInputType(type);
            etPass2.setInputType(type);
            etPass.setSelection(etPass.getText().length());
            etPass2.setSelection(etPass2.getText().length());
            toggle.setText(shown[0]
                    ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
        });
        content.addView(toggle);

        final MaterialButton submit = primary("Daftar");
        content.addView(submit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

        content.addView(body("Dengan mendaftar, kamu menyetujui penggunaan data untuk keperluan akademik CyberGuard UMKO.",
                        11, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        submit.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim().toLowerCase();
            String nim = etNim.getText().toString().trim();
            String pass = etPass.getText().toString();
            String pass2 = etPass2.getText().toString();

            String problem = null;
            if (name.isEmpty() || name.length() > 100) {
                problem = "Nama wajib diisi, maksimal 100 karakter.";
            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                problem = "Format email tidak valid.";
            } else if (email.length() > 100) {
                problem = "Email maksimal 100 karakter.";
            } else if (nim.isEmpty() || nim.length() > 20) {
                problem = "NIM wajib diisi, maksimal 20 karakter.";
            } else if (pass.length() < 8) {
                problem = "Kata sandi minimal 8 karakter.";
            } else if (!pass.equals(pass2)) {
                problem = "Konfirmasi kata sandi tidak sama.";
            }

            if (problem != null) {
                Toast.makeText(this, problem, Toast.LENGTH_LONG).show();
                return;
            }

            JSONObject body = new JSONObject();
            try {
                body.put("nim", nim);
                body.put("nama_lengkap", name);
                body.put("email", email);
                body.put("password", pass);
                body.put("program_studi", PRODI[spProdi.getSelectedItemPosition()]);
                body.put("semester", spSem.getSelectedItemPosition() + 1);
            } catch (Exception ex) {
                return;
            }

            submit.setEnabled(false);
            submit.setText("Mendaftar...");
            final String emailFinal = email;

            ApiClient.post(ApiConfig.BASE_URL + "auth/register", null, body,
                    new ApiClient.Callback() {
                        @Override
                        public void onSuccess(JSONObject res) {
                            submit.setEnabled(true);
                            submit.setText("Daftar");
                            openOtp(emailFinal);
                        }

                        @Override
                        public void onError(int code, String message) {
                            submit.setEnabled(true);
                            submit.setText("Daftar");
                            // Akun sudah tersimpan tetapi email gagal terkirim: lanjut ke layar OTP.
                            if (message != null && message.contains("Akun tersimpan")) {
                                Toast.makeText(RegisterActivity.this, message,
                                        Toast.LENGTH_LONG).show();
                                openOtp(emailFinal);
                                return;
                            }
                            Toast.makeText(RegisterActivity.this,
                                    message == null
                                            ? "Tidak dapat terhubung ke server." : message,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, values) {
            @Override
            public android.view.View getView(int position,
                                             android.view.View convertView,
                                             ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(col(R.color.text_primary));
                view.setTextSize(14f);
                view.setTypeface(Ui.body(this.getContext()));
                return view;
            }

            @Override
            public android.view.View getDropDownView(int position,
                                                     android.view.View convertView,
                                                     ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(
                        position, convertView, parent);
                view.setTextColor(col(R.color.text_primary));
                view.setTextSize(14f);
                view.setBackgroundColor(col(R.color.surface_elevated));
                view.setPadding(dp(16), dp(14), dp(16), dp(14));
                return view;
            }
        };
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setBackground(ripple(col(R.color.surface_elevated), 12,
                col(R.color.border_input)));
        spinner.setPadding(dp(10), 0, dp(10), 0);
        spinner.setPopupBackgroundDrawable(bg(col(R.color.surface_elevated), 12,
                col(R.color.divider), 1));
        return spinner;
    }

    private EditText input(String hint, int flags) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setHintTextColor(col(R.color.text_hint));
        input.setTextColor(col(R.color.text_primary));
        input.setTextSize(14f);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | flags);
        input.setBackgroundResource(R.drawable.bg_field_input);
        input.setPadding(dp(14), 0, dp(14), 0);
        return input;
    }

    private void openOtp(String email) {
        Intent intent = new Intent(this, VerifyOtpActivity.class);
        intent.putExtra("email", email);
        startActivity(intent);
        finish();
    }
}
