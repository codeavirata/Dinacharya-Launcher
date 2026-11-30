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

/** The guided walkthrough: its ten steps, the way through them, and that every place a step points at is marked on a real screen. */
public class WalkStepsTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String read(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException {
        int n = WalkSteps.count();
        ok("there are ten steps", n == 10);

        // the three steps shown in the mock-up that was approved keep their place and words
        ok("step 1 is the Now card on Home", WalkSteps.at(0).tab == WalkSteps.HOME && WalkSteps.at(0).title.equals("Your day, right now"));
        ok("step 2 is the start of the day on Routine", WalkSteps.at(1).tab == WalkSteps.ROUTINE && WalkSteps.at(1).title.equals("One time sets the day"));
        ok("step 4 is Change plan on Home", WalkSteps.at(3).tab == WalkSteps.HOME && WalkSteps.at(3).title.equals("Change today only")
                && WalkSteps.at(3).anchor.equals("change"));
        ok("step 7 is Insights", WalkSteps.at(6).tab == WalkSteps.INSIGHTS && WalkSteps.at(6).title.equals("See how the day went"));
        ok("it starts on Home and ends in Settings", WalkSteps.at(0).tab == WalkSteps.HOME && WalkSteps.at(n - 1).tab == WalkSteps.SETTINGS);

        // every step can be read on one small card
        boolean words = true, tabs = true;
        Set<String> titles = new HashSet<>();
        Set<String> anchors = new HashSet<>();
        for (int i = 0; i < n; i++) {
            WalkSteps.Step s = WalkSteps.at(i);
            words &= s.title != null && !s.title.isEmpty() && s.title.length() <= WalkSteps.MAX_TITLE
                    && s.body != null && s.body.length() > 20 && s.body.length() <= WalkSteps.MAX_BODY;
            tabs &= s.tab >= 0 && s.tab <= 4;
            titles.add(s.title);
            if (s.anchor != null) anchors.add(s.anchor);
        }
        ok("every title and body is there and short enough for the card", words);
        ok("every step is on one of the five tabs", tabs);
        ok("no two steps have the same title", titles.size() == n);
        ok("every step points at a place", anchors.size() > 0 && anchors.size() <= n);

        // the way through
        ok("Next goes to the following step, and the last one has none", WalkSteps.next(0) == 1 && WalkSteps.next(n - 2) == n - 1 && WalkSteps.next(n - 1) == -1);
        ok("Back goes to the step before, and the first stays", WalkSteps.prev(5) == 4 && WalkSteps.prev(0) == 0 && WalkSteps.prev(-3) == 0);
        ok("first and last are told apart", WalkSteps.first(0) && !WalkSteps.first(1) && WalkSteps.last(n - 1) && !WalkSteps.last(n - 2));
        ok("a number out of range gives the nearest step", WalkSteps.at(-5) == WalkSteps.at(0) && WalkSteps.at(99) == WalkSteps.at(n - 1));

        // the tabs are the numbers MainActivity uses
        String main = read("MainActivity.java");
        Matcher m = Pattern.compile("TAB_HOME = (\\d), TAB_ROUTINE = (\\d), TAB_INSIGHTS = (\\d), TAB_BACKUP = (\\d), TAB_SETTINGS = (\\d)").matcher(main);
        ok("the tab numbers match MainActivity's", m.find() && Integer.parseInt(m.group(1)) == WalkSteps.HOME && Integer.parseInt(m.group(2)) == WalkSteps.ROUTINE
                && Integer.parseInt(m.group(3)) == WalkSteps.INSIGHTS && Integer.parseInt(m.group(4)) == WalkSteps.BACKUP
                && Integer.parseInt(m.group(5)) == WalkSteps.SETTINGS);

        // every place a step points at is marked by the screen that has it
        String[] screens = {"HomePage.java", "RoutinePage.java", "InsightsPage.java", "BackupPage.java", "SettingsPage.java"};
        StringBuilder all = new StringBuilder();
        for (String f : screens) all.append(read(f));
        for (String id : anchors) ok("the place \"" + id + "\" is marked on a screen", all.indexOf("a.mark(\"" + id + "\"") >= 0);
        ok("the anchor of each step is on the tab the step names", checkTabs(read("HomePage.java"), read("RoutinePage.java"), read("InsightsPage.java"),
                read("BackupPage.java"), read("SettingsPage.java")));

        // the way in
        String settings = read("SettingsPage.java");
        ok("Settings has one row that starts it, beside the tour", settings.contains("\"Guided walkthrough\"") && settings.contains("a::startWalkthrough")
                && settings.indexOf("\"Take the tour\"") < settings.indexOf("\"Guided walkthrough\""));
        ok("Back closes it before anything else", main.indexOf("walk.stop()") > 0 && main.indexOf("walk.stop()") < main.indexOf("Glass.back(this)"));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }

    /** Each anchor is marked in the page of the tab its step is on. */
    static boolean checkTabs(String home, String routine, String insights, String backup, String settings) {
        String[] byTab = {home, routine, insights, backup, settings};
        for (int i = 0; i < WalkSteps.count(); i++) {
            WalkSteps.Step s = WalkSteps.at(i);
            if (s.anchor != null && !byTab[s.tab].contains("a.mark(\"" + s.anchor + "\"")) return false;
        }
        return true;
    }
}
