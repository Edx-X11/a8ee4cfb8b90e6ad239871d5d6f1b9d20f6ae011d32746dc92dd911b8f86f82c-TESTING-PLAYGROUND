package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.74: two new lands. Written from scratch. New realms only ({@link #GEN_VERSION}).
 *
 * <h2>The Badlands</h2>
 * From Māddie's handbook: "a dangerous wasteland with leftover magic and monsters ... best avoided unless you're
 * experienced". Hot, dry country of scorched ash flats and gravel, broken by flat-topped <b>mesas</b> and lone
 * <b>hoodoos</b> whose cliffs show bands of rust, ochre, umber and bleached stone. Dead trees stand bare, bones lie in
 * the dust, and <b>wild-magic scars</b> run across the ground: fissures glittering with rose crystal and corundum, the
 * leftovers of an old war of magic. The scars keep the dark close, so monsters walk the Badlands even by day.
 *
 * <h2>The Stone Spires</h2>
 * A mountain land of a different kind: a green valley floor with tall, slender pillars of pale stone rising forty to
 * ninety blocks out of it, sheer-sided, each crowned with grass and a lone pine, with mist pooling between them.
 */
public final class MarshintineBiomes174 {
    private MarshintineBiomes174() {}

    public static final int GEN_VERSION = 145;
    public static final int S_RUST = 65, S_OCHRE = 66, S_UMBER = 67, S_BLEACHED = 68;
    public static final int T_RUST = 135, T_OCHRE = 136, T_UMBER = 137, T_BLEACHED = 138;
    public static final int RUST_STONE = 467, OCHRE_STONE = 468, UMBER_STONE = 469, BLEACHED_STONE = 470;
    static final long S_BAD = 0x42414431L, S_MESA = 0x4D455331L, S_HOODOO = 0x484F4F31L, S_SCAR = 0x53434131L, S_BAND = 0x42414E31L,
            S_SPIRE_F = 0x53504931L, S_SPIRE = 0x53504932L;
    static final int SEA = InfiniteChunkWorld.SEA_LEVEL;
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, GRAVEL = 98, SAND_STONE = (byte) 229, CLAY = (byte) 168;
    static final int STONE_HOST = MarshintineStates114.STONE_HOST;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }
    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    // ---- where ---------------------------------------------------------------------------------------------------
    static double badField(long seed, int wx, int wz) { return noise2(seed ^ S_BAD, wx / 1400.0, wz / 1400.0); }
    static boolean badClimate(double temp, double humid) { return temp > 0.4 && humid < -0.1; }
    static double spireField(long seed, int wx, int wz) { return noise2(seed ^ S_SPIRE_F, wx / 1500.0, wz / 1500.0); }
    static boolean spireClimate(double temp, double humid) { return temp > -0.3 && temp < 0.55 && humid > 0.05; }

    public static BiomeProvider.Biome landBiome(long seed, int wx, int wz, double temp, double humid) {
        if (badClimate(temp, humid) && badField(seed, wx, wz) > 0.18) return BiomeProvider.Biome.BADLANDS;
        if (spireClimate(temp, humid) && spireField(seed, wx, wz) > 0.3) return BiomeProvider.Biome.STONE_SPIRES;
        return null;
    }

    static double badWeight(long seed, int wx, int wz) {
        double n = badField(seed, wx, wz); if (n <= 0.18) return 0;
        double temp = BiomeProvider.temperature(seed, wx, wz), humid = BiomeProvider.humidity(seed, wx, wz);
        if (!badClimate(temp, humid)) return 0;
        return smooth((n - 0.18) / 0.14) * smooth((temp - 0.4) / 0.25) * smooth((-0.1 - humid) / 0.25);
    }
    static double spireWeight(long seed, int wx, int wz) {
        double n = spireField(seed, wx, wz); if (n <= 0.3) return 0;
        double temp = BiomeProvider.temperature(seed, wx, wz), humid = BiomeProvider.humidity(seed, wx, wz);
        if (!spireClimate(temp, humid)) return 0;
        return smooth((n - 0.3) / 0.14) * smooth((temp + 0.3) / 0.2) * smooth((0.55 - temp) / 0.2) * smooth((humid - 0.05) / 0.2);
    }

    // ---- shape ---------------------------------------------------------------------------------------------------
    /** The Badlands ground: ash flats about SEA+12, flat-topped mesas 26..40 higher, and lone hoodoos. */
    public static double badGround(long seed, int wx, int wz) {
        double base = SEA + 12 + fbm2(seed ^ S_BAD, wx, wz, 80, 2) * 4;
        double m = noise2(seed ^ S_MESA, wx / 95.0, wz / 95.0);
        double top = 26 + 14 * (noise2(seed ^ S_MESA, wx / 400.0, wz / 400.0) * 0.5 + 0.5);
        if (m > 0.22) base += top * smooth((m - 0.22) / 0.035);                    // sheer, terraced sides
        else if (m > 0.12) base += 5 * smooth((m - 0.12) / 0.1);                   // talus round the foot
        double hd = hoodoo(seed, wx, wz);
        if (hd > 0) base = Math.max(base, SEA + 12 + hd);
        return base;
    }

    /** Height of a hoodoo standing on this column, or 0. One in about every 30 x 30 blocks. */
    static double hoodoo(long seed, int wx, int wz) {
        int gx = Math.floorDiv(wx, 30), gz = Math.floorDiv(wz, 30);
        long h = hash(seed ^ S_HOODOO, gx, gz);
        if (Math.floorMod(h, 3) != 0) return 0;
        int cx = gx * 30 + 6 + (int) Math.floorMod(h >> 8, 18), cz = gz * 30 + 6 + (int) Math.floorMod(h >> 16, 18);
        double r = 1.6 + Math.floorMod(h >> 24, 3) * 0.6, d = Math.hypot(wx - cx, wz - cz);
        if (d > r + 1.2) return 0;
        double height = 14 + Math.floorMod(h >> 30, 14);
        return d <= r ? height : height * 0.25 * (1 - (d - r) / 1.2);
    }

    /** The Stone Spires: a valley floor about SEA+8, and sheer pillars rising 40..90 blocks. */
    public static double spireGround(long seed, int wx, int wz) {
        double base = SEA + 8 + fbm2(seed ^ S_SPIRE, wx, wz, 70, 2) * 4;
        int gx = Math.floorDiv(wx, 22), gz = Math.floorDiv(wz, 22);
        double best = 0;
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            long h = hash(seed ^ S_SPIRE, gx + ox, gz + oz);
            if (Math.floorMod(h, 5) == 0) continue;   // a gap now and then
            int cx = (gx + ox) * 22 + 4 + (int) Math.floorMod(h >> 8, 14), cz = (gz + oz) * 22 + 4 + (int) Math.floorMod(h >> 16, 14);
            double r = 3 + Math.floorMod(h >> 24, 4) + noise2(seed ^ S_SPIRE, wx / 4.0, wz / 4.0) * 0.8, d = Math.hypot(wx - cx, wz - cz);
            if (d > r + 1.5) continue;
            double height = 40 + Math.floorMod(h >> 32, 50);
            double lift = d <= r ? height : height * smooth(1 - (d - r) / 1.5) * 0.35;
            best = Math.max(best, lift);
        }
        return base + best;
    }

    public static double heights(long seed, int wx, int wz, double h, double inland, MarshintineWorldgenSettings s) {
        if (!on(s) || inland <= 0.05) return h;
        double bw = badWeight(seed, wx, wz);
        if (bw > 0) h += (badGround(seed, wx, wz) - h) * bw * Math.min(1, inland * 1.4);
        double sw = spireWeight(seed, wx, wz);
        if (sw > 0) h += (spireGround(seed, wx, wz) - h) * sw * Math.min(1, inland * 1.4);
        return h;
    }

    // ---- surface and dressing ------------------------------------------------------------------------------------
    /** The band of stone at height y in the Badlands' cliffs (the bands ripple gently across the land). */
    static int band(long seed, int wx, int y, int wz) {
        int off = (int) Math.round(noise2(seed ^ S_BAND, wx / 60.0, wz / 60.0) * 3);
        int[] seq = {S_RUST, S_RUST, S_OCHRE, S_BLEACHED, S_UMBER, S_UMBER, S_RUST, S_OCHRE, S_OCHRE, -1, S_UMBER, S_BLEACHED, S_RUST, -2};
        return seq[Math.floorMod(y + off, seq.length)];   // -1 sandstone, -2 clay
    }

    static void setBand(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int b) {
        if (b == -1) c.set(lx, y, lz, SAND_STONE);
        else if (b == -2) c.set(lx, y, lz, CLAY);
        else { c.set(lx, y, lz, (byte) STONE_HOST); c.setMeta(lx, y, lz, b); }
    }

    /** Re-dresses a column of the new lands after the ground is laid. True when handled. */
    static boolean decor(InfiniteChunkWorld.Chunk c, long seed, BiomeProvider.Biome b, int wx, int surf, int wz, int lx, int lz, Random rng) {
        if (b == BiomeProvider.Biome.BADLANDS) { badlands(c, seed, wx, surf, wz, lx, lz, rng); return true; }
        if (b == BiomeProvider.Biome.STONE_SPIRES) { spires(c, seed, wx, surf, wz, lx, lz, rng); return true; }
        return false;
    }

    static void badlands(InfiniteChunkWorld.Chunk c, long seed, int wx, int surf, int wz, int lx, int lz, Random rng) {
        if (surf < SEA || surf + 6 >= InfiniteChunkWorld.MAX_Y) return;
        boolean cliff = false;   // a cliff face: a neighbour 3 or more lower
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : d) { int x = lx + o[0], z = lz + o[1]; if (x < 0 || x > 15 || z < 0 || z > 15) continue; int ns = topOf(c, x, z, surf); if (ns <= surf - 3) cliff = true; }
        int bottom = Math.max(SEA - 2, surf - 60);
        for (int y = surf - 1; y >= bottom; y--) { byte bl = c.get(lx, y, lz); if (bl == STONE || bl == DIRT || bl == GRASS || bl == (byte) 57) setBand(c, lx, y, lz, band(seed, wx, y, wz)); }
        // the ground: ash and gravel on the flats, banded stone on cliff tops and hoodoos
        double g = noise2(seed ^ S_SCAR, wx / 6.0, wz / 6.0);
        if (cliff || surf > SEA + 30) setBand(c, lx, surf, lz, band(seed, wx, surf, wz));
        else if (g > 0.35) c.set(lx, surf, lz, GRAVEL);
        else { c.set(lx, surf, lz, (byte) STONE_HOST); c.setMeta(lx, surf, lz, MarshintineStates114.S_ASH); }
        if (c.get(lx, surf + 1, lz) != AIR) return;
        // wild-magic scars: thin winding fissures of crystal
        double scar = Math.abs(noise2(seed ^ S_SCAR, wx / 70.0, wz / 70.0));
        if (scar < 0.018 && !cliff) {
            c.set(lx, surf, lz, (byte) STONE_HOST); c.setMeta(lx, surf, lz, MarshintineStates114.S_OBSIDIAN);
            if (rng.nextInt(2) == 0) { c.set(lx, surf + 1, lz, (byte) MarshintineStates114.CLUSTER_HOST); c.setMeta(lx, surf + 1, lz, MarshintineStates114.clusterMeta(rng.nextBoolean() ? MarshintineStates114.C_ROSE : MarshintineStates114.C_CORUNDUM, rng.nextInt(4), false)); }
            return;
        }
        int r = rng.nextInt(400);
        if (r == 0 && lx >= 2 && lx <= 13 && lz >= 2 && lz <= 13) deadTree(c, lx, surf, lz, rng);
        else if (r < 3) { c.set(lx, surf + 1, lz, (byte) STONE_HOST); c.setMeta(lx, surf + 1, lz, MarshintineHollowRuins.S_BONE); }   // bones in the dust
        else if (r < 9) c.set(lx, surf + 1, lz, (byte) MarshintineTerrainGen.SCRUB_BUSH);
    }

    static int topOf(InfiniteChunkWorld.Chunk c, int x, int z, int near) {
        for (int y = near + 50; y > near - 50; y--) { byte b = c.get(x, y, z); if (b != AIR && b != 6) return y; }
        return near - 50;
    }

    /** A dead tree: a bare grey trunk with two or three crooked branches. */
    static void deadTree(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, Random rng) {
        int h = 3 + rng.nextInt(3);
        for (int i = 1; i <= h; i++) c.set(lx, surf + i, lz, LOG);
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int k = 0; k < 2 + rng.nextInt(2); k++) {
            int[] o = d[rng.nextInt(4)]; int y = surf + h - rng.nextInt(2);
            for (int s = 1; s <= 2; s++) { int x = lx + o[0] * s, z = lz + o[1] * s; if (x < 0 || x > 15 || z < 0 || z > 15) break; if (c.get(x, y + (s == 2 ? 1 : 0), z) == AIR) c.set(x, y + (s == 2 ? 1 : 0), z, LOG); }
        }
    }

    static void spires(InfiniteChunkWorld.Chunk c, long seed, int wx, int surf, int wz, int lx, int lz, Random rng) {
        if (surf < SEA || surf + 8 >= InfiniteChunkWorld.MAX_Y) return;
        double valley = SEA + 8 + fbm2(seed ^ S_SPIRE, wx, wz, 70, 2) * 4;
        boolean spire = surf > valley + 10;
        if (spire) {   // pale stone all the way up the sides; a grass cap
            for (int y = surf - 1; y >= (int) valley - 2; y--) { byte bl = c.get(lx, y, lz); if (bl == STONE || bl == DIRT || bl == GRASS) { c.set(lx, y, lz, (byte) STONE_HOST); c.setMeta(lx, y, lz, (y + wx * 3 + wz) % 7 == 0 ? MarshintineStates114.S_CALCITE : S_BLEACHED); } }
            c.set(lx, surf, lz, GRASS);
            if (c.get(lx, surf + 1, lz) == AIR && lx >= 2 && lx <= 13 && lz >= 2 && lz <= 13 && rng.nextInt(18) == 0) pine(c, lx, surf, lz, 5 + rng.nextInt(3));
            else if (c.get(lx, surf + 1, lz) == AIR && rng.nextInt(5) == 0) c.set(lx, surf + 1, lz, (byte) 100);
            // vines trailing down the faces
            return;
        }
        if (c.get(lx, surf, lz) != GRASS || c.get(lx, surf + 1, lz) != AIR) return;
        int r = rng.nextInt(100);
        if (r < 2 && lx >= 2 && lx <= 13 && lz >= 2 && lz <= 13) pine(c, lx, surf, lz, 6 + rng.nextInt(4));
        else if (r < 14) c.set(lx, surf + 1, lz, (byte) 100);
        else if (r < 18) { c.set(lx, surf + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, surf + 1, lz, MarshintineStates114.F_BLUEBELLS); }
    }

    static void pine(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, int h) {
        for (int i = 1; i <= h; i++) c.set(lx, surf + i, lz, LOG);
        int top = surf + h + 1;
        c.set(lx, top, lz, (byte) 5);
        for (int y = surf + 3; y < top; y++) {
            int r = (top - y) % 3 == 0 ? 1 : Math.min(2, 1 + (top - y) / 3);
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                int x = lx + dx, z = lz + dz;
                if (Math.abs(dx) + Math.abs(dz) > r + 1 || (dx == 0 && dz == 0) || x < 0 || x > 15 || z < 0 || z > 15) continue;
                if (c.get(x, y, z) == AIR) c.set(x, y, z, (byte) 5);
            }
        }
    }

    // ---- monsters ------------------------------------------------------------------------------------------------
    /** The scars keep the dark close: in the Badlands, monsters may come up in light up to this level (so by day). */
    public static int spawnLight(BiomeProvider.Biome b) { return b == BiomeProvider.Biome.BADLANDS ? 15 : 7; }

    // ---- textures ------------------------------------------------------------------------------------------------
    /** Banded sedimentary stone: base colour with fine darker strata lines and grain. */
    public static int[] stone16(int state) {
        int base = switch (state) { case S_RUST -> 0xFFA4553A; case S_OCHRE -> 0xFFC98F45; case S_UMBER -> 0xFF6E4E3A; default -> 0xFFE3D6C2; };
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float k = 0.9f + MarshintineOldKeeps.grain(x, y, 0xBA0 + state) / 250f;
            if (y % 5 == 2) k *= 0.88f;          // strata lines
            if (y % 5 == 3) k *= 1.05f;
            t[y * 16 + x] = MarshintineOldKeeps.shade(base, k);
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_RUST, stone16(S_RUST));
        MarshintinePumpkins.put(sheet, w, cell, T_OCHRE, stone16(S_OCHRE));
        MarshintinePumpkins.put(sheet, w, cell, T_UMBER, stone16(S_UMBER));
        MarshintinePumpkins.put(sheet, w, cell, T_BLEACHED, stone16(S_BLEACHED));
    }

    public static boolean isBand(int meta) { return meta >= S_RUST && meta <= S_BLEACHED; }
    public static int[] cubeTile(int meta, int dir) { return isBand(meta) ? MarshintineAtlasExt.tile(T_RUST + meta - S_RUST) : null; }
    public static int dropFor(int meta) { return isBand(meta) ? RUST_STONE + meta - S_RUST : 0; }
    public static int[] icon16(int id) {
        if (id < RUST_STONE || id > BLEACHED_STONE) return null;
        int[] c = new int[256], t = stone16(S_RUST + id - RUST_STONE);
        MarshintineAtlasExt.cube(c, t, t);
        return c;
    }
}
