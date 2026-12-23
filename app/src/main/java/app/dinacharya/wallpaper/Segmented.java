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
    private final String[] names;
    private int selected = -1;
    private Listener listener;

    Segmented(Context c, String[] labels) {
        this(c, labels, Ui.modern ? 44 : 40);
    }

    /** {@code itemDp} is the height of one part: the track is 8dp taller than that. */
    Segmented(Context c, String[] labels, int itemDp) {
        super(c);
        setOrientation(LinearLayout.HORIZONTAL);
        if (!Kit.sunrise()) {   // Clean and Twilight: one outlined pill in parts. Sunrise: joined buttons
            setBackground(Kit.corners(c, 0, 24, 24, 24, 24));
            ((android.graphics.drawable.GradientDrawable) getBackground()).setStroke(Math.max(1, Ui.dp(c, 1)), line());
            setClipToOutline(true);
        }
        itemDp = Math.max(44, itemDp);
        names = labels;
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
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) lp.setMarginStart(Kit.sunrise() ? Ui.dp(c, 4) : 0);
            addView(t, lp);
        }
    }

    private static int line() {
        return Kit.clean() ? 0xFF74777F : Ui.night ? 0xFF899390 : 0xFF6F7977;
    }

    /** The line between two parts, at the start of the second. */
    private static final class Divider extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint();
        private final int w;

        Divider(int color, int w) {
            p.setColor(color);
            this.w = w;
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            int x = rtl ? getBounds().right - w : getBounds().left;
            c.drawRect(x, getBounds().top, x + w, getBounds().bottom, p);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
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
            items[i].setTypeface(Ui.words(true));
            items[i].setSelected(on);
            if (Kit.sunrise()) {
                float[] r = Kit.joined(c, i, items.length, 24, 10);
                items[i].setTextColor(on ? Ui.ON_FILL : Ui.INK);
                items[i].setBackground(Kit.touch(c, Kit.corners(c, on ? Ui.TEAL : Ui.TONAL, r[0], r[1], r[2], r[3]), r[0], r[1], r[2], r[3], Ui.RIPPLE));
                continue;
            }
            float[] r = Kit.joined(c, i, items.length, 24, 0);
            items[i].setTextColor(on ? Ui.T.onTab : Ui.MUTED);
            android.graphics.drawable.GradientDrawable g = Kit.corners(c, on ? Ui.TONAL : 0, r[0], r[1], r[2], r[3]);
            if (i > 0) g.setStroke(0, 0);
            items[i].setBackground(Kit.touch(c, g, r[0], r[1], r[2], r[3], Ui.RIPPLE));
            items[i].setForeground(i == 0 ? null : new Divider(line(), Math.max(1, Ui.dp(c, 1))));
            items[i].setText((on ? "\u2713  " : "") + Lang.tr(names[i]));   // a tick on the picked one, so that it is told by more than its colour
        }
        if (notify && changed && listener != null) listener.onPicked(index);
    }
}
