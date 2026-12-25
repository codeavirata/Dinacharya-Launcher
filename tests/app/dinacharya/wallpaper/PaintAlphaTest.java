package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Guards a bug that showed on phones only: the wallpaper is drawn again every minute with the same objects and the same surface, and a paint
 * keeps the alpha of the last colour it was given, which a gradient is multiplied by. The stars of the Fluid Horizon backdrop left the paint
 * at a fifth, so from the second frame on the whole backdrop was drawn nearly see-through over the last frame and the clocks of the minutes
 * before showed through (12:10 over 12:09). A gradient that has its own colours must be drawn with a paint that was made opaque just before.
 */
public class PaintAlphaTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String[] lines(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8).split("\n");
    }

    /** Every line of {@code file} that sets a new gradient and holds {@code mark} has an opaque colour set on the paint in the 8 lines before it. */
    static int unguarded(String file, String mark) throws IOException {
        String[] l = lines(file);
        int bad = 0;
        for (int i = 0; i < l.length; i++) {
            if (!l[i].contains("setShader(new") || !l[i].contains(mark)) continue;
            boolean opaque = false;
            for (int j = Math.max(0, i - 8); j < i; j++) if (l[j].contains("setColor(0xFF000000)")) opaque = true;
            if (!opaque) { bad++; System.out.println("  not opaque before: " + file + ":" + (i + 1) + " " + l[i].trim()); }
        }
        return bad;
    }

    static int count(String file, String mark) throws IOException {
        int n = 0;
        for (String s : lines(file)) if (s.contains("setShader(new") && s.contains(mark)) n++;
        return n;
    }

    public static void main(String[] args) throws IOException {
        ok("the backdrop has its gradients (the night one, the day one, the one that follows the sky and the hills)", count("FluidScene.java", "") == 4);
        ok("every gradient of the Fluid Horizon backdrop is drawn with an opaque paint", unguarded("FluidScene.java", "") == 0);
        ok("the light of the sun, the shade behind the phone's clock and the scrubber's trail too",
                count("PosterRenderer.java", "sx, sy, 190f") == 1 && count("PosterRenderer.java", "0, 0, 0, end, new int[]") == 1 && count("PosterRenderer.java", "0, ny, 0, end") == 1
                        && unguarded("PosterRenderer.java", "sx, sy, 190f") == 0 && unguarded("PosterRenderer.java", "0, 0, 0, end, new int[]") == 0
                        && unguarded("PosterRenderer.java", "0, ny, 0, end") == 0);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
