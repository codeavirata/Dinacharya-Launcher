package app.dinacharya.wallpaper;

import java.util.Locale;

/**
 * Zen Space: a slot held by one full-screen focus screen (a timer, an hourglass or a candle) with a soft ambient sound, until the slot ends.
 * It never lasts more than {@value #MAX_MIN} minutes, there is no way out of it before then, and the person is asked before every one starts.
 * This class holds the rules and the arithmetic of the pictures; it uses no Android classes.
 */
public final class ZenRules {
    /** Zen Space lasts for this many minutes at most, whatever the slot's length. */
    public static final int MAX_MIN = 180;
    public static final long MAX_MS = MAX_MIN * 60000L;

    public static final int VIS_TIMER = 0, VIS_HOURGLASS = 1, VIS_CANDLE = 2;
    public static final String[] VIS_NAMES = {"Timer", "Hourglass", "Candle"};
    public static final int SND_NONE = 0, SND_RAIN = 1, SND_FOREST = 2, SND_FIRE = 3;
    public static final String[] SND_NAMES = {"Silence", "Soft Rain", "Forest Night", "Warm Fire"};

    private ZenRules() {
    }

    public static int visual(int v) {
        return v >= VIS_TIMER && v <= VIS_CANDLE ? v : VIS_TIMER;
    }

    public static int sound(int s) {
        return s >= SND_NONE && s <= SND_FIRE ? s : SND_NONE;
    }

    public static int volume(int v) {
        return Math.max(0, Math.min(100, v));
    }

    // ------------------------------------------------------------------ how long, and when to ask

    /** When Zen Space ends if it begins at {@code startMs} in a slot that ends at {@code slotEndMs}: the slot's end, or {@value #MAX_MIN} minutes on. */
    public static long endMs(long startMs, long slotEndMs) {
        if (slotEndMs <= startMs) return startMs;
        return Math.min(slotEndMs, startMs + MAX_MS);
    }

    /** True when the slot goes on after Zen Space has ended (it was cut at the limit). */
    public static boolean cut(long startMs, long slotEndMs) {
        return slotEndMs > startMs + MAX_MS;
    }

    /** Names one run of a slot, so that it is asked about once ("2026-12-11#3#1765400000000"). */
    public static String key(String day, int src, long slotStartMs) {
        return (day == null ? "" : day) + "#" + src + "#" + slotStartMs;
    }

    /**
     * Whether to ask now: a slot that is held by Zen Space is going on, it has not been asked about yet, and no Zen Space runs. Asking
     * happens once for each run of a slot; an answer of "Not now" is an answer.
     */
    public static boolean shouldAsk(boolean slotZen, String slotKey, String lastAskedKey, boolean zenRunning, long nowMs, long slotEndMs) {
        if (!slotZen || zenRunning || slotKey == null || slotKey.isEmpty() || slotEndMs <= nowMs) return false;
        return !slotKey.equals(lastAskedKey);
    }

    // ------------------------------------------------------------------ the pictures

    /** How much of the time has passed, 0 to 1. */
    public static float progress(long startMs, long endMs, long nowMs) {
        if (endMs <= startMs) return 1f;
        float f = (nowMs - startMs) / (float) (endMs - startMs);
        return Math.max(0f, Math.min(1f, f));
    }

    public static long remainingMs(long endMs, long nowMs) {
        return Math.max(0L, endMs - nowMs);
    }

