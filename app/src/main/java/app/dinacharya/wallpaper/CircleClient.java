package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Talks to the server about circles (server/src/circle.js). Every call returns an {@link Answer}; none throws. Uses no Android classes.
 */
public final class CircleClient {
    public static final String DOWN = "Could not reach the server. Check your connection and try again.";

    /** One answer. When {@link #ok} is false, {@link #error} is a sentence to show. */
    public static final class Answer {
        public boolean ok;
        /** The server was not reached, so nothing is known. */
        public boolean network;
        /** The session has ended: sign in again. */
        public boolean signedOut;
        /** This person is not in that circle any more. */
        public boolean gone;
        /** Pro would allow it. */
        public boolean pro;
        /** The account is new here and has to give a name. */
        public boolean needName;
        public String error = "";
        public String text = "";
        public Map<String, Object> data = Collections.emptyMap();

        public String str(String k) {
            return CircleClient.str(data, k);
        }

        public boolean yes(String k) {
            return Boolean.TRUE.equals(data.get(k));
        }

        public int num(String k) {
            return (int) MiniJson.num(data, k, 0);
        }
    }

    /** One circle in the list of a person's circles. */
    public static final class Circle {
        public String id, name, ahead;
        public int members, rank, score, behind;
        /** How many others are studying live now, when the list was read. */
        public int studying;
        public boolean owner, shareScore, shareHours, shareLive, paused;
    }

    /** One person in a circle. */
    public static final class Person {
        public String id, name;
        public boolean me, owner, shares, paused;
        /** Place in the week, or 0 without a score; the average score, plan and focus, or -1; minutes of study, or -1 when not shared; the change from last week. */
        public int rank, score, plan, focus, study, up;
        /** Live study: "study", "break" or "", for how many seconds, and the minutes of study today. */
        public String live = "";
        public int secs, today;
    }

    /** The numbers of one day, as they are sent. */
    public static final class Day {
        public final String day;
        public final int score, plan, focus, study;

        public Day(String day, int score, int plan, int focus, int study) {
            this.day = day;
            this.score = score;
            this.plan = plan;
            this.focus = focus;
            this.study = study;
        }

        /** A day that does not count: no routine ran. */
        public static Day off(String day) {
            return new Day(day, -1, -1, -1, 0);
        }

        /** What a day's report gives: its score, and the time that went to study slots. No slot name, time or app is read out of it. */
        public static Day of(DayReport r) {
            long study = 0;
            for (DayReport.Row row : r.rows) {
                if (row.kind != Routine.TASK || row.status == DayReport.SKIPPED) continue;
                int t = Looks.type(row.kind, row.sub);
                if (t == Looks.STUDY || t == Looks.AFFAIRS) study += row.devotedMs();
            }
            return new Day(r.day, part(r.score), part(r.planKept), part(r.focus), (int) Math.min(1440, Math.max(0, study / 60000L)));
        }

        private static int part(int v) {
            return v < 0 ? -1 : Math.min(100, v);
        }
    }

    private final Http http;
    private final String base, session, day;

    /** {@code session} is "" when nobody is signed in; {@code day} is the day it is for this person ("2026-12-24"). */
    public CircleClient(Http http, String base, String session, String day) {
        this.http = http;
        this.base = base;
        this.session = session == null ? "" : session;
        this.day = day;
    }

    /** One call. {@code fields} are names and values in turn: text, a whole number, a boolean, or a list of {@link Day}. */
    public Answer call(String path, Object... fields) {
        Answer a = new Answer();
        try {
            Map<String, String> h = new HashMap<>();
            h.put("Content-Type", "application/json");
            if (!session.isEmpty()) h.put("Authorization", "Bearer " + session);
            Http.Resp r = http.send("POST", base + "/v1/circle/" + path, h, body(day, fields).getBytes(StandardCharsets.UTF_8));
            a.text = r.text();
            a.data = MiniJson.object(a.text);
            a.ok = r.code < 400 && a.yes("ok");
            if (a.ok) return a;
            a.error = a.str("error");
            a.signedOut = a.yes("signedOut");
            a.gone = a.yes("gone");
            a.pro = a.yes("pro");
            a.needName = "name".equals(a.str("need"));
            if (a.error.isEmpty() || r.code == 500) {
                a.network = true;
                a.error = DOWN;
            }
        } catch (IOException | RuntimeException e) {
            a.ok = false;
            a.network = true;
            a.error = DOWN;
        }
        return a;
    }

    static String body(String day, Object... fields) {
        StringBuilder sb = new StringBuilder("{\"day\":").append(MiniJson.quote(day == null ? "" : day));
        for (int i = 0; i + 1 < fields.length; i += 2) {
            Object v = fields[i + 1];
            if (v == null) continue;
            sb.append(',').append(MiniJson.quote((String) fields[i])).append(':');
            if (v instanceof Boolean || v instanceof Integer) sb.append(v);
            else if (v instanceof List) {
                sb.append('[');
                String sep = "";
                for (Object o : (List<?>) v) {
                    Day d = (Day) o;
                    sb.append(sep).append("{\"day\":").append(MiniJson.quote(d.day)).append(",\"score\":").append(d.score).append(",\"plan\":").append(d.plan)
                            .append(",\"focus\":").append(d.focus).append(",\"study\":").append(d.study).append('}');
                    sep = ",";
                }
                sb.append(']');
            } else sb.append(MiniJson.quote(String.valueOf(v)));
        }
        return sb.append('}').toString();
    }

    // ------------------------------------------------------------------ reading answers

