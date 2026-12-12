package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.Intent;

/**
 * Shuts the notification shade and quick settings while Monk mode runs. Android gives an ordinary app no way to switch the shade off, so it is closed
 * again as soon as it opens (the screen loses focus when it is pulled down, and the watcher sees the system's own screen in front). Never throws.
 */
final class StatusBar {
    private StatusBar() {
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
