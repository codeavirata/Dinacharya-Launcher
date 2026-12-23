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
            LinearLayout line = new LinearLayout(a);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12));
            line.setBackground(Ui.box(a, Ui.SURFACE, Ui.EDGE, 20));
            Glyph glass = new Glyph(a, Glyph.HOURGLASS, Ui.MUTED);
            glass.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
            glass.setBackground(Ui.box(a, Ui.TONAL, 0, 999));
            line.addView(glass, new LinearLayout.LayoutParams(a.dp(40), a.dp(40)));
            LinearLayout words = new LinearLayout(a);
            words.setOrientation(LinearLayout.VERTICAL);
            words.addView(Ui.label(a, "Start Monk mode", 15, ready || !pro ? Ui.INK : Ui.MUTED, true));
            words.addView(Ui.label(a, sub, 13, Ui.MUTED, false), Ui.wide(a, 1));
            LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            wl.setMarginStart(a.dp(12));
            wl.setMarginEnd(a.dp(8));
            line.addView(words, wl);
            line.addView(new Glyph(a, Glyph.CHEVRON, Ui.MUTED), new LinearLayout.LayoutParams(a.dp(14), a.dp(14)));
            line.setClickable(true);
            line.setContentDescription(Lang.tr("Start Monk mode"));
            line.setOnClickListener(v -> start(a));
            into.addView(line, Ui.wide(a, 12));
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
