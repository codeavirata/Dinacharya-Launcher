package app.dinacharya.wallpaper;

/**
 * The numbers of the "Sun arc" home layout of the Fluid Horizon look: the whole day, from waking up to bedtime, as the path of the sun. Every
 * slot is a part of the arc as long as it lasts, the sun stands at this minute, the time and the date are under it, and below the arc are the
 * slot going on and what comes after it. Only rules are here, with no drawing and nothing from Android, so they can be tested on their own;
 * {@link PosterRenderer} draws with them. The sizes are in units of a screen {@link DaySky#W} wide.
 */
final class SunRules {
    private SunRules() {
    }

    // ------------------------------------------------------------------ the layouts

    /** The two layouts of the Fluid Horizon home screen: they are two looks ({@link DaySky#FLUID} and {@link DaySky#FLUID_SUN}), not a setting. */
    static final int TIMELINE = 0, SUN_ARC = 1;

    /** The layout a look is drawn in. */
    static int layoutOf(int style) {
        return style == DaySky.FLUID_SUN ? SUN_ARC : TIMELINE;
    }

    /** What builds 109 and 110 kept the layout under (a setting that is gone: the layout is the look now). */
    static final String OLD_LAYOUT_KEY = "day_layout";

    /** The look a phone that chose the sun arc as a layout (builds 109 and 110) has now: the look "Fluid Horizon, Sun arc". Anything else stays. */
    static int fromOldLayout(int style, int oldLayout) {
        return style == DaySky.FLUID && oldLayout == SUN_ARC ? DaySky.FLUID_SUN : style;
    }

    // ------------------------------------------------------------------ the arc and the sun

    /** The arc: its middle, half of its width, and, as shares of the height of the screen, where its ends stand and how high it rises over them. */
    static final float ARC_CX = DaySky.W / 2f, ARC_HALF = 165f, ARC_END = 0.3715f, ARC_RISE = 0.2365f, ARC_RISE_MAX = 210f;
    /** How thick the line of the day is, the room between two slots, and the size of the sun. */
    static final float ARC_WIDE = 9f, ARC_GAP = 1.6f, SUN_R = 12.5f;

    /** How high the arc rises on a screen {@code hh} high. */
    static float rise(float hh) {
        return Math.min(ARC_RISE_MAX, hh * ARC_RISE);
    }

    /** How far along its day the sun is at {@code now}, 0 (waking up) to 1 (bedtime): it waits at an end before and after. */
    static float dayFraction(int now, int wake, int bed) {
        return bed <= wake ? 0f : DaySky.clamp((now - wake) / (float) (bed - wake), 0f, 1f);
    }

    /** True from waking up to bedtime; outside it the sun is drawn dimmer, waiting at an end. */
    static boolean sunUp(int now, int wake, int bed) {
        return now >= wake && now <= bed;
    }

    /** The x of the point at {@code t} (0 to 1) along the arc. */
    static float arcX(float t) {
        return (float) (ARC_CX - ARC_HALF * Math.cos(Math.PI * t));
    }

    /** The y of the point at {@code t} along the arc, when its ends are at {@code endY} and it rises {@code rise} over them. */
    static float arcY(float t, float endY, float rise) {
        return (float) (endY - rise * Math.sin(Math.PI * t));
    }

    // ------------------------------------------------------------------ the day under the arc

    /** Where the names of the ends of the arc are written under it, and where the day begins. */
    static final float ENDS_DROP = 24f, DAY_DROP = 42f;
    /** The card of the slot going on: its height, the room under it, and what its lines of to-dos and phone use add to it. */
    static final float CARD_H = 96f, CARD_GAP = 8f, LINES_PAD = 10f;
    /** A row: as high as this when there is room, and never less than that. */
    static final float ROW = 47f, MIN_ROW = 38f;
    /** How many slots are shown after the one going on, at most. */
    static final int AHEAD = 6;

    static float cardH(int lines) {
        return CARD_H + (lines > 0 ? lines * FluidRules.LINE + LINES_PAD : 0f) + CARD_GAP;
    }

    /** What the card (or none) and {@code rows} rows need. */
    static float need(boolean card, int lines, int rows, float row) {
        return (card ? cardH(lines) : 0f) + rows * row;
    }

    /**
     * What is shown in {@code avail}: {rows, lines}. The rows go first, down to two, then the lines of the card, and the last rows only when even
     * the bare card needs their room.
     */
    static int[] fit(float avail, boolean card, int lines, int rows) {
        rows = Math.min(rows, card ? AHEAD : AHEAD + 1);
        while (need(card, lines, rows, MIN_ROW) > avail) {
            if (rows > 2) rows--;
            else if (lines > 0) lines--;
            else if (rows > (card ? 0 : 1)) rows--;
            else break;
        }
        return new int[]{rows, lines};
    }

    /** The height of a row when {@code rows} of them share what the card leaves. */
    static float row(float avail, boolean card, int lines, int rows) {
        return rows <= 0 ? ROW : DaySky.clamp((avail - need(card, lines, 0, 0f)) / rows, MIN_ROW, ROW);
    }
}
