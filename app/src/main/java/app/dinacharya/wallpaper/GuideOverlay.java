package app.dinacharya.wallpaper;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * The interactive guided walkthrough, drawn over a real screen in three layers (the steps are in {@link WalkSteps}):
 * <ol>
 * <li>the scrim: the whole screen dimmed 65% black, with a rounded hole cut out round the place the step is about (8dp of room, 18dp
 * corners), a 2dp teal ring on its edge and a soft halo outside it;</li>
 * <li>the finger ({@link GestureCoachView}), which shows on a loop how that place is used: tap, swipe right, slide up and down, or
 * press and drag;</li>
 * <li>a frosted tooltip card, above or below the lit place (wherever there is more room), with a caret aimed at it: the step's number, title
 * and a few words, and Back, Skip and Next (Done on the last step).</li>
 * </ol>
 * Tapping the lit place or Next goes on. The screen under the overlay cannot be touched while it is up, so nothing is changed by
 * accident. The screen it sits on (the dashboard or the home screen) is a {@link Stage}: it moves to the step's tab or list, finds the
 * place and says where it is; a step that belongs to the other screen is handed over to it.
 */
final class GuideOverlay extends FrameLayout {
    /** What the walkthrough needs from the screen it is drawn over. */
    interface Stage {
        /** Whether this screen shows the step; if not, {@link #handoff} opens it on the other screen. */
        boolean shows(WalkSteps.Step s);

        /** Takes the screen to what the step is about (a tab, the list of apps). */
        void enter(WalkSteps.Step s);

        /** How long the screen needs after {@link #enter} before the place can be looked for, in milliseconds. */
        long settleMs(WalkSteps.Step s);

        /** The place the step is about, as the part of it that is on the screen, in screen pixels; null when it is not there (now). */
        RectF locate(WalkSteps.Step s);

        /** What the system bars (and the keyboard) take: left, top, right, bottom. */
        int[] room();

        /** Opens the step on the other screen; the overlay has already closed. */
        void handoff(int step);

        /** The walkthrough closed: it was finished, or skipped. */
        void ended(boolean finished);
    }

    /** The colours of the overlay. */
    static final class Look {
        final boolean dark;
        /** The ring, the step label and the Next button. */
        final int accent;
        /** The words on the Next button. */
        final int onAccent;
        /** The finger's rings, trail and arrows. */
        final int coach;
        final int ink, muted, glass, glassEdge;

        Look(boolean dark, int accent, int onAccent, int coach, int ink, int muted, int glass, int glassEdge) {
            this.dark = dark;
            this.accent = accent;
            this.onAccent = onAccent;
            this.coach = coach;
            this.ink = ink;
            this.muted = muted;
            this.glass = glass;
            this.glassEdge = glassEdge;
        }

        /** Fluid Horizon: teal on a dark glass card, or deep teal on a light one. */
        static Look fluid(boolean dark) {
            return dark
                    ? new Look(true, 0xFF2DD4BF, 0xFF04201C, 0xFF2DD4BF, 0xFFF1F5F9, 0xFF94A3B8, 0xE6141E24, 0x26FFFFFF)
                    : new Look(false, 0xFF0F766E, 0xFFFFFFFF, 0xFF2DD4BF, 0xFF111827, 0xFF6B7280, 0xF5FFFFFF, 0xFFE5E7EB);
        }

        /** The look for the app's own colours (the dashboard): Fluid Horizon's, or the accent of the colours in use. */
        static Look app() {
            if (Ui.fluid) return fluid(Ui.night);
            return Ui.night
                    ? new Look(true, Ui.AMBER, Ui.ON_FILL, Ui.AMBER, Ui.INK, Ui.MUTED, 0xF21B1B20, 0x2BFFFFFF)
                    : new Look(false, Ui.TEAL, Ui.ON_FILL, Ui.TEAL, Ui.INK, Ui.MUTED, 0xF5FFFFFF, 0x1A000000);
        }
    }

    /** 65% black over everything but the lit place. */
    private static final int SCRIM = 0xA6000000;
    private static final float PAD_DP = 8f, RADIUS_DP = 18f, GAP_DP = 14f, MARGIN_DP = 16f, CARD_DP = 20f, CARET_DP = 8f;
    /** How many times a step looks for its place while the screen is still being made, and how often. */
    private static final int TRIES = 8;
    private static final long RETRY_MS = 120;

