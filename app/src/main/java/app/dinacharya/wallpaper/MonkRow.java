package app.dinacharya.wallpaper;

import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/**
 * The row of the Home tab that starts Monk mode by hand, in both ways to use the app: it holds the whole phone for a time the person chooses,
 * 3 hours at most. While a run goes on, or in the rest after one, it says when Monk mode can start again (a new run begins only
 * {@value MonkPlan#GAP_MIN} minutes after the last one ends).
 */
final class MonkRow {
    private MonkRow() {
    }

    static void fill(final MainActivity a, LinearLayout into) {
        if (into == null) return;
        into.removeAllViews();
        try {
            long now = ZenClock.now(a);
            final boolean pro = ZenGate.pro(a);
            final long lastEnd = ZenStore.lastEnd(a);
            final boolean ready = MonkPlan.mayStart(now, ZenStore.running(a), lastEnd);
            String sub = !pro ? Lang.tr("Holds the whole phone, 3 hours at most") + "  \u2022  Pro"
                    : ready ? "Holds the whole phone, 3 hours at most"
                    : Lang.tr("Available again at") + " " + Routine.formatTime(minuteOfDay(MonkPlan.availableAt(lastEnd)), Modes.h24(a));
            LinearLayout list = Kit.column(a);
            LinearLayout line = Kit.row(a, Kit.badge(a, Glyph.LOCK, 4), "Start Monk mode", sub, Kit.sunrise() ? null : Kit.chevron(a));
            line.setContentDescription(Lang.tr("Start Monk mode"));
            line.setOnClickListener(v -> start(a));
            list.addView(line, Ui.wide(a, 0));
            Kit.dressRows(list);
            if (Kit.sunrise()) {   // a card, as the others of the page
                line.setPadding(a.dp(18), a.dp(8), a.dp(18), a.dp(8));
                line.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
            }
            into.addView(list, Ui.wide(a, 12));
        } catch (RuntimeException e) {
            CrashLog.note(a, "monk row", e);
        }
    }

    private static int minuteOfDay(long ms) {
        java.time.ZonedDateTime z = java.time.Instant.ofEpochMilli(ms).atZone(Store.zone());
        return z.getHour() * 60 + z.getMinute();
    }

    private static void start(final MainActivity a) {
        if (!ZenGate.pro(a)) {
            ProPrompt.show(a, DayPass.LOCK_STRICT, "Monk mode", Ui.dialogTheme(), () -> start(a));
            return;
        }
        // Monk mode itself decides: a slot's question comes first, then the person's own, and the rest after a run is told in a note
        a.startActivity(ZenActivity.intentManual(a));
    }
}
