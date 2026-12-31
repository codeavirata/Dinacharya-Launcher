package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Small line icons drawn in code (24 x 24 design grid), so the app needs no image files. */
final class Glyph extends View {
    static final int HOME = 0, ROUTINE = 1, CHART = 2, CLOUD = 3, GEAR = 4, PALETTE = 5, BELL = 6, SHIELD = 7,
            HELP = 8, INFO = 9, PERSON = 10, TARGET = 11, CHEVRON = 12, GLOBE = 13, STAR = 14, MAIL = 15,
            LOCK = 16, CROWN = 17, SUNRISE = 18, CALENDAR = 19, HOURGLASS = 20, BOOK = 21, CHECKLIST = 22, TIMER = 23, CHECK = 24,
            PLAY = 25, MOON = 26, SEARCH = 27, UPLOAD = 28, CLOUD_CHECK = 29, SPARK = 30, ALARM = 31, QUOTE = 32, PAUSE = 33, LIST = 34, CHEVRON_DOWN = 35, FLAME = 36, GRID = 37, WAND = 38, GIFT = 39, BACK = 40,
            COFFEE = 41, SWAP = 42, MORE = 43, EDIT = 44, PLUS = 45, SEND = 46,
            SUN = 47, ROWS = 48, SHARE = 49, CLOCK = 50, DOWNLOAD = 51, QR = 52, WALL = 53, PHONE = 54, EYE_OFF = 55, CHECK_ROUND = 56, SWIPE_UP = 57, LAYERS = 58, CALL = 59, CLIP = 60, PEOPLE = 61, PIN = 62, INVITE = 63,
            VIBRATE = 64, MUTE = 65, BELL_OFF = 66, UNLOCK = 67, CANDLE = 68, TRASH = 69, FLAG = 70, EXIT = 71,
            LAMP = 72, CUP = 73, EYE = 74, BEFORE = 75, AFTER = 76, GO = 77, HOLD = 78, MAN = 79, WOMAN = 80;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path a = new Path();
    private final Path b = new Path();
    private final RectF r = new RectF();
    private int type;
    private int color;

    Glyph(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
        setWillNotDraw(false);
    }

    /** The same icon as a drawable of {@code sizePx}, for the start of a button's text. */
    static android.graphics.drawable.Drawable drawable(final Context c, final int type, final int color, final int sizePx) {
        final Glyph g = new Glyph(c, type, color);
        return new android.graphics.drawable.Drawable() {
            @Override
            public void draw(Canvas canvas) {
                canvas.save();
                canvas.translate(getBounds().left, getBounds().top);
                canvas.scale(getBounds().width() / 24f, getBounds().height() / 24f);
                g.draw24(canvas);
                canvas.restore();
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(android.graphics.ColorFilter filter) {
            }

            @Override
            public int getOpacity() {
                return android.graphics.PixelFormat.TRANSLUCENT;
            }

            @Override
            public int getIntrinsicWidth() {
                return sizePx;
            }

            @Override
            public int getIntrinsicHeight() {
                return sizePx;
            }
        };
    }

    void set(int type, int color) {
        this.type = type;
        this.color = color;
        invalidate();
    }

    void setColor(int color) {
        this.color = color;
        invalidate();
    }

    private void stroke(float w) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
    }

    private void fill() {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth() - getPaddingLeft() - getPaddingRight();
        int h = getHeight() - getPaddingTop() - getPaddingBottom();
        float size = Math.min(w, h);
        if (size <= 0) return;
        c.save();
        c.translate(getPaddingLeft() + (w - size) / 2f, getPaddingTop() + (h - size) / 2f);
        c.scale(size / 24f, size / 24f);
        draw24(c);
        c.restore();
    }

