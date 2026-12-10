package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * The wave of Analytics: "Plan kept" and "Focus" (0 to 100) as two smooth lines over the weeks, months or days of a range, with a soft
 * fill under the first. A day, week or month with nothing saved leaves a gap in the line. Touching or dragging picks a point (a dashed
 * line and bigger dots); the page shows its figures through the listener. In "example" mode it draws a fixed, dimmed illustration that
 * cannot be touched, so nobody reads it as their own data. The curve is {@link WaveMath} (it never goes beyond the figures).
 */
final class WaveChart extends View {
    interface Listener {
        /** The index of the point picked (a bucket of the trend), or -1 when none. */
        void onPicked(int index);
    }

    private int[] kept = new int[0], focus = new int[0];
    private List<String> labels = new ArrayList<>();
    private boolean example;
    private int selected = -1;
    private Listener listener;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private static final int[] EXAMPLE_KEPT = {58, 66, 61, 74, 69, 82, 77, 88};
    private static final int[] EXAMPLE_FOCUS = {44, 52, 47, 60, 56, 70, 63, 74};

    WaveChart(Context c) {
        super(c);
    }

    void setListener(Listener l) {
        this.listener = l;
    }

    /** The figures of each bucket (below 0: nothing saved) and the words under the points. The newest point with figures is picked. */
    void set(List<ReportsStats.Bucket> buckets, List<String> labels) {
        example = false;
        int n = buckets == null ? 0 : buckets.size();
        kept = new int[n];
        focus = new int[n];
        int last = -1;
        for (int i = 0; i < n; i++) {
            ReportsStats.Bucket b = buckets.get(i);
            kept[i] = b.days > 0 ? b.planKept : -1;
            focus[i] = b.days > 0 ? b.focus : -1;
            if (b.days > 0) last = i;
        }
        this.labels = labels == null ? new ArrayList<>() : labels;
        selected = last;
        describe();
        invalidate();
        if (listener != null) listener.onPicked(selected);
    }

    /** A dimmed illustration with these labels (one for each of its eight points, or fewer). */
    void setExample(List<String> labels) {
        example = true;
        kept = EXAMPLE_KEPT;
        focus = EXAMPLE_FOCUS;
        this.labels = labels == null ? new ArrayList<>() : labels;
        selected = -1;
        setContentDescription(Lang.tr("Example chart"));
        invalidate();
    }

