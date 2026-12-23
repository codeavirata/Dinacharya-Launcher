package app.dinacharya.wallpaper;

import android.animation.LayoutTransition;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Small helpers for building screens in code, shared by the activities. */
final class Ui {
    // ------------------------------------------------------------------ the theme
    // Every screen is dressed in one of the three themes (Sunrise, Clean, Twilight: see Looks), light or dark. The colours below are not
    // constants: they are set by mode() before a screen is built, so the whole app reads them the same way.

    /** The layouts of every screen (kept as flags for the parts of the code that ask): there is one design, in three themes. */
    static final boolean fluid = true;
    static final boolean modern = true;

    /** The theme in use (set by {@link #nightNow}) and its colours (set by {@link #mode(boolean)}). */
    static int look = Looks.SUNRISE;
    static Looks.Tok T = Looks.tok(Looks.SUNRISE, false);

    /** The accent as a soft tint (a pill behind an accent word, an icon's disc). */
    static int ACCENT_SOFT = 0xFFFFE0CB;

    /** True when the screens are in their dark colours. */
    static boolean night = false;

    /** Text, and the quiet text under it. */
    static int INK = 0xF2FFFFFF;
    static int MUTED = 0xA8FFFFFF;
    /** The accent as a fill (selected chips, switches, marks): amber on graphite, black on white. {@link #ON_FILL} goes on it. */
    static int TEAL = 0xFFFFB84D;
    /** The accent as text or an icon on the glass. */
    static int TEAL_DARK = 0xFFFFC66B;
    /** The words and marks that sit on an accent fill (a selected chip, the Pro card, a tick). */
    static int ON_FILL = 0xFF1F1608;
    /** The words on the Pro card ({@link #accent}). */
    static int onAccent() {
        return T.onHero;
    }
    /** A hairline between rows. */
    static int LINE = 0x24FFFFFF;
    /** The glass of a card, a quieter glass for tiles and chips, and a tinted glass for what is selected or pressed. */
    static int SURFACE = 0x1AFFFFFF;
    static int SOFT = 0x1FFFFFFF;
    static int TONAL = 0x29FFFFFF;
    /** The bright edge of a piece of glass. */
    static int EDGE = 0x2BFFFFFF;
    /** The bars at the top and bottom, which are the most solid glass. */
    static int BAR = 0xB3101014;
    /** The main button: a white pill with dark words on graphite, a black pill with white words on white. */
    static int BTN = 0xFFFFFFFF;
    static int BTN_INK = 0xFF17171B;
    static int AMBER = 0xFFFFC66B;
    static int AMBER_SOFT = 0x33FFC66B;
    static int RED = 0xFFFF8F78;
    /** What a pressed piece of glass ripples with. */
    static int RIPPLE = 0x30FFFFFF;

    /** Sets the colours for the dark or the light form of the theme in use. Call it before building any view. */
    static void mode(boolean isNight) {
        night = isNight;
        T = Looks.tok(look, isNight);
        INK = T.ink; MUTED = T.muted; TEAL = T.fill; TEAL_DARK = T.accent; ON_FILL = T.onFill;
        LINE = T.line; SURFACE = T.surface; SOFT = T.surface; TONAL = T.tonal; EDGE = T.edge; BAR = T.bar;
        BTN = T.fill; BTN_INK = T.onFill;
        AMBER = T.amber; AMBER_SOFT = T.amberSoft; RED = T.red;
        RIPPLE = DaySky.alpha(T.ink, 0.14f);
        ACCENT_SOFT = T.soft;
        Glass.paint(isNight);
    }

    /** The radius of a card on a page: each theme has its own. */
    static float cardRadius() {
        return T.radius;
    }

    /** The typeface of headings and large numbers in the theme in use. */
    static Typeface head() {
        return LookStore.head(look);
    }

    /** The pill of a main call to action (Back up now, Get started, Start my day). */
    static Button cta(Context c, String text, View.OnClickListener click) {
        Button b = button(c, text, true, click);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setBackground(pressable(c, TEAL, 0, 28, DaySky.alpha(ON_FILL, 0.24f)));
        b.setMinHeight(dp(c, 56));
        b.setMinimumHeight(dp(c, 56));
        return b;
    }

