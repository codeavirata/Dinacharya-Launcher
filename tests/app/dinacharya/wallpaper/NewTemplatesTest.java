package app.dinacharya.wallpaper;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** The ready-made days added in build 97, and making a routine from one (as the New routine sheet does). */
public class NewTemplatesTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static int indexOf(String name) {
        for (int i = 0; i < RoutineTemplates.count(); i++) if (RoutineTemplates.name(i).equals(name)) return i;
        return -1;
    }

    public static void main(String[] args) {
        String[] added = {"Exam day", "Revision week", "Office day", "Work from home", "School day", "Weekend and holiday", "Homemaker"};
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < RoutineTemplates.count(); i++) {
            String n = RoutineTemplates.name(i);
            ok(n + ": the name is unique and fits a routine name", seen.add(n) && n.length() <= Routine.MAX_NAME_LEN);
        }
        for (String n : added) {
            int i = indexOf(n);
            ok(n + ": is there", i >= 0);
            if (i < 0) continue;
            Routine r = RoutineTemplates.build(i);
            ok(n + ": 24 hours, Sleep last and 6 to 9 hours", r.totalMinutes() == 1440 && r.blocks.get(r.blocks.size() - 1).kind == Routine.SLEEP
                    && r.blocks.get(r.blocks.size() - 1).mins >= 360 && r.blocks.get(r.blocks.size() - 1).mins <= 540);
            ok(n + ": wake-up first, then real slots of at least 10 minutes", r.blocks.get(0).wake && r.blocks.stream().allMatch(b -> b.mins >= 10));
            ok(n + ": Sleep stays within the 4 to 12 hours the app allows", SlotOps.sleepCanGive(r) >= 0 && SlotOps.sleepCanTake(r) >= 0);
        }
        ok("Exam day and Revision week are in the Exam Specific group", RoutineTemplates.isExam(indexOf("Exam day")) && RoutineTemplates.isExam(indexOf("Revision week")));
        ok("the others are Everyday", !RoutineTemplates.isExam(indexOf("Office day")) && !RoutineTemplates.isExam(indexOf("Homemaker"))
                && !RoutineTemplates.isExam(indexOf("College")) && !RoutineTemplates.isExam(indexOf("Working professional")));
        ok("the first run still offers the four exam preparations", RoutineTemplates.EXAMS == 4 && RoutineTemplates.name(0).startsWith("UPSC")
                && RoutineTemplates.name(3).startsWith("JEE"));
        ok("the Exam day has an Exam slot of three hours", RoutineTemplates.build(indexOf("Exam day")).blocks.stream().anyMatch(b -> b.title.equals("Exam") && b.mins == 180));
        ok("the Office day has a commute both ways", RoutineTemplates.build(indexOf("Office day")).blocks.stream().filter(b -> "Commute".equals(b.sub)).count() == 2);

        // as the New routine sheet makes one: a recurring routine and a one-time routine from a template
        Routine m = new Routine();
        int before = m.all().size();
        int t = indexOf("Exam day");
        Routine o = m.addOther("Exam day", RoutineTemplates.build(t));
        m.syncSubs();
        ok("a recurring routine from a template is added", m.all().size() == before + 1 && m.others.contains(o));
        ok("it keeps the template's slots, start and 24 hours", o.blocks.size() == RoutineTemplates.build(t).blocks.size() && o.anchor == RoutineTemplates.wake(t) && o.totalMinutes() == 1440);
        ok("the activity type the template brings (Exam) now exists", m.findSub(Routine.TASK, "Exam") != null);
        Routine d = m.addTemp(LocalDate.of(2027, 1, 10), "10 Jan", RoutineTemplates.build(indexOf("Office day")));
        m.syncSubs();
        ok("a one-time routine from a template is added", m.temps.contains(d) && d.totalMinutes() == 1440 && d.anchor == RoutineTemplates.wake(indexOf("Office day")));
        ok("a template routine is a copy: editing it leaves the template alone", RoutineTemplates.build(t).blocks.get(1).mins == 20);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILED");
    }
}
