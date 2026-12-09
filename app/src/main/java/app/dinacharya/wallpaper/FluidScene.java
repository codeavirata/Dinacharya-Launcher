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

    void draw(Canvas c, float w, float h, boolean dark) {
        int top = dark ? FluidRules.DARK_BG_TOP : FluidRules.LIGHT_BG_TOP;
        int bottom = dark ? FluidRules.DARK_BG_BOTTOM : FluidRules.LIGHT_BG_BOTTOM;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{top, DaySky.mix(top, bottom, 0.55f), bottom}, new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        if (dark) stars(c, w, h);
        // far, middle and near hills: each a little darker and lower than the one behind it
        int far = dark ? 0xFF22404A : 0xFFDCE6E7;
        int mid = dark ? 0xFF193139 : 0xFFD0DCDE;
        int near = dark ? 0xFF10242B : 0xFFC4D3D5;
        hill(c, w, h, h * 0.62f, 40f, 0.9f, 1.7f, 0.4f, far, dark ? 0.55f : 0.7f, dark);
        hill(c, w, h, h * 0.72f, 52f, 0.6f, 1.3f, 2.1f, mid, dark ? 0.75f : 0.85f, dark);
        hill(c, w, h, h * 0.83f, 44f, 0.8f, 2.2f, 4.0f, near, 1f, dark);
    }

    private void hill(Canvas c, float w, float h, float base, float amp, float f1, float f2, float phase, int color, float alpha, boolean dark) {
        path.reset();
        path.moveTo(0, h);
        for (float x = 0; x <= w + 6f; x += 6f) {
            float u = x / w * (float) Math.PI * 2f;
            float y = base - amp * (0.62f * (float) Math.sin(u * f1 + phase) + 0.38f * (float) Math.sin(u * f2 + phase * 1.7f));
            if (x == 0) path.lineTo(0, y);
            else path.lineTo(x, y);
        }
        path.lineTo(w + 6f, h);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, base - amp, 0, h, DaySky.alpha(color, alpha), DaySky.alpha(DaySky.mix(color, 0xFF000000, dark ? 0.25f : 0.04f), alpha),
                Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }

    /** About thirty fixed points in the upper sky, of two sizes: the same every time, so the picture never flickers. */
    private void stars(Canvas c, float w, float h) {
        long seed = 90210L;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 34; i++) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L);
            float x = ((seed >>> 33) % 1000) / 1000f * w;
            seed = (seed * 6364136223846793005L + 1442695040888963407L);
            float y = ((seed >>> 33) % 1000) / 1000f * h * 0.5f;
            float r = i % 7 == 0 ? 1.1f : 0.65f;
            p.setColor(DaySky.alpha(0xFFFFFFFF, i % 7 == 0 ? 0.55f : 0.28f));
            c.drawCircle(x, y, r, p);
        }
    }
}
