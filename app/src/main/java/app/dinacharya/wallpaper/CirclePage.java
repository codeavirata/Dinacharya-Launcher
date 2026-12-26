package app.dinacharya.wallpaper;

import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The Groups tab: a person's own study first (it needs no account), then the study groups: the sign-in, the groups this person is in, and the ways to make or join one. */
final class CirclePage extends Page {
    private LinearLayout study, plan, box, page;
    private TextView note;
    private View person;
    private boolean busy, every;
    /** When the server was last asked, on the phone's running clock; 0 for never. */
    private long asked;
    /** The code of a link that was opened before signing in: offered right after it. */
    private String waiting = "";

    CirclePage(MainActivity host) {
        super(host);
    }

    @Override
    String hint() {
        return "Start studying counts your time by subject. The four tools under it are your own and stay on this phone. A study group is a small group of people you know: it ranks the week by everyone's daily score, and nobody can find it without its code.";
    }

    @Override
    void build(LinearLayout body) {
        person = Kit.action(a, Glyph.PERSON, "Your group account", v -> account());
        person.setVisibility(View.GONE);
        body.addView(Kit.head(a, Glyph.PEOPLE, "Study groups", "Alone or with people you know", helpAction("Study groups"), person).view, Ui.wide(a, 0));
        study = Kit.column(a);
        body.addView(study, Ui.wide(a, 0));
        page = body;
        plan = Kit.column(a);
        box = Kit.column(a);
        body.addView(plan, Ui.wide(a, 0));
        body.addView(box, Ui.wide(a, 0));
        note = Ui.label(a, "", 14, Ui.MUTED, false);
        note.setPaddingRelative(a.dp(4), 0, 0, 0);
        body.addView(note, Ui.wide(a, 12));
    }

    @Override
    void refresh() {
        if (!built()) return;
        if (busy || !CircleStore.signedIn(a)) own();
        if (busy) return;
        if (!CircleStore.signedIn(a)) {
            if (box.getChildCount() == 0 || box.getTag() != null) welcome();
            return;
        }
        show();
        long now = android.os.SystemClock.elapsedRealtime();
        if (asked > 0 && now - asked < 60000L) return;   // the page is made again often; the server is asked at most once a minute
        reload();
    }

    // ------------------------------------------------------------------ my own study

