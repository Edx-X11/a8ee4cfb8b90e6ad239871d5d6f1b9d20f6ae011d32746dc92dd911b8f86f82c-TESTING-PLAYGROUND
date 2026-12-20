package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * The six biomes of Alpha v0.1.18, generated only in realms made with v0.1.18 or later (genVersion 118), so existing
 * worlds never grow seams. Each is chosen from the climate plus a broad noise patch, gets its own surface materials,
 * and adds features in its chunks:
 * <ul>
 *   <li><b>Alpine Cloud-Peaks</b>: cold high ground capped with snow and calcite, wisps of Sky Cloud clinging round the summits.</li>
 *   <li><b>Crimson &amp; Gold Autumn Highlands</b>: rolling woods whose leaves turn crimson or gold, column by column.</li>
 *   <li><b>Petrified Sea-Arch Coast</b>: pale calcite and granite cliffs, sea stacks and great natural arches in the shallows.</li>
 *   <li><b>Luminous Moss Grotto</b>: deep moss, glowing lichen and toadstools, and mossy sinkholes that light the dusk.</li>
 *   <li><b>Obsidian Ashlands</b>: grey ash plains, obsidian outcrops and open magma vents whose updrafts lift you skyward.</li>
 *   <li><b>Skyward Archipelago</b>: meadows under a sky full of small floating islets.</li>
 * </ul>
 */
public final class MarshintineBiomes118 {
    private MarshintineBiomes118() {}

    public static final int GEN_VERSION = 118;
    static final long S_ASH = 0x41534831L, S_AUT = 0x41555431L, S_MOSS = 0x4D4F5331L, S_ALP = 0x414C5031L, S_SKY = 0x534B5931L,
            S_ARCH = 0x41524331L, S_OUT = 0x4F555431L, S_ISLE = 0x49534C31L;
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LEAVES = 5, WATER = 6, HOST = 25, SNOW = 32, MAGMA = 39,
            SKY_CLOUD = 51, MOSS = 94, LICHEN = 95, TOADSTOOL = (byte) 235;

    public static boolean on() { return on(MarshintineTerrainGen.active); }
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    /** One of the v0.1.18 land biomes at this column, or null to fall through to the older biome maps. */
    public static BiomeProvider.Biome landBiome(long seed, int wx, int wz, double temp, double humid) {
        if (temp > 0.50 && humid < -0.20 && noise2(seed ^ S_ASH, wx / 650.0, wz / 650.0) > 0.20) return BiomeProvider.Biome.OBSIDIAN_ASHLANDS;
        if (temp < -0.35 && temp > -0.80 && noise2(seed ^ S_ALP, wx / 900.0, wz / 900.0) > 0.25) return BiomeProvider.Biome.ALPINE_CLOUD_PEAKS;
        if (humid > 0.40 && temp > -0.30 && temp < 0.50 && noise2(seed ^ S_MOSS, wx / 600.0, wz / 600.0) > 0.35) return BiomeProvider.Biome.LUMINOUS_MOSS_GROTTO;
        if (temp > -0.05 && temp < 0.45 && humid > -0.15 && humid < 0.45 && noise2(seed ^ S_AUT, wx / 800.0, wz / 800.0) > 0.32) return BiomeProvider.Biome.CRIMSON_GOLD_AUTUMN;
        if (temp > -0.40 && temp < 0.60 && noise2(seed ^ S_SKY, wx / 1100.0, wz / 1100.0) > 0.52) return BiomeProvider.Biome.SKYWARD_ARCHIPELAGO;
        if (temp > -0.45 && temp < 0.70 && noise2(seed ^ S_ARCH, wx / 700.0, wz / 700.0) > 0.22) {
            MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
            if (s != null) {
                double c = MarshintineTerrainGen.continentalness(seed, wx, wz, s);
                if (c >= s.coastThreshold - 0.03 && c < s.coastThreshold + 0.06) return BiomeProvider.Biome.PETRIFIED_SEA_ARCHES;
            }
        }
        return null;
    }

    /** Leaf tint for the Crimson &amp; Gold woods: crimson or gold by column, or null elsewhere. */
    public static float[] autumnLeaf(long seed, int wx, int wz) {
        double n = noise2(seed ^ S_AUT ^ 0x5A, wx / 9.0, wz / 9.0);
        return n > 0 ? new float[]{0.80f, 0.22f, 0.16f} : new float[]{0.93f, 0.66f, 0.18f};
    }

