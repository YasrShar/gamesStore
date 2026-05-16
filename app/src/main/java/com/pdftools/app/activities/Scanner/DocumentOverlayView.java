package com.pdftools.app.activities.Scanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.pdftools.app.R;

public class DocumentOverlayView extends View {

    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frameRect = new RectF();

    public DocumentOverlayView(Context context) {
        super(context);
        init();
    }

    public DocumentOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public DocumentOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(getResources().getDisplayMetrics().density * 2f);
        framePaint.setColor(getResources().getColor(R.color.scanner_overlay_frame, getContext().getTheme()));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();

        float insetX = width * 0.08f;
        float insetY = height * 0.18f;
        frameRect.set(insetX, insetY, width - insetX, height - insetY);

        canvas.drawRoundRect(frameRect, 20f, 20f, framePaint);
    }
}
