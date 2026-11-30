package app.dinacharya.wallpaper;

/** The sun path under a day with few slots: its dots, the sun, the time left, and when it is drawn at all. */
public class DayPathTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(float a, float b) { return Math.abs(a - b) < 0.001f; }

    public static void main(String[] args) {
        Routine m = Routine.sample();
        Routine e = m.addBare("Empty", m);
        Routine.Schedule vis = Routine.withoutQuiet(e.compute());
        int wake = vis.slots.get(0).start;
        int bed = vis.slots.get(1).start;
        DayPath p = DayPath.of(vis, wake + 100);
        ok("an empty day has one dot (the wake-up) and is only the basics", p.marks.size() == 1 && p.onlyBasics && near(p.marks.get(0).at, 0f));
        ok("the path runs from the wake-up to the start of Sleep", p.wakeAt == wake && p.bedAt == bed);
        ok("the sun is 100 minutes along", near(p.sun, 100f / (bed - wake)) && !p.night);
        ok("the time left is to bedtime", !p.toWake && p.remaining == bed - wake - 100);

        DayPath before = DayPath.of(vis, wake - 30);
        ok("before the wake-up the sun waits at the start and it is night", near(before.sun, 0f) && before.night && before.remaining == bed - (wake - 30));
        DayPath asleep = DayPath.of(vis, bed + 60);
        ok("during Sleep the sun waits at the end, and the time left is to the wake-up",
                near(asleep.sun, 1f) && asleep.night && asleep.toWake && asleep.remaining == vis.slots.get(1).end - (bed + 60));
        DayPath after = DayPath.of(vis, vis.slots.get(1).end + 5);
        ok("a time past the plan day never gives a sun off the path or a negative time", after.sun >= 0f && after.sun <= 1f && after.remaining >= 0);

        Routine g = m.addBare("Empty", m);
        g.blocks.add(g.blocks.size() - 2, new Routine.Block(Routine.TASK, "Study", 120));
        for (Routine.Block b : g.blocks) if (b.quiet) b.mins -= 120;
        DayPath three = DayPath.of(Routine.withoutQuiet(g.compute()), wake + 100);
        ok("a slot added gets a dot and the day is no longer only the basics", three.marks.size() == 2 && !three.onlyBasics && three.marks.get(1).at > 0f && three.marks.get(1).at < 1f);

        Routine.Schedule fs = RoutineTemplates.build(0).compute();
        DayPath full = DayPath.of(fs, fs.slots.get(0).start + 600);
        boolean inOrder = true;
        for (int i = 1; i < full.marks.size(); i++) if (full.marks.get(i).at < full.marks.get(i - 1).at) inOrder = false;
        ok("a full routine is not only the basics and its dots are in order on the path", !full.onlyBasics && inOrder && full.marks.size() > 5);
        ok("a schedule with no slots has no path", DayPath.of(new Routine.Schedule(), 0) == null && DayPath.of(null, 0) == null);
        ok("the path is drawn only when there is room for it", !DayPath.fits(300f, 1f) && DayPath.fits(DayPath.MIN_SPACE, 1f) && !DayPath.fits(DayPath.MIN_SPACE * 2f - 1f, 2f));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
