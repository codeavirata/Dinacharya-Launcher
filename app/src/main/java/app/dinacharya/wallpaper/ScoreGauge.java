package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** The score of the day as a ring: a quiet track, the part earned in colour, and the number in the middle. */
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
        float stroke = s * 0.098f;
        float pad = stroke / 2f;
        box.set(pad, pad, s - pad, s - pad);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(stroke);
        p.setColor(DaySky.alpha(Ui.INK, 0.12f));
        c.drawArc(box, 0, 360, false, p);
        if (score > 0) {
            p.setColor(color);
            c.drawArc(box, -90, 360f * Math.min(100, score) / 100f, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(Ui.INK);
        p.setTypeface(Ui.words(true));
        p.setTextSize(s * 0.30f);
        c.drawText(score < 0 ? "\u2013" : String.valueOf(score), s / 2f, s / 2f + s * 0.105f, p);
    }
}
