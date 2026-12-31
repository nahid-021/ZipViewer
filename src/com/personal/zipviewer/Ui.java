package com.personal.zipviewer;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BG = 0xFF0F1115;
    static final int CARD = 0xFF1A1D24;
    static final int ACCENT = 0xFF8AA4FF;
    static final int TEXT = 0xFFF2F4F8;
    static final int MUTED = 0xFF9AA3B2;

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    static TextView line(Context c, String s, int sp, int color, boolean bold) {
        TextView t = text(c, s, sp, color, bold);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        return t;
    }

    static Drawable round(Context c, int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radius));
        return g;
    }

    static Drawable pressable(Context c, int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), round(c, color, radius), round(c, 0xFFFFFFFF, radius));
    }

    static TextView button(Context c, String label, boolean primary) {
        TextView t = text(c, label, 15, primary ? BG : TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 22), dp(c, 14), dp(c, 22), dp(c, 14));
        t.setBackground(pressable(c, primary ? ACCENT : CARD, 28));
        return t;
    }

    static ImageView dots(Context c) {
        ImageView v = new ImageView(c);
        v.setImageResource(R.drawable.ic_more);
        v.setContentDescription("Options");
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = dp(c, 9);
        v.setPadding(pad, pad, pad, pad);
        v.setFocusable(false);
        return v;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(BG);
        return l;
    }

    static String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / 1048576.0);
        return String.format("%.2f GB", bytes / 1073741824.0);
    }
}
