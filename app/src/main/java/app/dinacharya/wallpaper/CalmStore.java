package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** What is kept on the phone for the calm wallpapers: the list from the site (as text) and the pictures that were fetched. */
final class CalmStore {
    static final String PREF_SCENE = "calm_scene";
    private static final String PREF_LIST = "calm_list";
    private static final String PREF_LIST_AT = "calm_list_at";
    private static final String DIR = "calm";

    private CalmStore() {
    }

    static File dir(Context c) {
        File d = new File(c.getApplicationContext().getFilesDir(), DIR);
        if (!d.isDirectory()) d.mkdirs();
        return d;
    }

    /** The chosen wallpaper, or the default. */
    static String chosen(Context c) {
        return CalmCatalog.pick(Store.prefs(c).getString(PREF_SCENE, null), haveIds(c));
    }

    static void choose(Context c, String id) {
        Store.prefs(c).edit().putString(PREF_SCENE, id).apply();
    }

    /** The pictures the site lists (from the last list that was fetched). */
    static List<CalmCatalog.Entry> listed(Context c) {
        return CalmCatalog.parse(Store.prefs(c).getString(PREF_LIST, ""));
    }

    static File file(Context c, CalmCatalog.Entry e) {
        return new File(dir(c), e.file);
    }

    /** Whether the picture is on the phone and is the size the list promised. */
    static boolean has(Context c, CalmCatalog.Entry e) {
        File f = file(c, e);
        return f.isFile() && f.length() == e.bytes;
    }

    static List<String> haveIds(Context c) {
        List<String> out = new ArrayList<>();
        try {
            for (CalmCatalog.Entry e : listed(c)) if (has(c, e)) out.add(e.id);
        } catch (RuntimeException ignored) {
            // an unreadable folder: only the drawn wallpapers
        }
        return out;
    }

    static CalmCatalog.Entry entry(Context c, String id) {
        for (CalmCatalog.Entry e : listed(c)) if (e.id.equals(id)) return e;
        return null;
    }

    /** Whether the chosen wallpaper is dark, so words and icons on it are light. */
    static boolean light(Context c) {
        String id = chosen(c);
        CalmCatalog.Scene s = CalmCatalog.builtIn(id);
        if (s != null) return s.light;
        CalmCatalog.Entry e = entry(c, id);
        return e != null ? e.light : CalmCatalog.builtIn(CalmCatalog.DEFAULT_ID).light;
    }

    /**
     * Whether words on the chosen wallpaper are light at this moment: a dark wallpaper always, and a light drawn one after dark, when it
     * follows the sun and turns dark itself. A picture stays as it is. The same rule as the time on it ({@link CalmPainter}).
     */
    static boolean lightNow(Context c, long now) {
        if (light(c)) return true;
        String id = chosen(c);
        if (CalmCatalog.builtIn(id) == null && entry(c, id) != null) return false;
        SkyNow sky = SkyStore.now(c, now);
        return sky != null && sky.night > CalmPainter.NIGHT;
    }

    /** Keeps the new list, and takes away pictures the list no longer has. */
    static void saveList(Context c, String text, List<CalmCatalog.Entry> entries) {
        SharedPreferences.Editor ed = Store.prefs(c).edit();
        ed.putString(PREF_LIST, text).putLong(PREF_LIST_AT, System.currentTimeMillis()).apply();
        try {
            File[] files = dir(c).listFiles();
            if (files == null) return;
            for (File f : files) {
                boolean listed = false;
                for (CalmCatalog.Entry e : entries) if (e.file.equals(f.getName())) listed = true;
                if (!listed) f.delete();
            }
        } catch (RuntimeException ignored) {
            // a leftover file is harmless
        }
    }

    static long listAge(Context c) {
        long at = Store.prefs(c).getLong(PREF_LIST_AT, 0L);
        return at == 0L ? Long.MAX_VALUE : Math.max(0L, System.currentTimeMillis() - at);
    }
}
