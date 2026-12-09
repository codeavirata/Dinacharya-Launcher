package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * The A to Z strip of Fluid Horizon, along the right edge of the list of all apps. At rest it is a slim column of small letters. Under a
 * finger the letters near it swing out to the left along a curve (the letter under the finger the most), a faint line follows the curve, and
 * the chosen letter sits in a frosted pill at the peak of it, so the thumb never covers it. With animations turned off in the phone's
 * settings the letters stay where they are and only the pill shows. The numbers are in {@link FluidRules}.
 *
 * The view is wider than the strip so that the curve and the pill have room, but only a touch that starts on the strip is taken; a touch
 * anywhere else goes to the list underneath.
 */
final class WaveRail extends View {
    interface Listener {
        void onLetter(char letter);
    }

    private static final String LETTERS = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path curve = new Path();
    private final RectF pill = new RectF();
    private boolean[] present = new boolean[LETTERS.length()];
    private Listener listener;
    private int ink = 0xFFFFFFFF;
    private int soft = 0x99FFFFFF;
    private int lens = 0xFF2DD4BF;
    private int lensInk = 0xFF06201F;
    /** The place of the finger on the strip in letters (0 is the middle of the first), or -1 when there is none. */
    private float finger = -1f;
    private int active = -1;
    private boolean reduced;
    private final float dp;

    WaveRail(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(1.2f * dp);
        line.setStrokeCap(Paint.Cap.ROUND);
        try {
            reduced = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (RuntimeException e) {
            reduced = false;
        }
    }

    /** The colours: the letters, the quiet letters, the pill and the letter in it. */
    void setColors(int ink, int soft, int lens, int lensInk) {
        this.ink = ink;
        this.soft = soft;
        this.lens = lens;
        this.lensInk = lensInk;
        invalidate();
    }

    void setListener(Listener l) {
        listener = l;
    }

    void setPresent(boolean[] p) {
        present = p;
        invalidate();
    }

    static int indexOf(char letter) {
        return Math.max(0, LETTERS.indexOf(letter));
    }

    /** The width of the strip the letters stand on, from the right edge of the view. */
    private float stripW() {
        return 30f * dp;
    }

    /** The strip the letters stand on, in this view's own pixels (the rest of the view is room for the wave to swing out into). */
    void stripBounds(android.graphics.RectF out) {
        out.set(getWidth() - stripW(), 0f, getWidth(), getHeight());
    }

    private float stripX() {
        return getWidth() - 15f * dp;
    }

    @Override
    protected void onDraw(Canvas c) {
        final int n = LETTERS.length();
        final float h = getHeight() / (float) n;
        final float x0 = stripX();
        paint.setTextSize(Math.min(h * 0.62f, 11f * dp));
        final float max = reduced ? 0f : FluidRules.WAVE_MAX * dp;
        if (finger >= 0f && !reduced) {
            // a faint curve through the letters that have moved
            curve.reset();
            boolean first = true;
            for (int i = 0; i < n; i++) {
                float off = FluidRules.waveOffset(i - finger, max);
                float y = h * (i + 0.5f);
                if (first) {
                    curve.moveTo(x0 - off + 7f * dp, y);
                    first = false;
                } else {
                    curve.lineTo(x0 - off + 7f * dp, y);
                }
            }
            line.setColor((ink & 0x00FFFFFF) | 0x33000000);
            c.drawPath(curve, line);
        }
        for (int i = 0; i < n; i++) {
            float off = finger >= 0f ? FluidRules.waveOffset(i - finger, max) : 0f;
            float y = h * (i + 0.5f);
            if (i == active) continue;   // it is drawn in the pill
            boolean on = present[i];
            paint.setColor(finger >= 0f && off > 0f ? ink : (on ? ink : soft));
            paint.setAlpha(finger >= 0f && off > 0f ? 255 : (on ? 150 : 70));
            c.drawText(String.valueOf(LETTERS.charAt(i)), x0 - off, y + paint.getTextSize() * 0.35f, paint);
        }
        if (active >= 0) {
            float cx = x0 - max - (reduced ? 22f * dp : 14f * dp);
            float cy = h * (active + 0.5f);
            float hw = 24f * dp;
            float hh = 14f * dp;
            pill.set(cx - hw, cy - hh, cx + hw, cy + hh);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(lens);
            paint.setAlpha(255);
            c.drawRoundRect(pill, hh, hh, paint);
            paint.setColor(lensInk);
            paint.setTextSize(15f * dp);
            paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            c.drawText(String.valueOf(LETTERS.charAt(active)), cx, cy + paint.getTextSize() * 0.35f, paint);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN && e.getX() < getWidth() - stripW()) return false;   // not on the strip: the list gets it
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            finger = -1f;
            active = -1;
            invalidate();
            return true;
        }
        final int n = LETTERS.length();
        float h = getHeight() / (float) n;
        finger = Math.max(0f, Math.min(n - 1f, e.getY() / h - 0.5f));
        int i = FluidRules.letterAt(e.getY(), 0f, getHeight(), n);
        if (i != active) {
            active = i;
            try {
                performHapticFeedback(tick());
            } catch (RuntimeException ignored) {
                // no tick on this phone
            }
            if (listener != null) listener.onLetter(LETTERS.charAt(i));
        }
        invalidate();
        getParent().requestDisallowInterceptTouchEvent(true);
        return true;
    }

    private static int tick() {
        return android.os.Build.VERSION.SDK_INT >= 27 ? HapticFeedbackConstants.CLOCK_TICK : HapticFeedbackConstants.KEYBOARD_TAP;
    }
}
