package app.dinacharya.wallpaper;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Reports side of Insights: the filter pills (Daily, Weekly Trends, Monthly, Custom Range), the week of saved days, the trend
 * chart, the audit of the apps that broke into task slots, the export, and where the person stands with Pro.
 *
 * Today's report and the habits stay free. What is Pro here is what was already Pro in the report screens: the saved days
 * ({@link DayPass#REPORT_DAYS}), the week and month views ({@link DayPass#REPORT_WEEK}) and the deeper analysis ({@link DayPass#ANALYSIS}).
 * Every Pro part shows what it holds and a padlock instead of other days' numbers; nothing in it is ever empty or throws without the
 * data. The access is asked again each time the tab is drawn, so it closes with the pass.
 */
final class ReportsTab {
    private final MainActivity a;
    private final LinearLayout root;
    private DayReport today;
    private List<DayReport> past = new ArrayList<>();
    private int mode = ReportsStats.DAILY;
    private LocalDate customFrom, customTo;

    ReportsTab(MainActivity a, LinearLayout root) {
        this.a = a;
        this.root = root;
        render();
    }

    /** Hands over the day so far and the saved days (newest first) once they are read, and draws again. */
    void update(DayReport today, List<DayReport> past) {
        this.today = today;
        this.past = past == null ? new ArrayList<>() : past;
        render();
    }

    private LocalDate now() {
        return LocalDate.now(Store.zone());
    }

    private void redraw() {
        a.runOnUiThread(this::render);
    }

    // ------------------------------------------------------------------ the page

    private void render() {
        try {
            root.removeAllViews();
            final boolean days = Pro.has(a, DayPass.REPORT_DAYS);
            final boolean week = Pro.has(a, DayPass.REPORT_WEEK);
            final boolean analysis = Pro.has(a, DayPass.ANALYSIS);
            if (!week && mode != ReportsStats.DAILY) mode = ReportsStats.DAILY;   // the pass ended while a Pro filter was on
            addPills(week);
            if (mode == ReportsStats.CUSTOM) addRange();
            addHero(days);
            ReportsStats.Trend t = ReportsStats.trend(mode, past, now(), customFrom, customTo);
            addAnalytics(t, week);
            addAudit(t, analysis);
            addExport(days);
            addStatus(days && week && analysis);
        } catch (RuntimeException e) {
            CrashLog.note(a, "reports tab", e);
        }
    }

    // ------------------------------------------------------------------ the pills

    private static final String[] PILLS = {"Daily", "Weekly Trends", "Monthly", "Custom Range"};

    private void addPills(boolean week) {
        HorizontalScrollView scroll = new HorizontalScrollView(a);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < PILLS.length; i++) {
            final int m = i;
            boolean locked = i != ReportsStats.DAILY && !week;
            boolean on = i == mode;
            TextView t = Ui.label(a, PILLS[i], 14, on ? Ui.ON_FILL : Ui.INK, on);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(a, 44));
            t.setMinimumHeight(Ui.dp(a, 44));
            t.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), 0);
            t.setBackground(on ? Ui.box(a, Ui.TEAL, 0, 22) : Ui.pressable(a, Ui.TONAL, 0, 22, Ui.RIPPLE));
            t.setSingleLine(true);
            if (locked) {
                Drawable crown = Glyph.drawable(a, Glyph.CROWN, Ui.AMBER, Ui.dp(a, 14));
                t.setCompoundDrawablesRelativeWithIntrinsicBounds(crown, null, null, null);
                t.setCompoundDrawablePadding(Ui.dp(a, 6));
            }
            t.setContentDescription(Lang.tr(PILLS[i]) + (locked ? ", Pro" : ""));
            t.setOnClickListener(v -> pick(m));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(a, 8));
            row.addView(t, lp);
        }
        scroll.addView(row);
        root.addView(scroll, Ui.wide(a, 14));
    }

    private void pick(int m) {
        if (m != ReportsStats.DAILY && !Pro.has(a, DayPass.REPORT_WEEK)) {
            ProPrompt.show(a, DayPass.REPORT_WEEK, "Weekly, monthly and custom trends", Ui.dialogTheme(), this::redraw);
            return;
        }
        mode = m;
        render();
        if (m == ReportsStats.CUSTOM && customFrom == null) pickRange();
    }

    private void addRange() {
        LocalDate to = customTo == null ? now() : customTo;
        LocalDate from = customFrom == null ? to.minusDays(6) : customFrom;
        Button b = Ui.button(a, dateText(from) + " – " + dateText(to) + "  ·  " + Lang.tr("Change"), false, v -> pickRange());
        root.addView(b, Ui.wide(a, 10));
    }

    private String dateText(LocalDate d) {
        return DateTimeFormatter.ofPattern("d MMM", Lang.locale()).format(d);
    }

    /** Two date pickers, the first day and then the last, within the days the phone keeps. */
    private void pickRange() {
        final LocalDate today = now();
        final LocalDate oldest = today.minusDays(ReportsStats.MAX_DAYS - 1);
        LocalDate f0 = customFrom == null ? today.minusDays(6) : customFrom;
        try {
            DatePickerDialog first = new DatePickerDialog(a, Ui.dialogTheme(), (view, y, m, d) -> {
                final LocalDate from = LocalDate.of(y, m + 1, d);
                LocalDate t0 = customTo == null || customTo.isBefore(from) ? today : customTo;
                try {
                    DatePickerDialog second = new DatePickerDialog(a, Ui.dialogTheme(), (v2, y2, m2, d2) -> {
                        LocalDate to = LocalDate.of(y2, m2 + 1, d2);
                        customFrom = from.isAfter(to) ? to : from;
                        customTo = from.isAfter(to) ? from : to;
                        render();
                    }, t0.getYear(), t0.getMonthValue() - 1, t0.getDayOfMonth());
                    second.setTitle(Lang.tr("Last day"));
                    limit(second, from, today);
                    second.show();
                } catch (RuntimeException e) {
                    CrashLog.note(a, "reports range", e);
                }
            }, f0.getYear(), f0.getMonthValue() - 1, f0.getDayOfMonth());
            first.setTitle(Lang.tr("First day"));
            limit(first, oldest, today);
            first.show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "reports range", e);
        }
    }

    private static void limit(DatePickerDialog d, LocalDate min, LocalDate max) {
        d.getDatePicker().setMinDate(min.atStartOfDay(Store.zone()).toInstant().toEpochMilli());
        d.getDatePicker().setMaxDate(max.atStartOfDay(Store.zone()).toInstant().toEpochMilli() + 86399000L);
    }

    // ------------------------------------------------------------------ the hero

    private void addHero(final boolean days) {
        LinearLayout card = Ui.section(a, root, "Reports", "Every day, saved");
        card.addView(a.note("When a day ends its report is saved on this phone: score, phone use by hour and app, time per type, "
                + "sleep and every slot."), Ui.wide(a, 4));
        ScoreRingStrip strip = new ScoreRingStrip(a);
        strip.set(ReportsStats.weekStrip(past, today, now()), days);
        card.addView(strip, Ui.wide(a, 10));
        if (!days) {
            card.addView(a.note("Today's report is free. The other days of the week are saved on this phone and open with Pro."), Ui.wide(a, 2));
        }
        card.addView(Ui.button(a, "Open Daily Archives", true, v -> {
            if (Pro.has(a, DayPass.REPORT_DAYS)) openReports(PerformanceActivity.TAB_DAYS);
            else ProPrompt.show(a, DayPass.REPORT_DAYS, "The saved days", Ui.dialogTheme(), this::redraw);
        }), Ui.wide(a, 12));
        card.addView(Ui.button(a, "Today's report", false, v -> openReports(PerformanceActivity.TAB_TODAY)), Ui.wide(a, 8));
    }

    private void openReports(int tab) {
        try {
            Intent i = new Intent(a, PerformanceActivity.class);
            i.putExtra(PerformanceActivity.EXTRA_TAB, tab);
            a.startActivity(i);
        } catch (RuntimeException e) {
            a.toastText("Could not open Insights");
        }
    }

    // ------------------------------------------------------------------ the trend

    private void addAnalytics(ReportsStats.Trend t, final boolean week) {
        LinearLayout card = proCard("Weekly & Monthly Analytics", week,
                "How much of the plan you kept and how focused your task slots were, "
                        + "for the days, weeks or months you pick above.");
        LinearLayout legend = new LinearLayout(a);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        legend.addView(legendItem(TrendBars.keptColor(), "Plan kept"));
        LinearLayout.LayoutParams lp = Ui.wrap(a, 0);
        lp.setMarginStart(Ui.dp(a, 16));
        legend.addView(legendItem(TrendBars.focusColor(), "Focus"), lp);
        card.addView(legend, Ui.wide(a, 12));
        TrendBars bars = new TrendBars(a);
        if (week) {
            bars.set(t.buckets, labels(t));
        } else {
            List<String> names = new ArrayList<>();
            LocalDate d = now().minusDays(7);
            for (int i = 0; i < 7; i++) names.add(d.plusDays(i).getDayOfWeek().getDisplayName(TextStyle.SHORT, Lang.locale()));
            bars.setExample(names);
        }
        card.addView(bars, Ui.wide(a, 6));
        if (!week) {
            card.addView(a.note("Example. With Pro your own days, weeks and months appear here."), Ui.wide(a, 4));
            card.addView(lockButton("View Trends", v -> ProPrompt.show(a, DayPass.REPORT_WEEK, "Weekly, monthly and custom trends",
                    Ui.dialogTheme(), this::redraw)), Ui.wide(a, 12));
            return;
        }
        card.addView(a.note(period(t)), Ui.wide(a, 2));
        if (t.days == 0) {
            card.addView(a.note("No saved days in this period yet. A report is saved each time a day ends."), Ui.wide(a, 4));
        } else {
            card.addView(a.note(summary(t)), Ui.wide(a, 4));
            if (t.focusDelta != ReportsStats.NO_DELTA) card.addView(deltaLine(t), Ui.wide(a, 4));
        }
        card.addView(Ui.button(a, "View Trends", false, v -> openReports(PerformanceActivity.TAB_WEEK)), Ui.wide(a, 12));
    }

    private String period(ReportsStats.Trend t) {
        if (t.mode == ReportsStats.DAILY) return Lang.tr("The 7 days before today");
        return dateText(t.from) + " – " + dateText(t.to);
    }

    private String summary(ReportsStats.Trend t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.days).append(t.days == 1 ? " day" : " days");
        if (t.planKept >= 0) sb.append("  ·  ").append(Lang.tr("Plan kept")).append(' ').append(t.planKept).append('%');
        if (t.focus >= 0) sb.append("  ·  ").append(Lang.tr("Focus")).append(' ').append(t.focus).append('%');
        if (t.sleep >= 0) sb.append("  ·  ").append(Lang.tr("Sleep")).append(' ').append(t.sleep).append('%');
        return sb.toString();
    }

    private TextView deltaLine(ReportsStats.Trend t) {
        int d = t.focusDelta;
        String against = t.mode == ReportsStats.WEEKLY ? "last week" : t.mode == ReportsStats.MONTHLY ? "last month" : "the days before";
        String text = d == 0 ? "Focus is the same as " + against
                : "Focus " + (d > 0 ? "+" : "-") + Math.abs(d) + (Math.abs(d) == 1 ? " point" : " points") + " against " + against;
        TextView v = Ui.label(a, text, 14, d > 0 ? Ui.TEAL_DARK : d < 0 ? Ui.RED : Ui.MUTED, true);
        return v;
    }

    private List<String> labels(ReportsStats.Trend t) {
        List<String> out = new ArrayList<>();
        Locale l = Lang.locale();
        for (ReportsStats.Bucket b : t.buckets) {
            String s;
            if (t.mode == ReportsStats.MONTHLY) {
                s = b.from.getMonth().getDisplayName(TextStyle.SHORT, l);
            } else if (b.from.equals(b.to)) {
                s = t.mode == ReportsStats.DAILY ? b.from.getDayOfWeek().getDisplayName(TextStyle.SHORT, l) : String.valueOf(b.from.getDayOfMonth());
                if (s.length() > 3) s = s.substring(0, 3);
            } else {
                s = dateText(b.from);
            }
            out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------ the audit

    private void addAudit(ReportsStats.Trend t, final boolean analysis) {
        LinearLayout card = proCard("Deep App-Level Audits", analysis,
                "Which apps broke into your task slots, and how much of that time stayed on the task.");
        if (!analysis) {
            card.addView(meterRow("Focus", -1, Ui.TEAL, 0.8f, true), Ui.wide(a, 12));
            card.addView(meterRow("Distractions", -1, Ui.RED, 0.2f, true), Ui.wide(a, 10));
            card.addView(a.note("Example. With Pro this is worked out from your own task slots."), Ui.wide(a, 6));
            card.addView(lockButton("Analyze Distractions", v -> ProPrompt.show(a, DayPass.ANALYSIS, "The app audit",
                    Ui.dialogTheme(), this::redraw)), Ui.wide(a, 12));
            return;
        }
        List<DayReport> all = past;
        ReportsStats.Audit au = ReportsStats.audit(all, t.from, t.to);
        card.addView(a.note(period(t)), Ui.wide(a, 8));
        if (au.focusPct < 0) {
            card.addView(a.note("No task slot with phone use measured in this period yet."), Ui.wide(a, 6));
        } else {
            card.addView(meterRow("Focus", au.focusPct, Ui.TEAL, au.focusPct / 100f, false), Ui.wide(a, 10));
            card.addView(meterRow("Distractions", au.distractionPct, Ui.RED, au.distractionPct / 100f, false), Ui.wide(a, 10));
            card.addView(a.note("Task slots over " + au.days + (au.days == 1 ? " day" : " days") + ", " + minutes(au.workedMin) + " worked."),
                    Ui.wide(a, 6));
            if (!au.apps.isEmpty()) {
                card.addView(Ui.label(a, "Apps that broke into task slots", 14, Ui.INK, true), Ui.wide(a, 14));
                for (Object[] app : au.apps) {
                    LinearLayout row = new LinearLayout(a);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    TextView name = Ui.label(a, String.valueOf(app[0]), 14, Ui.INK, false);
                    name.setSingleLine(true);
                    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(Ui.label(a, minutes((Integer) app[1]), 14, Ui.MUTED, false));
                    card.addView(row, Ui.wide(a, 6));
                }
            }
        }
        if (au.beforeBedMin >= 0) {
            card.addView(a.note("Phone use in the hour before bed: " + minutes(au.beforeBedMin) + " on average."), Ui.wide(a, 10));
        }
        card.addView(Ui.button(a, "Analyze Distractions", false, v -> openReports(PerformanceActivity.TAB_TODAY)), Ui.wide(a, 12));
    }

    private static String minutes(int min) {
        if (min < 60) return min + " min";
        int m = min % 60;
        return (min / 60) + " h" + (m == 0 ? "" : " " + m + " min");
    }

    /** A label and its percentage, with the meter under them. {@code pct} below 0 leaves the number out (an example). */
    private LinearLayout meterRow(String name, int pct, int color, float frac, boolean example) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.addView(Ui.label(a, name, 14, Ui.INK, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (pct >= 0) head.addView(Ui.label(a, pct + "%", 14, color, true));
        col.addView(head);
        MeterBar bar = new MeterBar(a, frac, color);
        bar.set(frac, color, example);
        col.addView(bar, Ui.wide(a, 6));
        col.setContentDescription(pct >= 0 ? Lang.tr(name) + " " + pct + "%" : Lang.tr(name) + ", " + Lang.tr("example"));
        return col;
    }

    // ------------------------------------------------------------------ the export

    private void addExport(final boolean days) {
        LinearLayout card = proCard("Export Custom Reports", days,
                "Save today's report as a PDF, or every saved day as a CSV table that opens in a spreadsheet.");
        card.addView(Ui.button(a, "Export PDF / CSV", false, v -> chooseExport()), Ui.wide(a, 12));
    }

    private void chooseExport() {
        final boolean days = Pro.has(a, DayPass.REPORT_DAYS);
        final String[] items = {Lang.tr("Today's report (PDF)"), Lang.tr("Saved days (CSV)") + (days ? "" : "  ·  Pro")};
        try {
            new DBuilder(a, Ui.dialogTheme()).setTitle("Export").setItems(items, (d, which) -> {
                if (which == 0) {
                    if (today == null) a.toastText("Today's report is still loading");
                    else PdfActions.share(a, today);
                } else if (!Pro.has(a, DayPass.REPORT_DAYS)) {
                    ProPrompt.show(a, DayPass.REPORT_DAYS, "Exporting the saved days", Ui.dialogTheme(), this::redraw);
                } else {
                    CsvActions.share(a, past);
                }
            }).setNegativeButton("Not now", null).show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "reports export", e);
        }
    }

    // ------------------------------------------------------------------ where the person stands

    private void addStatus(boolean allOpen) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.box(a, Ui.AMBER_SOFT, 0, Ui.cardRadius()));
        card.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 16));
        boolean owned = Pro.get(a).owned();
        if (allOpen) {
            String running = owned ? "" : ProPrompt.runningLine(a);
            card.addView(Ui.label(a, owned ? "Pro Reports are on" : "Pro Reports are open", 16, Ui.INK, true));
            card.addView(a.note(running.isEmpty() ? "Saved days, trends, the app audit and CSV export are open." : running), Ui.wide(a, 4));
        } else {
            card.addView(Ui.label(a, "You are exploring Pro Reports", 16, Ui.INK, true));
            card.addView(a.note("Pro opens the saved days, weekly and monthly trends, the app audit and CSV export. Today's report stays free."),
                    Ui.wide(a, 4));
            card.addView(Ui.button(a, "See Pro", true, v -> ProPrompt.open(a)), Ui.wide(a, 12));
            ProPrompt.addOffer(a, card, 8, this::redraw);
        }
        root.addView(card, Ui.wide(a, 16));
    }

    // ------------------------------------------------------------------ pieces

    /** A card for one Pro part: its small "Pro feature" label (with a padlock while it is shut), its title and what it holds. */
    private LinearLayout proCard(String title, boolean open, String what) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.box(a, Ui.SURFACE, (Ui.AMBER & 0x00FFFFFF) | 0x66000000, Ui.cardRadius()));
        card.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 18));
        TextView tag = Ui.label(a, "PRO FEATURE", 11, Ui.AMBER, true);
        tag.setLetterSpacing(0.1f);
        if (!open) {
            tag.setCompoundDrawablesRelativeWithIntrinsicBounds(Glyph.drawable(a, Glyph.LOCK, Ui.AMBER, Ui.dp(a, 12)), null, null, null);
            tag.setCompoundDrawablePadding(Ui.dp(a, 6));
        }
        card.addView(tag);
        card.addView(Ui.label(a, title, 18, Ui.INK, true), Ui.wide(a, 4));
        card.addView(a.note(what), Ui.wide(a, 4));
        root.addView(card, Ui.wide(a, 16));
        return card;
    }

    private TextView legendItem(int color, String text) {
        TextView t = Ui.label(a, text, 13, Ui.MUTED, false);
        android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable();
        dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dot.setColor(color);
        dot.setSize(Ui.dp(a, 10), Ui.dp(a, 10));
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
        t.setCompoundDrawablePadding(Ui.dp(a, 6));
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    /** A button with a padlock before its words: it opens the Pro offer. */
    private Button lockButton(String text, View.OnClickListener click) {
        Button b = Ui.button(a, text, false, click);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(Glyph.drawable(a, Glyph.LOCK, Ui.INK, Ui.dp(a, 16)), null, null, null);
        b.setCompoundDrawablePadding(Ui.dp(a, 8));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        return b;
    }
}
