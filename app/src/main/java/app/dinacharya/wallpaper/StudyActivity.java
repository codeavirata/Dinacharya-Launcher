package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.window.OnBackInvokedDispatcher;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The pages of a person's own study: the timer, the exams, the syllabus, what to revise, the mock tests and the time by subject. */
public final class StudyActivity extends Activity {
    static final String EXTRA_PAGE = "page", EXTRA_SUBJECT = "subject";
    static final String TIMER = "timer", EXAMS = "exams", SYLLABUS = "syllabus", SUBJECT = "subject", REVISE = "revise", TESTS = "tests", TIME = "time";

    private String page = TIMER, at = "", chosen;
    private int minutes, look;
    private Kit.Frame f;
    private LinearLayout box;
    private StudyData d;
    private TextView clock;
    private View more;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (clock == null) return;
            long now = System.currentTimeMillis();
            if (d.over(now)) {
                done(StudyStore.finish(StudyActivity.this));
                return;
            }
            clock.setText(clock(d.running == null || d.goal == 0 ? d.shown(now) : d.goal * 60000L - d.shown(now)));
            if (d.running != null && !d.paused()) box.postDelayed(this, 1000 - d.shown(now) % 1000 + 5);
        }
    };

    static void open(Context c, String page) {
        c.startActivity(new Intent(c, StudyActivity.class).putExtra(EXTRA_PAGE, page));
    }

    static String clock(long ms) {
        long s = Math.max(0, ms + 500) / 1000;
        return s >= 3600 ? String.format(java.util.Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60);
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Ui.screen(this, Ui.nightNow(this));
        Intent i = getIntent();
        if (i != null && i.getStringExtra(EXTRA_PAGE) != null) page = i.getStringExtra(EXTRA_PAGE);
        if (i != null && i.getStringExtra(EXTRA_SUBJECT) != null) at = i.getStringExtra(EXTRA_SUBJECT);
        if (b != null) {
            at = b.getString("at", at);
            chosen = b.getString("chosen");
            minutes = b.getInt("minutes");
            look = b.getInt("look");
        }
        String title = page.equals(EXAMS) ? "Exam countdown" : page.equals(SYLLABUS) ? "Syllabus" : page.equals(SUBJECT) ? at : page.equals(REVISE) ? "Revision" : page.equals(TESTS) ? "Mock tests"
                : page.equals(TIME) ? "Study time" : "Study";
        more = page.equals(SUBJECT) ? Kit.action(this, Glyph.MORE, "More", v -> subjectMenu()) : page.equals(TIMER) ? Kit.action(this, Glyph.CHART, "Study time", v -> open(this, TIME)) : null;
        f = Kit.frame(this, title, this::finish, more);
        if (page.equals(SUBJECT)) CircleKit.asTyped(f.title);
        box = f.body;
        Insets.pad(f.root);
        setContentView(f.root);
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::finish);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("at", at);
        out.putString("chosen", chosen);
        out.putInt("minutes", minutes);
        out.putInt("look", look);
    }

    @Override
    protected void onResume() {
        super.onResume();
        show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        box.removeCallbacks(tick);
    }

    private void show() {
        d = StudyStore.load(this);
        clock = null;
        box.removeCallbacks(tick);
        box.removeAllViews();
        f.foot.removeAllViews();
        f.foot.setVisibility(View.GONE);
        if (d.over(System.currentTimeMillis())) {
            StudyStore.finish(this);
            d = StudyStore.load(this);
        }
        switch (page) {
            case EXAMS: exams(); break;
            case SYLLABUS: syllabus(); break;
            case SUBJECT: subject(); break;
            case REVISE: revise(); break;
            case TESTS: tests(); break;
            case TIME: time(); break;
            default: if (d.running == null) begin(); else timer();
        }
    }

    private void save() {
        StudyStore.save(this, d);
        show();
    }

    /** The one main answer of a page, always in reach at its foot. */
    private void foot(int glyph, String label, Runnable act) {
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(Kit.answer(this, true, glyph, label, v -> act.run()), Ui.wide(this, 0));
    }

    private void empty(int glyph, String title, String line) {
        box.addView(Kit.heroCard(this, glyph, null, title, line), Ui.wide(this, 8));
    }

    private TextView title(String text) {
        TextView t = Ui.label(this, text, 15, Ui.INK, true);
        t.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
        return t;
    }

    static String date(long day) {
        return CircleKit.date(LocalDate.ofEpochDay(day).toString(), "d MMM yyyy");
    }

    private interface Day {
        void on(long day);
    }

    private void pickDay(long now, long from, long to, Day then) {
        LocalDate l = LocalDate.ofEpochDay(now);
        DatePickerDialog p = new DatePickerDialog(this, (v, y, m, dd) -> then.on(LocalDate.of(y, m + 1, dd).toEpochDay()), l.getYear(), l.getMonthValue() - 1, l.getDayOfMonth());
        java.time.ZoneId z = java.time.ZoneId.systemDefault();
        if (from > 0) p.getDatePicker().setMinDate(LocalDate.ofEpochDay(from).atStartOfDay(z).toInstant().toEpochMilli());
        if (to > 0) p.getDatePicker().setMaxDate(LocalDate.ofEpochDay(to).atTime(23, 0).atZone(z).toInstant().toEpochMilli());
        p.show();
    }

    // ------------------------------------------------------------------ the timer

    private void begin() {
        final List<String> names = d.names();
        if (chosen == null) {
            List<Map.Entry<String, Integer>> last = d.bySubject(StudyStore.today() - 7, StudyStore.today());
            chosen = !last.isEmpty() ? last.get(0).getKey() : names.isEmpty() ? "" : names.get(0);
        }
        LinearLayout c = CircleKit.card(this, box, 8);
        c.addView(Ui.label(this, "What will you study?", 17, Ui.INK, true), Ui.wide(this, 0));
        String[] pills = names.toArray(new String[names.size() + 1]);
        pills[names.size()] = "+ " + Lang.tr("Add a subject");
        c.addView(CircleKit.wrappedTyped(this, pills, i -> i < names.size() && names.get(i).equals(chosen), i -> {
            if (i < names.size()) {
                chosen = chosen.equals(names.get(i)) ? "" : names.get(i);
                show();
            } else addSubject(name -> chosen = name);
        }), Ui.wide(this, 12));

        final List<Integer> m = new ArrayList<>();
        final List<String> says = new ArrayList<>();
        m.add(0);
        says.add(Lang.tr("No limit"));
        long now = System.currentTimeMillis();
        try {
            SlotNow s = SlotNow.read(this);
            int type = s.kind == Routine.TASK ? Looks.type(s.kind, s.sub) : -1, left = (int) ((s.runEndMs - now) / 60000);
            if ((type == Looks.STUDY || type == Looks.AFFAIRS) && left > 5 && left <= StudyData.MOST_RUN) {
                m.add(-left);
                says.add(Lang.tr("Until my slot ends") + ", " + CircleLive.clock(this, s.runEndMs));
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "study slot", e);
        }
        for (int x : new int[]{25, 50, 90, 120, 180}) {
            m.add(x);
            says.add(Lang.tr(x + " minutes"));
        }
        c = CircleKit.card(this, box, 12);
        c.addView(Ui.label(this, "For how long?", 17, Ui.INK, true), Ui.wide(this, 0));
        c.addView(CircleKit.wrappedTyped(this, says.toArray(new String[0]), i -> m.get(i) == minutes || m.get(i) < 0 && minutes < 0, i -> {
            minutes = m.get(i);
            show();
        }), Ui.wide(this, 12));
        CircleKit.foot(this, box, "Your time is added up by subject. It stays on this phone.");
        foot(Glyph.PLAY, "Start studying", () -> {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 7);
            StudyStore.start(this, chosen, Math.abs(minutes));
            minutes = 0;
            show();
        });
    }

    private void timer() {
        LinearLayout c = CircleKit.card(this, box, 8);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(c.getPaddingLeft(), Ui.dp(this, 36), c.getPaddingRight(), Ui.dp(this, 28));
        TextView s = CircleKit.own(this, d.running.isEmpty() ? Lang.tr("Study") : d.running, 20, Ui.INK, true);
        s.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        c.addView(s, Ui.wide(this, 0));
        clock = Ui.display(this, "", 64, Ui.TEAL_DARK);
        clock.setFontFeatureSettings("tnum");
        CircleKit.asTyped(clock);
        clock.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        c.addView(clock, Ui.wide(this, 8));
        String under = d.paused() ? Lang.tr("Paused") : d.goal > 0 ? Lang.tr("Until") + " " + CircleLive.clock(this, d.endsAt()) : Lang.tr("Studying");
        TextView u = CircleKit.own(this, under, 15, d.paused() ? Ui.AMBER : Ui.MUTED, false);
        u.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        c.addView(u, Ui.wide(this, 4));
        CircleKit.pair(this, box, Kit.answer(this, false, d.paused() ? Glyph.PLAY : Glyph.PAUSE, d.paused() ? "Go on" : "Pause", v -> {
            StudyStore.pause(this, !d.paused());
            show();
        }), Kit.answer(this, true, Glyph.CHECK, "Finish", v -> done(StudyStore.finish(this))), 12);
        today();
        tick.run();
    }

    private void done(int min) {
        Lang.toast(this, min > 0 ? Lang.tr("Well done") + ". " + Lang.tr(CircleRules.span(min)) : Lang.tr("Less than a minute is not counted."), android.widget.Toast.LENGTH_LONG).show();
        chosen = null;
        show();
    }

    private void today() {
        long t = StudyStore.today();
        List<Map.Entry<String, Integer>> by = d.bySubject(t, t);
        if (by.isEmpty()) return;
        LinearLayout c = CircleKit.card(this, box, 16);
        c.addView(CircleKit.head(this, "Today", CircleKit.own(this, Lang.tr(CircleRules.span(d.minutes(t, t))), 15, Ui.INK, true)), Ui.wide(this, 0));
        bars(c, by);
    }

    /** Each subject with its time, the longest bar for the most. */
    private void bars(LinearLayout c, List<Map.Entry<String, Integer>> by) {
        int most = by.isEmpty() ? 1 : Math.max(1, by.get(0).getValue());
        for (Map.Entry<String, Integer> e : by) {
            LinearLayout r = Kit.line(this);
            r.addView(CircleKit.own(this, e.getKey().isEmpty() ? Lang.tr("No subject") : e.getKey(), 15, Ui.INK, false), Kit.grow());
            r.addView(CircleKit.own(this, Lang.tr(CircleRules.span(e.getValue())), 14, Ui.MUTED, false), Kit.start(this, -2, -2, 12));
            c.addView(r, Ui.wide(this, 14));
            c.addView(new CircleDraw.Bar(this, e.getValue() / (float) most, CircleDraw.full(), CircleDraw.pale()), Ui.wide(this, 6));
        }
    }

    // ------------------------------------------------------------------ the time by subject

    private void time() {
        long t = StudyStore.today();
        int day = LocalDate.ofEpochDay(t).getDayOfWeek().getValue() - 1;
        long monday = t - day;
        int[] v = new int[7];
        String[] says = new String[7];
        int most = 60;
        for (int i = 0; i < 7; i++) {
            v[i] = d.minutes(monday + i, monday + i);
            says[i] = v[i] < 60 ? v[i] + "m" : String.format(java.util.Locale.US, v[i] % 60 < 3 || v[i] >= 600 ? "%.0fh" : "%.1fh", v[i] / 60f);
            most = Math.max(most, v[i]);
        }
        LinearLayout c = CircleKit.card(this, box, 8);
        LinearLayout two = Kit.line(this);
        number(two, CircleRules.span(d.minutes(t, t)), "Today");
        number(two, CircleRules.span(d.minutes(monday, t)), "This week");
        c.addView(two, Ui.wide(this, 0));
        CircleDraw.Columns cols = new CircleDraw.Columns(this, v, most, day, 0, CircleKit.days(), 150);
        cols.says = says;
        c.addView(cols, Ui.wide(this, 16));

        List<Map.Entry<String, Integer>> by = d.bySubject(look == 0 ? monday : t - 29, t);
        c = CircleKit.card(this, box, 12);
        c.addView(Ui.label(this, "Time by subject", 17, Ui.INK, true), Ui.wide(this, 0));
        c.addView(CircleKit.two(this, "This week", "Last 30 days", look, i -> {
            look = i;
            show();
        }), Ui.wide(this, 12));
        if (by.isEmpty()) c.addView(Ui.label(this, "Nothing yet. Start studying, and your time shows here.", 14, Ui.MUTED, false), Ui.wide(this, 14));
        else bars(c, by);
        foot(Glyph.PLAY, d.running == null ? "Start studying" : "Open the timer", () -> open(this, TIMER));
    }

    private void number(LinearLayout into, String big, String small) {
        LinearLayout w = Kit.column(this);
        w.addView(Ui.label(this, small, 13, Ui.MUTED, false), Ui.wide(this, 0));
        w.addView(Ui.display(this, Lang.tr(big), 26, Ui.INK), Ui.wide(this, 0));
        into.addView(w, Kit.grow());
    }

    // ------------------------------------------------------------------ exams

    private void exams() {
        long t = StudyStore.today();
        List<StudyData.Exam> all = new ArrayList<>(d.exams);
        all.sort((a, b) -> (a.day < t) != (b.day < t) ? a.day < t ? 1 : -1 : Long.compare(a.day, b.day));
        if (all.isEmpty()) empty(Glyph.CALENDAR, "How many days are left?", "Add your exam and its date. The days left show on the Groups tab.");
        for (StudyData.Exam e : all) {
            int left = (int) (e.day - t);
            LinearLayout c = CircleKit.card(this, box, box.getChildCount() == 0 ? 8 : 12);
            LinearLayout r = Kit.line(this);
            LinearLayout n = Kit.column(this);
            n.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView big = Ui.display(this, left < 0 ? "\u2013" : String.valueOf(left), 34, left < 0 ? Ui.MUTED : Ui.TEAL_DARK);
            big.setGravity(Gravity.CENTER);
            n.addView(big, Ui.wide(this, 0));
            TextView w = Ui.label(this, left < 0 ? "Over" : left == 1 ? "day left" : "days left", 12, Ui.MUTED, false);
            w.setGravity(Gravity.CENTER);
            n.addView(w, Ui.wide(this, 0));
            r.addView(n, new LinearLayout.LayoutParams(Ui.dp(this, 84), -2));
            LinearLayout x = Kit.column(this);
            x.addView(CircleKit.own(this, e.name, 18, Ui.INK, true), Ui.wide(this, 0));
            x.addView(CircleKit.quiet(this, CircleKit.date(LocalDate.ofEpochDay(e.day).toString(), "EEEE, d MMMM yyyy")), Ui.wide(this, 2));
            r.addView(x, CircleKit.after(this, 12));
            c.addView(r, Ui.wide(this, 0));
            c.setBackground(Ui.pressable(this, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
            c.setOnClickListener(v -> new DBuilder(this).setTitle(e.name).setItems(new String[]{"Change the name", "Change the date", "Delete"}, (dl, i) -> {
                if (i == 0) CircleKit.type(this, "Name of the exam", null, "Exam", e.name, StudyData.NAME, false, "Save", s -> {
                    if (s.isEmpty()) return;
                    e.name = StudyData.clean(s);
                    save();
                });
                else if (i == 1) pickDay(Math.max(t, e.day), t, 0, day -> {
                    e.day = day;
                    save();
                });
                else {
                    d.exams.remove(e);
                    save();
                }
            }).show());
        }
        if (d.exams.size() < 20) foot(Glyph.PLUS, "Add an exam", () -> CircleKit.type(this, "Add an exam", null, "Name of the exam", "", StudyData.NAME, false, "Choose the date", s -> {
            if (s.isEmpty()) return;
            pickDay(t + 30, t, 0, day -> {
                d.exams.add(new StudyData.Exam(s, day));
                save();
            });
        }));
    }

    // ------------------------------------------------------------------ syllabus

    private void addSubject(java.util.function.Consumer<String> then) {
        CircleKit.type(this, "Add a subject", null, "Subject", "", StudyData.NAME, false, "Add", s -> {
            StudyData.Subject x = d.addSubject(s);
            if (x == null) return;
            then.accept(x.name);
            save();
        });
    }

    private void openSubject(String name) {
        startActivity(new Intent(this, StudyActivity.class).putExtra(EXTRA_PAGE, SUBJECT).putExtra(EXTRA_SUBJECT, name));
    }

    private static String count(int done, int all) {
        return Lang.tr(all == 0 ? "No topics yet" : done + " of " + all + " topics done");
    }

    private void syllabus() {
        if (d.subjects.isEmpty()) empty(Glyph.CHECKLIST, "See how much is done", "Add your subjects, then the topics of each one. Tick a topic when you finish it.");
        else {
            int[] p = d.progress();
            LinearLayout c = CircleKit.card(this, box, 8);
            c.addView(CircleKit.head(this, "All subjects", CircleKit.own(this, p[1] == 0 ? "" : p[0] * 100 / p[1] + "%", 20, Ui.TEAL_DARK, true)), Ui.wide(this, 0));
            c.addView(new CircleDraw.Bar(this, p[1] == 0 ? 0 : p[0] / (float) p[1], CircleDraw.full(), CircleDraw.pale()), Ui.wide(this, 10));
            c.addView(CircleKit.quiet(this, count(p[0], p[1])), Ui.wide(this, 8));
        }
        for (StudyData.Subject s : d.subjects) {
            LinearLayout c = CircleKit.card(this, box, 12);
            LinearLayout r = Kit.line(this);
            r.addView(CircleKit.own(this, s.name, 17, Ui.INK, true), Kit.grow());
            r.addView(Kit.chevron(this));
            c.addView(r, Ui.wide(this, 0));
            if (!s.topics.isEmpty()) c.addView(new CircleDraw.Bar(this, s.doneCount() / (float) s.topics.size(), CircleDraw.full(), CircleDraw.pale()), Ui.wide(this, 10));
            c.addView(CircleKit.quiet(this, count(s.doneCount(), s.topics.size())), Ui.wide(this, 8));
            c.setBackground(Ui.pressable(this, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
            c.setOnClickListener(v -> openSubject(s.name));
        }
        foot(Glyph.PLUS, "Add a subject", () -> addSubject(this::openSubject));
    }

    private void subject() {
        final StudyData.Subject s = d.subject(at);
        if (s == null) {
            finish();
            return;
        }
        f.title.setText(s.name);
        long t = StudyStore.today();
        if (s.topics.isEmpty()) empty(Glyph.LIST, "Add the topics", "Write or paste them, one on each line. You can paste a whole syllabus.");
        else {
            LinearLayout c = CircleKit.card(this, box, 8);
            c.addView(CircleKit.head(this, count(s.doneCount(), s.topics.size()), null), Ui.wide(this, 0));
            c.addView(new CircleDraw.Bar(this, s.doneCount() / (float) s.topics.size(), CircleDraw.full(), CircleDraw.pale()), Ui.wide(this, 10));
            c = CircleKit.card(this, box, 12);
            c.setPadding(c.getPaddingLeft(), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
            LinearLayout l = Kit.column(this);
            c.addView(l, Ui.wide(this, 0));
            for (StudyData.Topic p : s.topics) {
                Kit.Dot dot = new Kit.Dot(this);
                dot.set(p.isDone());
                String under = !p.isDone() ? "" : p.next == 0 ? Lang.tr("Revised 4 times") : p.next <= t ? Lang.tr("To revise today") : Lang.tr("Next revision") + ": " + date(p.next);
                LinearLayout r = CircleKit.item(this, l, dot, p.name, under, Kit.action(this, Glyph.MORE, "More", v -> topicMenu(s, p)));
                ((LinearLayout.LayoutParams) r.getChildAt(1).getLayoutParams()).setMarginStart(Ui.dp(this, 14));
                r.setSelected(p.isDone());
                r.setContentDescription(p.name + ", " + Lang.tr(p.isDone() ? "Done" : "Not done"));
                r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
                r.setOnClickListener(v -> {
                    StudyData.done(p, !p.isDone(), t);
                    int y = f.scroll.getScrollY();
                    save();
                    f.scroll.post(() -> f.scroll.scrollTo(0, y));
                });
            }
        }
        foot(Glyph.PLUS, "Add topics", () -> {
            EditText e = CircleKit.lines(this, "One topic on each line", 20000, 6);
            LinearLayout in = CircleKit.sheet(this);
            in.addView(e, Ui.wide(this, 4));
            new DBuilder(this).setTitle("Add topics").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Add", (dl, w) -> {
                if (StudyData.addTopics(s, e.getText().toString()) > 0) save();
            }).show();
        });
    }

    private void topicMenu(StudyData.Subject s, StudyData.Topic p) {
        new DBuilder(this).setTitle(p.name).setItems(new String[]{"Change the name", "Delete"}, (dl, i) -> {
            if (i == 0) CircleKit.type(this, "Name of the topic", null, "Topic", p.name, StudyData.NAME, false, "Save", x -> {
                if (x.isEmpty()) return;
                p.name = StudyData.clean(x);
                save();
            });
            else {
                s.topics.remove(p);
                save();
            }
        }).show();
    }

    private void subjectMenu() {
        final StudyData.Subject s = d.subject(at);
        if (s == null) return;
        new DBuilder(this).setTitle(s.name).setItems(new String[]{"Change the name", "Delete"}, (dl, i) -> {
            if (i == 0) CircleKit.type(this, "Name of the subject", null, "Subject", s.name, StudyData.NAME, false, "Save", x -> {
                String n = StudyData.clean(x);
                StudyData.Subject other = d.subject(n);
                if (n.isEmpty() || other != null && other != s) return;
                d.rename(s, n);
                at = n;
                save();
            });
            else CircleKit.sure(this, "Delete this subject?", "Its topics and their revisions go too. The time you studied it stays.", "Delete", () -> {
                d.subjects.remove(s);
                StudyStore.save(this, d);
                finish();
            });
        }).show();
    }

    // ------------------------------------------------------------------ revision

    private void revise() {
        final long t = StudyStore.today();
        List<StudyData.Due> due = d.due(t), next = d.coming(t);
        if (due.isEmpty() && next.isEmpty()) empty(Glyph.SWAP, "Nothing to revise yet", "Tick a topic in your syllabus. It comes back here after 1, 3, 7 and 21 days, so that you remember it.");
        else if (due.isEmpty()) empty(Glyph.CHECK_ROUND, "All done for today", "The next topics are below.");
        else {
            LinearLayout c = CircleKit.card(this, box, 8);
            c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), Ui.dp(this, 8));
            c.addView(CircleKit.head(this, StudyStore.topics(due.size()), null), Ui.wide(this, 0));
            LinearLayout l = Kit.column(this);
            c.addView(l, Ui.wide(this, 4));
            for (StudyData.Due x : due) {
                CircleKit.item(this, l, null, x.topic.name, x.subject.name + " \u00B7 " + Lang.tr("Revision " + (x.topic.step + 1) + " of 4"), CircleKit.small(this, "Revised", true, v -> {
                    StudyData.revised(x.topic, t);
                    save();
                })).setOnClickListener(v -> new DBuilder(this).setTitle(x.topic.name).setItems(new String[]{"Remind me tomorrow"}, (dl, i) -> {
                    StudyData.later(x.topic, t);
                    save();
                }).show());
            }
        }
        if (!next.isEmpty()) {
            LinearLayout c = CircleKit.card(this, box, 12);
            c.setPadding(c.getPaddingLeft(), c.getPaddingTop(), c.getPaddingRight(), Ui.dp(this, 8));
            c.addView(CircleKit.head(this, "Coming up", null), Ui.wide(this, 0));
            LinearLayout l = Kit.column(this);
            c.addView(l, Ui.wide(this, 4));
            for (int i = 0; i < Math.min(12, next.size()); i++) {
                StudyData.Due x = next.get(i);
                CircleKit.item(this, l, null, x.topic.name, x.subject.name, CircleKit.quiet(this, x.topic.next == t + 1 ? Lang.tr("Tomorrow") : date(x.topic.next)));
            }
        }
        LinearLayout c = CircleKit.card(this, box, 12);
        c.setPadding(c.getPaddingLeft(), Ui.dp(this, 6), c.getPaddingRight(), Ui.dp(this, 6));
        LinearLayout l = Kit.column(this);
        c.addView(l, Ui.wide(this, 0));
        CircleKit.toggle(this, l, "Remind me", "Once a day, when a topic is due", d.remindAt >= 0, on -> {
            d.remindAt = on ? 480 : -1;
            save();
        });
        if (d.remindAt >= 0) CircleKit.item(this, l, null, Lang.tr("Time of the reminder"), null, CircleKit.small(this, CircleKit.clock(this, d.remindAt), v ->
                new TimePickerDialog(this, Ui.dialogTheme(), (tp, h, m) -> {
                    d.remindAt = h * 60 + m;
                    save();
                }, d.remindAt / 60, d.remindAt % 60, android.text.format.DateFormat.is24HourFormat(this)).show()));
        if (d.subjects.isEmpty()) foot(Glyph.CHECKLIST, "Open the syllabus", () -> open(this, SYLLABUS));
    }

    // ------------------------------------------------------------------ mock tests

    private static String mark(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(java.util.Locale.US, "%.2f", v).replaceAll("0+$", "");
    }

    private void tests() {
        List<StudyData.Test> all = d.testsByDay();
        if (all.isEmpty()) empty(Glyph.CHART, "Watch your score grow", "Add the marks of each mock test. The chart shows how you improve.");
        else {
            int best = 0, sum = 0;
            for (StudyData.Test x : all) {
                best = Math.max(best, x.percent());
                sum += x.percent();
            }
            LinearLayout c = CircleKit.card(this, box, 8);
            LinearLayout r = Kit.line(this);
            number(r, all.get(all.size() - 1).percent() + "%", "Latest");
            number(r, best + "%", "Best");
            number(r, Math.round(sum / (float) all.size()) + "%", "Average");
            c.addView(r, Ui.wide(this, 0));
            if (all.size() > 1) c.addView(new Line(this, new ArrayList<>(all.subList(Math.max(0, all.size() - 12), all.size()))), Ui.wide(this, 16));
            c = CircleKit.card(this, box, 12);
            c.setPadding(c.getPaddingLeft(), Ui.dp(this, 6), c.getPaddingRight(), Ui.dp(this, 6));
            LinearLayout l = Kit.column(this);
            c.addView(l, Ui.wide(this, 0));
            Collections.reverse(all);
            for (StudyData.Test x : all) CircleKit.item(this, l, null, x.name.isEmpty() ? Lang.tr("Mock test") : x.name, date(x.day) + " \u00B7 " + mark(x.got) + " / " + mark(x.of),
                    CircleKit.own(this, x.percent() + "%", 18, Ui.INK, true)).setOnClickListener(v -> new DBuilder(this).setTitle(x.name).setItems(new String[]{"Change", "Delete"}, (dl, i) -> {
                if (i == 0) test(x);
                else {
                    d.tests.remove(x);
                    save();
                }
            }).show());
        }
        if (d.tests.size() < 500) foot(Glyph.PLUS, "Add a mock test", () -> test(null));
    }

    private void test(final StudyData.Test old) {
        final long[] day = {old == null ? StudyStore.today() : old.day};
        LinearLayout in = CircleKit.sheet(this);
        String of = old != null ? mark(old.of) : d.tests.isEmpty() ? "" : mark(d.tests.get(d.tests.size() - 1).of);
        final EditText name = CircleKit.field(this, "Name of the test", old == null ? "" : old.name, StudyData.NAME, false), got = CircleKit.field(this, "Your marks", old == null ? "" : mark(old.got), 8, false),
                full = CircleKit.field(this, "Out of", of, 8, false);
        got.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        full.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        in.addView(name, Ui.wide(this, 4));
        CircleKit.pair(this, in, got, full, 10);
        final TextView[] when = new TextView[1];
        when[0] = CircleKit.small(this, date(day[0]), v -> pickDay(day[0], 0, StudyStore.today(), x -> {
            day[0] = x;
            when[0].setText(date(x));
        }));
        LinearLayout r = Kit.line(this);
        r.addView(Ui.label(this, "Date", 15, Ui.INK, false), Kit.grow());
        r.addView(when[0]);
        in.addView(r, Ui.wide(this, 10));
        new DBuilder(this).setTitle(old == null ? "Add a mock test" : "Change").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Save", (dl, w) -> {
            try {
                double g = Double.parseDouble(got.getText().toString().trim()), o = Double.parseDouble(full.getText().toString().trim());
                if (o <= 0 || g > o) throw new NumberFormatException();
                if (old != null) d.tests.remove(old);
                d.tests.add(new StudyData.Test(name.getText().toString(), day[0], g, o));
                save();
            } catch (NumberFormatException e) {
                Lang.toast(this, "Type your marks and the full marks.", android.widget.Toast.LENGTH_LONG).show();
            }
        }).show();
    }

    /** The mock tests in percent, one after the other. */
    private static final class Line extends CircleDraw.Art {
        private final List<StudyData.Test> v;

        Line(Context c, List<StudyData.Test> v) {
            super(c, 170);
            this.v = v;
            StringBuilder says = new StringBuilder();
            for (StudyData.Test t : v) says.append(t.name).append(' ').append(t.percent()).append("%, ");
            setContentDescription(says);
        }

        @Override
        void art(Canvas c, float w, float h) {
            int low = 100, high = 0;
            for (StudyData.Test t : v) {
                low = Math.min(low, t.percent());
                high = Math.max(high, t.percent());
            }
            low = Math.max(0, low / 20 * 20 - (low % 20 < 5 ? 20 : 0));
            high = Math.min(100, (high + 19) / 20 * 20);
            if (high - low < 40) low = Math.max(0, high - 40);
            if (high - low < 40) high = low + 40;
            float left = 34, top = 18, foot = h - 10, step = (w - left - 14) / (v.size() - 1);
            for (int g = low; g <= high; g += high - low > 60 ? 40 : 20) {
                float y = foot - (foot - top) * (g - low) / (high - low);
                p.setColor(CircleDraw.pale());
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1);
                c.drawLine(left, y, w, y, p);
                words(c, g + "%", 14, y + 4, 11, Ui.MUTED, false);
            }
            Path line = new Path();
            float[] x = new float[v.size()], y = new float[v.size()];
            for (int i = 0; i < x.length; i++) {
                x[i] = left + 6 + i * step;
                y[i] = foot - (foot - top) * (v.get(i).percent() - low) / (high - low);
                if (i == 0) line.moveTo(x[i], y[i]);
                else line.lineTo(x[i], y[i]);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(CircleDraw.full());
            c.drawPath(line, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < x.length; i++) c.drawCircle(x[i], y[i], i == x.length - 1 ? 5.5f : 3.5f, p);
            int n = x.length - 1;
            words(c, v.get(n).percent() + "%", Math.min(x[n], w - 16), y[n] - 10, 13, Ui.TEAL_DARK, true);
        }
    }
}
