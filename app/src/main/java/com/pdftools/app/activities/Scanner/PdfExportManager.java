package com.pdftools.app.activities.Scanner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class PdfExportManager {

    public enum PageSizeMode { A4, FIT_IMAGE }
    public enum QualityMode { HIGH, BALANCED, SMALL }

    public interface ProgressCallback { void onProgress(int current, int total); }

    public File export(Context context, List<ScannedPage> pages, String fileName,
                       PageSizeMode pageSizeMode, QualityMode qualityMode,
                       ProgressCallback callback) throws IOException {
        if (pages == null || pages.isEmpty()) {
            throw new IOException("No pages");
        }

        File outDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "SmartScanner");
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IOException("Failed to create output directory");
        }

        File outFile = new File(outDir, sanitizeFileName(fileName) + ".pdf");
        PdfDocument document = new PdfDocument();

        try {
            for (int i = 0; i < pages.size(); i++) {
                ScannedPage page = pages.get(i);
                String path = page.getProcessedPath();
                if (path == null || path.trim().isEmpty()) {
                    path = page.getCroppedPath();
                }
                if (path == null || path.trim().isEmpty()) {
                    path = page.getOriginalPath();
                }
                if (path == null) {
                    throw new IOException("Missing page image path");
                }

                int req = qualityToMaxSide(qualityMode);
                Bitmap bitmap = BitmapUtils.decodeSampledBitmapFromFile(path, req, req);
                if (bitmap == null) {
                    throw new IOException("Missing image file: " + path);
                }

                Bitmap rotated = applyRotation(bitmap, page.getRotation());
                if (rotated != bitmap) bitmap.recycle();

                int w, h;
                if (pageSizeMode == PageSizeMode.A4) {
                    w = 1240; h = 1754;
                } else {
                    w = rotated.getWidth(); h = rotated.getHeight();
                }

                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(w, h, i + 1).create();
                PdfDocument.Page pdfPage = document.startPage(pageInfo);

                Bitmap drawBitmap = rotated;
                if (pageSizeMode == PageSizeMode.A4) {
                    float scale = Math.min((float) w / rotated.getWidth(), (float) h / rotated.getHeight());
                    int dw = Math.round(rotated.getWidth() * scale);
                    int dh = Math.round(rotated.getHeight() * scale);
                    drawBitmap = Bitmap.createScaledBitmap(rotated, dw, dh, true);
                    int left = (w - dw) / 2;
                    int top = (h - dh) / 2;
                    pdfPage.getCanvas().drawBitmap(drawBitmap, left, top, null);
                } else {
                    pdfPage.getCanvas().drawBitmap(drawBitmap, 0, 0, null);
                }

                document.finishPage(pdfPage);
                if (drawBitmap != rotated) drawBitmap.recycle();
                rotated.recycle();

                if (callback != null) callback.onProgress(i + 1, pages.size());
            }

            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                document.writeTo(fos);
            }
            return outFile;
        } finally {
            document.close();
        }
    }

    private Bitmap applyRotation(Bitmap src, int rotation) {
        int norm = ((rotation % 360) + 360) % 360;
        if (norm == 0) return src;
        Matrix matrix = new Matrix();
        matrix.postRotate(norm);
        return Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), matrix, true);
    }

    private int qualityToMaxSide(QualityMode q) {
        switch (q) {
            case HIGH: return 3000;
            case SMALL: return 1200;
            case BALANCED:
            default: return 2000;
        }
    }

    private String sanitizeFileName(String input) {
        String base = (input == null || input.trim().isEmpty()) ? "scan_" + System.currentTimeMillis() : input.trim();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
