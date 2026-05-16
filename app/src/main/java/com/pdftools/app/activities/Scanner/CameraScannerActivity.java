package com.pdftools.app.activities.Scanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.pdftools.app.R;

import java.io.File;
import java.io.IOException;

public class CameraScannerActivity extends AppCompatActivity {

    private PreviewView previewView;
    private TextView tvHint;
    private ImageButton btnFlash;
    private ImageButton btnAutoCapture;

    private ImageCapture imageCapture;
    private ProcessCameraProvider cameraProvider;
    private Camera camera;
    private boolean isCapturing = false;
    private boolean isFlashOn = false;
    private boolean isAutoCaptureOn = false;

    private final ScannerFileManager fileManager = new ScannerFileManager();

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    Toast.makeText(this, R.string.scanner_camera_permission_denied, Toast.LENGTH_LONG).show();
                    tvHint.setText(R.string.scanner_camera_permission_hint);
                }
            });

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleGalleryUri);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_scanner);

        previewView = findViewById(R.id.previewView);
        tvHint = findViewById(R.id.tvHint);
        btnFlash = findViewById(R.id.btnFlash);
        btnAutoCapture = findViewById(R.id.btnAutoCapture);
        ImageButton btnCapture = findViewById(R.id.btnCapture);
        ImageButton btnGallery = findViewById(R.id.btnGallery);

        btnCapture.setOnClickListener(v -> capturePhoto());
        btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        btnFlash.setOnClickListener(v -> toggleFlash());
        btnAutoCapture.setOnClickListener(v -> toggleAutoCapture());

        checkCameraPermissionAndStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasCameraPermission()) {
            startCamera();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }

    private void checkCameraPermissionAndStart() {
        if (hasCameraPermission()) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> providerFuture = ProcessCameraProvider.getInstance(this);
        providerFuture.addListener(() -> {
            try {
                cameraProvider = providerFuture.get();
                bindCameraUseCases();
            } catch (Exception e) {
                Toast.makeText(this, R.string.scanner_camera_init_failed, Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases() {
        if (cameraProvider == null) {
            return;
        }

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        imageCapture = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build();

        CameraSelector selector = CameraSelector.DEFAULT_BACK_CAMERA;

        cameraProvider.unbindAll();
        camera = cameraProvider.bindToLifecycle(this, selector, preview, imageCapture);

        if (camera.getCameraInfo().hasFlashUnit()) {
            btnFlash.setEnabled(true);
        } else {
            btnFlash.setEnabled(false);
            isFlashOn = false;
            btnFlash.setImageResource(R.drawable.ic_flash_off);
        }

        tvHint.setText(R.string.scanner_hint_place_document);
    }

    private void capturePhoto() {
        if (isCapturing || imageCapture == null) {
            return;
        }

        isCapturing = true;
        tvHint.setText(R.string.scanner_hint_hold_steady);

        File outputFile = new File(fileManager.getScannerDir(this),
                fileManager.generateSafeFileName("camera", ".jpg"));

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(outputFile).build();

        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        isCapturing = false;
                        openReviewCrop(outputFile.getAbsolutePath());
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        isCapturing = false;
                        tvHint.setText(R.string.scanner_hint_place_document);
                        Toast.makeText(CameraScannerActivity.this,
                                R.string.scanner_capture_failed,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void toggleFlash() {
        if (camera == null || !camera.getCameraInfo().hasFlashUnit()) {
            Toast.makeText(this, R.string.scanner_flash_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }

        isFlashOn = !isFlashOn;
        camera.getCameraControl().enableTorch(isFlashOn);
        btnFlash.setImageResource(isFlashOn ? R.drawable.ic_flash_on : R.drawable.ic_flash_off);
    }

    private void toggleAutoCapture() {
        isAutoCaptureOn = !isAutoCaptureOn;
        btnAutoCapture.setImageResource(isAutoCaptureOn ? R.drawable.ic_auto_on : R.drawable.ic_auto_off);
        int message = isAutoCaptureOn
                ? R.string.scanner_auto_capture_enabled
                : R.string.scanner_auto_capture_disabled;
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void handleGalleryUri(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        try {
            String path = fileManager.copyUriToInternalFile(this, uri, "gallery", ".jpg");
            openReviewCrop(path);
        } catch (IOException | SecurityException e) {
            Toast.makeText(this, R.string.scanner_error_import_failed, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.scanner_error_invalid_uri, Toast.LENGTH_LONG).show();
        }
    }

    private void openReviewCrop(String imagePath) {
        Intent intent = new Intent();
        intent.setClassName(getPackageName(), "com.pdftools.app.activities.Scanner.ReviewCropActivity");
        intent.putExtra(ScannerConstants.EXTRA_IMAGE_PATH, imagePath);
        startActivity(intent);
    }
}
