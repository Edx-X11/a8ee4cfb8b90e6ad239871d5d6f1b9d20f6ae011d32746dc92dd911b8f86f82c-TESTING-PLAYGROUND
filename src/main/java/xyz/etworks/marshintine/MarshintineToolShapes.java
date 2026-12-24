package xyz.etworks.marshintine;

/**
 * v0.1.76 fix: the classic tool shapes in the crafting grid, for every material.
 *
 * <p>The grid trims empty rows and columns before matching, so an axe or hoe arrives as a 3 x 2 pattern and a shovel or
 * sword as 3 x 1. Only the pickaxes and a few slate tools had matching shapes, so most axes, hoes, shovels and swords
 * (and every cobalt and rose gold tool) could only be made from the recipe book. This matches the trimmed shapes,
 * either way round, for planks, slate, cobalt, rose gold, rose crystal and voidsilver; the tool comes from the registry by
 * its key, so a missing one simply doesn't match.
 */
public final class MarshintineToolShapes {
    private MarshintineToolShapes() {}

    static final int STICK = 12;
    /** {material item, key prefix of its tools}. Corundum tools are upgrades, garnet ones live in MarshintineEmberForge. */
    static final Object[][] MATERIALS = {{10, "wooden_"}, {3, "stone_"}, {85, "iron_"}, {87, "gold_"}, {7, "rose_crystal_"}, {412, "voidsilver_"}, {413, "gloamite_"}, {489, "rift_"}, {498, "abyssite_"}, {507, "rootwood_"}, {517, "heartsteel_"}, {539, "astral_"}};   /* v0.1.97 astral alloy */   // v0.1.77 gloamite; v0.1.80 rift shards

    public static int[] recipe(int[] p, int h, int w) {
        if (p == null || h != 3 || w < 1 || w > 3) return null;
        int m = 0;
        for (int v : p) if (v != 0 && v != STICK) { if (m != 0 && v != m) return null; m = v; }
        if (m == 0) return null;
        String prefix = null;
        for (Object[] e : MATERIALS) if ((int) e[0] == m) prefix = (String) e[1];
        if (prefix == null) return null;
        final int S = STICK;
        String tool = null;
        if (w == 3 && same(p, m, m, m, 0, S, 0, 0, S, 0)) tool = "pickaxe";
        else if (w == 2 && (same(p, m, m, m, S, 0, S) || same(p, m, m, S, m, S, 0))) tool = "axe";
        else if (w == 2 && (same(p, m, m, 0, S, 0, S) || same(p, m, m, S, 0, S, 0))) tool = "hoe";
        else if (w == 1 && same(p, m, S, S)) tool = "shovel";
        else if (w == 1 && same(p, m, m, S)) tool = "sword";
        if (tool == null) return null;
        int id = idOf(prefix + tool);
        return id > 0 ? new int[]{id, 1} : null;
    }

    static boolean same(int[] p, int... want) {
        if (p.length != want.length) return false;
        for (int i = 0; i < want.length; i++) if (p[i] != want[i]) return false;
        return true;
    }

    static final java.util.Map<String, Integer> IDS = new java.util.concurrent.ConcurrentHashMap<>();
    static int idOf(String key) {
        return IDS.computeIfAbsent(key, k -> {
            for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { var d = MarshintineItemRegistry.get(id); if (d != null && k.equals(d.key)) return id; }
            return 0;
        });
    }
}
