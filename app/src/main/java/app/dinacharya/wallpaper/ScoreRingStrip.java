package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;

import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * The week on one line: seven small score rings, Monday to Sunday (mirrored where the screen reads right to left), the day's letter above
 * each, and a tick under each day that is saved. A day the person may not open yet (the saved days are part of Pro) shows a padlock in
 * its ring instead of a score; a day to come shows an empty ring.
 */
final class ScoreRingStrip extends View {
    private List<ReportsStats.Cell> cells = new ArrayList<>();
    private boolean open;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Drawable lock;
    private final Drawable tick;

    ScoreRingStrip(Context c) {
        super(c);
        lock = Glyph.drawable(c, Glyph.LOCK, Ui.MUTED, Ui.dp(c, 12));
        tick = Glyph.drawable(c, Glyph.CHECK, Ui.TEAL_DARK, Ui.dp(c, 12));
    }

    /**
     * @param week the seven days
     * @param open true when the saved days may be shown; false: only today's ring shows its score
     */
    void set(List<ReportsStats.Cell> week, boolean open) {
        this.cells = week == null ? new ArrayList<>() : week;
        this.open = open;
        StringBuilder sb = new StringBuilder();
        for (ReportsStats.Cell c : cells) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(c.date.getDayOfWeek().getDisplayName(TextStyle.FULL, Lang.locale())).append(' ');
            sb.append(shows(c) && c.score >= 0 ? String.valueOf(c.score) : c.has && !shows(c) ? Lang.tr("saved") : Lang.tr("no report"));
        }
        setContentDescription(sb.toString());
        requestLayout();
        invalidate();
    }

    /** True when the day's score may be on screen. */
    private boolean shows(ReportsStats.Cell c) {
        return c.has && (open || c.today);
    }

    static int scoreColor(int s) {
        if (s < 0) return Ui.MUTED;
        if (s >= 70) return Ui.TEAL_DARK;
        if (s >= 45) return Ui.AMBER;
        return Ui.RED;
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(getContext(), 92));
    }

    @Override
    protected void onDraw(Canvas cv) {
        int n = cells.size();
        if (n == 0) return;
        Context c = getContext();
        float colW = getWidth() / (float) n;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        float ring = Math.min(colW - Ui.dp(c, 6), Ui.dp(c, 42));
        float stroke = Math.max(Ui.dp(c, 3), ring * 0.11f);
        float top = Ui.dp(c, 20);
        for (int i = 0; i < n; i++) {
            ReportsStats.Cell cell = cells.get(i);
            float cx = (rtl ? n - 1 - i : i) * colW + colW / 2f;
            // the day's letter
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(cell.today ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11, getResources().getDisplayMetrics()));
            p.setColor(cell.today ? Ui.INK : Ui.MUTED);
            p.setTextAlign(Paint.Align.CENTER);
            String letter = cell.date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Lang.locale());
            if (letter.length() > 3) letter = letter.substring(0, 3);
            cv.drawText(letter, cx, Ui.dp(c, 12), p);
            // the ring
            float r = ring / 2f - stroke / 2f;
            float cy = top + ring / 2f;
            box.set(cx - r, cy - r, cx + r, cy + r);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(stroke);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Ui.night ? 0x33FFFFFF : 0x22000000);
            cv.drawOval(box, p);
            if (shows(cell) && cell.score >= 0) {
                p.setColor(scoreColor(cell.score));
                cv.drawArc(box, -90f, 360f * Math.max(0, Math.min(100, cell.score)) / 100f, false, p);
                p.setStyle(Paint.Style.FILL);
                p.setTypeface(Typeface.DEFAULT_BOLD);
                p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, ring >= Ui.dp(c, 36) ? 13 : 11, getResources().getDisplayMetrics()));
                p.setColor(Ui.INK);
                Paint.FontMetrics fm = p.getFontMetrics();
                cv.drawText(String.valueOf(cell.score), cx, cy - (fm.ascent + fm.descent) / 2f, p);
            } else if (cell.has && !shows(cell)) {   // saved, but the saved days are part of Pro
                int s = Ui.dp(c, 12);
                lock.setBounds((int) cx - s / 2, (int) cy - s / 2, (int) cx + s / 2, (int) cy + s / 2);
                lock.draw(cv);
            }
            // a tick under a saved day
            if (cell.has && !cell.today) {
                int s = Ui.dp(c, 12);
                int ty = (int) (top + ring + Ui.dp(c, 4));
                tick.setBounds((int) cx - s / 2, ty, (int) cx + s / 2, ty + s);
                tick.draw(cv);
            }
        }
    }
}
