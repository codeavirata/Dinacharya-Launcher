package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Circle on this phone: the session (in its own file, "circle.xml", which Android's device backup leaves out), the last list of circles the server
 * gave, and the sending of the day's numbers. Nothing is ever sent unless the person has signed in to Circle and is in a circle.
 */
final class CircleStore {
    static final String SITE = "https://dinacharya.codeavirata.in/";
    private static final long EVERY_MS = 5 * 60000L;
    private static final int DAYS_BACK = 8;
    private static volatile boolean sending;

    private CircleStore() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("circle", Context.MODE_PRIVATE);
    }

    static boolean signedIn(Context c) {
        return !p(c).getString("session", "").isEmpty();
    }

    /** Whether study groups are open to this person: they are part of Pro (the study of one's own is free). */
    static boolean pro(Context c) {
        return Pro.has(c, DayPass.GROUPS);
    }

    /** Signed in, and groups are open. Without Pro nothing is sent and nothing of the groups is shown; the person stays a member. */
    static boolean on(Context c) {
        return signedIn(c) && pro(c);
    }

    static String name(Context c) {
        return p(c).getString("name", "");
    }

    static void setName(Context c, String name) {
        p(c).edit().putString("name", name).apply();
    }

    static void signedInAs(Context c, String session, String name) {
        p(c).edit().putString("session", session).putString("name", name).putString("state", "").putLong("sent", 0).apply();
        CircleJob.schedule(c);
    }

    static void forget(Context c) {
        CircleLive.stop(c);
        p(c).edit().clear().apply();
        CircleJob.schedule(c);
        CircleAlerts.evening(c);
    }

    /** The circles as they were last known; empty when signed out. */
    static List<CircleClient.Circle> circles(Context c) {
        return on(c) ? CircleClient.circles(p(c).getString("state", "")) : Collections.emptyList();
    }

    /** True once the list of circles has been read after signing in. */
    static boolean known(Context c) {
        return !p(c).getString("state", "").isEmpty();
    }

    /** Whether the list is new enough to say who is studying now. */
    static boolean fresh(Context c) {
        long age = System.currentTimeMillis() - p(c).getLong("sent", 0);
        return age >= 0 && age < 10 * 60000L;
    }

    /** The day it is for this person: a routine's day may go on after midnight. */
    static String today(Context c) {
        try {
            if (Modes.schedules(c)) {
                Routine base = Store.load(c);
                return Plan.resolve(base, Store.overrides(c, base), System.currentTimeMillis(), Store.zone()).day.toString();
            }
        } catch (RuntimeException e) {
            CrashLog.note(c, "circle day", e);
        }
        return LocalDate.now(Store.zone()).toString();
    }

    static CircleClient client(Context c) {
        CircleClient api = new CircleClient(new Http.Url(8000, 12000).keep(), InviteClient.BASE, p(c).getString("session", ""), today(c));
        api.studyDay = LocalDate.ofEpochDay(StudyStore.today()).toString();
        api.zone = Store.zone().getRules().getOffset(java.time.Instant.now()).getTotalSeconds() / 60;
        return api;
    }

    /** Runs a call away from the screen, then {@code then} on it, unless the screen has closed. A session that has ended is forgotten here, once. */
    static void ask(Activity a, Function<CircleClient, CircleClient.Answer> call, Consumer<CircleClient.Answer> then) {
        final Context c = a.getApplicationContext();
        new Thread(() -> {
            CircleClient.Answer r;
            try {
                r = call.apply(client(c));
            } catch (RuntimeException e) {
                CrashLog.note(c, "circle call", e);
                r = new CircleClient.Answer();
                r.network = true;
                r.error = CircleClient.DOWN;
            }
            if (r.signedOut) forget(c);
            final CircleClient.Answer got = r;
            a.runOnUiThread(() -> {
                if (!a.isFinishing() && !a.isDestroyed()) then.accept(got);
            });
        }, "circle").start();
    }

    private static final java.util.concurrent.ExecutorService LATER = java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final java.util.concurrent.atomic.AtomicBoolean QUEUED = new java.util.concurrent.atomic.AtomicBoolean();

    /** {@link #sync} without anybody waiting for it: after a change the screen goes on at once. Asked again while one waits, it runs once. */
    static void syncSoon(Context c) {
        final Context app = c.getApplicationContext();
        if (QUEUED.getAndSet(true)) return;
        LATER.execute(() -> {
            QUEUED.set(false);
            try {
                sync(app);
            } catch (RuntimeException e) {
                CrashLog.note(app, "circle sync", e);
            }
        });
    }

    /** Takes a circle that was left or deleted out of the list as last read, so it is not shown while the list is read again. */
    static void drop(Context c, String id) {
        try {
            org.json.JSONObject all = new org.json.JSONObject(p(c).getString("state", ""));
            org.json.JSONArray was = all.getJSONArray("circles"), now = new org.json.JSONArray();
            for (int i = 0; i < was.length(); i++) if (!id.equals(was.getJSONObject(i).optString("id"))) now.put(was.getJSONObject(i));
            p(c).edit().putString("state", all.put("circles", now).toString()).apply();
        } catch (org.json.JSONException ignored) {
        }
    }

    /** Sends the numbers of the last days if there is anybody to see them, then reads the circles again. Not on the main thread. */
    static CircleClient.Answer sync(Context c) {
        CircleClient api = client(c);
        CircleLive.ensure(c);
        CircleLive.push(api, c);
        List<CircleClient.Circle> mine = circles(c);
        boolean seen = false;
        for (CircleClient.Circle x : mine) seen |= (x.shareScore || x.shareHours) && !x.paused;
        List<Object> tell = new ArrayList<>();
        if (StudyCount.wanted(c)) java.util.Collections.addAll(tell, "study", StudyCount.study(c));
        if (seen) java.util.Collections.addAll(tell, told(c));
        CircleClient.Answer s = api.call("sync", tell.toArray());
        if (s.unknown) {   // a server older than the app: one after the other
            if (StudyCount.wanted(c)) api.call("study", "study", StudyCount.study(c));
            if (seen) send(api, c);
        }
        if (s.unknown || s.ok && s.yes("more")) s = api.call("state");
        if (s.ok) {
            ProfileStore.take(c, profile(s), s.str("name"));
            p(c).edit().putString("state", s.text).putString("name", s.str("name")).putLong("sent", System.currentTimeMillis()).apply();
            boolean now = false;   // the first time after joining: the numbers of today go at once
            for (CircleClient.Circle x : circles(c)) now |= (x.shareScore || x.shareHours) && !x.paused;
            if (now && !seen && send(api, c).ok) {
                CircleClient.Answer t = api.call("state");
                if (t.ok) {
                    p(c).edit().putString("state", t.text).apply();
                    after(c, api);
                    return t;
                }
            }
        }
        if (s.ok) after(c, api);
        if (s.signedOut) forget(c);
        return s;
    }

    private static void after(Context c, CircleClient api) {
        CircleTasks.carry(c, api);
        CircleAlerts.news(c);
    }

    /** The numbers of the last days, the hours of the coming ones and the days in a row. The server keeps only what is shared in some circle. */
    private static Object[] told(Context c) {
        List<CircleClient.Day> days = days(c);
        List<Integer> before = new ArrayList<>();
        HistoryStore h = Store.history(c);
        LocalDate today = LocalDate.parse(today(c));
        for (int i = 1; i <= 400; i++) {
            String d = today.minusDays(i).toString();
            DayReport r = h.hasReport(d) ? h.loadReport(d) : null;
            if (r == null) break;
            before.add(r.score);
            if (r.score >= 0 && r.score < CircleRules.RUN_SCORE) break;
        }
        return new Object[]{"days", days, "run", CircleRules.run(days.isEmpty() ? -1 : days.get(days.size() - 1).score, before), "plans", plans(c, today)};
    }

    private static CircleClient.Answer send(CircleClient api, Context c) {
        return api.call("days", told(c));
    }

    /** The profile in an answer of the server; empty when it says none. */
    @SuppressWarnings("unchecked")
    static java.util.Map<String, Object> profile(CircleClient.Answer r) {
        Object o = r.data.get("profile");
        return o instanceof java.util.Map ? (java.util.Map<String, Object>) o : Collections.emptyMap();
    }

    /** When there is study in the next days: hours, and nothing else. */
    private static List<java.util.Map<String, Object>> plans(Context c, LocalDate today) {
        List<java.util.Map<String, Object>> out = new ArrayList<>();
        if (!Modes.schedules(c)) return out;
        Routine base = Store.load(c);
        Overrides ov = Store.overrides(c, base);
        for (int i = 0; i < 8; i++) {
            LocalDate d = today.plusDays(i);
            Plan.DayPlan p = Plan.plan(base, ov, d, Store.zone());
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("day", d.toString());
            m.put("spans", CircleRules.spans(p.sc.slots));
            out.add(m);
        }
        return out;
    }

    /** One day, with when it began and which study slots were kept. */
    private static CircleClient.Day day(DayReport r) {
        CircleClient.Day d = CircleClient.Day.of(r);
        d.first = CircleRules.first(r, Store.zone());
        d.slots = CircleRules.slots(r, Store.zone());
        return d;
    }

    /** The last days: the saved reports, and today as far as it has come. While Simple is used, days without a report do not count. */
    private static List<CircleClient.Day> days(Context c) {
        List<CircleClient.Day> out = new ArrayList<>();
        boolean routine = Modes.schedules(c);
        LocalDate today = LocalDate.parse(today(c));
        HistoryStore h = Store.history(c);
        for (int i = DAYS_BACK; i >= 1; i--) {
            String d = today.minusDays(i).toString();
            DayReport r = h.hasReport(d) ? h.loadReport(d) : null;
            if (r != null) out.add(day(r));
            else if (!routine) out.add(CircleClient.Day.off(d));
        }
        if (routine) out.add(day(DayCloser.today(c)));
        else out.add(CircleClient.Day.off(today.toString()));
        return out;
    }

    /** The app was opened: brings the circles up to date in the background, at most every five minutes, then {@code then} on the screen. */
    static void opened(Activity a, Runnable then) {
        final Context c = a.getApplicationContext();
        long gone = System.currentTimeMillis() - p(c).getLong("sent", 0);
        if (!on(c) || sending || (gone >= 0 && gone < EVERY_MS)) return;
        sending = true;
        new Thread(() -> {
            try {
                sync(c);
                a.runOnUiThread(() -> {
                    if (!a.isFinishing() && !a.isDestroyed()) then.run();
                });
            } catch (RuntimeException e) {
                CrashLog.note(c, "circle sync", e);
            } finally {
                sending = false;
            }
        }, "circle-sync").start();
    }

    /** Sends the day's numbers and reads the circles about once an hour while the app is not open, and soon after a day has ended. */
    public static class CircleJob extends JobService {
        private static final int EVERY_ID = 4202, SOON_ID = 4201;   // 4200 was the same every four hours

        static void schedule(Context context) {
            try {
                Context c = context.getApplicationContext();
                JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if (js == null) return;
                if (!signedIn(c)) {
                    js.cancel(EVERY_ID);
                    js.cancel(SOON_ID);
                } else if (js.getPendingJob(EVERY_ID) == null) {
                    js.schedule(new JobInfo.Builder(EVERY_ID, new ComponentName(c, CircleJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                            .setRequiresBatteryNotLow(true).setPersisted(true).setPeriodic(3600000L).build());
                }
            } catch (RuntimeException e) {
                CrashLog.note(context, "circle schedule", e);
            }
        }

        /** A day has just been closed. */
        static void soon(Context c) {
            try {
                JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if (js == null || !signedIn(c) || js.getPendingJob(SOON_ID) != null) return;
                js.schedule(new JobInfo.Builder(SOON_ID, new ComponentName(c, CircleJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
            } catch (RuntimeException e) {
                CrashLog.note(c, "circle soon", e);
            }
        }

        @Override
        public boolean onStartJob(final JobParameters params) {
            final Context c = getApplicationContext();
            new Thread(() -> {
                try {
                    if (on(c)) sync(c);
                } catch (RuntimeException e) {
                    CrashLog.note(c, "circle job", e);
                }
                jobFinished(params, false);
            }, "circle-job").start();
            return true;
        }

        @Override
        public boolean onStopJob(JobParameters params) {
            return true;
        }
    }
}
