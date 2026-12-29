package xyz.etworks.marshintine;

import java.util.*;

/**
 * Minecraft-style flowing water (written from scratch; behaviour modelled on classic sandbox water).
 *
 * Water keeps block id 6 everywhere, so swimming, drowning, buckets and rendering checks stay unchanged.
 * Each water cell has a level stored per chunk ({@link InfiniteChunkWorld.Chunk#fluid}):
 *   0 = source, 1..7 = flowing (distance from a source), 8 = falling.
 * Rules, evaluated four times a second for cells that changed or have a changed neighbour:
 *   - water falls into any open cell below it;
 *   - water resting on something solid spreads sideways one level weaker, up to level 7, preferring
 *     directions that lead to a drop within 4 blocks;
 *   - a flowing cell with no supply dries up;
 *   - a cell between two or more sources, resting on something solid or on a source, becomes a source
 *     itself (infinite water).
 * Only loaded chunks are touched: unloaded neighbours count as solid, so water never forces worldgen.
 * Flowing water is saved as air and re-flows from the saved sources on load (see {@link #settleLoadedChunk}).
 */
public final class MarshintineFluidEngine {
    private MarshintineFluidEngine() {}

    public static final byte WATER = 6, AIR = 0;
    public static final int SOURCE = 0, FALLING = 8, MAX_FLOW = 7;
    public static final float TICK_SECONDS = 0.25f;
    public static final int MAX_UPDATES_PER_TICK = 4096;
    public static boolean enabled = true;

    private static final LinkedHashSet<Long> PENDING = new LinkedHashSet<>();
    private static float accumulator = 0f;
    public static int updatesLastTick = 0;

    private static final int[][] HORIZ = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public static void reset() { PENDING.clear(); accumulator = 0f; }
    public static int pendingCount() { return PENDING.size(); }

