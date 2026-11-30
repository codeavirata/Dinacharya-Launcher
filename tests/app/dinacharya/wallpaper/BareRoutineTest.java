package app.dinacharya.wallpaper;

/** A new empty day is the wake-up alarm, a hidden Free time and Sleep; it begins when the main routine does, and slots added to it take their time from the Free time (see EmptyDayTest for the Free time's own rules). */
public class BareRoutineTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    public static void main(String[] a) {
        Routine m = Routine.sample();
        m.anchor = 6 * 60 + 15;
        int before = m.others.size();
        Routine b = m.addBare("Weekend", m);
        ok("it is added as another routine, under its name", m.others.size() == before + 1 && m.others.get(before) == b && b.name.equals("Weekend"));
        ok("it holds three slots: the wake-up alarm, the hidden Free time, then Sleep", b.blocks.size() == 3
                && b.blocks.get(0).wake && b.blocks.get(0).title.equals("Wake up & freshen up") && b.blocks.get(0).kind == Routine.PERSONAL
                && b.blocks.get(1).quiet && b.blocks.get(1).title.equals(Routine.FREE_TITLE) && !b.blocks.get(1).alarm
                && b.blocks.get(2).kind == Routine.SLEEP && b.blocks.get(2).title.equals("Sleep") && !b.blocks.get(2).wake);
        int mainSleep = m.blocks.get(m.blocks.size() - 1).mins;
        int wantSleep = Math.max(SlotOps.SLEEP_MIN, Math.min(Routine.BARE_SLEEP_MAX, mainSleep));
        ok("Sleep is as long as the main routine's (kept within 4 hours and 11 hours 50), never 23 hours", b.blocks.get(2).mins == wantSleep && wantSleep <= 710);
        ok("the three are exactly 24 hours, the wake-up 30 minutes", b.totalMinutes() == 1440 && b.blocks.get(0).mins == Routine.BARE_WAKE_MINS
                && b.blocks.get(1).mins == 1440 - Routine.BARE_WAKE_MINS - wantSleep);
        Routine.Schedule sc = b.compute();
        ok("the day begins when the main routine's does", sc.start == 6 * 60 + 15 && sc.mode == Routine.MODE_WAKE && sc.hasSleep);
        ok("nothing of the main routine's slots comes along", b.blocks.stream().noneMatch(x -> x.title.equals("Breakfast")));
        ok("the types of the slots exist, and no new type was made for the Free time", m.findSub(Routine.PERSONAL, "Personal") != null && m.findSub(Routine.SLEEP, "Sleep") != null
                && b.blocks.get(0).sub.equals("Personal") && b.blocks.get(1).sub.equals("Personal") && b.blocks.get(2).sub.equals("Sleep"));
        ok("saving and reading it back keeps the slots, the alarm and the hidden Free time", roundTrip(m, before));

        // a task start does not move the day: the main routine counts from its first task, the bare one from its wake-up
        Routine t = Routine.sample();
        t.mode = Routine.MODE_TASK;
        t.anchor = 8 * 60;
        Routine tb = t.addBare("Rest day", t);
        ok("a main routine counted from its first task gives a bare one that begins at that routine's wake-up time", tb.mode == Routine.MODE_WAKE
                && tb.anchor == t.compute().start && tb.compute().start == t.compute().start);

        // adding a slot takes from the Free time, Sleep does not change, and the day stays 24 hours
        Routine.Block nb = new Routine.Block(Routine.TASK, "Study", 120);
        int freeBefore = b.blocks.get(1).mins;
        Routine.Block placed = SlotOps.insertBelow(b, 0, nb);
        ok("a slot can be added after the wake-up, 2 hours", placed == nb && b.blocks.size() == 4 && b.blocks.get(1) == nb);
        ok("the Free time gave its time, Sleep is unchanged and the day is still 24 hours", b.blocks.get(2).quiet && b.blocks.get(2).mins == freeBefore - 120
                && b.blocks.get(3).kind == Routine.SLEEP && b.blocks.get(3).mins == wantSleep && b.totalMinutes() == 1440);
        ok("the wake-up time did not move", b.compute().start == 6 * 60 + 15);
        ok("more slots fit: the Free time and then Sleep's hours above 4", SlotOps.maxAddMinutes(b, 1) > 0);

        // a one-time routine can start bare too, and a date keeps one only
        java.time.LocalDate day = java.time.LocalDate.of(2026, 12, 5);
        int temps = m.temps.size();
        Routine tb1 = m.addTempBare(day, "Sat 5 Dec", m);
        ok("a bare one-time routine is listed under its date with the wake-up alarm and Sleep", m.temps.size() == temps + 1 && tb1.tempDate.equals(day)
                && tb1.blocks.size() == 3 && tb1.blocks.get(0).wake && tb1.blocks.get(1).quiet && tb1.blocks.get(2).kind == Routine.SLEEP && tb1.totalMinutes() == 1440
                && tb1.compute().start == m.compute().start && !m.others.contains(tb1));
        Routine tb2 = m.addTempBare(day, "Again", m);
        ok("a second one for the same date replaces the first", m.temps.size() == temps + 1 && m.tempFor(day) == tb2 && tb2 != tb1);
        ok("a bare one-time routine is saved and read back", Routine.parse(m.serialize()).tempFor(day) != null
                && Routine.parse(m.serialize()).tempFor(day).blocks.size() == 3 && Routine.parse(m.serialize()).tempFor(day).blocks.get(1).quiet);

        // days ticked in the sheet go to the routine; the others stay as they were
        Routine d = Routine.sample();
        Routine we = d.addBare("Weekend", d);
        int k = d.others.size();
        d.dayUse[2] = 0;
        int moved = d.giveDays(k, new boolean[]{false, false, false, false, false, true, true});
        ok("Saturday and Sunday now follow it, the other days do not change", moved == 2 && d.dayUse[5] == k && d.dayUse[6] == k && d.dayUse[0] == 0 && d.dayUse[2] == 0 && d.routineAt(k) == we);
        ok("giving the same days again changes nothing", d.giveDays(k, new boolean[]{false, false, false, false, false, true, true}) == 0);
        ok("a day that followed another routine moves to the new one", d.addBare("Gym", d) != null && d.giveDays(d.others.size(), new boolean[]{false, false, false, false, false, true, false}) == 1 && d.dayUse[5] == d.others.size() && d.dayUse[6] == k);
        ok("no days ticked, or a routine that does not exist, changes nothing", d.giveDays(1, new boolean[7]) == 0 && d.giveDays(99, new boolean[]{true, true, true, true, true, true, true}) == 0 && d.giveDays(-1, null) == 0);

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
        return o.blocks.size() == 3 && o.blocks.get(0).wake && o.blocks.get(1).quiet && o.blocks.get(1).mins == m.others.get(idx).blocks.get(1).mins
                && o.blocks.get(2).kind == Routine.SLEEP && o.totalMinutes() == 1440;
    }
}
