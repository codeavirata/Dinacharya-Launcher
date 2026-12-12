package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/**
 * The three pictures of Zen Space, drawn by hand and moving with the clock: a ring with its ticks and big numbers (timer), a glass with sand falling from
 * the top bulb to the bottom one (hourglass), and a candle that burns down with a flickering flame, drips of wax that set on its side and a puddle that
 * spreads on the ground ({@link CandleWax}) (candle). Each draws what is left of
 * {@code startMs..endMs} at the moment it is drawn, so it is right after any pause or restart; {@link #fixed} shows one moment instead (for the small
 * previews). The arithmetic is in {@link ZenRules}.
 */
final class ZenViews {
    private ZenViews() {
    }

    /** The colours of a picture's screen: the top and the bottom of the background, and the light of the picture. */
    static int top(int visual) {
        return visual == ZenRules.VIS_CANDLE ? 0xFF2B170A : visual == ZenRules.VIS_HOURGLASS ? 0xFF08292E : 0xFF0B1424;
    }

    static int bottom(int visual) {
        return visual == ZenRules.VIS_CANDLE ? 0xFF120A05 : visual == ZenRules.VIS_HOURGLASS ? 0xFF031417 : 0xFF050A14;
    }

    static int accent(int visual) {
        return visual == ZenRules.VIS_CANDLE ? 0xFFFFB454 : visual == ZenRules.VIS_HOURGLASS ? 0xFF5EEAD4 : 0xFF2DD4BF;
    }

    static View create(Context c, int visual) {
        switch (visual) {
            case ZenRules.VIS_HOURGLASS:
                return new Hourglass(c);
            case ZenRules.VIS_CANDLE:
                return new Candle(c);
            default:
                return new Timer(c);
        }
    }

    /** What every picture knows: the time it shows, and when to draw again. */
    abstract static class Base extends View {
        long startMs, endMs;
        /** 0 to 1 to show one moment only; below 0 to follow the clock. */
        float fixed = -1f;
        boolean animate = true;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final RectF rect = new RectF();

        Base(Context c) {
            super(c);
        }

        void setSpan(long start, long end) {
            startMs = start;
            endMs = end;
            invalidate();
        }

        /** Show this moment (0 to 1 of the time) and stand still: the previews. */
        void setFixed(float progress) {
            fixed = progress;
            animate = false;
            invalidate();
        }

        float progress() {
            return fixed >= 0f ? fixed : ZenRules.progress(startMs, endMs, System.currentTimeMillis());
        }

        /**
         * Sets a gradient to draw with. The paint's own colour still counts: its alpha multiplies whatever the shader paints, so a paint left at a
         * faint colour by the drawing before (a 6% white, a 35% highlight) made the sand, the candle and its drips nearly invisible. It is
         * made opaque here, every time, so a shader is always drawn as the shader says. Nothing in this file calls {@code setShader} with a
         * gradient any other way ({@code ZenPaintTest} looks).
         */
        void shader(Shader s) {
            p.setColor(0xFFFFFFFF);
            p.setShader(s);
        }

