package app.dinacharya.wallpaper;

/**
 * What the anonymous usage numbers (Firebase Analytics) may hold. A short fixed list: the events and the one value each may carry.
 * Nothing the person writes, no names of apps, routines, slots or groups, and no times ever go in. Pure Java, so it is tested on a computer.
 */
final class TelemetryRules {
    /** Collection is on from the start; the person can switch it off in Settings (Support). */
    static final boolean DEFAULT_ON = true;

    /** The way in, each told once for an install: the welcome was seen, features were chosen, the setup was finished, Dinacharya became the home app. */
    static final String SETUP_STARTED = "setup_started";
    static final String FEATURES_CHOSEN = "features_chosen";
    static final String SETUP_DONE = "setup_done";
    static final String HOME_SET = "home_set";
    static final String PRO_PAGE = "pro_page_opened";
    static final String PRO_BOUGHT = "pro_bought";
    static final String PARAM_PLAN = "plan";
    static final String PLAN_LIFETIME = "lifetime";
    static final String PLAN_MONTHLY = "monthly";

    private TelemetryRules() {
    }

    static boolean eventAllowed(String name) {
        return once(name) || PRO_PAGE.equals(name) || PRO_BOUGHT.equals(name);
    }

    /** The events that are told only the first time they happen. */
    static boolean once(String name) {
        return SETUP_STARTED.equals(name) || FEATURES_CHOSEN.equals(name) || SETUP_DONE.equals(name) || HOME_SET.equals(name);
    }

    /** Only installs from Google Play are counted: not the developer's own builds, and not the test phones of Google and of the build server. */
    static boolean counted(String installer, boolean debuggable, boolean testLab) {
        return "com.android.vending".equals(installer) && !debuggable && !testLab;
    }

    /** The plan value for an event, or null when the value is not one of the two plans (then the event goes without it). */
    static String planValue(String plan) {
        return PLAN_LIFETIME.equals(plan) || PLAN_MONTHLY.equals(plan) ? plan : null;
    }

    /** Whether collection should run, given what was saved (-1 = nothing saved yet). */
    static boolean collect(int saved) {
        return saved < 0 ? DEFAULT_ON : saved == 1;
    }
}
