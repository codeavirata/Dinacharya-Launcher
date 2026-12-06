package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Settings screens (Focus and locks, Home screen) must not close the app when one card cannot be drawn, and the question "make this your
 * home app?" must not come back every time a screen is left and opened again. The first part runs the rule that decides when to ask; the second
 * reads the source of the screens for the guards that keep them standing (these screens use Android classes, so they cannot run here).
 */
public class SettingsSafetyTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String read(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8);
    }

    /** The text of one method: from its signature to the closing brace at the same indent. */
    static String method(String src, String signature) {
        int at = src.indexOf(signature);
        if (at < 0) return "";
        int lineStart = src.lastIndexOf('\n', at) + 1;
        String indent = src.substring(lineStart, at).replaceAll("\\S.*", "");
        int end = src.indexOf("\n" + indent + "}", at);
        return end < 0 ? src.substring(at) : src.substring(at, end + 2 + indent.length());
    }

    /** What the dashboard does on every return: asks if the rule says so, and (as the app now does) notes the ask the moment it is made. */
    static int asks(int returns, long gapMs, boolean snoozeWhenAsked) {
        long now = 1_000_000_000L;
        long snooze = 0;
        int asked = 0;
        for (int i = 0; i < returns; i++, now += gapMs) {
            if (HomeWatch.shouldAsk(true, false, snooze, now)) {
                asked++;
                if (snoozeWhenAsked) snooze = HomeWatch.snoozeFrom(now);
            }
        }
        return asked;
    }

    public static void main(String[] args) throws IOException {
        // ---- the question about the home app
        ok("before: a dialog left by tapping outside it, or a system page opened and left, asked again on every return",
                asks(200, 30_000L, false) == 200);
        ok("now: two hundred returns in a row ask once", asks(200, 30_000L, true) == 1);
        ok("now: a person who keeps coming back all day is asked once a day (three days: three questions)",
                asks(3 * 24 * 120, 30_000L, true) == 3);
        ok("now: someone who is not asked until the next day is asked then", asks(2, HomeWatch.SNOOZE_MS, true) == 2);

        String role = read("HomeRole.java");
        String offer = method(role, "static void offerBack(");
        ok("the offer is found in the source", offer.length() > 100);
        int snoozeAt = offer.indexOf("snooze(a);");
        int dialogAt = offer.indexOf("new DBuilder(");
        ok("the offer notes that it was made before the dialog is drawn", snoozeAt > 0 && dialogAt > snoozeAt);
        ok("the offer does nothing on a screen that is closing or already gone", offer.contains("a.isFinishing() || a.isDestroyed()"));
        ok("the offer cannot close the app when its screen goes while it is made", offer.contains("catch (RuntimeException e)"));

        // ---- the settings screens
        String set = read("LauncherSettingsActivity.java");
        String render = method(set, "private void render() {");
        ok("render() catches a failure of the whole page", render.contains("renderNow();") && render.contains("catch (RuntimeException e)")
                && render.contains("This page could not be drawn"));
        ok("a card that fails is replaced by a short note that keeps the cards in order", method(set, "private void build(String id").contains("card(id, title,"));

        String now = method(set, "private void renderNow() {");
        String[] builders = {"focusCard(open)", "lockCard(open)", "quietCard", "useCard", "homeAppCard", "gesturesCard", "lookCard", "hiddenCard"};
        boolean through = true;
        for (String b : builders) {
            String name = b.replace("(open)", "");
            Matcher m = Pattern.compile("build\\(\"[a-z]+\", \"[^\"]+\", (\\(\\) -> " + Pattern.quote(name) + "(\\(open\\))?|this::" + Pattern.quote(name) + ")\\);").matcher(now);
            boolean found = m.find();
            ok("the " + name + " card is built through build(), so its failure is held", found);
            through &= found;
            // and never called bare, which would let its failure reach the screen
            Matcher bare = Pattern.compile("(?m)^\\s+" + Pattern.quote(name) + "(\\(open\\))?;\\s*$").matcher(now);
            ok("the " + name + " card is not also called bare", !bare.find());
        }
        ok("all eight cards go through build()", through);

        String section = method(set, "private void showSection(");
        ok("a section finds its frame from its own card, not by counting views", section.contains("cardParts.get(idx).root.getParent()")
                && !section.contains("host.getChildAt("));
        ok("a section is taken out of the page it stands in, never out of `host` (which is the body by then), so Android accepts it on the body",
                section.contains("Reparent.into(body, wrapper, lp);") && !section.contains("host.removeView(") && !section.contains("host."));

        // ---- the library form is filled in when it opens
        String lib = read("LibrarySettings.java");
        String build = method(lib, "void build(Expander.Part part) {");
        ok("the library form shows how library mode is set as soon as it is built",
                build.trim().endsWith("refresh();   // the switches, the times and the days show how library mode is set now, not an empty form\n    }")
                        || Pattern.compile("autoBox.addView\\(dayNote, Ui.wide\\(a, 4\\)\\);\\s+refresh\\(\\);").matcher(build).find());

        // ---- the strong lock
        String guard = read("GuardService.java");
        String fg = method(guard, "private void startAsForeground() {");
        ok("a phone that refuses the declared service type still gets a plain foreground start",
                fg.contains("catch (SecurityException | IllegalArgumentException typed)") && fg.contains("startForeground(NOTIFICATION_ID, n);"));

        // ---- the Settings tab
        String page = read("SettingsPage.java");
        String show = method(page, "private void show(int which) {");
        ok("a Settings page that cannot be drawn leaves a note and the way back", show.contains("catch (RuntimeException e)")
                && show.contains("This page could not be drawn") && show.contains("header(\"Settings\")"));
        ok("every row of Settings runs through run(), so a failing row cannot close the app", page.contains("row.setOnClickListener(v -> run(action, title));"));
        ok("the Allow buttons of Permissions run through run()", page.contains("btn.setOnClickListener(v -> run(fix, name));"));
        String run = method(page, "private void run(Runnable action, String what) {");
        ok("run() writes the cause down and tells the person", run.contains("CrashLog.note(") && run.contains("toastText("));
        String report = method(page, "private String reportText(String crash, String notes) {");
        ok("each part of the problem report is made on its own", report.contains("safe(() -> a.extras.alarmReport())")
                && report.contains("safe(() -> StrongMode.report(a))") && report.contains("safe(() -> HomeRole.report(a))")
                && report.contains("safe(() -> Ads.get().status(a))"));
        ok("the email of a report falls back to copying for any failure, not only a missing email app",
                method(page, "private void mail(String subject, String text) {").contains("} catch (RuntimeException e) {   // no email app"));

        // ---- after a crash, a Force stop or a restart
        String keeper = method(read("Keeper.java"), "static void ensure(Context context, String why) {");
        ok("Keeper puts the ringer and Do Not Disturb as the quiet rules say, whenever the app comes up", keeper.contains("Quiet.refresh(c)"));
        ok("Keeper sets the backup job again (Force stop cancels it)", keeper.contains("DriveJob.schedule(c)"));
        ok("Keeper sets the alarms again", keeper.contains("AlarmScheduler.reschedule(c)"));
        String resume = method(read("LauncherActivity.java"), "protected void onResume() {");
        ok("a home screen that fails to draw still has Keeper look after the alarms, the wallpaper and the quiet rules",
                resume.indexOf("CrashLog.note(this, \"home screen resume\", e);") > 0
                && resume.indexOf("Keeper.ensure(this, \"home\")", resume.indexOf("CrashLog.note(this, \"home screen resume\", e);")) > 0);

        // The ringer that a quiet rule set, and Force stop that took away the call to put it back: the first look afterwards puts it back.
        int normal = QuietRules.RINGER_NORMAL, silent = QuietRules.RINGER_SILENT, vib = QuietRules.RINGER_VIBRATE;
        QuietRules.RingerStep on = QuietRules.ringerStep(QuietRules.SILENT, normal, -1, -1);
        ok("a silent rule sets silent and keeps the ringer it found", on.set == silent && on.keep == normal && on.ours == silent);
        QuietRules.RingerStep after = QuietRules.ringerStep(-1, silent, on.keep, on.ours);
        ok("after a Force stop in the middle of the rule, the first look once it has ended puts the ringer back", after.set == normal && after.keep == -1);
        QuietRules.RingerStep changed = QuietRules.ringerStep(-1, vib, on.keep, on.ours);
        ok("a ringer the person changed meanwhile is left as it is", changed.set == -1);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
