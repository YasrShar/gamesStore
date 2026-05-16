package com.pdftools.app.activities.Scanner;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pdftools.app.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ScannedPageAdapter extends RecyclerView.Adapter<ScannedPageAdapter.PageViewHolder> {

    public interface PageActionListener {
        void onDelete(ScannedPage page);
        void onRotate(ScannedPage page);
        void onReEdit(ScannedPage page);
    }

    private final Context context;
    private final PageActionListener listener;
    private final List<ScannedPage> pages = new ArrayList<>();
    private final ScannerFileManager fileManager = new ScannerFileManager();

    public ScannedPageAdapter(Context context, PageActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void submitList(List<ScannedPage> list) {
        pages.clear();
        if (list != null) {
            pages.addAll(list);
        }
        notifyDataSetChanged();
    }

    public ScannedPage getItem(int position) {
        return pages.get(position);
    }

    public void moveItem(int from, int to) {
        if (from < 0 || to < 0 || from >= pages.size() || to >= pages.size()) return;
        ScannedPage item = pages.remove(from);
        pages.add(to, item);
        notifyItemMoved(from, to);
    }

    @NonNull
    @Override
    public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_scanned_page, parent, false);
        return new PageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
        ScannedPage page = pages.get(position);
        holder.tvPageNumber.setText(context.getString(R.string.scanner_page_number, position + 1));

        String thumbPath = page.getProcessedPath();
        if (thumbPath == null || thumbPath.trim().isEmpty()) {
            thumbPath = page.getCroppedPath();
        }
        if (thumbPath == null || thumbPath.trim().isEmpty()) {
            thumbPath = page.getOriginalPath();
        }

        Bitmap thumb = null;
        if (thumbPath != null && new File(thumbPath).exists()) {
            try {
                String generatedThumbPath = fileManager.createThumbnail(context, thumbPath, page.getId());
                thumb = BitmapUtils.decodeSampledBitmapFromFile(generatedThumbPath,
                        ScannerConstants.THUMBNAIL_SIZE, ScannerConstants.THUMBNAIL_SIZE);
            } catch (Exception ignored) {
                thumb = BitmapUtils.decodeSampledBitmapFromFile(thumbPath,
                        ScannerConstants.THUMBNAIL_SIZE, ScannerConstants.THUMBNAIL_SIZE);
            }
        }
        if (thumb != null) {
            holder.ivThumb.setImageBitmap(thumb);
            holder.ivThumb.setRotation(page.getRotation());
        } else {
            holder.ivThumb.setImageResource(android.R.drawable.ic_menu_report_image);
            holder.ivThumb.setRotation(0f);
        }

        holder.btnDelete.setOnClickListener(v -> listener.onDelete(page));
        holder.btnRotate.setOnClickListener(v -> listener.onRotate(page));
        holder.btnReEdit.setOnClickListener(v -> listener.onReEdit(page));
    }

    @Override
    public int getItemCount() {
        return pages.size();
    }

    static class PageViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumb;
        TextView tvPageNumber;
        ImageButton btnDelete;
        ImageButton btnRotate;
        ImageButton btnReEdit;

        PageViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivPageThumb);
            tvPageNumber = itemView.findViewById(R.id.tvPageNumber);
            btnDelete = itemView.findViewById(R.id.btnDeletePage);
            btnRotate = itemView.findViewById(R.id.btnRotatePage);
            btnReEdit = itemView.findViewById(R.id.btnReEditPage);
        }
    }
}
