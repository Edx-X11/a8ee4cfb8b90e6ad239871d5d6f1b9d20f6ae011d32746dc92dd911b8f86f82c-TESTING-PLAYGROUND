package xyz.etworks.marshintine;

import java.util.*;

/**
 * Inventory and chest quality of life (Alpha v0.1.13): <b>Sort</b> groups stacks by item id and merges partial stacks
 * (tagged items such as journals and fireworks never merge, and keep their tags); <b>Quick-Stack</b> moves everything
 * in the main inventory (not the hotbar) into nearby containers that already hold that item.
 */
public final class MarshintineStorage {
    private MarshintineStorage() {}

    /** v0.1.13: the container key of the player's own Veil Coffer store (never saved with the world, never shared). */
    public static final String COFFER_KEY = "veil:me";

    /**
     * v0.1.122: the world the player is in, for container keys. The Highlands keep the plain "x,y,z" key they always had;
     * the Veil, the Hollow and the Sky prefix it with "d&lt;world&gt;:", so a chest there no longer shares its contents with
     * a chest at the same coordinates in another world.
     */
    public static volatile int dimension = 0;
    /**
     * v0.1.123: true only while playing a realm last saved before per-world keys. In any later save a plain key is surely a
     * Highland one, so it is never handed to another world (0.1.122 could give a Highland chest's contents to a chest at
     * the same coordinates in the Veil, whose portals arrive at the same X and Z).
     */
    public static volatile boolean legacyKeys = false;

    /** The key of the container at (x, y, z) in the current world. */
    public static String chestKey(int x, int y, int z) { String k = x + "," + y + "," + z; return dimension == 0 ? k : "d" + dimension + ":" + k; }

    /** The world a container key belongs to (0 for a plain key). */
    public static int keyDimension(String key) {
        if (key == null || !key.startsWith("d")) return 0;
        int c = key.indexOf(':');
        try { return c > 1 ? Integer.parseInt(key.substring(1, c)) : 0; } catch (NumberFormatException e) { return 0; }
    }

    /** The "x,y,z" part of a container key. */
    public static String plainKey(String key) { int c = key == null ? -1 : key.indexOf(':'); return c < 0 ? key : key.substring(c + 1); }

    /**
     * v0.1.122: saves from before this version kept chests in every world under the plain key. The first time such a chest
     * is opened outside the Highlands, its contents move to the world's own key (and so stay with the chest that's there).
     */
    public static String adopt(BetaMenuSystem m, String key) {
        if (!legacyKeys || keyDimension(key) == 0 || m.chestIds.containsKey(key)) return key;
        String plain = plainKey(key);
        int[] ids = m.chestIds.remove(plain);
        if (ids != null) {
            m.chestIds.put(key, ids);
            int[] c = m.chestCounts.remove(plain); if (c != null) m.chestCounts.put(key, c);
            int[] t = m.chestTags.remove(plain); if (t != null) m.chestTags.put(key, t);
        }
        return key;
    }

    /** True for container keys that belong to a player, not to the world (the Veil Coffer store). */
    public static boolean personal(String key) { return key != null && key.startsWith("veil:"); }

    /** Copies the Veil Coffer store from the menu into player data. */
    public static void cofferToPlayer(BetaMenuSystem m, MarshintinePlayerData.Player p) {
        int[] ids = m.chestIds.get(COFFER_KEY), cnt = m.chestCounts.get(COFFER_KEY), tags = m.chestTags.get(COFFER_KEY);
        for (int i = 0; i < 27; i++) { p.cofferIds[i] = ids == null ? 0 : ids[i]; p.cofferCounts[i] = cnt == null ? 0 : cnt[i]; p.cofferTags[i] = tags == null ? 0 : tags[i]; }
    }

    /** Puts a player's Veil Coffer store into the menu (where every coffer opens it). */
    public static void cofferFromPlayer(BetaMenuSystem m, MarshintinePlayerData.Player p) {
        m.chestIds.put(COFFER_KEY, p.cofferIds.clone()); m.chestCounts.put(COFFER_KEY, p.cofferCounts.clone()); m.chestTags.put(COFFER_KEY, p.cofferTags.clone());
    }

