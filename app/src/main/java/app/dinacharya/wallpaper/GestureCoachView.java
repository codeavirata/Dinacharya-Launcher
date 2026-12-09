package app.dinacharya.wallpaper;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * The finger that shows how a place is used (layer 2 of the guided walkthrough): a minimal white-outlined pointing hand, 42dp tall, with a
 * soft dark shadow so it reads on light and dark screens, that taps, swipes, slides or presses and drags, on a loop. What it does and when
 * is worked out in {@link GestureMotion}; this view only draws it, driven by a {@link ValueAnimator} that runs one 2.2-second round
 * (1.8 s of motion, 0.4 s of rest) over and over. With animations off in the phone's settings, one frame from the middle of the motion
 * is drawn and held. The view is a square about the point it coaches; {@link #placeAt} moves it there. It takes no touches.
 */
final class GestureCoachView extends View {
    /** The side of the square the view draws in, enough for the finger, the rings, the trail and the arrows round the point. */
    static final float SIDE_DP = 220f;
    /** The height of the finger. */
    private static final float FINGER_DP = 42f;
    /** The hand is drawn in a 40-unit box; the fingertip is at (13.5, 3). */
    private static final float BOX = 40f;
    private static final float TIP_X = 13.5f, TIP_Y = 3f;
    private static final float[] HAND = {10, 3, 17, 3, 17, 15, 22.5f, 15, 22.5f, 17.2f, 28, 17.2f, 28, 19.4f, 33.5f, 19.4f, 33.5f, 29.5f, 29.5f, 36,
            14.5f, 36, 10.5f, 31, 4.5f, 26.5f, 4.5f, 23.5f, 8, 22, 10, 24.5f};

    private final float d;
    private final int color;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dots = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path hand = new Path();
    private final Path trail = new Path();
    private final Path part = new Path();
    private final Path chevron = new Path();
    private final RectF oval = new RectF();
    private final PathMeasure measure = new PathMeasure();
    private final CornerPathEffect round = new CornerPathEffect(2.6f);
    private final float[] pos = new float[2];
    private final float[] tan = new float[2];
    private ValueAnimator loop;
    private int mode = GestureMotion.TAP;
    private boolean still;
    private boolean on;
    private long ms;

    /** @param accent the colour of the rings, the trail and the arrows (the walkthrough's teal) */
    GestureCoachView(Context c, int accent) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        color = accent;
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        dots.setStyle(Paint.Style.STROKE);
        dots.setStrokeCap(Paint.Cap.ROUND);
        dots.setStrokeWidth(2.5f * d);
        dots.setPathEffect(new DashPathEffect(new float[]{0.1f * d, 6f * d}, 0f));
        fill.setStyle(Paint.Style.FILL);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        hand.moveTo(HAND[0], HAND[1]);
        for (int i = 2; i < HAND.length; i += 2) hand.lineTo(HAND[i], HAND[i + 1]);
        hand.close();
    }

    /** Puts the middle of the square on the point (in the pixels of the view's parent). */
    void placeAt(float cx, float cy) {
        int side = Math.round(SIDE_DP * d);
        setTranslationX(cx - side / 2f);
        setTranslationY(cy - side / 2f);
    }

    @Override
    protected void onMeasure(int w, int h) {
        int side = Math.round(SIDE_DP * d);
        setMeasuredDimension(side, side);
    }

    /** Starts coaching {@code gesture} (a {@link GestureMotion} mode); {@code reducedMotion} holds one frame instead of playing the loop. */
    void play(int gesture, boolean reducedMotion) {
        halt();
        mode = gesture;
        still = reducedMotion;
        on = true;
        setVisibility(VISIBLE);
        if (still) {
            ms = 0;
            invalidate();
            return;
        }
        loop = ValueAnimator.ofFloat(0f, 1f);
        loop.setDuration(GestureMotion.PERIOD_MS);
        loop.setInterpolator(new LinearInterpolator());
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.addUpdateListener(a -> {
            ms = (long) (a.getAnimatedFraction() * GestureMotion.PERIOD_MS);
            invalidate();
        });
        loop.start();
    }

    /** Stops the loop and hides the finger. */
    void halt() {
        on = false;
        if (loop != null) {
            loop.removeAllUpdateListeners();
            loop.cancel();
            loop = null;
        }
        setVisibility(INVISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (loop != null) {
            loop.removeAllUpdateListeners();
            loop.cancel();
            loop = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (on && !still && loop == null) play(mode, false);
    }

    private static int alpha(int c, float a) {
        int v = Math.max(0, Math.min(255, Math.round(((c >>> 24) & 0xFF) * a)));
        return (v << 24) | (c & 0xFFFFFF);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (!on) return;
        GestureMotion.Pose p = GestureMotion.at(mode, ms, still);
        if (!p.visible()) return;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;

        if (mode == GestureMotion.SWIPE_RIGHT && p.trailAlpha > 0.001f) drawTrail(c, cx, cy, p);
        if (mode == GestureMotion.DRAG_VERTICAL) {
            if (p.guide > 0.001f) {
                float gap = (GestureMotion.SLIDE_DP + 16f) * d;
                arrow(c, cx, cy - gap, true, p.guide);
                arrow(c, cx, cy + gap, false, p.guide);
            }
            if (p.pulseA > 0.001f) {
                ring.setStrokeWidth(2f * d);
                ring.setColor(alpha(color, p.pulseA));
                c.drawCircle(cx, cy, p.pulseR * d, ring);
            }
        }
        ring.setStrokeWidth(2f * d);
        if (p.a1 > 0.001f) {
            ring.setColor(alpha(color, p.a1));
            c.drawCircle(cx, cy, p.r1 * d, ring);
        }
        if (p.a2 > 0.001f) {
            ring.setColor(alpha(color, p.a2));
            c.drawCircle(cx, cy, p.r2 * d, ring);
        }

        float tipX = cx + p.dx * d;
        float tipY = cy + (p.dy - p.lift) * d;
        if (mode == GestureMotion.HOLD_AND_DRAG && p.holdAlpha > 0.001f) {
            // a ring that fills round the fingertip while it is held down
            float r = 17f * d;
            oval.set(tipX - r, tipY - r, tipX + r, tipY + r);
            ring.setStrokeWidth(3f * d);
            ring.setColor(alpha(color, p.holdAlpha * 0.28f));
            c.drawCircle(tipX, tipY, r, ring);
            ring.setColor(alpha(color, p.holdAlpha));
            c.drawArc(oval, -90f, 360f * p.hold, false, ring);
        }
        if (p.press > 0.001f && p.alpha > 0.001f) {   // where the finger touches
            fill.setColor(alpha(color, 0.38f * p.alpha * p.press));
            c.drawCircle(tipX, tipY + p.lift * d, 7f * d, fill);
        }
        if (p.alpha > 0.001f) drawFinger(c, tipX, tipY, p.alpha);
    }

    /** The dotted, curved trail of a swipe, with an arrowhead at the end that has been reached. */
    private void drawTrail(Canvas c, float cx, float cy, GestureMotion.Pose p) {
        float half = GestureMotion.SWIPE_DP / 2f * d;
        trail.reset();
        trail.moveTo(cx - half, cy);
        trail.quadTo(cx, cy - GestureMotion.ARC_DP * d, cx + half, cy);
        PathMeasure pm = measure;
        pm.setPath(trail, false);
        float len = pm.getLength();
        float upTo = len * p.trail;
        if (upTo < 1f) return;
        part.reset();
        pm.getSegment(0f, upTo, part, true);
        dots.setColor(alpha(color, p.trailAlpha));
        c.drawPath(part, dots);
        if (!pm.getPosTan(upTo, pos, tan)) return;
        // the head: two short strokes back from the end of the trail
        float ang = (float) Math.atan2(tan[1], tan[0]);
        float hl = 7f * d;
        line.setStrokeWidth(2f * d);
        line.setColor(alpha(color, p.trailAlpha));
        for (int s = -1; s <= 1; s += 2) {
            double a = ang + Math.PI + s * Math.toRadians(30);
            c.drawLine(pos[0], pos[1], pos[0] + (float) Math.cos(a) * hl, pos[1] + (float) Math.sin(a) * hl, line);
        }
    }

    /** A faint chevron, pointing up or down, beside a drag. */
    private void arrow(Canvas c, float x, float y, boolean up, float a) {
        float w = 7f * d;
        float h = 4.5f * d;
        chevron.reset();
        chevron.moveTo(x - w, y + (up ? h : -h));
        chevron.lineTo(x, y + (up ? -h : h));
        chevron.lineTo(x + w, y + (up ? h : -h));
        line.setStrokeWidth(2f * d);
        line.setColor(alpha(color, a));
        c.drawPath(chevron, line);
    }

    /** The hand: a soft shadow, a faint dark fill and a 2dp white outline, with the fingertip on the point. */
    private void drawFinger(Canvas c, float tipX, float tipY, float a) {
        float s = FINGER_DP * d / BOX;
        c.save();
        c.translate(tipX - TIP_X * s, tipY - TIP_Y * s);
        c.scale(s, s);
        line.setPathEffect(round);
        fill.setPathEffect(round);
        // the shadow, a little lower than the hand
        line.setStrokeWidth(4.5f * d / s);
        line.setColor(alpha(0x73000000, a));
        c.save();
        c.translate(0f, 1.6f * d / s);
        c.drawPath(hand, line);
        c.restore();
        // a faint dark glass inside, so the outline reads on a bright screen
        fill.setColor(alpha(0x5C0B1418, a));
        c.drawPath(hand, fill);
        // the outline
        line.setStrokeWidth(2f * d / s);
        line.setColor(alpha(0xFFFFFFFF, a));
        c.drawPath(hand, line);
        line.setPathEffect(null);
        fill.setPathEffect(null);
        c.restore();
    }
}
