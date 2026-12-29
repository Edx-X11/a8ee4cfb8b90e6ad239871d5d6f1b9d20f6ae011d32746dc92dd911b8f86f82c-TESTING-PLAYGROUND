package xyz.etworks.marshintine;

/**
 * Grassy Braes (renamed in v0.1.192): the land's look switches. Grass that grows down over a block's side where the
 * grass carries on below it, snow that sits right, leaves that hide their inner faces, and (v0.1.192) bushy leaves: soft
 * crossed planes of leaf poking out past the edge of every outward leaf block, so trees look full instead of boxy.
 */
public final class MarshintineBraes {
    /** v0.1.192: bushy leaves (Options, Details, Leaves). */
    public static boolean bushyLeaves = true;
    public static boolean betterGrass = true, smoothLighting = true;
    public static boolean betterSnow = true;
    public static boolean emissiveTextures = true;
    public static boolean randomEntities = true;
    public static boolean smartLeaves = true, dynamicLights = true; public static float getHeldLightBoost(int heldId) { if (!dynamicLights) return 0f; return switch (heldId) { case 13, 49, 62, 72, 82 -> 0.42f; case 7, 39, 48 -> 0.24f; default -> 0f; }; }

    // Grassy Braes: true when a grass side face should be drawn green (the grass carries on down the slope)
    public static boolean isBetterGrassSide(InfiniteChunkWorld world, byte b, int x, int y, int z, int dir) {
        if (!betterGrass || world == null || b != 1 || dir < 2 || y <= 1) return false;
        int nx = x + (dir == 4 ? 1 : (dir == 5 ? -1 : 0));
        int nz = z + (dir == 2 ? 1 : (dir == 3 ? -1 : 0));
        return world.getBlock(nx, y - 1, nz) == 1;
    }

    // OptiFine BetterSnow: returns true when a grass/fence block borders snow so it gets a snowy frost tint
    public static boolean hasAdjacentSnow(InfiniteChunkWorld world, int x, int y, int z) {
        if (!betterSnow || world == null || y <= 1 || y >= 127) return false;
        return world.getBlock(x + 1, y, z) == 32 || world.getBlock(x - 1, y, z) == 32
            || world.getBlock(x, y, z + 1) == 32 || world.getBlock(x, y, z - 1) == 32;
    }

    // OptiFine EmissiveTextures: keeps glowing crystals, magma & deep ores radiant in dark caverns
    public static float getEmissiveLight(byte b, float currentLit) {
        if (!emissiveTextures) return currentLit;
        return switch (b) {
            case 7, 13, 39, 48, 49, 58, 62, 72, 82, 95 -> 0.92f;
            case 83, 84 -> Math.max(0.78f, currentLit);
            default -> currentLit;
        };
    }

    // OptiFine RandomEntities: deterministic coat tint multiplier [r, g, b] for Highland Baas & Coos
    public static float[] getEntityCoatTint(int entitySeed, boolean isCoo) {
        if (!randomEntities) return new float[]{1f, 1f, 1f};
        int variant = Math.floorMod(entitySeed, 4);
        if (isCoo) {
            return switch (variant) {
                case 1 -> new float[]{0.82f, 0.72f, 0.62f}; // Dun Highland Coo
                case 2 -> new float[]{0.45f, 0.38f, 0.35f}; // Dark Brindle Coo
                case 3 -> new float[]{1.08f, 0.92f, 0.78f}; // Golden Ginger Coo
                default -> new float[]{1.0f, 1.0f, 1.0f};   // Classic Auburn
            };
        }
        return switch (variant) {
            case 1 -> new float[]{0.86f, 0.84f, 0.88f}; // Silver Heather Fleece
            case 2 -> new float[]{0.96f, 0.90f, 0.84f}; // Warm Cream Fleece
            case 3 -> new float[]{0.76f, 0.72f, 0.76f}; // Slate-Grey Highland Baa
            default -> new float[]{1.0f, 1.0f, 1.0f};   // Pure Ivory Wool
        };
    }
}