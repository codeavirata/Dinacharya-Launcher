package app.dinacharya.wallpaper;

/** The Day sky and Scenic backgrounds: who may use them, where the sun is, the colours of the sky and of the schedule, and the rows. */
public class DaySkyTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    public static void main(String[] a) {
        // 1. The choice and who may use it.
        ok("six choices, the numbers that are kept never change", DaySky.COUNT == 6 && DaySky.THEME == 5 && DaySky.SIMPLE == 0 && DaySky.DAY == 1 && DaySky.SCENIC == 2
                && DaySky.FLUID == 3 && DaySky.FLUID_SUN == 4);
        ok("the default is the home screen of the theme", DaySky.DEFAULT == DaySky.THEME);
        ok("they are shown as the theme's, Simple, Fluid Horizon, Fluid Horizon with the sun arc, Day sky, Scenic", DaySky.ORDER.length == 6 && DaySky.ORDER[0] == DaySky.THEME
                && DaySky.ORDER[1] == DaySky.SIMPLE && DaySky.ORDER[2] == DaySky.FLUID && DaySky.ORDER[3] == DaySky.FLUID_SUN
                && DaySky.ORDER[4] == DaySky.DAY && DaySky.ORDER[5] == DaySky.SCENIC);
        ok("each choice has a name and a line about it", DaySky.NAMES.length == 6 && DaySky.BLURBS.length == 6 && DaySky.SUB.length == 6
                && DaySky.NAMES[0].equals("Timeline") && DaySky.NAMES[1].equals("Day sky") && DaySky.NAMES[2].equals("Scenic")
                && DaySky.NAMES[3].equals("Fluid Horizon") && DaySky.NAMES[4].equals("Fluid Horizon \u00B7 Sun arc"));
        ok("both Fluid Horizon looks are one name under their picture, told apart by the line below it", DaySky.tileName(DaySky.FLUID).equals("Fluid Horizon")
                && DaySky.tileName(DaySky.FLUID_SUN).equals("Fluid Horizon") && DaySky.SUB[DaySky.FLUID].equals("Day line")
                && DaySky.SUB[DaySky.FLUID_SUN].equals("Sun arc") && DaySky.tileName(DaySky.DAY).equals("Day sky") && DaySky.SUB[DaySky.DAY].isEmpty());
        ok("both are Fluid looks and no other is", DaySky.isFluid(DaySky.FLUID) && DaySky.isFluid(DaySky.FLUID_SUN) && !DaySky.isFluid(DaySky.SIMPLE)
                && !DaySky.isFluid(DaySky.DAY) && !DaySky.isFluid(DaySky.SCENIC) && !DaySky.isFluid(-1) && !DaySky.isFluid(9));
        ok("the sun arc look is free", DaySky.item(DaySky.FLUID_SUN) == DayPass.NONE && DaySky.allowed(DaySky.FLUID_SUN, false, false));
        ok("a saved sun arc look is kept when no pass is held", DaySky.effective(DaySky.FLUID_SUN, false, false) == DaySky.FLUID_SUN);
        ok("Fluid Horizon is free", DaySky.item(DaySky.FLUID) == DayPass.NONE && DaySky.allowed(DaySky.FLUID, false, false));
        ok("Timeline (once called Simple) is free", DaySky.item(DaySky.SIMPLE) == DayPass.NONE && DaySky.allowed(DaySky.SIMPLE, false, false));
        ok("Day sky is the Day sky item and Scenic the Scenic item", DaySky.item(DaySky.DAY) == DayPass.DAY_SKY
                && DaySky.item(DaySky.SCENIC) == DayPass.DAY_SCENIC);
        ok("Day sky needs its own item", !DaySky.allowed(DaySky.DAY, false, true) && DaySky.allowed(DaySky.DAY, true, false));
        ok("Scenic needs its own item", !DaySky.allowed(DaySky.SCENIC, true, false) && DaySky.allowed(DaySky.SCENIC, false, true));
        ok("a saved choice that may be used is kept", DaySky.effective(DaySky.DAY, true, false) == DaySky.DAY
                && DaySky.effective(DaySky.SCENIC, false, true) == DaySky.SCENIC && DaySky.effective(DaySky.SIMPLE, false, false) == DaySky.SIMPLE);
        ok("a pass that ran out falls back to the free default", DaySky.effective(DaySky.DAY, false, true) == DaySky.DEFAULT
                && DaySky.effective(DaySky.SCENIC, true, false) == DaySky.DEFAULT);
        ok("a record that is not a choice falls back to the default", DaySky.effective(-1, true, true) == DaySky.DEFAULT
                && DaySky.effective(7, true, true) == DaySky.DEFAULT && DaySky.valid(3) && DaySky.valid(4) && DaySky.valid(5) && !DaySky.valid(6) && !DaySky.valid(-2));
        ok("an unknown style may not be used", !DaySky.allowed(9, true, true));

