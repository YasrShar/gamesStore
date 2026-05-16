package com.pdftools.app.activities.Scanner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.pdftools.app.R;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PdfExportActivity extends AppCompatActivity {

    private boolean isExporting = false;
    private EditText etFileName;
    private Spinner spPageSize;
    private Spinner spQuality;
    private ProgressBar progress;
    private Button btnOpen, btnShare, btnDone;
    private File exportedFile;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final PdfExportManager manager = new PdfExportManager();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_export);

        etFileName = findViewById(R.id.etFileName);
        spPageSize = findViewById(R.id.spPageSize);
        spQuality = findViewById(R.id.spQuality);
        progress = findViewById(R.id.progressExport);
        btnOpen = findViewById(R.id.btnOpenPdf);
        btnShare = findViewById(R.id.btnSharePdf);
        btnDone = findViewById(R.id.btnDone);

        spPageSize.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{getString(R.string.pdf_page_a4), getString(R.string.pdf_page_fit)}));
        spQuality.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{getString(R.string.pdf_quality_high), getString(R.string.pdf_quality_balanced), getString(R.string.pdf_quality_small)}));

        findViewById(R.id.btnCreatePdfNow).setOnClickListener(v -> createPdf());
        btnOpen.setOnClickListener(v -> openPdf());
        btnShare.setOnClickListener(v -> sharePdf());
        btnDone.setOnClickListener(v -> finish());

        setResultButtonsEnabled(false);
    }

    private void createPdf() {
        List<ScannedPage> pages = ScannerSession.getInstance().getPages();
        if (pages.isEmpty()) {
            Toast.makeText(this, R.string.pdf_no_pages, Toast.LENGTH_LONG).show();
            return;
        }
        if (isExporting) return;

        isExporting = true;
        setLoading(true);

        String fileName = etFileName.getText().toString();
        PdfExportManager.PageSizeMode sizeMode = spPageSize.getSelectedItemPosition() == 0
                ? PdfExportManager.PageSizeMode.A4 : PdfExportManager.PageSizeMode.FIT_IMAGE;
        int q = spQuality.getSelectedItemPosition();
        PdfExportManager.QualityMode qualityMode = q == 0
                ? PdfExportManager.QualityMode.HIGH
                : q == 2 ? PdfExportManager.QualityMode.SMALL : PdfExportManager.QualityMode.BALANCED;

        executor.execute(() -> {
            try {
                exportedFile = manager.export(this, pages, fileName, sizeMode, qualityMode,
                        (current, total) -> runOnUiThread(() -> progress.setProgress((int) ((current * 100f) / total))));
                runOnUiThread(() -> {
                    isExporting = false;
                    setLoading(false);
                    Toast.makeText(this, R.string.pdf_export_success, Toast.LENGTH_LONG).show();
                    setResultButtonsEnabled(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    isExporting = false;
                    setLoading(false);
                    Toast.makeText(this, R.string.pdf_export_failed, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void openPdf() {
        if (exportedFile == null || !exportedFile.exists()) return;
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", exportedFile);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.pdf_no_viewer, Toast.LENGTH_LONG).show();
        }
    }

    private void sharePdf() {
        if (exportedFile == null || !exportedFile.exists()) return;
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", exportedFile);
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("application/pdf");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(share, getString(R.string.pdf_share)));
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) progress.setProgress(0);
    }

    private void setResultButtonsEnabled(boolean enabled) {
        btnOpen.setEnabled(enabled);
        btnShare.setEnabled(enabled);
        btnDone.setEnabled(true);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
