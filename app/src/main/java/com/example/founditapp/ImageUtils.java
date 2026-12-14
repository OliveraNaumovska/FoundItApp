package com.example.founditapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ImageUtils {

    public static Bitmap loadBitmapWithExifRotation(Context context, Uri uri) {
        try {
            Bitmap raw;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                raw = BitmapFactory.decodeStream(in);
            }
            if (raw == null) return null;

            int degrees = 0;
            try (InputStream exifStream = context.getContentResolver().openInputStream(uri)) {
                if (exifStream != null) {
                    ExifInterface exif = new ExifInterface(exifStream);
                    degrees = exifOrientationToDegrees(exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                    ));
                }
            } catch (Exception ignored) {
            }

            return rotateBitmap(raw, degrees);
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap loadBitmapFromFileWithExif(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) return null;
        File file = new File(filePath.trim());
        if (!file.exists()) return null;

        Bitmap raw = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (raw == null) return null;

        int degrees = 0;
        try {
            ExifInterface exif = new ExifInterface(file.getAbsolutePath());
            degrees = exifOrientationToDegrees(exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            ));
        } catch (Exception ignored) {
        }

        return rotateBitmap(raw, degrees);
    }

    public static Bitmap rotateBitmap(Bitmap source, float degrees) {
        if (source == null || degrees % 360 == 0) return source;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

    public static Bitmap cropSquareCenter(Bitmap source) {
        if (source == null) return null;
        int size = Math.min(source.getWidth(), source.getHeight());
        int x = Math.max(0, (source.getWidth() - size) / 2);
        int y = Math.max(0, (source.getHeight() - size) / 2);
        return Bitmap.createBitmap(source, x, y, size, size);
    }

    public static Bitmap cropZoomCenter(Bitmap source, float scale) {
        if (source == null) return null;
        int w = Math.max(1, (int) (source.getWidth() * scale));
        int h = Math.max(1, (int) (source.getHeight() * scale));
        int x = Math.max(0, (source.getWidth() - w) / 2);
        int y = Math.max(0, (source.getHeight() - h) / 2);
        return Bitmap.createBitmap(source, x, y, w, h);
    }

    public static String saveBitmapToFolder(Context context, Bitmap bitmap, String folderName, String prefix) {
        if (bitmap == null) return null;
        try {
            File dir = new File(context.getFilesDir(), folderName);
            if (!dir.exists() && !dir.mkdirs()) return null;
            File out = new File(dir, prefix + "_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos);
                fos.flush();
            }
            return out.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private static int exifOrientationToDegrees(int exifOrientation) {
        switch (exifOrientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                return 90;
            case ExifInterface.ORIENTATION_ROTATE_180:
                return 180;
            case ExifInterface.ORIENTATION_ROTATE_270:
                return 270;
            default:
                return 0;
        }
    }
}