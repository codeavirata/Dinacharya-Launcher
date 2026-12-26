package app.dinacharya.wallpaper;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** One study group in three parts: today (who studies now, my place, what is coming), the ranking with its challenges, and the group itself with its members and settings. A mentor's today shows how everybody's day stands. */
public class CircleActivity extends CircleScreen {
    private static final int TODAY = 0, RANKING = 1, GROUP = 2;
    private static final long LOOK_MS = 60000L;

    private Kit.Tabs tabs;
    private View notice, gear;
    private int page = TODAY;
    private boolean teams;
    private CircleClient.Answer challenges, board;
    private long readAt;
    private String find = "";
    private int show;
    private final Runnable minute = new Runnable() {
        @Override
        public void run() {
            if (!front || open == null) return;
            if (page == TODAY && open.mentor) load();
            else if (page == TODAY) ask(r -> {
                open.live(r);
                readAt = System.currentTimeMillis();
                show();
            }, "now");
            box.postDelayed(this, LOOK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String asked = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_ID);
        id = asked == null ? "" : asked;
        if (getIntent() != null) page = getIntent().getIntExtra("page", TODAY);
        if (b != null) {
            page = b.getInt("page", TODAY);
            teams = b.getBoolean("teams");
        }
        String name = "";
        for (CircleClient.Circle c : CircleStore.circles(this)) if (c.id.equals(id)) name = c.name;
        gear = Kit.action(this, Glyph.GEAR, "Group settings", v -> go("manage"));
        notice = Kit.action(this, Glyph.BELL, "Notices", v -> go("notices"));
        frame(b, name, "", notice, gear);
        gear.setVisibility(View.GONE);
        notice.setVisibility(View.GONE);
        tabs = new Kit.Tabs(this, new String[]{"Today", "Ranking", "Group"});
        tabs.pick(page, false);
        tabs.setListener(this::turn);
        LinearLayout.LayoutParams lp = Ui.wide(this, 0);
        lp.setMarginStart(Ui.dp(this, 8));
        lp.setMarginEnd(Ui.dp(this, 8));
        frame.root.addView(tabs, 1, lp);
        open = SEEN.get(id);
        if (open == null) note.setText("One moment\u2026");
        else {
            readAt = System.currentTimeMillis();
            show();
        }
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.hasExtra("page") && id.equals(i.getStringExtra(EXTRA_ID)) && open != null) turn(i.getIntExtra("page", page));
    }

    private void turn(int at) {
        page = at;
        if (tabs.picked() != at) tabs.pick(at, false);
        frame.scroll.scrollTo(0, 0);
        if (at == RANKING) loadChallenges();
        show();
    }

