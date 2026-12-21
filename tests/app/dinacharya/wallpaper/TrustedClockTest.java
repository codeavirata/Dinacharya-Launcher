package app.dinacharya.wallpaper;

/**
 * The clock that Monk mode goes by: a phone clock set forward or back changes nothing, the network corrects a wrong guess and moves a run that is
 * going by the same amount, a restart of the phone is handled, a finished run never comes back, and the answer of a time server is read right.
 */
public class TrustedClockTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static final long S = 1000L, M = 60 * S, H = 60 * M;
    // 2026-12-12 10:00 UTC, about
    static final long T0 = 1796983200000L;

    /** A phone: its own clock (can be set), its stopwatch (cannot), and which start it is on. */
    static final class Phone {
        long wall = T0, elapsed = 5 * H, boot = 7;
        void pass(long ms) { wall += ms; elapsed += ms; }
        void setClock(long newWall) { wall = newWall; }   // the person changes the clock: the stopwatch is not touched
        void restart() { boot++; elapsed = 0L; }
    }

    public static void main(String[] args) {
        Phone p = new Phone();

        // ---- the anchor and the stopwatch
        TrustedClock.Anchor a = TrustedClock.settle(null, p.wall, p.elapsed, p.boot, false);
        ok("with nothing known, the phone's clock is the first guess", TrustedClock.now(a, p.elapsed) == T0 && !a.net);
        p.pass(10 * M);
        ok("time moves with the stopwatch", TrustedClock.now(a, p.elapsed) == T0 + 10 * M);
        p.setClock(T0 - 5 * H);
        ok("the clock set 5 hours back changes nothing", TrustedClock.now(TrustedClock.settle(a, p.wall, p.elapsed, p.boot, true), p.elapsed) == T0 + 10 * M);
        p.setClock(T0 + 9 * H);
        ok("the clock set 9 hours forward changes nothing", TrustedClock.now(TrustedClock.settle(a, p.wall, p.elapsed, p.boot, true), p.elapsed) == T0 + 10 * M);

        // ---- nothing to protect: a wrong clock that is put right is followed again
        TrustedClock.Anchor idle = TrustedClock.settle(a, p.wall, p.elapsed, p.boot, false);
        ok("with nothing held, a guess follows the phone again when it is far off", idle != a && TrustedClock.now(idle, p.elapsed) == p.wall);
        p.setClock(T0 + 10 * M + 30 * S);
        TrustedClock.Anchor near = TrustedClock.settle(a, p.wall, p.elapsed, p.boot, false);
        ok("a small difference is not followed", near == a);

        // ---- the network is never replaced by the phone's clock
        Phone q = new Phone();
        TrustedClock.Anchor net = TrustedClock.fromNet(T0 + 3 * M, q.elapsed, q.boot);
        q.pass(H);
        q.setClock(T0 - 30 * H);
        ok("a network reading is kept even with nothing held", TrustedClock.settle(net, q.wall, q.elapsed, q.boot, false) == net);
        ok("and it counts on by the stopwatch", TrustedClock.now(net, q.elapsed) == T0 + 3 * M + H);

        // ---- a restart of the phone
        Phone r = new Phone();
        TrustedClock.Anchor before = TrustedClock.fromNet(T0, r.elapsed, r.boot);
        r.pass(30 * M);
        r.restart();
        ok("after a restart the old anchor is no use", !TrustedClock.valid(before, r.elapsed, r.boot));
        TrustedClock.Anchor again = TrustedClock.settle(before, r.wall, r.elapsed, r.boot, true);
        ok("after a restart the phone's clock is the guess until the network answers", !again.net && TrustedClock.now(again, r.elapsed) == r.wall);
        Phone r2 = new Phone();
        TrustedClock.Anchor old2 = TrustedClock.fromNet(T0, 3 * H, r2.boot);
        r2.boot = r2.boot + 1;
        r2.elapsed = 4 * H;   // the stopwatch is higher than before, but it is another start of the phone
        ok("a new start is known by the count of starts, not by the stopwatch", !TrustedClock.valid(old2, r2.elapsed, r2.boot));
        ok("a stopwatch that went back means an anchor that is no use", !TrustedClock.valid(TrustedClock.fromNet(T0, 9 * H, 1), 2 * H, 1));

        // ---- when to ask the network again
        Phone s = new Phone();
        TrustedClock.Anchor f = TrustedClock.fromNet(T0, s.elapsed, s.boot);
        ok("a fresh network reading is not asked for again", !TrustedClock.stale(f, s.elapsed, s.boot));
        s.pass(31 * M);
        ok("after 30 minutes it is asked for again", TrustedClock.stale(f, s.elapsed, s.boot));
        ok("a guess from the phone is always asked for", TrustedClock.stale(TrustedClock.fromPhone(T0, s.elapsed, s.boot), s.elapsed, s.boot));
        ok("nothing known is asked for", TrustedClock.stale(null, 1, 1));

        // ---- the network corrects a wrong guess
        Phone w = new Phone();
        TrustedClock.Anchor guess = TrustedClock.fromPhone(w.wall, w.elapsed, w.boot);   // the phone's clock was 3 hours wrong when it started
        w.pass(20 * M);
        TrustedClock.Anchor right = TrustedClock.fromNet(T0 + 3 * H + 20 * M, w.elapsed, w.boot);
        ok("the network found the guess 3 hours late: the jump is 3 hours", TrustedClock.jump(guess, right, w.elapsed) == 3 * H);
        TrustedClock.Anchor tiny = TrustedClock.fromNet(T0 + 20 * M + 800, w.elapsed, w.boot);
        ok("under 2 seconds is noise, not a jump", TrustedClock.jump(guess, tiny, w.elapsed) == 0L);
        TrustedClock.Anchor earlier = TrustedClock.fromNet(T0 + 20 * M - 4 * H, w.elapsed, w.boot);
        ok("a jump back is negative", TrustedClock.jump(guess, earlier, w.elapsed) == -4 * H);
        ok("a reading before November 2023 is not believed", !TrustedClock.plausible(1600000000000L) && TrustedClock.plausible(T0));

        // ---- the reported bug: finish a run, put the phone's clock back, and it must not come back
        Phone u = new Phone();
        TrustedClock.Anchor an = TrustedClock.fromNet(T0, u.elapsed, u.boot);
        ZenRules.State run = ZenRules.beginManual("2026-12-12", "", T0, 30 * M, 0, 0, 60, false);
        u.pass(29 * M);
        long now = TrustedClock.now(an, u.elapsed);
        ok("a run that is going is live", run.live(now) && !run.markOver(now));
        u.pass(2 * M);
        u.setClock(T0 - 2 * H);   // the clock is put back, as in the test
        now = TrustedClock.now(TrustedClock.settle(an, u.wall, u.elapsed, u.boot, true), u.elapsed);
        ok("the run ended at 30 minutes by the trusted clock though the phone's clock says it is before the start", now >= run.endMs && run.markOver(now) && run.over);
        ok("a finished run is not live and is waiting to be seen", !run.live(now) && run.ended(now));
        ok("a finished run does not come back when the clock is put further back", !run.live(run.startMs - 5 * H) && run.ended(run.startMs - 5 * H));
        ZenRules.State saved = ZenRules.State.parse(run.serialize());
        ok("a finished run stays finished after a restart of the app", saved != null && saved.over && !saved.live(0L));

        // ---- the clock set forward must not end a run early
        Phone v = new Phone();
        TrustedClock.Anchor an2 = TrustedClock.fromNet(T0, v.elapsed, v.boot);
        ZenRules.State run2 = ZenRules.beginManual("2026-12-12", "", T0, H, 0, 0, 60, false);
        v.pass(10 * M);
        v.setClock(T0 + 5 * H);
        long n2 = TrustedClock.now(TrustedClock.settle(an2, v.wall, v.elapsed, v.boot, true), v.elapsed);
        ok("the clock set 5 hours forward does not end a run of an hour", run2.live(n2) && !run2.markOver(n2) && run2.endMs - n2 == 50 * M);

        // ---- a run moved by the network keeps the time it had left
        ZenRules.State run3 = ZenRules.beginManual("2026-12-12", "", T0, H, 0, 0, 60, false);
        long left = run3.endMs - (T0 + 10 * M);
        run3.shift(3 * H);
        ok("a run moved 3 hours keeps its length", run3.endMs - run3.startMs == H && run3.slotEndMs == run3.endMs);
        ok("and the time left, counted by the new clock", run3.endMs - (T0 + 3 * H + 10 * M) == left);
        ZenRules.State run4 = ZenRules.beginManual("2026-12-12", "", T0, H, 0, 0, 60, false);
        run4.shift(0L);
        ok("a move of nothing changes nothing", run4.startMs == T0);

        // ---- the other part of the app moved the run: the screen takes the times
        ZenRules.State shown = ZenRules.beginManual("2026-12-12", "", T0, H, 0, 0, 60, false);
        ZenRules.State moved = ZenRules.State.parse(shown.serialize());
        moved.shift(2 * H);
        shown.distractions = 4;
        shown.adopt(moved);
        ok("the screen takes the moved times and keeps its own count", shown.endMs == T0 + 3 * H && shown.startMs == T0 + 2 * H && shown.distractions == 4);
        ZenRules.State other = ZenRules.beginManual("2026-12-12", "", T0 + 5, H, 0, 0, 60, false);
        long keep = shown.endMs;
        shown.adopt(other);
        ok("the times of another run are not taken", shown.endMs == keep);

        // ---- the safety release: a run never lasts more than its own length from now
        ZenRules.State odd = ZenRules.beginManual("2026-12-12", "", T0, 2 * H, 0, 0, 60, false);
        ok("a run is not cut while its time left is within its length", !odd.cap(T0 + 10 * M));
        long wrongNow = T0 - 40 * H;   // after a restart with no network the phone's clock was put 40 hours back: the guess is wrong
        ok("a run that seems to last for days is cut to its own length from now", odd.cap(wrongNow) && odd.endMs == wrongNow + 2 * H
                && odd.endMs - odd.startMs == 2 * H && odd.live(wrongNow) && !odd.live(wrongNow + 2 * H));
        ok("the cut never lengthens a run", TrustedClock.capEnd(T0, T0 + H, T0 + 10 * M) == T0 + H && TrustedClock.capEnd(T0, T0 + H, T0 + 2 * H) == T0 + H);
        ZenRules.State fin = ZenRules.beginManual("2026-12-12", "", T0, H, 0, 0, 60, false);
        fin.done = true;
        ok("a run that was seen to the end is not cut", !fin.cap(T0 - 30 * H));
        ok("a run with no length is left alone", TrustedClock.capEnd(T0, T0, T0) == T0);

        // ---- a run that is stuck (written by a clock that was wrong, as in the report): it must let go
        long day = 24 * H;
        ZenRules.State stuck = ZenRules.beginManual("2026-12-11", "", T0 + day, H, 0, 0, 60, false);   // began "tomorrow" by a clock set forward
        ok("a run that begins a day in the future is not real", stuck.fromFuture(T0) && stuck.over && !stuck.live(T0) && stuck.ended(T0));
        ZenRules.State soon = ZenRules.beginManual("2026-12-11", "", T0 + 2 * M, H, 0, 0, 60, false);
        ok("a run that began 2 minutes ahead of the trusted clock is left alone", !soon.fromFuture(T0) && !soon.over);
        ZenRules.State seen = ZenRules.beginManual("2026-12-11", "", T0 + day, H, 0, 0, 60, false);
        seen.done = true;
        ok("a run that was already seen is not touched", !seen.fromFuture(T0));

        ZenRules.State sw = ZenRules.beginManual("2026-12-11", "", T0, 30 * M, 0, 0, 60, false);
        sw.startElapsed = 5 * H;
        sw.startBoot = 7L;
        ok("the stopwatch alone does not end a run before its length", !sw.stopwatchOver(5 * H + 29 * M, 7L) && !sw.over);
        ok("the stopwatch ends a run when its length has passed, with no clock", sw.stopwatchOver(5 * H + 30 * M, 7L) && sw.over);
        ZenRules.State sw2 = ZenRules.beginManual("2026-12-11", "", T0, 30 * M, 0, 0, 60, false);
        sw2.startElapsed = 5 * H;
        sw2.startBoot = 7L;
        ok("another start of the phone: the stopwatch is not used", !sw2.stopwatchOver(9 * H, 8L));
        ok("a stopwatch that went back is not used", !sw2.stopwatchOver(H, 7L));
        ZenRules.State sw3 = ZenRules.beginManual("2026-12-11", "", T0, 30 * M, 0, 0, 60, false);
        ok("a run with no stopwatch reading (an older save) is not touched", !sw3.stopwatchOver(99 * H, 0L));
        ZenRules.State swBack = ZenRules.State.parse(sw2.serialize());
        ok("the stopwatch start and the start of the phone are saved", swBack != null && swBack.startBoot == 7L && swBack.startElapsed == 5 * H);

        // ---- the rest after a run is counted from when it really ended
        ZenRules.State rest = ZenRules.beginManual("2026-12-11", "", T0 + day, H, 0, 0, 60, false);   // written by a clock a day ahead
        rest.over = true;
        ok("a finished run that seems to end tomorrow gets no rest (it never really ran)", rest.endedAt(T0) == ZenRules.State.NO_REST);
        ZenRules.State rest2 = ZenRules.beginManual("2026-12-11", "", T0 - 2 * H, H, 0, 0, 60, false);
        rest2.over = true;
        ok("a finished run that ended an hour ago ended an hour ago", rest2.endedAt(T0) == T0 - H);
        ZenRules.State goes = ZenRules.beginManual("2026-12-11", "", T0, H, 0, 0, 60, false);
        ok("a run that is going ends at its end", goes.endedAt(T0 + M) == goes.endMs && new ZenRules.State().endedAt(T0) == 0L);
        ok("the rest after such a run is not a day: the next run may begin at once", MonkPlan.mayStart(T0, false, rest.endedAt(T0)) && MonkPlan.mayStart(T0 + 5 * M, false, rest.endedAt(T0 + 5 * M)));

        // ---- the rest after a run does not move with the clock (the report: "available again" kept growing with the time)
        ZenRules.State fin2 = ZenRules.beginManual("2026-12-12", "", T0, 30 * M, 0, 0, 60, false);
        long after = T0 + 31 * M;
        ok("a run that ends is over", fin2.markOver(after) && fin2.over && fin2.ended == 0L);
        ok("the end is written once, as the run's own end", fin2.stamp(after) && fin2.ended == fin2.endMs);
        long at1 = MonkPlan.availableAt(fin2.endedAt(after));
        long at2 = MonkPlan.availableAt(fin2.endedAt(after + 4 * M));
        long at3 = MonkPlan.availableAt(fin2.endedAt(after + 2 * H));
        ok("the time it is available again stays put as the clock goes on", at1 == at2 && at2 == at3 && at1 == T0 + 30 * M + 10 * M);
        ok("and it is free after 10 minutes", !MonkPlan.mayStart(T0 + 39 * M, false, fin2.endedAt(T0 + 39 * M)) && MonkPlan.mayStart(T0 + 41 * M, false, fin2.endedAt(T0 + 41 * M)));
        ok("writing it again changes nothing", !fin2.stamp(after + H) && fin2.ended == fin2.endMs);

        // the saved run from the report: written by a clock a day ahead, already marked over by the last build, with no end written
        ZenRules.State legacy = ZenRules.beginManual("2026-12-11", "", T0 + day, H, 0, 0, 60, false);
        legacy.over = true;
        ok("an older saved run that seems to end tomorrow gets no rest", legacy.stamp(T0) && legacy.ended == ZenRules.State.NO_REST);
        ok("and it never holds the next run back, however the clock goes", MonkPlan.mayStart(T0, false, legacy.endedAt(T0)) && MonkPlan.mayStart(T0 + 3 * H, false, legacy.endedAt(T0 + 3 * H)));
        ZenRules.State legacy2 = ZenRules.beginManual("2026-12-12", "", T0 - 20 * M, 5 * M, 0, 0, 60, false);
        legacy2.done = true;
        ok("an older seen run keeps its own end for the rest", legacy2.stamp(T0) && legacy2.ended == legacy2.endMs);
        ZenRules.State fut = ZenRules.beginManual("2026-12-12", "", T0, H, 0, 0, 60, false);
        fut.over = true;
        fut.ended = T0 + 5 * H;   // a moment that has not come
        ok("an end that has not come yet is brought back to now, once", fut.stamp(T0) && fut.ended == T0 && !fut.stamp(T0 + M));
        ok("a run that never ran and a run not yet over need no stamp", !new ZenRules.State().stamp(T0) && !ZenRules.beginManual("d", "", T0, H, 0, 0, 60, false).stamp(T0));

        // the network moves the clock after a run finished: the end moves with it, so the rest stays 10 minutes
        ZenRules.State mv = ZenRules.beginManual("2026-12-12", "", T0, 30 * M, 0, 0, 60, false);
        mv.over = true;
        mv.stamp(T0 + 31 * M);
        mv.shiftEnded(-3 * H);   // the clock was found to be 3 hours ahead of the truth
        long nowAfter = T0 + 31 * M - 3 * H;
        mv.stamp(nowAfter);
        ok("when the clock was found 3 hours ahead, the end moved back with it", mv.ended <= nowAfter && MonkPlan.availableAt(mv.endedAt(nowAfter)) - nowAfter <= 10 * M);
        ZenRules.State noShift = ZenRules.beginManual("2026-12-12", "", T0, 30 * M, 0, 0, 60, false);
        noShift.over = true;
        noShift.ended = ZenRules.State.NO_REST;
        noShift.shiftEnded(5 * H);
        ok("a run with no rest stays with none when the clock moves", noShift.ended == ZenRules.State.NO_REST);
        ZenRules.State sv = ZenRules.State.parse(fin2.serialize());
        ok("the end is saved with the run", sv != null && sv.ended == fin2.ended && sv.over);

        // ---- the anchor is saved as text
        TrustedClock.Anchor saved2 = TrustedClock.Anchor.parse(an.serialize());
        ok("an anchor survives being saved", saved2 != null && saved2.ms == an.ms && saved2.elapsed == an.elapsed && saved2.boot == an.boot && saved2.net);
        ok("a broken anchor is nothing", TrustedClock.Anchor.parse("x") == null && TrustedClock.Anchor.parse(null) == null
                && TrustedClock.Anchor.parse("1\t2\t3\t1") == null && TrustedClock.Anchor.parse("a\tb\tc\td") == null);

        // ---- a time server's answer
        long ntpSecs = (T0 / 1000L) + 2208988800L;
        byte[] reply = new byte[48];
        reply[0] = 0x24;   // version 4, mode 4 (server)
        reply[1] = 2;      // stratum 2
        put(reply, 32, ntpSecs, 0L);       // received
        put(reply, 40, ntpSecs, 85899346L);   // sent: 20 ms later (the server's thinking)
        long at = Sntp.timeAtArrival(reply, 1000L, 1080L);
        ok("the server's time plus half of the trip without its thinking: 20 + (80 - 20) / 2", at == T0 + 50L);
        ok("a request is 48 bytes asking as a client", Sntp.request().length == 48 && (Sntp.request()[0] & 7) == 3);
        ok("a short answer is not used", Sntp.timeAtArrival(new byte[10], 0, 5) == -1L && Sntp.timeAtArrival(null, 0, 5) == -1L);
        byte[] wrongMode = reply.clone();
        wrongMode[0] = 0x23;
        ok("an answer that is not from a server is not used", Sntp.timeAtArrival(wrongMode, 0, 5) == -1L);
        byte[] noStratum = reply.clone();
        noStratum[1] = 0;
        ok("a server with no time (stratum 0) is not used", Sntp.timeAtArrival(noStratum, 0, 5) == -1L);
        byte[] unset = reply.clone();
        unset[0] = (byte) 0xE4;   // leap indicator 3: its clock is not set
        ok("a server whose clock is not set is not used", Sntp.timeAtArrival(unset, 0, 5) == -1L);
        byte[] empty = reply.clone();
        put(empty, 40, 0L, 0L);
        ok("an answer with no time in it is not used", Sntp.timeAtArrival(empty, 0, 5) == -1L);
        ok("an answer that came before the question is not used", Sntp.timeAtArrival(reply, 100L, 50L) == -1L);
        byte[] ancient = reply.clone();
        put(ancient, 32, 3000000000L, 0L);   // 1995
        put(ancient, 40, 3000000000L, 0L);
        ok("a time long ago is not believed", Sntp.timeAtArrival(ancient, 0, 5) == -1L);
        // the second era of the protocol (after 2036): the top bit of the seconds is clear
        long era1Secs = 1000L;
        byte[] far = reply.clone();
        put(far, 32, era1Secs, 0L);
        put(far, 40, era1Secs, 0L);
        ok("seconds after 2036 are read in the second era", Sntp.stamp(far, 40) == (era1Secs + 2085978496L) * 1000L);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }

    static void put(byte[] b, int at, long secs, long frac) {
        for (int i = 0; i < 4; i++) {
            b[at + i] = (byte) (secs >> (24 - 8 * i));
            b[at + 4 + i] = (byte) (frac >> (24 - 8 * i));
        }
    }
}
