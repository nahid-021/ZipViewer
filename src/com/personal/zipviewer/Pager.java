package com.personal.zipviewer;

import android.content.Context;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

final class Pager extends FrameLayout {
    interface Source {
        int count();

        View create(int position);

        boolean canSwipe(View page);

        void shown(int position, View page);

        void removed(View page);
    }

    private final Source source;
    private final SparseArray<View> pages = new SparseArray<>();
    private final int slop;
    private int index;
    private float downX;
    private float downY;
    private float offset;
    private boolean dragging;
    private boolean blocked;
    private boolean settling;
    private VelocityTracker velocity;

    Pager(Context c, Source source, int start) {
        super(c);
        this.source = source;
        index = start;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        fill();
    }

    int index() {
        return index;
    }

    View current() {
        return pages.get(index);
    }

    private void fill() {
        for (int i = pages.size() - 1; i >= 0; i--) {
            int key = pages.keyAt(i);
            if (Math.abs(key - index) > 1) {
                View v = pages.valueAt(i);
                source.removed(v);
                removeView(v);
                pages.removeAt(i);
            }
        }
        for (int i = index - 1; i <= index + 1; i++) {
            if (i >= 0 && i < source.count() && pages.get(i) == null) {
                View v = source.create(i);
                pages.put(i, v);
                addView(v, new LayoutParams(-1, -1));
            }
        }
        place();
        source.shown(index, current());
    }

    private void place() {
        for (int i = 0; i < pages.size(); i++) {
            pages.valueAt(i).setTranslationX((pages.keyAt(i) - index) * getWidth() + offset);
            pages.valueAt(i).setVisibility(getWidth() == 0 && pages.keyAt(i) != index ? INVISIBLE : VISIBLE);
        }
    }

    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        post(new Runnable() {
            public void run() {
                offset = 0;
                place();
            }
        });
    }

    public boolean onInterceptTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX();
            downY = e.getRawY();
            dragging = false;
            blocked = settling;
            return settling;
        }
        if (e.getPointerCount() > 1) blocked = true;
        if (action == MotionEvent.ACTION_MOVE && !blocked && current() != null && source.canSwipe(current())) {
            float dx = e.getRawX() - downX;
            if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(e.getRawY() - downY)) dragging = true;
        }
        return dragging;
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (settling) return true;
        if (velocity == null) velocity = VelocityTracker.obtain();
        MotionEvent raw = MotionEvent.obtain(e);
        raw.setLocation(e.getRawX(), e.getRawY());
        velocity.addMovement(raw);
        raw.recycle();
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE && dragging) {
            offset = e.getRawX() - downX;
            if ((index == 0 && offset > 0) || (index == source.count() - 1 && offset < 0)) offset /= 3;
            place();
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            velocity.computeCurrentVelocity(1000);
            float v = velocity.getXVelocity();
            velocity.recycle();
            velocity = null;
            if (dragging) {
                int step = 0;
                if (action == MotionEvent.ACTION_UP && (Math.abs(offset) > getWidth() / 3f || Math.abs(v) > Ui.dp(getContext(), 600))) {
                    step = offset < 0 ? 1 : -1;
                }
                if (index + step < 0 || index + step >= source.count()) step = 0;
                settle(step);
            }
            dragging = false;
        }
        return true;
    }

    private void settle(final int step) {
        settling = true;
        float target = -step * getWidth();
        for (int i = 0; i < pages.size(); i++) {
            pages.valueAt(i).animate().translationX((pages.keyAt(i) - index) * getWidth() + target).setDuration(180).start();
        }
        postDelayed(new Runnable() {
            public void run() {
                settling = false;
                offset = 0;
                index += step;
                if (step != 0) fill();
                else place();
            }
        }, 200);
    }
}
