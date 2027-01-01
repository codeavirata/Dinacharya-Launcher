package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Map;

/**
 * The person's own profile on this phone ("profile.xml", which no device backup copies): the name in groups, a symbol, a colour, the exam, the member
 * ID, and what a new group sees at first. The server has the same once the person is signed in to the groups; without Pro it stays on the phone.
 */
final class ProfileStore {
    /** The symbols, as the server knows them; the first stands for the letter of the name. */
    static final String[] FACES = {"", "m", "f", "o", "book", "star", "sun", "moon", "fire", "cup", "goal", "lamp"};
    static final String[] FACE_NAMES = {"Letter", "Male", "Female", "Other", "Book", "Star", "Sunshine", "Moon", "Flame", "Cup", "Target", "Lamp"};
    private static final int[] GLYPHS = {-1, Glyph.MAN, Glyph.WOMAN, Glyph.PERSON, Glyph.BOOK, Glyph.STAR, Glyph.SUN, Glyph.MOON, Glyph.FLAME, Glyph.CUP, Glyph.TARGET, Glyph.LAMP};
    static final int TINTS = 6;

    private ProfileStore() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("profile", Context.MODE_PRIVATE);
    }

    /** The icon of a symbol, or -1 for the letter (also for one a newer version knows). */
    static int glyph(String face) {
        for (int i = 1; i < FACES.length; i++) if (FACES[i].equals(face)) return GLYPHS[i];
        return -1;
    }

    /** The person has set the profile up. */
    static boolean made(Context c) {
        return p(c).getBoolean("made", false);
    }

    /** The name in groups; before one was typed, the first name of the Google account. */
    static String name(Context c) {
        String s = CircleStore.name(c);
        if (s.isEmpty()) s = p(c).getString("name", "");
        return s.isEmpty() ? new AccountStore(c).firstName() : s;
    }

    static String face(Context c) {
        return p(c).getString("face", "");
    }

    static int tint(Context c) {
        return p(c).getInt("tint", -1);
    }

    static String exam(Context c) {
        return p(c).getString("exam", "");
    }

    /** The member ID, or "" before the first sign-in to the groups. */
    static String tag(Context c) {
        return p(c).getString("tag", "");
    }

    /** What the groups this person joins from now on see: the study hours, and when they study. */
    static boolean hours(Context c) {
        return p(c).getBoolean("hours", true);
    }

    static boolean live(Context c) {
        return p(c).getBoolean("live", true);
    }

    static void share(Context c, boolean hours, boolean live) {
        p(c).edit().putBoolean("hours", hours).putBoolean("live", live).apply();
    }

    static void save(Context c, String name, String face, int tint, String exam) {
        p(c).edit().putString("name", name).putString("face", face).putInt("tint", tint).putString("exam", exam).putBoolean("made", true).apply();
        if (!exam.isEmpty()) c.getSharedPreferences("circle", Context.MODE_PRIVATE).edit().putString("exam", exam).apply();   // groups for it are shown first
    }

    /** What the server says about the profile. One that was never set up there does not replace what was set up here. */
    static void take(Context c, Map<String, Object> m, String name) {
        if (CircleClient.str(m, "tag").isEmpty()) return;
        SharedPreferences.Editor e = p(c).edit().putString("tag", CircleClient.str(m, "tag"));
        if (CircleClient.yes(m, "made")) {
            e.putString("face", CircleClient.str(m, "face")).putInt("tint", (int) MiniJson.num(m, "tint", -1)).putString("exam", CircleClient.str(m, "exam")).putBoolean("made", true);
            if (!name.isEmpty()) e.putString("name", name);
        }
        e.apply();
    }

    static void forget(Context c) {
        p(c).edit().clear().apply();
    }

    /** This person as the others see them. */
    static CircleClient.Person me(Context c) {
        CircleClient.Person p = new CircleClient.Person();
        p.me = true;
        p.name = name(c);
        p.face = face(c);
        p.tint = tint(c);
        p.tag = tag(c);
        return p;
    }
}
