package app.dinacharya.wallpaper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * The two ids the invite server uses to know a person again after the app is deleted and installed again: the phone's own id
 * (Android's ANDROID_ID, which stays the same across a reinstall of this app until the phone is reset) and the Google account's
 * id (the "sub" that Google gives at sign-in; not the email). Only a one-way hash of each leaves the phone, 64 hex letters, made
 * with a fixed text in front so the hash means nothing anywhere else. Uses no Android classes.
 */
public final class DeviceKey {
    private static final String HW = "dinacharya/hw/1:";
    private static final String AC = "dinacharya/acct/1:";

    private DeviceKey() {
    }

    /** The hash of the phone's id, or "" when there is no usable one (the random id of the install is then all there is). */
    public static String hardware(String androidId) {
        return usableAndroidId(androidId) ? sha256(HW + androidId.trim().toLowerCase(java.util.Locale.ROOT)) : "";
    }

    /** The hash of the Google account's id, or "" when nobody is signed in. */
    public static String account(String sub) {
        if (sub == null) return "";
        String s = sub.trim();
        return s.isEmpty() || s.length() > 200 ? "" : sha256(AC + s);
    }

    /**
     * False for what is no id at all: nothing, too short, all one letter, the words some phones return, and the one value that a
     * well-known faulty Android version gave to many phones at once (shared by strangers, so it would join them into one person).
     */
    static boolean usableAndroidId(String id) {
        if (id == null) return false;
        String s = id.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.length() < 8) return false;
        if (s.equals("9774d56d682e549c") || s.equals("unknown") || s.equals("null") || s.equals("undefined")) return false;
        boolean same = true;
        for (int i = 1; i < s.length(); i++) if (s.charAt(i) != s.charAt(0)) { same = false; break; }
        return !same;
    }

    static String sha256(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(64);
            for (byte x : d) {
                b.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
            }
            return b.toString();
        } catch (NoSuchAlgorithmException e) {
            return "";
        }
    }
}
