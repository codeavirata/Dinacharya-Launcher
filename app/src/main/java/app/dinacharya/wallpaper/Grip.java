package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** The six-dot grip at the start of a slot: two columns of three dots, to hold and drag. */
final class Grip extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Grip(Context c, int color) {
        super(c);
        p.setColor(color);
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        for (int col = -1; col <= 1; col += 2) {
            for (int row = -1; row <= 1; row++) {
                c.drawCircle(cx + col * 3.2f * d, cy + row * 5f * d, 1.5f * d, p);
            }
        }
    }
}
