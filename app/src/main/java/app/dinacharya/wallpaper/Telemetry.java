package app.dinacharya.wallpaper;

import android.content.Context;
import android.os.Bundle;

import com.google.firebase.analytics.FirebaseAnalytics;

/**
 * Anonymous usage numbers through Firebase Analytics: a few fixed events ({@link TelemetryRules}), on from the start with a switch in
 * Settings. Nothing the person writes and no app, routine or slot names are ever sent. Without the Firebase file in the project
 * (google-services.json), Firebase is not set up, every call here does nothing, and the app works as before.
 */
final class Telemetry {
    private static final String K_SHARE = "share_usage";   // 1 on, 0 off, missing = the default
    private static boolean applied;

    private Telemetry() {
    }

    static boolean enabled(Context c) {
        try {
            return TelemetryRules.collect(Store.prefs(c).getInt(K_SHARE, -1));
        } catch (RuntimeException e) {
            return false;
        }
    }

    static void setEnabled(Context c, boolean on) {
        try {
            Store.prefs(c).edit().putInt(K_SHARE, on ? 1 : 0).apply();
            applied = false;
            apply(c);
        } catch (RuntimeException e) {
            CrashLog.note(c, "usage numbers switch", e);
        }
    }

    /** Tells Firebase whether it may collect, as the person chose. Collection is off in the manifest until this runs. */
    static synchronized void apply(Context c) {
        if (applied) return;
        try {
            FirebaseAnalytics.getInstance(c.getApplicationContext()).setAnalyticsCollectionEnabled(enabled(c));
            applied = true;
        } catch (RuntimeException | LinkageError e) {
            // Firebase is not set up (no google-services.json): nothing to do.
        }
    }

    static void log(Context c, String event) {
        log(c, event, null);
    }

    static void log(Context c, String event, String plan) {
        if (!TelemetryRules.eventAllowed(event) || !enabled(c)) return;
        try {
            apply(c);
            Bundle b = new Bundle();
            String p = TelemetryRules.planValue(plan);
            if (p != null) b.putString(TelemetryRules.PARAM_PLAN, p);
            FirebaseAnalytics.getInstance(c.getApplicationContext()).logEvent(event, b);
        } catch (RuntimeException | LinkageError e) {
            // Firebase is not set up: nothing to do.
        }
    }
}
