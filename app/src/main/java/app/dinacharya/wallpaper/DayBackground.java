package app.dinacharya.wallpaper;

import android.content.Context;

/**
 * The phone's side of the background choice (the rules are in {@link DaySky}): which background the person chose for the schedule, and which
 * one is really shown. Simple is free and the default; Day sky and Scenic are Pro. The choice is kept with the other settings of the phone,
 * not in the routine, so a saved or shared routine is unchanged, and an ended Pro pass never changes it: the free Simple is shown until
 * the person has Pro (or a pass) again, then their choice comes back by itself.
 */
final class DayBackground {
    private DayBackground() {
    }

    /** The choice kept on the phone (a new install, and everyone who has never chosen, has Simple). */
    static int saved(Context c) {
        int v = Store.prefs(c).getInt(DaySky.K_STYLE, DaySky.DEFAULT);
        return DaySky.valid(v) ? v : DaySky.DEFAULT;
    }

    static void save(Context c, int style) {
        if (!DaySky.valid(style)) return;
        Store.prefs(c).edit().putInt(DaySky.K_STYLE, style).apply();
    }

    /** Which layout the Fluid Horizon home screen has (the timeline, or the sun arc); kept on the phone like the look. */
    static int layout(Context c) {
        int v = Store.prefs(c).getInt(SunRules.K_LAYOUT, SunRules.LAYOUT_DEFAULT);
        return SunRules.validLayout(v) ? v : SunRules.LAYOUT_DEFAULT;
    }

    static void saveLayout(Context c, int layout) {
        if (!SunRules.validLayout(layout)) return;
        Store.prefs(c).edit().putInt(SunRules.K_LAYOUT, layout).apply();
    }

    /** True when {@code style} may be used now. */
    static boolean allowed(Context c, int style) {
        return DaySky.allowed(style, Pro.has(c, DayPass.DAY_SKY), Pro.has(c, DayPass.DAY_SCENIC));
    }

    /** What is really shown: the saved choice, or Simple when it is not allowed (a pass ran out). Never throws: Simple on any trouble. */
    static int effective(Context c) {
        try {
            return DaySky.effective(saved(c), Pro.has(c, DayPass.DAY_SKY), Pro.has(c, DayPass.DAY_SCENIC));
        } catch (RuntimeException e) {
            return DaySky.DEFAULT;
        }
    }
}
