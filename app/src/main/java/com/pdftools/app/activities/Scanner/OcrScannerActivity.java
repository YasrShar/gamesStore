package com.pdftools.app.activities.Scanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.pdftools.app.R;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OcrScannerActivity extends AppCompatActivity {

    private boolean isProcessing = false;

    private ProgressBar progressBar;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ocr_scanner);

        progressBar = findViewById(R.id.progressOcr);
        Button btnSingle = findViewById(R.id.btnOcrSinglePage);
        Button btnAll = findViewById(R.id.btnOcrAllPages);

        btnSingle.setOnClickListener(v -> runOcr(false));
        btnAll.setOnClickListener(v -> runOcr(true));

        Toast.makeText(this, R.string.ocr_language_notice, Toast.LENGTH_LONG).show();
    }

    private void runOcr(boolean allPages) {
        List<ScannedPage> pages = ScannerSession.getInstance().getPages();
        if (pages.isEmpty()) {
            Toast.makeText(this, R.string.pdf_no_pages, Toast.LENGTH_LONG).show();
            return;
        }

        if (isProcessing) return;
        isProcessing = true;
        setLoading(true);
        executor.execute(() -> {
            StringBuilder allText = new StringBuilder();
            int count = allPages ? pages.size() : 1;
            for (int i = 0; i < count; i++) {
                ScannedPage page = pages.get(i);
                String path = page.getProcessedPath();
                if (path == null || path.trim().isEmpty()) path = page.getCroppedPath();
                if (path == null || path.trim().isEmpty()) path = page.getOriginalPath();
                if (path == null || !(new File(path).exists())) continue;

                Bitmap bmp = BitmapUtils.decodeSampledBitmapFromFile(path, 2200, 2200);
                if (bmp == null) continue;

                String text = runRecognitionBlocking(bmp);
                bmp.recycle();
                if (text != null && !text.trim().isEmpty()) {
                    allText.append(getString(R.string.scanner_page_number, i + 1)).append("\n")
                            .append(text).append("\n\n");
                }
            }

            String result = allText.toString().trim();
            runOnUiThread(() -> {
                isProcessing = false;
                setLoading(false);
                if (result.isEmpty()) {
                    Toast.makeText(this, R.string.ocr_empty_text, Toast.LENGTH_LONG).show();
                }
                Intent intent = new Intent(this, OcrResultActivity.class);
                intent.putExtra(ScannerConstants.EXTRA_OCR_TEXT, result);
                startActivity(intent);
            });
        });
    }

    private String runRecognitionBlocking(Bitmap bitmap) {
        try {
            InputImage image = InputImage.fromBitmap(bitmap, 0);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            final Object lock = new Object();
            final String[] out = new String[1];
            final boolean[] done = new boolean[1];

            recognizer.process(image)
                    .addOnSuccessListener(text -> {
                        out[0] = text.getText();
                        synchronized (lock) { done[0] = true; lock.notifyAll(); }
                    })
                    .addOnFailureListener(e -> {
                        out[0] = "";
                        synchronized (lock) { done[0] = true; lock.notifyAll(); }
                    });

            synchronized (lock) {
                while (!done[0]) lock.wait(8000);
            }
            recognizer.close();
            return out[0] == null ? "" : out[0];
        } catch (Exception e) {
            return "";
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
