package xyz.etworks.marshintine;
import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
/** Mesh checks for v0.1.2: seamless water, translucent ice, the 3D lantern, plant sprites and depth light. */
public class RenderTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static InfiniteChunkWorld w;
    static MarshintineMeshBuilder.MeshData mesh(int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(cx + dx, cz + dz);
        return MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, w.chunks.get(key(cx, cz)), 12345L, 0, 70, 0, 0, 0f, true), 1);
    }
    /** Quads of a float list as {minX,minY,minZ,maxX,maxY,maxZ, skyLight, tileU, tileV}. */
    static List<float[]> quads(float[] v, int verts) {
        List<float[]> l = new ArrayList<>();
        for (int q = 0; q + 4 <= verts; q += 4) {
            float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f, v[q * MarshintineMeshBuilder.FLOATS_PER_VERTEX + 10], 1e9f, 1e9f};
            for (int i = 0; i < 4; i++) { int o = (q + i) * MarshintineMeshBuilder.FLOATS_PER_VERTEX; for (int k = 0; k < 3; k++) { b[k] = Math.min(b[k], v[o + k]); b[3 + k] = Math.max(b[3 + k], v[o + k]); }
                b[7] = Math.min(b[7], v[o + 8] + v[o + 3] % 1f); b[8] = Math.min(b[8], v[o + 9] + v[o + 4] % 1f); }
            b[7] = (float) Math.floor(b[7]); b[8] = (float) Math.floor(b[8]);   // the quad's atlas tile (edge vertices carry tile+1 / local 0)
            l.add(b);
        }
        return l;
    }
    static void clearAir(int cx, int cz, int y0, int y1) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { Chunk c = w.getOrCreateChunk(cx + dx, cz + dz);
            for (int y = y0; y <= y1; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) c.set(x, y, z, (byte) 0); }
    }

    public static void main(String[] a) {
        var S = MarshintineWorldgenSettings.load(java.nio.file.Paths.get(TestPaths.p("/home/claude/work/proj/data/marshintine_worldgen.rbis")));
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 12345L);
        w = new InfiniteChunkWorld(); w.init(lp); MarshintineTerrainGen.active = S;
        WorldgenTest.S = S; WorldgenTest.w = w;

        // 1. A deep ocean chunk draws only its surface: no grid lines between the ~100 layers of water
        int[] abyss = WorldgenTest.find(c -> c.ocean && c.deep && c.islandDist < 0 && !c.islandSkirt && c.cont < S.deepThreshold - S.deepTransition - 0.05
                && c.biome == BiomeProvider.Biome.DEEP_TEMPERATE_SEA);
        int acx = Math.floorDiv(abyss[0], 16), acz = Math.floorDiv(abyss[1], 16);
        MarshintineMeshBuilder.MeshData d = mesh(acx, acz);
        List<float[]> wq = quads(d.water, d.waterVertices);
        // v0.1.30: only the ocean's own water counts; a flooded cave under the seabed has real water surfaces of its own
        Chunk oc = w.getOrCreateChunk(acx, acz); int seabed = -100;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = SEA_LEVEL - 1; y > -100; y--) { int id = oc.get(x, y, z) & 0xFF; if (id != 0 && id != 6 && id != 167 && id != 39) { seabed = Math.max(seabed, y); break; } }
        int below = 0; for (float[] q : wq) if (q[4] < SEA_LEVEL + 0.5f && q[1] > seabed) below++;
        int kelpCells = 0; Chunk ac = w.chunks.get(key(acx, acz)); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -90; y < SEA_LEVEL; y++) if ((ac.get(x, y, z) & 0xFF) == 167 || ac.get(x, y, z) == 39) kelpCells++;
        System.out.printf("  deep ocean chunk %d,%d: %d water quads (%d below the surface), %d kelp/vent cells%n", acx, acz, wq.size(), below, kelpCells);
        check(!wq.isEmpty() && below == 0, "deep ocean: every water quad is surface water (no internal side or bottom faces)");
        check(wq.size() <= 64, "deep ocean surface stays a handful of greedy-merged quads (" + wq.size() + ")");

        // 2. Ice: translucent pass, ice-to-ice faces culled, solid faces next to ice always drawn
        int cx = 40, cz = 40;
        clearAir(cx, cz, 590, 610);
        int bx = cx * 16 + 7, bz = cz * 16 + 7, by = 600;
        w.setBlock(bx, by, bz, (byte) 156); w.setBlock(bx + 1, by, bz, (byte) 156);
        w.setBlock(bx - 1, by, bz, (byte) 3);
        MarshintineBetterLight.enabled = false;   // v0.1.148: culling and merging alone; smooth light can split a face whose corners differ
        MarshintineMeshBuilder.MeshData id = mesh(cx, cz);
        List<float[]> tq = quads(id.translucent, id.translucentVertices);
        int iceHere = 0; for (float[] q : tq) if (q[1] >= by - 0.01f && q[4] <= by + 1.01f) iceHere++;   // v0.1.59: only the test blocks (the chunk may hold Frostvault icicles far below)
        check(iceHere == 5, "two ice blocks side by side: 5 merged translucent faces (inner faces and the face against stone culled) (" + iceHere + ")");
        MarshintineBetterLight.enabled = true;
        MarshintineMeshBuilder.MeshData idOn = mesh(cx, cz);
        int iceOn = 0; for (float[] q : quads(idOn.translucent, idOn.translucentVertices)) if (q[1] >= by - 0.01f && q[4] <= by + 1.01f) iceOn++;
        check(iceOn >= 5 && iceOn <= 6, "with Better Light the same faces are culled (the underside may split where the stone shades it) (" + iceOn + ")");
        List<float[]> oq = new ArrayList<>(); for (float[] q : quads(id.opaque, id.opaqueVertices)) if (q[1] >= by - 0.01f && q[4] <= by + 1.01f) oq.add(q);
        boolean stoneFacesIce = false; for (float[] q : oq) if (q[0] == bx && q[3] == bx && q[1] == by && q[4] == by + 1) stoneFacesIce = true;
        check(stoneFacesIce, "the stone block keeps its face against the ice (no see-through hole)");
        check(oq.size() == 6, "the stone block draws all 6 faces next to ice and air (" + oq.size() + ")");
        boolean iceTile = true; for (float[] q : tq) iceTile &= q[7] == 9f && q[8] == 13f;
        check(iceTile, "ice uses the v0.1.5 frost atlas tile (9,13)");
        // ice on water (frozen sea): no water surface drawn under the ice sheet
        int[] frozen = WorldgenTest.find(c -> c.biome == BiomeProvider.Biome.FROZEN_SEA && c.islandDist < 0 && c.bergTop == Integer.MIN_VALUE && c.surface < 50);
        MarshintineMeshBuilder.MeshData fd = mesh(Math.floorDiv(frozen[0], 16), Math.floorDiv(frozen[1], 16));
        int underIce = 0; for (float[] q : quads(fd.water, fd.waterVertices)) if (q[1] > SEA_LEVEL - 0.5f && q[4] < SEA_LEVEL + 0.99f && q[1] == q[4]) underIce++;
        check(fd.translucentVertices > 0 && underIce == 0, "frozen sea: ice sheet in the translucent pass, no water surface z-fighting beneath it (" + fd.translucentVertices / 4 + " ice quads)");

        // 3. Highland Lantern: 6x7x6 px body from the lantern face tile; hanging adds a chain to the ceiling
        clearAir(cx, cz, 590, 610);
        w.setBlock(bx, by, bz, (byte) 82);                              // standing on nothing: floor lantern
        w.setBlock(bx + 4, by + 1, bz, (byte) 3); w.setBlock(bx + 4, by, bz, (byte) 82); // hanging under stone
        MarshintineMeshBuilder.MeshData ld = mesh(cx, cz);
        float[] stand = {1e9f, 1e9f, -1e9f, -1e9f}, hang = {1e9f, -1e9f};
        boolean faceTile = false;
        for (float[] q : quads(ld.opaque, ld.opaqueVertices)) { if (q[1] < by - 0.01f || q[4] > by + 1.01f) continue;
            if (q[0] >= bx && q[3] <= bx + 1) { stand[0] = Math.min(stand[0], q[1]); stand[2] = Math.max(stand[2], q[4]); stand[1] = Math.min(stand[1], q[0]); stand[3] = Math.max(stand[3], q[3]); if (q[7] == 14f && q[8] == 10f) faceTile = true; }
            if (q[0] >= bx + 4 && q[3] <= bx + 5 && q[1] >= by - 0.01f && q[4] <= by + 1.01f) { hang[0] = Math.min(hang[0], q[1]); hang[1] = Math.max(hang[1], q[4]); }
        }
        check(Math.abs((stand[1] + stand[3]) / 2f - (bx + 0.5f)) < 1e-3 && stand[3] - stand[1] < 0.8f, "lantern body is narrow and centred (v0.1.205 the Iron Lantern)");
        check(Math.abs(stand[0] - by) < 1e-4 && stand[2] > by + 0.3f && stand[2] < by + 1.01f, "standing lantern: on the floor, drawn as the new Iron Lantern (v0.1.205)");
        check(!faceTile, "the old lantern no longer uses the old lantern face tile (14,10) (v0.1.205)");
        check(hang[0] > by + 0.9f, "a hanging old lantern is not in the chunk mesh: it swings, drawn each frame (v0.1.205)");

        // 4. Plant sprites: barley stages, coral fan, sea grass and kelp are crossed billboards with their tiles
        clearAir(cx, cz, 590, 610);
        int[][] tiles = {{158, 9, 5}, {159, 11, 5}, {160, 13, 5}, {161, 15, 5}, {165, 4, 14}, {166, 10, 12}, {167, 11, 12}};
        for (int i = 0; i < tiles.length; i++) w.setBlock(bx - 6 + i * 2, by, bz, (byte) tiles[i][0]);
        MarshintineMeshBuilder.MeshData pd = mesh(cx, cz);
        int good = 0;
        for (int[] t : tiles) { int n = 0; for (float[] q : quads(pd.opaque, pd.opaqueVertices)) if (q[1] >= by - 0.01f && q[4] <= by + 1.01f && q[7] == t[1] && q[8] == t[2]) n++; if (n == 2) good++; }
        check(good == tiles.length, "barley stages, coral fan, sea grass and kelp render as crossed sprites with their own tiles (" + good + "/" + tiles.length + ")");

        // 4b. v0.1.5: walls connect, ladders are one quad against their wall
        clearAir(cx, cz, 590, 610);
        for (int i = 0; i < 3; i++) w.setBlock(bx + i, by, bz, (byte) 66);
        w.setBlock(bx + 4, by, bz, (byte) 3); w.setBlock(bx + 5, by, bz, (byte) 21);
        MarshintineMeshBuilder.MeshData wd = mesh(cx, cz);
        List<float[]> wlq = new ArrayList<>(); for (float[] q : quads(wd.opaque, wd.opaqueVertices)) if (q[1] >= by - 0.01f && q[4] <= by + 1.01f) wlq.add(q);
        int midWall = 0, ladderQ = 0, ladderAt = 0; float topEnd = 0;
        for (float[] q : wlq) {
            if (q[0] >= bx + 1 - 0.01f && q[3] <= bx + 2.01f && q[2] >= bz + 0.3f && q[5] <= bz + 0.7f) { midWall++; topEnd = Math.max(topEnd, q[4]); }
            if (q[0] >= bx + 5 + 0.01f && q[3] <= bx + 6.01f) { ladderQ++; if (Math.abs(q[0] - (bx + 5 + 0.05f)) < 1e-4 && q[0] == q[3]) ladderAt++; }
        }
        check(midWall == 6 && Math.abs(topEnd - (by + 0.8125f)) < 1e-4, "a straight wall run meshes as one 0.8125-tall arm box, no post (" + midWall + " faces: v0.1.208 the arm ends where two sections meet are drawn once, not twice, top " + (topEnd - by) + ")");
        check(ladderQ == 1 && ladderAt == 1, "a ladder meshes as one quad 0.05 off its stone wall, seen from both sides (v0.1.208: no twin) (" + ladderQ + " quads)");

        // 5. Depth light: the abyss floor is darker than a shallow shelf floor, caves darker than open ground
        float abyssLight = 0, shelfLight = 0; int na = 0, ns = 0;
        for (float[] q : quads(d.opaque, d.opaqueVertices)) if (q[1] == q[4] && q[4] < 0) { abyssLight += q[6]; na++; }
        int[] shelf = WorldgenTest.find(c -> c.ocean && !c.deep && c.islandDist < 0 && SEA_LEVEL - c.surface >= 6 && SEA_LEVEL - c.surface <= 10 && c.bergTop == Integer.MIN_VALUE);
        MarshintineMeshBuilder.MeshData sd = mesh(Math.floorDiv(shelf[0], 16), Math.floorDiv(shelf[1], 16));
        for (float[] q : quads(sd.opaque, sd.opaqueVertices)) if (q[1] == q[4] && q[4] > 45 && q[4] < SEA_LEVEL) { shelfLight += q[6]; ns++; }
        abyssLight /= Math.max(1, na); shelfLight /= Math.max(1, ns);
        check(na > 0 && ns > 0 && abyssLight < shelfLight * 0.7f, String.format("deep sea floor is darker than the shallow shelf (%.2f vs %.2f)", abyssLight, shelfLight));
        System.out.println(fails == 0 ? "ALL RENDER CHECKS PASSED" : (fails + " RENDER CHECKS FAILED"));
        System.exit(fails == 0 ? 0 : 1);
    }
}
