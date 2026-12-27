package xyz.etworks.marshintine;

/** Shared block properties used by player and mob physics, falling blocks and placement. */
public final class MarshintineBlockProps {
    private MarshintineBlockProps() {}

    public static final int SAND = 57, GRAVEL = 98;

    /**
     * True when a block stops the player and mobs. Plants (flowers, saplings, heather, reeds, berry bushes,
     * barley, sea grass, kelp, coral fans), glow lichen, torches and other flat props can be walked through;
     * they keep their selection box, so they can still be targeted and broken. Waterlogged variants collide
     * like their dry block.
     */
    public static boolean hasCollision(int id) {
        return !MarshintineBlockData.passable(id);
    }

    /** Built-in collision table (the data file's {@code passable} flag overrides it per block). */
    static boolean defaultCollision(int id) {
        int b = MarshintineWaterlogging.dryOf(id & 0xFF);
        if (MarshintineNewBlocks.isNew(b)) return !MarshintineNewBlocks.passable(b);
        return switch (b) {
            case 0, 6,                    // air, water
                 9, 23, 95, 99, 100, 101, // wild rose, sapling, glow lichen, sugar reeds, heather, berry bush
                 158, 159, 160, 161,      // barley stages
                 165, 166, 167,           // coral fan, sea grass, kelp
                 13, 34, 35, 37, 36,      // torch, levers, rose dust, open door
                 21, 29, 31, 42, 48, 59, 70, 71, 73, 221, 222, 223, 224 -> false; // ladders, bed, quicksand, corundum, hollow log, open gate, signs
            default -> true;
        };
    }

    /** Plants and flat props that a falling block (or fluid) simply replaces. */
    public static boolean isReplaceableVegetation(int id) {
        return switch (id & 0xFF) {
            case 9, 23, 95, 99, 100, 101, 158, 159, 160, 161, 165, 166, 167 -> true;
            default -> MarshintineNewBlocks.replaceable(id);
        };
    }

    /**
     * Full 1x1x1 block a falling block can come to rest on. Partial blocks (slabs, stairs, fences, walls,
     * lanterns, chests, beds, torches ...) make it pop off as an item instead.
     */
    public static boolean isFullCube(int id) {
        int b = id & 0xFF;
        if (MarshintineWaterlogging.isVariant(b) || b == 179) return false;
        if (MarshintineNewBlocks.isNew(b)) return MarshintineNewBlocks.isCube(b);
        switch (b) {
            case 14, 22, 29, 31, 33, 36, 38, 45, 52, 53, 54, 59, 61, 62, 65, 66, 67, 68, 69, 70, 71, 72, 73, 82, 221, 222, 223, 224, 208, 209, 210, 211, 212, 213, 214 -> { return false; }
            default -> { }
        }
        return MarshintineMeshBuilder.isCutOccluder((byte) b) || b == 26 || b == 156 || b == 157 || b == 194;
    }

    /** Sand and gravel fall when nothing holds them up. */
    public static boolean isGravityBlock(int id) {
        return MarshintineBlockData.gravity(id);
    }

    /** A falling block can pass through (and land in) these cells. */
    public static boolean letsFallingBlockThrough(int id) {
        int b = id & 0xFF;
        return b == 0 || b == 6 || isReplaceableVegetation(b);
    }

    private static final float[] FULL_BOX = {0f, 0f, 0f, 1f, 1f, 1f};
    private static final float[] PLANT_BOX = {0.2f, 0f, 0.2f, 0.8f, 0.8f, 0.8f};
    private static final float[] BUSH_BOX = {0.1f, 0f, 0.1f, 0.9f, 0.85f, 0.9f};
    private static final float[] BED_BOX = {0f, 0f, 0f, 1f, 0.5625f, 1f};

    /**
     * Selection (targeting and outline) box of a block in cell-local coordinates {x0, y0, z0, x1, y1, z1}.
     * Flowers, saplings, heather, sea grass and crops get a compact 0.2..0.8 x 0..0.8 box, so a click beside a
     * plant reaches the block behind it (v0.1.4).
     */
    public static float[] selectionBox(int id) {
        if (MarshintineConnectShapes.isCake(id)) return MarshintineConnectShapes.cakeBox(id);
        if (MarshintineSigns.isWallSign(id)) return MarshintineSigns.board(id);
        return switch (id & 0xFF) {
            case 9, 23, 100, 158, 159, 160, 161, 165, 166 -> PLANT_BOX;
            case 101 -> BUSH_BOX;
            case 29, 31 -> BED_BOX;
            default -> FULL_BOX;
        };
    }

    /** v0.1.155: the selection box knowing the block's state (a natural slab is half a block). */
    public static float[] selectionBox(int id, int meta) {
        if (MarshintineNaturalSlabs.is(id, meta)) return MarshintineNaturalSlabs.BOX;
        return selectionBox(id);
    }

    /** v0.1.155: selectionContains knowing the block's state. */
    public static boolean selectionContains(int id, int meta, double fx, double fy, double fz) {
        if (MarshintineNaturalSlabs.is(id, meta)) return fy <= MarshintineNaturalSlabs.HEIGHT;
        return selectionContains(id, fx, fy, fz);
    }

    /** True when a point (fractions 0..1 inside the cell) lies in the block's selection box. */
    public static boolean selectionContains(int id, double fx, double fy, double fz) {
        float[] b = selectionBox(id);
        if (b == FULL_BOX) return true;
        return fx >= b[0] && fx <= b[3] && fy >= b[1] && fy <= b[4] && fz >= b[2] && fz <= b[5];
    }
}
