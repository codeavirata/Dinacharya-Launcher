package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

/** The parts of the study hall: the lamps, the seats, the time in large figures, the sheet, and the words for an exam. */
final class HallKit {
    static final int LIT = 0, REST = 1, DARK = 2;
    /** The exams a group can be about, as the server knows them, and their names. */
    static final String[] EXAMS = {"upsc", "psc", "ssc", "bank", "neet", "rail", "teach", "jee", "gate", "ca", "law", "school", "other"};
    private static final String[] NAMES = {"UPSC", "State PSC", "SSC", "Banking", "NEET", "Railway", "Teaching", "JEE", "GATE", "CA, CS", "Law", "School", "Other"};

    private HallKit() {
    }

    static String[] examNames() {
        return Lang.tr(NAMES);
    }

    static int exam(String key) {
        for (int i = 0; i < EXAMS.length; i++) if (EXAMS[i].equals(key)) return i;
        return -1;
    }

    static String examName(String key) {
        int i = exam(key);
        return i < 0 ? "" : Lang.tr(NAMES[i]);
    }

    /** "4:12:36". */
    static String clock(int seconds) {
        int s = Math.max(0, seconds);
        return String.format(java.util.Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    /** "4:12", the hours and minutes of a day. */
    static String hm(int seconds) {
        int m = Math.max(0, seconds) / 60;
        return String.format(java.util.Locale.US, "%d:%02d", m / 60, m % 60);
    }

    static int state(CircleClient.Person p) {
        return "study".equals(p.live) ? LIT : "break".equals(p.live) ? REST : DARK;
    }

    /** What a lamp stands on, and its colour. */
    private static int ground(int state) {
        return state == LIT ? CircleKit.ground(Looks.MEAL) : state == REST ? CircleKit.ground(Looks.AFFAIRS) : DaySky.mix(CircleDraw.base(), Ui.MUTED, Ui.night ? 0.24f : 0.13f);
    }

    private static int ink(int state) {
        return state == LIT ? CircleKit.ink(Looks.MEAL) : state == REST ? CircleKit.ink(Looks.AFFAIRS) : Ui.MUTED;
    }

    /** The lamp on a person's place: lit with its light on the desk, a cup on a break, dark when nobody studies there. */
    static final class Lamp extends CircleDraw.Art {
        private final int state;
        private final float side;
        private final Path light = new Path();
        private final android.graphics.drawable.Drawable icon;

        Lamp(Context c, int state, float side) {
            super(c, side);
            this.state = state;
            this.side = side;
            icon = Glyph.drawable(c, state == REST ? Glyph.CUP : Glyph.LAMP, ink(state), Ui.dp(c, 34));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), side), Ui.dp(getContext(), side));
        }

