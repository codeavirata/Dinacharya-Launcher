package app.dinacharya.wallpaper;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The Reports side of Insights: the saved days and nothing else. The week as seven small score rings, today's report (free, with its
 * PDF), then every saved day, newest first, each opening its own report. The charts are on the Analytics tab ({@link AnalyticsTab}).
 *
 * Today's report stays free. The saved days ({@link DayPass#REPORT_DAYS}) and their CSV export are Pro, as before: while they are shut the
 * rows show a padlock in place of the score, and a tap opens the usual offer (Pro, or three videos for a day). The access is asked again
 * each time the tab is drawn, so it closes with the pass.
 */
final class ReportsTab {
    /** The saved days shown before "Show all saved days". */
    private static final int SHOWN = 14;

    private final MainActivity a;
    private final LinearLayout root;
    private DayReport today;
    private List<DayReport> past = new ArrayList<>();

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

    private void redraw() {
        a.runOnUiThread(this::render);
    }

    private void render() {
        try {
            root.removeAllViews();
            boolean days = Pro.has(a, DayPass.REPORT_DAYS);
            addWeek(days);
            addToday();
            addSaved(days);
            addExport(days);
            addNote(days);
        } catch (RuntimeException e) {
            CrashLog.note(a, "reports tab", e);
        }
    }

    // ------------------------------------------------------------------ the week

    private void addWeek(boolean days) {
        LinearLayout card = Ui.section(a, root, "This week", "");
        ScoreRingStrip strip = new ScoreRingStrip(a);
        strip.set(ReportsStats.weekStrip(past, today, LocalDate.now(Store.zone())), days);
        card.addView(strip, Ui.wide(a, 4));
    }

    // ------------------------------------------------------------------ today

    private void addToday() {
        LinearLayout row = row();
        int score = today == null ? -1 : today.score;
        row.addView(ring(score), ringParams());
        LinearLayout text = new LinearLayout(a);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(Ui.label(a, "Today so far", 16, Ui.INK, true));
        String sub = today == null ? "Reading your day…" : today.phoneKnown ? "Phone use " + hm(today.phoneMs) : "Phone use not measured";
        text.addView(Ui.label(a, sub, 13, Ui.MUTED, false), Ui.wide(a, 2));
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pdf = Ui.label(a, "PDF", 14, Ui.TEAL_DARK, true);
        pdf.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10));
        pdf.setOnClickListener(v -> {
            if (today == null) a.toastText("Today's report is still loading");
            else PdfActions.share(a, today);
        });
        row.addView(pdf);
        row.setOnClickListener(v -> open(PerformanceActivity.TAB_TODAY, null));
        root.addView(row, Ui.wide(a, 12));
    }

    // ------------------------------------------------------------------ the saved days

    private void addSaved(boolean days) {
        TextView head = Ui.eyebrow(a, "Saved days");
        head.setPadding(Ui.dp(a, 4), 0, 0, 0);
        root.addView(head, Ui.wide(a, 20));
        if (past.isEmpty()) {
            root.addView(a.note("No saved days yet. A report is saved on this phone each time a schedule day ends."), Ui.wide(a, 8));
            return;
        }
        int shown = Math.min(past.size(), days ? SHOWN : 7);
        for (int i = 0; i < shown; i++) {
            final DayReport r = past.get(i);
            LinearLayout row = row();
            if (days) {
                row.addView(ring(r.score), ringParams());
            } else {   // the date is shown; the figures are Pro
                LinearLayout box = new LinearLayout(a);
                box.setGravity(Gravity.CENTER);
                box.addView(new Glyph(a, Glyph.LOCK, Ui.MUTED), new LinearLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18)));
                row.addView(box, ringParams());
            }
            LinearLayout text = new LinearLayout(a);
            text.setOrientation(LinearLayout.VERTICAL);
            text.addView(Ui.label(a, dayName(r.day), 16, Ui.INK, true));
            if (days) text.addView(Ui.label(a, r.phoneKnown ? "Phone use " + hm(r.phoneMs) : "Phone use not measured", 13, Ui.MUTED, false), Ui.wide(a, 2));
            row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.label(a, "›", 20, Ui.MUTED, false));
            row.setOnClickListener(v -> {
                if (Pro.has(a, DayPass.REPORT_DAYS)) open(-1, r.day);
                else ProPrompt.show(a, DayPass.REPORT_DAYS, "The saved days", Ui.dialogTheme(), this::redraw);
            });
            root.addView(row, Ui.wide(a, 8));
        }
        if (days && past.size() > shown) {
            root.addView(Ui.button(a, "Show all saved days", false, v -> open(PerformanceActivity.TAB_DAYS, null)), Ui.wide(a, 10));
        }
    }

    // ------------------------------------------------------------------ export and the Pro line

    private void addExport(boolean days) {
        root.addView(Ui.button(a, days ? "Export saved days (CSV)" : "Export saved days (CSV)  ·  Pro", false, v -> {
            if (!Pro.has(a, DayPass.REPORT_DAYS)) {
                ProPrompt.show(a, DayPass.REPORT_DAYS, "Exporting the saved days", Ui.dialogTheme(), this::redraw);
            } else {
                CsvActions.share(a, past);
            }
        }), Ui.wide(a, 16));
    }

    private void addNote(boolean days) {
        if (days) {
            String running = Pro.get(a).owned() ? "" : ProPrompt.runningLine(a);
            if (!running.isEmpty()) root.addView(a.note(running), Ui.wide(a, 10));
            return;
        }
        root.addView(a.note("Today's report is free. The saved days and their export are part of Pro."), Ui.wide(a, 10));
        LinearLayout holder = new LinearLayout(a);
        holder.setOrientation(LinearLayout.VERTICAL);
        ProPrompt.addOffer(a, DayPass.bit(DayPass.REPORT_DAYS), holder, 6, this::redraw);
        root.addView(holder, Ui.wide(a, 0));
    }

    // ------------------------------------------------------------------ pieces

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Ui.cardRadius(), Ui.RIPPLE));
        row.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        return row;
    }

    private View ring(int score) {
        if (score < 0) return new GoalRing(a, 42, 0f, Ui.MUTED, "–", false);
        return new GoalRing(a, 42, score / 100f, ScoreRingStrip.scoreColor(score), String.valueOf(score), false);
    }

    private LinearLayout.LayoutParams ringParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(a, 42), Ui.dp(a, 42));
        p.setMarginEnd(Ui.dp(a, 12));
        return p;
    }

    private void open(int tab, String day) {
        try {
            Intent i;
            if (day != null) {
                i = new Intent(a, ReportActivity.class);
                i.putExtra(ReportActivity.EXTRA_DAY, day);
            } else {
                i = new Intent(a, PerformanceActivity.class);
                i.putExtra(PerformanceActivity.EXTRA_TAB, tab);
            }
            a.startActivity(i);
        } catch (RuntimeException e) {
            a.toastText("Could not open Insights");
        }
    }

    private static String dayName(String iso) {
        LocalDate d = ReportsStats.parse(iso);
        return d == null ? iso : DateTimeFormatter.ofPattern("EEE d MMM", Lang.locale()).format(d);
    }

    private static String hm(long ms) {
        long m = Math.round(ms / 60000.0);
        return m < 60 ? m + " min" : (m / 60) + " h" + (m % 60 == 0 ? "" : " " + (m % 60) + " min");
    }
}
