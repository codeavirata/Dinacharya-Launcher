package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The week of a circle on paper, for its mentor: one line for each person, 24 on a page. Made on the phone. */
final class CirclePdf {
    private static final int W = 595, H = 842, SIDE = 40, ROWS = 24;

    private CirclePdf() {
    }

    static void share(final Activity a, final CircleClient.Open open, List<CircleClient.Person> people) {
        final List<CircleClient.Person> list = new ArrayList<>(people);
        list.sort((x, y) -> y.score - x.score);
        final String day = CircleStore.today(a);
        final String[] head = {Lang.tr("Name"), Lang.tr("Team"), Lang.tr("This week"), Lang.tr("Hours"), Lang.tr("Score"), Lang.tr("Change")};
        final String title = open.data.str("name"), under = Lang.tr("Week until") + " " + CircleKit.date(day, "d MMMM yyyy") + ", " + Lang.tr(CircleClient.members(list.size()));
        final String foot = Lang.tr("Made on your phone by Dinacharya Minimalist Launcher");
        new Thread(() -> {
            try {
                File dir = new File(a.getCacheDir(), "shared");
                if (!dir.exists() && !dir.mkdirs()) throw new IOException("no folder");
                final String name = "Circle-" + day + ".pdf";
                try (FileOutputStream os = new FileOutputStream(new File(dir, name))) {
                    write(os, open, list, title, under, head, foot);
                }
                final Uri uri = Uri.parse("content://" + ReportProvider.AUTHORITY + "/" + Uri.encode(name));
                a.runOnUiThread(() -> {
                    if (a.isFinishing()) return;
                    Intent send = new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    send.setClipData(ClipData.newRawUri("", uri));
                    a.startActivity(Intent.createChooser(send, Lang.tr("Share")));
                });
            } catch (IOException | RuntimeException e) {
                CrashLog.note(a, "circle pdf", e);
                a.runOnUiThread(() -> Lang.toast(a, "Could not make the PDF.", android.widget.Toast.LENGTH_LONG).show());
            }
        }, "circle-pdf").start();
    }

    private static void write(FileOutputStream os, CircleClient.Open open, List<CircleClient.Person> list, String title, String under, String[] head, String foot) throws IOException {
        PdfDocument doc = new PdfDocument();
        try {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF r = new RectF();
            float[] x = {SIDE, 215, 300, 430, 480, 525};
            int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
            for (int i = 0; i < pages; i++) {
                PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(W, H, i + 1).create());
                Canvas c = page.getCanvas();
                words(c, p, title, SIDE, 58, 20, 0xFF1A1C20, false);
                words(c, p, under, SIDE, 78, 10, 0xFF44474E, false);
                for (int k = 0; k < x.length; k++) words(c, p, head[k], x[k], 112, 9, 0xFF44474E, true);
                for (int k = 0; k < ROWS && i * ROWS + k < list.size(); k++) {
                    CircleClient.Person q = list.get(i * ROWS + k);
                    float y = 138 + k * 27;
                    p.setColor(0xFFECEEF6);
                    c.drawRect(SIDE, y - 18, W - SIDE, y - 17.4f, p);
                    words(c, p, cut(p, q.name, 165, 11), SIDE, y, 11, 0xFF1A1C20, true);
                    words(c, p, cut(p, open.teamName(q.team), 78, 10), x[1], y, 10, 0xFF44474E, false);
                    for (int d = 0; d < 7; d++) {
                        int s = d < q.week.length ? q.week[d] : -1;
                        float t = s < 0 ? 2 : Math.max(3, s * 0.16f);
                        p.setColor(s < 0 ? 0xFFDDE4F3 : s < 60 ? 0xFFE0A100 : 0xFF0B57D0);
                        r.set(x[2] + d * 15, y + 3 - t, x[2] + d * 15 + 10, y + 3);
                        c.drawRoundRect(r, 2, 2, p);
                    }
                    words(c, p, q.study < 0 ? "\u2013" : String.valueOf(CircleRules.hours(q.study)), x[3], y, 11, 0xFF1A1C20, false);
                    words(c, p, q.score < 0 ? "\u2013" : String.valueOf(q.score), x[4], y, 11, 0xFF1A1C20, true);
                    words(c, p, q.up == 0 ? "\u2013" : (q.up > 0 ? "+" : "") + q.up, x[5], y, 11, q.up < 0 ? 0xFF7A5300 : 0xFF1A1C20, false);
                }
                words(c, p, foot + "  " + (i + 1) + " / " + pages, SIDE, H - 28, 8, 0xFF74777F, false);
                doc.finishPage(page);
            }
            doc.writeTo(os);
        } finally {
            doc.close();
        }
    }

    private static String cut(Paint p, String s, float most, float size) {
        p.setTextSize(size);
        return android.text.TextUtils.ellipsize(s, new android.text.TextPaint(p), most, android.text.TextUtils.TruncateAt.END).toString();
    }

    private static void words(Canvas c, Paint p, String s, float x, float y, float size, int color, boolean bold) {
        p.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        p.setTextSize(size);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        c.drawText(s, x, y, p);
    }
}
