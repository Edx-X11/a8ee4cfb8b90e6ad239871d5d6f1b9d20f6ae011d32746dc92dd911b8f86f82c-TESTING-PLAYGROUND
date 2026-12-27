package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * Alpha v0.1.13 Highland architecture: pitched roofs, carved stonework, ironwork, stained glass, display blocks and
 * storage. Every block id 0..255 is already taken (ids are append-only), so each new block is a <b>state</b> of an
 * existing block whose shape, collision and light behaviour suit it, and each has its own item (324..347):
 *
 * <table>
 * <tr><td>Pitched roofs (dark slate, mossy slate, thatch)</td><td>Timber Stairs (53), flag 128</td></tr>
 * <tr><td>Chiseled Runic Slate, Fluted Stone Pillar</td><td>Smooth Stone (25), state 1 / 2</td></tr>
 * <tr><td>Stone Battlement, Armor Stand (foot / top)</td><td>Standing Stone (255), state 5 / 6 / 7</td></tr>
 * <tr><td>Wooden Barrel, Large Crate</td><td>Timber Planks (10), state 1 / 2</td></tr>
 * <tr><td>Stained Rose Glass (5 colours)</td><td>Rose Glass (194), state 1..5</td></tr>
 * <tr><td>Stained Glass Panes (5 colours)</td><td>Glass Pane (69), state 1..5</td></tr>
 * <tr><td>Wrought-iron Chandelier, Wall Sconce</td><td>Highlands Lantern (82), state kinds (they glow like it)</td></tr>
 * <tr><td>Item Frame, Weapon Rack</td><td>Lily Pad (230), kind bits 5..7 (passable and thin)</td></tr>
 * </table>
 *
 * <p>Directions are 0 = north (-z), 1 = east (+x), 2 = south (+z), 3 = west (-x), the same as beds. All art and
 * geometry here is original.</p>
 */
public final class MarshintineDecor {
    private MarshintineDecor() {}

    // ---- items -------------------------------------------------------------------------------------------
    public static final int DARK_ROOF = 324, MOSSY_ROOF = 325, THATCH_ROOF = 326, RUNIC_SLATE = 327, FLUTED_PILLAR = 328,
            BATTLEMENT = 329, CHANDELIER = 330, SCONCE = 331, STAINED_GLASS = 332, STAINED_PANE = 337, ITEM_FRAME = 342,
            ARMOR_STAND = 343, WEAPON_RACK = 344, BARREL = 345, LARGE_CRATE = 346, PEAT_AMBER_DYE = 347, VEIL_COFFER = 348;
    public static final int FIRST_ITEM = DARK_ROOF, LAST_ITEM = VEIL_COFFER;
    /** The five Highland tints, in item order: heather purple, berry red, sulfur yellow, sea cyan, peat amber. */
    public static final String[] TINT_NAMES = {"HEATHER PURPLE", "BERRY RED", "SULFUR YELLOW", "SEA CYAN", "PEAT AMBER"};
    public static final float[][] TINTS = {{0.66f, 0.42f, 0.86f}, {0.88f, 0.26f, 0.34f}, {0.98f, 0.86f, 0.30f}, {0.32f, 0.84f, 0.88f}, {0.86f, 0.56f, 0.22f}};
    /** The dye that makes each tint (Heather, Berry, Sulfur, Sea Cyan, Peat Amber Dye). */
    public static final int[] DYES = {216, 217, 218, 283, PEAT_AMBER_DYE};

