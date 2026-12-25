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
    private android.view.View part;

    private boolean blue;

    /** The night of Twilight, for the bedtime question: the same light and rings in a deep blue. */
    LookBackdrop night() {
        blue = true;
        return this;
    }

    /** For a view that covers a part of the window: its piece of the picture, so that it runs on under the bars of the phone. */
    LookBackdrop within(android.view.View v) {
        part = v;
        return this;
    }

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
        int dx = 0, dy = 0;
        if (part != null && part.isAttachedToWindow() && part.getRootView() != part) {
            int[] at = new int[2];
            part.getLocationInWindow(at);
            dx = at[0];
            dy = at[1];
            w = part.getRootView().getWidth();
            h = part.getRootView().getHeight();
        }
        float k = w / DaySky.W;
        int save = c.save();
        c.clipRect(getBounds());
        c.translate(getBounds().left - dx, getBounds().top - dy);
        c.scale(k, k);
        if (bright && Looks.sun(design)) scene.morning(c, DaySky.W, h / k, design == Looks.SUMMIT, dark);
        else if (blue && design == Looks.TWILIGHT) scene.night(c, DaySky.W, h / k, dark);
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
