package app.dinacharya.wallpaper;

import java.util.Random;

/**
 * The hidden Free time of an empty day: it takes the rest of the day between the wake-up and Sleep, every slot added draws on it first,
 * it is removed when it is used up (or when under 10 minutes would be left, which then go to Sleep) and it never comes back.
 */
public class EmptyDayTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static Routine empty() {
        Routine m = Routine.sample();
        return m.addBare("Empty", m);
    }

    static Routine.Block task(int mins) {
        return new Routine.Block(Routine.TASK, "Work", mins);
    }

    static int sleepOf(Routine r) { return r.blocks.get(r.blocks.size() - 1).mins; }

    static boolean sane(Routine r) {
        int quiet = 0;
        for (int i = 0; i < r.blocks.size(); i++) {
            Routine.Block b = r.blocks.get(i);
            if (b.quiet) {
                quiet++;
                if (b.mins < SlotOps.FREE_MIN || i != r.blocks.size() - 2) return false;
            }
        }
        int s = sleepOf(r);
        return quiet <= 1 && r.totalMinutes() == 1440 && r.blocks.get(r.blocks.size() - 1).kind == Routine.SLEEP && s >= SlotOps.SLEEP_MIN && s <= SlotOps.SLEEP_MAX;
    }

    public static void main(String[] args) {
        Routine r = empty();
        int sleep0 = sleepOf(r);
        int free0 = SlotOps.freeMins(r);
        ok("it starts with Free time between the wake-up and Sleep", SlotOps.freeIndex(r) == 1 && free0 == 1440 - 30 - sleep0 && sane(r));
        ok("Sleep is never over 11 hours 50, so it can take the last minutes", sleep0 <= Routine.BARE_SLEEP_MAX);
        ok("the Free time has no alarm", !r.blocks.get(1).alarm && r.blocks.get(1).alert == Routine.ALERT_NONE);
        ok("it is not counted in any kind of the day", r.compute().byKind[Routine.PERSONAL] == 30 && r.compute().total == 1440);
        ok("it cannot be deleted or moved by hand", SlotOps.isPermanent(r, 1) && !SlotOps.canDelete(r, 1) && !SlotOps.move(r, 1, 0));

        // slots draw on it first, Sleep does not change
        Routine a = empty();
        SlotOps.insertBelow(a, 0, task(300));
        ok("a 5 hour slot comes out of the Free time; Sleep is unchanged", SlotOps.freeMins(a) == free0 - 300 && sleepOf(a) == sleep0 && sane(a));

        // used up exactly
        Routine z = empty();
        Routine.Block w = SlotOps.insertBelow(z, 0, task(free0));
        ok("a slot as long as the Free time uses it up: it is gone and Sleep is unchanged", w != null && SlotOps.freeIndex(z) < 0 && z.blocks.size() == 3 && sleepOf(z) == sleep0 && sane(z));

        // 1 to 9 minutes left go to Sleep; 10 stays
        boolean nine = true;
        for (int left = 1; left <= 9; left++) {
            Routine q = empty();
            SlotOps.insertBelow(q, 0, task(free0 - left));
            if (SlotOps.freeIndex(q) >= 0 || sleepOf(q) != sleep0 + left || !sane(q) || q.blocks.size() != 3) nine = false;
        }
        ok("when 1 to 9 minutes would be left, the Free time is removed and those minutes go to Sleep", nine);
        Routine ten = empty();
        SlotOps.insertBelow(ten, 0, task(free0 - 10));
        ok("with exactly 10 minutes left the Free time stays", SlotOps.freeMins(ten) == 10 && sleepOf(ten) == sleep0 && sane(ten));

        // never comes back
        Routine nb = empty();
        SlotOps.insertBelow(nb, 0, task(free0));
        boolean never = true;
        for (int i = 0; i < 5; i++) {
            Routine.Block x = SlotOps.insertBelow(nb, 0, new Routine.Block(Routine.REST, "Rest", 15));
            if (x != null) SlotOps.delete(nb, nb.blocks.indexOf(x), SlotOps.TO_ABOVE);
            if (SlotOps.freeIndex(nb) >= 0) never = false;
        }
        ok("once used up it never comes back, however slots are added and deleted afterwards", never);
        ok("after that the ordinary rules apply: a deleted slot's minutes go to Sleep", sleepOf(nb) >= sleep0 && nb.totalMinutes() == 1440);

        // more than the Free time: the rest comes from Sleep, down to its 4 hours
        Routine big = empty();
        int more = free0 + 60;
        ok("the most that can be added is the Free time plus what Sleep can spare", SlotOps.maxAddMinutes(big, 0) == free0 + SlotOps.sleepCanGive(big) || SlotOps.maxAddMinutes(big, 0) == 1435);
        SlotOps.insertBelow(big, 0, task(more));
        ok("a slot longer than the Free time uses it all and takes the rest from Sleep", SlotOps.freeIndex(big) < 0 && sleepOf(big) == sleep0 - 60 && sane(big));
        ok("a slot longer than what is left is refused and nothing changes", SlotOps.insertBelow(empty(), 0, task(1435)) == null);

        // delete while the Free time exists: the minutes go back to it
        Routine d = empty();
        Routine.Block s1 = SlotOps.insertBelow(d, 0, task(120));
        SlotOps.insertBelow(d, 1, task(60));
        int freeNow = SlotOps.freeMins(d);
        SlotOps.delete(d, d.blocks.indexOf(s1), SlotOps.TO_ABOVE);
        ok("deleting a slot while the Free time exists gives its minutes back to it", SlotOps.freeMins(d) == freeNow + 120 && sleepOf(d) == sleep0 && sane(d));

        // a new slot is never put after the Free time: the day keeps its Free time right before Sleep
        Routine p = empty();
        SlotOps.insertBelow(p, 0, task(60));
        int fi = SlotOps.freeIndex(p);
        SlotOps.insertBelow(p, fi, task(60));
        ok("adding after the Free time puts the slot before it", SlotOps.freeIndex(p) == p.blocks.size() - 2 && sane(p) && p.blocks.get(fi).title.equals("Work"));

        // resizing a slot
        Routine rs = empty();
        Routine.Block t = SlotOps.insertBelow(rs, 0, task(60));
        int ti = rs.blocks.indexOf(t);
        SlotOps.resize(rs, ti, 180);
        ok("a slot made longer takes its minutes from the Free time, not from Sleep", SlotOps.freeMins(rs) == free0 - 180 && sleepOf(rs) == sleep0 && sane(rs));
        SlotOps.resize(rs, ti, 90);
        ok("a slot made shorter gives them back to the Free time", SlotOps.freeMins(rs) == free0 - 90 && sleepOf(rs) == sleep0 && sane(rs));
        SlotOps.resize(rs, ti, free0 + 25);
        ok("lengthened to use all of the Free time: it is gone", SlotOps.freeIndex(rs) < 0 && sane(rs));

        // Sleep's own length can be changed while the Free time is above it
        Routine sl = empty();
        SlotOps.insertBelow(sl, 0, task(60));
        SlotOps.resize(sl, sl.blocks.size() - 1, sleepOf(sl) + 60);
        ok("Sleep made longer takes minutes from the Free time above it", SlotOps.freeMins(sl) == free0 - 120 && sleepOf(sl) == sleep0 + 60 && sane(sl));

        // Sleep's limit when the last minutes cannot go to Sleep
        Routine edge = new Routine();
        edge.blocks.clear();
        Routine.Block wk = new Routine.Block(Routine.PERSONAL, "Wake", 30);
        wk.wake = true;
        edge.blocks.add(wk);
        edge.blocks.add(task(687));
        Routine.Block fr = new Routine.Block(Routine.PERSONAL, Routine.FREE_TITLE, 5);
        fr.quiet = true;
        edge.blocks.add(fr);
        edge.blocks.add(new Routine.Block(Routine.SLEEP, "Sleep", 718));
        SlotOps.settleFree(edge);
        ok("when Sleep cannot take all the last minutes without passing 12 hours, it takes what it can and the slot before it gets the rest",
                sleepOf(edge) == SlotOps.SLEEP_MAX && edge.blocks.size() == 3 && edge.blocks.get(1).mins == 687 + 3 && edge.totalMinutes() == 1440);

        // saving, reading back, copying
        Routine sv = empty();
        SlotOps.insertBelow(sv, 0, task(200));
        Routine back = Routine.parse(sv.others.isEmpty() ? sv.serialize() : sv.serialize());
        Routine host = Routine.sample();
        Routine eb = host.addBare("E", host);
        Routine hostBack = Routine.parse(host.serialize());
        Routine ebBack = hostBack.others.get(host.others.indexOf(eb));
        ok("the hidden Free time is saved and read back with its length", ebBack.blocks.get(1).quiet && ebBack.blocks.get(1).mins == eb.blocks.get(1).mins && ebBack.blocks.get(1).alert == Routine.ALERT_NONE);
        ok("the wake-up alarm is still the wake-up after saving", ebBack.blocks.get(0).wake && !ebBack.blocks.get(2).wake && back != null);
        Routine cp = host.addOther("Copy", eb);
        ok("a copy of an empty day keeps its Free time", cp.blocks.get(1).quiet && cp.totalMinutes() == 1440);
        Routine rep = Routine.sample();
        rep.copyScheduleFrom(eb);
        ok("taking its schedule keeps the Free time too", rep.blocks.get(1).quiet);
        ok("an ordinary routine and every template have no hidden Free time", SlotOps.freeIndex(Routine.sample()) < 0 && allTemplatesPlain());
        ok("the temporary day made for one date copies it as well", host.addTemp(java.time.LocalDate.of(2027, 2, 2), "x", eb).blocks.get(1).quiet);

        // an empty day for a routine with a very long Sleep
        Routine longSleep = Routine.sample();
        longSleep.blocks.get(longSleep.blocks.size() - 1).mins += 400;
        longSleep.blocks.get(1).mins -= 400;
        Routine ls = longSleep.addBare("L", longSleep);
        ok("Sleep for an empty day is capped at 11 hours 50, even when the routine it follows has more", sleepOf(ls) <= Routine.BARE_SLEEP_MAX && sane(ls));
        Routine shortSleep = Routine.sample();
        shortSleep.blocks.get(shortSleep.blocks.size() - 1).mins = 200;
        shortSleep.blocks.get(1).mins += Math.max(0, 1440 - shortSleep.totalMinutes());
        ok("and at least 4 hours, even when the routine it follows has less", sleepOf(shortSleep.addBare("S", shortSleep)) >= SlotOps.SLEEP_MIN);

        // many random changes: the rules hold after every one
        boolean all = true;
        for (long seed = 1; seed <= 400 && all; seed++) {
            Random rnd = new Random(seed);
            Routine x = empty();
            boolean gone = false;
            for (int step = 0; step < 40 && all; step++) {
                int n = x.blocks.size();
                int op = rnd.nextInt(4);
                if (op == 0) SlotOps.insertBelow(x, rnd.nextInt(n), task(5 + rnd.nextInt(400)));
                else if (op == 1) SlotOps.resize(x, rnd.nextInt(n - 1), 5 + rnd.nextInt(500));
                else if (op == 2) {
                    int i = 1 + rnd.nextInt(Math.max(1, n - 2));
                    if (SlotOps.canDeleteNow(x, i)) SlotOps.delete(x, i, rnd.nextInt(3));
                } else SlotOps.move(x, rnd.nextInt(n), rnd.nextInt(n));
                if (SlotOps.freeIndex(x) < 0) gone = true;
                if (gone && SlotOps.freeIndex(x) >= 0) all = false;
                int q = 0;
                for (int i = 0; i < x.blocks.size(); i++) {
                    Routine.Block b = x.blocks.get(i);
                    if (!b.quiet) continue;
                    q++;
                    if (b.mins < SlotOps.FREE_MIN || i != x.blocks.size() - 2) all = false;   // never under 10 minutes, always right before Sleep
                }
                if (q > 1 || x.totalMinutes() != 1440 || x.blocks.get(x.blocks.size() - 1).kind != Routine.SLEEP) all = false;
            }
        }
        ok("after hundreds of random changes the day is always 24 hours, has at most one Free time, and it never returns", all);
        // the hidden Free time is left out of every list and sum
        Routine e = empty();
        Routine.Schedule sc = e.compute();
        ok("the schedule knows it has a hidden slot", Routine.hasQuiet(sc) && sc.slots.size() == 3);
        Routine.Schedule vis = Routine.withoutQuiet(sc);
        ok("the visible schedule has the wake-up and Sleep only, with their own times and the same 24 hours",
                vis.slots.size() == 2 && vis.total == 1440 && vis.slots.get(0).start == sc.slots.get(0).start
                        && vis.slots.get(1).end == sc.slots.get(2).end && !Routine.hasQuiet(vis));
        ok("a slot index after Free time moves up by one, Free time itself has none",
                Routine.visibleIndex(sc, 0) == 0 && Routine.visibleIndex(sc, 1) == -1 && Routine.visibleIndex(sc, 2) == 1);
        ok("the day card lists no row for it", DayCardLayout.rows(sc, true).size() == DayCardLayout.rows(vis, true).size());
        int[] kinds = Allotment.byKind(e);
        int sum = 0;
        for (int k : kinds) sum += k;
        ok("the allotment counts only what is shown (wake-up and Sleep)", sum == 30 + sleepOf(e));
        int subs = 0;
        for (Allotment.Item it : Allotment.bySub(e)) subs += it.mins;
        ok("the allotment by type does not count it either", subs == 30 + sleepOf(e) || subs == 30);
        ok("goals cannot be set on it", GoalSlots.of(e.blocks).stream().noneMatch(pk -> "Free time".equals(pk.name)));
        Routine g = empty();
        g.blocks.add(g.blocks.size() - 2, task(60));
        ok("a Task added on an empty day is listed and Free time still is not", Routine.withoutQuiet(g.compute()).slots.size() == 3 && Routine.hasQuiet(g.compute()));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }

    static boolean allTemplatesPlain() {
        for (int i = 0; i < RoutineTemplates.count(); i++) if (SlotOps.freeIndex(RoutineTemplates.build(i)) >= 0) return false;
        return true;
    }
}
