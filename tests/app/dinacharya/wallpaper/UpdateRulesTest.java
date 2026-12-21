package app.dinacharya.wallpaper;

/** The timing of update checks and offers. Run by tests/run-core-tests.sh. */
public final class UpdateRulesTest {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (!ok) {
            fails++;
            System.out.println("FAIL " + what);
        }
    }

    public static void main(String[] args) {
        long T = 1_800_000_000_000L;
        long H = 3600_000L, D = 24 * H;
        UpdateRules.State s = new UpdateRules.State();

        // never looked: look now
        check(UpdateRules.checkDue(s, T), "first look is due");
        s.lastCheck = T;
        check(!UpdateRules.checkDue(s, T + 5 * H), "no second look inside 6 hours");
        check(UpdateRules.checkDue(s, T + 6 * H), "a look after 6 hours");
        check(UpdateRules.checkDue(s, T - H), "a look recorded in the future (clock set back) is old");

        // kind
        check(UpdateRules.kind(0) == UpdateRules.FLEXIBLE && UpdateRules.kind(4) == UpdateRules.FLEXIBLE, "normal updates are flexible");
        check(UpdateRules.kind(5) == UpdateRules.IMMEDIATE, "critical update is immediate");

        // asking: once in 2 days, 3 times a version
        check(UpdateRules.askDue(s, T, 131, 0), "first offer is due");
        UpdateRules.asked(s, T, 131);
        check(!UpdateRules.askDue(s, T + D, 131, 0), "no offer inside 2 days");
        check(UpdateRules.askDue(s, T + 2 * D, 131, 0), "offer after 2 days");
        UpdateRules.asked(s, T + 2 * D, 131);
        UpdateRules.asked(s, T + 4 * D, 131);
        check(s.askedCount == 3, "three offers counted");
        check(!UpdateRules.askDue(s, T + 40 * D, 131, 0), "no fourth offer for the same version");
        check(UpdateRules.askDue(s, T + 40 * D, 132, 0), "a newer version is offered again");
        UpdateRules.asked(s, T + 40 * D, 132);
        check(s.askedVersion == 132 && s.askedCount == 1, "count starts again for a newer version");
        check(UpdateRules.askDue(s, T + 40 * D, 132, 5), "a critical update is offered every time");
        check(UpdateRules.askDue(s, T + 40 * D, 131, 5), "a critical update ignores the limit");
        s.lastAsk = T + 100 * D;
        check(UpdateRules.askDue(s, T, 140, 0), "an offer recorded in the future is old");

        // finishing
        check(UpdateRules.finishNow(true, false, false), "finish when downloaded and quiet");
        check(!UpdateRules.finishNow(true, true, false), "never during Monk mode");
        check(!UpdateRules.finishNow(true, false, true), "never during an alarm");
        check(!UpdateRules.finishNow(false, false, false), "nothing to finish");

        // saved state
        UpdateRules.State a = new UpdateRules.State();
        a.lastCheck = T; a.lastAsk = T + 1; a.askedVersion = 131; a.askedCount = 2; a.result = UpdateRules.R_DOWNLOADED;
        UpdateRules.State b = UpdateRules.State.parse(a.serialize());
        check(b.lastCheck == T && b.lastAsk == T + 1 && b.askedVersion == 131 && b.askedCount == 2 && b.result == UpdateRules.R_DOWNLOADED, "round trip");
        check(UpdateRules.State.parse(null).lastCheck == 0, "no save: fresh");
        check(UpdateRules.State.parse("junk").lastCheck == 0, "junk: fresh");
        check(UpdateRules.State.parse("DINAUPD1\tx\t1\t1\t1\t1").lastCheck == 0, "bad number: fresh");
        check(UpdateRules.State.parse("DINAUPD1\t5\t1\t1\t1\t99").result == UpdateRules.R_NONE, "unknown result: none");

        // labels
        check("Up to date".equals(UpdateRules.label(UpdateRules.R_CURRENT)), "label current");
        check("Check now".equals(UpdateRules.label(UpdateRules.R_NONE)), "label none");

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
    }
}
