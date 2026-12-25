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
    static int[] sky(boolean formal, boolean dark) {
        return formal ? (dark ? new int[]{0xFF121C31, 0xFF24355A, 0xFF5F6B87} : new int[]{0xFFCBD8E8, 0xFFDDE4EC, 0xFFF0E7D3}) : (dark ? new int[]{0xFF2B1636, 0xFF6B2F50, 0xFFB65C58} : new int[]{0xFFFFD9B8, 0xFFFFB899, 0xFFF79A86});
    }

    static int sun(boolean formal, boolean dark) {
        return formal ? (dark ? 0xFFF3DDAE : 0xFFF5DDA3) : (dark ? 0xFFFFD7A0 : 0xFFFFF1C9);
    }

    static int[] hills(boolean formal, boolean dark) {
        return formal ? (dark ? new int[]{0xFF3D5178, 0xFF273858, 0xFF101A2E} : new int[]{0xFF9FB1CB, 0xFF5F7699, 0xFF1F3050}) : (dark ? new int[]{0xFF8A4359, 0xFF5F2A48, 0xFF2A1026} : new int[]{0xFFE98F78, 0xFFB65A6A, 0xFF5B2A4B});
    }

    private final SkyPaint sky = new SkyPaint();

    /** The home screen of a theme under the sky of this minute (or as it always was when {@code s} is null). The rest is as below. */
    void draw(Canvas c, float w, float h, int design, boolean dark, float land, float head, SkyNow s) {
        if (s == null) {
            draw(c, w, h, design, dark, land, head);
            return;
        }
        final Looks.Tok t = Looks.tok(design, dark);
        final float thru = s.through(), dim = 0.25f + 0.75f * s.night;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(null);
        if (design == Looks.CLEAN) {
            int[] k = SkyTones.sky(SkyTones.CLEAN, dark, s);
            float foot = h * 0.38f;
            p.setShader(new LinearGradient(0, 0, 0, foot, k, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            if (dark) sky.stars(c, 10f, h * 0.24f, 18, (s.up ? 0f : dim) * thru);
            int sun = SkyTones.sun(SkyTones.CLEAN, dark, s);
            // on a dark sky the light stands beside the clock, where it is under no words; on a light one it goes its way behind them
            float x = dark ? 344f : 40f + 310f * s.sun, y = dark ? h * 0.158f : h * (0.29f - 0.215f * s.high);
            if (s.up) {
                sky.glow(c, x, y, dark ? 90f : 170f, sun, (dark ? 0.22f : 0.75f) * thru);
                sky.disc(c, x, y, dark ? 15f : 21f, DaySky.alpha(sun, (dark ? 0.9f : 1f) * thru));
            } else if (dark) sky.moon(c, x, y, 16f, dim * thru);
            sky.weather(c, s, SkyTones.CLEAN, dark, h * 0.045f, h * 0.20f, h * 0.31f, SkyPaint.RIGHT);
            return;
        }
        if (design == Looks.TWILIGHT) {
            int[] k = SkyTones.sky(SkyTones.TWILIGHT, dark, s);
            p.setColor(k[2]);
            c.drawRect(0, 0, w, h, p);
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(w / 2f, 0, h * 0.52f, k, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h * 0.52f, p);
            p.setShader(null);
            if (dark) sky.stars(c, 10f, h * 0.24f, 18, (s.up ? 0f : dim) * thru);
            sky.weather(c, s, SkyTones.TWILIGHT, dark, h * 0.05f, h * 0.19f, h * 0.27f, SkyPaint.RIGHT);
            rings(c, w / 2f, 150f, t.accent);
            // the sun and the moon go round on the first ring, over the part of it that is free: from above the clock to the right, above the date
            double a = 1.17 + 1.69 * (s.up ? s.sun : s.moon);
            float x = w / 2f - 115f * (float) Math.cos(a), y = 150f - 115f * (float) Math.sin(a);
            int sun = dark ? 0xFFE9C48A : DaySky.mix(0xFFE8963C, 0xFFF0B45A, s.high);
            if (s.up) {
                sky.glow(c, x, y, 60f, sun, (dark ? 0.2f : 0.35f) * thru);
                sky.disc(c, x, y, 7f, DaySky.alpha(sun, (dark ? 0.55f : 0.9f) * (0.3f + 0.7f * thru)));
            } else if (dark) sky.crescent(c, x, y, 8f, DaySky.alpha(SkyTones.MOON, 0.55f * dim * thru));
            return;
        }
        final boolean formal = design == Looks.SUMMIT;
        final int tone = SkyTones.of(design);
        int[] k = SkyTones.sky(tone, dark, s);
        p.setShader(new LinearGradient(0, 0, 0, h, k, new float[]{0f, 0.40f, 0.66f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        float far = Math.max(92f, Math.min(150f, land - head - 120f)), mid = far * 0.5f;
        float crest = land - far - 30f;
        float r = Math.max(30f, Math.min(74f, (crest + 60f - head) / 2f));
        float top = Math.max(head + r + 10f, Math.min(h * 0.34f, crest - r * 0.3f)), low = land - far + r * 0.25f;
        if (dark) sky.stars(c, 14f, crest, 30, (s.up ? 0f : dim) * thru);
        if (s.up) {
            float x = w / 2f + (s.sun - 0.5f) * 250f, y = low + (top - low) * (float) Math.pow(s.high, 0.8);
            int sun = SkyTones.sun(tone, dark, s);
            sky.disc(c, x, y, r * 1.84f, DaySky.alpha(sun, (dark ? 0.07f : 0.2f) * thru));
            sky.disc(c, x, y, r * 1.38f, DaySky.alpha(sun, (dark ? 0.1f : 0.3f) * thru));
            sky.disc(c, x, y, r, DaySky.alpha(sun, thru));
        } else if (dark) {
            float m = (float) Math.sin(Math.PI * s.moon);
            sky.moon(c, w / 2f + (s.moon - 0.5f) * 230f, low + (top - low) * (0.25f + 0.75f * m), r * 0.6f, dim * thru);
        }
        sky.weather(c, s, tone, dark, head + 34f, crest - 4f, land - far * 0.6f, SkyPaint.WIDE);
        int[] g = hills(formal, dark);
        hill(c, w, h, land - far, 30f, 0.9f, 0.5f, SkyTones.land(tone, dark, s, g[0], 0.12f));
        hill(c, w, h, land - mid, 24f, 1.0f, 1.3f, SkyTones.land(tone, dark, s, g[1], 0.05f));
        // the nearest hill is what the day is written on: it only gets darker
        hill(c, w, h, land, 14f, 0.95f, 0.2f, DaySky.mix(DaySky.mix(g[2], formal ? 0xFF2A3444 : 0xFF3E2A40, dark ? 0f : s.grey() * 0.5f), formal ? 0xFF070C17 : 0xFF140814, dark ? 0.35f * s.night : 0f));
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
        final boolean formal = design == Looks.SUMMIT;
        boolean quiet = land <= 0;   // a screen of its own: a paler sky and hills, so that words read anywhere on it
        int[] s = !quiet ? sky(formal, dark) : formal ? (dark ? new int[]{0xFF0F1727, 0xFF152038, 0xFF1F2D4A} : new int[]{0xFFF4F5F8, 0xFFEAEEF4, 0xFFDFE6EF})
                : dark ? new int[]{0xFF2A1526, 0xFF3A1D38, 0xFF54304A} : new int[]{0xFFFFEBDD, 0xFFFFDEC6, 0xFFFFD0B4};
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
            int sun = sun(formal, dark);
            p.setColor(DaySky.alpha(sun, dark ? 0.07f : 0.2f));
            c.drawCircle(w / 2f, cy, r * 1.84f, p);
            p.setColor(DaySky.alpha(sun, dark ? 0.1f : 0.3f));
            c.drawCircle(w / 2f, cy, r * 1.38f, p);
            p.setColor(sun);
            c.drawCircle(w / 2f, cy, r, p);
        }
        int[] g = !quiet ? hills(formal, dark) : formal ? (dark ? new int[]{0xFF24365A, 0xFF1C2A47, 0xFF142036} : new int[]{0xFFD5DEE9, 0xFFCAD5E3, 0xFFBECADB})
                : dark ? new int[]{0xFF4C2944, 0xFF3F2139, 0xFF2E172B} : new int[]{0xFFFFD3B8, 0xFFFFCBAE, 0xFFFFC3A5};
        hill(c, w, h, land - far, 30f, 0.9f, 0.5f, g[0]);
        hill(c, w, h, land - mid, 24f, 1.0f, 1.3f, g[1]);
        hill(c, w, h, land, 14f, 0.95f, 0.2f, g[2]);
    }

    /** The sky of the alarm of Sunrise and Summit: from yellow down to coral, or from pale gold to slate, over three hills that end in a dark one, which the last answers stand on. */
    void morning(Canvas c, float w, float h, boolean formal, boolean dark) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, 0, 0, h, dark ? sky(formal, true) : formal ? new int[]{0xFFF1DFB2, 0xFFD3DAE4, 0xFFA3B5CF} : new int[]{0xFFFFD27A, 0xFFFFA97F, 0xFFF08C80}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        int[] g = hills(formal, dark);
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
