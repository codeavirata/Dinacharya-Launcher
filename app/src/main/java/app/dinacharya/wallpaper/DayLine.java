package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;

/**
 * The slots of a routine, one under another. In Clean it is a calendar: the hours down the side with a line at each, the slots as blocks as tall
 * as they are long, and a red line at the time it is now. A block is never so small that it cannot be touched, and one may be open with its
 * settings under it, so the hours are placed by the blocks themselves: where an hour falls inside a slot, it falls inside its block.
 */
final class DayLine extends LinearLayout {
    /** The room for the hours, before the blocks start (Clean). */
    static final float SIDE = 56;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    /** The slots drawn, in order, and the part of each row that stands for its time. */
    private java.util.List<Routine.Slot> slots = new java.util.ArrayList<>();
    private java.util.List<View> blocks = new java.util.ArrayList<>();
    private int now = -1;
    private boolean h24;

    /** The line is of today (red), or it only shows where the hour of now is in a routine of another day (grey). */
    private boolean today;
    private final Runnable tick;
    private final Runnable every = new Runnable() {
        @Override
        public void run() {
            if (!isShown()) return;
            tick.run();
            postDelayed(this, 20000L);
        }
    };

    /** {@code tick} is called now and then while the day is seen, so that the line can be moved on. */
    DayLine(Context c, Runnable tick) {
        super(c);
        this.tick = tick;
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        setClipChildren(false);
        dp = c.getResources().getDisplayMetrics().density;
        p.setTextSize(12 * c.getResources().getDisplayMetrics().scaledDensity);
    }

    /** {@code now}: the minute of the day it is, counted like the slots' own times, or -1 for none; {@code today}: this routine is the one of today. */
    void set(java.util.List<Routine.Slot> slots, java.util.List<View> blocks, int now, boolean today, boolean h24) {
        this.slots = slots;
        this.blocks = blocks;
        this.now = now;
        this.today = today;
        this.h24 = h24;
        invalidate();
    }

    /** Moves the line of the time. */
    void move(int minute, boolean ofToday) {
        now = minute;
        today = ofToday;
        invalidate();
    }

    /** The hours and the line of now are placed by the blocks, so they move with them while a slot opens or closes. */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        invalidate();
    }

    @Override
    public void onVisibilityAggregated(boolean seen) {
        super.onVisibilityAggregated(seen);
        removeCallbacks(every);
        if (seen) post(every);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(every);
        super.onDetachedFromWindow();
    }

    /** Where a minute of the day is, from the top of this view, or -1 when no block has it. */
    private float yOf(int minute) {
        for (int i = 0; i < slots.size() && i < blocks.size(); i++) {
            Routine.Slot s = slots.get(i);
            if (minute < s.start || minute > s.end || s.end <= s.start) continue;
            // where one slot ends and the next begins, the minute is of the one that begins: the settings of the first may be open between them
            if (minute == s.end && i + 1 < slots.size() && i + 1 < blocks.size() && slots.get(i + 1).start == minute) continue;
            View b = blocks.get(i);
            float top = 0;
            for (View v = b; v != null && v != this; v = v.getParent() instanceof View ? (View) v.getParent() : null) top += v.getTop();
            return top + (minute - s.start) / (float) (s.end - s.start) * b.getHeight();
        }
        return -1;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (!Kit.clean() || slots.isEmpty()) return;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        int first = (slots.get(0).start + 59) / 60, last = slots.get(slots.size() - 1).end / 60;
        float before = -1e6f;
        for (int h = first; h <= last; h++) {
            float y = yOf(h * 60);
            if (y < 0 || y - before < 26 * dp) continue;   // a long night is drawn short: its hours that do not fit are left out
            before = y;
            p.setColor(Ui.night ? 0xFF343842 : 0xFFDDDFE8);
            float x0 = SIDE * dp, w = getWidth();
            if (rtl) c.drawRect(0, y, w - x0, y + Math.max(1, dp), p);
            else c.drawRect(x0, y, w, y + Math.max(1, dp), p);
            p.setColor(Ui.MUTED);
            p.setTypeface(Ui.words(false));
            String s = hour(h % 24);
            float tw = p.measureText(s);
            c.drawText(s, rtl ? w - 48 * dp : 48 * dp - tw, y + 4 * dp, p);
        }
    }

    /** "8 AM", or "08:00" on a 24-hour clock. */
    private String hour(int h) {
        if (h24) return String.format(java.util.Locale.ROOT, "%02d:00", h);
        String full = Routine.formatTime(h * 60, false);   // "8:00 AM", in the words of the language
        return full.replace(":00", "");
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        if (!Kit.clean() || now < 0) return;
        float y = yOf(now);
        if (y < 0) return;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        p.setColor(today ? Ui.night ? 0xFFFF5449 : 0xFFC5221F : Ui.night ? 0xFF8E9099 : 0xFF74777F);
        float x = 51 * dp, w = getWidth();
        if (rtl) c.drawRect(0, y - dp, w - x, y + dp, p);
        else c.drawRect(x, y - dp, w, y + dp, p);
        c.drawCircle(rtl ? w - x : x, y, 6 * dp, p);
    }

}
