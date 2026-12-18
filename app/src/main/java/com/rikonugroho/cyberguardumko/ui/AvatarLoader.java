package com.rikonugroho.cyberguardumko.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;

import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.RelativeCornerSize;
import com.rikonugroho.cyberguardumko.R;
import com.rikonugroho.cyberguardumko.network.ApiConfig;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Memuat foto profil yang benar-benar ter-clipping lingkaran tanpa dependency baru. */
public final class AvatarLoader {

    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(
            (int) (Runtime.getRuntime().maxMemory() / 1024) / 8) {
        @Override
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getByteCount() / 1024;
        }
    };

    private AvatarLoader() {
    }

    /**
     * ShapeableImageView melakukan clipping kanvas ke bentuk lingkaran.
     * Bitmap yang diberikan sudah dipersegi dengan centerCrop sehingga tidak
     * ada distorsi, sudut persegi, atau padding yang menyisip.
     */
    public static void configure(ShapeableImageView view) {
        view.setPadding(0, 0, 0, 0);
        view.setStrokeWidth(0f);
        view.setScaleType(ShapeableImageView.ScaleType.CENTER_CROP);
        view.setShapeAppearanceModel(view.getShapeAppearanceModel().toBuilder()
                .setAllCornerSizes(new RelativeCornerSize(0.5f))
                .build());
    }

    public static void load(Context context, ShapeableImageView view, String photoPath,
                            String name, float sizeDp) {
        configure(view);

        final String url = resolve(photoPath);
        view.setTag(url);

        if (url == null || url.isEmpty()) {
            setBitmap(view, placeholder(context, name));
            return;
        }

        Bitmap cached = CACHE.get(url);
        if (cached != null) {
            setBitmap(view, cached);
            return;
        }

        setBitmap(view, placeholder(context, name));
        final int target = targetPx(context, sizeDp);
        IO.execute(() -> {
            Bitmap bitmap = download(url, target);
            if (bitmap == null) return;
            CACHE.put(url, bitmap);
            MAIN.post(() -> {
                if (url.equals(view.getTag())) setBitmap(view, bitmap);
            });
        });
    }

    /** Preview langsung setelah foto dipilih, sebelum upload selesai. */
    public static void preview(Context context, ShapeableImageView view, byte[] bytes,
                               float sizeDp) {
        configure(view);
        Bitmap bitmap = decode(bytes, targetPx(context, sizeDp));
        if (bitmap != null) {
            view.setTag("preview");
            setBitmap(view, bitmap);
        }
    }

    private static void setBitmap(ShapeableImageView view, Bitmap bitmap) {
        if (bitmap == null) return;
        BitmapDrawable drawable = new BitmapDrawable(view.getResources(), bitmap);
        drawable.setGravity(Gravity.FILL);
        drawable.setAntiAlias(true);
        drawable.setDither(true);
        view.setImageDrawable(drawable);
    }

    private static Bitmap placeholder(Context context, String name) {
        int size = 192;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(Ui.color(context, R.color.tint_cyan));
        float half = size / 2f;
        canvas.drawCircle(half, half, half - 2f, fill);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Ui.dp(context, 2));
        stroke.setColor(Ui.color(context, R.color.border_cyan));
        canvas.drawCircle(half, half, half - 2f, stroke);

        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(Ui.color(context, R.color.brand_cyan));
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextSize(60f);
        text.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics metrics = text.getFontMetrics();
        float y = half - (metrics.ascent + metrics.descent) / 2f;
        canvas.drawText(Ui.initials(name), half, y, text);
        return bitmap;
    }

    private static int targetPx(Context context, float sizeDp) {
        return Math.max(96, Math.round(Ui.dp(context, sizeDp) * 2f));
    }

    private static String resolve(String photoPath) {
        if (photoPath == null || photoPath.trim().isEmpty()) return null;
        String value = photoPath.trim();
        if (value.startsWith("http://") || value.startsWith("https://")) return value;

        String base = ApiConfig.BASE_URL;
        int marker = base.indexOf("api/v1");
        String origin = marker > 0 ? base.substring(0, marker) : base;
        if (!origin.endsWith("/")) origin += "/";
        return origin + value.replaceFirst("^/", "");
    }

    private static Bitmap download(String url, int target) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "image/*");

            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return null;

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            try (InputStream input = connection.getInputStream()) {
                while ((read = input.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                    if (buffer.size() > 5 * 1024 * 1024) return null;
                }
            }
            return decode(buffer.toByteArray(), target);
        } catch (Exception ignored) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static Bitmap decode(byte[] bytes, int target) {
        if (bytes == null || bytes.length == 0) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample(bounds.outWidth, bounds.outHeight, target);
        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        return bitmap == null ? null : cropSquare(bitmap, target);
    }

    /** CenterCrop ke persegi sebelum ditampilkan: tidak ada stretch/distorsi. */
    private static Bitmap cropSquare(Bitmap bitmap, int target) {
        int size = Math.min(bitmap.getWidth(), bitmap.getHeight());
        int left = (bitmap.getWidth() - size) / 2;
        int top = (bitmap.getHeight() - size) / 2;
        Bitmap square = Bitmap.createBitmap(bitmap, left, top, size, size);
        if (square != bitmap) bitmap.recycle();

        if (size > target) {
            Bitmap scaled = Bitmap.createScaledBitmap(square, target, target, true);
            square.recycle();
            return scaled;
        }
        return square;
    }

    private static int sample(int width, int height, int target) {
        int size = Math.max(width, height);
        int result = 1;
        while (size / 2 >= target) {
            size /= 2;
            result *= 2;
        }
        return result;
    }
}
