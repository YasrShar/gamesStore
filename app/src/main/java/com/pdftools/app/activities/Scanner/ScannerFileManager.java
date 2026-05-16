package com.pdftools.app.activities.Scanner;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.UUID;

public class ScannerFileManager {

    private static final String SCANNER_DIR_NAME = "scanner";

    public File getScannerDir(Context context) {
        File dir = new File(context.getCacheDir(), SCANNER_DIR_NAME);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    public String saveBitmapAsJpeg(Context context, Bitmap bitmap, String prefix) throws IOException {
        File output = new File(getScannerDir(context), generateSafeFileName(prefix, ".jpg"));
        try (FileOutputStream fos = new FileOutputStream(output)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, ScannerConstants.JPEG_QUALITY, fos);
            fos.flush();
        }
        return output.getAbsolutePath();
    }

    public String copyUriToInternalFile(Context context, Uri sourceUri, String prefix, String extension)
            throws IOException {
        String ext = extension == null || extension.trim().isEmpty() ? ".jpg" : extension;
        if (!ext.startsWith(".")) {
            ext = "." + ext;
        }

        File output = new File(getScannerDir(context), generateSafeFileName(prefix, ext));
        ContentResolver resolver = context.getContentResolver();
        try (InputStream in = resolver.openInputStream(sourceUri);
             OutputStream out = new FileOutputStream(output)) {
            if (in == null) {
                throw new IOException("Failed to open input stream for uri: " + sourceUri);
            }
            copyStream(in, out);
        }
        return output.getAbsolutePath();
    }

    public String createThumbnail(Context context, String sourcePath, String prefix) throws IOException {
        Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(sourcePath);
        if (bitmap == null) {
            throw new IOException("Failed to decode source image: " + sourcePath);
        }

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float scale = Math.min((float) ScannerConstants.THUMBNAIL_SIZE / width,
                (float) ScannerConstants.THUMBNAIL_SIZE / height);
        scale = Math.min(scale, 1f);

        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);

        Bitmap thumbnail = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
        String path = saveBitmapAsJpeg(context, thumbnail, prefix + "_thumb");

        if (thumbnail != bitmap) {
            thumbnail.recycle();
        }
        bitmap.recycle();
        return path;
    }

    public void deleteSessionFiles(ScannerSession session) {
        if (session == null || !session.hasPages()) {
            return;
        }

        for (ScannedPage page : session.getPages()) {
            deleteIfExists(page.getOriginalPath());
            deleteIfExists(page.getCroppedPath());
            deleteIfExists(page.getProcessedPath());
        }
    }

    public String generateSafeFileName(String prefix, String extension) {
        String safePrefix = prefix == null || prefix.trim().isEmpty()
                ? "scan"
                : prefix.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
        String ext = extension == null ? "" : extension.trim();
        return String.format(Locale.US, "%s_%d_%s%s", safePrefix, System.currentTimeMillis(),
                UUID.randomUUID().toString().replace("-", ""), ext);
    }

    private void deleteIfExists(String path) {
        if (path == null || path.trim().isEmpty()) {
            return;
        }
        File file = new File(path);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    private void copyStream(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8 * 1024];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        out.flush();
    }
}
