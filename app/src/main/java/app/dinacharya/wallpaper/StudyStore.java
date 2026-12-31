package app.dinacharya.wallpaper;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

/** Keeps {@link StudyData} on the phone, runs the study timer with its notification, and reminds of revisions once a day. The names of subjects never leave the phone (see {@link StudyCount}). */
final class StudyStore {
    static final String KEY = "study";
    private static final String CH_NOW = "study_now", CH_REMIND = "study_remind";
    private static final int NOTE_NOW = 4311, NOTE_REMIND = 4312;
    private static final String PAUSE = "study_pause", RESUME = "study_resume", FINISH = "study_finish", END = "study_end", REMIND = "study_remind";

    private StudyStore() {
    }

    static StudyData load(Context c) {
        return StudyData.parse(Store.prefs(c).getString(KEY, null));
    }

    static void save(Context c, StudyData d) {
        Store.prefs(c).edit().putString(KEY, d.serialize()).apply();
        remindLater(c, d);
    }

    /** Changes what is saved now. A page never saves the copy it was drawn from: the timer, a reminder or another page may have changed it since. */
    static synchronized StudyData edit(Context c, java.util.function.Consumer<StudyData> change) {
        StudyData d = load(c);
        change.accept(d);
        save(c, d);
        return d;
    }

    /** A study day goes from four in the morning to four in the morning, so that a late night counts for the day it belongs to. */
    static final int DAY_BEGINS = 4;

    static long day(long ms) {
        return java.time.Instant.ofEpochMilli(ms).atZone(Store.zone()).minusHours(DAY_BEGINS).toLocalDate().toEpochDay();
    }

    static long today() {
        return day(System.currentTimeMillis());
    }

    /** The day of the calendar, for the dates of exams and tests. */
    static long date() {
        return LocalDate.now(Store.zone()).toEpochDay();
    }

    /** The minute of the study day a moment is at: half past midnight is 1470, because it comes after the evening. */
    private static int minute(long ms) {
        java.time.ZonedDateTime t = java.time.Instant.ofEpochMilli(ms).atZone(Store.zone());
        return t.getHour() * 60 + t.getMinute() + (t.getHour() < DAY_BEGINS ? 1440 : 0);
    }

    /** A stretch of study is over: how long other apps were open in it is looked up away from the screen, and the groups hear of it. */
    private static void stretch(Context context, long from, long to, long day) {
        final Context c = context.getApplicationContext();
        new Thread(() -> {
            try {
                if (to - from < 60000) return;
                int away = StudyLock.away(c, from, to);
                edit(c, d -> d.addAway(day, away));
                CircleLive.count(c);
            } catch (RuntimeException e) {
                CrashLog.note(c, "study stretch", e);
            }
        }, "study-stretch").start();
    }

    /** Study in a room of a group, which has a timer of its own, counts like any other. */
    static void counted(Context c, long from, long to, int seconds) {
        if (seconds < 60) return;
        long day = day(from);
        edit(c, d -> {
            d.began(day, minute(from));
            d.addSeconds(day, "", seconds);
        });
        stretch(c, from, to, day);
    }

    static boolean running(Context c) {
        return load(c).running != null;
    }

    // ------------------------------------------------------------------ the timer

    static synchronized void start(Context c, String subject, int minutes) {
        StudyData d = load(c);
        long now = System.currentTimeMillis();
        left(c, 0);
        if (d.running != null) finish(c);
        if (CircleLive.now(c) == CircleLive.TOGETHER) CircleLive.finish(c);   // one timer at a time
        d = load(c);
        d.start(subject, minutes, now);
        d.runDay = today();
        d.began(d.runDay, minute(now));
        save(c, d);
        tellGroups(c, d);
        follow(c, d);
    }

    /** For how long a timer that was left waits, still holding the phone, before it is an ordinary paused one. */
    static final long LEFT_MS = 10 * 60000L;
    private static final long TELL_MS = 20000L;
    private static final String LEFT = "study_left";

    /** When the running timer was left for something that is not allowed (it stands still since then); 0 when it was not. */
    static long leftAt(Context c) {
        return Store.prefs(c).getLong(LEFT, 0);
    }

    private static void left(Context c, long at) {
        if (leftAt(c) != at) Store.prefs(c).edit().putLong(LEFT, at).commit();
    }

