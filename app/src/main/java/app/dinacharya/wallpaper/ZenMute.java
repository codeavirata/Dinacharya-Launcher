package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/**
 * "Mute all notifications during Zen Space": while it runs, Do Not Disturb lets only alarms through (calls, messages and app alerts are held), and
 * what it was before is put back when Zen Space ends. Needs Do Not Disturb access, which Android asks the person to give once.
 */
final class ZenMute {
    private ZenMute() {
    }

    static boolean hasAccess(Context c) {
        try {
            return Quiet.hasAccess(c);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Opens Android's page for Do Not Disturb access. */
    static void askAccess(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        } catch (RuntimeException e) {
            Lang.toast(a, "Open Settings, Apps, Special access, Do Not Disturb access", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** Holds the notifications. Returns the filter that was set before (to give to {@link #off}), or -1 when nothing was changed. */
    static int on(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null || !nm.isNotificationPolicyAccessGranted()) return -1;
            int before = nm.getCurrentInterruptionFilter();
            if (before < 1 || before == NotificationManager.INTERRUPTION_FILTER_ALARMS || before == NotificationManager.INTERRUPTION_FILTER_NONE) return -1;
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS);
            return before;
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen mute", e);
            return -1;
        }
    }

    /** Puts back what {@link #on} replaced (nothing when it changed nothing). */
    static void off(Context c, int before) {
        if (before < 1) return;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.isNotificationPolicyAccessGranted()) nm.setInterruptionFilter(before);
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen unmute", e);
        }
    }
}
