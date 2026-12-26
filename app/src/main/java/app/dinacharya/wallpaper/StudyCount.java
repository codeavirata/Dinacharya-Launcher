package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the study groups are told about a person's time: one number of seconds for each group and day. Which subjects count in a group is chosen and
 * kept on this phone; the server never hears the name of a subject.
 */
final class StudyCount {
    private static final int DAYS_BACK = 10;

    private StudyCount() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("circle", Context.MODE_PRIVATE);
    }

    /** The subjects that count in a group; empty for all of them. */
    static List<String> subjects(Context c, String group) {
        List<String> out = new ArrayList<>();
        for (String s : p(c).getString("cnt_" + group, "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    static void choose(Context c, String group, List<String> subjects) {
        p(c).edit().putString("cnt_" + group, String.join("\n", subjects)).apply();
    }

    private static boolean has(List<String> in, String s) {
        for (String x : in) if (x.equalsIgnoreCase(s)) return true;
        return false;
    }

    /** The seconds of a day, without the stretch that runs now: that one the server adds while it lasts. */
    private static int seconds(StudyData d, long day, List<String> only) {
        int n = 0;
        if (only.isEmpty()) n = d.seconds(day, null);
        else for (String s : only) n += d.seconds(day, s);
        if (d.running != null && runDay(d) == day && d.before >= 60000 && (only.isEmpty() || has(only, d.running))) n += (int) (d.before / 1000);
        return Math.min(86400, n);
    }

    static long runDay(StudyData d) {
        return d.runDay >= 0 ? d.runDay : StudyStore.today();
    }

    /** The subject a slot of the routine is about: one whose name is in the slot's, or the slot's own name. It stays on this phone. */
    static String subjectOf(StudyData d, SlotNow s) {
        String t = s.title == null ? "" : s.title.trim(), low = t.toLowerCase(java.util.Locale.ROOT);
        for (String n : d.names()) if (!n.isEmpty() && low.contains(n.toLowerCase(java.util.Locale.ROOT))) return n;
        return t;
    }

    /** What is sent with a call. */
    static Map<String, Object> study(Context c) {
        StudyData d = StudyStore.load(c);
        List<CircleClient.Circle> groups = CircleStore.circles(c);
        Map<String, List<String>> only = new LinkedHashMap<>();
        for (CircleClient.Circle g : groups) {
            List<String> s = subjects(c, g.id);
            if (!s.isEmpty()) only.put(g.id, s);
        }
        List<Object> days = new ArrayList<>();
        long today = StudyStore.today();
        for (long day = today - DAYS_BACK; day <= today; day++) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("day", LocalDate.ofEpochDay(day).toString());
            m.put("all", seconds(d, day, java.util.Collections.emptyList()));
            m.put("first", d.first(day));
            m.put("away", d.away(day));
            if (!only.isEmpty()) {
                Map<String, Object> in = new LinkedHashMap<>();
                for (Map.Entry<String, List<String>> e : only.entrySet()) in.put(e.getKey(), seconds(d, day, e.getValue()));
                m.put("in", in);
            }
            days.add(m);
        }
        List<Object> hush = new ArrayList<>();
        if (d.running != null) for (Map.Entry<String, List<String>> e : only.entrySet()) if (!has(e.getValue(), d.running)) hush.add(e.getKey());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("days", days);
        out.put("hush", hush);
        return out;
    }

    /** Seconds studied from one day to another, with the run that goes on: what a person sees about themselves. */
    static int mine(StudyData d, long from, long to) {
        int n = 0;
        for (long day = from; day <= to; day++) n += d.seconds(day, null);
        if (d.running != null && runDay(d) >= from && runDay(d) <= to) n += (int) (d.shown(System.currentTimeMillis()) / 1000);
        return n;
    }

    static int mine(StudyData d, long day, String subject) {
        return d.seconds(day, subject) + (d.running != null && d.running.equalsIgnoreCase(subject) && runDay(d) == day ? (int) (d.shown(System.currentTimeMillis()) / 1000) : 0);
    }

    /** In the ranking by exam. */
    static boolean exam(Context c) {
        return p(c).getBoolean("exam_on", false);
    }

    static void setExam(Context c, boolean on) {
        p(c).edit().putBoolean("exam_on", on).apply();
    }

    /** Whether anybody may see any of it; without that nothing is sent. */
    static boolean wanted(Context c) {
        if (!CircleStore.signedIn(c)) return false;
        if (exam(c)) return true;
        for (CircleClient.Circle g : CircleStore.circles(c)) if (g.shareHours) return true;
        return false;
    }
}