    // ---- hosts -------------------------------------------------------------------------------------------
    public static final int ROOF_HOST = 53, STONE_HOST = 25, WOOD_HOST = 10, GLASS_HOST = 194, PANE_HOST = 69, LAMP_HOST = 82,
            MOUNT_HOST = 230, SHAPE_HOST = 255;
    public static final int ROOF = 0x80, STONE_RUNIC = 1, STONE_PILLAR = 2, WOOD_BARREL = 1, WOOD_CRATE = 2;
    public static final int SHAPE_BATTLEMENT = 5, SHAPE_STAND_FOOT = 6, SHAPE_STAND_TOP = 7, SHAPE_COFFER = 8;
    public static final int SHAPE_BANNER_FOOT = 9, SHAPE_BANNER_TOP = 10, SHAPE_WALL_BANNER = 11, SHAPE_LOOM = 12;   /* v0.1.153; the loom's facing in 12..15 */
    public static final int SHAPE_SMITHING = 16;   /* v0.1.154 the Smithing Table, facing in 16..19 */
    public static final int SHAPE_NATURAL_SLAB = 20;   /* v0.1.155 natural terrain slabs, material in 20..35 (MarshintineNaturalSlabs) */
    public static boolean isSmithing(int b, int meta) { return dry(b) == SHAPE_HOST && meta >= SHAPE_SMITHING && meta <= SHAPE_SMITHING + 3; }
    public static boolean isLoom(int b, int meta) { return dry(b) == SHAPE_HOST && meta >= SHAPE_LOOM && meta <= SHAPE_LOOM + 3; }
    public static boolean isBanner(int b, int meta) { return dry(b) == SHAPE_HOST && meta >= SHAPE_BANNER_FOOT && meta <= SHAPE_WALL_BANNER; }
    public static final int LAMP_CHANDELIER = 1, LAMP_SCONCE = 2, MOUNT_FRAME = 1, MOUNT_RACK = 2;
    public static final int MAT_DARK = 0, MAT_MOSSY = 1, MAT_THATCH = 2;

    static int dry(int id) { return MarshintineWaterlogging.dryOf(id & 0xFF); }

    // ---- roofs ---------------------------------------------------------------------------------------------
    public static int roofMeta(int material, int facing) { return ROOF | ((material & 3) << 4) | (facing & 3); }
    public static boolean isRoof(int id, int meta) { return dry(id) == ROOF_HOST && (meta & ROOF) != 0; }
    public static int roofMaterial(int meta) { return (meta >> 4) & 3; }
    public static int roofFacing(int meta) { return meta & 3; }
    public static int[] step(int facing) { return new int[]{facing == 1 ? 1 : facing == 3 ? -1 : 0, facing == 2 ? 1 : facing == 0 ? -1 : 0}; }

    /** Block and state lookup in the caller's own coordinates (mesher snapshot or world). */
    public interface Cells { int id(int x, int y, int z); int meta(int x, int y, int z); }

    public static final int STRAIGHT = 0, OUTER = 1, INNER = 2;

    /**
     * How a roof tile joins its neighbours: {shape, second facing, ridge}. A roof rises toward its facing F. When the
     * tile on its high side slopes across it (facing G at right angles) the two meet in a convex hip, an OUTER corner
     * whose peak is toward F and G; when the tile on its low side slopes across it they meet in a valley, an INNER
     * corner. When the tile on its high side faces back the other way the two form a ridge, and a ridge cap is drawn.
     */
    public static int[] roofShape(Cells c, int x, int y, int z) {
        int m = c.meta(x, y, z), f = roofFacing(m);
        int[] s = step(f);
        int hi = neighbourFacing(c, x + s[0], y, z + s[1]), lo = neighbourFacing(c, x - s[0], y, z - s[1]);
        int ridge = hi == ((f + 2) & 3) ? 1 : 0;
        if (hi >= 0 && ((hi ^ f) & 1) == 1) return new int[]{OUTER, hi, ridge};
        if (lo >= 0 && ((lo ^ f) & 1) == 1) return new int[]{INNER, lo, ridge};
        return new int[]{STRAIGHT, f, ridge};
    }

    static int neighbourFacing(Cells c, int x, int y, int z) {
        int id = c.id(x, y, z), m = c.meta(x, y, z);
        return isRoof(id, m) ? roofFacing(m) : -1;
    }

    /** Coordinate of a cell-local point (u = x, v = z, both 0..1) along a facing: 0 at the low edge, 1 at the high edge. */
    public static float along(int facing, float u, float v) {
        return switch (facing & 3) { case 0 -> 1 - v; case 1 -> u; case 2 -> v; default -> 1 - u; };
    }

    /** Height (0..1) of the roof's top surface at a cell-local point. */
    public static float roofHeight(int shape, int f, int g, float u, float v) {
        float a = along(f, u, v);
        if (shape == STRAIGHT) return a;
        float b = along(g, u, v);
        return shape == OUTER ? Math.min(a, b) : Math.max(a, b);
    }

    /** Collision boxes of a roof tile: the lower half, plus each upper quarter whose middle stands above half height. */
    public static List<float[]> roofBoxes(int shape, int f, int g) {
        List<float[]> out = new ArrayList<>(5);
        out.add(new float[]{0, 0, 0, 1, 0.5f, 1});
        for (int qx = 0; qx < 2; qx++) for (int qz = 0; qz < 2; qz++)
            if (roofHeight(shape, f, g, qx * 0.5f + 0.25f, qz * 0.5f + 0.25f) > 0.5f) out.add(new float[]{qx * 0.5f, 0.5f, qz * 0.5f, qx * 0.5f + 0.5f, 1, qz * 0.5f + 0.5f});
        return out;
    }