        // 2. The two items sit with the other Pro items, open with Pro and need no reset.
        ok("there are items 16 and 17 for the backgrounds, 18 to 21 for the themes and their colours, 22 for the study groups, and they are valid", DayPass.DAY_SKY == 16 && DayPass.DAY_SCENIC == 17 && DayPass.LAST == 22
                && DayPass.valid(16) && DayPass.valid(17) && DayPass.valid(18) && DayPass.valid(22) && !DayPass.valid(23));
        ok("Pro opens both", DayPass.has(DayPass.ALL, DayPass.DAY_SKY) && DayPass.has(DayPass.ALL, DayPass.DAY_SCENIC));
        ok("they are in the Looks group", DayPass.area(DayPass.DAY_SKY) == DayPass.AREA_LOOKS && DayPass.area(DayPass.DAY_SCENIC) == DayPass.AREA_LOOKS);
        ok("they have words", !DayPass.name(16).isEmpty() && !DayPass.title(17).isEmpty() && !DayPass.shortName(16).isEmpty());
        ok("a pass for one opens only that one", DayPass.mask(DayPass.DAY_SKY, 0, 1000, 500) == DayPass.bit(DayPass.DAY_SKY)
                && !DayPass.has(DayPass.mask(DayPass.DAY_SKY, 0, 1000, 500), DayPass.DAY_SCENIC));
        ok("they are not colour looks", DayPass.lookOf(16) == -1 && DayPass.lookOf(17) == -1);
        ok("a pass on them leaves nothing to put back", !PassReset.needsReset(16) && !PassReset.needsReset(17)
                && !PassReset.needsResetMask(DayPass.bit(16) | DayPass.bit(17)));

        // 3. The sun.
        ok("time of day: 5:30 AM is the start, 9:30 PM the end, and it stays inside", DaySky.tod(330) == 0f && DaySky.tod(1290) == 1f
                && DaySky.tod(0) == 0f && DaySky.tod(100) == 0f && DaySky.tod(1439) == 1f && near(DaySky.tod(810), 0.5, 1e-6));
        ok("the sun crosses from left to right", near(DaySky.sunX(0), 50, 1e-4) && near(DaySky.sunX(0.5f), 195, 1e-3)
                && near(DaySky.sunX(1), 340, 1e-3));
        ok("the sun is at its top at noon and in the hills at rise and set", near(DaySky.sunY(0.5f), 48, 1e-3)
                && near(DaySky.sunY(0), 176, 1e-3) && near(DaySky.sunY(1), 176, 1e-3));
        ok("the sun rises and sets by the same path", near(DaySky.sunY(0.2f), DaySky.sunY(0.8f), 1e-3));
        ok("the sun is never below the hills' line or above the top", allSun());
        ok("low is 0 at noon and 1 at the ends", near(DaySky.low(0.5f), 0, 1e-6) && near(DaySky.low(0), 1, 1e-6) && near(DaySky.low(1), 1, 1e-6));
        ok("the sun is white at noon and amber when low", DaySky.disc(0.5f) == 0xFFFFFFFF && DaySky.disc(0) == 0xFFFFB84A
                && DaySky.disc(1) == 0xFFFFB84A);
        ok("no stars in the day, stars at the end of it", DaySky.stars(0.5f) == 0f && DaySky.stars(0.82f) == 0f
                && near(DaySky.stars(0.94f), 0.8, 1e-6) && near(DaySky.stars(1), 0.8, 1e-6) && DaySky.stars(0.88f) > 0f);

