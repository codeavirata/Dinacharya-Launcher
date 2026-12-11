package app.dinacharya.wallpaper;

import java.util.Random;

/**
 * The ambient sounds of Zen Space, made in code (no sound files, no network): soft rain, a forest at night and a warm fire. Each is a short
 * loop of mono 16-bit samples whose end flows into its start, so it can play for hours without a click. Always the same for the same sound.
 * Uses no Android classes.
 */
public final class ZenNoise {
    public static final int RATE = 22050;
    public static final int SECONDS = 8;
    private static final int FADE = RATE / 2;   // half a second of the end is blended into the start

    private ZenNoise() {
    }

    /** One loop of {@code sound} ({@link ZenRules#SND_RAIN}, SND_FOREST or SND_FIRE); an empty loop for silence. */
    public static short[] loop(int sound) {
        int n = RATE * SECONDS + FADE;
        double[] x;
        switch (sound) {
            case ZenRules.SND_RAIN:
                x = rain(n);
                break;
            case ZenRules.SND_FOREST:
                x = forest(n);
                break;
            case ZenRules.SND_FIRE:
                x = fire(n);
                break;
            default:
                return new short[0];
        }
        // blend the extra tail into the start, so the last sample leads into the first
        int len = RATE * SECONDS;
        for (int i = 0; i < FADE; i++) {
            double w = i / (double) FADE;   // 0 at the start of the blend, 1 at its end
            x[i] = x[i] * w + x[len + i] * (1.0 - w);
        }
        double peak = 1e-9;
        for (int i = 0; i < len; i++) peak = Math.max(peak, Math.abs(x[i]));
        double gain = 0.55 * 32767.0 / peak;   // leaves room: the person sets the volume
        short[] out = new short[len];
        for (int i = 0; i < len; i++) out[i] = (short) Math.max(-32767, Math.min(32767, Math.round(x[i] * gain)));
        return out;
    }

    /** Rain: a soft hiss, with drops that patter on top of it. */
    private static double[] rain(int n) {
        Random r = new Random(11);
        double[] x = new double[n];
        double lp = 0, lp2 = 0;
        for (int i = 0; i < n; i++) {
            double w = r.nextGaussian();
            lp += 0.35 * (w - lp);       // takes the harsh top off
            lp2 += 0.04 * (lp - lp2);    // a warmer layer beneath
            x[i] = lp * 0.55 + lp2 * 1.4;
        }
        // drops: short, bright ticks at random moments
        int drops = SECONDS * 55;
        for (int d = 0; d < drops; d++) {
            int at = r.nextInt(n - 400);
            double amp = 0.25 + r.nextDouble() * 0.6;
            double f = 0.25 + r.nextDouble() * 0.5;
            for (int k = 0; k < 300; k++) x[at + k] += amp * Math.sin(k * f) * Math.exp(-k / 35.0) * 0.5;
        }
        return x;
    }

    /** A forest at night: wind moving in the leaves, and crickets that come and go. */
    private static double[] forest(int n) {
        Random r = new Random(23);
        double[] x = new double[n];
        double b1 = 0, b2 = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double w = r.nextGaussian();
            b1 += 0.02 * (w - b1);
            b2 += 0.002 * (w - b2);
            double gust = 0.6 + 0.4 * Math.sin(2 * Math.PI * t / SECONDS * 2.0 + 0.7);   // two swells in a loop
            x[i] = (b1 * 1.2 + b2 * 5.0) * gust;
        }
        // crickets: a high note pulsed about 14 times a second, in bursts of about a second with gaps between
        for (int c = 0; c < 3; c++) {
            double base = 4300 + c * 410;
            double offset = c * 2.7;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE + offset;
                double burst = Math.max(0.0, Math.sin(2 * Math.PI * t / 2.0));    // on for the first half of each two seconds
                double pulse = Math.max(0.0, Math.sin(2 * Math.PI * t * 14.0));
                x[i] += 0.07 * burst * pulse * Math.sin(2 * Math.PI * base * i / RATE);
            }
        }
        return x;
    }

    /** A warm fire: a low rumble, and the crackle of wood. */
    private static double[] fire(int n) {
        Random r = new Random(37);
        double[] x = new double[n];
        double b = 0, b2 = 0;
        for (int i = 0; i < n; i++) {
            double w = r.nextGaussian();
            b += 0.03 * (w - b);
            b2 += 0.2 * (w - b2);
            double flicker = 0.75 + 0.25 * Math.sin(i / (double) RATE * 5.3) * Math.sin(i / (double) RATE * 1.7);
            x[i] = b * 3.0 * flicker + b2 * 0.12;
        }
        // crackles: short bursts of noise that die away quickly
        int pops = SECONDS * 14;
        for (int p = 0; p < pops; p++) {
            int at = r.nextInt(n - 1600);
            int len = 150 + r.nextInt(700);
            double amp = 0.15 + r.nextDouble() * 0.9;
            for (int k = 0; k < len; k++) x[at + k] += amp * r.nextGaussian() * Math.exp(-k / (len / 4.0));
        }
        return x;
    }
}
