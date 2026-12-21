package app.dinacharya.wallpaper;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The list of calm wallpapers from the site: what is accepted, what is refused, and the clock the wallpaper writes. Run by tests/run-core-tests.sh. */
public final class CalmCatalogTest {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (!ok) {
            fails++;
            System.out.println("FAIL " + what);
        }
    }

    private static final String H64 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private static String row(String id, String name, String file, String ink, String sha, String bytes) {
        return id + "\t" + name + "\t" + file + "\t" + ink + "\t" + sha + "\t" + bytes;
    }

    public static void main(String[] args) {
        // the drawn ones
        check(CalmCatalog.BUILT_IN.length == 6, "six drawn wallpapers");
        check(CalmCatalog.builtIn(CalmCatalog.DEFAULT_ID) != null, "the default is one of them");
        check(CalmCatalog.builtIn("nope") == null && CalmCatalog.builtIn(null) == null, "an unknown id is not one");
        for (CalmCatalog.Scene s : CalmCatalog.BUILT_IN) {
            check(CalmCatalog.goodId(s.id) && CalmCatalog.goodName(s.name), "a good id and name for " + s.id);
            check(s.hills >= 0 && s.hills <= 3, "hills 0..3 for " + s.id);
        }

        // a good list
        String good = CalmCatalog.HEADER + "\n"
                + row("meadow", "Quiet meadow", "meadow.jpg", "dark", H64, "180000") + "\n"
                + row("harbour", "Evening harbour", "harbour.jpg", "light", H64, "210000") + "\n";
        List<CalmCatalog.Entry> list = CalmCatalog.parse(good);
        check(list.size() == 2, "two good lines read");
        check(list.size() == 2 && list.get(0).id.equals("meadow") && !list.get(0).light && list.get(1).light, "fields and ink read");
        check(list.size() == 2 && list.get(0).url().equals(CalmCatalog.ROOT + "meadow.jpg"), "the address is the pinned folder + the file");
        check(list.size() == 2 && CalmCatalog.pinned(list.get(0).url()), "that address is pinned");

        // a list that is not right gives nothing
        check(CalmCatalog.parse(null).isEmpty() && CalmCatalog.parse("").isEmpty(), "nothing in, nothing out");
        check(CalmCatalog.parse("DINCALM2\n" + row("a", "A", "a.jpg", "dark", H64, "5")).isEmpty(), "a wrong header gives nothing");
        check(CalmCatalog.parse(row("a", "A", "a.jpg", "dark", H64, "5")).isEmpty(), "no header gives nothing");
        StringBuilder big = new StringBuilder(CalmCatalog.HEADER + "\n");
        while (big.length() <= CalmCatalog.MAX_MANIFEST_CHARS) big.append(row("a", "A", "a.jpg", "dark", H64, "5")).append("\n");
        check(CalmCatalog.parse(big.toString()).isEmpty(), "a far too long list gives nothing");

        // a bad line is left out, the rest kept
        String mixed = CalmCatalog.HEADER + "\n"
                + row("ok-one", "Fine", "ok-one.jpg", "dark", H64, "1000") + "\n"
                + row("UPPER", "Bad id", "x.jpg", "dark", H64, "1000") + "\n"
                + row("two", "Bad file", "../two.jpg", "dark", H64, "1000") + "\n"
                + row("three", "Bad ext", "three.png", "dark", H64, "1000") + "\n"
                + row("four", "Bad ink", "four.jpg", "grey", H64, "1000") + "\n"
                + row("five", "Bad hash", "five.jpg", "dark", "abc", "1000") + "\n"
                + row("six", "Too big", "six.jpg", "dark", H64, String.valueOf(CalmCatalog.MAX_BYTES + 1)) + "\n"
                + row("seven", "Zero", "seven.jpg", "dark", H64, "0") + "\n"
                + row("eight", "Not a number", "eight.jpg", "dark", H64, "12x") + "\n"
                + row("nine", "<b>Tag</b>", "nine.jpg", "dark", H64, "1000") + "\n"
                + row("ten", "", "ten.jpg", "dark", H64, "1000") + "\n"
                + "only\ttwo\tfields\n"
                + row("ok-two", "Also fine", "ok-two.jpg", "light", H64.toUpperCase(Locale.ROOT), "1000") + "\n"
                + row("ok-three", "Fine too", "ok-three.jpg", "light", H64, "1000") + "\r\n";
        List<CalmCatalog.Entry> kept = CalmCatalog.parse(mixed);
        check(kept.size() == 2 && kept.get(0).id.equals("ok-one") && kept.get(1).id.equals("ok-three"), "only the right lines are kept (" + kept.size() + ")");

        // duplicates and the drawn ids
        String dup = CalmCatalog.HEADER + "\n"
                + row("meadow", "One", "meadow.jpg", "dark", H64, "100") + "\n"
                + row("meadow", "Two", "meadow2.jpg", "dark", H64, "100") + "\n"
                + row("dawn", "Pretends to be drawn", "dawn.jpg", "dark", H64, "100") + "\n";
        check(CalmCatalog.parse(dup).size() == 1, "a repeated id and a drawn id are left out");

        // at most 40
        StringBuilder many = new StringBuilder(CalmCatalog.HEADER + "\n");
        for (int i = 0; i < 60; i++) many.append(row("p" + i, "P" + i, "p" + i + ".jpg", "dark", H64, "100")).append("\n");
        check(CalmCatalog.parse(many.toString()).size() == CalmCatalog.MAX_ENTRIES, "no more than 40 are read");

        // what may be fetched
        check(CalmCatalog.pinned(CalmCatalog.MANIFEST_URL), "the list itself is pinned");
        check(CalmCatalog.pinned(CalmCatalog.ROOT + "a-b9.jpg"), "a picture in the folder is pinned");
        check(!CalmCatalog.pinned(null), "null is not");
        check(!CalmCatalog.pinned("http://dinacharya-invites.codeavirata.workers.dev/calm/a.jpg"), "plain http is not");
        check(!CalmCatalog.pinned("https://evil.example/calm/a.jpg"), "another host is not");
        check(!CalmCatalog.pinned("https://dinacharya-invites.codeavirata.workers.dev.evil.example/calm/a.jpg"), "a look-alike host is not");
        check(!CalmCatalog.pinned(CalmCatalog.ROOT + "../a.jpg") && !CalmCatalog.pinned(CalmCatalog.ROOT + "x/a.jpg"), "no climbing out of the folder");
        check(!CalmCatalog.pinned(CalmCatalog.ROOT + "a.jpg?x=1") && !CalmCatalog.pinned(CalmCatalog.ROOT + "a.jpg#x"), "no query and no fragment");
        check(!CalmCatalog.pinned(CalmCatalog.ROOT + "a.png") && !CalmCatalog.pinned(CalmCatalog.ROOT), "only .jpg and .tsv files");

        // what came down
        CalmCatalog.Entry e = list.get(0);
        check(CalmCatalog.matches(e, 180000, H64), "same size and fingerprint is accepted");
        check(CalmCatalog.matches(e, 180000, H64.toUpperCase(Locale.ROOT)), "the fingerprint's letter case does not matter");
        check(!CalmCatalog.matches(e, 180001, H64), "another size is refused");
        check(!CalmCatalog.matches(e, 180000, H64.replace('0', '1')), "another fingerprint is refused");
        check(!CalmCatalog.matches(e, 180000, null) && !CalmCatalog.matches(null, 1, H64), "nothing is refused");

        // the choice
        List<String> have = Arrays.asList("meadow");
        check(CalmCatalog.pick("meadow", have).equals("meadow"), "a downloaded one that is there is kept");
        check(CalmCatalog.pick("harbour", have).equals(CalmCatalog.DEFAULT_ID), "one that is gone falls back to the default");
        check(CalmCatalog.pick("lake", have).equals("lake"), "a drawn one is always there");
        check(CalmCatalog.pick(null, null).equals(CalmCatalog.DEFAULT_ID), "nothing chosen gives the default");

        // colours
        check(CalmCatalog.mix(0xFF000000, 0xFFFFFFFF, 0f) == 0xFF000000 && CalmCatalog.mix(0xFF000000, 0xFFFFFFFF, 1f) == 0xFFFFFFFF, "mix ends");
        check(CalmCatalog.mix(0xFF000000, 0xFFFFFFFF, 0.5f) == 0xFF808080, "mix middle");
        check(CalmCatalog.mix(0xFF102030, 0xFF405060, -3f) == 0xFF102030 && CalmCatalog.mix(0xFF102030, 0xFF405060, 9f) == 0xFF405060, "mix is clamped");
        for (CalmCatalog.Scene s : CalmCatalog.BUILT_IN) {
            for (int i = 0; i < 3; i++) check((CalmCatalog.hillColor(s, i, 3) >>> 24) == 0xFF, "hills are opaque for " + s.id);
        }

        // the clock
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        long t = java.time.ZonedDateTime.of(2026, 12, 21, 7, 5, 30, 0, ist).toInstant().toEpochMilli();
        check(CalmClock.time(t, ist, true).equals("07:05"), "24-hour time");
        check(CalmClock.time(t, ist, false).equals("7:05"), "12-hour time");
        long noon = java.time.ZonedDateTime.of(2026, 12, 21, 12, 0, 0, 0, ist).toInstant().toEpochMilli();
        long mid = java.time.ZonedDateTime.of(2026, 12, 21, 0, 9, 0, 0, ist).toInstant().toEpochMilli();
        long pm = java.time.ZonedDateTime.of(2026, 12, 21, 19, 45, 0, 0, ist).toInstant().toEpochMilli();
        check(CalmClock.time(noon, ist, false).equals("12:00"), "noon is 12:00");
        check(CalmClock.time(mid, ist, false).equals("12:09"), "just after midnight is 12:09");
        check(CalmClock.time(mid, ist, true).equals("00:09"), "just after midnight, 24-hour");
        check(CalmClock.time(pm, ist, false).equals("7:45"), "evening on a 12-hour clock");
        check(CalmClock.date(t, ist, Locale.ENGLISH).equals("Monday, 21 December"), "the date");
        check(CalmClock.nextMinute(t) % 60000L == 0 && CalmClock.nextMinute(t) > t && CalmClock.nextMinute(t) - t <= 60000L, "the next minute");
        check(CalmClock.nextMinute(120000L) == 180000L, "exactly on a minute, the next one");

        // the list that is really on the site (server/public/calm), with its pictures: every line is accepted and every picture is the one promised
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get("../server/public/calm");
            String real = new String(java.nio.file.Files.readAllBytes(dir.resolve("manifest.tsv")), java.nio.charset.StandardCharsets.UTF_8);
            List<CalmCatalog.Entry> site = CalmCatalog.parse(real);
            int lines = 0;
            for (String l : real.split("\n")) if (!l.isEmpty() && !l.equals(CalmCatalog.HEADER)) lines++;
            check(!site.isEmpty() && site.size() == lines, "every line of the site's list is accepted (" + site.size() + " of " + lines + ")");
            for (CalmCatalog.Entry en : site) {
                byte[] data = java.nio.file.Files.readAllBytes(dir.resolve(en.file));
                StringBuilder hex = new StringBuilder();
                for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b));
                check(CalmCatalog.matches(en, data.length, hex.toString()), "the picture " + en.file + " is the one the list promises");
                check(CalmCatalog.pinned(en.url()), en.file + " is fetched from the pinned folder");
            }
        } catch (java.io.IOException | java.security.NoSuchAlgorithmException ex) {
            check(false, "the site's list could not be checked: " + ex);
        }

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
