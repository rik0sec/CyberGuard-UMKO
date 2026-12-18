package com.rikonugroho.cyberguardumko.ui;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.R;

/**
 * Basis semua layar: menyiapkan scaffold edge-to-edge (app bar, scroll, bottom
 * navigation) dan meneruskan helper design system ke subclass.
 */
public abstract class CgActivity extends AppCompatActivity {

    protected LinearLayout root;
    protected LinearLayout content;
    protected ScrollView scroll;
    protected View bottomNavView;
    protected TextView appBarTitleView;

    /**
     * Bottom navigation memakai FLAG_ACTIVITY_REORDER_TO_FRONT. Saat tab lama
     * dibawa ke depan, onNewIntent() dipanggil sebelum onResume(). Kita tandai
     * ini supaya onResume() tidak memuat ulang konten dan menghilangkan state.
     */
    private boolean reorderedToFront = false;

    // =========================
    // HELPER DESIGN SYSTEM
    // =========================

    protected int dp(float value) {
        return Ui.dp(this, value);
    }

    protected int col(@ColorRes int resource) {
        return Ui.color(this, resource);
    }

    protected TextView text(String value, float sizeSp, @ColorInt int textColor, boolean bold) {
        return Ui.text(this, value, sizeSp, textColor, bold);
    }

    protected TextView title(String value, float sizeSp) {
        return Ui.title(this, value, sizeSp, col(R.color.text_primary));
    }

    protected TextView body(String value, float sizeSp, @ColorInt int textColor) {
        return Ui.bodyText(this, value, sizeSp, textColor);
    }

    protected TextView section(String label) {
        return Ui.section(this, label);
    }

    protected TextView label(String label) {
        return Ui.label(this, label);
    }

    protected LinearLayout card() {
        return Ui.card(this);
    }

    protected LinearLayout softCard() {
        return Ui.softCard(this);
    }

    protected LinearLayout row() {
        return Ui.row(this);
    }

    protected LinearLayout.LayoutParams lp(int width, int height, int top, int bottom) {
        return Ui.lp(width, height, dp(top), dp(bottom));
    }

    protected LinearLayout.LayoutParams lp(int width, int height, int top, int bottom,
                                           int start, int end) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        params.setMarginStart(dp(start));
        params.setMarginEnd(dp(end));
        return params;
    }

    protected LinearLayout.LayoutParams weight(int startMarginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.setMarginStart(dp(startMarginDp));
        return params;
    }

    protected GradientDrawable bg(@ColorInt int fill, float radiusDp) {
        return Ui.bg(this, fill, radiusDp);
    }

    protected GradientDrawable bg(@ColorInt int fill, float radiusDp,
                                  @ColorInt int strokeColor, float strokeDp) {
        return Ui.bg(this, fill, radiusDp, strokeColor, strokeDp);
    }

    protected Drawable ripple(@ColorInt int fill, float radiusDp, @ColorInt int strokeColor) {
        return Ui.ripple(this, fill, radiusDp, strokeColor);
    }

    protected MaterialButton primary(String label) {
        return Ui.primaryButton(this, label);
    }

    protected MaterialButton secondary(String label) {
        return Ui.secondaryButton(this, label);
    }

    protected MaterialButton ghost(String label) {
        return Ui.ghostButton(this, label);
    }

    protected MaterialButton danger(String label) {
        return Ui.dangerButton(this, label);
    }

    protected TextView pill(String text, @ColorInt int accent) {
        return Ui.pill(this, text, accent);
    }

    protected TextView chip(String text, boolean selected, View.OnClickListener onClick) {
        return Ui.chip(this, text, selected, onClick);
    }

    protected LinearLayout iconTile(@DrawableRes int icon, @ColorInt int accent, float sizeDp) {
        return Ui.iconTile(this, icon, accent, sizeDp);
    }

    protected ImageView brandMark(float sizeDp) {
        return Ui.brandMark(this, sizeDp);
    }

    protected View divider() {
        return Ui.divider(this);
    }

    protected View spacer(float heightDp) {
        return Ui.spacer(this, heightDp);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        reorderedToFront = true;
    }

    /** Tab yang baru dibawa ke depan tidak perlu reload; data dan scroll tetap terjaga. */
    protected boolean shouldReloadOnResume() {
        if (!reorderedToFront) return true;
        reorderedToFront = false;
        return false;
    }

    // =========================
    // SCAFFOLD
    // =========================

    /**
     * @param withBottomNav tampilkan bottom navigation (layar utama)
     * @param appBarTitle   judul app bar tetap; null berarti header ikut scroll
     */
    protected void scaffold(boolean withBottomNav, String appBarTitle) {
        scaffold(withBottomNav, appBarTitle, appBarTitle == null ? null : this::finish);
    }

    protected void scaffold(boolean withBottomNav, String appBarTitle, Runnable onBack) {
        Ui.edgeToEdge(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(col(R.color.surface_base));

        if (appBarTitle != null) {
            LinearLayout bar = Ui.appBar(this, appBarTitle, onBack);
            appBarTitleView = (TextView) bar.getTag();
            root.addView(bar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(28));

        scroll = Ui.scroll(this, content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (withBottomNav) {
            bottomNavView = getLayoutInflater().inflate(R.layout.view_bottom_nav, root, false);
            root.addView(bottomNavView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            Ui.applyInsets(bottomNavView, false, true);
        }

        setContentView(root);

        // App bar sudah menangani status bar; scroll hanya perlu inset bawah
        // jika tidak ada bottom navigation.
        Ui.applyInsets(scroll, appBarTitle == null, !withBottomNav);
    }

    protected void setAppBarTitle(String title) {
        if (appBarTitleView != null) appBarTitleView.setText(title);
    }

    /** Bar aksi lengket di atas navigation bar. */
    protected LinearLayout addBottomBar() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(col(R.color.surface_elevated));
        wrap.addView(divider());

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(20), dp(10), dp(20), dp(10));
        wrap.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int index = root.indexOfChild(scroll) + 1;
        root.addView(wrap, index, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (bottomNavView == null) {
            Ui.applyInsets(wrap, false, true);
        }
        return bar;
    }

    /** Tombol kembali berbentuk teks, dipakai di dalam konten. */
    protected LinearLayout backLink(String label, Runnable action) {
        LinearLayout link = row();
        link.setPadding(0, dp(8), 0, dp(8));
        link.addView(Ui.icon(this, R.drawable.ic_back, col(R.color.brand_cyan), 18));

        TextView view = text(label, 13f, col(R.color.brand_cyan), true);
        view.setPadding(dp(8), 0, 0, 0);
        link.addView(view);
        link.setOnClickListener(v -> action.run());
        return link;
    }
}
