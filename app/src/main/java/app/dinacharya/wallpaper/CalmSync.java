package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/**
 * Fetches the list of calm wallpapers and the pictures from the developer's site. Only the pinned folder ({@link CalmCatalog#ROOT}) is
 * ever asked, over https, with no redirects; a picture is kept only when it is the size and the sha-256 the list promised and it opens
 * as a picture. Nothing about the person is sent: it is a plain GET, and it only happens when the wallpaper screen is open.
 */
final class CalmSync {
    interface Done {
        void run(boolean ok);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean busy;

    private CalmSync() {
    }

    /** Fetches the list again (at most once an hour unless {@code force}). {@code done} runs on the main thread. */
    static void refreshList(final Context ctx, boolean force, final Done done) {
        final Context c = ctx.getApplicationContext();
        if (!force && CalmStore.listAge(c) < 3600_000L && !CalmStore.listed(c).isEmpty()) {
            if (done != null) done.run(true);
            return;
        }
        new Thread(() -> {
            boolean ok = false;
            try {
                byte[] body = get(CalmCatalog.MANIFEST_URL, CalmCatalog.MAX_MANIFEST_CHARS * 4);
                String text = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                List<CalmCatalog.Entry> entries = CalmCatalog.parse(text);
                if (!entries.isEmpty()) {
                    CalmStore.saveList(c, text, entries);
                    ok = true;
                }
            } catch (IOException | RuntimeException e) {
                // no network, or the site said no: the drawn wallpapers (and any picture already kept) stay
            }
            final boolean result = ok;
            if (done != null) MAIN.post(() -> done.run(result));
        }, "calm-list").start();
    }

    /** Fetches one picture. {@code done} runs on the main thread with whether it is now on the phone. */
    static void fetch(final Context ctx, final CalmCatalog.Entry e, final Done done) {
        final Context c = ctx.getApplicationContext();
        if (CalmStore.has(c, e)) {
            if (done != null) done.run(true);
            return;
        }
        if (busy) {
            if (done != null) done.run(false);
            return;
        }
        busy = true;
        new Thread(() -> {
            boolean ok = false;
            File tmp = new File(CalmStore.dir(c), e.id + ".part");
            try {
                byte[] data = get(e.url(), e.bytes + 1);   // one more than promised: a longer answer is caught by its size
                if (CalmCatalog.matches(e, data.length, sha256(data)) && opens(data)) {
                    try (FileOutputStream out = new FileOutputStream(tmp)) {
                        out.write(data);
                    }
                    File dest = CalmStore.file(c, e);
                    if (tmp.renameTo(dest)) ok = true;
                }
            } catch (IOException | RuntimeException | NoSuchAlgorithmException ex) {
                // not kept
            } finally {
                if (tmp.exists()) tmp.delete();
                busy = false;
            }
            final boolean result = ok;
            if (done != null) MAIN.post(() -> done.run(result));
        }, "calm-picture").start();
    }

    /** A plain GET of an address in the pinned folder; refuses anything longer than {@code max} bytes. */
    private static byte[] get(String url, int max) throws IOException {
        if (!CalmCatalog.pinned(url)) throw new IOException("not the pinned folder");
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setRequestMethod("GET");
            c.setConnectTimeout(8000);
            c.setReadTimeout(15000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (c.getResponseCode() != 200) throw new IOException("status " + c.getResponseCode());
            long declared = c.getContentLengthLong();
            if (declared > max) throw new IOException("too long");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > max) throw new IOException("too long");
                }
            }
            return bo.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    private static String sha256(byte[] data) throws NoSuchAlgorithmException {
        StringBuilder sb = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    /** True when the bytes open as a picture of a sensible size. */
    private static boolean opens(byte[] data) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        return o.outWidth >= 100 && o.outHeight >= 100 && o.outWidth <= 6000 && o.outHeight <= 8000;
    }
}
