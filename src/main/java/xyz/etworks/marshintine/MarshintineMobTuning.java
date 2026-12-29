package xyz.etworks.marshintine;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mob values that RBIScript can tune (v0.1.4): {@code game.mob("marshintine:baa", { max_hp: 8, speed: 1.0 })} in
 * scripts/marshintine_mobs.rbis sets the base values, and rules can change them while the game runs with
 * {@code game.mob_set("baa", "speed", 0.6)} (sleepy herds at night, say). Indexed by
 * {@link MarshintinePassiveMobs#BAA}, {@code COO}, {@code WISP} and (v0.1.5) {@code ULTRA_ELDER_COO}.
 */
public final class MarshintineMobTuning {
    private MarshintineMobTuning() {}

    static final String[] NAMES = {"baa", "coo", "wisp", "ultra_elder_coo", "chicken", "duck", "wolf", "red_deer", "puffin", "seal", "jellyfish",
            "paleskeer", "drovi", "dreek", "skeleton_swordsman", "bog_slime", "crag_spider", "draggs", "lost_miner", "pale_miner", "gaunt_miner",
            "cairn_colossus", "loch_leviathan",   // v0.1.9 bosses (kinds 21, 22)
            "storm_sentinel", "sky_wisp",           // v0.1.19 citadel guardians (kinds 23, 24)
            "hollow_warden",                        // v0.1.22 (kind 25)
            "mould_crawler", "spore_drifter",       // v0.1.23 (kinds 26, 27)
            "vesper_wraith",                        // v0.1.38 (kind 28)
            "drowned_regent",                       // v0.1.51 (kind 29)
            "fog_wraith",                           // v0.1.72 (kind 30)
            "riftling",                             // v0.1.79 (kind 31)
            "rift_warden",                          // v0.1.81 (kind 32)
            "gloomray",                             // v0.1.83 (kind 33)
            "lantern_moth",                         // v0.1.86 (kind 34)
            "rootmother",                           // v0.1.88 (kind 35)
            "cloud_ram", "zephyr_ray", "shardling",   // v0.1.99 the Sky (kinds 36..38)
            "tower_golem",                          /* v0.1.101 (kind 39) */
            "bee",                                  /* v0.1.150 (kind 40) */
            "garron",                               /* v0.1.201 (kind 41) */
            "skeleton_garron", "bog_garron",        /* v0.1.202 (kinds 42, 43) */
            "red_fox", "mountain_hare", "wildcat", "badger", "red_squirrel", "starbell",   /* v0.1.203 (kinds 44..49) */
            "feral_goat"};   /* v0.1.210 (kind 50) */
    static final double[] DEF_HP = {8, 10, 6, 60, 4, 4, 8, 10, 4, 10, 3, 40, 20, 20, 20, 16, 16, 20, 20, 24, 40, 300, 350, 40, 8, 160, 14, 10, 220, 300, 12, 10, 240, 16, 4, 300, 10, 14, 18, 400, 10, 22, 20, 28, 10, 6, 12, 16, 4, 24, 14},
            DEF_SPEED = {1, 1, 1, 0.7, 1, 1, 1.1, 1.2, 1, 1, 1, 1, 0.9, 1, 1.05, 1, 1.1, 1, 1, 1, 0.8, 0.6, 1.3, 0.7, 1.6, 0.9, 1.25, 1.1, 0.85, 0.8, 1.0, 1.2, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 0.8, 1.0, 1.15, 1.3, 1.1, 1.25, 1.45, 1.2, 0.8, 1.35, 0.5, 1.15};
    static final double[] maxHp = DEF_HP.clone(), baseSpeed = DEF_SPEED.clone(), speedMult = new double[NAMES.length];
    static { java.util.Arrays.fill(speedMult, 1); }

    public static int kindOf(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.startsWith("marshintine:")) n = n.substring(12);
        if (n.startsWith("wool_")) n = n.substring(5);
        if (n.startsWith("highland_")) n = n.substring(9);
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(n)) return i;
        return -1;
    }

    public static String name(int kind) { return kind >= 0 && kind < NAMES.length ? NAMES[kind] : "mob"; }
    public static double maxHp(int kind) { return kind >= 0 && kind < NAMES.length ? maxHp[kind] : 8; }
    /** Movement speed factor (base value from the mob entry times the live rule multiplier). */
    public static double speed(int kind) { return kind >= 0 && kind < NAMES.length ? baseSpeed[kind] * speedMult[kind] : 1; }

    static void apply(Map<String, Map<String, Object>> mobs, List<String> problems) {
        for (int i = 0; i < NAMES.length; i++) { maxHp[i] = DEF_HP[i]; baseSpeed[i] = DEF_SPEED[i]; speedMult[i] = 1; }
        for (Map.Entry<String, Map<String, Object>> e : mobs.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue().get("planned"))) continue;
            int k = kindOf(e.getKey());
            if (k < 0) { problems.add("mob " + e.getKey() + " is not in the game (" + String.join(", ", NAMES) + ")"); continue; }
            if (e.getValue().get("max_hp") instanceof Number n) maxHp[k] = Math.max(1, n.doubleValue());
            if (e.getValue().get("speed") instanceof Number n) baseSpeed[k] = Math.max(0, Math.min(4, n.doubleValue()));
        }
    }

    /** Live change from a script rule. Returns false for an unknown mob or key. */
    static boolean set(String mob, String key, double value) {
        int k = kindOf(mob);
        if (k < 0) return false;
        switch (key) {
            case "speed" -> speedMult[k] = Math.max(0, Math.min(4, value));
            case "max_hp" -> maxHp[k] = Math.max(1, value);
            default -> { return false; }
        }
        return true;
    }
}
