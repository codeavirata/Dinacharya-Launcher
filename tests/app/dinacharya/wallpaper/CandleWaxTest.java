package app.dinacharya.wallpaper;

/** The melting wax of the candle picture: drips that set and stay, a puddle that grows, a drop that falls now and then. */
public class CandleWaxTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    public static void main(String[] args) {
        int n = CandleWax.DRIPS;
        // ---- drips begin one after another, and not before their time
        boolean order = true, inRange = true;
        for (int i = 0; i < n; i++) {
            if (i > 0 && CandleWax.start(i) <= CandleWax.start(i - 1)) order = false;
            if (CandleWax.start(i) < 0 || CandleWax.start(i) + CandleWax.GROW > 1.0) inRange = false;
        }
        ok("drips begin in turn", order);
        ok("every drip has run its length before the end", inRange);
        ok("no drip before its time", !CandleWax.visible(0, 0.0) && !CandleWax.visible(3, CandleWax.start(3) - 0.01));
        ok("a drip is there once it has run a little", CandleWax.visible(0, CandleWax.start(0) + 0.03));

        // ---- a drip sets where it stopped, and the rim burns down past it
        int d = 2;
        double done = CandleWax.start(d) + CandleWax.GROW + 0.01;
        ok("a drip stops growing after its time", Math.abs(CandleWax.run(d, done) - CandleWax.run(d, done + 0.2)) < 1e-9);
        ok("its bottom stays where it set", Math.abs(CandleWax.bottom(d, done) - CandleWax.bottom(d, done + 0.1)) < 1e-9);
        ok("its top follows the rim down once the rim is below where it hung",
                CandleWax.top(d, 0.99) <= CandleWax.candle(0.99) + 1e-9 && CandleWax.top(d, done) <= CandleWax.hangs(d) + 1e-9);
        ok("a drip the rim has burnt past is gone", !CandleWax.visible(0, 1.0) || CandleWax.top(0, 1.0) > CandleWax.bottom(0, 1.0));

        // ---- bounds, for every drip and every moment
        boolean bounds = true, mono = true;
        for (int i = 0; i < n; i++) {
            double prevRun = 0;
            for (double p = 0; p <= 1.0; p += 0.005) {
                double top = CandleWax.top(i, p), bot = CandleWax.bottom(i, p);
                if (bot < -1e-9 || top > 1.0 + 1e-9 || bot > CandleWax.hangs(i) + 1e-9) bounds = false;
                if (CandleWax.visible(i, p) && top - bot <= 0) bounds = false;
                double r = CandleWax.run(i, p);
                if (r + 1e-9 < prevRun) mono = false;
                prevRun = r;
            }
        }
        ok("every drip stays between the ground and the rim", bounds);
        ok("a drip only ever grows", mono);
        ok("a drip never runs below the ground", CandleWax.bottom(0, 1.0) >= 0 && CandleWax.run(0, 1.0) <= CandleWax.hangs(0) + 1e-9);

        // ---- one drip runs at a time, and it can be told
        ok("none runs at the very start", CandleWax.running(0.0) == -1);
        int r1 = CandleWax.running(CandleWax.start(3) + 0.02);
        ok("the drip that is running is the one that began", r1 == 3);
        ok("none is running when they have all set", CandleWax.running(CandleWax.start(n - 1) + CandleWax.GROW + 0.02) == -1);
        ok("a drop falls from the newest drip", CandleWax.newest(CandleWax.start(4) + 0.2) >= 0);
        ok("nothing to fall from at the start", CandleWax.newest(0.0) == -1);

        // ---- the puddle
        double prev = 0;
        boolean grows = true;
        for (double p = 0; p <= 1.0; p += 0.01) {
            double w = CandleWax.puddle(p);
            if (w + 1e-9 < prev) grows = false;
            prev = w;
        }
        ok("the puddle only grows", grows);
        ok("it starts wider than the candle's base", CandleWax.puddle(0) > 0.5);
        ok("it is about 2 candle widths across at the end", CandleWax.puddle(1.0) > 1.9 && CandleWax.puddle(1.0) < 2.3);
        ok("it spreads fastest at first", CandleWax.puddle(0.2) - CandleWax.puddle(0.0) > CandleWax.puddle(1.0) - CandleWax.puddle(0.8));
        boolean edge = true;
        for (int k = 0; k < CandleWax.LOBES; k++) for (double p = 0; p <= 1.0; p += 0.1) {
            double e = CandleWax.edge(k, p);
            if (e < 0.8 || e > 1.2) edge = false;
        }
        ok("the outline stays near a circle", edge);
        boolean rough = false;
        for (int k = 0; k < CandleWax.LOBES; k++) if (Math.abs(CandleWax.edge(k, 1.0) - 1.0) > 0.03) rough = true;
        ok("the outline is not a perfect oval", rough);
        ok("the outline is the same every time", CandleWax.edge(5, 0.4) == CandleWax.edge(5, 0.4));
        ok("it shines more as it grows", CandleWax.shine(1.0) > CandleWax.shine(0.0));

        // ---- the drop
        boolean fall = true;
        for (long t = 0; t < CandleWax.DROP_CYCLE_MS * 3; t += 40) {
            double f = CandleWax.dropFall(t), rp = CandleWax.ripple(t);
            if (f > 1.0 + 1e-9 || rp > 1.0 + 1e-9) fall = false;
            if (f >= 0 && rp >= 0) fall = false;   // it either falls or ripples
        }
        ok("the drop falls, then the ripple spreads, never both", fall);
        ok("it starts at the tip", CandleWax.dropFall(0) == 0.0);
        ok("it speeds up", CandleWax.dropFall(500) - CandleWax.dropFall(250) > CandleWax.dropFall(250) - CandleWax.dropFall(0));
        ok("there is a ripple after it lands", CandleWax.ripple((long) (CandleWax.DROP_CYCLE_MS * 0.6)) > 0);
        ok("it rests before the next one", CandleWax.dropFall((long) (CandleWax.DROP_CYCLE_MS * 0.98)) == -1 && CandleWax.ripple((long) (CandleWax.DROP_CYCLE_MS * 0.98)) == -1);
        ok("the round repeats", Math.abs(CandleWax.dropRound(1234) - CandleWax.dropRound(1234 + CandleWax.DROP_CYCLE_MS * 7)) < 1e-9);
        ok("the round also works for a clock before 1970", CandleWax.dropRound(-1000) >= 0 && CandleWax.dropRound(-1000) < 1);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
