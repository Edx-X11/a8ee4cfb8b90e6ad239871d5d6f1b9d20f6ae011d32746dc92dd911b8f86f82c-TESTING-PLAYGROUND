package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.208 No flicker: sprites and two-sided quads are drawn once; three more full-detail faces. */
public class V01208FlickerTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static final int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;

    static int twins(float[] a, int verts, float y0, float y1) {
        Set<String> seen = new HashSet<>(); int dup = 0;
        for (int q = 0; q + 4 <= verts; q += 4) {
            List<String> pts = new ArrayList<>(); boolean in = true;
            for (int v = 0; v < 4; v++) { int o = (q + v) * F; in &= a[o + 1] >= y0 && a[o + 1] <= y1; pts.add(String.format("%.3f,%.3f,%.3f", a[o], a[o + 1], a[o + 2])); }
            if (!in) continue;
            Collections.sort(pts);
            if (!seen.add(String.join("|", pts) + "@" + a[q * F + 8] + "," + a[q * F + 9])) dup++;
        }
        return dup;
    }

    public static void main(String[] args) throws Exception {
        /* the helper itself */
        float[] two = new float[8 * F];
        float[][] c = {{0, 0, 0}, {1, 0, 1}, {1, 1, 1}, {0, 1, 0}};
        for (int v = 0; v < 4; v++) { for (int k = 0; k < 3; k++) { two[v * F + k] = c[v][k]; two[(4 + v) * F + k] = c[3 - v][k]; } two[v * F + 8] = 3; two[(4 + v) * F + 8] = 3; }
        check("a quad and its mirrored twin become one", MarshintineMeshBuilder.dropTwins(two).length == 4 * F);
        float[] overlay = two.clone(); for (int v = 4; v < 8; v++) overlay[v * F + 8] = 5;
        check("a different picture on the same plane (an overlay) is kept", MarshintineMeshBuilder.dropTwins(overlay).length == 8 * F);
        float[] apart = two.clone(); for (int v = 4; v < 8; v++) apart[v * F] += 0.5f;
        check("quads in different places are both kept", MarshintineMeshBuilder.dropTwins(apart).length == 8 * F);

        /* a real chunk: leaves, a stalagmite and toadstools */
        var S = MarshintineWorldgenSettings.load(java.nio.file.Paths.get(TestPaths.p("/home/claude/work/proj/data/marshintine_worldgen.rbis")));
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 12345L);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp); MarshintineTerrainGen.active = S;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(dx, dz);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { for (int y = 595; y < 615; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, 599, z, (byte) 1); }
        for (int x = 2; x < 5; x++) for (int y = 600; y < 603; y++) for (int z = 2; z < 5; z++) w.setBlock(x, y, z, (byte) 5);
        w.setBlock(8, 600, 8, (byte) 254); w.setBlock(8, 601, 8, (byte) 254);
        w.setBlock(10, 600, 8, (byte) 234); w.setBlock(12, 600, 8, (byte) 235);
        var md = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, w.chunks.get(InfiniteChunkWorld.key(0, 0)), 12345L, 0, 70, 0, 0, 0f, true), 1);
        int t = twins(md.opaque, md.opaqueVertices, 599.5f, 603.5f) + twins(md.translucent, md.translucentVertices, 599.5f, 603.5f);
        check("no twin quads among leaves, stalagmites and toadstools (" + t + ")", t == 0);
        int sprites = 0; for (int q = 0; q + 4 <= md.opaqueVertices; q += 4) { int o = q * F; if (md.opaque[o] > 7.5f && md.opaque[o] < 13f && md.opaque[o + 1] > 599.5f) sprites++; }
        check("the stalagmite and toadstools are still drawn (" + sprites + " quads)", sprites >= 4);

        /* three more faces at full detail */
        for (int[] f : new int[][]{MarshintineHdArt.darkBricks(), MarshintineHdArt.megalith(), MarshintineHdArt.gravisand()}) {
            Set<Integer> cols = new HashSet<>(); boolean solid = true; for (int p : f) { cols.add(p); solid &= (p >>> 24) == 255; }
            check("a new full-detail face is solid and detailed", f.length == 4096 && solid && cols.size() > 24);
        }
        System.out.println("V01208FlickerTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01208 FLICKER CHECKS PASSED");
    }
}
