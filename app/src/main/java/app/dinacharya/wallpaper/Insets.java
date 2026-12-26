package app.dinacharya.wallpaper;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

/**
 * Keeps screens clear of the status bar, the navigation bar and the keyboard.
 *
 * From Android 15 an app that targets it is drawn edge to edge, under the system bars, and has to
 * leave that room itself. These helpers do that, and do nothing harmful on older Android where the
 * system already leaves the room (the insets they see are then zero).
 */
final class Insets {
    /** Receives the room, in pixels, that the system bars and the keyboard take on each side. */
    interface Room {
        void set(int left, int top, int right, int bottom);
    }

    private Insets() {
    }

    /** The room taken on each side: left, top, right, bottom. */
    static int[] room(WindowInsets w) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets s = w.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            return new int[]{s.left, s.top, s.right, s.bottom};
        }
        return new int[]{w.getSystemWindowInsetLeft(), w.getSystemWindowInsetTop(),
                w.getSystemWindowInsetRight(), w.getSystemWindowInsetBottom()};
    }

    /** Tells {@code room} how much space the system takes whenever it changes (bars shown, keyboard opened). */
    @SuppressWarnings("deprecation")
    static void watch(View v, final Room room) {
        v.setOnApplyWindowInsetsListener((view, insets) -> {
            int[] r = room(insets);
            room.set(r[0], r[1], r[2], r[3]);
            return Build.VERSION.SDK_INT >= 30 ? WindowInsets.CONSUMED : insets.consumeSystemWindowInsets();
        });
        if (v.isAttachedToWindow()) v.requestApplyInsets();
        else v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {   // asked for too early, the answer never comes
            @Override
            public void onViewAttachedToWindow(View a) {
                a.requestApplyInsets();
            }

            @Override
            public void onViewDetachedFromWindow(View a) {
            }
        });
    }

    /** Pads {@code v} by that room, on top of the padding it already has. */
    static void pad(final View v) {
        final int l = v.getPaddingLeft();
        final int t = v.getPaddingTop();
        final int r = v.getPaddingRight();
        final int b = v.getPaddingBottom();
        watch(v, (left, top, right, bottom) -> v.setPadding(l + left, t + top, r + right, b + bottom));
    }

    private static final String K_BAR = "nav_bar_share";

    /**
     * Notes how high the navigation bar of the phone is (three buttons, or the thin line of the gestures), as a part of the width of the
     * screen. The wallpaper is drawn behind the bar and is not told, so it reads what the app saw last. True when it has changed.
     */
    @SuppressWarnings("deprecation")
    static boolean noteBar(Activity a) {
        try {
            View d = a.getWindow().getDecorView();
            WindowInsets w = d.getRootWindowInsets();
            int width = d.getWidth();
            if (w == null || width <= 0 || d.getHeight() <= width) return false;   // upright only: on its side the bar stands elsewhere
            int bar = Build.VERSION.SDK_INT >= 30 ? w.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom : w.getStableInsetBottom();
            float share = Math.min(0.25f, bar / (float) width);
            if (Math.abs(share - barShare(a)) <= 0.002f) return false;
            Store.prefs(a).edit().putFloat(K_BAR, share).apply();
            return true;
        } catch (RuntimeException e) {
            CrashLog.note(a, "navigation bar", e);
            return false;
        }
    }

    static float barShare(android.content.Context c) {
        try {
            return Store.prefs(c).getFloat(K_BAR, 0f);
        } catch (RuntimeException e) {
            return 0f;
        }
    }

    /**
     * The page runs under the bars of the phone. From Android 15 on every app is drawn like that and there is nothing to ask for; the bars themselves are
     * see-through by the theme (styles.xml).
     */
    @SuppressWarnings("deprecation")
    static void under(android.view.Window w) {
        if (Build.VERSION.SDK_INT >= 35) return;
        View d = w.getDecorView();
        d.setSystemUiVisibility(d.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    /** Dark icons on the light bars, as the screens are light. */
    static void lightBars(Activity a) {
        bars(a, true);
    }

    /** Dark status and navigation bar icons ({@code darkIcons}) for a light screen, or light icons for a dark one. */
    static void bars(Activity a, boolean darkIcons) {
        bars(a, darkIcons, darkIcons);
    }

    /** The same with a choice for each bar: a night sky at the top may stand over a light panel. */
    @SuppressWarnings("deprecation")
    static void bars(Activity a, boolean darkStatus, boolean darkNavigation) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = a.getWindow().getInsetsController();
                if (c != null) {
                    int both = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    c.setSystemBarsAppearance((darkStatus ? WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS : 0)
                            | (darkNavigation ? WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS : 0), both);
                }
            } else {
                View d = a.getWindow().getDecorView();
                int f = d.getSystemUiVisibility();
                f = darkStatus ? (f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                if (Build.VERSION.SDK_INT >= 26) f = darkNavigation ? (f | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (f & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                d.setSystemUiVisibility(f);
            }
        } catch (RuntimeException ignored) {
            // the icons just keep the theme's colour
        }
    }
}
