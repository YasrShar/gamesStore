package com.pdftools.app.activities.Scanner;

import android.graphics.Bitmap;
import android.graphics.PointF;

import org.opencv.android.Utils;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.util.List;

public class PerspectiveTransform {

    public Bitmap warpDocument(Bitmap source, List<PointF> corners) {
        if (source == null || source.isRecycled() || corners == null || corners.size() != 4) {
            return null;
        }

        try {
            PointF tl = corners.get(0);
            PointF tr = corners.get(1);
            PointF br = corners.get(2);
            PointF bl = corners.get(3);

            double widthA = distance(br, bl);
            double widthB = distance(tr, tl);
            int maxWidth = (int) Math.max(widthA, widthB);

            double heightA = distance(tr, br);
            double heightB = distance(tl, bl);
            int maxHeight = (int) Math.max(heightA, heightB);

            maxWidth = Math.max(maxWidth, 1);
            maxHeight = Math.max(maxHeight, 1);

            Mat srcMat = new Mat();
            Utils.bitmapToMat(source, srcMat);

            MatOfPoint2f srcPoints = new MatOfPoint2f(
                    new Point(tl.x, tl.y),
                    new Point(tr.x, tr.y),
                    new Point(br.x, br.y),
                    new Point(bl.x, bl.y)
            );

            MatOfPoint2f dstPoints = new MatOfPoint2f(
                    new Point(0, 0),
                    new Point(maxWidth - 1, 0),
                    new Point(maxWidth - 1, maxHeight - 1),
                    new Point(0, maxHeight - 1)
            );

            Mat transform = Imgproc.getPerspectiveTransform(srcPoints, dstPoints);
            Mat warped = new Mat(new Size(maxWidth, maxHeight), srcMat.type());
            Imgproc.warpPerspective(srcMat, warped, transform, warped.size(), Imgproc.INTER_LINEAR);

            Bitmap result = Bitmap.createBitmap(maxWidth, maxHeight, Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(warped, result);

            srcMat.release();
            transform.release();
            warped.release();
            srcPoints.release();
            dstPoints.release();

            return result;
        } catch (Exception e) {
            return null;
        }
    }

    private double distance(PointF a, PointF b) {
        return Math.hypot(a.x - b.x, a.y - b.y);
    }
}
