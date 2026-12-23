package app.dinacharya.wallpaper;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.SystemClock;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Random;

/**
 * The question that has to be answered to stop an alarm. Over the lock screen it asks how the slot that starts goes: start now, start
 * after a few minutes, carry on the slot before for a while, make another plan, or take it off for today. The start-of-day alarm asks to
 * start the day or put it off (after a line to read and, if you turned it on, a challenge). At the end of a break it asks you to get back
 * to work. At bedtime it asks whether you are going to sleep.
 */
public class AlarmActivity extends LangActivity {

    @Override
    protected int look() {
        return LookStore.design(this) == Looks.CLEAN ? LOOK_NIGHT : LOOK_ROUTINE;   // Clean asks on a dark screen at any hour; the others follow the theme
    }

    private AlarmPlanner.Event ev;
    private Routine base;
    private Overrides ov;
    private boolean h24;

    private TextView bigClock;
    private TextView titleView;
    private TextView subView;
    private LinearLayout body;

    /** Set on the intent that opens the bedtime question from the Home screen's "Early sleep", not from an alarm. */
    static final String X_EARLY_SLEEP = "early_sleep";

    /** The bedtime question for sleep that begins before its planned time (opened by "Early sleep", or by skipping the slot before sleep). */
    static AlarmPlanner.Event earlySleepEvent(String day, int sleepSrc, String title, long plannedBedMs, long sleepEndMs) {
        return new AlarmPlanner.Event(System.currentTimeMillis(), AlarmPlanner.BEDTIME, day, sleepSrc, title, Routine.SLEEP,
                plannedBedMs, sleepEndMs, plannedBedMs, false);
    }

    static Intent earlySleepIntent(Context c, String day, int sleepSrc, String title, long plannedBedMs, long sleepEndMs) {
        Intent i = new Intent(c, AlarmActivity.class);
        AlarmScheduler.put(i, earlySleepEvent(day, sleepSrc, title, plannedBedMs, sleepEndMs));
        i.putExtra(X_EARLY_SLEEP, true);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return i;
    }

