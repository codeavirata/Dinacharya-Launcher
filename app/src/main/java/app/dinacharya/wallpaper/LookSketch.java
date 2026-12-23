package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** A small picture of the app's own pages in a theme, for the theme picker of Minimalist only (where the home screen is a calm wallpaper in any theme). */
final class LookSketch {
    private LookSketch() {
    }

    static void dashboard(Canvas c, float w, float h, int design, boolean dark, Typeface head, Paint p, RectF r) {
        Looks.Tok t = Looks.tok(design, dark);
        float k = w / 390f, hh = h / k;
        c.save();
        c.scale(k, k);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(t.bg);
        c.drawRect(0, 0, 390f, hh, p);
        if (t.glow != t.bg) {
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(195f, 0f, hh * 0.55f, new int[]{t.glow, DaySky.mix(t.glow, t.bg, 0.6f), t.bg}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, 390f, hh, p);
            p.setShader(null);
        }
        words(c, p, Lang.tr("Home"), 24f, 84f, 30f, t.ink, head);
        box(c, p, r, 20f, 108f, 370f, 262f, t.radius, t.fill);
        words(c, p, Lang.tr("Wallpaper"), 42f, 150f, 22f, t.onFill, head);
        box(c, p, r, 42f, 170f, 250f, 178f, 4f, DaySky.alpha(t.onFill, 0.6f));
        box(c, p, r, 42f, 206f, 158f, 244f, 19f, t.onFill);
        for (int i = 0; i < 3; i++) {
            float y = 282f + i * 96f;
            if (y + 84f > hh - 100f) break;
            box(c, p, r, 20f, y, 370f, y + 84f, t.radius, t.surface);
            box(c, p, r, 38f, y + 22f, 78f, y + 62f, design == Looks.CLEAN ? 12f : 20f, t.tonal);
            box(c, p, r, 94f, y + 27f, 230f - i * 22f, y + 37f, 5f, t.ink);
            box(c, p, r, 94f, y + 48f, 320f - i * 30f, y + 55f, 3.5f, DaySky.alpha(t.muted, 0.6f));
        }
        float top = hh - 84f, round = design == Looks.SUNRISE ? 32f : design == Looks.TWILIGHT ? 28f : 0f;
        box(c, p, r, 0f, top, 390f, hh + 40f, round, t.bar);
        for (int i = 0; i < 3; i++) {
            float cx = 75f + i * 120f;
            if (i == 0) box(c, p, r, cx - 30f, top + 14f, cx + 30f, top + 46f, 16f, t.tab);
            box(c, p, r, cx - 9f, top + 21f, cx + 9f, top + 39f, 6f, i == 0 ? t.onTab : t.muted);
            box(c, p, r, cx - 18f, top + 54f, cx + 18f, top + 60f, 3f, i == 0 ? t.ink : t.muted);
        }
        c.restore();
    }

    private static void box(Canvas c, Paint p, RectF r, float l, float t, float rr, float b, float radius, int color) {
        r.set(l, t, rr, b);
        p.setColor(color);
        c.drawRoundRect(r, radius, radius, p);
    }

    private static void words(Canvas c, Paint p, String s, float x, float y, float size, int color, Typeface f) {
        p.setColor(color);
        p.setTypeface(f);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(s, x, y, p);
    }
}
