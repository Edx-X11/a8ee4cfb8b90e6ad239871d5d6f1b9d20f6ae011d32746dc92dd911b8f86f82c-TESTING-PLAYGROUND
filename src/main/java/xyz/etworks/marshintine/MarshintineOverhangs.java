package xyz.etworks.marshintine;

/**
 * Alpha v0.1.56: classic-style 3D terrain. The Old Valley's land is a heightmap: every column one solid run up to
 * its surface, so hills never lean out over you. In the old days of the genre terrain came from 3D noise, with
 * overhangs, arches, cliffs that lean out and the odd lump of rock left hanging in the air. This pass brings that
 * back where it belongs: on hills and mountains, more the higher and steeper the ground, in broad regions of the
 * world (some ranges are wild, others smooth). Near the sea, on beaches, in valleys, bogs and dunes it does nothing.
 *
 * Within a band around the surface each block is solid when (surface - y) + A * n3(x, y, z) > 0, with n3 a 3D noise
 * in -1..1 and A the column's strength. Ground it exposes gets the column's own top (grass over dirt and so on);
 * undersides stay bare stone. The chunk's column surfaces are updated so trees and decorations follow the new ground.
 * Written from scratch. New realms only ({@link #GEN_VERSION}).
 */
public final class MarshintineOverhangs {
    private MarshintineOverhangs() {}

    public static final int GEN_VERSION = 132;
    public static final double MAX_A = 13.0;
    static final int SEA = InfiniteChunkWorld.SEA_LEVEL;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    /** 3D noise in -1..1: two octaves, squashed vertically so shelves and overhangs run sideways rather than up. */
    static double n3(long seed, int x, int y, int z) {
        double a = MarshintineCapital.noise3(seed ^ 0x0E4A61L, x, y * 1.7, z, 26);
        double b = MarshintineCapital.noise3(seed ^ 0x0E4A62L, x, y * 1.7, z, 10);
        return (a * 0.72 + b * 0.28) * 2 - 1;
    }

    /** The broad regions where the land is wild (0..1). */
    static double wild(long seed, int x, int z) {
        double n = MarshintineCapital.noise(seed, x, z, 420, 0x0E4A63L) * 0.75 + MarshintineCapital.noise(seed, x, z, 140, 0x0E4A64L) * 0.25;
        return smooth(0.42, 0.68, n);
    }

    static double smooth(double a, double b, double v) { double t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); }

    /** The strength of the shaping on a column: nothing near the sea or on gentle ground, most on high, steep, wild land. */
    public static double strength(long seed, int x, int z, int surf, int slope, BiomeProvider.Biome b) {
        if (b == null) return 0;
        switch (b) {
            case SLEEPY_VALLEY, PEAT_BOG, GOLDEN_DUNES, SNOWY_SHORE -> { return 0; }
            default -> { }
        }
        if (b.name().contains("SEA") || b.name().contains("OCEAN") || b.name().contains("RIVER") || b.name().contains("BEACH")) return 0;
        double high = smooth(SEA + 14, SEA + 60, surf);
        double steep = 0.35 + 0.65 * smooth(1, 7, slope);
        if (b == BiomeProvider.Biome.EXTREME_HILLS) return MAX_A * 1.3 * smooth(SEA + 8, SEA + 40, surf) * steep;   // v0.1.57: always wild, and wilder
        return MAX_A * high * steep * wild(seed, x, z);
    }

    /** Reshape the chunk's land (call after the base fill, before carvers). col is the generator's 18 x 18 column table. */
    static void shape(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo[] col, int[] slopes) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (ci.ocean || ci.beach || ci.islandDist >= 0) continue;
            int surf = ci.surface, x = bx + lx, z = bz + lz;
            if (surf < SEA + 10) continue;
            double A = strength(seed, x, z, surf, slopes[lx * 16 + lz], ci.biome);
            if (A < 1.5) continue;
            byte top = c.get(lx, surf, lz), filler = c.get(lx, surf - 1, lz);
            int lo = Math.max(SEA + 4, surf - (int) Math.ceil(A) - 1), hi = surf + (int) Math.ceil(A) + 1;
            boolean changed = false;
            for (int y = lo; y <= hi; y++) {
                double d = (surf - y) + A * n3(seed, x, y, z);
                boolean solid = d > 0, was = c.get(lx, y, lz) != 0;
                if (solid == was) continue;
                if (solid) c.set(lx, y, lz, MarshintineTerrainGen.STONE);
                else c.set(lx, y, lz, (byte) 0);
                changed = true;
            }
            if (!changed) continue;
            // dress the new ground: every solid block open to the air above gets the column's top, the next few its filler
            int newTop = Integer.MIN_VALUE;
            for (int y = hi; y >= lo; y--) {
                if (c.get(lx, y, lz) == 0 || c.get(lx, y + 1, lz) != 0) continue;
                if (newTop == Integer.MIN_VALUE) newTop = y;
                byte cur = c.get(lx, y, lz);
                if (cur != MarshintineTerrainGen.STONE && cur != filler) continue;   // leave ores, gravel and the like
                c.set(lx, y, lz, top);
                for (int k = 1; k <= 2; k++) if (c.get(lx, y - k, lz) == MarshintineTerrainGen.STONE && top != MarshintineTerrainGen.STONE) c.set(lx, y - k, lz, filler == 0 ? top : filler);
            }
            if (newTop != Integer.MIN_VALUE) { ci.surface = newTop; ci.frac = 0; }   // trees and decorations follow the new ground (v0.1.155: and no natural slab on reshaped ground)
        }
    }
}
