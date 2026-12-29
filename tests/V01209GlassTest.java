package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.209 the glass family at full detail, built over the sheet's own glass. */
public class V01209GlassTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    public static void main(String[] args) throws Exception {
        int[] base = new int[64 * 64];
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) base[y * 64 + x] = (x < 4 || y < 4 || x > 59 || y > 59) ? 0xFF4A3424 : (x == y ? 0x80FFFFFF : 0);
        int g = MarshintineGlassworks.GLASSES;
        check("there are glasses to paint", g >= 20);
        boolean frameKept = true, paneSeeThrough = true, detail = true;
        for (int k = 0; k < g; k++) {
            int[] t = MarshintineHdArt.glass(k, base);
            int a = t[0] >>> 24; frameKept &= a == 255;
            int mid = t[32 * 64 + 20] >>> 24; if (k != 3) paneSeeThrough &= mid > 0 && mid < 255;
            Set<Integer> cols = new HashSet<>(); for (int c : t) cols.add(c); detail &= cols.size() >= 3 && t.length == 4096;
        }
        check("every glass keeps a solid frame", frameKept);
        check("every pane stays see-through", paneSeeThrough);
        check("every glass has its own detail", detail);
        int[] amber = MarshintineHdArt.glass(MarshintineGlassworks.KINDS + 6, base);
        int c = amber[32 * 64 + 20];
        check("a tinted glass carries its tint", ((c >> 16) & 255) > (c & 255) + 60);
        String src = java.nio.file.Files.readString(java.nio.file.Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineHdArt.java"));
        check("painted from the sheet's own glass", src.contains("MarshintineAtlasMap.terrainTile(MarshintineGlassworks.GLASS, 1)") && src.contains("put(sheet, w, cell, MarshintineGlassworks.TILE_FIRST + g, glass(g, base))"));
        System.out.println("V01209GlassTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01209 GLASS CHECKS PASSED");
    }
}
