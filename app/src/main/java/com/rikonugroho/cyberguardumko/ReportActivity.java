package com.rikonugroho.cyberguardumko;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.BottomNavHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ReportActivity extends CgActivity {

    private static final String FILTER_ALL = "Semua";

    private JSONArray categories = new JSONArray();
    private JSONArray reports = new JSONArray();
    private String selectedFilter = FILTER_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(true, null);
        BottomNavHelper.setup(this, 0);
        if (scroll instanceof ScrollView) {
            scroll.setDescendantFocusability(ScrollView.FOCUS_AFTER_DESCENDANTS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, 0);
        if (shouldReloadOnResume()) loadList();
    }

    // =========================
    // UTIL TAMPILAN
    // =========================

    private void header(String title, String subtitle, final Runnable onBack) {
        content.removeAllViews();
        if (onBack != null) {
            content.addView(backLink("Kembali", onBack));
        }
        content.addView(section("Incident Report"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, onBack != null ? 18 : 0, 0));
        content.addView(title(title, 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        if (subtitle != null) {
            content.addView(body(subtitle, 13, col(R.color.text_muted)), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        }
    }

    private void showLoading(String title) {
        header(title, null, null);
        LinearLayout box = card();
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(20), dp(28), dp(20), dp(28));
        android.widget.ProgressBar spinner = new android.widget.ProgressBar(this);
        spinner.setIndeterminateTintList(
                ColorStateList.valueOf(col(R.color.brand_cyan)));
        box.addView(spinner, new LinearLayout.LayoutParams(dp(34), dp(34)));
        box.addView(text("Memuat...", 13f, col(R.color.text_muted), false),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14, 0));
        content.addView(box, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
    }

    private void showError(String title, String message) {
        header(title, null, null);
        content.addView(Ui.emptyState(this, R.drawable.ic_refresh,
                        "Tidak dapat memuat data", message,
                        "Coba lagi", v -> loadList()),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
    }

    private String str(JSONObject o, String key) {
        if (o == null || o.isNull(key)) return "";
        return o.optString(key, "").trim();
    }

    private String normalizeStatus(String status) {
        if (status == null) return "menunggu";
        String value = status.toLowerCase(Locale.US).trim();
        if (value.equals("selesai") || value.equals("diproses")
                || value.equals("ditolak")) {
            return value;
        }
        return "menunggu";
    }

    private int statusColor(String st) {
        switch (normalizeStatus(st)) {
            case "selesai":
                return col(R.color.status_success_text);
            case "diproses":
                return col(R.color.brand_cyan);
            case "ditolak":
                return col(R.color.status_error_text);
            default:
                return col(R.color.status_warning_text);
        }
    }

    private String statusLabel(String st) {
        switch (normalizeStatus(st)) {
            case "selesai":
                return "Selesai";
            case "diproses":
                return "Diproses";
            case "ditolak":
                return "Ditolak";
            default:
                return "Menunggu";
        }
    }

    private int severityColor(String severity) {
        if (severity == null) return col(R.color.text_muted);
        switch (severity.toLowerCase(Locale.US)) {
            case "rendah":
                return col(R.color.status_success_text);
            case "tinggi":
                return col(R.color.status_error_text);
            case "sedang":
                return col(R.color.status_warning_text);
            default:
                return col(R.color.text_muted);
        }
    }

    // =========================
    // 1. RIWAYAT
    // =========================

    private void loadList() {
        showLoading("Laporan Insiden");

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("GET", "reports", null);
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }

            if (err == null) {
                try {
                    JSONObject cat = call("GET", "reports/categories", null);
                    if (cat.optBoolean("success") && cat.optJSONArray("data") != null) {
                        categories = cat.optJSONArray("data");
                    }
                } catch (Exception ignored) {
                    // Daftar laporan tetap tampil meski kategori gagal dimuat.
                }
            }

            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                if (e != null) { showError("Laporan Insiden", e); return; }
                if (r.optInt("_code") == 200 && r.optBoolean("success")) {
                    JSONArray data = r.optJSONArray("data");
                    reports = data == null ? new JSONArray() : data;
                    renderList();
                } else {
                    showError("Laporan Insiden",
                            r.optString("message", "Gagal memuat laporan."));
                }
            });
        }).start();
    }

    private void renderList() {
        header("Laporan Insiden",
                "Laporkan temuan kerentanan atau insiden keamanan di lingkungan kampus.",
                null);

        MaterialButton create = primary("Buat laporan baru");
        create.setIconResource(R.drawable.ic_add);
        create.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        create.setIconTint(ColorStateList.valueOf(col(R.color.text_on_accent)));
        create.setOnClickListener(v -> renderForm());
        content.addView(create, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));

        renderSummary();

        LinearLayout chipScroll = new LinearLayout(this);
        chipScroll.setOrientation(LinearLayout.HORIZONTAL);
        renderChips(chipScroll);
        content.addView(chipScroll, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        LinearLayout listHeader = row();
        listHeader.addView(section("Riwayat laporan"), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        List<JSONObject> filtered = filteredReports();
        listHeader.addView(text(filtered.size() + " laporan", 11f,
                col(R.color.text_muted), true));
        content.addView(listHeader, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

        if (reports.length() == 0) {
            content.addView(Ui.emptyState(this, R.drawable.ic_report,
                            "Belum ada laporan",
                            "Laporan yang kamu kirim akan muncul di sini beserta status penanganannya.",
                            null, null),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
            return;
        }

        if (filtered.isEmpty()) {
            content.addView(Ui.emptyState(this, R.drawable.ic_search,
                            "Tidak ada laporan di filter ini",
                            "Coba pilih status lain untuk melihat laporanmu.",
                            "Tampilkan semua", v -> {
                                selectedFilter = FILTER_ALL;
                                renderList();
                            }),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
            return;
        }

        for (JSONObject report : filtered) {
            content.addView(reportCard(report), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        }
    }

    private List<JSONObject> filteredReports() {
        List<JSONObject> filtered = new ArrayList<>();
        for (int i = 0; i < reports.length(); i++) {
            JSONObject report = reports.optJSONObject(i);
            if (report == null) continue;
            if (!FILTER_ALL.equals(selectedFilter)
                    && !selectedFilter.equalsIgnoreCase(
                    normalizeStatus(str(report, "status")))) {
                continue;
            }
            filtered.add(report);
        }
        return filtered;
    }

    private void renderSummary() {
        if (reports.length() == 0) return;

        int menunggu = 0;
        int diproses = 0;
        int selesai = 0;
        int ditolak = 0;
        for (int i = 0; i < reports.length(); i++) {
            JSONObject report = reports.optJSONObject(i);
            if (report == null) continue;
            switch (normalizeStatus(str(report, "status"))) {
                case "diproses":
                    diproses++;
                    break;
                case "selesai":
                    selesai++;
                    break;
                case "ditolak":
                    ditolak++;
                    break;
                default:
                    menunggu++;
                    break;
            }
        }

        LinearLayout card = softCard();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout top = row();
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(text("RINGKASAN LAPORAN", 10f,
                col(R.color.brand_cyan), true));
        textColumn.addView(title(reports.length() + " laporan terkirim", 16),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        top.addView(textColumn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView total = title(String.valueOf(reports.length()), 22);
        total.setTextColor(col(R.color.brand_cyan));
        top.addView(total);
        card.addView(top);

        LinearLayout stats = row();
        stats.addView(summaryItem("Menunggu", menunggu,
                        col(R.color.status_warning_text)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(summaryItem("Diproses", diproses,
                        col(R.color.brand_cyan)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(summaryItem("Selesai", selesai,
                        col(R.color.status_success_text)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (ditolak > 0) {
            stats.addView(summaryItem("Ditolak", ditolak,
                            col(R.color.status_error_text)),
                    new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        card.addView(stats, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        content.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));
    }

    private LinearLayout summaryItem(String label, int value, int color) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        TextView number = text(String.valueOf(value), 18f, color, true);
        item.addView(number);
        item.addView(text(label, 10f, col(R.color.text_muted), false),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
        return item;
    }

    private void renderChips(LinearLayout host) {
        host.removeAllViews();

        int menunggu = 0;
        int diproses = 0;
        int selesai = 0;
        int ditolak = 0;
        for (int i = 0; i < reports.length(); i++) {
            JSONObject report = reports.optJSONObject(i);
            if (report == null) continue;
            switch (normalizeStatus(str(report, "status"))) {
                case "diproses":
                    diproses++;
                    break;
                case "selesai":
                    selesai++;
                    break;
                case "ditolak":
                    ditolak++;
                    break;
                default:
                    menunggu++;
                    break;
            }
        }

        host.addView(chip("Semua (" + reports.length() + ")",
                FILTER_ALL.equals(selectedFilter),
                v -> selectFilter(FILTER_ALL)), chipParams(false));
        host.addView(chip("Menunggu (" + menunggu + ")",
                "menunggu".equals(selectedFilter),
                v -> selectFilter("menunggu")), chipParams(true));
        host.addView(chip("Diproses (" + diproses + ")",
                "diproses".equals(selectedFilter),
                v -> selectFilter("diproses")), chipParams(true));
        host.addView(chip("Selesai (" + selesai + ")",
                "selesai".equals(selectedFilter),
                v -> selectFilter("selesai")), chipParams(true));
        if (ditolak > 0) {
            host.addView(chip("Ditolak (" + ditolak + ")",
                    "ditolak".equals(selectedFilter),
                    v -> selectFilter("ditolak")), chipParams(true));
        }
    }

    private LinearLayout.LayoutParams chipParams(boolean withStartMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        if (withStartMargin) params.leftMargin = dp(8);
        return params;
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;
        renderList();
    }

    private LinearLayout reportCard(final JSONObject report) {
        String status = normalizeStatus(str(report, "status"));

        LinearLayout card = card();
        card.setClickable(true);
        card.setOnClickListener(v -> loadDetail(report.optInt("id")));

        LinearLayout top = row();
        top.addView(iconTile(R.drawable.ic_report,
                "selesai".equals(status) ? col(R.color.status_success_text)
                        : col(R.color.brand_cyan), 44));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.addView(text(str(report, "kode_laporan"), 10f,
                col(R.color.text_muted), true));

        TextView cardTitle = text(str(report, "judul"), 16f,
                col(R.color.text_primary), true);
        cardTitle.setMaxLines(2);
        cardTitle.setEllipsize(TextUtils.TruncateAt.END);
        titleColumn.addView(cardTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 5, 0));

        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.leftMargin = dp(12);
        top.addView(titleColumn, titleParams);
        top.addView(pill(statusLabel(status), statusColor(status)));
        card.addView(top);

        LinearLayout meta = row();
        meta.addView(text(str(report, "kategori"), 11f,
                col(R.color.text_muted), false));
        meta.addView(text("•", 11f, col(R.color.text_muted), false),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        meta.addView(text(str(report, "tanggal_kejadian"), 11f,
                col(R.color.text_muted), false));
        card.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        card.addView(divider(), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 14, 0));

        LinearLayout footer = row();
        footer.addView(text("Lihat detail", 12f,
                        col(R.color.brand_cyan), true),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        footer.addView(text("→", 14f, col(R.color.brand_cyan), true));
        card.addView(footer, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        return card;
    }

    // =========================
    // 2. FORM BUAT LAPORAN
    // =========================

    private void renderForm() {
        header("Buat Laporan",
                "Isi dengan jelas: apa yang ditemukan, di mana, dan dampaknya.",
                this::loadList);

        if (categories.length() == 0) {
            content.addView(Ui.emptyState(this, R.drawable.ic_warning,
                            "Kategori belum tersedia",
                            "Kategori laporan belum bisa dimuat. Kembali lalu coba lagi.",
                            "Coba lagi", v -> loadList()),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 20, 0));
            return;
        }

        // Kategori
        content.addView(label("Kategori"), lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));
        final Spinner sp = new Spinner(this);
        final ArrayList<String> names = new ArrayList<>();
        for (int i = 0; i < categories.length(); i++) {
            JSONObject category = categories.optJSONObject(i);
            if (category != null) names.add(category.optString("nama"));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(col(R.color.text_primary));
                view.setTextSize(14f);
                view.setTypeface(Ui.body(this.getContext()));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(col(R.color.text_primary));
                view.setTextSize(14f);
                view.setBackgroundColor(col(R.color.surface_elevated));
                view.setPadding(dp(16), dp(14), dp(16), dp(14));
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(adapter);
        sp.setBackground(ripple(col(R.color.surface_elevated), 12,
                col(R.color.border_input)));
        sp.setPadding(dp(10), 0, dp(10), 0);
        sp.setPopupBackgroundDrawable(bg(col(R.color.surface_elevated), 12,
                col(R.color.divider), 1));
        content.addView(sp, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(52), 8, 0));

        // Judul
        content.addView(label("Judul (5–150 karakter)"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etJudul = input("Ringkasan singkat temuan", false);
        content.addView(etJudul, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        // Deskripsi
        content.addView(label("Deskripsi (minimal 20 karakter)"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etDesc = input(
                "Jelaskan temuan, lokasi, langkah singkat, dan dampaknya", true);
        content.addView(etDesc, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(132), 8, 0));

        // Tanggal
        content.addView(label("Tanggal kejadian"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final String[] date = {""};
        final LinearLayout dateField = row();
        dateField.setPadding(dp(14), 0, dp(14), 0);
        dateField.setBackground(ripple(col(R.color.surface_elevated), 12,
                col(R.color.border_input)));
        dateField.setClickable(true);
        dateField.addView(Ui.icon(this, R.drawable.ic_calendar,
                col(R.color.text_muted), 18));
        final TextView tvDate = text("Pilih tanggal", 14f,
                col(R.color.text_hint), false);
        dateField.addView(tvDate, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0));
        dateField.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dlg = new DatePickerDialog(this, (view, y, m, d) -> {
                date[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                tvDate.setText(date[0]);
                tvDate.setTextColor(col(R.color.text_primary));
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH));
            dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
            dlg.show();
        });
        content.addView(dateField, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        // URL
        content.addView(label("URL terkait (opsional)"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final EditText etUrl = input("https://...", false);
        etUrl.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_URI);
        content.addView(etUrl, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 8, 0));

        // Keparahan
        content.addView(label("Tingkat keparahan"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        final String[] sev = {""};
        final String[] sevKeys = {"rendah", "sedang", "tinggi"};
        final int[] sevColors = {
                col(R.color.status_success_text),
                col(R.color.status_warning_text),
                col(R.color.status_error_text)
        };
        final ArrayList<LinearLayout> sevViews = new ArrayList<>();
        LinearLayout sevRow = row();
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout option = new LinearLayout(this);
            option.setOrientation(LinearLayout.VERTICAL);
            option.setGravity(Gravity.CENTER);
            option.setPadding(dp(8), dp(12), dp(8), dp(12));
            option.setBackground(ripple(col(R.color.surface_elevated), 12,
                    col(R.color.divider)));
            option.setClickable(true);
            option.addView(text(sevKeys[i].substring(0, 1).toUpperCase(Locale.US)
                            + sevKeys[i].substring(1), 13f, sevColors[i], true));
            option.addView(text(sevKeys[i].equals("rendah") ? "Dampak kecil"
                            : sevKeys[i].equals("sedang") ? "Perlu perhatian"
                            : "Mendesak", 10f,
                            col(R.color.text_muted), false),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
            sevViews.add(option);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) params.leftMargin = dp(8);
            sevRow.addView(option, params);
            option.setOnClickListener(v -> {
                sev[0] = sevKeys[idx];
                for (int k = 0; k < sevViews.size(); k++) {
                    boolean on = k == idx;
                    sevViews.get(k).setBackground(on
                            ? ripple(Color.argb(30, Color.red(sevColors[k]),
                            Color.green(sevColors[k]), Color.blue(sevColors[k])), 12,
                            sevColors[k])
                            : ripple(col(R.color.surface_elevated), 12,
                            col(R.color.divider)));
                }
            });
        }
        content.addView(sevRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        MaterialButton submit = primary("Kirim laporan");
        content.addView(submit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 26, 0));

        submit.setOnClickListener(v -> {
            String judul = etJudul.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();
            String url = etUrl.getText().toString().trim();

            String problem = null;
            if (judul.length() < 5 || judul.length() > 150) {
                problem = "Judul harus 5–150 karakter.";
            } else if (desc.length() < 20) {
                problem = "Deskripsi minimal 20 karakter.";
            } else if (date[0].isEmpty()) {
                problem = "Pilih tanggal kejadian.";
            } else if (sev[0].isEmpty()) {
                problem = "Pilih tingkat keparahan.";
            } else if (!url.isEmpty() && !url.startsWith("http://")
                    && !url.startsWith("https://")) {
                problem = "URL harus diawali http:// atau https://";
            }

            if (problem != null) {
                Toast.makeText(this, problem, Toast.LENGTH_LONG).show();
                return;
            }

            final JSONObject body = new JSONObject();
            try {
                body.put("category_id",
                        categories.optJSONObject(sp.getSelectedItemPosition())
                                .optInt("id"));
                body.put("judul", judul);
                body.put("deskripsi", desc);
                body.put("tanggal_kejadian", date[0]);
                body.put("tingkat_keparahan", sev[0]);
                if (!url.isEmpty()) body.put("url_terkait", url);
            } catch (Exception ex) {
                return;
            }

            submit.setEnabled(false);
            submit.setText("Mengirim...");

            new Thread(() -> {
                JSONObject res = null;
                String err = null;
                try {
                    res = call("POST", "reports", body.toString());
                } catch (Exception ex) {
                    err = "Koneksi gagal: " + ex.getMessage();
                }
                final JSONObject r = res;
                final String e = err;

                runOnUiThread(() -> {
                    submit.setEnabled(true);
                    submit.setText("Kirim laporan");

                    if (e != null) {
                        Toast.makeText(this, e, Toast.LENGTH_LONG).show();
                        return;
                    }

                    int code = r.optInt("_code");
                    if (code == 200 || code == 201) {
                        JSONObject d = r.optJSONObject("data");
                        String kode = d == null ? "" : (d.optJSONObject("laporan") != null
                                ? str(d.optJSONObject("laporan"), "kode_laporan")
                                : str(d, "kode_laporan"));
                        renderSuccess(kode);
                    } else {
                        String msg = r.optString("message", "");
                        JSONObject errs = r.optJSONObject("errors");
                        if (errs == null) errs = r.optJSONObject("messages");
                        if (errs != null && errs.keys().hasNext()) {
                            msg = errs.optString(errs.keys().next(), msg);
                        }
                        Toast.makeText(this, msg.isEmpty()
                                ? "Gagal mengirim laporan." : msg,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }).start();
        });
    }

    private void renderSuccess(String kode) {
        header("Laporan Terkirim", null, this::loadList);

        LinearLayout hero = card();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(22), dp(28), dp(22), dp(26));

        hero.addView(iconTile(R.drawable.ic_check_circle,
                col(R.color.status_success_text), 64));

        hero.addView(title("Laporan berhasil dikirim", 19), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        if (!kode.isEmpty()) {
            hero.addView(text("KODE LAPORAN", 10f,
                            col(R.color.text_muted), true),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
            TextView code = Ui.monoText(this, kode, 20,
                    col(R.color.brand_cyan));
            code.setTextIsSelectable(true);
            code.setTypeface(Typeface.create(Ui.mono(this), Typeface.BOLD));
            hero.addView(code, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
        }

        TextView note = body("Simpan kode ini. Tim CSIRT akan memeriksa laporanmu, dan statusnya dapat dipantau di riwayat.",
                12, col(R.color.text_muted));
        note.setGravity(Gravity.CENTER);
        hero.addView(note, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        MaterialButton back = primary("Lihat riwayat laporan");
        back.setOnClickListener(v -> loadList());
        content.addView(back, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22, 0));

        MaterialButton another = secondary("Buat laporan lain");
        another.setOnClickListener(v -> renderForm());
        content.addView(another, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
    }

    // =========================
    // 3. DETAIL
    // =========================

    private void loadDetail(final int id) {
        showLoading("Detail Laporan");

        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call("GET", "reports/" + id, null);
            } catch (Exception e) {
                err = "Koneksi gagal: " + e.getMessage();
            }
            final JSONObject r = res;
            final String e = err;

            runOnUiThread(() -> {
                if (e != null) { showError("Detail Laporan", e); return; }
                JSONObject d = r.optJSONObject("data");
                if (r.optInt("_code") == 200 && d != null
                        && d.optJSONObject("laporan") != null) {
                    renderDetail(d);
                } else {
                    showError("Detail Laporan",
                            r.optString("message", "Gagal memuat detail."));
                }
            });
        }).start();
    }

    private void renderDetail(JSONObject d) {
        JSONObject l = d.optJSONObject("laporan");
        header("Detail Laporan", str(l, "kode_laporan"), this::loadList);

        String status = normalizeStatus(str(l, "status"));
        content.addView(pill(statusLabel(status), statusColor(status)), lp(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        content.addView(title(str(l, "judul"), 21), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        LinearLayout info = card();
        addInfoRow(info, "Kategori", str(l, "kategori"));
        addInfoRow(info, "Tanggal kejadian", str(l, "tanggal_kejadian"));
        addInfoRow(info, "Keparahan", str(l, "tingkat_keparahan"),
                severityColor(str(l, "tingkat_keparahan")));
        if (!str(l, "url_terkait").isEmpty()) {
            addInfoRow(info, "URL terkait", str(l, "url_terkait"));
        }
        content.addView(info, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        content.addView(section("Deskripsi"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));
        LinearLayout description = card();
        description.addView(body(str(l, "deskripsi"), 14,
                col(R.color.text_secondary)));
        content.addView(description, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        JSONArray history = d.optJSONArray("riwayat_status");
        if (history != null && history.length() > 0) {
            content.addView(section("Riwayat status"), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

            LinearLayout timeline = card();
            int shown = 0;
            for (int i = history.length() - 1; i >= 0; i--) {
                JSONObject h = history.optJSONObject(i);
                if (h == null) continue;

                String newStatus = str(h, "status_baru");
                LinearLayout item = row();
                item.setGravity(Gravity.TOP);

                View dot = new View(this);
                dot.setBackground(bg(statusColor(newStatus), 50));
                item.addView(dot, new LinearLayout.LayoutParams(dp(10), dp(10)));

                LinearLayout column = new LinearLayout(this);
                column.setOrientation(LinearLayout.VERTICAL);
                column.addView(text(statusLabel(newStatus), 12f,
                        statusColor(newStatus), true));
                column.addView(text(str(h, "changed_at"), 11f,
                                col(R.color.text_muted), false),
                        lp(ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 3, 0));
                if (!str(h, "catatan").isEmpty()) {
                    column.addView(body(str(h, "catatan"), 13,
                                    col(R.color.text_secondary)),
                            lp(ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));
                }

                item.addView(column, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

                timeline.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        shown == 0 ? 0 : 16, 0));
                shown++;
            }
            content.addView(timeline, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        }
    }

    private void addInfoRow(LinearLayout host, String label, String value) {
        addInfoRow(host, label, value, col(R.color.text_primary));
    }

    private void addInfoRow(LinearLayout host, String label, String value, int valueColor) {
        if (value == null || value.isEmpty()) return;
        LinearLayout item = row();
        item.addView(text(label, 12f, col(R.color.text_muted), false),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView valueView = text(value, 13f, valueColor, true);
        valueView.setGravity(Gravity.END);
        valueView.setMaxLines(2);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        item.addView(valueView, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

        host.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                host.getChildCount() == 0 ? 0 : 12, 0));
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

            JSONObject o = new JSONObject(sb.length() == 0 ? "{}" : sb.toString());
            o.put("_code", code);
            return o;
        } finally {
            c.disconnect();
        }
    }

    // =========================
    // HELPERS
    // =========================

    private EditText input(String hint, boolean multi) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setHintTextColor(col(R.color.text_hint));
        input.setTextColor(col(R.color.text_primary));
        input.setTextSize(14f);
        input.setBackgroundResource(R.drawable.bg_field_input);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        if (multi) {
            input.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            input.setGravity(Gravity.TOP | Gravity.START);
            input.setMinLines(4);
        } else {
            input.setSingleLine(true);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setGravity(Gravity.CENTER_VERTICAL);
        }
        return input;
    }
}
