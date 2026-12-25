package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The background chosen for the schedule (Simple, Day sky, Scenic) is a setting of its own, kept apart from the routine. Until build 103 a backup
 * did not hold it, so after a restore or a new phone the schedule came back on the flat Simple look.
 */
public class BackupStyleTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    static String read(String name) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        return new String(Files.readAllBytes(root.resolve("app/dinacharya/wallpaper/" + name)), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException {
        for (int style = 0; style < DaySky.COUNT; style++) {
            ok("every look survives the trip through a backup: " + DaySky.NAMES[style], DaySky.fromBackup(DaySky.backupText(style)) == style);
        }
        ok("a backup made before the look was kept has none, so this phone's choice stays", DaySky.fromBackup(null) == -1);
        ok("text that is not a look is ignored", DaySky.fromBackup("".getBytes(StandardCharsets.UTF_8)) == -1
                && DaySky.fromBackup("Scenic".getBytes(StandardCharsets.UTF_8)) == -1 && DaySky.fromBackup("7".getBytes(StandardCharsets.UTF_8)) == -1
                && DaySky.fromBackup("-1".getBytes(StandardCharsets.UTF_8)) == -1);
        ok("a newline after the number is fine", DaySky.fromBackup("2\n".getBytes(StandardCharsets.UTF_8)) == DaySky.SCENIC);
        ok("an unknown look is written as the default, never as a number that cannot be read back", DaySky.fromBackup(DaySky.backupText(9)) == DaySky.DEFAULT);

        // The file's name is one the archive accepts, and an older app that finds it simply does not use it.
        ok("the archive accepts the file", BackupArchive.allowed(DaySky.BACKUP_FILE));
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("prefs/routine.txt", Routine.sample().serialize().getBytes(StandardCharsets.UTF_8));
        files.put(DaySky.BACKUP_FILE, DaySky.backupText(DaySky.SCENIC));
        BackupArchive.Contents back;
        try {
            Map<String, String> info = new LinkedHashMap<>();
            info.put("app", "1.0");
            back = BackupArchive.unpack(BackupArchive.pack(files, info));
        } catch (IOException e) {
            back = null;
        }
        ok("a backup that holds the look packs and unpacks with it", back != null && DaySky.fromBackup(back.files.get(DaySky.BACKUP_FILE)) == DaySky.SCENIC);

        // The code that collects and applies it.
        String data = read("BackupData.java");
        ok("a backup collects the theme the person chose, and its colours",
                data.contains("out.put(LookStore.BACKUP_FILE, Looks.backup(LookStore.saved(c), LookStore.mode(c), LookStore.kept(c),")
                        && data.contains("LookStore.savedColour(c, Looks.CLEAN), LookStore.savedColour(c, Looks.TWILIGHT))"));
        ok("a restore puts the colours back", data.contains("LookStore.K_COLOUR + Looks.CLEAN, look[3]") && data.contains("LookStore.K_COLOUR + Looks.TWILIGHT, look[4]"));
        ok("a restore puts the theme back, and leaves this phone's choice when the backup has none",
                data.contains("Looks.fromBackup(") && data.contains("if (look != null) {") && data.contains("putInt(LookStore.K_DESIGN, look[0])"));

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
