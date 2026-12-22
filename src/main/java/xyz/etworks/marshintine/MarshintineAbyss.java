package xyz.etworks.marshintine;

/**
 * v0.1.82 "The Depths Awaken", part one: the Abyssal Spires and abyssite.
 *
 * <ul>
 *   <li><b>The Abyssal Spires.</b> Far below the Underhangs, from Y -760 up to between -500 and -400, great twisted
 *   spires of hollowstone rise out of the dark, one in about every other 240-block cell of the Hollow. Bands of lumen
 *   moss ring them every thirty blocks and a crown of it glows at the tip, so you can see them from the Underhangs.
 *   Seams of <b>abyssite ore</b> (deep indigo with cold white glints) run through their outer skin.</li>
 *   <li><b>Abyssite</b> needs a tier-5 pickaxe (voidsilver, gloamite or rift). It makes the <b>abyssite tools</b>
 *   (pickaxe, axe, shovel, hoe, sword): tier 6, speed 10, 2600 uses, the longest-lived tools in the game.</li>
 *   <li><b>Tunnelling.</b> The abyssite pickaxe and shovel dig two blocks at once: the one you break and the one above
 *   or below it (whichever makes a walkable tunnel), when that one is the same kind of block, plain earth and stone, or
 *   ore. Sneak to dig just one.</li>
 *   <li><b>The abyssite sword</b> heals you two health whenever it finishes a creature off.</li>
 * </ul>
 * Written from scratch; a pure function of the realm seed and position. New realms only for the spires.
 */
public final class MarshintineAbyss {
    private MarshintineAbyss() {}

    public static final int GEN_VERSION = 149, REST_GEN_VERSION = 150;   // v0.1.84: the Climbers' Rests
    public static final int S_ABYSSITE_ORE = 85, T_ABYSSITE_ORE = 157;
    public static final int ABYSSITE = 498, ABYSSITE_PICKAXE = 499, ABYSSITE_AXE = 500, ABYSSITE_SHOVEL = 501, ABYSSITE_HOE = 502, ABYSSITE_SWORD = 503;
    public static final int CELL = 240, BASE_Y = -760;
    public static final int SWORD_HEAL = 2;
    static final int HOST = MarshintineStates114.STONE_HOST;

