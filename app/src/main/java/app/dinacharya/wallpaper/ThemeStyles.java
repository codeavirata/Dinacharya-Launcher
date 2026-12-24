package app.dinacharya.wallpaper;

/** The Android styles of Clean and Twilight in each of their colours ({@link Looks#BLUE} and on): for the pickers and dialogs the system draws. */
final class ThemeStyles {
    // Clean light, Clean dark, Twilight light, Twilight dark
    private static final int[][] DIALOG = {
            {R.style.DialogCleanLight, R.style.DialogCleanLightTeal, R.style.DialogCleanLightGreen, R.style.DialogCleanLightPurple,
                    R.style.DialogCleanLightMaroon, R.style.DialogCleanLightOrange, R.style.DialogCleanLightSlate, R.style.DialogCleanLightNavy},
            {R.style.DialogCleanDark, R.style.DialogCleanDarkTeal, R.style.DialogCleanDarkGreen, R.style.DialogCleanDarkPurple,
                    R.style.DialogCleanDarkMaroon, R.style.DialogCleanDarkOrange, R.style.DialogCleanDarkSlate, R.style.DialogCleanDarkNavy},
            {R.style.DialogTwilightLightBlue, R.style.DialogTwilightLight, R.style.DialogTwilightLightGreen, R.style.DialogTwilightLightPurple,
                    R.style.DialogTwilightLightMaroon, R.style.DialogTwilightLightOrange, R.style.DialogTwilightLightSlate, R.style.DialogTwilightLightNavy},
            {R.style.DialogTwilightDarkBlue, R.style.DialogTwilightDark, R.style.DialogTwilightDarkGreen, R.style.DialogTwilightDarkPurple,
                    R.style.DialogTwilightDarkMaroon, R.style.DialogTwilightDarkOrange, R.style.DialogTwilightDarkSlate, R.style.DialogTwilightDarkNavy}};
    private static final int[][] APP = {
            {R.style.AppCleanLight, R.style.AppCleanLightTeal, R.style.AppCleanLightGreen, R.style.AppCleanLightPurple,
                    R.style.AppCleanLightMaroon, R.style.AppCleanLightOrange, R.style.AppCleanLightSlate, R.style.AppCleanLightNavy},
            {R.style.AppCleanDark, R.style.AppCleanDarkTeal, R.style.AppCleanDarkGreen, R.style.AppCleanDarkPurple,
                    R.style.AppCleanDarkMaroon, R.style.AppCleanDarkOrange, R.style.AppCleanDarkSlate, R.style.AppCleanDarkNavy},
            {R.style.AppTwilightLightBlue, R.style.AppTwilightLight, R.style.AppTwilightLightGreen, R.style.AppTwilightLightPurple,
                    R.style.AppTwilightLightMaroon, R.style.AppTwilightLightOrange, R.style.AppTwilightLightSlate, R.style.AppTwilightLightNavy},
            {R.style.AppTwilightDarkBlue, R.style.AppTwilightDark, R.style.AppTwilightDarkGreen, R.style.AppTwilightDarkPurple,
                    R.style.AppTwilightDarkMaroon, R.style.AppTwilightDarkOrange, R.style.AppTwilightDarkSlate, R.style.AppTwilightDarkNavy}};

    private ThemeStyles() {
    }

    private static int of(int[][] table, int design, boolean dark) {
        return table[(design == Looks.TWILIGHT ? 2 : 0) + (dark ? 1 : 0)][Math.max(0, Looks.painted(design))];
    }

    /** The dialogs of Clean or Twilight, in the colour it is shown in. */
    static int dialog(int design, boolean dark) {
        return of(DIALOG, design, dark);
    }

    /** The screens of Clean or Twilight, in the colour it is shown in. */
    static int app(int design, boolean dark) {
        return of(APP, design, dark);
    }

    /** Whether a dialog style is a dark one of these (1), a light one (0), or none of them (-1). */
    static int dark(int style) {
        for (int i = 0; i < DIALOG.length; i++) for (int s : DIALOG[i]) if (s == style) return i % 2;
        return -1;
    }
}
