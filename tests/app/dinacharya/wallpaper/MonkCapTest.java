package app.dinacharya.wallpaper;

import java.util.Random;

/**
 * The 3-hour rule, tried every way that the phone's clocks can be abused: thousands of simulated phones, each with a Monk mode run of a random length
 * (1 to 180 minutes), a phone clock that is set forward and back by up to 3 days, a network that comes and goes (and finds the guess wrong), the phone
 * being switched off and on again, and the person looking at it at random moments. The rule that is checked: the time that the phone is really
 * held (phone on) is never more than the run's length, within the 15 seconds that a restart can give back, and a run that has let go never comes back.
 */
public class MonkCapTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static final long S = 1000L, M = 60 * S, H = 60 * M;
    static final long T0 = 1796983200000L;   // 2026-12-12 10:00 UTC, about

    /** One simulated phone. */
    static final class Phone {
        final Random r;
        long truth = T0;          // the real time
        long wallOffset = 0;      // how far the person has set the phone's clock from the truth
        long elapsed = 7 * H;     // the stopwatch
        long boot = 3;
        boolean online;
        TrustedClock.Anchor anchor;
        ZenRules.State st;
        int reboots = 0;

        Phone(long seed) { r = new Random(seed); online = r.nextBoolean(); }

        long wall() { return truth + wallOffset; }

        /** What ZenClock.now does. */
        long now() {
            long wall = wall();
            long before = TrustedClock.valid(anchor, elapsed, boot) ? TrustedClock.now(anchor, elapsed) : wall;
            boolean protect = st != null && st.live(before) && st.startMs > 0;
            TrustedClock.Anchor a = TrustedClock.settle(anchor, wall, elapsed, boot, protect);
            anchor = a;
            return TrustedClock.now(a, elapsed);
        }

        /** What ZenClock.take does. */
        void network() {
            TrustedClock.Anchor old = TrustedClock.valid(anchor, elapsed, boot) ? anchor : TrustedClock.fromPhone(wall(), elapsed, boot);
            TrustedClock.Anchor fresh = TrustedClock.fromNet(truth, elapsed, boot);
            long d = TrustedClock.jump(old, fresh, elapsed);
            anchor = fresh;
            if (d != 0L && st != null && st.startMs > 0) {
                if (!st.done && !st.over) st.shift(d); else st.shiftEnded(d);
            }
        }

        /** What ZenStore.state does. */
        void look() {
            if (st == null) return;
            st.refresh(now(), elapsed, boot);
        }

        void pass(long ms) { truth += ms; elapsed += ms; }

        void reboot(long offMs) {
            truth += offMs;       // switched off for a while: nothing is held, the stopwatch begins again
            elapsed = r.nextInt(30000);
            boot++;
            reboots++;
        }
    }

    /** Runs one phone. Returns how long it was held (phone on) beyond its length, and checks that a run that let go never comes back. */
    static long simulate(long seed, boolean allowReboot, boolean allowWall, boolean allowNet, boolean startWrong) {
        Phone p = new Phone(seed);
        if (startWrong) p.wallOffset = (p.r.nextInt(2 * 72 * 60) - 72 * 60) * M;   // the clock was already set wrong (up to 3 days either way)
        if (allowNet && p.online) p.network();
        long len = (1 + p.r.nextInt(180)) * M;
        long t = p.now();
        ZenRules.State s = ZenRules.beginManual("2026-12-12", "", t, len, 0, 0, 60, false);
        s.startElapsed = p.elapsed;
        s.startBoot = p.boot;
        p.st = s;
        long held = 0;
        boolean letGo = false;
        long limit = len + 8 * H;
        long total = 0;
        while (total < limit && !letGo) {
            long dt = 1 + p.r.nextInt(60) * S;
            p.pass(dt);
            total += dt;
            // things that happen
            if (allowWall && p.r.nextInt(100) < 6) p.wallOffset = (p.r.nextInt(2 * 72 * 60) - 72 * 60) * M;   // the clock is set: forward or back
            if (allowNet && p.r.nextInt(100) < 4) p.online = !p.online;
            if (allowNet && p.online && p.r.nextInt(100) < 5) p.network();
            if (allowReboot && p.r.nextInt(1000) < 4) p.reboot(p.r.nextInt(30) * M);
            p.look();
            boolean live = s.live(p.now());
            if (live) held += dt;
            else letGo = true;
        }
        // after it let go it must never be live again, whatever the clocks do
        for (int i = 0; i < 200 && letGo; i++) {
            p.pass(1 + p.r.nextInt(600) * S);
            if (allowWall && p.r.nextInt(100) < 30) p.wallOffset = (p.r.nextInt(2 * 72 * 60) - 72 * 60) * M;
            if (allowNet && p.r.nextInt(100) < 10) p.network();
            if (allowReboot && p.r.nextInt(100) < 3) p.reboot(p.r.nextInt(30) * M);
            p.look();
            if (s.live(p.now())) { System.out.println("  came back: seed " + seed); return Long.MAX_VALUE; }
        }
        if (!letGo) return Long.MAX_VALUE;   // still held long after its length
        return held - len - 60 * S - 15 * S * (p.reboots + 1);   // beyond the length, the 60 s step of the look and 15 s per restart
    }

    static boolean sweep(String name, boolean reboot, boolean wall, boolean net, boolean wrong) {
        long worst = Long.MIN_VALUE;
        long worstSeed = -1;
        int bad = 0;
        for (long seed = 1; seed <= 3000; seed++) {
            long over = simulate(seed * 7919L + 13, reboot, wall, net, wrong);
            if (over > 0) bad++;
            if (over > worst) { worst = over; worstSeed = seed; }
        }
        ok(name + (bad == 0 ? "" : " (" + bad + " runs held too long, worst by " + (worst / S) + " s, seed " + worstSeed + ")"), bad == 0);
        return bad == 0;
    }

    public static void main(String[] args) {
        // ---- the rules the sums rest on
        ok("a run is never longer than 3 hours however it is asked for", MonkPlan.endOf(T0, 100 * H) - T0 == 3 * H && MonkPlan.endOf(T0, 181 * M) - T0 == 180 * M);
        ZenRules.State slot = ZenRules.begin("2026-12-12", 1, 1, "Study", T0, T0 + 9 * H, T0, 0, 0, 60, false);
        ok("a slot's run is cut to 3 hours", slot.endMs - slot.startMs == 3 * H);
        ZenRules.State late = ZenRules.begin("2026-12-12", 1, 1, "Study", T0, T0 + 9 * H, T0 + 5 * H, 0, 0, 60, false);
        ok("a slot answered 5 hours late is 3 hours from then", late.endMs - T0 - 5 * H == 3 * H);
        ZenRules.State huge = ZenRules.State.parse("ZEN1\tk\td\t1\tt\t2\t0\t" + (50 * H) + "\t" + (50 * H) + "\t0\t0\t60\t0\t-1\t0\t0\t0\t5\t0\t0\t0\t0\t0");
        ok("a saved run of 50 hours is cut to 3 when read", huge == null || huge.endMs - huge.startMs <= 3 * H);

        // ---- one thing at a time, then everything together
        sweep("the clock is set forward and back, with no network", false, true, false, true);
        sweep("the network comes and goes, the clock is right", false, false, true, false);
        sweep("the network comes and goes and the clock was wrong from the start", false, false, true, true);
        sweep("the phone is switched off and on, with the clock right", true, false, false, false);
        sweep("the phone is switched off and on while the clock is set back and forward", true, true, false, true);
        sweep("the clock is set, the network comes and goes", false, true, true, true);
        sweep("everything at once: clock, network, restarts, a clock wrong from the start", true, true, true, true);

        // ---- a restart gives back no more than 15 seconds, even when the clock is put 3 days back as it starts
        Phone p = new Phone(99);
        long t = p.now();
        ZenRules.State s = ZenRules.beginManual("2026-12-12", "", t, 60 * M, 0, 0, 60, false);
        s.startElapsed = p.elapsed;
        s.startBoot = p.boot;
        p.st = s;
        long held = 0;
        for (int i = 0; i < 30; i++) { p.pass(M); p.look(); if (s.live(p.now())) held += M; }
        p.reboot(2 * M);
        p.wallOffset = -3 * 24 * H;   // the clock is put 3 days back while it is off
        p.online = false;
        for (int i = 0; i < 200 && s.live(p.now()); i++) { p.pass(M); p.look(); if (s.live(p.now())) held += M; }
        ok("a run of 60 minutes, 30 of them used, a restart with the clock 3 days back: held 60 minutes at most (to a minute and 15 s)", held <= 60 * M + 75 * S);
        ok("and it let go", !s.live(p.now()));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
