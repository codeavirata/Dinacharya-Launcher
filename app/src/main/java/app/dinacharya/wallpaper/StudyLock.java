package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;

import java.util.HashSet;
import java.util.Set;

/**
 * The phone while the study timer runs: only the timer, calls and the apps the person allowed. Everything else is sent back to the timer, and the
 * timer stops for as long as something else is open. It can be broken at any time: a pause or the end of the timer opens the phone. It needs the
 * same two permissions as the strong lock, whose watcher ({@link GuardService}) does the work; without them the timer still stops when it is left
 * ({@link StudyActivity}). It also counts how long other apps were open meanwhile; which apps these were is not kept.
 */
final class StudyLock {
    private static final String ALLOWED = "study_lock_apps", UNTIL = "study_lock_until";
    static final int MOST_APPS = 40;

    private StudyLock() {
    }

    private static SharedPreferences p(Context c) {
        return Store.prefs(c);
    }

    static boolean may(Context c) {
        return StrongMode.hasUsage(c) && StrongMode.hasOverlay(c);
    }

    static Set<String> allowed(Context c) {
        return new HashSet<>(p(c).getStringSet(ALLOWED, new HashSet<>()));
    }

    static void allow(Context c, Set<String> packages) {
        p(c).edit().putStringSet(ALLOWED, new HashSet<>(packages)).apply();
    }

    /** What may be open now besides calls: the apps the person allowed, and none of them while a slot in Disciple mode is going on. */
    static Set<String> allowedNow(Context c) {
        return Strict.allNow(c) ? new HashSet<>() : allowed(c);
    }

    /** The timer began, stopped or was paused: the watcher starts or stops with it. A timer that was only left still holds the phone for a while. */
    static void follow(Context c, StudyData d) {
        long left = StudyStore.leftAt(c), until = d.running == null ? 0 : !d.paused() ? d.endsAt() : left > 0 ? left + StudyStore.LEFT_MS : 0;
        if (p(c).getLong(UNTIL, 0) != until) p(c).edit().putLong(UNTIL, until).apply();
        StrongMode.ensure(c);
    }

    /** One of the app's own screens came to the front while the timer runs: only the timer, an alarm and the lock screens may. */
    static void keep(Activity a) {
        if (a instanceof StudyActivity && ((StudyActivity) a).isTimer() || a instanceof ZenActivity || a instanceof AlarmActivity || a instanceof GuardActivity) return;
        if (!holds(a) || ZenStore.running(a)) return;
        a.startActivity(timer(a));
    }

    static Intent timer(Context c) {
        return new Intent(c, StudyActivity.class).putExtra(StudyActivity.EXTRA_PAGE, StudyActivity.TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION);
    }

    /** The system's own screens that may come up over the timer: the Settings are not among them. */
    static boolean system(String pkg) {
        return !"com.android.settings".equals(pkg) && GuardRules.alwaysSafe().contains(pkg);
    }

    /** Whether other apps are held now. Cheap: it is asked a few times a second. */
    static boolean holds(Context c) {
        return p(c).getLong(UNTIL, 0) > System.currentTimeMillis();
    }

    static boolean wants(Context c) {
        return holds(c) && may(c);
    }

    /** One permission after the other, each explained first; {@link StrongMode#afterReturn} goes on with the second. */
    static void ask(Activity a) {
        if (!may(a)) StrongMode.askBoth(a);
    }

    /** What never counts as another app: this one, the home screens, the phone, the system's own screens, the keyboard and what was allowed. */
    private static Set<String> own(Context c) {
        Set<String> s = GuardRules.alwaysSafe();
        s.addAll(allowed(c));
        s.add(c.getPackageName());
        try {
            PackageManager pm = c.getPackageManager();
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)) if (r.activityInfo != null) s.add(r.activityInfo.packageName);
            ResolveInfo dial = pm.resolveActivity(new Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY);
            if (dial != null && dial.activityInfo != null) s.add(dial.activityInfo.packageName);
            String keys = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            if (keys != null && keys.contains("/")) s.add(keys.substring(0, keys.indexOf('/')));
        } catch (RuntimeException e) {
            CrashLog.note(c, "study lock own", e);
        }
        return s;
    }

    /** Seconds in which other apps were open between two times, or -1 when the phone may not tell. Not on the main thread. */
    static int away(Context c, long from, long to) {
        if (to <= from || !StrongMode.hasUsage(c)) return -1;
        UsageDetail d = ScreenTime.detail(c, from, to);
        if (d == null) return -1;
        Set<String> own = own(c);
        long ms = 0;
        for (java.util.Map.Entry<String, java.util.List<long[]>> e : d.pkgIntervals.entrySet()) if (!own.contains(e.getKey())) for (long[] t : e.getValue()) ms += Math.max(0, t[1] - t[0]);
        return (int) Math.min(86400, Math.min(to - from, ms) / 1000);
    }
}
