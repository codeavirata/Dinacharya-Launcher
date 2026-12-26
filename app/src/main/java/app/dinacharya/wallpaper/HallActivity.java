package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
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

/** What comes before a group: finding one, looking at it, making one; and the ranking of everyone who prepares for the same exam. */
public final class HallActivity extends LangActivity {
    static final String FIND = "find", LOOK = "look", CREATE = "create", EXAM = "exam";
    private static final String PAGE = "page", WHAT = "what";
    private static final int[] GOALS = {0, 240, 360, 480, 600};

    private String page = FIND, what = "", exam, typed = "", lang = "";
    private Kit.Frame f;
    private LinearLayout box, list;
    private TextView note;
    private boolean longGoal, free, busy;
    private int goal = 360, open, span;
    private boolean idle = true, guide, front;
    private String name = "";
    private List<String> subjects = new ArrayList<>();
    private CircleClient.Answer data;
    private int turn;

    static void open(Activity a, String page, String what) {
        a.startActivity(new Intent(a, HallActivity.class).putExtra(PAGE, page).putExtra(WHAT, what));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Intent i = getIntent();
        if (i != null && i.getStringExtra(PAGE) != null) page = i.getStringExtra(PAGE);
        if (i != null && i.getStringExtra(WHAT) != null) what = i.getStringExtra(WHAT);
        exam = prefs().getString("exam", "upsc");
        if (b != null) {
            exam = b.getString("exam", exam);
            typed = b.getString("typed", "");
            lang = b.getString("lang", "");
            name = b.getString("name", "");
            longGoal = b.getBoolean("long");
            free = b.getBoolean("free");
            idle = b.getBoolean("idle", true);
            guide = b.getBoolean("guide");
            goal = b.getInt("goal", 360);
            open = b.getInt("open");
            span = b.getInt("span");
            subjects = b.getStringArrayList("subjects");
            if (subjects == null) subjects = new ArrayList<>();
        }
        String title = page.equals(FIND) ? "Find a group" : page.equals(CREATE) ? "Create a group" : page.equals(EXAM) ? "Ranking by exam" : "";
        f = Kit.frame(this, title, this::finish);
        box = f.body;
        Insets.pad(f.root);
        setContentView(f.root);
        note = Ui.label(this, "", 15, Ui.MUTED, false);
        note.setPaddingRelative(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if (android.os.Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::finish);
        if (!CircleStore.signedIn(this)) {
            Lang.toast(this, "Sign in first. Then you can join.", android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        switch (page) {
            case CREATE: create(); break;
            case EXAM: loadExam(); break;
            case LOOK: peek(); break;
            default: find();
        }
    }

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("circle", Context.MODE_PRIVATE);
    }

    @Override
    protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putString("exam", exam);
        o.putString("typed", typed);
        o.putString("lang", lang);
        o.putString("name", name);
        o.putBoolean("long", longGoal);
        o.putBoolean("free", free);
        o.putBoolean("idle", idle);
        o.putBoolean("guide", guide);
        o.putInt("goal", goal);
        o.putInt("open", open);
        o.putInt("span", span);
        o.putStringArrayList("subjects", new ArrayList<>(subjects));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (front && page.equals(FIND)) search();
        front = true;
    }

    private void group(String id) {
        startActivity(new Intent(this, CircleActivity.class).putExtra(CircleScreen.EXTRA_ID, id));
    }

    /** Asks the server; only the newest answer of a page is drawn. */
    private void ask(java.util.function.Consumer<CircleClient.Answer> then, String path, Object... fields) {
        final int mine = ++turn;
        CircleStore.ask(this, api -> api.call(path, fields), r -> {
            if (mine != turn) return;
            busy = false;
            if (r.ok) {
                note.setText("");
                then.accept(r);
            } else {
                note.setText(r.pro ? "" : r.error);
                if (r.pro) CircleKit.failed(this, r);
                if (r.signedOut) finish();
            }
        });
    }

    private void section(LinearLayout into, String title, float top) {
        TextView t = Ui.label(this, title, 16, Ui.INK, true);
        t.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        into.addView(t, Ui.wide(this, top));
    }

    // ------------------------------------------------------------------ finding a group

    private void find() {
        box.removeAllViews();
        final EditText e = CircleKit.field(this, "Name, exam or city", typed, 40, false);
        e.setBackground(Ui.box(this, CircleDraw.pale(), 0, 27));
        e.setTextSize(16);
        e.setPaddingRelative(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        e.setCompoundDrawablesRelative(sized(Glyph.SEARCH), null, null, null);
        e.setCompoundDrawablePadding(Ui.dp(this, 12));
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (typed.equals(s.toString().trim())) return;
                typed = s.toString().trim();
                box.removeCallbacks(later);
                box.postDelayed(later, 450);
            }
        });
        e.setOnEditorActionListener((v, act, ev) -> {
            search();
            return false;
        });
        box.addView(e, Ui.wide(this, 2));
        final LinearLayout chips = Kit.column(this);
        box.addView(chips, Ui.wide(this, 10));
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            chips.removeAllViews();
            chips.addView(HallKit.chips(this, HallKit.examNames(), i -> HallKit.EXAMS[i].equals(exam), i -> {
                exam = HallKit.EXAMS[i].equals(exam) ? "" : HallKit.EXAMS[i];
                prefs().edit().putString("exam", exam).apply();
                draw[0].run();
                search();
            }), Ui.wide(this, 0));
            String own = Lang.current().equals("en") ? "hi" : Lang.current();
            String[] more = {Lang.tr("6h a day or more"), own.equals("hi") ? Lang.tr("Hindi") : Lang.nameOf(own), Lang.tr("Has places")};
            chips.addView(HallKit.chips(this, more, i -> i == 0 ? longGoal : i == 1 ? !lang.isEmpty() : free, i -> {
                if (i == 0) longGoal = !longGoal;
                else if (i == 1) lang = lang.isEmpty() ? own : "";
                else free = !free;
                draw[0].run();
                search();
            }), Ui.wide(this, 4));
        };
        draw[0].run();
        list = Kit.column(this);
        box.addView(list, Ui.wide(this, 0));
        box.addView(note, Ui.wide(this, 16));
        note.setText("One moment\u2026");
        f.foot.setVisibility(View.VISIBLE);
        f.foot.removeAllViews();
        CircleKit.pair(this, f.foot, Kit.answer(this, false, -1, "Join with a code", v -> code()), Kit.answer(this, true, Glyph.PLUS, "Create", v -> open(this, CREATE, null)), 0);
        search();
    }

    private android.graphics.drawable.Drawable sized(int glyph) {
        int s = Ui.dp(this, 22);
        android.graphics.drawable.Drawable d = Glyph.drawable(this, glyph, Ui.MUTED, s);
        d.setBounds(0, 0, s, s);
        return d;
    }

    private final Runnable later = this::search;

    private void search() {
        ask(r -> {
            list.removeAllViews();
            List<Map<String, Object>> all = CircleClient.maps(r.data, "groups");
            for (Map<String, Object> m : all) one(m);
            if (all.isEmpty()) CircleKit.empty(this, list, Glyph.LAMP, Looks.MEAL, "No group fits yet", typed.isEmpty() && !longGoal && !free && lang.isEmpty() ? "Be the first: create one, and others who prepare for the same exam can find it." : "Try other words, or take a filter away.", 12);
            else if (r.yes("more")) CircleKit.foot(this, list, "There are more. Type a word to find the right one.");
        }, "find", "q", typed, "exam", exam, "goal", longGoal ? 360 : 0, "lang", lang, "free", free);
    }

    private void one(final Map<String, Object> m) {
        LinearLayout c = CircleKit.card(this, list, list.getChildCount() == 0 ? 12 : 10);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout h = Kit.line(this);
        TextView n = CircleKit.own(this, CircleClient.str(m, "name"), 16, Ui.INK, true);
        n.setMaxLines(2);
        h.addView(n, Kit.grow());
        String e = HallKit.examName(CircleClient.str(m, "exam"));
        if (!e.isEmpty()) h.addView(CircleKit.tag(this, e, Looks.AFFAIRS), Kit.start(this, -2, -2, 8));
        c.addView(h, Ui.wide(this, 0));
        int g = CircleClient.num(m, "goal"), avg = CircleClient.num(m, "avg"), live = CircleClient.num(m, "live");
        String say = (g > 0 ? HallKit.aDay(g) : Lang.tr("No daily goal")) + (avg > 0 ? ", " + Lang.tr("average") + " " + Lang.tr(CircleRules.span(avg)) : "");
        LinearLayout r = Kit.line(this);
        r.addView(CircleKit.own(this, say, 14, Ui.MUTED, false), Kit.grow());
        r.addView(CircleKit.own(this, Lang.tr(CircleClient.num(m, "n") + " of " + CircleClient.num(m, "size")), 14, Ui.MUTED, false), Kit.start(this, -2, -2, 10));
        c.addView(r, Ui.wide(this, 8));
        LinearLayout l = Kit.line(this);
        View lamp = new View(this);
        lamp.setBackground(Kit.corners(this, live > 0 ? HallKit.glow() : CircleDraw.faint(), 6, 6, 2, 2));
        l.addView(lamp, new LinearLayout.LayoutParams(Ui.dp(this, 11), Ui.dp(this, 14)));
        boolean mine = CircleClient.yes(m, "mine");
        l.addView(CircleKit.own(this, mine ? Lang.tr("You are in it") : live > 0 ? Lang.tr(live + " studying now") : Lang.tr("Nobody is studying now"), 14, live > 0 || mine ? Ui.AMBER : Ui.MUTED, live > 0), Kit.start(this, -2, -2, 7));
        c.addView(l, Ui.wide(this, 7));
        c.setBackground(Ui.pressable(this, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
        c.setOnClickListener(v -> {
            if (mine) group(CircleClient.str(m, "id"));
            else open(this, LOOK, CircleClient.str(m, "id"));
        });
    }

    private void code() {
        CircleKit.ask(this, "Join with a code", null, "Code", "", 60, true, "Continue", s -> {
            String c = CircleClient.code(s);
            if (c.isEmpty()) return "A code has 8 letters and numbers";
            open(this, LOOK, c);
            return null;
        });
    }

    // ------------------------------------------------------------------ looking at a group before joining

    private boolean byCode() {
        return what.length() == 8;   // the id of a group is 24 letters long
    }

    private void peek() {
        box.removeAllViews();
        box.addView(note, Ui.wide(this, 16));
        note.setText("One moment\u2026");
        ask(r -> {
            if (r.yes("already")) {
                group(r.str("circle"));
                finish();
                return;
            }
            data = r;
            preview();
        }, "look", byCode() ? "code" : "circle", what);
    }

    private void preview() {
        final CircleClient.Answer r = data;
        box.removeAllViews();
        if (!byCode() && f.bar.getChildCount() == 2) {
            View flag = Kit.action(this, Glyph.FLAG, "Report this group", v -> report());
            ((Glyph) flag).setColor(Ui.INK);
            f.bar.addView(flag);
        }
        TextView n = Ui.display(this, "", 26, Ui.INK);
        CircleKit.asTyped(n);
        n.setText(r.str("name"));
        n.setPaddingRelative(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        box.addView(n, Ui.wide(this, 0));
        String about = r.str("about");
        TextView t = CircleKit.own(this, about.isEmpty() ? r.str("owner").isEmpty() ? Lang.tr(r.num("members") == 1 ? "1 member" : r.num("members") + " members") : Lang.tr("Owner") + ": " + r.str("owner") : about, 15, Ui.MUTED, false);
        t.setLineSpacing(Ui.dp(this, 2), 1f);
        t.setPaddingRelative(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        box.addView(t, Ui.wide(this, 6));

        LinearLayout c = CircleKit.card(this, box, 14);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 6));
        int g = r.num("goal"), avg = r.num("avg"), live = r.num("live"), off = r.num("idle"), size = r.num("size");
        if (g > 0 || avg > 0) HallKit.fact(this, c, Glyph.CLOCK, Looks.STUDY, g > 0 ? Lang.tr(HallKit.hours(g) + " a day") : Lang.tr("No daily goal"), avg > 0 ? Lang.tr("Members averaged " + CircleRules.span(avg) + " last week") : Lang.tr("The goal of each member"), null, 58);
        for (Map<String, Object> m : CircleClient.maps(r.data, "missions")) HallKit.fact(this, c, HallKit.missionGlyph(m), HallKit.missionType(m), HallKit.mission(this, m), Lang.tr("A mission for every day"), null, 58);
        HallKit.fact(this, c, Glyph.PEOPLE, Looks.MEAL, Lang.tr(r.num("members") + " of " + size + " members"), Lang.tr(live == 0 ? "Nobody is studying now" : live == 1 ? "1 is studying now" : live + " are studying now"), null, 58);
        if (off > 0) HallKit.fact(this, c, Glyph.EXIT, Looks.AFFAIRS, Lang.tr(off + " days without study"), Lang.tr("Then your place goes to someone else"), null, 58);

        final List<String> names = StudyStore.load(this).names();
        if (!names.isEmpty()) {
            CircleKit.section(this, box, "Which study time counts here?", null, 14);
            LinearLayout s = CircleKit.card(this, box, 8);
            s.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
            subjects(this, s, names, subjects);
        }
        HallKit.aside(this, box, Glyph.EYE, "Members see your name, your study time and when you start. They never see your apps, phone number or email.", 14);
        box.addView(note, Ui.wide(this, 12));
        note.setText(r.yes("waits") ? "You have asked already. The owner has to accept you." : r.num("members") >= size ? "This group is full." : "");
        f.foot.removeAllViews();
        f.foot.setVisibility(View.VISIBLE);
        if (!r.yes("waits") && r.num("members") < size) f.foot.addView(Kit.answer(this, true, -1, r.yes("ask") ? "Ask to join" : "Join the group", v -> join()), Ui.wide(this, 0));
    }

    /** Chips to choose the subjects that count; none chosen means all of them. {@code chosen} is changed in place. */
    static void subjects(Activity a, LinearLayout into, List<String> names, List<String> chosen) {
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            into.removeAllViews();
            List<View> v = new ArrayList<>();
            v.add(CircleKit.typed(a, Lang.tr("All subjects"), chosen.isEmpty(), x -> {
                chosen.clear();
                draw[0].run();
            }));
            for (String n : names) {
                TextView t = CircleKit.typed(a, n, chosen.contains(n), x -> {
                    if (!chosen.remove(n)) chosen.add(n);
                    if (chosen.size() == names.size()) chosen.clear();
                    draw[0].run();
                });
                t.setMaxLines(1);
                t.setMaxWidth(Ui.dp(a, 240));
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                v.add(t);
            }
            into.addView(CircleKit.flow(a, v, 66), Ui.wide(a, 0));
        };
        draw[0].run();
    }

    private void join() {
        if (busy) return;
        busy = true;
        final List<String> count = new ArrayList<>(subjects);
        ask(r -> {
            if (r.yes("asked")) {
                Lang.toast(this, "Your request was sent. You are in when the owner accepts it.", android.widget.Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            final String id = r.str("circle");
            StudyCount.choose(this, id, count);
            in(id);
        }, "join", byCode() ? "code" : "circle", what, "live", true, "score", false, "pro", CircleKit.pro(this));
    }

    /** The new group is read, and the time of today is sent to it, before it opens. */
    private void in(String id) {
        note.setText("One moment\u2026");
        CircleStore.ask(this, api -> CircleStore.sync(getApplicationContext()), r -> {
            if (StudyStore.running(this)) StudyStore.tell(this);
            group(id);
            setResult(RESULT_OK);
            finish();
        });
    }

    private void report() {
        String[] why = {"The name or the text", "Rude or unsafe", "Not a study group", "Something else"};
        String[] key = {"name", "rude", "fake", "other"};
        new DBuilder(this).setTitle("Report this group").setItems(why, (d, i) -> CircleStore.ask(this, api -> api.call("flag", "circle", what, "why", key[i]), r -> {
            Lang.toast(this, r.ok ? "Thank you. We look at it." : r.error, android.widget.Toast.LENGTH_LONG).show();
            if (r.ok) finish();
        })).setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ making a group

    private void create() {
        box.removeAllViews();
        final EditText e = CircleKit.field(this, "Name of the group", name, 40, false);
        e.setTextSize(17);
        e.setBackground(Ui.box(this, Ui.SURFACE, Ui.MUTED, 8));
        e.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                name = s.toString().trim();
                note.setText("");
            }
        });
        box.addView(e, Ui.wide(this, 2));
        box.addView(note, Ui.wide(this, 4));
        final LinearLayout rest = Kit.column(this);
        box.addView(rest, Ui.wide(this, 0));
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            rest.removeAllViews();
            section(rest, "Exam", 12);
            rest.addView(HallKit.chips(this, HallKit.examNames(), i -> HallKit.EXAMS[i].equals(exam), i -> {
                exam = HallKit.EXAMS[i];
                draw[0].run();
            }), Ui.wide(this, 6));
            section(rest, "Daily goal for everyone", 14);
            String[] g = new String[GOALS.length];
            for (int i = 0; i < g.length; i++) g[i] = Lang.tr(GOALS[i] == 0 ? "None" : GOALS[i] / 60 + "h");
            rest.addView(HallKit.chips(this, g, i -> GOALS[i] == goal, i -> {
                goal = GOALS[i];
                draw[0].run();
            }), Ui.wide(this, 6));
            section(rest, "Who can join", 14);
            LinearLayout w = CircleKit.card(this, rest, 8);
            w.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 4));
            who(this, w, open, i -> {
                open = i;
                draw[0].run();
            });
            LinearLayout z = CircleKit.card(this, rest, 14);
            z.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 2));
            CircleKit.toggle(this, z, "Remove after 5 days without study", "They are warned the day before", idle, on -> idle = on);
            CircleKit.toggle(this, z, "I am the mentor", "You guide the others and are in no ranking", guide, on -> guide = on);
        };
        draw[0].run();
        f.foot.removeAllViews();
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(Kit.answer(this, true, -1, "Create the group", v -> make()), Ui.wide(this, 0));
    }

    static void who(Activity a, LinearLayout into, int now, java.util.function.IntConsumer pick) {
        String[] t = {"Only with my code", "Anyone, after I accept", "Anyone"}, u = {"Nobody can find it", "Shown under Find a group", "Shown under Find a group, until it is full"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            HallOption o = new HallOption(a, Lang.tr(t[i]), Lang.tr(u[i]), i == now);
            o.setOnClickListener(v -> pick.accept(k));
            into.addView(o, Ui.wide(a, 0));
        }
    }

    /** One of a few answers: a round mark that is filled with a tick when it is on. */
    static final class HallOption extends LinearLayout {
        HallOption(Activity a, String title, String under, boolean on) {
            super(a);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(Ui.dp(a, 56));
            Glyph g = new Glyph(a, Glyph.CHECK, on ? Ui.ON_FILL : 0x00FFFFFF);
            int in = Ui.dp(a, 5);
            g.setPadding(in, in, in, in);
            android.graphics.drawable.GradientDrawable ring = Ui.box(a, on ? Ui.TEAL : 0x00FFFFFF, 0, 12);
            if (!on) ring.setStroke(Ui.dp(a, 2), Ui.MUTED);
            g.setBackground(ring);
            addView(g, new LayoutParams(Ui.dp(a, 24), Ui.dp(a, 24)));
            LinearLayout w = Kit.column(a);
            w.addView(CircleKit.own(a, title, 15, Ui.INK, false), Ui.wide(a, 0));
            w.addView(CircleKit.quiet(a, under), Ui.wide(a, 0));
            addView(w, CircleKit.after(a, 14));
            setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            setContentDescription(title + ", " + under);
            setSelected(on);
        }
    }

    private void make() {
        if (busy) return;
        if (name.isEmpty()) {
            note.setText("Type a name for the group.");
            note.setTextColor(Ui.RED);
            f.scroll.smoothScrollTo(0, 0);
            return;
        }
        busy = true;
        ask(r -> in(r.str("circle")), "create", "name", name, "exam", exam, "goal", goal, "open", open, "idle", idle ? 5 : 0, "mentor", guide, "live", true, "score", false, "lang", Lang.current(), "pro", CircleKit.pro(this));
        note.setTextColor(Ui.RED);
        f.scroll.smoothScrollTo(0, 0);
    }

    // ------------------------------------------------------------------ the ranking by exam

    private void loadExam() {
        if (data == null) {
            box.removeAllViews();
            box.addView(note, Ui.wide(this, 16));
            note.setText("One moment\u2026");
        }
        StudyData d = StudyStore.load(this);
        long t = StudyStore.today(), from = span == 0 ? t : span == 1 ? t - (java.time.LocalDate.ofEpochDay(t).getDayOfWeek().getValue() - 1) : java.time.LocalDate.ofEpochDay(t).withDayOfMonth(1).toEpochDay();
        final int secs = StudyCount.mine(d, from, t);
        ask(r -> {
            data = r;
            StudyCount.setExam(this, r.yes("on"));
            examPage(secs);
        }, "exam", "exam", exam.isEmpty() ? "upsc" : exam, "span", new String[]{"day", "week", "month"}[span], "secs", secs);
    }

    private void examPage(int secs) {
        final CircleClient.Answer r = data;
        final int y = f.scroll.getScrollY();
        box.removeAllViews();
        exam = r.str("exam");
        box.addView(HallKit.chips(this, HallKit.examNames(), i -> HallKit.EXAMS[i].equals(exam), i -> {
            exam = HallKit.EXAMS[i];
            prefs().edit().putString("exam", exam).apply();
            loadExam();
        }), Ui.wide(this, 2));
        box.addView(HallKit.segments(this, Lang.tr(new String[]{"Day", "Week", "Month"}), span, i -> {
            span = i;
            loadExam();
        }), Ui.wide(this, 12));
        LinearLayout c = CircleKit.card(this, box, 14);
        c.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 14));
        String who = HallKit.examName(exam);
        c.addView(CircleKit.own(this, Lang.tr(span == 0 ? "You today" : span == 1 ? "You this week" : "You this month") + ", " + Lang.tr(CircleRules.span(secs / 60)), 14, Ui.MUTED, false), Ui.wide(this, 0));
        TextView big = Ui.display(this, "", 24, Ui.INK);
        CircleKit.asTyped(big);
        big.setText(secs == 0 ? Lang.tr(span == 0 ? "Not yet today" : span == 1 ? "No study yet this week" : "No study") : r.yes("few") ? Lang.tr("Only a few people are in this ranking so far") : Lang.tr("Longer than " + r.num("better") + " of 100 people who prepare for " + who));
        c.addView(big, Ui.wide(this, 2));
        int most = r.num("most");
        if (!r.yes("few")) c.addView(new HallKit.Hours(this, CircleClient.ints(r.data, "bins"), r.num("at"), Lang.tr("0h"), Lang.tr(most + "h")), Ui.wide(this, 16));
        List<Map<String, Object>> top = CircleClient.maps(r.data, "top");
        if (!top.isEmpty()) {
            CircleKit.section(this, box, span == 0 ? "Longest today" : span == 1 ? "Longest this week" : "Longest this month", null, 14);
            LinearLayout l = CircleKit.card(this, box, 6);
            l.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 2));
            int n = 0;
            for (Map<String, Object> m : top) {
                if (n++ > 0) l.addView(Ui.rule(this), new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
                LinearLayout row = Kit.line(this);
                row.setMinimumHeight(Ui.dp(this, 50));
                boolean me = CircleClient.yes(m, "me");
                TextView at = CircleKit.own(this, String.valueOf(n), 15, Ui.INK, true);
                at.setMinWidth(Ui.dp(this, 22));
                row.addView(at);
                String nick = CircleClient.str(m, "nick");
                TextView t = CircleKit.own(this, nick.isEmpty() ? Lang.tr("Hidden name") : nick, 15, me ? Ui.TEAL_DARK : Ui.INK, me);
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                row.addView(t, CircleKit.after(this, 12));
                TextView v = CircleKit.own(this, Lang.tr(CircleRules.span(CircleClient.num(m, "secs") / 60)), 15, Ui.INK, true);
                v.setFontFeatureSettings("tnum");
                row.addView(v, Kit.start(this, -2, -2, 10));
                if (!me && !nick.isEmpty()) {
                    row.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 10, Ui.RIPPLE));
                    row.setOnClickListener(x -> CircleKit.sure(this, Lang.tr("Report this name?") + " " + nick, "If several people report it, it is hidden from everyone.", "Report", () -> CircleStore.ask(this, api -> api.call("exam", "report", CircleClient.str(m, "tag")), q -> Lang.toast(this, q.ok ? "Thank you. We look at it." : q.error, android.widget.Toast.LENGTH_LONG).show())));
                }
                l.addView(row, Ui.wide(this, 0));
            }
        }
        boolean on = r.yes("on");
        HallKit.aside(this, box, Glyph.EYE, on ? "You are in it. Others see your nickname, never your name or your groups." : "Off until you turn it on. Others see a nickname, never your name or your groups.", 14);
        box.addView(note, Ui.wide(this, 8));
        f.foot.removeAllViews();
        f.foot.setVisibility(View.VISIBLE);
        if (!on) f.foot.addView(Kit.answer(this, true, -1, "Take part", v -> nick("")), Ui.wide(this, 0));
        else CircleKit.pair(this, f.foot, Kit.answer(this, false, -1, "Leave the ranking", v -> CircleKit.sure(this, "Leave the ranking?", "Your nickname and your numbers in it are deleted.", "Leave", () -> ask(q -> {
            StudyCount.setExam(this, false);
            loadExam();
        }, "exam", "off", true))), Kit.answer(this, false, -1, "Change nickname", v -> nick(r.str("nick"))), 0);
        if (y > 0) f.scroll.post(() -> f.scroll.scrollTo(0, y));
    }

    private void nick(String now) {
        CircleKit.ask(this, "Your nickname", Lang.tr("You are ranked with everyone who prepares for") + " " + HallKit.examName(exam) + ". " + Lang.tr("Do not use your real name."), "Nickname", now, 20, false, "Take part", s -> {
            CircleStore.ask(this, api -> api.call("exam", "exam", exam, "nick", s, "study", StudyCount.study(getApplicationContext())), r -> {
                if (!r.ok) {
                    CircleKit.failed(this, r);
                    return;
                }
                StudyCount.setExam(this, true);
                loadExam();
            });
            return null;
        });
    }
}
