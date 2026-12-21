package app.dinacharya.wallpaper;

import android.content.Context;

/** Which way the app is used (see {@link AppMode}), as it is saved. Nothing saved is Routine, so everyone who had the app before is unchanged. */
final class Modes {
    static final String PREF = "app_mode";

    private Modes() {
    }

    static int get(Context c) {
        try {
            return AppMode.parse(Store.prefs(c).getString(PREF, null));
        } catch (RuntimeException e) {
            return AppMode.ROUTINE;
        }
    }

    static boolean simple(Context c) {
        return get(c) == AppMode.SIMPLE;
    }

    /** False in Simple: no alarm is set, none rings, and no day report is made. */
    static boolean schedules(Context c) {
        return AppMode.schedules(get(c));
    }

    static void set(Context c, int mode) {
        Store.prefs(c).edit().putString(PREF, AppMode.name(mode)).apply();
    }
}
