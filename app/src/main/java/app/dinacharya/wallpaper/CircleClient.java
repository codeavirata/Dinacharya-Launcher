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
        /** The server is older than the app and does not know this call. */
        public boolean unknown;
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
        /** By the time studied today: my place (0 without one) and my seconds; how many lamps are lit, of how many people; the names of some who study. */
        public int place, day, live, of;
        public List<String> names = new ArrayList<>();
        public boolean owner, shareScore, shareHours, shareLive, paused;
        /** This person guides the circle, and how the days of the others stand: on plan, behind, not begun, and how many need help. */
        public boolean mentor;
        public int ok, late, none, need;
        /** The small ring of the first members: who studies now ("study", "break", "") and how much of the day is done, 0 to 100. */
        public final List<String> ringOn = new ArrayList<>();
        public final List<Integer> ringPart = new ArrayList<>();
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
        /** Seconds studied today (-1: not shared), the minute the first study began (-1), how much of it without other apps in percent (-1: not measured), the place by time, and for how many seconds the lamp is off (0: not known). */
        public int day, first = -1, clean = -1, place, off;
        /** The room this person sits in, or "". */
        public String room = "", team = "";
        /** The symbol ("" for the first letter of the name), the colour (-1: one that is made from the id) and the member ID, which comes only where names are the same. */
        public String face = "", tag = "";
        public int tint = -1;
        public boolean mentor, star;
        /** Days in a row, and the scores from Monday on (-1 for none). */
        public int run;
        public int[] week = new int[0];
        /** For a mentor: how the day stands ("ok", "behind", "none", "away", "hidden"). */
        public String state = "";
    }

    /** The numbers of one day, as they are sent. */
    public static final class Day {
        public final String day;
        public final int score, plan, focus, study;
        /** When the first slot began (a minute of the day, or -1), and the study slots as times with kept or missed: sent only to a circle that may know. */
        public int first = -1;
        public String slots = "";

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
    /** The study day, which ends at four in the morning; "" when it is not told. */
    public String studyDay = "";
    /** Minutes that this place is ahead of UTC. */
    public int zone;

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
            Http.Resp r = http.send("POST", base + "/v1/circle/" + path, h, body(day, withStudyDay(fields)).getBytes(StandardCharsets.UTF_8));
            a.text = r.text();
            a.data = MiniJson.object(a.text);
            a.ok = r.code < 400 && a.yes("ok");
            if (a.ok) return a;
            a.error = groups(a.str("error"));
            a.unknown = r.code == 404 && a.error.equals("not found");
            if (a.unknown) a.error = "This is not possible yet. Try again in a few days.";   // a server older than the app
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

    private Object[] withStudyDay(Object[] fields) {
        if (studyDay.isEmpty()) return fields;
        Object[] all = java.util.Arrays.copyOf(fields, fields.length + 4);
        all[fields.length] = "sday";
        all[fields.length + 1] = studyDay;
        all[fields.length + 2] = "tz";
        all[fields.length + 3] = zone;
        return all;
    }

    static String body(String day, Object... fields) {
        StringBuilder sb = new StringBuilder("{\"day\":").append(MiniJson.quote(day == null ? "" : day));
        for (int i = 0; i + 1 < fields.length; i += 2) {
            Object v = fields[i + 1];
            if (v == null) continue;
            sb.append(',').append(MiniJson.quote((String) fields[i])).append(':');
            value(sb, v);
        }
        return sb.append('}').toString();
    }

    private static void value(StringBuilder sb, Object v) {
        if (v instanceof Boolean || v instanceof Integer) sb.append(v);
        else if (v instanceof Day) {
            Day d = (Day) v;
            sb.append("{\"day\":").append(MiniJson.quote(d.day)).append(",\"score\":").append(d.score).append(",\"plan\":").append(d.plan)
                    .append(",\"focus\":").append(d.focus).append(",\"study\":").append(d.study);
            if (d.first >= 0) sb.append(",\"first\":").append(d.first);
            if (!d.slots.isEmpty()) sb.append(",\"slots\":").append(MiniJson.quote(d.slots));
            sb.append('}');
        } else if (v instanceof Map) {
            sb.append('{');
            String sep = "";
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                sb.append(sep).append(MiniJson.quote(String.valueOf(e.getKey()))).append(':');
                value(sb, e.getValue());
                sep = ",";
            }
            sb.append('}');
        } else if (v instanceof List) {
            sb.append('[');
            String sep = "";
            for (Object o : (List<?>) v) {
                sb.append(sep);
                value(sb, o);
                sep = ",";
            }
            sb.append(']');
        } else sb.append(MiniJson.quote(String.valueOf(v)));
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

    /** The server still says circle, as in the versions of the app before 139; here it is a study group. */
    static String groups(String s) {
        return s.replace("Circle is not open yet", "Study groups are not open yet").replace("Circle does not know", "The server does not know").replace("sign in to Circle again", "sign in again")
                .replaceAll("\\bcircles\\b", "groups").replaceAll("\\bcircle\\b", "group");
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
            c.place = (int) MiniJson.num(m, "place", 0);
            c.day = (int) MiniJson.num(m, "day", -1);
            c.live = (int) MiniJson.num(m, "live", 0);
            c.of = (int) MiniJson.num(m, "n", c.members);
            c.names = texts(m, "names");
            c.paused = Boolean.TRUE.equals(m.get("paused"));
            c.mentor = Boolean.TRUE.equals(m.get("mentor"));
            c.ok = (int) MiniJson.num(m, "ok", 0);
            c.late = (int) MiniJson.num(m, "late", 0);
            c.none = (int) MiniJson.num(m, "none", 0);
            c.need = (int) MiniJson.num(m, "need", 0);
            for (Map<String, Object> r : maps(m, "ring")) {
                c.ringOn.add(str(r, "on"));
                c.ringPart.add((int) MiniJson.num(r, "part", 0));
            }
            if (!c.id.isEmpty()) out.add(c);
        }
        return out;
    }

    /** The people in an "open" answer ("people"), or the blocked ones in a "state" answer ("blocked"). */
    public static List<Person> people(Answer a, String key) {
        List<Person> out = new ArrayList<>();
        for (Map<String, Object> m : maps(a.data, key)) out.add(person(m));
        return out;
    }

    /** How the people look who were read while the app runs: most answers tell only the id and the name. */
    private static final Map<String, Person> LOOKS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Gives a person the symbol, the colour and the ID that were read before. */
    static Person look(Person p) {
        Person was = LOOKS.get(p.id);
        if (was == null) return p;
        p.face = was.face;
        p.tint = was.tint;
        p.tag = was.tag;
        return p;
    }

    /** "7K4 P2M" is read more easily than "7K4P2M". */
    public static String spaced(String tag) {
        return tag == null || tag.length() != 6 ? "" : tag.substring(0, 3) + " " + tag.substring(3);
    }

    /** A member ID in what was typed, or "". */
    public static String tag(String typed) {
        String t = typed == null ? "" : typed.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        return t.length() == 6 ? t : "";
    }

    static Person person(Map<String, Object> m) {
            Person p = new Person();
            p.id = str(m, "id");
            p.name = str(m, "name");
            if (m.containsKey("owner") || m.containsKey("face")) {   // from the answers that tell all of a person
                p.face = str(m, "face");
                p.tag = str(m, "tag");
                p.tint = (int) MiniJson.num(m, "tint", -1);
                if (LOOKS.size() > 3000) LOOKS.clear();
                LOOKS.put(p.id, p);
            } else look(p);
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
            p.day = (int) MiniJson.num(m, "day", p.today * 60);
            p.first = (int) MiniJson.num(m, "first", -1);
            p.clean = (int) MiniJson.num(m, "clean", -1);
            p.place = (int) MiniJson.num(m, "place", 0);
            p.off = (int) MiniJson.num(m, "off", 0);
            p.room = str(m, "room");
            p.team = str(m, "team");
            p.mentor = Boolean.TRUE.equals(m.get("mentor"));
            p.star = Boolean.TRUE.equals(m.get("star"));
            p.run = (int) MiniJson.num(m, "run", 0);
            p.state = str(m, "st");
            p.week = ints(m, "w");
            return p;
    }

    static int[] ints(Map<String, Object> m, String k) {
        Object l = m.get(k);
        if (!(l instanceof List)) return new int[0];
        int[] out = new int[((List<?>) l).size()];
        for (int i = 0; i < out.length; i++) {
            Object o = ((List<?>) l).get(i);
            out[i] = o instanceof Number ? ((Number) o).intValue() : 0;
        }
        return out;
    }

    static List<String> texts(Map<String, Object> m, String k) {
        List<String> out = new ArrayList<>();
        Object l = m.get(k);
        if (l instanceof List) for (Object o : (List<?>) l) if (o instanceof String) out.add((String) o);
        return out;
    }

    static boolean yes(Map<String, Object> m, String k) {
        return Boolean.TRUE.equals(m.get(k));
    }

    static int num(Map<String, Object> m, String k) {
        return (int) MiniJson.num(m, k, 0);
    }

    /** Everything of an "open" answer that is asked for more than once. */
    public static final class Open {
        public final Answer data;
        /** The people in the ranking, and the mentors, who are in none. */
        public final List<Person> people = new ArrayList<>(), mentors = new ArrayList<>();
        public Person me;
        public final boolean owner, boss, mentor;
        /** People who study or rest and let nobody here see who they are. */
        public final int hidden, hiddenRest;
        public final int[] hours;
        /** The mark of the last short answer; sent back, the server needs to say only that nothing has changed. */
        public String mark = "";
        /** When this was read: the clocks of those who study go on from here. */
        public long at = System.currentTimeMillis();

        public Open(Answer a) {
            data = a;
            for (Person p : CircleClient.people(a, "people")) {
                (p.mentor ? mentors : people).add(p);
                if (p.me) me = p;
            }
            mentors.sort((x, y) -> x.owner == y.owner ? 0 : x.owner ? -1 : 1);   // the owner speaks for the circle
            owner = a.yes("owner");
            boss = a.yes("boss");
            mentor = a.yes("mentor");
            hidden = a.num("hidden");
            hiddenRest = a.num("hiddenRest");
            hours = ints(a.data, "hours");
        }

        public Person find(String id) {
            for (Person p : people) if (p.id.equals(id)) return p;
            for (Person p : mentors) if (p.id.equals(id)) return p;
            return null;
        }

        public int studying() {
            int n = hidden;
            for (Person p : people) if ("study".equals(p.live)) n++;
            return n;
        }

        /** Who studies now is asked more often than the rest: the short answer is written into this one. */
        public void live(Answer now) {
            mark = now.str("sig");
            if (now.yes("same")) return;   // only the clock went on
            at = System.currentTimeMillis();
            Map<String, Person> by = new HashMap<>();
            for (Person p : CircleClient.people(now, "people")) by.put(p.id, p);
            for (List<Person> l : new List[]{people, mentors}) for (Person p : l) {
                Person n = by.get(p.id);
                p.live = n == null ? "" : n.live;
                p.secs = n == null ? 0 : n.secs;
                p.room = n == null ? "" : n.room;
                if (n == null) continue;
                p.today = n.today;
                p.day = n.day;
                p.first = n.first;
                p.clean = n.clean;
                p.place = n.place;
                p.off = n.off;
            }
        }

        public String teamName(String team) {
            for (Map<String, Object> t : maps(data.data, "teams")) if (str(t, "id").equals(team)) return str(t, "name");
            return "";
        }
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

    /** One place of a list: my team and my friends first, then whoever has studied longest. */
    public static List<Person> nearFirst(List<Person> people, String team) {
        List<Person> out = byLive(people);
        out.sort((a, b) -> near(b, team) - near(a, team));   // the order within each is kept
        return out;
    }

    private static int near(Person p, String team) {
        return p.star || !team.isEmpty() && team.equals(p.team) ? 1 : 0;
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
