package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Pairs of bars, one pair for each day, week or month: how much of the plan was kept and how focused the task slots were, 0 to 100. A
 * figure that could not be measured leaves a short dash instead of a bar. In "example" mode it draws a fixed illustration, dimmed and
 * with no numbers, so nobody reads it as their own data.
 */
final class TrendBars extends View {
    private List<ReportsStats.Bucket> buckets = new ArrayList<>();
    private List<String> labels = new ArrayList<>();
    private boolean example;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private static final int[] EXAMPLE_KEPT = {62, 74, 58, 81, 70, 88, 77};
    private static final int[] EXAMPLE_FOCUS = {48, 66, 52, 70, 64, 79, 68};

    TrendBars(Context c) {
        super(c);
    }

    /** The colour of the "Plan kept" bars and of the "Focus" bars, so the legend can match. */
    static int keptColor() {
        return Ui.TEAL;
    }

    static int focusColor() {
        return Ui.night ? 0x99FFFFFF : 0x99000000;
    }

    void set(List<ReportsStats.Bucket> buckets, List<String> labels) {
        this.example = false;
        this.buckets = buckets == null ? new ArrayList<>() : buckets;
        this.labels = labels == null ? new ArrayList<>() : labels;
        describe();
        invalidate();
    }

    /** A dimmed illustration of what the chart will look like; labels are the days it stands under. */
    void setExample(List<String> labels) {
        this.example = true;
        this.buckets = new ArrayList<>();
        this.labels = labels == null ? new ArrayList<>() : labels;
        setContentDescription(Lang.tr("Example chart"));
        invalidate();
    }

    private void describe() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < buckets.size(); i++) {
            ReportsStats.Bucket b = buckets.get(i);
            if (b.days == 0) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(i < labels.size() ? labels.get(i) : "").append(": ").append(Lang.tr("Plan kept")).append(' ').append(b.planKept)
                    .append("%, ").append(Lang.tr("Focus")).append(' ').append(b.focus).append('%');
        }
        setContentDescription(sb.length() == 0 ? Lang.tr("No days in this period yet") : sb.toString());
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(getContext(), 150));
    }

    @Override
    protected void onDraw(Canvas cv) {
        Context c = getContext();
        int n = example ? EXAMPLE_KEPT.length : buckets.size();
        if (n == 0) return;
        float labelH = Ui.dp(c, 18);
        float top = Ui.dp(c, 4);
        float bottom = getHeight() - labelH;
        float h = bottom - top;
        // the 0 / 50 / 100 lines
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1, Ui.dp(c, 1)));
        p.setColor(Ui.night ? 0x1FFFFFFF : 0x1A000000);
        for (int g = 0; g <= 2; g++) {
            float y = bottom - h * g / 2f;
            cv.drawLine(0, y, getWidth(), y, p);
        }
        float colW = getWidth() / (float) n;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        float gap = Math.max(Ui.dp(c, 2), colW * 0.08f);
        float barW = Math.min(Ui.dp(c, 18), (colW - gap * 3) / 2f);
        float radius = Math.min(barW / 2f, Ui.dp(c, 4));
        p.setStyle(Paint.Style.FILL);
        float sp11 = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10, getResources().getDisplayMetrics());
        p.setTextSize(sp11);
        p.setTextAlign(Paint.Align.CENTER);
        // labels: every one that fits, or every second one
        float widest = 0;
        for (String s : labels) widest = Math.max(widest, p.measureText(s));
        int step = Math.max(1, (int) Math.ceil((widest + Ui.dp(c, 4)) / colW));
        for (int i = 0; i < n; i++) {
            float cx = (rtl ? n - 1 - i : i) * colW + colW / 2f;
            int kept, focus;
            if (example) {
                kept = EXAMPLE_KEPT[i];
                focus = EXAMPLE_FOCUS[i];
            } else {
                kept = buckets.get(i).planKept;
                focus = buckets.get(i).focus;
            }
            bar(cv, cx - barW - gap / 2f, barW, bottom, h, kept, keptColor(), radius);
            bar(cv, cx + gap / 2f, barW, bottom, h, focus, focusColor(), radius);
            if (i < labels.size() && i % step == 0) {
                p.setColor(Ui.MUTED);
                p.setAlpha(255);
                cv.drawText(labels.get(i), cx, getHeight() - Ui.dp(c, 4), p);
            }
        }
        p.setAlpha(255);
    }

    private void bar(Canvas cv, float left, float w, float bottom, float h, int v, int color, float radius) {
        if (v < 0) {   // not measured: a dash on the baseline
            p.setColor(Ui.MUTED);
            r.set(left, bottom - Ui.dp(getContext(), 2), left + w, bottom);
            cv.drawRoundRect(r, 1, 1, p);
            return;
        }
        float bh = Math.max(Ui.dp(getContext(), 3), h * Math.min(100, v) / 100f);
        p.setColor(color);
        if (example) p.setAlpha(110);
        r.set(left, bottom - bh, left + w, bottom);
        cv.drawRoundRect(r, radius, radius, p);
        p.setAlpha(255);
    }
}
