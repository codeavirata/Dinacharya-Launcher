package app.dinacharya.wallpaper;

import java.time.*;
import java.util.*;

/** The numbers behind the Reports tab of Insights: the week of scores, the trends, the app audit and the CSV. */
public class ReportsStatsTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static final ZoneId Z = ZoneId.of("Asia/Kolkata");
    static final LocalDate NOW = LocalDate.of(2026, 12, 10);   // a Thursday

    static DayReport day(LocalDate d, int kept, int focus, int sleep, int score) {
        DayReport r = new DayReport();
        r.day = d.toString();
        r.planKept = kept;
        r.focus = focus;
        r.sleep = sleep;
        r.score = score;
        r.phoneKnown = true;
        return r;
    }

    static DayReport.Row task(long activeMin, long phoneMin, long partMin, int status, String... apps) {
        DayReport.Row row = new DayReport.Row();
        row.kind = Routine.TASK;
        row.status = status;
        row.activeMs = activeMin * 60000;
        row.phoneMs = phoneMin * 60000;
        row.partMs = partMin * 60000;
        for (int i = 0; i < apps.length; i += 2) row.apps.add(new DayReport.App(apps[i], Long.parseLong(apps[i + 1]) * 60000));
        return row;
    }

    public static void main(String[] args) {
        // ---- the week strip: Monday 7 to Sunday 13
        List<DayReport> saved = new ArrayList<>();   // newest first
        saved.add(day(NOW.minusDays(1), 80, 70, 90, 84));
        saved.add(day(NOW.minusDays(2), 90, 80, 85, 89));
        saved.add(day(NOW.minusDays(3), 70, 60, 80, 70));
        DayReport today = day(NOW, 50, 40, -1, 55);
        List<ReportsStats.Cell> strip = ReportsStats.weekStrip(saved, today, NOW);
        ok("the strip has seven days, Monday first", strip.size() == 7 && strip.get(0).date.equals(LocalDate.of(2026, 12, 7))
                && strip.get(0).date.getDayOfWeek() == DayOfWeek.MONDAY);
        ok("Wednesday is the 9th with the score of the day before today", strip.get(2).date.equals(NOW.minusDays(1)) && strip.get(2).score == 84);
        ok("Tuesday has the score 89", strip.get(1).score == 89 && strip.get(1).has);
        ok("Monday has the score 70", strip.get(0).score == 70);
        ok("today is marked and gets the report so far", strip.get(3).today && strip.get(3).score == 55 && strip.get(3).has);
        ok("the days to come are marked and empty", strip.get(4).future && !strip.get(4).has && strip.get(4).score == -1 && strip.get(6).future);
        List<ReportsStats.Cell> bare = ReportsStats.weekStrip(null, null, NOW);
        ok("no reports at all: seven empty days, no crash", bare.size() == 7 && !bare.get(0).has && !bare.get(3).has);
        ok("Sunday: the week still starts on the Monday before",
                ReportsStats.weekStrip(saved, null, LocalDate.of(2026, 12, 13)).get(0).date.equals(LocalDate.of(2026, 12, 7)));

        // ---- trends
        ReportsStats.Trend daily = ReportsStats.trend(ReportsStats.DAILY, saved, NOW, null, null);
        ok("daily: the seven days before today, in order", daily.buckets.size() == 7 && daily.from.equals(NOW.minusDays(7)) && daily.to.equals(NOW.minusDays(1)));
        ok("daily: days with a report are counted", daily.days == 3);
        ok("daily: averages (plan 80, focus 70, sleep 85, score 81)",
                daily.planKept == 80 && daily.focus == 70 && daily.sleep == 85 && daily.score == 81);
        ok("daily: the newest bar is yesterday", daily.buckets.get(6).from.equals(NOW.minusDays(1)) && daily.buckets.get(6).planKept == 80);
        ok("daily: a day with no report has no figures", daily.buckets.get(0).days == 0 && daily.buckets.get(0).planKept == -1);
        ok("daily: nothing before them, so no change is claimed", daily.focusDelta == ReportsStats.NO_DELTA);

        List<DayReport> two = new ArrayList<>(saved);
        for (int i = 4; i <= 10; i++) two.add(day(NOW.minusDays(i), 60, 50, 70, 60));
        ReportsStats.Trend d2 = ReportsStats.trend(ReportsStats.DAILY, two, NOW, null, null);
        ok("daily: the period against the seven days before it", d2.focusDelta == d2.focus - 50 && d2.focus > 50);

        ReportsStats.Trend weekly = ReportsStats.trend(ReportsStats.WEEKLY, saved, NOW, null, null);
        ok("weekly: eight weeks, the last holds this week so far", weekly.buckets.size() == 8
                && weekly.buckets.get(7).from.equals(LocalDate.of(2026, 12, 7)) && weekly.buckets.get(7).to.equals(NOW));
        ok("weekly: this week holds the three days saved since Monday", weekly.buckets.get(7).days == 3 && weekly.buckets.get(7).planKept == 80);
        ok("weekly: last week has no saved day, so no change is claimed", weekly.buckets.get(6).days == 0 && weekly.focusDelta == ReportsStats.NO_DELTA);
        ReportsStats.Trend w2 = ReportsStats.trend(ReportsStats.WEEKLY, two, NOW, null, null);
        ok("weekly: last week is Monday 30 November to Sunday 6 December", w2.buckets.get(6).from.equals(LocalDate.of(2026, 11, 30))
                && w2.buckets.get(6).to.equals(LocalDate.of(2026, 12, 6)) && w2.buckets.get(6).days == 7 && w2.buckets.get(6).focus == 50);
        ok("weekly: focus this week (70) against last week (50), in points", w2.focusDelta == 20);
        ReportsStats.Trend monthly = ReportsStats.trend(ReportsStats.MONTHLY, saved, NOW, null, null);
        ok("monthly: three calendar months, the last is December so far", monthly.buckets.size() == 3
                && monthly.buckets.get(2).from.equals(LocalDate.of(2026, 12, 1)) && monthly.buckets.get(2).to.equals(NOW)
                && monthly.buckets.get(0).from.equals(LocalDate.of(2026, 10, 1)));
        ok("monthly: the change needs a month before with days", monthly.focusDelta == ReportsStats.NO_DELTA);
        ok("monthly: the days of December", monthly.buckets.get(2).days == 3);

        ReportsStats.Trend empty = ReportsStats.trend(ReportsStats.WEEKLY, new ArrayList<>(), NOW, null, null);
        ok("no saved days: nothing measured and nothing thrown", empty.days == 0 && empty.focus == -1 && empty.focusDelta == ReportsStats.NO_DELTA);
        ok("a null list is the same as none", ReportsStats.trend(ReportsStats.DAILY, null, NOW, null, null).days == 0);

        ReportsStats.Trend c1 = ReportsStats.trend(ReportsStats.CUSTOM, saved, NOW, NOW.minusDays(3), NOW);
        ok("custom, four days: one bar a day", c1.buckets.size() == 4 && c1.days == 3);
        ReportsStats.Trend c2 = ReportsStats.trend(ReportsStats.CUSTOM, saved, NOW, NOW, NOW.minusDays(20));
        ok("custom: the dates are put right when given the wrong way round", c2.from.equals(NOW.minusDays(20)) && c2.to.equals(NOW));
        ok("custom, a longer range: weeks, the last one ends on the last day", c2.buckets.size() == 3 && c2.buckets.get(2).to.equals(NOW));
        ReportsStats.Trend c3 = ReportsStats.trend(ReportsStats.CUSTOM, saved, NOW, NOW.minusDays(400), NOW);
        ok("custom: no more than the days the phone keeps", c3.to.toEpochDay() - c3.from.toEpochDay() + 1 == ReportsStats.MAX_DAYS);
        ok("custom with nothing picked: the last seven days", ReportsStats.trend(ReportsStats.CUSTOM, saved, NOW, null, null).buckets.size() == 7);

        // ---- the audit
        List<DayReport> au = new ArrayList<>();
        DayReport a1 = day(NOW.minusDays(1), 80, 70, 90, 84);
        a1.rows.add(task(100, 40, 10, DayReport.KEPT, "Instagram", "20", "YouTube", "10"));   // 30 off the task of 100
        a1.rows.add(task(100, 10, 10, DayReport.KEPT));                                       // 0 off
        a1.rows.add(task(50, 5, 0, DayReport.SKIPPED, "Chrome", "99"));                       // skipped: left out
        DayReport.Row rest = task(30, 30, 0, DayReport.KEPT, "Instagram", "30");
        rest.kind = Routine.REST;                                                             // a rest: left out
        a1.rows.add(rest);
        a1.beforeBedMs = 12 * 60000L;
        au.add(a1);
        DayReport a2 = day(NOW.minusDays(2), 80, 70, 90, 84);
        a2.rows.add(task(100, 30, 0, DayReport.CHANGED, "Instagram", "30"));                  // 30 off
        a2.beforeBedMs = 6 * 60000L;
        au.add(a2);
        DayReport a3 = day(NOW.minusDays(3), 80, 70, 90, 84);
        a3.phoneKnown = false;                                                                // not measured: left out
        a3.rows.add(task(100, 90, 0, DayReport.KEPT, "TikTok", "90"));
        au.add(a3);
        ReportsStats.Audit audit = ReportsStats.audit(au, NOW.minusDays(7), NOW);
        ok("audit: two days with measured task slots", audit.days == 2);
        ok("audit: 300 minutes worked", audit.workedMin == 300);
        ok("audit: 60 of the 300 minutes were other apps (20% distractions, 80% focus)", audit.distractionPct == 20 && audit.focusPct == 80);
        ok("audit: Instagram first with 50 minutes, YouTube second", audit.apps.size() == 2 && audit.apps.get(0)[0].equals("Instagram")
                && (Integer) audit.apps.get(0)[1] == 50 && audit.apps.get(1)[0].equals("YouTube"));
        ok("audit: the hour before bed, on average", audit.beforeBedMin == 9);
        ReportsStats.Audit narrow = ReportsStats.audit(au, NOW.minusDays(1), NOW);
        ok("audit: a shorter range leaves the older day out", narrow.days == 1 && narrow.workedMin == 200 && narrow.focusPct == 85);
        ReportsStats.Audit none = ReportsStats.audit(new ArrayList<>(), null, null);
        ok("audit: nothing measured is -1, not a crash", none.focusPct == -1 && none.distractionPct == -1 && none.apps.isEmpty() && none.beforeBedMin == -1);
        ok("audit: null list", ReportsStats.audit(null, null, null).days == 0);
        DayReport many = day(NOW.minusDays(1), 1, 1, 1, 1);
        many.rows.add(task(100, 40, 0, DayReport.KEPT, "A", "5", "B", "6", "C", "7", "D", "8", "E", "9"));
        ok("audit: the top three apps only, longest first", ReportsStats.audit(Arrays.asList(many), null, null).apps.size() == 3
                && ReportsStats.audit(Arrays.asList(many), null, null).apps.get(0)[0].equals("E"));

        // ---- the CSV
        DayReport c = day(NOW.minusDays(1), 80, 70, -1, 84);
        c.phoneMs = 125 * 60000L;
        c.rows.add(task(60, 0, 0, DayReport.KEPT));
        c.rows.add(task(60, 0, 0, DayReport.SKIPPED));
        DayReport.Row sl = task(480, 0, 0, DayReport.KEPT);
        sl.kind = Routine.SLEEP;
        c.rows.add(sl);
        c.pausedMost = "=HYPERLINK(\"http://x\")";
        c.partial = false;
        DayReport older = day(NOW.minusDays(2), 60, 50, 70, 60);
        older.pausedMost = "Mail, work";
        String csv = ReportsStats.csv(Arrays.asList(c, older), Z);
        String[] lines = csv.split("\r\n");
        ok("csv: a header and a line for each day", lines.length == 3 && lines[0].startsWith("Date,Score,Plan kept,Focus,Sleep,Phone use (min)"));
        ok("csv: oldest day first", lines[1].startsWith(NOW.minusDays(2).toString() + ",") && lines[2].startsWith(NOW.minusDays(1).toString() + ","));
        ok("csv: unknown figures are empty, not -1", lines[2].contains(",84,80,70,,125,") && !lines[2].contains(",-1"));
        ok("csv: slot counts leave the sleep out (1 kept, 0 changed, 1 skipped)", lines[2].contains(",125,1,0,1,0,"));
        ok("csv: a name that begins like a formula is made plain text",
                lines[2].contains("\"'=HYPERLINK(\"\"http://x\"\")\"") || lines[2].contains("'=HYPERLINK"));
        ok("csv: a comma in a name is quoted", lines[1].contains("\"Mail, work\""));
        ok("csv: every line has as many fields as the header", fieldCount(lines[0]) == ReportsStats.CSV_HEADER.length
                && fieldCount(lines[1]) == ReportsStats.CSV_HEADER.length && fieldCount(lines[2]) == ReportsStats.CSV_HEADER.length);
        ok("csv: no days is just the header", ReportsStats.csv(new ArrayList<>(), Z).split("\r\n").length == 1 && ReportsStats.csv(null, Z).startsWith("Date,"));
        ok("csv cell: plain text stays as it is", ReportsStats.cell("Study").equals("Study") && ReportsStats.cell(null).equals(""));
        ok("csv cell: a quote is doubled", ReportsStats.cell("a\"b").equals("\"a\"\"b\""));
        ok("csv cell: + - @ and = are all made plain text", ReportsStats.cell("+1").startsWith("'") && ReportsStats.cell("-1").startsWith("'")
                && ReportsStats.cell("@x").startsWith("'") && ReportsStats.cell("=1+1").startsWith("'"));
        ok("csv name: first and last day", ReportsStats.csvName(Arrays.asList(c, older)).equals("Dinacharya-reports-" + older.day + "-to-" + c.day + ".csv"));
        ok("csv name: no days", ReportsStats.csvName(new ArrayList<>()).endsWith(".csv"));

        System.out.println(fails == 0 ? "ALL PASS" : "FAILS " + fails);
    }

    /** The fields of one line of the CSV, counting a quoted field with commas as one. */
    static int fieldCount(String line) {
        int n = 1;
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') q = !q;
            else if (ch == ',' && !q) n++;
        }
        return n;
    }
}
