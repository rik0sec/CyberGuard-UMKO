package com.rikonugroho.cyberguardumko;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.AvatarLoader;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.util.BottomNavHelper;
import com.rikonugroho.cyberguardumko.util.PhotoUtils;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

public class ProfileActivity extends CgActivity {

    private JSONObject user = new JSONObject();
    private JSONObject summary = null;

    private final ActivityResultLauncher<String> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPhotoPicked);
    private boolean uploadingPhoto = false;
    private ShapeableImageView avatarView;
    private TextView photoHintView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(true, null);
        BottomNavHelper.setup(this, R.id.nav_profile);

        // Tampilkan data sesi dulu, lalu segarkan dari server.
        user = new SessionManager(this).getUser();
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, R.id.nav_profile);
        if (shouldReloadOnResume()) load();
    }

    // =========================
    // DATA
    // =========================

    private void load() {
        new Thread(() -> {
            JSONObject p = null;
            JSONObject d = null;
            try {
                p = call("GET", "profile", null);
                d = call("GET", "dashboard", null);
            } catch (Exception ignored) {
            }
            final JSONObject rp = p;
            final JSONObject rd = d;

            runOnUiThread(() -> {
                if (rp != null && rp.optInt("_code") == 401) {
                    new SessionManager(this).expire(this);
                    return;
                }
                if (rp != null && rp.optInt("_code") == 200
                        && rp.optJSONObject("user") != null) {
                    user = rp.optJSONObject("user");
                }
                if (rd != null && rd.optInt("_code") == 200
                        && rd.optBoolean("success")) {
                    summary = rd;
                }
                render();
            });
        }).start();
    }

    private String str(JSONObject o, String key) {
        if (o == null || o.isNull(key)) return "";
        return o.optString(key, "").trim();
    }

    // =========================
    // TAMPILAN PROFIL
    // =========================

    private void render() {
        content.removeAllViews();

        LinearLayout brandRow = row();
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.addView(brandMark(20));
        TextView brandLabel = section("CyberGuard UMKO");
        brandLabel.setPadding(dp(8), 0, 0, 0);
        brandRow.addView(brandLabel);
        content.addView(brandRow);

        content.addView(title("Profil", 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(body("Kelola identitas dan pantau progres belajarmu.",
                13, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        content.addView(identityCard(), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));

        if (summary != null) {
            content.addView(section("Ringkasan belajar"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

            JSONObject pb = summary.optJSONObject("pembelajaran");
            JSONObject kz = summary.optJSONObject("kuis");

            LinearLayout stats = row();
            stats.addView(statCard(R.drawable.ic_book, "Modul selesai",
                            pb == null ? "-" : String.valueOf(pb.optInt("modul_selesai")),
                            col(R.color.brand_cyan)),
                    weight(0));
            stats.addView(statCard(R.drawable.ic_trophy, "Rata-rata kuis",
                            kz == null ? "-" : String.valueOf(
                                    Math.round(kz.optDouble("rata_rata_skor", 0))),
                            col(R.color.status_warning_text)),
                    weight(8));
            content.addView(stats, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        content.addView(section("Akun"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
        content.addView(accountCard(), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        MaterialButton edit = secondary("Edit profil");
        edit.setIconResource(R.drawable.ic_edit);
        edit.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        edit.setIconTint(ColorStateList.valueOf(col(R.color.brand_cyan)));
        edit.setOnClickListener(v -> renderEdit());
        content.addView(edit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        MaterialButton logout = danger("Keluar dari akun");
        logout.setIconResource(R.drawable.ic_logout);
        logout.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        logout.setIconTint(ColorStateList.valueOf(col(R.color.status_error_text)));
        logout.setOnClickListener(v -> confirmLogout());
        content.addView(logout, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
    }

    private LinearLayout identityCard() {
        String name = str(user, "nama_lengkap");

        LinearLayout card = softCard();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(20), dp(24), dp(20), dp(22));

        ShapeableImageView avatar = new ShapeableImageView(this);
        avatarView = avatar;
        avatar.setContentDescription(getString(R.string.cd_profile_photo));
        AvatarLoader.load(this, avatar, str(user, "foto_profil"), name, 86);
        avatar.setOnClickListener(v -> {
            if (!uploadingPhoto) pickPhoto.launch("image/*");
        });
        card.addView(avatar, new LinearLayout.LayoutParams(dp(86), dp(86)));

        photoHintView = body(uploadingPhoto
                ? getString(R.string.profile_photo_uploading)
                : getString(R.string.profile_photo_hint), 11, col(R.color.text_muted));
        photoHintView.setGravity(Gravity.CENTER);
        card.addView(photoHintView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        TextView nameView = title(name.isEmpty() ? "Pengguna" : name, 20);
        nameView.setGravity(Gravity.CENTER);
        card.addView(nameView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        String nim = str(user, "nim");
        if (!nim.isEmpty()) {
            TextView nimView = text("NIM " + nim, 12f,
                    col(R.color.text_muted), false);
            nimView.setGravity(Gravity.CENTER);
            card.addView(nimView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        }

        String prodi = str(user, "program_studi");
        String semester = str(user, "semester");
        String line = prodi;
        if (!semester.isEmpty()) {
            line += (line.isEmpty() ? "" : "  •  ") + "Semester " + semester;
        }
        if (!line.isEmpty()) {
            TextView detail = text(line, 12f, col(R.color.text_muted), false);
            detail.setGravity(Gravity.CENTER);
            card.addView(detail, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        }

        boolean verified = !str(user, "email_verified_at").isEmpty();
        TextView verifiedPill = pill(verified ? "Email terverifikasi"
                        : "Email belum terverifikasi",
                verified ? col(R.color.status_success_text)
                        : col(R.color.status_warning_text));
        card.addView(verifiedPill, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        return card;
    }

    private LinearLayout statCard(int icon, String label, String value, int accent) {
        LinearLayout card = card();
        card.setPadding(dp(12), dp(14), dp(12), dp(14));
        card.addView(iconTile(icon, accent, 32));
        card.addView(title(value, 22), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        card.addView(text(label, 9f, col(R.color.text_muted), true), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
        return card;
    }

    private LinearLayout accountCard() {
        LinearLayout card = card();

        addAccountRow(card, R.drawable.ic_mail, "Email", str(user, "email"),
                col(R.color.text_primary));

        boolean verified = !str(user, "email_verified_at").isEmpty();
        addAccountRow(card, verified ? R.drawable.ic_shield_check : R.drawable.ic_warning,
                "Status email",
                verified ? "Terverifikasi" : "Belum terverifikasi",
                verified ? col(R.color.status_success_text)
                        : col(R.color.status_warning_text));

        String status = str(user, "status");
        addAccountRow(card, R.drawable.ic_person, "Status akun",
                status.isEmpty() ? "-" : status.substring(0, 1).toUpperCase()
                        + status.substring(1),
                col(R.color.text_primary));

        String joined = str(user, "created_at");
        if (joined.length() >= 10) {
            addAccountRow(card, R.drawable.ic_calendar, "Bergabung sejak",
                    joined.substring(0, 10), col(R.color.text_primary));
        }

        return card;
    }

    private void addAccountRow(LinearLayout host, int icon, String label,
                               String value, int valueColor) {
        LinearLayout item = row();
        item.addView(iconTile(icon, col(R.color.brand_cyan), 36));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.addView(text(label, 11f, col(R.color.text_muted), false));
        column.addView(text(value, 13f, valueColor, true), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));

        item.addView(column, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

        host.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                host.getChildCount() == 0 ? 0 : 14, 0));
    }

    // =========================
    // EDIT PROFIL
    // =========================

    private void renderEdit() {
        content.removeAllViews();

        content.addView(backLink("Batal", this::render));

        content.addView(section("Edit Profil"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        content.addView(title("Perbarui data diri", 24), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(body("NIM dan email tidak dapat diubah.", 13,
                col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        content.addView(label("Nama lengkap"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
        final EditText etName = input(str(user, "nama_lengkap"),
                InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        content.addView(etName, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Program studi"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etProdi = input(str(user, "program_studi"),
                InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        content.addView(etProdi, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Semester (1–14)"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etSem = input(str(user, "semester"), 0);
        etSem.setInputType(InputType.TYPE_CLASS_NUMBER);
        content.addView(etSem, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        final MaterialButton save = primary("Simpan perubahan");
        content.addView(save, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

        MaterialButton cancel = ghost("Batal");
        cancel.setOnClickListener(v -> render());
        content.addView(cancel, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        // ---------- Ganti password ----------
        content.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                1, 26, 0));
        content.addView(section("Ganti password"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        content.addView(body("Kata sandi baru minimal 8 karakter. Verifikasi dengan kata sandi saat ini.",
                13, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        content.addView(label("Password lama"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etOldPass = passwordInput("Masukkan password lama");
        etOldPass.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        content.addView(etOldPass, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Password baru"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        final EditText etNewPass = passwordInput("Minimal 8 karakter");
        etNewPass.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        content.addView(etNewPass, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        content.addView(label("Konfirmasi password baru"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        final EditText etConfirmPass = passwordInput("Ulangi password baru");
        etConfirmPass.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        content.addView(etConfirmPass, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        final boolean[] passwordShown = {false};
        final TextView togglePass = text(getString(R.string.login_show_password),
                12f, col(R.color.brand_cyan), true);
        togglePass.setPadding(0, dp(10), 0, dp(2));
        togglePass.setOnClickListener(v -> {
            passwordShown[0] = !passwordShown[0];
            int type = InputType.TYPE_CLASS_TEXT | (passwordShown[0]
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD);
            EditText[] fields = {etOldPass, etNewPass, etConfirmPass};
            for (EditText field : fields) {
                field.setInputType(type);
                field.setSelection(field.getText().length());
            }
            togglePass.setText(passwordShown[0]
                    ? R.string.login_hide_password : R.string.login_show_password);
        });
        content.addView(togglePass, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        final MaterialButton changePass = primary("Ganti password");
        content.addView(changePass, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        changePass.setOnClickListener(v -> changePassword(
                etOldPass, etNewPass, etConfirmPass, changePass));

        save.setOnClickListener(v -> {
            String nama = etName.getText().toString().trim();
            String prodi = etProdi.getText().toString().trim();
            String semTxt = etSem.getText().toString().trim();

            if (nama.isEmpty() || nama.length() > 100) {
                Toast.makeText(this,
                        "Nama wajib diisi, maksimal 100 karakter.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (prodi.length() > 100) {
                Toast.makeText(this,
                        "Program studi maksimal 100 karakter.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            final JSONObject body = new JSONObject();
            try {
                body.put("nama_lengkap", nama);
                body.put("program_studi", prodi.isEmpty() ? JSONObject.NULL : prodi);
                if (semTxt.isEmpty()) {
                    body.put("semester", JSONObject.NULL);
                } else {
                    int sem = Integer.parseInt(semTxt);
                    if (sem < 1 || sem > 14) {
                        Toast.makeText(this, "Semester harus 1 sampai 14.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    body.put("semester", sem);
                }
            } catch (Exception ex) {
                Toast.makeText(this, "Input tidak valid.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            save.setEnabled(false);
            save.setText("Menyimpan...");

            new Thread(() -> {
                JSONObject res = null;
                String err = null;
                try {
                    res = call("PUT", "profile", body.toString());
                } catch (Exception ex) {
                    err = "Koneksi gagal: " + ex.getMessage();
                }
                final JSONObject r = res;
                final String e = err;

                runOnUiThread(() -> {
                    save.setEnabled(true);
                    save.setText("Simpan perubahan");

                    if (e != null) {
                        Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (r.optInt("_code") == 200 && r.optJSONObject("user") != null) {
                        user = r.optJSONObject("user");
                        // simpan ulang sesi dengan data terbaru, token tetap
                        getSharedPreferences("CyberGuardSession", MODE_PRIVATE).edit()
                                .putString("user", user.toString()).apply();
                        Toast.makeText(this, "Profil berhasil diperbarui.",
                                Toast.LENGTH_SHORT).show();
                        render();
                    } else {
                        String msg = r.optString("message", "");
                        JSONObject errs = r.optJSONObject("messages");
                        if (errs != null && errs.keys().hasNext()) {
                            msg = errs.optString(errs.keys().next(), msg);
                        }
                        Toast.makeText(this, msg.isEmpty()
                                        ? "Gagal menyimpan profil." : msg,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }).start();
        });
    }

    // =========================
    // GANTI PASSWORD
    // =========================

    private void changePassword(EditText oldField, EditText newField,
                                EditText confirmField, MaterialButton button) {
        if (!button.isEnabled()) return;

        String oldPass = oldField.getText().toString();
        String newPass = newField.getText().toString();
        String confirm = confirmField.getText().toString();

        if (oldPass.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "Semua field password wajib diisi.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (newPass.length() < 8) {
            Toast.makeText(this, "Password baru minimal 8 karakter.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (newPass.length() > 255) {
            Toast.makeText(this, "Password baru maksimal 255 karakter.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!newPass.equals(confirm)) {
            Toast.makeText(this, "Konfirmasi password baru tidak cocok.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (newPass.equals(oldPass)) {
            Toast.makeText(this, "Password baru tidak boleh sama dengan password lama.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("password_lama", oldPass);
            body.put("password_baru", newPass);
            body.put("password_baru_confirmation", confirm);
        } catch (Exception ex) {
            Toast.makeText(this, "Input tidak valid.", Toast.LENGTH_LONG).show();
            return;
        }

        button.setEnabled(false);
        button.setText("Mengganti...");

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("POST", "profile/change-password", body.toString());
            } catch (Exception ex) {
                err = "Koneksi gagal: " + ex.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                button.setEnabled(true);
                button.setText("Ganti password");

                if (e != null) {
                    Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                    return;
                }
                if (r != null && r.optInt("_code") == 200 && r.optBoolean("success")) {
                    oldField.setText("");
                    newField.setText("");
                    confirmField.setText("");
                    Toast.makeText(this,
                            r.optString("message", "Password berhasil diperbarui."),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(this, apiMessage(r, "Gagal mengganti password."),
                        Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private String apiMessage(JSONObject response, String fallback) {
        if (response == null) return fallback;

        String message = response.optString("message", "");
        if (!message.isEmpty()) return message;

        JSONObject messages = response.optJSONObject("messages");
        if (messages != null) {
            Iterator<String> keys = messages.keys();
            while (keys.hasNext()) {
                String found = firstMessage(messages.opt(keys.next()));
                if (!found.isEmpty()) return found;
            }
        }
        return fallback;
    }

    private String firstMessage(Object value) {
        if (value instanceof String) return ((String) value).trim();
        if (value instanceof JSONArray) {
            JSONArray array = (JSONArray) value;
            for (int i = 0; i < array.length(); i++) {
                String item = array.optString(i, "").trim();
                if (!item.isEmpty()) return item;
            }
        }
        return "";
    }

    // =========================
    // LOGOUT
    // =========================

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Keluar dari akun?")
                .setMessage("Anda perlu masuk lagi untuk memakai aplikasi.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Keluar", (d, w) -> doLogout())
                .show();
    }

    private void doLogout() {
        new Thread(() -> {
            try {
                call("POST", "auth/logout", "{}"); // cabut token di server
            } catch (Exception ignored) {
                // tetap keluar secara lokal walau server tidak terjangkau
            }
            runOnUiThread(() -> {
                SessionManager sm = new SessionManager(this);
                sm.clear();
                sm.redirectToLogin(this);
            });
        }).start();
    }

    // =========================
    // FOTO PROFIL
    // =========================

    private void onPhotoPicked(Uri uri) {
        if (uri == null || uploadingPhoto) return;

        final PhotoUtils.Prepared prepared;
        try {
            prepared = PhotoUtils.prepare(this, uri);
        } catch (Exception e) {
            String message = e.getMessage();
            Toast.makeText(this, message == null || message.isEmpty()
                    ? getString(R.string.profile_photo_error) : message,
                    Toast.LENGTH_LONG).show();
            return;
        }

        uploadingPhoto = true;
        if (avatarView != null) avatarView.setEnabled(false);
        if (photoHintView != null) photoHintView.setText(R.string.profile_photo_uploading);
        AvatarLoader.preview(this, avatarView, prepared.bytes, 86);
        uploadPhoto(prepared);
    }

    private void uploadPhoto(PhotoUtils.Prepared prepared) {
        new Thread(() -> {
            JSONObject result = null;
            try {
                result = uploadPhotoRequest(prepared);
            } catch (Exception ignored) {
            }
            final JSONObject response = result;

            runOnUiThread(() -> {
                uploadingPhoto = false;
                int code = response == null ? 0 : response.optInt("_code", 0);
                JSONObject updated = response == null ? null : response.optJSONObject("user");

                if (code >= 200 && code < 300 && updated != null) {
                    user = updated;
                    getSharedPreferences("CyberGuardSession", MODE_PRIVATE).edit()
                            .putString("user", user.toString()).apply();
                    render();
                    Toast.makeText(this, R.string.profile_photo_success, Toast.LENGTH_SHORT).show();
                    return;
                }

                render();
                Toast.makeText(this, messageOf(response), Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private JSONObject uploadPhotoRequest(PhotoUtils.Prepared prepared) throws Exception {
        String token = getSharedPreferences("CyberGuardSession", MODE_PRIVATE)
                .getString("token", "");
        String boundary = "CG-" + System.currentTimeMillis();

        HttpURLConnection c = (HttpURLConnection) new URL(
                ApiConfig.BASE_URL + "profile/photo").openConnection();
        try {
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setDoOutput(true);
            c.setRequestProperty("Authorization", "Bearer " + token);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

            try (DataOutputStream os = new DataOutputStream(c.getOutputStream())) {
                os.writeBytes("--" + boundary + "\r\n");
                os.writeBytes("Content-Disposition: form-data; name=\"foto_profil\"; filename=\""
                        + prepared.filename + "\"\r\n");
                os.writeBytes("Content-Type: " + prepared.contentType + "\r\n\r\n");
                os.write(prepared.bytes);
                os.writeBytes("\r\n--" + boundary + "--\r\n");
                os.flush();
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

            JSONObject o;
            try {
                o = new JSONObject(sb.length() == 0 ? "{}" : sb.toString());
            } catch (Exception ex) {
                o = new JSONObject();
            }
            o.put("_code", code);
            return o;
        } finally {
            c.disconnect();
        }
    }

    private String messageOf(JSONObject response) {
        if (response == null) return getString(R.string.profile_photo_error);
        String message = response.optString("message", "");
        if (!message.isEmpty()) return message;

        Object messages = response.opt("messages");
        if (messages instanceof JSONObject) {
            Object error = ((JSONObject) messages).opt("error");
            if (error instanceof JSONArray) {
                String first = ((JSONArray) error).optString(0, "");
                if (!first.isEmpty()) return first;
            } else if (error instanceof String && !((String) error).isEmpty()) {
                return (String) error;
            }
        }
        return getString(R.string.profile_photo_error);
    }

    // =========================
    // HTTP
    // =========================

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

            JSONObject o;
            try {
                o = new JSONObject(sb.length() == 0 ? "{}" : sb.toString());
            } catch (Exception ex) {
                o = new JSONObject();
            }
            o.put("_code", code);
            return o;
        } finally {
            c.disconnect();
        }
    }

    // =========================
    // HELPERS
    // =========================

    private EditText input(String value, int flags) {
        EditText input = new EditText(this);
        input.setText(value);
        input.setTextColor(col(R.color.text_primary));
        input.setTextSize(14f);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | flags);
        input.setBackgroundResource(R.drawable.bg_field_input);
        input.setPadding(dp(14), 0, dp(14), 0);
        return input;
    }

    private EditText passwordInput(String hint) {
        EditText field = input("", 0);
        field.setHint(hint);
        field.setHintTextColor(col(R.color.text_hint));
        field.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return field;
    }
}
