package app.dinacharya.wallpaper;

/**
 * The colours of the sky through the day for the themes and for Fluid Horizon: a set of colours at dawn, at noon, in the afternoon, at dusk
 * and at night, blended by where the sun is, and greyed by the weather. Light stops at dusk (its words are dark, so its sky may not get dark);
 * Dark keeps its own dark sky by day and gets darker at night. Only sums, so {@code SkyTest} can check that the words read on all of them.
 */
final class SkyTones {
    private SkyTones() {
    }

    static final int FLUID = 0, SUNRISE = 1, CLEAN = 2, TWILIGHT = 3, SUMMIT = 4;
    private static final int DAWN = 0, NOON = 1, AFTER = 2, DUSK = 3;

    // from the top of the sky down (Twilight: the light at the top, half way, and the page)
    private static final int[][][] LIGHT = {
            {{0xFFC9D3EC, 0xFFF3D9D3, 0xFFFFE3BE}, {0xFFCFE6F4, 0xFFE6F2F6, 0xFFF7F6EF}, {0xFFD2E4EE, 0xFFEDEFEA, 0xFFF9EEDC}, {0xFFC9C5E4, 0xFFF2C9C2, 0xFFFFD3A6}},
            {{0xFFF9CFC6, 0xFFFFCDA6, 0xFFFFE2A8}, {0xFFFFE0B8, 0xFFFFD2A4, 0xFFFFC79C}, {0xFFFFD9B8, 0xFFFFBF9A, 0xFFF9A986}, {0xFFE39AA6, 0xFFF59A86, 0xFFFFB26B}},
            {{0xFFBFD0F6, 0xFFE3D8EE, 0xFFFBE3D2}, {0xFFA9CCFB, 0xFFCBE1FD, 0xFFE4EFFE}, {0xFFB6D1F6, 0xFFD4E3F8, 0xFFEAF0F9}, {0xFFB3B3EA, 0xFFE3BCD6, 0xFFFCD0B4}},
            {{0xFFF3D3C6, 0xFFF5E9E3, 0xFFF6FAF9}, {0xFFBDEBE2, 0xFFDDF4EF, 0xFFF6FAF9}, {0xFFCFEBDC, 0xFFE8F3E9, 0xFFF6FAF9}, {0xFFE9C3CF, 0xFFF0DFE6, 0xFFF6FAF9}},
            {{0xFFCED8E8, 0xFFE2E3E8, 0xFFF3E6CB}, {0xFFC2D3E9, 0xFFD8E4F1, 0xFFECF1F7}, {0xFFC9D5E6, 0xFFDEE4EC, 0xFFF0E9DA}, {0xFFAEBBD6, 0xFFCFCAD6, 0xFFEBD3A6}},
    };
    private static final int[] LIGHT_GREY = {0xFFB4C2C9, 0xFFC4A7A6, 0xFFAEBBCD, 0xFFB9C9C8, 0xFFB3BECA};
    /** Dark: by day, and at night. */
    private static final int[][][] DARK = {
            {{0xFF081014, 0xFF15313D, 0xFF3C585E}, {0xFF050B10, 0xFF0D1E29, 0xFF22383F}},
            {{0xFF2B1636, 0xFF6B2F50, 0xFFB65C58}, {0xFF160D2A, 0xFF35193F, 0xFF6A3450}},
            {{0xFF16243D, 0xFF12203A, 0xFF0F1828}, {0xFF070D1C, 0xFF0D1730, 0xFF14223F}},
            {{0xFF14403B, 0xFF0F2A27, 0xFF0B1514}, {0xFF13284A, 0xFF0E1B2B, 0xFF0B1514}},
            {{0xFF121C31, 0xFF24355A, 0xFF5F6B87}, {0xFF0A101F, 0xFF131E38, 0xFF2C3C5D}},
    };
    private static final int[] DARK_GREY = {0xFF26333A, 0xFF4A3A48, 0xFF252E3C, 0xFF24312F, 0xFF2B3546};

