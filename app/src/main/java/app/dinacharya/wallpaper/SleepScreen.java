package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.telecom.TelecomManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The phone's side of the sleep-time day report (the rules and the figures are in {@link SleepReport}, the drawing in {@link SleepArt}):
 * which screen the person chose, whether the Sleep slot is running now, and the day's figures, read in the background and kept for the
 * wallpaper, which draws every minute and cannot wait for the phone's usage records.
 */
final class SleepScreen {
    /** Where the choice is kept: with the other settings of the phone, not in the routine (so a backup of a routine is unchanged). */
    static final String K_CHOICE = "sleep_screen";
    /** How long the day's figures are good for while the screen is up. At night the phone is hardly used, so they change slowly. */
    private static final long FRESH_MS = 10 * 60000L;
    /** After a failed read, when to try again. */
    private static final long RETRY_MS = 2 * 60000L;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sleep-report");
        t.setDaemon(true);
        return t;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicBoolean BUSY = new AtomicBoolean();

    private static volatile SleepReport.Data last;
    private static volatile long lastAt;

    private SleepScreen() {
    }

    // ------------------------------------------------------------------ the choice

    /** The choice kept on the phone (a new install has the free Starry sky). */
    static int saved(Context c) {
        return Store.prefs(c).getInt(K_CHOICE, SleepReport.DEFAULT);
    }

    static void save(Context c, int choice) {
        Store.prefs(c).edit().putInt(K_CHOICE, choice).apply();
    }

    /** True when screen {@code choice} may be used now: Off and Starry sky always, Dusk hills with the Sunset look, Aurora with the Ocean look. */
    static boolean allowed(Context c, int choice) {
        return SleepReport.allowed(choice, Pro.hasLook(c, Routine.PAL_SUNSET), Pro.hasLook(c, Routine.PAL_OCEAN));
    }

    /** What is really shown: the saved choice, or the free Starry sky when a pass for the saved one has run out. */
    static int effective(Context c) {
        return SleepReport.effective(saved(c), Pro.hasLook(c, Routine.PAL_SUNSET), Pro.hasLook(c, Routine.PAL_OCEAN));
    }

    // ------------------------------------------------------------------ the window

    /** The sleep screen to show right now: which screen, until when, and the routine's own settings for the clock and the times. */
    static final class Window {
        final int choice;
        final long startMs;
        /** The wake-up: where the Sleep slot ends. */
        final long endMs;
        /** The day the report is for. */
        final String day;
        final boolean clock;
        final boolean h24;
        final boolean alarmOn;

        Window(int choice, long startMs, long endMs, String day, boolean clock, boolean h24, boolean alarmOn) {
            this.choice = choice;
            this.startMs = startMs;
            this.endMs = endMs;
            this.day = day;
            this.clock = clock;
            this.h24 = h24;
            this.alarmOn = alarmOn;
        }
    }

    /** The screen to draw now, or null when the normal wallpaper is the right one (Off chosen, or the Sleep slot is not running). */
    static Window now(Context c, long now) {
        int choice = effective(c);
        if (choice == SleepReport.OFF) return null;
        Routine base = Store.load(c);
        Plan.DayPlan saved = Plan.resolve(base, Store.overrides(c, base), now, Store.zone());
        // The day as it is going, like the Home card and the poster read it: "Early sleep" makes Sleep begin now, not at its planned time.
        Plan.DayPlan live = Store.livePlan(c, base, saved, now);
        java.util.List<Ev> events = null;
        try {
            events = Store.history(c).events();
        } catch (RuntimeException e) {
            CrashLog.note(c, "sleep screen history", e);
        }
        SleepReport.Run run = SleepReport.running(saved, live, events, now);
        if (run == null) return null;
        return new Window(choice, run.startMs, run.endMs, run.day, base.showClock, base.fmt24, base.alarmOn);
    }

    /** True when a tap on the home screen should open the day's report: the sleep screen is up behind it right now. */
    static boolean reportOnTap(Context c) {
        try {
            if ((WallpaperSetup.where(c) & WallpaperSetup.HOME) == 0) return false;
            return now(c, System.currentTimeMillis()) != null;
        } catch (RuntimeException e) {
            CrashLog.note(c, "sleep report tap", e);
            return false;
        }
    }

