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

    static final int DARK_BG_TOP = 0xFF05131B, DARK_BG_BOTTOM = 0xFF122229;
    static final int LIGHT_BG_TOP = 0xFFEDF3F5, LIGHT_BG_BOTTOM = 0xFFF7F4EE;
    // the card is a thin frost over the scene (the hills show through it), not a dark plate
    static final int DARK_GLASS = 0x590F1E24, DARK_GLASS_BORDER = 0x38FFFFFF;
    static final int LIGHT_GLASS = 0xD9FFFFFF, LIGHT_GLASS_BORDER = 0x1F111827;
    static final int DARK_INK = 0xFFF1F5F9, DARK_INK2 = 0xFF94A3B8, DARK_MUTED = 0xFF64748B;
    // the design's light secondary ink, #6B7280 (it reads at about 4.3:1 on the mist: a little under 4.5:1 for small words; #5B6472 would reach it)
    static final int LIGHT_INK = 0xFF111827, LIGHT_INK2 = 0xFF6B7280, LIGHT_MUTED = 0xFF9CA3AF;
    /** The colour of each kind of slot (task, rest, meal, personal, sleep) on the dark and on the light look. */
    static final int[] KIND_DARK = {0xFF2DD4BF, 0xFFF59E0B, 0xFF7DA9C4, 0xFFFB7185, 0xFF818CF8};
    static final int[] KIND_LIGHT = {0xFF0F766E, 0xFFD97706, 0xFF3B82A0, 0xFFE4577A, 0xFF6366F1};

    // ------------------------------------------------------------------ the poster

    /** Where the header and the list sit, as a share of the height of the screen (measured on the design's 390 x 693 screen). */
    static final float CLOCK_BASE = 0.1922f, DATE_BASE = 0.2316f, STRIP_TOP = 0.2740f;
    /** The edge of the header's text, and of the card; and how far the rows stop short of the right edge (the scrubber's lane). */
    static final float HEAD_LEFT = 36f, LEFT = 25.5f, RIGHT_GAP = 56f;
    /** How far the card stops short of the right edge: it is about two thirds of the width, as in the design. */
    static final float CARD_RIGHT_GAP = 98.4f;
    /** Where the dot, the time and the name of a row start (and the name of a 12-hour row), and the left of the card's own text. */
    static final float DOT_X = 43.2f, TIME_X = 58f, TITLE_X24 = 103.5f, TITLE_X12 = 124f;
    /** Where the scrubber's line is (from the right edge) and how much of the height it spans (00 to 24). */
    static final float SCRUB_FROM_RIGHT = 34.6f, SCRUB_TOP = 0.1954f, SCRUB_BOTTOM = 0.880f;
    /** The height of an upcoming or finished row, and of a break (the rows are 2 apart, so the pitch is 32.5); and the line of the card's to-dos. */
    static final float ROW = 30.5f, ROW_REST = 27.5f, LINE = 16.5f;
    /** The sizes of the text in a row and on the card. */
    static final float TIME_SIZE = 13f, TITLE_SIZE = 13f, REST_SIZE = 12f, CARD_TITLE = 14f, CARD_SUB = 11f, TODO_SIZE = 10.5f;

    /** The height of the card of the slot going on with {@code lines} lines of to-dos and phone use under its title. */
    static float cardH(int lines) {
        return lines > 0 ? 65.9f + lines * LINE : 56f;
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
