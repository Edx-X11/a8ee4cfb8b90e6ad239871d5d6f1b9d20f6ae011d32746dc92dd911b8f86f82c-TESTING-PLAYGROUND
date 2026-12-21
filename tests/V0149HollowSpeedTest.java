package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.49: Hollow optimisation. Every shortcut must give exactly the same world and the same meshes. */
public class V0149HollowSpeedTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static String digest(InfiniteChunkWorld w, int r, boolean[] deeps) throws Exception {
        var md = java.security.MessageDigest.getInstance("MD5");
        for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) for (boolean deep : deeps) {
            var c = w.chunks.get(InfiniteChunkWorld.key(cx, cz));
            var m = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, w.seed(), 0, 70, 0, 0, 0f, deep), 1);
            md.update((m.opaqueVertices + "," + m.waterVertices + "," + m.deepVertices + "," + m.translucentVertices + "," + m.hasDeep + "," + m.deepCutY + ";").getBytes());
            for (float[] arr : new float[][]{m.opaque, m.water, m.deep, m.translucent}) for (float f : arr) { int q = Float.floatToRawIntBits(f); md.update((byte) q); md.update((byte) (q >> 8)); md.update((byte) (q >> 16)); md.update((byte) (q >> 24)); }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    static InfiniteChunkWorld world(int dim, long seed, int r, int ox, int oz) {
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed));
        w.dimension = dim; MarshintineTerrainGen.active = w.settings();
        for (int cx = -r - 1; cx <= r + 1; cx++) for (int cz = -r - 1; cz <= r + 1; cz++) w.getOrCreateChunk(cx, cz);
        return w;
    }

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            // 1. the capital: the per-column shortcut gives every block exactly as before
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            long seed = 20261236L; var s = MarshintineCapital.site(seed); Random r = new Random(5); boolean same = true; int solid = 0;
            for (int i = 0; i < 60000; i++) {
                int u = r.nextInt(2 * MarshintineCapital.REACH) - MarshintineCapital.REACH, v = r.nextInt(2 * MarshintineCapital.REACH) - MarshintineCapital.REACH, y = s.y() - 60 + r.nextInt(140);
                int[] full = MarshintineCapital.blockAt(seed, s, u, v, y);
                boolean ground = MarshintineCapital.plinth(seed, s, u, v);
                int[] fast = MarshintineCapital.blockAt(seed, s, u, v, y, ground, ground ? MarshintineCapital.plinthBottom(seed, s, u, v) : 0, Math.hypot(u, v));
                same &= Arrays.equals(full, fast); if (full != null) solid++;
            }
            check(same && solid > 5000, "the capital's column shortcut gives the same block at 60,000 random places (" + solid + " solid)");
            long t0 = System.nanoTime(); int n = 0;
            for (int cx = Math.floorDiv(s.x() - 64, 16); cx <= Math.floorDiv(s.x() + 64, 16); cx++) for (int cz = Math.floorDiv(s.z() - 64, 16); cz <= Math.floorDiv(s.z() + 64, 16); cz++) { MarshintineHollowBiomes.generate(new InfiniteChunkWorld.Chunk(cx, cz), seed); n++; }
            double ms = (System.nanoTime() - t0) / 1e6 / n;
            check(ms < 6, String.format("city chunks generate fast (%.2f ms each, was about 2.4)", ms));
            // 2. meshing the Hollow: shortcuts on and off give the very same meshes
            InfiniteChunkWorld h = world(MarshintineOldKeeps.HOLLOW, seed, 7, 0, 0);
            int empty = 0, total = 0;
            for (int cx = -7; cx <= 7; cx++) for (int cz = -7; cz <= 7; cz++) { var c = h.chunks.get(InfiniteChunkWorld.key(cx, cz)); total++; if (c.topSection() < 0) empty++; }
            check(empty > total / 3, "most of the Hollow is open void (" + empty + " of " + total + " chunks are empty)");
            MarshintineMeshBuilder.FAST = false; String slow = digest(h, 7, new boolean[]{true, false});
            MarshintineMeshBuilder.FAST = true; String fast = digest(h, 7, new boolean[]{true, false});
            check(slow.equals(fast), "Hollow meshes are identical with the shortcuts on and off (" + total + " chunks, with and without caves)");
            long a0 = System.nanoTime(); MarshintineMeshBuilder.FAST = false; for (int k = 0; k < 2; k++) digest(h, 7, new boolean[]{true}); long slowNs = System.nanoTime() - a0;
            a0 = System.nanoTime(); MarshintineMeshBuilder.FAST = true; for (int k = 0; k < 2; k++) digest(h, 7, new boolean[]{true}); long fastNs = System.nanoTime() - a0;
            check(fastNs < slowNs, String.format("and faster (%.2f ms a chunk instead of %.2f)", fastNs / 1e6 / (2 * total), slowNs / 1e6 / (2 * total)));
            // 3. the Old Valley's meshes are untouched too
            InfiniteChunkWorld o = world(MarshintineMistyVeil.OVERWORLD, 20261220L, 3, 0, 0);
            MarshintineMeshBuilder.FAST = false; String os = digest(o, 3, new boolean[]{true, false});
            MarshintineMeshBuilder.FAST = true; String of = digest(o, 3, new boolean[]{true, false});
            check(os.equals(of), "Old Valley meshes are identical as well (49 chunks)");
            // 4. an empty chunk gives an empty mesh
            InfiniteChunkWorld.Chunk e = null;
            for (int cx = -7; cx <= 7 && e == null; cx++) for (int cz = -7; cz <= 7; cz++) { var c = h.chunks.get(InfiniteChunkWorld.key(cx, cz)); if (c.topSection() < 0) { e = c; break; } }
            var m = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(h, e, seed, 0, 70, 0, 0, 0f, true), 3);
            check(m.opaqueVertices == 0 && m.waterVertices == 0 && m.translucentVertices == 0 && m.deepVertices == 0 && m.revision == 3, "a chunk of empty void meshes to nothing at once");
        } finally { MarshintineMeshBuilder.FAST = true; MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0149 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
