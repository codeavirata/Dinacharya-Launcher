package app.dinacharya.wallpaper;

/**
 * The three themes of the app, each in a light and a dark form: <b>Sunrise</b> (warm, the day as a sun crossing the sky), <b>Clean</b> (plain
 * Material surfaces, the day as a calendar) and <b>Twilight</b> (quiet teal light with soft rings). A theme dresses the whole app: the dashboard,
 * the home screen, the list of apps, the alarms and the locks.
 *
 * Only rules and colours are here, with nothing from Android, so they can be tested on their own (that every word reads on what is behind it, what
 * is free, and what someone who had an older version gets). {@link LookStore} keeps the choice; {@link Ui} and {@link PosterRenderer} draw with it.
 */
public final class Looks {
    public static final int SUNRISE = 0, CLEAN = 1, TWILIGHT = 2, COUNT = 3;
    public static final int AUTO = 0, LIGHT = 1, DARK = 2;
    public static final String[] NAMES = {"Sunrise", "Clean", "Twilight"};
    public static final String[] ABOUT = {"Your day as a sun crossing the sky", "Plain and clear, like a calendar", "Quiet teal light with a large clock"};
    public static final String[] MODES = {"Auto", "Light", "Dark"};

    private Looks() {
    }

    /** The colours of one theme in one form. */
    public static final class Tok {
        /** The page, a quiet light at its top, a card, and a tint for second buttons and picked things. */
        public int bg, glow, surface, tonal;
        public int ink, muted;
        /** The accent as words and icons, as a fill, and what is written on that fill; and a soft tint of it behind accent words. */
        public int accent, fill, onFill, soft;
        public int line, edge, bar;
        /** The pill behind the icon of the tab that is on, and the icon on it. */
        public int tab, onTab;
        public int amber, amberSoft, red;
        /** The Pro card, from left to right, and the words on it. */
        public int hero, hero2, onHero;
        /** Task, rest, meal, personal, sleep. */
        public int[] kinds;
        /** The card of the slot that is going on, on Home; 0 when it has no card (Sunrise draws the day's arc there). */
        public int now;
        /** The corner of a card, in dp. */
        public int radius;
        public boolean dark;
    }

    private static final Tok[] ALL = new Tok[COUNT * 2];

