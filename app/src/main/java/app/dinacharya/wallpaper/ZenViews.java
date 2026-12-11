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
 * the top bulb to the bottom one (hourglass), and a candle that burns down with a flickering flame (candle). Each draws what is left of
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
            p.setShader(new RadialGradient(x, y, r * 3.2f, new int[]{alpha(color, 0.55f), alpha(color, 0f)}, null, Shader.TileMode.CLAMP));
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
            p.setShader(new RadialGradient(cx, h * 0.5f, Math.max(w, h) * 0.55f, new int[]{alpha(accent, 0.20f), alpha(accent, 0f)}, null, Shader.TileMode.CLAMP));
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
                p.setShader(new LinearGradient(0, level, 0, yMid, sand, 0xFFC9A869, Shader.TileMode.CLAMP));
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
                p.setShader(new LinearGradient(0, level - mound, 0, yBot, sand, 0xFFB89A5E, Shader.TileMode.CLAMP));
                canvas.drawPath(path, p);
                p.setShader(null);
                canvas.restore();
            }
            // the falling grains: a thin line with beads that run down it
            if (stream) {
                float from = yMid - dp(2);
                float to = Math.max(peakY, from + dp(8));
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(dp(1.4f));
                p.setColor(alpha(sand, 0.8f));
                canvas.drawLine(cx, from, cx, to, p);
                p.setStyle(Paint.Style.FILL);
                float len = to - from;
                int beads = 7;
                for (int i = 0; i < beads; i++) {
                    float t = ((now % 900L) / 900f + i / (float) beads) % 1f;
                    p.setColor(alpha(0xFFFFFFFF, 0.9f * (1f - t * 0.4f)));
                    canvas.drawCircle(cx + (i % 2 == 0 ? -1 : 1) * dp(0.6f), from + len * t, dp(1.3f), p);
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
        Candle(Context c) {
            super(c);
        }

        @Override
        void draw2(Canvas canvas, int w, int h, long now) {
            float prog = progress();
            int amber = accent(ZenRules.VIS_CANDLE);
            float cx = w / 2f, cy = h / 2f;
            float rr = Math.min(w, h) / 2f - dp(10);
            boolean burning = prog < 1f;
            float flick = burning ? ZenRules.flame(now) : 0f;

            // the glow of the flame on the room
            if (burning) {
                float gr = rr * 1.0f;
                float gy = cy + rr * 0.05f;
                p.setStyle(Paint.Style.FILL);
                p.setShader(new RadialGradient(cx, gy, gr, new int[]{alpha(0xFFFF9A3C, 0.30f * flick), alpha(0xFFFF7A1C, 0.10f), 0x00000000},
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

            // the candle
            float baseY = cy + rr * 0.62f;
            float cw = rr * 0.30f;
            float full = rr * 0.95f;
            float ch = Math.max(dp(10), full * ZenRules.candleHeight(prog));
            float topY = baseY - ch;
            // the dish
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(cx - cw * 1.7f, 0, cx + cw * 1.7f, 0, new int[]{0xFF5A3A1A, 0xFFB98A47, 0xFF5A3A1A}, null, Shader.TileMode.CLAMP));
            rect.set(cx - cw * 1.7f, baseY - dp(2), cx + cw * 1.7f, baseY + dp(9));
            canvas.drawRoundRect(rect, dp(6), dp(6), p);
            p.setShader(null);
            // the wax
            p.setShader(new LinearGradient(cx - cw / 2, 0, cx + cw / 2, 0, new int[]{0xFFD9C3A0, 0xFFFFF1D6, 0xFFD2B78C}, new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP));
            rect.set(cx - cw / 2, topY, cx + cw / 2, baseY);
            canvas.drawRoundRect(rect, dp(4), dp(4), p);
            p.setShader(null);
            // the pool of melted wax at the top, and a drip that grows as the candle burns
            p.setColor(0xFFFFE9BE);
            rect.set(cx - cw / 2, topY - cw * 0.12f, cx + cw / 2, topY + cw * 0.12f);
            canvas.drawOval(rect, p);
            p.setColor(0xFFF3DBAA);
            float drip = Math.min(ch * 0.5f, dp(8) + prog * dp(26));
            rect.set(cx + cw * 0.18f, topY, cx + cw * 0.34f, topY + drip);
            canvas.drawRoundRect(rect, dp(3), dp(3), p);
            // the wick
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFF2A1A10);
            canvas.drawLine(cx, topY - cw * 0.05f, cx, topY - cw * 0.35f, p);
            if (!burning) return;
            // the flame leans a little, and its size never stays the same
            float lean = ZenRules.sway(now) * cw * 0.10f;
            float fh = cw * 1.45f * flick;
            float fw = cw * 0.40f * (2f - flick);
            float baseFy = topY - cw * 0.30f;
            flame(canvas, cx, baseFy, fw, fh, lean, alpha(0xFFFF8A2A, 0.95f), alpha(0xFFFFB347, 0.95f));
            flame(canvas, cx, baseFy, fw * 0.55f, fh * 0.62f, lean * 0.6f, alpha(0xFFFFE08A, 0.98f), alpha(0xFFFFF6D0, 0.98f));
            // a few sparks rising
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 5; i++) {
                float t = ((now + i * 700L) % 3500L) / 3500f;
                float sx = cx + (float) Math.sin(i * 2.1 + t * 5.0) * cw * 0.5f + lean;
                float sy = baseFy - fh * 0.5f - t * rr * 0.55f;
                p.setColor(alpha(0xFFFFC66B, (1f - t) * 0.8f));
                canvas.drawCircle(sx, sy, dp(1.4f) * (1f - t * 0.5f), p);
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
            p.setShader(new LinearGradient(0, baseY - height, 0, baseY, outer, inner, Shader.TileMode.CLAMP));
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
