package xyz.etworks.marshintine;

import java.util.*;

/**
 * Authoritative block/item registry for Marshintine.
 *
 * <p>Existing ids 1..102 are frozen: they keep their original names, meanings and saved ids.
 * New ids start at 103 and never reuse a legacy id. All inventory slots are int[] so ids are no
 * longer limited to the signed byte range (legacy saves stored bytes and are migrated on load).</p>
 */
public final class MarshintineItemRegistry {
    private MarshintineItemRegistry() {}

    public enum Category {
        BLOCKS, BUILDING_MATERIALS, NATURAL_RESOURCES, TOOLS, WEAPONS, ARMOR, FOOD, FARMING,
        FISHING, REDSTONE, TRANSPORT, DECORATION, MACHINERY, MISCELLANEOUS
    }

    public static final int MAX_ID = 255;
    /** Highest item id above 255 (v0.1.6 items that are never blocks; 255 = none yet). Ids 245..255 stay free for blocks. */
    public static final int LAST_EXTRA = 1329;   /* v0.1.271: 1327 Tushkar, 1328 Peat Turf, 1329 Dried Peat */  /* was 1326 */   /* v0.1.269: 1324 Cheese Press, 1325 Crowdie, 1326 Crowdie and Oatcakes */  /* was 1323 */   /* v0.1.268: 1321 Butter Churn, 1322 Butter, 1323 Bannock */   /* v0.1.264: 1320 Timber Feller */   /* v0.1.263: 1319 Nest Box */   /* v0.1.261: 1318 Scarecrow */   /* v0.1.260: 1316, 1317 Watering Can */   /* v0.1.258: 1315 Rain Barrel */   /* v0.1.244: 1311 Belt Crossing */   /* v0.1.243: 1310 Bucket Elevator */   /* v0.1.242: 1309 Gleaner */   /* v0.1.241: 1308 Block Setter */   /* v0.1.240: 1307 Rock Breaker */   /* v0.1.239: 1306 Shaft Clutch */   /* v0.1.238: 1305 Chest Gauge */   /* v0.1.237: 1304 Millwright's Bench */   /* v0.1.234: 1301 Turntable; v0.1.235: 1302 Platform Stop; v0.1.236: 1303 Sorting Gate */    /* v0.1.233: 1300 Lift Winch */    /* v0.1.232: 1299 Mixing Vat */    /* v0.1.231: 1298 Screw Press */    /* v0.1.230: 1297 Bellows */     /* v0.1.229: 1292..1296 Biofuel Generator, Composter, Solar Panel, Flywheel Battery, Wind Turbine */   /* v0.1.228: 1289 Stone Grinder, 1290 Pebbles, 1291 Pebble Paving */   /* v0.1.227: 1287 Delving Frame, 1288 Spoil Vault */   /* v0.1.226: 1286 Winnowing Fan */   /* v0.1.225: 1284 Conveyor Belt, 1285 Timber Chute */   /* v0.1.224: 1283 the Bore Rig */   /* v0.1.223: 1278..1282 Highland Industry II */   /* v0.1.222: 1272..1277 Highland Industry I */   /* v0.1.218: 1271 Timber Staging */   /* v0.1.216: 1264 Wooden Mallet, 1265..1270 the saws */   /* v0.1.210: 1234 Goat Horn, 1235 Drinking Horn, 1236 Filled Drinking Horn, 1237..1263 the 27 horns */   /* v0.1.204: 1233 Festoon Lights */     /* v0.1.202: 1230..1232 leather, cobalt and astral garron armour */   /* v0.1.201: 1228 Lead, 1229 Saddle */   /* v0.1.197: 1225..1227 Command, Looping and Linked Cores */   /* v0.1.195: 1221..1222 iron and copper lanterns, 1223..1224 iron and copper chains */   /* v0.1.191: 1213..1220 croft furniture (chair, stool, table, shelf, fireplace, window box, bunting, rug) */   /* v0.1.188: 1205 Copper Kettle, 1206 Teacup, 1207..1211 teas, 1212 Croft Stove */   /* v0.1.185: 1166..1181 the Larder's crops, 1182..1187 oats, kail, leeks and Glowbells, 1188 Cooking Pot, 1189 Earthenware Plate, 1190..1199 dishes, 1200..1204 their pickled kinds */   /* v0.1.183: 1154..1159 the Loom's six tartans, 1160..1165 their carpets */   /* v0.1.182: 1136 the Drying Rack, 1137 Raw Hide, 1138 Monster Flesh, 1139..1145 jerky and dried fish, 1146..1153 their pickled kinds */   /* v0.1.181: 1059..1069 sea shale, the press, bottles, jars and crocks, 1070..1135 pickled foods */   /* v0.1.180: 998..1057 pottery, 1058 Potter's Knife */   /* v0.1.179: 934..953 wool, 954..973 carpets, 974..979 tartans, 980..985 tartan carpets, 986..991 harling, 992..997 Paint Pots */   /* v0.1.178: 920..931 Scots pine, rowan and alder (log, planks, leaves, sapling each), 932 Rowan Berries, 933 Stonecrust Log */   /* v0.1.177: 910 Smokehouse, 911 Bloomery, 912 Bog Iron, 913 Iron Bloom, 914..919 smoked food */   /* v0.1.172: 853..909 Glassworks II (copper, copper glass, doors, trapdoors, bars) */   /* v0.1.171: 778..852 Glassworks (glass, panes, slabs, bars) */   /* v0.1.170: 772..777 the first flattened blocks (MarshintineFlatBlocks) */   /* v0.1.166: 769..771 chest bands */   /* v0.1.162: 768 Mason's Hammer */   /* v0.1.161: 754..766 the coloured torches, 767 Glow Ink */   /* v0.1.160: 747 Shaped Block, 748 Mason's Chisel, 749 Fine-Point Hammer and Chisel, 750 Bit Pouch, 751 Masonry Template, 752 Mason's Bench, 753 Joiner's Bench */   /* v0.1.154: 745 Smithing Table, 746 AranTrumrr Template */   /* v0.1.153: 725 Banner, 726 Loom, 727 Banner Pattern Scroll, 728..743 the sixteen beds, 744 Dyeable Bed */   /* v0.1.151: 681..724 dyes; 662..677 candles, 678 Sea Lamp, 679 Marshstone Lamp, 680 Dyeable Candle */   /* v0.1.150: 650..661 Bees and Honey */   /* v0.1.146: 648 Waystation, 649 Warp Scroll */   /* v0.1.145: 647 Enchanted Scroll */   /* v0.1.143: 644 Writer's Table, 645 Scroll, 646 Written Scroll */   /* v0.1.142: 642 Chiseled Bookshelf, 643 Lectern */   /* v0.1.136: 641 Void Star */   /* v0.1.136: 638 MPN Sky Panel, 639 Brass Plate, 640 Station Tile */   /* v0.1.135: 637 Nexus Portal Key */   /* v0.1.131: 635 The Five Knights, 636 Clarsach */   /* v0.1.129: 634 Highland Nocturne */   /* v0.1.128: 633 Silver & Salt */   /* v0.1.127: 631..632 the Hollow's Soundscapes discs */   /* v0.1.126: 629..630 the discs from under the hill */   /* v0.1.117: 624..628 the fishing baubles */   /* v0.1.116: 600..623 The Seas Open */   /* v0.1.114: 596..599 the Sky's music discs */   /* v0.1.112: 571..595 Baubles */   /* v0.1.110: 566..569 the Harvester's set, 570 the Eloyion Wings */   /* v0.1.109: 557..565 the Sky Gardens */   /* v0.1.108: 556 Sky Forge */   /* v0.1.102: 554 Springcloud, 555 Driftcloud */   // v0.1.98: 550 Eon Marble, 551 Eon Pillar, 552 Block of Astral Gold, 553 Eon Mosaic; v0.1.97: 539 astral alloy, 540..544 astral tools, 545..548 astral armour, 549 Chunk Loader Stone; v0.1.96: 534..538 astral metal, astral gold, quantum shard, meteorite, scorched rock; v0.1.94: 526..533 the Sky's gems and blocks;   // v0.1.92: 523 enchanted book, 524 repair shard, 525 Highland Anvil; v0.1.89: 516 Twinheart, 517 heartsteel, 518..522 the heartsteel tools; v0.1.88: 515 the Heartseed; v0.1.87: 510..514 the rootwood tools; v0.1.86: 508 glimmer dust, 509 Moth Jar; v0.1.85: 506 rootheart, 507 abyss root; v0.1.83: 504 gloom membrane, 505 Abyss Lantern; v0.1.82: 498 abyssite, 499..503 the abyssite tools; v0.1.81: 497 void heart; v0.1.80: 491..495 rift tools, 496 rift anchor; v0.1.79: 489 rift shard, 490 void scar; v0.1.77: 483..487 the gloamite tools, 488 lumen moss; v0.1.76: 476..482 ember garnet, the garnet tools, ember brick; v0.1.75: 471..475 the coins of Marshintine; v0.1.74: 467..470 the Badlands' banded stone; v0.1.73: 465 Purified Water, 466 Elder Stone; v0.1.71: 453..464 pumpkins and the farm; v0.1.69: 452 Lava Bucket; v0.1.62: 451 NeroStone; v0.1.52: 448..450 the Hollow's music discs; v0.1.36: 440..447 the Hollow Cathedral's blocks; v0.1.29: 436..439 the new Hollow biomes' blocks; v0.1.21: 383..389 corundum tools and two broadswords; v0.1.22: 390..396 Old Keeps and the Hollow; v0.1.23: 397..403 the Hollow's biomes; v0.1.24: 404..422 ruins, ores and voidsilver gear; v0.1.25: 423..431 the Void Storage Network, 432..433 airship blueprint and bench; v0.1.26: 434..435 airships
    static final int LAST_EXTRA_V119 = 382;   // v0.1.13: 324..348 architecture, display and storage; v0.1.14: 349..364; v0.1.16: 365..370 discs; v0.1.18: 371..376; v0.1.19: 377..382
    /** Highest registered id of all. */
    public static int lastId() { return LAST_EXTRA > 255 ? LAST_EXTRA : MAX_ID; }

    // ---- frozen legacy ids (do not renumber; saved worlds depend on them) ----
    public static final int AIR = 0;
    public static final int HIGHLAND_GRASS = 1, VALLEY_SOIL = 2, HIGHLAND_SLATE = 3, TIMBER_LOG = 4, VALLEY_LEAVES = 5;
    public static final int LOCH_WATER = 6, ROSE_CRYSTAL = 7, ROSE_KILN = 8, WILD_ROSE = 9, TIMBER_PLANKS = 10;
    public static final int CRAFTING_TABLE = 11, STICK = 12, ROSE_TORCH = 13, STORAGE_CHEST = 14;
    public static final int WOODEN_PICKAXE = 15, STONE_PICKAXE = 16, ROSE_CRYSTAL_PICKAXE = 17;
    public static final int STONE_AXE = 18, STONE_SHOVEL = 19, STONE_SWORD = 20, WOODEN_LADDER = 21;
    public static final int TIMBER_FENCE = 22, VALLEY_SAPLING = 23, HIGHLAND_APPLE = 24, SMOOTH_STONE = 25;
    public static final int CLEAR_GLASS = 26, CHARCOAL = 27, BAKED_APPLE = 28, HIGHLAND_BED = 29, HEATHER_WOOL = 30;
    public static final int HIGHLAND_BED_HEAD = 31, HIGHLAND_SNOW = 32, TIMBER_DOOR = 33, HIGHLAND_LEVER = 34;
    public static final int ROSE_DUST = 35, TIMBER_DOOR_OPEN = 36, HIGHLAND_LEVER_ON = 37, ROSE_ENCHANTING_TABLE = 38;
    public static final int HIGHLAND_MAGMA = 39, OAK_BOOKSHELF = 40, HIGHLAND_BACKPACK = 41, BOG_QUICKSAND = 42;
    public static final int LOG_TURNER = 43, IRON_GRATE = 44, TIMBER_POST = 45, LOCH_TROUT = 46, HIGHLAND_ROAST = 47;
    public static final int CORUNDUM_CLUSTER = 48, CRYSTAL_LAMP = 49, BOTTLED_CLOUD = 50, SKY_CLOUD = 51;
    public static final int TIMBER_VERTICAL_SLAB = 52, TIMBER_STAIRS = 53, TINY_POTATO = 54, IRON_ROD_BREAKER = 55;
    public static final int ROSE_PICKARANG = 56, GRAVISAND = 57, STONE_BRICK_LAMP = 58, HOLLOW_TIMBER_LOG = 59;
    public static final int HIGHLAND_JUKEBOX = 60, TIMBER_STOOL = 61, PAPER_LANTERN = 62, GOLDEN_THATCH = 63;
    public static final int FEEDING_TROUGH = 64, TIMBER_SLAB = 65, SLATE_WALL = 66, TIMBER_FENCE_VARIANT = 67;
    public static final int TIMBER_FENCE_GATE = 68, CLEAR_GLASS_PANE = 69, TIMBER_LADDER = 70, TIMBER_FENCE_GATE_OPEN = 71;
    public static final int HIGHLAND_CAMPFIRE = 72, TIMBER_SIGNPOST = 73, HIGHLAND_LONGBOW = 74, ROSE_ARROWS = 75;
    public static final int HIGHLAND_BUCKET = 76, LOCH_WATER_BUCKET = 77, WAYFINDER_COMPASS = 78, HIGHLAND_SHEARS = 79;
    public static final int ROSE_QUARTZ_CLOCK = 80, ROSE_SPYGLASS = 81, HIGHLAND_LANTERN = 82;
    public static final int DEEP_COBALT_ORE = 83, DEEP_AMETHYST_ORE = 84, COBALT_INGOT = 85, HIGHLAND_AMETHYST = 86;
    public static final int ROSE_GOLD_INGOT = 87, TINKER_STATION = 88, COBALT_VEIN_HAMMER = 89, AMETHYST_EXCAVATOR = 90;
    public static final int ROSE_GOLD_CLEAVER = 91, INFERNAL_LOOT_BAG = 92, ROSE_GOLD_CHARM = 93, LUSH_CAVE_MOSS = 94;
    public static final int GLOWING_CAVE_LICHEN = 95, SULFUR_STONE = 96, CHERRY_BLOSSOM_LEAVES = 97, HIGHLAND_GRAVEL = 98;
    public static final int LOCH_SUGAR_REEDS = 99, HEATHER_FERN = 100, HIGHLAND_BERRY_BUSH = 101, SWEET_ROSEBERRIES = 102;

    // ---- new ids (103+) ----
    public static final int WOODEN_AXE = 103, WOODEN_SHOVEL = 104, WOODEN_SWORD = 105, WOODEN_HOE = 106;
    public static final int STONE_HOE = 107;
    public static final int IRON_PICKAXE = 108, IRON_AXE = 109, IRON_SHOVEL = 110, IRON_SWORD = 111, IRON_HOE = 112;
    public static final int GOLD_PICKAXE = 113, GOLD_AXE = 114, GOLD_SHOVEL = 115, GOLD_SWORD = 116, GOLD_HOE = 117;
    public static final int ROSE_CRYSTAL_AXE = 118, ROSE_CRYSTAL_SHOVEL = 119, ROSE_CRYSTAL_SWORD = 120, ROSE_CRYSTAL_HOE = 121;
    public static final int IRON_HELMET = 122, IRON_CHESTPLATE = 123, IRON_LEGGINGS = 124, IRON_BOOTS = 125;
    public static final int GOLD_HELMET = 126, GOLD_CHESTPLATE = 127, GOLD_LEGGINGS = 128, GOLD_BOOTS = 129;
    public static final int ROSE_CRYSTAL_HELMET = 130, ROSE_CRYSTAL_CHESTPLATE = 131, ROSE_CRYSTAL_LEGGINGS = 132, ROSE_CRYSTAL_BOOTS = 133;
    public static final int WOOL_HELMET = 134, WOOL_CHESTPLATE = 135, WOOL_LEGGINGS = 136, WOOL_BOOTS = 137;
    public static final int FLINT_AND_STEEL = 138, FISHING_ROD = 139, STRING = 140, FLINT = 141, FEATHER = 142;
    public static final int PAPER = 143, BOOK = 144, SUGAR = 145, CAKE = 146, BREAD = 147, BERRY_PIE = 148;
    public static final int BERRY_STEW = 149, BOWL = 150, TRAPDOOR = 151, PAINTING = 152, MILK_BUCKET = 153, EGG = 154, WHEAT = 155;
    // v0.1.2 blocks (append-only, ids 156+). Block ids are stored as unsigned bytes: 0..255.
    public static final int ICE = 156, PACKED_ICE = 157, BARLEY_SPROUT = 158, BARLEY_YOUNG = 159, BARLEY_GROWING = 160, BARLEY_RIPE = 161;
    public static final int CORAL_PINK = 162, CORAL_BLUE = 163, CORAL_YELLOW = 164, CORAL_FAN = 165, SEA_GRASS = 166, KELP = 167;
    public static final int CLAY = 168, COAL_ORE = 169, BEDROCK = 170, COBBLESTONE = 171, MOSSY_COBBLESTONE = 172;
    // v0.1.3 blocks (append-only): waterlogged variants of partial blocks, and the cobblestone slab
    public static final int RAW_MUTTON = 182, RAW_BEEF = 183, LEATHER = 184, GLOW_DUST = 185, ROSE_CRYSTAL_SHARD = 186;
    // v0.1.5 foods (append-only)
    public static final int HIGHLAND_PORRIDGE = 187, ROAST_MUTTON = 188, ROAST_BEEF = 189, RAW_POULTRY = 190, ROAST_POULTRY = 191,
            COOKED_TROUT = 192, FRIED_EGG = 193;
    // v0.1.5 Phase B (append-only): kiln products, runestones, boat and diving gear
    public static final int ROSE_GLASS = 194, HIGHLAND_BRICKS = 195, SULFUR_CRYSTAL = 196, BLANK_RUNESTONE = 197,
            RUNE_LOCH_LUNG = 198, RUNE_CRAG_CLIMBER = 199, RUNE_SHEPHERDS_CHARM = 200, RUNE_FEATHER_FALL = 201,
            WOODEN_CURRACH = 202, REED_SNORKEL = 203, DIVING_HELM = 204;
    // v0.1.5 Phase C (append-only): map, books, cake block (208 = 7 slices left ... 214 = 1 slice left)
    public static final int PARCHMENT_MAP = 205, BOOK_AND_QUILL = 206, SIGNED_JOURNAL = 207, CAKE_BLOCK = 208, CAKE_BLOCK_LAST = 214;
    // v0.1.5 Phase D (append-only): bones, dyes, venison, wall signs (221 N, 222 S, 223 W, 224 E wall)
    public static final int BONE = 215, HEATHER_DYE = 216, BERRY_DYE = 217, SULFUR_DYE = 218, RAW_VENISON = 219, ROAST_VENISON = 220,
            WALL_SIGN_N = 221, WALL_SIGN_E = 224;
    public static final int WL_TIMBER_SLAB = 173, WL_TIMBER_FENCE = 174, WL_LANTERN = 175, WL_TIMBER_STAIRS = 176,
            WL_VERTICAL_SLAB = 177, WL_FENCE_GATE = 178, COBBLESTONE_SLAB = 179, WL_COBBLESTONE_SLAB = 180, WL_SLATE_WALL = 181;

    public static final class ItemDef {
        public final int id;
        public final String key, displayName, toolClass, containerBehavior, miningRequirement, acquisitionSource, creativeCategory;
        public final Category category;
        public final int maxStack, durability, toolTier, fuelTicks, atlasTx, atlasTy, placeableBlockId;
        public final float miningEfficiency, attackDamage, armorProtection, foodRestore;
        public final boolean block, survivalObtainable;
        public final int blockDropId, blockDropMin, blockDropMax;
        /** State a placed block starts in (v0.1.6). */
        public final int placeMeta;

        private ItemDef(Builder b) {
            id = b.id; key = b.key; displayName = b.name; category = b.category;
            maxStack = b.maxStack; durability = b.durability; toolClass = b.toolClass; toolTier = b.toolTier;
            miningEfficiency = b.miningEfficiency; attackDamage = b.attackDamage; armorProtection = b.armorProtection;
            foodRestore = b.foodRestore; fuelTicks = b.fuelTicks;
            int[] slot = MarshintineAtlasMap.itemSlot(id);
            atlasTx = slot[0]; atlasTy = slot[1];
            placeableBlockId = b.placeableBlockId; containerBehavior = b.containerBehavior; placeMeta = b.placeMeta;
            miningRequirement = b.miningRequirement; blockDropId = b.blockDropId;
            blockDropMin = b.blockDropMin; blockDropMax = b.blockDropMax; block = b.block;
            acquisitionSource = b.acquisitionSource; creativeCategory = b.creativeCategory;
            survivalObtainable = b.survivalObtainable;
        }

        public boolean isTool() { return toolClass != null && !toolClass.isEmpty() && !"NONE".equals(toolClass); }
        public boolean isArmor() { return armorProtection > 0f; }
        public boolean isEdible() { return foodRestore > 0f; }
        public boolean fuel() { return fuelTicks > 0; }
        public String tooltip() {
            StringBuilder sb = new StringBuilder(displayName);
            if (isTool() || durability > 0) sb.append(" [").append(Math.max(0, durability)).append(" dur]");
            if (isArmor()) sb.append(" [+").append((int) armorProtection).append(" armor]");
            if (isEdible()) sb.append(" [+").append((int) foodRestore).append(" food]");
            return sb.toString();
        }
        @Override public String toString() { return id + ":" + key + " (" + displayName + ")"; }
    }

    private static final class Builder {
        final int id; final String key, name; final Category category;
        int maxStack = 64, durability = 0, toolTier = 0, fuelTicks = 0, placeableBlockId = 0;
        float miningEfficiency = 1f, attackDamage = 1f, armorProtection = 0f, foodRestore = 0f;
        String toolClass = "", containerBehavior = "NONE", miningRequirement = "NONE";
        String acquisitionSource = "UNOBTAINABLE", creativeCategory = "MISCELLANEOUS";
        boolean block = false, survivalObtainable = true;
        int blockDropId = 0, blockDropMin = 1, blockDropMax = 1;
        Builder(int id, String key, String name, Category category) { this.id = id; this.key = key; this.name = name; this.category = category; }
        Builder stack(int v) { maxStack = v; return this; }
        Builder dur(int v) { durability = v; return this; }
        Builder tool(String cls, int tier, float eff, float attack) { toolClass = cls; toolTier = tier; miningEfficiency = eff; attackDamage = attack; maxStack = 1; return this; }
        Builder armor(float p) { armorProtection = p; maxStack = 1; toolClass = "ARMOR"; return this; }
        Builder food(float f) { foodRestore = f; return this; }
        Builder fuel(int ticks) { fuelTicks = ticks; return this; }
        Builder place(int blockId) { placeableBlockId = blockId; block = true; return this; }
        int placeMeta = 0;
        /** Places its block with this state (v0.1.6 items above 255, e.g. the wooden button). */
        Builder placeMeta(int m) { placeMeta = m; return this; }
        Builder container(String c) { containerBehavior = c; return this; }
        Builder mineReq(String req) { miningRequirement = req; return this; }
        Builder blockDrop(int dropId, int min, int max) { blockDropId = dropId; blockDropMin = min; blockDropMax = max; return this; }
        Builder blockDrop(int dropId) { return blockDrop(dropId, 1, 1); }
        Builder source(String s) { acquisitionSource = s; return this; }
        Builder creative(String c) { creativeCategory = c; return this; }
        Builder noSurvival() { survivalObtainable = false; return this; }
    }

    private static final Map<Integer, ItemDef> BY_ID = new LinkedHashMap<>();
    private static final Map<String, ItemDef> BY_KEY = new LinkedHashMap<>();

    private static Builder block(int id, String key, String name, Category cat, String source) {
        return new Builder(id, key, name, cat).place(id).blockDrop(id).source(source).creative(cat == Category.NATURAL_RESOURCES ? "NATURAL BLOCKS" : "BUILDING BLOCKS");
    }
    private static Builder item(int id, String key, String name, Category cat, String source, String creative) {
        return new Builder(id, key, name, cat).source(source).creative(creative);
    }
    private static void add(Builder b) {
        ItemDef d = new ItemDef(b);
        if (d.id <= 0 || d.id >= DYNAMIC_FIRST) throw new IllegalStateException("Invalid id " + d.id);   /* v0.1.180 built-ins to DYNAMIC_FIRST - 1 */
        if (d.id > 255 && d.block && d.placeableBlockId > 255 && !(d.placeableBlockId == d.id && MarshintineFlatBlocks.isFlat(d.id))) throw new IllegalStateException("Items above 255 can only place blocks 1..255 or their own flattened block: " + d.id);   // v0.1.170
        if (BY_ID.containsKey(d.id)) throw new IllegalStateException("Duplicate item id " + d.id);
        if (BY_KEY.containsKey(d.key)) throw new IllegalStateException("Duplicate item key " + d.key);
        if (d.id <= MarshintineAtlasMap.EXT_MAX && (d.atlasTx < 0 || d.atlasTx > 15 || d.atlasTy < 0 || d.atlasTy > MarshintineAtlasMap.ROWS - 1)) throw new IllegalStateException("Bad atlas slot for " + d.id);
        BY_ID.put(d.id, d); BY_KEY.put(d.key, d);
    }

