package app.dinacharya.wallpaper;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The numbers behind the Reports tab of Insights: the week of scores, the trend over days, weeks or months, the audit of the apps that
 * broke into task slots, and the CSV of the saved days. It only reads closed {@link DayReport}s (the same ones the Week and Days views
 * read); it keeps nothing, and uses no Android classes.
 */
public final class ReportsStats {
    /** The ways to look at the days: the last seven, the weeks, the calendar months, or a range the person picks. */
    public static final int DAILY = 0, WEEKLY = 1, MONTHLY = 2, CUSTOM = 3;

    /** The most days a custom range may span (the phone keeps this many closed days). */
    public static final int MAX_DAYS = 60;

    /** The unknown change: no earlier period to compare with. */
    public static final int NO_DELTA = Integer.MIN_VALUE;

    private ReportsStats() {
    }

    // ------------------------------------------------------------------ the week of scores

    /** One day of the week strip. */
    public static final class Cell {
        public LocalDate date;
        /** 0..100, or -1 when the day has no score. */
        public int score = -1;
        /** A saved report (or, for today, the report so far) is there for the day. */
        public boolean has;
        public boolean today;
        public boolean future;
    }

    /**
     * Monday to Sunday of the week that holds {@code now}. A day gets its score from its saved report; today from {@code today} (the report
     * so far), which may be null.
     */
    public static List<Cell> weekStrip(List<DayReport> newestFirst, DayReport today, LocalDate now) {
        Map<LocalDate, DayReport> by = byDay(newestFirst);
        LocalDate monday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Cell> out = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            Cell c = new Cell();
            c.date = monday.plusDays(i);
            c.today = c.date.equals(now);
            c.future = c.date.isAfter(now);
            DayReport r = c.today ? (today != null ? today : by.get(c.date)) : by.get(c.date);
            if (r != null && !c.future) {
                c.has = true;
                c.score = r.score;
            }
            out.add(c);
        }
        return out;
    }

    private static Map<LocalDate, DayReport> byDay(List<DayReport> days) {
        Map<LocalDate, DayReport> m = new HashMap<>();
        if (days == null) return m;
        for (DayReport r : days) {
            LocalDate d = parse(r.day);
            if (d != null && !m.containsKey(d)) m.put(d, r);
        }
        return m;
    }

    static LocalDate parse(String iso) {
        try {
            return iso == null || iso.isEmpty() ? null : LocalDate.parse(iso);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ the trend

    /** One pair of bars: the average of the days it covers. */
    public static final class Bucket {
        public LocalDate from, to;
        /** The days with a report. */
        public int days;
        public int planKept = -1, focus = -1, sleep = -1, score = -1;
    }

    public static final class Trend {
        public int mode;
        public LocalDate from, to;
        public final List<Bucket> buckets = new ArrayList<>();
        /** The averages over the whole period, -1 when nothing could be measured. */
        public int planKept = -1, focus = -1, sleep = -1, score = -1;
        /** The days of the period that have a report. */
        public int days;
        /**
         * Focus, in points: the weeks and months compare the newest with the one before it, the days and a custom range the whole period
         * with the same number of days before it; {@link #NO_DELTA} when either has no focus figure.
         */
        public int focusDelta = NO_DELTA;
    }

    /**
     * @param newestFirst the closed reports, newest first
     * @param now         today
     * @param customFrom  for {@link #CUSTOM}: the first day, and
     * @param customTo    the last (either may be null: the last seven days are used)
     */
    public static Trend trend(int mode, List<DayReport> newestFirst, LocalDate now, LocalDate customFrom, LocalDate customTo) {
        Map<LocalDate, DayReport> by = byDay(newestFirst);
        Trend t = new Trend();
        t.mode = mode;
        LocalDate from, to;
        switch (mode) {
            case WEEKLY: {   // the last eight weeks, Monday to Sunday, the newest ends with this week
                LocalDate monday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                from = monday.minusWeeks(7);
                to = now;
                for (int i = 0; i < 8; i++) {
                    LocalDate f = from.plusWeeks(i);
                    t.buckets.add(bucket(by, f, f.plusDays(6).isAfter(now) ? now : f.plusDays(6)));
                }
                break;
            }
            case MONTHLY: {   // the calendar months the saved days reach into, at most three
                LocalDate first = now.withDayOfMonth(1).minusMonths(2);
                from = first;
                to = now;
                for (int i = 0; i < 3; i++) {
                    LocalDate f = first.plusMonths(i);
                    LocalDate e = f.plusMonths(1).minusDays(1);
                    t.buckets.add(bucket(by, f, e.isAfter(now) ? now : e));
                }
                break;
            }
            case CUSTOM: {
                to = customTo == null ? now : customTo;
                from = customFrom == null ? to.minusDays(6) : customFrom;
                if (from.isAfter(to)) {
                    LocalDate x = from;
                    from = to;
                    to = x;
                }
                if (from.plusDays(MAX_DAYS - 1).isBefore(to)) from = to.minusDays(MAX_DAYS - 1);
                long span = to.toEpochDay() - from.toEpochDay() + 1;
                if (span <= 14) {
                    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) t.buckets.add(bucket(by, d, d));
                } else {
                    for (LocalDate f = from; !f.isAfter(to); f = f.plusDays(7)) {
                        LocalDate e = f.plusDays(6);
                        t.buckets.add(bucket(by, f, e.isAfter(to) ? to : e));
                    }
                }
                break;
            }
            default: {   // DAILY: the seven days before today (today's report is still being written; the Today tab has it)
                to = now.minusDays(1);
                from = now.minusDays(7);
                for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) t.buckets.add(bucket(by, d, d));
                break;
            }
        }
        t.from = from;
        t.to = to;
        Bucket all = bucket(by, from, to);
        t.days = all.days;
        t.planKept = all.planKept;
        t.focus = all.focus;
        t.sleep = all.sleep;
        t.score = all.score;
        if (mode == WEEKLY || mode == MONTHLY) {
            // the newest part with days, against the one before it (this week against last week, this month against last month)
            Bucket last = t.buckets.get(t.buckets.size() - 1), prev = t.buckets.get(t.buckets.size() - 2);
            if (last.days > 0 && prev.days > 0 && last.focus >= 0 && prev.focus >= 0) t.focusDelta = last.focus - prev.focus;
        } else {
            // the period before it: the same number of days straight before
            long len = to.toEpochDay() - from.toEpochDay() + 1;
            Bucket before = bucket(by, from.minusDays(len), from.minusDays(1));
            if (all.focus >= 0 && before.focus >= 0) t.focusDelta = all.focus - before.focus;
        }
        return t;
    }

    /** The average of the figures of the days from {@code from} to {@code to}, both included. */
    static Bucket bucket(Map<LocalDate, DayReport> by, LocalDate from, LocalDate to) {
        Bucket b = new Bucket();
        b.from = from;
        b.to = to;
        int[] sum = new int[4], n = new int[4];
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            DayReport r = by.get(d);
            if (r == null) continue;
            b.days++;
            add(sum, n, 0, r.planKept);
            add(sum, n, 1, r.focus);
            add(sum, n, 2, r.sleep);
            add(sum, n, 3, r.score);
        }
        b.planKept = avg(sum, n, 0);
        b.focus = avg(sum, n, 1);
        b.sleep = avg(sum, n, 2);
        b.score = avg(sum, n, 3);
        return b;
    }

    private static void add(int[] sum, int[] n, int i, int v) {
        if (v < 0) return;
        sum[i] += v;
        n[i]++;
    }

    private static int avg(int[] sum, int[] n, int i) {
        return n[i] == 0 ? -1 : Math.round(sum[i] / (float) n[i]);
    }

    // ------------------------------------------------------------------ the audit of the apps

    public static final class Audit {
        /** Task slots with phone use known: how many days, and their time (minutes). */
        public int days, workedMin;
        /** The share of that time with no other phone use, and what is left of it (0..100 each); -1 when nothing could be measured. */
        public int focusPct = -1, distractionPct = -1;
        /** The apps used most while a task slot was on, longest first: {name, minutes}. */
        public final List<Object[]> apps = new ArrayList<>();
        /** The phone use in the hour before bed, on average (minutes); -1 when not known. */
        public int beforeBedMin = -1;
    }

    /** The task slots of the days from {@code from} to {@code to} (null: all the days given), and the apps used in them. */
    public static Audit audit(List<DayReport> days, LocalDate from, LocalDate to) {
        Audit a = new Audit();
        long worked = 0, off = 0, bed = 0;
        int bedN = 0;
        Map<String, Long> apps = new HashMap<>();
        if (days != null) {
            for (DayReport r : days) {
                LocalDate d = parse(r.day);
                if (d != null && ((from != null && d.isBefore(from)) || (to != null && d.isAfter(to)))) continue;
                if (!r.phoneKnown) continue;
                boolean any = false;
                for (DayReport.Row row : r.rows) {
                    if (row.kind != Routine.TASK || row.status == DayReport.SKIPPED || row.activeMs <= 0) continue;
                    any = true;
                    worked += row.activeMs;
                    off += Math.min(row.activeMs, row.offMs());
                    for (DayReport.App app : row.apps) {
                        if (app.ms > 0) apps.merge(app.name, app.ms, Long::sum);
                    }
                }
                if (any) a.days++;
                if (r.beforeBedMs >= 0) {
                    bed += r.beforeBedMs;
                    bedN++;
                }
            }
        }
        a.workedMin = (int) Math.round(worked / 60000.0);
        if (worked > 0) {
            a.distractionPct = (int) Math.round(100.0 * off / worked);
            a.focusPct = 100 - a.distractionPct;
        }
        for (Map.Entry<String, Long> e : apps.entrySet()) a.apps.add(new Object[]{e.getKey(), (int) Math.round(e.getValue() / 60000.0)});
        a.apps.sort((x, y) -> Integer.compare((Integer) y[1], (Integer) x[1]));
        while (a.apps.size() > 3) a.apps.remove(a.apps.size() - 1);
        if (bedN > 0) a.beforeBedMin = (int) Math.round(bed / 60000.0 / bedN);
        return a;
    }

    // ------------------------------------------------------------------ the CSV

    /** The columns of the CSV, in order. */
    public static final String[] CSV_HEADER = {"Date", "Score", "Plan kept", "Focus", "Sleep", "Phone use (min)", "Slots kept", "Slots changed",
            "Slots skipped", "No response", "Planned sleep (min)", "Planned bedtime", "Actual bedtime", "Snoozes", "Pauses", "Went back",
            "Opened anyway", "Most paused app", "Partial day"};

    /**
     * One line for each closed day, oldest first, with a header line: a spreadsheet opens it as a table. Text that begins with a character
     * a spreadsheet reads as a formula is made plain, so an app or slot name cannot run anything when the file is opened.
     */
    public static String csv(List<DayReport> newestFirst, ZoneId zone) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CSV_HEADER.length; i++) sb.append(i == 0 ? "" : ",").append(cell(CSV_HEADER[i]));
        sb.append("\r\n");
        DateTimeFormatter hm = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT);
        if (newestFirst != null) {
            for (int i = newestFirst.size() - 1; i >= 0; i--) {
                DayReport r = newestFirst.get(i);
                int kept = 0, changed = 0, skipped = 0, noResp = 0;
                for (DayReport.Row row : r.rows) {
                    if (row.kind == Routine.SLEEP) continue;
                    if (row.status == DayReport.KEPT) kept++;
                    else if (row.status == DayReport.CHANGED) changed++;
                    else if (row.status == DayReport.SKIPPED) skipped++;
                    else if (row.status == DayReport.UNANSWERED) noResp++;
                }
                String[] f = {
                        r.day, num(r.score), num(r.planKept), num(r.focus), num(r.sleep),
                        r.phoneKnown ? String.valueOf(Math.round(r.phoneMs / 60000.0)) : "",
                        String.valueOf(kept), String.valueOf(changed), String.valueOf(skipped), String.valueOf(noResp),
                        r.plannedSleepMin > 0 ? String.valueOf(r.plannedSleepMin) : "",
                        r.plannedBedMs > 0 ? hm.format(Instant.ofEpochMilli(r.plannedBedMs).atZone(zone)) : "",
                        r.actualBedMs > 0 ? hm.format(Instant.ofEpochMilli(r.actualBedMs).atZone(zone)) : "",
                        String.valueOf(r.snoozes), String.valueOf(r.pauses), String.valueOf(r.wentBack), String.valueOf(r.openedAfter),
                        r.pausedMost == null ? "" : r.pausedMost, r.partial ? "yes" : ""};
                for (int c = 0; c < f.length; c++) sb.append(c == 0 ? "" : ",").append(cell(f[c]));
                sb.append("\r\n");
            }
        }
        return sb.toString();
    }

    private static String num(int v) {
        return v < 0 ? "" : String.valueOf(v);
    }

    /** One field: quoted when it holds a comma, a quote or a line break, and plain text when it could be read as a formula. */
    static String cell(String s) {
        if (s == null) return "";
        if (!s.isEmpty()) {
            char c = s.charAt(0);
            if (c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r') s = "'" + s;
        }
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    /** The name of the file: the first and last day it holds. */
    public static String csvName(List<DayReport> newestFirst) {
        if (newestFirst == null || newestFirst.isEmpty()) return "Dinacharya-reports.csv";
        String last = newestFirst.get(0).day, first = newestFirst.get(newestFirst.size() - 1).day;
        return "Dinacharya-reports-" + first + "-to-" + last + ".csv";
    }
}
