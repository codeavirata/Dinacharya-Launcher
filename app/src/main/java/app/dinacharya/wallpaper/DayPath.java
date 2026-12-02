package app.dinacharya.wallpaper;

/**
 * What the morning scene under a day with few slots says: where the sun is on its path from the wake-up to bedtime, how long the person
 * has been up, the time left to bedtime (or to the wake-up while Sleep goes on), the night's Sleep, and a greeting for the hour. No Android
 * classes: the drawing is in PosterRenderer.
 */
public final class DayPath {
    /** The least height, in 1080-wide units, under the last row for the scene to be worth drawing. */
    public static final float MIN_SPACE = 760f;

    /** Where the sun is: 0 at the wake-up, 1 at bedtime. */
    public float sun;
    /** Before the wake-up or from bedtime on: the sun is not up. */
    public boolean night;
    /** The wake-up and bedtime, as plan minutes. */
    public int wakeAt;
    public int bedAt;
    /** Minutes since the wake-up, from 0 to the whole day. */
    public int awake;
    /** Minutes to bedtime, or to the wake-up while Sleep is going on. */
    public int remaining;
    /** True while Sleep is going on: the time left is to the wake-up. */
    public boolean toWake;
    /** The Sleep slot's length (0 without one). */
    public int sleepMins;
    /** The day is only the wake-up and Sleep: the scene then also says what to do next. */
    public boolean onlyBasics;

    private DayPath() {
    }

    /** The scene of a schedule (the visible one, without the hidden Free time) at plan time {@code tt}; null when there is nothing to draw. */
    public static DayPath of(Routine.Schedule sc, int tt) {
        if (sc == null || sc.slots.isEmpty()) return null;
        DayPath r = new DayPath();
        Routine.Slot sleep = null;
        for (Routine.Slot s : sc.slots) if (s.block.kind == Routine.SLEEP) sleep = s;
        r.wakeAt = sc.slots.get(0).start;
        r.bedAt = sleep != null ? sleep.start : sc.slots.get(sc.slots.size() - 1).end;
        int span = Math.max(1, r.bedAt - r.wakeAt);
        boolean basics = true;
        for (Routine.Slot s : sc.slots) if (s.block.kind != Routine.SLEEP && !s.block.wake) basics = false;
        r.onlyBasics = basics;
        r.sun = Math.max(0f, Math.min(1f, (float) (tt - r.wakeAt) / span));
        r.awake = Math.max(0, Math.min(span, tt - r.wakeAt));
        r.night = tt < r.wakeAt || tt >= r.bedAt;
        r.sleepMins = sleep == null ? 0 : sleep.end - sleep.start;
        if (sleep != null && tt >= sleep.start && tt < sleep.end) {
            r.toWake = true;
            r.remaining = sleep.end - tt;
        } else {
            r.remaining = Math.max(0, r.bedAt - tt);
        }
        return r;
    }

    /** The greeting for an hour of the clock (0 to 23); at night, before the wake-up or in Sleep, it is always "Good night". */
    public static String greeting(int hour, boolean night) {
        if (night) return "Good night";
        if (hour >= 5 && hour < 12) return "Good morning";
        if (hour >= 12 && hour < 17) return "Good afternoon";
        if (hour >= 17 && hour < 21) return "Good evening";
        return "Good night";
    }

    /** Whether {@code space} (pixels under the last row) holds the scene at this unit. */
    public static boolean fits(float space, float u) {
        return space >= MIN_SPACE * u;
    }

    /**
     * In the Day sky and Scenic looks (units of the 390-wide design): the credit's top edge above the bottom of the page, the gap between the
     * last row and the scene, and the gap between the scene and the credit. The last one is more than it looks: the hint of a day with only the
     * basics ("Add slots in Routine...") hangs a few units under the scene's own space, and must not touch the credit.
     */
    public static final float CREDIT_UP = 13f, GAP_BELOW_LIST = 10f, GAP_ABOVE_CREDIT = 18f;

    /**
     * Where the pieces go under a short list in the Day sky and Scenic looks: {listTop, sceneBottom, creditTop}. With the credit on, it sits at
     * the bottom of the page and the sun path has the space between the end of the list and the credit (the scene centres itself in that
     * space, so the path is as far from the last row as it is from the credit). Without the credit the scene has the space down to the
     * bottom of the page.
     */
    public static float[] skyPlace(float listEnd, float pageBottom, boolean credit) {
        float creditTop = pageBottom - CREDIT_UP;
        return new float[]{listEnd + GAP_BELOW_LIST, credit ? creditTop - GAP_ABOVE_CREDIT : pageBottom, creditTop};
    }
}
