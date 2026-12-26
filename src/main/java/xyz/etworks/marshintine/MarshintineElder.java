package xyz.etworks.marshintine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * v0.1.141 "The Nexus VII: The Elder Tomes". Six elder enchantments, written by the gatewrights of the Nexus and found
 * only in Nexus Elder Tomes in the Archive of the Network, beneath the Grand Concourse. They never come from the altar.
 * Each one is several crafts in one: it counts as levels of the enchantments it draws on, on top of any the item already
 * has, so one elder enchantment can carry an item past what the altar ever allows.
 *
 * <ul>
 *   <li><b>Gatewalker</b> (boots, I): the gate-porters' stride: Swiftness +2, Feather Falling +2, Cloudstep +1.</li>
 *   <li><b>Heartflame</b> (sword, I-II): the Globe's flame: Fire Aspect and Heartdrinker, +1 a level each.</li>
 *   <li><b>Keywright</b> (digging tools, I): the gatewrights' touch: Efficiency +2, Fortune +1.</li>
 *   <li><b>Tineri's Aegis</b> (armour, I-II): the Crown's ward: Protection and Eonward, +1 a level each.</li>
 *   <li><b>Voidsealed</b> (anything that wears, I): sealed with a word of the Void: Unbreaking +3, Aethermend.</li>
 *   <li><b>Dockmaster's Eye</b> (bows, I-II): Power +2 a level, Starshot +1 a level.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineElder {
    private MarshintineElder() {}

    public static final int GATEWALKER = 28, HEARTFLAME = 29, KEYWRIGHT = 30, AEGIS = 31, VOIDSEALED = 32, DOCKMASTER = 33;
    public static final int FIRST = GATEWALKER, LAST = DOCKMASTER;
    public static final int[] ALL = {GATEWALKER, HEARTFLAME, KEYWRIGHT, AEGIS, VOIDSEALED, DOCKMASTER};
    public static final String LOOT_ARCHIVE = "marshintine:nexus_archive_chest";

    public static boolean elder(int id) { return id >= FIRST && id <= LAST; }

    /** {elder, counts-as enchantment, levels per elder level}. */
    static final int[][] GRANTS = {
            {GATEWALKER, MarshintineEnchants.SWIFTNESS, 2}, {GATEWALKER, MarshintineEnchants.FEATHER_FALLING, 2}, {GATEWALKER, MarshintineEnchants.CLOUDSTEP, 1},
            {HEARTFLAME, MarshintineEnchants.FIRE_ASPECT, 1}, {HEARTFLAME, MarshintineEnchants.HEARTDRINKER, 1},
            {KEYWRIGHT, MarshintineEnchants.EFFICIENCY, 2}, {KEYWRIGHT, MarshintineEnchants.FORTUNE, 1},
            {AEGIS, MarshintineEnchants.PROTECTION, 1}, {AEGIS, MarshintineEnchants.EONWARD, 1},
            {VOIDSEALED, MarshintineEnchants.UNBREAKING, 3}, {VOIDSEALED, MarshintineEnchants.AETHERMEND, 1},
            {DOCKMASTER, MarshintineEnchants.POWER, 2}, {DOCKMASTER, MarshintineEnchants.STARSHOT, 1}};

    /** The levels of ench an item's elder enchantments add (raw: the levels written on the item, by enchantment). */
    static int bonus(int tag, int ench) {
        if (elder(ench)) return 0;
        int add = 0;
        for (int[] g : GRANTS) if (g[1] == ench) { int l = MarshintineEnchants.raw(tag, g[0]); if (l > 0) add += l * g[2]; }
        return add;
    }

    /** Fortune and Silk Touch never work together: Keywright adds no Fortune to a silk-touch tool. */
    static boolean blocked(int tag, int ench) { return ench == MarshintineEnchants.FORTUNE && MarshintineEnchants.raw(tag, MarshintineEnchants.SILK_TOUCH) > 0; }

    public static boolean isElderTag(int tag) {
        for (int e : MarshintineEnchants.of(tag).keySet()) if (elder(e)) return true;
        return false;
    }

    /** What an elder enchantment counts as, for its tooltip: "COUNTS AS SWIFTNESS +2, ...". */
    public static String countsAs(int elder, int level) {
        StringBuilder b = new StringBuilder();
        for (int[] g : GRANTS) if (g[0] == elder) { if (b.length() > 0) b.append(", "); b.append(MarshintineEnchants.get(g[1]).name()).append(" +").append(level * g[2]); }
        return b.length() == 0 ? "" : "COUNTS AS " + b;
    }

    /** An Elder Tome: one elder enchantment, at a random level. */
    public static Map<Integer, Integer> tome(Random rng) {
        Map<Integer, Integer> set = new LinkedHashMap<>();
        int e = ALL[rng.nextInt(ALL.length)];
        set.put(e, 1 + rng.nextInt(MarshintineEnchants.get(e).maxLevel()));
        return set;
    }

    /** Dresses a freshly rolled Archive chest: one Elder Tome always, a second one time in four. Returns how many. */
    public static int dress(int[] ids, int[] cnts, int[] tags, Random rng) {
        int want = 1 + (rng.nextInt(4) == 0 ? 1 : 0), placed = 0;
        for (int i = 0; i < ids.length && placed < want; i++) {
            int slot = (i * 7 + 3) % ids.length;
            if (ids[slot] != 0) continue;
            ids[slot] = MarshintineEnchants.BOOK; cnts[slot] = 1; tags[slot] = MarshintineEnchants.withSet(0, tome(rng)); placed++;
        }
        return placed;
    }
}
