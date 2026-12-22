package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.62: NeroStone, a synthetic sun. */
public class V0162NeroStoneTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static InfiniteChunkWorld w;
    static boolean MAXMODE = false;
    static long key(int cx, int cz) { return InfiniteChunkWorld.key(cx, cz); }
    static MarshintineMeshBuilder.MeshData mesh(int cx, int cz) {
        return MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, w.chunks.get(key(cx, cz)), 12345L, 0, 70, 0, 0, 0f, true), 1);
    }
    /** Average sky light of the floor's top faces at height y inside the box. */
    static float floorSky(MarshintineMeshBuilder.MeshData md, int y, int x0, int x1, int z0, int z1) {
        float sum = 0, areaSum = 0; int n = 0; int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        for (int pass = 0; pass < 2; pass++) {   // the main mesh and the deep (cave) mesh
        float[] op = pass == 0 ? md.opaque : md.deep; int verts = pass == 0 ? md.opaqueVertices : md.deepVertices;
        record D(float[] opaque) {} D d = new D(op);
        for (int q = 0; q + 4 <= verts; q += 4) {
            float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f, minZ = 1e9f, maxZ = -1e9f;
            for (int k = 0; k < 4; k++) { int o = (q + k) * F; minX = Math.min(minX, d.opaque[o]); maxX = Math.max(maxX, d.opaque[o]); minY = Math.min(minY, d.opaque[o + 1]); maxY = Math.max(maxY, d.opaque[o + 1]); minZ = Math.min(minZ, d.opaque[o + 2]); maxZ = Math.max(maxZ, d.opaque[o + 2]); }
            if (minY != y || maxY != y || minX < x0 || maxX > x1 || minZ < z0 || maxZ > z1) continue;
            float area = (maxX - minX) * (maxZ - minZ);
            if (MAXMODE) sum = Math.max(sum, d.opaque[q * F + 10]); else { sum += d.opaque[q * F + 10] * area; n += 0; areaSum += area; } n++;
        }
        }
        return n == 0 ? -1 : MAXMODE ? sum : sum / areaSum;
    }

    public static void main(String[] a) {
        // the item
        check(MarshintineItemRegistry.idOf("marshintine:nerostone") == 451 && MarshintineItemRegistry.LAST_EXTRA >= 451, "NeroStone is item 451");
        int crystal = MarshintineGameApp.CRYSTAL_LAMP & 0xFF, gold = 87;
        int[] r = MarshintineNeroStone.recipe(new int[]{0, gold, 0, gold, crystal, gold, 0, gold, 0}, 3, 3);
        check(r != null && r[0] == 451 && r[1] == 1, "craft: a Crystal Lamp ringed by four Rose Gold Ingots");
        check(MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, MarshintineNeroStone.S_NEROSTONE) == 451, "it drops itself when broken");
        int[] t = MarshintineNeroStone.terrain16(); int bright = 0; for (int p : t) if (((p >> 16) & 0xFF) > 240 && ((p >> 8) & 0xFF) > 200) bright++;
        check(MarshintineAtlasExt.tile(MarshintineNeroStone.T_NEROSTONE)[1] == 22 && bright > 120 && MarshintineAtlasExt2.icon16(451) != null, "its own sun-bright texture (tile 108, " + bright + " of 256 pixels near white) and icon");
        check(MarshintineNeroStone.lightAs(MarshintineNeroStone.S_NEROSTONE) == MarshintineGameApp.CRYSTAL_LAMP, "it glows like a crystal lamp");
        // the sun: a sealed stone room underground
        w = new InfiniteChunkWorld(); w.init(null);
        int cx = 5, cz = 5;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(cx + dx, cz + dz);
        int bx = cx * 16, bz = cz * 16;
        for (int x = bx - 16; x < bx + 32; x++) for (int z = bz - 16; z < bz + 32; z++) for (int y = 20; y <= 90; y++) w.setBlock(x, y, z, (byte) 3);
        for (int x = bx + 2; x <= bx + 13; x++) for (int z = bz + 2; z <= bz + 13; z++) for (int y = 40; y <= 46; y++) w.setBlock(x, y, z, (byte) 0);
        float dark = floorSky(mesh(cx, cz), 40, bx + 2, bx + 14, bz + 2, bz + 14);
        check(dark >= 0 && dark < 0.05f, String.format("a sealed room underground is dark (sky light %.2f)", dark));
        w.setBlock(bx + 7, 47, bz + 7, MarshintineStates114.STONE_HOST, MarshintineNeroStone.S_NEROSTONE);
        MarshintineMeshBuilder.MeshData lit = mesh(cx, cz);
        MAXMODE = true; float under = floorSky(lit, 40, bx + 5, bx + 10, bz + 5, bz + 10); MAXMODE = false; float near = floorSky(lit, 40, bx + 4, bx + 11, bz + 4, bz + 11), corner = floorSky(lit, 40, bx + 2, bx + 3, bz + 2, bz + 3);
        check(under > 0.9f, String.format("one NeroStone in the ceiling: full daylight straight below it (brightest %.2f)", under));
        check(near > 0.6f && corner > 0.15f && corner < under, String.format("and it spreads across the room like daylight from a skylight (%.2f around it, %.2f in the far corner)", near, corner));
        // a ceiling of it: the whole room in daylight
        for (int x = bx + 2; x <= bx + 13; x += 4) for (int z = bz + 2; z <= bz + 13; z += 4) w.setBlock(x, 47, z, MarshintineStates114.STONE_HOST, MarshintineNeroStone.S_NEROSTONE);
        float all = floorSky(mesh(cx, cz), 40, bx + 2, bx + 14, bz + 2, bz + 14);
        check(all > 0.75f, String.format("a ceiling studded with NeroStone lights the whole floor (%.2f average)", all));
        // reach: down a shaft, but not through rock
        for (int y = 21; y <= 39; y++) w.setBlock(bx + 7, y, bz + 7, (byte) 0);
        w.setBlock(bx + 7, 20, bz + 7, (byte) 3);
        float shaft = floorSky(mesh(cx, cz), 21, bx + 7, bx + 8, bz + 7, bz + 8);
        check(shaft > 0.9f, String.format("it shines straight down a shaft 26 blocks deep (%.2f at the bottom)", shaft));
        // cost: a plain chunk is not slower
        long t0 = System.nanoTime(); for (int i = 0; i < 20; i++) mesh(cx + 1, cz); long plain = System.nanoTime() - t0;
        t0 = System.nanoTime(); for (int i = 0; i < 20; i++) mesh(cx, cz); long sun = System.nanoTime() - t0;
        check(sun < plain * 3 + 40_000_000L, String.format("meshing stays fast (%.1f ms with NeroStone, %.1f ms without)", sun / 20e6, plain / 20e6));
        System.out.println(fails == 0 ? "ALL V0162 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
