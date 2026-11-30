package app.dinacharya.wallpaper;

/**
 * The guided walkthrough: ten steps on the app's own screens. Each step belongs to a tab, points at one place on it (named by an anchor
 * that the screen marks, see {@link MainActivity#mark}) and says in a title and a few words what that place is for. A step whose place
 * is not on the screen (the Now card when no slot is going on, say) is shown without the spotlight, so the walkthrough never stops.
 * This class holds only the steps and the way through them; {@link Walkthrough} draws them.
 */
final class WalkSteps {
    /** The tabs, in the numbers {@link MainActivity} uses. */
    static final int HOME = 0, ROUTINE = 1, INSIGHTS = 2, BACKUP = 3, SETTINGS = 4;

    /** The longest a step's words may be, so that the card never grows taller than a third of the screen. */
    static final int MAX_TITLE = 32, MAX_BODY = 190;

    static final class Step {
        final int tab;
        /** What the spotlight goes around, or null for none. */
        final String anchor;
        final String title;
        final String body;

        Step(int tab, String anchor, String title, String body) {
            this.tab = tab;
            this.anchor = anchor;
            this.title = title;
            this.body = body;
        }
    }

    static final Step[] ALL = {
            new Step(HOME, "now", "Your day, right now",
                    "The Now card is the slot you are in. Finish it early, take a Break, adjust its time, change the plan or open its to-do list."),
            new Step(ROUTINE, "startday", "One time sets the day",
                    "Pick your wake-up time and the day follows. Slots always add up to 24 hours, and Sleep gives and takes the minutes."),
            new Step(ROUTINE, "slots", "Shape the day in slots",
                    "Tap a name to rename a slot. Hold ≡ to move it, swipe left to delete it, swipe right to add one below it."),
            new Step(HOME, "change", "Change today only",
                    "Replace, Continue or Swap a slot. Your saved routine is not touched, and tomorrow starts clean."),
            new Step(ROUTINE, "routines", "A routine for each kind of day",
                    "Tap New routine to make a Weekend routine for days you choose, or a One-time routine for an exam or a trip."),
            new Step(ROUTINE, "firstslot", "Alarms that ask",
                    "Open a slot with its arrow to find its alarm switch: ring, vibrate, a silent notification or nothing. The first slot is your wake-up alarm."),
            new Step(INSIGHTS, "today", "See how the day went",
                    "Your score, time by activity type and goals. Free shows today; Pro keeps every day."),
            new Step(BACKUP, "backup", "Keep it safe",
                    "Sign in with Google to back up to a private space in your own Drive, and restore on a new phone."),
            new Step(SETTINGS, "homeapp", "Make it your home screen",
                    "Set Dinacharya as your home app here, then choose its look, app pauses and locks."),
            new Step(SETTINGS, "walkrow", "Replay it any time",
                    "This walkthrough, the tour and the Feature guide are always here in Settings. Have a good day."),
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
