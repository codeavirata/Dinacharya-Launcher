package app.dinacharya.wallpaper;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The time and the date as the Simple wallpaper writes them. Uses no Android classes. */
public final class CalmClock {
    private CalmClock() {
    }

    /** "7:05" on a 12-hour clock (no am or pm, so the line stays quiet), "07:05" on a 24-hour clock. */
    public static String time(long ms, ZoneId zone, boolean h24) {
        ZonedDateTime t = Instant.ofEpochMilli(ms).atZone(zone);
        int h = t.getHour();
        int m = t.getMinute();
        if (!h24) {
            h = h % 12;
            if (h == 0) h = 12;
            return h + ":" + (m < 10 ? "0" : "") + m;
        }
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    /** "Monday, 21 December", in the language given. */
    public static String date(long ms, ZoneId zone, Locale locale) {
        return DateTimeFormatter.ofPattern("EEEE, d MMMM", locale).format(Instant.ofEpochMilli(ms).atZone(zone));
    }

    /** The first moment after {@code ms} when the minute changes, so the wallpaper is drawn again exactly then. */
    public static long nextMinute(long ms) {
        return ms - (ms % 60000L) + 60000L;
    }
}
