package com.rikonugroho.cyberguardumko;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.rikonugroho.cyberguardumko.data.SecurityTipsData;
import com.rikonugroho.cyberguardumko.ui.CgActivity;
import com.rikonugroho.cyberguardumko.ui.Ui;

public class TipsDetailActivity extends CgActivity {

    public static final String EXTRA_TIP_ID = "tip_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scaffold(false, null);

        String tipId = getIntent() == null
                ? null : getIntent().getStringExtra(EXTRA_TIP_ID);
        SecurityTipsData.Tip tip = SecurityTipsData.tip(tipId);
        if (tip == null) {
            Toast.makeText(this, "Tips tidak ditemukan.",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        buildDetail(tip);
    }

    private void buildDetail(SecurityTipsData.Tip tip) {
        SecurityTipsData.Category category =
                SecurityTipsData.category(tip.categoryId);

        content.addView(backLink("Kembali ke Tips Keamanan", this::finish));

        LinearLayout meta = row();
        meta.addView(pill(category == null ? "Tips" : category.title,
                col(R.color.brand_cyan)));
        TextView readTime = text(tip.readTime, 12f,
                col(R.color.text_muted), false);
        readTime.setPadding(dp(10), 0, 0, 0);
        meta.addView(readTime);
        content.addView(meta, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));

        content.addView(title(tip.title, 24), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12, 0));
        content.addView(body(tip.summary, 14, col(R.color.text_secondary)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 10, 0));

        View line = divider();
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lineParams.topMargin = dp(22);
        lineParams.bottomMargin = dp(20);
        content.addView(line, lineParams);

        for (String paragraph : tip.paragraphs) {
            content.addView(body(paragraph, 14, col(R.color.text_secondary)),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14));
        }

        LinearLayout checklist = softCard();
        checklist.setPadding(dp(16), dp(16), dp(16), dp(16));
        checklist.addView(section("Poin penting"), lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12));

        for (String item : tip.checklist) {
            LinearLayout itemRow = row();
            itemRow.setGravity(Gravity.TOP);
            ImageView check = Ui.icon(this, R.drawable.ic_check_circle,
                    col(R.color.brand_cyan), 18);
            itemRow.addView(check);

            TextView itemText = body(item, 13f,
                    col(R.color.text_secondary));
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            textParams.setMarginStart(dp(10));
            itemRow.addView(itemText, textParams);

            checklist.addView(itemRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10));
        }
        content.addView(checklist, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0));

        content.addView(body("Tips ini adalah panduan umum. Terapkan hanya pada perangkat dan akun yang menjadi tanggung jawabmu, dan ikuti kebijakan keamanan kampus.",
                        11, col(R.color.text_muted)),
                lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 18, 0));
    }
}
