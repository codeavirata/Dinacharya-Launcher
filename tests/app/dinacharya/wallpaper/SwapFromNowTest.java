package app.dinacharya.wallpaper;

import java.time.*;

/**
 * Swap (and "Start it now" on a missed slot) in the middle of a slot: every change applies from the moment it was made, like Change plan.
 * The minutes that went by before the tap keep what they were; only what is left of the slot trades, renames or gives way.
 */
public class SwapFromNowTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static final ZoneId Z = ZoneId.of("Asia/Kolkata");
    static final long MIN = 60000L;
    static final LocalDate DAY = LocalDate.of(2026, 10, 20);

    static Routine routine() {
        Routine r = Routine.sample();
        r.mode = Routine.MODE_WAKE;
        r.anchor = 330;
        return r;
    }

    static Plan.DayPlan plan(Routine r, Overrides ov) { return Plan.plan(r, ov, DAY, Z); }

    static int total(Plan.DayPlan p) { int s = 0; for (Routine.Slot sl : p.sc.slots) s += sl.block.mins; return s; }

    /** The title of what the plan has at a moment. */
    static String at(Plan.DayPlan p, long ms) {
        for (int i = 0; i < p.sc.slots.size(); i++) if (ms >= p.slotStartMs(i) && ms < p.slotEndMs(i)) return p.sc.slots.get(i).block.title;
        return "?";
    }

    static int srcAt(Plan.DayPlan p, long ms) {
        for (int i = 0; i < p.sc.slots.size(); i++) if (ms >= p.slotStartMs(i) && ms < p.slotEndMs(i)) return p.sc.slots.get(i).block.src;
        return -99;
    }

    /** The plan as one line, to compare two plans. */
    static String line(Plan.DayPlan p) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.sc.slots.size(); i++) sb.append(p.sc.slots.get(i).block.src).append(':').append(p.sc.slots.get(i).block.title).append(':').append(p.sc.slots.get(i).block.mins).append(';');
        return sb.toString();
    }

    public static void main(String[] a) {
        Routine r = routine();
        Plan.DayPlan base = plan(r, new Overrides());
        int n = base.sc.slots.size();
        int src = 3;                       // Morning focus block, 120 min
        int next = 4;                      // Short break, 15 min, right after it
        int later = 5;                     // Reading & notes, 90 min, after the break
        String srcT = base.sc.slots.get(src).block.title;
        String nextT = base.sc.slots.get(next).block.title;
        String laterT = base.sc.slots.get(later).block.title;
        long s0 = base.slotStartMs(src);
        long e0 = base.slotEndMs(src);
        int len = base.sc.slots.get(src).block.mins;
        long now = s0 + 40 * MIN + 20000L;           // 40 minutes and 20 seconds into the slot

        // ---- Swap names, the rest of the slot: the 40 minutes that went by stay as they were
        Overrides ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, now, 0L, next, nextT, base.sc.slots.get(next).block.mins, false, 0);
        Plan.DayPlan p = plan(r, ov);
        ok("names: the minutes before the tap keep their name", at(p, s0 + 10 * MIN).equals(srcT) && at(p, s0 + 39 * MIN).equals(srcT));
        ok("names: the rest of the slot takes the other name from the moment", at(p, s0 + 40 * MIN).equals(nextT) && at(p, e0 - MIN).equals(nextT));
        ok("names: the other slot takes this name for all its time", at(p, base.slotStartMs(next) + MIN).equals(srcT));
        ok("names: the day keeps its length", total(p) == total(base) && p.sc.slots.size() == n + 1);
        ok("names: later slots keep their start", p.slotStartMs(p.sc.slots.size() - 1) == base.slotStartMs(n - 1));

        // ---- Swap names, only the first 30 minutes from now: counted from the tap, not from the slot's start
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, now, 0L, next, nextT, base.sc.slots.get(next).block.mins, false, 30);
        p = plan(r, ov);
        ok("30 min: nothing before the tap changed", at(p, s0 + 10 * MIN).equals(srcT) && at(p, s0 + 39 * MIN).equals(srcT));
        ok("30 min: the 30 minutes start at the tap", at(p, s0 + 40 * MIN).equals(nextT) && at(p, s0 + 69 * MIN).equals(nextT));
        ok("30 min: then the slot goes back to the plan", at(p, s0 + 70 * MIN).equals(srcT) && at(p, e0 - MIN).equals(srcT));
        long nextStart = base.slotStartMs(next);
        int otherCut = Math.min(30, Math.max(SlotPlay.STEP, base.sc.slots.get(next).block.mins - SlotPlay.STEP));   // the other slot gives what it can spare
        ok("30 min: the other slot's first minutes take this name", at(p, nextStart + MIN).equals(srcT) && at(p, nextStart + (otherCut + 1) * MIN).equals(nextT));
        ok("30 min: the day keeps its length", total(p) == total(base));
        // asking for more than is left is cut to what is left
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, now, 0L, next, nextT, base.sc.slots.get(next).block.mins, false, len - 5);
        p = plan(r, ov);
        ok("more than is left: the rest of the slot, and not a minute into the next", at(p, s0 + 40 * MIN).equals(nextT) && at(p, e0 - MIN).equals(nextT) && total(p) == total(base));

        // ---- Swap places with the slot right after: what is done stays, what is left trades
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, now, 0L, next, nextT, base.sc.slots.get(next).block.mins, true, 0);
        p = plan(r, ov);
        ok("places: the 40 minutes before the tap stay", srcAt(p, s0 + 10 * MIN) == src && srcAt(p, s0 + 39 * MIN) == src);
        ok("places: the other slot begins at the tap", srcAt(p, s0 + 40 * MIN) == next && srcAt(p, s0 + 54 * MIN) == next);
        ok("places: then the rest of this slot", srcAt(p, s0 + 55 * MIN) == src && srcAt(p, e0 - MIN) == src);
        ok("places: the slot after them keeps its start", srcAt(p, e0 + 15 * MIN) == later && p.slotStartMs(indexOfSrc(p, later)) == base.slotStartMs(later));
        ok("places: the day keeps its length", total(p) == total(base));
        // the wake-up alarm of the day stays with the first piece
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, 0, "Wake up & freshen up", base.slotStartMs(0) + 10 * MIN, 0L, 1, "Yoga & stretching", 45, true, 0);
        p = plan(r, ov);
        ok("places: a slot with the wake-up alarm keeps it on its first piece", p.sc.slots.get(0).block.wake && !p.sc.slots.get(1).block.wake && p.sc.slots.get(0).block.src == 0);

        // ---- Swap places with a slot further on: the slots between move up
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, now, 0L, later, laterT, base.sc.slots.get(later).block.mins, true, 0);
        p = plan(r, ov);
        ok("far places: done part stays", srcAt(p, s0 + 39 * MIN) == src);
        ok("far places: the other slot begins at the tap", srcAt(p, s0 + 40 * MIN) == later && srcAt(p, s0 + 129 * MIN) == later);
        ok("far places: the slot between follows, then the rest of this slot", srcAt(p, s0 + 130 * MIN) == next && srcAt(p, s0 + 145 * MIN) == src && srcAt(p, base.slotEndMs(later) - MIN) == src);
        ok("far places: nothing after them moved", srcAt(p, base.slotStartMs(later + 1) + MIN) == later + 1 && total(p) == total(base));

        // ---- A slot that has not begun: as it always was
        long before = s0 - 5 * MIN;
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, before, 0L, next, nextT, base.sc.slots.get(next).block.mins, true, 0);
        Overrides old = new Overrides();
        Plan.swapPlaces(r, old, DAY, src, next);
        ok("before the slot: swap places is the old whole trade", line(plan(r, ov)).equals(line(plan(r, old))));
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, before, 0L, next, nextT, base.sc.slots.get(next).block.mins, false, 0);
        old = new Overrides();
        Plan.swap(r, old, DAY, src, srcT, 0, next, nextT, base.sc.slots.get(next).block.mins, false, 0);
        ok("before the slot: swap names is the old whole trade", line(plan(r, ov)).equals(line(plan(r, old))));
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, s0 + 20000L, 0L, next, nextT, base.sc.slots.get(next).block.mins, false, 30);
        old = new Overrides();
        Plan.swap(r, old, DAY, src, srcT, 0, next, nextT, base.sc.slots.get(next).block.mins, false, 30);
        ok("in the first minute: the same as before the slot", line(plan(r, ov)).equals(line(plan(r, old))));

        // ---- A slot answered late still trades only from now (the alarm rang at the start)
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, s0 + 10 * MIN + 5000L, s0, next, nextT, base.sc.slots.get(next).block.mins, true, 0);
        p = plan(r, ov);
        ok("late answer: the 10 minutes before it stay", srcAt(p, s0 + 9 * MIN) == src && srcAt(p, s0 + 10 * MIN) == next);

        // ---- A part that began early is traded as of its planned start, not as of now
        Overrides split = new Overrides();
        Plan.editPart(r, split, DAY, src, "Gym", 30, -1, "", 30);      // 30 min of focus, then Gym for 30, then focus again
        Plan.DayPlan sp = plan(r, split);
        int gymAt = indexOfTitle(sp, "Gym");
        long gymStart = sp.slotStartMs(gymAt);
        ReplaceFromNow early = ReplaceFromNow.forSlot(sp, src, gymStart - 10 * MIN, gymStart);
        ok("early part: counted from the part's planned start", early != null && early.lead == 30);
        ReplaceFromNow plain = ReplaceFromNow.forSlot(sp, src, gymStart + 5 * MIN, gymStart);
        ok("part going on: counted from now", plain != null && plain.lead == 35);
        ok("a slot that is not in the plan has no timing", ReplaceFromNow.forSlot(sp, 99, gymStart, 0L) == null);

        // ---- What an earlier change made in the minutes already gone is kept
        Overrides two = new Overrides();
        Plan.editPart(r, two, DAY, src, "Gym", 30, -1, "", 20);        // focus 20, Gym 30, focus 70
        long nowTwo = s0 + 60 * MIN + 1000L;
        Plan.swapAt(r, two, DAY, Z, src, srcT, nowTwo, 0L, next, nextT, base.sc.slots.get(next).block.mins, true, 0);
        p = plan(r, two);
        ok("earlier change kept: focus, Gym, focus before the tap", at(p, s0 + 10 * MIN).equals(srcT) && at(p, s0 + 30 * MIN).equals("Gym") && at(p, s0 + 55 * MIN).equals(srcT));
        ok("earlier change kept: the other slot begins at the tap", srcAt(p, s0 + 60 * MIN) == next && srcAt(p, s0 + 74 * MIN) == next);
        ok("earlier change kept: the rest of the slot follows", srcAt(p, s0 + 75 * MIN) == src && srcAt(p, e0 - MIN) == src && total(p) == total(base));

        // ---- A slot that has already begun cannot be traded; a running slot trades only with one after it
        long mid = s0 + 40 * MIN;
        ok("can trade with the next slot", ReplaceFromNow.canSwap(base, src, next, mid));
        ok("can trade with a slot further on", ReplaceFromNow.canSwap(base, src, later, mid));
        ok("cannot trade with a slot that is over", !ReplaceFromNow.canSwap(base, src, 2, mid));
        ok("cannot trade with a slot that is going on", !ReplaceFromNow.canSwap(base, src, next, base.slotStartMs(next) + MIN));
        ok("before the day every slot can trade", ReplaceFromNow.canSwap(base, src, 2, s0 - 600 * MIN) && ReplaceFromNow.canSwap(base, src, later, s0 - 600 * MIN));
        ok("a slot that has not begun can trade with an earlier one that has not begun either", ReplaceFromNow.canSwap(base, src, 2, base.slotStartMs(2) - 5 * MIN));
        ok("a slot that is not in the plan cannot be traded", !ReplaceFromNow.canSwap(base, src, 99, mid));

        // ---- A trade with an earlier slot cannot begin now: it is left out, never half done
        ov = new Overrides();
        Plan.swapPlaces(r, ov, DAY, src, 2, 40);
        ok("earlier slot: left out (the plan is as it was)", line(plan(r, ov)).equals(line(base)));

        // ---- Saved and read back
        ov = new Overrides();
        Plan.swapAt(r, ov, DAY, Z, src, srcT, now, 0L, later, laterT, 90, true, 0);
        Overrides back = Overrides.parse(ov.serialize());
        ok("the moment is saved with the trade", back.edits.size() == 1 && back.edits.get(0).with == later && back.edits.get(0).from == 40);
        ok("saved and read back it plans the same", line(plan(r, back)).equals(line(plan(r, ov))));
        Overrides oldFmt = new Overrides();
        Plan.swapPlaces(r, oldFmt, DAY, src, next);
        ok("a trade saved by the old app has no moment and still trades the whole slot", Overrides.parse(oldFmt.serialize()).edits.get(0).from == 0
                && srcAt(plan(r, Overrides.parse(oldFmt.serialize())), s0 + MIN) == next);

        // ---- Start it now on a missed slot: begins now, counted from now
        ov = new Overrides();
        int stored = Plan.editPartAt(r, ov, DAY, Z, src, "Missed slot", 30, -1, "", now, s0, 0);
        p = plan(r, ov);
        ok("start it now: the 40 minutes before stay", at(p, s0 + 10 * MIN).equals(srcT) && at(p, s0 + 39 * MIN).equals(srcT));
        ok("start it now: it runs for what was asked, from now", stored == 30 && at(p, s0 + 40 * MIN).equals("Missed slot") && at(p, s0 + 69 * MIN).equals("Missed slot") && at(p, s0 + 70 * MIN).equals(srcT));
        ov = new Overrides();
        stored = Plan.editPartAt(r, ov, DAY, Z, src, "Missed slot", 500, -1, "", now, s0, 0);
        ok("start it now: more than is left is cut to what is left", stored == len - 40 && at(plan(r, ov), e0 - MIN).equals("Missed slot") && total(plan(r, ov)) == total(base));
        ov = new Overrides();
        stored = Plan.editPartAt(r, ov, DAY, Z, src, "Missed slot", 30, -1, "", s0 - MIN, 0L, 0);
        ok("start it now: before the slot it is the first 30 minutes, as always", stored == 30 && at(plan(r, ov), s0 + MIN).equals("Missed slot") && at(plan(r, ov), s0 + 30 * MIN).equals(srcT));

        if (fails > 0) System.exit(1);
        System.out.println("ALL PASS");
    }

    static int indexOfSrc(Plan.DayPlan p, int src) {
        for (int i = 0; i < p.sc.slots.size(); i++) if (p.sc.slots.get(i).block.src == src) return i;
        return -1;
    }

    static int indexOfTitle(Plan.DayPlan p, String t) {
        for (int i = 0; i < p.sc.slots.size(); i++) if (p.sc.slots.get(i).block.title.equals(t)) return i;
        return -1;
    }
}
