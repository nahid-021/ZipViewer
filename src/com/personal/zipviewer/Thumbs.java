package com.personal.zipviewer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.media.ThumbnailUtils;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class Thumbs {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 6)) {
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    static void into(final ImageView view, final File file, final int px) {
        final String key = file.getPath() + ":" + file.length() + ":" + file.lastModified() + ":" + px;
        view.setTag(key);
        Bitmap hit = CACHE.get(key);
        view.setImageBitmap(hit);
        if (hit != null) return;
        POOL.execute(new Runnable() {
            public void run() {
                if (!key.equals(view.getTag())) return;
                final Bitmap b = Kind.video(file) ? frame(file, px) : decode(file, px);
                if (b == null) return;
                CACHE.put(key, b);
                MAIN.post(new Runnable() {
                    public void run() {
                        if (key.equals(view.getTag())) view.setImageBitmap(b);
                    }
                });
            }
        });
    }

    static Bitmap frame(File file, int px) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(file.getPath());
            Bitmap b = r.getFrameAtTime(1000000);
            return b == null ? null : ThumbnailUtils.extractThumbnail(b, px, px);
        } catch (Exception e) {
            return null;
        } finally {
            try {
                r.release();
            } catch (Exception ignored) {
            }
        }
    }

    static Bitmap decode(File file, int px) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= px) sample *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeFile(file.getPath(), o);
            if (b == null) return null;
            Matrix m = new Matrix();
            int orientation = new ExifInterface(file.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            if (orientation == 2) m.setScale(-1, 1);
            if (orientation == 3) m.setRotate(180);
            if (orientation == 4) m.setScale(1, -1);
            if (orientation == 5) {
                m.setRotate(90);
                m.postScale(-1, 1);
            }
            if (orientation == 6) m.setRotate(90);
            if (orientation == 7) {
                m.setRotate(270);
                m.postScale(-1, 1);
            }
            if (orientation == 8) m.setRotate(270);
            return m.isIdentity() ? b : Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }
}
