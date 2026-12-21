package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.Map;

/**
 * Alpha v0.1.62: NeroStone, a synthetic sun (Māddie's idea). A block of bottled daylight: it glows like a crystal lamp,
 * and it <b>shines down like the open sky</b>. Every cell beneath it, all the way down to the first thing in the way,
 * gets full sky light, and that light spreads sideways and round corners just as daylight does from a cave mouth. It
 * follows the day: bright at noon, dim at dusk, dark at night (the sky light it gives is the same sky light the sun
 * gives, so the time of day applies to it). Set a ceiling of it over a farm underground and the crops see the sun.
 *
 * <p>Craft: a Crystal Lamp ringed by four Rose Gold Ingots. Deep biospheres far underground are lit by great arrays of
 * it. Stone-host state {@link #S_NEROSTONE}, terrain tile {@link #T_NEROSTONE}, item {@link #NEROSTONE}. Written from
 * scratch.
 */
public final class MarshintineNeroStone {
    private MarshintineNeroStone() {}

    public static final int S_NEROSTONE = 53, T_NEROSTONE = 108, NEROSTONE = 451;
    /** How far down a NeroStone's sunlight reaches. */
    public static final int REACH = 160;

    public static boolean is(int id, int meta) { return (id & 0xFF) == MarshintineStates114.STONE_HOST && meta == S_NEROSTONE; }
    /** It glows like a crystal lamp. */
    public static int lightAs(int meta) { return meta == S_NEROSTONE ? MarshintineGameApp.CRYSTAL_LAMP : 0; }
    public static int[] cubeTile(int meta, int dir) { return meta == S_NEROSTONE ? MarshintineAtlasExt.tile(T_NEROSTONE) : null; }
    public static int dropFor(int meta) { return meta == S_NEROSTONE ? NEROSTONE : 0; }

    static void paintTerrain(int[] sheet, int w, int cell) {
        int[] t = MarshintineAtlasExt.tile(T_NEROSTONE); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16());
    }

    /** Bottled daylight: a white-hot heart, warm gold rays, a pale rim, set in a fine bronze lattice. */
    public static int[] terrain16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, d = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            double ray = Math.pow(Math.max(0, Math.cos(a * 8)), 6);
            int c;
            if (x == 0 || y == 0 || x == 15 || y == 15) c = 0xFFB08A3E;                           // the bronze frame
            else if (d < 2.6) c = 0xFFFFFFF4;                                                      // the heart
            else if (d < 4.6 || (ray > 0.55 && d < 7.2)) c = MarshintineOldKeeps.shade(0xFFFFF0A8, 1.0f - (float) (d / 40));
            else c = MarshintineOldKeeps.shade(0xFFFFD873, 0.92f + MarshintineOldKeeps.grain(x, y, 0x5E40) / 260f);
            if ((x == 5 || x == 10) && (y == 5 || y == 10)) c = 0xFFFFFBE6;                        // four bright studs
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static int[] icon16() {
        int[] c = new int[256];
        MarshintineAtlasExt.cube(c, terrain16(), terrain16());
        return c;
    }

    /** A Crystal Lamp ringed by four Rose Gold Ingots (shapeless) makes one NeroStone. */
    public static int[] recipe(int[] p, int h, int w) {
        Map<Integer, Integer> c = new HashMap<>(); int n = 0;
        for (int v : p) if (v != 0) { c.merge(v, 1, Integer::sum); n++; }
        if (n == 5 && c.getOrDefault(MarshintineGameApp.CRYSTAL_LAMP & 0xFF, 0) == 1 && c.getOrDefault(87, 0) == 4) return new int[]{NEROSTONE, 1};
        return null;
    }
}
