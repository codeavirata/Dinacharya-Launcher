package app.dinacharya.wallpaper;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Outline;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.TransitionDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * "Choose your look": the themes as large panels that slide sideways, each showing the person's own home screen in it, and one switch for
 * Auto, Light and Dark. The page itself takes the colours of the theme in the middle. Sliding only shows; the button uses it, and leaving the
 * page any other way changes nothing. It is a step of the first setup, and Settings, Theme.
 */
public class ThemeActivity extends LangActivity {
    /** Set when this is a step of the setup: the next one follows. */
    static final String EXTRA_SETUP = "setup";

    private boolean setup;
    private int design, mode;
    private LinearLayout root, top, foot;
    private FrameLayout stage;
    private PanelSlider slider;
    private final View[] panels = new View[Looks.COUNT];
    private Drawable ground;
    /** Whether the home screen takes the theme as well; null until the person says. */
    private Boolean homeToo;

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        setup = getIntent().getBooleanExtra(EXTRA_SETUP, false);
        design = b != null ? b.getInt("design") : LookStore.design(this);
        mode = b != null ? b.getInt("mode") : LookStore.mode(this);
        if (!Looks.valid(design)) design = Looks.DEFAULT;

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        stage = new FrameLayout(this);
        stage.setClipChildren(false);
        root.setClipChildren(false);

        Routine day = sample();
        boolean dashboard = Modes.get(this) == AppMode.SIMPLE;   // Minimalist only keeps its calm wallpaper: there the theme dresses the app's own pages
        for (int i = 0; i < Looks.COUNT; i++) panels[i] = dashboard ? new Dashboard(Looks.ORDER[i]) : poster(Looks.ORDER[i], day);
        slider = new PanelSlider(this, panels);
        stage.addView(slider, PanelSlider.full());
        final float ratio = ratio();
        stage.addOnLayoutChangeListener((v, l, t, r, bt, ol, ot, or, ob) -> v.post(() -> slider.fit(r - l, bt - t - Ui.dp(this, 16), ratio)));

        root.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(stage, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Insets.pad(root);
        setContentView(root);
        slider.go(place(design), false);
        slider.setListener(i -> {
            if (Looks.ORDER[i] == design) return;
            design = Looks.ORDER[i];
            dress();
        });
        dress();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("design", design);
        out.putInt("mode", mode);
    }

    @Override
    protected void onResume() {
        super.onResume();
        dress();   // another screen may have set other colours, and Pro may have been bought
    }

    /** Where a theme stands among the panels. */
    private static int place(int design) {
        for (int i = 0; i < Looks.ORDER.length; i++) if (Looks.ORDER[i] == design) return i;
        return 0;
    }

    private boolean dark() {
        return LookStore.dark(this, mode);
    }

    private float ratio() {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        return Math.max(1.3f, Math.min(2.2f, dm.heightPixels / (float) Math.max(1, dm.widthPixels)));
    }

    /** The day in the pictures: the person's own once the app is set up, an example before that. */
    private Routine sample() {
        try {
            if (!setup) {
                Routine r = Store.load(this);
                if (r.blocks.size() > 1) return r;
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "theme preview", e);
        }
        return Routine.sample();
    }

    private PosterView poster(int which, Routine day) {
        PosterView p = new PosterView(this);
        p.setFullScreen(true);
        p.setSource(day);
        frame(p, which);
        return p;
    }

