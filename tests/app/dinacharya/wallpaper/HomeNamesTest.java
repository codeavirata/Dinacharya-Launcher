package app.dinacharya.wallpaper;

import java.time.LocalDate;

/** The names on the minimalist home screen: what is saved, renaming, places without an app, the room they get, and the day off that shows them. */
public final class HomeNamesTest {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (!ok) {
            fails++;
            System.out.println("FAIL " + what);
        }
    }

    public static void main(String[] args) {
        String chat = AppKey.make("com.chat", "com.chat.Main", 0), mail = AppKey.make("com.mail", "com.mail.Main", 10);

        LauncherConfig c = LauncherConfig.parse(new LauncherConfig().serialize());
        check(c.homeCount == 4 && c.homeAlign == LauncherConfig.ALIGN_LEFT && !c.homeReady, "four names on the left to begin with");
        for (LauncherConfig.HomeApp h : c.homeApps) check(h.key.isEmpty(), "no app yet");
        check(!new LauncherConfig().serialize().contains("home") && !new LauncherConfig().serialize().contains("\nH\t"), "nothing is written until something is chosen");

        check(c.setHomeApp(0, chat, "Chat") && c.setHomeApp(7, mail, "Mail") && c.setHomeApp(2, AppKey.CAMERA, "Camera"), "apps and actions are taken");
        check(!c.setHomeApp(8, chat, "x") && !c.setHomeApp(-1, chat, "x") && !c.setHomeApp(1, "rubbish", "x"), "no such place, no such app");
        check(c.homeReady, "a pick by hand stops the first filling");
        check(c.renameHomeApp(0, "  My\tchat\n ") && c.homeApps[0].name.equals("My chat"), "a name is cleaned: " + c.homeApps[0].name);
        check(!c.renameHomeApp(1, "x"), "an empty place has no name");
        c.homeCount = 8;
        c.homeAlign = LauncherConfig.ALIGN_RIGHT;
        LauncherConfig d = LauncherConfig.parse(c.serialize());
        check(d.homeCount == 8 && d.homeAlign == 2 && d.homeReady, "number and position come back");
        check(d.homeApps[0].key.equals(chat) && d.homeApps[0].name.equals("My chat") && d.homeApps[0].label.equals("Chat"), "app, name and own name come back");
        check(d.homeApps[7].key.equals(mail) && d.homeApps[2].key.equals(AppKey.CAMERA) && d.homeApps[1].key.isEmpty(), "each in its place");
        check(d.serialize().equals(c.serialize()), "saved the same again");

        d.setHomeApp(0, mail, "Mail");
        check(d.homeApps[0].name.isEmpty(), "another app does not keep the old one's name");
        d.renameHomeApp(0, "Post");
        d.renameHomeApp(0, "");
        check(d.homeApps[0].name.isEmpty() && d.homeApps[0].key.equals(mail), "an empty name brings its own back");
        d.forget(mail);
        check(d.homeApps[0].key.isEmpty() && d.homeApps[7].key.isEmpty() && d.homeApps[2].key.equals(AppKey.CAMERA), "an app that was removed leaves every place");
        d.setHomeApp(2, "", "");
        check(d.homeApps[2].key.isEmpty() && LauncherConfig.parse(d.serialize()).homeReady, "a place can be emptied, and stays empty");

        String long1 = LauncherConfig.cleanName("abcdefghijklmnopqrstuvw\uD83D\uDE00zz");
        check(long1.equals("abcdefghijklmnopqrstuvw"), "a long name is not cut inside an emoji: " + long1.length());
        LauncherConfig bad = LauncherConfig.parse(c.serialize().replace("homeCount=8", "homeCount=99").replace("homeAlign=2", "homeAlign=x") + "H\t9\t" + chat + "\nH\t1\nH\t1\tnope\n");
        check(bad.homeCount == 8 && bad.homeAlign == 0 && bad.homeApps[1].key.isEmpty(), "damaged lines do no harm");
        check(bad.swipeLeft.equals(c.swipeLeft), "the rest of the settings is untouched");

        // room: n names never need more than there is, whatever the screen
        for (int room = 40; room <= 1400; room += 7) for (int n = 1; n <= 8; n++) {
            int row = LauncherConfig.homeRow(room, 90, n, 48, 60);
            check(row >= 1 && row <= 60 && row * n <= Math.max(room, n), "fits: room " + room + " n " + n + " row " + row);
            if (room >= 48 * n) check(row >= 48, "a finger's room when there is any: room " + room + " n " + n + " row " + row);
        }
        check(LauncherConfig.homeRow(600, 90, 4, 48, 60) == 60, "few names are roomy");

        // a day off: on from the moment it is taken, also when planning is put off; over when the day is planned again, ended, or past
        Routine r = Routine.sample();
        LocalDate day = LocalDate.of(2026, 12, 23);
        AlarmState st = new AlarmState();
        check(!quiet(r, st, 100), "an ordinary day shows the routine");
        DayOff.start(r, st, day, 100, 1000);
        check(quiet(r, st, 100) && quiet(r, st, 999), "a day off shows the minimalist home until the day ends");
        check(!quiet(r, st, 1000), "the routine is back when the next day begins");
        DayOff.planLater(st, 500);
        check(quiet(r, st, 400) && quiet(r, st, 600), "Later: still minimalist, before and after it asks again");
        Routine other = Routine.sample();
        for (Routine.Block b : other.blocks) if (b.kind != Routine.SLEEP) { b.mins += 5; break; }
        check(!quiet(other, st, 600), "a new plan brings the routine back at once");
        DayOff.end(st);
        check(!quiet(r, st, 600), "so does going back to the schedule");

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }

    private static boolean quiet(Routine r, AlarmState st, long now) {
        return AppMode.quietHome(AppMode.ROUTINE, DayOff.pending(r, st, now));
    }
}
