package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.List;

/** The small sums and words behind the Circle screens. Uses no Android classes. */
public final class CircleRules {
    /** Up to this many people have a face round the ring; a bigger circle has one line for each person. */
    public static final int FACES = 12;
    /** The least score of a day that goes on a run of days. */
    public static final int RUN_SCORE = 60;

    private CircleRules() {
    }

    // ------------------------------------------------------------------ words

    /** "25 min", "2h 05m": how long somebody studies. */
    public static String span(long minutes) {
        long m = Math.max(0, minutes);
        return m < 60 ? m + " min" : m % 60 == 0 ? m / 60 + "h" : m / 60 + "h " + (m % 60 < 10 ? "0" : "") + m % 60 + "m";
    }

    /** Whole hours, for a week. */
    public static int hours(int minutes) {
        return Math.round(Math.max(0, minutes) / 60f);
    }

    /** "1st", "2nd", "24th"; the languages have a form of their own for each ending. */
    public static String nth(int n) {
        int t = n % 100, u = n % 10;
        return n + (t >= 11 && t <= 13 ? "th" : u == 1 ? "st" : u == 2 ? "nd" : u == 3 ? "rd" : "th");
    }

    /** What a ready-made word says to the one who gets it. */
    public static String said(String kind) {
        switch (kind == null ? "" : kind) {
            case "well": return "Well done";
            case "keep": return "Keep going";
            case "good": return "Good start";
            case "rest": return "Take some rest";
            case "thanks": return "Thank you";
            case "nudge": return "Time to study";
            case "wake": return "Wake up, it is time to study";
            case "idle": return "Your place goes to someone else tomorrow";
            case "lighter": return "Suggests a lighter day";
            case "together": return "Wants to study with you";
            default: return "";
        }
    }

    // ------------------------------------------------------------------ the days that are sent

    /** The minute of the day the first slot that was kept began, or -1. {@code zoneMs} is what the clock of the place adds to world time. */
    public static int first(DayReport r, java.time.ZoneId zone) {
        for (DayReport.Row row : r.rows) {
            if (row.kind == Routine.SLEEP || row.status != DayReport.KEPT && row.status != DayReport.CHANGED) continue;
            java.time.LocalTime t = java.time.Instant.ofEpochMilli(row.startMs + Math.max(0, row.delayMs) + Math.max(0, row.noRespMs)).atZone(zone).toLocalTime();
            return t.getHour() * 60 + t.getMinute();
        }
        return -1;
    }

    private static boolean study(DayReport.Row row) {
        if (row.kind != Routine.TASK) return false;
        int t = Looks.type(row.kind, row.sub);
        return t == Looks.STUDY || t == Looks.AFFAIRS;
    }

