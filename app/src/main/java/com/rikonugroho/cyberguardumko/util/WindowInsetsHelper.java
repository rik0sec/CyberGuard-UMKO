package com.rikonugroho.cyberguardumko.util;

import android.view.View;

import com.rikonugroho.cyberguardumko.ui.Ui;

/** Memberi jarak aman agar konten tidak tertutup status bar / navigation bar. */
public final class WindowInsetsHelper {

    private WindowInsetsHelper() {
    }

    public static void applySystemBars(View view, boolean applyTop, boolean applyBottom) {
        Ui.applyInsets(view, applyTop, applyBottom);
    }
}
