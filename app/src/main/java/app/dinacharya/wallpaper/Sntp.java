package app.dinacharya.wallpaper;

/** The small part of the network time protocol (SNTP) that asks a time server for the time. Pure Java: the socket is in {@link ZenClock}. */
public final class Sntp {
    private Sntp() {
    }

    public static final int SIZE = 48;
    /** Seconds from 1900 (where the protocol counts from) to 1970. */
    private static final long ERA0_TO_1970 = 2208988800L;
    /** Seconds from 1970 back to the start of the second era (the protocol's seconds wrap in 2036). */
    private static final long ERA1_TO_1970 = 2085978496L;

    /** The 48 bytes that ask for the time: version 3, client mode. */
    public static byte[] request() {
        byte[] b = new byte[SIZE];
        b[0] = 0x1B;
        return b;
    }

    private static long u32(byte[] b, int at) {
        return ((b[at] & 0xFFL) << 24) | ((b[at + 1] & 0xFFL) << 16) | ((b[at + 2] & 0xFFL) << 8) | (b[at + 3] & 0xFFL);
    }

    /** A timestamp of the protocol (32 bits of seconds, 32 of fraction) as milliseconds since 1970; 0 when it is empty. */
    static long stamp(byte[] b, int at) {
        long secs = u32(b, at);
        long frac = u32(b, at + 4);
        if (secs == 0L && frac == 0L) return 0L;
        long ms = Math.round(frac * 1000.0 / 4294967296.0);
        long base = (secs & 0x80000000L) != 0 ? secs - ERA0_TO_1970 : secs + ERA1_TO_1970;
        return base * 1000L + ms;
    }

    /**
     * The time at the moment the answer arrived, in milliseconds since 1970, or -1 when the answer cannot be used (too short, not an answer from a
     * server, a server that has no time, one that says its clock is not set). {@code sentElapsed} and {@code gotElapsed} are the phone's stopwatch when
     * the question left and the answer arrived: half of the time the trip took apart from the server's own thinking is added to the server's time.
     */
    public static long timeAtArrival(byte[] r, long sentElapsed, long gotElapsed) {
        if (r == null || r.length < SIZE || gotElapsed < sentElapsed) return -1L;
        int mode = r[0] & 7;
        int leap = (r[0] >> 6) & 3;
        int stratum = r[1] & 0xFF;
        if (mode != 4 && mode != 5) return -1L;
        if (leap == 3 || stratum == 0 || stratum > 15) return -1L;
        long received = stamp(r, 32);
        long sent = stamp(r, 40);
        if (sent == 0L || received == 0L || sent < received) return -1L;
        long trip = (gotElapsed - sentElapsed) - (sent - received);
        if (trip < 0) trip = 0;
        long t = sent + trip / 2;
        return TrustedClock.plausible(t) ? t : -1L;
    }
}
