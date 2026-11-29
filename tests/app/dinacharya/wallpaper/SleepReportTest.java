package app.dinacharya.wallpaper;

import java.time.*;
import java.util.*;

/** The sleep-time day report: who may use which screen, when the window is open, and the figures on the screen. */
public class SleepReportTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static final ZoneId Z = ZoneId.of("Asia/Kolkata");
    static long at(int d, int h, int m) { return ZonedDateTime.of(2026, 10, d, h, m, 0, 0, Z).toInstant().toEpochMilli(); }
    static final long MIN = 60000L;

    static DayReport.Row row(int kind, int status, long start, long end) {
        DayReport.Row r = new DayReport.Row();
        r.kind = kind;
        r.status = status;
        r.startMs = start;
        r.endMs = end;
        return r;
    }

    public static void main(String[] a) {
        // 1. The screens and who may use them.
        ok("the default is the starry sky", SleepReport.DEFAULT == SleepReport.SKY);
        ok("starry sky is Teal", SleepReport.palette(SleepReport.SKY) == Routine.PAL_TEAL);
        ok("dusk hills is Sunset", SleepReport.palette(SleepReport.HILLS) == Routine.PAL_SUNSET);
        ok("aurora is Ocean", SleepReport.palette(SleepReport.AURORA) == Routine.PAL_OCEAN);
        ok("Off and starry sky are free", SleepReport.allowed(SleepReport.OFF, false, false) && SleepReport.allowed(SleepReport.SKY, false, false));
        ok("dusk hills needs the Sunset look", !SleepReport.allowed(SleepReport.HILLS, false, true) && SleepReport.allowed(SleepReport.HILLS, true, false));
        ok("aurora needs the Ocean look", !SleepReport.allowed(SleepReport.AURORA, true, false) && SleepReport.allowed(SleepReport.AURORA, false, true));
        ok("a saved choice that may be used is kept", SleepReport.effective(SleepReport.HILLS, true, false) == SleepReport.HILLS
                && SleepReport.effective(SleepReport.OFF, false, false) == SleepReport.OFF);
        ok("a pass that ran out falls back to the free screen", SleepReport.effective(SleepReport.AURORA, true, false) == SleepReport.SKY
                && SleepReport.effective(SleepReport.HILLS, false, false) == SleepReport.SKY);
        ok("a record that is not a screen falls back to the free screen", SleepReport.effective(-3, true, true) == SleepReport.SKY
                && SleepReport.effective(99, true, true) == SleepReport.SKY);

        // 2. The window: the Sleep slot only (the sample day wakes at 05:30 and sleeps from 21:30).
        Routine base = Routine.sample();
        Overrides none = new Overrides();
        none.sig = Plan.signature(base);
        ok("10:43 is not in the window", !SleepReport.active(Plan.resolve(base, none, at(19, 10, 43), Z)));
        ok("21:00 is not in the window", !SleepReport.active(Plan.resolve(base, none, at(19, 21, 0), Z)));
        ok("21:45 is in the window", SleepReport.active(Plan.resolve(base, none, at(19, 21, 45), Z)));
        ok("03:00 the next morning is still in the window", SleepReport.active(Plan.resolve(base, none, at(20, 3, 0), Z)));
        ok("05:31 is out of the window (the wake-up slot has started)", !SleepReport.active(Plan.resolve(base, none, at(20, 5, 31), Z)));
        ok("no plan, no window", !SleepReport.active(null));

        // 3. The figures. A day from 06:00; slots: Study (kept), Rest (changed), Lunch (taken off), Study (no answer), Exercise (kept), Reading (still ahead), Sleep.
        DayReport r = new DayReport();
        r.day = "2026-10-19";
        r.startMs = at(19, 6, 0);
        r.rows.add(row(Routine.TASK, DayReport.KEPT, at(19, 6, 0), at(19, 9, 0)));
        r.rows.add(row(Routine.REST, DayReport.CHANGED, at(19, 9, 0), at(19, 10, 0)));
        r.rows.add(row(Routine.MEAL, DayReport.SKIPPED, at(19, 10, 0), at(19, 11, 0)));
        r.rows.add(row(Routine.TASK, DayReport.UNANSWERED, at(19, 11, 0), at(19, 20, 0)));
        r.rows.add(row(Routine.PERSONAL, DayReport.KEPT, at(19, 20, 0), at(19, 22, 0)));
        r.rows.add(row(Routine.PERSONAL, DayReport.UPCOMING, at(19, 22, 0), at(19, 22, 30)));
        r.rows.add(row(Routine.SLEEP, DayReport.UPCOMING, at(19, 22, 30), at(20, 6, 0)));
        r.actualBedMs = at(19, 22, 42);
        r.phoneKnown = true;
        r.phoneMs = 170 * MIN;
        r.score = 82;
        r.planKept = 88;
        r.focus = 74;
        r.sleep = 86;
        r.tips.add("Keep the phone out of reach during Study.");
        r.tips.add("A second tip.");
        List<SleepReport.Use> uses = new ArrayList<>();
        uses.add(new SleepReport.Use("YouTube", 58 * MIN, false, false));
        uses.add(new SleepReport.Use("WhatsApp", 41 * MIN, true, false));
        uses.add(new SleepReport.Use("Instagram", 31 * MIN, true, false));
        uses.add(new SleepReport.Use("Chrome", 14 * MIN, false, false));
        uses.add(new SleepReport.Use("Phone", 18 * MIN, false, true));
        uses.add(new SleepReport.Use("Maps", 0, false, false));
        SleepReport.Data d = SleepReport.build(r, uses);
        ok("score and grade come from the report", d.score == 82 && d.grade.equals("Good") && d.plan == 88 && d.focus == 74 && d.sleep == 86);
        ok("slots counted by what became of them", d.kept == 2 && d.changed == 1 && d.off == 1 && d.noAnswer == 1);
        ok("slots ahead are not counted", d.total == 5);
        ok("the ribbon runs from the start to bedtime", d.startMs == at(19, 6, 0) && d.endMs == at(19, 22, 42));
        ok("the ribbon leaves out the Sleep slot and a slot still ahead", d.segs.size() == 5 && d.segs.get(4).endMs == at(19, 22, 0));
        long bed = r.actualBedMs;
        r.actualBedMs = at(19, 21, 30);
        SleepReport.Data early = SleepReport.build(r, uses);
        ok("a slot that runs past bedtime is cut at bedtime", early.segs.size() == 5 && early.endMs == at(19, 21, 30)
                && early.segs.get(4).startMs == at(19, 20, 0) && early.segs.get(4).endMs == at(19, 21, 30));
        r.actualBedMs = bed;
        ok("the three most used apps, longest first", d.top.size() == 3 && d.top.get(0).name.equals("YouTube")
                && d.top.get(1).name.equals("WhatsApp") && d.top.get(2).name.equals("Instagram"));
        ok("the phone app is calls, not an app in the list", d.callsMs == 18 * MIN);
        for (SleepReport.App x : d.top) ok("calls are not listed as an app: " + x.name, !x.name.equals("Phone"));
        ok("social media adds up the social apps", d.socialMs == 72 * MIN);
        ok("social media names the two longest", d.socialTop.size() == 2 && d.socialTop.get(0).equals("WhatsApp") && d.socialTop.get(1).equals("Instagram"));
        ok("the rest of the phone time", SleepReport.otherMs(d) == 170 * MIN - (58 + 41 + 31) * MIN);
        ok("the first tip is the one shown", d.tip.equals("Keep the phone out of reach during Study."));

        // 4. Without bedtime the ribbon ends where the last slot ends; without phone use there are no apps, social or calls.
        r.actualBedMs = -1;
        r.phoneKnown = false;
        d = SleepReport.build(r, uses);
        ok("no bedtime: the ribbon ends with the last slot that ran", d.endMs == at(19, 22, 0));
        ok("phone use not read: no apps, no social, no calls", d.top.isEmpty() && d.socialMs == 0 && d.callsMs == 0 && d.socialTop.isEmpty() && !d.phoneKnown);
        d = SleepReport.build(r, null);
        ok("no usage list at all is fine", d.top.isEmpty());
        r.score = -1;
        d = SleepReport.build(new DayReport(), new ArrayList<SleepReport.Use>());
        ok("an empty report says nothing and does not fail", d.total == 0 && d.segs.isEmpty() && d.grade.equals("Not enough data") && d.tip.isEmpty());
        ok("more than three apps still list three", build4().top.size() == 3);

        // 6. The made-up day for the previews in Settings.
        SleepReport.Data sm = SleepReport.sample("2026-10-19", at(19, 6, 0));
        ok("the sample day has the figures the previews show", sm.score == 82 && sm.plan == 88 && sm.focus == 74 && sm.sleep == 86 && sm.grade.equals("Good"));
        ok("the sample day goes to bed at 22:42", sm.bedMs == at(19, 22, 42) && sm.endMs == at(19, 22, 42) && sm.startMs == at(19, 6, 0));
        ok("the sample day has twelve slots on the ribbon, one taken off and one changed", sm.segs.size() == 12 && sm.off == 1 && sm.changed == 1 && sm.kept == 10 && sm.total == 12);
        ok("the sample day's apps", sm.top.size() == 3 && sm.top.get(0).name.equals("YouTube") && sm.top.get(2).name.equals("Instagram"));
        ok("the sample day's social media and calls", sm.socialMs == 72 * MIN && sm.callsMs == 18 * MIN && sm.socialTop.size() == 2);
        ok("the sample day has a tip", !sm.tip.isEmpty());

        // 5. What counts as social media.
        ok("WhatsApp and Instagram are known social apps", SleepReport.knownSocial("com.whatsapp") && SleepReport.knownSocial("com.instagram.android"));
        ok("Chrome, the phone app and nothing are not", !SleepReport.knownSocial("com.android.chrome") && !SleepReport.knownSocial("com.google.android.dialer")
                && !SleepReport.knownSocial(null) && !SleepReport.knownSocial(""));
        ok("the phone app and the in-call screen are phone apps", SleepReport.knownDialer("com.google.android.dialer") && SleepReport.knownDialer("com.samsung.android.incallui")
                && SleepReport.knownDialer("com.android.incallui"));
        ok("other apps are not phone apps", !SleepReport.knownDialer("com.whatsapp") && !SleepReport.knownDialer(null) && !SleepReport.knownDialer("com.android.chrome"));
        ok("a group called Social or Social media is the social group", SleepReport.socialGroupName("Social") && SleepReport.socialGroupName("  social MEDIA ")
                && SleepReport.socialGroupName("social"));
        ok("other group names are not", !SleepReport.socialGroupName("Socials") && !SleepReport.socialGroupName("Games") && !SleepReport.socialGroupName("")
                && !SleepReport.socialGroupName(null));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        System.exit(fails == 0 ? 0 : 1);
    }

    static SleepReport.Data build4() {
        DayReport r = new DayReport();
        r.phoneKnown = true;
        r.phoneMs = 100 * MIN;
        List<SleepReport.Use> u = new ArrayList<>();
        for (int i = 0; i < 6; i++) u.add(new SleepReport.Use("App" + i, (10 + i) * MIN, false, false));
        return SleepReport.build(r, u);
    }
}
