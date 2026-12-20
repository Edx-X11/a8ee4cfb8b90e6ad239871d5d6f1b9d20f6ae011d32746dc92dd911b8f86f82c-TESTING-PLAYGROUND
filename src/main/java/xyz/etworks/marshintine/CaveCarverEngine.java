package xyz.etworks.marshintine;

import java.util.Random;

public final class CaveCarverEngine {
    public static boolean isCarvedCave(long seed, int wx, int wy, int wz, int surfY, int worldType) {
        if (wy <= 4 || wy >= surfY - 3) return false;
        double s = (seed & 0xFFFFL) * 0.013;
        double n1 = Math.sin(wx * 0.055 + s) * Math.cos(wz * 0.055 - s) + Math.sin(wy * 0.085 + wx * 0.025);
        double n2 = Math.cos(wx * 0.048 - wy * 0.075 + s) + Math.sin(wz * 0.052 + wy * 0.065);
        double tube = n1 * n1 + n2 * n2;
        double threshold = (worldType == 4) ? 0.14 : 0.085;
        if (tube < threshold) return true;

        if (wy >= 10 && wy <= 34) {
            double chamber = Math.sin(wx * 0.028 + s) + Math.cos(wz * 0.028 - s) + Math.sin(wy * 0.09);
            if (chamber > ((worldType == 4) ? 1.85 : 2.15)) return true;
        }
        return false;
    }

    public static void carveMineshafts(InfiniteChunkWorld.Chunk c, int cx, int cz, long seed, Random rng) { carveMineshafts(c, cx, cz, seed, rng, InfiniteChunkWorld.MAX_Y); }

    /** maxTopY: the chamber roof must stay at or below this height. */
    public static void carveMineshafts(InfiniteChunkWorld.Chunk c, int cx, int cz, long seed, Random rng, int maxTopY) {
        if (Math.floorMod((cx * 48271) ^ (cz * 16807) ^ (int) seed, 18) != 0) return;
        if (!StructureLayoutOptimizer.tryClaimStructureSector(cx, cz)) return;
        byte[] pal = StructureLayoutOptimizer.getBiomeShaftPalette(seed, cx * 16 + 8, cz * 16 + 8, RbiScriptDatapackEngine.selectedWorldType);
        int baseY = -60 + Math.floorMod((cx + cz) * 7, 40);
        if (baseY + 4 > maxTopY) return;
        // Carve a 7x4x7 vaulted big mineshaft chamber + connecting galleries
        for (int lx = 4; lx <= 12; lx++) for (int lz = 4; lz <= 12; lz++) {
            for (int dy = 0; dy < 4; dy++) c.set(lx, baseY + dy, lz, 0);
            c.set(lx, baseY - 1, lz, pal[0]);
        }
        int[][] corners = {{4, 4}, {12, 4}, {4, 12}, {12, 12}};
        for (int[] cr : corners) {
            for (int dy = 0; dy < 4; dy++) c.set(cr[0], baseY + dy, cr[1], pal[1]);
        }
        c.set(8, baseY + 3, 8, pal[2]); // Ceiling Lantern / Light
        c.set(8, baseY, 8, 14);         // Big Room Treasure Chest
        MarshintineLootEngine.registerLootChest(cx * 16 + 8, baseY, cz * 16 + 8, "marshintine:ruined_shrine_chest");
        c.set(6, baseY, 8, 7);          // Rose Crystal Cluster reward
    }
    // Decorate carved cavern ceilings & floors with stalactites, glowing crystal spires & spring water pools
    public static void decorateCaverns(InfiniteChunkWorld.Chunk c, int cx, int cz, Random rng) {
        for (int lx = 1; lx < 15; lx++) {
            for (int lz = 1; lz < 15; lz++) {
                for (int y = -90; y < 30; y++) {
                    if (c.get(lx, y, lz) != 0) continue;
                    // Ceiling stalactite or glowing lichen
                    if (c.get(lx, y + 1, lz) == 3) {
                        int roll = rng.nextInt(32);
                        if (roll == 0 && c.get(lx, y - 1, lz) == 0) {
                            c.set(lx, y, lz, 3); // Stone stalactite
                            if (y > -88 && c.get(lx, y - 2, lz) == 0) c.set(lx, y - 1, lz, 3);
                        } else if (roll == 1) {
                            c.set(lx, y, lz, 95); // Glowing Cave Lichen on ceiling
                        }
                    }
                    // Floor crystal spire or subterranean spring pool
                    if (c.get(lx, y - 1, lz) == 3 || c.get(lx, y - 1, lz) == 94) {
                        int fRoll = rng.nextInt(40);
                        if (fRoll == 0) {
                            c.set(lx, y, lz, 7); // Glowing Rose Crystal spire
                        } else if (fRoll == 1 && y < -20) {
                            c.set(lx, y - 1, lz, 6); // Subterranean Loch Spring Pool
                        }
                    }
                }
            }
        }
    }
}