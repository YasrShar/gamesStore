package com.pdftools.app.activities.Scanner;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.pdftools.app.R;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class OcrResultActivity extends AppCompatActivity {

    private String text;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ocr_result);

        TextView tv = findViewById(R.id.tvOcrText);
        Button btnCopy = findViewById(R.id.btnCopyOcr);
        Button btnShare = findViewById(R.id.btnShareOcr);
        Button btnSearch = findViewById(R.id.btnSearchOcr);
        Button btnSaveTxt = findViewById(R.id.btnSaveTxt);

        text = getIntent().getStringExtra(ScannerConstants.EXTRA_OCR_TEXT);
        if (text == null) text = "";
        tv.setText(text.isEmpty() ? getString(R.string.ocr_empty_text) : text);

        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("ocr", text));
            Toast.makeText(this, R.string.ocr_copied, Toast.LENGTH_SHORT).show();
        });

        btnShare.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(i, getString(R.string.ocr_share)));
        });

        btnSearch.setOnClickListener(v -> {
            Intent i = new Intent(this, SearchInOcrActivity.class);
            i.putExtra(ScannerConstants.EXTRA_OCR_TEXT, text);
            startActivity(i);
        });

        btnSaveTxt.setOnClickListener(v -> saveTxt());
    }

    private void saveTxt() {
        try {
            File dir = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "SmartScanner");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "ocr_" + System.currentTimeMillis() + ".txt");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(text.getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, getString(R.string.ocr_saved_txt, file.getName()), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.ocr_save_failed, Toast.LENGTH_LONG).show();
        }
    }
}
