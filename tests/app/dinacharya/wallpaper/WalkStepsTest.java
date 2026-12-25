package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The guided walkthrough: its fourteen steps and the gesture each one coaches, the way through them, that every place a step points at is
 * marked on a real screen, and that the old hints are gone.
 */
public class WalkStepsTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String read(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8);
    }

    static boolean exists(String name) {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return Files.exists(root.resolve("app/dinacharya/wallpaper/" + name));
    }

    public static void main(String[] args) throws IOException {
        int n = WalkSteps.count();
        ok("there are fourteen steps", n == 14);

        // the shape of the walk: the dashboard first, then the home screen and the list of apps
        ok("it starts on the dashboard's Home tab", WalkSteps.at(0).surface == WalkSteps.ON_DASHBOARD && WalkSteps.at(0).tab == WalkSteps.HOME
                && WalkSteps.at(0).anchor.equals("now"));
        boolean onceOver = false, ordered = true;
        int dash = 0, home = 0, drawer = 0;
        for (int i = 0; i < n; i++) {
            WalkSteps.Step s = WalkSteps.at(i);
            if (s.surface == WalkSteps.ON_DASHBOARD) { dash++; ordered &= !onceOver; } else onceOver = true;
            if (s.surface == WalkSteps.ON_HOME) home++;
            if (s.surface == WalkSteps.ON_DRAWER) drawer++;
            ok("step " + (i + 1) + ": onLauncher agrees with its surface", s.onLauncher() == (s.surface != WalkSteps.ON_DASHBOARD));
        }
        ok("every dashboard step comes before the home screen's, so the walk crosses over once", ordered && dash == 11 && home == 1 && drawer == 2);
        ok("it ends in the list of all apps, on the search", WalkSteps.at(n - 1).surface == WalkSteps.ON_DRAWER && WalkSteps.at(n - 1).anchor.equals("search"));

        // the gestures the spec names, each where it belongs
        boolean[] used = new boolean[4];
        for (int i = 0; i < n; i++) used[WalkSteps.at(i).gesture] = true;
        ok("all four gestures are shown somewhere", used[GestureMotion.TAP] && used[GestureMotion.SWIPE_RIGHT] && used[GestureMotion.DRAG_VERTICAL] && used[GestureMotion.HOLD_AND_DRAG]);
        ok("the slot going on on the home screen is a swipe right", byAnchor("slot").gesture == GestureMotion.SWIPE_RIGHT && byAnchor("slot").surface == WalkSteps.ON_HOME);
        ok("adding a slot in the routine is a swipe right", byAnchor("firstslot").gesture == GestureMotion.SWIPE_RIGHT);
        ok("the A to Z wave is a vertical drag", byAnchor("wave").gesture == GestureMotion.DRAG_VERTICAL && byAnchor("wave").surface == WalkSteps.ON_DRAWER);
        ok("the routine's grip is press and drag", byAnchor("grip").gesture == GestureMotion.HOLD_AND_DRAG);
        ok("the other places are tapped", byAnchor("now").gesture == GestureMotion.TAP && byAnchor("search").gesture == GestureMotion.TAP
                && byAnchor("backup").gesture == GestureMotion.TAP && byAnchor("homeapp").gesture == GestureMotion.TAP);

        // every step can be read on one small card
        boolean words = true, tabs = true, anchorsAll = true;
        Set<String> titles = new HashSet<>();
        Set<String> anchors = new HashSet<>();
        for (int i = 0; i < n; i++) {
            WalkSteps.Step s = WalkSteps.at(i);
            words &= s.title != null && !s.title.isEmpty() && s.title.length() <= WalkSteps.MAX_TITLE
                    && s.body != null && s.body.length() > 20 && s.body.length() <= WalkSteps.MAX_BODY;
            if (s.surface == WalkSteps.ON_DASHBOARD) tabs &= AppMode.shows(AppMode.ROUTINE, s.tab) || s.tab == WalkSteps.BACKUP;
            anchorsAll &= s.anchor != null && !s.anchor.isEmpty();
            titles.add(s.title);
            anchors.add(s.anchor);
        }
        ok("every title and body is there and short enough for two or three lines on the card", words);
        ok("every dashboard step is on a tab of the bar, or on Backup in Settings", tabs);
        ok("every step points at a place, and no two at the same one", anchorsAll && anchors.size() == n);
        ok("no two steps have the same title", titles.size() == n);

        // the way through
        ok("Next goes to the following step, and the last one has none", WalkSteps.next(0) == 1 && WalkSteps.next(n - 2) == n - 1 && WalkSteps.next(n - 1) == -1);
        ok("Back goes to the step before, and the first stays", WalkSteps.prev(5) == 4 && WalkSteps.prev(0) == 0 && WalkSteps.prev(-3) == 0);
        ok("first and last are told apart", WalkSteps.first(0) && !WalkSteps.first(1) && WalkSteps.last(n - 1) && !WalkSteps.last(n - 2));
        ok("a number out of range gives the nearest step", WalkSteps.at(-5) == WalkSteps.at(0) && WalkSteps.at(99) == WalkSteps.at(n - 1));

        // the tabs are the numbers MainActivity uses
        String main = read("MainActivity.java");
        Matcher m = Pattern.compile("TAB_HOME = (\\d), TAB_ROUTINE = (\\d), TAB_CIRCLE = \\d, TAB_INSIGHTS = (\\d), TAB_BACKUP = (\\d), TAB_SETTINGS = (\\d)").matcher(main);
        ok("the tab numbers match MainActivity's", m.find() && Integer.parseInt(m.group(1)) == WalkSteps.HOME && Integer.parseInt(m.group(2)) == WalkSteps.ROUTINE
                && Integer.parseInt(m.group(3)) == WalkSteps.INSIGHTS && Integer.parseInt(m.group(4)) == WalkSteps.BACKUP
                && Integer.parseInt(m.group(5)) == WalkSteps.SETTINGS);

        // every place a step points at is marked by the screen that has it
        String home_ = read("HomePage.java"), routine = read("RoutinePage.java"), insights = read("InsightsPage.java"),
                backup = read("BackupPage.java"), settings = read("SettingsPage.java"), launcher = read("LauncherActivity.java");
        String[] byTab = {home_, routine, read("CirclePage.java"), insights, backup, settings};
        boolean marked = true;
        for (int i = 0; i < n; i++) {
            WalkSteps.Step s = WalkSteps.at(i);
            if (s.surface == WalkSteps.ON_DASHBOARD) {
                boolean has = byTab[s.tab].contains("a.mark(\"" + s.anchor + "\"");
                if (!has) System.out.println("  no mark for \"" + s.anchor + "\" on tab " + s.tab);
                marked &= has;
            } else {
                boolean has = launcher.contains("case \"" + s.anchor + "\":");
                if (!has) System.out.println("  the home screen does not find \"" + s.anchor + "\"");
                marked &= has;
            }
        }
        ok("every anchor is on the screen its step names", marked);
        ok("the routine marks its first slot for holding it and for its alarm",
                count(routine, "a.mark(\"grip\"") == 1 && count(routine, "a.mark(\"alarm\"") == 1);

        // the way in, and the old ways gone
        ok("Settings has one row that starts it", settings.contains("\"Guided walkthrough\"") && settings.contains("a::startWalkthrough")
                && settings.indexOf("a::startWalkthrough") == settings.lastIndexOf("a::startWalkthrough"));
        ok("the first run's ready message can start it too", main.contains("\"Show me around\"") && main.contains("startGuide(0)"));
        ok("Back closes it before anything else, on the dashboard and on the home screen",
                main.indexOf("guide.stop()") > 0 && main.indexOf("guide.stop()") < main.indexOf("Glass.back(this)")
                        && launcher.indexOf("if (guiding())") > 0);
        ok("the home screen lets no swipe through while it is up and keeps the keyboard down",
                launcher.contains("if (guiding()) return super.dispatchTouchEvent(ev)") && launcher.contains("cfg.keyboard && !guiding()"));
        ok("the two screens hand the walkthrough over by the same extra", main.contains("WalkSteps.EXTRA_STEP") && launcher.contains("WalkSteps.EXTRA_STEP"));
        ok("the old ring walkthrough is gone", !exists("Walkthrough.java") && !main.contains("new Walkthrough"));
        String page = read("Page.java");
        ok("the old tab hints are gone", !page.contains("hintBar") && !page.contains("maybeHint") && !page.contains("PREF_HINTS_ON")
                && !main.contains("maybeHint") && !read("TourActivity.java").contains("PREF_HINTS_ON"));
        ok("the home screen's hint chip is gone", !launcher.contains("PREF_HINT") && !launcher.contains("hintChip"));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }

    static WalkSteps.Step byAnchor(String id) {
        for (int i = 0; i < WalkSteps.count(); i++) if (WalkSteps.at(i).anchor.equals(id)) return WalkSteps.at(i);
        throw new IllegalStateException("no step for " + id);
    }

    static int count(String s, String what) {
        int c = 0;
        for (int i = s.indexOf(what); i >= 0; i = s.indexOf(what, i + what.length())) c++;
        return c;
    }
}