        // 4. The sky.
        for (int look = 0; look < 4; look++) {
            String n = Routine.PALETTE_NAMES[look];
            ok(n + ": noon is the noon keyframe", DaySky.sky(look, 0.5f)[0] == NOON_TOP[look]);
            ok(n + ": before dawn and after dusk hold the first and last keyframe", sameSky(look, 0f, 0.03f) && sameSky(look, 1f, 0.93f));
            ok(n + ": the sky changes smoothly (no jump between minutes)", smooth(look));
            ok(n + ": every colour is opaque", opaque(look));
            ok(n + ": the header text reads on the sky all day (4.5 : 1 or better)", headerReads(look));
            for (int dark = 0; dark < 2; dark++) {
                String m = n + (dark == 1 ? " night panel" : " light panel");
                DaySky.Panel p = DaySky.panel(look, dark == 1, false);
                ok(m + ": titles read on the sheet (7 : 1)", DaySky.contrast(p.ink, p.sheet) >= 7.0);
                ok(m + ": the secondary words read on the sheet (4.5 : 1)", DaySky.contrast(p.mut, p.sheet) >= 4.5);
                ok(m + ": finished titles still read (4.5 : 1)", DaySky.contrast(p.doneInk, p.sheet) >= 4.5);
                int band = DaySky.mix(p.sheet, p.acc, dark == 1 ? 0.16f : 0.09f);
                ok(m + ": the running slot's words read on its band (4.5 : 1)", DaySky.contrast(p.accText, band) >= 4.5
                        && DaySky.contrast(p.ink, band) >= 7.0 && DaySky.contrast(p.mut, band) >= 4.5);
                ok(m + ": the accent shows on the sheet (3 : 1)", DaySky.contrast(p.acc, p.sheet) >= 3.0);
                ok(m + " (Scenic cards): words read on the worst part of the scene", scenicCardsRead(look, dark == 1));
            }
        }

        // 5. The rows.
        ok("Day sky rows: 33, a break 23, the running slot 52 (a running break too), the night 33",
                DaySky.rowH(DaySky.DAY, Routine.TASK, false, 0) == 33f && DaySky.rowH(DaySky.DAY, Routine.REST, false, 0) == 23f
                        && DaySky.rowH(DaySky.DAY, Routine.TASK, true, 0) == 52f && DaySky.rowH(DaySky.DAY, Routine.REST, true, 0) == 52f
                        && DaySky.rowH(DaySky.DAY, Routine.SLEEP, false, 0) == 33f);
        ok("Scenic rows: 29, a break 20, the running slot 46 (a running break too), the night 27",
                DaySky.rowH(DaySky.SCENIC, Routine.MEAL, false, 0) == 29f && DaySky.rowH(DaySky.SCENIC, Routine.REST, false, 0) == 20f
                        && DaySky.rowH(DaySky.SCENIC, Routine.PERSONAL, true, 0) == 46f && DaySky.rowH(DaySky.SCENIC, Routine.REST, true, 0) == 46f
                        && DaySky.rowH(DaySky.SCENIC, Routine.SLEEP, false, 0) == 27f);
        ok("the running slot grows for its to-do lines, the others do not", DaySky.rowH(DaySky.DAY, Routine.TASK, true, 3) > 52f
                && DaySky.rowH(DaySky.DAY, Routine.TASK, false, 3) == 33f && DaySky.rowH(DaySky.SCENIC, Routine.TASK, true, 3) > 46f
                && DaySky.rowH(DaySky.SCENIC, Routine.TASK, false, 3) == 29f);
        ok("more lines make a taller running slot", DaySky.rowH(DaySky.DAY, Routine.TASK, true, 4) > DaySky.rowH(DaySky.DAY, Routine.TASK, true, 2));
        ok("only Scenic has gaps between its cards", DaySky.gap(DaySky.DAY) == 0f && DaySky.gap(DaySky.SCENIC) == 3f);
        ok("the approved Day sky day fits the screen it was designed on", approvedDayFits());
        ok("a line of text sits on a baseline inside its box", near(DaySky.baseline(0, 12, 11), 9.77, 0.05)
                && DaySky.baseline(10, 15, 12.5f) > 10 && DaySky.baseline(10, 15, 12.5f) < 25);

        // 6. The words on the rows.
        ok("right text: kind and length", DaySky.rightText("Study", Routine.TASK, 120).equals("Study  ·  2h"));
        ok("right text: a break shows only its length", DaySky.rightText("Rest", Routine.REST, 15).equals("15 min"));
        ok("right text: the night shows only its length", DaySky.rightText("Sleep", Routine.SLEEP, 480).equals("8h"));
        ok("right text: nothing to say about the kind", DaySky.rightText("", Routine.TASK, 90).equals("1h 30m") && DaySky.rightText(null, Routine.MEAL, 45).equals("45 min"));
        ok("running line", DaySky.nowText(24).equals("Now  ·  24 min left") && DaySky.nowText(65).equals("Now  ·  1h 5m left")
                && DaySky.nowText(-4).equals("Now  ·  0 min left"));