    /** Terrain tile of a roof material (in the extension rows). */
    public static int[] roofTile(int material) { return MarshintineAtlasExt.tile(material == MAT_MOSSY ? MarshintineAtlasExt.T_ROOF_MOSSY : material == MAT_THATCH ? MarshintineAtlasExt.T_ROOF_THATCH : MarshintineAtlasExt.T_ROOF_DARK); }

    /** True for block ids whose collision may depend on their state (roof hosts and the standing stone). */
    public static boolean mayCollide(int id) { int b = dry(id); return b == ROOF_HOST || b == SHAPE_HOST || b == STONE_HOST; }   /* v0.1.151: stone too, for the honey block */

    /**
     * State-dependent collision: 1 when the box (world coordinates) hits the block at (x, y, z), 0 when it misses,
     * -1 when the block's state is not a decor shape (use the block's ordinary collision).
     */
    public static int collides(int id, int meta, Cells c, int x, int y, int z, double x0, double y0, double z0, double x1, double y1, double z1) {
        List<float[]> boxes;
        if (isRoof(id, meta)) { int[] s = roofShape(c, x, y, z); boxes = roofBoxes(s[0], roofFacing(meta), s[1]); }
        else if (dry(id) == SHAPE_HOST && (meta == SHAPE_STAND_FOOT || meta == SHAPE_STAND_TOP)) boxes = List.of(new float[]{0.25f, 0, 0.25f, 0.75f, 1, 0.75f});
        else if (dry(id) == SHAPE_HOST && (meta == SHAPE_BANNER_FOOT || meta == SHAPE_BANNER_TOP)) boxes = List.of(new float[]{0.4375f, 0, 0.4375f, 0.5625f, 1, 0.5625f});   /* v0.1.153 the banner's pole */
        else if (dry(id) == SHAPE_HOST && meta == SHAPE_WALL_BANNER) boxes = List.of();
        else if (isLoom(id, meta) || isSmithing(id, meta)) boxes = List.of(new float[]{0, 0, 0, 1, 1, 1});
        else if (MarshintineNaturalSlabs.is(id, meta)) boxes = List.of(MarshintineNaturalSlabs.BOX);   /* v0.1.155 a half step of ground */
        else if (MarshintineMasonry.isCarved(id, meta)) boxes = MarshintineMasonry.boxes(x, y, z);   /* v0.1.160 a carved block, part by part */
        else if (MarshintineMasonry.isBench(id, meta)) boxes = List.of(new float[]{0, 0, 0, 1, 1, 1});
        else if (MarshintineBees.isHoneyState(dry(id), meta)) boxes = List.of(MarshintineBees.HONEY_BOX);   /* v0.1.151 you sink into honey and settle against its sides */
        else return -1;
        for (float[] q : boxes)
            if (x1 > x + q[0] && x0 < x + q[3] && y1 > y + q[1] && y0 < y + q[4] && z1 > z + q[2] && z0 < z + q[5]) return 1;
        return 0;
    }

    // ---- cubes with new faces --------------------------------------------------------------------------------
    /** True for host cube states that draw new faces (runic slate, pillars, barrels, crates, stained rose glass). */
    public static boolean isCubeState(int id, int meta) {
        int b = id & 0xFF;
        return meta != 0 && (b == STONE_HOST || b == WOOD_HOST || b == GLASS_HOST || b == MarshintineStates114.LOG_HOST);
    }

