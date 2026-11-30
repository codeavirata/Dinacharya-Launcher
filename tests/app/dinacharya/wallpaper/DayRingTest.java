package app.dinacharya.wallpaper;

/** The 24-hour ring under a day with few slots: its arcs, the dot for now, the time left, and when it is drawn at all. */
public class DayRingTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(float a, float b) { return Math.abs(a - b) < 0.05f; }

    public static void main(String[] args) {
        Routine m = Routine.sample();
        Routine e = m.addBare("Empty", m);
        Routine.Schedule vis = Routine.withoutQuiet(e.compute());
        int wake = vis.slots.get(0).start;
        DayRing ring = DayRing.of(vis, wake + 100);   // 100 minutes into the day
        ok("an empty day has an arc for the wake-up and one for Sleep, and the hidden Free time is the empty track", ring.arcs.size() == 2 && ring.onlyBasics);
        ok("the first arc starts at the top and is 30 minutes of 24 hours (7.5 degrees)", near(ring.arcs.get(0).start, 0f) && near(ring.arcs.get(0).sweep, 7.5f));
        float sleepSweep = 360f * vis.slots.get(1).block.mins / 1440f;
        ok("Sleep keeps its own length", near(ring.arcs.get(1).sweep, sleepSweep));
        ok("the dot for now is 100 minutes round: 25 degrees", near(ring.nowAngle, 25f));
        ok("the time left is to bedtime", !ring.toWake && ring.remaining == vis.slots.get(1).start - (wake + 100));
        DayRing asleep = DayRing.of(vis, vis.slots.get(1).start + 60);
        ok("during Sleep the time left is to the wake-up", asleep.toWake && asleep.remaining == vis.slots.get(1).end - (vis.slots.get(1).start + 60));
        DayRing late = DayRing.of(vis, vis.slots.get(1).end + 5);
        ok("a time after the plan day still gives a dot on the ring and no negative time", late.nowAngle >= 0f && late.nowAngle < 360f && late.remaining >= 0);

        Routine full = RoutineTemplates.build(0);
        Routine.Schedule fs = full.compute();
        DayRing fr = DayRing.of(fs, fs.slots.get(0).start + 600);
        float sum = 0;
        for (DayRing.Arc a : fr.arcs) sum += a.sweep;
        ok("a full routine is not only the basics, and its arcs make the whole circle", !fr.onlyBasics && near(sum, 360f));
        ok("a schedule with no slots has no ring", DayRing.of(new Routine.Schedule(), 0) == null && DayRing.of(null, 0) == null);

        ok("the ring is drawn only when there is room for it", !DayRing.fits(300f, 1f) && DayRing.fits(DayRing.MIN_SPACE, 1f) && !DayRing.fits(DayRing.MIN_SPACE * 2f - 1f, 2f));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