    /** False when the person turned animations off in Android, or the phone is saving power: the screen is then drawn still. */
    static boolean animates(Context c) {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isPowerSaveMode()) return false;
            return Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f;
        } catch (RuntimeException e) {
            return true;
        }
    }

    // ------------------------------------------------------------------ the figures

    /** The latest figures for {@code day}, or null when none have been read yet. */
    static SleepReport.Data data(String day) {
        SleepReport.Data d = last;
        return d != null && day != null && day.equals(d.day) ? d : null;
    }

    /**
     * Reads the day's figures in the background when they are missing or old, and runs {@code onDone} on the main thread when there are
     * new ones. Needs the Usage access permission for the apps, social media and calls; without it the report still has the rest.
     */
    static void refresh(Context context, final String day, final Runnable onDone) {
        final Context c = context.getApplicationContext();
        long now = System.currentTimeMillis();
        SleepReport.Data d = last;
        if (d != null && d.day.equals(day) && now - lastAt < FRESH_MS) return;
        if (!BUSY.compareAndSet(false, true)) return;
        WORKER.execute(() -> {
            boolean changed = false;
            try {
                last = compute(c);
                lastAt = System.currentTimeMillis();
                changed = true;
            } catch (RuntimeException e) {
                CrashLog.note(c, "sleep report", e);
                lastAt = System.currentTimeMillis() - FRESH_MS + RETRY_MS;
            } finally {
                BUSY.set(false);
            }
            if (changed && onDone != null) MAIN.post(onDone);
        });
    }

    /** Today's report, with the phone use by app. Does file and usage work, so never on the main thread. */
    private static SleepReport.Data compute(Context c) {
        DayReport r = DayCloser.today(c);
        List<SleepReport.Use> uses = null;
        if (r.phoneKnown) {
            long to = Math.min(System.currentTimeMillis(), r.endMs > r.startMs ? r.endMs : Long.MAX_VALUE);
            UsageDetail u = ScreenTime.detail(c, r.startMs, to);
            if (u != null) uses = uses(c, u);
        }
        return SleepReport.build(r, uses);
    }

    /** The apps used in the day, each with its time, whether it is a social app, and whether it is the phone app. */
    private static List<SleepReport.Use> uses(Context c, UsageDetail u) {
        PackageManager pm = c.getPackageManager();
        Set<String> groupSocial = socialGroupPackages(c);
        Set<String> dialers = dialerPackages(pm, c);
        // One line for each name; every phone app (the dialer, the in-call screen) is one line for calls.
        Map<String, long[]> sum = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        for (Map.Entry<String, List<long[]>> en : u.pkgIntervals.entrySet()) {
            String pkg = en.getKey();
            long ms = 0;
            for (long[] iv : en.getValue()) ms += Math.max(0, iv[1] - iv[0]);
            if (ms <= 0) continue;
            boolean calls = dialers.contains(pkg) || SleepReport.knownDialer(pkg);
            String label = u.pkgNames.get(pkg);
            if (label == null || label.isEmpty()) label = pkg;
            String key = calls ? "\u0000calls" : label;
            long[] s = sum.get(key);
            if (s == null) {
                s = new long[3];
                sum.put(key, s);
                names.put(key, calls ? Lang.tr("Phone") : label);
            }
            s[0] += ms;
            if (!calls && isSocial(pm, pkg, groupSocial)) s[1] = 1;
            if (calls) s[2] = 1;
        }
        List<SleepReport.Use> out = new ArrayList<>();
        for (Map.Entry<String, long[]> en : sum.entrySet()) {
            long[] s = en.getValue();
            out.add(new SleepReport.Use(names.get(en.getKey()), s[0], s[1] == 1, s[2] == 1));
        }
        return out;
    }

    @SuppressWarnings("deprecation")
    private static boolean isSocial(PackageManager pm, String pkg, Set<String> groupSocial) {
        if (SleepReport.knownSocial(pkg) || groupSocial.contains(pkg)) return true;
        try {
            return pm.getApplicationInfo(pkg, 0).category == ApplicationInfo.CATEGORY_SOCIAL;
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return false;   // not visible to this app: then it is not counted as social
        }
    }

    /** The apps in the person's own Social group on the home screen. */
    private static Set<String> socialGroupPackages(Context c) {
        Set<String> s = new HashSet<>();
        try {
            LauncherConfig cfg = LauncherStore.load(c);
            for (LauncherConfig.Group g : cfg.groups) {
                if (!SleepReport.socialGroupName(g.name)) continue;
                for (String key : g.apps) {
                    String p = AppKey.pkg(key);
                    if (!p.isEmpty()) s.add(p);
                }
            }
        } catch (RuntimeException e) {
            CrashLog.note(c, "sleep report groups", e);
        }
        return s;
    }

    /** The phone app: the one Android calls the default dialer, and the one that opens for a dial. */
    private static Set<String> dialerPackages(PackageManager pm, Context c) {
        Set<String> s = new HashSet<>();
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            String d = tm == null ? null : tm.getDefaultDialerPackage();
            if (d != null) s.add(d);
        } catch (RuntimeException ignored) {
            // the known phone apps below still count
        }
        try {
            ResolveInfo ri = pm.resolveActivity(new Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName != null && !"android".equals(ri.activityInfo.packageName)) {
                s.add(ri.activityInfo.packageName);
            }
        } catch (RuntimeException ignored) {
            // as above
        }
        return s;
    }
}
