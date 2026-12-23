package app.dinacharya.wallpaper;

import android.content.Context;

/** The colours of the list of all apps, the lock and pause screens and the dialogs over the home screen: those of the theme in use. */
final class LauncherTheme {
    /** True when the screen is dark (so its text is light and the dialogs are dark). */
    final boolean dark;
    /** The theme it belongs to (one of {@link Looks}), and all its colours. */
    final int design;
    final Looks.Tok tok;
    final int bg;
    final int text;
    final int muted;
    final int accent;

    private LauncherTheme(int design, boolean dark) {
        this.design = design;
        this.dark = dark;
        tok = Looks.tok(design, dark);
        bg = tok.bg;
        text = tok.ink;
        muted = tok.muted;
        accent = tok.accent;
    }

    static LauncherTheme of(Context c, LauncherConfig cfg) {
        // Auto follows the light or dark of the app; Dark and Light are the choice made for the list of apps and the pause screen alone
        boolean dark = cfg != null && cfg.theme == LauncherConfig.THEME_DARK || (cfg == null || cfg.theme != LauncherConfig.THEME_LIGHT) && LookStore.dark(c);
        return new LauncherTheme(LookStore.design(c), dark);
    }

    /** The background colour with the given opacity (0 to 255), for the see-through screens over the poster. */
    int scrim(int alpha) {
        return (bg & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    /** The dialog theme to use so dialogs match the screen. */
    int dialog() {
        return Ui.dialogTheme(design, dark);
    }
}
