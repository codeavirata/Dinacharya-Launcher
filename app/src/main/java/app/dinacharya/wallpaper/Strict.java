package app.dinacharya.wallpaper;

import android.content.Context;
import android.widget.Toast;

import java.time.Instant;
import java.time.ZonedDateTime;

/**
 * Strict slots, as the screens ask about them. A strict slot (see {@link FocusMode}) cannot be changed, swapped, skipped or taken off while it runs,
 * has no break and no early finish, cannot be edited or deleted, and holds every app lock without a way past it. Every screen that offers one of
 * these asks here; the actions themselves ask again ({@link SlotActions}), so a button that was missed on a screen still does nothing.
 */
final class Strict {
    private Strict() {
    }

    /** {strict, zen, holds every app} for a slot (a block of today's plan): what it says for itself, or what its activity type says. */
    static boolean[] modes(Context c, Routine.Block b) {
        try {
            if (b == null || b.quiet || b.skipped || b.kind < 0) return new boolean[3];
            boolean pro = DayPass.has(Pro.open(c), DayPass.LOCK_STRICT);
            if (!pro) return new boolean[3];
            LauncherConfig cfg = LauncherStore.load(c);
            boolean ts = FocusMode.typeStrict(cfg, b.kind, b.sub);
            boolean tz = FocusMode.typeZen(cfg, b.kind, b.sub);
            return new boolean[]{FocusMode.strict(b.focus, ts, true), FocusMode.zen(b.focus, ts, tz, true), FocusMode.holdsAll(b.focus, cfg, b.kind, b.sub)};
        } catch (RuntimeException e) {
            CrashLog.note(c, "strict modes", e);
            return new boolean[3];
        }
    }

    /**
     * Whether the screen has to be watched for a slot of today's routine (or of yesterday's, whose night may still go on): one that lets no app
     * open, or a strict one while some apps are locked or paused.
     */
    static boolean today(Context c) {
        try {
            if (Modes.simple(c)) return false;
            Routine r = Store.load(c);
            boolean some = GuardRules.worthWatching(LauncherStore.load(c));
            java.time.LocalDate d = java.time.LocalDate.now(Store.zone());
            for (Routine day : new Routine[]{r.forDay(d), r.forDay(d.minusDays(1))}) for (Routine.Block b : day.blocks) {
                boolean[] m = modes(c, b);
                if (m[2] || m[0] && some) return true;
            }
        } catch (RuntimeException e) {
            CrashLog.note(c, "strict today", e);
        }
        return false;
    }

    /** True when the slot going on is strict. */
    static boolean now(Context c) {
        return SlotNow.read(c).strict;
    }

    /** True when the slot going on lets no app open. */
    static boolean allNow(Context c) {
        return SlotNow.read(c).all;
    }

    /** When the strict slot going on ends, or 0 when none is strict. */
    static long until(Context c) {
        SlotNow n = SlotNow.read(c);
        return n.strict ? n.endMs : 0L;
    }

    /** The time a strict slot ends, as the person reads it ("9:00 PM"), or empty when not known. */
    static String clock(Context c, long untilMs) {
        if (untilMs <= 0) return "";
        ZonedDateTime z = Instant.ofEpochMilli(untilMs).atZone(Store.zone());
        return Routine.formatTime(z.getHour() * 60 + z.getMinute(), Store.load(c).fmt24);
    }

    /** The sentence for a button that does nothing: "This slot is in Disciple mode. It cannot be changed until 9:00 PM." */
    static String note(Context c, long untilMs) {
        String when = "";
        if (untilMs > 0) {
            ZonedDateTime z = Instant.ofEpochMilli(untilMs).atZone(Store.zone());
            when = Routine.formatTime(z.getHour() * 60 + z.getMinute(), Store.load(c).fmt24);
        }
        return when.isEmpty() ? Lang.tr("This slot is in Disciple mode. It cannot be changed until it ends.")
                : Lang.tr("This slot is in Disciple mode. It cannot be changed until") + " " + when + ".";
    }

    /**
     * For an action that a strict slot does not allow: when the slot going on is strict, says so and returns true (the action must stop).
     * Not for an action that is not about the slot going on.
     */
    static boolean refuse(Context c) {
        try {
            SlotNow n = SlotNow.read(c);
            if (!n.strict) return false;
            try {
                Lang.toast(c, note(c, n.endMs), Toast.LENGTH_LONG).show();
            } catch (RuntimeException noScreen) {
                // called with no screen to show on (a background thread): the action still stops
            }
            return true;
        } catch (RuntimeException e) {
            CrashLog.note(c, "strict refuse", e);
            return false;
        }
    }
}
