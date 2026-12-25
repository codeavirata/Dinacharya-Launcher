package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.function.Consumer;

/** The drawn parts of the Circle screens: the ring of a circle, faces, bars and grids. All colours are those of the theme in use. */
final class CircleDraw {
    private CircleDraw() {
    }

    private static int base() {
        return Ui.night ? 0xFF111318 : 0xFFFFFFFF;
    }

    /** What is going on now. */
    static int full() {
        return Ui.TEAL;
    }

    /** What is done. */
    static int half() {
        return DaySky.mix(base(), Ui.TEAL, Ui.night ? 0.52f : 0.46f);
    }

    /** What is still empty. */
    static int pale() {
        return DaySky.mix(base(), Ui.TEAL, Ui.night ? 0.17f : 0.14f);
    }

    /** A mark for "not begun" that can be told from the ground. */
    static int faint() {
        return DaySky.mix(base(), Ui.MUTED, Ui.night ? 0.55f : 0.45f);
    }

    static int rest() {
        return Ui.night ? 0xFFF0C35A : 0xFFC98A00;
    }

    static int late() {
        return Ui.night ? 0xFFE9B44C : 0xFFF6C65B;
    }

    /** A view that measures itself in dp and draws in dp. */
    abstract static class Art extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final float dp;
        private final float high;

        Art(Context c, float high) {
            super(c);
            this.high = high;
            dp = c.getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(getDefaultSize(Ui.dp(getContext(), 100), w), Ui.dp(getContext(), high(MeasureSpec.getSize(w) / dp)));
        }

        /** The height for a width, both in dp. */
        float high(float w) {
            return high;
        }

        @Override
        protected final void onDraw(Canvas c) {
            c.save();
            c.scale(dp, dp);
            p.reset();
            p.setAntiAlias(true);
            art(c, getWidth() / dp, getHeight() / dp);
            c.restore();
        }

        abstract void art(Canvas c, float w, float h);

        void words(Canvas c, String s, float x, float y, float size, int color, boolean bold) {
            words(c, s, x, y, size, color, bold, 1000f);
        }

        /** Words in the middle of {@code x}: a little smaller when they are longer than {@code most}, and cut short only when that is not enough. */
        void words(Canvas c, String s, float x, float y, float size, int color, boolean bold, float most) {
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(Ui.words(bold));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(size * scale());
            p.setColor(color);
            String t = s;
            float wide = p.measureText(t);
            if (wide > most) p.setTextSize(p.getTextSize() * Math.max(0.76f, most / wide));
            if (p.measureText(t) > most + 1) t = android.text.TextUtils.ellipsize(t, new android.text.TextPaint(p), most, android.text.TextUtils.TruncateAt.END).toString();
            c.drawText(t, x, y, p);
        }

        /** Large letters set in the phone make the drawn words larger too, as far as there is room. */
        float scale() {
            return Math.min(1.25f, getResources().getConfiguration().fontScale);
        }

        void bar(Canvas c, float l, float t, float rr, float b, float round, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            r.set(l, t, rr, b);
            c.drawRoundRect(r, round, round, p);
        }

