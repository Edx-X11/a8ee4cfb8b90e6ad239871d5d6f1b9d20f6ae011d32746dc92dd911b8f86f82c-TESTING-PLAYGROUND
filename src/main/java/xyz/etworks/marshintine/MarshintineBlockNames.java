package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Alpha v0.1.170 The Flattening: every block by name.
 *
 * <p>A block is named the way its item is: {@code marshintine:drystane}, {@code marshintine:timber_planks}. A block
 * state that has an item of its own is named by that item ({@code marshintine:wooden_barrel} is Timber Planks in its
 * barrel state); any other state is the block's name with the state in brackets ({@code marshintine:timber_stairs[129]}).
 * Plain numbers still work everywhere a name does ({@code 25}, {@code 25:1}), so nothing that used ids breaks.</p>
 *
 * <p>v0.1.173 The Great Unstating: a block that lives in another's states ({@link MarshintineUnstated}) also has its own
 * number, its item's ({@code 349} is Basalt), and its bracket is the state within the block:
 * {@code marshintine:carved_pumpkin[1]} is the carved pumpkin's own state 1, wherever it sits in Smooth Stone.</p>
 */
public final class MarshintineBlockNames {
    private MarshintineBlockNames() {}

    public static final String NS = "marshintine:";

    private static volatile Map<Integer, String> byState;

    /** (block << 8 | state) -> the key of the item that places exactly that. */
    private static Map<Integer, String> states() {
        Map<Integer, String> m = byState;
        if (m != null) return m;
        m = new HashMap<>();
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) {
            if (!d.block || d.placeableBlockId <= 0 || d.placeableBlockId > 255) continue;
            int k = (d.placeableBlockId << 8) | (d.placeMeta & 0xFF);
            if (d.placeMeta == 0 && d.id != d.placeableBlockId) continue;   // the block's own item names the plain block
            m.putIfAbsent(k, d.key);
        }
        byState = m;
        return m;
    }

    /** The name of a block and state, e.g. "marshintine:drystane" or "marshintine:timber_planks". Never null. */
    public static String nameOf(int id, int meta) {
        if (id > 255) {
            MarshintineUnstated.Variant u = MarshintineUnstated.get(id);
            if (u != null) return NS + u.key();   /* v0.1.173 */
            MarshintineFlatBlocks.Def f = MarshintineFlatBlocks.get(id);
            return f != null ? NS + f.key() : NS + "unknown_block_" + id;
        }
        id &= 0xFF; meta &= 0xFF;
        if (id == 0) return NS + "air";
        String k = states().get((id << 8) | meta);
        if (k != null) return NS + k;
        MarshintineUnstated.Variant u = MarshintineUnstated.get(MarshintineUnstated.idOf(id, meta));   /* v0.1.173 a variant in one of its own states */
        if (u != null) return NS + u.key() + (meta != u.base() ? "[" + (meta - u.base()) + "]" : "");
        String base = baseKey(id);
        int[] back = parseKey(base, 0);
        if (back == null || back[0] != id) base = "block_" + id;   // two blocks share a key (e.g. an old id and the item that replaced it): name it by number
        return NS + base + (meta != 0 ? "[" + meta + "]" : "");
    }

    private static String baseKey(int id) {
        String k = states().get(id << 8);
        if (k != null) return k;
        if (id < MarshintineBlockData.MAX && MarshintineBlockData.key[id] != null) return MarshintineBlockData.key[id];
        return "block_" + id;
    }

    /**
     * Reads a block name or number: {@code marshintine:drystane}, {@code drystane}, {@code timber_planks[1]},
     * {@code 25}, {@code 25:1}. Returns {id, state}, or null when nothing is called that.
     */
    public static int[] parse(String text) {
        if (text == null) return null;
        String n = text.trim().toLowerCase(Locale.ROOT);
        if (n.isEmpty()) return null;
        int meta = 0;
        int br = n.indexOf('[');
        if (br > 0 && n.endsWith("]")) {
            try { meta = Integer.parseInt(n.substring(br + 1, n.length() - 1).trim()); } catch (NumberFormatException e) { return null; }
            if (meta < 0 || meta > 255) return null;
            n = n.substring(0, br);
        }
        if (n.matches("\\d+(:\\d+)?")) {
            String[] p = n.split(":");
            int id;
            try { id = Integer.parseInt(p[0]); if (p.length > 1) meta = Integer.parseInt(p[1]); } catch (NumberFormatException e) { return null; }
            if (meta < 0 || meta > 255) return null;
            if (id <= 255) return MarshintineBlockData.exists(id) ? new int[]{id, meta} : null;
            if (MarshintineUnstated.isUnstated(id)) return MarshintineUnstated.resolve(id, meta);   /* v0.1.173 349 is Basalt (25:3); 454:1 is a carved pumpkin in its state 1 */
            return MarshintineFlatBlocks.isFlat(id) ? new int[]{id, 0} : null;
        }
        String key = n.startsWith(NS) ? n.substring(NS.length()) : n;
        if (n.indexOf(':') > 0 && !n.startsWith(NS)) { int[] r = parseKey(n, meta); if (r != null) return r; }
        return parseKey(key, meta);
    }

    private static int[] parseKey(String key, int meta) {
        if (key.equals("air")) return new int[]{0, 0};
        if (key.matches("block_\\d+")) { int id = Integer.parseInt(key.substring(6)); return id > 0 && id <= 255 && MarshintineBlockData.exists(id) ? new int[]{id, meta} : null; }
        MarshintineFlatBlocks.Def f = MarshintineFlatBlocks.byKey(key);
        if (f != null) return new int[]{f.id(), 0};
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.byKey(key);
        if (d != null && d.block && d.placeableBlockId > 0) {
            int id = d.placeableBlockId;
            if (id > 255) return MarshintineFlatBlocks.isFlat(id) ? new int[]{id, 0} : null;
            if (MarshintineUnstated.isUnstated(d.id) && MarshintineUnstated.get(d.id).host() == id) return MarshintineUnstated.resolve(d.id, meta);   /* v0.1.173 carved_pumpkin[1] is the pumpkin's own state 1, not the host's */
            return new int[]{id, meta != 0 ? meta : d.placeMeta & 0xFF};
        }
        for (int id = 1; id < MarshintineBlockData.MAX; id++) if (key.equals(MarshintineBlockData.key[id])) return new int[]{id, meta};
        return null;
    }

    /** Tests only: forget the cache (after the registry changes). */
    static void reset() { byState = null; }
}
