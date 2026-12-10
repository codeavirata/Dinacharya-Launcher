package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** One thin horizontal meter: a track and the part of it that is filled (0 to 1). */
final class MeterBar extends View {
    private float frac;
    private int color;
    private boolean dim;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    MeterBar(Context c, float frac, int color) {
        super(c);
        set(frac, color, false);
    }

    /** {@code dim} draws it faint: an illustration, not a measurement. */
    void set(float frac, int color, boolean dim) {
        this.frac = Math.max(0f, Math.min(1f, frac));
        this.color = color;
        this.dim = dim;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(getContext(), 8));
    }

    @Override
    protected void onDraw(Canvas cv) {
        float h = getHeight();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.night ? 0x26FFFFFF : 0x1A000000);
        r.set(0, 0, getWidth(), h);
        cv.drawRoundRect(r, h / 2f, h / 2f, p);
        if (frac <= 0f) return;
        p.setColor(color);
        if (dim) p.setAlpha(110);
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        float w = Math.max(h, getWidth() * frac);
        if (rtl) r.set(getWidth() - w, 0, getWidth(), h);
        else r.set(0, 0, w, h);
        cv.drawRoundRect(r, h / 2f, h / 2f, p);
        p.setAlpha(255);
    }
}
