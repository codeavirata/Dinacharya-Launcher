package app.dinacharya.wallpaper;

/**
 * The rounds of a session that a circle studies together, and how the clock of a tile is written. The same rules as phase() on the server
 * (server/src/circle.js). Times are milliseconds. Uses no Android classes.
 */
public final class LiveTimer {
    public static final int BEFORE = 0, STUDY = 1, BREAK = 2, OVER = 3;
    private static final long MIN = 60000L;

    public final long start;
    public final int study, rest, rounds;

    public LiveTimer(long start, int study, int rest, int rounds) {
        this.start = start;
        this.study = Math.max(1, study);
        this.rest = Math.max(0, rest);
        this.rounds = Math.max(1, rounds);
    }

    public long end() {
        return start + (rounds * (long) study + (rounds - 1L) * rest) * MIN;
    }

    public int phase(long now) {
        if (now < start) return BEFORE;
        if (now >= end()) return OVER;
        return (now - start) % ((study + rest) * MIN) < study * MIN ? STUDY : BREAK;
    }

    /** When the present phase ends: the next moment something changes. After the end it is the end. */
    public long next(long now) {
        if (now < start) return start;
        if (now >= end()) return end();
        long round = (now - start) / ((study + rest) * MIN), at = start + round * (study + rest) * MIN + study * MIN;
        return now < at ? at : at + rest * MIN;
    }

    /** Milliseconds of study in its rounds between two moments; the breaks do not count. */
    public long studied(long from, long to) {
        long sum = 0;
        for (int i = 0; i < rounds; i++) {
            long a = start + i * (study + rest) * MIN;
            sum += Math.max(0, Math.min(to, a + study * MIN) - Math.max(from, a));
        }
        return sum;
    }

    /** Which round it is, from 1. */
    public int round(long now) {
        if (now < start) return 1;
        return (int) Math.min(rounds, (now - start) / ((study + rest) * MIN) + 1);
    }

    /** "42:10", or "1:18:05" from an hour on. */
    public static String clock(long seconds) {
        long s = Math.max(0, seconds), h = s / 3600;
        String tail = two(s / 60 % 60) + ":" + two(s % 60);
        return h > 0 ? h + ":" + tail : s / 60 + ":" + two(s % 60);
    }

    /** Minutes that are left, rounded up, so it never says 0 while something still runs. */
    public static int minutesLeft(long until, long now) {
        return (int) Math.max(0, (until - now + MIN - 1) / MIN);
    }

    public static String length(int minutes) {
        return minutes < 60 ? minutes + "m" : minutes / 60 + "h " + minutes % 60 + "m";
    }

    private static String two(long v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }
}
