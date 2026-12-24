package app.dinacharya.wallpaper;

/**
 * The four themes of the app, each in a light and a dark form: <b>Sunrise</b> (warm, the day as a sun crossing the sky), <b>Clean</b> (plain
 * Material surfaces, the day as a calendar) and <b>Twilight</b> (quiet teal light with soft rings), and <b>Summit</b> (the shapes of Sunrise in navy, slate and gold). A theme dresses the whole app: the dashboard,
 * the home screen, the list of apps, the alarms and the locks.
 *
 * Only rules and colours are here, with nothing from Android, so they can be tested on their own (that every word reads on what is behind it, what
 * is free, and what someone who had an older version gets). {@link LookStore} keeps the choice; {@link Ui} and {@link PosterRenderer} draw with it.
 */
public final class Looks {
    public static final int SUNRISE = 0, CLEAN = 1, TWILIGHT = 2, SUMMIT = 3, COUNT = 4;
    /** The theme of a new install, which is free. */
    public static final int DEFAULT = CLEAN;
    /** The order they are shown in: the free one first. */
    public static final int[] ORDER = {CLEAN, SUNRISE, SUMMIT, TWILIGHT};
    public static final int AUTO = 0, LIGHT = 1, DARK = 2;
    public static final String[] NAMES = {"Sunrise", "Clean", "Twilight", "Summit"};
    public static final String[] ABOUT = {"Your day as a sun crossing the sky", "Plain and clear, like a calendar", "Quiet teal light with a large clock", "Navy hills under a golden sun"};
    public static final String[] MODES = {"Auto", "Light", "Dark"};

    private Looks() {
    }

    /** Whether a theme has the shapes of Sunrise: the sun over the hills, the arc of the day, the arched badges and its letters. */
    public static boolean sun(int design) {
        return design == SUNRISE || design == SUMMIT;
    }

    /** The colours that only the themes with the sun have: the sun on the pages, what is written on the land, the arc of the day and the alarm. */
    public static final class Sun {
        /** The words on the sun, by day and by night; the words and the quiet words on the land; the quiet words on the sky by day. */
        public final int ink, landInk, landMuted, skyMuted;
        /** The land the day is written on; its accent; the empty part of a bar on it. */
        public final int land, landAccent, track;
        /** The sun behind the score; the arc of the day, by day and by night: what is to come, what is gone; the sun on it. */
        public final int disc, arc, arcNight, gone, goneNight, arcSun;
        /** The Start button of the alarm, by day and by night. */
        public final int start, startNight;
        /** The Pro card in the settings, its sun and its words. */
        public final int card, cardSun, cardInk;
        /** The slot going on in the routine, by day and by night, and the words on it by day. */
        public final int row, rowNight, onRow;

        Sun(int... c) {
            ink = c[0]; landInk = c[1]; landMuted = c[2]; skyMuted = c[3]; land = c[4]; landAccent = c[5]; track = c[6];
            disc = c[7]; arc = c[8]; arcNight = c[9]; gone = c[10]; goneNight = c[11]; arcSun = c[12]; start = c[13]; startNight = c[14];
            card = c[15]; cardSun = c[16]; cardInk = c[17]; row = c[18]; rowNight = c[19]; onRow = c[20];
        }
    }

    private static final Sun WARM = new Sun(0xFF3A1D33, 0xFFFFF3EA, 0xFFFFE0D2, 0xFF4B2A42, 0xFF5B2A4B, 0xFFFFC48A, 0xFF8A5270,
            0xFFFFC76B, 0xFFF3BE9F, 0xFF65405A, 0xFFE2703F, 0xFFF2A65A, 0xFFFFC23D, 0xFFFFE08A, 0xFFFFC27A,
            0xFFF2A65A, 0xFFFFD98A, 0xFF3A1D33, 0xFF3A1D33, 0xFFFFE9DC, 0xFFFFF3EA);
    private static final Sun FORMAL = new Sun(0xFF14213A, 0xFFF5F7FA, 0xFFD5DDE9, 0xFF3B475C, 0xFF1F3050, 0xFFE3C27E, 0xFF4A5E84,
            0xFFE6C47C, 0xFFD3DBE7, 0xFF33425F, 0xFFB98A2F, 0xFFE3C27E, 0xFFE6C47C, 0xFFF3D590, 0xFFE6BE7A,
            0xFF22345A, 0xFFE6C47C, 0xFFFFFFFF, 0xFF1F3050, 0xFFE9EDF4, 0xFFFFFFFF);

