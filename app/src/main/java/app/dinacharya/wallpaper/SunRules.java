package app.dinacharya.wallpaper;

/**
 * The numbers of the "Sun arc" home layout of the Fluid Horizon look: a phone-use pill at the top right, the clock and the date on the left,
 * a shallow arc with a sun that travels along it from sunrise to sunset, and under it a rail with one entry for each slot of the day (the one
 * going on bright, with a small knob that says "swipe right"). The numbers are measured from the design's picture (787 wide, which is 390
 * units: one unit is about one dp) and the type sizes are the written spec's. Only rules are here, with no drawing and nothing from Android,
 * so they can be tested on their own; {@link PosterRenderer} draws with them.
 */
final class SunRules {
    private SunRules() {
    }

    // ------------------------------------------------------------------ the layouts

    /** The two layouts of the Fluid Horizon home screen. The numbers are what is kept, so they never change. */
    static final int TIMELINE = 0, SUN_ARC = 1;
    static final int LAYOUT_COUNT = 2;
    /** What everyone who has never chosen gets: the timeline. */
    static final int LAYOUT_DEFAULT = TIMELINE;
    /** Where the choice is kept: with the other settings of the phone, not in the routine. */
    static final String K_LAYOUT = "day_layout";
    static final String[] LAYOUT_NAMES = {"Timeline", "Sun arc"};

    /** The file of a backup that holds the layout, so a restore or a new phone brings it back. */
    static final String BACKUP_FILE = "prefs/day_layout.txt";

    static boolean validLayout(int v) {
        return v >= 0 && v < LAYOUT_COUNT;
    }

    /** The layout as the text a backup keeps. */
    static byte[] backupText(int layout) {
        return String.valueOf(validLayout(layout) ? layout : LAYOUT_DEFAULT).getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /** The layout read from a backup's file, or -1 when the backup has none (made before the layout existed) or the text is not a known layout. */
    static int fromBackup(byte[] file) {
        if (file == null) return -1;
        try {
            int v = Integer.parseInt(new String(file, java.nio.charset.StandardCharsets.UTF_8).trim());
            return validLayout(v) ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------ the header

    /** The pill of the phone use: its top (as a share of the height of the screen), its height, its right gap, and the padding inside it. */
    static final float PILL_TOP = 0.0807f, PILL_H = 44f, PILL_RIGHT_GAP = 24f, PILL_PAD = 13f;
    /** The 24 hours of the pill: the gap between two, the width of a bar, and the height of the track every bar grows in. */
    static final float BAR_STEP = 2f, BAR_W = 1.2f, BAR_TRACK = 24.7f;
    /** The clock's and the date's baselines, as a share of the height of the screen. */
    static final float CLOCK_BASE = 0.1429f, DATE_BASE = 0.1771f;

    // ------------------------------------------------------------------ the arc and the sun

    /** The arc: its centre line, half of its chord, how high it rises over its ends, and where its ends are (a share of the height of the screen). */
    static final float ARC_CX = DaySky.W / 2f, ARC_HALF = 171f, ARC_SAG = 51f, ARC_END = 0.2897f;
    /** The sun is at the left end of the arc at 06:00 and at the right end at 18:00. */
    static final int SUNRISE = 6 * 60, SUNSET = 18 * 60;

    /** The radius of the circle the arc is part of. */
    static float radius() {
        return (ARC_HALF * ARC_HALF + ARC_SAG * ARC_SAG) / (2f * ARC_SAG);
    }

    /** How far along the arc the sun is, 0 (sunrise) to 1 (sunset): it waits at an end before and after. */
    static float dayFraction(int nowMin) {
        return DaySky.clamp((nowMin - SUNRISE) / (float) (SUNSET - SUNRISE), 0f, 1f);
    }

    /** True while the sun is between its two ends (06:00 to 18:00); outside it the sun is drawn dimmer, waiting at an end. */
    static boolean sunUp(int nowMin) {
        return nowMin >= SUNRISE && nowMin <= SUNSET;
    }

    /** The angle (in radians) from straight up of the end of the arc. */
    private static double reach() {
        return Math.asin(ARC_HALF / radius());
    }

    /** The x of the point at {@code t} (0 to 1) along the arc. */
    static float arcX(float t) {
        double phi = (2.0 * t - 1.0) * reach();
        return (float) (ARC_CX + radius() * Math.sin(phi));
    }

    /** The y of the point at {@code t} along the arc, when its ends are at {@code endY}. */
    static float arcY(float t, float endY) {
        double phi = (2.0 * t - 1.0) * reach();
        return (float) (endY - radius() * (Math.cos(phi) - Math.cos(reach())));
    }

    // ------------------------------------------------------------------ the rail

    /** The line of the rail and where the time and the name of an entry start. */
    static final float RAIL_X = 27.2f, TEXT_X = 43.6f;
    /** The first node is this far under the ends of the arc; a node is this far from the next one (never closer than the least). */
    static final float FIRST_GAP = 34.7f, PITCH = 58.3f, MIN_PITCH = 36f;
    /** The time sits 4.6 under its node's middle and the name 22.7 (the time is 13 and the name 15). */
    static final float TIME_DROP = 4.6f, TITLE_DROP = 22.7f;
    /** The dot of an entry and of the one going on (radius), and how much room the line leaves round them. */
    static final float NODE_R = 3.5f, NODE_NOW_R = 6f, SEG_GAP = 3f;
    /** The knob that says "swipe right": it starts this far after the name and is this long, and its radius. */
    static final float KNOB_GAP = 15f, KNOB_LEN = 43f, KNOB_R = 5.5f;
    /** The sizes of the text: the clock, the date, the pill's label and value, a time, a name. */
    static final float CLOCK_SIZE = 62f, DATE_SIZE = 14f, PILL_LABEL = 11f, PILL_VALUE = 15f, TIME_SIZE = 13f, TITLE_SIZE = 15f;

    /** The distance between two nodes when {@code count} entries share {@code avail} (from the first node to the last one). */
    static float pitch(int count, float avail) {
        if (count <= 1) return PITCH;
        return DaySky.clamp(avail / (count - 1), MIN_PITCH, PITCH);
    }

    /** How many entries fit in {@code avail} (from the first node to the last one) at the least distance. */
    static int maxRows(float avail) {
        return Math.max(1, (int) Math.floor(Math.max(0f, avail) / MIN_PITCH) + 1);
    }

    /**
     * Which of {@code n} slots are shown when only {@code max} fit: the finished ones from long ago go first, then the ones late in the day
     * (just before the last one when {@code keepLast}, which is the night), and the slot before the one going on ({@code focus}) and the
     * ones after it stay as long as they can. The numbers come back in the order of the day.
     */
    static int[] visible(int n, int focus, boolean keepLast, int max) {
        java.util.ArrayList<Integer> rows = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) rows.add(i);
        final int limit = Math.max(1, max);
        while (rows.size() > limit) {
            if (rows.get(0) < focus - 1) {
                rows.remove(0);
                continue;
            }
            int last = rows.size() - 1;
            int drop = keepLast && rows.size() > 2 ? last - 1 : last;
            if (drop >= 0 && rows.get(drop) > focus) rows.remove(drop);
            else if (rows.get(0) < focus) rows.remove(0);
            else rows.remove(last);
        }
        int[] out = new int[rows.size()];
        for (int i = 0; i < out.length; i++) out[i] = rows.get(i);
        return out;
    }
}
