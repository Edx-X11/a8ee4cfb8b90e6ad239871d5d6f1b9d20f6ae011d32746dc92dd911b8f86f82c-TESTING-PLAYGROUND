package xyz.etworks.marshintine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * v0.1.107 Sky Relics: the high enchantments of the Eonfolk, found only in loot in the Sky.
 *
 * <p>Seven relic enchantments (Skyrend, Eonward, Cloudstep, Aethermend, Galewing, Skyharvest, Starshot) never come
 * from the altar. Sky chests can also hold classic enchantments past the altar's top level ("beyond the altar"):
 * Sharpness VII, Protection VI, Efficiency VII and so on. Every chest opened in the Sky is dressed here, richer the
 * harder the place is to reach.</p>
 */
public final class MarshintineSkyRelics {
    private MarshintineSkyRelics() { }

    public static final int[] RELICS = {MarshintineEnchants.SKYREND, MarshintineEnchants.EONWARD, MarshintineEnchants.CLOUDSTEP,
            MarshintineEnchants.AETHERMEND, MarshintineEnchants.GALEWING, MarshintineEnchants.SKYHARVEST, MarshintineEnchants.STARSHOT};

    /** How often a Sky chest's gear and books turn to relics, by loot table: the Crown Treasury always does. */
    public static float richness(String table) {
        if (table == null) return 0.18f;
        return switch (table) {
            case "marshintine:tower_crown", "marshintine:crypt_of_eons_heart" -> 1.0f;   /* v0.1.111 the Heart of Eons too */
            case "marshintine:yemora_altar" -> 0.8f;
            case "marshintine:yemora_armoury" -> 0.6f;
            case "marshintine:crypt_of_eons" -> 0.4f;
            case "marshintine:yemora_hall", "marshintine:yemora_archive" -> 0.25f;
            case "marshintine:battle_tower_top" -> 0.7f;
            case "marshintine:temple_of_eon" -> 0.5f;
            case "marshintine:shattered_tower" -> 0.4f;
            case "marshintine:sky_crypt" -> 0.35f;
            case "marshintine:battle_tower" -> 0.25f;
            case "marshintine:sky_outpost" -> 0.22f;
            default -> 0.18f;
        };
    }

    /** The highest level Sky loot gives an enchantment: two past the altar's top for the classic ones that go to III or more. */
    public static int beyond(int ench) {
        return MarshintineEnchants.topLevel(ench);
    }

    /** Whether a level is past what the altar and anvil can make. */
    public static boolean pastAltar(int ench, int level) {
        MarshintineEnchants.Ench e = MarshintineEnchants.get(ench);
        return e != null && level > e.maxLevel();
    }

    static boolean clashes(Map<Integer, Integer> set, int ench) {
        for (int k : set.keySet()) if (k == ench || MarshintineEnchants.conflict(k, ench)) return true;
        return false;
    }

    /** A random relic that fits the item and its set, or -1. Books take any relic. */
    public static int pickRelic(int item, Map<Integer, Integer> set, Random rng) {
        int start = rng.nextInt(RELICS.length);
        for (int i = 0; i < RELICS.length; i++) {
            int r = RELICS[(start + i) % RELICS.length];
            if (MarshintineEnchants.fits(r, item) && !clashes(set, r)) return r;
        }
        return -1;
    }

    /** Raises one classic enchantment on the set past the altar (adding one that fits if the set has none). */
    static boolean raise(int item, Map<Integer, Integer> set, Random rng) {
        java.util.List<Integer> can = new java.util.ArrayList<>();
        for (int k : set.keySet()) if (!MarshintineEnchants.relic(k) && !MarshintineCurses.curse(k) && beyond(k) > MarshintineEnchants.get(k).maxLevel()) can.add(k);
        if (can.isEmpty()) {
            for (MarshintineEnchants.Ench e : MarshintineEnchants.ALL)
                if (!MarshintineEnchants.relic(e.id()) && !MarshintineCurses.curse(e.id()) && beyond(e.id()) > e.maxLevel() && MarshintineEnchants.fits(e.id(), item) && !clashes(set, e.id())) can.add(e.id());
        }
        if (can.isEmpty()) return false;
        int k = can.get(rng.nextInt(can.size()));
        set.put(k, MarshintineEnchants.get(k).maxLevel() + 1 + rng.nextInt(2));
        return true;
    }

    /** A relic book: one relic, and two times in five a classic enchantment past the altar as well. */
    public static Map<Integer, Integer> relicBook(Random rng) {
        Map<Integer, Integer> set = new LinkedHashMap<>();
        int r = RELICS[rng.nextInt(RELICS.length)];
        set.put(r, 1 + rng.nextInt(MarshintineEnchants.get(r).maxLevel()));
        if (rng.nextInt(5) < 2) raise(MarshintineEnchants.BOOK, set, rng);
        return set;
    }

