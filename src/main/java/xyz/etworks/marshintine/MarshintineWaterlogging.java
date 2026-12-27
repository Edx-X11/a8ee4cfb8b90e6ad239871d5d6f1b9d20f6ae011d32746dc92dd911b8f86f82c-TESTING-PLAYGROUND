package xyz.etworks.marshintine;

/**
 * Waterlogged blocks as dedicated block ids (173+), so a chunk still stores one byte per block.
 *
 * A waterlogged block is its dry block's shape standing in a water source: the mesher draws the dry
 * geometry in the opaque pass and the water around it in the water pass, fluids treat it as a source,
 * and breaking it leaves a water source behind and drops the dry item.
 *
 * Sea plants (coral fan, sea grass, kelp) have always lived in water and count as waterlogged too,
 * but they have no dry form.
 */
public final class MarshintineWaterlogging {
    private MarshintineWaterlogging() {}

    // Dry blocks that can hold water
    public static final int TIMBER_SLAB = 65, SLATE_WALL = 66, TIMBER_FENCE = 67, FENCE_GATE = 68, VERTICAL_SLAB = 52,
            TIMBER_STAIRS = 53, LANTERN = 82, COBBLESTONE_SLAB = 179;

    // Waterlogged variants (append-only ids, see IDS.md)
    public static final int WL_TIMBER_SLAB = 173, WL_TIMBER_FENCE = 174, WL_LANTERN = 175, WL_TIMBER_STAIRS = 176,
            WL_VERTICAL_SLAB = 177, WL_FENCE_GATE = 178, WL_COBBLESTONE_SLAB = 180, WL_SLATE_WALL = 181;

    private static final int[] DRY = new int[256];   // waterlogged id -> dry id (0 = not a waterlogged variant)
    private static final int[] WET = new int[256];   // dry id -> waterlogged id (0 = cannot hold water)
    private static final boolean[] IN_WATER = new boolean[256];

    static {
        pair(TIMBER_SLAB, WL_TIMBER_SLAB);
        pair(TIMBER_FENCE, WL_TIMBER_FENCE);
        pair(LANTERN, WL_LANTERN);
        pair(TIMBER_STAIRS, WL_TIMBER_STAIRS);
        pair(VERTICAL_SLAB, WL_VERTICAL_SLAB);
        pair(FENCE_GATE, WL_FENCE_GATE);
        pair(COBBLESTONE_SLAB, WL_COBBLESTONE_SLAB);
        pair(SLATE_WALL, WL_SLATE_WALL);
        IN_WATER[165] = IN_WATER[166] = IN_WATER[167] = true; // coral fan, sea grass, kelp
    }

    private static void pair(int dry, int wet) { DRY[wet] = dry; WET[dry] = wet; IN_WATER[wet] = true; }

    /** True for every block that stands in water: waterlogged variants and sea plants. */
    public static boolean isWaterlogged(int id) { return IN_WATER[id & 0xFF]; }

    /** The dry block of a waterlogged variant, or the id itself. */
    public static int dryOf(int id) { int d = DRY[id & 0xFF]; return d != 0 ? d : (id & 0xFF); }

    /** The waterlogged variant of a dry block, or 0 when the block cannot hold water. */
    public static int wetOf(int id) { return WET[id & 0xFF]; }

    public static boolean isWaterloggable(int id) { if (id > 255 && MarshintineFlatBlocks.isFlat(id)) return false;   /* v0.1.170 */ return WET[id & 0xFF] != 0 && MarshintineBlockData.waterloggable(id); }

    /** True for the 173+ variants (not sea plants): they turn back into their dry block. */
    public static boolean isVariant(int id) { return DRY[id & 0xFF] != 0; }
}
