package xyz.etworks.marshintine;

/** v0.1.74: the Badlands (Māddie's handbook) and the Stone Spires. */
public class V0174BadlandsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) {
        long seed = 20261220L;
        var B = BiomeProvider.Biome.BADLANDS; var SP = BiomeProvider.Biome.STONE_SPIRES;
        check(B.ordinal() == BiomeProvider.Biome.LOPAN_ISLES.ordinal() + 1 && SP.ordinal() == B.ordinal() + 1, "both appended after the Lopan Isles");
        check(MarshintineWorld114.GEN_VERSION >= MarshintineBiomes174.GEN_VERSION, "generation version " + MarshintineWorld114.GEN_VERSION);
        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 145; MarshintineTerrainGen.active = s;
        int bad = 0, spi = 0, samples = 0;
        for (int x = -6000; x <= 6000; x += 200) for (int z = -6000; z <= 6000; z += 200) { samples++; var b = BiomeProvider.landBiome(seed, x, z); if (b == B) bad++; else if (b == SP) spi++; }
        check(bad * 100.0 / samples > 1 && bad * 100.0 / samples < 10, String.format("the Badlands cover %.1f%% of samples", bad * 100.0 / samples));
        check(spi * 100.0 / samples > 0.5 && spi * 100.0 / samples < 8, String.format("the Stone Spires cover %.1f%%", spi * 100.0 / samples));
        var old = MarshintineWorldgenSettings.defaults(); old.genVersion = 144; MarshintineTerrainGen.active = old;
        check(BiomeProvider.landBiome(seed, 4080, -1872) != B && BiomeProvider.landBiome(seed, 3600, -816) != SP, "older realms don't get them");
        MarshintineTerrainGen.active = s;

        // ---- the Badlands ----
        int bands = 0, ash = 0, scars = 0, crystals = 0, maxSurf = 0, minSurf = 9999, deadLogs = 0;
        java.util.Set<Integer> kinds = new java.util.HashSet<>();
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) {
            var c = new InfiniteChunkWorld.Chunk(Math.floorDiv(4080, 16) + cx, Math.floorDiv(-1872, 16) + cz);
            MarshintineTerrainGen.generate(c, seed, null, s, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int surf = 0;
                for (int y = 200; y > 40; y--) {
                    int b = c.get(x, y, z) & 0xFF, m = c.meta(x, y, z);
                    if (b == 25 && MarshintineBiomes174.isBand(m)) { bands++; kinds.add(m); }
                    if (b == 25 && m == MarshintineStates114.S_ASH) ash++;
                    if (b == 25 && m == MarshintineStates114.S_OBSIDIAN) scars++;
                    if (b == MarshintineStates114.CLUSTER_HOST) crystals++;
                    if (b == 4) deadLogs++;
                    if (surf == 0 && b != 0 && b != 4 && b != 233 && b != MarshintineStates114.CLUSTER_HOST && !(b == 25 && m == 22)) surf = y;
                }
                maxSurf = Math.max(maxSurf, surf); minSurf = Math.min(minSurf, surf);
            }
        }
        System.out.printf("  bands %d (%d kinds), ash %d, scar stone %d, crystals %d, dead wood %d, surface %d..%d%n", bands, kinds.size(), ash, scars, crystals, deadLogs, minSurf, maxSurf);
        check(bands > 2000 && kinds.size() == 4, "cliffs banded in rust, ochre, umber and bleached stone");
        check(ash > 1500, "scorched ash flats");
        check(maxSurf - minSurf >= 25, "mesas rise well above the flats (" + (maxSurf - minSurf) + " blocks)");
        check(scars > 10 && crystals > 3, "wild-magic scars glitter with crystal");
        check(deadLogs > 3, "dead trees");
        check(MarshintineBiomes174.spawnLight(B) == 15 && MarshintineBiomes174.spawnLight(BiomeProvider.Biome.HIGHLAND_MEADOWS) == 7, "monsters walk the Badlands by day, not the meadows");

        // ---- the Stone Spires ----
        int tall = 0, bleached = 0, floor = 0; int top = 0;
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) {
            var c = new InfiniteChunkWorld.Chunk(Math.floorDiv(3600, 16) + cx, Math.floorDiv(-816, 16) + cz);
            MarshintineTerrainGen.generate(c, seed, null, s, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int surf = 0;
                for (int y = 260; y > 40; y--) { int b = c.get(x, y, z) & 0xFF; if (surf == 0 && b != 0 && b != 4 && b != 5 && b != 100 && b != 9) surf = y; if (b == 25 && c.meta(x, y, z) == MarshintineBiomes174.S_BLEACHED) bleached++; }
                if (surf > InfiniteChunkWorld.SEA_LEVEL + 45) tall++; else if (surf < InfiniteChunkWorld.SEA_LEVEL + 20) floor++;
                top = Math.max(top, surf);
            }
        }
        System.out.printf("  spire columns %d, valley columns %d, highest %d, pale stone %d%n", tall, floor, top, bleached);
        check(tall > 150 && floor > 3000, "slender spires stand over a valley floor");
        check(top > InfiniteChunkWorld.SEA_LEVEL + 60, "the tallest rise sixty blocks and more");
        check(bleached > 3000, "their sides are pale stone");

        // ---- blocks ----
        check(MarshintineStates114.cubeTile(25, MarshintineBiomes174.S_RUST, 2) != null && MarshintineStates114.dropFor(25, MarshintineBiomes174.S_UMBER) == MarshintineBiomes174.UMBER_STONE, "banded stones have faces and drop themselves");
        boolean items = true; for (int id = 467; id <= 470; id++) items &= MarshintineItemRegistry.get(id) != null && MarshintineAtlasExt2.icon16(id) != null && MarshintineItemRegistry.get(id).placeMeta == MarshintineBiomes174.S_RUST + id - 467;
        check(items, "items 467..470 place the four stones");
        check(MarshintineBaa.EPITHETS.containsKey("BADLANDS") && MarshintineBaa.EPITHETS.containsKey("STONE_SPIRES"), "title lines");

        System.out.println(fails == 0 ? "ALL " + n + " V0174 BADLANDS CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
