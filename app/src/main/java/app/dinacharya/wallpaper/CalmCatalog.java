package app.dinacharya.wallpaper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The calm wallpapers of Simple mode. Six are drawn by the app itself, so there is always something to show with no network. More come
 * from the developer's own site as pictures, listed in a small text file (the manifest). Every line of that file is checked here before
 * anything is fetched: the name, the file name, the size and the fingerprint, so a changed or oversized file is never kept.
 * Uses no Android classes.
 */
public final class CalmCatalog {
    /** Where the list and the pictures are, and nowhere else: the app fetches only from this folder, over https. */
    public static final String ROOT = "https://dinacharya-invites.codeavirata.workers.dev/calm/";
    public static final String MANIFEST_URL = ROOT + "manifest.tsv";
    public static final String HEADER = "DINCALM1";

    /** The most a picture may be, and the most the list may be, and how many pictures the list may hold. */
    public static final int MAX_BYTES = 3_000_000;
    public static final int MAX_MANIFEST_CHARS = 16_000;
    public static final int MAX_ENTRIES = 40;

    public static final String DEFAULT_ID = "dawn";

    private CalmCatalog() {
    }

    /** A wallpaper that the app draws itself: three colours from the top down, and how it is built. */
    public static final class Scene {
        public final String id;
        public final String name;
        public final int top, mid, bottom;
        /** Whether the time and date are written in a light colour (on a dark picture) or a dark one. */
        public final boolean light;
        /** How many soft hills lie along the bottom (0 to 3). */
        public final int hills;
        public final boolean stars;

        Scene(String id, String name, int top, int mid, int bottom, boolean light, int hills, boolean stars) {
            this.id = id;
            this.name = name;
            this.top = top;
            this.mid = mid;
            this.bottom = bottom;
            this.light = light;
            this.hills = hills;
            this.stars = stars;
        }
    }

    public static final Scene[] BUILT_IN = {
            new Scene("dawn", "Soft dawn", 0xFFF6D7C3, 0xFFE8B7C4, 0xFFB9A8D6, false, 3, false),
            new Scene("lake", "Still lake", 0xFF14243A, 0xFF2E4A62, 0xFF5B7F8F, true, 2, false),
            new Scene("dunes", "Warm dunes", 0xFFF3E3C8, 0xFFE0B98A, 0xFFB98558, false, 3, false),
            new Scene("mist", "Misty hills", 0xFFE3EDE9, 0xFFA7C4BC, 0xFF5E8A84, false, 3, false),
            new Scene("sage", "Quiet sage", 0xFFD9E7DB, 0xFFB5CCB9, 0xFF8FAE97, false, 0, false),
            new Scene("night", "Still night", 0xFF0B1220, 0xFF1B2A44, 0xFF3B4F73, true, 2, true),
    };

    public static Scene builtIn(String id) {
        if (id == null) return null;
        for (Scene s : BUILT_IN) if (s.id.equals(id)) return s;
        return null;
    }

    /** One picture from the developer's site. */
    public static final class Entry {
        public final String id;
        public final String name;
        public final String file;
        public final boolean light;
        public final String sha256;
        public final int bytes;

        Entry(String id, String name, String file, boolean light, String sha256, int bytes) {
            this.id = id;
            this.name = name;
            this.file = file;
            this.light = light;
            this.sha256 = sha256;
            this.bytes = bytes;
        }

        public String url() {
            return ROOT + file;
        }
    }

    // ------------------------------------------------------------------ the list from the site

    /**
     * Reads the list. The first line is {@link #HEADER}; every other line is {@code id, name, file, ink, sha256, bytes} separated by tabs.
     * A line that is not right is left out, and the rest are kept; a list that does not start right, or is far too long, gives nothing.
     */
    public static List<Entry> parse(String text) {
        List<Entry> out = new ArrayList<>();
        if (text == null || text.length() > MAX_MANIFEST_CHARS) return out;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals(HEADER)) return out;
        Set<String> seen = new HashSet<>();
        for (int i = 1; i < lines.length && out.size() < MAX_ENTRIES; i++) {
            Entry e = line(lines[i]);
            if (e == null || builtIn(e.id) != null || !seen.add(e.id)) continue;
            out.add(e);
        }
        return out;
    }

    static Entry line(String raw) {
        if (raw == null) return null;
        String[] f = raw.replace("\r", "").split("\t", -1);
        if (f.length != 6) return null;
        if (!goodId(f[0]) || !goodName(f[1]) || !goodFile(f[2])) return null;
        boolean light;
        if (f[3].equals("light")) light = true;
        else if (f[3].equals("dark")) light = false;
        else return null;
        if (!goodHash(f[4])) return null;
        int bytes;
        try {
            bytes = Integer.parseInt(f[5]);
        } catch (NumberFormatException e) {
            return null;
        }
        if (bytes < 1 || bytes > MAX_BYTES) return null;
        return new Entry(f[0], f[1], f[2], light, f[4], bytes);
    }

    static boolean goodId(String s) {
        return s != null && s.matches("[a-z0-9-]{1,24}");
    }

    static boolean goodName(String s) {
        if (s == null || s.length() < 1 || s.length() > 24) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 32 || c == 127 || c == '<' || c == '>') return false;
        }
        return !s.trim().isEmpty();
    }

    static boolean goodFile(String s) {
        return s != null && s.matches("[a-z0-9-]{1,24}\\.jpg");
    }

    static boolean goodHash(String s) {
        return s != null && s.matches("[0-9a-f]{64}");
    }

    /** True for an address inside the pinned folder (and for nothing else). */
    public static boolean pinned(String url) {
        if (url == null || !url.startsWith(ROOT)) return false;
        String rest = url.substring(ROOT.length());
        return rest.matches("[a-z0-9-]{1,24}\\.(jpg|tsv)") && !url.contains("?") && !url.contains("#");
    }

    /** True when what came down is the picture the list promised: the same size and the same fingerprint. */
    public static boolean matches(Entry e, int size, String sha256hex) {
        return e != null && size == e.bytes && sha256hex != null && sha256hex.equalsIgnoreCase(e.sha256);
    }

    // ------------------------------------------------------------------ the choice

    /** The wallpaper to show: the one chosen when it is still there, otherwise the first drawn one. */
    public static String pick(String saved, Collection<String> downloaded) {
        if (saved != null && (builtIn(saved) != null || (downloaded != null && downloaded.contains(saved)))) return saved;
        return DEFAULT_ID;
    }

    // ------------------------------------------------------------------ colours

    /** A colour between two (0xAARRGGBB), {@code t} from 0 (all a) to 1 (all b). */
    public static int mix(int a, int b, float t) {
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        int out = 0;
        for (int shift = 24; shift >= 0; shift -= 8) {
            int ca = (a >>> shift) & 0xFF;
            int cb = (b >>> shift) & 0xFF;
            out |= (Math.round(ca + (cb - ca) * t) & 0xFF) << shift;
        }
        return out;
    }

    /** The colour of hill {@code i} of {@code n}: the nearest is the deepest, each one behind it lighter and closer to the sky. */
    public static int hillColor(Scene s, int i, int n) {
        float depth = n <= 1 ? 0f : (float) i / (n - 1);   // 0 for the one in front
        int base = mix(s.bottom, s.light ? 0xFF000000 : 0xFF3A3050, 0.28f);
        return mix(base, s.mid, depth * 0.7f);
    }
}