    static void stone(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int state) { c.set(lx, y, lz, HOST); c.setMeta(lx, y, lz, state); }
    static void plain(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, byte id) { c.set(lx, y, lz, id); c.setMeta(lx, y, lz, 0); }

    /** Surface materials (called from MarshintineWorld114.surface for these biomes). */
    public static void surface(InfiniteChunkWorld.Chunk c, long seed, int wx, int wz, int lx, int lz, MarshintineTerrainGen.ColumnInfo ci, int slope) {
        int surf = ci.surface, sea = InfiniteChunkWorld.SEA_LEVEL;
        switch (ci.biome) {
            case OBSIDIAN_ASHLANDS -> {
                if (ci.ocean) return;
                for (int y = surf - 2; y <= surf; y++) stone(c, lx, y, lz, MarshintineStates114.S_ASH);
                double out = noise2(seed ^ S_OUT, wx / 11.0, wz / 11.0);
                if (out > 0.45) {   // obsidian outcrops and spires
                    int h = (int) Math.round((out - 0.45) * 14);
                    for (int y = surf - 1; y <= surf + h; y++) stone(c, lx, y, lz, MarshintineStates114.S_OBSIDIAN);
                } else if (surf > sea + 1 && (hash(seed ^ S_ASH, wx, wz) & 255) == 0) {   // an open magma vent: its updraft lifts
                    plain(c, lx, surf, lz, MAGMA); plain(c, lx, surf - 1, lz, MAGMA);
                }
            }
            case ALPINE_CLOUD_PEAKS -> {
                if (ci.ocean) return;
                if (slope >= 3) { stone(c, lx, surf, lz, MarshintineStates114.S_CALCITE); stone(c, lx, surf - 1, lz, MarshintineStates114.S_CALCITE); }
                else if (surf > sea + 30) plain(c, lx, surf, lz, SNOW);
            }
            case PETRIFIED_SEA_ARCHES -> {
                int from = Math.max(InfiniteChunkWorld.BASE_MIN_Y + 5, Math.min(surf - 5, sea - 10));
                boolean granite = noise2(seed ^ S_ARCH, wx / 13.0, wz / 13.0) > 0.25;
                for (int y = from; y <= surf; y++) stone(c, lx, y, lz, granite ? MarshintineStates114.S_GRANITE : MarshintineStates114.S_CALCITE);
                if (!ci.ocean && surf > sea + 3 && slope < 2) plain(c, lx, surf, lz, GRASS);
            }
            case LUMINOUS_MOSS_GROTTO -> {
                if (ci.ocean) return;
                plain(c, lx, surf, lz, MOSS);
                long h = hash(seed ^ S_MOSS, wx, wz);
                if ((h & 15) == 0 && c.get(lx, surf + 1, lz) == AIR) plain(c, lx, surf + 1, lz, LICHEN);
                else if ((h & 63) == 1 && c.get(lx, surf + 1, lz) == AIR) plain(c, lx, surf + 1, lz, TOADSTOOL);
            }
            default -> { }
        }
    }

    /** Features in a chunk of these biomes (called from MarshintineWorld114.decorate). */
    public static void decorate(InfiniteChunkWorld.Chunk c, long seed, MarshintineTerrainGen.ColumnInfo[] col) {
        if (!on()) return;
        MarshintineTerrainGen.ColumnInfo mid = col[(8 + 1) * 18 + (8 + 1)];
        Random r = new Random(mix(seed ^ 0x31313852L ^ (c.cx * 0x9E3779B1L) ^ (c.cz * 0x85EBCA77L)));
        switch (mid.biome) {
            case SKYWARD_ARCHIPELAGO -> { if (r.nextInt(3) != 0) islet(c, r); }
            case PETRIFIED_SEA_ARCHES -> { if (r.nextInt(3) == 0) arch(c, col, r); else if (r.nextInt(2) == 0) stack(c, col, r); }
            case ALPINE_CLOUD_PEAKS -> cloudWisps(c, col, r);
            case LUMINOUS_MOSS_GROTTO -> { if (r.nextInt(4) == 0) sinkhole(c, col, r); }
            default -> { }
        }
    }

