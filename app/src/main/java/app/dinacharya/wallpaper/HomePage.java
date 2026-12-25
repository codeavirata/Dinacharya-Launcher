package app.dinacharya.wallpaper;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.widget.Switch;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** The Home tab: a greeting, what is happening now and next, today's changes, a preview of the home screen and today's goals. */
final class HomePage extends Page {
    private TextView hello;
    private TextView dateLine;
    private LinearLayout crashBox;
    private LinearLayout nowBox;
    /** What comes after the slot going on. */
    private LinearLayout nextBox;
    private LinearLayout alarmBox;
    private LinearLayout libraryBox;
    /** The row that starts Monk mode by hand (Pro). */
    private LinearLayout monkBox;
    /** Fluid Horizon: the to-do list of the slot going on, a card of its own under the Now card. */
    private LinearLayout todoBox;
    private LinearLayout rateBox;
    private LinearLayout homeBox;
    private LinearLayout goalsBox;
    private LinearLayout circleBox;
    private AdSlot adSlot;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refreshNow();
            refreshAlarmCard();
            refreshLibrary();
            refreshMonk();
            scroll.postDelayed(this, 60000L - (System.currentTimeMillis() % 60000L) + 200L);
        }
    };

    @Override
    String hint() {
        return "This is your day. The card shows what is on now. Break, Change plan and Adjust time on it change today only; your saved routine stays as it is.";
    }

    HomePage(MainActivity host) {
        super(host);
    }

    @Override
    void build(LinearLayout body) {
        // The greeting and the date, with the day off at the end (Twilight: the way to Backup there, and the day off on its own line)
        final View off = DayOffDialog.chip(a, this::afterChange);
        Kit.Head h = Kit.head(a, Glyph.ROUTINE, "", "", Kit.twilight() ? Kit.action(a, Glyph.CLOUD, "Backup status", v -> a.go(MainActivity.TAB_BACKUP)) : off);
        hello = h.title;
        dateLine = h.sub;
        body.addView(h.view, Ui.wide(a, 0));
        if (Kit.twilight()) {
            LinearLayout own = new LinearLayout(a);
            own.setGravity(Gravity.END);
            own.addView(off);
            body.addView(own, Ui.wide(a, 0));
        }

        crashBox = Kit.column(a);
        body.addView(crashBox, Ui.wide(a, 0));
        nowBox = Kit.column(a);
        body.addView(nowBox, Ui.wide(a, Kit.sunrise() ? 22 : Kit.clean() ? 8 : 8));
        todoBox = Kit.column(a);
        body.addView(todoBox, Ui.wide(a, 0));
        circleBox = Kit.column(a);
        body.addView(circleBox, Ui.wide(a, 0));
        // what comes next and Library mode stand together: two cards, or one list in Clean
        nextBox = Kit.column(a);
        body.addView(nextBox, Ui.wide(a, 0));
        libraryBox = Kit.column(a);
        body.addView(libraryBox, Ui.wide(a, 0));
        alarmBox = Kit.column(a);
        body.addView(alarmBox, Ui.wide(a, 0));
        monkBox = Kit.column(a);
        body.addView(monkBox, Ui.wide(a, 0));

        a.extras.buildChanges(body);

        // Offered until Dinacharya is the phone's home app.
        homeBox = new LinearLayout(a);
        homeBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(homeBox, Ui.wide(a, 0));

        // The preview of the home screen, which is the day poster. It is tall, so it opens and closes (closed at first).
        final Expander.Part pp = Expander.card(a, body, "Your home screen", null, "A preview, and the button to change its look",
                "home_preview", false);
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int pw = Math.min((int) (dm.widthPixels * 0.56f), a.dp(250));
        int ph = (int) (pw * (dm.heightPixels / (float) dm.widthPixels));
        final PosterView preview = new PosterView(a);
        preview.setElevation(a.dp(3));
        a.registerPreview(preview);
        LinearLayout.LayoutParams plp = Ui.lp(a, pw, ph, 12);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        pp.body.addView(preview, plp);
        pp.body.addView(Ui.button(a, "Change the look", true, v -> {
            a.go(MainActivity.TAB_SETTINGS);
            ((SettingsPage) a.page(MainActivity.TAB_SETTINGS)).open(SettingsPage.LOOK);
        }), Ui.wide(a, 16));
        // A closed preview is not drawn or refreshed.
        preview.setVisibility(pp.isOpen() ? View.VISIBLE : View.GONE);
        pp.onToggled(open -> preview.setVisibility(open ? View.VISIBLE : View.GONE));

        goalsBox = new LinearLayout(a);
        goalsBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(goalsBox, Ui.wide(a, 0));

        // Once in a while, after the app has been in use for some days: the way to rate it on Google Play.
        rateBox = new LinearLayout(a);
        rateBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(rateBox, Ui.wide(a, 0));

        adSlot = new AdSlot(a, R.string.admob_banner_id, a::openPro);
        body.addView(adSlot, Ui.wide(a, 16));

        a.addFooter(body);
    }

    @Override
    void refresh() {
        if (!built()) return;
        AccountStore acc = new AccountStore(a);
        int h = ZonedDateTime.now(Store.zone()).getHour();
        String part = h < 5 ? "Good night" : h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening";
        String first = acc.signedIn() ? acc.firstName() : "";
        hello.setText(first.isEmpty() ? part : part + ", " + first);
        showCrashIfAny();
        refreshHomeCard();
        refreshNow();
        a.extras.refresh();
        refreshAlarmCard();
        refreshLibrary();
        refreshMonk();
        refreshCircle();
        refreshGoals();
        refreshRate();
        adSlot.refresh();
        scroll.removeCallbacks(tick);
        scroll.postDelayed(tick, 60000L - (System.currentTimeMillis() % 60000L) + 200L);
    }

    @Override
    void hidden() {
        if (scroll != null) scroll.removeCallbacks(tick);
    }

    /** Home shows the time of the day, so it is made again when the minute turns; within a minute it is kept as it is. */
    @Override
    long key() {
        return System.currentTimeMillis() / 60000L;
    }

    @Override
    long maxAgeMs() {
        return 20000L;
    }

    /** Shown again without being made again: the minute tick starts again. */
    @Override
    void revive() {
        if (scroll == null) return;
        scroll.removeCallbacks(tick);
        scroll.postDelayed(tick, 60000L - (System.currentTimeMillis() % 60000L) + 200L);
    }

    @Override
    void destroy() {
        if (adSlot != null) adSlot.release();
    }

    // ------------------------------------------------------------------ now and next

    /**
     * Dinacharya was the home app and the phone now opens another launcher (an update, another home app picked, or, on some phones, a Force
     * stop from App info). The card stays until it is put right, so it does not depend on a pop-up that went away.
     */
    private void addHomeLostCard() {
        try {
            if (!HomeRole.lostNow(a)) return;
            LinearLayout card = Ui.section(a, homeBox, "Home app", "Dinacharya is not your home app");
            card.addView(Ui.label(a, "The Home button opens another launcher now. This happens after an update, or on some phones when the app "
                    + "is closed from App info (Force stop). One tap puts Dinacharya back.", 13, Ui.MUTED, false), Ui.wide(a, 4));
            card.addView(Ui.button(a, "Make it my home app", true, v -> HomeRole.request(a)), Ui.wide(a, 12));
            card.addView(Ui.button(a, "Stop asking", false, v -> {
                HomeRole.forget(a);
                refreshHomeCard();
            }), Ui.wide(a, 8));
        } catch (RuntimeException e) {
            CrashLog.note(a, "home lost card", e);
        }
    }

    /** The setup card: shown while a feature the person chose still needs a setting. Features they did not choose are never nagged about. */
    private void refreshHomeCard() {
        homeBox.removeAllViews();
        addHomeLostCard();
        java.util.List<Integer> todo = Features.unfinished(a);
        if (todo.isEmpty()) return;
        LinearLayout card = Ui.section(a, homeBox, "Setup", todo.size() == 1 ? "1 feature still to finish" : todo.size() + " features still to finish");
        card.addView(a.note("You chose these, and each needs one more setting. Each opens a short page that says what it is for."), Ui.wide(a, 6));
        boolean first = true;
        for (final int f : todo) {
            card.addView(Ui.statusRow(a, Features.title(f), Features.lacking(a, f), false, "Finish", () -> a.startActivity(
                    new Intent(a, SetupActivity.class).putExtra(SetupActivity.EXTRA_REVIEW, true).putExtra(SetupActivity.EXTRA_FEATURE, f))),
                    Ui.wide(a, first ? 8 : 2));
            first = false;
        }
        card.addView(Ui.button(a, "Add or fix features", true, v -> a.startActivity(new Intent(a, SetupActivity.class)
                .putExtra(SetupActivity.EXTRA_REVIEW, true))), Ui.wide(a, 10));
        if (Ui.modern) card.addView(Ui.button(a, "Show me around", false, v -> a.startWalkthrough()), Ui.wide(a, 6));
        else card.addView(Ui.button(a, "Take the tour", false, v -> a.startActivity(new Intent(a, TourActivity.class))), Ui.wide(a, 6));
    }

    /** The card at the top of Home: the slot that is going on. In Sunrise it is the day's arc, with no card round it. */
    private void refreshNow() {
        buildNow();
    }

    private void buildNow() {
        nowBox.removeAllViews();
        nextBox.removeAllViews();
        if (todoBox != null) todoBox.removeAllViews();
        Routine m = a.routine();
        long now = System.currentTimeMillis();
        Plan.DayPlan saved;
        Plan.DayPlan p;
        try {
            saved = Plan.resolve(m, Store.overrides(a, m), now, Store.zone());
            // The day as it is going: a start put off, a break, a slot carried on or finished early, the day off.
            p = Store.livePlan(a, m, saved, now);
        } catch (RuntimeException e) {
            CrashLog.note(a, "now card", e);
            return;
        }
        String day = p.day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Lang.locale()));
        dateLine.setText(m.tempFor(p.day) != null ? day + " \u00B7 " + m.forDay(p.day).name : day);   // a day with a routine of its own says so

        // Sunrise has no card: the arc and the answers stand on the page. Clean: a white card. Twilight: a tinted one.
        final boolean sunrise = Kit.sunrise();
        final int heroInk = Kit.twilight() ? Ui.T.nowInk : Ui.INK;
        final int heroQuiet = Kit.twilight() ? Ui.T.nowQuiet : Ui.MUTED;
        LinearLayout card = sunrise ? Kit.column(a) : Kit.hero(a, Ui.T.now);
        card.setOnClickListener(v -> a.go(MainActivity.TAB_ROUTINE));

        int next = -1;
        for (int i = 0; i < p.sc.slots.size(); i++) {
            Routine.Slot s = p.sc.slots.get(i);
            if (s.start > p.tt && !s.block.skipped && !s.block.isGap() && !s.block.quiet) {
                next = i;
                break;
            }
        }
        final AlarmState state = Store.alarmState(a);
        Routine.Block now0 = p.cur >= 0 ? p.sc.slots.get(p.cur).block : null;
        final boolean dayOff = now0 != null && now0.live == Routine.LIVE_OFF;
        final boolean onBreak = now0 != null && now0.live == Routine.LIVE_BREAK;
        final boolean waiting = now0 != null && now0.live == Routine.LIVE_WAIT;
        // the alarm went off and has not been answered: the slot starts when you answer
        final boolean noResponse = waiting && LivePlan.NORESP_TITLE.equals(now0.title);
        if (p.cur >= 0) {
            Routine.Slot s = p.sc.slots.get(p.cur);
            Routine.Block b = s.block;
            final int tt = saved.tt;
            Routine.Block owner = ownerBlock(saved, b, tt);
            String sub = owner.sub.isEmpty() || Routine.isOther(owner.sub) ? "" : " \u00B7 " + owner.sub;
            String head = dayOff ? "Day off" : onBreak ? "On a break" : noResponse ? "No response" : waiting ? "Starting later" : "Now";
            int left = Math.max(0, s.end - p.tt);
            boolean plainNow = !dayOff && !onBreak && !noResponse && !waiting;
            String headWords = head + (dayOff ? "" : sub), name = dayOff ? "Enjoy your day off" : titleOf(owner);
            String range = Routine.formatTime(s.start, m.fmt24) + " \u2013 " + Routine.formatTime(s.end, m.fmt24);
            String leftWords = Routine.formatDuration(left) + " left";
            float frac = (p.tt - s.start) / (float) Math.max(1, s.end - s.start);
            if (sunrise) {   // the words stand inside the sun's arc
                int span = Math.max(1, p.sc.bedStart - p.sc.start);
                DayArc arc = new DayArc(a, (p.tt - p.sc.start) / (float) span);
                TextView one = Ui.label(a, headWords, 13, Ui.MUTED, false);
                one.setGravity(Gravity.CENTER);
                arc.words.addView(one, Ui.wide(a, 0));
                TextView title = Ui.label(a, name, 22, Ui.INK, true);
                title.setTypeface(LookStore.strong(Ui.look));
                title.setLetterSpacing(-0.018f);
                title.setGravity(Gravity.CENTER);
                title.setMaxLines(2);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                arc.words.addView(title, Ui.wide(a, 0));
                if (plainNow) {
                    TextView two = Ui.label(a, leftWords, 15, Ui.MUTED, false);
                    two.setGravity(Gravity.CENTER);
                    arc.words.addView(two, Ui.wide(a, 0));
                }
                card.addView(arc, Ui.wide(a, 0));
                LinearLayout ends = Kit.line(a);
                ends.setPadding(a.dp(4), a.dp(4), a.dp(4), 0);
                ends.addView(Ui.label(a, "Wake " + Routine.formatTime(p.sc.start, m.fmt24), 13, Ui.MUTED, false), Kit.grow());
                ends.addView(Ui.label(a, (p.sc.hasSleep ? "Bed " : "End ") + Routine.formatTime(p.sc.bedStart, m.fmt24), 13, Ui.MUTED, false));
                card.addView(ends, Ui.wide(a, 0));
            } else if (Kit.clean()) {
                card.addView(Ui.label(a, headWords, 14, Ui.MUTED, true), Ui.wide(a, 0));
                TextView title = Ui.display(a, name, 28, Ui.INK);
                title.setMaxLines(3);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                card.addView(title, Ui.wide(a, 0));
                if (plainNow) card.addView(Ui.label(a, range, 14, Ui.MUTED, false), Ui.wide(a, 2));
                if (!dayOff) {
                    View bar = Kit.progress(a, frac, Ui.TEAL, Ui.TONAL, 12);
                    ((LinearLayout.LayoutParams) bar.getLayoutParams()).topMargin = a.dp(18);
                    card.addView(bar);
                    card.addView(Ui.label(a, leftWords, 14, Ui.INK, true), Ui.wide(a, 8));
                }
            } else {   // Twilight: a round icon beside the name, and the times as two small facts
                LinearLayout top = Kit.line(a);
                int type = Looks.type(owner.kind, owner.sub);
                View orb = Kit.orb(a, dayOff ? Glyph.SUNRISE : onBreak ? Glyph.COFFEE : Kit.glyphOf(type), Ui.T.fill, Ui.T.now, 56);
                LinearLayout.LayoutParams ol = (LinearLayout.LayoutParams) orb.getLayoutParams();
                ol.setMarginStart(a.dp(-6));
                ol.topMargin = a.dp(-6);
                ol.bottomMargin = a.dp(-6);
                top.addView(orb, ol);
                LinearLayout words = Kit.column(a);
                words.addView(Ui.label(a, headWords, 13, heroInk, true), Ui.wide(a, 0));
                TextView title = Ui.label(a, name, 24, heroInk, false);
                title.setMaxLines(3);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                words.addView(title, Ui.wide(a, 0));
                LinearLayout.LayoutParams wl = Kit.grow();
                wl.setMarginStart(a.dp(10));
                top.addView(words, wl);
                card.addView(top, Ui.wide(a, 0));
                if (plainNow) {
                    Glass.Flow facts = new Glass.Flow(a, 8);
                    int fill = DaySky.mix(Ui.T.now, Ui.T.fill, 0.16f);
                    facts.addView(Kit.fact(a, Glyph.CLOCK, range, fill, heroInk));
                    facts.addView(Kit.fact(a, Glyph.HOURGLASS, leftWords, fill, heroInk));
                    card.addView(facts, Ui.wide(a, 14));
                }
                if (!dayOff) {
                    View bar = Kit.progress(a, frac, Ui.T.fill, Ui.night ? 0xFF303635 : 0xFFDEE4E3, 4);
                    ((LinearLayout.LayoutParams) bar.getLayoutParams()).topMargin = a.dp(14);
                    card.addView(bar);
                }
            }
            if (dayOff) {
                card.addView(Glass.text(a, "No alarm will ring until you plan the day again, or tomorrow.", 14, heroQuiet, false), Ui.wide(a, 8));
                if (state.planAt > now) {
                    card.addView(Glass.text(a, "I will ask again at " + Routine.formatTime(minuteOf(state.planAt), m.fmt24), 14, heroInk, true), Ui.wide(a, 8));
                }
            } else if (onBreak) {
                card.addView(Glass.text(a, "Break until " + Routine.formatTime(s.end, m.fmt24) + " · " + Routine.formatDuration(left) + " left", 15, heroInk, false), Ui.wide(a, 8));
                card.addView(Glass.text(a, "Then back to " + titleOf(owner) + ", which ends at " + Routine.formatTime(slotEnd(saved, owner, tt), m.fmt24), 14, heroQuiet, false), Ui.wide(a, 4));
            } else if (noResponse) {
                card.addView(Glass.text(a, "No answer yet. The slot starts when you answer.", 15, heroInk, false), Ui.wide(a, 8));
                card.addView(Glass.text(a, "It was to start at " + Routine.formatTime(slotStart(saved, owner, tt), m.fmt24) + ", and ends at "
                        + Routine.formatTime(slotEnd(saved, owner, tt), m.fmt24), 14, heroQuiet, false), Ui.wide(a, 4));
            } else if (waiting) {
                card.addView(Glass.text(a, "Starts at " + Routine.formatTime(s.end, m.fmt24) + " · in " + Routine.formatDuration(left), 15, heroInk, false), Ui.wide(a, 8));
                card.addView(Glass.text(a, "It was to start at " + Routine.formatTime(slotStart(saved, owner, tt), m.fmt24) + ", and ends at "
                        + Routine.formatTime(slotEnd(saved, owner, tt), m.fmt24), 14, heroQuiet, false), Ui.wide(a, 4));
            } else {
                String changed = changeNote(b, s, saved, owner, tt, m.fmt24);
                if (!changed.isEmpty()) card.addView(Glass.text(a, changed, 13, Kit.twilight() ? heroInk : Ui.TEAL_DARK, true), Ui.wide(a, 6));
            }
            if (!dayOff && owner.note != null && !owner.note.trim().isEmpty()) {
                TextView note = Glass.text(a, "📝  " + owner.note.trim(), 14, heroInk, false);
                note.setMaxLines(3);
                card.addView(note, Ui.wide(a, 14));
            }
            if (dayOff) addDayOffActions(card);
            else addNowActions(card, saved, p, now, state);
        } else {
            card.addView(Ui.label(a, "Now", 14, heroQuiet, true), Ui.wide(a, 0));
            card.addView(Ui.display(a, "Free time", 28, heroInk), Ui.wide(a, 6));
        }
        if (next >= 0 && !dayOff) {
            Routine.Slot s = p.sc.slots.get(next);
            int in = Math.max(0, s.start - p.tt);
            final int nextIndex = SlotPlay.indexOfPart(saved, s.block.slotSrc(), s.start);
            final Plan.DayPlan plan = saved;
            addNext(titleOf(s.block), Routine.formatTime(s.start, m.fmt24), Routine.formatDuration(in), Looks.type(s.block.kind, s.block.sub), v -> openTodos(plan, nextIndex));
        }
        nowBox.addView(card, Ui.wide(a, 0));
        nextWithLibrary();
    }

    /** The slot after this one, as the design of the theme has it. A tap opens its to-do list. */
    private void addNext(String name, String time, String in, int type, View.OnClickListener open) {
        View row;
        if (Kit.clean()) {
            row = Kit.row(a, Kit.typeBadge(a, type), name, Lang.tr("Next up") + " \u00B7 " + time, null);
        } else if (Kit.sunrise()) {
            LinearLayout l = Kit.line(a);
            l.setPadding(a.dp(20), a.dp(16), a.dp(20), a.dp(16));
            l.setBackground(Ui.pressable(a, Ui.SURFACE, 0, 28, Ui.RIPPLE));
            LinearLayout words = Kit.column(a);
            words.addView(Ui.label(a, "Next up", 13, Ui.MUTED, false), Ui.wide(a, 0));
            words.addView(Ui.label(a, name, 16, Ui.INK, true), Ui.wide(a, 0));
            l.addView(words, Kit.grow());
            l.addView(Ui.label(a, time, 15, Ui.INK, true), Kit.start(a, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
            row = l;
        } else {
            LinearLayout l = Kit.card(a);
            l.setBackground(Ui.pressable(a, Ui.SURFACE, 0, 24, Ui.RIPPLE));
            LinearLayout top = Kit.line(a);
            top.addView(Kit.typeBadge(a, type));
            LinearLayout words = Kit.column(a);
            words.addView(Ui.label(a, "Next up", 12, Ui.MUTED, true), Ui.wide(a, 0));
            words.addView(Ui.label(a, name, 16, Ui.INK, true), Ui.wide(a, 0));
            words.addView(Ui.label(a, time + " \u00B7 in " + in, 14, Ui.MUTED, false), Ui.wide(a, 0));
            LinearLayout.LayoutParams wl = Kit.grow();
            wl.setMarginStart(a.dp(16));
            top.addView(words, wl);
            top.addView(Kit.chevron(a));
            l.addView(top, Ui.wide(a, 0));
            l.addView(Ui.label(a, "Tap it to add a to-do list for it.", 12, Ui.MUTED, false), Ui.wide(a, 8));
            row = l;
        }
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(open);
        nextBox.addView(row, Ui.wide(a, Kit.clean() ? 22 : Kit.sunrise() ? 14 : 12));
    }

    /** Clean: what comes next and Library mode are one list, round at its two ends. */
    private void nextWithLibrary() {
        if (!Kit.clean() || libraryBox == null || nextBox == null) return;
        boolean both = nextBox.getChildCount() > 0;
        join(nextBox, true, libraryBox.getChildCount() == 0, 22);
        join(libraryBox, !both, true, both ? 2 : 22);
    }

    private void join(LinearLayout box, boolean first, boolean last, float top) {
        if (box.getChildCount() == 0) return;
        View v = box.getChildAt(0);
        float t = first ? 20 : 4, f = last ? 20 : 4;
        v.setBackground(Kit.touch(a, Kit.corners(a, Ui.SURFACE, t, t, f, f), t, t, f, f, Ui.RIPPLE));
        v.setLayoutParams(Ui.wide(a, top));
    }

    private static String titleOf(Routine.Block b) {
        return b.title.isEmpty() ? Routine.KIND_NAMES[b.kind] : b.title;
    }

    /**
     * The block of the saved plan this part of the live day belongs to (a break or a wait belongs to the slot it sits in), at minute {@code tt}.
     * A slot changed in the middle is several parts with one number, so the part is found by the minute, not by the number alone: the first part
     * is the time before the change and still has the old name.
     */
    static Routine.Block ownerBlock(Plan.DayPlan saved, Routine.Block b, int tt) {
        int i = partIndex(saved, b, tt);
        return i >= 0 ? saved.sc.slots.get(i).block : b;
    }

    /**
     * Index in the saved plan of the part the live row {@code b} belongs to. A live row knows the planned start of its part ({@code partMs}), which
     * is exact even when the part began early or late; without it (a row that was not built from the saved plan) the minute decides.
     */
    static int partIndex(Plan.DayPlan saved, Routine.Block b, int tt) {
        if (b.partMs > 0L) return SlotPlay.indexOfPartStart(saved, b.slotSrc(), b.partMs);
        return SlotPlay.indexOfPart(saved, b.slotSrc(), tt);
    }

    /**
     * Whether the part before the one that is going on really ran: some of it is a work row of the live day, not only a wait or "No response"
     * (a slot changed while the alarm was unanswered has its first part spent entirely waiting, and there is nothing of it to carry on).
     */
    static boolean partBeforeRan(Plan.DayPlan saved, Plan.DayPlan live, Routine.Block b, int tt) {
        int mi = partIndex(saved, b, tt);
        int pi = mi < 0 ? -1 : SlotPlay.previousIndex(saved, mi);
        if (pi < 0) return false;
        int src = saved.sc.slots.get(pi).block.src;
        long start = saved.slotStartMs(pi);
        for (Routine.Slot s : live.sc.slots) {
            Routine.Block r = s.block;
            if (r.src == src && !r.skipped && (r.partMs <= 0L || Math.abs(r.partMs - start) < 60000L)) return true;
        }
        return false;
    }

    /** When the part of the saved plan that the live row belongs to was planned to begin (milliseconds), or 0 when not found. */
    static long partStartOf(Plan.DayPlan saved, Routine.Block b, int tt) {
        int i = partIndex(saved, b, tt);
        return i >= 0 ? saved.slotStartMs(i) : 0L;
    }

    private static int slotStart(Plan.DayPlan saved, Routine.Block b, int tt) {
        int i = partIndex(saved, b, tt);
        return i >= 0 ? saved.sc.slots.get(i).start : 0;
    }

    private static int slotEnd(Plan.DayPlan saved, Routine.Block b, int tt) {
        int i = partIndex(saved, b, tt);
        return i >= 0 ? saved.sc.slots.get(i).end : 0;
    }

    /** One line under the time when the slot began or ended other than planned: "Started late", "Carried on", "Started early". */
    private static String changeNote(Routine.Block b, Routine.Slot s, Plan.DayPlan saved, Routine.Block owner, int tt, boolean h24) {
        int ps = slotStart(saved, b, tt);
        int pe = slotEnd(saved, b, tt);
        switch (b.live) {
            case Routine.LIVE_LATE:
                return "Started late, at " + Routine.formatTime(s.start, h24) + " instead of " + Routine.formatTime(ps, h24);
            case Routine.LIVE_EARLY:
                return "Started early, at " + Routine.formatTime(s.start, h24) + " instead of " + Routine.formatTime(ps, h24);
            case Routine.LIVE_CARRIED:
                return "Carried on, so it ends at " + Routine.formatTime(s.end, h24) + " instead of " + Routine.formatTime(pe, h24);
            case Routine.LIVE_CUT:
                return "Finished early, at " + Routine.formatTime(s.end, h24) + " instead of " + Routine.formatTime(pe, h24);
            default:
                return "";
        }
    }

    // ------------------------------------------------------------------ break, finishing early and to-do

    /** Under a day off: plan the day, or go back to the schedule as it was. */
    private void addDayOffActions(LinearLayout card) {
        card.addView(Glass.row(a, 10,
                Glass.main(a, "Plan the day", v -> DayOffDialog.openPlanner(a)),
                Glass.glass(a, "Back to my schedule", v -> {
                    SlotActions.endDayOff(a);
                    a.toastText("Your schedule is back. The alarms ring again.");
                    afterChange();
                })), Ui.wide(a, 22));
    }

    /**
     * Under the slot that is going on. Two main answers: Finish and Break (Back to work while on a break). Under them, smaller ones that
     * matter as much: Adjust time, Change plan and the to-do list.
     */
    private void addNowActions(LinearLayout card, final Plan.DayPlan saved, final Plan.DayPlan p, long now, AlarmState state) {
        final Routine.Block b = p.sc.slots.get(p.cur).block;
        final boolean onBreak = b.live == Routine.LIVE_BREAK;
        final boolean waiting = b.live == Routine.LIVE_WAIT;
        a.mark("now", card);   // for the guided walkthrough
        if (waiting) addWaitChoices(card, saved, p);
        // a strict slot: no early finish, no break, no change of time or plan until it ends
        final SlotNow strictNow = SlotNow.read(a);
        final boolean strict = strictNow.strict;
        final EarlyFinish.Offer offer = waiting || strict ? null : EarlyFinish.of(p, nextDayOf(p), now);
        List<View> mains = new ArrayList<>();
        if (onBreak) {
            View.OnClickListener back = v -> {
                SlotActions.endBreak(a);
                afterChange();
            };
            mains.add(Ui.modern ? Kit.answer(a, true, Glyph.PLAY, "Back to work", back) : Glass.main(a, "Back to work", back));
            if (offer != null) {
                View.OnClickListener fin = v -> SlotSheets.finish(a, offer, this::afterChange);
                mains.add(Ui.modern ? Kit.answer(a, false, Glyph.CHECK, finishLabel(offer), fin) : Glass.glass(a, finishLabel(offer), fin));
            }
        } else if (!waiting) {
            if (offer != null) {
                View.OnClickListener fin = v -> SlotSheets.finish(a, offer, this::afterChange);
                mains.add(Ui.modern ? Kit.answer(a, true, Glyph.CHECK, finishLabel(offer), fin) : Glass.main(a, finishLabel(offer), fin));
            }
            if (!strict && SlotPlay.canBreak(p)) {
                View.OnClickListener brk = v -> SlotSheets.takeBreak(a, p, this::afterChange);
                mains.add(Ui.modern ? Kit.answer(a, false, Glyph.COFFEE, "Break", brk) : Glass.glass(a, "Break", brk));
            }
        }
        final List<Kit.Small> smalls = new ArrayList<>();
        int changeAt = -1;
        final Routine.Block owner = ownerBlock(saved, b, saved.tt);
        if (!onBreak && !waiting) {
            boolean sameSlot = saved.cur >= 0 && saved.sc.slots.get(saved.cur).block.src == b.src && b.live != Routine.LIVE_CARRIED;
            if (!strict && sameSlot && SlotAdjust.of(saved, now) != null) {
                View.OnClickListener adj = v -> SlotSheets.adjustTime(a, this::afterChange);
                smalls.add(new Kit.Small(Glyph.TIMER, "Adjust time", adj));
            }
            if (!strict && owner.src >= 0 && !owner.skipped && owner.kind != Routine.SLEEP) {
                // the part that is going on; a slot that began early has no slot before it to carry on (it was finished on purpose, and its later
                // rows after a break carry no "early" tag, so the part's planned start tells), and a slot that is itself carried on has none either
                final long partStart = partStartOf(saved, b, saved.tt);
                final boolean beganEarly = b.live == Routine.LIVE_EARLY || (b.partMs > 0L && p.slotStartMs(p.cur) < b.partMs);
                final boolean allowPrev = !beganEarly && b.live != Routine.LIVE_CARRIED && partBeforeRan(saved, p, b, saved.tt);
                View.OnClickListener chg = v -> askNewName(saved.day.toString(), owner.src, owner.title, 0L, partStart, allowPrev, false);
                changeAt = smalls.size();
                smalls.add(new Kit.Small(Glyph.SWAP, "Change plan", chg));
            }
        }
        final int sIdx = partIndex(saved, b, saved.tt);
        if (sIdx >= 0 && !saved.sc.slots.get(sIdx).block.skipped) {
            Routine.Block ob = saved.sc.slots.get(sIdx).block;
            Todos t = Store.todosFor(a, saved.day, blocksOf(saved));
            int[] cnt = SlotTodo.counts(todoRows(saved, ob, t));   // the slot's things, its goals and what is on their lists
            String todoLabel = cnt[1] == 0 ? "To-do" : "To-do  " + cnt[0] + "/" + cnt[1];
            View.OnClickListener td = v -> openTodos(saved, sIdx);
            smalls.add(new Kit.Small(Glyph.LIST, todoLabel, td));
        }
        if (!mains.isEmpty()) {   // Finish is the wider one, except in Sunrise, where the two are alike
            LinearLayout row = Kit.line(a);
            for (int i = 0; i < mains.size(); i++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, i == 0 && !Kit.sunrise() && mains.size() > 1 ? 1.45f : 1f);
                if (i > 0) lp.setMarginStart(a.dp(Kit.sunrise() ? 10 : 8));
                row.addView(mains.get(i), lp);
            }
            card.addView(row, Ui.wide(a, Kit.sunrise() ? 20 : 16));
        }
        if (!smalls.isEmpty()) {
            final int change = changeAt;
            card.addView(Kit.smalls(a, smalls, (i, v) -> {
                if (i == change) a.mark("change", v);   // for the guided walkthrough
            }), Ui.wide(a, Kit.sunrise() ? 10 : Kit.clean() ? 16 : 10));
        }
        if (strict) {
            TextView note = Ui.label(a, Strict.note(a, strictNow.endMs), 14, Kit.twilight() ? Ui.T.nowQuiet : Ui.MUTED, true);
            card.addView(note, Ui.wide(a, 12));
        }
        addInlineTodos(card, saved, sIdx);
    }

    /** The words on the main button: sleeping and waking early keep their own names. */
    private static String finishLabel(EarlyFinish.Offer o) {
        if (o.kind == EarlyFinish.SLEEP) return "Early sleep";
        if (o.curIsSleep) return "Early wake";
        return "Finish";
    }

    /**
     * While a slot's start is put off: start it now, carry on the slot before for a while (the wait then ends where that stops), or
     * take another plan in its place for today. The same answers the alarm screen has.
     */
    private void addWaitChoices(LinearLayout card, final Plan.DayPlan saved, final Plan.DayPlan p) {
        Routine.Block w = p.sc.slots.get(p.cur).block;
        final int oi = partIndex(saved, w, saved.tt);
        if (oi < 0) return;
        final Routine.Block ob = saved.sc.slots.get(oi).block;
        final String day = saved.day.toString();
        final long sStart = saved.slotStartMs(oi);
        final long sEnd = saved.slotEndMs(oi);
        final long waitEnd = p.slotEndMs(p.cur);
        final String title = ob.title.isEmpty() ? Routine.KIND_NAMES[ob.kind] : ob.title;
        List<View> mains = new ArrayList<>();
        mains.add(Glass.main(a, "Start", v -> {
            SlotActions.startWaitingNow(a, day, ob.src, ob.title);
            afterChange();
        }));
        int pi = SlotPlay.previousIndex(saved, oi);
        if (pi >= 0) {
            Routine.Block pb = saved.sc.slots.get(pi).block;
            final SlotActions.Prev prev = new SlotActions.Prev(pb.src, pb.title);
            final String prevTitle = pb.title.isEmpty() ? Routine.KIND_NAMES[pb.kind] : pb.title;
            mains.add(Glass.glass(a, "Continue", v -> askContinue(day, ob, title, sStart, sEnd, waitEnd, prev, prevTitle)));
        }
        card.addView(Glass.row(a, 10, mains.toArray(new View[0])), Ui.wide(a, 22));
        Glass.Flow chips = new Glass.Flow(a, 8);
        chips.addView(Glass.chip(a, "Change plan", v -> askNewName(day, ob.src, ob.title, sStart, sStart, true, true)));
        card.addView(chips, Ui.wide(a, 14));
    }

    /** "Continue the slot before until ...": round buttons for the time, or the whole slot. The wait ends when it does. */
    private void askContinue(final String day, final Routine.Block ob, final String title, final long sStart, final long sEnd, long waitEnd,
                             final SlotActions.Prev prev, String prevTitle) {
        final long now = System.currentTimeMillis();
        int room = SlotPlay.roomMinutes(now, sEnd);
        int initial = Math.max(SlotPlay.STEP, Math.round(Math.max(0L, waitEnd - now) / 60000f));
        SlotSheets.continueSheet(a, prevTitle, title, initial, room, m -> {
            long until = SlotActions.continuePreviousWhileWaiting(a, day, ob.src, ob.title, sStart, sEnd, prev, m);
            a.toastText("“" + title + "” starts at " + Routine.formatTime(minuteOf(until), a.routine().fmt24));
            afterChange();
        });
    }

    /**
     * "Change plan": the slot is called something else for today only (or the slot before goes on, or two slots swap). The new plan begins
     * <b>now</b> (see {@link ReplaceFromNow}): the time before it stays a delayed start or "No response" and is not part of it. During a late start
     * ({@code endWait}) the wait ends now; on the slot that is running it changes only that slot. The slot keeps its type unless another is chosen.
     */
    private void askNewName(final String day, final int src, final String title, final long sStart, final long partStart, boolean allowPrev, final boolean endWait) {
        SlotSheets.changePlan(a, day, src, title, partStart, allowPrev, new SlotSheets.ChangeHost() {
            @Override
            public void unchanged() {
                if (endWait) SlotActions.startWaitingNow(a, day, src, title);
                afterChange();
            }

            @Override
            public void replace(String n, int mins, int kind, String sub) {
                ReplaceFromNow.Placed p = SlotActions.changePart(a, day, src, title, n, mins, sStart, endWait, kind, sub, partStart);
                a.toastText(SlotActions.placedText(a, n, p));
                afterChange();
            }

            @Override
            public void continuePrevious(SlotActions.Prev prev, int minutes) {
                Routine base = a.routine();
                Plan.DayPlan dp = Plan.plan(base, Store.overrides(a, base), java.time.LocalDate.parse(day), Store.zone());
                // the part that is going on, not the first part of the slot
                int mi = partStart > 0 ? SlotPlay.indexOfPartStart(dp, src, partStart) : SlotPlay.indexOfSrc(dp, src);
                long slotStart = mi < 0 ? sStart : dp.slotStartMs(mi);
                long sEnd = mi < 0 ? sStart + 60 * 60000L : dp.slotEndMs(mi);
                long until = SlotActions.continueFrom(a, day, src, title, slotStart, sEnd, prev, minutes, endWait);
                a.toastText("“" + prev.title + "” goes on until " + Routine.formatTime(minuteOf(until), a.routine().fmt24));
                afterChange();
            }

            @Override
            public void swap(Routine.Block o, boolean places, boolean whole, int mins) {
                SlotActions.swapWith(a, day, src, title, partStart, o.src, o.title, o.mins, places, whole ? 0 : mins);
                a.toastText("Swapped with " + o.title);
                afterChange();
            }

            @Override
            public Runnable takeOff() {
                return null;
            }
        });
    }

    /** The plan of the day after {@code p}: the night's sleep is the last slot of its day, and "Early wake" starts the next one. */
    private Plan.DayPlan nextDayOf(Plan.DayPlan p) {
        try {
            Routine m = a.routine();
            return Plan.plan(m, Store.overrides(a, m), p.day.plusDays(1), Store.zone());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The whole list of a slot of the saved plan: its own things, then its goals with the things on their lists (see {@link SlotTodo}). */
    private List<SlotTodo.Row> todoRows(Plan.DayPlan saved, Routine.Block b, Todos t) {
        List<Routine.Block> blocks = blocksOf(saved);
        return SlotTodo.rows(t, saved.day, blocks, b.slotSrc(), a.routine().goalsFor(saved.day, blocks), SlotTodo.passedMinutes(saved, b.slotSrc()));
    }

    static List<Routine.Block> blocksOf(Plan.DayPlan p) {
        List<Routine.Block> blocks = new java.util.ArrayList<>();
        for (Routine.Slot sl : p.sc.slots) blocks.add(sl.block);
        return blocks;
    }

    /**
     * Every to-do of the slot going on, right on the card: tick them here, and add or repeat them with
     * the To-do button. The list opens and closes (it stays as it was left).
     */
    private void addInlineTodos(LinearLayout card, final Plan.DayPlan saved, int sIdx) {
        if (sIdx < 0) return;
        Routine.Block b = saved.sc.slots.get(sIdx).block;
        if (b.src < 0 || b.skipped) return;
        final Todos t = Store.todosFor(a, saved.day, blocksOf(saved));
        List<SlotTodo.Row> rows = todoRows(saved, b, t);
        int[] cnt = SlotTodo.counts(rows);
        if (cnt[1] == 0) return;
        if (Ui.modern) {
            fluidTodoCard(saved, sIdx, rows, cnt, t);
            return;
        }
        Expander.Part part = Expander.moreOnDark(a, card, "Your to-do list", "home_todo", true);
        part.setSummary(cnt[0] + " of " + cnt[1] + " done");
        for (final SlotTodo.Row row : rows) {
            if (row.type == SlotTodo.HEAD) {
                // a goal with its own to-dos: not a thing to tick, it heads its list and is done when everything under it is
                LinearLayout hl = new LinearLayout(a);
                hl.setOrientation(LinearLayout.HORIZONTAL);
                TextView h = Ui.label(a, row.text, 13, 0xE6FFFFFF, true);
                if (row.done) h.setPaintFlags(h.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                hl.addView(h, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                hl.addView(Ui.label(a, row.ticked + " of " + row.total, 13, 0xCCFFFFFF, false));
                part.body.addView(hl, Ui.wide(a, 8));
                continue;
            }
            CheckBox cb = new CheckBox(a);
            cb.setText(row.byTime ? row.text + "  ·  " + Lang.tr("time reached") : row.text);
            cb.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
            cb.setTextColor(row.done ? 0xB3FFFFFF : 0xFFFFFFFF);
            cb.setButtonTintList(ColorStateList.valueOf(0xFFFFFFFF));
            if (row.done) cb.setPaintFlags(cb.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            cb.setChecked(row.done);
            cb.setEnabled(row.tickable());
            cb.setOnCheckedChangeListener((v, on) -> {
                if (!SlotTodo.tick(t, saved.day, row, on)) return;
                Store.saveTodos(a, t);
                a.previewChanged();
                refreshNow();
            });
            LinearLayout.LayoutParams lp = Ui.wide(a, 0);
            if (row.type == SlotTodo.STEP) lp.setMarginStart(a.dp(22));
            part.body.addView(cb, lp);
        }
    }

    /**
     * Fluid Horizon: "Your to-do list" as a card of its own. The header says how many are done and opens and closes the card; each
     * thing has a round box; "+ Add task" opens the slot's list to write a new one.
     */
    private void fluidTodoCard(final Plan.DayPlan saved, final int sIdx, List<SlotTodo.Row> rows, int[] cnt, final Todos t) {
        if (todoBox == null) return;
        final android.content.SharedPreferences sp = Store.prefs(a);
        boolean open = sp.getBoolean("home_todo_open", true);
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(18), a.dp(4), a.dp(18), a.dp(8));
        card.setBackground(Ui.box(a, Ui.SURFACE, 0, Kit.cardR()));

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setMinimumHeight(a.dp(52));
        head.setClickable(true);
        head.addView(Ui.label(a, "Your to-do list", 16, Ui.INK, true));
        TextView done = Ui.label(a, cnt[0] + " of " + cnt[1] + " done", 12, Ui.TEAL_DARK, true);
        done.setPadding(a.dp(10), a.dp(4), a.dp(10), a.dp(4));
        done.setBackground(Ui.box(a, Ui.ACCENT_SOFT, 0, 999));
        done.setFontFeatureSettings("tnum");
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dl.setMarginStart(a.dp(10));
        head.addView(done, dl);
        head.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        final Glyph chev = new Glyph(a, Glyph.CHEVRON_DOWN, Ui.MUTED);
        chev.setRotation(open ? 180f : 0f);
        head.addView(chev, new LinearLayout.LayoutParams(a.dp(22), a.dp(22)));
        card.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setVisibility(open ? View.VISIBLE : View.GONE);
        for (final SlotTodo.Row row : rows) {
            if (row.type == SlotTodo.HEAD) {   // a goal that heads its own list: not a thing to tick
                LinearLayout hl = new LinearLayout(a);
                hl.setOrientation(LinearLayout.HORIZONTAL);
                hl.setMinimumHeight(a.dp(40));
                hl.setGravity(Gravity.CENTER_VERTICAL);
                TextView h = Ui.label(a, row.text, 13, Ui.MUTED, true);
                if (row.done) h.setPaintFlags(h.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                hl.addView(h, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                hl.addView(Ui.label(a, row.ticked + " of " + row.total, 13, Ui.MUTED, false));
                list.addView(hl, Ui.wide(a, 0));
                continue;
            }
            CheckBox cb = new CheckBox(a);
            cb.setButtonDrawable(new CircleTick(a.dp(22), Ui.TEAL_DARK, Ui.MUTED, Ui.SURFACE, a.dp(1.6f)));
            cb.setPadding(a.dp(10), 0, 0, 0);
            cb.setMinHeight(a.dp(44));
            cb.setText(row.byTime ? row.text + "  ·  " + Lang.tr("time reached") : row.text);
            cb.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
            cb.setTextColor(row.done ? Ui.MUTED : Ui.INK);
            if (row.done) cb.setPaintFlags(cb.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            cb.setChecked(row.done);
            cb.setEnabled(row.tickable());
            cb.setOnCheckedChangeListener((v, on) -> {
                if (!SlotTodo.tick(t, saved.day, row, on)) return;
                Store.saveTodos(a, t);
                a.previewChanged();
                refreshNow();
            });
            LinearLayout.LayoutParams lp = Ui.wide(a, 0);
            if (row.type == SlotTodo.STEP) lp.setMarginStart(a.dp(22));
            list.addView(cb, lp);
        }
        TextView add = Ui.label(a, "+ Add task", 15, Ui.TEAL_DARK, true);
        add.setGravity(Gravity.CENTER_VERTICAL);
        add.setMinHeight(a.dp(48));
        add.setClickable(true);
        add.setOnClickListener(v -> openTodos(saved, sIdx));
        list.addView(add, Ui.wide(a, 0));
        card.addView(list, Ui.wide(a, 0));

        head.setOnClickListener(v -> {
            boolean now = list.getVisibility() != View.VISIBLE;
            list.setVisibility(now ? View.VISIBLE : View.GONE);
            chev.animate().rotation(now ? 180f : 0f).setDuration(160).start();
            sp.edit().putBoolean("home_todo_open", now).apply();
        });
        todoBox.addView(card, Ui.wide(a, 12));
    }

    static int minuteOf(long ms) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(ms);
        return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE);
    }

    /** Redraws what a change of the day touches: the Now card, the next alarm and the library card. */
    private void afterChange() {
        a.previewChanged();
        refreshNow();
        refreshAlarmCard();
        refreshLibrary();
        refreshMonk();
        a.extras.refresh();
    }

    /**
     * What the quick card on the home screen asks for: "change_plan" opens the sheet of Change plan for the slot going on, "slot_todos" its
     * to-do list (the same as the buttons on the Now card, which has the same conditions).
     */
    void quick(String what) {
        try {
            final Routine m = a.routine();
            long now = System.currentTimeMillis();
            final Plan.DayPlan saved = Plan.resolve(m, Store.overrides(a, m), now, Store.zone());
            final Plan.DayPlan p = Store.livePlan(a, m, saved, now);
            if (p.cur < 0) return;
            final Routine.Block b = p.sc.slots.get(p.cur).block;
            final boolean onBreak = b.live == Routine.LIVE_BREAK;
            final boolean waiting = b.live == Routine.LIVE_WAIT;
            if ("slot_todos".equals(what)) {
                openTodos(saved, partIndex(saved, b, saved.tt));
                return;
            }
            final Routine.Block owner = ownerBlock(saved, b, saved.tt);
            if (onBreak || waiting || owner.src < 0 || owner.skipped || owner.kind == Routine.SLEEP) {
                a.toastText("The plan of this slot cannot be changed now");
                return;
            }
            final long partStart = partStartOf(saved, b, saved.tt);
            final boolean beganEarly = b.live == Routine.LIVE_EARLY || (b.partMs > 0L && p.slotStartMs(p.cur) < b.partMs);
            final boolean allowPrev = !beganEarly && b.live != Routine.LIVE_CARRIED && partBeforeRan(saved, p, b, saved.tt);
            askNewName(saved.day.toString(), owner.src, owner.title, 0L, partStart, allowPrev, false);
        } catch (RuntimeException e) {
            CrashLog.note(a, "quick card action", e);
        }
    }

    /** The to-do list of one slot of today's saved plan (index in the saved plan). */
    private void openTodos(Plan.DayPlan p, int index) {
        if (index < 0 || index >= p.sc.slots.size()) return;
        Routine.Block b = p.sc.slots.get(index).block;
        if (b.src < 0 || b.skipped) {
            a.toastText("This slot is skipped, so it has no to-do list");
            return;
        }
        List<Routine.Block> blocks = blocksOf(p);
        TodoDialog.showSlot(a, p, b, a.routine().goalsFor(p.day, blocks), TodoDialog.sectionsFor(a.routine().forDay(p.day), p.day, b, blocks), () -> {
            a.previewChanged();
            refreshNow();
        });
    }

    /** How long a break? Round buttons in steps of five minutes, or until the slot ends; never past the end of the slot. */
    private void askBreak(Plan.DayPlan p) {
        SlotSheets.takeBreak(a, p, this::afterChange);
    }

    // ------------------------------------------------------------------ alarms

    @Override
    void alarmsChanged() {
        refreshAlarmCard();
    }

    private void openAlarmSettings() {
        a.go(MainActivity.TAB_SETTINGS);
        ((SettingsPage) a.page(MainActivity.TAB_SETTINGS)).open(SettingsPage.ALARMS);
    }

    /** One card that says whether alarms will ring, what is next, and what is wrong if something is. */
    private void refreshAlarmCard() {
        if (alarmBox == null) return;
        alarmBox.removeAllViews();
        calmShown = false;
        final Routine r = a.routine();
        try {
            java.util.List<AlarmHealth.Item> items = AlarmHealth.check(a, r);
            String missing = AlarmHealth.missingNames(items);
            AlarmScheduler.Diag diag = AlarmScheduler.diag(a);

            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));

            boolean worked = Store.prefs(a).getBoolean(PREF_ALARMS_WORKED, false);
            if (r.alarmOn && missing.isEmpty() && diag.missedFor == 0 && !worked) {
                Store.prefs(a).edit().putBoolean(PREF_ALARMS_WORKED, true).apply();
                worked = true;
            }
            if (!worked && diag.missedFor == 0 && (!r.alarmOn || !missing.isEmpty())) {
                // Never working yet is a step still to take, not a fault: a calm card, and only this one until it is done.
                calmCard(!r.alarmOn ? "Switch on your day alarms" : "One more thing before alarms can ring",
                        !r.alarmOn ? "When a part of your day begins you hear an alarm and answer one quick question: carry on as planned, or change it. "
                                + "Nothing rings until you switch them on."
                                : "Alarms are on, but your phone needs your OK first: " + missing + ".",
                        !r.alarmOn ? "Switch on" : "Continue", !r.alarmOn ? v -> a.extras.enableAlarms() : v -> openAlarmSettings());
                calmShown = true;
                return;
            }
            if (!r.alarmOn) {
                card.setBackground(Ui.box(a, Ui.AMBER_SOFT, Ui.AMBER, 22));
                card.addView(Ui.eyebrow(a, "Alarms"));
                card.addView(Ui.label(a, "Alarms are off", 18, Ui.INK, true), Ui.wide(a, 4));
                card.addView(Ui.label(a, "Nothing will ring until you turn them on. When a slot starts you hear an alarm "
                        + "and answer: continue as planned, or change it.", 13, Ui.MUTED, false), Ui.wide(a, 4));
                card.addView(Ui.button(a, "Turn on alarms", true, v -> a.extras.enableAlarms()), Ui.wide(a, 12));
            } else if (!missing.isEmpty() || diag.missedFor > 0) {
                card.setBackground(Ui.box(a, Ui.AMBER_SOFT, Ui.AMBER, 22));
                card.addView(Ui.eyebrow(a, "Alarms"));
                card.addView(Ui.label(a, "Alarms need your attention", 18, Ui.INK, true), Ui.wide(a, 4));
                String why = !missing.isEmpty() ? "Allow: " + missing + "."
                        : diag.missedExit != 0 ? "Android closed the app and cleared the alarm set for " + a.extras.when(diag.missedFor) + ". It is set again now."
                        : "The alarm set for " + a.extras.when(diag.missedFor) + " never reached the app. The phone may be stopping it.";
                card.addView(Ui.label(a, why, 13, Ui.MUTED, false), Ui.wide(a, 4));
                card.addView(Ui.button(a, "Fix now", true, v -> openAlarmSettings()), Ui.wide(a, 12));
            } else if (Ui.modern) {
                // Fluid Horizon: when the alarms are fine there is nothing to say here. The next alarm and the test are under Settings, Alarms.
                addWallpaperCard();   // these two only show when a step is left
                addLockCard();
                addSkyCard();
                return;
            } else {
                card.setBackground(Ui.box(a, Ui.SURFACE, 0, 22));
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                Glyph g = new Glyph(a, Glyph.BELL, Ui.TEAL_DARK);
                g.setBackground(Ui.box(a, Ui.TONAL, 0, 14));
                g.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8));
                row.addView(g, new LinearLayout.LayoutParams(a.dp(42), a.dp(42)));
                LinearLayout words = new LinearLayout(a);
                words.setOrientation(LinearLayout.VERTICAL);
                words.setPadding(a.dp(12), 0, a.dp(8), 0);
                AlarmPlanner.Event e = a.extras.nextEvent();
                words.addView(Ui.eyebrow(a, "Next alarm"));
                words.addView(Ui.label(a, e == null ? "None planned" : a.extras.when(e.timeMs)
                        + "  \u00b7  " + (e.title.isEmpty() ? "Untitled" : e.title), 15, Ui.INK, true), Ui.wide(a, 2));
                if (e == null) {
                    words.addView(Ui.label(a, "Every slot has its alarm off.", 12, Ui.MUTED, false), Ui.wide(a, 1));
                }
                row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView test = Ui.label(a, "Test", 14, Ui.TEAL_DARK, true);
                test.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
                test.setBackground(Ui.pressable(a, Ui.TONAL, 0, 16, Ui.RIPPLE));
                test.setOnClickListener(v -> a.extras.testAlarm());
                test.setContentDescription("Ring a test alarm in 10 seconds");
                card.setOnClickListener(v -> openAlarmSettings());
                row.addView(test);
                card.addView(row);
                if (!AlarmHealth.batteryOk(a)) {
                    TextView tip = Ui.label(a, "Tip: allow background use so alarms are never late. Tap to open.", 12, Ui.MUTED, false);
                    tip.setOnClickListener(v -> openAlarmSettings());
                    card.addView(tip, Ui.wide(a, 8));
                }
            }
            alarmBox.addView(card, Ui.wide(a, 16));
        } catch (RuntimeException e) {
            CrashLog.note(a, "alarm card", e);
        }
        if (!calmShown) addWallpaperCard();   // one next step at a time while the first ones are still to do
        if (!calmShown) addLockCard();
        if (!calmShown) addSkyCard();
    }

    /** Set once the alarms were on with everything allowed: from then on a missing permission is a fault, not a step still to do. */
    private static final String PREF_ALARMS_WORKED = "alarms_worked_once";
    /** True while the alarm card is the calm "next step" one (see {@link #refreshAlarmCard}). */
    private boolean calmShown;

    /** A card for a step the person has not taken yet: quiet colours, one sentence, one button. Amber stays for things that broke. */
    private void calmCard(String title, String text, String button, View.OnClickListener go) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(20), a.dp(16), a.dp(20), a.dp(20));
        card.setBackground(Ui.box(a, Ui.TONAL, 0, Ui.cardRadius()));
        card.addView(Ui.eyebrow(a, "Next step"));
        card.addView(Ui.label(a, title, 18, Ui.INK, true), Ui.wide(a, 4));
        card.addView(Ui.label(a, text, 13, Ui.MUTED, false), Ui.wide(a, 4));
        card.addView(Ui.button(a, button, true, go), Ui.wide(a, 16));
        alarmBox.addView(card, Ui.wide(a, 12));
    }

    /**
     * The wallpaper is part of the launcher, so when it is not in place the dashboard says so at the top and has the way back. Android
     * removes a live wallpaper when the app is closed from App info; the home screen shows the day by itself meanwhile.
     */
    private void addWallpaperCard() {
        try {
            if (!Store.prefs(a).getBoolean(SetupActivity.PREF_SETUP_DONE, false)) return;
            int st = WallpaperSetup.status(a);
            if (!WallpaperWatch.needsAttention(st)) return;
            if (st == WallpaperWatch.NEVER) {
                calmCard("Put your day on the lock screen",
                        "It shows your day on the lock screen and in recent apps. Android asks you to confirm once.", "Set the wallpaper", v -> {
                            Store.prefs(a).edit().putLong("wallpaper_asked_at", System.currentTimeMillis()).apply();
                            WallpaperSetup.request(a, Permissions.REQ_WALL);
                        });
                return;
            }
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
            card.setBackground(Ui.box(a, Ui.AMBER_SOFT, Ui.AMBER, 22));
            card.addView(Ui.eyebrow(a, "Wallpaper"));
            card.addView(Ui.label(a, st == WallpaperWatch.LOST ? "Your day wallpaper is gone"
                    : st == WallpaperWatch.LOCK_ONLY ? "Only the lock screen has your day" : "Your day wallpaper is not set", 18, Ui.INK, true), Ui.wide(a, 4));
            card.addView(Ui.label(a, st == WallpaperWatch.LOST
                    ? "Android removes a live wallpaper when the app is closed from App info. The home screen still shows your day. "
                    + "Bring the wallpaper back for the lock screen and recent apps."
                    : "It shows your day on the lock screen and in recent apps. Android asks you to confirm once.", 13, Ui.MUTED, false), Ui.wide(a, 4));
            card.addView(Ui.button(a, "Bring it back", true, v -> {
                Store.prefs(a).edit().putLong("wallpaper_asked_at", System.currentTimeMillis()).apply();
                WallpaperSetup.request(a, Permissions.REQ_WALL);
            }), Ui.wide(a, 12));
            alarmBox.addView(card, Ui.wide(a, 16));
        } catch (RuntimeException e) {
            CrashLog.note(a, "wallpaper card", e);
        }
    }

    /**
     * Locks are part of the launcher too. While something is locked or paused and a permission Android keeps for itself is missing, the
     * lock holds only when an app is opened from the home screen; the dashboard says so, and has the way to fix it.
     */
    private void addLockCard() {
        try {
            if (!StrongMode.needsAttention(a)) return;
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
            card.setBackground(Ui.box(a, Ui.AMBER_SOFT, Ui.AMBER, 22));
            card.addView(Ui.eyebrow(a, "Locks"));
            card.addView(Ui.label(a, "Your locks hold only on the home screen", 18, Ui.INK, true), Ui.wide(a, 4));
            card.addView(Ui.label(a, "An app can still be opened from Recents or App info. Allow what Android asks for, and a lock "
                    + "holds wherever the app is opened from.", 13, Ui.MUTED, false), Ui.wide(a, 4));
            card.addView(Ui.button(a, "Hold them everywhere", true, v -> StrongMode.ask(a)), Ui.wide(a, 12));
            alarmBox.addView(card, Ui.wide(a, 16));
        } catch (RuntimeException e) {
            CrashLog.note(a, "lock card", e);
        }
    }

    /** The weather is offered once, when nothing else is waiting: it needs the approximate location, which is asked for only after a tap. */
    private void addSkyCard() {
        if (alarmBox.getChildCount() > 0 && Ui.modern) return;   // one next step at a time
        View card = skyOffer(a, this::refreshAlarmCard);
        if (card != null) alarmBox.addView(card, Ui.wide(a, 12));
    }

    /** The card that offers the weather, for both Home pages; null when there is nothing to offer. */
    static View skyOffer(MainActivity a, Runnable changed) {
        try {
            if (!SkyStore.offer(a)) return null;
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(a.dp(20), a.dp(16), a.dp(20), a.dp(12));
            card.setBackground(Ui.box(a, Ui.TONAL, 0, Ui.cardRadius()));
            card.addView(Ui.label(a, "See the weather on your wallpaper", 18, Ui.INK, true), Ui.wide(a, 0));
            card.addView(Ui.label(a, "It can show the clouds and the rain outside. For that, Dinacharya needs your approximate location, rounded to about 11 km.",
                    13, Ui.MUTED, false), Ui.wide(a, 4));
            card.addView(Ui.button(a, "Use my approximate location", true, v -> SkyStore.ask(a)), Ui.wide(a, 14));
            TextView no = Ui.label(a, "Not now", 15, Ui.TEAL_DARK, true);
            no.setGravity(android.view.Gravity.CENTER);
            no.setMinHeight(a.dp(48));
            no.setOnClickListener(v -> {
                SkyStore.notNow(a);
                changed.run();
            });
            card.addView(no, Ui.wide(a, 2));
            return card;
        } catch (RuntimeException e) {
            CrashLog.note(a, "sky offer", e);
            return null;
        }
    }

    // ------------------------------------------------------------------ library mode

    /** Library mode: on or off, for how long, and the way to turn it on or off. */
    private void refreshLibrary() {
        if (libraryBox == null) return;
        libraryBox.removeAllViews();
        try {
            final LibraryMode lib = Store.library(a);
            long now = System.currentTimeMillis();
            boolean on = lib.on(now, Store.zone());
            // the switch, with the length and the rest of its settings one tap on the row away
            Switch fsw = Ui.toggle(a, "", on, (sw, isOn) -> {
                if (isOn != lib.on(System.currentTimeMillis(), Store.zone())) LibraryDialog.set(a, isOn, this::afterChange);
            });
            fsw.setContentDescription(Lang.tr("Library mode"));
            fsw.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            String about = on ? lib.status(now, Store.zone(), a.routine().fmt24)
                    : Kit.sunrise() ? "Keeps every alarm silent" : Kit.clean() ? "Keeps every alarm silent, with vibration only"
                    : "Keeps every alarm silent, with vibration only, for the library, a class or an exam.";
            LinearLayout line = Kit.row(a, Kit.sunrise() ? null : Kit.badge(a, Glyph.BOOK, 1), "Library mode", about, fsw);
            if (Kit.sunrise()) line.setPadding(a.dp(20), a.dp(14), a.dp(20), a.dp(14));
            line.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
            line.setClickable(true);
            line.setOnClickListener(v -> a.startActivity(new Intent(a, LauncherSettingsActivity.class)
                    .putExtra(LauncherSettingsActivity.EXTRA_SECTION, LauncherSettingsActivity.SEC_FOCUS)
                    .putExtra(LauncherSettingsActivity.EXTRA_CARD, "quiet")));
            libraryBox.addView(line, Ui.wide(a, Kit.sunrise() ? 10 : 12));
            nextWithLibrary();
        } catch (RuntimeException e) {
            CrashLog.note(a, "library card", e);
        }
    }

    // ------------------------------------------------------------------ Monk mode

    /** The one place on Home that starts Monk mode by hand (see {@link MonkRow}); a slot that is held by Monk mode asks by itself ({@link ZenGate}). */
    private void refreshMonk() {
        MonkRow.fill(a, monkBox);
    }

    // ------------------------------------------------------------------ rate on Google Play

    /** The card that offers the way to rate the app on Google Play, when {@link RatePrompt} says it is time. It asks nothing else. */
    private void refreshRate() {
        if (rateBox == null) return;
        rateBox.removeAllViews();
        if (Ui.modern) return;   // Fluid Horizon: the Home tab keeps to the design's cards; "Rate Dinacharya" is a row of Settings
        try {
            if (!RateApp.due(a)) return;
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
            card.setBackground(Ui.box(a, Ui.SURFACE, 0, 22));
            card.addView(Ui.eyebrow(a, "Google Play"));
            card.addView(Ui.label(a, "Rate Dinacharya", 16, Ui.INK, true), Ui.wide(a, 2));
            card.addView(Ui.label(a, "A rating on Google Play helps other people find the app. It takes a few seconds.", 12, Ui.MUTED, false),
                    Ui.wide(a, 2));
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(Ui.button(a, "Rate on Google Play", true, v -> {
                RateApp.open(a);
                rateBox.removeAllViews();
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(a.dp(8));
            row.addView(Ui.button(a, "Not now", false, v -> {
                RateApp.later(a);
                rateBox.removeAllViews();
            }), lp);
            card.addView(row, Ui.wide(a, 10));
            rateBox.addView(card, Ui.wide(a, 12));
        } catch (RuntimeException e) {
            CrashLog.note(a, "rate card", e);
        }
    }

    // ------------------------------------------------------------------ circle

    /** The circles were read again in the background. */
    void circleRead() {
        if (built()) refreshCircle();
    }

    /** Once the person is in a circle: who is studying now, or their place in the first one, as it was last known. A tap opens it. */
    private void refreshCircle() {
        if (circleBox == null) return;
        circleBox.removeAllViews();
        List<CircleClient.Circle> mine = CircleStore.circles(a);
        if (mine.isEmpty()) return;
        CircleClient.Circle first = mine.get(0);
        if (CircleStore.fresh(a)) for (CircleClient.Circle x : mine) if (x.studying > first.studying) first = x;
        final CircleClient.Circle c = first;
        final boolean live = c.studying > 0 && CircleStore.fresh(a);
        LinearLayout list = Kit.column(a);
        LinearLayout row = Kit.row(a, Kit.badge(a, Glyph.PEOPLE, 2), live ? CircleClient.friends(c.studying) : CirclePage.status(c),
                c.name + " \u00B7 " + Lang.tr(live ? CirclePage.status(c) : CircleClient.members(c.members)), Kit.chevron(a));
        CircleKit.asTyped(((LinearLayout) row.getChildAt(1)).getChildAt(1));
        row.setOnClickListener(v -> a.startActivity(new android.content.Intent(a, CircleActivity.class).putExtra(CircleActivity.EXTRA_ID, c.id).putExtra(CircleActivity.EXTRA_LIVE, live)));
        list.addView(row, Ui.wide(a, 0));
        Kit.dressRows(list);
        circleBox.addView(list, Ui.wide(a, 12));
    }

    // ------------------------------------------------------------------ goals today

    private void refreshGoals() {
        goalsBox.removeAllViews();
        if (Ui.modern) return;   // Fluid Horizon: the goals are a card of the Insights tab, not of Home
        final Routine m = a.routine();
        if (m.goals.isEmpty()) return;
        final Context app = a.getApplicationContext();
        new Thread(() -> {
            DayReport today;
            try {
                today = DayCloser.today(app);
            } catch (RuntimeException e) {
                CrashLog.note(app, "goals today", e);
                return;
            }
            final List<TypeStats.Line> lines = TypeStats.of(today);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || goalsBox == null) return;
                goalsBox.removeAllViews();
                LinearLayout card = InsightsPage.goalsCard(a, lines, null, "Today's goals");
                card.setOnClickListener(v -> a.go(MainActivity.TAB_INSIGHTS));
                goalsBox.addView(card, Ui.wide(a, 16));
            });
        }, "home-goals").start();
    }

    // ------------------------------------------------------------------ crash note

    private void showCrashIfAny() {
        crashBox.removeAllViews();
        final String crash = CrashLog.lastCrash(a);
        if (crash == null) return;
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
        card.setBackground(Ui.box(a, Ui.AMBER_SOFT, Ui.AMBER, 18));
        card.addView(Ui.label(a, "Dinacharya Minimalist Launcher closed unexpectedly last time", 15, Ui.INK, true));
        card.addView(Ui.label(a, "Sorry about that. Tap Copy details and send them to the developer so it can be fixed.",
                13, Ui.MUTED, false), Ui.wide(a, 4));
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l.setMarginEnd(a.dp(5));
        row.addView(Ui.button(a, "Copy details", false, v -> copy(crash + "\n\n" + CrashLog.notes(a))), l);
        LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        r.setMarginStart(a.dp(5));
        row.addView(Ui.button(a, "Dismiss", false, v -> {
            CrashLog.clearCrash(a);
            crashBox.removeAllViews();
        }), r);
        card.addView(row, Ui.wide(a, 10));
        crashBox.addView(card, Ui.wide(a, 14));
    }

    private void copy(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Dinacharya problem report", text));
                a.toastText("Details copied");
            }
        } catch (RuntimeException e) {
            a.toastText("Could not copy");
        }
    }

}
