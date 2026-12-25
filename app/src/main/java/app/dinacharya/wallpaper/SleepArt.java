package app.dinacharya.wallpaper;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draws the sleep-time day report on the wallpaper: a night sky (stars, a moon, and hills or an aurora on two of the screens) with the
 * clock, the day's score, its slots, the most used apps, social media and calls over it. The sky is drawn once and the report once a
 * minute, each into a picture of its own; a frame is the two pictures with the twinkling stars between them, so a frame is cheap.
 * All places and sizes are written in the units of the design (a screen 390 wide and 844 high) and scaled to the real screen.
 */
final class SleepArt {

    /** The colours of one night look: the same values the wallpaper's own look of that name has at night. */
    private static final class Look {
        final int bg, card, ink, muted, line, accent;
        final int[] k;

        Look(int bg, int card, int ink, int muted, int line, int accent, int[] k) {
            this.bg = bg;
            this.card = card;
            this.ink = ink;
            this.muted = muted;
            this.line = line;
            this.accent = accent;
            this.k = k;
        }
    }

    /** Fluid Horizon at night: midnight teal, a glass card (#121E24 at 72%), teal, amber, coral and indigo marks. */
    private static final Look TEAL = new Look(0xFF0B1A20, 0xFF121E24, 0xFFF1F5F9, 0xFF94A3B8, 0x33FFFFFF, 0xFF2DD4BF,
            new int[]{0xFF2DD4BF, 0xFFF59E0B, 0xFFFB7185, 0xFF818CF8, 0xFF94A3B8});
    private static final Look SUNSET = new Look(0xFF1B120E, 0xFF2A1C16, 0xFFF8EBE1, 0xFFBA9C8C, 0xFF48342B, 0xFFFF8E5E,
            new int[]{0xFFFF8E5E, 0xFFF2BC52, 0xFFEF6F95, 0xFFB59BE0, 0xFF9C94E6});
    private static final Look OCEAN = new Look(0xFF08111F, 0xFF0F1C31, 0xFFE5EEF9, 0xFF8CA4C2, 0xFF20375A, 0xFF5BAAFF,
            new int[]{0xFF5BAAFF, 0xFFF0B050, 0xFFF08A74, 0xFF4FCDBB, 0xFF9496F0});

    private static Look look(int choice) {
        return choice == SleepReport.HILLS ? SUNSET : choice == SleepReport.AURORA ? OCEAN : TEAL;
    }

    private static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private static final Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface MONO = Typeface.MONOSPACE;

    private static final int AMBER = 0xFFEDB84A;
    /** The star that crosses the sky: once in this many milliseconds, for about a second. */
    private static final long SHOOT_EVERY_MS = 17000L, SHOOT_FOR_MS = 1020L;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmp = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Path path2 = new Path();
    private final RectF rect = new RectF();
    private final RectF dst = new RectF();

    private Bitmap bgBmp;
    private Bitmap fgBmp;
    private String bgKey = "";
    private String fgKey = "";

    // the stars (places as parts of the screen, so they fill any screen)
    private int starN;
    private float[] sx = new float[0], sy = new float[0], sr = new float[0], so = new float[0], sdur = new float[0], sdel = new float[0];
    private int[] scol = new int[0];
    private boolean[] sbig = new boolean[0];

    /** More than 0 when the phone is locked: its own clock stands over the report, which leaves its clock out and begins this far down (a part of the height). */
    float lockTop;

    // what the report is being drawn with (set for the length of one build)
    private Canvas cv;
    private int W, H;
    private float u, x0;
    private Look lk;
    private SleepScreen.Window win;
    private SleepReport.Data d;
    private ZoneId zone;
    private long now;

    /** Draws one frame. {@code animate} lets the stars twinkle and a star cross the sky now and then; off, the sky stands still. */
    void draw(Canvas canvas, int w, int h, SleepScreen.Window window, SleepReport.Data data, ZoneId z, long nowMs, boolean animate) {
        if (w <= 0 || h <= 0) return;
        Look look = look(window.choice);
        String bk = w + "x" + h + "/" + window.choice;
        if (bgBmp == null || !bk.equals(bgKey)) {
            buildBackground(w, h, window.choice, look);
            makeStars(window.choice);
            bgKey = bk;
            fgKey = "";
        }
        String fk = bk + "/" + (nowMs / 60000L) + "/" + System.identityHashCode(data) + "/" + window.clock + window.h24 + window.alarmOn + "/" + window.endMs + "/" + lockTop;
        if (fgBmp == null || !fk.equals(fgKey)) {
            buildForeground(w, h, window, data, z, nowMs, look);
            fgKey = fk;
        }
        canvas.drawColor(look.bg);
        dst.set(0, 0, w, h);
        canvas.drawBitmap(bgBmp, null, dst, bmp);
        drawStars(canvas, w, h, nowMs, animate);
        canvas.drawBitmap(fgBmp, 0, 0, null);
    }

    /** Lets go of the pictures (when the screen is no longer shown). */
    void release() {
        if (bgBmp != null) bgBmp.recycle();
        if (fgBmp != null) fgBmp.recycle();
        bgBmp = null;
        fgBmp = null;
        bgKey = "";
        fgKey = "";
    }

    // ------------------------------------------------------------------ colours and small tools