    /** Draws the icon on a 24 x 24 grid. Also used by the image tests. */
    void draw24(Canvas c) {
        p.setColor(color);
        if (Shapes.draw(c, type, p)) return;   // the icons of the pictures; the few others are drawn below
        stroke(1.9f);
        switch (type) {
            case HOME:
                a.reset();
                a.moveTo(3.5f, 11.5f);
                a.lineTo(12, 4.2f);
                a.lineTo(20.5f, 11.5f);
                c.drawPath(a, p);
                a.reset();
                a.moveTo(6, 10);
                a.lineTo(6, 20);
                a.lineTo(18, 20);
                a.lineTo(18, 10);
                c.drawPath(a, p);
                a.reset();
                a.moveTo(10, 20);
                a.lineTo(10, 15);
                a.lineTo(14, 15);
                a.lineTo(14, 20);
                c.drawPath(a, p);
                break;
            case ROUTINE:
                r.set(4, 5.5f, 20, 20.5f);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                c.drawLine(4, 9.5f, 20, 9.5f, p);
                c.drawLine(8.5f, 3.5f, 8.5f, 6.5f, p);
                c.drawLine(15.5f, 3.5f, 15.5f, 6.5f, p);
                c.drawLine(7.5f, 13.3f, 8.5f, 13.3f, p);
                c.drawLine(11, 13.3f, 16.5f, 13.3f, p);
                c.drawLine(7.5f, 16.8f, 8.5f, 16.8f, p);
                c.drawLine(11, 16.8f, 14.5f, 16.8f, p);
                break;
            case CHART:
                stroke(2.6f);
                c.drawLine(6, 19.5f, 6, 13, p);
                c.drawLine(12, 19.5f, 12, 6.5f, p);
                c.drawLine(18, 19.5f, 18, 10, p);
                break;
            case CLOUD: {
                a.reset();
                a.addCircle(9, 13.5f, 4.3f, Path.Direction.CW);
                b.reset();
                b.addCircle(14.2f, 11.2f, 5.2f, Path.Direction.CW);
                a.op(b, Path.Op.UNION);
                b.reset();
                r.set(4.7f, 13, 19.6f, 18.8f);
                b.addRoundRect(r, 2.9f, 2.9f, Path.Direction.CW);
                a.op(b, Path.Op.UNION);
                c.drawPath(a, p);
                break;
            }
            case GEAR: {
                stroke(2.7f);
                for (int i = 0; i < 8; i++) {
                    double ang = Math.PI * i / 4;
                    float cx = (float) Math.cos(ang), cy = (float) Math.sin(ang);
                    c.drawLine(12 + 6.8f * cx, 12 + 6.8f * cy, 12 + 9f * cx, 12 + 9f * cy, p);
                }
                stroke(1.9f);
                c.drawCircle(12, 12, 6.3f, p);
                c.drawCircle(12, 12, 2.4f, p);
                break;
            }
            case PALETTE:
                c.drawCircle(12, 12, 8.6f, p);
                fill();
                c.drawCircle(8.5f, 10, 1.5f, p);
                c.drawCircle(12.5f, 7.6f, 1.5f, p);
                c.drawCircle(16.2f, 10.6f, 1.5f, p);
                c.drawCircle(10.4f, 15.2f, 1.9f, p);
                break;
            case BELL: {
                a.reset();
                a.addCircle(12, 10.8f, 5.6f, Path.Direction.CW);
                b.reset();
                r.set(6.4f, 10.8f, 17.6f, 17);
                b.addRoundRect(r, 0.5f, 0.5f, Path.Direction.CW);
                a.op(b, Path.Op.UNION);
                c.drawPath(a, p);
                c.drawLine(4.8f, 17, 19.2f, 17, p);
                fill();
                c.drawCircle(12, 19.8f, 1.7f, p);
                break;
            }
            case SHIELD:
                a.reset();
                a.moveTo(12, 3);
                a.lineTo(19, 5.8f);
                a.lineTo(19, 11.5f);
                a.lineTo(12, 20.8f);
                a.lineTo(5, 11.5f);
                a.lineTo(5, 5.8f);
                a.close();
                c.drawPath(a, p);
                a.reset();
                a.moveTo(9, 11.6f);
                a.lineTo(11.2f, 13.8f);
                a.lineTo(15.2f, 9.6f);
                c.drawPath(a, p);
                break;
            case HELP:
            case INFO:
                c.drawCircle(12, 12, 9, p);
                fill();
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.DEFAULT_BOLD);
                p.setTextSize(type == HELP ? 12.5f : 12f);
                c.drawText(type == HELP ? "?" : "i", 12, 16.4f, p);
                break;
            case PERSON:
                c.drawCircle(12, 8.4f, 3.8f, p);
                c.save();
                c.clipRect(0, 0, 24, 20.6f);
                r.set(4.8f, 14.4f, 19.2f, 26);
                c.drawRoundRect(r, 6.5f, 6.5f, p);
                c.restore();
                break;
            case PIN:
                a.reset();
                a.moveTo(9, 4);
                a.lineTo(15, 4);
                a.lineTo(14.2f, 10.2f);
                a.lineTo(17.2f, 13.6f);
                a.lineTo(6.8f, 13.6f);
                a.lineTo(9.8f, 10.2f);
                a.close();
                c.drawPath(a, p);
                c.drawLine(12, 13.6f, 12, 20, p);
                break;
            case INVITE:   // a person and a plus
                c.drawCircle(10, 8.4f, 3.7f, p);
                c.save();
                c.clipRect(0, 0, 24, 20.4f);
                r.set(3.4f, 14.2f, 16.6f, 26);
                c.drawRoundRect(r, 6.2f, 6.2f, p);
                c.restore();
                c.drawLine(19.2f, 8.2f, 19.2f, 14.2f, p);
                c.drawLine(16.2f, 11.2f, 22.2f, 11.2f, p);
                break;
            case PEOPLE:   // two people, the second one half behind the first
                c.drawCircle(9.2f, 8.4f, 3.5f, p);
                c.save();
                c.clipRect(0, 0, 24, 19.8f);
                r.set(2.8f, 14f, 15.6f, 25.4f);
                c.drawRoundRect(r, 6f, 6f, p);
                c.restore();
                r.set(11.4f, 4.9f, 18.4f, 11.9f);
                c.drawArc(r, -80, 160, false, p);
                a.reset();
                a.moveTo(17.6f, 14.3f);
                a.cubicTo(19.9f, 15f, 21.2f, 16.9f, 21.2f, 19.8f);
                c.drawPath(a, p);
                break;
            case TARGET:
                c.drawCircle(12, 12, 8.6f, p);
                c.drawCircle(12, 12, 4.6f, p);
                fill();
                c.drawCircle(12, 12, 1.6f, p);
                break;
            case GLOBE:
                stroke(1.9f);
                c.drawCircle(12, 12, 8.6f, p);
                r.set(7.9f, 3.4f, 16.1f, 20.6f);
                c.drawOval(r, p);
                c.drawLine(3.4f, 12, 20.6f, 12, p);
                c.drawLine(12, 3.4f, 12, 20.6f, p);
                break;
            case MAIL:   // an envelope
                r.set(3.4f, 5.8f, 20.6f, 18.2f);
                c.drawRoundRect(r, 2.4f, 2.4f, p);
                a.reset();
                a.moveTo(4.2f, 7.2f);
                a.lineTo(12, 12.8f);
                a.lineTo(19.8f, 7.2f);
                c.drawPath(a, p);
                break;
            case STAR:   // a five-pointed star, outlined
                a.reset();
                for (int i = 0; i < 10; i++) {
                    double ang = Math.PI / 2 + i * Math.PI / 5;
                    float rad = i % 2 == 0 ? 9.2f : 3.9f;
                    float x = 12 + (float) (rad * Math.cos(ang)), y = 12.6f - (float) (rad * Math.sin(ang));
                    if (i == 0) a.moveTo(x, y);
                    else a.lineTo(x, y);
                }
                a.close();
                c.drawPath(a, p);
                break;
            case LOCK:   // a padlock: a body and a shackle, with a keyhole
                r.set(5.2f, 10.6f, 18.8f, 20.6f);
                c.drawRoundRect(r, 2.6f, 2.6f, p);
                a.reset();
                a.moveTo(8.2f, 10.6f);
                a.lineTo(8.2f, 8.2f);
                a.cubicTo(8.2f, 3.6f, 15.8f, 3.6f, 15.8f, 8.2f);
                a.lineTo(15.8f, 10.6f);
                c.drawPath(a, p);
                c.drawLine(12, 14.2f, 12, 17f, p);
                break;
            case CROWN: {   // a crown with three points and a band
                a.reset();
                a.moveTo(3.6f, 18.4f);
                a.lineTo(2.8f, 7.2f);
                a.lineTo(8.2f, 11.6f);
                a.lineTo(12, 4.8f);
                a.lineTo(15.8f, 11.6f);
                a.lineTo(21.2f, 7.2f);
                a.lineTo(20.4f, 18.4f);
                a.close();
                c.drawPath(a, p);
                c.drawLine(4.4f, 21f, 19.6f, 21f, p);
                break;
            }
            case SUNRISE: {   // a half sun on the horizon with its rays
                a.reset();
                a.moveTo(6.4f, 17f);
                a.cubicTo(6.4f, 11.2f, 17.6f, 11.2f, 17.6f, 17f);
                c.drawPath(a, p);
                c.drawLine(2.6f, 17f, 21.4f, 17f, p);
                c.drawLine(12, 4.4f, 12, 7.2f, p);
                c.drawLine(4.6f, 9.6f, 6.6f, 11.4f, p);
                c.drawLine(19.4f, 9.6f, 17.4f, 11.4f, p);
                c.drawLine(7f, 20.6f, 17f, 20.6f, p);
                break;
            }
            case CALENDAR:
                r.set(4, 5.5f, 20, 20.5f);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                c.drawLine(4, 9.5f, 20, 9.5f, p);
                c.drawLine(8.5f, 3.5f, 8.5f, 6.5f, p);
                c.drawLine(15.5f, 3.5f, 15.5f, 6.5f, p);
                break;
            case HOURGLASS:
                a.reset();
                a.moveTo(7, 3.8f);
                a.lineTo(17, 3.8f);
                a.cubicTo(17, 8.6f, 13.4f, 10.4f, 12, 12f);
                a.cubicTo(10.6f, 10.4f, 7, 8.6f, 7, 3.8f);
                c.drawPath(a, p);
                a.reset();
                a.moveTo(7, 20.2f);
                a.lineTo(17, 20.2f);
                a.cubicTo(17, 15.4f, 13.4f, 13.6f, 12, 12f);
                a.cubicTo(10.6f, 13.6f, 7, 15.4f, 7, 20.2f);
                c.drawPath(a, p);
                break;
            case BOOK:   // an open book
                a.reset();
                a.moveTo(12, 6.4f);
                a.cubicTo(9.8f, 4.8f, 6.6f, 4.6f, 3.6f, 5.4f);
                a.lineTo(3.6f, 18.4f);
                a.cubicTo(6.6f, 17.6f, 9.8f, 17.8f, 12, 19.4f);
                a.cubicTo(14.2f, 17.8f, 17.4f, 17.6f, 20.4f, 18.4f);
                a.lineTo(20.4f, 5.4f);
                a.cubicTo(17.4f, 4.6f, 14.2f, 4.8f, 12, 6.4f);
                a.close();
                c.drawPath(a, p);
                c.drawLine(12, 6.4f, 12, 19.4f, p);
                break;
            case CHECKLIST:   // a ticked box and a line of text
                r.set(3.8f, 4.4f, 11.4f, 12f);
                c.drawRoundRect(r, 1.8f, 1.8f, p);
                a.reset();
                a.moveTo(5.8f, 8.2f);
                a.lineTo(7.2f, 9.6f);
                a.lineTo(9.6f, 6.8f);
                c.drawPath(a, p);
                c.drawLine(14.6f, 8.2f, 20.4f, 8.2f, p);
                r.set(3.8f, 13.6f, 11.4f, 21.2f);
                c.drawRoundRect(r, 1.8f, 1.8f, p);
                c.drawLine(14.6f, 17.4f, 20.4f, 17.4f, p);
                break;
            case TIMER:   // a stopwatch
                c.drawCircle(12, 13.6f, 7.4f, p);
                c.drawLine(12, 13.6f, 12, 9.6f, p);
                c.drawLine(9.6f, 3.4f, 14.4f, 3.4f, p);
                c.drawLine(12, 3.4f, 12, 6.2f, p);
                break;
            case CHECK:
                stroke(2.4f);
                a.reset();
                a.moveTo(5.2f, 12.6f);
                a.lineTo(10f, 17.2f);
                a.lineTo(18.8f, 7f);
                c.drawPath(a, p);
                break;
            case PLAY:   // a ring with a play triangle
                c.drawCircle(12, 12, 9, p);
                fill();
                a.reset();
                a.moveTo(10, 8.2f);
                a.lineTo(16.2f, 12);
                a.lineTo(10, 15.8f);
                a.close();
                c.drawPath(a, p);
                break;
            case MOON:
                a.reset();
                a.moveTo(19.6f, 14.8f);
                a.cubicTo(18.2f, 15.4f, 16.8f, 15.6f, 15.2f, 15.2f);
                a.cubicTo(11.4f, 14.2f, 9.2f, 10.2f, 10.4f, 6.4f);
                a.cubicTo(10.6f, 5.8f, 10.8f, 5.2f, 11.2f, 4.6f);
                a.cubicTo(7.2f, 5.2f, 4.2f, 8.8f, 4.4f, 13f);
                a.cubicTo(4.6f, 17.4f, 8.2f, 20.4f, 12.4f, 20.2f);
                a.cubicTo(15.6f, 20f, 18.4f, 17.8f, 19.6f, 14.8f);
                a.close();
                c.drawPath(a, p);
                break;
            case SEARCH:
                c.drawCircle(10.6f, 10.6f, 6.2f, p);
                c.drawLine(15.2f, 15.2f, 20.4f, 20.4f, p);
                break;
            case UPLOAD:   // an arrow up out of a tray
                c.drawLine(12, 15.4f, 12, 4.8f, p);
                a.reset();
                a.moveTo(7.6f, 9f);
                a.lineTo(12, 4.6f);
                a.lineTo(16.4f, 9f);
                c.drawPath(a, p);
                a.reset();
                a.moveTo(4.6f, 14.6f);
                a.lineTo(4.6f, 19.4f);
                a.lineTo(19.4f, 19.4f);
                a.lineTo(19.4f, 14.6f);
                c.drawPath(a, p);
                break;
            case CLOUD_CHECK: {   // a cloud with a tick inside
                a.reset();
                a.addCircle(9, 13.5f, 4.3f, Path.Direction.CW);
                b.reset();
                b.addCircle(15, 11.5f, 5.3f, Path.Direction.CW);
                a.op(b, Path.Op.UNION);
                b.reset();
                b.addRoundRect(5f, 14f, 20f, 18.2f, 2.1f, 2.1f, Path.Direction.CW);
                a.op(b, Path.Op.UNION);
                c.drawPath(a, p);
                a.reset();
                a.moveTo(9.4f, 13.4f);
                a.lineTo(11.4f, 15.4f);
                a.lineTo(15.2f, 11.2f);
                c.drawPath(a, p);
                break;
            }
            case SPARK:   // the four-pointed star of the footer
                fill();
                a.reset();
                a.moveTo(12, 3f);
                a.cubicTo(12.6f, 8.4f, 15.6f, 11.4f, 21f, 12f);
                a.cubicTo(15.6f, 12.6f, 12.6f, 15.6f, 12, 21f);
                a.cubicTo(11.4f, 15.6f, 8.4f, 12.6f, 3f, 12f);
                a.cubicTo(8.4f, 11.4f, 11.4f, 8.4f, 12, 3f);
                a.close();
                c.drawPath(a, p);
                break;
            case ALARM:   // a bell-less clock face with two feet
                c.drawCircle(12, 13.2f, 7.2f, p);
                a.reset();
                a.moveTo(12, 9.4f);
                a.lineTo(12, 13.2f);
                a.lineTo(14.6f, 14.8f);
                c.drawPath(a, p);
                c.drawLine(4.2f, 5.4f, 7.2f, 3.4f, p);
                c.drawLine(19.8f, 5.4f, 16.8f, 3.4f, p);
                break;
            case QUOTE:   // two closing quotation marks
                fill();
                a.reset();
                a.addCircle(8.2f, 14.4f, 3.2f, Path.Direction.CW);
                a.addCircle(16.6f, 14.4f, 3.2f, Path.Direction.CW);
                c.drawPath(a, p);
                stroke(2.2f);
                c.drawLine(10.8f, 13.2f, 8.4f, 20f, p);
                c.drawLine(19.2f, 13.2f, 16.8f, 20f, p);
                break;
            case PAUSE:   // a ring with two bars
                c.drawCircle(12, 12, 9, p);
                stroke(2.4f);
                c.drawLine(9.6f, 8.8f, 9.6f, 15.2f, p);
                c.drawLine(14.4f, 8.8f, 14.4f, 15.2f, p);
                break;
            case LIST:   // three lines with a dot before each
                c.drawLine(10, 7, 20, 7, p);
                c.drawLine(10, 12, 20, 12, p);
                c.drawLine(10, 17, 20, 17, p);
                c.drawLine(4.6f, 7, 4.8f, 7, p);
                c.drawLine(4.6f, 12, 4.8f, 12, p);
                c.drawLine(4.6f, 17, 4.8f, 17, p);
                break;
            case CHEVRON_DOWN:
                stroke(2.2f);
                a.reset();
                a.moveTo(6, 9.5f);
                a.lineTo(12, 15.5f);
                a.lineTo(18, 9.5f);
                c.drawPath(a, p);
                break;
            case FLAME:   // a flame: a drop with a flick at the top and a smaller flame inside
                fill();
                a.reset();
                a.moveTo(12.4f, 2.8f);
                a.cubicTo(13.2f, 6.4f, 18.6f, 8.6f, 18.6f, 14.6f);
                a.cubicTo(18.6f, 18.4f, 15.6f, 21.2f, 12, 21.2f);
                a.cubicTo(8.4f, 21.2f, 5.4f, 18.4f, 5.4f, 14.8f);
                a.cubicTo(5.4f, 12.2f, 6.8f, 10.6f, 8, 9.4f);
                a.cubicTo(8.2f, 11.2f, 9, 12.2f, 10, 12.6f);
                a.cubicTo(9.4f, 8.6f, 10.6f, 5.2f, 12.4f, 2.8f);
                a.close();
                c.drawPath(a, p);
                break;
            case GRID:   // nine dots in three rows
                fill();
                for (int gx = 0; gx < 3; gx++) for (int gy = 0; gy < 3; gy++) c.drawCircle(6.2f + gx * 5.8f, 6.2f + gy * 5.8f, 1.7f, p);
                break;
            case WAND:   // a wand with a few small stars
                stroke(3.4f);
                c.drawLine(5.2f, 18.8f, 13.6f, 10.4f, p);
                stroke(1.6f);
                c.drawLine(17.6f, 3.2f, 17.6f, 8.2f, p);
                c.drawLine(15.1f, 5.7f, 20.1f, 5.7f, p);
                c.drawLine(6.2f, 3.6f, 6.2f, 7.2f, p);
                c.drawLine(4.4f, 5.4f, 8f, 5.4f, p);
                c.drawLine(19.8f, 13f, 19.8f, 16.4f, p);
                c.drawLine(18.1f, 14.7f, 21.5f, 14.7f, p);
                break;
            case GIFT:   // a box with a lid, a ribbon and a bow
                r.set(3.6f, 9f, 20.4f, 12.6f);
                c.drawRoundRect(r, 1.4f, 1.4f, p);
                a.reset();
                a.moveTo(5.2f, 12.6f);
                a.lineTo(5.2f, 19.6f);
                a.lineTo(18.8f, 19.6f);
                a.lineTo(18.8f, 12.6f);
                c.drawPath(a, p);
                c.drawLine(12, 9f, 12, 19.6f, p);
                a.reset();
                a.moveTo(12, 9f);
                a.cubicTo(9.2f, 9f, 7.6f, 7.2f, 8.4f, 5.6f);
                a.cubicTo(9.4f, 4f, 12, 5.8f, 12, 9f);
                a.cubicTo(12, 5.8f, 14.6f, 4f, 15.6f, 5.6f);
                a.cubicTo(16.4f, 7.2f, 14.8f, 9f, 12, 9f);
                c.drawPath(a, p);
                break;
            case COFFEE:
                stroke(1.8f);
                a.reset();
                a.moveTo(5, 9);
                a.lineTo(16, 9);
                a.lineTo(16, 14);
                a.cubicTo(16, 16.8f, 13.8f, 19, 11, 19);
                a.lineTo(10, 19);
                a.cubicTo(7.2f, 19, 5, 16.8f, 5, 14);
                a.close();
                a.moveTo(16, 10);
                a.lineTo(18, 10);
                a.cubicTo(21.3f, 10, 21.3f, 15, 18, 15);
                a.lineTo(16, 15);
                a.moveTo(8, 3.2f);
                a.lineTo(8, 5.2f);
                a.moveTo(12, 3.2f);
                a.lineTo(12, 5.2f);
                c.drawPath(a, p);
                break;
            case SWAP:
                stroke(1.8f);
                a.reset();
                a.moveTo(5, 8);
                a.lineTo(18.5f, 8);
                a.lineTo(15.5f, 5);
                a.moveTo(19, 16);
                a.lineTo(5.5f, 16);
                a.lineTo(8.5f, 19);
                c.drawPath(a, p);
                break;
            case MORE:
                fill();
                c.drawCircle(12, 5.5f, 1.7f, p);
                c.drawCircle(12, 12, 1.7f, p);
                c.drawCircle(12, 18.5f, 1.7f, p);
                break;
            case EDIT:
                stroke(1.8f);
                a.reset();
                a.moveTo(4, 20);
                a.lineTo(8, 20);
                a.lineTo(19, 9);
                a.cubicTo(21.4f, 6.2f, 17.8f, 2.6f, 15, 5);
                a.lineTo(4, 16);
                a.close();
                c.drawPath(a, p);
                break;
            case PLUS:
                stroke(2f);
                c.drawLine(12, 5, 12, 19, p);
                c.drawLine(5, 12, 19, 12, p);
                break;
            case SEND:
                stroke(1.8f);
                a.reset();
                a.moveTo(5, 12);
                a.lineTo(19, 12);
                a.moveTo(13, 6);
                a.lineTo(19, 12);
                a.lineTo(13, 18);
                c.drawPath(a, p);
                break;
            case BACK:
                stroke(2f);
                a.reset();
                a.moveTo(19.5f, 12);
                a.lineTo(4.5f, 12);
                a.moveTo(11f, 5.5f);
                a.lineTo(4.5f, 12);
                a.lineTo(11f, 18.5f);
                c.drawPath(a, p);
                break;
            case CHEVRON:
                stroke(2.2f);
                a.reset();
                a.moveTo(9.5f, 6);
                a.lineTo(15.5f, 12);
                a.lineTo(9.5f, 18);
                c.drawPath(a, p);
                break;
            default:
                break;
        }
    }
}
