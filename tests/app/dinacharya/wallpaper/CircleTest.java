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
        String who = auth.substring(auth.indexOf("whoOnly()"), auth.indexOf("}", auth.indexOf("whoOnly()")));
        ok("the token shown to the server opens no Drive and no email", who.contains("SCOPE_PROFILE") && !who.contains("APPDATA") && !who.contains("EMAIL"));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
