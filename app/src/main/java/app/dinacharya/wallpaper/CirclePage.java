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
    private LinearLayout study, box, weekBox, plan;
    /** Between the week and the tools, for those without Pro; none while study time runs. */
    private AdSlot adSlot;
    private TextView note, clock;
    private View person, search;
    private boolean busy, every;
    /** When the server was last asked, on the phone's running clock; 0 for never. */
    private long asked;
    /** The code of a link that was opened before signing in: offered right after it. */
    private String waiting = "";
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (clock == null || !clock.isAttachedToWindow()) return;
            StudyData d = StudyStore.load(a);
            clock.setText(HallKit.clock(StudyCount.mine(d, StudyStore.today(), StudyStore.today())));
            if (d.running != null && !d.paused()) clock.postDelayed(this, 1000);
        }
    };

    CirclePage(MainActivity host) {
        super(host);
    }

    @Override
    String hint() {
        return "Tap a subject and your lamp is lit: the time runs, and your groups see that you study. A group ranks its people by the time they studied. Your syllabus, revision, tests and exams are under it; they are your own and stay on this phone.";
    }

    @Override
    void build(LinearLayout body) {
        LinearLayout head = Kit.line(a);
        head.setPaddingRelative(a.dp(4), 0, 0, 0);
        TextView t = Ui.display(a, "Groups", 26, Ui.INK);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        head.addView(t, Kit.grow());
        search = Kit.action(a, Glyph.SEARCH, "Find a group", v -> HallActivity.open(a, HallActivity.FIND, null));
        person = Kit.action(a, Glyph.PERSON, "Your group account", v -> account());
        ((Glyph) search).setColor(Ui.INK);
        ((Glyph) person).setColor(Ui.INK);
        head.addView(search);
        head.addView(person);
        head.setMinimumHeight(a.dp(48));
        body.addView(head, Ui.wide(a, 0));
        study = Kit.column(a);
        body.addView(study, Ui.wide(a, 0));
        box = Kit.column(a);
        weekBox = Kit.column(a);
        plan = Kit.column(a);
        body.addView(box, Ui.wide(a, 0));
        note = Ui.label(a, "", 14, Ui.MUTED, false);
        note.setPaddingRelative(a.dp(4), 0, 0, 0);
        body.addView(note, Ui.wide(a, 12));
        body.addView(weekBox, Ui.wide(a, 0));
        adSlot = new AdSlot(a, AdSlot.FLOW, R.string.admob_banner_groups_id, R.string.admob_native_groups_id);
        body.addView(adSlot, Ui.wide(a, 0));
        body.addView(plan, Ui.wide(a, 0));
    }

    @Override
    void refresh() {
        if (!built()) return;
        open = CircleStore.pro(a);
        if (busy || !open || !CircleStore.signedIn(a)) own();
        if (busy) return;
        if (!open) {
            locked();
            return;
        }
        if (!CircleStore.signedIn(a)) {
            if (box.getChildCount() == 0 || !"welcome".equals(box.getTag())) welcome();
            return;
        }
        show();
        long now = android.os.SystemClock.elapsedRealtime();
        if (asked > 0 && now - asked < 60000L) return;   // the page is made again often; the server is asked at most once a minute
        reload();
    }

    // ------------------------------------------------------------------ my own study

    /** Today in large figures against the daily goal, and a play button for each subject. All of it works without an account and without a network. */
    private void own() {
        study.removeAllViews();
        weekBox.removeAllViews();
        plan.removeAllViews();
        StudyData d = StudyStore.load(a);
        long t = StudyStore.today(), now = System.currentTimeMillis();
        if (d.over(now)) {
            StudyStore.finish(a);
            d = StudyStore.load(a);
        }
        int today = StudyCount.mine(d, t, t), run = d.streak(t);
        LinearLayout c = CircleKit.card(a, study, 14);
        c.setPadding(a.dp(16), a.dp(18), a.dp(16), a.dp(6));
        LinearLayout r = Kit.line(a);
        r.setGravity(android.view.Gravity.BOTTOM);
        r.setPadding(a.dp(4), 0, a.dp(4), 0);
        LinearLayout w = Kit.column(a);
        w.addView(Ui.label(a, "Today", 14, Ui.MUTED, false), Ui.wide(a, 0));
        clock = HallKit.figures(a, HallKit.clock(today), 46, Ui.INK);
        w.addView(clock, Ui.wide(a, 4));
        r.addView(w, new LinearLayout.LayoutParams(-2, -2));   // the time is always shown whole; the words beside it take what is left
        LinearLayout g = Kit.column(a);
        g.setGravity(android.view.Gravity.END);
        TextView goal = CircleKit.own(a, Lang.tr("Goal") + " " + Lang.tr(CircleRules.span(d.dayGoal)), 14, Ui.MUTED, false);
        goal.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
        g.addView(goal, new LinearLayout.LayoutParams(-2, -2));
        if (run > 1) {
            TextView row = CircleKit.own(a, Lang.tr(run + " days in a row"), 14, Ui.TEAL_DARK, true);
            row.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
            g.addView(row, new LinearLayout.LayoutParams(-2, -2));
        }
        g.setPadding(0, a.dp(6), 0, a.dp(8));
        g.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 10, Ui.RIPPLE));
        g.setContentDescription(Lang.tr("Daily goal") + ", " + Lang.tr(CircleRules.span(d.dayGoal)));
        g.setOnClickListener(v -> StudyActivity.open(a, StudyActivity.TIME));
        LinearLayout.LayoutParams rest = new LinearLayout.LayoutParams(0, -2, 1f);
        rest.setMarginStart(a.dp(12));
        r.addView(g, rest);
        c.addView(r, Ui.wide(a, 0));
        LinearLayout.LayoutParams bar = Ui.wide(a, 12);
        bar.setMarginStart(a.dp(4));
        bar.setMarginEnd(a.dp(4));
        bar.bottomMargin = a.dp(6);
        c.addView(new CircleDraw.Bar(a, today / (d.dayGoal * 60f), CircleDraw.full(), CircleDraw.pale(), 6), bar);
        final StudyData all = d;
        List<String> names = new ArrayList<>(d.names());
        names.sort((x, y) -> StudyCount.mine(all, t, y) - StudyCount.mine(all, t, x));   // those of today first; the others stay as they are in the syllabus
        if (d.running != null && !d.running.isEmpty()) {
            for (int i = 0; i < names.size(); i++) if (names.get(i).equalsIgnoreCase(d.running)) names.remove(i--);
            names.add(0, d.running);
        }
        int n = 0;
        for (String s : names) if (n++ < 4) subject(c, d, s, t);
        if (names.isEmpty()) play(c, Glyph.PLUS, Ui.BTN, Ui.BTN_INK, Lang.tr("Add your first subject"), "", () -> StudyActivity.open(a, StudyActivity.TIMER));
        else play(c, Glyph.PLUS, 0, 0, Lang.tr("Another subject or a set time"), "", () -> StudyActivity.open(a, StudyActivity.TIMER));
        clock.removeCallbacks(tick);
        if (d.running != null && !d.paused()) clock.postDelayed(tick, 1000);

        // ---- under the groups: the week and the tools
        int day = java.time.LocalDate.ofEpochDay(t).getDayOfWeek().getValue() - 1;
        int[] v = new int[7];
        for (int i = 0; i <= day; i++) v[i] = StudyCount.mine(d, t - day + i, t - day + i) / 60;
        int week = StudyCount.mine(d, t - day, t) / 60;
        adSlot.hold(d.running != null);
        c = CircleKit.card(a, weekBox, 14);
        c.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(12));
        c.addView(CircleKit.head(a, "This week", CircleKit.own(a, Lang.tr(CircleRules.span(week)), 15, Ui.INK, true)), Ui.wide(a, 0));
        c.addView(new CircleDraw.Days(a, v, d.dayGoal, day, CircleKit.days()), Ui.wide(a, 12));
        c.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
        c.setContentDescription(Lang.tr("This week") + ", " + Lang.tr(CircleRules.span(week)) + ", " + Lang.tr("Time by subject"));
        c.setOnClickListener(x -> StudyActivity.open(a, StudyActivity.TIME));

        long date = StudyStore.date();
        StudyData.Exam e = d.next(date);
        int[] p = d.progress();
        int due = d.due(t).size(), left = e == null ? 0 : (int) (e.day - date);
        List<StudyData.Test> tests = d.testsByDay();
        CircleKit.section(a, plan, "Your preparation", null, 26);
        LinearLayout l = CircleKit.list(a, plan, 8);
        tool(l, Glyph.CHECKLIST, Looks.EXERCISE, "Syllabus", p[1] == 0 ? Lang.tr("Add your topics") : Lang.tr(p[0] + " of " + p[1] + " topics done"), p[1] == 0 ? null : value(p[0] * 100 / p[1] + "%"), StudyActivity.SYLLABUS);
        tool(l, Glyph.SWAP, Looks.OWN, "Revision", Lang.tr(due == 0 ? "Nothing for today" : "Waiting for you today"), due == 0 ? null : CircleKit.tag(a, StudyStore.topics(due), Looks.STUDY), StudyActivity.REVISE);
        tool(l, Glyph.CHART, Looks.STUDY, "Mock tests", tests.isEmpty() ? Lang.tr("Add your marks") : Lang.tr("Latest score"), tests.isEmpty() ? null : value(tests.get(tests.size() - 1).percent() + "%"), StudyActivity.TESTS);
        tool(l, Glyph.CALENDAR, Looks.MEAL, "Exam countdown", e == null ? Lang.tr("Add your exam") : e.name, e == null ? null : value(Lang.tr(left == 0 ? "Today" : left == 1 ? "Tomorrow" : left + " days")), StudyActivity.EXAMS);
    }

    /** A subject with its play button and its time of today. The one that runs opens the timer. */
    private void subject(LinearLayout into, StudyData d, String s, long day) {
        boolean on = d.running != null && d.running.equalsIgnoreCase(s);
        int type = CircleKit.subject(d, s);
        boolean runs = on && !d.paused();
        int full = CircleKit.strong(type);   // filled while its time runs; a quiet tint of the same colour while it waits
        play(into, runs ? Glyph.LAMP : Glyph.GO, runs ? full : CircleKit.ground(type), !runs ? CircleKit.ink(type) : android.graphics.Color.luminance(full) > 0.4f ? 0xFF16181D : 0xFFFFFFFF, s, HallKit.clock(StudyCount.mine(d, day, s)), () -> {
            if (on) StudyActivity.open(a, StudyActivity.TIMER);
            else StudyActivity.start(a, s);
        });
    }

    /** {@code color} 0: the quiet ground of every icon, for what is not a subject. */
    private void play(LinearLayout into, int glyph, int color, int ink, String name, String time, Runnable then) {
        LinearLayout r = Kit.line(a);
        r.setMinimumHeight(a.dp(58));
        r.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(4));
        Glyph g = new Glyph(a, glyph, color == 0 ? CircleKit.accentOn(CircleKit.calm()) : ink);
        int in = a.dp(11);
        g.setPadding(in, in, in, in);
        g.setBackground(Ui.box(a, color == 0 ? CircleKit.calm() : color, 0, 20));
        r.addView(g, new LinearLayout.LayoutParams(a.dp(40), a.dp(40)));
        TextView n = CircleKit.own(a, name, 16, Ui.INK, false);
        n.setMaxLines(2);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        r.addView(n, CircleKit.after(a, 14));
        TextView t = CircleKit.own(a, time, 16, Ui.MUTED, false);
        t.setFontFeatureSettings("tnum");
        r.addView(t, Kit.start(a, -2, -2, 10));
        r.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        r.setContentDescription(color == 0 || time.isEmpty() ? name : Lang.tr("Start") + ", " + name + ", " + time);
        r.setOnClickListener(v -> then.run());
        into.addView(r, Ui.wide(a, 0));
    }

    private View value(String s) {
        TextView t = CircleKit.own(a, s, 16, Ui.INK, true);
        t.setMaxLines(1);
        return t;
    }

    /** One tool: its icon, its name, what it says now and the one number that matters. {@code line} is in the person's language already. */
    private void tool(LinearLayout into, int glyph, int type, String name, String line, View end, String page) {
        LinearLayout r = CircleKit.tap(a, into, CircleKit.icon(a, glyph, type), Lang.tr(name), line, end == null ? Kit.chevron(a) : CircleKit.more(a, end), () -> StudyActivity.open(a, page));
        TextView t = (TextView) ((LinearLayout) r.getChildAt(1)).getChildAt(1);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
    }

    /** Study groups came with Pro, or went with it. */
    @Override
    void monetizationChanged() {
        if (!built()) return;
        if (open != CircleStore.pro(a)) refresh();
        else adSlot.refresh();
    }

    /** Whether the groups were open when the page was last drawn. */
    private boolean open;

    /** Without Pro: what a group is, and that it is part of Pro. A member can still sign out or delete the account here. */
    private void locked() {
        box.removeAllViews();
        box.setTag("locked");
        search.setVisibility(View.GONE);
        person.setVisibility(CircleStore.signedIn(a) ? View.VISIBLE : View.GONE);
        note.setText("");
        LinearLayout t = Kit.line(a);
        t.addView(Ui.proPill(a), new LinearLayout.LayoutParams(-2, -2));
        CircleKit.section(a, box, "Your groups", t, 26);
        LinearLayout c = CircleKit.empty(a, box, Glyph.LAMP, Looks.MEAL, "Study with others", "See whose lamp is lit, and who studied longest today. Study groups are part of Pro; your own study stays free.", 8);
        c.addView(CircleKit.answer(a, true, -1, "See Pro", v -> unlock(this::refresh)), Ui.wide(a, 20));
        if (CircleStore.signedIn(a)) {
            TextView still = Ui.label(a, "You are still a member of your groups. They open again with Pro.", 13, Ui.MUTED, false);
            still.setGravity(android.view.Gravity.CENTER);
            c.addView(still, Ui.wide(a, 14));
        }
    }

    @Override
    void destroy() {
        if (adSlot != null) adSlot.release();
    }

    private void unlock(Runnable then) {
        a.requirePro(DayPass.GROUPS, "Study groups", then);
    }

    @Override
    long maxAgeMs() {
        return 60000L;
    }

    /** One short card: what a group is, the sign-in, and what the others see. The name comes from the Google account and can be changed later. */
    private void welcome() {
        box.removeAllViews();
        box.setTag("welcome");
        person.setVisibility(View.GONE);
        search.setVisibility(View.GONE);
        note.setText("");
        CircleKit.section(a, box, "Your groups", null, 26);
        LinearLayout c = CircleKit.empty(a, box, Glyph.LAMP, Looks.MEAL, "Study with others", "See whose lamp is lit, and who studied longest today.", 8);
        AccountStore acc = new AccountStore(a);
        String first = acc.firstName();
        c.addView(CircleKit.answer(a, true, -1, first.isEmpty() ? "Continue with Google" : Lang.tr("Continue as") + " " + first, v -> {
            if (!first.isEmpty()) signIn(first);
            else CircleKit.type(a, "Your name in groups", null, "Name", "", 24, false, "Continue", this::signIn);
        }), Ui.wide(a, 20));
        TextView see = Ui.label(a, "Others see your name, your study time and when you start. Never your apps, messages or location.", 13, Ui.MUTED, false);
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
        search.setVisibility(View.VISIBLE);
        CircleKit.section(a, box, "Your groups", Kit.link(a, "Find a group", v -> HallActivity.open(a, HallActivity.FIND, null)), 14);
        if (mine.isEmpty() && CircleStore.known(a)) {
            LinearLayout c = CircleKit.empty(a, box, Glyph.LAMP, Looks.MEAL, "You are not in a group yet", "Find one for your exam, make your own, or type the code a friend sent you.", 2);
            c.addView(CircleKit.answer(a, true, Glyph.SEARCH, "Find a group", v -> HallActivity.open(a, HallActivity.FIND, null)), Ui.wide(a, 20));
        }
        for (int i = 0; i < mine.size(); i++) box.addView(circle(mine.get(i)), Ui.wide(a, i == 0 ? 2 : 8));
        LinearLayout l = CircleKit.list(a, box, 8);
        CircleKit.tap(a, l, Glyph.CHART, Looks.STUDY, "Ranking by exam", "You and everyone who prepares for the same exam", () -> HallActivity.open(a, HallActivity.EXAM, null));
        forYou(mine);
    }

    /** One group: its name, how many study there now, my place today, and its places in one line. */
    private View circle(CircleClient.Circle c) {
        LinearLayout card = Kit.card(a);
        card.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(16));
        boolean fresh = CircleStore.fresh(a);
        StudyData d = StudyStore.load(a);
        boolean me = d.running != null && !d.paused() && c.shareLive;
        int live = fresh ? Math.min(c.of, c.studying + (me ? 1 : 0)) : me ? 1 : 0;
        LinearLayout s = Kit.line(a);
        s.addView(CircleKit.light(a, live > 0 ? HallKit.glow() : CircleKit.edge()));
        s.addView(CircleKit.own(a, fresh || me ? Lang.tr(live + " of " + c.of + " studying") : Lang.tr(CircleClient.members(c.members)), 13, Ui.MUTED, false), CircleKit.after(a, 7));
        boolean placed = !c.mentor && !c.paused && c.shareHours && c.place > 0 && c.day > 0;
        CircleKit.group(a, card, c.name, s, placed || c.mentor ? CircleKit.tag(a, status(c), placed && c.place == 1 ? Looks.MEAL : Looks.STUDY) : CircleKit.quiet(a, status(c)));
        card.addView(new HallKit.Lamps(a, live, c.of), Ui.wide(a, 14));
        if (c.mentor && c.need > 0) card.addView(CircleKit.own(a, Lang.tr(c.need == 1 ? "1 person needs you today" : c.need + " people need you today"), 14, Ui.AMBER, true), Ui.wide(a, 10));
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
            else if (i.kind.equals("wake")) end = CircleKit.small(a, "Start", v -> {
                seen(i);
                StudyActivity.open(a, StudyActivity.TIMER);
            });
            else if (i.kind.equals("nudge") || i.kind.equals("thanks") || i.kind.equals("idle")) end = CircleKit.small(a, "OK", v -> seen(i));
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
            if (r.ok) CircleStore.syncSoon(a);
            return r;
        }, r -> {
            if (r.ok) show();
            else problem(r);
        });
    }

    /** My place in a group today, in the person's language. */
    static String status(CircleClient.Circle c) {
        if (c.mentor) return Lang.tr("Mentor");
        if (c.paused) return Lang.tr("Paused");
        if (!c.shareHours) return Lang.tr("Not shared");
        return c.place > 0 && c.day > 0 ? Lang.tr(CircleRules.nth(c.place) + " today") : Lang.tr("Not yet today");
    }

    private void open(String id) {
        a.startActivity(new Intent(a, CircleActivity.class).putExtra(CircleScreen.EXTRA_ID, id));
    }

    // ------------------------------------------------------------------ joining with a link

    /** Shows what kind of group a code opens and what its people will see, before anything is joined. */
    void offer(final String code) {
        if (code.isEmpty()) return;
        waiting = code;
        if (!CircleStore.pro(a)) {
            unlock(() -> {
                refresh();
                offer(code);
            });
            return;
        }
        if (!CircleStore.signedIn(a)) {
            a.toastText("Sign in first. Then you can join.");
            return;
        }
        waiting = "";
        HallActivity.open(a, HallActivity.LOOK, code);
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
                refresh();
            } else problem(r);
        })));
        names.add("How study groups work");
        acts.add(() -> new DBuilder(a).setTitle("How study groups work").setMessage(hint()).setPositiveButton("Got it", null).show());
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
