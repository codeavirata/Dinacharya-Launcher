package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.*;

/**
 * Restoring a backup while a strict lock holds. Before build 103 the whole home and focus settings were skipped (the colours and text size of
 * the list, swipes, hidden apps, pauses...), and the message still said the settings came back. Now only what makes the lock stays.
 */
public class RestoreLockTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static final ZoneId Z = ZoneId.of("Asia/Kolkata");
    static String k(String pkg) { return AppKey.make(pkg, pkg + ".Main", 0); }

    static String read(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException {
        String ig = k("com.insta"), yt = k("com.tube"), wa = k("com.chat"), cam = k("com.cam");

        // This phone now: a strict lock that holds until tomorrow, the list in the default colours.
        LauncherConfig now = new LauncherConfig();
        LauncherConfig.Group lock = now.addGroup("Social");
        now.setInGroup(lock, ig, true);
        lock.strict = true;
        long t = ZonedDateTime.of(2026, 12, 6, 23, 0, 0, 0, Z).toInstant().toEpochMilli();
        lock.untilMs = t + 6 * 3600_000L;
        ok("the lock holds on this phone before the restore", LockRules.strictUntil(now, DayPass.ALL, t, Z) != 0);

        // The backup: another look, another text size, a hidden app, a pause, the strong lock off, and its own groups.
        LauncherConfig backup = new LauncherConfig();
        backup.theme = LauncherConfig.THEME_LIGHT;
        backup.size = 3;
        backup.autoOpen = false;
        backup.keyboard = false;
        backup.hidden.add(cam);
        backup.setRule(yt, LauncherConfig.RULE_NUDGE, 0, false);
        backup.swipeLeft = wa;
        backup.strong = false;
        backup.trackUse = true;
        LauncherConfig.Group other = backup.addGroup("Games");
        backup.setInGroup(other, yt, true);

        LauncherConfig back = LauncherConfig.parse(LockRules.restoredUnderLock(LauncherConfig.parse(now.serialize()),
                LauncherConfig.parse(backup.serialize())).serialize());   // as it goes through the saved text

        ok("the colours and the text size of the list come back", back.theme == LauncherConfig.THEME_LIGHT && back.size == 3);
        ok("the list's switches come back", !back.autoOpen && !back.keyboard);
        ok("swipes, hidden apps, pauses and phone use come back", back.swipeLeft.equals(wa) && back.hidden.contains(cam)
                && back.ruleFor(yt) != null && back.trackUse);
        ok("the locked groups stay as they were on this phone", back.groups.size() == 1 && back.groups.get(0).name.equals("Social")
                && back.groups.get(0).strict && back.groups.get(0).untilMs == lock.untilMs && back.groups.get(0).has(ig));
        ok("the backup's own groups do not replace them", back.groups.stream().noneMatch(g -> g.name.equals("Games")));
        ok("the strong lock stays on, as it is here, though the backup had it off", back.strong);
        ok("the strict lock still holds after the restore", LockRules.strictUntil(back, DayPass.ALL, t, Z) == LockRules.strictUntil(now, DayPass.ALL, t, Z));

        // A backup with no groups does not take the lock away either.
        LauncherConfig bare = new LauncherConfig();
        bare.size = 2;
        LauncherConfig back2 = LockRules.restoredUnderLock(LauncherConfig.parse(now.serialize()), LauncherConfig.parse(bare.serialize()));
        ok("a backup with no groups leaves the lock in place and brings its own text size", back2.groups.size() == 1 && back2.groups.get(0).strict && back2.size == 2);

        // The code that applies it, and the words the person reads.
        String data = read("BackupData.java");
        ok("a restore under a strict lock merges the home settings, and no longer skips them", data.contains("LockRules.restoredUnderLock(LauncherStore.load(c), LauncherConfig.parse(")
                && !data.contains("if (keepHome && k.equals(\"launcher\")) continue;"));
        ok("apply says whether the lock was kept", data.contains("static boolean apply(") && data.contains("return keepHome;"));
        String page = read("BackupPage.java");
        ok("the message after a restore says when the locked groups were left as they are",
                page.contains("keptLock = BackupData.apply(app, c);") && page.contains("except your locked groups: a strict lock is holding now"));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
