package app.dinacharya.wallpaper;

/**
 * The finger that coaches a gesture in the guided walkthrough, as numbers: where the fingertip is, how far it is pressed, which rings are
 * out and how far they have grown, at any moment of the loop. {@link GestureCoachView} only draws what is worked out here, so the timing
 * can be tested without a screen. Sizes are in dp, from the point the finger is coaching (the middle of the place the step is about).
 *
 * <p>Every gesture runs {@link #LOOP_MS} (1.8 s) and then rests {@link #PAUSE_MS} (0.4 s) with nothing drawn, and goes round again. With
 * animations switched off in the phone's settings the loop is not played: {@link #still} gives one frame from the middle of the motion,
 * with the finger and the ring or arrow it makes, held still.
 */
final class GestureMotion {
    /** A tap: the finger dips onto the place and two rings spread out from it. */
    static final int TAP = 0;
    /** A swipe to the right: the finger touches on the left, glides {@link #SWIPE_DP} to the right along a dotted trail, fades and starts again. */
    static final int SWIPE_RIGHT = 1;
    /** A drag up and down: the finger holds on the place, with a pulsing ring, and slides {@link #SLIDE_DP} each way between faint arrows. */
    static final int DRAG_VERTICAL = 2;
    /** A press and a drag: the finger presses while a ring fills round its tip ({@link #HOLD_MS}), then lifts a little and moves along. */
    static final int HOLD_AND_DRAG = 3;

    static final long LOOP_MS = 1800;
    static final long PAUSE_MS = 400;
    static final long PERIOD_MS = LOOP_MS + PAUSE_MS;
    /** How far the finger dips towards the place in a tap. */
    static final float DIP_DP = 4f;
    /** How far a tap's rings grow, and their strongest opacity. */
    static final float RIPPLE_DP = 28f;
    static final float RIPPLE_ALPHA = 0.8f;
    /** How far a swipe glides, and how far a drag slides each way. */
    static final float SWIPE_DP = 64f;
    static final float SLIDE_DP = 28f;
    /** How far the trail of a swipe rises in the middle (it is a curve, not a line). */
    static final float ARC_DP = 12f;
    /** How long the finger presses before it moves, in a press and a drag. */
    static final long HOLD_MS = 400;
    /** How far the finger lifts, and then moves, in a press and a drag. */
    static final float LIFT_DP = 3f;
    static final float SHIFT_DP = 26f;

    /** One frame of a gesture. */
    static final class Pose {
        /** Where the fingertip is, from the point being coached. */
        float dx, dy;
        /** How far the fingertip floats above the point (0 when it touches), in dp. */
        float lift;
        /** 0 when the finger only hovers, 1 when it presses. */
        float press;
        /** The opacity of the finger, 0 to 1. */
        float alpha;
        /** The two rings of a tap: radius in dp, and opacity. */
        float r1, a1, r2, a2;
        /** How much of a swipe's trail is drawn (0 to 1) and how strongly. */
        float trail, trailAlpha;
        /** How much of the ring round the fingertip is filled in a press and a drag (0 to 1), and how strongly it shows. */
        float hold, holdAlpha;
        /** The pulsing ring of a drag: radius in dp, and opacity. */
        float pulseR, pulseA;
        /** The opacity of the faint arrows beside a drag. */
        float guide;

        boolean visible() {
            return alpha > 0.001f || a1 > 0.001f || a2 > 0.001f || trailAlpha > 0.001f;
        }
    }

    private GestureMotion() {
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : Math.min(1f, v);
    }

    /** 0 before {@code from}, 1 after {@code to}, and an even slow-fast-slow rise between. */
    static float ease(float u, float from, float to) {
        float x = clamp((u - from) / (to - from));
        return x * x * (3f - 2f * x);
    }

    /** The quiet gap of every loop: nothing is drawn. */
    static boolean resting(long ms) {
        return Math.floorMod(ms, PERIOD_MS) >= LOOP_MS;
    }

