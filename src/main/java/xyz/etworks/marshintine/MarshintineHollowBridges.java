package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.41: rope bridges across the Hollow. Neighbouring isles are often joined by a sagging bridge of timber
 * planks with rope-and-post rails and lanterns at each end, so the archipelago can be crossed on foot as well as by
 * glider or airship. Two or three run out from the home island, so a newcomer through the Void Gate has a way on.
 *
 * <p>Each bridge is a straight line between two isle centres; it starts where the first isle's rim gives way to the
 * void and lands two blocks onto the far isle. Its deck is three blocks wide and dips in the middle (a gentle sag,
 * never more than one block's rise per step). Only realms made from {@link #GEN_VERSION} on get them; older realms
 * generate exactly as before.
 */
public final class MarshintineHollowBridges {
    private MarshintineHollowBridges() {}

    public static final int GEN_VERSION = 123;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    static final int CELL = MarshintineHollowBiomes.ISLE_CELL;
    /** Longest open span a bridge crosses, and the shortest worth building. */
    public static final int MAX_SPAN = 64, MIN_SPAN = 5, HOME_SPAN = 96, SPHERE_SPAN = 80;

    /** A bridge from (ax, az) towards (bx, bz): the void is crossed between s1 and s2 along the line (blocks from A's centre). */
    public record Bridge(double ax, double az, double ux, double uz, double s1, double s2, int ya, int yb, double sag, long hash) {
        /** Deck height at distance s along the line. */
        public int deckY(double s) {
            double t = Math.max(0, Math.min(1, (s - s1) / Math.max(1, s2 - s1)));
            return (int) Math.round(ya + (yb - ya) * t - sag * Math.sin(Math.PI * t));
        }
        public double length() { return s2 - s1; }
        /** The world column at distance s along the middle of the deck. */
        public int[] at(double s) { return new int[]{(int) Math.floor(ax + ux * s), (int) Math.floor(az + uz * s)}; }
    }

    // ---- planning -----------------------------------------------------------------------------------------------------------
    static final Map<String, List<Bridge>> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(256, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, List<Bridge>> e) { return size() > 512; }
    });

    /** The bridges that start in a cell (to its east and south neighbours, and to its own islet). */
    public static List<Bridge> ofCell(long seed, int gx, int gz) {
        return CACHE.computeIfAbsent(seed + ":" + gx + ":" + gz + ":" + MarshintineHollowSpheres.on(MarshintineTerrainGen.active) + MarshintineCapital.on(MarshintineTerrainGen.active), k -> plan(seed, gx, gz));
    }

    static List<Bridge> plan(long seed, int gx, int gz) {
        List<Bridge> out = new ArrayList<>();
        MarshintineHollowBiomes.Isle[] here = MarshintineHollowBiomes.islesOf(seed, gx, gz);
        MarshintineHollowBiomes.Isle a = here[0];
        if (a != null) {
            int n = 0;
            for (int[] d : new int[][]{{1, 0}, {0, 1}, {1, 1}}) {
                MarshintineHollowBiomes.Isle b = MarshintineHollowBiomes.islesOf(seed, gx + d[0], gz + d[1])[0];
                long h = MarshintineOldKeeps.hash(seed, gx * 3L + d[0], gz * 3L + d[1], 0xB71D6EL);
                int chance = d[0] + d[1] == 2 ? 25 : 55;   // fewer diagonal ones
                if (b != null && (h % 100) < chance) { Bridge br = make(seed, a.x(), a.z(), b.x(), b.z(), h); if (br != null) { out.add(br); n++; } }
            }
            MarshintineHollowBiomes.Isle s = here[1];
            long h = MarshintineOldKeeps.hash(seed, gx, gz, 0xB71D70L);
            if (s != null && (h % 100) < 40) { Bridge br = make(seed, a.x(), a.z(), s.x(), s.z(), h); if (br != null) out.add(br); }
        }
        MarshintineHollowSpheres.Sphere sp = MarshintineHollowSpheres.on(MarshintineTerrainGen.active) ? MarshintineHollowSpheres.of(seed, gx, gz) : null;
        if (sp != null) {   // v0.1.42: bridges into a biosphere from the isles round it
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                MarshintineHollowBiomes.Isle b = MarshintineHollowBiomes.islesOf(seed, gx + d[0], gz + d[1])[0];
                long h = MarshintineOldKeeps.hash(seed, gx * 5L + d[0], gz * 5L + d[1], 0xB71D72L);
                if (b != null && (h % 100) < 70) { Bridge br = make(seed, sp.x() + 0.5, sp.z() + 0.5, b.x(), b.z(), h, SPHERE_SPAN, 0.5); if (br != null) out.add(br); }
            }
        }
        return out;
    }

    /** Solid ground of a column: an isle's, or a biosphere's floor (v0.1.42). */
    static int[] land(long seed, int x, int z) {
        int[] col = MarshintineHollowBiomes.column(seed, x, z);
        if (col != null || !MarshintineHollowSpheres.on(MarshintineTerrainGen.active)) return col;
        return MarshintineHollowSpheres.floor(seed, x, z);
    }

    /** The bridges from the home island to the nearest isles (two or three of them). */
    public static List<Bridge> home(long seed) {
        return CACHE.computeIfAbsent(seed + ":home:" + MarshintineHollowSpheres.on(MarshintineTerrainGen.active) + MarshintineCapital.on(MarshintineTerrainGen.active), k -> {
            List<Bridge> cand = new ArrayList<>();
            for (int gx = -4; gx <= 3; gx++) for (int gz = -4; gz <= 3; gz++) {
                for (MarshintineHollowBiomes.Isle b : MarshintineHollowBiomes.islesOf(seed, gx, gz)) {   // isles and islets alike
                    if (b == null) continue;
                    Bridge br = make(seed, 0.5, 0.5, b.x(), b.z(), MarshintineOldKeeps.hash(seed, gx, gz, 0xB71D71L), HOME_SPAN, 0.5);
                    if (br != null) cand.add(br);
                }
            }
            cand.sort(Comparator.comparingDouble(Bridge::length));
            List<Bridge> out = new ArrayList<>();
            for (Bridge b : cand) {
                boolean apart = true;   // not two bridges leaving in nearly the same direction
                for (Bridge o : out) apart &= b.ux() * o.ux() + b.uz() * o.uz() < 0.8;
                if (apart) out.add(b);
                if (out.size() == 3) break;
            }
            return out;
        });
    }

    /** Plans a bridge from one isle centre to another, or null when the way is blocked, too long, too steep or near the cathedral. */
    static Bridge make(long seed, double ax, double az, double bx, double bz, long h) { return make(seed, ax, az, bx, bz, h, MAX_SPAN, 0.34); }
    static Bridge make(long seed, double ax, double az, double bx, double bz, long h, int maxSpan, double maxSlope) {
        double len = Math.hypot(bx - ax, bz - az);
        if (len < 8) return null;
        double ux = (bx - ax) / len, uz = (bz - az) / len;
        double s1 = -1, s2 = -1;
        boolean leftA = false;
        for (double s = 0; s <= len; s += 0.5) {
            int x = (int) Math.floor(ax + ux * s), z = (int) Math.floor(az + uz * s);
            int[] col = land(seed, x, z);
            if (!leftA) { if (col == null) { leftA = true; s1 = s; } continue; }
            if (col != null) { s2 = s - 0.5; break; }
        }
        if (s1 < 0 || s2 < s1) return null;
        // the land on the far side must be the far isle: past s2 there is no more void before B's centre
        for (double s = s2 + 1; s <= len; s += 1) if (land(seed, (int) Math.floor(ax + ux * s), (int) Math.floor(az + uz * s)) == null) return null;
        double span = s2 - s1;
        if (span < MIN_SPAN || span > maxSpan) return null;
        int[] ca = land(seed, (int) Math.floor(ax + ux * (s1 - 1)), (int) Math.floor(az + uz * (s1 - 1)));
        int[] cb = land(seed, (int) Math.floor(ax + ux * (s2 + 1)), (int) Math.floor(az + uz * (s2 + 1)));
        if (ca == null || cb == null) return null;
        int ya = ca[1] + 1, yb = cb[1] + 1;
        double sag = Math.min(4, span / 12.0);
        if (Math.abs(ya - yb) + sag * 2 > span * maxSlope) return null;   // gentle: a one-block step every three blocks at most
        for (double s = s1 - 3; s <= s2 + 3; s += 4)   // keep clear of the cathedral's rock
            if (MarshintineHollowCathedral.near(seed, ax + ux * s, az + uz * s, 6) || MarshintineCapital.near(seed, ax + ux * s, az + uz * s, 6)) return null;
        return new Bridge(ax, az, ux, uz, s1, s2, ya, yb, sag, h);
    }

    // ---- writing a chunk ----------------------------------------------------------------------------------------------------
    /** Writes the parts of every nearby bridge that fall inside this chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on(MarshintineTerrainGen.active)) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (Math.hypot(x0 + 8, z0 + 8) > MarshintineHollowBiomes.ISLE_REACH + 140) return;
        int gx = Math.floorDiv(x0, CELL), gz = Math.floorDiv(z0, CELL);
        List<Bridge> near = new ArrayList<>();
        for (int i = gx - 2; i <= gx + 1; i++) for (int j = gz - 2; j <= gz + 1; j++) near.addAll(ofCell(seed, i, j));
        if (Math.hypot(x0 + 8, z0 + 8) < 420) near.addAll(home(seed));
        for (Bridge b : near) write(c, seed, b);
    }

    static void write(InfiniteChunkWorld.Chunk c, long seed, Bridge b) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        double from = b.s1() - 2.5, to = b.s2() + 2.5;
        // quick reject: the chunk is not near the line segment
        double mx = x0 + 8 - b.ax(), mz = z0 + 8 - b.az();
        double ms = mx * b.ux() + mz * b.uz(), md = Math.abs(mx * b.uz() - mz * b.ux());
        if (md > 16 || ms < from - 16 || ms > to + 16) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            double px = x0 + lx + 0.5 - b.ax(), pz = z0 + lz + 0.5 - b.az();
            double s = px * b.ux() + pz * b.uz(), d = Math.abs(px * b.uz() - pz * b.ux());
            if (s < from || s > to || d > 1.95) continue;
            int y = b.deckY(s);
            int[] col = land(seed, x0 + lx, z0 + lz);
            boolean open = col == null || col[1] < y || col[0] > y + 3;
            if (!open) continue;
            int x = x0 + lx, z = z0 + lz;
            if (d <= 1.05) {   // the deck
                MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.PLANKS, 0);
                for (int k = 1; k <= 3; k++) MarshintineOldKeeps.local(c, x, y + k, z, MarshintineGameApp.AIR, 0);
                long g = MarshintineOldKeeps.hash(seed, x, z, b.hash());
                if (d > 0.7 && s > b.s1() + 1 && s < b.s2() - 1 && (g & 7) == 0) {   // ropes trailing under the deck
                    int len = 2 + (int) ((g >>> 3) % 5);
                    for (int k = 1; k <= len; k++) MarshintineOldKeeps.local(c, x, y - k, z, MarshintineHollowDepths.STONE_HOST, MarshintineHollowDepths.S_ROOTS);
                }
            } else {   // rope rails (one fence row each side)
                MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.PLANKS, 0);
                MarshintineOldKeeps.local(c, x, y + 1, z, MarshintineGameApp.TIMBER_FENCE, 0);
                boolean end = Math.abs(s - b.s1()) < 0.5 || Math.abs(s - b.s2()) < 0.5;
                if (end) {   // a taller post with a lantern at each end
                    MarshintineOldKeeps.local(c, x, y + 2, z, MarshintineGameApp.TIMBER_FENCE, 0);
                    MarshintineOldKeeps.local(c, x, y + 3, z, MarshintineGameApp.LANTERN, 0);
                } else MarshintineOldKeeps.local(c, x, y + 2, z, MarshintineGameApp.AIR, 0);
            }
        }
    }
}
