package app.dinacharya.wallpaper;

/**
 * The curve behind the wave chart of Analytics: a smooth line through the points that never swings above the highest or below the lowest
 * of its neighbours (a monotone cubic, Fritsch and Carlson), so a wave never claims a figure the days did not have. Also finds the point
 * nearest to a finger. Uses no Android classes.
 */
public final class WaveMath {
    private WaveMath() {
    }

    /**
     * The slope of the curve at each point (in value per unit of x). A point that is a peak or a valley of the data gets a flat tangent,
     * and a flat stretch stays flat.
     *
     * @param x strictly rising positions
     * @param y the values, same length as x
     */
    public static double[] slopes(double[] x, double[] y) {
        int n = x.length;
        double[] m = new double[n];
        if (n < 2) return m;
        double[] d = new double[n - 1];
        for (int i = 0; i < n - 1; i++) d[i] = (y[i + 1] - y[i]) / (x[i + 1] - x[i]);
        m[0] = d[0];
        m[n - 1] = d[n - 2];
        for (int i = 1; i < n - 1; i++) m[i] = d[i - 1] * d[i] <= 0 ? 0 : (d[i - 1] + d[i]) / 2;
        for (int i = 0; i < n - 1; i++) {
            if (d[i] == 0) {
                m[i] = 0;
                m[i + 1] = 0;
                continue;
            }
            double a = m[i] / d[i], b = m[i + 1] / d[i], s = a * a + b * b;
            if (s > 9) {
                double t = 3 / Math.sqrt(s);
                m[i] = t * a * d[i];
                m[i + 1] = t * b * d[i];
            }
        }
        return m;
    }

    /**
     * The two control points of the cubic Bezier from point {@code i} to point {@code i + 1}: {x1, y1, x2, y2}.
     */
    public static double[] control(double[] x, double[] y, double[] slope, int i) {
        double dx = (x[i + 1] - x[i]) / 3.0;
        return new double[]{x[i] + dx, y[i] + slope[i] * dx, x[i + 1] - dx, y[i + 1] - slope[i + 1] * dx};
    }

    /** The index of the position nearest to {@code at}, or -1 when there are none. */
    public static int nearest(double at, double[] x) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < x.length; i++) {
            double d = Math.abs(x[i] - at);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /**
     * Splits the values into runs of points that have a figure (a value below 0 means "no figure"): {start, end} of each run, end
     * included. A wave is drawn run by run, so a day with nothing saved leaves a gap, not a made-up line.
     */
    public static int[][] runs(int[] v) {
        int count = 0;
        for (int i = 0; i < v.length; i++) if (v[i] >= 0 && (i == 0 || v[i - 1] < 0)) count++;
        int[][] out = new int[count][];
        int k = 0;
        for (int i = 0; i < v.length; i++) {
            if (v[i] < 0) continue;
            int j = i;
            while (j + 1 < v.length && v[j + 1] >= 0) j++;
            out[k++] = new int[]{i, j};
            i = j;
        }
        return out;
    }
}