    /** The person went to something that is not allowed: the timer stands still. The groups hear of it only when it lasts. */
    static synchronized void leave(final Context c) {
        StudyData d = load(c);
        if (d.running == null || d.paused() || held(c) || d.over(System.currentTimeMillis())) return;
        final long now = System.currentTimeMillis();
        left(c, now);
        turn(c, d, true, false);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (leftAt(c) == now) tellGroups(c, load(c));
        }, TELL_MS);
    }

    /** Back at the timer: it goes on by itself, unless it was left for long. Returns for how long it stood still, in ms (0: it was not left). */
    static synchronized long back(Context c) {
        long at = leftAt(c), gone = System.currentTimeMillis() - at;
        if (at == 0) return 0;
        left(c, 0);
        StudyData d = load(c);
        if (d.running == null || !d.paused()) return 0;
        if (gone >= 0 && gone < LEFT_MS) turn(c, d, false, gone >= TELL_MS);
        else follow(c, d);
        return Math.max(1, gone);
    }

    static synchronized void pause(Context c, boolean on) {
        left(c, 0);
        turn(c, load(c), on, true);
    }

    private static void turn(Context c, StudyData d, boolean on, boolean tell) {
        if (d.running == null || on == d.paused()) return;
        long now = System.currentTimeMillis(), from = d.since;
        if (!on && StudyCount.runDay(d) != today()) {   // it goes on on another day: what was studied stays with its own day
            String subject = d.running;
            int left = d.goal > 0 ? (int) Math.max(1, d.goal - d.shown(now) / 60000) : 0;
            finish(c);
            start(c, subject, left);
            return;
        }
        if (on) d.pause(now);
        else d.resume(now);
        save(c, d);
        if (tell) tellGroups(c, d);
        if (on) stretch(c, from, now, StudyCount.runDay(d));
        follow(c, d);
    }

    private static final String HOLD = "study_hold", LOOK = "study_visual";

    /** The picture of the running timer: the desk's lamp ({@link ZenRules#VIS_TIMER}), the hourglass or the candle. */
    static int look(Context c) {
        return ZenRules.visual(Store.prefs(c).getInt(LOOK, ZenRules.VIS_TIMER));
    }

    static void look(Context c, int visual) {
        Store.prefs(c).edit().putInt(LOOK, ZenRules.visual(visual)).apply();
    }

    /** Whether this Monk mode run is the study timer's own. */
    static boolean isHold(Context c, ZenRules.State s) {
        return s != null && s.key != null && s.key.equals(Store.prefs(c).getString(HOLD, null));
    }

    /** Whether the running timer holds the whole phone now: no pause and no finish until its time is up. */
    static boolean held(Context c) {
        return isHold(c, ZenStore.live(c));
    }

    /**
     * Monk mode for {@code minutes} from now (3 hours at most, whatever is asked for): the timer is set to end with it. False when it may not start:
     * no timer, a paused one, or too soon after the last run.
     */
    static synchronized boolean hold(Context c, int minutes) {
        StudyData d = load(c);
        long at = System.currentTimeMillis();
        if (d.running == null || d.paused() || !ZenGate.mayStartNow(c)) return false;
        int m = Math.max(MonkPlan.RUN_MIN, Math.min(MonkPlan.RUN_MAX, minutes));
        d.goal = Math.max(1, Math.min(StudyData.MOST_RUN, (int) ((d.shown(at) + m * 60000L) / 60000L)));
        long left = Math.min(ZenRules.MAX_MS, d.endsAt() - at);
        if (left < MonkPlan.RUN_MIN_MS / 2) return false;
        save(c, d);
        tellGroups(c, d);
        long now = ZenClock.now(c);
        boolean mute = ZenStore.mute(c) && ZenMute.hasAccess(c);
        String day = java.time.Instant.ofEpochMilli(now).atZone(Store.zone()).toLocalDate().toString();
        ZenRules.State s = ZenRules.beginManual(day, d.running.isEmpty() ? Lang.tr("Study") : d.running, now, left, look(c), ZenStore.sound(c), ZenStore.volume(c), mute);
        s.startElapsed = android.os.SystemClock.elapsedRealtime();
        s.startBoot = ZenClock.bootId(c);
        if (mute) s.prevFilter = ZenMute.on(c);
        Store.prefs(c).edit().putString(HOLD, s.key).apply();
        ZenStore.save(c, s);
        StrongMode.ensureForZen(c);
        SlotNow.changed();
        follow(c, d);   // the notification loses its Pause and Finish
        return true;
    }

    /** Ends the run and counts its minutes; returns them. */
    /** The session that ended last, until a screen has said so: its time can also run out while no screen is there to see it. */
    private static final String LAST = "study_last_run";

    /** The minutes and the subject of a session that ended in the last half hour, once; null when there is none. */
    static synchronized String[] ended(Context c) {
        String s = Store.prefs(c).getString(LAST, null);
        if (s == null) return null;
        Store.prefs(c).edit().remove(LAST).apply();
        String[] t = s.split("\t", 3);
        try {
            long ago = System.currentTimeMillis() - Long.parseLong(t[1]);
            return ago < 0 || ago > 30L * 60000L ? null : new String[]{t[0], t[2]};
        } catch (RuntimeException e) {
            return null;
        }
    }

    static synchronized int finish(Context c) {
        StudyData d = load(c);
        left(c, 0);
        if (d.running == null) return 0;
        long now = System.currentTimeMillis(), last = d.endsAt() > 0 && d.endsAt() < now ? d.endsAt() : now;   // a run that ended last night counts for last night
        long from = d.since, day = d.runDay >= 0 ? d.runDay : day(last);
        String of = d.running;
        int min = d.finish(now, day);
        if (min > 0) Store.prefs(c).edit().putString(LAST, min + "\t" + now + "\t" + of).apply();
        save(c, d);
        tellGroups(c, d);
        if (from > 0) stretch(c, from, last, day);
        follow(c, d);
        return min;
    }

    /** The groups that may see live study see that someone studies, never what. A session in a study room is left alone. */
    static void tell(Context c) {   // a group was joined while the timer runs: its lamp is lit there too
        tellGroups(c, load(c));
    }

    private static void tellGroups(Context c, StudyData d) {
        try {
            if (!CircleStore.on(c) || CircleLive.now(c) == CircleLive.TOGETHER) return;
            if (!CircleLive.shown(c)) {   // nobody sees it live, but the time counts
                CircleLive.count(c);
                return;
            }
            if (d.running == null) CircleLive.finish(c);
            else if (d.paused()) CircleLive.rest(c);
            else CircleLive.study(c, d.endsAt(), false);
            CircleLive.tell(c);
        } catch (RuntimeException e) {
            CrashLog.note(c, "study live", e);
        }
    }

    /** The notification and the alarm at the end follow what the timer does. */
    private static void follow(Context c, StudyData d) {
        StudyLock.follow(c, d);
        try {
            wake(c, END, d.endsAt(), true);
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm == null) return;
            if (d.running == null) {
                nm.cancel(NOTE_NOW);
                return;
            }
            channels(nm);
            long now = System.currentTimeMillis();
            Notification.Builder b = new Notification.Builder(c, CH_NOW).setSmallIcon(R.drawable.ic_stat).setOngoing(true).setOnlyAlertOnce(true)
                    .setCategory(Notification.CATEGORY_PROGRESS).setContentIntent(open(c, StudyActivity.TIMER))
                    .setContentTitle(d.running.isEmpty() ? Lang.tr("Study") : d.running);
            if (d.paused() && leftAt(c) > 0) b.setShowWhen(false).setContentText(Lang.tr("The timer stopped because you left it. Open it to go on."));
            else if (d.paused()) b.setShowWhen(false).setContentText(Lang.tr("Paused") + " \u00B7 " + Lang.tr(CircleRules.span((int) (d.shown(now) / 60000))));
            else {
                b.setShowWhen(true).setUsesChronometer(true).setWhen(d.goal > 0 ? d.endsAt() : now - d.shown(now)).setChronometerCountDown(d.goal > 0);
                b.setContentText(d.goal > 0 ? Lang.tr("Until") + " " + CircleLive.clock(c, d.endsAt()) : Lang.tr("Studying"));
            }
            if (!held(c)) {
                b.addAction(button(c, d.paused() ? "Go on" : "Pause", d.paused() ? RESUME : PAUSE));
                b.addAction(button(c, "Finish", FINISH));
            }
            nm.notify(NOTE_NOW, b.build());
        } catch (RuntimeException e) {
            CrashLog.note(c, "study note", e);
        }
    }

    private static void channels(NotificationManager nm) {
        NotificationChannel now = new NotificationChannel(CH_NOW, Lang.tr("Study timer"), NotificationManager.IMPORTANCE_LOW);
        now.setShowBadge(false);
        nm.createNotificationChannel(now);
        nm.createNotificationChannel(new NotificationChannel(CH_REMIND, Lang.tr("Revision"), NotificationManager.IMPORTANCE_DEFAULT));
    }

    private static PendingIntent open(Context c, String page) {
        return PendingIntent.getActivity(c, page.hashCode(), new Intent(c, StudyActivity.class).putExtra(StudyActivity.EXTRA_PAGE, page)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent act(Context c, String what) {
        return PendingIntent.getBroadcast(c, what.hashCode(), new Intent(c, Buttons.class).setAction(what), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static Notification.Action button(Context c, String label, String what) {
        return new Notification.Action.Builder(null, Lang.tr(label), act(c, what)).build();
    }

    private static void wake(Context c, String what, long at, boolean sharp) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        if (at <= 0) am.cancel(act(c, what));
        else if (sharp && AlarmScheduler.exactAllowed(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, act(c, what));
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, act(c, what));
    }

    // ------------------------------------------------------------------ revisions

    /** The next reminder: the first day with something to revise, at the hour that was chosen; none when nothing is due. */
    private static void remindLater(Context c, StudyData d) {
        try {
            long at = 0;
            if (d.remindAt >= 0) {
                ZonedDateTime now = ZonedDateTime.now(Store.zone());
                long day = now.toLocalDate().toEpochDay();
                if (now.getHour() * 60 + now.getMinute() >= d.remindAt) day++;
                long due = d.nextDue(day);
                if (due >= 0) at = LocalDate.ofEpochDay(due).atStartOfDay(Store.zone()).plusMinutes(d.remindAt).toInstant().toEpochMilli();
            }
            wake(c, REMIND, at, false);
        } catch (RuntimeException e) {
            CrashLog.note(c, "study remind", e);
        }
    }

    /** After a restart or a force stop: the alarms are set again, and a run whose end has passed is counted. */
    static void ensure(Context c) {
        StudyData d = load(c);
        if (d.over(System.currentTimeMillis())) finish(c);
        else if (d.running != null) follow(c, d);
        remindLater(c, load(c));
    }

    private static void say(Context c, int id, String channel, String title, String line, String page) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        channels(nm);
        nm.notify(id, new Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(line).setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER).setContentIntent(open(c, page)).build());
    }

    static String topics(int n) {
        return Lang.tr(n == 1 ? "1 topic to revise" : n + " topics to revise");
    }

    /** The buttons of the timer's notification, its end, and the daily reminder. */
    public static class Buttons extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            Context c = context.getApplicationContext();
            String what = intent == null || intent.getAction() == null ? "" : intent.getAction();
            try {
                if ((PAUSE.equals(what) || FINISH.equals(what)) && held(c)) return;   // a held timer runs to its end
                if (PAUSE.equals(what)) pause(c, true);
                else if (RESUME.equals(what)) pause(c, false);
                else if (FINISH.equals(what)) finish(c);
                else if (END.equals(what)) {
                    StudyData d = load(c);
                    if (!d.over(System.currentTimeMillis() + 2000)) return;   // it was paused or changed meanwhile
                    String subject = d.running;
                    d.before = d.shown(d.endsAt());
                    d.since = 0;
                    save(c, d);
                    int min = finish(c);
                    say(c, NOTE_REMIND, CH_REMIND, Lang.tr("Well done"), (subject.isEmpty() ? "" : subject + " \u00B7 ") + Lang.tr(CircleRules.span(min)), StudyActivity.TIME);
                } else if (REMIND.equals(what)) {
                    StudyData d = load(c);
                    List<StudyData.Due> due = d.due(today());
                    if (!due.isEmpty() && d.remindAt >= 0) say(c, NOTE_REMIND, CH_REMIND, topics(due.size()), due.get(0).topic.name + " \u00B7 " + due.get(0).subject.name, StudyActivity.REVISE);
                    remindLater(c, d);
                }
            } catch (RuntimeException e) {
                CrashLog.note(c, "study button", e);
            }
        }
    }
}
