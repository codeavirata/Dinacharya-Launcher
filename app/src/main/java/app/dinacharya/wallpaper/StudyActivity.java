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
import java.util.List;
import java.util.Map;

/** The pages of a person's own study: the timer, the exams, the syllabus, what to revise, the mock tests and the time by subject. */
public final class StudyActivity extends Activity {
    static final String EXTRA_PAGE = "page", EXTRA_SUBJECT = "subject";
    static final String TIMER = "timer", EXAMS = "exams", SYLLABUS = "syllabus", SUBJECT = "subject", REVISE = "revise", TESTS = "tests", TIME = "time", ADD = "add";

    private String page = TIMER, at = "", chosen;
    private int minutes, look, most = 60;
    /** An allowed app was opened from here: the timer goes on. */
    private boolean out;
    private Kit.Frame f;
    private LinearLayout box;
    private StudyData d;
    private TextView clock, day;
    /** The page is the dark desk of a running timer. */
    private boolean desk;
    private LinearLayout with;
    private long asked;
    /** Where topics are typed: it stays while the page around it is drawn again, so that the keyboard stays too. */
    private EditText typed;
    private String kept = "";
    private boolean asking;
    /** The minutes and the subject of the session that just ended, while its "Well done" is shown (0: none). */
    private int ended;
    private String endedAs = "";
    private long adAsked;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (clock == null) return;
            long now = System.currentTimeMillis();
            if (d.over(now)) {
                end();
                return;
            }
            if (d.shown(now) >= (AdLayers.STUDY_MINUTES - 2) * 60000L && now - adAsked > 300000L) {   // a long session: the free version's one ad is made ready
                if (MonkAd.warm(StudyActivity.this)) adAsked = now;   // the ads library may still be starting: then again with the next tick
            }
            clock.setText(HallKit.clock((int) (d.shown(now) / 1000)));
            if (day != null) day.setText(ofDay());
            for (Object[] o : lit) ((TextView) o[0]).setText(HallKit.clock(sitting((CircleClient.Person) o[1])));
            if (now - asked > 60000L) others();
            if (d.running != null && !d.paused()) box.postDelayed(this, 1000 - d.shown(now) % 1000 + 5);
        }
    };

    static void open(Context c, String page) {
        c.startActivity(new Intent(c, StudyActivity.class).putExtra(EXTRA_PAGE, page));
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
        if (i != null) chosen = i.getStringExtra("choose");
        if (b != null) {
            at = b.getString("at", at);
            chosen = b.getString("chosen");
            minutes = b.getInt("minutes");
            look = b.getInt("look");
            ended = b.getInt("ended");
            endedAs = b.getString("endedAs", "");
            kept = b.getString("typed", "");
        }
        String title = page.equals(EXAMS) ? "Exam countdown" : page.equals(SYLLABUS) ? "Syllabus" : page.equals(SUBJECT) ? at : page.equals(REVISE) ? "Revision" : page.equals(TESTS) ? "Mock tests"
                : page.equals(TIME) ? "Study time" : page.equals(ADD) ? "Add topics" : "Study";
        View more = page.equals(SUBJECT) ? Kit.action(this, Glyph.MORE, "More", v -> subjectMenu()) : page.equals(TIMER) ? Kit.action(this, Glyph.CHART, "Study time", v -> open(this, TIME)) : null;
        f = Kit.frame(this, title, this::back, more);
        CircleKit.dock(f);
        if (page.equals(SUBJECT)) CircleKit.asTyped(f.title);
        box = f.body;
        Insets.pad(f.root);
        setContentView(f.root);
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
    }

    /** Topics that were typed and not added are not thrown away without a word. */
    private void back() {
        if (desk && isTimer() && d.running != null && !d.paused()) {   // the timer is not put aside: a pause or its end opens the phone
            say("Pause or finish to leave the timer.");
            return;
        }
        if (asking || typed == null || typed.getText().toString().trim().isEmpty()) {
            finish();
            return;
        }
        asking = true;
        new DBuilder(this).setTitle("Leave without adding?").setMessage("What you typed is not saved yet.").setPositiveButton("Keep writing", null)
                .setNegativeButton("Leave", (dl, w) -> finish()).setOnDismissListener(x -> asking = false).show();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        back();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("at", at);
        out.putString("chosen", chosen);
        out.putInt("minutes", minutes);
        out.putInt("look", look);
        out.putInt("ended", ended);
        out.putString("endedAs", endedAs);
        if (typed != null) out.putString("typed", typed.getText().toString());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (StudyStore.held(this)) startActivity(ZenActivity.intent(this));   // the hold has its own screen, without Pause or Finish
        out = false;
        if (isTimer()) {
            long gone = StudyStore.back(this);
            if (gone > 3000) say("The timer stopped while you were away.");
        }
        show();
        StrongMode.afterReturn(this);
    }

    boolean isTimer() {
        return page.equals(TIMER);
    }

    /**
     * The timer was left. With the two permissions the watcher knows what is in front and decides; without them the timer stops, unless the screen
     * went off, a call came, an allowed app was opened from here or another screen of the app (an alarm) is up.
     */
    @Override
    protected void onStop() {
        super.onStop();
        if (!isTimer() || out || isChangingConfigurations() || StudyLock.may(this)) return;
        final Context c = getApplicationContext();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (App.inFront()) return;
                android.os.PowerManager pm = c.getSystemService(android.os.PowerManager.class);
                android.app.KeyguardManager km = c.getSystemService(android.app.KeyguardManager.class);
                android.media.AudioManager am = c.getSystemService(android.media.AudioManager.class);
                if (pm != null && !pm.isInteractive() || km != null && km.isKeyguardLocked() || am != null && am.getMode() != android.media.AudioManager.MODE_NORMAL) return;
                StudyStore.leave(c);
            } catch (RuntimeException e) {
                CrashLog.note(c, "study left", e);
            }
        }, 900);
    }

    @Override
    protected void onPause() {
        super.onPause();
        box.removeCallbacks(tick);
    }

    private void show() {
        d = StudyStore.load(this);
        clock = null;
        day = null;
        with = null;
        box.removeCallbacks(tick);
        final int y = f.scroll.getScrollY();
        box.removeAllViews();
        if (!page.equals(SUBJECT) && !page.equals(ADD)) {
            f.foot.removeAllViews();
            f.foot.setVisibility(View.GONE);
        }
        if (y > 0) f.scroll.post(() -> f.scroll.scrollTo(0, y));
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
            case ADD: many(); break;
            default:
                desk(d.running != null);
                if (d.running != null) ended = 0;
                else if (ended == 0) {   // it ended while the screen was off
                    String[] run = StudyStore.ended(this);
                    if (run != null) well(Integer.parseInt(run[0]), run[1]);
                }
                if (ended > 0) ended();
                else if (d.running == null) begin();
                else timer();
        }
    }

    /** Every change goes into what is saved now, never into the copy this page was drawn from: that one may be old by the time a sheet is answered. */
    private void edit(java.util.function.Consumer<StudyData> change) {
        d = StudyStore.edit(this, change);
        show();
    }

    private void say(String text) {
        Lang.toast(this, text, android.widget.Toast.LENGTH_LONG).show();
    }

    /** The one main answer of a page, always in reach at its foot. */
    private void foot(int glyph, String label, Runnable act) {
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(CircleKit.answer(this, true, glyph, label, v -> act.run()), Ui.wide(this, 0));
    }

    private void empty(int glyph, int type, String title, String line) {
        CircleKit.empty(this, box, glyph, type, title, line, 8);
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

    /** A chip with the colour of its subject. */
    private View chip(String name, int type, boolean on, Runnable then) {
        LinearLayout c = Kit.line(this);
        c.setGravity(Gravity.CENTER);
        c.setMinimumHeight(Ui.dp(this, 48));
        int up = Ui.dp(this, 4);
        c.setBackground(new android.graphics.drawable.InsetDrawable(Ui.pressable(this, on ? CircleKit.ground(type) : Ui.SURFACE, on ? CircleKit.strong(type) : CircleKit.edge(), CircleKit.chipR(), Ui.RIPPLE), 0, up, 0, up));
        c.setPadding(Ui.dp(this, 12), up, Ui.dp(this, 14), up);
        View dot = new View(this);
        dot.setBackground(Ui.box(this, on ? CircleKit.ink(type) : CircleKit.strong(type), 0, 5));   // seen on its own colour too
        c.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 10), Ui.dp(this, 10)));
        TextView t = CircleKit.own(this, name, 14, on ? CircleKit.ink(type) : Ui.INK, true);
        t.setMaxLines(1);
        t.setMaxWidth(Ui.dp(this, 240));
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(t, Kit.start(this, -2, -2, 8));
        c.setSelected(on);
        c.setContentDescription(name);
        c.setOnClickListener(v -> then.run());
        return c;
    }

    private void begin() {
        final List<String> names = d.names();
        if (chosen == null) {
            List<Map.Entry<String, Integer>> last = d.bySubject(StudyStore.today() - 7, StudyStore.today());
            chosen = !last.isEmpty() ? last.get(0).getKey() : names.isEmpty() ? "" : names.get(0);
        }
        CircleKit.section(this, box, "What will you study?", null, 8);
        List<View> chips = new ArrayList<>();
        for (String n : names) chips.add(chip(n, CircleKit.subject(d, n), n.equals(chosen), () -> {
            chosen = n.equals(chosen) ? "" : n;
            show();
        }));
        chips.add(CircleKit.adder(this, Lang.tr("Add a subject"), v -> addSubject(name -> {
            chosen = name;
            show();
        })));
        box.addView(CircleKit.flow(this, chips, 34), Ui.wide(this, 8));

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
        CircleKit.section(this, box, "For how long?", null, 24);
        List<View> time = new ArrayList<>();
        for (int i = 0; i < m.size(); i++) {
            final int k = m.get(i);
            time.add(CircleKit.typed(this, says.get(i), k == minutes || k < 0 && minutes < 0, v -> {
                minutes = k;
                show();
            }));
        }
        box.addView(CircleKit.flow(this, time, 34), Ui.wide(this, 8));
        CircleKit.foot(this, box, "Your time is added up by subject. The names of your subjects stay on this phone.");
        ((LinearLayout.LayoutParams) box.getChildAt(box.getChildCount() - 1).getLayoutParams()).topMargin = Ui.dp(this, 20);
        today();
        foot(Glyph.GO, "Start studying", () -> {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 7);
            StudyStore.start(this, chosen, Math.abs(minutes));
            minutes = 0;
            show();
        });
    }

    /** Starts at once with a subject and shows the timer: the play button of a subject on the Groups tab. */
    static void start(Context c, String subject) {
        StudyStore.start(c, subject, 0);
        open(c, TIMER);
    }

    /** The page turns dark while the timer runs, in every theme, and gets its own look back after it. */
    private void desk(boolean on) {
        if (on == desk) return;
        desk = on;
        f.bar.setVisibility(on ? View.GONE : View.VISIBLE);
        f.root.setBackground(on ? new android.graphics.drawable.ColorDrawable(NIGHT) : null);
        Insets.bars(this, !on && !Ui.night);
        ((View) f.root.getTag()).setBackgroundColor(on ? 0x24FFFFFF : Ui.LINE);
        f.foot.setPadding(Ui.dp(this, on ? 20 : 16), Ui.dp(this, 8), Ui.dp(this, on ? 20 : 16), Ui.dp(this, on ? 24 : 12));
        box.setPadding(Ui.dp(this, on ? 20 : 16), Ui.dp(this, on ? 28 : 4), Ui.dp(this, on ? 20 : 16), Ui.dp(this, on ? 16 : 24));
    }

    private static final int NIGHT = 0xFF111318, CARD = 0xFF1D2027, CHALK = 0xFFE3E2E9, DIM = 0xFFC4C6D0, SKY = 0xFFA9C7FF;

    private String ofDay() {
        int today = StudyCount.mine(d, StudyCount.runDay(d), StudyCount.runDay(d));
        return Lang.tr("Today") + " " + HallKit.clock(today) + " " + Lang.tr("of " + CircleRules.span(d.dayGoal));
    }

    private LinearLayout plate(float top) {
        LinearLayout c = Kit.column(this);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        c.setBackground(Ui.box(this, CARD, 0, 20));
        box.addView(c, Ui.wide(this, top));
        return c;
    }

    private View wide(int glyph, String label, int fill, int ink, Runnable act) {
        LinearLayout b = Kit.line(this);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(Ui.dp(this, 52));
        b.setBackground(Ui.pressable(this, fill, 0, 26, 0x30FFFFFF));
        if (glyph >= 0) b.addView(new Glyph(this, glyph, ink), new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
        TextView t = Ui.label(this, label, 15, ink, true);
        t.setGravity(Gravity.CENTER);
        b.addView(t, Kit.start(this, -2, -2, glyph >= 0 ? 8 : 0));
        b.setContentDescription(Lang.tr(label));
        b.setOnClickListener(v -> act.run());
        Ui.springy(b);
        return b;
    }

    /** The desk: the subject, the lamp with the time in its light, what is locked, who studies too, and two buttons. */
    private void timer() {
        LinearLayout top = Kit.column(this);
        top.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView s = CircleKit.own(this, d.running.isEmpty() ? Lang.tr("Study") : d.running, 15, 0xFFD6E3FF, true);
        s.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        s.setGravity(Gravity.CENTER);
        s.setMaxLines(1);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        s.setMinHeight(Ui.dp(this, 36));
        s.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        s.setBackground(Ui.box(this, 0xFF284777, 0, 18));
        top.addView(s, new LinearLayout.LayoutParams(-2, -2));
        box.addView(top, Ui.wide(this, 0));

        android.widget.FrameLayout r = new android.widget.FrameLayout(this);
        HallKit.Desk lamp = new HallKit.Desk(this);
        lamp.lit = !d.paused();
        r.addView(lamp, new android.widget.FrameLayout.LayoutParams(-1, -2));
        LinearLayout c = Kit.column(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        float room = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density - 40;
        clock = HallKit.figures(this, "", Math.min(70, room / 5f), 0xFFFFFFFF);
        clock.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        c.addView(clock, Ui.wide(this, 0));
        day = CircleKit.own(this, ofDay(), 15, 0xFFD9D2BA, false);
        day.setFontFeatureSettings("tnum");
        day.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        c.addView(day, Ui.wide(this, 6));
        String more = d.paused() ? Lang.tr("Paused") : d.goal > 0 ? Lang.tr("Until") + " " + CircleLive.clock(this, d.endsAt()) : "";
        if (!more.isEmpty()) {
            TextView u = CircleKit.own(this, more, 15, d.paused() ? 0xFFF0C048 : 0xFFD9D2BA, d.paused());
            u.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            c.addView(u, Ui.wide(this, 4));
        }
        android.widget.FrameLayout.LayoutParams at = new android.widget.FrameLayout.LayoutParams(-1, -2);
        at.topMargin = Ui.dp(this, 166);
        r.addView(c, at);
        box.addView(r, Ui.wide(this, 14));
        picture(r, lamp, at);
        with = Kit.column(this);
        box.addView(with, Ui.wide(this, 6));
        company();
        looks();
        hold();

        apps();

        LinearLayout two = Kit.line(this);
        two.addView(wide(d.paused() ? Glyph.GO : Glyph.HOLD, d.paused() ? "Go on" : "Pause", 0xFF33415C, CHALK, () -> {
            StudyStore.pause(this, !d.paused());
            show();
        }), Kit.grow());
        LinearLayout.LayoutParams lp = Kit.grow();
        lp.setMarginStart(Ui.dp(this, 10));
        two.addView(wide(-1, "Finish", SKY, 0xFF00315F, this::end), lp);
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(two, Ui.wide(this, 0));
        tick.run();
    }

    /** Hourglass and candle stand where the lamp is, with the time under them; they need a set time. */
    private void picture(android.widget.FrameLayout r, View lamp, android.widget.FrameLayout.LayoutParams at) {
        int look = StudyStore.look(this);
        if (look == ZenRules.VIS_TIMER || d.goal <= 0) return;
        r.removeView(lamp);
        ZenViews.Base v = (ZenViews.Base) ZenViews.create(this, look);
        long shown = d.shown(System.currentTimeMillis()), from = ZenClock.now(this) - shown;
        v.setSpan(from, from + d.goal * 60000L);
        if (d.paused()) v.setFixed(Math.min(1f, shown / (d.goal * 60000f)));
        r.addView(v, 0, new android.widget.FrameLayout.LayoutParams(-1, Ui.dp(this, 240)));
        at.topMargin = Ui.dp(this, 246);
    }

    private void looks() {
        box.addView(Ui.label(this, "Look", 15, CHALK, true), Ui.wide(this, 14));
        LinearLayout seg = Kit.line(this);
        seg.setBackground(Ui.box(this, CARD, 0, 28));
        int in = Ui.dp(this, 4), now = StudyStore.look(this);
        seg.setPadding(in, in, in, in);
        for (int i = 0; i < ZenRules.VIS_NAMES.length; i++) {
            final int vis = i;
            TextView t = Ui.label(this, ZenRules.VIS_NAMES[i], 14, i == now ? 0xFF2A1800 : CHALK, true);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(this, 48));
            if (i == now) t.setBackground(Ui.box(this, 0xFFFFB454, 0, 24));
            t.setSelected(i == now);
            t.setOnClickListener(v -> {
                StudyStore.look(this, vis);
                show();
            });
            seg.addView(t, Kit.grow());
        }
        box.addView(seg, Ui.wide(this, 8));
        if (now != ZenRules.VIS_TIMER && d.goal <= 0) box.addView(Ui.label(this, "Set a time to see this look.", 13, DIM, false), Ui.wide(this, 8));
    }

    /** What may be opened while the timer runs, each a tap away, and nothing else. */
    private void apps() {
        LinearLayout l = plate(10), row = Kit.line(this);
        l.setPadding(l.getPaddingLeft(), Ui.dp(this, 8), l.getPaddingRight(), Ui.dp(this, 8));
        final boolean may = StudyLock.may(this), strict = Strict.allNow(this);
        final List<String> all = new ArrayList<>(StudyLock.allowed(this));
        java.util.Collections.sort(all);
        row.addView(new Glyph(this, may ? Glyph.LOCK : Glyph.UNLOCK, CHALK), new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        LinearLayout w = Kit.column(this);
        w.addView(Ui.label(this, d.paused() ? "Other apps are open while you pause" : "Only this timer and your allowed apps", 15, CHALK, false), Ui.wide(this, 0));
        w.addView(Ui.label(this, !may ? "Two permissions are needed to send you back from other apps" : strict ? "Disciple mode: no app is allowed, calls still work" : "Leave it, and the timer stops. Calls always work.", 13, DIM, false), Ui.wide(this, 1));
        row.addView(w, CircleKit.after(this, 12));
        TextView change = Ui.label(this, may ? "Change" : "Allow", 14, SKY, true);
        change.setGravity(Gravity.CENTER);
        change.setMinHeight(Ui.dp(this, 48));
        change.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 4), 0);
        change.setOnClickListener(v -> {
            if (may) allow();
            else StudyLock.ask(this);
        });
        row.addView(change, Kit.start(this, -2, -2, 8));
        l.addView(row, Ui.wide(this, 0));
        if (strict || all.isEmpty()) return;
        android.widget.HorizontalScrollView s = new android.widget.HorizontalScrollView(this);
        s.setHorizontalScrollBarEnabled(false);
        LinearLayout icons = Kit.line(this);
        android.content.pm.PackageManager pm = getPackageManager();
        for (final String pkg : all) {
            final Intent go = pm.getLaunchIntentForPackage(pkg);
            if (go == null) continue;
            try {
                android.widget.ImageView i = new android.widget.ImageView(this);
                i.setImageDrawable(pm.getApplicationIcon(pkg));
                i.setContentDescription(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
                int in = Ui.dp(this, 5);
                i.setPadding(in, in, in, in);
                i.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 14, 0x30FFFFFF));
                i.setOnClickListener(v -> {
                    out = true;
                    try {
                        startActivity(go);
                    } catch (RuntimeException e) {
                        out = false;
                        say("That app could not be opened.");
                    }
                });
                icons.addView(i, Kit.start(this, Ui.dp(this, 50), Ui.dp(this, 50), icons.getChildCount() == 0 ? 0 : 6));
            } catch (android.content.pm.PackageManager.NameNotFoundException gone) {
                // the app was removed from the phone since it was allowed
            }
        }
        if (icons.getChildCount() == 0) return;
        s.addView(icons);
        l.addView(s, Ui.wide(this, 6));
    }

    /** The switch that holds the whole phone in Monk mode for a time that is picked, 3 hours at most. */
    private void hold() {
        LinearLayout l = plate(10);
        android.widget.Switch s = Ui.toggle(this, "Monk hold", false, null);
        s.setTextColor(CHALK);
        l.addView(s, Ui.wide(this, 0));
        l.addView(Ui.label(this, "Only calls work", 13, DIM, false), Ui.wide(this, 2));
        l.addView(Ui.label(this, d.paused() ? "Go on to use it" : "You pick the time, 3 hours at most", 13, DIM, false), Ui.wide(this, 1));
        s.setEnabled(!d.paused());
        s.setOnCheckedChangeListener((b, on) -> {
            if (!on) return;
            b.setChecked(false);
            askHold();
        });
    }

    /** First for how long, then whether it is really meant. */
    private void askHold() {
        if (!StudyLock.may(this)) {
            StrongMode.askBoth(this);
            return;
        }
        if (!ZenGate.mayStartNow(this)) {
            say("A new Monk mode can start 10 minutes after the last one ends.");
            return;
        }
        final long now = System.currentTimeMillis();
        final int left = d.goal > 0 ? (int) ((d.endsAt() - now + 59999) / 60000) : 0;
        final List<Integer> m = new ArrayList<>();
        final List<String> says = new ArrayList<>();
        if (left > 0 && left <= MonkPlan.RUN_MAX) {
            m.add(left);
            says.add(Lang.tr("Until this timer ends") + ", " + CircleLive.clock(this, d.endsAt()));
        }
        for (int x : new int[]{25, 50, 90, 120, MonkPlan.RUN_MAX}) if (x != left && d.shown(now) / 60000 + x <= StudyData.MOST_RUN) {
            m.add(x);
            says.add(Lang.tr(x + " minutes"));
        }
        DBuilder b = new DBuilder(this);
        b.setMenu(says.toArray(new String[0]), -1, (dl, i) -> sureHold(m.get(i)));
        b.setTitle("Hold the phone for how long?").setNegativeButton("Not now", null).show();
    }

    private void sureHold(final int m) {
        long end = System.currentTimeMillis() + m * 60000L;
        new DBuilder(this).setTitle("Start Monk mode?")
                .setMessage(Lang.tr("Until") + " " + CircleLive.clock(this, end) + "\n\n" + Lang.tr("There is no way out before then, and no Pause. Calls and emergency calls always work.") + " " + Lang.tr("Monk mode never lasts more than 3 hours."))
                .setPositiveButton("Start", (x, y) -> {
                    if (StudyStore.hold(this, m)) startActivity(ZenActivity.intent(this));
                    else show();
                }).setNegativeButton("Not now", null).show();
    }

    /** The time under each lit lamp, with the person it belongs to; it counts up while the timer is looked at. */
    private final List<Object[]> lit = new ArrayList<>();
    private String group = "";
    private long readAt;

    private int sitting(CircleClient.Person p) {
        if (p.me) return (int) (d.shown(System.currentTimeMillis()) / 1000);
        return p.secs + (int) ((System.currentTimeMillis() - readAt) / 1000);
    }

    /** The people of a group at their places, each with a lamp and the time of now or of today: one's own first, then those who study. Nothing without a group. */
    /** Who studies too, from the group with the most lamps lit. Nothing without a group. */
    private void company() {
        if (with == null) return;
        with.removeAllViews();
        lit.clear();
        final List<CircleClient.Circle> mine = CircleStore.circles(this);
        if (mine.isEmpty()) return;
        CircleClient.Circle at = null;
        if (group.isEmpty()) group = Store.prefs(this).getString("study_group", "");
        for (CircleClient.Circle c : mine) if (c.id.equals(group)) at = c;
        if (at == null) for (CircleClient.Circle c : mine) if (at == null || c.live > at.live) at = c;
        group = at.id;
        LinearLayout h = Kit.line(this);
        h.setMinimumHeight(Ui.dp(this, 48));
        h.addView(CircleKit.own(this, at.name, 15, CHALK, true), Kit.grow());
        CircleClient.Open all = CircleScreen.SEEN.get(at.id);
        if (mine.size() > 1) {
            TextView other = Ui.label(this, "Other group", 14, SKY, true);
            other.setGravity(Gravity.CENTER);
            other.setMinHeight(Ui.dp(this, 48));
            other.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 4), 0);
            other.setOnClickListener(v -> {
                String[] names = new String[mine.size()];
                int now = -1;
                for (int i = 0; i < names.length; i++) {
                    names[i] = mine.get(i).name;
                    if (mine.get(i).id.equals(group)) now = i;
                }
                DBuilder b = new DBuilder(this);
                b.setMenu(names, now, (dl, i) -> {
                    group = mine.get(i).id;
                    Store.prefs(this).edit().putString("study_group", group).apply();
                    company();
                    others();
                });
                b.setTitle("Whose lamps do you want to see?").setNegativeButton("Cancel", null).show();
            });
            h.addView(other, Kit.start(this, -2, -2, 8));
        }
        with.addView(h, Ui.wide(this, 0));
        if (all == null) return;   // it is being read
        readAt = all.at;
        List<CircleClient.Person> who = new ArrayList<>(all.mentors);
        who.addAll(all.people);
        for (CircleClient.Person p : who) if (p.me) p.live = d.paused() ? "break" : "study";
        who.sort((x, y) -> x.me != y.me ? x.me ? -1 : 1 : HallKit.state(x) != HallKit.state(y) ? HallKit.state(x) - HallKit.state(y) : HallKit.state(x) == HallKit.LIT ? y.secs - x.secs : y.day - x.day);
        List<View> cells = new ArrayList<>();
        for (CircleClient.Person p : who) if (cells.size() < 40) cells.add(seat(p));
        CircleKit.grid(this, with, cells, 4, 8);
    }

    /** One place on the dark desk: a lit lamp, a cup on a break, or a dark lamp. */
    private View seat(CircleClient.Person p) {
        int s = HallKit.state(p);
        LinearLayout t = Kit.column(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        Glyph g = new Glyph(this, s == HallKit.REST ? Glyph.CUP : Glyph.LAMP, s == HallKit.LIT ? 0xFFFFE08D : s == HallKit.REST ? 0xFFFFB782 : 0xFF9AA0AE);
        int in = Ui.dp(this, 12);
        g.setPadding(in, in, in, in);
        g.setBackground(Ui.box(this, s == HallKit.LIT ? 0xFF5B4300 : s == HallKit.REST ? 0xFF4F2A12 : 0xFF2A2E37, 0, 16));
        t.addView(g, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        String under = s == HallKit.LIT ? HallKit.clock(sitting(p)) : s == HallKit.REST ? Lang.tr("On a break") : p.day > 0 ? Lang.tr(HallKit.hm(p.day) + " today") : Lang.tr(p.day < 0 ? "Not shared" : "Not yet");
        TextView n = CircleKit.own(this, CircleKit.brief(p), 13, CHALK, true), u = CircleKit.own(this, under, 12, s == HallKit.LIT ? 0xFFFFE08D : DIM, false);
        u.setFontFeatureSettings("tnum");
        for (TextView v : new TextView[]{n, u}) {
            v.setSingleLine(true);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            v.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        }
        t.addView(n, Ui.wide(this, 6));
        t.addView(u, Ui.wide(this, 0));
        if (s == HallKit.LIT) lit.add(new Object[]{u, p});
        return t;
    }

    /** The people of the group are read now and then while the timer is looked at: all of them the first time, then only who studies now. */
    private void others() {
        asked = System.currentTimeMillis();
        if (group.isEmpty() || CircleStore.circles(this).isEmpty()) return;
        final String id = group;
        final CircleClient.Open was = CircleScreen.SEEN.get(id);
        CircleStore.ask(this, api -> api.call(was == null ? "open" : "now", "circle", id, "sig", was == null ? "" : was.mark), r -> {
            if (!r.ok) return;
            if (was == null) CircleScreen.SEEN.put(id, new CircleClient.Open(r));
            else was.live(r);
            if (r.yes("same")) return;   // the clocks run by themselves
            company();
        });
    }

    private void allow() {
        final Context c = getApplicationContext();
        new Thread(() -> {
            List<AppEntry> apps = new AppSource(c).load();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                java.util.Map<String, String> by = new java.util.LinkedHashMap<>();
                for (AppEntry e : apps) if (!AppKey.pkg(e.key).equals(getPackageName())) by.putIfAbsent(AppKey.pkg(e.key), e.shown());
                final List<String> keys = new ArrayList<>(by.keySet());
                final java.util.Set<String> now = StudyLock.allowed(this);
                final boolean[] on = new boolean[keys.size()];
                for (int i = 0; i < on.length; i++) on[i] = now.contains(keys.get(i));
                DBuilder b = new DBuilder(this);
                b.setAppChoices(by.values().toArray(new String[0]), on, (x, i, yes) -> on[i] = yes);
                b.setTitle("Which apps do you need to study?").setNegativeButton("Cancel", null).setPositiveButton("Save", (x, y) -> {
                    java.util.Set<String> pick = new java.util.HashSet<>();
                    for (int i = 0; i < on.length && pick.size() < StudyLock.MOST_APPS; i++) if (on[i]) pick.add(keys.get(i));
                    StudyLock.allow(this, pick);
                    show();
                }).show();
            });
        }, "study-apps").start();
    }

    /** The timer is over: by a tap, or because its time is up. */
    private void end() {
        StudyStore.finish(this);
        String[] run = StudyStore.ended(this);   // the bell of a set time may have ended it a moment before this screen did
        int min = run == null ? 0 : Integer.parseInt(run[0]);
        chosen = null;
        if (run != null && well(min, run[1])) {
            show();
            return;
        }
        say(min > 0 ? Lang.tr("Well done") + ". " + Lang.tr(CircleRules.span(min)) : Lang.tr("Less than a minute is not counted."));
        show();
    }

    /** After a long session the free version says "Well done" on a page of its own; its button leads to the result, with one short ad between them. */
    private boolean well(int min, String of) {
        if (!MonkAd.afterStudy(this, min)) return false;
        ended = min;
        endedAs = of;
        return true;
    }

    private void ended() {
        LinearLayout c = Kit.column(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(Ui.dp(this, 8), Ui.dp(this, 56), Ui.dp(this, 8), Ui.dp(this, 24));
        c.addView(CircleKit.icon(this, Glyph.LAMP, Looks.MEAL, 80));
        TextView t = Ui.display(this, "Well done.", 30, Ui.INK), h = CircleKit.own(this, Lang.tr(CircleRules.span(ended)), 22, Ui.TEAL_DARK, true), s = CircleKit.own(this, endedAs, 16, Ui.MUTED, false);
        if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        t.setGravity(Gravity.CENTER);
        h.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        s.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        s.setMaxLines(2);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(t, Ui.wide(this, 24));
        c.addView(h, Ui.wide(this, 10));
        if (!endedAs.isEmpty()) c.addView(s, Ui.wide(this, 4));
        box.addView(c, Ui.wide(this, 0));
        foot(Glyph.CHART, "See my result", () -> {
            if (ended == 0) return;   // tapped twice
            ended = 0;
            MonkAd.show(this, () -> {
                if (isFinishing() || isDestroyed()) return;
                open(this, TIME);
                show();
            });
        });
        final TextView ad = Ui.label(this, "A short ad comes first. Pro has no ads.", 12, Ui.MUTED, false);
        ad.setGravity(Gravity.CENTER);
        f.foot.addView(ad, Ui.wide(this, 8));
        final Runnable look = new Runnable() {   // said only when there is one
            @Override
            public void run() {
                boolean there = MonkAd.ready(StudyActivity.this);
                ad.setVisibility(there ? View.VISIBLE : View.INVISIBLE);
                if (!there && ad.isAttachedToWindow()) ad.postDelayed(this, 300);
            }
        };
        ad.post(look);
    }

    private void today() {
        long t = StudyStore.today();
        List<Map.Entry<String, Integer>> by = d.bySubject(t, t);
        if (by.isEmpty()) return;
        CircleKit.section(this, box, "Today", CircleKit.own(this, Lang.tr(CircleRules.span(d.minutes(t, t))), 16, Ui.INK, true), 28);
        bars(CircleKit.card(this, box, 8), by);
    }

    /** Each subject in its colour with its time, the longest bar for the most. */
    private void bars(LinearLayout c, List<Map.Entry<String, Integer>> by) {
        int top = by.isEmpty() ? 1 : Math.max(1, by.get(0).getValue());
        boolean first = c.getChildCount() == 0;
        for (Map.Entry<String, Integer> e : by) {
            int type = CircleKit.subject(d, e.getKey());
            LinearLayout r = Kit.line(this);
            r.addView(CircleKit.own(this, e.getKey().isEmpty() ? Lang.tr("No subject") : e.getKey(), 15, Ui.INK, true), Kit.grow());
            r.addView(CircleKit.own(this, Lang.tr(CircleRules.span(e.getValue())), 14, Ui.MUTED, false), Kit.start(this, -2, -2, 12));
            c.addView(r, Ui.wide(this, first ? 0 : 16));
            c.addView(new CircleDraw.Bar(this, e.getValue() / (float) top, CircleKit.strong(type), CircleKit.trace(type)), Ui.wide(this, 6));
            first = false;
        }
    }

    // ------------------------------------------------------------------ the time by subject

    private void time() {
        long t = StudyStore.today();
        int day = LocalDate.ofEpochDay(t).getDayOfWeek().getValue() - 1;
        long monday = t - day;
        int[] v = new int[7];
        String[] says = new String[7];
        int top = Math.max(60, d.dayGoal);
        for (int i = 0; i < 7; i++) {
            v[i] = d.minutes(monday + i, monday + i);
            says[i] = HallKit.brief(v[i]);
            top = Math.max(top, v[i]);
        }
        LinearLayout c = CircleKit.card(this, box, 8);
        LinearLayout three = Kit.line(this);
        CircleKit.number(this, three, Lang.tr(CircleRules.span(d.minutes(t, t))), "Today");
        CircleKit.number(this, three, Lang.tr(CircleRules.span(d.minutes(monday, t))), "This week");
        CircleKit.number(this, three, String.valueOf(d.streak(t)), "Days in a row");
        c.addView(three, Ui.wide(this, 0));
        CircleDraw.Columns cols = new CircleDraw.Columns(this, v, top, day, 0, CircleKit.days(), 160);
        cols.says = says;
        c.addView(cols, Ui.wide(this, 20));

        LinearLayout l = CircleKit.list(this, box, 12);
        CircleKit.tap(this, l, CircleKit.icon(this, Glyph.TARGET, Looks.EXERCISE), Lang.tr("Daily goal"), Lang.tr("What the ring on the Groups tab counts to"), CircleKit.own(this, Lang.tr(CircleRules.span(d.dayGoal)), 16, Ui.INK, true), this::goal);

        List<Map.Entry<String, Integer>> by = d.bySubject(look == 0 ? monday : t - 29, t);
        CircleKit.section(this, box, "Time by subject", null, 28);
        box.addView(CircleKit.two(this, "This week", "Last 30 days", look, i -> {
            look = i;
            show();
        }), Ui.wide(this, 8));
        c = CircleKit.card(this, box, 12);
        if (by.isEmpty()) c.addView(Ui.label(this, "Nothing yet. Start studying, and your time shows here.", 15, Ui.MUTED, false), Ui.wide(this, 0));
        else bars(c, by);
        foot(Glyph.GO, d.running == null ? "Start studying" : "Open the timer", () -> open(this, TIMER));
    }

    private void goal() {
        final int[] m = {60, 120, 180, 240, 300, 360, 420, 480, 600, 720};
        String[] names = new String[m.length];
        int at = -1;
        for (int i = 0; i < m.length; i++) {
            names[i] = Lang.tr(m[i] == 60 ? "1 hour" : m[i] / 60 + " hours");
            if (m[i] == d.dayGoal) at = i;
        }
        DBuilder b = new DBuilder(this);
        b.setMenu(names, at, (dl, i) -> edit(x -> x.dayGoal = m[i]));
        b.setTitle("How long do you want to study each day?").setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ exams

    private static String left(int days) {
        return Lang.tr(days == 0 ? "Today" : days == 1 ? "Tomorrow" : days + " days left");
    }

    private void exams() {
        long t = StudyStore.date();
        List<StudyData.Exam> all = new ArrayList<>(d.exams);
        all.sort((a, b) -> (a.day < t) != (b.day < t) ? a.day < t ? 1 : -1 : Long.compare(a.day, b.day));
        if (all.isEmpty()) empty(Glyph.CALENDAR, Looks.MEAL, "How many days are left?", "Add your exam and its date. The days left show on the Groups tab.");
        else if (all.get(0).day >= t) {   // the next one is what this page is for
            StudyData.Exam e = all.remove(0);
            int days = (int) (e.day - t);
            LinearLayout c = CircleKit.card(this, box, 8);
            c.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 22));
            c.setBackground(Ui.pressable(this, CircleKit.ground(Looks.MEAL), 0, Kit.cardR(), Ui.RIPPLE));
            c.addView(CircleKit.own(this, e.name, 18, CircleKit.ink(Looks.MEAL), true), Ui.wide(this, 0));
            LinearLayout r = Kit.line(this);
            r.setBaselineAligned(true);
            r.setGravity(Gravity.NO_GRAVITY);
            TextView big = Ui.display(this, "", days == 0 ? 48 : 72, CircleKit.ink(Looks.MEAL));
            CircleKit.asTyped(big);
            big.setText(days == 0 ? Lang.tr("Today") : String.valueOf(days));
            big.setIncludeFontPadding(false);
            r.addView(big, new LinearLayout.LayoutParams(-2, -2));
            if (days > 0) r.addView(CircleKit.own(this, Lang.tr(days == 1 ? "day left" : "days left"), 20, CircleKit.ink(Looks.MEAL), false), CircleKit.after(this, 10));
            c.addView(r, Ui.wide(this, 10));
            c.addView(CircleKit.own(this, CircleKit.date(LocalDate.ofEpochDay(e.day).toString(), "EEEE, d MMMM yyyy"), 15, CircleKit.ink(Looks.MEAL), false), Ui.wide(this, 6));
            c.setOnClickListener(v -> examMenu(e));
        }
        if (!all.isEmpty()) {
            LinearLayout l = CircleKit.list(this, box, 12);
            for (StudyData.Exam e : all) CircleKit.tap(this, l, CircleKit.icon(this, e.day < t ? Glyph.CHECK_ROUND : Glyph.CALENDAR, e.day < t ? Looks.REST : Looks.MEAL), e.name, CircleKit.date(LocalDate.ofEpochDay(e.day).toString(), "EEEE, d MMMM yyyy"),
                    CircleKit.own(this, e.day < t ? Lang.tr("Over") : left((int) (e.day - t)), 14, e.day < t ? Ui.MUTED : Ui.INK, e.day >= t), () -> examMenu(e));
        }
        if (d.exams.size() < 20) foot(Glyph.PLUS, "Add an exam", () -> exam(null));
    }

    private void examMenu(StudyData.Exam e) {
        new DBuilder(this).setTitle(e.name).setItems(new String[]{"Change", "Delete"}, (dl, i) -> {
            if (i == 0) exam(e);
            else edit(x -> x.exams.remove(x.exam(e)));
        }).show();
    }

    /** Name and date in one sheet. */
    private void exam(final StudyData.Exam old) {
        final long t = StudyStore.date(), first = old == null ? 0 : old.day;
        final long[] day = {first};
        LinearLayout in = CircleKit.sheet(this);
        final EditText name = CircleKit.field(this, "Name of the exam", old == null ? "" : old.name, StudyData.NAME, false);
        in.addView(name, Ui.wide(this, 4));
        final TextView[] when = new TextView[1];
        when[0] = CircleKit.small(this, day[0] == 0 ? Lang.tr("Choose the date") : date(day[0]), v -> pickDay(day[0] == 0 ? t + 30 : Math.max(t, day[0]), t, 0, x -> {
            day[0] = x;
            when[0].setText(date(x));
        }));
        CircleKit.asTyped(when[0]);
        when[0].setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        LinearLayout r = Kit.line(this);
        r.addView(Ui.label(this, "Date", 16, Ui.INK, false), Kit.grow());
        r.addView(when[0]);
        in.addView(r, Ui.wide(this, 10));
        TextView wrong = CircleKit.wrong(this, in);
        CircleKit.stay(new DBuilder(this).setTitle(old == null ? "Add an exam" : "Change").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Save", null).show(), wrong, () -> {
            String n = StudyData.clean(name.getText().toString());
            if (n.isEmpty()) return "Type the name of the exam.";
            if (day[0] == 0) return "Choose the date of the exam.";
            edit(x -> {
                StudyData.Exam e = old == null ? null : x.exam(old);
                if (e != null) x.exams.remove(e);
                x.exams.add(new StudyData.Exam(n, day[0]));
            });
            return null;
        });
        if (old == null) CircleKit.keyboard(name);
    }

    // ------------------------------------------------------------------ syllabus

    /** {@code then} gets the name of the subject, also when it was there already. */
    private void addSubject(java.util.function.Consumer<String> then) {
        CircleKit.ask(this, "Add a subject", null, "Subject", "", StudyData.NAME, false, "Add", s -> {
            final String[] made = new String[1];
            d = StudyStore.edit(this, x -> {
                StudyData.Subject n = x.addSubject(s);
                if (n != null) made[0] = n.name;
            });
            if (made[0] == null) return "You have the most subjects there can be. Delete one first.";
            show();
            then.accept(made[0]);
            return null;
        });
    }

    private void openSubject(String name, String on) {
        startActivity(new Intent(this, StudyActivity.class).putExtra(EXTRA_PAGE, on).putExtra(EXTRA_SUBJECT, name));
    }

    private static String count(int done, int all) {
        return Lang.tr(all == 0 ? "No topics yet" : done + " of " + all + " topics done");
    }

    private void syllabus() {
        if (d.subjects.isEmpty()) empty(Glyph.CHECKLIST, Looks.EXERCISE, "See how much is done", "Add your subjects, then the topics of each one. Tick a topic when you finish it.");
        else {
            int[] p = d.progress();
            LinearLayout c = CircleKit.card(this, box, 8);
            LinearLayout r = Kit.line(this);
            r.addView(new CircleDraw.Ring(this, p[1] == 0 ? 0 : p[0] / (float) p[1], CircleDraw.full(), CircleDraw.pale(), 96, 10, p[1] == 0 ? "0%" : p[0] * 100 / p[1] + "%", ""));
            LinearLayout w = Kit.column(this);
            w.addView(Ui.label(this, "All subjects", 20, Ui.INK, true), Ui.wide(this, 0));
            w.addView(CircleKit.own(this, count(p[0], p[1]), 15, Ui.MUTED, false), Ui.wide(this, 4));
            r.addView(w, CircleKit.after(this, 20));
            c.addView(r, Ui.wide(this, 0));
            LinearLayout l = CircleKit.list(this, box, 12);
            for (StudyData.Subject s : d.subjects) {
                int type = CircleKit.subject(d, s.name), all = s.topics.size();
                LinearLayout row = CircleKit.tap(this, l, CircleKit.tile(this, s.name, type, 40), s.name, count(s.doneCount(), all), all == 0 ? CircleKit.small(this, "Add", v -> openSubject(s.name, ADD))
                        : CircleKit.own(this, s.doneCount() * 100 / all + "%", 16, Ui.INK, true), () -> openSubject(s.name, SUBJECT));
                if (all > 0) ((LinearLayout) row.getChildAt(1)).addView(new CircleDraw.Bar(this, s.doneCount() / (float) all, CircleKit.strong(type), CircleKit.trace(type), 6), Ui.wide(this, 8));
                row.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
            }
        }
        foot(Glyph.PLUS, "Add a subject", () -> addSubject(n -> openSubject(n, d.subject(n) == null || d.subject(n).topics.isEmpty() ? ADD : SUBJECT)));
    }

    /** Adds what was typed or pasted and says what came of it; false when there was nothing new in it. */
    private boolean add(String text, boolean quiet) {
        final List<String> all = StudyData.topicsIn(text);
        if (all.isEmpty()) {
            say("Write a topic first.");
            return false;
        }
        final int[] n = new int[2];
        d = StudyStore.edit(this, x -> {
            StudyData.Subject s = x.addSubject(at);
            if (s == null) return;
            n[1] = StudyData.fresh(s, all).size();
            n[0] = StudyData.addTopics(s, text);
        });
        String done = Lang.tr(n[0] == 1 ? "1 topic added" : n[0] + " topics added");
        if (n[0] < n[1]) say(done + ". " + Lang.tr("A subject holds up to " + StudyData.MOST_TOPICS + " topics."));
        else if (n[0] == 0) say(all.size() == 1 ? "This topic is in your list already." : "These topics are in your list already.");
        else if (n[0] < all.size()) say(done + ". " + Lang.tr("The others were in your list already."));
        else if (!quiet || n[0] > 1) say(done);
        return n[0] > 0;
    }

    /** One line at the foot of a subject: type, tap the plus, type the next one. A list that is pasted here is taken apart as well. */
    private void quick() {
        if (typed != null) return;
        typed = CircleKit.lines(this, "Add a topic", 60000, 1);
        typed.setId(android.R.id.edit);
        typed.setMinLines(1);
        typed.setMaxLines(4);
        typed.setRawInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);   // Enter adds, and pasted lines stay lines
        typed.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        typed.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        typed.setBackground(Ui.box(this, Ui.SURFACE, CircleDraw.faint(), 28));
        typed.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 12));
        typed.setText(kept);
        Runnable go = () -> {
            if (add(typed.getText().toString(), true)) {   // the new topic is seen in the list, that says enough
                typed.setText("");
                look = 0;
                most = StudyData.MOST_TOPICS;
                show();
                box.postDelayed(() -> f.scroll.smoothScrollTo(0, box.getHeight()), 80);
            }
        };
        typed.setOnEditorActionListener((v, act, ev) -> {
            if (act != android.view.inputmethod.EditorInfo.IME_ACTION_DONE && (ev == null || ev.getAction() != android.view.KeyEvent.ACTION_DOWN)) return false;
            go.run();
            return true;
        });
        LinearLayout r = Kit.line(this);
        r.addView(typed, Kit.grow());
        Glyph g = new Glyph(this, Glyph.PLUS, Ui.BTN_INK);
        int in = Ui.dp(this, 16);
        g.setPadding(in, in, in, in);
        g.setBackground(Ui.pressable(this, Ui.BTN, 0, CircleKit.chipR() + 2, Ui.RIPPLE));
        g.setContentDescription(Lang.tr("Add"));
        g.setFocusable(true);
        g.setOnClickListener(v -> go.run());
        r.addView(g, Kit.start(this, Ui.dp(this, 54), Ui.dp(this, 54), 10));
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(r, Ui.wide(this, 0));
    }

    /** A whole syllabus at once, with what the app understands of it before anything is added. */
    private void many() {
        CircleKit.asTyped(box);
        if (typed == null) {
            typed = CircleKit.lines(this, "One topic on each line", 60000, 8);
            typed.setMaxLines(14);
            typed.setId(android.R.id.edit);
            typed.setText(kept);
            final LinearLayout go = Kit.column(this);
            f.foot.addView(go, Ui.wide(this, 0));
            f.foot.setVisibility(View.VISIBLE);
            final TextView found = CircleKit.own(this, "", 14, Ui.MUTED, false);
            found.setPaddingRelative(Ui.dp(this, 4), 0, 0, Ui.dp(this, 8));
            found.setMaxLines(2);
            found.setEllipsize(android.text.TextUtils.TruncateAt.END);
            typed.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {
                    found(go, found);
                }
            });
            found(go, found);
            if (getWindow() != null) CircleKit.keyboard(typed);
        } else if (typed.getParent() != null) ((android.view.ViewGroup) typed.getParent()).removeView(typed);
        box.addView(CircleKit.own(this, at, 20, Ui.INK, true), Ui.wide(this, 4));
        box.addView(Ui.label(this, "Write or paste them, one on each line. You can paste a whole syllabus.", 15, Ui.MUTED, false), Ui.wide(this, 4));
        box.addView(typed, Ui.wide(this, 16));
        box.addView(CircleKit.small(this, "Paste", v -> {
            android.content.ClipboardManager m = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            android.content.ClipData x = m == null ? null : m.getPrimaryClip();
            CharSequence t = x == null || x.getItemCount() == 0 ? null : x.getItemAt(0).coerceToText(this);
            if (t == null || t.toString().trim().isEmpty()) say("Nothing is copied yet. Copy the topics first.");
            else {
                String now = typed.getText().toString();
                typed.setText(now.trim().isEmpty() ? t.toString() : now.replaceAll("\\s+$", "") + "\n" + t);
                typed.setSelection(typed.length());
            }
        }), Ui.wrap(this, 10));
    }

    private void found(LinearLayout into, TextView say) {
        final List<String> all = StudyData.topicsIn(typed.getText().toString());
        StudyData.Subject s = d.subject(at);
        int n = s == null ? all.size() : StudyData.fresh(s, all).size();
        say.setText(all.isEmpty() ? "" : String.join(" \u2022 ", all.subList(0, Math.min(30, all.size()))));
        say.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
        into.removeAllViews();
        into.addView(say, Ui.wide(this, 0));
        View b = CircleKit.answer(this, true, Glyph.PLUS, n == 0 ? "Add topics" : n == 1 ? "Add 1 topic" : "Add " + n + " topics", v -> {
            if (add(typed.getText().toString(), false)) {
                typed.setText("");
                if (!getIntent().getBooleanExtra("back", false)) openSubject(at, SUBJECT);
                finish();
            }
        });
        b.setAlpha(all.isEmpty() ? 0.5f : 1f);
        into.addView(b, Ui.wide(this, 0));
    }

    private void subject() {
        final StudyData.Subject s = d.subject(at);
        if (s == null) {
            finish();
            return;
        }
        f.title.setText(s.name);
        quick();
        long t = StudyStore.today();
        int type = CircleKit.subject(d, s.name), all = s.topics.size(), done = s.doneCount();
        if (all == 0) {
            LinearLayout c = CircleKit.empty(this, box, Glyph.LIST, type, "Add the topics", "Write or paste them, one on each line. You can paste a whole syllabus.", 8);
            c.addView(CircleKit.small(this, "Add many at once", v -> manyMore()), Ui.wrap(this, 18));
            return;
        }
        LinearLayout c = CircleKit.card(this, box, 8), r = Kit.line(this);
        r.addView(new CircleDraw.Ring(this, done / (float) all, CircleKit.strong(type), CircleKit.trace(type), 84, 9, done * 100 / all + "%", ""));
        LinearLayout w = Kit.column(this);
        w.addView(CircleKit.own(this, count(done, all), 17, Ui.INK, true), Ui.wide(this, 0));
        int due = 0;
        for (StudyData.Topic p : s.topics) if (p.isDone() && p.next > 0 && p.next <= t) due++;
        w.addView(CircleKit.quiet(this, due > 0 ? StudyStore.topics(due) : Lang.tr("Tap a topic when you finish it.")), Ui.wide(this, 4));
        r.addView(w, CircleKit.after(this, 18));
        c.addView(r, Ui.wide(this, 0));
        List<View> b = new ArrayList<>();
        b.add(CircleKit.small(this, "Study it", v -> {
            if (d.running != null) open(this, TIMER);
            else startActivity(new Intent(this, StudyActivity.class).putExtra(EXTRA_PAGE, TIMER).putExtra("choose", s.name));
        }));
        b.add(CircleKit.small(this, "Add many at once", v -> manyMore()));
        c.addView(CircleKit.flow(this, b, 74), Ui.wide(this, 14));

        box.addView(CircleKit.twoTyped(this, Lang.tr("To do") + "  " + (all - done), Lang.tr("Done") + "  " + done, look, i -> {
            look = i;
            most = 60;
            show();
        }), Ui.wide(this, 16));
        List<StudyData.Topic> show = new ArrayList<>();
        for (StudyData.Topic p : s.topics) if (p.isDone() == (look == 1)) show.add(p);
        if (show.isEmpty()) {
            CircleKit.empty(this, box, look == 1 ? Glyph.CHECK : Glyph.CHECK_ROUND, type, look == 1 ? "Nothing ticked yet" : "All topics are done", look == 1 ? "Tap a topic under To do when you finish it." : "They come back under Revision, so that you remember them.", 12);
            return;
        }
        LinearLayout l = CircleKit.list(this, box, 12);
        for (StudyData.Topic p : show.subList(0, Math.min(most, show.size()))) {
            final String name = p.name;
            Kit.Dot dot = new Kit.Dot(this);
            dot.set(p.isDone());
            String under = !p.isDone() ? "" : p.next == 0 ? Lang.tr("Revised 4 times") : p.next <= t ? Lang.tr("To revise today") : Lang.tr("Next revision") + ": " + date(p.next);
            LinearLayout row = CircleKit.item(this, l, dot, name, under, Kit.action(this, Glyph.MORE, "More", v -> topicMenu(name)));
            row.setSelected(p.isDone());
            row.setContentDescription(name + ", " + Lang.tr(p.isDone() ? "Done" : "Not done"));
            row.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
            row.setOnClickListener(v -> {
                dot.set(!p.isDone());
                row.postDelayed(() -> edit(x -> {
                    StudyData.Topic now = StudyData.topic(x.subject(at), name);
                    if (now != null) StudyData.done(now, !p.isDone(), t);
                }), 180);   // the tick is seen before the topic moves to the other list
                row.setOnClickListener(null);
            });
        }
        if (show.size() > most) box.addView(Kit.link(this, "Show " + (show.size() - most) + " more", v -> {
            most += 200;
            show();
        }), Ui.wide(this, 4));
    }

    private void manyMore() {
        startActivity(new Intent(this, StudyActivity.class).putExtra(EXTRA_PAGE, ADD).putExtra(EXTRA_SUBJECT, at).putExtra("back", true));
    }

    private void topicMenu(final String name) {
        new DBuilder(this).setTitle(name).setItems(new String[]{"Change the name", "Delete"}, (dl, i) -> {
            if (i == 0) CircleKit.ask(this, "Name of the topic", null, "Topic", name, StudyData.NAME, false, "Save", n -> {
                String c = StudyData.clean(n);
                if (!c.equalsIgnoreCase(name) && StudyData.topic(d.subject(at), c) != null) return "This topic is in your list already.";
                edit(x -> {
                    StudyData.Topic p = StudyData.topic(x.subject(at), name);
                    if (p != null) p.name = c;
                });
                return null;
            });
            else edit(x -> {
                StudyData.Subject s = x.subject(at);
                if (s != null) s.topics.remove(StudyData.topic(s, name));
            });
        }).show();
    }

    private void subjectMenu() {
        if (d.subject(at) == null) return;
        new DBuilder(this).setTitle(at).setItems(new String[]{"Change the name", "Delete"}, (dl, i) -> {
            if (i == 0) CircleKit.ask(this, "Name of the subject", null, "Subject", at, StudyData.NAME, false, "Save", n -> {
                String c = StudyData.clean(n);
                if (!c.equalsIgnoreCase(at) && d.subject(c) != null) return "You have a subject with this name already.";
                String was = at;
                at = c;
                edit(x -> {
                    StudyData.Subject s = x.subject(was);
                    if (s != null) x.rename(s, c);
                });
                return null;
            });
            else CircleKit.sureRed(this, "Delete this subject?", "Its topics and their revisions go too. The time you studied it stays.", "Delete", () -> {
                StudyStore.edit(this, x -> x.subjects.remove(x.subject(at)));
                finish();
            });
        }).show();
    }

    // ------------------------------------------------------------------ revision

    private void revise() {
        final long t = StudyStore.today();
        List<StudyData.Due> due = d.due(t), next = d.coming(t);
        if (due.isEmpty() && next.isEmpty()) empty(Glyph.SWAP, Looks.OWN, "Nothing to revise yet", "Tick a topic in your syllabus. It comes back here after 1, 3, 7 and 21 days, so that you remember it.");
        else if (due.isEmpty()) empty(Glyph.CHECK_ROUND, Looks.EXERCISE, "All done for today", "The next topics are below.");
        else {
            CircleKit.section(this, box, "For today", CircleKit.tag(this, StudyStore.topics(due.size()), Looks.OWN), 4);
            LinearLayout l = CircleKit.list(this, box, 8);
            for (StudyData.Due x : due.subList(0, Math.min(most, due.size()))) {
                final String s = x.subject.name, p = x.topic.name;
                int type = CircleKit.subject(d, s);
                LinearLayout row = CircleKit.item(this, l, CircleKit.tile(this, s, type, 40), p, s + ", " + Lang.tr("Revision " + (x.topic.step + 1) + " of 4"), CircleKit.small(this, "Revised", v -> edit(y -> {
                    StudyData.Topic n = StudyData.topic(y.subject(s), p);
                    if (n != null) StudyData.revised(n, t);
                })));
                row.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
                row.setOnClickListener(v -> new DBuilder(this).setTitle(p).setItems(new String[]{"Remind me tomorrow"}, (dl, i) -> edit(y -> {
                    StudyData.Topic n = StudyData.topic(y.subject(s), p);
                    if (n != null) StudyData.later(n, t);
                })).show());
            }
            if (due.size() > most) box.addView(Kit.link(this, "Show " + (due.size() - most) + " more", v -> {
                most += 200;
                show();
            }), Ui.wide(this, 4));
        }
        if (!next.isEmpty()) {
            CircleKit.section(this, box, "Coming up", null, 24);
            LinearLayout l = CircleKit.list(this, box, 8);
            for (int i = 0; i < Math.min(12, next.size()); i++) {
                StudyData.Due x = next.get(i);
                CircleKit.item(this, l, CircleKit.tile(this, x.subject.name, CircleKit.subject(d, x.subject.name), 40), x.topic.name, x.subject.name, CircleKit.quiet(this, x.topic.next == t + 1 ? Lang.tr("Tomorrow") : date(x.topic.next)));
            }
        }
        CircleKit.section(this, box, "Reminder", null, 24);
        LinearLayout l = CircleKit.list(this, box, 8);
        CircleKit.toggle(this, l, "Remind me", "Once a day, when a topic is due", d.remindAt >= 0, on -> edit(x -> x.remindAt = on ? 480 : -1));
        if (d.remindAt >= 0) CircleKit.item(this, l, null, Lang.tr("Time of the reminder"), null, CircleKit.small(this, CircleKit.clock(this, d.remindAt), v ->
                new TimePickerDialog(this, Ui.dialogTheme(), (tp, h, m) -> edit(x -> x.remindAt = h * 60 + m), d.remindAt / 60, d.remindAt % 60, android.text.format.DateFormat.is24HourFormat(this)).show()));
        if (d.subjects.isEmpty()) foot(Glyph.CHECKLIST, "Open the syllabus", () -> open(this, SYLLABUS));
    }

    // ------------------------------------------------------------------ mock tests

    private static String mark(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(java.util.Locale.US, "%.2f", v).replaceAll("0+$", "");
    }

    private void tests() {
        List<StudyData.Test> all = d.testsByDay();
        if (all.isEmpty()) empty(Glyph.CHART, Looks.STUDY, "Watch your score grow", "Add the marks of each mock test. The chart shows how you improve.");
        else {
            int best = 0, sum = 0, n = all.size();
            for (StudyData.Test x : all) {
                best = Math.max(best, x.percent());
                sum += x.percent();
            }
            LinearLayout c = CircleKit.card(this, box, 8);
            LinearLayout r = Kit.line(this);
            CircleKit.number(this, r, all.get(n - 1).percent() + "%", "Latest");
            CircleKit.number(this, r, best + "%", "Best");
            CircleKit.number(this, r, Math.round(sum / (float) n) + "%", "Average");
            c.addView(r, Ui.wide(this, 0));
            if (n > 1) c.addView(new Line(this, new ArrayList<>(all.subList(Math.max(0, n - 12), n))), Ui.wide(this, 16));
            CircleKit.section(this, box, "All tests", null, 24);
            LinearLayout l = CircleKit.list(this, box, 8);
            for (int i = n - 1; i >= Math.max(0, n - most); i--) {
                StudyData.Test x = all.get(i);
                int up = i == 0 ? 0 : x.percent() - all.get(i - 1).percent();
                LinearLayout end = Kit.column(this);
                end.setGravity(Gravity.END);
                end.addView(CircleKit.own(this, x.percent() + "%", 18, Ui.INK, true), new LinearLayout.LayoutParams(-2, -2));
                if (up != 0) {
                    TextView u = CircleKit.own(this, (up > 0 ? "+" : "\u2212") + Math.abs(up), 13, up > 0 ? CircleKit.ink(Looks.EXERCISE) : Ui.AMBER, true);
                    u.setContentDescription(Lang.tr(up > 0 ? "up " + up : "down " + -up));
                    end.addView(u, new LinearLayout.LayoutParams(-2, -2));
                }
                String name = x.name.isEmpty() ? Lang.tr("Mock test") : x.name;
                CircleKit.tap(this, l, null, name, date(x.day) + ", " + mark(x.got) + " / " + mark(x.of), end, () -> new DBuilder(this).setTitle(name).setItems(new String[]{"Change", "Delete"}, (dl, k) -> {
                    if (k == 0) test(x);
                    else edit(y -> y.tests.remove(y.test(x)));
                }).show());
            }
            if (n > most) box.addView(Kit.link(this, "Show " + (n - most) + " more", v -> {
                most += 200;
                show();
            }), Ui.wide(this, 4));
        }
        if (d.tests.size() < 500) foot(Glyph.PLUS, "Add a mock test", () -> test(null));
    }

    private void test(final StudyData.Test old) {
        final long[] day = {old == null ? StudyStore.date() : old.day};
        LinearLayout in = CircleKit.sheet(this);
        String of = old != null ? mark(old.of) : d.tests.isEmpty() ? "" : mark(d.tests.get(d.tests.size() - 1).of);
        final EditText name = CircleKit.field(this, "Name of the test", old == null ? "" : old.name, StudyData.NAME, false), got = CircleKit.field(this, "Your marks", old == null ? "" : mark(old.got), 8, false),
                full = CircleKit.field(this, "Out of", of, 8, false);
        got.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        full.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        in.addView(name, Ui.wide(this, 4));
        CircleKit.pair(this, in, got, full, 10);
        final TextView[] when = new TextView[1];
        when[0] = CircleKit.small(this, date(day[0]), v -> pickDay(day[0], 0, StudyStore.date(), x -> {
            day[0] = x;
            when[0].setText(date(x));
        }));
        LinearLayout r = Kit.line(this);
        r.addView(Ui.label(this, "Date", 16, Ui.INK, false), Kit.grow());
        r.addView(when[0]);
        in.addView(r, Ui.wide(this, 10));
        TextView wrong = CircleKit.wrong(this, in);
        CircleKit.stay(new DBuilder(this).setTitle(old == null ? "Add a mock test" : "Change").setView(in).setNegativeButton("Cancel", null).setPositiveButton("Save", null).show(), wrong, () -> {
            double g, o;
            try {
                g = Double.parseDouble(got.getText().toString().trim().replace(',', '.'));
                o = Double.parseDouble(full.getText().toString().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                return "Type your marks and the full marks.";
            }
            if (o <= 0 || g > o) return "Your marks cannot be more than the full marks.";
            edit(x -> {
                if (old != null) x.tests.remove(x.test(old));
                x.tests.add(new StudyData.Test(name.getText().toString(), day[0], g, o));
            });
            return null;
        });
        if (old == null) CircleKit.keyboard(name);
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
