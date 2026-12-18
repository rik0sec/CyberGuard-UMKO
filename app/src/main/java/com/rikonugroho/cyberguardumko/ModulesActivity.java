package com.rikonugroho.cyberguardumko;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ModulesActivity extends CgActivity {

    private JSONArray modules = new JSONArray();
    private String selectedCategory = "Semua Kategori";
    private int loadId = 0;
    private boolean loading = false;

    private LinearLayout summaryHost;
    private LinearLayout chipHost;
    private LinearLayout listHost;
    private TextView countView;
    private EditText searchField;
    private ImageButton clearButton;
    private ValueAnimator skeletonAnimator;

    private final LinkedHashMap<String, Integer> categories = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(true, null);
        BottomNavHelper.setup(this, R.id.nav_modules);
        buildStaticContent();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, R.id.nav_modules);
        if (shouldReloadOnResume()) loadModules();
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
        content.addView(section("Learning Center"));
        content.addView(title("Modul Pembelajaran", 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(body("Pelajari konsep dan teknik keamanan siber melalui materi terstruktur.",
                13, col(R.color.text_muted)), lp(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        summaryHost = new LinearLayout(this);
        summaryHost.setOrientation(LinearLayout.VERTICAL);
        content.addView(summaryHost, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        // Pencarian
        FrameLayout searchWrap = new FrameLayout(this);
        searchField = new EditText(this);
        searchField.setHint("Cari materi, kategori, atau topik...");
        searchField.setHintTextColor(col(R.color.text_hint));
        searchField.setTextColor(col(R.color.text_primary));
        searchField.setTextSize(14f);
        searchField.setSingleLine(true);
        searchField.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        searchField.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        searchField.setBackgroundResource(R.drawable.bg_field_input);
        searchField.setPadding(dp(14), 0, dp(44), 0);
        searchField.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
        searchField.setCompoundDrawablePadding(dp(10));
        searchField.setCompoundDrawableTintList(
                ColorStateList.valueOf(col(R.color.text_muted)));
        searchWrap.addView(searchField, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        clearButton = Ui.iconButton(this, R.drawable.ic_close, "Hapus pencarian", v -> {
            searchField.setText("");
            Ui.hideKeyboard(this);
        });
        clearButton.setVisibility(View.GONE);
        FrameLayout.LayoutParams clearParams = new FrameLayout.LayoutParams(
                dp(40), dp(40), Gravity.END | Gravity.CENTER_VERTICAL);
        clearParams.rightMargin = dp(5);
        searchWrap.addView(clearButton, clearParams);

        content.addView(searchWrap, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        searchField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearButton.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
                renderModules();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Filter kategori
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setClipToPadding(false);
        chipScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

        chipHost = new LinearLayout(this);
        chipHost.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(chipHost, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(chipScroll, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        LinearLayout listHeader = row();
        listHeader.addView(section("Materi"), new LinearLayout.LayoutParams(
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

    private void loadModules() {
        loading = true;
        final int id = ++loadId;
        showSkeleton();

        ApiClient.get(ApiConfig.BASE_URL + "modules", new SessionManager(this).getToken(),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject body) {
                        if (id != loadId || isFinishing() || isDestroyed()) return;
                        loading = false;
                        JSONArray data = body.optJSONArray("data");
                        modules = data == null ? new JSONArray() : data;
                        buildCategories();
                        renderModules();
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        if (id != loadId || isFinishing() || isDestroyed()) return;
                        loading = false;
                        if (statusCode == 401) {
                            new SessionManager(ModulesActivity.this).expire(ModulesActivity.this);
                            return;
                        }
                        showError(message);
                    }
                });
    }

    private void buildCategories() {
        categories.clear();
        for (int i = 0; i < modules.length(); i++) {
            JSONObject module = modules.optJSONObject(i);
            if (module == null) continue;
            String category = module.optString("kategori", "Umum").trim();
            if (category.isEmpty()) continue;
            categories.put(category, categories.containsKey(category)
                    ? categories.get(category) + 1 : 1);
        }

        if (!"Semua Kategori".equals(selectedCategory)
                && !categories.containsKey(selectedCategory)) {
            selectedCategory = "Semua Kategori";
        }
    }

    private void renderChips() {
        chipHost.removeAllViews();

        chipHost.addView(chip("Semua (" + modules.length() + ")",
                        "Semua Kategori".equals(selectedCategory),
                        v -> selectCategory("Semua Kategori")),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));

        for (Map.Entry<String, Integer> entry : categories.entrySet()) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = dp(8);
            chipHost.addView(chip(entry.getKey() + " (" + entry.getValue() + ")",
                    entry.getKey().equals(selectedCategory),
                    v -> selectCategory(entry.getKey())), params);
        }
    }

    private void selectCategory(String category) {
        selectedCategory = category;
        renderChips();
        renderModules();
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
        skeleton.addView(skeletonBlock(110, 12, 0));
        skeleton.addView(skeletonBlock(200, 22, 10));
        skeleton.addView(skeletonBlock(90, 12, 12));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 150, 14));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 150, 12));
        skeleton.addView(skeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, 150, 12));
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
                "Tidak dapat memuat modul",
                message == null || message.isEmpty()
                        ? "Periksa koneksi internet lalu coba lagi."
                        : message,
                "Coba lagi", v -> loadModules()),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0));
    }

    private void renderModules() {
        stopSkeleton();
        if (loading) return;

        renderSummary();
        renderChips();

        listHost.removeAllViews();

        String query = searchField.getText().toString().trim().toLowerCase(Locale.US);
        List<JSONObject> filtered = new ArrayList<>();

        for (int i = 0; i < modules.length(); i++) {
            JSONObject module = modules.optJSONObject(i);
            if (module == null) continue;

            String category = module.optString("kategori", "Umum");
            if (!"Semua Kategori".equals(selectedCategory)
                    && !category.equalsIgnoreCase(selectedCategory)) {
                continue;
            }

            String searchable = (module.optString("judul", "") + " "
                    + category + " "
                    + module.optString("ringkasan", "") + " "
                    + module.optString("tingkat", "")).toLowerCase(Locale.US);
            if (!query.isEmpty() && !searchable.contains(query)) continue;

            filtered.add(module);
        }

        countView.setText(filtered.size() + " materi");

        if (filtered.isEmpty()) {
            String title = query.isEmpty()
                    ? "Belum ada materi di kategori ini"
                    : "Tidak ada hasil untuk \"" + searchField.getText().toString().trim() + "\"";
            String message = query.isEmpty()
                    ? "Materi untuk kategori ini belum tersedia. Coba kategori lain."
                    : "Periksa ejaan, gunakan kata kunci lain, atau pilih Semua Kategori.";
            listHost.addView(Ui.emptyState(this, R.drawable.ic_search, title, message,
                            query.isEmpty() ? null : "Hapus pencarian",
                            query.isEmpty() ? null : v -> {
                                searchField.setText("");
                                Ui.hideKeyboard(this);
                            }),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
            return;
        }

        for (int i = 0; i < filtered.size(); i++) {
            final JSONObject module = filtered.get(i);
            listHost.addView(moduleCard(module),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }
    }

    private void renderSummary() {
        summaryHost.removeAllViews();

        int total = modules.length();
        int done = 0;
        for (int i = 0; i < total; i++) {
            JSONObject module = modules.optJSONObject(i);
            if (module != null && "selesai".equalsIgnoreCase(
                    module.optString("progres_status", "belum"))) {
                done++;
            }
        }

        if (total == 0) {
            return;
        }

        LinearLayout card = softCard();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout top = row();
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(text("PROGRES BELAJAR", 10f, col(R.color.brand_cyan), true));
        textColumn.addView(title(done + " dari " + total + " modul selesai", 16),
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

        summaryHost.addView(card);
    }

    private LinearLayout moduleCard(final JSONObject module) {
        String status = module.optString("progres_status", "belum").toLowerCase(Locale.US);
        String level = module.optString("tingkat", "Umum");
        String category = module.optString("kategori", "Umum");

        LinearLayout card = card();
        card.setClickable(true);
        card.setOnClickListener(v -> {
            Intent intent = new Intent(ModulesActivity.this, ModuleDetailActivity.class);
            intent.putExtra("module_json", module.toString());
            startActivity(intent);
        });

        LinearLayout top = row();
        top.addView(iconTile(R.drawable.ic_book,
                "selesai".equals(status) ? col(R.color.status_success_text)
                        : col(R.color.brand_cyan), 44));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.addView(text(category.toUpperCase(Locale.US), 10f,
                col(R.color.brand_cyan), true));

        TextView cardTitle = text(module.optString("judul", "Tanpa judul"),
                16f, col(R.color.text_primary), true);
        cardTitle.setMaxLines(2);
        cardTitle.setEllipsize(TextUtils.TruncateAt.END);
        titleColumn.addView(cardTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 5, 0));

        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.leftMargin = dp(12);
        top.addView(titleColumn, titleParams);

        top.addView(statusPill(status), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(top);

        String summary = module.optString("ringkasan", "");
        if (!summary.isEmpty()) {
            TextView summaryView = body(summary, 13, col(R.color.text_muted));
            summaryView.setMaxLines(3);
            summaryView.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(summaryView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }

        LinearLayout meta = row();
        meta.addView(pill(level.isEmpty() ? "Umum" : level, levelColor(level)));
        meta.addView(Ui.icon(this, R.drawable.ic_clock, col(R.color.text_muted), 14),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 4));
        meta.addView(text(module.optInt("estimasi_menit", 0) + " menit", 11f,
                col(R.color.text_muted), false));
        card.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));

        card.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 14, 0));

        LinearLayout footer = row();
        footer.addView(text(statusLabel(status), 12f, statusColor(status), true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String cta;
        if ("selesai".equals(status)) cta = "Baca ulang  →";
        else if ("berjalan".equals(status)) cta = "Lanjutkan  →";
        else cta = "Mulai belajar  →";
        footer.addView(text(cta, 12f, col(R.color.brand_cyan), true));
        card.addView(footer, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        return card;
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
        if ("selesai".equals(status)) return "Materi selesai";
        if ("berjalan".equals(status)) return "Sedang dipelajari";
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