    static {
        // ---------------- legacy blocks 1..102 (ids and meanings frozen) ----------------
        add(block(1, "highland_grass", "HIGHLAND GRASS", Category.BLOCKS, "Natural worldgen (Highland Meadows / Old Valley)").fuel(100));
        add(block(2, "valley_soil", "VALLEY SOIL", Category.BLOCKS, "Natural worldgen; tilled by Highland Slate shovel").fuel(100));
        add(block(3, "highland_slate", "HIGHLAND SLATE", Category.BLOCKS, "Mine Highland Slate outcrops; drops itself (cobblestone-equivalent)").mineReq("PICKAXE"));
        add(block(4, "timber_log", "TIMBER LOG", Category.NATURAL_RESOURCES, "Chop Valley Trees; drops itself").fuel(300).mineReq("AXE"));
        add(block(5, "valley_leaves", "VALLEY LEAVES", Category.NATURAL_RESOURCES, "Valley Trees; sapling/apple/stick drops").fuel(100));
        add(block(6, "loch_water", "LOCH WATER", Category.NATURAL_RESOURCES, "Lochs and rivers (collect with Highland Bucket)").blockDrop(0, 0, 0).noSurvival());
        add(block(7, "rose_crystal", "ROSE CRYSTAL", Category.NATURAL_RESOURCES, "Mine Rose Crystal clusters (fortune applies)").mineReq("PICKAXE_T2").fuel(1600));
        add(block(8, "rose_kiln", "ROSE KILN", Category.MACHINERY, "Craft: 8 Highland Slate ring (classic furnace layout)").container("FURNACE").creative("MACHINERY"));
        add(block(9, "wild_rose", "WILD ROSE", Category.NATURAL_RESOURCES, "Highland Meadows flora; shears or harvest"));
        add(block(10, "timber_planks", "TIMBER PLANKS", Category.BUILDING_MATERIALS, "Craft from 1 Timber Log").fuel(300));
        add(block(11, "crafting_table", "CRAFTING TABLE", Category.MACHINERY, "Craft: 4 Timber Planks (2x2)").container("CRAFTING_TABLE").creative("MACHINERY"));
        add(item(12, "stick", "STICK", Category.BUILDING_MATERIALS, "Craft: 2 Timber Planks stacked -> 4 sticks", "MATERIALS").fuel(100));
        add(block(13, "rose_torch", "ROSE TORCH", Category.DECORATION, "Craft: Rose Crystal over Stick").creative("DECORATION"));
        add(block(14, "storage_chest", "STORAGE CHEST", Category.MACHINERY, "Craft: 8 Timber Planks ring").container("CHEST").creative("MACHINERY"));
        add(new Builder(21, "wooden_ladder", "WOODEN LADDER", Category.DECORATION).place(21).blockDrop(21).source("Craft: 7 sticks (classic ladder)").creative("DECORATION"));
        add(block(22, "timber_fence", "TIMBER FENCE", Category.DECORATION, "Craft: 4 planks + 2 sticks -> 3 fences").fuel(300));
        add(new Builder(23, "valley_sapling", "VALLEY SAPLING", Category.NATURAL_RESOURCES).place(23).blockDrop(23).fuel(100).source("Valley Leaves drop / tree growth"));
        add(new Builder(24, "highland_apple", "HIGHLAND APPLE", Category.FOOD).food(4).source("Valley Leaves / Highland Orchard").creative("FOOD"));
        add(block(25, "smooth_stone", "SMOOTH STONE", Category.BUILDING_MATERIALS, "Smelt Highland Slate in Rose Kiln").mineReq("PICKAXE"));
        add(block(26, "clear_glass", "CLEAR GLASS", Category.BUILDING_MATERIALS, "Smelt Valley Soil in Rose Kiln"));
        add(item(27, "charcoal", "CHARCOAL", Category.NATURAL_RESOURCES, "Smelt Timber Log in Rose Kiln", "MATERIALS").fuel(1600));
        add(item(28, "baked_apple", "BAKED APPLE", Category.FOOD, "Smelt Highland Apple in Rose Kiln", "FOOD").food(6));
        add(new Builder(29, "highland_bed", "HIGHLAND BED", Category.DECORATION).place(29).blockDrop(29).stack(1).source("Craft: 3 Heather Wool over 3 Timber Planks").creative("DECORATION"));
        add(block(30, "heather_wool", "HEATHER WOOL", Category.BUILDING_MATERIALS, "Shear Highland Baa; also craftable from sticks").fuel(100));
        add(new Builder(31, "highland_bed_head", "HIGHLAND BED HEAD", Category.DECORATION).place(31).blockDrop(29).noSurvival().source("Technical upper bed half; drops Highland Bed"));
        add(block(32, "highland_snow", "HIGHLAND SNOW", Category.NATURAL_RESOURCES, "Highland snowfall / mountain tops"));
        add(new Builder(33, "timber_door", "TIMBER DOOR", Category.DECORATION).place(33).blockDrop(33).stack(16).source("Craft: 6 planks (2x3) -> 3 doors").creative("DECORATION"));
        add(new Builder(34, "highland_lever", "HIGHLAND LEVER", Category.REDSTONE).place(34).blockDrop(34).source("Craft: Stick over Highland Slate").creative("REDSTONE"));
        add(item(35, "rose_dust", "ROSE DUST", Category.REDSTONE, "Craft: 1 Rose Crystal -> 4 Rose Dust (redstone-equivalent)", "REDSTONE"));
        add(new Builder(36, "timber_door_open", "TIMBER DOOR (OPEN)", Category.DECORATION).place(36).blockDrop(33).noSurvival().source("Technical open door state; drops Timber Door"));
        add(new Builder(37, "highland_lever_on", "HIGHLAND LEVER (ON)", Category.REDSTONE).place(37).blockDrop(34).noSurvival().source("Technical powered lever state; drops Highland Lever"));
        add(new Builder(38, "rose_enchanting_table", "ROSE ENCHANTING TABLE", Category.MACHINERY).place(38).blockDrop(38).source("Craft: Rose Crystal + Highland Slate + Smooth Stone").container("ENCHANT").creative("MACHINERY"));
        add(block(39, "highland_magma", "HIGHLAND MAGMA", Category.NATURAL_RESOURCES, "Deep Highland magma pockets (Rose Kiln heat source)"));
        add(new Builder(40, "oak_bookshelf", "OAK BOOKSHELF", Category.DECORATION).place(40).blockDrop(40).fuel(300).source("Craft: planks + 3 books").creative("DECORATION"));
        add(item(41, "highland_backpack", "HIGHLAND BACKPACK", Category.TRANSPORT, "Craft: wool/chest/planks", "TOOLS").container("BACKPACK").stack(1));
        add(block(42, "bog_quicksand", "BOG QUICKSAND", Category.NATURAL_RESOURCES, "Bog worldgen"));
        add(item(43, "log_turner", "LOG TURNER", Category.TOOLS, "Craft: stick + Highland Slate", "TOOLS").stack(1));
        add(block(44, "iron_grate", "IRON GRATE", Category.DECORATION, "Legacy craft: 3 Highland Slate columns -> 4 grates"));
        add(block(45, "timber_post", "TIMBER POST", Category.DECORATION, "Craft: 2 planks vertical").fuel(300));
        add(item(46, "loch_trout", "LOCH TROUT", Category.FISHING, "Fish in Loch Water with Stick / Fishing Rod", "FOOD").food(3));
        add(item(47, "highland_roast", "HIGHLAND ROAST", Category.FOOD, "Cook trout/berries/apple at Campfire or Rose Kiln; grain dishes", "FOOD").food(8));
        add(block(48, "corundum_cluster", "CORUNDUM CLUSTER", Category.NATURAL_RESOURCES, "Crystal cave worldgen"));
        add(block(49, "crystal_lamp", "CRYSTAL LAMP", Category.DECORATION, "Legacy craft: wool ring + chest -> lamp"));
        add(item(50, "bottled_cloud", "BOTTLED CLOUD", Category.DECORATION, "Infernal Loot Bag / shrine loot", "TOOLS").stack(16));
        add(block(51, "sky_cloud", "SKY CLOUD", Category.BUILDING_MATERIALS, "Release Bottled Cloud"));
        add(block(52, "timber_vertical_slab", "TIMBER VERTICAL SLAB", Category.DECORATION, "Craft: 3 planks vertical -> 6 vertical slabs").fuel(300));
        add(block(53, "timber_stairs", "TIMBER STAIRS", Category.DECORATION, "Craft: 6 planks stair pattern -> 4 stairs").fuel(300));
        add(block(54, "tiny_potato", "TINY POTATO", Category.NATURAL_RESOURCES, "Highland meadows forage/worldgen"));
        add(block(55, "iron_rod_breaker", "IRON ROD BREAKER", Category.REDSTONE, "Craft: 3 planks + 3 sticks? legacy technical block; found in ruins"));
        add(item(56, "rose_pickarang", "ROSE PICKARANG", Category.TOOLS, "Craft: Rose Crystal boomerang pick", "TOOLS").dur(320).stack(1));
        add(block(57, "gravisand", "GRAVISAND", Category.NATURAL_RESOURCES, "Loch shores; falls when unsupported"));
        add(block(58, "stone_brick_lamp", "STONE BRICK LAMP", Category.DECORATION, "Craft: 8 smooth stone + rose crystal"));
        add(block(59, "hollow_timber_log", "HOLLOW TIMBER LOG", Category.NATURAL_RESOURCES, "Old Valley hollow trees").fuel(300));
        add(block(60, "highland_jukebox", "HIGHLAND JUKEBOX", Category.DECORATION, "Legacy craft: planks + Rose Crystal"));
        add(block(61, "timber_stool", "TIMBER STOOL", Category.DECORATION, "Craft: planks + sticks").fuel(300));
        add(block(62, "paper_lantern", "PAPER LANTERN", Category.DECORATION, "Craft: paper + Rose Torch"));
        add(block(63, "golden_thatch", "GOLDEN THATCH", Category.BUILDING_MATERIALS, "Highland grain fields / thatching (craft from Wheat)").fuel(300));
        add(block(64, "feeding_trough", "FEEDING TROUGH", Category.MACHINERY, "Craft: planks + sticks").fuel(300));
        add(block(65, "timber_slab", "TIMBER SLAB", Category.DECORATION, "Craft: 3 planks horizontal -> 6 slabs").fuel(300));
        add(block(66, "slate_wall", "SLATE WALL", Category.DECORATION, "Craft: 6 Highland Slate -> 6 slate walls"));
        add(block(67, "timber_fence_variant", "TIMBER FENCE", Category.DECORATION, "Fence placement variant / crafted from Timber Fence").fuel(300));
        add(new Builder(68, "timber_fence_gate", "TIMBER FENCE GATE", Category.DECORATION).place(68).blockDrop(68).fuel(300).source("Craft: 4 sticks + 2 planks -> fence gate"));
        add(block(69, "clear_glass_pane", "CLEAR GLASS PANE", Category.DECORATION, "Craft: 6 Clear Glass -> 16 panes"));
        add(new Builder(70, "timber_ladder", "TIMBER LADDER", Category.DECORATION).place(70).blockDrop(70).fuel(300).source("Craft: 4 sticks -> Timber Ladder"));
        add(new Builder(71, "timber_fence_gate_open", "TIMBER FENCE GATE (OPEN)", Category.DECORATION).place(71).blockDrop(68).noSurvival().source("Technical open gate state; drops Timber Fence Gate"));
        add(block(72, "highland_campfire", "HIGHLAND CAMPFIRE", Category.MACHINERY, "Craft: sticks + Rose Crystal + logs").fuel(300));
        add(new Builder(73, "timber_signpost", "TIMBER SIGNPOST", Category.DECORATION).place(73).blockDrop(73).stack(16).fuel(300).source("Craft: 6 planks + stick -> 3 signs").creative("DECORATION"));
        add(item(74, "highland_longbow", "HIGHLAND LONGBOW", Category.WEAPONS, "Craft: sticks + string/wool", "COMBAT").dur(384).tool("BOW", 0, 1f, 1f));
        add(item(75, "rose_arrows", "ROSE ARROWS", Category.WEAPONS, "Craft: Rose Crystal + Stick (+ wool/feather)", "COMBAT"));
        add(item(76, "highland_bucket", "HIGHLAND BUCKET", Category.TOOLS, "Craft: 3 Cobalt Ingots (V)", "TOOLS").stack(16));
        add(item(77, "loch_water_bucket", "LOCH WATER BUCKET", Category.TOOLS, "Fill Highland Bucket at Loch Water", "TOOLS").stack(16));
        add(item(78, "wayfinder_compass", "WAYFINDER COMPASS", Category.TOOLS, "Craft: 4 Cobalt Ingots + Rose Dust cross", "TOOLS").stack(1));
        add(item(79, "highland_shears", "HIGHLAND SHEARS", Category.TOOLS, "Craft: 2 Cobalt Ingots diagonal", "TOOLS").dur(238).stack(1));
        add(item(80, "rose_quartz_clock", "ROSE QUARTZ CLOCK", Category.TOOLS, "Craft: 4 Rose Gold Ingots + Rose Dust cross", "TOOLS").stack(1));
        add(item(81, "rose_spyglass", "ROSE SPYGLASS", Category.TOOLS, "Craft: 2 Rose Crystal + 2 Cobalt Ingots", "TOOLS").stack(1));
        add(new Builder(82, "highland_lantern", "HIGHLAND LANTERN", Category.DECORATION).place(82).blockDrop(82).source("Legacy craft: smooth stone ring + Rose Torch").creative("DECORATION"));
        add(block(83, "deep_cobalt_ore", "DEEP COBALT ORE", Category.NATURAL_RESOURCES, "Deep caves; mine and smelt into Cobalt Ingot").mineReq("PICKAXE_T1"));
        add(block(84, "deep_amethyst_ore", "DEEP AMETHYST ORE", Category.NATURAL_RESOURCES, "Deep caves; drops Highland Amethyst").blockDrop(86, 1, 1).mineReq("PICKAXE_T1"));
        add(item(85, "cobalt_ingot", "COBALT INGOT", Category.BUILDING_MATERIALS, "Smelt Deep Cobalt Ore (iron-tier smithing metal)", "MATERIALS"));
        add(item(86, "highland_amethyst", "HIGHLAND AMETHYST", Category.NATURAL_RESOURCES, "Mine Deep Amethyst Ore / smelt", "MATERIALS"));
        add(item(87, "rose_gold_ingot", "ROSE GOLD INGOT", Category.BUILDING_MATERIALS, "Smelt Rose Crystal in Rose Kiln (gold-tier smithing metal)", "MATERIALS"));
        add(new Builder(88, "tinker_station", "TINKER STATION", Category.MACHINERY).place(88).blockDrop(88).source("Craft: Cobalt/Planks/Sticks").container("TINKER").creative("MACHINERY"));
        add(item(89, "cobalt_vein_hammer", "COBALT VEIN HAMMER", Category.TOOLS, "Tinker Station: Cobalt/Rose Crystal head + binding + handle", "TOOLS").dur(850).stack(1));
        add(item(90, "amethyst_excavator", "AMETHYST EXCAVATOR", Category.TOOLS, "Tinker Station: Amethyst head + binding + handle", "TOOLS").dur(850).stack(1));
        add(item(91, "rose_gold_cleaver", "ROSE GOLD CLEAVER", Category.WEAPONS, "Tinker Station: Rose Gold head + binding + handle", "COMBAT").dur(850).stack(1));
        add(item(92, "infernal_loot_bag", "INFERNAL LOOT BAG", Category.MISCELLANEOUS, "Boss / shrine chest loot", "MISCELLANEOUS").stack(16));
        add(item(93, "rose_gold_charm", "ROSE GOLD CHARM", Category.MISCELLANEOUS, "Infernal Loot Bag / geode loot", "MISCELLANEOUS").stack(1));
        add(block(94, "lush_cave_moss", "LUSH CAVE MOSS", Category.NATURAL_RESOURCES, "Lush caves; smelts to Highland Grass").fuel(100));
        add(block(95, "glowing_cave_lichen", "GLOWING CAVE LICHEN", Category.NATURAL_RESOURCES, "Cave ceilings"));
        add(block(96, "sulfur_stone", "SULFUR STONE", Category.NATURAL_RESOURCES, "Volcanic / bog vents; fertilizer and fuel"));
        add(block(97, "cherry_blossom_leaves", "CHERRY BLOSSOM LEAVES", Category.NATURAL_RESOURCES, "Cherry groves; boat building").fuel(100));
        add(block(98, "highland_gravel", "HIGHLAND GRAVEL", Category.NATURAL_RESOURCES, "Riverbeds; drops gravel and chance of flint; smelts to Slate Wall"));
        add(block(99, "loch_sugar_reeds", "LOCH SUGAR REEDS", Category.FARMING, "Loch shorelines; harvest for sugar, paper and reeds").fuel(100));
        add(block(100, "heather_fern", "HEATHER FERN", Category.FARMING, "Highland meadows and crop plots"));
        add(block(101, "highland_berry_bush", "HIGHLAND BERRY BUSH", Category.FARMING, "Ripe berry bushes; harvest Sweet Roseberries"));
        add(item(102, "sweet_roseberries", "SWEET ROSEBERRIES", Category.FOOD, "Berry bushes / Roseberry farming", "FOOD").food(2));

        // ---------------- classic tools (wood / stone / cobalt=iron / rose gold=gold / rose crystal) ----------------
        add(item(15, "wooden_pickaxe", "WOODEN PICKAXE", Category.TOOLS, "Craft: 3 planks + 2 sticks", "TOOLS").dur(60).tool("PICKAXE", 1, 2.0f, 2f));
        add(item(16, "stone_pickaxe", "STONE PICKAXE", Category.TOOLS, "Craft: 3 Highland Slate + 2 sticks", "TOOLS").dur(156).tool("PICKAXE", 2, 4.0f, 3f));
        add(item(17, "rose_crystal_pickaxe", "ROSE CRYSTAL PICKAXE", Category.TOOLS, "Craft: 3 Rose Crystal + 2 sticks", "TOOLS").dur(512).tool("PICKAXE", 4, 8.0f, 4f));
        add(item(18, "stone_axe", "STONE AXE", Category.TOOLS, "Craft: 3 Highland Slate + 2 sticks", "TOOLS").dur(156).tool("AXE", 2, 4.0f, 4f));
        add(item(19, "stone_shovel", "STONE SHOVEL", Category.TOOLS, "Craft: 1 Highland Slate + 2 sticks", "TOOLS").dur(156).tool("SHOVEL", 2, 4.0f, 2f));
        add(item(20, "stone_sword", "STONE SWORD", Category.WEAPONS, "Craft: 2 Highland Slate + 1 stick", "COMBAT").dur(156).tool("SWORD", 2, 1.5f, 5f));
        add(item(103, "wooden_axe", "WOODEN AXE", Category.TOOLS, "Craft: 3 planks + 2 sticks", "TOOLS").dur(60).tool("AXE", 1, 2.0f, 3f));
        add(item(104, "wooden_shovel", "WOODEN SHOVEL", Category.TOOLS, "Craft: 1 plank + 2 sticks", "TOOLS").dur(60).tool("SHOVEL", 1, 2.0f, 1.5f));
        add(item(105, "wooden_sword", "WOODEN SWORD", Category.WEAPONS, "Craft: 2 planks + 1 stick", "COMBAT").dur(60).tool("SWORD", 1, 1.5f, 4f));
        add(item(106, "wooden_hoe", "WOODEN HOE", Category.TOOLS, "Craft: 2 planks + 2 sticks", "TOOLS").dur(60).tool("HOE", 1, 2.0f, 1f));
        add(item(107, "stone_hoe", "STONE HOE", Category.TOOLS, "Craft: 2 Highland Slate + 2 sticks", "TOOLS").dur(156).tool("HOE", 2, 4.0f, 1f));
        add(item(108, "iron_pickaxe", "IRON PICKAXE", Category.TOOLS, "Craft: 3 Cobalt Ingots (iron-tier) + 2 sticks", "TOOLS").dur(251).tool("PICKAXE", 3, 6.0f, 3f));
        add(item(109, "iron_axe", "IRON AXE", Category.TOOLS, "Craft: 3 Cobalt Ingots + 2 sticks", "TOOLS").dur(251).tool("AXE", 3, 6.0f, 5f));
        add(item(110, "iron_shovel", "IRON SHOVEL", Category.TOOLS, "Craft: 1 Cobalt Ingot + 2 sticks", "TOOLS").dur(251).tool("SHOVEL", 3, 6.0f, 2.5f));
        add(item(111, "iron_sword", "IRON SWORD", Category.WEAPONS, "Craft: 2 Cobalt Ingots + 1 stick", "COMBAT").dur(251).tool("SWORD", 3, 1.5f, 6f));
        add(item(112, "iron_hoe", "IRON HOE", Category.TOOLS, "Craft: 2 Cobalt Ingots + 2 sticks", "TOOLS").dur(251).tool("HOE", 3, 6.0f, 1f));
        add(item(113, "gold_pickaxe", "GOLD PICKAXE", Category.TOOLS, "Craft: 3 Rose Gold Ingots (gold-tier) + 2 sticks", "TOOLS").dur(33).tool("PICKAXE", 3, 12.0f, 2f));
        add(item(114, "gold_axe", "GOLD AXE", Category.TOOLS, "Craft: 3 Rose Gold Ingots + 2 sticks", "TOOLS").dur(33).tool("AXE", 3, 12.0f, 3f));
        add(item(115, "gold_shovel", "GOLD SHOVEL", Category.TOOLS, "Craft: 1 Rose Gold Ingot + 2 sticks", "TOOLS").dur(33).tool("SHOVEL", 3, 12.0f, 1.5f));
        add(item(116, "gold_sword", "GOLD SWORD", Category.WEAPONS, "Craft: 2 Rose Gold Ingots + 1 stick", "COMBAT").dur(33).tool("SWORD", 3, 1.5f, 4f));
        add(item(117, "gold_hoe", "GOLD HOE", Category.TOOLS, "Craft: 2 Rose Gold Ingots + 2 sticks", "TOOLS").dur(33).tool("HOE", 3, 12.0f, 1f));
        add(item(118, "rose_crystal_axe", "ROSE CRYSTAL AXE", Category.TOOLS, "Craft: 3 Rose Crystal + 2 sticks", "TOOLS").dur(512).tool("AXE", 4, 8.0f, 6f));
        add(item(119, "rose_crystal_shovel", "ROSE CRYSTAL SHOVEL", Category.TOOLS, "Craft: 1 Rose Crystal + 2 sticks", "TOOLS").dur(512).tool("SHOVEL", 4, 8.0f, 3f));
        add(item(120, "rose_crystal_sword", "ROSE CRYSTAL SWORD", Category.WEAPONS, "Craft: 2 Rose Crystal + 1 stick", "COMBAT").dur(512).tool("SWORD", 4, 1.5f, 7f));
        add(item(121, "rose_crystal_hoe", "ROSE CRYSTAL HOE", Category.TOOLS, "Craft: 2 Rose Crystal + 2 sticks", "TOOLS").dur(512).tool("HOE", 4, 8.0f, 1f));

        // ---------------- armor ----------------
        armorSet(122, "iron", "IRON", 85, 2f, 6f, 5f, 2f);
        armorSet(126, "gold", "GOLD", 87, 2f, 5f, 3f, 1f);
        armorSet(130, "rose_crystal", "ROSE CRYSTAL", 7, 3f, 8f, 6f, 3f);
        armorSet(134, "wool", "HIGHLAND WOOL", 30, 1f, 3f, 2f, 1f);

        // ---------------- utility, ingredients and food ----------------
        add(item(138, "flint_and_steel", "FLINT AND STEEL", Category.TOOLS, "Craft: Cobalt Ingot + Flint (shapeless)", "TOOLS").dur(64).stack(1));
        add(item(139, "fishing_rod", "FISHING ROD", Category.FISHING, "Craft: 3 sticks diagonal + 2 string", "TOOLS").dur(64).stack(1).tool("ROD", 0, 1f, 1f));
        add(item(140, "string", "STRING", Category.BUILDING_MATERIALS, "Craft from Heather Wool / Highland Baa", "MATERIALS"));
        add(item(141, "flint", "FLINT", Category.NATURAL_RESOURCES, "Chance drop from Highland Gravel", "MATERIALS"));
        add(item(142, "feather", "FEATHER", Category.NATURAL_RESOURCES, "Highland chickens / nesting", "MATERIALS"));
        add(item(143, "paper", "PAPER", Category.BUILDING_MATERIALS, "Craft: 3 Loch Sugar Reeds -> 3 paper", "MATERIALS"));
        add(item(144, "book", "BOOK", Category.BUILDING_MATERIALS, "Craft: 3 Paper vertical (no leather)", "MATERIALS"));
        add(item(145, "sugar", "SUGAR", Category.FOOD, "Craft from Loch Sugar Reeds", "FOOD").food(1));
        add(item(146, "cake", "CAKE", Category.FOOD, "Craft: 3 Milk Buckets / Sugar or Berries, Egg, Sugar or Berries / 3 Wheat; place it and eat a slice at a time", "FOOD"));
        add(item(147, "bread", "BARLEY BREAD", Category.FOOD, "Craft: 3 Wheat horizontal", "FOOD").food(5));
        add(item(148, "berry_pie", "HIGHLAND BERRY PIE", Category.FOOD, "Craft: 3 Sweet Roseberries + Sugar + Wheat", "FOOD").food(7));
        add(item(149, "berry_stew", "ROSEBERRY STEW", Category.FOOD, "Craft: Bowl + 2 Sweet Roseberries + Milk Bucket", "FOOD").food(8));
        add(item(150, "bowl", "BOWL", Category.DECORATION, "Craft: 3 planks in a V -> 4 bowls", "MATERIALS"));
        add(item(151, "trapdoor", "TRAPDOOR", Category.DECORATION, "Craft: 6 planks (3x2) -> 2 trapdoors", "DECORATION").stack(64).place(243));
        add(item(152, "painting", "PAINTING", Category.DECORATION, "Craft: 8 sticks + 1 Heather Wool", "DECORATION").stack(16));
        add(item(153, "milk_bucket", "MILK BUCKET", Category.FOOD, "Milk a Highland Coo using a Highland Bucket; crafting remainder returns the bucket", "FOOD").stack(16).container("BUCKET"));
        add(item(154, "egg", "EGG", Category.FARMING, "Highland chickens lay eggs", "FOOD").stack(16));
        add(item(155, "wheat", "HIGHLAND WHEAT", Category.FARMING, "Harvest mature grain crops (Barley/Oats/Rye/Quinoa)", "FARMING"));

        // ---------------- v0.1.2 blocks 156..172 (oceans, crops, underground) ----------------
        add(block(156, "ice", "SEA ICE", Category.NATURAL_RESOURCES, "Frozen seas and iceberg shells; see-through"));
        add(block(157, "packed_ice", "PACKED ICE", Category.NATURAL_RESOURCES, "Iceberg cores"));
        add(block(158, "barley_sprout", "BARLEY SPROUT", Category.FARMING, "Barley crop, stage 1").blockDrop(100).noSurvival());
        add(block(159, "barley_young", "YOUNG BARLEY", Category.FARMING, "Barley crop, stage 2").blockDrop(100).noSurvival());
        add(block(160, "barley_growing", "GROWING BARLEY", Category.FARMING, "Barley crop, stage 3").blockDrop(100).noSurvival());
        add(block(161, "barley_ripe", "RIPE BARLEY", Category.FARMING, "Ripe barley crop and wild barley patches; harvest for Highland Wheat").blockDrop(155, 1, 2));
        add(block(162, "coral_pink", "PINK CORAL", Category.NATURAL_RESOURCES, "Coral Sea reefs"));
        add(block(163, "coral_blue", "BLUE CORAL", Category.NATURAL_RESOURCES, "Coral Sea reefs"));
        add(block(164, "coral_yellow", "YELLOW CORAL", Category.NATURAL_RESOURCES, "Coral Sea reefs"));
        add(block(165, "coral_fan", "CORAL FAN", Category.DECORATION, "Coral Sea reef tops; grows underwater"));
        add(block(166, "sea_grass", "SEA GRASS", Category.NATURAL_RESOURCES, "Temperate and tropical sea floors").blockDrop(0, 0, 0));
        add(block(167, "kelp", "KELP", Category.NATURAL_RESOURCES, "Kelp columns in temperate and tropical seas").fuel(100));
        add(block(168, "clay", "SEA CLAY", Category.NATURAL_RESOURCES, "Patches on temperate sea floors and lake beds").mineReq("SHOVEL"));
        add(block(169, "coal_ore", "COAL ORE", Category.NATURAL_RESOURCES, "Common ore; drops Charcoal").blockDrop(27, 1, 2).mineReq("PICKAXE"));
        add(block(170, "bedrock", "HIGHLAND BEDROCK", Category.BLOCKS, "World floor at Y -2300; unbreakable").blockDrop(0, 0, 0).noSurvival().mineReq("UNBREAKABLE"));
        add(block(171, "cobblestone", "COBBLESTONE", Category.BLOCKS, "Dungeons and sea temple ruins").mineReq("PICKAXE"));
        add(block(172, "mossy_cobblestone", "MOSSY COBBLESTONE", Category.BLOCKS, "Dungeons and sea temple ruins").mineReq("PICKAXE"));

        // ---------------- v0.1.3 blocks 173..181 (waterlogging) ----------------
        // Waterlogged variants are world states: placed by putting the dry block in water (or using a water
        // bucket on it), they drop the dry block and leave a water source when broken.
        add(block(173, "waterlogged_timber_slab", "WATERLOGGED TIMBER SLAB", Category.DECORATION, "Timber Slab standing in water").blockDrop(65).noSurvival());
        add(block(174, "waterlogged_timber_fence", "WATERLOGGED TIMBER FENCE", Category.DECORATION, "Timber Fence standing in water").blockDrop(67).noSurvival());
        add(block(175, "waterlogged_highland_lantern", "WATERLOGGED HIGHLAND LANTERN", Category.DECORATION, "Highland Lantern under water; still glows").blockDrop(82).noSurvival());
        add(block(176, "waterlogged_timber_stairs", "WATERLOGGED TIMBER STAIRS", Category.DECORATION, "Timber Stairs standing in water").blockDrop(53).noSurvival());
        add(block(177, "waterlogged_timber_vertical_slab", "WATERLOGGED VERTICAL SLAB", Category.DECORATION, "Timber Vertical Slab standing in water").blockDrop(52).noSurvival());
        add(block(178, "waterlogged_fence_gate", "WATERLOGGED FENCE GATE", Category.DECORATION, "Timber Fence Gate standing in water").blockDrop(68).noSurvival());
        add(block(179, "cobblestone_slab", "COBBLESTONE SLAB", Category.BLOCKS, "Craft: 3 Cobblestone in a row -> 6 slabs").mineReq("PICKAXE"));
        add(block(180, "waterlogged_cobblestone_slab", "WATERLOGGED COBBLESTONE SLAB", Category.BLOCKS, "Cobblestone Slab standing in water").blockDrop(179).noSurvival().mineReq("PICKAXE"));
        add(block(181, "waterlogged_slate_wall", "WATERLOGGED SLATE WALL", Category.BLOCKS, "Slate Wall standing in water").blockDrop(66).noSurvival());

        // ---------------- v0.1.4 items 182..186 (mob loot; icons painted in memory, see MarshintineTextureFixups) ----------------
        add(item(182, "raw_mutton", "RAW MUTTON", Category.FOOD, "Highland Baas (mobs loot table); roast in the Rose Kiln into Roast Mutton", "FOOD").food(2));
        add(item(183, "raw_beef", "RAW BEEF", Category.FOOD, "Highland Coos (mobs loot table); roast in the Rose Kiln into Roast Beef", "FOOD").food(3));
        add(item(184, "leather", "COO LEATHER", Category.NATURAL_RESOURCES, "Highland Coos (mobs loot table)", "MATERIALS"));
        add(item(185, "glow_dust", "GLOW DUST", Category.NATURAL_RESOURCES, "Wisps (mobs loot table)", "MATERIALS"));
        add(item(186, "rose_crystal_shard", "ROSE CRYSTAL SHARD", Category.NATURAL_RESOURCES, "Wisps and sky island chests", "MATERIALS"));

        // ---------------- v0.1.5 foods 187..193 (icons drawn in memory, see MarshintineItemIcons) ----------------
        add(item(187, "highland_porridge", "HIGHLAND PORRIDGE", Category.FOOD, "Craft: Wheat over a Bowl", "FOOD").food(6).stack(16));
        add(item(188, "roast_mutton", "ROAST MUTTON", Category.FOOD, "Roast Raw Mutton in the Rose Kiln", "FOOD").food(6));
        add(item(189, "roast_beef", "ROAST BEEF", Category.FOOD, "Roast Raw Beef in the Rose Kiln", "FOOD").food(8));
        add(item(190, "raw_poultry", "RAW POULTRY", Category.FOOD, "Chickens and Highland Ducks", "FOOD").food(2));
        add(item(191, "roast_poultry", "ROAST POULTRY", Category.FOOD, "Roast Raw Poultry in the Rose Kiln", "FOOD").food(6));
        add(item(192, "cooked_trout", "COOKED TROUT", Category.FOOD, "Cook Loch Trout in the Rose Kiln", "FOOD").food(5));
        add(item(193, "fried_egg", "FRIED EGG", Category.FOOD, "Cook an Egg in the Rose Kiln", "FOOD").food(4));
        // ---------------- v0.1.5 Phase B 194..204 ----------------
        add(block(194, "rose_glass", "ROSE GLASS", Category.BUILDING_MATERIALS, "Smelt Gravisand in the Rose Kiln"));
        add(block(195, "highland_bricks", "HIGHLAND BRICKS", Category.BUILDING_MATERIALS, "Fire Sea Clay in the Rose Kiln").mineReq("PICKAXE"));
        add(item(196, "sulfur_crystal", "SULFUR CRYSTAL", Category.NATURAL_RESOURCES, "Smelt Sulfur Stone in the Rose Kiln; kiln fuel", "MATERIALS").fuel(1200));
        add(item(197, "blank_runestone", "BLANK RUNESTONE", Category.NATURAL_RESOURCES, "Smelt a Corundum Cluster in the Rose Kiln", "MATERIALS").stack(16));
        add(item(198, "rune_loch_lung", "RUNESTONE: LOCH LUNG", Category.TOOLS, "Engrave at the Enchanting Table: faster swimming, longer breath", "TOOLS").stack(1));
        add(item(199, "rune_crag_climber", "RUNESTONE: CRAG CLIMBER", Category.TOOLS, "Engrave at the Enchanting Table: faster stone mining", "TOOLS").stack(1));
        add(item(200, "rune_shepherds_charm", "RUNESTONE: SHEPHERD'S CHARM", Category.TOOLS, "Engrave at the Enchanting Table: bonus wool, twin lambs and calves", "TOOLS").stack(1));
        add(item(201, "rune_feather_fall", "RUNESTONE: FEATHER FALL", Category.TOOLS, "Engrave at the Enchanting Table: softer landings", "TOOLS").stack(1));
        add(item(202, "wooden_currach", "WOODEN CURRACH", Category.TRANSPORT, "Craft: 5 Timber Planks in a U", "TRANSPORT").stack(1));
        add(item(203, "reed_snorkel", "REED SNORKEL", Category.TOOLS, "Craft: 3 Loch Sugar Reeds in a column", "TOOLS").stack(1));
        add(item(204, "rose_glass_diving_helm", "ROSE-GLASS DIVING HELM", Category.TOOLS, "Rose Kiln: 3 Rose Glass + 2 Corundum Clusters", "TOOLS").stack(1));
        // ---------------- v0.1.5 Phase C 205..214 ----------------
        add(item(205, "parchment_map", "PARCHMENT MAP", Category.TOOLS, "Craft: 4 Paper in a square; charts the land while you carry it", "TOOLS").stack(1));
        add(item(206, "book_and_quill", "BOOK & QUILL", Category.TOOLS, "Craft: Book + Feather; right-click to write", "TOOLS").stack(1));
        add(item(207, "signed_journal", "SIGNED JOURNAL", Category.TOOLS, "Sign a Book & Quill; explorers left some in chests", "TOOLS").stack(1));
        String[] slices = {"", "_6", "_5", "_4", "_3", "_2", "_1"};
        for (int i = 0; i < 7; i++) add(block(208 + i, "cake_block" + slices[i], "CAKE", Category.FOOD, "Placed Cake (" + (7 - i) + " of 7 slices left)").blockDrop(0).noSurvival());
        // ---------------- v0.1.5 Phase D 215..224 ----------------
        add(item(215, "bone", "BONE", Category.NATURAL_RESOURCES, "Fishing, grave and shrine chests, wisps in the deep; tames wolves", "MATERIALS"));
        add(item(216, "heather_dye", "HEATHER DYE", Category.DECORATION, "Craft: Heather Fern -> 2", "MATERIALS"));
        add(item(217, "berry_dye", "BERRY DYE", Category.DECORATION, "Craft: Sweet Roseberries -> 2", "MATERIALS"));
        add(item(218, "sulfur_dye", "SULFUR DYE", Category.DECORATION, "Craft: Sulfur Crystal or Yellow Coral -> 2", "MATERIALS"));
        add(item(219, "raw_venison", "RAW VENISON", Category.FOOD, "Red Deer; roast in the Rose Kiln or on a campfire", "FOOD").food(3));
        add(item(220, "roast_venison", "ROAST VENISON", Category.FOOD, "Roast Raw Venison", "FOOD").food(8));
        String[] faces = {"n", "s", "w", "e"};
        for (int i = 0; i < 4; i++) add(block(221 + i, "timber_wall_sign_" + faces[i], "TIMBER WALL SIGN", Category.DECORATION, "Place a Timber Signpost against a wall").blockDrop(73).noSurvival());
        // v0.1.6 Phase A: blocks of the five new biomes
        add(block(225, "mycelium", "MYCELIUM", Category.NATURAL_RESOURCES, "Fungal Isles; drops Valley Soil").blockDrop(2).mineReq("SHOVEL"));
        add(block(226, "red_mushroom_cap", "RED MUSHROOM CAP", Category.NATURAL_RESOURCES, "Giant red mushrooms on Fungal Isles").blockDrop(234, 0, 2).mineReq("AXE"));
        add(block(227, "brown_mushroom_cap", "BROWN MUSHROOM CAP", Category.NATURAL_RESOURCES, "Giant brown mushrooms on Fungal Isles").blockDrop(235, 0, 2).mineReq("AXE"));
        add(block(228, "mushroom_stem", "MUSHROOM STEM", Category.NATURAL_RESOURCES, "Giant mushrooms on Fungal Isles").mineReq("AXE"));
        add(block(229, "sandstone", "SANDSTONE", Category.BUILDING_MATERIALS, "Golden Dunes bedrock under the sand; craft: 4 Sand").mineReq("PICKAXE"));
        add(block(230, "lily_pad", "LILY PAD", Category.DECORATION, "Peat Bog pools; place on still water").creative("DECORATION"));
        add(block(231, "climbing_vines", "CLIMBING VINES", Category.DECORATION, "Bog trees and Mossy Tanglewood; climbable; shears").blockDrop(231).creative("DECORATION"));
        add(block(232, "peat", "PEAT", Category.NATURAL_RESOURCES, "Peat Bogs; burns slowly as fuel").fuel(1200).mineReq("SHOVEL"));
        add(block(233, "scrub_bush", "SCRUB BUSH", Category.DECORATION, "Golden Dunes; drops sticks").blockDrop(12, 0, 2).creative("DECORATION"));
        add(block(234, "red_toadstool", "RED TOADSTOOL", Category.FARMING, "Fungal Isles and dark woods").creative("DECORATION"));
        add(block(235, "brown_toadstool", "BROWN TOADSTOOL", Category.FARMING, "Fungal Isles and dark woods; glows faintly").creative("DECORATION"));
        // v0.1.6 Phase B: Marshdust logic (the wire block is also the Marshdust item)
        add(block(236, "marshdust_ore", "MARSHDUST ORE", Category.NATURAL_RESOURCES, "Deep underground (Y -80..15) and beneath Peat Bogs").blockDrop(237, 4, 5).mineReq("PICKAXE"));
        add(block(237, "marshdust", "MARSHDUST", Category.REDSTONE, "Marshdust Ore, Lost and Pale Miners; place as signal wire").creative("REDSTONE"));
        add(block(238, "marshdust_torch", "MARSHDUST TORCH", Category.REDSTONE, "Craft: Marshdust over Stick").creative("REDSTONE"));
        add(block(239, "marshdust_repeater", "MARSHDUST REPEATER", Category.REDSTONE, "Craft: 2 Marshdust Torches, Marshdust, 3 Slate").creative("REDSTONE"));
        add(block(240, "slate_button", "BUTTON", Category.REDSTONE, "Craft: 1 Slate (or 1 Planks for a wooden button)").creative("REDSTONE"));
        add(block(241, "pressure_plate", "STONE PRESSURE PLATE", Category.REDSTONE, "Craft: 2 Slate side by side (or 2 Planks)").creative("REDSTONE"));
        add(block(242, "heavy_slate_door", "HEAVY SLATE DOOR", Category.REDSTONE, "Craft: 6 Slate (2x3); opens only by Marshdust signal").mineReq("PICKAXE").creative("REDSTONE"));
        add(block(243, "trapdoor_block", "TRAPDOOR", Category.DECORATION, "Placed from the Trapdoor item").blockDrop(151).noSurvival());
        add(block(244, "marsh_lamp", "MARSH LAMP", Category.REDSTONE, "Craft: 4 Marshdust around a Highland Lantern; lights when powered").creative("REDSTONE"));

        // v0.1.6 items above 255 (their icons borrow unused atlas cells, see MarshintineAtlasMap.SPARE)
        add(item(256, "wooden_button", "WOODEN BUTTON", Category.REDSTONE, "Craft: 1 Timber Planks; stays down a little longer", "REDSTONE").place(240).placeMeta(MarshintineBlockStates.BTN_WOOD));
        add(item(257, "wooden_pressure_plate", "WOODEN PRESSURE PLATE", Category.REDSTONE, "Craft: 2 Timber Planks side by side; items press it too", "REDSTONE").place(241).placeMeta(MarshintineBlockStates.PLATE_WOOD));

        // v0.1.6 Phase C: leather and corundum-trimmed armour, broadswords, the sea harpoon and shields
        armorSet(258, "leather", "LEATHER", 184, 1f, 3f, 2f, 1f);
        armorSet(262, "corundum_trimmed", "CORUNDUM-TRIMMED", 48, 3f, 8f, 6f, 3f);
        add(item(266, "wooden_broadsword", "WOODEN BROADSWORD", Category.WEAPONS, "Craft: 2 Planks over Planks-Stick-Planks", "COMBAT").dur(80).tool("SWORD", 1, 1.5f, 5f));
        add(item(267, "slate_broadsword", "SLATE BROADSWORD", Category.WEAPONS, "Craft: 2 Slate over Slate-Stick-Slate", "COMBAT").dur(190).tool("SWORD", 2, 1.5f, 6f));
        add(item(268, "iron_broadsword", "IRON BROADSWORD", Category.WEAPONS, "Craft: 2 Cobalt Ingots over Ingot-Stick-Ingot", "COMBAT").dur(300).tool("SWORD", 3, 1.5f, 7f));
        add(item(269, "corundum_broadsword", "CORUNDUM BROADSWORD", Category.WEAPONS, "Craft: 2 Corundum over Corundum-Stick-Corundum", "COMBAT").dur(1200).tool("SWORD", 4, 1.5f, 9f));
        add(item(270, "sea_harpoon", "SEA HARPOON", Category.WEAPONS, "Dreeks; craft: Cobalt Ingot tip on a diagonal of 2 Sticks. Right-click to throw", "COMBAT").dur(250).tool("SWORD", 3, 1.2f, 7f));
        add(item(271, "wooden_shield", "WOODEN SHIELD", Category.WEAPONS, "Craft: Planks around a Cobalt Ingot (T shape). Hold right-click to block", "COMBAT").dur(120).stack(1));
        add(item(272, "iron_shield", "IRON SHIELD", Category.WEAPONS, "Craft: Cobalt Ingots around Planks (T shape). Hold right-click to block", "COMBAT").dur(340).stack(1));

        // v0.1.6 Phase D: what the hostile creatures leave behind
        add(item(273, "skeer_shard", "SKEER SHARD", Category.NATURAL_RESOURCES, "PaleSkeers; a shard of cold violet mist", "MATERIALS"));
        add(item(274, "cured_flesh", "CURED FLESH", Category.FOOD, "Drovi; tough, salty and filling enough", "FOOD").food(4));
        add(item(275, "sea_shard", "SEA SHARD", Category.NATURAL_RESOURCES, "Dreeks; polished sea glass", "MATERIALS"));
        add(item(276, "iron_scraps", "IRON SCRAPS", Category.NATURAL_RESOURCES, "Skeleton Swordsmen and Lost Miners; 9 make a Cobalt Ingot", "MATERIALS"));
        add(item(277, "slime_globule", "SLIME GLOBULE", Category.NATURAL_RESOURCES, "Small Bog Slimes; sticky", "MATERIALS"));
        add(item(278, "spider_silk", "SPIDER SILK", Category.NATURAL_RESOURCES, "Crag Spiders; 1 makes 2 String", "MATERIALS"));
        add(item(279, "moss_clump", "MOSS CLUMP", Category.NATURAL_RESOURCES, "Draggs; 4 make Lush Cave Moss", "MATERIALS"));
        add(item(280, "venom_arrow", "VENOM ARROW", Category.WEAPONS, "Draggs; an arrow that poisons what it hits", "COMBAT"));
        add(item(281, "miners_lantern_helm", "MINER'S LANTERN HELM", Category.ARMOR, "Pale Miners; craft: Leather Helmet over a Highland Lantern. Lights the way", "COMBAT").armor(2f));

        // v0.1.7 blocks (245..254): dungeons, rails and machines
        add(block(245, "monster_cage", "MONSTER CAGE", Category.REDSTONE, "Dungeons only; raises creatures in the dark. Torches keep it quiet").blockDrop(0, 0, 0).noSurvival().mineReq("PICKAXE").creative("REDSTONE"));
        add(block(246, "rail", "RAIL", Category.REDSTONE, "Craft: 6 Cobalt Ingots around a Stick -> 16. Curves and slopes by itself").mineReq("PICKAXE").creative("REDSTONE"));
        add(block(247, "cobweb", "COBWEB", Category.DECORATION, "Mineshafts and spider dens; slows whatever walks into it. Drops string").blockDrop(140).creative("DECORATION"));
        add(block(248, "piston", "PISTON", Category.REDSTONE, "Craft: 3 Planks, Cobblestone-Ingot-Cobblestone, Cobblestone-Marshdust-Cobblestone. Pushes up to 12 blocks").creative("REDSTONE"));
        add(block(249, "piston_head", "PISTON HEAD", Category.REDSTONE, "The arm of an extended piston").blockDrop(0, 0, 0).noSurvival());
        add(block(250, "hopper", "HOPPER", Category.REDSTONE, "Craft: 5 Cobalt Ingots around a Chest (V). Moves items between containers; a signal locks it").mineReq("PICKAXE").creative("REDSTONE"));
        add(block(251, "dispenser", "DISPENSER", Category.REDSTONE, "Craft: 7 Cobblestone, a Bow and Marshdust. Shoots arrows, rockets and charges on a signal").mineReq("PICKAXE").creative("REDSTONE"));
        add(block(252, "daylight_sensor", "DAYLIGHT SENSOR", Category.REDSTONE, "Craft: 3 Rose Glass over 3 Timber Slabs over Corundum. Right-click for night mode").creative("REDSTONE"));
        add(block(253, "sulfur_blasting_charge", "SULFUR BLASTING CHARGE", Category.REDSTONE, "Craft: Sulfur Crystals and Sand in a checker. Light with Flint and Steel or a signal; 4 s fuse").creative("REDSTONE"));
        add(block(254, "slate_speleothem", "SLATE STALACTITE", Category.DECORATION, "Caves below Y 30; hangs from ceilings and grows from floors").mineReq("PICKAXE").creative("DECORATION"));

        // v0.1.7 items
        add(item(282, "rose_pink_dye", "ROSE PINK DYE", Category.DECORATION, "Craft: Wild Rose -> 2", "MATERIALS"));
        add(item(283, "sea_cyan_dye", "SEA CYAN DYE", Category.DECORATION, "Craft: Sea Shard -> 2", "MATERIALS"));
        add(item(284, "firework_star", "FIREWORK STAR", Category.TOOLS, "Craft: Sulfur Crystal + dyes (+ Glow Dust twinkle, Feather large, Rose Crystal Shard star)", "TOOLS").stack(1));
        add(item(285, "firework_rocket", "FIREWORK ROCKET", Category.TOOLS, "Craft: Paper + 1-3 Sulfur Crystals (+ a Firework Star) -> 3. Right-click the ground to launch", "TOOLS"));
        add(item(286, "minecart", "MINECART", Category.TOOLS, "Craft: 5 Cobalt Ingots in a U. Place on rails, right-click to ride", "TOOLS").stack(1));
        add(item(287, "chest_minecart", "MINECART WITH CHEST", Category.TOOLS, "Craft: Chest over a Minecart; right-click to open", "TOOLS").stack(1));
        add(item(288, "powered_rail", "POWERED RAIL", Category.REDSTONE, "Craft: 6 Rose Gold around a Stick over Marshdust -> 6. Pushes carts while powered, brakes when not", "REDSTONE").place(246).placeMeta(MarshintineBlockStates.RAIL_POWERED));
        add(item(289, "detector_rail", "DETECTOR RAIL", Category.REDSTONE, "Craft: 6 Cobalt Ingots around a Pressure Plate over Marshdust -> 6. Signals 15 under a cart", "REDSTONE").place(246).placeMeta(MarshintineBlockStates.RAIL_DETECTOR));
        add(item(290, "sticky_piston", "STICKY PISTON", Category.REDSTONE, "Craft: Slime Globule over a Piston. Pulls the block back", "REDSTONE").place(248).placeMeta(MarshintineBlockStates.PISTON_STICKY));
        add(item(291, "dropper", "DROPPER", Category.REDSTONE, "Craft: 7 Cobblestone around Marshdust (no bow). Drops one item per signal", "REDSTONE").place(251).placeMeta(MarshintineBlockStates.DISP_DROPPER));
        add(item(292, "player_sensor", "PLAYER SENSOR", Category.REDSTONE, "Craft: Slate, Marshdust and a Skeer Shard. Signals 1-15 as a player comes within 6 blocks", "REDSTONE").place(252).placeMeta(MarshintineBlockStates.SENSOR_PLAYER));
        // v0.1.9: standing stones, the Misty Veil's bosses and alchemy (block 255 is the last block id; its state picks the kind)
        add(block(255, "slate_megalith", "SLATE MEGALITH", Category.BUILDING_MATERIALS, "Craft: Slate and Highland Bricks in a checker -> 4. Frames standing-stone portals").mineReq("PICKAXE").creative("BUILDING"));
        add(item(294, "runestone_block", "RUNESTONE BLOCK", Category.BUILDING_MATERIALS, "Craft: a Blank Runestone in the middle of 8 Slate. Frames portals; lit with a Skeer Shard", "BUILDING").place(255).placeMeta(MarshintineBlockStates.STONE_RUNESTONE));
        add(item(295, "alchemy_cauldron", "ALCHEMY CAULDRON", Category.TOOLS, "Craft: 7 Cobalt Ingots in a U. Fill with water, heat it, add an ingredient, bottle it", "TOOLS").place(255).placeMeta(MarshintineBlockStates.STONE_CAULDRON));
        add(item(296, "master_runestone_cairn", "MASTER RUNESTONE OF THE CAIRN", Category.TOOLS, "The Cairn Colossus. Right-click: the Cairn's Ward, a fifth less damage for good", "TOOLS").stack(1));
        add(item(297, "master_runestone_loch", "MASTER RUNESTONE OF THE LOCH", Category.TOOLS, "The Abyssal Loch Leviathan. Right-click: you never run out of air again", "TOOLS").stack(1));
        add(item(298, "jellyfish_biolume", "JELLYFISH BIOLUME", Category.NATURAL_RESOURCES, "Jellyfish; a glowing drop. Brews Water Breathing", "MATERIALS"));
        add(item(299, "venom_gland", "VENOM GLAND", Category.NATURAL_RESOURCES, "Crag Spiders and Draggs. Brews Poison Resistance", "MATERIALS"));
        add(item(300, "glass_vial", "GLASS VIAL", Category.TOOLS, "Craft: 3 Rose Glass in a V -> 3. Bottles a potion from an Alchemy Cauldron", "TOOLS").stack(16));
        add(item(301, "potion_night_vision", "POTION OF NIGHT VISION", Category.FOOD, "Alchemy Cauldron: hot water + Glow Dust, then a Glass Vial. Right-click to drink", "FOOD").stack(1));
        add(item(302, "potion_water_breathing", "POTION OF WATER BREATHING", Category.FOOD, "Alchemy Cauldron: hot water + Jellyfish Biolume, then a Glass Vial. Right-click to drink", "FOOD").stack(1));
        add(item(303, "potion_swiftness", "POTION OF SWIFTNESS", Category.FOOD, "Alchemy Cauldron: hot water + Sugar, then a Glass Vial. Right-click to drink", "FOOD").stack(1));
        add(item(304, "potion_healing", "POTION OF HEALING", Category.FOOD, "Alchemy Cauldron: hot water + Sweet Roseberries, then a Glass Vial. Right-click to drink", "FOOD").stack(1));
        add(item(305, "potion_poison_resistance", "POTION OF POISON RESISTANCE", Category.FOOD, "Alchemy Cauldron: hot water + a Venom Gland, then a Glass Vial. Right-click to drink", "FOOD").stack(1));
        add(item(306, "potion_frost_walker", "POTION OF FROST WALKER", Category.FOOD, "Alchemy Cauldron: hot water + a Skeer Shard, then a Glass Vial. Right-click to drink", "FOOD").stack(1));
        add(item(307, "splash_night_vision", "SPLASH VIAL OF NIGHT VISION", Category.WEAPONS, "Craft: the potion + a Sulfur Crystal. Right-click to throw; splashes everything within 4 blocks", "COMBAT").stack(8));
        add(item(308, "splash_water_breathing", "SPLASH VIAL OF WATER BREATHING", Category.WEAPONS, "Craft: the potion + a Sulfur Crystal. Right-click to throw; splashes everything within 4 blocks", "COMBAT").stack(8));
        add(item(309, "splash_swiftness", "SPLASH VIAL OF SWIFTNESS", Category.WEAPONS, "Craft: the potion + a Sulfur Crystal. Right-click to throw; splashes everything within 4 blocks", "COMBAT").stack(8));
        add(item(310, "splash_healing", "SPLASH VIAL OF HEALING", Category.WEAPONS, "Craft: the potion + a Sulfur Crystal. Right-click to throw; splashes everything within 4 blocks", "COMBAT").stack(8));
        add(item(311, "splash_poison_resistance", "SPLASH VIAL OF POISON RESISTANCE", Category.WEAPONS, "Craft: the potion + a Sulfur Crystal. Right-click to throw; splashes everything within 4 blocks", "COMBAT").stack(8));
        add(item(312, "splash_frost_walker", "SPLASH VIAL OF FROST WALKER", Category.WEAPONS, "Craft: the potion + a Sulfur Crystal. Right-click to throw; splashes everything within 4 blocks", "COMBAT").stack(8));
        // v0.1.12: music discs for the Highland Jukebox (block 60); composed and synthesised by the game (MarshintineMusic)
        add(item(313, "music_disc_heather_brae", "MUSIC DISC: HEATHER ON THE BRAE", Category.MISCELLANEOUS, "Dungeon and complex chests. A clarsach and whistle air. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(314, "music_disc_haar_loch", "MUSIC DISC: HAAR OVER LOCH BRANNOCH", Category.MISCELLANEOUS, "Spider galleries and the deep complex. A slow tune for a misty night. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(315, "music_disc_clachan_reel", "MUSIC DISC: THE CLACHAN REEL", Category.MISCELLANEOUS, "Mineshaft carts and the complex. A fiddle reel over a drone. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(316, "music_disc_standing_stones", "MUSIC DISC: SONG OF THE STANDING STONES", Category.MISCELLANEOUS, "Dungeons and the deepest complex floor. Bells and drones. Right-click a Highland Jukebox", "MISC").stack(1));
        // [[Baa Added Ideas]] (v0.1.12): original features inspired by the player's favourite mods (see MarshintineBaa)
        add(item(317, "cairn_lift", "CAIRN LIFT", Category.TRANSPORT, "Craft: a Slate Megalith in 7 Slate over Marshdust -> 2. Stand on one and jump to rise to the next, sneak to sink", "TRANSPORT").place(255).placeMeta(MarshintineBlockStates.STONE_LIFT));
        add(item(318, "highland_stew_pot", "HIGHLAND STEW POT", Category.TOOLS, "Craft: Cobalt Ingots in a bowl with a Stick handle. Over a campfire: hold an ingredient and right-click to cook", "TOOLS").place(255).placeMeta(MarshintineBlockStates.STONE_POT));
        add(item(319, "cullen_skink", "CULLEN SKINK", Category.FOOD, "Stew Pot: Loch Trout, Tiny Potato and Milk. A smoky fish soup", "FOOD").food(10).stack(16));
        add(item(320, "stovies", "STOVIES", Category.FOOD, "Stew Pot: Raw Beef, Tiny Potato and a Brown Toadstool", "FOOD").food(9).stack(16));
        add(item(321, "scotch_broth", "SCOTCH BROTH", Category.FOOD, "Stew Pot: Raw Mutton, Barley and a Tiny Potato", "FOOD").food(9).stack(16));
        add(item(322, "cranachan", "CRANACHAN", Category.FOOD, "Stew Pot: Sweet Roseberries, Milk and Barley. Sweet and creamy. Since v0.1.185 also made on the workbench from oats, sweet berries and a Honey Bottle", "FOOD").food(8).stack(16));
        add(item(323, "wind_vane", "WIND VANE", Category.REDSTONE, "Craft: a Plank vane on a Stick over Slate and Marshdust. Marshdust power from the wind: higher, wetter, stronger", "REDSTONE").place(252).placeMeta(MarshintineBlockStates.SENSOR_WIND));
        add(item(293, "name_tag", "NAME TAG", Category.TOOLS, "Dungeon chests; right-click a creature to give it a Highland name (it won't wander off)", "TOOLS"));

        // v0.1.13 (append-only): Highland architecture, display blocks and storage (see MarshintineDecor)
        add(item(324, "dark_slate_roof", "DARK SLATE ROOF", Category.BUILDING_MATERIALS, "Craft: 3 Slate in a roof shape -> 4. A 45 degree pitched roof tile that joins into hips, valleys and ridges", "BUILDING").place(MarshintineDecor.ROOF_HOST).placeMeta(MarshintineDecor.roofMeta(MarshintineDecor.MAT_DARK, 0)));
        add(item(325, "mossy_slate_roof", "MOSSY SLATE ROOF", Category.BUILDING_MATERIALS, "Craft: Lush Cave Moss over 2 Slate in a roof shape -> 4. Weathered pitched roof tiles", "BUILDING").place(MarshintineDecor.ROOF_HOST).placeMeta(MarshintineDecor.roofMeta(MarshintineDecor.MAT_MOSSY, 0)));
        add(item(326, "barley_thatch_roof", "GOLDEN BARLEY THATCH ROOF", Category.BUILDING_MATERIALS, "Craft: 3 Thatch in a roof shape -> 4. Golden pitched roofs for crofts and cottages", "BUILDING").place(MarshintineDecor.ROOF_HOST).placeMeta(MarshintineDecor.roofMeta(MarshintineDecor.MAT_THATCH, 0)));
        add(item(327, "chiseled_runic_slate", "CHISELED RUNIC SLATE", Category.BUILDING_MATERIALS, "Craft: 4 Smooth Stone -> 4. Dressed slate carved with a glowing rune", "BUILDING").place(MarshintineDecor.STONE_HOST).placeMeta(MarshintineDecor.STONE_RUNIC));
        add(item(328, "fluted_stone_pillar", "FLUTED STONE PILLAR", Category.BUILDING_MATERIALS, "Craft: 3 Smooth Stone in a column -> 3. Stack them: a base, fluted shaft and capital form by themselves", "BUILDING").place(MarshintineDecor.STONE_HOST).placeMeta(MarshintineDecor.STONE_PILLAR));
        add(item(329, "stone_battlement", "STONE BATTLEMENT", Category.BUILDING_MATERIALS, "Craft: 5 Slate (a row of 3 under 2 corners) -> 6. Crenellations for castle walls and towers", "BUILDING").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineDecor.SHAPE_BATTLEMENT));
        add(item(330, "wrought_iron_chandelier", "WROUGHT-IRON CHANDELIER", Category.DECORATION, "Craft: 2 Cobalt Ingots with 2 Torches or 2 Lanterns. Hangs from a ceiling and lights the hall", "DECORATION").place(MarshintineDecor.LAMP_HOST).placeMeta(MarshintineDecor.lampMeta(MarshintineDecor.LAMP_CHANDELIER, 0)));
        add(item(331, "wall_sconce", "WALL SCONCE", Category.DECORATION, "Craft: a Torch or Lantern over a Cobalt Ingot. A candle bracket for walls", "DECORATION").place(MarshintineDecor.LAMP_HOST).placeMeta(MarshintineDecor.lampMeta(MarshintineDecor.LAMP_SCONCE, 0)));
        add(item(332, "stained_rose_glass_heather_purple", "HEATHER PURPLE STAINED ROSE GLASS", Category.DECORATION, "Craft: 8 Rose Glass round Heather Dye -> 8. Leaded glass that tints the sunlight falling through it", "DECORATION").place(MarshintineDecor.GLASS_HOST).placeMeta(1));
        add(item(333, "stained_rose_glass_berry_red", "BERRY RED STAINED ROSE GLASS", Category.DECORATION, "Craft: 8 Rose Glass round Berry Dye -> 8. Leaded glass that tints the sunlight falling through it", "DECORATION").place(MarshintineDecor.GLASS_HOST).placeMeta(2));
        add(item(334, "stained_rose_glass_sulfur_yellow", "SULFUR YELLOW STAINED ROSE GLASS", Category.DECORATION, "Craft: 8 Rose Glass round Sulfur Dye -> 8. Leaded glass that tints the sunlight falling through it", "DECORATION").place(MarshintineDecor.GLASS_HOST).placeMeta(3));
        add(item(335, "stained_rose_glass_sea_cyan", "SEA CYAN STAINED ROSE GLASS", Category.DECORATION, "Craft: 8 Rose Glass round Sea Cyan Dye -> 8. Leaded glass that tints the sunlight falling through it", "DECORATION").place(MarshintineDecor.GLASS_HOST).placeMeta(4));
        add(item(336, "stained_rose_glass_peat_amber", "PEAT AMBER STAINED ROSE GLASS", Category.DECORATION, "Craft: 8 Rose Glass round Peat Amber Dye -> 8. Leaded glass that tints the sunlight falling through it", "DECORATION").place(MarshintineDecor.GLASS_HOST).placeMeta(5));
        add(item(337, "stained_glass_pane_heather_purple", "HEATHER PURPLE STAINED GLASS PANE", Category.DECORATION, "Craft: 6 Heather Purple Stained Rose Glass -> 16. Panes join each other, walls and blocks", "DECORATION").place(MarshintineDecor.PANE_HOST).placeMeta(1));
        add(item(338, "stained_glass_pane_berry_red", "BERRY RED STAINED GLASS PANE", Category.DECORATION, "Craft: 6 Berry Red Stained Rose Glass -> 16. Panes join each other, walls and blocks", "DECORATION").place(MarshintineDecor.PANE_HOST).placeMeta(2));
        add(item(339, "stained_glass_pane_sulfur_yellow", "SULFUR YELLOW STAINED GLASS PANE", Category.DECORATION, "Craft: 6 Sulfur Yellow Stained Rose Glass -> 16. Panes join each other, walls and blocks", "DECORATION").place(MarshintineDecor.PANE_HOST).placeMeta(3));
        add(item(340, "stained_glass_pane_sea_cyan", "SEA CYAN STAINED GLASS PANE", Category.DECORATION, "Craft: 6 Sea Cyan Stained Rose Glass -> 16. Panes join each other, walls and blocks", "DECORATION").place(MarshintineDecor.PANE_HOST).placeMeta(4));
        add(item(341, "stained_glass_pane_peat_amber", "PEAT AMBER STAINED GLASS PANE", Category.DECORATION, "Craft: 6 Peat Amber Stained Rose Glass -> 16. Panes join each other, walls and blocks", "DECORATION").place(MarshintineDecor.PANE_HOST).placeMeta(5));
        add(item(342, "item_frame", "ITEM FRAME", Category.DECORATION, "Craft: 8 Sticks round Coo Leather. Hang on a wall, floor or ceiling; right-click to show an item, again to turn it. Maps side by side form a mural", "DECORATION").place(MarshintineDecor.MOUNT_HOST).placeMeta(MarshintineDecor.mountMeta(MarshintineDecor.MOUNT_FRAME, 0)));
        add(item(343, "armor_stand", "ARMOR STAND", Category.DECORATION, "Craft: 7 Sticks over a Smooth Stone base. Right-click with armour to dress it, empty-handed to take it back; sneak-right-click to pose", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineDecor.SHAPE_STAND_FOOT));
        add(item(344, "weapon_rack", "WEAPON RACK", Category.DECORATION, "Craft: 2 Sticks over 3 Planks. Hangs on a wall and holds 2 Broadswords, Sea Harpoons or Pickaxes", "DECORATION").place(MarshintineDecor.MOUNT_HOST).placeMeta(MarshintineDecor.mountMeta(MarshintineDecor.MOUNT_RACK, 0)));
        add(item(345, "wooden_barrel", "WOODEN BARREL", Category.DECORATION, "Craft: Planks round with a Timber Slab top and bottom. 27 slots; opens even with a block on top", "DECORATION").place(MarshintineDecor.WOOD_HOST).placeMeta(MarshintineDecor.WOOD_BARREL));
        add(item(346, "large_crate", "LARGE CRATE", Category.DECORATION, "Craft: 5 Planks and 4 Sticks in a cross. 27 slots of rough-built storage", "DECORATION").place(MarshintineDecor.WOOD_HOST).placeMeta(MarshintineDecor.WOOD_CRATE));
        add(item(347, "peat_amber_dye", "PEAT AMBER DYE", Category.DECORATION, "Craft: Peat -> 2", "MATERIALS"));
        // v0.1.14 (append-only): new biomes, Dwarven Cities and crystal geodes (see MarshintineStates114)
        add(item(349, "basalt", "BASALT", Category.BUILDING_MATERIALS, "Basalt Causeway columns and sea stacks; geode shells", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_BASALT));
        add(item(350, "granite", "GRANITE", Category.BUILDING_MATERIALS, "Granite tors on the Heather and Gorse Moorland", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_GRANITE));
        add(item(351, "calcite", "CALCITE", Category.BUILDING_MATERIALS, "The pale rind inside Crystal and Corundum Geodes", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_CALCITE));
        add(item(352, "dark_slate_bricks", "DARK SLATE BRICKS", Category.BUILDING_MATERIALS, "Craft: 4 Basalt -> 4. The walls of the Abandoned Dwarven Cities", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_DARK_BRICKS));
        add(item(353, "budding_rose_crystal", "BUDDING ROSE CRYSTAL", Category.NATURAL_RESOURCES, "Lines geodes. Grows rose crystal buds on its top and underside; crumbles if mined", "NATURAL").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_BUDDING_ROSE).noSurvival().source("Geodes only: crumbles when mined, so it can only be placed in Creative"));
        add(item(354, "budding_corundum", "BUDDING CORUNDUM", Category.NATURAL_RESOURCES, "Lines geodes. Grows corundum buds on its top and underside; crumbles if mined", "NATURAL").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_BUDDING_CORUNDUM).noSurvival().source("Geodes only: crumbles when mined, so it can only be placed in Creative"));
        add(item(355, "rose_crystal_cluster", "ROSE CRYSTAL CLUSTER", Category.NATURAL_RESOURCES, "Fully grown on Budding Rose Crystal. Chimes when touched. Craft: -> 3 Rose Crystal Shards", "NATURAL").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineStates114.clusterMeta(MarshintineStates114.C_ROSE, 0, false)));
        add(item(356, "marshdust_cluster", "MARSHDUST CLUSTER", Category.NATURAL_RESOURCES, "Grows in geodes. Craft: -> 4 Marshdust", "NATURAL").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineStates114.clusterMeta(MarshintineStates114.C_MARSHDUST, 0, false)));
        add(item(357, "gorse", "GORSE", Category.DECORATION, "Golden flowering scrub of the moorland. Craft: -> 2 Gorse Yellow Dye", "DECORATION").place(MarshintineStates114.FLOWER_HOST).placeMeta(MarshintineStates114.F_GORSE));
        add(item(358, "bluebells", "BLUEBELLS", Category.DECORATION, "Woodland and glade flowers. Craft: -> 2 Bluebell Blue Dye", "DECORATION").place(MarshintineStates114.FLOWER_HOST).placeMeta(MarshintineStates114.F_BLUEBELLS));
        add(item(359, "thistle", "THISTLE", Category.DECORATION, "The prickly purple flower of the Highlands. Craft: -> 2 Thistle Mauve Dye", "DECORATION").place(MarshintineStates114.FLOWER_HOST).placeMeta(MarshintineStates114.F_THISTLE));
        add(item(360, "golden_leaf_litter", "GOLDEN LEAF LITTER", Category.DECORATION, "Fallen birch leaves carpeting the Silver Birch Glade", "DECORATION").place(MarshintineStates114.LITTER_HOST).placeMeta(MarshintineStates114.litterMeta()));
        add(item(361, "silver_birch_log", "SILVER BIRCH LOG", Category.BUILDING_MATERIALS, "Silver Birch Glade trees. Lies along the face you place it on. Craft: -> 4 Timber Planks", "BUILDING").place(MarshintineStates114.LOG_HOST).placeMeta(MarshintineStates114.LOG_BIRCH));
        add(item(362, "dwarven_mattock", "DWARVEN MATTOCK", Category.TOOLS, "Dwarven City treasure. Craft: Corundum, Cobalt Ingot, Corundum over 2 Sticks. Digs stone like rose crystal, and lasts far longer", "TOOLS").dur(1400).tool("PICKAXE", 4, 8.5f, 5f));
        add(item(363, "dwarven_war_axe", "DWARVEN WAR AXE", Category.WEAPONS, "Dwarven City treasure. Craft: Corundum and a Cobalt Ingot over Corundum and a Stick, over a Stick", "COMBAT").dur(1300).tool("AXE", 4, 8.0f, 10f));
        add(item(364, "treasury_key", "TREASURY KEY", Category.TOOLS, "Found in Dwarven Cities. Right-click a heavy slate door to turn its lock", "TOOLS").stack(1));
        // v0.1.16 (append-only): six piano music discs for the Highland Jukebox (MarshintineSoundtrack.DISCS)
        add(item(365, "music_disc_dwarven_echoes", "MUSIC DISC: DWARVEN ECHOES", Category.MISCELLANEOUS, "Dwarven City treasuries. Slow piano octaves under the mountain. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(366, "music_disc_peat_and_rain", "MUSIC DISC: PEAT & RAIN", Category.MISCELLANEOUS, "Sunken barrels in the kelp forests. A Dorian piano with celesta rain. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(367, "music_disc_currach_waltz", "MUSIC DISC: CURRACH WALTZ", Category.MISCELLANEOUS, "Sea temple chests. A lilting Mixolydian waltz for the oars. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(368, "music_disc_glassmakers_lullaby", "MUSIC DISC: GLASSMAKER'S LULLABY", Category.MISCELLANEOUS, "Geode chests. A gentle waltz of celesta and felt piano. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(369, "music_disc_baa_in_the_heather", "MUSIC DISC: BAA IN THE HEATHER", Category.MISCELLANEOUS, "Abandoned village cellars. A bouncing tune for the herds. Right-click a Highland Jukebox", "MISC").stack(1));
        add(item(370, "music_disc_northern_lights", "MUSIC DISC: NORTHERN LIGHTS", Category.MISCELLANEOUS, "Sky island chests. A Lydian drift of pad and celesta. Right-click a Highland Jukebox", "MISC").stack(1));
        // v0.1.18 (append-only): getting up and down the taller world, and the Obsidian Ashlands (MarshintineVerticality)
        add(item(371, "rope_coil", "ROPE COIL", Category.TOOLS, "Craft: 3 Heather Wool in a column (makes 2). Right-click the side of a ledge to hang 24 blocks of climbable rope; right-click the rope with an empty hand to coil it back", "TOOLS").stack(16));
        add(item(372, "grappling_hook", "GRAPPLING HOOK", Category.TOOLS, "Craft: Iron Rod over a Cobalt Ingot over a Rope Coil. Right-click to cast up to 32 blocks and be hauled to the rock you hit", "TOOLS").dur(240).stack(1));
        add(item(373, "waystone_lift", "WAYSTONE LIFT", Category.DECORATION, "Craft: 2 Rose Crystal over 2 Highland Slate (makes 2). Stand on one and right-click it to ride to the next lift stone straight above; sneak to go down", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_WAYSTONE_LIFT));
        add(item(374, "depth_slice_map", "DEPTH-SLICE MAP", Category.TOOLS, "Craft: a Parchment Map beside a Highland Amethyst. Hold it to see the single layer of rock you stand in, 64 blocks across; sneak and scroll to look higher or lower", "TOOLS").stack(1));
        add(item(375, "obsidian", "OBSIDIAN", Category.BUILDING_MATERIALS, "Obsidian Ashlands and the Ember Abyss: volcanic glass", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_OBSIDIAN));
        add(item(376, "highland_ash", "HIGHLAND ASH", Category.BUILDING_MATERIALS, "The grey ash plains of the Obsidian Ashlands", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStates114.S_ASH));
        // v0.1.19 (append-only): the stratosphere and its storms (MarshintineStratosphere)
        add(item(377, "highland_glider", "HIGHLAND GLIDER", Category.TOOLS, "Craft: 3 Heather Wool over 2 Iron Rods (at the ends). Hold it while falling to glide: no fall damage, and magma-vent updrafts carry you up", "TOOLS").dur(400).stack(1));
        add(item(378, "wind_skiff", "WIND SKIFF", Category.TRANSPORT, "Craft: Heather Wool over an Iron Rod over 3 Timber Planks. A two-seat sail craft that runs fastest before the wind", "TRANSPORT").stack(1));
        add(item(379, "lightning_rod", "LIGHTNING ROD", Category.REDSTONE, "Craft: 2 Iron Rods over a Cobalt Ingot. Lightning within 32 blocks strikes it instead, and it gives a full-strength Marshdust pulse", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStratosphere.S_LIGHTNING_ROD));
        add(item(380, "storm_core", "STORM CORE", Category.MISCELLANEOUS, "Dropped by Storm Sentinels in the Sky Citadels. Binds Citadel Brick", "MATERIALS").stack(16));
        add(item(381, "citadel_brick", "CITADEL BRICK", Category.BUILDING_MATERIALS, "The pale cloud-stone of the Sky Citadels. Craft: 3 Highland Slate and a Storm Core (makes 4)", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStratosphere.S_CITADEL_BRICK));
        add(item(383, "corundum_pickaxe", "CORUNDUM PICKAXE", Category.TOOLS, "Upgrade: a Rose Crystal Pickaxe, 2 Corundum and a Cobalt Ingot. Harvests anything", "TOOLS").dur(1800).tool("PICKAXE", 5, 10.0f, 5f));
        add(item(384, "corundum_axe", "CORUNDUM AXE", Category.TOOLS, "Upgrade: a Rose Crystal Axe, 2 Corundum and a Cobalt Ingot", "TOOLS").dur(1800).tool("AXE", 5, 10.0f, 8f));
        add(item(385, "corundum_shovel", "CORUNDUM SHOVEL", Category.TOOLS, "Upgrade: a Rose Crystal Shovel, 2 Corundum and a Cobalt Ingot", "TOOLS").dur(1800).tool("SHOVEL", 5, 10.0f, 4f));
        add(item(386, "corundum_hoe", "CORUNDUM HOE", Category.TOOLS, "Upgrade: a Rose Crystal Hoe, 2 Corundum and a Cobalt Ingot", "TOOLS").dur(1800).tool("HOE", 5, 10.0f, 1f));
        add(item(387, "corundum_sword", "CORUNDUM SWORD", Category.WEAPONS, "Upgrade: a Rose Crystal Sword, 2 Corundum and a Cobalt Ingot", "COMBAT").dur(1800).tool("SWORD", 5, 1.5f, 8f));
        add(item(388, "rose_gold_broadsword", "ROSE GOLD BROADSWORD", Category.WEAPONS, "Craft: 2 Rose Gold Ingots over Ingot-Stick-Ingot. Quick to swing, quick to wear", "COMBAT").dur(70).tool("SWORD", 3, 1.5f, 6f));
        add(item(389, "rose_crystal_broadsword", "ROSE CRYSTAL BROADSWORD", Category.WEAPONS, "Craft: 2 Rose Crystal over Crystal-Stick-Crystal", "COMBAT").dur(620).tool("SWORD", 4, 1.5f, 8f));
        // v0.1.22 (append-only): Old Keeps, the Void Gate and the Hollow (MarshintineOldKeeps)
        add(item(390, "void_eye", "VOID EYE", Category.MISCELLANEOUS, "Craft: a Wisp Mote, Marshdust and a Highland Amethyst. Set one in every frame of an Old Keep's Void Gate to open it", "MATERIALS").stack(16));
        add(item(391, "wayfinder", "WAYFINDER", Category.TOOLS, "Craft: a Void Eye ringed by 4 Cobalt Ingots. Hold it to see how far, which way and how deep the nearest Old Keep lies", "TOOLS").stack(1));
        add(item(392, "keep_brick", "KEEP BRICK", Category.BUILDING_MATERIALS, "The old grey stone of the buried keeps. Craft: 2 Cobblestone and 2 Mossy Cobblestone (makes 4)", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineOldKeeps.S_KEEP_BRICK));
        add(item(393, "void_gate_frame", "VOID GATE FRAME", Category.DECORATION, "The frame stones of a Void Gate. Twelve round a 3 x 3 pit, each with a Void Eye, open a gate. Takes a Corundum Pickaxe to lift", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineOldKeeps.S_GATE_FRAME));
        add(item(394, "hollowstone", "HOLLOWSTONE", Category.BUILDING_MATERIALS, "The dark, speckled stone of the Hollow", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineOldKeeps.S_HOLLOWSTONE));
        add(item(395, "hollow_shard", "HOLLOW SHARD", Category.MISCELLANEOUS, "Dropped by the Hollow Warden. Four and a stick make a Hollow Blade", "MATERIALS").stack(16));
        add(item(396, "hollow_blade", "HOLLOW BLADE", Category.WEAPONS, "Craft: 2 Hollow Shards over Shard-Stick-Shard. The strongest blade in the Old Valley", "COMBAT").dur(2400).tool("SWORD", 6, 1.5f, 10f));
        // v0.1.23 (append-only): The Hollow Awakens, mould and mist (MarshintineHollowBiomes)
        add(item(397, "hollow_mould", "HOLLOW MOULD", Category.BLOCKS, "The soft mould that grows over the Hollow's isles. Mould Spores on Highland Slate make 2", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowBiomes.S_MOULD));
        add(item(398, "fungal_stem", "FUNGAL STEM", Category.BUILDING_MATERIALS, "The pale stalk of a giant Hollow mushroom. Splits into 3 Timber Planks", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowBiomes.S_STEM));
        add(item(399, "grey_cap", "GREY CAP", Category.BUILDING_MATERIALS, "The spotted cap of a Sporewood mushroom", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowBiomes.S_GREY_CAP));
        add(item(400, "gloomcap", "GLOOMCAP", Category.DECORATION, "A cap that glows green in the Gloomcap Forest. Between two Iron Rods it makes a lantern", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowBiomes.S_GLOOMCAP));
        add(item(401, "hollow_shroom", "HOLLOW SHROOM", Category.DECORATION, "A little violet mushroom of the Mouldfen", "DECORATION").place(MarshintineStates114.FLOWER_HOST).placeMeta(MarshintineHollowBiomes.F_SHROOM));
        add(item(402, "spore_tuft", "SPORE TUFT", Category.DECORATION, "Thin stalks topped with spores", "DECORATION").place(MarshintineStates114.FLOWER_HOST).placeMeta(MarshintineHollowBiomes.F_SPORE_TUFT));
        add(item(403, "mould_spores", "MOULD SPORES", Category.MISCELLANEOUS, "Shed by Mould Crawlers and Spore Drifters. Spreads Hollow Mould onto Highland Slate", "MATERIALS").stack(64));
        // v0.1.24 (append-only): The Hollow Awakens, ruins, bones, ores and gear (MarshintineHollowRuins)
        add(item(404, "bone_block", "BONE BLOCK", Category.BUILDING_MATERIALS, "Giant remains in the Bone Barrens. 4 Bones make one; it breaks back into 4", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_BONE));
        add(item(405, "hollow_brick", "HOLLOW BRICK", Category.BUILDING_MATERIALS, "The ruins' dark brick. Craft: 4 Hollowstone (makes 4)", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_BRICK));
        add(item(406, "cracked_hollow_brick", "CRACKED HOLLOW BRICK", Category.BUILDING_MATERIALS, "Hollow Brick split by age and mould", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_CRACKED));
        add(item(407, "voidsilver_ore", "VOIDSILVER ORE", Category.NATURAL_RESOURCES, "Deep inside the Hollow's isles. Needs a Corundum Pickaxe; drops Raw Voidsilver", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_VOIDSILVER));
        add(item(408, "gloamite_ore", "GLOAMITE ORE", Category.NATURAL_RESOURCES, "Violet crystal on the undersides of the Hollow's isles. Glows. Needs a Corundum Pickaxe", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_GLOAMITE));
        add(item(409, "hush_vein", "HUSH VEIN", Category.REDSTONE, "Pale veins in the mould that hum when something runs or digs near them, and wake the crawlers", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_HUSH));
        add(item(410, "ember_vent", "EMBER VENT", Category.DECORATION, "A hot mouth in the Basalt Spires. Burns what stands on it", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowRuins.S_VENT));
        add(item(411, "raw_voidsilver", "RAW VOIDSILVER", Category.NATURAL_RESOURCES, "Smelt in a Rose Kiln into a Voidsilver Ingot", "MATERIALS").stack(64));
        add(item(412, "voidsilver_ingot", "VOIDSILVER INGOT", Category.NATURAL_RESOURCES, "Makes the Voidsilver tools and armour, the strongest in the Old Valley", "MATERIALS").stack(64));
        add(item(413, "gloamite_shard", "GLOAMITE SHARD", Category.NATURAL_RESOURCES, "A violet shard that holds a faint light", "MATERIALS").stack(64));
        add(item(414, "voidsilver_pickaxe", "VOIDSILVER PICKAXE", Category.TOOLS, "Craft: 3 Voidsilver Ingots + 2 sticks. Tier 6", "TOOLS").dur(2600).tool("PICKAXE", 6, 12.0f, 6f));
        add(item(415, "voidsilver_axe", "VOIDSILVER AXE", Category.TOOLS, "Craft: 3 Voidsilver Ingots + 2 sticks", "TOOLS").dur(2600).tool("AXE", 6, 12.0f, 9f));
        add(item(416, "voidsilver_shovel", "VOIDSILVER SHOVEL", Category.TOOLS, "Craft: 1 Voidsilver Ingot + 2 sticks", "TOOLS").dur(2600).tool("SHOVEL", 6, 12.0f, 5f));
        add(item(417, "voidsilver_hoe", "VOIDSILVER HOE", Category.TOOLS, "Craft: 2 Voidsilver Ingots + 2 sticks", "TOOLS").dur(2600).tool("HOE", 6, 12.0f, 1f));
        add(item(418, "voidsilver_sword", "VOIDSILVER SWORD", Category.WEAPONS, "Craft: 2 Voidsilver Ingots + 1 stick", "COMBAT").dur(2600).tool("SWORD", 6, 1.5f, 9f));
        armorSet(419, "voidsilver", "VOIDSILVER", 412, 4f, 9f, 7f, 4f);   // v0.1.24 voidsilver armour (material: Voidsilver Ingot)
        // v0.1.25 (append-only): The Hollow Awakens, the Void Storage Network (MarshintineVoidNet)
        add(item(423, "void_core", "VOID CORE", Category.REDSTONE, "Powers a Void Storage Network. Craft: a Void Eye ringed by Voidsilver and Gloamite", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidNet.S_CORE));
        add(item(424, "void_cable", "VOID CABLE", Category.REDSTONE, "Joins the parts of a Void Storage Network. Craft: a Voidsilver Ingot and 2 Gloamite (makes 8)", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidNet.S_CABLE));
        add(item(425, "void_drive", "VOID DRIVE", Category.REDSTONE, "Holds up to 4 Void Cells. Right-click with a cell to install it. Craft: Hollow Brick round a chest, Voidsilver below", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidNet.S_DRIVE));
        add(item(426, "void_terminal", "VOID TERMINAL", Category.REDSTONE, "Search, take and store everything on its network. Craft: glass, Gloamite and Voidsilver", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidNet.S_TERMINAL));
        add(item(427, "import_bus", "IMPORT BUS", Category.REDSTONE, "Pulls everything from a chest beside it into the network. Craft: a chest, Gloamite and Voidsilver", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidNet.S_IMPORT));
        add(item(428, "export_bus", "EXPORT BUS", Category.REDSTONE, "Sends one chosen item into a chest beside it (right-click it holding that item). Craft: a chest, an Amethyst and Voidsilver", "REDSTONE").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidNet.S_EXPORT));
        add(item(429, "void_cell_1k", "VOID CELL (1K)", Category.REDSTONE, "Stores 1,024 items in a Void Drive. Craft: 4 Gloamite and a Voidsilver Ingot", "REDSTONE").stack(16));
        add(item(430, "void_cell_8k", "VOID CELL (8K)", Category.REDSTONE, "Stores 8,192 items. Craft: 4 Void Cells (1K) and a Voidsilver Ingot", "REDSTONE").stack(16));
        add(item(431, "void_cell_64k", "VOID CELL (64K)", Category.REDSTONE, "Stores 65,536 items. Craft: 4 Void Cells (8K) and a Void Eye", "REDSTONE").stack(16));
        add(item(432, "airship_blueprint", "AIRSHIP BLUEPRINT", Category.MISCELLANEOUS, "Found in the holds of derelict Hollow airships. Used at an Airship Wright's Bench", "MATERIALS").stack(16));
        add(item(433, "wright_bench", "AIRSHIP WRIGHT'S BENCH", Category.DECORATION, "A shipwright's workbench, found on derelict Hollow airships", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineAirships.S_BENCH));
        // v0.1.26 (append-only): The Hollow Awakens, Highland airships (MarshintineAirships)
        add(item(434, "highland_airship", "HIGHLAND AIRSHIP", Category.TRANSPORT, "Built at an Airship Wright's Bench with a blueprint. Right-click open sky to launch it; right-click it to take the helm", "TRANSPORT").stack(1));
        add(item(435, "highland_cargo_ship", "HIGHLAND CARGO SHIP", Category.TRANSPORT, "Built at the bench (sneak + use) with 2 blueprints. Slower, with a 27-slot hold (sneak + use on deck)", "TRANSPORT").stack(1));
        add(item(436, "hanging_roots", "HANGING ROOTS", Category.BUILDING_MATERIALS, "Roots that hang in curtains under the Rootwood Hang. Three in a column make 3 ladders", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowDepths.S_ROOTS));
        add(item(437, "voidglass", "VOIDGLASS", Category.BUILDING_MATERIALS, "Violet crystal from the Crystal Shelf. It glows. Over a torch it makes a crystal lamp", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowDepths.S_VOIDGLASS));
        add(item(438, "glowmire_moss", "GLOWMIRE MOSS", Category.BUILDING_MATERIALS, "Teal moss of the Glowmire that glows softly", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowDepths.S_GLOWMOSS));
        add(item(439, "bleached_stem", "BLEACHED STEM", Category.BUILDING_MATERIALS, "A dead mushroom stem from the Ashen Hush. Four make 4 planks", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowDepths.S_BLEACHED));
        add(item(440, "cathedral_stone", "CATHEDRAL STONE", Category.BUILDING_MATERIALS, "Pale dressed stone of the Hollow Cathedral. Four hollow bricks make 4", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_ASHLAR));   // v0.1.36
        add(item(441, "carved_tracery", "CARVED TRACERY", Category.BUILDING_MATERIALS, "Stone carved with a quatrefoil. Four cathedral stone make 4", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_TRACERY));   // v0.1.36
        add(item(442, "slate_tiles", "SLATE TILES", Category.BUILDING_MATERIALS, "Fish-scale roof slates. Three slate in a row make 6", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_SLATE));   // v0.1.36
        add(item(443, "crimson_window", "CRIMSON WINDOW", Category.BUILDING_MATERIALS, "Stained voidglass in lead. It glows. Voidglass over rose dust makes 2", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_RED));   // v0.1.36
        add(item(444, "violet_window", "VIOLET WINDOW", Category.BUILDING_MATERIALS, "Stained voidglass in lead. It glows. Two voidglass in a column make 2", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_VIOLET));   // v0.1.36
        add(item(445, "amber_window", "AMBER WINDOW", Category.BUILDING_MATERIALS, "Stained voidglass in lead. It glows. Voidglass over a gloamite shard makes 2", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_AMBER));   // v0.1.36
        add(item(446, "cathedral_floor", "CATHEDRAL FLOOR", Category.BUILDING_MATERIALS, "Pale and dark marble squares. Cathedral stone and bone blocks crossed make 4", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_FLOOR));   // v0.1.36
        add(item(448, "music_disc_the_drowned_capital", "MUSIC DISC: THE DROWNED CAPITAL", Category.MISCELLANEOUS, "Ardcraig's treasury. A slow minor waltz for an empty court. Right-click a Highland Jukebox", "MISC").stack(1));   // v0.1.52
        add(item(449, "music_disc_glass_gardens", "MUSIC DISC: GLASS GARDENS", Category.MISCELLANEOUS, "Hollow ruins and airships. Celesta in a Lydian drift, like light through a dome. Right-click a Highland Jukebox", "MISC").stack(1));   // v0.1.52
        add(item(450, "music_disc_voidsilver", "MUSIC DISC: VOIDSILVER", Category.MISCELLANEOUS, "The Hollow Cathedral. A driving Phrygian pulse in low octaves. Right-click a Highland Jukebox", "MISC").stack(1));   // v0.1.52
        add(item(451, "nerostone", "NEROSTONE", Category.BUILDING_MATERIALS, "A synthetic sun: shines down like open daylight. Craft: a Crystal Lamp ringed by four Rose Gold Ingots", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineNeroStone.S_NEROSTONE));   // v0.1.62
        // v0.1.71 "The Farm": pumpkins, seeds, Highland crops and food, bone meal and compost
        add(item(453, "pumpkin", "PUMPKIN", Category.FARMING, "Wild pumpkin patches, or grown on a pumpkin stem. Shears carve it where it stands", "FARMING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintinePumpkins.S_PUMPKIN));
        add(item(454, "carved_pumpkin", "CARVED PUMPKIN", Category.DECORATION, "Carve a pumpkin with shears. Its face turns to you when placed", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintinePumpkins.S_CARVED));
        add(item(455, "jack_o_lantern", "JACK O'LANTERN", Category.DECORATION, "Craft: a Carved Pumpkin and a Rose Torch. Glows as bright as a torch", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintinePumpkins.S_JACK));
        add(item(456, "pumpkin_seeds", "PUMPKIN SEEDS", Category.FARMING, "Craft: a Pumpkin -> 4, or carve one. Plant on farmland; the stem sets pumpkins beside it", "FARMING"));
        add(item(457, "pumpkin_pie", "PUMPKIN PIE", Category.FOOD, "Craft: a Pumpkin, Sugar and an Egg", "FOOD").food(8));
        add(item(458, "barley_seeds", "BARLEY SEEDS", Category.FARMING, "Break heather ferns and wild grass, or harvest barley. Plant on farmland", "FARMING"));
        add(item(459, "neep", "NEEP", Category.FOOD, "Wild neeps in grassy country. Plant on farmland; frost-sweet in winter", "FOOD").food(3));
        add(item(460, "tattie", "TATTIE", Category.FOOD, "Wild tatties in grassy country. Plant on farmland, or bake by a fire", "FOOD").food(1));
        add(item(461, "baked_tattie", "BAKED TATTIE", Category.FOOD, "Bake a Tattie at a campfire or Rose Kiln", "FOOD").food(6));
        add(item(462, "clapshot", "CLAPSHOT", Category.FOOD, "Craft: a Neep and a Baked Tattie, mashed together", "FOOD").food(10));
        add(item(463, "bone_meal", "BONE MEAL", Category.FARMING, "Craft: a Bone -> 3. Hurries a crop on, or sprinkles flowers on grass", "FARMING"));
        add(item(464, "compost", "COMPOST", Category.FARMING, "Craft: any 4 leaves, saplings, ferns or flowers. Makes farmland rich for good", "FARMING"));
        add(item(465, "purified_water", "PURIFIED WATER", Category.FOOD, "Fill a Glass Vial at a Fountain of Elders on the Lopan Isles. Drink: heals you fully and clears poison", "FOOD").stack(16));   // v0.1.73
        add(item(466, "elder_stone", "ELDER STONE", Category.BUILDING_MATERIALS, "Carved stone of the Fountains of Elders on the Lopan Isles", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineLopan.S_ELDER));
        add(item(467, "rust_stone", "RUST STONE", Category.BUILDING_MATERIALS, "Banded stone of the Badlands' mesas", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBiomes174.S_RUST).mineReq("PICKAXE"));   // v0.1.74
        add(item(468, "ochre_stone", "OCHRE STONE", Category.BUILDING_MATERIALS, "Banded stone of the Badlands' mesas", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBiomes174.S_OCHRE).mineReq("PICKAXE"));
        add(item(469, "umber_stone", "UMBER STONE", Category.BUILDING_MATERIALS, "Banded stone of the Badlands' mesas", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBiomes174.S_UMBER).mineReq("PICKAXE"));
        add(item(470, "bleached_stone", "BLEACHED STONE", Category.BUILDING_MATERIALS, "Pale stone of the Badlands' cliffs and the Stone Spires", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBiomes174.S_BLEACHED).mineReq("PICKAXE"));
        add(item(471, "half_copper", "HALF COPPER", Category.MISCELLANEOUS, "The smallest coin of Marshintine, a copper cut in two. Found in old chests and on the fallen. Two make a Copper Coin at a crafting grid; lay one in a shrine's bowl for a short blessing", "MISC").stack(64));   // v0.1.75
        add(item(472, "copper_coin", "COPPER COIN", Category.MISCELLANEOUS, "Everyday money: many small places take nothing else. Nine make a Silver Plated Copper at a crafting grid, and one breaks into two Half Coppers", "MISC").stack(64));
        add(item(473, "silver_plated_copper", "SILVER PLATED COPPER", Category.MISCELLANEOUS, "A copper coin with a silver face. Nine make a Gold Plated Copper; one breaks into nine Copper Coins. Silver offerings atone for an offended shrine", "MISC").stack(64));
        add(item(474, "gold_plated_copper", "GOLD PLATED COPPER", Category.MISCELLANEOUS, "A copper coin with a gold face. Nine make a Platinum Crown; one breaks into nine Silver Plated Coppers", "MISC").stack(64));
        add(item(475, "platinum_crown", "PLATINUM CROWN", Category.MISCELLANEOUS, "The rarest coin of the realm, struck with a crown. One breaks into nine Gold Plated Coppers; offered at a shrine, its god's blessing lasts 25 minutes", "MISC").stack(64));
        add(item(476, "ember_garnet", "EMBER GARNET", Category.NATURAL_RESOURCES, "A blood-red gem from the basalt of the Ember Abyss (below Y -1400). Needs a rose crystal pickaxe or better. Makes the garnet tools", "MATERIALS").stack(64));   // v0.1.76
        add(item(477, "garnet_pickaxe", "GARNET PICKAXE", Category.TOOLS, "Craft: 3 Ember Garnets + 2 sticks. Tier 5, and still hot: what it digs comes out smelted", "TOOLS").dur(2100).tool("PICKAXE", 5, 11.0f, 6f));
        add(item(478, "garnet_axe", "GARNET AXE", Category.TOOLS, "Craft: 3 Ember Garnets + 2 sticks. What it cuts comes out smelted", "TOOLS").dur(2100).tool("AXE", 5, 11.0f, 9f));
        add(item(479, "garnet_shovel", "GARNET SHOVEL", Category.TOOLS, "Craft: 1 Ember Garnet + 2 sticks. Sand it digs comes out as glass", "TOOLS").dur(2100).tool("SHOVEL", 5, 11.0f, 5f));
        add(item(480, "garnet_hoe", "GARNET HOE", Category.TOOLS, "Craft: 2 Ember Garnets + 2 sticks", "TOOLS").dur(2100).tool("HOE", 5, 11.0f, 1f));
        add(item(481, "garnet_sword", "GARNET SWORD", Category.WEAPONS, "Craft: 2 Ember Garnets + 1 stick. What it strikes smoulders for 4 seconds", "COMBAT").dur(2100).tool("SWORD", 5, 1.5f, 8f));
        add(item(482, "ember_brick", "EMBER BRICK", Category.BUILDING_MATERIALS, "Craft: 4 Basalt round an Ember Garnet -> 4. The dark, red-seamed brick of the Keepers' forges", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineEmberForge.S_EMBER_BRICK).mineReq("PICKAXE"));
        add(item(483, "gloamite_pickaxe", "GLOAMITE PICKAXE", Category.TOOLS, "Craft: 3 Gloamite Shards + 2 sticks. Tier 5, the quickest in the Old Valley, and it glows in your hand", "TOOLS").dur(1600).tool("PICKAXE", 5, 14.0f, 6f));   // v0.1.77
        add(item(484, "gloamite_axe", "GLOAMITE AXE", Category.TOOLS, "Craft: 3 Gloamite Shards + 2 sticks. Glows in your hand", "TOOLS").dur(1600).tool("AXE", 5, 14.0f, 9f));
        add(item(485, "gloamite_shovel", "GLOAMITE SHOVEL", Category.TOOLS, "Craft: 1 Gloamite Shard + 2 sticks. Glows in your hand", "TOOLS").dur(1600).tool("SHOVEL", 5, 14.0f, 5f));
        add(item(486, "gloamite_hoe", "GLOAMITE HOE", Category.TOOLS, "Craft: 2 Gloamite Shards + 2 sticks. Glows in your hand", "TOOLS").dur(1600).tool("HOE", 5, 14.0f, 1f));
        add(item(487, "gloamite_sword", "GLOAMITE SWORD", Category.WEAPONS, "Craft: 2 Gloamite Shards + 1 stick. Glows in your hand", "COMBAT").dur(1600).tool("SWORD", 5, 1.6f, 8f));
        add(item(488, "lumen_moss", "LUMEN MOSS", Category.DECORATION, "Glowing moss from the undersides of the Underhangs, far below the Hollow's isles. Gives a cool light, placed or held", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowBelow.S_LUMEN_MOSS));
        add(item(489, "rift_shard", "RIFT SHARD", Category.NATURAL_RESOURCES, "A splinter of the void, left where a rift has closed or a Riftling has fallen. Rifts tear open on dark nights under the open sky", "MATERIALS").stack(64));   // v0.1.79
        add(item(490, "void_scar", "VOID SCAR", Category.BUILDING_MATERIALS, "Scorched, cracked stone where a rift opened, violet light in its cracks", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineVoidRifts.S_VOID_SCAR).mineReq("PICKAXE"));
        add(item(498, "abyssite", "ABYSSITE", Category.NATURAL_RESOURCES, "A deep indigo crystal from the seams of the Abyssal Spires, far below the Hollow's Underhangs. Needs a tier-5 pickaxe", "MATERIALS").stack(64));   // v0.1.82
        add(item(499, "abyssite_pickaxe", "ABYSSITE PICKAXE", Category.TOOLS, "Craft: 3 Abyssite + 2 sticks. Tier 6. Digs a two-high tunnel (sneak to dig one block)", "TOOLS").dur(2600).tool("PICKAXE", 6, 10.0f, 6f));
        add(item(500, "abyssite_axe", "ABYSSITE AXE", Category.TOOLS, "Craft: 3 Abyssite + 2 sticks. Tier 6", "TOOLS").dur(2600).tool("AXE", 6, 10.0f, 9f));
        add(item(501, "abyssite_shovel", "ABYSSITE SHOVEL", Category.TOOLS, "Craft: 1 Abyssite + 2 sticks. Digs two blocks at once (sneak to dig one)", "TOOLS").dur(2600).tool("SHOVEL", 6, 10.0f, 5f));
        add(item(502, "abyssite_hoe", "ABYSSITE HOE", Category.TOOLS, "Craft: 2 Abyssite + 2 sticks", "TOOLS").dur(2600).tool("HOE", 6, 10.0f, 1f));
        add(item(503, "abyssite_sword", "ABYSSITE SWORD", Category.WEAPONS, "Craft: 2 Abyssite + 1 stick. Heals you whenever it finishes a creature off", "COMBAT").dur(2600).tool("SWORD", 6, 1.6f, 8.5f));
        add(item(504, "gloom_membrane", "GLOOM MEMBRANE", Category.NATURAL_RESOURCES, "Dark wing-skin from a Gloomray, one spot still glowing. Four round a piece of abyssite make an Abyss Lantern", "MATERIALS").stack(64));   // v0.1.83
        add(item(505, "abyss_lantern", "ABYSS LANTERN", Category.TOOLS, "Craft: gloom membrane on the four sides of a piece of abyssite. Held, the brightest light you can carry, and Gloomrays will not swoop at you", "TOOLS").stack(1));   // v0.1.83
        add(item(506, "rootheart", "ROOTHEART", Category.FOOD, "Soft glowing pith from the bulb at the end of a spire's root. The most filling thing to eat in the Hollow", "FOOD").food(9).stack(64));   // v0.1.85
        add(item(507, "abyss_root", "ABYSS ROOT", Category.BUILDING_MATERIALS, "Dark fibrous root-stone from under the Abyssal Spires", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineAbyss.S_ABYSS_ROOT));   // v0.1.85
        add(item(508, "glimmer_dust", "GLIMMER DUST", Category.NATURAL_RESOURCES, "Soft golden dust from a Lantern Moth's wings. Four round a block of clear glass make a Moth Jar", "MATERIALS").stack(64));   // v0.1.86
        add(item(509, "moth_jar", "MOTH JAR", Category.DECORATION, "Craft: glimmer dust on the four sides of clear glass. A lamp as bright as a crystal lamp, with moths drifting inside", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineLanternMoths.S_MOTH_JAR));   // v0.1.86
        add(item(510, "rootwood_pickaxe", "ROOTWOOD PICKAXE", Category.TOOLS, "Craft: 3 Abyss Root + 2 sticks. Tier 4. Now and then the root drinks from the stone and feeds you", "TOOLS").dur(1200).tool("PICKAXE", 4, 8.0f, 4f));   // v0.1.87
        add(item(511, "rootwood_axe", "ROOTWOOD AXE", Category.TOOLS, "Craft: 3 Abyss Root + 2 sticks. Tier 4. Now and then it feeds you", "TOOLS").dur(1200).tool("AXE", 4, 8.0f, 7f));
        add(item(512, "rootwood_shovel", "ROOTWOOD SHOVEL", Category.TOOLS, "Craft: 1 Abyss Root + 2 sticks. Tier 4. Now and then it feeds you", "TOOLS").dur(1200).tool("SHOVEL", 4, 8.0f, 3.5f));
        add(item(513, "rootwood_hoe", "ROOTWOOD HOE", Category.TOOLS, "Craft: 2 Abyss Root + 2 sticks", "TOOLS").dur(1200).tool("HOE", 4, 8.0f, 1f));
        add(item(514, "rootwood_sword", "ROOTWOOD SWORD", Category.WEAPONS, "Craft: 2 Abyss Root + 1 stick. Each creature it finishes off feeds you", "COMBAT").dur(1200).tool("SWORD", 4, 1.6f, 6.5f));
        add(item(515, "heartseed", "HEARTSEED", Category.NATURAL_RESOURCES, "The Rootmother's seed, warm in the hand. Carry it and you heal a point every four seconds", "MATERIALS").stack(1));   // v0.1.88
        add(item(516, "twinheart", "TWINHEART", Category.NATURAL_RESOURCES, "The Void Heart and the Heartseed made one. Carried: your recall crosses worlds, you heal a point every two seconds, and your health rises to forty", "MATERIALS").stack(1));   // v0.1.89
        add(item(517, "heartsteel", "HEARTSTEEL", Category.NATURAL_RESOURCES, "A rift shard, abyssite and a rootheart in a row forge two. The sky's tears and the deep's roots bound together", "MATERIALS").stack(64));
        add(item(518, "heartsteel_pickaxe", "HEARTSTEEL PICKAXE", Category.TOOLS, "Craft: 3 Heartsteel + 2 sticks. Tier 7. Tunnels like abyssite and pockets what it digs like the rift tools", "TOOLS").dur(4000).tool("PICKAXE", 7, 14.0f, 7f));
        add(item(519, "heartsteel_axe", "HEARTSTEEL AXE", Category.TOOLS, "Craft: 3 Heartsteel + 2 sticks. Tier 7. Pockets what it cuts", "TOOLS").dur(4000).tool("AXE", 7, 14.0f, 10f));
        add(item(520, "heartsteel_shovel", "HEARTSTEEL SHOVEL", Category.TOOLS, "Craft: 1 Heartsteel + 2 sticks. Tier 7. Tunnels and pockets", "TOOLS").dur(4000).tool("SHOVEL", 7, 14.0f, 6f));
        add(item(521, "heartsteel_hoe", "HEARTSTEEL HOE", Category.TOOLS, "Craft: 2 Heartsteel + 2 sticks. Tier 7", "TOOLS").dur(4000).tool("HOE", 7, 14.0f, 1f));
        add(item(522, "heartsteel_sword", "HEARTSTEEL SWORD", Category.WEAPONS, "Craft: 2 Heartsteel + 1 stick. Throws what it strikes, and heals you on a kill", "COMBAT").dur(4000).tool("SWORD", 7, 1.6f, 10f));
        add(item(523, "enchanted_book", "ENCHANTED BOOK", Category.TOOLS, "Bind a book at the rune altar for experience levels and rose dust, or find one in old chests. Lay it on an anvil beside an item to give the item its enchantments", "TOOLS").stack(1));   // v0.1.92
        add(item(524, "repair_shard", "REPAIR SHARD", Category.BUILDING_MATERIALS, "Craft: a cobalt ingot over Highland Slate makes two. At an anvil, each mends a quarter of a tool, broken ones too", "MATERIALS"));   // v0.1.92
        add(item(525, "highland_anvil", "HIGHLAND ANVIL", Category.DECORATION, "Craft: three cobalt ingots, one in the middle, three slate along the bottom. Mend tools with repair shards, put enchanted books onto items, join books", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineAnvil.S_ANVIL).mineReq("PICKAXE"));   // v0.1.92
        add(item(526, "zephyrite", "ZEPHYRITE", Category.BUILDING_MATERIALS, "A blue gem from Zephyrite ore in the Sky's Skystone. Needs a stone pickaxe or better", "MATERIALS"));   // v0.1.94
        add(item(527, "sunshard", "SUNSHARD", Category.BUILDING_MATERIALS, "A warm, glowing shard from Sunshard ore deep in the Sky's isles. Needs an iron pickaxe or better", "MATERIALS"));
        add(item(528, "sky_brick", "SKY BRICK", Category.BUILDING_MATERIALS, "The pale, gold-trimmed stone of the old Sky Gates. Craft: four smooth stone and a Zephyrite make four. Mends a gate's broken ring", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSky.S_SKY_BRICK).mineReq("PICKAXE"));
        add(item(529, "sky_key", "SKY KEY", Category.TOOLS, "Craft: three feathers and an iron ingot. Use it on a whole Sky Gate ring to wake the gate", "TOOLS").stack(16));
        add(item(530, "skyroot_log", "SKYROOT LOG", Category.BUILDING_MATERIALS, "Pale wood from the Sky's trees. Craft into four Skyroot Planks", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSky.S_SKYROOT_LOG));
        add(item(531, "skyroot_planks", "SKYROOT PLANKS", Category.BUILDING_MATERIALS, "Craft: one Skyroot Log makes four. Works like any planks: sticks, a workbench", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSky.S_SKYROOT_PLANKS));
        add(item(554, "springcloud", "SPRINGCLOUD", Category.BUILDING_MATERIALS, "A blue cloud that throws you back up when you land on it. Sneak to land softly. Craft: four Cloudbank and a Zephyrite make four", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineAerclouds.S_SPRING));   /* v0.1.102 */
        add(item(555, "driftcloud", "DRIFTCLOUD", Category.BUILDING_MATERIALS, "A warm gold cloud: fall towards it and you sink the last eight blocks like a feather. Craft: four Cloudbank and a Sunshard make four", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineAerclouds.S_DRIFT));   /* v0.1.102 */
        add(item(556, "sky_forge", "SKY FORGE", Category.DECORATION, "The Eonfolk's forge. Lay a weapon or tool with Zephyrite (ranks I-III) or Sunshard (IV-V) to Skyforge it: each rank hits 1 harder and digs 6% faster. Craft: Sky Brick, Sunshard, Sky Brick / Zephyrite, Highland Anvil, Zephyrite / three Sky Brick", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSkyForge.S_FORGE).mineReq("PICKAXE"));   /* v0.1.108 */
        add(item(557, "bloom_seeds", "BLOOM SEEDS", Category.NATURAL_RESOURCES, "Plant on farmland. Found in the Sky's ferns and its old farmsteads. Grows bloomgrain; at full pace only in the Sky", "MATERIALS"));   /* v0.1.109 */
        add(item(558, "bloomgrain", "BLOOMGRAIN", Category.NATURAL_RESOURCES, "Pale grain with blossom heads, grown from bloom seeds. Three in a row bake a bloomer loaf", "MATERIALS"));
        add(item(559, "bloomer_bread", "BLOOMER BREAD", Category.FOOD, "Craft: three bloomgrain in a row. The Sky farmers' daily loaf", "FOOD").food(7));
        add(item(560, "sky_carrot", "SKY CARROT", Category.FOOD, "Plant on farmland, or eat. Grows at full pace only in the Sky", "FOOD").food(3));
        add(item(561, "golden_carrot", "GOLDEN CARROT", Category.FOOD, "Craft: a sky carrot ringed with eight Astral Gold. Very filling", "FOOD").food(9));
        add(item(562, "melon_seeds", "MELON SEEDS", Category.NATURAL_RESOURCES, "Plant on farmland: the stem sets melons on the soil beside it. Craft: one melon slice", "MATERIALS"));
        add(item(563, "melon_slice", "MELON SLICE", Category.FOOD, "Craft: one melon makes seven", "FOOD").food(2));
        add(item(564, "melon", "MELON", Category.BUILDING_MATERIALS, "A striped Sky melon. Craft into seven slices", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSkyFarm.S_MELON));
        add(item(565, "glow_berries", "GLOW BERRIES", Category.FOOD, "Picked from the glowvines under the isles. Eat them, or hold them up to the underside of a block to hang a new vine", "FOOD").food(2));
        armorSet(566, "harvesters", "HARVESTER'S", 558, 1f, 2f, 2f, 1f);   /* v0.1.110: bloomgrain-woven; each piece a 15% chance of a double harvest, the set 75% */
        add(item(570, "eloyion_wings", "ELOYION WINGS", Category.ARMOR, "The wings of an anruni Eloyion, a guardian of Eon. Worn on the back (the chest slot): tap jump twice to fly. Found only in the Shattered Tower's Crown Treasury, and rarely there", "COMBAT").armor(5f));   /* v0.1.110 */
        add(item(571, "heart_shard", "HEART SHARD", Category.MISCELLANEOUS, "A splinter of a living heart. Three monsters in a hundred drop one, and every boss leaves two to four. Four round a glass vial make a Heartglass Canister", "MISC"));   /* v0.1.112 */
        add(item(572, "heartglass_canister", "HEARTGLASS CANISTER", Category.MISCELLANEOUS, "Use it to gain a heart for good (up to ten). Four Heart Shards in a plus round a glass vial", "MISC").stack(16));   /* v0.1.112 */
        add(item(573, "eon_canister", "EON CANISTER", Category.MISCELLANEOUS, "Use it to gain two hearts for good (up to five). A Heartglass Canister ringed with Sunshard and Astral Gold, or found in the Sky's richest chests", "MISC").stack(16));   /* v0.1.112 */
        add(item(574, "highland_satchel", "HIGHLAND SATCHEL", Category.ARMOR, "Back slot: opens an 18-slot backpack without carrying one. Eight leather round a string", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(575, "drovers_rucksack", "DROVER'S RUCKSACK", Category.ARMOR, "Back slot: a backpack of 27 slots. Eight leather round a Highland Satchel", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(576, "delvers_pack", "DELVER'S PACK", Category.ARMOR, "Back slot: a backpack of 36 slots. Eight cobalt round a Drover's Rucksack", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(577, "heartglass_locket", "HEARTGLASS LOCKET", Category.ARMOR, "Amulet: two extra hearts while worn. Three string over rose gold, with a Heart Shard below", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(578, "amulet_of_the_furrow", "AMULET OF THE FURROW", Category.ARMOR, "Amulet of Brigh of the Furrow: a further 25% chance of a double harvest. Three string over rose gold, with bloomgrain below", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(579, "seekers_amulet", "SEEKER'S AMULET", Category.ARMOR, "Amulet: a quarter more experience. Three string over cobalt, with an amethyst below", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(580, "warding_amulet", "WARDING AMULET", Category.ARMOR, "Amulet: blows land 12% softer. Three string over cobalt, with Zephyrite below", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(581, "stags_ring", "STAG'S RING", Category.ARMOR, "Ring: walk and run 10% faster (two rings, 20%). Four rose gold round an amethyst", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(582, "miners_band", "MINER'S BAND", Category.ARMOR, "Ring: dig 20% faster (two rings, 40%). Four cobalt round an amethyst", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(583, "ember_ring", "EMBER RING", Category.ARMOR, "Ring: fire and lava burn half as much, and two rings not at all. Four rose gold round a Sunshard", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(584, "loch_ring", "LOCH RING", Category.ARMOR, "Ring: a breath lasts twice as long under water (two rings, four times). Four cobalt round a glass vial", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(585, "duelists_ring", "DUELIST'S RING", Category.ARMOR, "Ring: one more damage with every blow. Four cobalt round a bone", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(586, "foragers_belt", "FORAGER'S BELT", Category.ARMOR, "Belt: loose items fly to you from three times as far. String, leather round a cobalt buckle, string", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(587, "drovers_belt", "DROVER'S BELT", Category.ARMOR, "Belt: hunger drains 30% slower. String, leather round a loaf of barley bread, string", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(588, "girdle_of_the_hearth", "GIRDLE OF THE HEARTH", Category.ARMOR, "Belt: mends a half-heart every twelve seconds. String, leather round a Heart Shard, string", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(589, "feather_charm", "FEATHER CHARM", Category.ARMOR, "Charm: falls hurt half as much (two charms, a quarter). A string over two feathers", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(590, "luckpenny_charm", "LUCKPENNY CHARM", Category.ARMOR, "Charm: an old coin of the four kingdoms. Monsters you slay have a 15% chance of more loot. A string over two rose gold", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(591, "hares_foot_charm", "HARE'S-FOOT CHARM", Category.ARMOR, "Charm: jump a little higher. A string over leather and a feather", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(592, "rowan_charm", "ROWAN CHARM", Category.ARMOR, "Charm: a rowan twig with its red berries, against the dark. Blows land 10% softer. A string over a stick and glow berries", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(593, "wolf_fang_charm", "WOLF-FANG CHARM", Category.ARMOR, "Charm: one more damage with every blow. A string over two bones", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(594, "fishers_cap", "FISHER'S CAP", Category.ARMOR, "Head: fish bite 60% sooner. Five leather over a fishing rod", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(595, "highland_circlet", "HIGHLAND CIRCLET", Category.ARMOR, "Head: mends a half-heart every eight seconds. Five rose gold over a Heart Shard", "COMBAT").stack(1));   /* v0.1.112 */
        add(item(596, "music_disc_featherfall", "MUSIC DISC: FEATHERFALL", Category.MISCELLANEOUS, "Sky Crypt and Sky Outpost chests. A bright, bouncing pluck over a warm sub bass. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.114 */
        add(item(597, "music_disc_lullaby_for_the_eloyion", "MUSIC DISC: LULLABY FOR THE ELOYION", Category.MISCELLANEOUS, "The Shattered Tower's reliquaries. A slow minor lullaby of sub bass, felt piano and celesta. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.114 */
        add(item(598, "music_disc_knights_of_yemora", "MUSIC DISC: THE KNIGHTS OF YEMORA", Category.MISCELLANEOUS, "The Archive of Yemora. A Dorian waltz for five who gave their souls. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.114 */
        add(item(599, "music_disc_through_the_sky_gate", "MUSIC DISC: THROUGH THE SKY GATE", Category.MISCELLANEOUS, "Temples of Eon. Lydian chimes climbing over a held bass. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.114 */
        add(item(600, "salmon", "ATLANTIC SALMON", Category.FISHING, "Rivers and lochs of the Highlands, leaping. Cook it in a Rose Kiln", "FOOD").food(3));   /* v0.1.116 */
        add(item(601, "cooked_salmon", "COOKED SALMON", Category.FOOD, "Atlantic Salmon, cooked. Filling", "FOOD").food(7));   /* v0.1.116 */
        add(item(602, "pike", "LOCH PIKE", Category.FISHING, "Lurks in peat-bog lochs and still waters. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(603, "cooked_pike", "COOKED PIKE", Category.FOOD, "Loch Pike, cooked. Filling", "FOOD").food(6));   /* v0.1.116 */
        add(item(604, "arctic_char", "ARCTIC CHAR", Category.FISHING, "Cold rivers and frozen shores. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(605, "cooked_arctic_char", "COOKED CHAR", Category.FOOD, "Arctic Char, cooked. Filling", "FOOD").food(6));   /* v0.1.116 */
        add(item(606, "herring", "HERRING", Category.FISHING, "Shoals in every sea; the silver darlings of Lopan. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(607, "kipper", "KIPPER", Category.FOOD, "Herring, cooked. Filling", "FOOD").food(6));   /* v0.1.116 */
        add(item(608, "mackerel", "MACKEREL", Category.FISHING, "Striped and quick, in warm and temperate seas. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(609, "cooked_mackerel", "COOKED MACKEREL", Category.FOOD, "Mackerel, cooked. Filling", "FOOD").food(6));   /* v0.1.116 */
        add(item(610, "lopan_crab", "LOPAN CRAB", Category.FISHING, "Scuttles in the kelp and coral. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(611, "dressed_crab", "DRESSED CRAB", Category.FOOD, "Lopan Crab, cooked. Filling", "FOOD").food(8));   /* v0.1.116 */
        add(item(612, "skyfin", "SKYFIN", Category.FISHING, "Swims the Sky's ponds on wide fins. Cook it in a Rose Kiln", "FOOD").food(3));   /* v0.1.116 */
        add(item(613, "cooked_skyfin", "COOKED SKYFIN", Category.FOOD, "Skyfin, cooked. Filling", "FOOD").food(7));   /* v0.1.116 */
        add(item(614, "cloud_carp", "CLOUD CARP", Category.FISHING, "Fat, golden and lazy, in the Sky's ponds. Cook it in a Rose Kiln", "FOOD").food(3));   /* v0.1.116 */
        add(item(615, "cooked_cloud_carp", "COOKED CLOUD CARP", Category.FOOD, "Cloud Carp, cooked. Filling", "FOOD").food(8));   /* v0.1.116 */
        add(item(616, "gloomfish", "GLOOMFISH", Category.FISHING, "Hunts the Hollow's waters by its own light. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(617, "cooked_gloomfish", "COOKED GLOOMFISH", Category.FOOD, "Gloomfish, cooked. Filling", "FOOD").food(6));   /* v0.1.116 */
        add(item(618, "voidling_eel", "VOIDLING EEL", Category.FISHING, "Slides through the Hollow's dark pools. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(619, "smoked_eel", "SMOKED EEL", Category.FOOD, "Voidling Eel, cooked. Filling", "FOOD").food(7));   /* v0.1.116 */
        add(item(620, "mistfish", "MISTFISH", Category.FISHING, "Half there and half not, in the Misty Veil. Cook it in a Rose Kiln", "FOOD").food(2));   /* v0.1.116 */
        add(item(621, "cooked_mistfish", "COOKED MISTFISH", Category.FOOD, "Mistfish, cooked. Filling", "FOOD").food(6));   /* v0.1.116 */
        add(item(622, "cobalt_rod", "COBALT ROD", Category.FISHING, "A Fishing Rod bound in cobalt: fish bite 15% sooner. A Fishing Rod between two cobalt ingots", "TOOLS").dur(160).stack(1).tool("ROD", 0, 1f, 1f));   /* v0.1.116 */
        add(item(623, "sky_rod", "SKY ROD", Category.FISHING, "A Cobalt Rod set with Zephyrite and a feather: fish bite 35% sooner, a little more treasure. Two Zephyrite round a Cobalt Rod, a feather above", "TOOLS").dur(320).stack(1).tool("ROD", 0, 1f, 1f));   /* v0.1.116 */
        add(item(624, "loch_pearl", "LOCH PEARL", Category.MISCELLANEOUS, "A pale pearl from the deep lochs and the sea floor. A fishing treasure. Set it in rose gold for a Pearl Ring", "MISC"));   /* v0.1.117 */
        add(item(625, "anglers_charm", "ANGLER'S CHARM", Category.ARMOR, "Charm: fishing treasure three points likelier (two charms, six). A string over a feather and a loch trout", "COMBAT").stack(1));   /* v0.1.117 */
        add(item(626, "pearl_ring", "PEARL RING", Category.ARMOR, "Ring: fish bite 12% sooner (two rings, 24%). Four rose gold round a Loch Pearl", "COMBAT").stack(1));   /* v0.1.117 */
        add(item(627, "tidewarden_amulet", "TIDEWARDEN AMULET", Category.ARMOR, "Amulet of Scortin Van Douric, Knight of the Sea: fishing treasure five points likelier, and bigger catches. Found, never made", "COMBAT").stack(1));   /* v0.1.117 */
        add(item(628, "netmakers_belt", "NET-MAKER'S BELT", Category.ARMOR, "Belt of knotted net cord: one catch of fish in five comes up doubled. String, leather round a string buckle, string", "COMBAT").stack(1));   /* v0.1.117 */
        add(item(629, "music_disc_under_the_hill", "MUSIC DISC: UNDER THE HILL", Category.MISCELLANEOUS, "Mineshaft and geode chests. A slow drone with drips of pluck, like water in a cave. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.126 */
        add(item(633, "music_disc_silver_and_salt", "MUSIC DISC: SILVER & SALT", Category.MISCELLANEOUS, "The Misty Veil's ruins. A tide of pluck notes over a silver drone. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.128 */
        add(item(635, "music_disc_the_five_knights", "MUSIC DISC: THE FIVE KNIGHTS", Category.MISCELLANEOUS, "The Fortress of Yemora. A slow lament for the five who bound Lord Vesprinc away. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.131 */
        add(item(641, "void_star", "VOID STAR", Category.MISCELLANEOUS, "A little black sun with violet light at its points. The Undercity Stations ran on these", "MISC").stack(1));   /* v0.1.136 */
        add(item(638, "mpn_sky_panel", "MPN SKY PANEL", Category.BUILDING_MATERIALS, "A painted piece of the false sky from an Undercity Station's vault", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineUndercity.S_SKY_PANEL));   /* v0.1.136 */
        add(item(642, "chiseled_bookshelf", "CHISELED BOOKSHELF", Category.BUILDING_MATERIALS, "Holds six books; use it with a book to shelve it, empty-handed to take one", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineLibrary.S_SHELF));   /* v0.1.142 */
        add(item(643, "lectern", "LECTERN", Category.BUILDING_MATERIALS, "Set a book on it for anyone to read; crouch and use it to take the book back", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineLibrary.S_LECTERN));   /* v0.1.142 */
        add(item(644, "writers_table", "WRITER'S TABLE", Category.DECORATION, "Use it holding a book or scroll to dye its paper and ink", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineWriting.S_TABLE));   /* v0.1.143 */
        add(item(645, "scroll", "SCROLL", Category.TOOLS, "Write on it one tall page at a time; embed a map; sign it", "TOOLS").stack(1));   /* v0.1.143 */
        add(item(646, "written_scroll", "WRITTEN SCROLL", Category.TOOLS, "A signed scroll", "TOOLS").stack(1));   /* v0.1.143 */
        add(item(647, "enchanted_scroll", "ENCHANTED SCROLL", Category.TOOLS, "One enchantment, weaker than a book's; use it at an anvil", "TOOLS").stack(1));   /* v0.1.145 */
        add(item(648, "waystation", "WAYSTATION", Category.DECORATION, "Use it to wake it: every woken waystation is linked in the Worlds Waystones", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineWaystations.S_BASE));   /* v0.1.146 */
        add(item(649, "warp_scroll", "WARP SCROLL", Category.TOOLS, "Read it to warp to the waystation it is bound to", "TOOLS").stack(1));   /* v0.1.146 */
        // v0.1.150 Bees and Honey
        add(item(650, "bee_nest", "BEE NEST", Category.DECORATION, "Hangs on meadow trees with bees inside. Break it with Silk Touch to keep them", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBees.S_NEST).stack(64));
        add(item(651, "beehive", "BEEHIVE", Category.DECORATION, "Craft: 6 Timber Planks round 3 Honeycomb. Up to three bees live in it. A campfire under it keeps them calm", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBees.S_HIVE).stack(64));
        add(item(652, "honeycomb", "HONEYCOMB", Category.MISCELLANEOUS, "Shears on a full hive give three. Render it in the Rose Kiln for beeswax", "MATERIALS").stack(64));
        add(item(653, "honey_bottle", "HONEY BOTTLE", Category.FOOD, "Drink it any time: fills hunger and clears poison. Leaves the bottle", "FOOD").stack(16));
        add(item(654, "glass_bottle", "GLASS BOTTLE", Category.TOOLS, "Craft: 3 Clear Glass in a V -> 3. Fill it with honey from a full hive", "TOOLS").stack(64));
        add(item(655, "beeswax", "BEESWAX", Category.MISCELLANEOUS, "Honeycomb rendered in the Rose Kiln. For candles, and for waxing copper", "MATERIALS").stack(64));
        add(item(656, "honey_block", "HONEY BLOCK", Category.BUILDING_MATERIALS, "Craft: 4 Honey Bottles. Sticky: slow to walk on, slides you gently down its sides", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBees.S_HONEY));
        add(item(657, "honeycomb_block", "HONEYCOMB BLOCK", Category.BUILDING_MATERIALS, "Craft: 4 Honeycomb", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBees.S_COMB));
        add(item(658, "beeswax_block", "BEESWAX BLOCK", Category.BUILDING_MATERIALS, "Craft: 4 Beeswax", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBees.S_WAX));
        add(item(659, "bee_jar", "BEE JAR", Category.TOOLS, "Craft: 4 Clear Glass round a Honeycomb. Use it on a bee to catch it", "TOOLS").stack(16));
        add(item(660, "bee_in_a_jar", "BEE IN A JAR", Category.TOOLS, "Let it go on a block, or straight into a hive", "TOOLS").stack(1));
        add(item(661, "honey_extractor", "HONEY EXTRACTOR", Category.TOOLS, "Set it against a hive with a chest beside it: it bottles the honey into the chest by itself", "TOOLS").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineBees.S_EXTRACTOR));
        add(item(662, "beeswax_candle", "BEESWAX CANDLE", Category.DECORATION, "Craft: String over Beeswax. Place up to four in a block; light with Flint and Steel or a Rose Torch, snuff with an empty hand", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(0, 1, false)).stack(64));   /* v0.1.151 Lights of the Realm: beeswax candles in sixteen colours */
        add(item(663, "bone_candle", "BONE WHITE CANDLE", Category.DECORATION, "Craft: any candle + Bone. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(1, 1, false)).stack(64));
        add(item(664, "charcoal_candle", "CHARCOAL CANDLE", Category.DECORATION, "Craft: any candle + Charcoal. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(2, 1, false)).stack(64));
        add(item(665, "heather_candle", "HEATHER CANDLE", Category.DECORATION, "Craft: any candle + Heather Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(3, 1, false)).stack(64));
        add(item(666, "berry_candle", "BERRY RED CANDLE", Category.DECORATION, "Craft: any candle + Berry Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(4, 1, false)).stack(64));
        add(item(667, "sulfur_candle", "SULFUR YELLOW CANDLE", Category.DECORATION, "Craft: any candle + Sulfur Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(5, 1, false)).stack(64));
        add(item(668, "rose_pink_candle", "ROSE PINK CANDLE", Category.DECORATION, "Craft: any candle + Rose Pink Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(6, 1, false)).stack(64));
        add(item(669, "sea_cyan_candle", "SEA CYAN CANDLE", Category.DECORATION, "Craft: any candle + Sea Cyan Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(7, 1, false)).stack(64));
        add(item(670, "peat_amber_candle", "PEAT AMBER CANDLE", Category.DECORATION, "Craft: any candle + Peat Amber Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(8, 1, false)).stack(64));
        add(item(671, "moss_candle", "MOSS GREEN CANDLE", Category.DECORATION, "Craft: any candle + Sulfur Dye + Sea Cyan Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(9, 1, false)).stack(64));
        add(item(672, "loch_blue_candle", "LOCH BLUE CANDLE", Category.DECORATION, "Craft: any candle + Sea Cyan Dye + Heather Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(10, 1, false)).stack(64));
        add(item(673, "slate_grey_candle", "SLATE GREY CANDLE", Category.DECORATION, "Craft: any candle + Bone + Charcoal. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(11, 1, false)).stack(64));
        add(item(674, "mist_candle", "MIST CANDLE", Category.DECORATION, "Craft: any candle + Bone + Sea Cyan Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(12, 1, false)).stack(64));
        add(item(675, "thistle_candle", "THISTLE CANDLE", Category.DECORATION, "Craft: any candle + Heather Dye + Rose Pink Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(13, 1, false)).stack(64));
        add(item(676, "bracken_candle", "BRACKEN CANDLE", Category.DECORATION, "Craft: any candle + Peat Amber Dye + Charcoal. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(14, 1, false)).stack(64));
        add(item(677, "gorse_candle", "GORSE GOLD CANDLE", Category.DECORATION, "Craft: any candle + Sulfur Dye + Peat Amber Dye. Up to four in a block; each lit candle gives a little warm light", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(15, 1, false)).stack(64));
        add(item(678, "sea_lamp", "SEA LAMP", Category.DECORATION, "Craft: 4 Glass, 4 Sea Shards round Glow Dust. Full, cool sea-green light, under water or above it", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineLamps.S_SEA_LAMP).stack(64));
        add(item(679, "marshstone_lamp", "MARSHSTONE LAMP", Category.DECORATION, "Craft: 4 Slate, 4 Marshdust round Glow Dust -> 2. A Marshdust heart in carved slate: always lit, needs no power", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineLamps.S_MARSHSTONE_LAMP).stack(64));
        add(item(680, "dyeable_candle", "DYEABLE CANDLE", Category.DECORATION, "Craft: Bone White Candle + Beeswax. White; craft it with 1 to 8 dyes to mix any colour from #000000 to #FFFFFF", "DECORATION").place(MarshintineStates114.CLUSTER_HOST).placeMeta(MarshintineLamps.candleMeta(MarshintineLamps.CUSTOM, 1, false)).stack(64));
        add(item(681, "bone_white_dye", "BONE WHITE DYE", Category.DECORATION, "Craft: Bone Meal -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));   /* v0.1.151 Dyes of the Highlands: 44 new dyes, 50 in all */
        add(item(682, "charcoal_black_dye", "CHARCOAL BLACK DYE", Category.DECORATION, "Craft: Charcoal -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(683, "flint_grey_dye", "FLINT GREY DYE", Category.DECORATION, "Craft: Flint -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(684, "ash_grey_dye", "ASH GREY DYE", Category.DECORATION, "Craft: Highland Ash -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(685, "tattie_cream_dye", "TATTIE CREAM DYE", Category.DECORATION, "Craft: Tattie -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(686, "straw_dye", "STRAW DYE", Category.DECORATION, "Craft: Highland Wheat -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(687, "sandstone_buff_dye", "SANDSTONE BUFF DYE", Category.DECORATION, "Craft: Sandstone -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(688, "gorse_yellow_dye", "GORSE YELLOW DYE", Category.DECORATION, "Craft: Gorse -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(689, "autumn_gold_dye", "AUTUMN GOLD DYE", Category.DECORATION, "Craft: Golden Leaf Litter -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(690, "glowberry_gold_dye", "GLOWBERRY GOLD DYE", Category.DECORATION, "Craft: Glow Berries -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(691, "lichen_lime_dye", "LICHEN LIME DYE", Category.DECORATION, "Craft: Glowing Cave Lichen -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(692, "pumpkin_orange_dye", "PUMPKIN ORANGE DYE", Category.DECORATION, "Craft: Carved Pumpkin -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(693, "tangerine_dye", "TANGERINE DYE", Category.DECORATION, "Craft: Sky Carrot -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(694, "terracotta_dye", "TERRACOTTA DYE", Category.DECORATION, "Craft: Sea Clay -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(695, "rust_dye", "RUST DYE", Category.DECORATION, "Craft: Iron Scraps -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(696, "mushroom_brown_dye", "MUSHROOM BROWN DYE", Category.DECORATION, "Craft: Brown Mushroom Cap -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(697, "fawn_dye", "FAWN DYE", Category.DECORATION, "Craft: Brown Toadstool -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(698, "reed_khaki_dye", "REED KHAKI DYE", Category.DECORATION, "Craft: Loch Sugar Reeds -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(699, "toadstool_scarlet_dye", "TOADSTOOL SCARLET DYE", Category.DECORATION, "Craft: Red Toadstool -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(700, "garnet_crimson_dye", "GARNET CRIMSON DYE", Category.DECORATION, "Craft: Ember Garnet -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(701, "watermelon_dye", "WATERMELON DYE", Category.DECORATION, "Craft: 2 Melon Slices side by side -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(702, "coral_pink_dye", "CORAL PINK DYE", Category.DECORATION, "Craft: Pink Coral -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(703, "coral_salmon_dye", "CORAL SALMON DYE", Category.DECORATION, "Craft: Coral Fan -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(704, "blossom_pink_dye", "BLOSSOM PINK DYE", Category.DECORATION, "Craft: Cherry Blossom Leaves -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(705, "rose_quartz_dye", "ROSE QUARTZ DYE", Category.DECORATION, "Craft: Rose Crystal Shard -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(706, "thistle_mauve_dye", "THISTLE MAUVE DYE", Category.DECORATION, "Craft: Thistle -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(707, "amethyst_violet_dye", "AMETHYST VIOLET DYE", Category.DECORATION, "Craft: Highland Amethyst -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(708, "neep_plum_dye", "NEEP PLUM DYE", Category.DECORATION, "Craft: Neep -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(709, "gloamite_dusk_dye", "GLOAMITE DUSK DYE", Category.DECORATION, "Craft: Gloamite Shard -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(710, "spore_lilac_dye", "SPORE LILAC DYE", Category.DECORATION, "Craft: Spore Tuft -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(711, "gloomcap_indigo_dye", "GLOOMCAP INDIGO DYE", Category.DECORATION, "Craft: Gloomcap -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(712, "bluebell_blue_dye", "BLUEBELL BLUE DYE", Category.DECORATION, "Craft: Bluebells -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(713, "cobalt_blue_dye", "COBALT BLUE DYE", Category.DECORATION, "Craft: Cobalt Ingot -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(714, "abyss_navy_dye", "ABYSS NAVY DYE", Category.DECORATION, "Craft: Abyssite -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(715, "coral_blue_dye", "CORAL BLUE DYE", Category.DECORATION, "Craft: Blue Coral -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(716, "periwinkle_dye", "PERIWINKLE DYE", Category.DECORATION, "Craft: Marshdust -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(717, "lumen_aqua_dye", "LUMEN AQUA DYE", Category.DECORATION, "Craft: Lumen Moss -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(718, "shroom_teal_dye", "SHROOM TEAL DYE", Category.DECORATION, "Craft: Hollow Shroom -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(719, "leaf_green_dye", "LEAF GREEN DYE", Category.DECORATION, "Craft: Valley Leaves -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(720, "moss_green_dye", "MOSS GREEN DYE", Category.DECORATION, "Craft: Moss Clump -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(721, "kelp_olive_dye", "KELP OLIVE DYE", Category.DECORATION, "Craft: Kelp -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(722, "lily_jade_dye", "LILY JADE DYE", Category.DECORATION, "Craft: Lily Pad -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(723, "vine_forest_dye", "VINE FOREST DYE", Category.DECORATION, "Craft: Climbing Vines -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(724, "scrub_sage_dye", "SCRUB SAGE DYE", Category.DECORATION, "Craft: Scrub Bush -> 2. Mixes into Dyeable Candles", "MATERIALS").stack(64));
        add(item(725, "banner", "BANNER", Category.DECORATION, "Craft: 6 Heather Wool over a Stick. Dye it in the grid for a base colour; add patterns, flags and up to 16 layers at a Loom. Place on the ground or on a wall; use one on a bed to lay it as the sheet", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineDecor.SHAPE_BANNER_FOOT).stack(16));   /* v0.1.153 Banners, Looms and Beds */
        add(item(726, "loom", "LOOM", Category.DECORATION, "Craft: 2 String over 2 Timber Planks. Lay patterns on a banner one layer at a time, from 503 patterns or 140 ready-made flags", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineDecor.SHAPE_LOOM));
        add(item(727, "banner_pattern_scroll", "BANNER PATTERN SCROLL", Category.DECORATION, "Found in the realms. Put it in a Loom to weave its rarer patterns: Highland motifs, knotwork, runes, tartan setts, sky and sea, or the old houses", "DECORATION").stack(1));
        add(item(728, "white_bed", "WHITE BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(729, "orange_bed", "ORANGE BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(730, "magenta_bed", "MAGENTA BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(731, "light_blue_bed", "LIGHT BLUE BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(732, "yellow_bed", "YELLOW BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(733, "lime_bed", "LIME BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(734, "pink_bed", "PINK BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(735, "grey_bed", "GREY BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(736, "light_grey_bed", "LIGHT GREY BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(737, "cyan_bed", "CYAN BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(738, "purple_bed", "PURPLE BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(739, "blue_bed", "BLUE BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(740, "brown_bed", "BROWN BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(741, "green_bed", "GREEN BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(742, "red_bed", "RED BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(743, "black_bed", "BLACK BED", Category.DECORATION, "Craft: 3 Heather Wool and a dye over 3 Timber Planks (or a bed and a dye). Sleep to pass the night; use a banner on it for a bedsheet", "DECORATION").place(29).stack(1));
        add(item(744, "dyeable_bed", "DYEABLE BED", Category.DECORATION, "Craft: a White Bed and Beeswax. White; craft it with 1 to 8 dyes to mix any colour from #000000 to #FFFFFF", "DECORATION").place(29).stack(1));
        add(item(745, "smithing_table", "SMITHING TABLE", Category.DECORATION, "Craft: 2 Cobalt Ingots over 4 Timber Planks. Lay an AranTrumrr Template, armour or a tool and a material together for a trim", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineDecor.SHAPE_SMITHING));   /* v0.1.154 AranTrumrr Trims */
        add(item(746, "arantrumrr_template", "ARANTRUMRR TEMPLATE", Category.DECORATION, "Found in the realms, each with its own trim and a line of the Keepers' lore. Craft one in seven Cobalt Ingots over Smooth Stone for two", "DECORATION").stack(16));
        add(item(747, "shaped_block", "SHAPED BLOCK", Category.BUILDING_MATERIALS, "A slab, stairs, wall, pillar, panel or other shape of one block, made at a Mason's or Joiner's Bench. Placed turned to you; upside down against the upper half of a side or under a ceiling", "BUILDING").stack(64));   /* v0.1.160 Highland Masonry */
        add(item(748, "masons_chisel", "MASON'S CHISEL", Category.TOOLS, "Craft: a Cobalt Ingot over a stick. Use it on stone or wood to cut away parts an eighth of a block a side. Sneak and use it in the air to cut a single part, a small cube or a whole layer", "TOOLS").stack(1));
        add(item(749, "fine_point_chisel", "FINE-POINT HAMMER AND CHISEL", Category.TOOLS, "Craft: a Cobalt Ingot and Flint over 2 sticks. Cuts parts a sixteenth of a block a side, for fine work and lettering. Sneak and use it in the air to change how much one cut takes", "TOOLS").stack(1));
        add(item(750, "bit_pouch", "BIT POUCH", Category.TOOLS, "Craft: 5 Coo Leather and String. Keeps the parts you chisel (one stone or wood a pouch). Use it to set parts back; sneak and use it on a block to crumble it in, or in the air to take a whole block out", "TOOLS").stack(1));
        add(item(751, "masonry_template", "MASONRY TEMPLATE", Category.TOOLS, "Craft: Paper over Highland Slate, for 2. Sneak and use it on a carved block to remember its shape, then use it on any stone or wood to cut it the same. Blank, use it in the air for the runes of the old standing stones", "TOOLS").stack(1));
        add(item(752, "masons_bench", "MASON'S BENCH", Category.DECORATION, "Craft: 3 Smooth Stone over Slate, a Cobalt Ingot and Slate. Lay in a block of stone and take it as slabs, stairs, walls, pillars, panels and more", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineMasonry.S_MASON_BENCH));
        add(item(753, "joiners_bench", "JOINER'S BENCH", Category.DECORATION, "Craft: 3 Timber Planks over a log, a Cobalt Ingot and a log. Lay in wood and take it as slabs, stairs, walls, pillars, panels and more", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineMasonry.S_JOINER_BENCH));
        add(item(754, "scarlet_torch", "SCARLET TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(16));   /* v0.1.161 Ink and Colour */
        add(item(755, "amber_torch", "AMBER TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(32));
        add(item(756, "gold_torch", "GOLD TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(48));
        add(item(757, "lime_torch", "LIME TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(64));
        add(item(758, "green_torch", "GREEN TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(80));
        add(item(759, "teal_torch", "TEAL TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(96));
        add(item(760, "cyan_torch", "CYAN TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(112));
        add(item(761, "blue_torch", "BLUE TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(128));
        add(item(762, "violet_torch", "VIOLET TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(144));
        add(item(763, "magenta_torch", "MAGENTA TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(160));
        add(item(764, "pink_torch", "PINK TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(176));
        add(item(765, "white_torch", "WHITE TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(192));
        add(item(766, "frost_torch", "FROST TORCH", Category.DECORATION, "Craft: a Rose Torch and a dye (any dye picks the nearest of thirteen colours), or eight torches round a dye. Burns and lights the land in its colour", "DECORATION").place(13).placeMeta(208));
        add(item(767, "glow_ink", "GLOW INK", Category.DECORATION, "Craft: Glimmer Dust and Charcoal, for two. Use it on a sign and its letters shine in the dark", "DECORATION").stack(64));
        add(item(768, "masons_hammer", "MASON'S HAMMER", Category.TOOLS, "Craft: 2 Cobalt Ingots over a stick. Strike a block of stone or wood to knock off exactly the part you aim at (an outline shows it first). It never digs; sneak and use it in the air to strike off a single part, a small cube or a whole layer", "TOOLS").stack(1));   /* v0.1.162 */
        add(item(769, "cobalt_band", "COBALT BAND", Category.TOOLS, "Craft: 8 Cobalt Ingots round a plank. Use it on an oak chest to make it iron-bound: 27 more slots (a double chest takes a band for each half)", "TOOLS").stack(16));   /* v0.1.166 */
        add(item(770, "rose_gold_band", "ROSE-GOLD BAND", Category.TOOLS, "Craft: 8 Rose Gold round a plank. Use it on an iron-bound chest: 27 more slots", "TOOLS").stack(16));
        add(item(771, "heartsteel_band", "HEARTSTEEL BAND", Category.TOOLS, "Craft: 8 Heartsteel round a plank. Use it on a rose-gold chest: 27 more slots, 108 in all", "TOOLS").stack(16));
        add(item(639, "brass_plate", "BRASS PLATE", Category.BUILDING_MATERIALS, "Riveted brass from the Marshintine Portal Network's stations", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineUndercity.S_BRASS));   /* v0.1.136 */
        add(item(640, "station_tile", "STATION TILE", Category.BUILDING_MATERIALS, "Cream and teal floor tiles from an Undercity Station", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineUndercity.S_TILE));   /* v0.1.136 */
        add(item(637, "nexus_portal_key", "NEXUS PORTAL KEY", Category.MISCELLANEOUS, "A key of the Marshintine Portal Network. It hums toward the ring in the sky. Right-click to listen", "MISC").stack(1));   /* v0.1.135 */
        add(item(636, "clarsach", "CLARSACH", Category.MISCELLANEOUS, "A small Highland harp. Right-click to play: look up for high notes, down for low. Sneak to strum", "MISC").stack(1));   /* v0.1.131 */
        add(item(634, "music_disc_highland_nocturne", "MUSIC DISC: HIGHLAND NOCTURNE", Category.MISCELLANEOUS, "Abandoned villages and watchtowers. A slow waltz over the sub, for the hours after dark. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.129 */
        add(item(631, "music_disc_escoterra", "MUSIC DISC: ESCOTERRA", Category.MISCELLANEOUS, "Hollow ruins. A slow heartbeat for the place none go and none come back from. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.127 */
        add(item(632, "music_disc_five_lanterns", "MUSIC DISC: FIVE LANTERNS", Category.MISCELLANEOUS, "Hollow reliquaries. A drone for the five knights who sealed the Lord away. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.127 */
        add(item(630, "music_disc_stone_lullaby", "MUSIC DISC: STONE LULLABY", Category.MISCELLANEOUS, "Dwarven galleries and deep spheres. A lullaby in three over a slow heartbeat in the rock. Right-click a Highland Jukebox", "MISC").stack(1));   /* v0.1.126 */
        add(item(532, "sky_cloud_block", "CLOUDBANK", Category.BUILDING_MATERIALS, "A block of the Sky's cloud. Soft: landing on it does no harm", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSky.S_CLOUD));
        add(item(550, "eon_marble", "EON MARBLE", Category.BUILDING_MATERIALS, "White, gold-veined marble from the Temples of Eon. Craft: four smooth stone and an Astral Gold make four", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineEonTemples.S_MARBLE).mineReq("PICKAXE"));   // v0.1.98
        add(item(551, "eon_pillar", "EON PILLAR", Category.BUILDING_MATERIALS, "A fluted marble column. Craft: three Eon Marble in a column make two", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineEonTemples.S_PILLAR).mineReq("PICKAXE"));
        add(item(552, "astral_gold_block", "BLOCK OF ASTRAL GOLD", Category.BUILDING_MATERIALS, "Craft: nine Astral Gold. Gleams on the temples' altars and corners; breaks back into nine", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineEonTemples.S_GOLD_BLOCK).mineReq("PICKAXE"));
        add(item(553, "eon_mosaic", "EON MOSAIC", Category.BUILDING_MATERIALS, "Blue, white and gold floor tiles from the temples' sanctums. Craft: four Eon Marble and a Zephyrite make four", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineEonTemples.S_MOSAIC).mineReq("PICKAXE"));
        add(item(539, "astral_alloy", "ASTRAL ALLOY", Category.NATURAL_RESOURCES, "Craft: two Astral Metal and an Astral Gold, any layout, make two. Forges the astral tools and armour", "MATERIALS").stack(64));   // v0.1.97
        add(item(540, "astral_pickaxe", "ASTRAL PICKAXE", Category.TOOLS, "Craft: 3 Astral Alloy + 2 sticks. Tier 6. Never wears while you are in the Sky", "TOOLS").dur(3000).tool("PICKAXE", 6, 13.0f, 6f));
        add(item(541, "astral_axe", "ASTRAL AXE", Category.TOOLS, "Craft: 3 Astral Alloy + 2 sticks. Never wears in the Sky", "TOOLS").dur(3000).tool("AXE", 6, 13.0f, 9f));
        add(item(542, "astral_shovel", "ASTRAL SHOVEL", Category.TOOLS, "Craft: 1 Astral Alloy + 2 sticks. Never wears in the Sky", "TOOLS").dur(3000).tool("SHOVEL", 6, 13.0f, 5f));
        add(item(543, "astral_hoe", "ASTRAL HOE", Category.TOOLS, "Craft: 2 Astral Alloy + 2 sticks. Never wears in the Sky", "TOOLS").dur(3000).tool("HOE", 6, 13.0f, 1f));
        add(item(544, "astral_sword", "ASTRAL SWORD", Category.WEAPONS, "Craft: 2 Astral Alloy + 1 stick. Never wears in the Sky", "COMBAT").dur(3000).tool("SWORD", 6, 1.5f, 9f));
        armorSet(545, "astral", "ASTRAL", 539, 4f, 9f, 8f, 4f);   // v0.1.97 the whole set halves fall damage, and in the Sky takes it all
        add(item(549, "chunk_loader_stone", "CHUNK LOADER STONE", Category.DECORATION, "Craft: eight Meteorite round a Quantum Shard. Keeps the 3x3 chunks around it loaded, and their farms growing, while you are away", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineAstral.S_CHUNK_LOADER).mineReq("PICKAXE"));
        add(item(534, "astral_metal", "ASTRAL METAL", Category.BUILDING_MATERIALS, "Blue-silver metal from fallen stars, mined from Astral Metal ore in the meteorite cores of struck sky isles. Needs an iron pickaxe or better", "MATERIALS"));   // v0.1.96
        add(item(535, "astral_gold", "ASTRAL GOLD", Category.BUILDING_MATERIALS, "Pale, star-shaped gold from the meteorite cores of struck sky isles. Needs an iron pickaxe or better", "MATERIALS"));
        add(item(536, "quantum_shard", "QUANTUM SHARD", Category.BUILDING_MATERIALS, "A shard that can't decide its colour, from the glowing Quantum ore deep inside a fallen star. Needs a rose crystal pickaxe or better", "MATERIALS"));
        add(item(537, "meteorite", "METEORITE", Category.BUILDING_MATERIALS, "Glassy black star-stone from the Sky's craters and the wreckage trails beneath them. Needs a slate pickaxe or better", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStarfall.S_METEORITE).mineReq("PICKAXE"));
        add(item(538, "scorched_rock", "SCORCHED ROCK", Category.BUILDING_MATERIALS, "Isle stone burnt by a falling star. Lines the craters and their rims", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineStarfall.S_SCORCHED).mineReq("PICKAXE"));
        add(item(533, "cracked_sky_brick", "CRACKED SKY BRICK", Category.BUILDING_MATERIALS, "Sky Brick split by long years in the weather. Still holds a gate ring together", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineSky.S_CRACKED_SKY_BRICK).mineReq("PICKAXE"));
        add(item(497, "void_heart", "VOID HEART", Category.NATURAL_RESOURCES, "The Rift Warden's heart, still beating. Carry it and a Rift Shard's recall crosses between worlds", "MATERIALS").stack(1));   // v0.1.81
        add(item(491, "rift_pickaxe", "RIFT PICKAXE", Category.TOOLS, "Craft: 3 Rift Shards + 2 sticks. Tier 5. What it digs slips through a little tear straight into your pack", "TOOLS").dur(1900).tool("PICKAXE", 5, 12.0f, 6f));   // v0.1.80
        add(item(492, "rift_axe", "RIFT AXE", Category.TOOLS, "Craft: 3 Rift Shards + 2 sticks. What it cuts goes straight into your pack", "TOOLS").dur(1900).tool("AXE", 5, 12.0f, 9f));
        add(item(493, "rift_shovel", "RIFT SHOVEL", Category.TOOLS, "Craft: 1 Rift Shard + 2 sticks. What it digs goes straight into your pack", "TOOLS").dur(1900).tool("SHOVEL", 5, 12.0f, 5f));
        add(item(494, "rift_hoe", "RIFT HOE", Category.TOOLS, "Craft: 2 Rift Shards + 2 sticks", "TOOLS").dur(1900).tool("HOE", 5, 12.0f, 1f));
        add(item(495, "rift_sword", "RIFT SWORD", Category.WEAPONS, "Craft: 2 Rift Shards + 1 stick. Throws what it strikes a few blocks away through a tear (not the great ones)", "COMBAT").dur(1900).tool("SWORD", 5, 1.6f, 8f));
        add(item(496, "rift_anchor", "RIFT ANCHOR", Category.DECORATION, "Craft: Rift Shards on the sides, Void Scar in the corners, NeroStone in the middle. Your anchor in this realm: sneak and use a Rift Shard anywhere in the same world to step back to it", "DECORATION").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineRiftcraft.S_ANCHOR).mineReq("PICKAXE"));
        add(item(452, "lava_bucket", "LAVA BUCKET", Category.TOOLS, "Scoop a lava source with an empty bucket; pour it out again. Lava meeting water makes cobblestone or obsidian", "TOOLS").stack(1));   // v0.1.69
        add(item(447, "cracked_cathedral_stone", "CRACKED CATHEDRAL STONE", Category.BUILDING_MATERIALS, "Cathedral stone split by age. Found only in the ruin", "BUILDING").place(MarshintineStates114.STONE_HOST).placeMeta(MarshintineHollowCathedral.S_CRACKED));   // v0.1.36
        add(item(382, "wisp_mote", "WISP MOTE", Category.MISCELLANEOUS, "A mote of light shed by a Sky Wisp", "MATERIALS").stack(64));
        add(item(348, "veil_coffer", "VEIL COFFER", Category.DECORATION, "Craft: 8 Smooth Stone round a Skeer Shard. Every Veil Coffer opens the same store: your own 27 slots, wherever you are", "DECORATION").place(MarshintineDecor.SHAPE_HOST).placeMeta(MarshintineDecor.SHAPE_COFFER));

        // v0.1.177 Smokehouse and Bloomery: bog iron, the bloom and the smoked foods (the two workshops are flattened blocks, below)
        add(item(912, "bog_iron", "BOG IRON", Category.NATURAL_RESOURCES, "Rusty lumps dug out with the peat (one turf in five). Four make an Iron Bloom in a Bloomery", "MATERIALS").stack(64));
        add(item(913, "iron_bloom", "IRON BLOOM", Category.NATURAL_RESOURCES, "A spongy lump of iron and slag from a Bloomery. Reheat it in a Rose Kiln to beat out a Cobalt Ingot: bog iron and deep cobalt work the same at the anvil", "MATERIALS").stack(64));
        add(item(914, "smoked_mutton", "SMOKED MUTTON", Category.FOOD, "Raw Mutton hung in a Smokehouse. Keeps you full far longer than a roast", "FOOD").food(7));
        add(item(915, "smoked_beef", "SMOKED BEEF", Category.FOOD, "Raw Beef hung in a Smokehouse. Keeps you full far longer than a roast", "FOOD").food(9));
        add(item(916, "smoked_venison", "SMOKED VENISON", Category.FOOD, "Raw Venison hung in a Smokehouse. The stalker's provision: the longest-lasting meat in the Highlands", "FOOD").food(9));
        add(item(917, "smoked_poultry", "SMOKED POULTRY", Category.FOOD, "Raw Poultry hung in a Smokehouse. Keeps you full far longer than a roast", "FOOD").food(7));
        add(item(918, "smoked_salmon", "SMOKED SALMON", Category.FOOD, "Atlantic Salmon hung in a Smokehouse. Rich, and keeps you full a long while", "FOOD").food(8));
        add(item(919, "smoked_fish", "SMOKED FISH", Category.FOOD, "Trout, pike, char, mackerel and the strange fish of other worlds, hung in a Smokehouse", "FOOD").food(7));

        add(item(932, "rowan_berries", "ROWAN BERRIES", Category.FOOD, "Scarlet berries from rowan leaves. Sharp and sour raw; the larder makes more of them", "FOOD").food(1));   /* v0.1.178 */

        add(item(1061, "sea_salt", "SEA SALT", Category.MISCELLANEOUS, "Breaks out of Sea Shale now and then. Makes brine in a jar or crock for pickling", "MATERIALS"));   /* v0.1.181 */
        add(item(MarshintineDrying.RAW_HIDE, "raw_hide", "RAW HIDE", Category.MISCELLANEOUS, "From coos and red deer. Hang it on a Drying Rack and it dries to leather", "MATERIALS"));   /* v0.1.182 */
        add(item(MarshintineDrying.MONSTER_FLESH, "monster_flesh", "MONSTER FLESH", Category.FOOD, "From the hostile monsters of flesh and blood. Eating it will very likely poison you; dry it on a rack first", "FOOD").food(3));
        String[][] dried = {{"beef_jerky", "BEEF JERKY"}, {"mutton_jerky", "MUTTON JERKY"}, {"venison_jerky", "VENISON JERKY"}, {"poultry_jerky", "POULTRY JERKY"}, {"dried_salmon", "DRIED SALMON"}, {"stockfish", "STOCKFISH"}, {"monster_jerky", "MONSTER JERKY"}};
        String[] driedFrom = {"raw beef", "raw mutton", "raw venison", "raw poultry", "a salmon", "a pike, char, herring, mackerel, trout or any other raw fish", "Monster Flesh: safer than the flesh, though not always"};
        for (int i = 0; i < dried.length; i++) add(item(MarshintineDrying.BEEF_JERKY + i, dried[i][0], dried[i][1], Category.FOOD, "Hang " + driedFrom[i] + " on a Drying Rack. Light, and keeps you full a long while", "FOOD").food(MarshintineDrying.FOOD[i + 1][1]));
        /* v0.1.185 the Highland Larder */
        add(item(MarshintineLeads.LEAD, "lead", "LEAD", Category.TOOLS, "Craft: Rope Coils and a Cobalt Ingot (makes two). Use it on a creature to lead it; use a fence, wall or post to hitch it there. An empty hand lets it go", "TOOLS"));   /* v0.1.201 */
        add(item(MarshintineLeads.LEATHER_ARMOUR, "leather_garron_armour", "LEATHER GARRON ARMOUR", Category.ARMOR, "Craft: Coo Leather in a garron's shape (a corner, the middle row, the bottom corners). Use it on your garron: a quarter of every blow turned", "COMBAT"));   /* v0.1.202 */
        add(item(MarshintineLeads.COBALT_ARMOUR, "cobalt_garron_armour", "COBALT GARRON ARMOUR", Category.ARMOR, "Craft: Cobalt Ingots in a garron's shape. Use it on your garron: nearly half of every blow turned", "COMBAT"));
        add(item(MarshintineLeads.ASTRAL_ARMOUR, "astral_garron_armour", "ASTRAL GARRON ARMOUR", Category.ARMOR, "Craft: Astral Alloy in a garron's shape. Use it on your garron: two thirds of every blow turned", "COMBAT"));
        for (int t = 1; t <= 7; t++) add(item(MarshintineCarpentry.FIRST + t - 1, MarshintineCarpentry.TOOL_KEYS[t - 1], MarshintineCarpentry.TOOL_NAMES[t - 1], Category.TOOLS,
                MarshintineCarpentry.recipeText(t) + ". A carpenter's tool of tier " + t + ": carry it to cut timber framing at the Joiner's Bench", "TOOLS")
                .dur(MarshintineCarpentry.durability(t)).tool("SAW", t, 1.0f, 1f + t * 0.5f));   /* v0.1.216 */
        add(item(MarshintineIndustry.COBALT_GRIT, "cobalt_grit", "COBALT GRIT", Category.NATURAL_RESOURCES, "From the Trip Hammer: two from each Deep Cobalt Ore. Smelt it in a Rose Kiln for a Cobalt Ingot", "MATERIALS"));   /* v0.1.223 */
        add(item(MarshintineIndustry.ROSE_GRIT, "rose_grit", "ROSE GRIT", Category.NATURAL_RESOURCES, "From the Trip Hammer: two from each Rose Crystal. Smelt it in a Rose Kiln for a Rose Gold Ingot", "MATERIALS"));
        add(item(MarshintineIndustry.PEBBLES, "pebbles", "PEBBLES", Category.NATURAL_RESOURCES, "From the Stone Grinder: four from stone, three from cobblestone, two from gravel. Four make two Pebble Paving", "MATERIALS"));   /* v0.1.228 */
        add(item(MarshintineIndustry.WATERING_CAN, "watering_can", "WATERING CAN", Category.TOOLS, "Craft: five Cobalt Ingots, a can and its spout. Fill it at a Rain Barrel (a bucket's worth); then a splash wets the 3x3 bed of farmland round it for ten minutes", "TOOLS").stack(1));   /* v0.1.260 */
        add(item(MarshintineIndustry.BUTTER, "butter", "BUTTER", Category.FOOD, "From a Butter Churn: two from each Milk Bucket. Eat it as it is, or craft two oats and a butter into two Bannocks", "FOOD").food(2f));   /* v0.1.268 */
        add(item(MarshintineIndustry.CROWDIE, "crowdie", "CROWDIE", Category.FOOD, "From a Cheese Press: two from each Milk Bucket. A soft Highland cheese. Craft it with an Oatcake for Crowdie and Oatcakes", "FOOD").food(3f));   /* v0.1.269 */
        add(item(MarshintineIndustry.TUSHKAR, "tushkar", "TUSHKAR", Category.TOOLS, "Craft: two Sticks over two Cobalt Ingots. A peat spade: use it on Peat in a peat bog to cut two Peat Turves from the block (now and then three), where a shovel digs one block", "TOOLS").stack(1));   /* v0.1.271 */
        add(item(MarshintineIndustry.PEAT_TURF, "peat_turf", "PEAT TURF", Category.NATURAL_RESOURCES, "Cut from a Peat block with a Tushkar, two or three to a block. Too wet to burn: hang it on a Drying Rack for Dried Peat", "MATERIALS"));   /* v0.1.271 */
        add(item(MarshintineIndustry.DRIED_PEAT, "dried_peat", "DRIED PEAT", Category.NATURAL_RESOURCES, "A Peat Turf dried on a rack. A slow fuel: two outburn the Peat block they were cut from, in kilns, furnaces, the Biofuel Generator and the Smokehouse", "MATERIALS").fuel(800));   /* v0.1.271 */
        add(item(MarshintineIndustry.CROWDIE_OATCAKES, "crowdie_and_oatcakes", "CROWDIE AND OATCAKES", Category.FOOD, "Craft: a Crowdie and an Oatcake. Soft cheese on oatcakes: fills you better than either alone", "FOOD").food(6f));   /* v0.1.269 */
        add(item(MarshintineIndustry.BANNOCK, "bannock", "BANNOCK", Category.FOOD, "Craft: two oats and a Butter, for two. A round griddle bread, scored in four: more filling than oatcakes", "FOOD").food(6f));   /* v0.1.268 */
        add(item(MarshintineIndustry.FULL_CAN, "full_watering_can", "FULL WATERING CAN", Category.TOOLS, "A Watering Can filled at a Rain Barrel. Use it on farmland (or a crop on it): the 3x3 bed round it stays wet for ten minutes, and the can is empty again", "TOOLS").stack(1));   /* v0.1.260 */
        add(item(MarshintineGoats.GOAT_HORN, "goat_horn", "GOAT HORN", Category.NATURAL_RESOURCES, "Shed now and then by feral goats on the crags (billies more often); a fallen goat may leave one. Make a Drinking Horn or a horn to blow", "MATERIALS").stack(16));   /* v0.1.210 */
        add(item(MarshintineGoats.DRINKING_HORN, "drinking_horn", "DRINKING HORN", Category.FOOD, "Craft: a Goat Horn and Coo Leather. Fill it at the crafting table with wheat (ale), sugar (mead), wheat and charcoal (whisky) or a potion", "FOOD").stack(1));
        add(item(MarshintineGoats.FILLED_HORN, "filled_drinking_horn", "FILLED DRINKING HORN", Category.FOOD, "A Drinking Horn filled at the crafting table. Use it to drink: three drafts (two of a potion)", "FOOD").stack(1));
        for (int i = 0; i < MarshintineGoats.HORNS.length; i++) add(item(MarshintineGoats.FIRST_HORN + i, (String) MarshintineGoats.HORNS[i][0], (String) MarshintineGoats.HORNS[i][1], Category.TOOLS,
                "Craft: a Goat Horn and " + MarshintineGoats.HORNS[i][2] + ". Use it to blow it", "TOOLS").stack(1));   /* v0.1.210 the 27 horns */
        add(item(MarshintineRopes.FESTOON, "festoon_lights", "FESTOON LIGHTS", Category.DECORATION, "Craft: a Rose Torch either side of a Rope Coil (makes two). Use it on a fence, post, wall or lantern, then on another, to string little lights between them. An empty hand on the fence changes their colours", "DECORATION"));   /* v0.1.204 */
        add(item(MarshintineLeads.SADDLE, "saddle", "SADDLE", Category.TRANSPORT, "Craft: Coo Leather round a Cobalt Ingot. Put it on a garron you have won over, then ride: sprint gallops, sneak gets down", "TRANSPORT"));
        add(item(MarshintineLarder.OATS, "oats", "OATS", Category.FARMING, "Sow them on farmland, or cook them: three make oatcakes, two make porridge in a Cooking Pot. Wild oats come from heather fern", "FARMING"));
        add(item(MarshintineLarder.KAIL_SEEDS, "kail_seeds", "KAIL SEEDS", Category.FARMING, "Sow them on farmland. A kail leaf gives two; heather fern sometimes drops them", "FARMING"));
        add(item(MarshintineLarder.KAIL, "kail", "KAIL", Category.FOOD, "Curly Highland greens, picked from a kail plant (which grows on). Hardy through the winter", "FOOD").food(2));
        add(item(MarshintineLarder.LEEK, "leek", "LEEK", Category.FOOD, "Sow it on farmland to grow more, or put it in a pot: half the Highland dishes start with a leek", "FOOD").food(1));
        add(item(MarshintineLarder.GLOWBELL_BULB, "glowbell_bulb", "GLOWBELL BULB", Category.FARMING, "Comes away with glowing cave lichen. Plant it on farmland: Glowbells need no light, and do best out of the sun", "FARMING"));
        add(item(MarshintineLarder.GLOWBELL, "glowbell", "GLOWBELL", Category.FOOD, "A pale bell that glows. Two make a bulb; they go in broths and tarts that sharpen your eyes in the dark", "FOOD").food(1));
        String[][] dishes = {{"kail_broth", "KAIL BROTH", "Cooking Pot: two kail, a leek and Highland Wheat. Ladle it out with a Bowl"},
                {"cock_a_leekie", "COCK-A-LEEKIE", "Cooking Pot: raw poultry and two leeks. Ladle it out with a Bowl"},
                {"neep_bree", "NEEP BREE", "Cooking Pot: two neeps and a leek, with a swirl of cream. Ladle it out with a Bowl"},
                {"tattie_soup", "TATTIE SOUP", "Cooking Pot: two tatties, a leek and a kail. Ladle it out with a Bowl"},
                {"skirlie", "SKIRLIE", "Cooking Pot: two oats and a leek, fried up together. Ladle it out with a Bowl"},
                {"glowbell_broth", "GLOWBELL BROTH", "Cooking Pot: two Glowbells and a kail. Ladle it out with a Bowl. Your eyes are sharp in the dark for a while after"},
                {"kail_brose", "KAIL BROSE", "Cooking Pot: oats and two kail. Ladle it out with a Bowl. Keeps you going all day"},
                {"haggis", "HAGGIS", "Cooking Pot: raw mutton, two oats, a leek, a neep and a tattie. Served with its neeps and tatties"},
                {"oatcakes", "OATCAKES", "Craft: three oats, for three. Plain, and keep for ever"},
                {"glowbell_tart", "GLOWBELL TART", "Craft: two Glowbells, Sugar and Highland Wheat. Your eyes are sharp in the dark for a while after"}};
        for (int i = 0; i < dishes.length; i++) { int id = MarshintineLarder.KAIL_BROTH + i; float f = 0; for (int[] r : MarshintineLarder.FOOD) if (r[0] == id) f = r[1];
            add(item(id, dishes[i][0], dishes[i][1], Category.FOOD, dishes[i][2] + ". Sneak and use it on a table to set it down", "FOOD").food(f).stack(MarshintineLarder.inBowl(id) ? 16 : 64)); }
        /* v0.1.188 Cozy I: the Teacup and its teas */
        add(item(MarshintineCozy.CUP, "teacup", "TEACUP", Category.FOOD, "Craft: two Sea Clay, one above the other, for four. Pour tea into it from a Copper Kettle", "FOOD").stack(16));
        for (int i = 0; i < MarshintineCozy.TEAS.length; i++) { int id = MarshintineCozy.HEATHER_TEA + i; float f = 0; for (int[] r : MarshintineCozy.FOOD) if (r[0] == id) f = r[1];
            add(item(id, MarshintineCozy.TEAS[i][0], MarshintineCozy.TEAS[i][1], Category.FOOD, MarshintineCozy.TEAS[i][2] + ". Drink it any time; the cup comes back", "FOOD").food(f).stack(16)); }
        for (int i = 0; i < MarshintineBottles.pickleCount(); i++) {   /* v0.1.181 every food has a pickled kind (v0.1.182 and the dried ones) */
            ItemDef base = BY_ID.get(MarshintineBottles.rawAt(i));
            int h = Math.max(2, Math.min(10, (base != null ? Math.round(base.foodRestore) : 2) + 1));
            add(item(MarshintineBottles.pickledAt(i), MarshintineBottles.pickledKey(i), MarshintineBottles.pickledName(i), Category.FOOD, "Pickled in brine in a jar or crock. Fills you a little more and keeps you full longer", "FOOD").food(h));
        }
        add(item(1058, "potters_knife", "POTTER'S KNIFE", Category.TOOLS, "Craft: Flint over a Stick. Use it on a set-down Unfired Pot or Urn to carve it: each use carves the next design (knotwork, spiral, beast, stag, salmon), then plain again", "TOOLS").stack(1).dur(64));   /* v0.1.180 */
        /* v0.1.179 the limewash Paint Pots */
        add(item(992, "white_paint_pot", "WHITE PAINT POT", Category.TOOLS, "Craft: a Bowl, Calcite and a dye (the nearest of six limewashes). Use it on harling to wash it white; it lasts 24 walls, then gives back its bowl", "TOOLS").stack(1).dur(24));
        add(item(993, "ochre_paint_pot", "OCHRE PAINT POT", Category.TOOLS, "Craft: a Bowl, Calcite and a dye (the nearest of six limewashes). Use it on harling to wash it ochre; it lasts 24 walls, then gives back its bowl", "TOOLS").stack(1).dur(24));
        add(item(994, "castle_pink_paint_pot", "CASTLE PINK PAINT POT", Category.TOOLS, "Craft: a Bowl, Calcite and a dye (the nearest of six limewashes). Use it on harling to wash it castle pink; it lasts 24 walls, then gives back its bowl", "TOOLS").stack(1).dur(24));
        add(item(995, "duck_egg_paint_pot", "DUCK-EGG PAINT POT", Category.TOOLS, "Craft: a Bowl, Calcite and a dye (the nearest of six limewashes). Use it on harling to wash it duck-egg; it lasts 24 walls, then gives back its bowl", "TOOLS").stack(1).dur(24));
        add(item(996, "sage_paint_pot", "SAGE PAINT POT", Category.TOOLS, "Craft: a Bowl, Calcite and a dye (the nearest of six limewashes). Use it on harling to wash it sage; it lasts 24 walls, then gives back its bowl", "TOOLS").stack(1).dur(24));
        add(item(997, "heather_paint_pot", "HEATHER PAINT POT", Category.TOOLS, "Craft: a Bowl, Calcite and a dye (the nearest of six limewashes). Use it on harling to wash it heather; it lasts 24 walls, then gives back its bowl", "TOOLS").stack(1).dur(24));

        // v0.1.170 The Flattening: each flattened block is its own item (same id), placed as itself and dropping itself
        for (MarshintineFlatBlocks.Def f : MarshintineFlatBlocks.all())
            add(new Builder(f.id(), f.key(), f.name(), f.shape() == MarshintineFlatBlocks.SHAPE_CUBE || f.shape() == MarshintineFlatBlocks.SHAPE_SLAB ? Category.BUILDING_MATERIALS : Category.DECORATION)
                    .place(f.id()).blockDrop(f.id()).mineReq(f.mineAs() == MarshintineGlassworks.GLASS || f.mineAs() == MarshintineGlassworks.PANE ? "NONE" : f.mineAs() == 33 || f.mineAs() == 4 || f.mineAs() == 10 ? "AXE" : f.mineAs() == 5 || f.mineAs() == 23 || f.mineAs() == 30 || f.mineAs() == 230 || f.mineAs() == 168 ? "NONE" : "PICKAXE")   /* v0.1.178 wood by axe, leaves and saplings by hand */.source(f.about())
                    .creative(f.shape() == MarshintineFlatBlocks.SHAPE_CUBE || f.shape() == MarshintineFlatBlocks.SHAPE_SLAB ? "BUILDING BLOCKS" : "DECORATION"));

        if (BY_ID.size() != MAX_ID + Math.max(0, LAST_EXTRA - 255)) throw new IllegalStateException("Registry id coverage mismatch: " + BY_ID.size() + " expected " + MAX_ID);
    }

    private static void armorSet(int base, String key, String label, int material, float helmet, float chest, float legs, float boots) {
        String[] names = {"helmet", "chestplate", "leggings", "boots"};
        String[] display = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
        float[] prot = {helmet, chest, legs, boots};
        for (int i = 0; i < 4; i++) {
            add(item(base + i, key + "_" + names[i], label + " " + display[i], Category.ARMOR,
                    "Craft: " + label.toLowerCase(Locale.ROOT) + " armor pattern (material id " + material + ")", "COMBAT").armor(prot[i]));
        }
    }

    // helper on Builder used above
    private static final class BuilderMaxStackHook { }

    // ---------------- v0.1.17: dynamic ids (unbounded) ----------------

    /** First dynamic item id: items that mods and data files add by name get ids from here up, with no upper limit. */
    public static final int DYNAMIC_FIRST = 16384;   /* v0.1.180: was 1024. Built-in ids now go to 16383 (icons past the atlas's
       extension rows live on icon pages); a realm's id palette renumbers any mod item it saved below this */
    /** Names given a dynamic id this session (kept across /reload so an id never changes while the game runs). */
    private static final Map<String, Integer> DYNAMIC_IDS = new LinkedHashMap<>();
    private static int nextDynamic = DYNAMIC_FIRST;

    public static boolean isDynamic(int id) { return id >= DYNAMIC_FIRST; }

    /** A namespaced name ("modid:thing"); a bare name is in the marshintine namespace. */
    public static String namespaced(String key) {
        if (key == null) return "";
        String k = key.trim().toLowerCase(Locale.ROOT);
        return k.indexOf(':') >= 0 ? k : "marshintine:" + k;
    }

    /** The namespaced name of any item id (static ones are marshintine:key), or null. */
    public static String nameOf(int id) { ItemDef d = BY_ID.get(id); return d == null ? null : namespaced(d.key); }

    /** The id of a namespaced name ("marshintine:highland_bed", "mymod:thing"), or 0. */
    public static int idOf(String name) {
        String n = namespaced(name);
        if (n.startsWith("marshintine:")) { ItemDef d = BY_KEY.get(n.substring(12)); if (d != null) return d.id; }
        ItemDef d = BY_KEY.get(n);
        return d == null ? 0 : d.id;
    }

    /** Keeps an id for a name before anything registers it (a world's palette asks for its old ids first). Returns the id the name will get. */
    public static synchronized int reserveDynamic(String name, int wanted) {
        String n = namespaced(name);
        Integer have = DYNAMIC_IDS.get(n);
        if (have != null) return have;
        int id = wanted >= DYNAMIC_FIRST && !DYNAMIC_IDS.containsValue(wanted) && !BY_ID.containsKey(wanted) ? wanted : nextFree();
        DYNAMIC_IDS.put(n, id);
        if (id >= nextDynamic) nextDynamic = id + 1;
        return id;
    }

    private static int nextFree() { while (DYNAMIC_IDS.containsValue(nextDynamic) || BY_ID.containsKey(nextDynamic)) nextDynamic++; return nextDynamic++; }

    /**
     * Adds an item by namespaced name (mods and data files) and returns its id: the same name always gets the same id
     * in a session, and ids never run out. A name that is already a built-in item returns that item's id.
     */
    public static synchronized int registerDynamic(String name, String displayName, int maxStack, float food, int fuelTicks, String creative) {
        String n = namespaced(name);
        int existing = idOf(n);
        if (existing > 0 && !isDynamic(existing)) return existing;
        int id = reserveDynamic(n, -1);
        ItemDef old = BY_ID.remove(id); if (old != null) BY_KEY.remove(old.key);
        Builder b = new Builder(id, n, displayName == null || displayName.isBlank() ? n.toUpperCase(Locale.ROOT) : displayName.toUpperCase(Locale.ROOT), Category.MISCELLANEOUS)
                .source("MOD").creative(creative == null || creative.isBlank() ? "MODS" : creative.toUpperCase(Locale.ROOT));
        b.maxStack = Math.max(1, Math.min(64, maxStack <= 0 ? 64 : maxStack));
        if (food > 0) b.food(food);
        if (fuelTicks > 0) b.fuel(fuelTicks);
        ItemDef d = new ItemDef(b);
        BY_ID.put(id, d); BY_KEY.put(n, d);
        return id;
    }

    /** Drops every dynamic item definition (before /reload registers them again); their ids stay reserved. */
    public static synchronized void clearDynamic() {
        BY_ID.values().removeIf(d -> { if (isDynamic(d.id)) { BY_KEY.remove(d.key); return true; } return false; });
    }

    /** Dynamic names and ids reserved this session (name -> id). */
    public static synchronized Map<String, Integer> dynamicIds() { return new LinkedHashMap<>(DYNAMIC_IDS); }

    /** Tests only: forget every dynamic id. */
    static synchronized void resetDynamicForTests() { clearDynamic(); DYNAMIC_IDS.clear(); nextDynamic = DYNAMIC_FIRST; }

    public static ItemDef get(int id) { return BY_ID.get(id); }
    public static ItemDef byKey(String key) { return BY_KEY.get(key); }
    public static boolean exists(int id) { return BY_ID.containsKey(id); }
    public static Collection<ItemDef> all() { return Collections.unmodifiableCollection(BY_ID.values()); }
    public static List<ItemDef> creativeItems() { return new ArrayList<>(BY_ID.values()); }
    public static List<ItemDef> survivalItems() {
        List<ItemDef> out = new ArrayList<>();
        for (ItemDef d : BY_ID.values()) if (d.survivalObtainable) out.add(d);
        return out;
    }
    public static int maxStack(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0 : d.maxStack; }
    public static String displayName(int id) { ItemDef d = BY_ID.get(id); return d == null ? (id == 0 ? "EMPTY" : "UNKNOWN ITEM " + id) : d.displayName; }
    public static int fuelTicks(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0 : d.fuelTicks; }
    public static boolean isPlaceable(int id) { ItemDef d = BY_ID.get(id); return d != null && d.placeableBlockId > 0 && d.placeableBlockId <= 127; }
    public static int placeableBlockId(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0 : d.placeableBlockId; }
    public static boolean isTool(int id) { ItemDef d = BY_ID.get(id); return d != null && d.isTool(); }
    public static int durability(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0 : d.durability; }
    public static int toolTier(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0 : d.toolTier; }
    public static String toolClass(int id) { ItemDef d = BY_ID.get(id); return d == null ? "" : d.toolClass; }
    public static float foodRestore(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0f : d.foodRestore; }
    public static float armorProtection(int id) { ItemDef d = BY_ID.get(id); return d == null ? 0f : d.armorProtection; }
    public static int containerRemainder(int id) { return id == 153 ? 76 : 0; } // milk bucket -> empty bucket

    /** Block drop descriptor for the block id (special forms map to their base item). */
    public static final class Drop { public final int id, min, max; public Drop(int id, int min, int max) { this.id = id; this.min = min; this.max = max; } }
    public static Drop blockDrop(int blockId) {
        ItemDef d = BY_ID.get(blockId);
        if (d == null || !d.block || d.blockDropId == 0) return null;
        return new Drop(d.blockDropId, d.blockDropMin, d.blockDropMax);
    }

    /** Mining speed multiplier matching the original hand-tuned Marshintine feel, extended to new tiers. */
    public static float miningMultiplier(int toolId, int blockId) {
        ItemDef t = BY_ID.get(toolId);
        if (t == null || !t.isTool() || "BOW".equals(t.toolClass) || "ROD".equals(t.toolClass)) return 1f;
        String cls = t.toolClass;
        boolean pickTarget = blockId == 3 || blockId == 7 || blockId == 8 || blockId == 25 || blockId == 58 || blockId == 83 || blockId == 84 || blockId == 66 || blockId == 39;
        boolean axeTarget = blockId == 4 || blockId == 10 || blockId == 11 || blockId == 14 || blockId == 59 || blockId == 22 || blockId == 40 || blockId == 45 || blockId == 60 || blockId == 61 || blockId == 64 || blockId == 65 || blockId == 67 || blockId == 68 || blockId == 70 || blockId == 72 || blockId == 73;
        boolean shovelTarget = blockId == 1 || blockId == 2 || blockId == 42 || blockId == 57 || blockId == 98 || blockId == 32;
        if ("PICKAXE".equals(cls) && pickTarget) return 1.2f + t.miningEfficiency * 0.42f;
        if ("AXE".equals(cls) && axeTarget) return 1.1f + t.miningEfficiency * 0.55f;
        if ("SHOVEL".equals(cls) && shovelTarget) return 1.2f + t.miningEfficiency * 0.65f;
        if ("HOE".equals(cls) && (blockId == 5 || blockId == 97 || blockId == 94 || blockId == 30)) return 1.2f + t.miningEfficiency * 0.5f;
        if ("SWORD".equals(cls) && (blockId == 5 || blockId == 97 || blockId == 94 || blockId == 30)) return 1.5f;
        return 1f;
    }

    /** Meets the block's declared harvest requirement (used by drop/tests; hand-breaking remains possible but slow). */
    public static boolean canHarvest(int toolId, int blockId) {
        ItemDef b = BY_ID.get(blockId);
        if (b == null || b.miningRequirement == null || "NONE".equals(b.miningRequirement)) return true;
        ItemDef t = BY_ID.get(toolId);
        if (t == null || !t.isTool()) return false;
        if (b.miningRequirement.startsWith("PICKAXE")) {
            if (!"PICKAXE".equals(t.toolClass)) return false;
            if (b.miningRequirement.endsWith("T2")) return t.toolTier >= 2;
            if (b.miningRequirement.endsWith("T3")) return t.toolTier >= 3;
            return t.toolTier >= 1;
        }
        if ("AXE".equals(b.miningRequirement)) return "AXE".equals(t.toolClass);
        return true;
    }

    /** Sanitises a stack slot: validates id and clamps count to the registry max stack. Returns true if changed. */
    public static boolean sanitizeSlot(int[] ids, int[] counts, int slot) {
        int id = ids[slot], c = counts[slot];
        int max = maxStack(id);
        if (id == 0 || max <= 0 || c <= 0) {
            boolean changed = id != 0 || c != 0;
            ids[slot] = 0; counts[slot] = 0; return changed;
        }
        if (c > max) { counts[slot] = max; return true; }
        return false;
    }
}
