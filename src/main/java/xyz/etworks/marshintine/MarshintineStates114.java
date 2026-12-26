package xyz.etworks.marshintine;

/**
 * Alpha v0.1.14 block states and items. Every block id from 0 to 255 is taken, so the new world blocks are states of
 * existing hosts (like the v0.1.13 architecture in {@link MarshintineDecor}):
 * <pre>
 *   host                    state                               new block
 *   Smooth Stone 25         3 / 4 / 5 / 6                       Basalt / Granite / Calcite / Dark Slate Bricks
 *                           7 / 8                               Budding Rose Crystal / Budding Corundum
 *   Timber Log 4            bits 0-1 axis (0 up, 1 x, 2 z),     sideways logs; Silver Birch Log; mossy fallen logs
 *                           bit 2 birch, bit 3 mossy top
 *   Wild Rose 9             1 / 2 / 3                           Gorse / Bluebells / Thistle
 *   Corundum Cluster 48     bits 0-1 kind (0 corundum, 1 rose,  Rose Crystal and Marshdust clusters, and the
 *                           2 marshdust), bits 2-3 stage (0 full small, medium and large buds that budding blocks
 *                           cluster, 1..3 small..large bud),    grow; bit 4 hangs the crystal from a ceiling
 *                           bit 4 hanging
 *   Lily Pad 230            mount kind 3                        Golden Leaf Litter
 * </pre>
 * New items 349..364 are listed in IDS.md.
 */
public final class MarshintineStates114 {
    private MarshintineStates114() {}

    // ---- items -------------------------------------------------------------------------------------------
    public static final int BASALT = 349, GRANITE = 350, CALCITE = 351, DARK_SLATE_BRICKS = 352, BUDDING_ROSE = 353,
            BUDDING_CORUNDUM = 354, ROSE_CLUSTER = 355, MARSHDUST_CLUSTER = 356, GORSE = 357, BLUEBELLS = 358, THISTLE = 359,
            LEAF_LITTER = 360, BIRCH_LOG = 361, DWARVEN_MATTOCK = 362, DWARVEN_WAR_AXE = 363, TREASURY_KEY = 364;
    public static final int FIRST_ITEM = BASALT, LAST_ITEM = TREASURY_KEY;

    // ---- hosts and states -----------------------------------------------------------------------------------
    public static final int STONE_HOST = 25, LOG_HOST = 4, FLOWER_HOST = 9, CLUSTER_HOST = 48, LITTER_HOST = 230;
    public static final int S_BASALT = 3, S_GRANITE = 4, S_CALCITE = 5, S_DARK_BRICKS = 6, S_BUDDING_ROSE = 7, S_BUDDING_CORUNDUM = 8;
    /** v0.1.18 stone states: obsidian and ash (the Obsidian Ashlands) and the waystone lift. */
    public static final int S_OBSIDIAN = 9, S_ASH = 10, S_WAYSTONE_LIFT = 11;
    public static final int LOG_AXIS_Y = 0, LOG_AXIS_X = 1, LOG_AXIS_Z = 2, LOG_BIRCH = 4, LOG_MOSSY = 8;
    public static final int F_GORSE = 1, F_BLUEBELLS = 2, F_THISTLE = 3;
    public static final int C_CORUNDUM = 0, C_ROSE = 1, C_MARSHDUST = 2, C_HANGING = 16;
    public static final int LITTER_KIND = 3;

    public static int clusterMeta(int kind, int stage, boolean hanging) { return (kind & 3) | ((stage & 3) << 2) | (hanging ? C_HANGING : 0); }
    public static int clusterKind(int meta) { return meta & 3; }
    public static int clusterStage(int meta) { return (meta >> 2) & 3; }
    public static boolean clusterHanging(int meta) { return (meta & C_HANGING) != 0; }
    public static int litterMeta() { return MarshintineDecor.mountMeta(LITTER_KIND, 4); }
    public static boolean isLitter(int id, int meta) { return (id & 0xFF) == LITTER_HOST && ((meta >> 5) & 7) == LITTER_KIND; }
    public static boolean isBudding(int id, int meta) { return (id & 0xFF) == STONE_HOST && (meta == S_BUDDING_ROSE || meta == S_BUDDING_CORUNDUM); }
    public static int logAxis(int meta) { return meta & 3; }

    /** True for v0.1.14 stone-host states that draw their own faces. */
    public static boolean isStoneState(int meta) { return meta >= S_BASALT && meta <= S_BUDDING_CORUNDUM; }

