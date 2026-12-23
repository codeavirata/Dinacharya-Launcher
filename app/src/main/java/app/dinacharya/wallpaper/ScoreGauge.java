package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * The score of the day on an open arc of 240 degrees: a quiet track, the part earned in colour, small ticks inside, and the number
 * in the middle with "/ 100" under it.
 */
final class ScoreGauge extends View {
    private final int score;
    private final int color;
    private final int sizePx;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    ScoreGauge(Context c, int score, int color, int sizeDp) {
        super(c);
        this.score = score;
        this.color = color;
        this.sizePx = Ui.dp(c, sizeDp);
        setContentDescription(Lang.tr("Day score") + " " + (score < 0 ? "-" : score));
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(sizePx, sizePx);
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        float stroke = s * 0.085f;
        float pad = stroke / 2f + s * 0.02f;
        box.set(pad, pad, s - pad, s - pad);
        final float start = 150f, sweep = 240f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(stroke);
        p.setColor(DaySky.alpha(Ui.INK, 0.14f));
        c.drawArc(box, start, sweep, false, p);
        if (score > 0) {
            p.setColor(color);
            c.drawArc(box, start, sweep * Math.min(100, score) / 100f, false, p);
        }
        // small ticks inside the arc, every 10 points; the ones earned a little brighter
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1f, s * 0.012f));
        float cx = s / 2f, cy = s / 2f;
        float r1 = s / 2f - pad - stroke * 1.1f, r2 = r1 - s * 0.045f;
        for (int i = 0; i <= 24; i++) {
            double a = Math.toRadians(start + sweep * i / 24f);
            boolean on = score >= 0 && i / 24f <= score / 100f;
            p.setColor(on ? (color & 0x00FFFFFF) | 0x99000000 : DaySky.alpha(Ui.INK, 0.2f));
            c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(Ui.INK);
        p.setTypeface(LookStore.head(Ui.look == Looks.TWILIGHT ? Looks.CLEAN : Ui.look));
        p.setTextSize(s * 0.30f);
        c.drawText(score < 0 ? "–" : String.valueOf(score), cx, cy + s * 0.07f, p);
        p.setColor(Ui.MUTED);
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        p.setTextSize(s * 0.115f);
        c.drawText("/ 100", cx, cy + s * 0.22f, p);
    }
}
