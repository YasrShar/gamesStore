package com.pdftools.app.activities.Scanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.RectF;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.pdftools.app.R;

import org.opencv.android.OpenCVLoader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ReviewCropActivity extends AppCompatActivity {

    private ImageView imageView;
    private DocumentCornerView cornerView;
    private Bitmap previewBitmap;
    private String imagePath;
    private final ScannerFileManager fileManager = new ScannerFileManager();
    private final DocumentDetector detector = new DocumentDetector();
    private final PerspectiveTransform perspectiveTransform = new PerspectiveTransform();
    private boolean isOpenCvReady = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review_crop);

        isOpenCvReady = OpenCVLoader.initDebug();

        imageView = findViewById(R.id.ivReviewImage);
        cornerView = findViewById(R.id.cornerView);

        Button btnAutoDetect = findViewById(R.id.btnAutoDetect);
        Button btnRotate = findViewById(R.id.btnRotate);
        Button btnReset = findViewById(R.id.btnReset);
        Button btnApply = findViewById(R.id.btnApply);
        Button btnCancel = findViewById(R.id.btnCancel);

        imagePath = getIntent().getStringExtra(ScannerConstants.EXTRA_IMAGE_PATH);
        if (imagePath == null || imagePath.trim().isEmpty()) {
            Toast.makeText(this, R.string.scanner_error_invalid_uri, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadPreviewBitmap();

        btnAutoDetect.setOnClickListener(v -> autoDetectDocument());
        btnRotate.setOnClickListener(v -> rotate90());
        btnReset.setOnClickListener(v -> cornerView.resetToDefault());
        btnApply.setOnClickListener(v -> applyCrop());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void loadPreviewBitmap() {
        previewBitmap = BitmapUtils.decodeSampledBitmapFromFile(imagePath,
                ScannerConstants.MAX_PREVIEW_SIDE, ScannerConstants.MAX_PREVIEW_SIDE);
        if (previewBitmap == null) {
            Toast.makeText(this, R.string.scanner_load_failed, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        imageView.setImageBitmap(previewBitmap);
        imageView.post(this::syncOverlayBounds);
    }

    private void syncOverlayBounds() {
        RectF imageRect = getImageDisplayRect(imageView);
        cornerView.setImageBounds(imageRect);
    }

    private RectF getImageDisplayRect(ImageView iv) {
        if (iv.getDrawable() == null) return new RectF(0, 0, iv.getWidth(), iv.getHeight());
        Matrix matrix = iv.getImageMatrix();
        RectF rect = new RectF(0, 0, iv.getDrawable().getIntrinsicWidth(), iv.getDrawable().getIntrinsicHeight());
        matrix.mapRect(rect);
        rect.offset(iv.getLeft(), iv.getTop());
        return rect;
    }

    private void autoDetectDocument() {
        if (!isOpenCvReady) {
            Toast.makeText(this, R.string.scanner_opencv_not_ready, Toast.LENGTH_LONG).show();
            return;
        }
        if (previewBitmap == null) return;

        List<PointF> detected = detector.detectDocumentCorners(previewBitmap);
        if (detected == null || detected.size() != 4) {
            Toast.makeText(this, R.string.scanner_auto_detect_failed_manual, Toast.LENGTH_LONG).show();
            return;
        }

        RectF imageRect = getImageDisplayRect(imageView);
        List<PointF> mapped = new ArrayList<>(4);
        float scaleX = imageRect.width() / previewBitmap.getWidth();
        float scaleY = imageRect.height() / previewBitmap.getHeight();
        for (PointF p : detected) {
            mapped.add(new PointF(imageRect.left + (p.x * scaleX), imageRect.top + (p.y * scaleY)));
        }
        cornerView.setCorners(mapped);
    }

    private void rotate90() {
        if (previewBitmap == null) return;
        Matrix matrix = new Matrix();
        matrix.postRotate(90f);
        Bitmap rotated = Bitmap.createBitmap(previewBitmap, 0, 0,
                previewBitmap.getWidth(), previewBitmap.getHeight(), matrix, true);
        if (rotated != previewBitmap) {
            previewBitmap.recycle();
            previewBitmap = rotated;
            imageView.setImageBitmap(previewBitmap);
            imageView.post(this::syncOverlayBounds);
        }
    }

    private void applyCrop() {
        if (previewBitmap == null) return;

        Bitmap outputBitmap = null;
        if (isOpenCvReady) {
            List<PointF> pts = cornerView.getOrderedPoints();
            RectF imageRect = getImageDisplayRect(imageView);
            float scaleX = previewBitmap.getWidth() / imageRect.width();
            float scaleY = previewBitmap.getHeight() / imageRect.height();
            List<PointF> bitmapCorners = new ArrayList<>(4);
            for (PointF p : pts) {
                bitmapCorners.add(new PointF(
                        clamp((p.x - imageRect.left) * scaleX, 0, previewBitmap.getWidth() - 1),
                        clamp((p.y - imageRect.top) * scaleY, 0, previewBitmap.getHeight() - 1)
                ));
            }
            outputBitmap = perspectiveTransform.warpDocument(previewBitmap, bitmapCorners);
        }

        if (outputBitmap == null) {
            outputBitmap = previewBitmap.copy(Bitmap.Config.ARGB_8888, false);
        }

        try {
            String croppedPath = fileManager.saveBitmapAsJpeg(this, outputBitmap, "cropped");
            Intent intent = new Intent();
            intent.setClassName(getPackageName(), "com.pdftools.app.activities.Scanner.EnhanceActivity");
            intent.putExtra(ScannerConstants.EXTRA_CROPPED_PATH, croppedPath);
            startActivity(intent);
        } catch (IOException e) {
            Toast.makeText(this, R.string.scanner_crop_save_failed, Toast.LENGTH_LONG).show();
        } finally {
            if (outputBitmap != previewBitmap && outputBitmap != null && !outputBitmap.isRecycled()) {
                outputBitmap.recycle();
            }
        }
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    @Override
    protected void onDestroy() {
        if (previewBitmap != null && !previewBitmap.isRecycled()) {
            previewBitmap.recycle();
        }
        super.onDestroy();
    }
}
