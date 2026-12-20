package xyz.etworks.marshintine;

public class MarshintineBeeFramesAndAlveary {

    public static class FrameSpec {
        public final String id;
        public final String name;
        public final float productionMult;
        public final float mutationMult;
        public final float territoryMult;

        public FrameSpec(String id, String name, float prod, float mut, float terr) {
            this.id = id;
            this.name = name;
            this.productionMult = prod;
            this.mutationMult = mut;
            this.territoryMult = terr;
        }
    }

    public static final FrameSpec[] FRAMES = {
        new FrameSpec("NONE",        "No Frame Installed",          1.0f, 1.0f, 1.0f),
        new FrameSpec("UNTREATED",   "Untreated Timber Frame",      1.3f, 1.0f, 1.0f),
        new FrameSpec("IMPREGNATED", "Impregnated Wax Frame",       1.6f, 1.15f,1.2f),
        new FrameSpec("PROVEN",      "Proven Rose-Gold Frame",      2.0f, 1.35f,1.4f),
        new FrameSpec("SOOTHING",    "Soothing Heather Frame",      1.4f, 1.85f,1.2f),
        new FrameSpec("NOVA",        "Nova Amethyst Frame",         2.4f, 2.50f,1.6f)
    };

    public static FrameSpec getFrame(int index) {
        if (index < 0 || index >= FRAMES.length) return FRAMES[0];
        return FRAMES[index];
    }

    // Detects Multi-Block Alveary / Mellarium casing blocks around an Apiary (Planks 10, Crystal Lamps 49, Highland Lanterns 82)
    public static float computeAlvearyBonus(InfiniteChunkWorld world, int hx, int hy, int hz) {
        if (world == null) return 1.0f;
        int casingCount = 0;
        boolean hasCrystalAccelerator = false;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    byte b = world.getBlock(hx + dx, hy + dy, hz + dz);
                    if (b == 10 || b == 65 || b == 66) casingCount++;
                    if (b == 49 || b == 82 || b == 7) hasCrystalAccelerator = true;
                }
            }
        }
        // Full 3x3x3 Alveary housing gives up to +125% speed + Crystal Lamp thermal boost
        float bonus = 1.0f + Math.min(1.25f, casingCount * 0.06f);
        if (hasCrystalAccelerator) bonus += 0.35f;
        return bonus;
    }
}