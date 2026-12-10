package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Shares the saved days as one CSV file (a table a spreadsheet opens); the sheet is made by {@link ReportsStats#csv}. Part of Pro. */
final class CsvActions {
    private CsvActions() {
    }

    /** Makes the file in the app's share folder and opens the share sheet (Drive, mail, chat). */
    static void share(final Activity a, final List<DayReport> days) {
        if (days == null || days.isEmpty()) {
            Lang.toast(a, "No saved days to export yet", Toast.LENGTH_LONG).show();
            return;
        }
        new Thread(() -> {
            try {
                File dir = new File(a.getCacheDir(), "shared");
                if (!dir.exists() && !dir.mkdirs()) throw new IOException("no folder");
                final String name = ReportsStats.csvName(days);
                File f = new File(dir, name);
                try (FileOutputStream os = new FileOutputStream(f)) {
                    os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});   // a byte order mark, so a spreadsheet reads the text as UTF-8
                    os.write(ReportsStats.csv(days, Store.zone()).getBytes(StandardCharsets.UTF_8));
                }
                final Uri uri = Uri.parse("content://" + ReportProvider.AUTHORITY + "/" + Uri.encode(name));
                a.runOnUiThread(() -> {
                    try {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/csv");
                        send.putExtra(Intent.EXTRA_STREAM, uri);
                        send.putExtra(Intent.EXTRA_SUBJECT, "Dinacharya reports");
                        send.setClipData(ClipData.newRawUri("", uri));
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        a.startActivity(Intent.createChooser(send, "Share reports"));
                    } catch (RuntimeException e) {
                        Lang.toast(a, "Could not share the file", Toast.LENGTH_LONG).show();
                    }
                });
            } catch (IOException | RuntimeException e) {
                final String m = "Could not make the CSV: " + e.getMessage();
                a.runOnUiThread(() -> Lang.toast(a, m, Toast.LENGTH_LONG).show());
            }
        }, "csv-share").start();
    }
}