    static String str(Map<String, Object> m, String k) {
        String s = MiniJson.str(m, k);
        return s == null ? "" : s;
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> maps(Map<String, Object> m, String k) {
        List<Map<String, Object>> out = new ArrayList<>();
        Object l = m.get(k);
        if (l instanceof List) for (Object o : (List<Object>) l) if (o instanceof Map) out.add((Map<String, Object>) o);
        return out;
    }

    /** The circles in the text of a "state" answer (also one that was saved); empty for anything else. */
    public static List<Circle> circles(String state) {
        List<Circle> out = new ArrayList<>();
        for (Map<String, Object> m : maps(MiniJson.object(state == null ? "" : state), "circles")) {
            Circle c = new Circle();
            c.id = str(m, "id");
            c.name = str(m, "name");
            c.ahead = str(m, "ahead");
            c.members = (int) MiniJson.num(m, "members", 0);
            c.rank = (int) MiniJson.num(m, "rank", 0);
            c.score = (int) MiniJson.num(m, "score", -1);
            c.behind = (int) MiniJson.num(m, "behind", 0);
            c.owner = Boolean.TRUE.equals(m.get("owner"));
            c.shareScore = Boolean.TRUE.equals(m.get("shareScore"));
            c.shareHours = Boolean.TRUE.equals(m.get("shareHours"));
            c.shareLive = Boolean.TRUE.equals(m.get("shareLive"));
            c.studying = (int) MiniJson.num(m, "studying", 0);
            c.paused = Boolean.TRUE.equals(m.get("paused"));
            if (!c.id.isEmpty()) out.add(c);
        }
        return out;
    }

    /** The people in an "open" answer ("people"), or the blocked ones in a "state" answer ("blocked"). */
    public static List<Person> people(Answer a, String key) {
        List<Person> out = new ArrayList<>();
        for (Map<String, Object> m : maps(a.data, key)) {
            Person p = new Person();
            p.id = str(m, "id");
            p.name = str(m, "name");
            p.me = Boolean.TRUE.equals(m.get("me"));
            p.owner = Boolean.TRUE.equals(m.get("owner"));
            p.shares = Boolean.TRUE.equals(m.get("shares"));
            p.paused = Boolean.TRUE.equals(m.get("paused"));
            p.rank = (int) MiniJson.num(m, "rank", 0);
            p.score = (int) MiniJson.num(m, "score", -1);
            p.plan = (int) MiniJson.num(m, "plan", -1);
            p.focus = (int) MiniJson.num(m, "focus", -1);
            p.study = (int) MiniJson.num(m, "study", -1);
            p.up = (int) MiniJson.num(m, "up", 0);
            p.live = str(m, "live");
            p.secs = (int) MiniJson.num(m, "secs", 0);
            p.today = (int) MiniJson.num(m, "today", 0);
            out.add(p);
        }
        return out;
    }

    /** A session a circle studies together. */
    public static final class Session {
        public String by;
        public boolean mine;
        public LiveTimer timer;
    }

    /** The session in an "open" answer, or null. The server says in how many seconds it begins, so a phone whose clock is wrong is right here too. */
    @SuppressWarnings("unchecked")
    public static Session session(Answer a, long now) {
        Object o = a.data.get("session");
        if (!(o instanceof Map)) return null;
        Map<String, Object> m = (Map<String, Object>) o;
        Session s = new Session();
        s.by = str(m, "by");
        s.mine = Boolean.TRUE.equals(m.get("mine"));
        s.timer = new LiveTimer(now + (long) MiniJson.num(m, "startIn", 0) * 1000L, (int) MiniJson.num(m, "study", 50), (int) MiniJson.num(m, "rest", 10), (int) MiniJson.num(m, "rounds", 1));
        return s.timer.phase(now) == LiveTimer.OVER ? null : s;
    }

    /** The people of a circle as the live page shows them: studying first, the longest on top, then breaks, then the rest by their study today. */
    public static List<Person> byLive(List<Person> people) {
        List<Person> out = new ArrayList<>(people);
        out.sort((a, b) -> {
            int x = order(a), y = order(b);
            if (x != y) return x - y;
            return x < 2 ? b.secs - a.secs : b.today - a.today;
        });
        return out;
    }

    private static int order(Person p) {
        return "study".equals(p.live) ? 0 : "break".equals(p.live) ? 1 : 2;
    }

    // ------------------------------------------------------------------ words

    public static String friends(int n) {
        return n == 1 ? "1 friend is studying now" : n + " friends are studying now";
    }

    /** "You are 2nd this week"; the languages have a sentence of their own for each form. */
    public static String place(int rank) {
        if (rank == 1) return "You are 1st this week";
        if (rank == 2) return "You are 2nd this week";
        if (rank == 3) return "You are 3rd this week";
        return rank <= 20 ? "You are " + rank + "th this week" : "You are number " + rank + " this week";
    }

    public static String members(int n) {
        return n == 1 ? "1 member" : n + " members";
    }

    /** The code of a circle in what was typed or in a link; "" when there is none. */
    public static String code(String typed) {
        if (typed == null) return "";
        String t = typed.trim();
        int cut = t.lastIndexOf('/');
        if (cut >= 0) t = t.substring(cut + 1);
        t = t.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        return t.length() == 8 ? t : "";
    }

    /** The first letter of a name, for its round mark. */
    public static String initial(String name) {
        for (int i = 0; name != null && i < name.length(); ) {
            int cp = name.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) return new String(Character.toChars(cp)).toUpperCase(java.util.Locale.ROOT);
            i += Character.charCount(cp);
        }
        return "?";
    }
}