    private final Activity a;
    private final Stage stage;
    private final Look look;
    private final boolean reduced;
    private final float d;
    private final Scrim scrim;
    private final GestureCoachView coach;
    private final TipCard card;
    private final TextView eyebrow, title, body, back, skip, next;
    private final RectF hole = new RectF();
    private boolean hasHole;
    private boolean active;
    private int step;
    /** Counts the steps shown, so that the search for the place of an earlier step never moves the ring of a later one. */
    private int gen;
    /** How many times a step has waited for the overlay itself to be laid out (it is bounded, so a screen that never is cannot loop). */
    private int waits;
    private CharSequence spoken = "";
    private float downX, downY;
    private boolean downInHole;
    private FrameLayout host;

    GuideOverlay(Activity activity, Stage stage, Look look) {
        super(activity);
        this.a = activity;
        this.stage = stage;
        this.look = look;
        this.reduced = reducedMotion(activity);
        this.d = activity.getResources().getDisplayMetrics().density;
        setClickable(true);   // the screen under the overlay is not touched while it is up
        setElevation(40f * d);

        scrim = new Scrim(activity, look, reduced);
        addView(scrim, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        coach = new GestureCoachView(activity, look.coach);
        coach.setVisibility(INVISIBLE);
        addView(coach, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card = new TipCard(activity, look);
        eyebrow = text(12, look.accent, true);
        eyebrow.setLetterSpacing(0.1f);
        eyebrow.setFontFeatureSettings("tnum");
        card.addView(eyebrow);
        title = text(18, look.ink, true);
        card.addView(title, margin(4, 0));
        body = text(14, look.muted, false);
        body.setLineSpacing(2f * d, 1f);
        body.setMaxLines(3);
        body.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(body, margin(6, 0));

        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        skip = flat("Skip", look.muted);
        skip.setOnClickListener(v -> finish(false));
        bar.addView(skip, new LinearLayout.LayoutParams(0, dp(48), 1f));
        back = flat("Back", look.ink);
        back.setOnClickListener(v -> show(WalkSteps.prev(step)));
        bar.addView(back, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        next = new TextView(activity);
        next.setTextSize(14);
        next.setTypeface(Typeface.DEFAULT_BOLD);
        next.setTextColor(look.onAccent);
        next.setGravity(Gravity.CENTER);
        next.setPadding(dp(18), 0, dp(18), 0);
        android.graphics.drawable.Drawable pill = Ui.pressable(activity, look.accent, 0, 22, look.dark ? 0x40FFFFFF : 0x33FFFFFF);
        next.setBackground(new android.graphics.drawable.InsetDrawable(pill, 0, dp(2), 0, dp(2)));
        next.setOnClickListener(v -> advance());
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        np.leftMargin = dp(6);
        bar.addView(next, np);
        card.addView(bar, margin(6, 0));
        addView(card, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
    }

    // ------------------------------------------------------------------ small helpers

    private int dp(float v) {
        return Math.round(v * d);
    }

    private TextView text(float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView flat(String label, int color) {
        TextView t = text(14, color, true);
        t.setText(Lang.tr(label));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(10), 0, dp(10), 0);
        t.setMinWidth(dp(48));
        return t;
    }

    private LinearLayout.LayoutParams margin(float top, float bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        p.bottomMargin = dp(bottom);
        return p;
    }

    /** Whether the phone has animations switched off (the animator scale in the developer and accessibility settings is 0). */
    static boolean reducedMotion(Context c) {
        try {
            return android.provider.Settings.Global.getFloat(c.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ running

    boolean active() {
        return active;
    }

    /** Puts the overlay over {@code root} and begins at step {@code first}. */
    void start(FrameLayout root, int first) {
        if (active) return;
        active = true;
        host = root;
        root.addView(this, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (!reduced) {
            setAlpha(0f);
            animate().alpha(1f).setDuration(180).start();
        }
        show(first);
    }

    /** Closes the overlay at once, whatever step it is on (no callback). */
    void stop() {
        if (!active) return;
        active = false;
        gen++;
        coach.halt();
        animate().cancel();
        if (host != null) host.removeView(this);
        host = null;
    }

    private void finish(boolean done) {
        if (!active) return;
        stop();
        stage.ended(done);
    }

    private void advance() {
        int n = WalkSteps.next(step);
        if (n < 0) finish(true);
        else show(n);
    }

    /** The system bars changed (a turn of the phone, the keyboard): the lit place and the card are found and placed again. */
    void roomChanged() {
        if (active) show(step);
    }

    private void show(int i) {
        if (!active) return;
        int at = Math.max(0, Math.min(WalkSteps.count() - 1, i));
        final WalkSteps.Step s = WalkSteps.at(at);
        if (!stage.shows(s)) {
            stop();
            stage.handoff(at);
            return;
        }
        step = at;
        final int mine = ++gen;
        eyebrow.setText(Lang.tr("Step " + (step + 1) + " of " + WalkSteps.count()).toUpperCase(Locale.ROOT));
        title.setText(Lang.tr(s.title));
        body.setText(Lang.tr(s.body));
        back.setVisibility(WalkSteps.first(step) ? GONE : VISIBLE);
        boolean rtl = getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        next.setText(WalkSteps.last(step) ? Lang.tr("Done") : Lang.tr("Next") + (rtl ? " ←" : " →"));
        next.setContentDescription(WalkSteps.last(step) ? Lang.tr("Done") : Lang.tr("Next"));
        spoken = eyebrow.getText() + ". " + title.getText() + ". " + body.getText();
        waits = 0;
        coach.halt();
        try {
            stage.enter(s);
        } catch (RuntimeException e) {
            CrashLog.note(a, "walkthrough enter", e);
        }
        find(s, mine, 0);
    }

    /** Looks for the place of the step; its screen may still be being made, so it tries a few times before showing the card alone. */
    private void find(final WalkSteps.Step s, final int mine, final int tries) {
        postDelayed(() -> {
            if (!active || mine != gen) return;
            RectF r = null;
            try {
                if (s.anchor != null) r = stage.locate(s);
            } catch (RuntimeException e) {
                CrashLog.note(a, "walkthrough locate", e);
            }
            if (r == null) {
                if (s.anchor != null && tries < TRIES) find(s, mine, tries + 1);
                else settle(s, null);   // not on the screen today (no slot is going on, say): the card is shown without a spotlight
                return;
            }
            final RectF first = r;
            post(() -> {   // once more, a frame later: a scroll to bring the place into view has settled
                if (!active || mine != gen) return;
                RectF again = null;
                try {
                    again = stage.locate(s);
                } catch (RuntimeException e) {
                    CrashLog.note(a, "walkthrough locate", e);
                }
                settle(s, again != null ? again : first);
            });
        }, tries == 0 ? stage.settleMs(s) : RETRY_MS);
    }

    /** Lights the place (or none), puts the finger on it and the card beside it. */
    private void settle(WalkSteps.Step s, RectF screenRect) {
        int[] at = new int[2];
        getLocationOnScreen(at);
        RectF to = null;
        if (screenRect != null) {
            to = new RectF(screenRect);
            to.offset(-at[0], -at[1]);
            to.inset(-PAD_DP * d, -PAD_DP * d);
        }
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {   // not laid out yet: wait a frame, a few times at most
            final WalkSteps.Step again = s;
            final int mine = gen;
            if (waits++ < 20) post(() -> {
                if (active && mine == gen) find(again, mine, TRIES - 1);
            });
            return;
        }
        float radius = to == null ? 0f : Math.min(RADIUS_DP * d, Math.min(to.width(), to.height()) / 2f);
        scrim.show(to, radius);
        hasHole = to != null;
        if (to != null) hole.set(to);
        placeCard(to);
        if (to != null) {
            float cx = to.centerX();
            float cy = to.centerY();
            coach.placeAt(cx, cy);
            coach.play(s.gesture, reduced);
        } else {
            coach.halt();
        }
        announce();
    }

    private void announce() {
        try {
            announceForAccessibility(spoken);
        } catch (RuntimeException ignored) {
            // no screen reader: nothing to say
        }
    }

    /**
     * The card goes above or below the lit place, where there is more room, or beside it when the place is too tall for either; it is kept
     * clear of the screen's edges and the system bars.
     */
    private void placeCard(RectF to) {
        int[] room = stage.room();
        float w = getWidth();
        float h = getHeight();
        float fullW = Math.min(w - 2f * MARGIN_DP * d, 340f * d);
        boolean has = to != null;
        // measured with the caret on top; the caret has the same depth on any edge, so the height is the same wherever it ends up
        float cardW = fullW;
        float cardH = measureCard(cardW, has, GuidePlace.TOP, 0f);
        GuidePlace.Spot sp = GuidePlace.place(w, h, has, has ? to.left : 0, has ? to.top : 0, has ? to.right : 0, has ? to.bottom : 0, cardW,
                cardH, room[1], room[3], MARGIN_DP * d, GAP_DP * d, CARET_DP * d, CARD_DP * d, 230f * d);
        if (sp.sideways) {   // narrower, so taller: measured again at the width it was cut to
            cardW = sp.width;
            cardH = measureCard(cardW, true, sp.side, 0f);
            sp = GuidePlace.place(w, h, true, to.left, to.top, to.right, to.bottom, cardW, cardH, room[1], room[3], MARGIN_DP * d, GAP_DP * d,
                    CARET_DP * d, CARD_DP * d, 230f * d);
        }
        card.setCaret(sp.caret, sp.side, sp.caretAt);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) card.getLayoutParams();
        lp.width = Math.round(sp.width);
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.leftMargin = Math.round(sp.left);
        lp.topMargin = Math.round(sp.top);
        card.setLayoutParams(lp);
        if (!reduced) {
            card.setAlpha(0f);
            float slide = 8f * d;
            card.setTranslationX(sp.side == GuidePlace.LEFT ? slide : sp.side == GuidePlace.RIGHT ? -slide : 0f);
            card.setTranslationY(sp.side == GuidePlace.TOP ? slide : sp.side == GuidePlace.BOTTOM ? -slide : 0f);
            card.animate().alpha(1f).translationX(0f).translationY(0f).setDuration(180).setInterpolator(new DecelerateInterpolator(1.4f)).start();
        } else {
            card.setAlpha(1f);
            card.setTranslationX(0f);
            card.setTranslationY(0f);
        }
    }

    private float measureCard(float width, boolean caret, int side, float at) {
        card.setCaret(caret, side, at);
        card.measure(MeasureSpec.makeMeasureSpec(Math.round(width), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        return card.getMeasuredHeight();
    }

    // ------------------------------------------------------------------ touches

    /** Tapping (or doing the gesture on) the lit place goes on; anything else on the dimmed screen does nothing. */
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                downInHole = hasHole && hole.contains(downX, downY);
                break;
            case MotionEvent.ACTION_UP:
                if (downInHole && active) {
                    downInHole = false;
                    advance();
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                downInHole = false;
                break;
            default:
                break;
        }
        return true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (active && ow > 0 && oh > 0 && (w != ow || h != oh)) post(() -> {
            if (active) show(step);
        });
    }

    // ------------------------------------------------------------------ layer 1: the scrim and the ring

    /** The dimmed screen with a rounded hole cut out of it, a ring on the hole's edge and a halo outside it. */
    private static final class Scrim extends View {
        private final float d;
        private final boolean reduced;
        private final Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path cut = new Path();
        private final RectF now = new RectF();
        private final RectF from = new RectF();
        private final RectF to = new RectF();
        private float radius, fromRadius, toRadius;
        private boolean has;
        private ValueAnimator morph;
        private final int accent;

        Scrim(Context c, Look look, boolean reducedMotion) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            reduced = reducedMotion;
            accent = look.accent;
            setLayerType(LAYER_TYPE_HARDWARE, null);   // the hole is cleared out of the layer, not painted over it
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            clear.setStyle(Paint.Style.FILL);
            clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(2f * d);
            ring.setColor(accent);
            halo.setStyle(Paint.Style.STROKE);
            halo.setColor(accent);
        }

        /** Lights {@code r} (or nothing, for null); the hole glides from where it was to where it is now. */
        void show(RectF r, float rad) {
            if (morph != null) {
                morph.cancel();
                morph = null;
            }
            if (r == null) {
                has = false;
                invalidate();
                return;
            }
            to.set(r);
            toRadius = rad;
            if (reduced) {
                now.set(to);
                radius = toRadius;
                has = true;
                invalidate();
                return;
            }
            if (has) {
                from.set(now);
                fromRadius = radius;
            } else {   // lit for the first time: it closes in on the place from a little larger
                from.set(to);
                from.inset(-28f * d, -28f * d);
                fromRadius = toRadius + 28f * d;
            }
            has = true;
            morph = ValueAnimator.ofFloat(0f, 1f);
            morph.setDuration(240);
            morph.setInterpolator(new DecelerateInterpolator(1.6f));
            morph.addUpdateListener(an -> {
                float t = (float) an.getAnimatedValue();
                now.set(from.left + (to.left - from.left) * t, from.top + (to.top - from.top) * t,
                        from.right + (to.right - from.right) * t, from.bottom + (to.bottom - from.bottom) * t);
                radius = fromRadius + (toRadius - fromRadius) * t;
                invalidate();
            });
            morph.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (morph != null) morph.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(SCRIM);
            if (!has) return;
            c.drawRoundRect(now, radius, radius, clear);
            // the halo: wide, faint strokes that only show outside the hole
            cut.reset();
            cut.addRoundRect(now, radius, radius, Path.Direction.CW);
            c.save();
            c.clipOutPath(cut);
            float[] widths = {16f, 11f, 6f};
            int[] alphas = {0x12, 0x1E, 0x33};
            for (int i = 0; i < widths.length; i++) {
                halo.setStrokeWidth(widths[i] * d);
                halo.setAlpha(alphas[i]);
                c.drawRoundRect(now, radius, radius, halo);
            }
            c.restore();
            c.drawRoundRect(now, radius, radius, ring);
        }
    }

    // ------------------------------------------------------------------ layer 3: the card

    /** The frosted tooltip card: a glass body, 20dp corners, a hairline border and an 8dp caret on the edge that faces the lit place. */
    private static final class TipCard extends LinearLayout {
        private final float d;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path();
        private final Path tri = new Path();
        private final RectF body = new RectF();
        private boolean caret;
        private int side = GuidePlace.TOP;
        private float caretAt;

        TipCard(Context c, Look look) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            setOrientation(VERTICAL);
            setClickable(true);   // touches on the card stay on the card
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(look.glass);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(d);
            edge.setColor(look.glassEdge);
            setCaret(false, GuidePlace.TOP, 0f);
        }

        /** Says whether the card has a caret, on which edge (see {@link GuidePlace}) and how far along that edge its tip is. */
        void setCaret(boolean show, int onSide, float at) {
            caret = show;
            side = onSide;
            caretAt = at;
            int depth = show ? Math.round(CARET_DP * d) : 0;
            int padX = Math.round(CARD_DP * d * 0.9f);
            int padTop = Math.round(18f * d);
            int padBottom = Math.round(8f * d);
            // the caret's depth is kept inside the card's own size, so the card is as tall with it as without, on any edge
            setPadding(padX + (side == GuidePlace.LEFT ? depth : 0), padTop + (side == GuidePlace.TOP ? depth : 0),
                    padX + (side == GuidePlace.RIGHT ? depth : 0), padBottom + (side == GuidePlace.BOTTOM ? depth : 0));
            invalidate();
        }

        @Override
        protected void dispatchDraw(Canvas c) {
            float depth = caret ? CARET_DP * d : 0f;
            float half = CARET_DP * d;   // the caret is 16dp wide at its base and 8dp tall
            float w = getWidth();
            float h = getHeight();
            float l = caret && side == GuidePlace.LEFT ? depth : 0f;
            float t = caret && side == GuidePlace.TOP ? depth : 0f;
            float r = w - (caret && side == GuidePlace.RIGHT ? depth : 0f);
            float b = h - (caret && side == GuidePlace.BOTTOM ? depth : 0f);
            float in = d / 2f;
            body.set(l + in, t + in, r - in, b - in);
            float rad = CARD_DP * d;
            shape.reset();
            shape.addRoundRect(body, rad, rad, Path.Direction.CW);
            if (caret) {
                tri.reset();
                float at = caretAt;
                switch (side) {
                    case GuidePlace.BOTTOM:
                        tri.moveTo(at - half, b - in - 1f);
                        tri.lineTo(at, h - in);
                        tri.lineTo(at + half, b - in - 1f);
                        break;
                    case GuidePlace.LEFT:
                        tri.moveTo(l + in + 1f, at - half);
                        tri.lineTo(in, at);
                        tri.lineTo(l + in + 1f, at + half);
                        break;
                    case GuidePlace.RIGHT:
                        tri.moveTo(r - in - 1f, at - half);
                        tri.lineTo(w - in, at);
                        tri.lineTo(r - in - 1f, at + half);
                        break;
                    default:
                        tri.moveTo(at - half, t + in + 1f);
                        tri.lineTo(at, in);
                        tri.lineTo(at + half, t + in + 1f);
                        break;
                }
                tri.close();
                shape.op(tri, Path.Op.UNION);
            }
            c.drawPath(shape, fill);
            c.drawPath(shape, edge);
            super.dispatchDraw(c);
        }
    }
}
