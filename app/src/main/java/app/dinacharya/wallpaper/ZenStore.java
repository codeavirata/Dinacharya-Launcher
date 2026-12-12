package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * What Zen Space remembers: the one that is running (so a restart or a force stop does not end it), the person's choices of picture, sound, volume
 * and muting, and which run of a slot was already asked about. Never throws: a store that cannot be read is an empty one.
 */
final class ZenStore {
    private static final String FILE = "zen_space";
    private static final String K_STATE = "state", K_VISUAL = "visual", K_SOUND = "sound", K_VOLUME = "volume", K_MUTE = "mute", K_ASKED = "asked";

    private ZenStore() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** The saved run exactly as it is, with no look at the clock. */
    static ZenRules.State peek(Context c) {
        try {
            return ZenRules.State.parse(prefs(c).getString(K_STATE, null));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * The Zen Space that was started last (running, or ended and not yet seen), or null. Seen by the trusted clock ({@link ZenClock}): a run whose end
     * has come is marked as over for good, and one that seems to last longer than its own length is cut to it.
     */
    static ZenRules.State state(Context c) {
        ZenRules.State s = peek(c);
        if (s == null) return null;
        try {
            long now = ZenClock.now(c);
            boolean changed = s.markOver(now);
            changed |= s.stopwatchOver(android.os.SystemClock.elapsedRealtime(), ZenClock.bootId(c));   // no clock at all: the phone's own stopwatch
            changed |= s.fromFuture(now);
            changed |= s.cap(now);
            changed |= s.stamp(now);   // when a finished run ended is written once: the rest after it does not move with the clock
            if (changed) save(c, s);
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen state", e);
        }
        return s;
    }

    /** When the last run ended (0 when there was none): a new run can begin only after the rest that follows it ({@link MonkPlan}). */
    static long lastEnd(Context c) {
        ZenRules.State s = state(c);
        return s == null ? 0L : s.endedAt(ZenClock.now(c));
    }

    /** The one that is running now, or null. */
    static ZenRules.State live(Context c) {
        ZenRules.State s = state(c);
        return s != null && s.live(ZenClock.now(c)) ? s : null;
    }

    /** True when a Zen Space is running now. */
    static boolean running(Context c) {
        return live(c) != null;
    }

    static void save(Context c, ZenRules.State s) {
        try {
            prefs(c).edit().putString(K_STATE, s == null ? "" : s.serialize()).commit();   // at once: a restart right after must find it
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen save", e);
        }
    }

    static int visual(Context c) {
        return ZenRules.visual(prefs(c).getInt(K_VISUAL, ZenRules.VIS_TIMER));
    }

    static int sound(Context c) {
        return ZenRules.sound(prefs(c).getInt(K_SOUND, ZenRules.SND_NONE));
    }

    static int volume(Context c) {
        return ZenRules.volume(prefs(c).getInt(K_VOLUME, 60));
    }

    static boolean mute(Context c) {
        return prefs(c).getBoolean(K_MUTE, false);
    }

    static void choose(Context c, int visual, int sound, int volume, boolean mute) {
        try {
            prefs(c).edit().putInt(K_VISUAL, ZenRules.visual(visual)).putInt(K_SOUND, ZenRules.sound(sound)).putInt(K_VOLUME, ZenRules.volume(volume))
                    .putBoolean(K_MUTE, mute).apply();
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen choices", e);
        }
    }

    /** The run of a slot that was asked about last ("Start Zen Space?" answered either way). */
    static String asked(Context c) {
        try {
            return prefs(c).getString(K_ASKED, "");
        } catch (RuntimeException e) {
            return "";
        }
    }

    static void setAsked(Context c, String key) {
        try {
            prefs(c).edit().putString(K_ASKED, key == null ? "" : key).commit();
        } catch (RuntimeException e) {
            CrashLog.note(c, "zen asked", e);
        }
    }
}
