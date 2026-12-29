package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import xyz.etworks.marshintine.InfiniteChunkWorld.Chunk;

/** Alpha v0.1.30: overworld cave biomes and Echoing Chasms. */
public class V0130CaveBiomesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }
    static final long SEED = 31337L;
    static final int HOST = MarshintineStates114.STONE_HOST;

    public static void main(String[] a) throws Exception {
        regions(); chasms(); dressing(); versions(); wiring();
        System.out.println(fails == 0 ? "ALL V0130 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static InfiniteChunkWorld world(int version) {
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp); w.settings().genVersion = version; MarshintineTerrainGen.active = w.settings();
        return w;
    }

    /** A chunk-sized spot whose region has the wanted character. */
    static int[] spot(int biome) {
        for (int r = 0; r < 4000; r += 48) for (int a = 0; a < 16; a++) {
            int x = (int) (Math.cos(a * Math.PI / 8) * r), z = (int) (Math.sin(a * Math.PI / 8) * r);
            boolean all = true;
            for (int dx = 0; dx < 16 && all; dx += 5) for (int dz = 0; dz < 16 && all; dz += 5) all = MarshintineCaveBiomes.regionBiome(SEED, Math.floorDiv(x, 16) * 16 + dx, Math.floorDiv(z, 16) * 16 + dz) == biome;
            if (all) return new int[]{Math.floorDiv(x, 16), Math.floorDiv(z, 16)};
        }
        return null;
    }

    static void regions() {
        int[] n = new int[6];
        for (int x = -3000; x <= 3000; x += 37) for (int z = -3000; z <= 3000; z += 41) n[MarshintineCaveBiomes.regionBiome(SEED, x, z)]++;
        int total = 0; for (int v : n) total += v;
        boolean all = true; for (int b = 0; b <= 4; b++) all &= n[b] > total / 25;
        check(all && n[0] > total / 5, "the five region characters all occur, plain caves are still common " + Arrays.toString(Arrays.copyOf(n, 5)));
        check(MarshintineCaveBiomes.inBand(MarshintineCaveBiomes.MAGMA_TUBES, -60) && !MarshintineCaveBiomes.inBand(MarshintineCaveBiomes.MAGMA_TUBES, -10)
                && MarshintineCaveBiomes.inBand(MarshintineCaveBiomes.ROOTDEEP, 20) && !MarshintineCaveBiomes.inBand(MarshintineCaveBiomes.ROOTDEEP, -50)
                && !MarshintineCaveBiomes.inBand(MarshintineCaveBiomes.FLOODED, -95) && MarshintineCaveBiomes.inBand(MarshintineCaveBiomes.GLIMMER, -5), "each keeps to its depths (magma deep, roots shallow)");
        int[] t = new int[4]; for (int i = 0; i < 4; i++) t[i] = MarshintineCaveBiomes.waterTable(SEED, i * 400, 0);
        boolean level = MarshintineCaveBiomes.waterTable(SEED, 10, 10) == MarshintineCaveBiomes.waterTable(SEED, 60, 90);
        check(level && new HashSet<>(Arrays.asList(t[0], t[1], t[2], t[3])).size() > 1, "a flooded region's water is level, and the level differs between regions");
    }

    static void chasms() {
        int found = 0, deep = 0, surface = 0;
        InfiniteChunkWorld w = world(MarshintineWorld114.GEN_VERSION);
        for (int gx = -6; gx <= 6 && found < 3; gx++) for (int gz = -6; gz <= 6 && found < 3; gz++) {
            MarshintineCaveBiomes.Chasm c = MarshintineCaveBiomes.chasmOf(SEED, gx, gz);
            if (c == null) continue;
            int mx = (int) ((c.x0() + c.x1()) / 2), mz = (int) ((c.z0() + c.z1()) / 2);
            if (MarshintineCaveBiomes.chasmAt(SEED, mx + 0.5, mz + 0.5) == null) continue;
            found++;
            Chunk ch = w.getOrCreateChunk(Math.floorDiv(mx, 16), Math.floorDiv(mz, 16));
            int lx = Math.floorMod(mx, 16), lz = Math.floorMod(mz, 16), open = 0;
            for (int y = MarshintineCaveBiomes.CHASM_BOTTOM; y < 10; y++) if (ch.get(lx, y, lz) == 0) open++;
            if (open >= 70) deep++;
            int top = 0; for (int y = 300; y > -100; y--) if (ch.get(lx, y, lz) != 0 && ch.get(lx, y, lz) != 6) { top = y; break; }
            boolean capped = false; for (int y = top - 1; y > top - 8 && y > -100; y--) if (ch.get(lx, y, lz) != 0) capped = true;
            if (capped) surface++;
        }
        check(found == 3 && deep == 3, "Echoing Chasms are cut a long way down (" + deep + " of " + found + " over 70 blocks of open air)");
        check(surface == found, "and never break the surface: rock still roofs each one");
        double[] mid = null; MarshintineCaveBiomes.Chasm c0 = null;
        for (int gx = -6; gx <= 6 && c0 == null; gx++) for (int gz = -6; gz <= 6 && c0 == null; gz++) c0 = MarshintineCaveBiomes.chasmOf(SEED, gx, gz);
        mid = MarshintineCaveBiomes.chasmAt(SEED, (c0.x0() + c0.x1()) / 2, (c0.z0() + c0.z1()) / 2);
        double[] end = MarshintineCaveBiomes.chasmAt(SEED, c0.x0() + (c0.x1() - c0.x0()) * 0.02, c0.z0() + (c0.z1() - c0.z0()) * 0.02);
        check(mid != null && mid[1] > 1.5 && (end == null || end[1] < mid[1] * 0.4), "a chasm is widest in the middle and narrows to a crack at its ends");
    }

    static Map<String, Integer> census(InfiniteChunkWorld w, int[] at) {
        Map<String, Integer> m = new HashMap<>();
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
            Chunk c = w.getOrCreateChunk(at[0] + dx, at[1] + dz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -98; y < 40; y++) {
                int id = c.get(lx, y, lz) & 0xFF, meta = c.meta(lx, y, lz);
                String k = id == HOST ? "host" + meta : "id" + id;
                m.merge(k, 1, Integer::sum);
            }
        }
        return m;
    }

    static void dressing() {
        InfiniteChunkWorld w = world(MarshintineWorld114.GEN_VERSION);
        int[] g = spot(MarshintineCaveBiomes.GLIMMER), f = spot(MarshintineCaveBiomes.FLOODED), r = spot(MarshintineCaveBiomes.ROOTDEEP), m = spot(MarshintineCaveBiomes.MAGMA_TUBES), o = spot(MarshintineCaveBiomes.ORDINARY);
        check(g != null && f != null && r != null && m != null && o != null, "every kind of region can be found");
        if (g == null || f == null || r == null || m == null || o == null) return;
        Map<String, Integer> G = census(w, g), F = census(w, f), R = census(w, r), M = census(w, m), O = census(w, o);
        int calcite = G.getOrDefault("host" + MarshintineStates114.S_CALCITE, 0), crystal = G.getOrDefault("id7", 0) + G.getOrDefault("id48", 0);
        check(calcite > 100 && crystal > 10 && O.getOrDefault("host" + MarshintineStates114.S_CALCITE, 0) < calcite / 5, "Glimmer Halls are skinned in calcite and studded with crystal (" + calcite + " calcite, " + crystal + " crystals)");
        int water = F.getOrDefault("id6", 0), clay = F.getOrDefault("id168", 0) + F.getOrDefault("id98", 0);
        check(water > 200 && clay > 20, "Flooded Caverns lie under still water over clay and gravel (" + water + " water)");   /* v0.1.187: since the Caves Overhaul any stretch of country can hold a cave lake, so the ordinary sample may be wet too */
        int roots = R.getOrDefault("host" + MarshintineHollowDepths.S_ROOTS, 0), moss = R.getOrDefault("id94", 0);
        check(roots > 10 && moss > 40, "Rootdeep caves hang with roots over mossy floors (" + roots + " roots, " + moss + " moss)");
        int basalt = M.getOrDefault("host" + MarshintineStates114.S_BASALT, 0), magma = M.getOrDefault("id39", 0);
        check(basalt > 100 && magma > Math.min(5, O.getOrDefault("id39", 0)), "Magma Tubes are lined in basalt over magma floors (" + basalt + " basalt, " + magma + " magma)");   /* v0.1.186: lava pools lie in every deep cave now, so this no longer outnumbers the ordinary caves' magma */
        // determinism: the same chunk twice
        Chunk a = world(MarshintineWorld114.GEN_VERSION).getOrCreateChunk(g[0], g[1]), b = world(MarshintineWorld114.GEN_VERSION).getOrCreateChunk(g[0], g[1]);
        boolean same = true; for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -98; y < 40; y++) same &= a.get(lx, y, lz) == b.get(lx, y, lz) && a.meta(lx, y, lz) == b.meta(lx, y, lz);
        check(same, "the same seed always makes the same caves");
    }

    static void versions() {
        int[] g = spot(MarshintineCaveBiomes.GLIMMER);
        Map<String, Integer> old = census(world(120), g);
        check(MarshintineWorld114.GEN_VERSION >= MarshintineCaveBiomes.GEN_VERSION && old.getOrDefault("host" + MarshintineStates114.S_CALCITE, 0) < 50,
                "only realms of generation 121 or newer get cave biomes; an older realm keeps its plain caves, so no seams");
    }

    static void wiring() throws Exception {
        String tg = src("MarshintineTerrainGen.java"), baa = src("MarshintineBaa.java"), app = src("MarshintineGameApp.java");
        check(tg.contains("if (MarshintineCaveBiomes.on(s)) MarshintineCaveBiomes.apply(c, seed, roof);"), "the terrain generator dresses caves after carving");
        check(baa.contains("MarshintineCaveBiomes.title(") && MarshintineCaveBiomes.NAMES.length == 6, "each cave biome has an area title");
        check(app.contains("SoundEngine.playCaveDrip()") && app.contains("SoundEngine.playMagmaBubble()") && app.contains("SoundEngine.playChasmFall()"), "and its own sounds");
        check(app.contains("py <= InfiniteChunkWorld.SEA_LEVEL - 18 && veil.dimension == MarshintineMistyVeil.OVERWORLD"), "fix: the overworld's cave rumble no longer plays in the Hollow");
        check(app.contains("(top - ey > 28 && ey > InfiniteChunkWorld.SEA_LEVEL - 10)"), "fix: a deep cave no longer counts as open sky (cave fog, cave music and muffled rain work deep down)");
        check(app.contains("skyExposure > 0.25f && currentBiome != null"), "fix: the weather's cold doesn't reach you deep underground");
        check(app.contains("if (!hideHud) MarshintineCompendium.renderToast("), "F1 hides advancement toasts too");
    }
}
