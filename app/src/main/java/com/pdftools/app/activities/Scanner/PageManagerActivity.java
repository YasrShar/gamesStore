package com.pdftools.app.activities.Scanner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.pdftools.app.R;

import java.util.List;

public class PageManagerActivity extends AppCompatActivity implements ScannedPageAdapter.PageActionListener {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private ScannedPageAdapter adapter;
    private ScannerSession session;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_page_manager);

        session = ScannerSession.getInstance();
        recyclerView = findViewById(R.id.recyclerPages);
        tvEmpty = findViewById(R.id.tvEmptyState);

        adapter = new ScannedPageAdapter(this, this);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        recyclerView.setAdapter(adapter);

        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN | ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, 0) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder,
                                  RecyclerView.ViewHolder target) {
                int from = viewHolder.getAdapterPosition();
                int to = target.getAdapterPosition();
                session.movePage(from, to);
                adapter.moveItem(from, to);
                return true;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                // no-op
            }
        });
        helper.attachToRecyclerView(recyclerView);

        Button btnAddPage = findViewById(R.id.btnAddPage);
        Button btnCreatePdf = findViewById(R.id.btnCreatePdf);
        Button btnClearAll = findViewById(R.id.btnClearAll);

        btnAddPage.setOnClickListener(v -> {
            Intent intent = new Intent(this, CameraScannerActivity.class);
            startActivity(intent);
        });

        btnCreatePdf.setOnClickListener(v -> {
            if (!session.hasPages()) {
                Toast.makeText(this, R.string.pdf_no_pages, Toast.LENGTH_LONG).show();
                return;
            }
            startActivity(new Intent(this, PdfExportActivity.class));
        });

        btnClearAll.setOnClickListener(v -> {
            session.clear();
            refreshPages();
        });

        refreshPages();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPages();
    }

    private void refreshPages() {
        List<ScannedPage> pages = session.getPages();
        adapter.submitList(pages);
        boolean isEmpty = pages.isEmpty();
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDelete(ScannedPage page) {
        session.removePage(page.getId());
        refreshPages();
    }

    @Override
    public void onRotate(ScannedPage page) {
        page.setRotation((page.getRotation() + 90) % 360);
        session.updatePage(page);
        refreshPages();
    }

    @Override
    public void onReEdit(ScannedPage page) {
        String path = page.getCroppedPath();
        if (path == null || path.trim().isEmpty()) {
            path = page.getOriginalPath();
        }
        if (path == null || path.trim().isEmpty()) {
            Toast.makeText(this, R.string.scanner_path_missing, Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent();
        intent.setClassName(getPackageName(), "com.pdftools.app.activities.Scanner.ReviewCropActivity");
        intent.putExtra(ScannerConstants.EXTRA_IMAGE_PATH, path);
        intent.putExtra(ScannerConstants.EXTRA_PAGE_ID, page.getId());
        startActivity(intent);
    }
}
