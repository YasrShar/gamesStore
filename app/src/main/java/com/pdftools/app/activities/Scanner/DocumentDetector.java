package com.pdftools.app.activities.Scanner;

import android.graphics.Bitmap;
import android.graphics.PointF;

import org.opencv.android.Utils;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;

public class DocumentDetector {

    public List<PointF> detectDocumentCorners(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return null;
        }

        Mat src = new Mat();
        Mat gray = new Mat();
        Mat blurred = new Mat();
        Mat edges = new Mat();
        Mat morph = new Mat();
        Mat hierarchy = new Mat();

        try {
            Utils.bitmapToMat(bitmap, src);
            Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY);
            Imgproc.GaussianBlur(gray, blurred, new org.opencv.core.Size(5, 5), 0);
            Imgproc.Canny(blurred, edges, 75, 200);

            Mat kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, new org.opencv.core.Size(5, 5));
            Imgproc.morphologyEx(edges, morph, Imgproc.MORPH_CLOSE, kernel);

            List<MatOfPoint> contours = new ArrayList<>();
            Imgproc.findContours(morph, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);

            if (contours.isEmpty()) {
                return null;
            }

            contours.sort((c1, c2) -> Double.compare(Imgproc.contourArea(c2), Imgproc.contourArea(c1)));
            double imageArea = src.width() * src.height();

            for (MatOfPoint contour : contours) {
                double area = Imgproc.contourArea(contour);
                if (area < imageArea * 0.15) {
                    continue;
                }

                MatOfPoint2f contour2f = new MatOfPoint2f(contour.toArray());
                double peri = Imgproc.arcLength(contour2f, true);
                MatOfPoint2f approx = new MatOfPoint2f();
                Imgproc.approxPolyDP(contour2f, approx, 0.02 * peri, true);

                if (approx.total() == 4) {
                    List<PointF> points = toPointFList(approx.toArray());
                    return orderCorners(points);
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            src.release();
            gray.release();
            blurred.release();
            edges.release();
            morph.release();
            hierarchy.release();
        }
    }

    private List<PointF> toPointFList(Point[] points) {
        List<PointF> result = new ArrayList<>(4);
        for (Point p : points) {
            result.add(new PointF((float) p.x, (float) p.y));
        }
        return result;
    }

    private List<PointF> orderCorners(List<PointF> corners) {
        if (corners == null || corners.size() != 4) return null;

        PointF tl = null, tr = null, br = null, bl = null;
        float minSum = Float.MAX_VALUE, maxSum = -Float.MAX_VALUE;
        float minDiff = Float.MAX_VALUE, maxDiff = -Float.MAX_VALUE;

        for (PointF p : corners) {
            float sum = p.x + p.y;
            float diff = p.x - p.y;
            if (sum < minSum) { minSum = sum; tl = p; }
            if (sum > maxSum) { maxSum = sum; br = p; }
            if (diff > maxDiff) { maxDiff = diff; tr = p; }
            if (diff < minDiff) { minDiff = diff; bl = p; }
        }

        List<PointF> ordered = new ArrayList<>(4);
        ordered.add(tl);
        ordered.add(tr);
        ordered.add(br);
        ordered.add(bl);
        return ordered;
    }
}
