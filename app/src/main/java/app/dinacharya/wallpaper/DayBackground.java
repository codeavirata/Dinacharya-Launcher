package app.dinacharya.wallpaper;

import android.content.Context;

/**
 * The phone's side of the background choice (the rules are in {@link DaySky}): which home screen the person chose for the schedule, and which
 * one is really shown. The one of the theme is the default, and it, Simple and both Fluid Horizon looks are free; Day sky and Scenic are Pro. The choice is kept with the other settings of the phone,
 * not in the routine, so a saved or shared routine is unchanged, and an ended Pro pass never changes it: the free Simple is shown until
 * the person has Pro (or a pass) again, then their choice comes back by itself.
 */
final class DayBackground {
    private DayBackground() {
    }

    /** The choice kept on the phone (a new install, and everyone who has never chosen, has the one of the theme). */
    static int saved(Context c) {
        int v = Store.prefs(c).getInt(DaySky.K_STYLE, DaySky.DEFAULT);
        return DaySky.valid(v) ? v : DaySky.DEFAULT;
    }

    static void save(Context c, int style) {
        if (!DaySky.valid(style)) return;
        Store.prefs(c).edit().putInt(DaySky.K_STYLE, style).apply();
    }

    /** True when {@code style} may be used now. */
    static boolean allowed(Context c, int style) {
        return DaySky.allowed(style, Pro.has(c, DayPass.DAY_SKY), Pro.has(c, DayPass.DAY_SCENIC));
    }

    /** Dresses {@code poster} in the home screen look in use: the one of the theme, or one of the older looks. */
    static void dress(Context c, PosterRenderer poster) {
        dress(c, poster, effective(c));
    }

    static void dress(Context c, PosterRenderer poster, int style) {
        poster.barShare = Insets.barShare(c);
        poster.sky = SkyStore.now(c, System.currentTimeMillis());
        poster.skyWords = SkyStore.text(c, poster.sky);
        if (style == DaySky.THEME) {
            int design = LookStore.design(c);
            poster.setLook(design, LookStore.dark(c), LookStore.head(design));
        } else {
            poster.setStyle(style);
        }
    }

    /** True when the look draws the slot going on as a card that can be pointed at and tapped (the themes and both Fluid Horizon looks). */
    static boolean hasCard(int style) {
        return style == DaySky.THEME || DaySky.isFluid(style);
    }

    /** What is really shown: the saved choice, or the one of the theme when it is not allowed (a pass ran out). Never throws. */
    static int effective(Context c) {
        try {
            return DaySky.effective(saved(c), Pro.has(c, DayPass.DAY_SKY), Pro.has(c, DayPass.DAY_SCENIC));
        } catch (RuntimeException e) {
            return DaySky.DEFAULT;
        }
    }
}