    /**
     * Face tile for a host cube state (faceKind 0 top, 1 side, 2 bottom), or null to keep the host's own art.
     * Pillars join vertically: {@code below}/{@code above} say whether the cell below / above is the same pillar, so a
     * column shows a moulded base, a fluted shaft and a capital.
     */
    public static int[] cubeTile(int id, int meta, int faceKind, boolean below, boolean above) {
        int b = id & 0xFF;
        if (b == STONE_HOST && meta == STONE_RUNIC) return MarshintineAtlasExt.tile(faceKind == 1 ? MarshintineAtlasExt.T_RUNIC_SIDE : MarshintineAtlasExt.T_RUNIC_TOP);
        if (b == STONE_HOST && meta == STONE_PILLAR) {
            if (faceKind != 1) return MarshintineAtlasExt.tile(MarshintineAtlasExt.T_PILLAR_END);
            int t = below && above ? MarshintineAtlasExt.T_PILLAR_SHAFT : above ? MarshintineAtlasExt.T_PILLAR_BASE : below ? MarshintineAtlasExt.T_PILLAR_CAPITAL : MarshintineAtlasExt.T_PILLAR_SINGLE;
            return MarshintineAtlasExt.tile(t);
        }
        if (b == WOOD_HOST && meta == WOOD_BARREL) return MarshintineAtlasExt.tile(faceKind == 1 ? MarshintineAtlasExt.T_BARREL_SIDE : MarshintineAtlasExt.T_BARREL_TOP);
        if (b == WOOD_HOST && meta == WOOD_CRATE) return MarshintineAtlasExt.tile(faceKind == 1 ? MarshintineAtlasExt.T_CRATE_SIDE : MarshintineAtlasExt.T_CRATE_TOP);
        if (b == GLASS_HOST && meta >= 1 && meta <= 5) return MarshintineAtlasExt.tile(MarshintineAtlasExt.T_STAINED);
        return null;
    }

    /** Colour of a stained glass state (1..5), or null for clear / rose. */
    public static float[] glassTint(int meta) { return meta >= 1 && meta <= 5 ? TINTS[meta - 1] : null; }

    // ---- lamps ---------------------------------------------------------------------------------------------
    public static int lampMeta(int kind, int facing) { return ((kind & 7) << 4) | (facing & 3); }
    public static int lampKind(int meta) { return (meta >> 4) & 7; }

    // ---- mounts (frames and racks) -----------------------------------------------------------------------------
    /** Mount state: kind in bits 5..7, where it hangs in bits 0..2 (0..3 a wall in that direction, 4 floor, 5 ceiling). */
    public static int mountMeta(int kind, int side) { return ((kind & 7) << 5) | (side & 7); }
    public static int mountKind(int id, int meta) { return (id & 0xFF) == MOUNT_HOST ? (meta >> 5) & 7 : 0; }
    public static int mountSide(int meta) { return meta & 7; }
    /** Which side a mount hangs on for a click whose target block is (dx, dy, dz) from the placed cell. */
    public static int sideFor(int dx, int dy, int dz) {
        if (dy < 0) return 4;
        if (dy > 0) return 5;
        return dz < 0 ? 0 : dx > 0 ? 1 : dz > 0 ? 2 : 3;
    }

    /** The board of a frame or rack, cell-local {x0, y0, z0, x1, y1, z1}: flat against its wall, floor or ceiling. */
    public static float[] mountBoard(int kind, int side) {
        float lo = kind == MOUNT_RACK ? 1 / 16f : 2 / 16f, hi = 1 - lo, t = 1 / 16f;
        float b0 = kind == MOUNT_RACK ? 6 / 16f : lo, b1 = kind == MOUNT_RACK ? 11 / 16f : hi;   // racks are a long low board
        return switch (side) {
            case 0 -> new float[]{lo, b0, 0, hi, b1, t};
            case 1 -> new float[]{1 - t, b0, lo, 1, b1, hi};
            case 2 -> new float[]{lo, b0, 1 - t, hi, b1, 1};
            case 3 -> new float[]{0, b0, lo, t, b1, hi};
            case 4 -> new float[]{lo, 0, lo, hi, t, hi};
            default -> new float[]{lo, 1 - t, lo, hi, 1, hi};
        };
    }