    /**
     * Face tile for a v0.1.14 cube state seen from direction dir (0 up, 1 down, 2 +z, 3 -z, 4 +x, 5 -x), or null when
     * the host's own art applies.
     */
    public static int[] cubeTile(int id, int meta, int dir) {
        int b = id & 0xFF;
        if (b == STONE_HOST) {
            return switch (meta) {
                case S_BASALT -> MarshintineAtlasExt2.tile(dir <= 1 ? MarshintineAtlasExt2.T_BASALT_TOP : MarshintineAtlasExt2.T_BASALT_SIDE);
                case S_GRANITE -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_GRANITE);
                case S_CALCITE -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_CALCITE);
                case S_DARK_BRICKS -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_DARK_BRICKS);
                case S_BUDDING_ROSE -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_BUDDING_ROSE);
                case S_BUDDING_CORUNDUM -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_BUDDING_CORUNDUM);
                case S_OBSIDIAN -> MarshintineAtlasExt3.tile(MarshintineAtlasExt3.T_OBSIDIAN);
                case S_ASH -> MarshintineAtlasExt3.tile(MarshintineAtlasExt3.T_ASH);
                case S_WAYSTONE_LIFT -> MarshintineAtlasExt3.tile(dir <= 1 ? MarshintineAtlasExt3.T_LIFT_TOP : MarshintineAtlasExt3.T_LIFT_SIDE);
                case MarshintineStratosphere.S_LIGHTNING_ROD -> MarshintineAtlasExt3.tile(dir <= 1 ? MarshintineAtlasExt3.T_ROD_TOP : MarshintineAtlasExt3.T_ROD_SIDE);   // v0.1.19
                case MarshintineStratosphere.S_CITADEL_BRICK -> MarshintineAtlasExt3.tile(MarshintineAtlasExt3.T_CITADEL);
                case MarshintineOldKeeps.S_KEEP_BRICK -> MarshintineAtlasExt.tile(MarshintineOldKeeps.T_KEEP_BRICK);   // v0.1.22
                case MarshintineOldKeeps.S_GATE_FRAME -> MarshintineAtlasExt.tile(dir <= 1 ? MarshintineOldKeeps.T_GATE_TOP : MarshintineOldKeeps.T_GATE_SIDE);
                case MarshintineOldKeeps.S_GATE_FRAME_EYE -> MarshintineAtlasExt.tile(dir <= 1 ? MarshintineOldKeeps.T_GATE_TOP_EYE : MarshintineOldKeeps.T_GATE_SIDE);
                case MarshintineOldKeeps.S_HOLLOWSTONE -> MarshintineAtlasExt.tile(MarshintineOldKeeps.T_HOLLOW);
                case MarshintineGreatGate.S_SOCKET, MarshintineGreatGate.S_SOCKET_EYE, MarshintineGreatGate.S_ARCH, MarshintineGreatGate.S_ARCH_RUNE -> MarshintineGreatGate.cubeTile(meta, dir);   // v0.1.46
                case MarshintineHollowHelix.S_STRANDLIGHT -> MarshintineHollowHelix.cubeTile(meta, dir);   // v0.1.53
                case MarshintineNeroStone.S_NEROSTONE -> MarshintineNeroStone.cubeTile(meta, dir);   // v0.1.62
                case MarshintinePumpkins.S_PUMPKIN, MarshintinePumpkins.S_CARVED, MarshintinePumpkins.S_CARVED + 1, MarshintinePumpkins.S_CARVED + 2, MarshintinePumpkins.S_CARVED + 3,
                     MarshintinePumpkins.S_JACK, MarshintinePumpkins.S_JACK + 1, MarshintinePumpkins.S_JACK + 2, MarshintinePumpkins.S_JACK + 3 -> MarshintinePumpkins.cubeTile(meta, dir);   // v0.1.71
                case MarshintineLopan.S_ELDER, MarshintineLopan.S_VENT -> MarshintineLopan.cubeTile(meta, dir);   // v0.1.73
                case MarshintineBiomes174.S_RUST, MarshintineBiomes174.S_OCHRE, MarshintineBiomes174.S_UMBER, MarshintineBiomes174.S_BLEACHED -> MarshintineBiomes174.cubeTile(meta, dir);   // v0.1.74
                case MarshintineShrines.S_SHRINE, MarshintineShrines.S_BOWL, MarshintineShrines.S_BOWL + 1, MarshintineShrines.S_BOWL + 2, MarshintineShrines.S_BOWL + 3, MarshintineShrines.S_BOWL + 4, MarshintineShrines.S_BOWL + 5, MarshintineShrines.S_BOWL + 6, MarshintineShrines.S_BOWL + 7, MarshintineShrines.S_BOWL + 8, MarshintineShrines.S_BOWL + 9 -> MarshintineShrines.cubeTile(meta, dir);   // v0.1.75
                case MarshintineEmberForge.S_GARNET_ORE, MarshintineEmberForge.S_EMBER_BRICK -> MarshintineEmberForge.cubeTile(meta, dir);   // v0.1.76
                case MarshintineHollowBelow.S_LUMEN_MOSS -> MarshintineHollowBelow.cubeTile(meta, dir);   // v0.1.77
                case MarshintineVoidRifts.S_VOID_SCAR -> MarshintineVoidRifts.cubeTile(meta, dir);   // v0.1.79
                case MarshintineRiftcraft.S_ANCHOR -> MarshintineRiftcraft.cubeTile(meta, dir);   // v0.1.80
                case MarshintineAbyss.S_ABYSSITE_ORE, MarshintineAbyss.S_ABYSS_ROOT, MarshintineAbyss.S_ROOTHEART -> MarshintineAbyss.cubeTile(meta, dir);   // v0.1.82, v0.1.85
                case MarshintineLanternMoths.S_MOTH_JAR -> MarshintineLanternMoths.cubeTile(meta, dir);   // v0.1.86
                case MarshintineAnvil.S_ANVIL -> MarshintineAnvil.cubeTile(meta, dir);   // v0.1.92
                case 90, 91, 92, 93, 94, 95, 96, 97, 98, 99 -> MarshintineSky.cubeTile(meta, dir);   // v0.1.94 the Sky
                case 100, 101, 102, 103, 104 -> MarshintineStarfall.cubeTile(meta, dir);   /* v0.1.96 meteorite and the astral ores */
                case 105 -> MarshintineAstral.cubeTile(meta, dir);   /* v0.1.97 the Chunk Loader Stone */
                case 110, 111 -> MarshintineAerclouds.cubeTile(meta, dir);   /* v0.1.102 Springcloud and Driftcloud */
                case 112 -> MarshintineSkyForge.cubeTile(meta, dir);   /* v0.1.108 the Sky Forge */
                case 113 -> MarshintineSkyFarm.cubeTile(meta, dir);   /* v0.1.109 melons */
                case 114, 115, 116, 117, 118, 119, 120, 121, 122, 123, 124 -> MarshintineUndercity.cubeTile(meta, dir);
                case MarshintineNexusHub.S_IRON -> MarshintineNexusHub.cubeTile(meta);
                case 126, 127, 128, 129, 130, 131, 132, 133, 134 -> MarshintineLibrary.cubeTile(meta, dir);   /* v0.1.142 */
                case MarshintineWriting.S_TABLE -> MarshintineWriting.cubeTile(meta, dir);   /* v0.1.143 */
                case 140, 141, 142, 143, 144, 145, 146, 147, 148, 149, 150, 151, 152, 153, 154, 155, 156, 157, 158, 159 -> MarshintineBees.cubeTile(meta, dir);   /* v0.1.150 nests, hives, honey, comb, wax, the extractor */
                case 160, 161 -> MarshintineLamps.cubeTile(meta, dir);   /* v0.1.151 the Sea Lamp and the Marshstone Lamp */
                case MarshintineWaystations.S_BASE, MarshintineWaystations.S_TOP, MarshintineWaystations.S_TOP_LIT -> MarshintineWaystations.cubeTile(meta, dir);   /* v0.1.146 */   /* v0.1.139 the Nexus's riveted iron */   /* v0.1.136 the Undercity's sky panels, brass and tiles */
                case 106, 107, 108, 109 -> MarshintineEonTemples.cubeTile(meta, dir);   /* v0.1.98 the temples' marble, pillars, gold and mosaic */
                case MarshintineHollowBiomes.S_MOULD -> MarshintineAtlasExt.tile(dir == 0 ? MarshintineHollowBiomes.T_MOULD_TOP : dir == 1 ? MarshintineOldKeeps.T_HOLLOW : MarshintineHollowBiomes.T_MOULD_SIDE);   // v0.1.23
                case MarshintineHollowBiomes.S_STEM -> MarshintineAtlasExt.tile(MarshintineHollowBiomes.T_STEM);
                case MarshintineHollowBiomes.S_GREY_CAP -> MarshintineAtlasExt.tile(MarshintineHollowBiomes.T_GREY_CAP);
                case MarshintineHollowBiomes.S_GLOOMCAP -> MarshintineAtlasExt.tile(MarshintineHollowBiomes.T_GLOOMCAP);
                case MarshintineHollowRuins.S_BONE -> MarshintineAtlasExt.tile(MarshintineHollowRuins.T_BONE);   // v0.1.24
                case MarshintineVoidNet.S_CORE, MarshintineVoidNet.S_CABLE, MarshintineVoidNet.S_DRIVE, MarshintineVoidNet.S_TERMINAL, MarshintineVoidNet.S_IMPORT, MarshintineVoidNet.S_EXPORT -> MarshintineVoidNet.faceTile(meta, dir);   // v0.1.25
                case MarshintineAirships.S_BENCH -> MarshintineAtlasExt.tile(dir == 0 ? MarshintineAirships.T_BENCH_TOP : MarshintineAirships.T_BENCH_SIDE);
                case MarshintineHollowRuins.S_BRICK -> MarshintineAtlasExt.tile(MarshintineHollowRuins.T_BRICK);
                case MarshintineHollowRuins.S_CRACKED -> MarshintineAtlasExt.tile(MarshintineHollowRuins.T_CRACKED);
                case MarshintineHollowRuins.S_VOIDSILVER -> MarshintineAtlasExt.tile(MarshintineHollowRuins.T_VOIDSILVER);
                case MarshintineHollowRuins.S_GLOAMITE -> MarshintineAtlasExt.tile(MarshintineHollowRuins.T_GLOAMITE);
                case MarshintineHollowRuins.S_HUSH -> MarshintineAtlasExt.tile(dir == 0 ? MarshintineHollowRuins.T_HUSH : dir == 1 ? MarshintineOldKeeps.T_HOLLOW : MarshintineHollowBiomes.T_MOULD_SIDE);
                case MarshintineHollowDepths.S_ROOTS, MarshintineHollowDepths.S_VOIDGLASS, MarshintineHollowDepths.S_GLOWMOSS, MarshintineHollowDepths.S_BLEACHED -> MarshintineHollowDepths.cubeTile(meta, dir);   // v0.1.29
                case MarshintineHollowCathedral.S_ASHLAR, MarshintineHollowCathedral.S_TRACERY, MarshintineHollowCathedral.S_SLATE, MarshintineHollowCathedral.S_RED, MarshintineHollowCathedral.S_VIOLET, MarshintineHollowCathedral.S_AMBER, MarshintineHollowCathedral.S_FLOOR, MarshintineHollowCathedral.S_CRACKED -> MarshintineHollowCathedral.cubeTile(meta, dir);   // v0.1.36
                case MarshintineHollowRuins.S_VENT -> dir == 0 ? MarshintineAtlasExt.tile(MarshintineHollowRuins.T_VENT) : MarshintineAtlasExt2.tile(dir == 1 ? MarshintineAtlasExt2.T_BASALT_TOP : MarshintineAtlasExt2.T_BASALT_SIDE);
                default -> null;
            };
        }
        if (b == MarshintineFarm.DIRT && MarshintineFarm.isFarmMeta(meta)) return dir == 0 ? MarshintineFarm.farmTop(meta) : null;   // v0.1.71 farmland
        if (b == LOG_HOST && meta != 0) {
            int axis = logAxis(meta);
            boolean birch = (meta & LOG_BIRCH) != 0, mossy = (meta & LOG_MOSSY) != 0;
            boolean end = (axis == LOG_AXIS_Y && dir <= 1) || (axis == LOG_AXIS_X && dir >= 4) || (axis == LOG_AXIS_Z && (dir == 2 || dir == 3));
            if (end) return birch ? MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_BIRCH_TOP) : MarshintineAtlasMap.builtinTile(4, 0);
            if (mossy && dir == 0) return MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_LOG_MOSSY);
            // bark grain runs along the log: sideways logs use the turned bark tile where the grain crosses the face's u axis
            boolean turned = (axis == LOG_AXIS_X) || (axis == LOG_AXIS_Z && dir >= 4);
            if (birch) return MarshintineAtlasExt2.tile(turned ? MarshintineAtlasExt2.T_BIRCH_BARK_H : MarshintineAtlasExt2.T_BIRCH_BARK);
            return turned ? MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_LOG_BARK_H) : MarshintineAtlasMap.builtinTile(4, 1);
        }
        return null;
    }

    /** Sprite tile for a flower or crystal state, or null. */
    public static int[] spriteTile(int id, int meta) {
        int b = id & 0xFF;
        if (b == FLOWER_HOST) return switch (meta) {
            case F_GORSE -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_GORSE);
            case F_BLUEBELLS -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_BLUEBELLS);
            case F_THISTLE -> MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_THISTLE);
            case MarshintineHollowBiomes.F_SHROOM -> MarshintineAtlasExt.tile(MarshintineHollowBiomes.T_SHROOM);   // v0.1.23
            case MarshintineHollowBiomes.F_SPORE_TUFT -> MarshintineAtlasExt.tile(MarshintineHollowBiomes.T_SPORE_TUFT);
            default -> MarshintineFarm.spriteTile(meta);   // v0.1.71 crops
        };
        if (b == CLUSTER_HOST && MarshintineLamps.isCandleMeta(meta)) return null;   /* v0.1.151 candles are a model */
        if (b == CLUSTER_HOST && meta != 0) {
            int kind = clusterKind(meta), stage = clusterStage(meta);
            int base = kind == C_ROSE ? MarshintineAtlasExt2.T_ROSE_CLUSTER : kind == C_MARSHDUST ? MarshintineAtlasExt2.T_MARSH_CLUSTER : MarshintineAtlasExt2.T_COR_CLUSTER;
            // tiles per kind: full cluster, then small, medium and large buds
            return MarshintineAtlasExt2.tile(base + stage);
        }
        return null;
    }

    /** Height of a crystal sprite (blocks) by growth stage. */
    public static float clusterHeight(int meta) {
        return switch (clusterStage(meta)) { case 1 -> 0.32f; case 2 -> 0.52f; case 3 -> 0.72f; default -> 0.9f; };
    }

    // ---- placing and breaking -------------------------------------------------------------------------------
    /** Item dropped by a v0.1.14 state (0 nothing), or -1 when the state is not one of these. */
    public static int dropFor(int id, int meta) {
        int b = MarshintineWaterlogging.dryOf(id & 0xFF);
        int lamps = MarshintineLamps.dropFor(b, meta);   /* v0.1.151 candles, lamps, burnt-out torches */
        if (lamps != -1) return lamps;
        if (b == STONE_HOST) return switch (meta) {
            case S_BASALT -> BASALT; case S_GRANITE -> GRANITE; case S_CALCITE -> CALCITE; case S_DARK_BRICKS -> DARK_SLATE_BRICKS;
            case S_OBSIDIAN -> MarshintineVerticality.OBSIDIAN; case S_ASH -> MarshintineVerticality.HIGHLAND_ASH;   // v0.1.18
            case S_WAYSTONE_LIFT -> MarshintineVerticality.WAYSTONE_LIFT;
            case MarshintineStratosphere.S_LIGHTNING_ROD -> MarshintineStratosphere.LIGHTNING_ROD; case MarshintineStratosphere.S_CITADEL_BRICK -> MarshintineStratosphere.CITADEL_BRICK;   // v0.1.19
            case MarshintineOldKeeps.S_KEEP_BRICK -> MarshintineOldKeeps.KEEP_BRICK; case MarshintineOldKeeps.S_HOLLOWSTONE -> MarshintineOldKeeps.HOLLOWSTONE;   // v0.1.22
            case MarshintineOldKeeps.S_GATE_FRAME, MarshintineOldKeeps.S_GATE_FRAME_EYE -> MarshintineOldKeeps.VOID_GATE_FRAME;
            case MarshintineGreatGate.S_SOCKET, MarshintineGreatGate.S_SOCKET_EYE, MarshintineGreatGate.S_ARCH, MarshintineGreatGate.S_ARCH_RUNE -> MarshintineGreatGate.dropFor(meta);   // v0.1.46
            case MarshintineHollowHelix.S_STRANDLIGHT -> MarshintineHollowHelix.dropFor(meta);   // v0.1.53
            case MarshintineNeroStone.S_NEROSTONE -> MarshintineNeroStone.dropFor(meta);   // v0.1.62
            case MarshintinePumpkins.S_PUMPKIN, MarshintinePumpkins.S_CARVED, MarshintinePumpkins.S_CARVED + 1, MarshintinePumpkins.S_CARVED + 2, MarshintinePumpkins.S_CARVED + 3,
                 MarshintinePumpkins.S_JACK, MarshintinePumpkins.S_JACK + 1, MarshintinePumpkins.S_JACK + 2, MarshintinePumpkins.S_JACK + 3 -> MarshintinePumpkins.dropFor(meta);   // v0.1.71
            case MarshintineLopan.S_ELDER, MarshintineLopan.S_VENT -> MarshintineLopan.dropFor(meta);   // v0.1.73
            case MarshintineBiomes174.S_RUST, MarshintineBiomes174.S_OCHRE, MarshintineBiomes174.S_UMBER, MarshintineBiomes174.S_BLEACHED -> MarshintineBiomes174.dropFor(meta);   // v0.1.74
            case MarshintineShrines.S_SHRINE, MarshintineShrines.S_BOWL, MarshintineShrines.S_BOWL + 1, MarshintineShrines.S_BOWL + 2, MarshintineShrines.S_BOWL + 3, MarshintineShrines.S_BOWL + 4, MarshintineShrines.S_BOWL + 5, MarshintineShrines.S_BOWL + 6, MarshintineShrines.S_BOWL + 7, MarshintineShrines.S_BOWL + 8, MarshintineShrines.S_BOWL + 9 -> MarshintineShrines.dropFor(meta);   // v0.1.75
            case MarshintineEmberForge.S_GARNET_ORE, MarshintineEmberForge.S_EMBER_BRICK -> MarshintineEmberForge.dropFor(meta);   // v0.1.76
            case MarshintineHollowBelow.S_LUMEN_MOSS -> MarshintineHollowBelow.dropFor(meta);   // v0.1.77
            case MarshintineVoidRifts.S_VOID_SCAR -> MarshintineVoidRifts.dropFor(meta);   // v0.1.79
            case MarshintineRiftcraft.S_ANCHOR -> MarshintineRiftcraft.dropFor(meta);   // v0.1.80
            case MarshintineAbyss.S_ABYSSITE_ORE, MarshintineAbyss.S_ABYSS_ROOT, MarshintineAbyss.S_ROOTHEART -> MarshintineAbyss.dropFor(meta);   // v0.1.82, v0.1.85
            case MarshintineLanternMoths.S_MOTH_JAR -> MarshintineLanternMoths.dropFor(meta);   // v0.1.86
            case MarshintineAnvil.S_ANVIL -> MarshintineAnvil.dropFor(meta);   // v0.1.92
            case 90, 91, 92, 93, 94, 95, 96, 97, 98, 99 -> MarshintineSky.dropFor(meta);   // v0.1.94
            case 100, 101, 102, 103, 104 -> MarshintineStarfall.dropFor(meta);   /* v0.1.96 */
            case 105 -> MarshintineAstral.dropFor(meta);   /* v0.1.97 */
            case 106, 107, 108, 109 -> MarshintineEonTemples.dropFor(meta);   /* v0.1.98 */
            case 110, 111 -> MarshintineAerclouds.dropFor(meta);   /* v0.1.102 */
            case 112 -> MarshintineSkyForge.dropFor(meta);   /* v0.1.108 */
            case 113 -> MarshintineSkyFarm.dropFor(meta);   /* v0.1.109 */
            case 114, 115, 116, 117, 118, 119, 120, 121, 122, 123, 124 -> MarshintineUndercity.dropFor(meta);   /* v0.1.136 */
            case 126, 127, 128, 129, 130, 131, 132, 133, 134 -> MarshintineLibrary.dropFor(meta);   /* v0.1.142 */
            case MarshintineWriting.S_TABLE -> MarshintineWriting.dropFor(meta);   /* v0.1.143 */
            case MarshintineWaystations.S_BASE, MarshintineWaystations.S_TOP, MarshintineWaystations.S_TOP_LIT -> MarshintineWaystations.dropFor(meta);   /* v0.1.146 */
            case 140, 141, 142, 143, 144, 145, 146, 147, 148, 149, 150, 151, 152, 153, 154, 155, 156, 157, 158, 159 -> MarshintineBees.dropFor(meta);   /* v0.1.150 (homes drop through MarshintineBees.broken) */
            case MarshintineHollowBiomes.S_MOULD -> MarshintineHollowBiomes.HOLLOW_MOULD; case MarshintineHollowBiomes.S_STEM -> MarshintineHollowBiomes.FUNGAL_STEM;   // v0.1.23
            case MarshintineHollowBiomes.S_GREY_CAP -> MarshintineHollowBiomes.GREY_CAP; case MarshintineHollowBiomes.S_GLOOMCAP -> MarshintineHollowBiomes.GLOOMCAP;
            case MarshintineHollowRuins.S_BONE -> MarshintineHollowRuins.BONE_BLOCK; case MarshintineHollowRuins.S_BRICK -> MarshintineHollowRuins.HOLLOW_BRICK;   // v0.1.24
            case MarshintineHollowRuins.S_CRACKED -> MarshintineHollowRuins.CRACKED_HOLLOW_BRICK; case MarshintineHollowRuins.S_VOIDSILVER -> MarshintineHollowRuins.RAW_VOIDSILVER;
            case MarshintineHollowRuins.S_GLOAMITE -> MarshintineHollowRuins.GLOAMITE_SHARD; case MarshintineHollowRuins.S_HUSH -> MarshintineHollowRuins.HUSH_VEIN;
            case MarshintineHollowRuins.S_VENT -> MarshintineHollowRuins.EMBER_VENT;
            case MarshintineVoidNet.S_CORE -> MarshintineVoidNet.VOID_CORE; case MarshintineVoidNet.S_CABLE -> MarshintineVoidNet.VOID_CABLE; case MarshintineVoidNet.S_DRIVE -> MarshintineVoidNet.VOID_DRIVE;   // v0.1.25
            case MarshintineAirships.S_BENCH -> MarshintineAirships.WRIGHT_BENCH;
            case MarshintineHollowDepths.S_ROOTS, MarshintineHollowDepths.S_VOIDGLASS, MarshintineHollowDepths.S_GLOWMOSS, MarshintineHollowDepths.S_BLEACHED -> MarshintineHollowDepths.dropFor(meta);   // v0.1.29
            case MarshintineHollowCathedral.S_ASHLAR, MarshintineHollowCathedral.S_TRACERY, MarshintineHollowCathedral.S_SLATE, MarshintineHollowCathedral.S_RED, MarshintineHollowCathedral.S_VIOLET, MarshintineHollowCathedral.S_AMBER, MarshintineHollowCathedral.S_FLOOR, MarshintineHollowCathedral.S_CRACKED -> MarshintineHollowCathedral.dropFor(meta);   // v0.1.36
            case MarshintineVoidNet.S_TERMINAL -> MarshintineVoidNet.VOID_TERMINAL; case MarshintineVoidNet.S_IMPORT -> MarshintineVoidNet.IMPORT_BUS; case MarshintineVoidNet.S_EXPORT -> MarshintineVoidNet.EXPORT_BUS;
            case S_BUDDING_ROSE, S_BUDDING_CORUNDUM -> 0;   // budding crystal crumbles when mined; only its shards can be gathered
            default -> -1;
        };
        if (b == LOG_HOST && meta != 0) return (meta & LOG_BIRCH) != 0 ? BIRCH_LOG : LOG_HOST;
        if (b == FLOWER_HOST) return switch (meta) { case F_GORSE -> GORSE; case F_BLUEBELLS -> BLUEBELLS; case F_THISTLE -> THISTLE; case MarshintineHollowBiomes.F_SHROOM -> MarshintineHollowBiomes.HOLLOW_SHROOM; case MarshintineHollowBiomes.F_SPORE_TUFT -> MarshintineHollowBiomes.SPORE_TUFT; case MarshintineSkyFarm.F_VINE_RIPE -> MarshintineSkyFarm.GLOW_BERRIES; case MarshintineSkyFarm.F_VINE -> 0; default -> -1; };   /* v0.1.109 glowvines */
        if (b == CLUSTER_HOST && meta != 0) {
            if (clusterStage(meta) != 0) return 0;   // buds break to nothing: let them grow
            int kind = clusterKind(meta);
            return kind == C_ROSE ? ROSE_CLUSTER : kind == C_MARSHDUST ? MARSHDUST_CLUSTER : CLUSTER_HOST;
        }
        if (isLitter(b, meta)) return LEAF_LITTER;
        return -1;
    }

    /**
     * State a v0.1.14 item places (Integer.MIN_VALUE when not ours). Logs lie along the axis of the face clicked;
     * crystals hang when placed against a ceiling.
     */
    public static int placeState(int host, int itemMeta, int dx, int dy, int dz) {
        switch (host) {
            case LOG_HOST: { int axis = dy != 0 ? LOG_AXIS_Y : dx != 0 ? LOG_AXIS_X : LOG_AXIS_Z; return (itemMeta & ~3) | axis; }
            case FLOWER_HOST: return itemMeta == 0 ? Integer.MIN_VALUE : itemMeta;
            case CLUSTER_HOST: if (MarshintineLamps.isCandleMeta(itemMeta)) return itemMeta;   /* v0.1.151 candles stand (canStay wants a floor) */
                return itemMeta == 0 ? Integer.MIN_VALUE : (itemMeta & ~C_HANGING) | (dy > 0 ? C_HANGING : 0);
            case STONE_HOST: return itemMeta >= S_BASALT && itemMeta <= S_BUDDING_CORUNDUM ? itemMeta : Integer.MIN_VALUE;
            default: return Integer.MIN_VALUE;
        }
    }

    /** Whether a placed plant, crystal or leaf litter has the support it needs (solid below, or above for hanging crystals). */
    public static boolean canStay(int host, int meta, boolean solidBelow, boolean solidAbove) {
        if (host == FLOWER_HOST && (meta == MarshintineSkyFarm.F_VINE || meta == MarshintineSkyFarm.F_VINE_RIPE)) return true;   /* v0.1.109: glowvines hang (the farm tick drops one with nothing above) */
        if (host == FLOWER_HOST && meta != 0) return solidBelow;
        if (host == CLUSTER_HOST && MarshintineLamps.isCandleMeta(meta)) return solidBelow;   /* v0.1.151 */
        if (host == CLUSTER_HOST && meta != 0) return clusterHanging(meta) ? solidAbove : solidBelow;
        if (isLitter(host, meta)) return solidBelow;
        return true;
    }

    /** Turns a heavy slate door with a Treasury Key: both halves open (or shut) together. Returns true when now open. */
    public static boolean turnKey(InfiniteChunkWorld w, int x, int y, int z) {
        int door = MarshintineNewBlocks.SLATE_DOOR;
        if ((w.getBlockIfLoaded(x, y, z) & 0xFF) != door) return false;
        int m = w.getMeta(x, y, z) ^ MarshintineBlockStates.DOOR_OPEN;
        w.setMeta(x, y, z, m);
        int oy = (m & MarshintineBlockStates.DOOR_TOP) != 0 ? y - 1 : y + 1;
        if ((w.getBlockIfLoaded(x, oy, z) & 0xFF) == door) w.setMeta(x, oy, z, w.getMeta(x, oy, z) ^ MarshintineBlockStates.DOOR_OPEN);
        return (m & MarshintineBlockStates.DOOR_OPEN) != 0;
    }

    // ---- recipes ---------------------------------------------------------------------------------------------
    /** v0.1.14 shaped recipes over the trimmed pattern p (h rows, w columns); null when none matches. */
    public static int[] recipe(int[] p, int h, int w) {
        final int INGOT = 85, CORUNDUM = 48, STICK = 12;
        if (h == 2 && w == 2 && BetaMenuSystem.eq(p, BASALT, BASALT, BASALT, BASALT)) return new int[]{DARK_SLATE_BRICKS, 4};
        if (h == 1 && w == 1 && p[0] == BIRCH_LOG) return new int[]{10, 4};                 // birch logs saw into timber planks
        if (h == 1 && w == 1 && p[0] == ROSE_CLUSTER) return new int[]{186, 3};             // rose crystal shards
        if (h == 1 && w == 1 && p[0] == MARSHDUST_CLUSTER) return new int[]{237, 4};        // marshdust
        // v0.1.151: gorse, bluebells and thistles grind into their own dyes now (MarshintineDyes: two each)
        if (h == 3 && w == 3 && BetaMenuSystem.eq(p, CORUNDUM, INGOT, CORUNDUM, 0, STICK, 0, 0, STICK, 0)) return new int[]{DWARVEN_MATTOCK, 1};
        if (h == 3 && w == 2 && BetaMenuSystem.eq(p, CORUNDUM, INGOT, CORUNDUM, STICK, 0, STICK)) return new int[]{DWARVEN_WAR_AXE, 1};
        return null;
    }
}
