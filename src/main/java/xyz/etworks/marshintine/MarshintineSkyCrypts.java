package xyz.etworks.marshintine;

import java.util.List;

/**
 * v0.1.105 the Sky Crypts: tombs of the Eonfolk, buried deep in the isles.
 *
 * <p>Many large isles (radius 14 or more, wherever the rock is thick enough to hold a room) and two Crokelins in five hide a crypt
 * six to twelve blocks under its grass. Nothing leads down to it. The only sign is a <b>grave-light</b> on the surface
 * above, a lit chevron stone set in the turf, and you have to dig.</p>
 * <ul>
 *   <li>A vaulted room of Sky Brick, 9 by 7 (13 by 9 in a Crokelin) and five blocks high, its floor chequered with
 *       chevron stone, with pillars at the corners and Sunshard lamps set in the walls.</li>
 *   <li>Stone sarcophagi down the middle, capped with chevron lids.</li>
 *   <li>Two chests (three in a Crokelin) rolling {@link #LOOT}: Sky metals and gems, grave goods, and often a book
 *       written for that crypt alone in the voice of the people buried there (the new "crypt" lore family).</li>
 * </ul>
 * Not on the home isle, nor on a struck isle (the crater has broken it open). Only realms generated at version 160 or
 * later have them.
 */
public final class MarshintineSkyCrypts {
    private MarshintineSkyCrypts() {}

    public static final int VERSION = 160;
    static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14;
    public static final String LOOT = "marshintine:sky_crypt";
    public static final int HEIGHT = 5;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** A crypt: its room's inner corner (x0, z0), inner size, floor level, the grave-light's place, and its isle. */
    public record Crypt(int x0, int z0, int w, int d, int floor, int markX, int markY, int markZ, MarshintineSky.Isle isle) {
        public int x1() { return x0 + w - 1; }
        public int z1() { return z0 + d - 1; }
        public int ceiling() { return floor + HEIGHT + 1; }
        public int chests() { return w >= 13 ? 3 : 2; }
    }

