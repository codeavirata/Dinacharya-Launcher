package app.dinacharya.wallpaper;

/** The curve of the wave chart: smooth, and never beyond the figures it passes through. */
public class WaveMathTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static double bez(double p0, double p1, double p2, double p3, double t) {
        double u = 1 - t;
        return u * u * u * p0 + 3 * u * u * t * p1 + 3 * u * t * t * p2 + t * t * t * p3;
    }

    /** The most the curve goes above or below the two points it joins (as a share of their gap), over the whole segment. */
    static boolean stays(double[] x, double[] y, double[] m, int i) {
        double[] c = WaveMath.control(x, y, m, i);
        double lo = Math.min(y[i], y[i + 1]) - 1e-9, hi = Math.max(y[i], y[i + 1]) + 1e-9;
        for (int k = 0; k <= 100; k++) {
            double v = bez(y[i], c[1], c[3], y[i + 1], k / 100.0);
            if (v < lo || v > hi) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        double[] x = {0, 1, 2, 3, 4, 5, 6, 7};
        double[] y = {50, 82, 40, 40, 71, 95, 20, 60};
        double[] m = WaveMath.slopes(x, y);
        ok("one slope for each point", m.length == y.length);
        boolean all = true;
        for (int i = 0; i < y.length - 1; i++) all &= stays(x, y, m, i);
        ok("the curve never goes beyond the two figures it joins (no overshoot)", all);
        ok("a peak (82) has a flat tangent", m[1] == 0);
        ok("a valley (40, 40) has a flat tangent", m[2] == 0 && m[3] == 0);
        ok("a peak at 95 and a valley at 20 are flat", m[5] == 0 && m[6] == 0);
        ok("a rising stretch rises", m[4] > 0);
        double[] flatY = {70, 70, 70, 70};
        double[] fm = WaveMath.slopes(new double[]{0, 1, 2, 3}, flatY);
        ok("equal figures stay a straight, flat line", fm[0] == 0 && fm[1] == 0 && fm[2] == 0 && fm[3] == 0);
        double[] rise = WaveMath.slopes(new double[]{0, 1, 2, 3}, new double[]{10, 20, 80, 90});
        boolean r2 = true;
        for (int i = 0; i < 3; i++) r2 &= stays(new double[]{0, 1, 2, 3}, new double[]{10, 20, 80, 90}, rise, i);
        ok("a steady rise is smooth and stays in range", r2 && rise[1] > 0 && rise[2] > 0);
        ok("one point: no slope to speak of, no crash", WaveMath.slopes(new double[]{0}, new double[]{5}).length == 1);
        ok("no points: empty", WaveMath.slopes(new double[0], new double[0]).length == 0);
        double[] uneven = {0, 1, 5, 6};
        double[] uy = {10, 60, 30, 90};
        double[] um = WaveMath.slopes(uneven, uy);
        boolean u = true;
        for (int i = 0; i < 3; i++) u &= stays(uneven, uy, um, i);
        ok("unevenly spaced points also stay in range", u);

        ok("nearest: between two points", WaveMath.nearest(2.4, x) == 2 && WaveMath.nearest(2.6, x) == 3);
        ok("nearest: beyond the ends", WaveMath.nearest(-5, x) == 0 && WaveMath.nearest(99, x) == 7);
        ok("nearest: no points", WaveMath.nearest(1, new double[0]) == -1);

        int[][] r = WaveMath.runs(new int[]{-1, 60, 70, -1, -1, 50, -1, 80, 90, 100});
        ok("runs: three stretches with figures", r.length == 3 && r[0][0] == 1 && r[0][1] == 2 && r[1][0] == 5 && r[1][1] == 5
                && r[2][0] == 7 && r[2][1] == 9);
        ok("runs: nothing measured", WaveMath.runs(new int[]{-1, -1}).length == 0 && WaveMath.runs(new int[0]).length == 0);
        ok("runs: all measured is one run", WaveMath.runs(new int[]{0, 10, 100}).length == 1 && WaveMath.runs(new int[]{0, 10, 100})[0][1] == 2);
        ok("runs: a figure of 0 counts as measured", WaveMath.runs(new int[]{0})[0][1] == 0);

        System.out.println(fails == 0 ? "ALL PASS" : "FAILS " + fails);
    }
}
