package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/** The round box of a to-do: an empty ring, or a filled circle with a tick once it is done. Used as the button of a CheckBox. */
final class CircleTick extends Drawable {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tick = new Path();
    private final int size;
    private final int fill;
    private final int ring;
    private final int mark;
    private final float stroke;
    private boolean checked;

    /** @param sizePx the width and height; {@code fill} is the done colour, {@code ring} the empty ring, {@code mark} the tick */
    CircleTick(int sizePx, int fill, int ring, int mark, float strokePx) {
        this.size = sizePx;
        this.fill = fill;
        this.ring = ring;
        this.mark = mark;
        this.stroke = strokePx;
    }

    @Override
    public void draw(Canvas c) {
        float cx = getBounds().exactCenterX();
        float cy = getBounds().exactCenterY();
        float r = Math.min(getBounds().width(), getBounds().height()) / 2f - stroke / 2f;
        p.setStyle(Paint.Style.FILL);
        if (checked) {
            p.setColor(fill);
            c.drawCircle(cx, cy, r + stroke / 2f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(stroke);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(mark);
            tick.reset();
            tick.moveTo(cx - r * 0.38f, cy + r * 0.02f);
            tick.lineTo(cx - r * 0.08f, cy + r * 0.32f);
            tick.lineTo(cx + r * 0.42f, cy - r * 0.30f);
            c.drawPath(tick, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(stroke);
            p.setColor(ring);
            c.drawCircle(cx, cy, r, p);
        }
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean now = false;
        for (int s : state) if (s == android.R.attr.state_checked) now = true;
        if (now == checked) return false;
        checked = now;
        invalidateSelf();
        return true;
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {
        p.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        p.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
