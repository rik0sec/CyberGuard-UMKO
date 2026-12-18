package com.rikonugroho.cyberguardumko.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.FontRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.R;

import java.util.Locale;

/**
 * Design system CyberGuard UMKO.
 *
 * Satu sumber untuk warna, tipografi, jarak, kartu, badge, tombol, dan inset
 * sistem. Semua layar memakai helper ini supaya bahasa visualnya konsisten dan
 * tidak ada lagi styling yang ditulis ulang di tiap Activity.
 */
public final class Ui {

    private static final SparseArray<Typeface> FONT_CACHE = new SparseArray<>();

    private Ui() {
    }

    // =========================
    // SATUAN & WARNA
    // =========================

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    @ColorInt
    public static int color(Context context, @ColorRes int resource) {
        return ContextCompat.getColor(context, resource);
    }

    // =========================
    // TIPOGRAFI
    // =========================

    public static Typeface font(Context context, @FontRes int resource) {
        Typeface cached = FONT_CACHE.get(resource);
        if (cached != null) return cached;

        Typeface loaded = ResourcesCompat.getFont(context, resource);
        if (loaded == null) loaded = Typeface.DEFAULT;
        FONT_CACHE.put(resource, loaded);
        return loaded;
    }

    public static Typeface display(Context context) {
        return font(context, R.font.plus_jakarta_sans_bold);
    }

    public static Typeface displaySemi(Context context) {
        return font(context, R.font.plus_jakarta_sans_semibold);
    }

    public static Typeface body(Context context) {
        return font(context, R.font.inter_regular);
    }

    public static Typeface bodyMedium(Context context) {
        return font(context, R.font.inter_medium);
    }

    public static Typeface bodySemi(Context context) {
        return font(context, R.font.inter_semibold);
    }

    public static Typeface mono(Context context) {
        return font(context, R.font.jetbrains_mono_regular);
    }

    /** Teks dasar. Bold kecil memakai Inter SemiBold, bold besar memakai Plus Jakarta Sans. */
    public static TextView text(Context context, CharSequence value, float sizeSp,
                                @ColorInt int textColor, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(textColor);
        view.setTypeface(bold
                ? (sizeSp >= 16f ? displaySemi(context) : bodySemi(context))
                : body(context));
        view.setIncludeFontPadding(false);
        return view;
    }

    public static TextView title(Context context, CharSequence value, float sizeSp,
                                 @ColorInt int textColor) {
        TextView view = text(context, value, sizeSp, textColor, true);
        view.setTypeface(sizeSp >= 24f ? display(context) : displaySemi(context));
        view.setLineSpacing(dp(context, 2), 1f);
        return view;
    }

    public static TextView bodyText(Context context, CharSequence value, float sizeSp,
                                    @ColorInt int textColor) {
        TextView view = text(context, value, sizeSp, textColor, false);
        view.setLineSpacing(dp(context, 4), 1f);
        return view;
    }

    public static TextView monoText(Context context, CharSequence value, float sizeSp,
                                    @ColorInt int textColor) {
        TextView view = text(context, value, sizeSp, textColor, false);
        view.setTypeface(mono(context));
        view.setLineSpacing(dp(context, 3), 1f);
        return view;
    }

    /** Label kecil di atas section, mis. "AKTIVITAS TERBARU". */
    public static TextView section(Context context, String label) {
        TextView view = text(context, label.toUpperCase(Locale.US), 11f,
                color(context, R.color.text_muted), true);
        view.setTypeface(bodySemi(context));
        view.setLetterSpacing(0.09f);
        return view;
    }

    /** Label form, mis. "NAMA LENGKAP". */
    public static TextView label(Context context, String label) {
        TextView view = text(context, label.toUpperCase(Locale.US), 11f,
                color(context, R.color.text_muted), true);
        view.setTypeface(bodySemi(context));
        view.setLetterSpacing(0.05f);
        return view;
    }

    // =========================
    // BENTUK & KARTU
    // =========================

    public static GradientDrawable bg(Context context, @ColorInt int fill, float radiusDp) {
        return bg(context, fill, radiusDp, Color.TRANSPARENT, 0);
    }

    public static GradientDrawable bg(Context context, @ColorInt int fill, float radiusDp,
                                      @ColorInt int strokeColor, float strokeDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        if (strokeDp > 0) drawable.setStroke(dp(context, strokeDp), strokeColor);
        return drawable;
    }

