package xyz.etworks.marshintine;

/**
 * Alpha v0.1.21: the full tool ladder and harvest tiers.
 *
 * <p>Tiers, like the classic sandbox progression but with Highland materials:</p>
 * <pre>
 *  1 Wood       -> slate, coal, sandstone, bricks
 *  2 Slate      -> deep cobalt (the iron ore), deep amethyst, Marshdust ore
 *  3 Iron       -> rose crystal (the diamond), corundum
 *  4 Rose Crystal -> obsidian
 *  5 Corundum   (upgrade a rose crystal tool with 2 corundum and a cobalt ingot) -> everything, fastest, longest-lived
 *  Rose gold tools are fast but only harvest like wood.
 * </pre>
 * <p>Breaking a block the held tool cannot harvest is slow (30% speed) and drops nothing, as players expect.</p>
 */
public final class MarshintineTools121 {
    private MarshintineTools121() { }
    public static final int CORUNDUM_PICKAXE = 383, CORUNDUM_AXE = 384, CORUNDUM_SHOVEL = 385, CORUNDUM_HOE = 386, CORUNDUM_SWORD = 387,
            ROSE_GOLD_BROADSWORD = 388, ROSE_CRYSTAL_BROADSWORD = 389;
    public static final int FIRST_ITEM = CORUNDUM_PICKAXE, LAST_ITEM = ROSE_CRYSTAL_BROADSWORD;
    static final int STICK = 12, PLANKS = 10, ROSE_GOLD = 87, ROSE_CRYSTAL = 7, CORUNDUM = 48, COBALT_INGOT = 85;
    static final int RC_PICK = 17, RC_AXE = 118, RC_SHOVEL = 119, RC_HOE = 121, RC_SWORD = 120;

    /** The harvest level of a tool (0 = not a pickaxe or nothing held). */
    public static int harvestLevel(int toolId) {
        MarshintineItemRegistry.ItemDef t = MarshintineItemRegistry.get(toolId);
        if (t == null || !t.isTool() || !"PICKAXE".equals(t.toolClass)) return 0;
        if (t.key.startsWith("gold_")) return 1;   // rose gold: quick, but soft
        return t.toolTier;
    }

    /** The pickaxe tier a block needs before it drops anything (0 = none needed). */
    public static int requiredTier(int blockId, int meta) {
        int b = blockId & 0xFF;
        if (MarshintinePumpkins.is(b, meta)) return 0;   // v0.1.71: pumpkins come away by hand
        if (MarshintineNaturalSlabs.is(b, meta)) return requiredTier(MarshintineNaturalSlabs.material(meta), 0);   /* v0.1.155 as its ground */
        if (b == MarshintineStates114.STONE_HOST && MarshintineSky.isSky(meta)) return MarshintineSky.requiredTier(meta);   // v0.1.94
        if (b == MarshintineStates114.STONE_HOST && MarshintineStarfall.is(meta)) return MarshintineStarfall.requiredTier(meta);   /* v0.1.96 */
        if (b == MarshintineStates114.STONE_HOST && MarshintineAstral.is(meta)) return 1;   /* v0.1.97 the loader: any pickaxe */
        if (b == MarshintineStates114.STONE_HOST && MarshintineEonTemples.is(meta)) return MarshintineEonTemples.requiredTier(meta);   /* v0.1.98 */
        if (b == MarshintineStates114.STONE_HOST && (meta == MarshintineAbyss.S_ROOTHEART || meta == MarshintineLanternMoths.S_MOTH_JAR)) return 0;   // v0.1.86: a jar comes away by hand   // v0.1.85: soft pith, picked by hand
        if (b == MarshintineStates114.STONE_HOST && meta == MarshintineStates114.S_OBSIDIAN) return 4;
        if (b == MarshintineStates114.STONE_HOST && meta == MarshintineAbyss.S_ABYSSITE_ORE) return 5;   // v0.1.82: voidsilver, gloamite or rift
        if (b == MarshintineStates114.STONE_HOST && meta == MarshintineEmberForge.S_GARNET_ORE) return 4;   // v0.1.76: rose crystal or better
        if (b == MarshintineStates114.STONE_HOST && meta == MarshintineEmberForge.S_EMBER_BRICK) return 1;
        if (b == MarshintineStates114.STONE_HOST && (meta == MarshintineOldKeeps.S_GATE_FRAME || meta == MarshintineOldKeeps.S_GATE_FRAME_EYE || (meta >= MarshintineGreatGate.S_SOCKET && meta <= MarshintineGreatGate.S_ARCH_RUNE))) return 5;   // v0.1.22: only corundum lifts a gate frame
        if (b == MarshintineStates114.STONE_HOST && meta == MarshintineOldKeeps.S_HOLLOWSTONE) return 3;
        if (b == MarshintineStates114.STONE_HOST && (meta == MarshintineHollowRuins.S_VOIDSILVER || meta == MarshintineHollowRuins.S_GLOAMITE)) return 5;   // v0.1.24: corundum or better
        if (b == MarshintineStates114.STONE_HOST && (meta == MarshintineHollowRuins.S_BRICK || meta == MarshintineHollowRuins.S_CRACKED)) return 3;
        if (b == MarshintineStates114.STONE_HOST && meta == MarshintineHollowDepths.S_VOIDGLASS) return 3;   // v0.1.29: like rose crystal
        if (b == 83 || b == 84 || b == 236) return 2;   // deep cobalt, deep amethyst, Marshdust ore
        if (b == 7 || b == 48) return 3;                // rose crystal, corundum
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(b);
        if (d != null && d.miningRequirement != null && d.miningRequirement.startsWith("PICKAXE")) return 1;
        return 0;
    }