        float dp(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        int alpha(int color, float a) {
            return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, Math.round(a * 255f))) << 24);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            draw2(canvas, getWidth(), getHeight(), System.currentTimeMillis());
            if (animate && isShown()) postInvalidateOnAnimation();
        }

        abstract void draw2(Canvas canvas, int w, int h, long now);

        /** A soft glow: the same arc drawn several times, wider and fainter each time (no blur, so it also works with hardware drawing). */
        void glowArc(Canvas canvas, RectF oval, float from, float sweep, int color, float width, float strength) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 5; i >= 1; i--) {
                p.setStrokeWidth(width + dp(3.2f) * i);
                p.setColor(alpha(color, strength * 0.10f / i * 2f));
                canvas.drawArc(oval, from, sweep, false, p);
            }
            p.setStrokeWidth(width);
            p.setColor(color);
            canvas.drawArc(oval, from, sweep, false, p);
        }

        void dot(Canvas canvas, float x, float y, float r, int color) {
            p.setStyle(Paint.Style.FILL);
            shader(new RadialGradient(x, y, r * 3.2f, new int[]{alpha(color, 0.55f), alpha(color, 0f)}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, r * 3.2f, p);
            p.setShader(null);
            p.setColor(0xFFFFFFFF);
            canvas.drawCircle(x, y, r, p);
        }
    }

    // ------------------------------------------------------------------ the timer: a ring with ticks, and the time left in big numbers

    static final class Timer extends Base {
        /** Show the numbers inside the ring (off for a preview). */
        boolean numbers = true;

        Timer(Context c) {
            super(c);
        }

        @Override
        void draw2(Canvas canvas, int w, int h, long now) {
            float prog = progress();
            int accent = accent(ZenRules.VIS_TIMER);
            float cx = w / 2f, cy = h / 2f;
            float r = Math.min(w, h) / 2f - dp(numbers ? 16 : 4);
            // the ticks: those that stand for time to come are lit, those that passed are dim
            int ticks = 60;
            int lit = ZenRules.litTicks(prog, ticks);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            float outer = r;
            for (int i = 0; i < ticks; i++) {
                boolean big = i % 5 == 0;
                float len = dp(numbers ? (big ? 12 : 7) : (big ? 5 : 3));
                double a = Math.toRadians(-90 + i * 6.0);
                boolean on = i >= ticks - lit;
                p.setStrokeWidth(dp(numbers ? (big ? 2.4f : 1.6f) : 1f));
                p.setColor(on ? alpha(accent, big ? 0.95f : 0.6f) : alpha(0xFFFFFFFF, 0.14f));
                float x1 = (float) (cx + Math.cos(a) * outer), y1 = (float) (cy + Math.sin(a) * outer);
                float x2 = (float) (cx + Math.cos(a) * (outer - len)), y2 = (float) (cy + Math.sin(a) * (outer - len));
                canvas.drawLine(x1, y1, x2, y2, p);
            }
            // the ring: a faint track, and a glowing arc for the time that has gone, with a dot at its head
            float rr = r - dp(numbers ? 28 : 9);
            rect.set(cx - rr, cy - rr, cx + rr, cy + rr);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(numbers ? 5 : 2));
            p.setColor(alpha(0xFFFFFFFF, 0.10f));
            canvas.drawArc(rect, 0f, 360f, false, p);
            float sweep = 360f * prog;
            if (sweep > 0.5f) glowArc(canvas, rect, -90f, sweep, accent, dp(numbers ? 5 : 2), 1f);
            double ha = Math.toRadians(-90 + sweep);
            dot(canvas, (float) (cx + Math.cos(ha) * rr), (float) (cy + Math.sin(ha) * rr), dp(numbers ? 6 : 2.5f), accent);
            if (!numbers) return;
            long left = fixed >= 0f ? Math.round((1f - fixed) * Math.max(1L, endMs - startMs)) : ZenRules.remainingMs(endMs, now);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFFFFFFFF);
            p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            p.setFontFeatureSettings("tnum");
            p.setTextSize(rr * 0.40f);
            canvas.drawText(ZenRules.clock(left), cx, cy + rr * 0.10f, p);
            p.setFontFeatureSettings(null);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextSize(rr * 0.11f);
            p.setLetterSpacing(0.25f);
            p.setColor(alpha(0xFFFFFFFF, 0.55f));
            canvas.drawText(Tr.t("Remaining").toUpperCase(java.util.Locale.ROOT), cx, cy + rr * 0.36f, p);
            p.setLetterSpacing(0f);
        }
    }

    // ------------------------------------------------------------------ the hourglass: sand falls from the top bulb to the bottom one

    static final class Hourglass extends Base {
        Hourglass(Context c) {
            super(c);
        }

        /** One bulb, from its wide end ({@code y0}) to the neck ({@code y1}); the same shape upside down gives the other bulb. */
        private void bulb(Path out, float cx, float gw, float nw, float y0, float y1) {
            float h = y1 - y0;
            out.reset();
            out.moveTo(cx - gw, y0);
            out.lineTo(cx + gw, y0);
            out.cubicTo(cx + gw, y0 + h * 0.60f, cx + nw, y1 - h * 0.30f, cx + nw, y1);
            out.lineTo(cx - nw, y1);
            out.cubicTo(cx - nw, y1 - h * 0.30f, cx - gw, y0 + h * 0.60f, cx - gw, y0);
            out.close();
        }

        @Override
        void draw2(Canvas canvas, int w, int h, long now) {
            float prog = progress();
            int accent = accent(ZenRules.VIS_HOURGLASS);
            int sand = 0xFFEBD3A1;
            float cx = w / 2f;
            float gw = Math.min(w * 0.30f, h * 0.20f);
            float nw = gw * 0.07f;
            float yTop = h * 0.14f, yMid = h * 0.50f, yBot = h * 0.86f;
            float half = yMid - yTop;
            // a soft light behind the glass
            p.setStyle(Paint.Style.FILL);
            shader(new RadialGradient(cx, h * 0.5f, Math.max(w, h) * 0.55f, new int[]{alpha(accent, 0.20f), alpha(accent, 0f)}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, h * 0.5f, Math.max(w, h) * 0.55f, p);
            p.setShader(null);

            Path top = new Path();
            bulb(top, cx, gw, nw, yTop, yMid);
            Path bottom = new Path();
            bulb(bottom, cx, gw, nw, yBot, yMid);   // the same shape drawn from the bottom up

            // glass body: a faint fill
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF, 0.06f));
            canvas.drawPath(top, p);
            canvas.drawPath(bottom, p);

            // the sand in the top bulb: it sinks as the time goes, with a small dip in the middle while it runs
            float topFill = ZenRules.sandTop(prog);
            boolean stream = ZenRules.streaming(prog);
            if (topFill > 0.002f) {
                canvas.save();
                canvas.clipPath(top);
                float level = yMid - half * topFill;
                float dip = stream ? Math.min(half * 0.10f, half * topFill * 0.6f) : 0f;
                path.reset();
                path.moveTo(cx - gw - 2, level);
                path.quadTo(cx, level + dip * 2f, cx + gw + 2, level);
                path.lineTo(cx + gw + 2, yMid);
                path.lineTo(cx - gw - 2, yMid);
                path.close();
                shader(new LinearGradient(0, level, 0, yMid, sand, 0xFFC9A869, Shader.TileMode.CLAMP));
                canvas.drawPath(path, p);
                p.setShader(null);
                canvas.restore();
            }
            // the pile in the bottom bulb, with its peak under the neck
            float botFill = ZenRules.sandBottom(prog);
            float peakY = yBot;
            if (botFill > 0.002f) {
                canvas.save();
                canvas.clipPath(bottom);
                float level = yBot - half * botFill;
                float mound = stream ? Math.min(half * 0.16f, gw * 0.55f) : 0f;
                peakY = level - mound;
                path.reset();
                path.moveTo(cx - gw - 2, yBot);
                path.lineTo(cx - gw - 2, level);
                path.quadTo(cx - gw * 0.35f, level, cx, level - mound);
                path.quadTo(cx + gw * 0.35f, level, cx + gw + 2, level);
                path.lineTo(cx + gw + 2, yBot);
                path.close();
                shader(new LinearGradient(0, level - mound, 0, yBot, sand, 0xFFB89A5E, Shader.TileMode.CLAMP));
                canvas.drawPath(path, p);
                p.setShader(null);
                canvas.restore();
            }
            // the falling grains: a thin stream with grains that run down it, and a few that jump where it lands
            if (stream) {
                float from = yMid - dp(2);
                float to = Math.max(peakY, from + dp(8));
                float len = to - from;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(dp(2.2f));
                p.setColor(alpha(sand, 0.90f));
                canvas.drawLine(cx, from, cx, to, p);
                p.setStyle(Paint.Style.FILL);
                // grains running down the stream (they fall faster as they go), lighter and bigger so that they are seen
                int beads = 9;
                for (int i = 0; i < beads; i++) {
                    float t = ((now % 700L) / 700f + i / (float) beads) % 1f;
                    float fall = t * t * 0.6f + t * 0.4f;
                    p.setColor(alpha(0xFFFFF4D8, 0.95f - 0.25f * t));
                    canvas.drawCircle(cx + (float) Math.sin(i * 1.9 + t * 4.0) * dp(0.9f), from + len * fall, dp(1.7f), p);
                }
                // grains that jump from the top of the pile and fall back
                for (int i = 0; i < 5; i++) {
                    float t = ((now + i * 230L) % 1150L) / 1150f;
                    float side = (i % 2 == 0 ? -1f : 1f) * (0.4f + 0.18f * i);
                    float hop = 4f * t * (1f - t);
                    p.setColor(alpha(sand, 0.9f * (1f - t)));
                    canvas.drawCircle(cx + side * t * gw * 0.35f, to - hop * dp(9f), dp(1.3f), p);
                }
                // the sand at the top draws in toward the neck: a faint ripple that turns
                if (topFill > 0.02f) {
                    float level = yMid - half * topFill;
                    float dip = Math.min(half * 0.10f, half * topFill * 0.6f);
                    float shift = (float) Math.sin(now / 420.0) * gw * 0.10f;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1.2f));
                    p.setColor(alpha(0xFFFFF4D8, 0.35f));
                    canvas.save();
                    canvas.clipPath(top);
                    path.reset();
                    path.moveTo(cx - gw * 0.8f + shift, level + dip * 0.4f);
                    path.quadTo(cx, level + dip * 1.8f, cx + gw * 0.8f + shift, level + dip * 0.4f);
                    canvas.drawPath(path, p);
                    canvas.restore();
                }
            }
            // the glass: an outline, a bright edge on the left, and the two caps
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2f));
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(alpha(0xFFFFFFFF, 0.55f));
            canvas.drawPath(top, p);
            canvas.drawPath(bottom, p);
            p.setStrokeWidth(dp(1.4f));
            p.setColor(alpha(0xFFFFFFFF, 0.22f));
            canvas.drawLine(cx - gw * 0.70f, yTop + half * 0.12f, cx - gw * 0.55f, yTop + half * 0.50f, p);
            canvas.drawLine(cx - gw * 0.55f, yBot - half * 0.50f, cx - gw * 0.70f, yBot - half * 0.12f, p);
            p.setStyle(Paint.Style.FILL);
            float capH = dp(11), capW = gw * 1.22f;
            p.setColor(alpha(accent, 0.55f));
            rect.set(cx - capW, yTop - capH, cx + capW, yTop);
            canvas.drawRoundRect(rect, dp(5), dp(5), p);
            rect.set(cx - capW, yBot, cx + capW, yBot + capH);
            canvas.drawRoundRect(rect, dp(5), dp(5), p);
        }
    }

    // ------------------------------------------------------------------ the candle: a ring around it, wax that burns down, a flame that flickers

    static final class Candle extends Base {
        private final float[] px = new float[CandleWax.LOBES];
        private final float[] py = new float[CandleWax.LOBES];

        Candle(Context c) {
            super(c);
        }

        /** A disc seen from a little above (an ellipse {@code flat} as tall as wide) with a round gradient from its middle to its edge. */
        private void radialDisc(Canvas canvas, float x, float y, float r, float flat, int[] colors, float[] stops) {
            canvas.save();
            canvas.translate(x, y);
            canvas.scale(1f, flat);
            p.setStyle(Paint.Style.FILL);
            shader(new RadialGradient(0f, 0f, r, colors, stops, Shader.TileMode.CLAMP));
            canvas.drawCircle(0f, 0f, r, p);
            p.setShader(null);
            canvas.restore();
        }

        /** The outline of the puddle: a closed smooth curve through its bumps, moved down by {@code dy}. */
        private void puddlePath(float dy) {
            int n = CandleWax.LOBES;
            path.reset();
            path.moveTo((px[n - 1] + px[0]) / 2f, (py[n - 1] + py[0]) / 2f + dy);
            for (int k = 0; k < n; k++) {
                int k2 = (k + 1) % n;
                path.quadTo(px[k], py[k] + dy, (px[k] + px[k2]) / 2f, (py[k] + py[k2]) / 2f + dy);
            }
            path.close();
        }

        @Override
        void draw2(Canvas canvas, int w, int h, long now) {
            float prog = progress();
            int amber = accent(ZenRules.VIS_CANDLE);
            float cx = w / 2f, cy = h / 2f;
            float rr = Math.min(w, h) / 2f - dp(10);
            boolean burning = prog < 1f;
            float flick = burning ? ZenRules.flame(now) : 0f;
            float flat = (float) CandleWax.FLAT;

            // the glow of the flame on the room
            if (burning) {
                float gr = rr * 1.0f;
                float gy = cy + rr * 0.05f;
                p.setStyle(Paint.Style.FILL);
                shader(new RadialGradient(cx, gy, gr, new int[]{alpha(0xFFFF9A3C, 0.30f * flick), alpha(0xFFFF7A1C, 0.10f), 0x00000000},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, gy, gr, p);
                p.setShader(null);
            }
            // the ring and its dot
            rect.set(cx - rr, cy - rr, cx + rr, cy + rr);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(3));
            p.setColor(alpha(0xFFFFFFFF, 0.10f));
            canvas.drawArc(rect, 0f, 360f, false, p);
            float sweep = 360f * prog;
            if (sweep > 0.5f) glowArc(canvas, rect, -90f, sweep, amber, dp(3), 1f);
            double ha = Math.toRadians(-90 + sweep);
            dot(canvas, (float) (cx + Math.cos(ha) * rr), (float) (cy + Math.sin(ha) * rr), dp(5), amber);

            float baseY = cy + rr * 0.62f;
            float cw = rr * 0.30f;
            float full = rr * 0.95f;
            float ch = Math.max(dp(10), full * (float) CandleWax.candle(prog));
            float topY = baseY - ch;
            float bodyL = cx - cw / 2f, bodyR = cx + cw / 2f;
            float lean = ZenRules.sway(now) * cw * 0.10f;

            // the ground: dark, with the warm light of the flame on it
            float gRx = rr * 0.82f, gFlat = 0.244f;
            radialDisc(canvas, cx, baseY + dp(1), gRx, gFlat, new int[]{0xFF3D2614, alpha(0xFF28180C, 0.7f), 0x00120A05}, new float[]{0f, 0.55f, 1f});
            if (burning) radialDisc(canvas, cx, baseY + dp(1), gRx, gFlat, new int[]{alpha(0xFFFFB050, 0.30f * flick), alpha(0xFFFFAA3C, 0f)}, null);

            // the puddle of wax on the ground: it spreads as the candle burns, with an outline that is not quite round
            float prx = (float) CandleWax.puddle(prog) * cw;
            float pry = prx * flat;
            for (int k = 0; k < CandleWax.LOBES; k++) {
                double ang = 2.0 * Math.PI * k / CandleWax.LOBES;
                float e = (float) CandleWax.edge(k, prog);
                px[k] = cx + (float) Math.cos(ang) * prx * e;
                py[k] = baseY + dp(1) + (float) Math.sin(ang) * pry * e;
            }
            p.setStyle(Paint.Style.FILL);
            puddlePath(dp(2.5f));   // its thickness: the same shape a little lower, darker
            p.setColor(0xFF8F6E35);
            canvas.drawPath(path, p);
            puddlePath(0f);
            shader(new RadialGradient(cx - prx * 0.15f, baseY - pry * 0.2f, prx, new int[]{0xFFFFF0C8, 0xFFF3D391, 0xFFB8903F}, new float[]{0f, 0.6f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawPath(path, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(alpha(0xFF8A6A33, 0.5f));
            canvas.drawPath(path, p);
            if (burning) radialDisc(canvas, cx, baseY, prx * 0.9f, flat, new int[]{alpha(0xFFFFB347, 0.40f * flick), alpha(0xFFFFB347, 0f)}, null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF, 0.35f * (float) CandleWax.shine(prog)));
            rect.set(cx - prx * 0.67f, baseY - pry * 0.42f, cx - prx * 0.23f, baseY - pry * 0.14f);
            canvas.drawOval(rect, p);

            // where the candle stands in the wax, a soft dark ring
            radialDisc(canvas, cx, baseY + dp(1), cw * 0.85f, 0.24f, new int[]{alpha(0xFF462810, 0.55f), alpha(0xFF462810, 0f)}, new float[]{0.35f, 1f});

            // the candle: round, lit from the front, and warmer near the flame
            p.setStyle(Paint.Style.FILL);
            shader(new LinearGradient(bodyL, 0, bodyR, 0, new int[]{0xFFBFA57A, 0xFFF4E3BE, 0xFFFFF5DC, 0xFFE3CB9C, 0xFF9E845B},
                    new float[]{0f, 0.18f, 0.42f, 0.78f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(bodyL, topY, bodyR, baseY, p);
            shader(new LinearGradient(0, topY, 0, baseY, 0x00000000, alpha(0xFF281405, 0.28f), Shader.TileMode.CLAMP));
            canvas.drawRect(bodyL, topY, bodyR, baseY, p);
            if (burning) {
                float lit = Math.min(ch, full * 0.5f);
                shader(new LinearGradient(0, topY, 0, topY + lit, alpha(0xFFFFC060, 0.45f * flick), alpha(0xFFFFC060, 0f), Shader.TileMode.CLAMP));
                canvas.drawRect(bodyL, topY, bodyR, topY + lit, p);
            }
            p.setShader(null);

            // the drips that ran down its side: they set where they stopped, and the top burns down past them
            int running = CandleWax.running(prog);
            for (int i = 0; i < CandleWax.DRIPS; i++) {
                if (!CandleWax.visible(i, prog)) continue;
                float yT = Math.max(topY, baseY - (float) CandleWax.top(i, prog) * full);
                float yB = baseY - (float) CandleWax.bottom(i, prog) * full;
                float xC = cx + (float) CandleWax.x(i) * cw / 2f * 0.84f;
                float wd = (float) CandleWax.width(i) * cw;
                boolean ground = CandleWax.onGround(i, prog);
                float yEnd = ground ? baseY : yB;
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFF3C230A, 0.22f));   // a shadow on the candle
                rect.set(xC - wd / 2f + dp(1.2f), yT, xC + wd / 2f + dp(1.2f), yEnd);
                canvas.drawRoundRect(rect, wd / 2f, wd / 2f, p);
                if (!ground) canvas.drawCircle(xC + dp(1), yB + wd * 0.25f, wd * 0.72f, p);
                shader(new LinearGradient(xC - wd / 2f, 0, xC + wd / 2f, 0, new int[]{0xFFE9D7AE, 0xFFFFF7E0, 0xFFDCC593},
                        new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
                rect.set(xC - wd / 2f, yT - dp(1), xC + wd / 2f, yEnd);
                canvas.drawRoundRect(rect, wd / 2f, wd / 2f, p);
                if (!ground) {
                    float br = wd * (0.72f + (i == running ? 0.10f * (float) Math.sin(now / 260.0) : 0f));
                    canvas.drawCircle(xC, yB + wd * 0.25f, br, p);
                    p.setShader(null);
                    p.setColor(alpha(0xFFFFFFFF, 0.55f));
                    canvas.drawCircle(xC - br * 0.3f, yB + wd * 0.25f - br * 0.3f, br * 0.28f, p);
                }
                p.setShader(null);
                p.setColor(alpha(0xFFFFFFFF, 0.35f));
                canvas.drawRect(xC - wd * 0.28f, yT + dp(2), xC - wd * 0.28f + Math.max(1f, wd * 0.14f), Math.max(yT + dp(2), yEnd - dp(2)), p);
            }

            // the wax pooled around the foot of the candle
            canvas.save();
            canvas.translate(cx, baseY);
            canvas.scale(1f, 0.26f);
            p.setStyle(Paint.Style.FILL);
            shader(new RadialGradient(0f, 0f, cw * 0.62f, 0xFFFFF0C8, 0xFFE8C98A, Shader.TileMode.CLAMP));
            rect.set(-cw * 0.62f, -cw * 0.62f, cw * 0.62f, cw * 0.62f);
            canvas.drawArc(rect, 0f, 180f, true, p);
            p.setShader(null);
            canvas.restore();

            // the top: a rim, and the melted wax inside it, bright near the flame, around the wick
            float rx = cw / 2f, ry = cw * 0.13f;
            canvas.save();
            canvas.translate(cx, topY);
            canvas.scale(1f, ry / rx);
            p.setStyle(Paint.Style.FILL);
            shader(new LinearGradient(-rx, 0, rx, 0, new int[]{0xFFE6CF9F, 0xFFFFF4D6, 0xFFD8BE8A}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(0f, 0f, rx, p);
            float hot = burning ? flick : 0.9f;
            shader(new RadialGradient(0f, 0f, rx * 0.82f, new int[]{alpha(0xFFFFF3C0, 0.98f), alpha(0xFFFFD98A, 0.95f * Math.min(1f, hot)), 0xFFF2C46B},
                    new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(0f, 0f, rx * 0.82f, p);
            p.setShader(null);
            p.setColor(alpha(0xFF3C2410, 0.65f));
            canvas.drawCircle(0f, 0f, rx * 0.10f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.2f) * 0.5f * rx / ry);
            p.setColor(alpha(0xFF967846, 0.45f));
            rect.set(-rx, -rx, rx, rx);
            canvas.drawArc(rect, 0f, 180f, false, p);
            canvas.restore();
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF, 0.55f));
            rect.set(cx - rx * 0.53f, topY - ry * 0.08f, cx - rx * 0.17f, topY + ry * 0.28f);
            canvas.drawOval(rect, p);

            // the wick, bent a little
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFF241610);
            path.reset();
            path.moveTo(cx, topY);
            path.quadTo(cx + lean * 0.15f, topY - cw * 0.2f, cx + lean * 0.25f, topY - cw * 0.40f);
            canvas.drawPath(path, p);

            if (burning) {
                // the flame leans a little, and its size never stays the same
                float fh = cw * 1.45f * flick;
                float fw = cw * 0.40f * (2f - flick);
                float baseFy = topY - cw * 0.36f;
                flame(canvas, cx, baseFy, fw, fh, lean, alpha(0xFFFF8A2A, 0.95f), alpha(0xFFFFB347, 0.95f));
                flame(canvas, cx, baseFy, fw * 0.55f, fh * 0.62f, lean * 0.6f, alpha(0xFFFFE08A, 0.98f), alpha(0xFFFFF6D0, 0.98f));
                radialDisc(canvas, cx + lean * 0.05f, baseFy - fh * 0.06f, fw * 0.7f, 0.7f, new int[]{alpha(0xFF5A8CFF, 0.85f), alpha(0xFF5A8CFF, 0f)}, null);
                // a few sparks rising
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) {
                    float t = ((now + i * 1100L) % 3300L) / 3300f;
                    float sx = cx + (float) Math.sin(i * 2.1 + t * 5.0) * cw * 0.4f + lean;
                    float sy = baseFy - fh * 0.5f - t * rr * 0.5f;
                    p.setColor(alpha(0xFFFFC66B, (1f - t) * 0.7f));
                    canvas.drawCircle(sx, sy, dp(1.2f) * (1f - t * 0.5f), p);
                }
            }

            // a drop that falls from the newest drip into the puddle, and the ripple it makes
            int nw = CandleWax.newest(prog);
            if (nw >= 0 && animate) {
                float xC = cx + (float) CandleWax.x(nw) * cw / 2f * 0.84f;
                float yTip = baseY - (float) CandleWax.bottom(nw, prog) * full + (float) CandleWax.width(nw) * cw * 0.25f;
                float landY = baseY + pry * 0.55f;
                double f = CandleWax.dropFall(now);
                if (f >= 0) {
                    float y = yTip + (landY - yTip) * (float) f;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFFFEBC4);
                    canvas.drawCircle(xC, y, dp(2.2f), p);
                    path.reset();
                    path.moveTo(xC - dp(1.6f), y - dp(0.5f));
                    path.lineTo(xC, y - dp(5));
                    path.lineTo(xC + dp(1.6f), y - dp(0.5f));
                    path.close();
                    canvas.drawPath(path, p);
                }
                double rp = CandleWax.ripple(now);
                if (rp >= 0) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1.2f));
                    for (int q = 0; q < 2; q++) {
                        float t = (float) rp - q * 0.25f;
                        if (t <= 0f) continue;
                        p.setColor(alpha(0xFFFFF0C8, (1f - t) * 0.55f));
                        float rw = t * cw * 0.8f;
                        rect.set(xC - rw, landY - rw * flat, xC + rw, landY + rw * flat);
                        canvas.drawOval(rect, p);
                    }
                }
            }
        }

        /** A drop-shaped flame, pointed at the top, with its tip leaning {@code lean} to the side. */
        private void flame(Canvas canvas, float cx, float baseY, float halfW, float height, float lean, int outer, int inner) {
            path.reset();
            path.moveTo(cx, baseY);
            path.cubicTo(cx - halfW * 1.6f, baseY - height * 0.15f, cx - halfW * 1.0f + lean * 0.3f, baseY - height * 0.62f, cx + lean, baseY - height);
            path.cubicTo(cx + halfW * 1.0f + lean * 0.3f, baseY - height * 0.62f, cx + halfW * 1.6f, baseY - height * 0.15f, cx, baseY);
            path.close();
            p.setStyle(Paint.Style.FILL);
            shader(new LinearGradient(0, baseY - height, 0, baseY, outer, inner, Shader.TileMode.CLAMP));
            canvas.drawPath(path, p);
            p.setShader(null);
        }
    }

    /** Dims a colour toward black by {@code f} (0 keeps it): for the buttons of a screen. */
    static int shade(int color, float f) {
        int a = Color.alpha(color);
        return Color.argb(a, Math.round(Color.red(color) * (1f - f)), Math.round(Color.green(color) * (1f - f)), Math.round(Color.blue(color) * (1f - f)));
    }
}