    // y is stored relative to the world floor (0..16383) in the low 14 bits (v0.1.175 the Taller World; was 13); x and z 25 bits each (+-16 million)
    static long pack(int x, int y, int z) { return ((long) (x & 0x1FFFFFF) << 39) | ((long) (z & 0x1FFFFFF) << 14) | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFF); }
    static int ux(long p) { return (int) (p >> 39) << 7 >> 7; }
    static int uz(long p) { return (int) ((p >> 14) & 0x1FFFFFF) << 7 >> 7; }
    static int uy(long p) { return (int) (p & 0x3FFF) + InfiniteChunkWorld.MIN_Y; }

    public static void schedule(int x, int y, int z) { if (y > InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y) PENDING.add(pack(x, y, z)); }

    /** Called by InfiniteChunkWorld.setBlock: wake this cell and any water next to it. */
    public static void onBlockChanged(InfiniteChunkWorld w, int x, int y, int z) {
        if (!enabled) return;
        if (wet(w.getBlockIfLoaded(x, y, z))) schedule(x, y, z);
        if (wet(w.getBlockIfLoaded(x, y + 1, z))) schedule(x, y + 1, z);
        if (wet(w.getBlockIfLoaded(x, y - 1, z))) schedule(x, y - 1, z);
        for (int[] d : HORIZ) if (wet(w.getBlockIfLoaded(x + d[0], y, z + d[1]))) schedule(x + d[0], y, z + d[1]);
    }

    /** Water, or a waterlogged block (which always counts as a water source). */
    static boolean wet(int b) { return (b & 0xFF) == WATER || MarshintineWaterlogging.isWaterlogged(b & 0xFF); }

    /** Fluid level as seen by neighbours: waterlogged blocks are sources; -1 = no water here. */
    private static int levelAt(InfiniteChunkWorld w, int x, int y, int z, int block) {
        if (block == WATER) return w.getFluidLevel(x, y, z);
        return block >= 0 && MarshintineWaterlogging.isWaterlogged(block) ? SOURCE : -1;
    }

    /** After a saved chunk is loaded, wake every water cell that has an opening beside or below it. */
    public static void settleLoadedChunk(InfiniteChunkWorld w, InfiniteChunkWorld.Chunk c) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
            byte[] sec = c.sections[s];
            if (sec == null) continue;
            int y0 = InfiniteChunkWorld.sectionBaseY(s);
            for (int i = 0; i < 4096; i++) {
            if (!wet(sec[i])) continue;
            int y = y0 + (i >> 8), lx = (i >> 4) & 15, lz = i & 15;
            if (y <= InfiniteChunkWorld.MIN_Y) continue;
            int x = bx + lx, z = bz + lz;
            boolean open = canFlowInto(w, x, y - 1, z);
            for (int[] d : HORIZ) open |= canFlowInto(w, x + d[0], y, z + d[1]);
            if (open) schedule(x, y, z);
            }
        }
    }

    /** v0.1.176: chunks read back from disk since the last tick get their saved water woken, as a realm's did at open. */
    public static int wakeStreamed(InfiniteChunkWorld w) {
        MarshintineChunkStream st = w.stream;
        if (st == null) return 0;
        int n = 0;
        for (InfiniteChunkWorld.Chunk c; n < 64 && (c = st.justLoaded.poll()) != null; n++)
            if (w.chunks.get(InfiniteChunkWorld.key(c.cx, c.cz)) == c) settleLoadedChunk(w, c);
        return n;
    }

    public static void tick(InfiniteChunkWorld w, float dt) {
        if (!enabled || w == null) return;
        wakeStreamed(w);
        accumulator = Math.min(accumulator + dt, TICK_SECONDS * 4);
        while (accumulator >= TICK_SECONDS) {
            accumulator -= TICK_SECONDS;
            step(w);
        }
    }

    /** One fluid tick: processes the cells queued before this tick began (new wake-ups wait for the next). */
    static int tickNo = 0;

    public static void step(InfiniteChunkWorld w) {
        tickNo++;
        int n = Math.min(PENDING.size(), MAX_UPDATES_PER_TICK);
        long[] batch = new long[n];
        Iterator<Long> it = PENDING.iterator();
        for (int i = 0; i < n; i++) { batch[i] = it.next(); it.remove(); }
        for (long p : batch) update(w, ux(p), uy(p), uz(p));
        updatesLastTick = n;
    }

    /** -1 when the chunk is not loaded (treated as solid), otherwise the block id. */
    private static int blockAt(InfiniteChunkWorld w, int x, int y, int z) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return -1;
        if (!w.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)))) return -1;
        return w.getBlockIfLoaded(x, y, z) & 0xFF;
    }

    /** Air and small plants that water washes away. */
    static boolean replaceable(int b) {
        return b == 0 || b == 9 || b == 23 || b == 48 || b == 95 || b == 100 || b == 101 || b == 13 || (b >= 158 && b <= 161);
    }

    static boolean canFlowInto(InfiniteChunkWorld w, int x, int y, int z) { return y > InfiniteChunkWorld.MIN_Y && replaceable(blockAt(w, x, y, z)); }

    /** v0.1.60: is this cell lava (a water cell in the lava state)? Waterlogged blocks are always water. */
    static boolean lavaAt(InfiniteChunkWorld w, int x, int y, int z, int block) { return block == WATER && w.getMeta(x, y, z) == MarshintineLava.META; }

    /** Fluid level of the same kind of fluid (lava with lava, water with water); -1 otherwise. */
    private static int levelOfKind(InfiniteChunkWorld w, int x, int y, int z, int block, boolean lava) {
        int l = levelAt(w, x, y, z, block);
        if (l < 0) return -1;
        return lavaAt(w, x, y, z, block) == lava ? l : -1;
    }

    private static void put(InfiniteChunkWorld w, int x, int y, int z, int level, boolean lava) {
        if (lava) MarshintineLava.set(w, x, y, z, level); else w.setWater(x, y, z, level);
    }

    private static final int[][] ALL6 = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};

    private static void update(InfiniteChunkWorld w, int x, int y, int z) {
        int self = blockAt(w, x, y, z);
        boolean logged = self >= 0 && self != WATER && MarshintineWaterlogging.isWaterlogged(self);
        if (self != WATER && !logged) return;
        int level = logged ? SOURCE : w.getFluidLevel(x, y, z); // waterlogged blocks spread like sources and never dry
        boolean lava = !logged && lavaAt(w, x, y, z, self);
        // v0.1.60: lava and water never mix; where they touch, the lava sets into stone
        for (int[] d : ALL6) {
            int nb = blockAt(w, x + d[0], y + d[1], z + d[2]);
            if (nb < 0 || !wet(nb)) continue;
            boolean nLava = lavaAt(w, x + d[0], y + d[1], z + d[2], nb);
            if (nLava == lava) continue;
            if (lava) { MarshintineLava.quench(w, x, y, z, level == SOURCE); return; }
            schedule(x + d[0], y + d[1], z + d[2]);   // water wakes the lava it touches, which then sets
        }
        if (lava && tickNo % MarshintineLava.SLOW != 0) { PENDING.add(pack(x, y, z)); return; }   // lava is slow
        int maxFlow = lava ? MarshintineLava.MAX_FLOW : MAX_FLOW;

        if (level != SOURCE) {
            int desired;
            boolean dry = false;
            int aboveB = blockAt(w, x, y + 1, z);
            if (aboveB >= 0 && levelOfKind(w, x, y + 1, z, aboveB, lava) >= 0) {
                desired = FALLING;
            } else {
                int best = Integer.MAX_VALUE, sources = 0;
                for (int[] d : HORIZ) {
                    int nbB = blockAt(w, x + d[0], y, z + d[1]);
                    int nl = levelOfKind(w, x + d[0], y, z + d[1], nbB, lava);
                    if (nl < 0) continue;
                    if (nl == SOURCE) sources++;
                    int eff = (nl == FALLING) ? 0 : nl;
                    best = Math.min(best, eff + 1);
                }
                int below = blockAt(w, x, y - 1, z);
                boolean supported = !(below >= 0 && wet(below)) ? !replaceable(below) : levelOfKind(w, x, y - 1, z, below, lava) == SOURCE;
                if (sources >= 2 && supported) desired = SOURCE;   /* v0.1.206 lava too: a gap between two sources of the same fluid becomes a source */
                else { desired = best; dry = best > maxFlow; } // a computed 8 means "too weak", never "falling"
            }
            if (dry) { // no supply: dry up
                w.setBlock(x, y, z, AIR);
                return;
            }
            if (desired != level) { put(w, x, y, z, desired, lava); level = desired; }
        }

        // Fall first
        if (canFlowInto(w, x, y - 1, z)) {
            put(w, x, y - 1, z, FALLING, lava);
            return;
        }
        int below = blockAt(w, x, y - 1, z);
        if (below >= 0 && wet(below)) return; // resting on water: no sideways spread
        if (below == -1) return;    // unloaded underneath: wait

        int next = (level == FALLING) ? 1 : level + 1;
        if (next > maxFlow) return;

        // Prefer directions that reach a drop within 4 blocks (water runs toward holes and ledges)
        int[] cost = new int[4];
        int bestCost = Integer.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            int nx = x + HORIZ[i][0], nz = z + HORIZ[i][1];
            int nb = blockAt(w, nx, y, nz);
            boolean flowable = replaceable(nb) || (nb == WATER && lavaAt(w, nx, y, nz, nb) == lava && w.getFluidLevel(nx, y, nz) > next && w.getFluidLevel(nx, y, nz) != FALLING);
            if (!flowable) { cost[i] = Integer.MAX_VALUE; continue; }
            cost[i] = dropDistance(w, nx, y, nz, i, 1);
            bestCost = Math.min(bestCost, cost[i]);
        }
        for (int i = 0; i < 4; i++) {
            if (cost[i] == Integer.MAX_VALUE) continue;
            if (bestCost < 1000 && cost[i] != bestCost) continue;
            int nx = x + HORIZ[i][0], nz = z + HORIZ[i][1];
            int nb = blockAt(w, nx, y, nz);
            if (replaceable(nb)) put(w, nx, y, nz, next, lava);
            else if (nb == WATER && lavaAt(w, nx, y, nz, nb) == lava) {
                int nl = w.getFluidLevel(nx, y, nz);
                if (nl != SOURCE && nl != FALLING && nl > next) put(w, nx, y, nz, next, lava);
            }
        }
    }

    /** Steps to the nearest drop from (x,y,z) without going back the way we came; 1000 when none within 4. */
    private static int dropDistance(InfiniteChunkWorld w, int x, int y, int z, int fromDir, int depth) {
        if (canFlowInto(w, x, y - 1, z)) return depth;
        if (depth >= 4) return 1000;
        int best = 1000;
        for (int i = 0; i < 4; i++) {
            if ((i ^ 1) == fromDir) continue; // opposite direction
            int nx = x + HORIZ[i][0], nz = z + HORIZ[i][1];
            if (!replaceable(blockAt(w, nx, y, nz))) continue;
            best = Math.min(best, dropDistance(w, nx, y, nz, i, depth + 1));
        }
        return best;
    }
}
