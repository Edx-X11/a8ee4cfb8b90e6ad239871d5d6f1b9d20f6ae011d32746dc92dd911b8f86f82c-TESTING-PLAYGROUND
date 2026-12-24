package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.100 Domes in the Sky: rings of biospheres floating between the isles, each with a Sky Outpost lab at its heart.
 *
 * <p>About two grid cells in five (560 blocks a side) hold a ring of three to five glass domes, each a slice of the
 * Highlands (meadow, loch, pinewood, moor, snowcap, autumn wood or sands), the same domes as the Biospheres world.
 * Rope bridges join each dome to the next round the ring and to the Sky Outpost in the middle: a little research lab of
 * Sky Brick and glass with bookshelves, a workbench, a kiln, an anvil, a lantern-lit desk, a brass telescope on the roof
 * and a chest of the researchers' things. Only realms generated at version 155 or later get them.</p>
 */
public final class MarshintineSkyDomes {
    private MarshintineSkyDomes() {}

    public static final int VERSION = 155, CELL = 560;
    public static final String LOOT = "marshintine:sky_outpost";
    static final int HOST = MarshintineStates114.STONE_HOST;
    /** Half the outpost's width (it is 9 x 9) and its height to the roof. */
    static final int LAB = 4, LAB_H = 5;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** A ring of domes round its outpost: the outpost's floor, and the domes. */
    public record Ring(int x, int y, int z, List<MarshintineHollowSpheres.Sphere> domes) {
        /** The outpost seen as a dome, for the bridge builder: its floor is one above the "centre". */
        MarshintineHollowSpheres.Sphere hub() { return new MarshintineHollowSpheres.Sphere(x, y - 1, z, LAB + 2, MarshintineHollowSpheres.MEADOW); }
    }

