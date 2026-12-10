package app.dinacharya.wallpaper;

/**
 * The rule behind {@link FluidDefault}: on the first start of this version every saved look is put to Fluid Horizon. Only the rule is
 * here, with nothing from Android, so it can be tested on its own.
 */
final class FluidDefaultRules {
    private FluidDefaultRules() {
    }

    /** The value of Fluid Horizon among the app colours (the same number as {@code Ui.COLOURS_FLUID}). */
    static final int FLUID_COLOURS = 4;
    /** {@link #plan} answers with these bits; 0 means nothing is to be written. */
    static final int CHANGE_COLOURS = 1, CHANGE_STYLE = 2;

    /**
     * @param done    whether this was already done on this phone
     * @param colours the saved colours, or -1 when none was ever saved
     * @param style   the saved background, or -1 when none was ever saved
     */
    static int plan(boolean done, int colours, int style) {
        if (done) return 0;
        int out = 0;
        if (colours >= 0 && colours != FLUID_COLOURS) out |= CHANGE_COLOURS;
        if (style >= 0 && !DaySky.isFluid(style)) out |= CHANGE_STYLE;
        return out;
    }
}
