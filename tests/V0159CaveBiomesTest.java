package xyz.etworks.marshintine;

/** Alpha v0.1.59: Frostvaults, Mushroom Grottos and The Old Bones. */
public class V0159CaveBiomesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static MarshintineWorldgenSettings st(int v) { var s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; return s; }
    static InfiniteChunkWorld.Chunk gen(long seed, int cx, int cz, int v) { var s = st(v); MarshintineTerrainGen.active = s; var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineTerrainGen.generate(c, seed, null, s, 0); return c; }
    static int meta(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) { return c.meta(lx, y, lz); }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            check(MarshintineWorld114.GEN_VERSION >= 135 && MarshintineCaveBiomes159.on(st(MarshintineWorld114.GEN_VERSION)) && !MarshintineCaveBiomes159.on(st(134)), "new realms get the v0.1.59 cave biomes; older realms don't");
            MarshintineTerrainGen.active = st(135);
            // where: one character per region, never over an older cave biome
            int[] count = new int[9]; int overlap = 0; int[][] spot = new int[9][];
            for (int x = -6000; x <= 6000; x += 64) for (int z = -6000; z <= 6000; z += 64) {
                int b = MarshintineCaveBiomes159.regionBiome(seed, x, z); count[b]++;
                if (b != 0 && MarshintineCaveBiomes.regionBiome(seed, x, z) != MarshintineCaveBiomes.ORDINARY) overlap++;
                if (b != 0 && spot[b] == null && Math.abs(x) > 200) spot[b] = new int[]{x, z};
            }
            int tot = 0; for (int v : count) tot += v;
            for (int b = 6; b <= 8; b++) check(count[b] * 100.0 / tot > 2 && count[b] * 100.0 / tot < 30, String.format("%s fill %.1f%% of the underground regions", MarshintineCaveBiomes159.NAMES[b - 6], count[b] * 100.0 / tot));
            check(overlap == 0, "they only take the plain caves: Flooded Caverns, Glimmer Halls and the rest keep their places");
            // dressing: look through chunks of each
            byte SNOW = 32, ICE = (byte) 156, PACKED = (byte) 157, MYC = (byte) 225, STEM = (byte) 228, GRAVEL = 98;
            int[][] found = new int[9][4]; long t = 0; int nch = 0; int maxEmit = 0;
            for (int b = 6; b <= 8; b++) {
                int cx0 = Math.floorDiv(spot[b][0], 16), cz0 = Math.floorDiv(spot[b][1], 16);
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    long t0 = System.nanoTime(); var c = gen(seed, cx0 + dx, cz0 + dz, 135); t += System.nanoTime() - t0; nch++;
                    int emit = 0;
                    for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -95; y < 60; y++) {
                        byte k = c.get(lx, y, lz); int m = k == 25 ? meta(c, lx, y, lz) : -1;
                        if (k == 25 && m == MarshintineHollowDepths.S_GLOWMOSS) emit++;
                        if (b == 6) { if (k == SNOW) found[6][0]++; if (k == ICE) found[6][1]++; if (k == PACKED) found[6][2]++; }
                        if (b == 7) { if (k == MYC) found[7][0]++; if (k == STEM) found[7][1]++; if (m == MarshintineHollowDepths.S_GLOWMOSS) found[7][2]++; }
                        if (b == 8) { if (k == GRAVEL) found[8][0]++; if (m == MarshintineHollowDepths.S_BLEACHED) found[8][1]++; if (m == MarshintineStates114.S_GRANITE) found[8][2]++; }
                    }
                    maxEmit = Math.max(maxEmit, emit);
                }
                if (b == 6) MarshintineTerrainGen.active = st(135);
            }
            check(found[6][0] > 200 && found[6][1] > 20 && found[6][2] > 200, "Frostvaults: snow on the floors (" + found[6][0] + "), icicles (" + found[6][1] + " ice), packed ice walls (" + found[6][2] + ")");
            check(found[7][0] > 200 && found[7][1] > 4 && found[7][2] > 10, "Mushroom Grottos: mycelium (" + found[7][0] + "), giant mushroom stems (" + found[7][1] + "), glowmoss (" + found[7][2] + ")");
            check(found[8][0] > 200 && found[8][1] > 10 && found[8][2] > 200, "The Old Bones: gravel floors (" + found[8][0] + "), bones (" + found[8][1] + "), granite walls (" + found[8][2] + ")");
            check(maxEmit < 200, "glowmoss stays sparse (at most " + maxEmit + " lights in a chunk, far under the 1024 cap)");
            check(t / 1e6 / nch < 40, String.format("chunks generate in %.1f ms", t / 1e6 / nch));
            // titles
            String[] tt = MarshintineCaveBiomes159.title(seed, spot[7][0], -40, spot[7][1]);
            check(tt != null && tt[1].equals("Mushroom Grottos") && MarshintineCaveBiomes.title(seed, spot[7][0], -40, spot[7][1], true) != null, "the area title shows when you walk in");
            // older realms untouched
            var o1 = gen(seed, Math.floorDiv(spot[8][0], 16), Math.floorDiv(spot[8][1], 16), 134); int bonesOld = 0;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -95; y < 60; y++) if (o1.get(lx, y, lz) == 25 && meta(o1, lx, y, lz) == MarshintineHollowDepths.S_BLEACHED) bonesOld++;
            check(bonesOld == 0, "realms made before v0.1.59 don't get them (no seams)");
            for (int b = 6; b <= 8; b++) System.out.println("spot " + b + " " + spot[b][0] + " " + spot[b][1]);
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0159 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
