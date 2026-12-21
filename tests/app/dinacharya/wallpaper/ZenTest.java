package app.dinacharya.wallpaper;

import java.util.HashSet;
import java.util.Set;

/** Strict and Zen Space: who is strict, the three-hour limit, asking every time, the pictures' arithmetic, what is saved, the sounds. */
public class ZenTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static final long H = 3600000L, M = 60000L;

    public static void main(String[] args) {
        // ---- FocusMode: a slot says for itself, or follows its type
        ok("follow: strict when the type is strict", FocusMode.strict(FocusMode.FOLLOW, true, true));
        ok("follow: normal when the type is not strict", !FocusMode.strict(FocusMode.FOLLOW, false, true));
        ok("normal overrides a strict type", !FocusMode.strict(FocusMode.NORMAL, true, true));
        ok("strict overrides a normal type", FocusMode.strict(FocusMode.STRICT, false, true));
        ok("zen is strict", FocusMode.strict(FocusMode.ZEN, false, true));
        ok("nothing is strict without Pro", !FocusMode.strict(FocusMode.ZEN, true, false) && !FocusMode.strict(FocusMode.STRICT, true, false));
        ok("zen slot is zen", FocusMode.zen(FocusMode.ZEN, false, false, true));
        ok("strict slot is not zen even if its type has zen", !FocusMode.zen(FocusMode.STRICT, true, true, true));
        ok("follow: zen only when the type is strict and has zen", FocusMode.zen(FocusMode.FOLLOW, true, true, true)
                && !FocusMode.zen(FocusMode.FOLLOW, true, false, true) && !FocusMode.zen(FocusMode.FOLLOW, false, true, true));
        ok("normal slot is never zen", !FocusMode.zen(FocusMode.NORMAL, true, true, true));
        ok("no Zen without Pro", !FocusMode.zen(FocusMode.ZEN, true, true, false));
        ok("an unknown mode follows", FocusMode.clamp(9) == FocusMode.FOLLOW && FocusMode.clamp(-1) == FocusMode.FOLLOW);

        LauncherConfig c = new LauncherConfig();
        LauncherConfig.Group g = new LauncherConfig.Group("Study lock");
        g.strict = true;
        g.during.add(LauncherConfig.typeKey(Routine.TASK, "Study"));
        c.groups.add(g);
        LauncherConfig.Group g2 = new LauncherConfig.Group("Any rest");
        g2.strict = false;
        g2.during.add(LauncherConfig.anyKey(Routine.REST));
        c.groups.add(g2);
        ok("type of a strict group is strict", FocusMode.typeStrict(c, Routine.TASK, "Study"));
        ok("another type is not", !FocusMode.typeStrict(c, Routine.TASK, "Revision"));
        ok("a group that is not strict does not count", !FocusMode.typeStrict(c, Routine.REST, "Walk"));
        ok("no Zen until the group has it", !FocusMode.typeZen(c, Routine.TASK, "Study"));
        g.zen = true;
        ok("Zen from a strict group that has it", FocusMode.typeZen(c, Routine.TASK, "Study"));
        g2.zen = true;
        ok("Zen of a group that is not strict does not count", !FocusMode.typeZen(c, Routine.REST, "Walk"));
        ok("a slot with no kind is never strict", !FocusMode.typeStrict(c, -1, ""));
        String text = c.serialize();
        LauncherConfig back = LauncherConfig.parse(text);
        ok("the Zen switch of a group is saved", back.groups.get(0).zen && back.groups.get(1).zen && back.groups.get(0).strict);
        LauncherConfig.Group g3 = new LauncherConfig.Group("x");
        c.groups.add(g3);
        ok("a group without Zen reads back without it", !LauncherConfig.parse(c.serialize()).groups.get(2).zen);

        // ---- Routine: the slot's setting is saved with the routine
        Routine r = Routine.sample();
        Routine.Block b = r.blocks.get(0);
        b.focus = FocusMode.ZEN;
        Routine r2 = Routine.parse(r.serialize());
        ok("the slot's Strict and Zen setting is saved and read back", r2 != null && r2.blocks.get(0).focus == FocusMode.ZEN);
        b.focus = FocusMode.STRICT;
        b.wake = true;
        b.setAlert(Routine.ALERT_VIBRATE);
        Routine r3 = Routine.parse(r.serialize());
        ok("it does not disturb the alert and the wake flag", r3 != null && r3.blocks.get(0).focus == FocusMode.STRICT
                && r3.blocks.get(0).alert == Routine.ALERT_VIBRATE && r3.blocks.get(0).wake);
        ok("a copy keeps it", b.copy().focus == FocusMode.STRICT);

        // ---- the three-hour limit
        long t0 = 10 * H;
        ok("a short slot: Zen lasts until it ends", ZenRules.endMs(t0, t0 + 90 * M) == t0 + 90 * M);
        ok("a slot of exactly 3 hours: not cut", ZenRules.endMs(t0, t0 + 3 * H) == t0 + 3 * H && !ZenRules.cut(t0, t0 + 3 * H));
        ok("a long slot is cut at 3 hours", ZenRules.endMs(t0, t0 + 5 * H) == t0 + 3 * H && ZenRules.cut(t0, t0 + 5 * H));
        ok("a slot that ended gives nothing", ZenRules.endMs(t0, t0 - M) == t0);
        ZenRules.State st = ZenRules.begin("2026-12-11", 2, Routine.TASK, "Study", t0 - H, t0 + 8 * H, t0, 1, 1, 50, true);
        ok("begin: never over 3 hours, even for a slot of 9", st.endMs - st.startMs == 3 * H);
        String saved = st.serialize();
        ZenRules.State rt = ZenRules.State.parse(saved);
        ok("the state is saved and read back", rt != null && rt.key.equals(st.key) && rt.title.equals("Study") && rt.visual == 1
                && rt.sound == 1 && rt.volume == 50 && rt.mute && rt.endMs == st.endMs && rt.slotEndMs == st.slotEndMs && !rt.done);
        ZenRules.State longer = ZenRules.State.parse(saved.replace("\t" + st.endMs + "\t", "\t" + (st.startMs + 9 * H) + "\t"));
        ok("a saved text that says more than 3 hours is cut to 3 hours", longer != null && longer.endMs - longer.startMs == 3 * H);
        ok("a damaged text is not a state", ZenRules.State.parse("junk") == null && ZenRules.State.parse(null) == null
                && ZenRules.State.parse("ZEN1\ta\tb") == null);
        ZenRules.State titled = ZenRules.begin("d", 0, 0, "Tab\there\nnewline", 0, 5 * M, 0, 0, 0, 0, false);
        ok("a title with a tab or a line break still saves in one line", ZenRules.State.parse(titled.serialize()) != null
                && !titled.serialize().contains("\n"));
        ok("live while time is left", st.live(t0 + H) && !st.live(t0 + 3 * H) && st.ended(t0 + 3 * H));
        st.done = true;
        ok("seen: neither live nor ended", !st.live(t0 + H) && !st.ended(t0 + 4 * H));

        // ---- asking every time
        String k1 = ZenRules.key("2026-12-11", 2, t0), k2 = ZenRules.key("2026-12-11", 3, t0 + H), k3 = ZenRules.key("2026-12-12", 2, t0);
        ok("keys tell runs apart", !k1.equals(k2) && !k1.equals(k3));
        ok("ask when a Zen slot runs and it was not asked", ZenRules.shouldAsk(true, k1, "", false, t0 + M, t0 + H));
        ok("do not ask twice for the same run", !ZenRules.shouldAsk(true, k1, k1, false, t0 + M, t0 + H));
        ok("ask again for the next slot", ZenRules.shouldAsk(true, k2, k1, false, t0 + M, t0 + 2 * H));
        ok("ask again the next day", ZenRules.shouldAsk(true, k3, k1, false, t0 + M, t0 + H));
        ok("do not ask when Zen Space is already running", !ZenRules.shouldAsk(true, k2, k1, true, t0 + M, t0 + 2 * H));
        ok("do not ask for a slot that is not Zen", !ZenRules.shouldAsk(false, k2, k1, false, t0 + M, t0 + 2 * H));
        ok("do not ask for a slot that is over", !ZenRules.shouldAsk(true, k2, k1, false, t0 + 2 * H, t0 + H));
        ok("do not ask with no slot", !ZenRules.shouldAsk(true, "", k1, false, t0, t0 + H));

        // ---- the pictures
        ok("progress runs from 0 to 1 and stays there", ZenRules.progress(0, 100, -5) == 0f && ZenRules.progress(0, 100, 50) == 0.5f
                && ZenRules.progress(0, 100, 500) == 1f && ZenRules.progress(5, 5, 5) == 1f);
        ok("the clock reads hours, minutes, seconds", ZenRules.clock(H + 36 * M + 14000L).equals("01:36:14") && ZenRules.clock(0).equals("00:00:00")
                && ZenRules.clock(-5).equals("00:00:00") && ZenRules.clock(3 * H).equals("03:00:00"));
        ok("a part of a second counts as a second", ZenRules.clock(500).equals("00:00:01"));
        ok("time left in words", ZenRules.left(H + 36 * M).equals("1h 36m left") && ZenRules.left(42 * M).equals("42m left")
                && ZenRules.left(30000L).equals("Less than a minute left") && ZenRules.left(0).equals("Done"));
        ok("time focused in words", ZenRules.focused(96 * M).equals("1h 36m focused") && ZenRules.focused(5 * M).equals("5m focused"));
        ok("ticks: all lit at the start, none at the end", ZenRules.litTicks(0f, 60) == 60 && ZenRules.litTicks(1f, 60) == 0);
        ok("ticks: half way, half lit", ZenRules.litTicks(0.5f, 60) == 30);
        ok("sand: the top empties as the bottom fills", ZenRules.sandTop(0.25f) == 0.75f && ZenRules.sandBottom(0.25f) == 0.25f
                && Math.abs(ZenRules.sandTop(0.4f) + ZenRules.sandBottom(0.4f) - 1f) < 1e-6);
        ok("sand falls until the last grain", ZenRules.streaming(0.5f) && !ZenRules.streaming(1f));
        ok("the candle burns down to a stub, never to nothing", ZenRules.candleHeight(0f) == 1f && ZenRules.candleHeight(1f) > 0.1f
                && ZenRules.candleHeight(0.5f) < ZenRules.candleHeight(0.2f));
        boolean flameOk = true, moves = false;
        float prev = ZenRules.flame(0);
        for (long ms = 0; ms < 60000; ms += 37) {
            float f = ZenRules.flame(ms);
            if (f < 0.85f || f > 1.15f) flameOk = false;
            if (Math.abs(f - prev) > 0.0001f) moves = true;
            prev = f;
            if (Math.abs(ZenRules.sway(ms)) > 1.0001f) flameOk = false;
        }
        ok("the flame flickers between about 0.88 and 1.12 and is never still", flameOk && moves);
        ok("focus percent", ZenRules.focusPercent(100 * M, 0) == 100 && ZenRules.focusPercent(100 * M, 25 * M) == 75
                && ZenRules.focusPercent(0, 0) == 100 && ZenRules.focusPercent(10 * M, 99 * M) == 0);

        // ---- who may stay in front
        Set<String> phone = new HashSet<>();
        phone.add("com.samsung.android.dialer");
        ok("this app and the phone may be in front", ZenRules.allowed("app.dinacharya.launcher", "app.dinacharya.launcher", phone)
                && ZenRules.allowed("com.samsung.android.dialer", "app.dinacharya.launcher", phone)
                && ZenRules.allowed("com.android.incallui", "app.dinacharya.launcher", phone) && ZenRules.allowed("", "x", phone));
        ok("any other app is sent back", !ZenRules.allowed("com.instagram.android", "app.dinacharya.launcher", phone)
                && !ZenRules.allowed("com.android.settings", "app.dinacharya.launcher", phone)
                && !ZenRules.allowed("com.android.chrome", "app.dinacharya.launcher", null));

        // ---- the sounds
        for (int s = ZenRules.SND_RAIN; s <= ZenRules.SND_FIRE; s++) {
            short[] a = ZenNoise.loop(s);
            short[] again = ZenNoise.loop(s);
            ok(ZenRules.SND_NAMES[s] + ": " + ZenNoise.SECONDS + " seconds of sound", a.length == ZenNoise.RATE * ZenNoise.SECONDS);
            ok(ZenRules.SND_NAMES[s] + ": the same every time", java.util.Arrays.equals(a, again));
            double sum = 0, peak = 0;
            for (short v : a) { sum += (double) v * v; peak = Math.max(peak, Math.abs(v)); }
            double rms = Math.sqrt(sum / a.length);
            ok(ZenRules.SND_NAMES[s] + ": audible, and not too loud", rms > 800 && peak <= 32767 && peak > 8000);
            // the end flows into the start: the jump across the loop point is no bigger than a typical step inside the sound
            double jump = Math.abs(a[a.length - 1] - a[0]);
            double typ = 0;
            for (int i = 1; i < 20000; i++) typ += Math.abs(a[i] - a[i - 1]);
            typ /= 19999.0;
            ok(ZenRules.SND_NAMES[s] + ": no click where it loops", jump <= Math.max(typ * 6, 2500));
        }
        ok("silence is an empty loop", ZenNoise.loop(ZenRules.SND_NONE).length == 0);
        ok("the three sounds are not the same", !java.util.Arrays.equals(ZenNoise.loop(1), ZenNoise.loop(2))
                && !java.util.Arrays.equals(ZenNoise.loop(2), ZenNoise.loop(3)));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
