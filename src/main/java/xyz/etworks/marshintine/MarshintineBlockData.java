package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Block behaviour table (v0.1.4), filled from {@code data/marshintine_blocks.rbis} by {@link MarshintineRbisHost}.
 *
 * <p>Every id 0..255 starts from the built-in Java defaults, so the game behaves exactly as before when the data file
 * is missing or broken. A script entry then overrides any of: {@code name, tile/top/bottom, hardness, dropId,
 * dropMin, dropMax, passable, gravity, waterloggable, lightLevel, renderPass, tool}. Lookups are plain array reads, so
 * they are cheap enough for physics, mining and the mesher.</p>
 */
public final class MarshintineBlockData {
    private MarshintineBlockData() {}

    public static final int MAX = 256;
    /** Render passes, in the order used by the data files. */
    public static final String[] PASS_NAMES = {"opaque", "cutout", "cross", "translucent", "water", "air"};
    public static final byte PASS_OPAQUE = 0, PASS_CUTOUT = 1, PASS_CROSS = 2, PASS_TRANSLUCENT = 3, PASS_WATER = 4, PASS_AIR = 5;
    public static final String[] TOOL_NAMES = {"none", "pickaxe", "axe", "shovel", "hoe", "shears"};

    static final boolean[] scripted = new boolean[MAX];
    static final String[] key = new String[MAX], name = new String[MAX];
    static final float[] hardness = new float[MAX];
    static final int[] dropId = new int[MAX], dropMin = new int[MAX], dropMax = new int[MAX];
    static final boolean[] passable = new boolean[MAX], gravity = new boolean[MAX], waterloggable = new boolean[MAX];
    static final byte[] lightLevel = new byte[MAX], renderPass = new byte[MAX], tool = new byte[MAX];
    /** Atlas tiles packed as u * 16 + v; -1 = use the built-in per-face art. */
    static final int[] tileSide = new int[MAX], tileTop = new int[MAX], tileBottom = new int[MAX];
    // Defaults, kept so a reload can restore anything a script stops overriding
    static final float[] dHardness = new float[MAX];
    static final int[] dDrop = new int[MAX], dDropMin = new int[MAX], dDropMax = new int[MAX];
    static final boolean[] dPassable = new boolean[MAX], dGravity = new boolean[MAX], dWaterloggable = new boolean[MAX];
    static final byte[] dLight = new byte[MAX], dPass = new byte[MAX], dTool = new byte[MAX];

    static volatile int generation = 0;

    static { resetToDefaults(); }

    /** True when id is a block in the registry (or air/water). */
    public static boolean exists(int id) {
        if (id > 255) return MarshintineFlatBlocks.isFlat(id) || MarshintineUnstated.isUnstated(id);   /* v0.1.173 an unstated block has its own id */   // v0.1.170: an item id above 255 is no block unless it's a flattened one (it used to pass as id & 255)
        id &= 0xFF;
        if (id == 0 || id == 6) return true;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        return d != null && d.block;
    }

    public static void resetToDefaults() {
        for (int id = 0; id < MAX; id++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            key[id] = id == 0 ? "air" : (d != null ? d.key : null);
            name[id] = id == 0 ? "Air" : (d != null ? titleCase(d.displayName) : null);
            dHardness[id] = defaultHardness(id);
            dDrop[id] = id < 156 ? (id == 6 ? 0 : id) : (d == null ? 0 : d.blockDropId);
            if (d != null && id < 156 && d.blockDropId != id) dDrop[id] = d.blockDropId;
            dDropMin[id] = d == null ? 1 : d.blockDropMin;
            dDropMax[id] = d == null ? 1 : Math.max(d.blockDropMin, d.blockDropMax);
            dPassable[id] = !MarshintineBlockProps.defaultCollision(id);
            dGravity[id] = id == MarshintineBlockProps.SAND || id == MarshintineBlockProps.GRAVEL;
            dWaterloggable[id] = MarshintineWaterlogging.wetOf(id) != 0;
            dLight[id] = (byte) defaultLight(id);
            dPass[id] = MarshintineMeshBuilder.defaultRenderPass(id);
            dTool[id] = (byte) defaultTool(id, d);
            scripted[id] = false;
            hardness[id] = dHardness[id]; dropId[id] = dDrop[id]; dropMin[id] = dDropMin[id]; dropMax[id] = dDropMax[id];
            passable[id] = dPassable[id]; gravity[id] = dGravity[id]; waterloggable[id] = dWaterloggable[id];
            lightLevel[id] = dLight[id]; renderPass[id] = dPass[id]; tool[id] = dTool[id];
            tileSide[id] = tileTop[id] = tileBottom[id] = -1;
        }
        generation++;
    }

