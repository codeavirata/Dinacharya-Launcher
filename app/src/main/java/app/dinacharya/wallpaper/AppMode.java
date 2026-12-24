package app.dinacharya.wallpaper;

/**
 * The two ways to use the app. <b>Routine</b> (shown as "Minimalist with routine") is the app as it has always been: a day made of slots, alarms that ask, reports.
 * <b>Simple</b> (shown as "Minimalist only") is a quiet launcher: the time, a few app names and a calm wallpaper, and nothing scheduled: no alarms, no slots, no reports, and no Routine or
 * Insights tab. Nothing is deleted when the mode is switched; Simple only sets the routine aside, and Routine brings it back.
 * Uses no Android classes.
 */
public final class AppMode {
    public static final int ROUTINE = 0, SIMPLE = 1;

    /** The tabs of the dashboard, in the numbers {@link MainActivity} uses. */
    public static final int TAB_HOME = 0, TAB_ROUTINE = 1, TAB_CIRCLE = 2, TAB_INSIGHTS = 3, TAB_BACKUP = 4, TAB_SETTINGS = 5;
    public static final int TABS = 6;

    private AppMode() {
    }

    /** What is saved for a mode. */
    public static String name(int mode) {
        return mode == SIMPLE ? "simple" : "routine";
    }

    /** The mode for a saved text. Nothing saved (everyone who had the app before this was added) or anything unknown is Routine, as before. */
    public static int parse(String saved) {
        return "simple".equals(saved) ? SIMPLE : ROUTINE;
    }

    public static boolean simple(int mode) {
        return mode == SIMPLE;
    }

    /**
     * Whether a tab is on the bottom bar. Routine has Home, Routine, Circle, Insights and Settings, and its Backup is a page of Settings. Simple has
     * Home, Backup and Settings: the others are about the day's slots.
     */
    public static boolean shows(int mode, int tab) {
        if (tab < 0 || tab >= TABS) return false;
        if (mode != SIMPLE) return tab != TAB_BACKUP;
        return tab != TAB_ROUTINE && tab != TAB_CIRCLE && tab != TAB_INSIGHTS;
    }

    /** The tab that is lit while the page of {@code tab} is open. */
    public static int lit(int mode, int tab) {
        return tab == TAB_BACKUP && !shows(mode, tab) ? TAB_SETTINGS : tab;
    }

    /** The tab to open for a wish to open {@code tab}: that tab when this mode has it, Home when it does not. */
    public static int landing(int mode, int tab) {
        return shows(mode, tab) || tab == TAB_BACKUP ? tab : TAB_HOME;
    }

    /** How many tabs the bottom bar has. */
    public static int count(int mode) {
        int n = 0;
        for (int t = 0; t < TABS; t++) if (shows(mode, t)) n++;
        return n;
    }

    /**
     * The tab a sideways swipe leads to: the next one shown on that side ({@code dir} is +1 for the next, -1 for the one before), skipping
     * those this mode does not have. -1 when there is none (no wrap-around).
     */
    public static int step(int mode, int from, int dir) {
        if (dir == 0 || lit(mode, from) != from) return -1;   // Backup as a page of Settings has no neighbours
        int t = from + (dir > 0 ? 1 : -1);
        while (t >= 0 && t < TABS) {
            if (shows(mode, t)) return t;
            t += dir > 0 ? 1 : -1;
        }
        return -1;
    }

    /** Whether the day's alarms, the slot notifications and the end-of-day report may run. Only in Routine. */
    public static boolean schedules(int mode) {
        return mode != SIMPLE;
    }

    /** Whether the home screen is the minimalist one: in Simple always, in Routine only while the day is taken off and not planned again. */
    public static boolean quietHome(int mode, boolean dayOff) {
        return mode == SIMPLE || dayOff;
    }

    /** What a mode is called to the person. */
    public static String title(int mode) {
        return mode == SIMPLE ? "Minimalist only" : "Minimalist with routine";
    }

    /** One line that says what the mode is. */
    public static String about(int mode) {
        return mode == SIMPLE
                ? "A quiet launcher with a calm wallpaper. No schedule, no alarms."
                : "Your day in slots, with alarms that ask and a report on how it went.";
    }
}
