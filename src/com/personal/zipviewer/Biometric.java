package com.personal.zipviewer;

import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.Executor;

final class Biometric {
    static void ask(final LockActivity activity) {
        final Handler handler = new Handler(Looper.getMainLooper());
        Executor main = new Executor() {
            public void execute(Runnable r) {
                handler.post(r);
            }
        };
        new BiometricPrompt.Builder(activity)
                .setTitle("Unlock ZIP Viewer")
                .setDeviceCredentialAllowed(true)
                .build()
                .authenticate(new CancellationSignal(), main, new BiometricPrompt.AuthenticationCallback() {
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        activity.result(true);
                    }

                    public void onAuthenticationError(int code, CharSequence message) {
                        activity.result(false);
                    }
                });
    }
}
