package app.dinacharya.wallpaper;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** The Routine tab: your routines (weekday, weekend…), their days, start time, slots and activity types. */
final class RoutinePage extends Page {
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int MENU_ADD = 1, MENU_NOTE = 2, MENU_DELETE = 3, MENU_DUPLICATE = 4, MENU_WAKE = 5;

    /** Selections from this number up are temporary routines: TEMP_BASE + i = temps.get(i). */
    private static final int TEMP_BASE = 1000;
    /** Which routine is being edited: 0 = the main one, k = others.get(k - 1), TEMP_BASE + i = temps.get(i). */
    private int sel;
    private LinearLayout chipsBox;
    private LinearLayout daysBox;
    private LinearLayout routineActions;
    private TextView anchorLabel;
    private Button timeBtn;
    private TextView facts;
    private LinearLayout allotBox;
    private Segmented modeSeg;
    private LinearLayout alarmBanner;
    private DayLine rowsBox;
    private LinearLayout typesBox;
    private RowDragger dragger;
    /** The rows as they are drawn now, one for each slot that is shown. They are brought up to date in place ({@link #updateTimes}). */
    private final List<Row> rows = new ArrayList<>();
    /** The one slot whose settings are open (null for none), and its place, by which it is found again when the routine was read anew. */
    private Routine.Block openRow;
    private int openAt = -1;
    private boolean busy;

    RoutinePage(MainActivity host) {
        super(host);
    }

