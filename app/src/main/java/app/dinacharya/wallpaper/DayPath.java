package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.List;

/**
 * The sun path the Simple wallpaper draws under the slots when a day has few of them: a half circle from the wake-up (left) to bedtime
 * (right), a sun where the time now is, and a dot on the path for every slot of the day in its category colour. Before the wake-up and
 * from bedtime on, the sun waits at the end of the path. No Android classes: the drawing is in PosterRenderer.
 */
public final class DayPath {
    /** A slot of the day: where it starts on the path (0 at the wake-up, 1 at bedtime) and its category. */
    public static final class Mark {
        public final float at;
        public final int kind;

        Mark(float at, int kind) {
            this.at = at;
            this.kind = kind;
        }
    }

    /** The least height, in 1080-wide units, under the last row for the path to be worth drawing. */
    public static final float MIN_SPACE = 400f;

    public final List<Mark> marks = new ArrayList<>();
    /** Where the sun is: 0 at the wake-up, 1 at bedtime. */
    public float sun;
    /** Before the wake-up or from bedtime on: the sun is not up. */
    public boolean night;
    /** The wake-up and bedtime, as plan minutes. */
    public int wakeAt;
    public int bedAt;
    /** Minutes to bedtime, or to the wake-up while Sleep is going on. */
    public int remaining;
    /** True while Sleep is going on: the time left is to the wake-up. */
    public boolean toWake;
    /** The day is only the wake-up and Sleep: the path then also says what to do next. */
    public boolean onlyBasics;

    private DayPath() {
    }

    /** The path of a schedule (the visible one, without the hidden Free time) at plan time {@code tt}; null when there is nothing to draw. */
    public static DayPath of(Routine.Schedule sc, int tt) {
        if (sc == null || sc.slots.isEmpty()) return null;
        DayPath r = new DayPath();
        Routine.Slot sleep = null;
        for (Routine.Slot s : sc.slots) if (s.block.kind == Routine.SLEEP) sleep = s;
        r.wakeAt = sc.slots.get(0).start;
        r.bedAt = sleep != null ? sleep.start : sc.slots.get(sc.slots.size() - 1).end;
        int span = Math.max(1, r.bedAt - r.wakeAt);
        boolean basics = true;
        for (Routine.Slot s : sc.slots) {
            Routine.Block b = s.block;
            if (b.kind != Routine.SLEEP && !b.wake) basics = false;
            if (b.kind == Routine.SLEEP || b.isGap() || s.end <= s.start) continue;
            r.marks.add(new Mark(Math.max(0f, Math.min(1f, (float) (s.start - r.wakeAt) / span)), b.kind));
        }
        r.onlyBasics = basics;
        r.sun = Math.max(0f, Math.min(1f, (float) (tt - r.wakeAt) / span));
        r.night = tt < r.wakeAt || tt >= r.bedAt;
        if (sleep != null && tt >= sleep.start && tt < sleep.end) {
            r.toWake = true;
            r.remaining = sleep.end - tt;
        } else {
            r.remaining = Math.max(0, r.bedAt - tt);
        }
        return r;
    }

    /** Whether {@code space} (pixels under the last row) holds the path at this unit. */
    public static boolean fits(float space, float u) {
        return space >= MIN_SPACE * u;
    }
}
