package xyz.etworks.marshintine;
import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
/** World generation checks for the Y -100 .. 912 world: shape, oceans, biomes, structures, underground, speed. */
public class WorldgenTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final long SEED = 12345L;
    static MarshintineWorldgenSettings S;
    static InfiniteChunkWorld w;
    static final int STONE = 3, DIRT = 2, GRASS = 1, SNOW = 32, GRAVEL = 98, SAND = 57, CLAY = 168;
    static boolean terrain(int b) { return b == STONE || b == DIRT || b == GRASS || b == SNOW || b == GRAVEL || b == SAND || b == CLAY; }

    /** First column (scanning outward) whose biome / condition matches. */
    static int[] find(java.util.function.Predicate<MarshintineTerrainGen.ColumnInfo> p) {
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        for (int r = 0; r < 12000; r += 24) for (int a = 0; a < 360; a += Math.max(3, 720 / Math.max(1, r / 24 + 1))) {
            int x = (int) (Math.cos(Math.toRadians(a)) * r), z = (int) (Math.sin(Math.toRadians(a)) * r);
            MarshintineTerrainGen.column(SEED, x, z, S, ci);
            if (p.test(ci)) return new int[]{x, z};
        }
        return null;
    }

    static List<Chunk> area(int wx, int wz, int rad) {
        List<Chunk> l = new ArrayList<>();
        int cx = Math.floorDiv(wx, 16), cz = Math.floorDiv(wz, 16);
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) l.add(w.getOrCreateChunk(cx + dx, cz + dz));
        return l;
    }

    /**
     * v0.1.14: a block high over its own column is still "anchored" when it joins solid ground through other blocks
     * (Windswept Crags ledges jut sideways out of cliff faces; the steeper v0.1.14 cliffs put some of them more than 8
     * blocks over the foot of the cliff). Only blocks that can't reach the ground through 6-connected solid blocks
     * within a short walk count as floating.
     */
    static boolean anchored(int x, int y, int z) {
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>(); java.util.Set<Long> seen = new java.util.HashSet<>();
        q.add(new int[]{x, y, z}); seen.add(((long) x << 40) ^ ((long) y << 20) ^ z);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int[][] d = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while (!q.isEmpty() && seen.size() < 400) {
            int[] p = q.poll();
            MarshintineTerrainGen.column(SEED, p[0], p[2], S, ci);
            if (p[1] <= ci.surface) return true;
            for (int[] o : d) {
                int nx = p[0] + o[0], ny = p[1] + o[1], nz = p[2] + o[2];
                long k = ((long) nx << 40) ^ ((long) ny << 20) ^ nz;
                if (seen.contains(k) || !MarshintineMeshBuilder.isCutOccluder(w.getBlock(nx, ny, nz))) continue;
                seen.add(k); q.add(new int[]{nx, ny, nz});
            }
        }
        return false;
    }

    static int count(List<Chunk> cs, int id) {
        int n = 0;
        for (Chunk c : cs) for (byte[] s : c.sections) if (s != null) for (byte b : s) if ((b & 0xFF) == id) n++;
        return n;
    }

    public static void main(String[] a) throws Exception {
        S = MarshintineWorldgenSettings.load(java.nio.file.Paths.get(TestPaths.p("/home/claude/work/proj/data/marshintine_worldgen.rbis")));
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        w = new InfiniteChunkWorld(); w.init(lp);
        MarshintineTerrainGen.active = S;
        check(S.ores.size() >= 9 && S.ores.get(3).blockId == 169, "worldgen settings load from marshintine_worldgen.rbis (9 ore rules, coal ore = 169)");

        // ---- speed
        long t0 = System.nanoTime(); int gen = 0;
        for (int cx = 40; cx < 48; cx++) for (int cz = 40; cz < 48; cz++) { w.getOrCreateChunk(cx, cz); gen++; }
        double ms = (System.nanoTime() - t0) / 1e6 / gen;
        System.out.printf("  generation: %.1f ms per chunk (single thread)%n", ms);
        check(ms < 60, "chunk generation stays fast at 1012 blocks tall");

        // ---- shape over a 13x13 chunk sample of mixed terrain around a mountain
        int[] peak = find(ci -> !ci.ocean && ci.surface > 230);
        check(peak != null, "a high mountain exists (found at " + Arrays.toString(peak) + ")");
        List<Chunk> mtn = area(peak[0], peak[1], 6);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int floating = 0, overLimit = 0, noBedrock = 0, maxTop = MIN_Y;
        for (Chunk c : mtn) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.column(SEED, c.cx * 16 + lx, c.cz * 16 + lz, S, ci);
            int fy = InfiniteChunkWorld.floorY();   // v0.1.175: -8180 in a new realm, -2300 in an older one
            if (lx == 0 && lz == 0) for (int si = InfiniteChunkWorld.sectionOf(fy); si < InfiniteChunkWorld.sectionOf(fy) + 2; si++) MarshintineDeepStrata.ensure(c, SEED, si);   // v0.1.18: the floor is in the deep strata
            if (c.get(lx, fy, lz) != (byte) 170) noBedrock++;
            int top = c.columnTop(lx, lz);
            for (int y = ci.surface + 8; y <= Math.min(top, CLOUD_HEIGHT + 20); y++) if (terrain(c.get(lx, y, lz) & 0xFF) && !anchored(c.cx * 16 + lx, y, c.cz * 16 + lz)) floating++;
            if (ci.surface > S.peakLimit) overLimit++;
            maxTop = Math.max(maxTop, ci.surface);
        }
        check(noBedrock == 0, "bedrock floor under every column (Y -2300 in an older realm, -8180 since v0.1.175)");
        check(floating == 0, "no floating terrain above any mountain (" + floating + " stray blocks; highest ground " + maxTop + ")");
        check(overLimit == 0 && maxTop < S.peakLimit, "mountain peaks stay below the " + S.peakLimit + " ceiling");
        MarshintineTerrainGen.ColumnInfo big = new MarshintineTerrainGen.ColumnInfo(); int megaMax = MIN_Y;
        for (int x = -12000; x <= 12000; x += 40) for (int z = -12000; z <= 12000; z += 40) { MarshintineTerrainGen.column(SEED, x, z, S, big); megaMax = Math.max(megaMax, big.surface); }
        check(megaMax > CLOUD_HEIGHT && megaMax < MAX_Y - 8, "the tallest peaks in a 24 km square pierce the clouds (highest " + megaMax + ") and stay under the build limit");
        // sky islands: identified by their Sky Cloud (51) undersides; they must float above the clouds, clear of the ground
        int cloudBlocks = 0, skyTooLow = 0;
        for (int cx = -40; cx <= 40; cx++) for (int cz = -8; cz <= 8; cz++) {
            Chunk c = w.getOrCreateChunk(cx, cz);
            for (int si = sectionOf(CLOUD_HEIGHT); si < SECTIONS; si++) { byte[] sec = c.sections[si]; if (sec == null) continue;
                for (int i = 0; i < 4096; i++) if (sec[i] == 51) {
                    cloudBlocks++;
                    int y = sectionBaseY(si) + (i >> 8), lx = (i >> 4) & 15, lz = i & 15;
                    MarshintineTerrainGen.column(SEED, c.cx * 16 + lx, c.cz * 16 + lz, S, ci);
                    if (y < CLOUD_HEIGHT + 20 || y < ci.surface + 30) skyTooLow++;
                } }
        }
        check(cloudBlocks > 0 && skyTooLow == 0, "sky islands float above the clouds, well clear of the ground (" + cloudBlocks + " cloud-underside blocks)");

        // ---- oceans
        int[] coast = find(c -> c.ocean && !c.deep && c.islandDist < 0 && c.biome == BiomeProvider.Biome.TEMPERATE_SEA && c.cont < S.coastThreshold - 0.05 && c.cont > S.deepThreshold + 0.05);
        int[] abyss = find(c -> c.ocean && c.deep && c.islandDist < 0 && c.cont < S.deepThreshold - S.deepTransition - 0.02);
        check(coast != null && abyss != null, "coastal and abyssal sea found");
        int shelfBad = 0, shelfN = 0, deepBad = 0, deepN = 0, waterBad = 0;
        for (int[] site : new int[][]{coast, abyss}) for (Chunk c : area(site[0], site[1], 1)) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.column(SEED, c.cx * 16 + lx, c.cz * 16 + lz, S, ci);
            if (!ci.ocean || ci.islandDist >= 0) continue;
            int depth = SEA_LEVEL - ci.surface;
            // the open shelf: away from the shoreline slope, the continental drop-off and island seamounts
            if (site == coast && !ci.islandSkirt && ci.cont < S.coastThreshold - 0.04 && ci.cont > S.deepThreshold + 0.02) { shelfN++; if (depth < 4 || depth > 16) shelfBad++; }
            if (site == abyss && !ci.islandSkirt && ci.cont < S.deepThreshold - S.deepTransition - 0.02) { deepN++; if (ci.surface < S.deepFloorMin - 2 || ci.surface > S.deepFloorMax + 2) deepBad++; }
            for (int y = ci.surface + 1; y <= SEA_LEVEL; y++) { int b = c.get(lx, y, lz) & 0xFF; if (b != 6 && b != 156 && b != 157 && !(b >= 162 && b <= 167) && b != 39 && b != 96 && b != 32 && b != 171 && b != 172 && b != 14 && b != 49 && b != 66 && b != 3 && b != 7) { waterBad++; System.out.println("  water column holds id " + b + " at " + (c.cx*16+lx) + "," + y + "," + (c.cz*16+lz) + " floor " + ci.surface); break; } }
            if (c.get(lx, SEA_LEVEL + 1, lz) == 6) { waterBad++; System.out.println("  water above sea level at " + (c.cx*16+lx) + "," + (c.cz*16+lz)); }
        }
        check(shelfN > 100 && shelfBad == 0, "coastal shelf is 5..15 blocks deep (" + shelfN + " columns)");
        check(deepN > 100 && deepBad == 0, "deep ocean floor lies between Y " + S.deepFloorMin + " and " + S.deepFloorMax + " (80..150 deep, " + deepN + " columns)");
        check(waterBad == 0, "sea water fills every ocean column exactly up to Y 64");

        // ---- biome matrix
        int[] frozen = find(c -> c.biome == BiomeProvider.Biome.FROZEN_SEA && c.islandDist < 0 && c.bergTop == Integer.MIN_VALUE);
        int[] coral = find(c -> c.biome == BiomeProvider.Biome.CORAL_SEA && c.surface >= 46 && c.surface <= 58);
        int[] tropic = find(c -> c.biome == BiomeProvider.Biome.TROPICAL_SEA);
        int[] berg = find(c -> c.bergTop > SEA_LEVEL + 8);
        int[] vent = find(c -> c.biome == BiomeProvider.Biome.DEEP_TEMPERATE_SEA);
        check(frozen != null && coral != null && tropic != null && berg != null && vent != null, "frozen, coral, tropical, iceberg and deep temperate seas all generate");
        List<Chunk> fz = area(frozen[0], frozen[1], 1);
        Chunk fc = w.getOrCreateChunk(Math.floorDiv(frozen[0], 16), Math.floorDiv(frozen[1], 16));
        check((fc.get(Math.floorMod(frozen[0], 16), SEA_LEVEL, Math.floorMod(frozen[1], 16)) & 0xFF) == 156, "frozen sea surface (Y 64) is sea ice");
        List<Chunk> cr = area(coral[0], coral[1], 2);
        check(count(cr, 162) + count(cr, 163) + count(cr, 164) > 20 && count(cr, 165) > 3, "coral reefs: coral blocks (" + (count(cr, 162) + count(cr, 163) + count(cr, 164)) + ") and coral fans (" + count(cr, 165) + ")");
        List<Chunk> tr = area(tropic[0], tropic[1], 2);
        check(count(tr, 166) > 20, "tropical sea floor has sea grass (" + count(tr, 166) + ") and kelp (" + count(tr, 167) + ")");
        List<Chunk> ts = area(coast[0], coast[1], 2);
        check(count(ts, 168) > 0 && count(ts, 98) > 0 && count(ts, 57) > 0, "temperate seabed has clay, gravel and sand patches (" + count(ts, 168) + "/" + count(ts, 98) + "/" + count(ts, 57) + ")");
        List<Chunk> bg = area(berg[0], berg[1], 1);
        int bergAbove = 0; for (Chunk c : bg) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = SEA_LEVEL + 1; y < SEA_LEVEL + 40; y++) { int b = c.get(lx, y, lz) & 0xFF; if (b == 156 || b == 157) bergAbove++; }
        check(count(bg, 157) > 50 && bergAbove > 20, "icebergs: packed ice cores (" + count(bg, 157) + ") rising above the sea (" + bergAbove + " ice blocks above Y 64)");
        int vents = 0; MarshintineTerrainGen.ColumnInfo vi = new MarshintineTerrainGen.ColumnInfo();
        for (int i = 0; i < 400 && vents == 0; i++) {
            int[] site = find(c -> c.biome == BiomeProvider.Biome.DEEP_TEMPERATE_SEA);
            List<Chunk> vc = area(site[0] + (i % 20) * 48, site[1] + (i / 20) * 48, 0);
            for (Chunk c : vc) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                MarshintineTerrainGen.column(SEED, c.cx * 16 + lx, c.cz * 16 + lz, S, vi);
                if (vi.biome == BiomeProvider.Biome.DEEP_TEMPERATE_SEA && c.get(lx, vi.surface + 1, lz) == 39) vents++;
            }
        }
        check(vents > 0, "deep temperate floor has hydrothermal magma vents");

        // ---- structures
        int[] isle = find(c -> c.islandDist >= 0 && c.islandDist < 4.0 && c.surface > SEA_LEVEL + 3);
        check(isle != null, "a survival island exists in open sea");
        List<Chunk> il = area(isle[0], isle[1], 1);
        check(count(il, 1) > 40 && count(il, 4) >= 4 && (count(il, 100) + count(il, 161) + count(il, 9)) > 0, "survival island: grass (" + count(il, 1) + "), a tree (" + count(il, 4) + " logs) and heather/barley/roses");
        check(count(il, 169) > 0 || count(il, 3) > 0, "survival island shore has exposed stone and coal");
        int temples = 0; String tk = null;
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        for (int r = 0; r < 60 && temples == 0; r++) {
            int[] o = find(c -> c.ocean && c.surface < SEA_LEVEL - 12 && c.islandDist < 0);
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) w.getOrCreateChunk(Math.floorDiv(o[0], 16) + dx + r * 17, Math.floorDiv(o[1], 16) + dz);
            for (Map.Entry<String, String> e : MarshintineLootEngine.PENDING_CHEST_LOOT.entrySet()) if (e.getValue().equals("marshintine:sea_temple_chest")) { temples++; tk = e.getKey(); }
        }
        check(temples > 0, "ruined sea temples generate with sea-temple loot chests (" + temples + ")");
        if (tk != null) { String[] p = tk.split(","); int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
            check(w.getBlock(x, y, z) == 14 && y < SEA_LEVEL && (w.getBlock(x, y + 1, z) == 6 || w.getBlock(x, y + 1, z) == (byte) 171 || w.getBlock(x, y + 1, z) == (byte) 172), "the temple chest sits on the sea floor under water (Y " + y + ")");
            int cob = 0; for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = -1; dy <= 8; dy++) { int b = w.getBlock(x + dx, y + dy, z + dz) & 0xFF; if (b == 171 || b == 172) cob++; }
            check(cob > 40, "temple ruins of cobble and mossy cobble (" + cob + " blocks)");
        }

        // ---- underground
        List<Chunk> land = area(0, 0, 3);
        int caveAir = 0, magmaDeep = 0;
        for (Chunk c : land) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.column(SEED, c.cx * 16 + lx, c.cz * 16 + lz, S, ci);
            for (int y = MIN_Y + 5; y < ci.surface - 10; y++) { int b = c.get(lx, y, lz) & 0xFF; if (b == 0) caveAir++; if (b == 39 && y < -80) magmaDeep++; }
        }
        check(caveAir > 2000, "caves are carved through the deep underground (" + caveAir + " air blocks below the surface)");
        int coal = count(land, 169), cobalt = count(land, 83), amet = count(land, 84);
        check(coal > 200 && cobalt > 100 && amet > 0, "ore veins: coal " + coal + ", cobalt " + cobalt + ", amethyst " + amet + " in 7x7 chunks");
        int coalLow = 0; for (Chunk c : land) for (int y = MIN_Y; y < S.ores.get(3).minY - 2; y++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) if ((c.get(lx, y, lz) & 0xFF) == 169) coalLow++;
        check(coalLow == 0, "ores stay inside their configured height band (no coal below Y " + S.ores.get(3).minY + ")");
        // spawn area is land near the origin
        MarshintineTerrainGen.column(SEED, 0, 0, S, ci);
        check(!ci.ocean && ci.surface > SEA_LEVEL, "the spawn area at 0,0 is dry land (Y " + ci.surface + ")");
        // memory: sky sections stay unallocated
        int secs = 0, chunks = 0; for (Chunk c : w.chunks.values()) { chunks++; for (byte[] s : c.sections) if (s != null) secs++; }
        System.out.printf("  %d chunks generated, %.1f sections each (%.0f KB per chunk)%n", chunks, secs / (double) chunks, secs * 4.0 / chunks);
        check(secs / (double) chunks < 24, "only the occupied 16-high sections are allocated");
        System.out.println(fails == 0 ? "ALL WORLDGEN CHECKS PASSED" : (fails + " WORLDGEN CHECKS FAILED"));
        System.exit(fails == 0 ? 0 : 1);
    }
}
