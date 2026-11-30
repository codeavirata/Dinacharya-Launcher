package app.dinacharya.wallpaper;

/** A new routine starts with only the start-of-day alarm and Sleep, begins when the main routine does, and slots added to it take their time from Sleep. */
public class BareRoutineTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    public static void main(String[] a) {
        Routine m = Routine.sample();
        m.anchor = 6 * 60 + 15;
        int before = m.others.size();
        Routine b = m.addBare("Weekend", m);
        ok("it is added as another routine, under its name", m.others.size() == before + 1 && m.others.get(before) == b && b.name.equals("Weekend"));
        ok("it holds exactly two slots: the start-of-day alarm, then Sleep", b.blocks.size() == 2
                && b.blocks.get(0).wake && b.blocks.get(0).title.equals("Wake up & freshen up") && b.blocks.get(0).kind == Routine.PERSONAL
                && b.blocks.get(1).kind == Routine.SLEEP && b.blocks.get(1).title.equals("Sleep") && !b.blocks.get(1).wake);
        ok("together they are exactly 24 hours", b.totalMinutes() == 1440 && b.blocks.get(0).mins == Routine.BARE_WAKE_MINS);
        Routine.Schedule sc = b.compute();
        ok("the day begins when the main routine's does", sc.start == 6 * 60 + 15 && sc.mode == Routine.MODE_WAKE && sc.hasSleep);
        ok("nothing of the main routine's slots comes along", b.blocks.stream().noneMatch(x -> x.title.equals("Breakfast")));
        ok("the types of the two slots exist", m.findSub(Routine.PERSONAL, "Personal") != null && m.findSub(Routine.SLEEP, "Sleep") != null
                && b.blocks.get(0).sub.equals("Personal") && b.blocks.get(1).sub.equals("Sleep"));
        ok("saving and reading it back keeps both slots and the alarm", roundTrip(m, before));

        // a task start does not move the day: the main routine counts from its first task, the bare one from its wake-up
        Routine t = Routine.sample();
        t.mode = Routine.MODE_TASK;
        t.anchor = 8 * 60;
        Routine tb = t.addBare("Rest day", t);
        ok("a main routine counted from its first task gives a bare one that begins at that routine's wake-up time", tb.mode == Routine.MODE_WAKE
                && tb.anchor == t.compute().start && tb.compute().start == t.compute().start);

        // adding a slot takes from Sleep, and the day stays 24 hours
        Routine.Block nb = new Routine.Block(Routine.TASK, "Study", 120);
        Routine.Block placed = SlotOps.insertBelow(b, 0, nb);
        ok("a slot can be added between them, 2 hours", placed == nb && b.blocks.size() == 3 && b.blocks.get(1) == nb);
        ok("Sleep gave its time and the day is still 24 hours", b.blocks.get(2).kind == Routine.SLEEP && b.blocks.get(2).mins == 1440 - 30 - 120 && b.totalMinutes() == 1440);
        ok("the wake-up time did not move", b.compute().start == 6 * 60 + 15);
        ok("Sleep can be given up to its 4-hour floor: about 19 hours of slots fit", SlotOps.maxAddMinutes(b, 1) > 0);

        // a copy still copies
        Routine c = m.addOther("Copy", m);
        ok("copying a routine still copies every slot", c.blocks.size() == m.blocks.size());
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }

    static boolean roundTrip(Routine m, int idx) {
        Routine back = Routine.parse(m.serialize());
        if (back == null || back.others.size() <= idx) return false;
        Routine o = back.others.get(idx);
        return o.blocks.size() == 2 && o.blocks.get(0).wake && o.blocks.get(1).kind == Routine.SLEEP && o.totalMinutes() == 1440;
    }
}