    private abstract static class Watcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int a, int b, int c) {
        }

        @Override
        public void onTextChanged(CharSequence s, int a, int b, int c) {
        }

        @Override
        public void afterTextChanged(Editable e) {
            changed(e.toString());
        }

        abstract void changed(String s);
    }

    private abstract static class Picked implements AdapterView.OnItemSelectedListener {
        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }

    // ------------------------------------------------------------------ small helpers

    private Routine main() {
        return a.routine();
    }

    /** The routine being edited. */
    private Routine sched() {
        if (sel >= TEMP_BASE) {
            int i = sel - TEMP_BASE;
            if (i < main().temps.size()) return main().temps.get(i);
            sel = 0;
        }
        if (sel > main().others.size()) sel = 0;
        return main().routineAt(sel);
    }

    private boolean tempSelected() {
        return sel >= TEMP_BASE && sel - TEMP_BASE < main().temps.size();
    }

    /** "Today", "Tomorrow" or "Mon 26 Oct". */
    private String dateText(LocalDate d) {
        LocalDate today = LocalDate.now(Store.zone());
        if (d.equals(today)) return "Today";
        if (d.equals(today.plusDays(1))) return "Tomorrow";
        return d.format(DateTimeFormatter.ofPattern("EEE d MMM", Lang.locale()));
    }

    private int dp(float v) {
        return a.dp(v);
    }

    private TextView label(String text, float sp, int color, boolean bold) {
        return Ui.label(a, text, sp, color, bold);
    }

    private Button button(String text, boolean primary, View.OnClickListener click) {
        return Ui.button(a, text, primary, click);
    }

    private LinearLayout.LayoutParams wide(float top) {
        return Ui.wide(a, top);
    }

    private LinearLayout.LayoutParams wrap(float top) {
        return Ui.wrap(a, top);
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout pair(Button left, Button right) {
        LinearLayout l = row();
        LinearLayout.LayoutParams x = new LinearLayout.LayoutParams(0, WRAP, 1f);
        x.rightMargin = dp(5);
        LinearLayout.LayoutParams y = new LinearLayout.LayoutParams(0, WRAP, 1f);
        y.leftMargin = dp(5);
        l.addView(left, x);
        l.addView(right, y);
        return l;
    }

    private int kindColor(int kind) {
        return Ui.T.kinds[Math.max(0, Math.min(Routine.SLEEP, kind))];
    }

    private static String nameOf(Routine.Block b) {
        String t = b.title == null ? "" : b.title.trim();
        return t.isEmpty() ? Routine.KIND_NAMES[b.kind] : t;
    }

    private static int mixWhite(int c, float f) {
        int r = Math.round(((c >> 16) & 255) * (1 - f) + 255 * f);
        int g = Math.round(((c >> 8) & 255) * (1 - f) + 255 * f);
        int b = Math.round((c & 255) * (1 - f) + 255 * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** A chip on the page: one of the routines, or a type of activity. */
    private TextView chip(String text, boolean on, int fill, View.OnClickListener click) {
        TextView t = label(text, 14, on ? Ui.BTN_INK : Ui.INK, on);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setPadding(dp(14), dp(9), dp(14), dp(9));
        t.setBackground(on ? Ui.pressable(a, Ui.BTN, 0, 22, DaySky.alpha(Ui.BTN_INK, 0.24f)) : Ui.pressable(a, 0x00FFFFFF, Ui.LINE, 22, Ui.RIPPLE));
        t.setOnClickListener(click);
        return t;
    }

    private TextView outlineChip(String text, View.OnClickListener click) {
        TextView t = label(text, 14, Ui.TEAL_DARK, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setPadding(dp(14), dp(9), dp(14), dp(9));
        t.setBackground(Ui.pressable(a, Ui.SURFACE, Ui.TEAL, 18, Ui.RIPPLE));
        t.setOnClickListener(click);
        return t;
    }

    /** Saves, then lets every tab and the home screen know. */
    private void changed() {
        a.persist();
        a.routineChanged();
    }

    // ------------------------------------------------------------------ building

    @Override
    String hint() {
        return "This is your saved routine. A change here stays until you change it again. A slot that has already started today cannot be changed here: "
                + "to change today, use Change plan on Home.";
    }

    @Override
    void build(LinearLayout body) {
        if (Kit.clean()) {   // one button with both
            final View[] at = new View[1];
            at[0] = Kit.action(a, Glyph.MORE, "More", v -> {
                GlassMenu gm = new GlassMenu(a);
                gm.add(1, "Templates");
                gm.add(2, "Share");
                gm.show(id -> {
                    if (id == 1) openTemplates();
                    else openShare();
                });
            });
            body.addView(Kit.head(a, Glyph.CLOCK, "Routine", null, at[0]).view, wide(0));
        } else {
            body.addView(Kit.head(a, Glyph.CLOCK, "Routine", Kit.twilight() ? "Your day, slot by slot" : null,
                    Kit.action(a, Glyph.GRID, "Templates", v -> openTemplates()),
                    Kit.action(a, Glyph.SHARE, "Share", v -> openShare())).view, wide(0));
        }

        // For a person with no schedule of their own yet: the days for an exam come first.
        makeExam();
        body.addView(examBox, wide(16));

        // Which routine, and on which days: the chips stand on the page and run to its edge.
        LinearLayout pick = column();
        body.addView(pick, wide(Kit.clean() ? 0 : 4));
        a.mark("routines", pick);   // for the guided walkthrough
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        hs.setPadding(dp(16), 0, dp(16), 0);
        chipsBox = row();
        hs.addView(chipsBox, new ViewGroup.LayoutParams(WRAP, WRAP));
        LinearLayout.LayoutParams hl = wide(4);
        hl.leftMargin = -dp(16);
        hl.rightMargin = -dp(16);
        pick.addView(hs, hl);
        daysBox = row();
        routineActions = row();
        if (Kit.twilight()) {
            pick.addView(daysBox, wide(8));
            pick.addView(routineActions, wide(8));
        }

        // The days of the routine and the start of the day come first, then the day itself.
        if (!Kit.twilight()) {
            LinearLayout days = Kit.card(a);
            days.addView(label("Days of this routine", 16, Ui.INK, true), wide(0));
            days.addView(daysBox, wide(12));
            days.addView(routineActions, wide(12));
            body.addView(days, wide(12));
        }
        addStart(body);
        if (Kit.twilight()) {
            TextView slots = Ui.eyebrow(a, "Slots");
            slots.setPaddingRelative(dp(6), 0, 0, 0);
            body.addView(slots, wide(20));
        }
        LinearLayout how = row();
        how.setPaddingRelative(dp(6), 0, 0, 0);
        how.addView(new Glyph(a, Glyph.EDIT, Ui.MUTED), new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView says = label("Tap a slot to open and edit it. Hold it to move it.", 13, Ui.MUTED, false);
        LinearLayout.LayoutParams hl2 = Kit.grow();
        hl2.setMarginStart(dp(8));
        how.addView(says, hl2);
        body.addView(how, wide(Kit.twilight() ? 2 : 18));
        rowsBox = new DayLine(a, this::tick);
        body.addView(rowsBox, wide(8));
        a.mark("slots", rowsBox);
        dragger = new RowDragger(rowsBox, scroll, dp(rowGap()), dp(80), dp(30), (from, to) -> moveSlot(from, to));
        LinearLayout add = row();
        add.addView(Kit.answer(a, true, Glyph.PLUS, "Add slot", v -> showAddDialog(defaultAddAfter())), new LinearLayout.LayoutParams(0, MATCH, 1f));
        LinearLayout.LayoutParams restLp = new LinearLayout.LayoutParams(0, MATCH, 1f);
        restLp.setMarginStart(dp(Kit.sunrise() ? 10 : 8));
        add.addView(Kit.answer(a, false, Glyph.COFFEE, "Add rests", v -> addRests()), restLp);
        body.addView(add, wide(18));
        alarmBanner = column();
        body.addView(alarmBanner, wide(12));
        Expander.Part help = Expander.more(a, body, "How to edit slots", "routine_help", false);
        help.body.addView(label("Tap a slot for its name, type, length, alarm and more. Hold it and drag to move it. Swipe a slot left to delete it, right to add one below it. "
                + "The day keeps its length: minutes only move from one slot to another.", 13, Ui.MUTED, false), wide(2));
        // Activity types (shared by all routines).
        LinearLayout types = Expander.card(a, body, "Activity types", "Give a slot a type", "Study, Exercise, Meal and the rest, by category",
                "routine_types", false).body;
        types.addView(label("An activity type is a kind of activity inside a category, for example Study inside Task. "
                + "Pick it on any slot. The home screen shows it under the slot's name; reports and goals count it. "
                + "Tap a type to remove it.", 13, Ui.MUTED, false), wide(4));
        typesBox = column();
        types.addView(typesBox, wide(6));
        a.addFooter(body);
        refreshExam();
    }

    /** The room between two slots, in dp. */
    private static float rowGap() {
        return Kit.sunrise() ? 4 : Kit.clean() ? 3 : 1;
    }

    /** The start of the day: which time is set (wake-up or first task), the time in large light digits, and what follows from it. */
    private void addStart(LinearLayout body) {
        LinearLayout card = Kit.twilight() ? Kit.hero(a, Ui.SURFACE) : Kit.card(a);
        body.addView(card, wide(12));
        a.mark("startday", card);
        LinearLayout head = row();
        if (Kit.twilight()) {
            View orb = Kit.orb(a, Glyph.SUNRISE, Ui.night ? 0xFFF2BF5B : 0xFF805600, Ui.T.bg, 48);
            LinearLayout.LayoutParams ol = (LinearLayout.LayoutParams) orb.getLayoutParams();
            ol.setMargins(dp(-6), dp(-6), dp(-6), dp(-6));
            head.addView(orb, ol);
        } else {
            head.addView(Kit.badge(a, Glyph.SUNRISE, 0));
        }
        LinearLayout words = column();
        words.addView(label("Start of day", 16, Ui.INK, true), wide(0));
        startSub = label("Set one time, the day follows", 14, Ui.MUTED, false);
        words.addView(startSub, wide(0));
        LinearLayout.LayoutParams wl = Kit.grow();
        wl.setMarginStart(dp(Kit.twilight() ? 22 : 16));
        head.addView(words, wl);
        final Glyph arrow = new Glyph(a, Glyph.CHEVRON_DOWN, Ui.MUTED);
        head.addView(arrow, Kit.start(a, dp(22), dp(22), 10));
        card.addView(head, wide(0));
        final LinearLayout outer = card;
        card = column();
        outer.addView(card, wide(0));
        startBody = card;
        startOpen = Expander.isOpen(a, START_KEY, false);
        final LinearLayout inside = card;
        final Runnable fold = () -> {
            inside.setVisibility(startOpen ? View.VISIBLE : View.GONE);
            arrow.setRotation(startOpen ? 180 : 0);
            head.setContentDescription(Lang.tr("Start of day") + ", " + Lang.tr(startOpen ? "details shown. Tap to hide." : "details hidden. Tap to show."));
            drawStartSub();
        };
        fold.run();
        head.setClickable(true);
        head.setFocusable(true);
        head.setMinimumHeight(dp(48));
        head.setOnClickListener(v -> {
            startOpen = !startOpen;
            Expander.save(a, START_KEY, startOpen);
            fold.run();
        });
        modeSeg = new Segmented(a, new String[]{"Wake-up time", "First task time"});
        modeSeg.setListener(i -> setMode(i == 1 ? Routine.MODE_TASK : Routine.MODE_WAKE));
        card.addView(modeSeg, wide(14));
        LinearLayout time = row();
        LinearLayout at = column();
        anchorLabel = label("I wake up at", 12, Ui.MUTED, false);
        at.addView(anchorLabel, wide(0));
        timeBtn = new Button(a);
        timeBtn.setAllCaps(false);
        timeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
        timeBtn.setTypeface(Kit.sunrise() ? Ui.head() : Typeface.create("sans-serif-light", Typeface.NORMAL));
        timeBtn.setIncludeFontPadding(false);
        timeBtn.setTextColor(Ui.INK);
        timeBtn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        timeBtn.setStateListAnimator(null);
        timeBtn.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        timeBtn.setPadding(0, dp(2), 0, dp(2));
        timeBtn.setMinHeight(dp(56));
        timeBtn.setMinimumHeight(dp(56));
        timeBtn.setOnClickListener(v -> pickTime());
        at.addView(timeBtn, wide(0));
        time.addView(at, Kit.grow());
        time.addView(Kit.action(a, Glyph.EDIT, "Change the time", v -> pickTime()));
        card.addView(time, wide(14));
        facts = label("", 12, Ui.MUTED, false);
        facts.setLineSpacing(dp(2), 1f);
        card.addView(facts, wide(8));
        // How the day is shared by type: one tap away, so the card stays short.
        allotBox = Expander.more(a, card, "Time by type", "routine_allot", false).body;
    }

    private static final String START_KEY = "routine_start";
    private TextView startSub;
    private LinearLayout startBody;
    private boolean startOpen;

    /** The line under "Start of day": the time while the card is closed, what the card does while it is open. */
    private void drawStartSub() {
        if (startSub == null || timeBtn == null) return;
        String at = timeBtn.getText().toString().replace('\n', ' ').trim();
        startSub.setText(startOpen || at.isEmpty() ? Lang.tr("Set one time, the day follows")
                : Lang.tr(modeSeg != null && modeSeg.selected() == 1 ? "First task time" : "Wake-up time") + ": " + at);
    }

    /** The day whose routine was opened last: the tab opens on the routine of today, and again when the day has turned. */
    private long openedFor = Long.MIN_VALUE;

    private void openToday() {
        LocalDate d = LocalDate.now(Store.zone());
        if (openedFor == d.toEpochDay()) return;
        openedFor = d.toEpochDay();
        int i = placeOfToday();
        if (i >= 0) sel = i;
    }

    /** Where the routine of today is among the chips, or -1. */
    private int placeOfToday() {
        Routine m = main(), t = m.forDay(LocalDate.now(Store.zone()));
        for (int i = 0; i < m.temps.size(); i++) if (m.temps.get(i) == t) return TEMP_BASE + i;
        for (int i = 0; i <= m.others.size(); i++) if (m.routineAt(i) == t) return i;
        return -1;
    }

    /** Called while the tab is seen: the line of the time moves on, and when the next slot has begun the rows are drawn again. */
    private void tick() {
        if (rowsBox == null || a.isFinishing()) return;
        Routine.Schedule sc = sched().compute();
        int was = nowMinute, is = nowIn(sched(), sc);
        if (was == is && is >= 0) return;
        if (slotAt(sc, was) != slotAt(sc, is)) {   // the next slot has begun: its row is lit, in place
            nowMinute = is;
            updateTimes(sc);
            return;
        }
        nowMinute = is;
        rowsBox.move(is >= 0 ? is : clockIn(sc), is >= 0);
    }

    private static int slotAt(Routine.Schedule sc, int minute) {
        for (int i = 0; i < sc.slots.size(); i++) if (minute >= sc.slots.get(i).start && minute < sc.slots.get(i).end) return i;
        return -1;
    }

    @Override
    void refresh() {
        if (!built()) return;
        main().pruneTemps(LocalDate.now(Store.zone()));
        openToday();
        refreshAlarmBanner();
        rebuildPicker();
        rebuildRows();
        refreshStart();
        refreshExam();
    }

    @Override
    void hidden() {
        a.flushSave();
        rememberExamDone();   // the person has left the tab with a schedule of their own: the section does not come back
    }

    /** The slots are drawn again only when something changed (or the day turned: the dates read Today and Tomorrow). */
    @Override
    long key() {
        return LocalDate.now(Store.zone()).toEpochDay();
    }

    @Override
    long maxAgeMs() {
        return 6L * 3600000L;
    }

    @Override
    void alarmsChanged() {
        refreshAlarmBanner();
        if (rowsBox != null) rebuildRows();   // the bells on the slots show the new state
    }

    /** While alarms are off, says so at the top, because the bells on the slots do nothing then. */
    private void refreshAlarmBanner() {
        if (alarmBanner == null) return;
        alarmBanner.removeAllViews();
        if (a.routine().alarmOn) return;
        LinearLayout card = Kit.row(a, null, "Alarms are off", "The alarms on the slots do not ring until you turn them on.", null);
        card.setPadding(dp(18), dp(8), dp(8), dp(8));
        card.setBackground(Ui.box(a, Ui.AMBER_SOFT, 0, Kit.cardR()));
        TextView on = label("Turn on", 14, Ui.INK, true);
        on.setGravity(Gravity.CENTER);
        on.setMinHeight(dp(48));
        on.setPadding(dp(14), 0, dp(14), 0);
        on.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 24, Ui.RIPPLE));
        on.setOnClickListener(v -> a.extras.enableAlarms());
        card.addView(on);
        alarmBanner.addView(card, wide(0));
    }

    private void askTurnOnAlarms() {
        new DBuilder(a)
                .setTitle("Alarms are off")
                .setMessage("Turn them on so the alarms on your slots ring when a slot starts?")
                .setPositiveButton("Turn on", (d, w) -> a.extras.enableAlarms())
                .setNegativeButton("Not now", null)
                .show();
    }

    // ------------------------------------------------------------------ routines and days

    private void rebuildPicker() {
        chipsBox.removeAllViews();
        Routine m = main();
        List<Routine> all = m.all();
        int today = placeOfToday();
        for (int k = 0; k < all.size(); k++) {
            final int idx = k;
            String name = all.get(k).name + (all.size() > 1 && k == today ? " \u00B7 " + Lang.tr("Today") : "");
            View c = Kit.choice(a, name, k == sel, -1, v -> {
                if (sel == idx) return;
                a.flushSave();
                sel = idx;
                openRow = null;
                refresh();
            });
            c.setOnLongClickListener(v -> {
                sel = idx;
                refresh();
                askRename();
                return true;
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(WRAP, WRAP);
            p.rightMargin = dp(8);
            chipsBox.addView(c, p);
        }
        for (int i = 0; i < m.temps.size(); i++) {
            final int idx = TEMP_BASE + i;
            View c = Kit.choice(a, dateText(m.temps.get(i).tempDate), idx == sel, Glyph.CALENDAR, v -> {
                if (sel == idx) return;
                a.flushSave();
                sel = idx;
                openRow = null;
                refresh();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(WRAP, WRAP);
            p.rightMargin = dp(8);
            chipsBox.addView(c, p);
        }
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(WRAP, WRAP);
        np.rightMargin = dp(8);
        chipsBox.addView(Kit.choice(a, "New routine", false, Glyph.PLUS, v -> askNewRoutine()), np);

        daysBox.removeAllViews();
        routineActions.removeAllViews();
        routineActions.setVisibility(View.VISIBLE);
        if (tempSelected()) {
            daysBox.setVisibility(View.GONE);
            Routine t = sched();
            routineActions.addView(label("Only for " + dateText(t.tempDate) + ". After that day the usual routine comes back.",
                    12, Ui.MUTED, false), new LinearLayout.LayoutParams(0, WRAP, 1f));
            routineActions.addView(outlineChip("Date", v -> askTempDate()));
            LinearLayout.LayoutParams delp = new LinearLayout.LayoutParams(WRAP, WRAP);
            delp.leftMargin = dp(6);
            routineActions.addView(outlineChip("Delete", v -> confirmDeleteTemp()), delp);
            return;
        }
        if (!m.hasWeek()) {
            daysBox.setVisibility(View.GONE);
            routineActions.addView(label("Want a different day on weekends or exam days? Add another routine and pick its days.",
                    12, Ui.MUTED, false), new LinearLayout.LayoutParams(0, WRAP, 1f));
            return;
        }
        daysBox.setVisibility(View.VISIBLE);
        for (int d = 0; d < 7; d++) {
            final int day = d;
            boolean mine = m.dayUse[d] == sel;
            TextView t = label(Routine.DAY_SHORT[d].substring(0, 2), 13, mine ? Ui.ON_FILL : Ui.MUTED, mine);
            t.setGravity(Gravity.CENTER);
            t.setBackground(mine ? Ui.box(a, Ui.TEAL, 0, 20) : Ui.pressable(a, Ui.SOFT, Ui.LINE, 20, Ui.RIPPLE));
            t.setContentDescription(Routine.DAY_SHORT[d] + (mine ? ": uses this routine" : ": uses " + m.routineAt(m.dayUse[d]).name));
            t.setOnClickListener(v -> toggleDay(day));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(38), 1f);
            if (d > 0) p.leftMargin = dp(4);
            daysBox.addView(t, p);
        }
        int count = 0;
        for (int d = 0; d < 7; d++) if (m.dayUse[d] == sel) count++;
        String used = count == 0 ? "Not used on any day yet: tap the days that should follow it."
                : count == 1 ? "Used on 1 day. Tap a day to change." : "Used on " + count + " days. Tap a day to change.";
        routineActions.addView(label(used, 12, Ui.MUTED, false), new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView rename = outlineChip("Rename", v -> askRename());
        routineActions.addView(rename);
        if (sel > 0) {
            TextView del = outlineChip("Delete", v -> confirmDeleteRoutine());
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(WRAP, WRAP);
            p.leftMargin = dp(6);
            routineActions.addView(del, p);
        }
    }

    private void toggleDay(int d) {
        Routine m = main();
        String snap = a.snapshot();
        if (m.dayUse[d] == sel) {
            if (sel == 0) {
                a.toastText("Every day needs a routine. Pick another routine, then tap this day to give it to that one.");
                return;
            }
            m.dayUse[d] = 0;
        } else {
            m.dayUse[d] = sel;
        }
        changed();
        a.undoable(Routine.DAY_SHORT[d] + " now follows “" + m.routineAt(m.dayUse[d]).name + "”.", snap);
    }

    /** Which routine a date would follow without a temporary one: the main routine, or one of the others. */
    private int usualFor(LocalDate d) {
        return main().useOn(d);
    }

    /**
     * The one place a routine is made. The sheet asks for the name, what it starts from, and whether it is recurring (on the days
     * ticked) or one-time (on a date, removed afterwards). Weekly routines are kept in {@code others}, one-time ones in {@code temps}.
     */
    private void askNewRoutine() {
        if (!a.requirePro(DayPass.ROUTINES, "Weekday, weekend and one-time routines", this::askNewRoutine)) return;
        final Routine m = main();
        final LocalDate today = LocalDate.now(Store.zone());
        final boolean[] oneTime = {false};
        final boolean[] days = new boolean[7];
        if (!m.hasWeek()) {   // the first extra routine is most often the weekend, which the name below says too
            days[5] = true;
            days[6] = true;
        }
        final LocalDate[] date = {today.plusDays(1)};
        final int[] dateChoice = {1};   // 0 today, 1 tomorrow, 2 a date picked from the calendar
        final boolean[] touchedFrom = {false};

        final EditText name = new EditText(a);
        name.setSingleLine(true);
        name.setText(m.hasWeek() ? "Exam day" : "Weekend");
        name.setSelectAllOnFocus(true);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Routine.MAX_NAME_LEN)});

        final Spinner from = new GlassSpinner(a);
        // The first choice, and the one a recurring routine starts on, is a day with only the wake-up alarm and Sleep; the rest are copies
        List<String> names = new ArrayList<>();
        names.add("Empty day");
        for (Routine r : m.all()) names.add("Copy of “" + r.name + "”");
        final int firstTemplate = names.size();   // from here on, the ready-made templates
        for (int t = 0; t < RoutineTemplates.count(); t++) names.add("Template: " + RoutineTemplates.name(t));
        ArrayAdapter<String> ad = Lang.adapter(a, android.R.layout.simple_spinner_item, names);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        from.setAdapter(ad);
        from.setSelection(0);
        final String defaultName = name.getText().toString();
        final String[] autoName = {defaultName};   // the name the sheet filled in itself, so a name the person typed is never replaced
        from.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View v, int pos, long id) {
                String target = pos >= firstTemplate ? RoutineTemplates.name(pos - firstTemplate) : defaultName;
                if (name.getText().toString().equals(autoName[0])) {
                    name.setText(target);
                    autoName[0] = target;
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
        from.setOnTouchListener((v, e) -> {
            touchedFrom[0] = true;
            return false;
        });

        final LinearLayout nameBox = column();
        nameBox.addView(label("Name", 12, Ui.MUTED, true), wrap(0));
        nameBox.addView(name, wide(0));

        final LinearLayout daysBox = column();
        final LinearLayout daysRow = row();
        daysBox.addView(label("Repeat on", 12, Ui.MUTED, true), wrap(14));
        daysBox.addView(daysRow, wide(6));
        daysBox.addView(label("Days that follow another routine move to this one.", 12, Ui.MUTED, false), wide(6));

        final LinearLayout dateBox = column();
        final LinearLayout dateRow = row();
        dateBox.addView(label("Date", 12, Ui.MUTED, true), wrap(14));
        dateBox.addView(dateRow, wide(6));
        dateBox.addView(label("It is removed automatically afterwards, and the usual routine comes back.", 12, Ui.MUTED, false), wide(6));

        final Runnable drawDays = new Runnable() {
            @Override
            public void run() {
                daysRow.removeAllViews();
                for (int k = 0; k < 7; k++) {
                    final int day = k;
                    TextView c = chip(Lang.tr(Routine.DAY_SHORT[k]), days[k], Ui.SOFT, v -> {
                        days[day] = !days[day];
                        run();
                    });
                    c.setPadding(dp(2), dp(10), dp(2), dp(10));
                    c.setTextSize(13);
                    c.setContentDescription(Routine.DAY_SHORT[k] + (days[k] ? ", on" : ", off"));
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1f);
                    if (k > 0) p.leftMargin = dp(5);
                    daysRow.addView(c, p);
                }
            }
        };

        final Runnable fromFollowsDate = () -> {
            if (!touchedFrom[0]) from.setSelection(oneTime[0] ? 1 + Math.min(usualFor(date[0]), m.all().size() - 1) : 0);
        };

        final Runnable drawDates = new Runnable() {
            @Override
            public void run() {
                dateRow.removeAllViews();
                String[] text = {"Today", "Tomorrow", dateChoice[0] == 2 ? dateText(date[0]) : "Choose date…"};
                for (int k = 0; k < 3; k++) {
                    final int which = k;
                    TextView c = chip(Lang.tr(text[k]), dateChoice[0] == k, Ui.SOFT, v -> {
                        if (which == 2) {
                            try {
                                DateSheet.show(a, 0, "Pick a date", date[0], today, day -> {
                                    date[0] = day;
                                    dateChoice[0] = day.equals(today) ? 0 : day.equals(today.plusDays(1)) ? 1 : 2;
                                    run();
                                    fromFollowsDate.run();
                                });
                            } catch (RuntimeException e) {
                                CrashLog.note(a, "date picker", e);
                            }
                            return;
                        }
                        dateChoice[0] = which;
                        date[0] = which == 0 ? today : today.plusDays(1);
                        run();
                        fromFollowsDate.run();
                    });
                    c.setPadding(dp(6), dp(10), dp(6), dp(10));
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1f);
                    if (k > 0) p.leftMargin = dp(6);
                    dateRow.addView(c, p);
                }
            }
        };

        final Segmented schedule = new Segmented(a, new String[]{Lang.tr("Recurring"), Lang.tr("One-time")});
        schedule.setListener(i -> {
            oneTime[0] = i == 1;
            nameBox.setVisibility(oneTime[0] ? View.GONE : View.VISIBLE);
            daysBox.setVisibility(oneTime[0] ? View.GONE : View.VISIBLE);
            dateBox.setVisibility(oneTime[0] ? View.VISIBLE : View.GONE);
            fromFollowsDate.run();
        });
        schedule.pick(0, false);
        dateBox.setVisibility(View.GONE);
        drawDays.run();
        drawDates.run();

        LinearLayout box = column();
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(label("Schedule", 12, Ui.MUTED, true), wrap(0));
        box.addView(schedule, wide(6));
        box.addView(nameBox, wide(14));
        box.addView(daysBox, wide(0));
        box.addView(dateBox, wide(0));
        box.addView(label("Based on", 12, Ui.MUTED, true), wrap(14));
        box.addView(from, wide(0));
        box.addView(label("You can add its slots and change its start time after. A slot you add takes its time from the free time of the day first, then from Sleep.", 12, Ui.MUTED, false), wide(8));

        LinearLayout titleRow = row();
        titleRow.setPadding(dp(22), dp(6), dp(22), 0);
        titleRow.addView(label("New routine", 20, Ui.INK, true));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(WRAP, WRAP);
        pp.leftMargin = dp(10);
        titleRow.addView(Ui.proPill(a), pp);

        new DBuilder(a)
                .setCustomTitle(titleRow)
                .setView(box)
                .setPositiveButton("Create routine", (dlg, w) -> {
                    int src = Math.max(0, from.getSelectedItemPosition());   // 0: an empty day; k: a copy of routine k - 1; after the copies, a ready-made template
                    if (oneTime[0]) {
                        createOneTime(m, today, date[0], src);
                    } else {
                        createRecurring(m, name.getText().toString(), src, days);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** A routine for the days ticked (or, named "Weekend" with none ticked, for Saturday and Sunday). */
    private void createRecurring(Routine m, String name, int src, boolean[] days) {
        String snap = a.snapshot();
        if (m.name.equals("My routine")) m.name = "Weekdays";
        if (src == 0) m.addBare(name, m);
        else if (src - 1 < m.all().size()) m.addOther(name, m.routineAt(src - 1));
        else {
            m.addOther(name, RoutineTemplates.build(src - 1 - m.all().size()));
            m.syncSubs();   // a template can bring an activity type the routine does not have yet
        }
        sel = m.others.size();
        boolean[] use = days.clone();
        boolean any = false;
        for (boolean b : use) any |= b;
        boolean named = false;
        if (!any && name.toLowerCase(java.util.Locale.ROOT).contains("weekend")) {   // the name says it, and only days still on the main routine
            named = true;
            use[5] = m.dayUse[5] == 0;
            use[6] = m.dayUse[6] == 0;
        }
        int moved = m.giveDays(sel, use);
        changed();
        String made = "Made “" + m.routineAt(sel).name + "”";
        a.undoable(moved == 0 ? made + ". Tap the days that should use it."
                : made + " for " + daysText(use) + (named ? "." : ". Other days keep their routine."), snap);
    }

    /** "Sat and Sun", "Mon, Wed and Fri": the days ticked, in words. */
    private static String daysText(boolean[] on) {
        List<String> l = new ArrayList<>();
        for (int d = 0; d < 7; d++) if (on[d]) l.add(Routine.DAY_SHORT[d]);
        if (l.size() == 1) return l.get(0);
        return String.join(", ", l.subList(0, l.size() - 1)) + " and " + l.get(l.size() - 1);
    }

    /** A routine for one date, removed once the date has passed. A date has one: a new one replaces the old, and Undo brings it back. */
    private void createOneTime(Routine m, LocalDate today, LocalDate when, int src) {
        LocalDate d = when.isBefore(today) ? today : when;
        String snap = a.snapshot();
        boolean had = m.tempFor(d) != null;
        Routine t;
        if (src == 0) t = m.addTempBare(d, dateText(d), m);
        else if (src - 1 < m.all().size()) t = m.addTemp(d, dateText(d), m.routineAt(src - 1));
        else {
            t = m.addTemp(d, dateText(d), RoutineTemplates.build(src - 1 - m.all().size()));
            m.syncSubs();
        }
        // Changes made to that day's slots (renamed, skipped) belonged to the routine it followed before.
        Overrides ov = Store.overrides(a, m);
        ov.clearEdits(d);
        Store.saveOverrides(a, m, ov);
        sel = TEMP_BASE + m.temps.indexOf(t);
        changed();
        a.undoable(had ? "Replaced the routine for " + dateText(d) + ". Change its slots below."
                : "Made a routine for " + dateText(d) + ". Change its slots below.", snap);
    }

    private void askTempDate() {
        if (!tempSelected()) return;
        final Routine t = sched();
        final LocalDate today = LocalDate.now(Store.zone());
        try {
            LocalDate cur = t.tempDate.isBefore(today) ? today : t.tempDate;
            DateSheet.show(a, 0, "Pick a date", cur, today, nd -> {
                String snap = a.snapshot();
                LocalDate old = t.tempDate;
                main().moveTemp(t, nd);
                Overrides ov = Store.overrides(a, main());
                ov.clearEdits(nd);
                ov.clearEdits(old);
                Store.saveOverrides(a, main(), ov);
                sel = TEMP_BASE + main().temps.indexOf(t);
                changed();
                a.undoable("Routine moved to " + dateText(nd) + ".", snap);
            });
        } catch (RuntimeException e) {
            CrashLog.note(a, "date picker", e);
        }
    }

    private void confirmDeleteTemp() {
        if (!tempSelected()) return;
        final Routine t = sched();
        new DBuilder(a)
                .setTitle("Delete the routine for " + dateText(t.tempDate) + "?")
                .setMessage("That day follows its usual routine again.")
                .setPositiveButton("Delete", (d, w) -> {
                    String snap = a.snapshot();
                    LocalDate day = t.tempDate;
                    main().temps.remove(t);
                    Overrides ov = Store.overrides(a, main());
                    ov.clearEdits(day);
                    Store.saveOverrides(a, main(), ov);
                    sel = 0;
                    changed();
                    a.undoable("Deleted the routine for " + dateText(day) + ".", snap);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void askRename() {
        final Routine r = sched();
        final EditText name = new EditText(a);
        name.setSingleLine(true);
        name.setText(r.name);
        name.setSelectAllOnFocus(true);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Routine.MAX_NAME_LEN)});
        LinearLayout box = column();
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(name, wide(0));
        new DBuilder(a)
                .setTitle("Rename routine")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    r.name = Routine.cleanName(name.getText().toString());
                    changed();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeleteRoutine() {
        if (sel == 0) return;
        final Routine r = sched();
        new DBuilder(a)
                .setTitle("Delete “" + r.name + "”?")
                .setMessage("Its days go back to “" + main().name + "”. Its slots are deleted.")
                .setPositiveButton("Delete", (d, w) -> {
                    String snap = a.snapshot();
                    main().removeOther(sel);
                    sel = 0;
                    changed();
                    a.undoable("Deleted “" + r.name + "”.", snap);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ------------------------------------------------------------------ start of day

    private void refreshStart() {
        Routine r = sched();
        Routine.Schedule sc = r.compute();
        boolean taskMode = sc.mode == Routine.MODE_TASK;
        boolean h24 = main().fmt24;
        anchorLabel.setText((main().hasWeek() ? "“" + r.name + "”: " : "") + (taskMode ? "my first task starts at" : "I wake up at"));
        String at = Routine.formatTime(r.anchor, h24);
        android.text.SpannableString big = new android.text.SpannableString(at);   // "5:00 AM": the digits large, the letters small
        int gap = at.indexOf(' ');
        if (gap > 0) big.setSpan(new android.text.style.RelativeSizeSpan(0.46f), gap, at.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        timeBtn.setText(big);
        modeSeg.pick(taskMode ? 1 : 0, false);
        drawStartSub();
        String first = sc.firstTaskStart >= 0 ? Routine.formatTime(sc.firstTaskStart, h24) : "none";
        String note;
        if (sc.total > 1440) note = "Over by " + Routine.formatDuration(sc.total - 1440) + ". Your sleep runs past the next wake-up.";
        else if (sc.total < 1440) note = "Unplanned time: " + Routine.formatDuration(1440 - sc.total) + " of the 24 hours.";
        else note = "Your slots add up to exactly 24 hours.";
        facts.setText("Wake-up " + Routine.formatTime(sc.start, h24) + " · First task " + first + " · "
                + (sc.hasSleep ? "Bedtime " + Routine.formatTime(sc.bedStart, h24) : "Day ends " + Routine.formatTime(sc.bedStart, h24))
                + ". " + note);
        refreshAllot(r);
        updateTimes(sc);
    }

    /** "Time by type": how the routine's minutes are shared between kinds of slot and, inside each, activity types. */
    private void refreshAllot(Routine r) {
        allotBox.removeAllViews();
        int total = r.totalMinutes();
        if (total <= 0) return;
        List<Allotment.Item> items = Allotment.bySub(r);
        // One bar, a slice for each type in its own colour.
        LinearLayout bar = row();
        bar.setBackground(Ui.box(a, Ui.SOFT, 0, 5));
        for (Allotment.Item it : items) {
            View seg = new View(a);
            seg.setBackgroundColor(SubColors.of(main(), it.kind, it.sub));
            bar.addView(seg, new LinearLayout.LayoutParams(0, dp(12), it.mins));
        }
        allotBox.addView(bar, Ui.lp(a, MATCH, dp(12), 6));
        int[] kinds = Allotment.byKind(r);
        for (int k = 0; k < kinds.length; k++) {
            if (kinds[k] <= 0) continue;
            LinearLayout head = row();
            head.addView(label(Routine.KIND_NAMES[k], 14, Ui.INK, true), new LinearLayout.LayoutParams(0, WRAP, 1f));
            head.addView(label(Routine.formatDuration(kinds[k]) + "  ·  " + Math.round(100f * kinds[k] / total) + "%", 13, Ui.MUTED, false));
            allotBox.addView(head, wide(10));
            for (Allotment.Item it : items) {
                if (it.kind != k) continue;
                LinearLayout line = row();
                View dot = new View(a);
                dot.setBackground(Ui.box(a, SubColors.of(main(), it.kind, it.sub), 0, 6));
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(12), dp(12));
                dlp.leftMargin = dp(4);
                dlp.rightMargin = dp(10);
                line.addView(dot, dlp);
                line.addView(label(it.sub, 13, Ui.INK, false), new LinearLayout.LayoutParams(0, WRAP, 1f));
                line.addView(label(Routine.formatDuration(it.mins), 13, Ui.MUTED, false));
                allotBox.addView(line, wide(3));
            }
        }
    }

    private void setMode(int m) {
        Routine r = sched();
        Routine.Schedule sc = r.compute();
        if (m == Routine.MODE_TASK && sc.firstTaskStart < 0) {
            a.toastText("Add a Task slot first");
            refreshStart();
            return;
        }
        if (m == sc.mode && m == r.mode) return;
        r.anchor = Routine.mod(m == Routine.MODE_TASK ? sc.firstTaskStart : sc.start, 1440);
        r.mode = m;
        changed();
    }

    private void pickTime() {
        final Routine r = sched();
        try {
            new TimePickerDialog(a, (view, h, m) -> {
                r.anchor = h * 60 + m;
                changed();
            }, r.anchor / 60, r.anchor % 60, main().fmt24).show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "time picker", e);
        }
    }

    // ------------------------------------------------------------------ activity types

    private void rebuildTypes() {
        typesBox.removeAllViews();
        Routine m = main();
        for (int k = 0; k < Routine.KIND_NAMES.length; k++) {
            final int kind = k;
            typesBox.addView(label(Routine.KIND_NAMES[k], 13, Looks.kindInk(Ui.T, k), true), wrap(k == 0 ? 6 : 14));
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = row();
            for (final Routine.Sub s : m.subsOf(k)) {
                int col = SubColors.of(m, s.kind, s.name);
                TextView c = chip(s.name, false, (col & 0x00FFFFFF) | 0x3D000000, v -> confirmRemoveType(s));
                c.setCompoundDrawablePadding(dp(8));
                c.setCompoundDrawablesWithIntrinsicBounds(dotDrawable(col), null, null, null);
                c.setContentDescription(Routine.isOther(s.name) ? "Activity type " + s.name + ". Every category keeps it."
                        : "Activity type " + s.name + ". Tap to remove.");
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(WRAP, WRAP);
                p.rightMargin = dp(8);
                chips.addView(c, p);
            }
            chips.addView(outlineChip("＋ Add", v -> askNewType(kind, null)), new LinearLayout.LayoutParams(WRAP, WRAP));
            hs.addView(chips, new ViewGroup.LayoutParams(WRAP, WRAP));
            typesBox.addView(hs, wide(6));
        }
    }

    /** A small round dot for the left of a chip. */
    private android.graphics.drawable.Drawable dotDrawable(int color) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        g.setSize(dp(10), dp(10));
        return g;
    }

    private void confirmRemoveType(final Routine.Sub s) {
        if (Routine.isOther(s.name)) {
            a.toastText("“Other” stays: slots with no type of their own use it");
            return;
        }
        int used = 0;
        List<Routine> every = main().all();
        every.addAll(main().temps);
        for (Routine r : every) {
            for (Routine.Block b : r.blocks) if (b.kind == s.kind && b.sub.equalsIgnoreCase(s.name)) used++;
        }
        boolean goal = main().findGoal(s.kind, s.name) != null;
        String msg = (used == 0 ? "No slot uses this type."
                : used == 1 ? "1 slot uses it. It keeps its name and time and becomes “Other”."
                : used + " slots use it. They keep their name and time and become “Other”.")
                + (goal ? " Its daily goal is removed too." : "");
        new DBuilder(a)
                .setTitle("Remove “" + s.name + "”?")
                .setMessage(msg)
                .setPositiveButton("Remove", (d, w) -> {
                    String snap = a.snapshot();
                    main().removeSub(s);
                    changed();
                    a.undoable("Removed “" + s.name + "”.", snap);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Asks for a new type under {@code kind}; when {@code b} is given, the slot gets the new type. */
    private void askNewType(final int kind, final Routine.Block b) {
        final EditText in = new EditText(a);
        in.setSingleLine(true);
        in.setHint(kind == Routine.TASK ? "e.g. Maths" : "Type name");
        in.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Routine.MAX_SUB_LEN)});
        LinearLayout box = column();
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(in, new LinearLayout.LayoutParams(MATCH, WRAP));
        new DBuilder(a)
                .setTitle("New " + Routine.KIND_NAMES[kind] + " type")
                .setView(box)
                .setPositiveButton("Add", (d, w) -> {
                    boolean existed = main().findSub(kind, in.getText().toString()) != null;
                    Routine.Sub s = main().addSub(kind, in.getText().toString());
                    if (s == null) {
                        a.toastText("Write a name for the type");
                        return;
                    }
                    if (b != null && b.kind == kind) b.sub = s.name;
                    changed();
                    a.toastText(existed ? "“" + s.name + "” was already there" : "Added “" + s.name + "” under " + Routine.KIND_NAMES[kind]);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private Spinner kindSpinner() {
        String[] names = new String[Routine.SLEEP];
        System.arraycopy(Routine.KIND_NAMES, 0, names, 0, names.length);
        Spinner sp = new GlassSpinner(a);
        ArrayAdapter<String> ad = Lang.adapter(a, android.R.layout.simple_spinner_item, names);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        return sp;
    }

    // ------------------------------------------------------------------ rows

    private void rebuildRows() {
        rowsBox.removeAllViews();
        rows.clear();
        Routine r = sched();
        Routine.Schedule sc = r.compute();
        rowLocks = locks();
        nowMinute = nowIn(r, sc);
        findOpen(r);
        java.util.List<Routine.Slot> shown = new ArrayList<>();
        for (Routine.Slot sl : sc.slots) if (!sl.block.quiet) shown.add(sl);
        int count = shown.size();
        int at = 0;
        for (int i = 0; i < r.blocks.size(); i++) {
            if (r.blocks.get(i).quiet) continue;   // the hidden Free time of an empty day is not drawn
            final int index = i;
            SwipeRow row = new SwipeRow(a, buildRow(r, i, shown.get(at), at, count));
            row.setListener(new SwipeRow.Listener() {
                @Override
                public void onSwipedLeft() {
                    confirmDelete(index);
                }

                @Override
                public void onSwipedRight() {
                    showAddDialog(index);
                }
            });
            rowsBox.addView(row, wide(at == 0 ? 0 : rowGap()));
            at++;
        }
        rowsBox.setBackground(Kit.twilight() ? Kit.corners(a, Ui.LINE, 24, 24, 24, 24) : null);   // seen between the rows as hairlines
        updateTimes(sc);
        rebuildTypes();
    }

    /** The open slot among the blocks of now: the routine can have been read again (an undo, a refused change), which makes new blocks. */
    private void findOpen(Routine r) {
        if (openRow == null) return;
        for (int i = 0; i < r.blocks.size(); i++) if (r.blocks.get(i) == openRow) {
            openAt = i;
            return;
        }
        openRow = openAt >= 0 && openAt < r.blocks.size() && !r.blocks.get(openAt).quiet ? r.blocks.get(openAt) : null;
    }

    /** Something about a slot was changed in its settings: every row, the times and the start card say so at once, and nothing is built again. */
    private void rowsChanged() {
        refreshStart();
        a.previewChanged();
        a.persistSoon();
    }

    /** The name of a slot, as a field you can type in. */
    private EditText titleField(final Routine.Block b) {
        final EditText title = new EditText(a);
        title.setSingleLine(true);
        title.setText(b.title);
        title.setHint("Slot name");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.INK);
        title.setBackground(null);
        title.setPadding(dp(4), dp(8), dp(4), dp(8));
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        final String[] goalSlot = {b.title};   // the name the goals of this slot have now: they follow it while it is being typed
        title.addTextChangedListener(new Watcher() {
            @Override
            void changed(String s) {
                if (s.equals(b.title)) return;
                b.title = s;
                if (!s.trim().isEmpty() && main().renameSlot(b.kind, goalSlot[0], s) > 0) goalSlot[0] = s;
                a.persistSoon();
                a.previewChanged();
                updateTimes(sched().compute());   // the row above says the new name while it is being typed
            }
        });
        return title;
    }

    /** The minute it is now, counted like the times of the slots, when the routine being edited is the one of today; otherwise -1. */
    private int nowMinute = -1;
    /** The lock groups as they were when the rows were drawn: which activity types are held by Disciple or Monk mode. */
    private LauncherConfig rowLocks;

    private int nowIn(Routine r, Routine.Schedule sc) {
        return main().forDay(LocalDate.now(Store.zone())) == r ? clockIn(sc) : -1;
    }

    /** The minute it is now, counted like the times of the slots, whichever day they are for. */
    private static int clockIn(Routine.Schedule sc) {
        try {
            if (sc.slots.isEmpty()) return -1;
            java.time.LocalTime t = java.time.LocalTime.now(Store.zone());
            int m = t.getHour() * 60 + t.getMinute(), from = sc.slots.get(0).start, to = sc.slots.get(sc.slots.size() - 1).end;
            if (m < from) m += 1440;
            return m >= from && m < to ? m : -1;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** How tall the block of a slot is, in dp: as long as the slot, but never too small to touch nor so tall that the night fills the page. */
    private static float blockDp(int mins, boolean night) {
        if (Kit.sunrise()) return Math.max(44, Math.min(96, mins * 0.6f));
        return Math.max(54, Math.min(night ? 150 : 400, mins * 1.02f - 3));   // room for the name and, under it, from when to when
    }

    private static String typeOf(Routine.Block b) {
        return b.sub.isEmpty() || Routine.isOther(b.sub) ? Lang.tr(Routine.KIND_NAMES[b.kind]) : b.sub;
    }

    /** One slot on the page: what is drawn for it, and how it is brought up to date without being built again. */
    private final class Row {
        final Routine.Block b;
        final int place, count;
        final LinearLayout whole = column(), open = column();
        /** The part that is tapped to open the settings and held to move the slot; it also stands for the slot's time. */
        final LinearLayout head = row();
        /** Points down while the settings are closed and up while they are open. */
        final Glyph arrow = new Glyph(a, Glyph.CHEVRON_DOWN, Ui.MUTED);
        TextView time, mins, len;
        Routine.Slot slot;
        private String drawn = "";

        Row(Routine.Block b, int place, int count) {
            this.b = b;
            this.place = place;
            this.count = count;
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        boolean on() {
            return slot != null && nowMinute >= slot.start && nowMinute < slot.end;
        }

        /** Puts what the slot is now on the row; does nothing when the row says it already. */
        void show(Routine.Slot now) {
            slot = now;
            boolean on = on(), sun = Kit.sunrise(), h24 = main().fmt24;
            String at = Routine.formatTime(slot.start, h24);
            if (time != null) time.setText(at.replace(' ', '\n'));   // the letters under the digits
            if (len != null) len.setText(Routine.formatDuration(b.mins));
            float h = Kit.twilight() ? 72 : blockDp(b.mins, b.kind == Routine.SLEEP);
            boolean[] held = typeFocus(rowLocks, b);
            int mode = SlotChoices.modeIcon(FocusMode.strict(b.focus, held[0], true), FocusMode.zen(b.focus, held[0], held[1], true));
            int bell = a.routine().alarmOn && b.alert != Routine.ALERT_NONE ? b.wake ? Glyph.SUNRISE : SlotChoices.alertIcon(b.alert) : -1;
            String left = on && sun ? Routine.formatDuration(slot.end - nowMinute) + " left" : "";
            boolean tall = h >= (sun ? 60 : 76) && b.note != null && !b.note.trim().isEmpty();
            String says = nameOf(b) + '\n' + b.kind + '\n' + typeOf(b) + '\n' + range(slot) + '\n' + b.mins + '\n' + on + '\n' + left + '\n' + mode + '\n' + bell + '\n' + (tall ? b.note : "");
            head.setMinimumHeight(dp(h));
            if (Kit.clean()) {   // the words at the top of a tall block, and clear of the red line where it runs
                float line0 = on ? (nowMinute - slot.start) / (float) Math.max(1, slot.end - slot.start) * h : -100;
                int top = line0 > 0 && line0 < 40 && h >= line0 + 52 ? (int) line0 + 8 : 8;
                head.setGravity(Gravity.TOP);
                head.setPaddingRelative(dp(12), dp(top), dp(10), dp(4));
            }
            if (says.equals(drawn)) return;
            drawn = says;
            final int type = Looks.type(b.kind, b.sub);
            int ink = Ui.INK;
            head.removeAllViews();
            LinearLayout words = column();
            if (Kit.twilight()) {
                head.addView(Kit.typeBadge(a, type));
                words.addView(label(nameOf(b), 16, Ui.INK, on), wide(0));
                words.addView(label(range(slot) + " \u00B7 " + typeOf(b) + (on ? " \u00B7 " + Lang.tr("Now") : ""), 14, Ui.MUTED, false), wide(0));
                LinearLayout.LayoutParams wl = Kit.grow();
                wl.setMarginStart(dp(16));
                head.addView(words, wl);
            } else {
                int ground = !on ? Looks.ground(Ui.look, Ui.night, type) : sun ? (Ui.night ? Looks.sunOf(Ui.look).rowNight : Looks.sunOf(Ui.look).row) : Looks.strong(Ui.look, Ui.night, type);
                ink = !on ? Looks.words(Ui.look, Ui.night, type) : sun ? (Ui.night ? Looks.sunOf(Ui.look).ink : Looks.sunOf(Ui.look).onRow) : Ui.night ? 0xFF111318 : 0xFFFFFFFF;
                float r0 = sun ? 20 : 10;
                head.setBackground(Kit.touch(a, Kit.corners(a, ground, r0, r0, r0, r0), r0, r0, r0, r0, 0x33000000));
                words.addView(line(nameOf(b), sun ? 15 : 14, ink, true), wide(0));
                if (!sun) words.addView(line(range(slot), 12, ink, false), wide(1));
                else if (on) words.addView(line(Lang.tr(typeOf(b)) + " \u00B7 " + Lang.tr(left), 13, ink, false), wide(0));
                if (tall) words.addView(line(b.note.trim(), 12, ink, false), wide(0));
                head.addView(words, Kit.grow());
            }
            if (mode >= 0) {   // Disciple mode or Monk mode
                Glyph hold = new Glyph(a, mode, Kit.twilight() ? Ui.MUTED : ink);
                hold.setContentDescription(Lang.tr(mode == Glyph.CANDLE ? "Monk mode" : "Disciple mode"));
                head.addView(hold, Kit.start(a, dp(16), dp(16), 8));
            }
            if (bell >= 0) {   // while alarms are on: which slots ring
                Glyph g = new Glyph(a, bell, Kit.twilight() ? Ui.MUTED : ink);
                g.setContentDescription(Lang.tr(b.wake ? "Wake-up" : SlotChoices.alertWord(b.alert)));
                head.addView(g, Kit.start(a, dp(16), dp(16), 8));
            }
            if (!Kit.twilight()) head.addView(label(Routine.formatDuration(b.mins), sun ? 13 : 12, ink, false), Kit.start(a, WRAP, WRAP, 8));
            arrow.setColor(Kit.twilight() ? Ui.MUTED : ink);
            head.addView(arrow, Kit.start(a, dp(20), dp(20), Kit.twilight() ? 12 : 6));
            speak();
        }

        private TextView line(String text, float sp, int color, boolean bold) {
            TextView t = Ui.label(a, text, sp, color, bold);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            return t;
        }

        void speak() {
            head.setContentDescription(nameOf(b) + ", " + range(slot) + ", " + Lang.tr(b == openRow ? "details shown. Tap to hide." : "details hidden. Tap to show."));
        }

        /** Makes the settings under the row; again when what they offer has changed. */
        void editor() {
            open.removeAllViews();
            len = addEditor(sched(), b, open);
        }

        /** Opens or closes the settings: they grow and shrink, and the arrow turns. */
        void fold(boolean on, boolean slowly) {
            if (on && open.getChildCount() == 0) editor();
            speak();
            if (slowly) arrow.animate().rotation(on ? 180 : 0).setDuration(FOLD_MS).start();
            else arrow.setRotation(on ? 180 : 0);
            if (open.getTag() instanceof android.animation.Animator) ((android.animation.Animator) open.getTag()).cancel();
            final ViewGroup.LayoutParams lp = open.getLayoutParams();
            if (!slowly || whole.getWidth() == 0) {
                lp.height = WRAP;
                open.setVisibility(on ? View.VISIBLE : View.GONE);
                return;
            }
            int from = open.getVisibility() == View.VISIBLE ? open.getHeight() : 0, to = 0;
            if (on) {
                int side = Kit.twilight() ? 0 : dp(editorSide());
                open.measure(View.MeasureSpec.makeMeasureSpec(whole.getWidth() - side, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                to = open.getMeasuredHeight();
            }
            lp.height = Math.max(1, from);
            open.setVisibility(View.VISIBLE);
            final android.animation.ValueAnimator move = android.animation.ValueAnimator.ofInt(from, to).setDuration(FOLD_MS);
            move.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
            move.addUpdateListener(v -> {
                lp.height = Math.max(1, (int) v.getAnimatedValue());
                open.requestLayout();
            });
            move.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator x) {
                    open.setTag(null);
                    lp.height = WRAP;
                    open.setVisibility(b == openRow ? View.VISIBLE : View.GONE);
                    open.requestLayout();
                }
            });
            open.setTag(move);
            move.start();
        }
    }

    private static final long FOLD_MS = 220;

    private static float editorSide() {
        return Kit.sunrise() ? 54 : DayLine.SIDE;
    }

    /** Opens the settings of one slot, or closes them when they are open. Only one slot is open at a time: the one before it closes with it. */
    private void toggle(final Row row) {
        final Row before = rowOf(openRow);
        final boolean on = row.b != openRow;
        View typing = rowsBox.findFocus();
        if (typing != null) {   // what was being typed is in the routine already; its keyboard goes with its slot
            typing.clearFocus();
            android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(rowsBox.getWindowToken(), 0);
        }
        openRow = on ? row.b : null;
        openAt = on ? place(row.b) : -1;
        // While one closes above and the other opens, the row that was tapped stays under the finger.
        final int[] at = new int[2];
        row.head.getLocationOnScreen(at);
        final int y = at[1];
        final android.view.ViewTreeObserver.OnPreDrawListener stay = () -> {
            row.head.getLocationOnScreen(at);
            if (at[1] != y) scroll.scrollBy(0, at[1] - y);
            return true;
        };
        rowsBox.getViewTreeObserver().addOnPreDrawListener(stay);
        if (before != null && before != row) before.fold(false, true);
        row.fold(on, true);
        rowsBox.postDelayed(() -> {
            rowsBox.getViewTreeObserver().removeOnPreDrawListener(stay);
            if (on && row.b == openRow) reveal(row);
        }, FOLD_MS + 60);
    }

    /** Scrolls so far that the open settings are seen, but never so far that their slot goes off the top. */
    private void reveal(Row row) {
        int[] me = new int[2], page = new int[2];
        row.whole.getLocationOnScreen(me);
        scroll.getLocationOnScreen(page);
        int under = me[1] + row.whole.getHeight() + dp(12) - (page[1] + scroll.getHeight()), room = me[1] - page[1] - dp(12);
        if (under > 0 && room > 0) scroll.smoothScrollBy(0, Math.min(under, room));
    }

    private Row rowOf(Routine.Block b) {
        if (b != null) for (Row r : rows) if (r.b == b) return r;
        return null;
    }

    /** Where a slot is in the routine now: the hidden Free time can come and go above Sleep while a length is changed. */
    private int place(Routine.Block b) {
        List<Routine.Block> all = sched().blocks;
        for (int i = 0; i < all.size(); i++) if (all.get(i) == b) return i;
        return -1;
    }

    /**
     * One slot. Sunrise: when it starts at the side and a block in the colour of its kind, as tall as it is long. Clean: a block of the calendar
     * ({@link DayLine} draws the hours) with its own times on it. Twilight: a row of the list. A tap opens its settings under it; holding it moves it.
     */
    private View buildRow(final Routine r, final int index, Routine.Slot slot, int place, int count) {
        final Row row = new Row(r.blocks.get(index), place, count);
        final LinearLayout head = row.head;
        if (Kit.twilight()) {
            head.setPaddingRelative(dp(14), dp(8), dp(14), dp(8));
            row.whole.setBackground(ends(place, count));
            head.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Ui.RIPPLE), null, ends(place, count)));
            row.whole.addView(head, wide(0));
        } else {
            LinearLayout line = new LinearLayout(a);
            line.setOrientation(LinearLayout.HORIZONTAL);
            final boolean sun = Kit.sunrise();
            if (sun) {
                row.time = label("", 13, Ui.MUTED, false);
                row.time.setGravity(Gravity.END);
                row.time.setPadding(0, dp(6), 0, 0);
                line.addView(row.time, new LinearLayout.LayoutParams(dp(44), WRAP));
                head.setPaddingRelative(dp(16), dp(4), dp(12), dp(4));
            }
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, WRAP, 1f);
            bl.setMarginStart(dp(sun ? 10 : DayLine.SIDE));
            line.addView(head, bl);
            row.whole.addView(line, wide(0));
        }
        if (place == 0) {   // for the guided walkthrough
            a.mark("firstslot", head);
            a.mark("grip", head);
            a.mark("alarm", head);
        }
        LinearLayout.LayoutParams ol = wide(Kit.twilight() ? 0 : 4);
        if (!Kit.twilight()) ol.setMarginStart(dp(editorSide()));
        row.whole.addView(row.open, ol);
        row.show(slot);
        row.fold(row.b == openRow, false);
        head.setClickable(true);
        head.setFocusable(true);
        head.setOnClickListener(v -> toggle(row));
        holdToMove(head, index);
        rows.add(row);
        return row.whole;
    }

    /** The ground of row {@code place} of {@code count}: the first and the last are round at their end. */
    private android.graphics.drawable.GradientDrawable ends(int place, int count) {
        float t = place == 0 ? 24 : 0, f = place == count - 1 ? 24 : 0;
        return Kit.corners(a, Ui.SURFACE, t, t, f, f);
    }

    /** "5:00 – 5:30 AM": the letters are said once when both times have the same. */
    private String range(Routine.Slot s) {
        String from = Routine.formatTime(s.start, main().fmt24), to = Routine.formatTime(s.end, main().fmt24);
        int f = from.indexOf(' '), t = to.indexOf(' ');
        if (f > 0 && t > 0 && from.substring(f).equals(to.substring(t))) from = from.substring(0, f);
        return from + " \u2013 " + to;
    }

    /** Holding a slot picks it up; it then follows the finger until it is let go. */
    private void holdToMove(final View v, final int index) {
        final MotionEvent[] last = new MotionEvent[1];
        final boolean[] moving = {false};
        v.setOnTouchListener((x, e) -> {
            if (moving[0]) {
                boolean done = e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL;
                dragger.onHandleTouch(index, e);
                if (done) moving[0] = false;
                return true;
            }
            if (last[0] != null) last[0].recycle();
            last[0] = MotionEvent.obtain(e);
            return false;
        });
        v.setOnLongClickListener(x -> {
            if (last[0] == null || x.getParent() == null) return false;
            x.getParent().requestDisallowInterceptTouchEvent(true);
            MotionEvent down = MotionEvent.obtain(last[0]);
            down.setAction(MotionEvent.ACTION_DOWN);
            dragger.onHandleTouch(index, down);
            down.recycle();
            moving[0] = true;
            return true;
        });
    }

    /** What opens under a slot: its name and menu, its type and length, what its alarm does and how firmly it holds. Returns the label of the length. */
    private TextView addEditor(final Routine r, final Routine.Block b, LinearLayout into) {
        LinearLayout card = column();
        card.setPadding(dp(14), dp(6), dp(14), dp(14));
        if (!Kit.twilight()) card.setBackground(Kit.corners(a, Ui.SURFACE, 20, 20, 20, 20));
        LinearLayout top = row();
        EditText title = titleField(b);
        title.setTypeface(Ui.words(true));
        title.setMinHeight(dp(48));
        title.setPadding(0, 0, dp(4), 0);
        top.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1f));
        final View more = Kit.action(a, Glyph.MORE, "More: add below, note, duplicate, delete", null);
        more.setOnClickListener(v -> showMenu(more, b, place(b)));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(dp(48), dp(48));
        ml.setMarginEnd(dp(-10));
        top.addView(more, ml);
        card.addView(top, wide(0));
        if (b.note != null && !b.note.trim().isEmpty()) {
            TextView note = label(b.note.trim(), 13, Ui.MUTED, false);
            note.setCompoundDrawablesRelative(Glyph.drawable(a, Glyph.EDIT, Ui.MUTED, dp(16)), null, null, null);
            note.setCompoundDrawablePadding(dp(8));
            note.setPadding(0, dp(4), 0, dp(10));
            note.setOnClickListener(v -> askNote(b));
            card.addView(note, wide(0));
        }
        TextView len = addDetails(r, b, card);
        card.addView(SlotChoices.over(a, "Alarm when it starts"), wide(16));
        LinearLayout alarm = column();
        card.addView(alarm, wide(8));
        drawAlarm(alarm, b);
        card.addView(SlotChoices.over(a, "Focus during this slot"), wide(16));
        LinearLayout focus = column();
        card.addView(focus, wide(8));
        drawFocus(focus, b);
        into.addView(card, wide(0));
        return len;
    }

    /** A box with an edge around a list to pick from, so that it is seen that it can be tapped. */
    private View boxed(Spinner s) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(a);
        android.graphics.drawable.GradientDrawable g = Kit.corners(a, 0, 12, 12, 12, 12);
        g.setStroke(Math.max(1, dp(1)), Kit.clean() ? 0xFF74777F : Ui.night ? 0xFF899390 : 0xFF6F7977);
        f.setForeground(g);   // over the list's own ground, which would cover its sides
        f.addView(s, new android.widget.FrameLayout.LayoutParams(MATCH, dp(48)));
        return f;
    }

    /** Kind and activity type, and the length with \u2212 and +. Returns the length's label. */
    private TextView addDetails(final Routine r, final Routine.Block b, LinearLayout details) {
        LinearLayout l2 = row();
        Spinner kind = new GlassSpinner(a);
        ArrayAdapter<String> ad = Lang.adapter(a, android.R.layout.simple_spinner_item, Routine.KIND_NAMES);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        kind.setAdapter(ad);
        kind.setSelection(b.kind);
        kind.setOnItemSelectedListener(new Picked() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == b.kind || position < 0 || position >= Routine.KIND_NAMES.length) return;
                int oldStart = r.compute().start;
                b.kind = position;
                if (b.sub.isEmpty() || main().findSub(b.kind, b.sub) == null) b.sub = Routine.OTHER;
                SlotOps.normalizeAnchor(r, oldStart);
                Row row = rowOf(b);
                if (row != null) rowsBox.post(row::editor);   // the types to pick from are those of the new kind; after this touch has finished
                rowsChanged();
            }
        });
        l2.addView(boxed(kind), new LinearLayout.LayoutParams(0, WRAP, 1f));
        Spinner sub = new GlassSpinner(a);
        bindSub(sub, b);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, WRAP, 1f);
        sl.setMarginStart(dp(8));
        l2.addView(boxed(sub), sl);
        details.addView(l2, wide(2));

        LinearLayout l3 = row();
        final TextView len = label(Routine.formatDuration(b.mins), 15, Ui.INK, true);
        len.setGravity(Gravity.CENTER);
        len.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        len.setContentDescription("Length. Tap to type the minutes.");
        len.setOnClickListener(v -> askMinutes(b));
        View minus = step("\u2212", "5 minutes shorter. Hold for 30.", b, -1);
        l3.addView(minus, new LinearLayout.LayoutParams(dp(56), dp(48)));
        l3.addView(len, new LinearLayout.LayoutParams(0, dp(48), 1f));
        l3.addView(step("+", "5 minutes longer. Hold for 30.", b, 1), new LinearLayout.LayoutParams(dp(56), dp(48)));
        details.addView(l3, wide(8));
        return len;
    }

    private View step(String sign, String says, final Routine.Block b, final int way) {
        Button n = Ui.iconButton(a, sign, Ui.INK, v -> stepMinutes(b, 5 * way));
        n.setBackground(Ui.pressable(a, Ui.TONAL, 0, 12, Ui.RIPPLE));
        n.setOnLongClickListener(v -> {
            stepMinutes(b, 30 * way);
            return true;
        });
        n.setContentDescription(says);
        return n;
    }

    /** The four things the alarm of a slot can do. While the alarms as a whole are off, a tap asks to turn them on. */
    private void drawAlarm(final LinearLayout into, final Routine.Block b) {
        into.removeAllViews();
        final boolean off = !a.routine().alarmOn;
        into.addView(SlotChoices.alerts(a, b.alert, off, alert -> {
            if (off) {
                askTurnOnAlarms();
                return;
            }
            if (alert == b.alert) return;
            b.setAlert(alert);
            main().normalizeWake();   // the start-of-day alarm stays the first alert of the day
            drawAlarm(into, b);
            rowsChanged();   // the alarm is set from what is saved, a moment later
        }), wide(0));
        TextView says = SlotChoices.over(a, SlotChoices.alertSays(b, off));
        says.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        into.addView(says, wide(8));
    }

    /** What the lock groups say about the type of a slot: {strict, zen}. */
    private boolean[] typeFocus(LauncherConfig cfg, Routine.Block b) {
        return new boolean[]{FocusMode.typeStrict(cfg, b.kind, b.sub), FocusMode.typeZen(cfg, b.kind, b.sub)};
    }

    private LauncherConfig locks() {
        try {
            return LauncherStore.load(a);
        } catch (RuntimeException e) {
            return null;   // shown as normal
        }
    }

    /** Normal, Disciple mode or Monk mode for this slot. A slot that was never set follows its activity type, and says so. */
    private void drawFocus(final LinearLayout into, final Routine.Block b) {
        into.removeAllViews();
        boolean[] t = typeFocus(locks(), b);
        final boolean strict = FocusMode.strict(b.focus, t[0], true), zen = FocusMode.zen(b.focus, t[0], t[1], true);
        final boolean follows = FocusMode.clamp(b.focus) == FocusMode.FOLLOW;
        into.addView(SlotChoices.modes(a, strict, zen, mode -> {
            if (mode == (zen ? FocusMode.ZEN : strict ? FocusMode.STRICT : FocusMode.NORMAL)) return;
            setFocus(into, b, mode);
        }), wide(0));
        LinearLayout foot = row();
        foot.setMinimumHeight(dp(44));
        String type = typeOf(b);
        foot.addView(SlotChoices.over(a, follows ? Lang.tr("Same as every slot of this type") + ": " + type : Lang.tr("Only for this slot")), new LinearLayout.LayoutParams(0, WRAP, 1f));
        if (!follows) foot.addView(Kit.link(a, "Reset", v -> setFocus(into, b, FocusMode.FOLLOW)));
        into.addView(foot, wide(2));
    }

    private void setFocus(LinearLayout into, Routine.Block b, int mode) {
        b.focus = mode;
        drawFocus(into, b);
        rowsChanged();
        if (mode == FocusMode.STRICT || mode == FocusMode.ZEN) StrongMode.offerForSlot(a);   // without the two permissions it holds on the home screen only
    }

    /**
     * A slot of Fluid Horizon: one quiet card. On the first line the grip to drag it, a dot in its colour, its name and, under that, when
     * it runs, how long and how it starts; then the alarm's switch and the arrow that opens the rest.
     */
    private void showMenu(View anchor, final Routine.Block b, final int index) {
        GlassMenu gm = new GlassMenu(a);
        gm.add(MENU_ADD, "Add a slot below");
        gm.add(MENU_NOTE, b.note.trim().isEmpty() ? "Add a note" : "Edit the note");
        if (a.routine().alarmOn && b.sounds()) gm.add(MENU_WAKE, b.wake ? "Not the wake-up alarm" : "Make this the wake-up alarm");
        if (!SlotOps.isPermanent(sched(), index)) {
            gm.add(MENU_DUPLICATE, "Duplicate (splits this slot in two)");
            gm.add(MENU_DELETE, "Delete");
        }
        gm.show(id -> {
            switch (id) {
                case MENU_ADD: showAddDialog(index); break;
                case MENU_NOTE: askNote(b); break;
                case MENU_WAKE: toggleWake(b); break;
                case MENU_DUPLICATE: duplicate(index); break;
                case MENU_DELETE: confirmDelete(index); break;
                default: break;
            }
        });
    }

    private void toggleWake(Routine.Block b) {
        Routine r = sched();
        int at = r.blocks.indexOf(b);
        if (at < 0) return;
        if (b.wake) {
            r.setWake(at, false);
            a.toastText("Not the wake-up alarm any more");
        } else if (r.setWake(at, true)) {
            a.toastText("This is the wake-up alarm");
        } else {
            a.toastText("The wake-up alarm has to be the first alarm of the day. Turn the alarms of the slots before it off first.");
            return;
        }
        Row row = rowOf(b);
        if (row != null && row.open.getChildCount() > 0) row.editor();
        rowsChanged();
    }

    private void stepMinutes(Routine.Block b, int delta) {
        int next = SlotOps.stepped(b.mins, delta);
        if (next == b.mins) return;
        applyLength(b, next);
        rowsChanged();
    }

    private void askMinutes(final Routine.Block b) {
        final EditText in = new EditText(a);
        in.setInputType(InputType.TYPE_CLASS_NUMBER);
        in.setSingleLine(true);
        in.setText(String.valueOf(b.mins));
        in.setSelectAllOnFocus(true);
        in.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        LinearLayout box = column();
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(label("Minutes (1 to 1440)", 13, Ui.MUTED, false));
        box.addView(in, new LinearLayout.LayoutParams(MATCH, WRAP));
        new DBuilder(a)
                .setTitle("Length of “" + nameOf(b) + "”")
                .setView(box)
                .setPositiveButton("Set", (d, w) -> {
                    int v;
                    try {
                        v = Integer.parseInt(in.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        a.toastText("Write a number of minutes");
                        return;
                    }
                    if (v < 1 || v > 1440) {
                        a.toastText("Use 1 to 1440 minutes");
                        return;
                    }
                    applyLength(b, v);
                    changed();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Sets a slot's length; the minutes it gains or loses come from or go to the slots right below, so the day stays 24 hours. */
    private void applyLength(Routine.Block b, int want) {
        Routine r = sched();
        int i = r.blocks.indexOf(b);
        if (i < 0) {
            b.mins = want;
            return;
        }
        SlotOps.Resized x = SlotOps.resize(r, i, want);
        if (x.capped) a.toastText("Sleep must stay between 4 and 12 hours, so this can be at most " + x.applied + " minutes.");
        else if (x.sleepWarn) a.toastText("Sleep is now outside 4 to 12 hours.");
    }

    private void askNote(final Routine.Block b) {
        final EditText in = new EditText(a);
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        in.setMinLines(3);
        in.setMaxLines(8);
        in.setGravity(Gravity.TOP | Gravity.START);
        in.setText(b.note);
        in.setHint("e.g. Polity chapter 4, then 20 practice questions");
        in.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Routine.MAX_NOTE_LEN)});
        LinearLayout box = column();
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(in, new LinearLayout.LayoutParams(MATCH, WRAP));
        box.addView(label("Shown on this slot and on its alarm.", 12, Ui.MUTED, false), wide(6));
        AlertDialog.Builder bld = new DBuilder(a)
                .setTitle("Note for “" + nameOf(b) + "”")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    b.note = in.getText().toString().trim();
                    changed();
                })
                .setNegativeButton("Cancel", null);
        if (!b.note.trim().isEmpty()) {
            bld.setNeutralButton("Remove", (d, w) -> {
                String snap = a.snapshot();
                b.note = "";
                changed();
                a.undoable("Note removed.", snap);
            });
        }
        bld.show();
    }

    private static int subIndex(List<Routine.Sub> opts, String sub) {
        for (int i = 0; i < opts.size(); i++) if (opts.get(i).name.equalsIgnoreCase(sub)) return i;
        return Math.max(0, opts.size() - 1);   // "Other" is last
    }

    /** Fills a slot's type spinner: the types of its kind ("Other" last), then "＋ New type…". */
    private void bindSub(final Spinner sp, final Routine.Block b) {
        final List<Routine.Sub> opts = main().subsOf(b.kind);
        final List<String> names = new ArrayList<>();
        for (Routine.Sub s : opts) names.add(s.name);
        names.add("＋ New type…");
        ArrayAdapter<String> ad = Lang.adapter(a, android.R.layout.simple_spinner_item, names);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setSelection(subIndex(opts, b.sub));
        sp.setOnItemSelectedListener(new Picked() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position < 0 || position >= names.size()) return;
                if (position == names.size() - 1) {
                    sp.setSelection(subIndex(opts, b.sub));
                    askNewType(b.kind, b);
                    return;
                }
                String pick = opts.get(position).name;
                if (pick.equalsIgnoreCase(b.sub)) return;
                b.sub = pick;
                Row row = rowOf(b);
                if (row != null) rowsBox.post(row::editor);   // what the slot follows is said by its type
                rowsChanged();
            }
        });
    }

    // ------------------------------------------------------------------ move, delete, add, duplicate

    private void moveSlot(int from, int to) {
        String snap = a.snapshot();
        String name = from < sched().blocks.size() ? nameOf(sched().blocks.get(from)) : "";
        if (!SlotOps.move(sched(), from, to)) return;
        changed();
        a.undoable("Moved “" + name + "”.", snap);
    }

    private void confirmDelete(final int i) {
        final Routine r = sched();
        if (busy) return;
        if (!SlotOps.canDelete(r, i)) {
            a.toastText(SlotOps.isPermanent(r, i) ? "Wake-up and Sleep are permanent slots. You can change their length and name." : "Keep at least one slot");
            return;
        }
        final Routine.Block b = r.blocks.get(i);
        if (SlotOps.hasSleep(r) && !SlotOps.canDeleteNow(r, i)) {
            a.toastText("Sleep can be at most 12 hours. Shorten this slot first, or delete a shorter one.");
            return;
        }
        final boolean toFree = SlotOps.freeMins(r) > 0;   // an empty day still has its free time: the minutes go back to it
        String where = SlotOps.hasSleep(r) ? "Its " + Routine.formatDuration(b.mins) + (toFree ? " will go back to the free time of the day, so the day stays 24 hours."
                : " will be added to Sleep, so the day stays 24 hours.")
                : "Its " + Routine.formatDuration(b.mins) + " stay in your day.";
        final int mode = SlotOps.hasSleep(r) ? SlotOps.TO_BELOW : (i == 0 ? SlotOps.TO_BELOW : SlotOps.TO_ABOVE);
        new DBuilder(a)
                .setTitle("Delete “" + nameOf(b) + "”?")
                .setMessage(where)
                .setPositiveButton("Delete", (d, w) -> deleteAnimated(i, mode, "Deleted “" + nameOf(b) + "”. Its " + b.mins
                        + (SlotOps.hasSleep(r) ? (toFree ? " min went back to the free time of the day." : " min went to Sleep.") : " min stayed in your day.")))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteAnimated(final int i, final int mode, final String msg) {
        if (busy) return;
        busy = true;
        final String snap = a.snapshot();
        final Runnable apply = () -> {
            busy = false;
            if (i >= sched().blocks.size() || !SlotOps.delete(sched(), i, mode)) {
                refresh();
                return;
            }
            if (openRow != null && place(openRow) < 0) openRow = null;
            changed();
            a.undoable(msg, snap);
        };
        View row = rowsBox.getChildAt(i);
        if (row == null) {
            apply.run();
            return;
        }
        row.animate().translationX(-row.getWidth()).alpha(0f).setDuration(180).withEndAction(apply).start();
    }

    /** Splits a slot into two equal halves with the same name, type and note. */
    private void duplicate(int i) {
        Routine r = sched();
        if (i < 0 || i >= r.blocks.size() || SlotOps.isPermanent(r, i)) return;
        Routine.Block b = r.blocks.get(i);
        if (b.mins < 2 * SlotOps.MIN_MINS) {
            a.toastText("This slot is too short to split");
            return;
        }
        String snap = a.snapshot();
        Routine.Block c = b.copy();
        c.src = -1;
        c.mins = b.mins / 2;
        if (SlotOps.insertAfter(r, i, c, SlotOps.FROM_THIS) == null) {
            a.toastText("This slot is too short to split");
            return;
        }
        changed();
        animateIn(i + 1);
        a.undoable("Split “" + nameOf(b) + "” into two slots.", snap);
    }

    private void animateIn(int index) {
        View v = rowsBox.getChildAt(index);
        if (v == null) return;
        v.setAlpha(0f);
        v.setTranslationY(-dp(10));
        v.animate().alpha(1f).translationY(0).setDuration(240).start();
    }

    private int defaultAddAfter() {
        Routine r = sched();
        int n = r.blocks.size();
        if (n >= 2 && r.blocks.get(n - 1).kind == Routine.SLEEP) return r.blocks.get(n - 2).quiet && n >= 3 ? n - 3 : n - 2;   // before the hidden Free time
        return Math.max(0, n - 1);
    }

    private void showAddDialog(int afterRow) {
        final Routine r = sched();
        final int n = r.blocks.size();
        final int after = afterRow > 0 && afterRow < n && r.blocks.get(afterRow).quiet ? afterRow - 1 : afterRow;   // never after the hidden Free time
        if (busy || after < 0 || after >= n) return;
        if (SlotOps.hasSleep(r) && after >= n - 1) {
            showAddDialog(n - 2);
            return;
        }
        final Routine.Block here = r.blocks.get(after);
        final Routine.Block next = after + 1 < n ? r.blocks.get(after + 1) : null;

        ScrollView sc = new ScrollView(a);
        LinearLayout box = column();
        box.setPadding(dp(22), dp(8), dp(22), dp(4));
        sc.addView(box, new ViewGroup.LayoutParams(MATCH, WRAP));
        box.addView(label("It goes right after “" + nameOf(here) + "”. Your day stays the same length, so its time is taken from other slots.",
                13, Ui.MUTED, false));
        final EditText name = new EditText(a);
        name.setHint("Name, e.g. Maths homework");
        name.setSingleLine(true);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        box.addView(name, wide(8));
        box.addView(label("Category", 12, Ui.MUTED, true), wrap(8));
        final Spinner kind = kindSpinner();
        box.addView(kind, wide(0));
        box.addView(label("Activity type (optional)", 12, Ui.MUTED, true), wrap(8));
        final Spinner sub = new GlassSpinner(a);
        final List<Routine.Sub> subOpts = new ArrayList<>();
        box.addView(sub, wide(0));
        final EditText newType = new EditText(a);
        newType.setHint("or write a new type");
        newType.setSingleLine(true);
        newType.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Routine.MAX_SUB_LEN)});
        box.addView(newType, wide(0));
        fillSubSpinner(sub, subOpts, Routine.TASK);
        kind.setOnItemSelectedListener(new Picked() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < Routine.SLEEP) fillSubSpinner(sub, subOpts, position);
            }
        });
        box.addView(label("Minutes", 12, Ui.MUTED, true), wrap(8));
        final EditText mins = new EditText(a);
        mins.setInputType(InputType.TYPE_CLASS_NUMBER);
        mins.setSingleLine(true);
        mins.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        box.addView(mins, Ui.lp(a, dp(110), WRAP, 0));
        mins.setText(String.valueOf(Math.max(1, Math.min(30, SlotOps.maxAddMinutes(r, after)))));
        final TextView info = label("", 12, Ui.MUTED, false);
        box.addView(info, wide(4));
        final TextView err = label("", 13, Ui.RED, true);
        box.addView(err, wide(4));
        final Runnable updateInfo = () -> {
            int max = SlotOps.maxAddMinutes(r, after);
            info.setText(Lang.tr(SlotOps.freeMins(r) > 0
                    ? "The minutes are taken from the free time of the day first, then from Sleep, so the day stays 24 hours. Sleep stays between 4 and 12 hours."
                    : "The minutes are taken from Sleep, so the day stays 24 hours. Sleep stays between 4 and 12 hours.") + " " + max + " min");
            err.setText("");
        };
        updateInfo.run();

        final AlertDialog dlg = new DBuilder(a)
                .setTitle("Add a slot")
                .setView(sc)
                .setPositiveButton("Add", null)
                .setNegativeButton("Cancel", null)
                .create();
        dlg.show();
        Button ok = dlg.getButton(DialogInterface.BUTTON_POSITIVE);
        if (ok == null) return;
        ok.setOnClickListener(v -> {
            int k = kind.getSelectedItemPosition();
            if (k < 0 || k >= Routine.SLEEP) k = Routine.TASK;
            String typed = Routine.cleanSub(newType.getText().toString());
            int sp = sub.getSelectedItemPosition();
            String type = !typed.isEmpty() ? typed : (sp >= 0 && sp < subOpts.size() ? subOpts.get(sp).name : Routine.OTHER);
            String t = name.getText().toString().trim();
            if (t.isEmpty() && !Routine.isOther(type)) t = type;
            if (t.isEmpty()) {
                err.setText("Give the slot a name, or pick a type.");
                return;
            }
            int m;
            try {
                m = Integer.parseInt(mins.getText().toString().trim());
            } catch (NumberFormatException e) {
                err.setText("Write how many minutes it takes.");
                return;
            }
            int max = SlotOps.maxAddMinutes(r, after);
            if (m < 1) {
                err.setText("It needs at least 1 minute.");
                return;
            }
            if (m > max) {
                err.setText("Only " + max + " min fit in the day. Use fewer minutes.");
                return;
            }
            String snap = a.snapshot();
            if (!typed.isEmpty()) main().addSub(k, typed);
            Routine.Block nb = new Routine.Block(k, t, m);
            nb.sub = type;
            if (SlotOps.insertBelow(r, after, nb) == null) {
                err.setText("That did not fit. Try fewer minutes.");
                return;
            }
            dlg.dismiss();
            changed();
            animateIn(after + 1);
            scrollToRow(after + 1);
            a.undoable("Added “" + t + "”, " + m + " min, taken from the slots below.", snap);
        });
    }

    private void fillSubSpinner(Spinner sp, List<Routine.Sub> opts, int kind) {
        opts.clear();
        opts.addAll(main().subsOf(kind));
        List<String> names = new ArrayList<>();
        for (Routine.Sub s : opts) names.add(s.name);
        ArrayAdapter<String> ad = Lang.adapter(a, android.R.layout.simple_spinner_item, names);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setSelection(Math.max(0, opts.size() - 1));   // "Other" unless a type is picked
    }

    private void scrollToRow(final int index) {
        scroll.postDelayed(() -> {
            View r = rowsBox.getChildAt(index);
            if (r == null) return;
            scroll.smoothScrollTo(0, Math.max(0, rowsBox.getTop() + r.getTop() - dp(140)));
        }, 150);
    }

    private void addRests() {
        String snap = a.snapshot();
        int[] res = SlotOps.addRests(sched());
        if (res[0] == 0 && res[1] == 0) {
            a.toastText("No back-to-back tasks found");
            return;
        }
        if (res[0] == 0) {
            a.toastText("No task has time to spare for a rest");
            return;
        }
        changed();
        a.undoable((res[0] == 1 ? "1 rest added, taken from the tasks next to them." : res[0] + " rests added, taken from the tasks next to them.")
                + (res[1] == 0 ? "" : res[1] == 1 ? " 1 gap had no room." : " " + res[1] + " gaps had no room."), snap);
    }

    private void confirmReset() {
        final Routine r = sched();
        new DBuilder(a)
                .setTitle("Reset “" + r.name + "”?")
                .setMessage("Its slots are replaced with the sample day (wake-up 5:30 AM). You can undo this.")
                .setPositiveButton("Reset", (d, w) -> {
                    String snap = a.snapshot();
                    r.copyScheduleFrom(Routine.sample());
                    r.mode = Routine.MODE_WAKE;
                    r.anchor = 330;
                    main().syncSubs();
                    changed();
                    a.undoable("“" + r.name + "” reset to the sample day.", snap);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** The templates sheet: the days to start from, in two groups, and the sample day. */
    private void openTemplates() {
        RoutineSheets.templates(a, sched().name, main().fmt24, RoutineSheets.kindColors(main()), this::confirmTemplate, this::confirmReset);
    }

    /** The share sheet: send the routine, share the day as a picture, paste a routine. */
    private void openShare() {
        RoutineSheets.share(a, sched().name, this::shareRoutine, () -> DayCard.share(a), this::pasteRoutine);
    }

    // ---- Exam Specific (for a person with no schedule of their own yet; the rules are in FirstDay)

    private static final String KEY_FIRST_DAY_DONE = "first_day_done";
    /** Set when Hide is tapped before a schedule of one's own exists: the section is away until the app is opened again. */
    private static boolean examHiddenThisSession;
    private LinearLayout examBox;
    /** The look and clock the tiles were drawn for (the bars use the colours of the routine's look). */
    private int examPalette = -1;
    private boolean examH24;

    private void makeExam() {
        examPalette = main().palette;
        examH24 = main().fmt24;
        examBox = RoutineSheets.examSection(a, RoutineSheets.kindColors(main()), examH24, this::confirmTemplate, this::hideExam);
    }

    private boolean examDone() {
        try {
            return Store.prefs(a).getBoolean(KEY_FIRST_DAY_DONE, false);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void rememberExamDone() {
        try {
            if (FirstDay.done(main(), false)) Store.prefs(a).edit().putBoolean(KEY_FIRST_DAY_DONE, true).apply();
        } catch (RuntimeException e) {
            CrashLog.note(a, "first day", e);
        }
    }

    /** Shows or hides the section: gone once the person has a schedule of their own, and while it is hidden for this session. */
    private void refreshExam() {
        if (examBox == null) return;
        if ((main().palette != examPalette || main().fmt24 != examH24) && examBox.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) examBox.getParent();
            int at = parent.indexOfChild(examBox);
            ViewGroup.LayoutParams lp = examBox.getLayoutParams();
            parent.removeViewAt(at);
            makeExam();
            parent.addView(examBox, at, lp);
        }
        examBox.setVisibility(FirstDay.shown(main(), examDone(), examHiddenThisSession) ? View.VISIBLE : View.GONE);
    }

    private void hideExam() {
        if (FirstDay.hide(main()) == FirstDay.HIDE_FOR_GOOD) {
            rememberExamDone();
        } else {
            examHiddenThisSession = true;
            a.toastText("Hidden for now. It comes back until you make your own schedule.");
        }
        if (examBox != null) examBox.setVisibility(View.GONE);
    }

    private void confirmTemplate(final int which) {
        final Routine r = sched();
        new DBuilder(a)
                .setTitle(RoutineTemplates.name(which))
                .setMessage(RoutineTemplates.about(which) + "\n\nThe slots of \u201c" + r.name + "\u201d are replaced and you can edit every one. You can undo this.")
                .setPositiveButton("Use it", (d, w) -> {
                    String snap = a.snapshot();
                    r.copyScheduleFrom(RoutineTemplates.build(which));
                    main().syncSubs();
                    changed();
                    a.undoable("\u201c" + r.name + "\u201d now follows the " + RoutineTemplates.name(which) + " template.", snap);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Sends this routine's slots (a message with a code in it) through the phone's share sheet. */
    private void shareRoutine() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, RoutineShare.message(sched()));
            a.startActivity(Intent.createChooser(send, "Share this routine"));
        } catch (RuntimeException e) {
            CrashLog.note(a, "share routine", e);
            a.toastText("This routine could not be shared");
        }
    }

    private void pasteRoutine() {
        String text = null;
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData d = cm.getPrimaryClip();
                if (d != null && d.getItemCount() > 0) {
                    CharSequence cs = d.getItemAt(0).coerceToText(a);
                    if (cs != null) text = cs.toString();
                }
            }
        } catch (RuntimeException e) {
            text = null;
        }
        Routine in = RoutineShare.read(text);
        if (in == null) {
            a.toastText("Copy a shared routine message (or your routine from the web app) first");
            return;
        }
        String snap = a.snapshot();
        sched().copyScheduleFrom(in);
        main().syncSubs();
        changed();
        a.undoable("Routine imported into “" + sched().name + "”.", snap);
    }

    // ------------------------------------------------------------------ times

    /** Every row says what its slot is now: its time, its name, its colour, whether it is going on. Only the rows that changed are drawn again. */
    private void updateTimes(Routine.Schedule sc) {
        List<Routine.Slot> seen = new ArrayList<>();
        for (Routine.Slot sl : sc.slots) if (!sl.block.quiet) seen.add(sl);
        List<View> blocks = new ArrayList<>();
        for (int i = 0; i < seen.size() && i < rows.size(); i++) {
            rows.get(i).show(seen.get(i));
            blocks.add(rows.get(i).head);
        }
        rowsBox.set(seen, blocks, nowMinute >= 0 ? nowMinute : clockIn(sc), nowMinute >= 0, main().fmt24);
    }
}
