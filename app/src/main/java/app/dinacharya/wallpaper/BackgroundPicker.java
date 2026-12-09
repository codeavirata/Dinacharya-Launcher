package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.res.Configuration;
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
import android.widget.TextView;

/**
 * The choice of the background behind the schedule, in Settings under "Home screen look": Simple, Day sky and Scenic side by side, each
 * shown as it looks now with the person's own day, colours and Light or Night setting (drawn with the same code as the wallpaper), the
 * chosen one ringed, and a lock on the ones that need Pro. Choosing saves at once and the wallpaper follows by itself. See {@link DayBackground}.
 */
final class BackgroundPicker {
    /** The size the previews are drawn at; they are shown smaller. */
    private static final int TW = 360, TH = 780;

    private final MainActivity a;
    private final LinearLayout row;
    private final TextView blurb;
    private final Bitmap[] thumbs = new Bitmap[DaySky.COUNT];
    /** Counts the times the previews were asked for, so that a slow, older drawing never replaces a newer one. */
    private int generation;

    BackgroundPicker(MainActivity host, LinearLayout body) {
        a = host;
        body.addView(Ui.label(a, "Choose what sits behind your schedule. Fluid Horizon is the default: a twilight with a 24-hour line down the edge. Simple is "
                + "the plain, flat look. Day sky and Scenic are live backgrounds: the sun crosses the sky through your day, and they use your colours.",
                13, Ui.MUTED, false), Ui.wide(a, 8));
        row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(row, Ui.wide(a, 14));
        blurb = Ui.label(a, "", 13, Ui.INK, false);
        body.addView(blurb, Ui.wide(a, 10));
        body.addView(Ui.label(a, "Day sky and Scenic are part of Pro. Night changes only the schedule; the sky stays as it is by day.",
                12, Ui.MUTED, false), Ui.wide(a, 6));
        fill();
        reload();
    }

    private GradientDrawable ring(boolean selected) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0);
        g.setCornerRadius(a.dp(14));
        g.setStroke(a.dp(selected ? (Ui.fluid ? 2f : 2.5f) : 1f), selected ? Ui.TEAL_DARK : Ui.LINE);
        return g;
    }

    private void fill() {
        row.removeAllViews();
        int current = DayBackground.effective(a);
        for (int i = 0; i < DaySky.COUNT; i++) {
            final int style = DaySky.ORDER[i];
            boolean selected = current == style;
            boolean locked = !selected && !DayBackground.allowed(a, style);
            LinearLayout tile = new LinearLayout(a);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(8));
            tile.setBackground(ring(selected));

            ImageView img = new ImageView(a);
            img.setAdjustViewBounds(true);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setImageBitmap(thumbs[style] != null ? thumbs[style] : Bitmap.createBitmap(TW / 10, TH / 10, Bitmap.Config.ARGB_8888));
            img.setClipToOutline(true);
            img.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), a.dp(10));
                }
            });
            if (Ui.fluid && selected) {   // a teal tick on the corner of the one in use
                android.widget.FrameLayout holder = new android.widget.FrameLayout(a);
                holder.addView(img, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                Glyph tick = new Glyph(a, Glyph.CHECK, 0xFFFFFFFF);
                tick.setBackground(Ui.box(a, Ui.TEAL_DARK, 0, 11));
                tick.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(4));
                android.widget.FrameLayout.LayoutParams tl = new android.widget.FrameLayout.LayoutParams(a.dp(22), a.dp(22));
                tl.gravity = Gravity.TOP | Gravity.END;
                tl.topMargin = a.dp(5);
                tl.rightMargin = a.dp(5);
                holder.addView(tick, tl);
                tile.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            } else {
                tile.addView(img, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            tile.addView(Ui.tileName(a, DaySky.NAMES[style], selected, locked, 12), Ui.wrap(a, 6));
            tile.setContentDescription(DaySky.NAMES[style] + " background" + (selected ? ", selected" : locked ? ", needs Pro" : ""));
            tile.setOnClickListener(v -> pick(style));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = a.dp(8);
            row.addView(tile, lp);
        }
        blurb.setText(Lang.tr(DaySky.BLURBS[current]));
    }

    private void pick(int style) {
        if (DayBackground.effective(a) == style) return;
        if (!DayBackground.allowed(a, style)) {
            if (!a.requirePro(DaySky.item(style), "The " + DaySky.NAMES[style] + " background", () -> choose(style))) return;
        }
        choose(style);
    }

    private void choose(int style) {
        DayBackground.save(a, style);
        fill();
        a.previewChanged();   // the preview at the top of the page, and any other, show it now
    }

    /** Draws the previews again (the colours or the Light or Night setting changed). */
    void reload() {
        final int mine = ++generation;
        final Context app = a.getApplicationContext();
        new Thread(() -> {
            try {
                Routine r = Store.load(app);
                boolean systemNight = (app.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                Bitmap[] out = new Bitmap[DaySky.COUNT];
                for (int i = 0; i < out.length; i++) out[i] = render(app, i, r, systemNight);
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed() || mine != generation) return;
                    System.arraycopy(out, 0, thumbs, 0, out.length);
                    fill();
                });
            } catch (RuntimeException | OutOfMemoryError e) {
                CrashLog.note(app, "background previews", e);
            }
        }, "background-previews").start();
    }

    /** One preview: the poster on that background, as it looks right now with the person's own day. */
    private static Bitmap render(Context c, int style, Routine r, boolean systemNight) {
        Bitmap b = Bitmap.createBitmap(TW, TH, Bitmap.Config.ARGB_8888);
        PosterRenderer poster = new PosterRenderer();
        poster.setStyle(style);
        poster.setLayout(DayBackground.layout(c));
        poster.drawLive(new Canvas(b), TW, TH, r, Store.overrides(c, r), System.currentTimeMillis(), Store.zone(), systemNight, null,
                Store.posterExtras(c, r));
        return b;
    }
}
