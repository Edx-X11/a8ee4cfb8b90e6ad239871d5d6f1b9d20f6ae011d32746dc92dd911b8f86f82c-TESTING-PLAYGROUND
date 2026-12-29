package xyz.etworks.marshintine;

/**
 * Single source of truth for the atlas layout used by the terrain mesher, HUD/inventory icons,
 * the first-person hand renderer and the procedural atlas generator.
 *
 * Terrain atlas tiles are 16x16 cells on a 1024x1024 sheet (64 px per cell). Face kinds passed to
 * {@link #terrainTile(int, int)} are: 0 = top, 1 = side, 2 = bottom.
 *
 * Item atlas icons use a direct id grid (collision free for every 0..255 id):
 * id -> (id &amp; 15, (id &gt;&gt; 4) &amp; 15).
 */
public final class MarshintineAtlasMap {
    private MarshintineAtlasMap() {}

    public static final int GRID = 16;
    public static final int CELL_PX = 64;
    public static final int SHEET_PX = GRID * CELL_PX;

    private static int[] xy(int x, int y) { return new int[]{x, y}; }

    /**
     * Item atlas cells lent to items with ids above 255 (v0.1.6). These are the cells of blocks that are always drawn
     * as cubes (or never held), so their item-atlas cell is never shown; the in-memory atlas gets the new icon there.
     * Item 256 + i uses SPARE[i]. Append only, like the ids.
     */
    public static final int[] SPARE = {1, 2, 3, 4, 5, 7, 8, 10, 11, 25, 30, 32, 38, 39, 40, 42, 44, 49, 51, 55, 58, 60, 63, 64, 66,
            83, 84, 88, 94, 96, 97, 98, 156, 157, 162, 163, 168, 169, 170, 171, 172, 179, 194, 195, 225, 226, 227, 228, 229, 232, 236,
            31, 36, 37, 71, 173, 174, 175, 176, 177, 178, 180, 181, 209, 210, 211, 212, 213, 214, 221, 222, 223, 224};
    public static final int FIRST_EXTRA = 256, MAX_EXTRA = FIRST_EXTRA + SPARE.length - 1;

    /**
     * v0.1.13: the atlases are 16 columns by {@link #ROWS} rows in memory. Rows 0..15 are the PNG files on disk
     * (never rewritten); rows 16..31 are an extension painted in memory at start-up ({@link MarshintineAtlasExt}): new
     * block faces in the terrain sheet, and the icons of items {@link #EXT_FIRST}..{@link #EXT_MAX} in the items sheet.
     * Texture V coordinates are therefore row / ROWS (see {@link #tv}).
     */
    public static final int ROWS = 64;   /* v0.1.171: rows 48..63 hold the icons of items EXT_FIRST + 512 and up (and more terrain tiles) */   /* v0.1.112: rows 32..47 hold the icons of items EXT_FIRST + 256 and up */
    /** v0.1.17: item slots at or below this row are on icon pages, not the items atlas (see MarshintineIconPages). */
    public static final int DYNAMIC_ROW0 = 1 << 16;
    public static boolean onIconPage(int row) { return row >= DYNAMIC_ROW0; }
    /** v0.1.180: the first id whose icon lives on an icon page (built-ins past the extension rows, then every dynamic item). */
    public static int pageFirst() { return EXT_MAX + 1; }
    public static boolean pagedId(int id) { return id > EXT_MAX; }
    public static final int EXT_FIRST = MAX_EXTRA + 1, EXT_MAX = EXT_FIRST + 767;   /* v0.1.171: three pages of extension rows (16..63) */   /* v0.1.112: two pages of extension rows (16..47) */
    /** Texture V of the top of a row in a 16 x ROWS sheet. */
    public static float tv(int row) { return row / (float) ROWS; }
    /** Height of one row in texture V units. */
    public static final float ROW_V = 1f / ROWS;

