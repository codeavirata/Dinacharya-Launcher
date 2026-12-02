package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The day report shown on the wallpaper from bedtime until the wake-up alarm: which screen is chosen and who may use it, when the
 * window is open, and what the screen says (the score, the day's slots, the most used apps, social media and calls).
 * Uses no Android classes, so the tests run it as it is. The drawing is in {@link SleepArt}; the phone's side is {@link SleepScreen}.
 */
public final class SleepReport {
    /** The screens: Off keeps the normal wallpaper at night, the others draw the report over a night sky. */
    public static final int OFF = 0, SKY = 1, HILLS = 2, AURORA = 3;
    /** The free screen, and the one a new install gets. */
    public static final int DEFAULT = SKY;
    public static final String[] NAMES = {"Off", "Starry sky", "Dusk hills", "Aurora"};
    /** Most apps listed under "Most used today". */
    public static final int TOP_APPS = 3;

    private SleepReport() {
    }

    /** The colours a screen is drawn in: Starry sky is Teal, Dusk hills Sunset, Aurora Ocean. */
    public static int palette(int choice) {
        return choice == HILLS ? Routine.PAL_SUNSET : choice == AURORA ? Routine.PAL_OCEAN : Routine.PAL_TEAL;
    }

    /** Off and Starry sky are free; Dusk hills needs the Sunset look (Pro or a pass for it) and Aurora the Ocean look. */
    public static boolean allowed(int choice, boolean sunsetOk, boolean oceanOk) {
        if (choice == HILLS) return sunsetOk;
        if (choice == AURORA) return oceanOk;
        return choice == OFF || choice == SKY;
    }

    /** What is really shown: the saved choice when it may be used, else the free Starry sky (a pass that ran out, or a record that is not a screen). */
    public static int effective(int saved, boolean sunsetOk, boolean oceanOk) {
        int c = saved < OFF || saved > AURORA ? DEFAULT : saved;
        return allowed(c, sunsetOk, oceanOk) ? c : DEFAULT;
    }

    /** True while the slot running now is the Sleep slot: from bedtime until the wake-up slot starts. */
    public static boolean active(Plan.DayPlan p) {
        if (p == null || p.cur < 0 || p.cur >= p.sc.slots.size()) return false;
        return p.sc.slots.get(p.cur).block.kind == Routine.SLEEP;
    }

    /** The night's sleep that is running now: when it began for the person, when it ends, and the schedule day it belongs to. */
    public static final class Run {
        public final long startMs;
        public final long endMs;
        public final String day;

        Run(long startMs, long endMs, String day) {
            this.startMs = startMs;
            this.endMs = endMs;
            this.day = day;
        }
    }

    /**
     * Which night's sleep is running now, or null when none is. The screen follows the person, not only the clock: it is up while the
     * Sleep slot of the day as it is going runs (so "Early sleep", which makes Sleep begin before its time, brings it up at once, as it
     * does the Home card and the wallpaper's poster), while the Sleep slot of the saved plan runs (the plan as before), and from the
     * moment the person answered "I am going to sleep" at the bedtime question, even when the slot before sleep was a gap that nothing
     * could be cut short at. It ends when the Sleep slot does: "Early wake" moves the next day's start to now, which makes that day
     * the running one and ends the night.
     *
     * @param saved  the saved plan of the schedule day that holds {@code nowMs} ({@link Plan#resolve})
     * @param live   the same day as it is going (the live plan); may be the same object as {@code saved}
     * @param events the history (only the "went to sleep" records are read); may be null
     */
    public static Run running(Plan.DayPlan saved, Plan.DayPlan live, List<Ev> events, long nowMs) {
        if (active(live)) return new Run(live.slotStartMs(live.cur), live.slotEndMs(live.cur), live.day.toString());
        if (active(saved)) return new Run(saved.slotStartMs(saved.cur), saved.slotEndMs(saved.cur), saved.day.toString());
        if (saved == null || events == null) return null;
        int sleep = saved.lastSleepIndex();
        if (sleep < 0 || saved.sc.slots.get(sleep).block.skipped) return null;
        long end = saved.slotEndMs(sleep);
        if (nowMs >= end) return null;
        String day = saved.day.toString();
        long from = 0L;
        for (Ev e : events) {
            if (!Ev.SLEEP.equals(e.type) || !day.equals(e.day) || e.ts > nowMs || e.ts < saved.startMs) continue;
            if (from == 0L || e.ts < from) from = e.ts;
        }
        return from == 0L ? null : new Run(from, end, day);
    }

    /** Well-known social apps, for phones where the app's own category does not say so. */
    private static final Set<String> KNOWN_SOCIAL = new HashSet<>(Arrays.asList(
            "com.whatsapp", "com.whatsapp.w4b", "com.instagram.android", "com.instagram.barcelona", "com.facebook.katana",
            "com.facebook.lite", "com.facebook.orca", "com.snapchat.android", "org.telegram.messenger", "org.telegram.messenger.web",
            "com.twitter.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.linkedin.android", "com.reddit.frontpage",
            "com.pinterest", "com.discord", "com.tumblr", "in.mohalla.sharechat", "in.mohalla.video"));

    /** True for a social app everyone knows, whatever category the phone gives it. */
    public static boolean knownSocial(String pkg) {
        return pkg != null && KNOWN_SOCIAL.contains(pkg);
    }

    /** The phone apps everyone has, for phones that do not say which app is the dialer. */
    private static final Set<String> KNOWN_DIALER = new HashSet<>(Arrays.asList(
            "com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer", "com.android.incallui"));

    /** True for a phone app: a dialer, or the screen shown during a call (its name ends in ".incallui"). */
    public static boolean knownDialer(String pkg) {
        return pkg != null && (KNOWN_DIALER.contains(pkg) || pkg.endsWith(".incallui"));
    }

    /** True for a group of the home screen that the person named for social media ("Social" or "Social media"). */
    public static boolean socialGroupName(String name) {
        if (name == null) return false;
        String n = name.trim().toLowerCase(Locale.ROOT);
        return n.equals("social") || n.equals("social media");
    }

    /** One app's time, with what the phone says about it. */
    public static final class Use {
        public final String name;
        public final long ms;
        /** The app is a social app (Android's own category, or an app in the person's Social group). */
        public final boolean social;
        /** The app is the phone app, whose time on screen stands for calls. */
        public final boolean calls;

        public Use(String name, long ms, boolean social, boolean calls) {
            this.name = Routine.clean(name);
            this.ms = ms;
            this.social = social;
            this.calls = calls;
        }
    }

    public static final class App {
        public final String name;
        public final long ms;

        App(String name, long ms) {
            this.name = name;
            this.ms = ms;
        }
    }

    /** One slot of the day on the ribbon. {@code status} is one of the {@code DayReport} statuses. */
    public static final class Seg {
        public final long startMs;
        public final long endMs;
        public final int kind;
        public final int status;

        Seg(long startMs, long endMs, int kind, int status) {
            this.startMs = startMs;
            this.endMs = endMs;
            this.kind = kind;
            this.status = status;
        }
    }

    /** Everything the screen says. A part that could not be measured is -1 (or empty) and is drawn as a dash or left out. */
    public static final class Data {
        public String day = "";
        public int score = -1, plan = -1, focus = -1, sleep = -1;
        public String grade = "";
        /** Slots by what became of them; {@link #total} counts the ones that were asked about (not "ahead" or "not tracked"). */
        public int kept, changed, off, noAnswer, total;
        public final List<Seg> segs = new ArrayList<>();
        /** The ribbon runs from the first slot to bedtime. */
        public long startMs, endMs;
        public long bedMs = -1;
        public boolean phoneKnown;
        public long phoneMs;
        public final List<App> top = new ArrayList<>();
        public long socialMs, callsMs;
        public final List<String> socialTop = new ArrayList<>();
        public String tip = "";
    }

    private static final Comparator<Use> LONGEST = new Comparator<Use>() {
        @Override
        public int compare(Use a, Use b) {
            int c = Long.compare(b.ms, a.ms);
            return c != 0 ? c : a.name.compareTo(b.name);
        }
    };

    /** Builds what the screen says from the day's report and the phone use by app (null or empty when phone use is not read). */
    public static Data build(DayReport r, List<Use> uses) {
        Data d = new Data();
        d.day = r.day;
        d.score = r.score;
        d.plan = r.planKept;
        d.focus = r.focus;
        d.sleep = r.sleep;
        d.grade = Analyzer.grade(r.score);
        d.bedMs = r.actualBedMs;
        d.tip = r.tips.isEmpty() ? "" : r.tips.get(0);
        long last = 0;
        for (DayReport.Row row : r.rows) {
            if (row.kind == Routine.SLEEP) continue;
            switch (row.status) {
                case DayReport.KEPT: d.kept++; d.total++; break;
                case DayReport.CHANGED: d.changed++; d.total++; break;
                case DayReport.SKIPPED: d.off++; d.total++; break;
                case DayReport.UNANSWERED: d.noAnswer++; d.total++; break;
                default: break;
            }
            if (row.status != DayReport.UPCOMING) last = Math.max(last, row.endMs);
        }
        d.startMs = r.startMs;
        d.endMs = d.bedMs > r.startMs ? d.bedMs : last;
        for (DayReport.Row row : r.rows) {
            if (row.kind == Routine.SLEEP || row.status == DayReport.UPCOMING) continue;
            long a = Math.max(row.startMs, d.startMs);
            long b = Math.min(row.endMs, d.endMs);
            if (b > a) d.segs.add(new Seg(a, b, row.kind, row.status));
        }
        d.phoneKnown = r.phoneKnown;
        d.phoneMs = r.phoneMs;
        if (r.phoneKnown && uses != null) {
            List<Use> shown = new ArrayList<>();
            List<Use> social = new ArrayList<>();
            for (Use u : uses) {
                if (u.ms <= 0) continue;
                if (u.calls) d.callsMs += u.ms;
                else shown.add(u);
                if (u.social) {
                    d.socialMs += u.ms;
                    social.add(u);
                }
            }
            Collections.sort(shown, LONGEST);
            Collections.sort(social, LONGEST);
            for (int i = 0; i < shown.size() && i < TOP_APPS; i++) d.top.add(new App(shown.get(i).name, shown.get(i).ms));
            for (int i = 0; i < social.size() && i < 2; i++) d.socialTop.add(social.get(i).name);
        }
        return d;
    }

    /**
     * A made-up day for the previews in Settings, so each screen can be seen before it is chosen. {@code startMs} is when the day starts
     * (6:00 in the morning); the last slot ends at 22:42, which is also when it goes to bed.
     */
    public static Data sample(String day, long startMs) {
        final long min = 60000L;
        DayReport r = new DayReport();
        r.day = day;
        r.startMs = startMs;
        // from, to (minutes after the start), kind, what became of it
        int[][] slots = {{0, 60, Routine.PERSONAL, DayReport.KEPT}, {60, 90, Routine.MEAL, DayReport.KEPT}, {90, 240, Routine.TASK, DayReport.KEPT},
                {240, 260, Routine.REST, DayReport.KEPT}, {260, 390, Routine.TASK, DayReport.CHANGED}, {390, 435, Routine.MEAL, DayReport.KEPT},
                {435, 480, Routine.REST, DayReport.SKIPPED}, {480, 660, Routine.TASK, DayReport.KEPT}, {660, 720, Routine.REST, DayReport.KEPT},
                {720, 840, Routine.TASK, DayReport.KEPT}, {840, 885, Routine.MEAL, DayReport.KEPT}, {885, 1002, Routine.PERSONAL, DayReport.KEPT}};
        for (int[] s : slots) {
            DayReport.Row row = new DayReport.Row();
            row.startMs = startMs + s[0] * min;
            row.endMs = startMs + s[1] * min;
            row.kind = s[2];
            row.status = s[3];
            r.rows.add(row);
        }
        r.actualBedMs = startMs + 1002 * min;
        r.phoneKnown = true;
        r.phoneMs = 170 * min;
        r.score = 82;
        r.planKept = 88;
        r.focus = 74;
        r.sleep = 86;
        r.tips.add("Keep the phone out of reach during Study. Most of today's phone use came after 8 pm.");
        List<Use> uses = new ArrayList<>();
        uses.add(new Use("YouTube", 58 * min, false, false));
        uses.add(new Use("WhatsApp", 41 * min, true, false));
        uses.add(new Use("Instagram", 31 * min, true, false));
        uses.add(new Use("Chrome", 14 * min, false, false));
        uses.add(new Use("Phone", 18 * min, false, true));
        return build(r, uses);
    }

    /** Phone use not in the listed apps: the rest of the day's phone time. */
    public static long otherMs(Data d) {
        long listed = 0;
        for (App a : d.top) listed += a.ms;
        return Math.max(0, d.phoneMs - listed);
    }
}
