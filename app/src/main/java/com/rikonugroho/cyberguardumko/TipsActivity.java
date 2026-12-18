package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.rikonugroho.cyberguardumko.data.SecurityTipsData;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;
import com.rikonugroho.cyberguardumko.util.BottomNavHelper;

import java.util.List;

public class TipsActivity extends CgActivity {

    private LinearLayout categoryChips;
    private LinearLayout tipsList;
    private String selectedCategory = SecurityTipsData.CATEGORY_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(true, null);
        BottomNavHelper.setup(this, R.id.nav_tips);
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, R.id.nav_tips);
    }

    private void buildScreen() {
        content.addView(section("Pusat Edukasi"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        content.addView(title("Tips Keamanan Siber", 26), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));
        content.addView(body("Panduan singkat dan praktis untuk menjaga akun, perangkat, dan aktivitas digitalmu tetap aman.",
                        13, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        LinearLayout hero = softCard();
        hero.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout heroRow = row();
        heroRow.addView(iconTile(R.drawable.ic_lightbulb,
                col(R.color.brand_cyan), 46));
        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        heroText.addView(text(SecurityTipsData.tips().size() + " tips praktis",
                14f, col(R.color.text_primary), true));
        heroText.addView(body(SecurityTipsData.categories().size()
                        + " kategori: akun, web, perangkat, dan jaringan.",
                12, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
        heroRow.addView(heroText, weight(12));
        hero.addView(heroRow);
        content.addView(hero, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        content.addView(section("Kategori"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 24, 0));

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setOverScrollMode(HorizontalScrollView.OVER_SCROLL_NEVER);
        categoryChips = new LinearLayout(this);
        categoryChips.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(categoryChips);
        content.addView(chipScroll, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));

        tipsList = new LinearLayout(this);
        tipsList.setOrientation(LinearLayout.VERTICAL);
        content.addView(tipsList, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        buildChips();
        renderTips();
    }

    private void buildChips() {
        categoryChips.removeAllViews();
        addChip("Semua", SecurityTipsData.CATEGORY_ALL);
        for (SecurityTipsData.Category category : SecurityTipsData.categories()) {
            addChip(category.title, category.id);
        }
    }

    private void addChip(String label, String categoryId) {
        boolean selected = selectedCategory.equals(categoryId);
        TextView chip = chip(label, selected, v -> {
            if (selectedCategory.equals(categoryId)) return;
            selectedCategory = categoryId;
            buildChips();
            renderTips();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(dp(8));
        categoryChips.addView(chip, params);
    }

    private void renderTips() {
        tipsList.removeAllViews();

        SecurityTipsData.Category activeCategory =
                SecurityTipsData.category(selectedCategory);
        if (activeCategory != null) {
            LinearLayout info = softCard();
            info.setPadding(dp(16), dp(14), dp(16), dp(14));
            LinearLayout infoRow = row();
            infoRow.addView(iconTile(activeCategory.iconRes,
                    col(R.color.brand_cyan), 38));
            LinearLayout infoText = new LinearLayout(this);
            infoText.setOrientation(LinearLayout.VERTICAL);
            infoText.addView(text(activeCategory.title, 14f,
                    col(R.color.text_primary), true));
            infoText.addView(body(activeCategory.description, 12,
                            col(R.color.text_muted)),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 4, 0));
            infoRow.addView(infoText, weight(12));
            info.addView(infoRow);
            tipsList.addView(info, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14));
        }

        List<SecurityTipsData.Tip> tips =
                SecurityTipsData.tipsFor(selectedCategory);
        String label = activeCategory == null
                ? "Semua tips" : activeCategory.title;
        tipsList.addView(section(tips.size() + " tips · " + label), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10));

        for (SecurityTipsData.Tip tip : tips) {
            tipsList.addView(tipCard(tip), lp(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12));
        }
    }

    private LinearLayout tipCard(SecurityTipsData.Tip tip) {
        SecurityTipsData.Category category =
                SecurityTipsData.category(tip.categoryId);
        int iconRes = category == null
                ? R.drawable.ic_lightbulb : category.iconRes;

        LinearLayout card = card();
        card.setClickable(true);
        card.setOnClickListener(v -> openTip(tip));

        LinearLayout row = row();
        row.setGravity(Gravity.TOP);
        row.addView(iconTile(iconRes, col(R.color.brand_cyan), 42));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);

        LinearLayout meta = row();
        meta.addView(pill(category == null ? "Tips" : category.title,
                col(R.color.brand_cyan)));
        TextView readTime = text(tip.readTime, 11f,
                col(R.color.text_muted), false);
        readTime.setPadding(dp(10), 0, 0, 0);
        meta.addView(readTime);
        info.addView(meta);

        info.addView(text(tip.title, 16f,
                        col(R.color.text_primary), true),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));
        info.addView(body(tip.summary, 12.5f,
                        col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0));

        row.addView(info, weight(12));

        ImageView chevron = Ui.icon(this, R.drawable.ic_chevron_right,
                col(R.color.brand_cyan), 20);
        LinearLayout.LayoutParams chevronParams = new LinearLayout.LayoutParams(
                dp(20), dp(20));
        chevronParams.setMarginStart(dp(8));
        row.addView(chevron, chevronParams);

        card.addView(row);
        return card;
    }

    private void openTip(SecurityTipsData.Tip tip) {
        Intent intent = new Intent(this, TipsDetailActivity.class);
        intent.putExtra(TipsDetailActivity.EXTRA_TIP_ID, tip.id);
        startActivity(intent);
    }
}
