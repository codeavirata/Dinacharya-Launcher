package app.dinacharya.wallpaper;

import java.nio.file.Files;
import java.nio.file.Paths;

/** Build 105: what the anonymous usage numbers may hold, and that nothing else is wired in. */
public class TelemetryRulesTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String read(String rel) throws Exception {
        return new String(Files.readAllBytes((Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get(".") : Paths.get("..")).resolve(rel)), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        ok("the four steps of the way in are told once, the two about Pro each time",
                TelemetryRules.once("setup_started") && TelemetryRules.once("features_chosen") && TelemetryRules.once("setup_done") && TelemetryRules.once("home_set")
                && !TelemetryRules.once("pro_page_opened") && !TelemetryRules.once("pro_bought") && !TelemetryRules.once("other") && !TelemetryRules.eventAllowed("other"));
        ok("only installs from Google Play are counted",
                TelemetryRules.counted("com.android.vending", false, false) && !TelemetryRules.counted(null, false, false)
                && !TelemetryRules.counted("com.google.android.packageinstaller", false, false)
                && !TelemetryRules.counted("com.android.vending", true, false) && !TelemetryRules.counted("com.android.vending", false, true));
        ok("only the fixed events are allowed",
                TelemetryRules.eventAllowed("setup_done") && TelemetryRules.eventAllowed("pro_page_opened") && TelemetryRules.eventAllowed("pro_bought")
                && !TelemetryRules.eventAllowed("routine_saved") && !TelemetryRules.eventAllowed("") && !TelemetryRules.eventAllowed(null));
        ok("the plan value is monthly or lifetime and nothing else",
                "lifetime".equals(TelemetryRules.planValue("lifetime")) && "monthly".equals(TelemetryRules.planValue("monthly"))
                && TelemetryRules.planValue("Study") == null && TelemetryRules.planValue(null) == null);
        ok("collection follows the choice: on when nothing is saved, off when switched off",
                TelemetryRules.collect(-1) == TelemetryRules.DEFAULT_ON && TelemetryRules.collect(1) && !TelemetryRules.collect(0));

        String tele = read("app/src/main/java/app/dinacharya/wallpaper/Telemetry.java");
        ok("an event is sent only when allowed and switched on; no Firebase means nothing happens",
                tele.contains("!TelemetryRules.eventAllowed(event) || !enabled(c) || !counted(c)") && tele.contains("catch (RuntimeException | LinkageError e)"));
        ok("only the fixed calls are used (no user properties, no free-form parameters)",
                !tele.contains("setUserProperty") && !tele.contains("setUserId") && tele.split("putString\\(").length == 2);

        String manifest = read("app/src/main/AndroidManifest.xml");
        ok("collection is off in the manifest until the person's choice is read, and the advertising ID is off",
                manifest.contains("firebase_analytics_collection_enabled\"\n            android:value=\"false\"")
                && manifest.contains("google_analytics_adid_collection_enabled\"\n            android:value=\"false\""));
        String app = read("app/src/main/java/app/dinacharya/wallpaper/App.java");
        ok("the choice is read at the start of the app", app.contains("Telemetry.apply(this);"));

        String gradle = read("app/build.gradle");
        ok("Firebase is set up only when google-services.json is there",
                gradle.contains("if (file('google-services.json').exists())") && gradle.contains("firebase-analytics"));
        ok("there is a switch in Settings, and the privacy text names the numbers",
                read("app/src/main/java/app/dinacharya/wallpaper/SettingsPage.java").contains("Telemetry.setEnabled(a, on)")
                && read("docs/privacy.html").contains("Anonymous usage numbers") && read("store/listing.md").contains("Firebase Analytics"));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
