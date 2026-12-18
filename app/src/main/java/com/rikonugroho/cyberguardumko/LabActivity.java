package com.rikonugroho.cyberguardumko;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.BottomNavHelper;
import com.rikonugroho.cyberguardumko.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LabActivity extends CgActivity {

    private static final String FILTER_ALL = "Semua";
    private static final String FILTER_TODO = "Belum";
    private static final String FILTER_RUNNING = "Berjalan";
    private static final String FILTER_DONE = "Selesai";

    private JSONArray labs = new JSONArray();
    private String selectedFilter = FILTER_ALL;
    private int loadId = 0;
    private boolean loading = false;

    private LinearLayout summaryHost;
    private LinearLayout chipHost;
    private LinearLayout listHost;
    private TextView countView;
    private ValueAnimator skeletonAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(true, null);
        BottomNavHelper.setup(this, R.id.nav_lab);
        buildStaticContent();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, R.id.nav_lab);
        if (shouldReloadOnResume()) loadLabs();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSkeleton();
    }

    // =========================
    // STRUKTUR LAYAR
    // =========================

    private void buildStaticContent() {
        content.addView(section("Practice Lab"));
        content.addView(title("Lab Simulasi", 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(body("Latihan interaktif di lingkungan simulasi yang aman.",
                13, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        summaryHost = new LinearLayout(this);
        summaryHost.setOrientation(LinearLayout.VERTICAL);
        content.addView(summaryHost, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        android.widget.HorizontalScrollView chipScroll =
                new android.widget.HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setClipToPadding(false);
        chipScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

        chipHost = new LinearLayout(this);
        chipHost.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(chipHost, new android.widget.HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(chipScroll, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        LinearLayout listHeader = row();
        listHeader.addView(section("Daftar Lab"), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        countView = text("", 11f, col(R.color.text_muted), true);
        listHeader.addView(countView);
        content.addView(listHeader, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

        listHost = new LinearLayout(this);
        listHost.setOrientation(LinearLayout.VERTICAL);
        content.addView(listHost);
    }

    // =========================
    // DATA
    // =========================

    private void loadLabs() {
        loading = true;
        final int id = ++loadId;
        showSkeleton();

        ApiClient.get(ApiConfig.BASE_URL + "labs", new SessionManager(this).getToken(),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject body) {
                        if (id != loadId || isFinishing() || isDestroyed()) return;
                        loading = false;
                        JSONArray data = body.optJSONArray("data");
                        labs = data == null ? new JSONArray() : data;
                        renderLabs();
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (id != loadId || isFinishing() || isDestroyed()) return;
                        loading = false;
                        if (statusCode == 401) {
                            new SessionManager(LabActivity.this).expire(LabActivity.this);
                            return;
                        }
                        showError(message);
                    }
                });
    }

    // =========================
    // RENDER
    // =========================

    private void showSkeleton() {
        stopSkeleton();
        summaryHost.removeAllViews();
        chipHost.removeAllViews();
        listHost.removeAllViews();
        countView.setText("");

        LinearLayout skeleton = new LinearLayout(this);
        skeleton.setOrientation(LinearLayout.VERTICAL);
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 118, 0));
        skeleton.addView(skeletonBlock(230, 36, 16));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 160, 16));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 160, 12));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 160, 12));
        listHost.addView(skeleton);

        skeletonAnimator = ValueAnimator.ofFloat(0.45f, 0.95f);
        skeletonAnimator.setDuration(850);
        skeletonAnimator.setRepeatCount(ValueAnimator.INFINITE);
        skeletonAnimator.setRepeatMode(ValueAnimator.REVERSE);
        skeletonAnimator.addUpdateListener(animation ->
                skeleton.setAlpha((float) animation.getAnimatedValue()));
        skeletonAnimator.start();
    }

    private View skeletonBlock(int width, int heightDp, int topDp) {
        View block = new View(this);
        block.setBackground(bg(col(R.color.surface_container), 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, dp(heightDp));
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

    private void showError(String message) {
        stopSkeleton();
        summaryHost.removeAllViews();
        chipHost.removeAllViews();
        listHost.removeAllViews();
        countView.setText("");

        listHost.addView(Ui.emptyState(this, R.drawable.ic_refresh,
                "Tidak dapat memuat lab",
                message == null || message.isEmpty()
                        ? "Periksa koneksi internet lalu coba lagi."
                        : message,
                "Coba lagi", v -> loadLabs()),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));
    }

    private void renderLabs() {
        stopSkeleton();
        if (loading) return;

        renderSummary();
        renderChips();

        listHost.removeAllViews();

        List<JSONObject> filtered = new ArrayList<>();
        for (int i = 0; i < labs.length(); i++) {
            JSONObject lab = labs.optJSONObject(i);
            if (lab == null) continue;
            if (matchesFilter(lab)) filtered.add(lab);
        }

        countView.setText(filtered.size() + " lab");

        if (labs.length() == 0) {
            listHost.addView(Ui.emptyState(this, R.drawable.ic_flask,
                    "Belum ada lab tersedia",
                    "Lab simulasi akan muncul di sini setelah tersedia.",
                    null, null),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
            return;
        }

        if (filtered.isEmpty()) {
            listHost.addView(Ui.emptyState(this, R.drawable.ic_search,
                    "Tidak ada lab di filter ini",
                    "Coba pilih status lain untuk melihat lab yang tersedia.",
                    "Tampilkan semua", v -> selectFilter(FILTER_ALL)),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
            return;
        }

        for (int i = 0; i < filtered.size(); i++) {
            listHost.addView(labCard(filtered.get(i)),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }
    }

    private boolean matchesFilter(JSONObject lab) {
        if (FILTER_ALL.equals(selectedFilter)) return true;
        String status = normalizeStatus(lab.optString("status_pengerjaan", "belum"));
        if (FILTER_DONE.equals(selectedFilter)) return "selesai".equals(status);
        if (FILTER_RUNNING.equals(selectedFilter)) return "berjalan".equals(status);
        return !"selesai".equals(status) && !"berjalan".equals(status);
    }

    private void renderSummary() {
        summaryHost.removeAllViews();

        int total = labs.length();
        if (total == 0) return;

        int done = 0;
        double scoreSum = 0;
        int scored = 0;
        for (int i = 0; i < total; i++) {
            JSONObject lab = labs.optJSONObject(i);
            if (lab == null) continue;
            if ("selesai".equals(normalizeStatus(
                    lab.optString("status_pengerjaan", "belum")))) {
                done++;
            }
            if (!lab.isNull("skor_terbaik")) {
                scoreSum += lab.optDouble("skor_terbaik", 0);
                scored++;
            }
        }

        LinearLayout card = softCard();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout top = row();
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(text("PROGRES LAB", 10f, col(R.color.brand_cyan), true));
        textColumn.addView(title(done + " dari " + total + " lab selesai", 16),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        top.addView(textColumn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        int percent = Math.round(done * 100f / total);
        TextView percentView = title(percent + "%", 22);
        percentView.setTextColor(col(R.color.brand_cyan));
        top.addView(percentView);
        card.addView(top);

        ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(total);
        bar.setProgress(done);
        bar.setProgressTintList(ColorStateList.valueOf(col(R.color.brand_cyan)));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(col(R.color.surface_high)));
        card.addView(bar, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(6), 14, 0));

        if (scored > 0) {
            int average = (int) Math.round(scoreSum / scored);
            card.addView(text("Rata-rata skor terbaik: " + average, 12f,
                            col(R.color.text_muted), false),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }

        summaryHost.addView(card);
    }

    private void renderChips() {
        chipHost.removeAllViews();

        int total = labs.length();
        int done = 0;
        int running = 0;
        for (int i = 0; i < total; i++) {
            JSONObject lab = labs.optJSONObject(i);
            if (lab == null) continue;
            String status = normalizeStatus(lab.optString("status_pengerjaan", "belum"));
            if ("selesai".equals(status)) done++;
            else if ("berjalan".equals(status)) running++;
        }
        int todo = total - done - running;

        chipHost.addView(filterChip(FILTER_ALL, total), chipParams(false));
        chipHost.addView(filterChip(FILTER_TODO, todo), chipParams(true));
        chipHost.addView(filterChip(FILTER_RUNNING, running), chipParams(true));
        chipHost.addView(filterChip(FILTER_DONE, done), chipParams(true));
    }

    private TextView filterChip(String filter, int count) {
        return chip(filter + " (" + count + ")", filter.equals(selectedFilter),
                v -> selectFilter(filter));
    }

    private LinearLayout.LayoutParams chipParams(boolean withStartMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (withStartMargin) params.leftMargin = dp(8);
        return params;
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;
        renderChips();
        renderLabs();
    }

    private LinearLayout labCard(final JSONObject lab) {
        String status = normalizeStatus(lab.optString("status_pengerjaan", "belum"));
        String level = lab.optString("tingkat", "pemula");
        String category = lab.optString("kategori_kerentanan", "Umum");

        LinearLayout card = card();
        card.setClickable(true);
        card.setOnClickListener(v -> openLab(lab));

        LinearLayout top = row();
        top.addView(iconTile(R.drawable.ic_flask,
                "selesai".equals(status) ? col(R.color.status_success_text)
                        : col(R.color.brand_cyan), 44));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.addView(text(category.toUpperCase(Locale.US), 10f,
                col(R.color.brand_cyan), true));

        TextView cardTitle = text(lab.optString("judul", "Tanpa judul"),
                16f, col(R.color.text_primary), true);
        cardTitle.setMaxLines(2);
        cardTitle.setEllipsize(TextUtils.TruncateAt.END);
        titleColumn.addView(cardTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 5, 0));

        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.leftMargin = dp(12);
        top.addView(titleColumn, titleParams);
        top.addView(statusPill(status));
        card.addView(top);

        String description = lab.optString("deskripsi", "");
        if (!description.isEmpty()) {
            TextView descView = body(description, 13, col(R.color.text_muted));
            descView.setMaxLines(3);
            descView.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(descView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }

        LinearLayout meta = row();
        meta.addView(pill(level.isEmpty() ? "Pemula" : level, levelColor(level)));
        meta.addView(Ui.icon(this, R.drawable.ic_clock, col(R.color.text_muted), 14),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 4));
        meta.addView(text(lab.optInt("estimasi_menit", 0) + " menit", 11f,
                col(R.color.text_muted), false));

        if (!lab.isNull("skor_terbaik")) {
            meta.addView(Ui.icon(this, R.drawable.ic_trophy, col(R.color.status_warning_text), 14),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 4));
            meta.addView(text("Skor " + Math.round(lab.optDouble("skor_terbaik", 0)), 11f,
                    col(R.color.status_warning_text), true));
        }
        card.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        card.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 14, 0));

        LinearLayout footer = row();
        footer.addView(text(statusLabel(status), 12f, statusColor(status), true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String cta;
        if ("selesai".equals(status)) cta = "Ulangi lab  →";
        else if ("berjalan".equals(status)) cta = "Lanjutkan  →";
        else cta = "Mulai lab  →";
        footer.addView(text(cta, 12f, col(R.color.brand_cyan), true));
        card.addView(footer, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        return card;
    }

    private void openLab(JSONObject lab) {
        Intent intent = new Intent(LabActivity.this, LabDetailActivity.class);
        intent.putExtra("lab_id", lab.optInt("id"));
        intent.putExtra("lab_title", lab.optString("judul"));
        startActivity(intent);
    }

    private String normalizeStatus(String status) {
        if (status == null) return "belum";
        String value = status.toLowerCase(Locale.US).trim();
        if (value.equals("selesai") || value.equals("berjalan")) return value;
        return "belum";
    }

    private TextView statusPill(String status) {
        if ("selesai".equals(status)) {
            return pill("Selesai", col(R.color.status_success_text));
        }
        if ("berjalan".equals(status)) {
            return pill("Berjalan", col(R.color.brand_cyan));
        }
        return pill("Belum", col(R.color.text_muted));
    }

    private String statusLabel(String status) {
        if ("selesai".equals(status)) return "Lab selesai";
        if ("berjalan".equals(status)) return "Sedang dikerjakan";
        return "Belum dimulai";
    }

    private int statusColor(String status) {
        if ("selesai".equals(status)) return col(R.color.status_success_text);
        if ("berjalan".equals(status)) return col(R.color.brand_cyan);
        return col(R.color.text_muted);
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
}