    private void frame(View v, int which) {
        final float corner = Ui.dp(this, 28);
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View x, Outline o) {
                o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), corner);
            }
        });
        v.setElevation(Ui.dp(this, 6));
        v.setLayerType(View.LAYER_TYPE_HARDWARE, null);   // drawn once, then only moved
    }

    /** Puts the page in the colours of the theme in the middle, and builds the words and buttons again in them. */
    private void dress() {
        final boolean dark = dark();
        Ui.look = design;
        Ui.mode(dark);
        Drawable now = Ui.ground(this, dark);
        if (ground == null || !ValueAnimator.areAnimatorsEnabled()) {
            getWindow().setBackgroundDrawable(now);   // the window's own, so it is behind the bars of the phone as well
        } else {
            TransitionDrawable t = new TransitionDrawable(new Drawable[]{ground, now});
            getWindow().setBackgroundDrawable(t);
            t.startTransition(200);
        }
        ground = now;
        getWindow().setStatusBarColor(0);
        getWindow().setNavigationBarColor(0);
        Insets.bars(this, !dark);

        final boolean own = LookStore.allowed(this, design);
        final int side = Ui.dp(this, 20);

        top.removeAllViews();
        top.setPadding(side, Ui.dp(this, 8), side, Ui.dp(this, 10));
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        if (!setup) {
            View back = arrow(Glyph.CHEVRON, "Back", true, v -> finish());
            back.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 24, Ui.RIPPLE));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
            bl.leftMargin = -Ui.dp(this, 12);
            head.addView(back, bl);
        }
        TextView title = Ui.display(this, "Choose your look", 28, Ui.INK);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setSingleLine(true);
        title.setAutoSizeTextTypeUniformWithConfiguration(16, 28, 1, TypedValue.COMPLEX_UNIT_SP);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        // heights that do not depend on the typeface, so that the panels do not change size while they slide
        top.addView(head, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, line(28), setup ? 12 : 0));

        foot.removeAllViews();
        foot.setPadding(side, Ui.dp(this, 6), side, Ui.dp(this, 14));
        // which one it is, with a way there for those who do not swipe
        LinearLayout steer = new LinearLayout(this);
        steer.setOrientation(LinearLayout.HORIZONTAL);
        steer.setGravity(Gravity.CENTER);
        steer.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        View prev = arrow(Glyph.CHEVRON, "The theme before", true, v -> slider.go(place(design) - 1, true));
        View next = arrow(Glyph.CHEVRON, "The next theme", false, v -> slider.go(place(design) + 1, true));
        enable(prev, place(design) > 0);
        enable(next, place(design) < Looks.COUNT - 1);
        steer.addView(prev, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        for (int i = 0; i < Looks.COUNT; i++) {
            final int to = i;
            FrameLayout hit = new FrameLayout(this);
            View dot = new View(this);
            boolean on = Looks.ORDER[i] == design;
            dot.setBackground(Ui.box(this, on ? Ui.TEAL_DARK : DaySky.alpha(Ui.INK, 0.3f), 0, 5));
            hit.addView(dot, new FrameLayout.LayoutParams(Ui.dp(this, on ? 26 : 10), Ui.dp(this, 10), Gravity.CENTER));
            hit.setContentDescription(Lang.tr(Looks.NAMES[Looks.ORDER[i]]) + (on ? ", " + Lang.tr("selected") : ""));
            hit.setOnClickListener(v -> slider.go(to, true));
            steer.addView(hit, new LinearLayout.LayoutParams(Ui.dp(this, on ? 48 : 40), Ui.dp(this, 48)));
        }
        steer.addView(next, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        foot.addView(steer, Ui.wide(this, 0));

        LinearLayout name = new LinearLayout(this);
        name.setOrientation(LinearLayout.HORIZONTAL);
        name.setGravity(Gravity.CENTER);
        name.addView(Ui.display(this, Looks.NAMES[design], 26, Ui.INK));
        if (!own) {
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pl.leftMargin = Ui.dp(this, 10);
            name.addView(Ui.proPill(this), pl);
        }
        foot.addView(name, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, line(26), 0));
        TextView about = Ui.label(this, Looks.ABOUT[design], 15, Ui.MUTED, false);
        about.setGravity(Gravity.CENTER);
        foot.addView(about, Ui.wide(this, 2));

        Segmented light = new Segmented(this, Looks.MODES);
        light.pick(mode, false);
        light.setListener(m -> {
            mode = m;
            dress();
        });
        foot.addView(light, Ui.wide(this, 14));

        // someone with another home screen look (Fluid Horizon, Day sky...) keeps it, unless they want the one in the picture
        if (!setup && Modes.get(this) != AppMode.SIMPLE && DayBackground.effective(this) != DaySky.THEME) {
            boolean on = homeToo == null ? design != LookStore.design(this) : homeToo;
            android.widget.Switch too = Ui.toggle(this, "Use its home screen too", on, (b, now2) -> homeToo = now2);
            foot.addView(too, Ui.wide(this, 6));
        }

        Button use = Ui.cta(this, own ? USE[design] : BUY[design], v -> use());
        foot.addView(use, Ui.wide(this, 14));

        for (int i = 0; i < panels.length; i++) {
            if (panels[i] instanceof PosterView) ((PosterView) panels[i]).setLook(Looks.ORDER[i], dark);
            else ((Dashboard) panels[i]).setDark(dark);
            panels[i].setContentDescription(Lang.tr(Looks.NAMES[Looks.ORDER[i]]) + ". " + Lang.tr(Looks.ABOUT[Looks.ORDER[i]]));
        }
    }

    // whole sentences, so that each can be said properly in every language
    private static final String[] USE = {"Use Sunrise", "Use Clean", "Use Twilight", "Use Summit"};
    private static final String[] BUY = {"Use Sunrise", "Use Clean", "Get Pro to use Twilight", "Get Pro to use Summit"};
    private static final String[] WHAT = {"The Sunrise theme", "The Clean theme", "The Twilight theme", "The Summit theme"};

    private View arrow(int icon, String said, boolean left, View.OnClickListener click) {
        Glyph g = new Glyph(this, icon, Ui.INK);
        int p = Ui.dp(this, 13);
        g.setPadding(p, p, p, p);
        FrameLayout box = new FrameLayout(this);
        g.setRotation(left ? 180f : 0f);
        box.addView(g, PanelSlider.full());
        box.setBackground(Ui.pressable(this, Ui.TONAL, 0, 24, Ui.RIPPLE));
        box.setContentDescription(Lang.tr(said));
        box.setOnClickListener(click);
        return box;
    }

    /** The height of a line of large words, for any of the typefaces. */
    private int line(float sp) {
        return Math.max(Ui.dp(this, 48), Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp * 1.6f, getResources().getDisplayMetrics())));
    }

    private static void enable(View v, boolean on) {
        v.setEnabled(on);
        v.setAlpha(on ? 1f : 0.35f);
    }

    private void use() {
        try {
            if (!LookStore.allowed(this, design)) {
                final int asked = design;
                ProPrompt.show(this, asked == Looks.SUMMIT ? DayPass.THEME_SUMMIT : DayPass.THEME_TWILIGHT, WHAT[asked], Ui.dialogTheme(), () -> {
                    if (!isFinishing() && design == asked && LookStore.allowed(this, asked)) apply();
                });
                return;
            }
            apply();
        } catch (RuntimeException e) {
            CrashLog.note(this, "use theme", e);
        }
    }

    private void apply() {
        boolean other = !setup && Modes.get(this) != AppMode.SIMPLE && DayBackground.effective(this) != DaySky.THEME;
        boolean home = homeToo == null ? design != LookStore.design(this) : homeToo;
        LookStore.choose(this, design, mode);
        if (other && home) DayBackground.save(this, DaySky.THEME);
        if (setup) {
            boolean simple = Modes.get(this) == AppMode.SIMPLE;
            startActivity(simple ? new Intent(this, CalmGalleryActivity.class).putExtra(CalmGalleryActivity.EXTRA_SETUP, true)
                    : new Intent(this, SetupActivity.class));
        }
        finish();
    }

    /** The app's own Home page in a theme, drawn as a small plain picture: a title, the card on top, three rows and the bottom bar. */
    private final class Dashboard extends View {
        private final int which;
        private boolean dark;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF r = new android.graphics.RectF();

        Dashboard(int which) {
            super(ThemeActivity.this);
            this.which = which;
            frame(this, which);
        }

        void setDark(boolean on) {
            dark = on;
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            LookSketch.dashboard(c, getWidth(), getHeight(), which, dark, LookStore.head(which), p, r);
        }
    }
}
