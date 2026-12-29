package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.155 Highland Skies and Land: natural terrain slabs and volumetric clouds. */
public class V01155SkiesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static boolean slab(InfiniteChunkWorld.Chunk c, int x, int y, int z) { return (c.get(x, y, z) & 0xFF) == 255 && MarshintineNaturalSlabs.isMeta(c.meta(x, y, z)); }

    public static void main(String[] a) throws Exception {
        // ---- the slab state ----
        check("new realms are generation 172", MarshintineWorld114.GEN_VERSION >= 172 && MarshintineNaturalSlabs.GEN_VERSION == 172);
        check("eleven materials, metas 20..30", MarshintineNaturalSlabs.MATERIALS.length == 11 && MarshintineNaturalSlabs.LAST_META == 30 && MarshintineNaturalSlabs.NAMES.length == 11);
        check("metas clear of the smithing table", MarshintineNaturalSlabs.FIRST_META == MarshintineDecor.SHAPE_NATURAL_SLAB && MarshintineNaturalSlabs.FIRST_META > MarshintineDecor.SHAPE_SMITHING + 3);
        boolean round = true; for (byte m : MarshintineNaturalSlabs.MATERIALS) round &= MarshintineNaturalSlabs.material(MarshintineNaturalSlabs.metaFor(m)) == (m & 0xFF);
        check("every material maps to its slab and back", round);
        check("no slab of glass or logs", MarshintineNaturalSlabs.metaFor(26) < 0 && MarshintineNaturalSlabs.metaFor(4) < 0);
        check("a shape-host slab is one", MarshintineNaturalSlabs.is(255, 20) && !MarshintineNaturalSlabs.is(255, 16) && !MarshintineNaturalSlabs.is(25, 20) && !MarshintineNaturalSlabs.is(255, 31));
        { int g1 = MarshintineNaturalSlabs.drop(20), g2 = MarshintineDecor.dropFor(255, 20); check("two grass slabs give one dirt (v0.1.205: a slab is half a block)", g1 + g2 == 2 && (g1 == 2 || g2 == 2)); }
        check("stone slab gives a cobblestone slab (v0.1.205)", MarshintineNaturalSlabs.drop(22) == 179);
        check("sand slab gives sand", MarshintineNaturalSlabs.drop(24) == 57);
        check("digs as its ground", MarshintinePumpkins.mineAs(255, 20) == 1 && MarshintinePumpkins.mineAs(255, 22) == 3);
        check("a grass slab comes up by hand", MarshintineTools121.requiredTier(255, 20) == 0);
        check("a stone slab needs what stone needs", MarshintineTools121.requiredTier(255, 22) == MarshintineTools121.requiredTier(3, 0));
        check("footsteps sound like the ground", MarshintineNaturalSlabs.soundAs(255, 24) == 57 && MarshintineNaturalSlabs.soundAs(1, 0) == 1);
        check("half a block high", MarshintineNaturalSlabs.top(255, 20) == 0.5 && MarshintineNaturalSlabs.top(1, 0) == 1.0);
        check("grass under a slab stays grass", MarshintineNaturalSlabs.keepsGrass(255, 20) && !MarshintineNaturalSlabs.keepsGrass(1, 0));
        MarshintineDecor.Cells none = new MarshintineDecor.Cells() { public int id(int x, int y, int z) { return 0; } public int meta(int x, int y, int z) { return 0; } };
        check("you stand on its top", MarshintineDecor.collides(255, 20, none, 0, 10, 0, 0.2, 10.5, 0.2, 0.8, 12.3, 0.8) == 0);
        check("you bump its side", MarshintineDecor.collides(255, 20, none, 0, 10, 0, 0.2, 10.2, 0.2, 0.8, 12.0, 0.8) == 1);
        check("the outline is half a block", MarshintineBlockProps.selectionBox(255, 20)[4] == 0.5f && MarshintineBlockProps.selectionBox(255, 12)[4] == 1f);
        check("aim passes over its open top", !MarshintineBlockProps.selectionContains(255, 20, 0.5, 0.7, 0.5) && MarshintineBlockProps.selectionContains(255, 20, 0.5, 0.3, 0.5));

        // ---- generation ----
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 171;
        check("new settings have slabs, old ones not", MarshintineNaturalSlabs.on(s) && !MarshintineNaturalSlabs.on(old));
        long seed = 20261227L;
        int total = 0, bad = 0, badAbove = 0, badStep = 0, badLow = 0, oldSlabs = 0, diffs = 0, chunks = 0;
        for (int cx = 8; cx <= 11; cx++) for (int cz = -11; cz <= -8; cz++) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz), o = new InfiniteChunkWorld.Chunk(cx, cz), again = new InfiniteChunkWorld.Chunk(cx, cz);
            MarshintineTerrainGen.generate(c, seed, null, s, 0);
            MarshintineTerrainGen.generate(again, seed, null, s, 0);
            MarshintineTerrainGen.generate(o, seed, null, old, 0);
            chunks++;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 40; y < 300; y++) {
                if (c.get(x, y, z) != again.get(x, y, z) || c.meta(x, y, z) != again.meta(x, y, z)) diffs++;
                if (slab(o, x, y, z)) oldSlabs++;
                if (!slab(c, x, y, z)) continue;
                total++;
                int below = c.get(x, y - 1, z) & 0xFF;
                if (MarshintineNaturalSlabs.metaFor(below) < 0) bad++;
                if (c.get(x, y + 1, z) != 0) badAbove++;
                if (x > 0 && x < 15 && z > 0 && z < 15) {
                    boolean up = false, low = false;
                    int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] q : d) {
                        int g = c.get(x + q[0], y, z + q[1]) & 0xFF;
                        if (g != 0 && !slab(c, x + q[0], y, z + q[1]) && MarshintineMeshBuilder.isCutOccluder((byte) g)) up = true;
                        if (c.get(x + q[0], y - 1, z + q[1]) == 0) low = true;
                    }
                    if (!up) badStep++;
                    if (low) badLow++;
                }
            }
        }
        System.out.println("  " + total + " slabs in " + chunks + " chunks");
        check("slabs appear on the hills", total > chunks * 10);
        check("each slab sits on ground it matches", bad == 0);
        check("nothing stands on a slab", badAbove == 0);
        check("each slab is at the foot of a one-block step", badStep == 0);
        check("no slab on the brink of a drop", badLow == 0);
        check("old realms get no slabs", oldSlabs == 0);
        check("generation is the same every time", diffs == 0);
        int extra = 0, changed = 0;
        InfiniteChunkWorld.Chunk n1 = new InfiniteChunkWorld.Chunk(10, -10), o1 = new InfiniteChunkWorld.Chunk(10, -10);
        MarshintineWorldgenSettings s172 = MarshintineWorldgenSettings.defaults(); s172.genVersion = 172;   /* v0.1.178: later generations change more (the woods); this check is about 172's slabs */
        MarshintineTerrainGen.generate(n1, seed, null, s172, 0); MarshintineTerrainGen.generate(o1, seed, null, old, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -100; y < 400; y++) {
            if (n1.get(x, y, z) == o1.get(x, y, z)) continue;
            if (slab(n1, x, y, z)) extra++; else if (n1.get(x, y, z) == 0 && slab(n1, x, y - 1, z)) extra++; else changed++;
        }
        check("slabs are the only change to the land", extra > 0 && changed == 0);

        // ---- clouds: the noise sheet ----
        int N = 128;
        int[] tx = MarshintineVolumetricClouds.noiseTexels(N, 7L);
        for (int ch = 0; ch < 4; ch++) {
            int sh = ch * 8, lo = 255, hi = 0; double edge = 0, inner = 0;
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) { int v = (tx[y * N + x] >>> sh) & 255; lo = Math.min(lo, v); hi = Math.max(hi, v); }
                edge += Math.abs(((tx[y * N] >>> sh) & 255) - ((tx[y * N + N - 1] >>> sh) & 255));
                inner += Math.abs(((tx[y * N + 40] >>> sh) & 255) - ((tx[y * N + 41] >>> sh) & 255));
            }
            check("noise channel " + ch + " fills its range", lo < 20 && hi > 235);
            check("noise channel " + ch + " tiles without a seam", edge <= inner * 2.2 + N);
        }
        check("the sheet is the same every time", Arrays.equals(tx, MarshintineVolumetricClouds.noiseTexels(N, 7L)));

        // ---- clouds: light and weather ----
        float[] noon = MarshintineVolumetricClouds.light(0f, 0f), dusk = MarshintineVolumetricClouds.light(0.235f, 0f), night = MarshintineVolumetricClouds.light(0.5f, 0f);
        check("at noon the sun is overhead", noon[1] > 0.99f);
        check("the noon sun is near white", noon[4] > noon[3] * 0.85f && noon[5] > noon[3] * 0.75f);
        check("the evening sun is low and golden-red", dusk[1] < 0.2f && dusk[3] > dusk[4] && dusk[4] > dusk[5] && dusk[3] > 0.3f);
        check("at night the moon lights them, faintly blue", night[1] > 0.5f && night[5] > night[3] && night[3] < 0.3f);
        check("a storm dims the sun", MarshintineVolumetricClouds.light(0f, 1f)[3] < noon[3] * 0.3f);
        float[] an = MarshintineVolumetricClouds.ambient(0f, 0f), ad = MarshintineVolumetricClouds.ambient(0.235f, 0f), am = MarshintineVolumetricClouds.ambient(0.5f, 0f);
        check("the sky's glow warms at dusk", ad[0] / ad[2] > an[0] / an[2]);
        check("the night sky is dark", am[0] + am[1] + am[2] < 0.3f);
        float[] as = MarshintineVolumetricClouds.ambient(0f, 1f);
        check("a storm greys the sky", Math.abs(as[0] - as[2]) < Math.abs(an[0] - an[2]));
        check("rain closes the sky in", MarshintineVolumetricClouds.coverTarget(1, 0, true, false) == MarshintineVolumetricClouds.RAIN);
        check("a thunderstorm closes it more", MarshintineVolumetricClouds.coverTarget(1, 0, true, true) > MarshintineVolumetricClouds.RAIN);
        Set<Float> fair = new HashSet<>(); boolean inRange = true;
        for (int d = 0; d < 20; d++) { float c = MarshintineVolumetricClouds.coverTarget(99, d * 24000.0 + 100, false, false); fair.add(c); inRange &= c > 0.25f && c < 0.55f; }
        check("fair days vary", fair.size() > 10 && inRange);
        check("below the layer: the floor sheet", MarshintineVolumetricClouds.sheets(80) == 1);
        check("above it: the roof", MarshintineVolumetricClouds.sheets(400) == 2);
        check("inside: both", MarshintineVolumetricClouds.sheets(260) == 3);
        boolean fits = true;
        for (double eye : new double[]{70, 150, 260, 330, 600}) for (double far : new double[]{400, 800, 1150, 1400}) {
            double r = MarshintineVolumetricClouds.reach(far, eye), dy = Math.max(Math.abs(MarshintineVolumetricClouds.BASE - eye), Math.abs(MarshintineVolumetricClouds.TOP - eye));
            fits &= r <= MarshintineVolumetricClouds.RADIUS && (r == 64.0 || Math.sqrt(r * r + dy * dy) <= far);
        }
        check("the sheets stay inside the far plane", fits);
        check("the layer sits round the old cloud height", MarshintineVolumetricClouds.BASE < InfiniteChunkWorld.CLOUD_HEIGHT && MarshintineVolumetricClouds.TOP > InfiniteChunkWorld.CLOUD_HEIGHT && MarshintineVolumetricClouds.TOP < 300);
        check("the shader is GLSL 1.20 with a bounded march", MarshintineVolumetricClouds.FS.trim().startsWith("#version 120") && MarshintineVolumetricClouds.FS.contains("const int N") && MarshintineVolumetricClouds.FS.contains("uniform sampler2D uNoise"));
        check("the vertex shader passes world position", MarshintineVolumetricClouds.VS.contains("vPos = gl_Vertex.xyz"));

        // ---- the option ----
        boolean c0 = GameOptions.clouds, v0 = GameOptions.volumetricClouds;
        GameOptions.clouds = true; GameOptions.volumetricClouds = true;
        check("VOLUMETRIC first", GameOptions.cloudsLabel().equals("VOLUMETRIC"));
        GameOptions.nextClouds(); check("then CLASSIC", GameOptions.cloudsLabel().equals("CLASSIC") && GameOptions.clouds);
        GameOptions.nextClouds(); check("then OFF", GameOptions.cloudsLabel().equals("OFF") && !GameOptions.clouds);
        GameOptions.nextClouds(); check("and round to VOLUMETRIC", GameOptions.cloudsLabel().equals("VOLUMETRIC"));
        GameOptions.clouds = c0; GameOptions.volumetricClouds = v0;

        System.out.println(fail == 0 ? "ALL " + pass + " SKIES CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
