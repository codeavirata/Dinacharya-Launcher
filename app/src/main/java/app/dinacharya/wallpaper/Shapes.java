package app.dinacharya.wallpaper;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.SparseArray;

/**
 * The line icons of the approved pictures, on a 24 by 24 grid with a line of 1.8. Each is a few pieces: P a path (in the letters of an SVG path),
 * R a rounded rectangle (x, y, width, height, corner), C a circle and F a filled dot (middle and radius).
 */
final class Shapes {
    private static final SparseArray<String> SHAPES = new SparseArray<>();
    private static final SparseArray<Path[]> MADE = new SparseArray<>();

    static {
        SHAPES.put(Glyph.HOME, "PM4 11 12 4l8 7|PM6 10v9.5h4v-5h4v5h4V10");
        SHAPES.put(Glyph.ROUTINE, "R4 5 16 15 3|PM4 10h16M9 3v4M15 3v4");
        SHAPES.put(Glyph.CHART, "PM6 20v-8M12 20V5M18 20v-5");
        SHAPES.put(Glyph.CLOUD, "PM7 18h10.5a4 4 0 0 0 .6-7.96A6 6 0 0 0 6.5 10.2 4 4 0 0 0 7 18z");
        SHAPES.put(Glyph.GEAR, "PM12.2 2h-.4a2 2 0 0 0-2 2v.2a2 2 0 0 1-1 1.7l-.4.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.7.73l-.2.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.2.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.4a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.2-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.2-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z|C12 12 3");
        SHAPES.put(Glyph.PALETTE, "PM12 3a9 9 0 1 0 0 18c1.5 0 2-1 1.5-2-.6-1.2.2-2.5 1.6-2.5H17a4 4 0 0 0 4-4C21 6.6 17 3 12 3z|C7.5 11 1|C10.5 7.5 1|C15 8 1");
        SHAPES.put(Glyph.BELL, "PM6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15z|PM10 20.5a2 2 0 0 0 4 0");
        SHAPES.put(Glyph.VIBRATE, "R8 4 8 16 2|PM5 8v8M2.5 10v4M19 8v8M21.5 10v4");
        SHAPES.put(Glyph.MUTE, "PM4 9.5v5h3.5L12 18.5v-13L7.5 9.5zM16 9.5l5 5M21 9.5l-5 5");
        SHAPES.put(Glyph.BELL_OFF, "PM6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15z|PM10 20.5a2 2 0 0 0 4 0M4 4l16 16");
        SHAPES.put(Glyph.TRASH, "PM4.5 7h15M9.5 7V4.5h5V7M6.5 7l.8 12.5h9.4L17.5 7M10.2 10.5v5.5M13.8 10.5v5.5");
        SHAPES.put(Glyph.FLAG, "PM6 21V4M6 4.5h11.5l-2.5 4 2.5 4H6");
        SHAPES.put(Glyph.EXIT, "PM14 4H6v16h8M10.5 12H20M16.5 8.5 20 12l-3.5 3.5");
        SHAPES.put(Glyph.LAMP, "PM7 11.5 9.2 4h5.6l2.2 7.5z|PM12 11.5V19M8.5 19.5h7");
        SHAPES.put(Glyph.CUP, "PM5 9h11v5a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5zM16 10h2a2.5 2.5 0 0 1 0 5h-2M8 3v2M12 3v2");
        SHAPES.put(Glyph.EYE, "PM3 12s3.5-6.5 9-6.5S21 12 21 12s-3.5 6.5-9 6.5S3 12 3 12z|C12 12 2.5");
        SHAPES.put(Glyph.BEFORE, "PM14.5 6l-6 6 6 6");
        SHAPES.put(Glyph.AFTER, "PM9.5 6l6 6-6 6");
        SHAPES.put(Glyph.GO, "SM8 5.5v13l11-6.5z");
        SHAPES.put(Glyph.HOLD, "SM7 5h3.5v14H7z|SM13.5 5H17v14h-3.5z");
        SHAPES.put(Glyph.UNLOCK, "R5 11 14 9 2.5|PM8 11V7.5a4 4 0 0 1 7.7-1.5");
        SHAPES.put(Glyph.CANDLE, "R8.5 11 7 9.5 1|PM12 11V9|PM12 2.5c1.6 1.8 2.4 2.9 2.4 4.1a2.4 2.4 0 0 1-4.8 0c0-1.2.8-2.3 2.4-4.1z|PM5 20.5h14");
        SHAPES.put(Glyph.SHIELD, "PM12 3 5 6v5c0 4.5 3 8 7 10 4-2 7-5.5 7-10V6z");
        SHAPES.put(Glyph.INFO, "C12 12 8.5|PM12 11v5M12 8v.01");
        SHAPES.put(Glyph.PERSON, "C12 8.5 3.5|PM5 20c0-4 3-6 7-6s7 2 7 6");
        SHAPES.put(Glyph.MAN, "C12 8.8 3.6|PM8.6 7.4c1.5.3 3.2-.2 4.2-1.3.5.9 1.4 1.4 2.6 1.4|PM5 20c0-4 3-6 7-6s7 2 7 6|PM10.2 14.2 12 16.6l1.8-2.4");
        SHAPES.put(Glyph.WOMAN, "C12 9 3.1|PM7.8 14.6c-.9-2.4-.7-4.6-.4-6.3C7.9 5.3 9.7 3.7 12 3.7s4.1 1.6 4.6 4.6c.3 1.7.5 3.9-.4 6.3|PM5 20.3c.2-3.6 3-5.3 7-5.3s6.8 1.7 7 5.3");
        SHAPES.put(Glyph.TARGET, "C12 12 8.5|C12 12 4.5|F12 12 1");
        SHAPES.put(Glyph.GLOBE, "C12 12 8.5|PM3.5 12h17M12 3.5c2.5 2.5 3.5 5.5 3.5 8.5s-1 6-3.5 8.5c-2.5-2.5-3.5-5.5-3.5-8.5s1-6 3.5-8.5z");
        SHAPES.put(Glyph.STAR, "Pm12 3.5 2.6 5.3 5.9.8-4.3 4.1 1 5.8L12 16.8 6.8 19.5l1-5.8-4.3-4.1 5.9-.8z");
        SHAPES.put(Glyph.MAIL, "R3.5 5.5 17 13 2.5|Pm4 8 8 5.5L20 8");
        SHAPES.put(Glyph.LOCK, "R5 11 14 9 2.5|PM8 11V8a4 4 0 0 1 8 0v3");
        SHAPES.put(Glyph.SUNRISE, "PM3 18h18M6 18a6 6 0 0 1 12 0M12 5v3M5 9l2 2M19 9l-2 2");
        SHAPES.put(Glyph.CALENDAR, "R4 5 16 15 3|PM4 10h16M9 3v4M15 3v4");
        SHAPES.put(Glyph.HOURGLASS, "PM7 3h10M7 21h10M8 3c0 5 4 6 4 9s-4 4-4 9M16 3c0 5-4 6-4 9s4 4 4 9");
        SHAPES.put(Glyph.BOOK, "PM5 19.5V5a2 2 0 0 1 2-2h12v15H7a2 2 0 0 0-2 2zM7 18h12");
        SHAPES.put(Glyph.TIMER, "C12 13 7.5|PM12 9v4l2.5 1.5M9.5 3h5");
        SHAPES.put(Glyph.CHECK, "Pm5 12.5 4.5 4.5L19 7.5");
        SHAPES.put(Glyph.PLAY, "PM8 5.5v13l11-6.5z");
        SHAPES.put(Glyph.MOON, "PM20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z");
        SHAPES.put(Glyph.SEARCH, "C11 11 6.5|Pm16 16 4.5 4.5");
        SHAPES.put(Glyph.UPLOAD, "PM19 12a7 7 0 0 1-12.5 4.3M5 12a7 7 0 0 1 12.5-4.3M18 4v4h-4M6 20v-4h4");
        SHAPES.put(Glyph.SPARK, "PM12 3c.6 4.7 3.3 7.4 8 8-4.7.6-7.4 3.3-8 8-.6-4.7-3.3-7.4-8-8 4.7-.6 7.4-3.3 8-8z");
        SHAPES.put(Glyph.ALARM, "C12 13 7|PM12 9.5V13l2.5 1.5M5 4 3 6M19 4l2 2");
        SHAPES.put(Glyph.PAUSE, "R7 5 3.5 14 1|R13.5 5 3.5 14 1");
        SHAPES.put(Glyph.LIST, "PM9 7h11M9 12h11M9 17h11|F5 7 1|F5 12 1|F5 17 1");
        SHAPES.put(Glyph.FLAME, "PM12 3c1 4 5 5.5 5 10a5 5 0 0 1-10 0c0-2 1-3 2-4 0 1.5 1 2 1.5 2C10 8 11 5.5 12 3z");
        SHAPES.put(Glyph.GRID, "R4 4 7 7 1.5|R13 4 7 7 1.5|R4 13 7 7 1.5|R13 13 7 7 1.5");
        SHAPES.put(Glyph.GIFT, "R4 9 16 4 1|PM5 13v7h14v-7M12 9v11M12 9c-2-.2-4-1-4-3a2 2 0 0 1 4 0zM12 9c2-.2 4-1 4-3a2 2 0 0 0-4 0z");
        SHAPES.put(Glyph.BACK, "PM19 12H5M11 6l-6 6 6 6");
        SHAPES.put(Glyph.COFFEE, "PM5 9h11v5a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5zM16 10h2a2.5 2.5 0 0 1 0 5h-2M8 3v2M12 3v2");
        SHAPES.put(Glyph.SWAP, "PM5 8h13l-3-3M19 16H6l3 3");
        SHAPES.put(Glyph.MORE, "F12 5.5 1.3|F12 12 1.3|F12 18.5 1.3");
        SHAPES.put(Glyph.EDIT, "PM4 20h4L19 9a2.8 2.8 0 0 0-4-4L4 16z");
        SHAPES.put(Glyph.PLUS, "PM12 5v14M5 12h14");
        SHAPES.put(Glyph.SEND, "PM5 12h14M13 6l6 6-6 6");
        SHAPES.put(Glyph.SUN, "C12 12 4|PM12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4");
        SHAPES.put(Glyph.ROWS, "R4 5 16 5 1.5|R4 14 16 5 1.5");
        SHAPES.put(Glyph.SHARE, "C6 12 2.5|C18 6 2.5|C18 18 2.5|Pm8.2 10.8 7.6-3.6M8.2 13.2l7.6 3.6");
        SHAPES.put(Glyph.CLOCK, "C12 12 8.5|PM12 7.5V12l3 2");
        SHAPES.put(Glyph.DOWNLOAD, "PM12 4v11M7 11l5 5 5-5M5 20h14");
        SHAPES.put(Glyph.QR, "R4 4 6 6 1|R14 4 6 6 1|R4 14 6 6 1|PM14 14h2v2h-2zM18 14h2M14 18h2M18 18h2v2");
        SHAPES.put(Glyph.WALL, "R4 5 16 14 2.5|C9 10 1.5|Pm5 17 5-4.5 3 3 2.5-2.5L19 17");
        SHAPES.put(Glyph.PHONE, "R7 3 10 18 2.5|PM11 18h2");
        SHAPES.put(Glyph.EYE_OFF, "PM3 12s3.5-6.5 9-6.5S21 12 21 12s-3.5 6.5-9 6.5S3 12 3 12z|C12 12 2.5|PM4 4l16 16");
        SHAPES.put(Glyph.CHECK_ROUND, "C12 12 8.5|Pm8.5 12.3 2.4 2.4 4.6-4.9");
        SHAPES.put(Glyph.SWIPE_UP, "PM12 20V8M7 12l5-5 5 5M6 4h12");
        SHAPES.put(Glyph.LAYERS, "Pm12 4 9 5-9 5-9-5z|Pm3 14 9 5 9-5");
        SHAPES.put(Glyph.CALL, "PM5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a1 1 0 0 1-1 1A15 15 0 0 1 4 5a1 1 0 0 1 1-1z");
        SHAPES.put(Glyph.CLIP, "R6 5 12 16 2.5|PM9.5 5V4a1 1 0 0 1 1-1h3a1 1 0 0 1 1 1v1");
    }