    // ---- placing and breaking ------------------------------------------------------------------------------
    /** Item for a decor state (0 = drop nothing), or -1 when the state is not one of ours. */
    public static int dropFor(int id, int meta) {
        int b = dry(id);
        int v114 = MarshintineStates114.dropFor(id, meta);   // v0.1.14 stones, logs, flowers, crystals, leaf litter
        if (v114 != -1) return v114;
        if (b == ROOF_HOST && (meta & ROOF) != 0) return DARK_ROOF + roofMaterial(meta);
        if (b == STONE_HOST && meta == STONE_RUNIC) return RUNIC_SLATE;
        if (b == STONE_HOST && meta == STONE_PILLAR) return FLUTED_PILLAR;
        if (b == WOOD_HOST && meta == WOOD_BARREL) return BARREL;
        if (b == WOOD_HOST && meta == WOOD_CRATE) return LARGE_CRATE;
        if (b == GLASS_HOST && meta >= 1 && meta <= 5) return STAINED_GLASS + meta - 1;
        if (b == PANE_HOST && meta >= 1 && meta <= 5) return STAINED_PANE + meta - 1;
        if (b == LAMP_HOST && lampKind(meta) == LAMP_CHANDELIER) return CHANDELIER;
        if (b == LAMP_HOST && lampKind(meta) == LAMP_SCONCE) return SCONCE;
        if (b == MOUNT_HOST && ((meta >> 5) & 7) == MOUNT_FRAME) return ITEM_FRAME;
        if (b == MOUNT_HOST && ((meta >> 5) & 7) == MOUNT_RACK) return WEAPON_RACK;
        if (b == SHAPE_HOST && meta == SHAPE_BATTLEMENT) return BATTLEMENT;
        if (b == SHAPE_HOST && meta == SHAPE_STAND_FOOT) return ARMOR_STAND;
        if (b == SHAPE_HOST && meta == SHAPE_STAND_TOP) return 0;
        if (b == SHAPE_HOST && meta == SHAPE_COFFER) return VEIL_COFFER;
        if (b == SHAPE_HOST && (meta == SHAPE_BANNER_FOOT || meta == SHAPE_BANNER_TOP || meta == SHAPE_WALL_BANNER)) return 0;   /* v0.1.153 the banner drops itself with its design, from the display */
        if (b == SHAPE_HOST && meta >= SHAPE_LOOM && meta <= SHAPE_LOOM + 3) return MarshintineBanners.LOOM;
        if (b == SHAPE_HOST && meta >= SHAPE_SMITHING && meta <= SHAPE_SMITHING + 3) return MarshintineTrims.SMITHING_TABLE;
        if (b == SHAPE_HOST && MarshintineNaturalSlabs.isMeta(meta)) return MarshintineNaturalSlabs.drop(meta);   /* v0.1.155 what the full block gives */
        if (b == SHAPE_HOST) { int mas = MarshintineMasonry.dropFor(id, meta); if (mas >= 0) return mas; }   /* v0.1.160 benches; a carved block gives back its shape or stone when broken */
        return -1;
    }

    /**
     * The state a decor item places (Integer.MIN_VALUE when the item is not ours, so the host's own item keeps its
     * usual path). {@code itemMeta} is the item's registry place state; facing comes from the player's yaw and the
     * clicked side.
     */
    public static int placeState(int host, int itemMeta, int facing, int dx, int dy, int dz) {
        int v114 = MarshintineStates114.placeState(host, itemMeta, dx, dy, dz);   // v0.1.14 (sideways logs, birch, flowers, crystals, stones)
        if (v114 != Integer.MIN_VALUE) return v114;
        if (host == MOUNT_HOST && ((itemMeta >> 5) & 7) == MarshintineStates114.LITTER_KIND) return MarshintineStates114.litterMeta();   // leaf litter lies on the ground
        if (itemMeta == 0) return Integer.MIN_VALUE;
        return switch (host) {
            case ROOF_HOST -> roofMeta(roofMaterial(itemMeta), facing);
            case LAMP_HOST -> lampKind(itemMeta) == LAMP_SCONCE ? lampMeta(LAMP_SCONCE, dy == 0 ? sideFor(dx, 0, dz) : facing) : lampMeta(LAMP_CHANDELIER, 0);
            case MOUNT_HOST -> {
                int kind = (itemMeta >> 5) & 7, side = sideFor(dx, dy, dz);
                if (kind == MOUNT_RACK && side > 3) side = facing;   // racks hang on walls (the one in front)
                yield mountMeta(kind, side);
            }
            case STONE_HOST, WOOD_HOST, GLASS_HOST, PANE_HOST, SHAPE_HOST -> itemMeta;
            default -> Integer.MIN_VALUE;
        };
    }

    /** True for the storage blocks that open the 27-slot chest screen: the chest, barrels and large crates. */
    public static boolean isContainer(int id, int meta) {
        int b = id & 0xFF;
        return b == 14 || (b == WOOD_HOST && (meta == WOOD_BARREL || meta == WOOD_CRATE)) || (b == SHAPE_HOST && meta == SHAPE_COFFER);
    }

