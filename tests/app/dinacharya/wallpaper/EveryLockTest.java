package app.dinacharya.wallpaper;

import java.time.*;
import java.util.*;

/**
 * Every way the app can hold another app, each tried with the same four apps: one that is in a locked group, one that is in none, the phone and the
 * settings. What is asked each time: is anything held that the person did not choose?
 */
public class EveryLockTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static final ZoneId Z = ZoneId.of("Asia/Kolkata");
    static final long MIN = 60000L;
    static long at(int d, int h, int m) { return ZonedDateTime.of(2027, 1, d, h, m, 0, 0, Z).toInstant().toEpochMilli(); }
    static final String IN = "com.insta", OUT = "com.chat", PHONE = "com.android.dialer", SETTINGS = "com.android.settings";

    /** The slot as the app makes it: its own mode, and what the groups say about its type (as SlotNow does). */
    static LockRules.Slot slot(LauncherConfig c, int mode, int kind, String sub, long from, long to, long runTo) {
        boolean ts = FocusMode.typeStrict(c, kind, sub);
        return new LockRules.Slot(kind, sub, runTo).startedAt(from).strictly(FocusMode.strict(mode, ts, true)).whole(FocusMode.holdsAll(mode, c, kind, sub) ? to : 0L);
    }

    static LauncherConfig group(boolean strict, boolean zen, int days, String during, String... apps) {
        LauncherConfig c = new LauncherConfig();
        LauncherConfig.Group g = c.addGroup("Social");
        for (String a : apps) c.setInGroup(g, AppKey.make(a, a + ".Main", 0), true);
        g.strict = strict;
        g.zen = zen;
        g.days = days;
        g.startMin = 22 * 60;
        g.endMin = 6 * 60;
        if (during != null) g.during.add(during);
        return c;
    }

    /** What is held, of the four: "I" in a group, "O" in none, "P" the phone, "S" the settings. By the watcher, as it runs on the phone. */
    static String held(LauncherConfig c, LockRules.Slot s, long now, int open) {
        StringBuilder b = new StringBuilder();
        String[] pk = {IN, OUT, PHONE, SETTINGS};
        for (int i = 0; i < pk.length; i++) {
            final LockRules.Slot sl = s;
            GuardLoop.Env env = new GuardLoop.Env() {
                public int slotKind() { return sl.kind; }
                public long usedToday(String p) { return 0; }
                public LockRules.Slot lockSlot() { return sl; }
            };
            GuardLoop.Out o = new GuardLoop().look(c, pk[i], "", GuardRules.alwaysSafe(), "own", open, now, Z, new GuardRules.Tracker(), env);
            if (o.present && o.verdict.type == GuardRules.LOCK) b.append("IOPS".charAt(i));
            // the app's own list must say the same as the watcher (the phone and the settings are let through there by their names)
            boolean list = LockRules.check(c, AppKey.make(pk[i], pk[i] + ".Main", 0), open, now, Z, s) != null;
            if (i < 2 && list != (o.present && o.verdict.type == GuardRules.LOCK)) b.append('!');
        }
        return b.toString();
    }

    public static void main(String[] args) {
        long now = at(2, 23, 8), from = at(2, 22, 30), to = at(3, 6, 0);
        String sleep = LauncherConfig.typeKey(Routine.SLEEP, "Night sleep");
        int all = DayPass.ALL, free = DayPass.ALWAYS;
        LauncherConfig none = new LauncherConfig();

        // ---- nothing set
        ok("nothing set: a normal slot holds nothing", held(none, slot(none, FocusMode.FOLLOW, Routine.SLEEP, "Night sleep", from, to, to), now, all).isEmpty());
        ok("nothing set: no slot holds nothing", held(none, LockRules.Slot.NONE, now, all).isEmpty());

        // ---- a lock by time
        LauncherConfig t = group(false, false, LockRules.EVERY_DAY, null, IN);
        ok("a lock by time holds its own apps only", held(t, LockRules.Slot.NONE, now, all).equals("I"));
        ok("a lock by time lets go outside its hours", held(t, LockRules.Slot.NONE, at(2, 12, 0), all).isEmpty());
        LauncherConfig ts = group(true, false, LockRules.EVERY_DAY, null, IN);
        ok("a Disciple lock by time holds its own apps only", held(ts, slot(ts, FocusMode.FOLLOW, Routine.SLEEP, "Night sleep", from, to, to), now, all).equals("I"));

        // ---- a lock by activity
        LauncherConfig a = group(false, false, 0, sleep, IN);
        ok("a lock by activity holds its own apps only", held(a, slot(a, FocusMode.FOLLOW, Routine.SLEEP, "Night sleep", from, to, to), now, all).equals("I"));
        ok("a lock by activity holds nothing in another activity", held(a, slot(a, FocusMode.FOLLOW, Routine.TASK, "Study", from, to, to), now, all).isEmpty());

        // ---- the fault of 2 January 2027: a Disciple lock on a few apps, by activity, held the whole phone
        LauncherConfig as = group(true, false, 0, sleep, IN);
        for (int open : new int[]{all, free}) {
            LockRules.Slot s = slot(as, FocusMode.FOLLOW, Routine.SLEEP, "Night sleep", from, to, to);
            ok("a Disciple lock by activity holds its own apps only (" + (open == all ? "Pro" : "free") + ")", held(as, s, now, open).equals("I"));
            LockRules.Hit h = LockRules.check(as, AppKey.make(IN, IN + ".Main", 0), open, now, Z, s);
            ok("and holds them with no way past it", h != null && h.strict && h.untilMs == to);
        }
        LauncherConfig kind = group(true, false, 0, LauncherConfig.anyKey(Routine.TASK), IN);
        ok("a Disciple lock for any task holds its own apps only", held(kind, slot(kind, FocusMode.FOLLOW, Routine.TASK, "Study", from, to, to), now, all).equals("I"));

        // ---- Disciple mode for a slot, or for a type (a group with no apps): chosen for the whole phone
        ok("a slot put in Disciple mode holds every app, never the phone or the settings", held(none, slot(none, FocusMode.STRICT, Routine.TASK, "Study", from, to, to), now, all).equals("IO"));
        LauncherConfig empty = group(true, false, 0, sleep);
        ok("a type put in Disciple mode (no apps chosen) holds every app", held(empty, slot(empty, FocusMode.FOLLOW, Routine.SLEEP, "Night sleep", from, to, to), now, all).equals("IO"));
        ok("a slot set to Normal is not held, whatever its type says", held(empty, slot(empty, FocusMode.NORMAL, Routine.SLEEP, "Night sleep", from, to, to), now, all).isEmpty());
        LauncherConfig later = new LauncherConfig();
        LockRules.Slot first = slot(later, FocusMode.STRICT, Routine.TASK, "Study", from, at(2, 23, 30), to);   // a slot of the same type, not in Disciple mode, follows at once
        LockRules.Hit h = LockRules.disciple(first, all, now);
        ok("Disciple mode ends with its own slot, not with the ones after it", h != null && h.untilMs == at(2, 23, 30) && LockRules.disciple(first, all, at(2, 23, 30)) == null);

        // ---- Monk mode: its own screen holds the phone while a run lasts; this is what is left when it was declined, or is over
        ok("Monk mode declined: a slot holds nothing", held(none, slot(none, FocusMode.ZEN, Routine.TASK, "Study", from, to, to), now, all).isEmpty());
        LauncherConfig mk = group(true, true, 0, LauncherConfig.typeKey(Routine.TASK, "Study"), IN);
        ok("Monk mode declined, from its type: only the apps of the group are held", held(mk, slot(mk, FocusMode.FOLLOW, Routine.TASK, "Study", from, to, to), now, all).equals("I"));
        LauncherConfig mkEmpty = group(true, true, 0, LauncherConfig.typeKey(Routine.TASK, "Study"));
        ok("Monk mode for a type with no apps chosen, declined: nothing is held", held(mkEmpty, slot(mkEmpty, FocusMode.FOLLOW, Routine.TASK, "Study", from, to, to), now, all).isEmpty());
        ok("a slot in Monk mode still cannot be changed", slot(none, FocusMode.ZEN, Routine.TASK, "Study", from, to, to).strict);
        ok("a run of Monk mode never lasts longer than 3 hours", MonkPlan.endOf(now, 8 * 60 * MIN) - now == 180 * MIN);

        // ---- library mode
        LauncherConfig lib = group(false, false, 0, null, IN);
        lib.groups.get(0).library = true;
        LockRules.Slot plain = slot(lib, FocusMode.FOLLOW, Routine.TASK, "Study", from, to, to);
        ok("library mode holds its own apps only, and only while it is on", held(lib, plain.withLibrary(now + 60 * MIN, false), now, all).equals("I") && held(lib, plain, now, all).isEmpty());
        LockRules.Slot whole = slot(lib, FocusMode.STRICT, Routine.TASK, "Study", from, to, to).withLibrary(now + 10 * MIN, false);
        ok("library mode does not take Disciple mode away", held(lib, whole, now, all).equals("IO"));

        // ---- a break, a day off, no slot
        ok("no slot going on (a break, a day off): nothing is held by activity", held(as, LockRules.Slot.NONE, now, all).isEmpty());

        // ---- every kind of slot with every mode and no lock set: only Disciple mode may hold anything
        int wrong = 0;
        for (int k = 0; k < Routine.KIND_NAMES.length; k++) for (int m = FocusMode.FOLLOW; m <= FocusMode.ZEN; m++) for (int open : new int[]{all, free}) {
            String got = held(none, slot(none, m, k, "Other", from, to, to), now, open);
            if (!got.equals(m == FocusMode.STRICT ? "IO" : "")) wrong++;
        }
        ok("every kind of slot with every mode: only Disciple mode holds apps", wrong == 0);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
