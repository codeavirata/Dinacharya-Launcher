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
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The choice of the background behind the schedule, in Settings under "Home screen look": Simple, the two Fluid Horizon looks (the timeline
 * and the sun arc), Day sky and Scenic in one row that slides sideways, each shown as it looks now with the person's own day, colours and
 * Light or Night setting (drawn with the same code as the wallpaper), the chosen one ringed, and a lock on the ones that need Pro. Choosing saves at once and the wallpaper follows by itself. See {@link DayBackground}.
 */
final class BackgroundPicker {
    /** The size the previews are drawn at; they are shown smaller. */
    private static final int TW = 360, TH = 780;

    private final MainActivity a;
    private final LinearLayout row;
    private final HorizontalScrollView scroller;
    private final TextView blurb;
    private final Bitmap[] thumbs = new Bitmap[DaySky.COUNT];
    /** Counts the times the previews were asked for, so that a slow, older drawing never replaces a newer one. */
    private int generation;
    /** The first time the row is drawn it is scrolled to the chosen look; after that it stays where the person left it. */
    private boolean scrolledToChosen;
    private View chosenTile;

    BackgroundPicker(MainActivity host, LinearLayout body) {
        a = host;
        if (!Ui.modern) {
            body.addView(Ui.label(a, "Choose what sits behind your schedule. Fluid Horizon is the default: a twilight with a 24-hour line down the edge. Timeline is "
                    + "the plain, flat look. Day sky and Scenic are live backgrounds: the sun crosses the sky through your day, and they use your colours.",
                    13, Ui.MUTED, false), Ui.wide(a, 8));
        }
        // the looks sit in one row that slides sideways: five do not fit side by side at a size that can be read
        scroller = new HorizontalScrollView(a);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroller.setClipToPadding(false);
        row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        scroller.addView(row, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // the page may be built while this part is hidden (another tab): the chosen look is brought into view when it is first laid out
        scroller.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (!scrolledToChosen) scrollToChosen();
        });
        if (Ui.modern) {   // the row runs from one edge of the screen to the other, and the first look starts in line with the page
            int edge = a.dp(PAGE_EDGE_DP);
            scroller.setPadding(edge, 0, edge, 0);
            LinearLayout.LayoutParams sl = Ui.wide(a, 12);
            sl.leftMargin = -edge;
            sl.rightMargin = -edge;
            body.addView(scroller, sl);
        } else {
            body.addView(scroller, Ui.wide(a, 14));
        }
        blurb = Ui.label(a, "", 13, Ui.modern ? Ui.MUTED : Ui.INK, false);
        body.addView(blurb, Ui.wide(a, Ui.modern ? 14 : 10));
        if (!Ui.modern) {
            body.addView(Ui.label(a, "Day sky and Scenic are part of Pro. Night changes only the schedule; the sky stays as it is by day.",
                    12, Ui.MUTED, false), Ui.wide(a, 6));
        }
        fill();
        reload();
    }

    private GradientDrawable ring(boolean selected) {
        GradientDrawable g = new GradientDrawable();
        // Fluid Horizon: a tile is a quiet pane, and the chosen one has a teal tint
        g.setColor(!Ui.modern ? 0 : selected ? (0x1F000000 | (Ui.TEAL_DARK & 0x00FFFFFF)) : Ui.SURFACE);
        g.setCornerRadius(a.dp(14));
        g.setStroke(a.dp(selected ? (Ui.modern ? 2f : 2.5f) : 1f), selected ? Ui.TEAL_DARK : Ui.LINE);
        return g;
    }

    /** The width of one look in the row, in dp: three whole ones and a part of the fourth show, so it is plain that the row slides. */
    private static final int TILE_DP = 100;
    /** The side padding of a page (see {@link Page}): what a row that runs edge to edge steps out of. */
    static final int PAGE_EDGE_DP = 16;
    /** Fluid Horizon: the height of the picture of a look in its tile, in dp (its width follows). */
    private static final int PICTURE_DP = 126;

    /** One line under a picture, in the middle; words too long for the tile (in some languages) are written smaller, never broken in two. */
    private void line(LinearLayout tile, String words, int color, boolean bold, int above) {
        TextView t = Ui.label(a, words, 12, color, bold);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setIncludeFontPadding(false);
        t.setAutoSizeTextTypeUniformWithConfiguration(8, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 19f, a.getResources().getDisplayMetrics())));
        lp.topMargin = a.dp(above);
        tile.addView(t, lp);
    }

    private void fill() {
        final int keep = scroller.getScrollX();
        row.removeAllViews();
        int current = DayBackground.effective(a);
        View chosen = null;
        for (int i = 0; i < DaySky.COUNT; i++) {
            final int style = DaySky.ORDER[i];
            boolean selected = current == style;
            boolean locked = !selected && !DayBackground.allowed(a, style);
            LinearLayout tile = new LinearLayout(a);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(a.dp(4), a.dp(Ui.modern ? 8 : 4), a.dp(4), a.dp(Ui.modern ? 10 : 8));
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
            if (Ui.modern) {
                // the picture of the look at a set height, centred; a teal tick on its corner when it is the one in use, and a teal PRO on
                // its foot when the look needs Pro
                android.widget.FrameLayout holder = new android.widget.FrameLayout(a);
                holder.setClipChildren(false);
                holder.addView(img, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, a.dp(PICTURE_DP)));
                if (selected) {
                    Glyph tick = new Glyph(a, Glyph.CHECK, Ui.ON_FILL);
                    tick.setBackground(Ui.box(a, Ui.TEAL, 0, 11));
                    tick.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(4));
                    android.widget.FrameLayout.LayoutParams tl = new android.widget.FrameLayout.LayoutParams(a.dp(22), a.dp(22));
                    tl.gravity = Gravity.TOP | Gravity.END;
                    tl.topMargin = a.dp(-3);
                    tl.rightMargin = a.dp(-8);
                    holder.addView(tick, tl);
                }
                if (DaySky.item(style) != DayPass.NONE) {
                    TextView pro = Ui.label(a, "PRO", 11, Ui.TEAL_DARK, true);
                    pro.setPadding(a.dp(8), a.dp(2), a.dp(8), a.dp(2));
                    pro.setBackground(Ui.box(a, Ui.night ? 0xE60B1014 : 0xF2FFFFFF, Ui.TEAL_DARK, 10));
                    android.widget.FrameLayout.LayoutParams pl = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                    pl.bottomMargin = a.dp(6);
                    holder.addView(pro, pl);
                }
                tile.setClipChildren(false);
                tile.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            } else {
                tile.addView(img, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            if (style == DaySky.THEME) {   // the first one, and the one that is advised: the home screen and the app then look alike
                line(tile, "Match my theme", selected ? Ui.TEAL_DARK : Ui.INK, selected, 6);
                line(tile, "Recommended", Ui.MUTED, false, 0);
            } else if (Ui.modern) line(tile, DaySky.tileName(style), selected ? Ui.TEAL_DARK : Ui.INK, selected, 6);
            else tile.addView(Ui.tileName(a, DaySky.tileName(style), selected, locked && !Ui.modern, 12), Ui.wrap(a, 6));
            if (!DaySky.SUB[style].isEmpty()) {   // both Fluid Horizon looks are called that; the second line tells them apart
                line(tile, DaySky.SUB[style], Ui.MUTED, false, 0);
            }
            tile.setContentDescription(DaySky.NAMES[style] + " background" + (selected ? ", selected" : locked ? ", needs Pro" : ""));
            tile.setOnClickListener(v -> pick(style));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(TILE_DP), ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = a.dp(Ui.modern ? 12 : 8);
            row.addView(tile, lp);
            if (selected) chosen = tile;
        }
        blurb.setText(Lang.tr(DaySky.BLURBS[current]));
        chosenTile = chosen;
        scroller.post(() -> {   // the row was emptied and filled again: put it back where it was
            if (scrolledToChosen) scroller.scrollTo(keep, 0);
            else scrollToChosen();
        });
    }

    /** Slides the row so that the whole chosen look shows (once; it needs the row to have been laid out). */
    private void scrollToChosen() {
        if (chosenTile == null || scroller.getWidth() <= 0 || chosenTile.getRight() <= 0) return;
        scrolledToChosen = true;
        scroller.scrollTo(Math.max(0, chosenTile.getRight() + a.dp(8) - scroller.getWidth()), 0);
    }

    private void pick(int style) {
        if (DayBackground.effective(a) == style) return;
        if (!DayBackground.allowed(a, style)) {
            if (!a.requirePro(DaySky.item(style), "The " + DaySky.NAMES[style] + " background", () -> choose(style))) return;
        }
        choose(style);
    }

    private Runnable changed;

    /** Called when another look was chosen (the page shows what belongs to it). */
    void onChanged(Runnable r) {
        changed = r;
    }

    private void choose(int style) {
        DayBackground.save(a, style);
        fill();
        if (changed != null) changed.run();
        a.previewChanged();   // the preview at the top of the page, and any other, show it now
    }

    /** Draws the previews again (the colours or the Light or Night setting changed). */
    void reload() {
        final int mine = ++generation;
        final Context app = a.getApplicationContext();
        new Thread(() -> {
            try {
                Routine r = Store.load(app);
                boolean night = LookStore.dark(app);
                Bitmap[] out = new Bitmap[DaySky.COUNT];
                for (int i = 0; i < out.length; i++) out[i] = render(app, i, r, night);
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
    private static Bitmap render(Context c, int style, Routine r, boolean night) {
        Bitmap b = Bitmap.createBitmap(TW, TH, Bitmap.Config.ARGB_8888);
        PosterRenderer poster = new PosterRenderer();
        DayBackground.dress(c, poster, style);
        poster.drawLive(new Canvas(b), TW, TH, r, Store.overrides(c, r), System.currentTimeMillis(), Store.zone(), night, null,
                Store.posterExtras(c, r));
        return b;
    }
}
