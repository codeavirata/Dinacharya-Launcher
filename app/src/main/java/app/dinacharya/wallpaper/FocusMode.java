package app.dinacharya.wallpaper;

/**
 * Strict and Zen for one slot. A slot can follow its activity type or say for itself: {@link #FOLLOW} (what the lock groups of its type
 * say), {@link #NORMAL} (neither), {@link #STRICT} (no break, no change, nothing to break or edit until the slot ends) or {@link #ZEN}
 * (strict, and the whole phone is held by the Zen Space screen). Zen lives inside strict: there is no Zen that is not strict. Both are Pro
 * (the strict locks of {@link DayPass#LOCK_STRICT}). Uses no Android classes.
 */
public final class FocusMode {
    public static final int FOLLOW = 0, NORMAL = 1, STRICT = 2, ZEN = 3;
    public static final String[] NAMES = {"Follow the activity type", "Normal", "Disciple mode", "Monk mode"};

    private FocusMode() {
    }

    public static int clamp(int mode) {
        return mode >= FOLLOW && mode <= ZEN ? mode : FOLLOW;
    }

    /** True when the slot is strict. {@code typeStrict}: a strict lock group holds this slot's activity type. {@code pro}: strict locks are open. */
    public static boolean strict(int mode, boolean typeStrict, boolean pro) {
        if (!pro) return false;
        switch (clamp(mode)) {
            case NORMAL:
                return false;
            case STRICT:
            case ZEN:
                return true;
            default:
                return typeStrict;
        }
    }

    /** True when the slot is held by Zen Space: it is strict, and either said so itself or its type does (a type that has Zen switched on). */
    public static boolean zen(int mode, boolean typeStrict, boolean typeZen, boolean pro) {
        if (!strict(mode, typeStrict, pro)) return false;
        switch (clamp(mode)) {
            case ZEN:
                return true;
            case STRICT:
                return false;
            default:
                return typeZen;
        }
    }

    /**
     * True when the slot lets no app open at all. Only a slot that says Disciple mode for itself does, or one whose type is held by a strict group
     * with no apps in it (that group says "Disciple mode" for the type). A strict group with apps holds its own apps and no others, and Monk mode
     * holds the phone with its own screen, for as long as a run lasts: a run that was declined or is over leaves the apps alone.
     */
    public static boolean holdsAll(int mode, LauncherConfig c, int kind, String sub) {
        if (clamp(mode) == STRICT) return true;
        if (clamp(mode) != FOLLOW || c == null || kind < 0) return false;
        String key = LauncherConfig.typeKey(kind, sub);
        String any = LauncherConfig.anyKey(kind);
        boolean empty = false;
        for (LauncherConfig.Group g : c.groups) {
            if (!g.strict || !g.during.contains(key) && !g.during.contains(any)) continue;
            if (g.zen) return false;   // the type is in Monk mode
            if (g.apps.isEmpty()) empty = true;
        }
        return empty;
    }

    /** True when a strict lock group of {@code c} holds the activity type (kind and name) of a slot. */
    public static boolean typeStrict(LauncherConfig c, int kind, String sub) {
        return c != null && has(c, kind, sub, false);
    }

    /** True when a strict lock group that holds this type has Zen Space switched on. */
    public static boolean typeZen(LauncherConfig c, int kind, String sub) {
        return c != null && has(c, kind, sub, true);
    }

    private static boolean has(LauncherConfig c, int kind, String sub, boolean needZen) {
        if (kind < 0) return false;
        String key = LauncherConfig.typeKey(kind, sub);
        String any = LauncherConfig.anyKey(kind);
        for (LauncherConfig.Group g : c.groups) {
            if (!g.strict || g.during.isEmpty()) continue;
            if (needZen && !g.zen) continue;
            if (g.during.contains(key) || g.during.contains(any)) return true;
        }
        return false;
    }

    /** What a slot is, in words for the person: "Normal", "Disciple mode", "Monk mode" (a slot that follows says what it follows). */
    public static String describe(int mode, boolean strict, boolean zen) {
        if (clamp(mode) == FOLLOW) return zen ? "Monk mode (from its activity type)" : strict ? "Disciple mode (from its activity type)" : "Normal";
        return NAMES[clamp(mode)];
    }
}
