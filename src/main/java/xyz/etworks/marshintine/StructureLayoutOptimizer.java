package xyz.etworks.marshintine;

import java.util.*;

public final class StructureLayoutOptimizer {
    private static final Set<Long> CLAIMED_SECTORS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void clear() { CLAIMED_SECTORS.clear(); }

    // Fast 4x4 chunk sector bounding check (prevents large multi-room structures from colliding)
    public static boolean tryClaimStructureSector(int cx, int cz) {
        int sx = Math.floorDiv(cx, 4), sz = Math.floorDiv(cz, 4);
        long key = (((long) sx) << 32) ^ (sz & 0xFFFFFFFFL);
        return CLAIMED_SECTORS.add(key);
    }

    // Biome-specific mineshaft support & arch material palette
    public static byte[] getBiomeShaftPalette(long seed, int wx, int wz, int worldType) {
        if (worldType == 2) return new byte[]{45, 32, 82}; // Permafrost Ice & Snow shaft
        BiomeProvider.Biome bio = BiomeProvider.getBiomeAt(seed, wx, wz);
        return switch (bio) {
            case ROSEWOOD_FOREST -> new byte[]{97, 65, 82}; // Cherry Blossom & Timber shaft
            case SNOWY_CRAGS -> new byte[]{66, 32, 82};     // Slate & Snow shaft
            case AUTUMN_WOODS -> new byte[]{10, 65, 72};    // Timber & Campfire shaft
            default -> new byte[]{10, 65, 82};              // Classic Highland Timber shaft
        };
    }
}