    // ------------------------------------------------------------------------------------------------
    // Accessors (hot paths)
    // ------------------------------------------------------------------------------------------------
    public static float hardness(int id) { return hardness[id & 0xFF]; }
    public static int dropId(int id) { return dropId[id & 0xFF]; }
    public static int dropMin(int id) { return dropMin[id & 0xFF]; }
    public static int dropMax(int id) { return dropMax[id & 0xFF]; }
    public static boolean passable(int id) { return passable[id & 0xFF]; }
    public static boolean gravity(int id) { return gravity[id & 0xFF]; }
    public static boolean waterloggable(int id) { return waterloggable[id & 0xFF]; }
    public static int lightLevel(int id) { return lightLevel[id & 0xFF]; }
    public static byte renderPass(int id) { return renderPass[id & 0xFF]; }
    public static byte defaultRenderPassOf(int id) { return dPass[id & 0xFF]; }
    public static int tool(int id) { return tool[id & 0xFF]; }
    public static String key(int id) { return key[id & 0xFF]; }
    public static String name(int id) { return name[id & 0xFF]; }
    public static boolean scripted(int id) { return scripted[id & 0xFF]; }

    /** Script-chosen atlas tile for a face kind (0 top, 1 side, 2 bottom), or null for the built-in art. */
    public static int[] tileOverride(int id, int faceKind) {
        int b = id & 0xFF;
        int t = faceKind == 0 ? tileTop[b] : (faceKind == 2 ? tileBottom[b] : tileSide[b]);
        if (t < 0 && faceKind != 1) t = tileSide[b];
        return t < 0 ? null : new int[]{t >> 4, t & 15};
    }

    /** Number of items a broken block yields (min..max inclusive). */
    public static int rollDropCount(int id, java.util.Random rng) {
        int b = id & 0xFF, lo = dropMin[b], hi = dropMax[b];
        return hi <= lo ? Math.max(0, lo) : lo + rng.nextInt(hi - lo + 1);
    }

    /** Seconds-free mining rate multiplier: 1 / hardness, 0 for unbreakable, a large value for instant blocks. */
    public static float breakRate(int id) {
        float h = hardness[id & 0xFF];
        if (h < 0) return 0f;
        if (h < 0.05f) return 40f;
        return 1f / h;
    }

    /** Mining speed bonus of a tool against a block: 1.6 * sqrt(efficiency) when the tool class fits, else 1. */
    public static float toolMultiplier(int blockId, int toolItem) {
        int need = tool[blockId & 0xFF];
        if (need == 0 || toolItem <= 0) return 1f;
        MarshintineItemRegistry.ItemDef t = MarshintineItemRegistry.get(toolItem);
        if (t == null || !t.isTool()) return 1f;
        String cls = TOOL_NAMES[need].toUpperCase(java.util.Locale.ROOT);
        if (!cls.equals(t.toolClass)) return 1f;
        return (float) (1.6 * Math.sqrt(Math.max(1f, t.miningEfficiency)));
    }

    // ------------------------------------------------------------------------------------------------
    // Script application
    // ------------------------------------------------------------------------------------------------

