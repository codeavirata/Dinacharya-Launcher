package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/**
 * The backdrop of Fluid Horizon: a deep teal twilight that is lighter at the horizon, a few still stars (at night), and three layers of hills
 * that fade into the dark. By day (the Light setting) it is a dawn mist with pale hills. It is drawn in the units of the poster (390 wide)
 * and has no motion, so it costs nothing to keep on screen and needs no reduced-motion variant.
 */
final class FluidScene {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private final SkyPaint sky = new SkyPaint();

    /** The same land under the sky of this minute: its colours, the stars and the weather. {@code arc} leaves the sun and the moon to the sun arc. */
    void draw(Canvas c, float w, float h, boolean dark, SkyNow s, boolean arc) {
        if (s == null) {
            draw(c, w, h, dark);
            return;
        }
        int[] k = SkyTones.sky(SkyTones.FLUID, dark, s);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{k[0], k[1], k[2], k[2]}, new float[]{0f, 0.42f, 0.70f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        if (dark) sky.stars(c, 14f, h * 0.45f, 26, (0.35f + 0.65f * s.night) * s.through());
        if (!arc) {   // low over the hills, where no words are but the quiet end of a row
            float x = 60f + 230f * (s.up ? s.sun : s.moon), y = h * (s.up ? 0.62f - 0.44f * s.high : 0.40f - 0.18f * (float) Math.sin(Math.PI * s.moon));
            if (s.up) sky.glow(c, x, y, 190f, SkyTones.sun(SkyTones.FLUID, dark, s), (dark ? 0.16f : 0.38f) * s.through());
            else if (dark) sky.moon(c, 306f, h * 0.115f, 15f, (0.25f + 0.75f * s.night) * s.through());
        }
        sky.weather(c, s, SkyTones.FLUID, dark, h * 0.085f, h * 0.225f, h * 0.70f, arc ? SkyPaint.WIDE : SkyPaint.RIGHT);
        int[] g = dark ? FluidRules.LAND_DARK : FluidRules.LAND_LIGHT;
        float[][] at = {{0.640f, 13f, 0f, 1.3f, 0.3f, 60f}, {0.678f, 17f, 10f, 1.7f, 2.0f, 65f}, {0.722f, 20f, 24f, 2.1f, 3.7f, 65f},
                {0.775f, 24f, 50f, 1.5f, 5.1f, 85f}, {0.845f, 20f, 20f, 2.4f, 1.1f, 120f}};
        for (int i = 0; i < 5; i++) {
            hill(c, w, h, h * at[i][0], at[i][1], at[i][2], at[i][3], at[i][4], SkyTones.land(SkyTones.FLUID, dark, s, g[2 * i], 0.2f),
                    SkyTones.land(SkyTones.FLUID, dark, s, g[2 * i + 1], 0.2f), at[i][5]);
        }
    }

    void draw(Canvas c, float w, float h, boolean dark) {
        int top = dark ? FluidRules.DARK_BG_TOP : FluidRules.LIGHT_BG_TOP;
        int bottom = dark ? FluidRules.DARK_BG_BOTTOM : FluidRules.LIGHT_BG_BOTTOM;
        p.setStyle(Paint.Style.FILL);
        // A paint keeps the alpha of the last colour it was given, and a gradient is multiplied by it: the stars leave it at about a fifth, so
        // from the second frame on the whole backdrop was drawn nearly see-through over the last frame (old clocks showed through). Always start opaque.
        p.setColor(0xFF000000);
        if (dark) {
            // as in the design: a deep night at the top that warms to a pale teal haze at the horizon (about two thirds down), then the land
            p.setShader(new LinearGradient(0, 0, 0, h, new int[]{top, 0xFF071820, 0xFF0D232F, 0xFF15313D, 0xFF304E55, 0xFF3C585E, 0xFF0E222A, 0xFF060F14},
                    new float[]{0f, 0.144f, 0.289f, 0.433f, 0.577f, 0.635f, 0.8f, 1f}, Shader.TileMode.CLAMP));
        } else {
            p.setShader(new LinearGradient(0, 0, 0, h, new int[]{top, DaySky.mix(top, bottom, 0.55f), bottom}, new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));
        }
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        if (dark) stars(c, w, h);
        // five ranges of mountains, each lower and darker than the one behind it (the far ones fade into the haze), as in the design
        if (dark) {
            hill(c, w, h, h * 0.640f, 13f, 0f, 1.3f, 0.3f, 0xFF26444F, 0xFF16303B, 55f);
            hill(c, w, h, h * 0.678f, 17f, 10f, 1.7f, 2.0f, 0xFF1F3B48, 0xFF122A35, 60f);
            hill(c, w, h, h * 0.722f, 20f, 24f, 2.1f, 3.7f, 0xFF173039, 0xFF0D222B, 60f);
            hill(c, w, h, h * 0.775f, 24f, 50f, 1.5f, 5.1f, 0xFF0F222B, 0xFF08171D, 80f);
            hill(c, w, h, h * 0.845f, 20f, 20f, 2.4f, 1.1f, 0xFF091B22, 0xFF060F14, 120f);
        } else {
            hill(c, w, h, h * 0.640f, 13f, 0f, 1.3f, 0.3f, 0xFFDCE6E7, 0xFFE6EEEE, 70f);
            hill(c, w, h, h * 0.678f, 17f, 10f, 1.7f, 2.0f, 0xFFD6E1E3, 0xFFE2EBEC, 70f);
            hill(c, w, h, h * 0.722f, 20f, 24f, 2.1f, 3.7f, 0xFFCFDBDD, 0xFFDCE6E7, 70f);
            hill(c, w, h, h * 0.775f, 24f, 50f, 1.5f, 5.1f, 0xFFC8D6D8, 0xFFD4E0E1, 90f);
            hill(c, w, h, h * 0.845f, 20f, 20f, 2.4f, 1.1f, 0xFFC0CFD1, 0xFFD0DCDE, 120f);
        }
    }

    /**
     * One range of mountains: pointed ridges (a few of them, of different sizes, laid over each other), tilted by {@code slope} (its height
     * at the left is {@code slope / 2} above its base and {@code slope / 2} below it at the right), filled from {@code top} at the ridge
     * to {@code bottom} {@code fade} lower.
     */
    private void hill(Canvas c, float w, float h, float base, float amp, float slope, float freq, float phase, int top, int bottom,
                      float fade) {
        path.reset();
        path.moveTo(0, h);
        float lowest = base;
        for (float x = 0; x <= w + 6f; x += 3f) {
            float u = x / w * (float) Math.PI;
            float n = 0.46f * ridge(u * freq + phase) + 0.30f * ridge(u * freq * 2.3f + phase * 1.7f) + 0.16f * ridge(u * freq * 5.1f + phase * 2.9f)
                    + 0.08f * ridge(u * freq * 11f + phase * 0.6f);
            float y = base - amp * n + slope * (x / w - 0.5f);
            if (y > lowest) lowest = y;
            path.lineTo(x, y);
        }
        path.lineTo(w + 6f, h);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);   // opaque: the stars before it leave the paint nearly transparent
        p.setShader(new LinearGradient(0, base - amp - slope / 2f, 0, lowest + fade, top, bottom, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }

    /** A wave with sharp tops and round bottoms, between -1 and 1. */
    private static float ridge(float a) {
        return 1f - 2f * Math.abs((float) Math.sin(a));
    }

    /** About twenty fixed points in the upper sky, of two sizes: the same every time, so the picture never flickers. */
    private void stars(Canvas c, float w, float h) {
        long seed = 90210L;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 18; i++) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L);
            float x = ((seed >>> 33) % 1000) / 1000f * w;
            seed = (seed * 6364136223846793005L + 1442695040888963407L);
            float y = ((seed >>> 33) % 1000) / 1000f * h * 0.45f;
            float r = i % 7 == 0 ? 1.1f : 0.65f;
            p.setColor(DaySky.alpha(0xFFFFFFFF, i % 7 == 0 ? 0.45f : 0.22f));
            c.drawCircle(x, y, r, p);
        }
    }
}
