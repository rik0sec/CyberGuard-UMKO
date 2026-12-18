package com.rikonugroho.cyberguardumko.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;

import com.rikonugroho.cyberguardumko.R;

/** Cincin progres dengan angka dan keterangan di tengah. */
public class ProgressRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint captionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ringBounds = new RectF();

    private float progress = 0f;
    private String value = "0%";
    private String caption = "";
    private int trackColor = Color.TRANSPARENT;
    private int progressColor = Color.TRANSPARENT;
    private int valueColor = Color.TRANSPARENT;
    private int captionColor = Color.TRANSPARENT;
    private float strokeWidth = 8f;

    public ProgressRingView(Context context) {
        this(context, null);
    }

    public ProgressRingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        strokeWidth = Ui.dp(getContext(), 8);
        trackColor = Ui.color(getContext(), R.color.surface_high);
        progressColor = Ui.color(getContext(), R.color.brand_cyan);
        valueColor = Ui.color(getContext(), R.color.text_primary);
        captionColor = Ui.color(getContext(), R.color.text_muted);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 26, getResources().getDisplayMetrics()));
        valuePaint.setTypeface(Ui.display(getContext()));

        captionPaint.setTextAlign(Paint.Align.CENTER);
        captionPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 9, getResources().getDisplayMetrics()));
        captionPaint.setTypeface(Ui.bodySemi(getContext()));
        captionPaint.setLetterSpacing(0.08f);
    }

    public void setProgress(float value) {
        this.progress = Math.max(0f, Math.min(1f, value));
        invalidate();
    }

    public void setValue(String value) {
        this.value = value == null ? "" : value;
        invalidate();
    }

    public void setCaption(String caption) {
        this.caption = caption == null ? "" : caption;
        invalidate();
    }

    public void setColors(int trackColor, int progressColor, int valueColor, int captionColor) {
        this.trackColor = trackColor;
        this.progressColor = progressColor;
        this.valueColor = valueColor;
        this.captionColor = captionColor;
        invalidate();
    }

    public void setTypeface(Typeface typeface) {
        valuePaint.setTypeface(typeface);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float size = Math.min(getWidth(), getHeight());
        float inset = strokeWidth / 2f + Ui.dp(getContext(), 2);
        float left = (getWidth() - size) / 2f + inset;
        float top = (getHeight() - size) / 2f + inset;
        ringBounds.set(left, top, left + size - inset * 2, top + size - inset * 2);

        trackPaint.setColor(trackColor);
        canvas.drawArc(ringBounds, -90f, 360f, false, trackPaint);

        progressPaint.setColor(progressColor);
        canvas.drawArc(ringBounds, -90f, 360f * progress, false, progressPaint);

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;

        valuePaint.setColor(valueColor);
        float valueOffset = caption.isEmpty() ? 0f : -Ui.dp(getContext(), 4);
        canvas.drawText(value, centerX, centerY + valueOffset, valuePaint);

        if (!caption.isEmpty()) {
            captionPaint.setColor(captionColor);
            canvas.drawText(caption, centerX,
                    centerY + valuePaint.getTextSize() * 0.62f + Ui.dp(getContext(), 6),
                    captionPaint);
        }
    }
}