    public static Sun sunOf(int design) {
        return design == SUMMIT ? FORMAL : WARM;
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
        /** On that card: the words, the quiet words, and the fill of what is going on (the home screen of Clean has it behind white words). */
        public int nowInk, nowQuiet, nowFill;
        /** A tile with an icon on it, and that icon. */
        public int tile, deep;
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
        t.hero = 0xFF005048; t.hero2 = 0xFF00796D; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF12A594, 0xFFE0A33A, 0xFF6FA3C0, 0xFFE07A93, 0xFF8B8FE8}; t.now = 0xFF9EF2E3; t.radius = 24;
        t = ALL[5] = new Tok();   // Twilight, dark
        t.dark = true;
        t.bg = 0xFF0B1514; t.glow = 0xFF14403B; t.surface = 0xFF1A2120; t.tonal = 0xFF334B47; t.ink = 0xFFDEE4E2; t.muted = 0xFFBEC9C6;
        t.accent = 0xFF82D5C8; t.fill = 0xFF82D5C8; t.onFill = 0xFF003731; t.soft = 0xFF1F3B37; t.line = 0xFF2F3A38; t.edge = 0xFF252E2C; t.bar = 0xFF161F1E;
        t.tab = 0xFF334B47; t.onTab = 0xFFCCE8E2; t.amber = 0xFFF2BF5B; t.amberSoft = 0xFF4A3610; t.red = 0xFFFFB4AB;
        t.hero = 0xFF005048; t.hero2 = 0xFF00796D; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF2DBFAE, 0xFFF2BF5B, 0xFF7DA9C4, 0xFFFB8DA0, 0xFF9A9FF0}; t.now = 0xFF005048; t.radius = 24;
        t = ALL[6] = new Tok();   // Summit, light: navy and slate on white, with gold kept for the sun and the accents
        t.bg = 0xFFF4F5F8; t.glow = 0xFFE9EDF3; t.surface = 0xFFFFFFFF; t.tonal = 0xFFDCE3EE; t.ink = 0xFF14213A; t.muted = 0xFF4A566B;
        t.accent = 0xFF7A5410; t.fill = 0xFF1F3050; t.onFill = 0xFFFFFFFF; t.soft = 0xFFF3EAD6; t.line = 0xFFD9DFE9; t.edge = 0xFFE6EAF1; t.bar = 0xFFFFFFFF;
        t.tab = 0xFFDCE3EE; t.onTab = 0xFF14213A; t.amber = 0xFF7A4E00; t.amberSoft = 0xFFF6E3B4; t.red = 0xFFB3261E;
        t.hero = 0xFF1F3050; t.hero2 = 0xFF344B75; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF9DB3D6, 0xFFB4C1BC, 0xFFDDC184, 0xFFCBA9A6, 0xFFB3AACC}; t.radius = 28;
        t = ALL[7] = new Tok();   // Summit, dark
        t.dark = true;
        t.bg = 0xFF0F1727; t.glow = 0xFF18233A; t.surface = 0xFF1A253B; t.tonal = 0xFF2C3A56; t.ink = 0xFFE9EDF4; t.muted = 0xFFB6C0D1;
        t.accent = 0xFFE3C27E; t.fill = 0xFFE3C27E; t.onFill = 0xFF14213A; t.soft = 0xFF35322A; t.line = 0xFF2E3B54; t.edge = 0xFF25314A; t.bar = 0xFF141E31;
        t.tab = 0xFF2C3A56; t.onTab = 0xFFF0DDB2; t.amber = 0xFFF0C869; t.amberSoft = 0xFF423719; t.red = 0xFFFFB4AB;
        t.hero = 0xFF22345A; t.hero2 = 0xFF344B75; t.onHero = 0xFFFFFFFF; t.kinds = new int[]{0xFF9DB3D6, 0xFFB4C1BC, 0xFFDDC184, 0xFFCBA9A6, 0xFFB3AACC}; t.radius = 28;
        for (int i = 0; i < ALL.length; i++) {
            final Tok o = ALL[i];
            final boolean teal = i / 2 == TWILIGHT;
            o.nowInk = teal ? (o.dark ? 0xFF9EF2E3 : 0xFF00201C) : o.ink;
            o.nowQuiet = teal ? (o.dark ? 0xFFC2F2E8 : 0xFF1C3B36) : o.muted;
            o.nowFill = i == CLEAN * 2 + 1 ? 0xFF1F4E9E : o.fill;
            o.tile = o.dark ? 0xFF2A3446 : 0xFFE1E8F8;
            o.deep = o.dark ? 0xFFD6E3FF : 0xFF00315F;
        }
    }

    /** The colours of a theme, in the colour it is painted in (see {@link #paint}). */
    public static Tok tok(int design, boolean dark) {
        final int d = valid(design) ? design : DEFAULT;
        return repainted(d) ? made(d, dark, PAINT[d]) : ALL[d * 2 + (dark ? 1 : 0)];
    }

    public static boolean valid(int design) {
        return design >= 0 && design < COUNT;
    }

    public static int mode(int m) {
        return m == LIGHT || m == DARK ? m : AUTO;
    }

    /** How long before bedtime Auto turns dark, in minutes. */
    public static final int EVENING = 60;

    /**
     * Whether it is evening or night in the person's own day: from an hour before Sleep begins until the day ends, which is the wake-up. Both
     * times are in the minutes of the day's plan. A day without Sleep has no evening of its own.
     */
    public static boolean evening(boolean hasSleep, int now, int bedStart) {
        return hasSleep && now >= bedStart - EVENING;
    }

    /** Light or dark: as chosen, or, for Auto, dark while the phone is dark and through the evening and night of the person's day. */
    public static boolean dark(int mode, boolean phoneDark) {
        return mode == DARK || (mode == AUTO && phoneDark);
    }

    /** The row of a slot in the routine: its kind in Sunrise and Clean, the plain card in Twilight (which marks the kind with a dot). */
    public static int row(int design, Tok t, int kind) {
        if (design == TWILIGHT) return t.surface;
        if (sun(design) && !t.dark) return t.kinds[Math.max(0, Math.min(t.kinds.length - 1, kind))];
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

    // ------------------------------------------------------------------ the colours of the kinds of activity

    /** What a slot is, for its colour: the six kinds the design has, and sleep. */
    public static final int STUDY = 0, AFFAIRS = 1, EXERCISE = 2, MEAL = 3, OWN = 4, REST = 5, NIGHT = 6;

    /** The kind of activity of a slot, from its category (task, rest, meal, personal, sleep) and its activity type. */
    public static int type(int kind, String sub) {
        String s = sub == null ? "" : sub.toLowerCase(java.util.Locale.ROOT);
        if (s.contains("exercise") || s.contains("yoga") || s.contains("walk") || s.contains("sport")) return EXERCISE;
        if (s.contains("current affairs") || s.contains("newspaper")) return AFFAIRS;
        switch (kind) {
            case 1: return REST;
            case 2: return MEAL;
            case 3: return OWN;
            case 4: return NIGHT;
            default: return STUDY;
        }
    }

    // for each theme, light then dark: the ground of a slot, the words on it, and the strong form (a chart, a dot, the slot going on in Clean)
    private static final int[][] GROUND = {
            {0xFFF2A65A, 0xFFE88B74, 0xFFE9A3B4, 0xFFF6CD6B, 0xFFC9A6CF, 0xFFB9C6A0, 0xFFB9B4E0},
            {0xFFF2A65A, 0xFFE88B74, 0xFFE9A3B4, 0xFFF6CD6B, 0xFFC9A6CF, 0xFFB9C6A0, 0xFFB9B4E0},
            {0xFFD6E3FF, 0xFFFFDCC2, 0xFFC4EED0, 0xFFFFE08D, 0xFFF3DAFF, 0xFFE1E3EB, 0xFFDFE0FF},
            {0xFF284777, 0xFF683C16, 0xFF1F5132, 0xFF5B4300, 0xFF563A6C, 0xFF44474E, 0xFF3B4279},
            {0xFFCCE8E2, 0xFFE4DEFB, 0xFFDAE2F7, 0xFFFFDEA6, 0xFFFFD9E2, 0xFFDEE4E3, 0xFFDDE1F9},
            {0xFF1F4B45, 0xFF3D3563, 0xFF2A3B5F, 0xFF55400F, 0xFF5A2F40, 0xFF303635, 0xFF333A5E},
            {0xFFC3D1E8, 0xFFE6D3B8, 0xFFC5DAD2, 0xFFEFDDAF, 0xFFD6CFE6, 0xFFD9DFE8, 0xFFCBD2EA},
            {0xFF2F4570, 0xFF57452C, 0xFF2B4C46, 0xFF544721, 0xFF463F63, 0xFF39455A, 0xFF333E68}};
    private static final int[][] WORDS = {
            {0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33},
            {0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33, 0xFF3A1D33},
            {0xFF00315F, 0xFF4A2000, 0xFF07381A, 0xFF3F2E00, 0xFF3B1452, 0xFF2B2E35, 0xFF1A1F5C},
            {0xFFD6E3FF, 0xFFFFDCC2, 0xFFC4EED0, 0xFFFFE08D, 0xFFF3DAFF, 0xFFE1E3EB, 0xFFDFE0FF},
            {0xFF05201C, 0xFF1F1148, 0xFF0B1B3E, 0xFF281900, 0xFF3E001D, 0xFF171D1C, 0xFF111A44},
            {0xFFCCE8E2, 0xFFE4DEFB, 0xFFDAE2F7, 0xFFFFDEA6, 0xFFFFD9E2, 0xFFDEE4E2, 0xFFDDE1F9},
            {0xFF14213A, 0xFF14213A, 0xFF14213A, 0xFF14213A, 0xFF14213A, 0xFF14213A, 0xFF14213A},
            {0xFFD8E3F7, 0xFFF1E0C6, 0xFFD2E9E1, 0xFFF4E4B8, 0xFFE4DDF4, 0xFFE0E6EF, 0xFFDBE1F8}};
    private static final int[][] STRONG = {
            {0xFFF2A65A, 0xFFE88B74, 0xFFE9A3B4, 0xFFF6CD6B, 0xFFC9A6CF, 0xFFB9C6A0, 0xFFB9B4E0},
            {0xFFF2A65A, 0xFFE88B74, 0xFFE9A3B4, 0xFFF6CD6B, 0xFFC9A6CF, 0xFFB9C6A0, 0xFFB9B4E0},
            {0xFF0B57D0, 0xFFC2570C, 0xFF198639, 0xFFB98900, 0xFF8E4EC6, 0xFF5F6470, 0xFF4F58C9},
            {0xFFA9C7FF, 0xFFFFB782, 0xFF7ADB99, 0xFFF0C048, 0xFFDDB8FF, 0xFFB9BECB, 0xFFBDC2FF},
            {0xFF006A60, 0xFF6A55B0, 0xFF3F5FA8, 0xFF805600, 0xFFA8365E, 0xFF6F7977, 0xFF4C57A0},
            {0xFF82D5C8, 0xFFCFBDFF, 0xFFA9C7FF, 0xFFF2BF5B, 0xFFFFB1C8, 0xFF899390, 0xFFB9C1FF},
            {0xFF3D5A8C, 0xFF96692F, 0xFF3F7D6B, 0xFFA07A1E, 0xFF6E619C, 0xFF6F7C93, 0xFF4C5796},
            {0xFF9DB3D6, 0xFFD9B98C, 0xFF9FC6B8, 0xFFE3C27E, 0xFFBDB3DA, 0xFFB4BFCE, 0xFFA9B4E0}};

    private static int of(int[][] table, int design, boolean dark, int type) {
        return table[(valid(design) ? design : DEFAULT) * 2 + (dark ? 1 : 0)][Math.max(0, Math.min(NIGHT, type))];
    }

    public static int ground(int design, boolean dark, int type) {
        if (repainted(design)) {
            final int c = PAINT[design];
            if (type == STUDY) return dark ? DaySky.mix(0xFF1D2027, DEEP[c], 0.62f) : DaySky.mix(0xFFFFFFFF, DEEP[c], 0.17f);
            if (type == clash(design, c)) type = STUDY;
        }
        return of(GROUND, design, dark, type);
    }

    public static int words(int design, boolean dark, int type) {
        if (repainted(design)) {
            final int c = PAINT[design];
            if (type == STUDY) return dark ? DaySky.mix(PALE[c], 0xFFFFFFFF, 0.5f) : DaySky.mix(DEEP[c], 0xFF000000, 0.5f);
            if (type == clash(design, c)) type = STUDY;
        }
        return of(WORDS, design, dark, type);
    }

    public static int strong(int design, boolean dark, int type) {
        if (repainted(design)) {
            final int c = PAINT[design];
            if (type == STUDY) return (dark ? PALE : DEEP)[c];
            if (type == clash(design, c)) type = STUDY;
        }
        return of(STRONG, design, dark, type);
    }

    // ------------------------------------------------------------------ the colour of a theme

    /** The colours a person can give Clean and Twilight. The numbers are kept on the phone and in backups, so they never change. */
    public static final int BLUE = 0, TEAL = 1, GREEN = 2, PURPLE = 3, MAROON = 4, ORANGE = 5, SLATE = 6, NAVY = 7, COLOURS = 8;
    public static final String[] COLOUR_NAMES = {"Blue", "Teal", "Green", "Purple", "Maroon", "Orange", "Slate", "Navy"};
    /** Each colour on a light screen, and on a dark one. */
    private static final int[] DEEP = {0xFF0B57D0, 0xFF00695F, 0xFF2E6B34, 0xFF6741A5, 0xFF8C2F45, 0xFFA34A12, 0xFF46566B, 0xFF1F3050};
    private static final int[] PALE = {0xFFA9C7FF, 0xFF82D5C8, 0xFF9BD49E, 0xFFD3BCFF, 0xFFFFB2BF, 0xFFFFB68F, 0xFFC4CDD8, 0xFF8FA6E6};
    /** The colour each theme has in use; -1 for a theme that has only its own. */
    private static final int[] PAINT = {-1, BLUE, TEAL, -1};
    private static final Tok[][] MADE = new Tok[COUNT * 2][COLOURS];

    /** Whether a theme can take another colour. Sunrise and Summit are pictures with colours of their own. */
    public static boolean colourful(int design) {
        return design == CLEAN || design == TWILIGHT;
    }

    /** The colour a theme comes with, or -1 when it cannot take one. */
    public static int ownColour(int design) {
        return design == CLEAN ? BLUE : design == TWILIGHT ? TEAL : -1;
    }

    public static boolean validColour(int colour) {
        return colour >= 0 && colour < COLOURS;
    }

    /** Whether a colour is free: Blue, Teal and Slate, and the one a theme comes with. The others are part of Pro. */
    public static boolean freeColour(int design, int colour) {
        return colour == BLUE || colour == TEAL || colour == SLATE || colour == ownColour(design);
    }

    /** What a theme is really shown in: the choice, or its own colour while the choice is not open (it is kept, and comes back with Pro). */
    public static int effectiveColour(int design, int saved, boolean open) {
        return colourful(design) && validColour(saved) && (open || freeColour(design, saved)) ? saved : ownColour(design);
    }

    /** The colour itself, for its circle. */
    public static int colour(int colour, boolean dark) {
        return (dark ? PALE : DEEP)[validColour(colour) ? colour : BLUE];
    }

    /** From now on {@code design} is shown in {@code colour}, everywhere {@link #tok}, {@link #ground}, {@link #words} and {@link #strong} are asked. */
    public static void paint(int design, int colour) {
        if (colourful(design)) PAINT[design] = validColour(colour) ? colour : ownColour(design);
    }

    public static int painted(int design) {
        return valid(design) ? PAINT[design] : -1;
    }

    /** A theme in another colour than its own: made once from the colour, over the plain grounds of the theme. */
    private static Tok made(int design, boolean dark, int colour) {
        final int at = design * 2 + (dark ? 1 : 0), white = 0xFFFFFFFF, black = 0xFF000000;
        Tok t = MADE[at][colour];
        if (t != null) return t;
        final Tok o = ALL[at];
        final int c = DEEP[colour], p = PALE[colour];
        t = new Tok();
        t.dark = dark;
        t.ink = o.ink; t.muted = o.muted; t.line = o.line; t.edge = o.edge; t.amber = o.amber; t.amberSoft = o.amberSoft; t.red = o.red; t.radius = o.radius;
        t.onHero = white;
        t.accent = t.fill = dark ? p : c;
        t.onFill = dark ? DaySky.mix(c, black, 0.62f) : white;
        t.onTab = dark ? DaySky.mix(p, white, 0.5f) : DaySky.mix(c, black, 0.42f);
        t.deep = dark ? DaySky.mix(p, white, 0.5f) : DaySky.mix(c, black, 0.5f);
        if (design == CLEAN) {
            t.bg = dark ? o.bg : DaySky.mix(white, c, 0.025f);
            t.glow = t.bg;
            t.surface = o.surface;
            t.tonal = dark ? DaySky.mix(o.surface, p, 0.2f) : DaySky.mix(white, c, 0.17f);
            t.soft = dark ? DaySky.mix(o.surface, p, 0.11f) : DaySky.mix(white, c, 0.11f);
            t.bar = dark ? o.bar : DaySky.mix(white, c, 0.07f);
            t.tile = dark ? DaySky.mix(o.surface, p, 0.13f) : DaySky.mix(white, c, 0.12f);
            t.hero = c;
            t.hero2 = DaySky.mix(c, black, 0.24f);
            t.now = o.now;
            t.nowInk = t.ink;
            t.nowQuiet = t.muted;
            t.nowFill = dark ? DaySky.mix(c, p, 0.1f) : c;
        } else {
            t.bg = dark ? DaySky.mix(0xFF0D1112, c, 0.08f) : DaySky.mix(white, c, 0.035f);
            t.glow = dark ? DaySky.mix(t.bg, c, 0.42f) : DaySky.mix(white, c, 0.17f);
            t.surface = dark ? DaySky.mix(0xFF1A1E1F, p, 0.03f) : DaySky.mix(0xFFF1F2F2, c, 0.045f);
            t.tonal = dark ? DaySky.mix(t.surface, p, 0.2f) : DaySky.mix(white, c, 0.18f);
            t.soft = dark ? DaySky.mix(t.surface, p, 0.12f) : DaySky.mix(white, c, 0.14f);
            t.bar = dark ? DaySky.mix(t.bg, p, 0.05f) : DaySky.mix(0xFFEEEFEF, c, 0.06f);
            t.tile = t.tonal;
            t.hero = DaySky.mix(c, black, 0.22f);
            t.hero2 = c;
            t.now = dark ? DaySky.mix(c, black, 0.36f) : DaySky.mix(white, c, 0.18f);
            t.nowInk = dark ? DaySky.mix(p, white, 0.35f) : DaySky.mix(c, black, 0.72f);
            t.nowQuiet = dark ? DaySky.mix(p, white, 0.5f) : DaySky.mix(c, black, 0.5f);
            t.nowFill = t.fill;
        }
        t.tab = t.tonal;
        t.kinds = o.kinds.clone();
        t.kinds[0] = dark ? DaySky.mix(p, c, 0.3f) : DaySky.mix(c, white, 0.42f);
        final int gives = clash(design, colour);
        final int kind = gives == REST ? 1 : gives == MEAL ? 2 : gives == OWN ? 3 : -1;
        if (kind > 0) t.kinds[kind] = o.kinds[0];
        MADE[at][colour] = t;
        return t;
    }

    /** Studying takes the colour of the theme. The kind of activity that had nearly the same colour takes the one studying had, so no two look alike; -1 when none does. */
    static int clash(int design, int colour) {
        if (design == CLEAN) return colour == GREEN ? EXERCISE : colour == PURPLE ? OWN : colour == ORANGE ? AFFAIRS : colour == SLATE ? REST : -1;
        return colour == BLUE ? EXERCISE : colour == PURPLE ? AFFAIRS : colour == MAROON ? OWN : colour == ORANGE ? MEAL : colour == SLATE ? REST : -1;
    }

    private static boolean repainted(int design) {
        return colourful(design) && PAINT[design] != ownColour(design);
    }

    // ------------------------------------------------------------------ what is free, and what an older version becomes

    /**
     * Whether a theme may be used: Clean, the one a new install starts with, is free for everyone; the others need Pro (or a pass for that one,
     * {@code open}), except that someone who had the app before the themes keeps Twilight, the theme their own look became, for good
     * ({@code kept}).
     */
    public static boolean allowed(int design, boolean open, boolean kept) {
        return design == DEFAULT || valid(design) && (open || design == TWILIGHT && kept);
    }

    /** The item of Pro that opens a theme; {@link DayPass#NONE} for the free one. */
    public static int item(int design) {
        return design == SUNRISE ? DayPass.THEME_SUNRISE : design == SUMMIT ? DayPass.THEME_SUMMIT : design == TWILIGHT ? DayPass.THEME_TWILIGHT : DayPass.NONE;
    }

    /** What is really shown: the choice, or the free theme while the choice is not open (it is kept, and comes back with Pro). */
    public static int effective(int saved, boolean open, boolean kept) {
        int d = valid(saved) ? saved : DEFAULT;
        if (allowed(d, open, kept)) return d;
        return kept ? TWILIGHT : DEFAULT;
    }

    /** Light, dark or automatic, from the app colours of an older version: 0 was dark, 1 and 3 were light, and the rest followed the phone. */
    public static int modeFromOld(int colours) {
        return colours == 0 ? DARK : colours == 1 || colours == 3 ? LIGHT : AUTO;
    }

    /** The choice as the text a backup keeps: theme, mode, whether Twilight is kept, and the colours of Clean and Twilight (-1 for their own). */
    public static String backup(int design, int mode, boolean kept, int clean, int twilight) {
        return (valid(design) ? design : DEFAULT) + "," + mode(mode) + "," + (kept ? 1 : 0)
                + (validColour(clean) || validColour(twilight) ? "," + (validColour(clean) ? clean : -1) + "," + (validColour(twilight) ? twilight : -1) : "");
    }

    /** {theme, mode, kept, colour of Clean, colour of Twilight}, or null when the text is not one of ours. A backup without colours has -1 for both. */
    public static int[] fromBackup(String text) {
        if (text == null) return null;
        String[] p = text.trim().split(",");
        if (p.length != 3 && p.length != 5) return null;
        try {
            int d = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]), k = Integer.parseInt(p[2]);
            int c = p.length == 5 ? Integer.parseInt(p[3]) : -1, t = p.length == 5 ? Integer.parseInt(p[4]) : -1;
            return valid(d) && m >= AUTO && m <= DARK && (k == 0 || k == 1) ? new int[]{d, m, k, validColour(c) ? c : -1, validColour(t) ? t : -1} : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
