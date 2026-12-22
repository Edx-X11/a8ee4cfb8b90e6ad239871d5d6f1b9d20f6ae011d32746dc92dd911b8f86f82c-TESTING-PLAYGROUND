package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.57: Snowy Spruce Forest, Mountain Forest Edge and Extreme Hills. */
public class V0157HighlandBiomesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static InfiniteChunkWorld.Chunk gen(long seed, int cx, int cz, int ver) {
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = ver;
        var c = new InfiniteChunkWorld.Chunk(cx, cz);
        MarshintineTerrainGen.generate(c, seed, null, s, 0);
        return c;
    }

    static boolean log(byte b) { String n = MarshintineBlockData.name(b); return n != null && (n.toLowerCase().contains("log") || n.toLowerCase().contains("wood")); }
    static boolean leaf(byte b) { String n = MarshintineBlockData.name(b); return n != null && (n.toLowerCase().contains("leaves") || n.toLowerCase().contains("needles")); }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = s;
            check(MarshintineWorld114.GEN_VERSION >= 133 && MarshintineBiomes157.on(s), "new realms get the v0.1.57 biomes (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            var B = BiomeProvider.Biome.values(); int n = B.length;
            int sk = BiomeProvider.Biome.SKYWARD_ARCHIPELAGO.ordinal();   // v0.1.68: later biomes are appended after these, so check the positions themselves
            check(BiomeProvider.Biome.SNOWY_SPRUCE_FOREST.ordinal() == sk + 1 && BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE.ordinal() == sk + 2 && BiomeProvider.Biome.EXTREME_HILLS.ordinal() == sk + 3
                    && n > sk + 3, "the three biomes are appended after every older one (saved ids stay the same)");
            check(BiomeProvider.Biome.SNOWY_SPRUCE_FOREST.cold() && !BiomeProvider.Biome.EXTREME_HILLS.cold(), "Snowy Spruce Forest is a cold biome (snow, frozen water)");
            // how much of the world, and where
            var ci = new MarshintineTerrainGen.ColumnInfo(); int land = 0; Map<BiomeProvider.Biome, Integer> cnt = new EnumMap<>(BiomeProvider.Biome.class); Map<BiomeProvider.Biome, int[]> at = new EnumMap<>(BiomeProvider.Biome.class);
            Map<BiomeProvider.Biome, Long> hsum = new EnumMap<>(BiomeProvider.Biome.class);
            for (int x = -4000; x <= 4000; x += 48) for (int z = -4000; z <= 4000; z += 48) { MarshintineTerrainGen.column(seed, x, z, s, ci); if (ci.ocean) continue; land++;
                cnt.merge(ci.biome, 1, Integer::sum); hsum.merge(ci.biome, (long) ci.surface, Long::sum); at.putIfAbsent(ci.biome, new int[]{x, z}); }
            for (var b : new BiomeProvider.Biome[]{BiomeProvider.Biome.SNOWY_SPRUCE_FOREST, BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE, BiomeProvider.Biome.EXTREME_HILLS}) {
                double p = cnt.getOrDefault(b, 0) * 100.0 / land;
                check(p > 1 && p < 12, String.format("%s covers %.1f%% of the land (common enough to find, not everywhere)", b.displayName, p));
            }
            double ehAvg = hsum.get(BiomeProvider.Biome.EXTREME_HILLS) / (double) cnt.get(BiomeProvider.Biome.EXTREME_HILLS), meadow = hsum.get(BiomeProvider.Biome.HIGHLAND_MEADOWS) / (double) cnt.get(BiomeProvider.Biome.HIGHLAND_MEADOWS);
            check(ehAvg > meadow + 25, String.format("Extreme Hills stand high: average ground y %.0f against %.0f in the meadows", ehAvg, meadow));
            // a chunk of each: trees, snow, stone
            int[][] spots = {{-1008, 720}, {-240, -720}, {384, 432}};
            String[] names = {"Snowy Spruce Forest", "Mountain Forest Edge", "Extreme Hills"};
            for (int i = 0; i < 3; i++) {
                int logs = 0, leaves = 0, snow = 0, over = 0; long t = 0;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    long t0 = System.nanoTime(); var c = gen(seed, Math.floorDiv(spots[i][0], 16) + dx, Math.floorDiv(spots[i][1], 16) + dz, MarshintineWorld114.GEN_VERSION); t += System.nanoTime() - t0;
                    for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) { boolean solidAbove = false;
                        for (int y = 400; y > 60; y--) { byte b = c.get(lx, y, lz); if (log(b)) logs++; if (leaf(b)) leaves++; if (b == MarshintineTerrainGen.SNOW) snow++;
                            boolean sol = b == MarshintineTerrainGen.STONE || b == MarshintineTerrainGen.DIRT || b == MarshintineTerrainGen.GRASS;
                            if (!sol && b == 0 && solidAbove && c.get(lx, y - 1, lz) != 0) over++; if (sol) solidAbove = true; } }
                }
                if (i == 0) check(logs > 150 && leaves > 600 && snow > 100, names[i] + ": thick spruce woods under snow (" + logs + " log, " + leaves + " leaf, " + snow + " snow blocks in 9 chunks)");
                if (i == 1) check(logs > 150 && leaves > 600, names[i] + ": tall conifers (" + logs + " log, " + leaves + " leaf blocks in 9 chunks)");
                if (i == 2) check(over > 20 && logs < 400, names[i] + ": steep broken ground with overhangs (" + over + ") and only a few trees (" + logs + " log blocks)");
                check(t / 9e6 < 60, String.format("%s chunks generate in %.1f ms", names[i], t / 9e6));
            }
            check(MarshintineBiomes157.rarity(BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE, 6, 180) > MarshintineBiomes157.rarity(BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE, 6, 90), "the mountain forest thins out going up");
            check(MarshintineOverhangs.strength(seed, 0, 0, 120, 6, BiomeProvider.Biome.EXTREME_HILLS) > MarshintineOverhangs.strength(seed, 0, 0, 120, 6, BiomeProvider.Biome.HIGHLAND_MEADOWS), "the hills' overhangs are always on and stronger than elsewhere");
            // older realms are untouched
            MarshintineWorldgenSettings v132 = MarshintineWorldgenSettings.defaults(); v132.genVersion = 132; MarshintineTerrainGen.active = v132;
            int seen = 0; for (int x = -4000; x <= 4000; x += 96) for (int z = -4000; z <= 4000; z += 96) { var b = BiomeProvider.landBiome(seed, x, z); if (b == BiomeProvider.Biome.SNOWY_SPRUCE_FOREST || b == BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE || b == BiomeProvider.Biome.EXTREME_HILLS) seen++; }
            var o1 = gen(seed, 24, 27, 132); MarshintineTerrainGen.active = s; var o2 = gen(seed, 24, 27, 132);
            int diff = 0; for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -100; y < 400; y++) if (o1.get(lx, y, lz) != o2.get(lx, y, lz)) diff++;
            check(seen == 0 && !MarshintineBiomes157.on(v132) && diff == 0, "realms made before v0.1.57 never get the new biomes and generate exactly as before (no seams)");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0157 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
