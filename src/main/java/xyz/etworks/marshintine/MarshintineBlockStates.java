package xyz.etworks.marshintine;

/**
 * The state byte of v0.1.6 blocks (stored per block next to the id, see InfiniteChunkWorld.Chunk#meta).
 *
 * <pre>
 *   climbing vines    bits 0..3 faces it clings to: 1 north (-z), 2 south (+z), 4 west (-x), 8 east (+x)
 *   lily pad          bits 0..1 rotation
 *   marshdust wire    bits 0..3 signal strength 0..15
 *   marshdust torch   bits 0..2 mount: 0 floor, 1..4 on the wall to the N, S, W, E; bit 3 burned out (unlit)
 *   repeater          bits 0..1 facing (output side: 0 N, 1 E, 2 S, 3 W); bits 2..3 delay - 1; bit 4 powered
 *   button            bits 0..2 mount as the torch; bit 3 pressed; bit 4 wooden
 *   pressure plate    bit 0 pressed; bit 1 wooden
 *   heavy slate door  bit 0 upper half; bit 1 open; bits 2..3 the side it closes on (0 N, 1 E, 2 S, 3 W)
 *   trapdoor          bits 0..1 hinge side (0 N, 1 E, 2 S, 3 W); bit 2 open; bit 3 hangs at the top of its cell
 *   marsh lamp        bit 0 lit
 *   (v0.1.7)
 *   monster cage      bits 0..4 creature kind it raises (MarshintineMobTuning kind)
 *   rail              bits 0..3 shape (RAIL_* below); bits 4..5 kind (0 plain, 1 powered, 2 detector); bit 6 active
 *   piston            bits 0..2 facing (0 down, 1 up, 2 N, 3 S, 4 W, 5 E); bit 3 extended; bit 4 sticky
 *   piston head       bits 0..2 facing; bit 4 sticky
 *   hopper            bits 0..2 output (0 down, 2..5 the sides as the piston); bit 3 locked by a signal
 *   dispenser         bits 0..2 facing as the piston; bit 3 triggered (rising edge seen); bit 4 dropper
 *   sensor            bits 0..3 output level; bits 4..5 kind (0 daylight, 1 night, 2 player)
 *   speleothem        bit 0 hangs from the ceiling (stalactite); bits 1..2 size (0 tip .. 3 base)
 *   (v0.1.9)
 *   standing stone    0 Slate Megalith, 1 Runestone Block, 2 Alchemy Cauldron
 * </pre>
 */
public final class MarshintineBlockStates {
    private MarshintineBlockStates() {}

    public static final int VINE_N = 1, VINE_S = 2, VINE_W = 4, VINE_E = 8;
    public static final int TORCH_OFF = 8;
    public static final int REP_POWERED = 16;
    public static final int BTN_PRESSED = 8, BTN_WOOD = 16;
    public static final int PLATE_PRESSED = 1, PLATE_WOOD = 2;
    public static final int DOOR_TOP = 1, DOOR_OPEN = 2;
    public static final int TRAP_OPEN = 4, TRAP_TOP = 8;
    public static final int LAMP_LIT = 1;
    public static final int RAIL_NS = 0, RAIL_EW = 1, RAIL_UP_E = 2, RAIL_UP_W = 3, RAIL_UP_N = 4, RAIL_UP_S = 5,
            RAIL_SE = 6, RAIL_SW = 7, RAIL_NW = 8, RAIL_NE = 9;
    public static final int RAIL_POWERED = 16, RAIL_DETECTOR = 32, RAIL_ACTIVE = 64;
    public static final int PISTON_EXTENDED = 8, PISTON_STICKY = 16;
    public static final int HOPPER_LOCKED = 8;
    public static final int DISP_TRIGGERED = 8, DISP_DROPPER = 16;
    public static final int SENSOR_NIGHT = 16, SENSOR_PLAYER = 32, SENSOR_WIND = 48;   // wind: [[Baa Added Ideas]]
    public static final int SPEL_HANGING = 1;
    public static final int STONE_MEGALITH = 0, STONE_RUNESTONE = 1, STONE_CAULDRON = 2;
    /** [[Baa Added Ideas]] (v0.1.12): the Cairn Lift and the Highland Stew Pot are standing-stone states too. */
    public static final int STONE_LIFT = 3, STONE_POT = 4;
    /**
     * Snow layers (visual polish): weather snow is a thin carpet, kept as a state of the lily-pad block (230), which is
     * already passable and thin: flag 16 marks a snow layer and bits 2..3 hold 1..4 layers of 2/16 each.
     */
    public static final int SNOW_LAYER = 16;
    /** Beds (visual polish): flag 4 marks a bed that knows its direction; bits 0..1 are 0 -z, 1 +x, 2 +z, 3 -x (foot to head). */
    public static final int BED_ORIENTED = 4;
    public static int bedMeta(int dir) { return BED_ORIENTED | (dir & 3); }
    public static int[] bedStep(int meta) { int d = meta & 3; return new int[]{d == 1 ? 1 : d == 3 ? -1 : 0, d == 2 ? 1 : d == 0 ? -1 : 0}; }
    public static boolean isSnowLayer(int id, int meta) { return id == MarshintineNewBlocks.LILY_PAD && (meta & SNOW_LAYER) != 0 && (meta >> 5) == 0; }
    public static int snowLayers(int meta) { return ((meta >> 2) & 3) + 1; }
    public static int snowLayerMeta(int layers) { return SNOW_LAYER | ((Math.max(1, Math.min(4, layers)) - 1) << 2); }
    /** Offsets of the six-way facings 0 down, 1 up, 2 N, 3 S, 4 W, 5 E. */
    public static final int[] DX6 = {0, 0, 0, 0, -1, 1}, DY6 = {-1, 1, 0, 0, 0, 0}, DZ6 = {0, 0, -1, 1, 0, 0};

