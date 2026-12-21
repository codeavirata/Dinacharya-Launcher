package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

/**
 * The time that Monk mode goes by: the network's time, kept moving by the phone's stopwatch ({@link TrustedClock}), so that setting the phone's own
 * clock forward or back changes nothing. Without a network it goes on from the last reading (or, when there never was one since the phone started,
 * from the phone's clock at that moment) and is put right as soon as the network answers; a run that was already going is moved by the same amount,
 * so it keeps the time it had left. Never throws, never waits for the network: a question to a time server runs on its own thread.
 */
final class ZenClock {
    private static final String FILE = "zen_clock";
    private static final String K_ANCHOR = "anchor";
    private static final String[] SERVERS = {"time.android.com", "time.google.com", "pool.ntp.org"};
    private static final long TRY_AGAIN_MS = 2L * 60000L;   // between two questions to the servers (stopwatch time)
    private static final int PORT = 123;
    private static final int TIMEOUT_MS = 3000;

    private static TrustedClock.Anchor anchor;
    private static boolean loaded;
    private static long lastTry = Long.MIN_VALUE;
    private static boolean asking;

    private ZenClock() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Which start of the phone this is: the count of starts when Android keeps it (it cannot be changed by the person), else 0. */
    static long bootId(Context c) {
        try {
            return Settings.Global.getLong(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0L);
        } catch (RuntimeException e) {
            return 0L;
        }
    }

    private static void load(Context c) {
        if (loaded) return;
        try {
            anchor = TrustedClock.Anchor.parse(prefs(c).getString(K_ANCHOR, null));
        } catch (RuntimeException e) {
            anchor = null;
        }
        loaded = true;
    }

    private static void store(Context c, TrustedClock.Anchor a) {
        anchor = a;
        try {
            prefs(c).edit().putString(K_ANCHOR, a == null ? "" : a.serialize()).apply();
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen clock save", e);
        }
    }

    /** The time now, in milliseconds since 1970, that Monk mode goes by. */
    static long now(Context c) {
        long wall = System.currentTimeMillis();
        try {
            long t;
            boolean stale;
            synchronized (ZenClock.class) {
                load(c);
                long el = SystemClock.elapsedRealtime();
                long boot = bootId(c);
                long before = TrustedClock.valid(anchor, el, boot) ? TrustedClock.now(anchor, el) : wall;
                ZenRules.State s = ZenStore.peek(c);
                boolean protect = s != null && s.live(before) && s.startMs > 0;
                TrustedClock.Anchor a = TrustedClock.settle(anchor, wall, el, boot, protect);
                if (a != anchor) store(c, a);
                t = TrustedClock.now(a, el);
                stale = TrustedClock.stale(a, el, boot);
            }
            if (stale) ask(c);
            return t;
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen clock", e);
            return wall;
        }
    }

    /** How far the trusted time is ahead of the phone's clock (negative when behind): to bring a time of the phone's own day into the same time. */
    static long skew(Context c) {
        return now(c) - System.currentTimeMillis();
    }

    /** The slot going on now, with its times counted by the trusted clock. */
    static SlotNow slotNow(Context c) {
        SlotNow n = SlotNow.read(c);
        n.shift(skew(c));
        return n;
    }

    /** Asks the time servers for the time on a thread of its own, at most every two minutes. */
    static void ask(final Context c) {
        final Context app = c.getApplicationContext();
        synchronized (ZenClock.class) {
            long el = SystemClock.elapsedRealtime();
            if (asking || (lastTry != Long.MIN_VALUE && el - lastTry < TRY_AGAIN_MS && el >= lastTry)) return;
            asking = true;
            lastTry = el;
        }
        Thread t = new Thread(() -> {
            try {
                for (String host : SERVERS) {
                    long sent = 0L;
                    long got = 0L;
                    byte[] reply = null;
                    try (DatagramSocket sock = new DatagramSocket()) {
                        sock.setSoTimeout(TIMEOUT_MS);
                        byte[] req = Sntp.request();
                        sock.send(new DatagramPacket(req, req.length, InetAddress.getByName(host), PORT));
                        sent = SystemClock.elapsedRealtime();
                        byte[] buf = new byte[Sntp.SIZE];
                        DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                        sock.receive(pkt);
                        got = SystemClock.elapsedRealtime();
                        reply = buf;
                    } catch (java.io.IOException | RuntimeException e) {
                        reply = null;   // this server did not answer: the next one
                    }
                    long net = Sntp.timeAtArrival(reply, sent, got);
                    if (net > 0 && take(app, net, got)) return;
                }
            } finally {
                synchronized (ZenClock.class) {
                    asking = false;
                }
            }
        }, "zen-clock");
        t.setDaemon(true);
        t.start();
    }

    /**
     * A reading from the network: it becomes the anchor, and a run that is going is moved by what the clock moved, so it keeps the time it had left.
     * Returns true when the reading was used.
     */
    private static boolean take(Context c, long netMs, long gotElapsed) {
        try {
            synchronized (ZenClock.class) {
                load(c);
                long boot = bootId(c);
                long el = SystemClock.elapsedRealtime();
                long wall = System.currentTimeMillis();
                TrustedClock.Anchor old = TrustedClock.valid(anchor, el, boot) ? anchor : TrustedClock.fromPhone(wall, el, boot);
                TrustedClock.Anchor fresh = TrustedClock.fromNet(netMs + (el - gotElapsed), el, boot);
                long d = TrustedClock.jump(old, fresh, el);
                store(c, fresh);
                if (d != 0L) {
                    ZenRules.State s = ZenStore.peek(c);
                    if (s != null && s.startMs > 0) {
                        if (!s.done && !s.over) s.shift(d);
                        else s.shiftEnded(d);   // a finished run's end moves with the clock too, or the rest after it would be wrong
                        ZenStore.save(c, s);
                    }
                }
            }
            return true;
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen clock net", e);
            return false;
        }
    }
}
