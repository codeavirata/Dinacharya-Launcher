package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * When the sleep screen is up. It follows the person, not only the clock: Early sleep brings it up at once, saying "I am going to sleep"
 * brings it up even when no slot could be cut short, and Early wake takes it away at once. All on the sample routine (wake 05:30,
 * bed 21:30) on 21 October 2026.
 */
public class SleepRunTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static final ZoneId Z = ZoneId.of("Asia/Kolkata");
    static final String DAY = "2026-10-21";
    static final LocalDate D = LocalDate.of(2026, 10, 21);
    static long at(int d, int h, int m, int s) { return ZonedDateTime.of(2026, 10, d, h, m, s, 0, Z).toInstant().toEpochMilli(); }
    static long at(int h, int m) { return at(21, h, m, 0); }

    static Routine routine() { Routine r = Routine.sample(); r.alarmOn = true; return r; }

    static Overrides withEarly(Routine r, int mins) {
        Overrides ov = new Overrides();
        ov.sig = Plan.signature(r);
        ov.setEarly(D.plusDays(1), mins);
        return ov;
    }

    static String read(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException {
        Routine r = routine();
        List<Ev> none = new ArrayList<>();

        // ---- as scheduled: nothing changes
        long t = at(21, 10);
        Plan.DayPlan before = Plan.resolve(r, new Overrides(), t, Z);
        ok("before bedtime, with nothing said, there is no sleep screen", SleepReport.running(before, before, none, t) == null);
        long t2 = at(21, 40);
        Plan.DayPlan sched = Plan.resolve(r, new Overrides(), t2, Z);
        SleepReport.Run rs = SleepReport.running(sched, sched, none, t2);
        ok("at the planned bedtime it is up, from the start of Sleep to the wake-up", rs != null && rs.startMs == at(21, 30) && rs.endMs == at(22, 5, 30, 0) && rs.day.equals(DAY));
        long t3 = at(22, 2, 0, 0);
        Plan.DayPlan night = Plan.resolve(r, new Overrides(), t3, Z);
        ok("in the night it is still up", SleepReport.running(night, night, none, t3) != null);
        long t4 = at(22, 5, 30, 0) + 1000L;
        Plan.DayPlan morning = Plan.resolve(r, new Overrides(), t4, Z);
        ok("at the planned wake-up it is gone", SleepReport.running(morning, morning, none, t4) == null);

        // ---- Early sleep: the slot before sleep ends now and Sleep begins now
        List<Ev> early = Arrays.asList(Ev.early(at(21, 10), DAY, 18, 17, "Wind down", at(21, 10)));
        long t5 = at(21, 12);
        Plan.DayPlan saved5 = Plan.resolve(r, new Overrides(), t5, Z);
        Plan.DayPlan live5 = LivePlan.apply(saved5, early, new AlarmState(), false, t5);
        ok("the saved plan alone says it is not time yet (this is what hid the screen before)", SleepReport.running(saved5, saved5, early, t5) == null);
        SleepReport.Run re = SleepReport.running(saved5, live5, early, t5);
        ok("after Early sleep it is up at once, from the minute the person went to sleep", re != null && re.startMs == at(21, 10) && re.endMs == at(22, 5, 30, 0) && re.day.equals(DAY));

        // ---- "I am going to sleep" with nothing to cut short (a gap before sleep, a slot taken off): only the record of going to sleep says so
        List<Ev> slept = Arrays.asList(Ev.sleep(at(21, 10), DAY, at(21, 30), 0, 0));
        SleepReport.Run rg = SleepReport.running(saved5, saved5, slept, t5);
        ok("saying 'I am going to sleep' brings it up even when no slot could be cut short", rg != null && rg.startMs == at(21, 10) && rg.endMs == at(22, 5, 30, 0));
        ok("that record is for one night: another day's record does not count", SleepReport.running(saved5, saved5,
                Arrays.asList(Ev.sleep(at(21, 10), "2026-10-20", at(21, 30), 0, 0)), t5) == null);
        ok("a record made after now does not count yet", SleepReport.running(saved5, saved5, Arrays.asList(Ev.sleep(at(21, 20), DAY, at(21, 30), 0, 0)), t5) == null);
        ok("a record from before the day began does not count", SleepReport.running(saved5, saved5, Arrays.asList(Ev.sleep(at(21, 2, 0, 0), DAY, at(21, 30), 0, 0)), t5) == null);
        ok("with several records the first one is when the night began", SleepReport.running(saved5, saved5,
                Arrays.asList(Ev.sleep(at(21, 15), DAY, at(21, 30), 0, 0), Ev.sleep(at(21, 10), DAY, at(21, 30), 0, 0)), t5).startMs == at(21, 10));
        ok("other kinds of record are not read", SleepReport.running(saved5, saved5, Arrays.asList(Ev.ack(at(21, 10), DAY, 18, "Sleep", "C", "")), t5) == null);

        // ---- Early wake: the next day starts now, so the night is over
        long tw = at(22, 4, 0, 37);
        Overrides woke = withEarly(r, 90);
        Plan.DayPlan savedW = Plan.resolve(r, woke, tw, Z);
        List<Ev> wokeEv = Arrays.asList(Ev.sleep(at(21, 40), DAY, at(21, 30), 0, 0), Ev.woke(tw, "2026-10-22", 0, "Wake up & freshen up", at(22, 5, 30, 0), 90));
        Plan.DayPlan liveW = LivePlan.apply(savedW, wokeEv, new AlarmState(), false, tw);
        ok("after Early wake the running day is the next one", savedW.day.equals(D.plusDays(1)));
        ok("after Early wake the sleep screen is gone, though the old night's record is still there", SleepReport.running(savedW, liveW, wokeEv, tw) == null);
        long tw2 = at(22, 3, 59, 0);
        Plan.DayPlan before2 = Plan.resolve(r, woke, tw2, Z);
        ok("a minute before the early wake it was still up", SleepReport.running(before2, before2, wokeEv.subList(0, 1), tw2) != null);

        // ---- Early sleep, then Early wake in the same evening
        long te = at(21, 12);
        int m = EarlyFinish.minutesEarlier(at(22, 5, 30, 0), te);
        Plan.DayPlan savedE = Plan.resolve(r, withEarly(r, m), te, Z);
        List<Ev> both = Arrays.asList(Ev.sleep(at(21, 10), DAY, at(21, 30), 0, 0), Ev.early(at(21, 10), DAY, 18, 17, "Wind down", at(21, 10)),
                Ev.woke(te, "2026-10-22", 0, "Wake up & freshen up", at(22, 5, 30, 0), m));
        Plan.DayPlan liveE = LivePlan.apply(savedE, both, new AlarmState(), false, te);
        ok("an early wake two minutes after an early sleep starts the next day", savedE.day.equals(D.plusDays(1)));
        ok("and ends the night: the earlier records of going to sleep do not bring the screen back", SleepReport.running(savedE, liveE, both, te) == null);

        // ---- the guards
        ok("nothing known gives nothing", SleepReport.running(null, null, null, t) == null);
        ok("no records at all", SleepReport.running(saved5, saved5, null, t5) == null && SleepReport.running(saved5, saved5, Collections.<Ev>emptyList(), t5) == null);

        // ---- the phone's side reads the day as it is going and the going-to-sleep records
        String screen = read("SleepScreen.java");
        int now = screen.indexOf("static Window now(");
        String body = screen.substring(now, screen.indexOf("static boolean reportOnTap(", now));
        ok("the screen reads the day as it is going, as the Home card and the poster do", body.contains("Store.livePlan(c, base, saved, now)"));
        ok("and the records of going to sleep", body.contains("Store.history(c).events()") && body.contains("SleepReport.running(saved, live, events, now)"));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