    /**
     * Applies block entries from the RBIScript registry. Each entry is a map with at least {@code id}; ids outside
     * the registry are reported and skipped. Returns human readable problems (empty when everything applied).
     */
    public static List<String> apply(List<Map<String, Object>> entries) {
        List<String> problems = new ArrayList<>();
        resetToDefaults();
        for (Map<String, Object> e : entries) {
            Object idObj = e.get("id");
            if (!(idObj instanceof Number)) { problems.add("block entry without a numeric id: " + e.get("key")); continue; }
            int id = ((Number) idObj).intValue();
            if (id < 0 || id >= MAX || !exists(id)) { problems.add("block id " + id + " is not in the registry"); continue; }
            String k = str(e.get("key"));
            if (k != null && key[id] != null && !k.equals(key[id])) problems.add("block " + id + ": key '" + k + "' does not match registry key '" + key[id] + "'");
            scripted[id] = true;
            if (e.containsKey("name")) name[id] = str(e.get("name"));
            if (e.containsKey("hardness")) hardness[id] = (float) num(e.get("hardness"), dHardness[id]);
            if (e.containsKey("dropId")) {
                int d = (int) num(e.get("dropId"), dDrop[id]);
                if (d != 0 && MarshintineItemRegistry.get(d) == null) problems.add("block " + id + ": dropId " + d + " is not an item");
                else dropId[id] = d;
            }
            if (e.containsKey("dropMin")) dropMin[id] = (int) num(e.get("dropMin"), dDropMin[id]);
            if (e.containsKey("dropMax")) dropMax[id] = Math.max(dropMin[id], (int) num(e.get("dropMax"), dDropMax[id]));
            if (e.containsKey("passable")) passable[id] = bool(e.get("passable"), dPassable[id]);
            if (e.containsKey("gravity")) gravity[id] = bool(e.get("gravity"), dGravity[id]);
            if (e.containsKey("waterloggable")) {
                boolean w = bool(e.get("waterloggable"), dWaterloggable[id]);
                if (w && MarshintineWaterlogging.wetOf(id) == 0) problems.add("block " + id + ": waterloggable needs a waterlogged variant id (none exists)");
                else waterloggable[id] = w;
            }
            if (e.containsKey("lightLevel")) lightLevel[id] = (byte) Math.max(0, Math.min(15, (int) num(e.get("lightLevel"), dLight[id])));
            if (e.containsKey("renderPass")) {
                int p = indexOf(PASS_NAMES, sym(e.get("renderPass")));
                if (p < 0) problems.add("block " + id + ": unknown renderPass " + e.get("renderPass"));
                else renderPass[id] = (byte) p;
            }
            if (e.containsKey("tool")) {
                int t = indexOf(TOOL_NAMES, sym(e.get("tool")));
                if (t < 0) problems.add("block " + id + ": unknown tool " + e.get("tool")); else tool[id] = (byte) t;
            }
            int[] dSide = MarshintineAtlasMap.builtinTile(id, 1), dTop = MarshintineAtlasMap.builtinTile(id, 0), dBot = MarshintineAtlasMap.builtinTile(id, 2);
            int side = tile(e.get("tile"), problems, id), top = tile(e.get("top"), problems, id), bottom = tile(e.get("bottom"), problems, id);
            // Only differences from the built-in art become overrides, so grass overlays, logs and doors keep their logic
            if (side >= 0 && side != pack(dSide)) tileSide[id] = side;
            if (top >= 0 && top != pack(dTop)) tileTop[id] = top;
            if (bottom >= 0 && bottom != pack(dBot)) tileBottom[id] = bottom;
        }
        generation++;
        return problems;
    }

    static int pack(int[] uv) { return uv == null ? -1 : uv[0] * 16 + uv[1]; }

    private static int tile(Object o, List<String> problems, int id) {
        if (!(o instanceof List<?> l) || l.size() < 2) return -1;
        int u = (int) num(l.get(0), -1), v = (int) num(l.get(1), -1);
        if (u < 0 || u > 15 || v < 0 || v > 15) { problems.add("block " + id + ": tile " + o + " is outside the 16x16 atlas"); return -1; }
        return u * 16 + v;
    }

