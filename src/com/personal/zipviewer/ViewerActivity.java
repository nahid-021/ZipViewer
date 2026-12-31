package com.personal.zipviewer;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ViewerActivity extends LockedActivity implements Pager.Source {
    private final List<File> media = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Pager pager;
    private LinearLayout top;
    private LinearLayout bottom;
    private LinearLayout center;
    private TextView title;
    private TextView counter;
    private TextView now;
    private TextView total;
    private TextView speed;
    private TextView hint;
    private ImageView play;
    private ImageView unlock;
    private SeekBar seek;
    private String keep;
    private boolean chrome = true;
    private boolean touchLocked;
    private boolean manualRotation;
    private boolean resumed;

    private final Runnable hide = new Runnable() {
        public void run() {
            VideoPage v = video();
            if (v != null && v.playing) {
                chrome = false;
                showChrome();
            }
        }
    };

    private final Runnable clearHint = new Runnable() {
        public void run() {
            hint.setVisibility(View.GONE);
        }
    };

    private final Runnable tick = new Runnable() {
        public void run() {
            update();
            handler.postDelayed(this, 300);
        }
    };

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String dir = getIntent().getStringExtra("dir");
        keep = state != null ? state.getString("path") : getIntent().getStringExtra("path");
        if (dir != null) {
            for (File f : Library.load(new File(Library.root(this), dir)).files) {
                if (Kind.image(f) || Kind.video(f)) media.add(f);
            }
        }
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(0xFF000000);
        setContentView(page);
        if (media.isEmpty()) {
            finish();
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        int start = 0;
        for (int i = 0; i < media.size(); i++) if (media.get(i).getPath().equals(keep)) start = i;

        top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackground(fade(GradientDrawable.Orientation.TOP_BOTTOM));
        top.setPadding(Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 32));
        top.addView(icon(R.drawable.ic_back, "Back", 48, new Runnable() {
            public void run() {
                finish();
            }
        }));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        title = Ui.line(this, "", 16, Ui.TEXT, true);
        counter = Ui.line(this, "", 12, Ui.MUTED, false);
        titles.addView(title);
        titles.addView(counter);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(icon(R.drawable.ic_rotate, "Rotate", 48, new Runnable() {
            public void run() {
                rotate();
            }
        }));
        top.addView(icon(R.drawable.ic_more, "Options", 48, new Runnable() {
            public void run() {
                options();
            }
        }));

        center = new LinearLayout(this);
        center.setGravity(Gravity.CENTER);
        center.addView(icon(R.drawable.ic_rewind, "Back 10 seconds", 56, new Runnable() {
            public void run() {
                jump(-1);
            }
        }));
        play = icon(R.drawable.ic_pause, "Play or pause", 76, new Runnable() {
            public void run() {
                togglePlay();
            }
        });
        play.setBackground(Ui.pressable(this, 0xE68AA4FF, 38));
        play.setColorFilter(Ui.BG);
        LinearLayout.LayoutParams pp = (LinearLayout.LayoutParams) play.getLayoutParams();
        pp.leftMargin = pp.rightMargin = Ui.dp(this, 28);
        center.addView(play);
        center.addView(icon(R.drawable.ic_forward, "Forward 10 seconds", 56, new Runnable() {
            public void run() {
                jump(1);
            }
        }));

        bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setBackground(fade(GradientDrawable.Orientation.BOTTOM_TOP));
        bottom.setPadding(Ui.dp(this, 12), Ui.dp(this, 32), Ui.dp(this, 12), Ui.dp(this, 16));
        LinearLayout times = new LinearLayout(this);
        times.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        now = Ui.text(this, "0:00", 13, Ui.TEXT, true);
        total = Ui.text(this, "0:00", 13, Ui.MUTED, false);
        total.setGravity(Gravity.RIGHT);
        times.addView(now, new LinearLayout.LayoutParams(0, -2, 1));
        times.addView(total, new LinearLayout.LayoutParams(0, -2, 1));
        bottom.addView(times);
        seek = new SeekBar(this);
        seek.setProgressTintList(ColorStateList.valueOf(Ui.ACCENT));
        seek.setThumbTintList(ColorStateList.valueOf(Ui.ACCENT));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(0x66FFFFFF));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                if (fromUser && video() != null) video().seek(value);
            }

            public void onStartTrackingTouch(SeekBar s) {
                handler.removeCallbacks(hide);
            }

            public void onStopTrackingTouch(SeekBar s) {
                scheduleHide();
            }
        });
        bottom.addView(seek, new LinearLayout.LayoutParams(-1, Ui.dp(this, 40)));
        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.addView(icon(R.drawable.ic_lock, "Lock touch", 48, new Runnable() {
            public void run() {
                setTouchLock(true);
            }
        }));
        View gap = new View(this);
        tools.addView(gap, new LinearLayout.LayoutParams(0, 1, 1));
        speed = Ui.text(this, "1x", 15, Ui.TEXT, true);
        speed.setGravity(Gravity.CENTER);
        speed.setBackground(Ui.pressable(this, 0x00000000, 24));
        speed.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickSpeed();
            }
        });
        tools.addView(speed, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 48)));
        tools.addView(icon(R.drawable.ic_fit, "Fit or fill", 48, new Runnable() {
            public void run() {
                if (video() != null) showHint(video().toggleFill() ? "Fill screen" : "Fit to screen");
                scheduleHide();
            }
        }));
        bottom.addView(tools);

        unlock = icon(R.drawable.ic_unlock, "Unlock touch", 56, new Runnable() {
            public void run() {
                setTouchLock(false);
            }
        });
        unlock.setBackground(Ui.pressable(this, 0xCC1A1D24, 28));
        unlock.setVisibility(View.GONE);

        hint = Ui.text(this, "", 15, Ui.TEXT, true);
        hint.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 10));
        hint.setBackground(Ui.round(this, 0xCC1A1D24, 24));
        hint.setVisibility(View.GONE);

        top.setClickable(true);
        bottom.setClickable(true);
        pager = new Pager(this, this, start);
        page.addView(pager, new FrameLayout.LayoutParams(-1, -1));
        page.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        page.addView(center, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        page.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        hp.topMargin = Ui.dp(this, 96);
        page.addView(hint, hp);
        FrameLayout.LayoutParams up = new FrameLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56), Gravity.CENTER_VERTICAL | Gravity.LEFT);
        up.leftMargin = Ui.dp(this, 24);
        page.addView(unlock, up);
        shown(start, pager.current());
    }

    private GradientDrawable fade(GradientDrawable.Orientation direction) {
        return new GradientDrawable(direction, new int[]{0xCC000000, 0x00000000});
    }

    private ImageView icon(int res, String label, int size, final Runnable action) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setContentDescription(label);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = Ui.dp(this, size / 4);
        v.setPadding(pad, pad, pad, pad);
        v.setBackground(Ui.pressable(this, 0x00000000, size / 2));
        v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, size), Ui.dp(this, size)));
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                action.run();
            }
        });
        return v;
    }

    private VideoPage video() {
        View v = pager == null ? null : pager.current();
        return v instanceof VideoPage ? (VideoPage) v : null;
    }

    public int count() {
        return media.size();
    }

    public View create(int position) {
        final File file = media.get(position);
        if (Kind.video(file)) {
            return new VideoPage(this, file, new VideoPage.Listener() {
                public void tap() {
                    if (touchLocked) {
                        unlock.setVisibility(unlock.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                    } else {
                        togglePlay();
                    }
                }

                public void skip(int step) {
                    jump(step);
                }

                public void hint(String text) {
                    showHint(text);
                }

                public void sized(VideoPage page) {
                    if (page == video() && !manualRotation) orient(page.videoWidth() > page.videoHeight());
                }

                public boolean touchLocked() {
                    return touchLocked;
                }
            });
        }
        final ZoomView view = new ZoomView(this, new Runnable() {
            public void run() {
                chrome = !chrome;
                showChrome();
            }
        });
        new Thread(new Runnable() {
            public void run() {
                final Bitmap b = Thumbs.decode(file, 2048);
                runOnUiThread(new Runnable() {
                    public void run() {
                        view.show(b);
                        if (b == null) Toast.makeText(ViewerActivity.this, "Cannot show " + file.getName(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
        return view;
    }

    public boolean canSwipe(View page) {
        if (touchLocked) return false;
        return !(page instanceof ZoomView) || !((ZoomView) page).zoomed();
    }

    public void shown(int position, View page) {
        if (pager == null) return;
        keep = media.get(position).getPath();
        title.setText(media.get(position).getName());
        counter.setText((position + 1) + " of " + media.size());
        for (int i = 0; i < pager.getChildCount(); i++) {
            View child = pager.getChildAt(i);
            if (child != page && child instanceof VideoPage) {
                ((VideoPage) child).activate(false);
                ((VideoPage) child).reset();
            }
            if (child != page && child instanceof ZoomView) ((ZoomView) child).reset();
        }
        manualRotation = false;
        if (!(page instanceof VideoPage)) setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        speed.setText("1x");
        activate();
        chrome = true;
        showChrome();
        hint.setVisibility(View.GONE);
        scheduleHide();
    }

    public void removed(View page) {
        if (page instanceof VideoPage) ((VideoPage) page).activate(false);
    }

    private void orient(boolean landscape) {
        setRequestedOrientation(landscape ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
    }

    private void rotate() {
        manualRotation = true;
        orient(getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE);
        scheduleHide();
    }

    private void activate() {
        VideoPage v = video();
        if (v != null) v.activate(resumed && !Lock.locked(this));
    }

    private void togglePlay() {
        VideoPage v = video();
        if (v == null) return;
        v.toggle();
        chrome = !v.playing;
        showChrome();
        update();
    }

    private void jump(int step) {
        VideoPage v = video();
        if (v == null) return;
        v.seek(v.position() + step * 10000);
        showHint(step > 0 ? "+10 seconds" : "-10 seconds");
        scheduleHide();
        update();
    }

    private void showHint(String text) {
        hint.setText(text);
        hint.setVisibility(View.VISIBLE);
        handler.removeCallbacks(clearHint);
        handler.postDelayed(clearHint, 800);
    }

    private void scheduleHide() {
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, 3000);
    }

    private void setTouchLock(boolean on) {
        touchLocked = on;
        unlock.setVisibility(on ? View.VISIBLE : View.GONE);
        chrome = !on;
        showChrome();
        if (on) showHint("Touch locked");
        else scheduleHide();
    }

    private void showChrome() {
        boolean visible = chrome && !touchLocked;
        top.setVisibility(visible ? View.VISIBLE : View.GONE);
        bottom.setVisibility(visible && video() != null ? View.VISIBLE : View.GONE);
        center.setVisibility(visible && video() != null ? View.VISIBLE : View.GONE);
    }

    private void pickSpeed() {
        final VideoPage v = video();
        if (v == null) return;
        handler.removeCallbacks(hide);
        Sheet sheet = new Sheet(this, "Playback speed", "Current: " + label(v.speed()));
        for (final float value : new float[]{0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f}) {
            sheet.add(0, label(value), value == v.speed() ? Ui.ACCENT : Ui.TEXT, new Runnable() {
                public void run() {
                    v.speed(value);
                    speed.setText(label(value));
                    scheduleHide();
                }
            });
        }
        sheet.show();
    }

    private static String label(float value) {
        return (value == (int) value ? String.valueOf((int) value) : String.valueOf(value)) + "x";
    }

    private void options() {
        final int index = pager.index();
        if (video() != null && video().playing) togglePlay();
        Actions.menu(this, media.get(index), new Actions.Changed() {
            public void done(File result) {
                if (result != null) keep = result.getPath();
                else if (media.size() > 1) keep = media.get(index + 1 < media.size() ? index + 1 : index - 1).getPath();
                getIntent().putExtra("path", keep);
                recreate();
            }
        });
    }

    private void update() {
        VideoPage v = video();
        if (v == null) return;
        seek.setMax(v.duration());
        seek.setProgress(v.position());
        now.setText(clock(v.position()));
        total.setText(clock(v.duration()));
        play.setImageResource(v.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    private static String clock(int ms) {
        int s = ms / 1000;
        return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }

    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    protected void onActivityResult(int request, int result, Intent data) {
        Actions.result(this, request, result, data);
    }

    protected void onResume() {
        super.onResume();
        resumed = true;
        if (pager == null) return;
        activate();
        handler.post(tick);
        scheduleHide();
    }

    protected void onPause() {
        super.onPause();
        resumed = false;
        handler.removeCallbacks(tick);
        handler.removeCallbacks(hide);
        if (video() != null) video().activate(false);
    }

    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("path", keep);
    }
}
