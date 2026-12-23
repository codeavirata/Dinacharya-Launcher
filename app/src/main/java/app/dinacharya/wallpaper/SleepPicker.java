package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * The choice of the sleep screen in Settings: the four screens side by side, each shown as it will look (drawn with the same code as the
 * wallpaper, from a made-up day), the chosen one ringed, and a lock on the ones that need Pro. Choosing saves at once; the wallpaper
 * follows by itself.
 */
final class SleepPicker {
    /** The size the previews are drawn at; they are shown smaller. */
    private static final int TW = 360, TH = 780;

    private final MainActivity a;
    private final LinearLayout grid;
    private final Bitmap[] thumbs = new Bitmap[4];

    SleepPicker(MainActivity host, LinearLayout body) {
        a = host;
        body.addView(Ui.label(a, "From bedtime until your wake-up alarm, the wallpaper shows how your day went: the score, your slots, the apps you used most, "
                + "social media and calls. Tap the home screen then to open the full report.", 13, Ui.MUTED, false), Ui.wide(a, 8));
        grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        body.addView(grid, Ui.wide(a, 14));
        body.addView(Ui.label(a, "The previews show a sample day, not yours. Dusk hills and Aurora are part of Pro. Off keeps your day wallpaper on the wallpaper at night.",
                12, Ui.MUTED, false), Ui.wide(a, 10));
        fill();
        load();
    }

    private GradientDrawable ring(boolean selected) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0);
        g.setCornerRadius(a.dp(14));
        g.setStroke(a.dp(selected ? 2.5f : 1f), selected ? Ui.TEAL_DARK : Ui.LINE);
        return g;
    }

    private void fill() {
        grid.removeAllViews();
        int current = SleepScreen.effective(a);
        LinearLayout row = null;
        for (int i = 0; i < 4; i++) {
            if (i % 2 == 0) {   // two tiles to a line, so each preview is large enough to read
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row, Ui.wide(a, i == 0 ? 0 : 10));
            }
            final int id = i;
            boolean selected = current == id;
            boolean locked = !selected && !SleepScreen.allowed(a, id);
            LinearLayout tile = new LinearLayout(a);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(8));
            tile.setBackground(ring(selected));

            ImageView img = new ImageView(a);
            img.setAdjustViewBounds(true);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setImageBitmap(thumbs[i] != null ? thumbs[i] : Bitmap.createBitmap(TW / 10, TH / 10, Bitmap.Config.ARGB_8888));
            img.setClipToOutline(true);
            img.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), a.dp(10));
                }
            });
            tile.addView(img, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            tile.addView(Ui.tileName(a, SleepReport.NAMES[i], selected, locked, 13), Ui.wrap(a, 6));
            tile.setContentDescription(SleepReport.NAMES[i] + (selected ? ", selected" : locked ? ", needs Pro" : ""));
            tile.setOnClickListener(v -> pick(id));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 1) lp.leftMargin = a.dp(10);
            row.addView(tile, lp);
        }
    }

    private void pick(int id) {
        if (SleepScreen.effective(a) == id) return;
        if (!SleepScreen.allowed(a, id)) {
            int item = DayPass.lookItem(SleepReport.palette(id));
            if (!a.requirePro(item, "The " + SleepReport.NAMES[id] + " sleep screen", () -> choose(id))) return;
        }
        choose(id);
    }

    private void choose(int id) {
        SleepScreen.save(a, id);
        fill();
    }

    /** Draws the previews in the background (a few moments), then shows them. */
    private void load() {
        final Context app = a.getApplicationContext();
        new Thread(() -> {
            try {
                Routine r = Store.load(app);
                Bitmap[] out = new Bitmap[4];
                for (int i = 0; i < 4; i++) out[i] = render(app, i, r);
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    System.arraycopy(out, 0, thumbs, 0, 4);
                    fill();
                });
            } catch (RuntimeException | OutOfMemoryError e) {
                CrashLog.note(app, "sleep previews", e);
            }
        }, "sleep-previews").start();
    }

    /** One preview: the wallpaper as it will look at night with that choice, from a made-up day. */
    private static Bitmap render(Context c, int choice, Routine r) {
        Bitmap b = Bitmap.createBitmap(TW, TH, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        ZoneId zone = Store.zone();
        if (choice == SleepReport.OFF) {
            PosterRenderer poster = new PosterRenderer();
            int design = LookStore.design(c);   // Off keeps the day on the home screen, in the theme in use
            poster.setLook(design, LookStore.dark(c), LookStore.head(design));
            poster.drawLive(cv, TW, TH, r, Store.overrides(c, r), System.currentTimeMillis(), zone, true, null, Store.posterExtras(c, r));
            return b;
        }
        ZonedDateTime morning = ZonedDateTime.now(zone).toLocalDate().atTime(6, 0).atZone(zone);
        long start = morning.toInstant().toEpochMilli();
        long minute = 60000L;
        String day = morning.toLocalDate().toString();
        SleepScreen.Window w = new SleepScreen.Window(choice, start + 1002 * minute, start + 24 * 60 * minute, day, true, r.fmt24, true);
        SleepArt art = new SleepArt();
        try {
            art.draw(cv, TW, TH, w, SleepReport.sample(day, start), zone, start + 1018 * minute, false);
        } finally {
            art.release();
        }
        return b;
    }
}
