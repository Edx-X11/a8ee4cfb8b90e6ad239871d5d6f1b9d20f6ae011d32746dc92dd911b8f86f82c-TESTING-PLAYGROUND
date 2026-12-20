package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintineAtlasExt.*;

/**
 * Atlas extension art for Alpha v0.1.18: obsidian, ash and the waystone lift (extension tiles 55..58) and the icons of
 * items 371..376. Original art, drawn procedurally at 16 x 16 in memory; the atlas PNG files are never changed.
 */
public final class MarshintineAtlasExt3 {
    private MarshintineAtlasExt3() {}

    public static final int T_OBSIDIAN = 55, T_ASH = 56, T_LIFT_SIDE = 57, T_LIFT_TOP = 58;
    public static final int FIRST_TILE = 55, LAST_TILE = 58;

    public static int[] tile(int index) { return MarshintineAtlasExt.tile(index); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) {
            int[] t = tile(i);
            MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i));
        }
    }

    static int grain(int x, int y, int salt) { return (int) ((((x * 73 + y * 151 + salt * 977) * 2654435761L) >>> 27) & 31); }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        switch (i) {
            case T_OBSIDIAN -> {   // glassy near-black with violet depth and pale conchoidal glints
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int g = grain(x, y, 1);
                    int c = g < 6 ? 0xFF1A1424 : g < 20 ? 0xFF120E1A : 0xFF231A33;
                    t[y * 16 + x] = c;
                }
                int[][] glints = {{3, 2}, {4, 3}, {11, 5}, {12, 5}, {7, 10}, {8, 11}, {2, 13}, {13, 12}};
                for (int[] p : glints) px(t, p[0], p[1], 0xFF6E5A9A);
                px(t, 4, 2, 0xFFB8A8E0); px(t, 12, 4, 0xFFB8A8E0); px(t, 8, 10, 0xFFB8A8E0);
            }
            case T_ASH -> {   // soft settled ash, grey with cinder flecks
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int g = grain(x, y, 2);
                    int c = g < 3 ? 0xFF3C3A3A : g < 14 ? 0xFF7A7672 : g < 26 ? 0xFF85817C : 0xFF908C86;
                    if (g == 31) c = 0xFFB0542A;   // a cinder
                    t[y * 16 + x] = c;
                }
            }
            case T_LIFT_SIDE -> {   // dressed slate with a carved upward chevron and a rose-quartz inlay
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int c = (x == 0 || x == 15 || y == 0 || y == 15) ? 0xFF3E3C44 : shade(0xFF66646C, 0.92f + grain(x, y, 3) / 160f);
                    t[y * 16 + x] = c;
                }
                for (int k = 0; k < 5; k++) { px(t, 7 - k, 4 + k, 0xFFE89AC8); px(t, 8 + k, 4 + k, 0xFFE89AC8); px(t, 7 - k, 8 + k, 0xFF2E2C34); px(t, 8 + k, 8 + k, 0xFF2E2C34); }
            }
            case T_LIFT_TOP -> {   // the standing plate: a ring with a glowing rose centre
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    int c = d < 2.2 ? 0xFFF4B0D8 : d < 3.2 ? 0xFFC86EA6 : d < 5.6 ? 0xFF5A5860 : d < 6.6 ? 0xFF3A3840 : shade(0xFF66646C, 0.92f + grain(x, y, 4) / 160f);
                    t[y * 16 + x] = c;
                }
            }
            default -> { }
        }
        return t;
    }

    /** Icons of items 371..376, or null. */
    static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case MarshintineVerticality.ROPE_COIL -> {   // a coil of hemp rope
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, (y - 8.5) * 1.15);
                    if (d < 6.8 && d > 2.2) t[y * 16 + x] = ((int) (d * 2) & 1) == 0 ? 0xFFC8A464 : 0xFF9A7A42;
                }
                for (int y = 9; y < 15; y++) px(t, 13, y, 0xFFB08E52);
            }
            case MarshintineVerticality.GRAPPLING_HOOK -> {   // three iron tines on a shaft with a rope tail
                for (int y = 3; y < 12; y++) px(t, 7, y, 0xFF8C9098);
                for (int k = 0; k < 4; k++) { px(t, 7 - k, 3 + k / 2, 0xFFB4B8C0); px(t, 7 + k, 3 + k / 2, 0xFFB4B8C0); }
                px(t, 3, 2, 0xFFD8DCE4); px(t, 11, 2, 0xFFD8DCE4); px(t, 7, 1, 0xFFD8DCE4); px(t, 7, 2, 0xFFB4B8C0);
                for (int y = 12; y < 16; y++) px(t, 7 + (y - 12) / 2, y, 0xFFC8A464);
            }
            case MarshintineVerticality.WAYSTONE_LIFT -> { int[] s = terrain16(T_LIFT_SIDE); for (int i = 0; i < 256; i++) t[i] = s[i]; }
            case MarshintineVerticality.DEPTH_SLICE_MAP -> {   // a parchment with layered strata and a depth marker
                for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) t[y * 16 + x] = 0xFFE2D2A6;
                int[] band = {0xFF6E9A54, 0xFF7A5A3C, 0xFF6E6A66, 0xFF4A4A52, 0xFF3A3040, 0xFFF07A2A};
                for (int y = 4; y < 13; y++) for (int x = 3; x < 13; x++) t[y * 16 + x] = band[Math.min(5, (y - 4) * 6 / 9)];
                for (int x = 2; x < 14; x++) px(t, x, 8, 0xFFF4F0E6);
                px(t, 1, 8, 0xFFE84A4A); px(t, 14, 8, 0xFFE84A4A);
            }
            case MarshintineVerticality.OBSIDIAN -> { int[] s = terrain16(T_OBSIDIAN); for (int i = 0; i < 256; i++) t[i] = s[i]; }
            case MarshintineVerticality.HIGHLAND_ASH -> { int[] s = terrain16(T_ASH); for (int i = 0; i < 256; i++) t[i] = s[i]; }
            default -> { return null; }
        }
        return t;
    }
}
