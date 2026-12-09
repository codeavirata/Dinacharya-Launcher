package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The guided walkthrough, drawn over the real screens: the screen dims, a ring of light goes round the place the step is about, and a
 * short card says what it is for, with Back, Next and Skip. The steps are in {@link WalkSteps}. A step moves to its tab by itself and
 * scrolls its place into view; a place that is not on the screen (it depends on the day) is skipped over gently: the card is shown
 * without the ring. The screen under it cannot be touched while it is up, so nothing is changed by accident, and Back closes it.
 */
final class Walkthrough {
    private static final int DIM = 0xD40B0B0F;
    private static final int CARD = 0xF21B1B20;
    private static final int INK = 0xFFF1F3F2;
    private static final int MUTED = 0xFFB8C7C5;
    private static int AMBER = 0xFFFFC66B;
    private static final int EDGE = 0x2BFFFFFF;
    /** How often, and how many times, a step looks for its place while the tab is being made. */
    private static final int TRIES = 8;

    private final MainActivity a;
    private final FrameLayout host;
    private FrameLayout overlay;
    private Spot spot;
    private LinearLayout card;
    private TextView stepView, titleView, bodyView, back, next;
    private int step;
    private boolean active;
    /** Counts the steps shown, so that a search for the place of an earlier step never moves the ring of a later one. */
    private int generation;

    Walkthrough(MainActivity activity, FrameLayout root) {
        AMBER = Ui.fluid ? 0xFF2DD4BF : 0xFFFFC66B;
        a = activity;
        host = root;
    }

    boolean active() {
        return active;
    }

    void start() {
        if (active) return;
        active = true;
        build();
        host.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        show(0);
    }

    void stop() {
        if (!active) return;
        active = false;
        generation++;
        if (overlay != null) host.removeView(overlay);
        overlay = null;
        spot = null;
    }

