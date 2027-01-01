package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * Alpha v0.1.168: what happens to your things when you die with the {@code keepInventory} game rule off. Instead of
 * scattering them (hundreds of loose items that vanish), the Highlands keep them in a <b>death cairn</b>: chests set
 * down where you fell, holding everything you carried, your armour and your pack. The chat tells you where. Baubles
 * stay with you, and the Curse of Vanishing still takes its things first.
 *
 * <p>The chests are ordinary chests, so a friend can fetch your things for you, and two of them side by side join into
 * a double chest. If there is no room where you fell (deep in rock, or in the void) the cairn is built on the land
 * above, and failing that at your spawn point.
 */
final class MarshintineDeathCairn {
    private MarshintineDeathCairn() {}

    /** Most chests one cairn uses (27 slots each): enough for the inventory, armour and pack. */
    static final int MAX_CHESTS = 3;

    /** Everything the player carries, as {id, count, tag}. */
    static List<int[]> carried(BetaMenuSystem m) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < m.invIds.length; i++) if (m.invIds[i] != 0 && m.invCounts[i] > 0) out.add(new int[]{m.invIds[i], m.invCounts[i], m.invTags[i]});
        for (int i = 0; i < m.armorIds.length; i++) if (m.armorIds[i] != 0) out.add(new int[]{m.armorIds[i], 1, m.armorTags[i]});
        for (int i = 0; i < m.backpackIds.length; i++) if (m.backpackIds[i] != 0 && m.backpackCounts[i] > 0) out.add(new int[]{m.backpackIds[i], m.backpackCounts[i], m.backpackTags[i]});
        for (int i = 0; i < m.packIds.length; i++) if (m.packIds[i] != 0 && m.packCounts[i] > 0) out.add(new int[]{m.packIds[i], m.packCounts[i], m.packTags[i]});   /* maintenance 2027-01-01: a worn pack's extra slots */
        return out;
    }

    static void clear(BetaMenuSystem m) {
        java.util.Arrays.fill(m.invIds, 0); java.util.Arrays.fill(m.invCounts, 0); java.util.Arrays.fill(m.invTags, 0);
        java.util.Arrays.fill(m.armorIds, 0); java.util.Arrays.fill(m.armorTags, 0);
        java.util.Arrays.fill(m.backpackIds, 0); java.util.Arrays.fill(m.backpackCounts, 0); java.util.Arrays.fill(m.backpackTags, 0);
        java.util.Arrays.fill(m.packIds, 0); java.util.Arrays.fill(m.packCounts, 0); java.util.Arrays.fill(m.packTags, 0);   /* maintenance 2027-01-01 */
    }

    /** May a cairn chest go here? Air, water or lava (the chest takes its place). */
    static boolean free(InfiniteChunkWorld w, int x, int y, int z) {
        if (y <= InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y - 1) return false;
        int id = w.getBlockIfLoaded(x, y, z) & 0xFF;
        return id == 0 || id == (MarshintineGameApp.WATER & 0xFF) || MarshintineLava.isLava(w, x, y, z);
    }

    /** A row of {@code n} free cells along +x at the lowest height from y up, or null. */
    static int[] spot(InfiniteChunkWorld w, int x, int y, int z, int n) {
        for (int dy = 0; dy <= 24; dy++) {
            int yy = y + dy; boolean ok = true;
            for (int i = 0; i < n && ok; i++) ok = free(w, x + i, yy, z);
            if (ok) return new int[]{x, yy, z};
        }
        return null;
    }

    /**
     * Builds the cairn for a death at (x, y, z) and empties the player's inventory into it. Returns where it is
     * ("x y z"), or null when there was nothing to keep.
     */
    static String build(MarshintineGameApp g, double dx, double dy, double dz, double spawnX, double spawnY, double spawnZ) {
        BetaMenuSystem m = g.menu;
        m.returnAllGridItems();
        List<int[]> stacks = carried(m);
        if (stacks.isEmpty()) return null;
        InfiniteChunkWorld w = g.chunkWorld;
        int n = Math.min(MAX_CHESTS, (stacks.size() + 26) / 27);
        int x = (int) Math.floor(dx), z = (int) Math.floor(dz);
        int y = Math.max(InfiniteChunkWorld.MIN_Y + 1, Math.min(InfiniteChunkWorld.MAX_Y - 3, (int) Math.floor(dy)));
        int[] at = spot(w, x, y, z, n);
        if (at == null) { int top = w.findSurfaceY(x, z); at = spot(w, x, top + 1, z, n); }
        if (at == null) { int sx = (int) Math.floor(spawnX), sz = (int) Math.floor(spawnZ); at = spot(w, sx + 2, (int) Math.floor(spawnY), sz, n); }
        if (at == null) return null;   // nowhere at all: keep the things (better than losing them)
        int k = 0;
        for (int c = 0; c < n; c++) {
            int cx = at[0] + c, cy = at[1], cz = at[2];
            int meta = MarshintineChests.place(g.chestCells, cx, cy, cz, g.yaw);
            w.setBlock(cx, cy, cz, MarshintineGameApp.CHEST, meta);
            String key = MarshintineStorage.chestKey(cx, cy, cz);
            int[] ids = new int[27], counts = new int[27], tags = new int[27];
            for (int s = 0; s < 27 && k < stacks.size(); s++, k++) { int[] st = stacks.get(k); ids[s] = st[0]; counts[s] = st[1]; tags[s] = st[2]; }
            m.chestIds.put(key, ids); m.chestCounts.put(key, counts); m.chestTags.put(key, tags);
            if (m.containerChanged != null) m.containerChanged.accept(key);
        }
        // anything past three chests (it can't happen with today's slots) stays with the player rather than being lost
        List<int[]> rest = stacks.subList(Math.min(k, stacks.size()), stacks.size());
        List<int[]> keep = new ArrayList<>(rest);
        clear(m);
        for (int[] st : keep) m.giveOrDrop(st[0], st[1], st[2]);
        return at[0] + " " + at[1] + " " + at[2];
    }
}
