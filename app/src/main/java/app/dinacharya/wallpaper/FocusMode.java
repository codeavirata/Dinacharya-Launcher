package app.dinacharya.wallpaper;

/**
 * Strict and Zen for one slot. A slot can follow its activity type or say for itself: {@link #FOLLOW} (what the lock groups of its type
 * say), {@link #NORMAL} (neither), {@link #STRICT} (no break, no change, nothing to break or edit until the slot ends) or {@link #ZEN}
 * (strict, and the whole phone is held by the Zen Space screen). Zen lives inside strict: there is no Zen that is not strict. Both are Pro
 * (the strict locks of {@link DayPass#LOCK_STRICT}). Uses no Android classes.
 */
public final class FocusMode {
    public static final int FOLLOW = 0, NORMAL = 1, STRICT = 2, ZEN = 3;
    public static final String[] NAMES = {"Follow the activity type", "Normal", "Strict", "Strict with Zen Space"};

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

    /** What a slot is, in words for the person: "Normal", "Strict", "Strict with Zen Space" (a slot that follows says what it follows). */
    public static String describe(int mode, boolean strict, boolean zen) {
        if (clamp(mode) == FOLLOW) return zen ? "Strict with Zen Space (from its activity type)" : strict ? "Strict (from its activity type)" : "Normal";
        return NAMES[clamp(mode)];
    }
}
