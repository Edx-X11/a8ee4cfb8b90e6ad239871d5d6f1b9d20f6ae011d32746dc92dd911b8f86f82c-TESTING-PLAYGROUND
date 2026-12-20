package xyz.etworks.marshintine;

/**
 * Blocks added in Alpha v0.1.6 (ids 225 and up): the five new biomes' blocks (Phase A) and Marshdust logic (Phase B).
 * One table of render, collision and light facts so the mesher, props, atlas and block data only need one hook each.
 * Blocks that need a state (facing, power, open ...) keep it in the chunk's state byte (see MarshintineBlockStates).
 */
public final class MarshintineNewBlocks {
    private MarshintineNewBlocks() {}

    // Phase A: biome blocks
    public static final int MYCELIUM = 225, RED_CAP = 226, BROWN_CAP = 227, MUSHROOM_STEM = 228, SANDSTONE = 229,
            LILY_PAD = 230, VINES = 231, PEAT = 232, SCRUB_BUSH = 233, RED_TOADSTOOL = 234, BROWN_TOADSTOOL = 235;
    // Phase B: Marshdust logic
    public static final int MARSHDUST_ORE = 236, MARSHDUST_WIRE = 237, MARSHDUST_TORCH = 238, MARSHDUST_REPEATER = 239,
            BUTTON = 240, PRESSURE_PLATE = 241, SLATE_DOOR = 242, TRAPDOOR = 243, MARSH_LAMP = 244;
    // v0.1.7: dungeons, rails and machines (variants live in the state byte, see MarshintineBlockStates)
    public static final int MONSTER_CAGE = 245, RAIL = 246, COBWEB = 247, PISTON = 248, PISTON_HEAD = 249, HOPPER = 250,
            DISPENSER = 251, SENSOR = 252, BLASTING_CHARGE = 253, SPELEOTHEM = 254;
    // v0.1.9: the last block id. State 0 Slate Megalith, 1 Runestone Block (portal frames), 2 Alchemy Cauldron
    public static final int STANDING_STONE = 255;
    public static final int FIRST = 225, LAST = 255;

    public static boolean isNew(int id) { int b = id & 0xFF; return b >= FIRST && b <= LAST; }

    /** Plain opaque cubes (greedy-meshed like stone). */
    public static boolean isCube(int id) {
        return switch (id & 0xFF) {
            case MYCELIUM, RED_CAP, BROWN_CAP, MUSHROOM_STEM, SANDSTONE, PEAT, MARSHDUST_ORE, BLASTING_CHARGE -> true;
            default -> false;
        };
    }

    /** v0.1.7 blocks that are solid to walk into but drawn by the mesher's shapes (the cage, machines, the sensor). */
    public static boolean solidShaped(int id) {
        return switch (id & 0xFF) {
            case MONSTER_CAGE, PISTON, PISTON_HEAD, HOPPER, DISPENSER, SENSOR, MARSH_LAMP, STANDING_STONE -> true;
            default -> false;
        };
    }

    /** Cross-billboard sprites. */
    public static boolean isCross(int id) {
        return switch (id & 0xFF) {
            case SCRUB_BUSH, RED_TOADSTOOL, BROWN_TOADSTOOL, COBWEB -> true;
            default -> false;
        };
    }

    /** Drawn by {@link MarshintineMeshBuilder}'s v0.1.6 shapes (not cubes, not sprites). */
    public static boolean isShaped(int id) { return isNew(id) && !isCube(id) && !isCross(id); }

    /** Walk-through blocks. */
    public static boolean passable(int id) {
        return switch (id & 0xFF) {
            case LILY_PAD, VINES, SCRUB_BUSH, RED_TOADSTOOL, BROWN_TOADSTOOL, MARSHDUST_WIRE, MARSHDUST_TORCH, MARSHDUST_REPEATER,
                 BUTTON, PRESSURE_PLATE, RAIL, COBWEB, SPELEOTHEM -> true;
            default -> false;
        };
    }

    /** Plants a falling block or flowing water simply replaces. */
    public static boolean replaceable(int id) {
        return switch (id & 0xFF) {
            case SCRUB_BUSH, RED_TOADSTOOL, BROWN_TOADSTOOL, VINES, COBWEB -> true;
            default -> false;
        };
    }

    public static int light(int id) {
        return switch (id & 0xFF) {
            case BROWN_TOADSTOOL -> 1;
            case MARSHDUST_ORE -> 3;
            case MONSTER_CAGE -> 4;
            default -> 0;
        };
    }

