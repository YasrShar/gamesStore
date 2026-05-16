package com.pdftools.app.activities.Scanner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.pdftools.app.R;

import java.io.IOException;

public class ScannerHomeActivity extends AppCompatActivity {

    private ScannerFileManager fileManager;
    private Button btnContinueSession;

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleGalleryUri);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scanner_home);

        fileManager = new ScannerFileManager();

        Button btnScanCamera = findViewById(R.id.btnScanWithCamera);
        Button btnImportGallery = findViewById(R.id.btnImportFromGallery);
        btnContinueSession = findViewById(R.id.btnContinueSession);

        btnScanCamera.setOnClickListener(v -> {
            Intent intent = new Intent(this, CameraScannerActivity.class);
            startActivity(intent);
        });

        btnImportGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        btnContinueSession.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClassName(getPackageName(), "com.pdftools.app.activities.Scanner.ReviewCropActivity");
            startActivity(intent);
        });

        updateContinueSessionState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateContinueSessionState();
    }

    private void updateContinueSessionState() {
        boolean hasPages = ScannerSession.getInstance().hasPages();
        btnContinueSession.setEnabled(hasPages);
        btnContinueSession.setAlpha(hasPages ? 1f : 0.5f);
    }

    private void handleGalleryUri(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }

        try {
            String internalPath = fileManager.copyUriToInternalFile(this, uri, "gallery", ".jpg");
            Intent intent = new Intent();
            intent.setClassName(getPackageName(), "com.pdftools.app.activities.Scanner.ReviewCropActivity");
            intent.putExtra(ScannerConstants.EXTRA_IMAGE_PATH, internalPath);
            startActivity(intent);
        } catch (IOException | SecurityException e) {
            Toast.makeText(this, R.string.scanner_error_import_failed, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.scanner_error_invalid_uri, Toast.LENGTH_LONG).show();
        }
    }
}
