package com.personal.zipviewer;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class Sheet {
    static final int DANGER = 0xFFFF7A7A;
    private final Activity activity;
    private final Dialog dialog;
    private final LinearLayout body;

    Sheet(Activity a, String title, String subtitle) {
        activity = a;
        dialog = new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 16));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Ui.CARD);
        float r = Ui.dp(a, 28);
        shape.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        body.setBackground(shape);
        View handle = new View(a);
        handle.setBackground(Ui.round(a, 0xFF4A5162, 3));
        LinearLayout.LayoutParams h = new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 4));
        h.gravity = Gravity.CENTER_HORIZONTAL;
        h.bottomMargin = Ui.dp(a, 14);
        body.addView(handle, h);
        TextView name = Ui.line(a, title, 17, Ui.TEXT, true);
        name.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
        body.addView(name);
        TextView sub = Ui.line(a, subtitle, 13, Ui.MUTED, false);
        sub.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 10));
        body.addView(sub);
    }

    Sheet add(int icon, String label, int color, final Runnable action) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(activity, 12), Ui.dp(activity, 14), Ui.dp(activity, 12), Ui.dp(activity, 14));
        row.setBackground(Ui.pressable(activity, Ui.CARD, 16));
        ImageView image = new ImageView(activity);
        if (icon != 0) image.setImageResource(icon);
        image.setColorFilter(color);
        row.addView(image, new LinearLayout.LayoutParams(Ui.dp(activity, 24), Ui.dp(activity, 24)));
        TextView text = Ui.text(activity, label, 16, color, false);
        text.setPadding(Ui.dp(activity, 18), 0, 0, 0);
        row.addView(text);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                action.run();
            }
        });
        body.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return this;
    }

    void show() {
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(body);
        dialog.setContentView(scroll);
        Window w = dialog.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        dialog.show();
        int width = Math.min(activity.getResources().getDisplayMetrics().widthPixels, Ui.dp(activity, 560));
        w.setLayout(width, -2);
    }
}