    /** Item atlas cell for any block/item id. Direct id grid keeps all 0..255 ids collision-free; 256+ use SPARE. */
    public static int[] itemSlot(int id) {
        if (id > EXT_MAX) { int i = id - pageFirst(); return new int[]{i & 15, DYNAMIC_ROW0 + (i >> 4)}; }   /* v0.1.180 from the end of the extension rows, built-in or dynamic */   // v0.1.17: icon pages (MarshintineIconPages)
        if (id >= EXT_FIRST && id <= EXT_MAX) { int i = id - EXT_FIRST; return new int[]{i & 15, 16 + (i >> 4)}; }   // v0.1.13 extension rows
        if (id >= FIRST_EXTRA) {
            int i = id - FIRST_EXTRA, v = i < SPARE.length ? SPARE[i] : 0;
            return new int[]{v & 15, (v >>> 4) & 15};
        }
        int v = id & 0xFF;
        return new int[]{v & 15, (v >>> 4) & 15};
    }

    /** True for cross-billboard plants/sprites that must have transparent cutout backgrounds. */
    public static boolean isCrossSprite(int id) {
        return switch (id) {
            case 9, 13, 23, 48, 95, 99, 100, 101, 72 -> true; // rose, torch, sapling, corundum, lichen, reeds, fern, berry bush, campfire flame
            case 158, 159, 160, 161, 165, 166, 167 -> true;   // barley stages, coral fan, sea grass, kelp
            default -> MarshintineNewBlocks.isCross(id);   // v0.1.6 scrub bush and toadstools
        };
    }

    /** True for blocks whose terrain tile is a cutout overlay/sprite rather than an opaque cube face. */
    public static boolean isCutoutTile(int id) {
        return isCrossSprite(id) || id == 21 || id == 26 || id == 44 || id == 62 || id == 69 || id == 70 || id == 82;
    }

    /**
     * True for block ids that render as a full isometric / first-person cube from the terrain atlas.
     * Everything else that can sit in an inventory slot is drawn as a crisp 2D icon from the item atlas.
     */
    public static boolean isCubeBlock(int id) {
        return switch (id) {
            case 1, 2, 3, 4, 5, 7, 8, 10, 11, 14, 25, 26, 30, 32, 38, 39, 40, 42, 44, 49, 51, 55, 57, 58,
                 60, 63, 64, 66, 83, 84, 88, 94, 96, 97, 98,
                 156, 157, 162, 163, 164, 168, 169, 170, 171, 172, 179, 194, 195 -> true;
            default -> MarshintineNewBlocks.isCube(id) || MarshintineNewBlocks.solidShaped(id);   // v0.1.7 machines show as cubes
        };
    }

    /**
     * Inventory cube icon proportions {height, width} (v0.1.14 texture audit): a slab is half a cube, a slate wall a
     * narrow post, a feeding trough a low box, so they never look like the full block they are made of.
     */
    public static float[] iconShape(int id) {
        return switch (id) {
            case 179 -> new float[]{0.5f, 1f};       // cobblestone slab
            case 66 -> new float[]{1f, 0.62f};       // slate wall
            case 64 -> new float[]{0.55f, 1f};       // feeding trough
            default -> new float[]{1f, 1f};
        };
    }

    /** True for items that must use their direct item-atlas icon in inventory and the first-person hand. */
    public static boolean isFlatItem(int id) {
        if (id >= FIRST_EXTRA) return true;   // items above 255 are never blocks
        int v = id & 0xFF;
        return v != 0 && v != 6 && !isCubeBlock(v);
    }

    /** Terrain atlas tile (col, row) for a block id and face kind (0 = top, 1 = side, 2 = bottom). */
    public static int[] terrainTile(int id, int faceKind) {
        int[] audit = MarshintineAtlasExt2.auditTile(id, faceKind);   // v0.1.14 texture audit: no two blocks share a face picture
        if (audit != null) return audit;
        int[] o = MarshintineBlockData.tileOverride(id, faceKind);     // data-file tile (v0.1.4), else the built-in art
        return o != null ? o : builtinTile(id, faceKind);
    }

