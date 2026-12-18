package com.rikonugroho.cyberguardumko.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** Menyiapkan foto dari picker menjadi JPEG kecil yang aman diunggah. */
public final class PhotoUtils {

    public static final int MAX_DIMENSION = 1600;
    private static final int MAX_SOURCE_BYTES = 12 * 1024 * 1024;
    private static final long MAX_UPLOAD_BYTES = 1800 * 1024;

    private PhotoUtils() {
    }

    public static final class Prepared {
        public final byte[] bytes;
        public final String contentType;
        public final String filename;

        private Prepared(byte[] bytes, String contentType, String filename) {
            this.bytes = bytes;
            this.contentType = contentType;
            this.filename = filename;
        }
    }

    public static Prepared prepare(Context context, Uri uri) throws Exception {
        String type = context.getContentResolver().getType(uri);
        if (type != null && !type.startsWith("image/")) {
            throw new IllegalArgumentException("Bukan file gambar.");
        }

        byte[] source = read(context, uri);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(source, 0, source.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IllegalArgumentException("Format foto tidak didukung.");
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample(bounds.outWidth, bounds.outHeight, MAX_DIMENSION);
        Bitmap bitmap = BitmapFactory.decodeByteArray(source, 0, source.length, options);
        if (bitmap == null) {
            throw new IllegalArgumentException("Format foto tidak didukung.");
        }

        bitmap = rotate(context, uri, bitmap);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int quality = 88;
        while (quality >= 60) {
            output.reset();
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                throw new IllegalArgumentException("Gagal memproses foto.");
            }
            if (output.size() <= MAX_UPLOAD_BYTES) break;
            quality -= 8;
        }
        if (output.size() > MAX_UPLOAD_BYTES) {
            throw new IllegalArgumentException("Ukuran foto terlalu besar. Maksimal 2 MB.");
        }

        return new Prepared(output.toByteArray(), "image/jpeg", "photo.jpg");
    }

    private static byte[] read(Context context, Uri uri) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IllegalArgumentException("Foto tidak dapat dibaca.");
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
                if (output.size() > MAX_SOURCE_BYTES) {
                    throw new IllegalArgumentException("Ukuran foto terlalu besar. Maksimal 2 MB.");
                }
            }
        }
        return output.toByteArray();
    }

    private static Bitmap rotate(Context context, Uri uri, Bitmap bitmap) {
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) return bitmap;
            ExifInterface exif = new ExifInterface(input);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                default:
                    return bitmap;
            }
            Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            bitmap.recycle();
            return rotated;
        } catch (Exception ignored) {
            return bitmap;
        }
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
