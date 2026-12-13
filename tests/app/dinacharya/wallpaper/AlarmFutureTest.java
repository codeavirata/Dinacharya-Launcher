package app.dinacharya.wallpaper;

/** The last alarm that rang cannot be later than now: a clock that was set forward must not make the alarm system skip the alarms before it. */
public class AlarmFutureTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static final long M = 60000L, H = 60 * M;
    static final long NOW = 1797000000000L;

    public static void main(String[] args) {
        AlarmState s = new AlarmState();
        s.lastFired = NOW - H;
        ok("an alarm that rang an hour ago is left alone", !s.fixFuture(NOW) && s.lastFired == NOW - H);
        s.lastFired = NOW + M;
        ok("a minute ahead is within the slack", !s.fixFuture(NOW) && s.lastFired == NOW + M);
        s.lastFired = NOW + 3 * M;
        ok("3 minutes ahead is a mistake of the clock: brought back to now", s.fixFuture(NOW) && s.lastFired == NOW);
        s.lastFired = NOW + 14 * H;
        ok("an alarm of tonight that rang early (the clock was set forward) no longer skips today's alarms", s.fixFuture(NOW) && s.lastFired == NOW);
        s.lastFired = 0L;
        ok("nothing rang yet: nothing to fix", !s.fixFuture(NOW));

        // what the scheduler does with it: the next alarm is looked for after max(now, lastFired)
        s.lastFired = NOW + 14 * H;
        s.fixFuture(NOW);
        ok("the search starts at now", Math.max(NOW, s.lastFired) == NOW);

        // it is saved and read back as it is
        AlarmState back = AlarmState.parse(s.serialize());
        ok("the corrected value is what is saved", back != null && back.lastFired == NOW);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
