package xyz.etworks.marshintine;

import java.util.*;

/**
 * Structure spawn rules from {@code data/marshintine_structures.rbis} (v0.1.4).
 *
 * <p>Each {@code game.structure("marshintine:...", {...})} entry may set {@code enabled}, {@code rarity} (one attempt
 * in N chunks), {@code chance}, {@code zone}, {@code biomes}, {@code loot_table}, {@code palette} and feature specific
 * knobs (for example {@code cell_chunks} for sky islands). World generation reads an immutable snapshot, so a
 * {@code /reload} never changes a chunk that is half generated; new chunks use the new rules.</p>
 */
public final class MarshintineStructureRules {
    private MarshintineStructureRules() {}

    private static volatile Map<String, Map<String, Object>> rules = Map.of();

    static void apply(Map<String, Map<String, Object>> entries, List<String> problems) {
        Map<String, Map<String, Object>> m = new HashMap<>();
        for (Map.Entry<String, Map<String, Object>> e : entries.entrySet()) {
            Map<String, Object> r = new HashMap<>(e.getValue());
            Object zone = r.get("zone");
            if (zone != null) {
                String z = sym(zone);
                if (!List.of("surface_meadow", "surface_ridge", "underwater_loch", "underground_cavern", "surface", "sea_floor", "sky").contains(z))
                    problems.add(e.getKey() + ": unknown zone " + zone);
                r.put("zone", z);
            }
            Object lt = r.get("loot_table");
            if (lt != null && !String.valueOf(lt).isEmpty() && !MarshintineLootEngine.has(String.valueOf(lt)))
                problems.add(e.getKey() + ": loot table " + lt + " is not defined");
            m.put(e.getKey(), Collections.unmodifiableMap(r));
        }
        rules = Collections.unmodifiableMap(m);
    }

    public static Map<String, Object> get(String id) { return rules.get(id); }
    public static Set<String> ids() { return rules.keySet(); }

    public static boolean enabled(String id, boolean def) {
        Map<String, Object> r = rules.get(id);
        return r == null || !(r.get("enabled") instanceof Boolean b) ? def : b;
    }
    public static int intVal(String id, String key, int def) {
        Map<String, Object> r = rules.get(id);
        return r != null && r.get(key) instanceof Number n ? n.intValue() : def;
    }
    public static double dbl(String id, String key, double def) {
        Map<String, Object> r = rules.get(id);
        return r != null && r.get(key) instanceof Number n ? n.doubleValue() : def;
    }
    public static String str(String id, String key, String def) {
        Map<String, Object> r = rules.get(id);
        Object v = r == null ? null : r.get(key);
        return v == null ? def : sym(v);
    }
    /** Biome filter ids (lower-case, namespaced), or null for "anywhere". */
    public static Set<String> biomes(String id) {
        Map<String, Object> r = rules.get(id);
        if (r == null || !(r.get("biomes") instanceof List<?> l)) return null;
        Set<String> s = new HashSet<>();
        for (Object o : l) { String b = sym(o); if (b.equals("*")) return null; s.add(b.contains(":") ? b : "marshintine:" + b); }
        return s;
    }

    static String sym(Object o) { String s = String.valueOf(o); return s.startsWith(":") ? s.substring(1) : s; }
}