    public static Drawable ripple(Context context, @ColorInt int fill, float radiusDp,
                                  @ColorInt int strokeColor) {
        GradientDrawable content = bg(context, fill, radiusDp, strokeColor, 1);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(context, radiusDp));
        return new RippleDrawable(
                ColorStateList.valueOf(color(context, R.color.ripple_light)), content, mask);
    }

    public static LinearLayout card(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(context, 18), dp(context, 18), dp(context, 18), dp(context, 18));
        layout.setBackground(ripple(context,
                color(context, R.color.surface_elevated), 12,
                color(context, R.color.divider)));
        return layout;
    }

    public static LinearLayout softCard(Context context) {
        LinearLayout layout = card(context);
        layout.setBackground(ripple(context,
                color(context, R.color.surface_container), 12,
                color(context, R.color.border_subtle)));
        return layout;
    }

    public static LinearLayout row(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    public static View divider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(color(context, R.color.divider));
        view.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1)));
        return view;
    }

    public static View spacer(Context context, float heightDp) {
        View view = new View(context);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, heightDp)));
        return view;
    }

    public static LinearLayout.LayoutParams lp(int width, int height,
                                               int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.topMargin = top;
        params.bottomMargin = bottom;
        return params;
    }

    // =========================
    // BADGE / CHIP
    // =========================

    public static TextView pill(Context context, String text, @ColorInt int accent) {
        TextView view = text(context, text.toUpperCase(Locale.US), 10f, accent, true);
        view.setTypeface(bodySemi(context));
        view.setLetterSpacing(0.04f);
        view.setPadding(dp(context, 10), dp(context, 5), dp(context, 10), dp(context, 5));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.argb(30, Color.red(accent), Color.green(accent), Color.blue(accent)));
        shape.setCornerRadius(dp(context, 50));
        shape.setStroke(dp(context, 1), Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent)));
        view.setBackground(shape);
        return view;
    }

    public static TextView chip(Context context, String text, boolean selected,
                                View.OnClickListener onClick) {
        TextView view = text(context, text, 13f,
                selected ? color(context, R.color.brand_cyan) : color(context, R.color.text_muted),
                selected);
        view.setTypeface(selected ? bodySemi(context) : bodyMedium(context));
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(context, 16), dp(context, 10), dp(context, 16), dp(context, 10));
        view.setBackground(ripple(context,
                selected ? color(context, R.color.tint_cyan) : color(context, R.color.surface_elevated),
                50,
                selected ? color(context, R.color.border_cyan) : color(context, R.color.divider)));
        view.setOnClickListener(onClick);
        view.setClickable(onClick != null);
        return view;
    }

    // =========================
    // TOMBOL
    // =========================

    public static MaterialButton primaryButton(Context context, String label) {
        MaterialButton button = baseButton(context, label);
        button.setBackgroundTintList(ColorStateList.valueOf(color(context, R.color.brand_cyan)));
        button.setTextColor(color(context, R.color.text_on_accent));
        button.setRippleColor(ColorStateList.valueOf(0x33FFFFFF));
        return button;
    }

    public static MaterialButton secondaryButton(Context context, String label) {
        MaterialButton button = baseButton(context, label);
        button.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        button.setTextColor(color(context, R.color.brand_cyan));
        button.setStrokeColor(ColorStateList.valueOf(color(context, R.color.border_cyan)));
        button.setStrokeWidth(dp(context, 1));
        button.setRippleColor(ColorStateList.valueOf(color(context, R.color.tint_cyan)));
        return button;
    }

    public static MaterialButton dangerButton(Context context, String label) {
        MaterialButton button = baseButton(context, label);
        button.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        button.setTextColor(color(context, R.color.status_error_text));
        button.setStrokeColor(ColorStateList.valueOf(color(context, R.color.border_error)));
        button.setStrokeWidth(dp(context, 1));
        button.setRippleColor(ColorStateList.valueOf(color(context, R.color.tint_error)));
        return button;
    }

    public static MaterialButton ghostButton(Context context, String label) {
        MaterialButton button = baseButton(context, label);
        button.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        button.setTextColor(color(context, R.color.text_secondary));
        button.setRippleColor(ColorStateList.valueOf(color(context, R.color.ripple_light)));
        return button;
    }

    private static MaterialButton baseButton(Context context, String label) {
        MaterialButton button = new MaterialButton(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        button.setTypeface(bodySemi(context));
        button.setCornerRadius(dp(context, 10));
        button.setMinHeight(dp(context, 52));
        button.setMinimumHeight(dp(context, 52));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setElevation(0);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(context, 18), 0, dp(context, 18), 0);
        button.setStateListAnimator(null);
        button.setIconSize(dp(context, 18));
        button.setIconPadding(dp(context, 8));
        return button;
    }

    public static ImageButton iconButton(Context context, @DrawableRes int icon,
                                         String contentDescription,
                                         View.OnClickListener onClick) {
        ImageButton button = new ImageButton(context);
        button.setImageResource(icon);
        button.setContentDescription(contentDescription);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        button.setColorFilter(color(context, R.color.text_primary));
        button.setBackground(borderlessSelectable(context));
        button.setOnClickListener(onClick);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                dp(context, 48), dp(context, 48));
        button.setLayoutParams(params);
        return button;
    }

    public static ImageView icon(Context context, @DrawableRes int icon,
                                 @ColorInt int tint, float sizeDp) {
        ImageView view = new ImageView(context);
        view.setImageResource(icon);
        view.setColorFilter(tint);
        view.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                dp(context, sizeDp), dp(context, sizeDp)));
        return view;
    }

    /** Identitas CyberGuard UMKO. Tidak diberi tint agar hijau + putih tetap konsisten. */
    public static ImageView brandMark(Context context, float sizeDp) {
        ImageView view = new ImageView(context);
        view.setImageResource(R.drawable.ic_logo);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setContentDescription(context.getString(R.string.cd_logo));
        view.setLayoutParams(new LinearLayout.LayoutParams(
                dp(context, sizeDp), dp(context, sizeDp)));
        return view;
    }

    /** Ikon di dalam tile membulat, dipakai untuk kartu dan empty state. */
    public static LinearLayout iconTile(Context context, @DrawableRes int icon,
                                        @ColorInt int accent, float sizeDp) {
        LinearLayout tile = new LinearLayout(context);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(bg(context,
                Color.argb(26, Color.red(accent), Color.green(accent), Color.blue(accent)),
                10, Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent)), 1));
        tile.setLayoutParams(new LinearLayout.LayoutParams(
                dp(context, sizeDp), dp(context, sizeDp)));
        tile.addView(icon(context, icon, accent, sizeDp * 0.46f));
        return tile;
    }

    private static Drawable borderlessSelectable(Context context) {
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(
                android.R.attr.selectableItemBackgroundBorderless, value, true);
        return ContextCompat.getDrawable(context, value.resourceId);
    }

    // =========================
    // EMPTY / ERROR STATE
    // =========================

    public static LinearLayout emptyState(Context context, @DrawableRes int icon,
                                          String title, String message,
                                          String actionLabel, View.OnClickListener action) {
        LinearLayout box = card(context);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(context, 22), dp(context, 28), dp(context, 22), dp(context, 26));

        LinearLayout tile = new LinearLayout(context);
        tile.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color(context, R.color.surface_container));
        shape.setStroke(dp(context, 1), color(context, R.color.divider));
        tile.setBackground(shape);
        tile.addView(icon(context, icon, color(context, R.color.text_muted), 26));
        box.addView(tile, new LinearLayout.LayoutParams(dp(context, 64), dp(context, 64)));

        TextView titleView = text(context, title, 16f,
                color(context, R.color.text_primary), true);
        titleView.setGravity(Gravity.CENTER);
        box.addView(titleView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16, 0));

        if (message != null && !message.isEmpty()) {
            TextView messageView = bodyText(context, message, 13f,
                    color(context, R.color.text_muted));
            messageView.setGravity(Gravity.CENTER);
            box.addView(messageView, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        }

        if (action != null && actionLabel != null && !actionLabel.isEmpty()) {
            MaterialButton button = secondaryButton(context, actionLabel);
            button.setOnClickListener(action);
            box.addView(button, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
        }
        return box;
    }

    // =========================
    // INSET & SISTEM BAR
    // =========================

    public static void edgeToEdge(Activity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        activity.getWindow().setStatusBarColor(Color.TRANSPARENT);
        activity.getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.getWindow().setNavigationBarContrastEnforced(false);
        }

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);
    }

    public static void applyInsets(View view, boolean top, boolean bottom) {
        final int left = view.getPaddingLeft();
        final int topPadding = view.getPaddingTop();
        final int right = view.getPaddingRight();
        final int bottomPadding = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(
                    left,
                    topPadding + (top ? bars.top : 0),
                    right,
                    bottomPadding + (bottom ? bars.bottom : 0));
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }

    // =========================
    // APP BAR
    // =========================

    public static LinearLayout appBar(AppCompatActivity activity, String title,
                                      Runnable onBack) {
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(color(activity, R.color.surface_base));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(activity, 56));
        row.setPadding(dp(activity, 4), dp(activity, 6), dp(activity, 16), dp(activity, 6));

        if (onBack != null) {
            row.addView(iconButton(activity, R.drawable.ic_back, "Kembali", v -> onBack.run()));
        } else {
            View space = new View(activity);
            row.addView(space, new LinearLayout.LayoutParams(dp(activity, 16), 1));
        }

        TextView titleView = text(activity, title, 18f,
                color(activity, R.color.text_primary), true);
        titleView.setTypeface(displaySemi(activity));
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.leftMargin = dp(activity, 4);
        row.addView(titleView, titleParams);

        bar.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bar.addView(divider(activity));
        bar.setTag(titleView);
        applyInsets(bar, true, false);
        return bar;
    }

    // =========================
    // LAIN-LAIN
    // =========================

    public static String initials(String name) {
        if (name == null) return "?";
        String[] parts = name.trim().split("\\s+");
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.length && result.length() < 2; i++) {
            if (!parts[i].isEmpty()) {
                result.append(parts[i].substring(0, 1).toUpperCase(Locale.US));
            }
        }
        return result.length() == 0 ? "?" : result.toString();
    }

    public static void setMargins(View view, int left, int top, int right, int bottom) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
            margins.setMargins(left, top, right, bottom);
            view.setLayoutParams(margins);
        }
    }

    public static void hideKeyboard(Activity activity) {
        View view = activity.getCurrentFocus();
        if (view == null) return;
        android.view.inputmethod.InputMethodManager manager =
                (android.view.inputmethod.InputMethodManager)
                        activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) {
            manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    @NonNull
    public static ScrollView scroll(Context context, LinearLayout content) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }
}
