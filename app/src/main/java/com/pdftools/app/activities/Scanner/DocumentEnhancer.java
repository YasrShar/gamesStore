package com.pdftools.app.activities.Scanner;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;

import org.opencv.android.OpenCVLoader;
import org.opencv.android.Utils;
import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgproc.CLAHE;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;

public class DocumentEnhancer {

    private final boolean openCvReady = OpenCVLoader.initDebug();

    public Bitmap original(Bitmap source) {
        return copy(source);
    }

    public Bitmap enhancedColor(Bitmap source) {
        Bitmap fallback = adjustContrastBrightness(source, 1.15f, 10f);
        if (!openCvReady) return fallback;
        try {
            Mat src = new Mat();
            Utils.bitmapToMat(source, src);
            Mat lab = new Mat();
            Imgproc.cvtColor(src, lab, Imgproc.COLOR_RGBA2Lab);
            List<Mat> channels = new ArrayList<>(3);
            org.opencv.core.Core.split(lab, channels);
            CLAHE clahe = Imgproc.createCLAHE(2.2, new Size(8, 8));
            clahe.apply(channels.get(0), channels.get(0));
            org.opencv.core.Core.merge(channels, lab);
            Mat out = new Mat();
            Imgproc.cvtColor(lab, out, Imgproc.COLOR_Lab2RGBA);
            Bitmap result = Bitmap.createBitmap(out.cols(), out.rows(), Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(out, result);
            src.release(); lab.release(); out.release();
            for (Mat m : channels) m.release();
            return result;
        } catch (Exception e) {
            return fallback;
        }
    }

    public Bitmap sharpText(Bitmap source) {
        Bitmap fallback = adjustContrastBrightness(grayscale(source), 1.3f, 0f);
        if (!openCvReady) return fallback;
        try {
            Mat src = new Mat();
            Utils.bitmapToMat(source, src);
            Mat gray = new Mat();
            Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY);
            Mat blur = new Mat();
            Imgproc.GaussianBlur(gray, blur, new Size(0, 0), 2.5);
            Mat sharp = new Mat();
            org.opencv.core.Core.addWeighted(gray, 1.8, blur, -0.8, 0, sharp);
            Mat out = new Mat();
            Imgproc.cvtColor(sharp, out, Imgproc.COLOR_GRAY2RGBA);
            Bitmap result = Bitmap.createBitmap(out.cols(), out.rows(), Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(out, result);
            src.release(); gray.release(); blur.release(); sharp.release(); out.release();
            return result;
        } catch (Exception e) {
            return fallback;
        }
    }

    public Bitmap blackWhite(Bitmap source) {
        Bitmap fallback = thresholdFallback(grayscale(source));
        if (!openCvReady) return fallback;
        try {
            Mat src = new Mat();
            Utils.bitmapToMat(source, src);
            Mat gray = new Mat();
            Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY);
            Mat bw = new Mat();
            Imgproc.adaptiveThreshold(gray, bw, 255,
                    Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C, Imgproc.THRESH_BINARY, 31, 12);
            Mat out = new Mat();
            Imgproc.cvtColor(bw, out, Imgproc.COLOR_GRAY2RGBA);
            Bitmap result = Bitmap.createBitmap(out.cols(), out.rows(), Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(out, result);
            src.release(); gray.release(); bw.release(); out.release();
            return result;
        } catch (Exception e) {
            return fallback;
        }
    }

    public Bitmap grayscale(Bitmap source) {
        Bitmap result = Bitmap.createBitmap(source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint paint = new Paint();
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(source, 0, 0, paint);
        return result;
    }

    public Bitmap lightenShadows(Bitmap source) {
        Bitmap fallback = adjustContrastBrightness(source, 1.05f, 18f);
        if (!openCvReady) return fallback;
        try {
            Mat src = new Mat();
            Utils.bitmapToMat(source, src);
            Mat ycrcb = new Mat();
            Imgproc.cvtColor(src, ycrcb, Imgproc.COLOR_RGBA2YCrCb);
            List<Mat> channels = new ArrayList<>(3);
            org.opencv.core.Core.split(ycrcb, channels);
            CLAHE clahe = Imgproc.createCLAHE(3.0, new Size(8, 8));
            clahe.apply(channels.get(0), channels.get(0));
            org.opencv.core.Core.merge(channels, ycrcb);
            Mat out = new Mat();
            Imgproc.cvtColor(ycrcb, out, Imgproc.COLOR_YCrCb2RGBA);
            Bitmap result = Bitmap.createBitmap(out.cols(), out.rows(), Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(out, result);
            src.release(); ycrcb.release(); out.release();
            for (Mat m : channels) m.release();
            return result;
        } catch (Exception e) {
            return fallback;
        }
    }

    private Bitmap copy(Bitmap source) {
        return source.copy(Bitmap.Config.ARGB_8888, false);
    }

    private Bitmap adjustContrastBrightness(Bitmap src, float contrast, float brightness) {
        Bitmap result = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint paint = new Paint();
        ColorMatrix cm = new ColorMatrix(new float[]{
                contrast, 0, 0, 0, brightness,
                0, contrast, 0, 0, brightness,
                0, 0, contrast, 0, brightness,
                0, 0, 0, 1, 0
        });
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(src, 0, 0, paint);
        return result;
    }

    private Bitmap thresholdFallback(Bitmap grayBitmap) {
        Bitmap result = grayBitmap.copy(Bitmap.Config.ARGB_8888, true);
        int w = result.getWidth();
        int h = result.getHeight();
        int[] pixels = new int[w * h];
        result.getPixels(pixels, 0, w, 0, 0, w, h);
        for (int i = 0; i < pixels.length; i++) {
            int g = pixels[i] & 0xFF;
            int bw = g > 150 ? 255 : 0;
            pixels[i] = 0xFF000000 | (bw << 16) | (bw << 8) | bw;
        }
        result.setPixels(pixels, 0, w, 0, 0, w, h);
        return result;
    }
}
