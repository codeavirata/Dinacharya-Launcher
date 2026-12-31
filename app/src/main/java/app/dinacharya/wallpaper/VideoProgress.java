package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.List;

/**
 * How far along the two videos are, and how many things were opened with videos lately. Each video watched to the end counts at once, so
 * stopping after one keeps it; it counts only for the day it was watched (the next morning the count starts again). The second video opens
 * the one thing the person asked for, for a day (see {@link DayPass}), and the count starts again. In any seven days {@link DayPass#WEEK}
 * things can be opened this way. Uses no Android classes.
 */
public final class VideoProgress {
    /** How many videos earn the pass. */
    public static final int NEED = DayPass.VIDEOS;
    /** The time the weekly number looks back over. */
    public static final long WEEK_MS = 7L * 24L * 3600000L;

    private VideoProgress() {
    }

    /** The videos counted towards the next pass: those kept for {@code today}, none for any other day. */
    public static int counted(String savedDay, int savedCount, String today) {
        if (savedDay == null || today == null || !savedDay.equals(today)) return 0;
        return Math.max(0, Math.min(NEED - 1, savedCount));
    }

    /** How many more videos the next pass needs. */
    public static int remaining(int counted) {
        return Math.max(1, NEED - Math.max(0, counted));
    }

    /** What the count is after one more video was watched to the end; {@link #NEED} means the pass is earned. */
    public static int after(int counted) {
        return Math.min(NEED, Math.max(0, counted) + 1);
    }

    /** True when that count earns the pass. */
    public static boolean earned(int counted) {
        return counted >= NEED;
    }

    /** What the button says: "Watch 2 videos" at first, then how many are left. */
    public static String buttonText(int counted) {
        int left = remaining(counted);
        return left == NEED ? "Watch " + NEED + " videos: open it for a day"
                : "Watch " + left + (left == 1 ? " more video" : " more videos") + ": open it for a day";
    }

    /** "1 of 2 videos watched today", or empty when none has been. */
    public static String progressText(int counted) {
        int c = Math.max(0, Math.min(NEED - 1, counted));
        return c == 0 ? "" : c + " of " + NEED + " videos watched today";
    }

    // ------------------------------------------------------------------ how many in a week

    /**
     * The times in a record ("ms,ms,ms") that lie less than seven days from {@code now}, the oldest first. A time ahead of now (the clock was
     * put back) counts too, but only within a week of it, so a wrong clock never closes the offer for good.
     */
    static List<Long> recent(String record, long now) {
        List<Long> out = new ArrayList<>();
        if (record == null) return out;
        for (String p : record.split(",")) {
            try {
                long t = Long.parseLong(p.trim());
                if (Math.abs(now - t) < WEEK_MS) out.add(t);
            } catch (NumberFormatException ignored) {
                // a bad piece is left out
            }
        }
        java.util.Collections.sort(out);
        return out;
    }

    /** The record after one more thing was opened at {@code now}. */
    public static String opened(String record, long now) {
        List<Long> l = recent(record, now);
        l.add(now);
        StringBuilder sb = new StringBuilder();
        for (long t : l) sb.append(sb.length() == 0 ? "" : ",").append(t);
        return sb.toString();
    }

    /** When the next thing may be opened: 0 for now, otherwise the moment the week has room again. */
    public static long nextAt(String record, long now) {
        List<Long> l = recent(record, now);
        return l.size() < DayPass.WEEK ? 0 : l.get(l.size() - DayPass.WEEK) + WEEK_MS;
    }
}
