package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A row of two or three choices where exactly one is picked, like Light / Night / Auto. */
final class Segmented extends LinearLayout {
    interface Listener {
        void onPicked(int index);
    }

    private final TextView[] items;
    private int selected = -1;
    private Listener listener;

    Segmented(Context c, String[] labels) {
        this(c, labels, Ui.modern ? 44 : 40);
    }

    /** {@code itemDp} is the height of one part: the track is 8dp taller than that. */
    Segmented(Context c, String[] labels, int itemDp) {
        super(c);
        setOrientation(LinearLayout.HORIZONTAL);
        int pad = Ui.dp(c, 4);
        setPadding(pad, pad, pad, pad);
        setBackground(Ui.modern ? Ui.box(c, Ui.TONAL, 0, 26) : Ui.box(c, Ui.SOFT, Ui.LINE, 16));   // Fluid Horizon: a pill track
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView t = new TextView(c);
            t.setText(labels[i]);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            t.setMinHeight(Ui.dp(c, itemDp));
            t.setMinimumHeight(Ui.dp(c, itemDp));
            t.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 6), 0);
            t.setOnClickListener(v -> pick(index, true));
            items[i] = t;
            addView(t, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    void setListener(Listener l) {
        this.listener = l;
    }

    int selected() {
        return selected;
    }

    /** Shows {@code index} as picked; tells the listener only when {@code notify} is true and it changed. */
    void pick(int index, boolean notify) {
        if (index < 0 || index >= items.length) return;
        boolean changed = index != selected;
        selected = index;
        Context c = getContext();
        for (int i = 0; i < items.length; i++) {
            boolean on = i == index;
            if (Ui.modern) {   // the picked one is a raised pill (white by day, a lighter charcoal by night) with the main ink
                items[i].setTextColor(on ? Ui.INK : Ui.MUTED);
                items[i].setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                items[i].setBackground(on ? Ui.box(c, Ui.night ? 0xFF262D33 : 0xFFFFFFFF, 0, 22) : Ui.pressable(c, 0x00FFFFFF, 0, 22, Ui.RIPPLE));
                if (on) items[i].setElevation(Ui.dp(c, 1));
                else items[i].setElevation(0f);
                continue;
            }
            items[i].setTextColor(on ? Ui.ON_FILL : Ui.MUTED);
            items[i].setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            items[i].setBackground(on ? Ui.box(c, Ui.TEAL, 0, 12) : Ui.pressable(c, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        }
        if (notify && changed && listener != null) listener.onPicked(index);
    }
}