    public static String containerTitle(int id, int meta) {
        int b = id & 0xFF;
        if (b == WOOD_HOST && meta == WOOD_BARREL) return "WOODEN BARREL";
        if (b == WOOD_HOST && meta == WOOD_CRATE) return "LARGE CRATE";
        if (b == SHAPE_HOST && meta == SHAPE_COFFER) return "VEIL COFFER";
        return "STORAGE CHEST";
    }

    // ---- crafting --------------------------------------------------------------------------------------------
    /** v0.1.13 shaped recipes over the trimmed pattern p (h rows, w columns); null when none matches. */
    public static int[] recipe(int[] p, int h, int w) {
        final int SLATE = 3, SMOOTH = 25, PLANK = 10, STICK = 12, INGOT = 85, TORCH = 13, LANTERN = 82, ROSE_GLASS = 194,
                MOSS = 94, THATCH = 63, LEATHER = 184, SLAB = 65, PEAT = 232;
        if (h == 2 && w == 3) {
            if (BetaMenuSystem.eq(p, 0, SLATE, 0, SLATE, 0, SLATE)) return new int[]{DARK_ROOF, 4};
            if (BetaMenuSystem.eq(p, 0, MOSS, 0, SLATE, 0, SLATE)) return new int[]{MOSSY_ROOF, 4};
            if (BetaMenuSystem.eq(p, 0, THATCH, 0, THATCH, 0, THATCH)) return new int[]{THATCH_ROOF, 4};
            if (BetaMenuSystem.eq(p, SLATE, 0, SLATE, SLATE, SLATE, SLATE)) return new int[]{BATTLEMENT, 6};
            if (BetaMenuSystem.eq(p, 0, INGOT, 0, TORCH, INGOT, TORCH) || BetaMenuSystem.eq(p, 0, INGOT, 0, LANTERN, INGOT, LANTERN)) return new int[]{CHANDELIER, 1};
            if (BetaMenuSystem.eq(p, STICK, 0, STICK, PLANK, PLANK, PLANK)) return new int[]{WEAPON_RACK, 1};
            for (int t = 0; t < 5; t++) { int g = STAINED_GLASS + t; if (BetaMenuSystem.eq(p, g, g, g, g, g, g)) return new int[]{STAINED_PANE + t, 16}; }
        }
        if (h == 2 && w == 2 && BetaMenuSystem.eq(p, SMOOTH, SMOOTH, SMOOTH, SMOOTH)) return new int[]{RUNIC_SLATE, 4};
        if (h == 3 && w == 1 && BetaMenuSystem.eq(p, SMOOTH, SMOOTH, SMOOTH)) return new int[]{FLUTED_PILLAR, 3};
        if (h == 2 && w == 1 && (BetaMenuSystem.eq(p, TORCH, INGOT) || BetaMenuSystem.eq(p, LANTERN, INGOT))) return new int[]{SCONCE, 1};
        if (h == 1 && w == 1 && p[0] == PEAT) return new int[]{PEAT_AMBER_DYE, 2};
        if (h == 3 && w == 3) {
            for (int t = 0; t < 5; t++) if (BetaMenuSystem.eq(p, ROSE_GLASS, ROSE_GLASS, ROSE_GLASS, ROSE_GLASS, DYES[t], ROSE_GLASS, ROSE_GLASS, ROSE_GLASS, ROSE_GLASS)) return new int[]{STAINED_GLASS + t, 8};
            if (BetaMenuSystem.eq(p, STICK, STICK, STICK, STICK, LEATHER, STICK, STICK, STICK, STICK)) return new int[]{ITEM_FRAME, 1};
            if (BetaMenuSystem.eq(p, STICK, STICK, STICK, 0, STICK, 0, STICK, SMOOTH, STICK)) return new int[]{ARMOR_STAND, 1};
            if (BetaMenuSystem.eq(p, PLANK, SLAB, PLANK, PLANK, 0, PLANK, PLANK, SLAB, PLANK)) return new int[]{BARREL, 1};
            if (BetaMenuSystem.eq(p, PLANK, STICK, PLANK, STICK, PLANK, STICK, PLANK, STICK, PLANK)) return new int[]{LARGE_CRATE, 1};
            if (BetaMenuSystem.eq(p, SMOOTH, SMOOTH, SMOOTH, SMOOTH, 273, SMOOTH, SMOOTH, SMOOTH, SMOOTH)) return new int[]{VEIL_COFFER, 1};   // 8 Smooth Stone round a Skeer Shard
        }
        return null;
    }
}
