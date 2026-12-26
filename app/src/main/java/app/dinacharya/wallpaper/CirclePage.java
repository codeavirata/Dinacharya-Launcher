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
    private LinearLayout study, box;
    private TextView note;
    private View person;
    private boolean busy;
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
        body.addView(heading("Your groups"), Ui.wide(a, 28));
        box = Kit.column(a);
        body.addView(box, Ui.wide(a, 0));
        note = Ui.label(a, "", 14, Ui.MUTED, false);
        note.setPaddingRelative(a.dp(4), 0, 0, 0);
        body.addView(note, Ui.wide(a, 12));
    }

    private TextView heading(String text) {
        TextView t = Ui.label(a, text, 17, Ui.INK, true);
        t.setPaddingRelative(a.dp(4), 0, 0, 0);
        return t;
    }

    @Override
    void refresh() {
        if (!built()) return;
        own();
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

    /** The one main thing to do here, and the four tools. All of it works without an account and without a network. */
    private void own() {
        study.removeAllViews();
        StudyData d = StudyStore.load(a);
        long t = StudyStore.today(), now = System.currentTimeMillis(), monday = t - (java.time.LocalDate.ofEpochDay(t).getDayOfWeek().getValue() - 1);
        boolean on = d.running != null && !d.over(now);
        LinearLayout c = CircleKit.card(a, study, 14);
        LinearLayout r = Kit.line(a);
        LinearLayout w = Kit.column(a);
        w.addView(CircleKit.quiet(a, on ? d.running.isEmpty() ? Lang.tr("Study") : d.running : Lang.tr("Studied today")), Ui.wide(a, 0));
        if (on && !d.paused()) {
            android.widget.Chronometer k = new android.widget.Chronometer(a);
            k.setBase(android.os.SystemClock.elapsedRealtime() + (d.goal > 0 ? d.endsAt() - now : -d.shown(now)));
            k.setCountDown(d.goal > 0);
            k.setTextSize(34);
            k.setTypeface(Ui.head());
            k.setTextColor(Ui.TEAL_DARK);
            k.setIncludeFontPadding(false);
            CircleKit.asTyped(k);
            k.start();
            w.addView(k, Ui.wide(a, 4));
        } else w.addView(Ui.display(a, on ? StudyActivity.clock(d.shown(now)) : Lang.tr(CircleRules.span(d.minutes(t, t))), 34, Ui.INK), Ui.wide(a, 2));
        r.addView(w, Kit.grow());
        r.addView(CircleKit.small(a, "By subject", v -> StudyActivity.open(a, StudyActivity.TIME)));
        c.addView(r, Ui.wide(a, 0));
        c.addView(CircleKit.quiet(a, on ? d.paused() ? Lang.tr("Paused") : d.goal > 0 ? Lang.tr("Until") + " " + CircleLive.clock(a, d.endsAt()) : Lang.tr("Studying")
                : Lang.tr("This week") + ": " + Lang.tr(CircleRules.span(d.minutes(monday, t)))), Ui.wide(a, 2));
        c.addView(Kit.answer(a, true, on ? Glyph.TIMER : Glyph.PLAY, on ? "Open the timer" : "Start studying", v -> StudyActivity.open(a, StudyActivity.TIMER)), Ui.wide(a, 16));

        StudyData.Exam e = d.next(t);
        int[] p = d.progress();
        int due = d.due(t).size();
        java.util.List<StudyData.Test> tests = d.testsByDay();
        int left = e == null ? 0 : (int) (e.day - t);
        CircleKit.pair(a, study, tool(Glyph.CALENDAR, "Exam countdown", e == null ? Lang.tr("Add your exam") : e.name + " \u00B7 " + Lang.tr(left == 0 ? "Today" : left == 1 ? "Tomorrow" : left + " days"), StudyActivity.EXAMS),
                tool(Glyph.CHECKLIST, "Syllabus", p[1] == 0 ? Lang.tr("Add your topics") : Lang.tr(p[0] * 100 / p[1] + "% done"), StudyActivity.SYLLABUS), 10);
        CircleKit.pair(a, study, tool(Glyph.SWAP, "Revision", due == 0 ? Lang.tr("Nothing for today") : StudyStore.topics(due), StudyActivity.REVISE),
                tool(Glyph.CHART, "Mock tests", tests.isEmpty() ? Lang.tr("Add your marks") : Lang.tr("Latest") + ": " + tests.get(tests.size() - 1).percent() + "%", StudyActivity.TESTS), 8);
    }

    /** One tool: its icon, its name and the one number that matters. {@code line} is in the person's language already. */
    private View tool(int glyph, String name, String line, String page) {
        LinearLayout c = Kit.card(a);
        int in = a.dp(16);
        c.setPadding(in, in, in, in);
        Glyph g = new Glyph(a, glyph, Ui.TEAL_DARK);
        c.addView(g, new LinearLayout.LayoutParams(a.dp(24), a.dp(24)));
        c.addView(Ui.label(a, name, 15, Ui.INK, true), Ui.wide(a, 12));
        TextView t = CircleKit.quiet(a, line);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(t, Ui.wide(a, 2));
        c.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
        c.setContentDescription(Lang.tr(name) + ", " + line);
        c.setOnClickListener(v -> StudyActivity.open(a, page));
        return c;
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
        LinearLayout c = CircleKit.card(a, box, 12);
        c.addView(Ui.label(a, "Study with your friends", 20, Ui.INK, true), Ui.wide(a, 0));
        c.addView(Ui.label(a, "See who is studying now and who used the week best.", 15, Ui.MUTED, false), Ui.wide(a, 4));
        AccountStore acc = new AccountStore(a);
        String first = acc.firstName();
        c.addView(Kit.answer(a, true, -1, first.isEmpty() ? "Continue with Google" : Lang.tr("Continue as") + " " + first, v -> {
            if (!first.isEmpty()) signIn(first);
            else CircleKit.type(a, "Your name in groups", null, "Name", "", 24, false, "Continue", this::signIn);
        }), Ui.wide(a, 16));
        c.addView(Ui.label(a, "Others see your name, daily score and study hours. Never your apps, messages or location.", 13, Ui.MUTED, false), Ui.wide(a, 12));
        LinearLayout links = Kit.line(a);
        links.addView(Kit.link(a, "Terms", v -> CircleKit.web(a, "terms.html")));
        links.addView(Kit.link(a, "Privacy policy", v -> CircleKit.web(a, "privacy.html")));
        c.addView(links, Ui.wide(a, 0));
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
        List<CircleClient.Circle> mine = CircleStore.circles(a);
        box.removeAllViews();
        box.setTag("in");
        person.setVisibility(View.VISIBLE);
        for (CircleClient.Circle c : mine) box.addView(circle(c), Ui.wide(a, 12));
        if (mine.isEmpty() && CircleStore.known(a)) {
            box.addView(CircleKit.words(a, "You are not in a group yet", "Make one and send its code to your friends, or type the code a friend sent you."), Ui.wide(a, 12));
        }
        forYou(mine);
        CircleKit.pair(a, box, Kit.answer(a, true, -1, "Create a group", v -> create()), Kit.answer(a, false, -1, "Join with a code", v -> join()), 20);
    }

    /** One circle: its small ring, who studies now, and my place in it or, for a mentor, who needs help. */
    private View circle(CircleClient.Circle c) {
        LinearLayout card = Kit.card(a);
        LinearLayout r = Kit.line(a);
        r.addView(new CircleDraw.Mini(a, c));
        LinearLayout w = Kit.column(a);
        w.addView(CircleKit.own(a, c.name, 18, Ui.INK, false), Ui.wide(a, 0));
        boolean live = c.studying > 0 && CircleStore.fresh(a);
        w.addView(CircleKit.quiet(a, c.mentor ? Lang.tr("You are the mentor of " + Math.max(0, c.ok + c.late + c.none)) : Lang.tr(live ? c.studying + " studying now" : CircleClient.members(c.members))), Ui.wide(a, 2));
        w.addView(CircleKit.own(a, Lang.tr(!c.mentor ? status(c) : c.need == 0 ? "Everyone is on the way" : c.need == 1 ? "1 person needs you today" : c.need + " people need you today"), 13, Ui.TEAL_DARK, true), Ui.wide(a, 2));
        r.addView(w, CircleKit.after(a, 16));
        r.addView(Kit.chevron(a));
        card.addView(r, Ui.wide(a, 0));
        card.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
        card.setOnClickListener(v -> open(c.id));
        return card;
    }

    // ------------------------------------------------------------------ what waits for me

    private void forYou(List<CircleClient.Circle> mine) {
        List<CircleAlerts.Item> all = CircleAlerts.read(a);
        if (all.isEmpty()) return;
        LinearLayout c = CircleKit.card(a, box, 20);
        c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), Ui.dp(a, 8));
        c.addView(CircleKit.head(a, "For you", null), Ui.wide(a, 0));
        LinearLayout l = Kit.column(a);
        c.addView(l, Ui.wide(a, 0));
        int n = 0;
        for (final CircleAlerts.Item i : all) {
            if (n++ >= 8) break;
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
        new DBuilder(a).setTitle("Create a group").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Create", (d, w) -> {
            String name = e.getText().toString().trim();
            if (name.isEmpty()) {
                a.toastText("Type a name for the group.");
                return;
            }
            CircleStore.ask(a, api -> api.call("create", "name", name, "pro", CircleKit.pro(a), "mentor", guide[0]), r -> {
                if (r.ok) {
                    reload();
                    open(r.str("circle"));
                } else problem(r);
            });
        }).show();
    }

    private void join() {
        CircleKit.type(a, "Join with a code", null, "Code", "", 60, true, "Continue", typed -> {
            String code = CircleClient.code(typed);
            if (code.isEmpty()) a.toastText("A code has 8 letters and numbers");
            else offer(code);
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
        acts.add(() -> CircleKit.sure(a, "Delete your group account?", "You leave every group, and your name and all your numbers are deleted from the server. This cannot be undone. Your routine on this phone stays.",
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
