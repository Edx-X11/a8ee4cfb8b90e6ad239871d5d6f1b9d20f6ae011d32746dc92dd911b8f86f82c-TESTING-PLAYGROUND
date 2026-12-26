package xyz.etworks.marshintine;

import java.util.*;

/**
 * v0.1.94: Sky Gates, the old way up into the Sky ({@link MarshintineSky}).
 *
 * <p>The gates were raised long ago and lie in ruins across the Highlands: a ring of pale, gold-trimmed Sky Brick
 * standing on a stepped dais, with glyph chevrons set round it, broken pillars, and a weathered chest at its foot.
 * Most have lost a brick or two from the ring. Mend the ring with Sky Bricks (the chest usually holds a few) and use a
 * <b>Sky Key</b> on it (craft: three feathers and an iron ingot): the chevrons light one by one and the opening fills
 * with open sky. Stand in it for two seconds to rise.</p>
 *
 * <p>You come out at the same X and Z, on the highest isle over that spot (or on a small ledge at Y 420 over open sky),
 * through a lit gate the Sky raises for the way back down.</p>
 *
 * <p>A ring is 4 wide and 5 tall round a 2 by 3 opening; its blocks may be Sky Brick, cracked Sky Brick or chevrons, and
 * its corners don't matter. Lit gates share the Misty Veil's saved list of portals, marked with {@link #CODE} plus the
 * dimension they stand in, so no new save data is needed.</p>
 */
public final class MarshintineSkyGate {
    private MarshintineSkyGate() {}

    /** Portal dims at or above this are Sky Gates: CODE + the dimension the gate stands in. */
    public static final int CODE = 100;
    public static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14;
    /** Where an arrival in open sky gets its landing. */
    public static final int OPEN_SKY_Y = 420;
    public static final String LOOT = "marshintine:sky_gate_ruin";
    /** Ruins: one cell in this many blocks may hold one; gated by generation version. */
    static final int CELL = 640, GEN_VERSION = 152;

    public static boolean isGate(MarshintineMistyVeil.Portal p) { return p.dim >= CODE; }

    /** A block that counts as part of a gate ring. */
    public static boolean ringBlock(int id, int meta) {
        return (id & 0xFF) == HOST && (meta == MarshintineSky.S_SKY_BRICK || meta == MarshintineSky.S_CRACKED_SKY_BRICK || meta == MarshintineSky.S_CHEVRON || meta == MarshintineSky.S_CHEVRON_LIT);
    }

    /** Is (x0,y0,z0) the lower corner of an empty 2x3 opening fully ringed by Sky Brick? */
    public static boolean frameOk(MarshintineMistyVeil.Blocks b, int x0, int y0, int z0, boolean ax) {
        for (int i = -1; i <= 2; i++) for (int j = -1; j <= 3; j++) {
            int x = ax ? x0 + i : x0, z = ax ? z0 : z0 + i, y = y0 + j;
            boolean edge = i == -1 || i == 2 || j == -1 || j == 3, corner = (i == -1 || i == 2) && (j == -1 || j == 3);
            if (edge) { if (!corner && !ringBlock(b.id(x, y, z), b.meta(x, y, z))) return false; }
            else if (b.id(x, y, z) != 0) return false;
        }
        return true;
    }

    /** The gate whose ring includes the clicked block, standing in dimension {@code dim}, or null. */
    public static MarshintineMistyVeil.Portal findFrame(MarshintineMistyVeil.Blocks b, int dim, int cx, int cy, int cz) {
        for (int axis = 0; axis < 2; axis++) {
            boolean ax = axis == 0;
            for (int ox = -2; ox <= 1; ox++) for (int oy = -3; oy <= 1; oy++) {
                int x0 = ax ? cx + ox : cx, z0 = ax ? cz : cz + ox, y0 = cy + oy;
                if (frameOk(b, x0, y0, z0, ax)) return new MarshintineMistyVeil.Portal(CODE + dim, x0, y0, z0, ax);
            }
        }
        return null;
    }

    /** Where a ring's chevrons sit: the four corners and the middle of each side. {i, j}. */
    static final int[][] CHEVRONS = {{-1, -1}, {2, -1}, {-1, 3}, {2, 3}, {-1, 1}, {2, 1}};

    /** The blocks of a whole gate ring round an opening at (x0,y0,z0): {x, y, z, id, meta}; lit or dark chevrons. */
    public static List<int[]> frame(int x0, int y0, int z0, boolean ax, boolean lit) {
        List<int[]> out = new ArrayList<>();
        for (int i = -1; i <= 2; i++) for (int j = -1; j <= 3; j++) {
            boolean edge = i == -1 || i == 2 || j == -1 || j == 3;
            int x = ax ? x0 + i : x0, z = ax ? z0 : z0 + i;
            boolean chev = false; for (int[] c : CHEVRONS) chev |= c[0] == i && c[1] == j;
            int meta = chev ? (lit ? MarshintineSky.S_CHEVRON_LIT : MarshintineSky.S_CHEVRON) : MarshintineSky.S_SKY_BRICK;
            out.add(edge ? new int[]{x, y0 + j, z, HOST, meta} : new int[]{x, y0 + j, z, 0, 0});
        }
        return out;
    }

