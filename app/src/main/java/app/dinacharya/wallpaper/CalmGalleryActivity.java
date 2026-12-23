package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The calm wallpapers: a preview of the one chosen, with the time and date as they will be on the home screen, and a row of pictures to
 * choose from (six drawn by the app, more from the developer's site). At the first start ({@link #EXTRA_SETUP}) it is the last step of
 * Simple: choosing a wallpaper ends the setup and goes on to make this the home screen. Later it only changes the wallpaper.
 */
public class CalmGalleryActivity extends LangActivity {
    static final String EXTRA_SETUP = "setup";

    private boolean setup;
    private String selected;
    private Preview preview;
    private LinearLayout strip;
    private TextView nameLine;
    private TextView status;
    private boolean loading;
    private boolean noList;

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        setup = getIntent().getBooleanExtra(EXTRA_SETUP, false);
        Ui.screen(this, Ui.nightNow(this));
        selected = CalmStore.chosen(this);

        Kit.Frame f = Kit.frame(this, setup ? null : "Wallpaper", setup ? null : this::finish);
        LinearLayout root = f.root, col = f.body;
        if (setup) {
            if (Kit.twilight()) col.addView(Kit.pill(this, Glyph.WALL, "Calm wallpapers"), Ui.wrap(this, 4));
            else col.addView(Kit.over(this, "Calm wallpapers"), Ui.wide(this, 4));
            TextView t = Ui.display(this, "Choose a calm wallpaper", Kit.twilight() ? 32 : 28, Ui.INK);
            t.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
            col.addView(t, Ui.wide(this, 10));
        }
        TextView lead = Ui.label(this, "You can change it any time in Settings.", 15, Ui.INK, false);
        lead.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
        col.addView(lead, Ui.wide(this, setup ? 6 : 0));

        DisplayMetrics dm = getResources().getDisplayMetrics();
        preview = new Preview(this);
        col.addView(preview, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, Math.min(Ui.dp(this, 430), Math.round(dm.heightPixels * 0.46f)), 14));

        nameLine = Ui.label(this, "", 16, Ui.INK, true);
        status = Ui.label(this, "", 13, Ui.MUTED, false);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        col.setClipChildren(false);
        hs.setClipChildren(false);
        strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(0, Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        hs.addView(strip, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(hs, Ui.wide(this, 14));

        LinearLayout says = Kit.line(this);
        nameLine.setPaddingRelative(Ui.dp(this, 4), 0, Ui.dp(this, 12), 0);
        says.addView(nameLine);
        status.setGravity(Gravity.END);
        says.addView(status, Kit.grow());
        col.addView(says, Ui.wide(this, 10));
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(Kit.answer(this, true, Glyph.CHECK_ROUND, "Use this wallpaper", v -> choose()), Ui.wide(this, 0));
        Insets.pad(root);
        setContentView(root);

        rebuild();
        loading = true;
        refreshStatus();
        CalmSync.refreshList(this, false, ok -> {
            if (isFinishing() || isDestroyed()) return;
            loading = false;
            noList = !ok && CalmStore.listed(this).isEmpty();
            rebuild();
            refreshStatus();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.mode(Ui.nightNow(this));
    }

    /** One wallpaper in the row. */
    private static final class Item {
        final String id;
        final String name;
        final CalmCatalog.Entry entry;   // null for a drawn one

        Item(String id, String name, CalmCatalog.Entry entry) {
            this.id = id;
            this.name = name;
            this.entry = entry;
        }
    }

    private List<Item> items() {
        List<Item> out = new ArrayList<>();
        for (CalmCatalog.Scene s : CalmCatalog.BUILT_IN) out.add(new Item(s.id, s.name, null));
        try {
            for (CalmCatalog.Entry e : CalmStore.listed(this)) out.add(new Item(e.id, e.name, e));
        } catch (RuntimeException ex) {
            CrashLog.note(this, "calm list", ex);
        }
        return out;
    }

    private boolean ready(Item it) {
        return it.entry == null || CalmStore.has(this, it.entry);
    }

    private void rebuild() {
        strip.removeAllViews();
        for (final Item it : items()) {
            Thumb t = new Thumb(this, it.id, !ready(it));
            t.setSelectedItem(it.id.equals(selected));
            t.setContentDescription(Lang.tr(it.name));
            t.setOnClickListener(v -> tap(it));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 96));
            lp.rightMargin = Ui.dp(this, 10);
            strip.addView(t, lp);
        }
        show(selected);
    }

    private void tap(final Item it) {
        if (ready(it)) {
            selected = it.id;
            rebuild();
            return;
        }
        status.setText(Lang.tr("Downloading\u2026"));
        CalmSync.fetch(this, it.entry, ok -> {
            if (isFinishing() || isDestroyed()) return;
            if (ok) {
                selected = it.id;
                rebuild();
                refreshStatus();
            } else {
                status.setText(Lang.tr("Could not download it. Check your connection and try again."));
            }
        });
    }

    private void show(String id) {
        preview.set(id);
        CalmCatalog.Scene s = CalmCatalog.builtIn(id);
        CalmCatalog.Entry e = s == null ? CalmStore.entry(this, id) : null;
        nameLine.setText(Lang.tr(s != null ? s.name : e != null ? e.name : ""));
    }

    private void refreshStatus() {
        if (loading) status.setText(Lang.tr("Looking for more wallpapers\u2026"));
        else if (noList) status.setText(Lang.tr("More wallpapers need a connection. These work without one."));
        else status.setText("");
    }

    private void choose() {
        try {
            CalmStore.choose(this, selected);
            if (!setup) {
                Lang.toast(this, "Wallpaper changed", android.widget.Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            // The end of the first-run choice for Simple: setup counts as done (there is no routine to plan and no tour of the day), and the
            // one feature Simple needs, the home screen and wallpaper, is set up next, on top of the dashboard.
            Store.prefs(this).edit()
                    .putBoolean(SetupActivity.PREF_SETUP_DONE, true)
                    .putBoolean(LauncherActivity.PREF_TOUR_DONE, true)
                    .apply();
            Telemetry.log(this, TelemetryRules.SETUP_DONE);
            Intent dash = new Intent(this, MainActivity.class);
            Intent home = new Intent(this, SetupActivity.class)
                    .putExtra(SetupActivity.EXTRA_REVIEW, true)
                    .putExtra(SetupActivity.EXTRA_FEATURE, FeaturePlan.F_HOME);
            startActivities(new Intent[]{dash, home});
            finish();
        } catch (RuntimeException e) {
            CrashLog.note(this, "calm choose", e);
        }
    }

    // ------------------------------------------------------------------ views

    /** The big preview: the wallpaper with the time and date, as the home screen will show it. */
    private static final class Preview extends View {
        private final CalmPainter painter = new CalmPainter();
        private final Path clip = new Path();
        private final RectF box = new RectF();
        private String id = CalmCatalog.DEFAULT_ID;

        Preview(Context c) {
            super(c);
        }

        void set(String id) {
            this.id = id;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = 28 * getResources().getDisplayMetrics().density;
            box.set(0, 0, w, h);
            clip.reset();
            clip.addRoundRect(box, r, r, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            try {
                painter.draw(canvas, w, h, getContext(), id, System.currentTimeMillis(), true);
            } catch (RuntimeException e) {
                canvas.drawColor(0xFFE9EEF0);
            }
            canvas.restore();
        }
    }

    /** One small picture in the row: ringed when chosen, with a down arrow while it still has to be fetched. */
    private static final class Thumb extends View {
        private final CalmPainter painter = new CalmPainter();
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF box = new RectF();
        private final String id;
        private final boolean remote;
        private boolean on;

        Thumb(Context c, String id, boolean remote) {
            super(c);
            this.id = id;
            this.remote = remote;
            ring.setStyle(Paint.Style.STROKE);
        }

        void setSelectedItem(boolean on) {
            this.on = on;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float inset = w * 0.04f;
            float r = w * 0.16f;
            box.set(inset, inset, w - inset, h - inset);
            clip.reset();
            clip.addRoundRect(box, r, r, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            if (remote) {
                canvas.drawColor(0xFFD9DEE0);
                mark.setColor(0xFF4A5A60);
                mark.setStyle(Paint.Style.STROKE);
                mark.setStrokeWidth(w * 0.06f);
                mark.setStrokeCap(Paint.Cap.ROUND);
                float cx = w / 2f;
                float cy = h / 2f;
                float a = w * 0.16f;
                canvas.drawLine(cx, cy - a, cx, cy + a, mark);
                canvas.drawLine(cx - a, cy + a * 0.1f, cx, cy + a, mark);
                canvas.drawLine(cx + a, cy + a * 0.1f, cx, cy + a, mark);
            } else {
                try {
                    painter.draw(canvas, w, h, getContext(), id, System.currentTimeMillis(), false);
                } catch (RuntimeException e) {
                    canvas.drawColor(0xFFD9DEE0);
                }
            }
            canvas.restore();
            ring.setStrokeWidth(on ? w * 0.06f : w * 0.015f);
            ring.setColor(on ? Ui.TEAL_DARK : 0x33000000);
            canvas.drawRoundRect(box, r, r, ring);
        }
    }
}
