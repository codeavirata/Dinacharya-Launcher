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
    private Button use;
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
        Ui.nightNow(this);
        Ui.screen(this, !Ui.fluid);
        selected = CalmStore.chosen(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 8));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (setup) {
            col.addView(Ui.eyebrow(this, AppMode.title(AppMode.SIMPLE)));
            col.addView(Ui.display(this, "Choose a calm wallpaper", 28, Ui.INK), Ui.wide(this, 8));
            col.addView(Ui.label(this, "You can change it any time in Settings.", 15, Ui.MUTED, false), Ui.wide(this, 6));
        } else {
            LinearLayout bar = new LinearLayout(this);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            TextView arrow = Ui.label(this, "\u2190", 26, Ui.INK, false);
            arrow.setGravity(Gravity.CENTER);
            arrow.setContentDescription(Lang.tr("Back"));
            arrow.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 24, Ui.RIPPLE));
            arrow.setOnClickListener(v -> finish());
            bar.addView(arrow, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            TextView t = Ui.label(this, "Wallpaper", 26, Ui.INK, true);
            t.setPadding(Ui.dp(this, 6), 0, 0, 0);
            bar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(bar, Ui.wide(this, 0));
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int pw = Math.min((int) (dm.widthPixels * 0.5f), Ui.dp(this, 210));
        int ph = (int) (pw * (dm.heightPixels / (float) dm.widthPixels));
        preview = new Preview(this);
        preview.setElevation(Ui.dp(this, 3));
        LinearLayout.LayoutParams plp = Ui.lp(this, pw, ph, 16);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(preview, plp);

        nameLine = Ui.label(this, "", 16, Ui.INK, true);
        nameLine.setGravity(Gravity.CENTER);
        col.addView(nameLine, Ui.wide(this, 12));
        status = Ui.label(this, "", 13, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        col.addView(status, Ui.wide(this, 4));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(0, Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        hs.addView(strip, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(hs, Ui.wide(this, 14));

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 14));
        use = Ui.cta(this, "Use this wallpaper", v -> choose());
        foot.addView(use, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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
        Ui.nightNow(this);
        Ui.mode(!Ui.fluid);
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
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 68), Ui.dp(this, 120));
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
            float r = w * 0.07f;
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
            ring.setColor(on ? Ui.TEAL : 0x33000000);
            canvas.drawRoundRect(box, r, r, ring);
        }
    }
}
