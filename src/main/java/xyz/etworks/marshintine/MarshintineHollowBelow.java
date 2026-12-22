package xyz.etworks.marshintine;

/**
 * v0.1.77 "The Hollow Below": the Underhangs, gloamite tools and light you can carry.
 *
 * <ul>
 *   <li><b>The Underhangs.</b> Far beneath the Hollow's archipelago, between Y -140 and -300, rocks hang in the dark
 *   like upturned mountains: a flat crown of mould on top, a long hollowstone keel tapering below, and the whole
 *   underside furred with <b>lumen moss</b> that glows a cold blue-green, with drips of it hanging down. Look over
 *   the edge of any isle and you will see them shining far below. The bigger ones carry a ring of six standing stones
 *   round a reliquary chest.</li>
 *   <li><b>Gloamite tools</b> (pickaxe, axe, shovel, hoe, sword), made from gloamite shards: quick (the fastest in
 *   the Old Valley) though not as long-lived as voidsilver, and they glow in your hand.</li>
 *   <li><b>Light in hand.</b> Holding anything that gives light (a torch, a lantern, a jack o'lantern, NeroStone, a
 *   crystal lamp, lumen moss or a gloamite tool) now lights the way round you.</li>
 * </ul>
 * Written from scratch; a pure function of the realm seed and position. New realms only for the Underhangs.
 */
public final class MarshintineHollowBelow {
    private MarshintineHollowBelow() {}

    public static final int GEN_VERSION = 148;
    public static final int S_LUMEN_MOSS = 82, T_LUMEN_MOSS = 153;
    public static final int GLOAMITE_PICKAXE = 483, GLOAMITE_AXE = 484, GLOAMITE_SHOVEL = 485, GLOAMITE_HOE = 486, GLOAMITE_SWORD = 487, LUMEN_MOSS = 488;
    public static final int GLOAMITE_SHARD = 413;
    public static final int CELL = 160, TOP_HIGH = -140, TOP_LOW = -300;
    static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14, AIR = 0;