    private boolean earlySleep;
    private List<Plan.WakeOption> options;
    private int chosen;
    private long sleepAt;
    private int snooze = 15;
    private final Random rnd = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildFrame();
        if (Build.VERSION.SDK_INT >= 33) {
            // Android 13 and later send Back to a callback: a sheet closes first, and the ringing start-of-day alarm keeps its screen
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {
                if (Glass.back(this)) return;
                if (ev != null && ev.wake && AlarmService.isRinging() && !AlarmPlanner.isTest(ev)) return;
                finish();
            });
        }
        handle(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handle(intent);
    }

    /** True while the question is in front of the person (the alarm service looks at it so it never adds a banner on top). */
    private static volatile boolean onScreen;

    static boolean onScreen() {
        return onScreen;
    }

    @Override
    protected void onResume() {
        super.onResume();
        onScreen = true;
        AlarmService.questionShown(this);   // the question is here, so the alarm's notification stops being a banner
    }

    @Override
    protected void onPause() {
        onScreen = false;
        super.onPause();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private LinearLayout wakePill;
    private TextView wakePillText;

    private void buildFrame() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(32), dp(20), dp(24));
        sv.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Insets.pad(sv);
        setContentView(sv);
        getWindow().setBackgroundDrawable(new LookBackdrop(Ui.look, Ui.night));   // the quiet sky of the theme behind the question

        if (Ui.fluid) {   // "WAKE-UP ALARM · 05:30 AM": a frosted pill above the clock, only on the wake-up page
            wakePill = new LinearLayout(this);
            wakePill.setOrientation(LinearLayout.HORIZONTAL);
            wakePill.setGravity(Gravity.CENTER_VERTICAL);
            wakePill.setPadding(dp(14), dp(8), dp(16), dp(8));
            wakePill.setBackground(Ui.box(this, Ui.SURFACE, 0, 999));
            wakePill.addView(new Glyph(this, Glyph.BELL, Ui.INK), new LinearLayout.LayoutParams(dp(16), dp(16)));
            wakePillText = Ui.label(this, "", 12, Ui.INK, true);
            wakePillText.setFontFeatureSettings("tnum");
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.leftMargin = dp(8);
            wakePill.addView(wakePillText, tp);
            wakePill.setVisibility(View.GONE);
            LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wp.gravity = Gravity.CENTER_HORIZONTAL;
            wp.bottomMargin = dp(18);
            root.addView(wakePill, wp);
        }
        bigClock = Ui.label(this, "", Ui.fluid ? 64 : 40, Ui.INK, true);
        if (Ui.fluid) {
            bigClock.setTypeface(Ui.head());
            bigClock.setFontFeatureSettings("tnum");
        }
        bigClock.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(bigClock, Ui.wide(this, 0));
        titleView = Ui.label(this, "", 22, Ui.fluid ? Ui.INK : Ui.TEAL_DARK, true);
        titleView.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(titleView, Ui.wide(this, 10));
        subView = Ui.label(this, "", 15, Ui.MUTED, false);
        subView.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(subView, Ui.wide(this, 4));
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        root.addView(body, Ui.wide(this, 20));
    }

    // ------------------------------------------------------------------ which question

    private void handle(Intent intent) {
        ev = AlarmScheduler.read(intent);
        if (ev == null) {
            finish();
            return;
        }
        removePage();
        if (wakePill != null) wakePill.setVisibility(View.GONE);
        base = Store.load(this);
        ov = Store.overrides(this, base);
        h24 = base.fmt24;
        bigClock.setText(clock(System.currentTimeMillis()));
        stopShake();
        quoteN = 0;
        earlySleep = intent.getBooleanExtra(X_EARLY_SLEEP, false) && ev.kind == AlarmPlanner.BEDTIME;
        if (AlarmPlanner.isTest(ev)) {
            showTest();
        } else if (ev.kind == AlarmPlanner.PLAN_ASK) {
            showPlanAsk();
        } else if (ev.kind == AlarmPlanner.BREAK_END) {
            showBreakEnd();
        } else if (ev.kind == AlarmPlanner.SLOT || ev.kind == AlarmPlanner.START_AGAIN) {
            if (ev.wake) showWakeUp();
            else showSlot();
        } else {
            showBedtime(ev.kind == AlarmPlanner.REASK);
        }
    }

    private String clock(long ms) {
        ZonedDateTime z = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault());
        return Routine.formatTime(z.getHour() * 60 + z.getMinute(), h24);
    }

    /** The start-of-day alarm keeps ringing until the day is started or put off, so Back does not hide its screen while it rings. */
    @Override
    public void onBackPressed() {
        if (Glass.back(this)) return;
        if (ev != null && ev.wake && AlarmService.isRinging() && !AlarmPlanner.isTest(ev)) return;
        super.onBackPressed();
    }

    private void silence() {
        AlarmService.answered();   // at once, so the home screen does not bring this question back
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && ev != null) nm.cancel(AlarmService.silentId(ev));   // the quiet notification of a silent slot, if that was it
        } catch (RuntimeException ignored) {
            // nothing to clear
        }
        Intent i = new Intent(this, AlarmService.class);
        i.setAction(AlarmService.ACTION_SILENCE);
        try {
            startService(i);
        } catch (RuntimeException ignored) {
            // the service stops itself after five minutes anyway
        }
    }

    private void log(Ev e) {
        Store.history(this).append(e);
    }

    private void done(String message) {
        AlarmScheduler.reschedule(this);
        DayCloser.schedule(this);
        if (message != null) Lang.toast(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    private TextView question(String text) {
        TextView t = Ui.label(this, text, 17, Ui.INK, true);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        return t;
    }

    private void addButton(String text, boolean primary, View.OnClickListener l) {
        Button b = Ui.fluid && primary ? Ui.cta(this, text, l) : Ui.button(this, text, primary, l);
        body.addView(b, Ui.wide(this, 10));
    }

    // ------------------------------------------------------------------ the test alarm

    private void showTest() {
        titleView.setText("Test alarm");
        subView.setText("If you can see and hear this, your alarms will work.");
        body.removeAllViews();
        body.addView(question("Alarms are working on this phone."), Ui.wide(this, 0));
        body.addView(Ui.label(this, "A real alarm looks like this and asks if you are continuing with the schedule. "
                + "Nothing in your routine was changed.", 14, Ui.MUTED, false), Ui.wide(this, 10));
        addButton("Stop the test", true, v -> {
            silence();
            finish();
        });
    }

    // ------------------------------------------------------------------ a slot starts

    /** The note you wrote for this slot, if any (from the routine of that day). */
    private String slotNote() {
        try {
            Routine day = base.forDay(java.time.LocalDate.parse(ev.day));
            if (ev.src >= 0 && ev.src < day.blocks.size()) {
                String n = day.blocks.get(ev.src).note;
                return n == null ? "" : n.trim();
            }
        } catch (RuntimeException ignored) {
            // no note
        }
        return "";
    }

    private String slotName() {
        return ev.title.isEmpty() ? "Next slot" : ev.title;
    }

    /** How many minutes can still be added inside this slot (one minute of it always stays). */
    private int fitMinutes() {
        return Math.max(0, SlotPlay.roomMinutes(System.currentTimeMillis(), ev.slotEndMs) - 1);
    }

    private void addNote() {
        addNote(0);
    }

    private void addNote(float top) {
        String note = slotNote();
        if (!note.isEmpty()) {
            TextView n = Ui.label(this, "📝  " + note, 15, Ui.INK, false);
            n.setPadding(dp(14), dp(12), dp(14), dp(12));
            n.setBackground(Ui.box(this, Ui.SOFT, Ui.LINE, 14));
            body.addView(n, Ui.wide(this, top));
        }
    }

    /** The glass page of a slot that starts; it covers the plain frame until the question is answered. */
    private FrameLayout slotPage;

    private void removePage() {
        if (slotPage == null) return;
        getWindow().setBackgroundDrawable(new LookBackdrop(Ui.look, Ui.night));
        try {
            ViewGroup parent = (ViewGroup) slotPage.getParent();
            if (parent != null) parent.removeView(slotPage);
        } catch (RuntimeException ignored) {
            // the screen is closing
        }
        slotPage = null;
    }

    /**
     * A slot starts. One page, little on it: the name and time, and five answers. Two are main: Start, and Continue (the slot before goes
     * on a while). The others matter as much but are smaller: Rest first, Change plan and Skip. Each opens a sheet over the page.
     */
    private void showSlot() {
        titleView.setText(slotName());
        String range = clock(ev.slotStartMs) + " to " + clock(ev.slotEndMs);
        subView.setText(range);
        body.removeAllViews();
        panels.clear();
        removePage();
        final boolean sunrise = Ui.look == Looks.SUNRISE, clean = Ui.look == Looks.CLEAN;
        slotPage = new FrameLayout(this);
        slotPage.setBackground(new LookBackdrop(Ui.look, Ui.night).bright().within(slotPage));
        getWindow().setBackgroundDrawable(new LookBackdrop(Ui.look, Ui.night).bright());   // the same sky behind the bars of the phone
        slotPage.setClickable(true);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(34), dp(24), dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        slotPage.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(sv);

        int mins = Math.max(1, (int) ((ev.slotEndMs - ev.slotStartMs) / 60000L));
        String sub = "";
        int kind = Routine.TASK;
        try {
            Routine day = base.forDay(LocalDate.parse(ev.day));
            if (ev.src >= 0 && ev.src < day.blocks.size()) {
                Routine.Block sb = day.blocks.get(ev.src);
                kind = sb.kind;
                if (!sb.sub.isEmpty() && !Routine.isOther(sb.sub)) sub = sb.sub;
            }
        } catch (RuntimeException ignored) {
            // no sub type shown
        }
        final boolean slotKind = ev.kind == AlarmPlanner.SLOT || ev.kind == AlarmPlanner.START_AGAIN;
        // A strict slot starts or it does not: no delay, no continuing the one before, no change of plan, no skip.
        final SlotNow strictNow = slotKind ? SlotNow.read(this) : null;
        final boolean strictStart = strictNow != null && strictNow.strict && strictNow.src == ev.src;
        final SlotActions.Skipped skip = slotKind && !strictStart ? SlotActions.whatSkipping(this, ev) : null;

        // The top: the time now and what this is, small; the slot itself in one card; what comes after it.
        TextView why = Glass.text(this, ev.kind == AlarmPlanner.START_AGAIN ? "You asked to start later"
                : ev.firstOfDay ? "Your day starts" : "Starting now", 15, Glass.WHITE, true);
        why.setGravity(Gravity.CENTER);
        if (!sunrise && !clean) {   // Twilight: a small pill over the clock
            why.setPadding(dp(16), dp(8), dp(16), dp(8));
            why.setBackground(Ui.box(this, Ui.SURFACE, 0, 999));
        }
        LinearLayout.LayoutParams wl = Ui.wrap(this, 0);
        wl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(why, wl);
        TextView time = Glass.display(this, "", clean ? 76 : 66, Glass.WHITE);
        time.setText(bigTime());
        time.setGravity(Gravity.CENTER);
        time.setSingleLine(true);
        col.addView(time, Ui.wide(this, 10));
        // Clean: the slot on a block in the colour of its kind, as in the calendar; Twilight: on a card; Sunrise: plain words on the sky
        LinearLayout hero = Glass.box(this);
        int ink = Glass.WHITE, soft = Glass.MUTE;
        if (sunrise) {
            hero.setBackground(null);
            hero.setPadding(0, 0, 0, 0);
            soft = Glass.WHITE;
        } else if (clean) {
            Looks.Tok day = Looks.tok(Looks.CLEAN, false);
            hero.setBackground(Ui.box(this, Looks.block(day, kind), 0, 28));
            hero.setPadding(dp(20), dp(18), dp(20), dp(18));
            ink = soft = day.ink;
        } else {
            hero.setBackground(Ui.box(this, Ui.SURFACE, 0, 28));
            hero.setPadding(dp(20), dp(18), dp(20), dp(18));
        }
        TextView title = Glass.display(this, slotName(), 32, ink);
        title.setLineSpacing(dp(2), 1f);
        if (sunrise || clean) title.setGravity(Gravity.CENTER);
        hero.addView(title, Ui.wide(this, 0));
        TextView when = Glass.text(this, clock(ev.slotStartMs) + " \u2013 " + clock(ev.slotEndMs) + "  \u00B7  " + Routine.formatDuration(mins)
                + (sub.isEmpty() ? "" : "  \u00B7  " + sub), 15, soft, false);
        if (sunrise || clean) when.setGravity(Gravity.CENTER);
        hero.addView(when, Ui.wide(this, 8));
        if (skip != null && (skip.nextIsSleep || !skip.nextTitle.isEmpty())) {
            TextView then = Glass.text(this, skip.nextIsSleep ? Lang.tr("Then: sleep") : Lang.tr("Then") + ": " + skip.nextTitle, 14, soft, false);
            if (sunrise || clean) then.setGravity(Gravity.CENTER);
            hero.addView(then, Ui.wide(this, 6));
        }
        col.addView(hero, Ui.wide(this, 18));
        String note = slotNote();
        if (!note.isEmpty()) {
            LinearLayout nb = Glass.box(this);
            TextView nt = Glass.text(this, "📝  " + note, 14.5f, Glass.SOFT, false);
            nt.setLineSpacing(dp(2), 1f);
            nb.addView(nt);
            col.addView(nb, Ui.wide(this, 10));
        }

        // An earlier slot whose alarm nobody answered: it can be started now, for as long as is chosen.
        final int fit = fitMinutes();
        final MissedInfo missed = slotKind && !ev.wake && fit >= SlotPlay.STEP ? findMissed() : null;
        if (missed != null) {
            LinearLayout mb = Glass.box(this);
            mb.addView(Glass.eyebrow(this, "Earlier, no answer", Glass.MUTE));
            mb.addView(Glass.text(this, missed.title, 20, Glass.WHITE, true), Ui.wide(this, 4));
            mb.addView(Glass.text(this, clock(missed.startMs) + " – " + clock(missed.endMs) + "  ·  " + Routine.formatDuration(missed.plannedMin),
                    13.5f, Glass.SOFT, false), Ui.wide(this, 2));
            mb.addView(Glass.chip(this, "Start it now", v -> {
                silence();
                SlotSheets.missedSheet(this, missed.title, ev.title, ev.slotEndMs, missed.plannedMin, missed.plannedMin, fit,
                        m -> startMissed(missed, m));
            }), Ui.wide(this, 12));
            col.addView(mb, Ui.wide(this, 10));
        }
        final SlotActions.Prev prev = ev.kind == AlarmPlanner.SLOT && fit >= SlotPlay.STEP && !strictStart ? SlotActions.previous(this, ev) : null;
        View.OnClickListener start = v -> {
            silence();
            SlotActions.startNow(this, ev);
            done(null);
            ZenGate.check(this);   // a slot held by Zen Space: the question comes next
        };
        View.OnClickListener carryOn = v -> {
            silence();
            SlotSheets.continueSheet(this, prev.title, ev.title, SlotPlay.DEFAULT_CONTINUE, fit, m -> {
                long until = SlotActions.continuePrevious(this, ev, prev, m);
                done("I will ask again at " + clock(until));
            });
        };
        // the smaller answers, which matter as much
        java.util.List<View> more = new java.util.ArrayList<>();
        if (sunrise && prev != null) more.add(answer("Continue", carryOn));
        if (!strictStart && fit >= SlotPlay.STEP) {
            more.add(answer("Break first", v -> {
                silence();
                SlotSheets.restFirstSheet(this, ev.title, SlotPlay.DEFAULT_START_DELAY, fit, m -> {
                    long until = SlotActions.startAfter(this, ev, m);
                    done("I will ask again at " + clock(until));
                });
            }));
        }
        if (!strictStart) more.add(answer("Change plan", v -> {
            silence();
            askChange();
        }));
        if (skip != null) more.add(answer("Skip", v -> {
            silence();
            askSkip(skip);
        }));

        if (sunrise) {   // Start is the sun itself, in the middle of the sky
            addGrow(col);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(236), dp(236));
            sl.gravity = Gravity.CENTER_HORIZONTAL;
            sl.topMargin = dp(12);
            sl.bottomMargin = dp(12);
            col.addView(sun(start), sl);
            addGrow(col);
        } else {
            addGrow(col);
            TextView go = Glass.pill(this, "Start", Glass.NAVY, Glass.MAIN, 0, Glass.RIPPLE_MAIN, clean ? 88 : 60, clean ? 22 : 17, start);
            TextView on = prev == null ? null : Glass.pill(this, "Continue", Ui.INK, Ui.TONAL, 0, Glass.RIPPLE, clean ? 68 : 60, clean ? 18 : 17, carryOn);
            if (clean) {
                col.addView(go, Ui.wide(this, 22));
                if (on != null) col.addView(on, Ui.wide(this, 8));
            } else {
                col.addView(on == null ? Glass.row(this, 10, go) : Glass.row(this, 10, go, on), Ui.wide(this, 22));
            }
        }
        if (strictStart) {
            TextView held = Glass.text(this, Strict.note(this, ev.slotEndMs), 14, Glass.WHITE, true);
            held.setGravity(Gravity.CENTER);
            col.addView(held, Ui.wide(this, 14));
        }
        int across = sunrise ? 2 : 3;   // two wide pills in a line under the sun, three smaller ones in the others
        for (int i = 0; i < more.size(); i += across) {
            java.util.List<View> line = more.subList(i, Math.min(more.size(), i + across));
            col.addView(Glass.row(this, 8, line.toArray(new View[0])), Ui.wide(this, i == 0 ? 12 : 8));
        }

        ViewGroup root = findViewById(android.R.id.content);
        root.addView(slotPage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.bars(this, !Ui.night);
        Lang.watch(slotPage);
    }

    /** The time in large digits, with AM or PM small beside them. */
    private CharSequence bigTime() {
        String s = clock(System.currentTimeMillis());
        int sp = s.indexOf(' ');
        if (sp < 0) return s;
        android.text.SpannableString t = new android.text.SpannableString(s);
        t.setSpan(new android.text.style.RelativeSizeSpan(0.34f), sp, s.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return t;
    }

    /** Room that takes what is left over, so the answers stay within reach of the thumb. */
    private void addGrow(LinearLayout col) {
        col.addView(new View(this), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    /** One of the smaller answers on the slot page. */
    private TextView answer(String s, View.OnClickListener click) {
        boolean lined = Ui.look == Looks.TWILIGHT;
        TextView t = Glass.pill(this, s, Ui.INK, lined ? 0 : Ui.SURFACE, lined ? DaySky.alpha(Ui.INK, 0.4f) : 0, Glass.RIPPLE, 56, 15, click);
        t.setPadding(dp(10), 0, dp(10), 0);
        t.setMaxLines(2);
        return t;
    }

    /** The Start button of Sunrise: a sun with two soft rings of light. */
    private View sun(View.OnClickListener click) {
        FrameLayout sky = new FrameLayout(this);
        int core = Ui.night ? 0xFFFFC27A : 0xFFFFE38A;
        int[] size = {236, 204, 168};
        float[] strength = {0.25f, 0.4f, 1f};
        View last = null;
        for (int i = 0; i < size.length; i++) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(DaySky.alpha(core, strength[i]));
            last = i < 2 ? new View(this) : new LinearLayout(this);
            last.setBackground(i < 2 ? g : new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x333A1D33), g, null));
            sky.addView(last, new FrameLayout.LayoutParams(dp(size[i]), dp(size[i]), Gravity.CENTER));
        }
        LinearLayout disc = (LinearLayout) last;
        disc.setOrientation(LinearLayout.VERTICAL);
        disc.setGravity(Gravity.CENTER);
        disc.addView(new Glyph(this, Glyph.SUNRISE, 0xFF3A1D33), new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView word = Glass.display(this, "Start", 26, 0xFF3A1D33);
        word.setGravity(Gravity.CENTER);
        disc.addView(word, Ui.wide(this, 6));
        disc.setClickable(true);
        disc.setFocusable(true);
        disc.setContentDescription(Lang.tr("Start"));
        disc.setOnClickListener(click);
        return sky;
    }

    /** An earlier slot of today whose alarm rang and was not answered. */
    private static final class MissedInfo {
        String title = "";
        String sub = "";
        int kind;
        int src;
        int plannedMin;
        long startMs;
        long endMs;
    }

    /** The slot that rang last without an answer, before this one, or null. */
    private MissedInfo findMissed() {
        try {
            long now = System.currentTimeMillis();
            java.util.List<MissedSlots.Key> keys = MissedSlots.pending(Store.history(this).events(), ev.day, ev.src, now, MissedSlots.WITHIN_MS);
            if (keys.isEmpty()) return null;
            Plan.DayPlan p = Plan.plan(base, ov, LocalDate.parse(ev.day), Store.zone());
            for (MissedSlots.Key k : keys) {
                for (int i = 0; i < p.sc.slots.size(); i++) {
                    Routine.Block b = p.sc.slots.get(i).block;
                    if (b.src != k.src || b.kind == Routine.SLEEP || b.skipped) continue;
                    if (p.slotStartMs(i) >= ev.slotStartMs) continue;   // only something that came before this slot
                    MissedInfo m = new MissedInfo();
                    m.title = (b.changed && b.origTitle != null) ? b.origTitle : b.title;
                    m.sub = b.sub == null ? "" : b.sub;
                    m.kind = b.kind;
                    m.src = b.src;
                    m.plannedMin = b.mins;
                    m.startMs = p.slotStartMs(i);
                    m.endMs = p.slotEndMs(i);
                    return m;
                }
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "missed slot lookup", e);
        }
        return null;
    }

    /**
     * "Start it now" for the missed slot: the slot that is starting gives its first {@code minutes} to it (the same as Change plan,
     * replacing the slot for a while, so the day still adds up and the later slots do not move), and both answers are written down.
     */
    private void startMissed(MissedInfo m, int minutes) {
        long now = System.currentTimeMillis();
        // it begins now, not where the slot began: the minutes since the alarm rang stay as they were, and the length counts from now
        int len = Plan.editPartAt(base, ov, LocalDate.parse(ev.day), Store.zone(), ev.src, m.title, minutes, m.kind, m.sub, now, ev.slotStartMs, partFromMin());
        Store.saveOverrides(this, base, ov);
        log(Ev.ack(now, ev.day, ev.src, ev.title, "R", m.title));
        log(Ev.ack(now, ev.day, m.src, m.title, "R", m.title));
        done("“" + m.title + "” for " + len + " min, then “" + ev.title + "”");
    }

    /** "Skip": the slot that is starting is left out for today and the next one begins now. Asks once, so a tap by mistake can be taken back. */
    private void askSkip(final SlotActions.Skipped skip) {
        String what = skip.nextIsSleep ? "It is left out for today and you go to sleep. Your saved routine does not change."
                : skip.nextTitle.isEmpty() ? "It is left out for today and the next slot starts now. Your saved routine does not change."
                : "It is left out for today and “" + skip.nextTitle + "” starts now. Your saved routine does not change.";
        final Glass.Sheet sheet = new Glass.Sheet(this, "Skip “" + slotName() + "”?", what);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Glass.main(this, "Skip", v -> {
            sheet.dismiss();
            if (ev.wake && base.wakeOff != Routine.OFF_NONE) {
                stopShake();
                removePage();
                showOffChallenge(() -> skipHere(skip));
            } else {
                skipHere(skip);
            }
        }));
        box.addView(Glass.quiet(this, "Not now", v -> sheet.dismiss()), Glass.wide(this, 6));
        sheet.body.addView(box);
        sheet.show();
    }

    /** "Change plan": replace the slot, carry the slot before on into it, or swap it with another one; or take it off for today. */
    private void askChange() {
        final LocalDate day = LocalDate.parse(ev.day);
        SlotSheets.changePlan(this, ev.day, ev.src, ev.title, ev.slotStartMs, ev.kind == AlarmPlanner.SLOT, new SlotSheets.ChangeHost() {
            @Override
            public void unchanged() {
                log(Ev.ack(System.currentTimeMillis(), ev.day, ev.src, ev.title, "C", ""));
                done(null);
            }

            @Override
            public void replace(String n, int mins, int kind, String sub) {
                // the same path as on the Home screen: the new plan begins now, the time since the alarm stays "No response" or "Delayed start"
                ReplaceFromNow.Placed p = SlotActions.changePart(AlarmActivity.this, ev.day, ev.src, ev.title, n, mins, ev.slotStartMs, false, kind, sub);
                done(SlotActions.placedText(AlarmActivity.this, n, p));
            }

            @Override
            public void continuePrevious(SlotActions.Prev prev, int minutes) {
                long until = SlotActions.continuePrevious(AlarmActivity.this, ev, prev, minutes);
                done("“" + prev.title + "” goes on. I will ask again at " + clock(until));
            }

            @Override
            public void swap(Routine.Block o, boolean places, boolean whole, int mins) {
                // the same path as on the Home screen: the trade begins now, what went by since the alarm stays as it was
                SlotActions.swapWith(AlarmActivity.this, ev.day, ev.src, ev.title, ev.slotStartMs, o.src, o.title, o.mins, places, whole ? 0 : mins);
                done("Swapped with " + o.title);
            }

            @Override
            public Runnable takeOff() {
                return AlarmActivity.this::takeOff;
            }
        });
    }

    /** The panels that open under the choices of this screen; opening one closes the others. */
    private final java.util.List<Expander.Part> panels = new java.util.ArrayList<>();

    private Expander.Part choice(String label) {
        final Expander.Part p = Expander.choice(this, body, label);
        panels.add(p);
        p.onToggled(open -> {
            if (!open) return;
            for (Expander.Part other : panels) if (other != p) other.setOpen(false, false);
        });
        return p;
    }

    /** The soft box inside an opened choice. */
    private LinearLayout panel(Expander.Part p) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(14));
        box.setBackground(Ui.box(this, Ui.SOFT, Ui.LINE, 14));
        p.body.addView(box, Ui.wide(this, 8));
        return box;
    }

    private void takeOff() {
        silence();
        applyEdit(true, "");
        log(Ev.ack(System.currentTimeMillis(), ev.day, ev.src, ev.title, "S", ""));
        done("Skipped for today");
    }

    /**
     * "Skip this slot": the slot that is starting is left out for today and the next one begins now. The first slot of the day asks for what
     * turns the wake-up alarm off first (a skip is not a way round it).
     */
    private void addSkipButton() {
        final SlotActions.Skipped skip = ev.kind == AlarmPlanner.SLOT || ev.kind == AlarmPlanner.START_AGAIN ? SlotActions.whatSkipping(this, ev) : null;
        if (skip == null) return;
        String label = skip.nextIsSleep ? "Skip this slot and go to sleep"
                : skip.nextTitle.isEmpty() ? "Skip this slot, start the next one now" : "Skip this slot, start “" + skip.nextTitle + "” now";
        addButton(label, false, v -> {
            if (ev.wake && base.wakeOff != Routine.OFF_NONE) {
                stopShake();
                showOffChallenge(() -> skipHere(skip));
            } else {
                skipHere(skip);
            }
        });
    }

    private void skipHere(SlotActions.Skipped skip) {
        stopShake();
        silence();
        removePage();
        SlotActions.Skipped result = SlotActions.skipSlot(this, ev);
        if (result == null) {
            done(null);
            return;
        }
        if (result.nextIsSleep) {
            // sleep begins when the person answers the bedtime question, right here
            ev = earlySleepEvent(ev.day, result.nextSrc, result.nextTitle, result.nextPlannedMs, result.nextEndMs);
            earlySleep = true;
            base = Store.load(this);
            ov = Store.overrides(this, base);   // with the slot that was just taken off
            showBedtime(false);
            return;
        }
        done(result.nextTitle.isEmpty() ? "The next slot has started" : "“" + result.nextTitle + "” has started");
    }

    private interface Minutes {
        void go(int minutes);
    }

    /**
     * Adds to {@code box} a − and + that move the minutes by five, a line saying what that means, and a button. With {@code clockMode} the
     * number shows the time that many minutes from now, otherwise the minutes themselves.
     */
    private void addStepper(LinearLayout box, int initial, int maxFit, final boolean clockMode, String go, final Minutes action) {
        final TextView caption = Ui.label(this, "", 13, Ui.MUTED, false);
        caption.setGravity(Gravity.CENTER_HORIZONTAL);
        final MinuteStepper[] st = new MinuteStepper[1];
        final Runnable draw = () -> {
            long at = System.currentTimeMillis() + st[0].minutes() * 60000L;
            caption.setText(clockMode ? st[0].minutes() + " min from now." : "Starts at " + clock(at) + ".");
        };
        st[0] = new MinuteStepper(this, initial, maxFit, m -> draw.run());
        if (clockMode) st[0].words(m -> clock(System.currentTimeMillis() + m * 60000L));
        box.addView(st[0].view, Ui.wide(this, 6));
        box.addView(caption, Ui.wide(this, 2));
        draw.run();
        box.addView(Ui.button(this, go, false, v -> action.go(st[0].minutes())), Ui.wide(this, 8));
    }

    // ------------------------------------------------------------------ the start of the day

    private void startDay() {
        stopShake();
        silence();
        SlotActions.startNow(this, ev);
        done("Your day has started.");
    }

    /** The quote on the screen: 0 is the quote of the day, 1 the next, and so on. */
    private int quoteN;

    /** Starting the day turns the alarm off, after what the person chose for it: nothing, sums, a pause, shaking or a sentence. */
    private void tryStartDay() {
        if (base.wakeOff == Routine.OFF_NONE) startDay();
        else showOffChallenge(this::startDay);
    }

    /** What the person has to do to turn the alarm off, in a line. */
    private String offHint() {
        switch (base.wakeOff) {
            case Routine.OFF_SUM:
                return "To turn this alarm off, solve three quick sums.";
            case Routine.OFF_PAUSE:
                return "To turn this alarm off, take a short pause and breathe.";
            case Routine.OFF_SHAKE:
                return "To turn this alarm off, shake your phone.";
            case Routine.OFF_TYPE:
                return "To turn this alarm off, type a short sentence.";
            default:
                return "";
        }
    }

    /** A motivating quote, with who said it and a way to see another. */
    private void addQuoteCard() {
        final LocalDate day = LocalDate.parse(ev.day);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(10));
        card.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, Ui.cardRadius()));
        final TextView q = Ui.label(this, "", 18, Ui.INK, true);
        q.setGravity(Gravity.CENTER);
        q.setLineSpacing(0, 1.15f);
        final TextView who = Ui.label(this, "", 13, Ui.MUTED, false);
        who.setGravity(Gravity.CENTER);
        final TextView more = Ui.label(this, "Another quote", 13, Ui.TEAL_DARK, true);
        more.setGravity(Gravity.CENTER);
        more.setPadding(dp(12), dp(10), dp(12), dp(6));
        final Runnable draw = () -> {
            WakeQuotes.Quote qt = WakeQuotes.quote(base.quoteLine(), day, quoteN);
            q.setText("“" + Tr.t(qt.text) + "”");
            who.setText(qt.author.isEmpty() ? "" : "— " + qt.author);
            who.setVisibility(qt.author.isEmpty() ? View.GONE : View.VISIBLE);
        };
        more.setOnClickListener(v -> {
            quoteN++;
            draw.run();
        });
        draw.run();
        if (Ui.fluid) {
            Glyph mark = new Glyph(this, Glyph.QUOTE, Ui.INK);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(26), dp(26));
            mp.gravity = Gravity.CENTER_HORIZONTAL;
            mp.bottomMargin = dp(6);
            card.addView(mark, mp);
        }
        card.addView(q);
        card.addView(who, Ui.wide(this, 6));
        // the person's own line is the only one there is: nothing else to show
        if (base.quoteLine().isEmpty()) {
            if (Ui.fluid) {   // a hairline, then "↻ Another quote"
                View rule = new View(this);
                rule.setBackgroundColor(Ui.LINE);
                card.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
                ((LinearLayout.LayoutParams) rule.getLayoutParams()).topMargin = dp(12);
                more.setText("\u21BB  " + Tr.t("Another quote"));
                more.setTextColor(Ui.MUTED);
            }
            card.addView(more, Ui.wide(this, 2));
        }
        body.addView(card, Ui.wide(this, 0));
    }

    private void showWakeUp() {
        stopShake();
        if (Ui.fluid) {
            showWakeUpFluid();
            return;
        }
        titleView.setText("Time to start your day");
        subView.setText(slotName() + "  ·  " + clock(ev.slotStartMs) + " to " + clock(ev.slotEndMs));
        body.removeAllViews();
        panels.clear();
        if (base.wakeQuoteOn) addQuoteCard();
        boolean hasNote = !slotNote().isEmpty();
        addNote(base.wakeQuoteOn ? 12 : 0);
        body.addView(question("Ready to start your day?"), Ui.wide(this, hasNote || base.wakeQuoteOn ? 14 : 0));
        String hint = offHint();
        if (!hint.isEmpty()) {
            TextView h = Ui.label(this, hint, 13, Ui.MUTED, false);
            h.setGravity(Gravity.CENTER_HORIZONTAL);
            body.addView(h, Ui.wide(this, 4));
        }
        addButton("Start my day", true, v -> tryStartDay());
        int fit = Math.min(120, fitMinutes());
        if (fit >= SlotPlay.STEP) {
            Expander.Part delay = choice("Delay the start");
            LinearLayout box = panel(delay);
            box.addView(Ui.label(this, "Start with a delay of", 14, Ui.MUTED, true));
            addStepper(box, base.wakeDelayMin, fit, false, "Delay my start", this::showQuote);
        }
        addSkipButton();
        if (base.wakeDayOff) {
            addButton("Take the day off", false, v -> DayOffDialog.confirm(this, this::silence, () -> done("Enjoy your day off.")));
        }
    }

    /** The wake-up page of Fluid Horizon: the pill, the clock, the slot, the quote, then Start my day with Delay and Take the day off beside each other. */
    private void showWakeUpFluid() {
        wakePill.setVisibility(View.VISIBLE);
        wakePillText.setText(Tr.t("Wake-up alarm") + " \u00B7 " + clock(ev.slotStartMs));
        titleView.setText(slotName());
        long mins = Math.max(0, (ev.slotEndMs - ev.slotStartMs) / 60000L);
        subView.setText(clock(ev.slotStartMs) + " \u2013 " + clock(ev.slotEndMs) + "  \u00B7  " + Routine.formatDuration((int) mins));
        subView.setFontFeatureSettings("tnum");
        body.removeAllViews();
        panels.clear();
        if (base.wakeQuoteOn) addQuoteCard();
        addNote(base.wakeQuoteOn ? 12 : 0);
        String hint = offHint();
        if (!hint.isEmpty()) {
            TextView h = Ui.label(this, hint, 13, Ui.MUTED, false);
            h.setGravity(Gravity.CENTER_HORIZONTAL);
            body.addView(h, Ui.wide(this, 10));
        }
        body.addView(Ui.cta(this, Tr.t("Start my day") + "  \u2713", v -> tryStartDay()), Ui.wide(this, 18));
        final int fit = Math.min(120, fitMinutes());
        final boolean canDelay = fit >= SlotPlay.STEP;
        final LinearLayout stepBox = new LinearLayout(this);
        stepBox.setOrientation(LinearLayout.VERTICAL);
        stepBox.setPadding(dp(14), dp(12), dp(14), dp(14));
        stepBox.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, 20));
        stepBox.setVisibility(View.GONE);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        if (canDelay) {
            int shown = Math.max(SlotPlay.STEP, Math.min(base.wakeDelayMin, fit));
            row.addView(frostedPill(Glyph.TIMER, Tr.t("Delay") + " " + shown + " " + Tr.t("min"), v -> {
                stepBox.setVisibility(stepBox.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }), new LinearLayout.LayoutParams(0, dp(50), 1f));
            stepBox.addView(Ui.label(this, "Start with a delay of", 14, Ui.MUTED, true));
            addStepper(stepBox, base.wakeDelayMin, fit, false, "Delay my start", this::showQuote);
        }
        if (base.wakeDayOff) {
            LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(0, dp(50), 1f);
            if (canDelay) dp2.leftMargin = dp(10);
            row.addView(frostedPill(Glyph.CALENDAR, Tr.t("Take the day off"), v ->
                    DayOffDialog.confirm(this, this::silence, () -> done("Enjoy your day off."))), dp2);
        }
        if (row.getChildCount() > 0) body.addView(row, Ui.wide(this, 12));
        if (canDelay) body.addView(stepBox, Ui.wide(this, 10));
        addSkipButton();
    }

    /** A frosted pill with a line icon and a word, for the quieter answers on the wake-up page. */
    private View frostedPill(int glyph, String label, View.OnClickListener click) {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.HORIZONTAL);
        p.setGravity(Gravity.CENTER);
        p.setBackground(Ui.box(this, Ui.SURFACE, 0, 999));
        p.setClickable(true);
        p.setOnClickListener(click);
        p.addView(new Glyph(this, glyph, Ui.INK), new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView t = Ui.label(this, label, 14, Ui.INK, true);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setFontFeatureSettings("tnum");
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = dp(8);
        p.addView(t, tp);
        return p;
    }

    /** The line to read before the start is put off. The alarm keeps ringing. */
    private void showQuote(final int minutes) {
        body.removeAllViews();
        body.addView(question("Before you put it off, read this."), Ui.wide(this, 0));
        LocalDate day = LocalDate.parse(ev.day);
        // another line than the one on the first screen
        WakeQuotes.Quote qt = WakeQuotes.quote(base.quoteLine(), day, base.wakeQuoteOn ? quoteN + 1 : 0);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(18), dp(16), dp(18));
        card.setBackground(Ui.box(this, Ui.AMBER_SOFT, Ui.LINE, 14));
        TextView q = Ui.label(this, "“" + Tr.t(qt.text) + "”", 18, Ui.INK, true);
        q.setGravity(Gravity.CENTER);
        q.setLineSpacing(0, 1.15f);
        card.addView(q);
        if (!qt.author.isEmpty()) {
            TextView who = Ui.label(this, "— " + qt.author, 13, Ui.MUTED, false);
            who.setGravity(Gravity.CENTER);
            card.addView(who, Ui.wide(this, 6));
        }
        body.addView(card, Ui.wide(this, 14));
        addButton("I am up. Start my day", true, v -> tryStartDay());
        addButton("Still delay by " + minutes + " min", false, v -> {
            if (base.wakeChallenge == Routine.CHALLENGE_NONE) confirmDelay(minutes);
            else showChallenge(minutes);
        });
        addButton("Back", false, v -> showWakeUp());
    }

    private void confirmDelay(int minutes) {
        silence();
        long until = SlotActions.startAfter(this, ev, minutes);
        done("I will ask again at " + clock(until));
    }

    /** The challenge for putting the day off: a few sums, or a sentence to type. */
    private void showChallenge(final int minutes) {
        body.removeAllViews();
        final Runnable passed = () -> confirmDelay(minutes);
        if (base.wakeChallenge == Routine.CHALLENGE_SUM) {
            addSums(3, passed);
        } else {
            String mine = base.typeLine(true);
            addTyping("Type this to put your day off", mine.isEmpty() ? WakeQuotes.phrase(rnd) : mine, passed);
        }
        addButton("I am up. Start my day", false, v -> tryStartDay());
    }

    // ------------------------------------------------------------------ turning the start-of-day alarm off

    /** The alarm keeps ringing until the challenge is done. */
    private void showOffChallenge(final Runnable passed) {
        body.removeAllViews();
        panels.clear();
        switch (base.wakeOff) {
            case Routine.OFF_PAUSE:
                addPause(passed);
                break;
            case Routine.OFF_SHAKE:
                addShake(passed);
                break;
            case Routine.OFF_TYPE:
                String mine = base.typeLine(false);
                addTyping("Type this to start your day", mine.isEmpty() ? WakeQuotes.startPhrase(rnd) : mine, passed);
                break;
            default:
                addSums(3, passed);
                break;
        }
        addButton("Back", false, v -> showWakeUp());
    }

    /** {@code rounds} sums one after the other; {@code passed} runs when the last one is right. */
    private void addSums(final int rounds, final Runnable passed) {
        final EditText answer = new EditText(this);
        answer.setSingleLine(true);
        answer.setTextColor(Ui.INK);
        answer.setGravity(Gravity.CENTER_HORIZONTAL);
        final TextView note = Ui.label(this, " ", 14, Ui.TEAL_DARK, false);
        note.setGravity(Gravity.CENTER_HORIZONTAL);
        final int[] done = {0};
        final PauseChallenge.Sum[] cur = {PauseChallenge.sum(rnd, 0)};
        final TextView step = Ui.label(this, "Sum 1 of " + rounds, 14, Ui.MUTED, false);
        step.setGravity(Gravity.CENTER_HORIZONTAL);
        body.addView(step, Ui.wide(this, 0));
        final TextView q = Ui.label(this, cur[0].question + " = ?", 32, Ui.INK, true);
        q.setGravity(Gravity.CENTER);
        body.addView(q, Ui.wide(this, 10));
        answer.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        answer.setHint("Your answer");
        body.addView(answer, Ui.wide(this, 14));
        body.addView(note, Ui.wide(this, 8));
        final Runnable check = () -> {
            if (PauseChallenge.answerMatches(answer.getText().toString(), cur[0].answer)) {
                done[0]++;
                if (done[0] >= rounds) {
                    passed.run();
                    return;
                }
                note.setText("Right! One more.");
                cur[0] = PauseChallenge.sum(rnd, done[0]);
                q.setText(cur[0].question + " = ?");
                step.setText("Sum " + (done[0] + 1) + " of " + rounds);
            } else {
                note.setText("Not quite. Try again.");
            }
            answer.setText("");
        };
        answer.setOnEditorActionListener((v, actionId, e) -> {
            check.run();
            return true;
        });
        addButton("Check", true, v -> check.run());
    }

    /** A sentence to type exactly; {@code passed} runs when it matches. */
    private void addTyping(String heading, final String phrase, final Runnable passed) {
        final EditText answer = new EditText(this);
        answer.setSingleLine(true);
        answer.setTextColor(Ui.INK);
        answer.setGravity(Gravity.CENTER_HORIZONTAL);
        final TextView note = Ui.label(this, " ", 14, Ui.TEAL_DARK, false);
        note.setGravity(Gravity.CENTER_HORIZONTAL);
        body.addView(question(heading), Ui.wide(this, 0));
        TextView p = Ui.label(this, "“" + phrase + "”", 18, Ui.INK, true);
        p.setGravity(Gravity.CENTER);
        p.setLineSpacing(0, 1.1f);
        body.addView(p, Ui.wide(this, 10));
        answer.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        answer.setHint("Type it here");
        answer.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16);
        body.addView(answer, Ui.wide(this, 14));
        body.addView(note, Ui.wide(this, 8));
        final Runnable check = () -> {
            if (PauseChallenge.phraseMatches(answer.getText().toString(), phrase)) {
                passed.run();
            } else {
                note.setText("Not the same yet. Check each word.");
            }
        };
        answer.setOnEditorActionListener((v, actionId, e) -> {
            check.run();
            return true;
        });
        addButton("Check", true, v -> check.run());
    }

    /** Four slow breaths: the circle grows while you breathe in and shrinks while you breathe out. */
    private void addPause(final Runnable passed) {
        final int breaths = 4;
        body.addView(question("Take a short pause"), Ui.wide(this, 0));
        final TextView phase = Ui.label(this, "Breathe in", 24, Ui.INK, true);
        phase.setGravity(Gravity.CENTER);
        body.addView(phase, Ui.wide(this, 10));
        BreatheView bv = new BreatheView(this);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(190), dp(190));
        bp.topMargin = dp(10);
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(bv, bp);
        final TextView count = Ui.label(this, "Breath 1 of " + breaths, 14, Ui.MUTED, false);
        count.setGravity(Gravity.CENTER);
        body.addView(count, Ui.wide(this, 8));
        body.addView(Ui.label(this, "The alarm stops when the last breath is done. Leaving this screen starts the breaths again.", 13,
                Ui.MUTED, false), Ui.wide(this, 8));
        bv.start(breaths, new BreatheView.Listener() {
            @Override
            public void phase(boolean in, int breath, int total) {
                // in the language of the app, so that what is on screen is compared with what would be put there
                String p = Tr.t(in ? "Breathe in" : "Breathe out");
                if (!p.contentEquals(phase.getText())) phase.setText(p);
                String c = Tr.t("Breath " + breath + " of " + total);
                if (!c.contentEquals(count.getText())) count.setText(c);
            }

            @Override
            public void done() {
                passed.run();
            }
        });
    }

    private SensorManager sensors;
    private SensorEventListener shakeListener;

    private void stopShake() {
        if (shakeListener != null && sensors != null) {
            try {
                sensors.unregisterListener(shakeListener);
            } catch (RuntimeException ignored) {
                // already gone
            }
        }
        shakeListener = null;
    }

    @Override
    protected void onDestroy() {
        stopShake();
        super.onDestroy();
    }

    /**
     * Shake the phone twenty times. A phone without a motion sensor gets three sums instead, so the alarm can always be turned off.
     */
    private void addShake(final Runnable passed) {
        stopShake();
        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        Sensor acc = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (acc == null) {
            body.addView(Ui.label(this, "This phone cannot tell when it is shaken, so here are three sums instead.", 14, Ui.MUTED, false),
                    Ui.wide(this, 0));
            addSums(3, passed);
            return;
        }
        final ShakeCounter counter = new ShakeCounter();
        body.addView(question("Shake your phone"), Ui.wide(this, 0));
        final TextView count = Ui.label(this, "0 of " + counter.target() + " shakes", 32, Ui.INK, true);
        count.setGravity(Gravity.CENTER);
        body.addView(count, Ui.wide(this, 14));
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(counter.target());
        body.addView(bar, Ui.wide(this, 14));
        body.addView(Ui.label(this, "Hold it firmly and shake it up and down. The alarm stops after the last shake.", 13, Ui.MUTED, false),
                Ui.wide(this, 14));
        shakeListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent e) {
                if (e.values == null || e.values.length < 3) return;
                boolean finished = counter.add(e.values[0], e.values[1], e.values[2], SystemClock.uptimeMillis());
                count.setText(counter.count() + " of " + counter.target() + " shakes");
                bar.setProgress(counter.count());
                if (finished) {
                    stopShake();
                    passed.run();
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        if (!sensors.registerListener(shakeListener, acc, SensorManager.SENSOR_DELAY_GAME)) {
            stopShake();
            body.removeAllViews();
            body.addView(Ui.label(this, "This phone cannot tell when it is shaken, so here are three sums instead.", 14, Ui.MUTED, false),
                    Ui.wide(this, 0));
            addSums(3, passed);
        }
    }

    // ------------------------------------------------------------------ plan your day (after a day off)

    private void showPlanAsk() {
        titleView.setText("Plan your day?");
        subView.setText("Your day is off");
        body.removeAllViews();
        panels.clear();
        body.addView(question("Plan your day now, later, or leave it?"), Ui.wide(this, 0));
        body.addView(Ui.label(this, "No alarm rings until you plan your day again.", 14, Ui.MUTED, false), Ui.wide(this, 10));
        addButton("Plan now", true, v -> {
            silence();
            DayOffDialog.openPlanner(this);
            done(null);
        });
        addButton("Later", false, v -> {
            silence();
            DayOffDialog.askLater(this, () -> done(null));
        });
        addButton("Leave it", false, v -> {
            silence();
            SlotActions.planLater(this, 0L);
            done("Enjoy your day off. Your alarms are back tomorrow.");
        });
    }

    // ------------------------------------------------------------------ a break is over

    private void showBreakEnd() {
        titleView.setText("Your break is over");
        subView.setText("Your break started at " + clock(ev.slotStartMs));
        body.removeAllViews();
        panels.clear();
        body.addView(question(ev.title.isEmpty() ? "Ready to get back to work?" : "Ready to get back to " + ev.title + "?"), Ui.wide(this, 0));
        addButton("Back to work", true, v -> {
            silence();
            AlarmScheduler.reschedule(this);
            done(null);
        });
        final long now = System.currentTimeMillis();
        if (SlotPlay.canExtendBreak(now, ev.slotEndMs)) {
            Expander.Part more = choice("More time");
            LinearLayout box = panel(more);
            box.addView(Ui.label(this, "Rest for", 14, Ui.MUTED, true));
            final int room = SlotPlay.roomMinutes(now, ev.slotEndMs);
            final TextView caption = Ui.label(this, "", 13, Ui.MUTED, false);
            caption.setGravity(Gravity.CENTER_HORIZONTAL);
            final MinuteStepper[] st = new MinuteStepper[1];
            final Runnable draw = () -> caption.setText("Back at " + clock(SlotPlay.breakEnd(System.currentTimeMillis(), st[0].minutes(), ev.slotEndMs)) + ".");
            st[0] = new MinuteStepper(this, 5, Math.max(room, SlotPlay.STEP), m -> draw.run());
            box.addView(st[0].view, Ui.wide(this, 6));
            box.addView(caption, Ui.wide(this, 2));
            draw.run();
            box.addView(Ui.button(this, "Add this time", false, v -> {
                silence();
                long until = SlotActions.extendBreak(this, st[0].minutes());
                done(until > 0 ? "Break extended until " + clock(until) : null);
            }), Ui.wide(this, 8));
        }
    }

    private void applyEdit(boolean skip, String newName) {
        if (skip) Plan.skipFrom(base, ov, LocalDate.parse(ev.day), ev.src, partFromMin());   // this part on; what was done before it stays
        else Plan.edit(base, ov, LocalDate.parse(ev.day), ev.src, false, newName);
        Store.saveOverrides(this, base, ov);
    }

    /** Minutes from the start of the slot to the part this alarm is for (0 for a slot in one piece: a slot changed in the middle is several parts). */
    private int partFromMin() {
        try {
            Plan.DayPlan dp = Plan.plan(base, ov, LocalDate.parse(ev.day), Store.zone());
            return SlotPlay.minutesBefore(dp, SlotPlay.indexOfPartStart(dp, ev.src, ev.slotStartMs));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ bedtime

    private void showBedtime(boolean again) {
        titleView.setText(earlySleep ? "Early sleep" : again ? "Asking again" : "Time to sleep");
        subView.setText("Planned bedtime " + clock(ev.plannedBedMs > 0 ? ev.plannedBedMs : ev.slotStartMs));
        body.removeAllViews();
        body.addView(question(earlySleep ? "Going to sleep early?" : "Are you going to sleep, or will it take more time?"), Ui.wide(this, 0));
        addButton("I am going to sleep", true, v -> {
            silence();
            sleepAt = System.currentTimeMillis();
            long planned = ev.plannedBedMs > 0 ? ev.plannedBedMs : ev.slotStartMs;
            options = Plan.wakeOptions(base, ov, LocalDate.parse(ev.day), sleepAt, Store.zone(), h24);
            chosen = 0;
            showWake(planned);
        });
        if (earlySleep) {
            addButton("Not yet", false, v -> finish());
            return;
        }
        addButton("It will take more time", false, v -> {
            silence();
            snooze = Suggestions.favouriteSnooze(Store.history(this).events());
            showSnooze();
        });
    }

    private void showSnooze() {
        body.removeAllViews();
        body.addView(question("Remind me again after how long?"), Ui.wide(this, 0));
        final int[] presets = {10, 15, 30, 60};
        final LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(chips, Ui.wide(this, 14));
        final EditText custom = new EditText(this);
        custom.setInputType(InputType.TYPE_CLASS_NUMBER);
        custom.setSingleLine(true);
        custom.setHint("or type minutes");
        custom.setTextColor(Ui.INK);
        custom.setGravity(Gravity.CENTER_HORIZONTAL);
        body.addView(custom, Ui.wide(this, 10));

        // What it costs: sleep lost before the alarm, which stays where it is.
        int sleepNow = 0;
        int planned = 0;
        int before = 0;
        try {
            Plan.WakeOption first = Plan.wakeOptions(base, ov, LocalDate.parse(ev.day), System.currentTimeMillis(), Store.zone(), h24).get(0);
            sleepNow = first.sleepMin;
            planned = first.plannedMin;
            before = SnoozeCost.snoozedBefore(Store.history(this).events(), ev.day);
        } catch (RuntimeException ignored) {
            // the cost is only a help: the choice works without it
        }
        final int fSleepNow = sleepNow;
        final int fPlanned = planned;
        final int fBefore = before;
        final TextView cost = Ui.label(this, "", 14, Ui.INK, false);
        cost.setPadding(dp(14), dp(12), dp(14), dp(12));
        cost.setBackground(Ui.box(this, Ui.AMBER_SOFT, Ui.LINE, 14));
        cost.setLineSpacing(0, 1.12f);
        body.addView(cost, Ui.wide(this, 14));
        final Runnable showCost = () -> {
            int minutes = snooze;
            String typed = custom.getText().toString().trim();
            if (!typed.isEmpty()) {
                try {
                    minutes = Math.min(360, Integer.parseInt(typed));
                } catch (NumberFormatException e) {
                    minutes = 0;
                }
            }
            List<String> lines = fSleepNow > 0 ? SnoozeCost.lines(minutes, fSleepNow, fPlanned, fBefore) : new java.util.ArrayList<String>();
            if (lines.isEmpty()) {
                cost.setVisibility(View.GONE);
                return;
            }
            cost.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder();
            for (String l : lines) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(l);
            }
            cost.setText(sb.toString());
        };
        custom.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                showCost.run();
            }
        });
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            showCost.run();
            chips.removeAllViews();
            for (final int m : presets) {
                Button b = Ui.button(this, m + " min", m == snooze, v -> {
                    snooze = m;
                    custom.setText("");
                    draw[0].run();
                });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                p.rightMargin = dp(6);
                chips.addView(b, p);
            }
        };
        boolean isPreset = false;
        for (int m : presets) if (m == snooze) isPreset = true;
        if (!isPreset) custom.setText(String.valueOf(snooze));
        draw[0].run();
        addButton("Remind me", true, v -> {
            int minutes = snooze;
            String typed = custom.getText().toString().trim();
            if (!typed.isEmpty()) {
                try {
                    minutes = Integer.parseInt(typed);
                } catch (NumberFormatException e) {
                    minutes = -1;
                }
            }
            if (minutes < 1 || minutes > 360) {
                Lang.toast(this, "Pick between 1 and 360 minutes", Toast.LENGTH_SHORT).show();
                return;
            }
            long now = System.currentTimeMillis();
            AlarmState st = Store.alarmState(this);
            st.reaskAt = now + minutes * 60000L;
            st.reaskBedMs = ev.plannedBedMs > 0 ? ev.plannedBedMs : ev.slotStartMs;
            st.reaskDay = ev.day;
            st.reaskSrc = ev.src;
            st.reaskTitle = ev.title;
            Store.saveAlarmState(this, st);
            log(Ev.snooze(now, ev.day, minutes));
            done("I will ask again at " + clock(st.reaskAt));
        });
        addButton("Back", false, v -> showBedtime(ev.kind == AlarmPlanner.REASK));
    }

    private void showWake(final long plannedBed) {
        body.removeAllViews();
        long late = Math.max(0, (sleepAt - plannedBed) / 60000L);
        long soon = Math.max(0, (plannedBed - sleepAt) / 60000L);
        subView.setText("Going to sleep at " + clock(sleepAt)
                + (late >= 5 ? ", " + Routine.formatDuration((int) late) + " after your plan" : "")
                + (soon >= 5 ? ", " + Routine.formatDuration((int) soon) + " before your plan" : ""));
        if (options.size() == 1) {
            Plan.WakeOption o = options.get(0);
            body.addView(question("Good night. I will wake you at " + clock(o.wakeMs) + "."), Ui.wide(this, 0));
            addButton("Set the alarm", true, v -> confirmWake(plannedBed));
            addButton("Back", false, v -> showBedtime(ev.kind == AlarmPlanner.REASK));
            return;
        }
        body.addView(question("When do you want to wake up?"), Ui.wide(this, 0));
        String[] heads = {"Normal schedule", "Shift my day later", "Skip the slots I sleep through"};
        for (int i = 0; i < options.size(); i++) {
            final int idx = i;
            final Plan.WakeOption o = options.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            boolean sel = i == chosen && o.fits;
            card.setBackground(Ui.box(this, sel ? Ui.TONAL : Ui.SURFACE, sel ? Ui.TEAL : Ui.LINE, 14));
            card.setAlpha(o.fits ? 1f : 0.55f);
            TextView head = Ui.label(this, heads[Math.min(i, 2)] + "  ·  " + clock(o.wakeMs), 17, Ui.INK, true);
            card.addView(head);
            for (String note : o.notes) {
                card.addView(Ui.label(this, note, 13, Ui.MUTED, false), Ui.wide(this, 3));
            }
            if (o.fits) {
                card.setOnClickListener(v -> {
                    chosen = idx;
                    showWake(plannedBed);
                });
            }
            body.addView(card, Ui.wide(this, 12));
        }
        body.addView(Ui.label(this, "These changes are for tomorrow only. To change your routine for good, edit it in the app.",
                13, Ui.MUTED, false), Ui.wide(this, 14));
        addButton("Set the alarm", true, v -> confirmWake(plannedBed));
        addButton("Back", false, v -> showBedtime(ev.kind == AlarmPlanner.REASK));
    }

    private void confirmWake(long plannedBed) {
        Plan.WakeOption o = options.get(Math.max(0, Math.min(chosen, options.size() - 1)));
        if (!o.fits) o = options.get(0);
        Plan.commit(base, ov, LocalDate.parse(ev.day), o);
        Store.saveOverrides(this, base, ov);
        AlarmState st = Store.alarmState(this);
        st.reaskAt = 0;
        Store.saveAlarmState(this, st);
        log(Ev.sleep(sleepAt, ev.day, plannedBed, o.type, o.shiftMin));
        if (earlySleep) SlotActions.sleepEarly(this, ev.day, ev.src, sleepAt);   // sleep begins now, and the bedtime question stays quiet
        done("Good night. Alarm set for " + clock(o.wakeMs));
    }
}
