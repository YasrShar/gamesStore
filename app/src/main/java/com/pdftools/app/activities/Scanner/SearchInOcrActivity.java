package com.pdftools.app.activities.Scanner;

import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.pdftools.app.R;

public class SearchInOcrActivity extends AppCompatActivity {

    private String sourceText;
    private TextView tv;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_ocr);

        sourceText = getIntent().getStringExtra(ScannerConstants.EXTRA_OCR_TEXT);
        if (sourceText == null) sourceText = "";

        EditText et = findViewById(R.id.etSearchQuery);
        tv = findViewById(R.id.tvSearchContent);
        tv.setText(sourceText);
        Button btn = findViewById(R.id.btnSearchNow);

        btn.setOnClickListener(v -> highlight(et.getText().toString()));
    }

    private void highlight(String query) {
        if (query == null || query.trim().isEmpty()) {
            tv.setText(sourceText);
            return;
        }
        String q = query.toLowerCase();
        String s = sourceText.toLowerCase();
        SpannableString spannable = new SpannableString(sourceText);
        int idx = s.indexOf(q);
        while (idx >= 0) {
            spannable.setSpan(new BackgroundColorSpan(Color.YELLOW), idx, idx + q.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            idx = s.indexOf(q, idx + q.length());
        }
        tv.setText(spannable);
    }
}
