package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * What the sky and the weather are drawn with, in the units of a screen {@link DaySky#W} wide: clouds, rain, snow, mist, stars, a moon and a
 * flash of lightning. Everything stands still (the picture is drawn once a minute), so it costs no battery, and everything stands in the same
 * place every time, so nothing jumps from one minute to the next. The colours come from {@link SkyTones}.
 */
final class SkyPaint {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), cut = new Path();
    private final RectF rect = new RectF();

    // {x, y, size}: y from 0 (the top of the part of the sky given) to 1 (its foot). The first ones are seen in fair weather, all in rain.
    /** Clouds over the whole width. */
    static final float[][] WIDE = {{322f, 0.34f, 1.05f}, {66f, 0.12f, 0.9f}, {204f, 0.02f, 0.75f}, {24f, 0.62f, 0.95f}, {262f, 0.80f, 1.0f}};
    /** Clouds that keep clear of a clock on the left. */
    static final float[][] RIGHT = {{334f, 0.46f, 0.95f}, {286f, 0.06f, 0.75f}, {118f, -0.02f, 0.62f}, {214f, 0.02f, 0.8f}, {380f, 0.86f, 0.85f}};

    private static final int GOLDEN = 0x9E3779B9;

    /** A number from 0 to 1 that is always the same for the same {@code i} and {@code k}. */
    static float spot(int i, int k) {
        int h = (i + 1) * GOLDEN + k * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h >>> 8) / (float) (1 << 24);
    }

    /** The weather between {@code y0} and {@code y1}, with rain and snow falling on to {@code foot}. */
    void weather(Canvas c, SkyNow s, int look, boolean dark, float y0, float y1, float foot, float[][] places) {
        weather(c, s, SkyTones.cloud(look, dark, s), SkyTones.fall(look, dark, s), y0, y1, foot, places);
    }

    void weather(Canvas c, SkyNow s, int cloud, int fall, float y0, float y1, float foot, float[][] places) {
        int n;
        switch (s.weather) {
            case SkyNow.CLEAR: return;
            case SkyNow.FAIR: n = 2; break;
            case SkyNow.CLOUDY: n = 3; break;
            case SkyNow.FOG: n = 0; break;
            case SkyNow.SNOW: n = 4; break;
            default: n = places.length;
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) cloud(c, places[i][0], y0 + (y1 - y0) * places[i][1], places[i][2], cloud);
        if (s.weather == SkyNow.THUNDER) bolt(c, places[0][0] - 20f, y0 + (y1 - y0) * places[0][1] + 16f, 1.15f, 0xFFFFD873);
        if (s.weather == SkyNow.FOG) mist(c, y0, foot, cloud);
        else if (s.weather == SkyNow.SNOW) snow(c, y0 + 20f, foot, fall);
        else if (s.wet()) rain(c, y0 + (y1 - y0) * 0.25f, foot, fall, s.weather == SkyNow.RAIN ? 1f : 1.6f);
    }

    /** Only what falls or hangs in the air (rain, snow, mist, far lightning), for a picture that has clouds of its own. */
    void falling(Canvas c, SkyNow s, int color, float y0, float foot) {
        if (s.weather == SkyNow.FOG) mist(c, y0, foot, DaySky.mix(color, 0xFFFFFFFF, s.night > 0.45f ? 0f : 0.7f));
        else if (s.weather == SkyNow.SNOW) snow(c, y0, foot, DaySky.alpha(0xFFFFFFFF, 0.75f));
        else if (s.wet()) rain(c, y0, foot, DaySky.alpha(color, 0.3f), s.weather == SkyNow.RAIN ? 0.8f : 1.3f);
        if (s.weather == SkyNow.THUNDER) glow(c, 285f, y0 + (foot - y0) * 0.22f, 120f, 0xFFFFF1C9, 0.4f);
    }

    /** One cloud: a flat foot with round tops. */
    private void cloud(Canvas c, float x, float y, float k, int color) {
        path.reset();
        path.setFillType(Path.FillType.WINDING);
        rect.set(x - 64f * k, y - 14f * k, x + 64f * k, y + 18f * k);
        path.addRoundRect(rect, 16f * k, 16f * k, Path.Direction.CW);
        path.addCircle(x - 30f * k, y - 14f * k, 21f * k, Path.Direction.CW);
        path.addCircle(x + 4f * k, y - 24f * k, 27f * k, Path.Direction.CW);
        path.addCircle(x + 36f * k, y - 11f * k, 19f * k, Path.Direction.CW);
        p.setColor(color);
        c.drawPath(path, p);
    }

    private void rain(Canvas c, float y0, float y1, int color, float strength) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(1.2f);
        p.setColor(color);
        int n = Math.round((y1 - y0) / 7f * strength);
        for (int i = 0; i < n; i++) {
            float x = spot(i, 1) * (DaySky.W + 20f) - 5f, y = y0 + spot(i, 2) * (y1 - y0 - 18f), l = 11f + 9f * spot(i, 3);
            c.drawLine(x, y, x - l * 0.22f, y + l, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void snow(Canvas c, float y0, float y1, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        int n = Math.round((y1 - y0) / 6f);
        for (int i = 0; i < n; i++) c.drawCircle(spot(i, 4) * DaySky.W, y0 + spot(i, 5) * (y1 - y0), 1.1f + 1.3f * spot(i, 6), p);
    }

    /** Long soft bands, one over the other. */
    private void mist(Canvas c, float y0, float y1, int color) {
        final float band = (y1 - y0) / 4f;
        for (int i = 0; i < 4; i++) {
            float y = y0 + band * i;
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(0, y, 0, y + band * 1.3f, new int[]{DaySky.alpha(color, 0f), DaySky.alpha(color, 0.34f), DaySky.alpha(color, 0f)},
                    new float[]{0f, 0.45f + 0.1f * (i % 2), 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, y, DaySky.W, y + band * 1.3f, p);
        }
        p.setShader(null);
    }

    private void bolt(Canvas c, float x, float y, float k, int color) {
        path.reset();
        path.moveTo(x + 6f * k, y);
        path.lineTo(x - 7f * k, y + 21f * k);
        path.lineTo(x + 1f * k, y + 21f * k);
        path.lineTo(x - 5f * k, y + 41f * k);
        path.lineTo(x + 12f * k, y + 15f * k);
        path.lineTo(x + 4f * k, y + 15f * k);
        path.lineTo(x + 13f * k, y);
        path.close();
        p.setColor(color);
        c.drawPath(path, p);
    }

    void stars(Canvas c, float y0, float y1, int n, float strength) {
        if (strength <= 0.01f) return;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            p.setColor(DaySky.alpha(0xFFFFFFFF, (0.3f + 0.5f * spot(i, 9)) * strength));
            c.drawCircle(8f + spot(i, 7) * (DaySky.W - 16f), y0 + spot(i, 8) * (y1 - y0), i % 6 == 0 ? 1.4f : 0.85f, p);
        }
    }

    /** A crescent with a little light round it. */
    void moon(Canvas c, float x, float y, float r, float strength) {
        if (strength <= 0.01f) return;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(DaySky.alpha(SkyTones.MOON, 0.07f * strength));
        c.drawCircle(x, y, r * 2.3f, p);
        crescent(c, x, y, r, DaySky.alpha(SkyTones.MOON, strength));
    }

    void crescent(Canvas c, float x, float y, float r, int color) {
        path.reset();
        path.addCircle(x, y, r, Path.Direction.CW);
        cut.reset();
        cut.addCircle(x + r * 0.46f, y - r * 0.26f, r * 0.84f, Path.Direction.CW);
        path.op(cut, Path.Op.DIFFERENCE);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawPath(path, p);
    }

    /** The light round the sun. */
    void glow(Canvas c, float x, float y, float r, int color, float strength) {
        if (strength <= 0.01f) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y, r, new int[]{DaySky.alpha(color, strength), DaySky.alpha(color, strength * 0.28f), DaySky.alpha(color, 0f)},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    void disc(Canvas c, float x, float y, float r, int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(x, y, r, p);
    }
}
