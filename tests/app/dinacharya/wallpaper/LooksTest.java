package app.dinacharya.wallpaper;

/** The three themes: every word reads on what is behind it, what is free, what an older version becomes, and what a backup keeps. */
public class LooksTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static double lum(int c) {
        double[] v = {(c >> 16) & 255, (c >> 8) & 255, c & 255};
        for (int i = 0; i < 3; i++) { double x = v[i] / 255.0; v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4); }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }
    static double contrast(int a, int b) { double x = lum(a), y = lum(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); }
    static void reads(String n, int ink, int on, double least) {
        double c = contrast(ink, on);
        ok(n + String.format(java.util.Locale.ROOT, " (%.2f)", c), c >= least);
    }

    public static void main(String[] a) {
        ok("four themes and three modes, each with its words", Looks.COUNT == 4 && Looks.NAMES.length == 4 && Looks.ABOUT.length == 4 && Looks.ORDER.length == 4 && Looks.MODES.length == 3);
        for (int d = 0; d < Looks.COUNT; d++) for (int m = 0; m < 2; m++) {
            Looks.Tok t = Looks.tok(d, m == 1);
            String w = Looks.NAMES[d] + (m == 1 ? " dark: " : " light: ");
            ok(w + "it says itself whether it is dark", t.dark == (m == 1) && (lum(t.bg) < 0.2) == t.dark);
            int now = t.now == 0 ? t.bg : t.now;
            int[] behind = {t.bg, t.glow, t.surface, now};
            String[] what = {"the page", "the light at its top", "a card", "the card of the slot going on"};
            for (int i = 0; i < behind.length; i++) {
                reads(w + "words on " + what[i], t.ink, behind[i], 7);
                reads(w + "quiet words on " + what[i], t.muted, behind[i], 4.5);
                reads(w + "accent words on " + what[i], t.accent, behind[i], 4.5);
            }
            reads(w + "words on a tinted button", t.ink, t.tonal, 7);
            reads(w + "words on the accent", t.onFill, t.fill, 4.5);
            reads(w + "accent words on their tint", t.accent, t.soft, 4.5);
            reads(w + "red words on a card", t.red, t.surface, 4.5);
            reads(w + "amber words on their tint", t.amber, t.amberSoft, 4.5);
            reads(w + "words on the bottom bar", t.muted, t.bar, 4.5);
            reads(w + "the icon of the tab that is on", t.onTab, t.tab, 4.5);
            reads(w + "words on the Pro card, left", t.onHero, t.hero, 4.5);
            reads(w + "words on the Pro card, right", t.onHero, t.hero2, 4.5);
            for (int k = 0; k < 5; k++) {
                reads(w + "words on a slot's block " + k, t.ink, Looks.block(t, k), 4.5);
                reads(w + "words on a slot's row " + k, t.ink, Looks.row(d, t, k), 4.5);
                reads(w + "a kind as words " + k, Looks.kindInk(t, k), t.surface, 4.5);
            }
        }
        // the home screen of Sunrise is written on the land, and its alarm on a morning sky
        reads("Sunrise home: words on the land by day", 0xFFFFE0D2, LookScene_land(false), 7);
        reads("Sunrise home: words on the land by night", 0xFFFFE0D2, LookScene_land(true), 7);
        reads("Sunrise home: the time left on the land", 0xFFFFC48A, LookScene_land(false), 4.5);
        for (int sky : new int[]{0xFFFFD479, 0xFFFFBC80, 0xFFFAA388, 0xFFF6A27F, 0xFFF19678, 0xFFEB8A72}) reads("Sunrise alarm: words anywhere on the morning sky", 0xFF3A1D33, sky, 4.5);

        Looks.Sun f = Looks.sunOf(Looks.SUMMIT), w0 = Looks.sunOf(Looks.SUNRISE);
        for (int land : new int[]{0xFF1F3050, 0xFF101A2E}) {
            reads("Summit home: words on the land", f.landInk, land, 7);
            reads("Summit home: quiet words on the land", f.landMuted, land, 7);
            reads("Summit home: the time left on the land", f.landAccent, land, 4.5);
        }
        for (int sky : new int[]{0xFFF1DFB2, 0xFFD3DAE4, 0xFFA3B5CF, 0xFF9FB1CB}) reads("Summit alarm: words anywhere on the sky", f.ink, sky, 4.5);
        for (Looks.Sun s : new Looks.Sun[]{f, w0}) {
            reads("words on the sun", s.ink, s.disc, 7);
            reads("words on the Start button by day", s.ink, s.start, 7);
            reads("words on the Start button by night", s.ink, s.startNight, 7);
            reads("words on the Pro card", s.cardInk, s.card, 4.5);
            reads("words on the slot going on by day", s.onRow, s.row, 7);
            reads("words on the slot going on by night", s.ink, s.rowNight, 7);
        }
        ok("Summit has the shapes of Sunrise, the others do not", Looks.sun(Looks.SUMMIT) && Looks.sun(Looks.SUNRISE) && !Looks.sun(Looks.CLEAN) && !Looks.sun(Looks.TWILIGHT));
        ok("a new install starts with Clean, which is shown first", Looks.DEFAULT == Looks.CLEAN && Looks.ORDER[0] == Looks.CLEAN);
        ok("the numbers that are kept never change", Looks.SUNRISE == 0 && Looks.CLEAN == 1 && Looks.TWILIGHT == 2 && Looks.SUMMIT == 3);
        int seen = 0;
        for (int d : Looks.ORDER) seen |= 1 << d;
        ok("every theme is shown once", seen == 15);

        ok("only Clean is free", Looks.allowed(Looks.CLEAN, false, false) && !Looks.allowed(Looks.SUNRISE, false, false)
                && !Looks.allowed(Looks.SUMMIT, false, false) && !Looks.allowed(Looks.TWILIGHT, false, false));
        ok("Pro opens the others", Looks.allowed(Looks.SUNRISE, true, false) && Looks.allowed(Looks.SUMMIT, true, false) && Looks.allowed(Looks.TWILIGHT, true, false));
        ok("someone from before the themes keeps Twilight without Pro, and only that", Looks.allowed(Looks.TWILIGHT, false, true)
                && !Looks.allowed(Looks.SUNRISE, false, true) && !Looks.allowed(Looks.SUMMIT, false, true));
        ok("each theme but the free one has its own item of Pro", Looks.item(Looks.CLEAN) == DayPass.NONE && Looks.item(Looks.SUNRISE) == DayPass.THEME_SUNRISE
                && Looks.item(Looks.SUMMIT) == DayPass.THEME_SUMMIT && Looks.item(Looks.TWILIGHT) == DayPass.THEME_TWILIGHT && DayPass.has(DayPass.ALL, DayPass.THEME_SUNRISE));
        ok("a choice that is not open shows the free theme, and is not forgotten", Looks.effective(Looks.SUMMIT, false, false) == Looks.CLEAN
                && Looks.effective(Looks.SUNRISE, false, false) == Looks.CLEAN && Looks.effective(Looks.SUMMIT, true, false) == Looks.SUMMIT);
        ok("or Twilight for someone who keeps it", Looks.effective(Looks.SUMMIT, false, true) == Looks.TWILIGHT);
        ok("a number that is no theme is Clean", Looks.effective(9, true, false) == Looks.CLEAN && Looks.effective(-1, true, false) == Looks.CLEAN
                && !Looks.valid(4) && Looks.tok(9, false) == Looks.tok(Looks.CLEAN, false));
        ok("auto follows the phone, light and dark do not", Looks.dark(Looks.AUTO, true) && !Looks.dark(Looks.AUTO, false) && !Looks.dark(Looks.LIGHT, true)
                && Looks.dark(Looks.DARK, false) && Looks.mode(7) == Looks.AUTO);
        ok("the light or dark someone had is kept", Looks.modeFromOld(0) == Looks.DARK && Looks.modeFromOld(1) == Looks.LIGHT && Looks.modeFromOld(3) == Looks.LIGHT
                && Looks.modeFromOld(2) == Looks.AUTO && Looks.modeFromOld(4) == Looks.AUTO && Looks.modeFromOld(-5) == Looks.AUTO);
        boolean trip = true;
        for (int d = 0; d < 4; d++) for (int m = 0; m < 3; m++) for (int k = 0; k < 2; k++) {
            int[] b = Looks.fromBackup(Looks.backup(d, m, k == 1));
            trip &= b != null && b[0] == d && b[1] == m && b[2] == k;
        }
        ok("every choice survives a backup", trip);
        ok("text that is not a choice is ignored", Looks.fromBackup(null) == null && Looks.fromBackup("") == null && Looks.fromBackup("1,2") == null
                && Looks.fromBackup("5,0,0") == null && Looks.fromBackup("1,9,0") == null && Looks.fromBackup("a,b,c") == null && Looks.fromBackup("1,1,7") == null);
        ok("the archive accepts the file", BackupArchive.allowed("prefs/look.txt"));
        // Auto and the person's own evening: from an hour before Sleep (here 21:30) until the day ends at the wake-up, in the minutes of the plan
        ok("Auto stays light until an hour before bedtime", !Looks.evening(true, 12 * 60, 1290) && !Looks.evening(true, 1229, 1290));
        ok("Auto is dark from an hour before bedtime, through Sleep and past midnight", Looks.evening(true, 1230, 1290) && Looks.evening(true, 22 * 60 + 33, 1290) && Looks.evening(true, 1440 + 180, 1290));
        ok("a day without Sleep has no evening", !Looks.evening(false, 1439, 1290));
        ok("Light and Dark do not follow the phone or the evening", !Looks.dark(Looks.LIGHT, true) && Looks.dark(Looks.DARK, false) && Looks.dark(Looks.AUTO, true) && !Looks.dark(Looks.AUTO, false));
        ok("the Pro items of the themes have names", DayPass.name(DayPass.THEME_SUMMIT).equals("the Summit theme") && DayPass.name(DayPass.THEME_TWILIGHT).equals("the Twilight theme")
                && DayPass.area(DayPass.THEME_SUMMIT) == DayPass.AREA_LOOKS && !PassReset.needsReset(DayPass.THEME_SUMMIT) && !PassReset.needsReset(DayPass.THEME_TWILIGHT));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
    }

    /** The nearest hill, as in LookScene.hills. */
    static int LookScene_land(boolean dark) { return dark ? 0xFF2A1026 : 0xFF5B2A4B; }
}
