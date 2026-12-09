package app.dinacharya.wallpaper;

/** The finger of the guided walkthrough: each gesture's loop (1.8 s and a 0.4 s rest), what it draws, and the frame held when animations are off. */
public class GestureMotionTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(float a, float b, float eps) { return Math.abs(a - b) <= eps; }

    public static void main(String[] args) {
        ok("a loop is 1.8 s of motion and a 0.4 s rest", GestureMotion.LOOP_MS == 1800 && GestureMotion.PAUSE_MS == 400 && GestureMotion.PERIOD_MS == 2200);
        int[] modes = {GestureMotion.TAP, GestureMotion.SWIPE_RIGHT, GestureMotion.DRAG_VERTICAL, GestureMotion.HOLD_AND_DRAG};
        String[] names = {"tap", "swipe right", "vertical drag", "press and drag"};

        for (int k = 0; k < modes.length; k++) {
            int m = modes[k];
            String nm = names[k];
            ok(nm + ": nothing is drawn during the rest", !GestureMotion.at(m, 1800, false).visible() && !GestureMotion.at(m, 2199, false).visible());
            ok(nm + ": the loop starts again after the rest", !GestureMotion.at(m, 2200, false).visible() && GestureMotion.at(m, 2200 + 900, false).visible());
            ok(nm + ": it begins with the finger faded out", GestureMotion.at(m, 0, false).alpha < 0.01f);
            boolean visibleSomewhere = false, inRange = true, lastFaded;
            for (long t = 0; t < GestureMotion.LOOP_MS; t += 10) {
                GestureMotion.Pose p = GestureMotion.at(m, t, false);
                visibleSomewhere |= p.visible();
                inRange &= p.alpha >= 0f && p.alpha <= 1f && p.press >= 0f && p.press <= 1f && p.a1 <= GestureMotion.RIPPLE_ALPHA + 1e-4f
                        && p.a2 <= GestureMotion.RIPPLE_ALPHA + 1e-4f && p.r1 <= GestureMotion.RIPPLE_DP + 1e-3f && p.r2 <= GestureMotion.RIPPLE_DP + 1e-3f
                        && p.hold >= 0f && p.hold <= 1f && p.trail >= 0f && p.trail <= 1f;
            }
            ok(nm + ": it shows, and every value stays in its range", visibleSomewhere && inRange);
            ok(nm + ": it fades out at the end of the loop", GestureMotion.at(m, 1799, false).alpha < 0.05f);
            GestureMotion.Pose st = GestureMotion.at(m, 12345, true);
            ok(nm + ": with animations off the frame is the same whenever it is asked for", same(st, GestureMotion.at(m, 0, true)) && same(st, GestureMotion.still(m)));
            ok(nm + ": the held frame shows the finger", st.alpha == 1f);
        }

        // a tap: the finger dips 4dp, then two rings spread out to 28dp and fade from 0.8
        float minLift = 99f, maxLift = 0f;
        float maxR1 = 0, maxA1 = 0, maxR2 = 0;
        long firstRing = -1, secondRing = -1;
        for (long t = 0; t < GestureMotion.LOOP_MS; t++) {
            GestureMotion.Pose p = GestureMotion.at(GestureMotion.TAP, t, false);
            if (p.alpha > 0.99f) { minLift = Math.min(minLift, p.lift); maxLift = Math.max(maxLift, p.lift); }
            maxR1 = Math.max(maxR1, p.r1); maxR2 = Math.max(maxR2, p.r2); maxA1 = Math.max(maxA1, p.a1);
            if (firstRing < 0 && p.a1 > 0) firstRing = t;
            if (secondRing < 0 && p.a2 > 0) secondRing = t;
        }
        ok("tap: the finger floats 4dp above the place and dips down onto it", near(maxLift, GestureMotion.DIP_DP, 0.01f) && minLift < 0.01f);
        ok("tap: two rings, the second after the first", firstRing > 0 && secondRing > firstRing);
        ok("tap: the rings grow towards 28dp and start at 0.8 opacity", maxR1 > 25f && maxR1 <= 28f && maxR2 > 20f && maxA1 > 0.7f && maxA1 <= 0.8f);
        ok("tap: a ring ends faded out", GestureMotion.at(GestureMotion.TAP, 1700, false).a2 < 0.2f);
        ok("tap: the finger touches the place itself (no sideways move)", GestureMotion.at(GestureMotion.TAP, 700, false).dx == 0f && GestureMotion.at(GestureMotion.TAP, 700, false).dy == 0f);

        // a swipe right: the finger touches on the left and glides 64dp right along its trail
        float minDx = 99f, maxDx = -99f, maxTrail = 0f;
        boolean trailGrows = true, onCurve = true;
        float lastTrail = 0f;
        for (long t = 0; t < GestureMotion.LOOP_MS; t++) {
            GestureMotion.Pose p = GestureMotion.at(GestureMotion.SWIPE_RIGHT, t, false);
            minDx = Math.min(minDx, p.dx); maxDx = Math.max(maxDx, p.dx); maxTrail = Math.max(maxTrail, p.trail);
            if (p.trail < lastTrail - 1e-6f) trailGrows = false;
            lastTrail = p.trail;
            float g = (p.dx + GestureMotion.SWIPE_DP / 2f) / GestureMotion.SWIPE_DP;
            onCurve &= near(p.dy, -2f * GestureMotion.ARC_DP * g * (1f - g), 0.01f);
        }
        ok("swipe: it starts 32dp left of the middle and ends 32dp right of it, 64dp in all", near(minDx, -32f, 0.01f) && near(maxDx, 32f, 0.01f)
                && near(maxDx - minDx, GestureMotion.SWIPE_DP, 0.01f));
        ok("swipe: the trail is drawn as the finger goes and is whole at the end", trailGrows && near(maxTrail, 1f, 0.001f));
        ok("swipe: the finger keeps to the curve of the trail", onCurve);
        ok("swipe: it presses before it moves", GestureMotion.at(GestureMotion.SWIPE_RIGHT, 400, false).press > 0.95f
                && GestureMotion.at(GestureMotion.SWIPE_RIGHT, 400, false).dx < -30f);

        // a vertical drag: holds with a pulsing ring, slides 28dp each way
        float minDy = 99f, maxDy = -99f, maxPulse = 0f, dyAtStart = 99f;
        boolean arrows = true, pulses = true;
        for (long t = 0; t < GestureMotion.LOOP_MS; t++) {
            GestureMotion.Pose p = GestureMotion.at(GestureMotion.DRAG_VERTICAL, t, false);
            minDy = Math.min(minDy, p.dy); maxDy = Math.max(maxDy, p.dy); maxPulse = Math.max(maxPulse, p.pulseA);
            if (t == 300) dyAtStart = p.dy;
            if (p.alpha > 0.9f) { arrows &= p.guide > 0.2f; pulses &= p.pulseA > 0f; }
        }
        ok("drag: it slides 28dp down and 28dp up", near(maxDy, 28f, 0.01f) && near(minDy, -28f, 0.01f));
        ok("drag: it holds still on the place before it slides", dyAtStart == 0f);
        ok("drag: a ring pulses and faint arrows show the whole time the finger is on", maxPulse > 0.3f && arrows && pulses);
        ok("drag: the pulse grows from 14dp to 26dp", near(GestureMotion.at(GestureMotion.DRAG_VERTICAL, 0, false).pulseR, 14f, 0.01f)
                && GestureMotion.at(GestureMotion.DRAG_VERTICAL, 600, false).pulseR > 24f);

        // press and drag: 400 ms of pressing while a ring fills, then a small lift and a move
        long fillStart = -1, fillEnd = -1;
        float maxLift2 = 0f, maxDy2 = 0f;
        boolean fillGrows = true;
        float lastHold = 0f;
        for (long t = 0; t < GestureMotion.LOOP_MS; t++) {
            GestureMotion.Pose p = GestureMotion.at(GestureMotion.HOLD_AND_DRAG, t, false);
            if (p.hold > 0f && fillStart < 0) fillStart = t;
            if (p.hold >= 1f && fillEnd < 0) fillEnd = t;
            if (p.hold < lastHold - 1e-6f) fillGrows = false;
            lastHold = p.hold;
            maxLift2 = Math.max(maxLift2, p.lift); maxDy2 = Math.max(maxDy2, p.dy);
        }
        ok("hold: the ring fills in 400 ms", fillStart >= 0 && fillEnd > fillStart && Math.abs((fillEnd - fillStart) - GestureMotion.HOLD_MS) <= 6);
        ok("hold: the ring only ever fills", fillGrows);
        ok("hold: the finger lifts a little and then shifts vertically", maxLift2 >= GestureMotion.LIFT_DP - 0.01f && near(maxDy2, GestureMotion.SHIFT_DP, 0.01f));
        ok("hold: it does not move before the ring is full", GestureMotion.at(GestureMotion.HOLD_AND_DRAG, fillEnd - 20, false).dy == 0f);

        // the held frame of each is taken from the middle of its motion
        GestureMotion.Pose sw = GestureMotion.still(GestureMotion.SWIPE_RIGHT);
        ok("held swipe: part of the trail, finger part way along", sw.trail > 0.2f && sw.trail < 0.8f && sw.trailAlpha == 1f && sw.dx > -32f && sw.dx < 32f);
        GestureMotion.Pose tp = GestureMotion.still(GestureMotion.TAP);
        ok("held tap: a ring showing", tp.a1 > 0.1f && tp.r1 > 0f);
        GestureMotion.Pose dr = GestureMotion.still(GestureMotion.DRAG_VERTICAL);
        ok("held drag: a little way down with the ring and arrows", dr.dy > 0f && dr.dy < GestureMotion.SLIDE_DP && dr.guide > 0f);
        GestureMotion.Pose hd = GestureMotion.still(GestureMotion.HOLD_AND_DRAG);
        ok("held press: a part-filled ring", hd.hold > 0.2f && hd.hold < 1f && hd.holdAlpha > 0.5f);

        // time keeps counting past a loop, and a negative time (a clock set back) does not break it
        ok("any time is read round the loop, even a negative one", same(GestureMotion.at(GestureMotion.TAP, 1000, false), GestureMotion.at(GestureMotion.TAP, 1000 + 2200 * 5, false))
                && same(GestureMotion.at(GestureMotion.TAP, 1000, false), GestureMotion.at(GestureMotion.TAP, 1000 - 2200 * 3, false)));
        ok("an unknown gesture is drawn as a tap", same(GestureMotion.at(99, 800, false), GestureMotion.at(GestureMotion.TAP, 800, false)));
        ok("easing is 0 before, 1 after and rises in between", GestureMotion.ease(0.1f, 0.2f, 0.4f) == 0f && GestureMotion.ease(0.5f, 0.2f, 0.4f) == 1f
                && near(GestureMotion.ease(0.3f, 0.2f, 0.4f), 0.5f, 0.001f));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }

    static boolean same(GestureMotion.Pose a, GestureMotion.Pose b) {
        return a.dx == b.dx && a.dy == b.dy && a.lift == b.lift && a.press == b.press && a.alpha == b.alpha && a.r1 == b.r1 && a.a1 == b.a1
                && a.r2 == b.r2 && a.a2 == b.a2 && a.trail == b.trail && a.trailAlpha == b.trailAlpha && a.hold == b.hold && a.pulseR == b.pulseR;
    }
}