    /** How many of an item fit in one slot. */
    public static int maxStack(int id) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        return d == null ? 64 : Math.max(1, d.maxStack);
    }

    /** Sorts slots [from, to) of a container in place; tags may be null. */
    public static void sort(int[] ids, int[] counts, int[] tags, int from, int to) {
        List<int[]> stacks = new ArrayList<>();   // {id, count, tag}
        for (int i = from; i < to; i++) if (ids[i] != 0 && counts[i] > 0) stacks.add(new int[]{ids[i], counts[i], tags == null ? 0 : tags[i]});
        // merge untagged stacks of the same item
        Map<Integer, Integer> total = new TreeMap<>();
        List<int[]> tagged = new ArrayList<>();
        for (int[] s : stacks) { if (s[2] != 0 || BetaMenuSystem.tagged(s[0])) tagged.add(s); else total.merge(s[0], s[1], Integer::sum); }
        List<int[]> out = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : total.entrySet()) {
            int left = e.getValue(), max = maxStack(e.getKey());
            while (left > 0) { int n = Math.min(max, left); out.add(new int[]{e.getKey(), n, 0}); left -= n; }
        }
        out.addAll(tagged);
        out.sort(Comparator.comparingInt((int[] s) -> s[0]));
        for (int i = from; i < to; i++) { ids[i] = 0; counts[i] = 0; if (tags != null) tags[i] = 0; }
        int slot = from;
        for (int[] s : out) { if (slot >= to) break; ids[slot] = s[0]; counts[slot] = s[1]; if (tags != null) tags[slot] = s[2]; slot++; }
    }

    /**
     * Moves untagged items from inventory slots [from, to) into the given containers, but only into containers that
     * already hold that item (topping up its stacks first, then empty slots). Returns how many items moved.
     */
    public static int quickStack(int[] invIds, int[] invCounts, int[] invTags, int from, int to, List<int[][]> containers) {
        int moved = 0;
        for (int i = from; i < to; i++) {
            int id = invIds[i];
            if (id == 0 || invCounts[i] <= 0 || (invTags != null && invTags[i] != 0) || BetaMenuSystem.tagged(id)) continue;
            for (int[][] c : containers) {
                int[] cIds = c[0], cCnt = c[1];
                boolean has = false;
                for (int k = 0; k < cIds.length; k++) if (cIds[k] == id && cCnt[k] > 0) { has = true; break; }
                if (!has) continue;
                int max = maxStack(id);
                for (int k = 0; k < cIds.length && invCounts[i] > 0; k++) if (cIds[k] == id && cCnt[k] < max) {
                    int n = Math.min(max - cCnt[k], invCounts[i]); cCnt[k] += n; invCounts[i] -= n; moved += n;
                }
                for (int k = 0; k < cIds.length && invCounts[i] > 0; k++) if (cIds[k] == 0) {
                    int n = Math.min(max, invCounts[i]); cIds[k] = id; cCnt[k] = n; invCounts[i] -= n; moved += n;
                }
                if (invCounts[i] == 0) { invIds[i] = 0; if (invTags != null) invTags[i] = 0; break; }
            }
        }
        return moved;
    }

    /** Keys ("x,y,z") of the containers within {@code radius} blocks of a point whose block is a chest, barrel or crate. */
    public static List<String> nearbyContainers(InfiniteChunkWorld w, Set<String> keys, double px, double py, double pz, double radius) {
        List<String> out = new ArrayList<>();
        for (String k : keys) {
            if (personal(k) || keyDimension(k) != dimension) continue;   /* v0.1.122: only this world's containers */
            String[] p = plainKey(k).split(",");
            if (p.length != 3) continue;
            try {
                int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
                if ((x + 0.5 - px) * (x + 0.5 - px) + (y + 0.5 - py) * (y + 0.5 - py) + (z + 0.5 - pz) * (z + 0.5 - pz) > radius * radius) continue;
                if (w == null || MarshintineDecor.isContainer(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) out.add(k);
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }
}
