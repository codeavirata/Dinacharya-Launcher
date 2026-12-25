package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Makes Fluid Horizon the look of every screen, once. A phone that had this app before keeps the colours and the background that were
 * saved then (Graphite & Amber, Simple, Day sky), so the dashboard, the home screen and the wallpaper could each be dressed in a
 * different look at the same time. On the first start of this version those saved choices are put to Fluid Horizon; after that they are
 * the person's own again, and Home screen look changes them as before. A new install has nothing saved and is not touched.
 */
final class FluidDefault {
    private FluidDefault() {
    }

    static final String K_DONE = "fluid_default_applied";
    /** The colours saved on the phone (see {@link Ui}); the background is {@link DaySky#K_STYLE}. */
    static final String K_COLOURS = "app_colours";

    /** Runs once per phone, before any screen is built. Never throws. */
    static void apply(Context c) {
        try {
            SharedPreferences p = Store.prefs(c);
            int change = FluidDefaultRules.plan(p.getBoolean(K_DONE, false), p.contains(K_COLOURS) ? p.getInt(K_COLOURS, -1) : -1,
                    p.contains(DaySky.K_STYLE) ? p.getInt(DaySky.K_STYLE, -1) : -1);
            SharedPreferences.Editor e = p.edit().putBoolean(K_DONE, true);
            if ((change & FluidDefaultRules.CHANGE_COLOURS) != 0) e.putInt(K_COLOURS, FluidDefaultRules.FLUID_COLOURS);
            if ((change & FluidDefaultRules.CHANGE_STYLE) != 0) e.putInt(DaySky.K_STYLE, DaySky.FLUID);
            // builds 109 and 110 had the sun arc as a layout setting; it is a look of its own now, so a phone that chose it keeps it
            if (p.contains(SunRules.OLD_LAYOUT_KEY)) {
                int look = DayBackground.saved(c);
                int moved = SunRules.fromOldLayout(look, p.getInt(SunRules.OLD_LAYOUT_KEY, 0));
                if (moved != look) e.putInt(DaySky.K_STYLE, moved);
                e.remove(SunRules.OLD_LAYOUT_KEY);
            }
            e.apply();
        } catch (RuntimeException ex) {
            CrashLog.note(c, "fluid default", ex);
        }
    }
}