    private Shapes() {
    }

    /** Draws the icon if it is one of these; false when it is not. {@code p} has the colour. */
    static boolean draw(Canvas c, int type, Paint p) {
        Path[] made;
        synchronized (MADE) {
            made = MADE.get(type);
            if (made == null) {
                String s = SHAPES.get(type);
                if (s == null) return false;
                made = new Path[]{new Path(), new Path()};
                for (String piece : s.split("\\|")) add(piece, made[0], made[1]);
                MADE.put(type, made);
            }
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(made[0], p);
        p.setStyle(Paint.Style.FILL_AND_STROKE);
        p.setStrokeWidth(0.8f);
        c.drawPath(made[1], p);
        return true;
    }

    private static void add(String piece, Path lines, Path dots) {
        Reader r = new Reader(piece.substring(1));
        switch (piece.charAt(0)) {
            case 'R': {
                float x = r.next(), y = r.next(), w = r.next(), h = r.next(), k = r.next();
                lines.addRoundRect(x, y, x + w, y + h, k, k, Path.Direction.CW);
                break;
            }
            case 'C':
                lines.addCircle(r.next(), r.next(), r.next(), Path.Direction.CW);
                break;
            case 'F':
                dots.addCircle(r.next(), r.next(), r.next(), Path.Direction.CW);
                break;
            case 'S':   // a solid shape
                path(r, dots);
                break;
            default:
                path(r, lines);
                break;
        }
    }

    /** Reads numbers one after another; in a path a minus or a second point also begins a new one. */
    private static final class Reader {
        final String s;
        int at;

        Reader(String s) {
            this.s = s;
        }

        void skip() {
            while (at < s.length() && (s.charAt(at) == ' ' || s.charAt(at) == ',')) at++;
        }

        boolean number() {
            skip();
            return at < s.length() && "-.0123456789".indexOf(s.charAt(at)) >= 0;
        }

        float next() {
            skip();
            int from = at;
            boolean point = false;
            if (at < s.length() && s.charAt(at) == '-') at++;
            while (at < s.length()) {
                char ch = s.charAt(at);
                if (ch == '.' && !point) point = true;
                else if (ch < '0' || ch > '9') break;
                at++;
            }
            return Float.parseFloat(s.substring(from, at));
        }
    }

    private static void path(Reader r, Path out) {
        float x = 0, y = 0, sx = 0, sy = 0, px = 0, py = 0;   // where it is, where the piece began, and the last control point of a curve
        boolean curved = false;
        char cmd = 'M';
        while (true) {
            r.skip();
            if (r.at >= r.s.length()) return;
            if (!r.number()) cmd = r.s.charAt(r.at++);
            boolean rel = Character.isLowerCase(cmd);
            float ox = rel ? x : 0, oy = rel ? y : 0;
            boolean was = curved;
            curved = false;
            switch (Character.toUpperCase(cmd)) {
                case 'M':
                    x = ox + r.next();
                    y = oy + r.next();
                    out.moveTo(x, y);
                    sx = x;
                    sy = y;
                    cmd = rel ? 'l' : 'L';
                    break;
                case 'L':
                    x = ox + r.next();
                    y = oy + r.next();
                    out.lineTo(x, y);
                    break;
                case 'H':
                    x = ox + r.next();
                    out.lineTo(x, y);
                    break;
                case 'V':
                    y = oy + r.next();
                    out.lineTo(x, y);
                    break;
                case 'C': {
                    float a = ox + r.next(), b = oy + r.next(), c = ox + r.next(), d = oy + r.next();
                    x = ox + r.next();
                    y = oy + r.next();
                    out.cubicTo(a, b, c, d, x, y);
                    px = c;
                    py = d;
                    curved = true;
                    break;
                }
                case 'S': {   // a curve that goes on smoothly from the one before
                    float a = was ? 2 * x - px : x, b = was ? 2 * y - py : y, c = ox + r.next(), d = oy + r.next();
                    x = ox + r.next();
                    y = oy + r.next();
                    out.cubicTo(a, b, c, d, x, y);
                    px = c;
                    py = d;
                    curved = true;
                    break;
                }
                case 'A': {
                    float rx = r.next(), ry = r.next();
                    r.next();
                    boolean large = r.next() != 0, sweep = r.next() != 0;
                    float ex = ox + r.next(), ey = oy + r.next();
                    arc(out, x, y, ex, ey, rx, ry, large, sweep);
                    x = ex;
                    y = ey;
                    break;
                }
                case 'Z':
                    out.close();
                    x = sx;
                    y = sy;
                    break;
                default:
                    return;
            }
        }
    }

    /** A piece of an ellipse from one point to another, as SVG gives it (its ends, its radii, and which of the four ways round). */
    private static void arc(Path out, float x0, float y0, float x1, float y1, float rx, float ry, boolean large, boolean sweep) {
        double dx = (x0 - x1) / 2.0, dy = (y0 - y1) / 2.0;
        double over = dx * dx / (rx * rx) + dy * dy / (ry * ry);
        if (over > 1) {
            rx *= (float) Math.sqrt(over);
            ry *= (float) Math.sqrt(over);
        }
        double n = (double) rx * rx * ry * ry - rx * rx * dy * dy - ry * ry * dx * dx, m = rx * rx * dy * dy + ry * ry * dx * dx;
        double k = m == 0 ? 0 : Math.sqrt(Math.max(0, n / m)) * (large == sweep ? -1 : 1);
        double cx = k * rx * dy / ry, cy = -k * ry * dx / rx;
        double mx = cx + (x0 + x1) / 2.0, my = cy + (y0 + y1) / 2.0;
        double a = Math.toDegrees(Math.atan2((dy - cy) / ry, (dx - cx) / rx)), b = Math.toDegrees(Math.atan2((-dy - cy) / ry, (-dx - cx) / rx));
        double turn = b - a;
        if (sweep && turn < 0) turn += 360;
        if (!sweep && turn > 0) turn -= 360;
        out.arcTo((float) (mx - rx), (float) (my - ry), (float) (mx + rx), (float) (my + ry), (float) a, (float) turn, false);
    }
}
