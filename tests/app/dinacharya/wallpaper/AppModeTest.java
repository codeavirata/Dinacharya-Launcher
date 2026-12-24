package app.dinacharya.wallpaper;

/** Which tabs each mode has, how a swipe skips the ones it has not, and what is saved. Run by tests/run-core-tests.sh. */
public final class AppModeTest {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (!ok) {
            fails++;
            System.out.println("FAIL " + what);
        }
    }

    public static void main(String[] args) {
        int R = AppMode.ROUTINE, S = AppMode.SIMPLE;

        // what is saved
        check(AppMode.parse(null) == R, "nothing saved is Routine (everyone who had the app before)");
        check(AppMode.parse("") == R && AppMode.parse("Simple ") == R && AppMode.parse("zen") == R, "anything unknown is Routine");
        check(AppMode.parse("simple") == S && AppMode.parse("routine") == R, "the two names read back");
        check(AppMode.parse(AppMode.name(S)) == S && AppMode.parse(AppMode.name(R)) == R, "a name round-trips");

        // Routine has Home, Routine, Circle, Insights and Settings
        for (int t = 0; t < AppMode.TABS; t++) check(AppMode.shows(R, t) == (t != AppMode.TAB_BACKUP), "Routine's bar, tab " + t);
        check(AppMode.count(R) == 5, "Routine has five tabs");
        check(!AppMode.shows(R, -1) && !AppMode.shows(R, AppMode.TABS), "no tab outside the range");

        // its Backup is a page of Settings: it opens, and Settings is lit
        check(AppMode.landing(R, AppMode.TAB_BACKUP) == AppMode.TAB_BACKUP, "Backup still opens in Routine");
        check(AppMode.lit(R, AppMode.TAB_BACKUP) == AppMode.TAB_SETTINGS && AppMode.lit(S, AppMode.TAB_BACKUP) == AppMode.TAB_BACKUP, "and lights Settings there, itself in Simple");
        for (int t = 0; t < AppMode.TABS; t++) if (t != AppMode.TAB_BACKUP) check(AppMode.lit(R, t) == t && AppMode.lit(S, t) == t, "other tabs light themselves: " + t);
        check(AppMode.step(R, AppMode.TAB_BACKUP, 1) == -1 && AppMode.step(R, AppMode.TAB_BACKUP, -1) == -1, "it has no neighbours to swipe to");

        // Simple has Home, Backup and Settings
        check(AppMode.shows(S, AppMode.TAB_HOME) && AppMode.shows(S, AppMode.TAB_BACKUP) && AppMode.shows(S, AppMode.TAB_SETTINGS),
                "Simple shows Home, Backup, Settings");
        check(!AppMode.shows(S, AppMode.TAB_ROUTINE) && !AppMode.shows(S, AppMode.TAB_INSIGHTS) && !AppMode.shows(S, AppMode.TAB_CIRCLE), "Simple hides Routine, Circle and Insights");
        check(AppMode.count(S) == 3, "Simple has three tabs");

        // where a wish to open a tab ends up
        check(AppMode.landing(S, AppMode.TAB_ROUTINE) == AppMode.TAB_HOME, "a wish for Routine lands on Home in Simple");
        check(AppMode.landing(S, AppMode.TAB_CIRCLE) == AppMode.TAB_HOME, "and so does one for Circle");
        check(AppMode.landing(S, AppMode.TAB_INSIGHTS) == AppMode.TAB_HOME, "a wish for Insights lands on Home in Simple");
        check(AppMode.landing(S, AppMode.TAB_SETTINGS) == AppMode.TAB_SETTINGS, "Settings stays Settings");
        check(AppMode.landing(R, AppMode.TAB_ROUTINE) == AppMode.TAB_ROUTINE, "Routine mode opens Routine");

        // swipes in Routine go along the bar
        int[] bar = {AppMode.TAB_HOME, AppMode.TAB_ROUTINE, AppMode.TAB_CIRCLE, AppMode.TAB_INSIGHTS, AppMode.TAB_SETTINGS};
        for (int i = 0; i < 4; i++) check(AppMode.step(R, bar[i], 1) == bar[i + 1] && AppMode.step(R, bar[i + 1], -1) == bar[i], "Routine: " + bar[i] + " and the next");
        check(AppMode.step(R, AppMode.TAB_SETTINGS, 1) == -1 && AppMode.step(R, 0, -1) == -1, "Routine: no wrap-around");

        // swipes in Simple skip what is hidden
        check(AppMode.step(S, AppMode.TAB_HOME, 1) == AppMode.TAB_BACKUP, "Simple: Home to Backup");
        check(AppMode.step(S, AppMode.TAB_BACKUP, 1) == AppMode.TAB_SETTINGS, "Simple: Backup to Settings");
        check(AppMode.step(S, AppMode.TAB_SETTINGS, 1) == -1, "Simple: nothing after Settings");
        check(AppMode.step(S, AppMode.TAB_SETTINGS, -1) == AppMode.TAB_BACKUP, "Simple: Settings back to Backup");
        check(AppMode.step(S, AppMode.TAB_BACKUP, -1) == AppMode.TAB_HOME, "Simple: Backup back to Home");
        check(AppMode.step(S, AppMode.TAB_HOME, -1) == -1, "Simple: nothing before Home");
        check(AppMode.step(S, AppMode.TAB_ROUTINE, 1) == AppMode.TAB_BACKUP, "Simple: from a hidden tab it still finds the next shown one");
        check(AppMode.step(S, AppMode.TAB_HOME, 0) == -1, "no direction, no tab");
        for (int from = 0; from < AppMode.TABS; from++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                int n = AppMode.step(S, from, dir), m = AppMode.step(R, from, dir);
                check((n == -1 || AppMode.shows(S, n)) && (m == -1 || AppMode.shows(R, m)), "a step never lands on a hidden tab (" + from + "," + dir + ")");
            }
        }

        // only Routine runs the schedule
        check(AppMode.schedules(R) && !AppMode.schedules(S), "alarms, slot notices and reports run only in Routine");

        check(AppMode.title(S).equals("Minimalist only") && AppMode.title(R).equals("Minimalist with routine"), "titles");
        check(AppMode.name(S).equals("simple") && AppMode.name(R).equals("routine"), "the new names change nothing that is saved");

        // the minimalist home screen: always in Simple, in Routine only while the day is off
        check(AppMode.quietHome(S, false) && AppMode.quietHome(S, true), "Minimalist only always has the minimalist home");
        check(AppMode.quietHome(R, true) && !AppMode.quietHome(R, false), "Minimalist with routine has it only on a day off");
        check(!AppMode.about(S).isEmpty() && !AppMode.about(R).isEmpty() && !AppMode.about(S).equals(AppMode.about(R)), "two different lines");

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
