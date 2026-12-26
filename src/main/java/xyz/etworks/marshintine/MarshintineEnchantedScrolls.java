package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.145: enchanted scrolls, the cheaper, weaker cousins of enchanted books.
 *
 * <p>An enchanted scroll holds <b>one</b> enchantment, and never above half that enchantment's top level (rounded
 * up): a scroll of Sharpness tops out at III where a book can reach V. Scrolls are bound at the rune altar from a
 * blank scroll, for about half the levels and rose dust a book costs, and turn up in old chests. At the anvil a
 * scroll goes onto a tool, armour or an enchanted book just as a book does, for half the levels, but it can never
 * lift an enchantment past the scroll limit. Two scrolls of the same enchantment and level make one scroll a level
 * higher, up to that limit. Relics and Elder enchantments are never written on scrolls.
 *
 * <p>The tag is an ordinary enchantment set ({@link MarshintineEnchants#withSet}), exactly like an enchanted book's.
 */
public final class MarshintineEnchantedScrolls {
    private MarshintineEnchantedScrolls() {}

    public static final int ENCHANTED_SCROLL = 647;

    public static boolean is(int id) { return (id & 0xFFFF) == ENCHANTED_SCROLL; }

    /** The highest level a scroll can hold of an enchantment: half its top level, rounded up (at least I). */
    public static int cap(int ench) {
        MarshintineEnchants.Ench e = MarshintineEnchants.get(ench);
        return e == null ? 0 : Math.max(1, (e.maxLevel() + 1) / 2);
    }
    /** Whether an enchantment can be written on a scroll (not relics, not Elder enchantments, nothing found-only). */
    public static boolean scrollable(int ench) {
        MarshintineEnchants.Ench e = MarshintineEnchants.get(ench);
        return e != null && e.weight() > 0 && !MarshintineEnchants.relic(ench) && !MarshintineElder.elder(ench);
    }
    /** A book's level, as a scroll would hold it. */
    public static int fromBook(int ench, int level) { return Math.max(1, Math.min(cap(ench), (level + 1) / 2)); }

    /** A random scroll of altar tier 0..2: the first enchantment a book of that tier would roll, at scroll strength. */
    public static Map<Integer, Integer> roll(int tier, Random rng) {
        for (int tries = 0; tries < 8; tries++)
            for (Map.Entry<Integer, Integer> e : MarshintineEnchants.rollBook(tier, rng).entrySet())
                if (scrollable(e.getKey())) return Map.of(e.getKey(), fromBook(e.getKey(), e.getValue()));
        return Map.of();
    }

    /** What binding a scroll at altar tier t costs: levels and rose dust, about half a book's. */
    public static int bindLevels(int t) { return Math.max(1, (MarshintineEnchants.TIERS[t][0] + 1) / 2); }
    public static int bindDust(int t) { return Math.max(1, (MarshintineEnchants.TIERS[t][1] + 1) / 2); }

    /** The anvil with a scroll in the right-hand slot, or null when the right-hand item is not an enchanted scroll. */
    public static MarshintineAnvil.Work work(int lid, int lcount, int ltag, int rid, int rcount, int rtag) {
        lid &= 0xFFFF; rid &= 0xFFFF;
        if (!is(rid)) return null;
        Map<Integer, Integer> add = MarshintineEnchants.of(rtag);
        if (add.isEmpty() || lid == 0 || lcount <= 0 || rcount <= 0) return null;
        if (is(lid)) {   // two scrolls
            Map<Integer, Integer> have = MarshintineEnchants.of(ltag);
            if (have.size() != 1 || !have.equals(add)) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "THE SCROLLS MUST MATCH");
            Map.Entry<Integer, Integer> e = have.entrySet().iterator().next();
            if (e.getValue() >= cap(e.getKey())) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "A SCROLL CAN HOLD NO MORE");
            return new MarshintineAnvil.Work(ENCHANTED_SCROLL, 1, MarshintineEnchants.withSet(0, Map.of(e.getKey(), e.getValue() + 1)), 1 + e.getValue(), 1, 1, "");
        }
        if (lid != MarshintineEnchants.BOOK && !MarshintineEnchants.enchantable(lid)) return null;
        Map<Integer, Integer> base = MarshintineEnchants.of(ltag);
        MarshintineEnchants.Join j = MarshintineEnchants.join(lid, base, add);
        Map<Integer, Integer> res = new LinkedHashMap<>(j.result());
        for (Map.Entry<Integer, Integer> e : add.entrySet()) {   // a scroll lifts nothing past the scroll limit
            if (!res.containsKey(e.getKey())) continue;
            int had = base.getOrDefault(e.getKey(), 0);
            res.put(e.getKey(), Math.max(had, Math.min(res.get(e.getKey()), cap(e.getKey()))));
        }
        if (res.equals(base)) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, j.skipped() > 0 ? "NOTHING ON THAT SCROLL FITS" : "A SCROLL CAN'T RAISE IT FURTHER");
        int cost = Math.max(1, (j.cost() + 1) / 2);
        return new MarshintineAnvil.Work(lid, 1, MarshintineEnchants.withSet(ltag, res), cost, 1, 1, j.skipped() > 0 ? "SOME OF IT WON'T FIT" : "");
    }

    /** The tooltip's closing note. */
    public static String note(int id) { return is(id) ? " - WEAKER THAN A BOOK: AT MOST HALF THE TOP LEVEL. USE IT AT AN ANVIL." : ""; }

    /** The icon: a scroll tied with a violet ribbon and a gold seal, faintly glowing. */
    public static int[] icon16() {
        int[] t = MarshintineWriting.scroll16(true);
        for (int i = 0; i < 256; i++) {
            int a = t[i] >>> 24;
            if (a == 0) continue;
            int x = i % 16, y = i / 16;
            if (Math.abs(x + y - 15) <= 1) t[i] = 0xFF7A3FC4;   // the ribbon, corner to corner
            else if ((t[i] & 0xFF) > 0x90) t[i] = 0xFF000000 | (Math.min(255, ((t[i] >> 16) & 255) + 6) << 16) | (((t[i] >> 8) & 255) << 8) | Math.min(255, (t[i] & 255) + 28);   // a violet sheen
        }
        for (int[] p : new int[][]{{7, 8}, {8, 7}, {8, 8}, {7, 7}}) t[p[1] * 16 + p[0]] = 0xFFE8B83A;   // the gold seal
        return t;
    }
}
