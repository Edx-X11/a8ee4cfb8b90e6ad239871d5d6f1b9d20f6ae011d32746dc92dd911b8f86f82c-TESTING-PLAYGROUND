package xyz.etworks.marshintine;

import java.util.*;

/**
 * Per-biome values from {@code data/marshintine_biomes.rbis} (v0.1.4). Each {@code game.biome("marshintine:...", {...})}
 * entry may set {@code grass: [r, g, b]} (0..1), {@code tree_rarity} (one tree in N grass columns, 0 = none),
 * {@code heather} and {@code berries} (ground cover chance per grass column, 0..1), {@code snow_above} (Y),
 * {@code herds: { baa: w, coo: w }} (spawn weights) and {@code display_name}. Anything left out keeps the built-in
 * value from {@link BiomeProvider.Biome}. Generation reads arrays indexed by the biome ordinal.
 */
public final class MarshintineBiomeConfig {
    private MarshintineBiomeConfig() {}

    static final int N = BiomeProvider.Biome.values().length;
    private static volatile Snapshot snap = defaults();

    public static final class Snapshot {
        public final float[][] grass = new float[N][];
        public final int[] treeRarity = new int[N], snowAbove = new int[N];
        public final double[] heather = new double[N], berries = new double[N], baa = new double[N], coo = new double[N];
        public final String[] displayName = new String[N];
    }

    static Snapshot defaults() {
        Snapshot s = new Snapshot();
        for (BiomeProvider.Biome b : BiomeProvider.Biome.values()) {
            int i = b.ordinal();
            s.grass[i] = new float[]{b.grassR, b.grassG, b.grassB};
            s.treeRarity[i] = b.treeRarity;
            s.heather[i] = b.heather; s.berries[i] = b.berries;
            s.snowAbove[i] = b.snowAbove;
            s.baa[i] = b.baaWeight; s.coo[i] = b.cooWeight;
            s.displayName[i] = b.displayName;
        }
        return s;
    }

    public static Snapshot get() { return snap; }

    /** Namespaced id of a biome, e.g. {@code marshintine:sleepy_valley}. */
    public static String id(BiomeProvider.Biome b) { return "marshintine:" + b.name().toLowerCase(Locale.ROOT); }

    public static BiomeProvider.Biome byId(String id) {
        String k = id.startsWith("marshintine:") ? id.substring(12) : id;
        try { return BiomeProvider.Biome.valueOf(k.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; }
    }

    static void apply(Map<String, Map<String, Object>> entries, List<String> problems) {
        Snapshot s = defaults();
        for (Map.Entry<String, Map<String, Object>> e : entries.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue().get("planned"))) continue;   // design entries, not generated yet
            BiomeProvider.Biome b = byId(e.getKey());
            if (b == null) { problems.add("biome " + e.getKey() + " is not a Marshintine biome (custom biomes are not generated yet)"); continue; }
            int i = b.ordinal();
            Map<String, Object> m = e.getValue();
            if (m.get("grass") instanceof List<?> l && l.size() >= 3)
                s.grass[i] = new float[]{f(l.get(0), s.grass[i][0]), f(l.get(1), s.grass[i][1]), f(l.get(2), s.grass[i][2])};
            if (m.get("tree_rarity") instanceof Number n) s.treeRarity[i] = Math.max(0, n.intValue());
            if (m.get("heather") instanceof Number n) s.heather[i] = clamp01(n.doubleValue());
            if (m.get("berries") instanceof Number n) s.berries[i] = clamp01(n.doubleValue());
            if (m.get("snow_above") instanceof Number n) s.snowAbove[i] = n.intValue();
            if (m.get("display_name") != null) s.displayName[i] = String.valueOf(m.get("display_name"));
            if (m.get("herds") instanceof Map<?, ?> h) {
                if (h.get("baa") instanceof Number n) s.baa[i] = Math.max(0, n.doubleValue());
                if (h.get("coo") instanceof Number n) s.coo[i] = Math.max(0, n.doubleValue());
            }
        }
        snap = s;
    }

    private static float f(Object o, float def) { return o instanceof Number n ? (float) Math.max(0, Math.min(1.5, n.doubleValue())) : def; }
    private static double clamp01(double v) { return Math.max(0, Math.min(1, v)); }
}
