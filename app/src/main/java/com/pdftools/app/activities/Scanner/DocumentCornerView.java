package com.pdftools.app.activities.Scanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.List;

public class DocumentCornerView extends View {

    private final PointF[] points = new PointF[]{new PointF(), new PointF(), new PointF(), new PointF()};
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path polygonPath = new Path();

    private int activeIndex = -1;
    private float pointRadius;
    private float activePointRadius;
    private RectF imageBounds = new RectF();

    public DocumentCornerView(Context context) { super(context); init(); }
    public DocumentCornerView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(); }
    public DocumentCornerView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        pointRadius = 8f * d;
        activePointRadius = 12f * d;

        linePaint.setColor(Color.WHITE);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2f * d);

        pointPaint.setColor(Color.WHITE);
        pointPaint.setStyle(Paint.Style.FILL);

        activePointPaint.setColor(Color.YELLOW);
        activePointPaint.setStyle(Paint.Style.FILL);

        shadePaint.setColor(0x66000000);
        shadePaint.setStyle(Paint.Style.FILL);

        setDefaultCorners();
    }

    public void setImageBounds(RectF bounds) {
        imageBounds = new RectF(bounds);
        resetToDefault();
    }

    public void resetToDefault() {
        if (imageBounds.width() <= 0 || imageBounds.height() <= 0) return;
        float mx = imageBounds.width() * 0.08f;
        float my = imageBounds.height() * 0.08f;
        points[0].set(imageBounds.left + mx, imageBounds.top + my);
        points[1].set(imageBounds.right - mx, imageBounds.top + my);
        points[2].set(imageBounds.right - mx, imageBounds.bottom - my);
        points[3].set(imageBounds.left + mx, imageBounds.bottom - my);
        invalidate();
    }


    public void setCorners(List<PointF> corners) {
        if (corners == null || corners.size() != 4 || imageBounds.width() <= 0 || imageBounds.height() <= 0) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            PointF pt = corners.get(i);
            points[i].x = clamp(pt.x, imageBounds.left, imageBounds.right);
            points[i].y = clamp(pt.y, imageBounds.top, imageBounds.bottom);
        }
        sortPoints(points);
        invalidate();
    }

    public PointF[] getOrderedPoints() {
        PointF[] copy = new PointF[]{
                new PointF(points[0].x, points[0].y),
                new PointF(points[1].x, points[1].y),
                new PointF(points[2].x, points[2].y),
                new PointF(points[3].x, points[3].y)
        };
        sortPoints(copy);
        return copy;
    }

    private void setDefaultCorners() {
        Arrays.fill(points, null);
        for (int i = 0; i < 4; i++) points[i] = new PointF();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (imageBounds.width() <= 0 || imageBounds.height() <= 0) return;

        polygonPath.reset();
        polygonPath.moveTo(points[0].x, points[0].y);
        polygonPath.lineTo(points[1].x, points[1].y);
        polygonPath.lineTo(points[2].x, points[2].y);
        polygonPath.lineTo(points[3].x, points[3].y);
        polygonPath.close();

        Path shade = new Path();
        shade.addRect(imageBounds, Path.Direction.CW);
        shade.op(polygonPath, Path.Op.DIFFERENCE);
        canvas.drawPath(shade, shadePaint);

        canvas.drawPath(polygonPath, linePaint);
        for (int i = 0; i < 4; i++) {
            canvas.drawCircle(points[i].x, points[i].y, i == activeIndex ? activePointRadius : pointRadius,
                    i == activeIndex ? activePointPaint : pointPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (imageBounds.width() <= 0 || imageBounds.height() <= 0) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activeIndex = findClosestPoint(event.getX(), event.getY());
                invalidate();
                return activeIndex >= 0;
            case MotionEvent.ACTION_MOVE:
                if (activeIndex >= 0) {
                    points[activeIndex].x = clamp(event.getX(), imageBounds.left, imageBounds.right);
                    points[activeIndex].y = clamp(event.getY(), imageBounds.top, imageBounds.bottom);
                    sortPoints(points);
                    invalidate();
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activeIndex = -1;
                invalidate();
                return true;
        }
        return super.onTouchEvent(event);
    }

    private int findClosestPoint(float x, float y) {
        int idx = -1;
        float minDist = Float.MAX_VALUE;
        float touchRadius = activePointRadius * 2f;
        for (int i = 0; i < 4; i++) {
            float dx = points[i].x - x;
            float dy = points[i].y - y;
            float dist = (float) Math.hypot(dx, dy);
            if (dist < minDist && dist <= touchRadius) {
                minDist = dist;
                idx = i;
            }
        }
        return idx;
    }

    private void sortPoints(PointF[] pts) {
        PointF tl = null, tr = null, br = null, bl = null;
        float minSum = Float.MAX_VALUE, maxSum = -Float.MAX_VALUE;
        float minDiff = Float.MAX_VALUE, maxDiff = -Float.MAX_VALUE;
        for (PointF p : pts) {
            float sum = p.x + p.y;
            float diff = p.x - p.y;
            if (sum < minSum) { minSum = sum; tl = p; }
            if (sum > maxSum) { maxSum = sum; br = p; }
            if (diff < minDiff) { minDiff = diff; bl = p; }
            if (diff > maxDiff) { maxDiff = diff; tr = p; }
        }
        pts[0] = tl; pts[1] = tr; pts[2] = br; pts[3] = bl;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }
}
