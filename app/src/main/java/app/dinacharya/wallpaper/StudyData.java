package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A person's own study, kept on the phone: the exams with their dates, the subjects with their topics, when a finished topic is to be revised,
 * the mock tests, and the minutes studied by subject. Days are epoch days. Uses no Android classes.
 */
public final class StudyData {
    private static final String MAGIC = "DINASTUDY1";
    /** A finished topic is revised this many days after it was done. */
    public static final int[] STEPS = {1, 3, 7, 21};
    /** The longest a timer that was forgotten counts, in minutes. */
    public static final int MOST_RUN = 240;
    /** Minutes by subject are kept this many days. */
    public static final int KEEP_DAYS = 120;
    public static final int MOST = 60, MOST_TOPICS = 500, NAME = 160;

    public static final class Exam {
        public String name;
        public long day;

        public Exam(String name, long day) {
            this.name = clean(name);
            this.day = day;
        }
    }

    public static final class Topic {
        public String name;
        /** When it was finished (epoch day + 1); 0 while it is not. */
        public long done;
        /** How many of the {@link #STEPS} were revised. */
        public int step;
        /** The day of the next revision; 0 when none is left. */
        public long next;

        Topic(String name) {
            this.name = clean(name);
        }

        public boolean isDone() {
            return done > 0;
        }
    }

    public static final class Subject {
        public String name;
        public final List<Topic> topics = new ArrayList<>();

        Subject(String name) {
            this.name = clean(name);
        }

        public int doneCount() {
            int n = 0;
            for (Topic t : topics) if (t.isDone()) n++;
            return n;
        }
    }

    public static final class Test {
        public String name;
        public long day;
        public double got, of;

        public Test(String name, long day, double got, double of) {
            this.name = clean(name);
            this.day = day;
            this.got = got;
            this.of = of;
        }

        public int percent() {
            return of <= 0 ? 0 : (int) Math.round(Math.max(0, Math.min(100, got * 100 / of)));
        }
    }

    /** One topic that is to be revised. */
    public static final class Due {
        public final Subject subject;
        public final Topic topic;

        Due(Subject s, Topic t) {
            subject = s;
            topic = t;
        }
    }

    public final List<Exam> exams = new ArrayList<>();
    public final List<Subject> subjects = new ArrayList<>();
    public final List<Test> tests = new ArrayList<>();
    /** Day, then subject, then seconds. */
    private final TreeMap<Long, Map<String, Integer>> time = new TreeMap<>();
    /** What is known of a day beside its time: when the first study began (a minute of the day; over 1440 after midnight; -1 unknown), and the seconds other apps were open meanwhile (-1 not measured). */
    private final TreeMap<Long, int[]> days = new TreeMap<>();
    /** The hour of the reminder for revisions, in minutes of the day; -1 when it is off. */
    public int remindAt = 480;
    /** Minutes of study a person wants each day. */
    public int dayGoal = 240;

    /** The timer: the subject it runs for (null when it does not run), when it went on (0 while it is paused) and what it had before that, in ms. */
    public String running;
    public long since;
    public long before;
    /** How long this run is meant to be, in minutes; 0 for no end. */
    public int goal;
    /** The study day this run began on (-1 when an older version of the app started it). */
    public long runDay = -1;

    static String clean(String s) {
        String t = s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
        return t.length() > NAME ? t.substring(0, NAME).trim() : t;
    }

    // ------------------------------------------------------------------ exams

    /** The next exam that is not over, or null. */
    public Exam next(long today) {
        Exam best = null;
        for (Exam e : exams) if (e.day >= today && (best == null || e.day < best.day)) best = e;
        return best;
    }

    // ------------------------------------------------------------------ syllabus and revision

    public Subject subject(String name) {
        String n = clean(name);
        for (Subject s : subjects) if (s.name.equalsIgnoreCase(n)) return s;
        return null;
    }

    /** The subject of this name, made when there is none; null for an empty name or when there are too many. */
    public Subject addSubject(String name) {
        String n = clean(name);
        if (n.isEmpty()) return null;
        Subject s = subject(n);
        if (s != null) return s;
        if (subjects.size() >= MOST) return null;
        s = new Subject(n);
        subjects.add(s);
        return s;
    }

    /** The new name goes to the time that was studied, too. */
    public void rename(Subject s, String name) {
        String n = clean(name), old = s.name;
        s.name = n;
        for (Map<String, Integer> day : time.values()) {
            Integer v = day.remove(old);
            if (v != null) day.merge(n, v, (a, b) -> Math.min(86400, a + b));
        }
        if (old.equals(running)) running = n;
    }

