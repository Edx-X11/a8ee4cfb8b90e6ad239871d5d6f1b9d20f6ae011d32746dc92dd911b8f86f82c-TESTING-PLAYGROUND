package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.43: Ore Orbs. Small glass-cased spheres hang in the Hollow's open void, each packed with ore round a
 * glowing gloamite heart, the ore showing through a cracked casing and lit by seams of gloamite: cobalt, amethyst, rose crystal or (rarely) voidsilver. Nothing leads to them; reaching one
 * takes a glider, a bridge of your own blocks or a brave jump, and mining one out over the void is its own risk.
 *
 * <p>Our own design, after the "ore orb" idea of the developer's own Minecraft mod (none of its code or art is used).
 * An orb never touches an isle, a biosphere, a bridge, the home island or the cathedral. Realms from
 * {@link #GEN_VERSION} on.
 */
public final class MarshintineOreOrbs {
    private MarshintineOreOrbs() {}

    public static final int GEN_VERSION = 125;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    static final int CELL = MarshintineHollowBiomes.ISLE_CELL;
    public static final int COBALT = 0, AMETHYST = 1, ROSE = 2, VOIDSILVER = 3;
    public static final String[] KINDS = {"cobalt", "amethyst", "rose crystal", "voidsilver"};

    public record Orb(int x, int y, int z, int r, int kind) {}

    static final Map<String, List<Orb>> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(256, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, List<Orb>> e) { return size() > 512; }
    });

    /** The orbs of an isle cell (none, one or two). */
    public static List<Orb> of(long seed, int gx, int gz) {
        return CACHE.computeIfAbsent(seed + ":" + gx + ":" + gz + ":" + MarshintineCapital.on(MarshintineTerrainGen.active), k -> plan(seed, gx, gz));   // v0.1.48: the capital keeps orbs away
    }

    static List<Orb> plan(long seed, int gx, int gz) {
        List<Orb> out = new ArrayList<>();
        int cx = gx * CELL + CELL / 2, cz = gz * CELL + CELL / 2;
        if (Math.hypot(cx, cz) > MarshintineHollowBiomes.ISLE_REACH + 40) return out;
        for (int i = 0; i < 3; i++) {
            long h = MarshintineOldKeeps.hash(seed, gx * 7L + i, gz, 0x0BB0L);
            if (Math.floorMod(h, 100) >= 30) continue;   // floorMod: the hash can be negative
            int r = 3 + (int) ((h >>> 8) % 3);
            int m = r + 2;
            int x = gx * CELL + m + (int) ((h >>> 12) % (CELL - 2 * m)), z = gz * CELL + m + (int) ((h >>> 24) % (CELL - 2 * m));
            int y = 28 + (int) ((h >>> 36) % 100);
            int roll = (int) ((h >>> 48) % 100);
            int kind = roll < 40 ? COBALT : roll < 70 ? AMETHYST : roll < 90 ? ROSE : VOIDSILVER;
            Orb o = new Orb(x, y, z, r, kind);
            if (clear(seed, o, out)) out.add(o);
        }
        return out;
    }

    /** Nothing else within reach of the orb. */
    static boolean clear(long seed, Orb o, List<Orb> others) {
        if (Math.hypot(o.x(), o.z()) < MarshintineOldKeeps.ISLAND_R + 30) return false;
        if (MarshintineHollowCathedral.near(seed, o.x(), o.z(), o.r() + 16) || MarshintineCapital.near(seed, o.x(), o.z(), o.r() + 16)) return false;
        for (Orb p : others) if (Math.hypot(p.x() - o.x(), p.z() - o.z()) < p.r() + o.r() + 10) return false;
        int pad = o.r() + 4;
        for (int dx = -pad; dx <= pad; dx += 2) for (int dz = -pad; dz <= pad; dz += 2) {
            int[] col = MarshintineHollowBiomes.column(seed, o.x() + dx, o.z() + dz);
            if (col != null && col[1] + 12 > o.y() - o.r() && col[0] - 6 < o.y() + o.r()) return false;
        }
        int gx = Math.floorDiv(o.x(), CELL), gz = Math.floorDiv(o.z(), CELL);
        if (MarshintineHollowSpheres.on(MarshintineTerrainGen.active)) {
            MarshintineHollowSpheres.Sphere s = MarshintineHollowSpheres.of(seed, gx, gz);
            if (s != null && Math.sqrt(Math.pow(s.x() - o.x(), 2) + Math.pow(s.z() - o.z(), 2) + Math.pow(s.y() - o.y(), 2)) < s.r() + o.r() + 8) return false;
        }
        List<MarshintineHollowBridges.Bridge> bridges = new ArrayList<>(MarshintineHollowBridges.home(seed));
        for (int i = gx - 2; i <= gx + 1; i++) for (int j = gz - 2; j <= gz + 1; j++) bridges.addAll(MarshintineHollowBridges.ofCell(seed, i, j));
        for (MarshintineHollowBridges.Bridge b : bridges) {
            double px = o.x() + 0.5 - b.ax(), pz = o.z() + 0.5 - b.az();
            double s = px * b.ux() + pz * b.uz(), d = Math.abs(px * b.uz() - pz * b.ux());
            if (s > b.s1() - 4 && s < b.s2() + 4 && d < o.r() + 6 && Math.abs(b.deckY(s) - o.y()) < o.r() + 8) return false;
        }
        return true;
    }

    // ---- writing a chunk ----------------------------------------------------------------------------------------------------
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on(MarshintineTerrainGen.active)) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Orb o : of(seed, Math.floorDiv(x0, CELL), Math.floorDiv(z0, CELL))) {
            if (x0 + 15 < o.x() - o.r() || x0 > o.x() + o.r() || z0 + 15 < o.z() - o.r() || z0 > o.z() + o.r()) continue;
            for (int x = o.x() - o.r(); x <= o.x() + o.r(); x++) for (int z = o.z() - o.r(); z <= o.z() + o.r(); z++) for (int y = o.y() - o.r(); y <= o.y() + o.r(); y++) {
                double d = Math.sqrt(Math.pow(x - o.x(), 2) + Math.pow(y - o.y(), 2) + Math.pow(z - o.z(), 2));
                if (d > o.r() + 0.4) continue;
                long h = MarshintineOldKeeps.hash(seed, x, (long) y * 4096 + z, 0x0BB1L);
                if (d > o.r() - 0.6) {   // a cracked glass casing: the ore shows through the gaps
                    if (Math.floorMod(h >>> 7, 100) < 58) MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.CLEAR_GLASS, 0);
                    else ore(c, x, y, z, o.kind());
                    continue;
                }
                if (Math.floorMod(h >>> 13, 100) < 9) { MarshintineOldKeeps.local(c, x, y, z, MarshintineHollowRuins.STONE_HOST, MarshintineHollowRuins.S_GLOAMITE); continue; }   // glowing seams
                if (d < 0.5) { MarshintineOldKeeps.local(c, x, y, z, MarshintineHollowRuins.STONE_HOST, MarshintineHollowRuins.S_GLOAMITE); continue; }   // the glowing heart
                if (Math.floorMod(h, 100) < 62) ore(c, x, y, z, o.kind());
                else MarshintineOldKeeps.local(c, x, y, z, MarshintineOldKeeps.STONE_HOST, MarshintineOldKeeps.S_HOLLOWSTONE);
            }
        }
    }

    static void ore(InfiniteChunkWorld.Chunk c, int x, int y, int z, int kind) {
        switch (kind) {
            case COBALT -> MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.COBALT_ORE, 0);
            case AMETHYST -> MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.AMETHYST_ORE, 0);
            case ROSE -> MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.ROSE_CRYSTAL, 0);
            default -> MarshintineOldKeeps.local(c, x, y, z, MarshintineHollowRuins.STONE_HOST, MarshintineHollowRuins.S_VOIDSILVER);
        }
    }
}