    static {
        Tok t = ALL[0] = new Tok();   // Sunrise, light
        t.bg = 0xFFFFE9DC; t.glow = 0xFFFFDCC2; t.surface = 0xFFFFF7F1; t.tonal = 0xFFFFD0B0; t.ink = 0xFF3A1D33; t.muted = 0xFF6E4A60;
        t.accent = 0xFFA83E18; t.fill = 0xFF3A1D33; t.onFill = 0xFFFFF3EA; t.soft = 0xFFFFE0CB; t.line = 0xFFF3DACA; t.edge = 0xFFF8E4D7; t.bar = 0xFFFFF7F1;
        t.tab = 0xFFFFB37A; t.onTab = 0xFF3A1D33; t.amber = 0xFF7A4E00; t.amberSoft = 0xFFFFE2A3; t.red = 0xFFB3261E;
        t.hero = 0xFFF2A65A; t.hero2 = 0xFFFFD98A; t.onHero = 0xFF3A1D33; t.kinds = new int[]{0xFFF2A65A, 0xFFB9C6A0, 0xFFF6CD6B, 0xFFE9A3B4, 0xFFC9A6CF}; t.radius = 28;
        t = ALL[1] = new Tok();   // Sunrise, dark
        t.dark = true;
        t.bg = 0xFF2A1526; t.glow = 0xFF46213A; t.surface = 0xFF3A2135; t.tonal = 0xFF573349; t.ink = 0xFFFFE9DC; t.muted = 0xFFD9B9C4;
        t.accent = 0xFFFFB37A; t.fill = 0xFFFFB37A; t.onFill = 0xFF3A1D33; t.soft = 0xFF553040; t.line = 0xFF4F2F49; t.edge = 0xFF472A41; t.bar = 0xFF34192F;
        t.tab = 0xFFFFB37A; t.onTab = 0xFF3A1D33; t.amber = 0xFFFFCB6B; t.amberSoft = 0xFF5A3D24; t.red = 0xFFFFB4AB;
        t.hero = 0xFFF2A65A; t.hero2 = 0xFFFFD98A; t.onHero = 0xFF3A1D33; t.kinds = new int[]{0xFFF2A65A, 0xFFB9C6A0, 0xFFF6CD6B, 0xFFE9A3B4, 0xFFC9A6CF}; t.radius = 28;
        t = ALL[2] = new Tok();   // Clean, light
        t.bg = 0xFFF8F9FE; t.glow = 0xFFF8F9FE; t.surface = 0xFFFFFFFF; t.tonal = 0xFFD6E3FF; t.ink = 0xFF1A1C20; t.muted = 0xFF44474E;
        t.accent = 0xFF0B57D0; t.fill = 0xFF0B57D0; t.onFill = 0xFFFFFFFF; t.soft = 0xFFE1EAFF; t.line = 0xFFDDDFE8; t.edge = 0xFFECEEF6; t.bar = 0xFFEDEEF6;
        t.tab = 0xFFD6E3FF; t.onTab = 0xFF00458F; t.amber = 0xFF7A5300; t.amberSoft = 0xFFFFE08D; t.red = 0xFFB3261E;
        t.hero = 0xFF0B57D0; t.hero2 = 0xFF0842A0; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF7BA6F0, 0xFFB4B9C6, 0xFFF2BC2E, 0xFF76C893, 0xFFB79BEA}; t.now = 0xFFFFFFFF; t.radius = 20;
        t = ALL[3] = new Tok();   // Clean, dark
        t.dark = true;
        t.bg = 0xFF111318; t.glow = 0xFF111318; t.surface = 0xFF1D2027; t.tonal = 0xFF33415C; t.ink = 0xFFE3E2E9; t.muted = 0xFFC4C6D0;
        t.accent = 0xFFA9C7FF; t.fill = 0xFFA9C7FF; t.onFill = 0xFF00315F; t.soft = 0xFF26324A; t.line = 0xFF343842; t.edge = 0xFF2A2E37; t.bar = 0xFF1D2027;
        t.tab = 0xFF33415C; t.onTab = 0xFFD6E3FF; t.amber = 0xFFFFD166; t.amberSoft = 0xFF4A3B12; t.red = 0xFFFFB4AB;
        t.hero = 0xFF0B57D0; t.hero2 = 0xFF0842A0; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF7BA6F0, 0xFF9AA0AE, 0xFFF2BC2E, 0xFF76C893, 0xFFB79BEA}; t.now = 0xFF1D2027; t.radius = 20;
        t = ALL[4] = new Tok();   // Twilight, light
        t.bg = 0xFFF6FAF9; t.glow = 0xFFBDEBE2; t.surface = 0xFFEAEFEE; t.tonal = 0xFFCCE8E2; t.ink = 0xFF171D1C; t.muted = 0xFF3F4947;
        t.accent = 0xFF005F56; t.fill = 0xFF006A60; t.onFill = 0xFFFFFFFF; t.soft = 0xFFCCE8E2; t.line = 0xFFD3DCDA; t.edge = 0xFFE0E7E5; t.bar = 0xFFE4ECEA;
        t.tab = 0xFFCCE8E2; t.onTab = 0xFF05201C; t.amber = 0xFF7A5200; t.amberSoft = 0xFFFFDEA6; t.red = 0xFFBA1A1A;
        t.hero = 0xFF005048; t.hero2 = 0xFF00796D; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF12A594, 0xFFE0A33A, 0xFF6FA3C0, 0xFFE07A93, 0xFF8B8FE8}; t.now = 0xFFB5F0E5; t.radius = 24;
        t = ALL[5] = new Tok();   // Twilight, dark
        t.dark = true;
        t.bg = 0xFF0B1514; t.glow = 0xFF14403B; t.surface = 0xFF1A2120; t.tonal = 0xFF334B47; t.ink = 0xFFDEE4E2; t.muted = 0xFFBEC9C6;
        t.accent = 0xFF82D5C8; t.fill = 0xFF82D5C8; t.onFill = 0xFF003731; t.soft = 0xFF1F3B37; t.line = 0xFF2F3A38; t.edge = 0xFF252E2C; t.bar = 0xFF161F1E;
        t.tab = 0xFF334B47; t.onTab = 0xFFCCE8E2; t.amber = 0xFFF2BF5B; t.amberSoft = 0xFF4A3610; t.red = 0xFFFFB4AB;
        t.hero = 0xFF005048; t.hero2 = 0xFF00796D; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF2DBFAE, 0xFFF2BF5B, 0xFF7DA9C4, 0xFFFB8DA0, 0xFF9A9FF0}; t.now = 0xFF005048; t.radius = 24;
    }

    public static Tok tok(int design, boolean dark) {
        return ALL[(valid(design) ? design : SUNRISE) * 2 + (dark ? 1 : 0)];
    }

    public static boolean valid(int design) {
        return design >= 0 && design < COUNT;
    }

    public static int mode(int m) {
        return m == LIGHT || m == DARK ? m : AUTO;
    }

    public static boolean dark(int mode, boolean phoneDark) {
        return mode == DARK || (mode == AUTO && phoneDark);
    }

    /** The row of a slot in the routine: its kind in Sunrise and Clean, the plain card in Twilight (which marks the kind with a dot). */
    public static int row(int design, Tok t, int kind) {
        if (design == TWILIGHT) return t.surface;
        if (design == SUNRISE && !t.dark) return t.kinds[Math.max(0, Math.min(t.kinds.length - 1, kind))];
        return block(t, kind);
    }

    /** The colour of a kind as words: darker or lighter than its block, so that it reads on a card. */
    public static int kindInk(Tok t, int kind) {
        int k = t.kinds[Math.max(0, Math.min(t.kinds.length - 1, kind))];
        return DaySky.mix(k, t.ink, t.dark ? 0.25f : 0.62f);
    }

    /** The colour of a slot's block on a card: its kind, thinned until the words of the theme read on it. */
    public static int block(Tok t, int kind) {
        int k = t.kinds[Math.max(0, Math.min(t.kinds.length - 1, kind))];
        return DaySky.mix(t.surface, k, t.dark ? 0.22f : 0.42f);
    }

    // ------------------------------------------------------------------ what is free, and what an older version becomes

    /**
     * Whether a theme may be used: Sunrise is free for everyone; the others need Pro (or a pass for that one), except that someone who had the
     * app before the themes keeps Twilight, the theme their own look became, for good ({@code kept}).
     */
    public static boolean allowed(int design, boolean cleanOk, boolean twilightOk, boolean kept) {
        if (design == SUNRISE) return true;
        if (design == CLEAN) return cleanOk;
        return design == TWILIGHT && (twilightOk || kept);
    }

    /** What is really shown: the choice, or the free theme while the choice is not open (it is kept, and comes back with Pro). */
    public static int effective(int saved, boolean cleanOk, boolean twilightOk, boolean kept) {
        int d = valid(saved) ? saved : SUNRISE;
        if (allowed(d, cleanOk, twilightOk, kept)) return d;
        return kept ? TWILIGHT : SUNRISE;
    }

    /** Light, dark or automatic, from the app colours of an older version: 0 was dark, 1 and 3 were light, and the rest followed the phone. */
    public static int modeFromOld(int colours) {
        return colours == 0 ? DARK : colours == 1 || colours == 3 ? LIGHT : AUTO;
    }

    /** The choice as the text a backup keeps: theme, mode, and whether Twilight is kept. */
    public static String backup(int design, int mode, boolean kept) {
        return (valid(design) ? design : SUNRISE) + "," + mode(mode) + "," + (kept ? 1 : 0);
    }

    /** {theme, mode, kept}, or null when the text is not one of ours. */
    public static int[] fromBackup(String text) {
        if (text == null) return null;
        String[] p = text.trim().split(",");
        if (p.length != 3) return null;
        try {
            int d = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]), k = Integer.parseInt(p[2]);
            return valid(d) && m >= AUTO && m <= DARK && (k == 0 || k == 1) ? new int[]{d, m, k} : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