    /** The study slots of a day, only as times: "420:1,570:0,1140:2" (kept, missed, still ahead). */
    public static String slots(DayReport r, java.time.ZoneId zone) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (DayReport.Row row : r.rows) {
            if (!study(row) || n++ >= 40) continue;
            java.time.LocalTime t = java.time.Instant.ofEpochMilli(row.startMs).atZone(zone).toLocalTime();
            int k = row.status == DayReport.UPCOMING ? 2 : row.status == DayReport.KEPT || row.status == DayReport.CHANGED ? 1 : 0;
            sb.append(sb.length() == 0 ? "" : ",").append(t.getHour() * 60 + t.getMinute()).append(':').append(k);
        }
        return sb.toString();
    }

    /** The hours of a day with study in them, "420-570,660-780": back-to-back slots are one piece. */
    public static String spans(List<Routine.Slot> slots) {
        List<int[]> out = new ArrayList<>();
        for (Routine.Slot s : slots) {
            if (s.block.kind != Routine.TASK || s.block.skipped) continue;
            int t = Looks.type(s.block.kind, s.block.sub);
            if (t != Looks.STUDY && t != Looks.AFFAIRS || s.end <= s.start) continue;
            int[] last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last != null && last[1] == s.start) last[1] = s.end;
            else out.add(new int[]{s.start, s.end});
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(20, out.size()); i++) sb.append(i == 0 ? "" : ",").append(out.get(i)[0]).append('-').append(out.get(i)[1]);
        return sb.toString();
    }

    /** The study slots a lighter day leaves out: from the end of the day, until about six tenths of the study time are left; at least one stays. */
    public static List<Integer> lighter(List<Routine.Slot> slots) {
        List<Integer> study = new ArrayList<>(), out = new ArrayList<>();
        int all = 0;
        for (int i = 0; i < slots.size(); i++) {
            Routine.Slot s = slots.get(i);
            int t = s.block.kind == Routine.TASK ? Looks.type(s.block.kind, s.block.sub) : -1;
            if (t != Looks.STUDY && t != Looks.AFFAIRS || s.block.src < 0 || s.block.skipped) continue;
            study.add(i);
            all += s.end - s.start;
        }
        int left = all;
        for (int k = study.size() - 1; k > 0 && left > all * 0.65f; k--) {
            Routine.Slot s = slots.get(study.get(k));
            if (left - (s.end - s.start) < all * 0.5f) continue;
            left -= s.end - s.start;
            out.add(study.get(k));
        }
        return out;
    }

    /** Days in a row up to yesterday with a good score; a day off (no score) does not end it. {@code scores} has yesterday first; today counts when it is good already. */
    public static int run(int today, List<Integer> scores) {
        int n = today >= RUN_SCORE ? 1 : 0;
        for (int s : scores) {
            if (s < 0) continue;
            if (s < RUN_SCORE) break;
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ a common time

    public static int[][] parse(String spans) {
        if (spans == null || spans.isEmpty()) return new int[0][];
        String[] p = spans.split(",");
        List<int[]> out = new ArrayList<>();
        for (String s : p) {
            int cut = s.indexOf('-');
            try {
                int a = Integer.parseInt(s.substring(0, Math.max(0, cut))), b = Integer.parseInt(s.substring(cut + 1));
                if (b > a) out.add(new int[]{a, b});
            } catch (NumberFormatException e) {
                // not a time: left out
            }
        }
        return out.toArray(new int[0][]);
    }

    /** A time that suits several people: from, to, and which of them ({@code who} holds their places in the list). */
    public static final class Window {
        public int from, to;
        public final List<Integer> who = new ArrayList<>();
    }

    /**
     * The best times to study together: at least {@code least} minutes long, the most people first, then the longest. Times that run into a better
     * one are left out. {@code after} is the first minute that may be used (now, for today).
     */
    public static List<Window> best(List<int[][]> people, int least, int after, int most) {
        java.util.TreeSet<Integer> edges = new java.util.TreeSet<>();
        for (int[][] p : people) for (int[] s : p) {
            edges.add(Math.max(after, s[0]));
            edges.add(Math.max(after, s[1]));
        }
        List<Integer> at = new ArrayList<>(edges);
        List<Window> all = new ArrayList<>();
        for (int i = 0; i < at.size(); i++) {
            for (int j = i + 1; j < at.size(); j++) {
                int a = at.get(i), b = at.get(j);
                if (b - a < least) continue;
                Window w = new Window();
                w.from = a;
                w.to = b;
                for (int k = 0; k < people.size(); k++) for (int[] s : people.get(k)) if (s[0] <= a && s[1] >= b) {
                    w.who.add(k);
                    break;
                }
                if (w.who.size() >= 2) all.add(w);
            }
        }
        all.sort((x, y) -> x.who.size() != y.who.size() ? y.who.size() - x.who.size() : (y.to - y.from) - (x.to - x.from) != 0 ? (y.to - y.from) - (x.to - x.from) : x.from - y.from);
        List<Window> out = new ArrayList<>();
        for (Window w : all) {
            boolean clash = false;
            for (Window o : out) clash |= w.from < o.to && w.to > o.from;
            if (!clash) out.add(w);
            if (out.size() >= most) break;
        }
        return out;
    }

    // ------------------------------------------------------------------ where one stands among many

    /** How many people have each score, in {@code bins} steps from {@code low} to 100; those below it are in the first. */
    public static int[] spread(List<Integer> scores, int low, int bins) {
        int[] out = new int[bins];
        for (int s : scores) if (s >= 0) out[bin(s, low, bins)]++;
        return out;
    }

    public static int bin(int score, int low, int bins) {
        return Math.max(0, Math.min(bins - 1, (score - low) * bins / Math.max(1, 101 - low)));
    }

    /** The score the picture begins at: a step of five under the lowest, and not over 45. */
    public static int low(List<Integer> scores) {
        int least = 45;
        for (int s : scores) if (s >= 0) least = Math.min(least, s / 5 * 5);
        return least;
    }

    /** The average score of each team, by its id; people without a score do not count. */
    public static java.util.Map<String, Integer> teams(List<CircleClient.Person> people) {
        java.util.Map<String, int[]> sum = new java.util.LinkedHashMap<>();
        for (CircleClient.Person p : people) {
            if (p.team.isEmpty() || p.score < 0) continue;
            int[] s = sum.computeIfAbsent(p.team, k -> new int[2]);
            s[0] += p.score;
            s[1]++;
        }
        java.util.Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (java.util.Map.Entry<String, int[]> e : sum.entrySet()) out.put(e.getKey(), Math.round(e.getValue()[0] / (float) e.getValue()[1]));
        return out;
    }

    /** What a person's part of the ring shows now: studying, on a break, studied earlier today, or not begun. */
    public static final int NOW = 0, REST = 1, EARLIER = 2, NOT = 3;

    public static int state(CircleClient.Person p) {
        return "study".equals(p.live) ? NOW : "break".equals(p.live) ? REST : p.today > 0 ? EARLIER : NOT;
    }

    /** How much of today's plan is done, 0 to 1, as far as it is shared: the score line of today, or its study against four hours. */
    public static float part(CircleClient.Person p, int weekday) {
        int s = weekday >= 0 && weekday < p.week.length ? p.week[weekday] : -1;
        if (s >= 0) return Math.max(0.06f, Math.min(1f, s / 100f));
        return Math.max(0f, Math.min(1f, p.today / 240f));
    }
}
