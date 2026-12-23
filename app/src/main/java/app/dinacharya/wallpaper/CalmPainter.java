package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Random;

/**
 * Draws the Simple wallpaper: a calm picture (drawn here, or a picture fetched from the site) with the time and the date over it.
 * Used by the live wallpaper, the home screen and the previews, so they always agree. Nothing else is drawn: no slots, no cards.
 */
final class CalmPainter {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pic = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Rect src = new Rect();
    private final Rect dst = new Rect();

    /** Where the time stands: its base line as a part of the height, and the edge it keeps from the side as a part of the width. */
    private static final float CLOCK_Y = 0.27f;
    static final float SIDE = 0.078f;

    /** The first pixel under the time and the date on a screen of this size: the app names begin below it. */
    static float clockBottom(int w, int h) {
        return h * CLOCK_Y + w * 0.11f;
    }

    /** Whether a touch at {@code y} is on the time or the date. */
    static boolean onClock(float y, int w, int h) {
        return y >= h * CLOCK_Y - w * 0.27f && y <= clockBottom(w, h) + w * 0.02f;
    }

    private Bitmap bitmap;
    private String bitmapKey = "";

    /** Draws the chosen wallpaper (with the time and date when {@code words}). */
    void draw(Canvas c, int w, int h, Context ctx, long now, boolean words) {
        draw(c, w, h, ctx, CalmStore.chosen(ctx), now, words);
    }

    /** Draws wallpaper {@code id}. A picture that cannot be opened (or no memory for it) gives the default drawn one instead. */
    void draw(Canvas c, int w, int h, Context ctx, String id, long now, boolean words) {
        if (w <= 0 || h <= 0) return;
        boolean light = true;
        CalmCatalog.Scene s = CalmCatalog.builtIn(id);
        if (s != null) {
            scene(c, w, h, s);
            light = s.light;
        } else {
            CalmCatalog.Entry e = CalmStore.entry(ctx, id);
            Bitmap b = e == null ? null : picture(ctx, e, w, h);
            if (b != null) {
                crop(c, b, w, h);
                light = e.light;
            } else {
                s = CalmCatalog.builtIn(CalmCatalog.DEFAULT_ID);
                scene(c, w, h, s);
                light = s.light;
            }
        }
        if (words) clock(c, w, h, ctx, now, light);
    }

    /** Lets go of the picture held in memory (the wallpaper is not showing). */
    void release() {
        bitmap = null;
        bitmapKey = "";
    }

    // ------------------------------------------------------------------ the drawn scenes

    private void scene(Canvas c, int w, int h, CalmCatalog.Scene s) {
        fill.setShader(new LinearGradient(0, 0, 0, h, new int[]{s.top, s.mid, s.bottom}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        fill.setStyle(Paint.Style.FILL);
        c.drawRect(0, 0, w, h, fill);
        fill.setShader(null);
        if (s.stars) {
            Random rnd = new Random(7);
            for (int i = 0; i < 70; i++) {
                float x = rnd.nextFloat() * w;
                float y = rnd.nextFloat() * h * 0.5f;
                float r = (0.6f + rnd.nextFloat() * 1.3f) * w / 540f;
                fill.setColor(0xFFFFFFFF);
                fill.setAlpha(90 + rnd.nextInt(140));
                c.drawCircle(x, y, r, fill);
            }
            fill.setAlpha(255);
        }
        for (int i = s.hills - 1; i >= 0; i--) {   // the farthest first
            float base = h * (0.86f - 0.09f * i);
            float amp = h * (0.028f + 0.004f * i);
            path.reset();
            path.moveTo(0, h);
            int steps = 48;
            for (int k = 0; k <= steps; k++) {
                float x = w * k / (float) steps;
                float t = k / (float) steps;
                float y = base + amp * (float) (Math.sin(2 * Math.PI * (1.1 + 0.35 * i) * t + i * 1.9)
                        + 0.45 * Math.sin(2 * Math.PI * (2.7 + 0.5 * i) * t + i * 0.7));
                path.lineTo(x, y);
            }
            path.lineTo(w, h);
            path.close();
            fill.setColor(CalmCatalog.hillColor(s, i, s.hills));
            c.drawPath(path, fill);
        }
    }

    // ------------------------------------------------------------------ a picture from the site

    /** The picture, opened at about the size of the screen, or null. Kept for the next frame while the size stays the same. */
    private Bitmap picture(Context ctx, CalmCatalog.Entry e, int w, int h) {
        String key = e.id + "/" + e.sha256 + "/" + w + "x" + h;
        if (bitmap != null && key.equals(bitmapKey)) return bitmap;
        bitmap = null;
        bitmapKey = "";
        try {
            java.io.File f = CalmStore.file(ctx, e);
            if (!CalmStore.has(ctx, e)) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getPath(), o);
            if (o.outWidth <= 0 || o.outHeight <= 0) return null;
            int sample = 1;
            while (o.outWidth / (sample * 2) >= w && o.outHeight / (sample * 2) >= h) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            bitmap = BitmapFactory.decodeFile(f.getPath(), o);
            if (bitmap != null) bitmapKey = key;
            return bitmap;
        } catch (RuntimeException | OutOfMemoryError ex) {
            bitmap = null;
            return null;
        }
    }

    /** The picture fills the screen, cropped from the middle. */
    private void crop(Canvas c, Bitmap b, int w, int h) {
        float scale = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight());
        int sw = Math.min(b.getWidth(), Math.round(w / scale));
        int sh = Math.min(b.getHeight(), Math.round(h / scale));
        int sx = (b.getWidth() - sw) / 2;
        int sy = (b.getHeight() - sh) / 2;
        src.set(sx, sy, sx + sw, sy + sh);
        dst.set(0, 0, w, h);
        c.drawBitmap(b, src, dst, pic);
    }

    // ------------------------------------------------------------------ the time and the date

    private void clock(Canvas c, int w, int h, Context ctx, long now, boolean light) {
        // the clock follows the phone's own 12 or 24 hour setting: a simple launcher has no time setting of its own
        String time = CalmClock.time(now, Store.zone(), android.text.format.DateFormat.is24HourFormat(ctx));
        String date = CalmClock.date(now, Store.zone(), Lang.locale());
        int ink = light ? 0xFFF6F3EC : 0xFF22303A;
        text.setColor(ink);
        int align = LauncherStore.load(ctx).homeAlign;   // the clock stands in line with the app names under it
        text.setTextAlign(align == LauncherConfig.ALIGN_LEFT ? Paint.Align.LEFT : align == LauncherConfig.ALIGN_RIGHT ? Paint.Align.RIGHT : Paint.Align.CENTER);
        float side = w * SIDE;
        float x = align == LauncherConfig.ALIGN_LEFT ? side : align == LauncherConfig.ALIGN_RIGHT ? w - side : w / 2f;
        if (light) text.setShadowLayer(w * 0.012f, 0, w * 0.004f, 0x40000000);
        else text.clearShadowLayer();
        text.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        float size = w * 0.27f;
        text.setTextSize(size);
        float width = text.measureText(time);
        if (width > w * 0.84f) {   // a wide time on a narrow screen
            size = size * (w * 0.84f) / width;
            text.setTextSize(size);
        }
        float y = h * CLOCK_Y;
        c.drawText(time, x, y, text);
        text.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        text.setTextSize(w * 0.046f);
        text.setAlpha(light ? 220 : 200);
        c.drawText(date, x, y + w * 0.085f, text);
        text.clearShadowLayer();
        text.setAlpha(255);
    }
}