    @Override
    protected void back() {
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
        box.removeCallbacks(minute);
        box.postDelayed(minute, LOOK_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        box.removeCallbacks(minute);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
        out.putBoolean("teams", teams);
    }

    @Override
    protected void reread() {
        load();
    }

    private void load() {
        read(() -> {
            readAt = System.currentTimeMillis();
            for (Map<String, Object> r : maps(open.data, "rooms")) if (CircleClient.str(r, "id").equals(CircleLive.room(this))) CircleLive.follow(this, CircleLive.room(this), CircleClient.yes(r, "open") ? timer(r, readAt) : null);
            if (open.mentor) ask(r -> {
                board = r;
                show();
            }, "mentor");
            show();
        });
        if (page == RANKING) loadChallenges();
    }

    private void loadChallenges() {
        ask(r -> {
            challenges = r;
            if (page == RANKING) show();
        }, "challenges");
    }

    private boolean big() {
        return open.people.size() > CircleRules.FACES;
    }

    private String under() {
        int n = open.people.size();
        String s = Lang.tr(CircleClient.members(everyone()));
        if (open.mentor) return Lang.tr("You are the mentor of " + n);
        if (!open.mentors.isEmpty()) s += ", " + Lang.tr("mentor") + " " + open.mentors.get(0).name;
        return s;
    }

    private void show() {
        if (open == null) return;
        box.removeAllViews();
        frame.title.setText(open.data.str("name"));
        under(under());
        gear.setVisibility(View.VISIBLE);
        notice.setVisibility(View.VISIBLE);
        if (page == TODAY && open.mentor) mentor();
        else if (page == TODAY) today();
        else if (page == RANKING) {
            week();
            challenges();
        } else group();
    }

    // ------------------------------------------------------------------ today

    /** Who studies now, the one main button, my place, and what is coming. */
    private void today() {
        long gone = (System.currentTimeMillis() - readAt) / 1000;
        studying(gone);
        place();
        coming();
        if (!big()) {
            goal(false);
            cheers();
        }
    }

    private void studying(long gone) {
        int total = 0, n = open.studying();
        List<CircleClient.Person> show = new ArrayList<>();
        for (CircleClient.Person p : CircleClient.nearFirst(open.people, open.data.str("team"))) {
            total += p.today;
            if (p.me) continue;
            if (!big() || "study".equals(p.live)) show.add(p);   // a small group is shown whole, a large one only as far as it studies
        }
        show.sort((x, y) -> rank(x.live) - rank(y.live));
        if (open.me != null && !open.me.mentor && !big()) show.add(0, open.me);
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.own(this, Lang.tr(n == 0 ? "Nobody is studying now" : n + " studying now"), 22, Ui.INK, true), plain());
        c.addView(CircleKit.quiet(this, Lang.tr(CircleRules.hours(total) + " hours today") + ", " + Lang.tr("everyone together")), Ui.wide(this, 2));
        List<View> cells = new ArrayList<>();
        int all = big() ? n : open.people.size();
        for (CircleClient.Person p : show) if (cells.size() < (all > 8 ? 7 : 8)) cells.add(CircleKit.cell(this, p, p.me || !p.live.isEmpty() || p.today == 0 ? line(p, gone) : Lang.tr(CircleRules.span(p.today)), v -> person(p)));
        if (all > cells.size() && !cells.isEmpty()) {
            LinearLayout more = Kit.column(this);
            more.setGravity(Gravity.CENTER_HORIZONTAL);
            more.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
            TextView t = Ui.label(this, "+" + (all - cells.size()), 15, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.box(this, Ui.TONAL, 0, 24));
            more.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            TextView see = Ui.label(this, "See all", 13, Ui.TEAL_DARK, true);
            see.setGravity(Gravity.CENTER);
            more.addView(see, Ui.wide(this, 10));
            more.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
            more.setOnClickListener(v -> {
                if (big()) go("live");
                else turn(GROUP);
            });
            cells.add(more);
        }
        if (!big() && all <= 8 && cells.size() < 8 && !open.data.str("code").isEmpty()) {
            LinearLayout add = Kit.column(this);
            add.setGravity(Gravity.CENTER_HORIZONTAL);
            add.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
            Glyph g = new Glyph(this, Glyph.PLUS, Ui.TEAL_DARK);
            int in = Ui.dp(this, 14);
            g.setPadding(in, in, in, in);
            g.setBackground(Ui.box(this, 0x00FFFFFF, CircleDraw.half(), 24));
            add.addView(g, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            TextView t = Ui.label(this, "Invite", 13, Ui.TEAL_DARK, true);
            t.setGravity(Gravity.CENTER);
            add.addView(t, Ui.wide(this, 10));
            add.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
            add.setOnClickListener(v -> invite());
            cells.add(add);
        }
        CircleKit.grid(this, c, cells, 4, 8);
        boolean on = StudyStore.running(this) || CircleLive.now(this) != CircleLive.NONE;
        c.addView(Kit.answer(this, true, on ? Glyph.TIMER : Glyph.PLAY, on ? "Open the timer" : "Start studying", v -> study()), Ui.wide(this, 16));
        if (open.people.size() == 1) {
            c = CircleKit.card(this, box, 12);
            c.addView(CircleKit.head(this, "Only you are here so far", null), plain());
            c.addView(Ui.label(this, "Send the code to your friends.", 14, Ui.MUTED, false), Ui.wide(this, 4));
            if (!open.data.str("code").isEmpty()) c.addView(Kit.answer(this, false, Glyph.INVITE, "Invite", v -> invite()), Ui.wide(this, 14));
        }
    }

    private static int rank(String live) {
        return "study".equals(live) ? 0 : "break".equals(live) ? 1 : 2;
    }

    private void place() {
        CircleClient.Person me = open.me;
        if (me == null || me.mentor) return;
        CircleKit.section(this, box, "Your place", null, 24);
        LinearLayout l = CircleKit.list(this, box, 8);
        CircleKit.item(this, l, CircleKit.icon(this, Glyph.CHART, Looks.STUDY), me.rank > 0 ? Lang.tr(CircleRules.nth(me.rank)) + " " + Lang.tr("of " + open.people.size()) : Lang.tr("No score yet this week"),
                me.up > 0 ? Lang.tr("Up " + me.up + " points from last week") : me.up < 0 ? Lang.tr("Down " + -me.up + " points from last week") : Lang.tr("The week ends on Sunday night"), CircleKit.small(this, "Ranking", v -> {
                    teams = false;
                    turn(RANKING);
                }));
        if (me.team.isEmpty()) return;
        List<Map.Entry<String, Integer>> t = teamOrder();
        for (int i = 0; i < t.size(); i++) if (t.get(i).getKey().equals(me.team)) {
            CircleKit.item(this, l, CircleKit.icon(this, Glyph.LAYERS, Looks.NIGHT), open.teamName(me.team) + ": " + Lang.tr(CircleRules.nth(i + 1)) + " " + Lang.tr("of " + t.size() + " teams"), Lang.tr("Your team, " + t.get(i).getValue() + " on average"), CircleKit.small(this, "Team", v -> {
                teams = true;
                turn(RANKING);
            }));
        }
    }

    /** Tasks, rooms, notices and the date everyone works for. */
    private void coming() {
        LinearLayout l = Kit.column(this);
        for (Map<String, Object> k : maps(open.data, "tasks")) {
            if (CircleClient.num(k, "mine") != 0) continue;
            final String task = CircleClient.str(k, "id");
            CircleKit.item(this, l, CircleKit.icon(this, Glyph.CHECKLIST, Looks.OWN), CircleClient.str(k, "text"), CircleClient.str(k, "who") + ", " + CircleKit.due(this, CircleClient.str(k, "due")) + ", " + Lang.tr(CircleClient.num(k, "done") + " of " + CircleClient.num(k, "of") + " have done it"),
                    CircleKit.small(this, "Done", v -> change(() -> {
                        CircleTasks.done(this, task);
                        load();
                    }, "taskdone", "id", task, "on", true)));
        }
        for (Map<String, Object> n : maps(open.data, "notices")) {
            if (CircleClient.yes(n, "read")) continue;
            CircleKit.item(this, l, CircleKit.icon(this, Glyph.BELL, Looks.MEAL), Lang.tr("Notice from") + " " + CircleClient.str(n, "who"), CircleClient.str(n, "title"), CircleKit.small(this, "Read", v -> go("notices")));
            break;
        }
        for (Map<String, Object> r : maps(open.data, "rooms")) {
            boolean now = CircleClient.yes(r, "open"), in = CircleClient.str(r, "id").equals(CircleLive.room(this)), me = CircleClient.yes(r, "me");
            String under = now ? Lang.tr("Open now") + ", " + Lang.tr(CircleClient.num(r, "here") + " studying in it") : when(r) + ", " + people(CircleClient.num(r, "going"));
            CircleKit.item(this, l, CircleKit.icon(this, Glyph.TIMER, Looks.EXERCISE), CircleClient.str(r, "name"), under, CircleKit.small(this, in ? "My timer" : now ? "Join" : me ? "I cannot come" : "I am coming", v -> {
                if (in) go("timer");
                else enter(r, this::load);
            }));
        }
        String date = open.data.str("dateName");
        if (!date.isEmpty()) {
            int days = days(open.data.str("dateDay"));
            TextView t = CircleKit.own(this, Lang.tr(days == 0 ? "Today" : days == 1 ? "Tomorrow" : days + " days"), 15, Ui.INK, true);
            CircleKit.item(this, l, CircleKit.icon(this, Glyph.CALENDAR, Looks.AFFAIRS), date, CircleKit.date(open.data.str("dateDay"), "EEEE, d MMMM"), t);
        }
        if (l.getChildCount() == 0) return;
        CircleKit.section(this, box, "Coming up", null, 24);
        CircleKit.list(this, box, 8).addView(l, plain());
    }

    private int days(String day) {
        try {
            return (int) java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(CircleStore.today(this)), java.time.LocalDate.parse(day));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** The hours of everyone together: as a bar on the front page, day by day on the week. */
    private void goal(boolean byDay) {
        int goal = open.data.num("goal"), done = 0;
        for (int h : open.hours) done += h;
        if (goal <= 0) {
            if (open.boss && byDay) box.addView(Kit.link(this, "Set a goal for everyone", v -> goalDialog()), Ui.wrap(this, 8));
            return;
        }
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.head(this, byDay ? "Our goal" : "This week\u2019s goal", CircleKit.own(this, Lang.tr(CircleRules.hours(done) + " of " + CircleRules.hours(goal) + " hours"), 14, Ui.INK, false)), plain());
        if (byDay) {
            int[] v = new int[7];
            int most = 1;
            for (int i = 0; i < 7 && i < open.hours.length; i++) most = Math.max(most, v[i] = CircleRules.hours(open.hours[i]));
            c.addView(new CircleDraw.Columns(this, v, most, CircleKit.weekday(this), 0, CircleKit.days(), 120), Ui.wide(this, 8));
            return;
        }
        c.addView(new CircleDraw.Bar(this, done / (float) goal, CircleDraw.full(), CircleDraw.pale()), Ui.wide(this, 14));
        int left = CircleRules.hours(goal - done), n = Math.max(1, open.people.size());
        String say = done >= goal ? Lang.tr("You made it together.") : Lang.tr(left + " hours to go by Sunday.") + (left / n >= 1 ? " " + Lang.tr("That is " + Math.round(left / (float) n) + " hours each.") : "");
        c.addView(CircleKit.quiet(this, say), Ui.wide(this, 10));
    }

    /** Two people who did something worth a word. */
    private void cheers() {
        List<Object[]> who = new ArrayList<>();
        CircleClient.Person run = null, up = null;
        for (CircleClient.Person p : open.people) {
            if (p.me) continue;
            if (p.run >= 5 && (run == null || p.run > run.run)) run = p;
            if (p.up >= 5 && (up == null || p.up > up.up)) up = p;
        }
        if (run != null) who.add(new Object[]{run, Lang.tr(run.run + " days in a row")});
        if (up != null && up != run) who.add(new Object[]{up, Lang.tr("Up " + up.up + " points from last week")});
        if (who.isEmpty()) return;
        List<String> sent = CircleClient.texts(open.data.data, "cheered");
        LinearLayout c = CircleKit.card(this, box, 16);
        c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), Ui.dp(this, 8));
        c.addView(CircleKit.head(this, "Worth a cheer", null), plain());
        LinearLayout l = Kit.column(this);
        c.addView(l, plain());
        for (Object[] w : who) {
            final CircleClient.Person p = (CircleClient.Person) w[0];
            View end;
            if (sent.contains(p.id)) end = Ui.label(this, "Cheered", 14, Ui.MUTED, false);
            else {
                final TextView[] b = new TextView[1];
                b[0] = CircleKit.small(this, "Cheer", v -> ask(r -> {
                    b[0].setText("Cheered");
                    b[0].setEnabled(false);
                    b[0].setBackground(null);
                    b[0].setTextColor(Ui.MUTED);
                }, "word", "person", p.id, "kind", "well"));
                end = b[0];
            }
            CircleKit.item(this, l, CircleKit.face(this, p, 40), p.name, (String) w[1], end).setOnClickListener(v -> person(p));
        }
    }

    // ------------------------------------------------------------------ the week

    private List<Map.Entry<String, Integer>> teamOrder() {
        List<Map.Entry<String, Integer>> out = new ArrayList<>(CircleRules.teams(open.people).entrySet());
        out.sort((a, b) -> b.getValue() - a.getValue());
        return out;
    }

    private void week() {
        boolean has = !maps(open.data, "teams").isEmpty();
        if (has) box.addView(CircleKit.two(this, "People", "Teams", teams ? 1 : 0, at -> {
            teams = at == 1;
            show();
        }), Ui.wide(this, 16));
        if (has && teams) {
            teams();
            return;
        }
        LinearLayout top = Kit.line(this);
        LinearLayout w = Kit.column(this);
        java.time.LocalDate end = java.time.LocalDate.now();
        try {
            end = java.time.LocalDate.parse(open.data.str("ends"));
        } catch (RuntimeException e) {
            CrashLog.note(this, "circle week", e);
        }
        w.addView(CircleKit.own(this, CircleKit.date(end.minusDays(6).toString(), "d MMM") + " \u2013 " + CircleKit.date(end.toString(), "d MMM"), 15, Ui.INK, true), plain());
        w.addView(Ui.label(this, "Ends on Sunday night", 13, Ui.MUTED, false), plain());
        top.addView(w, Kit.start(this, 0, -2, 4));
        ((LinearLayout.LayoutParams) w.getLayoutParams()).weight = 1;
        top.addView(Kit.link(this, "Last week", v -> go("result")));
        box.addView(top, Ui.wide(this, 10));

        CircleClient.Person me = open.me;
        List<CircleClient.Person> all = open.people;
        if (!big()) {
            LinearLayout c = ranks(null, 6);
            for (CircleClient.Person p : all) rank(c, p, true);
        } else {
            if (me != null && me.rank > 0) spread(me);
            LinearLayout c = ranks("Top 3", 12);
            for (CircleClient.Person p : all) if (p.rank > 0 && p.rank <= 3 && c.getChildCount() < 5) rank(c, p, false);
            int at = me == null ? -1 : all.indexOf(me);
            if (show == 0 && at >= 0 && me.rank > 3) {
                c = ranks("Around you", 12);
                for (int i = Math.max(3, at - 2); i <= Math.min(all.size() - 1, at + 2); i++) rank(c, all.get(i), false);
                more(c);
            } else if (show == 0) more(c);
            else {
                c = ranks("Everyone", 12);
                for (CircleClient.Person p : all) rank(c, p, false);
            }
        }
        behind(me);
        goal(true);
        box.addView(Kit.link(this, "How the ranking works", v -> new DBuilder(this).setTitle("How the ranking works")
                .setMessage("Your place is the average of your daily scores since Monday, or since the day you joined. A day that sent no score counts as 0. A day off, and a day you paused sharing, do not count.\n\n"
                        + "Each score comes from that person's own phone, so a group works best with people you trust.")
                .setPositiveButton("Got it", null).show()), Ui.wrap(this, 8));
    }

    private void more(LinearLayout c) {
        TextView t = Kit.link(this, "See all " + open.people.size(), v -> {
            show = 1;
            show();
        });
        c.addView(t, plain());
    }

    private LinearLayout ranks(String title, float top) {
        LinearLayout c = CircleKit.card(this, box, top);
        int side = Ui.dp(this, 6);
        c.setPadding(side, Ui.dp(this, 8), side, Ui.dp(this, 8));
        if (title != null) {
            TextView t = Ui.label(this, title, 16, Ui.INK, true);
            t.setPaddingRelative(Ui.dp(this, 12), 0, 0, 0);
            c.addView(t, Ui.wide(this, 6));
        }
        return c;
    }

    private void rank(LinearLayout into, CircleClient.Person p, boolean bars) {
        LinearLayout r = Kit.line(this);
        r.setMinimumHeight(Ui.dp(this, 60));
        r.setPaddingRelative(Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 12), Ui.dp(this, 2));
        TextView n = CircleKit.own(this, p.rank > 0 ? String.valueOf(p.rank) : "", 15, Ui.INK, true);
        n.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        n.setMinWidth(Ui.dp(this, 26));
        if (p.rank > 0 && p.rank <= 3) {   // the first three stand out
            int t = p.rank == 1 ? Looks.MEAL : p.rank == 2 ? Looks.REST : Looks.AFFAIRS;
            n.setBackground(Ui.box(this, CircleKit.ground(t), 0, 9));
            n.setTextColor(CircleKit.ink(t));
            n.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        }
        r.addView(n);
        r.addView(new CircleDraw.Face(this, p, 40));
        LinearLayout w = Kit.column(this);
        TextView name = CircleKit.own(this, p.me ? Lang.tr("You") : p.name, 15, Ui.INK, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        w.addView(name, plain());
        w.addView(CircleKit.quiet(this, how(p)), plain());
        r.addView(w, CircleKit.after(this, 6));
        if (bars && p.week.length == 7) r.addView(new CircleDraw.Week(this, p.week, p.me), Kit.start(this, -2, -2, 6));
        TextView s = CircleKit.own(this, p.score >= 0 ? String.valueOf(p.score) : "", 20, Ui.INK, false);
        s.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
        s.setMinWidth(Ui.dp(this, 38));
        r.addView(s);
        r.setBackground(Ui.pressable(this, p.me ? DaySky.mix(Ui.night ? 0xFF111318 : 0xFFFFFFFF, Ui.TEAL, 0.12f) : 0x00FFFFFF, 0, 16, Ui.RIPPLE));
        if (!p.me) r.setOnClickListener(v -> person(p));
        into.addView(r, plain());
    }

    /** "21h, up 1", or why there is no score. */
    private String how(CircleClient.Person p) {
        if (p.paused) return Lang.tr("Sharing is paused for today");
        if (!p.shares) return Lang.tr(p.study >= 0 ? "Shares hours, not the score" : "Does not share the score");
        if (p.score < 0) return Lang.tr("No score yet this week");
        String up = p.up > 0 ? Lang.tr("up " + p.up) : p.up < 0 ? Lang.tr("down " + -p.up) : Lang.tr("no change");
        return p.study >= 0 ? Lang.tr(CircleRules.hours(p.study) + "h") + ", " + up : up;
    }

    /** My place among many: how many people have each score. */
    private void spread(CircleClient.Person me) {
        List<Integer> s = new ArrayList<>();
        for (CircleClient.Person p : open.people) s.add(p.score);
        int low = CircleRules.low(s);
        LinearLayout c = CircleKit.card(this, box, 12);
        LinearLayout r = Kit.line(this);
        r.addView(big(Lang.tr(CircleRules.nth(me.rank)), 38));
        r.addView(CircleKit.own(this, Lang.tr("of " + open.people.size()) + (me.up != 0 ? ", " + Lang.tr(me.up > 0 ? "up " + me.up : "down " + -me.up) : ""), 15, Ui.INK, false), CircleKit.after(this, 10));
        c.addView(r, plain());
        CircleDraw.Spread v = new CircleDraw.Spread(this, CircleRules.spread(s, low, 12), CircleRules.bin(me.score, low, 12), Lang.tr("Score") + " " + low, Lang.tr("You") + ", " + me.score);
        v.setContentDescription(Lang.tr("Your score is " + me.score));
        c.addView(v, Ui.wide(this, 8));
    }

    private TextView big(String text, float sp) {
        TextView t = Ui.display(this, text, sp, Ui.TEAL_DARK);
        CircleKit.asTyped(t);
        return t;
    }

    private void behind(CircleClient.Person me) {
        if (me == null || me.rank <= 0) return;
        CircleClient.Person ahead = null;
        for (CircleClient.Person p : open.people) if (p.rank > 0 && p.score > me.score) ahead = p;
        LinearLayout c = CircleKit.card(this, box, 16);
        if (ahead == null) {
            c.addView(CircleKit.head(this, "You lead this week", null), plain());
            c.addView(Ui.label(this, "Keep your next slots to stay ahead.", 14, Ui.MUTED, false), Ui.wide(this, 4));
            return;
        }
        int gap = ahead.score - me.score;
        TextView t = CircleKit.own(this, Lang.tr(gap == 1 ? "1 point behind" : gap + " points behind") + " " + ahead.name, 16, Ui.INK, true);
        c.addView(t, plain());
        c.addView(Ui.label(this, "Every study slot you keep today closes the gap.", 14, Ui.MUTED, false), Ui.wide(this, 4));
    }

    private void teams() {
        List<Map.Entry<String, Integer>> order = teamOrder();
        String mine = open.data.str("team");
        LinearLayout c = CircleKit.card(this, box, 16);
        int side = Ui.dp(this, 6);
        c.setPadding(side, Ui.dp(this, 16), side, Ui.dp(this, 10));
        LinearLayout h = CircleKit.head(this, maps(open.data, "teams").size() + " teams", Ui.label(this, "Average score", 13, Ui.MUTED, false));
        h.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        c.addView(h, plain());
        int low = 100, best = 0;
        for (Map.Entry<String, Integer> e : order) {
            low = Math.min(low, e.getValue());
            best = Math.max(best, e.getValue());
        }
        low = Math.max(0, low - 15);
        int at = 0, own = -1;
        for (Map.Entry<String, Integer> e : order) {
            at++;
            boolean me = e.getKey().equals(mine);
            if (me) own = at;
            LinearLayout r = Kit.line(this);
            r.setMinimumHeight(Ui.dp(this, 44));
            r.setPaddingRelative(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
            if (me) r.setBackground(Ui.box(this, DaySky.mix(Ui.night ? 0xFF111318 : 0xFFFFFFFF, Ui.TEAL, 0.12f), 0, 14));
            TextView n = CircleKit.own(this, String.valueOf(at), 15, Ui.INK, true);
            n.setMinWidth(Ui.dp(this, 24));
            r.addView(n);
            TextView name = CircleKit.own(this, open.teamName(e.getKey()), 15, Ui.INK, me);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(name, new LinearLayout.LayoutParams(Ui.dp(this, 96), -2));
            r.addView(new CircleDraw.Bar(this, (e.getValue() - low) / (float) Math.max(1, 100 - low), me ? CircleDraw.full() : CircleDraw.half(), CircleDraw.pale()), CircleKit.after(this, 8));
            r.addView(CircleKit.own(this, String.valueOf(e.getValue()), 15, Ui.INK, true), Kit.start(this, -2, -2, 12));
            c.addView(r, plain());
        }
        if (order.isEmpty()) {
            TextView t = Ui.label(this, "No score yet this week", 14, Ui.MUTED, false);
            t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            c.addView(t, plain());
        }
        if (!mine.isEmpty()) {
            LinearLayout m = CircleKit.card(this, box, 16);
            TextView t = CircleKit.own(this, open.teamName(mine) + ", " + Lang.tr("your team"), 16, Ui.INK, true);
            LinearLayout r = Kit.line(this);
            r.addView(t, Kit.grow());
            if (own > 0) r.addView(CircleKit.own(this, Lang.tr(CircleRules.nth(own)), 14, Ui.INK, false));
            m.addView(r, plain());
            if (own > 1) {
                int gap = order.get(own - 2).getValue() - order.get(own - 1).getValue();
                m.addView(CircleKit.quiet(this, gap == 0 ? Lang.tr("Level with") + " " + open.teamName(order.get(own - 2).getKey()) : Lang.tr(gap == 1 ? "1 point behind" : gap + " points behind") + " " + open.teamName(order.get(own - 2).getKey())), Ui.wide(this, 2));
            }
            long gone = (System.currentTimeMillis() - readAt) / 1000;
            List<View> cells = new ArrayList<>();
            for (CircleClient.Person p : CircleClient.byLive(open.people)) if (mine.equals(p.team)) cells.add(CircleKit.cell(this, p, "break".equals(p.live) ? Lang.tr("Break") : line(p, gone), v -> person(p)));
            CircleKit.grid(this, m, cells, 4, 8);
        }
        CircleKit.foot(this, box, "The mentor makes the teams. The app can mix them so that every team has a fair chance.");
    }

    // ------------------------------------------------------------------ challenges

    private void challenges() {
        CircleKit.section(this, box, "Challenges", null, 24);
        if (challenges == null) {
            box.addView(Ui.label(this, "One moment\u2026", 14, Ui.MUTED, false), Ui.wide(this, 8));
            return;
        }
        List<Map<String, Object>> over = new ArrayList<>();
        int n = 0;
        for (Map<String, Object> k : maps(challenges, "challenges")) {
            if (CircleClient.yes(k, "over")) over.add(k);
            else {
                challenge(k, 12);
                n++;
            }
        }
        if (n == 0) CircleKit.empty(this, box, Glyph.FLAME, Looks.AFFAIRS, "No challenge is running", "Start one: get up early together, study without the phone, or measure yourself with one person.", 8);
        box.addView(Kit.answer(this, false, -1, "Start a challenge", v -> start()), Ui.wide(this, 16));
        if (over.isEmpty()) return;
        LinearLayout c = CircleKit.card(this, box, 20);
        c.addView(CircleKit.head(this, "Finished", null), plain());
        LinearLayout l = Kit.column(this);
        c.addView(l, plain());
        for (Map<String, Object> k : over) finished(l, k);
    }

    private String name(Map<String, Object> k) {
        switch (CircleClient.str(k, "kind")) {
            case "early": return Lang.tr("Up before") + " " + CircleKit.clock(this, CircleClient.num(k, "goal"));
            case "focus": return Lang.tr("No phone in study slots");
            case "circles": return Lang.tr("Our group and") + " " + CircleClient.str(k, "them");
            default:
                StringBuilder sb = new StringBuilder();
                for (CircleClient.Person p : people(k)) sb.append(sb.length() == 0 ? "" : " " + Lang.tr("and") + " ").append(p.me ? Lang.tr("You") : p.name);
                return sb.toString();
        }
    }

    private static List<CircleClient.Person> people(Map<String, Object> k) {
        List<CircleClient.Person> out = new ArrayList<>();
        for (Map<String, Object> m : CircleClient.maps(k, "people")) {
            CircleClient.Person p = CircleClient.person(m);
            p.today = CircleClient.num(m, "n");
            p.shares = CircleClient.yes(m, "ok");
            p.state = CircleClient.str(m, "days");
            if (p.me) out.add(0, p);
            else out.add(p);
        }
        return out;
    }

    private void challenge(Map<String, Object> k, float top) {
        final String kid = CircleClient.str(k, "id"), kind = CircleClient.str(k, "kind");
        final boolean joined = CircleClient.yes(k, "joined"), asked = CircleClient.yes(k, "asked");
        LinearLayout c = CircleKit.card(this, box, top);
        List<CircleClient.Person> who = people(k);
        int day = 7 - days(CircleClient.str(k, "to"));
        LinearLayout h = Kit.line(this);
        h.addView(CircleKit.own(this, name(k), 16, Ui.INK, true), Kit.grow());
        h.addView(Ui.label(this, kind.equals("early") || kind.equals("focus") ? "Day " + Math.max(1, Math.min(7, day)) + " of 7" : "Until Sunday", 13, Ui.MUTED, false), Kit.start(this, -2, -2, 8));
        c.addView(h, plain());
        if (kind.equals("circles")) {
            c.addView(Ui.label(this, CircleClient.yes(k, "waiting") ? "Waiting for the owner of the other group" : asked ? "They ask your group for a challenge" : "Average score of everyone who shares it", 13, Ui.MUTED, false), Ui.wide(this, 2));
            if (CircleClient.num(k, "a") >= 0 || CircleClient.num(k, "b") >= 0) {
                side(c, Lang.tr("Our group"), CircleClient.num(k, "a"), true);
                side(c, CircleClient.str(k, "them"), CircleClient.num(k, "b"), false);
            }
            if (open.boss) decide(c, kid, asked);
            return;
        }
        if (kind.equals("duel")) {
            CircleClient.Person a = who.isEmpty() ? null : who.get(0), b = who.size() < 2 ? null : who.get(1);
            if (a == null || b == null) return;
            boolean ready = a.shares && b.shares;
            c.addView(Ui.label(this, ready ? "Who studies more hours this week" : asked ? "You are asked: who studies more hours this week?" : "Waiting for an answer", 13, Ui.MUTED, false), Ui.wide(this, 2));
            LinearLayout r = Kit.line(this);
            r.addView(new CircleDraw.Face(this, a, 44));
            LinearLayout m = Kit.column(this);
            LinearLayout n = Kit.line(this);
            n.addView(CircleKit.own(this, Lang.tr(CircleRules.hours(a.today) + "h"), 20, Ui.INK, false), Kit.grow());
            n.addView(CircleKit.own(this, Lang.tr(CircleRules.hours(b.today) + "h"), 20, Ui.INK, false));
            m.addView(n, plain());
            m.addView(new CircleDraw.Duel(this, a.today, b.today), Ui.wide(this, 6));
            LinearLayout.LayoutParams lp = Kit.grow();
            lp.setMarginStart(Ui.dp(this, 6));
            lp.setMarginEnd(Ui.dp(this, 6));
            r.addView(m, lp);
            r.addView(new CircleDraw.Face(this, b, 44));
            r.setContentDescription((a.me ? Lang.tr("You") : a.name) + " " + CircleRules.hours(a.today) + ", " + b.name + " " + CircleRules.hours(b.today));
            c.addView(r, Ui.wide(this, 8));
            if (a.me) decide(c, kid, asked);
            return;
        }
        int clean = 0;
        for (CircleClient.Person p : who) if (!p.state.contains("0")) clean++;
        c.addView(Ui.label(this, clean + " of " + who.size() + " have not missed a day", 13, Ui.MUTED, false), Ui.wide(this, 2));
        String[] names = CircleKit.days();
        LinearLayout head = Kit.line(this);
        head.addView(new View(this), new LinearLayout.LayoutParams(Ui.dp(this, 64), 1));
        int first = 0;
        try {
            first = java.time.LocalDate.parse(CircleClient.str(k, "from")).getDayOfWeek().getValue() - 1;
        } catch (RuntimeException e) {
            CrashLog.note(this, "challenge day", e);
        }
        for (int i = 0; i < 7; i++) {
            TextView t = CircleKit.quiet(this, names[(first + i) % 7]);
            t.setTextSize(12);
            t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        c.addView(head, Ui.wide(this, 10));
        int shown = 0;
        for (CircleClient.Person p : who) {
            if (shown++ >= 12) break;
            LinearLayout r = Kit.line(this);
            TextView t = CircleKit.own(this, p.me ? Lang.tr("You") : p.name, 14, Ui.INK, p.me);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 64), -2));
            for (int i = 0; i < 7; i++) r.addView(new CircleDraw.Tick(this, i < p.state.length() ? p.state.charAt(i) : '2'), new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(r, Ui.wide(this, 2));
        }
        if (who.size() > 12) c.addView(Ui.label(this, "and " + (who.size() - 12) + " more", 13, Ui.MUTED, false), Ui.wide(this, 4));
        if (!open.mentor) {
            if (joined) c.addView(Kit.link(this, "Leave this challenge", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", false)), Ui.wrap(this, 4));
            else c.addView(Kit.answer(this, false, -1, "Join in", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", true)), Ui.wide(this, 12));
        }
    }

    private void decide(LinearLayout c, String kid, boolean asked) {
        if (asked) CircleKit.pair(this, c, Kit.answer(this, false, -1, "No", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", false)),
                Kit.answer(this, true, -1, "Accept", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", true)), 14);
        else c.addView(Kit.link(this, "End this challenge", v -> CircleKit.sure(this, "End this challenge?", "It ends for both sides.", "End it", () -> change(this::loadChallenges, "challengejoin", "id", kid, "on", false))), Ui.wrap(this, 4));
    }

    private void side(LinearLayout c, String name, int v, boolean own) {
        LinearLayout r = Kit.line(this);
        TextView t = CircleKit.own(this, name, 14, Ui.INK, own);
        t.setMaxLines(2);
        r.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 92), -2));
        r.addView(new CircleDraw.Bar(this, Math.max(0, v) / 100f, own ? CircleDraw.full() : CircleDraw.half(), CircleDraw.pale()), CircleKit.after(this, 8));
        TextView n = CircleKit.own(this, v < 0 ? "\u2013" : String.valueOf(v), 15, Ui.INK, true);
        n.setMinWidth(Ui.dp(this, 26));
        r.addView(n, Kit.start(this, -2, -2, 12));
        c.addView(r, Ui.wide(this, 12));
    }

    private void finished(LinearLayout into, Map<String, Object> k) {
        String kind = CircleClient.str(k, "kind");
        if (kind.equals("circles")) {
            int a = CircleClient.num(k, "a"), b = CircleClient.num(k, "b");
            if (a >= 0 && b >= 0) CircleKit.item(this, into, null, name(k), a + " : " + b, null);
            return;
        }
        CircleClient.Person best = null;
        for (CircleClient.Person p : people(k)) if (p.shares && (best == null || p.today > best.today)) best = p;
        if (best == null) return;
        String who = best.me ? Lang.tr("You") : best.name;
        CircleKit.item(this, into, CircleKit.face(this, best, 40), name(k), Lang.tr("First") + ": " + who + ", " + Lang.tr(kind.equals("duel") ? CircleRules.hours(best.today) + "h" : best.today + " of 7 days"), null);
    }

    private void start() {
        final List<String> names = new ArrayList<>();
        final List<Runnable> acts = new ArrayList<>();
        names.add("Up early, for 7 days");
        acts.add(() -> {
            final int[] at = {300, 330, 360, 390, 420};
            String[] times = new String[at.length];
            for (int i = 0; i < at.length; i++) times[i] = Lang.tr("Before") + " " + CircleKit.clock(this, at[i]);
            new DBuilder(this).setTitle("When does the first slot begin?").setItems(times, (d, w) -> begin("early", "goal", at[w])).setNegativeButton("Cancel", null).show();
        });
        names.add("No phone in study slots, for 7 days");
        acts.add(() -> begin("focus"));
        if (!open.mentor && open.people.size() > 1) {
            names.add("You and one person: hours this week");
            acts.add(this::duel);
        }
        if (open.boss) {
            names.add("Against another group");
            acts.add(() -> CircleKit.type(this, "Against another group", "Type its code. Its owner has to accept. Each side sees only the name and the average score of the other.", "Code", "", 20, true, "Ask them", s -> begin("circles", "code", s)));
        }
        new DBuilder(this).setTitle("Start a challenge").setItems(names.toArray(new String[0]), (d, w) -> acts.get(w).run()).setNegativeButton("Cancel", null).show();
    }

    private void duel() {
        final List<CircleClient.Person> who = new ArrayList<>();
        for (CircleClient.Person p : open.people) if (!p.me && p.study >= 0) who.add(p);
        who.sort((a, b) -> a.star != b.star ? a.star ? -1 : 1 : a.name.compareToIgnoreCase(b.name));
        if (who.isEmpty()) {
            say("Nobody else shares study hours here.");
            return;
        }
        choosePerson("With whom?", who, p -> begin("duel", "person", p.id));
    }

    private void begin(String kind, Object... more) {
        Object[] all = new Object[more.length + 2];
        all[0] = "kind";
        all[1] = kind;
        System.arraycopy(more, 0, all, 2, more.length);
        change(this::loadChallenges, "challenge", all);
    }

    // ------------------------------------------------------------------ the members

    /** The group itself: what it is and who owns it, the things people do together, my own settings, and everybody in it. */
    private void group() {
        CircleClient.Person owner = null;
        for (List<CircleClient.Person> l : java.util.Arrays.asList(open.mentors, open.people)) for (CircleClient.Person p : l) if (p.owner) owner = p;
        final CircleClient.Person o = owner;
        LinearLayout c = CircleKit.card(this, box, 16), r = Kit.line(this);
        String name = open.data.str("name");
        r.addView(CircleKit.tile(this, name, Looks.STUDY, 60));
        LinearLayout w = Kit.column(this);
        w.addView(CircleKit.own(this, name, 20, Ui.INK, true), plain());
        w.addView(CircleKit.own(this, Lang.tr(CircleClient.members(open.people.size() + open.mentors.size())), 14, Ui.MUTED, false), Ui.wide(this, 2));
        r.addView(w, CircleKit.after(this, 16));
        c.addView(r, plain());
        if (o != null) {
            LinearLayout h = Kit.line(this);
            h.setMinimumHeight(Ui.dp(this, 48));
            h.addView(new Glyph(this, Glyph.CROWN, CircleKit.strong(Looks.AFFAIRS)), new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
            h.addView(CircleKit.own(this, Lang.tr("Owner") + ": " + (o.me ? Lang.tr("You") : o.name), 15, Ui.INK, false), CircleKit.after(this, 12));
            h.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            if (!o.me) h.setOnClickListener(v -> person(o));
            c.addView(h, Ui.wide(this, 10));
        }
        c.addView(Kit.answer(this, false, Glyph.GEAR, open.boss ? "Manage the group" : "Group settings", v -> go("manage")), Ui.wide(this, 8));

        LinearLayout q = Kit.line(this);
        q.setBaselineAligned(false);
        q.setGravity(Gravity.TOP);
        if (!open.data.str("code").isEmpty()) quick(q, Glyph.INVITE, Looks.STUDY, "Invite", this::invite);
        quick(q, Glyph.TIMER, Looks.EXERCISE, "Rooms", () -> go("rooms"));
        if (open.mentor) quick(q, Glyph.CHECKLIST, Looks.OWN, "Give a task", () -> go("task"));
        else quick(q, Glyph.CALENDAR, Looks.OWN, "Common time", () -> go("common"));
        quick(q, Glyph.BELL, Looks.MEAL, "Notices", () -> go("notices"));
        box.addView(q, Ui.wide(this, 16));

        int asks = open.data.num("asks");
        if (asks > 0) CircleKit.tap(this, CircleKit.list(this, box, 16), CircleKit.icon(this, Glyph.PERSON, Looks.AFFAIRS), Lang.tr(asks == 1 ? "1 person asks to join" : asks + " people ask to join"), Lang.tr("Only mentors and the owner see this"), Kit.chevron(this), () -> go("join"));
        members();   // last: a group can have 150 people
    }

    /** One of the things a group does together: a picture with a word under it. */
    private void quick(LinearLayout into, int glyph, int type, String name, Runnable then) {
        LinearLayout t = Kit.column(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        t.addView(CircleKit.icon(this, glyph, CircleKit.ground(type), CircleKit.ink(type), 52));
        TextView n = Ui.label(this, name, 13, Ui.INK, true);
        n.setGravity(Gravity.CENTER);
        n.setMaxLines(2);
        float room = getResources().getDisplayMetrics().widthPixels / 4f - Ui.dp(this, 14), wide = 0;
        for (String w : Lang.tr(name).split(" ")) wide = Math.max(wide, n.getPaint().measureText(w));
        if (wide > room) n.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, n.getTextSize() * Math.max(0.7f, room / wide));   // a word is never cut in two
        t.addView(n, Ui.wide(this, 8));
        t.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
        t.setContentDescription(Lang.tr(name));
        t.setOnClickListener(v -> then.run());
        into.addView(t, Kit.grow());
    }

    private void members() {
        CircleKit.section(this, box, "Members", CircleKit.own(this, String.valueOf(open.people.size() + open.mentors.size()), 15, Ui.MUTED, true), 24);
        final LinearLayout list = Kit.column(this);
        final EditText e = CircleKit.field(this, "Search " + CircleClient.members(open.people.size() + open.mentors.size()), find, 24, false);
        e.setBackground(Ui.box(this, CircleDraw.pale(), 0, 28));
        e.setCompoundDrawablesRelative(null, null, null, null);
        e.setTextSize(16);
        e.setPaddingRelative(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0);
        if (open.people.size() > 8) box.addView(e, Ui.wide(this, 10));
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                find = s.toString();
                names(list, true);
            }
        });
        int friends = 0;
        for (CircleClient.Person p : open.people) if (p.star) friends++;
        if (open.people.size() > 8) box.addView(CircleKit.pills(this, new String[]{"Everyone", "Studying " + open.studying(), "Friends " + friends}, filter, at -> {
            filter = at;
            show();
        }), Ui.wide(this, 12));
        box.addView(list, plain());
        names(list, false);
    }

    private int filter;

    private void names(LinearLayout list, boolean typing) {
        list.removeAllViews();
        long gone = (System.currentTimeMillis() - readAt) / 1000;
        List<CircleClient.Person> who = new ArrayList<>();
        String f = find.trim().toLowerCase(Lang.locale());
        for (List<CircleClient.Person> l : java.util.Arrays.asList(open.mentors, open.people)) for (CircleClient.Person p : l) {
            if (!f.isEmpty() && !p.name.toLowerCase(Lang.locale()).contains(f)) continue;
            if (filter == 1 && !"study".equals(p.live) || filter == 2 && !p.star) continue;
            who.add(p);
        }
        who.sort((a, b) -> order(a) != order(b) ? order(a) - order(b) : a.name.compareToIgnoreCase(b.name));   // the owner, the mentors, me, then A to Z
        if (who.isEmpty()) {
            CircleKit.empty(this, list, Glyph.SEARCH, Looks.REST, "Nobody here", f.isEmpty() ? "Nobody fits this choice now." : "Check the spelling of the name.", 12);
            return;
        }
        LinearLayout l = CircleKit.list(this, list, 8);
        int most = typing || !f.isEmpty() ? 40 : 200;
        for (int i = 0; i < Math.min(most, who.size()); i++) {
            CircleClient.Person p = who.get(i);
            String team = open.teamName(p.team), s = p.mentor && p.live.isEmpty() && p.today == 0 ? "" : p.live.isEmpty() && !team.isEmpty() ? team + ", " + line(p, gone) : ("study".equals(p.live) ? Lang.tr("Studying") + ", " : "") + line(p, gone);
            member(l, p, s);
        }
    }

    private static int order(CircleClient.Person p) {
        return p.owner ? 0 : p.mentor ? 1 : p.me ? 2 : 3;
    }

    /** One person: the role as a word that stands out, and everything that can be done behind the three dots. */
    private void member(LinearLayout into, CircleClient.Person p, String under) {
        View more = p.me ? null : Kit.action(this, Glyph.MORE, "More", v -> personMenu(p, this::load));
        LinearLayout r = CircleKit.item(this, into, CircleKit.face(this, p, 40), p.me ? Lang.tr("You") : p.name, under, more);
        LinearLayout w = (LinearLayout) r.getChildAt(1);
        if (!under.isEmpty() && !p.live.isEmpty()) ((TextView) w.getChildAt(1)).setTextColor("study".equals(p.live) ? Ui.TEAL_DARK : Ui.AMBER);
        List<View> tags = new ArrayList<>();
        if (p.owner) tags.add(CircleKit.tag(this, Lang.tr("Owner"), Looks.AFFAIRS));
        if (p.mentor) tags.add(CircleKit.tag(this, Lang.tr("Mentor"), Looks.OWN));
        if (p.star) tags.add(CircleKit.tag(this, Lang.tr("Friend"), Looks.EXERCISE));
        if (!tags.isEmpty()) w.addView(CircleKit.flow(this, tags, 170), Ui.wide(this, 5));
        if (!p.me) {
            r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            r.setOnClickListener(v -> person(p));
        }
    }

    // ------------------------------------------------------------------ a mentor's front page

    private void mentor() {
        if (board == null) {
            note.setText("One moment\u2026");
            return;
        }
        List<CircleClient.Person> people = CircleClient.people(board, "people");
        int ok = 0, late = 0, none = 0, away = 0, hidden = 0;
        for (CircleClient.Person p : people) switch (p.state) {
            case "ok": ok++; break;
            case "behind": late++; break;
            case "away": away++; break;
            case "hidden": hidden++; break;
            default: none++;
        }
        if (!people.isEmpty() && people.size() <= 24 && maps(open.data, "teams").isEmpty()) group(people, ok, late, none + away + hidden, hidden);
        else crowd(people, ok, late, none, away, hidden);
        List<Map<String, Object>> teams = CircleClient.maps(board.data, "teams");
        need(people, late, away, none);
        tasks();
        CircleKit.pair(this, box, Kit.answer(this, true, -1, "Give a task", v -> go("task")), Kit.answer(this, false, -1, "Report as PDF", v -> CirclePdf.share(this, open, people)), 16);
        LinearLayout m = CircleKit.card(this, box, 16);
        m.addView(CircleKit.head(this, "Mentors", null), plain());
        LinearLayout l = Kit.column(this);
        m.addView(l, plain());
        for (Map<String, Object> q : CircleClient.maps(board.data, "mentors")) {
            int n = 0;
            for (Map<String, Object> t : teams) if (CircleClient.str(t, "mentor").equals(CircleClient.str(q, "id"))) n++;
            CircleKit.item(this, l, CircleKit.face(this, CircleClient.str(q, "id"), CircleClient.str(q, "name"), 40), CircleClient.yes(q, "me") ? Lang.tr("You") : CircleClient.str(q, "name"),
                    teams.isEmpty() ? "" : Lang.tr(n == 1 ? "1 team" : n + " teams"), teams.isEmpty() ? null : CircleKit.small(this, "Change", v -> look(CircleClient.str(q, "id"), teams)));
        }
        if (open.owner) m.addView(Kit.link(this, "Add a mentor", v -> addMentor()), Ui.wrap(this, 4));
    }

    /** A small group: a ring with one part for each person, and the three lists behind it. */
    private void group(List<CircleClient.Person> people, int ok, int late, int rest, int hidden) {
        LinearLayout r = Kit.line(this);
        r.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), 0, Ui.dp(this, 8));
        r.addView(new CircleDraw.Group(this, ok, late, rest));
        LinearLayout w = Kit.column(this);
        String[] says = {"On plan", "Behind", hidden > 0 ? "Not started or not shared" : "Not started"};
        int[] n = {ok, late, rest}, col = {CircleDraw.full(), CircleDraw.rest(), CircleDraw.faint()};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            LinearLayout l = Kit.line(this);
            l.setMinimumHeight(Ui.dp(this, 48));
            View dot = new View(this);
            dot.setBackground(Ui.box(this, i == 2 ? 0x00FFFFFF : col[i], i == 2 ? col[i] : 0, 4));
            l.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12)));
            TextView v = CircleKit.own(this, String.valueOf(n[i]), 22, Ui.INK, false);
            v.setMinWidth(Ui.dp(this, 30));
            l.addView(v, Kit.start(this, -2, -2, 10));
            l.addView(Ui.label(this, says[i], 15, Ui.INK, false), CircleKit.after(this, 6));
            l.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            l.setOnClickListener(x -> {
                List<CircleClient.Person> in = new ArrayList<>();
                for (CircleClient.Person p : people) if ((p.state.equals("ok") ? 0 : p.state.equals("behind") ? 1 : 2) == k) in.add(p);
                if (!in.isEmpty()) pick(Lang.tr(says[k]), in);
            });
            w.addView(l, plain());
        }
        r.addView(w, CircleKit.after(this, 20));
        box.addView(r, Ui.wide(this, 4));
    }

    /** Many people: a box for each of them, team by team. */
    private void crowd(List<CircleClient.Person> people, int ok, int late, int none, int away, int hidden) {
        LinearLayout c = CircleKit.card(this, box, 8);
        if (people.isEmpty()) {
            c.addView(CircleKit.head(this, "Nobody has joined yet", null), plain());
            c.addView(Ui.label(this, "Send the code to your students. You find it under Who can join.", 14, Ui.MUTED, false), Ui.wide(this, 4));
            c.addView(Kit.answer(this, true, -1, "Who can join", v -> go("join")), Ui.wide(this, 14));
            return;
        }
        c.addView(CircleKit.head(this, "Today, person by person", null), plain());
        key(c, "ok", ok, "on plan", "behind", late, "behind", 10);
        key(c, "none", none, "not started", "away", away, "away 3 days", 6);
        if (hidden > 0) key(c, "hidden", hidden, "do not share it", null, 0, null, 6);
        List<Map<String, Object>> teams = CircleClient.maps(board.data, "teams");
        if (teams.isEmpty()) {
            grid(c, "", people, "");
            if (people.size() >= 12) c.addView(Kit.link(this, "Make teams", v -> teamsDialog()), Ui.wrap(this, 4));
        } else {
            for (Map<String, Object> t : teams) {
                List<CircleClient.Person> in = new ArrayList<>();
                for (CircleClient.Person p : people) if (p.team.equals(CircleClient.str(t, "id"))) in.add(p);
                grid(c, CircleClient.str(t, "name"), in, CircleClient.str(t, "id"));
            }
            List<CircleClient.Person> rest = new ArrayList<>();
            for (CircleClient.Person p : people) if (p.team.isEmpty()) rest.add(p);
            if (!rest.isEmpty()) grid(c, Lang.tr("No team"), rest, "-");
            c.addView(Ui.label(this, "Tap a team to open it.", 13, Ui.MUTED, false), Ui.wide(this, 8));
        }
    }

    private void key(LinearLayout into, String a, int na, String sa, String b, int nb, String sb, float top) {
        LinearLayout r = Kit.line(this);
        for (int i = 0; i < 2; i++) {
            LinearLayout k = Kit.line(this);
            String s = i == 0 ? a : b;
            if (s != null) {
                CircleDraw.Cells v = new CircleDraw.Cells(this, java.util.Collections.singletonList(s), 1);
                k.addView(v, new LinearLayout.LayoutParams(Ui.dp(this, 24), -2));
                k.addView(CircleKit.own(this, String.valueOf(i == 0 ? na : nb), 18, Ui.INK, false), Kit.start(this, -2, -2, 10));
                k.addView(Ui.label(this, i == 0 ? sa : sb, 13, Ui.MUTED, false), CircleKit.after(this, 5));
            }
            r.addView(k, Kit.grow());
        }
        into.addView(r, Ui.wide(this, top));
    }

    private void grid(LinearLayout into, String name, List<CircleClient.Person> in, String team) {
        List<String> states = new ArrayList<>();
        in.sort((a, b) -> order(a.state) - order(b.state));
        for (CircleClient.Person p : in) states.add(p.state);
        LinearLayout r = Kit.line(this);
        r.setMinimumHeight(Ui.dp(this, 40));
        if (!name.isEmpty()) {
            TextView t = CircleKit.own(this, name, 14, Ui.INK, false);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 78), -2));
        }
        r.addView(new CircleDraw.Cells(this, states, 10), Kit.grow());
        int ok = java.util.Collections.frequency(states, "ok");
        r.setContentDescription((name.isEmpty() ? "" : name + ": ") + Lang.tr(ok + " of " + states.size() + " on plan"));
        r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 10, Ui.RIPPLE));
        r.setOnClickListener(v -> pick(name, in));
        into.addView(r, Ui.wide(this, into.getChildCount() == 3 ? 10 : 0));
    }

    private static int order(String s) {
        return "ok".equals(s) ? 0 : "behind".equals(s) ? 1 : "away".equals(s) ? 3 : 2;
    }

    /** The people of a team by name, to open one. */
    private void pick(String title, List<CircleClient.Person> in) {
        LinearLayout l = CircleKit.sheet(this);
        final android.app.AlertDialog[] d = new android.app.AlertDialog[1];
        for (CircleClient.Person p : in) {
            String s = "ok".equals(p.state) ? "on plan" : "behind".equals(p.state) ? "behind" : "away".equals(p.state) ? "away 3 days" : "hidden".equals(p.state) ? "do not share it" : "not started";
            CircleKit.item(this, l, CircleKit.face(this, p, 36), p.name, Lang.tr(s), p.score >= 0 ? CircleKit.own(this, String.valueOf(p.score), 18, Ui.INK, false) : null).setOnClickListener(v -> {
                d[0].dismiss();
                person(p);
            });
        }
        DBuilder b = new DBuilder(this);
        b.setTitle(title.isEmpty() ? Lang.tr("Everyone") : title).setView(l).setPositiveButton("Close", null);
        d[0] = b.show();
    }

    private void need(List<CircleClient.Person> people, int late, int away, int none) {
        List<Map<String, Object>> need = CircleClient.maps(board.data, "need");
        List<String> nudged = CircleClient.texts(board.data, "nudged");
        if (need.isEmpty() && (people.size() <= 24 || late + none == 0)) return;
        CircleKit.section(this, box, "They need you today", null, 24);
        LinearLayout c = CircleKit.list(this, box, 8), l = Kit.column(this);
        c.addView(l, plain());
        if (people.size() > 24) {   // many at once
            if (late > 0) CircleKit.item(this, l, null, Lang.tr(late == 1 ? "1 is behind" : late + " are behind"), Lang.tr("Nudge them together"), CircleKit.small(this, "Nudge", v -> nudge("group", "behind")));
            if (none > 0) CircleKit.item(this, l, null, Lang.tr(none == 1 ? "1 has not started" : none + " have not started"), Lang.tr("Nudge them together"), CircleKit.small(this, "Nudge", v -> nudge("group", "none")));
            if (away > 0) CircleKit.item(this, l, null, Lang.tr(away == 1 ? "1 is away" : away + " are away"), Lang.tr("Nothing from them for 3 days"), CircleKit.small(this, "Nudge", v -> nudge("group", "away")));
        }
        int n = 0;
        for (Map<String, Object> q : need) {
            if (n++ >= (show == 2 ? 30 : 3)) break;
            final String pid = CircleClient.str(q, "id"), name = CircleClient.str(q, "name"), why = CircleClient.str(q, "why");
            int a = CircleClient.num(q, "a"), b = CircleClient.num(q, "b");
            String s = why.equals("away") ? Lang.tr("Nothing for " + a + " days") : why.equals("fell") ? Lang.tr("Score fell from " + a + " to " + b) : Lang.tr("Missed " + a + " slots today");
            View end = nudged.contains(pid) ? Ui.label(this, "Nudged", 14, Ui.MUTED, false) : CircleKit.small(this, "Nudge", v -> nudge("person", pid));
            CircleKit.item(this, l, CircleKit.face(this, pid, name, 40), name, s, end).setOnClickListener(v -> go("person", "person", pid, "name", name));
        }
        if (need.size() > 3 && show != 2) c.addView(Kit.link(this, "Show " + (need.size() - 3) + " more", v -> {
            show = 2;
            show();
        }), Ui.wrap(this, 0));
    }

    private void nudge(Object... whom) {
        Object[] all = new Object[whom.length + 2];
        all[0] = "kind";
        all[1] = "nudge";
        System.arraycopy(whom, 0, all, 2, whom.length);
        ask(r -> {
            say("Sent. They see it when they open the app, or within about an hour.");
            load();
        }, "word", all);
    }

    private void tasks() {
        for (Map<String, Object> k : CircleClient.maps(board.data, "tasks")) {
            int done = CircleClient.num(k, "done"), of = CircleClient.num(k, "of");
            if (done >= of || days(CircleClient.str(k, "due")) < 0) continue;
            final String kid = CircleClient.str(k, "id");
            LinearLayout c = CircleKit.card(this, box, 16);
            LinearLayout h = Kit.line(this);
            h.addView(CircleKit.own(this, CircleClient.str(k, "text"), 16, Ui.INK, true), Kit.grow());
            h.addView(CircleKit.own(this, Lang.tr(done + " of " + of + " done"), 14, Ui.INK, false), Kit.start(this, -2, -2, 10));
            c.addView(h, plain());
            c.addView(new CircleDraw.Bar(this, done / (float) Math.max(1, of), CircleDraw.full(), CircleDraw.pale()), Ui.wide(this, 12));
            LinearLayout f = Kit.line(this);
            TextView due = CircleKit.quiet(this, CircleKit.due(this, CircleClient.str(k, "due")));
            TextView[] links = {Kit.link(this, "Remind the other " + (of - done), v -> nudge("task", kid)),
                    Kit.link(this, "Take back", v -> CircleKit.sure(this, "Take this task back?", "It goes away for everyone.", "Take back", () -> change(this::load, "taskoff", "id", kid)))};
            // One line when it fits; in a language with longer words the day has a line of its own, and if need be each link too.
            int room = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 84), both = 0;
            for (TextView l : links) both += wide(l);
            if (both + wide(due) <= room) f.addView(due, Kit.grow());
            else c.addView(due, Ui.wide(this, 8));
            if (both > room) f.setOrientation(LinearLayout.VERTICAL);
            for (TextView l : links) f.addView(l);
            c.addView(f, Ui.wide(this, 2));
            c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), Ui.dp(this, 4));
        }
    }

    /** The words as they will be shown: a text is translated only once it is on the screen. */
    private static int wide(TextView t) {
        return (int) Math.ceil(t.getPaint().measureText(Lang.tr(t.getText().toString()))) + t.getPaddingLeft() + t.getPaddingRight();
    }

    /** Which teams a mentor looks after. */
    private void look(final String mentor, final List<Map<String, Object>> teams) {
        String[] names = new String[teams.size()];
        for (int i = 0; i < names.length; i++) names[i] = (CircleClient.str(teams.get(i), "mentor").equals(mentor) ? "\u2713 " : "") + CircleClient.str(teams.get(i), "name");
        new DBuilder(this).setTitle("Which teams?").setItems(names, (d, w) -> {
            boolean on = CircleClient.str(teams.get(w), "mentor").equals(mentor);
            ask(r -> load(), "teams", "team", CircleClient.str(teams.get(w), "id"), "mentor", on ? "" : mentor);
        }).setNegativeButton("Close", null).show();
    }

    static void send(CircleScreen a, String code) {
        String text = Lang.tr("Join my group in Dinacharya with the code " + code) + ": " + InviteClient.BASE + "/c/" + code;
        try {
            a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), Lang.tr("Share")));
        } catch (RuntimeException e) {
            CrashLog.note(a, "circle share", e);
        }
    }
}
