package app.dinacharya.wallpaper;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * When the sun rises and sets, worked out on the phone (the formulas of the NOAA solar calculator, good to about a minute): nothing is asked
 * from anywhere. Also a rough place for people who have not given theirs: the time zone of the phone says about where that is.
 */
public final class SunTimes {
    private SunTimes() {
    }

    private static final long MIN = 60000L, DAY = 86400000L;

    /** Sunrise, solar noon and sunset (milliseconds) of the day {@code now} is in, in the time zone {@code tz}. */
    public static final class Day {
        public long rise, noon, set;
        /** The sun does not set today (+1) or does not rise (-1), near the poles; 0 on any usual day. */
        public int polar;
    }

    public static Day of(long now, TimeZone tz, double lat, double lon) {
        Calendar local = Calendar.getInstance(tz);
        local.setTimeInMillis(now);
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        long midnight = utc.getTimeInMillis();
        double[] s = sun(midnight + DAY / 2 - Math.round(lon * 4 * MIN));   // near solar noon of that date
        Day d = new Day();
        d.noon = midnight + Math.round((720.0 - 4.0 * lon - s[1]) * MIN);
        double la = Math.toRadians(Math.max(-89.0, Math.min(89.0, lat)));
        double x = Math.cos(Math.toRadians(90.833)) / (Math.cos(la) * Math.cos(s[0])) - Math.tan(la) * Math.tan(s[0]);
        if (x > 1) {
            d.polar = -1;
            d.rise = d.set = d.noon;
        } else if (x < -1) {
            d.polar = 1;
            d.rise = d.noon - DAY / 2;
            d.set = d.noon + DAY / 2;
        } else {
            long half = Math.round(Math.toDegrees(Math.acos(x)) * 4.0 * MIN);
            d.rise = d.noon - half;
            d.set = d.noon + half;
        }
        return d;
    }

    /** {declination in radians, equation of time in minutes} at a moment. */
    private static double[] sun(long ms) {
        double t = (ms / (double) DAY + 2440587.5 - 2451545.0) / 36525.0;   // centuries since 2000
        double l0 = (280.46646 + t * (36000.76983 + t * 0.0003032)) % 360.0;
        double m = Math.toRadians(357.52911 + t * (35999.05029 - 0.0001537 * t));
        double e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t);
        double c = Math.sin(m) * (1.914602 - t * (0.004817 + 0.000014 * t)) + Math.sin(2 * m) * (0.019993 - 0.000101 * t) + Math.sin(3 * m) * 0.000289;
        double om = Math.toRadians(125.04 - 1934.136 * t);
        double app = Math.toRadians(l0 + c - 0.00569 - 0.00478 * Math.sin(om));
        double ob = Math.toRadians(23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0 + 0.00256 * Math.cos(om));
        double dec = Math.asin(Math.sin(ob) * Math.sin(app));
        double y = Math.tan(ob / 2) * Math.tan(ob / 2);
        double l = Math.toRadians(l0);
        double eq = 4.0 * Math.toDegrees(y * Math.sin(2 * l) - 2 * e * Math.sin(m) + 4 * e * y * Math.sin(m) * Math.cos(2 * l)
                - 0.5 * y * y * Math.sin(4 * l) - 1.25 * e * e * Math.sin(2 * m));
        return new double[]{dec, eq};
    }

    // The middle of where most people of a time zone live. Only for the zones the app is mostly used in.
    private static final Object[][] ZONES = {
            {"Asia/Kolkata", 23.0, 79.0}, {"Asia/Calcutta", 23.0, 79.0}, {"Asia/Dhaka", 23.8, 90.4}, {"Asia/Kathmandu", 27.7, 85.3},
            {"Asia/Karachi", 30.0, 71.0}, {"Asia/Colombo", 7.0, 80.0}, {"Asia/Dubai", 25.0, 55.2}, {"Asia/Riyadh", 24.7, 46.7},
            {"Asia/Jakarta", -6.8, 108.0}, {"Asia/Singapore", 1.35, 103.8}, {"Asia/Kuala_Lumpur", 3.1, 101.7}, {"Asia/Manila", 14.6, 121.0},
            {"Asia/Tokyo", 35.7, 138.0}, {"Asia/Shanghai", 31.0, 115.0}, {"Europe/London", 52.5, -1.5}, {"Europe/Paris", 47.5, 2.5},
            {"Europe/Berlin", 51.0, 10.0}, {"Europe/Madrid", 40.4, -3.7}, {"Europe/Rome", 42.5, 12.5}, {"Europe/Lisbon", 39.5, -8.5},
            {"Europe/Moscow", 55.7, 40.0}, {"Africa/Cairo", 30.0, 31.2}, {"Africa/Lagos", 7.5, 5.0}, {"Africa/Nairobi", -1.0, 37.0},
            {"Africa/Johannesburg", -27.0, 28.0}, {"America/New_York", 39.0, -77.0}, {"America/Chicago", 38.0, -91.0}, {"America/Denver", 39.7, -106.0},
            {"America/Los_Angeles", 37.0, -120.0}, {"America/Mexico_City", 19.8, -100.0}, {"America/Bogota", 4.7, -74.5}, {"America/Lima", -12.0, -77.0},
            {"America/Sao_Paulo", -21.5, -46.0}, {"America/Argentina/Buenos_Aires", -34.0, -60.0}, {"Australia/Sydney", -33.8, 150.5},
            {"Australia/Melbourne", -37.8, 145.0},
    };

    /** About where a phone in the time zone {@code tz} is: {latitude, longitude}. */
    public static double[] guess(TimeZone tz) {
        String id = tz.getID();
        for (Object[] z : ZONES) if (z[0].equals(id)) return new double[]{(Double) z[1], (Double) z[2]};
        // any other zone: as far east as its clock says, on a mild latitude north or south of the equator
        double lon = Math.max(-179.0, Math.min(179.0, tz.getRawOffset() / 240000.0));
        boolean south = id.startsWith("Australia/") || id.startsWith("Pacific/Auckland") || id.startsWith("Antarctica/");
        return new double[]{south ? -30.0 : 25.0, lon};
    }
}