    /** The crypt in an isle, or null. */
    public static Crypt crypt(MarshintineSky.Isle i) {
        if (!on() || i == null || i.r() < 14 || (i.x() == 0 && i.z() == 0)) return null;
        long h = MarshintineSky.hash(i.salt(), 71, 3, 19);
        if (MarshintineSky.unit(h) >= (i.crokelin() ? 0.40 : 0.45)) return null;
        if (MarshintineStarfall.strike(i) != null) return null;
        boolean big = i.crokelin();
        int w = big ? 13 : 9, d = big ? 9 : 7;
        double a = MarshintineSky.unit(MarshintineSky.mix(h + 1)) * Math.PI * 2, off = MarshintineSky.unit(MarshintineSky.mix(h + 2)) * i.r() * 0.3;
        int cx = i.x() + (int) Math.round(Math.cos(a) * off), cz = i.z() + (int) Math.round(Math.sin(a) * off);
        int x0 = cx - w / 2, z0 = cz - d / 2;
        // the rock must hold it: every column of the room (and its walls) must reach well above and below
        int minTop = Integer.MAX_VALUE, maxBottom = Integer.MIN_VALUE;
        for (int x = x0 - 1; x <= x0 + w; x += 2) for (int z = z0 - 1; z <= z0 + d; z += 2) {
            int[] c = MarshintineSky.column(i, x, z);
            if (c == null) return null;
            minTop = Math.min(minTop, c[1]); maxBottom = Math.max(maxBottom, c[0]);
        }
        int depth = 6 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 3)) * 7);   // six to twelve blocks of rock overhead
        int ceiling = minTop - depth, floor = ceiling - HEIGHT - 1;
        if (floor - 2 < maxBottom) return null;
        int[] mc = MarshintineSky.column(i, cx, cz);
        return new Crypt(x0, z0, w, d, floor, cx, mc[1], cz, i);
    }

    /** Where chest k stands: against the long walls, between the sarcophagi. */
    public static int[] chest(Crypt c, int k) {
        int y = c.floor() + 1;
        return switch (k) {
            case 0 -> new int[]{c.x0(), y, c.z0() + c.d() / 2};
            case 1 -> new int[]{c.x1(), y, c.z0() + c.d() / 2};
            default -> new int[]{c.x0() + c.w() / 2, y, c.z1()};
        };
    }

    /** True where a sarcophagus lies (a 1 by 2 run down the room's middle row, every third block). */
    static boolean sarcophagus(Crypt c, int x, int z) {
        int midZ = c.z0() + c.d() / 2;
        if (z != midZ && z != midZ - 1) return false;
        int lx = x - c.x0();
        return lx >= 2 && lx <= c.w() - 3 && lx % 3 == 2;
    }

    /** The top solid block over a crypt (anything stacked on the isle's grass, such as a fallen star, counts). */
    static int surface(InfiniteChunkWorld.Chunk ch, int lx, int lz, int top) {
        for (int y = Math.min(InfiniteChunkWorld.MAX_Y - 2, top + 24); y > top - 4; y--) {
            int id = ch.get(lx, y, lz) & 0xFF;
            if (id != 0 && id != MarshintineSky.LEAVES && id != MarshintineSky.LOG && !(id == HOST && (ch.meta(lx, y, lz) == MarshintineSky.S_SKYROOT_LEAVES || ch.meta(lx, y, lz) == MarshintineSky.S_SKYROOT_LOG))) return y;
        }
        return top;
    }

    /** Builds the crypts of these isles that fall in this chunk. */
    public static void apply(InfiniteChunkWorld.Chunk ch, long seed, List<MarshintineSky.Isle> isles) {
        if (!on()) return;
        int cx0 = ch.cx * 16, cz0 = ch.cz * 16;
        for (MarshintineSky.Isle i : isles) {
            Crypt c = crypt(i);
            if (c == null || c.x1() + 1 < cx0 || c.x0() - 1 > cx0 + 15 || c.z1() + 1 < cz0 || c.z0() - 1 > cz0 + 15) continue;
            for (int x = Math.max(cx0, c.x0() - 1); x <= Math.min(cx0 + 15, c.x1() + 1); x++)
                for (int z = Math.max(cz0, c.z0() - 1); z <= Math.min(cz0 + 15, c.z1() + 1); z++) {
                    int lx = x - cx0, lz = z - cz0;
                    boolean wall = x < c.x0() || x > c.x1() || z < c.z0() || z > c.z1();
                    boolean corner = (x == c.x0() || x == c.x1()) && (z == c.z0() || z == c.z1());
                    for (int y = c.floor(); y <= c.ceiling(); y++) {
                        int meta;
                        if (y == c.floor()) meta = ((x + z) & 1) == 0 ? MarshintineSky.S_CHEVRON : MarshintineSky.S_SKY_BRICK;   // chequered floor
                        else if (y == c.ceiling()) meta = MarshintineSky.S_SKY_BRICK;
                        else if (wall) {
                            boolean mid = (x == c.x0() - 1 || x == c.x1() + 1) ? z == c.z0() + c.d() / 2 : x == c.x0() + c.w() / 2 || x == c.x0() + 2 || x == c.x1() - 2;
                            meta = y == c.floor() + 3 && mid ? MarshintineSky.S_SUNSHARD_ORE
                                    : MarshintineSky.unit(MarshintineSky.hash(seed, x, y, z)) < 0.3 ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineSky.S_SKY_BRICK;
                        } else if (corner) meta = MarshintineSky.S_CHEVRON;   // pillars
                        else if (y == c.ceiling() - 1 && (x == c.x0() + 1 || x == c.x1() - 1 || z == c.z0() + 1 || z == c.z1() - 1) && ((x + z) % 4 == 0)) meta = MarshintineSky.S_CRACKED_SKY_BRICK;   // ribs of the vault
                        else if (sarcophagus(c, x, z) && y == c.floor() + 1) meta = MarshintineSky.S_SKY_BRICK;
                        else if (sarcophagus(c, x, z) && y == c.floor() + 2) meta = MarshintineSky.S_CHEVRON;   // its lid
                        else { ch.set(lx, y, lz, (byte) 0); ch.setMeta(lx, y, lz, 0); continue; }
                        ch.set(lx, y, lz, (byte) HOST); ch.setMeta(lx, y, lz, meta);
                    }
                }
            for (int k = 0; k < c.chests(); k++) {
                int[] p = chest(c, k);
                if (p[0] < cx0 || p[0] > cx0 + 15 || p[2] < cz0 || p[2] > cz0 + 15) continue;
                ch.set(p[0] - cx0, p[1], p[2] - cz0, (byte) CHEST); ch.setMeta(p[0] - cx0, p[1], p[2] - cz0, 0);
                MarshintineLootEngine.registerLootChest(p[0], p[1], p[2], LOOT);
            }
            if (c.markX() >= cx0 && c.markX() <= cx0 + 15 && c.markZ() >= cz0 && c.markZ() <= cz0 + 15) {   // the grave-light, set in whatever lies on top
                int mx = c.markX() - cx0, mz = c.markZ() - cz0, my = surface(ch, mx, mz, c.markY());
                ch.set(mx, my, mz, (byte) HOST); ch.setMeta(mx, my, mz, MarshintineSky.S_CHEVRON_LIT);
            }
        }
    }
}