    /** The ring of a grid cell, or null. */
    public static Ring ring(long seed, int cx, int cz) {
        long h = MarshintineSky.hash(seed ^ 0xD0E5L, cx, cz, 9);
        if (MarshintineSky.unit(h) >= 0.4) return null;
        int x = cx * CELL + 90 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 1)) * (CELL - 180));
        int z = cz * CELL + 90 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 2)) * (CELL - 180));
        int y = 260 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 3)) * 340);
        if (MarshintineShatteredTower.distance(seed, x, z) < MarshintineShatteredTower.CLEAR + 100) return null;   /* v0.1.106 the tower stands alone */
        if (MarshintineYemoraFortress.distance(seed, x, z) < MarshintineYemoraFortress.CLEAR + 100) return null;   /* v0.1.111 */
        int n = 3 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 4)) * 3);
        double turn = MarshintineSky.unit(MarshintineSky.mix(h + 5)) * Math.PI * 2;
        List<MarshintineHollowSpheres.Sphere> domes = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            long hk = MarshintineSky.mix(h + 10 + k);
            double a = turn + k * Math.PI * 2 / n + (MarshintineSky.unit(hk) - 0.5) * 0.4;
            int r = 9 + (int) (MarshintineSky.unit(MarshintineSky.mix(hk + 1)) * 6);
            double d = 22 + r + MarshintineSky.unit(MarshintineSky.mix(hk + 2)) * 8;
            int dy = (int) ((MarshintineSky.unit(MarshintineSky.mix(hk + 3)) - 0.5) * 10);
            int kind = (int) (MarshintineSky.unit(MarshintineSky.mix(hk + 4)) * 7);
            domes.add(new MarshintineHollowSpheres.Sphere(x + (int) Math.round(Math.cos(a) * d), y - 1 + dy, z + (int) Math.round(Math.sin(a) * d), r, kind));
        }
        return new Ring(x, y, z, domes);
    }

    private static final ConcurrentHashMap<Long, java.util.Optional<Ring>> CACHE = new ConcurrentHashMap<>();
    private static volatile long cacheSeed = Long.MIN_VALUE;
    static Ring cached(long seed, int cx, int cz) {
        if (seed != cacheSeed || CACHE.size() > 20000) { CACHE.clear(); cacheSeed = seed; }
        return CACHE.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> java.util.Optional.ofNullable(ring(seed, cx, cz))).orElse(null);
    }

    /** Every ring whose domes or bridges could touch the block area. */
    public static List<Ring> ringsNear(long seed, int x0, int z0, int x1, int z1) {
        List<Ring> out = new ArrayList<>();
        int reach = 80;
        for (int cx = Math.floorDiv(x0 - reach, CELL); cx <= Math.floorDiv(x1 + reach, CELL); cx++)
            for (int cz = Math.floorDiv(z0 - reach, CELL); cz <= Math.floorDiv(z1 + reach, CELL); cz++) {
                Ring r = cached(seed, cx, cz);
                if (r != null && r.x() + reach >= x0 && r.x() - reach <= x1 && r.z() + reach >= z0 && r.z() - reach <= z1) out.add(r);
            }
        return out;
    }

    /** Builds the domes, bridges and outposts that fall in this Sky chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Ring r : ringsNear(seed, x0, z0, x0 + 15, z0 + 15)) {
            for (MarshintineHollowSpheres.Sphere s : r.domes()) MarshintineHollowSpheres.write(c, seed, s, 5, true);
            int n = r.domes().size();
            for (int k = 0; k < n; k++) {
                MarshintineBiosphereWorld.bridge(c, seed, r.domes().get(k), r.domes().get((k + 1) % n));   // round the ring
                MarshintineBiosphereWorld.bridge(c, seed, r.hub(), r.domes().get(k));                       // and in to the outpost
            }
            for (int[] b : outpost(r)) {
                int lx = b[0] - x0, lz = b[2] - z0;
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || b[1] < InfiniteChunkWorld.MIN_Y || b[1] >= InfiniteChunkWorld.MAX_Y) continue;
                c.set(lx, b[1], lz, (byte) b[3]); c.setMeta(lx, b[1], lz, b[4]);
            }
            int[] ch = chestAt(r);
            if (ch[0] >= x0 && ch[0] <= x0 + 15 && ch[2] >= z0 && ch[2] <= z0 + 15) MarshintineLootEngine.registerLootChest(ch[0], ch[1], ch[2], LOOT);
        }
    }

    public static int[] chestAt(Ring r) { return new int[]{r.x() + 3, r.y() + 1, r.z() - 3}; }

    /** Every block of an outpost as {x, y, z, id, meta}, air included. */
    public static List<int[]> outpost(Ring r) {
        List<int[]> out = new ArrayList<>();
        int x = r.x(), y = r.y(), z = r.z();
        final int GLASS = MarshintineGameApp.CLEAR_GLASS, BRICK_META = MarshintineSky.S_SKY_BRICK;
        for (int dx = -LAB; dx <= LAB; dx++) for (int dz = -LAB; dz <= LAB; dz++) {
            boolean edge = Math.abs(dx) == LAB || Math.abs(dz) == LAB, corner = Math.abs(dx) == LAB && Math.abs(dz) == LAB;
            out.add(new int[]{x + dx, y, z + dz, HOST, BRICK_META});   // the floor
            out.add(new int[]{x + dx, y - 1, z + dz, HOST, MarshintineSky.S_CRACKED_SKY_BRICK});   // the underside
            for (int dy = 1; dy < LAB_H; dy++) {
                boolean door = edge && !corner && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && dy <= 2;   // a doorway on each side, for the bridges
                int[] b = corner ? new int[]{HOST, BRICK_META} : edge ? (door ? new int[]{0, 0} : new int[]{GLASS, 0}) : new int[]{0, 0};
                out.add(new int[]{x + dx, y + dy, z + dz, b[0], b[1]});
            }
            out.add(new int[]{x + dx, y + LAB_H, z + dz, HOST, edge ? BRICK_META : MarshintineSky.S_CHEVRON});   // the roof, a ring of brick round chevron tiles
        }
        // a doorway wherever a bridge meets the wall, whatever its angle
        for (MarshintineHollowSpheres.Sphere d : r.domes()) {
            double ux = d.x() - x, uz = d.z() - z, l = Math.max(Math.abs(ux), Math.abs(uz));
            int wx = (int) Math.round(ux / l * LAB), wz = (int) Math.round(uz / l * LAB);
            boolean alongX = Math.abs(wz) == LAB;   // the opening runs along whichever wall it is in
            for (int k = -1; k <= 1; k++) {
                int ox = alongX ? Math.max(-LAB + 1, Math.min(LAB - 1, wx + k)) : wx, oz = alongX ? wz : Math.max(-LAB + 1, Math.min(LAB - 1, wz + k));
                for (int dy = 1; dy <= 2; dy++) out.add(new int[]{x + ox, y + dy, z + oz, 0, 0});
            }
        }
        // inside: bookshelves along the back, a desk with a lantern, the work stations and the chest
        for (int dx = -3; dx <= -1; dx++) for (int dy = 1; dy <= 2; dy++) out.add(new int[]{x + dx, y + dy, z + 3, MarshintineGameApp.BOOKSHELF, 0});
        out.add(new int[]{x + 3, y + 1, z + 3, MarshintineGameApp.CRAFTING_TABLE, 0});
        out.add(new int[]{x + 2, y + 1, z + 3, MarshintineGameApp.ROSE_KILN, 0});
        out.add(new int[]{x - 3, y + 1, z - 3, HOST, MarshintineAnvil.S_ANVIL});
        out.add(new int[]{x - 3, y + 1, z - 1, MarshintineGameApp.TIMBER_SLAB, 0});   // the desk
        out.add(new int[]{x - 3, y + 2, z - 1, MarshintineGameApp.LANTERN, 0});
        int[] ch = chestAt(r);
        out.add(new int[]{ch[0], ch[1], ch[2], MarshintineGameApp.CHEST, 0});
        out.add(new int[]{x, y + LAB_H - 1, z, MarshintineGameApp.LANTERN, 0});   // a lamp hung from the roof
        // the telescope on the roof: a brass tube on a post, tilted at the stars
        out.add(new int[]{x + 2, y + LAB_H + 1, z + 2, MarshintineGameApp.IRON_ROD, 0});
        out.add(new int[]{x + 2, y + LAB_H + 2, z + 2, MarshintineGameApp.IRON_ROD, 0});
        out.add(new int[]{x + 2, y + LAB_H + 3, z + 1, GLASS, 0});
        out.add(new int[]{x + 2, y + LAB_H + 3, z + 2, HOST, MarshintineEonTemples.S_GOLD_BLOCK});
        return out;
    }
}