    /**
     * Dresses a freshly rolled Sky chest: books may become relic books, gear may gain a relic and a classic enchantment
     * past the altar. A chest that got nothing may still keep a relic book. Returns how many relics or past-the-altar
     * levels it placed.
     */
    public static int dress(int[] ids, int[] cnts, int[] tags, Random rng, float rich) {
        int placed = 0;
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            if (id == 0) continue;
            if (id == MarshintineEnchants.BOOK) {
                if (rng.nextFloat() < rich) { tags[i] = MarshintineEnchants.withSet(0, relicBook(rng)); placed++; }
                continue;
            }
            if (!MarshintineEnchants.enchantable(id)) continue;
            Map<Integer, Integer> set = new LinkedHashMap<>(MarshintineEnchants.of(tags[i]));
            boolean changed = false;
            if (rng.nextFloat() < rich) {
                int r = pickRelic(id, set, rng);
                if (r >= 0) { set.put(r, 1 + rng.nextInt(MarshintineEnchants.get(r).maxLevel())); changed = true; placed++; }
            }
            if (rng.nextFloat() < rich * 0.6f && raise(id, set, rng)) { changed = true; placed++; }
            if (changed) tags[i] = MarshintineEnchants.withSet(tags[i], set);
        }
        if (placed == 0 && rng.nextFloat() < rich) {
            for (int i = 0; i < ids.length; i++) if (ids[i] == 0) {
                ids[i] = MarshintineEnchants.BOOK; cnts[i] = 1; tags[i] = MarshintineEnchants.withSet(0, relicBook(rng)); placed++; break;
            }
        }
        return placed;
    }

    /** Whether a tag holds a relic or a level past the altar. */
    public static boolean isRelicTag(int tag) {
        for (Map.Entry<Integer, Integer> e : MarshintineEnchants.of(tag).entrySet()) if (e.getKey() != MarshintineEnchants.SKYFORGED && (MarshintineEnchants.relic(e.getKey()) || pastAltar(e.getKey(), e.getValue()))) return true;
        return false;
    }

    /** What a tooltip adds for Sky relic gear. */
    public static String tipSuffix(int tag) { return isRelicTag(tag) ? " (SKY RELIC)" : ""; }

    // ------------------------------------------------------------------ what they do

    /** Skyrend's extra blow: 1.5 a level, doubled in the Sky. */
    public static float rend(int tag, boolean inSky) {
        int l = MarshintineEnchants.level(tag, MarshintineEnchants.SKYREND);
        return l <= 0 ? 0f : 1.5f * l * (inSky ? 2f : 1f);
    }

    /** Cloudstep on the boots: I halves a fall's damage, II takes it all. */
    public static int cloudstep(int dmg, int lvl) { return lvl >= 2 ? 0 : lvl == 1 ? dmg / 2 : dmg; }

    /** Galewing's glide speed: 12% faster a level. */
    public static double galewing(int lvl) { return 1.0 + 0.12 * Math.max(0, lvl); }

    /** Skyharvest: 12% a level for a block to give twice its drops. */
    public static boolean harvest(int lvl, Random rng) { return lvl > 0 && rng.nextFloat() < 0.12f * lvl; }

    /** Starshot: arrows leave 15% faster a level... */
    public static double starshotSpeed(int lvl) { return 1.0 + 0.15 * Math.max(0, lvl); }

    /** ...and strike 2 harder a level. */
    public static float starshotDamage(int lvl) { return 2f * Math.max(0, lvl); }

    /** Aethermend mends one use on each carried item that has it, every few seconds. */
    public static final float MEND_EVERY = 3f;

    /** Mends one use on every Aethermend item in the pack; returns how many were mended. */
    public static int aethermend(BetaMenuSystem m) {
        if (m == null) return 0;
        int n = 0;
        for (int s = 0; s < m.invIds.length && s < m.invTags.length; s++) {
            if (m.invIds[s] == 0 || m.invCounts[s] <= 0) continue;
            int tag = m.invTags[s];
            if (MarshintineEnchants.level(tag, MarshintineEnchants.AETHERMEND) <= 0 || !MarshintineToolWear.wears(m.invIds[s])) continue;
            int worn = MarshintineToolWear.wear(tag);
            if (worn <= 0) continue;
            m.invTags[s] = MarshintineToolWear.withWear(tag, worn - 1);
            n++;
        }
        return n;
    }
}
