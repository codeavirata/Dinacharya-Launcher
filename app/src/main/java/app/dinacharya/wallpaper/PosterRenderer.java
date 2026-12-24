package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Draws the day poster. The wallpaper and the preview in the setup screen both use it.
 * All sizes are in "design units": 1 unit = screen width / 1080.
 */
final class PosterRenderer {
    /** Room kept free under the day for a button of the home screen, in units of a screen {@link DaySky#W} wide. */
    float footRoom;
    /** The height of the navigation bar of the phone, as a part of the width of the screen (see {@link Insets#noteBar}). */
    float barShare;
    /**
     * More than 0 when the phone is locked: the clock of the phone stands over the poster then, so the poster leaves out its own time and date
     * (and the arc of the sun), and the day begins this far down the screen (a part of its height).
     */
    float lockTop;
    /** The sky of this minute, which the wallpapers of the looks are drawn from; null draws them as they always were. */
    SkyNow sky;
    /** The weather in words ("Rain 20°"), already in the person's language, or null. */
    String skyWords;


    private static final class Palette {
        final int bg, card, ink, muted, line, accent, accentInk;
        final int[] k, t;

        Palette(int bg, int card, int ink, int muted, int line, int accent, int accentInk, int[] k, int[] t) {
            this.bg = bg;
            this.card = card;
            this.ink = ink;
            this.muted = muted;
            this.line = line;
            this.accent = accent;
            this.accentInk = accentInk;
            this.k = k;
            this.t = t;
        }
    }

    // Order matches Routine kinds: task, rest, meal, personal, sleep.
    private static final Palette TEAL_LIGHT = new Palette(
            0xFFF3F7F6, 0xFFFFFFFF, 0xFF10201E, 0xFF587270, 0xFFCFDCDA, 0xFF0E7C7B, 0xFFFFFFFF,
            new int[]{0xFF0E7C7B, 0xFFC98A12, 0xFFC4553B, 0xFF4A6C94, 0xFF404685},
            new int[]{0xFFDDF0EE, 0xFFFBEFD3, 0xFFF8E1DA, 0xFFE0E9F3, 0xFFE3E4F2});
    private static final Palette TEAL_NIGHT = new Palette(
            0xFF0C1716, 0xFF142524, 0xFFE8F2F0, 0xFF8FA8A5, 0xFF274340, 0xFF3CC0BC, 0xFF06201F,
            new int[]{0xFF3CC0BC, 0xFFEDB84A, 0xFFE58A72, 0xFF86A9D2, 0xFF9A9FE0},
            new int[]{0xFF12302F, 0xFF33290F, 0xFF3A1F18, 0xFF1A2B3F, 0xFF1E2142});

    private static final Palette SUNSET_LIGHT = make(
            0xFFFBF3EA, 0xFFFFFFFF, 0xFF2A1810, 0xFF8A6A5C, 0xFFEBD8C9, 0xFFD4552B, 0xFFFFFFFF,
            new int[]{0xFFD4552B, 0xFFD99A1E, 0xFFB0305A, 0xFF7A5BA6, 0xFF4B3F86}, false);
    private static final Palette SUNSET_NIGHT = make(
            0xFF1B120E, 0xFF2A1C16, 0xFFF8EBE1, 0xFFBA9C8C, 0xFF48342B, 0xFFFF8E5E, 0xFF2A1208,
            new int[]{0xFFFF8E5E, 0xFFF2BC52, 0xFFEF6F95, 0xFFB59BE0, 0xFF9C94E6}, true);
    private static final Palette OCEAN_LIGHT = make(
            0xFFF0F5FB, 0xFFFFFFFF, 0xFF0D1C30, 0xFF5B7089, 0xFFD2DEEB, 0xFF1769C2, 0xFFFFFFFF,
            new int[]{0xFF1769C2, 0xFFE0952B, 0xFFD9573F, 0xFF1F9487, 0xFF3B3A9B}, false);
    private static final Palette OCEAN_NIGHT = make(
            0xFF08111F, 0xFF0F1C31, 0xFFE5EEF9, 0xFF8CA4C2, 0xFF20375A, 0xFF5BAAFF, 0xFF06182E,
            new int[]{0xFF5BAAFF, 0xFFF0B050, 0xFFF08A74, 0xFF4FCDBB, 0xFF9496F0}, true);
    private static final Palette GRAPHITE_LIGHT = make(
            0xFFF3F3F1, 0xFFFFFFFF, 0xFF181818, 0xFF6A6A68, 0xFFDCDCD8, 0xFF2B2B2B, 0xFFFFFFFF,
            new int[]{0xFF2B3440, 0xFFA17C2F, 0xFF9C4A3B, 0xFF4D6A78, 0xFF4A4C6B}, false);
    private static final Palette GRAPHITE_NIGHT = make(
            0xFF0E0E0F, 0xFF19191B, 0xFFEEEEEE, 0xFF9A9A98, 0xFF2E2E31, 0xFFE4E4E2, 0xFF111111,
            new int[]{0xFFB8C4D4, 0xFFD4B46A, 0xFFD98B7B, 0xFF8FB0C0, 0xFF9EA0C8}, true);

    // Indexed by Routine.PAL_*: light, then night.
    private static final Palette[][] PALETTES = {
            {TEAL_LIGHT, TEAL_NIGHT}, {SUNSET_LIGHT, SUNSET_NIGHT}, {OCEAN_LIGHT, OCEAN_NIGHT}, {GRAPHITE_LIGHT, GRAPHITE_NIGHT}};

    /** Builds a palette, working out the soft background of each kind from its colour. */
    private static Palette make(int bg, int card, int ink, int muted, int line, int accent, int accentInk,
                                int[] k, boolean night) {
        int[] t = new int[k.length];
        for (int i = 0; i < k.length; i++) t[i] = night ? mix(k[i], bg, 0.80f) : mix(k[i], 0xFFFFFFFF, 0.86f);
        return new Palette(bg, card, ink, muted, line, accent, accentInk, k, t);
    }

