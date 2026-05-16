package com.pdftools.app.activities.Scanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.pdftools.app.R;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EnhanceActivity extends AppCompatActivity {

    private ImageView imageView;
    private ProgressBar progressBar;
    private Bitmap baseBitmap;
    private Bitmap currentBitmap;
    private String croppedPath;
    private String selectedFilter = "original";
    private int rotation = 0;
    private boolean isBusy = false;

    private final DocumentEnhancer enhancer = new DocumentEnhancer();
    private final ScannerFileManager fileManager = new ScannerFileManager();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_enhance);

        imageView = findViewById(R.id.ivEnhancedPreview);
        progressBar = findViewById(R.id.progressEnhance);

        croppedPath = getIntent().getStringExtra(ScannerConstants.EXTRA_CROPPED_PATH);
        if (croppedPath == null || croppedPath.trim().isEmpty()) {
            Toast.makeText(this, R.string.scanner_error_invalid_uri, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        baseBitmap = BitmapUtils.decodeSampledBitmapFromFile(croppedPath,
                ScannerConstants.MAX_PREVIEW_SIDE, ScannerConstants.MAX_PREVIEW_SIDE);
        if (baseBitmap == null) {
            Toast.makeText(this, R.string.scanner_load_failed, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        currentBitmap = baseBitmap;
        imageView.setImageBitmap(currentBitmap);

        bindFilterButton(R.id.btnFilterOriginal, "original");
        bindFilterButton(R.id.btnFilterEnhancedColor, "enhanced_color");
        bindFilterButton(R.id.btnFilterSharpText, "sharp_text");
        bindFilterButton(R.id.btnFilterBlackWhite, "black_white");
        bindFilterButton(R.id.btnFilterGrayscale, "grayscale");
        bindFilterButton(R.id.btnFilterLightenShadows, "lighten_shadows");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRotate).setOnClickListener(v -> rotateCurrent());
        findViewById(R.id.btnSavePage).setOnClickListener(v -> savePage());
    }

    private void bindFilterButton(int id, String filterKey) {
        findViewById(id).setOnClickListener(v -> applyFilterAsync(filterKey));
    }

    private void applyFilterAsync(String filterKey) {
        if (isBusy) return;
        isBusy = true;
        showLoading(true);
        executor.execute(() -> {
            Bitmap result;
            switch (filterKey) {
                case "enhanced_color": result = enhancer.enhancedColor(baseBitmap); break;
                case "sharp_text": result = enhancer.sharpText(baseBitmap); break;
                case "black_white": result = enhancer.blackWhite(baseBitmap); break;
                case "grayscale": result = enhancer.grayscale(baseBitmap); break;
                case "lighten_shadows": result = enhancer.lightenShadows(baseBitmap); break;
                case "original":
                default: result = enhancer.original(baseBitmap); break;
            }

            runOnUiThread(() -> {
                selectedFilter = filterKey;
                if (currentBitmap != null && currentBitmap != baseBitmap && !currentBitmap.isRecycled()) {
                    currentBitmap.recycle();
                }
                currentBitmap = result != null ? result : enhancer.original(baseBitmap);
                imageView.setImageBitmap(currentBitmap);
                isBusy = false;
                showLoading(false);
            });
        });
    }

    private void rotateCurrent() {
        if (currentBitmap == null || isBusy) return;
        Matrix matrix = new Matrix();
        matrix.postRotate(90f);
        Bitmap rotated = Bitmap.createBitmap(currentBitmap, 0, 0,
                currentBitmap.getWidth(), currentBitmap.getHeight(), matrix, true);
        if (rotated != currentBitmap) {
            if (currentBitmap != baseBitmap && !currentBitmap.isRecycled()) {
                currentBitmap.recycle();
            }
            currentBitmap = rotated;
            imageView.setImageBitmap(currentBitmap);
            rotation = (rotation + 90) % 360;
        }
    }

    private void savePage() {
        if (currentBitmap == null || isBusy) return;
        isBusy = true;
        showLoading(true);
        executor.execute(() -> {
            try {
                String processedPath = fileManager.saveBitmapAsJpeg(this, currentBitmap, "processed");
                ScannedPage page = new ScannedPage(
                        UUID.randomUUID().toString(),
                        croppedPath,
                        croppedPath,
                        processedPath,
                        rotation,
                        selectedFilter,
                        System.currentTimeMillis()
                );
                ScannerSession.getInstance().addPage(page);

                runOnUiThread(() -> {
                    isBusy = false;
                    showLoading(false);
                    startActivity(new Intent(this, PageManagerActivity.class));
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    isBusy = false;
                    showLoading(false);
                    Toast.makeText(this, R.string.scanner_save_failed, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (currentBitmap != null && currentBitmap != baseBitmap && !currentBitmap.isRecycled()) {
            currentBitmap.recycle();
        }
        if (baseBitmap != null && !baseBitmap.isRecycled()) {
            baseBitmap.recycle();
        }
        super.onDestroy();
    }
}
