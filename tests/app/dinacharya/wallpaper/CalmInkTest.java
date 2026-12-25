package app.dinacharya.wallpaper;

import java.util.Arrays;

/** The colour of the words on a calm wallpaper: they can be read on any ground. Run by tests/run-core-tests.sh. */
public final class CalmInkTest {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (!ok) {
            fails++;
            System.out.println("FAIL " + what);
        }
    }

    private static int[] flat(int rgb) {
        int[] g = new int[40];
        Arrays.fill(g, 0xFF000000 | rgb);
        return g;
    }

    public static void main(String[] args) {
        check(Math.abs(CalmInk.contrast(CalmInk.bright(0xFFFFFFFF), CalmInk.bright(0xFF000000)) - 21f) < 0.01f, "white on black is 21 to 1");
        check(Math.abs(CalmInk.contrast(CalmInk.bright(0xFF777777), CalmInk.bright(0xFFFFFFFF)) - 4.48f) < 0.02f, "the well-known grey is 4.48 to 1");
        check(CalmInk.light(flat(0x0A1120)) && !CalmInk.light(flat(0xF6D7C3)), "white on a night, dark on a dawn");

        float least = 99f;
        for (int r = 0; r < 256; r += 15) for (int g = 0; g < 256; g += 15) for (int b = 0; b < 256; b += 15) {
            int[] ground = flat(r << 16 | g << 8 | b);
            least = Math.min(least, CalmInk.score(ground, CalmInk.light(ground)));
        }
        check(least >= 4.2f, "on any plain colour the words have a contrast of 4.2 or more: " + least);

        // the hills of a light wallpaper: dark words on all four lines, although the lowest hill is darker
        boolean[] mist = CalmInk.lines(new int[][]{flat(0xA3C1B9), flat(0x8FABA7), flat(0x8DA8A6), flat(0x76908F)});
        check(!mist[0] && !mist[1] && !mist[2] && !mist[3], "one colour for all lines where it can be read on all of them");
        // the few minutes of twilight in which the first line could be either: it goes with the others
        boolean[] dusk = CalmInk.lines(new int[][]{flat(0x6F8583), flat(0x61767A), flat(0x5C7172), flat(0x4F6468)});
        check(dusk[0] && dusk[1] && dusk[2] && dusk[3], "at dusk the names keep one colour");
        // light at the top and nearly black below: no single colour works, so each line has its own
        boolean[] split = CalmInk.lines(new int[][]{flat(0xF3E3C8), flat(0x1B2A44)});
        check(!split[0] && split[1], "each line its own colour where one is not enough");
        // a few stars or a thin cloud do not turn the words
        int[] stars = flat(0x0B1220);
        stars[3] = 0xFFFFFFFF;
        check(CalmInk.light(stars), "a star does not turn the words dark");
        check(!CalmInk.rough(flat(0x0B1220), true) && CalmInk.edge(false, false) == 0, "an even ground needs no strong edge");
        int[] moon = flat(0x0B1220);
        for (int i = 0; i < 3; i++) moon[i] = 0xFFF5F0DC;
        check(CalmInk.light(moon) && CalmInk.rough(moon, true) && CalmInk.edge(true, true) != CalmInk.edge(true, false), "a moon behind white words gives them a strong edge");
        check(CalmInk.score(null, true) == 0f && CalmInk.lines(new int[0][]).length == 0, "nothing to look at is no failure");
        for (CalmCatalog.Scene s : CalmCatalog.BUILT_IN) {
            int[][] g = {flat(s.top), flat(s.mid), flat(s.bottom)};
            boolean[] l = CalmInk.lines(g);
            for (int i = 0; i < 3; i++) check(CalmInk.score(g[i], l[i]) >= 4.2f, s.id + " can be read at part " + i + ": " + CalmInk.score(g[i], l[i]));
        }
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
