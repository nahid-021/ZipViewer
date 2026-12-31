package com.personal.zipviewer;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class LockActivity extends Activity {
    private static final int CREDENTIAL = 3;
    private boolean asked;
    private boolean showing;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) asked = state.getBoolean("asked");
        LinearLayout page = Ui.column(this);
        page.setGravity(Gravity.CENTER);
        TextView title = Ui.text(this, "ZIP Viewer is locked", 22, Ui.TEXT, true);
        title.setGravity(Gravity.CENTER);
        page.addView(title);
        TextView button = Ui.button(this, "Unlock", true);
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ask();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(this, 24);
        page.addView(button, lp);
        setContentView(page);
    }

    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus && !asked) {
            asked = true;
            ask();
        }
    }

    private void ask() {
        if (showing) return;
        if (Build.VERSION.SDK_INT >= 29) {
            showing = true;
            Biometric.ask(this);
        } else {
            Intent i = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).createConfirmDeviceCredentialIntent("Unlock ZIP Viewer", null);
            if (i != null) {
                showing = true;
                startActivityForResult(i, CREDENTIAL);
            }
        }
    }

    void result(boolean ok) {
        showing = false;
        if (ok) {
            Lock.unlock();
            finish();
        }
    }

    protected void onActivityResult(int request, int code, Intent data) {
        if (request == CREDENTIAL) result(code == RESULT_OK);
    }

    protected void onStop() {
        super.onStop();
        if (Build.VERSION.SDK_INT >= 29) showing = false;
    }

    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("asked", asked);
    }

    public void onBackPressed() {
        moveTaskToBack(true);
    }
}
