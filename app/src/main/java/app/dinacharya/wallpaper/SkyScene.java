package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Draws the two scenes that sit behind the schedule: the sky and hills of Day sky, and the mountains, forest and lake of Scenic. The colours
 * and the sun's place come from {@link DaySky}. Everything is drawn in the units of the design (a screen {@link DaySky#W} wide); the caller
 * scales the canvas to the real screen. Nothing is blurred, so it draws the same on every phone and on a software or a hardware canvas.
 */
final class SkyScene {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path trees = new Path();
    private final RectF rect = new RectF();

    private static final float W = DaySky.W;

    // ------------------------------------------------------------------ Day sky

    /**
     * The sky band above the sheet, with the sun, the stars of the evening and two hills, and then the sheet itself. {@code dy} moves the
     * hills and the sheet down (or up) when the person gave the top of the screen more or less room. {@code h} is the screen's height.
     */
    void day(Canvas c, int look, float tod, float dy, DaySky.Panel panel, float h) {
        day(c, look, tod, dy, panel, h, null);
    }

    private final SkyPaint sky = new SkyPaint();

    /** A colour of the land in the light of {@code n} (as it is when nothing follows the sky). */
    private static int lit(int color, SkyNow n) {
        return n == null ? color : SkyTones.dayLand(color, n);
    }

    /** The weather and the moon over Day sky or Scenic, between {@code y0} and {@code y1}, falling on to {@code foot}. */
    private void over(Canvas c, int[] s, SkyNow n, float moonTop, float y0, float y1, float foot) {
        // the moon keeps to the space right of the clock and above the date
        if (!n.up) sky.moon(c, 172f + 150f * n.moon, moonTop + 60f - 20f * (float) Math.sin(Math.PI * n.moon), 13f, (0.25f + 0.75f * n.night) * n.through());
        int cloud = n.wet() ? DaySky.mix(s[1], 0xFF55636F, 0.35f) : DaySky.mix(s[1], 0xFFFFFFFF, 0.6f * (1f - 0.8f * n.night));
        int fall = n.weather == SkyNow.SNOW ? DaySky.alpha(0xFFFFFFFF, 0.8f) : DaySky.alpha(DaySky.mix(0xFF4F6678, 0xFFB9CBD8, n.night), 0.38f);
        sky.weather(c, n, DaySky.alpha(cloud, 0.5f), fall, y0, y1, foot, SkyPaint.WIDE);
    }

    /** Day sky, under the sky of this minute when {@code n} is given. */
    void day(Canvas c, int look, float tod, float dy, DaySky.Panel panel, float h, SkyNow n) {
        int[] s = n == null ? DaySky.sky(look, tod) : SkyTones.daySky(look, n);
        if (n != null) tod = n.tod();
        c.drawColor(panel.sheet);

        float band = 190f + dy;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, band, new int[]{s[0], s[1], s[2]}, new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, band, p);
        p.setShader(null);

        if (n == null) stars(c, tod, 1f);
        else sky.stars(c, 10f, 130f + dy, 16, n.night * n.through());

        float sx = DaySky.sunX(tod);
        float sy = DaySky.sunY(tod) + dy;
        int disc = DaySky.disc(tod);
        if (n == null || n.up) {
            float seen = n == null ? 1f : n.through();
            p.setColor(DaySky.alpha(disc, 0.08f * seen));
            c.drawCircle(sx, sy, 31f, p);
            p.setColor(DaySky.alpha(disc, 0.22f * seen));
            c.drawCircle(sx, sy, 22f, p);
            p.setColor(DaySky.alpha(disc, seen));
            c.drawCircle(sx, sy, 15f, p);
        }
        if (n != null) over(c, s, n, dy, 34f, 130f + Math.max(0f, dy), 160f + dy);
        p.setStyle(Paint.Style.FILL);

        // two hills: the far one lighter and hazy, the near one deep
        path.reset();
        path.moveTo(0, 160 + dy);
        path.cubicTo(70, 136 + dy, 140, 170 + dy, 220, 152 + dy);
        path.cubicTo(300, 134 + dy, 340, 134 + dy, 390, 156 + dy);
        path.lineTo(390, 190 + dy);
        path.lineTo(0, 190 + dy);
        path.close();
        p.setColor(lit(DaySky.farHill(look, tod), n));
        c.drawPath(path, p);
        path.reset();
        path.moveTo(0, 176 + dy);
        path.cubicTo(90, 160 + dy, 170, 184 + dy, 260, 172 + dy);
        path.cubicTo(350, 160 + dy, 350, 166 + dy, 390, 176 + dy);
        path.lineTo(390, 190 + dy);
        path.lineTo(0, 190 + dy);
        path.close();
        p.setColor(lit(DaySky.nearHill(look), n));
        c.drawPath(path, p);

