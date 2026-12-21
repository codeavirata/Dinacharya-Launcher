package app.dinacharya.wallpaper;

/**
 * When the app looks for a new version on Google Play, when it asks the person to take it, and what the Settings row says. Google Play
 * does the downloading and installing (in-app updates); this only decides the timing so the app is quiet: it looks at most every
 * {@link #CHECK_EVERY_MS}, asks at most once in {@link #ASK_EVERY_MS} and at most {@link #MAX_ASKS} times for one version (Google Play's
 * own automatic updates carry on after that), and never in the middle of a Monk mode run or an alarm. Only an update that the developer
 * marked as critical in the Play Console (priority 5) is asked for every time, as a full-screen update. Uses no Android classes.
 */
public final class UpdateRules {
    public static final long CHECK_EVERY_MS = 6L * 60 * 60 * 1000;
    public static final long ASK_EVERY_MS = 2L * 24 * 60 * 60 * 1000;
    public static final int MAX_ASKS = 3;
    public static final int CRITICAL_PRIORITY = 5;

    public static final int FLEXIBLE = 0, IMMEDIATE = 1;
    public static final int R_NONE = 0, R_CURRENT = 1, R_AVAILABLE = 2, R_DOWNLOADED = 3, R_NOT_PLAY = 4;

    private static final String MAGIC = "DINAUPD1";

    /** What the app remembers between looks. */
    public static final class State {
        /** When Google Play was last asked (0: never). */
        public long lastCheck;
        /** When the person was last offered an update (0: never). */
        public long lastAsk;
        /** The version that was offered, and how many times. */
        public int askedVersion;
        public int askedCount;
        /** What the last look found: one of the R_ values. */
        public int result;

        public String serialize() {
            return MAGIC + "\t" + lastCheck + "\t" + lastAsk + "\t" + askedVersion + "\t" + askedCount + "\t" + result;
        }

        public static State parse(String s) {
            State st = new State();
            if (s == null) return st;
            String[] f = s.split("\t", -1);
            if (f.length < 6 || !MAGIC.equals(f[0])) return st;
            try {
                st.lastCheck = Long.parseLong(f[1]);
                st.lastAsk = Long.parseLong(f[2]);
                st.askedVersion = Integer.parseInt(f[3]);
                st.askedCount = Integer.parseInt(f[4]);
                int r = Integer.parseInt(f[5]);
                st.result = r >= R_NONE && r <= R_NOT_PLAY ? r : R_NONE;
            } catch (NumberFormatException e) {
                return new State();
            }
            return st;
        }
    }

    private UpdateRules() {
    }

    /** True when Google Play should be asked now. A look "in the future" (the phone's clock was set back) counts as old. */
    public static boolean checkDue(State s, long nowMs) {
        if (s.lastCheck <= 0 || s.lastCheck > nowMs) return true;
        return nowMs - s.lastCheck >= CHECK_EVERY_MS;
    }

    /** Full-screen only for a critical update; everything else downloads in the background. */
    public static int kind(int priority) {
        return priority >= CRITICAL_PRIORITY ? IMMEDIATE : FLEXIBLE;
    }

    /** True when the person should be offered the new version {@code versionCode} now. */
    public static boolean askDue(State s, long nowMs, int versionCode, int priority) {
        if (priority >= CRITICAL_PRIORITY) return true;
        if (s.askedVersion == versionCode && s.askedCount >= MAX_ASKS) return false;
        if (s.lastAsk <= 0 || s.lastAsk > nowMs) return true;
        return nowMs - s.lastAsk >= ASK_EVERY_MS;
    }

    /** Notes that the person was offered {@code versionCode}. */
    public static void asked(State s, long nowMs, int versionCode) {
        if (s.askedVersion != versionCode) {
            s.askedVersion = versionCode;
            s.askedCount = 0;
        }
        s.askedCount++;
        s.lastAsk = nowMs;
    }

    /** True when a downloaded update may be finished (the app restarts) right now. It never is during Monk mode or an alarm. */
    public static boolean finishNow(boolean downloaded, boolean monkLive, boolean ringing) {
        return downloaded && !monkLive && !ringing;
    }

    /** The short words on the Settings row for what the last look found. */
    public static String label(int result) {
        switch (result) {
            case R_CURRENT: return "Up to date";
            case R_AVAILABLE: return "Update found";
            case R_DOWNLOADED: return "Ready to install";
            case R_NOT_PLAY: return "From Google Play";
            default: return "Check now";
        }
    }
}
