package xyz.etworks.marshintine;

/**
 * Alpha v0.1.59: three more cave biomes, for the plain caves the v0.1.30 ones leave alone.
 * <ul>
 *   <li><b>Frostvaults</b> (under the snowy lands, Y -60 up): the cold has got into the rock. Walls skinned in packed
 *   ice, snow drifted on the floors, icicles hanging from the roof.</li>
 *   <li><b>Mushroom Grottos</b> (Y -80 .. -5): mycelium floors, toadstools, and in the bigger caves giant red and brown
 *   mushrooms; flecks of glowmoss on the roof give a faint light.</li>
 *   <li><b>The Old Bones</b> (Y -90 .. -20): dry granite caves floored with gravel, where the great bleached ribs of
 *   something long dead rise out of the ground and bones show in the walls.</li>
 * </ul>
 * Each region keeps one character, as with the older cave biomes. Written from scratch. New realms only
 * ({@link #GEN_VERSION}).
 */
public final class MarshintineCaveBiomes159 {
    private MarshintineCaveBiomes159() {}

    public static final int GEN_VERSION = 135;
    public static final int FROSTVAULT = 6, GROTTO = 7, BONES = 8;
    public static final String[] NAMES = {"Frostvaults", "Mushroom Grottos", "The Old Bones"};
    public static final String[] SUBTITLES = {"The cold got in", "Something grows in the dark", "Something lay down here"};
    public static final int REGION = 200;
    static final long S_REG = 0xCA7E159AL, S_CELL = 0xCA7E159BL;
    static final byte AIR = 0, DIRT = 2, STONE = 3, WATER = 6, SNOW = 32, HOST = 25, GRAVEL = 98,
            ICE = (byte) 156, PACKED_ICE = (byte) 157, MYCELIUM = (byte) 225, RED_CAP = (byte) 226, BROWN_CAP = (byte) 227, STEM = (byte) 228,
            RED_TOADSTOOL = (byte) 234, BROWN_TOADSTOOL = (byte) 235, LUSH_MOSS = 94, GLOW_LICHEN = 95;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    /** The new cave biome for a column region, ignoring depth: 0 when none (plain caves, or an older cave biome). */
    public static int regionBiome(long seed, int x, int z) {
        if (MarshintineCaveBiomes.regionBiome(seed, x, z) != MarshintineCaveBiomes.ORDINARY) return 0;
        BiomeProvider.Biome top = BiomeProvider.landBiome(seed, x, z);
        if (top != null && top.cold()) return FROSTVAULT;
        double r = MarshintineCaveBiomes.noise(seed, x, z, REGION, S_REG);
        if (r < 0.30) return GROTTO;
        if (r > 0.72) return BONES;
        return 0;
    }

    public static boolean inBand(int b, int y) {
        return switch (b) { case FROSTVAULT -> y >= -60; case GROTTO -> y >= -80 && y <= -5; case BONES -> y >= -90 && y <= -20; default -> false; };
    }

    public static int biomeAt(long seed, int x, int y, int z) {
        int b = regionBiome(seed, x, z);
        return b != 0 && inBand(b, y) ? b : 0;
    }

