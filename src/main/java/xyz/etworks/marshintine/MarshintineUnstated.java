package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.173 The Great Unstating: every block that used to be "a state of another block" gets an id of its own.
 *
 * <p>Before the Flattening there was no room for new block ids, so 171 blocks were packed into the state byte
 * of a handful of host blocks: Basalt was Smooth Stone in state 3, the Wooden Barrel was Timber Planks in state 1,
 * every coloured torch was a Rose Torch with its colour in the top four bits. That worked, but those blocks had no
 * number of their own: commands, data packs and scripts had to say {@code 25:3}, and the host blocks were filling up
 * (Smooth Stone had used 161 of its 256 states).</p>
 *
 * <p>Now each of them has an id, and it is simply the id of its item: Basalt is block 349, the Wooden Barrel is
 * block 345, the Gold Torch is block 756. The id is the block's identity everywhere a block is named or numbered:
 * {@code /setblock}, {@code /blockat}, {@code /fill ... replace}, the realm's {@code blocks.palette}, RBIScript and
 * structures. In the world the block is still stored as its host and a state, so every behaviour written for it
 * keeps working unchanged, and saves need no conversion. The region files of v0.1.174 store these ids natively.</p>
 *
 * <p>A variant owns the states from its first state up to the next variant's (Carved Pumpkin is states 55..58 of
 * Smooth Stone: the way it faces). The states below the first variant belong to the host block itself. No new block
 * is ever packed into a state again: new blocks are flattened ({@link MarshintineFlatBlocks}).</p>
 */
public final class MarshintineUnstated {
    private MarshintineUnstated() {}

    /** One unstated block: its own id (its item's), its name, and where it lives in the host's states. */
    public record Variant(int id, String key, int host, int base, int span) {
        /** The state it is placed with by default. */
        public int defaultMeta() { return base; }
        /** True when this host state belongs to this variant. */
        public boolean owns(int meta) { return meta >= base && meta < base + span; }
    }

    private static final class Tables {
        final Map<Integer, Variant> byId = new LinkedHashMap<>();
        final int[][] byHost = new int[256][];   // host -> state -> id (0 = the host block itself)
    }

    private static volatile Tables tables;

    private static Tables t() {
        Tables tb = tables;
        if (tb != null) return tb;
        tb = build();
        tables = tb;
        return tb;
    }

    private static Tables build() {
        Tables tb = new Tables();
        Map<Integer, TreeMap<Integer, MarshintineItemRegistry.ItemDef>> hosts = new TreeMap<>();
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) {
            if (!d.block || d.id <= 255 || d.placeableBlockId <= 0 || d.placeableBlockId > 255) continue;
            int meta = d.placeMeta & 0xFF;
            if (meta == 0) continue;                                  // places the host itself (beds keep their colour in the bed, the old trapdoor item is an alias)
            if (MarshintineFlatBlocks.isFlat(d.id)) continue;
            hosts.computeIfAbsent(d.placeableBlockId, k -> new TreeMap<>()).putIfAbsent(meta, d);   // first item wins, as names do
        }
        for (Map.Entry<Integer, TreeMap<Integer, MarshintineItemRegistry.ItemDef>> h : hosts.entrySet()) {
            int host = h.getKey();
            int[] row = new int[256];
            List<Integer> bases = new ArrayList<>(h.getValue().keySet());
            for (int i = 0; i < bases.size(); i++) {
                int base = bases.get(i), end = i + 1 < bases.size() ? bases.get(i + 1) : 256;
                MarshintineItemRegistry.ItemDef d = h.getValue().get(base);
                Variant v = new Variant(d.id, d.key, host, base, end - base);
                tb.byId.put(d.id, v);
                for (int m = base; m < end; m++) row[m] = d.id;
            }
            tb.byHost[host] = row;
        }
        return tb;
    }

    /** True when id is an unstated block. */
    public static boolean isUnstated(int id) { return id > 255 && t().byId.containsKey(id); }

    public static Variant get(int id) { return id > 255 ? t().byId.get(id) : null; }

    /** Every unstated block, by host and then state. */
    public static Collection<Variant> all() { return Collections.unmodifiableCollection(t().byId.values()); }

    /** The unstated id a host block and state stand for, or 0 when it is just the host. */
    public static int idOf(int host, int meta) {
        if (host <= 0 || host > 255) return 0;
        int[] row = t().byHost[host];
        return row == null ? 0 : row[meta & 0xFF];
    }

    /** The block's identity: a flattened or unstated id, or the legacy id itself. */
    public static int identity(int id, int meta) {
        if (id > 255) return id;
        int u = idOf(id, meta);
        return u != 0 ? u : id;
    }

    /** The host block of an unstated id (the id itself for anything else). */
    public static int host(int id) { Variant v = get(id); return v != null ? v.host : id; }

    /**
     * The host and state to store for an unstated id. {@code state} is the state within the block (0 for its default;
     * a carved pumpkin's 0..3 is the way it faces). A larger number that is a host state the block owns is taken as
     * that host state; anything else gives the default.
     */
    public static int[] resolve(int id, int state) {
        Variant v = get(id);
        if (v == null) return new int[]{id, state};
        state &= 0xFF;
        int meta = state < v.span ? v.base + state : v.owns(state) ? state : v.base;
        return new int[]{v.host, meta};
    }

    /** Tests only: forget the tables (after the item registry changes). */
    static void reset() { tables = null; }
}
