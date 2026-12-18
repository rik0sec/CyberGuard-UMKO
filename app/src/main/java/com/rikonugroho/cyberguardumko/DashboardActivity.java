package com.rikonugroho.cyberguardumko;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.imageview.ShapeableImageView;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.AvatarLoader;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.ProgressRingView;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.BottomNavHelper;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends CgActivity {

    private int loadId = 0;
    private int pending = 0;
    private boolean unauthorized = false;

    private JSONObject dash;
    private JSONArray modules, labs, quiz;
    private ValueAnimator skeletonAnimator;

    private static class ActivityItem {
        String date;
        String type;
        String title;
        String subtitle;
        String resultId;
        int color;
        int icon;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(true, null);
        BottomNavHelper.setup(this, R.id.nav_home);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, R.id.nav_home);
        if (shouldReloadOnResume()) load();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSkeleton();
    }

    // =========================
    // DATA
    // =========================

    private void load() {
        final int id = ++loadId;
        pending = 4;
        unauthorized = false;
        dash = null;
        modules = labs = quiz = null;

        showSkeleton();

        fetch("dashboard", id, 0);
        fetch("modules", id, 1);
        fetch("labs", id, 2);
        fetch("quiz/history", id, 3);
    }

    private void fetch(String path, final int id, final int slot) {
        String token = new SessionManager(this).getToken();
        ApiClient.get(ApiConfig.BASE_URL + path, token, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                if (id != loadId) return;
                switch (slot) {
                    case 0:
                        dash = body;
                        break;
                    case 1:
                        modules = body.optJSONArray("data");
                        break;
                    case 2:
                        labs = body.optJSONArray("data");
                        break;
                    case 3:
                        quiz = body.optJSONArray("data");
                        break;
                }
                done();
            }

            @Override
            public void onError(int statusCode, String message) {
                if (id != loadId) return;
                if (statusCode == 401) unauthorized = true;
                done();
            }
        });
    }

    private void done() {
        pending--;
        if (pending > 0) return;

        if (isFinishing() || isDestroyed()) return;

        if (unauthorized) {
            new SessionManager(this).expire(this);
            return;
        }
        if (dash == null && modules == null && labs == null) {
            showError();
            return;
        }
        render();
    }

    private String str(JSONObject object, String key) {
        if (object == null || object.isNull(key)) return "";
        return object.optString(key, "").trim();
    }

    // =========================
    // LOADING & ERROR
    // =========================

    private void showSkeleton() {
        stopSkeleton();
        content.removeAllViews();

        LinearLayout skeleton = new LinearLayout(this);
        skeleton.setOrientation(LinearLayout.VERTICAL);

        skeleton.addView(skeletonBlock(96, 12, 100));
        skeleton.addView(skeletonBlock(190, 26, 10));
        skeleton.addView(skeletonBlock(220, 14, 8));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 140, 24));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 92, 14));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 112, 24));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 112, 12));

        content.addView(skeleton);

        skeletonAnimator = ValueAnimator.ofFloat(0.45f, 0.95f);
        skeletonAnimator.setDuration(850);
        skeletonAnimator.setRepeatCount(ValueAnimator.INFINITE);
        skeletonAnimator.setRepeatMode(ValueAnimator.REVERSE);
        skeletonAnimator.addUpdateListener(animation -> {
            float alpha = (float) animation.getAnimatedValue();
            skeleton.setAlpha(alpha);
        });
        skeletonAnimator.start();
    }

    private View skeletonBlock(int width, int heightDp, int topDp) {
        View block = new View(this);
        block.setBackground(bg(col(R.color.surface_container), 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                width, dp(heightDp));
        params.topMargin = dp(topDp);
        block.setLayoutParams(params);
        return block;
    }

    private void stopSkeleton() {
        if (skeletonAnimator != null) {
            skeletonAnimator.cancel();
            skeletonAnimator = null;
        }
    }

    private void showError() {
        stopSkeleton();
        content.removeAllViews();

        content.addView(section("Beranda"));
        content.addView(title("CyberGuard UMKO", 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        content.addView(Ui.emptyState(this, R.drawable.ic_refresh,
                "Tidak dapat memuat data",
                "Periksa koneksi internet dan pastikan server CyberGuard dapat diakses.",
                "Coba lagi", v -> load()),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
    }

    // =========================
    // RENDER
    // =========================

    private void render() {
        stopSkeleton();
        content.removeAllViews();

        final int cyan = col(R.color.brand_cyan);
        final int text = col(R.color.text_primary);
        final int muted = col(R.color.text_muted);

        JSONObject dashUser = dash == null ? null : dash.optJSONObject("user");
        JSONObject sessionUser = new SessionManager(this).getUser();
        JSONObject user = dashUser != null ? dashUser : sessionUser;

        String fullName = str(user, "nama_lengkap");
        if (fullName.isEmpty()) fullName = str(sessionUser, "nama_lengkap");
        String firstName = fullName.isEmpty() ? "" : fullName.trim().split("\\s+")[0];

        // ---------- Header ----------
        LinearLayout header = row();

        LinearLayout headerText = new LinearLayout(this);
        headerText.setOrientation(LinearLayout.VERTICAL);
        headerText.addView(section("Beranda  ·  " + greeting()));

        TextView hello = title(firstName.isEmpty() ? "Halo!" : "Halo, " + firstName, 26);
        headerText.addView(hello, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        String prodi = str(user, "program_studi");
        String semester = str(user, "semester");
        String meta = prodi;
        if (!semester.isEmpty()) meta += (meta.isEmpty() ? "" : "  •  ") + "Semester " + semester;
        if (!meta.isEmpty()) {
            headerText.addView(body(meta, 12, muted), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 5, 0));
        }
        header.addView(headerText, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ShapeableImageView avatar = new ShapeableImageView(this);
        avatar.setContentDescription(getString(R.string.cd_profile_photo));
        AvatarLoader.load(this, avatar, str(user, "foto_profil"), fullName, 48);
        avatar.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        avatarParams.leftMargin = dp(16);
        header.addView(avatar, avatarParams);

        content.addView(header);

        // ---------- Hitung progres ----------
        int totalModules = 0;
        int doneModules = 0;
        if (modules != null) {
            totalModules = modules.length();
            for (int i = 0; i < totalModules; i++) {
                JSONObject module = modules.optJSONObject(i);
                if (module != null && "selesai".equalsIgnoreCase(str(module, "progres_status"))) {
                    doneModules++;
                }
            }
        } else if (dash != null && dash.optJSONObject("pembelajaran") != null) {
            JSONObject progress = dash.optJSONObject("pembelajaran");
            totalModules = progress.optInt("total_modul_tersedia");
            doneModules = progress.optInt("modul_selesai");
        }

        int totalLabs = labs == null ? 0 : labs.length();
        int doneLabs = 0;
        for (int i = 0; i < totalLabs; i++) {
            JSONObject lab = labs.optJSONObject(i);
            if (lab != null && "selesai".equals(str(lab, "status_pengerjaan"))) doneLabs++;
        }

        JSONObject quizSummary = dash == null ? null : dash.optJSONObject("kuis");
        String quizAverage = (quizSummary == null || quizSummary.optInt("total_dikerjakan") == 0)
                ? "—" : String.valueOf(Math.round(quizSummary.optDouble("rata_rata_skor", 0)));

        // ---------- Hero progres ----------
        JSONObject nextModule = nextModule();

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setBackground(getDrawable(R.drawable.bg_hero));
        if (nextModule != null) {
            hero.setClickable(true);
            hero.setOnClickListener(v -> openModule(nextModule));
        }

        ProgressRingView ring = new ProgressRingView(this);
        int percent = totalModules == 0 ? 0 : Math.round(doneModules * 100f / totalModules);
        ring.setProgress(totalModules == 0 ? 0f : doneModules / (float) totalModules);
        ring.setValue(totalModules == 0 ? "—" : percent + "%");
        ring.setCaption("MODUL");
        ring.setColors(col(R.color.surface_high), cyan, text, muted);
        LinearLayout.LayoutParams ringParams = new LinearLayout.LayoutParams(dp(92), dp(92));
        hero.addView(ring, ringParams);

        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        TextView heroTitle = title("Progres belajar", 18);
        heroText.addView(heroTitle);

        String heroSubtitle = totalModules == 0
                ? "Belum ada modul yang tersedia."
                : doneModules + " dari " + totalModules + " modul selesai";
        heroText.addView(body(heroSubtitle, 12, muted), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        if (nextModule != null) {
            LinearLayout cta = row();
            cta.addView(text("Lanjutkan belajar", 12f, cyan, true));
            cta.addView(Ui.icon(this, R.drawable.ic_arrow_forward, cyan, 15));
            heroText.addView(cta, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        } else if (totalModules > 0) {
            TextView done = text("Semua modul selesai", 12f,
                    col(R.color.status_success_text), true);
            heroText.addView(done, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        }

        LinearLayout.LayoutParams heroTextParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        heroTextParams.leftMargin = dp(18);
        hero.addView(heroText, heroTextParams);

        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        // ---------- Statistik ----------
        LinearLayout stats = row();
        stats.addView(statCard(R.drawable.ic_book, cyan,
                totalModules == 0 ? "—" : doneModules + "/" + totalModules, "Modul"),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams statGap = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        statGap.leftMargin = dp(10);
        stats.addView(statCard(R.drawable.ic_flask, col(R.color.brand_cyan_soft),
                totalLabs == 0 ? "—" : doneLabs + "/" + totalLabs, "Lab"), statGap);
        LinearLayout.LayoutParams statGap2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        statGap2.leftMargin = dp(10);
        stats.addView(statCard(R.drawable.ic_trophy, col(R.color.status_warning_text),
                quizAverage, "Rata-rata"), statGap2);
        content.addView(stats, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        // ---------- Lanjutkan belajar ----------
        content.addView(section("Lanjutkan belajar"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 30, 0));

        if (modules == null) {
            content.addView(Ui.emptyState(this, R.drawable.ic_book,
                    "Modul belum termuat",
                    "Daftar materi tidak dapat diambil saat ini.",
                    "Muat ulang", v -> load()),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        } else if (modules.length() == 0) {
            content.addView(Ui.emptyState(this, R.drawable.ic_book,
                    "Belum ada modul",
                    "Materi pembelajaran akan muncul di sini setelah dipublikasikan.",
                    null, null),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        } else if (nextModule == null) {
            content.addView(successCard("Semua modul sudah selesai",
                    "Kerja bagus. Kamu bisa membaca ulang materi kapan saja dari tab Modul."),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        } else {
            content.addView(moduleCard(nextModule), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }

        // ---------- Lab berikutnya ----------
        content.addView(section("Lab berikutnya"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 30, 0));

        JSONObject nextLab = nextLab();
        if (labs == null) {
            content.addView(Ui.emptyState(this, R.drawable.ic_flask,
                    "Lab belum termuat",
                    "Daftar lab tidak dapat diambil saat ini.",
                    "Muat ulang", v -> load()),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        } else if (labs.length() == 0) {
            content.addView(Ui.emptyState(this, R.drawable.ic_flask,
                    "Belum ada lab",
                    "Skenario latihan akan muncul di sini setelah dipublikasikan.",
                    null, null),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        } else if (nextLab == null) {
            content.addView(successCard("Semua lab sudah selesai",
                    "Kamu bisa mengulang skenario dari tab Lab untuk mempertajam analisis."),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        } else {
            content.addView(labCard(nextLab), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }

        // ---------- Aktivitas ----------
        content.addView(section("Aktivitas terbaru"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 30, 0));
        content.addView(activityCard(), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        TextView historyLink = text("Lihat seluruh riwayat kuis", 12f,
                col(R.color.brand_cyan), true);
        historyLink.setPadding(0, dp(10), 0, dp(4));
        historyLink.setOnClickListener(v -> startActivity(
                new Intent(this, QuizHistoryActivity.class)));
        content.addView(historyLink);

        // ---------- Edukasi ----------
        content.addView(educationCard(), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 30, 0));

        TextView footer = body("CyberGuard UMKO  ·  Platform Edukasi Keamanan Siber", 11, muted);
        footer.setGravity(Gravity.CENTER);
        content.addView(footer, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 8));
    }

    private void openResult(String resultId) {
        Intent intent = new Intent(this, QuizResultActivity.class);
        intent.putExtra("result_id", resultId);
        startActivity(intent);
    }

    private JSONObject nextModule() {
        if (modules == null) return null;
        for (int i = 0; i < modules.length(); i++) {
            JSONObject module = modules.optJSONObject(i);
            if (module != null && "berjalan".equalsIgnoreCase(str(module, "progres_status"))) {
                return module;
            }
        }
        for (int i = 0; i < modules.length(); i++) {
            JSONObject module = modules.optJSONObject(i);
            if (module != null && !"selesai".equalsIgnoreCase(str(module, "progres_status"))) {
                return module;
            }
        }
        return null;
    }

    private JSONObject nextLab() {
        if (labs == null) return null;
        for (int i = 0; i < labs.length(); i++) {
            JSONObject lab = labs.optJSONObject(i);
            if (lab != null && "berjalan".equals(str(lab, "status_pengerjaan"))) return lab;
        }
        for (int i = 0; i < labs.length(); i++) {
            JSONObject lab = labs.optJSONObject(i);
            if (lab != null && !"selesai".equals(str(lab, "status_pengerjaan"))) return lab;
        }
        return null;
    }

    // =========================
    // KOMPONEN
    // =========================

    private LinearLayout statCard(int icon, int accent, String value, String label) {
        LinearLayout card = card();
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(Ui.icon(this, icon, accent, 18));
        TextView valueView = title(value, 21);
        card.addView(valueView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        card.addView(text(label, 10f, col(R.color.text_muted), true));
        return card;
    }

    private LinearLayout moduleCard(final JSONObject module) {
        boolean running = "berjalan".equalsIgnoreCase(str(module, "progres_status"));
        LinearLayout card = card();
        card.setClickable(true);
        card.setOnClickListener(v -> openModule(module));

        LinearLayout top = row();
        top.addView(iconTile(R.drawable.ic_book, col(R.color.brand_cyan), 44));

        LinearLayout topText = new LinearLayout(this);
        topText.setOrientation(LinearLayout.VERTICAL);
        topText.addView(text(str(module, "kategori").isEmpty()
                ? "MATERI" : str(module, "kategori").toUpperCase(Locale.US),
                10f, col(R.color.brand_cyan), true));
        TextView cardTitle = text(str(module, "judul"), 16f, col(R.color.text_primary), true);
        cardTitle.setMaxLines(2);
        cardTitle.setEllipsize(TextUtils.TruncateAt.END);
        topText.addView(cardTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 5, 0));
        LinearLayout.LayoutParams topTextParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topTextParams.leftMargin = dp(12);
        top.addView(topText, topTextParams);
        card.addView(top);

        String summary = str(module, "ringkasan");
        if (!summary.isEmpty()) {
            TextView summaryView = body(summary, 13, col(R.color.text_muted));
            summaryView.setMaxLines(2);
            summaryView.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(summaryView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        LinearLayout meta = row();
        meta.addView(pill(str(module, "tingkat").isEmpty() ? "Umum" : str(module, "tingkat"),
                levelColor(str(module, "tingkat"))));
        meta.addView(Ui.icon(this, R.drawable.ic_clock, col(R.color.text_muted), 14),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 4));
        meta.addView(text(module.optInt("estimasi_menit", 0) + " menit", 11f,
                col(R.color.text_muted), false));

        TextView cta = text(running ? "Lanjutkan  →" : "Mulai belajar  →", 12f,
                col(R.color.brand_cyan), true);
        LinearLayout.LayoutParams ctaParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ctaParams.leftMargin = dp(8);
        cta.setGravity(Gravity.END);
        meta.addView(cta, ctaParams);
        card.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        return card;
    }

    private LinearLayout labCard(final JSONObject lab) {
        boolean running = "berjalan".equals(str(lab, "status_pengerjaan"));
        LinearLayout card = card();
        card.setClickable(true);
        card.setOnClickListener(v -> {
            Intent intent = new Intent(this, LabDetailActivity.class);
            intent.putExtra("lab_id", lab.optInt("id"));
            intent.putExtra("lab_title", str(lab, "judul"));
            startActivity(intent);
        });

        LinearLayout top = row();
        top.addView(iconTile(R.drawable.ic_flask, col(R.color.brand_cyan_soft), 44));

        LinearLayout topText = new LinearLayout(this);
        topText.setOrientation(LinearLayout.VERTICAL);
        topText.addView(text(str(lab, "kategori_kerentanan").isEmpty()
                ? "LAB" : str(lab, "kategori_kerentanan").toUpperCase(Locale.US),
                10f, col(R.color.brand_cyan_soft), true));
        TextView cardTitle = text(str(lab, "judul"), 16f, col(R.color.text_primary), true);
        cardTitle.setMaxLines(2);
        cardTitle.setEllipsize(TextUtils.TruncateAt.END);
        topText.addView(cardTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 5, 0));
        LinearLayout.LayoutParams topTextParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topTextParams.leftMargin = dp(12);
        top.addView(topText, topTextParams);
        card.addView(top);

        String description = str(lab, "deskripsi");
        if (!description.isEmpty()) {
            TextView descriptionView = body(description, 13, col(R.color.text_muted));
            descriptionView.setMaxLines(2);
            descriptionView.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(descriptionView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        LinearLayout meta = row();
        meta.addView(pill(str(lab, "tingkat").isEmpty() ? "Pemula" : str(lab, "tingkat"),
                levelColor(str(lab, "tingkat"))));
        meta.addView(Ui.icon(this, R.drawable.ic_clock, col(R.color.text_muted), 14),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 4));
        meta.addView(text(lab.optInt("estimasi_menit", 0) + " menit", 11f,
                col(R.color.text_muted), false));

        TextView cta = text(running ? "Mulai lagi  →" : "Mulai lab  →", 12f,
                col(R.color.brand_cyan), true);
        cta.setGravity(Gravity.END);
        LinearLayout.LayoutParams ctaParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ctaParams.leftMargin = dp(8);
        meta.addView(cta, ctaParams);
        card.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        return card;
    }

    private LinearLayout activityCard() {
        ArrayList<ActivityItem> items = new ArrayList<>();

        if (quiz != null) {
            for (int i = 0; i < quiz.length(); i++) {
                JSONObject result = quiz.optJSONObject(i);
                if (result == null) continue;
                ActivityItem item = new ActivityItem();
                item.date = str(result, "submitted_at");
                item.type = "KUIS";
                item.title = str(result, "judul_materi").isEmpty()
                        ? "Kuis materi" : str(result, "judul_materi");
                item.subtitle = "Skor " + Math.round(result.optDouble("skor", 0))
                        + "  ·  " + result.optInt("jumlah_benar") + "/"
                        + result.optInt("jumlah_soal") + " benar";
                item.resultId = str(result, "id");
                item.color = col(R.color.brand_cyan);
                item.icon = R.drawable.ic_trophy;
                items.add(item);
            }
        }
        Collections.sort(items, (a, b) -> b.date.compareTo(a.date));

        LinearLayout card = card();
        if (items.isEmpty()) {
            LinearLayout empty = row();
            empty.addView(iconTile(R.drawable.ic_info, col(R.color.text_muted), 40));
            LinearLayout emptyText = new LinearLayout(this);
            emptyText.setOrientation(LinearLayout.VERTICAL);
            emptyText.addView(text("Belum ada aktivitas", 14f,
                    col(R.color.text_primary), true));
            emptyText.addView(body("Hasil kuis kamu akan muncul di sini setelah kamu mengerjakan kuis.",
                    12, col(R.color.text_muted)), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
            LinearLayout.LayoutParams emptyTextParams = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            emptyTextParams.leftMargin = dp(12);
            empty.addView(emptyText, emptyTextParams);
            card.addView(empty);
            return card;
        }

        int count = Math.min(4, items.size());
        for (int i = 0; i < count; i++) {
            ActivityItem item = items.get(i);
            LinearLayout itemRow = row();
            itemRow.addView(iconTile(item.icon, item.color, 38));

            LinearLayout itemText = new LinearLayout(this);
            itemText.setOrientation(LinearLayout.VERTICAL);
            itemText.addView(text(item.type, 9f, item.color, true));
            TextView itemTitle = text(item.title, 13f, col(R.color.text_primary), true);
            itemTitle.setMaxLines(1);
            itemTitle.setEllipsize(TextUtils.TruncateAt.END);
            itemText.addView(itemTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
            itemText.addView(body(item.subtitle + (item.subtitle.isEmpty() ? "" : "  ·  ")
                            + formatDate(item.date), 11, col(R.color.text_muted)),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 2, 0));
            LinearLayout.LayoutParams itemTextParams = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            itemTextParams.leftMargin = dp(12);
            itemRow.addView(itemText, itemTextParams);

            if (!item.resultId.isEmpty()) {
                final String resultId = item.resultId;
                itemRow.setBackground(ripple(col(R.color.surface_container), 12,
                        col(R.color.border_subtle)));
                itemRow.setPadding(dp(12), dp(10), dp(12), dp(10));
                itemRow.setOnClickListener(v -> openResult(resultId));
                itemRow.addView(Ui.icon(this, R.drawable.ic_chevron_right,
                        col(R.color.text_muted), 18), lp(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
            }

            card.addView(itemRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, i == 0 ? 0 : 14, 0));
            if (i < count - 1) {
                card.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 14, 0));
            }
        }
        return card;
    }

    private LinearLayout educationCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(bg(col(R.color.surface_elevated), 16,
                col(R.color.border_cyan), 1));

        LinearLayout top = row();
        top.addView(iconTile(R.drawable.ic_shield_check,
                col(R.color.brand_cyan), 42));
        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(text("PUSAT EDUKASI", 10f,
                col(R.color.brand_cyan), true));
        text.addView(title("Tingkatkan Keamanan Digitalmu", 16), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textParams.leftMargin = dp(12);
        top.addView(text, textParams);
        card.addView(top);

        card.addView(body("Pelajari kebiasaan aman berselancar, menjaga akun, melindungi perangkat, dan memakai jaringan dengan panduan singkat yang praktis.",
                13, col(R.color.text_muted)), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        com.google.android.material.button.MaterialButton button =
                Ui.primaryButton(this, "Jelajahi Tips");
        button.setOnClickListener(v -> startActivity(
                new Intent(this, TipsActivity.class)));
        card.addView(button, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
        return card;
    }

    private LinearLayout successCard(String title, String message) {
        LinearLayout card = card();
        LinearLayout top = row();
        top.addView(Ui.icon(this, R.drawable.ic_check_circle,
                col(R.color.status_success_text), 22));
        top.addView(text(title, 14f, col(R.color.status_success_text), true),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        card.addView(top);
        card.addView(body(message, 12, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        return card;
    }

    // =========================
    // UTIL
    // =========================

    private void openModule(JSONObject module) {
        Intent intent = new Intent(this, ModuleDetailActivity.class);
        intent.putExtra("module_json", module.toString());
        startActivity(intent);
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

    private String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 11) return "Selamat pagi";
        if (hour < 15) return "Selamat siang";
        if (hour < 19) return "Selamat sore";
        return "Selamat malam";
    }

    private String formatDate(String raw) {
        if (raw == null || raw.length() < 10) return "";
        try {
            SimpleDateFormat input = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date date = input.parse(raw.substring(0, 10));
            if (date == null) return raw.substring(0, 10);
            SimpleDateFormat output = new SimpleDateFormat("d MMM yyyy", new Locale("id", "ID"));
            return output.format(date);
        } catch (Exception e) {
            return raw.substring(0, 10);
        }
    }
}
