package app.dinacharya.wallpaper;

/**
 * The rules of the two live backgrounds that can sit behind the schedule: Day sky (a quiet sky and hills above a clean sheet) and Scenic
 * (mountains, forest and a lake under frosted cards). The third choice, Timeline (once called Simple), is the flat poster and is free.
 *
 * Only rules and numbers are here, with no drawing and nothing from Android, so they can be tested on their own: which choice is allowed,
 * where the sun is at a given time, the colours of the sky at that time, the colours of the schedule on top of it, and the size of the rows.
 * {@link PosterRenderer} draws with them, {@link DayBackground} keeps the person's choice.
 *
 * Everything is measured in the units of the approved design (a screen 390 wide); the renderer scales it to the real screen.
 */
final class DaySky {
    static final int SIMPLE = 0, DAY = 1, SCENIC = 2, FLUID = 3, FLUID_SUN = 4, THEME = 5;
    static final int COUNT = 6;
    /** What a new install, and everyone who has never chosen, gets: the home screen of the theme in use (free with every theme). */
    static final int DEFAULT = THEME;
    /**
     * The order the choices are shown in (the numbers above are what is kept, so they never change): the one of the theme, Timeline, Fluid Horizon (your day as a
     * timeline), Fluid Horizon with the sun arc, Day sky, Scenic. The two Fluid Horizon looks are two looks of their own.
     */
    static final int[] ORDER = {THEME, SIMPLE, FLUID, FLUID_SUN, DAY, SCENIC};
    /** Where the choice is kept: with the other settings of the phone, not in the routine (so a backup of a routine is unchanged). */
    static final String K_STYLE = "day_style";
    /** The file of a backup that holds the choice, so a restore or a new phone brings the look back (it is no part of the routine). */
    static final String BACKUP_FILE = "prefs/day_style.txt";
    static final String[] NAMES = {"Timeline", "Day sky", "Scenic", "Fluid Horizon", "Fluid Horizon \u00B7 Sun arc", "Theme"};
    /** The second line under the picture of a look: the two Fluid Horizon looks share their name and say how they differ ("" for the others). */
    static final String[] SUB = {"", "", "", "Day line", "Sun arc", ""};

    /** The name under the picture of a look (the two Fluid Horizon looks are both "Fluid Horizon", with {@link #SUB} under it). */
    static String tileName(int style) {
        return isFluid(style) ? NAMES[FLUID] : NAMES[style];
    }
    static final String[] BLURBS = {
            "Your day on a clean, flat design.",
            "A calm sky and hills that follow the sun through your day.",
            "Mountains, forest and a lake, with your slots on frosted cards.",
            "A quiet twilight with your day on frosted glass, and a 24-hour line down the edge that shows where you are in it.",
            "Your day as the path of the sun: every slot along the arc, the sun where you are now, and what comes next beneath it.",
            "Goes with the theme of the app: Clean, Sunrise, Summit or Twilight.",
    };

    /** The width of the design, and the scale every size in this class is in. */
    static final float W = 390f;

    private DaySky() {
    }

    // ------------------------------------------------------------------ the choice

    static boolean valid(int style) {
        return style >= 0 && style < COUNT;
    }

    /** True for both Fluid Horizon looks (the timeline and the sun arc): the look of the whole app follows either one. */
    static boolean isFluid(int style) {
        return style == FLUID || style == FLUID_SUN;
    }

