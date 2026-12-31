package com.personal.zipviewer;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.File;

final class VideoPage extends FrameLayout implements TextureView.SurfaceTextureListener {
    interface Listener {
        void tap();

        void skip(int step);

        void hint(String text);

        void sized(VideoPage page);

        boolean touchLocked();
    }

    private final Listener listener;
    private final File file;
    private final TextureView texture;
    private final ImageView poster;
    private final TextView error;
    private final GestureDetector gestures;
    private final AudioManager audio;
    private final SharedPreferences resume;
    private MediaPlayer player;
    private Surface surface;
    private boolean prepared;
    private boolean active;
    private boolean fill;
    private boolean holding;
    private boolean adjusting;
    private float startValue;
    private float speed = 1;
    private int position;
    boolean playing = true;

    VideoPage(final Context c, File file, final Listener listener) {
        super(c);
        this.file = file;
        this.listener = listener;
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        resume = c.getSharedPreferences("resume", Context.MODE_PRIVATE);
        position = resume.getInt(file.getPath(), 0);
        texture = new TextureView(c);
        texture.setSurfaceTextureListener(this);
        addView(texture, new LayoutParams(-1, -1));
        poster = new ImageView(c);
        poster.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(poster, new LayoutParams(-1, -1));
        Thumbs.into(poster, file, Ui.dp(c, 240));
        error = Ui.text(c, "Cannot play this video here.\nUse the menu and tap \"Open with\".", 15, Ui.TEXT, false);
        error.setGravity(Gravity.CENTER);
        error.setVisibility(GONE);
        addView(error, new LayoutParams(-1, -1));
        gestures = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            public boolean onDown(MotionEvent e) {
                return true;
            }

            public boolean onSingleTapConfirmed(MotionEvent e) {
                listener.tap();
                return true;
            }

            public boolean onDoubleTap(MotionEvent e) {
                if (!listener.touchLocked()) listener.skip(e.getX() < getWidth() / 2f ? -1 : 1);
                return true;
            }

            public void onLongPress(MotionEvent e) {
                if (listener.touchLocked() || !isPlaying()) return;
                holding = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                apply(2);
                listener.hint("2x speed");
            }

            public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                if (a == null || listener.touchLocked() || holding) return false;
                float moved = a.getY() - b.getY();
                boolean right = a.getX() > getWidth() / 2f;
                if (!adjusting) {
                    if (Math.abs(moved) < Ui.dp(c, 24) || Math.abs(moved) < Math.abs(b.getX() - a.getX())) return false;
                    adjusting = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    startValue = right ? volume() : brightness();
                }
                float value = Math.max(0, Math.min(1, startValue + moved / (getHeight() * 0.7f)));
                if (right) {
                    int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(value * max), 0);
                } else {
                    WindowManager.LayoutParams p = ((Activity) c).getWindow().getAttributes();
                    p.screenBrightness = Math.max(0.01f, value);
                    ((Activity) c).getWindow().setAttributes(p);
                }
                listener.hint((right ? "Volume " : "Brightness ") + Math.round(value * 100) + "%");
                return true;
            }
        });
    }

    private float volume() {
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    }

    private float brightness() {
        float b = ((Activity) getContext()).getWindow().getAttributes().screenBrightness;
        return b < 0 ? 0.5f : b;
    }

    public boolean onTouchEvent(MotionEvent e) {
        gestures.onTouchEvent(e);
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (holding) apply(speed);
            holding = false;
            adjusting = false;
        }
        return true;
    }

    void activate(boolean on) {
        active = on;
        if (on) open();
        else close();
    }

    void reset() {
        position = resume.getInt(file.getPath(), 0);
        playing = true;
        speed = 1;
    }

    private void open() {
        if (!active || surface == null || player != null) return;
        try {
            player = new MediaPlayer();
            player.setSurface(surface);
            player.setDataSource(file.getPath());
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer p) {
                    prepared = true;
                    fit();
                    listener.sized(VideoPage.this);
                    p.seekTo(position > 0 ? position : 1);
                    if (playing) start();
                }
            });
            player.setOnInfoListener(new MediaPlayer.OnInfoListener() {
                public boolean onInfo(MediaPlayer p, int what, int extra) {
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) poster.setVisibility(GONE);
                    return false;
                }
            });
            player.setOnSeekCompleteListener(new MediaPlayer.OnSeekCompleteListener() {
                public void onSeekComplete(MediaPlayer p) {
                    poster.setVisibility(GONE);
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer p) {
                    playing = false;
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer p, int what, int extra) {
                    failed();
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            failed();
        }
    }

    private void start() {
        player.start();
        apply(speed);
    }

    private void apply(float value) {
        if (!prepared || !player.isPlaying()) return;
        try {
            player.setPlaybackParams(new PlaybackParams().setSpeed(value));
        } catch (Exception e) {
            listener.hint("Speed not supported");
        }
    }

    private void failed() {
        prepared = false;
        poster.setVisibility(GONE);
        error.setVisibility(View.VISIBLE);
    }

    private void close() {
        if (player == null) return;
        if (prepared) {
            position = player.getCurrentPosition();
            boolean middle = position > 5000 && position < player.getDuration() - 5000;
            resume.edit().putInt(file.getPath(), middle ? position : 0).apply();
        }
        player.release();
        player = null;
        prepared = false;
        holding = false;
        poster.setVisibility(VISIBLE);
    }

    private void fit() {
        if (player == null || !prepared) return;
        float vw = player.getVideoWidth(), vh = player.getVideoHeight();
        float w = texture.getWidth(), h = texture.getHeight();
        if (vw == 0 || vh == 0 || w == 0 || h == 0) return;
        float s = fill ? Math.max(w / vw, h / vh) : Math.min(w / vw, h / vh);
        Matrix m = new Matrix();
        m.setScale(vw * s / w, vh * s / h, w / 2, h / 2);
        texture.setTransform(m);
        texture.invalidate();
    }

    boolean toggleFill() {
        fill = !fill;
        fit();
        return fill;
    }

    int videoWidth() {
        return prepared ? player.getVideoWidth() : 0;
    }

    int videoHeight() {
        return prepared ? player.getVideoHeight() : 0;
    }

    float speed() {
        return speed;
    }

    void speed(float value) {
        speed = value;
        apply(value);
    }

    void toggle() {
        if (!prepared) return;
        playing = !player.isPlaying();
        if (playing) start();
        else player.pause();
    }

    void seek(int ms) {
        if (!prepared) return;
        position = Math.max(0, Math.min(player.getDuration(), ms));
        player.seekTo(position);
    }

    int position() {
        return prepared ? player.getCurrentPosition() : position;
    }

    int duration() {
        return prepared ? Math.max(0, player.getDuration()) : 0;
    }

    boolean isPlaying() {
        return prepared && player.isPlaying();
    }

    public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) {
        surface = new Surface(t);
        open();
    }

    public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) {
        fit();
    }

    public boolean onSurfaceTextureDestroyed(SurfaceTexture t) {
        close();
        if (surface != null) surface.release();
        surface = null;
        return true;
    }

    public void onSurfaceTextureUpdated(SurfaceTexture t) {
    }
}