    private void describe() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kept.length; i++) {
            if (kept[i] < 0 && focus[i] < 0) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(i < labels.size() ? labels.get(i) : "").append(": ").append(Lang.tr("Plan kept")).append(' ').append(kept[i])
                    .append("%, ").append(Lang.tr("Focus")).append(' ').append(focus[i]).append('%');
        }
        setContentDescription(sb.length() == 0 ? Lang.tr("No days in this period yet") : sb.toString());
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(getContext(), 190));
    }

    // ------------------------------------------------------------------ geometry

    private float padX() {
        return Ui.dp(getContext(), 16);
    }

    private float plotTop() {
        return Ui.dp(getContext(), 10);
    }

    private float plotBottom() {
        return getHeight() - Ui.dp(getContext(), 22);
    }

    /** The position of point i, left to right (right to left where the screen reads that way). */
    private double[] xs() {
        int n = kept.length;
        double[] x = new double[n];
        float l = padX(), r = getWidth() - padX();
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < n; i++) {
            double f = n == 1 ? 0.5 : i / (double) (n - 1);
            x[i] = l + (r - l) * (rtl ? 1 - f : f);
        }
        return x;
    }

    private float yOf(int v) {
        return plotBottom() - (plotBottom() - plotTop()) * Math.max(0, Math.min(100, v)) / 100f;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void onDraw(Canvas cv) {
        int n = kept.length;
        if (n == 0) return;
        Context c = getContext();
        double[] x = xs();
        // the 0 / 50 / 100 lines
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1, Ui.dp(c, 1)));
        p.setColor(Ui.night ? 0x1FFFFFFF : 0x1A000000);
        for (int g = 0; g <= 2; g++) {
            float y = plotBottom() - (plotBottom() - plotTop()) * g / 2f;
            cv.drawLine(0, y, getWidth(), y, p);
        }
        // the picked point's line
        if (selected >= 0 && selected < n) {
            p.setPathEffect(new DashPathEffect(new float[]{Ui.dp(c, 3), Ui.dp(c, 4)}, 0));
            p.setColor(Ui.night ? 0x66FFFFFF : 0x55000000);
            cv.drawLine((float) x[selected], plotTop(), (float) x[selected], plotBottom(), p);
            p.setPathEffect(null);
        }
        int dim = example ? 110 : 255;
        // the fill under "Plan kept", then both lines
        fill(cv, x, kept, dim);
        line(cv, x, focus, Ui.night ? 0xBFFFFFFF : 0xB3000000, Ui.dp(c, 2.5f), dim);
        line(cv, x, kept, Ui.TEAL, Ui.dp(c, 3), dim);
        dots(cv, x, focus, Ui.night ? 0xFFEAF2F0 : 0xFF222222, dim);
        dots(cv, x, kept, Ui.TEAL, dim);
        // the labels under the points: every one that fits, or every second one
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10, getResources().getDisplayMetrics()));
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(Ui.MUTED);
        float widest = 0;
        for (String s : labels) widest = Math.max(widest, p.measureText(s));
        float gap = n < 2 ? getWidth() : (float) Math.abs(x[1] - x[0]);
        int step = Math.max(1, (int) Math.ceil((widest + Ui.dp(c, 6)) / gap));
        for (int i = 0; i < n && i < labels.size(); i++) {
            if (i % step != 0 && i != n - 1) continue;
            if (i != n - 1 && n - 1 - i < step) continue;   // keep the newest label clear of its neighbour
            float tx = (float) Math.max(widest / 2, Math.min(getWidth() - widest / 2, x[i]));
            cv.drawText(labels.get(i), tx, getHeight() - Ui.dp(c, 6), p);
        }
    }

    /** One series as smooth lines, a stretch at a time. */
    private void line(Canvas cv, double[] x, int[] v, int color, float width, int alpha) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        p.setAlpha(Math.round(alphaOf(color) * alpha / 255f));
        for (int[] run : WaveMath.runs(v)) {
            if (run[0] == run[1]) continue;   // one point alone is only a dot
            path.rewind();
            curve(path, x, v, run, false);
            cv.drawPath(path, p);
        }
    }

    private static int alphaOf(int color) {
        return (color >>> 24) & 0xFF;
    }

    private void fill(Canvas cv, double[] x, int[] v, int alpha) {
        p.setStyle(Paint.Style.FILL);
        for (int[] run : WaveMath.runs(v)) {
            if (run[0] == run[1]) continue;
            path.rewind();
            curve(path, x, v, run, true);
            p.setShader(new LinearGradient(0, plotTop(), 0, plotBottom(), (Ui.TEAL & 0x00FFFFFF) | (alpha == 255 ? 0x59000000 : 0x30000000),
                    (Ui.TEAL & 0x00FFFFFF), Shader.TileMode.CLAMP));
            p.setAlpha(255);
            cv.drawPath(path, p);
        }
        p.setShader(null);
    }

    /** The smooth path through a run of points (and, for a fill, down to the baseline and back). */
    private void curve(Path out, double[] x, int[] v, int[] run, boolean close) {
        int len = run[1] - run[0] + 1;
        double[] rx = new double[len], ry = new double[len];
        for (int i = 0; i < len; i++) {
            rx[i] = x[run[0] + i];
            ry[i] = v[run[0] + i];
        }
        // the figures are worked on in screen units, in the order of the run (left to right, or the other way where it reads right to left)
        boolean flip = len > 1 && rx[1] < rx[0];
        if (flip) {
            for (int i = 0; i < len / 2; i++) {
                double t = rx[i];
                rx[i] = rx[len - 1 - i];
                rx[len - 1 - i] = t;
                t = ry[i];
                ry[i] = ry[len - 1 - i];
                ry[len - 1 - i] = t;
            }
        }
        double[] m = WaveMath.slopes(rx, ry);
        float scale = (plotBottom() - plotTop()) / 100f;
        out.moveTo((float) rx[0], yOf((int) Math.round(ry[0])));
        for (int i = 0; i < len - 1; i++) {
            double[] cp = WaveMath.control(rx, ry, m, i);
            out.cubicTo((float) cp[0], plotBottom() - (float) cp[1] * scale, (float) cp[2], plotBottom() - (float) cp[3] * scale,
                    (float) rx[i + 1], yOf((int) Math.round(ry[i + 1])));
        }
        if (close) {
            out.lineTo((float) rx[len - 1], plotBottom());
            out.lineTo((float) rx[0], plotBottom());
            out.close();
        }
    }

    private void dots(Canvas cv, double[] x, int[] v, int color, int alpha) {
        Context c = getContext();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < v.length; i++) {
            if (v[i] < 0) continue;
            boolean sel = i == selected;
            boolean alone = (i == 0 || v[i - 1] < 0) && (i == v.length - 1 || v[i + 1] < 0);
            if (!sel && !alone && v.length > 14) continue;
            p.setColor(color);
            p.setAlpha(alpha);
            cv.drawCircle((float) x[i], yOf(v[i]), Ui.dp(c, sel ? 6 : alone ? 4 : 3), p);
            if (sel) {   // a ring in the card's colour round the picked dot
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(c, 2));
                p.setColor(Ui.night ? 0xFF151B1D : 0xFFFFFFFF);
                cv.drawCircle((float) x[i], yOf(v[i]), Ui.dp(c, 6), p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        p.setAlpha(255);
    }

    // ------------------------------------------------------------------ touch

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (example || kept.length == 0) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                pick(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                pick(e.getX());
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void pick(float at) {
        int i = WaveMath.nearest(at, xs());
        if (i == selected) return;
        selected = i;
        invalidate();
        if (listener != null) listener.onPicked(i);
    }
}
