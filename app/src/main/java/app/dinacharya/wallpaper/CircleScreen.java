package app.dinacharya.wallpaper;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What every screen of a circle has: a head with the way back, one column, a line for what went wrong, and the talk with the server. */
abstract class CircleScreen extends LangActivity {
    static final String EXTRA_ID = "circle";
    /** The circles that were read while the app runs, so that a page behind another one has them at once. */
    static final Map<String, CircleClient.Open> SEEN = new HashMap<>();

    protected String id = "";
    protected Kit.Frame frame;
    protected TextView sub, note;
    protected LinearLayout box;
    protected CircleClient.Open open;
    protected boolean front;

    protected void frame(Bundle b, String title, String under, View... ends) {
        CrashLog.install(this);
        frame = Kit.frame(this, title, this::back, ends);
        LinearLayout words = Kit.column(this);
        int at = frame.bar.indexOfChild(frame.title);
        android.view.ViewGroup.LayoutParams lp = frame.title.getLayoutParams();
        frame.bar.removeView(frame.title);
        frame.title.setTextSize(22);
        frame.title.setMaxLines(2);
        frame.title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(frame.title, Ui.wide(this, 0));
        sub = CircleKit.quiet(this, under);
        words.addView(sub, Ui.wide(this, 0));
        frame.bar.addView(words, at, lp);
        CircleKit.asTyped(frame.title);
        box = Kit.column(this);
        box.setClipChildren(false);
        frame.body.addView(box, Ui.wide(this, 0));
        note = Ui.label(this, "", 15, Ui.MUTED, false);
        note.setPaddingRelative(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        frame.body.addView(note, Ui.wide(this, 12));
        Insets.pad(frame.root);
        setContentView(frame.root);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }

    protected void under(String line) {
        sub.setText(line);
        sub.setVisibility(line == null || line.isEmpty() ? View.GONE : View.VISIBLE);
    }

    protected void back() {
        finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        back();
    }

    @Override
    protected void onResume() {
        super.onResume();
        front = true;
    }

    @Override
    protected void onPause() {
        front = false;
        super.onPause();
    }

    /** A page behind this one. */
    protected void go(String page, String... more) {
        Intent i = new Intent(this, CircleMoreActivity.class).putExtra(EXTRA_ID, id).putExtra(CircleMoreActivity.EXTRA_PAGE, page);
        for (int k = 0; k + 1 < more.length; k += 2) i.putExtra(more[k], more[k + 1]);
        startActivity(i);
    }

    protected void person(CircleClient.Person p) {
        if (!p.me) go("person", "person", p.id, "name", p.name);
    }

    // ------------------------------------------------------------------ the server

    private Object[] with(Object... fields) {
        Object[] all = new Object[fields.length + 2];
        all[0] = "circle";
        all[1] = id;
        System.arraycopy(fields, 0, all, 2, fields.length);
        return all;
    }

    /** Asks for something and gives the answer to {@code then} when it is a good one; otherwise says what went wrong. */
    protected void ask(java.util.function.Consumer<CircleClient.Answer> then, String path, Object... fields) {
        Object[] all = with(fields);
        CircleStore.ask(this, api -> api.call(path, all), r -> {
            if (r.ok) {
                note.setText("");
                then.accept(r);
            } else failed(r);
        });
    }

    protected void failed(CircleClient.Answer r) {
        if (r.gone || r.signedOut) {
            CircleKit.failed(this, r);
            SEEN.remove(id);
            finish();
        } else note.setText(r.error);
    }

    /** Sends a change; then the list of circles is read again too, because Home and the Circle tab show it. */
    protected void change(Runnable after, String path, Object... fields) {
        Object[] all = with(fields);
        CircleStore.ask(this, api -> {
            CircleClient.Answer r = api.call(path, all);
            if (r.ok) CircleStore.sync(getApplicationContext());
            return r;
        }, r -> {
            if (!r.ok) CircleKit.failed(this, r);
            else if (after != null) after.run();
        });
    }

    /** Reads the circle again. */
    protected void read(Runnable then) {
        ask(r -> {
            open = new CircleClient.Open(r);
            SEEN.put(id, open);
            then.run();
        }, "open");
    }

    protected void say(String text) {
        Lang.toast(this, text, android.widget.Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ studying

    /** Showing it is a choice of its own in each circle; asked the first time, never assumed. */
    protected void allowed(Runnable then) {
        if (open != null && open.data.yes("shareLive")) {
            askNotifications();
            then.run();
            return;
        }
        CircleKit.sure(this, "Show when you study?", "People in this circle will see that you are studying, and for how long. They do not see what you study. You can switch this off under What I share.", "Show it",
                () -> change(() -> {
                    askNotifications();
                    if (open != null) open.data.data.put("shareLive", true);
                    then.run();
                }, "share", "score", open == null || open.data.yes("shareScore"), "hours", open == null || open.data.yes("shareHours"), "paused", open != null && open.data.yes("paused"), "live", true));
    }

    /** The running clock with its buttons, and the bell of a room, are notifications. */
    protected void askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
    }

    /** "Study now": how long, then the page with the timer. */
    protected void study() {
        if (CircleLive.now(this) != CircleLive.NONE) {
            go("timer");
            return;
        }
        allowed(() -> {
            final long now = System.currentTimeMillis();
            java.util.List<String> names = new java.util.ArrayList<>();
            final java.util.List<Long> ends = new java.util.ArrayList<>();
            SlotNow s = SlotNow.read(this);
            int type = s.kind == Routine.TASK ? Looks.type(s.kind, s.sub) : -1;
            if ((type == Looks.STUDY || type == Looks.AFFAIRS) && s.runEndMs - now > 5 * 60000L && s.runEndMs - now <= 240 * 60000L) {
                names.add(Lang.tr("Until my slot ends") + ", " + CircleLive.clock(this, s.runEndMs));
                ends.add(s.runEndMs);
            }
            for (int m : new int[]{25, 50, 90, 120, 180}) {
                names.add(Lang.tr(m + " minutes"));
                ends.add(now + m * 60000L);
            }
            new DBuilder(this).setTitle("How long will you study?").setItems(names.toArray(new String[0]), (d, w) -> {
                CircleLive.study(this, ends.get(w), false);
                CircleLive.tell(this);
                go("timer");
            }).setNegativeButton("Cancel", null).show();
        });
    }

    // ------------------------------------------------------------------ rooms

    static LiveTimer timer(Map<String, Object> room, long now) {
        return new LiveTimer(now + CircleClient.num(room, "startIn") * 1000L, CircleClient.num(room, "study"), CircleClient.num(room, "rest"), CircleClient.num(room, "rounds"));
    }

    /** Goes into a room that is open, or says that one is coming to it. */
    protected void enter(Map<String, Object> room, Runnable after) {
        final String rid = CircleClient.str(room, "id"), name = CircleClient.str(room, "name");
        final long now = System.currentTimeMillis();
        final LiveTimer t = timer(room, now);
        if (CircleClient.yes(room, "open")) {
            allowed(() -> change(() -> {
                CircleLive.together(this, id, rid, t);
                CircleLive.tell(this);
                go("timer");
            }, "roomgo", "room", rid));
            return;
        }
        final boolean on = !CircleClient.yes(room, "me");
        askNotifications();
        change(() -> {
            CircleLive.remind(this, id, rid, name, on ? t.start : 0);
            say(on ? "You will be reminded when it begins" : "You are not coming any more");
            after.run();
        }, "roomgo", "room", rid, "on", on);
    }

    /** "Every day, 5:00 to 7:00 AM", "Sunday, 10:00 AM" or "Today, 7:00 PM". */
    protected String when(Map<String, Object> room) {
        long now = System.currentTimeMillis();
        LiveTimer t = timer(room, now);
        int every = CircleClient.num(room, "every");
        java.time.ZonedDateTime at = java.time.Instant.ofEpochMilli(t.start).atZone(Store.zone());
        String day = every == 1 ? Lang.tr("Every day") : every == 7 ? Lang.tr("Every week") + ", " + at.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", Lang.locale()))
                : at.toLocalDate().equals(java.time.LocalDate.now(Store.zone())) ? Lang.tr("Today") : at.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMM", Lang.locale()));
        return day + ", " + CircleLive.clock(this, t.start) + " \u2013 " + CircleLive.clock(this, t.end());
    }

    protected static String people(int n) {
        return Lang.tr(n == 0 ? "nobody yet" : n == 1 ? "1 person is going" : n + " people are going");
    }

    /** How long someone has studied, or why they do not: the line under a face. */
    protected String line(CircleClient.Person p, long gone) {
        if ("study".equals(p.live)) return Lang.tr(CircleRules.span(Math.max(1, (p.secs + gone) / 60)));
        if ("break".equals(p.live)) return Lang.tr("On a break");
        if (p.me) {
            String next = next();
            if (!next.isEmpty()) return next;
        }
        return p.today > 0 ? Lang.tr(CircleRules.span(p.today)) + " " + Lang.tr("today") : Lang.tr("Not yet today");
    }

    /** "Next at 2:00": my own next study slot. */
    private String next() {
        try {
            if (!Modes.schedules(this)) return "";
            Routine base = Store.load(this);
            Plan.DayPlan d = Plan.resolve(base, Store.overrides(this, base), System.currentTimeMillis(), Store.zone());
            for (int i = d.cur + 1; i > 0 && i < d.sc.slots.size(); i++) {
                Routine.Block b = d.sc.slots.get(i).block;
                int t = b.kind == Routine.TASK && !b.skipped ? Looks.type(b.kind, b.sub) : -1;
                if (t == Looks.STUDY || t == Looks.AFFAIRS) return Lang.tr("Next at") + " " + CircleLive.clock(this, d.slotStartMs(i));
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "circle next", e);
        }
        return "";
    }

    protected static List<Map<String, Object>> maps(CircleClient.Answer a, String key) {
        return CircleClient.maps(a.data, key);
    }

    protected LinearLayout.LayoutParams plain() {
        return Ui.wide(this, 0);
    }
}