        // the sheet: rounded at the top, with a soft shadow on the hills
        float top = 174f + dy;
        p.setShader(new LinearGradient(0, top - 14, 0, top + 2, 0x00000000,
                DaySky.alpha(panel.dark ? 0xFF000000 : 0xFF0A283C, panel.dark ? 0.22f : 0.14f), Shader.TileMode.CLAMP));
        c.drawRect(0, top - 14, W, top + 2, p);
        p.setShader(null);
        path.reset();
        rect.set(0, top, W, h + 40);
        path.addRoundRect(rect, new float[]{22, 22, 22, 22, 0, 0, 0, 0}, Path.Direction.CW);
        p.setColor(panel.sheet);
        c.drawPath(path, p);
    }

    private void stars(Canvas c, float tod, float scale) {
        float a = DaySky.stars(tod) * scale;
        if (a <= 0f) return;
        p.setStyle(Paint.Style.FILL);
        star(c, 318, 26, 1.3f, 0xFFFFFFFF, a);
        star(c, 352, 70, 1.0f, 0xFFFFFFFF, a);
        star(c, 258, 18, 1.0f, 0xFFFFF1D6, a);
        star(c, 26, 52, 1.1f, 0xFFFFFFFF, a);
        star(c, 206, 34, 0.9f, 0xFFFFFFFF, a);
        star(c, 374, 20, 1.1f, 0xFFDDEBFF, a);
        star(c, 120, 22, 1.0f, 0xFFFFFFFF, a);
    }

    private void star(Canvas c, float x, float y, float r, int color, float a) {
        p.setColor(DaySky.alpha(color, a));
        c.drawCircle(x, y, r, p);
    }

    // ------------------------------------------------------------------ Scenic

    /**
     * The whole of Scenic's scene, from the sky down to the pines at the bottom of a screen {@code h} tall. {@code dy} moves the sun, the
     * mountains and the lake down (or up) with the header when the person gave the top of the screen more or less room, so the header
     * never ends up over the mountains; the pines stay at the bottom.
     */
    void scenic(Canvas c, int look, float tod, float h, float dy) {
        scenic(c, look, tod, h, dy, null);
    }

    /** Scenic, under the sky of this minute when {@code n} is given. */
    void scenic(Canvas c, int look, float tod, float h, float dy, SkyNow n) {
        DaySky.Look l = DaySky.look(look);
        int[] s = n == null ? DaySky.sky(look, tod) : SkyTones.daySky(look, n);
        if (n != null) tod = n.tod();
        final float seen = n == null ? 1f : n.up ? n.through() : 0f;
        int top = s[0], mid = s[1], hor = s[2], sun = s[3];
        float sx = DaySky.sunX(tod);
        float sy = DaySky.sunY(tod);
        float low = DaySky.low(tod);
        float glowA = (0.55f + 0.3f * low) * seen;
        float litA = (0.42f + 0.3f * low) * seen;
        float litB = litA * 0.6f;

        // the sky: colour at the top, the horizon's colour from a fifth of the way down
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{top, mid, hor, hor}, new float[]{0f, 0.12f, 0.22f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, h, p);
        p.setShader(null);

        // the stars of the evening stay up at the top
        if (n == null) stars(c, tod, 1f);
        else sky.stars(c, 10f, 150f, 24, n.night * n.through());

        // from here the scene moves with the header; what it stands on (the lake and the pines) is as far down as the screen is
        c.save();
        c.translate(0, dy);
        h -= dy;

        // the sun's glow and the sun
        p.setShader(new RadialGradient(sx, sy, 252f, new int[]{DaySky.alpha(sun, glowA), DaySky.alpha(sun, glowA * 0.4f), DaySky.alpha(sun, 0f)},
                new float[]{0f, 0.452f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, -200, W, 520, p);
        p.setShader(null);
        int disc = DaySky.discC(tod);
        int edge = DaySky.discEdgeC(tod);
        if (seen > 0f) {
            p.setColor(DaySky.alpha(sun, 0.4f * seen));
            c.drawCircle(sx, sy, 50f, p);
            p.setColor(DaySky.alpha(disc, 0.7f * seen));
            c.drawCircle(sx, sy, 27f, p);
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(sx, sy, 15f, new int[]{DaySky.alpha(0xFFFFFFFF, seen), DaySky.alpha(disc, seen), DaySky.alpha(edge, seen)},
                    new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(sx, sy, 15f, p);
            p.setShader(null);
        }

        // a few thin clouds, lit from the sun
        int lit = DaySky.alpha(DaySky.mix(sun, 0xFFFFFFFF, 0.5f), n == null ? 0.7f : 0.7f - 0.55f * n.night);
        int under = DaySky.alpha(DaySky.mix(hor, 0xFFFF9A7A, 0.5f), 0.5f);
        cloud(c, 90, 46, 72, 7, lit, 1f);
        cloud(c, 104, 52, 56, 5, under, 1f);
        cloud(c, 300, 98, 64, 6, lit, 1f);
        cloud(c, 312, 103, 46, 4, under, 1f);
        cloud(c, 200, 22, 86, 5, lit, 1f);
        cloud(c, 40, 104, 60, 6, lit, 0.8f);
        cloud(c, 170, 76, 76, 6, lit, 0.8f);
        cloud(c, 182, 81, 54, 4, under, 0.8f);

        // the far mountains, with snow, then the sun's light on them
        if (n != null) over(c, s, n, 0f, 34f, 118f, 300f);
        p.setStyle(Paint.Style.FILL);
        int far = lit(DaySky.farMountain(look, tod), n);
        shape("M0 176 L24 160 L50 174 L80 150 L100 138 L122 120 L146 142 L172 134 L200 156 L238 140 L262 128 L276 110 L300 134 L318 152 L338 172 L366 156 L390 168 L390 360 L0 360Z");
        p.setColor(far);
        c.drawPath(path, p);
        p.setShader(new RadialGradient(sx, sy, 240f, DaySky.alpha(sun, litA), DaySky.alpha(sun, 0f), Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        int snow = DaySky.mix(sun, 0xFFFFFFFF, 0.5f);
        // the snow on the peaks stands behind the date: in the dark it is as dim as the night, so the white words read on it
        if (n != null) snow = DaySky.mix(snow, 0xFF3E4C68, n.night);
        snow = DaySky.alpha(snow, 0.92f);
        p.setColor(snow);
        shape("M122 120 L110 137 L117 133 L122 141 L128 133 L135 137Z M276 110 L263 128 L270 124 L276 133 L283 124 L290 128Z M100 138 L94 148 L98 145 L100 150 L104 145 L108 148Z");
        c.drawPath(path, p);

        // a band of mist between the ranges
        p.setShader(new LinearGradient(0, 176, 0, 226, new int[]{0x00FFFFFF, DaySky.alpha(DaySky.mix(hor, 0xFFFFFFFF, 0.4f), 0.6f), 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 176, W, 226, p);
        p.setShader(null);

        // the nearer mountains and the forest
        shape("M0 215 L40 190 L92 222 L150 196 L200 228 L252 200 L310 226 L360 196 L390 210 L390 360 L0 360Z");
        p.setColor(lit(DaySky.midMountain(look, tod), n));
        c.drawPath(path, p);
        p.setShader(new RadialGradient(sx, sy, 260f, DaySky.alpha(sun, litB), DaySky.alpha(sun, 0f), Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        path.reset();
        path.moveTo(0, 262);
        path.cubicTo(70, 244, 130, 276, 200, 258);
        path.cubicTo(270, 240, 330, 248, 390, 270);
        path.lineTo(390, 360);
        path.lineTo(0, 360);
        path.close();
        int forest = lit(DaySky.forest(look), n);
        p.setColor(forest);
        c.drawPath(path, p);

        // the lake, the forest's reflection along its shore, the sun's glints on it and a few ripples
        p.setShader(new LinearGradient(0, 318, 0, h, lit(DaySky.lakeTop(look, tod), n), lit(DaySky.lakeBottom(look, tod), n), Shader.TileMode.CLAMP));
        c.drawRect(0, 318, W, h, p);
        p.setShader(new LinearGradient(0, 318, 0, 438, DaySky.alpha(forest, 0.55f), DaySky.alpha(forest, 0f), Shader.TileMode.CLAMP));
        c.drawRect(0, 318, W, 438, p);
        p.setShader(null);
        for (int k = 0; k < 9; k++) {
            float w = 10f + k * 5.5f;
            float gy = h - 60f + k * 6.5f;
            float gx = sx - w / 2f + ((k % 2) != 0 ? 5f : -4f);
            p.setColor(DaySky.alpha(sun, (n == null ? 0.85f : 0.25f + 0.6f * n.through()) * (1f - k * 0.07f)));
            rect.set(gx, gy, gx + w, gy + 2.5f);
            c.drawRoundRect(rect, 2f, 2f, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(DaySky.alpha(0xFFFFFFFF, 0.6f * 0.6f));
        float ry = h - 70f;
        ripple(c, 70, ry + 10, 46);
        ripple(c, 150, ry + 18, 70);
        ripple(c, 262, ry + 8, 52);
        ripple(c, 96, ry + 30, 60);
        ripple(c, 200, ry + 36, 44);
        ripple(c, 290, ry + 28, 70);
        ripple(c, 40, ry + 48, 50);
        ripple(c, 170, ry + 52, 80);
        p.setStyle(Paint.Style.FILL);

        // the pines at the bottom corners, and the bank they stand on
        float py = h - 90f;
        int pine = lit(DaySky.pine(look), n);
        p.setColor(pine);
        path.reset();
        path.moveTo(0, py + 72);
        path.cubicTo(90, py + 58, 140, py + 80, 200, py + 72);
        path.cubicTo(260, py + 64, 330, py + 58, 390, py + 74);
        path.lineTo(390, py + 90);
        path.lineTo(0, py + 90);
        path.close();
        c.drawPath(path, p);
        trees.reset();
        tree(py, "M16 18 L24 46 L8 46Z M16 32 L27 64 L5 64Z M16 46 L30 96 L2 96Z");
        tree(py, "M40 38 L46 58 L34 58Z M40 48 L49 74 L31 74Z M40 58 L52 96 L28 96Z");
        tree(py, "M60 56 L64 70 L56 70Z M60 62 L67 82 L53 82Z M60 70 L70 96 L50 96Z");
        tree(py, "M374 18 L382 46 L366 46Z M374 32 L385 64 L363 64Z M374 46 L388 96 L360 96Z");
        tree(py, "M350 38 L356 58 L344 58Z M350 48 L359 74 L341 74Z M350 58 L362 96 L338 96Z");
        tree(py, "M330 56 L334 70 L326 70Z M330 62 L337 82 L323 82Z M330 70 L340 96 L320 96Z");
        c.drawPath(trees, p);
        c.restore();
    }

    /** A thin cloud: an ellipse that is solid in the middle and fades to nothing at its edge (the soft look of a blur, without one). */
    private void cloud(Canvas c, float cx, float cy, float rx, float ry, int color, float strength) {
        int solid = DaySky.alpha(color, ((color >>> 24) / 255f) * strength);
        c.save();
        c.translate(cx, cy);
        c.scale(1f, ry / rx);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(0, 0, rx * 1.15f, new int[]{solid, DaySky.alpha(solid, ((solid >>> 24) / 255f) * 0.6f), DaySky.alpha(solid, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, rx * 1.15f, p);
        p.setShader(null);
        c.restore();
    }

    private void ripple(Canvas c, float x, float y, float len) {
        c.drawLine(x, y, x + len, y, p);
    }

    /** Builds the straight-edged shape described by "M x y L x y ... Z" (more than one may follow each other) into {@code path}. */
    private Path shape(String d) {
        path.reset();
        addPoly(path, d, 0f);
        return path;
    }

    private void tree(float py, String d) {
        addPoly(trees, d, py);
    }

    private static void addPoly(Path out, String d, float dy) {
        String[] t = d.trim().split("[\\s]+");
        int i = 0;
        while (i < t.length) {
            String s = t[i];
            char cmd = s.charAt(0);
            if (cmd == 'M' || cmd == 'L') {
                // "M0" or "M" followed by a number, and a y that may carry the "Z" of the shape's end
                String xs = s.length() > 1 ? s.substring(1) : t[++i];
                String ys = t[++i];
                boolean close = ys.endsWith("Z");
                if (close) ys = ys.substring(0, ys.length() - 1);
                float x = Float.parseFloat(xs);
                float y = Float.parseFloat(ys) + dy;
                if (cmd == 'M') out.moveTo(x, y);
                else out.lineTo(x, y);
                if (close) out.close();
            }
            i++;
        }
    }
}
