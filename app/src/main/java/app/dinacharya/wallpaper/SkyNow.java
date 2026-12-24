package app.dinacharya.wallpaper;

import java.util.TimeZone;

/**
 * The sky over the person at one minute: where the sun or the moon is, how far the night has come, and the weather. It is what the wallpapers
 * that follow the day are drawn from. No drawing here and nothing from Android, so it can be tested on its own.
 */
public final class SkyNow {
    public static final int CLEAR = 0, FAIR = 1, CLOUDY = 2, RAIN = 3, HEAVY_RAIN = 4, THUNDER = 5, FOG = 6, SNOW = 7;
    /** The words the server uses for them, in the same order. */
    private static final String[] CODES = {"clear", "fair", "cloudy", "rain", "heavyrain", "thunder", "fog", "snow"};
    /** The words on the home screen. */
    public static final String[] WORDS = {"Clear sky", "Partly cloudy", "Cloudy", "Rain", "Heavy rain", "Thunderstorm", "Fog", "Snow"};

    /** The sun is over the horizon. */
    public boolean up;
    /** It is on its way up: before noon (or, at night, after midnight). */
    public boolean rising;
    /** How far the sun is from rising (0) to setting (1); at night 0 or 1, where it waits. */
    public float sun;
    /** How far the night is from sunset (0) to sunrise (1), which is where the moon stands; 0 by day. */
    public float moon;
    /** How high the sun is, 0 at the horizon and 1 at noon. */
    public float high;
    /** How dark the sky is: 0 by day and at sunset, 1 from three quarters of an hour after it. */
    public float night;
    public int weather = CLEAR;
    /** Degrees Celsius; NaN when not known. */
    public float temp = Float.NaN;
    /** The weather is known (not only the sun). */
    public boolean known;

    private static final long DAY = 86400000L;
    /** How long it takes to get dark after sunset. */
    static final long DUSK_MS = 45 * 60000L;

    /** The sky at {@code now} over a place. The weather is clear until {@link #weather(String, long)} is asked. */
    public static SkyNow at(long now, TimeZone tz, double lat, double lon) {
        SkyNow s = new SkyNow();
        SunTimes.Day d = SunTimes.of(now, tz, lat, lon);
        s.up = d.polar > 0 || d.polar == 0 && now >= d.rise && now < d.set;
        s.rising = now < d.noon;
        if (s.up) {
            s.sun = DaySky.clamp((now - d.rise) / (float) Math.max(1L, d.set - d.rise), 0f, 1f);
            s.high = (float) Math.max(0.0, Math.sin(Math.PI * s.sun));
            return s;
        }
        s.sun = s.rising ? 0f : 1f;
        if (d.polar < 0) {
            s.night = 1f;
            s.moon = 0.5f;
            return s;
        }
        SunTimes.Day other = SunTimes.of(s.rising ? now - DAY : now + DAY, tz, lat, lon);
        long from = s.rising ? other.set : d.set, to = s.rising ? d.rise : other.rise;
        s.moon = DaySky.clamp((now - from) / (float) Math.max(1L, to - from), 0f, 1f);
        s.night = DaySky.clamp(Math.min(now - from, to - now) / (float) DUSK_MS, 0f, 1f);
        return s;
    }

    /**
     * Takes the weather of {@code now} from a forecast as the server writes it: "seconds,word,degrees" for each hour, with ";" between them.
     * An hour lasts until the next one, and the last one for an hour and a half. Anything that cannot be read is passed over.
     */
    public SkyNow weather(String hours, long now) {
        if (hours == null || hours.isEmpty()) return this;
        long best = -1;
        int kind = 0;
        float t = Float.NaN;
        for (String h : hours.split(";")) {
            String[] f = h.split(",");
            if (f.length < 3) continue;
            try {
                long at = Long.parseLong(f[0].trim()) * 1000L;
                int k = code(f[1].trim());
                float deg = Float.parseFloat(f[2].trim());
                if (k < 0 || at > now || at <= best || Float.isNaN(deg) || deg < -90f || deg > 65f) continue;
                best = at;
                kind = k;
                t = deg;
            } catch (NumberFormatException e) {
                // the next hour may be fine
            }
        }
        if (best < 0 || now - best > 90 * 60000L) return this;
        weather = kind;
        temp = t;
        known = true;
        return this;
    }

    static int code(String word) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(word)) return i;
        return -1;
    }

    /**
     * The temperature in whole degrees, as people of a country write it. Phones outside the United States are often left on "English (United States)",
     * so Fahrenheit also needs a time zone of America or the Pacific.
     */
    public static String degrees(float celsius, String country, String zone) {
        boolean near = zone != null && (zone.startsWith("America/") || zone.startsWith("Pacific/") || zone.startsWith("US/"));
        boolean f = near && country != null && " US BS BZ KY PW LR FM MH ".contains(" " + country + " ");
        long v = Math.round(f ? celsius * 9.0 / 5.0 + 32.0 : celsius);
        return v + "°";
    }

    public boolean wet() {
        return weather == RAIN || weather == HEAVY_RAIN || weather == THUNDER;
    }

    /** How much of the sun or moon is seen through the weather, 0 to 1. */
    public float through() {
        switch (weather) {
            case CLEAR: return 1f;
            case FAIR: return 0.9f;
            case CLOUDY: return 0.5f;
            case FOG: return 0.35f;
            case SNOW: return 0.2f;
            default: return 0f;
        }
    }

    /** How grey the weather makes the sky, 0 to 1. */
    public float grey() {
        switch (weather) {
            case CLEAR: return 0f;
            case FAIR: return 0.08f;
            case CLOUDY: return 0.36f;
            case RAIN: return 0.60f;
            case HEAVY_RAIN: return 0.72f;
            case THUNDER: return 0.80f;
            case FOG: return 0.55f;
            default: return 0.50f;   // snow
        }
    }

    /** How far through its day Day sky's and Scenic's sun is (see {@link DaySky#tod}): their own dawn and dusk stand at 0.03 and 0.93. */
    float tod() {
        return 0.03f + 0.9f * sun;
    }
}
