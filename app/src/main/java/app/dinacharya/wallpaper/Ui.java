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
    // ------------------------------------------------------------------ the glass look
    // Every screen is frosted glass over a ground, in one of two app colours: Graphite & Amber (dark, the default) or White & Black
    // (light), or the one that follows the phone's own dark mode (System default). All three are free. The colours below are not
    // constants: they are set by mode() before a screen is built, so the whole app reads them the same way. "Night" in this file means
    // the dark one.

    /** The app colours: what is stored is one of these. */
    static final int COLOURS_GRAPHITE = 0;
    static final int COLOURS_PAPER = 1;
    /** Follows the phone: Graphite & Amber while the phone is in its dark mode, White & Black otherwise. */
    static final int COLOURS_SYSTEM = 2;
    /** Lemon & Black: white screens, lemon and soft grey cards, black pills, bold black headings. A light look, so {@link #night} is false in it. */
    static final int COLOURS_LEMON = 3;
    /**
     * Fluid Horizon: midnight-teal canvas, quiet cards with a hairline, teal accent. Dark while the phone is dark, daylight mist and
     * white cards while it is light. The default.
     */
    static final int COLOURS_FLUID = 4;

    /** True while the colours in use are Fluid Horizon (set by {@link #nightNow}); {@link #night} then says dark or light. */
    static boolean fluid = false;

    /**
     * The design of every screen: the Fluid Horizon layouts (quiet cards with a hairline, compact menu rows, small capital headings, the
     * calm Home and Routine). It is the same whatever the app theme is; the colours are the theme's own ({@link #fluid} says the theme
     * is Fluid Horizon itself, and is only for what is drawn in its colours alone). The bottom tab bar keeps each theme's own design.
     */
    static final boolean modern = true;

    /** The accent as a soft tint (a pill behind a teal word, an icon's disc): teal-tinted in Fluid Horizon, amber, grey or lemon in the others. */
    static int ACCENT_SOFT = 0x33FFC66B;

    /** True while the colours in use are Lemon & Black (set by {@link #nightNow}; it only matters when {@link #night} is false). */
    static boolean lemon = false;

    /** True when the screens are in their dark colours (Graphite & Amber). */
    static boolean night = true;

    /** Text, and the quiet text under it. */
    static int INK = 0xF2FFFFFF;
    static int MUTED = 0xA8FFFFFF;
    /** The accent as a fill (selected chips, switches, marks): amber on graphite, black on white. {@link #ON_FILL} goes on it. */
    static int TEAL = 0xFFFFB84D;
    /** The accent as text or an icon on the glass. */
    static int TEAL_DARK = 0xFFFFC66B;
    /** The words and marks that sit on an accent fill (a selected chip, the Pro card, a tick). */
    static int ON_FILL = 0xFF1F1608;
    /** The words on the Pro card ({@link #accent}): dark on amber or black-on-white looks, always light on the Fluid Horizon card. */
    static int onAccent() {
        return fluid ? 0xFFFFFFFF : ON_FILL;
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

    /** Sets the colours for dark (Graphite & Amber) or light (White & Black). Call it before building any view. */
    static void mode(boolean isNight) {
        night = isNight;
        if (isNight) {
            INK = 0xF2FFFFFF; MUTED = 0xB8FFFFFF; TEAL = 0xFFFFB84D; TEAL_DARK = 0xFFFFC66B; ON_FILL = 0xFF1F1608;
            LINE = 0x24FFFFFF; SURFACE = 0x1AFFFFFF; SOFT = 0x1FFFFFFF; TONAL = 0x29FFFFFF; EDGE = 0x2BFFFFFF; BAR = 0xB3101014;
            BTN = 0xFFFFFFFF; BTN_INK = 0xFF17171B;
            AMBER = 0xFFFFC66B; AMBER_SOFT = 0x33FFC66B; RED = 0xFFFF8F78; RIPPLE = 0x30FFFFFF;
        } else {
            INK = 0xFF111111; MUTED = 0xFF5C5C5C; TEAL = 0xFF111111; TEAL_DARK = 0xFF111111; ON_FILL = 0xFFFFFFFF;
            LINE = 0x1F000000; SURFACE = 0xD9FFFFFF; SOFT = 0x99FFFFFF; TONAL = 0x14000000; EDGE = 0x1A000000; BAR = 0xE6FFFFFF;
            BTN = 0xFF111111; BTN_INK = 0xFFFFFFFF;
            AMBER = 0xFF805200; AMBER_SOFT = 0x38E0A020; RED = 0xFFB3361F; RIPPLE = 0x22000000;
            if (lemon) {
                INK = 0xFF0E0E10; MUTED = 0xFF5F5F66; TEAL = 0xFF0E0E10; TEAL_DARK = 0xFF0E0E10; ON_FILL = 0xFFFFFFFF;
                LINE = 0xFFECECEF; SURFACE = 0xFFF6F6F7; SOFT = 0xFFF1F1F3; TONAL = 0xFFF5F27E; EDGE = 0xFFECECEF; BAR = 0xFF0E0E10;
                BTN = 0xFF0E0E10; BTN_INK = 0xFFFFFFFF;
                AMBER = 0xFF8A5A00; AMBER_SOFT = 0x66F5F27E; RED = 0xFFC81E4F; RIPPLE = 0x1F000000;
            }
        }
        if (fluid) {
            if (isNight) {
                INK = 0xFFF1F5F9; MUTED = 0xFF94A3B8; TEAL = 0xFF2DD4BF; TEAL_DARK = 0xFF2DD4BF; ON_FILL = 0xFF04201C;
                LINE = 0xFF22252A; SURFACE = 0xFF14171A; SOFT = 0xFF14171A; TONAL = 0xFF1E2328; EDGE = 0xFF22252A; BAR = 0xFF0F1215;
                BTN = 0xFFEAE7DF; BTN_INK = 0xFF111827;
                AMBER = 0xFFF59E0B; AMBER_SOFT = 0x33F59E0B; RED = 0xFFFB7185; RIPPLE = 0x30FFFFFF;
            } else {
                INK = 0xFF111827; MUTED = 0xFF5B6472; TEAL = 0xFF0F766E; TEAL_DARK = 0xFF0F766E; ON_FILL = 0xFFFFFFFF;
                LINE = 0xFFE5E7EB; SURFACE = 0xFFFFFFFF; SOFT = 0xFFFFFFFF; TONAL = 0xFFF1F3F5; EDGE = 0xFFE5E7EB; BAR = 0xFFFFFFFF;
                BTN = 0xFF111827; BTN_INK = 0xFFFFFFFF;
                AMBER = 0xFFA84B07; AMBER_SOFT = 0xFFFEF3C7; RED = 0xFFC8173F; RIPPLE = 0x22000000;
            }
        }
        ACCENT_SOFT = fluid ? (isNight ? 0x262DD4BF : 0xFFE6F4F1) : lemon && !isNight ? 0xFFF5F27E : isNight ? 0x33FFC66B : 0x14000000;
        Glass.paint(isNight);
    }

    /** The radius of a card on a page: 20dp in Fluid Horizon, 24dp in the other colours. */
    static float cardRadius() {
        return modern ? 20f : 24f;
    }

    /** The teal pill of a main call to action (Back up now, Get started, Start my day): teal with white words, 52dp. */
    static Button cta(Context c, String text, View.OnClickListener click) {
        Button b = button(c, text, false, click);
        b.setTextColor(fluid ? 0xFFFFFFFF : ON_FILL);   // Fluid Horizon: deep teal; the other themes: their own accent
        b.setBackground(pressable(c, fluid ? 0xFF0F766E : TEAL, 0, 26, 0x40FFFFFF));
        b.setMinHeight(dp(c, 52));
        b.setMinimumHeight(dp(c, 52));
        return b;
    }

    /** Sets the colours the routine's look asks for (its theme: day, night, or by the hour). */
    static void mode(Routine r) {
        mode(Glass.night(r));
    }

    /**
     * Whether the screens are in their dark colours: yes unless the person chose White & Black, or System default while the phone is in
     * its light mode. The routine's Light / Night / Auto look dresses the wallpaper only.
     */
    static boolean nightNow(Context c) {
        systemNight = (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int k = colours(c);
        lemon = k == COLOURS_LEMON;
        fluid = k == COLOURS_FLUID;
        return k == COLOURS_GRAPHITE || (k == COLOURS_FLUID && systemNight);
    }

    /** Which colours a screen was dressed in (Dark, Light or Lemon & Black, with System default already turned into one of them). */
    static int paletteKey(Context c) {
        return colours(c);
    }

    private static final String KEY_COLOURS = "app_colours";

    /** What the person picked in Settings: Graphite & Amber, White & Black or System default. */
    static int chosenColours(Context c) {
        try {
            return pick(Store.prefs(c).getInt(KEY_COLOURS, COLOURS_FLUID));
        } catch (RuntimeException e) {
            return COLOURS_FLUID;
        }
    }

    private static int pick(int v) {
        return v == COLOURS_PAPER || v == COLOURS_SYSTEM || v == COLOURS_LEMON || v == COLOURS_GRAPHITE ? v : COLOURS_FLUID;
    }

    /** Saves the pick (the screens must then be restyled). */
    static void chooseColours(Context c, int which) {
        Store.prefs(c).edit().putInt(KEY_COLOURS, pick(which)).apply();
    }

    /** The colours in use now: the pick, with System default turned into the dark or the light one by the phone's own mode. */
    static int colours(Context c) {
        int p = chosenColours(c);
        if (p != COLOURS_SYSTEM) return p;
        return phoneNight(c) ? COLOURS_GRAPHITE : COLOURS_PAPER;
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
        a.setTheme(n ? R.style.AppNight : R.style.AppDay);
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
            // the theme sets the icons once more when the window is shown; a page dressed in the other colours says it again after that
            w.getDecorView().post(() -> Insets.bars(a, !isNight));
        } catch (RuntimeException ignored) {
            // the screen keeps the theme's own background
        }
    }

    static void screen(android.app.Activity a, Routine r) {
        screen(a, Glass.night(r));
    }

    /** The ground of a whole screen: graphite (or soft paper) with a warm glow in one corner and a quiet one in the other. */
    static Drawable ground(Context c, boolean isNight) {
        if (fluid) return new android.graphics.drawable.ColorDrawable(isNight ? 0xFF0B0C0E : 0xFFF5F6F8);   // Fluid Horizon: a flat canvas
        if (!isNight && lemon) return new android.graphics.drawable.ColorDrawable(0xFFFFFFFF);   // Lemon & Black: plain white
        int[] base = isNight ? new int[]{0xFF2E2D33, 0xFF1B1B20, 0xFF0C0C0F} : new int[]{0xFFF8F8F6, 0xFFEDEDEA, 0xFFDEDEDA};
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, base);
        float w = c.getResources().getDisplayMetrics().widthPixels;
        GradientDrawable one = glow(isNight ? 0x24FFB84D : 0xCCFFFFFF, w * 0.95f, 1f, 0f);
        GradientDrawable two = glow(isNight ? 0x14FFFFFF : 0x14000000, w * 0.9f, 0f, 1f);
        return new android.graphics.drawable.LayerDrawable(new Drawable[]{g, one, two});
    }

    private static GradientDrawable glow(int color, float radiusPx, float cx, float cy) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{color, color & 0x00FFFFFF});
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientCenter(cx, cy);
        g.setGradientRadius(radiusPx);
        return g;
    }

    /** The style of the dialogs for the mode: frosted glass, dark at night and light by day. */
    static int dialogTheme() {
        return night ? R.style.GlassDialogNight : R.style.GlassDialogDay;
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

    /** A vivid pane for what should stand out (the Pro card): amber on graphite, black on white. {@link #ON_FILL} words go on it. */
    static GradientDrawable accent(Context c, float radiusDp) {
        if (fluid) {   // Fluid Horizon: dark charcoal into deep teal, white words
            GradientDrawable f = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF111827, 0xFF0F524C});
            f.setCornerRadius(dp(c, radiusDp));
            f.setStroke(Math.max(1, dp(c, 1)), 0x662DD4BF);
            return f;
        }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                night ? new int[]{0xFFFFC66B, 0xFFF29A3A} : new int[]{0xFF2B2B2E, 0xFF050505});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), night ? 0x59FFFFFF : 0x33000000);
        return g;
    }

    /** The big title of a page. */
    static TextView display(Context c, String text, float sp, int color) {
        TextView t = label(c, text, modern ? Math.min(sp, 28) : sp, color, false);
        if (modern) {   // one title style on every page: bold, never lighter than the headings under it
            t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            t.setLetterSpacing(-0.01f);
            return t;
        }
        t.setTypeface(!night && lemon ? Typeface.create("sans-serif-medium", Typeface.BOLD) : Typeface.create("sans-serif-light", Typeface.NORMAL));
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
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setFontFeatureSettings("tnum");   // digits of one width: a clock, a countdown or a percentage does not jitter as it changes
        return t;
    }

    /** A button answers a touch by going in a little and coming back (still, when the phone's animations are off). */
    static void springy(View v) {
        android.animation.StateListAnimator s = new android.animation.StateListAnimator();
        s.addState(new int[]{android.R.attr.state_pressed, android.R.attr.state_enabled}, scaleTo(0.97f, 90));
        s.addState(new int[]{}, scaleTo(1f, 175));
        v.setStateListAnimator(s);
    }

    private static android.animation.Animator scaleTo(float to, long ms) {
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofPropertyValuesHolder((Object) null,
                android.animation.PropertyValuesHolder.ofFloat("scaleX", to), android.animation.PropertyValuesHolder.ofFloat("scaleY", to));
        a.setDuration(ms);
        a.setInterpolator(new android.view.animation.PathInterpolator(0.24f, 1f, 0.4f, 1f));
        return a;
    }

    /** The way back at the start of a page's title: a drawn arrow in a 48dp round place, in line with the title. */
    static TextView back(Context c, String says, View.OnClickListener click) {
        TextView t = new TextView(c);
        int in = dp(c, 12);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(RIPPLE),
                new android.graphics.drawable.InsetDrawable(Glyph.drawable(c, Glyph.BACK, INK, dp(c, 24)), in), box(c, 0xFFFFFFFF, 0, 24)));
        if (c.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) t.setScaleX(-1f);
        t.setContentDescription(Lang.tr(says));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(click);
        return t;
    }

    /** Primary buttons are the main pill (white on graphite, black on white); the others are glass. Both ripple when pressed. */
    static Button button(Context c, String text, boolean primary, View.OnClickListener click) {
        Button b = new Button(c);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(primary ? BTN_INK : INK);
        b.setBackground(primary ? pressable(c, BTN, 0, 26, 0x40808080) : pressable(c, TONAL, modern ? 0 : EDGE, 24, RIPPLE));
        springy(b);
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
        b.setBackground(pressable(c, SOFT, EDGE, 22, RIPPLE));
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44));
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
        TextView t = label(c, text, 13, modern ? MUTED : TEAL_DARK, false);   // a quiet heading in plain sentence case
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    /**
     * A white card for one section of a page, with its small heading and title already in it.
     * Returns the card; add the section's content to it.
     */
    static LinearLayout section(Context c, LinearLayout page, String eyebrow, String title) {
        boolean outside = modern && (title == null || title.isEmpty());   // Fluid Horizon: the small label sits above the card
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, outside ? 12 : 20), dp(c, outside ? 8 : 16), dp(c, outside ? 12 : 20), dp(c, outside ? 8 : 20));
        if (outside) {
            TextView above = eyebrow(c, eyebrow);
            above.setPadding(dp(c, 4), 0, 0, 0);
            page.addView(above, wide(c, 24));
            card.setBackground(box(c, SURFACE, 0, cardRadius()));
            animateChangesLater(card);
            page.addView(card, wide(c, 8));
            return card;
        }
        card.setBackground(box(c, SURFACE, 0, cardRadius()));
        animateChangesLater(card);
        card.addView(eyebrow(c, eyebrow));
        if (title != null && !title.isEmpty()) card.addView(label(c, title, modern ? 18 : 20, INK, true), wide(c, 4));
        page.addView(card, wide(c, 12));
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
        TextView t = label(c, "PRO", 11, AMBER, true);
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

    /** Draws a switch so that both its places can be told at a glance: a filled track when it is on, an outlined one when it is off. */
    static void glassSwitch(Switch s) {
        dressSwitch(s, TEAL, ON_FILL, MUTED);
    }

    /** The same in given colours: the track that is on, the thumb on it, and the outline and thumb of one that is off. */
    static void dressSwitch(Switch s, int on, int onThumb, int off) {
        Context c = s.getContext();
        android.graphics.drawable.StateListDrawable track = new android.graphics.drawable.StateListDrawable();
        track.addState(new int[]{android.R.attr.state_checked}, trackOf(c, on, 0));
        track.addState(new int[]{}, trackOf(c, 0, off));
        android.graphics.drawable.StateListDrawable thumb = new android.graphics.drawable.StateListDrawable();
        thumb.addState(new int[]{android.R.attr.state_checked}, thumbOf(c, onThumb, 20, true));
        thumb.addState(new int[]{}, thumbOf(c, off, 14, false));
        s.setThumbTintList(null);
        s.setTrackTintList(null);
        s.setTrackDrawable(track);
        s.setThumbDrawable(thumb);
        s.setThumbTextPadding(0);
        s.setSwitchMinWidth(dp(c, 52));
        s.setSplitTrack(false);
        s.setShowText(false);
    }

    private static Drawable trackOf(Context c, int fill, int line) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, 15));
        if (line != 0) g.setStroke(dp(c, 2), line);
        g.setSize(dp(c, 52), dp(c, 30));
        return g;
    }

    /**
     * A round thumb of {@code sizeDp}, in the half of the track (26dp) the switch gives it. It stands {@code (30 - size) / 2} from the end it
     * rests at, the same as from the top and the bottom, so it sits in the round end of the track.
     */
    private static Drawable thumbOf(Context c, int color, int sizeDp, boolean atEnd) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        int size = dp(c, sizeDp), rest = dp(c, (30 - sizeDp) / 2f), other = Math.max(0, dp(c, 26) - size - rest);
        g.setSize(size, size);
        boolean right = atEnd != (c.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL);
        android.graphics.drawable.LayerDrawable l = new android.graphics.drawable.LayerDrawable(new Drawable[]{g});
        l.setLayerInset(0, right ? other : rest, rest, right ? rest : other, rest);
        return l;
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
