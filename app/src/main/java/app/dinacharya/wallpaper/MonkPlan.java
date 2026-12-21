package app.dinacharya.wallpaper;

/**
 * When Monk mode may start, how long it may last and when a slot asks about it. One rule keeps the 3 hours honest, however a run began (a slot
 * asked, or the person started it from the Home tab):
 * <ul>
 * <li>a run lasts {@value ZenRules#MAX_MIN} minutes at most, counted from when it really began (never from the slot's start, and a late answer never
 * runs past the slot's end);</li>
 * <li>there is one run at a time, and a run that is going on is never extended or started again by a slot that begins in the middle of it;</li>
 * <li>a new run can begin only {@value #GAP_MIN} minutes after the last one ended, so runs cannot be chained into a longer hold.</li>
 * </ul>
 * Uses no Android classes.
 */
public final class MonkPlan {
    /** The rest between two runs, in minutes. */
    public static final int GAP_MIN = 10;
    public static final long GAP_MS = GAP_MIN * 60000L;
    /** A slot with less than this left (after the rest) is not asked about: it is not worth a run. */
    public static final long MIN_MS = 5 * 60000L;
    /** The shortest run the person can start from the Home tab, and the longest: any whole number of minutes in between. */
    public static final int RUN_MIN = 1;
    public static final int RUN_MAX = ZenRules.MAX_MIN;
    public static final long RUN_MIN_MS = RUN_MIN * 60000L;

    /** What to do about a slot that is held by Monk mode. */
    public static final int NO = 0, ASK = 1, WAIT = 2;

    private MonkPlan() {
    }

    /** The earliest moment a new run may begin, given when the last one ended (0 when there was none). */
    public static long availableAt(long lastEndMs) {
        return lastEndMs > 0 ? lastEndMs + GAP_MS : 0L;
    }

    /** True when a run may begin now. */
    public static boolean mayStart(long nowMs, boolean running, long lastEndMs) {
        return !running && nowMs >= availableAt(lastEndMs);
    }

    /**
     * What a slot held by Monk mode does now: {@link #ASK} (ask now), {@link #WAIT} (the rest after the last run is not over: ask when it is, if the
     * slot still has time for a run) or {@link #NO} (not a Monk slot, already asked about, a run is going on, the slot is over or has too little left).
     */
    public static int ask(boolean slotMonk, String slotKey, String lastAskedKey, boolean running, long nowMs, long slotEndMs, long lastEndMs) {
        if (!ZenRules.shouldAsk(slotMonk, slotKey, lastAskedKey, running, nowMs, slotEndMs)) return NO;
        long from = Math.max(nowMs, availableAt(lastEndMs));
        if (slotEndMs - from < MIN_MS) return NO;
        return from > nowMs ? WAIT : ASK;
    }

    /** When a run that begins at {@code startMs} for {@code wantedMs} ends: the time asked for, at least 1 minute, at most 3 hours. */
    public static long endOf(long startMs, long wantedMs) {
        long len = Math.max(RUN_MIN_MS, Math.min(ZenRules.MAX_MS, wantedMs));
        return startMs + len;
    }

    /** What a person types as minutes, as a number of minutes from 1 to 180: nothing or nonsense gives {@code fallback}, too small or too big is cut. */
    public static int minutes(String text, int fallback) {
        int fb = Math.max(RUN_MIN, Math.min(RUN_MAX, fallback));
        if (text == null) return fb;
        String t = text.trim();
        if (t.isEmpty() || t.length() > 9) return t.isEmpty() ? fb : (t.matches("[0-9]+") ? RUN_MAX : fb);
        for (int i = 0; i < t.length(); i++) if (t.charAt(i) < '0' || t.charAt(i) > '9') return fb;
        int v = Integer.parseInt(t);
        return Math.max(RUN_MIN, Math.min(RUN_MAX, v));
    }

    /**
     * The quick lengths offered when starting from the Home tab, in milliseconds, shortest first: 15 minutes, 30 minutes, 1, 2 and 3 hours, and "until
     * the next slot starts" when that is between 1 minute and 3 hours away (and not the same as one of the others). Any length from 1 to 180 minutes
     * can also be typed ({@link #minutes}).
     */
    public static long[] choices(long nowMs, long nextSlotStartMs) {
        long[] base = {15 * 60000L, 30 * 60000L, 60 * 60000L, 120 * 60000L, ZenRules.MAX_MS};
        long until = nextSlotStartMs - nowMs;
        boolean extra = nextSlotStartMs > 0 && until >= RUN_MIN_MS && until <= ZenRules.MAX_MS;
        if (extra) {
            for (long b : base) {
                if (Math.abs(b - until) < 60000L) {
                    extra = false;
                    break;
                }
            }
        }
        long[] out = new long[base.length + (extra ? 1 : 0)];
        int n = 0;
        boolean placed = !extra;
        for (long b : base) {
            if (!placed && until < b) {
                out[n++] = until;
                placed = true;
            }
            out[n++] = b;
        }
        if (!placed) out[n++] = until;
        return out;
    }

    /**
     * A phone clock that was set back cannot stretch a run: the real time that passed since it began ({@code usedMs}, from the phone's own
     * stopwatch) is taken off the run's length. Returns the new end, or {@code endMs} when nothing is wrong.
     */
    public static long guardEnd(long startMs, long endMs, long nowMs, long usedMs) {
        long len = endMs - startMs;
        if (len <= 0 || usedMs < 0) return endMs;
        long real = len - usedMs;
        long wall = endMs - nowMs;
        if (real < wall - 2000L) return nowMs + Math.max(0L, real);
        return endMs;
    }
}
