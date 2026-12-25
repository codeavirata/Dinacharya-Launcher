package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * The six calm pictures that the app draws itself, in the units of a screen {@link DaySky#W} wide. Each has its own land: mountains, a lake,
 * dunes, a wood in mist, round hills, a night range. The land lies low and is pale where the app names stand, so the names stay easy to
 * read. With a {@link SkyNow} the light, the clouds and the falling weather are those of this minute; without one it is a clear day.
 */
final class CalmScenes {
    private static final float W = DaySky.W;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path path = new Path(), side = new Path();
    private final SkyPaint falling = new SkyPaint();
    private Canvas c;
    private SkyNow sky;
    private float h;
    private boolean dark;

    /** The line of the land: how far it rises (about -1 to 1) at {@code x}, a part of the width. */
    private interface Line {
        float at(float x);
    }

    void draw(Canvas canvas, CalmCatalog.Scene s, float height, SkyNow now) {
        c = canvas;
        sky = now;
        h = height;
        dark = s.light;
        p.setStyle(Paint.Style.FILL);
        switch (s.id) {
            case "lake": lake(); break;
            case "dunes": dunes(); break;
            case "mist": mist(); break;
            case "sage": sage(); break;
            case "night": night(); break;
            default: dawn();
        }
        if (sky != null) falling.falling(c, sky, tone(dark || sky.night > CalmPainter.NIGHT ? 0xFFB9CBD8 : 0xFF6A7D8A), h * 0.36f, h * 0.88f);
        c = null;
        sky = null;
    }

    // ------------------------------------------------------------------ the pictures

    private void dawn() {
        air(h, new int[]{0xD9E1EA, 0xEFE6E1, 0xF3D3BF, 0xE9B79F}, 0f, 0.38f, 0.62f, 0.8f);
        stars(0.6f);
        glow(285, h * 0.69f, 260, 0xFFE9CF, 0.9f);
        clouds(0xFFFFFF, 0.75f);
        ridge(x -> peak(x, 3, 2.1f), h * 0.745f, 34, 0xDDB9AF, 0xEBCBBB, 90, 0.3f);
        ridge(x -> peak(x, 8, 2.6f), h * 0.815f, 34, 0xC4A0A0, 0xDDB9B0, 95, 0.25f);
        ridge(x -> peak(x, 12, 2.2f), h * 0.895f, 32, 0x8A7990, 0xAC929D, 95, 0.15f);
        ridge(x -> hill(x, 5, 2.6f), h * 0.965f, 22, 0x4B4A63, 0x5A5670, 80, 0.05f);
    }

    private void lake() {
        air(h * 0.74f, new int[]{0x14243A, 0x29455C, 0x456577, 0x66848F}, 0f, 0.45f, 0.8f, 1f);
        stars(0.5f);
        clouds(0xB9CDD6, 0.35f);
        ridge(x -> peak(x, 4, 2f), h * 0.72f, 36, 0x40606F, 0x587784, 80, 0.3f);
        ridge(x -> peak(x, 9, 3f), h * 0.762f, 22, 0x2A4655, 0x48656F, 80, 0.2f);
        float water = h * 0.775f;
        p.setShader(down(water, h, new int[]{tone(0x55747F, 0.3f), tone(0x3C5A69, 0.2f), tone(0x182B3D, 0.1f)}, 0f, 0.35f, 1f));
        c.drawRect(0, water, W, h, p);
        c.save();   // the near shore again, upside down in the water
        c.clipRect(0, water, W, h);
        c.translate(0, 2 * water);
        c.scale(1, -1);
        p.setAlpha(107);
        ridge(x -> peak(x, 9, 3f), h * 0.762f, 22, 0x203846, 0x34515F, 80, 0.2f);
        p.setAlpha(255);
        c.restore();
        int shine = sky == null ? 51 : Math.round(51 * (1f - 0.6f * sky.night));
        for (int i = 0; i < 16; i++) {
            float y = water + 3 + (float) Math.pow(i / 16f, 1.6) * (h - water - 10), l = 40 + 120 * SkyPaint.spot(i, 71), x = SkyPaint.spot(i, 72) * W;
            p.setShader(new LinearGradient(x - l, 0, x + l, 0, new int[]{0x00D2E4E8, shine << 24 | 0xD2E4E8, 0x00D2E4E8}, null, Shader.TileMode.CLAMP));
            c.drawRect(x - l, y, x + l, y + 0.9f, p);
        }
        p.setShader(null);
    }

    private void dunes() {
        air(h * 0.8f, new int[]{0xEEE6DA, 0xF2E0C6, 0xE9C79C}, 0f, 0.5f, 1f);
        stars(0.6f);
        glow(90, h * 0.62f, 240, 0xFFF3DC, 0.8f);
        clouds(0xFFFFFF, 0.7f);
        dune(new float[]{.763f, 90, .763f, 150, .718f, 215, .713f, 270, .728f, 330, .763f, .768f}, 0xE8C59B, 0xDDB384, 0xD9B083, 0xD3A777, new float[]{250, 235, .808f, 262, .768f});
        dune(new float[]{.828f, 60, .813f, 95, .793f, 130, .790f, 215, .813f, 300, .863f, .853f}, 0xDFB484, 0xCF9D6A, 0xC79463, 0xBA8453, new float[]{185, 140, .928f, 185, .858f});
        dune(new float[]{.958f, 110, .953f, 215, .893f, 292, .886f, 325, .898f, 360, .918f, .928f}, 0xCD9A66, 0xB27C4B, 0xA9744A, 0x8F5E3A, new float[]{330, 290, .998f, 335, .928f});
    }

    private void mist() {
        air(h * 0.85f, new int[]{0xE3EAE9, 0xEEF2EF, 0xCFDCD7}, 0f, 0.45f, 1f);
        stars(0.6f);
        clouds(0xFFFFFF, 0.9f);
        ridge(x -> hill(x, 6, 2.2f), h * 0.735f, 30, 0xC3D2CD, 0xDDE7E3, 80, 0.25f);
        wood(x -> hill(x, 11, 2f), h * 0.82f, 26, 0xA9C0B9, 0xCFDDD8, 75, 13, 31);
        wood(x -> hill(x, 17, 1.7f), h * 0.90f, 24, 0x78998F, 0xA8BFB7, 75, 24, 41);
        wood(x -> hill(x, 23, 1.6f), h * 0.985f, 20, 0x355752, 0x4A6C65, 80, 40, 51);
    }

    private void sage() {
        air(h, new int[]{0xE9EDE4, 0xCFDACB}, 0f, 1f);
        stars(0.6f);
        clouds(0xFFFFFF, 0.75f);
        round(330, h * 1.05f, 275, 0xC6D4C2, 0xB4C6B1);
        round(40, h * 1.19f, 330, 0xB0C3AE, 0x98AF97);
        round(320, h * 1.30f, 330, 0x91A992, 0x748F78);
    }

    private void night() {
        air(h * 0.86f, new int[]{0x060A13, 0x0E1829, 0x1E2E49, 0x34476A}, 0f, 0.45f, 0.8f, 1f);
        field(120, 1f);
        clouds(0x8FA3C4, 0.22f);
        ridge(x -> peak(x, 14, 2f), h * 0.76f, 36, 0x243553, 0x33476A, 95, 0f);
        ridge(x -> peak(x, 21, 2.4f), h * 0.84f, 34, 0x18253D, 0x24344F, 95, 0f);
        ridge(x -> peak(x, 27, 2f), h * 0.925f, 30, 0x0C1424, 0x111C30, 95, 0f);
    }

    // ------------------------------------------------------------------ the light

    /** A colour in the light of this minute: warmer when the sun is low, greyer in bad weather, dark at night. */
    private int tone(int color, float warm) {
        int k = color | 0xFF000000;
        if (sky == null) return k;
        if (sky.up) k = DaySky.mix(k, dark ? 0xFFB4685A : 0xFFFFC08A, warm * DaySky.clamp(1f - sky.high / 0.45f, 0f, 1f));
        k = DaySky.mix(k, dark ? 0xFF2A343C : 0xFFB4BEC4, sky.grey() * 0.55f);
        if (!dark) k = DaySky.mix(k, 0xFF565C8C, 1.8f * sky.night * (1f - sky.night));   // the blue hour, on the way from day to night
        return DaySky.mix(k, dark ? 0xFF0A1120 : 0xFF0C1730, (dark ? 0.45f : 0.86f) * sky.night);
    }

    private int tone(int color) {
        return tone(color, 0f);
    }

    private static LinearGradient down(float y0, float y1, int[] colors, float... at) {
        return new LinearGradient(0, y0, 0, Math.max(y0 + 1, y1), colors, at, Shader.TileMode.CLAMP);
    }

    private void air(float foot, int[] colors, float... at) {
        int[] k = new int[colors.length];
        for (int i = 0; i < k.length; i++) k[i] = tone(colors[i], 0.05f + 0.3f * at[i]);
        p.setColor(0xFF000000);
        p.setShader(down(0, foot, k, at));
        c.drawRect(0, 0, W, h, p);
        p.setShader(null);
    }

    /** Light over the land where the sun comes up; it goes out with the day and behind clouds. */
    private void glow(float x, float y, float r, int color, float a) {
        if (sky != null) a *= (1f - sky.night) * (0.35f + 0.65f * sky.through());
        if (a <= 0.02f) return;
        int k = tone(color);
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y, r, new int[]{DaySky.alpha(k, a), DaySky.alpha(k, a * 0.45f), DaySky.alpha(k, 0f)}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, h, p);
        p.setShader(null);
    }

    /** Stars that come out over a day picture at night. */
    private void stars(float strength) {
        if (sky != null) field(80, strength * sky.night * sky.through());
    }

    /** Many faint stars and a few bright ones, thinning out towards the land. */
    private void field(int n, float strength) {
        if (strength <= 0.02f) return;
        p.setShader(null);
        for (int i = 0; i < n; i++) {
            float m = (float) Math.pow(SkyPaint.spot(i, 9), 3), y = SkyPaint.spot(i, 8) * h * 0.62f;
            p.setColor(DaySky.alpha(i % 5 == 0 ? 0xFFECD2 : 0xE1E9FA, strength * ((0.18f + 0.7f * m) * (1f - y / (h * 0.68f)) + 0.04f)));
            c.drawCircle(SkyPaint.spot(i, 7) * W, y, 0.5f + 0.95f * m, p);
        }
        p.setColor(0xFF000000);   // what is drawn next is solid
    }

    // {x, height in the band, length, thickness}
    private static final float[][] CLOUDS = {{300, .30f, 300, 26}, {70, .05f, 260, 20}, {210, .62f, 340, 30}, {20, .92f, 300, 26}, {360, .98f, 280, 24}};

    /** Long thin clouds between the date and the names: as many as the weather has, and heavier when it is wet. */
    private void clouds(int color, float a) {
        if (sky == null || sky.weather == SkyNow.CLEAR || sky.weather == SkyNow.FOG) return;
        int n = sky.weather == SkyNow.FAIR ? 3 : CLOUDS.length;
        int k = tone(sky.wet() ? DaySky.mix(color | 0xFF000000, 0xFF6E7C88, 0.6f) : color);
        if (sky.night > 0f) k = DaySky.mix(k, 0xFF8FA3C4, 0.5f * sky.night);
        a *= (1f - 0.55f * sky.night) * (sky.wet() && !dark ? 0.8f : 1f);
        for (int i = 0; i < n; i++) streak(CLOUDS[i][0], h * (0.38f + 0.17f * CLOUDS[i][1]), CLOUDS[i][2], CLOUDS[i][3], k, a, 20 + i * 5);
    }

    /** One cloud: flat patches of light, one beside the other. */
    private void streak(float x, float y, float len, float thick, int color, float a, int seed) {
        for (int i = 0; i < 7; i++) {
            float u = i / 6f - 0.5f;
            float rx = len * (0.2f + 0.14f * SkyPaint.spot(i, seed + 2)), ry = thick * (0.5f + 0.5f * SkyPaint.spot(i, seed + 3)) * (1f - Math.abs(u) * 0.9f);
            c.save();
            c.translate(x + u * len + (SkyPaint.spot(i, seed) - 0.5f) * len * 0.1f, y + (SkyPaint.spot(i, seed + 1) - 0.5f) * thick * 1.1f);
            c.scale(rx, ry);
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(0, 0, 1f, new int[]{DaySky.alpha(color, a * 0.55f), DaySky.alpha(color, a * 0.25f), DaySky.alpha(color, 0f)}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(-1, -1, 1, 1, p);
            c.restore();
        }
        p.setShader(null);
    }

    // ------------------------------------------------------------------ the land

    private static float noise(float x, int k) {
        int i = (int) Math.floor(x);
        float f = x - i, u = f * f * (3 - 2 * f);
        return (SkyPaint.spot(i + 50, k) * (1 - u) + SkyPaint.spot(i + 51, k) * u) * 2 - 1;
    }

    /** Rounded land. */
    private static float hill(float x, int k, float often) {
        float s = 0, a = 1, n = 0;
        for (int o = 0; o < 4; o++) {
            s += a * noise(x * often * (1 << o) + o * 7.3f, k * 31 + o);
            n += a;
            a *= 0.42f;
        }
        return s / n;
    }

    /** Land with peaks. */
    private static float peak(float x, int k, float often) {
        float s = 0, a = 1, n = 0;
        for (int o = 0; o < 5; o++) {
            float v = noise(x * often * (1 << o) + o * 3.7f, k * 31 + o);
            s += a * (o < 2 ? 1 - 2 * Math.abs(v) : v);
            n += a;
            a *= 0.42f;
        }
        return s / n;
    }

    /** A range that fades into the haze at its foot. */
    private void ridge(Line line, float base, float rise, int top, int foot, float fade, float warm) {
        path.reset();
        path.moveTo(0, h);
        float high = h;
        for (float x = 0; x <= W + 1.5f; x += 1.5f) {
            float y = base - rise * line.at(x / W);
            high = Math.min(high, y);
            path.lineTo(x, y);
        }
        path.lineTo(W + 2, h);
        path.close();
        p.setShader(down(high, high + fade, new int[]{tone(top, warm), tone(foot, warm)}, 0f, 1f));
        c.drawPath(path, p);
        p.setShader(null);
    }

    /** A range with fir trees on it, thicker in some places than in others. */
    private void wood(Line line, float base, float rise, int top, int foot, float fade, float tall, int seed) {
        path.reset();
        path.moveTo(0, h);
        float x = 0;
        for (int i = 0; x < W; i++) {
            float w = tall * (0.34f + 0.2f * SkyPaint.spot(i, seed)), m = x + w / 2, y = base - rise * line.at(m / W);
            float thick = 0.62f + 0.75f * noise(x / 34f, seed + 2);
            path.lineTo(x, base - rise * line.at(x / W));
            if (thick > 0.5f) {
                float t = tall * (0.45f + 0.75f * SkyPaint.spot(i, seed + 1)) * thick;
                for (int s = 0; s < 4; s++) {
                    path.lineTo(m - w * 0.5f * (1 - s / 4f), y - t * s / 4f);
                    path.lineTo(m - w * 0.275f * (1 - s / 4f), y - t * (s / 4f + 0.10f));
                }
                path.lineTo(m, y - t);
                for (int s = 3; s >= 0; s--) {
                    path.lineTo(m + w * 0.275f * (1 - s / 4f), y - t * (s / 4f + 0.10f));
                    path.lineTo(m + w * 0.5f * (1 - s / 4f), y - t * s / 4f);
                }
            }
            x += w * 0.8f;
        }
        path.lineTo(W + 2, base - rise * line.at(1f));
        path.lineTo(W + 2, h);
        path.close();
        p.setShader(down(base - rise - tall * 0.5f, base - rise + fade, new int[]{tone(top, 0.2f), tone(foot, 0.2f)}, 0f, 1f));
        c.drawPath(path, p);
        p.setShader(null);
    }

    /**
     * One dune with a crest: {@code d} is the height at the left, two curves (x and height of each point; the last x is the right edge), and
     * {@code s} how the edge of its shaded side runs down from the crest. Heights are parts of the screen's height.
     */
    private void dune(float[] d, int lightTop, int lightFoot, int shadeTop, int shadeFoot, float[] s) {
        float crest = h * d[6], right = W + 5;
        path.reset();
        path.moveTo(-5, h);
        path.lineTo(-5, h * d[0]);
        path.cubicTo(d[1], h * d[2], d[3], h * d[4], d[5], crest);
        path.cubicTo(d[7], h * d[8], d[9], h * d[10], right, h * d[11]);
        path.lineTo(right, h);
        path.close();
        p.setShader(down(crest - 10, h, new int[]{tone(lightTop, 0.3f), tone(lightFoot, 0.25f)}, 0f, 1f));
        c.drawPath(path, p);
        side.reset();
        side.moveTo(d[5], crest);
        side.cubicTo(d[7], h * d[8], d[9], h * d[10], right, h * d[11]);
        side.lineTo(right, h + 5);
        side.lineTo(s[0], h + 5);
        side.cubicTo(s[1], h * s[2], s[3], h * s[4], d[5], crest);
        side.close();
        p.setShader(down(crest, h, new int[]{tone(shadeTop, 0.1f), tone(shadeFoot, 0.1f)}, 0f, 1f));
        c.drawPath(side, p);
        p.setShader(null);
    }

    private void round(float x, float y, float r, int top, int foot) {
        p.setShader(down(y - r, y - r + 260, new int[]{tone(top, 0.2f), tone(foot, 0.15f)}, 0f, 1f));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }
}
