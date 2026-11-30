package app.dinacharya.wallpaper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The words the app uses for its own things are the same on every screen. This reads every string in the app's source and fails when one
 * of the retired words comes back (a "bell" for an alarm, "start-of-day alarm", "taken off", "phone time", "Performance" for Insights...).
 * Words in comments, in class names and in the few log labels are not screen text and are not checked.
 */
public class VocabularyTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    /** A retired word or phrase, and what the screens say instead. */
    static final String[][] RETIRED = {
            {"(?i)start-of-day alarm", "Wake-up alarm"},
            {"(?i)\\bbells?\\b", "alarm / alarm switch"},
            {"(?i)sub ?type", "activity type"},
            {"Take a rest", "Take a break"},
            {"take a rest", "take a break"},
            {"Rest first", "Break first"},
            {"Performance", "Insights"},
            {"(?i)phone time", "phone use"},
            {"(?i)phone screen time", "phone use"},
            {"Phone today", "Phone use today"},
            {"(?i)taken off", "skipped"},
            {"STARTED LATE", "Started late"},
            {"TODAY ONLY", "Today only"},
            {"Graphite & Amber", "Charcoal & Amber"},
            {"(?i)\\bflat poster\\b", "plain, flat look"},
            {"＋ One day only", "＋ New routine"},
            {"＋ Weekend routine", "＋ New routine"},
    };

    /** The text with every block comment blanked out, line breaks kept so that line numbers still match. */
    static String blankComments(String text) {
        Matcher m = Pattern.compile("(?s)/\\*.*?\\*/").matcher(text);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (m.find()) {
            out.append(text, last, m.start()).append(m.group().replaceAll("[^\\n]", " "));
            last = m.end();
        }
        return out.append(text.substring(last)).toString();
    }

    public static void main(String[] args) throws IOException {
        Path root = Files.isDirectory(Paths.get("app/src/main/java")) ? Paths.get("app/src/main/java") : Paths.get("../app/src/main/java");
        List<Path> files = new ArrayList<>();
        try (Stream<Path> w = Files.walk(root)) {
            w.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
        }
        ok("the source is found", files.size() > 100);
        Pattern literal = Pattern.compile("\"(?:[^\"\\\\\\n]|\\\\.)*\"");
        List<String> hits = new ArrayList<>();
        for (Path f : files) {
            String text = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
            text = blankComments(text);
            String[] lines = text.split("\n", -1);
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                int slashes = line.indexOf("//");
                Matcher m = literal.matcher(line);
                while (m.find()) {
                    if (slashes >= 0 && m.start() > slashes && !line.substring(0, m.start()).contains("\"")) continue;   // inside a // comment
                    String lit = m.group();
                    if (lit.startsWith("\"screen time\"")) continue;   // the label of an entry in the crash log
                    for (String[] r : RETIRED) {
                        if (Pattern.compile(r[0]).matcher(lit).find()) {
                            hits.add(f.getFileName() + ":" + (i + 1) + " says \"" + r[0] + "\", use " + r[1] + "  -> " + lit);
                        }
                    }
                }
            }
        }
        for (String h : hits) System.out.println("FAIL " + h);
        fails += hits.size();
        ok("no screen text uses a retired word", hits.isEmpty());
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