    /**
     * The topics in what a person typed or pasted: one on each line, without the numbers and bullets in front. A single line, or a line too long to be
     * one topic, is divided at its semicolons, bullets or commas, but never inside brackets. The same topic twice counts once.
     */
    public static List<String> topicsIn(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        String[] lines = text.replace('\u2028', '\n').replace('\u2029', '\n').split("[\\r\\n]+");
        int filled = 0;
        for (String l : lines) if (!l.trim().isEmpty()) filled++;
        for (String l : lines) {
            if (l.trim().isEmpty()) continue;
            if (filled > 1 && l.trim().length() <= LONG) put(out, l);
            else for (String part : divide(l)) put(out, part);
        }
        return out;
    }

    /** A line longer than this is a list, not one topic. */
    private static final int LONG = 110;

    private static List<String> divide(String line) {
        char at = line.indexOf('\u2022') >= 0 ? '\u2022' : line.indexOf(';') >= 0 ? ';' : line.indexOf('|') >= 0 ? '|' : line.indexOf('\u0964') >= 0 ? '\u0964' : ',';
        List<String> out = new ArrayList<>();
        int deep = 0, from = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '(' || c == '[') deep++;
            else if (c == ')' || c == ']') deep = Math.max(0, deep - 1);
            else if (deep == 0 && (c == at || at == ',' && c == '\u060C')) {
                out.add(line.substring(from, i));
                from = i + 1;
            }
        }
        out.add(line.substring(from));
        return out;
    }

    private static void put(List<String> out, String raw) {
        String t = clean(raw.replaceFirst("^[\\s\\-\u2013\u2014*\u2022\u25CF\u25CB\u25AA\u25A0\u2023\u27A2\u2713#>]+", "").replaceFirst("^\\(?(\\d{1,3}(\\.\\d{1,3})*|[ivxIVX]{1,5}|[a-zA-Z])[.):]\\s+", "").replaceFirst("[\\s,;.\u0964]+$", ""));
        if (t.isEmpty()) return;
        for (String o : out) if (o.equalsIgnoreCase(t)) return;
        out.add(t);
    }

    /** Those of {@code names} that the subject does not have yet. */
    public static List<String> fresh(Subject s, List<String> names) {
        List<String> out = new ArrayList<>();
        for (String n : names) if (topic(s, n) == null) out.add(n);
        return out;
    }

    /** Adds the topics in {@code text}; returns how many were new. */
    public static int addTopics(Subject s, String text) {
        int n = 0;
        for (String name : fresh(s, topicsIn(text))) {
            if (s.topics.size() >= MOST_TOPICS) break;
            s.topics.add(new Topic(name));
            n++;
        }
        return n;
    }

    public static Topic topic(Subject s, String name) {
        if (s != null) for (Topic t : s.topics) if (t.name.equalsIgnoreCase(name)) return t;
        return null;
    }

    /** The exam and the test that are the same as one read earlier: a page may hold an older copy. */
    public Exam exam(Exam old) {
        for (Exam e : exams) if (e.day == old.day && e.name.equals(old.name)) return e;
        return null;
    }

    public Test test(Test old) {
        for (Test t : tests) if (t.day == old.day && t.name.equals(old.name) && t.got == old.got && t.of == old.of) return t;
        return null;
    }

    /** A topic is finished today (its revisions begin), or not finished after all. */
    public static void done(Topic t, boolean on, long today) {
        t.step = 0;
        t.done = on ? today + 1 : 0;
        t.next = on ? today + STEPS[0] : 0;
    }

    /** It was revised today: the next one comes after the same gap as planned, counted from today. */
    public static void revised(Topic t, long today) {
        t.step++;
        t.next = t.step >= STEPS.length ? 0 : today + STEPS[t.step] - STEPS[t.step - 1];
    }

    /** Not today: it is asked again tomorrow. */
    public static void later(Topic t, long today) {
        t.next = today + 1;
    }

    /** What is to be revised on {@code day}, the longest waiting first. */
    public List<Due> due(long day) {
        List<Due> out = new ArrayList<>();
        for (Subject s : subjects) for (Topic t : s.topics) if (t.isDone() && t.next > 0 && t.next <= day) out.add(new Due(s, t));
        out.sort((a, b) -> Long.compare(a.topic.next, b.topic.next));
        return out;
    }

    /** What comes after {@code day}, soonest first. */
    public List<Due> coming(long day) {
        List<Due> out = new ArrayList<>();
        for (Subject s : subjects) for (Topic t : s.topics) if (t.isDone() && t.next > day) out.add(new Due(s, t));
        out.sort((a, b) -> Long.compare(a.topic.next, b.topic.next));
        return out;
    }

    /** The first day on or after {@code from} with something to revise, or -1. */
    public long nextDue(long from) {
        long best = -1;
        for (Subject s : subjects) for (Topic t : s.topics) if (t.isDone() && t.next > 0) {
            long d = Math.max(from, t.next);
            if (best < 0 || d < best) best = d;
        }
        return best;
    }

    /** {finished, all} topics. */
    public int[] progress() {
        int done = 0, all = 0;
        for (Subject s : subjects) {
            done += s.doneCount();
            all += s.topics.size();
        }
        return new int[]{done, all};
    }

    // ------------------------------------------------------------------ mock tests

    /** The tests, oldest first. */
    public List<Test> testsByDay() {
        List<Test> out = new ArrayList<>(tests);
        out.sort((a, b) -> Long.compare(a.day, b.day));
        return out;
    }

    // ------------------------------------------------------------------ the timer and the time by subject

    public void start(String subject, int minutes, long now) {
        running = clean(subject);
        since = now;
        before = 0;
        runDay = -1;
        goal = Math.max(0, Math.min(MOST_RUN, minutes));
    }

    private long most() {
        return (goal > 0 ? goal : MOST_RUN) * 60000L;
    }

    /** When the run ends by itself; 0 while it is paused or not on. */
    public long endsAt() {
        return running == null || since == 0 ? 0 : since + most() - before;
    }

    public boolean over(long now) {
        return running != null && since > 0 && now >= endsAt();
    }

    public boolean paused() {
        return running != null && since == 0;
    }

    /** What the timer shows, in ms; it stops at its end, and one that was forgotten at {@link #MOST_RUN} minutes. */
    public long shown(long now) {
        if (running == null) return 0;
        long ms = before + (since > 0 ? Math.max(0, now - since) : 0);
        return Math.min(ms, most());
    }

    public void pause(long now) {
        if (running == null || since == 0) return;
        before = shown(now);
        since = 0;
    }

    public void resume(long now) {
        if (running != null && since == 0) since = now;
    }

    /** Ends the run and counts it for {@code day}; returns the minutes counted (a run under a minute counts nothing). */
    public int finish(long now, long day) {
        int min = (int) (shown(now) / 60000L);
        if (running != null && min > 0) addSeconds(day, running, (int) (shown(now) / 1000L));
        running = null;
        runDay = -1;
        since = 0;
        before = 0;
        goal = 0;
        return min;
    }

    public void addTime(long day, String subject, int minutes) {
        addSeconds(day, subject, Math.min(minutes, 1440) * 60);
    }

    public void addSeconds(long day, String subject, int seconds) {
        if (seconds <= 0) return;
        time.computeIfAbsent(day, k -> new LinkedHashMap<>()).merge(clean(subject), Math.min(seconds, 86400), (a, b) -> Math.min(86400, a + b));
        while (!time.isEmpty() && time.firstKey() < time.lastKey() - KEEP_DAYS) time.pollFirstEntry();
        while (!days.isEmpty() && days.firstKey() < time.lastKey() - KEEP_DAYS) days.pollFirstEntry();
    }

    /** Seconds of one subject on a day (all of them for null), without the run that goes on now. */
    public int seconds(long day, String subject) {
        Map<String, Integer> d = time.get(day);
        if (d == null) return 0;
        int n = 0;
        for (Map.Entry<String, Integer> e : d.entrySet()) if (subject == null || e.getKey().equalsIgnoreCase(subject)) n += e.getValue();
        return n;
    }

    /** The first study of a day began now, unless one began earlier. */
    public void began(long day, int minute) {
        int[] d = days.computeIfAbsent(day, k -> new int[]{-1, 0});
        if (d[0] < 0) d[0] = minute;
    }

    /** Other apps were open for so long while a stretch was studied; -1 when the phone could not tell, and then the day is not measured. */
    public void addAway(long day, int seconds) {
        int[] d = days.computeIfAbsent(day, k -> new int[]{-1, 0});
        d[1] = seconds < 0 || d[1] < 0 ? -1 : Math.min(86400, d[1] + seconds);
    }

    public int first(long day) {
        int[] d = days.get(day);
        return d == null ? -1 : d[0];
    }

    public int away(long day) {
        int[] d = days.get(day);
        return d == null ? -1 : d[1];
    }

    /** The minutes of the days from {@code from} to {@code to}, by subject, the most first. */
    public List<Map.Entry<String, Integer>> bySubject(long from, long to) {
        Map<String, Integer> sum = new LinkedHashMap<>();
        for (Map<String, Integer> d : time.subMap(from, true, to, true).values()) for (Map.Entry<String, Integer> e : d.entrySet()) sum.merge(e.getKey(), e.getValue(), Integer::sum);
        List<Map.Entry<String, Integer>> out = new ArrayList<>(sum.entrySet());
        for (Map.Entry<String, Integer> e : out) e.setValue(e.getValue() / 60);
        out.sort((a, b) -> b.getValue() - a.getValue());
        return out;
    }

    public int minutes(long from, long to) {
        int n = 0;
        for (Map<String, Integer> d : time.subMap(from, true, to, true).values()) for (int s : d.values()) n += s;
        return n / 60;
    }

    /** Days in a row with study, up to today; a day that is not over yet does not break it. */
    public int streak(long today) {
        long d = minutes(today, today) > 0 ? today : today - 1;
        int n = 0;
        while (minutes(d, d) > 0) {
            n++;
            d--;
        }
        return n;
    }

    /** The subjects to choose from for the timer: those of the syllabus, then others that have time. */
    public List<String> names() {
        List<String> out = new ArrayList<>();
        for (Subject s : subjects) out.add(s.name);
        if (time.isEmpty()) return out;
        for (Map.Entry<String, Integer> e : bySubject(time.firstKey(), time.lastKey())) {
            boolean has = e.getKey().isEmpty();
            for (String n : out) if (n.equalsIgnoreCase(e.getKey())) has = true;
            if (!has) out.add(e.getKey());
        }
        return out;
    }

    // ------------------------------------------------------------------ as text

    public String serialize() {
        StringBuilder sb = new StringBuilder(MAGIC).append("\nremind\t").append(remindAt).append("\ngoal\t").append(dayGoal).append('\n');
        for (Exam e : exams) sb.append("E\t").append(e.name).append('\t').append(e.day).append('\n');
        for (Subject s : subjects) {
            sb.append("S\t").append(s.name).append('\n');
            for (Topic t : s.topics) sb.append("T\t").append(t.name).append('\t').append(t.done).append('\t').append(t.step).append('\t').append(t.next).append('\n');
        }
        for (Test t : tests) sb.append("M\t").append(t.name).append('\t').append(t.day).append('\t').append(t.got).append('\t').append(t.of).append('\n');
        for (Map.Entry<Long, Map<String, Integer>> d : time.entrySet()) for (Map.Entry<String, Integer> e : d.getValue().entrySet())
            sb.append("H\t").append(e.getKey()).append('\t').append(d.getKey()).append('\t').append(e.getValue() / 60).append('\t').append(e.getValue() % 60).append('\n');   // the seconds are of their own: an older app reads the minutes
        for (Map.Entry<Long, int[]> d : days.entrySet()) sb.append("D\t").append(d.getKey()).append('\t').append(d.getValue()[0]).append('\t').append(d.getValue()[1]).append('\n');
        if (running != null) sb.append("R\t").append(running).append('\t').append(since).append('\t').append(before).append('\t').append(goal).append('\t').append(runDay).append('\n');
        return sb.toString();
    }

    /** Reads {@link #serialize()}; a damaged line is left out and the others are kept. */
    public static StudyData parse(String text) {
        StudyData d = new StudyData();
        if (text == null || !text.startsWith(MAGIC)) return d;
        Subject at = null;
        for (String line : text.split("\n")) {
            String[] p = line.split("\t", -1);
            try {
                switch (p[0]) {
                    case "remind": d.remindAt = Math.max(-1, Math.min(1439, Integer.parseInt(p[1]))); break;
                    case "goal": d.dayGoal = Math.max(15, Math.min(1080, Integer.parseInt(p[1]))); break;
                    case "E": d.exams.add(new Exam(p[1], Long.parseLong(p[2]))); break;
                    case "S": at = d.addSubject(p[1]); break;
                    case "T": {
                        if (at == null) break;
                        Topic t = new Topic(p[1]);
                        t.done = Math.max(0, Long.parseLong(p[2]));
                        t.step = Math.max(0, Integer.parseInt(p[3]));
                        t.next = Math.max(0, Long.parseLong(p[4]));
                        at.topics.add(t);
                        break;
                    }
                    case "M": d.tests.add(new Test(p[1], Long.parseLong(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4]))); break;
                    case "H": d.addSeconds(Long.parseLong(p[2]), p[1], Integer.parseInt(p[3]) * 60 + (p.length > 4 ? Math.max(0, Math.min(59, Integer.parseInt(p[4]))) : 0)); break;
                    case "D": d.days.put(Long.parseLong(p[1]), new int[]{Math.max(-1, Math.min(1679, Integer.parseInt(p[2]))), Math.max(-1, Math.min(86400, Integer.parseInt(p[3])))}); break;
                    case "R": {
                        long since = Math.max(0, Long.parseLong(p[2])), before = Math.max(0, Long.parseLong(p[3]));
                        d.running = clean(p[1]);
                        d.since = since;
                        d.before = before;
                        d.goal = p.length > 4 ? Math.max(0, Math.min(MOST_RUN, Integer.parseInt(p[4]))) : 0;
                        d.runDay = p.length > 5 ? Long.parseLong(p[5]) : -1;
                        break;
                    }
                    default: break;
                }
            } catch (RuntimeException e) {
                // this line only
            }
        }
        return d;
    }
}