    /** Today against the daily goal, the one main button, and the four tools. All of it works without an account and without a network. */
    private void own() {
        study.removeAllViews();
        plan.removeAllViews();
        // for someone who is in a group the groups come first; alone, the own tools do
        boolean first = CircleStore.signedIn(a) && !CircleStore.circles(a).isEmpty();
        if (first != page.indexOfChild(box) < page.indexOfChild(plan)) {
            page.removeView(plan);
            page.addView(plan, first ? page.indexOfChild(box) + 1 : page.indexOfChild(box), Ui.wide(a, 0));
        }
        StudyData d = StudyStore.load(a);
        long t = StudyStore.today(), now = System.currentTimeMillis();
        int day = java.time.LocalDate.ofEpochDay(t).getDayOfWeek().getValue() - 1;
        boolean on = d.running != null && !d.over(now);
        int today = d.minutes(t, t) + (on ? (int) (d.shown(now) / 60000) : 0), run = d.streak(t);
        LinearLayout c = CircleKit.card(a, study, 14);
        LinearLayout r = Kit.line(a);
        View ring = new CircleDraw.Ring(a, today / (float) d.dayGoal, CircleDraw.full(), CircleDraw.pale(), 124, 11, Lang.tr(CircleRules.span(today)), Lang.tr("Goal") + " " + Lang.tr(CircleRules.span(d.dayGoal)));
        r.addView(ring);
        LinearLayout w = Kit.column(a);
        w.addView(CircleKit.own(a, on ? d.running.isEmpty() ? Lang.tr("Study") : d.running : Lang.tr("Studied today"), 15, Ui.MUTED, false), Ui.wide(a, 0));
        if (on && !d.paused()) {
            android.widget.Chronometer k = new android.widget.Chronometer(a);
            k.setBase(android.os.SystemClock.elapsedRealtime() + (d.goal > 0 ? d.endsAt() - now : -d.shown(now)));
            k.setCountDown(d.goal > 0);
            k.setTextSize(32);
            k.setTypeface(Ui.head());
            k.setTextColor(Ui.TEAL_DARK);
            k.setIncludeFontPadding(false);
            CircleKit.asTyped(k);
            k.start();
            w.addView(k, Ui.wide(a, 4));
            w.addView(CircleKit.quiet(a, d.goal > 0 ? Lang.tr("Until") + " " + CircleLive.clock(a, d.endsAt()) : Lang.tr("Studying")), Ui.wide(a, 4));
        } else {
            int gone = d.dayGoal - today;
            String say = on ? Lang.tr("Paused") : today == 0 ? Lang.tr("Start your first session") : gone > 0 ? Lang.tr(CircleRules.span(gone)) + " " + Lang.tr("to go") : Lang.tr("Goal reached");
            w.addView(CircleKit.own(a, say, 20, Ui.INK, true), Ui.wide(a, 2));
            if (run > 1) w.addView(CircleKit.own(a, Lang.tr(run + " days in a row"), 14, Ui.TEAL_DARK, true), Ui.wide(a, 6));
        }
        r.addView(w, CircleKit.after(a, 20));
        c.addView(r, Ui.wide(a, 0));
        c.addView(Kit.answer(a, true, on ? Glyph.TIMER : Glyph.PLAY, on ? "Open the timer" : "Start studying", v -> StudyActivity.open(a, StudyActivity.TIMER)), Ui.wide(a, 18));

        int[] v = new int[7];
        for (int i = 0; i < 7; i++) v[i] = i == day ? today : d.minutes(t - day + i, t - day + i);
        int week = 0;
        for (int x : v) week += x;
        c = CircleKit.card(a, study, 10);
        c.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(12));
        c.addView(CircleKit.head(a, "This week", CircleKit.own(a, Lang.tr(CircleRules.span(week)), 15, Ui.INK, true)), Ui.wide(a, 0));
        c.addView(new CircleDraw.Days(a, v, d.dayGoal, day, CircleKit.days()), Ui.wide(a, 12));
        c.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
        c.setContentDescription(Lang.tr("This week") + ", " + Lang.tr(CircleRules.span(week)) + ", " + Lang.tr("Time by subject"));
        c.setOnClickListener(x -> StudyActivity.open(a, StudyActivity.TIME));

