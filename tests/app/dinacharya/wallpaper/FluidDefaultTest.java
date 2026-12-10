package app.dinacharya.wallpaper;

/** The one-time move of every saved look to Fluid Horizon. */
public class FluidDefaultTest {
    static int fails = 0;

    static void check(String what, boolean ok) {
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + what);
        }
    }

    public static void main(String[] a) {
        int none = 0, both = FluidDefaultRules.CHANGE_COLOURS | FluidDefaultRules.CHANGE_STYLE;
        check("a new install has nothing saved and nothing is changed", FluidDefaultRules.plan(false, -1, -1) == none);
        check("an old Graphite choice is changed", FluidDefaultRules.plan(false, 0, -1) == FluidDefaultRules.CHANGE_COLOURS);
        check("an old Simple background is changed", FluidDefaultRules.plan(false, -1, DaySky.SIMPLE) == FluidDefaultRules.CHANGE_STYLE);
        check("Day sky and Scenic are changed too", FluidDefaultRules.plan(false, -1, DaySky.DAY) == FluidDefaultRules.CHANGE_STYLE
                && FluidDefaultRules.plan(false, -1, DaySky.SCENIC) == FluidDefaultRules.CHANGE_STYLE);
        check("both old choices are changed together", FluidDefaultRules.plan(false, 1, DaySky.SIMPLE) == both);
        check("Fluid Horizon already chosen is left alone", FluidDefaultRules.plan(false, FluidDefaultRules.FLUID_COLOURS, DaySky.FLUID) == none);
        check("the sun arc look counts as Fluid Horizon and is left alone", FluidDefaultRules.plan(false, FluidDefaultRules.FLUID_COLOURS, DaySky.FLUID_SUN) == none);
        check("once done, a later choice is never touched", FluidDefaultRules.plan(true, 0, DaySky.SIMPLE) == none);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
    }
}
