package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The two choices in the settings of a slot, with every option in view: what its alarm does (Ring, Vibrate, Silent, Off) and how firmly it
 * holds (Normal, Disciple mode, Monk mode).
 */
final class SlotChoices {
    /** The alarms in the order they are shown. */
    static final int[] ALERTS = {Routine.ALERT_RING, Routine.ALERT_VIBRATE, Routine.ALERT_SILENT, Routine.ALERT_NONE};
    private static final String[] ALERT_WORD = {"Ring", "Vibrate", "Silent", "Off"};
    private static final int[] ALERT_ICON = {Glyph.BELL, Glyph.VIBRATE, Glyph.MUTE, Glyph.BELL_OFF};
    private static final String[] ALERT_SAYS = {"Rings and asks you to start", "Vibrates and asks you to start", "Asks you to start, without sound", "No alarm for this slot"};

    /** The modes in the order they are shown. */
    private static final int[] MODES = {FocusMode.NORMAL, FocusMode.STRICT, FocusMode.ZEN};
    private static final String[] MODE_SAYS = {"No strict lock", "No app opens until it ends, calls still work", "Holds the whole phone, calls still work"};

    private SlotChoices() {
    }

    interface Picked {
        void picked(int value);
    }

    private static int place(int alert) {
        for (int i = 0; i < ALERTS.length; i++) if (ALERTS[i] == alert) return i;
        return 0;
    }

    /** The icon of what a slot's alarm does. */
    static int alertIcon(int alert) {
        return ALERT_ICON[place(alert)];
    }

    static String alertWord(int alert) {
        return ALERT_WORD[place(alert)];
    }

    /** The icon of a mode, or -1 for a normal slot. */
    static int modeIcon(boolean strict, boolean zen) {
        return zen ? Glyph.CANDLE : strict ? Glyph.LOCK : -1;
    }

    /** The small line above a choice. */
    static TextView over(Context c, String text) {
        return Ui.label(c, text, 13, Ui.MUTED, false);
    }

    private static int edge() {
        return Kit.clean() ? 0xFF74777F : Ui.night ? 0xFF899390 : 0xFF6F7977;
    }

    /** Four joined buttons with an icon over a word. {@code off}: the alarms as a whole are off, so none of them is shown as picked. */
    static View alerts(Context c, int alert, boolean off, Picked picked) {
        LinearLayout all = Kit.line(c);
        GradientDrawable frame = Kit.corners(c, 0, 14, 14, 14, 14);
        frame.setStroke(Math.max(1, Ui.dp(c, 1)), edge());
        all.setBackground(frame);
        all.setClipToOutline(true);
        for (int i = 0; i < ALERTS.length; i++) {
            final int value = ALERTS[i];
            boolean on = !off && value == alert;
            int ink = on ? Ui.ON_FILL : off ? Ui.MUTED : Ui.INK;
            LinearLayout part = Kit.column(c);
            part.setGravity(Gravity.CENTER);
            part.setMinimumHeight(Ui.dp(c, 60));
            part.setPadding(Ui.dp(c, 2), Ui.dp(c, 8), Ui.dp(c, 2), Ui.dp(c, 8));
            float s = i == 0 ? 14 : 0, e = i == ALERTS.length - 1 ? 14 : 0;
            boolean rtl = c.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            float l = rtl ? e : s, r = rtl ? s : e;
            part.setBackground(Kit.touch(c, Kit.corners(c, on ? Ui.TEAL : 0, l, r, r, l), l, r, r, l, Ui.RIPPLE));
            part.addView(new Glyph(c, ALERT_ICON[i], ink), new LinearLayout.LayoutParams(Ui.dp(c, 20), Ui.dp(c, 20)));
            TextView word = Ui.label(c, ALERT_WORD[i], 12, ink, on);
            word.setGravity(Gravity.CENTER);
            word.setMaxLines(1);   // not a single line: that would never be made smaller
            word.setAutoSizeTextTypeUniformWithConfiguration(7, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 18 * Math.max(1, Math.min(1.5f, c.getResources().getConfiguration().fontScale))));
            wl.topMargin = Ui.dp(c, 3);
            part.addView(word, wl);
            say(part, Lang.tr(ALERT_WORD[i]) + ". " + Lang.tr(ALERT_SAYS[i]), on);
            part.setOnClickListener(v -> picked.picked(value));
            if (i > 0) {
                View bar = new View(c);
                bar.setBackgroundColor(edge());
                all.addView(bar, new LinearLayout.LayoutParams(Math.max(1, Ui.dp(c, 1)), ViewGroup.LayoutParams.MATCH_PARENT));
            }
            all.addView(part, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        return all;
    }

    /** What the picked alarm does, in a line. */
    static String alertSays(Routine.Block b, boolean off) {
        if (off) return "Alarms are off. Tap to turn them on.";
        return b.wake ? "This is the wake-up alarm" : ALERT_SAYS[place(b.alert)];
    }

    /** Three buttons under each other: the icon, the name and a line that says what the mode does; the picked one has an edge and a tick. */
    static View modes(Context c, boolean strict, boolean zen, boolean every, Picked picked) {
        LinearLayout all = Kit.column(c);
        int now = zen ? FocusMode.ZEN : strict ? FocusMode.STRICT : FocusMode.NORMAL;
        for (int i = 0; i < MODES.length; i++) {
            final int value = MODES[i];
            boolean on = value == now;
            LinearLayout row = Kit.line(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(Ui.dp(c, 60));
            row.setPaddingRelative(Ui.dp(c, 14), Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8));
            GradientDrawable g = Kit.corners(c, on ? Ui.TONAL : 0, 14, 14, 14, 14);
            g.setStroke(Ui.dp(c, on ? 2 : 1), on ? Ui.TEAL : edge());
            row.setBackground(Kit.touch(c, g, 14, 14, 14, 14, Ui.RIPPLE));
            int ink = on && Kit.clean() ? Ui.T.deep : Ui.INK;
            row.addView(new Glyph(c, i == 0 ? Glyph.UNLOCK : modeIcon(true, value == FocusMode.ZEN), ink), new LinearLayout.LayoutParams(Ui.dp(c, 22), Ui.dp(c, 22)));
            LinearLayout words = Kit.column(c);
            words.addView(Ui.label(c, FocusMode.NAMES[value], 15, ink, true), Ui.wide(c, 0));
            // a Disciple lock of a few apps for the activity: it holds those, not every app
            String saysIt = on && value == FocusMode.STRICT && !every ? "Only the apps in your lock stay shut, calls still work" : MODE_SAYS[i];
            words.addView(Ui.label(c, saysIt, 13, on ? ink : Ui.MUTED, false), Ui.wide(c, 0));
            LinearLayout.LayoutParams wl = Kit.grow();
            wl.setMarginStart(Ui.dp(c, 14));
            row.addView(words, wl);
            if (on) row.addView(new Glyph(c, Glyph.CHECK, Ui.TEAL), Kit.start(c, Ui.dp(c, 20), Ui.dp(c, 20), 8));
            say(row, Lang.tr(FocusMode.NAMES[value]) + ". " + Lang.tr(saysIt), on);
            row.setOnClickListener(v -> picked.picked(value));
            all.addView(row, Ui.wide(c, i == 0 ? 0 : 8));
        }
        return all;
    }

    private static void say(View v, String text, boolean on) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setSelected(on);
        v.setContentDescription(text + (on ? ", " + Lang.tr("selected") : ""));
    }
}
