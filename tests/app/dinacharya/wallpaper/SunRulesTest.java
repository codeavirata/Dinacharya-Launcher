package app.dinacharya.wallpaper;

/** The numbers of the sun arc layout: the arc and where the sun is on it, the rail's spacing, and which look draws it. */
public class SunRulesTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    static boolean fits() {
        for (int a = 0; a <= 700; a += 7) for (int lines = 0; lines <= 11; lines++) for (int rows = 0; rows <= 14; rows++) for (int k = 0; k < 2; k++) {
            boolean card = k == 1;
            int[] f = SunRules.fit(a, card, lines, rows);
            if (f[0] < 0 || f[1] < 0 || f[0] > rows || f[1] > lines) return false;
            float row = SunRules.row(a, card, f[1], f[0]);
            if (row < SunRules.MIN_ROW - 0.01f || row > SunRules.ROW + 0.01f) return false;
            boolean least = card ? f[0] == 0 && f[1] == 0 : f[0] <= 1;
            if (!least && SunRules.need(card, f[1], f[0], row) > a + 0.05f) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        // the arc: its ends 165 either side of the middle
        float endY = 320f, rise = SunRules.rise(867f);
        ok("the arc starts and ends 165 from the middle line", near(SunRules.arcX(0f), 30, 0.01) && near(SunRules.arcX(1f), 360, 0.01));
        ok("the ends are at the height given", near(SunRules.arcY(0f, endY, rise), endY, 0.01) && near(SunRules.arcY(1f, endY, rise), endY, 0.01));
        ok("the middle of the arc is in the middle and as high as it rises", near(SunRules.arcX(0.5f), 195, 0.01) && near(SunRules.arcY(0.5f, endY, rise), endY - rise, 0.01));
        ok("it rises about 205 on a usual screen, less on a short one, never more than 210", near(rise, 205, 0.2) && SunRules.rise(690f) < 165f && SunRules.rise(1200f) == 210f);
        ok("the top of the arc and the sun on it stay clear of the status bar", 690f * SunRules.ARC_END - SunRules.rise(690f) - SunRules.SUN_R > 60f
                && 867f * SunRules.ARC_END - rise - SunRules.SUN_R > 60f);
        boolean up = true;
        for (int i = 0; i < 100; i++) if (SunRules.arcX((i + 1) / 100f) <= SunRules.arcX(i / 100f)) up = false;
        ok("the arc only ever goes to the right", up);
        ok("the arc is the same on both sides of the middle", near(SunRules.arcY(0.25f, endY, rise), SunRules.arcY(0.75f, endY, rise), 0.01));

        // the sun: from waking up to bedtime, whenever that is
        ok("the sun is at the left end on waking up and at the right end at bedtime", SunRules.dayFraction(300, 300, 1245) == 0f && SunRules.dayFraction(1245, 300, 1245) == 1f);
        ok("it is half way in the middle of the day", near(SunRules.dayFraction(770, 300, 1240), 0.5, 0.0001));
        ok("it waits at an end before and after", SunRules.dayFraction(100, 300, 1245) == 0f && SunRules.dayFraction(1400, 300, 1245) == 1f);
        ok("a day that goes past midnight works the same", near(SunRules.dayFraction(1440, 600, 1560), 0.875, 0.0001));
        ok("a day with no length does not break it", SunRules.dayFraction(500, 400, 400) == 0f);
        ok("it is up from waking up to bedtime and down outside", SunRules.sunUp(300, 300, 1245) && SunRules.sunUp(1245, 300, 1245)
                && !SunRules.sunUp(299, 300, 1245) && !SunRules.sunUp(1246, 300, 1245));

        // the day under the arc
        ok("a usual screen shows the card and six rows", java.util.Arrays.equals(SunRules.fit(400f, true, 0, 12), new int[]{6, 0}));
        ok("with no slot going on there is one row more", java.util.Arrays.equals(SunRules.fit(400f, false, 0, 12), new int[]{7, 0}));
        ok("to-dos take the room of the rows, and two rows stay", java.util.Arrays.equals(SunRules.fit(400f, true, 8, 12), new int[]{3, 8})
                && SunRules.fit(260f, true, 8, 12)[0] == 2);
        ok("whatever the room, what is shown fits in it", fits());

        // the lock screen: kept with the routine, and an older routine has the usual room
        Routine r = Routine.parse(Routine.sample().serialize());
        ok("a routine with nothing said makes the usual room for the phone's clock", r.lockPct == Routine.LOCK_PCT);
        r.lockPct = 45;
        ok("another room is kept", Routine.parse(r.serialize()).lockPct == 45);
        r.lockPct = 0;
        ok("and so is none", Routine.parse(r.serialize()).lockPct == 0 && r.copyLook().lockPct == 0);

        // the layout is the look: "Fluid Horizon" is the timeline, "Fluid Horizon, Sun arc" is the sun arc, and nothing else is a layout
        ok("the timeline look draws the timeline", SunRules.layoutOf(DaySky.FLUID) == SunRules.TIMELINE);
        ok("the sun arc look draws the sun arc", SunRules.layoutOf(DaySky.FLUID_SUN) == SunRules.SUN_ARC);
        ok("every other look draws the timeline layout (it is only used by the Fluid looks)", SunRules.layoutOf(DaySky.SIMPLE) == SunRules.TIMELINE
                && SunRules.layoutOf(DaySky.DAY) == SunRules.TIMELINE && SunRules.layoutOf(DaySky.SCENIC) == SunRules.TIMELINE);

        // a phone that chose the sun arc as a layout setting (builds 109 and 110) keeps it as a look
        ok("Fluid Horizon with the old sun arc layout becomes the sun arc look", SunRules.fromOldLayout(DaySky.FLUID, SunRules.SUN_ARC) == DaySky.FLUID_SUN);
        ok("Fluid Horizon with the old timeline layout stays Fluid Horizon", SunRules.fromOldLayout(DaySky.FLUID, SunRules.TIMELINE) == DaySky.FLUID);
        ok("any other look is left alone, whatever the old layout was", SunRules.fromOldLayout(DaySky.SIMPLE, SunRules.SUN_ARC) == DaySky.SIMPLE
                && SunRules.fromOldLayout(DaySky.DAY, SunRules.SUN_ARC) == DaySky.DAY && SunRules.fromOldLayout(DaySky.SCENIC, SunRules.SUN_ARC) == DaySky.SCENIC);
        ok("the old layout's key does not clash with the look's", !SunRules.OLD_LAYOUT_KEY.equals(DaySky.K_STYLE));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
