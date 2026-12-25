package app.dinacharya.wallpaper;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The sums behind the Circle screens: hours in common, places, teams, what a day is sent as, and a lighter day. */
public class CircleRulesTest {
    static int fails = 0;

    static void ok(String what, boolean good) {
        System.out.println((good ? "PASS " : "FAIL ") + what);
        if (!good) fails++;
    }

    static DayReport.Row row(int kind, String sub, int status, long start, int mins) {
        DayReport.Row r = new DayReport.Row();
        r.kind = kind;
        r.sub = sub;
        r.status = status;
        r.startMs = start;
        r.endMs = start + mins * 60000L;
        r.title = "Secret";
        return r;
    }

    static CircleClient.Person person(String team, int score, String live, int today) {
        CircleClient.Person p = new CircleClient.Person();
        p.id = "p" + score;
        p.name = "P" + score;
        p.team = team;
        p.score = score;
        p.live = live;
        p.today = today;
        return p;
    }

    public static void main(String[] args) {
        ok("spans", CircleRules.span(25).equals("25 min") && CircleRules.span(78).equals("1h 18m") && CircleRules.span(185).equals("3h 05m") && CircleRules.span(-4).equals("0 min") && CircleRules.span(60).equals("1h 00m"));
        ok("places", CircleRules.nth(1).equals("1st") && CircleRules.nth(2).equals("2nd") && CircleRules.nth(3).equals("3rd") && CircleRules.nth(4).equals("4th") && CircleRules.nth(11).equals("11th") && CircleRules.nth(13).equals("13th") && CircleRules.nth(24).equals("24th") && CircleRules.nth(101).equals("101st") && CircleRules.nth(112).equals("112th"));

        // what a day is sent as
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        long day = java.time.LocalDate.of(2026, 12, 24).atStartOfDay(ist).toInstant().toEpochMilli(), h = 3600000L;
        DayReport r = new DayReport();
        r.rows.add(row(Routine.SLEEP, "", DayReport.KEPT, day - h, 360));
        r.rows.add(row(Routine.PERSONAL, "Yoga", DayReport.KEPT, day + 5 * h + 40 * 60000L, 30));
        r.rows.add(row(Routine.TASK, "Study", DayReport.KEPT, day + 7 * h, 120));
        r.rows.add(row(Routine.TASK, "Study", DayReport.SKIPPED, day + 11 * h + h / 2, 90));
        r.rows.add(row(Routine.TASK, "Yoga", DayReport.KEPT, day + 14 * h, 30));
        r.rows.add(row(Routine.TASK, "Current affairs", DayReport.UPCOMING, day + 19 * h, 60));
        ok("when a day begins", CircleRules.first(r, ist) == 340 && CircleRules.first(new DayReport(), ist) == -1);
        ok("which study slots were kept, as times only", CircleRules.slots(r, ist).equals("420:1,690:0,1140:2") && !CircleRules.slots(r, ist).contains("Secret"));
        CircleClient.Day d = CircleClient.Day.of(r);
        d.first = 340;
        d.slots = "420:1";
        String body = CircleClient.body("2026-12-24", "days", Arrays.asList(d), "run", 4, "people", Arrays.asList("a", "b\""), "none", null);
        ok("the body holds lists of days and of words", body.contains("\"first\":340,\"slots\":\"420:1\"") && body.contains("\"people\":[\"a\",\"b\\\"\"]") && body.contains("\"run\":4") && !body.contains("none") && MiniJson.object(body).size() == 4);
        ok("days in a row", CircleRules.run(80, Arrays.asList(70, 61, -1, 90, 40, 90)) == 4 && CircleRules.run(-1, Arrays.asList(70, 61)) == 2 && CircleRules.run(30, new ArrayList<>()) == 0);

        // hours in common
        List<int[][]> who = new ArrayList<>();
        who.add(CircleRules.parse("420-570,660-780,840-930,1140-1230"));
        who.add(CircleRules.parse("360-540,600-780,1110-1260"));
        who.add(CircleRules.parse("480-600,900-1020,1140-1260"));
        who.add(CircleRules.parse("600-750,960-1080,1140-1230"));
        who.add(CircleRules.parse("390-480,1020-1110,1140-1290"));
        who.add(CircleRules.parse("540-660,1260-1350"));
        List<CircleRules.Window> best = CircleRules.best(who, 30, 0, 3);
        ok("the best time suits the most people", best.get(0).from == 1140 && best.get(0).to == 1230 && best.get(0).who.size() == 5);
        ok("the others do not run into it", best.size() == 3 && best.get(1).to <= 1140 | best.get(1).from >= 1230 && best.get(1).who.size() == 3);
        ok("nothing before now", CircleRules.best(who, 30, 1200, 3).get(0).from == 1200 && CircleRules.best(who, 30, 1300, 3).isEmpty());
        ok("one alone has nobody to meet", CircleRules.best(who.subList(0, 1), 30, 0, 3).isEmpty() && CircleRules.best(new ArrayList<>(), 30, 0, 3).isEmpty());
        ok("broken hours are left out", CircleRules.parse("x,5-,60-30,60-90").length == 1 && CircleRules.parse(null).length == 0);

        // among many
        List<Integer> s = Arrays.asList(45, 84, 84, 97, 100, -1, 30);
        int low = CircleRules.low(s);
        int[] n = CircleRules.spread(s, low, 12);
        int sum = 0;
        for (int v : n) sum += v;
        ok("everyone with a score is counted once", low == 30 && sum == 6 && n[CircleRules.bin(84, low, 12)] == 2 && CircleRules.bin(100, low, 12) == 11 && CircleRules.bin(0, low, 12) == 0 && CircleRules.low(Arrays.asList(90, 80)) == 45);
        List<CircleClient.Person> people = new ArrayList<>(Arrays.asList(person("0", 90, "study", 0), person("0", 71, "", 50), person("1", 60, "break", 0), person("", 99, "", 0), person("1", -1, "", 0)));
        ok("the average of a team", CircleRules.teams(people).get("0") == 81 && CircleRules.teams(people).get("1") == 60 && CircleRules.teams(people).size() == 2);
        ok("what a line of the ring says", CircleRules.state(people.get(0)) == CircleRules.NOW && CircleRules.state(people.get(1)) == CircleRules.EARLIER && CircleRules.state(people.get(2)) == CircleRules.REST && CircleRules.state(people.get(3)) == CircleRules.NOT);
        people.get(3).star = true;
        ok("my team and my friends come first", CircleClient.nearFirst(people, "1").get(0).score == 60 && CircleClient.nearFirst(people, "").get(0).score == 99);

        // a lighter day
        Routine m = new Routine();
        for (int i = 0; i < 6; i++) {
            Routine.Block b = new Routine.Block(Routine.TASK, "S" + i, 60);
            b.sub = "Study";
            b.src = i;
            m.blocks.add(b);
        }
        List<Routine.Slot> slots = m.compute().slots;
        ok("a lighter day leaves out the last slots and keeps more than half", CircleRules.lighter(slots).equals(Arrays.asList(5, 4, 3)) || CircleRules.lighter(slots).equals(Arrays.asList(5, 4)));
        ok("hours of a day are one piece when slots follow each other", CircleRules.spans(slots).split(",").length == 1);
        String whole = CircleRules.spans(slots);
        m.blocks.get(5).skipped = true;
        ok("a slot that was taken off is no study", !CircleRules.spans(m.compute().slots).equals(whole));
        ok("one slot stays", CircleRules.lighter(slots.subList(0, 1)).isEmpty());

        // an open circle
        CircleClient.Answer a = new CircleClient.Answer();
        a.data = MiniJson.object("{\"ok\":true,\"hidden\":2,\"hours\":[60,120],\"boss\":true,\"teams\":[{\"id\":\"0\",\"name\":\"Ganga\"}],\"people\":[{\"id\":\"a\",\"name\":\"A\",\"me\":true,\"w\":[80,90]},{\"id\":\"b\",\"name\":\"B\",\"live\":\"study\",\"secs\":60},{\"id\":\"m\",\"name\":\"M\",\"mentor\":true}]}");
        CircleClient.Open o = new CircleClient.Open(a);
        ok("mentors stand apart from the ranking", o.people.size() == 2 && o.mentors.size() == 1 && o.me.id.equals("a") && o.boss && !o.owner && o.studying() == 3 && o.teamName("0").equals("Ganga") && o.hours[1] == 120 && o.me.week[1] == 90);
        CircleClient.Answer now = new CircleClient.Answer();
        now.data = MiniJson.object("{\"people\":[{\"id\":\"a\",\"live\":\"break\",\"secs\":5,\"today\":9}]}");
        o.live(now);
        ok("who studies now is brought up to date", o.me.live.equals("break") && o.me.today == 9 && o.find("b").live.isEmpty());

        ok("ready-made words", CircleRules.said("well").equals("Well done") && CircleRules.said("x").isEmpty());
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
