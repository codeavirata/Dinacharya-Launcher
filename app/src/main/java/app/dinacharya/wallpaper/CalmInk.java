package app.dinacharya.wallpaper;

import java.util.Arrays;

/**
 * Picks the colour of the words on a calm wallpaper from what is really behind them: near-black or white, whichever is easier to read
 * there. The measure is the contrast of WCAG (1 to 21; 4.5 is the least for ordinary text), taken at the harder spots of the ground, not
 * its average. Uses no Android classes.
 */
final class CalmInk {
    static final int DARK = 0xFF0B151B, LIGHT = 0xFFFFFFFF;
    /** The least contrast at which lines that stand together keep one colour. The words are strong ones, for which WCAG asks 3; this is above it. */
    static final float ENOUGH = 3.7f;

    private CalmInk() {
    }

    static int ink(boolean light) {
        return light ? LIGHT : DARK;
    }

    private static double part(int v) {
        double c = v / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    /** How bright a colour is to the eye, 0 to 1. */
    static float bright(int rgb) {
        return (float) (0.2126 * part(rgb >> 16 & 255) + 0.7152 * part(rgb >> 8 & 255) + 0.0722 * part(rgb & 255));
    }

    static float contrast(float a, float b) {
        return (Math.max(a, b) + 0.05f) / (Math.min(a, b) + 0.05f);
    }

    /** How well an ink reads on a piece of ground: the contrast that nine in ten of its points have at least. */
    static float score(int[] ground, boolean light) {
        if (ground == null || ground.length == 0) return 0f;
        float ink = bright(ink(light));
        float[] all = new float[ground.length];
        for (int i = 0; i < all.length; i++) all[i] = contrast(bright(ground[i]), ink);
        Arrays.sort(all);
        return all[all.length / 10];
    }

    /**
     * Whether some of the ground is too close to the ink, although most of it is not: a moon behind white words, a dark ridge behind dark
     * ones. Such words get a stronger edge.
     */
    static boolean rough(int[] ground, boolean light) {
        if (ground == null) return false;
        float ink = bright(ink(light));
        int bad = 0;
        for (int p : ground) if (contrast(bright(p), ink) < 3f) bad++;
        return bad * 50 > ground.length;   // more than one point in fifty: a few stars do not count
    }

    /** The colour of the edge: dark round white words, light round dark ones; 0 for none. */
    static int edge(boolean light, boolean rough) {
        return light ? rough ? 0xE6000000 : 0x59000000 : rough ? 0xD9FFFFFF : 0;
    }

    /** Whether white reads better than near-black on this piece. */
    static boolean light(int[] ground) {
        return score(ground, true) > score(ground, false);
    }

    /**
     * The colours of lines that stand together, each with its own piece of ground; true is white. One colour for all of them when it can be
     * read everywhere, because that looks calmer; otherwise each line gets the one that reads best where it stands.
     */
    static boolean[] lines(int[][] grounds) {
        boolean[] out = new boolean[grounds.length];
        float dark = Float.MAX_VALUE, white = Float.MAX_VALUE;
        for (int[] g : grounds) {
            dark = Math.min(dark, score(g, false));
            white = Math.min(white, score(g, true));
        }
        if (Math.max(dark, white) >= ENOUGH) Arrays.fill(out, white > dark);
        else for (int i = 0; i < out.length; i++) out[i] = light(grounds[i]);
        return out;
    }
}
