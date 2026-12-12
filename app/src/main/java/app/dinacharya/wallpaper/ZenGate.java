package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;

/**
 * Where Monk mode is brought up from: a screen that is in front (the home screen, the alarm screen after a slot was started) asks here, and Monk mode
 * opens when one is running (also after a restart), one has ended and its end screen was not seen yet, or a slot held by Monk mode has begun and the
 * person was not asked about this run yet ("Enter Monk mode" or "Not now" is an answer, asked once for each run of a slot, and never in the middle of a
 * run or in the rest that follows one: {@link MonkPlan}).
 */
final class ZenGate {
    private ZenGate() {
    }

    /** What the slot going on asks for now ({@link MonkPlan#ASK}, {@link MonkPlan#WAIT} or {@link MonkPlan#NO}), given the last run saved. */
    static int slotAsk(Context c, long now, ZenRules.State last) {
        SlotNow n = ZenClock.slotNow(c);   // its times counted by the trusted clock, like `now`
        if (!n.zen || n.kind < 0 || n.endMs <= now) return MonkPlan.NO;
        boolean running = last != null && last.live(now);
        long lastEnd = last != null && last.startMs > 0 ? last.endMs : 0L;
        return MonkPlan.ask(true, ZenRules.key(n.day, n.src, n.startMs), ZenStore.asked(c), running, now, n.endMs, lastEnd);
    }

    /** Opens Monk mode when it is due. Returns true when it did (the caller has nothing more to show). */
    static boolean check(Activity a) {
        try {
            long now = ZenClock.now(a);
            ZenRules.State s = ZenStore.state(a);
            boolean open = s != null && (s.live(now) || s.ended(now));
            if (!open) open = slotAsk(a, now, s) == MonkPlan.ASK;
            if (open) {
                a.startActivity(ZenActivity.intent(a));
                return true;
            }
        } catch (RuntimeException e) {
            CrashLog.note(a, "monk gate", e);
        }
        return false;
    }

    /** True when the person may start Monk mode from the Home tab now: Pro, none running, and the rest after the last run is over. */
    static boolean mayStartNow(Context c) {
        long now = ZenClock.now(c);
        return MonkPlan.mayStart(now, ZenStore.running(c), ZenStore.lastEnd(c));
    }

    /** True when Monk mode is open to this person (strict locks are Pro). */
    static boolean pro(Context c) {
        try {
            return DayPass.has(Pro.open(c), DayPass.LOCK_STRICT);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
