package app.dinacharya.wallpaper;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Build 104: the Pro check goes on after the first one (it asks Google Play again when the person comes back, and again after an unclear answer),
 * a refund or an end of a plan turns Pro off with a notice, the Pro page shows what Play said, and the sleep screen's stars use fewer frames.
 * These read the source, because the Play and Android parts cannot run here.
 */
public class ProCheckTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String read(String name) throws Exception {
        return new String(Files.readAllBytes((Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java")).resolve("app/dinacharya/wallpaper/" + name)), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        String pro = read("Pro.java"), page = read("ProActivity.java"), home = read("LauncherActivity.java"), wall = read("PosterWallpaperService.java");
        ok("Pro asks Play again after an unclear answer, a few times and not for ever",
                pro.contains("askAgain();") && pro.contains("RETRIES = 3") && pro.contains("retriesLeft--") && pro.contains("RETRY_MS = 20000L"));
        ok("an unclear answer changes nothing: only an answered list reaches setPlan",
                pro.indexOf("askAgain();") < pro.indexOf("setPlan(key, has);") && pro.contains("return;\n                        }\n                        String said"));
        ok("Pro asks Play when the person returns to the home screen, at most every five minutes",
                home.contains("Pro.get(this).recheck();") && pro.contains("RECHECK_MS = 5 * 60000L") && pro.contains("lastCheck >= RECHECK_MS"));
        ok("a plan that ends gives a notice", pro.contains("if (wasAny && !(life || sub)) say(\"Pro has ended"));
        ok("the Pro page shows what Play said", page.contains("p.report()") && pro.contains("\"Google Play says: lifetime \""));
        ok("the sleep screen twinkles four times a second, not ten", wall.contains("SLEEP_FRAME_MS = 250L") && !wall.contains("100L"));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
