package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** What the morning scene says: the sun, the time awake and left, tonight's Sleep, the greeting, and when the scene is drawn at all. */
public class DayPathTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean near(float a, float b) { return Math.abs(a - b) < 0.001f; }

    static Path sourceOf(String name) {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return root.resolve("app/dinacharya/wallpaper/" + name);
    }

    /** The text of one method: from its signature to the closing brace at the same indent. */
    static String methodOf(String src, String signature) {
        int at = src.indexOf(signature);
        if (at < 0) return "";
        int lineStart = src.lastIndexOf('\n', at) + 1;
        String indent = src.substring(lineStart, at).replaceAll("\\S.*", "");
        int end = src.indexOf("\n" + indent + "}", at);
        return end < 0 ? src.substring(at) : src.substring(at, end + 2 + indent.length());
    }

    public static void main(String[] args) throws IOException {
        Routine m = Routine.sample();
        Routine e = m.addBare("Empty", m);
        Routine.Schedule vis = Routine.withoutQuiet(e.compute());
        int wake = vis.slots.get(0).start;
        int bed = vis.slots.get(1).start;
        DayPath p = DayPath.of(vis, wake + 100);
        ok("an empty day is only the basics", p.onlyBasics);
        ok("the path runs from the wake-up to the start of Sleep", p.wakeAt == wake && p.bedAt == bed);
        ok("the sun is 100 minutes along and up", near(p.sun, 100f / (bed - wake)) && !p.night && p.awake == 100);
        ok("the time left is to bedtime", !p.toWake && p.remaining == bed - wake - 100);
        ok("tonight's Sleep is the Sleep slot's length", p.sleepMins == vis.slots.get(1).end - vis.slots.get(1).start);

        DayPath before = DayPath.of(vis, wake - 30);
        ok("before the wake-up the sun waits at the start, it is night and no time is awake",
                near(before.sun, 0f) && before.night && before.awake == 0 && before.remaining == bed - (wake - 30));
        DayPath asleep = DayPath.of(vis, bed + 60);
        ok("during Sleep the sun waits at the end, and the time left is to the wake-up",
                near(asleep.sun, 1f) && asleep.night && asleep.toWake && asleep.remaining == vis.slots.get(1).end - (bed + 60) && asleep.awake == bed - wake);
        DayPath after = DayPath.of(vis, vis.slots.get(1).end + 5);
        ok("a time past the plan day never gives a sun off the path or a negative time", after.sun >= 0f && after.sun <= 1f && after.remaining >= 0);

        Routine g = m.addBare("Empty", m);
        g.blocks.add(g.blocks.size() - 2, new Routine.Block(Routine.TASK, "Study", 120));
        for (Routine.Block b : g.blocks) if (b.quiet) b.mins -= 120;
        ok("a slot added means the day is no longer only the basics", !DayPath.of(Routine.withoutQuiet(g.compute()), wake + 100).onlyBasics);
        Routine.Schedule fs = RoutineTemplates.build(0).compute();
        ok("a full routine is not only the basics", !DayPath.of(fs, fs.slots.get(0).start + 600).onlyBasics);
        ok("a schedule with no slots has no scene", DayPath.of(new Routine.Schedule(), 0) == null && DayPath.of(null, 0) == null);

        ok("the greeting follows the hour", DayPath.greeting(5, false).equals("Good morning") && DayPath.greeting(11, false).equals("Good morning")
                && DayPath.greeting(12, false).equals("Good afternoon") && DayPath.greeting(17, false).equals("Good evening")
                && DayPath.greeting(21, false).equals("Good night") && DayPath.greeting(3, false).equals("Good night"));
        ok("at night (before the wake-up or in Sleep) it is always good night", DayPath.greeting(9, true).equals("Good night"));
        ok("the scene is drawn only when there is room for it", !DayPath.fits(500f, 1f) && DayPath.fits(DayPath.MIN_SPACE, 1f) && !DayPath.fits(DayPath.MIN_SPACE * 2f - 1f, 2f));

        // ---- Day sky and Scenic: the credit is at the bottom, below the sun path (it was right under the list, above the path)
        float page = 790f, listEnd = 280f;
        float[] on = DayPath.skyPlace(listEnd, page, true);
        ok("with the credit on, the scene starts below the last row", on[0] > listEnd);
        ok("with the credit on, the scene ends above the credit, with room for the hint that hangs under it", on[1] + DayPath.GAP_ABOVE_CREDIT <= on[2] + 0.001f && DayPath.GAP_ABOVE_CREDIT >= 16f);
        ok("the credit is at the bottom of the page, under the scene and the path", on[2] > on[1] && on[2] < page && page - on[2] <= 20f);
        float[] off = DayPath.skyPlace(listEnd, page, false);
        ok("with the credit off, the scene has the space down to the bottom of the page, as before", off[0] == on[0] && off[1] == page);
        float[] roomy = DayPath.skyPlace(listEnd, page + 100f, true);
        ok("a taller page moves the credit down with its bottom, never up under the list", roomy[2] - on[2] == 100f);
        ok("the credit placed under the list used to leave less room for the scene than the bottom place does",
                (on[1] - on[0]) > (page - 26f + 14f) - (listEnd + 34f));

        String src = new String(Files.readAllBytes(sourceOf("PosterRenderer.java")), StandardCharsets.UTF_8);
        String sky = methodOf(src, "private void drawSky(");
        ok("drawSky is found in the source", sky.length() > 500);
        ok("drawSky places the scene and the credit from the same plan", sky.contains("DayPath.skyPlace(skyEnd, page, r.showMark)")
                && sky.contains("scene(c, DaySky.W, place[0], place[1], hh,"));
        ok("the credit goes to the bottom place when the path is drawn, and under the list when it is not",
                sky.contains("skyCredit(c, scenic, pathDrawn ? place[2] : skyEnd + (scenic ? 12f : 16f), pathDrawn);"));
        int sceneAt = sky.indexOf("pathDrawn = scene(");
        int creditAt = sky.indexOf("skyCredit(c, scenic");
        ok("the credit is drawn after the scene, so the hills do not cover it", sceneAt > 0 && creditAt > sceneAt);
        ok("the flat poster still draws its mark at the bottom, after the scene", src.indexOf("float markY = bottom - 22 * u;") > 0
                && src.indexOf("if (r.showMark) mark(c, w, u, markY, hills ?") > src.indexOf("boolean hills = scene("));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