    /** The chevron positions of a gate: {x, y, z}. */
    public static List<int[]> chevrons(MarshintineMistyVeil.Portal p) {
        List<int[]> out = new ArrayList<>();
        for (int[] c : CHEVRONS) out.add(new int[]{p.alongX ? p.x + c[0] : p.x, p.y + c[1], p.alongX ? p.z : p.z + c[0]});
        return out;
    }

    /** Where the way through leads: gates in the Highlands go up, gates in the Sky come down. */
    public static int destination(int from) { return from == MarshintineSky.SKY ? MarshintineMistyVeil.OVERWORLD : MarshintineSky.SKY; }

    /** The Y an arrival in the Sky stands at over (x, z): the highest isle top + 1, or the open-sky landing. */
    public static int skyArrivalY(long seed, int x, int z) {
        int top = MarshintineSky.topAt(seed, x, z);
        return top == Integer.MIN_VALUE ? OPEN_SKY_Y : top + 1;
    }

    /** The colour of a lit gate's opening (a moving pale sky). */
    public static float[] colour(int layer, float time) {
        float a = 0.34f + 0.14f * (float) Math.sin(time * 1.7 + layer * 2.1);
        return new float[]{0.55f + 0.1f * layer, 0.82f, 1.0f, a};
    }

    // ------------------------------------------------------------------ the ruins in the Highlands

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    /** A ruin's site: centre (the opening's lower-left corner), ground level, which way it faces, and its salt. */
    public record Site(int x, int z, int base, boolean alongX, long salt) { }

    static final Map<String, Site> CACHE = new HashMap<>();
    static final Site NONE = new Site(0, 0, 0, true, 0);

    public static Site site(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        String key = seed + ":" + gx + ":" + gz;
        synchronized (CACHE) { Site c = CACHE.get(key); if (c != null) return c == NONE ? null : c; }
        Site made = find(seed, gx, gz, s);
        synchronized (CACHE) { if (CACHE.size() > 4096) CACHE.clear(); CACHE.put(key, made == null ? NONE : made); }
        return made;
    }

    static Site find(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        long h = MarshintineSky.hash(seed ^ 0x6A7EL, gx, gz, 0);
        if (MarshintineSky.unit(h) > 0.55) return null;   // about half the cells hold a ruined gate
        for (int k = 0; k < 5; k++) {
            long r = MarshintineSky.mix(h + k * 7919);
            int x = gx * CELL + 48 + (int) (MarshintineSky.unit(r) * (CELL - 96)), z = gz * CELL + 48 + (int) (MarshintineSky.unit(MarshintineSky.mix(r + 1)) * (CELL - 96));
            MarshintineTerrainGen.ColumnInfo ci = MarshintineTerrainGen.column(seed, x, z, s, new MarshintineTerrainGen.ColumnInfo());
            if (!MarshintineShrines.dryLand(ci, s)) continue;
            int lo = ci.surface, hi = ci.surface;
            for (int[] d : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
                MarshintineTerrainGen.ColumnInfo e = MarshintineTerrainGen.column(seed, x + d[0], z + d[1], s, new MarshintineTerrainGen.ColumnInfo());
                lo = Math.min(lo, e.surface); hi = Math.max(hi, e.surface);
            }
            if (hi - lo > 4) continue;   // too steep
            return new Site(x, z, ci.surface, (r & 1) == 0, MarshintineSky.mix(r + 2));
        }
        return null;
    }

