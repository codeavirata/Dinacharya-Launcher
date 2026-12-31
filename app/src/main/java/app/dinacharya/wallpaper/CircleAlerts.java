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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a circle may tell on this phone, and when. There is no push service: the phone finds out when it reads its circles (when the app is opened,
 * and about once an hour). Notices, tasks and rooms are important; cheers and challenges are not, and come together in the evening. Nothing is
 * shown while the person studies.
 */
final class CircleAlerts {
    static final int IMPORTANT = 0, ALL = 1, NONE = 2;
    private static final String CHANNEL = "circle_news";
    private static final int NOTE = 4400, EVENING = 4490;
    private static final int EVENING_HOUR = 21;

    private CircleAlerts() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("circle", Context.MODE_PRIVATE);
    }

    static int level(Context c, String circle) {
        return p(c).getInt("al_" + circle, IMPORTANT);
    }

    static void setLevel(Context c, String circle, int level) {
        p(c).edit().putInt("al_" + circle, level).apply();
    }

    static boolean summary(Context c) {
        return p(c).getBoolean("al_sum", true);
    }

    static void setSummary(Context c, boolean on) {
        p(c).edit().putBoolean("al_sum", on).apply();
        evening(c);
    }

    static boolean quiet(Context c) {
        return p(c).getBoolean("al_quiet", true);
    }

    static void setQuiet(Context c, boolean on) {
        p(c).edit().putBoolean("al_quiet", on).apply();
    }

    /** One thing that waits for this person. */
    static final class Item {
        String type, id, circle, by, name, kind, text, due;
        int n;

        /** "Kabir cheered you", and what is under it. */
        String title() {
            switch (type) {
                case "task": return Lang.tr("Task from") + " " + name;
                case "notice": return Lang.tr("Notice from") + " " + name;
                case "challenge": return name + ": " + Lang.tr("a challenge for you");
                case "invite": return name + ": " + Lang.tr("an invitation to a group");
                case "asks": return Lang.tr(n == 1 ? "1 person asks to join" : n + " people ask to join");
                default: return (kind.equals("idle") ? text : name) + ": " + Lang.tr(kind.equals("note") ? "a note for you" : CircleRules.said(kind));
            }
        }

        String line(Context c) {
            switch (type) {
                case "task": return text + ", " + CircleKit.due(c, due);
                case "notice": return text;
                case "challenge": return Lang.tr("Who studies more hours this week");
                case "asks": return name;
                case "invite": return text;
                default: return kind.equals("note") ? text : kind.equals("together") && !text.isEmpty() ? text : Lang.tr(under(kind));
            }
        }

        boolean important() {
            return type.equals("task") || type.equals("notice") || type.equals("asks") || type.equals("invite") || type.equals("word") && (kind.equals("note") || kind.equals("nudge") || kind.equals("lighter") || kind.equals("wake") || kind.equals("idle"));
        }
    }

    private static String under(String kind) {
        switch (kind) {
            case "nudge": return "Your mentor is thinking of you";
            case "wake": return "Tap to light your lamp";
            case "idle": return "Study once and you stay in the group";
            case "lighter": return "Fewer study slots for tomorrow";
            case "together": return "Open a room and begin";
            default: return "A cheer from your group";
        }
    }

    static List<Item> read(Context c) {
        return CircleStore.signedIn(c) ? of(MiniJson.object(p(c).getString("state", ""))) : new ArrayList<>();
    }

    static List<Item> of(Map<String, Object> state) {
        List<Item> out = new ArrayList<>();
        for (Map<String, Object> m : CircleClient.maps(state, "foryou")) {
            Item i = new Item();
            i.type = CircleClient.str(m, "type");
            i.id = CircleClient.str(m, "id");
            i.circle = CircleClient.str(m, "circle");
            i.by = CircleClient.str(m, "by");
            i.name = CircleClient.str(m, "name");
            i.kind = CircleClient.str(m, "kind");
            i.text = CircleClient.str(m, "text");
            i.due = CircleClient.str(m, "due");
            i.n = CircleClient.num(m, "n");
            if (!i.type.isEmpty() && !i.id.isEmpty()) out.add(i);
        }
        return out;
    }

    /** Something is being studied: a live session, or a study slot of the day. */
    private static boolean studying(Context c) {
        int is = CircleLive.now(c);
        if (is == CircleLive.STUDY || is == CircleLive.TOGETHER) return true;
        if (!Modes.schedules(c)) return false;
        SlotNow s = SlotNow.read(c);
        if (s.kind != Routine.TASK || s.onBreak || s.waiting) return false;
        int t = Looks.type(s.kind, s.sub);
        return t == Looks.STUDY || t == Looks.AFFAIRS;
    }

    /** The circles were read again: tells what is new. Not on the main thread. */
    static void news(Context c) {
        try {
            List<Item> all = read(c);
            Set<String> told = new HashSet<>(p(c).getStringSet("al_told", new HashSet<>())), now = new HashSet<>();
            boolean hold = quiet(c) && studying(c);
            for (Item i : all) {
                String key = i.type + ":" + i.id + (i.type.equals("asks") ? ":" + i.n : "");
                int level = level(c, i.circle);
                boolean alone = i.important() || !summary(c) && level == ALL;
                if (told.contains(key) || level == NONE || !alone) {
                    if (told.contains(key) || level == NONE) now.add(key);
                    continue;
                }
                if (hold) continue;   // after the slot, at the next reading
                show(c, NOTE + Math.floorMod(key.hashCode(), 80), i.title(), i.line(c), i.type.equals("invite") ? "" : i.circle);   // a group one is not in yet cannot be opened
                now.add(key);
            }
            p(c).edit().putStringSet("al_told", now).apply();
            evening(c);
        } catch (RuntimeException e) {
            CrashLog.note(c, "circle news", e);
        }
    }

    private static void show(Context c, int id, String title, String line, String circle) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, Lang.tr("News from your groups"), NotificationManager.IMPORTANCE_DEFAULT);
        ch.setShowBadge(true);
        nm.createNotificationChannel(ch);
        Intent i = new Intent(c, circle.isEmpty() ? MainActivity.class : CircleActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (circle.isEmpty()) i.putExtra(MainActivity.EXTRA_OPEN, "circle");
        else i.putExtra(CircleScreen.EXTRA_ID, circle);
        nm.notify(id, new Notification.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(line).setStyle(new Notification.BigTextStyle().bigText(line)).setAutoCancel(true)
                .setCategory(Notification.CATEGORY_SOCIAL).setContentIntent(PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
    }

    private static PendingIntent evening(Context c, int flags) {
        return PendingIntent.getBroadcast(c, EVENING, new Intent(c, Evening.class), flags | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Sets the time of the evening summary, or takes it away. */
    static void evening(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        if (!CircleStore.signedIn(c) || !summary(c) || CircleStore.circles(c).isEmpty()) {
            am.cancel(evening(c, PendingIntent.FLAG_UPDATE_CURRENT));
            return;
        }
        java.time.ZonedDateTime now = java.time.ZonedDateTime.now(Store.zone()), at = now.toLocalDate().atTime(LocalTime.of(EVENING_HOUR, 0)).atZone(Store.zone());
        if (!at.isAfter(now)) at = at.plusDays(1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), evening(c, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    /** Nine in the evening: one line for all the small things of the day. */
    public static class Evening extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            final Context c = context.getApplicationContext();
            final PendingResult r = goAsync();
            new Thread(() -> {
                try {
                    if (CircleStore.signedIn(c) && summary(c)) {
                        CircleStore.sync(c);
                        tell(c, LocalDate.now(Store.zone()).toString());
                    }
                    evening(c);
                } catch (RuntimeException e) {
                    CrashLog.note(c, "circle evening", e);
                } finally {
                    r.finish();
                }
            }, "circle-evening").start();
        }

        private static void tell(Context c, String day) {
            if (day.equals(p(c).getString("al_day", ""))) return;
            int cheers = 0, others = 0;
            for (Item i : read(c)) {
                if (i.important() || level(c, i.circle) == NONE) continue;
                if (i.type.equals("word")) cheers++;
                else others++;
            }
            List<String> say = new ArrayList<>();
            if (cheers > 0) say.add(Lang.tr(cheers == 1 ? "1 cheer" : cheers + " cheers"));
            if (others > 0) say.add(Lang.tr(others == 1 ? "1 challenge" : others + " challenges"));
            for (CircleClient.Circle x : CircleStore.circles(c)) if (!x.mentor && x.place > 0 && x.day > 0 && level(c, x.id) != NONE) {
                say.add(x.name + ": " + CirclePage.status(x));
                break;
            }
            if (say.isEmpty()) return;
            show(c, NOTE + 81, Lang.tr("Your groups today"), String.join(" \u00B7 ", say), "");
            p(c).edit().putString("al_day", day).apply();
        }
    }
}