    /** Sets the colours the routine's look asks for (its theme: day, night, or by the hour). */
    static void mode(Routine r) {
        mode(Glass.night(r));
    }

    /**
     * Whether the screens are in their dark colours: what the person chose with the theme (Light or Dark), or the phone's own mode for Auto.
     * It also says which theme is in use, so it is asked before {@link #mode(boolean)}.
     */
    static boolean nightNow(Context c) {
        systemNight = phoneNight(c);
        look = LookStore.design(c);
        return Looks.dark(LookStore.mode(c), systemNight);
    }

    /** Which theme a screen was dressed in, as one number: a change of theme needs a rebuild, not only a change of light and dark. */
    static int paletteKey(Context c) {
        return LookStore.design(c);
    }

    /** Whether the phone itself is in its dark mode right now. */
    static boolean phoneNight(Context c) {
        try {
            return (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static boolean systemNight = true;

    /** Whether the phone itself is in its dark mode (what the routine's Auto look follows, as the wallpaper does). */
    static boolean systemNight() {
        return systemNight;
    }

    /**
     * Picks the theme of a screen (day or night glass). Call it before {@code super.onCreate}; it also sets the colours, and returns
     * whether it is night.
     */
    static boolean theme(android.app.Activity a) {
        boolean n = nightNow(a);
        a.setTheme(screenTheme(n));
        mode(n);
        return n;
    }

    /**
     * Dresses a screen: the colours, the gradient ground behind everything, and see-through system bars with icons that read on it.
     * Call it first in {@code onCreate} (and again in {@code onResume}, since another screen may have set the other mode).
     */
    static void screen(android.app.Activity a, boolean isNight) {
        mode(isNight);
        try {
            android.view.Window w = a.getWindow();
            w.setBackgroundDrawable(ground(a, isNight));
            w.setStatusBarColor(0);
            w.setNavigationBarColor(0);
            Insets.bars(a, !isNight);
            // once more when the screen is up: the system theme of a screen may set its own icons after this
            w.getDecorView().post(() -> Insets.bars(a, !night));
        } catch (RuntimeException ignored) {
            // the screen keeps the theme's own background
        }
    }

    static void screen(android.app.Activity a, Routine r) {
        screen(a, Glass.night(r));
    }

    /** The ground of a whole screen: the colour of the theme with a quiet light at the top (Clean is flat). */
    static Drawable ground(Context c, boolean isNight) {
        Looks.Tok k = Looks.tok(look, isNight);
        Drawable flat = new android.graphics.drawable.ColorDrawable(k.bg);
        if (k.glow == k.bg) return flat;
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{k.glow, DaySky.mix(k.glow, k.bg, 0.6f), k.bg});
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientCenter(0.5f, 0f);
        g.setGradientRadius(c.getResources().getDisplayMetrics().heightPixels * 0.55f);
        return new android.graphics.drawable.LayerDrawable(new Drawable[]{flat, g});
    }

    /** The style of the dialogs for the mode: frosted glass, dark at night and light by day. */
    static int dialogTheme() {
        return dialogTheme(look, night);
    }

    static int dialogTheme(int design, boolean dark) {
        if (design == Looks.CLEAN) return dark ? R.style.DialogCleanDark : R.style.DialogCleanLight;
        if (design == Looks.TWILIGHT) return dark ? R.style.DialogTwilightDark : R.style.DialogTwilightLight;
        return dark ? R.style.DialogSunriseDark : R.style.DialogSunriseLight;
    }

    /** Whether a dialog theme is a dark one; 0 (none given) is as the screen is. */
    static boolean dialogDark(int theme) {
        if (theme == R.style.DialogSunriseDark || theme == R.style.DialogCleanDark || theme == R.style.DialogTwilightDark) return true;
        if (theme == R.style.DialogSunriseLight || theme == R.style.DialogCleanLight || theme == R.style.DialogTwilightLight) return false;
        return night;
    }

    /** The system theme of a screen: its accent, its background while it opens, and its dialogs. */
    static int screenTheme(boolean dark) {
        if (look == Looks.CLEAN) return dark ? R.style.AppCleanDark : R.style.AppCleanLight;
        if (look == Looks.TWILIGHT) return dark ? R.style.AppTwilightDark : R.style.AppTwilightLight;
        return dark ? R.style.AppSunriseDark : R.style.AppSunriseLight;
    }

    private Ui() {
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static GradientDrawable box(Context c, int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        if (stroke == 0 && radiusDp >= 10 && (fill == SURFACE || fill == SOFT)) stroke = EDGE;   // a piece of glass has a bright edge
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    /** A vivid pane for what should stand out (the Pro card). {@link #onAccent} words go on it. */
    static GradientDrawable accent(Context c, float radiusDp) {
        GradientDrawable f = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{T.hero, T.hero2});
        f.setCornerRadius(dp(c, radiusDp));
        return f;
    }

    /** A big title. */
    static TextView display(Context c, String text, float sp, int color) {
        TextView t = label(c, text, sp, color, false);
        t.setTypeface(head());
        if (look == Looks.SUNRISE) t.setLetterSpacing(-0.02f);
        return t;
    }

    /** A background that shows a ripple when pressed. */
    static Drawable pressable(Context c, int fill, int stroke, float radiusDp, int rippleColor) {
        GradientDrawable mask = box(c, 0xFFFFFFFF, 0, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), box(c, fill, stroke, radiusDp), mask);
    }

    static TextView label(Context c, String text, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(sp >= 17 && look == Looks.SUNRISE ? head() : Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setFontFeatureSettings("tnum");   // digits of one width: a clock, a countdown or a percentage does not jitter as it changes
        return t;
    }

    /** Primary buttons are the main pill (white on graphite, black on white); the others are glass. Both ripple when pressed. */
    static Button button(Context c, String text, boolean primary, View.OnClickListener click) {
        Button b = new Button(c);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(primary ? BTN_INK : INK);
        b.setBackground(primary ? pressable(c, BTN, 0, 26, DaySky.alpha(BTN_INK, 0.24f)) : pressable(c, TONAL, 0, 24, RIPPLE));
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, primary ? 52 : 48));
        b.setMinimumHeight(dp(c, primary ? 52 : 48));
        b.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        b.setOnClickListener(click);
        return b;
    }

    /** A round icon-sized button, for ＋, ✕, − and the like. */
    static Button iconButton(Context c, String text, int color, View.OnClickListener click) {
        Button b = new Button(c);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(color);
        b.setGravity(Gravity.CENTER);
        b.setBackground(pressable(c, SOFT, EDGE, 20, RIPPLE));
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40));
        p.leftMargin = dp(c, 6);
        b.setLayoutParams(p);
        b.setOnClickListener(click);
        return b;
    }

    static LinearLayout.LayoutParams lp(Context c, int w, int h, float topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(c, topDp);
        return p;
    }

    static LinearLayout.LayoutParams wide(Context c, float topDp) {
        return lp(c, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, topDp);
    }

    static LinearLayout.LayoutParams wrap(Context c, float topDp) {
        return lp(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, topDp);
    }

    static TextView eyebrow(Context c, String text) {
        return label(c, text, 14, look == Looks.SUNRISE ? INK : TEAL_DARK, true);
    }

    /**
     * A white card for one section of a page, with its small heading and title already in it.
     * Returns the card; add the section's content to it.
     */
    static LinearLayout section(Context c, LinearLayout page, String eyebrow, String title) {
        boolean outside = modern && (title == null || title.isEmpty());   // Fluid Horizon: the small label sits above the card
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, outside ? 12 : 18), dp(c, outside ? 6 : 16), dp(c, outside ? 12 : 18), dp(c, outside ? 6 : 18));
        if (outside) {
            TextView above = eyebrow(c, eyebrow);
            above.setPadding(dp(c, 4), 0, 0, 0);
            page.addView(above, wide(c, 22));
            card.setBackground(box(c, SURFACE, 0, cardRadius()));
            animateChangesLater(card);
            page.addView(card, wide(c, 8));
            return card;
        }
        card.setBackground(box(c, SURFACE, 0, cardRadius()));
        animateChangesLater(card);
        card.addView(eyebrow(c, eyebrow));
        if (title != null && !title.isEmpty()) card.addView(label(c, title, modern ? 18 : 20, INK, true), wide(c, 4));
        page.addView(card, wide(c, 16));
        return card;
    }

    /**
     * Lets the changes made to {@code box} later (a part shown or hidden) glide, but not the first filling of it: a card that is being
     * built, or built again, has all its parts added at once, and gliding each of them in (with every other one moving over) is what
     * makes a page stutter when it is switched to.
     */
    static void animateChangesLater(final ViewGroup box) {
        box.post(() -> box.setLayoutTransition(new LayoutTransition()));
    }

    /** The small "PRO" mark that goes beside the name of something that needs Pro. */
    static TextView proPill(Context c) {
        TextView t = label(c, "PRO", 10, AMBER, true);
        t.setPadding(dp(c, 6), dp(c, 1), dp(c, 6), dp(c, 1));
        t.setBackground(box(c, AMBER_SOFT, 0, 8));
        return t;
    }

    /** The name under a tile: the words, a tick when it is the chosen one, and the "PRO" mark when it needs Pro and is not yet unlocked. */
    static LinearLayout tileName(Context c, String name, boolean selected, boolean pro, float sp) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.addView(label(c, name + (selected ? " ✓" : ""), sp, selected ? TEAL_DARK : INK, selected));
        if (pro) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.leftMargin = dp(c, 6);
            row.addView(proPill(c), p);
        }
        return row;
    }

    /** A heading for a part of the page that is not a card (the routine list). */
    static void heading(Context c, LinearLayout page, String eyebrow, String title) {
        page.addView(eyebrow(c, eyebrow), wrap(c, 26));
        page.addView(label(c, title, 20, INK, true), wide(c, 4));
    }

    /** An on/off switch with its words on the left. */
    static Switch toggle(Context c, String text, boolean on, CompoundButton.OnCheckedChangeListener l) {
        Switch s = new Switch(c);
        s.setText(text);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        s.setTextColor(INK);
        s.setChecked(on);
        s.setMinHeight(dp(c, 48));
        s.setMinimumHeight(dp(c, 48));
        s.setOnCheckedChangeListener(l);
        glassSwitch(s);
        return s;
    }

    /** Draws a switch as glass: an accent track with a white thumb when it is on, a quiet track with a soft thumb when it is off. */
    static void glassSwitch(Switch s) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{ON_FILL, night ? MUTED : 0xFFFFFFFF}));
        s.setTrackTintList(new ColorStateList(states, new int[]{TEAL, DaySky.alpha(INK, 0.3f)}));
    }

    /**
     * One line of a checklist: a tick or "!", the name, why it matters, and a button that fixes it.
     * {@code ok} shows an accent tick; otherwise an amber "!" and the button (when {@code fix} is given).
     */
    static LinearLayout statusRow(Context c, String name, String why, boolean ok, String action, final Runnable fix) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 8), 0, dp(c, 8));
        TextView mark = label(c, ok ? "✓" : "!", 16, ok ? ON_FILL : INK, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(box(c, ok ? TEAL : AMBER_SOFT, ok ? 0 : AMBER, 16));
        row.addView(mark, new LinearLayout.LayoutParams(dp(c, 32), dp(c, 32)));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(c, 12), 0, dp(c, 8), 0);
        words.addView(label(c, name, 15, INK, true));
        words.addView(label(c, why, 12, MUTED, false));
        row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!ok && fix != null) {
            TextView btn = label(c, action, 14, TEAL, true);
            btn.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
            btn.setBackground(pressable(c, TONAL, 0, 14, RIPPLE));
            btn.setOnClickListener(v -> fix.run());
            row.addView(btn);
        }
        return row;
    }

    /** A thin divider line. */
    static View rule(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        return v;
    }
}
