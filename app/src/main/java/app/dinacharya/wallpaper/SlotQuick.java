package app.dinacharya.wallpaper;

import android.app.Activity;
import android.widget.Toast;

import java.util.List;

/**
 * "Change plan" and the to-do list of the slot going on, opened from the quick card on the home screen, so nothing sends the person to
 * the dashboard. It does what the buttons of the Now card on Home do (the same sheets and the same changes to the day); only the screen
 * it is asked from is different.
 */
final class SlotQuick {
    private SlotQuick() {
    }

    private static void say(Activity a, String msg) {
        Lang.toast(a, msg, Toast.LENGTH_SHORT).show();
    }

    /** The to-do list of the slot going on. {@code changed} runs when something in it was changed. */
    static void todos(final Activity a, final Runnable changed) {
        try {
            final Routine m = Store.load(a);
            long now = System.currentTimeMillis();
            final Plan.DayPlan saved = Plan.resolve(m, Store.overrides(a, m), now, Store.zone());
            final Plan.DayPlan p = Store.livePlan(a, m, saved, now);
            if (p.cur < 0) return;
            final Routine.Block b = p.sc.slots.get(p.cur).block;
            int index = HomePage.partIndex(saved, b, saved.tt);
            if (index < 0 || index >= saved.sc.slots.size()) return;
            Routine.Block slot = saved.sc.slots.get(index).block;
            if (slot.src < 0 || slot.skipped) {
                say(a, "This slot is skipped, so it has no to-do list");
                return;
            }
            List<Routine.Block> blocks = HomePage.blocksOf(saved);
            TodoDialog.showSlot(a, saved, slot, m.goalsFor(saved.day, blocks), TodoDialog.sectionsFor(m.forDay(saved.day), saved.day, slot, blocks), changed);
        } catch (RuntimeException e) {
            CrashLog.note(a, "quick card to-dos", e);
        }
    }

    /** "Change plan" for the slot going on (this part of it only). {@code changed} runs when the day was changed. */
    static void changePlan(final Activity a, final Runnable changed) {
        try {
            final Routine m = Store.load(a);
            long now = System.currentTimeMillis();
            final Plan.DayPlan saved = Plan.resolve(m, Store.overrides(a, m), now, Store.zone());
            final Plan.DayPlan p = Store.livePlan(a, m, saved, now);
            if (p.cur < 0) return;
            final Routine.Block b = p.sc.slots.get(p.cur).block;
            final boolean onBreak = b.live == Routine.LIVE_BREAK;
            final boolean waiting = b.live == Routine.LIVE_WAIT;
            final Routine.Block owner = HomePage.ownerBlock(saved, b, saved.tt);
            if (onBreak || waiting || owner.src < 0 || owner.skipped || owner.kind == Routine.SLEEP) {
                say(a, "The plan of this slot cannot be changed now");
                return;
            }
            final long partStart = HomePage.partStartOf(saved, b, saved.tt);
            final boolean beganEarly = b.live == Routine.LIVE_EARLY || (b.partMs > 0L && p.slotStartMs(p.cur) < b.partMs);
            final boolean allowPrev = !beganEarly && b.live != Routine.LIVE_CARRIED && HomePage.partBeforeRan(saved, p, b, saved.tt);
            ask(a, saved.day.toString(), owner.src, owner.title, partStart, allowPrev, changed);
        } catch (RuntimeException e) {
            CrashLog.note(a, "quick card change plan", e);
        }
    }

    /** The sheet of Change plan for one slot, and what each answer does to today (as on the Now card). */
    private static void ask(final Activity a, final String day, final int src, final String title, final long partStart, boolean allowPrev,
                            final Runnable changed) {
        SlotSheets.changePlan(a, day, src, title, partStart, allowPrev, new SlotSheets.ChangeHost() {
            @Override
            public void unchanged() {
                changed.run();
            }

            @Override
            public void replace(String n, int mins, int kind, String sub) {
                ReplaceFromNow.Placed p = SlotActions.changePart(a, day, src, title, n, mins, 0L, false, kind, sub, partStart);
                say(a, SlotActions.placedText(a, n, p));
                changed.run();
            }

            @Override
            public void continuePrevious(SlotActions.Prev prev, int minutes) {
                Routine base = Store.load(a);
                Plan.DayPlan dp = Plan.plan(base, Store.overrides(a, base), java.time.LocalDate.parse(day), Store.zone());
                int mi = partStart > 0 ? SlotPlay.indexOfPartStart(dp, src, partStart) : SlotPlay.indexOfSrc(dp, src);
                long slotStart = mi < 0 ? 0L : dp.slotStartMs(mi);
                long sEnd = mi < 0 ? 60 * 60000L : dp.slotEndMs(mi);
                long until = SlotActions.continueFrom(a, day, src, title, slotStart, sEnd, prev, minutes, false);
                say(a, "“" + prev.title + "” goes on until " + Routine.formatTime(HomePage.minuteOf(until), Store.load(a).fmt24));
                changed.run();
            }

            @Override
            public void swap(Routine.Block o, boolean places, boolean whole, int mins) {
                SlotActions.swapWith(a, day, src, title, partStart, o.src, o.title, o.mins, places, whole ? 0 : mins);
                say(a, "Swapped with " + o.title);
                changed.run();
            }

            @Override
            public Runnable takeOff() {
                return null;
            }
        });
    }
}
