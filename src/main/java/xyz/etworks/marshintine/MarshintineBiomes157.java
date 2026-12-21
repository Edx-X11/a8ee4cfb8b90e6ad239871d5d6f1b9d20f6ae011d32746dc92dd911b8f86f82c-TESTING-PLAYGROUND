package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.57: three new Highland biomes, asked for by Māddie.
 * <ul>
 *   <li><b>Snowy Spruce Forest</b>: thick spruce woods under snow in the cold, wet north, the odd great conifer
 *   among them, every bough snow-capped.</li>
 *   <li><b>Mountain Forest Edge</b>: where the woods climb into the mountains: tall old conifers and slim pines on
 *   hilly ground, thinning out the higher it goes until only the hardiest stand below the snow.</li>
 *   <li><b>Extreme Hills</b>: the classic big, steep, broken hills: ridges far higher than the land around them,
 *   grass on the tops, bare stone on the faces, the classic overhangs at full strength, a few hardy spruces.</li>
 * </ul>
 * Written from scratch. New realms only ({@link #GEN_VERSION}).
 */
public final class MarshintineBiomes157 {
    private MarshintineBiomes157() {}

    public static final int GEN_VERSION = 133;
    static final long S_EH = 0x45485731L, S_SF = 0x53465731L, S_MF = 0x4D465731L, S_EHR = 0x45485232L;

    public static boolean on() { return on(MarshintineTerrainGen.active); }
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    /** One of the v0.1.57 land biomes at this column, or null to fall through to the older biome maps. */
    public static BiomeProvider.Biome landBiome(long seed, int wx, int wz, double temp, double humid) {
        if (temp > -0.55 && temp < 0.35 && humid < 0.25 && noise2(seed ^ S_EH, wx / 850.0, wz / 850.0) > 0.30) return BiomeProvider.Biome.EXTREME_HILLS;
        if (temp < -0.45 && humid > 0.05 && noise2(seed ^ S_SF, wx / 700.0, wz / 700.0) > 0.15) return BiomeProvider.Biome.SNOWY_SPRUCE_FOREST;
        if (temp > -0.50 && temp < 0.20 && humid > 0.15 && noise2(seed ^ S_MF, wx / 750.0, wz / 750.0) > 0.24) return BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE;
        return null;
    }

    /** How far into the Extreme Hills a column is, 0 at the border rising smoothly to 1 inside: from the same smooth
     *  fields that pick the biome, so the hills grow out of the land around them with no step at the border. */
    static double hillsWeight(long seed, int wx, int wz) {
        double n = noise2(seed ^ S_EH, wx / 850.0, wz / 850.0);
        if (n <= 0.30) return 0;
        double temp = BiomeProvider.temperature(seed, wx, wz), humid = BiomeProvider.humidity(seed, wx, wz);
        return smooth((n - 0.30) / 0.07) * smooth((0.25 - humid) / 0.07) * smooth((temp + 0.55) / 0.07) * smooth((0.35 - temp) / 0.07);
    }

    /** Extreme Hills: broken ridges up to ~120 blocks over the land around, with rough knolls on top. Blended at the edges. */
    public static double heights(long seed, int wx, int wz, double h, double inland) {
        if (inland <= 0.05) return h;
        double w = hillsWeight(seed, wx, wz);
        if (w <= 0) return h;
        double r = 1 - Math.abs(MarshintineCapital.noise(seed, wx, wz, 110, S_EHR) * 2 - 1);   // ridges
        double k = MarshintineCapital.noise(seed, wx, wz, 34, S_EHR + 1);                          // knolls
        double lift = Math.pow(r, 1.4) * 80 + k * 18 + 24;
        return h + lift * w * inland;
    }

    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    /** How rare trees are on this column (Mountain Forest Edge thins out going up). */
    public static int rarity(BiomeProvider.Biome b, int base, int surf) {
        if (b == BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE && surf > 96) return base + (surf - 96) / 4;
        return base;
    }

    /** The tree for a column of one of these biomes; false for any other biome. */
    static boolean tree(InfiniteChunkWorld.Chunk c, BiomeProvider.Biome b, int lx, int surf, int lz, Random rng, TreeKit t) {
        switch (b) {
            case SNOWY_SPRUCE_FOREST -> {
                if (rng.nextInt(7) == 0) { t.bigConifer(c, lx, surf, lz, rng); t.snowCap(c, lx, surf + 16, lz, 3); }
                else t.pine(c, lx, surf, lz, 7 + rng.nextInt(5), true, rng);
                return true;
            }
            case MOUNTAIN_FOREST_EDGE -> {
                boolean high = surf > 120;
                if (!high && rng.nextInt(3) == 0) t.bigConifer(c, lx, surf, lz, rng);
                else t.pine(c, lx, surf, lz, (high ? 5 : 8) + rng.nextInt(4), surf > 150, rng);
                return true;
            }
            case EXTREME_HILLS -> {
                if (rng.nextInt(3) == 0) t.oak(c, lx, surf, lz, rng);
                else t.pine(c, lx, surf, lz, 5 + rng.nextInt(4), surf > 170, rng);
                return true;
            }
            default -> { return false; }
        }
    }

    /** The terrain generator's tree builders, handed in (they are private to it). */
    interface TreeKit {
        void pine(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, int th, boolean snow, Random rng);
        void bigConifer(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, Random rng);
        void oak(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, Random rng);
        void snowCap(InfiniteChunkWorld.Chunk c, int lx, int fromY, int lz, int r);
    }
}