    /** The look of a theme, as the numbers here. */
    static int of(int design) {
        return design == Looks.CLEAN ? CLEAN : design == Looks.TWILIGHT ? TWILIGHT : design == Looks.SUMMIT ? SUMMIT : SUNRISE;
    }

    /** The three colours of the sky of {@code look}. */
    static int[] sky(int look, boolean dark, SkyNow s) {
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            int c;
            if (dark) c = DaySky.mix(set(look, true)[0][i], set(look, true)[1][i], s.night);
            else c = phase(set(look, false), i, s);
            float g = s.grey() * (look == TWILIGHT && i == 2 ? 0.25f : 1f);   // the page of Twilight stays a page
            out[i] = DaySky.mix(c, grey(look, dark, s), g);
        }
        return out;
    }

    /** The colours of a look through the day. Twilight has the light of its own colour at noon and in the afternoon, and its own page below all of them. */
    private static int[][] set(int look, boolean dark) {
        final int[][] own = (dark ? DARK : LIGHT)[look];
        if (look != TWILIGHT || Looks.painted(Looks.TWILIGHT) == Looks.ownColour(Looks.TWILIGHT)) return own;
        final Looks.Tok t = Looks.tok(Looks.TWILIGHT, dark);
        final int half = DaySky.mix(t.glow, t.bg, 0.5f);
        if (dark) return new int[][]{{t.glow, half, t.bg}, {own[1][0], own[1][1], t.bg}};
        return new int[][]{{own[DAWN][0], own[DAWN][1], t.bg}, {t.glow, half, t.bg},
                {DaySky.mix(t.glow, 0xFFFFF3DC, 0.3f), DaySky.mix(half, 0xFFFFF3DC, 0.2f), t.bg}, {own[DUSK][0], own[DUSK][1], t.bg}};
    }

    private static int phase(int[][] set, int i, SkyNow s) {
        if (!s.up) return set[s.rising ? DAWN : DUSK][i];
        if (s.rising) return DaySky.mix(set[DAWN][i], set[NOON][i], DaySky.clamp(s.high / 0.38f, 0f, 1f));
        if (s.high > 0.42f) return DaySky.mix(set[AFTER][i], set[NOON][i], DaySky.clamp((s.high - 0.42f) / 0.36f, 0f, 1f));
        return DaySky.mix(set[DUSK][i], set[AFTER][i], s.high / 0.42f);
    }

    /** What the weather greys the sky towards. */
    static int grey(int look, boolean dark, SkyNow s) {
        int g = (dark ? DARK_GREY : LIGHT_GREY)[look];
        if (dark) return DaySky.mix(g, 0xFF05080C, 0.45f * s.night);
        if (s.weather == SkyNow.SNOW || s.weather == SkyNow.FOG) return DaySky.mix(g, 0xFFFFFFFF, 0.45f);
        return s.wet() ? DaySky.mix(g, 0xFF6B7D8A, 0.12f) : g;
    }

    /** The colour of the clouds, and how solid they are. */
    static int cloud(int look, boolean dark, SkyNow s) {
        int[] sky = sky(look, dark, s);
        if (dark) return DaySky.alpha(DaySky.mix(sky[1], look == SUNRISE ? 0xFFB98A9C : 0xFF8FA3B4, s.wet() ? 0.12f : 0.2f), 0.72f);
        if (s.wet()) return DaySky.alpha(DaySky.mix(grey(look, false, s), look == SUNRISE ? 0xFF7A5A6A : 0xFF6E8090, 0.30f), 0.62f);
        return DaySky.alpha(look == SUNRISE ? 0xFFFFF3EA : 0xFFFFFFFF, s.weather == SkyNow.FAIR ? 0.6f : 0.72f);
    }

    /** The colour of rain and snow. */
    static int fall(int look, boolean dark, SkyNow s) {
        if (s.weather == SkyNow.SNOW) return DaySky.alpha(0xFFFFFFFF, dark ? 0.6f : 0.95f);
        return dark ? DaySky.alpha(0xFFB9CBD8, 0.26f) : DaySky.alpha(look == SUNRISE ? 0xFF6B4A5C : 0xFF4F6678, 0.34f);
    }

    /** A colour of the land ({@code c}) in this light: a touch of the horizon, the grey of the weather, and darker at night in Dark. */
    static int land(int look, boolean dark, SkyNow s, int c, float touch) {
        int out = DaySky.mix(c, sky(look, dark, s)[2], touch);
        out = DaySky.mix(out, grey(look, dark, s), s.grey() * 0.4f);
        return dark ? DaySky.mix(out, 0xFF05080C, 0.42f * s.night) : out;
    }

    /** The disc of the sun. */
    static int sun(int look, boolean dark, SkyNow s) {
        int noon = look == SUMMIT ? (dark ? 0xFFF3DDAE : 0xFFFFF6DC) : look == SUNRISE ? (dark ? 0xFFFFD7A0 : 0xFFFFF4D2) : dark ? 0xFFFFE3A8 : look == CLEAN ? 0xFFFFFFFF : 0xFFF59E0B;
        int low = look == SUMMIT ? (dark ? 0xFFE6BE7A : 0xFFF3D28A) : look == SUNRISE ? (dark ? 0xFFFFB277 : 0xFFFFE08F) : dark ? 0xFFFFC27A : look == CLEAN ? 0xFFFFC98C : 0xFFF08A24;
        return DaySky.mix(low, noon, DaySky.clamp(s.high / 0.5f, 0f, 1f));
    }

    /** The quiet words on the sky (the date, the phone use): a little stronger than those of the plain looks, because the sky changes under them. */
    static int quiet(int look, boolean dark) {
        return (dark ? new int[]{0xFFC3D1DC, 0xFFFFE0D2, 0xFFB4C2DA, 0xFFBEC9C6, 0xFFD5DDE9} : new int[]{0xFF333E4B, 0xFF44253B, 0xFF293751, 0xFF34403E, 0xFF2A3850})[look];
    }

    static final int MOON = 0xFFEFF2F8;

    // ------------------------------------------------------------------ Day sky and Scenic, whose sky is the same in Light and in Dark

    private static final int[] NIGHT = {0xFF0B1530, 0xFF16274A, 0xFF33456B, 0xFFE8EEF5};

    /** The sky of a palette with the night and the weather in it: top, middle, horizon and the light of the sun (or moon). */
    static int[] daySky(int palette, SkyNow s) {
        int[] k = DaySky.sky(palette, s.tod());
        int g = DaySky.mix(0xFFA9B6C0, 0xFF1A222C, s.night);
        for (int i = 0; i < 4; i++) {
            int n = i < 3 ? DaySky.mix(NIGHT[i], DaySky.look(palette).deep, 0.22f) : NIGHT[i];
            k[i] = DaySky.mix(k[i], n, s.night);
            k[i] = DaySky.mix(k[i], g, s.grey() * (i == 3 ? 0.7f : 1f));
        }
        return k;
    }

    /** A colour of their land or water in this light. */
    static int dayLand(int c, SkyNow s) {
        return DaySky.mix(DaySky.mix(c, DaySky.mix(0xFF8E9BA4, 0xFF10161D, s.night), s.grey() * 0.35f), 0xFF0A1220, 0.58f * s.night);
    }

    /** The words of their header: white or the dark ink of the look, whichever reads better. */
    static int dayInk(int palette, SkyNow s) {
        int[] k = daySky(palette, s);
        int mid = DaySky.mix(k[0], k[1], 0.5f), ink = DaySky.look(palette).ink;
        return DaySky.contrast(0xFFFFFFFF, mid) > DaySky.contrast(ink, mid) ? 0xFFFFFFFF : ink;
    }
}
