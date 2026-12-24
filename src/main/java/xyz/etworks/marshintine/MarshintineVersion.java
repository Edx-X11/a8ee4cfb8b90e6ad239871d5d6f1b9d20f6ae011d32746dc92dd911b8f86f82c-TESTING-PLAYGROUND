package xyz.etworks.marshintine;

/** Single source of the game version shown in the window title, menus and F3 overlay. */
public final class MarshintineVersion {
    private MarshintineVersion() {}
    public static final String NUMBER = "0.1.108";
    public static final String NAME = "Alpha v" + NUMBER;          // "Alpha v0.1.3"
    public static final String UPPER = "ALPHA V" + NUMBER;          // for the pixel font

    /** v0.1.100: compares version numbers part by part (so 0.1.100 comes after 0.1.99, which text order gets wrong). */
    public static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i].replaceAll("\\D.*", "")) : 0, q = i < y.length ? Integer.parseInt(y[i].replaceAll("\\D.*", "")) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }
    /** Whether this build is the given version or later. */
    public static boolean atLeast(String v) { return compare(NUMBER, v) >= 0; }
}