    public static boolean canHarvest(int toolId, int blockId, int meta) {
        int need = requiredTier(blockId, meta);
        return need == 0 || harvestLevel(toolId) >= need;
    }

    /** Recipes: the Corundum upgrade (a rose crystal tool, 2 corundum and a cobalt ingot, anywhere in the grid) and the two new broadswords. */
    public static int[] recipe(int[] p, int h, int w) {
        if (p == null) return null;
        int base = 0, cor = 0, cob = 0, other = 0;
        for (int id : p) {
            if (id == 0) continue;
            if (id == RC_PICK || id == RC_AXE || id == RC_SHOVEL || id == RC_HOE || id == RC_SWORD) { if (base != 0) other++; base = id; }
            else if (id == CORUNDUM) cor++;
            else if (id == COBALT_INGOT) cob++;
            else other++;
        }
        if (base != 0 && cor == 2 && cob == 1 && other == 0) {
            int out = base == RC_PICK ? CORUNDUM_PICKAXE : base == RC_AXE ? CORUNDUM_AXE : base == RC_SHOVEL ? CORUNDUM_SHOVEL : base == RC_HOE ? CORUNDUM_HOE : CORUNDUM_SWORD;
            return new int[]{out, 1};
        }
        if (h == 2 && w == 3) {   // broadsword: 2 material over material-stick-material, like the others
            int m = p[1];
            if (p[0] == 0 && p[2] == 0 && p[3] == m && p[4] == STICK && p[5] == m && (m == ROSE_GOLD || m == ROSE_CRYSTAL)) return new int[]{m == ROSE_GOLD ? ROSE_GOLD_BROADSWORD : ROSE_CRYSTAL_BROADSWORD, 1};
        }
        return null;
    }

    // ---- icons: the same pixel style as the other tools, painted in memory ----------------------------------------------
    static int shade(int c, float f) {
        int r = Math.min(255, Math.round(((c >> 16) & 255) * f)), g = Math.min(255, Math.round(((c >> 8) & 255) * f)), b = Math.min(255, Math.round((c & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }

    /** 16 x 16 icon for items 383..389, or null. */
    public static int[] icon16(int id) {
        if (id < FIRST_ITEM || id > LAST_ITEM) return null;
        int[] t = new int[256];
        int head = id == ROSE_GOLD_BROADSWORD ? 0xFFE7A08A : id == ROSE_CRYSTAL_BROADSWORD ? 0xFFF08CB8 : 0xFF3E5FA8;   // corundum: deep sapphire blue
        int edge = id == ROSE_GOLD_BROADSWORD ? 0xFFFFD2C2 : id == ROSE_CRYSTAL_BROADSWORD ? 0xFFFFD0E6 : 0xFF8FB4F2;
        int handle = 0xFF6B4A2B, handleDark = 0xFF4A321C;
        // handle: a diagonal from the bottom-left
        for (int i = 0; i < 8; i++) { px(t, 2 + i, 13 - i, handle); px(t, 3 + i, 13 - i, handleDark); }
        switch (id) {
            case CORUNDUM_PICKAXE -> { for (int i = 0; i < 11; i++) { int x = 3 + i, y = 2 + Math.abs(i - 5) / 2; px(t, x, y, head); px(t, x, y + 1, shade(head, 0.75f)); } px(t, 3, 4, edge); px(t, 13, 4, edge); }
            case CORUNDUM_AXE -> { for (int y = 1; y < 8; y++) for (int x = 8; x < 14 - Math.abs(y - 4) / 2; x++) px(t, x, y, y < 3 ? edge : head); }
            case CORUNDUM_SHOVEL -> { for (int y = 1; y < 7; y++) for (int x = 10; x < 15; x++) if (Math.abs(x - 12) + Math.max(0, 2 - y) < 3) px(t, x, y, y == 1 ? edge : head); }
            case CORUNDUM_HOE -> { for (int x = 8; x < 14; x++) { px(t, x, 2, head); px(t, x, 3, shade(head, 0.75f)); } px(t, 8, 4, head); px(t, 13, 2, edge); }
            default -> {   // swords and broadswords: a blade along the diagonal, a cross-guard
                boolean broad = id != CORUNDUM_SWORD;
                for (int i = 0; i < 9; i++) { int x = 6 + i, y = 9 - i; px(t, x, y, head); px(t, x - 1, y, edge); if (broad) px(t, x, y + 1, shade(head, 0.8f)); }
                for (int i = -2; i <= 2; i++) px(t, 5 + i, 10 + i, 0xFF8C9098);
            }
        }
        return t;
    }
}
