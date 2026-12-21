package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.55: Void Strand chunks (2,900 blocks tall) mesh faster: open-void sky light without the flood, empty layers skipped. */
public class V0155TallChunkSpeedTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static String digest(InfiniteChunkWorld w, List<InfiniteChunkWorld.Chunk> cs) throws Exception {
        var md = java.security.MessageDigest.getInstance("MD5");
        for (var c : cs) for (boolean deep : new boolean[]{true, false}) {
            var m = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, w.seed(), 0, 70, 0, 0, 0f, deep), 1);
            md.update((m.opaqueVertices + "," + m.waterVertices + "," + m.translucentVertices + "," + m.hasDeep + "," + m.deepCutY + ";").getBytes());
            for (float[] arr : new float[][]{m.opaque, m.water, m.translucent}) for (float f : arr) { int q = Float.floatToRawIntBits(f); md.update((byte) q); md.update((byte) (q >> 8)); md.update((byte) (q >> 16)); md.update((byte) (q >> 24)); }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    static InfiniteChunkWorld world(int dim, long seed) {
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed));
        w.dimension = dim; MarshintineTerrainGen.active = w.settings();
        return w;
    }

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261236L;
            InfiniteChunkWorld w = world(MarshintineOldKeeps.HOLLOW, seed);
            var h = MarshintineHollowHelix.nearest(seed, 0, 0, 3);
            int cx0 = Math.floorDiv(h.x(), 16), cz0 = Math.floorDiv(h.z(), 16);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) w.getOrCreateChunk(cx0 + dx, cz0 + dz);
            List<InfiniteChunkWorld.Chunk> tall = new ArrayList<>();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) tall.add(w.chunks.get(InfiniteChunkWorld.key(cx0 + dx, cz0 + dz)));
            // same faces either way; only the sky light under the strands differs (open void instead of a roof)
            boolean sameFaces = true; long fv = 0, sv = 0; float fastSky = 0, slowSky = 0; int fn = 0, sn = 0;
            long tFast = 0, tSlow = 0;
            for (int pass = 0; pass < 3; pass++) for (var c : tall) {
                MarshintineMeshBuilder.FAST = true; long t0 = System.nanoTime(); var f = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, seed, 0, 70, 0, 0, 0f, true), 1); long t1 = System.nanoTime();
                MarshintineMeshBuilder.FAST = false; var s = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, seed, 0, 70, 0, 0, 0f, true), 1); long t2 = System.nanoTime();
                if (pass > 0) { tFast += t1 - t0; tSlow += t2 - t1; }
                if (pass == 0) { fv += f.opaqueVertices; sv += s.opaqueVertices; } sameFaces &= (f.waterVertices > 0) == (s.waterVertices > 0);
                if (pass == 0) { int stride = f.opaque.length / Math.max(1, f.opaqueVertices); for (int v = 0; v < f.opaqueVertices; v += 4) { fastSky += f.opaque[v * stride + stride - 2]; fn++; } for (int v = 0; v < s.opaqueVertices; v += 4) { slowSky += s.opaque[v * stride + stride - 2]; sn++; } }
            }
            MarshintineMeshBuilder.FAST = true;
            check(sameFaces && fv > 0 && Math.abs(fv - sv) < sv * 0.06, "a Void Strand chunk builds the same faces (" + fv + " vertices against " + sv + "; merging shifts a little with the light)");
            check(tFast < tSlow, String.format("and builds faster: %.1f ms a chunk instead of %.1f", tFast / 1e6 / (2 * tall.size()), tSlow / 1e6 / (2 * tall.size())));
            // the rest of the Hollow and the Old Valley are untouched: shortcuts on and off give identical meshes
            InfiniteChunkWorld h2 = world(MarshintineOldKeeps.HOLLOW, seed);
            List<InfiniteChunkWorld.Chunk> near = new ArrayList<>();
            for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) h2.getOrCreateChunk(cx, cz);
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) near.add(h2.chunks.get(InfiniteChunkWorld.key(cx, cz)));
            MarshintineMeshBuilder.FAST = false; String s1 = digest(h2, near); MarshintineMeshBuilder.FAST = true; String f1 = digest(h2, near);
            check(s1.equals(f1), "ordinary Hollow chunks mesh exactly as before (49 chunks)");
            InfiniteChunkWorld o = world(MarshintineMistyVeil.OVERWORLD, 20261220L);
            List<InfiniteChunkWorld.Chunk> ov = new ArrayList<>();
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) o.getOrCreateChunk(cx, cz);
            for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) ov.add(o.chunks.get(InfiniteChunkWorld.key(cx, cz)));
            MarshintineMeshBuilder.FAST = false; String s2 = digest(o, ov); MarshintineMeshBuilder.FAST = true; String f2 = digest(o, ov);
            check(s2.equals(f2), "and so do Old Valley chunks (25 chunks)");
            check(MarshintineMeshBuilder.TALL_SKY >= 400 && MarshintineMeshBuilder.TALL_SKY < 2000, "only chunks with a light band over " + MarshintineMeshBuilder.TALL_SKY + " blocks take the open-void path");
        } finally { MarshintineMeshBuilder.FAST = true; MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0155 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