    static MarshintineTerrainGen.ColumnInfo at(MarshintineTerrainGen.ColumnInfo[] col, int lx, int lz) { return col[(lx + 1) * 18 + (lz + 1)]; }

    /** A small floating islet, kept inside the chunk: grass on top, dirt, a tapering stone keel. */
    static void islet(InfiniteChunkWorld.Chunk c, Random r) {
        int cx = 6 + r.nextInt(4), cz = 6 + r.nextInt(4), cy = 150 + r.nextInt(80), rad = 3 + r.nextInt(3);
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > rad + 0.3) continue;
            int depth = (int) Math.round((rad - d) * 1.4) + 1;
            int lx = cx + dx, lz = cz + dz;
            plain(c, lx, cy, lz, GRASS);
            for (int k = 1; k <= depth; k++) plain(c, lx, cy - k, lz, k <= 2 ? DIRT : STONE);
        }
        if (r.nextBoolean()) for (int k = 1; k <= 4; k++) plain(c, cx, cy + k, cz, (byte) 4);   // a little lone trunk
    }

    /** A sea arch: a half ring of pale stone standing in the shallows, spanning most of the chunk. */
    static void arch(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        boolean alongX = r.nextBoolean();
        int base = InfiniteChunkWorld.SEA_LEVEL - 4, span = 6, thick = 2, mid = 8;
        for (int a = -span - thick; a <= span + thick; a++) for (int up = 0; up <= span + thick + 4; up++) {
            double d = Math.hypot(a, up);
            if (d < span || d > span + thick) continue;
            for (int w = 6; w <= 9; w++) {
                int lx = alongX ? mid + a : w, lz = alongX ? w : mid + a;
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
                int y = base + up;
                if (y <= at(col, lx, lz).surface && !at(col, lx, lz).ocean) continue;
                stone(c, lx, y, lz, MarshintineStates114.S_CALCITE);
            }
        }
    }

    /** A sea stack: a lone calcite pillar rising from the water. */
    static void stack(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        int lx = 5 + r.nextInt(6), lz = 5 + r.nextInt(6);
        if (!at(col, lx, lz).ocean) return;
        int top = InfiniteChunkWorld.SEA_LEVEL + 4 + r.nextInt(9);
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++)
            for (int y = at(col, lx + dx, lz + dz).surface; y <= top - (dx + dz == 2 ? 2 : 0); y++) stone(c, lx + dx, y, lz + dz, MarshintineStates114.S_CALCITE);
    }

    /** Sky Cloud wisps clinging just above the highest ground of an alpine chunk. */
    static void cloudWisps(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        int best = 0, bx = 8, bz = 8;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) if (at(col, lx, lz).surface > best) { best = at(col, lx, lz).surface; bx = lx; bz = lz; }
        if (best < InfiniteChunkWorld.SEA_LEVEL + 60) return;
        int y = best + 3 + r.nextInt(4);
        for (int k = 0; k < 14; k++) {
            int lx = Math.max(0, Math.min(15, bx + r.nextInt(7) - 3)), lz = Math.max(0, Math.min(15, bz + r.nextInt(7) - 3));
            if (c.get(lx, y, lz) == AIR) plain(c, lx, y, lz, SKY_CLOUD);
        }
    }

    /** A mossy sinkhole: a round pit 4 deep, walls of moss, glowing lichen on its floor. */
    static void sinkhole(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        int cx = 5 + r.nextInt(6), cz = 5 + r.nextInt(6), rad = 2 + r.nextInt(2);
        int top = at(col, cx, cz).surface;
        if (at(col, cx, cz).ocean || top <= InfiniteChunkWorld.SEA_LEVEL + 2) return;
        for (int dx = -rad - 1; dx <= rad + 1; dx++) for (int dz = -rad - 1; dz <= rad + 1; dz++) {
            int lx = cx + dx, lz = cz + dz;
            double d = Math.hypot(dx, dz);
            if (d > rad + 1) continue;
            for (int k = 0; k <= 4; k++) {
                int y = top - k;
                if (d <= rad) plain(c, lx, y, lz, k == 4 ? MOSS : AIR);
                else plain(c, lx, y, lz, MOSS);
            }
            if (d <= rad && r.nextInt(3) == 0) plain(c, lx, top - 3, lz, LICHEN);
        }
    }
}
