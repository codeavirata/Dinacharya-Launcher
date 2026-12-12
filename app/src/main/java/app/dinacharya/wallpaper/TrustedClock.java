package app.dinacharya.wallpaper;

/**
 * A clock that setting the phone's own clock cannot move. It is the time from the network (or, when there never was a network reading since the phone
 * started, the phone's clock at that moment) kept moving by the phone's stopwatch, which counts the time since the phone started, sleep included,
 * and which the person cannot change. Pure Java: the Android parts only supply the three readings ({@link ZenClock}).
 *
 * The rules:
 * - An anchor is a moment that is known (milliseconds since 1970) together with the stopwatch at that moment and which start of the phone it belongs to.
 * - Now is the anchor's moment plus the stopwatch time that has passed since.
 * - After the phone was started again the stopwatch begins at zero, so the old anchor is no use: the phone's clock is the first guess until the
 *   network says better.
 * - A guess made from the phone's clock follows the phone's clock again only while there is nothing to protect (no Monk mode run), so a wrong
 *   clock that the person puts right does not stay wrong, and one that is changed in the middle of a run is not followed.
 */
public final class TrustedClock {
    private TrustedClock() {
    }

    /** How far the phone's clock may be from a guess made from it before an idle guess is made again: 2 minutes. */
    public static final long DRIFT_MS = 120000L;
    /** A reading from the network is looked at again after this long: 30 minutes. */
    public static final long FRESH_MS = 30L * 60000L;
    /** The earliest moment that is believed (November 2023): anything before it is a broken answer. */
    public static final long EARLIEST_MS = 1700000000000L;
    /** A change that is smaller than this is noise, not a change of the clock: 2 seconds. */
    public static final long NOISE_MS = 2000L;

    /** One known moment. */
    public static final class Anchor {
        /** The moment (milliseconds since 1970). */
        public final long ms;
        /** The phone's stopwatch (time since it started) at that moment. */
        public final long elapsed;
        /** Which start of the phone this belongs to. */
        public final long boot;
        /** True when the moment came from the network; false when it was taken from the phone's own clock. */
        public final boolean net;

        public Anchor(long ms, long elapsed, long boot, boolean net) {
            this.ms = ms;
            this.elapsed = elapsed;
            this.boot = boot;
            this.net = net;
        }

        public String serialize() {
            return ms + "\t" + elapsed + "\t" + boot + "\t" + (net ? 1 : 0);
        }

        /** Reads what {@link #serialize} wrote; null when it is not that. */
        public static Anchor parse(String text) {
            if (text == null) return null;
            String[] p = text.split("\t", -1);
            if (p.length != 4) return null;
            try {
                long ms = Long.parseLong(p[0]);
                long el = Long.parseLong(p[1]);
                long boot = Long.parseLong(p[2]);
                if (ms < EARLIEST_MS || el < 0) return null;
                return new Anchor(ms, el, boot, p[3].equals("1"));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /** True when {@code a} still tells the time: it is from this start of the phone and the stopwatch has not gone back. */
    public static boolean valid(Anchor a, long elapsed, long boot) {
        return a != null && a.boot == boot && elapsed >= a.elapsed;
    }

    /** The moment now, by the anchor. */
    public static long now(Anchor a, long elapsed) {
        return a.ms + (elapsed - a.elapsed);
    }

    /** A guess made from the phone's own clock. */
    public static Anchor fromPhone(long wallMs, long elapsed, long boot) {
        return new Anchor(wallMs, elapsed, boot, false);
    }

    /** A reading from the network. */
    public static Anchor fromNet(long netMs, long elapsed, long boot) {
        return new Anchor(netMs, elapsed, boot, true);
    }

    /** True when a reading from the network can be believed. */
    public static boolean plausible(long netMs) {
        return netMs >= EARLIEST_MS;
    }

    /**
     * The anchor to use now. {@code protect} is true while something is being held by the clock (a Monk mode run): then a guess that was made from the
     * phone's clock is kept even when the phone's clock moves away from it. With nothing held, such a guess is made again when the phone's clock
     * is more than {@link #DRIFT_MS} away (the person put a wrong clock right). A network reading is never replaced by the phone's clock.
     */
    public static Anchor settle(Anchor a, long wallMs, long elapsed, long boot, boolean protect) {
        if (!valid(a, elapsed, boot)) return fromPhone(wallMs, elapsed, boot);
        if (!a.net && !protect && Math.abs(wallMs - now(a, elapsed)) > DRIFT_MS) return fromPhone(wallMs, elapsed, boot);
        return a;
    }

    /** True when a reading from the network should be asked for: there is none for this start of the phone, or it is older than {@link #FRESH_MS}. */
    public static boolean stale(Anchor a, long elapsed, long boot) {
        return !valid(a, elapsed, boot) || !a.net || elapsed - a.elapsed > FRESH_MS;
    }

    /**
     * How much the clock moved when {@code fresh} took over from {@code old} at the stopwatch reading {@code elapsed}: positive when time was found
     * to be later than thought. 0 for a change that is only noise.
     */
    public static long jump(Anchor old, Anchor fresh, long elapsed) {
        long d = now(fresh, elapsed) - now(old, elapsed);
        return Math.abs(d) < NOISE_MS ? 0L : d;
    }

    /**
     * The latest that a run can end: never more than its own length from now. A run whose end seems further away than that can only have been
     * thrown off by a clock that was wrong, and it is cut so that it holds the phone no longer than it was meant to.
     */
    public static long capEnd(long startMs, long endMs, long nowMs) {
        long len = endMs - startMs;
        if (len <= 0) return endMs;
        return Math.min(endMs, nowMs + len);
    }
}
