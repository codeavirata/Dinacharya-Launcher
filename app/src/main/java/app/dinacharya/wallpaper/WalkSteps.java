package app.dinacharya.wallpaper;

/**
 * The guided walkthrough: fourteen steps over the app's own screens. Each step belongs to a surface (the dashboard with one of its tabs, the
 * home screen, or the list of all apps), points at one place on it (named by an anchor that the screen marks, see {@link MainActivity#mark}),
 * shows with a finger the gesture that place is used with, and says in a title and a few words what it is for. A step whose place is not on
 * the screen (the slot going on, when no slot is) is shown without the spotlight, so the walkthrough never stops. This class holds only the
 * steps and the way through them; {@link GuideOverlay} draws them.
 */
final class WalkSteps {
    /** The tabs of the dashboard, in the numbers {@link MainActivity} uses. */
    static final int HOME = 0, ROUTINE = 1, INSIGHTS = 2, BACKUP = 3, SETTINGS = 4;

    /** Where a step is shown: on the dashboard, on the home screen, or on the list of all apps (the last two belong to the launcher). */
    static final int ON_DASHBOARD = 0, ON_HOME = 1, ON_DRAWER = 2;

    /** The longest a step's words may be, so that the card keeps to two or three lines of text and never covers much of the screen. */
    static final int MAX_TITLE = 32, MAX_BODY = 125;

    /** What the walkthrough was started from: the step to begin at, sent between the dashboard and the home screen. */
    static final String EXTRA_STEP = "guide_step";

    static final class Step {
        final int surface;
        /** The dashboard tab (only for a step on the dashboard). */
        final int tab;
        /** What the spotlight goes around, or null for none. */
        final String anchor;
        /** The gesture the finger shows: one of the {@link GestureMotion} modes. */
        final int gesture;
        final String title;
        final String body;

        Step(int surface, int tab, String anchor, int gesture, String title, String body) {
            this.surface = surface;
            this.tab = tab;
            this.anchor = anchor;
            this.gesture = gesture;
            this.title = title;
            this.body = body;
        }

        /** Whether the launcher, not the dashboard, shows this step. */
        boolean onLauncher() {
            return surface != ON_DASHBOARD;
        }
    }

    static final Step[] ALL = {
            new Step(ON_DASHBOARD, HOME, "now", GestureMotion.TAP, "Your day, right now",
                    "The Now card is the slot you are in. Use its buttons to finish early, take a break or adjust the time."),
            new Step(ON_DASHBOARD, HOME, "change", GestureMotion.TAP, "Change today only",
                    "Replace, Continue or Swap a slot. Your saved routine stays as it is, and tomorrow starts clean."),
            new Step(ON_DASHBOARD, ROUTINE, "startday", GestureMotion.TAP, "One time sets the day",
                    "Pick your wake-up time and the day follows. Slots always add up to 24 hours."),
            new Step(ON_DASHBOARD, ROUTINE, "routines", GestureMotion.TAP, "A routine for each kind of day",
                    "Make a Weekend routine for days you choose, or a One-time routine for an exam or a trip."),
            new Step(ON_DASHBOARD, ROUTINE, "firstslot", GestureMotion.SWIPE_RIGHT, "Swipe right to add a slot",
                    "Swipe a slot to the right to add one below it. Swipe left to delete it, tap its name to rename it."),
            new Step(ON_DASHBOARD, ROUTINE, "grip", GestureMotion.HOLD_AND_DRAG, "Hold and drag to reorder",
                    "Press and hold the grip, then drag the slot up or down to move it. The times follow."),
            new Step(ON_DASHBOARD, ROUTINE, "alarm", GestureMotion.TAP, "Alarms that ask",
                    "Each slot has an alarm switch: ring, vibrate, a silent notification or nothing. The first one wakes you."),
            new Step(ON_DASHBOARD, INSIGHTS, "today", GestureMotion.TAP, "See how the day went",
                    "Your score, time by activity type and goals. Free shows today; Pro keeps every day."),
            new Step(ON_DASHBOARD, BACKUP, "backup", GestureMotion.TAP, "Keep it safe",
                    "Sign in with Google to back up to a private space in your own Drive, and restore on a new phone."),
            new Step(ON_DASHBOARD, SETTINGS, "homeapp", GestureMotion.TAP, "Make it your home screen",
                    "Set Dinacharya as your home app here, then choose its look, app pauses and locks."),
            new Step(ON_DASHBOARD, SETTINGS, "walkrow", GestureMotion.TAP, "Replay it any time",
                    "This walkthrough is always in Settings, under General. Next, the home screen."),
            new Step(ON_HOME, -1, "slot", GestureMotion.SWIPE_RIGHT, "Swipe right on your slot",
                    "Swipe right on the slot that is going on, or hold it, for its quick card: finish, break, change plan, to-dos."),
            new Step(ON_DRAWER, -1, "wave", GestureMotion.DRAG_VERTICAL, "Slide along the A–Z wave",
                    "Swipe up on the home screen for all apps. Slide up and down the letters to jump to any app."),
            new Step(ON_DRAWER, -1, "search", GestureMotion.TAP, "Search at your thumb",
                    "Type a few letters to find an app. Replay this walkthrough in Settings, under General."),
    };

    private WalkSteps() {
    }

    static int count() {
        return ALL.length;
    }

    static Step at(int i) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, i))];
    }

    /** The step after {@code i}, or -1 when {@code i} is the last one. */
    static int next(int i) {
        return i + 1 < ALL.length ? i + 1 : -1;
    }

    /** The step before {@code i}; the first step has none before it and stays. */
    static int prev(int i) {
        return Math.max(0, i - 1);
    }

    static boolean first(int i) {
        return i <= 0;
    }

    static boolean last(int i) {
        return i >= ALL.length - 1;
    }
}
