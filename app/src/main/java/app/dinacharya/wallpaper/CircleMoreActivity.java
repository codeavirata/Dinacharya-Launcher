package app.dinacharya.wallpaper;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The pages behind a circle: who studies now, rooms, a common time, one person, the week that is over, notices, tasks, joining, and one's own settings. */
public class CircleMoreActivity extends CircleScreen {
    static final String EXTRA_PAGE = "page";
    private static final long LOOK_MS = 60000L;

    private String page = "", who = "";
    private CircleClient.Answer data;
    private long readAt;
    /** The chip that is on, and whether a long list is shown whole. */
    private int pick;
    private boolean all;
    private CircleDraw.Timer timer;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!front) return;
            if (page.equals("timer")) {
                time();
                box.postDelayed(this, 1000);
                return;
            }
            load();
            box.postDelayed(this, LOOK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = text(EXTRA_ID);
        page = text(EXTRA_PAGE);
        who = text("person");
        open = SEEN.get(id);
        if (b != null) pick = b.getInt("pick");
        String circle = open == null ? "" : open.data.str("name");
        switch (page) {
            case "live": frame(b, Lang.tr("Studying now"), "", Kit.action(this, Glyph.HELP, "What the rings mean", v -> rings())); break;
            case "rooms": frame(b, Lang.tr("Study rooms"), circle); break;
            case "common": frame(b, Lang.tr("Find a common time"), circle); break;
            case "person": frame(b, text("name"), "", Kit.action(this, Glyph.MORE, "More", v -> about())); break;
            case "result": frame(b, "", ""); break;
            case "task": frame(b, Lang.tr("Give a task"), circle); break;
            case "notices": frame(b, Lang.tr("Notices"), circle); break;
            case "join": frame(b, Lang.tr("Who can join"), circle); break;
            case "mine": frame(b, Lang.tr("Alerts and who sees me"), circle); break;
            case "manage": frame(b, Lang.tr("Group settings"), circle); break;
            case "gone": frame(b, Lang.tr("Removed people"), circle); break;
            case "timer": frame(b, "", ""); break;
            default:
                page = "share";
                frame(b, Lang.tr("What I share"), circle);
        }
        under(sub.getText().toString());
    }

    private String text(String key) {
        String s = getIntent() == null ? null : getIntent().getStringExtra(key);
        return s == null ? "" : s;
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("pick", pick);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (open == null && !page.equals("timer")) read(this::begin);   // the app was away: the circle is read first
        else begin();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (counted != null) counted.run();
        box.removeCallbacks(tick);
    }

    private void begin() {
        if (!page.equals("person") && !page.equals("live") && !page.equals("timer") && !page.equals("result")) under(open.data.str("name"));
        if (page.equals("timer")) {
            timerPage();
            box.removeCallbacks(tick);
            box.post(tick);
            return;
        }
        if (page.equals("task")) {
            if (box.getChildCount() == 0) task();
            return;
        }
        if (page.equals("mine")) mine();
        else if (page.equals("share")) share();
        else if (page.equals("manage")) {
            manage();
            read(this::manage);
        }
        else load();
        if (page.equals("live") || page.equals("rooms")) {
            box.removeCallbacks(tick);
            box.postDelayed(tick, LOOK_MS);
        }
    }

    private void load() {
        if (data == null) note.setText("One moment\u2026");
        switch (page) {
            case "live": read(() -> show(open.data)); break;
            case "person": ask(this::show, "person", "person", who); break;
            case "common": ask(this::show, "common", "on", day(pick)); break;
            case "join": read(() -> ask(this::show, "asks")); break;
            default: ask(this::show, page);
        }
    }

    private void show(CircleClient.Answer r) {
        data = r;
        readAt = System.currentTimeMillis();
        note.setText("");
        draw();
    }

    private void draw() {
        box.removeAllViews();
        switch (page) {
            case "live": live(); break;
            case "rooms": rooms(); break;
            case "common": common(); break;
            case "person": person(); break;
            case "result": result(); break;
            case "notices": notices(); break;
            case "join": join(); break;
            case "gone": gone(); break;
            default:
        }
    }

    @Override
    protected void reread() {
        if (page.equals("manage")) read(this::manage);
        else read(this::later);
    }

    @Override
    protected void redraw() {
        if (page.equals("manage")) manage();
        else if (data != null) draw();
    }

    private void later() {
        box.removeAllViews();
        load();
    }

    // ------------------------------------------------------------------ the settings of the group

    /** Everything that can be set for a group, in one place. A member sees who owns it and the own settings; the owner sees all of it. */
    private void manage() {
        final int y = frame.scroll.getScrollY();
        box.removeAllViews();
        under(open.data.str("name"));
        CircleClient.Person owner = null;
        for (List<CircleClient.Person> l : java.util.Arrays.asList(open.mentors, open.people)) for (CircleClient.Person p : l) if (p.owner) owner = p;
        final CircleClient.Person o = owner;
        CircleKit.section(this, box, "About the group", null, 8);
        LinearLayout a = CircleKit.list(this, box, 8);
        Glyph pen = new Glyph(this, Glyph.EDIT, Ui.MUTED);
        pen.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        if (open.owner) CircleKit.tap(this, a, CircleKit.icon(this, Glyph.PEOPLE, Looks.STUDY), Lang.tr("Name of the group"), open.data.str("name"), pen, this::rename);
        else CircleKit.item(this, a, CircleKit.icon(this, Glyph.PEOPLE, Looks.STUDY), Lang.tr("Name of the group"), open.data.str("name"), null);
        if (open.owner) CircleKit.tap(this, a, CircleKit.icon(this, Glyph.CROWN, Looks.AFFAIRS), Lang.tr("Owner"), Lang.tr("You"), CircleKit.small(this, "Hand over", v -> handOver()), this::handOver);
        else if (o != null) CircleKit.tap(this, a, CircleKit.icon(this, Glyph.CROWN, Looks.AFFAIRS), Lang.tr("Owner"), o.name, Kit.chevron(this), () -> person(o));

        if (open.boss) {
            CircleKit.section(this, box, "People", null, 24);
            LinearLayout p = CircleKit.list(this, box, 8);
            CircleKit.tap(this, p, CircleKit.icon(this, Glyph.PERSON, Looks.STUDY), Lang.tr("Members"), Lang.tr(open.owner ? "Remove someone, or change a role" : "Everyone in this group"), CircleKit.more(this, value(String.valueOf(everyone()))), () -> manyPeople());
            if (open.owner) CircleKit.tap(this, p, Glyph.STAR, Looks.OWN, "Add a mentor", "Guides the others and is in no ranking", this::addMentor);
            int asks = open.data.num("asks");
            CircleKit.tap(this, p, CircleKit.icon(this, Glyph.INVITE, Looks.EXERCISE), Lang.tr("Who can join"), Lang.tr("The code, the rules and the people who ask"), asks > 0 ? CircleKit.tag(this, String.valueOf(asks), Looks.AFFAIRS) : Kit.chevron(this), () -> go("join"));
            if (open.people.size() >= 10) CircleKit.tap(this, p, Glyph.LAYERS, Looks.NIGHT, "Teams", "Equal teams, ranked against each other", this::teamsDialog);
            if (open.owner) CircleKit.tap(this, p, Glyph.LOCK, Looks.STUDY, "Removed people", "Let someone back in", () -> go("gone"));

            CircleKit.section(this, box, "The hall", null, 24);
            LinearLayout q = CircleKit.list(this, box, 8);
            int dayGoal = open.data.num("dayGoal"), idle = open.data.num("idle"), can = open.data.num("open");
            CircleKit.tap(this, q, CircleKit.icon(this, Glyph.CLOCK, Looks.STUDY), Lang.tr("Daily goal for everyone"), Lang.tr("The attendance is measured by it"), CircleKit.more(this, value(dayGoal > 0 ? Lang.tr(CircleRules.span(dayGoal)) : Lang.tr("None"))), this::dayGoal);
            if (open.owner) {
                CircleKit.tap(this, q, CircleKit.icon(this, Glyph.SEARCH, Looks.EXERCISE), Lang.tr("Who can find it"), Lang.tr(can == 0 ? "Only with my code" : can == 1 ? "Anyone, after I accept" : "Anyone"), Kit.chevron(this), this::whoCan);
                String exam = HallKit.examName(open.data.str("exam")), about = open.data.str("about");
                CircleKit.tap(this, q, CircleKit.icon(this, Glyph.BOOK, Looks.AFFAIRS), Lang.tr("Exam"), exam.isEmpty() ? Lang.tr("Not chosen") : exam, Kit.chevron(this), this::examOf);
                CircleKit.tap(this, q, CircleKit.icon(this, Glyph.EDIT, Looks.OWN), Lang.tr("What the group is about"), about.isEmpty() ? Lang.tr("Shown before someone joins") : about, Kit.chevron(this), this::aboutIt);
                CircleKit.toggle(this, q, "Remove after " + (idle > 0 ? idle : 5) + " days without study", "They are warned the day before", idle > 0, on -> change(this::reread, this::manage, "hall", "idle", on ? 5 : 0));
            }

            CircleKit.section(this, box, "Study plan", null, 24);
            LinearLayout g = CircleKit.list(this, box, 8);
            int goal = open.data.num("goal") / 60;
            CircleKit.tap(this, g, CircleKit.icon(this, Glyph.TARGET, Looks.EXERCISE), Lang.tr("Goal for this group"), Lang.tr("Hours of study each week, everyone together"), goal > 0 ? CircleKit.more(this, value(Lang.tr(goal + "h"))) : Kit.chevron(this), this::goalDialog);
            String date = open.data.str("dateName");
            CircleKit.tap(this, g, CircleKit.icon(this, Glyph.CALENDAR, Looks.MEAL), Lang.tr("A date to work for"), date.isEmpty() ? Lang.tr("Everyone sees how many days are left") : date + ", " + CircleKit.date(open.data.str("dateDay"), "d MMMM"), Kit.chevron(this), this::dateDialog);
        }

        CircleKit.section(this, box, "Only for me", null, 24);
        LinearLayout m = CircleKit.list(this, box, 8);
        CircleKit.tap(this, m, Glyph.EYE_OFF, Looks.STUDY, "What I share", "Your score, your hours and when you study", () -> go("share"));
        CircleKit.tap(this, m, Glyph.BELL, Looks.MEAL, "Alerts and who sees me", "For this group", () -> go("mine"));

        LinearLayout z = CircleKit.list(this, box, 24);
        CircleKit.danger(this, z, Glyph.EXIT, "Leave the group", null, this::leave);
        if (open.owner) CircleKit.danger(this, z, Glyph.TRASH, "Delete the group", "For all its members. This cannot be undone.", this::deleteGroup);
        else CircleKit.danger(this, z, Glyph.FLAG, "Report this group", null, () -> report(this, null));
        if (y > 0) frame.scroll.post(() -> frame.scroll.scrollTo(0, y));
    }

    private void whoCan() {
        final android.app.AlertDialog[] d = new android.app.AlertDialog[1];
        LinearLayout in = CircleKit.sheet(this);
        HallActivity.who(this, in, open.data.num("open"), i -> {
            d[0].dismiss();
            if (i == 0) change(this::reread, "hall", "open", 0);
            else CircleKit.sure(this, "Show the group to everyone?", "People who prepare for the same exam can find its name, what it is about and how many study in it. Names of members are seen only by members.", "Show it", () -> change(this::reread, "hall", "open", i));
        });
        d[0] = new DBuilder(this).setTitle("Who can join").setView(in).setNegativeButton("Cancel", null).show();
    }

    private void examOf() {
        DBuilder b = new DBuilder(this);
        b.setMenu(HallKit.examNames(), HallKit.exam(open.data.str("exam")), (d, i) -> change(this::reread, "hall", "exam", HallKit.EXAMS[i]));
        b.setTitle("Exam").setNegativeButton("Cancel", null).show();
    }

    private void aboutIt() {
        LinearLayout in = CircleKit.sheet(this);
        final EditText e = CircleKit.lines(this, "When you study, what you expect, your city", 300, 3);
        e.setText(open.data.str("about"));
        in.addView(e, Ui.wide(this, 4));
        TextView wrong = CircleKit.wrong(this, in);
        CircleKit.stay(new DBuilder(this).setTitle("What the group is about").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Save", null).show(), wrong, () -> {
            change(this::reread, "hall", "about", e.getText().toString().trim());
            return null;
        });
        CircleKit.keyboard(e);
    }

    private TextView value(String text) {
        TextView t = CircleKit.own(this, text, 16, Ui.INK, true);
        t.setMaxLines(1);
        return t;
    }

    /** The members are listed on the page of the group. */
    private void manyPeople() {
        startActivity(new android.content.Intent(this, CircleActivity.class).putExtra(EXTRA_ID, id).putExtra("page", CircleActivity.GROUP).addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    /** The people the owner took out, who cannot come back with the code. */
    private void gone() {
        List<Map<String, Object>> who = maps(data, "people");
        if (who.isEmpty()) {
            CircleKit.empty(this, box, Glyph.CHECK_ROUND, Looks.EXERCISE, "Nobody is removed", "Someone you remove cannot join again with the code. You can let them back in here.", 8);
            return;
        }
        LinearLayout l = CircleKit.list(this, box, 8);
        for (Map<String, Object> m : who) {
            final String pid = CircleClient.str(m, "id"), name = CircleClient.str(m, "name");
            CircleKit.item(this, l, CircleKit.face(this, pid, name, 40), name, Lang.tr("Cannot join with the code"), CircleKit.small(this, "Let back in", v -> change(() -> {
                say("They can join again with the code.");
                later();
            }, "letback", "person", pid)));
        }
        CircleKit.foot(this, box, "Nobody is put back by this. The person joins again with the code of the group.");
        ((LinearLayout.LayoutParams) box.getChildAt(box.getChildCount() - 1).getLayoutParams()).topMargin = Ui.dp(this, 12);
    }

    // ------------------------------------------------------------------ who studies now

    private void live() {
        long gone = (System.currentTimeMillis() - readAt) / 1000;
        final String team = open.data.str("team");
        under(Lang.tr(open.studying() + " of " + open.people.size()) + ", " + Lang.tr("updated every minute"));
        boolean teams = !team.isEmpty();
        final String[] names = teams ? new String[]{"Everyone", "My team", "Friends", "In a room"} : new String[]{"Everyone", "Friends", "In a room"};
        pick = Math.min(pick, names.length - 1);
        box.addView(CircleKit.pills(this, names, pick, at -> {
            pick = at;
            draw();
        }), Ui.wide(this, 8));
        String on = names[pick];
        List<CircleClient.Person> near = new ArrayList<>(), far = new ArrayList<>(), rest = new ArrayList<>();
        for (CircleClient.Person p : CircleClient.byLive(open.people)) {
            boolean mine = teams && team.equals(p.team);
            if (p.live.isEmpty() || on.equals("My team") && !mine || on.equals("Friends") && !p.star || on.equals("In a room") && p.room.isEmpty()) continue;
            if ("break".equals(p.live)) rest.add(p);
            else if (mine || p.star || p.me) near.add(p);
            else far.add(p);
        }
        boolean every = on.equals("Everyone");
        if (!near.isEmpty()) faces(teams ? "My team and friends" : "Friends", Ui.label(this, String.valueOf(near.size()), 13, Ui.MUTED, false), near, gone, 200, 0, 12);
        if (!far.isEmpty() || every && open.hidden > 0) faces(near.isEmpty() ? "Everyone" : "Others", Ui.label(this, "Longest first", 13, Ui.MUTED, false), far, gone, all ? 200 : 12, every ? open.hidden : 0, 16);
        if (!rest.isEmpty() || every && open.hiddenRest > 0) faces("On a break", Ui.label(this, CircleClient.members(rest.size() + (every ? open.hiddenRest : 0)).replace("members", "people").replace("member", "person"), 13, Ui.MUTED, false), rest, gone, all ? 200 : 8, every ? open.hiddenRest : 0, 16);
        if (box.getChildCount() == 1) CircleKit.empty(this, box, Glyph.TIMER, Looks.STUDY, "Nobody is studying here now", "Be the first. The others see it.", 16);
        if (CircleLive.now(this) == CircleLive.NONE && !StudyStore.running(this)) box.addView(CircleKit.answer(this, true, -1, "Start studying", v -> study()), Ui.wide(this, 16));
    }

    private void faces(String title, View end, List<CircleClient.Person> people, long gone, int most, int hidden, float top) {
        LinearLayout c = CircleKit.card(this, box, top);
        c.addView(CircleKit.head(this, title, end), plain());
        List<View> cells = new ArrayList<>();
        for (CircleClient.Person p : people) if (cells.size() < most) cells.add(CircleKit.cell(this, p, "break".equals(p.live) ? Lang.tr(CircleRules.span((p.secs + gone) / 60)) : line(p, gone), v -> person(p)));
        CircleKit.grid(this, c, cells, 4, 8);
        if (people.size() > cells.size()) {
            TextView t = Kit.link(this, "Show " + (people.size() - cells.size()) + " more", v -> {
                all = true;
                draw();
            });
            c.addView(t, plain());
        }
        if (hidden > 0) {
            TextView t = Ui.label(this, hidden == 1 ? "and 1 more, without a name" : "and " + hidden + " more, without a name", 13, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            c.addView(t, Ui.wide(this, 8));
        }
    }

    private void rings() {
        LinearLayout in = CircleKit.sheet(this);
        String[][] k = {{"study", "", "Studying", "The time under the name is this sitting, without breaks."}, {"study", "r", "Studying in a room", "Two rings. Tap the person to go to the same room."},
                {"break", "", "On a break", "Ends by itself after 30 minutes."}, {"", "", "Not studying", "No ring. Shows how much it was today."}};
        String[] names = {"Kabir", "Isha", "Dev", "Vikram"};
        for (int i = 0; i < k.length; i++) {
            CircleClient.Person p = new CircleClient.Person();
            p.id = names[i];
            p.name = names[i];
            p.live = k[i][0];
            p.room = k[i][1];
            CircleKit.item(this, in, CircleKit.face(this, p, 48), Lang.tr(k[i][2]), Lang.tr(k[i][3]), null);
        }
        TextView t = Ui.label(this, "You are shown only while you study live, and only if you allow it. Nobody sees which subject or app.", 14, Ui.INK, false);
        int pad = Ui.dp(this, 14);
        t.setPadding(pad, pad, pad, pad);
        t.setBackground(Ui.box(this, CircleDraw.pale(), 0, 16));
        in.addView(t, Ui.wide(this, 10));
        new DBuilder(this).setTitle("What the rings mean").setView(in).setPositiveButton("Got it", null).show();
    }

    // ------------------------------------------------------------------ while I study

    private void timerPage() {
        box.removeAllViews();
        int is = CircleLive.now(this);
        SlotNow s = SlotNow.read(this);
        frame.title.setText(s.kind == Routine.TASK && !s.title.isEmpty() && is == CircleLive.STUDY ? s.title : Lang.tr(is == CircleLive.BREAK ? "On a break" : "Studying live"));
        under(is == CircleLive.NONE ? "" : Lang.tr("Until") + " " + CircleLive.clock(this, CircleLive.until(this)));
        if (is == CircleLive.NONE) {
            box.addView(CircleKit.words(this, "Well done", "This sitting is over. Your group sees the study of today."), Ui.wide(this, 16));
            box.addView(CircleKit.answer(this, true, -1, "Study again", v -> {
                finish();
                study();
            }), Ui.wide(this, 16));
            box.addView(CircleKit.answer(this, false, -1, "Back to the group", v -> finish()), Ui.wide(this, 8));
            return;
        }
        timer = new CircleDraw.Timer(this);
        box.addView(timer, Ui.wide(this, 32));
        if (open != null) {
            List<CircleClient.Person> with = new ArrayList<>();
            int n = open.studying();
            for (CircleClient.Person p : CircleClient.nearFirst(open.people, open.data.str("team"))) {
                if (!"study".equals(p.live)) continue;
                if (p.me) n--;
                else if (with.size() < 6) with.add(p);
            }
            LinearLayout c = Kit.column(this);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            if (!with.isEmpty()) c.addView(new CircleDraw.Faces(this, with, 40), new LinearLayout.LayoutParams(-2, -2));
            TextView t = Ui.label(this, n <= 0 ? "You are the first one today" : n == 1 ? "1 other is studying with you" : n + " others are studying with you", 18, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            c.addView(t, Ui.wide(this, 14));
            boolean shown = open.data.yes("shareLive");
            TextView u = Ui.label(this, shown ? "Your group sees you with a ring and the time. Cheers wait until you finish." : "This group does not see that you study. You can change it under What I share.", 14, Ui.MUTED, false);
            u.setGravity(Gravity.CENTER);
            u.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
            c.addView(u, Ui.wide(this, 4));
            box.addView(c, Ui.wide(this, 36));
        }
        View end = CircleKit.answer(this, is != CircleLive.BREAK, -1, "Finish", v -> me(() -> CircleLive.finish(this)));
        if (is == CircleLive.TOGETHER) box.addView(end, Ui.wide(this, 36));
        else CircleKit.pair(this, box, is == CircleLive.BREAK ? end : CircleKit.answer(this, false, -1, "Take a break", v -> me(() -> CircleLive.rest(this))),
                is == CircleLive.BREAK ? CircleKit.answer(this, true, -1, "Back to study", v -> me(() -> CircleLive.back(this))) : end, 36);
        time();
    }

    private void me(Runnable what) {
        what.run();
        CircleLive.tell(this);
        timerPage();
    }

    private void time() {
        int is = CircleLive.now(this);
        if (timer == null || is == CircleLive.NONE) {
            if (timer != null) {
                timer = null;
                timerPage();
            }
            return;
        }
        long now = System.currentTimeMillis(), from = CircleLive.from(this), until = CircleLive.until(this);
        if (is == CircleLive.TOGETHER) {
            LiveTimer t = CircleLive.timer(this);
            timer.rest = t.phase(now) == LiveTimer.BREAK;
            until = t.next(now);
            from = until - (timer.rest ? t.rest : t.study) * 60000L;
            timer.big = LiveTimer.clock((until - now) / 1000);
            timer.line = Lang.tr(timer.rest ? "Break" : "Round " + t.round(now) + " of " + t.rounds);
        } else {
            timer.rest = is == CircleLive.BREAK;
            timer.big = LiveTimer.clock((now - from) / 1000);
            timer.line = Lang.tr(CircleRules.span(LiveTimer.minutesLeft(until, now))) + " " + Lang.tr("left");
        }
        timer.part = (now - from) / (float) Math.max(1, until - from);
        timer.setContentDescription(timer.big + ", " + timer.line);
        timer.invalidate();
    }

    // ------------------------------------------------------------------ rooms

    private void rooms() {
        List<Map<String, Object>> list = maps(data, "rooms");
        boolean first = true, planned = false;
        for (Map<String, Object> r : list) if (CircleClient.yes(r, "open")) {
            if (first) over("Open now", 4);
            first = false;
            room(r, true);
        }
        for (Map<String, Object> r : list) if (!CircleClient.yes(r, "open")) {
            if (!planned) over("Planned", 16);
            planned = true;
            room(r, false);
        }
        if (list.isEmpty()) CircleKit.empty(this, box, Glyph.TIMER, Looks.EXERCISE, "No room is open", "A room has rounds of study with breaks between them. Everyone in it studies and rests at the same time.", 8);
        box.addView(CircleKit.answer(this, list.isEmpty(), -1, "Open a room", v -> newRoom()), Ui.wide(this, 16));
        CircleKit.foot(this, box, "There is no talking and no chat in a room.");
    }

    private void over(String text, float top) {
        TextView t = Ui.label(this, text, 16, Ui.INK, true);
        t.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
        box.addView(t, Ui.wide(this, top));
    }

    private void room(final Map<String, Object> r, boolean now) {
        LinearLayout c = CircleKit.card(this, box, 10);
        final boolean in = CircleClient.str(r, "id").equals(CircleLive.room(this)), me = CircleClient.yes(r, "me");
        int here = CircleClient.num(r, "here"), going = CircleClient.num(r, "going"), came = CircleClient.num(r, "came");
        LinearLayout h = Kit.line(this);
        h.setGravity(Gravity.TOP);
        LinearLayout w = Kit.column(this);
        w.addView(CircleKit.own(this, CircleClient.str(r, "name"), now ? 22 : 18, Ui.INK, false), plain());
        w.addView(CircleKit.quiet(this, now ? Lang.tr(here == 0 ? "Nobody yet" : here == 1 ? "1 person is in it" : here + " people are in it") : when(r)), Ui.wide(this, 2));
        h.addView(w, Kit.grow());
        h.addView(CircleKit.small(this, in ? "My timer" : now ? "Join" : me ? "I cannot come" : "I am coming", now, v -> {
            if (in) go("timer");
            else enter(r, this::later);
        }), Kit.start(this, -2, -2, 12));
        c.addView(h, plain());
        long at = System.currentTimeMillis();
        LiveTimer t = timer(r, readAt);
        if (now) {
            c.addView(new CircleDraw.Rounds(this, t, at), Ui.wide(this, 12));
            LinearLayout l = Kit.line(this);
            l.addView(CircleKit.quiet(this, Lang.tr("Round " + t.round(at) + " of " + t.rounds) + ", " + Lang.tr(t.study + " minutes")), Kit.grow());
            int left = LiveTimer.minutesLeft(t.next(at), at);
            boolean rest = t.phase(at) == LiveTimer.BREAK;
            l.addView(CircleKit.quiet(this, Lang.tr(rest ? "Study in " + left + " min" : t.round(at) == t.rounds ? "Ends in " + left + " min" : "Break in " + left + " min")));
            c.addView(l, Ui.wide(this, 6));
        }
        LinearLayout f = Kit.line(this);
        List<CircleClient.Person> faces = new ArrayList<>();
        for (Map<String, Object> m : CircleClient.maps(r, "names")) {
            CircleClient.Person p = CircleClient.person(m);
            CircleClient.Person known = open == null ? null : open.find(p.id);
            faces.add(known == null ? p : known);
        }
        if (!faces.isEmpty()) f.addView(new CircleDraw.Faces(this, faces, 32));
        int n = now ? here : going > 0 ? going : came;
        String say = now ? n > faces.size() ? Lang.tr("and " + (n - faces.size()) + " more") : "" : going > 0 ? people(going) : came > 0 ? Lang.tr(came == 1 ? "1 person came last time" : came + " people came last time") : Lang.tr("Nobody yet");
        f.addView(CircleKit.own(this, say, 14, Ui.MUTED, false), CircleKit.after(this, faces.isEmpty() ? 0 : 8));
        if (CircleClient.yes(r, "mine") || open != null && open.boss) f.addView(Kit.link(this, "Close", v -> CircleKit.sure(this, "Close this room?", "It goes away for everyone.", "Close it", () -> change(() -> {
            CircleLive.remind(this, id, CircleClient.str(r, "id"), "", 0);
            later();
        }, "roomoff", "room", CircleClient.str(r, "id")))));
        f.setMinimumHeight(Ui.dp(this, 48));
        c.addView(f, Ui.wide(this, 6));
        c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), Ui.dp(this, 8));
    }

    static String rounds(LiveTimer t) {
        String each = t.rest == 0 || t.rounds == 1 ? Lang.tr(t.study + " min study") : Lang.tr(t.study + " min study") + ", " + Lang.tr(t.rest + " min break");
        return each + ", " + Lang.tr(t.rounds == 1 ? "1 round" : t.rounds + " rounds");
    }

    /** Name, time and length of a room in one sheet. */
    private void newRoom() {
        final int[][] kinds = {{50, 10, 2}, {50, 10, 4}, {25, 5, 4}, {90, 15, 2}, {45, 0, 1}};
        final int[] at = {0, 0, 0};   // when, how long, and in how many minutes it begins
        LinearLayout in = CircleKit.sheet(this);
        final EditText name = CircleKit.field(this, "Name of the room", Lang.tr("Silent hall"), 40, false);
        in.addView(name, Ui.wide(this, 4));
        final LinearLayout more = Kit.column(this);
        in.addView(more, Ui.wide(this, 8));
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            more.removeAllViews();
            more.addView(CircleKit.head(this, "When?", null), Ui.wide(this, 8));
            String[] w = {"Now", "Once", "Every day", "Every week on this day"};
            more.addView(CircleKit.wrapped(this, w, i -> i == at[0], i -> {
                if (i == 0) {
                    at[0] = 0;
                    draw[0].run();
                } else pickTime(start -> {
                    at[0] = i;
                    at[2] = start;
                    draw[0].run();
                });
            }), Ui.wide(this, 6));
            if (at[0] > 0) more.addView(CircleKit.quiet(this, Lang.tr("Begins at") + " " + CircleLive.clock(this, System.currentTimeMillis() + at[2] * 60000L)), Ui.wide(this, 6));
            more.addView(CircleKit.head(this, "How long?", null), Ui.wide(this, 16));
            LinearLayout l = Kit.column(this);
            for (int i = 0; i < kinds.length; i++) {
                final int k = i;
                LiveTimer t = new LiveTimer(0, kinds[i][0], kinds[i][1], kinds[i][2]);
                Kit.Dot dot = new Kit.Dot(this);
                dot.set(i == at[1]);
                CircleKit.tap(this, l, dot, Lang.tr(CircleRules.span((int) ((t.end() - t.start) / 60000))), rounds(t), null, () -> {
                    at[1] = k;
                    draw[0].run();
                }).setSelected(i == at[1]);
            }
            more.addView(l, plain());
        };
        draw[0].run();
        TextView wrong = CircleKit.wrong(this, in);
        CircleKit.stay(new DBuilder(this).setTitle("Open a room").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Open the room", null).show(), wrong, () -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) return "Type a name for the room.";
            make(n, at[0] == 2 ? 1 : at[0] == 3 ? 7 : 0, at[0] == 0 ? 0 : at[2], kinds[at[1]]);
            return null;
        });
    }

    /** The next time the clock shows what was picked, in minutes from now. */
    private void pickTime(java.util.function.IntConsumer then) {
        java.time.ZonedDateTime n = java.time.ZonedDateTime.now(Store.zone());
        new android.app.TimePickerDialog(this, (tp, h, m) -> {
            java.time.ZonedDateTime t = n.withHour(h).withMinute(m).withSecond(0).withNano(0);
            if (!t.isAfter(n)) t = t.plusDays(1);
            then.accept(LiveTimer.minutesLeft(t.toInstant().toEpochMilli(), System.currentTimeMillis()));
        }, n.plusHours(1).getHour(), 0, android.text.format.DateFormat.is24HourFormat(this)).show();
    }

    private void make(String name, int every, int startIn, int[] k) {
        askNotifications();
        ask(r -> {
            CircleLive.remind(this, id, r.str("room"), name, startIn > 0 ? System.currentTimeMillis() + startIn * 60000L : 0);
            if (page.equals("rooms")) later();
            else {
                say("The room is planned. Everyone in the group sees it.");
                finish();
            }
        }, "room", "name", name, "every", every, "startIn", startIn, "study", k[0], "rest", k[1], "rounds", k[2]);
    }

    // ------------------------------------------------------------------ a common time

    private String day(int from) {
        return java.time.LocalDate.parse(CircleStore.today(this)).plusDays(from).toString();
    }

    private void common() {
        if (!data.yes("share")) {
            CircleKit.empty(this, box, Glyph.CALENDAR, Looks.OWN, "See when the others study", "The app compares your hours and finds the best time together. Only the hours are shared, never what a slot is called. You see the hours of others when you share yours.", 8);
            box.addView(CircleKit.answer(this, true, -1, "Share my study hours", v -> change(() -> read(this::later), "share", "score", open.data.yes("shareScore"), "hours", open.data.yes("shareHours"), "paused", open.data.yes("paused"), "plan", true)), Ui.wide(this, 16));
            return;
        }
        String[] days = new String[7];
        for (int i = 0; i < 7; i++) days[i] = i == 0 ? "Today" : i == 1 ? "Tomorrow" : CircleKit.date(day(i), "EEEE");
        box.addView(CircleKit.pills(this, days, pick, at -> {
            pick = at;
            later();
        }), Ui.wide(this, 8));
        List<Map<String, Object>> people = new ArrayList<>();
        for (Map<String, Object> m : maps(data, "people")) if (CircleClient.yes(m, "me")) people.add(0, m);
        else people.add(m);
        List<String> names = new ArrayList<>();
        List<int[][]> spans = new ArrayList<>();
        int from = 360, to = 1380;
        for (Map<String, Object> m : people) {
            names.add(CircleKit.name(CircleClient.person(m)));
            int[][] s = CircleRules.parse(CircleClient.str(m, "spans"));
            spans.add(s);
            for (int[] x : s) {
                from = Math.min(from, x[0]);
                to = Math.max(to, x[1]);
            }
        }
        java.time.ZonedDateTime n = java.time.ZonedDateTime.now(Store.zone());
        List<CircleRules.Window> best = CircleRules.best(spans, 30, pick == 0 ? n.getHour() * 60 + n.getMinute() : 0, 3);
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.head(this, "When each of you studies", null), plain());
        String[] marks = new String[(to - 360) / 180 + 1];
        for (int i = 0; i < marks.length; i++) {
            int h = (6 + i * 3) % 24;
            marks[i] = String.valueOf(android.text.format.DateFormat.is24HourFormat(this) ? h : h % 12 == 0 ? 12 : h % 12);
        }
        int show = Math.min(20, names.size());
        CircleDraw.Hours v = new CircleDraw.Hours(this, names.subList(0, show), spans.subList(0, show), 0, from, to, best.isEmpty() ? null : best.get(0), marks);
        v.setContentDescription(Lang.tr("When each of you studies"));
        c.addView(v, Ui.wide(this, 8));
        int of = data.num("of");
        if (names.size() < of) c.addView(Ui.label(this, names.size() + " of " + of + " share their hours", 13, Ui.MUTED, false), Ui.wide(this, 8));
        LinearLayout b = CircleKit.card(this, box, 16);
        b.addView(CircleKit.head(this, "Best times", null), plain());
        LinearLayout l = Kit.column(this);
        b.addView(l, plain());
        boolean main = true;
        for (CircleRules.Window w : best) {
            StringBuilder with = new StringBuilder();
            for (int i : w.who) with.append(with.length() == 0 ? "" : ", ").append(names.get(i));
            String sub = Lang.tr(w.who.size() + " of " + names.size() + " study then") + (w.who.size() <= 4 ? ": " + with : "");
            LinearLayout r = CircleKit.item(this, l, null, CircleKit.clock(this, w.from) + " \u2013 " + CircleKit.clock(this, w.to), sub, CircleKit.small(this, "Plan it", main, x -> plan(w)));
            if (main) ((TextView) ((LinearLayout) r.getChildAt(0)).getChildAt(0)).setTextSize(20);
            main = false;
        }
        if (best.isEmpty()) b.addView(Ui.label(this, "No time on this day suits two of you. Try another day.", 14, Ui.MUTED, false), Ui.wide(this, 8));
        CircleKit.foot(this, box, "Only the hours are shown here, never what a slot is called. Each person can switch this off.");
    }

    /** A room at this time, with as many rounds as fit in it. */
    private void plan(CircleRules.Window w) {
        java.time.ZonedDateTime at = java.time.LocalDate.parse(day(pick)).atStartOfDay(Store.zone()).plusMinutes(w.from);
        int in = LiveTimer.minutesLeft(at.toInstant().toEpochMilli(), System.currentTimeMillis()), long_ = w.to - w.from;
        int[] k = long_ >= 110 ? new int[]{50, 10, Math.min(8, (long_ + 10) / 60)} : long_ >= 55 ? new int[]{25, 5, Math.max(1, (long_ + 5) / 30)} : new int[]{Math.max(5, long_), 0, 1};
        CircleKit.sure(this, "Plan a room?", Lang.tr("Everyone in the group sees it and can say that they are coming.") + "\n\n" + CircleKit.clock(this, w.from) + ", " + rounds(new LiveTimer(0, k[0], k[1], k[2])), "Plan it", () -> make(Lang.tr("Study together"), 0, in, k));
    }

    // ------------------------------------------------------------------ one person

    private void person() {
        final CircleClient.Person p = CircleClient.person(CircleClient.maps(java.util.Collections.singletonMap("p", java.util.Collections.singletonList(data.data.get("person"))), "p").get(0));
        long gone = (System.currentTimeMillis() - readAt) / 1000;
        frame.title.setText(p.name);
        String team = open == null ? "" : open.teamName(p.team);
        boolean mentor = data.yes("mentorMe") && !p.mentor;
        under(mentor ? Lang.tr(data.yes("sharesSlots") ? "Shares the kept slots with you" : "Does not share the kept slots") + (team.isEmpty() ? "" : ", " + team) : p.mentor ? Lang.tr("Mentor") : team);
        LinearLayout h = Kit.line(this);
        h.setPadding(Ui.dp(this, 8), 0, 0, 0);
        h.addView(new CircleDraw.Face(this, p, mentor ? 52 : 68));
        LinearLayout w = Kit.column(this);
        boolean on = "study".equals(p.live), rest = "break".equals(p.live);
        w.addView(CircleKit.own(this, on ? Lang.tr("Studying for") + " " + Lang.tr(CircleRules.span((p.secs + gone) / 60)) : Lang.tr(rest ? "On a break" : p.today > 0 ? "Not studying now" : "Has not studied yet today"), 18, on ? Ui.TEAL_DARK : Ui.INK, true), plain());
        String room = "";
        if (!p.room.isEmpty() && open != null) for (Map<String, Object> r : maps(open.data, "rooms")) if (CircleClient.str(r, "id").equals(p.room)) room = CircleClient.str(r, "name");
        w.addView(CircleKit.own(this, !room.isEmpty() ? Lang.tr("In the room") + " " + room : p.today > 0 ? Lang.tr(CircleRules.span(p.today)) + " " + Lang.tr("today") : "", 14, Ui.MUTED, false), Ui.wide(this, 2));
        h.addView(w, CircleKit.after(this, 12));
        if (!p.room.isEmpty()) h.addView(CircleKit.small(this, "Join", v -> go("rooms")));
        box.addView(h, Ui.wide(this, 4));
        if (!p.tag.isEmpty()) {
            TextView t = CircleKit.quiet(this, Lang.tr("Member ID") + ": " + CircleClient.spaced(p.tag));
            t.setPaddingRelative(Ui.dp(this, 16), 0, 0, 0);
            t.setTextIsSelectable(true);
            box.addView(t, Ui.wide(this, 6));
        }

        if (mentor) student(p);
        else {
            cheer(p);
            chart(p);
        }
        LinearLayout f = CircleKit.card(this, box, 16);
        LinearLayout r = Kit.line(this);
        int first = data.num("first");
        fact(r, p.study >= 0 ? Lang.tr(CircleRules.hours(p.study) + "h") : "\u2013", "of study");
        fact(r, p.run > 0 ? String.valueOf(p.run) : "\u2013", "days in a row");
        fact(r, first >= 0 ? CircleKit.clock(this, first).replaceAll("[^0-9:]", "") : "\u2013", "usual start");
        f.addView(r, plain());
        if (mentor || p.mentor || open == null || open.mentor) {
            control();
            return;
        }
        boolean duel = p.study >= 0 && open.data.yes("shareHours");
        if (duel) box.addView(CircleKit.answer(this, true, -1, Lang.tr("Challenge") + " " + p.name, v -> CircleKit.sure(this, "Who studies more hours this week?", "Both see the hours of the other. It begins when the other accepts, and ends on Sunday.", "Ask", () -> change(() -> say("Sent. It begins when the other accepts."), "challenge", "kind", "duel", "person", p.id))), Ui.wide(this, 16));
        box.addView(CircleKit.answer(this, false, -1, "Ask to study together", v -> word(p, "together", "It is asked. Open a room so that you can meet.")), Ui.wide(this, 8));
        control();
    }

    private void fact(LinearLayout into, String v, String t) {
        LinearLayout c = Kit.column(this);
        TextView n = Ui.display(this, v, 24, Ui.INK);
        CircleKit.asTyped(n);
        c.addView(n, plain());
        c.addView(Ui.label(this, t, 13, Ui.MUTED, false), plain());
        into.addView(c, Kit.grow());
    }

    private void word(CircleClient.Person p, String kind, String then) {
        ask(r -> {
            say(then);
            load();
        }, "word", "person", p.id, "kind", kind);
    }

    private void cheer(final CircleClient.Person p) {
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.head(this, "Send a cheer", null), plain());
        final String[] kinds = {"well", "keep", "good", "rest"};
        final List<String> sent = CircleClient.texts(data.data, "sent");
        String[] names = new String[kinds.length];
        for (int i = 0; i < names.length; i++) names[i] = CircleRules.said(kinds[i]);
        c.addView(CircleKit.wrapped(this, names, i -> sent.contains(kinds[i]), i -> {
            if (sent.contains(kinds[i])) say("Already sent today");
            else word(p, kinds[i], "Sent");
        }), Ui.wide(this, 10));
        c.addView(CircleKit.quiet(this, Lang.tr("It is seen after the slot, so it never interrupts study.")), Ui.wide(this, 10));
    }

    private void chart(CircleClient.Person p) {
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.head(this, "This week", CircleKit.own(this, p.score >= 0 ? Lang.tr(p.score + " on average") : "", 14, Ui.INK, false)), plain());
        if (!p.shares) {
            c.addView(Ui.label(this, "Does not share the score", 14, Ui.MUTED, false), Ui.wide(this, 6));
            return;
        }
        c.addView(new CircleDraw.Columns(this, p.week, 100, -1, 0, CircleKit.days(), 130), Ui.wide(this, 8));
        if (p.plan >= 0 || p.focus >= 0) c.addView(CircleKit.quiet(this, (p.plan >= 0 ? Lang.tr("Plan " + p.plan + "%") : "") + (p.plan >= 0 && p.focus >= 0 ? ", " : "") + (p.focus >= 0 ? Lang.tr("Focus " + p.focus + "%") : "")), Ui.wide(this, 8));
    }

    /** What a mentor sees of one student. */
    private void student(final CircleClient.Person p) {
        LinearLayout c = CircleKit.card(this, box, 16);
        List<Integer> v = new ArrayList<>();
        for (int s : p.week) if (s >= 0) v.add(s);
        int d = v.size() < 2 ? 0 : v.get(v.size() - 1) - v.get(0);
        TextView say = d == 0 ? null : CircleKit.own(this, Lang.tr(d < 0 ? "Down " + -d + " points" : "Up " + d + " points"), 15, d < 0 ? Ui.AMBER : Ui.TEAL_DARK, true);
        c.addView(CircleKit.head(this, "This week", say), plain());
        if (p.shares) c.addView(new CircleDraw.Columns(this, p.week, 100, -1, 60, CircleKit.days(), 130), Ui.wide(this, 8));
        else c.addView(Ui.label(this, "Does not share the score", 14, Ui.MUTED, false), Ui.wide(this, 6));

        String slots = data.str("slots");
        if (!slots.isEmpty()) {
            LinearLayout s = CircleKit.card(this, box, 16);
            String[] parts = slots.split(",");
            int kept = 0;
            List<View> cells = new ArrayList<>();
            for (String x : parts) {
                int at = Integer.parseInt(x.substring(0, x.indexOf(':'))), k = x.charAt(x.length() - 1) - '0';
                if (k == 1) kept++;
                LinearLayout one = Kit.column(this);
                one.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
                one.addView(new CircleDraw.Cells(this, java.util.Collections.singletonList(k == 1 ? "kept" : k == 0 ? "missed" : "none"), 1), Ui.wide(this, 0));
                TextView t = CircleKit.quiet(this, CircleKit.clock(this, at).replaceAll("[^0-9:]", ""));
                t.setTextSize(12);
                t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                one.addView(t, plain());
                one.setContentDescription(CircleKit.clock(this, at) + ", " + Lang.tr(k == 1 ? "Done" : k == 0 ? "Missed" : "Ahead"));
                cells.add(one);
            }
            s.addView(CircleKit.head(this, "Today\u2019s study slots", CircleKit.own(this, Lang.tr(kept + " of " + parts.length + " kept"), 14, Ui.INK, false)), plain());
            CircleKit.grid(this, s, cells, 6, 8);
        }
        LinearLayout n = CircleKit.card(this, box, 16);
        n.addView(CircleKit.own(this, Lang.tr("Note to") + " " + p.name, 16, Ui.INK, true), plain());
        final EditText e = CircleKit.lines(this, "What helps now?", 300, 3);
        n.addView(e, Ui.wide(this, 10));
        box.addView(CircleKit.answer(this, true, -1, "Send the note", x -> ask(r -> {
            say("Sent. They see it when they open the app, or within about an hour.");
            load();
        }, "word", "person", p.id, "kind", "note", "text", e.getText().toString())), Ui.wide(this, 16));
        final List<String> sent = CircleClient.texts(data.data, "sent");
        box.addView(CircleKit.answer(this, false, -1, "Suggest a lighter day", x -> {
            if (sent.contains("lighter")) say("Already sent today");
            else CircleKit.sure(this, "Suggest a lighter day?", "The app suggests tomorrow with fewer study slots. Only the student decides whether to use it.", "Suggest it", () -> word(p, "lighter", "Sent"));
        }), Ui.wide(this, 8));
        if (!sent.contains("nudge")) box.addView(Kit.link(this, "Nudge", x -> word(p, "nudge", "Sent")), Ui.wide(this, 4));
    }

    private void about() {
        final CircleClient.Person p = open == null ? null : open.find(who);
        if (p != null) personMenu(p, this::looked);
    }

    /** After a change: the group is read again; the page closes when the person is not in it any more. */
    private void looked() {
        read(() -> {
            if (open.find(who) == null) finish();
            else load();
        });
    }

    /** For the owner: what can be changed about this person, in plain sight at the foot of the page. */
    private void control() {
        final CircleClient.Person p = open == null || !open.owner ? null : open.find(who);
        if (p == null || p.me) return;
        CircleKit.section(this, box, "Manage this person", null, 24);
        LinearLayout l = CircleKit.list(this, box, 8);
        CircleKit.tap(this, l, Glyph.STAR, Looks.OWN, p.mentor ? "Not a mentor any more" : "Make a mentor", p.mentor ? "Joins the ranking like everyone else" : "Guides the others and is in no ranking", () -> change(this::looked, "mentorset", "person", p.id, "on", !p.mentor));
        CircleKit.tap(this, l, Glyph.CROWN, Looks.AFFAIRS, "Make the owner", "You hand the group over and stay in it", () -> makeOwner(p, this::looked));
        CircleKit.danger(this, l, Glyph.TRASH, "Remove from the group", null, () -> removePerson(p, this::looked));
    }

    static void report(CircleScreen a, CircleClient.Person p) {
        final String[] why = {"name", "rude", "fake", "other"};
        new DBuilder(a).setTitle("What is wrong?")
                .setItems(new String[]{"The name is not acceptable", "Rude or unkind", "Pretends to be someone else", "Something else"},
                        (d, w) -> a.change(() -> a.say("Thank you. Your report was sent."), "report", "person", p == null ? null : p.id, "why", why[w]))
                .setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ the week that is over

    private void result() {
        String span = CircleKit.date(data.str("from"), "d MMM") + " \u2013 " + CircleKit.date(data.str("to"), "d MMM");
        if (!data.yes("any")) {
            CircleKit.empty(this, box, Glyph.CHART, Looks.STUDY, "Nothing to show yet", "The result of a week is here from Monday on.", 16);
            return;
        }
        int rank = data.num("rank"), of = data.num("of"), total = CircleRules.hours(data.num("total")), goal = data.num("goal") / 60, study = data.num("study");
        int score = data.num("score");
        String big = rank > 0 ? Lang.tr(CircleRules.nth(rank)) : Lang.tr(total + "h");
        String line = rank > 0 ? Lang.tr("Score") + " " + score + (study >= 0 ? ", " + Lang.tr(CircleRules.hours(study) + "h of study") : "") : Lang.tr("everyone together");
        CircleDraw.Whole ring = new CircleDraw.Whole(this, of, big, line);
        ring.setContentDescription(big + ", " + line);
        box.addView(ring, Ui.wide(this, 8));
        String head = goal <= 0 ? Lang.tr("Together you studied " + total + " hours") : Lang.tr(total >= goal ? "Together you reached " + total + " of " + goal + " hours" : "Together: " + total + " of " + goal + " hours");
        TextView t = Ui.display(this, head, 24, Ui.INK);
        CircleKit.asTyped(t);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        box.addView(t, Ui.wide(this, 20));
        TextView s = CircleKit.own(this, (open == null ? "" : open.data.str("name") + ", ") + span, 14, Ui.MUTED, false);
        s.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        box.addView(s, Ui.wide(this, 4));
        LinearLayout l = Kit.column(this);
        final StringBuilder tell = new StringBuilder(head).append('\n').append((open == null ? "" : open.data.str("name") + ", ") + span);
        award(l, tell, "up", "Most improved");
        award(l, tell, "run", "Longest run");
        award(l, tell, "first", "Earliest start");
        if (l.getChildCount() > 0) {
            LinearLayout c = CircleKit.card(this, box, 24);
            c.setPadding(c.getPaddingLeft(), Ui.dp(this, 6), c.getPaddingRight(), Ui.dp(this, 6));
            c.addView(l, plain());
        }
        if (rank > 0) tell.append('\n').append(Lang.tr("My place")).append(": ").append(big).append(' ').append(Lang.tr("of " + of));
        box.addView(CircleKit.answer(this, true, -1, "Share the result", v -> {
            try {
                startActivity(android.content.Intent.createChooser(new android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, tell.toString()), Lang.tr("Share")));
            } catch (RuntimeException e) {
                CrashLog.note(this, "circle result", e);
            }
        }), Ui.wide(this, 16));
        if (data.yes("boss") && total > 0) {
            final int next = Math.max(5, Math.round(Math.max(total, goal) * 1.05f / 5f) * 5);
            box.addView(CircleKit.answer(this, false, -1, "Set the next goal: " + next + " hours", v -> change(this::finish, "goal", "hours", next)), Ui.wide(this, 8));
        }
    }

    private void award(LinearLayout into, StringBuilder tell, String key, String title) {
        Object o = data.data.get(key);
        if (!(o instanceof Map)) return;
        @SuppressWarnings("unchecked") Map<String, Object> m = (Map<String, Object>) o;
        CircleClient.Person p = CircleClient.person(m);
        int v = CircleClient.num(m, "v");
        String who = p.me ? Lang.tr("You") : p.name, how = key.equals("up") ? Lang.tr("up " + v) : key.equals("run") ? Lang.tr(v + " days in a row") : Lang.tr("on most days at") + " " + CircleKit.clock(this, v);
        CircleKit.item(this, into, CircleKit.face(this, p, 40), Lang.tr(title), who + ", " + how, null);
        tell.append('\n').append(Lang.tr(title)).append(": ").append(who).append(", ").append(how);
    }

    // ------------------------------------------------------------------ a task

    private final Set<String> chosen = new HashSet<>();
    private int dueIn, group;
    private String dueDay = "";

    private void task() {
        LinearLayout a = CircleKit.card(this, box, 8);
        a.addView(CircleKit.head(this, "What should they do?", null), plain());
        final EditText e = CircleKit.field(this, "Write 2 answers\u2026", "", 120, false);
        e.setTextSize(16);
        a.addView(e, Ui.wide(this, 10));
        final LinearLayout b = CircleKit.card(this, box, 16);
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.head(this, "How they see it", null), plain());
        final LinearLayout row = Kit.line(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        row.setBackground(Ui.box(this, CircleDraw.pale(), 0, 14));
        View tick = new View(this);
        tick.setBackground(Ui.box(this, 0x00FFFFFF, Ui.MUTED, 6));
        row.addView(tick, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        LinearLayout w = Kit.column(this);
        final TextView say = CircleKit.own(this, "", 15, Ui.INK, false), when = CircleKit.quiet(this, "");
        w.addView(say, plain());
        w.addView(when, plain());
        row.addView(w, CircleKit.after(this, 12));
        c.addView(row, Ui.wide(this, 10));
        c.addView(Ui.label(this, "It lands in the to-do list of their next study slot. When they tick it there, you see it.", 13, Ui.MUTED, false), Ui.wide(this, 10));
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            say.setText(e.getText().length() == 0 ? e.getHint() : e.getText());
            when.setText((open.me == null ? "" : open.me.name + ", ") + CircleKit.due(this, due()));
            b.removeAllViews();
            b.addView(CircleKit.head(this, "Due", null), plain());
            String[] days = {"Tonight", "Tomorrow", "Sunday", dueIn == 3 && !dueDay.isEmpty() ? CircleKit.date(dueDay, "d MMM") : "Choose a day"};
            b.addView(CircleKit.wrapped(this, days, i -> i == dueIn, i -> {
                if (i < 3) {
                    dueIn = i;
                    draw[0].run();
                    return;
                }
                java.time.LocalDate n = java.time.LocalDate.parse(CircleStore.today(this));
                android.app.DatePickerDialog d = new android.app.DatePickerDialog(this, (p, y, m, x) -> {
                    dueIn = 3;
                    dueDay = java.time.LocalDate.of(y, m + 1, x).toString();
                    draw[0].run();
                }, n.getYear(), n.getMonthValue() - 1, n.getDayOfMonth());
                d.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
                d.show();
            }), Ui.wide(this, 8));
            b.addView(CircleKit.head(this, "For", null), Ui.wide(this, 16));
            String[] to = {"All " + open.people.size(), "Only those behind", group == 2 ? chosen.size() + " people" : "Choose people"};
            b.addView(CircleKit.wrapped(this, to, i -> i == group, i -> {
                if (i == 2) choose(draw[0]);
                else {
                    group = i;
                    draw[0].run();
                }
            }), Ui.wide(this, 8));
        };
        e.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {
            }

            @Override
            public void onTextChanged(CharSequence s, int x, int y, int z) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                say.setText(s.length() == 0 ? e.getHint() : s);
            }
        });
        draw[0].run();
        box.addView(CircleKit.answer(this, true, -1, "Give the task", v -> {
            if (e.getText().toString().trim().isEmpty()) {
                say("Write the task first.");
                return;
            }
            ask(r -> {
                say("The task is given");
                finish();
            }, "task", "text", e.getText().toString().trim(), "due", due(), "group", group == 0 ? "all" : group == 1 ? "behind" : "people", "people", new ArrayList<>(chosen));
        }), Ui.wide(this, 16));
    }

    private String due() {
        java.time.LocalDate n = java.time.LocalDate.parse(CircleStore.today(this));
        return dueIn == 0 ? n.toString() : dueIn == 1 ? n.plusDays(1).toString() : dueIn == 2 ? n.with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY)).toString() : dueDay.isEmpty() ? n.toString() : dueDay;
    }

    private void choose(Runnable then) {
        final List<CircleClient.Person> list = new ArrayList<>(open.people);
        list.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        LinearLayout in = CircleKit.sheet(this);
        for (CircleClient.Person p : list) {
            android.widget.CheckBox x = new android.widget.CheckBox(this);
            x.setText(p.name);
            Lang.keep(x);
            x.setTextSize(16);
            x.setTextColor(Ui.INK);
            x.setTypeface(Ui.words(false));
            x.setMinHeight(Ui.dp(this, 48));
            x.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.TEAL_DARK));
            x.setChecked(chosen.contains(p.id));
            x.setOnCheckedChangeListener((v, on) -> {
                if (on) chosen.add(p.id);
                else chosen.remove(p.id);
            });
            in.addView(x, plain());
        }
        new DBuilder(this).setTitle("Who gets it?").setView(in).setPositiveButton("Done", (d, w) -> {
            group = chosen.isEmpty() ? 0 : 2;
            then.run();
        }).show();
    }

    // ------------------------------------------------------------------ notices and votes

    private static String ago(int secs) {
        if (secs < 3600) return Lang.tr(Math.max(1, secs / 60) + " min ago");
        if (secs < 86400) return Lang.tr(secs / 3600 + "h ago");
        return Lang.tr(secs / 86400 == 1 ? "yesterday" : secs / 86400 + " days ago");
    }

    private void notices() {
        final boolean boss = data.yes("boss");
        List<Map<String, Object>> list = maps(data, "notices");
        int of = data.num("of");
        if (boss) box.addView(CircleKit.answer(this, true, -1, "Write a notice", v -> write()), Ui.wide(this, 8));
        if (list.isEmpty()) CircleKit.empty(this, box, Glyph.BELL, Looks.MEAL, "No notices yet", "A mentor can tell everyone something here, or ask for a vote.", 16);
        for (final Map<String, Object> n : list) {
            final String nid = CircleClient.str(n, "id");
            LinearLayout c = CircleKit.card(this, box, 16);
            if (CircleClient.yes(n, "pinned")) {
                LinearLayout p = Kit.line(this);
                p.addView(new Glyph(this, Glyph.PIN, Ui.TEAL_DARK), new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
                p.addView(Ui.label(this, "Stays on top", 13, Ui.TEAL_DARK, true), CircleKit.after(this, 8));
                c.addView(p, plain());
            }
            boolean vote = n.get("options") instanceof List;
            c.addView(CircleKit.own(this, CircleClient.str(n, "title"), vote ? 16 : 18, Ui.INK, vote), Ui.wide(this, CircleClient.yes(n, "pinned") ? 8 : 0));
            String body = CircleClient.str(n, "body");
            if (!body.isEmpty()) c.addView(CircleKit.own(this, body, 15, Ui.MUTED, false), Ui.wide(this, 6));
            if (vote) vote(c, n);
            LinearLayout f = Kit.line(this);
            f.addView(CircleKit.face(this, CircleClient.str(n, "by"), CircleClient.str(n, "who"), 32));
            LinearLayout w = Kit.column(this);
            w.addView(CircleKit.quiet(this, CircleClient.str(n, "who") + ", " + ago(CircleClient.num(n, "ago"))), plain());
            w.addView(CircleKit.quiet(this, Lang.tr("Seen by " + CircleClient.num(n, "seen") + " of " + of)), plain());
            f.addView(w, CircleKit.after(this, 6));
            if (!CircleClient.yes(n, "read") && !vote) f.addView(CircleKit.small(this, "I have read it", v -> change(this::later, "read", "id", nid)), Kit.start(this, -2, -2, 8));
            if (CircleClient.yes(n, "mine") || open != null && open.owner) f.addView(Kit.action(this, Glyph.MORE, "More", v -> new DBuilder(this).setItems(new String[]{CircleClient.yes(n, "pinned") ? "Do not keep on top" : "Keep on top", "Delete"}, (d, w1) -> {
                if (w1 == 0) ask(r -> later(), "noticeoff", "id", nid, "pinned", !CircleClient.yes(n, "pinned"));
                else CircleKit.sure(this, "Delete this notice?", "It goes away for everyone.", "Delete", () -> ask(r -> later(), "noticeoff", "id", nid));
            }).setNegativeButton("Cancel", null).show()));
            c.addView(f, Ui.wide(this, 12));
        }
        CircleKit.foot(this, box, "Only mentors and the owner write here, so your phone is never full of messages.");
    }

    private void vote(LinearLayout c, final Map<String, Object> n) {
        final String nid = CircleClient.str(n, "id");
        final boolean closed = CircleClient.yes(n, "closed");
        List<Map<String, Object>> o = CircleClient.maps(n, "options");
        int all = 0, mine = CircleClient.num(n, "pick");
        for (Map<String, Object> m : o) all += CircleClient.num(m, "n");
        String until = CircleClient.str(n, "closes");
        c.addView(CircleKit.quiet(this, (closed ? Lang.tr("The vote is closed") : Lang.tr("Open until") + " " + CircleKit.date(until, "EEEE, d MMM")) + ", " + Lang.tr(all == 1 ? "1 has voted" : all + " have voted")), Ui.wide(this, 2));
        for (int i = 0; i < o.size(); i++) {
            final int k = i;
            int v = CircleClient.num(o.get(i), "n");
            LinearLayout r = Kit.column(this);
            r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            LinearLayout h = Kit.line(this);
            h.addView(CircleKit.own(this, CircleClient.str(o.get(i), "text") + (i == mine ? ", " + Lang.tr("your vote") : ""), 14, Ui.INK, i == mine), Kit.grow());
            h.addView(CircleKit.own(this, String.valueOf(v), 14, Ui.INK, true));
            r.addView(h, plain());
            r.addView(new CircleDraw.Bar(this, all == 0 ? 0 : v / (float) all, i == mine ? CircleDraw.full() : CircleDraw.half(), CircleDraw.pale()), Ui.wide(this, 6));
            if (!closed) {
                r.setMinimumHeight(Ui.dp(this, 48));
                r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 10, Ui.RIPPLE));
                r.setOnClickListener(x -> ask(a -> later(), "read", "id", nid, "pick", k));
            }
            c.addView(r, Ui.wide(this, 4));
        }
    }

    /** What was typed stays until it is sent, also when the server could not be reached. */
    private String[] draft = {"", "", ""};

    private void write() {
        LinearLayout in = CircleKit.sheet(this);
        final EditText title = CircleKit.field(this, "In one line", "", 90, false), body = CircleKit.lines(this, "More about it, if needed", 600, 2), options = CircleKit.lines(this, "For a vote: one answer on each line", 250, 2);
        in.addView(title, Ui.wide(this, 4));
        in.addView(body, Ui.wide(this, 10));
        in.addView(options, Ui.wide(this, 10));
        final android.widget.Switch pin = Ui.toggle(this, "Keep on top", false, null);
        in.addView(pin, Ui.wide(this, 6));
        title.setText(draft[0]);
        body.setText(draft[1]);
        options.setText(draft[2]);
        TextView wrong = CircleKit.wrong(this, in);
        CircleKit.stay(new DBuilder(this).setTitle("Write a notice").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Send", null).show(), wrong, () -> {
            draft = new String[]{title.getText().toString().trim(), body.getText().toString().trim(), options.getText().toString().trim()};
            if (draft[0].isEmpty()) return "Write the first line.";
            List<String> o = new ArrayList<>();
            for (String s : draft[2].split("\n")) if (!s.trim().isEmpty()) o.add(s.trim());
            if (o.size() == 1) return "A vote needs two answers or more.";
            ask(r -> {
                draft = new String[]{"", "", ""};
                later();
            }, "notice", "title", draft[0], "body", draft[1], "options", o, "pinned", pin.isChecked());
            return null;
        });
        CircleKit.keyboard(title);
    }

    // ------------------------------------------------------------------ who can join

    private void join() {
        List<Map<String, Object>> asks = maps(data, "asks");
        if (!asks.isEmpty()) {
            LinearLayout c = CircleKit.card(this, box, 8);
            c.addView(CircleKit.head(this, asks.size() == 1 ? "1 person asks to join" : asks.size() + " people ask to join", null), plain());
            int n = 0;
            for (Map<String, Object> q : asks) {
                if (n++ >= (all ? 200 : 4)) break;
                final String pid = CircleClient.str(q, "id");
                LinearLayout l = Kit.column(this);
                String tag = CircleClient.spaced(CircleClient.str(q, "tag"));
                CircleKit.item(this, l, CircleKit.face(this, CircleClient.person(q), 40), CircleClient.str(q, "name"), (tag.isEmpty() ? "" : tag + ", ") + Lang.tr("Asked") + " " + ago(CircleClient.num(q, "ago")), null);
                TextView no = CircleKit.pill(this, "Decline", false, v -> change(this::later, "answer", "person", pid, "yes", false)), yes = CircleKit.pill(this, "Accept", true, v -> change(this::later, "answer", "person", pid, "yes", true));
                CircleKit.pair(this, l, no, yes, 2);
                c.addView(l, Ui.wide(this, 4));
            }
            if (asks.size() > 4 && !all) c.addView(Kit.link(this, "Show " + (asks.size() - 4) + " more", v -> {
                all = true;
                draw();
            }), plain());
        }
        LinearLayout c = CircleKit.card(this, box, asks.isEmpty() ? 8 : 16);
        c.addView(CircleKit.head(this, "Code", null), plain());
        final String code = open.data.str("code");
        String until = open.data.str("until");
        LinearLayout r = Kit.line(this);
        LinearLayout w = Kit.column(this);
        TextView t = Ui.display(this, code.length() == 8 ? code.substring(0, 4) + " " + code.substring(4) : code, 26, Ui.INK);
        t.setLetterSpacing(0.06f);
        t.setTextIsSelectable(true);
        CircleKit.asTyped(t);
        w.addView(t, plain());
        w.addView(CircleKit.quiet(this, until.isEmpty() ? Lang.tr("Works until you make a new one") : Lang.tr("Works until") + " " + CircleKit.date(until, "d MMMM")), Ui.wide(this, 2));
        r.addView(w, Kit.grow());
        if (open.owner) r.addView(CircleKit.small(this, "New code", v -> new DBuilder(this).setTitle("Make a new code?").setItems(new String[]{"It works for 7 days", "It works until I change it"}, (d, i) -> change(() -> read(this::later), "newcode", "days", i == 0 ? 7 : 0)).setNegativeButton("Cancel", null).show()));
        c.addView(r, Ui.wide(this, 6));
        c.addView(CircleKit.answer(this, true, Glyph.SHARE, "Share", v -> CircleActivity.send(this, code)), Ui.wide(this, 14));
        CircleKit.foot(this, box, "A new code stops the old one and its links. People you removed cannot come back with it.");
        if (open.owner) {
            CircleKit.section(this, box, "Rules", null, 24);
            LinearLayout l = CircleKit.list(this, box, 8);
            CircleKit.toggle(this, l, "Ask me first", "A mentor or you accept each new person", open.data.yes("ask"), on -> change(this::reread, this::draw, "rules", "ask", on));
            CircleKit.toggle(this, l, "Members may invite", "They see the code and can share it", open.data.yes("invite"), on -> change(this::reread, this::draw, "rules", "invite", on));
            CircleKit.item(this, l, null, Lang.tr("Size limit"), Lang.tr(open.people.size() + open.mentors.size() + " people now, mentors too"), CircleKit.small(this, String.valueOf(open.data.num("size")), v -> size()));
        }
    }

    private void size() {
        final int[] s = {10, 25, 50, 100, 150};
        String[] names = new String[s.length];
        for (int i = 0; i < s.length; i++) names[i] = Lang.tr(s[i] + " people");
        new DBuilder(this).setTitle("Size limit").setItems(names, (d, w) -> change(() -> read(this::later), "rules", "size", s[w], "pro", CircleKit.pro(this))).setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ my own settings here

    private void mine() {
        box.removeAllViews();
        String see = open.data.str("see");
        CircleKit.section(this, box, "Who sees me studying", null, 8);
        LinearLayout a = CircleKit.list(this, box, 8), l = Kit.column(this);
        a.addView(l, plain());
        CircleKit.choice(this, l, "My team and friends", "Best for a big group. Friends are the people you marked.", see.equals("team"), () -> see("team"));
        CircleKit.choice(this, l, "Everyone", "All members of this group", see.equals("all"), () -> see("all"));
        CircleKit.choice(this, l, "Nobody", "You still count as one who studies, without a name", see.equals("none"), () -> see("none"));
        if (!open.data.yes("shareLive")) a.addView(Ui.label(this, "Studying now is switched off for this group under What I share.", 13, Ui.AMBER, false), Ui.wide(this, 4));

        final int level = CircleAlerts.level(this, id);
        CircleKit.section(this, box, "Alerts", null, 24);
        LinearLayout m = CircleKit.list(this, box, 8);
        CircleKit.choice(this, m, "Important only", "Notices, tasks, notes and rooms I joined", level == CircleAlerts.IMPORTANT, () -> level(CircleAlerts.IMPORTANT));
        CircleKit.choice(this, m, "Everything", "Also cheers and challenges", level == CircleAlerts.ALL, () -> level(CircleAlerts.ALL));
        CircleKit.choice(this, m, "Nothing", "I look in the app myself", level == CircleAlerts.NONE, () -> level(CircleAlerts.NONE));

        CircleKit.section(this, box, "For all your groups", null, 24);
        LinearLayout c = CircleKit.list(this, box, 8);
        CircleKit.toggle(this, c, "One summary a day", "At 9 in the evening, for everything else", CircleAlerts.summary(this), on -> CircleAlerts.setSummary(this, on));
        CircleKit.toggle(this, c, "Others can wake me up", "Once in 3 hours, never while I study", !open.data.yes("quiet"), on -> change(() -> read(() -> {
        }), this::mine, "quiet", "on", !on));
        CircleKit.toggle(this, c, "Quiet while I study", "Everything waits until the slot ends", CircleAlerts.quiet(this), on -> CircleAlerts.setQuiet(this, on));
        box.addView(CircleKit.answer(this, false, -1, "What I share", v -> go("share")), Ui.wide(this, 16));
    }

    private void see(String s) {
        change(() -> read(this::mine), "see", "see", s);
    }

    private void level(int level) {
        CircleAlerts.setLevel(this, id, level);
        if (level != CircleAlerts.NONE) askNotifications();
        mine();
    }

    // ------------------------------------------------------------------ what I share

    private void share() {
        box.removeAllViews();
        final boolean score = open.data.yes("shareScore"), hours = open.data.yes("shareHours"), paused = open.data.yes("paused"), live = open.data.yes("shareLive"), plan = open.data.yes("sharePlan"), slots = open.data.yes("shareSlots");
        CircleKit.section(this, box, "With everyone here", null, 8);
        LinearLayout l = CircleKit.list(this, box, 8);
        CircleKit.toggle(this, l, "Daily score", "For mentors and for challenges, with plan and focus", score, on -> set("score", on));
        CircleKit.toggle(this, l, "Study time", "For the ranking, the attendance and our goal", hours, on -> set("hours", on));
        CircleKit.toggle(this, l, "Studying now", "Lights your lamp while you study, and shows when your day began", live, on -> {
            if (!on && CircleLive.now(this) != CircleLive.NONE && others() == 0) CircleLive.finish(this);
            set("live", on);
        });
        CircleKit.toggle(this, l, "When I study", "Only the hours, to find a common time, and when your day begins", plan, on -> set("plan", on));
        String name = open.mentors.size() == 1 ? open.mentors.get(0).name : "";
        CircleKit.section(this, box, name.isEmpty() ? Lang.tr("With the mentors only") : Lang.tr("Only with") + " " + name, null, 24);
        LinearLayout n = CircleKit.list(this, box, 8);
        CircleKit.toggle(this, n, "Which slots I kept", "The times of your study slots, so that a mentor can help", slots, on -> set("slots", on));
        if (live) {
            LinearLayout self = CircleKit.list(this, box, 12);
            CircleKit.toggle(this, self, "Start live study by itself", "When you tap Start now on a study slot, until the slot ends. For all your groups.", CircleLive.auto(this), on -> {
                CircleLive.setAuto(this, on);
                if (on) askNotifications();
            });
        }
        final List<String> names = StudyStore.load(this).names();
        if (hours && !names.isEmpty()) {
            CircleKit.section(this, box, "Which study time counts here?", null, 24);
            LinearLayout s = CircleKit.card(this, box, 8);
            s.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
            final List<String> chosen = new ArrayList<>(StudyCount.subjects(this, id));
            chosen.retainAll(names);
            LinearLayout chips = Kit.column(this);
            s.addView(chips, plain());
            HallActivity.subjects(this, chips, names, chosen);
            s.addView(CircleKit.quiet(this, Lang.tr("The others see one time, not the subjects.")), Ui.wide(this, 8));
            counted = () -> {
                if (chosen.equals(StudyCount.subjects(this, id))) return;
                StudyCount.choose(this, id, chosen);
                if (StudyStore.running(this)) StudyStore.tell(this);
                else CircleLive.count(this);
            };
        }
        box.addView(CircleKit.words(this, "Never shared", "What your slots are called, your notes, apps, messages, location, email or phone number."), Ui.wide(this, 16));
        box.addView(CircleKit.answer(this, false, -1, paused ? "Share again today" : "Pause sharing for today", v -> set("paused", !paused)), Ui.wide(this, 16));
    }

    /** Changes one thing. The rest is sent as it is now, also when two switches are moved one right after the other. */
    private void set(String key, boolean on) {
        open.data.data.put(key.equals("paused") ? "paused" : "share" + Character.toUpperCase(key.charAt(0)) + key.substring(1), on);
        final int turn = ++moved;
        List<Object> f = new ArrayList<>(java.util.Arrays.asList("score", open.data.yes("shareScore"), "hours", open.data.yes("shareHours"), "paused", open.data.yes("paused")));
        if (!key.equals("score") && !key.equals("hours") && !key.equals("paused")) f.addAll(java.util.Arrays.asList(key, on));
        Runnable again = () -> {
            if (turn == moved) read(this::share);
        };
        change(again, again, "share", f.toArray());
    }

    private int moved;
    /** Sends the subjects that were chosen, when the page is left. */
    private Runnable counted;

    /** How many other circles may see that I study. */
    private int others() {
        int n = 0;
        for (CircleClient.Circle c : CircleStore.circles(this)) if (c.shareLive && !c.id.equals(id)) n++;
        return n;
    }
}
