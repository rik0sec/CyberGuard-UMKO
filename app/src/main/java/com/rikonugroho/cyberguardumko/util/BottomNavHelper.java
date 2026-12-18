package com.rikonugroho.cyberguardumko.util;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import androidx.core.app.ActivityOptionsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.rikonugroho.cyberguardumko.DashboardActivity;
import com.rikonugroho.cyberguardumko.LabActivity;
import com.rikonugroho.cyberguardumko.ModulesActivity;
import com.rikonugroho.cyberguardumko.R;
import com.rikonugroho.cyberguardumko.ProfileActivity;
import com.rikonugroho.cyberguardumko.TipsActivity;

/** Satu tempat untuk mengatur navigasi bawah di semua halaman utama. */
public final class BottomNavHelper {

    private BottomNavHelper() {
    }

    public static void setup(Activity activity, int selectedItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNav);
        if (nav == null) return;

        if (selectedItemId != 0) {
            nav.setSelectedItemId(selectedItemId);
        }
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedItemId) return true;

            Class<?> target = null;
            if (id == R.id.nav_home) target = DashboardActivity.class;
            else if (id == R.id.nav_modules) target = ModulesActivity.class;
            else if (id == R.id.nav_lab) target = LabActivity.class;
            else if (id == R.id.nav_tips) target = TipsActivity.class;
            else if (id == R.id.nav_profile) target = ProfileActivity.class;

            if (target == null) {
                Toast.makeText(activity, "Halaman ini sedang dikembangkan.",
                        Toast.LENGTH_SHORT).show();
                return false;
            }

            Intent intent = new Intent(activity, target);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);

            // ActivityOptions ikut dibawa saat activity lama di-reorder ke depan;
            // overridePendingTransition() tidak selalu dipakai pada kasus itu.
            activity.startActivity(intent, ActivityOptionsCompat.makeCustomAnimation(
                    activity, R.anim.fade_in, R.anim.fade_out).toBundle());
            return false;
        });
    }
}