        // 7. Colours.
        ok("mix: ends and middle", DaySky.mix(0xFF000000, 0xFFFFFFFF, 0f) == 0xFF000000 && DaySky.mix(0xFF000000, 0xFFFFFFFF, 1f) == 0xFFFFFFFF
                && DaySky.mix(0xFF000000, 0xFFFFFFFF, 0.5f) == 0xFF808080);
        ok("alpha keeps the colour and sets its strength", DaySky.alpha(0xFF336699, 0.5f) == 0x80336699 && DaySky.alpha(0x00336699, 1f) == 0xFF336699
                && DaySky.alpha(0xFF336699, 0f) == 0x00336699);
        ok("contrast: black on white is 21, a colour on itself 1", near(DaySky.contrast(0xFF000000, 0xFFFFFFFF), 21, 1e-6)
                && near(DaySky.contrast(0xFF336699, 0xFF336699), 1, 1e-9));
        ok("an unknown look is drawn as Teal and never throws", DaySky.look(9) == DaySky.look(0) && DaySky.look(-1) == DaySky.look(0)
                && DaySky.sky(9, 0.5f)[0] == DaySky.sky(0, 0.5f)[0]);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        System.exit(fails == 0 ? 0 : 1);
    }

    static final int[] NOON_TOP = {0xFF5FB8F1, 0xFFF5C197, 0xFF4F95EE, 0xFF8FA9C0};

    /**
     * Scenic's cards are see-through: the words must read whatever is behind them. Light cards are tried over the darkest land and water
     * of the scene at every time of the day; the night cards, which have light words, over the brightest thing there is: white.
     */
    static boolean scenicCardsRead(int look, boolean dark) {
        DaySky.Panel p = DaySky.panel(look, dark, true);
        int base = dark ? 0xFF0E1E2E : 0xFFFFFFFF;
        for (int m = 330; m <= 1290; m += 15) {
            float t = DaySky.tod(m);
            int[] behind = dark ? new int[]{0xFFFFFFFF} : new int[]{DaySky.midMountain(look, t), DaySky.forest(look), DaySky.lakeBottom(look, t), DaySky.pine(look)};
            for (int b : behind) {
                int next = DaySky.mix(b, base, DaySky.cardAlpha(dark, false));
                int done = DaySky.mix(b, base, DaySky.cardAlpha(dark, true));
                if (DaySky.contrast(p.ink, next) < 7.0 || DaySky.contrast(p.mut, next) < 4.5) return false;
                int doneInk = DaySky.mix(done, p.ink, dark ? 0.78f : 0.82f);
                if (DaySky.contrast(doneInk, done) < 4.5 || DaySky.contrast(p.mut, done) < 4.5) return false;
            }
        }
        return true;
    }

    static boolean allSun() {
        for (int i = 0; i <= 100; i++) {
            float y = DaySky.sunY(i / 100f);
            if (y < 47.99f || y > 176.01f || Float.isNaN(y)) return false;
        }
        return true;
    }

    static boolean sameSky(int look, float t1, float t2) {
        int[] x = DaySky.sky(look, t1);
        int[] y = DaySky.sky(look, t2);
        for (int i = 0; i < 4; i++) if (x[i] != y[i]) return false;
        return true;
    }

    /** Between two neighbouring minutes of the day no colour moves by more than a few steps. */
    static boolean smooth(int look) {
        int[] prev = DaySky.sky(look, DaySky.tod(330));
        for (int m = 331; m <= 1290; m++) {
            int[] s = DaySky.sky(look, DaySky.tod(m));
            for (int i = 0; i < 4; i++) {
                for (int sh = 0; sh <= 16; sh += 8) {
                    if (Math.abs(((s[i] >> sh) & 255) - ((prev[i] >> sh) & 255)) > 4) return false;
                }
            }
            prev = s;
        }
        return true;
    }

    static boolean opaque(int look) {
        for (int m = 330; m <= 1290; m += 30) for (int c : DaySky.sky(look, DaySky.tod(m))) if ((c >>> 24) != 255) return false;
        return true;
    }

    /** Whichever of white or the dark ink the header uses, it reads on the middle of the sky at every time of the day. */
    static boolean headerReads(int look) {
        for (int m = 330; m <= 1290; m += 5) {
            float t = DaySky.tod(m);
            int[] s = DaySky.sky(look, t);
            int mid = DaySky.mix(s[0], s[1], 0.5f);
            if (DaySky.contrast(DaySky.headerInk(look, t), mid) < 4.5) return false;
        }
        return true;
    }

    /** The day drawn in the approved mock-up (19 slots, 5 breaks, one running) is 596 tall: it fits the 844-tall screen it was designed on. */
    static boolean approvedDayFits() {
        float total = 0;
        int[] kinds = {3, 3, 2, 0, 1, 0, 1, 0, 2, 1, 0, 1, 0, 3, 2, 0, 3, 1, 4};
        for (int i = 0; i < kinds.length; i++) total += DaySky.rowH(DaySky.DAY, kinds[i], i == 3, 0);
        return near(total, 596, 0.01) && 192 + total + 16 + 10 <= 844;
    }
}
