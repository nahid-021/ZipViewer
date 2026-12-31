package com.personal.zipviewer;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

public class LockedActivity extends Activity {
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                Activity.class.getMethod("setRecentsScreenshotEnabled", boolean.class).invoke(this, false);
            } catch (Exception ignored) {
            }
        }
    }

    protected void onStart() {
        super.onStart();
        Lock.started();
        cover();
    }

    protected void onResume() {
        super.onResume();
        Lock.resumed();
        cover();
        if (Lock.locked(this)) startActivity(new Intent(this, LockActivity.class));
    }

    protected void onStop() {
        super.onStop();
        Lock.stopped(isChangingConfigurations());
        cover();
    }

    private void cover() {
        findViewById(android.R.id.content).setVisibility(Lock.locked(this) ? View.INVISIBLE : View.VISIBLE);
    }
}