        void face(Canvas c, CircleClient.Person who, float x, float y, float d) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(CircleKit.ground(who));
            c.drawCircle(x, y, d / 2, p);
            words(c, CircleClient.initial(who.name), x, y + d * 0.135f, d * 0.39f / scale(), CircleKit.letter(who), true);
            state(c, who.live, !who.room.isEmpty(), x, y, d);
        }

        /** One ring for studying, two in a room, a broken one on a break. */
        void state(Canvas c, String live, boolean room, float x, float y, float d) {
            if (live.isEmpty()) return;
            boolean study = "study".equals(live);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(study ? full() : rest());
            if (!study) p.setPathEffect(new DashPathEffect(new float[]{3.2f, 3.2f}, 0));
            c.drawCircle(x, y, d / 2 + (room ? 3f : 4f), p);
            p.setPathEffect(null);
            if (study && room) c.drawCircle(x, y, d / 2 + 7f, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** One face with its ring; the ring needs 8dp round it. */
    static final class Face extends Art {
        private final CircleClient.Person who;
        private final float d;

        Face(Context c, CircleClient.Person who, float d) {
            super(c, d + 16);
            this.who = who;
            this.d = d;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), d + 16), Ui.dp(getContext(), d + 16));
        }

        @Override
        void art(Canvas c, float w, float h) {
            face(c, who, w / 2, h / 2, d);
        }
    }

    /** A few faces, one over the edge of the other. */
    static final class Faces extends Art {
        private final List<CircleClient.Person> who;
        private final float d;

        Faces(Context c, List<CircleClient.Person> who, float d) {
            super(c, d + 4);
            this.who = who;
            this.d = d;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), who.isEmpty() ? 0 : d + 4 + (who.size() - 1) * d * 0.76f), Ui.dp(getContext(), d + 4));
        }

        @Override
        void art(Canvas c, float w, float h) {
            for (int i = 0; i < who.size(); i++) {
                float x = d / 2 + 2 + i * d * 0.76f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(Ui.SURFACE);
                c.drawCircle(x, h / 2, d / 2 + 2, p);
                CircleClient.Person q = who.get(i);
                p.setColor(CircleKit.ground(q));
                c.drawCircle(x, h / 2, d / 2, p);
                words(c, CircleClient.initial(q.name), x, h / 2 + d * 0.135f, d * 0.38f / scale(), CircleKit.letter(q), true);
            }
        }
    }

    // ------------------------------------------------------------------ the ring of a circle

    private static void arc(Canvas c, Paint p, RectF r, float x, float y, float rad, float from, float sweep, int color) {
        p.setColor(color);
        r.set(x - rad, y - rad, x + rad, y + rad);
        c.drawArc(r, from - 90, sweep, false, p);
    }

    /** The small ring beside the name of a circle: one part for each of the first members, or how a mentor's group stands. */
    static final class Mini extends Art {
        private final CircleClient.Circle of;

        Mini(Context c, CircleClient.Circle of) {
            super(c, 64);
            this.of = of;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), 64), Ui.dp(getContext(), 64));
        }

        @Override
        void art(Canvas c, float w, float h) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(7);
            if (of.mentor) {
                int all = Math.max(1, of.ok + of.late + of.none), n = Math.min(24, all);
                for (int i = 0; i < n; i++) {
                    float at = (i + 0.5f) / n * all;
                    arc(c, p, r, 32, 32, 26, i * 360f / n + 2, 360f / n - 4, at < of.ok ? full() : at < of.ok + of.late ? rest() : pale());
                }
                return;
            }
            int n = Math.max(1, of.ringOn.size());
            float seg = 360f / n, gap = n == 1 ? 0 : 6;
            for (int i = 0; i < n; i++) {
                float from = i * seg - seg / 2 + gap / 2, len = seg - gap;
                arc(c, p, r, 32, 32, 26, from, len, pale());
                if (i < of.ringOn.size()) {
                    boolean now = "study".equals(of.ringOn.get(i));
                    float part = Math.max(now ? 0.2f : 0f, Math.min(1f, of.ringPart.get(i) / 100f));
                    if (part > 0) arc(c, p, r, 32, 32, 26, from, len * part, now ? full() : half());
                }
            }
        }
    }

    /**
     * The day of a circle as one ring. Up to {@link CircleRules#FACES} people sit round it, each with a part of the ring that fills as they keep their
     * plan; in a bigger circle each person is one line: long for studying now, short for not begun.
     */
    static final class Ring extends Art {
        private final List<CircleClient.Person> who;
        private final int hidden, hiddenRest, weekday, studying;
        private final String under;
        private final Consumer<CircleClient.Person> tap;
        private final List<String> says;

        /** @param says a line under each face, in the order of {@code who} */
        Ring(Context c, List<CircleClient.Person> who, int hidden, int hiddenRest, int studying, String under, int weekday, List<String> says, Consumer<CircleClient.Person> tap) {
            super(c, 0);
            this.who = who;
            this.hidden = hidden;
            this.hiddenRest = hiddenRest;
            this.studying = studying;
            this.under = under;
            this.weekday = weekday;
            this.says = says;
            this.tap = tap;
        }

        private boolean faces() {
            return who.size() <= CircleRules.FACES;
        }

        private float face() {
            return who.size() <= 8 ? 42 : 34;
        }

        @Override
        float high(float w) {
            return faces() ? 398 : 340;
        }

        private float cx(float w, int i) {
            return w / 2 + (float) Math.sin(2 * Math.PI * i / who.size()) * Math.min(w / 2 - 38, 146);
        }

        private float cy(int i) {
            return 197 - (float) Math.cos(2 * Math.PI * i / who.size()) * 146;
        }

        @Override
        void art(Canvas c, float w, float h) {
            float x = w / 2, y = faces() ? 204 : 164;
            if (faces()) {
                int n = who.size();
                float seg = 360f / Math.max(1, n), gap = n <= 1 ? 0 : 8;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(14);
                for (int i = 0; i < n; i++) {
                    CircleClient.Person q = who.get(i);
                    float from = i * seg - seg / 2 + gap / 2, len = seg - gap, part = CircleRules.part(q, weekday);
                    boolean now = "study".equals(q.live);
                    arc(c, p, r, x, y, 92, from, len, pale());
                    if (now) part = Math.max(0.12f, part);
                    if (part > 0) arc(c, p, r, x, y, 92, from, len * part, now ? full() : half());
                }
                float d = face();
                for (int i = 0; i < n; i++) {
                    CircleClient.Person q = who.get(i);
                    float fx = cx(w, i), fy = cy(i);
                    boolean above = Math.abs(fx - x) < 2 && fy < y;   // the words of the one at the top stand over the face, the others under it
                    float most = Math.abs(fx - x) < 2 ? 170 : n <= 8 ? 76 : 62, name = above ? fy - d / 2 - 24 : fy + d / 2 + 18, under = most;
                    float dy = Math.abs(name + 11 - y);   // the line under the name must not touch the ring beside it
                    if (most < 170 && dy < 99) under = Math.max(44, Math.min(most, 2 * (Math.abs(fx - x) - (float) Math.sqrt(99 * 99 - dy * dy) - 1)));
                    face(c, q, fx, fy, d);
                    words(c, q.me ? Lang.tr("You") : q.name, fx, name, 13, Ui.INK, true, most);
                    words(c, says.get(i), fx, name + 15, 12, "study".equals(q.live) ? Ui.TEAL_DARK : "break".equals(q.live) ? Ui.AMBER : Ui.MUTED, "study".equals(q.live), under);
                }
            } else {
                int[] n = new int[4];
                n[CircleRules.NOW] = hidden;
                n[CircleRules.REST] = hiddenRest;
                int mine = CircleRules.NOT;
                for (CircleClient.Person q : who) {
                    if (q.me) mine = CircleRules.state(q);
                    n[CircleRules.state(q)]++;
                }
                n[CircleRules.EARLIER] = Math.max(0, n[CircleRules.EARLIER]);
                n[CircleRules.NOT] = Math.max(0, who.size() - n[0] - n[1] - n[2]);
                int all = Math.max(1, n[0] + n[1] + n[2] + n[3]), at = 0;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(2.2f, Math.min(6f, 500f / all)));
                float[] out = {146, 134, 126, 115};
                int[] col = {full(), rest(), half(), faint()};
                float my = -1;
                for (int k = 0; k < 4; k++) {
                    for (int i = 0; i < n[k]; i++, at++) {
                        double a = Math.toRadians(-90 + (at + 0.5) * 360.0 / all);
                        float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
                        p.setColor(col[k]);
                        c.drawLine(x + 112 * cos, y + 112 * sin, x + out[k] * cos, y + out[k] * sin, p);
                        if (k == mine && i == n[k] / 2 && my < 0) my = (float) a;
                    }
                }
                p.setStyle(Paint.Style.FILL);
                float mx = x + 157 * (float) Math.cos(my), mw = y + 157 * (float) Math.sin(my);
                p.setColor(Ui.INK);
                c.drawCircle(mx, mw, 4.5f, p);
                boolean left = Math.cos(my) < 0;
                p.setTextSize(13 * scale());
                p.setTypeface(Ui.words(true));
                String you = Lang.tr("You");
                float half = p.measureText(you) / 2;
                float tx = Math.max(half + 2, Math.min(w - half - 2, mx + (left ? -half - 10 : half + 10)));
                if (Math.abs(tx - mx) < half + 6) words(c, you, tx, mw + (Math.sin(my) < 0 ? -9 : 18), 13, Ui.INK, true);
                else words(c, you, tx, mw + 4.5f, 13, Ui.INK, true);
            }
            p.setTypeface(Ui.head());
            words(c, String.valueOf(studying), x, y + (faces() ? 6 : 12), faces() ? 52 / scale() : 70 / scale(), Ui.TEAL_DARK, false);
            words(c, Lang.tr("studying now"), x, y + (faces() ? 29 : 38), faces() ? 14 : 16, Ui.INK, true, faces() ? 140 : 184);
            words(c, under, x, y + (faces() ? 48 : 58), 13, Ui.MUTED, false, faces() ? 124 : 184);
        }

        @Override
        @android.annotation.SuppressLint("ClickableViewAccessibility")
        public boolean onTouchEvent(MotionEvent e) {
            if (!faces() || tap == null) return super.onTouchEvent(e);
            if (e.getAction() == MotionEvent.ACTION_DOWN) return at(e) != null;
            if (e.getAction() == MotionEvent.ACTION_UP) {
                CircleClient.Person q = at(e);
                if (q != null) {
                    playSoundEffect(android.view.SoundEffectConstants.CLICK);
                    tap.accept(q);
                }
            }
            return true;
        }

        private CircleClient.Person at(MotionEvent e) {
            float w = getWidth() / dp;
            for (int i = 0; i < who.size(); i++) {
                float dx = e.getX() / dp - cx(w, i), dy = e.getY() / dp - cy(i);
                if (Math.abs(dx) < 36 && Math.abs(dy) < 40) return who.get(i);
            }
            return null;
        }
    }

    /** One line of the ring, as its key. */
    static final class Key extends Art {
        private final int color;
        private final float tall;

        Key(Context c, int color, float tall) {
            super(c, 26);
            this.color = color;
            this.tall = tall;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), 6), Ui.dp(getContext(), 26));
        }

        @Override
        void art(Canvas c, float w, float h) {
            bar(c, 0, h / 2 - tall / 2, 5, h / 2 + tall / 2, 2.5f, color);
        }
    }

    // ------------------------------------------------------------------ bars

    /** Seven small bars: the scores of the days of a week. */
    static final class Week extends Art {
        private final int[] v;
        private final boolean me;

        Week(Context c, int[] v, boolean me) {
            super(c, 36);
            this.v = v;
            this.me = me;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), 74), Ui.dp(getContext(), 36));
        }

        @Override
        void art(Canvas c, float w, float h) {
            for (int i = 0; i < 7; i++) {
                int s = i < v.length ? v[i] : -1;
                float t = s < 0 ? 4 : Math.max(5, s * 0.34f);
                bar(c, i * 11, h - t, i * 11 + 8, h, Math.min(3, t / 2), s < 0 ? pale() : me ? full() : half());
            }
        }
    }

    /** Seven columns with their numbers over them and the days under them. */
    static final class Columns extends Art {
        private final int[] v;
        private final int most, strong, low;
        private final String[] days;

        /** @param strong the column in the full colour (-1: all of them); {@code low}: a value under this is marked as low (0: none) */
        Columns(Context c, int[] v, int most, int strong, int low, String[] days, float high) {
            super(c, high);
            this.v = v;
            this.most = Math.max(1, most);
            this.strong = strong;
            this.low = low;
            this.days = days;
        }

        @Override
        void art(Canvas c, float w, float h) {
            float step = w / 7, foot = h - 20, room = foot - 20;
            for (int i = 0; i < 7; i++) {
                int s = i < v.length ? v[i] : -1;
                float x = step * (i + 0.5f), t = s <= 0 ? 6 : Math.max(8, room * Math.min(1f, s / (float) most));
                bar(c, x - 14, foot - t, x + 14, foot, s <= 0 ? 3 : 8, s <= 0 ? pale() : s < low ? late() : strong < 0 || strong == i ? full() : half());
                if (s > 0) words(c, String.valueOf(s), x, foot - t - 6, 12, Ui.MUTED, false);
                words(c, days[i], x, h - 4, 12, Ui.MUTED, false);
            }
        }
    }

    /** How many people have each score, with one's own place marked. */
    static final class Spread extends Art {
        private final int[] n;
        private final int mine;
        private final String low, own;

        Spread(Context c, int[] n, int mine, String low, String own) {
            super(c, 122);
            this.n = n;
            this.mine = mine;
            this.low = low;
            this.own = own;
        }

        @Override
        void art(Canvas c, float w, float h) {
            int most = 1;
            for (int v : n) most = Math.max(most, v);
            float gap = 4, step = (w + gap) / n.length, foot = h - 22, room = foot - 2;
            for (int i = 0; i < n.length; i++) {
                float t = n[i] == 0 ? 3 : Math.max(5, room * n[i] / most);
                bar(c, i * step, foot - t, i * step + step - gap, foot, Math.min(5, t / 2), n[i] == 0 ? pale() : i == mine ? full() : half());
            }
            p.setTextSize(12 * scale());
            p.setTypeface(Ui.words(true));
            float at = mine * step + (step - gap) / 2, half = p.measureText(own) / 2, l = p.measureText(low);
            at = Math.max(half, Math.min(w - half, at));
            words(c, own, at, h - 5, 12, Ui.TEAL_DARK, true);
            if (at - half > l + 8) words(c, low, l / 2, h - 5, 12, Ui.MUTED, false);
            if (at + half < w - 32) words(c, "100", w - 11 * scale(), h - 5, 12, Ui.MUTED, false);
        }
    }

    /** A plain bar, part of the way. */
    static final class Bar extends Art {
        private final float part;
        private final int color, ground;

        Bar(Context c, float part, int color, int ground) {
            super(c, 10);
            this.part = Math.max(0, Math.min(1, part));
            this.color = color;
            this.ground = ground;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        void art(Canvas c, float w, float h) {
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            bar(c, 0, 0, w, h, 5, ground);
            float l = part == 0 ? 0 : Math.max(10, w * part);
            if (l > 0) bar(c, rtl ? w - l : 0, 0, rtl ? w : l, h, 5, color);
        }
    }

    /** Two sides of one bar. */
    static final class Duel extends Art {
        private final float a, b;

        Duel(Context c, float a, float b) {
            super(c, 10);
            this.a = a;
            this.b = b;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        void art(Canvas c, float w, float h) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) c.scale(-1, 1, w / 2, h / 2);   // mine is beside my face
            float part = a + b <= 0 ? 0.5f : Math.max(0.04f, Math.min(0.96f, a / (a + b))), x = (w - 3) * part;
            boolean none = a + b <= 0;
            bar(c, 0, 0, x, h, 5, none ? pale() : full());
            bar(c, x + 3, 0, w, h, 5, none ? pale() : half());
        }
    }

    /** The rounds of a room: study, break, study, and how far it has come. */
    static final class Rounds extends Art {
        private final LiveTimer t;
        private final long now;

        Rounds(Context c, LiveTimer t, long now) {
            super(c, 10);
            this.t = t;
            this.now = now;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        void art(Canvas c, float w, float h) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) c.scale(-1, 1, w / 2, h / 2);
            float parts = t.rounds * t.study + (t.rounds - 1) * Math.max(t.rest, t.study / 5f), k = (w - 3 * (2 * t.rounds - 2)) / parts, x = 0;
            long at = t.start;
            for (int i = 0; i < t.rounds; i++) {
                float l = t.study * k;
                bar(c, x, 0, x + l, h, 5, pale());
                float done = Math.max(0f, Math.min(1f, (now - at) / (t.study * 60000f)));
                if (done > 0) bar(c, x, 0, x + Math.max(10, l * done), h, 5, full());
                at += (t.study + t.rest) * 60000L;
                x += l + 3;
                if (i < t.rounds - 1) {
                    float b = Math.max(t.rest, t.study / 5f) * k;
                    bar(c, x, 0, x + b, h, 5, late());
                    x += b + 3;
                }
            }
        }
    }

    // ------------------------------------------------------------------ grids

    /** The people of one team in a mentor's grid: a box each, filled, with "!", empty, or with a cross. */
    static final class Cells extends Art {
        private final List<String> states;
        private final int across;

        Cells(Context c, List<String> states, int across) {
            super(c, 0);
            this.states = states;
            this.across = across;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        float high(float w) {
            return 28f * Math.max(1, (states.size() + across - 1) / across);
        }

        @Override
        void art(Canvas c, float w, float h) {
            float step = (w + 3) / across, d = step - 3;
            for (int i = 0; i < states.size(); i++) cell(c, states.get(i), i % across * step, i / across * 28 + 2, d, 24);
        }

        void cell(Canvas c, String s, float x, float y, float w, float h) {
            switch (s) {
                case "ok": bar(c, x, y, x + w, y + h, 7, full()); break;
                case "kept":
                    bar(c, x, y, x + w, y + h, 7, full());
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(2f);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setColor(Ui.ON_FILL);
                    c.drawLine(x + w / 2 - 4.6f, y + h / 2 + 0.4f, x + w / 2 - 1.4f, y + h / 2 + 3.8f, p);
                    c.drawLine(x + w / 2 - 1.4f, y + h / 2 + 3.8f, x + w / 2 + 4.8f, y + h / 2 - 3.8f, p);
                    break;
                case "behind":
                    bar(c, x, y, x + w, y + h, 7, late());
                    words(c, "!", x + w / 2, y + h / 2 + 5, 14 / scale(), 0xFF4A3400, true);
                    break;
                case "away":
                case "missed":
                    boolean soft = s.equals("missed");
                    bar(c, x, y, x + w, y + h, 7, soft ? late() : Ui.RED);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(2f);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setColor(soft ? 0xFF4A3400 : Ui.night ? 0xFF3A0B05 : 0xFFFFFFFF);
                    float m = x + w / 2, n = y + h / 2;
                    c.drawLine(m - 3.5f, n - 3.5f, m + 3.5f, n + 3.5f, p);
                    c.drawLine(m + 3.5f, n - 3.5f, m - 3.5f, n + 3.5f, p);
                    break;
                default:
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.5f);
                    p.setColor(faint());
                    r.set(x + 1, y + 1, x + w - 1, y + h - 1);
                    if ("hidden".equals(s)) p.setPathEffect(new DashPathEffect(new float[]{3, 3}, 0));
                    c.drawRoundRect(r, 6.5f, 6.5f, p);
                    p.setPathEffect(null);
            }
        }
    }

    /** One day of a challenge: done, missed, or still ahead. */
    static final class Tick extends Art {
        private final char state;

        Tick(Context c, char state) {
            super(c, 36);
            this.state = state;
            setContentDescription(Lang.tr(state == '1' ? "Done" : state == '0' ? "Missed" : "Ahead"));
        }

        @Override
        void art(Canvas c, float w, float h) {
            float x = w / 2, y = h / 2;
            p.setStyle(Paint.Style.FILL);
            if (state == '2') {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f);
                p.setColor(faint());
                p.setPathEffect(new DashPathEffect(new float[]{3, 3}, 0));
                c.drawCircle(x, y, 12, p);
                p.setPathEffect(null);
                return;
            }
            p.setColor(state == '1' ? full() : pale());
            c.drawCircle(x, y, 13, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(2f);
            p.setColor(state == '1' ? Ui.ON_FILL : Ui.MUTED);
            if (state == '1') {
                c.drawLine(x - 4.6f, y + 0.4f, x - 1.4f, y + 3.8f, p);
                c.drawLine(x - 1.4f, y + 3.8f, x + 4.8f, y - 3.8f, p);
            } else {
                c.drawLine(x - 3, y - 3, x + 3, y + 3, p);
                c.drawLine(x + 3, y - 3, x - 3, y + 3, p);
            }
        }
    }

    /** When each person studies, with the best time marked behind the lines. */
    static final class Hours extends Art {
        private final List<String> names;
        private final List<int[][]> spans;
        private final int me, from, to;
        private final CircleRules.Window best;
        private final String[] marks;

        /** @param from the first and the last minute shown; {@code marks} the clock times at every third hour from 6 */
        Hours(Context c, List<String> names, List<int[][]> spans, int me, int from, int to, CircleRules.Window best, String[] marks) {
            super(c, 0);
            this.names = names;
            this.spans = spans;
            this.me = me;
            this.from = from;
            this.to = to;
            this.best = best;
            this.marks = marks;
        }

        @Override
        float high(float w) {
            return names.size() * 40 + 20;
        }

        @Override
        void art(Canvas c, float w, float h) {
            float l = 64, k = (w - l - 4) / (to - from);
            if (best != null) bar(c, l + (best.from - from) * k, 0, l + (best.to - from) * k, h - 20, 10, Ui.night ? 0xFF4A3D17 : 0xFFFFE9A8);
            for (int i = 0; i < names.size(); i++) {
                p.setTypeface(Ui.words(i == me));
                p.setTextAlign(Paint.Align.LEFT);
                p.setTextSize(14 * Math.min(1.1f, scale()));
                p.setColor(Ui.INK);
                p.setStyle(Paint.Style.FILL);
                String t = android.text.TextUtils.ellipsize(names.get(i), new android.text.TextPaint(p), l - 6, android.text.TextUtils.TruncateAt.END).toString();
                c.drawText(t, 0, i * 40 + 25, p);
                for (int[] s : spans.get(i)) {
                    float a = l + (Math.max(from, s[0]) - from) * k, b = l + (Math.min(to, s[1]) - from) * k;
                    if (b > a) bar(c, a, i * 40 + 12, Math.max(a + 4, b), i * 40 + 28, Math.min(6, (b - a) / 2), i == me ? full() : half());
                }
            }
            for (int i = 0; i < marks.length; i++) words(c, marks[i], l + (360 + i * 180 - from) * k, h - 3, 12, Ui.MUTED, false);
        }
    }

    /** The ring of the time that is studied now. */
    static final class Timer extends Art {
        float part;
        String big = "", line = "";
        boolean rest;

        Timer(Context c) {
            super(c, 280);
        }

        @Override
        void art(Canvas c, float w, float h) {
            float x = w / 2, y = h / 2;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(10);
            p.setStrokeCap(Paint.Cap.ROUND);
            arc(c, p, r, x, y, 130, 0, 360, pale());
            if (part > 0) arc(c, p, r, x, y, 130, 0, 360 * Math.min(1f, part), rest ? CircleDraw.rest() : full());
            p.setTypeface(Ui.head());
            words(c, big, x, y + 16, (big.length() > 5 ? 52 : 66) / scale(), Ui.INK, false);
            words(c, line, x, y + 46, 15, Ui.MUTED, false, 200);
        }
    }

    /** How the days of a small group stand, for its mentor: one part of a ring for each person. */
    static final class Group extends Art {
        private final int ok, late, rest;

        Group(Context c, int ok, int late, int rest) {
            super(c, 148);
            this.ok = ok;
            this.late = late;
            this.rest = rest;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(Ui.dp(getContext(), 148), Ui.dp(getContext(), 148));
        }

        @Override
        void art(Canvas c, float w, float h) {
            int n = Math.max(1, ok + late + rest);
            float seg = 360f / n, gap = n == 1 ? 0 : Math.min(4, seg * 0.25f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(16);
            for (int i = 0; i < n; i++) arc(c, p, r, 74, 74, 62, i * seg - seg / 2 + gap / 2, seg - gap, i < ok ? full() : i < ok + late ? rest() : pale());
        }
    }

    /** The ring of a week that is over, with one's own place in it. */
    static final class Whole extends Art {
        private final int n;
        private final String big, line;

        Whole(Context c, int n, String big, String line) {
            super(c, 260);
            this.n = Math.max(1, Math.min(24, n));
            this.big = big;
            this.line = line;
        }

        @Override
        void art(Canvas c, float w, float h) {
            float x = w / 2, y = h / 2, seg = 360f / n, gap = n == 1 ? 0 : Math.min(6, seg * 0.2f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(16);
            for (int i = 0; i < n; i++) arc(c, p, r, x, y, 118, i * seg - seg / 2 + gap / 2, seg - gap, i == 0 ? full() : half());
            words(c, big, x, y + 14, (big.length() > 5 ? 50 : 70) / scale(), Ui.TEAL_DARK, false, 190);
            words(c, line, x, y + 46, 14, Ui.MUTED, false, 190);
        }
    }
}
