package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * What stands behind a full screen in each theme: a sun over hills (Sunrise), a plain page, or on the home screen a clear sky over one (Clean),
 * or a teal light at the top with soft rings (Twilight). It is drawn in the units of the design (390 wide) and never moves.
 */
final class LookScene {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    /** The colours of Sunrise's sky from the top down, its sun, and its three hills from the farthest to the nearest. */
    static int[] sky(boolean dark) {
        return dark ? new int[]{0xFF2B1636, 0xFF6B2F50, 0xFFB65C58} : new int[]{0xFFFFD9B8, 0xFFFFB899, 0xFFF79A86};
    }

    static int sun(boolean dark) {
        return dark ? 0xFFFFD7A0 : 0xFFFFF1C9;
    }

    static int[] hills(boolean dark) {
        return dark ? new int[]{0xFF8A4359, 0xFF5F2A48, 0xFF2A1026} : new int[]{0xFFE98F78, 0xFFB65A6A, 0xFF5B2A4B};
    }

    /**
     * {@code land} is where the nearest hill begins (its ground is what words are written on), or 0 for a screen with cards of its own;
     * {@code head} is where the words at the top end, which the sun stays under.
     */
    void draw(Canvas c, float w, float h, int design, boolean dark, float land, float head) {
        Looks.Tok t = Looks.tok(design, dark);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);   // opaque: a paint keeps the alpha of the last colour, and a gradient is multiplied by it
        p.setShader(null);
        if (design == Looks.CLEAN) {
            if (land > 0) {   // the home screen: a clear sky over the page of the day
                p.setShader(new LinearGradient(0, 0, 0, h * 0.38f, dark ? 0xFF16243D : 0xFFC9DCFB, dark ? 0xFF0F1828 : 0xFFE4EDFD, Shader.TileMode.CLAMP));
            } else {
                p.setColor(t.bg);
            }
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            return;
        }
        if (design == Looks.TWILIGHT) {
            p.setColor(t.bg);
            c.drawRect(0, 0, w, h, p);
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(w / 2f, 0, h * 0.52f, new int[]{t.glow, DaySky.mix(t.glow, t.bg, 0.55f), t.bg}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h * 0.52f, p);
            p.setShader(null);
            rings(c, w / 2f, 150f, t.accent);
            return;
        }
        boolean quiet = land <= 0;   // a screen of its own: a paler sky and hills, so that words read anywhere on it
        int[] s = !quiet ? sky(dark) : dark ? new int[]{0xFF2A1526, 0xFF3A1D38, 0xFF54304A} : new int[]{0xFFFFEBDD, 0xFFFFDEC6, 0xFFFFD0B4};
        p.setShader(new LinearGradient(0, 0, 0, h, s, new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        float far = 150f, mid = 76f;
        if (quiet) {
            land = h * 0.92f;
            far = 110f;
            mid = 56f;
        } else {   // the sun stands between the words at the top and the hills, and sinks behind them on a full day
            far = Math.max(92f, Math.min(150f, land - head - 120f));
            mid = far * 0.5f;
            float crest = land - far - 30f;
            float r = Math.max(34f, Math.min(90f, (crest + 60f - head) / 2f));
            float cy = Math.max(head + r + 10f, Math.min(h * 0.34f, crest - r * 0.3f));
            int sun = sun(dark);
            p.setColor(DaySky.alpha(sun, dark ? 0.07f : 0.2f));
            c.drawCircle(w / 2f, cy, r * 1.84f, p);
            p.setColor(DaySky.alpha(sun, dark ? 0.1f : 0.3f));
            c.drawCircle(w / 2f, cy, r * 1.38f, p);
            p.setColor(sun);
            c.drawCircle(w / 2f, cy, r, p);
        }
        int[] g = !quiet ? hills(dark) : dark ? new int[]{0xFF4C2944, 0xFF3F2139, 0xFF2E172B} : new int[]{0xFFFFD3B8, 0xFFFFCBAE, 0xFFFFC3A5};
        hill(c, w, h, land - far, 30f, 0.9f, 0.5f, g[0]);
        hill(c, w, h, land - mid, 24f, 1.0f, 1.3f, g[1]);
        hill(c, w, h, land, 14f, 0.95f, 0.2f, g[2]);
    }

    /** The sky of the Sunrise alarm: from yellow down to coral, over three hills that end in a dark one, which the last answers stand on. */
    void morning(Canvas c, float w, float h, boolean dark) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, 0, 0, h, dark ? sky(true) : new int[]{0xFFFFD27A, 0xFFFFA97F, 0xFFF08C80}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        int[] g = hills(dark);
        hill(c, w, h, h - 222f, 20f, 0.95f, 0.6f, g[0]);
        hill(c, w, h, h - 188f, 16f, 1.05f, 1.4f, g[1]);
        hill(c, w, h, h - 152f, 10f, 0.95f, 0.3f, g[2]);
    }

    /** The night of Twilight: the light at the top and the rings in blue. */
    void night(Canvas c, float w, float h, boolean dark) {
        int top = dark ? 0xFF1B2B52 : 0xFFCBD9F6, mid = dark ? 0xFF0C1322 : 0xFFEAF0FA, low = dark ? 0xFF0A0F1A : 0xFFF6FAF9;
        p.setStyle(Paint.Style.FILL);
        p.setColor(low);
        c.drawRect(0, 0, w, h, p);
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(w / 2f, 0, h * 0.62f, new int[]{top, mid, low}, new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h * 0.62f, p);
        p.setShader(null);
        rings(c, w / 2f, 150f, dark ? 0xFFA9C7FF : 0xFF3F5FA8);
    }

    private void rings(Canvas c, float x, float y, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        float[] r = {115f, 175f, 240f}, strength = {0.34f, 0.2f, 0.1f};
        for (int i = 0; i < r.length; i++) {
            p.setColor(DaySky.alpha(color, strength[i]));
            c.drawCircle(x, y, r[i], p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void hill(Canvas c, float w, float h, float top, float amp, float freq, float phase, int color) {
        path.reset();
        path.moveTo(0, h);
        for (float x = 0; x <= w + 6f; x += 6f) {
            path.lineTo(x, top + amp * (float) Math.sin(x / w * 2 * Math.PI * freq + phase * Math.PI));
        }
        path.lineTo(w + 6f, h);
        path.close();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawPath(path, p);
    }
}
