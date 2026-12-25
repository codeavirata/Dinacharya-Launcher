package app.dinacharya.wallpaper;

import java.util.Calendar;
import java.util.TimeZone;

/** The sky that follows the sun and the weather: the times of the sun, where it stands, the forecast, and words that read in all of it. */
public class SkyTest {
    static int fails = 0;

    static void ok(String what, boolean good) {
        System.out.println((good ? "ok   " : "FAIL ") + what);
        if (!good) fails++;
    }

    static long at(String zone, int y, int m, int d, int h, int min) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(zone));
        c.clear();
        c.set(y, m - 1, d, h, min);
        return c.getTimeInMillis();
    }

    static boolean near(long ms, String zone, int y, int m, int d, int h, int min, int off) {
        return Math.abs(ms - at(zone, y, m, d, h, min)) <= off * 60000L;
    }

    static SkyNow delhi(int h, int min) {
        return SkyNow.at(at("Asia/Kolkata", 2026, 12, 24, h, min), TimeZone.getTimeZone("Asia/Kolkata"), 28.6, 77.2);
    }

    // the ranges of hills of Fluid Horizon, from the farthest to the nearest (FluidScene uses the same)
    static final int[] LAND_DARK = FluidRules.LAND_DARK, LAND_LIGHT = FluidRules.LAND_LIGHT;

    static double worst = 99;
    static String where = "";

    static void read(String what, int word, int ground) {
        double c = DaySky.contrast(word, ground | 0xFF000000);
        if (c < worst) {
            worst = c;
            where = what;
        }
    }

    static int over(int ground, int cloud) {
        return DaySky.mix(ground, cloud | 0xFF000000, (cloud >>> 24) / 255f);
    }

    public static void main(String[] a) {
        TimeZone ist = TimeZone.getTimeZone("Asia/Kolkata"), utc = TimeZone.getTimeZone("Europe/London");
        // --- known days: New Delhi on 24 December (7:11 AM, 5:30 PM), London at midsummer (4:43 AM, 9:21 PM), the equator at an equinox
        SunTimes.Day d = SunTimes.of(at("Asia/Kolkata", 2026, 12, 24, 1, 0), ist, 28.6139, 77.209);
        ok("the sun rises in New Delhi at 7:11 AM on 24 December", near(d.rise, "Asia/Kolkata", 2026, 12, 24, 7, 11, 2));
        ok("and sets at 5:30 PM", near(d.set, "Asia/Kolkata", 2026, 12, 24, 17, 30, 2));
        SunTimes.Day late = SunTimes.of(at("Asia/Kolkata", 2026, 12, 24, 23, 59), ist, 28.6139, 77.209);
        ok("the same whatever the hour it is asked", late.rise == d.rise && late.set == d.set);
        d = SunTimes.of(at("Europe/London", 2026, 6, 21, 12, 0), utc, 51.5074, -0.1278);
        ok("London at midsummer: 4:43 AM to 9:21 PM", near(d.rise, "Europe/London", 2026, 6, 21, 4, 43, 2) && near(d.set, "Europe/London", 2026, 6, 21, 21, 21, 2));
        d = SunTimes.of(at("UTC", 2026, 3, 20, 12, 0), TimeZone.getTimeZone("UTC"), 0, 0);
        ok("at an equinox the day on the equator is about twelve hours", Math.abs((d.set - d.rise) - 12 * 3600000L) < 10 * 60000L);
        ok("far north the sun stays up in June and down in December", SunTimes.of(at("UTC", 2026, 6, 21, 12, 0), TimeZone.getTimeZone("UTC"), 78, 15).polar == 1
                && SunTimes.of(at("UTC", 2026, 12, 21, 12, 0), TimeZone.getTimeZone("UTC"), 78, 15).polar == -1);
        double[] g = SunTimes.guess(ist);
        SunTimes.Day rough = SunTimes.of(at("Asia/Kolkata", 2026, 12, 24, 1, 0), ist, g[0], g[1]);
        ok("the guess from the time zone is within half an hour in New Delhi", near(rough.rise, "Asia/Kolkata", 2026, 12, 24, 7, 11, 30) && near(rough.set, "Asia/Kolkata", 2026, 12, 24, 17, 30, 30));
        ok("an unknown zone still gives a place", SunTimes.guess(TimeZone.getTimeZone("GMT+05:00"))[1] == 75.0);

        // --- the sky through a day
        ok("before sunrise it is night with the sun waiting in the east", !delhi(4, 0).up && delhi(4, 0).rising && delhi(4, 0).sun == 0f && delhi(4, 0).night == 1f);
        ok("in the morning the sun is up and rising", delhi(9, 0).up && delhi(9, 0).rising && delhi(9, 0).night == 0f);
        ok("it is highest at noon", delhi(12, 20).high > 0.999f);
        ok("in the evening it has set, and the sky darkens slowly", !delhi(17, 45).up && delhi(17, 45).night > 0f && delhi(17, 45).night < 0.5f && delhi(19, 0).night == 1f);
        ok("the moon crosses the sky from sunset to sunrise", delhi(18, 0).moon < 0.06f && Math.abs(delhi(0, 21).moon - 0.5f) < 0.02f && delhi(6, 50).moon > 0.95f);
        boolean smooth = true;
        for (int look = 0; look < 4; look++) for (int k = 0; k < 2; k++) for (int m = 1; m < 1440; m++) {
            if (k == 0 && m / 60 == 0) continue;   // in the small hours Light goes from dusk to dawn
            int[] x = SkyTones.sky(look, k == 1, delhi((m - 1) / 60, (m - 1) % 60)), y = SkyTones.sky(look, k == 1, delhi(m / 60, m % 60));
            for (int i = 0; i < 3; i++) for (int sh = 0; sh < 24; sh += 8) if (Math.abs(((x[i] >> sh) & 255) - ((y[i] >> sh) & 255)) > 6) smooth = false;
        }
        ok("the colours never jump from one minute to the next", smooth);

        // --- the forecast
        long now = at("Asia/Kolkata", 2026, 12, 24, 15, 20), hour = at("Asia/Kolkata", 2026, 12, 24, 15, 0) / 1000L;
        String f = (hour - 3600) + ",clear,21.0;" + hour + ",rain,19.6;" + (hour + 3600) + ",thunder,18.2";
        SkyNow s = delhi(15, 20).weather(f, now);
        ok("the hour that is going on is used", s.known && s.weather == SkyNow.RAIN && s.temp == 19.6f);
        ok("an old forecast is not", !delhi(15, 20).weather((hour - 7200) + ",rain,19.6", now).known);
        ok("nor one that has not begun", !delhi(15, 20).weather((hour + 3600) + ",rain,19.6", now).known);
        ok("nonsense is passed over", !delhi(15, 20).weather("x;;1,2;" + hour + ",lava,20;" + hour + ",rain,900;" + hour + ",rain,abc", now).known && !delhi(15, 20).weather(null, now).known);
        ok("degrees are written as the country does", SkyNow.degrees(19.6f, "IN", "Asia/Kolkata").equals("20°") && SkyNow.degrees(20f, "US", "America/New_York").equals("68°") && SkyNow.degrees(20f, "US", "Asia/Kolkata").equals("20°") && SkyNow.degrees(-0.4f, "IN", "Asia/Kolkata").equals("0°"));
        ok("every kind of weather has its words", SkyNow.WORDS.length == 8 && SkyNow.code("snow") == SkyNow.SNOW && SkyNow.code("heavyrain") == SkyNow.HEAVY_RAIN);

        // --- the words read, at every quarter of an hour, in every weather, in Light and in Dark
        int[][] ink = {{0xFF111827, 0xFFF1F5F9}, {0xFF3A1D33, 0xFFFFF3EA}, {0xFF0A1F44, 0xFFDCE7FB}, {0xFF171D1C, 0xFFDEE4E2}, {0xFF14213A, 0xFFF5F7FA}};
        for (int paint = 0; paint < Looks.COLOURS; paint++) for (int look = paint == 0 ? 0 : SkyTones.TWILIGHT; look < (paint == 0 ? 5 : SkyTones.TWILIGHT + 1); look++) for (int k = 0; k < 2; k++) for (int m = 0; m < 1440; m += 15) for (int w = 0; w < 8; w++) {
            SkyNow n = delhi(m / 60, m % 60);
            n.weather = w;
            boolean dark = k == 1;
            Looks.paint(Looks.TWILIGHT, (paint + Looks.TEAL) % Looks.COLOURS);
            int[] sky = SkyTones.sky(look, dark, n);
            int cl = SkyTones.cloud(look, dark, n), mut = SkyTones.quiet(look, dark);
            for (int i = 0; i < (look == SkyTones.SUNRISE || look == SkyTones.SUMMIT ? 2 : 3); i++) {
                String what = "look " + look + " colour " + Looks.painted(Looks.TWILIGHT) + (dark ? " dark" : " light") + " minute " + m + " weather " + w + " part " + i;
                read(what + " words", ink[look][k], sky[i]);
                read(what + " quiet words", mut, sky[i]);
                if (look == SkyTones.FLUID) for (int land : dark ? LAND_DARK : LAND_LIGHT) {
                    read(what + " quiet words on the land", mut, SkyTones.land(look, dark, n, land, 0.2f));
                }
                if (i < 2 && w > 0) read(what + " quiet words on a cloud", mut, over(sky[i], cl));
            }
        }
        ok("the words of the themes and of Fluid Horizon read in every light and weather (worst " + String.format("%.2f", worst) + ", " + where + ")", worst >= 4.5);
        worst = 99;
        for (int pal = 0; pal < 4; pal++) for (int m = 0; m < 1440; m += 15) for (int w = 0; w < 8; w++) {
            SkyNow n = delhi(m / 60, m % 60);
            n.weather = w;
            int[] sky = SkyTones.daySky(pal, n);
            read("palette " + pal + " minute " + m + " weather " + w, SkyTones.dayInk(pal, n), DaySky.mix(sky[0], sky[1], 0.5f));
        }
        ok("the large words of Day sky and Scenic read as well (worst " + String.format("%.2f", worst) + ", " + where + ")", worst >= 3.6);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
    }
}
