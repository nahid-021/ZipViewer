package android.hardware.biometrics;

public class BiometricPrompt {
    public static class AuthenticationResult {
    }

    public abstract static class AuthenticationCallback {
        public void onAuthenticationSucceeded(AuthenticationResult result) {
        }

        public void onAuthenticationError(int code, CharSequence message) {
        }
    }

    public static class Builder {
        public Builder(android.content.Context context) {
        }

        public Builder setTitle(CharSequence title) {
            return this;
        }

        public Builder setDeviceCredentialAllowed(boolean allowed) {
            return this;
        }

        public BiometricPrompt build() {
            return null;
        }
    }

    public void authenticate(android.os.CancellationSignal cancel, java.util.concurrent.Executor executor, AuthenticationCallback callback) {
    }
}
