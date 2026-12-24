package app.dinacharya.wallpaper;

/**
 * The numbers of the Fluid Horizon look: colours, sizes and the little bits of geometry behind its two edge instruments, the 24-hour time
 * scrubber on the home screen and the curved A to Z wave in the list of apps. Only rules are here, with no drawing and nothing from
 * Android, so they can be tested on their own. {@link PosterRenderer} and {@link WaveRail} draw with them.
 *
 * Sizes are in the units of the poster (a screen 390 wide, about one dp each); the renderer scales them to the real screen.
 */
final class FluidRules {
    private FluidRules() {
    }

    // ------------------------------------------------------------------ colours (from the design)

    /** The five ranges of hills, from the farthest to the nearest: the colour of the ridge and the one it fades into. */
    static final int[] LAND_DARK = {0xFF26444F, 0xFF16303B, 0xFF1F3B48, 0xFF122A35, 0xFF173039, 0xFF0D222B, 0xFF0F222B, 0xFF08171D, 0xFF091B22, 0xFF060F14};
    static final int[] LAND_LIGHT = {0xFFDCE6E7, 0xFFE6EEEE, 0xFFD6E1E3, 0xFFE2EBEC, 0xFFCFDBDD, 0xFFDCE6E7, 0xFFC8D6D8, 0xFFD4E0E1, 0xFFC0CFD1, 0xFFD0DCDE};
    static final int DARK_BG_TOP = 0xFF081014, DARK_BG_BOTTOM = 0xFF122229;
    static final int LIGHT_BG_TOP = 0xFFEDF3F5, LIGHT_BG_BOTTOM = 0xFFF7F4EE;
    // the spec's frosted glass: dark_glass #B8121E24 with a 1dp #26FFFFFF hairline; light_glass #D9FFFFFF with the 1dp light_border #E5E7EB
    static final int DARK_GLASS = 0xB8121E24, DARK_GLASS_BORDER = 0x26FFFFFF;
    static final int LIGHT_GLASS = 0xD9FFFFFF, LIGHT_GLASS_BORDER = 0xFFE5E7EB;
    static final int DARK_INK = 0xFFF1F5F9, DARK_INK2 = 0xFF94A3B8, DARK_MUTED = 0xFF64748B;
    // the design's light secondary ink, #6B7280 (it reads at about 4.3:1 on the mist: a little under 4.5:1 for small words; #5B6472 would reach it)
    static final int LIGHT_INK = 0xFF111827, LIGHT_INK2 = 0xFF6B7280, LIGHT_MUTED = 0xFF9CA3AF;
    /** The colour of each kind of slot (task, rest, meal, personal, sleep) on the dark and on the light look. */
    static final int[] KIND_DARK = {0xFF2DD4BF, 0xFFF59E0B, 0xFF7DA9C4, 0xFFFB7185, 0xFF818CF8};
    static final int[] KIND_LIGHT = {0xFF0F766E, 0xFFD97706, 0xFF3B82A0, 0xFFE4577A, 0xFF6366F1};

    // ------------------------------------------------------------------ the poster

    /** Where the header and the list sit, as a share of the height of the screen. */
    static final float CLOCK_BASE = 0.1922f, DATE_BASE = 0.2316f, STRIP_TOP = 0.2740f;
    /** The left margin of the header and of the card (24), and how far the card and the rows stop short of the right edge (56: the scrubber's lane). */
    static final float HEAD_LEFT = 24f, LEFT = 24f, RIGHT_GAP = 56f;
    /** The card runs from the left margin to the right one. */
    static final float CARD_RIGHT_GAP = RIGHT_GAP;
    /** The card's padding. */
    static final float PAD = 16f;
    /** Where the dot, the time and the name of a row start (and the name of a 12-hour row), and the left of the card's own text. The dot is 8 across and starts at the card's padding. */
    static final float DOT_X = LEFT + PAD + 4f, TIME_X = 60f, TITLE_X24 = 106f, TITLE_X12 = 128f;
    /** Where the scrubber's line is (from the right edge) and how much of the height it spans (00 to 24): 20 from the edge, 18% to 86%. */
    static final float SCRUB_FROM_RIGHT = 20f, SCRUB_TOP = 0.18f, SCRUB_BOTTOM = 0.86f;
    /** The height of an upcoming or finished row (40; the rows are 2 apart), and the line of the card's to-dos. */
    static final float ROW = 40f, ROW_REST = 40f, LINE = 20f;
    /** The sizes of the text: a time 13, a name 15, the card's name 20, its time 13, its to-dos 13. */
    static final float TIME_SIZE = 13f, TITLE_SIZE = 15f, REST_SIZE = 13f, CARD_TITLE = 20f, CARD_SUB = 13f, TODO_SIZE = 13f;

    /** The height of the card of the slot going on (20 high title, a 13 sp line under it, 16 of padding) with {@code lines} lines of to-dos and phone use under them. */
    static float cardH(int lines) {
        return lines > 0 ? 79f + lines * LINE : 75f;
    }

    /** The height of a row, and of the card (with its space above and below) when it is the slot going on. */
    static float rowH(int kind, boolean now, int lines) {
        if (now) return cardH(lines) + 13.5f;
        return kind == Routine.REST ? ROW_REST : ROW;
    }

    // ------------------------------------------------------------------ the 24-hour scrubber

    /** The position of a minute of the day on the scrubber, between its top and bottom (a minute past 24:00 stays at the bottom). */
    static float minuteY(int minuteOfDay, float top, float bottom) {
        float f = DaySky.clamp(minuteOfDay / 1440f, 0f, 1f);
        return top + (bottom - top) * f;
    }

    /** The big ticks (and their labels) every six hours: 00, 06, 12, 18 and 24. */
    static boolean isMajorHour(int hour) {
        return hour % 6 == 0;
    }

    static String hourLabel(int hour) {
        return (hour < 10 ? "0" : "") + hour;
    }

    // ------------------------------------------------------------------ the A to Z wave

    /** How many letters on each side of the finger move aside, and how far the one under it moves (in dp). */
    static final int WAVE_REACH = 3;
    static final float WAVE_MAX = 28f;

    /** How far a letter {@code distance} places from the one under the finger is pushed to the left: most under it, none past the reach. */
    static float waveOffset(float distance, float max) {
        float d = Math.abs(distance);
        if (d >= WAVE_REACH) return 0f;
        return max * 0.5f * (1f + (float) Math.cos(Math.PI * d / WAVE_REACH));
    }

    /** The letter under a finger at {@code y} on a strip from {@code top} to {@code bottom} that holds {@code count} letters (0 to count - 1). */
    static int letterAt(float y, float top, float bottom, int count) {
        if (count <= 0 || bottom <= top) return 0;
        int i = (int) Math.floor((y - top) / (bottom - top) * count);
        return i < 0 ? 0 : (i >= count ? count - 1 : i);
    }

    /** The middle of letter {@code i} on that strip. */
    static float letterY(int i, float top, float bottom, int count) {
        return top + (bottom - top) * (i + 0.5f) / count;
    }

    // ------------------------------------------------------------------ the quick card

    /** The progress through a slot, 0 to 1. */
    static float progress(int nowMin, int startMin, int endMin) {
        if (endMin <= startMin) return 0f;
        return DaySky.clamp((nowMin - startMin) / (float) (endMin - startMin), 0f, 1f);
    }

    /** "2 of 4 done" for the to-do pill on the quick card; null when the slot has no to-dos. */
    static String todoPill(int done, int total) {
        return total <= 0 ? null : done + " of " + total + " done";
    }
}