    /** Dresses this chunk's caves. roof: nothing is touched above it. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed, int roof) {
        int bx = c.cx * 16, bz = c.cz * 16, ceiling = Math.min(roof - 6, 60);
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz;
            int region = regionBiome(seed, x, z);
            if (region == 0) continue;
            for (int y = InfiniteChunkWorld.BASE_MIN_Y + 6; y <= ceiling; y++) {
                if (!inBand(region, y)) continue;
                if (c.get(lx, y, lz) == GLOW_LICHEN && region != GROTTO) c.set(lx, y, lz, AIR);   // the plain caves' lichen tufts go too
                if (c.get(lx, y, lz) != AIR) continue;
                if (!MarshintineCaveBiomes.enclosed(c, lx, y, lz)) continue;
                if (c.get(lx, y - 1, lz) == LUSH_MOSS) c.set(lx, y - 1, lz, STONE);   // the plain caves' moss gives way to this biome's own floor
                if (c.get(lx, y + 1, lz) == GLOW_LICHEN && region != GROTTO) c.set(lx, y + 1, lz, AIR);
                long h = MarshintineCaveBiomes.hash(seed, x * 31L + y, z, S_CELL);
                int r = (int) (h & 1023);
                byte above = c.get(lx, y + 1, lz), below = c.get(lx, y - 1, lz);
                switch (region) {
                    case FROSTVAULT -> frost(c, lx, y, lz, h, r, above, below);
                    case GROTTO -> grotto(c, lx, y, lz, h, r, above, below);
                    case BONES -> bones(c, lx, y, lz, h, r, above, below);
                    default -> { }
                }
            }
        }
    }

    static void frost(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h, int r, byte above, byte below) {
        skin(c, lx, y, lz, h, 380, PACKED_ICE, (byte) 0, 0);
        if (above == STONE || above == PACKED_ICE) {
            if (r < 70) {   // an icicle
                int len = 1 + (int) ((h >>> 13) % 3);
                for (int k = 0; k < len && c.get(lx, y - k, lz) == AIR && c.get(lx, y - k - 1, lz) == AIR; k++) c.set(lx, y - k, lz, ICE);
                return;
            }
        }
        if ((below == STONE || below == PACKED_ICE || below == GRAVEL) && c.get(lx, y, lz) == AIR && r < 760) c.set(lx, y, lz, SNOW);
    }

    static void grotto(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h, int r, byte above, byte below) {
        if (below == STONE || below == DIRT) {
            c.set(lx, y - 1, lz, MYCELIUM);
            if (r < 12 && lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12 && headroom(c, lx, y, lz) >= 9) { giant(c, lx, y, lz, h); return; }
            if (r < 34) c.set(lx, y, lz, r < 17 ? RED_TOADSTOOL : BROWN_TOADSTOOL);
        } else if (above == STONE && r < 22) {   // glowmoss on the roof: a faint, sparse light
            c.set(lx, y + 1, lz, HOST); c.setMeta(lx, y + 1, lz, MarshintineHollowDepths.S_GLOWMOSS);
        }
    }

    static int headroom(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        int k = 0; while (k < 14 && c.get(lx, y + k, lz) == AIR) k++; return k;
    }

    /** A giant mushroom: a stem with a domed red cap or a flat brown one, only into air. */
    static void giant(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h) {
        int hr = headroom(c, lx, y, lz);
        boolean red = ((h >>> 20) & 1) == 0;
        int stem = Math.min(hr - 3, 4 + (int) ((h >>> 22) % 3));
        for (int i = 0; i < stem; i++) c.set(lx, y + i, lz, STEM);
        int top = y + stem;
        if (red) {
            for (int dy = 0; dy < 3; dy++) { int rr = dy == 2 ? 1 : 2;
                for (int dx = -rr; dx <= rr; dx++) for (int dz = -rr; dz <= rr; dz++) {
                    if (dy < 2 && Math.abs(dx) < 2 && Math.abs(dz) < 2 && dy == 0) continue;   // hollow under the dome
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    put(c, lx + dx, top + dy - 1, lz + dz, RED_CAP);
                } }
        } else {
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) { if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue; put(c, lx + dx, top, lz + dz, BROWN_CAP); }
        }
    }

    static void put(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, byte b) {
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        if (c.get(lx, y, lz) == AIR) c.set(lx, y, lz, b);
    }

    static void bones(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h, int r, byte above, byte below) {
        skin(c, lx, y, lz, h, 520, HOST, HOST, MarshintineStates114.S_GRANITE);
        if (r > 1012 && above == STONE) { c.set(lx, y + 1, lz, HOST); c.setMeta(lx, y + 1, lz, MarshintineHollowDepths.S_BLEACHED); }   // a bone in the roof
        if (below == STONE || below == HOST) {
            if (r < 4 && lx >= 2 && lx <= 13 && lz >= 2 && lz <= 13 && headroom(c, lx, y, lz) >= 7) { rib(c, lx, y, lz, h); return; }
            if (r < 520) c.set(lx, y - 1, lz, GRAVEL);
            if (r > 1000) { c.set(lx, y, lz, HOST); c.setMeta(lx, y, lz, MarshintineHollowDepths.S_BLEACHED); }   // a loose bone on the floor
        }
    }

    /** A great rib: rises from the floor and curls over sideways. */
    static void rib(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h) {
        int hgt = Math.min(headroom(c, lx, y, lz) - 1, 5 + (int) ((h >>> 21) % 3));
        boolean alongX = ((h >>> 24) & 1) == 0; int dir = ((h >>> 25) & 1) == 0 ? 1 : -1;
        int px = lx, pz = lz;
        for (int i = 0; i < hgt; i++) bone(c, px, y + i, pz);
        for (int k = 1; k <= 2; k++) { if (alongX) px += dir; else pz += dir; bone(c, px, y + hgt - 1 - (k == 2 ? 1 : 0), pz); }
        if (alongX) px += dir; else pz += dir; bone(c, px, y + hgt - 3, pz);
    }

    static void bone(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || c.get(lx, y, lz) != AIR) return;
        c.set(lx, y, lz, HOST); c.setMeta(lx, y, lz, MarshintineHollowDepths.S_BLEACHED);
    }

    /** Turns plain stone round an air cell into id (with meta when id is the stone host), chance in 1024. */
    static void skin(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h, int chance, byte id, byte hostCheck, int meta) {
        int[][] d = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int i = 0; i < 6; i++) {
            int nx = lx + d[i][0], ny = y + d[i][1], nz = lz + d[i][2];
            if (nx < 0 || nx > 15 || nz < 0 || nz > 15 || c.get(nx, ny, nz) != STONE) continue;
            if (((h >>> (i * 5)) & 1023) < chance) { c.set(nx, ny, nz, id); if (id == HOST) c.setMeta(nx, ny, nz, meta); }
        }
    }

    /** The area title underground, or null. */
    public static String[] title(long seed, double x, double y, double z) {
        if (!on(MarshintineTerrainGen.active)) return null;
        int b = biomeAt(seed, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        return b == 0 ? null : new String[]{"cave" + b, NAMES[b - 6], SUBTITLES[b - 6]};
    }
}