    private static int mix(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int alpha(int color, float a) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, Math.round(a * 255))) << 24);
    }

    private void fresh() {
        p.reset();
        p.setAntiAlias(true);
    }

    // ------------------------------------------------------------------ the sky

    private void buildBackground(int w, int h, int choice, Look l) {
        if (bgBmp != null) bgBmp.recycle();
        int aw = Math.max(2, w / 2), ah = Math.max(2, h / 2);
        bgBmp = Bitmap.createBitmap(aw, ah, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bgBmp);
        c.scale(aw / (float) w, ah / (float) h);
        float uu = Math.min(w / 390f, h / 844f);
        float left = (w - 390 * uu) / 2f;

        int[] colors;
        float[] pos;
        if (choice == SleepReport.HILLS) {
            colors = new int[]{mix(l.bg, 0xFF000000, 0.45f), l.bg, mix(l.bg, l.accent, 0.30f), mix(l.bg, l.accent, 0.18f)};
            pos = new float[]{0f, 0.5f, 0.84f, 1f};
        } else if (choice == SleepReport.AURORA) {
            colors = new int[]{mix(l.bg, 0xFF000000, 0.6f), l.bg, mix(l.bg, l.accent, 0.12f)};
            pos = new float[]{0f, 0.55f, 1f};
        } else {
            colors = new int[]{mix(l.bg, 0xFF000000, 0.55f), l.bg, mix(l.bg, l.accent, 0.16f)};
            pos = new float[]{0f, 0.58f, 1f};
        }
        fresh();
        p.setShader(new LinearGradient(0, 0, 0, h, colors, pos, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);

        // the glow around the moon
        fresh();
        p.setShader(new RadialGradient(left + 322 * uu, 88 * uu, 212 * uu, new int[]{alpha(l.accent, 0x3A / 255f), alpha(l.accent, 0f)},
                new float[]{0f, 0.68f}, Shader.TileMode.CLAMP));
        c.drawCircle(left + 322 * uu, 88 * uu, 212 * uu, p);

        if (choice == SleepReport.SKY) {
            // the Milky Way: a long soft band across the sky
            c.save();
            c.translate(left + 200 * uu, 235 * uu);
            c.rotate(-26f);
            c.scale(1f, 170f / 580f);
            fresh();
            p.setShader(new RadialGradient(0, 0, 410 * uu, new int[]{alpha(l.ink, 0x2A / 255f), alpha(l.ink, 0x12 / 255f), alpha(l.ink, 0f)},
                    new float[]{0f, 0.42f, 0.72f}, Shader.TileMode.CLAMP));
            c.drawCircle(0, 0, 410 * uu, p);
            c.restore();
        }
        if (choice == SleepReport.AURORA) aurora(c, w, h, uu, l);
    }

    private static final float[] RIBBON_1 = {-40, 150, 50, 70, 140, 200, 230, 120, 320, 40, 360, 50, 440, 110, 440, 215,
            350, 160, 250, 280, 160, 225, 70, 170, 40, 190, -40, 250};
    private static final float[] RIBBON_2 = {-40, 215, 60, 150, 150, 260, 250, 190, 350, 120, 370, 140, 440, 190, 440, 285,
            340, 240, 240, 340, 150, 290, 60, 240, 30, 270, -40, 330};
    private static final float[] RIBBON_3 = {-40, 90, 70, 20, 170, 130, 260, 70, 350, 10, 370, 10, 440, 60, 440, 140,
            350, 100, 260, 190, 170, 150, 80, 110, 50, 120, -40, 175};

    /** Three soft ribbons of light, drawn small and scaled up so that their edges blur. */
    private void aurora(Canvas into, int w, int h, float uu, Look l) {
        int tw = Math.max(2, w / 8), th = Math.max(2, h / 8);
        Bitmap t = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888);
        try {
            Canvas tc = new Canvas(t);
            tc.scale(tw / (float) w, th / (float) h);
            ribbon(tc, RIBBON_1, w, uu, l.k[3], 0.75f);
            ribbon(tc, RIBBON_2, w, uu, l.accent, 0.6f);
            ribbon(tc, RIBBON_3, w, uu, l.k[4], 0.5f);
            Paint fade = new Paint(Paint.FILTER_BITMAP_FLAG);
            fade.setAlpha(Math.round(0.6f * 255));
            dst.set(0, 0, w, h);
            into.drawBitmap(t, null, dst, fade);
        } finally {
            t.recycle();
        }
    }

    private void ribbon(Canvas c, float[] n, int w, float uu, int color, float a) {
        float kx = w / 390f;
        path.reset();
        path.moveTo(n[0] * kx, (30 + n[1]) * uu);
        path.cubicTo(n[2] * kx, (30 + n[3]) * uu, n[4] * kx, (30 + n[5]) * uu, n[6] * kx, (30 + n[7]) * uu);
        path.cubicTo(n[8] * kx, (30 + n[9]) * uu, n[10] * kx, (30 + n[11]) * uu, n[12] * kx, (30 + n[13]) * uu);
        path.lineTo(n[14] * kx, (30 + n[15]) * uu);
        path.cubicTo(n[16] * kx, (30 + n[17]) * uu, n[18] * kx, (30 + n[19]) * uu, n[20] * kx, (30 + n[21]) * uu);
        path.cubicTo(n[22] * kx, (30 + n[23]) * uu, n[24] * kx, (30 + n[25]) * uu, n[26] * kx, (30 + n[27]) * uu);
        path.close();
        path.computeBounds(rect, true);
        fresh();
        p.setShader(new LinearGradient(0, rect.top, 0, rect.bottom, new int[]{alpha(color, 0f), alpha(color, a), alpha(color, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
    }

    /** The stars: the same field every time (a fixed seed), so a screen looks the same each night. */
    private void makeStars(int choice) {
        int n = choice == SleepReport.AURORA ? 90 : 130;
        float maxY = choice == SleepReport.HILLS ? 600f : 790f;
        sx = new float[n];
        sy = new float[n];
        sr = new float[n];
        so = new float[n];
        sdur = new float[n];
        sdel = new float[n];
        scol = new int[n];
        sbig = new boolean[n];
        long seed = 11;
        for (int i = 0; i < n; i++) {
            seed = (seed * 16807L) % 2147483647L;
            double x = (seed / 2147483647.0) * 388;
            seed = (seed * 16807L) % 2147483647L;
            double y = Math.pow(seed / 2147483647.0, 1.3) * maxY;
            seed = (seed * 16807L) % 2147483647L;
            boolean big = seed / 2147483647.0 < 0.07;
            seed = (seed * 16807L) % 2147483647L;
            boolean mid = seed / 2147483647.0 < 0.3;
            seed = (seed * 16807L) % 2147483647L;
            double o = (0.28 + (seed / 2147483647.0) * 0.5) * (y > 360 ? 0.7 : 1);
            seed = (seed * 16807L) % 2147483647L;
            double tint = seed / 2147483647.0;
            seed = (seed * 16807L) % 2147483647L;
            double dur = 3 + (seed / 2147483647.0) * 6;
            seed = (seed * 16807L) % 2147483647L;
            double delay = -(seed / 2147483647.0) * 9;
            sx[i] = (float) (x / 388.0);
            sy[i] = (float) (y / 844.0);
            sr[i] = big ? 1.7f : (mid ? 1.15f : 0.75f);
            so[i] = (float) o;
            sdur[i] = (float) dur;
            sdel[i] = (float) delay;
            scol[i] = tint < 0.12 ? 0xFFFFE6C2 : (tint < 0.24 ? 0xFFCFE2FF : 0xFFFFFFFF);
            sbig[i] = big;
        }
        starN = n;
    }

    private void drawStars(Canvas c, int w, int h, long nowMs, boolean animate) {
        float k = w / 390f;
        double t = nowMs / 1000.0;
        for (int i = 0; i < starN; i++) {
            float a = so[i];
            if (animate) a *= 0.65f + 0.35f * (float) Math.cos(2 * Math.PI * (t - sdel[i]) / sdur[i]);
            fresh();
            if (sbig[i]) {
                // a soft halo that fades out towards its edge, not a flat disc
                float gx = sx[i] * w, gy = sy[i] * h, gr = sr[i] * k * 5f;
                p.setShader(new RadialGradient(gx, gy, gr, new int[]{alpha(scol[i], a * 0.5f), alpha(scol[i], a * 0.12f), alpha(scol[i], 0f)},
                        new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(gx, gy, gr, p);
                fresh();
            }
            p.setColor(alpha(scol[i], a));
            c.drawCircle(sx[i] * w, sy[i] * h, sr[i] * k, p);
        }
        if (!animate) return;
        long ph = nowMs % SHOOT_EVERY_MS;
        long from = SHOOT_EVERY_MS - SHOOT_FOR_MS;
        if (ph < from) return;
        float f = (ph - from) / (float) SHOOT_FOR_MS;
        float hx = 0.749f * w - 130f * k * f;
        float hy = 0.156f * h + 72f * k * f;
        float len = 84f * k;
        float tx = hx + len * 0.875f, ty = hy - len * 0.485f;
        fresh();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, 1.5f * k));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setShader(new LinearGradient(hx, hy, tx, ty, alpha(0xFFFFFFFF, 0.95f * (1f - f)), 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawLine(hx, hy, tx, ty, p);
    }

    // ------------------------------------------------------------------ the report

    private void buildForeground(int w, int h, SleepScreen.Window window, SleepReport.Data data, ZoneId z, long nowMs, Look l) {
        if (fgBmp == null || fgBmp.getWidth() != w || fgBmp.getHeight() != h) {
            if (fgBmp != null) fgBmp.recycle();
            fgBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        } else {
            fgBmp.eraseColor(0);
        }
        W = w;
        H = h;
        lk = l;
        win = window;
        d = data;
        zone = z;
        now = nowMs;
        u = Math.min(w / 390f, h / 844f);
        x0 = (w - 390 * u) / 2f;
        cv = null;
        float need = lay();
        for (int i = 0; lockTop > 0f && need * u > h && i < 6; i++) {   // the clock of the phone keeps its room whatever size the report is
            u *= Math.max(0.5f, h * (1f - lockTop) / (need * u - h * lockTop)) * 0.995f;
            x0 = (w - 390 * u) / 2f;
            need = lay();
        }
        if (need * u > h) {
            // a short screen: everything a little smaller, so the footer still fits
            u = h / need * 0.995f;
            x0 = (w - 390 * u) / 2f;
        }
        cv = new Canvas(fgBmp);
        lay();
        cv = null;
    }

    // design units to pixels
    private float X(float v) {
        return x0 + v * u;
    }

    private float Y(float v) {
        return v * u;
    }

    private void setText(float size, Typeface tf, float em) {
        tp.setTypeface(tf);
        tp.setTextSize(size * u);
        tp.setLetterSpacing(em);
    }

    /** The width of a text, in design units. */
    private float measure(String s, float size, Typeface tf, float em) {
        setText(size, tf, em);
        return tp.measureText(s) / u;
    }

    /** Draws a text with its baseline set from the box it sits in (as a line of that height in a page would). Returns its width in design units. */
    private float text(String s, float x, float top, float boxH, float size, int color, Typeface tf, Paint.Align al, float em) {
        setText(size, tf, em);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float base = Y(top) + (Y(boxH) - (fm.descent - fm.ascent)) / 2f - fm.ascent;
        return textAt(s, x, base, color, al);
    }

    /** Draws a text on a baseline (pixels), after {@link #setText}. Returns its width in design units. */
    private float textAt(String s, float x, float base, int color, Paint.Align al) {
        float w = tp.measureText(s);
        if (cv != null) {
            tp.setColor(color);
            tp.setTextAlign(al);
            cv.drawText(s, X(x), base, tp);
        }
        return w / u;
    }

    /** A text cut short with "..." to fit {@code max} design units. */
    private String fit(String s, float max, float size, Typeface tf, float em) {
        setText(size, tf, em);
        if (tp.measureText(s) <= max * u) return s;
        int n = tp.breakText(s, true, max * u - tp.measureText("…"), null);
        return (n <= 0 ? "" : s.substring(0, n).trim()) + "…";
    }

    /** Breaks a text into lines: the first line is {@code first} wide, the others {@code rest}; a text longer than {@code maxLines} ends in "...". */
    private List<String> wrap(String s, float first, float rest, float size, Typeface tf, int maxLines) {
        List<String> all = new ArrayList<>();
        setText(size, tf, 0f);
        StringBuilder line = new StringBuilder();
        for (String word : s.trim().split("\\s+")) {
            float max = (all.isEmpty() ? first : rest) * u;
            String cand = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && tp.measureText(cand) > max) {
                all.add(line.toString());
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(cand);
            }
        }
        if (line.length() > 0) all.add(line.toString());
        if (all.size() <= maxLines) return all;
        List<String> out = new ArrayList<>(all.subList(0, maxLines - 1));
        StringBuilder tail = new StringBuilder();
        for (int i = maxLines - 1; i < all.size(); i++) tail.append(tail.length() == 0 ? "" : " ").append(all.get(i));
        out.add(fit(tail.toString(), out.isEmpty() ? first : rest, size, tf, 0f));
        return out;
    }

    private void roundRect(float l, float t, float r, float b, float rad, Paint paint) {
        if (cv == null) return;
        rect.set(X(l), Y(t), X(r), Y(b));
        cv.drawRoundRect(rect, rad * u, rad * u, paint);
    }

    /** A glass card: the card colour a little see-through, with a thin line round it. */
    private void card(float l, float t, float r, float b, float rad) {
        if (cv == null) return;
        fresh();
        p.setColor(alpha(lk.card, 0xB8 / 255f));
        roundRect(l, t, r, b, rad, p);
        fresh();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, u));
        p.setColor(lk.line);
        roundRect(l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, rad, p);
    }

    private int tone(int v) {
        return v >= 70 ? lk.accent : (v >= 50 ? lk.k[1] : lk.k[2]);
    }

    private static String dur(long ms) {
        long m = Math.max(0, (ms + 59999L) / 60000L);
        return m >= 60 ? (m / 60) + " h " + (m % 60) + " m" : m + " m";
    }

    private String clockText(long ms) {
        ZonedDateTime t = Instant.ofEpochMilli(ms).atZone(zone);
        return Routine.formatTime(t.getHour() * 60 + t.getMinute(), win.h24).toLowerCase(Locale.ROOT);
    }

    private String dayName(String day) {
        try {
            return LocalDate.parse(day).format(DateTimeFormatter.ofPattern("EEEE d MMM", Lang.locale()));
        } catch (RuntimeException e) {
            return day == null ? "" : day;
        }
    }


    // ------------------------------------------------------------------ the parts


    /** A crescent: a circle with a bite out of it, with a glow round it. */
    private void moon(float left, float top, float size) {
        if (cv == null) return;
        float k = size / 18f;
        // the shape is drawn in a box 18 wide whose corner is at (3, 3)
        float ox = left - 3 * k, oy = top - 3 * k;
        path.reset();
        path.addCircle(ox + 11.825f * k, oy + 12.175f * k, 8.5f * k, Path.Direction.CW);
        path2.reset();
        path2.addCircle(ox + 14.75f * k, oy + 9.25f * k, 7.425f * k, Path.Direction.CW);
        if (!path.op(path2, Path.Op.DIFFERENCE)) {
            path.reset();
            path.addCircle(left + size / 2, top + size / 2, size * 0.42f, Path.Direction.CW);
        }
        fresh();
        p.setColor(alpha(lk.ink, 0x66 / 255f));
        p.setMaskFilter(new BlurMaskFilter(Math.max(1f, 14 * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(path, p);
        fresh();
        p.setColor(lk.ink);
        cv.drawPath(path, p);
    }



    /** The Day Summary of Fluid Horizon: the clock and the night on top, one glass card in the middle, the way to the full report below. */
    private float lay() {
        if (cv != null && win.choice == SleepReport.HILLS) hills();
        final float down = lockTop > 0f ? lockTop * H / u : 52f;
        header(down);
        float top = lockTop > 0f ? down + 34f : 164f;
        Canvas keep = cv;
        cv = null;
        float end = summary(top);   // measured first, so the card can be drawn under what it holds
        cv = keep;
        if (cv != null) {
            card(24, top, 366, end, 24);
            summary(top);
        }
        float needed = end + 14 + 14 + 12 + 14 + 40;
        if (cv == null) return needed;
        float hd = H / u;
        float hintTop = hd - 24 - 14 - 12 - 14 - 12;
        if (lockTop <= 0f) {   // a locked phone has nothing to tap
            text(Lang.tr("Tap for the full report"), 195, hintTop, 14, 12, lk.muted, REG, Paint.Align.CENTER, 0f);
            chevronDown(195, hintTop + 21);
        }
        text("© 2026  |  Developed by Code Avirata", 195, hintTop + 24, 14, 11, alpha(lk.muted, 0.8f), REG, Paint.Align.CENTER, 0f);
        return needed;
    }

    /** 6h 45m: a length of time the short way, as the design writes it. */
    private static String compact(long ms) {
        long m = Math.max(0, (ms + 59999L) / 60000L);
        return m >= 60 ? (m / 60) + "h " + (m % 60) + "m" : m + "m";
    }

    private void hairline(float l, float r, float y) {
        if (cv == null) return;
        fresh();
        p.setColor(lk.line);
        cv.drawRect(X(l), Y(y), X(r), Y(y) + Math.max(1f, u), p);
    }

    private void chevronDown(float cx, float cy) {
        if (cv == null) return;
        path.reset();
        path.moveTo(X(cx - 5), Y(cy - 2));
        path.lineTo(X(cx), Y(cy + 3));
        path.lineTo(X(cx + 5), Y(cy - 2));
        fresh();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f * u);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(lk.muted);
        cv.drawPath(path, p);
    }

    /** The big light clock on the left, and on the right how long the night has left and when the alarm rings. */
    private void header(float y) {
        ZonedDateTime t = Instant.ofEpochMilli(now).atZone(zone);
        String date = t.format(DateTimeFormatter.ofPattern("EEEE d MMM", Lang.locale()));
        if (lockTop > 0f) {
            // only the night, on one line: the phone writes the time and the date itself
            String night = Lang.tr("Sleep") + " · " + compact(win.endMs - now) + " " + Lang.tr("left");
            String wake = Lang.tr("Wake") + " " + clockText(win.endMs).toUpperCase(Locale.ROOT);
            moon(X(28), Y(y + 6), 14 * u);
            text(night, 48, y + 4, 18, 13, lk.ink, REG, Paint.Align.LEFT, 0f);
            float room = measure(wake, 13, REG, 0f);
            bell(362 - room - 6 - 16, y + 4);
            text(wake, 362, y + 4, 18, 13, lk.muted, REG, Paint.Align.RIGHT, 0f);
            return;
        }
        if (win.clock) {
            String full = Routine.formatTime(t.getHour() * 60 + t.getMinute(), win.h24);
            int sp = full.indexOf(' ');
            String digits = sp > 0 ? full.substring(0, sp) : full;
            String ap = sp > 0 ? full.substring(sp + 1).toLowerCase(Locale.ROOT) : null;
            setText(56, LIGHT, -0.03f);
            tp.setFontFeatureSettings("tnum");
            Paint.FontMetrics fm = tp.getFontMetrics();
            float base = Y(y) + (Y(60) - (fm.descent - fm.ascent)) / 2f - fm.ascent;
            float dw = textAt(digits, 24, base, lk.ink, Paint.Align.LEFT);
            tp.setFontFeatureSettings(null);
            if (ap != null) {
                setText(18, REG, 0f);
                textAt(ap, 24 + dw + 6, base, lk.muted, Paint.Align.LEFT);
            }
            text(date, 24, y + 64, 18, 15, lk.muted, REG, Paint.Align.LEFT, 0f);
        } else {
            text(date, 24, y + 14, 40, 30, lk.ink, LIGHT, Paint.Align.LEFT, -0.02f);
        }
        // right: "☾ Sleep · 6h 45m left" and "🔔 Wake 05:30 AM"
        String night = Lang.tr("Sleep") + " · " + compact(win.endMs - now) + " " + Lang.tr("left");
        String wake = Lang.tr("Wake") + " " + clockText(win.endMs).toUpperCase(Locale.ROOT);
        float nw = measure(night, 13, REG, 0f);
        float ww = measure(wake, 13, REG, 0f);
        moon(X(366 - nw - 6 - 14), Y(y + 6), 14 * u);
        text(night, 366, y + 4, 18, 13, lk.ink, REG, Paint.Align.RIGHT, 0f);
        bell(366 - ww - 6 - 16, y + 30);
        text(wake, 366, y + 30, 18, 13, lk.muted, REG, Paint.Align.RIGHT, 0f);
    }

    /**
     * What the glass card holds, drawn from {@code top} (or only measured while there is no canvas). Returns the y of the card's bottom.
     * It reads "Day summary", the score on a ticked arc, the three marks beside each other, the day's slots as a ribbon, the apps used
     * most, social media and calls, and one line for tomorrow.
     */
    private float summary(float top) {
        final float l = 44, r = 346, w = r - l;
        float y = top + 20;
        text(Lang.tr("DAY SUMMARY"), l, y, 14, 11, lk.muted, MED, Paint.Align.LEFT, 0.12f);
        y += 14 + 12;
        if (d == null) {
            text(Lang.tr("Putting your day together…"), l, y, 20, 14, lk.muted, REG, Paint.Align.LEFT, 0f);
            return y + 20 + 20;
        }
        // the score: a ticked arc on the left, the number and its words beside it
        gauge(l + 34, y + 34, 32, d.score);
        text(Lang.tr("Day Score"), l + 84, y + 6, 16, 13, lk.muted, REG, Paint.Align.LEFT, 0f);
        float vw = text(d.score < 0 ? "—" : String.valueOf(d.score), l + 84, y + 22, 40, 36, d.score < 0 ? lk.muted : tone(d.score), LIGHT, Paint.Align.LEFT, 0f);
        if (d.score >= 0) text("/ 100", l + 84 + vw + 6, y + 36, 18, 13, lk.muted, REG, Paint.Align.LEFT, 0f);
        if (d.score >= 0 && !d.grade.isEmpty()) {
            String g = Lang.tr(d.grade);
            float gw = measure(g, 12, MED, 0f);
            if (cv != null) {
                fresh();
                p.setColor(tone(d.score));
                cv.drawCircle(X(r - gw - 12), Y(y + 15), 3.2f * u, p);
            }
            text(g, r, y + 7, 16, 12, tone(d.score), MED, Paint.Align.RIGHT, 0f);
        }
        y += 76;
        hairline(l, r, y);
        y += 14;
        // plan kept, focus, sleep: three columns with a slim bar each, a hairline between them
        String[] label = {Lang.tr("Plan"), Lang.tr("Focus"), Lang.tr("Sleep")};
        int[] value = {d.plan, d.focus, d.sleep};
        float cw = w / 3f;
        for (int i = 0; i < 3; i++) {
            float cx = l + cw * i + (i == 0 ? 0 : 12);
            float inner = cw - (i == 0 ? 12 : 24) ;
            if (i > 0) hairline2(l + cw * i, y, y + 52);
            text(label[i], cx, y, 14, 12, lk.muted, REG, Paint.Align.LEFT, 0f);
            int v = value[i];
            text(v < 0 ? "—" : v + "%", cx, y + 16, 26, 22, v < 0 ? lk.muted : tone(v), LIGHT, Paint.Align.LEFT, 0f);
            if (cv != null) {
                fresh();
                p.setColor(lk.line);
                roundRect(cx, y + 47, cx + inner, y + 50, 2, p);
                if (v > 0) {
                    fresh();
                    p.setColor(tone(v));
                    roundRect(cx, y + 47, cx + inner * Math.min(100, v) / 100f, y + 50, 2, p);
                }
            }
        }
        y += 52 + 14;
        hairline(l, r, y);
        y += 14;
        // today's slots: one capsule for each slot, as wide as the slot was long, then what became of them
        text(Lang.tr("Today's slots"), l, y, 16, 13, lk.ink, MED, Paint.Align.LEFT, 0f);
        if (d.endMs > d.startMs && d.startMs > 0) {
            text(clockText(d.startMs) + " – " + clockText(d.endMs), r, y, 16, 12, lk.muted, REG, Paint.Align.RIGHT, 0f);
        }
        y += 16 + 8;
        float span = Math.max(1, d.endMs - d.startMs);
        for (SleepReport.Seg sg : d.segs) {
            float left = l + (sg.startMs - d.startMs) / span * w;
            float sw = Math.max(3f, (sg.endMs - sg.startMs) / span * w - 2f);
            segment(left, y, sw, sg, 14);
        }
        y += 14 + 8;
        y = legendRow(l, r, y);
        y += 14;
        hairline(l, r, y);
        y += 14;
        if (!d.phoneKnown) {
            List<String> lines = wrap(Lang.tr("Phone use is not being read, so focus, most used apps, social media and calls are left out. Turn on Usage access in Settings to see them."), w, w, 12, REG, 5);
            for (int i = 0; i < lines.size(); i++) text(lines.get(i), l, y + 17 * i, 17, 12, lk.muted, REG, Paint.Align.LEFT, 0f);
            y += lines.size() * 17 + 6;
        } else {
            text(Lang.tr("Top apps used"), l, y, 16, 13, lk.ink, MED, Paint.Align.LEFT, 0f);
            y += 16 + 8;
            if (d.top.isEmpty()) {
                text(Lang.tr("No apps used yet today"), l, y, 18, 13, lk.muted, REG, Paint.Align.LEFT, 0f);
                y += 18 + 6;
            } else {
                long most = 1;
                for (SleepReport.App a : d.top) most = Math.max(most, a.ms);
                int[] cols = {lk.k[0], lk.k[3], lk.k[4]};
                for (int i = 0; i < d.top.size(); i++) {
                    SleepReport.App a = d.top.get(i);
                    text(fit(a.name, 96, 13, REG, 0f), l, y, 18, 13, lk.ink, REG, Paint.Align.LEFT, 0f);
                    text(dur(a.ms), r, y, 18, 12, lk.muted, REG, Paint.Align.RIGHT, 0f);
                    if (cv != null) {
                        fresh();
                        p.setColor(lk.line);
                        roundRect(l + 112, y + 7, r - 56, y + 11, 2, p);
                        fresh();
                        p.setColor(cols[i % cols.length]);
                        roundRect(l + 112, y + 7, l + 112 + (r - 56 - l - 112) * a.ms / (float) most, y + 11, 2, p);
                    }
                    y += 18 + 8;
                }
                y += 2;
            }
            // social media and calls, side by side as outlined pills
            float pw = (w - 10) / 2f;
            pill(l, y, pw, Lang.tr("Social media"), d.socialMs > 0 ? compact(d.socialMs) : "0m");
            pill(l + pw + 10, y, pw, Lang.tr("Calls"), compact(d.callsMs));
            y += 34 + 14;
        }
        // one line for tomorrow, in an inset bar
        if (!d.tip.isEmpty()) {
            List<String> tip = wrap(Lang.tr("Tip") + ": " + d.tip, w - 44, w - 44, 12.5f, REG, 3);
            float bh = 20 + tip.size() * 17;
            if (cv != null) {
                fresh();
                p.setColor(alpha(lk.ink, 0.06f));
                roundRect(l, y, r, y + bh, 14, p);
                moon(X(l + 14), Y(y + bh / 2f - 7), 14 * u);
                for (int i = 0; i < tip.size(); i++) text(tip.get(i), l + 38, y + 10 + 17 * i, 17, 12.5f, lk.ink, REG, Paint.Align.LEFT, 0f);
            }
            y += bh + 14;
        }
        return y + 6;
    }

    private void hairline2(float x, float y0, float y1) {
        if (cv == null) return;
        fresh();
        p.setColor(lk.line);
        cv.drawRect(X(x), Y(y0), X(x) + Math.max(1f, u), Y(y1), p);
    }

    /** An outlined pill: the name on the left, the time on the right. */
    private void pill(float x, float y, float w, String name, String value) {
        if (cv != null) {
            fresh();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, u));
            p.setColor(lk.line);
            roundRect(x + 0.5f, y + 0.5f, x + w - 0.5f, y + 33.5f, 17, p);
        }
        text(fit(name, w - 62, 12, REG, 0f), x + 14, y + 8, 18, 12, lk.muted, REG, Paint.Align.LEFT, 0f);
        text(value, x + w - 14, y + 8, 18, 12, lk.ink, MED, Paint.Align.RIGHT, 0f);
    }

    /** The score as an arc of small ticks, open at the bottom, with the part that was earned in the accent. */
    private void gauge(float cx, float cy, float rad, int score) {
        if (cv == null) return;
        int n = 36;
        float sweep = 270f, start = 135f;
        fresh();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.2f * u);
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(start + sweep * i / n);
            float x1 = X(cx) + (float) Math.cos(a) * rad * u, y1 = Y(cy) + (float) Math.sin(a) * rad * u;
            float x2 = X(cx) + (float) Math.cos(a) * (rad - 6) * u, y2 = Y(cy) + (float) Math.sin(a) * (rad - 6) * u;
            boolean on = score >= 0 && i / (float) n <= score / 100f;
            p.setColor(on ? tone(score) : lk.line);
            cv.drawLine(x1, y1, x2, y2, p);
        }
        rect.set(X(cx - rad + 10), Y(cy - rad + 10), X(cx + rad - 10), Y(cy + rad - 10));
        if (score >= 0) {
            p.setStrokeWidth(4f * u);
            p.setColor(alpha(tone(score), 0.9f));
            cv.drawArc(rect, start, sweep * Math.min(100, score) / 100f, false, p);
        }
    }

    /** What became of the slots, in a row: kept, changed, skipped (and no answer, when there is one). Returns the y under it. */
    private float legendRow(float l, float r, float y) {
        if (d.total == 0) return y;
        String[] name = {d.kept + " " + Lang.tr("kept"), d.changed + " " + Lang.tr("changed"), d.off + " " + Lang.tr("skipped"), d.noAnswer + " " + Lang.tr("no answer")};
        int[] count = {d.kept, d.changed, d.off, d.noAnswer};
        float x = l, top = y;
        for (int i = 0; i < 4; i++) {
            if (i > 0 && count[i] == 0) continue;
            float tw = measure(name[i], 12, REG, 0f);
            float itemW = 14 + 7 + tw;
            if (x > l && x + itemW > r) {
                x = l;
                top += 14 + 6;
            }
            if (cv != null) {
                if (i == 2 || i == 3) outline(x, top + 3, 8, 8, 4, i == 2 ? lk.muted : lk.k[2], i == 2);
                else {
                    fresh();
                    p.setColor(i == 0 ? lk.accent : AMBER);
                    cv.drawCircle(X(x + 4), Y(top + 7), 4 * u, p);
                }
            }
            text(name[i], x + 14, top, 14, 12, lk.muted, REG, Paint.Align.LEFT, 0f);
            x += itemW + 16;
        }
        return top + 14;
    }

    private void segment(float left, float top, float w, SleepReport.Seg s, float h) {
        if (cv == null) return;
        int col = lk.k[Math.max(0, Math.min(4, s.kind))];
        float rad = h / 2f;
        if (s.status == DayReport.SKIPPED) {
            outline(left, top, w, h, rad, lk.muted, true);
        } else if (s.status == DayReport.UNANSWERED) {
            outline(left, top, w, h, rad, lk.k[2], false);
        } else {
            fresh();
            p.setColor(s.status == DayReport.UNTRACKED ? alpha(col, 0.4f) : col);
            roundRect(left, top, left + w, top + h, rad, p);
            if (s.status != DayReport.UNTRACKED) {
                fresh();
                p.setShader(new LinearGradient(0, Y(top), 0, Y(top + h * 0.62f), alpha(0xFFFFFFFF, 0.20f), alpha(0xFFFFFFFF, 0f), Shader.TileMode.CLAMP));
                roundRect(left, top, left + w, top + h, rad, p);
            }
            if (s.status == DayReport.CHANGED) {
                // changed: a bar of amber along the top, cut to the capsule's shape
                cv.save();
                rect.set(X(left), Y(top), X(left + w), Y(top + h));
                path.reset();
                path.addRoundRect(rect, rad * u, rad * u, Path.Direction.CW);
                cv.clipPath(path);
                fresh();
                p.setColor(AMBER);
                cv.drawRect(X(left), Y(top), X(left + w), Y(top + 3), p);
                cv.restore();
            }
        }
    }

    /** A capsule with only an outline: dashed for a slot taken off, dotted for one nobody answered. */
    private void outline(float left, float top, float w, float h, float rad, int color, boolean dashed) {
        fresh();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * u);
        p.setColor(color);
        if (dashed) {
            p.setPathEffect(new DashPathEffect(new float[]{4 * u, 3 * u}, 0));
        } else {
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setPathEffect(new DashPathEffect(new float[]{0.01f, 3.2f * u}, 0));
        }
        roundRect(left + 0.75f, top + 0.75f, left + w - 0.75f, top + h - 0.75f, rad, p);
    }









    private void strokeIcon(int color, float k) {
        fresh();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f * k);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        cv.drawPath(path, p);
    }


    private void bell(float x, float y) {
        if (cv == null) return;
        float k = 16 * u / 24f;
        float ox = X(x), oy = Y(y);
        path.reset();
        path.moveTo(ox + 18 * k, oy + 8 * k);
        rect.set(ox + 6 * k, oy + 2 * k, ox + 18 * k, oy + 14 * k);
        path.arcTo(rect, 0f, -180f);
        path.cubicTo(ox + 6 * k, oy + 15 * k, ox + 3 * k, oy + 17 * k, ox + 3 * k, oy + 17 * k);
        path.lineTo(ox + 21 * k, oy + 17 * k);
        path.cubicTo(ox + 21 * k, oy + 17 * k, ox + 18 * k, oy + 15 * k, ox + 18 * k, oy + 8 * k);
        path.moveTo(ox + 13.7f * k, oy + 21 * k);
        rect.set(ox + 10 * k, oy + 17.95f * k, ox + 14 * k, oy + 21.95f * k);
        path.arcTo(rect, 31.7f, 116.6f);
        strokeIcon(lk.muted, k);
    }

    /** Dusk hills: a glow behind three ridges and a mist between them, at the bottom of the screen. */
    private void hills() {
        float top = H - 250 * u;
        float kx = W / 390f;
        // the glow
        cv.save();
        cv.clipRect(-40 * u, H - 370 * u, W + 40 * u, H - 90 * u);
        cv.translate(W / 2f, H - 90 * u);
        cv.scale(1f, 1.19f);
        float rad = (W / 2f + 40 * u) * 1.414f;
        fresh();
        p.setShader(new RadialGradient(0, 0, rad, new int[]{alpha(lk.accent, 0x55 / 255f), alpha(lk.accent, 0f)}, new float[]{0f, 0.7f}, Shader.TileMode.CLAMP));
        cv.drawCircle(0, 0, rad, p);
        cv.restore();
        ridge(kx, top, new float[]{0, 118, 55, 86, 112, 108, 172, 84, 232, 60, 296, 66, 390, 100}, mix(lk.bg, lk.accent, 0.2f));
        // the mist between the far and the middle ridge
        fresh();
        p.setShader(new LinearGradient(0, top + 120 * u, 0, top + 166 * u, new int[]{alpha(lk.accent, 0f), alpha(lk.accent, 0.3f), alpha(lk.accent, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        cv.drawRect(0, top + 120 * u, W, top + 166 * u, p);
        ridge(kx, top, new float[]{0, 150, 70, 122, 140, 160, 220, 128, 300, 96, 336, 118, 390, 140}, mix(lk.bg, 0xFF000000, 0.32f));
        ridge(kx, top, new float[]{0, 188, 84, 168, 150, 194, 232, 170, 314, 146, 346, 164, 390, 180}, mix(lk.bg, 0xFF000000, 0.62f));
    }

    private void ridge(float kx, float top, float[] n, int color) {
        path.reset();
        path.moveTo(n[0] * kx, top + n[1] * u);
        path.cubicTo(n[2] * kx, top + n[3] * u, n[4] * kx, top + n[5] * u, n[6] * kx, top + n[7] * u);
        path.cubicTo(n[8] * kx, top + n[9] * u, n[10] * kx, top + n[11] * u, n[12] * kx, top + n[13] * u);
        path.lineTo(W, H);
        path.lineTo(0, H);
        path.close();
        fresh();
        p.setColor(color);
        cv.drawPath(path, p);
    }
}