        StudyData.Exam e = d.next(t);
        int[] p = d.progress();
        int due = d.due(t).size(), left = e == null ? 0 : (int) (e.day - t);
        List<StudyData.Test> tests = d.testsByDay();
        CircleKit.section(a, plan, "Your preparation", null, 26);
        LinearLayout l = CircleKit.list(a, plan, 8);
        tool(l, Glyph.CHECKLIST, Looks.EXERCISE, "Syllabus", p[1] == 0 ? Lang.tr("Add your topics") : Lang.tr(p[0] + " of " + p[1] + " topics done"), p[1] == 0 ? null : value(p[0] * 100 / p[1] + "%"), StudyActivity.SYLLABUS);
        tool(l, Glyph.SWAP, Looks.OWN, "Revision", Lang.tr(due == 0 ? "Nothing for today" : "Waiting for you today"), due == 0 ? null : CircleKit.tag(a, StudyStore.topics(due), Looks.OWN), StudyActivity.REVISE);
        tool(l, Glyph.CHART, Looks.STUDY, "Mock tests", tests.isEmpty() ? Lang.tr("Add your marks") : Lang.tr("Latest score"), tests.isEmpty() ? null : value(tests.get(tests.size() - 1).percent() + "%"), StudyActivity.TESTS);
        tool(l, Glyph.CALENDAR, Looks.MEAL, "Exam countdown", e == null ? Lang.tr("Add your exam") : e.name, e == null ? null : value(Lang.tr(left == 0 ? "Today" : left == 1 ? "Tomorrow" : left + " days")), StudyActivity.EXAMS);
    }

    private View value(String s) {
        TextView t = CircleKit.own(a, s, 16, Ui.INK, true);
        t.setMaxLines(1);
        return t;
    }

    /** One tool: its icon, its name, what it says now and the one number that matters. {@code line} is in the person's language already. */
    private void tool(LinearLayout into, int glyph, int type, String name, String line, View end, String page) {
        LinearLayout r = CircleKit.tap(a, into, CircleKit.icon(a, glyph, type), Lang.tr(name), line, end == null ? Kit.chevron(a) : end, () -> StudyActivity.open(a, page));
        TextView t = (TextView) ((LinearLayout) r.getChildAt(1)).getChildAt(1);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
    }

    /** Nothing here depends on Pro or on ads until a button is tapped, so their news changes nothing. */
    @Override
    void monetizationChanged() {
    }

    @Override
    long maxAgeMs() {
        return 60000L;
    }

    /** One short card: what a group is, the sign-in, and what the others see. The name comes from the Google account and can be changed later. */
    private void welcome() {
        box.removeAllViews();
        box.setTag(null);
        person.setVisibility(View.GONE);
        note.setText("");
        CircleKit.section(a, box, "Your groups", null, 26);
        LinearLayout c = CircleKit.empty(a, box, Glyph.PEOPLE, Looks.STUDY, "Study with your friends", "See who is studying now and who used the week best.", 8);
        AccountStore acc = new AccountStore(a);
        String first = acc.firstName();
        c.addView(Kit.answer(a, true, -1, first.isEmpty() ? "Continue with Google" : Lang.tr("Continue as") + " " + first, v -> {
            if (!first.isEmpty()) signIn(first);
            else CircleKit.type(a, "Your name in groups", null, "Name", "", 24, false, "Continue", this::signIn);
        }), Ui.wide(a, 20));
        TextView see = Ui.label(a, "Others see your name, daily score and study hours. Never your apps, messages or location.", 13, Ui.MUTED, false);
        see.setGravity(android.view.Gravity.CENTER);
        c.addView(see, Ui.wide(a, 14));
        LinearLayout links = Kit.line(a);
        links.addView(Kit.link(a, "Terms", v -> CircleKit.web(a, "terms.html")));
        links.addView(Kit.link(a, "Privacy policy", v -> CircleKit.web(a, "privacy.html")));
        c.addView(links, new LinearLayout.LayoutParams(-2, -2));
        c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), a.dp(4));
    }

    private void signIn(final String name) {
        if (busy) return;
        if (name.isEmpty()) {
            note.setText("Type your name first.");
            return;
        }
        busy = true;
        note.setText("One moment…");
        a.signInToCircle(new PickerAuth.Callback() {
            @Override
            public void token(String accessToken) {
                CircleStore.ask(a, api -> api.call("signin", "token", accessToken, "name", name), r -> {
                    busy = false;
                    if (!r.ok) {
                        note.setText(r.error);
                        return;
                    }
                    note.setText("");
                    asked = 0;
                    CircleStore.signedInAs(a, r.str("session"), r.str("name"));
                    refresh();
                    if (!waiting.isEmpty()) offer(waiting);
                });
            }

            @Override
            public void failed(String message, boolean useCodeInstead) {
                busy = false;
                note.setText(message);
            }
        });
    }

    /** Reads the circles again, and sends today's numbers with it. */
    private void reload() {
        asked = android.os.SystemClock.elapsedRealtime();
        CircleStore.ask(a, api -> CircleStore.sync(a.getApplicationContext()), r -> {
            if (r.signedOut) {
                refresh();
                note.setText(r.error);
            } else {
                show();
                note.setText(r.ok ? "" : r.error);
            }
        });
    }

    private void show() {
        own();
        List<CircleClient.Circle> mine = CircleStore.circles(a);
        box.removeAllViews();
        box.setTag("in");
        person.setVisibility(View.VISIBLE);
        forYou(mine);
        CircleKit.section(a, box, "Your groups", null, 26);
        if (mine.isEmpty() && CircleStore.known(a)) CircleKit.empty(a, box, Glyph.PEOPLE, Looks.STUDY, "You are not in a group yet", "Make one and send its code to your friends, or type the code a friend sent you.", 8);
        for (int i = 0; i < mine.size(); i++) box.addView(circle(mine.get(i)), Ui.wide(a, i == 0 ? 8 : 10));
        CircleKit.pair(a, box, Kit.answer(a, false, Glyph.PLUS, "Create a group", v -> create()), Kit.answer(a, false, Glyph.INVITE, "Join with a code", v -> join()), 14);
    }

    /** One circle: its small ring, my role in it, who studies now, and my place or, for a mentor, who needs help. */
    private View circle(CircleClient.Circle c) {
        LinearLayout card = Kit.card(a);
        card.setPadding(a.dp(16), a.dp(16), a.dp(12), a.dp(16));
        LinearLayout r = Kit.line(a);
        r.addView(new CircleDraw.Mini(a, c));
        LinearLayout w = Kit.column(a);
        LinearLayout h = Kit.line(a);
        TextView n = CircleKit.own(a, c.name, 17, Ui.INK, true);
        n.setMaxLines(2);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        h.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        if (c.owner || c.mentor) h.addView(CircleKit.tag(a, Lang.tr(c.owner ? "Owner" : "Mentor"), Looks.AFFAIRS), Kit.start(a, -2, -2, 8));
        w.addView(h, Ui.wide(a, 0));
        boolean live = c.studying > 0 && CircleStore.fresh(a);
        w.addView(CircleKit.own(a, c.mentor ? Lang.tr("You are the mentor of " + Math.max(0, c.ok + c.late + c.none)) : Lang.tr(CircleClient.members(c.members)) + (live ? ", " + Lang.tr(c.studying + " studying now") : ""), 14, Ui.MUTED, false), Ui.wide(a, 3));
        w.addView(CircleKit.own(a, Lang.tr(!c.mentor ? status(c) : c.need == 0 ? "Everyone is on the way" : c.need == 1 ? "1 person needs you today" : c.need + " people need you today"), 14, Ui.TEAL_DARK, true), Ui.wide(a, 3));
        r.addView(w, CircleKit.after(a, 16));
        r.addView(Kit.chevron(a), Kit.start(a, a.dp(22), a.dp(22), 4));
        card.addView(r, Ui.wide(a, 0));
        card.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
        card.setOnClickListener(v -> open(c.id));
        return card;
    }

    // ------------------------------------------------------------------ what waits for me

    private void forYou(List<CircleClient.Circle> mine) {
        List<CircleAlerts.Item> all = CircleAlerts.read(a);
        if (all.isEmpty()) return;
        CircleKit.section(a, box, "For you", null, 26);
        LinearLayout l = CircleKit.list(a, box, 8);
        int n = 0;
        for (final CircleAlerts.Item i : all) {
            if (n++ >= (every ? 20 : 3)) break;
            View end;
            if (!i.type.equals("word")) end = CircleKit.small(a, i.type.equals("notice") ? "Read" : i.type.equals("asks") ? "See" : "Open", v -> away(i));
            else if (i.kind.equals("note")) end = CircleKit.small(a, "Read", v -> note(i));
            else if (i.kind.equals("lighter")) end = CircleKit.small(a, "See", v -> CircleDay.offer(a, i.name, () -> seen(i)));
            else if (i.kind.equals("together")) end = CircleKit.small(a, "Rooms", v -> {
                seen(i);
                more(i.circle, "rooms");
            });
            else if (i.kind.equals("nudge") || i.kind.equals("thanks")) end = CircleKit.small(a, "OK", v -> seen(i));
            else end = CircleKit.small(a, "Thank", v -> {
                CircleStore.ask(a, api -> api.call("word", "circle", i.circle, "person", i.by, "kind", "thanks"), r -> {
                });
                seen(i);
            });
            CircleKit.item(a, l, i.by.isEmpty() ? null : CircleKit.face(a, i.by, i.name, 40), i.title(), i.line(a), end);
        }
        if (all.size() > 3 && !every) box.addView(Kit.link(a, "Show " + (all.size() - 3) + " more", v -> {
            every = true;
            show();
        }), Ui.wide(a, 2));
    }

    private void away(CircleAlerts.Item i) {
        if (i.type.equals("notice")) more(i.circle, "notices");
        else if (i.type.equals("asks")) more(i.circle, "join");
        else open(i.circle);
    }

    private void more(String circle, String page) {
        a.startActivity(new Intent(a, CircleMoreActivity.class).putExtra(CircleScreen.EXTRA_ID, circle).putExtra(CircleMoreActivity.EXTRA_PAGE, page));
    }

    private void note(CircleAlerts.Item i) {
        LinearLayout in = CircleKit.sheet(a);
        in.addView(CircleKit.own(a, i.text, 17, Ui.INK, false), Ui.wide(a, 4));
        new DBuilder(a).setTitle(i.name).setView(in).setPositiveButton("Got it", (d, w) -> seen(i)).show();
    }

    private void seen(CircleAlerts.Item i) {
        CircleStore.ask(a, api -> {
            CircleClient.Answer r = api.call("seen", "id", i.id);
            if (r.ok) CircleStore.sync(a.getApplicationContext());
            return r;
        }, r -> {
            if (r.ok) show();
            else problem(r);
        });
    }

    static String status(CircleClient.Circle c) {
        if (c.paused) return "Sharing is paused for today";
        if (!c.shareScore) return "You do not share your score here";
        return c.rank > 0 ? CircleClient.place(c.rank) : "No score yet this week";
    }

    private void open(String id) {
        a.startActivity(new Intent(a, CircleActivity.class).putExtra(CircleScreen.EXTRA_ID, id));
    }

    // ------------------------------------------------------------------ making and joining

    private void create() {
        final EditText e = CircleKit.field(a, "Name of the group", "", 40, false);
        LinearLayout in = CircleKit.sheet(a);
        in.addView(e, Ui.wide(a, 4));
        final boolean[] guide = {false};
        final LinearLayout how = Kit.column(a);
        in.addView(how, Ui.wide(a, 8));
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            how.removeAllViews();
            CircleKit.choice(a, how, "We study together", "You are in the ranking like everyone else", !guide[0], () -> {
                guide[0] = false;
                draw[0].run();
            });
            CircleKit.choice(a, how, "I am the mentor", "You guide the others, give tasks and are in no ranking", guide[0], () -> {
                guide[0] = true;
                draw[0].run();
            });
        };
        draw[0].run();
        TextView wrong = CircleKit.wrong(a, in);
        CircleKit.stay(new DBuilder(a).setTitle("Create a group").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Create", null).show(), wrong, () -> {
            String name = e.getText().toString().trim();
            if (name.isEmpty()) return "Type a name for the group.";
            CircleStore.ask(a, api -> api.call("create", "name", name, "pro", CircleKit.pro(a), "mentor", guide[0]), r -> {
                if (r.ok) {
                    reload();
                    open(r.str("circle"));
                } else problem(r);
            });
            return null;
        });
        CircleKit.keyboard(e);
    }

    private void join() {
        CircleKit.ask(a, "Join with a code", null, "Code", "", 60, true, "Continue", typed -> {
            String code = CircleClient.code(typed);
            if (code.isEmpty()) return "A code has 8 letters and numbers";
            offer(code);
            return null;
        });
    }

    /** Shows whose circle a code opens and what its people will see, before anything is joined. */
    void offer(final String code) {
        if (code.isEmpty()) return;
        waiting = code;
        if (!CircleStore.signedIn(a)) {
            a.toastText("Sign in first. Then you can join.");
            return;
        }
        waiting = "";
        CircleStore.ask(a, api -> api.call("look", "code", code), r -> {
            if (!r.ok) {
                problem(r);
                return;
            }
            if (r.yes("already")) {
                open(r.str("circle"));
                return;
            }
            if (r.yes("waits")) {
                a.toastText("You have asked already. A mentor has to accept you.");
                return;
            }
            final boolean ask = r.yes("ask");
            LinearLayout in = CircleKit.sheet(a);
            in.addView(CircleKit.own(a, r.str("name"), 22, Ui.INK, true), Ui.wide(a, 0));
            in.addView(CircleKit.own(a, Lang.tr("Owner") + ": " + r.str("owner") + " \u00B7 " + Lang.tr(CircleClient.members(r.num("members"))), 15, Ui.MUTED, false), Ui.wide(a, 2));
            in.addView(Ui.label(a, "People in it will see your name, your daily score with plan and focus, and your study hours. You can change this at any time.", 15, Ui.INK, false), Ui.wide(a, 12));
            if (ask) in.addView(Ui.label(a, "A mentor has to accept you first.", 15, Ui.TEAL_DARK, true), Ui.wide(a, 10));
            new DBuilder(a).setTitle("Join this group?").setView(in).setNegativeButton("Cancel", null)
                    .setPositiveButton(ask ? "Ask to join" : "Join", (d, w) -> CircleStore.ask(a, api -> api.call("join", "code", code, "pro", CircleKit.pro(a)), j -> {
                        if (j.ok && j.yes("asked")) a.toastText("Your request was sent. You are in when a mentor accepts it.");
                        else if (j.ok) {
                            reload();
                            open(j.str("circle"));
                        } else problem(j);
                    })).show();
        });
    }

    private void problem(CircleClient.Answer r) {
        CircleKit.failed(a, r);
        if (r.signedOut) refresh();
    }

    // ------------------------------------------------------------------ the account

    private void account() {
        final List<String> names = new ArrayList<>();
        final List<Runnable> acts = new ArrayList<>();
        names.add("Change your name");
        acts.add(() -> CircleKit.type(a, "Your name in groups", null, "Name", CircleStore.name(a), 24, false, "Save", name -> CircleStore.ask(a, api -> api.call("name", "name", name), r -> {
            if (r.ok) {
                CircleStore.setName(a, r.str("name"));
                show();
            } else problem(r);
        })));
        names.add("Blocked people");
        acts.add(this::blocked);
        names.add("Sign out of study groups");
        acts.add(() -> CircleKit.sure(a, "Sign out of study groups?", "You stay in your groups, but this phone sends nothing until you sign in again.", "Sign out", () -> CircleStore.ask(a, api -> api.call("signout"), r -> {
            CircleStore.forget(a);   // also when the server is away: the session is gone from this phone
            refresh();
        })));
        names.add("Delete my group account");
        acts.add(() -> CircleKit.sureRed(a, "Delete your group account?", "You leave every group, and your name and all your numbers are deleted from the server. This cannot be undone. Your routine on this phone stays.",
                "Delete", () -> CircleStore.ask(a, api -> api.call("delete"), r -> {
                    if (r.ok) {
                        CircleStore.forget(a);
                        refresh();
                        a.toastText("Your group account is deleted");
                    } else problem(r);
                })));
        new DBuilder(a).setTitle("Your group account").setItems(names.toArray(new String[0]), (d, w) -> acts.get(w).run()).show();
    }

    private void blocked() {
        CircleStore.ask(a, api -> api.call("state"), r -> {
            if (!r.ok) {
                problem(r);
                return;
            }
            final List<CircleClient.Person> who = CircleClient.people(r, "blocked");
            if (who.isEmpty()) {
                a.toastText("You have not blocked anyone");
                return;
            }
            LinearLayout in = CircleKit.sheet(a);
            in.addView(Ui.label(a, "You and a blocked person do not see each other in any group. Tap a name to unblock.", 15, Ui.MUTED, false), Ui.wide(a, 0));
            final android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
            for (CircleClient.Person p : who) {
                LinearLayout row = Kit.line(a);
                row.setMinimumHeight(a.dp(56));
                row.addView(CircleKit.mark(a, p));
                row.addView(CircleKit.own(a, p.name, 17, Ui.INK, true), CircleKit.after(a, 14));
                row.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
                row.setOnClickListener((View v) -> {
                    if (dlg[0] != null) dlg[0].dismiss();
                    CircleStore.ask(a, api -> api.call("block", "person", p.id, "on", false), x -> {
                        if (x.ok) reload();
                        else problem(x);
                    });
                });
                in.addView(row, Ui.wide(a, 6));
            }
            dlg[0] = new DBuilder(a).setTitle("Blocked people").setView(in).setPositiveButton("Close", null).show();
        });
    }
}
