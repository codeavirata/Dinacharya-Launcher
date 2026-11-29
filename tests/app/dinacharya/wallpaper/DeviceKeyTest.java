package app.dinacharya.wallpaper;

public class DeviceKeyTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }
    static boolean hex64(String s) { return s != null && s.matches("[0-9a-f]{64}"); }

    public static void main(String[] a) {
        String id = "0123456789abcdef";
        ok("the phone's id becomes 64 hex letters", hex64(DeviceKey.hardware(id)));
        ok("the hash is the one the server and a reinstall will see again (fixed text in front, SHA-256)", DeviceKey.hardware(id).equals("e91a6aee1faf494ce8a83ccf5c886b9c1dc5260d8dfcb8a96e45dd10c3b0872d"));
        ok("the same id always gives the same hash, in any case and with spaces round it", DeviceKey.hardware(" 0123456789ABCDEF ").equals(DeviceKey.hardware(id)));
        ok("another phone gives another hash", !DeviceKey.hardware("0123456789abcdee").equals(DeviceKey.hardware(id)));
        ok("no id, a short id and the words some phones return are no id at all", DeviceKey.hardware(null).isEmpty() && DeviceKey.hardware("").isEmpty()
                && DeviceKey.hardware("abc123").isEmpty() && DeviceKey.hardware("unknown").isEmpty() && DeviceKey.hardware("null").isEmpty());
        ok("the id that a faulty Android version gave to many phones is not used (it would join strangers into one person)", DeviceKey.hardware("9774d56d682e549c").isEmpty() && DeviceKey.hardware("9774D56D682E549C").isEmpty());
        ok("an id of one repeated letter is no id", DeviceKey.hardware("0000000000000000").isEmpty() && DeviceKey.hardware("ffffffffffffffff").isEmpty());
        ok("the account's id becomes 64 hex letters and is the hash the server expects", hex64(DeviceKey.account("110000000000000000001")) && DeviceKey.account("110000000000000000001").equals("78c5eb087ff1181177d74fd7e1cb2e8fdfe6ba48984847dad8304b5160ce6c97"));
        ok("the account hash ignores spaces round the id", DeviceKey.account("  110000000000000000001 ").equals(DeviceKey.account("110000000000000000001")));
        ok("nobody signed in, or an absurd id, is no account", DeviceKey.account(null).isEmpty() && DeviceKey.account("").isEmpty() && DeviceKey.account("   ").isEmpty() && DeviceKey.account("1".repeat(201)).isEmpty());
        ok("the same text as a phone id and as an account id gives two different hashes (they can never be taken for each other)", !DeviceKey.hardware("0123456789abcdef").equals(DeviceKey.account("0123456789abcdef")));
        ok("what is sent holds neither the phone's id nor the account's id", !DeviceKey.hardware(id).contains(id) && !DeviceKey.account("110000000000000000001").contains("110000000000000000001"));
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
    }
}
