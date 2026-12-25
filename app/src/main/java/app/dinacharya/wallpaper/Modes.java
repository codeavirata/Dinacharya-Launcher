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

    /**
     * Minimalist only ends its own short setup with "setup done", without the questions of the routine (which features, and what each needs from
     * the phone). So the first time such a person uses Minimalist with routine, the setup is still to come.
     */
    static boolean needsSetup(Context c) {
        return needsSetup(c, null);
    }

    /** In Minimalist only: whether a switch to the routine now would open the setup. */
    static boolean firstRoutine(Context c) {
        return needsSetup(c, AppMode.name(AppMode.ROUTINE));
    }

    private static boolean needsSetup(Context c, String mode) {
        try {
            android.content.SharedPreferences p = Store.prefs(c);
            return FirstRun.setupAfterSwitch(mode != null ? mode : p.getString(PREF, null), p.getBoolean(SetupActivity.PREF_SETUP_DONE, false),
                    p.getBoolean(SetupActivity.PREF_SETUP_BEGUN, false), RoutineGuard.setupAt(c) > 0, Store.load(c).alarmOn);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * When the setup is still to come, marks it as begun and not done, so it is picked up again if it is cut short. True when it has to be
     * opened. What Minimalist only had chosen is forgotten, so the setup starts with the list of features.
     */
    static boolean startSetup(Context c) {
        if (!needsSetup(c)) return false;
        Store.prefs(c).edit().putBoolean(SetupActivity.PREF_SETUP_DONE, false).putBoolean(LauncherActivity.PREF_TOUR_DONE, false)
                .putBoolean(SetupActivity.PREF_SETUP_BEGUN, true).remove(Features.PREF_CHOSEN).apply();
        return true;
    }

    static void set(Context c, int mode) {
        Store.prefs(c).edit().putString(PREF, AppMode.name(mode)).apply();
    }
}
