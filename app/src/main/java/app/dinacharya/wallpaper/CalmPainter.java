package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

/**
 * Draws the Simple wallpaper: a calm picture (drawn here, or a picture fetched from the site) with the time and the date over it.
 * Used by the live wallpaper, the home screen and the previews, so they always agree. Nothing else is drawn: no slots, no cards.
 */
final class CalmPainter {
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pic = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();
    private final Rect dst = new Rect();

    /** Where the time stands: its base line as a part of the height, and the edge it keeps from the side as a part of the width. */
    private static final float CLOCK_Y = 0.24f;
    static final float SIDE = 0.078f;

    /** The first pixel under the time and the date on a screen of this size: the app names begin below it. */
    static float clockBottom(int w, int h) {
        return h * CLOCK_Y + w * 0.185f;
    }

    /** Whether a touch at {@code y} is on the time or the date. */
    static boolean onClock(float y, int w, int h) {
        return y >= h * CLOCK_Y - w * 0.27f && y <= clockBottom(w, h) + w * 0.02f;
    }

    /** True on the home screen and the wallpaper: the drawn pictures follow the sun and the weather there, and stay as they are in the gallery. */
    boolean live;
    /** How dark the sky is when the words on a light drawn wallpaper turn light. */
    static final float NIGHT = 0.45f;
    private final CalmScenes scenes = new CalmScenes();
    private SkyNow sky;

    private Bitmap bitmap;
    private String bitmapKey = "";

    /** Draws the chosen wallpaper (with the time and date when {@code words}). */
    void draw(Canvas c, int w, int h, Context ctx, long now, boolean words) {
        draw(c, w, h, ctx, CalmStore.chosen(ctx), now, words);
    }

    /** Draws wallpaper {@code id}. A picture that cannot be opened (or no memory for it) gives the default drawn one instead. */
    void draw(Canvas c, int w, int h, Context ctx, String id, long now, boolean words) {
        if (w <= 0 || h <= 0) return;
        sky = live ? SkyStore.now(ctx, now) : null;
        CalmCatalog.Scene s = CalmCatalog.builtIn(id);
        if (s != null) {
            scene(c, w, h, s);
        } else {
            CalmCatalog.Entry e = CalmStore.entry(ctx, id);
            Bitmap b = e == null ? null : picture(ctx, e, w, h);
            if (b != null) {
                crop(c, b, w, h);
            } else {
                s = CalmCatalog.builtIn(CalmCatalog.DEFAULT_ID);
                scene(c, w, h, s);
            }
        }
        if (words) clock(c, w, h, ctx, id, now);
    }

    // ------------------------------------------------------------------ what is behind the words

    /** The wallpaper drawn very small, without words: enough to know how bright each part of it is. Drawn again when the minute is over. */
    private static final int SMALL = 96;
    private CalmPainter probe;
    private int[] ground;
    private int groundH;
    private String groundKey = "";

    private boolean look(Context ctx, String id, int w, int h, long now) {
        SkyNow s = live ? SkyStore.now(ctx, now) : null;
        String key = id + "/" + w + "x" + h + "/" + now / 60000L + "/" + (s == null ? "-" : s.weather + ":" + s.night);
        if (ground != null && key.equals(groundKey)) return true;
        ground = null;
        Bitmap b = null;
        try {
            groundH = Math.max(1, Math.round(SMALL * h / (float) w));
            b = Bitmap.createBitmap(SMALL, groundH, Bitmap.Config.ARGB_8888);
            if (probe == null) probe = new CalmPainter();   // one of its own, so the big picture of this one stays in memory
            probe.live = live;
            probe.draw(new Canvas(b), SMALL, groundH, ctx, id, now, false);
            probe.release();
            int[] px = new int[SMALL * groundH];
            b.getPixels(px, 0, SMALL, 0, 0, SMALL, groundH);
            ground = px;
            groundKey = key;
            return true;
        } catch (RuntimeException | OutOfMemoryError e) {
            return false;   // the rule of the wallpaper as a whole is the fallback
        } finally {
            if (b != null) b.recycle();
        }
    }

