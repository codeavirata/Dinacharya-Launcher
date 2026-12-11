package app.dinacharya.wallpaper;

import android.app.Activity;

/**
 * Where Zen Space is brought up from: a screen that is in front (the home screen, the alarm screen after a slot was started) asks here, and Zen Space opens
 * when one is running (also after a restart), one has ended and its end screen was not seen yet, or a slot held by Zen Space has begun and the person was not
 * asked about this run yet ("Enter Zen Space" or "Not now" is an answer, asked once for each run of a slot).
 */
final class ZenGate {
    private ZenGate() {
    }

    /** Opens Zen Space when it is due. Returns true when it did (the caller has nothing more to show). */
    static boolean check(Activity a) {
        try {
            long now = System.currentTimeMillis();
            ZenRules.State s = ZenStore.state(a);
            boolean open = s != null && (s.live(now) || s.ended(now));
            if (!open) {
                SlotNow n = SlotNow.read(a);
                open = n.zen && n.kind >= 0 && n.endMs > now
                        && ZenRules.shouldAsk(true, ZenRules.key(n.day, n.src, n.startMs), ZenStore.asked(a), false, now, n.endMs);
            }
            if (open) {
                a.startActivity(ZenActivity.intent(a));
                return true;
            }
        } catch (RuntimeException e) {
            CrashLog.note(a, "zen gate", e);
        }
        return false;
    }
}
