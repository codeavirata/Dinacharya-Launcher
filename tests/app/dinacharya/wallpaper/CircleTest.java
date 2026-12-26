package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Circle on the phone: what is sent, how answers are read, and that nothing private can slip into a day's numbers. */
public final class CircleTest {
    static int fails;

    static void ok(String what, boolean good) {
        System.out.println((good ? "PASS " : "FAIL ") + what);
        if (!good) fails++;
    }

    static String url, sent, auth;

    static CircleClient with(int code, String answer, String session) {
        return new CircleClient((method, u, headers, body) -> {
            if (answer == null) throw new IOException("no network");
            url = method + " " + u;
            sent = new String(body, StandardCharsets.UTF_8);
            auth = headers.get("Authorization");
            return new Http.Resp(code, answer.getBytes(StandardCharsets.UTF_8));
        }, "https://x", session, "2026-12-24");
    }

    static DayReport.Row row(int kind, int status, String sub, int minutes, int phone) {
        DayReport.Row r = new DayReport.Row();
        r.kind = kind;
        r.status = status;
        r.sub = sub;
        r.title = "Secret title";
        r.activeMs = minutes * 60000L;
        r.phoneMs = phone * 60000L;
        r.apps.add(new DayReport.App("Secret app", 1000));
        return r;
    }

