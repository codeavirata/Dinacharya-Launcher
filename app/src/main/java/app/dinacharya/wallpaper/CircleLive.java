package app.dinacharya.wallpaper;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.time.Instant;

/**
 * Live study on this phone: what this person is doing now (studying, on a break, in a session with the circle), the notification that shows it, and
 * telling the server. It is told how long it will last, so the phone need not stay awake or send anything in between: it ends by itself.
 * Nothing starts, and nothing is sent, unless "Studying now" is switched on in a circle.
 */
final class CircleLive {
    static final int NONE = 0, STUDY = 1, BREAK = 2, TOGETHER = 3;
    static final int BREAK_MIN = 30;
    private static final long MIN = 60000L;
    private static final String CH_NOW = "circle_now", CH_BELL = "circle_bell";
    private static final int NOTE_NOW = 4301, NOTE_BELL = 4302;
    private static final String REST = "rest", BACK = "back", FINISH = "finish", TURN = "turn", REMIND = "remind";

    private CircleLive() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("circle", Context.MODE_PRIVATE);
    }

    /** What is going on now; it is over when its time has passed. */
    static int now(Context c) {
        return p(c).getLong("lv_until", 0) > System.currentTimeMillis() ? p(c).getInt("lv_state", NONE) : NONE;
    }

    static long until(Context c) {
        return p(c).getLong("lv_until", 0);
    }

    /** The room this person is in, or "". */
    static String room(Context c) {
        return now(c) == TOGETHER ? p(c).getString("lv_room", "") : "";
    }

    static long from(Context c) {
        return p(c).getLong("lv_from", 0);
    }

    static boolean auto(Context c) {
        return p(c).getBoolean("lv_auto_on", false);
    }

    static void setAuto(Context c, boolean on) {
        p(c).edit().putBoolean("lv_auto_on", on).apply();
    }

    /** Whether any circle may see it. */
    static boolean shown(Context c) {
        for (CircleClient.Circle x : CircleStore.circles(c)) if (x.shareLive) return true;
        return false;
    }

    // ------------------------------------------------------------------ what happens

    /** Time in a room is counted once, when it is over or left: the seconds of its rounds since this person came in. */
    private static void settle(Context c) {
        SharedPreferences s = p(c);
        if (s.getInt("lv_state", NONE) != TOGETHER || s.getBoolean("lv_counted", true)) return;
        s.edit().putBoolean("lv_counted", true).apply();
        LiveTimer t = timer(c);
        long from = s.getLong("lv_from", 0), to = Math.min(System.currentTimeMillis(), t.end());
        StudyStore.counted(c, from, to, (int) (t.studied(from, to) / 1000));
    }

    /** A room that ended while nobody looked: it is counted, and the server hears that it is over. */
    static void ensure(Context c) {
        SharedPreferences s = p(c);
        int is = s.getInt("lv_state", NONE);
        if (is == NONE || s.getLong("lv_until", 0) > System.currentTimeMillis()) return;
        finish(c);
    }

    private static void set(Context c, int state, long until, boolean auto, String circle) {
        settle(c);
        p(c).edit().putInt("lv_state", state).putLong("lv_from", System.currentTimeMillis()).putLong("lv_until", until).putBoolean("lv_auto", auto)
                .putString("lv_circle", circle).putBoolean("lv_sent", false).putBoolean("lv_counted", state != TOGETHER).apply();
        if (state != TOGETHER) turnAt(c, 0);
        note(c);
    }

    static void study(Context c, long until, boolean auto) {
        set(c, STUDY, Math.min(until, System.currentTimeMillis() + 240 * MIN), auto, "");
    }

    /** A break of at most half an hour. When the study would go on until later, coming back goes on until then. */
    static void rest(Context c) {
        long goal = until(c);
        boolean auto = p(c).getBoolean("lv_auto", false);
        set(c, BREAK, System.currentTimeMillis() + BREAK_MIN * MIN, auto, "");
        p(c).edit().putLong("lv_goal", goal).apply();
    }

    static void back(Context c) {
        long now = System.currentTimeMillis(), goal = p(c).getLong("lv_goal", 0);
        study(c, goal - now > 5 * MIN ? goal : now + 50 * MIN, p(c).getBoolean("lv_auto", false));
    }

    static void finish(Context c) {
        set(c, NONE, 0, false, "");
    }

    /** Goes into a room of a circle that is open now. */
    static void together(Context c, String circle, String room, LiveTimer t) {
        StudyStore.finish(c);   // one timer at a time
        p(c).edit().putString("lv_room", room).putLong("tg_start", t.start).putInt("tg_study", t.study).putInt("tg_rest", t.rest).putInt("tg_rounds", t.rounds).apply();
        set(c, TOGETHER, t.end(), false, circle);
        turnAt(c, t.next(System.currentTimeMillis()));
    }

    /**
     * The rooms were read again while this person is in one: the clock and the bells follow what the server says now. A room
     * that was closed, or is over, leaves the person studying alone until the time it would have ended.
     */
    static void follow(Context c, String room, LiveTimer t) {
        if (room.isEmpty() || !room.equals(room(c))) return;
        if (t == null) {
            long left = until(c) - System.currentTimeMillis();
            finish(c);
            StudyStore.start(c, "", (int) Math.max(1, left / MIN));
            return;
        }
        LiveTimer mine = timer(c);
        if (Math.abs(mine.start - t.start) < 5000 && mine.study == t.study && mine.rest == t.rest && mine.rounds == t.rounds) return;
        p(c).edit().putLong("tg_start", t.start).putInt("tg_study", t.study).putInt("tg_rest", t.rest).putInt("tg_rounds", t.rounds).putLong("lv_until", t.end()).apply();
        turnAt(c, t.next(System.currentTimeMillis()));
        note(c);
    }

    static LiveTimer timer(Context c) {
        SharedPreferences s = p(c);
        return new LiveTimer(s.getLong("tg_start", 0), s.getInt("tg_study", 50), s.getInt("tg_rest", 10), s.getInt("tg_rounds", 1));
    }

    /**
     * A slot question was answered. With "Start by itself" on, starting a study slot starts the study timer until the slot ends; a break pauses it and
     * another slot ends what was started this way. What the person started by hand is left alone.
     */
    static void slotChanged(Context context) {
        final Context c = context.getApplicationContext();
        try {
            if (!CircleStore.signedIn(c) || !auto(c) || now(c) == TOGETHER) return;
            StudyData d = StudyStore.load(c);
            if (d.running != null && !p(c).getBoolean("slot_run", false)) return;   // started by hand
            SlotNow s = SlotNow.read(c);
            int type = s.kind == Routine.TASK ? Looks.type(s.kind, s.sub) : -1;
            long now = System.currentTimeMillis();
            if (!s.onBreak && !s.waiting && (type == Looks.STUDY || type == Looks.AFFAIRS) && s.runEndMs - now > MIN) {
                String subject = subject(d, s.title);
                if (d.running != null && d.running.equalsIgnoreCase(subject)) {
                    if (d.paused()) StudyStore.pause(c, false);
                    if (Math.abs(StudyStore.load(c).endsAt() - s.runEndMs) < MIN) return;
                }
                StudyStore.start(c, subject, (int) Math.max(1, (s.runEndMs - now) / MIN));
                p(c).edit().putBoolean("slot_run", true).apply();
            } else if (d.running == null) return;
            else if (s.onBreak) StudyStore.pause(c, true);
            else {
                StudyStore.finish(c);
                p(c).edit().putBoolean("slot_run", false).apply();
            }
        } catch (RuntimeException e) {
            CrashLog.note(c, "live slot", e);
        }
    }

    /** The subject a slot is about: one whose name is in the slot's, or the slot's own name. */
    private static String subject(StudyData d, String title) {
        String t = title == null ? "" : title.trim(), low = t.toLowerCase(java.util.Locale.ROOT);
        for (String n : d.names()) if (!n.isEmpty() && low.contains(n.toLowerCase(java.util.Locale.ROOT))) return n;
        return t;
    }

    /** Signed out, or nobody may see it any more. */
    static void stop(Context c) {
        turnAt(c, 0);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(NOTE_NOW);
    }

    // ------------------------------------------------------------------ the server

    /** Tells the server in the background; when it cannot be reached, the next sync does it. */
    static void tell(Context context) {
        final Context c = context.getApplicationContext();
        new Thread(() -> {
            try {
                CircleClient.Answer r = push(CircleStore.client(c), c);
                if (r != null && r.network) CircleStore.CircleJob.soon(c);
            } catch (RuntimeException e) {
                CrashLog.note(c, "live tell", e);
            }
        }, "circle-live").start();
    }

    /** Sends the time that counts in the groups, when nobody may see the study live. */
    static void count(Context context) {
        final Context c = context.getApplicationContext();
        if (!StudyCount.wanted(c)) return;
        new Thread(() -> {
            try {
                if (CircleStore.client(c).call("study", "study", StudyCount.study(c)).network) CircleStore.CircleJob.soon(c);
            } catch (RuntimeException e) {
                CrashLog.note(c, "study count", e);
            }
        }, "circle-count").start();
    }

    /** Sends what is going on, if the server does not know it yet; null when it does. Not on the main thread. */
    static synchronized CircleClient.Answer push(CircleClient api, Context c) {
        SharedPreferences s = p(c);
        if (s.getBoolean("lv_sent", true) || !CircleStore.signedIn(c)) return null;
        long now = System.currentTimeMillis(), from = s.getLong("lv_from", now);
        int is = now(c);
        CircleClient.Answer r;
        if (is == TOGETHER) r = api.call("live", "state", "together", "room", s.getString("lv_room", ""), "study", StudyCount.study(c));
        else if (is == NONE) r = api.call("live", "state", "off", "study", StudyCount.study(c));
        else r = api.call("live", "state", is == STUDY ? "study" : "break", "left", LiveTimer.minutesLeft(until(c), now), "ago", (int) Math.max(0, Math.min(240, (now - from) / MIN)), "study", StudyCount.study(c));
        // what was refused is not sent again; only a server that was not reached is asked once more
        if (!r.network && s.getLong("lv_from", 0) == from) s.edit().putBoolean("lv_sent", true).apply();
        return r;
    }

    // ------------------------------------------------------------------ the notification

    private static void channels(Context c, NotificationManager nm) {
        NotificationChannel now = new NotificationChannel(CH_NOW, Lang.tr("Live study"), NotificationManager.IMPORTANCE_LOW);
        now.setShowBadge(false);
        nm.createNotificationChannel(now);
        nm.createNotificationChannel(new NotificationChannel(CH_BELL, Lang.tr("Study together"), NotificationManager.IMPORTANCE_HIGH));
    }

    private static PendingIntent open(Context c, String circle) {
        Intent i = new Intent(c, circle.isEmpty() ? MainActivity.class : CircleActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (circle.isEmpty()) i.putExtra(MainActivity.EXTRA_OPEN, "circle");
        else i.putExtra(CircleScreen.EXTRA_ID, circle);
        return PendingIntent.getActivity(c, NOTE_NOW, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent act(Context c, String what) {
        return PendingIntent.getBroadcast(c, what.hashCode(), new Intent(c, Buttons.class).setAction(what), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static Notification.Action button(Context c, String label, String what) {
        return new Notification.Action.Builder(null, Lang.tr(label), act(c, what)).build();
    }

    /** The running clock in the notifications, with its buttons; it goes away by itself at the end. */
    private static void note(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm == null) return;
            int is = now(c);
            if (is == NONE || is != TOGETHER && StudyStore.running(c)) {   // the study timer has its own, with the subject and the same buttons
                nm.cancel(NOTE_NOW);
                return;
            }
            channels(c, nm);
            long now = System.currentTimeMillis(), end = until(c);
            boolean rest = is == BREAK;
            Notification.Builder b = new Notification.Builder(c, CH_NOW).setSmallIcon(R.drawable.ic_stat).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(true)
                    .setUsesChronometer(true).setCategory(Notification.CATEGORY_PROGRESS).setTimeoutAfter(end - now).setContentIntent(open(c, p(c).getString("lv_circle", "")));
            if (is == TOGETHER) {
                LiveTimer t = timer(c);
                rest = t.phase(now) == LiveTimer.BREAK;
                b.setWhen(t.next(now)).setChronometerCountDown(true);
                b.setContentText(Lang.tr("Round " + t.round(now) + " of " + t.rounds));
            } else {
                b.setWhen(p(c).getLong("lv_from", now));
                b.setContentText(Lang.tr("Your group sees this until") + " " + clock(c, end));
                b.addAction(rest ? button(c, "Back to study", BACK) : button(c, "Take a break", REST));
            }
            b.setContentTitle(Lang.tr(rest ? "On a break" : "Studying live"));
            b.addAction(button(c, "Finish", FINISH));
            nm.notify(NOTE_NOW, b.build());
        } catch (RuntimeException e) {
            CrashLog.note(c, "live note", e);
        }
    }

    private static void bell(Context c, String title, String line, String circle) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        channels(c, nm);
        nm.notify(NOTE_BELL, new Notification.Builder(c, CH_BELL).setSmallIcon(R.drawable.ic_stat).setContentTitle(Lang.tr(title)).setContentText(line).setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER).setTimeoutAfter(15 * MIN).setContentIntent(open(c, circle)).build());
    }

    static String clock(Context c, long ms) {
        return Instant.ofEpochMilli(ms).atZone(Store.zone()).format(java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.is24HourFormat(c) ? "H:mm" : "h:mm a", Lang.locale()));
    }

    // ------------------------------------------------------------------ the turns of a session

    private static void wake(Context c, String what, long at, Intent i) {
        wake(c, what, what.hashCode(), at, i);
    }

    private static void wake(Context c, String what, int code, long at, Intent i) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, code, i.setAction(what), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (at <= 0) am.cancel(pi);
        else if (AlarmScheduler.exactAllowed(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    private static void turnAt(Context c, long at) {
        try {
            wake(c, TURN, at, new Intent(c, Buttons.class));
        } catch (RuntimeException e) {
            CrashLog.note(c, "live turn", e);
        }
    }

    /** A reminder when a room opens; 0 takes it away. Each room has its own. */
    static void remind(Context c, String circle, String room, String name, long at) {
        wake(c, REMIND, room.hashCode(), at, new Intent(c, Buttons.class).putExtra("circle", circle).putExtra("name", name));
    }

    /** The buttons of the notification, and the moments a session turns from study to break and back. */
    public static class Buttons extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            Context c = context.getApplicationContext();
            String what = intent == null || intent.getAction() == null ? "" : intent.getAction();
            try {
                if (!CircleStore.signedIn(c)) return;
                if (REMIND.equals(what)) {
                    String circle = intent.getStringExtra("circle"), name = intent.getStringExtra("name");
                    bell(c, "The room is open now", name == null ? "" : name, circle == null ? "" : circle);
                } else if (TURN.equals(what)) {
                    if (p(c).getInt("lv_state", NONE) != TOGETHER) return;
                    LiveTimer t = timer(c);
                    long now = System.currentTimeMillis() + 1500;   // an alarm can come a moment early
                    int at = t.phase(now);
                    String circle = p(c).getString("lv_circle", "");
                    if (at == LiveTimer.OVER) {
                        bell(c, "The room is closed", Lang.tr("Well done. You studied together."), circle);
                        finish(c);
                        tell(c);
                    } else {
                        bell(c, at == LiveTimer.BREAK ? "Time for a break" : "Back to study", Lang.tr("Round " + t.round(now) + " of " + t.rounds), circle);
                        note(c);
                        turnAt(c, t.next(now));
                    }
                } else if (now(c) != NONE) {
                    if (REST.equals(what)) rest(c);
                    else if (BACK.equals(what)) back(c);
                    else if (FINISH.equals(what)) finish(c);
                    tell(c);
                }
            } catch (RuntimeException e) {
                CrashLog.note(c, "live button", e);
            }
        }
    }
}
