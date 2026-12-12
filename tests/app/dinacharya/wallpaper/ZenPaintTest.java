package app.dinacharya.wallpaper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * A guard for a mistake that was made once and hid the sand of the hourglass and made the candle see-through: on Android a paint's own colour alpha
 * multiplies what a shader paints, so a gradient drawn after a faint colour comes out faint. Every gradient in ZenViews must be set through
 * {@code shader(...)} (which makes the colour opaque first); a bare {@code p.setShader(<something>)} other than null is not allowed.
 */
public class ZenPaintTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    public static void main(String[] args) throws Exception {
        Path f = Paths.get("../app/src/main/java/app/dinacharya/wallpaper/ZenViews.java");
        if (!Files.exists(f)) f = Paths.get("app/src/main/java/app/dinacharya/wallpaper/ZenViews.java");
        String src = new String(Files.readAllBytes(f), "UTF-8");
        int bare = 0;
        int via = 0;
        for (String line : src.split("\n")) {
            String t = line.trim();
            if (t.startsWith("*") || t.startsWith("//") || t.startsWith("/*")) continue;
            int at = t.indexOf("p.setShader(");
            if (at >= 0 && !t.startsWith("p.setShader(null)") && !t.contains("void shader(")) bare++;
            if (t.contains("shader(new ")) via++;
        }
        ok("no gradient is set with a bare setShader", bare == 1);   // the one inside shader() itself
        ok("the gradients go through shader()", via >= 15);
        ok("shader() makes the colour opaque first", src.contains("void shader(Shader s) {\n            p.setColor(0xFFFFFFFF);\n            p.setShader(s);"));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
