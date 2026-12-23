package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/**
 * The Fluid Horizon sky (a twilight gradient, still stars, three layers of hills) as a background for a screen: the lock, the pause,
 * the wake-up alarm and the sleep screen sit on it. It is the same picture as the home wallpaper ({@link FluidScene}), drawn once
 * per size and never moving, so it costs nothing while the screen is on.
 */
final class FluidBackdrop extends Drawable {
    private final FluidScene scene = new FluidScene();
    private final boolean dark;

    FluidBackdrop(boolean dark) {
        this.dark = dark;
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
        scene.draw(c, DaySky.W, h / k, dark);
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