    /** The ground behind a part of the screen (in pixels of a screen of {@code w} by {@code h}), or null when it could not be looked at. */
    int[] behind(Context ctx, String id, int w, int h, long now, float l, float t, float r, float b) {
        if (w <= 0 || h <= 0 || !look(ctx, id, w, h, now)) return null;
        float k = SMALL / (float) w;
        int x0 = Math.max(0, Math.min(SMALL - 1, (int) (l * k))), x1 = Math.max(x0 + 1, Math.min(SMALL, (int) Math.ceil(r * k)));
        int y0 = Math.max(0, Math.min(groundH - 1, (int) (t * k))), y1 = Math.max(y0 + 1, Math.min(groundH, (int) Math.ceil(b * k)));
        int[] out = new int[(x1 - x0) * (y1 - y0)];
        int n = 0;
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) out[n++] = ground[y * SMALL + x];
        return out;
    }

    /** Whether words (or the phone's own icons) on that part should be white. */
    boolean light(Context ctx, int w, int h, long now, float l, float t, float r, float b) {
        int[] g = behind(ctx, CalmStore.chosen(ctx), w, h, now, l, t, r, b);
        return g == null ? CalmStore.lightNow(ctx, now) : CalmInk.light(g);
    }

    /** Lets go of the picture held in memory (the wallpaper is not showing). */
    void release() {
        bitmap = null;
        bitmapKey = "";
    }

    // ------------------------------------------------------------------ the drawn scenes

    private void scene(Canvas c, int w, int h, CalmCatalog.Scene s) {
        c.save();
        float k = w / DaySky.W;
        c.scale(k, k);
        scenes.draw(c, s, h / k, sky);
        c.restore();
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

    private void clock(Canvas c, int w, int h, Context ctx, String id, long now) {
        // the clock follows the phone's own 12 or 24 hour setting: a simple launcher has no time setting of its own
        String time = CalmClock.time(now, Store.zone(), android.text.format.DateFormat.is24HourFormat(ctx));
        String date = CalmClock.date(now, Store.zone(), Lang.locale());
        String weather = SkyStore.text(ctx, sky);
        int align = LauncherStore.load(ctx).homeAlign;   // the clock stands in line with the app names under it
        text.setTextAlign(align == LauncherConfig.ALIGN_LEFT ? Paint.Align.LEFT : align == LauncherConfig.ALIGN_RIGHT ? Paint.Align.RIGHT : Paint.Align.CENTER);
        float side = w * SIDE;
        float x = align == LauncherConfig.ALIGN_LEFT ? side : align == LauncherConfig.ALIGN_RIGHT ? w - side : w / 2f;
        text.setTypeface(face(ctx, LIGHT));
        text.setLetterSpacing(CLOCK_SPACE);
        float size = w * 0.235f;
        text.setTextSize(size);
        float width = text.measureText(time);
        if (width > w * 0.84f) {   // a wide time on a narrow screen
            size = size * (w * 0.84f) / width;
            text.setTextSize(size);
        }
        float y = h * CLOCK_Y, wide = text.measureText(time);
        // the large figures have some air at their side: they move out by it, so that they stand exactly over the words below
        float air = align == LauncherConfig.ALIGN_LEFT ? -size * 0.045f : align == LauncherConfig.ALIGN_RIGHT ? size * 0.02f : 0f;
        String[] line = {date, weather};
        float[] at = {y + w * 0.095f, y + w * 0.160f};
        float small = w * 0.0435f;
        text.setLetterSpacing(0f);
        int[][] under = new int[weather == null ? 2 : 3][];
        under[0] = behind(ctx, id, w, h, now, left(align, x, wide), y - size * 0.72f, left(align, x, wide) + wide, y);
        for (int i = 1; i < under.length; i++) {
            float l = small(ctx, i, line[i - 1], small, w - 2 * side);
            under[i] = behind(ctx, id, w, h, now, left(align, x, l), at[i - 1] - text.getTextSize(), left(align, x, l) + l, at[i - 1] + text.getTextSize() * 0.3f);
        }
        boolean known = true;
        for (int[] u : under) known &= u != null;
        boolean[] light = known ? CalmInk.lines(under) : new boolean[under.length];
        if (!known) java.util.Arrays.fill(light, CalmStore.lightNow(ctx, now));
        text.setTypeface(face(ctx, LIGHT));
        text.setTextSize(size);
        text.setLetterSpacing(CLOCK_SPACE);
        ink(light[0], under[0], w);
        c.drawText(time, x + air, y, text);
        text.setLetterSpacing(0f);
        for (int i = 1; i < under.length; i++) {
            small(ctx, i, line[i - 1], small, w - 2 * side);
            ink(light[i], under[i], w);
            c.drawText(line[i - 1], x, at[i - 1], text);
        }
        text.clearShadowLayer();
    }

    private static final float CLOCK_SPACE = -0.03f;

    /** Sets the pen for the date (1) or the weather (2), smaller when the line would not fit, and gives its width. */
    private float small(Context ctx, int i, String s, float size, float most) {
        text.setTypeface(face(ctx, i == 1 ? MEDIUM : REGULAR));
        text.setTextSize(size);
        float l = text.measureText(s);
        if (l > most) {
            text.setTextSize(size * most / l);
            l = most;
        }
        return l;
    }

    static final int LIGHT = 0, REGULAR = 1, MEDIUM = 2;
    private static final Typeface[] FACES = new Typeface[3];

    /** The typeface of the simple home screen: Figtree, so that it looks the same on every phone. Letters it does not have come from the phone. */
    static synchronized Typeface face(Context ctx, int weight) {
        if (FACES[weight] == null) {
            try {
                FACES[weight] = Typeface.createFromAsset(ctx.getAssets(), "fonts/Figtree-" + new String[]{"Light", "Regular", "Medium"}[weight] + ".ttf");
            } catch (RuntimeException e) {
                CrashLog.note(ctx, "typeface", e);
                FACES[weight] = Typeface.create(weight == LIGHT ? "sans-serif-light" : weight == MEDIUM ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL);
            }
        }
        return FACES[weight];
    }

    /** White words get a soft dark edge, for stars and clouds behind them; dark words have one only where the ground is uneven. */
    private void ink(boolean light, int[] ground, int w) {
        text.setColor(CalmInk.ink(light));
        int edge = CalmInk.edge(light, CalmInk.rough(ground, light));
        if (edge != 0) text.setShadowLayer(w * 0.011f, 0, light ? w * 0.002f : 0, edge);
        else text.clearShadowLayer();
    }

    private static float left(int align, float x, float wide) {
        return align == LauncherConfig.ALIGN_LEFT ? x : align == LauncherConfig.ALIGN_RIGHT ? x - wide : x - wide / 2f;
    }
}