    static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }
    static boolean active() { return on(MarshintineTerrainGen.active); }

    /** An Underhang: centre, the height of its crown, radius, keel depth, and whether it carries a stone ring. */
    public record Hang(int x, int z, int top, int r, int keel, boolean ring) {}

    public static Hang of(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, 0x48414E47L);   // "HANG"
        if (Math.floorMod(h, 100L) >= 55) return null;
        int r = 9 + (int) Long.remainderUnsigned(h >>> 8, 12);
        int x = gx * CELL + r + 8 + (int) Long.remainderUnsigned(h >>> 14, CELL - 2 * r - 16);
        int z = gz * CELL + r + 8 + (int) Long.remainderUnsigned(h >>> 30, CELL - 2 * r - 16);
        int top = TOP_LOW + (int) Long.remainderUnsigned(h >>> 46, TOP_HIGH - TOP_LOW);
        int keel = (int) Math.round(r * (1.7 + Long.remainderUnsigned(h >>> 54, 8) / 10.0));
        return new Hang(x, z, top, r, keel, r >= 13 && Long.remainderUnsigned(h >>> 3, 3) == 0);
    }

    /** Writes every Underhang reaching this chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!active()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int gx = Math.floorDiv(x0 - 24, CELL); gx <= Math.floorDiv(x0 + 39, CELL); gx++)
            for (int gz = Math.floorDiv(z0 - 24, CELL); gz <= Math.floorDiv(z0 + 39, CELL); gz++) {
                Hang hg = of(seed, gx, gz);
                if (hg != null && hg.x + hg.r + 2 >= x0 && hg.x - hg.r - 2 <= x0 + 15 && hg.z + hg.r + 2 >= z0 && hg.z - hg.r - 2 <= z0 + 15) write(c, seed, hg);
            }
    }

    static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }

    static void write(InfiniteChunkWorld.Chunk c, long seed, Hang hg) {
        int hollowstone = MarshintineOldKeeps.S_HOLLOWSTONE, mould = MarshintineHollowBiomes.S_MOULD;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz;
            double d = Math.hypot(x - hg.x, z - hg.z);
            double wob = Math.sin((x - hg.x) * 0.45 + hg.r) * 0.9 + Math.cos((z - hg.z) * 0.38 - hg.r) * 0.9;
            double rr = hg.r + wob;
            if (d > rr) continue;
            double t = d / rr;
            int crown = hg.top + (int) Math.round((1 - t * t) * 2.0);                       // a gentle dome on top
            int bottom = hg.top - (int) Math.round(hg.keel * Math.pow(1 - t, 1.5)) - 1;      // the keel tapers to a point
            long ch = mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL));
            for (int y = bottom; y <= crown; y++) {
                int m = y == crown ? mould : y <= bottom + 1 ? S_LUMEN_MOSS : hollowstone;
                put(c, lx, y, lz, HOST, m);
            }
            if (Long.remainderUnsigned(ch, 5) == 0) {   // a drip of lumen moss hanging from the underside
                int len = 1 + (int) Long.remainderUnsigned(ch >>> 8, 6);
                for (int k = 1; k <= len; k++) put(c, lx, bottom - k, lz, HOST, S_LUMEN_MOSS);
            }
        }
        if (!hg.ring) return;
        // six standing stones of hollow brick round a reliquary chest
        int stoneTop = hg.top + 2;
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + hg.r * 0.37;
            int sx = hg.x + (int) Math.round(Math.cos(a) * 6), sz = hg.z + (int) Math.round(Math.sin(a) * 6);
            int lx = sx - c.cx * 16, lz = sz - c.cz * 16;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
            int base = groundAt(c, lx, lz, stoneTop);
            for (int k = 1; k <= 3 + (i % 2); k++) put(c, lx, base + k, lz, HOST, MarshintineHollowRuins.S_BRICK);
            if (i % 2 == 1) put(c, lx, base + 5, lz, HOST, S_LUMEN_MOSS);   // a glowing cap on every other stone
        }
        int lx = hg.x - c.cx * 16, lz = hg.z - c.cz * 16;
        if (lx >= 0 && lx <= 15 && lz >= 0 && lz <= 15) {
            int base = groundAt(c, lx, lz, stoneTop);
            c.set(lx, base + 1, lz, (byte) CHEST); c.setMeta(lx, base + 1, lz, 0);
            MarshintineLootEngine.registerLootChest(hg.x, base + 1, hg.z, "marshintine:hollow_reliquary");
        }
    }

    static int groundAt(InfiniteChunkWorld.Chunk c, int lx, int lz, int from) {
        for (int y = from; y > from - 8; y--) if (c.get(lx, y, lz) != AIR) return y;
        return from - 2;
    }

    static void put(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int id, int meta) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, meta);
    }

    // ---- light ----------------------------------------------------------------------------------------------------
    /** Lumen moss glows like the gloomcaps (cool blue-green). */
    public static int lightAs(int meta) { return meta == S_LUMEN_MOSS ? MarshintineHollowBiomes.GLOOMCAP_LIGHT_AS : 0; }

    public static boolean isGloamiteTool(int id) { return id >= GLOAMITE_PICKAXE && id <= GLOAMITE_SWORD; }

    /** The light carried by a held item: {radius, strength x100}, or null. */
    public static int[] heldLight(int id) {
        if (id <= 0) return null;
        int[] lantern = MarshintineGloomrays.heldLight(id);   // v0.1.83
        if (lantern != null) return lantern;
        if (isGloamiteTool(id)) return new int[]{7, 60};
        if (id == LUMEN_MOSS) return new int[]{6, 50};
        if (id == MarshintineNeroStone.NEROSTONE) return new int[]{11, 90};
        if (id == MarshintinePumpkins.JACK_O_LANTERN) return new int[]{9, 80};
        if (id == GLOAMITE_SHARD) return new int[]{5, 40};
        int[] block = id <= 255 ? MarshintineDynamicLights.itemLight(id) : null;   // torches, lanterns, lamps, glowstone and the like
        return block == null ? null : new int[]{Math.min(12, block[0] + 2), Math.min(95, block[1] + 10)};
    }

    // ---- textures ---------------------------------------------------------------------------------------------------
    public static int[] lumen16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, 0x1A7);
            int base = MarshintineOldKeeps.shade(0xFF1E3A3C, 0.85f + g / 120f);
            if (g > 26) base = 0xFF8AF2E6;           // bright specks
            else if (g > 22) base = 0xFF3FB8B0;      // glowing fronds
            t[y * 16 + x] = base;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_LUMEN_MOSS, lumen16()); }
    public static int[] cubeTile(int meta, int dir) { return meta == S_LUMEN_MOSS ? MarshintineAtlasExt.tile(T_LUMEN_MOSS) : null; }
    public static int dropFor(int meta) { return meta == S_LUMEN_MOSS ? LUMEN_MOSS : 0; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == LUMEN_MOSS) { MarshintineAtlasExt.cube(t, lumen16(), lumen16()); return t; }
        if (!isGloamiteTool(id)) return null;
        int kind = id - GLOAMITE_PICKAXE;
        int head = 0xFFB27CF0, dark = 0xFF5A2E8A, glow = 0xFFF0E0FF, wood = 0xFF3A3448;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) {
                int x = k, y = 15 - k;
                if (k < 4) t[y * 16 + x] = wood;
                else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy >= 0 && yy < 16) t[yy * 16 + xx] = dark; } }
                else if (k < 15) { t[y * 16 + x] = k % 4 == 0 ? glow : head; if (y + 1 < 16) t[(y + 1) * 16 + x] = dark; }
            }
            return t;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;
        switch (kind) {
            case 0 -> { for (int x = 3; x <= 13; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = x % 3 == 0 ? glow : head; t[(y + 1) * 16 + x] = dark; } }
            case 1 -> { for (int y = 1; y <= 7; y++) for (int x = 8; x <= 13; x++) if (x - 8 <= 7 - y + 2) t[y * 16 + x] = x == 8 ? dark : ((x + y) % 4 == 0 ? glow : head); }
            case 2 -> { for (int y = 1; y <= 5; y++) for (int x = 10; x <= 14; x++) if (Math.hypot(x - 12, y - 3) < 2.6) t[y * 16 + x] = (x + y) % 3 == 0 ? glow : head; }
            default -> { for (int x = 8; x <= 13; x++) { t[2 * 16 + x] = x % 2 == 0 ? glow : head; t[3 * 16 + x] = dark; } }
        }
        return t;
    }
}
