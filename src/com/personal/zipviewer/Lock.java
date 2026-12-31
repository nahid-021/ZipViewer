package com.personal.zipviewer;

import android.app.KeyguardManager;
import android.content.Context;
import android.os.SystemClock;

final class Lock {
    private static boolean unlocked;
    private static long graceUntil;
    private static int started;

    static void expectReturn() {
        graceUntil = SystemClock.elapsedRealtime() + 120000;
    }

    static void resumed() {
        graceUntil = 0;
    }

    static void unlock() {
        unlocked = true;
    }

    static boolean locked(Context c) {
        return !unlocked && ((KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE)).isDeviceSecure();
    }

    static void started() {
        if (started++ == 0) {
            if (graceUntil != 0 && SystemClock.elapsedRealtime() > graceUntil) unlocked = false;
            graceUntil = 0;
        }
    }

    static void stopped(boolean changingConfigurations) {
        if (--started == 0 && !changingConfigurations && SystemClock.elapsedRealtime() > graceUntil) unlocked = false;
    }
}
