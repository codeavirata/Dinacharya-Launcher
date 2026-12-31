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

/**
 * One study group in four parts: the hall with a lamp for each person and the missions of the day, the ranking by the time studied, the attendance of a
 * week, and the group itself with what is coming, its rooms, challenges, members and settings. A mentor's hall also shows how everybody's day stands.
 */
public class CircleActivity extends CircleScreen {
    static final int HALL = 0, RANKING = 1, ATTENDANCE = 2, GROUP = 3;
    /** A page of its own behind the group: "challenges" or "teams". */
    static final String EXTRA_ONLY = "only";
    private static final long LOOK_MS = 60000L;
    private static final String[] SPANS = {"day", "week", "month"};

    private Kit.Tabs tabs;
    private View notice, menu;
    private int page = HALL, span;
    /** The day the ranking and the attendance are about: how many spans or weeks back. */
    private int back, weeks;
    private String only = "";
    private CircleClient.Answer challenges, board, ranking, week;
    private long readAt;
    /** The lines under the lamps that count up while someone studies. */
    private final List<Object[]> running = new ArrayList<>();
    private final Runnable second = new Runnable() {
        @Override
        public void run() {
            if (!front || running.isEmpty()) return;
            for (Object[] o : running) ((TextView) o[0]).setText(HallKit.clock(sitting((CircleClient.Person) o[1])));
            box.postDelayed(this, 1000);
        }
    };
    private String find = "";
    private int show;
    private final Runnable minute = new Runnable() {
        @Override
        public void run() {
            if (!front || open == null) return;
            if (page == HALL && open.mentor) load();
            else if (page == HALL) ask(r -> {
                open.live(r);
                readAt = open.at;   // when nothing has changed, the clocks go on from where they are
                show();
            }, "now", "sig", open.mark);
            box.postDelayed(this, LOOK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String asked = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_ID);
        id = asked == null ? "" : asked;
        if (getIntent() != null) page = getIntent().getIntExtra("page", HALL);
        if (getIntent() != null && getIntent().getStringExtra(EXTRA_ONLY) != null) only = getIntent().getStringExtra(EXTRA_ONLY);
        if (b != null) {
            page = b.getInt("page", HALL);
            span = b.getInt("span");
            back = b.getInt("back");
            weeks = b.getInt("weeks");
        }
        String name = "";
        for (CircleClient.Circle c : CircleStore.circles(this)) if (c.id.equals(id)) name = c.name;
        menu = Kit.action(this, Glyph.MORE, "More", v -> menu());
        notice = Kit.action(this, Glyph.BELL, "Notices", v -> go("notices"));
        ((Glyph) menu).setColor(Ui.INK);
        ((Glyph) notice).setColor(Ui.INK);
        if (only.isEmpty()) frame(b, name, "", notice, menu);
        else frame(b, Lang.tr(only.equals("teams") ? "Teams" : "Challenges"), name);
        frame.title.setTextSize(21);
        menu.setVisibility(View.GONE);
        notice.setVisibility(View.GONE);
        tabs = new Kit.Tabs(this, new String[]{"Hall", "Ranking", "Attendance", "Group"});
        tabs.pick(page, false);
        tabs.setListener(this::turn);
        LinearLayout.LayoutParams lp = Ui.wide(this, 0);
        lp.setMarginStart(Ui.dp(this, 8));
        lp.setMarginEnd(Ui.dp(this, 8));
        if (only.isEmpty()) frame.root.addView(tabs, 1, lp);
        open = SEEN.get(id);
        if (open == null) note.setText("One moment\u2026");
        else {
            readAt = open.at;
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
        if (at == RANKING && ranking == null) loadRanking();
        if (at == ATTENDANCE && week == null) loadWeek();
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
        box.removeCallbacks(second);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
        out.putInt("span", span);
        out.putInt("back", back);
        out.putInt("weeks", weeks);
    }

    @Override
    protected void reread() {
        load();
    }

    @Override
    protected void redraw() {
        show();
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
        if (!only.isEmpty()) {
            loadChallenges();
            if (only.equals("teams")) loadRanking();
        } else if (page == RANKING) loadRanking();
        else if (page == ATTENDANCE) loadWeek();
    }

    private void loadRanking() {
        boolean team = only.equals("teams");
        ask(r -> {
            ranking = r;
            if (team || page == RANKING) show();
        }, "ranking", "span", team ? "week" : SPANS[span], "at", at());
    }

    private void loadWeek() {
        ask(r -> {
            week = r;
            if (page == ATTENDANCE) show();
        }, "attendance", "at", java.time.LocalDate.ofEpochDay(StudyStore.today()).minusWeeks(weeks).toString());
    }

    /** A day in the span that is shown. */
    private String at() {
        java.time.LocalDate t = java.time.LocalDate.ofEpochDay(StudyStore.today());
        return (!only.isEmpty() || back == 0 ? t : span == 0 ? t.minusDays(back) : span == 1 ? t.minusWeeks(back) : t.withDayOfMonth(1).minusMonths(back)).toString();
    }

    private void menu() {
        List<String> names = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        names.add("Group settings");
        acts.add(() -> go("manage"));
        if (!open.data.str("code").isEmpty()) {
            names.add("Invite");
            acts.add(this::invite);
        }
        names.add("What I share");
        acts.add(() -> go("share"));
        names.add("Alerts and who sees me");
        acts.add(() -> go("mine"));
        new DBuilder(this).setTitle(open.data.str("name")).setItems(names.toArray(new String[0]), (d, i) -> acts.get(i).run()).show();
    }

    private void loadChallenges() {
        ask(r -> {
            challenges = r;
            if (!only.isEmpty()) show();
        }, "challenges");
    }

    private boolean big() {
        return open.people.size() > CircleRules.FACES;
    }

    private String under() {
        int goal = open.data.num("dayGoal");
        return Lang.tr(CircleClient.members(everyone())) + (goal > 0 ? ", " + Lang.tr("goal") + " " + HallKit.aDay(goal) : "");
    }

    private void show() {
        if (open == null) return;
        running.clear();
        box.removeCallbacks(second);
        box.removeAllViews();
        frame.foot.removeAllViews();
        frame.foot.setVisibility(View.GONE);
        if (!only.isEmpty()) {
            under(open.data.str("name"));
            if (only.equals("teams")) teams();
            else challenges();
            return;
        }
        frame.title.setText(open.data.str("name"));
        under(under());
        menu.setVisibility(View.VISIBLE);
        notice.setVisibility(View.VISIBLE);
        if (page == HALL) {
            hall();
            if (open.mentor) mentor();
        } else if (page == RANKING) ranking();
        else if (page == ATTENDANCE) attendance();
        else group();
    }

    // ------------------------------------------------------------------ the hall

    /** For how many seconds someone sits at the desk now. My own clock is the one of the timer. */
    private int sitting(CircleClient.Person p) {
        if (p.me) {
            StudyData d = StudyStore.load(this);
            if (d.running != null) return (int) (d.shown(System.currentTimeMillis()) / 1000);
        }
        return p.secs + (int) ((System.currentTimeMillis() - readAt) / 1000);
    }

    /** My own place says what this phone knows, also before the server heard of it. */
    private void me() {
        CircleClient.Person p = open.me;
        StudyData d = StudyStore.load(this);
        if (p == null || !open.data.yes("shareLive") || open.data.yes("paused")) return;
        boolean here = d.running != null && counts(d.running);
        if (here) p.live = d.paused() ? "break" : "study";
        else if (d.running == null && CircleLive.now(this) == CircleLive.NONE) p.live = "";
    }

    private boolean counts(String subject) {
        List<String> only = StudyCount.subjects(this, id);
        for (String s : only) if (s.equalsIgnoreCase(subject)) return true;
        return only.isEmpty();
    }

    private void hall() {
        me();
        int lit = open.hidden, total = 0;
        List<CircleClient.Person> all = new ArrayList<>(open.people);
        all.addAll(open.mentors);
        for (CircleClient.Person p : all) {
            if ("study".equals(p.live)) lit++;
            total += Math.max(0, p.day);
        }
        LinearLayout h = Kit.column(this);
        h.setPaddingRelative(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        TextView big = CircleKit.own(this, Lang.tr(lit == 0 ? "No lamp is lit" : lit == 1 ? "1 lamp is lit" : lit + " lamps are lit"), 26, Ui.INK, true);
        if (android.os.Build.VERSION.SDK_INT >= 28) big.setAccessibilityHeading(true);
        h.addView(big, plain());
        h.addView(CircleKit.own(this, Lang.tr(CircleRules.span(total / 60) + " today") + ", " + Lang.tr("everyone together"), 15, Ui.MUTED, false), Ui.wide(this, 2));
        box.addView(h, Ui.wide(this, 14));

        all.sort((x, y) -> x.me != y.me ? x.me ? -1 : 1 : HallKit.state(x) != HallKit.state(y) ? HallKit.state(x) - HallKit.state(y) : HallKit.state(x) == HallKit.LIT ? y.secs - x.secs : y.day - x.day);
        List<View> cells = new ArrayList<>();
        int most = show > 0 ? 200 : 20;
        for (final CircleClient.Person p : all) {
            if (cells.size() >= most) break;
            boolean on = "study".equals(p.live);
            TextView[] line = new TextView[1];
            String under = on ? HallKit.clock(sitting(p)) : "break".equals(p.live) ? Lang.tr("On a break") : p.day > 0 ? Lang.tr(HallKit.hm(p.day) + " today") : Lang.tr(p.day < 0 ? "Not shared" : "Not yet");
            cells.add(HallKit.seat(this, p, under, line, v -> {
                if (p.me) study();
                else member(p);
            }));
            if (on) running.add(new Object[]{line[0], p});
        }
        LinearLayout c = CircleKit.card(this, box, 16);
        c.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 12));
        CircleKit.grid(this, c, cells, 4, 10);
        ((LinearLayout.LayoutParams) c.getChildAt(0).getLayoutParams()).topMargin = Ui.dp(this, 4);
        if (all.size() > cells.size()) {
            TextView t = Kit.link(this, "See all " + all.size(), v -> {
                show = 1;
                show();
            });
            t.setGravity(Gravity.CENTER);
            c.addView(t, plain());
        }
        if (open.hidden > 0) {
            TextView t = Ui.label(this, open.hidden == 1 ? "and 1 more, without a name" : "and " + open.hidden + " more, without a name", 13, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            c.addView(t, Ui.wide(this, 8));
        }
        if (all.size() == 1 && !open.data.str("code").isEmpty()) {
            TextView t = Ui.label(this, "Only you are here so far", 14, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            c.addView(t, Ui.wide(this, 12));
            LinearLayout.LayoutParams lp = Ui.wide(this, 10);
            lp.setMarginStart(Ui.dp(this, 8));
            lp.setMarginEnd(Ui.dp(this, 8));
            c.addView(CircleKit.answer(this, false, Glyph.INVITE, "Invite", v -> invite()), lp);
        }
        missions();
        boolean on = StudyStore.running(this) || CircleLive.now(this) != CircleLive.NONE;
        frame.foot.setVisibility(View.VISIBLE);
        frame.foot.addView(CircleKit.answer(this, true, on ? Glyph.CLOCK : Glyph.GO, on ? "Open my timer" : "Start studying", v -> study()), plain());
        if (!running.isEmpty()) box.postDelayed(second, 1000);
    }

    /** The missions of the day: what the group does each day, how many did it, and what is left for me. */
    private void missions() {
        List<Map<String, Object>> list = maps(open.data, "missions");
        if (list.isEmpty() && !open.boss) return;
        int done = 0;
        for (Map<String, Object> m : list) if (CircleClient.yes(m, "mine")) done++;
        CircleKit.section(this, box, "Missions today", list.isEmpty() || open.mentor ? null : CircleKit.own(this, Lang.tr(done + " of " + list.size() + " done"), 14, Ui.MUTED, false), 16);
        LinearLayout c = CircleKit.card(this, box, 6);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 12), Ui.dp(this, 2));
        for (final Map<String, Object> m : list) {
            final String mid = CircleClient.str(m, "id"), kind = CircleClient.str(m, "kind");
            boolean ok = CircleClient.yes(m, "mine");
            int n = CircleClient.num(m, "n"), of = CircleClient.num(m, "of"), day = open.me == null ? 0 : Math.max(0, open.me.day);
            String under = kind.equals("hours") && !ok && !open.mentor ? Lang.tr(HallKit.hm(day) + " so far") : Lang.tr(n + " of " + of + " did it");
            View end = null;
            if (open.mentor) end = null;
            else if (ok) {
                Glyph g = new Glyph(this, Glyph.CHECK, Ui.night ? 0xFF7ADB99 : 0xFF14692C);
                g.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
                g.setContentDescription(Lang.tr("Done"));
                end = g;
            } else if (kind.equals("hours")) end = CircleKit.own(this, CircleClient.num(m, "part") + "%", 15, Ui.INK, true);
            else if (kind.equals("check")) end = CircleKit.small(this, "Done", v -> tick(m, true));
            LinearLayout r = HallKit.fact(this, c, HallKit.missionGlyph(m), HallKit.missionType(m), HallKit.mission(this, m), under, end, 60);
            if (open.boss || ok && kind.equals("check")) {
                r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
                r.setOnClickListener(v -> about(m, ok && kind.equals("check")));
            }
        }
        if (open.boss && list.size() < 4) {
            LinearLayout r = HallKit.fact(this, c, Glyph.PLUS, Looks.STUDY, Lang.tr("Add a mission"), Lang.tr(list.isEmpty() ? "Something everyone does each day" : "Up to 4 for each day"), null, 60);
            r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            r.setOnClickListener(v -> addMission());
        }
    }

    private void about(Map<String, Object> m, boolean mine) {
        final String mid = CircleClient.str(m, "id");
        List<String> names = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        if (mine) {
            names.add("Not done after all");
            acts.add(() -> tick(m, false));
        }
        if (open.boss) {
            names.add("Take it away");
            acts.add(() -> change(this::load, "missionoff", "id", mid));
        }
        new DBuilder(this).setTitle(HallKit.mission(this, m)).setItems(names.toArray(new String[0]), (d, i) -> acts.get(i).run()).setNegativeButton("Cancel", null).show();
    }

    private void addMission() {
        new DBuilder(this).setTitle("Add a mission").setItems(new String[]{"Light the lamp early", "Study so many hours", "Something of your own"}, (d, i) -> {
            if (i == 0) {
                final int[] at = {300, 330, 360, 390, 420, 480};
                String[] t = new String[at.length];
                for (int k = 0; k < t.length; k++) t[k] = Lang.tr("Before") + " " + CircleKit.clock(this, at[k]);
                new DBuilder(this).setTitle("Lamp lit before").setItems(t, (x, k) -> change(this::load, "mission", "kind", "early", "value", at[k])).setNegativeButton("Cancel", null).show();
            } else if (i == 1) dayGoal();
            else CircleKit.ask(this, "Something of your own", "Each person says when it is done.", "Write 2 answers", "", 60, false, "Add", s -> {
                change(this::load, "mission", "kind", "check", "text", s);
                return null;
            });
        }).setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ the ranking

    private void ranking() {
        box.addView(HallKit.segments(this, Lang.tr(new String[]{"Day", "Week", "Month"}), span, i -> {
            span = i;
            back = 0;
            ranking = null;
            loadRanking();
            show();
        }), Ui.wide(this, 12));
        java.time.LocalDate d = java.time.LocalDate.parse(at());
        String says = span == 0 ? CircleKit.date(d.toString(), "EEEE, d MMMM") : span == 1 ? days(d.minusDays(d.getDayOfWeek().getValue() - 1)) : CircleKit.date(d.toString(), "LLLL yyyy");
        int most = span == 0 ? 60 : span == 1 ? 8 : 1;
        box.addView(HallKit.turn(this, says, "Before", "After", back >= most ? null : () -> step(1), back == 0 ? null : () -> step(-1)), Ui.wide(this, 6));
        if (ranking == null) {
            box.addView(Ui.label(this, "One moment\u2026", 14, Ui.MUTED, false), Ui.wide(this, 12));
            return;
        }
        List<Map<String, Object>> list = maps(ranking, "people");
        int top = 1, mine = -1;
        for (int i = 0; i < list.size(); i++) {
            top = Math.max(top, CircleClient.num(list.get(i), "secs"));
            if (CircleClient.yes(list.get(i), "me")) mine = i;
        }
        LinearLayout c = CircleKit.card(this, box, 6);
        c.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        int shown = show > 0 ? 200 : 30;
        for (int i = 0; i < list.size(); i++) if (i < shown || i == mine) rank(c, list.get(i), top);
        if (list.size() > shown) {
            TextView t = Kit.link(this, "See all " + list.size(), v -> {
                show = 1;
                show();
            });
            t.setGravity(Gravity.CENTER);
            c.addView(t, plain());
        }
        if (list.isEmpty()) c.addView(Ui.label(this, "Nobody is here yet", 14, Ui.MUTED, false), Ui.wide(this, 8));
        gap(list, mine);
    }

    private void step(int by) {
        back += by;
        ranking = null;
        loadRanking();
        show();
    }

    private String days(java.time.LocalDate monday) {
        java.time.LocalDate end = monday.plusDays(6);
        return CircleKit.date(monday.toString(), monday.getMonth() == end.getMonth() ? "d" : "d MMM") + " \u2013 " + CircleKit.date(end.toString(), monday.getMonth() == end.getMonth() ? "d MMMM" : "d MMM");
    }

    private void rank(LinearLayout into, Map<String, Object> m, int top) {
        final String pid = CircleClient.str(m, "id");
        final boolean me = CircleClient.yes(m, "me");
        int secs = CircleClient.num(m, "secs"), at = CircleClient.num(m, "place"), clean = CircleClient.num(m, "clean");
        LinearLayout r = Kit.line(this);
        r.setMinimumHeight(Ui.dp(this, 57));
        r.setPaddingRelative(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        TextView n = CircleKit.own(this, String.valueOf(at), 14, Ui.INK, true);
        n.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        n.setGravity(Gravity.CENTER);
        if (at <= 3 && secs > 0) {   // the first three stand out
            int t = at == 1 ? Looks.MEAL : at == 2 ? Looks.REST : Looks.AFFAIRS;
            n.setBackground(Ui.box(this, CircleKit.ground(t), 0, 9));
            n.setTextColor(CircleKit.ink(t));
        }
        r.addView(n, new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28)));
        LinearLayout w = Kit.column(this), h = Kit.line(this);
        TextView name = CircleKit.own(this, CircleKit.name(CircleClient.person(m)), 15, Ui.INK, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        h.addView(name, Kit.grow());
        TextView v = CircleKit.own(this, Lang.tr(secs < 60 ? "0 min" : CircleRules.span(secs / 60)), 15, Ui.INK, true);
        v.setFontFeatureSettings("tnum");
        h.addView(v, Kit.start(this, -2, -2, 8));
        w.addView(h, plain());
        w.addView(new CircleDraw.Bar(this, secs / (float) top, me ? CircleDraw.full() : DaySky.mix(CircleDraw.base(), Ui.TEAL, 0.56f), CircleDraw.pale(), 6), Ui.wide(this, 5));
        String say = !CircleClient.yes(m, "hours") ? "Does not share the study time" : secs < 60 ? span == 0 && back == 0 ? "Lamp not lit yet" : "No study" : clean >= 0 ? clean + "% phone-free" : "Phone use not measured";
        TextView u = CircleKit.own(this, Lang.tr(say), 12, Ui.MUTED, false);
        w.addView(u, Ui.wide(this, 3));
        r.addView(w, CircleKit.after(this, 12));
        r.setBackground(Ui.pressable(this, me ? CircleKit.calm() : 0x00FFFFFF, 0, 14, Ui.RIPPLE));
        CircleClient.Person p = open.find(pid);
        if (!me && p != null) r.setOnClickListener(x -> member(p));
        into.addView(r, plain());
    }

    /** What is missing to the next place, and when the day, the week or the month ends. */
    private void gap(List<Map<String, Object>> list, int mine) {
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        if (mine >= 0) {
            int secs = CircleClient.num(list.get(mine), "secs"), i = mine;
            while (i >= 0 && CircleClient.num(list.get(i), "secs") <= secs) i--;
            String s = i >= 0 ? Lang.tr(CircleRules.span(Math.max(1, (CircleClient.num(list.get(i), "secs") - secs + 59) / 60)) + " to " + CircleRules.nth(CircleClient.num(list.get(i), "place")) + " place.") : secs > 0 ? Lang.tr("You are in front.") : "";
            if (!s.isEmpty() && back == 0) {
                sb.append(s);
                sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, s.length(), 0);
                sb.setSpan(new android.text.style.ForegroundColorSpan(Ui.INK), 0, s.length(), 0);
            }
        }
        if (back == 0) sb.append(sb.length() > 0 ? " " : "").append(Lang.tr(span == 0 ? "The day ends at " + CircleKit.clock(this, StudyStore.DAY_BEGINS * 60) + ", so a late night still counts for today." : span == 1 ? "The week ends on Sunday night." : "The month ends on its last night."));
        if (sb.length() == 0) return;
        TextView t = CircleKit.own(this, "", 14, Ui.MUTED, false);
        t.setText(sb);
        t.setLineSpacing(Ui.dp(this, 2), 1f);
        t.setPaddingRelative(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        box.addView(t, Ui.wide(this, 10));
    }

    // ------------------------------------------------------------------ the attendance

    private void attendance() {
        java.time.LocalDate t = java.time.LocalDate.ofEpochDay(StudyStore.today()), monday = t.minusDays(t.getDayOfWeek().getValue() - 1).minusWeeks(weeks);
        box.addView(HallKit.turn(this, days(monday), "Before", "After", weeks >= 8 ? null : () -> turnWeek(1), weeks == 0 ? null : () -> turnWeek(-1)), Ui.wide(this, 8));
        if (week == null) {
            box.addView(Ui.label(this, "One moment\u2026", 14, Ui.MUTED, false), Ui.wide(this, 12));
            return;
        }
        int own = week.num("goal"), goal = own > 0 ? own : 360, today = weeks == 0 ? t.getDayOfWeek().getValue() - 1 : -1;
        LinearLayout c = CircleKit.card(this, box, 8);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 9));
        String[] dates = new String[7];
        for (int i = 0; i < 7; i++) dates[i] = String.valueOf(monday.plusDays(i).getDayOfMonth());
        c.addView(new HallKit.Heads(this, CircleKit.days(), dates, today), plain());
        Map<String, Object> missed = null;
        int shown = 0;
        List<Map<String, Object>> list = maps(week, "people");
        for (final Map<String, Object> m : list) {
            boolean me = CircleClient.yes(m, "me");
            int[] d = CircleClient.ints(m, "d"), f = CircleClient.ints(m, "f");
            int past = 0, under = 0;
            for (int i = 0; i < d.length; i++) if (d[i] >= 0 && i != today) {
                past++;
                if (d[i] < goal * 60) under++;
            }
            if (own > 0 && !me && missed == null && past >= 3 && under == past && CircleClient.yes(m, "hours")) missed = m;
            if (shown++ >= (show > 0 ? 200 : 30)) continue;
            HallKit.Week v = new HallKit.Week(this, CircleKit.narrow(CircleClient.person(m)), me, d, f, goal);
            StringBuilder say = new StringBuilder(CircleKit.name(CircleClient.person(m)));
            for (int i = 0; i < d.length; i++) if (d[i] >= 0) say.append(", ").append(CircleKit.days()[i]).append(' ').append(Lang.tr(CircleRules.span(d[i] / 60)));
            v.setContentDescription(say);
            final CircleClient.Person p = open.find(CircleClient.str(m, "id"));
            if (!me && p != null) v.setOnClickListener(x -> member(p));
            c.addView(v, plain());
        }
        if (list.size() > 30 && show == 0) c.addView(Kit.link(this, "See all " + list.size(), v -> {
            show = 1;
            show();
        }), plain());
        List<View> key = new ArrayList<>();
        key.add(key(HallKit.Week.shade(goal * 60, goal), Lang.tr(own > 0 ? "Goal" : "At least") + ", " + Lang.tr(CircleRules.span(goal))));
        key.add(key(HallKit.Week.shade(goal * 40, goal), Lang.tr(CircleRules.span(goal * 2 / 3) + " to " + CircleRules.span(goal))));
        key.add(key(HallKit.Week.shade(60, goal), Lang.tr("Under " + CircleRules.span(goal * 2 / 3))));
        key.add(key(HallKit.Week.shade(0, goal), Lang.tr("None")));
        LinearLayout k = CircleKit.flow(this, key, 56);
        k.setPaddingRelative(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        box.addView(k, Ui.wide(this, 12));
        TextView small = Ui.label(this, "The small time is when the first lamp of the day was lit.", 13, Ui.MUTED, false);
        small.setPaddingRelative(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        box.addView(small, Ui.wide(this, 10));
        if (open.boss && missed != null) {
            final String pid = CircleClient.str(missed, "id"), name = CircleClient.str(missed, "name");
            LinearLayout w = CircleKit.card(this, box, 12), r = Kit.line(this), l = Kit.column(this);
            w.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            l.addView(CircleKit.own(this, Lang.tr(name + " missed the goal every day"), 15, Ui.INK, true), plain());
            l.addView(CircleKit.quiet(this, Lang.tr(open.mentors.isEmpty() ? "Only the owner sees this" : "Only mentors and the owner see this")), Ui.wide(this, 2));
            View send = CircleKit.small(this, "Send a note", v -> note(pid, name));
            if (getResources().getConfiguration().fontScale > 1.15f) {   // big letters: the button goes under the words
                w.addView(l, plain());
                w.addView(send, Ui.wide(this, 10));
            } else {
                r.addView(l, Kit.grow());
                r.addView(send, Kit.start(this, -2, -2, 12));
                w.addView(r, plain());
            }
        }
    }

    private void turnWeek(int by) {
        weeks += by;
        week = null;
        loadWeek();
        show();
    }

    private View key(int color, String text) {
        LinearLayout r = Kit.line(this);
        View v = new View(this);
        v.setBackground(Ui.box(this, color, 0, 4));
        r.addView(v, new LinearLayout.LayoutParams(Ui.dp(this, 14), Ui.dp(this, 14)));
        r.addView(CircleKit.own(this, text, 12, Ui.MUTED, false), Kit.start(this, -2, -2, 6));
        r.setPaddingRelative(0, Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2));
        return r;
    }

    private void note(String pid, String name) {
        LinearLayout in = CircleKit.sheet(this);
        final EditText e = CircleKit.lines(this, "What helps now?", 300, 3);
        in.addView(e, Ui.wide(this, 4));
        TextView wrong = CircleKit.wrong(this, in);
        CircleKit.stay(new DBuilder(this).setTitle(Lang.tr("Note to") + " " + name).setView(in).setNegativeButton("Cancel", null).setPositiveButton("Send the note", null).show(), wrong, () -> {
            String s = e.getText().toString().trim();
            if (s.isEmpty()) return "Write the note first.";
            change(() -> say("Sent. They see it when they open the app, or within about an hour."), "word", "person", pid, "kind", "note", "text", s);
            return null;
        });
        CircleKit.keyboard(e);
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
            if (open.boss && byDay) CircleKit.tap(this, CircleKit.list(this, box, 12), Glyph.TARGET, Looks.STUDY, "Set a goal for everyone", "Hours of study each week, everyone together", this::goalDialog);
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

    // ------------------------------------------------------------------ the week

    /** The teams by the time their people studied this week, on average, the most first. In minutes. */
    private List<Map.Entry<String, Integer>> teamOrder() {
        Map<String, int[]> sum = new java.util.LinkedHashMap<>();
        if (ranking != null) for (Map<String, Object> m : maps(ranking, "people")) {
            CircleClient.Person p = open.find(CircleClient.str(m, "id"));
            if (p == null || p.team.isEmpty() || !CircleClient.yes(m, "hours")) continue;
            int[] s = sum.computeIfAbsent(p.team, k -> new int[2]);
            s[0] += CircleClient.num(m, "secs") / 60;
            s[1]++;
        }
        Map<String, Integer> avg = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, int[]> e : sum.entrySet()) avg.put(e.getKey(), Math.round(e.getValue()[0] / (float) e.getValue()[1]));
        List<Map.Entry<String, Integer>> out = new ArrayList<>(avg.entrySet());
        out.sort((a, b) -> b.getValue() - a.getValue());
        return out;
    }

    private void teams() {
        List<Map.Entry<String, Integer>> order = teamOrder();
        String mine = open.data.str("team");
        LinearLayout c = CircleKit.card(this, box, 16);
        int side = Ui.dp(this, 6);
        c.setPadding(side, Ui.dp(this, 16), side, Ui.dp(this, 10));
        LinearLayout h = CircleKit.head(this, maps(open.data, "teams").size() + " teams", Ui.label(this, "Study this week, on average", 13, Ui.MUTED, false));
        h.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        c.addView(h, plain());
        int best = 1;
        for (Map.Entry<String, Integer> e : order) best = Math.max(best, e.getValue());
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
            r.addView(new CircleDraw.Bar(this, e.getValue() / (float) best, me ? CircleDraw.full() : CircleDraw.half(), CircleDraw.pale()), CircleKit.after(this, 8));
            r.addView(CircleKit.own(this, Lang.tr(CircleRules.span(e.getValue())), 14, Ui.INK, true), Kit.start(this, -2, -2, 12));
            c.addView(r, plain());
        }
        if (order.isEmpty()) {
            TextView t = Ui.label(this, "No study yet this week", 14, Ui.MUTED, false);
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
                m.addView(CircleKit.quiet(this, gap == 0 ? Lang.tr("Level with") + " " + open.teamName(order.get(own - 2).getKey()) : Lang.tr(CircleRules.span(gap) + " behind") + " " + open.teamName(order.get(own - 2).getKey())), Ui.wide(this, 2));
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
        box.addView(CircleKit.answer(this, false, -1, "Start a challenge", v -> start()), Ui.wide(this, 16));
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
            TextView t = CircleKit.own(this, CircleKit.name(p), 14, Ui.INK, p.me);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 64), -2));
            for (int i = 0; i < 7; i++) r.addView(new CircleDraw.Tick(this, i < p.state.length() ? p.state.charAt(i) : '2'), new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(r, Ui.wide(this, 2));
        }
        if (who.size() > 12) c.addView(Ui.label(this, "and " + (who.size() - 12) + " more", 13, Ui.MUTED, false), Ui.wide(this, 4));
        if (!open.mentor) {
            if (joined) c.addView(Kit.link(this, "Leave this challenge", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", false)), Ui.wrap(this, 4));
            else c.addView(CircleKit.answer(this, false, -1, "Join in", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", true)), Ui.wide(this, 12));
        }
    }

    private void decide(LinearLayout c, String kid, boolean asked) {
        if (asked) CircleKit.pair(this, c, CircleKit.answer(this, false, -1, "No", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", false)),
                CircleKit.answer(this, true, -1, "Accept", v -> change(this::loadChallenges, "challengejoin", "id", kid, "on", true)), 14);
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
        coming();
        LinearLayout c = CircleKit.card(this, box, 16), r = Kit.line(this);
        String name = open.data.str("name");
        r.addView(CircleKit.letter(this, name, 56));
        LinearLayout w = Kit.column(this);
        w.addView(CircleKit.own(this, name, 20, Ui.INK, true), plain());
        w.addView(CircleKit.own(this, Lang.tr(CircleClient.members(open.people.size() + open.mentors.size())), 14, Ui.MUTED, false), Ui.wide(this, 2));
        r.addView(w, CircleKit.after(this, 16));
        c.addView(r, plain());
        String about = open.data.str("about");
        if (!about.isEmpty()) c.addView(CircleKit.own(this, about, 14, Ui.MUTED, false), Ui.wide(this, 12));
        if (o != null) {
            LinearLayout h = Kit.line(this);
            h.setMinimumHeight(Ui.dp(this, 48));
            h.addView(new Glyph(this, Glyph.CROWN, CircleKit.strong(Looks.AFFAIRS)), new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
            h.addView(CircleKit.own(this, Lang.tr("Owner") + ": " + (o.me ? Lang.tr("You") : o.name), 15, Ui.INK, false), CircleKit.after(this, 12));
            h.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            if (!o.me) h.setOnClickListener(v -> person(o));
            c.addView(h, Ui.wide(this, 10));
        }
        c.addView(CircleKit.answer(this, false, Glyph.GEAR, open.boss ? "Manage the group" : "Group settings", v -> go("manage")), Ui.wide(this, 8));

        LinearLayout q = Kit.line(this);
        q.setBaselineAligned(false);
        q.setGravity(Gravity.TOP);
        if (!open.data.str("code").isEmpty()) quick(q, Glyph.INVITE, Looks.STUDY, "Invite", this::invite);
        quick(q, Glyph.TIMER, Looks.EXERCISE, "Rooms", () -> go("rooms"));
        if (open.mentor) quick(q, Glyph.CHECKLIST, Looks.OWN, "Give a task", () -> go("task"));
        else quick(q, Glyph.CALENDAR, Looks.OWN, "Common time", () -> go("common"));
        quick(q, Glyph.BELL, Looks.MEAL, "Notices", () -> go("notices"));
        box.addView(q, Ui.wide(this, 16));

        LinearLayout t = CircleKit.list(this, box, 12);
        CircleKit.tap(this, t, Glyph.FLAME, Looks.AFFAIRS, "Challenges", "Up early, no phone, or hours against one person", () -> only("challenges"));
        if (!maps(open.data, "teams").isEmpty()) CircleKit.tap(this, t, Glyph.LAYERS, Looks.NIGHT, "Teams", "Which team studied longest this week", () -> only("teams"));
        CircleKit.tap(this, t, Glyph.STAR, Looks.OWN, "Last week", "Who got better, and who began early", () -> go("result"));
        goal(true);

        int asks = open.data.num("asks");
        if (asks > 0 || open.boss || open.data.yes("invite")) {
            LinearLayout in = CircleKit.list(this, box, 16);
            if (asks > 0) CircleKit.tap(this, in, CircleKit.icon(this, Glyph.PERSON, Looks.AFFAIRS), Lang.tr(asks == 1 ? "1 person asks to join" : asks + " people ask to join"), Lang.tr("Only mentors and the owner see this"), Kit.chevron(this), () -> go("join"));
            CircleKit.tap(this, in, Glyph.INVITE, Looks.STUDY, "Add by member ID", "They join only if they accept", this::byId);
        }
        members();   // last: a group can have 150 people
    }

    /** Asks somebody in by the member ID, which stands on their profile. The answer never tells whose it is. */
    private void byId() {
        CircleKit.ask(this, "Add by member ID", "Your friend finds it on My profile. They get an invitation and join only if they accept.", "Member ID", "", 9, true, "Invite", s -> {
            String tag = CircleClient.tag(s);
            if (tag.isEmpty()) return "A member ID has 6 letters and numbers";
            ask(r -> say("Invitation sent"), "invite", "tag", tag);
            return null;
        });
    }

    private void only(String what) {
        startActivity(new Intent(this, CircleActivity.class).putExtra(EXTRA_ID, id).putExtra(EXTRA_ONLY, what));
    }

    /** One of the things a group does together: a picture with a word under it. */
    private void quick(LinearLayout into, int glyph, int type, String name, Runnable then) {
        LinearLayout t = Kit.column(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        t.addView(CircleKit.icon(this, glyph, type, 52));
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
        CircleKit.finder(e);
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
            place(l, p, s);
        }
    }

    private static int order(CircleClient.Person p) {
        return p.owner ? 0 : p.mentor ? 1 : p.me ? 2 : 3;
    }

    /** One person: the role as a word that stands out, and everything that can be done behind the three dots. */
    private void place(LinearLayout into, CircleClient.Person p, String under) {
        View more = p.me ? null : Kit.action(this, Glyph.MORE, "More", v -> personMenu(p, this::load));
        LinearLayout r = CircleKit.item(this, into, CircleKit.face(this, p, 40), CircleKit.name(p), under, more);
        LinearLayout w = (LinearLayout) r.getChildAt(1);
        CircleKit.quietTag((TextView) w.getChildAt(0), p);
        if (!under.isEmpty() && !p.live.isEmpty()) ((TextView) w.getChildAt(1)).setTextColor("study".equals(p.live) ? Ui.TEAL_DARK : Ui.AMBER);
        List<View> tags = new ArrayList<>();
        if (p.owner) tags.add(CircleKit.tag(this, Lang.tr("Owner"), Looks.AFFAIRS));
        if (p.mentor) tags.add(CircleKit.tag(this, Lang.tr("Mentor"), Looks.OWN));
        if (p.star) tags.add(CircleKit.tag(this, Lang.tr("Friend"), Looks.EXERCISE));
        if (!tags.isEmpty()) w.addView(CircleKit.flow(this, tags, 170), Ui.wide(this, 5));
        if (!p.me) {
            r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            r.setOnClickListener(v -> member(p));
        }
    }

    // ------------------------------------------------------------------ a mentor's front page

    private void mentor() {
        CircleKit.section(this, box, "How everyone stands", null, 24);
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
        CircleKit.pair(this, box, CircleKit.answer(this, true, -1, "Give a task", v -> go("task")), CircleKit.answer(this, false, -1, "Report as PDF", v -> CirclePdf.share(this, open, people)), 16);
        LinearLayout m = CircleKit.card(this, box, 16);
        m.addView(CircleKit.head(this, "Mentors", null), plain());
        LinearLayout l = Kit.column(this);
        m.addView(l, plain());
        for (Map<String, Object> q : CircleClient.maps(board.data, "mentors")) {
            int n = 0;
            for (Map<String, Object> t : teams) if (CircleClient.str(t, "mentor").equals(CircleClient.str(q, "id"))) n++;
            CircleKit.item(this, l, CircleKit.face(this, CircleClient.str(q, "id"), CircleClient.str(q, "name"), 40), CircleKit.name(CircleClient.person(q)),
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
            c.addView(CircleKit.answer(this, true, -1, "Who can join", v -> go("join")), Ui.wide(this, 14));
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
            CircleKit.item(this, l, CircleKit.face(this, pid, name, 40), CircleKit.name(CircleClient.person(q)), s, end).setOnClickListener(v -> go("person", "person", pid, "name", name));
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
