package app.dinacharya.wallpaper;

import java.nio.charset.StandardCharsets;

/** The numbers of the sun arc layout: the arc and where the sun is on it, the rail's spacing, and the kept choice of layout. */
public class SunRulesTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    static boolean ordered() {
        for (int n = 0; n <= 14; n++) for (int focus = -1; focus < n; focus++) for (int max = 1; max <= 12; max++) for (int k = 0; k < 2; k++) {
            int[] v = SunRules.visible(n, focus, k == 1, max);
            if (v.length > Math.max(1, max) || (n > 0 && v.length == 0)) return false;
            for (int i = 1; i < v.length; i++) if (v[i] <= v[i - 1]) return false;
            if (focus >= 0 && n > 0 && max >= 2) {
                boolean has = false;
                for (int x : v) if (x == focus) has = true;
                if (!has) return false;
            }
        }
        return true;
    }

    public static void main(String[] args) {
        // the arc: its ends 171 either side of the middle, rising 51 over them
        float endY = 200f;
        ok("the arc starts and ends 171 from the middle line", near(SunRules.arcX(0f), 195 - 171, 0.01) && near(SunRules.arcX(1f), 195 + 171, 0.01));
        ok("the ends are at the height given", near(SunRules.arcY(0f, endY), endY, 0.01) && near(SunRules.arcY(1f, endY), endY, 0.01));
        ok("the middle of the arc is in the middle and 51 higher", near(SunRules.arcX(0.5f), 195, 0.01) && near(SunRules.arcY(0.5f, endY), endY - 51, 0.01));
        boolean up = true;
        for (int i = 0; i < 100; i++) if (SunRules.arcX((i + 1) / 100f) <= SunRules.arcX(i / 100f)) up = false;
        ok("the arc only ever goes to the right", up);
        ok("the arc is the same on both sides of the middle", near(SunRules.arcY(0.25f, endY), SunRules.arcY(0.75f, endY), 0.01));

        // the sun
        ok("the sun is at the left end at 06:00 and the right end at 18:00", SunRules.dayFraction(360) == 0f && SunRules.dayFraction(1080) == 1f);
        ok("it is half way at noon", near(SunRules.dayFraction(720), 0.5, 0.0001));
        ok("at 09:24 (the design's picture) it is a little over a quarter of the way", near(SunRules.dayFraction(9 * 60 + 24), 0.2833, 0.001));
        ok("it waits at an end before sunrise and after sunset", SunRules.dayFraction(0) == 0f && SunRules.dayFraction(1439) == 1f);
        ok("it is up from 06:00 to 18:00 and down outside", SunRules.sunUp(360) && SunRules.sunUp(900) && SunRules.sunUp(1080)
                && !SunRules.sunUp(359) && !SunRules.sunUp(1081) && !SunRules.sunUp(0));

        // the rail
        ok("six entries have the design's distance of 58.3 when there is room", near(SunRules.pitch(6, 400f), 58.3, 0.001));
        ok("a long day is packed closer, never closer than 36", near(SunRules.pitch(10, 270f), 36, 0.001) && near(SunRules.pitch(10, 100f), 36, 0.001));
        ok("an in-between day shares the room", near(SunRules.pitch(8, 322f), 46, 0.001));
        ok("one entry has the usual distance", near(SunRules.pitch(1, 50f), 58.3, 0.001) && near(SunRules.pitch(0, 50f), 58.3, 0.001));
        ok("the number of entries that fit is what the least distance allows", SunRules.maxRows(0f) == 1 && SunRules.maxRows(35f) == 1
                && SunRules.maxRows(36f) == 2 && SunRules.maxRows(360f) == 11);
        ok("a day that fits shows all of it", java.util.Arrays.equals(SunRules.visible(6, 3, true, 8), new int[]{0, 1, 2, 3, 4, 5})
                && java.util.Arrays.equals(SunRules.visible(8, 7, false, 8), new int[]{0, 1, 2, 3, 4, 5, 6, 7}));
        ok("a day too long for the room loses the finished ones from long ago first",
                java.util.Arrays.equals(SunRules.visible(10, 6, true, 8), new int[]{2, 3, 4, 5, 6, 7, 8, 9}));
        ok("then the slots late in the day go, and the night (the last slot) stays",
                java.util.Arrays.equals(SunRules.visible(10, 1, true, 6), new int[]{0, 1, 2, 3, 4, 9}));
        ok("with no night at the end the last slot goes instead", java.util.Arrays.equals(SunRules.visible(10, 1, false, 6), new int[]{0, 1, 2, 3, 4, 5}));
        ok("the slot going on and the one before it stay", java.util.Arrays.equals(SunRules.visible(10, 5, true, 3), new int[]{4, 5, 9}));
        ok("the slot going on stays even when only one fits", java.util.Arrays.equals(SunRules.visible(10, 5, true, 1), new int[]{5}));
        ok("what is shown is always in the order of the day and never more than fits", ordered());
        ok("no slots, no rows", SunRules.visible(0, -1, false, 5).length == 0);
        ok("every entry that is shown fits: the last is no further than the room", near(SunRules.pitch(11, 360f) * 10, 360f, 0.01));

        // the picture's numbers
        ok("the rail is at 27.2 and the words at 43.6", SunRules.RAIL_X == 27.2f && SunRules.TEXT_X == 43.6f);
        ok("the type: the clock 62 (the written spec), the date 14, a time 13, a name 15", SunRules.CLOCK_SIZE == 62f && SunRules.DATE_SIZE == 14f
                && SunRules.TIME_SIZE == 13f && SunRules.TITLE_SIZE == 15f);
        ok("the pill is 44 high and 24 from the right edge", SunRules.PILL_H == 44f && SunRules.PILL_RIGHT_GAP == 24f);
        ok("the pill's 24 bars fit in its track", near(23 * SunRules.BAR_STEP + SunRules.BAR_W, 47.2, 0.001));

        // the choice of layout
        ok("there are two layouts, and the timeline is the default", SunRules.LAYOUT_COUNT == 2 && SunRules.LAYOUT_DEFAULT == SunRules.TIMELINE
                && SunRules.LAYOUT_NAMES.length == 2 && SunRules.LAYOUT_NAMES[1].equals("Sun arc"));
        ok("only the two layouts are valid", SunRules.validLayout(0) && SunRules.validLayout(1) && !SunRules.validLayout(2) && !SunRules.validLayout(-1));
        for (int l = 0; l < SunRules.LAYOUT_COUNT; l++) {
            ok("layout " + l + " survives the trip through a backup", SunRules.fromBackup(SunRules.backupText(l)) == l);
        }
        ok("a backup made before the layout existed has none, so this phone's choice stays", SunRules.fromBackup(null) == -1);
        ok("text that is not a layout is ignored", SunRules.fromBackup("".getBytes(StandardCharsets.UTF_8)) == -1
                && SunRules.fromBackup("sun".getBytes(StandardCharsets.UTF_8)) == -1 && SunRules.fromBackup("2".getBytes(StandardCharsets.UTF_8)) == -1
                && SunRules.fromBackup("-1".getBytes(StandardCharsets.UTF_8)) == -1);
        ok("an unknown layout is written as the default", SunRules.fromBackup(SunRules.backupText(9)) == SunRules.LAYOUT_DEFAULT);
        ok("the backup file is under prefs/ (which the archive accepts) and its key does not clash with the look's",
                SunRules.BACKUP_FILE.startsWith("prefs/") && !SunRules.BACKUP_FILE.equals(DaySky.BACKUP_FILE) && !SunRules.K_LAYOUT.equals(DaySky.K_STYLE));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
