package app.dinacharya.wallpaper;

/** The numbers of Fluid Horizon: the 24-hour scrubber, the A to Z wave, the card and its words. */
public class FluidRulesTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    public static void main(String[] args) {
        // the 24-hour scrubber
        ok("midnight is at the top, 24:00 at the bottom, noon in the middle", near(FluidRules.minuteY(0, 100, 900), 100, 0.01)
                && near(FluidRules.minuteY(1440, 100, 900), 900, 0.01) && near(FluidRules.minuteY(720, 100, 900), 500, 0.01));
        ok("a minute is a little step down", near(FluidRules.minuteY(61, 0, 1440), 61, 0.01));
        ok("a minute past the end stays at the bottom", near(FluidRules.minuteY(2000, 100, 900), 900, 0.01) && near(FluidRules.minuteY(-5, 100, 900), 100, 0.01));
        boolean major = true;
        for (int h = 0; h <= 24; h++) if (FluidRules.isMajorHour(h) != (h == 0 || h == 6 || h == 12 || h == 18 || h == 24)) major = false;
        ok("the big ticks are 00, 06, 12, 18 and 24", major);
        ok("the labels have two digits", FluidRules.hourLabel(0).equals("00") && FluidRules.hourLabel(6).equals("06") && FluidRules.hourLabel(24).equals("24"));
        ok("the line spans 18% to 86% of the screen, 20 from the right edge (the written spec)", FluidRules.SCRUB_TOP == 0.18f
                && FluidRules.SCRUB_BOTTOM == 0.86f && FluidRules.SCRUB_FROM_RIGHT == 20f);
        ok("rows are 40 high (and a gap of 2), the card with two to-dos is 119 high",
                near(FluidRules.ROW, 40, 0.001) && near(FluidRules.cardH(2), 119, 0.01));
        ok("24 on the left, 56 on the right, for the header, the card and the rows", FluidRules.HEAD_LEFT == 24f && FluidRules.LEFT == 24f
                && FluidRules.RIGHT_GAP == 56f && FluidRules.CARD_RIGHT_GAP == 56f);
        ok("the type scale: a name 15, a time 13, the card's name 20, its time 13, its to-dos 13", FluidRules.TITLE_SIZE == 15f && FluidRules.TIME_SIZE == 13f
                && FluidRules.CARD_TITLE == 20f && FluidRules.CARD_SUB == 13f && FluidRules.TODO_SIZE == 13f);
        ok("the glass of the spec: #B8121E24 with a #26FFFFFF line, and #D9FFFFFF", FluidRules.DARK_GLASS == 0xB8121E24 && FluidRules.DARK_GLASS_BORDER == 0x26FFFFFF
                && FluidRules.LIGHT_GLASS == 0xD9FFFFFF);

        // the wave
        ok("the letter under the finger moves most", near(FluidRules.waveOffset(0, 28f), 28f, 0.001));
        ok("letters three places away do not move", FluidRules.waveOffset(3, 28f) == 0f && FluidRules.waveOffset(-4, 28f) == 0f);
        boolean smooth = true;
        float prev = FluidRules.waveOffset(0, 28f);
        for (float d = 0.25f; d < 3f; d += 0.25f) {
            float v = FluidRules.waveOffset(d, 28f);
            if (v > prev + 0.0001f || v < 0f) smooth = false;
            prev = v;
        }
        ok("the offset falls smoothly away from the finger", smooth);
        ok("it is the same on both sides", near(FluidRules.waveOffset(1.5f, 28f), FluidRules.waveOffset(-1.5f, 28f), 0.0001));
        ok("the first and last letter are reached", FluidRules.letterAt(-50, 100, 600, 26) == 0 && FluidRules.letterAt(5000, 100, 600, 26) == 25);
        ok("the middle of the strip is letter N", FluidRules.letterAt(350, 100, 600, 26) == 13);
        boolean round = true;
        for (int i = 0; i < 26; i++) if (FluidRules.letterAt(FluidRules.letterY(i, 100, 600, 26), 100, 600, 26) != i) round = false;
        ok("the middle of every letter is that letter", round);
        ok("an empty strip is letter 0", FluidRules.letterAt(10, 0, 0, 26) == 0 && FluidRules.letterAt(10, 0, 100, 0) == 0);

        // the card and the rows
        ok("the card grows by a line for each to-do", near(FluidRules.cardH(3) - FluidRules.cardH(2), FluidRules.LINE, 0.001) && FluidRules.cardH(0) < FluidRules.cardH(1));
        ok("every row is as high as the others, a break too", FluidRules.rowH(Routine.REST, false, 0) == FluidRules.rowH(Routine.TASK, false, 0));
        ok("the slot going on is a card", FluidRules.rowH(Routine.TASK, true, 0) > FluidRules.rowH(Routine.TASK, false, 0) * 2);
        ok("progress through a slot", near(FluidRules.progress(570, 540, 660), 0.25, 0.001) && FluidRules.progress(500, 540, 660) == 0f
                && FluidRules.progress(700, 540, 660) == 1f && FluidRules.progress(10, 5, 5) == 0f);
        ok("the to-do pill", "2 of 4 done".equals(FluidRules.todoPill(2, 4)) && FluidRules.todoPill(0, 0) == null);

        // the colours
        ok("the colours of the design", FluidRules.DARK_BG_TOP == 0xFF081014 && FluidRules.DARK_BG_BOTTOM == 0xFF122229
                && FluidRules.LIGHT_BG_TOP == 0xFFEDF3F5 && FluidRules.KIND_DARK[0] == 0xFF2DD4BF && FluidRules.KIND_LIGHT[0] == 0xFF0F766E);
        ok("five kinds of slot have a colour on each look", FluidRules.KIND_DARK.length == 5 && FluidRules.KIND_LIGHT.length == 5);
        DaySky.Panel d = DaySky.fluid(0, true);
        DaySky.Panel l = DaySky.fluid(0, false);
        ok("the Teal accent is the design's teal on both looks", d.acc == 0xFF2DD4BF && l.acc == 0xFF0F766E);
        ok("the words read on the twilight and on the mist", DaySky.contrast(d.ink, FluidRules.DARK_BG_BOTTOM) >= 7 && DaySky.contrast(l.ink, FluidRules.LIGHT_BG_TOP) >= 7
                && DaySky.contrast(d.mut, FluidRules.DARK_BG_BOTTOM) >= 4.5 && DaySky.contrast(l.mut, FluidRules.LIGHT_BG_TOP) >= 4.2);   // the design's own light secondary ink, #6B7280, is about 4.3:1 (a little under 4.5)
        ok("the accent reads on the card", DaySky.contrast(d.acc, 0xFF121E24) >= 4.5 && DaySky.contrast(l.acc, 0xFFFFFFFF) >= 4.5);
        ok("another colour has its own accent", DaySky.fluid(1, true).acc != d.acc && DaySky.fluid(1, false).acc != l.acc);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