    /**
     * Behind the clock of the phone on a light look: a dusk in the look's own colour that is gone where the day begins. Phones write the clock
     * and the icons of the lock screen in white over a live wallpaper, and white cannot be read on a light sky.
     */
    private void lockShade(Canvas c, float w, float h, int tint) {
        final float end = h * lockTop;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, end, new int[]{DaySky.alpha(tint, 0.80f), DaySky.alpha(tint, 0.66f), DaySky.alpha(tint, 0f)},
                new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, end, p);
        p.setShader(null);
    }

    /** How many slots the older looks show on the lock screen: the one going on and the next ones, at a size that can be read. */
    private static final int LOCK_ROWS = 7;

    /** The part of the day that is shown under the clock of a locked phone. */
    private static Routine.Schedule lockedDay(Routine.Schedule sc, int cur, int tt) {
        final int n = sc.slots.size();
        int from = cur;
        if (from < 0) {
            from = Math.max(0, n - 1);
            for (int i = 0; i < n; i++) {
                if (sc.slots.get(i).start > tt) {
                    from = i;
                    break;
                }
            }
        }
        Routine.Schedule out = new Routine.Schedule();
        out.start = sc.start;
        out.total = sc.total;
        out.mode = sc.mode;
        out.firstTaskStart = sc.firstTaskStart;
        out.bedStart = sc.bedStart;
        out.hasSleep = sc.hasSleep;
        System.arraycopy(sc.byKind, 0, out.byKind, 0, out.byKind.length);
        for (int i = from; i < Math.min(n, from + LOCK_ROWS); i++) out.slots.add(sc.slots.get(i));
        return out;
    }

    /** Blends colour a toward colour b: 0 gives a, 1 gives b. */
    private static int mix(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static Palette palette(int id, boolean night) {
        int i = (id >= 0 && id < PALETTES.length) ? id : 0;
        return PALETTES[i][night ? 1 : 0];
    }

    /**
     * Colours for the theme picker: background, ink, accent, then the five kind colours.
     * Used by the setup screen so its swatches match the wallpaper exactly.
     */
    static int[] swatch(int paletteId, boolean night) {
        Palette p = palette(paletteId, night);
        return new int[]{p.bg, p.ink, p.accent, p.k[0], p.k[1], p.k[2], p.k[3], p.k[4]};
    }

    private static final Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    private static final Typeface BLACK = Typeface.create("sans-serif-black", Typeface.NORMAL);
    private static final Typeface MONO = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL);
    private static final Typeface MONO_B = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);

    private static final float GAP = 8f;
    private static final float MIN_SCALE = 0.7f;
    private static final float MAX_SCALE = 1.2f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    {
        tp.setFontFeatureSettings("tnum");   // every clock, duration and percentage on the poster has digits of one width, so none of them jitters
    }
    private final RectF rect = new RectF();
    private final RectF rect2 = new RectF();
    private final Path path = new Path();
    private final Path cut = new Path();

    /** The to-do list and break of the slot going on, for the list that is being drawn (see {@link #drawLive}). */
    private PosterExtras.Now live = PosterExtras.NOTHING;
    /** How many to-do lines the current card has in the list being drawn (0 when none). */
    private int curLines;
    private static final float TODO_LINE = 34f;
    private static final int MAX_TODO_LINES = 8;
    /** Which page of a long to-do list is showing (it moves on every {@link Todos#PAGE_MS}). */
    private long liveTick;
    /** Whether the list drawn last was longer than its lines, so it keeps moving and the screen has to be redrawn soon. */
    private boolean scrolling;
    private static final float TODO_COMFORT_SCALE = 0.85f;

    /** The colour of other phone use on the poster: the same on every theme, since it is a warning. */
    private static final int WARN = 0xFFE5604F;
    private static final int MAX_USE_LINES = 3;
    private static final int USE_SUMMARY = 0, USE_STRETCH = 1, USE_GOOD = 2;

    /** One line of the phone-use block of the current card. */
    private static final class UseLine {
        final int type;
        /** For a summary or a good line: the whole text (translated as one piece). For a stretch: the times and the app. */
        final String text;
        /** For a stretch: how long it lasted. */
        final long ms;

        UseLine(int type, String text, long ms) {
            this.type = type;
            this.text = text;
            this.ms = ms;
        }
    }

    /** The phone-use lines of the current card in the list being drawn, and how many of them it has room for. */
    private final java.util.List<UseLine> useLines = new java.util.ArrayList<>();
    private int curUse;
    private long drawNowMs;

    // ------------------------------------------------------------------ entry point

    /**
     * @param day the day as it stands now: the saved routine with any temporary changes already applied
     *          (see {@link Plan#resolve}). The clock and date come from nowMs.
     */
    void draw(Canvas c, int w, int h, Plan.DayPlan day, long nowMs, boolean night, ScreenTime.Result screen) {
        draw(c, w, h, day, null, nowMs, night, screen);
    }

    /**
     * Draws the poster for {@code nowMs} from the saved routine: finds the running day and, between midnight and the
     * next wake-up time, the scroll from the old day to the new one.
     */
    void drawLive(Canvas c, int w, int h, Routine base, Overrides ov, long nowMs, ZoneId zone, boolean night,
                  ScreenTime.Result screen) {
        drawLive(c, w, h, base, ov, nowMs, zone, night, screen, PosterExtras.NONE);
    }

    /** Same, with the to-do list of the slot that is going on and a note while a break is on. */
    void drawLive(Canvas c, int w, int h, Routine base, Overrides ov, long nowMs, ZoneId zone, boolean night,
                  ScreenTime.Result screen, PosterExtras extras) {
        Plan.DayPlan saved = Plan.resolve(base, ov, nowMs, zone);
        // the day as it is going: a start put off, breaks, the slot before carried on, a slot finished early, the day off
        Plan.DayPlan day = extras == null ? saved : extras.live(saved, nowMs);
        live = extras == null ? PosterExtras.NOTHING : extras.at(day, nowMs, zone);
        liveTick = nowMs / Todos.PAGE_MS;
        scrolling = false;
        cardSet = false;
        try {
            draw(c, w, h, day, Plan.transition(base, ov, saved, nowMs, zone), nowMs, night, screen);
        } finally {
            live = PosterExtras.NOTHING;
        }
    }

    /**
     * @param change when not null, the old day (day) scrolls up and out of the list area while the next one rises into it
     */
    void draw(Canvas c, int w, int h, Plan.DayPlan day, Plan.Transition change, long nowMs, boolean night,
              ScreenTime.Result screen) {
        Routine r = day.routine;
        Palette pal = palette(r.palette, night);
        float u = w / 1080f;
        drawNowMs = nowMs;
        buildUse(r.fmt24);

        // The home screen of one of the three themes (see Looks).
        if (themed) {
            drawTheme(c, w, h, day, change, nowMs, screen);
            return;
        }
        // Fluid Horizon (free): twilight, a frosted card for the slot going on and the 24-hour line down the edge, or the sun arc.
        if (style == DaySky.FLUID) {
            drawFluid(c, w, h, day, change, nowMs, night, screen);
            return;
        }
        // Day sky and Scenic (Pro): the same day on a live background. Simple, below, is the flat poster as it always was.
        if (style != DaySky.SIMPLE) {
            drawSky(c, w, h, day, change, nowMs, night, screen);
            return;
        }

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMs);

        background(c, w, h, pal);
        // Past the halfway point of the scroll the wake, first task and bed times in the header are the new day's.
        Plan.DayPlan head = (change != null && change.progress >= 0.5f) ? change.to : day;
        final boolean locked = lockTop > 0f;
        if (locked && !night) lockShade(c, w, h, mix(pal.accent, 0xFF000000, 0.62f));
        float listTop = locked ? h * lockTop : header(c, w, u, h * r.topPct / 100f, pal, head.sc, r, cal, screen, head.adjusted);
        float bottom = h - h * r.bottomPct / 100f - footRoom * w / DaySky.W;
        float markY = bottom - 22 * u;
        if (r.showMark) bottom -= 58 * u;
        if (change == null) {
            float end = list(c, w, u, listTop, bottom, pal, day.sc, r, day.cur, day.tt, true);
            boolean hills = scene(c, w, end + 20 * u, bottom, h, cal.get(Calendar.HOUR_OF_DAY), pal, false, day.sc, day.tt, r.fmt24);
            // The credit goes on last, so the hills do not cover it; over the hills it is light.
            if (r.showMark) mark(c, w, u, markY, hills ? new Palette(pal.bg, pal.card, 0xFFFFFFFF, 0xCCFFFFFF, pal.line, pal.accent, pal.accentInk, pal.k, pal.t) : pal);
            return;
        }
        if (r.showMark) mark(c, w, u, markY, pal);
        // The old schedule goes up and out under the header; the new one comes up from below and, by the wake-up time,
        // fills the list area exactly where the new day will be drawn.
        float span = (bottom - listTop) + 24 * u;
        float shift = change.progress * span;
        int keep = c.save();
        c.clipRect(0, listTop - 8 * u, w, bottom + 8 * u);
        c.save();
        c.translate(0, -shift);
        list(c, w, u, listTop, bottom, pal, day.sc, r, day.cur, day.tt, true);
        c.restore();
        c.save();
        c.translate(0, span - shift);
        Plan.DayPlan nx = change.to;
        list(c, w, u, listTop, bottom, pal, nx.sc, nx.routine, nx.cur, nx.tt, false);
        c.restore();
        c.restoreToCount(keep);
    }

    /**
     * The small credit under the list, on one line: "© 2026 | Developed by Code Avirata". The year and the words are quiet, a hairline in the
     * accent colour stands between them and the name is a little stronger. It shrinks, never wraps, when the screen is narrow.
     */
    private void mark(Canvas c, int w, float u, float cy, Palette pal) {
        final String year = "© 2026", by = "Developed by", who = "Code Avirata";
        float size = 21 * u;
        float gap = 17 * u;
        float space = 7 * u;
        float bar = 2 * u;
        float natural = plain(null, year, 0, 0, size, 0, MED, 0.04f) + gap + bar + gap
                + plain(null, by, 0, 0, size, 0, REG, 0.04f) + space + plain(null, who, 0, 0, size, 0, BOLD, 0.1f);
        float room = w - 112 * u;
        float s = natural > room ? room / natural : 1f;
        size *= s;
        gap *= s;
        space *= s;
        bar *= s;
        float total = plain(null, year, 0, 0, size, 0, MED, 0.04f) + gap + bar + gap
                + plain(null, by, 0, 0, size, 0, REG, 0.04f) + space + plain(null, who, 0, 0, size, 0, BOLD, 0.1f);
        float x = (w - total) / 2f;
        float base = cy + 0.36f * size;
        int quiet = (pal.muted & 0x00FFFFFF) | 0xCC000000;
        int strong = (pal.ink & 0x00FFFFFF) | 0xE6000000;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        x += plain(c, year, x, base, size, quiet, MED, 0.04f) + gap;
        p.setColor((pal.accent & 0x00FFFFFF) | 0xB3000000);
        c.drawRect(x, cy - 0.5f * size, x + bar, cy + 0.5f * size, p);
        x += bar + gap;
        x += plain(c, by, x, base, size, quiet, REG, 0.04f) + space;
        plain(c, who, x, base, size, strong, BOLD, 0.1f);
    }

    // ------------------------------------------------------------------ background and header

    private void background(Canvas c, int w, int h, Palette pal) {
        c.drawColor(pal.bg);
        int clear = pal.accent & 0x00FFFFFF;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(w * 0.9f, h * 0.03f, w * 0.95f, clear | 0x3A000000, clear, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    private float header(Canvas c, int w, float u, float top, Palette pal, Routine.Schedule sc, Routine r,
                         Calendar cal, ScreenTime.Result screen, boolean adjusted) {
        float m = 56 * u;
        float right = w - m;
        Locale loc = Lang.locale();
        String weekday = new SimpleDateFormat("EEEE", loc).format(cal.getTime()).toUpperCase(loc);
        String dayNum = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
        String month = new SimpleDateFormat("MMMM", loc).format(cal.getTime());
        String year = String.valueOf(cal.get(Calendar.YEAR));
        float baseline = top + 190 * u;

        // Clock text, if shown.
        String digits = null;
        String ap = null;
        if (r.showClock) {
            int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
            String full = Routine.formatTime(nowMin, r.fmt24);
            int sp = full.indexOf(' ');
            digits = sp > 0 ? full.substring(0, sp) : full;
            ap = sp > 0 ? full.substring(sp + 1) : null;
        }

        if (digits != null) {
            // Time on the left, date on the right.
            float apW = ap != null ? measure(ap, 38 * u, BOLD, 0.1f) : 0;
            float apGap = ap != null ? 14 * u : 0;
            float clockSize = 104 * u;
            float monthSize = 58 * u;
            float dayW = measure(dayNum, 176 * u, BLACK, -0.02f);
            float avail = w - 2 * m - 28 * u;
            // The date gives way a little first, then the clock, so the clock stays easy to read.
            while (dayW + 28 * u + Math.max(measure(month, monthSize, MED, 0f), measure(year, 42 * u, REG, 0.05f))
                    + measure(digits, clockSize, MED, -0.02f) + apW + apGap > avail && monthSize > 42 * u) {
                monthSize *= 0.94f;
            }
            while (dayW + 28 * u + Math.max(measure(month, monthSize, MED, 0f), measure(year, 42 * u, REG, 0.05f))
                    + measure(digits, clockSize, MED, -0.02f) + apW + apGap > avail && clockSize > 40 * u) {
                clockSize *= 0.94f;
            }
            float textW = Math.max(measure(month, monthSize, MED, 0f), measure(year, 42 * u, REG, 0.05f));
            text(c, weekday, right, top + 34 * u, 34 * u, pal.accent, BOLD, Paint.Align.RIGHT, 0.22f);
            text(c, year, right, baseline, 42 * u, pal.muted, REG, Paint.Align.RIGHT, 0.05f);
            text(c, month, right, baseline - 64 * u, monthSize, pal.ink, MED, Paint.Align.RIGHT, 0f);
            text(c, dayNum, right - textW - 28 * u, baseline, 176 * u, pal.ink, BLACK, Paint.Align.RIGHT, -0.02f);

            float x = m;
            float dw = text(c, digits, x, baseline, clockSize, pal.ink, MED, Paint.Align.LEFT, -0.02f);
            if (ap != null) text(c, ap, x + dw + apGap, baseline, 38 * u, pal.accent, BOLD, Paint.Align.LEFT, 0.1f);
            float pillX = m;
            if (adjusted) pillX += pill(c, "ADJUSTED FOR TODAY", pillX, top + 34 * u, 24 * u, pal.k[Routine.REST], pal, false) + 12 * u;
            if (live.libraryEndMs > 0) pill(c, "LIBRARY MODE", pillX, top + 34 * u, 24 * u, pal.accent, pal, false);
        } else {
            // No clock: the date stays on the left, as before.
            text(c, weekday, m, top + 34 * u, 34 * u, pal.accent, BOLD, Paint.Align.LEFT, 0.22f);
            float dw = text(c, dayNum, m - 4 * u, baseline, 176 * u, pal.ink, BLACK, Paint.Align.LEFT, -0.02f);
            float mx = m + dw + 28 * u;
            text(c, month, mx, baseline - 64 * u, 58 * u, pal.ink, MED, Paint.Align.LEFT, 0f);
            text(c, year, mx, baseline, 42 * u, pal.muted, REG, Paint.Align.LEFT, 0.05f);
            float pillX = right;
            if (adjusted) pillX -= pill(c, "ADJUSTED FOR TODAY", pillX, top + 34 * u, 24 * u, pal.k[Routine.REST], pal, true) + 12 * u;
            if (live.libraryEndMs > 0) pill(c, "LIBRARY MODE", pillX, top + 34 * u, 24 * u, pal.accent, pal, true);
        }

        String first = sc.firstTaskStart >= 0 ? Routine.formatTime(sc.firstTaskStart, r.fmt24) : "none";
        String strip = "WAKE " + Routine.formatTime(sc.start, r.fmt24)
                + "   FIRST TASK " + first
                + "   " + (sc.hasSleep ? "BED " : "END ") + Routine.formatTime(sc.bedStart, r.fmt24);
        float size = 27 * u;
        float maxW = w - 2 * m;
        while (measure(strip, size, MED, 0.08f) > maxW && size > 12 * u) size *= 0.95f;
        float sy = baseline + 62 * u;
        text(c, strip, m, sy, size, pal.muted, MED, Paint.Align.LEFT, 0.08f);
        if (r.showScreen && screen != null) {
            return screenBlock(c, w, u, sy + 40 * u, pal, screen, cal.get(Calendar.HOUR_OF_DAY), r.fmt24);
        }
        return sy + 46 * u;
    }

    /**
     * A small rounded tag with letter-spaced capitals. The baseline is where the text sits; x is the
     * left edge, or the right edge when alignRight is true. Returns the tag's width.
     */
    private float pill(Canvas c, String label, float x, float baseline, float size, int color, Palette pal,
                       boolean alignRight) {
        float padX = size * 0.62f;
        float tw = measure(label, size, BOLD, 0.1f);
        float wTag = tw + 2 * padX;
        float left = alignRight ? x - wTag : x;
        rect.set(left, baseline - size * 1.18f, left + wTag, baseline + size * 0.48f);
        float rad = rect.height() / 2;
        p.setStyle(Paint.Style.FILL);
        p.setColor((color & 0x00FFFFFF) | 0x30000000);
        c.drawRoundRect(rect, rad, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, size * 0.07f));
        p.setColor((color & 0x00FFFFFF) | 0xB0000000);
        c.drawRoundRect(rect, rad, rad, p);
        text(c, label, left + padX, baseline, size, color, BOLD, Paint.Align.LEFT, 0.1f);
        return wTag;
    }

    /** "Phone use today": the total on the left and a bar for each hour of the day on the right. */
    private float screenBlock(Canvas c, int w, float u, float top, Palette pal, ScreenTime.Result s,
                              int nowHour, boolean h24) {
        float m = 56 * u;
        text(c, "PHONE TODAY", m, top + 22 * u, 24 * u, pal.muted, MED, Paint.Align.LEFT, 0.12f);
        int mins = (int) Math.round(s.totalMs / 60000.0);
        text(c, Routine.formatDuration(mins), m, top + 74 * u, 52 * u, pal.ink, MED, Paint.Align.LEFT, 0f);

        float x0 = m + 330 * u;
        float x1 = w - m;
        float gap = 4 * u;
        float bw = (x1 - x0 - gap * 23) / 24f;
        float base = top + 62 * u;
        float maxH = 56 * u;
        p.setStyle(Paint.Style.FILL);
        for (int hr = 0; hr < 24; hr++) {
            float frac = Math.min(1f, s.hourMs[hr] / 3600000f);
            float bh = Math.max(4 * u, frac * maxH);
            int col;
            if (hr == nowHour) col = pal.accent;
            else if (hr < nowHour) col = (pal.accent & 0x00FFFFFF) | 0x8C000000;
            else col = pal.line;
            p.setColor(col);
            float bx = x0 + hr * (bw + gap);
            rect.set(bx, base - bh, bx + bw, base);
            float rad = Math.min(bw / 2, 5 * u);
            c.drawRoundRect(rect, rad, rad, p);
        }
        String[] labels = h24 ? new String[]{"00", "06", "12", "18"} : new String[]{"12a", "6a", "12p", "6p"};
        for (int i = 0; i < 4; i++) {
            text(c, labels[i], x0 + i * 6 * (bw + gap), base + 28 * u, 19 * u, pal.muted, REG, Paint.Align.LEFT, 0f);
        }
        return top + 104 * u;
    }

    // ------------------------------------------------------------------ list

    private static float baseHeight(int kind) {
        switch (kind) {
            case Routine.TASK: return 124f;
            case Routine.REST: return 70f;
            case Routine.SLEEP: return 92f;
            default: return 104f;
        }
    }

    private static float rowHeight(int kind, boolean current) {
        float b = baseHeight(kind);
        return current ? Math.max(b + 40f, 128f) : b;
    }

    /** The height of a row; the card of the slot going on grows to hold {@code lines} lines of the to-do list under its title. */
    private static float rowHeight(int kind, boolean current, int lines) {
        float h = rowHeight(kind, current);
        return current && lines > 0 ? Math.max(h, TODO_LINE * lines + 130f) : h;
    }

    private static float need(Routine.Schedule sc, int lo, int hi, int cur, int lines) {
        float t = 0;
        for (int i = lo; i <= hi; i++) t += rowHeight(sc.slots.get(i).block.kind, i == cur, lines) + GAP;
        return t - GAP;
    }

    /**
     * How many lines of the to-do list the current card gets: as many as fit while the other cards stay a good size, then fewer while they
     * stay readable. None when even one line would squeeze the day too much, so the rest of the layout is never spoiled.
     */
    private int todoLinesFor(Routine.Schedule sc, int cur, float avail) {
        int n = sc.slots.size();
        int most = Math.min(live.items.size(), MAX_TODO_LINES);
        if (most == 0 || cur < 0) return 0;
        float[] steps = {TODO_COMFORT_SCALE, MIN_SCALE};
        for (float limit : steps) {
            for (int k = most; k >= 1; k--) {
                if (avail / need(sc, 0, n - 1, cur, k + curUse) >= limit) return k;
            }
        }
        // A crowded day already shows only a window around the current slot; two lines still fit there.
        return avail / need(sc, 0, n - 1, cur, curUse) < MIN_SCALE ? Math.min(2, most) : 0;
    }

    /** How many of the phone-use lines the current card gets, by the same rule as the to-do lines. */
    private int useLinesFor(Routine.Schedule sc, int cur, float avail) {
        int n = sc.slots.size();
        int most = Math.min(useLines.size(), MAX_USE_LINES);
        if (most == 0 || cur < 0) return 0;
        float[] steps = {TODO_COMFORT_SCALE, MIN_SCALE};
        for (float limit : steps) {
            for (int k = most; k >= 1; k--) {
                if (avail / need(sc, 0, n - 1, cur, k) >= limit) return k;
            }
        }
        return avail / need(sc, 0, n - 1, cur, 0) < MIN_SCALE ? Math.min(2, most) : 0;
    }

    /**
     * What to say about the phone in the slot going on (from {@code live}): that it has not been used, or how long it has been used in
     * apps that are not part of the activity, and when. Nothing for the first minute of a slot, or when it could not be read.
     */
    private void buildUse(boolean h24) {
        useLines.clear();
        SlotUse.Info u = live.use;
        if (u == null || !u.known || u.workedMs < 60000L) return;
        if (u.episodeCount == 0) {
            useLines.add(new UseLine(USE_GOOD, "NO PHONE USE  ·  focused " + Routine.formatDuration((int) (u.workedMs / 60000L)), 0));
            return;
        }
        useLines.add(new UseLine(USE_SUMMARY, u.ongoing ? "PHONE IN USE NOW  ·  " + SlotUse.dur(u.offMs) + " so far"
                : "PHONE USE  ·  " + SlotUse.dur(u.offMs), 0));
        int last = u.episodes.size() - 1;
        for (int i = last; i >= 0 && i > last - 2; i--) {
            SlotUse.Episode e = u.episodes.get(i);
            boolean going = u.ongoing && i == last;
            String when = clockText(e.startMs, h24) + (going ? " \u2192" : " \u2013 " + clockText(e.endMs, h24));
            useLines.add(new UseLine(USE_STRETCH, e.app.isEmpty() ? when : when + "  " + e.app, e.ms()));
        }
        if (useLines.size() < MAX_USE_LINES && !u.ongoing && u.focusSinceMs >= 60000L) {
            useLines.add(new UseLine(USE_GOOD, "Focused for " + Routine.formatDuration((int) (u.focusSinceMs / 60000L)) + " since", 0));
        }
    }

    /** Draws the rows and returns where the last one ends (the top of the list when there are none, the bottom when it had to scroll). */
    private float list(Canvas c, int w, float u, float listTop, float bottom, Palette pal,
                      Routine.Schedule sc, Routine r, int cur, int tt, boolean withLive) {
        if (Routine.hasQuiet(sc)) {   // the hidden Free time of an empty day is not a row: the day is drawn without it
            cur = Routine.visibleIndex(sc, cur);
            sc = Routine.withoutQuiet(sc);
        }
        if (lockTop > 0f) {
            int now = cur;
            cur = cur >= 0 ? 0 : -1;
            sc = lockedDay(sc, now, tt);
        }
        int n = sc.slots.size();
        if (n == 0) return listTop;
        float avail = (bottom - listTop) / u;
        curUse = withLive ? useLinesFor(sc, cur, avail) : 0;
        int lines = withLive ? todoLinesFor(sc, cur, avail) : 0;
        curLines = lines;
        lines += curUse;   // the card is as tall as its to-do lines and its phone-use lines together

        int lo = 0;
        int hi = n - 1;
        float s = avail / need(sc, lo, hi, cur, lines);
        if (s < MIN_SCALE) {
            // Too many blocks for this screen: show a window that keeps the current slot in view.
            int focus = cur;
            if (focus < 0) {
                focus = n - 1;
                for (int i = 0; i < n; i++) {
                    if (sc.slots.get(i).start > tt) {
                        focus = i;
                        break;
                    }
                }
            }
            lo = Math.max(0, focus - 2);
            hi = lo;
            while (hi + 1 < n && need(sc, lo, hi + 1, cur, lines) * MIN_SCALE <= avail) hi++;
            while (lo > 0 && need(sc, lo - 1, hi, cur, lines) * MIN_SCALE <= avail) lo--;
            s = avail / need(sc, lo, hi, cur, lines);
        }
        s = Math.min(s, MAX_SCALE);
        float unit = u * s;

        float m = 56 * u;
        float timeRight = m + 190 * u;
        float railX = m + 214 * u;
        float cardL = m + 246 * u;
        float cardR = w - m;

        int cnt = hi - lo + 1;
        float[] tops = new float[cnt];
        float[] hs = new float[cnt];
        float y = listTop;
        for (int i = 0; i < cnt; i++) {
            int idx = lo + i;
            hs[i] = rowHeight(sc.slots.get(idx).block.kind, idx == cur, lines) * unit;
            tops[i] = y;
            y += hs[i] + GAP * unit;
        }

        // Rail: grey for the whole day, accent for the part already done.
        float railTop = tops[0] + hs[0] / 2;
        float railBottom = tops[cnt - 1] + hs[cnt - 1] / 2;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(3.5f * u);
        p.setColor(pal.line);
        c.drawLine(railX, railTop, railX, railBottom, p);
        if (cur >= lo && cur <= hi) {
            p.setColor(pal.accent);
            c.drawLine(railX, railTop, railX, tops[cur - lo] + hs[cur - lo] / 2, p);
        } else if (cur < 0 && tt >= sc.slots.get(hi).end) {
            p.setColor(pal.accent);
            c.drawLine(railX, railTop, railX, railBottom, p);
        }

        for (int i = 0; i < cnt; i++) {
            int idx = lo + i;
            Routine.Slot sl = sc.slots.get(idx);
            boolean isCur = idx == cur;
            boolean past = !isCur && sl.end <= tt;
            row(c, w, u, unit, tops[i], hs[i], timeRight, railX, cardL, cardR, pal, r, sl, isCur, past, tt);
        }
        return lo > 0 || hi < n - 1 ? bottom : tops[cnt - 1] + hs[cnt - 1];
    }

    private static int mixc(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /**
     * The empty space under a day with few slots: a morning scene. A greeting for the hour, the path of the sun from the wake-up to bedtime
     * with the sun where the time is now, clouds, three hills, and three tiles (time awake, time left to bedtime, tonight's Sleep). It is
     * drawn between {@code top} and {@code bottom} on a canvas {@code w} wide whose hills run on down to {@code hillsTo}; only when the
     * space is big enough, and smaller as the space gets smaller, so it goes as slots are added. Returns whether it was drawn.
     */
    private boolean scene(Canvas c, float w, float top, float bottom, float hillsTo, int hour, Palette pal, boolean onDark,
                          Routine.Schedule sc, int tt, boolean h24) {
        float f = w / 1080f;
        if (!DayPath.fits(bottom - top, f)) return false;
        if (Routine.hasQuiet(sc)) sc = Routine.withoutQuiet(sc);
        DayPath dp = DayPath.of(sc, tt);
        if (dp == null) return false;
        float s = Math.min(1f, (bottom - top) / (1250f * f));
        float u = f * s;                                  // one unit of the 1080-wide design
        float y0 = top + ((bottom - top) - 1160f * u) / 2f;
        float cx = w / 2f;
        boolean dark = ((pal.bg >> 16) & 255) + ((pal.bg >> 8) & 255) + (pal.bg & 255) < 3 * 110;
        int ink = onDark ? 0xFFFFFFFF : pal.ink;
        int mut = onDark ? 0xE6FFFFFF : pal.muted;
        p.setShader(null);

        // The glow of the sun.
        float gy = y0 + 520f * u;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, gy, 430f * u, dp.night ? 0x14FFB02E : 0x5CFFC46B, 0x00FFC46B, Shader.TileMode.CLAMP));
        c.drawCircle(cx, gy, 430f * u, p);
        p.setShader(null);

        // The greeting.
        text(c, DayPath.greeting(hour, dp.night), cx, y0 + 62f * u, 56f * u, ink, BOLD, Paint.Align.CENTER, 0f);
        String sub;
        if (dp.toWake || dp.night && tt < dp.wakeAt) sub = "Your day starts at " + Routine.formatTime(dp.wakeAt, h24);
        else if (dp.night) sub = "Rest well, the day is done";
        else if (dp.awake < 180) sub = "Your day has just begun";
        else sub = Math.round(100f * dp.sun) + "% of your day is done";
        text(c, sub, cx, y0 + 122f * u, 38f * u, mut, REG, Paint.Align.CENTER, 0f);

        // The path of the sun and the sun.
        float cy = y0 + 620f * u;
        float rad = 330f * u;
        p.setColor((pal.muted & 0x00FFFFFF) | (onDark ? 0xB0000000 : 0x99000000));
        if (onDark) p.setColor(0xB0FFFFFF);
        for (int d = 0; d <= 180; d += 6) {
            double a = Math.toRadians(180 + d);
            c.drawCircle(cx + rad * (float) Math.cos(a), cy + rad * (float) Math.sin(a), 5f * u, p);
        }
        double sa = Math.toRadians(180 + 180f * dp.sun);
        float sx = cx + rad * (float) Math.cos(sa);
        float sy = cy + rad * (float) Math.sin(sa);
        if (dp.night) {
            p.setColor((pal.muted & 0x00FFFFFF) | 0x66000000);
            c.drawCircle(sx, sy, 30f * u, p);
        } else {
            p.setColor(0x4DFFB02E);
            c.drawCircle(sx, sy, 62f * u, p);
            p.setColor(0xFFFFB02E);
            c.drawCircle(sx, sy, 34f * u, p);
        }

        // Clouds.
        int cloud = dark ? 0x38FFFFFF : 0xCCFFFFFF;
        float[][] clouds = {{250f, 250f, 150f}, {760f, 180f, 120f}, {640f, 400f, 90f}};
        p.setColor(cloud);
        for (float[] k : clouds) {
            float[][] puffs = {{0f, 0f, 1f}, {0.45f, -0.18f, 1.2f}, {0.9f, 0f, 0.9f}};
            for (float[] q : puffs) {
                float x = (k[0] + q[0] * k[2]) * u;
                float y = y0 + (k[1] + q[1] * k[2]) * u;
                rect.set(x - 28f * q[2] * u, y - 22f * q[2] * u, x + 28f * q[2] * u, y + 22f * q[2] * u);
                c.drawRoundRect(rect, 22f * q[2] * u, 22f * q[2] * u, p);
            }
        }

        // Three hills in the colour of the look, running down to the bottom of the screen.
        int[] hill = {mixc(pal.accent, pal.bg, 0.68f), mixc(pal.accent, pal.bg, 0.42f), mixc(pal.accent, pal.bg, dark ? 0.55f : 0.18f)};
        float[][] shape = {{700f, 38f, 0.5f}, {790f, 34f, 2.0f}, {880f, 30f, 4.0f}};
        for (int i = 0; i < 3; i++) {
            path.reset();
            path.moveTo(0f, hillsTo);
            for (int x = 0; x <= 1080; x += 20) path.lineTo(x * f, y0 + (shape[i][0] + shape[i][1] * (float) Math.sin(x / 170f + shape[i][2])) * u);
            path.lineTo(w, hillsTo);
            path.close();
            p.setColor(hill[i]);
            c.drawPath(path, p);
        }

        // Three tiles.
        String[] big = {Routine.formatDuration(dp.awake), Routine.formatDuration(dp.remaining), Routine.formatDuration(dp.sleepMins)};
        String[] small = {"awake", dp.toWake ? "until wake-up" : "until bed", "sleep tonight"};
        for (int i = 0; i < 3; i++) {
            float x0 = (110f + i * 305f) * u + (w - 1080f * u) / 2f;
            rect.set(x0, y0 + 1010f * u, x0 + 250f * u, y0 + 1160f * u);
            p.setStyle(Paint.Style.FILL);
            p.setColor((pal.card & 0x00FFFFFF) | 0xEB000000);
            c.drawRoundRect(rect, 34f * u, 34f * u, p);
            String b = big[i];
            float size = 46f * u;
            while (size > 22f * u && measure(b, size, BOLD, 0f) > 222f * u) size -= 2f * u;
            text(c, b, x0 + 125f * u, y0 + 1010f * u + 70f * u, size, pal.ink, BOLD, Paint.Align.CENTER, 0f);
            String sm = fit(small[i], 28f * u, REG, 232f * u);
            text(c, sm, x0 + 125f * u, y0 + 1010f * u + 124f * u, 28f * u, pal.muted, REG, Paint.Align.CENTER, 0f);
        }
        if (dp.onlyBasics) {
            String hint = fit("Add slots in Routine to plan this day", 30f * u, REG, w - 100f * u);
            text(c, hint, cx, y0 + 1215f * u, 30f * u, 0xE6FFFFFF, REG, Paint.Align.CENTER, 0.01f);
        }
        return true;
    }

    private void row(Canvas c, int w, float u, float unit, float top, float h, float timeRight, float railX,
                     float cardL, float cardR, Palette pal, Routine r, Routine.Slot sl,
                     boolean isCur, boolean past, int tt) {
        int kind = sl.block.kind;
        int kc = pal.k[kind];
        int kt = pal.t[kind];
        boolean tinted = kind == Routine.REST || kind == Routine.SLEEP;
        boolean twoLine = kind != Routine.REST;
        float mid = top + h / 2;

        boolean skipped = sl.block.skipped;
        boolean renamed = sl.block.changed && !skipped;
        boolean gap = sl.block.isGap();   // a break, a put-off start or the day off: not a slot of the plan
        boolean done = past && !skipped && !gap;

        int saved = -1;
        if (past || skipped) {
            rect.set(0, top - 4 * u, w, top + h + 4 * u);
            saved = c.saveLayerAlpha(rect, 120);
        }

        // Card.
        rect.set(cardL, top, cardR, top + h);
        float radius = 22 * unit;
        if (isCur) {
            rect2.set(cardL - 7 * u, top - 7 * u, cardR + 7 * u, top + h + 7 * u);
            p.setStyle(Paint.Style.FILL);
            p.setColor((kc & 0x00FFFFFF) | 0x38000000);
            c.drawRoundRect(rect2, radius + 7 * u, radius + 7 * u, p);
            p.setColor(kt);
            c.drawRoundRect(rect, radius, radius, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f * u);
            p.setColor(kc);
            c.drawRoundRect(rect, radius, radius, p);
        } else if (tinted) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(kt);
            c.drawRoundRect(rect, radius, radius, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(pal.card);
            c.drawRoundRect(rect, radius, radius, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * u);
            p.setColor(pal.line);
            c.drawRoundRect(rect, radius, radius, p);
        }

        // Baselines.
        float titleBase;
        float subBase;
        float chipCy;
        if (isCur) {
            titleBase = top + 52 * unit;
            subBase = top + 88 * unit;
            chipCy = top + 58 * unit;
        } else if (twoLine) {
            titleBase = mid - 4 * unit;
            subBase = mid + 25 * unit;
            chipCy = mid;
        } else {
            titleBase = mid + 12 * unit;
            subBase = titleBase;
            chipCy = mid;
        }

        // Time column.
        text(c, Routine.formatTime(sl.start, r.fmt24), timeRight, titleBase, 32 * unit,
                isCur ? kc : pal.ink, isCur ? MONO_B : MONO, Paint.Align.RIGHT, 0f);
        if (twoLine || isCur) {
            text(c, "to " + Routine.formatTime(sl.end, r.fmt24), timeRight, subBase, 23 * unit,
                    pal.muted, MONO, Paint.Align.RIGHT, 0f);
        }

        // Rail node.
        float nodeR = isCur ? 15 * u : 10 * u;
        p.setStyle(Paint.Style.FILL);
        p.setColor(pal.bg);
        c.drawCircle(railX, mid, nodeR + 6 * u, p);
        p.setColor(skipped ? pal.line : (past ? pal.accent : kc));
        c.drawCircle(railX, mid, nodeR, p);
        if (isCur) {
            p.setColor(pal.bg);
            c.drawCircle(railX, mid, 6 * u, p);
        }

        // Icon chip.
        float chip = 52 * unit;
        float chipL = cardL + 16 * u;
        rect.set(chipL, chipCy - chip / 2, chipL + chip, chipCy + chip / 2);
        p.setStyle(Paint.Style.FILL);
        p.setColor((tinted && !isCur) ? pal.card : (isCur ? pal.card : kt));
        c.drawRoundRect(rect, 15 * unit, 15 * unit, p);
        if (done) {
            check(c, chipL + chip / 2, chipCy, chip * 0.5f, pal.accent, 3.2f * unit);
        } else {
            glyph(c, kind, chipL + chip / 2, chipCy, chip * 0.5f, kc, 2.8f * unit);
        }

        // Duration at the right.
        float durRight = cardR - 22 * u;
        String dur = Routine.formatDuration(sl.block.mins);
        float durW = text(c, dur, durRight, titleBase, 24 * unit, pal.muted, MONO, Paint.Align.RIGHT, 0f);

        // Title.
        float titleX = chipL + chip + 18 * u;
        float titleSize = (kind == Routine.TASK ? 38f : 35f) * unit;
        String title = sl.block.title.isEmpty() ? "Untitled" : sl.block.title;
        String tag = skipped ? "Skipped" : (liveTag(sl.block.live) != null ? liveTag(sl.block.live) : (renamed ? "Today only" : null));
        float tagSize = 19 * unit;
        float tagW = tag == null ? 0 : measure(tag, tagSize, BOLD, 0.1f) + tagSize * 1.24f + 14 * u;
        title = fit(title, titleSize, MED, durRight - durW - 16 * u - titleX - tagW);
        float titleW = text(c, title, titleX, titleBase, titleSize, pal.ink, MED, Paint.Align.LEFT, 0f);
        if (skipped) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2f, 2.6f * unit));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(pal.ink);
            float sy = titleBase - titleSize * 0.3f;
            c.drawLine(titleX, sy, titleX + titleW, sy, p);
        }
        if (tag != null) {
            pill(c, tag, titleX + titleW + 14 * u, titleBase - 2 * unit, tagSize, skipped ? pal.muted : pal.accent, pal, false);
        }

        if (isCur) {
            int left = Math.max(0, sl.end - tt);
            String nowText;
            if (sl.block.live == Routine.LIVE_BREAK) nowText = "ON A BREAK  ·  back at " + Routine.formatTime(sl.end, r.fmt24);
            else if (sl.block.live == Routine.LIVE_WAIT && LivePlan.NORESP_TITLE.equals(sl.block.title)) nowText = "NO RESPONSE  \u00B7  waiting for you";
            else if (sl.block.live == Routine.LIVE_WAIT) nowText = "STARTS AT  " + Routine.formatTime(sl.end, r.fmt24);
            else if (sl.block.live == Routine.LIVE_OFF) nowText = "DAY OFF  ·  no alarms";
            else if (live.breakUntilMs > 0) nowText = "ON A BREAK  ·  back at " + clockText(live.breakUntilMs, r.fmt24);
            else nowText = "NOW  ·  " + Routine.formatDuration(left) + " left";
            text(c, nowText, titleX, subBase, 25 * unit, kc, MONO_B, Paint.Align.LEFT, 0f);
            float frac = Math.min(1f, Math.max(0f, (tt - sl.start) / (float) sl.block.mins));
            float bh = 10 * unit;
            float by = top + h - 18 * unit - bh;
            float bx0 = titleX;
            float bx1 = durRight;
            rect.set(bx0, by, bx1, by + bh);
            p.setStyle(Paint.Style.FILL);
            p.setColor((kc & 0x00FFFFFF) | 0x40000000);
            c.drawRoundRect(rect, bh / 2, bh / 2, p);
            if (frac > 0f) {
                rect.set(bx0, by, bx0 + Math.max(bh, (bx1 - bx0) * frac), by + bh);
                p.setColor(kc);
                c.drawRoundRect(rect, bh / 2, bh / 2, p);
            }
            // other phone use in this slot, as marks on the bar at the times it happened, and in words above the to-do lines
            if (live.use != null && live.use.known && !live.use.episodes.isEmpty()) useMarks(c, bx0, bx1, by, bh, sl, tt);
            if (curUse > 0) useBlock(c, unit, titleX, durRight, by, pal);
            if (curLines > 0) todoBlock(c, unit, titleX, durRight, by, pal, kc);
        } else if (twoLine) {
            String subLine = sl.block.sub == null || sl.block.sub.isEmpty() || Routine.isOther(sl.block.sub) ? Routine.KIND_NAMES[kind] : sl.block.sub;
            float subW = text(c, subLine, titleX, subBase, 24 * unit, pal.muted, REG, Paint.Align.LEFT, 0f);
            // a slot that is over: how long the phone was used in it, outside the activity
            SlotUse.Info over = done ? live.useOf(sl.block.src) : null;
            if (over != null && over.known && over.offMs >= 60000L) {
                String tag2 = "phone " + Routine.formatDuration((int) Math.round(over.offMs / 60000.0));
                float tw2 = measure(tag2, 24 * unit, REG, 0f);
                float x2 = titleX + subW + 22 * unit;
                if (x2 + tw2 <= durRight) {
                    text(c, "\u00b7", titleX + subW + 8 * unit, subBase, 24 * unit, pal.muted, REG, Paint.Align.LEFT, 0f);
                    text(c, tag2, x2, subBase, 24 * unit, WARN, MED, Paint.Align.LEFT, 0f);
                }
            }
        }

        if (saved >= 0) c.restoreToCount(saved);
    }

    /**
     * Marks on the progress bar of the current card where other phone use happened: each stretch is drawn at the place on the bar that
     * matches its times, in the colour of a warning.
     */
    private void useMarks(Canvas c, float bx0, float bx1, float by, float bh, Routine.Slot sl, int tt) {
        long len = (sl.end - sl.start) * 60000L;
        if (len <= 0 || bx1 <= bx0) return;
        // the start of this slot in milliseconds: now, to the minute, less the minutes the slot has been going
        long startMs = drawNowMs - (drawNowMs % 60000L) - (long) (tt - sl.start) * 60000L;
        p.setStyle(Paint.Style.FILL);
        p.setColor(WARN);
        for (SlotUse.Episode e : live.use.episodes) {
            float a = (e.startMs - startMs) / (float) len;
            float b = (e.endMs - startMs) / (float) len;
            if (b <= 0f || a >= 1f) continue;
            float x0 = bx0 + (bx1 - bx0) * Math.max(0f, a);
            float x1 = bx0 + (bx1 - bx0) * Math.min(1f, b);
            if (x1 - x0 < bh) {   // a short stretch still shows
                float mid = (x0 + x1) / 2f;
                x0 = Math.max(bx0, mid - bh / 2f);
                x1 = Math.min(bx1, x0 + bh);
            }
            rect.set(x0, by, x1, by + bh);
            c.drawRoundRect(rect, bh / 2, bh / 2, p);
        }
    }

    /** The phone-use lines of the current card, just above its to-do lines (or its progress bar). */
    private void useBlock(Canvas c, float unit, float x0, float x1, float barTop, Palette pal) {
        int k = Math.min(curUse, useLines.size());
        float size = 26 * unit;
        for (int i = 0; i < k; i++) {
            UseLine ln = useLines.get(i);
            float base = barTop - 14 * unit - (curLines + k - 1 - i) * TODO_LINE * unit;
            if (ln.type == USE_STRETCH) {
                // the times and the app on the left, how long it lasted on the right
                float right = text(c, SlotUse.dur(ln.ms), x1, base, size * 0.92f, WARN, MONO, Paint.Align.RIGHT, 0f);
                float room = x1 - x0 - right - 20 * unit;
                String shown = ln.text;
                tp.setTextSize(size);
                tp.setTypeface(MED);
                tp.setLetterSpacing(0f);
                while (shown.length() > 2 && tp.measureText(shown) > room) shown = shown.substring(0, shown.length() - 2) + "\u2026";
                plain(c, shown, x0, base, size, pal.ink, MED, 0f);
            } else {
                text(c, fit(ln.text, size, MONO_B, x1 - x0), x0, base, size, ln.type == USE_GOOD ? pal.accent : WARN, MONO_B, Paint.Align.LEFT, 0f);
            }
        }
    }

    /** Whether the to-do list drawn last moves through its items, so it should be drawn again every {@link Todos#PAGE_MS}. */
    boolean scrolling() {
        return scrolling;
    }

    /** Where the slot going on was drawn as a card on the last Fluid Horizon poster, in pixels; null when no card was drawn (or it was moving). */
    android.graphics.RectF activeSlotRect() {
        return cardSet ? new android.graphics.RectF(cardPx) : null;
    }

    /**
     * The to-do lines of the current card, ending just above its progress bar. When the list is longer than the room, finished items scroll
     * off the top first; when what is left is still too long the window moves down through it, a page at a time.
     */
    private void todoBlock(Canvas c, float unit, float x0, float x1, float barTop, Palette pal, int accent) {
        List<Todos.Item> items = live.items;
        int k = Math.min(curLines, items.size());
        if (k <= 0) return;
        int start = Todos.windowStart(items, k, liveTick);
        boolean paged = items.size() > k;
        if (Todos.pageCount(items, k) > 1) scrolling = true;
        float size = 27 * unit;
        float box = 22 * unit;
        for (int i = 0; i < k; i++) {
            Todos.Item it = items.get(start + i);
            float base = barTop - 14 * unit - (k - 1 - i) * TODO_LINE * unit;
            float cy = base - 9 * unit;
            // a thing on a goal's own list is a step in; a goal that heads such a list has no box: it is struck when all under it is done
            float bx = x0 + (it.level > 0 ? 26 * unit : 0f);
            float textX = it.head ? x0 : bx + box + 14 * unit;
            if (!it.head) {
                rect2.set(bx, cy - box / 2, bx + box, cy + box / 2);
                if (it.done) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(pal.accent);
                    c.drawRoundRect(rect2, 6 * unit, 6 * unit, p);
                    check(c, bx + box / 2, cy, box * 0.62f, pal.accentInk, 3f * unit);
                } else {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(2.6f * unit);
                    p.setColor(accent);
                    c.drawRoundRect(rect2, 6 * unit, 6 * unit, p);
                }
            }
            float reserve = (i == k - 1 && paged) ? 170 * unit : 0;
            String line = fit(it.text, size, it.head ? MED : REG, x1 - textX - reserve);
            float tw = text(c, line, textX, base, size, it.done ? pal.muted : pal.ink, it.done ? REG : MED, Paint.Align.LEFT, 0f);
            if (it.done) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(2f, 2.2f * unit));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(pal.muted);
                c.drawLine(textX, base - size * 0.3f, textX + tw, base - size * 0.3f, p);
            }
        }
        if (paged) {
            // Where the window is in the list: "4–8 of 12".
            text(c, (start + 1) + "–" + (start + k) + " of " + items.size(), x1, barTop - 14 * unit, 22 * unit, pal.muted, MONO, Paint.Align.RIGHT, 0f);
        }
    }

    /** The small tag on a part of the day that changed today, or null. */
    private static String liveTag(int live) {
        switch (live) {
            case Routine.LIVE_LATE: return "Started late";
            case Routine.LIVE_CARRIED: return "RAN LONGER";
            case Routine.LIVE_EARLY: return "STARTED EARLY";
            case Routine.LIVE_CUT: return "FINISHED EARLY";
            default: return null;
        }
    }

    private static String clockText(long ms, boolean h24) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ms);
        return Routine.formatTime(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE), h24);
    }

    // ------------------------------------------------------------------ Day sky and Scenic

    private static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    /** One design unit of the poster, in the units of the Day sky and Scenic layouts (which are drawn on a screen 390 wide). */
    private static final float CSS_UNIT = DaySky.W / 1080f;

    /** The background the next frame is drawn on: {@link DaySky#SIMPLE} (today's flat poster), {@link DaySky#DAY} or {@link DaySky#SCENIC}. */
    private int style = DaySky.SIMPLE;
    private final SkyScene scene = new SkyScene();
    // What the frame being drawn in a sky style is made of; set by drawSky and used by the row code below it.
    private DaySky.Panel skyQ;
    private Palette skyPal;
    private float skyS = 1f;
    private float skyEnd;
    private int skyLook;
    private float skyTod;

    void setStyle(int s) {
        themed = false;
        int v = DaySky.valid(s) ? s : DaySky.SIMPLE;
        layout = SunRules.layoutOf(v);
        // the sun arc is Fluid Horizon with another layout of the home screen: everything but the layout is the same look
        style = v == DaySky.FLUID_SUN ? DaySky.FLUID : v;
    }

    /** True when the poster is dressed in a theme (see {@link #setLook}), false for the older looks. */
    private boolean themed;

    /** The layout of the Fluid Horizon look being drawn: the timeline, or (the look "Fluid Horizon, Sun arc") the sun arc. */
    private int layout = SunRules.TIMELINE;

    /**
     * The poster on a Day sky or Scenic background. The same day, the same to-do and phone-use lines, tags and notes as the flat poster; only
     * the look differs. It is drawn in the units of the approved design (390 wide) on a canvas scaled to the screen.
     */
    private void drawSky(Canvas c, int w, int h, Plan.DayPlan day, Plan.Transition change, long nowMs, boolean dark,
                         ScreenTime.Result screen) {
        final Routine r = day.routine;
        final boolean scenic = style == DaySky.SCENIC;
        final int st = scenic ? DaySky.SCENIC : DaySky.DAY;
        skyLook = r.palette >= 0 && r.palette < Routine.PALETTE_NAMES.length ? r.palette : 0;
        float k = w / DaySky.W;
        float hh = h / k;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMs);
        skyTod = DaySky.tod(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE));
        skyQ = DaySky.panel(skyLook, dark, scenic);
        skyPal = new Palette(skyQ.sheet, skyQ.sheet, skyQ.ink, skyQ.mut, DaySky.alpha(skyQ.ink, 0.14f), skyQ.acc,
                dark ? 0xFF06201F : 0xFFFFFFFF, skyQ.k, new int[skyQ.k.length]);
        // "Space at the top" moves the header and the schedule, and the scene with them (the sky of Day sky stretches to meet the sheet)
        float dy = Math.max(-40f, (r.topPct - 8) / 100f * hh);
        final boolean locked = lockTop > 0f;
        if (locked) dy = hh * lockTop - (scenic ? 178f : 192f);

        int keep = c.save();
        try {
            c.scale(k, k);
            if (scenic) scene.scenic(c, skyLook, skyTod, hh, dy, sky);
            else scene.day(c, skyLook, skyTod, dy, skyQ, hh, sky);
            if (locked && !dark) lockShade(c, DaySky.W, hh, 0xFF17324D);
            // Past the halfway point of the scroll the wake, first task and bed times in the header are the new day's.
            Plan.DayPlan head = (change != null && change.progress >= 0.5f) ? change.to : day;
            if (locked) skyEnd = 0f;   // the clock of the phone stands where the header does
            else if (scenic) headerScenic(c, dy, r, cal, head.sc, head.adjusted);
            else headerDay(c, dy, r, cal, head.sc, head.adjusted);

            float listTop = (scenic ? 178f : 192f) + dy;
            if (r.showScreen && screen != null && !locked) {
                float bt = (scenic ? 158f : 182f) + dy;
                if (scenic) {
                    glass(c, 10f, bt - 4f, 380f, bt + 36f, 11f, DaySky.alpha(dark ? DaySky.PANEL_DARK : DaySky.PANEL_LIGHT, DaySky.cardAlpha(dark, false)), 0);
                }
                screenBlock(c, (int) DaySky.W, CSS_UNIT, bt, skyPal, screen, cal.get(Calendar.HOUR_OF_DAY), r.fmt24);
                listTop = (scenic ? 204f : 224f) + dy;
            }
            final float page = hh - hh * r.bottomPct / 100f;
            float bottom = page - (r.showMark ? 26f : 0f) - footRoom;
            boolean pathDrawn = false;
            float[] place = null;
            if (change == null) {
                skyList(c, st, listTop, bottom, day.sc, r, day.cur, day.tt, true);
                // A day with few slots leaves room under them: the morning scene fills it. The credit then goes at the bottom of the page,
                // below the sun path (the path is centred between the last row and the credit); without the scene it stays under the list.
                place = DayPath.skyPlace(skyEnd, page, r.showMark);
                pathDrawn = scene(c, DaySky.W, place[0], place[1], hh, cal.get(Calendar.HOUR_OF_DAY), skyPal, scenic, day.sc, day.tt, r.fmt24);
            } else {
                // The old schedule goes up and out under the header; the new one comes up from below.
                float span = (bottom - listTop) + 8f;
                float shift = change.progress * span;
                int clip = c.save();
                c.clipRect(0, listTop - 4f, DaySky.W, bottom + 4f);
                c.save();
                c.translate(0, -shift);
                skyList(c, st, listTop, bottom, day.sc, r, day.cur, day.tt, true);
                c.restore();
                c.save();
                c.translate(0, span - shift);
                Plan.DayPlan nx = change.to;
                skyList(c, st, listTop, bottom, nx.sc, nx.routine, nx.cur, nx.tt, false);
                c.restore();
                c.restoreToCount(clip);
            }
            if (r.showMark) skyCredit(c, scenic, pathDrawn ? place[2] : skyEnd + (scenic ? 12f : 16f), pathDrawn);
        } finally {
            c.restoreToCount(keep);
        }
    }

    // ------------------------------------------------------------------ Fluid Horizon

    private final FluidScene fluidScene = new FluidScene();
    private final SkyPaint sunMoon = new SkyPaint();

    /**
     * The poster in the Fluid Horizon look: a twilight (or a dawn mist) with the clock and date at the top, the schedule low on the screen
     * where a thumb reaches (a finished slot struck out, the slot going on on a frosted card with its to-dos, the rest as plain rows) and a
     * 24-hour line down the right edge with a glowing mark at the minute it is now. The same day, to-do and phone-use lines as the other looks.
     */
    private void drawFluid(Canvas c, int w, int h, Plan.DayPlan day, Plan.Transition change, long nowMs, boolean dark,
                           ScreenTime.Result screen) {
        final Routine r = day.routine;
        skyLook = r.palette >= 0 && r.palette < Routine.PALETTE_NAMES.length ? r.palette : 0;
        float k = w / DaySky.W;
        float hh = h / k;
        fluidK = k;
        cardSet = false;
        fluidMoving = change != null;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMs);
        int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        skyQ = DaySky.fluid(skyLook, dark);
        if (sky != null) {   // the sky changes under the quiet words: they are a little stronger
            skyQ.mut = SkyTones.quiet(SkyTones.FLUID, dark);
            skyQ.doneInk = DaySky.mix(skyQ.mut, SkyTones.sky(SkyTones.FLUID, dark, sky)[2], 0.25f);
        }
        skyPal = new Palette(skyQ.sheet, dark ? FluidRules.DARK_GLASS : FluidRules.LIGHT_GLASS, skyQ.ink, skyQ.mut,
                DaySky.alpha(skyQ.ink, 0.14f), skyQ.acc, dark ? 0xFF06201F : 0xFFFFFFFF, skyQ.k, new int[skyQ.k.length]);
        // "Space at the top" moves the header and the schedule
        float dy = Math.max(-40f, (r.topPct - 8) / 100f * hh);

        int keep = c.save();
        try {
            c.scale(k, k);
            fluidScene.draw(c, DaySky.W, hh, dark, sky, layout == SunRules.SUN_ARC && lockTop <= 0f);
            final boolean locked = lockTop > 0f;
            if (locked && !dark) lockShade(c, DaySky.W, hh, 0xFF1F3F47);
            if (layout == SunRules.SUN_ARC) {
                sunScreen(c, hh, dy, r, day, change, cal, nowMin, screen);
                return;
            }
            Plan.DayPlan head = (change != null && change.progress >= 0.5f) ? change.to : day;
            float stripEnd = locked ? hh * lockTop - 18f : fluidHeader(c, hh, dy, r, cal, nowMin, head.adjusted, screen);
            fluidScrubber(c, hh, nowMin);

            // The design's list ends 73 above the bottom of the screen with the usual "space at the bottom" (9%); more or less of it moves the
            // list up or down by the difference, and the credit (which stays near the bottom) is never run into.
            final float extra = hh * (r.bottomPct - 9) / 100f;
            final float creditBase = hh - 27.4f - Math.max(barLift(), extra);
            float bottom = Math.min(hh - (r.showMark ? 75f : 49f) - extra, hh - 24f);
            bottom = Math.min(bottom, r.showMark ? creditBase - 47.6f : hh - barRoom()) - footRoom;
            float listTop = stripEnd + 18f;
            if (change == null) {
                fluidList(c, listTop, bottom, day.sc, r, day.cur, day.tt, true);
            } else {
                float span = (bottom - listTop) + 8f;
                float shift = change.progress * span;
                int clip = c.save();
                c.clipRect(0, listTop - 4f, DaySky.W, bottom + 4f);
                c.save();
                c.translate(0, -shift);
                fluidList(c, listTop, bottom, day.sc, r, day.cur, day.tt, true);
                c.restore();
                c.save();
                c.translate(0, span - shift);
                Plan.DayPlan nx = change.to;
                fluidList(c, listTop, bottom, nx.sc, nx.routine, nx.cur, nx.tt, false);
                c.restore();
                c.restoreToCount(clip);
            }
            if (r.showMark) fluidCredit(c, creditBase);
        } finally {
            c.restoreToCount(keep);
        }
    }

    // ================================================================== the three themes

    private final LookScene lookScene = new LookScene();
    private int lookDesign = Looks.SUNRISE;
    private boolean lookDark;
    /** The typeface of headings and large numbers in the theme being drawn (set with it). */
    private Typeface head = LIGHT;

    /** Dresses the poster in a theme; the day on it is the same in all of them. */
    void setLook(int design, boolean dark, Typeface headings) {
        style = DaySky.FLUID;
        themed = true;
        lookDesign = Looks.valid(design) ? design : Looks.SUNRISE;
        lookDark = dark;
        if (headings != null) head = headings;
    }

    /**
     * The home screen in one of the three themes. Sunrise: the time over a sun and hills, the day written on the land below. Clean: a
     * calendar, with the week and the page of the day. Twilight: a teal light with the day on one glass panel. All three show the slot going on with its
     * to-dos and phone use, what comes next, breaks, changes of today, a day off, Library mode and the phone use of the day.
     */
    private void drawTheme(Canvas c, int w, int h, Plan.DayPlan day, Plan.Transition change, long nowMs, ScreenTime.Result screen) {
        final Routine r = day.routine;
        final float k = w / DaySky.W;
        final float hh = h / k;
        fluidK = k;
        cardSet = false;
        fluidMoving = change != null;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMs);
        final Looks.Tok t = Looks.tok(lookDesign, lookDark);
        final float dy = Math.max(-40f, (r.topPct - 8) / 100f * hh);   // "Space at the top" moves the header
        final float extra = hh * (r.bottomPct - 9) / 100f;   // "Space at the bottom"
        final float creditBase = hh - 27.4f - Math.max(barLift(), extra);
        float bottom = Math.min(hh - (r.showMark ? 58f : 40f) - extra, hh - 24f) - footRoom;
        bottom = Math.min(bottom, (r.showMark ? creditBase - 28f : hh - barRoom()) - footRoom);
        final Plan.DayPlan top = change != null && change.progress >= 0.5f ? change.to : day;
        final boolean locked = lockTop > 0f;

        int keep = c.save();
        try {
            c.scale(k, k);
            themeColours(t, false);
            float from;   // the highest the day may begin
            if (lookDesign == Looks.SUNRISE) {
                float head = locked ? hh * lockTop * 0.8f : hh * 0.137f + dy + 33f + (r.showScreen && screen != null ? 28f : skyWords != null ? 18f : 0f);
                from = Math.max(hh * 0.53f, locked ? hh * lockTop + 24f : head + 190f);
                themePick(day, bottom - from, 42f, false, true);   // how high the day reaches says where the land begins
                float y = bottom - Math.min(bottom - from, themeNeed(themeRows, themeCur, 46f));
                lookScene.draw(c, DaySky.W, hh, lookDesign, lookDark, y - 34f, head, sky);
                if (!locked) sunriseHeader(c, hh, dy, r, cal, top.adjusted, screen);
                else if (!lookDark) lockShade(c, DaySky.W, hh, 0xFF1F3050);
                themeColours(t, true);
            } else {
                lookScene.draw(c, DaySky.W, hh, lookDesign, lookDark, 1f, 0f, sky);
                if (locked && !lookDark) lockShade(c, DaySky.W, hh, lookDesign == Looks.CLEAN ? 0xFF0B2A5C : 0xFF0B3F39);
                if (locked && lookDesign == Looks.CLEAN) {
                    from = hh * lockTop;
                    cleanPage(c, from, hh, t);
                } else if (locked) from = hh * lockTop;
                else from = lookDesign == Looks.CLEAN ? cleanHeader(c, hh, dy, r, cal, top.adjusted, screen, t) : twilightHeader(c, hh, dy, r, cal, top, screen);
            }
            if (change == null) {
                themeDay(c, from, bottom, day, r, true);
            } else {
                float span = (bottom - from) + 8f;
                float shift = change.progress * span;
                int clip = c.save();
                c.clipRect(0, from - 4f, DaySky.W, bottom + 4f);
                c.save();
                c.translate(0, -shift);
                themeDay(c, from, bottom, day, r, true);
                c.restore();
                c.save();
                c.translate(0, span - shift);
                themeDay(c, from, bottom, change.to, change.to.routine, false);
                c.restore();
                c.restoreToCount(clip);
            }
            if (r.showMark) fluidCredit(c, creditBase);
        } finally {
            c.restoreToCount(keep);
        }
    }

    /** The words' colours: those of the theme, or, in Sunrise, light ones for what is written on the land. */
    private void themeColours(Looks.Tok t, boolean land) {
        DaySky.Panel q = new DaySky.Panel();
        q.dark = lookDark || land;
        q.k = t.kinds;
        q.ink = land ? 0xFFF5F7FA : lookDesign == Looks.SUNRISE && lookDark ? 0xFFF5F7FA : t.ink;
        q.mut = land ? 0xFFD5DDE9 : lookDesign == Looks.SUNRISE ? (lookDark ? 0xFFD5DDE9 : 0xFF3B475C) : t.muted;
        if (sky != null && !land) q.mut = SkyTones.quiet(lookDesign == Looks.CLEAN ? SkyTones.CLEAN : lookDesign == Looks.TWILIGHT ? SkyTones.TWILIGHT : SkyTones.SUNRISE, lookDark);
        q.acc = land ? 0xFFE3C27E : lookDesign == Looks.SUNRISE && !lookDark ? t.ink : t.accent;
        q.accText = q.acc;
        q.doneInk = DaySky.mix(q.mut, land ? 0xFF1F3050 : t.surface, 0.18f);
        q.sheet = t.bg;
        skyQ = q;
        skyPal = new Palette(q.sheet, t.surface, q.ink, q.mut, DaySky.alpha(q.ink, 0.14f), q.acc, t.onFill, q.k, new int[q.k.length]);
    }

    // ------------------------------------------------------------------ the headers

    private String phoneUse(Routine r, ScreenTime.Result screen) {
        return r.showScreen && screen != null ? "Phone use " + fluidDur((int) Math.round(screen.totalMs / 60000.0)) : null;
    }

    /** The line of the phone use with the weather after it, or either alone, or null. */
    private String withSky(String use) {
        return skyWords == null ? use : use == null ? skyWords : Lang.tr(use) + " · " + skyWords;
    }

    /** Writes that line in {@code room}: a little smaller when it is long, and without the weather when even that is too long. */
    private void skyLine(Canvas c, String use, float x, float y, float size, float room, Typeface face, Paint.Align align) {
        String line = withSky(use);
        if (line == null) return;
        float z = size;
        while (measure(line, z, face, 0f) > room && z > size * 0.84f) z *= 0.97f;
        if (measure(line, z, face, 0f) > room && use != null) {
            line = use;
            z = size;
        }
        text(c, line, x, y, z, skyQ.mut, face, align, 0f);
    }

    private void sunriseHeader(Canvas c, float hh, float dy, Routine r, Calendar cal, boolean adjusted, ScreenTime.Result screen) {
        final float mid = DaySky.W / 2f;
        float base = hh * 0.137f + dy;
        if (r.showClock) {
            String[] now = clockParts(r, cal);
            text(c, now[0], mid, base, 72f, skyQ.ink, head, Paint.Align.CENTER, -0.04f);
            if (now[1] != null) {
                float half = plain(null, now[0], 0, 0, 72f, 0, head, -0.04f) / 2f;
                text(c, now[1], mid + half + 6f, base, 14f, skyQ.ink, MED, Paint.Align.LEFT, 0f);
            }
        }
        base += 27f;
        plain(c, date(cal), mid - plain(null, date(cal), 0, 0, 15f, 0, head, 0f) / 2f, base, 15f, skyQ.ink, head, 0f);
        String use = phoneUse(r, screen);
        skyLine(c, use, mid, base + 20f, 12.5f, DaySky.W - 48f, MED, Paint.Align.CENTER);
        if (use != null) {
            fluidStrip(c, mid - 75f, base + 31f, screen, cal.get(Calendar.HOUR_OF_DAY));
        }
        headPills(c, mid, hh * 0.137f + dy - 70f, adjusted, true);
    }

    /**
     * The home screen of Clean is a calendar: the date and the time on a clear sky, the week under them with today marked, and the page of the
     * day, which reaches to the foot of the screen, with the edge of tomorrow's behind it. Returns where the page begins.
     */
    private float cleanHeader(Canvas c, float hh, float dy, Routine r, Calendar cal, boolean adjusted, ScreenTime.Result screen, Looks.Tok t) {
        final float f = Math.max(0.6f, Math.min(1.08f, hh / 873f));
        final float left = 24f, right = DaySky.W - 24f;
        final int ink = lookDark ? 0xFFDCE7FB : 0xFF0A1F44, mut = sky != null ? skyQ.mut : lookDark ? 0xFFA3B2CC : 0xFF44536E;
        float y = 78f * f + dy;
        plain(c, date(cal), left, y, 15.5f, ink, MED, 0f);
        String use = phoneUse(r, screen);
        skyLine(c, use, right, y, 13f, right - left - plain(null, date(cal), 0, 0, 15.5f, 0, MED, 0f) - 14f, REG, Paint.Align.RIGHT);
        if (use != null) {
            fluidStrip(c, right - 150f, y + 15f, screen, cal.get(Calendar.HOUR_OF_DAY));
        }
        headPills(c, left, y - 25f, adjusted, false);
        y += use != null ? 20f : 12f;
        if (r.showClock) {
            String[] now = clockParts(r, cal);
            final float size = 92f * f;
            y += size * 0.76f;
            float wide = plain(c, now[0], left - 5f, y, size, ink, REG, -0.045f);
            if (now[1] != null) text(c, now[1], left + wide + 2f, y, 18f, ink, MED, Paint.Align.LEFT, 0f);
        }
        y += 26f * f;
        cleanWeek(c, left - 5f, right + 5f, y, cal, ink, mut, t);
        final float page = y + 58f + 28f;
        cleanPage(c, page, hh, t);
        return page;
    }

    /** The page of the day from {@code page} to the foot of the screen, with the edge of tomorrow's behind it. */
    private void cleanPage(Canvas c, float page, float hh, Looks.Tok t) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(lookDark ? 0xFF1A2230 : 0xFFF1F6FE);
        rect.set(18f, page - 12f, DaySky.W - 18f, page + 40f);
        c.drawRoundRect(rect, 26f, 26f, p);
        p.setColor(lookDark ? 0xFF131519 : t.surface);
        rect.set(0f, page, DaySky.W, hh + 40f);
        c.drawRoundRect(rect, 32f, 32f, p);
    }

    /** The seven days of this week, from Monday as in the Routine tab, each with its letter and its date; today stands on the accent. */
    private void cleanWeek(Canvas c, float x0, float x1, float y, Calendar cal, int ink, int mut, Looks.Tok t) {
        final Calendar d = (Calendar) cal.clone();
        final int today = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;   // 0 is Monday
        d.add(Calendar.DAY_OF_MONTH, -today);
        final SimpleDateFormat letter = new SimpleDateFormat("EEEEE", Lang.locale());
        final float each = (x1 - x0 - 40f) / 6f;
        for (int i = 0; i < 7; i++) {
            final float mid = x0 + 20f + each * i;
            final boolean on = i == today;
            if (on) {
                p.setShader(null);
                p.setStyle(Paint.Style.FILL);
                p.setColor(cleanFill(t));
                rect.set(mid - 20f, y, mid + 20f, y + 58f);
                c.drawRoundRect(rect, 20f, 20f, p);
            }
            text(c, letter.format(d.getTime()), mid, y + 21f, 11.5f, on ? 0xFFFFFFFF : mut, MED, Paint.Align.CENTER, 0f);
            text(c, String.valueOf(d.get(Calendar.DAY_OF_MONTH)), mid, y + 43f, 16f, on ? 0xFFFFFFFF : ink, MED, Paint.Align.CENTER, 0f);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /** What the slot going on and today stand on in Clean, with white words. */
    private int cleanFill(Looks.Tok t) {
        return lookDark ? 0xFF1F4E9E : t.fill;
    }

    /** The whole day on one line, each slot as long as it lasts in the colour of its type, what is over paler, and a mark for now. */
    private void cleanDayLine(Canvas c, float x0, float x1, float y, Routine r, int tt, Looks.Tok t) {
        final int sheet = lookDark ? 0xFF131519 : t.surface;
        final int from = themeSc.start, to = Math.max(from + 1, themeSc.bedStart);
        String wake = Lang.tr("Wake " + Routine.formatTime(from, r.fmt24));
        String bed = Lang.tr((themeSc.hasSleep ? "Bed " : "End ") + Routine.formatTime(themeSc.bedStart, r.fmt24));
        text(c, wake, x0, y - 10f, 12.5f, skyQ.mut, REG, Paint.Align.LEFT, 0f);
        text(c, bed, x1, y - 10f, 12.5f, skyQ.mut, REG, Paint.Align.RIGHT, 0f);
        final float k = (x1 - x0) / (to - from);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        final int keep = c.save();
        for (Routine.Slot sl : themeSc.slots) {
            if (sl.block.kind == Routine.SLEEP || sl.start >= to) continue;
            final float a = x0 + (sl.start - from) * k, b = Math.max(a + 2f, x0 + (Math.min(to, sl.end) - from) * k - 2f);
            final int full = Looks.strong(lookDesign, lookDark, Looks.type(sl.block.kind, sl.block.sub)), pale = DaySky.mix(full, sheet, 0.66f);
            rect.set(a, y, b, y + 10f);
            p.setColor(sl.end <= tt || sl.block.skipped ? pale : full);
            c.drawRoundRect(rect, 3f, 3f, p);
            if (sl.start < tt && tt < sl.end && !sl.block.skipped) {   // the part of the slot going on that is over
                c.save();
                c.clipRect(a, y, x0 + (tt - from) * k, y + 10f);
                p.setColor(pale);
                c.drawRoundRect(rect, 3f, 3f, p);
                c.restore();
            }
        }
        c.restoreToCount(keep);
        final float at = x0 + Math.max(0f, Math.min(x1 - x0, (tt - from) * k));
        p.setColor(sheet);
        rect.set(at - 3.5f, y - 7f, at + 3.5f, y + 17f);
        c.drawRoundRect(rect, 3.5f, 3.5f, p);
        p.setColor(skyQ.ink);
        rect.set(at - 1.5f, y - 5f, at + 1.5f, y + 15f);
        c.drawRoundRect(rect, 1.5f, 1.5f, p);
    }

    private float twilightHeader(Canvas c, float hh, float dy, Routine r, Calendar cal, Plan.DayPlan day, ScreenTime.Result screen) {
        final float left = 24f;
        float base = hh * 0.13f + dy;
        if (r.showClock) {
            String[] now = clockParts(r, cal);
            float dw = plain(c, now[0], left - 2f, base, 74f, skyQ.ink, LIGHT, -0.03f);
            if (now[1] != null) text(c, now[1], left + dw + 4f, base, 19f, skyQ.ink, LIGHT, Paint.Align.LEFT, 0f);
        }
        base += 30f;
        plain(c, date(cal), left, base, 16f, skyQ.ink, REG, 0f);
        String use = phoneUse(r, screen);
        skyLine(c, use, DaySky.W - 24f, base, 13f, DaySky.W - 62f - plain(null, date(cal), 0, 0, 16f, 0, REG, 0f), REG, Paint.Align.RIGHT);
        base += 25f;
        // the three times of the day, as the older looks write them; smaller when they do not fit
        String first = day.sc.firstTaskStart >= 0 ? Routine.formatTime(day.sc.firstTaskStart, r.fmt24) : "none";
        String strip = Lang.tr("Wake " + Routine.formatTime(day.sc.start, r.fmt24)) + "   " + Lang.tr("First task " + first) + "   "
                + Lang.tr((day.sc.hasSleep ? "Bed " : "End ") + Routine.formatTime(day.sc.bedStart, r.fmt24));
        float size = 12.5f;
        while (measure(strip, size, MED, 0.02f) > DaySky.W - 48f && size > 7f) size *= 0.95f;
        text(c, strip, left, base, size, skyQ.mut, MED, Paint.Align.LEFT, 0.02f);
        if (use != null) {
            base += 18f;
            fluidStrip(c, left, base, screen, cal.get(Calendar.HOUR_OF_DAY));
        }
        headPills(c, left, hh * 0.13f + dy - 66f, day.adjusted, false);
        return base + 18f;
    }

    /** {digits, AM or PM (null on a 24-hour clock)}. */
    private static String[] clockParts(Routine r, Calendar cal) {
        String full = Routine.formatTime(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE), r.fmt24);
        int sp = full.indexOf(' ');
        return new String[]{sp > 0 ? full.substring(0, sp) : full, sp > 0 ? full.substring(sp + 1) : null};
    }

    private static String date(Calendar cal) {
        return new SimpleDateFormat("EEEE, d MMMM", Lang.locale()).format(cal.getTime());
    }

    /** "ADJUSTED FOR TODAY" and "LIBRARY MODE", over the time. */
    private void headPills(Canvas c, float x, float base, boolean adjusted, boolean centred) {
        boolean lib = live.libraryEndMs > 0;
        if (!adjusted && !lib) return;
        final float size = 7.5f;
        if (centred) {
            float wide = (adjusted ? measure("ADJUSTED FOR TODAY", size, BOLD, 0.1f) + size * 1.24f : 0f)
                    + (lib ? measure("LIBRARY MODE", size, BOLD, 0.1f) + size * 1.24f : 0f) + (adjusted && lib ? 6f : 0f);
            x -= wide / 2f;
        }
        if (adjusted) x += pill(c, "ADJUSTED FOR TODAY", x, base, size, skyQ.accText, skyPal, false) + 6f;
        if (lib) pill(c, "LIBRARY MODE", x, base, size, skyQ.accText, skyPal, false);
    }

    // ------------------------------------------------------------------ the day

    private Routine.Schedule themeSc;
    private java.util.List<Integer> themeRows = new java.util.ArrayList<>();
    private int themeCur = -1;

    /** The room between two rows, in each theme. */
    private float themeGap() {
        return 0f;
    }

    /** The room under the card of the slot going on in Clean (a part of its height). */
    private static final float CLEAN_UNDER = 6f;
    /** From the top of Clean's page to the card of the slot going on: the line of the day stands between. */
    private static final float CLEAN_HEAD = 70f;

    /** The height of the slot going on, with its to-dos and phone use. */
    private float themeNowH() {
        float lines = (curUse + curLines) * FluidRules.LINE;
        if (lines > 0) lines += 8f;
        return (lookDesign == Looks.SUNRISE ? 104f : lookDesign == Looks.CLEAN ? 96f + CLEAN_UNDER : 70f) + lines;
    }

    private float themeNeed(java.util.List<Integer> rows, int cur, float row) {
        float need = 0f;
        for (int i : rows) need += (i == cur ? themeNowH() : row) + themeGap();
        return rows.isEmpty() ? 0f : need - themeGap();
    }

    /**
     * Chooses the slots that are shown in {@code avail}: the one going on, then what comes after it down to the night; when there is not room for
     * all, those just before the night go first, and only then the lines of the slot going on. {@code past} also shows finished ones, as many as fit.
     */
    private void themePick(Plan.DayPlan day, float avail, float least, boolean past, boolean withLive) {
        Routine.Schedule sc = day.sc;
        int cur = day.cur;
        final int tt = day.tt;
        if (Routine.hasQuiet(sc)) {
            cur = Routine.visibleIndex(sc, cur);
            sc = Routine.withoutQuiet(sc);
        }
        final int n = sc.slots.size();
        themeSc = sc;
        themeRows = new java.util.ArrayList<>();
        curUse = 0;
        curLines = 0;
        themeCur = -1;
        if (n == 0) return;
        if (cur >= 0 && sc.slots.get(cur).block.kind == Routine.SLEEP) cur = -1;
        themeCur = cur;
        int focus = cur;
        if (focus < 0) {
            focus = n - 1;
            for (int i = 0; i < n; i++) {
                if (sc.slots.get(i).start > tt) {
                    focus = i;
                    break;
                }
            }
        }
        // Sunrise shows the slot going on and the three after it, as large as in its design; Clean six after it, as many as fit; Twilight the whole day
        final int ahead = lookDesign == Looks.TWILIGHT ? n : (lookDesign == Looks.CLEAN ? 6 : 3) + (cur >= 0 ? 1 : 2);
        for (int i = focus; i < n && themeRows.size() < ahead; i++) themeRows.add(i);
        if (withLive && cur >= 0) {
            curUse = Math.min(useLines.size(), MAX_USE_LINES);
            curLines = Math.min(live.items.size(), MAX_TODO_LINES);
        }
        while (themeNeed(themeRows, cur, least) > avail) {
            int last = themeRows.size() - 1;
            int drop = sc.slots.get(themeRows.get(last)).block.kind == Routine.SLEEP ? last - 1 : last;
            if (themeRows.size() > 2 && drop >= 0 && themeRows.get(drop) > focus) themeRows.remove(drop);
            else if (curLines > 0) curLines--;
            else if (curUse > 0) curUse--;
            else if (themeRows.size() > 1) themeRows.remove(last);
            else break;
        }
        for (int i = focus - 1; past && i >= 0; i--) {
            themeRows.add(0, i);
            if (themeNeed(themeRows, cur, least) > avail) {
                themeRows.remove(0);
                break;
            }
        }
    }

    private void themeDay(Canvas c, float from, float bottom, Plan.DayPlan day, Routine r, boolean withLive) {
        final Looks.Tok t = Looks.tok(lookDesign, lookDark);
        final boolean clean = lookDesign == Looks.CLEAN, twilight = lookDesign == Looks.TWILIGHT;
        final float most = clean ? 52f : twilight ? 38f : 46f;
        final float least = clean ? 43f : twilight ? 29f : 42f;
        final float inset = twilight ? 10f : 0f;   // the panel round the day
        final float avail = bottom - from - 2 * inset - (clean ? CLEAN_HEAD : 0f);
        themePick(day, avail, least, twilight, withLive);
        final int n = themeRows.size();
        if (n == 0) return;
        final int plain = n - (themeCur >= 0 && themeRows.contains(themeCur) ? 1 : 0);
        float row = plain == 0 ? most : (avail - themeNeed(themeRows, themeCur, 0f)) / plain;
        row = Math.max(least, Math.min(most, row));
        float need = themeNeed(themeRows, themeCur, row);
        float y = clean ? from + CLEAN_HEAD : Math.max(from + inset, bottom - inset - need);   // Clean reads from the top of its page down
        final float x0 = clean ? 20f : twilight ? 28f : 20f;
        final float x1 = DaySky.W - x0;
        if (clean) {
            cleanDayLine(c, 24f, DaySky.W - 24f, from + 40f, r, day.tt, t);
        } else if (twilight) {
            rect.set(16f, y - inset, DaySky.W - 16f, bottom);
            glass(c, rect.left, rect.top, rect.right, rect.bottom, 24f, lookDark ? 0xCC0A1110 : 0xD9FFFFFF, lookDark ? 0x1AFFFFFF : 0x14006A60);
        }
        for (int i : themeRows) {
            Routine.Slot sl = themeSc.slots.get(i);
            boolean now = i == themeCur;
            boolean done = !now && sl.end <= day.tt && sl.block.kind != Routine.SLEEP && !sl.block.skipped && !sl.block.isGap();
            float h = now ? themeNowH() : row;
            if (now) {
                themeNow(c, x0, x1, y, h, r, sl, day.tt, t);
                if (withLive && !fluidMoving) {
                    cardPx.set((x0 - 6f) * fluidK, y * fluidK, (x1 + 6f) * fluidK, (y + h - (clean ? CLEAN_UNDER : 0f)) * fluidK);
                    cardSet = true;
                }
            } else {
                themeRow(c, x0, x1, y, h, r, sl, done, t);
                if (clean && i != themeRows.get(n - 1)) {   // a hairline between two rows
                    p.setShader(null);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(lookDark ? 0xFF262A31 : 0xFFE6EAF2);
                    c.drawRect(x0 + 4f, y + h - 1f, x1 - 4f, y + h, p);
                }
            }
            y += h + themeGap();
        }
    }

    /** A slot that is not going on now. A finished or skipped one is struck out. */
    private void themeRow(Canvas c, float x0, float x1, float y, float h, Routine r, Routine.Slot sl, boolean done, Looks.Tok t) {
        final DaySky.Panel q = skyQ;
        final boolean clean = lookDesign == Looks.CLEAN, twilight = lookDesign == Looks.TWILIGHT;
        final boolean dim = done || sl.block.skipped;
        final int kind = sl.block.kind;
        final float cy = y + h / 2f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        String time = Routine.formatTime(sl.start, r.fmt24);
        String length = Routine.formatDuration(Math.max(0, sl.end - sl.start));
        final float size = clean ? 16f : 15f, small = 12.5f;
        final float base = DaySky.baseline(cy - 10f, 20f, size), sbase = DaySky.baseline(cy - 10f, 20f, small);
        float nameX, right;
        if (clean) {
            // as an agenda has it: a stroke in the colour of the type, when it starts, its name, and how long it lasts
            p.setColor(dim ? DaySky.mix(q.mut, q.sheet, 0.5f) : Looks.strong(lookDesign, lookDark, Looks.type(kind, sl.block.sub)));
            rect.set(x0 + 4f, cy - 11f, x0 + 8f, cy + 11f);
            c.drawRoundRect(rect, 2f, 2f, p);
            text(c, digits(time), x0 + 18f, sbase, 14f, dim ? q.doneInk : q.mut, REG, Paint.Align.LEFT, 0f);
            nameX = x0 + 66f;
            right = x1 - 4f - text(c, length, x1 - 4f, sbase, 13f, dim ? q.doneInk : q.mut, REG, Paint.Align.RIGHT, 0f) - 10f;
        } else {
            float timeW = r.fmt24 || twilight ? 44f : 62f;
            if (twilight) {   // the time against a small ring
                text(c, digits(time), x0 + timeW, sbase, small, dim ? q.doneInk : q.mut, REG, Paint.Align.RIGHT, 0f);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.8f);
                p.setColor(dim ? q.doneInk : DaySky.mix(t.kinds[kind], q.mut, 0.25f));
                c.drawCircle(x0 + timeW + 16f, cy, 3.8f, p);
                p.setStyle(Paint.Style.FILL);
                nameX = x0 + timeW + 32f;
            } else {
                text(c, digits(time), x0, sbase, 13f, q.mut, plainFace(), Paint.Align.LEFT, 0f);
                nameX = x0 + 58f;
            }
            right = x1 - text(c, length, x1, sbase, small, dim ? q.doneInk : q.mut, plainFace(), Paint.Align.RIGHT, 0f) - 10f;
        }
        String tag = skyTag(sl);
        final float tagSize = 6.8f;
        float tagW = tag == null ? 0f : measure(tag, tagSize, BOLD, 0.1f) + tagSize * 1.24f + 6f;
        String phone = skyPhoneTag(sl, done);
        float pw = phone == null ? 0f : measure(phone, 10f, MED, 0f) + 8f;
        String name = fit(sl.block.title.isEmpty() ? "Untitled" : sl.block.title, size, REG, right - nameX - tagW - pw);
        float tw = text(c, name, nameX, base, size, dim ? q.doneInk : q.ink, plainFace(), Paint.Align.LEFT, 0f);
        if (sl.block.skipped) {   // struck through only when it was skipped; what is done is quieter
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(q.doneInk);
            c.drawLine(nameX, base - size * 0.32f, nameX + tw, base - size * 0.32f, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (tag != null) pill(c, tag, nameX + tw + 6f, base - 1f, tagSize, q.accText, skyPal, false);
        if (phone != null) text(c, phone, right, base - 1f, 10f, warn(t), MED, Paint.Align.RIGHT, 0f);
    }

    /** "12:25" of "12:25 PM": the rows of the design have the digits alone. */
    private static String digits(String time) {
        int sp = time.indexOf(' ');
        return sp > 0 ? time.substring(0, sp) : time;
    }

    /** The typeface of ordinary words in the theme being drawn. */
    private Typeface plainFace() {
        return lookDesign == Looks.SUNRISE ? LookStore.words(lookDesign, false) : REG;
    }

    private int warn(Looks.Tok t) {
        return lookDesign == Looks.SUNRISE ? 0xFFFFB4AB : t.red;
    }

    /** The slot going on: its name, how long is left, how far through it is, and its phone use and to-dos. */
    private void themeNow(Canvas c, float x0, float x1, float y, float h, Routine r, Routine.Slot sl, int tt, Looks.Tok t) {
        final boolean clean = lookDesign == Looks.CLEAN, twilight = lookDesign == Looks.TWILIGHT;
        final DaySky.Panel was = skyQ;
        final Palette wasPal = skyPal;
        float pad = clean ? 18f : twilight ? 6f : 0f;
        int track, bar;
        if (clean) {
            rect.set(x0, y, x1, y + h - CLEAN_UNDER);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(cleanFill(t));
            c.drawRoundRect(rect, 24f, 24f, p);
            DaySky.Panel q = new DaySky.Panel();
            q.dark = true;
            q.k = t.kinds;
            q.ink = q.mut = q.acc = q.accText = q.doneInk = 0xFFFFFFFF;
            q.sheet = cleanFill(t);
            skyQ = q;
            skyPal = new Palette(q.sheet, q.sheet, q.ink, q.mut, 0x40FFFFFF, q.acc, t.fill, q.k, new int[q.k.length]);
            track = 0x66FFFFFF;
            bar = 0xFFFFFFFF;
        } else if (twilight) {
            rect.set(x0 - 6f, y, x1 + 6f, y + h);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(t.tonal);
            c.drawRoundRect(rect, 14f, 14f, p);
            track = DaySky.alpha(t.ink, 0.22f);
            bar = t.accent;
        } else {
            track = 0xFF4A5E84;
            bar = 0xFFE3C27E;
        }
        final DaySky.Panel q = skyQ;
        final float timeW = 44f;
        final float left = twilight ? x0 + timeW + 32f : x0 + pad;
        final float right = x1 - pad;
        String tag = skyTag(sl);
        String title = sl.block.title.isEmpty() ? Routine.KIND_NAMES[sl.block.kind] : sl.block.title;
        final boolean changed = sl.block.live != 0 || live.breakUntilMs > 0;
        String sub;
        if (changed) sub = skyNowText(sl, r, tt);
        else {
            String range = Routine.formatTime(sl.start, r.fmt24) + " – " + Routine.formatTime(sl.end, r.fmt24);
            if (live.use != null && live.use.known) {
                sub = range + " · Focused " + fluidDur((int) Math.round(Math.max(0L, live.use.workedMs - live.use.offMs) / 60000.0));
            } else {
                String kept = fluidDur(Math.max(0, sl.end - tt)) + " left";
                String type = sl.block.sub.isEmpty() || Routine.isOther(sl.block.sub) ? Routine.KIND_NAMES[sl.block.kind] : sl.block.sub;
                sub = lookDesign == Looks.SUNRISE ? kept : Lang.tr(type) + " · " + Lang.tr(kept);
            }
        }
        float barY, first;
        if (clean) {
            float tagW = tag == null ? 0f : pill(c, tag, right, y + 25f, 7f, q.ink, skyPal, true) + 8f;
            text(c, fit(sub, 13.5f, REG, right - left - tagW), left, y + 27f, 13.5f, q.ink, REG, Paint.Align.LEFT, 0f);
            float size = 24f;
            while (size > 18f && measure(title, size, MED, 0f) > right - left) size -= 1f;
            text(c, fit(title, size, MED, right - left), left, y + 56f, size, q.ink, MED, Paint.Align.LEFT, 0f);
            barY = y + 75f;
            first = barY + 30f;
        } else if (twilight) {
            float base = y + 25f;
            text(c, digits(Routine.formatTime(sl.start, r.fmt24)), x0 + timeW, base, 12.5f, q.mut, REG, Paint.Align.RIGHT, 0f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(t.accent);
            c.drawCircle(x0 + timeW + 16f, base - 4.5f, 5f, p);
            float tagW = tag == null ? 0f : pill(c, tag, right, base - 1f, 6.8f, q.accText, skyPal, true) + 8f;
            text(c, fit(title, 15.5f, MED, right - left - tagW), left, base, 15.5f, q.ink, MED, Paint.Align.LEFT, 0f);
            text(c, fit(sub, 12.5f, REG, right - left), left, base + 18f, 12.5f, q.mut, REG, Paint.Align.LEFT, 0f);
            barY = base + 30f;
            first = barY + 26f;
        } else {
            float tagW = tag == null ? 0f : pill(c, tag, right, y + 15f, 7f, q.accText, skyPal, true) + 8f;
            text(c, fit(sub, 13f, plainFace(), right - left - tagW), left, y + 16f, 13f, q.mut, plainFace(), Paint.Align.LEFT, 0f);
            float size = 33f;
            while (size > 22f && measure(title, size, head, -0.03f) > right - left) size -= 1f;
            text(c, fit(title, size, head, right - left), left, y + 56f, size, q.ink, head, Paint.Align.LEFT, -0.03f);
            barY = y + 76f;
            first = barY + 32f;
        }
        if (sl.block.live == 0 || sl.block.live == Routine.LIVE_BREAK) {
            float thick = clean ? 4f : twilight ? 4f : 8f;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(track);
            rect.set(left, barY - thick / 2f, right, barY + thick / 2f);
            c.drawRoundRect(rect, thick / 2f, thick / 2f, p);
            p.setColor(bar);
            rect.set(left, barY - thick / 2f, left + Math.max(thick, (right - left) * FluidRules.progress(tt, sl.start, sl.end)), barY + thick / 2f);
            c.drawRoundRect(rect, thick / 2f, thick / 2f, p);
        }
        if (curUse > 0) fluidUseBlock(c, left, right, first, skyPal);
        if (curLines > 0) fluidTodoBlock(c, left, right, first + curUse * FluidRules.LINE, skyPal, q.acc);
        skyQ = was;
        skyPal = wasPal;
    }

    // ------------------------------------------------------------------ Fluid Horizon: the sun arc layout

    /**
     * The sun arc layout (see {@link SunRules}): the day from waking up to bedtime as the path of the sun, every slot a part of it, with the sun
     * at this minute and the time and the date under it; below, the slot going on on a frosted card with its to-dos and phone use, and what
     * comes after it. On a locked phone the arc and the words in it make room for the clock of the phone.
     */
    private void sunScreen(Canvas c, float hh, float dy, Routine r, Plan.DayPlan day, Plan.Transition change, Calendar cal, int nowMin,
                           ScreenTime.Result screen) {
        final Plan.DayPlan head = (change != null && change.progress >= 0.5f) ? change.to : day;
        final float top;
        if (lockTop > 0f) {
            top = hh * lockTop;
        } else {
            final float endY = hh * SunRules.ARC_END + dy, rise = SunRules.rise(hh);
            sunArc(c, endY, rise, hh, head, r);
            sunWords(c, endY, rise, r, cal, head.adjusted, screen);
            top = endY + SunRules.DAY_DROP;
        }
        final float extra = hh * (r.bottomPct - 9) / 100f;
        final float creditBase = hh - 27.4f - Math.max(barLift(), extra);
        float bottom = Math.min(hh - (r.showMark ? 58f : 40f) - extra, hh - 24f) - footRoom;
        bottom = Math.min(bottom, (r.showMark ? creditBase - 28f : hh - barRoom()) - footRoom);
        if (change == null) {
            sunDay(c, top, bottom, day, r, true);
        } else {
            float span = (bottom - top) + 8f;
            float shift = change.progress * span;
            int clip = c.save();
            c.clipRect(0, top - 4f, DaySky.W, bottom + 4f);
            c.save();
            c.translate(0, -shift);
            sunDay(c, top, bottom, day, r, true);
            c.restore();
            c.save();
            c.translate(0, span - shift);
            sunDay(c, top, bottom, change.to, change.to.routine, false);
            c.restore();
            c.restoreToCount(clip);
        }
        if (r.showMark) fluidCredit(c, creditBase);
    }

    /** Inside the arc, in the middle: the time, the date and the phone use of the day; and over the time what is special about today. */
    private void sunWords(Canvas c, float endY, float rise, Routine r, Calendar cal, boolean adjusted, ScreenTime.Result screen) {
        final float mid = SunRules.ARC_CX, f = Math.min(1f, rise / 205f);
        final String use = phoneUse(r, screen);
        float base = endY - (use != null ? 56f : skyWords != null ? 48f : 40f) * f;   // the date
        if (r.showClock) {
            String[] now = clockParts(r, cal);
            final float size = 74f * f, clock = base - 28f * f;
            text(c, now[0], mid, clock, size, skyQ.ink, LIGHT, Paint.Align.CENTER, -0.03f);
            if (now[1] != null) {
                float half = plain(null, now[0], 0, 0, size, 0, LIGHT, -0.03f) / 2f;
                text(c, now[1], mid + half + 5f, clock, 14f, skyQ.mut, MED, Paint.Align.LEFT, 0f);
            }
            headPills(c, mid, clock - size * 0.72f - 17f * f, adjusted, true);
        } else {
            base -= 26f * f;
            headPills(c, mid, base - 32f * f, adjusted, true);
        }
        text(c, date(cal), mid, base, r.showClock ? 15f : 19f, skyQ.ink, MED, Paint.Align.CENTER, 0f);
        skyLine(c, use, mid, base + 21f, 13f, 256f, REG, Paint.Align.CENTER);
        if (use != null) {
            fluidStrip(c, mid - 75f, base + 35f, screen, cal.get(Calendar.HOUR_OF_DAY));
        }
    }

    /** The path of the sun: every slot in the colour of its kind, what is over paler, and the sun with its light on the sky round it. */
    private void sunArc(Canvas c, float endY, float rise, float hh, Plan.DayPlan day, Routine r) {
        final DaySky.Panel q = skyQ;
        final int sun = q.dark ? 0xFFFBBF4D : 0xFFF59E0B;
        final Routine.Schedule sc = day.sc;
        final int wake = sc.start, bed = Math.max(wake + 1, sc.bedStart);
        final float t = SunRules.dayFraction(day.tt, wake, bed);
        final float sx = SunRules.arcX(t), sy = SunRules.arcY(t, endY, rise);
        final boolean moon = sky != null && !sky.up;   // the real sun has set: the moon goes the rest of the way
        final float a = (SunRules.sunUp(day.tt, wake, bed) ? 1f : 0.45f) * (sky == null ? 1f : 0.25f + 0.75f * sky.through());
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);   // a gradient is multiplied by the paint's alpha: start opaque
        p.setShader(new RadialGradient(sx, sy, 190f, new int[]{DaySky.alpha(moon ? SkyTones.MOON : sun, (q.dark ? 0.34f : 0.42f) * a * (moon ? 0.4f : 1f)),
                DaySky.alpha(moon ? SkyTones.MOON : sun, 0.10f * a * (moon ? 0.4f : 1f)), DaySky.alpha(sun, 0f)},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(sx, sy, 190f, p);
        p.setShader(null);
        // one unit of the arc in minutes: the room left between two slots is the same everywhere
        final float gap = SunRules.ARC_GAP / (float) (Math.PI * (SunRules.ARC_HALF + rise) / 2.0);
        for (Routine.Slot sl : sc.slots) {
            if (sl.block.kind == Routine.SLEEP || sl.start >= bed || sl.end <= wake) continue;
            final float t0 = SunRules.dayFraction(sl.start, wake, bed) + gap, t1 = Math.max(t0 + 0.002f, SunRules.dayFraction(sl.end, wake, bed) - gap);
            final int col = q.k[sl.block.kind >= 0 && sl.block.kind < q.k.length ? sl.block.kind : 0];
            if (sl.block.skipped || sl.block.isGap()) sunSlot(c, t0, t1, endY, rise, DaySky.alpha(q.mut, 0.28f));
            else if (sl.end <= day.tt) sunSlot(c, t0, t1, endY, rise, DaySky.alpha(col, 0.3f));
            else if (sl.start < day.tt) {
                sunSlot(c, t0, Math.max(t0, Math.min(t, t1)), endY, rise, DaySky.alpha(col, 0.3f));
                sunSlot(c, Math.max(t0, Math.min(t, t1)), t1, endY, rise, col);
            } else sunSlot(c, t0, t1, endY, rise, col);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(q.dark ? DaySky.mix(FluidRules.DARK_BG_TOP, sun, 0.10f) : DaySky.mix(FluidRules.LIGHT_BG_TOP, 0xFFFFFFFF, 0.6f));   // clear of the line of the day
        c.drawCircle(sx, sy, SunRules.SUN_R + 4.5f, p);
        if (moon) {
            sunMoon.crescent(c, sx, sy, SunRules.SUN_R, q.dark ? SkyTones.MOON : 0xFF5E6E86);
        } else {
            p.setColor(DaySky.mix(sun, q.dark ? 0xFF3A4750 : 0xFFB9C4C8, 1f - a));
            c.drawCircle(sx, sy, SunRules.SUN_R, p);
        }
        // its two ends: when the day begins and when it is over
        text(c, Lang.tr("Wake " + Routine.formatTime(wake, r.fmt24)), 24f, endY + SunRules.ENDS_DROP, 12.5f, q.mut, REG, Paint.Align.LEFT, 0f);
        text(c, Lang.tr((sc.hasSleep ? "Bed " : "End ") + Routine.formatTime(sc.bedStart, r.fmt24)), DaySky.W - 24f, endY + SunRules.ENDS_DROP, 12.5f, q.mut, REG, Paint.Align.RIGHT, 0f);
    }

    /** The part of the arc from {@code t0} to {@code t1}. */
    private void sunSlot(Canvas c, float t0, float t1, float endY, float rise, int color) {
        if (t1 <= t0) return;
        final int n = Math.max(2, Math.round((t1 - t0) * 120f));
        path.reset();
        for (int i = 0; i <= n; i++) {
            float t = t0 + (t1 - t0) * i / n, x = SunRules.arcX(t), y = SunRules.arcY(t, endY, rise);
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(SunRules.ARC_WIDE);
        p.setColor(color);
        c.drawPath(path, p);
        p.setStrokeJoin(Paint.Join.MITER);
        p.setStyle(Paint.Style.FILL);
    }

    /** The slot going on, on its card, and what comes after it, as many as fit. */
    private void sunDay(Canvas c, float top, float bottom, Plan.DayPlan day, Routine r, boolean withLive) {
        Routine.Schedule sc = day.sc;
        int cur = day.cur;
        final int tt = day.tt;
        if (Routine.hasQuiet(sc)) {
            cur = Routine.visibleIndex(sc, cur);
            sc = Routine.withoutQuiet(sc);
        }
        final int n = sc.slots.size();
        skyEnd = top;
        curUse = 0;
        curLines = 0;
        if (n == 0) return;
        if (cur >= 0 && sc.slots.get(cur).block.kind == Routine.SLEEP) cur = -1;
        int next = cur + 1;
        if (cur < 0) {
            next = n - 1;
            for (int i = 0; i < n; i++) {
                if (sc.slots.get(i).start > tt) {
                    next = i;
                    break;
                }
            }
        }
        final boolean card = cur >= 0;
        final float avail = bottom - top;
        final int use = withLive && card ? Math.min(useLines.size(), MAX_USE_LINES) : 0;
        final int todo = withLive && card ? Math.min(live.items.size(), MAX_TODO_LINES) : 0;
        final int[] fit = SunRules.fit(avail, card, use + todo, n - next);
        curUse = Math.min(use, fit[1]);
        curLines = fit[1] - curUse;
        final float row = SunRules.row(avail, card, fit[1], fit[0]);
        float y = top;
        if (card) {
            final float h = SunRules.cardH(fit[1]);
            sunCard(c, y, h - SunRules.CARD_GAP, r, sc.slots.get(cur), tt);
            if (withLive && !fluidMoving) {
                // where a swipe to the right or a long press opens the quick card, and what the walkthrough points at
                cardPx.set(20f * fluidK, y * fluidK, (DaySky.W - 20f) * fluidK, (y + h - SunRules.CARD_GAP) * fluidK);
                cardSet = true;
            }
            y += h;
        }
        for (int i = 0; i < fit[0]; i++) {
            sunRow(c, y, row, r, sc.slots.get(next + i));
            y += row;
        }
        skyEnd = y;
    }

    /** The colour of a kind of slot for words: a little deeper than on the arc, so small letters can be read. */
    private int sunWord(int kind) {
        return DaySky.mix(skyQ.k[kind >= 0 && kind < skyQ.k.length ? kind : 0], skyQ.ink, skyQ.dark ? 0.12f : 0.3f);
    }

    /** The slot going on: its type and how long is left, its name, how far it is, and its phone use and to-dos. */
    private void sunCard(Canvas c, float y, float h, Routine r, Routine.Slot sl, int tt) {
        final DaySky.Panel q = skyQ;
        glass(c, 20f, y, DaySky.W - 20f, y + h, 26f, q.dark ? FluidRules.DARK_GLASS : FluidRules.LIGHT_GLASS,
                q.dark ? FluidRules.DARK_GLASS_BORDER : FluidRules.LIGHT_GLASS_BORDER);
        final float left = 40f, right = DaySky.W - 40f;
        final int kind = sl.block.kind, color = sunWord(kind);
        final String tag = skyTag(sl);
        final float base = y + 29f;
        if (sl.block.live != 0 || live.breakUntilMs > 0) {
            float tagW = tag == null ? 0f : pill(c, tag, right, base - 1f, 6.8f, q.accText, skyPal, true) + 8f;
            text(c, fit(skyNowText(sl, r, tt), 13.5f, MED, right - left - tagW), left, base, 13.5f, color, MED, Paint.Align.LEFT, 0f);
        } else {
            String type = Lang.tr(sl.block.sub.isEmpty() || Routine.isOther(sl.block.sub) ? Routine.KIND_NAMES[kind] : sl.block.sub);
            if (live.use != null && live.use.known) {
                type += " · " + Lang.tr("Focused " + fluidDur((int) Math.round(Math.max(0L, live.use.workedMs - live.use.offMs) / 60000.0)));
            }
            float used = tag != null ? pill(c, tag, right, base - 1f, 6.8f, q.accText, skyPal, true)
                    : text(c, fluidDur(Math.max(0, sl.end - tt)) + " left", right, base, 13.5f, q.mut, REG, Paint.Align.RIGHT, 0f);
            text(c, fit(type, 13.5f, MED, right - left - used - 10f), left, base, 13.5f, color, MED, Paint.Align.LEFT, 0f);
        }
        String title = sl.block.title.isEmpty() ? Routine.KIND_NAMES[kind] : sl.block.title;
        float size = 24f;
        while (size > 18f && measure(title, size, MED, 0f) > right - left) size -= 1f;
        text(c, fit(title, size, MED, right - left), left, y + 57f, size, q.ink, MED, Paint.Align.LEFT, 0f);
        if (sl.block.live == 0 || sl.block.live == Routine.LIVE_BREAK) {
            final float by = y + 75f;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(DaySky.alpha(q.ink, 0.13f));
            rect.set(left, by - 2.5f, right, by + 2.5f);
            c.drawRoundRect(rect, 2.5f, 2.5f, p);
            p.setColor(q.k[kind >= 0 && kind < q.k.length ? kind : 0]);
            rect.set(left, by - 2.5f, left + Math.max(5f, (right - left) * FluidRules.progress(tt, sl.start, sl.end)), by + 2.5f);
            c.drawRoundRect(rect, 2.5f, 2.5f, p);
        }
        final float first = y + 105f;
        if (curUse > 0) fluidUseBlock(c, left, right, first, skyPal);
        if (curLines > 0) fluidTodoBlock(c, left, right, first + curUse * FluidRules.LINE, skyPal, q.acc);
    }

    /** A slot still to come: a dot in the colour of its kind, its time, its name and how long it is (a skipped one is struck out). */
    private void sunRow(Canvas c, float y, float h, Routine r, Routine.Slot sl) {
        final DaySky.Panel q = skyQ;
        final int kind = sl.block.kind;
        final boolean skipped = sl.block.skipped;
        final float base = y + h / 2f + 5.4f, right = DaySky.W - 40f, nameX = 106f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(skipped ? q.doneInk : q.k[kind >= 0 && kind < q.k.length ? kind : 0]);
        c.drawCircle(44f, y + h / 2f, 4.5f, p);
        text(c, digits(Routine.formatTime(sl.start, r.fmt24)), 58f, base - 0.5f, 14f, skipped ? q.doneInk : q.mut, REG, Paint.Align.LEFT, 0f);
        float lw = text(c, Routine.formatDuration(sl.end - sl.start), right, base - 0.5f, 13f, skipped ? q.doneInk : q.mut, REG, Paint.Align.RIGHT, 0f);
        String tag = skyTag(sl);
        final float tagSize = 6.4f;
        final float tagW = tag == null ? 0f : measure(tag, tagSize, BOLD, 0.1f) + tagSize * 1.24f + 5f;
        String title = fit(sl.block.title.isEmpty() ? "Untitled" : sl.block.title, 16.5f, REG, right - nameX - lw - tagW - 10f);
        float tw = text(c, title, nameX, base, 16.5f, skipped ? q.doneInk : q.ink, REG, Paint.Align.LEFT, 0f);
        if (skipped) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(0.9f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(DaySky.alpha(q.doneInk, 0.9f));
            c.drawLine(nameX, base - 5f, nameX + tw, base - 5f, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (tag != null) pill(c, tag, nameX + tw + 5f, base - 0.5f, tagSize, skipped ? q.mut : q.acc, skyPal, false);
    }

    /** A length of time as the design writes it: "24m", "2h", "1h 36m". */
    private static String fluidDur(int m) {
        return m < 60 ? m + "m" : Routine.formatDuration(m);
    }

    /** "© 2026 | Developed by Code Avirata" in one quiet line in the middle, near the bottom. */
    private float barLift() {
        final float bar = barShare * DaySky.W;
        return bar > 32f ? bar - 18f : 0f;   // the thin bar of the gestures leaves the credit where the design has it; three buttons lift it over them
    }

    /** The top of the credit in the looks that write it at the foot of the screen, in pixels of a picture {@code w} by {@code h}. */
    static float creditTop(float barShare, Routine r, float w, float h) {
        final float hh = h * DaySky.W / w, bar = barShare * DaySky.W;
        return (hh - 27.4f - Math.max(bar > 32f ? bar - 18f : 0f, hh * (r.bottomPct - 9) / 100f) - 10f) * w / DaySky.W;
    }

    /** What the last row keeps clear of at the foot of the screen when no credit stands under it. */
    private float barRoom() {
        return barShare * DaySky.W + 14f;
    }

    private void fluidCredit(Canvas c, float base) {
        final String line = "\u00a9 2026 | Developed by Code Avirata";
        float w = plain(null, line, 0, 0, 11f, 0, REG, 0.02f);
        plain(c, line, (DaySky.W - w) / 2f, base, 11f, DaySky.alpha(skyQ.mut, 0.8f), REG, 0.02f);
    }

    /** The clock, the date with the phone use so far, and the strip of the hours of phone use. Returns where the header ends. */
    private float fluidHeader(Canvas c, float hh, float dy, Routine r, Calendar cal, int nowMin, boolean adjusted, ScreenTime.Result screen) {
        final float left = FluidRules.HEAD_LEFT;
        final Locale loc = Lang.locale();
        float clockBase = hh * FluidRules.CLOCK_BASE + dy;
        float px = left;
        if (adjusted) px += pill(c, "ADJUSTED FOR TODAY", px, clockBase - 72f, 6.8f, skyQ.accText, skyPal, false) + 4f;
        if (live.libraryEndMs > 0) pill(c, "LIBRARY MODE", px, clockBase - 72f, 6.8f, skyQ.accText, skyPal, false);
        if (r.showClock) {
            String full = Routine.formatTime(nowMin, r.fmt24);
            int sp = full.indexOf(' ');
            String digits = sp > 0 ? full.substring(0, sp) : full;
            String ap = sp > 0 ? full.substring(sp + 1) : null;
            float dw = text(c, digits, left, clockBase, 62f, skyQ.ink, LIGHT, Paint.Align.LEFT, -0.03f);
            if (ap != null) text(c, ap, left + dw + 6f, clockBase, 15f, skyQ.accText, BOLD, Paint.Align.LEFT, 0.06f);
        }
        String date = new SimpleDateFormat("EEE, d MMM", loc).format(cal.getTime());
        float dateBase = hh * FluidRules.DATE_BASE + dy;
        String use = null;
        if (r.showScreen && screen != null) use = "Phone use " + fluidDur((int) Math.round(screen.totalMs / 60000.0));
        float dwid = text(c, date, left, dateBase, 14f, skyQ.mut, REG, Paint.Align.LEFT, 0f);
        if (use != null || skyWords != null) {
            float dot = left + dwid + 9f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(skyQ.mut);
            c.drawCircle(dot, dateBase - 4.6f, 1.1f, p);
            skyLine(c, use, dot + 9f, dateBase, 14f, DaySky.W - 40f - dot - 9f, REG, Paint.Align.LEFT);
        }
        float stripY = hh * FluidRules.STRIP_TOP + dy;
        if (r.showScreen && screen != null) fluidStrip(c, left + 1.3f, stripY, screen, nowMin / 60);
        return stripY + 8f;
    }

    /**
     * One small mark for each hour of the day, 6.33 apart: a short dash for an hour with no phone use (and for the hours still to come), and a
     * rounded mark that grows with how much of the hour the phone was used.
     */
    private void fluidStrip(Canvas c, float x0, float y, ScreenTime.Result s, int nowHour) {
        final float step = 6.33f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        for (int hr = 0; hr < 24; hr++) {
            float cx = x0 + 2f + hr * step;
            long ms = hr < s.hourMs.length ? s.hourMs[hr] : 0L;
            if (hr > nowHour || ms <= 0L) {
                p.setColor(DaySky.alpha(skyQ.mut, 0.3f));
                rect.set(cx - 2.05f, y - 0.75f, cx + 2.05f, y + 0.75f);
                c.drawRoundRect(rect, 0.75f, 0.75f, p);
            } else {
                float frac = Math.min(1f, ms / 3600000f);
                float bh = 2.6f + frac * 4.6f;
                p.setColor(DaySky.alpha(skyQ.mut, 0.9f));
                rect.set(cx - 1.8f, y + 0.9f - bh, cx + 1.8f, y + 0.9f);
                c.drawRoundRect(rect, 1.8f, 1.8f, p);
            }
        }
    }

    /**
     * The 24-hour line on the right edge with a tick every hour (a longer one and a label every six), and the mark at this minute: a dot with
     * a soft ring on the line, a short arm with a small dot on its left, and a trail that fades down the line into the hours to come.
     */
    private void fluidScrubber(Canvas c, float hh, int nowMin) {
        final float x = DaySky.W - FluidRules.SCRUB_FROM_RIGHT;
        final float top = hh * Math.max(FluidRules.SCRUB_TOP, lockTop);
        final float bot = hh * FluidRules.SCRUB_BOTTOM;
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(1f);
        p.setColor(DaySky.alpha(skyQ.mut, 0.4f));
        c.drawLine(x, top, x, bot, p);
        for (int hr = 0; hr <= 24; hr++) {
            float y = FluidRules.minuteY(hr * 60, top, bot);
            boolean major = FluidRules.isMajorHour(hr);
            p.setColor(DaySky.alpha(skyQ.mut, major ? 0.55f : 0.32f));
            c.drawLine(x - (major ? 7.1f : 4.6f), y, x, y, p);
            if (major) {
                text(c, FluidRules.hourLabel(hr), x + 4.2f, y + 3.6f, 10f, DaySky.alpha(skyQ.mut, 0.8f), REG, Paint.Align.LEFT, 0f);
            }
        }
        float ny = FluidRules.minuteY(nowMin, top, bot);
        float end = Math.min(bot, ny + 45f);
        if (end > ny + 1f) {
            p.setColor(0xFF000000);   // the trail's own alpha does the fading; the paint must not dim it again
            p.setShader(new android.graphics.LinearGradient(0, ny, 0, end, DaySky.alpha(skyQ.acc, 0.85f), DaySky.alpha(skyQ.acc, 0f), Shader.TileMode.CLAMP));
            p.setStrokeWidth(2.6f);
            c.drawLine(x, ny, x, end, p);
            p.setShader(null);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(DaySky.alpha(skyQ.acc, 0.2f));
        c.drawCircle(x, ny, 9f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(skyQ.acc);
        c.drawLine(x - 5f, ny, x - 17f, ny, p);   // the 12 long stem that points left
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x - 17f, ny, 2f, p);
        c.drawCircle(x, ny, 5f, p);   // the live node: 10 across
    }

    /** The least the plain rows are shrunk to, so a long day shows fewer rows rather than cramped ones. */
    private static final float FLUID_MIN_ROWS = 0.82f;

    /** The height of the rows in {@code rows}, with the plain rows (not the card) at the scale {@code s}. */
    private float fluidNeed(Routine.Schedule sc, java.util.List<Integer> rows, int cur, int lines, float s) {
        float t = 0;
        for (int i : rows) {
            boolean now = i == cur;
            float rh = FluidRules.rowH(sc.slots.get(i).block.kind, now, lines);
            t += (now ? rh : rh * s) + 2f;
        }
        return t - 2f;
    }

    /** The schedule: the slot before the one going on (struck), the one going on on its card, and what comes next, down to the night. */
    /** The card of the slot going on, in pixels, as drawn last (see {@link #activeSlotRect}); and what it was scaled by. */
    private final android.graphics.RectF cardPx = new android.graphics.RectF();
    private boolean cardSet, fluidMoving;
    private float fluidK = 1f;

    private void fluidList(Canvas c, float top, float bottom, Routine.Schedule sc, Routine r, int cur, int tt, boolean withLive) {
        if (Routine.hasQuiet(sc)) {
            cur = Routine.visibleIndex(sc, cur);
            sc = Routine.withoutQuiet(sc);
        }
        int n = sc.slots.size();
        skyEnd = top;
        curUse = 0;
        curLines = 0;
        if (n == 0) return;
        if (cur >= 0 && sc.slots.get(cur).block.kind == Routine.SLEEP) cur = -1;
        float avail = bottom - top;

        // the rows: one finished slot, then everything after it
        int focus = cur;
        if (focus < 0) {
            focus = n - 1;
            for (int i = 0; i < n; i++) {
                if (sc.slots.get(i).start > tt) {
                    focus = i;
                    break;
                }
            }
        }
        java.util.List<Integer> rows = new java.util.ArrayList<>();
        for (int i = Math.max(0, focus - 1); i < n; i++) rows.add(i);
        // The to-dos and phone use of the slot going on come first; then the rows are trimmed to fit: the ones just before the night go
        // first, then the finished one, and only then the lines of the card itself.
        int wantUse = withLive && cur >= 0 ? Math.min(useLines.size(), MAX_USE_LINES) : 0;
        int wantTodo = withLive && cur >= 0 ? Math.min(live.items.size(), MAX_TODO_LINES) : 0;
        curUse = wantUse;
        curLines = wantTodo;
        while (fluidNeed(sc, rows, cur, curUse + curLines, FLUID_MIN_ROWS) > avail) {
            int last = rows.size() - 1;
            int drop = sc.slots.get(rows.get(last)).block.kind == Routine.SLEEP ? last - 1 : last;
            if (rows.size() > 2 && drop >= 0 && rows.get(drop) > focus) {
                rows.remove(drop);
            } else if (rows.get(0) < focus) {
                rows.remove(0);
            } else if (curLines > 0) {
                curLines--;
            } else if (curUse > 0) {
                curUse--;
            } else {
                break;
            }
        }
        int lines = curUse + curLines;
        // the plain rows take what the card leaves, between the least they are shrunk to and their own size (the design's rows are never taller)
        float s = FLUID_MIN_ROWS;
        float one = fluidNeed(sc, rows, cur, lines, 1f);
        float cards = fluidNeed(sc, rows, cur, lines, 0f);   // the card and the gaps only
        float plain = one - cards;
        if (plain > 0f) s = Math.max(FLUID_MIN_ROWS, Math.min(1f, (avail - cards) / plain));
        skyS = s;
        float need = fluidNeed(sc, rows, cur, lines, s);
        float y = Math.max(top, bottom - need);
        for (int i : rows) {
            Routine.Slot sl = sc.slots.get(i);
            boolean now = i == cur;
            boolean done = !now && sl.end <= tt && sl.block.kind != Routine.SLEEP && !sl.block.skipped && !sl.block.isGap();
            float h = FluidRules.rowH(sl.block.kind, now, lines) * (now ? 1f : s);
            if (now) {
                fluidCard(c, y, h, r, sl, tt);
                if (withLive && !fluidMoving) {
                    cardPx.set(FluidRules.LEFT * fluidK, (y + 6.75f) * fluidK, (DaySky.W - FluidRules.CARD_RIGHT_GAP) * fluidK, (y + h - 6.75f) * fluidK);
                    cardSet = true;
                }
            } else fluidRow(c, y, h, s, r, sl, done);
            y += h + 2f;
        }
        skyEnd = y;
    }

    /** A row that is not the slot going on: a dot in the colour of its kind, its time, and its name (a finished or skipped one is struck out). */
    private void fluidRow(Canvas c, float y, float h, float S, Routine r, Routine.Slot sl, boolean done) {
        final DaySky.Panel q = skyQ;
        final int kind = sl.block.kind;
        final boolean isBreak = kind == Routine.REST;
        final boolean skipped = sl.block.skipped;
        final boolean dim = done || skipped;
        final float cy = y + h / 2;
        final float titleX = r.fmt24 ? FluidRules.TITLE_X24 : FluidRules.TITLE_X12;
        final float right = DaySky.W - FluidRules.RIGHT_GAP;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(dim ? DaySky.alpha(q.doneInk, 0.9f) : DaySky.alpha(DaySky.mix(q.k[kind], q.mut, 0.3f), 0.65f));
        c.drawCircle(FluidRules.DOT_X, cy, 4f, p);
        float tsz = FluidRules.TIME_SIZE;
        float base = DaySky.baseline(cy - 10f, 20f, tsz);
        text(c, Routine.formatTime(sl.start, r.fmt24), FluidRules.TIME_X, base, tsz, dim ? q.doneInk : q.mut, REG, Paint.Align.LEFT, 0f);
        String tag = skyTag(sl);
        float tagSize = 6.4f;
        float tagW = tag == null ? 0 : measure(tag, tagSize, BOLD, 0.1f) + tagSize * 1.24f + 5f;
        String phone = skyPhoneTag(sl, done);
        float pw = phone == null ? 0 : plain(null, phone, 0, 0, 9.5f, 0, MED, 0f) + 10f;
        float fs = FluidRules.TITLE_SIZE;
        Typeface tf = REG;
        String title = sl.block.title.isEmpty() ? "Untitled" : sl.block.title;
        title = fit(title, fs, tf, right - titleX - tagW - pw);
        float tbase = DaySky.baseline(cy - 11f, 22f, fs);
        float tw = text(c, title, titleX, tbase, fs, dim ? q.doneInk : (isBreak ? q.mut : q.ink), tf, Paint.Align.LEFT, 0f);
        if (dim) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(0.9f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(DaySky.alpha(q.doneInk, 0.9f));
            c.drawLine(titleX, tbase - fs * 0.3f, titleX + tw, tbase - fs * 0.3f, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (tag != null) pill(c, tag, titleX + tw + 5f, tbase - 0.5f, tagSize, skipped ? q.mut : q.acc, skyPal, false);
        if (phone != null) plain(c, phone, right - (pw - 10f), tbase - 1f, 9.5f, WARN, MED, 0f);
    }

    /** The slot going on, on a frosted card: its name, its time and how long it has gone well, and its to-dos and phone use under them. */
    private void fluidCard(Canvas c, float y, float h, Routine r, Routine.Slot sl, int tt) {
        final DaySky.Panel q = skyQ;
        final float left = FluidRules.LEFT;
        final float right = DaySky.W - FluidRules.CARD_RIGHT_GAP;
        final float top = y + 6.75f;
        final float bottom = y + h - 6.75f;
        glass(c, left, top, right, bottom, 20f, q.dark ? FluidRules.DARK_GLASS : FluidRules.LIGHT_GLASS,
                q.dark ? FluidRules.DARK_GLASS_BORDER : FluidRules.LIGHT_GLASS_BORDER);
        final int kind = sl.block.kind;
        final int kc = q.acc;
        final float textX = FluidRules.TIME_X;
        final float edge = right - FluidRules.PAD;   // the text stops at the card's padding
        final float titleBase = top + FluidRules.PAD + 18f;
        final float subBase = titleBase + 20f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(DaySky.alpha(kc, 0.25f));
        c.drawCircle(FluidRules.DOT_X, titleBase - 7f, 8f, p);
        p.setColor(kc);
        c.drawCircle(FluidRules.DOT_X, titleBase - 7f, 4f, p);

        String tag = skyTag(sl);
        float tagW = 0f;
        if (tag != null) tagW = pill(c, tag, edge, titleBase, 6.4f, q.accText, skyPal, true) + 8f;
        String title = sl.block.title.isEmpty() ? Routine.KIND_NAMES[kind] : sl.block.title;
        title = fit(title, FluidRules.CARD_TITLE, BOLD, edge - textX - tagW);
        text(c, title, textX, titleBase, FluidRules.CARD_TITLE, q.ink, BOLD, Paint.Align.LEFT, 0f);

        String sub;
        if (sl.block.live != 0 || live.breakUntilMs > 0) {
            sub = skyNowText(sl, r, tt);
        } else {
            String range = Routine.formatTime(sl.start, r.fmt24) + " – " + Routine.formatTime(sl.end, r.fmt24);
            if (live.use != null && live.use.known) {
                long focused = Math.max(0L, live.use.workedMs - live.use.offMs);
                sub = range + " · Focused " + fluidDur((int) Math.round(focused / 60000.0));
            } else {
                sub = range + " · " + fluidDur(Math.max(0, sl.end - tt)) + " left";
            }
        }
        float subSize = r.fmt24 ? FluidRules.CARD_SUB : FluidRules.CARD_SUB - 0.5f;
        text(c, fit(sub, subSize, MONO, edge - textX), textX, subBase, subSize, q.accText, MONO, Paint.Align.LEFT, 0f);

        float first = subBase + 24f;
        if (curUse > 0) fluidUseBlock(c, textX, edge, first, skyPal);
        if (curLines > 0) fluidTodoBlock(c, textX, edge, first + curUse * FluidRules.LINE, skyPal, kc);
    }

    /** The phone-use lines of the card, under its time. */
    private void fluidUseBlock(Canvas c, float x0, float x1, float firstBase, Palette pal) {
        int k = Math.min(curUse, useLines.size());
        float size = FluidRules.TODO_SIZE;
        for (int i = 0; i < k; i++) {
            UseLine ln = useLines.get(i);
            float base = firstBase + i * FluidRules.LINE;
            if (ln.type == USE_STRETCH) {
                // the times and the app on the left, how long it lasted on the right
                float right = text(c, SlotUse.dur(ln.ms), x1, base, size * 0.92f, WARN, MONO, Paint.Align.RIGHT, 0f);
                float room = x1 - x0 - right - 10f;
                String shown = ln.text;
                tp.setTextSize(size);
                tp.setTypeface(MED);
                tp.setLetterSpacing(0f);
                while (shown.length() > 2 && tp.measureText(shown) > room) shown = shown.substring(0, shown.length() - 2) + "…";
                plain(c, shown, x0, base, size, pal.ink, MED, 0f);
            } else {
                text(c, fit(ln.text, size, MONO_B, x1 - x0), x0, base, size, ln.type == USE_GOOD ? pal.accent : WARN, MONO_B, Paint.Align.LEFT, 0f);
            }
        }
    }

    /**
     * The to-dos of the card: a small square for each (with a tick in it when done) and its words. When the list is longer than the room, the
     * finished ones scroll off first, and then the window moves down through the list a page at a time ("4–8 of 12").
     */
    private void fluidTodoBlock(Canvas c, float x0, float x1, float firstBase, Palette pal, int accent) {
        List<Todos.Item> items = live.items;
        int k = Math.min(curLines, items.size());
        if (k <= 0) return;
        int start = Todos.windowStart(items, k, liveTick);
        boolean paged = items.size() > k;
        if (Todos.pageCount(items, k) > 1) scrolling = true;
        final float size = FluidRules.TODO_SIZE;
        final float box = 16f;
        final int words = DaySky.alpha(pal.ink, 0.86f);
        for (int i = 0; i < k; i++) {
            Todos.Item it = items.get(start + i);
            float base = firstBase + i * FluidRules.LINE;
            float cy = base - 4.6f;
            // a thing on a goal's own list is a step in; a goal that heads such a list has no box
            float bx = x0 + (it.level > 0 ? 12f : 0f);
            float textX = it.head ? x0 : bx + box + 12f;
            if (!it.head) {
                rect2.set(bx + 0.6f, cy - box / 2 + 0.6f, bx + box - 0.6f, cy + box / 2 - 0.6f);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.2f);
                p.setColor(it.done ? DaySky.alpha(pal.ink, 0.78f) : DaySky.alpha(pal.ink, 0.42f));
                c.drawRoundRect(rect2, 5f, 5f, p);
                if (it.done) {
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeJoin(Paint.Join.ROUND);
                    path.reset();
                    path.moveTo(bx + 3.9f, cy + 0.4f);
                    path.lineTo(bx + 7f, cy + 3.8f);
                    path.lineTo(bx + 12.6f, cy - 4.2f);
                    c.drawPath(path, p);
                    p.setStrokeJoin(Paint.Join.MITER);
                }
                p.setStyle(Paint.Style.FILL);
            }
            float reserve = (i == k - 1 && paged) ? 58f : 0f;
            String line = fit(it.text, size, it.head ? MED : REG, x1 - textX - reserve);
            text(c, line, textX, base, size, words, it.head ? MED : REG, Paint.Align.LEFT, 0f);
        }
        if (paged) {
            // Where the window is in the list: "4–8 of 12".
            text(c, (start + 1) + "–8 of " + items.size(), x1, firstBase + (k - 1) * FluidRules.LINE, 11f, pal.muted, MONO, Paint.Align.RIGHT, 0f);
        }
    }

    // ---- the header

    /** The clock on the left, the date on the right (or on the left with no clock), and the wake, first task and bed times under them. */
    private void headerDay(Canvas c, float dy, Routine r, Calendar cal, Routine.Schedule sc, boolean adjusted) {
        int hdr = sky != null ? SkyTones.dayInk(skyLook, sky) : DaySky.headerInk(skyLook, skyTod);
        skyHeader(c, dy, r, cal, sc, adjusted, 60f, 66f, hdr, hdr, hdr, DaySky.alpha(hdr, 0.85f), 56f);
        skyStrip(c, 134f + dy, hdr, hdr, REG, sc, r);
    }

    private void headerScenic(Canvas c, float dy, Routine r, Calendar cal, Routine.Schedule sc, boolean adjusted) {
        DaySky.Look l = DaySky.look(skyLook);
        int hAcc = DaySky.headerAccent(skyLook);
        if (sky != null && SkyTones.dayInk(skyLook, sky) == 0xFFFFFFFF) {   // a dark sky: the whole header in white
            skyHeader(c, dy, r, cal, sc, adjusted, 62f, 68f, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE4EAF2, 58f);
            skyStrip(c, 140f + dy, 0xFFE4EAF2, 0xFFFFFFFF, MED, sc, r);
            return;
        }
        skyHeader(c, dy, r, cal, sc, adjusted, 62f, 68f, hAcc, l.ink, l.ink, l.mutC, 58f);
        skyStrip(c, 140f + dy, l.mutC, l.ink, MED, sc, r);
    }

    private void skyHeader(Canvas c, float dy, Routine r, Calendar cal, Routine.Schedule sc, boolean adjusted, float clockTop, float dateTop,
                           int accent, int ink, int pillInk, int quiet, float clockSize) {
        final float left = 21f;
        final float right = DaySky.W - 21f;
        Locale loc = Lang.locale();
        String weekday = new SimpleDateFormat("EEEE", loc).format(cal.getTime()).toUpperCase(loc);
        String date = cal.get(Calendar.DAY_OF_MONTH) + " " + new SimpleDateFormat("MMMM", loc).format(cal.getTime());
        String year = String.valueOf(cal.get(Calendar.YEAR));

        float px = left;
        if (adjusted) px += pill(c, "ADJUSTED FOR TODAY", px, clockTop - 7f + dy, 6.8f, pillInk, skyPal, false) + 4f;
        if (live.libraryEndMs > 0) pill(c, "LIBRARY MODE", px, clockTop - 7f + dy, 6.8f, pillInk, skyPal, false);

        if (r.showClock) {
            int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
            String full = Routine.formatTime(nowMin, r.fmt24);
            int sp = full.indexOf(' ');
            String digits = sp > 0 ? full.substring(0, sp) : full;
            String ap = sp > 0 ? full.substring(sp + 1) : null;
            float cb = DaySky.baseline(clockTop + dy, clockSize, clockSize);
            float dw = text(c, digits, left, cb, clockSize, ink, LIGHT, Paint.Align.LEFT, -0.035f);
            if (ap != null) text(c, ap, left + dw + 5f, cb, 14f, accent, BOLD, Paint.Align.LEFT, 0.06f);
        }
        float dx = r.showClock ? right : left;
        Paint.Align al = r.showClock ? Paint.Align.RIGHT : Paint.Align.LEFT;
        text(c, weekday, dx, DaySky.baseline(dateTop + dy, 15.6f, 13f), 13f, accent, BOLD, al, 0.14f);
        text(c, date, dx, DaySky.baseline(dateTop + 18.6f + dy, 22.8f, 19f), 19f, ink, MED, al, 0f);
        if (skyWords != null) year += " · " + skyWords;
        text(c, year, dx, DaySky.baseline(dateTop + 42.4f + dy, 14.4f, 12f), 12f, quiet, MED, al, 0.06f);
    }

    /** "Wake 5:30 AM    First task 7:15 AM    Bed 9:30 PM" spread across the width of the screen. */
    private void skyStrip(Canvas c, float top, int labelCol, int valueCol, Typeface labelTf, Routine.Schedule sc, Routine r) {
        String first = sc.firstTaskStart >= 0 ? Routine.formatTime(sc.firstTaskStart, r.fmt24) : "none";
        String[] lab = {"Wake ", "First task ", (sc.hasSleep ? "Bed " : "End ")};
        String[] val = {Routine.formatTime(sc.start, r.fmt24), first, Routine.formatTime(sc.bedStart, r.fmt24)};
        float size = 9f;
        float maxW = DaySky.W - 42f;
        float[] wl = new float[3];
        float[] wv = new float[3];
        float sum;
        while (true) {
            sum = 0;
            for (int i = 0; i < 3; i++) {
                wl[i] = measure(lab[i], size, labelTf, 0f);
                wv[i] = measure(val[i], size, BOLD, 0f);
                sum += wl[i] + wv[i];
            }
            if (sum + 16f <= maxW || size <= 5f) break;
            size *= 0.95f;
        }
        float gap = Math.max(4f, (maxW - sum) / 2f);
        float base = DaySky.baseline(top, 11f, size);
        float x = 21f;
        for (int i = 0; i < 3; i++) {
            float pieceW = wl[i] + wv[i];
            float px = i == 0 ? x : (i == 1 ? x + wl[0] + wv[0] + gap : DaySky.W - 21f - pieceW);
            text(c, lab[i], px, base, size, labelCol, labelTf, Paint.Align.LEFT, 0f);
            text(c, val[i], px + wl[i], base, size, valueCol, BOLD, Paint.Align.LEFT, 0f);
        }
    }

    // ---- the credit

    /**
     * "© 2026 | Developed by Code Avirata", centred under the list: on the sheet in Day sky, on a small dark chip in Scenic. When the sun path
     * fills the space under the list, it is at the bottom of the page over the hills ({@code overHills}), in light ink in Day sky.
     */
    private void skyCredit(Canvas c, boolean scenic, float top, boolean overHills) {
        final String year = "© 2026", by = "Developed by", who = "Code Avirata";
        float size = 7.5f;
        float bar = 0.75f;
        float gap = 6f;
        float space = 2.5f;
        float total = plain(null, year, 0, 0, size, 0, MED, 0.04f) + gap + bar + gap + plain(null, by, 0, 0, size, 0, REG, 0.04f) + space
                + plain(null, who, 0, 0, size, 0, BOLD, 0.1f);
        float x = (DaySky.W - total) / 2f;
        float base = DaySky.baseline(top, 10f, size);
        int quiet;
        int strong;
        if (scenic) {
            float padX = 11f;
            glass(c, x - padX, top - 3f, x + total + padX, top + 13f, 9f, DaySky.alpha(DaySky.look(skyLook).deep, skyQ.dark ? 0.55f : 0.58f), 0);
            quiet = 0xD9FFFFFF;
            strong = 0xFFFFFFFF;
        } else if (overHills) {   // on the hills of the scene, as in the flat poster, the credit is light
            quiet = 0xCCFFFFFF;
            strong = 0xFFFFFFFF;
        } else {
            quiet = skyQ.mut;
            strong = skyQ.mut;
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        x += plain(c, year, x, base, size, quiet, MED, 0.04f) + gap;
        p.setColor(DaySky.alpha(scenic || overHills ? 0xFFFFFFFF : skyQ.acc, 0.7f));
        c.drawRect(x, top, x + bar, top + 10f, p);
        x += bar + gap;
        x += plain(c, by, x, base, size, quiet, REG, 0.04f) + space;
        plain(c, who, x, base, size, strong, BOLD, 0.1f);
    }

    /** A filled rounded rectangle, with a hairline border of {@code border} (0 for none). */
    private void glass(Canvas c, float l, float t, float rr, float b, float radius, int fill, int border) {
        rect.set(l, t, rr, b);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        c.drawRoundRect(rect, radius, radius, p);
        if ((border >>> 24) != 0) {
            rect.inset(0.5f, 0.5f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setColor(border);
            c.drawRoundRect(rect, radius - 0.5f, radius - 0.5f, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    // ---- the schedule

    private float skyNeed(int st, Routine.Schedule sc, int lo, int hi, int cur, int lines) {
        float t = 0;
        float gap = DaySky.gap(st);
        for (int i = lo; i <= hi; i++) t += DaySky.rowH(st, sc.slots.get(i).block.kind, i == cur, lines) + gap;
        return t - gap;
    }

    /**
     * How many lines of a list (the to-do list, or the phone-use lines with {@code already} 0 and the to-dos' own count) the slot going on
     * gets: by the same rule as the flat poster. As many as fit while the other rows stay a good size, then fewer while they stay readable.
     */
    private int skyLinesFor(int st, Routine.Schedule sc, int cur, float avail, int most, int already) {
        int n = sc.slots.size();
        if (most == 0 || cur < 0) return 0;
        float[] steps = {TODO_COMFORT_SCALE, MIN_SCALE};
        for (float limit : steps) {
            for (int k = most; k >= 1; k--) {
                if (avail / skyNeed(st, sc, 0, n - 1, cur, k + already) >= limit) return k;
            }
        }
        return avail / skyNeed(st, sc, 0, n - 1, cur, already) < MIN_SCALE ? Math.min(2, most) : 0;
    }

    private void skyList(Canvas c, int st, float listTop, float bottom, Routine.Schedule sc, Routine r, int cur, int tt, boolean withLive) {
        if (Routine.hasQuiet(sc)) {   // the hidden Free time of an empty day is not a row: the day is drawn without it
            cur = Routine.visibleIndex(sc, cur);
            sc = Routine.withoutQuiet(sc);
        }
        if (lockTop > 0f) {
            int now = cur;
            cur = cur >= 0 ? 0 : -1;
            sc = lockedDay(sc, now, tt);
        }
        int n = sc.slots.size();
        skyEnd = listTop;
        if (n == 0) return;
        final boolean scenic = st == DaySky.SCENIC;
        // The night is never "now" in these two looks, as designed: it is the last row, and the day above it is finished.
        if (cur >= 0 && sc.slots.get(cur).block.kind == Routine.SLEEP) cur = -1;
        float avail = bottom - listTop;
        curUse = withLive ? skyLinesFor(st, sc, cur, avail, Math.min(useLines.size(), MAX_USE_LINES), 0) : 0;
        int lines = withLive ? skyLinesFor(st, sc, cur, avail, Math.min(live.items.size(), MAX_TODO_LINES), curUse) : 0;
        curLines = lines;
        lines += curUse;

        int lo = 0;
        int hi = n - 1;
        float s = avail / skyNeed(st, sc, lo, hi, cur, lines);
        if (s < MIN_SCALE) {
            // Too many blocks for this screen: show a window that keeps the current slot in view.
            int focus = cur;
            if (focus < 0) {
                focus = n - 1;
                for (int i = 0; i < n; i++) {
                    if (sc.slots.get(i).start > tt) {
                        focus = i;
                        break;
                    }
                }
            }
            lo = Math.max(0, focus - 2);
            hi = lo;
            while (hi + 1 < n && skyNeed(st, sc, lo, hi + 1, cur, lines) * MIN_SCALE <= avail) hi++;
            while (lo > 0 && skyNeed(st, sc, lo - 1, hi, cur, lines) * MIN_SCALE <= avail) lo--;
            s = avail / skyNeed(st, sc, lo, hi, cur, lines);
        }
        s = Math.min(s, MAX_SCALE);
        skyS = s;

        int cnt = hi - lo + 1;
        float[] tops = new float[cnt];
        float[] hs = new float[cnt];
        boolean[] now = new boolean[cnt];
        boolean[] done = new boolean[cnt];
        boolean[] passed = new boolean[cnt];
        float gap = DaySky.gap(st) * s;
        float y = listTop;
        for (int i = 0; i < cnt; i++) {
            int idx = lo + i;
            Routine.Slot sl = sc.slots.get(idx);
            now[i] = idx == cur;
            done[i] = !now[i] && sl.end <= tt && sl.block.kind != Routine.SLEEP && !sl.block.skipped && !sl.block.isGap();
            passed[i] = now[i] || (sl.end <= tt && sl.block.kind != Routine.SLEEP);
            hs[i] = DaySky.rowH(st, sl.block.kind, now[i], lines) * s;
            tops[i] = y;
            y += hs[i] + gap;
        }
        skyEnd = y - gap;

        // Scenic: the glass behind the time labels
        if (scenic) {
            glass(c, 6f, tops[0] - 8f, 102f, skyEnd + 8f, 16f, DaySky.alpha(skyQ.dark ? DaySky.PANEL_DARK : DaySky.PANEL_LIGHT, DaySky.gutterAlpha(skyQ.dark)),
                    skyQ.dark ? 0x14FFFFFF : 0x8CFFFFFF);
        }

        // The rail: faint for the whole day, the accent down to the slot going on.
        float railX = scenic ? 97.75f : 89.75f;
        float rt = tops[0] + hs[0] / 2;
        float rb = tops[cnt - 1] + hs[cnt - 1] / 2;
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(1.5f);
        p.setColor(DaySky.alpha(skyQ.ink, scenic ? (skyQ.dark ? 0.22f : 0.2f) : (skyQ.dark ? 0.2f : 0.14f)));
        c.drawLine(railX, rt, railX, rb, p);
        float rd = -1;
        for (int i = 0; i < cnt; i++) if (passed[i]) rd = tops[i] + hs[i] / 2;
        if (rd > rt) {
            p.setColor(skyQ.acc);
            c.drawLine(railX, rt, railX, rd, p);
        }
        p.setStyle(Paint.Style.FILL);

        for (int i = 0; i < cnt; i++) {
            Routine.Slot sl = sc.slots.get(lo + i);
            if (scenic) {
                rowScenic(c, tops[i], hs[i], r, sl, now[i], done[i], tt);
            } else {
                boolean rule = sl.block.kind != Routine.REST && !now[i] && i < cnt - 1 && !now[i + 1];
                rowDay(c, tops[i], hs[i], r, sl, now[i], done[i], rule, tt);
            }
        }
    }

    /** The sub-name of a slot: its own, or the name of its kind. */
    private static String subOf(Routine.Slot sl) {
        int kind = sl.block.kind;
        return sl.block.sub == null || sl.block.sub.isEmpty() || Routine.isOther(sl.block.sub) ? Routine.KIND_NAMES[kind] : sl.block.sub;
    }

    /** The tag on a part of the day that changed today, or null. */
    private static String skyTag(Routine.Slot sl) {
        if (sl.block.skipped) return "Skipped";
        String live = liveTag(sl.block.live);
        if (live != null) return live;
        return sl.block.changed ? "Today only" : null;
    }

    /** What the slot going on says under its title. */
    private String skyNowText(Routine.Slot sl, Routine r, int tt) {
        if (sl.block.live == Routine.LIVE_BREAK) return "On a break  ·  back at " + Routine.formatTime(sl.end, r.fmt24);
        if (sl.block.live == Routine.LIVE_WAIT && LivePlan.NORESP_TITLE.equals(sl.block.title)) return "No response  ·  waiting for you";
        if (sl.block.live == Routine.LIVE_WAIT) return "Starts at " + Routine.formatTime(sl.end, r.fmt24);
        if (sl.block.live == Routine.LIVE_OFF) return "Day off  ·  no alarms";
        if (live.breakUntilMs > 0) return "On a break  ·  back at " + clockText(live.breakUntilMs, r.fmt24);
        return DaySky.nowText(sl.end - tt);
    }

    /** The "phone 12 min" tag of a finished slot: how long the phone was used in it, outside the activity; null when there is none. */
    private String skyPhoneTag(Routine.Slot sl, boolean done) {
        SlotUse.Info over = done ? live.useOf(sl.block.src) : null;
        if (over == null || !over.known || over.offMs < 60000L) return null;
        return "phone " + Routine.formatDuration((int) Math.round(over.offMs / 60000.0));
    }

    // ---- a row of Day sky

    private void rowDay(Canvas c, float y, float h, Routine r, Routine.Slot sl, boolean isNow, boolean done, boolean rule, int tt) {
        final DaySky.Panel q = skyQ;
        final float S = skyS;
        final int kind = sl.block.kind;
        final boolean isBreak = kind == Routine.REST;
        final boolean skipped = sl.block.skipped;
        final float center = y + h / 2;
        final int kc = q.k[kind];

        int layer = -1;
        if (skipped) {
            rect2.set(0, y - 2, DaySky.W, y + h + 2);
            layer = c.saveLayerAlpha(rect2, 120);
        }
        p.setShader(null);

        if (isNow) {
            rect.set(10f, y, 380f, y + h);
            p.setStyle(Paint.Style.FILL);
            p.setColor(DaySky.alpha(q.acc, q.dark ? 0.16f : 0.09f));
            c.drawRoundRect(rect, 12f * S, 12f * S, p);
            rect.inset(0.5f, 0.5f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setColor(DaySky.alpha(q.acc, 0.35f));
            c.drawRoundRect(rect, 11.5f * S, 11.5f * S, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (rule) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(DaySky.alpha(q.ink, q.dark ? 0.10f : 0.08f));
            c.drawRect(106f, y + h - 0.5f, 372f, y + h + 0.5f, p);
        }

        // the times at the left
        int titleInk = done ? q.doneInk : q.ink;
        float lblTop = isNow ? y + 8f * S : (isBreak ? y + (h - 12f * S) / 2 : y + (h - 21f * S) / 2);
        text(c, Routine.formatTime(sl.start, r.fmt24), 76f, DaySky.baseline(lblTop, 12f * S, 11f * S), 11f * S, isNow ? q.accText : titleInk,
                isNow ? BOLD : MED, Paint.Align.RIGHT, 0f);
        if (!isBreak) {
            text(c, "to " + Routine.formatTime(sl.end, r.fmt24), 76f, DaySky.baseline(lblTop + 12f * S, 9f * S, 8f * S), 8f * S, q.mut, MED,
                    Paint.Align.RIGHT, 0f);
        }

        // the dot on the rail
        final float cx = 89.75f;
        p.setStyle(Paint.Style.FILL);
        if (isNow) {
            p.setColor(DaySky.alpha(q.acc, 0.2f));
            c.drawCircle(cx, center, 10.5f, p);
            p.setColor(q.sheet);
            c.drawCircle(cx, center, 6.5f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3f);
            p.setColor(q.acc);
            c.drawCircle(cx, center, 5f, p);
        } else if (done) {
            p.setColor(q.sheet);
            c.drawCircle(cx, center, 6f, p);
            p.setColor(q.acc);
            c.drawCircle(cx, center, 4f, p);
        } else {
            p.setColor(q.sheet);
            c.drawCircle(cx, center, 4f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setColor(kc);
            c.drawCircle(cx, center, 3.25f, p);
        }
        p.setStyle(Paint.Style.FILL);

        // the title, with its tag, and the kind and length at the right
        float tfs = (isNow ? 13.5f : (isBreak ? 11.5f : 12.5f)) * S;
        Typeface ttf = isNow ? BOLD : (isBreak ? REG : MED);
        int tcol = isBreak && !isNow ? (done ? q.doneInk : q.mut) : titleInk;
        float tTop = isNow ? y + 9f * S : y + (h - 15f * S) / 2;
        float tBase = DaySky.baseline(tTop, 15f * S, tfs);
        float rfs = 9f * S;
        String right = DaySky.rightText(subOf(sl), kind, sl.block.mins);
        float rw = plain(null, right, 0, 0, rfs, 0, MED, 0f);
        float rLeft = 372f - rw;
        String phone = skyPhoneTag(sl, done);
        float pw = 0;
        if (phone != null) {
            pw = plain(null, phone, 0, 0, rfs, 0, MED, 0f) + 8f;
            if (rLeft - pw < 180f) {
                phone = null;
                pw = 0;
            }
        }
        String tag = skyTag(sl);
        float tagSize = 6.6f * S;
        float tagW = tag == null ? 0 : measure(tag, tagSize, BOLD, 0.1f) + tagSize * 1.24f + 5f;
        String title = sl.block.title.isEmpty() ? "Untitled" : sl.block.title;
        title = fit(title, tfs, ttf, rLeft - pw - 10f - 106f - tagW);
        float titleW = text(c, title, 106f, tBase, tfs, tcol, ttf, Paint.Align.LEFT, 0f);
        if (skipped) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(q.ink);
            c.drawLine(106f, tBase - tfs * 0.3f, 106f + titleW, tBase - tfs * 0.3f, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (tag != null) pill(c, tag, 106f + titleW + 5f, tBase - 0.5f, tagSize, skipped ? q.mut : q.acc, skyPal, false);
        float rBase = DaySky.baseline(isNow ? y + 11f * S : y + (h - 11f * S) / 2, 11f * S, rfs);
        plain(c, right, rLeft, rBase, rfs, q.mut, MED, 0f);
        if (phone != null) plain(c, phone, rLeft - pw, rBase, rfs, WARN, MED, 0f);

        if (isNow) {
            text(c, skyNowText(sl, r, tt), 106f, DaySky.baseline(y + 26f * S, 11f * S, 9f * S), 9f * S, q.accText, BOLD, Paint.Align.LEFT, 0.02f);
            float frac = Math.min(1f, Math.max(0f, (tt - sl.start) / (float) sl.block.mins));
            float bh = 3f * S;
            float by = y + h - 9f * S;
            p.setStyle(Paint.Style.FILL);
            rect.set(106f, by, 372f, by + bh);
            p.setColor(DaySky.alpha(q.acc, 0.2f));
            c.drawRoundRect(rect, bh / 2, bh / 2, p);
            if (frac > 0f) {
                rect.set(106f, by, 106f + Math.max(bh, 266f * frac), by + bh);
                p.setColor(q.acc);
                c.drawRoundRect(rect, bh / 2, bh / 2, p);
            }
            // other phone use in this slot, as marks on the bar and in words above the to-do lines
            if (live.use != null && live.use.known && !live.use.episodes.isEmpty()) useMarks(c, 106f, 372f, by, bh, sl, tt);
            float unit = S * CSS_UNIT;
            if (curUse > 0) useBlock(c, unit, 106f, 372f, by, skyPal);
            if (curLines > 0) todoBlock(c, unit, 106f, 372f, by, skyPal, kc);
        }
        if (layer >= 0) c.restoreToCount(layer);
    }

    // ---- a row of Scenic

    private void rowScenic(Canvas c, float y, float h, Routine r, Routine.Slot sl, boolean isNow, boolean done, int tt) {
        final DaySky.Panel q = skyQ;
        final boolean dark = q.dark;
        final float S = skyS;
        final int kind = sl.block.kind;
        final boolean isBreak = kind == Routine.REST;
        final boolean isSleep = kind == Routine.SLEEP;
        final boolean skipped = sl.block.skipped;
        final float center = y + h / 2;
        final int kc = q.k[kind];
        final int base = dark ? DaySky.PANEL_DARK : 0xFFFFFFFF;
        final float cardL = 109f;
        final float cardR = 369f;

        int layer = -1;
        if (skipped) {
            rect2.set(0, y - 2, DaySky.W, y + h + 2);
            layer = c.saveLayerAlpha(rect2, 120);
        }
        p.setShader(null);

        // the card: frosted white (or navy at night), tinted for a break and the night, the accent for the slot going on
        float a = DaySky.cardAlpha(dark, done);
        int bg = DaySky.alpha(base, a);
        int bd = dark ? (done ? 0x14FFFFFF : 0x24FFFFFF) : (done ? 0x8CFFFFFF : 0xCCFFFFFF);
        float rad = 10f * S;
        float bw = 1f;
        if (isBreak) {
            bg = DaySky.alpha(DaySky.mix(q.k[1], base, dark ? 0.72f : 0.84f), a);
            bd = dark ? 0x14FFFFFF : 0x8CFFFFFF;
            rad = 8f * S;
        }
        if (isSleep) {
            bg = DaySky.alpha(DaySky.mix(q.k[4], base, dark ? 0.72f : 0.86f), Math.max(a, dark ? 0.86f : 0.86f));
            bd = dark ? 0x24FFFFFF : 0xCCFFFFFF;
        }
        if (isNow) {
            bg = DaySky.alpha(DaySky.mix(q.acc, base, dark ? 0.84f : 0.9f), dark ? 0.92f : 0.95f);
            rad = 11f * S;
            bw = 1.5f;
            rect2.set(cardL - 4f, y - 4f, cardR + 4f, y + h + 4f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(DaySky.alpha(q.acc, 0.10f));
            c.drawRoundRect(rect2, rad + 4f, rad + 4f, p);
            rect2.set(cardL - 2f, y - 2f, cardR + 2f, y + h + 2f);
            p.setColor(DaySky.alpha(q.acc, 0.16f));
            c.drawRoundRect(rect2, rad + 2f, rad + 2f, p);
        }
        rect.set(cardL, y, cardR, y + h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        c.drawRoundRect(rect, rad, rad, p);
        rect.inset(bw / 2, bw / 2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(bw);
        p.setColor(isNow ? q.acc : bd);
        c.drawRoundRect(rect, rad - bw / 2, rad - bw / 2, p);
        p.setStyle(Paint.Style.FILL);

        // the times in the glass at the left
        float lblTop = isNow ? y + 5f * S : (isBreak ? y + (h - 12f * S) / 2 : y + 3.5f * S);
        text(c, Routine.formatTime(sl.start, r.fmt24), 88f, DaySky.baseline(lblTop, 12f * S, 10.5f * S), 10.5f * S, isNow ? q.acc : q.ink,
                isNow ? BOLD : MED, Paint.Align.RIGHT, 0f);
        if (!isBreak) {
            text(c, "to " + Routine.formatTime(sl.end, r.fmt24), 88f, DaySky.baseline(lblTop + 12f * S, 9f * S, 8f * S), 8f * S, q.mut, MED,
                    Paint.Align.RIGHT, 0f);
        }

        // the dot on the rail
        final float cx = 97.75f;
        if (isNow) {
            p.setColor(DaySky.alpha(q.acc, 0.22f));
            c.drawCircle(cx, center, 10f, p);
            p.setColor(q.sheet);
            c.drawCircle(cx, center, 6f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3f);
            p.setColor(q.acc);
            c.drawCircle(cx, center, 4.5f, p);
        } else if (done) {
            p.setColor(DaySky.alpha(q.sheet, 0.9f));
            c.drawCircle(cx, center, 5f, p);
            p.setColor(q.acc);
            c.drawCircle(cx, center, 3.5f, p);
        } else {
            p.setColor(q.sheet);
            c.drawCircle(cx, center, 3.5f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setColor(kc);
            c.drawCircle(cx, center, 2.75f, p);
        }
        p.setStyle(Paint.Style.FILL);

        // the icon in its small box
        boolean twoLine = !isBreak && !isNow;
        float iconTop = isNow ? y + 9f * S : y + (h - 15f * S) / 2;
        int iconBg = isNow ? DaySky.alpha(q.sheet, 0.95f)
                : (done ? DaySky.mix(q.acc, q.sheet, dark ? 0.78f : 0.88f) : DaySky.alpha(DaySky.mix(kc, dark ? DaySky.PANEL_DARK : 0xFFFFFFFF, dark ? 0.74f : 0.84f), 0.95f));
        rect.set(cardL + 8f, iconTop, cardL + 8f + 15f * S, iconTop + 15f * S);
        p.setColor(iconBg);
        c.drawRoundRect(rect, 5f * S, 5f * S, p);
        float icx = cardL + 8f + 7.5f * S;
        float icy = iconTop + 7.5f * S;
        if (done) check(c, icx, icy, 9f * S, q.acc, 1.5f);
        else glyph(c, kind, icx, icy, 9.5f * S, isNow ? q.acc : kc, 1.3f);
        p.setStyle(Paint.Style.FILL);

        // title, kind (or what is going on) and length
        float tx = cardL + 31f;
        float tfs = (isNow ? 12.5f : 11.5f) * S;
        float tTop = isNow ? y + 8f * S : (twoLine || isSleep ? y + 3.5f * S : y + (h - 14f * S) / 2);
        int ink = done ? DaySky.alpha(q.ink, dark ? 0.9f : 0.9f) : q.ink;
        float dfs = 8.5f * S;
        String dur = Routine.formatDuration(sl.block.mins);
        float dw = plain(null, dur, 0, 0, dfs, 0, MED, 0f);
        float dTop = isNow ? y + 9f * S : (twoLine || isSleep ? y + 5f * S : y + (h - 10f * S) / 2);
        plain(c, dur, cardR - 9f - dw, DaySky.baseline(dTop, 10f * S, dfs), dfs, q.mut, MED, 0f);
        String tag = skyTag(sl);
        float tagSize = 6.4f * S;
        float tagW = tag == null ? 0 : measure(tag, tagSize, BOLD, 0.1f) + tagSize * 1.24f + 5f;
        String title = sl.block.title.isEmpty() ? "Untitled" : sl.block.title;
        title = fit(title, tfs, MED, cardR - 9f - dw - 8f - tx - tagW);
        float tBase = DaySky.baseline(tTop, 14f * S, tfs);
        float titleW = text(c, title, tx, tBase, tfs, ink, MED, Paint.Align.LEFT, 0f);
        if (skipped) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(q.ink);
            c.drawLine(tx, tBase - tfs * 0.3f, tx + titleW, tBase - tfs * 0.3f, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (tag != null) pill(c, tag, tx + titleW + 5f, tBase - 0.5f, tagSize, skipped ? q.mut : q.acc, skyPal, false);

        if (isNow) {
            text(c, skyNowText(sl, r, tt), tx, DaySky.baseline(y + 24f * S, 10f * S, 8.5f * S), 8.5f * S, q.acc, BOLD, Paint.Align.LEFT, 0.02f);
            float frac = Math.min(1f, Math.max(0f, (tt - sl.start) / (float) sl.block.mins));
            float bh = 3f * S;
            float by = y + h - 7f * S - bh;
            rect.set(tx, by, cardR - 9f, by + bh);
            p.setColor(DaySky.alpha(q.acc, 0.2f));
            c.drawRoundRect(rect, bh / 2, bh / 2, p);
            if (frac > 0f) {
                rect.set(tx, by, tx + Math.max(bh, (cardR - 9f - tx) * frac), by + bh);
                p.setColor(q.acc);
                c.drawRoundRect(rect, bh / 2, bh / 2, p);
            }
            if (live.use != null && live.use.known && !live.use.episodes.isEmpty()) useMarks(c, tx, cardR - 9f, by, bh, sl, tt);
            float unit = S * CSS_UNIT;
            if (curUse > 0) useBlock(c, unit, tx, cardR - 9f, by, skyPal);
            if (curLines > 0) todoBlock(c, unit, tx, cardR - 9f, by, skyPal, kc);
        } else if (twoLine || isSleep) {
            String sub = isSleep ? "Until " + Routine.formatTime(sl.end, r.fmt24) : subOf(sl);
            float sfs = 8.5f * S;
            float sBase = DaySky.baseline(y + 17f * S, 10f * S, sfs);
            float sw = text(c, sub, tx, sBase, sfs, q.mut, MED, Paint.Align.LEFT, 0f);
            String phone = skyPhoneTag(sl, done);
            if (phone != null) {
                float pw = plain(null, phone, 0, 0, sfs, 0, MED, 0f);
                if (tx + sw + 12f + pw <= cardR - 9f - dw - 6f) {
                    text(c, "·", tx + sw + 4f, sBase, sfs, q.mut, MED, Paint.Align.LEFT, 0f);
                    plain(c, phone, tx + sw + 12f, sBase, sfs, WARN, MED, 0f);
                }
            }
        }
        if (layer >= 0) c.restoreToCount(layer);
    }

    // ------------------------------------------------------------------ glyphs

    private void check(Canvas c, float cx, float cy, float sz, int color, float sw) {
        float h = sz / 2;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        path.reset();
        path.moveTo(cx - h * 0.7f, cy + h * 0.05f);
        path.lineTo(cx - h * 0.2f, cy + h * 0.55f);
        path.lineTo(cx + h * 0.75f, cy - h * 0.5f);
        c.drawPath(path, p);
    }

    private void glyph(Canvas c, int kind, float cx, float cy, float sz, int color, float sw) {
        float h = sz / 2;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        switch (kind) {
            case Routine.TASK:
                rect2.set(cx - h, cy - h, cx + h, cy + h);
                c.drawRoundRect(rect2, sz * 0.22f, sz * 0.22f, p);
                path.reset();
                path.moveTo(cx - h * 0.45f, cy + h * 0.02f);
                path.lineTo(cx - h * 0.1f, cy + h * 0.4f);
                path.lineTo(cx + h * 0.5f, cy - h * 0.36f);
                c.drawPath(path, p);
                break;
            case Routine.REST:
                rect2.set(cx - h * 0.8f, cy - h * 0.1f, cx + h * 0.4f, cy + h * 0.85f);
                c.drawRoundRect(rect2, h * 0.3f, h * 0.3f, p);
                rect2.set(cx + h * 0.15f, cy + h * 0.05f, cx + h * 0.95f, cy + h * 0.6f);
                c.drawArc(rect2, -90f, 180f, false, p);
                c.drawLine(cx - h * 0.45f, cy - h * 0.9f, cx - h * 0.45f, cy - h * 0.42f, p);
                c.drawLine(cx - h * 0.05f, cy - h * 0.9f, cx - h * 0.05f, cy - h * 0.42f, p);
                break;
            case Routine.MEAL:
                c.drawCircle(cx, cy, h * 0.95f, p);
                c.drawCircle(cx, cy, h * 0.45f, p);
                break;
            case Routine.PERSONAL:
                c.drawCircle(cx, cy, h * 0.38f, p);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    float ca = (float) Math.cos(a);
                    float sa = (float) Math.sin(a);
                    c.drawLine(cx + ca * h * 0.7f, cy + sa * h * 0.7f, cx + ca * h * 1.0f, cy + sa * h * 1.0f, p);
                }
                break;
            default: // SLEEP: a crescent
                path.reset();
                path.addCircle(cx, cy, h * 0.9f, Path.Direction.CW);
                cut.reset();
                cut.addCircle(cx + h * 0.5f, cy - h * 0.35f, h * 0.72f, Path.Direction.CW);
                path.op(cut, Path.Op.DIFFERENCE);
                p.setStyle(Paint.Style.FILL);
                c.drawPath(path, p);
                break;
        }
    }

    // ------------------------------------------------------------------ text helpers

    /** Draws text and returns its width. */
    private float text(Canvas c, String s, float x, float y, float size, int color, Typeface tf,
                       Paint.Align align, float spacing) {
        s = Lang.tr(s);
        tp.setTextSize(size);
        tp.setColor(color);
        tp.setTypeface(tf);
        tp.setTextAlign(align);
        tp.setLetterSpacing(spacing);
        c.drawText(s, x, y, tp);
        return tp.measureText(s);
    }

    /** Draws a piece of text that is never translated (or only measures it when c is null) and returns its width. */
    private float plain(Canvas c, String s, float x, float y, float size, int color, Typeface tf, float spacing) {
        tp.setTextSize(size);
        tp.setColor(color);
        tp.setTypeface(tf);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setLetterSpacing(spacing);
        float width = tp.measureText(s);
        if (c != null) c.drawText(s, x, y, tp);
        return width;
    }

    private float measure(String s, float size, Typeface tf, float spacing) {
        s = Lang.tr(s);
        tp.setTextSize(size);
        tp.setTypeface(tf);
        tp.setLetterSpacing(spacing);
        return tp.measureText(s);
    }

    private String fit(String s, float size, Typeface tf, float maxW) {
        s = Lang.tr(s);
        if (measure(s, size, tf, 0f) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && measure(t + "…", size, tf, 0f) > maxW) {
            t = t.substring(0, t.length() - 1);
        }
        return t.trim() + "…";
    }
}
