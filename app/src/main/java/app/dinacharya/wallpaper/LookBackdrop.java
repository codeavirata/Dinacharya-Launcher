package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/**
 * The quiet sky of the theme in use ({@link LookScene}) as a background for a screen: the lock, the pause and the alarms sit on it. It is drawn
 * once per size and never moves, so it costs nothing while the screen is on.
 */
final class LookBackdrop extends Drawable {
    private final LookScene scene = new LookScene();
    private final int design;
    private final boolean dark;

    LookBackdrop(int design, boolean dark) {
        this.design = design;
        this.dark = dark;
    }

    private boolean bright;

    /** The stronger sky of the slot alarm: Sunrise by day goes from yellow to coral. */
    LookBackdrop bright() {
        bright = true;
        return this;
    }

    @Override
    public void draw(Canvas c) {
        int w = getBounds().width();
        int h = getBounds().height();
        if (w <= 0 || h <= 0) return;
        float k = w / DaySky.W;
        int save = c.save();
        c.translate(getBounds().left, getBounds().top);
        c.scale(k, k);
        if (bright && design == Looks.SUNRISE && !dark) scene.morning(c, DaySky.W, h / k);
        else scene.draw(c, DaySky.W, h / k, design, dark, 0f, 0f);
        c.restoreToCount(save);
    }

    @Override
    public void setAlpha(int alpha) {
        // the picture is opaque
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        // the picture keeps its own colours
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