    /** Built-in atlas tile of a block face (0 top, 1 side, 2 bottom). */
    public static int[] builtinTile(int id, int faceKind) {
        if (MarshintineWaterlogging.isVariant(id)) id = MarshintineWaterlogging.dryOf(id); // waterlogged: same art as dry
        int[] nb = MarshintineNewBlocks.tile(id, faceKind);   // v0.1.6 blocks
        if (nb != null) return nb;
        switch (id) {
            case 1: // GRASS: pale moss-emerald top (biome tint multiplies cleanly), pre-coloured side overhang, peat bottom
                return faceKind == 0 ? xy(0, 0) : (faceKind == 2 ? xy(2, 0) : xy(3, 0));
            case 2: return xy(2, 0);               // DIRT / valley peat soil
            case 3: return xy(1, 0);               // STONE / highland slate
            case 4: return faceKind == 1 ? xy(4, 1) : xy(5, 1); // LOG: bark side, ring top/bottom
            case 5: return xy(4, 3);               // LEAVES (biome tinted pale leaf base)
            case 6: return xy(13, 12);             // WATER (pale ripple tile multiplied by loch blue)
            case 7: return xy(3, 3);               // ROSE_CRYSTAL
            case 8: return faceKind == 1 ? xy(13, 3) : xy(14, 3); // ROSE_KILN side / top
            case 9: return xy(12, 0);              // WILD_ROSE sprite
            case 10: return xy(4, 0);              // PLANKS
            case 11: return faceKind == 0 ? xy(11, 2) : xy(11, 3); // CRAFTING_TABLE top / side
            case 13: return xy(0, 5);              // ROSE TORCH sprite
            case 14: return faceKind == 1 ? xy(11, 1) : xy(9, 1);  // CHEST side / top+bottom
            case 21: return xy(9, 14);             // WOODEN LADDER (v0.1.5 wooden rung tile)
            case 22: return xy(4, 0);              // TIMBER FENCE (fence geometry, plank material)
            case 23: return xy(15, 0);             // VALLEY SAPLING sprite
            case 25: return xy(6, 0);              // SMOOTH STONE
            case 26: return xy(1, 3);              // CLEAR GLASS
            case 29: return faceKind == 0 ? xy(6, 8) : xy(6, 9); // BED foot top / side (v0.1.205: the blanket half; foot and head were swapped)
            case 30: return xy(0, 4);              // HEATHER WOOL
            case 31: return faceKind == 0 ? xy(7, 8) : xy(7, 9); // BED head top / side (v0.1.205: the pillow half)
            case 32: return xy(2, 4);              // HIGHLAND SNOW (was the untinted grey grass-top tile)
            case 33, 36: return MarshintineAtlasExt.tile(MarshintineDoorArt.T_TOP);   // TIMBER DOOR closed/open (v0.1.205 timber)
            case 34, 37: return xy(4, 0);          // LEVER base (planks)
            case 35: return xy(4, 0);              // ROSE DUST base (planks)
            case 38: return faceKind == 0 ? xy(6, 10) : xy(6, 11); // ENCHANT TABLE top / side
            case 39: return xy(13, 14);            // MAGMA
            case 40: return faceKind == 1 ? xy(3, 2) : xy(4, 0);  // BOOKSHELF side / planks
            case 42: return xy(2, 1);              // QUICKSAND
            case 44: return xy(5, 5);              // IRON GRATE
            case 45: return xy(4, 0);              // TIMBER POST
            case 48: return xy(8, 0);              // CORUNDUM CLUSTER sprite (pink gem)
            case 49: return xy(9, 6);              // CRYSTAL LAMP
            case 51: return xy(0, 4);              // SKY CLOUD
            case 52, 53: return xy(4, 0);          // VERTICAL SLAB / TIMBER STAIRS
            case 54: return xy(1, 4);              // TINY POTATO
            case 55: return xy(5, 0);              // IRON ROD BREAKER
            case 57: return xy(2, 1);              // GRAVISAND
            case 58: return xy(6, 3);              // STONE LAMP
            case 59: return faceKind == 1 ? xy(4, 1) : xy(5, 1); // HOLLOW LOG bark / rings
            case 60: return faceKind == 0 ? xy(11, 4) : xy(10, 4); // JUKEBOX top / side
            case 61: return xy(8, 4);              // TIMBER STOOL
            case 62: return xy(11, 6);             // PAPER LANTERN
            case 63: return xy(12, 7);             // GOLDEN THATCH (straw)
            case 64: return faceKind == 0 ? xy(4, 0) : xy(4, 0);  // FEEDING TROUGH top / planks
            case 65: return xy(4, 0);              // TIMBER SLAB
            case 66: return xy(1, 0);              // SLATE WALL
            case 67: return xy(4, 0);              // TIMBER FENCE (world variant)
            case 68, 71: return xy(4, 0);          // FENCE GATE closed/open
            case 69: return xy(1, 3);              // GLASS PANE
            case 70: return xy(9, 14);             // LADDER (v0.1.5 wooden rung tile)
            case 72: return xy(15, 1);            // CAMPFIRE flame sprite
            case 73: return xy(4, 0);              // SIGNPOST
            case 221: case 222: case 223: case 224: return xy(4, 0);   // TIMBER WALL SIGN (v0.1.5)
            case 82: return xy(14, 10);            // HIGHLAND LANTERN (lantern face; the 3D model takes its chain from 13,9)
            case 83: return xy(0, 10);             // COBALT ORE (blue ore)
            case 84: return xy(13, 7);             // AMETHYST ORE (purple; was the bookshelf tile)
            case 88: return faceKind == 0 ? xy(14, 2) : xy(14, 3); // TINKER STATION top / side
            case 94: return xy(4, 2);              // LUSH CAVE MOSS (mossy stone; was the pink crystal)
            case 95: return xy(8, 2);              // GLOWING CAVE LICHEN sprite (blue glow)
            case 96: return xy(0, 3);              // SULFUR STONE (yellow; was brick)
            case 97: return xy(5, 3);              // CHERRY BLOSSOM LEAVES
            case 98: return xy(3, 1);              // HIGHLAND GRAVEL (was cobblestone)
            case 99: return xy(9, 4);              // LOCH SUGAR REEDS sprite
            case 100: return MarshintineTextureFixups.HEATHER_TILE.clone(); // HEATHER: purple flower (copied from its item icon at load)
            case 101: return xy(15, 4);            // HIGHLAND BERRY BUSH sprite (was the blue glow)
            case 156: return xy(9, 13);            // SEA ICE (v0.1.5 borderless frost tile, translucent pass)
            case 157: return xy(2, 11);            // PACKED ICE
            case 158: return xy(9, 5);             // BARLEY SPROUT sprite
            case 159: return xy(11, 5);            // YOUNG BARLEY sprite
            case 160: return xy(13, 5);            // GROWING BARLEY sprite
            case 161: return xy(15, 5);            // RIPE BARLEY sprite (golden)
            case 162: return xy(14, 8);            // PINK CORAL
            case 163: return xy(1, 11);            // BLUE CORAL
            case 164: return xy(2, 10);            // YELLOW CORAL
            case 165: return xy(4, 14);            // CORAL FAN sprite
            case 166: return xy(10, 12);           // SEA GRASS sprite
            case 167: return xy(11, 12);           // KELP sprite
            case 168: return xy(1, 14);            // SEA CLAY
            case 169: return xy(2, 2);             // COAL ORE
            case 170: return xy(1, 1);             // HIGHLAND BEDROCK
            case 171: return xy(0, 1);             // COBBLESTONE
            case 179: return xy(0, 1);             // COBBLESTONE SLAB
            case 194: return xy(10, 14);           // ROSE GLASS (v0.1.5 tile painted in memory)
            case 195: return xy(11, 13);           // HIGHLAND BRICKS (v0.1.5 tile painted in memory)
            case 208: case 209: case 210: case 211: case 212: case 213: case 214:
                return faceKind == 0 ? xy(12, 11) : xy(12, 13);   // CAKE: frosted top, layered side (v0.1.5)
            case 172: return xy(4, 6);             // MOSSY COBBLESTONE
            default: return xy(1, 0);              // stone fallback (non-placeable items/drops)
        }
    }
}
