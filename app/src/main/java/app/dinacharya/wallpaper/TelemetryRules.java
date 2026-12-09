package app.dinacharya.wallpaper;

/**
 * What the anonymous usage numbers (Firebase Analytics) may hold. A short fixed list: the events and the one value each may carry.
 * Nothing the person writes, no names of apps, routines, slots or groups, and no times ever go in. Pure Java, so it is tested on a computer.
 */
final class TelemetryRules {
    /** Collection is on from the start; the person can switch it off in Settings (Support). */
    static final boolean DEFAULT_ON = true;

    static final String SETUP_DONE = "setup_done";
    static final String PRO_PAGE = "pro_page_opened";
    static final String PRO_BOUGHT = "pro_bought";
    static final String PARAM_PLAN = "plan";
    static final String PLAN_LIFETIME = "lifetime";
    static final String PLAN_MONTHLY = "monthly";

    private TelemetryRules() {
    }

    static boolean eventAllowed(String name) {
        return SETUP_DONE.equals(name) || PRO_PAGE.equals(name) || PRO_BOUGHT.equals(name);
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