    static String str(Object o) { return o == null ? null : String.valueOf(o); }
    static String sym(Object o) { String s = String.valueOf(o); return s.startsWith(":") ? s.substring(1) : s; }
    static double num(Object o, double def) { return o instanceof Number n ? n.doubleValue() : def; }
    static boolean bool(Object o, boolean def) { return o instanceof Boolean b ? b : def; }
    static int indexOf(String[] arr, String v) { for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i; return -1; }

    private static String titleCase(String s) {
        StringBuilder sb = new StringBuilder();
        boolean up = true;
        for (char ch : s.toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            sb.append(up ? Character.toUpperCase(ch) : ch);
            up = ch == ' ' || ch == '(' || ch == '-';
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------------------------------------
    // Built-in defaults
    // ------------------------------------------------------------------------------------------------

    static int defaultLight(int id) {
        if (MarshintineNewBlocks.isNew(id)) return id == MarshintineNewBlocks.MARSH_LAMP ? 15 : id == MarshintineNewBlocks.MARSHDUST_TORCH ? 7 : MarshintineNewBlocks.light(id);
        return switch (id) {
            case 13 -> 14;                                   // rose torch
            case 49, 58, 72, 82, 175 -> 15;                  // crystal lamp, stone brick lamp, campfire, lanterns
            case 7, 8, 62 -> 12;                             // rose crystal, kiln, paper lantern
            case 48, 95 -> 7;                                // corundum, glow lichen
            case 39 -> 10;                                   // highland magma (v0.1.18: the lava lakes of the deep glow)
            default -> 0;
        };
    }

    static float defaultHardness(int id) {
        int b = MarshintineWaterlogging.dryOf(id);
        if (MarshintineNewBlocks.isNew(b)) return MarshintineNewBlocks.hardness(b);
        return switch (b) {
            case 0, 6 -> 0f;
            case 170 -> -1f;                                                       // bedrock
            case 9, 13, 23, 34, 35, 37, 48, 54, 95, 99, 100, 101, 158, 159, 160, 161, 165, 166, 167 -> 0f; // plants, props
            case 5, 97, 32, 51 -> 0.25f;                                          // leaves, snow, sky cloud
            case 26, 69, 194 -> 0.35f;                                            // glass, rose glass
            case 94, 63 -> 0.4f;                                                  // moss, thatch
            case 2, 57, 98, 168, 42 -> 0.55f;                                     // soils
            case 1 -> 0.6f;
            case 156 -> 0.5f; case 157 -> 0.6f;                                   // ice
            case 208, 209, 210, 211, 212, 213, 214 -> 0.5f;                       // cake (v0.1.5)
            case 30, 29, 31, 82, 62 -> 0.6f;                                      // wool, beds, lanterns
            case 49, 58, 72 -> 0.8f;
            case 3, 25, 66, 171, 172, 179, 195 -> 1.5f;                           // stone family, bricks
            case 7 -> 1.6f; case 8, 88 -> 1.8f; case 39, 96 -> 1.5f;
            case 83, 84, 169 -> 2.0f;                                             // ores
            case 38, 44 -> 2.5f;
            default -> 1.0f;                                                      // timber and everything else
        };
    }

    static int defaultTool(int id, MarshintineItemRegistry.ItemDef d) {
        int b = MarshintineWaterlogging.dryOf(id);
        if (d != null && d.miningRequirement != null) {
            if (d.miningRequirement.startsWith("PICKAXE")) return 1;
            if (d.miningRequirement.startsWith("AXE")) return 2;
            if (d.miningRequirement.startsWith("SHOVEL")) return 3;
        }
        if (MarshintineNewBlocks.isNew(b)) return MarshintineNewBlocks.tool(b);
        return switch (b) {
            case 8, 38, 39, 44, 66, 83, 84, 88, 96, 156, 157, 169, 171, 172, 179, 195 -> 1;
            case 10, 11, 14, 21, 22, 33, 36, 40, 43, 45, 52, 53, 59, 60, 61, 64, 65, 67, 68, 70, 71, 73, 151 -> 2;
            case 1, 2, 32, 42, 57, 94, 98, 168 -> 3;
            case 5, 97 -> 5;
            default -> 0;
        };
    }
}
