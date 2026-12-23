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

    /**
     * True when the home screen is the minimalist one (the time, the app names and the calm wallpaper): always in Minimalist only, and in
     * Minimalist with routine for the rest of a day that was taken off, until the day is planned again or is over.
     */
    static boolean quietHome(Context c) {
        return AppMode.quietHome(get(c), SlotActions.dayIsOff(c));
    }

    /** Whether times are written on a 24-hour clock: the routine's own setting, or, in Minimalist only (which has no such setting), the phone's. */
    static boolean h24(Context c) {
        return simple(c) ? android.text.format.DateFormat.is24HourFormat(c) : Store.load(c).fmt24;
    }

    /** False in Simple: no alarm is set, none rings, and no day report is made. */
    static boolean schedules(Context c) {
        return AppMode.schedules(get(c));
    }

    static void set(Context c, int mode) {
        Store.prefs(c).edit().putString(PREF, AppMode.name(mode)).apply();
    }
}
