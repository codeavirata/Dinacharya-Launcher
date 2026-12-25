package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

/** The theme the person chose (see {@link Looks}), as it is kept on the phone, and the typeface that goes with it. */
final class LookStore {
    static final String K_DESIGN = "look_design", K_MODE = "look_mode", K_KEPT = "look_kept", K_NEWS = "look_news";
    /** The colour chosen for Clean and for Twilight: this and the number of the theme. */
    static final String K_COLOUR = "look_colour_";
    static final String BACKUP_FILE = "prefs/look.txt";

    private static Typeface poppins, poppinsText, poppinsBold;

    private LookStore() {
    }

    /**
     * Once, before any screen: someone who has the app set up already moves to Twilight (the theme closest to the look they had) in the light
     * or dark they had, keeps it for good, and is told about the themes one time. A new install begins with Clean.
     */
    static void begin(Context c) {
        try {
            SharedPreferences p = Store.prefs(c);
            if (!p.contains(K_DESIGN)) {
                SharedPreferences.Editor e = p.edit();
                if (p.getBoolean(SetupActivity.PREF_SETUP_DONE, false)) {
                    e.putInt(K_DESIGN, Looks.TWILIGHT).putInt(K_MODE, Looks.modeFromOld(p.getInt("app_colours", 4))).putBoolean(K_KEPT, true).putBoolean(K_NEWS, true);
                    if (!p.contains(DaySky.K_STYLE)) e.putInt(DaySky.K_STYLE, DaySky.FLUID);   // the home screen they had stays the one they see
                } else {
                    e.putInt(K_DESIGN, Looks.DEFAULT).putInt(K_MODE, Looks.AUTO);
                }
                e.apply();
            }
        } catch (RuntimeException e) {
            CrashLog.note(c, "themes start", e);
        }
    }

    static int saved(Context c) {
        try {
            int d = Store.prefs(c).getInt(K_DESIGN, Looks.DEFAULT);
            return Looks.valid(d) ? d : Looks.DEFAULT;
        } catch (RuntimeException e) {
            return Looks.DEFAULT;
        }
    }

    static int mode(Context c) {
        try {
            return Looks.mode(Store.prefs(c).getInt(K_MODE, Looks.AUTO));
        } catch (RuntimeException e) {
            return Looks.AUTO;
        }
    }

    static boolean kept(Context c) {
        return Store.prefs(c).getBoolean(K_KEPT, false);
    }

    static boolean allowed(Context c, int design) {
        return Looks.allowed(design, design != Looks.DEFAULT && Pro.has(c, Looks.item(design)), kept(c));
    }

