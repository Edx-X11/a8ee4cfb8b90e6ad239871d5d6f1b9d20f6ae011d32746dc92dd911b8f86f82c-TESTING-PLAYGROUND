package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.68: the Lowlands, asked for by Māddie: wide, near-flat grassland that is easy to build on.
 *
 * <p>The land lies a few blocks above the sea and rolls only a block or two, from smooth fields that fade into the
 * biomes round it (no cliff at the border). Lone oaks and the odd birch stand far apart. Flowers grow in drifts, each
 * drift mostly one kind (gorse, bluebells, thistles, roses) with mixed meadow between, and ferns in the grass. Shallow
 * ponds lie here and there. Sheep and cattle graze it more than anywhere. Written from scratch. New realms only
 * ({@link #GEN_VERSION}).
 */
public final class MarshintineBiomes168 {
    private MarshintineBiomes168() {}

    public static final int GEN_VERSION = 140;
    static final long S_LOW = 0x4C4F5731L, S_ROLL = 0x524F4C31L, S_POND = 0x504F4E31L, S_DRIFT = 0x44524931L, S_KIND = 0x4B494E31L;

    public static boolean on() { return on(MarshintineTerrainGen.active); }
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    /** The Lowlands' own noise: where it is above the threshold (with temperate, moderate climate) the biome is Lowlands. */
    static double field(long seed, int wx, int wz) { return noise2(seed ^ S_LOW, wx / 1100.0, wz / 1100.0); }

    static boolean climate(double temp, double humid) { return temp > -0.35 && temp < 0.55 && humid > -0.5 && humid < 0.4; }

    /** Lowlands at this column, or null. */
    public static BiomeProvider.Biome landBiome(long seed, int wx, int wz, double temp, double humid) {
        if (climate(temp, humid) && field(seed, wx, wz) > 0.14) return BiomeProvider.Biome.LOWLANDS;
        return null;
    }

    /** 0 outside, rising smoothly to 1 a little way in: the land flattens gradually toward the middle. */
    static double weight(long seed, int wx, int wz) {
        double n = field(seed, wx, wz);
        if (n <= 0.14) return 0;
        double temp = BiomeProvider.temperature(seed, wx, wz), humid = BiomeProvider.humidity(seed, wx, wz);
        if (!climate(temp, humid)) return 0;
        return smooth((n - 0.14) / 0.10) * smooth((temp + 0.35) / 0.08) * smooth((0.55 - temp) / 0.08) * smooth((humid + 0.5) / 0.08) * smooth((0.4 - humid) / 0.08);
    }

    /** The near-flat ground: 4..8 blocks above the sea with long, low rises, and shallow ponds where the pond noise dips. */
    public static double ground(long seed, int wx, int wz) {
        double base = InfiniteChunkWorld.SEA_LEVEL + 5.5 + fbm2(seed ^ S_ROLL, wx, wz, 260, 2) * 2.4 + fbm2(seed ^ S_ROLL, wx, wz, 70, 2) * 0.9;
        double pond = noise2(seed ^ S_POND, wx / 46.0, wz / 46.0);
        if (pond > 0.47) base += (InfiniteChunkWorld.SEA_LEVEL - 2 - base) * smooth((pond - 0.47) / 0.10);   // a bowl sinking below the sea: a pond fills it
        return base;
    }

    public static double heights(long seed, int wx, int wz, double h, double inland) {
        if (inland <= 0.05) return h;
        double w = weight(seed, wx, wz);
        if (w <= 0) return h;
        return h + (ground(seed, wx, wz) - h) * w * Math.min(1, inland * 1.4);
    }

    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    /** Lowland trees: mostly lone oaks, sometimes a birch. */
    static boolean tree(InfiniteChunkWorld.Chunk c, BiomeProvider.Biome b, int lx, int surf, int lz, Random rng, MarshintineBiomes157.TreeKit t) {
        if (b != BiomeProvider.Biome.LOWLANDS) return false;
        if (rng.nextInt(5) == 0) MarshintineWorld114.birch(c, lx, surf, lz, rng);
        else t.oak(c, lx, surf, lz, rng);
        return true;
    }

    /**
     * Flowers and grass on a Lowlands column (called where the other ground cover goes). Drifts: where the drift noise
     * is high, one kind per drift grows thickly; mixed meadow flowers are scattered between; ferns in the grass.
     */
    static boolean decor(InfiniteChunkWorld.Chunk c, long seed, BiomeProvider.Biome b, int wx, int surf, int wz, int lx, int lz, Random rng) {
        if (b != BiomeProvider.Biome.LOWLANDS) return false;
        double drift = noise2(seed ^ S_DRIFT, wx / 22.0, wz / 22.0);
        double p = rng.nextDouble();
        int kind = -1;
        if (drift > 0.42 && p < 0.38) {
            double k = noise2(seed ^ S_KIND, Math.floorDiv(wx, 24) * 1.7, Math.floorDiv(wz, 24) * 1.3);
            kind = k < -0.25 ? MarshintineStates114.F_GORSE : k < 0.05 ? MarshintineStates114.F_BLUEBELLS : k < 0.3 ? 0 : MarshintineStates114.F_THISTLE;
        } else if (p < 0.05) { int r = rng.nextInt(5); kind = r == 0 ? MarshintineStates114.F_GORSE : r == 1 ? MarshintineStates114.F_BLUEBELLS : r == 2 ? MarshintineStates114.F_THISTLE : 0; }   // mixed meadow
        if (kind >= 0) { c.set(lx, surf + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); if (kind > 0) c.setMeta(lx, surf + 1, lz, kind); return true; }
        if (p < 0.075) { c.set(lx, surf + 1, lz, (byte) 100); return true; }   // a little heather in the grass
        return true;   // the rest is open grass
    }
}
