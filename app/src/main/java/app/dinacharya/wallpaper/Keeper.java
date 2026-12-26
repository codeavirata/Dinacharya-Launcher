package app.dinacharya.wallpaper;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import android.os.SystemClock;

import java.util.List;

/**
 * Keeps what the launcher stands on in place: the alarms and the wallpaper. Android drops both without a word when the app is closed
 * from App info (Force stop), and nothing tells the app, so they are looked at again every time the app comes up, on a timer
 * ({@link HealthJob}), after a restart, and whenever the wallpaper or an alarm starts. Each look finds out what is gone, sets it again
 * and writes down what happened, so the Alarms screen and the problem report can say why.
 *
 * What it does, in order: gives a finished video pass its ending, reads how the app last ended, sets the next alarm (noting an alarm
 * that never came and one Android no longer held), tells the person about a missed alarm, looks at the wallpaper, starts the lock watcher
 * if it should be running and is not, puts the ringer and Do Not Disturb as the quiet rules say now, and sets the jobs that run later. Safe to call often; a call within a few seconds of the last one does nothing.
 */
final class Keeper {
    private static long lastRun;

    private Keeper() {
    }

    static void ensure(Context context, String why) {
        final Context c = context.getApplicationContext();
        long t = SystemClock.elapsedRealtime();
        synchronized (Keeper.class) {
            if (lastRun != 0 && t - lastRun < 15000L) return;
            lastRun = t;
        }
        step(c, "pass", () -> PassSettle.run(c));
        readExit(c);
        AlarmScheduler.reschedule(c);
        step(c, "missed", () -> tellMissed(c));
        step(c, "wallpaper", () -> WallpaperSetup.status(c));
        step(c, "strong lock", () -> StrongMode.ensure(c));
        // Force stop also takes back the call that ends a quiet rule, and the phone is left as the rule set it (silent, Do Not Disturb):
        // looking again here puts the ringer back as soon as the home screen, the dashboard or the health job comes up.
        step(c, "quiet", () -> Quiet.refresh(c));
        step(c, "backup job", () -> DriveJob.schedule(c));   // Force stop cancels it too; setting it again changes nothing when it is there
        step(c, "day close", () -> DayCloser.schedule(c));
        step(c, "pass timer", () -> PassSettle.schedule(c));
        step(c, "study", () -> StudyStore.ensure(c));
        step(c, "health job", () -> HealthJob.schedule(c));
        AlarmScheduler.noteChecked(c);
    }

    private static void step(Context c, String what, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException | LinkageError e) {
            CrashLog.note(c, "keeper " + what, e);
        }
    }

    /** Reads how the app's process last ended (Android 11 and later) and keeps the newest end worth telling. */
    static void readExit(Context c) {
        if (Build.VERSION.SDK_INT < 30) return;
        try {
            readExitNow(c);
        } catch (RuntimeException e) {
            CrashLog.note(c, "exit reasons", e);
        }
    }

    private static void readExitNow(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return;
        AlarmScheduler.Diag d = AlarmScheduler.diag(c);
        List<ApplicationExitInfo> list = am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 8);   // newest first
        long newest = d.exitSeen;
        long tellAt = 0;
        int tellReason = 0;
        for (ApplicationExitInfo info : list) {
            long ts = info.getTimestamp();
            if (ts <= d.exitSeen) break;
            newest = Math.max(newest, ts);
            if (tellAt == 0 && AlarmWatch.worthTelling(info.getReason()) && !endedByUpdate(info)) {
                tellAt = ts;
                tellReason = info.getReason();
            }
        }
        if (newest > d.exitSeen) AlarmScheduler.noteExit(c, tellAt, tellReason, newest);
    }

    /**
     * True when Android stopped the app only to install a new version over it (the description says "installPackage..."). Android reports
     * that with the same code as Force stop from App info, but it is not the person closing the app: the update brings the wallpaper back
     * by itself, so the new process is given its moment, and nobody is told the app was force stopped.
     */
    static boolean endedByUpdate(ApplicationExitInfo info) {
        String why = info == null ? null : info.getDescription();
        return why != null && why.toLowerCase(java.util.Locale.ROOT).contains("installpackage");
    }

    /**
     * True when the process before this one was ended with Force stop from App info (and this process started after that). Only asked in
     * the first seconds of a process, so it costs nothing at other times. Android before 11 does not say, so the answer is false there.
     */
    static boolean lastEndWasForceStop(Context c) {
        if (Build.VERSION.SDK_INT < 30) return false;
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return false;
            List<ApplicationExitInfo> list = am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 1);   // newest first
            if (list == null || list.isEmpty()) return false;
            ApplicationExitInfo info = list.get(0);
            long started = System.currentTimeMillis() - (android.os.SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime());
            return info.getReason() == ApplicationExitInfo.REASON_USER_REQUESTED && !endedByUpdate(info) && info.getTimestamp() <= started + 2000L;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * The last few ways this app's process ended, newest first, in one line for the problem report. {@link #readExit} keeps only the
     * ends that matter to the alarms, so a phone that closes the app in another way would otherwise never show up in a report.
     */
    static String recentExits(Context c) {
        if (Build.VERSION.SDK_INT < 30) return "not told by this Android";
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return "unknown";
            List<ApplicationExitInfo> list = am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 4);   // newest first
            if (list == null || list.isEmpty()) return "none";
            StringBuilder sb = new StringBuilder();
            long now = System.currentTimeMillis();
            for (ApplicationExitInfo info : list) {
                if (sb.length() > 0) sb.append(" | ");
                sb.append(Math.max(0, now - info.getTimestamp()) / 1000).append(" s ago: ")
                        .append(endedByUpdate(info) ? "It was stopped to install an update." : AlarmWatch.what(info.getReason())).append(" [code ").append(info.getReason())
                        .append(", status ").append(info.getStatus()).append(", importance ").append(info.getImportance()).append(']');
                String why = info.getDescription();
                if (why != null && !why.isEmpty()) sb.append(" \"").append(why.length() > 100 ? why.substring(0, 100) : why).append('"');
            }
            return sb.toString();
        } catch (RuntimeException e) {
            return "error " + e.getMessage();
        }
    }

    /** An alarm that never reached the app is told once, as a notification, with a way to open the app. */
    private static void tellMissed(Context c) {
        if (!Modes.schedules(c)) return;   // Simple sets no alarms, so none is missed
        AlarmScheduler.Diag d = AlarmScheduler.diag(c);
        if (d.missedFor <= 0 || d.missedNoted == d.missedFor) return;
        AlarmScheduler.noteMissedTold(c, d.missedFor);
        if (!AlarmWatch.worthAnnouncing(d.missedFor, System.currentTimeMillis())) return;
        AlarmService.postNeverCame(c, d.missedTitle);
    }
}