    /** The big clock of the timer: "01:36:14". */
    public static String clock(long remainingMs) {
        long s = (Math.max(0L, remainingMs) + 999L) / 1000L;
        return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    /** "1h 36m", "42m": a length of time, short. */
    public static String span(long ms) {
        long m = Math.max(0L, ms) / 60000L;
        long h = m / 60;
        return h > 0 ? h + "h " + (m % 60) + "m" : m + "m";
    }

    /** "1h 36m left", "42m left", "Less than a minute left" (in the person's language through {@link Tr}). */
    public static String left(long remainingMs) {
        if (remainingMs <= 0) return Tr.t("Done");
        if (remainingMs < 60000L) return Tr.t("Less than a minute left");
        return span(remainingMs + 59999L) + " " + Tr.t("left");
    }

    /** "1h 36m focused", "42m focused". */
    public static String focused(long ms) {
        return span(ms) + " " + Tr.t("focused");
    }

    /** How many of the {@code ticks} marks around the ring are still lit: the ones that stand for time to come. */
    public static int litTicks(float progress, int ticks) {
        float left = 1f - Math.max(0f, Math.min(1f, progress));
        return Math.max(0, Math.min(ticks, (int) Math.ceil(left * ticks - 1e-4)));
    }

    /** The hourglass: how much of the sand is still in the top bulb (1 at the start, 0 at the end). */
    public static float sandTop(float progress) {
        return 1f - Math.max(0f, Math.min(1f, progress));
    }

    /** The hourglass: how much has piled up in the bottom bulb. */
    public static float sandBottom(float progress) {
        return Math.max(0f, Math.min(1f, progress));
    }

    /** True while the thin stream of sand falls between the bulbs: from the first grain to the last. */
    public static boolean streaming(float progress) {
        return progress < 1f;
    }

    /** The candle: how tall it still is, as a share of its first height. It burns down to a stub and goes out with the time. */
    public static float candleHeight(float progress) {
        float p = Math.max(0f, Math.min(1f, progress));
        return 1f - 0.86f * p;
    }

    /** The flame: a size between about 0.88 and 1.12, never still, the same for the same moment (so it can be tested and drawn again). */
    public static float flame(long nowMs) {
        double t = nowMs / 1000.0;
        double v = Math.sin(t * 7.3) * 0.5 + Math.sin(t * 12.1 + 1.3) * 0.3 + Math.sin(t * 3.1 + 0.4) * 0.2;
        return (float) (1.0 + 0.12 * v);
    }

    /** How far the flame leans, -1 to 1. */
    public static float sway(long nowMs) {
        double t = nowMs / 1000.0;
        return (float) (Math.sin(t * 2.3) * 0.6 + Math.sin(t * 5.7 + 2.0) * 0.4);
    }

    // ------------------------------------------------------------------ the end

    /** How much of the time was spent on the screen, in whole percent. */
    public static int focusPercent(long totalMs, long awayMs) {
        if (totalMs <= 0) return 100;
        double f = 1.0 - Math.max(0L, Math.min(totalMs, awayMs)) / (double) totalMs;
        return (int) Math.round(f * 100.0);
    }

    // ------------------------------------------------------------------ what is saved while it runs

    /** One Zen Space, from its start to the person seeing that it is complete. Saved as one line so it survives a restart. */
    public static final class State {
        public String key = "";
        public String day = "";
        public int src = -1;
        public String title = "";
        public int kind = -1;
        public long startMs;
        public long endMs;
        /** When the slot itself ends (later than {@link #endMs} when Zen Space was cut at the limit). */
        public long slotEndMs;
        public int visual = VIS_TIMER;
        public int sound = SND_NONE;
        public int volume = 60;
        public boolean mute;
        /** The notification filter that was set before Zen Space muted the phone (-1 when it did not). */
        public int prevFilter = -1;
        public int distractions;
        public long awayMs;
        /** The person has seen the end screen. */
        public boolean done;
        /** The phone's own stopwatch (time since it started, sleep included) when this began: a clock set back cannot stretch the run. 0 when not known. */
        public long startElapsed;
        /**
         * The run reached its end by the trusted clock ({@link TrustedClock}). Once it did, it never runs again, whatever the phone's clock is set to
         * afterwards: a clock put back cannot bring a finished run back.
         */
        public boolean over;
        /** Which start of the phone {@link #startElapsed} belongs to (0 when not known): the stopwatch begins again at a restart. */
        public long startBoot;
        /**
         * When the run really ended (trusted time), written once when it is over or seen: the rest that follows a run counts from here, so it stays
         * where it is and does not move with the clock. 0 while unknown; {@link #NO_REST} for a run that never really ran.
         */
        public long ended;
        /**
         * How much of the run was used before the phone was last started again (the stopwatch begins at zero at a restart, so what was used before it is
         * carried here). Used so far = {@code base} + the stopwatch since {@link #startElapsed}.
         */
        public long base;
        /** The most that was seen used, written every 15 seconds: after a restart the run goes on from here, so a restart gives no more than 15 seconds back. */
        public long seen;

        /** How often what was used is written down: 15 seconds. */
        public static final long SEEN_STEP_MS = 15000L;

        /** The value of {@link #ended} for a run that never really ran (written by a wrong clock): long ago, so no rest follows it. */
        public static final long NO_REST = 1L;

        /** True for a run that the person started from the Home tab (it belongs to no slot). */
        public boolean manual() {
            return key != null && key.startsWith(MANUAL_KEY);
        }

        /**
         * Checks the run against the phone's stopwatch: when the clock was set back so that more time seems left than really is, the run ends
         * when its real length is up. Returns true when the end moved. After a restart of the phone the stopwatch starts again, and nothing is changed.
         */
        public boolean sync(long nowMs, long nowElapsed) {
            if (startElapsed <= 0 || nowElapsed < startElapsed || endMs <= startMs) return false;
            long len = endMs - startMs;
            long end = MonkPlan.guardEnd(startMs, endMs, nowMs, base + (nowElapsed - startElapsed));
            if (end == endMs) return false;
            endMs = end;
            startMs = end - len;   // the length stays the same, so that it is checked the same way next time
            if (slotEndMs < endMs) slotEndMs = endMs;
            return true;
        }

        public boolean live(long nowMs) {
            return !done && !over && endMs > nowMs;
        }

        public boolean ended(long nowMs) {
            return !done && (over || endMs <= nowMs) && startMs > 0;
        }

        /** Marks the run as over when its end has come. Returns true when it just changed. */
        public boolean markOver(long nowMs) {
            if (done || over || startMs <= 0 || endMs > nowMs) return false;
            over = true;
            return true;
        }

        /** A run that begins later than {@code FUTURE_MS} from now cannot be real: it was written by a clock that was set wrong. */
        public static final long FUTURE_MS = 5L * 60000L;

        /**
         * Ends the run when the phone's stopwatch says its length has passed since it began. The stopwatch cannot be set, so this does not depend on any
         * clock: it is the last way out. It only counts when the phone has not been restarted since. Returns true when it just changed.
         */
        public boolean stopwatchOver(long nowElapsed, long boot) {
            if (done || over || startMs <= 0 || startElapsed <= 0 || startBoot != boot || nowElapsed < startElapsed) return false;
            long len = endMs - startMs;
            if (len <= 0 || base + (nowElapsed - startElapsed) < len) return false;
            over = true;
            return true;
        }

        /**
         * Looks at the run with all the clocks at once and settles it: carries what was used across a restart of the phone, writes down what was used,
         * and ends the run when its end has come ({@link #markOver}), when the stopwatch says its length has been used ({@link #stopwatchOver}), when it
         * began in the future ({@link #fromFuture}), cuts it ({@link #cap}) and writes when it ended ({@link #stamp}). One place, so that the same rules
         * hold wherever the run is read. Returns true when something changed (it has to be saved).
         */
        public boolean refresh(long nowMs, long nowElapsed, long boot) {
            boolean ch = false;
            if (!done && !over && startMs > 0 && startElapsed > 0) {
                if (startBoot != boot || nowElapsed < startElapsed) {
                    // the phone was started again: the stopwatch begins at zero, so go on from what was seen used
                    base = Math.max(base, seen);
                    startElapsed = Math.max(1L, nowElapsed);
                    startBoot = boot;
                    ch = true;
                } else {
                    long used = base + (nowElapsed - startElapsed);
                    if (used - seen >= SEEN_STEP_MS) {
                        seen = used;
                        ch = true;
                    }
                }
            }
            ch |= markOver(nowMs);
            ch |= stopwatchOver(nowElapsed, boot);
            ch |= fromFuture(nowMs);
            ch |= cap(nowMs);
            ch |= stamp(nowMs);
            return ch;
        }

        /**
         * Ends a run that begins in the future (by the trusted time): the saved times came from a clock that was wrong, so there is no way to know how much
         * of it was left, and holding the phone for a day because of it is worse. Returns true when it just changed.
         */
        public boolean fromFuture(long nowMs) {
            if (done || over || startMs <= 0 || startMs <= nowMs + FUTURE_MS) return false;
            over = true;
            return true;
        }

        /** Where the end of a finished run is counted from: its own end, or {@link #NO_REST} when that is more than 5 minutes ahead of now (a wrong clock). */
        public static long restFrom(long endMs, long nowMs) {
            return endMs > nowMs + FUTURE_MS ? NO_REST : Math.min(endMs, nowMs);
        }

        /**
         * Writes {@link #ended} once for a run that is over or seen, and keeps a written one from being later than now. Returns true when it changed.
         * The first time it fixes the moment; after that it never moves with the clock.
         */
        public boolean stamp(long nowMs) {
            if (startMs <= 0 || !(over || done)) return false;
            if (ended == 0L) {
                ended = restFrom(endMs, nowMs);
                return true;
            }
            if (ended > nowMs) {   // a moment that has not come yet cannot be when something ended
                ended = nowMs;
                return true;
            }
            return false;
        }

        /** When the run ended, for the rest that follows it (0 when there is none); a run that is going ends at its end. */
        public long endedAt(long nowMs) {
            if (startMs <= 0) return 0L;
            if (over || done) return ended > 0L ? Math.min(ended, nowMs) : restFrom(endMs, nowMs);
            return endMs;
        }

        /** Moves the run by {@code d} milliseconds (the trusted clock found time to be {@code d} later than it had thought). */
        public void shift(long d) {
            if (d == 0L || startMs <= 0) return;
            startMs += d;
            endMs += d;
            slotEndMs += d;
        }

        /** The clock was found to be {@code d} milliseconds off: a moment that was written down already (the end of a finished run) moves with it. */
        public void shiftEnded(long d) {
            if (ended > NO_REST) ended = Math.max(NO_REST + 1L, ended + d);
        }

        /** Takes the times from the saved copy of the same run (another part of the app moved it). */
        public void adopt(State o) {
            if (o == null || key == null || !key.equals(o.key)) return;
            startMs = o.startMs;
            endMs = o.endMs;
            slotEndMs = o.slotEndMs;
            if (o.over) over = true;
            if (ended == 0L && o.ended > 0L) ended = o.ended;
            base = o.base;
            seen = o.seen;
            startElapsed = o.startElapsed;
            startBoot = o.startBoot;
        }

        /** Cuts the end so that the run is never further from now than its own length ({@link TrustedClock#capEnd}). Returns true when it changed. */
        public boolean cap(long nowMs) {
            if (done || over || startMs <= 0) return false;
            long len = endMs - startMs;
            long end = TrustedClock.capEnd(startMs, endMs, nowMs);
            if (end == endMs) return false;
            endMs = end;
            startMs = end - len;   // the length stays the same
            if (slotEndMs < endMs) slotEndMs = endMs;
            return true;
        }

        public long totalMs() {
            return Math.max(0L, endMs - startMs);
        }

        /** Tabs and line breaks cannot be in a title: it is kept on one line. */
        private static String line(String s) {
            return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
        }

        public String serialize() {
            return "ZEN1\t" + line(key) + "\t" + line(day) + "\t" + src + "\t" + line(title) + "\t" + kind + "\t" + startMs + "\t" + endMs + "\t"
                    + slotEndMs + "\t" + visual + "\t" + sound + "\t" + volume + "\t" + (mute ? 1 : 0) + "\t" + prevFilter + "\t" + distractions
                    + "\t" + awayMs + "\t" + (done ? 1 : 0) + "\t" + startElapsed + "\t" + (over ? 1 : 0) + "\t" + startBoot + "\t" + ended + "\t" + base + "\t" + seen;
        }

        /** Reads what {@link #serialize} wrote; null when it is not that. */
        public static State parse(String text) {
            if (text == null) return null;
            String[] p = text.split("\t", -1);
            if (p.length < 17 || !p[0].equals("ZEN1")) return null;
            try {
                State s = new State();
                s.key = p[1];
                s.day = p[2];
                s.src = Integer.parseInt(p[3]);
                s.title = p[4];
                s.kind = Integer.parseInt(p[5]);
                s.startMs = Long.parseLong(p[6]);
                s.endMs = Long.parseLong(p[7]);
                s.slotEndMs = Long.parseLong(p[8]);
                s.visual = visual(Integer.parseInt(p[9]));
                s.sound = sound(Integer.parseInt(p[10]));
                s.volume = volume(Integer.parseInt(p[11]));
                s.mute = p[12].equals("1");
                s.prevFilter = Integer.parseInt(p[13]);
                s.distractions = Math.max(0, Integer.parseInt(p[14]));
                s.awayMs = Math.max(0L, Long.parseLong(p[15]));
                s.done = p[16].equals("1");
                if (p.length > 17) s.startElapsed = Math.max(0L, Long.parseLong(p[17]));
                if (p.length > 18) s.over = p[18].equals("1");
                if (p.length > 19) s.startBoot = Math.max(0L, Long.parseLong(p[19]));
                if (p.length > 20) s.ended = Math.max(0L, Long.parseLong(p[20]));
                if (p.length > 22) {
                    s.base = Math.max(0L, Long.parseLong(p[21]));
                    s.seen = Math.max(0L, Long.parseLong(p[22]));
                }
                // Never longer than the limit, whatever the saved text says.
                if (s.endMs - s.startMs > MAX_MS) s.endMs = s.startMs + MAX_MS;
                return s;
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /** The key of a run that the person started from the Home tab. */
    public static final String MANUAL_KEY = "manual#";

    /** Starts a run now from the Home tab, for {@code wantedMs} (cut to 3 hours): it belongs to no slot. */
    public static State beginManual(String day, String title, long nowMs, long wantedMs, int visual, int sound, int volume, boolean mute) {
        State s = new State();
        s.key = MANUAL_KEY + nowMs;
        s.day = day;
        s.src = -1;
        s.kind = -1;
        s.title = title == null ? "" : title;
        s.startMs = nowMs;
        s.endMs = MonkPlan.endOf(nowMs, wantedMs);
        s.slotEndMs = s.endMs;
        s.visual = visual(visual);
        s.sound = sound(sound);
        s.volume = volume(volume);
        s.mute = mute;
        return s;
    }

    /** Starts a Zen Space now in a slot: the cap applied, the person's choices carried in. */
    public static State begin(String day, int src, int kind, String title, long slotStartMs, long slotEndMs, long nowMs,
                              int visual, int sound, int volume, boolean mute) {
        State s = new State();
        s.key = key(day, src, slotStartMs);
        s.day = day;
        s.src = src;
        s.kind = kind;
        s.title = title == null ? "" : title;
        s.startMs = nowMs;
        s.slotEndMs = slotEndMs;
        s.endMs = endMs(nowMs, slotEndMs);
        s.visual = visual(visual);
        s.sound = sound(sound);
        s.volume = volume(volume);
        s.mute = mute;
        return s;
    }

    // ------------------------------------------------------------------ who may stay in front

    /**
     * Whether an app may be in front while Zen Space runs: this app, the phone and the call screens (answering a call and calling an emergency
     * number always work), the system's own screens and the keyboard. Everything else is sent back to Zen Space.
     */
    public static boolean allowed(String pkg, String ownPkg, java.util.Set<String> phone) {
        if (pkg == null || pkg.isEmpty()) return true;   // between two screens: nothing to decide yet
        if (pkg.equals(ownPkg)) return true;
        if (phone != null && phone.contains(pkg)) return true;
        return pkg.equals("com.android.systemui") || pkg.equals("com.android.phone") || pkg.equals("com.android.server.telecom")
                || pkg.equals("com.android.incallui") || pkg.equals("com.android.emergency") || pkg.equals("com.google.android.dialer")
                || pkg.equals("com.android.dialer") || pkg.equals("com.android.cellbroadcastreceiver");
    }
}
