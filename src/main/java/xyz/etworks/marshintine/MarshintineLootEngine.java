package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loot tables (v0.1.4).
 *
 * <p>Tables come from {@code data/RBI_loot_tables/*.rbis} through {@link MarshintineRbisHost} and are hot-reloaded
 * by {@code /reload}. A few built-in tables stay as a fallback, so chests are never empty when the data folder is
 * missing. A table has a roll range and two kinds of entries:</p>
 * <ul>
 *   <li>weighted entries ({@code weight}): {@code rolls} picks, each choosing one entry by weight;</li>
 *   <li>independent entries ({@code chance} 0..1): each is rolled once, on top of the weighted picks.</li>
 * </ul>
 * <p>Entries can name an item by id or registry key, give a {@code min..max} count and limit themselves to biomes
 * ({@code biomes: ["marshintine:frozen_river", ...]}), which is how fishing catches depend on the water fished.</p>
 */
public class MarshintineLootEngine {

    public static class LootEntry {
        public final int itemId, minCount, maxCount, weight;
        public final double chance;                 // < 0: weighted entry; 0..1: independent roll
        public final Set<String> biomes;            // empty = everywhere
        public LootEntry(int itemId, int minCount, int maxCount, int weight) { this(itemId, minCount, maxCount, weight, -1, Set.of()); }
        public LootEntry(int itemId, int minCount, int maxCount, int weight, double chance, Set<String> biomes) {
            this.itemId = itemId; this.minCount = Math.max(0, minCount); this.maxCount = Math.max(this.minCount, maxCount);
            this.weight = Math.max(0, weight); this.chance = chance; this.biomes = biomes;
        }
        boolean allowedIn(String biome) { return biomes.isEmpty() || biome == null || biomes.contains(biome); }
    }

    public static final class LootTable {
        public final String id; public final int rollsMin, rollsMax;
        public final List<LootEntry> entries;
        public LootTable(String id, int rollsMin, int rollsMax, List<LootEntry> entries) {
            this.id = id; this.rollsMin = Math.max(0, rollsMin); this.rollsMax = Math.max(this.rollsMin, rollsMax); this.entries = entries;
        }
    }

    /** Pending chest loot by world block key ("x,y,z"), rolled the first time a player opens the chest. */
    public static final Map<String, String> PENDING_CHEST_LOOT = new ConcurrentHashMap<>();
    /** Weighted pools by table id (kept for older callers and tests). */
    public static final Map<String, List<LootEntry>> LOOT_TABLES = new ConcurrentHashMap<>();
    static final Map<String, LootTable> TABLES = new ConcurrentHashMap<>();
    static volatile int scriptTables = 0;

    static { resetDefaults(); }

    /** Clears pending chests and restores the built-in tables (data tables are re-applied by the host). */
    public static void resetDefaults() {
        PENDING_CHEST_LOOT.clear();
        installBuiltins();
        MarshintineScripting.reapplyLoot();
    }

    /** Forgets pending chests only (a world was closed); tables stay. */
    public static void resetPending() { PENDING_CHEST_LOOT.clear(); }

    static void installBuiltins() {
        TABLES.clear(); LOOT_TABLES.clear(); scriptTables = 0;
        put(new LootTable("marshintine:ruined_shrine_chest", 4, 7, List.of(
                new LootEntry(87, 1, 4, 24), new LootEntry(86, 2, 6, 28), new LootEntry(85, 1, 3, 20), new LootEntry(93, 1, 1, 8),
                new LootEntry(92, 1, 1, 6), new LootEntry(47, 1, 3, 22), new LootEntry(82, 1, 2, 18), new LootEntry(102, 3, 8, 25),
                new LootEntry(13, 4, 12, 30))));
        put(new LootTable("marshintine:sea_temple_chest", 4, 7, List.of(
                new LootEntry(46, 2, 5, 30), new LootEntry(139, 1, 1, 10), new LootEntry(143, 2, 6, 22), new LootEntry(86, 1, 4, 18),
                new LootEntry(87, 1, 3, 14), new LootEntry(165, 1, 3, 20), new LootEntry(167, 3, 9, 24), new LootEntry(78, 1, 1, 6),
                new LootEntry(93, 1, 1, 4))));
        put(new LootTable("marshintine:geode_chamber_chest", 4, 7, List.of(
                new LootEntry(7, 2, 5, 30), new LootEntry(86, 3, 8, 30), new LootEntry(87, 1, 3, 18), new LootEntry(49, 1, 2, 15),
                new LootEntry(90, 1, 1, 6))));
    }

    static void put(LootTable t) { TABLES.put(t.id, t); LOOT_TABLES.put(t.id, t.entries); }

    /** Installs tables parsed from the data files on top of the built-ins. Returns problems found. */
    public static List<String> applyScriptTables(List<Map<String, Object>> tables) {
        List<String> problems = new ArrayList<>();
        installBuiltins();
        int n = 0;
        for (Map<String, Object> t : tables) {
            if (Boolean.TRUE.equals(t.get("inject"))) continue;   // injections go on top, below
            String id = String.valueOf(t.get("id"));
            int[] rolls = range(t.get("rolls"), 1, 1);
            List<LootEntry> entries = entries(id, t.get("entries"), problems);
            if (entries.isEmpty()) { problems.add(id + ": no usable entries"); continue; }
            put(new LootTable(id, rolls[0], rolls[1], entries));
            n++;
        }
        // [[Baa Added Ideas]] (v0.1.12): game.loot_inject(...) adds entries (and optional bonus rolls) to existing tables,
        // whichever file or mod defined them and in whatever order the files load
        for (Map<String, Object> t : tables) {
            if (!Boolean.TRUE.equals(t.get("inject"))) continue;
            String id = String.valueOf(t.get("id"));
            LootTable base = TABLES.get(id);
            if (base == null) { problems.add("loot_inject: there is no table " + id); continue; }
            List<LootEntry> more = entries(id, t.get("entries"), problems);
            if (more.isEmpty()) continue;
            List<LootEntry> all = new ArrayList<>(base.entries); all.addAll(more);
            int bonus = (int) Math.max(0, num(t.get("bonus_rolls"), 0));
            put(new LootTable(id, base.rollsMin + bonus, base.rollsMax + bonus, all));
        }
        scriptTables = n;
        return problems;
    }

    /** Parses a list of entry maps (shared by loot_table and loot_inject). */
    static List<LootEntry> entries(String id, Object es, List<String> problems) {
        List<LootEntry> entries = new ArrayList<>();
        if (es instanceof List<?> list) for (Object o : list) {
            if (!(o instanceof Map<?, ?> m)) continue;
            int item = resolveItem(m.get("item"));
            if (item <= 0) { problems.add(id + ": unknown item " + m.get("item")); continue; }
            int[] cnt = m.containsKey("count") ? range(m.get("count"), 1, 1) : new int[]{(int) num(m.get("min"), 1), (int) num(m.get("max"), num(m.get("min"), 1))};
            double chance = m.containsKey("chance") ? Math.max(0, Math.min(1, num(m.get("chance"), 1))) : -1;
            Set<String> biomes = new HashSet<>();
            if (m.get("biomes") instanceof List<?> bl) for (Object b : bl) biomes.add(ns(String.valueOf(b)));
            entries.add(new LootEntry(item, cnt[0], cnt[1], (int) num(m.get("weight"), chance >= 0 ? 0 : 1), chance, biomes));
        }
        return entries;
    }

    public static boolean has(String tableId) { return tableId != null && TABLES.containsKey(tableId); }
    public static LootTable table(String tableId) { return TABLES.get(tableId); }

    public static void registerLootChest(int wx, int wy, int wz, String tableId) {
        if (tableId == null || tableId.isEmpty()) tableId = "marshintine:ruined_shrine_chest";
        PENDING_CHEST_LOOT.put(MarshintineStorage.chestKey(wx, wy, wz), tableId);   /* v0.1.122 */
    }

    public static void addCustomLootRule(String tableId, int itemId, int minCount, int maxCount, int weight) {
        LootTable old = TABLES.get(tableId);
        List<LootEntry> l = new ArrayList<>(old == null ? List.of() : old.entries);
        l.add(new LootEntry(itemId, minCount, maxCount, Math.max(1, weight)));
        put(new LootTable(tableId, old == null ? 4 : old.rollsMin, old == null ? 7 : old.rollsMax, l));
    }

    public static List<int[]> rollChestLootIfPending(int wx, int wy, int wz, long worldSeed) {
        String key = MarshintineStorage.chestKey(wx, wy, wz);
        String tableId = PENDING_CHEST_LOOT.remove(key);
        if (tableId == null && MarshintineStorage.dimension != 0) tableId = PENDING_CHEST_LOOT.remove(MarshintineStorage.plainKey(key));   /* v0.1.122: unopened loot from an older save */
        if (tableId == null) return Collections.emptyList();
        LootTable t = TABLES.getOrDefault(tableId, TABLES.get("marshintine:ruined_shrine_chest"));
        Random rng = new Random(worldSeed ^ (wx * 341873128712L) ^ (wy * 19349663L) ^ (wz * 132897987541L));
        return roll(t, rng, null);
    }

    /** Rolls a table: {itemId, count} stacks (merged per item). Unknown table: empty list. */
    public static List<int[]> roll(String tableId, Random rng, String biome) {
        return roll(TABLES.get(tableId), rng, biome);
    }

    public static List<int[]> roll(LootTable t, Random rng, String biome) {
        if (t == null) return Collections.emptyList();
        List<int[]> stacks = new ArrayList<>();
        List<LootEntry> weighted = new ArrayList<>();
        int total = 0;
        for (LootEntry e : t.entries) if (e.chance < 0 && e.weight > 0 && e.allowedIn(biome)) { weighted.add(e); total += e.weight; }
        int rolls = t.rollsMin + (t.rollsMax > t.rollsMin ? rng.nextInt(t.rollsMax - t.rollsMin + 1) : 0);
        for (int r = 0; r < rolls && total > 0; r++) {
            int pick = rng.nextInt(total), acc = 0;
            for (LootEntry e : weighted) {
                acc += e.weight;
                if (pick < acc) { add(stacks, e, rng); break; }
            }
        }
        for (LootEntry e : t.entries) if (e.chance >= 0 && e.allowedIn(biome) && rng.nextDouble() < e.chance) add(stacks, e, rng);
        return stacks;
    }

    private static void add(List<int[]> stacks, LootEntry e, Random rng) {
        int count = e.minCount + (e.maxCount > e.minCount ? rng.nextInt(e.maxCount - e.minCount + 1) : 0);
        if (count <= 0) return;
        for (int[] s : stacks) if (s[0] == e.itemId) { s[1] += count; return; }
        stacks.add(new int[]{e.itemId, count});
    }

    /** Block loot table id for a block (e.g. {@code marshintine:blocks/highland_gravel}), or null when none exists. */
    public static String blockTableFor(int blockId) {
        String k = MarshintineBlockData.key(MarshintineWaterlogging.dryOf(blockId & 0xFF));
        if (k == null) return null;
        String id = "marshintine:blocks/" + k;
        return TABLES.containsKey(id) ? id : null;
    }

    static int resolveItem(Object o) {
        if (o instanceof Number n) return MarshintineItemRegistry.get(n.intValue()) != null ? n.intValue() : -1;
        if (o == null) return -1;
        String k = String.valueOf(o);
        if (k.startsWith("marshintine:")) k = k.substring(12);
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.byKey(MarshintineScripting.alias(k));
        return d == null ? -1 : d.id;
    }

    static String ns(String s) { return s.contains(":") ? s : "marshintine:" + s; }
    static double num(Object o, double def) { return o instanceof Number n ? n.doubleValue() : def; }
    static int[] range(Object o, int dMin, int dMax) {
        if (o instanceof Number n) return new int[]{n.intValue(), n.intValue()};
        if (o instanceof List<?> l && l.size() >= 2) { int a = (int) num(l.get(0), dMin), b = (int) num(l.get(1), dMax); return new int[]{Math.min(a, b), Math.max(a, b)}; }
        return new int[]{dMin, dMax};
    }
}
