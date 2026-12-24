package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.96 Starfall: meteor-struck sky isles, their craters, cores, cracks and wreckage trails, and the astral ores. */
public class V0196StarfallTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final int HOST = MarshintineStates114.STONE_HOST;

    static int countIn(InfiniteChunkWorld.Chunk c, int... metas) {
        int k = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = MarshintineSky.LOWEST - 80; y < MarshintineSky.TOP + 20; y++)
            if ((c.get(x, y, z) & 0xFF) == HOST) { int m = c.meta(x, y, z); for (int w : metas) if (m == w) { k++; break; } }
        return k;
    }
    static InfiniteChunkWorld.Chunk chunkAt(long seed, int x, int z) {
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
        MarshintineSky.generate(c, seed); return c;
    }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults();
        MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 153 && st.genVersion >= 153, "new realms generate at version 153 (struck isles)");

        // ---- which isles are struck ----
        int isles = 0, struck = 0, barrens = 0, barrensStruck = 0;
        for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, -3000, -3000, 3000, 3000)) {
            if (i.r() < 12 || (i.x() == 0 && i.z() == 0)) continue;
            if (i.biome() == MarshintineSkyBiomes.STARFALL) { barrens++; if (MarshintineStarfall.strike(i) != null) barrensStruck++; }
            else { isles++; if (MarshintineStarfall.strike(i) != null) struck++; }
        }
        System.out.println("  struck: " + struck + " of " + isles + " isles, " + barrensStruck + " of " + barrens + " in the Starfall Barrens");
        check(barrens > 0 && barrensStruck == barrens, "every big isle in the Starfall Barrens was struck");
        double share = struck / (double) Math.max(1, isles);
        check(share > 0.08 && share < 0.2, "and about one isle in seven elsewhere (" + String.format("%.2f", share) + ")");
        check(MarshintineStarfall.strike(MarshintineSky.isle(seed, 0, 0, 7)) == null, "the home isle is never struck");

        // ---- one strike, generated ----
        MarshintineStarfall.Strike s = null;
        for (MarshintineStarfall.Strike t : MarshintineStarfall.strikesNear(seed, -700, -700, 700, 700)) if (t.isle().biome() == MarshintineSkyBiomes.STARFALL && t.r() >= 12) { s = t; break; }
        check(s != null, "a big strike lies near the middle of the Sky");
        InfiniteChunkWorld.Chunk c = chunkAt(seed, s.x(), s.z());
        int lx = Math.floorMod(s.x(), 16), lz = Math.floorMod(s.z(), 16);
        int solidTop = -9999;
        for (int y = s.top() + 8; y > s.bottom() - 5; y--) if (c.get(lx, y, lz) != 0) { solidTop = y; break; }
        check(solidTop < s.top() - 2, "the impact point lies in a hollow below the old ground (" + solidTop + " vs " + s.top() + ")");
        boolean coreRock = (c.get(lx, solidTop, lz) & 0xFF) == HOST && MarshintineStarfall.is(c.meta(lx, solidTop, lz));
        check(coreRock, "and the meteor's core sits in it");
        int met = countIn(c, MarshintineStarfall.S_METEORITE), ores = countIn(c, MarshintineStarfall.S_ASTRAL_METAL_ORE, MarshintineStarfall.S_ASTRAL_GOLD_ORE);
        System.out.println("  crater chunk: " + met + " meteorite, " + ores + " astral ore, " + countIn(c, MarshintineStarfall.S_SCORCHED) + " scorched");
        check(met > 10, "the core is meteorite");
        check(ores > 0, "veined with astral ore");
        check(countIn(c, MarshintineStarfall.S_SCORCHED) > 40, "the crater floor and rim are scorched");
        // quantum ore somewhere in the near cores
        int quantum = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) quantum += countIn(chunkAt(seed, s.x() + dx * 16, s.z() + dz * 16), MarshintineStarfall.S_QUANTUM_ORE);
        int qAll = quantum;
        for (MarshintineStarfall.Strike t : MarshintineStarfall.strikesNear(seed, -500, -500, 500, 500)) { if (qAll > 0) break; qAll += countIn(chunkAt(seed, t.x(), t.z()), MarshintineStarfall.S_QUANTUM_ORE); }
        check(qAll > 0, "Quantum ore turns up deep in the cores");

        // ---- the trail ----
        int trailRock = 0, trailTurf = 0, checked = 0;
        for (int k = 2; k < 14; k++) {
            double[] p = MarshintineStarfall.trailPoint(s, k);
            if (p == null) break;
            InfiniteChunkWorld.Chunk t = chunkAt(seed, (int) Math.floor(p[0]), (int) Math.floor(p[2]));
            int tx = Math.floorMod((int) Math.floor(p[0]), 16), tz = Math.floorMod((int) Math.floor(p[2]), 16), ty = (int) Math.floor(p[1]);
            int b = t.get(tx, ty, tz) & 0xFF; checked++;
            if (b == HOST && MarshintineStarfall.is(t.meta(tx, ty, tz))) trailRock++;
            else if (b == 1 || b == 2 || b == 3) trailTurf++;
        }
        System.out.println("  trail: " + trailRock + " star lumps, " + trailTurf + " isle lumps of " + checked);
        check(trailRock + trailTurf >= checked - 2, "wreckage hangs all along the trail under the isle");
        check(trailRock > 0 && trailTurf > 0, "both star rock and broken pieces of isle");
        double[] p0 = MarshintineStarfall.trailPoint(s, 1), p9 = MarshintineStarfall.trailPoint(s, 9);
        check(p9[1] < p0[1] - 30 && p9[3] <= p0[3] + 1.5, "the trail falls away and the lumps shrink");
        check(p0[1] < s.bottom(), "and starts below the isle");

        // ---- cracks ----
        int cracks = 0, cols = 0;
        for (int x = s.isle().x() - s.isle().r(); x <= s.isle().x() + s.isle().r(); x += 2) for (int z = s.isle().z() - s.isle().r(); z <= s.isle().z() + s.isle().r(); z += 2) {
            if (MarshintineSky.column(s.isle(), x, z) == null) continue; cols++; if (MarshintineStarfall.crack(s, x, z)) cracks++;
        }
        check(cracks > 0 && cracks < cols / 3, "cracks split the isle without wiping it out (" + cracks + " of " + cols + ")");

        // ---- older realms are untouched ----
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 152;
        MarshintineTerrainGen.active = old;
        InfiniteChunkWorld.Chunk o = chunkAt(seed, s.x(), s.z());
        check(countIn(o, MarshintineStarfall.S_METEORITE, MarshintineStarfall.S_SCORCHED, MarshintineStarfall.S_ASTRAL_METAL_ORE) == 0, "a realm made before v0.1.96 gets no strikes");
        MarshintineTerrainGen.active = st;

        // ---- blocks and items ----
        boolean tiles = true;
        for (int m = 100; m <= 104; m++) if (MarshintineStates114.cubeTile(HOST, m, 2) == null) tiles = false;
        check(tiles, "all five blocks have faces");
        check(MarshintineStates114.dropFor(HOST, MarshintineStarfall.S_ASTRAL_METAL_ORE) == MarshintineStarfall.ASTRAL_METAL && MarshintineStates114.dropFor(HOST, MarshintineStarfall.S_ASTRAL_GOLD_ORE) == MarshintineStarfall.ASTRAL_GOLD
                && MarshintineStates114.dropFor(HOST, MarshintineStarfall.S_QUANTUM_ORE) == MarshintineStarfall.QUANTUM_SHARD && MarshintineStates114.dropFor(HOST, MarshintineStarfall.S_METEORITE) == MarshintineStarfall.METEORITE, "the ores drop their metals and shard, meteorite drops itself");
        check(MarshintineTools121.requiredTier(HOST, MarshintineStarfall.S_ASTRAL_METAL_ORE) == 3 && MarshintineTools121.requiredTier(HOST, MarshintineStarfall.S_QUANTUM_ORE) == 4 && MarshintineTools121.requiredTier(HOST, MarshintineStarfall.S_METEORITE) == 2, "iron for the astral ores, rose crystal for Quantum, slate for meteorite");
        check(MarshintineStarfall.lightAs(MarshintineStarfall.S_QUANTUM_ORE) != 0 && MarshintineStarfall.lightAs(MarshintineStarfall.S_METEORITE) == 0, "Quantum ore glows");
        check(MarshintinePumpkins.mineAs(HOST, MarshintineStarfall.S_METEORITE) == 3, "meteorite digs like stone");
        boolean items = true, icons = true;
        for (int id = 534; id <= 538; id++) { if (MarshintineItemRegistry.get(id) == null) items = false; if (MarshintineAtlasExt2.icon16(id) == null) icons = false; }
        check(items && MarshintineItemRegistry.LAST_EXTRA >= 538, "items 534 to 538 are registered");
        check(icons, "with icons");
        check(MarshintineItemRegistry.get(MarshintineStarfall.METEORITE).placeMeta == MarshintineStarfall.S_METEORITE, "meteorite places as meteorite");
        String ids = Files.readString(Path.of("IDS.md")), rbis = Files.readString(Path.of("data/marshintine_items.rbis"));
        check(ids.contains("| 536 | quantum_shard |") && rbis.contains("key: \"scorched_rock\""), "IDS.md and the item data list them");
        String mb = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java"));
        check(mb.contains("MarshintineStarfall.lightAs(s.metaLocal(lx, y, lz))"), "the mesher lights Quantum ore");
        String sky = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineSky.java"));
        check(sky.contains("MarshintineStarfall.apply(c, seed);"), "the Sky carves the strikes");

        System.out.println(fails == 0 ? "ALL " + n + " V0196 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
