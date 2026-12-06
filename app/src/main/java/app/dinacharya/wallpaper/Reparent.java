package app.dinacharya.wallpaper;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

/**
 * Moves a view to another view group. Android refuses to add a view that still stands in a group ("The specified child already has a parent"),
 * so the view is first taken out of the group it is in now, whichever that is.
 */
final class Reparent {
    private Reparent() {
    }

    static void into(ViewGroup to, View v, ViewGroup.LayoutParams lp) {
        ViewParent from = v.getParent();
        if (from instanceof ViewGroup) ((ViewGroup) from).removeView(v);
        to.addView(v, lp);
    }
}
