package app.dinacharya.wallpaper;

public final class StudyDataTest {
    static int fails;

    static void ok(String what, boolean good) {
        if (!good) {
            fails++;
            System.out.println("FAIL " + what);
        }
    }

    public static void main(String[] x) {
        long d = 20800;
        StudyData s = new StudyData();
        s.exams.add(new StudyData.Exam("Mains", d + 200));
        s.exams.add(new StudyData.Exam("Prelims", d + 90));
        s.exams.add(new StudyData.Exam("Old one", d - 3));
        ok("the next exam is the nearest one that is not over", s.next(d).name.equals("Prelims") && s.next(d + 90).name.equals("Prelims") && s.next(d + 91).name.equals("Mains") && s.next(d + 201) == null);

        StudyData.Subject p = s.addSubject(" Polity ");
        ok("a subject once, whatever its capitals", s.addSubject("POLITY") == p && s.subjects.size() == 1 && s.addSubject("  ") == null);
        ok("topics from lines, each once", StudyData.addTopics(p, "Preamble\nRights\n\nrights\nParliament") == 3 && StudyData.addTopics(p, "Courts, Rights") == 1 && p.topics.size() == 4);
        ok("numbers and bullets in front are not part of a topic", StudyData.topicsIn("1. Preamble\n2) Rights (Part III)\n - Duties\n\u2022 Parliament\niv. Judiciary\na) Panchayats\n3.2 Emergency,").toString()
                .equals("[Preamble, Rights (Part III), Duties, Parliament, Judiciary, Panchayats, 3.2 Emergency]"));
        ok("one pasted line is a list, brackets stay together", StudyData.topicsIn("Indus Valley, Vedic Age (Early, Later), Mauryas").toString().equals("[Indus Valley, Vedic Age (Early, Later), Mauryas]"));
        ok("a comma in a line of many stays", StudyData.topicsIn("Climate, soil and crops\nRivers").size() == 2);
        String longLine = "Making of the Constitution; Preamble; Fundamental Rights; Directive Principles; Fundamental Duties; Union Executive; Parliament; Supreme Court";
        ok("a long line among others is divided too", StudyData.topicsIn("Unit 1\n" + longLine).size() == 9);
        ok("nothing gives nothing", StudyData.topicsIn(null).isEmpty() && StudyData.topicsIn(" \n , ;\n").isEmpty());
        ok("a year or a word in front stays", StudyData.topicsIn("1857 revolt\nA new age\nI and II world wars").toString().equals("[1857 revolt, A new age, I and II world wars]"));
        ok("only what is new", StudyData.fresh(p, StudyData.topicsIn("RIGHTS\nNew one")).toString().equals("[New one]"));
        StudyData.Topic t = p.topics.get(0);
        StudyData.done(t, true, d);
        ok("finished: the first revision is tomorrow", s.due(d).isEmpty() && s.due(d + 1).size() == 1 && s.nextDue(d) == d + 1);
        StudyData.revised(t, d + 1);
        ok("second on day 3", t.next == d + 3);
        StudyData.revised(t, d + 3);
        ok("third on day 7", t.next == d + 7);
        StudyData.revised(t, d + 7);
        ok("fourth on day 21", t.next == d + 21);
        StudyData.revised(t, d + 21);
        ok("then none", t.next == 0 && s.due(d + 500).isEmpty() && s.nextDue(d) == -1);
        StudyData.done(t, true, d);
        StudyData.revised(t, d + 5);
        ok("revised late: the gap is kept", t.next == d + 7);
        StudyData.later(t, d + 7);
        ok("not today: tomorrow", s.due(d + 7).isEmpty() && s.due(d + 8).size() == 1);
        StudyData.done(p.topics.get(1), true, d);
        ok("the longest waiting first", s.due(d + 9).get(0).topic == p.topics.get(1));
        ok("progress", s.progress()[0] == 2 && s.progress()[1] == 4);
        StudyData.done(t, false, d);
        ok("not finished after all", !t.isDone() && s.progress()[0] == 1);

        long now = 1_800_000_000_000L, m = 60000;
        s.start("Polity", 0, now);
        s.pause(now + 10 * m);
        ok("a pause does not count", s.paused() && s.shown(now + 30 * m) == 10 * m);
        s.resume(now + 30 * m);
        ok("and goes on after it", s.shown(now + 35 * m) == 15 * m);
        ok("counted for the day", s.finish(now + 45 * m, d) == 25 && s.minutes(d, d) == 25 && s.running == null);
        s.start("History", 0, now);
        ok("a forgotten timer stops at four hours", s.finish(now + 900 * m, d) == 240 && s.bySubject(d, d).get(0).getKey().equals("History"));
        s.start("History", 0, now);
        ok("less than a minute counts nothing", s.finish(now + 30000, d) == 0 && s.minutes(d, d) == 265);
        s.start("History", 50, now);
        s.pause(now + 20 * m);
        ok("no end while it is paused", s.endsAt() == 0 && !s.over(now + 900 * m));
        s.resume(now + 30 * m);
        ok("50 minutes end 10 minutes later after a pause of 10", s.endsAt() == now + 60 * m && !s.over(now + 59 * m) && s.over(now + 60 * m) && s.shown(now + 90 * m) == 50 * m);
        s.finish(now + 90 * m, d + 1);
        ok("and count 50", s.minutes(d + 1, d + 1) == 50 && s.goal == 0);
        ok("subjects to choose from", s.names().size() == 2 && s.names().get(0).equals("Polity") && s.names().get(1).equals("History"));

        s.addTime(d - 1, "History", 10);
        s.addTime(d - 2, "History", 10);
        ok("days in a row", s.streak(d) == 4 - (s.minutes(d + 1, d + 1) > 0 ? 1 : 0) && s.streak(d + 1) == 4 && s.streak(d + 2) == 4 && s.streak(d + 3) == 0);
        s.rename(p, "Indian Polity");
        ok("a new name keeps the time", s.names().get(0).equals("Indian Polity") && s.names().size() == 2 && s.minutes(d, d) == 265);

        s.tests.add(new StudyData.Test("Mock 2", d + 5, 110.5, 200));
        s.tests.add(new StudyData.Test("Mock 1", d, 90, 200));
        ok("tests by day, in percent", s.testsByDay().get(0).name.equals("Mock 1") && s.testsByDay().get(1).percent() == 55 && new StudyData.Test("", 0, 5, 0).percent() == 0
                && new StudyData.Test("", 0, -20, 100).percent() == 0);
        s.start("Pol\tity\n", 0, now);
        s.remindAt = -1;
        StudyData.done(t, true, d);
        String text = s.serialize();
        StudyData b = StudyData.parse(text);
        ok("saved and read back the same", b.serialize().equals(text) && b.running.equals("Pol ity") && b.since == now && b.remindAt == -1);
        ok("nothing or rubbish: empty", StudyData.parse(null).subjects.isEmpty() && StudyData.parse("hello").exams.isEmpty());
        ok("one damaged line does not spoil the others", StudyData.parse("DINASTUDY1\nE\tA\tx\nE\tB\t5\nT\tlost\t1\t1\t1\nS\nM\t1\nS\tC\n").exams.size() == 1
                && StudyData.parse("DINASTUDY1\nE\tA\tx\nS\nS\tC\n").subjects.size() == 1);
        {
            StudyData q = new StudyData();
            q.start("Polity", 0, now);
            q.runDay = d;
            q.began(d, 348);
            q.began(d, 600);
            q.finish(now + 25 * m + 36000, d);
            q.start("polity", 0, now);
            q.finish(now + 61000, d);
            q.addAway(d, 30);
            q.addAway(d, 12);
            StudyData r = StudyData.parse(q.serialize());
            ok("seconds are kept", r.seconds(d, "POLITY") == 25 * 60 + 36 + 61 && r.seconds(d, null) == 1597 && r.minutes(d, d) == 26);
            ok("when the day began and how long other apps were open", r.first(d) == 348 && r.away(d) == 42 && r.first(d + 1) == -1 && r.away(d + 1) == -1);
            r.addAway(d, -1);
            r.addAway(d, 5);
            ok("a stretch that was not measured makes the day not measured", r.away(d) == -1);
            ok("an older file is read", StudyData.parse("DINASTUDY1\nH\tHistory\t" + d + "\t10\nR\tHistory\t5\t0\t0\n").seconds(d, "History") == 600 && StudyData.parse("DINASTUDY1\nR\tHistory\t5\t0\t0\n").runDay == -1);
            q.start("Maths", 50, now);
            q.runDay = d;
            ok("the day a run began on is kept", StudyData.parse(q.serialize()).runDay == d);
            LiveTimer lt = new LiveTimer(0, 50, 10, 2);
            ok("a room counts its study, not its breaks", lt.studied(0, 110 * m) == 100 * m && lt.studied(40 * m, 65 * m) == 15 * m && lt.studied(50 * m, 60 * m) == 0);
        }
        s.addTime(d - 500, "Old", 5);
        s.addTime(d, "New", 5);
        ok("old minutes go", s.minutes(d - 600, d - 400) == 0);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
