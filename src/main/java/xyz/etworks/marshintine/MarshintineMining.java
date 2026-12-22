package xyz.etworks.marshintine;

/**
 * v0.1.69: how long a block takes to break, the classic way (asked for by Māddie: pickaxes no longer clear stone in an
 * instant).
 *
 * <p>Every tick a block takes damage of <i>speed / hardness / 30</i>, or <i>/ 100</i> when the block needs a better tool
 * than the one held to drop anything; it breaks at 1. Speed is the tool's own (wood 2, stone 4, iron 6, rose crystal 8,
 * gold 12, with more for the deep tiers) when it is the right kind of tool for the block, otherwise 1 (a hand). The
 * Efficiency enchantment adds level squared plus one. So Highland Slate (hardness 1.5) takes about 1.15 s with a wooden
 * pickaxe, 0.6 s with stone, 0.4 s with iron and 7.5 s by hand; soil about 0.9 s by hand and 0.45 s with a wooden
 * shovel; plants and flowers still break at once.
 */
public final class MarshintineMining {
    private MarshintineMining() {}

    public static final float TICKS = 20f;

    /** The held tool's speed against this block: its own speed when it is the right kind of tool, else 1. */
    public static float toolSpeed(int blockId, int toolItem, int efficiency) {
        int need = MarshintineBlockData.tool(blockId & 0xFF);
        if (need == 0 || toolItem <= 0) return 1f;
        MarshintineItemRegistry.ItemDef t = MarshintineItemRegistry.get(toolItem);
        if (t == null || !t.isTool()) return 1f;
        String cls = MarshintineBlockData.TOOL_NAMES[need].toUpperCase(java.util.Locale.ROOT);
        if (!cls.equals(t.toolClass)) return 1f;
        float s = Math.max(1f, t.miningEfficiency);
        if (efficiency > 0) s += efficiency * efficiency + 1;
        return s;
    }

    /**
     * Break progress per second (1 = broken). 0 for unbreakable blocks; effectively instant for plants and other
     * blocks with no hardness. canHarvest: the tool held is good enough for the block to drop.
     */
    public static float perSecond(int blockId, int toolItem, boolean canHarvest, int efficiency, float extra) {
        float h = MarshintineBlockData.hardness(blockId & 0xFF);
        if (h < 0) return 0f;
        if (h < 0.05f) return 40f;
        float speed = toolSpeed(blockId, toolItem, efficiency) * Math.max(0.1f, extra);
        return TICKS * speed / h / (canHarvest ? 30f : 100f);
    }

    /** Seconds to break a block (for tests and the tooltip). */
    public static float seconds(int blockId, int toolItem, boolean canHarvest) {
        float r = perSecond(blockId, toolItem, canHarvest, 0, 1f);
        return r <= 0 ? Float.POSITIVE_INFINITY : 1f / r;
    }
}
