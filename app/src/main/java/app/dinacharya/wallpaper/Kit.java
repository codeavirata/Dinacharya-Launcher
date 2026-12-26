package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The parts the three themes are built from, each in the shape its design gives it: the head of a page, the tabs, the joined tiles, the rows
 * of a list with their icon grounds, the buttons and the cards. {@link Ui} has the colours; the sizes here are those of the approved pictures
 * (390 wide).
 */
final class Kit {
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private Kit() {
    }

    static boolean sunrise() {
        return Looks.sun(Ui.look);
    }

    static boolean clean() {
        return Ui.look == Looks.CLEAN;
    }

    static boolean twilight() {
        return Ui.look == Looks.TWILIGHT;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }

    static LinearLayout line(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }

    static LinearLayout.LayoutParams grow() {
        return new LinearLayout.LayoutParams(0, WRAP, 1f);
    }

    static LinearLayout.LayoutParams start(Context c, int w, int h, float startDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMarginStart(Ui.dp(c, startDp));
        return p;
    }

    /** A ground with its own radius for each corner (top left, top right, bottom right, bottom left), in dp. */
    static GradientDrawable corners(Context c, int fill, float tl, float tr, float br, float bl) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        float a = Ui.dp(c, tl), b = Ui.dp(c, tr), d = Ui.dp(c, br), e = Ui.dp(c, bl);
        g.setCornerRadii(new float[]{a, a, b, b, d, d, e, e});
        return g;
    }

    static Drawable touch(Context c, GradientDrawable ground, float tl, float tr, float br, float bl, int ripple) {
        return new RippleDrawable(ColorStateList.valueOf(ripple), ground, corners(c, 0xFFFFFFFF, tl, tr, br, bl));
    }

    /** The radii of part {@code i} of {@code n} joined side by side: round at the two ends, nearly square where they meet. */
    static float[] joined(Context c, int i, int n, float out, float in) {
        boolean rtl = c.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        boolean first = rtl ? i == n - 1 : i == 0, last = rtl ? i == 0 : i == n - 1;
        float l = first ? out : in, r = last ? out : in;
        return new float[]{l, r, r, l};
    }

    // ------------------------------------------------------------------ the head of a page

    /** A small rounded label with an icon over a title (Twilight). */
    static LinearLayout pill(Context c, int glyph, String text) {
        LinearLayout p = line(c);
        p.setMinimumHeight(Ui.dp(c, 32));
        p.setPaddingRelative(Ui.dp(c, 10), Ui.dp(c, 4), Ui.dp(c, 14), Ui.dp(c, 4));
        p.setBackground(Ui.box(c, DaySky.alpha(Ui.TONAL, 0.78f), 0, 16));
        p.addView(new Glyph(c, glyph, Ui.INK), new LinearLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18)));
        TextView t = Ui.label(c, text, 14, Ui.INK, true);
        p.addView(t, start(c, WRAP, WRAP, 8));
        p.setTag(t);
        return p;
    }

    /** What a head is made of, for the pages that change its words later. */
    static final class Head {
        LinearLayout view;
        TextView title, sub;
    }

    /**
     * The head of a page. Twilight: a small label with an icon, then a large light title. Sunrise: a title with a quiet line under it. Clean: a
     * plain title. The {@code ends} (buttons) stand at the end of the title's line. {@code sub} may be null.
     */
    static Head head(Context c, int glyph, String title, String sub, View... ends) {
        Head h = new Head();
        h.view = column(c);
        h.view.setPaddingRelative(Ui.dp(c, 4), 0, 0, 0);
        if (twilight() && sub != null) {
            LinearLayout p = pill(c, glyph, sub);
            h.sub = (TextView) p.getTag();
            h.view.addView(p, Ui.wrap(c, 0));
        }
        LinearLayout row = line(c);
        row.setMinimumHeight(Ui.dp(c, clean() ? 56 : 48));
        LinearLayout words = column(c);
        h.title = Ui.display(c, title, twilight() ? 32 : clean() ? 24 : 28, Ui.INK);
        words.addView(h.title, Ui.wide(c, 0));
        if (!twilight()) {
            h.sub = Ui.label(c, sub == null ? "" : sub, clean() ? 14 : 15, Ui.MUTED, false);
            h.sub.setVisibility(sub == null ? View.GONE : View.VISIBLE);
            words.addView(h.sub, Ui.wide(c, 0));
        }
        row.addView(words, grow());
        for (View e : ends) {
            if (e == null) continue;
            LinearLayout.LayoutParams lp = e.getLayoutParams() instanceof LinearLayout.LayoutParams ? (LinearLayout.LayoutParams) e.getLayoutParams()
                    : new LinearLayout.LayoutParams(WRAP, WRAP);
            row.addView(e, lp);
        }
        h.view.addView(row, Ui.wide(c, twilight() && sub != null ? 6 : 0));
        return h;
    }

    /** A 48dp icon button for the end of a head: plain in every theme, as in the pictures. */
    static View action(Context c, int glyph, String says, View.OnClickListener click) {
        Glyph g = new Glyph(c, glyph, Ui.MUTED);
        int in = Ui.dp(c, 12);
        g.setPadding(in, in, in, in);
        return action(c, g, says, click);
    }

    static View action(Context c, View icon, String says, View.OnClickListener click) {
        icon.setBackground(Ui.pressable(c, 0x00FFFFFF, 0, 24, Ui.RIPPLE));
        icon.setContentDescription(Lang.tr(says));
        icon.setTooltipText(Lang.tr(says));
        icon.setClickable(true);
        icon.setFocusable(true);
        icon.setOnClickListener(click);
        icon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48)));
        return icon;
    }

    // ------------------------------------------------------------------ tabs

    /** The parts of a page: three joined buttons in Sunrise, words with a line under the one that is on in Clean and Twilight. */
    static final class Tabs extends LinearLayout {
        private final TextView[] items;
        private int picked = -1;
        private Segmented.Listener listener;

        Tabs(Context c, String[] names) {
            super(c);
            setOrientation(VERTICAL);
            setClipChildren(false);
            LinearLayout row = line(c);
            items = new TextView[names.length];
            for (int i = 0; i < names.length; i++) {
                final int at = i;
                TextView t = Ui.label(c, names[i], 14, Ui.INK, true);
                t.setGravity(Gravity.CENTER);
                t.setMaxLines(Lang.tr(names[i]).indexOf(' ') > 0 ? 2 : 1);   // one word is never broken: with big letters it gets smaller
                t.setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
                t.setPadding(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
                t.setMinHeight(Ui.dp(c, 48));
                t.setMinimumHeight(Ui.dp(c, 48));
                t.setOnClickListener(v -> pick(at, true));
                items[i] = t;
                LayoutParams lp = new LayoutParams(0, MATCH, 1f);
                if (sunrise() && i > 0) lp.setMarginStart(Ui.dp(c, 4));
                row.addView(t, lp);
            }
            addView(row, new LayoutParams(MATCH, WRAP));
            if (!sunrise()) addView(Ui.rule(c), new LayoutParams(MATCH, Math.max(1, Ui.dp(c, 1))));
        }

        void setListener(Segmented.Listener l) {
            listener = l;
        }

        int picked() {
            return picked;
        }

        void pick(int at, boolean tell) {
            boolean changed = at != picked;
            picked = at;
            Context c = getContext();
            for (int i = 0; i < items.length; i++) {
                boolean on = i == at;
                items[i].setSelected(on);
                if (sunrise()) {
                    float[] r = joined(c, i, items.length, 24, 10);
                    items[i].setTextColor(on ? Ui.ON_FILL : Ui.INK);
                    items[i].setBackground(touch(c, corners(c, on ? Ui.TEAL : Ui.TONAL, r[0], r[1], r[2], r[3]), r[0], r[1], r[2], r[3], Ui.RIPPLE));
                } else {
                    items[i].setTextColor(on ? Ui.TEAL_DARK : Ui.MUTED);
                    items[i].setBackground(new RippleDrawable(ColorStateList.valueOf(Ui.RIPPLE), on ? new Underline(c) : null, new android.graphics.drawable.ColorDrawable(0xFFFFFFFF)));
                }
            }
            if (tell && changed && listener != null) listener.onPicked(at);
        }
    }

    /** The line under the tab that is on: 3dp, across the tab in Clean, with round top corners and a margin in Twilight. */
    private static final class Underline extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private final boolean inset = twilight();

        Underline(Context c) {
            dp = c.getResources().getDisplayMetrics().density;
            p.setColor(Ui.TEAL_DARK);
        }

        @Override
        public void draw(Canvas c) {
            float b = getBounds().bottom, l = getBounds().left + (inset ? 12 * dp : 0), r = getBounds().right - (inset ? 12 * dp : 0);
            c.save();
            c.clipRect(l, b - 3 * dp, r, b);
            c.drawRoundRect(l, b - 3 * dp, r, b + 3 * dp, inset ? 3 * dp : 0, inset ? 3 * dp : 0, p);
            c.restore();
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

    // ------------------------------------------------------------------ icons on their grounds

    /** The icon of a type of activity. */
    static int glyphOf(int type) {
        switch (type) {
            case Looks.EXERCISE: return Glyph.FLAME;
            case Looks.MEAL: return Glyph.COFFEE;
            case Looks.OWN: return Glyph.SUN;
            case Looks.REST: return Glyph.HOURGLASS;
            case Looks.NIGHT: return Glyph.MOON;
            default: return Glyph.BOOK;
        }
    }

    /** The five grounds the rows of a list go through (Settings), as types of {@link Looks}. */
    private static final int[] SUN_TURN = {Looks.MEAL, Looks.STUDY, Looks.EXERCISE, Looks.OWN, Looks.REST};
    private static final int[] CLEAN_TURN = {Looks.MEAL, Looks.STUDY, Looks.OWN, Looks.EXERCISE, Looks.AFFAIRS};

    /** The icon of a row in the shape of the theme: an arch (Sunrise, 48dp), a circle (Clean, 40dp; Twilight, 44dp). {@code turn} picks its colour. */
    static View badge(Context c, int glyph, int turn) {
        int t = Math.floorMod(turn, 5);
        int type = clean() ? CLEAN_TURN[t] : SUN_TURN[t];
        if (twilight()) return badge(c, glyph, Ui.T.now, Ui.T.nowInk);
        return badge(c, glyph, Looks.ground(Ui.look, Ui.night, type), Looks.words(Ui.look, Ui.night, type));
    }

    static View typeBadge(Context c, int type) {
        if (twilight()) return badge(c, glyphOf(type), Ui.T.now, Ui.T.nowInk);
        return badge(c, glyphOf(type), Looks.ground(Ui.look, Ui.night, type), Looks.words(Ui.look, Ui.night, type));
    }

    static View badge(Context c, int glyph, int fill, int ink) {
        Glyph g = new Glyph(c, glyph, ink);
        int in = Ui.dp(c, sunrise() ? 12.5f : clean() ? 9 : 10), size = Ui.dp(c, badgeDp());
        g.setPadding(in, in, in, in);
        g.setBackground(sunrise() ? corners(c, fill, 24, 24, 8, 8) : Ui.box(c, fill, 0, 24));
        g.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        g.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return g;
    }

    static int badgeDp() {
        return sunrise() ? 48 : clean() ? 40 : 44;
    }

    /** Twilight's large round icon with a soft edge of light round it. {@code kc} is its colour, {@code on} what it stands on. */
    static View orb(Context c, int glyph, int kc, int on, float sizeDp) {
        FrameLayout f = new FrameLayout(c);
        boolean big = sizeDp >= 80;
        float halo = big ? 22 : 6;
        final int disc = DaySky.mix(on, kc, 0.22f);
        final int near = DaySky.alpha(kc, 0.12f), far = DaySky.alpha(kc, 0.06f);
        final float dp = c.getResources().getDisplayMetrics().density;
        f.setBackground(new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas cv) {
                float x = getBounds().exactCenterX(), y = getBounds().exactCenterY(), r = sizeDp / 2f * dp;
                if (big) {
                    p.setColor(far);
                    cv.drawCircle(x, y, r + 22 * dp, p);
                }
                p.setColor(near);
                cv.drawCircle(x, y, r + (big ? 10 : 6) * dp, p);
                p.setColor(disc);
                cv.drawCircle(x, y, r, p);
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(android.graphics.ColorFilter x) {
            }

            @Override
            public int getOpacity() {
                return android.graphics.PixelFormat.TRANSLUCENT;
            }
        });
        int g = Ui.dp(c, big ? 40 : sizeDp / 2f);
        f.addView(new Glyph(c, glyph, kc), new FrameLayout.LayoutParams(g, g, Gravity.CENTER));
        int whole = Ui.dp(c, sizeDp + 2 * halo);
        f.setLayoutParams(new LinearLayout.LayoutParams(whole, whole));
        f.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return f;
    }

    /** The large picture of a screen: Twilight's 88dp orb with its two rings of light, or a large ground in the shape of the theme. */
    static View mark(Context c, int glyph, int type, int on) {
        View m;
        if (twilight()) {
            m = orb(c, glyph, Looks.strong(Ui.look, Ui.night, type), on, 88);
        } else {
            Glyph g = new Glyph(c, glyph, Looks.words(Ui.look, Ui.night, type));
            int in = Ui.dp(c, 26), size = Ui.dp(c, 92);
            float foot = sunrise() ? 16 : 46;
            g.setPadding(in, in, in, in);
            g.setBackground(corners(c, Looks.ground(Ui.look, Ui.night, type), 46, 46, foot, foot));
            g.setLayoutParams(new LinearLayout.LayoutParams(size, size));
            g.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            m = g;
        }
        ((LinearLayout.LayoutParams) m.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;
        return m;
    }

    /** Words with an icon before them, the two in the middle together. */
    private static final class Led extends TextView {
        Led(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            android.text.Layout l = getLayout();
            Drawable d = getCompoundDrawablesRelative()[0];
            if (l == null || d == null) {
                super.onDraw(c);
                return;
            }
            float words = 0;
            for (int i = 0; i < l.getLineCount(); i++) words = Math.max(words, l.getLineWidth(i));
            float free = getWidth() - getPaddingLeft() - getPaddingRight() - words - d.getIntrinsicWidth() - getCompoundDrawablePadding();
            c.save();
            c.translate(Math.max(0, free / 2f) * (getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -1 : 1), 0);
            super.onDraw(c);
            c.restore();
        }
    }

    /** A 56dp pill whose words can change later, with an icon at the start of them ({@code edge} is its outline, 0 for none). */
    static TextView words(Context c, int glyph, String label, int fill, int ink, int edge, View.OnClickListener click) {
        TextView t = glyph < 0 ? new TextView(c) : new Led(c);
        t.setText(label);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16);
        t.setTextColor(ink);
        t.setTypeface(Ui.words(true));
        t.setFontFeatureSettings("tnum");
        t.setGravity(glyph < 0 ? Gravity.CENTER : Gravity.START | Gravity.CENTER_VERTICAL);
        if (glyph >= 0) {
            t.setCompoundDrawablesRelativeWithIntrinsicBounds(Glyph.drawable(c, glyph, ink, Ui.dp(c, 20)), null, null, null);
            t.setCompoundDrawablePadding(Ui.dp(c, 8));
        }
        t.setMinHeight(Ui.dp(c, 56));
        t.setPadding(Ui.dp(c, 24), Ui.dp(c, 6), Ui.dp(c, 24), Ui.dp(c, 6));
        t.setBackground(Ui.pressable(c, fill == 0 ? 0x00FFFFFF : fill, edge, 28, DaySky.alpha(ink, 0.2f)));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(click);
        Ui.springy(t);
        return t;
    }

    /** Three faint circles round a point near the top of the screen (Twilight): 230, 350 and 480dp across. */
    static final class Rings extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp, y;
        private final int color;
        private final float[] strength;

        Rings(Context c, int color, float yDp, float... strength) {
            dp = c.getResources().getDisplayMetrics().density;
            y = yDp;
            this.color = color;
            this.strength = strength;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, dp));
        }

        @Override
        public void draw(Canvas c) {
            float x = getBounds().exactCenterX();
            float[] r = {115, 175, 240};
            for (int i = 0; i < r.length; i++) {
                p.setColor(DaySky.alpha(color, strength[i]));
                c.drawCircle(x, y * dp, r[i] * dp, p);
            }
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

    // ------------------------------------------------------------------ cards and rows

    /** Twilight's tall card: 28dp corners and 20dp of room. */
    static LinearLayout hero(Context c, int fill) {
        LinearLayout h = column(c);
        int in = Ui.dp(c, 20);
        h.setPadding(in, in, in, in);
        h.setBackground(corners(c, fill, 28, 28, 28, 28));
        return h;
    }

    /** A plain card of the theme with its own padding. */
    static LinearLayout card(Context c) {
        LinearLayout h = column(c);
        int x = Ui.dp(c, twilight() ? 18 : 20), y = Ui.dp(c, 18);
        h.setPadding(x, y, x, y);
        h.setBackground(corners(c, Ui.SURFACE, cardR(), cardR(), cardR(), cardR()));
        return h;
    }

    static float cardR() {
        return sunrise() ? 28 : clean() ? 20 : 24;
    }

    /**
     * Gives the rows of a list their grounds, once they are all in it: nothing in Sunrise (they stand on the page), blocks 2dp apart with round
     * ends in Clean, one rounded piece with hairlines in Twilight.
     */
    static void dressRows(LinearLayout list) {
        Context c = list.getContext();
        java.util.List<View> rows = new java.util.ArrayList<>();
        for (int i = 0; i < list.getChildCount(); i++) if (list.getChildAt(i).getVisibility() != View.GONE) rows.add(list.getChildAt(i));
        for (int i = 0; i < rows.size(); i++) {
            View v = rows.get(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
            float top = i == 0 ? cardR() : clean() ? 4 : 0, foot = i == rows.size() - 1 ? cardR() : clean() ? 4 : 0;
            if (sunrise()) {
                v.setBackground(Ui.pressable(c, 0x00FFFFFF, 0, 20, Ui.RIPPLE));
                continue;
            }
            lp.topMargin = i == 0 ? 0 : clean() ? Ui.dp(c, 2) : Math.max(1, Ui.dp(c, 1));
            v.setLayoutParams(lp);
            v.setBackground(touch(c, corners(c, Ui.SURFACE, top, top, foot, foot), top, top, foot, foot, Ui.RIPPLE));
        }
        if (twilight()) list.setBackground(corners(c, Ui.LINE, cardR(), cardR(), cardR(), cardR()));   // seen between the rows as hairlines
    }

    /** One row: the icon on its ground, a title with a line under it, and something at the end (may be null). */
    static LinearLayout row(Context c, View badge, String title, String sub, View end) {
        LinearLayout r = line(c);
        r.setMinimumHeight(Ui.dp(c, sunrise() ? 74 : 72));
        int side = Ui.dp(c, sunrise() ? 0 : clean() ? 16 : 18);
        r.setPaddingRelative(side, Ui.dp(c, 8), side, Ui.dp(c, 8));
        if (badge != null) r.addView(badge);
        LinearLayout words = column(c);
        words.addView(Ui.label(c, title, 16, Ui.INK, sunrise()), Ui.wide(c, 0));
        if (sub != null && !sub.isEmpty()) words.addView(Ui.label(c, sub, sunrise() ? 13 : 14, Ui.MUTED, false), Ui.wide(c, 0));
        LinearLayout.LayoutParams wl = grow();
        wl.setMarginStart(Ui.dp(c, badge == null ? 0 : sunrise() ? 14 : 16));
        wl.setMarginEnd(Ui.dp(c, 12));
        r.addView(words, wl);
        if (end != null) r.addView(end);
        return r;
    }

    static View chevron(Context c) {
        Glyph g = new Glyph(c, Glyph.CHEVRON, Ui.MUTED);
        g.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 22), Ui.dp(c, 22)));
        if (c.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) g.setScaleX(-1f);
        return g;
    }

    // ------------------------------------------------------------------ buttons

    /** A main answer: a 56dp pill with an icon before its word. */
    static View answer(Context c, boolean primary, int glyph, String label, View.OnClickListener click) {
        LinearLayout pill = line(c);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumHeight(Ui.dp(c, 56));
        pill.setPadding(Ui.dp(c, 10), Ui.dp(c, 4), Ui.dp(c, 10), Ui.dp(c, 4));
        pill.setBackground(primary ? Ui.pressable(c, Ui.BTN, 0, 28, DaySky.alpha(Ui.BTN_INK, 0.24f)) : Ui.pressable(c, Ui.TONAL, 0, 28, Ui.RIPPLE));
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setContentDescription(Lang.tr(label));
        pill.setOnClickListener(click);
        Ui.springy(pill);
        int ink = primary ? Ui.BTN_INK : Ui.INK;
        if (clean() && (glyph == Glyph.CHECK || glyph == Glyph.COFFEE)) glyph = -1;   // Finish and Break are words alone in Clean
        if (glyph >= 0) pill.addView(new Glyph(c, glyph, ink), new LinearLayout.LayoutParams(Ui.dp(c, 20), Ui.dp(c, 20)));
        TextView t = Ui.label(c, label, 16, ink, true);
        t.setMaxLines(2);
        t.setGravity(Gravity.CENTER);
        pill.addView(t, start(c, WRAP, WRAP, glyph >= 0 ? 8 : 0));
        return pill;
    }

    /** One of the smaller answers: what it is called, its icon and what it does. */
    static final class Small {
        final int glyph;
        final String label;
        final View.OnClickListener click;

        Small(int glyph, String label, View.OnClickListener click) {
            this.glyph = glyph;
            this.label = label;
            this.click = click;
        }
    }

    /**
     * The smaller answers in one line. Sunrise: three joined cards, the icon over the word. Clean: three joined tinted tiles with the words
     * under them. Twilight: outlined chips that go to a second line when they need to. {@code made} gets each view, for the walkthrough.
     */
    static View smalls(Context c, java.util.List<Small> list, java.util.function.BiConsumer<Integer, View> made) {
        if (twilight()) {
            Glass.Flow flow = new Glass.Flow(c, 8, 0);
            for (int i = 0; i < list.size(); i++) {
                Small s = list.get(i);
                View v = assist(c, s.glyph, s.label, s.click);
                flow.addView(v);
                if (made != null) made.accept(i, v);
            }
            return flow;
        }
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < list.size(); i++) {
            Small s = list.get(i);
            float[] r = joined(c, i, list.size(), 28, sunrise() ? 10 : 8);
            LinearLayout cell = column(c);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setContentDescription(Lang.tr(s.label));
            cell.setOnClickListener(s.click);
            TextView t = Ui.label(c, s.label, 13, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setMaxLines(2);
            if (sunrise()) {
                cell.setPadding(Ui.dp(c, 6), Ui.dp(c, 16), Ui.dp(c, 6), Ui.dp(c, 14));
                cell.setBackground(touch(c, corners(c, Ui.SURFACE, r[0], r[1], r[2], r[3]), r[0], r[1], r[2], r[3], Ui.RIPPLE));
                cell.addView(new Glyph(c, s.glyph, Ui.INK), new LinearLayout.LayoutParams(Ui.dp(c, 24), Ui.dp(c, 24)));
                cell.addView(t, Ui.wide(c, 6));
            } else {
                int tint = Ui.T.tile, ink = Ui.T.deep;
                FrameLayout tile = new FrameLayout(c);
                tile.setBackground(corners(c, tint, r[0], r[1], r[2], r[3]));
                tile.setForeground(touch(c, corners(c, 0, 0, 0, 0, 0), r[0], r[1], r[2], r[3], Ui.RIPPLE));
                tile.setDuplicateParentStateEnabled(true);
                tile.addView(new Glyph(c, s.glyph, ink), new FrameLayout.LayoutParams(Ui.dp(c, 24), Ui.dp(c, 24), Gravity.CENTER));
                cell.addView(tile, new LinearLayout.LayoutParams(MATCH, Ui.dp(c, 56)));
                cell.addView(t, Ui.wide(c, 6));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, 1f);
            if (i > 0) lp.setMarginStart(Ui.dp(c, 4));
            row.addView(cell, lp);
            if (made != null) made.accept(i, cell);
        }
        return row;
    }

    /** An outlined chip with an icon: 40dp high to see, 48dp to touch. */
    static View assist(Context c, int glyph, String label, View.OnClickListener click) {
        LinearLayout chip = line(c);
        chip.setMinimumHeight(Ui.dp(c, 48));
        chip.setPaddingRelative(Ui.dp(c, 14), 0, Ui.dp(c, 14), 0);
        int up = Ui.dp(c, 4), ink = Ui.night ? 0xFFDEE4E2 : 0xFF26403B;
        chip.setBackground(new android.graphics.drawable.InsetDrawable(Ui.pressable(c, 0x00FFFFFF, Ui.night ? 0xFF899390 : 0xFF6F7977, 12, Ui.RIPPLE), 0, up, 0, up));
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(click);
        chip.addView(new Glyph(c, glyph, ink), new LinearLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18)));
        chip.addView(Ui.label(c, label, 14, ink, true), start(c, WRAP, WRAP, 8));
        return chip;
    }

    /**
     * A choice among a few, such as which routine: filled when it is on. Sunrise and its 48dp pills; Clean and Twilight have 40dp chips with 12dp
     * corners and a tick on the chosen one.
     */
    static View choice(Context c, String text, boolean on, int glyphOff, View.OnClickListener click) {
        LinearLayout chip = line(c);
        chip.setMinimumHeight(Ui.dp(c, 48));
        int ink;
        if (sunrise()) {
            ink = on ? Ui.ON_FILL : Ui.INK;
            chip.setPaddingRelative(Ui.dp(c, 18), 0, Ui.dp(c, 18), 0);
            chip.setBackground(Ui.pressable(c, on ? Ui.TEAL : Ui.TONAL, 0, 24, Ui.RIPPLE));
        } else {
            ink = on ? (clean() ? Ui.T.deep : Ui.T.onTab) : clean() ? Ui.INK : Ui.MUTED;
            chip.setPaddingRelative(Ui.dp(c, 14), 0, Ui.dp(c, 14), 0);
            int up = Ui.dp(c, 4);
            chip.setBackground(new android.graphics.drawable.InsetDrawable(Ui.pressable(c, on ? Ui.TONAL : 0x00FFFFFF, on ? 0 : clean() ? 0xFF74777F : 0xFF7C8784, 12, Ui.RIPPLE), 0, up, 0, up));
            int g = on ? Glyph.CHECK : glyphOff;
            if (g >= 0) {
                LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18));
                gl.setMarginEnd(Ui.dp(c, 6));
                chip.addView(new Glyph(c, g, ink), gl);
            }
        }
        TextView t = Ui.label(c, text, 14, ink, true);
        t.setSingleLine(true);
        chip.addView(t);
        chip.setSelected(on);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setContentDescription(text + (on ? ", " + Lang.tr("selected") : ""));
        chip.setOnClickListener(click);
        return chip;
    }

    /** A small tinted fact with an icon (Twilight): the time of a slot, what is left of it. */
    static View fact(Context c, int glyph, String text, int fill, int ink) {
        LinearLayout f = line(c);
        f.setMinimumHeight(Ui.dp(c, 28));
        f.setPaddingRelative(Ui.dp(c, 10), Ui.dp(c, 3), Ui.dp(c, 10), Ui.dp(c, 3));
        f.setBackground(corners(c, fill, 8, 8, 8, 8));
        f.addView(new Glyph(c, glyph, ink), new LinearLayout.LayoutParams(Ui.dp(c, 16), Ui.dp(c, 16)));
        f.addView(Ui.label(c, text, 13, ink, true), start(c, WRAP, WRAP, 6));
        return f;
    }

    /** How far a slot has come: one bar, or, in Clean, two pieces with a gap (what has passed and what is left). */
    static View progress(Context c, final float frac, int done, int rest, float heightDp) {
        LinearLayout bar = new LinearLayout(c);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        float f = Math.max(0.03f, Math.min(0.97f, frac));
        if (clean()) {
            View a = new View(c), b = new View(c);
            a.setBackground(corners(c, done, heightDp / 2, heightDp / 2, heightDp / 2, heightDp / 2));
            b.setBackground(corners(c, rest, heightDp / 2, heightDp / 2, heightDp / 2, heightDp / 2));
            bar.addView(a, new LinearLayout.LayoutParams(0, MATCH, f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, 1 - f);
            lp.setMarginStart(Ui.dp(c, 4));
            bar.addView(b, lp);
        } else {
            bar.setBackground(corners(c, rest, heightDp / 2, heightDp / 2, heightDp / 2, heightDp / 2));
            View a = new View(c);
            a.setBackground(corners(c, done, heightDp / 2, heightDp / 2, heightDp / 2, heightDp / 2));
            bar.addView(a, new LinearLayout.LayoutParams(0, MATCH, f));
            bar.addView(new View(c), new LinearLayout.LayoutParams(0, MATCH, 1 - f));
        }
        bar.setLayoutParams(new LinearLayout.LayoutParams(MATCH, Ui.dp(c, heightDp)));
        return bar;
    }

    // ------------------------------------------------------------------ pages that open over another

    /** A page of its own: the way back and the title in one line, the content that scrolls, and a foot that stays in place. */
    static final class Frame {
        LinearLayout root, bar, body, foot;
        TextView title;
        android.widget.ScrollView scroll;
    }

    /** {@code back} may be null (a first-run page has no way back); {@code title} may be null too, and then there is no bar. */
    static Frame frame(android.app.Activity a, String title, Runnable back, View... ends) {
        Frame f = new Frame();
        f.root = new LinearLayout(a);
        f.root.setOrientation(LinearLayout.VERTICAL);
        if (title != null) {
            f.bar = line(a);
            f.bar.setMinimumHeight(Ui.dp(a, 64));
            f.bar.setPaddingRelative(Ui.dp(a, back == null ? 20 : 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 4));
            if (back != null) f.bar.addView(Ui.back(a, "Back", v -> back.run()), new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48)));
            f.title = Ui.display(a, title, twilight() ? 22 : 24, Ui.INK);
            if (twilight()) f.title.setTypeface(Ui.words(false));
            LinearLayout.LayoutParams tl = grow();
            tl.setMarginStart(Ui.dp(a, back == null ? 0 : 6));
            f.bar.addView(f.title, tl);
            for (View e : ends) if (e != null) f.bar.addView(e);
            f.root.addView(f.bar, new LinearLayout.LayoutParams(MATCH, WRAP));
        }
        f.scroll = new android.widget.ScrollView(a);
        f.scroll.setFillViewport(true);
        f.scroll.setVerticalScrollBarEnabled(false);
        f.body = column(a);
        f.body.setPadding(Ui.dp(a, 16), Ui.dp(a, title == null ? 20 : 4), Ui.dp(a, 16), Ui.dp(a, 24));
        f.scroll.addView(f.body, new ViewGroup.LayoutParams(MATCH, WRAP));
        f.root.addView(f.scroll, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        f.foot = column(a);
        f.foot.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 12));
        f.foot.setVisibility(View.GONE);
        f.root.addView(f.foot, new LinearLayout.LayoutParams(MATCH, WRAP));
        return f;
    }

    /** The card that says the most important thing of a page: a large icon, then a small line (may be null), a title and a line (may be null). */
    static LinearLayout heroCard(Context c, int glyph, String small, String title, String sub) {
        LinearLayout h = twilight() ? hero(c, Ui.T.now) : card(c);
        if (sunrise()) h.setBackground(corners(c, Ui.TONAL, 28, 28, 28, 28));
        return heroRow(c, h, glyph, small, title, sub, twilight() ? Ui.T.now : Ui.SURFACE);
    }

    static LinearLayout heroRow(Context c, LinearLayout into, int glyph, String small, String title, String sub, int on) {
        LinearLayout r = line(c);
        r.addView(twilight() ? orb(c, glyph, Ui.TEAL_DARK, on, 48) : badge(c, glyph, 1));
        LinearLayout w = column(c);
        if (small != null) w.addView(Ui.label(c, small, 13, Ui.INK, true), Ui.wide(c, 0));
        w.addView(Ui.label(c, title, 17, Ui.INK, true), Ui.wide(c, small == null ? 0 : 1));
        if (sub != null) w.addView(Ui.label(c, sub, 14, DaySky.alpha(Ui.INK, 0.82f), false), Ui.wide(c, 2));
        LinearLayout.LayoutParams wl = grow();
        wl.setMarginStart(Ui.dp(c, 14));
        r.addView(w, wl);
        into.addView(r, Ui.wide(c, 0));
        return into;
    }

    /** The small heading over a group. */
    static TextView over(Context c, String text) {
        TextView t = Ui.eyebrow(c, text);
        t.setPaddingRelative(Ui.dp(c, sunrise() ? 4 : clean() ? 8 : 16), 0, 0, 0);
        return t;
    }

    /** An answer in plain words: 48dp to touch, in the accent. */
    static TextView link(Context c, String text, View.OnClickListener click) {
        TextView t = Ui.label(c, text, 14, Ui.TEAL_DARK, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(c, 48));
        t.setPadding(Ui.dp(c, 8), 0, Ui.dp(c, 8), 0);
        t.setBackground(Ui.pressable(c, 0x00FFFFFF, 0, 24, Ui.RIPPLE));
        t.setOnClickListener(click);
        return t;
    }

    /** An outlined 56dp pill, for a way out that is not the main answer. */
    static View outlined(Context c, String text, View.OnClickListener click) {
        TextView t = Ui.label(c, text, 16, Ui.TEAL_DARK, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(c, 56));
        t.setPadding(Ui.dp(c, 18), 0, Ui.dp(c, 18), 0);
        t.setBackground(Ui.pressable(c, 0x00FFFFFF, Ui.MUTED, 28, Ui.RIPPLE));
        t.setOnClickListener(click);
        Ui.springy(t);
        return t;
    }

    /** The round mark of a choice: a ring, or a filled circle with a tick. */
    static final class Dot extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private boolean on;

        Dot(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 26), Ui.dp(c, 26)));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void set(boolean on) {
            this.on = on;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y) - dp;
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(2 * dp);
            if (on) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Ui.BTN);
                c.drawCircle(x, y, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(Ui.BTN_INK);
                c.drawLine(x - r * 0.4f, y + r * 0.04f, x - r * 0.1f, y + r * 0.34f, p);
                c.drawLine(x - r * 0.1f, y + r * 0.34f, x + r * 0.42f, y - r * 0.28f, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setColor(Ui.MUTED);
                c.drawCircle(x, y, r - dp, p);
            }
        }
    }

    /** The ground of a card that can be picked. */
    static Drawable pickable(Context c, boolean on) {
        int fill = on ? (twilight() ? Ui.T.now : Ui.TONAL) : Ui.SURFACE;
        GradientDrawable g = corners(c, fill, cardR(), cardR(), cardR(), cardR());
        if (on) g.setStroke(Ui.dp(c, 2), Ui.TEAL_DARK);
        return touch(c, g, cardR(), cardR(), cardR(), cardR(), Ui.RIPPLE);
    }
}
