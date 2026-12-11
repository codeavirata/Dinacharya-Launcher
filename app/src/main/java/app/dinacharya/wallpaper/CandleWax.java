package app.dinacharya.wallpaper;

/**
 * The melting wax of the candle picture: the drips that run down its side while it burns (they set where they stopped, and stay while the top burns
 * down past them), the puddle that spreads on the ground, and the drop that falls into it now and then. Everything is worked out from how far the time
 * has gone ({@code prog}, 0 to 1), so a picture drawn at any moment, after any pause or restart, is the same as one drawn all along. Heights are shares
 * of the candle's first height; widths are shares of the candle's width. Uses no Android classes.
 */
public final class CandleWax {
    /** How many drips run down the candle over its life. */
    public static final int DRIPS = 7;
    /** Where each drip sits across the front of the candle, as a share of half its width (-1 the left edge, 1 the right). */
    private static final double[] X = {-0.62, 0.48, -0.18, 0.80, 0.08, -0.84, 0.66};
    /** How far each drip runs, as a share of the candle's first height. */
    private static final double[] LEN = {0.30, 0.46, 0.22, 0.38, 0.52, 0.27, 0.35};
    /** How thick each drip is, as a share of the candle's width. */
    private static final double[] WID = {0.17, 0.23, 0.15, 0.20, 0.25, 0.15, 0.19};
    /** How much of the time a drip takes to run its length. */
    public static final double GROW = 0.09;
    /** The puddle's outline has this many bumps. */
    public static final int LOBES = 14;
    /** The time between two drops that fall into the puddle, in milliseconds. */
    public static final long DROP_CYCLE_MS = 5200L;

    private CandleWax() {
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    private static int idx(int i) {
        return Math.max(0, Math.min(DRIPS - 1, i));
    }

    /** The share of the time at which drip {@code i} begins to run. */
    public static double start(int i) {
        return 0.04 + idx(i) * 0.115;
    }

    /** Where drip {@code i} sits across the candle (-1 to 1). */
    public static double x(int i) {
        return X[idx(i)];
    }

    /** How thick drip {@code i} is, as a share of the candle's width. */
    public static double width(int i) {
        return WID[idx(i)];
    }

    /** How tall the candle still is, as a share of its first height. */
    public static double candle(double prog) {
        return ZenRules.candleHeight((float) clamp01(prog));
    }

    /** How high the rim was when drip {@code i} began: where it hangs from. */
    public static double hangs(int i) {
        return candle(start(i));
    }

    /** How far drip {@code i} has run by now: it speeds up and slows down as it goes, and never runs below the ground. */
    public static double run(int i, double prog) {
        double t = clamp01((prog - start(i)) / GROW);
        double eased = t * t * (3 - 2 * t);
        return Math.min(LEN[idx(i)] * eased, hangs(i));
    }

    /** The top of the part of drip {@code i} that can be seen (it cannot be higher than the rim now). 0 when it is not there yet. */
    public static double top(int i, double prog) {
        if (prog < start(i)) return 0;
        return Math.min(hangs(i), candle(prog));
    }

    /** The bottom of drip {@code i}: how high above the ground its tip is. */
    public static double bottom(int i, double prog) {
        return Math.max(0, hangs(i) - run(i, prog));
    }

    /** True when drip {@code i} has begun and some of it is left below the rim. */
    public static boolean visible(int i, double prog) {
        return prog >= start(i) && top(i, prog) - bottom(i, prog) > 0.004;
    }

    /** True when the tip of drip {@code i} has reached the ground (it joins the puddle). */
    public static boolean onGround(int i, double prog) {
        return visible(i, prog) && bottom(i, prog) <= 0.012;
    }

    /** The drip that is running now (its tip still moving), or -1. */
    public static int running(double prog) {
        for (int i = DRIPS - 1; i >= 0; i--) {
            if (prog >= start(i) && prog < start(i) + GROW && visible(i, prog)) return i;
        }
        return -1;
    }

    /** The newest drip whose tip can be seen, or -1: the one a drop falls from. */
    public static int newest(double prog) {
        for (int i = DRIPS - 1; i >= 0; i--) {
            if (visible(i, prog) && !onGround(i, prog)) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ the puddle

    /** The puddle's half width on the ground, as a share of the candle's width: it spreads quickly at first, then slowly. */
    public static double puddle(double prog) {
        double p = clamp01(prog);
        return 0.80 + 1.25 * (1 - Math.pow(1 - p, 1.7));
    }

    /** How flat the puddle is: its depth as a share of its width (a view from a little above). */
    public static final double FLAT = 0.30;

    /** The bump {@code k} of the puddle's outline: a share of its radius, 0.82 to 1.18, rougher as it grows. */
    public static double edge(int k, double prog) {
        double rough = 0.35 + 0.65 * clamp01(prog);
        double v = 0.10 * Math.sin(k * 2.399 + 1.1) + 0.06 * Math.sin(k * 5.17 + 0.3) + 0.03 * Math.sin(k * 8.9);
        return 1.0 + rough * Math.max(-0.18, Math.min(0.18, v * 1.15));
    }

    /** How much of the puddle's depth is shown on the glossy side: the share of its centre that shines. */
    public static double shine(double prog) {
        return 0.55 + 0.35 * clamp01(prog);
    }

    // ------------------------------------------------------------------ the drop

    /** Where the drop is in its round, 0 to 1: it falls in the first part, and the ripple spreads in the rest. */
    public static double dropRound(long nowMs) {
        long m = ((nowMs % DROP_CYCLE_MS) + DROP_CYCLE_MS) % DROP_CYCLE_MS;
        return m / (double) DROP_CYCLE_MS;
    }

    /** How far the drop has fallen, 0 (at the tip) to 1 (in the puddle), speeding up as it goes; -1 when it is not falling. */
    public static double dropFall(long nowMs) {
        double r = dropRound(nowMs);
        if (r >= 0.35) return -1;
        double t = r / 0.35;
        return t * t;
    }

    /** How far the ripple has spread, 0 to 1; -1 when there is none. */
    public static double ripple(long nowMs) {
        double r = dropRound(nowMs);
        if (r < 0.35 || r > 0.95) return -1;
        return (r - 0.35) / 0.60;
    }
}