    public static float hardness(int id) {
        return switch (id & 0xFF) {
            case LILY_PAD, VINES, SCRUB_BUSH, RED_TOADSTOOL, BROWN_TOADSTOOL, MARSHDUST_WIRE, MARSHDUST_TORCH, MARSHDUST_REPEATER -> 0f;
            case MYCELIUM, PEAT -> 0.6f;
            case RED_CAP, BROWN_CAP, MUSHROOM_STEM -> 0.2f;
            case SANDSTONE -> 0.8f;
            case MARSHDUST_ORE -> 2.0f;
            case BUTTON, PRESSURE_PLATE -> 0.5f;
            case SLATE_DOOR -> 3.0f;
            case TRAPDOOR -> 1.0f;
            case MARSH_LAMP -> 0.3f;
            case MONSTER_CAGE -> 5.0f;
            case RAIL -> 0.7f;
            case COBWEB -> 4.0f;
            case PISTON, PISTON_HEAD -> 0.5f;
            case HOPPER, DISPENSER -> 3.0f;
            case SENSOR -> 0.2f;
            case BLASTING_CHARGE -> 0f;
            case SPELEOTHEM -> 1.5f;
            case STANDING_STONE -> 3.5f;
            default -> 1f;
        };
    }

    /** Mining tool: 0 none, 1 pickaxe, 2 axe, 3 shovel, 5 shears. */
    public static int tool(int id) {
        return switch (id & 0xFF) {
            case SANDSTONE, MARSHDUST_ORE, SLATE_DOOR, MONSTER_CAGE, RAIL, HOPPER, DISPENSER, PISTON, PISTON_HEAD, SPELEOTHEM, STANDING_STONE -> 1;
            case SENSOR -> 2;
            case COBWEB -> 5;
            case RED_CAP, BROWN_CAP, MUSHROOM_STEM, TRAPDOOR -> 2;
            case MYCELIUM, PEAT -> 3;
            case VINES -> 5;
            default -> 0;
        };
    }

    /** Built-in terrain tile (col, row) for a face (0 top, 1 side, 2 bottom); state-dependent art lives in the mesher. */
    public static int[] tile(int id, int face) {
        return switch (id & 0xFF) {
            case MYCELIUM -> face == 0 ? xy(14, 4) : face == 2 ? xy(2, 0) : xy(13, 4);
            case RED_CAP -> xy(7, 8);
            case BROWN_CAP -> xy(8, 8);
            case MUSHROOM_STEM -> face == 1 ? xy(13, 8) : xy(14, 8);
            case SANDSTONE -> face == 0 ? xy(0, 11) : face == 2 ? xy(0, 13) : xy(0, 12);
            case LILY_PAD -> xy(12, 4);
            case VINES -> xy(15, 8);
            case PEAT -> xy(4, 7);
            case SCRUB_BUSH -> xy(8, 3);
            case RED_TOADSTOOL -> xy(12, 1);
            case BROWN_TOADSTOOL -> xy(13, 1);
            case MARSHDUST_ORE -> xy(15, 11);
            case MARSHDUST_WIRE -> xy(4, 10);
            case MARSHDUST_TORCH -> xy(3, 6);
            case MARSHDUST_REPEATER -> xy(3, 8);
            case BUTTON, PRESSURE_PLATE -> xy(6, 0);
            case SLATE_DOOR -> xy(2, 6);
            case TRAPDOOR -> xy(4, 5);
            case MARSH_LAMP -> xy(3, 13);
            case MONSTER_CAGE -> xy(1, 4);
            case RAIL -> xy(0, 8);
            case COBWEB -> xy(11, 0);
            case PISTON, PISTON_HEAD -> face == 0 ? xy(11, 6) : face == 2 ? xy(13, 6) : xy(12, 6);
            case HOPPER -> face == 0 ? xy(10, 8) : xy(11, 8);
            case DISPENSER -> face == 1 ? xy(14, 2) : xy(13, 2);
            case SENSOR -> face == 0 ? xy(9, 7) : xy(10, 7);
            case BLASTING_CHARGE -> face == 0 ? xy(14, 2) : face == 2 ? xy(6, 0) : xy(10, 0);
            case SPELEOTHEM -> xy(1, 0);
            case STANDING_STONE -> xy(6, 3);
            default -> null;
        };
    }

    private static int[] xy(int x, int y) { return new int[]{x, y}; }
}