        @Override
        void art(Canvas c, float w, float h) {
            float k = w / 64;
            c.scale(k, k);
            bar(c, 0, 0, 64, 64, 20, ground(state));
            if (state == LIT) {
                light.reset();
                light.moveTo(21.4f, 33);
                light.lineTo(42.6f, 33);
                light.lineTo(56, 55);
                light.lineTo(8, 55);
                light.close();
                p.setColor(DaySky.mix(ground(LIT), Ui.night ? 0xFFFFE08D : 0xFFFFFFFF, Ui.night ? 0.28f : 0.68f));
                c.drawPath(light, p);
            }
            icon.setBounds(15, 15, 49, 49);
            icon.draw(c);
        }
    }

    /** The places of a group in one slim line, as wide as its card: those where someone studies are lit. */
    static final class Lamps extends CircleDraw.Art {
        private final int lit, all;

        Lamps(Context c, int live, int of) {
            super(c, 6);
            all = Math.max(1, Math.min(10, of));
            lit = of <= 10 ? Math.min(all, live) : live == 0 ? 0 : Math.max(1, Math.min(all, Math.round(live * 10f / of)));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        void art(Canvas c, float w, float h) {
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            float one = (w - (all - 1) * 4) / all;
            for (int i = 0; i < all; i++) {
                float x = i * (one + 4);
                if (rtl) x = w - x - one;
                bar(c, x, 0, x + one, 6, 3, i < lit ? glow() : DaySky.mix(CircleDraw.base(), Ui.MUTED, Ui.night ? 0.3f : 0.18f));
            }
        }
    }

    static int glow() {
        return Ui.night ? 0xFFF0C048 : 0xFFF2BC2E;
    }

    /** One place in the hall: the lamp, the name and what is under it. The line can be changed later ({@code line[0]}). */
    static View seat(Activity a, CircleClient.Person p, String under, TextView[] line, View.OnClickListener click) {
        LinearLayout t = Kit.column(a);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        int s = state(p);
        t.addView(new Lamp(a, s, 64), new LinearLayout.LayoutParams(-2, -2));
        TextView n = CircleKit.own(a, p.me ? Lang.tr("You") : p.name, 14, Ui.INK, true);
        TextView u = CircleKit.own(a, under, 13, s == LIT ? Ui.AMBER : s == REST ? CircleKit.ink(Looks.AFFAIRS) : Ui.MUTED, false);
        if (s == REST) u.setTextColor(Ui.night ? 0xFFFFB782 : 0xFF8A3D00);
        u.setFontFeatureSettings("tnum");
        for (TextView v : new TextView[]{n, u}) {
            v.setSingleLine(true);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            v.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            v.setPadding(Ui.dp(a, 2), 0, Ui.dp(a, 2), 0);
        }
        t.addView(n, Ui.wide(a, 6));
        t.addView(u, Ui.wide(a, 1));
        if (line != null) line[0] = u;
        t.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
        t.setContentDescription((p.me ? Lang.tr("You") : p.name) + ", " + (s == LIT ? Lang.tr("Studying") + ", " : "") + under);
        t.setOnClickListener(click);
        return t;
    }

    /** What is picked stands out of its ground, by day and by night. */
    private static int thumb() {
        return Ui.night ? DaySky.mix(CircleKit.calm(), Ui.TEAL_DARK, 0.26f) : 0xFFFFFFFF;
    }

    /** Joined choices of one width, the one that is on raised. {@code names} are in the person's language already. */
    static View segments(Activity a, String[] names, int at, java.util.function.IntConsumer pick) {
        LinearLayout r = Kit.line(a);
        int in = Ui.dp(a, 3);
        r.setPadding(in, in, in, in);
        float out = Kit.sunrise() ? 25 : 14;
        r.setBackground(Ui.box(a, CircleKit.calm(), 0, out));
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            TextView t = CircleKit.own(a, names[i], 14, i == at ? Ui.INK : Ui.MUTED, true);
            t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(a, 44));
            t.setMinimumHeight(Ui.dp(a, 44));
            t.setSelected(i == at);
            t.setBackground(Ui.pressable(a, i == at ? thumb() : 0x00FFFFFF, 0, out - 3, Ui.RIPPLE));
            if (i == at && !Ui.night) t.setElevation(Ui.dp(a, 1));
            t.setOnClickListener(v -> pick.accept(k));
            r.addView(t, Kit.grow());
        }
        return r;
    }

    /** "Saturday, 26 December" between two arrows; an arrow without a way to go is quiet. */
    static View turn(Activity a, String says, String before, String after, Runnable back, Runnable on) {
        LinearLayout r = Kit.line(a);
        View b = Kit.action(a, Glyph.BEFORE, before, v -> back.run()), f = Kit.action(a, Glyph.AFTER, after, v -> {
            if (on != null) on.run();
        });
        if (back == null) b.setVisibility(View.INVISIBLE);
        if (on == null) {
            f.setAlpha(0.45f);
            f.setEnabled(false);
        }
        boolean rtl = a.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        if (rtl) {
            b.setScaleX(-1);
            f.setScaleX(-1);
        }
        r.addView(b);
        TextView t = CircleKit.own(a, says, 15, Ui.INK, true);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        r.addView(t, Kit.grow());
        r.addView(f);
        return r;
    }

    /** Large figures that do not move while they change. */
    static TextView figures(Activity a, String text, float dp, int color) {
        TextView t = Ui.display(a, "", dp, color);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, dp);
        t.setFontFeatureSettings("tnum");
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        CircleKit.asTyped(t);
        t.setText(text);
        return t;
    }

    /** A mark, two lines and something at the end: a fact about a group, or a mission. All words are in the person's language already. */
    static LinearLayout fact(Activity a, LinearLayout into, int glyph, int type, String title, String under, View end, float high) {
        if (high > 58 && into.getChildCount() > 0) into.addView(Ui.rule(a), new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(a, 1))));
        LinearLayout r = Kit.line(a);
        r.setMinimumHeight(Ui.dp(a, high));
        r.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        View g = CircleKit.icon(a, glyph, type, 38);
        r.addView(g);
        LinearLayout w = Kit.column(a);
        w.addView(CircleKit.own(a, title, high > 58 ? 16 : 15, Ui.INK, false), Ui.wide(a, 0));
        if (under != null && !under.isEmpty()) w.addView(CircleKit.quiet(a, under), Ui.wide(a, 1));
        r.addView(w, CircleKit.after(a, 14));
        if (end != null) r.addView(end, Kit.start(a, end.getLayoutParams() == null ? -2 : end.getLayoutParams().width, end.getLayoutParams() == null ? -2 : end.getLayoutParams().height, 10));
        into.addView(r, Ui.wide(a, 0));
        return r;
    }

    /** An icon with a few lines beside it, on the page itself. */
    static void aside(Activity a, LinearLayout into, int glyph, String text, float top) {
        LinearLayout r = Kit.line(a);
        r.setGravity(Gravity.TOP);
        r.setPaddingRelative(Ui.dp(a, 6), 0, Ui.dp(a, 6), 0);
        r.addView(new Glyph(a, glyph, Ui.MUTED), new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
        TextView t = Ui.label(a, text, 14, Ui.MUTED, false);
        t.setLineSpacing(Ui.dp(a, 2), 1f);
        r.addView(t, CircleKit.after(a, 12));
        into.addView(r, Ui.wide(a, top));
    }

    /** "Kabir, Nisha and Tara". */
    static String names(List<String> n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.size(); i++) sb.append(i == 0 ? "" : i == n.size() - 1 ? " " + Lang.tr("and") + " " : ", ").append(n.get(i));
        return sb.toString();
    }

    /** What a daily mission is called. */
    static String mission(Context c, Map<String, Object> m) {
        int v = CircleClient.num(m, "value");
        switch (CircleClient.str(m, "kind")) {
            case "early": return Lang.tr("Lamp lit before " + CircleKit.clock(c, v));
            case "hours": return Lang.tr("Study " + v / 60 + " hours");
            default: return CircleClient.str(m, "text");
        }
    }

    static int missionGlyph(Map<String, Object> m) {
        String k = CircleClient.str(m, "kind");
        return k.equals("early") ? Glyph.SUNRISE : k.equals("hours") ? Glyph.CLOCK : Glyph.CHECK;
    }

    static int missionType(Map<String, Object> m) {
        String k = CircleClient.str(m, "kind");
        return k.equals("early") ? Looks.EXERCISE : k.equals("hours") ? Looks.STUDY : Looks.OWN;
    }

    /** "6 hours" or "4 hours 30 min", in English: it goes into a sentence that is translated whole. */
    static String hours(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        return h == 0 ? m + " min" : (h == 1 ? "1 hour" : h + " hours") + (m == 0 ? "" : " " + m + " min");
    }

    /** "3.2h" or "40m", for a small place: where the word for hours is long, only the number. */
    static String brief(int minutes) {
        if (minutes < 60) {
            String m = Lang.tr(minutes + "m");
            return m.length() > 4 ? minutes + "m" : m;
        }
        String n = minutes % 60 < 6 || minutes >= 6000 ? String.valueOf(minutes / 60) : minutes / 60 + "." + minutes % 60 / 6, h = Lang.tr(n + "h");
        return h.length() > n.length() + 2 ? n : h;
    }

    /** "6h a day". */
    static String aDay(int minutes) {
        return Lang.tr(CircleRules.span(minutes) + " a day");
    }

    /** A chip as in a filter: with its colour when it is on. */
    static View chips(Activity a, String[] names, java.util.function.IntPredicate on, java.util.function.IntConsumer pick) {
        android.widget.HorizontalScrollView s = new android.widget.HorizontalScrollView(a);
        s.setHorizontalScrollBarEnabled(false);
        s.setClipToPadding(false);
        LinearLayout r = Kit.line(a);
        int first = -1;
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            if (first < 0 && on.test(i)) first = i;
            r.addView(CircleKit.typed(a, names[i], on.test(i), v -> pick.accept(k)), Kit.start(a, -2, -2, i == 0 ? 0 : 8));
        }
        s.addView(r);
        final int at = first;
        if (at > 2) s.post(() -> s.scrollTo(Math.max(0, r.getChildAt(at).getLeft() - Ui.dp(a, 40)), 0));
        return s;
    }

    /** One week of a person: a square for each day with the hours on it and the time the first lamp was lit. */
    static final class Week extends CircleDraw.Art {
        static final float NAME = 56, GAP = 4, HIGH = 44;
        private final String name;
        private final boolean me;
        private final int[] secs, first;
        private final int goal;

        Week(Context c, String name, boolean me, int[] secs, int[] first, int goal) {
            super(c, HIGH + 5);
            this.name = name;
            this.me = me;
            this.secs = secs;
            this.first = first;
            this.goal = goal;
        }

        static int shade(int secs, int goal) {
            int full = Ui.night ? CircleKit.strong(Looks.STUDY) : Ui.TEAL;
            return secs >= goal * 60 ? full : secs * 3 >= goal * 120 ? DaySky.mix(CircleDraw.base(), full, Ui.night ? 0.55f : 0.36f) : secs > 0 ? DaySky.mix(CircleDraw.base(), full, Ui.night ? 0.28f : 0.17f) : DaySky.mix(CircleDraw.base(), Ui.MUTED, Ui.night ? 0.2f : 0.1f);
        }

        @Override
        void art(Canvas c, float w, float h) {
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            p.setTypeface(Ui.words(true));
            p.setTextSize(14 * Math.min(1.1f, scale()));
            p.setColor(Ui.INK);
            p.setTextAlign(rtl ? android.graphics.Paint.Align.RIGHT : android.graphics.Paint.Align.LEFT);
            String n = android.text.TextUtils.ellipsize(name, new android.text.TextPaint(p), NAME - 2, android.text.TextUtils.TruncateAt.END).toString();
            c.drawText(n, rtl ? w : 0, HIGH / 2 + 5, p);
            float cell = (w - NAME - 6 * GAP) / 7;
            for (int i = 0; i < 7; i++) {
                float x = NAME + i * (cell + GAP);
                if (rtl) x = w - x - cell;
                int s = i < secs.length ? secs[i] : -1;
                if (s < 0) {
                    p.setStyle(android.graphics.Paint.Style.STROKE);
                    p.setStrokeWidth(1);
                    p.setColor(Ui.LINE);
                    r.set(x + 0.5f, 0.5f, x + cell - 0.5f, HIGH - 0.5f);
                    c.drawRoundRect(r, 9, 9, p);
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    continue;
                }
                int fill = shade(s, goal);
                bar(c, x, 0, x + cell, HIGH, 9, fill);
                int ink = android.graphics.Color.luminance(fill) > 0.32f ? 0xFF001D45 : 0xFFFFFFFF;
                if (s == 0) words(c, "0", x + cell / 2, HIGH / 2 + 4, 12 / scale(), Ui.MUTED, false);
                else {
                    int f = i < first.length ? first[i] : -1;
                    String hours = brief(Math.max(1, s / 60));
                    words(c, hours, x + cell / 2, f < 0 ? HIGH / 2 + 5 : 20, 13 / scale(), ink, true, cell - 3);
                    if (f >= 0) words(c, f / 60 % 24 + ":" + (f % 60 < 10 ? "0" : "") + f % 60, x + cell / 2, 34, 11 / scale(), ink, false, cell - 3);
                }
            }
        }
    }

    /** The heads of those squares: the day of the week over its date. */
    static final class Heads extends CircleDraw.Art {
        private final String[] days, dates;
        private final int today;

        Heads(Context c, String[] days, String[] dates, int today) {
            super(c, 36);
            this.days = days;
            this.dates = dates;
            this.today = today;
        }

        @Override
        void art(Canvas c, float w, float h) {
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            float cell = (w - Week.NAME - 6 * Week.GAP) / 7;
            for (int i = 0; i < 7; i++) {
                float x = Week.NAME + i * (cell + Week.GAP) + cell / 2;
                if (rtl) x = w - x;
                words(c, days[i], x, 12, 12, i == today ? Ui.INK : Ui.MUTED, i == today, cell);
                words(c, dates[i], x, 27, 12, i == today ? Ui.INK : Ui.MUTED, i == today, cell);
            }
        }
    }

    /** How many people studied how long, with one's own place marked. */
    static final class Hours extends CircleDraw.Art {
        private final int[] v;
        private final int mine;
        private final String from, to;

        Hours(Context c, int[] v, int mine, String from, String to) {
            super(c, 118);
            this.v = v;
            this.mine = mine;
            this.from = from;
            this.to = to;
        }

        @Override
        void art(Canvas c, float w, float h) {
            int top = 1;
            for (int x : v) top = Math.max(top, x);
            float step = (w + 4) / v.length, foot = 96;
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            for (int i = 0; i < v.length; i++) {
                float x = rtl ? w - (i + 1) * step + 4 : i * step, high = v[i] == 0 ? 3 : Math.max(6, foot * v[i] / top);
                bar(c, x, foot - high, x + step - 4, foot, Math.min(5, high / 2), i == mine ? CircleDraw.full() : DaySky.mix(CircleDraw.base(), Ui.TEAL, 0.32f));
                if (i == mine) words(c, Lang.tr("You"), Math.max(16, Math.min(w - 16, x + step / 2 - 2)), h - 4, 12, Ui.TEAL_DARK, true);
            }
            if (mine > 1) words(c, rtl ? to : from, 12, h - 4, 12, Ui.MUTED, false);
            if (mine < v.length - 2) words(c, rtl ? from : to, w - 14, h - 4, 12, Ui.MUTED, false);
        }
    }

    /** The desk while the timer runs: a lamp from above, and its light. Dark when the timer is paused. */
    static final class Desk extends CircleDraw.Art {
        boolean lit = true;

        Desk(Context c) {
            super(c, 318);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        private void shape(Canvas c, int color, float... at) {
            Path q = new Path();
            q.moveTo(at[0], at[1]);
            for (int i = 2; i < at.length; i += 2) q.lineTo(at[i], at[i + 1]);
            q.close();
            p.setColor(color);
            c.drawPath(q, p);
        }

        @Override
        void art(Canvas c, float w, float h) {
            c.translate((w - 350) / 2, 0);
            if (lit) {
                shape(c, 0xFF2C2A22, 137, 92, 213, 92, 325, 318, 25, 318);
                shape(c, 0xFF3A3626, 137, 92, 213, 92, 283, 318, 67, 318);
            }
            shape(c, lit ? 0xFFF2BC2E : 0xFF5F6470, 152, 20, 198, 20, 224, 92, 126, 92);
            p.setColor(lit ? 0xFFFFE08D : 0xFF7A8090);
            c.drawRect(126, 92, 224, 99, p);
        }
    }
}
