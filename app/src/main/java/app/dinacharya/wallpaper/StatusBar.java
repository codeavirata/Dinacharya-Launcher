package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;

/**
 * Keeps the notification shade and quick settings away while Monk mode runs. Two things work together, because Android gives an ordinary app no
 * plain way to switch the shade off:
 * - Screen pinning ({@link #pin}): the one thing that really turns the status bar, the shade and the navigation keys off for an app. Android asks the
 *   person once for each time it starts ("Start" or "Cancel"), and the phone's own way out (hold Back and Overview, or switch off) remains.
 * - Closing it again ({@link #collapse}): when the shade opens anyway (pinning was declined or the phone does not allow it), it is closed again within
 *   a moment (the screen loses focus when it is pulled down, and the watcher sees the system's own screen in front).
 * Never throws.
 */
final class StatusBar {
    private static String pinnedFor = "";

    private StatusBar() {
    }

    /**
     * Asks Android to pin the screen to Monk mode: no status bar, no shade, no home or recents keys. Asked once for each run (a person who said
     * Cancel is not asked again for the same run). Does nothing when the screen is pinned already.
     */
    static void pin(Activity a, String runKey) {
        try {
            String key = runKey == null ? "" : runKey;
            if (key.equals(pinnedFor)) return;
            ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null && am.getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE) {
                pinnedFor = key;
                return;
            }
            pinnedFor = key;
            a.startLockTask();
        } catch (RuntimeException e) {
            CrashLog.note(a, "monk pin", e);
        }
    }

    /** Lets go of the pinned screen when Monk mode is over. */
    static void unpin(Activity a) {
        try {
            ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null && am.getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE) a.stopLockTask();
        } catch (RuntimeException e) {
            // not pinned (or not by this app): nothing to let go of
        }
    }

    @SuppressWarnings({"JavaReflectionMemberAccess", "deprecation"})
    static void collapse(Context c) {
        try {
            Object sb = c.getSystemService("statusbar");
            if (sb != null) {
                Class<?> k = Class.forName("android.app.StatusBarManager");
                try {
                    k.getMethod("collapsePanels").invoke(sb);
                    return;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    k.getMethod("collapse").invoke(sb);   // the older name
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // this phone does not allow it: the broadcast below is the other way
        }
        try {
            c.sendBroadcast(new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));   // closes the shade on older Android; later versions ignore it
        } catch (RuntimeException e) {
            // nothing more can be done
        }
    }
}
