package com.personal.zipviewer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

final class ZoomView extends ImageView {
    private final Matrix matrix = new Matrix();
    private final ScaleGestureDetector scaler;
    private final GestureDetector gestures;
    private float zoom = 1;

    ZoomView(Context c, final Runnable tap) {
        super(c);
        setScaleType(ScaleType.MATRIX);
        scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            public boolean onScale(ScaleGestureDetector d) {
                scale(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        gestures = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            public boolean onDown(MotionEvent e) {
                return true;
            }

            public boolean onSingleTapConfirmed(MotionEvent e) {
                tap.run();
                return true;
            }

            public boolean onDoubleTap(MotionEvent e) {
                if (zoom > 1.01f) reset();
                else scale(2.5f, e.getX(), e.getY());
                return true;
            }

            public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                if (zoom > 1.01f) {
                    matrix.postTranslate(-dx, -dy);
                    apply();
                }
                return true;
            }
        });
    }

    void show(Bitmap b) {
        setImageBitmap(b);
        reset();
    }

    boolean zoomed() {
        return zoom > 1.01f;
    }

    void reset() {
        zoom = 1;
        matrix.reset();
        if (getDrawable() == null || getWidth() == 0) return;
        float w = getDrawable().getIntrinsicWidth();
        float h = getDrawable().getIntrinsicHeight();
        float fit = Math.min(getWidth() / w, getHeight() / h);
        matrix.postScale(fit, fit);
        matrix.postTranslate((getWidth() - w * fit) / 2, (getHeight() - h * fit) / 2);
        setImageMatrix(matrix);
    }

    private void scale(float factor, float x, float y) {
        float next = Math.max(1, Math.min(6, zoom * factor));
        matrix.postScale(next / zoom, next / zoom, x, y);
        zoom = next;
        apply();
    }

    private void apply() {
        if (getDrawable() == null) return;
        RectF r = new RectF(0, 0, getDrawable().getIntrinsicWidth(), getDrawable().getIntrinsicHeight());
        matrix.mapRect(r);
        float dx = r.width() <= getWidth() ? (getWidth() - r.width()) / 2 - r.left : Math.min(0, -r.left) + Math.max(0, getWidth() - r.right);
        float dy = r.height() <= getHeight() ? (getHeight() - r.height()) / 2 - r.top : Math.min(0, -r.top) + Math.max(0, getHeight() - r.bottom);
        matrix.postTranslate(dx, dy);
        setImageMatrix(matrix);
    }

    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        reset();
    }

    public boolean onTouchEvent(MotionEvent e) {
        scaler.onTouchEvent(e);
        gestures.onTouchEvent(e);
        return true;
    }
}
