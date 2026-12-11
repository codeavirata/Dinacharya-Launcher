package app.dinacharya.wallpaper;

/** Monk mode timing: the 3-hour cap however a run began, the rest between runs, a run that is already going when a slot begins, late answers. */
public class MonkPlanTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static final long M = 60000L, H = 60 * M;
    static final long T9 = 9 * H, T10 = 10 * H, T11 = 11 * H, T12 = 12 * H, T14 = 14 * H;

    static int ask(String key, String asked, boolean running, long now, long slotEnd, long lastEnd) {
        return MonkPlan.ask(true, key, asked, running, now, slotEnd, lastEnd);
    }

    public static void main(String[] args) {
        // ---- the cap
        ok("a run is never longer than 3 hours", MonkPlan.endOf(T9, 10 * H) == T9 + 3 * H);
        ok("a run can be 1 minute, and never shorter", MonkPlan.endOf(T9, M) == T9 + M && MonkPlan.endOf(T9, 0) == T9 + M && MonkPlan.endOf(T9, -5) == T9 + M);
        ok("any minute from 1 to 180 is kept", MonkPlan.endOf(T9, 37 * M) == T9 + 37 * M && MonkPlan.endOf(T9, 180 * M) == T9 + 180 * M && MonkPlan.endOf(T9, 181 * M) == T9 + 180 * M);
        ok("an ordinary length is kept", MonkPlan.endOf(T9, 90 * M) == T9 + 90 * M);
        ZenRules.State man = ZenRules.beginManual("2026-12-12", "Focus", T9, 5 * H, 0, 0, 60, false);
        ok("a manual run is cut to 3 hours", man.endMs - man.startMs == 3 * H && man.manual() && man.src == -1);
        ok("a manual run has no slot", man.slotEndMs == man.endMs && man.kind == -1);
        ZenRules.State slot = ZenRules.begin("2026-12-12", 2, 1, "Study", T10, T10 + 6 * H, T10, 0, 0, 60, false);
        ok("a slot's run is cut to 3 hours", slot.endMs == T10 + 3 * H && !slot.manual());
        ZenRules.State late = ZenRules.begin("2026-12-12", 2, 1, "Study", T10, T12, T10 + 20 * M, 0, 0, 60, false);
        ok("answered late: it still ends with the slot", late.endMs == T12);
        ZenRules.State longLate = ZenRules.begin("2026-12-12", 2, 1, "Study", T10, T10 + 8 * H, T10 + 2 * H, 0, 0, 60, false);
        ok("answered late in a long slot: 3 hours from when it began", longLate.endMs == T10 + 5 * H);

        // ---- a manual run that begins 1 hour before a Monk slot
        long manualEnd = MonkPlan.endOf(T9, 3 * H);   // 09:00 for 3 hours: to 12:00
        ok("manual 09:00 for 3h ends 12:00", manualEnd == T12);
        ok("slot 10:00-12:00 begins during it: not asked, not started again", ask("k", "", true, T10, T12, manualEnd) == MonkPlan.NO);
        ok("slot 10:00-14:00 begins during it: not asked", ask("k", "", true, T10, T14, manualEnd) == MonkPlan.NO);
        ok("when the run ends, the slot waits for the rest (12:00-12:10)", ask("k", "", false, T12, T14, manualEnd) == MonkPlan.WAIT);
        ok("after the rest, the slot asks for what is left", ask("k", "", false, T12 + 10 * M, T14, manualEnd) == MonkPlan.ASK);
        ok("the second run is a fresh 3 hours at most, to the slot's end", ZenRules.begin("d", 1, 1, "t", T10, T14, T12 + 10 * M, 0, 0, 60, false).endMs == T14);
        ok("slot 10:00-12:00 is over by the time the run ends: nothing to ask", ask("k", "", false, T12, T12, manualEnd) == MonkPlan.NO);

        // ---- short manual run before the slot
        long shortEnd = MonkPlan.endOf(8 * H, H);   // 08:00-09:00
        ok("a run that ended well before the slot does not hold it back", ask("k", "", false, T10, T12, shortEnd) == MonkPlan.ASK);
        // ---- a run that ended 5 minutes before the slot
        long close = T10 - 5 * M;
        ok("ended 5 minutes before the slot: asked only after the rest", ask("k", "", false, T10, T12, close) == MonkPlan.WAIT);
        ok("...at 10:05", ask("k", "", false, T10 + 5 * M, T12, close) == MonkPlan.ASK);
        // ---- ended exactly at the slot's start
        ok("ended at 10:00, slot 10:00-10:08: too little left after the rest", ask("k", "", false, T10, T10 + 8 * M, T10) == MonkPlan.NO);
        ok("ended at 10:00, slot 10:00-10:30: waits, then asks at 10:10", ask("k", "", false, T10, T10 + 30 * M, T10) == MonkPlan.WAIT
                && ask("k", "", false, T10 + 10 * M, T10 + 30 * M, T10) == MonkPlan.ASK);

        // ---- two Monk slots back to back (10-11, then 11-12)
        long firstEnd = ZenRules.begin("d", 1, 1, "a", T10, T11, T10, 0, 0, 60, false).endMs;
        ok("the first ends 11:00", firstEnd == T11);
        ok("the second slot does not ask at 11:00", ask("k2", "k1", false, T11, T12, firstEnd) == MonkPlan.WAIT);
        ok("the second slot asks at 11:10", ask("k2", "k1", false, T11 + 10 * M, T12, firstEnd) == MonkPlan.ASK);
        ok("a second slot of 12 minutes is skipped (2 minutes would be left)", ask("k2", "k1", false, T11, T11 + 12 * M, firstEnd) == MonkPlan.NO);
        ok("a second slot of 16 minutes can still be asked (6 left)", ask("k2", "k1", false, T11, T11 + 16 * M, firstEnd) == MonkPlan.WAIT);

        // ---- answers and repeats
        ok("not asked again after an answer (Not now counts)", ask("k", "k", false, T10, T12, 0) == MonkPlan.NO);
        ok("a slot that is not Monk is never asked", MonkPlan.ask(false, "k", "", false, T10, T12, 0) == MonkPlan.NO);
        ok("a slot that is over is not asked", ask("k", "", false, T12 + M, T12, 0) == MonkPlan.NO);
        ok("a slot with 4 minutes left is not asked", ask("k", "", false, T12 - 4 * M, T12, 0) == MonkPlan.NO);
        ok("a slot with no run before it is asked at once", ask("k", "", false, T10, T12, 0) == MonkPlan.ASK);

        // ---- starting from the Home tab
        ok("may start with no run before", MonkPlan.mayStart(T10, false, 0));
        ok("may not start while one runs", !MonkPlan.mayStart(T10, true, 0));
        ok("may not start in the rest after a run", !MonkPlan.mayStart(T11 + 9 * M, false, T11));
        ok("may start when the rest is over", MonkPlan.mayStart(T11 + 10 * M, false, T11));
        ok("it says when", MonkPlan.availableAt(T11) == T11 + 10 * M && MonkPlan.availableAt(0) == 0);

        // ---- the lengths offered
        long[] c1 = MonkPlan.choices(T9, 0);
        ok("without a next slot: 15m 30m 1h 2h 3h", c1.length == 5 && c1[0] == 15 * M && c1[4] == 3 * H);
        long[] c2 = MonkPlan.choices(T9, T9 + 45 * M);
        ok("a slot in 45 minutes adds 'until it starts'", c2.length == 6 && c2[2] == 45 * M && c2[3] == H);
        long[] c3 = MonkPlan.choices(T9, T9 + 4 * H);
        ok("a slot more than 3 hours away adds nothing", c3.length == 5);
        long[] c4 = MonkPlan.choices(T9, T9 + H);
        ok("a slot in exactly 1 hour is not a duplicate", c4.length == 5);
        long[] c5 = MonkPlan.choices(T9, T9 + 3 * M);
        ok("a slot in 3 minutes is offered as 'until it starts'", c5.length == 6 && c5[0] == 3 * M);
        long[] c5b = MonkPlan.choices(T9, T9 + 30 * 1000L);
        ok("a slot in 30 seconds adds nothing", c5b.length == 5);
        long[] c6 = MonkPlan.choices(T9, T9 + 3 * H);
        ok("a slot in exactly 3 hours is not a duplicate", c6.length == 5);
        long[] c7 = MonkPlan.choices(T9, T9 + 3 * H - 7 * M);
        ok("just under 3 hours is added last", c7.length == 6 && c7[5] == 3 * H && c7[4] == 3 * H - 7 * M);
        boolean sorted = true;
        for (long[] c : new long[][]{c1, c2, c3, c4, c5, c6, c7}) for (int i = 1; i < c.length; i++) if (c[i] <= c[i - 1]) sorted = false;
        ok("always shortest first, none longer than 3 hours", sorted && c2[c2.length - 1] <= 3 * H && c7[c7.length - 1] <= 3 * H);

        // ---- what is typed
        ok("typed 1 is 1", MonkPlan.minutes("1", 60) == 1);
        ok("typed 180 is 180", MonkPlan.minutes("180", 60) == 180);
        ok("typed 0 becomes 1", MonkPlan.minutes("0", 60) == 1);
        ok("typed 181 becomes 180", MonkPlan.minutes("181", 60) == 180);
        ok("typed a huge number becomes 180", MonkPlan.minutes("99999999999999", 60) == 180 && MonkPlan.minutes("2147483648", 60) == 180);
        ok("typed nothing keeps what was there", MonkPlan.minutes("", 45) == 45 && MonkPlan.minutes("  ", 45) == 45 && MonkPlan.minutes(null, 45) == 45);
        ok("typed nonsense keeps what was there", MonkPlan.minutes("abc", 45) == 45 && MonkPlan.minutes("-5", 45) == 45 && MonkPlan.minutes("1.5", 45) == 45);
        ok("spaces around are fine", MonkPlan.minutes(" 25 ", 45) == 25);
        ok("what was there is cut too", MonkPlan.minutes("", 500) == 180 && MonkPlan.minutes("", 0) == 1);
        ok("every minute from 1 to 180 is itself", java.util.stream.IntStream.rangeClosed(1, 180).allMatch(i -> MonkPlan.minutes(String.valueOf(i), 60) == i));

        // ---- a clock that was set back cannot stretch a run
        ZenRules.State s = ZenRules.beginManual("d", "t", T9, 3 * H, 0, 0, 60, false);
        s.startElapsed = 1000000L;
        ok("nothing wrong: the end stays", !s.sync(T9 + H, 1000000L + H) && s.endMs == T9 + 3 * H);
        ok("clock set forward: the end stays (it just ends sooner)", !s.sync(T9 + 2 * H, 1000000L + H) && s.endMs == T9 + 3 * H);
        long was = s.endMs - s.startMs;
        ok("clock set back 2 hours after 1 hour: only 2 hours really left", s.sync(T9 + H - 2 * H, 1000000L + H) && s.endMs == (T9 - H) + 2 * H);
        ok("the length is kept", s.endMs - s.startMs == was);
        ok("checked again right after, nothing changes", !s.sync(T9 - H + 1000, 1000000L + H + 1000));
        ZenRules.State r = ZenRules.beginManual("d", "t", T9, 3 * H, 0, 0, 60, false);
        r.startElapsed = 5000000L;
        ok("after the phone restarted the stopwatch is lower: nothing is changed", !r.sync(T9 + H, 1000L) && r.endMs == T9 + 3 * H);
        ZenRules.State z = ZenRules.beginManual("d", "t", T9, 3 * H, 0, 0, 60, false);
        ok("no stopwatch saved: nothing is changed", !z.sync(T9 - 5 * H, 10L) && z.endMs == T9 + 3 * H);

        // ---- what is saved
        ZenRules.State saved = ZenRules.beginManual("2026-12-12", "Focus session", T9, 90 * M, 2, 3, 40, true);
        saved.startElapsed = 777L;
        ZenRules.State back = ZenRules.State.parse(saved.serialize());
        ok("a manual run survives a restart", back != null && back.manual() && back.startElapsed == 777L && back.endMs == saved.endMs
                && back.visual == 2 && back.sound == 3 && back.mute && back.title.equals("Focus session"));
        String old = "ZEN1\tk\td\t1\tt\t2\t1000\t2000\t3000\t0\t0\t60\t0\t-1\t0\t0\t0";
        ZenRules.State oldState = ZenRules.State.parse(old);
        ok("an older saved run (no stopwatch) still reads", oldState != null && oldState.startElapsed == 0L);
        String tooLong = "ZEN1\tk\td\t1\tt\t2\t0\t" + (20 * H) + "\t" + (20 * H) + "\t0\t0\t60\t0\t-1\t0\t0\t0\t5";
        ZenRules.State cut = ZenRules.State.parse(tooLong);
        ok("a saved run longer than 3 hours is cut when read", cut == null || cut.endMs - cut.startMs <= 3 * H);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