    /** The frame of the gesture {@code mode} {@code ms} milliseconds after it began; {@code still} gives the held frame instead. */
    static Pose at(int mode, long ms, boolean still) {
        Pose p = new Pose();
        long t = Math.floorMod(ms, PERIOD_MS);
        float u;
        if (still) {
            u = stillAt(mode);
            t = (long) (u * LOOP_MS);
        } else {
            if (t >= LOOP_MS) return p;   // the pause between two loops
            u = t / (float) LOOP_MS;
        }
        switch (mode) {
            case SWIPE_RIGHT:
                swipe(p, u);
                break;
            case DRAG_VERTICAL:
                drag(p, u, t);
                break;
            case HOLD_AND_DRAG:
                holdAndDrag(p, u);
                break;
            default:
                tap(p, u);
                break;
        }
        if (still) {
            p.alpha = 1f;   // the finger stays in the picture
            if (mode == SWIPE_RIGHT) p.trailAlpha = 1f;
        }
        return p;
    }

    /** The frame that is held instead of the loop when animations are off. */
    static Pose still(int mode) {
        return at(mode, 0, true);
    }

    /** The moment of the loop a held frame is taken from: the middle of the motion, where the finger and what it makes are both showing. */
    static float stillAt(int mode) {
        switch (mode) {
            case SWIPE_RIGHT:
                return 0.5f;
            case DRAG_VERTICAL:
                return 0.37f;
            case HOLD_AND_DRAG:
                return 0.30f;
            default:
                return 0.5f;
        }
    }

    private static float fade(float u, float inEnd, float outStart, float outEnd) {
        return Math.min(clamp(u / inEnd), 1f - clamp((u - outStart) / (outEnd - outStart)));
    }

    private static void ring(float u, float start, float len, boolean second, Pose p) {
        float x = (u - start) / len;
        if (x <= 0f || x >= 1f) return;
        float r = RIPPLE_DP * (1f - (1f - x) * (1f - x));   // grows fast, then settles
        float a = RIPPLE_ALPHA * (1f - x);
        if (second) {
            p.r2 = r;
            p.a2 = a;
        } else {
            p.r1 = r;
            p.a1 = a;
        }
    }

    private static void tap(Pose p, float u) {
        p.alpha = fade(u, 0.15f, 0.88f, 1f);
        p.press = ease(u, 0.2f, 0.35f) * (1f - ease(u, 0.45f, 0.6f));
        p.lift = DIP_DP * (1f - p.press);
        ring(u, 0.35f, 0.45f, false, p);
        ring(u, 0.50f, 0.45f, true, p);
    }

    private static void swipe(Pose p, float u) {
        p.alpha = fade(u, 0.12f, 0.82f, 0.95f);
        float g = ease(u, 0.22f, 0.74f);
        p.dx = -SWIPE_DP / 2f + SWIPE_DP * g;
        p.dy = -2f * ARC_DP * g * (1f - g);   // along the same curve as the trail
        p.press = ease(u, 0.12f, 0.22f) * (1f - ease(u, 0.74f, 0.82f));
        p.lift = DIP_DP * (1f - p.press);
        p.trail = g;
        p.trailAlpha = u > 0.22f ? p.alpha : 0f;
    }

    private static void drag(Pose p, float u, long t) {
        p.alpha = fade(u, 0.12f, 0.9f, 1f);
        p.press = ease(u, 0.1f, 0.18f);
        p.lift = DIP_DP * (1f - p.press);
        // down, then up past the middle, then back to the middle
        float down = ease(u, 0.28f, 0.46f);
        float up = ease(u, 0.46f, 0.78f);
        float back = ease(u, 0.78f, 0.9f);
        p.dy = SLIDE_DP * down - 2f * SLIDE_DP * up + SLIDE_DP * back;
        float phase = (t % 700L) / 700f;   // the ring beats about twice a second while the finger holds
        p.pulseR = 14f + 12f * phase;
        p.pulseA = p.alpha * 0.6f * (1f - phase);
        p.guide = p.alpha * 0.45f;
    }

    private static void holdAndDrag(Pose p, float u) {
        p.alpha = fade(u, 0.1f, 0.9f, 1f);
        float holdFrom = 0.18f;
        float holdTo = holdFrom + HOLD_MS / (float) LOOP_MS;
        p.press = ease(u, 0.1f, 0.18f) * (1f - 0.5f * ease(u, holdTo, holdTo + 0.07f));
        p.lift = DIP_DP * (1f - ease(u, 0.1f, 0.18f)) + LIFT_DP * ease(u, holdTo, holdTo + 0.07f);
        p.hold = clamp((u - holdFrom) / (holdTo - holdFrom));
        p.holdAlpha = p.alpha * (1f - ease(u, holdTo + 0.02f, holdTo + 0.12f) * 0.8f);
        p.dy = SHIFT_DP * ease(u, holdTo + 0.05f, 0.8f);
    }
}