    static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }
    static boolean active() { return on(MarshintineTerrainGen.active); }
    static boolean restsOn() { MarshintineWorldgenSettings s = MarshintineTerrainGen.active; return s != null && s.genVersion >= REST_GEN_VERSION; }

    public static boolean isAbyssTool(int id) { return id >= ABYSSITE_PICKAXE && id <= ABYSSITE_SWORD; }
    public static boolean isTunnelTool(int id) { return id == ABYSSITE_PICKAXE || id == ABYSSITE_SHOVEL; }

    // ---- the spires ------------------------------------------------------------------------------------------------
    /** A spire: centre, base radius, height, and the turn of its twist. */
    public record Spire(int x, int z, int r, int height, double twist) {
        public int tip() { return BASE_Y + height; }
    }

    public static Spire of(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, 0x41425953L);   // "ABYS"
        if (Math.floorMod(h, 100L) >= 50) return null;
        int r = 8 + (int) Long.remainderUnsigned(h >>> 8, 7);
        int x = gx * CELL + r + 20 + (int) Long.remainderUnsigned(h >>> 14, CELL - 2 * r - 40);
        int z = gz * CELL + r + 20 + (int) Long.remainderUnsigned(h >>> 30, CELL - 2 * r - 40);
        int height = 260 + (int) Long.remainderUnsigned(h >>> 46, 101);
        double twist = 0.015 + Long.remainderUnsigned(h >>> 56, 20) / 1000.0;
        return new Spire(x, z, r, height, twist);
    }

    /** The spire's radius and centre offset at a height above its base: {radius, dx, dz}. */
    public static double[] slice(Spire s, int up) {
        double t = up / (double) s.height;
        double rad = s.r * Math.pow(1 - t, 0.85) + 0.6;
        double sway = 4.0 * t;   // it leans and turns as it rises
        return new double[]{rad, Math.cos(up * s.twist) * sway, Math.sin(up * s.twist) * sway};
    }

    /** Writes every spire reaching this chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!active()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int gx = Math.floorDiv(x0 - 24, CELL); gx <= Math.floorDiv(x0 + 39, CELL); gx++)
            for (int gz = Math.floorDiv(z0 - 24, CELL); gz <= Math.floorDiv(z0 + 39, CELL); gz++) {
                Spire s = of(seed, gx, gz);
                if (s != null && s.x + s.r + 6 >= x0 && s.x - s.r - 6 <= x0 + 15 && s.z + s.r + 6 >= z0 && s.z - s.r - 6 <= z0 + 15) write(c, seed, s);
            }
    }

    /** What the spire holds at a point: 0 nothing, 1 hollowstone, 2 abyssite ore, 3 lumen moss. */
    public static int at(long seed, Spire s, int x, int y, int z) {
        int up = y - BASE_Y;
        if (up < 0 || up > s.height) return 0;
        double[] sl = slice(s, up);
        double dx = x - s.x - sl[1], dz = z - s.z - sl[2];
        double d = Math.hypot(dx, dz);
        double ridge = 0.9 * Math.sin(Math.atan2(dz, dx) * 5 + up * 0.08);   // five ridges winding up it
        double rr = sl[0] + ridge;
        if (d > rr) return 0;
        if (up >= s.height - 3) return 3;                                     // the glowing crown
        boolean skin = d > rr - 1.6;
        if (skin && up % 30 >= 28) return 3;                                  // a band of lumen moss every thirty blocks
        long ch = MarshintineHollowBelow.mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0x632BE59BD9B4E019L) ^ (z * 0xC2B2AE3D27D4EB4FL));
        if (skin && Long.remainderUnsigned(ch, 1000) < 45) return 2;          // abyssite seams in the outer skin
        return 1;
    }

    static void write(InfiniteChunkWorld.Chunk c, long seed, Spire s) {
        Rest rest = restsOn() ? rest(seed, s) : null;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz;
            if (Math.hypot(x - s.x, z - s.z) > s.r + 10) continue;
            for (int y = BASE_Y; y <= s.tip(); y++) {
                int k = at(seed, s, x, y, z);
                if (rest != null && Math.abs(y - rest.floor() - 2) <= 4) k = restAt(rest, x, y, z, k);
                if (k == 0) continue;
                if (k == 4) { c.set(lx, y, lz, (byte) 0); c.setMeta(lx, y, lz, 0); continue; }   // carved out
                MarshintineHollowBelow.put(c, lx, y, lz, HOST, k == 2 ? S_ABYSSITE_ORE : k == 3 ? MarshintineHollowBelow.S_LUMEN_MOSS : k == 5 ? MarshintineHollowRuins.S_BRICK : MarshintineOldKeeps.S_HOLLOWSTONE);
            }
        }
        if (rest != null) {   // the chest in the middle of the floor
            int lx = rest.cx() - c.cx * 16, lz = rest.cz() - c.cz * 16;
            if (lx >= 0 && lx <= 15 && lz >= 0 && lz <= 15) {
                c.set(lx, rest.floor() + 1, lz, (byte) MarshintineHollowBelow.CHEST); c.setMeta(lx, rest.floor() + 1, lz, 0);
                MarshintineLootEngine.registerLootChest(rest.cx(), rest.floor() + 1, rest.cz(), REST_LOOT);
            }
        }
    }

    // ---- v0.1.84: the Climbers' Rests -----------------------------------------------------------------------------------
    public static final String REST_LOOT = "marshintine:abyss_rest";
    /** A round room carved into a spire: centre, floor height, radius, and the way its doorway faces. */
    public record Rest(int cx, int floor, int cz, int r, double face, double wall) {}

    /** One spire in three, where it is still thick enough, has a Climbers' Rest carved into it about halfway up. */
    public static Rest rest(long seed, Spire s) {
        long h = MarshintineOldKeeps.hash(seed, s.x, s.z, 0x52455354L);   // "REST"
        if (Math.floorMod(h, 3L) != 0) return null;
        int up = (int) (s.height * (0.3 + Long.remainderUnsigned(h >>> 8, 20) / 100.0));
        double[] sl = slice(s, up), top = slice(s, up + 6);
        if (top[0] < 7.5) return null;   // too thin to hollow
        int r = Math.min(5, (int) Math.floor(top[0]) - 3);
        double face = Long.remainderUnsigned(h >>> 20, 360) * Math.PI / 180.0;
        return new Rest((int) Math.round(s.x + sl[1]), BASE_Y + up, (int) Math.round(s.z + sl[2]), r, face, sl[0] + 1.0);
    }

    /**
     * What the rest makes of a point, given what the spire had there (k): 4 carved air, 5 hollow brick, 3 lumen moss,
     * or k unchanged. The room is five high with a brick floor and a ring of moss round its ceiling; a doorway two wide
     * and three high runs out through the wall; a brick landing juts out beyond it.
     */
    public static int restAt(Rest t, int x, int y, int z, int k) {
        int dy = y - t.floor();
        double dx = x - t.cx(), dz = z - t.cz(), d = Math.hypot(dx, dz);
        double along = dx * Math.cos(t.face()) + dz * Math.sin(t.face()), across = -dx * Math.sin(t.face()) + dz * Math.cos(t.face());
        if (d <= t.r()) {
            if (dy == 0) return 5;
            if (dy >= 1 && dy <= 5) return 4;
            if (dy == 6 && d > t.r() - 1.2) return 3;
            return k;
        }
        if (along > 0 && Math.abs(across) <= 1.0) {   // the doorway, out through the wall
            if (k != 0 && dy >= 1 && dy <= 3) return 4;
            if (k != 0 && dy == 0) return 5;
            if (k == 0 && dy == 0 && along > t.wall() - 2 && along <= t.wall() + 3) return 5;   // the landing
            if (k != 0 && dy == 4 && along > t.wall() - 2.5) return 3;                         // a lamp of moss over the door
        }
        return k;
    }

    static int outsideRun(Rest t, double along) { return (int) Math.max(0, Math.floor(along - (t.r() + 4))); }

    // ---- tunnelling ------------------------------------------------------------------------------------------------
    /** Which neighbour a tunnelling tool also digs: the one below a block at head height, otherwise the one above. */
    public static int partnerDy(int targetY, int feetY) { return targetY >= feetY + 1 ? -1 : 1; }

    /** Plain earth and stone that a tunnelling tool will always take along. */
    static boolean plain(int id) { return id == 1 || id == 2 || id == 3 || id == MarshintineBlockProps.SAND || id == MarshintineBlockProps.GRAVEL; }

    /**
     * Whether the second block goes too: the same kind of block as the first (the same state, for the stone host), or
     * plain earth and stone, or ore. Never air, liquids or anything unbreakable.
     */
    public static boolean takesAlong(int targetId, int targetMeta, int id, int meta, boolean ore) {
        if (id == 0 || MarshintineBlockData.hardness(id) < 0) return false;
        if (id == HOST) return (targetId == HOST && meta == targetMeta && !special(meta)) || meta == S_ABYSSITE_ORE || meta == MarshintineOldKeeps.S_HOLLOWSTONE;
        return id == targetId || plain(id) || ore;
    }

    /** Stone-host states that must never be dug by accident: shrines and the Rift Anchor. */
    static boolean special(int meta) { return MarshintineShrines.isShrine(meta) || meta == MarshintineRiftcraft.S_ANCHOR; }

    // ---- textures ---------------------------------------------------------------------------------------------------
    public static int[] ore16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, 0x2B1);
            int base = MarshintineOldKeeps.shade(0xFF2A2638, 0.85f + g / 110f);   // dark hollowstone
            int v = MarshintineOldKeeps.grain(x / 3, y / 3, 0x2B7);
            if (v > 24) base = g > 20 ? 0xFFE8ECFF : 0xFF3C3A9A;                   // an indigo crystal with a cold white glint
            else if (v > 21 && g > 14) base = 0xFF27247A;
            t[y * 16 + x] = base;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_ABYSSITE_ORE, ore16()); }
    public static int[] cubeTile(int meta, int dir) { return meta == S_ABYSSITE_ORE ? MarshintineAtlasExt.tile(T_ABYSSITE_ORE) : null; }
    public static int dropFor(int meta) { return meta == S_ABYSSITE_ORE ? ABYSSITE : 0; }
    /** The faintest glint, so seams catch the eye in the dark. */
    public static int lightAs(int meta) { return meta == S_ABYSSITE_ORE ? 40 : 0; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        int head = 0xFF4A46C0, dark = 0xFF1C1A52, glow = 0xFFE8ECFF, wood = 0xFF7A6650;
        if (id == ABYSSITE) {   // a cut indigo gem
            for (int y = 3; y < 14; y++) for (int x = 3; x < 13; x++) {
                double dx = Math.abs(x - 7.5), dy = y - 8.0;
                if (dx + Math.abs(dy) * 0.9 > 5.6) continue;
                t[y * 16 + x] = (dx < 1 && dy < -1) ? glow : dy < -1.5 ? 0xFF7A76E8 : x < 8 ? head : dark;
            }
            return t;
        }
        if (!isAbyssTool(id)) return null;
        int kind = id - ABYSSITE_PICKAXE;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) {
                int x = k, y = 15 - k;
                if (k < 4) t[y * 16 + x] = wood;
                else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy >= 0 && yy < 16) t[yy * 16 + xx] = dark; } }
                else if (k < 15) { t[y * 16 + x] = k == 10 ? glow : head; if (y + 1 < 16) t[(y + 1) * 16 + x] = dark; if (x + 1 < 16 && k < 14) t[y * 16 + x + 1] = dark; }
            }
            return t;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;
        switch (kind) {
            case 0 -> { for (int x = 2; x <= 14; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = x == 8 ? glow : head; t[(y + 1) * 16 + x] = dark; } }
            case 1 -> { for (int y = 1; y <= 8; y++) for (int x = 8; x <= 14; x++) if (x - 8 <= 8 - y + 1) t[y * 16 + x] = x == 8 ? dark : (x == 12 && y == 3 ? glow : head); }
            case 2 -> { for (int y = 1; y <= 6; y++) for (int x = 9; x <= 14; x++) if (Math.abs(x - 11.5) + Math.abs(y - 3.5) < 3.4) t[y * 16 + x] = x == 11 && y == 3 ? glow : head; }
            default -> { for (int x = 7; x <= 13; x++) { t[2 * 16 + x] = x == 13 ? glow : head; t[3 * 16 + x] = dark; } }
        }
        return t;
    }
}
