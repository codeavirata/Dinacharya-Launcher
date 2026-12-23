package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/**
 * The day as a sun crossing the sky, from waking to bed (the top of Home in Sunrise): the part that has passed is the bright part of the arc, and
 * the sun stands where the day is now. The words about the slot going on sit under the arc, in {@link #words}.
 */
final class DayArc extends FrameLayout {
    final LinearLayout words;
    private final float at;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float dp;

    /** {@code at}: how far through the day it is, 0 to 1. */
    DayArc(Context c, float at) {
        super(c);
        this.at = Math.max(0f, Math.min(1f, at));
        dp = c.getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setGravity(Gravity.CENTER_HORIZONTAL);
        addView(words, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        float r = radius(w);
        int side = (int) (w / 2f - r * 0.8f);
        words.setPadding(side, 0, side, (int) (6 * dp));
        words.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        // long words push the arc up, so they never run into it
        int need = Math.max((int) (r + 26 * dp), words.getMeasuredHeight() + (int) (r * 0.42f + 26 * dp));
        super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(need, MeasureSpec.EXACTLY));
    }

    private float radius(int w) {
        return Math.min(w / 2f - 20 * dp, 170 * dp);
    }

    @Override
    protected void onDraw(Canvas c) {
        float r = radius(getWidth());
        float cx = getWidth() / 2f, cy = r + 20 * dp;
        box.set(cx - r, cy - r, cx + r, cy + r);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(10 * dp);
        p.setColor(DaySky.mix(Ui.T.bg, Ui.T.kinds[0], 0.45f));
        c.drawArc(box, 180f, 180f, false, p);
        if (at > 0.005f) {
            p.setColor(DaySky.mix(Ui.T.kinds[0], Ui.T.accent, Ui.night ? 0f : 0.45f));
            c.drawArc(box, 180f, 180f * at, false, p);
        }
        double a = Math.PI * (1 - at);
        float x = cx + (float) Math.cos(a) * r, y = cy - (float) Math.sin(a) * r;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.T.bg);
        c.drawCircle(x, y, 20 * dp, p);
        p.setColor(0xFFFFC247);
        c.drawCircle(x, y, 16 * dp, p);
    }
}
