package xyz.etworks.marshintine;

public class MarshintineUndergroundDungeonGen {

    // Carves boss arenas deep underground (floor Y = -85..-31): never near the surface
    public static void carveSubterraneanBossArena(InfiniteChunkWorld.Chunk c, long worldSeed) { carveSubterraneanBossArena(c, worldSeed, InfiniteChunkWorld.MAX_Y); }

    /** maxTopY: the arena roof must stay at or below this height (keeps it under sea floors and valleys). */
    public static void carveSubterraneanBossArena(InfiniteChunkWorld.Chunk c, long worldSeed, int maxTopY) {
        if (c == null) return;
        int cx = c.cx, cz = c.cz;
        long h = worldSeed ^ (cx * 612837461923L) ^ (cz * 837461928374L) ^ 0x424F535343415645L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 31);

        // ~1 in 12 chunks spawns a deep subterranean boss chamber
        if ((Math.abs(h) % 12) != 0) return;

        int floorY = -85 + (int) (Math.abs(h >> 8) % 55);
        int ceilingY = floorY + 7;
        if (ceilingY > maxTopY) return;

        for (int lx = 1; lx <= 14; lx++) {
            for (int lz = 1; lz <= 14; lz++) {
                // Rounded octagonal boss chamber
                double dist = Math.hypot(lx - 7.5, lz - 7.5);
                if (dist > 6.6) continue;

                c.set(lx, floorY, lz, 66); // Slate Wall masonry floor
                for (int y = floorY + 1; y < ceilingY; y++) {
                    c.set(lx, y, lz, 0); // Hollow vaulted arena
                }
                c.set(lx, ceilingY, lz, 3); // Stone roof
            }
        }

        // 4 Corner Crystal Lamp pillars
        int[][] pillars = {{3, 3}, {12, 3}, {3, 12}, {12, 12}};
        for (int[] p : pillars) {
            for (int y = floorY + 1; y <= floorY + 4; y++) {
                c.set(p[0], y, p[1], (y == floorY + 4) ? (byte) 49 : (byte) 66);
            }
        }

        // Central Underground Boss Summoning Altar (Slate pedestal + Rose Crystal 7)
        c.set(7, floorY + 1, 7, 66);
        c.set(7, floorY + 2, 7, 7);

        // Flanking Vault Reward Chests
        c.set(5, floorY + 1, 7, 14);
        MarshintineLootEngine.registerLootChest(cx * 16 + 5, floorY + 1, cz * 16 + 7, "marshintine:geode_chamber_chest");
        c.set(9, floorY + 1, 7, 14);
        MarshintineLootEngine.registerLootChest(cx * 16 + 9, floorY + 1, cz * 16 + 7, "marshintine:ruined_shrine_chest");
    }
}