    public static int railShape(int m) { return m & 15; }
    public static int railKind(int m) { return (m >> 4) & 3; }
    public static int facing6(int m) { return m & 7; }
    public static int sensorKind(int m) { return (m >> 4) & 3; }

    /** Six-way facing pointing away from the player (pistons and dispensers face the way you look, up/down at steep pitch). */
    public static int facing6FromLook(double yaw, double pitch) {
        if (pitch > 50) return 0;
        if (pitch < -50) return 1;
        return switch (facingFromYaw(yaw)) { case 0 -> 2; case 1 -> 5; case 2 -> 3; default -> 4; };
    }

    /** Direction offsets for facings 0 N, 1 E, 2 S, 3 W. */
    public static final int[] FX = {0, 1, 0, -1}, FZ = {-1, 0, 1, 0};
    /** Mount offsets (towards the supporting block) for mounts 0 floor, 1 N, 2 S, 3 W, 4 E. */
    public static final int[] MX = {0, 0, 0, -1, 1}, MY = {-1, 0, 0, 0, 0}, MZ = {0, -1, 1, 0, 0};

    public static int power(int wireMeta) { return wireMeta & 15; }
    public static int repFacing(int m) { return m & 3; }
    public static int repDelay(int m) { return ((m >> 2) & 3) + 1; }
    public static int repeater(int facing, int delay, boolean powered) { return (facing & 3) | (((delay - 1) & 3) << 2) | (powered ? REP_POWERED : 0); }
    public static int mount(int m) { return Math.min(4, m & 7); }

    /** Facing (0 N, 1 E, 2 S, 3 W) the player looks along for a yaw in degrees (yaw 0 = looking north / -z). */
    public static int facingFromYaw(double yaw) {
        double a = ((yaw % 360) + 360) % 360;
        return (int) Math.floor((a + 45) / 90) & 3;
    }

    /** Mount (1..4) for a block placed against the side of a block at (dx, dz) from it, or 0 for the floor. */
    public static int mountFor(int dx, int dy, int dz) {
        if (dy < 0) return 0;
        if (dz < 0) return 1; if (dz > 0) return 2; if (dx < 0) return 3; if (dx > 0) return 4;
        return 0;
    }

    /** Lit emitters only: a burned-out Marshdust torch and an unpowered Marsh Lamp give no light. */
    public static boolean emitsLight(int id, int meta) {
        if (!MarshintineLamps.emitsLight(id, meta)) return false;   /* v0.1.151 unlit candles, burnt-out torches */
        if (id == MarshintineNewBlocks.MARSHDUST_TORCH) return (meta & TORCH_OFF) == 0;
        if (id == MarshintineNewBlocks.MARSH_LAMP) return (meta & LAMP_LIT) != 0;
        if (id == MarshintineNewBlocks.RAIL) return railKind(meta) == 1 && (meta & RAIL_ACTIVE) != 0;
        return true;
    }
}