    // ------------------------------------------------------------------ the overlay

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(Lang.tr(s));
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
        return t;
    }

    private TextView button(String label, boolean main) {
        TextView t = text(label, 15, main ? 0xFF1F1608 : INK, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(a.dp(20), a.dp(11), a.dp(20), a.dp(11));
        t.setBackground(main ? Ui.pressable(a, AMBER, 0, 22, 0x40FFFFFF) : Ui.pressable(a, 0x00FFFFFF, EDGE, 22, 0x30FFFFFF));
        return t;
    }

    private void build() {
        overlay = new FrameLayout(a);
        overlay.setClickable(true);   // the screen under it is not touched while the walkthrough is up
        overlay.setElevation(a.dp(40));
        spot = new Spot(a);
        overlay.addView(spot, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.box(a, CARD, EDGE, 26));
        card.setPadding(a.dp(20), a.dp(18), a.dp(20), a.dp(16));
        card.setClickable(true);
        stepView = text("", 12, AMBER, true);
        stepView.setLetterSpacing(0.12f);
        card.addView(stepView);
        titleView = text("", 22, INK, true);
        card.addView(titleView, Ui.wrap(a, 6));
        bodyView = text("", 15, MUTED, false);
        bodyView.setLineSpacing(a.dp(2), 1f);
        card.addView(bodyView, Ui.wide(a, 6));

        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        TextView skip = text("Skip", 15, MUTED, true);
        skip.setPadding(0, a.dp(11), a.dp(14), a.dp(11));
        skip.setOnClickListener(v -> stop());
        buttons.addView(skip, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        back = button("Back", false);
        back.setOnClickListener(v -> show(WalkSteps.prev(step)));
        buttons.addView(back);
        next = button("Next", true);
        next.setOnClickListener(v -> {
            int n = WalkSteps.next(step);
            if (n < 0) stop();
            else show(n);
        });
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.leftMargin = a.dp(8);
        buttons.addView(next, np);
        card.addView(buttons, Ui.wide(a, 14));

        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        overlay.addView(card, cp);
    }

    private boolean cardOnTop;

    /** The system bars changed (a rotation, the keyboard): the card keeps clear of them. */
    void roomChanged() {
        if (active) placeCard(cardOnTop);
    }

    /** The card sits above the bottom bar, or at the top when the place it is about is in the lower half. */
    private void placeCard(boolean top) {
        if (card == null) return;
        cardOnTop = top;
        int[] room = a.room();
        FrameLayout.LayoutParams cp = (FrameLayout.LayoutParams) card.getLayoutParams();
        cp.gravity = top ? Gravity.TOP : Gravity.BOTTOM;
        cp.leftMargin = a.dp(12) + room[0];
        cp.rightMargin = a.dp(12) + room[2];
        cp.topMargin = top ? a.dp(12) + room[1] : 0;
        cp.bottomMargin = top ? 0 : a.dp(84) + room[3];
        card.setLayoutParams(cp);
    }

    // ------------------------------------------------------------------ the steps

    private void show(int i) {
        if (!active) return;
        step = Math.max(0, Math.min(WalkSteps.count() - 1, i));
        final WalkSteps.Step s = WalkSteps.at(step);
        final int mine = ++generation;
        stepView.setText((Lang.tr("Walkthrough") + "  ·  " + (step + 1) + " " + Lang.tr("of") + " " + WalkSteps.count()).toUpperCase(java.util.Locale.ROOT));
        titleView.setText(Lang.tr(s.title));
        bodyView.setText(Lang.tr(s.body));
        back.setVisibility(WalkSteps.first(step) ? View.INVISIBLE : View.VISIBLE);
        next.setText(Lang.tr(WalkSteps.last(step) ? "Done" : "Next"));
        spot.clear();
        placeCard(false);
        try {
            a.go(s.tab);
            if (s.tab == WalkSteps.SETTINGS) a.settingsMenu();   // the last steps are about the menu, not a page of it
        } catch (RuntimeException e) {
            CrashLog.note(a, "walkthrough tab", e);
        }
        find(s, mine, 0);
    }

    /** Looks for the place of the step; the tab may still be being made, so it tries a few times before showing the card alone. */
    private void find(final WalkSteps.Step s, final int mine, final int tries) {
        if (overlay == null) return;
        overlay.postDelayed(() -> {
            if (!active || mine != generation) return;
            View t = s.anchor == null ? null : a.marked(s.anchor);
            if (t == null) {
                if (s.anchor != null && tries < TRIES) find(s, mine, tries + 1);
                else spot.clear();
                return;
            }
            reveal(t);
            overlay.post(() -> {
                if (!active || mine != generation) return;
                ring(t);
            });
        }, tries == 0 ? 280 : 120);
    }

    /** Scrolls the page so that the place is near the top, where the card does not cover it. */
    private void reveal(View t) {
        try {
            View p = t;
            while (p.getParent() instanceof View && !(p instanceof ScrollView)) p = (View) p.getParent();
            if (!(p instanceof ScrollView)) return;
            ScrollView sv = (ScrollView) p;
            Rect r = new Rect();
            t.getDrawingRect(r);
            sv.offsetDescendantRectToMyCoords(t, r);
            sv.scrollTo(0, Math.max(0, r.top - a.dp(24)));
        } catch (RuntimeException e) {
            CrashLog.note(a, "walkthrough scroll", e);
        }
    }

    /** Puts the ring round the visible part of the place, and the card on the side it does not cover. */
    private void ring(View t) {
        try {
            Rect r = new Rect();
            if (!t.getGlobalVisibleRect(r) || spot == null) {
                if (spot != null) spot.clear();
                return;
            }
            int[] at = new int[2];
            overlay.getLocationOnScreen(at);
            r.offset(-at[0], -at[1]);
            spot.show(r, a.dp(6), a.dp(20));
            placeCard(r.centerY() > overlay.getHeight() / 2);
        } catch (RuntimeException e) {
            CrashLog.note(a, "walkthrough ring", e);
            if (spot != null) spot.clear();
        }
    }

    /** The dim screen with a lit hole. */
    private static final class Spot extends View {
        private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF hole = new RectF();
        private float radius;
        private boolean has;

        Spot(Context c) {
            super(c);
            dim.setColor(DIM);
            dim.setStyle(Paint.Style.FILL);
            ring.setColor(AMBER);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Ui.dp(c, 2));
            setLayerType(LAYER_TYPE_HARDWARE, null);
        }

        void show(Rect r, int pad, int radiusPx) {
            hole.set(r.left - pad, r.top - pad, r.right + pad, r.bottom + pad);
            radius = radiusPx;
            has = true;
            invalidate();
        }

        void clear() {
            has = false;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            path.reset();
            path.setFillType(Path.FillType.EVEN_ODD);
            path.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
            if (has) path.addRoundRect(hole, radius, radius, Path.Direction.CW);
            c.drawPath(path, dim);
            if (has) c.drawRoundRect(hole, radius, radius, ring);
        }
    }
}
