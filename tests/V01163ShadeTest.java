package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.163 True Shade: carved blocks cast shade, take light per face, and get soft corners. */
public class V01163ShadeTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    /** The sky light on the floor's top face at the middle of block (x, z), floor top at y (quads are merged, so find the one holding it). */
    static float floorSky(MarshintineMeshBuilder.MeshData d, int baseX, int baseZ, int x, int z, int y) {
        float best = -1; int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        float px = x + 0.5f, pz = z + 0.5f;
        for (int q = 0; q + 4 * F <= d.opaqueVertices * F; q += 4 * F) {
            float x0 = 1e9f, x1 = -1e9f, z0 = 1e9f, z1 = -1e9f, sky = 0; boolean flat = true;
            for (int k = 0; k < 4; k++) { int i = q + k * F; if (Math.abs(d.opaque[i + 1] - y) > 1e-4) flat = false; x0 = Math.min(x0, d.opaque[i]); x1 = Math.max(x1, d.opaque[i]); z0 = Math.min(z0, d.opaque[i + 2]); z1 = Math.max(z1, d.opaque[i + 2]); sky += d.opaque[i + 10] / 4; }
            if (flat && px > x0 && px < x1 && pz > z0 && pz < z1) best = Math.max(best, sky);
        }
        return best;
    }

    /** The darkest and brightest vertex colour on the faces of the carving at (x, y, z). */
    static float[] carveShades(MarshintineMeshBuilder.MeshData d, int x, int y, int z) {
        float lo = 9, hi = -1; int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        for (int i = 0; i + F <= d.opaqueVertices * F; i += F) {
            float vx = d.opaque[i], vy = d.opaque[i + 1], vz = d.opaque[i + 2];
            if (vx < x - 0.001f || vx > x + 1.001f || vz < z + 0.001f || vz > z + 1.001f || vy < y + 0.001f || vy > y + 1.001f) continue;
            float c = d.opaque[i + 5]; lo = Math.min(lo, c); hi = Math.max(hi, c);
        }
        return new float[]{lo, hi};
    }

    public static void main(String[] a) throws Exception {
        MarshintineStorage.dimension = 0;
        // ---- what shades ----
        check("a slab, a top slab and stairs shade", MarshintineMasonry.shaped(1, 0, 0, 0, false).shades() && MarshintineMasonry.shaped(1, 0, 0, 0, true).shades() && MarshintineMasonry.shaped(1, 0, 2, 0, false).shades());
        check("posts and walls don't", !MarshintineMasonry.shaped(1, 0, 8, 0, false).shades() && !MarshintineMasonry.shaped(1, 0, 5, 0, false).shades());

        // ---- a real chunk: a stone floor high in the sky, a carved roof over part of it ----
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(null);
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        int fy = 400;
        for (int x = -4; x < 20; x++) for (int z = -4; z < 20; z++) w.setBlock(x, fy, z, (byte) 3, 0);
        for (int x = 4; x <= 11; x++) for (int z = 4; z <= 11; z++) {   /* a roof of top slabs three blocks up */
            MarshintineMasonry.put(x, fy + 3, z, MarshintineMasonry.shaped(3, 0, 0, 0, true));
            w.setBlock(x, fy + 3, z, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED);
        }
        /* posts: they let light past */
        MarshintineMasonry.put(14, fy + 3, 14, MarshintineMasonry.shaped(3, 0, 8, 0, false));
        w.setBlock(14, fy + 3, 14, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED);
        /* a stair standing on the floor in the open, against a stone block */
        MarshintineMasonry.put(15, fy + 1, 4, MarshintineMasonry.shaped(3, 0, 2, 0, false));
        w.setBlock(15, fy + 1, 4, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED);
        w.setBlock(15, fy + 1, 3, (byte) 3, 0);
        InfiniteChunkWorld.Chunk c = w.chunks.get(InfiniteChunkWorld.key(0, 0));
        MarshintineMeshBuilder.MeshData d = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, 12345L, 0, fy + 2, 0, (byte) 0, 0f), 1);
        float open = floorSky(d, 0, 0, 1, 1, fy + 1), under = floorSky(d, 0, 0, 8, 8, fy + 1), byPost = floorSky(d, 0, 0, 14, 14, fy + 1);
        check("the open floor is in full sun", open > 0.95f);
        check("the floor under a carved roof lies in shade", under >= 0 && under < open * 0.6f);
        check("a carved post doesn't throw the whole floor into shade", byPost > 0.9f);
        // faces of the roof: the top in the sun, the underside dim
        float topSky = -1, underSky = 9; int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        for (int i = 0; i + F <= d.opaqueVertices * F; i += F) {
            float vx = d.opaque[i], vy = d.opaque[i + 1], vz = d.opaque[i + 2];
            if (vx < 7 || vx > 9 || vz < 7 || vz > 9) continue;
            if (Math.abs(vy - (fy + 4)) < 1e-4) topSky = Math.max(topSky, d.opaque[i + 10]);
            if (Math.abs(vy - (fy + 3.5f)) < 1e-4) underSky = Math.min(underSky, d.opaque[i + 10]);
        }
        check("a carved roof's top is lit by the sky above it", topSky > 0.95f);
        check("its underside takes the dimmer light of the room below", underSky < topSky * 0.7f);
        // soft corners: a stair's tread meets its riser in shade
        float[] sh = carveShades(d, 15, fy + 1, 4);
        check("a stair has soft shade where its tread meets the riser", sh[0] < sh[1] * 0.8f && sh[1] > 0);

        System.out.println("== V01163ShadeTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
