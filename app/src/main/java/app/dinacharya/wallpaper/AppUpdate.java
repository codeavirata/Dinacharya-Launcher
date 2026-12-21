package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.widget.Toast;

import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;

/**
 * Updates from Google Play, inside the app (Google Play's in-app updates). The dashboard looks for a new version when it comes up
 * ({@link UpdateRules} keeps this to one look every few hours); when there is one, Google Play's own sheet offers it, the download runs in the
 * background, and the app restarts to finish it the next time the dashboard comes up, never during a Monk mode run or an alarm. The Settings
 * row looks now. On a phone where the app did not come from Google Play (a test APK) there is nothing to update from, and the row says so.
 * Nothing is sent but Google Play's own question about this app.
 */
final class AppUpdate {
    static final int REQ_UPDATE = 7403;
    private static final String KEY = "update_state";
    private static boolean busy;

    private AppUpdate() {
    }

    private static UpdateRules.State load(Context c) {
        try {
            return UpdateRules.State.parse(Store.prefs(c).getString(KEY, null));
        } catch (RuntimeException e) {
            return new UpdateRules.State();
        }
    }

    private static void save(Context c, UpdateRules.State s) {
        try {
            Store.prefs(c).edit().putString(KEY, s.serialize()).apply();
        } catch (RuntimeException e) {
            CrashLog.note(c, "update state", e);
        }
    }

    /** The words on the Settings row. */
    static String label(Context c) {
        return Lang.tr(UpdateRules.label(load(c).result));
    }

    /** The dashboard came up: look for a new version if it is time, or finish one that has been downloaded. */
    static void onDashboard(Activity a) {
        try {
            if (ZenStore.live(a) != null) return;
            UpdateRules.State s = load(a);
            boolean waiting = s.result == UpdateRules.R_DOWNLOADED;
            if (!waiting && !UpdateRules.checkDue(s, System.currentTimeMillis())) return;
            look(a, false);
        } catch (RuntimeException e) {
            CrashLog.note(a, "update check", e);
        }
    }

    /** The Settings row: look now, and say what was found. */
    static void checkNow(Activity a) {
        try {
            look(a, true);
        } catch (RuntimeException e) {
            CrashLog.note(a, "update check now", e);
        }
    }

    private static void say(Activity a, String english) {
        Toast.makeText(a, Lang.tr(english), Toast.LENGTH_LONG).show();
    }

    private static void look(final Activity a, final boolean byPerson) {
        if (busy) return;
        busy = true;
        final AppUpdateManager m = AppUpdateManagerFactory.create(a.getApplicationContext());
        m.getAppUpdateInfo().addOnSuccessListener(info -> {
            busy = false;
            if (a.isFinishing() || a.isDestroyed()) return;
            try {
                found(a, m, info, byPerson);
            } catch (RuntimeException e) {
                CrashLog.note(a, "update found", e);
            }
        }).addOnFailureListener(e -> {
            busy = false;
            UpdateRules.State s = load(a);
            s.lastCheck = System.currentTimeMillis();
            s.result = UpdateRules.R_NOT_PLAY;
            save(a, s);
            if (byPerson) say(a, "Updates come from Google Play on this phone");
        });
    }

    private static void found(Activity a, AppUpdateManager m, AppUpdateInfo info, boolean byPerson) {
        long now = System.currentTimeMillis();
        UpdateRules.State s = load(a);
        s.lastCheck = now;
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            s.result = UpdateRules.R_DOWNLOADED;
            save(a, s);
            if (byPerson || UpdateRules.finishNow(true, ZenStore.live(a) != null, false)) {
                say(a, "Update ready. The app restarts to finish it.");
                m.completeUpdate();
            }
            return;
        }
        int availability = info.updateAvailability();
        if (availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
            // a full-screen update was under way when the app was closed: carry on with it
            if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) start(a, m, info, AppUpdateType.IMMEDIATE);
            save(a, s);
            return;
        }
        if (availability == UpdateAvailability.UPDATE_AVAILABLE) {
            int priority = info.updatePriority();
            int version = info.availableVersionCode();
            int type = UpdateRules.kind(priority) == UpdateRules.IMMEDIATE ? AppUpdateType.IMMEDIATE : AppUpdateType.FLEXIBLE;
            s.result = UpdateRules.R_AVAILABLE;
            if (info.isUpdateTypeAllowed(type) && (byPerson || UpdateRules.askDue(s, now, version, priority))) {
                UpdateRules.asked(s, now, version);
                save(a, s);
                start(a, m, info, type);
                return;
            }
            save(a, s);
            return;
        }
        s.result = UpdateRules.R_CURRENT;
        save(a, s);
        if (byPerson) say(a, "You have the latest version");
    }

    private static void start(Activity a, AppUpdateManager m, AppUpdateInfo info, int type) {
        try {
            m.startUpdateFlowForResult(info, a, AppUpdateOptions.newBuilder(type).build(), REQ_UPDATE);
        } catch (Exception e) {
            CrashLog.note(a, "update flow", e);
        }
    }
}