    /** The choice as the text a backup keeps. */
    static byte[] backupText(int style) {
        return String.valueOf(valid(style) ? style : DEFAULT).getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /** The choice read from a backup's file, or -1 when the backup has none (it was made before the choice was kept) or the text is not a known choice. */
    static int fromBackup(byte[] file) {
        if (file == null) return -1;
        try {
            int v = Integer.parseInt(new String(file, java.nio.charset.StandardCharsets.UTF_8).trim());
            return valid(v) ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** The Pro item a style needs, or {@link DayPass#NONE} for the free one. */
    static int item(int style) {
        if (style == DAY) return DayPass.DAY_SKY;
        if (style == SCENIC) return DayPass.DAY_SCENIC;
        return DayPass.NONE;
    }

    /** True when a style may be used: the one of the theme, Simple and Fluid Horizon always, the others with Pro or a pass for that one. */
    static boolean allowed(int style, boolean dayOk, boolean scenicOk) {
        if (style == THEME || style == SIMPLE || isFluid(style)) return true;
        if (style == DAY) return dayOk;
        if (style == SCENIC) return scenicOk;
        return false;
    }

    /** What is really shown: the saved choice, or the free default when it is not known or its pass has run out (the saved choice is kept). */
    static int effective(int saved, boolean dayOk, boolean scenicOk) {
        return valid(saved) && allowed(saved, dayOk, scenicOk) ? saved : DEFAULT;
    }

    // ------------------------------------------------------------------ the sun and the time of day

    /** The minute of the day the sun comes up (5:30 AM) and how long its day is (to 9:30 PM). */
    static final int FIRST_LIGHT = 330, DAY_SPAN = 960;

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** How far through the sun's day it is: 0 at 5:30 AM or before, 1 at 9:30 PM or after. */
    static float tod(int minuteOfDay) {
        return clamp((minuteOfDay - FIRST_LIGHT) / (float) DAY_SPAN, 0f, 1f);
    }

    static float sunX(float tod) {
        return 50f + tod * 290f;
    }

    /** The sun's height: the top of its arc is 48, its rising and setting 176 (down in the hills). */
    static float sunY(float tod) {
        return 176f - 128f * (float) Math.pow(Math.max(0.0, Math.sin(Math.PI * tod)), 1.15);
    }

    /** 0 at noon, 1 at sunrise and sunset. */
    static float low(float tod) {
        return 1f - (float) Math.max(0.0, Math.sin(Math.PI * tod));
    }

    /** How visible the stars are: none until the evening, then they come up as the sky darkens. */
    static float stars(float tod) {
        return clamp((tod - 0.82f) / 0.12f, 0f, 1f) * 0.8f;
    }

    /** The sun's disc: white at midday, warming to amber as it gets low. */
    static int disc(float tod) {
        return mix(0xFFFFFFFF, 0xFFFFB84A, Math.min(1f, low(tod) * 1.25f));
    }

    /** Scenic's disc: a softer white-gold centre... */
    static int discC(float tod) {
        return mix(0xFFFFF6D6, 0xFFFFB84A, Math.min(1f, low(tod) * 1.25f));
    }

    /** ...and its edge. */
    static int discEdgeC(float tod) {
        return mix(0xFFFFE9A8, 0xFFFF9A38, Math.min(1f, low(tod) * 1.25f));
    }

    // ------------------------------------------------------------------ colours

    /** Blends colour a toward colour b: 0 gives a, 1 gives b. The result is opaque. */
    static int mix(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** The colour with a given strength (0 to 1) of itself. */
    static int alpha(int rgb, float a) {
        int v = Math.round(clamp(a, 0f, 1f) * 255f);
        return (rgb & 0x00FFFFFF) | (v << 24);
    }

    private static double lum(int c) {
        double[] v = {(c >> 16) & 255, (c >> 8) & 255, c & 255};
        for (int i = 0; i < 3; i++) {
            double x = v[i] / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    /** The WCAG contrast of two opaque colours: 1 for the same, 21 for black on white. */
    static double contrast(int a, int b) {
        double x = lum(a);
        double y = lum(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static int rgb(String hex) {
        return 0xFF000000 | Integer.parseInt(hex, 16);
    }

    private static int[] rgbs(String... hex) {
        int[] out = new int[hex.length];
        for (int i = 0; i < hex.length; i++) out[i] = rgb(hex[i]);
        return out;
    }

    /** What makes one colour look: its accent, text colours, kind colours and the colours of the land under its sky. */
    static final class Look {
        final int acc, ink, mutD, mutC, haze, deep, darkAcc, darkSheet;
        final int[] k;

        Look(String acc, String ink, String mutD, String mutC, String[] k, String haze, String deep, String darkAcc, String darkSheet) {
            this.acc = rgb(acc);
            this.ink = rgb(ink);
            this.mutD = rgb(mutD);
            this.mutC = rgb(mutC);
            this.k = rgbs(k);
            this.haze = rgb(haze);
            this.deep = rgb(deep);
            this.darkAcc = rgb(darkAcc);
            this.darkSheet = rgb(darkSheet);
        }
    }

    // Indexed by Routine.PAL_*: Teal, Sunset, Ocean, Graphite.
    private static final Look[] LOOKS = {
            new Look("0A6F6E", "0B1F24", "3A5654", "2A4442", new String[]{"0A6F6E", "B87A0C", "C4553B", "46688F", "404685"},
                    "86B3D6", "16474D", "4FD0CB", "0F1B27"),
            new Look("C4491F", "2A1810", "6E4E40", "573A2D", new String[]{"C4491F", "C98A12", "B0305A", "7A5BA6", "4B3F86"},
                    "D79AA0", "4A2A35", "FF9D72", "1A1416"),
            new Look("145CB0", "0B1A30", "40587A", "2E4468", new String[]{"145CB0", "C98A12", "D9573F", "1A8479", "3B3A9B"},
                    "8CA2DA", "17306A", "7DB1FF", "0E1730"),
            // Graphite: a calm slate sky, the same family as the poster's Graphite colours
            new Look("2F3B48", "14181D", "4A545E", "323C46", new String[]{"2F3B48", "A17C2F", "9C4A3B", "4D6A78", "4A4C6B"},
                    "9AA9B8", "2A3642", "B8C4D4", "121519"),
    };

    /** Where the colour of the night panel's kinds and text come from: the same for every look. */
    private static final int N_INK = rgb("EAF3F6"), N_MUT_D = rgb("AFC3CB"), N_MUT_C = rgb("C2D4DB");
    private static final int[] N_K = rgbs("4FD0CB", "EDB84A", "E58A72", "86A9D2", "9A9FE0");

    /** The light sheet of Day sky, and the white and dark panels of Scenic's dots and icon boxes. */
    static final int SHEET_LIGHT = 0xFFFBFCFC, PANEL_LIGHT = 0xFFFFFFFF, PANEL_DARK = 0xFF0E1E2E;

    /**
     * How solid Scenic's cards are over the scene (0 to 1). The night panel is darker and more solid than the day one, because its words are
     * light and the sky behind it stays bright: they must still read on the brightest part of it.
     */
    static float cardAlpha(boolean dark, boolean done) {
        return dark ? (done ? 0.82f : 0.88f) : (done ? 0.70f : 0.84f);
    }

    /** How solid the glass behind Scenic's time labels is: more in the night panel, whose light words need a dark ground. */
    static float gutterAlpha(boolean dark) {
        return dark ? 0.78f : 0.58f;
    }

    static Look look(int palette) {
        return LOOKS[palette >= 0 && palette < LOOKS.length ? palette : 0];
    }

    // Sky keyframes: top, middle, horizon, sun. At dawn, morning, noon, golden hour and dusk.
    private static final int[][][] SKY = {
            // Teal
            {rgbs("A9BDF2", "F6C3C4", "FFD6A0", "FFF1C8"), rgbs("7FCBF3", "BDE7F5", "F8F3D6", "FFFBE2"),
                    rgbs("5FB8F1", "A5DBF6", "E6F5FA", "FFFFFF"), rgbs("86AEE8", "F8CB8E", "FF9E5E", "FFE0A2"),
                    rgbs("AE9EE2", "F2A9BF", "FF9B7B", "FFC4A2")},
            // Sunset
            {rgbs("F4B3A6", "FAC8A8", "FFD79A", "FFF0C4"), rgbs("F8C9A2", "FCE0BB", "FFF2D6", "FFF8DA"),
                    rgbs("F5C197", "FCDDB8", "FFF0DA", "FFFFFF"), rgbs("F1957F", "F8B982", "FF8F4D", "FFD79A"),
                    rgbs("C97D9A", "F09AA4", "FF8A68", "FFB693")},
            // Ocean
            {rgbs("8FA5E6", "E3B8CC", "FFC9A4", "FFEBC4"), rgbs("6FA9F2", "B2D5F7", "EAF3FA", "FFFFFF"),
                    rgbs("4F95EE", "98C5F6", "DFEEFA", "FFFFFF"), rgbs("7490E0", "E9BFA0", "FF9A66", "FFD9A0"),
                    rgbs("8083D8", "D79AC0", "FF9684", "FFBCA0")},
            // Graphite
            {rgbs("A8B2C8", "D8C6CC", "EBD3B8", "F7E9D0"), rgbs("9DB4C8", "C9D7E0", "E6E9E3", "F7F5E8"),
                    rgbs("8FA9C0", "BCCCD8", "E3EAEE", "FFFFFF"), rgbs("8E9DB8", "D8C0A8", "EBA777", "FBD9A6"),
                    rgbs("9A94B8", "D2A4AE", "EB9E86", "F6C1A4")},
    };
    private static final float[] STOPS = {0.03f, 0.3f, 0.5f, 0.74f, 0.93f};

    /** The sky at a time of day: top, middle, horizon and the sun's own colour. */
    static int[] sky(int palette, float tod) {
        int[][] kf = SKY[palette >= 0 && palette < SKY.length ? palette : 0];
        float tt = clamp(tod, STOPS[0], STOPS[4]);
        int i = 0;
        while (i < 3 && tt > STOPS[i + 1]) i++;
        float f = (tt - STOPS[i]) / (STOPS[i + 1] - STOPS[i]);
        int[] out = new int[4];
        for (int j = 0; j < 4; j++) out[j] = mix(kf[i][j], kf[i + 1][j], f);
        return out;
    }

    /** The colour of the header text of Day sky: white or the look's dark ink, whichever reads better on this sky. */
    static int headerInk(int palette, float tod) {
        int[] s = sky(palette, tod);
        int mid = mix(s[0], s[1], 0.5f);
        Look l = look(palette);
        return contrast(0xFFFFFFFF, mid) > contrast(l.ink, mid) ? 0xFFFFFFFF : l.ink;
    }

    /** Scenic's accent text under the clock: the look's accent, darkened so it reads on the sky. */
    static int headerAccent(int palette) {
        Look l = look(palette);
        return mix(l.acc, l.ink, 0.42f);
    }

    /** The colours of the schedule itself, in the light or the night panel. The sky above never changes with the night setting. */
    static final class Panel {
        /** The sheet (Day sky) or the panel behind dots and icons (Scenic). */
        int sheet;
        int ink, mut, acc;
        /** The title of a finished slot. */
        int doneInk;
        /** The accent as text: a little darker in the light panel. */
        int accText;
        int[] k;
        boolean dark;
    }

    static Panel panel(int palette, boolean dark, boolean scenic) {
        Look l = look(palette);
        Panel p = new Panel();
        p.dark = dark;
        p.k = dark ? N_K : l.k;
        p.ink = dark ? N_INK : l.ink;
        p.mut = dark ? (scenic ? N_MUT_C : N_MUT_D) : (scenic ? l.mutC : l.mutD);
        p.acc = dark ? l.darkAcc : l.acc;
        p.sheet = scenic ? (dark ? PANEL_DARK : PANEL_LIGHT) : (dark ? l.darkSheet : SHEET_LIGHT);
        p.doneInk = mix(p.ink, p.sheet, 0.3f);
        p.accText = dark ? p.acc : mix(p.acc, p.ink, 0.22f);
        return p;
    }

    /** The colours of Fluid Horizon: the same ink and glass as the design, and the accent of the person's colour (Teal is the design's own). */
    static Panel fluid(int palette, boolean dark) {
        Look l = look(palette);
        Panel p = new Panel();
        p.dark = dark;
        p.k = dark ? FluidRules.KIND_DARK : FluidRules.KIND_LIGHT;
        p.ink = dark ? FluidRules.DARK_INK : FluidRules.LIGHT_INK;
        p.mut = dark ? FluidRules.DARK_INK2 : FluidRules.LIGHT_INK2;
        p.doneInk = dark ? FluidRules.DARK_MUTED : FluidRules.LIGHT_MUTED;
        p.acc = palette == 0 ? p.k[0] : (dark ? l.darkAcc : l.acc);
        if (palette == 0 && !dark) p.acc = 0xFF0F766E;
        p.accText = p.acc;
        p.sheet = dark ? FluidRules.DARK_BG_BOTTOM : FluidRules.LIGHT_BG_BOTTOM;
        return p;
    }

    // Day sky's land.
    static int farHill(int palette, float tod) {
        return mix(sky(palette, tod)[2], look(palette).haze, 0.55f);
    }

    static int nearHill(int palette) {
        Look l = look(palette);
        return mix(l.deep, l.haze, 0.4f);
    }

    // Scenic's land and water.
    static int farMountain(int palette, float tod) {
        return mix(sky(palette, tod)[2], look(palette).haze, 0.5f);
    }

    static int midMountain(int palette, float tod) {
        Look l = look(palette);
        return mix(mix(sky(palette, tod)[2], l.haze, 0.75f), l.deep, 0.32f);
    }

    static int forest(int palette) {
        Look l = look(palette);
        return mix(l.deep, l.haze, 0.16f);
    }

    static int lakeTop(int palette, float tod) {
        int[] s = sky(palette, tod);
        return mix(s[2], s[1], 0.35f);
    }

    static int lakeBottom(int palette, float tod) {
        return mix(sky(palette, tod)[0], look(palette).deep, 0.42f);
    }

    static int pine(int palette) {
        return mix(look(palette).deep, 0xFF000000, 0.12f);
    }

    // ------------------------------------------------------------------ the size of the rows

    /** One line of a to-do or phone-use list inside the current slot. */
    static final float LINE = 12.28f;
    /** Least and most a day may be shrunk or grown to fit the screen. */
    static final float MIN_SCALE = 0.7f, MAX_SCALE = 1.2f;

    /** The gap between two rows. */
    static float gap(int style) {
        return style == SCENIC ? 3f : 0f;
    }

    /**
     * The height of a row at design size; the slot going on grows to hold {@code lines} lines of to-dos and phone use. A break that is
     * going on is as tall as any other slot going on, because it too has its "Now" line and its progress bar.
     */
    static float rowH(int style, int kind, boolean now, int lines) {
        boolean rest = kind == Routine.REST;
        boolean sleep = kind == Routine.SLEEP;
        float h;
        if (style == SCENIC) {
            h = now ? 46f : (rest ? 20f : (sleep ? 27f : 29f));
            return now && lines > 0 ? Math.max(h, 47f + LINE * lines) : h;
        }
        h = now ? 52f : (rest ? 23f : 33f);
        return now && lines > 0 ? Math.max(h, 52f + LINE * lines) : h;
    }

    /** The baseline of a line of text of size {@code fs} in a line box of height {@code lh} whose top is {@code top} (Roboto). */
    static float baseline(float top, float lh, float fs) {
        return top + (lh - 1.172f * fs) / 2f + 0.928f * fs;
    }

    // ------------------------------------------------------------------ words

    /** What stands at the right of a row in Day sky: the kind and the length ("Study  ·  2h"), or just the length for a break or the night. */
    static String rightText(String sub, int kind, int mins) {
        String dur = Routine.formatDuration(mins);
        if (kind == Routine.REST || kind == Routine.SLEEP || sub == null || sub.isEmpty()) return dur;
        return sub + "  ·  " + dur;
    }

    /** The line under the title of the slot going on: "Now  ·  24 min left". */
    static String nowText(int minsLeft) {
        return "Now  ·  " + Routine.formatDuration(Math.max(0, minsLeft)) + " left";
    }
}
