package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.List;

/**
 * The 24-hour ring the Simple wallpaper draws under the slots when a day has few of them: one arc for every slot, in the colour of its
 * category, starting at the top with the first slot of the day, and a dot for the time now. A hidden Free time is not an arc (it is the
 * empty track), so the ring shows the shape of the day as the other lists do. No Android classes: the drawing is in PosterRenderer.
 */
public final class DayRing {
    /** One slot: where it starts (degrees clockwise from the top) and how far it runs. */
    public static final class Arc {
        public final float start;
        public final float sweep;
        public final int kind;

        Arc(float start, float sweep, int kind) {
            this.start = start;
            this.sweep = sweep;
            this.kind = kind;
        }
    }

    /** The least height, in 1080-wide units, under the last row for the ring to be worth drawing. */
    public static final float MIN_SPACE = 330f;

    public final List<Arc> arcs = new ArrayList<>();
    /** Degrees clockwise from the top; the dot for the time now. */
    public float nowAngle;
    /** Minutes to bedtime (the start of Sleep), or to the wake-up while Sleep is going on. */
    public int remaining;
    /** True while Sleep is going on: the time left is to the wake-up. */
    public boolean toWake;
    /** The day is only the wake-up and Sleep: the ring then also says what to do next. */
    public boolean onlyBasics;

    private DayRing() {
    }

    /** The ring of a schedule (the visible one, without the hidden Free time) at plan time {@code tt}; null when there is nothing to draw. */
    public static DayRing of(Routine.Schedule sc, int tt) {
        if (sc == null || sc.slots.isEmpty()) return null;
        DayRing r = new DayRing();
        int first = sc.slots.get(0).start;
        int total = Math.max(1, sc.total);
        boolean basics = true;
        Routine.Slot sleep = null;
        for (Routine.Slot s : sc.slots) {
            Routine.Block b = s.block;
            if (b.kind == Routine.SLEEP) sleep = s;
            else if (!b.wake) basics = false;
            if (b.isGap() || s.end <= s.start) continue;
            r.arcs.add(new Arc(360f * (s.start - first) / total, 360f * (s.end - s.start) / total, b.kind));
        }
        r.onlyBasics = basics;
        r.nowAngle = 360f * (((tt - first) % total + total) % total) / total;
        if (sleep != null && tt >= sleep.start && tt < sleep.end) {
            r.toWake = true;
            r.remaining = sleep.end - tt;
        } else if (sleep != null) {
            r.remaining = Math.max(0, sleep.start - tt);
        } else {
            r.remaining = Math.max(0, sc.slots.get(sc.slots.size() - 1).end - tt);
        }
        return r;
    }

    /** Whether {@code space} (pixels under the last row) holds the ring at this unit. */
    public static boolean fits(float space, float u) {
        return space >= MIN_SPACE * u;
    }
}
