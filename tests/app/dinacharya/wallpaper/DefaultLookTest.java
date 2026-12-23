package app.dinacharya.wallpaper;

/**
 * What a new install looks like: the home screen of the theme, the Teal colours, and the theme on Auto (light by day, the night colours when the phone
 * is in dark mode). A routine that is already saved keeps the theme it has.
 */
public class DefaultLookTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    public static void main(String[] args) {
        Routine fresh = new Routine();
        ok("a new routine starts on the Teal colours", fresh.palette == Routine.PAL_TEAL);
        ok("a new routine starts on the Auto theme", fresh.theme == Routine.THEME_AUTO && Routine.THEME_DEFAULT == Routine.THEME_AUTO);
        Routine sample = Routine.sample();
        ok("the routine of a new install starts on Teal and Auto", sample.palette == Routine.PAL_TEAL && sample.theme == Routine.THEME_AUTO);
        ok("a new install starts on the home screen of the theme", DaySky.DEFAULT == DaySky.THEME);
        ok("the default is free, so nothing about it needs Pro", DaySky.allowed(DaySky.DEFAULT, false, false));
        ok("Simple is still there, and free", DaySky.allowed(DaySky.SIMPLE, false, false));

        // What is saved stays as it is.
        for (int theme = 0; theme <= 2; theme++) {
            Routine r = Routine.sample();
            r.theme = theme;
            r.palette = Routine.PAL_OCEAN;
            Routine back = Routine.parse(r.serialize());
            ok("a saved theme " + theme + " and its colours come back as they were", back != null && back.theme == theme && back.palette == Routine.PAL_OCEAN);
        }
        // A saved text that has no theme line (very old) keeps the look it always had: Night.
        StringBuilder noTheme = new StringBuilder();
        for (String ln : Routine.sample().serialize().split("\n")) if (!ln.startsWith("theme=")) noTheme.append(ln).append('\n');
        Routine old = Routine.parse(noTheme.toString());
        ok("a saved routine with no theme line stays on Night", old != null && old.theme == Routine.THEME_NIGHT);
        // The look is carried to a copy, and a routine from a template takes the look of the one it is added to.
        Routine r = Routine.sample();
        r.theme = Routine.THEME_LIGHT;
        ok("a copy of the look keeps the theme", r.copyLook().theme == Routine.THEME_LIGHT);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