    /** Builds the share of any nearby ruined gate that falls in this Highlands chunk. */
    public static void ruins(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s) {
        if (!on(s)) return;
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int gx = Math.floorDiv(bx - 10, CELL); gx <= Math.floorDiv(bx + 25, CELL); gx++)
            for (int gz = Math.floorDiv(bz - 10, CELL); gz <= Math.floorDiv(bz + 25, CELL); gz++) {
                if (MarshintineSky.unit(MarshintineSky.hash(seed ^ 0x6A7EL, gx, gz, 0)) > 0.55) continue;   // cheap test first
                Site st = site(seed, gx, gz, s);
                if (st != null && st.x + 8 >= bx && st.x - 8 <= bx + 15 && st.z + 8 >= bz && st.z - 8 <= bz + 15) build(c, st);
            }
    }

    static void put(InfiniteChunkWorld.Chunk c, int x, int y, int z, int id, int meta) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, meta);
    }

    /** The gate's blocks: the ruin is the same every time for a site, and only what lies in the chunk is written. */
    public static List<int[]> ruinBlocks(Site st) {
        List<int[]> out = new ArrayList<>();
        Random rng = new Random(st.salt);
        boolean ax = st.alongX;
        int base = st.base;
        // the dais: two steps of sky brick, and the ground cleared above it
        for (int u = -5; u <= 6; u++) for (int v = -4; v <= 4; v++) {
            int x = ax ? st.x + u : st.x + v, z = ax ? st.z + v : st.z + u;
            boolean inner = u >= -3 && u <= 4 && v >= -2 && v <= 2;
            for (int y = base - 2; y <= base; y++) out.add(new int[]{x, y, z, 3, 0});   // a stone footing
            int top = inner ? base + 1 : base;
            out.add(new int[]{x, top, z, HOST, rng.nextInt(5) == 0 ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineSky.S_SKY_BRICK});
            for (int y = top + 1; y <= base + 9; y++) out.add(new int[]{x, y, z, 0, 0});
        }
        // the ring, on the upper step, with dark chevrons
        int y0 = base + 3;   // the opening's floor (the ring's bottom row sits on the step)
        List<int[]> ring = new ArrayList<>();
        for (int[] b : frame(st.x, y0, st.z, ax, false)) {
            if (b[3] == HOST && b[4] == MarshintineSky.S_SKY_BRICK && rng.nextInt(4) == 0) b[4] = MarshintineSky.S_CRACKED_SKY_BRICK;
            if (b[3] == HOST) ring.add(b);
            out.add(b);
        }
        for (int i = -1; i <= 2; i++) { int x = ax ? st.x + i : st.x, z = ax ? st.z : st.z + i; out.add(new int[]{x, y0 - 2, z, HOST, MarshintineSky.S_SKY_BRICK}); }   // under the ring
        // ruined: one to three ring bricks fallen out (never a chevron), lying broken nearby
        int missing = 1 + rng.nextInt(3);
        for (int k = 0; k < missing; k++) {
            int[] b = ring.get(rng.nextInt(ring.size()));
            if (b[4] == MarshintineSky.S_CHEVRON) continue;
            b[3] = 0; b[4] = 0;
        }
        // broken pillars at the dais corners
        for (int[] pc : new int[][]{{-4, -3}, {5, -3}, {-4, 3}, {5, 3}}) {
            int h = rng.nextInt(5);
            int x = ax ? st.x + pc[0] : st.x + pc[1], z = ax ? st.z + pc[1] : st.z + pc[0];
            for (int y = base + 1; y <= base + h; y++) out.add(new int[]{x, y, z, HOST, rng.nextBoolean() ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineSky.S_SKY_BRICK});
        }
        // the chest, at the ring's foot
        int cx = ax ? st.x + 3 : st.x + 2, cz = ax ? st.z + 2 : st.z + 3;
        out.add(new int[]{cx, base + 2, cz, CHEST, 0});
        return out;
    }

    /** Where a site's chest stands. */
    public static int[] chestAt(Site st) { return new int[]{st.alongX ? st.x + 3 : st.x + 2, st.base + 2, st.alongX ? st.z + 2 : st.z + 3}; }

    static void build(InfiniteChunkWorld.Chunk c, Site st) {
        for (int[] b : ruinBlocks(st)) put(c, b[0], b[1], b[2], b[3], b[4]);
        int[] ch = chestAt(st);
        int lx = ch[0] - c.cx * 16, lz = ch[2] - c.cz * 16;
        if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16) MarshintineLootEngine.registerLootChest(ch[0], ch[1], ch[2], LOOT);
    }

    /**
     * The ruin chest's tools are old: mostly worn through (a sixth to a fifth of their uses left) and carrying a random
     * enchantment or two. Called on the chest's freshly rolled loot.
     */
    public static void dressLoot(int[] ids, int[] cnts, int[] tags, Random rng) {
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            if (id == 0 || !MarshintineToolWear.wears(id)) continue;
            int m = MarshintineToolWear.max(id);
            int worn = (int) (m * (0.80 + rng.nextDouble() * 0.15));
            Map<Integer, Integer> set = new LinkedHashMap<>();
            for (int tries = 0; tries < 6 && set.size() < 1 + rng.nextInt(2); tries++) {
                MarshintineEnchants.Ench e = MarshintineEnchants.ALL[rng.nextInt(MarshintineEnchants.ALL.length)];
                if (MarshintineEnchants.relic(e.id()) || MarshintineCurses.curse(e.id()) || !MarshintineEnchants.fits(e.id(), id)) continue;   /* v0.1.107 relics come only from the Sky relic dressing */
                boolean clash = false; for (int k : set.keySet()) clash |= MarshintineEnchants.conflict(k, e.id());
                if (!clash) set.put(e.id(), 1 + rng.nextInt(e.maxLevel()));
            }
            tags[i] = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, set), worn);
        }
    }
}
