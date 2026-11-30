package app.dinacharya.wallpaper;

/** What the morning scene says: the sun, the time awake and left, tonight's Sleep, the greeting, and when the scene is drawn at all. */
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
        ok("an empty day is only the basics", p.onlyBasics);
        ok("the path runs from the wake-up to the start of Sleep", p.wakeAt == wake && p.bedAt == bed);
        ok("the sun is 100 minutes along and up", near(p.sun, 100f / (bed - wake)) && !p.night && p.awake == 100);
        ok("the time left is to bedtime", !p.toWake && p.remaining == bed - wake - 100);
        ok("tonight's Sleep is the Sleep slot's length", p.sleepMins == vis.slots.get(1).end - vis.slots.get(1).start);

        DayPath before = DayPath.of(vis, wake - 30);
        ok("before the wake-up the sun waits at the start, it is night and no time is awake",
                near(before.sun, 0f) && before.night && before.awake == 0 && before.remaining == bed - (wake - 30));
        DayPath asleep = DayPath.of(vis, bed + 60);
        ok("during Sleep the sun waits at the end, and the time left is to the wake-up",
                near(asleep.sun, 1f) && asleep.night && asleep.toWake && asleep.remaining == vis.slots.get(1).end - (bed + 60) && asleep.awake == bed - wake);
        DayPath after = DayPath.of(vis, vis.slots.get(1).end + 5);
        ok("a time past the plan day never gives a sun off the path or a negative time", after.sun >= 0f && after.sun <= 1f && after.remaining >= 0);

        Routine g = m.addBare("Empty", m);
        g.blocks.add(g.blocks.size() - 2, new Routine.Block(Routine.TASK, "Study", 120));
        for (Routine.Block b : g.blocks) if (b.quiet) b.mins -= 120;
        ok("a slot added means the day is no longer only the basics", !DayPath.of(Routine.withoutQuiet(g.compute()), wake + 100).onlyBasics);
        Routine.Schedule fs = RoutineTemplates.build(0).compute();
        ok("a full routine is not only the basics", !DayPath.of(fs, fs.slots.get(0).start + 600).onlyBasics);
        ok("a schedule with no slots has no scene", DayPath.of(new Routine.Schedule(), 0) == null && DayPath.of(null, 0) == null);

        ok("the greeting follows the hour", DayPath.greeting(5, false).equals("Good morning") && DayPath.greeting(11, false).equals("Good morning")
                && DayPath.greeting(12, false).equals("Good afternoon") && DayPath.greeting(17, false).equals("Good evening")
                && DayPath.greeting(21, false).equals("Good night") && DayPath.greeting(3, false).equals("Good night"));
        ok("at night (before the wake-up or in Sleep) it is always good night", DayPath.greeting(9, true).equals("Good night"));
        ok("the scene is drawn only when there is room for it", !DayPath.fits(500f, 1f) && DayPath.fits(DayPath.MIN_SPACE, 1f) && !DayPath.fits(DayPath.MIN_SPACE * 2f - 1f, 2f));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