    public static void main(String[] args) throws Exception {
        // a day's numbers
        DayReport r = new DayReport();
        r.day = "2026-12-24";
        r.score = 89;
        r.planKept = 91;
        r.focus = -1;
        r.rows.add(row(Routine.TASK, DayReport.KEPT, "Study", 120, 20));
        r.rows.add(row(Routine.TASK, DayReport.SKIPPED, "Study", 60, 0));
        r.rows.add(row(Routine.TASK, DayReport.KEPT, "Exercise", 45, 0));
        r.rows.add(row(Routine.TASK, DayReport.CHANGED, "Current affairs", 30, 0));
        r.rows.add(row(Routine.SLEEP, DayReport.KEPT, "", 400, 0));
        CircleClient.Day d = CircleClient.Day.of(r);
        ok("study is the time of study slots that was not lost to the phone", d.study == 130);
        ok("the score and its parts, -1 when not known", d.score == 89 && d.plan == 91 && d.focus == -1 && d.day.equals("2026-12-24"));
        List<CircleClient.Day> days = new ArrayList<>();
        days.add(d);
        days.add(CircleClient.Day.off("2026-12-23"));

        CircleClient.Answer a = with(200, "{\"ok\":true,\"kept\":2}", "abc").call("days", "days", days);
        ok("the numbers go out as they should", a.ok && a.num("kept") == 2 && url.equals("POST https://x/v1/circle/days")
                && sent.equals("{\"day\":\"2026-12-24\",\"days\":[{\"day\":\"2026-12-24\",\"score\":89,\"plan\":91,\"focus\":-1,\"study\":130},{\"day\":\"2026-12-23\",\"score\":-1,\"plan\":-1,\"focus\":-1,\"study\":0}]}"));
        ok("no slot name and no app is in them", !sent.contains("Secret"));
        ok("the session is in the header, not in the address or the body", "Bearer abc".equals(auth) && !url.contains("abc") && !sent.contains("abc"));
        with(200, "{\"ok\":true}", "").call("signin", "name", "A \"b\" \u0915", "pro", true, "none", null);
        ok("text is quoted, a missing value is left out, and no session means no header", sent.equals("{\"day\":\"2026-12-24\",\"name\":\"A \\\"b\\\" \u0915\",\"pro\":true}") && auth == null);

        // answers that say no
        a = with(400, "{\"ok\":false,\"error\":\"This circle is full.\"}", "s").call("join");
        ok("a refusal has its sentence", !a.ok && !a.network && a.error.equals("This circle is full."));
        a = with(401, "{\"ok\":false,\"error\":\"x\",\"signedOut\":true}", "s").call("state");
        ok("an ended session is told", a.signedOut && !a.ok);
        a = with(400, "{\"ok\":false,\"error\":\"x\",\"pro\":true}", "s").call("create");
        ok("and what Pro would open", a.pro && !a.gone);
        ok("no network, a broken server and nonsense are all 'could not reach'", with(200, null, "s").call("state").network && with(500, "{\"ok\":false,\"error\":\"server error\"}", "s").call("state").error.equals(CircleClient.DOWN)
                && with(200, "<html>", "s").call("state").network && !with(200, "<html>", "s").call("state").ok);

        // reading
        String state = "{\"ok\":true,\"name\":\"Asg\",\"circles\":[{\"id\":\"c1\",\"name\":\"UPSC\",\"members\":5,\"rank\":2,\"score\":89,\"ahead\":\"Kabir\",\"behind\":3,\"owner\":true,\"shareScore\":true,\"shareHours\":false,\"paused\":false},{\"name\":\"no id\"}],\"blocked\":[{\"id\":\"p\",\"name\":\"N\"}]}";
        List<CircleClient.Circle> cs = CircleClient.circles(state);
        ok("the list of circles", cs.size() == 1 && cs.get(0).rank == 2 && cs.get(0).score == 89 && cs.get(0).owner && cs.get(0).shareScore && !cs.get(0).shareHours);
        ok("nothing saved, or nonsense, is an empty list", CircleClient.circles(null).isEmpty() && CircleClient.circles("").isEmpty() && CircleClient.circles("{\"circles\":5}").isEmpty() && CircleClient.circles("[").isEmpty());
        a = with(200, "{\"ok\":true,\"people\":[{\"id\":\"p1\",\"name\":\"Kabir\",\"rank\":1,\"score\":92,\"plan\":94,\"focus\":90,\"study\":-1,\"up\":-3,\"shares\":true},{\"id\":\"p2\"}]}", "s").call("open");
        List<CircleClient.Person> ps = CircleClient.people(a, "people");
        ok("the people of a circle", ps.size() == 2 && ps.get(0).score == 92 && ps.get(0).study == -1 && ps.get(0).up == -3 && ps.get(0).shares && ps.get(1).score == -1 && ps.get(1).name.isEmpty() && !ps.get(1).shares);

        // live study
        LiveTimer t = new LiveTimer(0, 50, 10, 2);
        long m = 60000L;
        ok("a session: study, break, study, over", t.phase(-1) == LiveTimer.BEFORE && t.phase(0) == LiveTimer.STUDY && t.phase(50 * m) == LiveTimer.BREAK && t.phase(60 * m) == LiveTimer.STUDY && t.phase(110 * m) == LiveTimer.OVER && t.end() == 110 * m);
        ok("the next turn is always ahead", t.next(-5) == 0 && t.next(0) == 50 * m && t.next(50 * m) == 60 * m && t.next(60 * m) == 110 * m && t.next(200 * m) == 110 * m);
        ok("and the round", t.round(0) == 1 && t.round(59 * m) == 1 && t.round(60 * m) == 2 && t.round(500 * m) == 2);
        LiveTimer z = new LiveTimer(0, 25, 0, 3);
        boolean good = true;
        for (long at = -m; at < 80 * m; at += 7000) good &= z.phase(at) == (at < 0 ? LiveTimer.BEFORE : at < 75 * m ? LiveTimer.STUDY : LiveTimer.OVER) && (at >= 75 * m || z.next(at) > at);
        ok("without a break it never stands still", good);
        for (int[] k : new int[][]{{25, 5, 4}, {50, 10, 3}, {90, 15, 2}, {45, 0, 1}}) {
            LiveTimer x = new LiveTimer(0, k[0], k[1], k[2]);
            int turns = 0;
            long at = 0;
            while (x.phase(at) != LiveTimer.OVER && turns < 50) {
                at = x.next(at);
                turns++;
            }
            ok("a session of " + k[2] + " rounds has its turns and ends (" + turns + ")", at == x.end() && turns == 2 * k[2] - 1);
        }
        ok("clocks", LiveTimer.clock(2530).equals("42:10") && LiveTimer.clock(4685).equals("1:18:05") && LiveTimer.clock(5).equals("0:05") && LiveTimer.clock(-3).equals("0:00") && LiveTimer.length(860).equals("14h 20m") && LiveTimer.length(45).equals("45m"));
        ok("minutes left never say 0 while something runs", LiveTimer.minutesLeft(1, 0) == 1 && LiveTimer.minutesLeft(60000, 0) == 1 && LiveTimer.minutesLeft(60001, 0) == 2 && LiveTimer.minutesLeft(0, 5) == 0);
        a = with(200, "{\"ok\":true,\"shareLive\":true,\"session\":{\"by\":\"Kabir\",\"startIn\":-600,\"study\":50,\"rest\":10,\"rounds\":2,\"mine\":false},\"people\":[{\"id\":\"a\",\"today\":90},{\"id\":\"b\",\"live\":\"break\",\"secs\":60},{\"id\":\"c\",\"live\":\"study\",\"secs\":100},{\"id\":\"d\",\"live\":\"study\",\"secs\":900},{\"id\":\"e\",\"today\":10}]}", "s").call("open");
        StringBuilder order = new StringBuilder();
        for (CircleClient.Person p : CircleClient.byLive(CircleClient.people(a, "people"))) order.append(p.id);
        ok("who studies longest comes first, then breaks, then the study of today", order.toString().equals("dcbae"));
        CircleClient.Session se = CircleClient.session(a, 1000 * m);
        ok("a session counts from the phone's own clock", se != null && se.by.equals("Kabir") && !se.mine && se.timer.start == 990 * m && se.timer.phase(1000 * m) == LiveTimer.STUDY);
        ok("one that is over, or none, is null", CircleClient.session(a, 1000 * m) != null && CircleClient.session(with(200, "{\"ok\":true,\"session\":null}", "s").call("open"), 0) == null
                && CircleClient.session(with(200, "{\"ok\":true,\"session\":{\"startIn\":-9000,\"study\":25,\"rest\":5,\"rounds\":1}}", "s").call("open"), 0) == null);
        ok("friends", CircleClient.friends(1).equals("1 friend is studying now") && CircleClient.friends(3).equals("3 friends are studying now"));
        String live = new String(Files.readAllBytes(Paths.get("../app/src/main/java/app/dinacharya/wallpaper/CircleLive.java")), StandardCharsets.UTF_8);
        ok("live study never tells what is studied", !live.contains(".title") && !live.contains("\"slot\"") && !live.contains("\"title\""));

        // words
        ok("places", CircleClient.place(1).equals("You are 1st this week") && CircleClient.place(2).contains("2nd") && CircleClient.place(3).contains("3rd") && CircleClient.place(11).contains("11th") && CircleClient.place(21).equals("You are number 21 this week"));
        ok("members", CircleClient.members(1).equals("1 member") && CircleClient.members(6).equals("6 members"));
        ok("a code is found in what is typed, in a link and in what the link opens", CircleClient.code(" abcd-2345 ").equals("ABCD2345") && CircleClient.code("https://x.dev/c/ABCD2345").equals("ABCD2345") && CircleClient.code("circle/ABCD2345").equals("ABCD2345"));
        ok("and nothing else is one", CircleClient.code("ABC").isEmpty() && CircleClient.code(null).isEmpty() && CircleClient.code("circle/").isEmpty() && CircleClient.code("ABCD23456").isEmpty());
        ok("the letter of a name", CircleClient.initial("asg").equals("A") && CircleClient.initial(" *\u0915\u092c\u0940\u0930").equals("\u0915") && CircleClient.initial("").equals("?") && CircleClient.initial(null).equals("?"));

        // the session stays out of the phone's own backup
        for (String f : new String[]{"full_backup", "data_extraction"}) {
            boolean out = false;
            try (java.util.stream.Stream<java.nio.file.Path> s = Files.list(Paths.get("../app/src/main/res/xml"))) {
                for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) s::iterator) {
                    String x = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                    boolean full = x.contains("<full-backup-content>"), rules = x.contains("<data-extraction-rules>");
                    if (f.startsWith("full") ? full : rules) out = x.split("path=\"circle.xml\"", -1).length == x.split("path=\"account.xml\"", -1).length && x.contains("circle.xml");
                }
            }
            ok("circle.xml is left out of " + f, out);
        }
        String auth = new String(Files.readAllBytes(Paths.get("../app/src/main/java/app/dinacharya/wallpaper/PickerAuth.java")), StandardCharsets.UTF_8);
        String who = auth.substring(auth.indexOf("whoOnly(Context c)"), auth.indexOf("}", auth.indexOf("whoOnly(Context c)")));
        ok("the token shown to the server opens no Drive and no email", who.contains("SCOPE_PROFILE") && !who.contains("APPDATA") && !who.contains("EMAIL"));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