    /** The colour chosen for a theme, or -1 for its own. */
    static int savedColour(Context c, int design) {
        try {
            int k = Store.prefs(c).getInt(K_COLOUR + design, -1);
            return Looks.validColour(k) ? k : -1;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    static boolean colourAllowed(Context c, int design, int colour) {
        return Looks.freeColour(design, colour) || Pro.has(c, DayPass.THEME_COLOURS);
    }

    /** The colour a theme is shown in now; -1 for one that has only its own colours. */
    static int colour(Context c, int design) {
        int k = savedColour(c, design);
        return k < 0 || Looks.freeColour(design, k) ? Looks.effectiveColour(design, k, true) : Looks.effectiveColour(design, k, Pro.has(c, DayPass.THEME_COLOURS));
    }

    static void chooseColour(Context c, int design, int colour) {
        if (!Looks.colourful(design)) return;
        Store.prefs(c).edit().putInt(K_COLOUR + design, colour).apply();
        paint(c);
        DriveJob.changedSoon(c);
    }

    /** Puts Clean and Twilight in the colours chosen for them. */
    private static void paint(Context c) {
        Looks.paint(Looks.CLEAN, colour(c, Looks.CLEAN));
        Looks.paint(Looks.TWILIGHT, colour(c, Looks.TWILIGHT));
    }

    /** The theme that is shown now, with its colour made ready. Never throws. */
    static int design(Context c) {
        try {
            paint(c);
            int d = saved(c);
            if (d == Looks.DEFAULT) return d;
            return Looks.effective(d, Pro.has(c, Looks.item(d)), kept(c));
        } catch (RuntimeException e) {
            return Looks.DEFAULT;
        }
    }

    /** Whether the app and the home screen, whatever its look, are in their dark form now. */
    static boolean dark(Context c) {
        return dark(c, mode(c));
    }

    static boolean dark(Context c, int mode) {
        return Looks.dark(mode, mode == Looks.AUTO && (Ui.phoneNight(c) || evening(c)));
    }

    private static final class Evening {
        final long minute;
        final boolean on;

        Evening(long minute, boolean on) {
            this.minute = minute;
            this.on = on;
        }
    }

    /** The last answer, which holds for the minute it was given in: it is asked for with every frame of the home screen. */
    private static volatile Evening evening;

    /** The day was changed: look again. */
    static void forgetEvening() {
        evening = null;
    }

    /** Whether the person's day is in its last hour before Sleep, or in Sleep. Minimalist only has no day, so there it is never. */
    private static boolean evening(Context c) {
        long now = System.currentTimeMillis();
        Evening e = evening;
        if (e != null && e.minute == now / 60000L) return e.on;
        boolean on = false;
        try {
            if (Store.prefs(c).getBoolean(SetupActivity.PREF_SETUP_DONE, false) && Modes.get(c) != AppMode.SIMPLE) {
                Plan.DayPlan p = Store.livePlanNow(c, Store.load(c), now);
                on = Looks.evening(p.sc.hasSleep, p.tt, p.sc.bedStart);
            }
        } catch (RuntimeException x) {
            CrashLog.note(c, "evening", x);
        }
        evening = new Evening(now / 60000L, on);
        return on;
    }

    /** Light, dark or automatic, for the app and the home screen together; the theme stays. */
    static void setMode(Context c, int mode) {
        Store.prefs(c).edit().putInt(K_MODE, Looks.mode(mode)).apply();
        DriveJob.changedSoon(c);
    }

    static Looks.Tok tok(Context c) {
        return Looks.tok(design(c), dark(c));
    }

    static void choose(Context c, int design, int mode) {
        Store.prefs(c).edit().putInt(K_DESIGN, Looks.valid(design) ? design : Looks.DEFAULT).putInt(K_MODE, Looks.mode(mode)).putBoolean(K_NEWS, false).apply();
        DriveJob.changedSoon(c);
    }

    /** True while someone who had the app before the themes has not been told about them. */
    static boolean news(Context c) {
        return Store.prefs(c).getBoolean(K_NEWS, false);
    }

    static void told(Context c) {
        Store.prefs(c).edit().putBoolean(K_NEWS, false).apply();
    }

    /** Reads the typeface of Sunrise from the app's own files; without it the phone's own is used. */
    static void loadType(Context c) {
        try {
            poppins = Typeface.createFromAsset(c.getAssets(), "fonts/Poppins-Medium.ttf");
            poppinsText = Typeface.createFromAsset(c.getAssets(), "fonts/Poppins-Regular.ttf");
            poppinsBold = Typeface.createFromAsset(c.getAssets(), "fonts/Poppins-SemiBold.ttf");
        } catch (RuntimeException e) {
            CrashLog.note(c, "typeface", e);
        }
    }

    /** The typeface of ordinary words in a theme, plain or a little heavier: Poppins in Sunrise, the phone's own in the others. */
    static Typeface words(int design, boolean medium) {
        if (Looks.sun(design)) {
            Typeface t = medium ? poppins : poppinsText;
            if (t != null) return t;
        }
        return Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL);
    }

    /** The heaviest of a theme, for the one name a screen is about. */
    static Typeface strong(int design) {
        if (Looks.sun(design) && poppinsBold != null) return poppinsBold;
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    /** The typeface of headings and large numbers in a theme: Poppins in Sunrise, the phone's own in Clean, and its light one in Twilight. */
    static Typeface head(int design) {
        if (Looks.sun(design)) return poppins != null ? poppins : Typeface.create("sans-serif-medium", Typeface.NORMAL);
        return Typeface.create(design == Looks.TWILIGHT ? "sans-serif-light" : "sans-serif", Typeface.NORMAL);
    }
}
