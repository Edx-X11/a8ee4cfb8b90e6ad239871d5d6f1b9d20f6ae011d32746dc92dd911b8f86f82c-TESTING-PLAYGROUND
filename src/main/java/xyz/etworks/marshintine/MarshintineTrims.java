package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.154 AranTrumrr Trims. At a Smithing Table an AranTrumrr Template, a piece of armour or a tool, and a material
 * lay a trim on the piece: one of thirty armour trims or twenty tool trims, all original and drawn from the realms (the
 * thistle, the stag, the saltire, knotwork, the Keepers' runes, the void's veins...), in the colour of its material,
 * one of sixteen metals, gems and shards, or any dye. Trims are looks only. A trim lives in the item's enchantment
 * record as one extra entry, so everything that keeps enchantments keeps it, and saves need nothing new.
 * Templates are found in the places their patterns come from; each carries a line of the Keepers' lore. A template
 * set round with seven Cobalt Ingots on Smooth Stone makes two.
 */
public final class MarshintineTrims {
    private MarshintineTrims() {}

    public static final int SMITHING_TABLE = 745, TEMPLATE = 746;
    public static final int FIRST_ITEM = SMITHING_TABLE, LAST_ITEM = TEMPLATE;

    /** A trim's entry in the enchantment record: TRIM_KEY + pattern code (1..30 armour, 101..120 tools) = material code. */
    public static final int TRIM_KEY = 10000;
    public static boolean isTrimKey(int k) { return k > TRIM_KEY && k < TRIM_KEY + 1000; }

    // ---- patterns ----------------------------------------------------------------------------------------------------
    /** An armour trim: the banner motif it carries on fronts (or a pattern key), the line it runs on sides, edged or not, and its lore line. */
    public record ArmourTrim(String key, String name, String front, String side, boolean edge, String lore) {}
    public static final ArmourTrim[] ARMOUR = {
            new ArmourTrim("thistle", "THISTLE", "thistle", "stripe_diag_thin", true, "THE GUARDING FLOWER PRICKS THE HAND THAT GRASPS IT"),
            new ArmourTrim("stag", "STAG", "stag", "bend_2", true, "HE WHO RUNS THE GLEN AT DAWN KNOWS ITS EVERY STONE"),
            new ArmourTrim("saltire", "SALTIRE", "saltire_2", "saltire_2", true, "A WHITE CROSS ON A BLUE SKY, ONCE SEEN, NEVER FORGOTTEN"),
            new ArmourTrim("rune", "RUNE", "rune_ward", "pale_2_8", false, "URE MOAE VAL - WHAT IS WRITTEN IS WARDED"),
            new ArmourTrim("knotwork", "KNOTWORK", "knot", "lattice", true, "NO END, NO BEGINNING: THE THREAD RETURNS TO ITSELF"),
            new ArmourTrim("void_vein", "VOID VEIN", "spiral", "bendy_4", false, "THE VOID HAS VEINS, AND SOMETHING MOVES IN THEM"),
            new ArmourTrim("tidemark", "TIDEMARK", "anchor", "wave_20", true, "THE SEA REMEMBERS THE HIGHEST WATER"),
            new ArmourTrim("heather", "HEATHER", "heather", "chief_wavy", false, "PURPLE ON THE MOOR, AND BEES IN THE PURPLE"),
            new ArmourTrim("ridge", "HIGHLAND RIDGE", "mountain", "zigzag_chief", true, "EVERY BEN WAS A GIANT ONCE, AND SLEEPS"),
            new ArmourTrim("keeper", "KEEPER'S EYE", "keeper_eye", "ring_5_1", false, "THE KEEPERS WATCH FROM BEHIND THE STONE"),
            new ArmourTrim("clarsach", "CLARSACH", "clarsach", "paly_5", false, "THE HARP SINGS THE NAMES THE WIND FORGETS"),
            new ArmourTrim("birlinn", "BIRLINN", "birlinn", "waves_all", true, "OARS DIP, AND THE ISLES COME UP OUT OF THE MIST"),
            new ArmourTrim("wolf", "WOLF FANG", "wolf", "zigzag_pale", false, "THE PACK HUNTS AS ONE OR STARVES ALONE"),
            new ArmourTrim("salmon", "SALMON LEAP", "salmon", "bend_sinister_2", true, "UP THE FALLS, AGAINST ALL WATER, HOME"),
            new ArmourTrim("citadel", "SKY CITADEL", "tower", "embattled", true, "ABOVE THE CLOUDS THE OLD HALLS STILL STAND"),
            new ArmourTrim("undercity", "UNDERCITY GEAR", "star_compass", "bricks", false, "BELOW THE CITY, THE CITY BELOW THAT"),
            new ArmourTrim("nexus", "NEXUS STAR", "hexagram", "stars_ring", false, "ALL ROADS MEET WHERE THE STARS ARE NAILED"),
            new ArmourTrim("root", "HOLLOW ROOT", "oak", "stripe_diag_thin", false, "THE ROOTS DRINK FROM THE HOLLOW'S HEART"),
            new ArmourTrim("ember", "EMBER CRACK", "triskele", "bend_4", false, "THE FORGE BREATHES THROUGH CRACKS IN THE RED STONE"),
            new ArmourTrim("frost", "FROST FERN", "leaf", "diamonds", true, "THE WINTER DRAWS FERNS ON THE STILL WATER"),
            new ArmourTrim("storm", "STORM BOLT", "star_11_3", "bend_sinister_2", true, "THE STORM SPEAKS ONCE, AND THE HILL LISTENS"),
            new ArmourTrim("crown", "CROWN", "crown", "border_1", true, "NO KING RULES THE HIGHLANDS LONG"),
            new ArmourTrim("claymore", "CLAYMORE", "sword", "pale_2_8", true, "TWO HANDS, ONE BLADE, NO RETREAT"),
            new ArmourTrim("ring_cross", "CELTIC CROSS", "ring_cross", "cross_6", false, "THE RING HOLDS THE CROSS, THE CROSS HOLDS THE RING"),
            new ArmourTrim("triskele", "TRISKELE", "triskele", "gyronny_8", false, "LAND, SEA AND SKY TURN ABOUT ONE POINT"),
            new ArmourTrim("tartan", "TARTAN WEAVE", "lozenge_outline_5", "tartan_0", false, "EVERY CLAN KNOWS ITS OWN SETT IN THE DARK"),
            new ArmourTrim("mist", "MOOR MIST", "ring_5_1", "gradient_0_1", false, "THE MIST LIFTS, AND THE WAY IS NOT WHERE IT WAS"),
            new ArmourTrim("dwarven", "DWARVEN HAMMER", "tower", "checky_2", true, "STRIKE TRUE, AND THE STONE WILL SING BACK"),
            new ArmourTrim("eon", "EON SPIRAL", "spiral", "ring_8_1", false, "THE TEMPLES COUNT TIME IN TURNS, NOT YEARS"),
            new ArmourTrim("lopan", "LOPAN WAVE", "rune_way", "wave_30", true, "THE ISLES DRIFT, AND THE MAPS MUST FOLLOW"),
    };
    /** A tool trim: key, name, lore. Its shape is in toolMask. */
    public record ToolTrim(String key, String name, String lore) {}
    public static final ToolTrim[] TOOLS = {
            new ToolTrim("bound_grip", "BOUND GRIP", "WRAP THE HAFT, AND THE HAND FORGETS ITS BLISTERS"),
            new ToolTrim("runed_edge", "RUNED EDGE", "A RUNE ON THE EDGE NEVER DULLS"),
            new ToolTrim("knotted_haft", "KNOTTED HAFT", "EACH KNOT A YEAR OF THE TREE IT CAME FROM"),
            new ToolTrim("thistle_pommel", "THISTLE POMMEL", "A THISTLE AT THE END TO KEEP THE GRIP"),
            new ToolTrim("inlay", "SILVER INLAY", "A LINE OF BRIGHT METAL DOWN THE SPINE"),
            new ToolTrim("wave_etch", "WAVE ETCH", "THE SEA ETCHED IN THE STEEL"),
            new ToolTrim("star_etch", "STAR ETCH", "STARS FOR THE NIGHT DIGGER"),
            new ToolTrim("vein_etch", "VEIN ETCH", "VEINS LIKE THE VOID'S, THIN AS HAIR"),
            new ToolTrim("spiral_inlay", "SPIRAL INLAY", "ONE TURN FOR EVERY STRIKE"),
            new ToolTrim("stag_horn", "STAG HORN GRIP", "HORN FROM A STAG THAT SHED IT FREELY"),
            new ToolTrim("saltire_guard", "SALTIRE GUARD", "A CROSS WHERE THE HEAD MEETS THE HAFT"),
            new ToolTrim("ember_line", "EMBER LINE", "THE FORGE'S GLOW KEPT IN THE OUTLINE"),
            new ToolTrim("frost_line", "FROST LINE", "RIME ON THE EDGE THAT NEVER MELTS"),
            new ToolTrim("keeper_script", "KEEPER SCRIPT", "WORDS THE KEEPERS LEFT, TOO SMALL TO READ"),
            new ToolTrim("root_wrap", "ROOT WRAP", "A ROOT WOUND ROUND THE HAFT, STILL GROWING"),
            new ToolTrim("eye_gem", "EYE GEM", "IT LOOKS WHERE YOU STRIKE"),
            new ToolTrim("crown_cap", "CROWN CAP", "THE HEAD CAPPED IN BRIGHT METAL"),
            new ToolTrim("tide_band", "TIDE BANDS", "TWO BANDS, HIGH WATER AND LOW"),
            new ToolTrim("wolf_tooth", "WOLF TOOTH", "THE EDGE CUT LIKE A JAW"),
            new ToolTrim("rune_band", "RUNE BAND", "A BAND OF RUNES WHERE THE HAND RESTS"),
    };
    public static boolean isArmourCode(int code) { return code >= 1 && code <= ARMOUR.length; }
    public static boolean isToolCode(int code) { return code >= 101 && code < 101 + TOOLS.length; }
    public static String nameOf(int code) { return isArmourCode(code) ? ARMOUR[code - 1].name() : isToolCode(code) ? TOOLS[code - 101].name() : "?"; }
    public static String loreOf(int code) { return isArmourCode(code) ? ARMOUR[code - 1].lore() : isToolCode(code) ? TOOLS[code - 101].lore() : ""; }

    // ---- materials ---------------------------------------------------------------------------------------------------
    public record Material(int item, String name, int rgb) {}
    public static final Material[] MATERIALS = {
            new Material(85, "COBALT", 0xC8CDD4), new Material(87, "ROSE GOLD", 0xE8A07A), new Material(186, "ROSE CRYSTAL", 0xF08AB8),
            new Material(86, "AMETHYST", 0x9A5AC8), new Material(412, "VOIDSILVER", 0x8E7AD0), new Material(413, "GLOAMITE", 0x4ED0C8),
            new Material(476, "EMBER GARNET", 0xD8302A), new Material(498, "ABYSSITE", 0x3A4A8A), new Material(517, "HEARTSTEEL", 0xB02848),
            new Material(535, "ASTRAL GOLD", 0xF2CC5A), new Material(527, "SUNSHARD", 0xFFE07A), new Material(275, "SEA SHARD", 0x3AC0C8),
            new Material(273, "SKEER SHARD", 0xD8E0E8), new Material(489, "RIFT SHARD", 0x7A3AC0), new Material(536, "QUANTUM SHARD", 0x7AF0E0),
            new Material(624, "LOCH PEARL", 0xF0ECE4),
    };
    static final int DYED = 0x1000000;
    /** The material code an item gives (1..16 for the metals and gems, DYED | rgb for a dye), or 0. */
    public static int materialCode(int item) {
        int i = item & 0xFFFF;
        for (int k = 0; k < MATERIALS.length; k++) if (MATERIALS[k].item() == i) return k + 1;
        int rgb = MarshintineDyes.rgb(i);
        return rgb >= 0 ? DYED | rgb : 0;
    }
    public static int rgbOf(int material) { return (material & DYED) != 0 ? material & 0xFFFFFF : material >= 1 && material <= MATERIALS.length ? MATERIALS[material - 1].rgb() : 0xC8CDD4; }
    public static String materialName(int material) { return (material & DYED) != 0 ? MarshintineLamps.hexLabel(material & 0xFFFFFF) : material >= 1 && material <= MATERIALS.length ? MATERIALS[material - 1].name() : "?"; }

    // ---- what takes a trim ---------------------------------------------------------------------------------------------
    public static boolean isArmour(int id) { return MarshintineCombatGear.slotOf(id & 0xFFFF) >= 0 && (id & 0xFFFF) != MarshintineEloyion.WINGS; }
    public static boolean isTool(int id) {
        int i = id & 0xFFFF;
        if (isArmour(i)) return false;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(i);
        if (d == null || d.key == null) return false;
        String k = d.key;
        return MarshintineToolWear.wears(i) || k.endsWith("pickaxe") || k.endsWith("_axe") || k.endsWith("shovel") || k.endsWith("hoe") || k.endsWith("sword") || k.endsWith("broadsword") || k.endsWith("harpoon") || k.endsWith("cleaver") || k.endsWith("excavator") || k.endsWith("hammer") || k.endsWith("longbow");
    }

    /** The trim on a tag: {pattern code, material code}, or null. */
    public static int[] trimOf(int tag) { return MarshintineEnchants.trimOf(tag); }

    /** What the Smithing Table makes: the new tag for the piece, or -1 (with why in lastWhy). */
    public static String lastWhy = "";
    public static int apply(int item, int tag, int templateTag, int materialItem) {
        lastWhy = "";
        if (item == 0) { lastWhy = "LAY ARMOUR OR A TOOL IN THE MIDDLE"; return -1; }
        if (templateTag == 0 || !(isArmourCode(templateTag) || isToolCode(templateTag))) { lastWhy = "PUT A TEMPLATE ON THE LEFT"; return -1; }
        if (isArmourCode(templateTag) && !isArmour(item)) { lastWhy = "AN ARMOUR TRIM GOES ON ARMOUR"; return -1; }
        if (isToolCode(templateTag) && !isTool(item)) { lastWhy = "A TOOL TRIM GOES ON A TOOL OR WEAPON"; return -1; }
        int mat = materialCode(materialItem);
        if (mat == 0) { lastWhy = "PUT A METAL, A GEM, A SHARD OR A DYE ON THE RIGHT"; return -1; }
        int[] have = trimOf(tag);
        if (have != null && have[0] == templateTag && have[1] == mat) { lastWhy = "IT ALREADY HAS THIS TRIM"; return -1; }
        return MarshintineEnchants.withTrim(tag, templateTag, mat);
    }

    /** A template copied: the template in the middle of seven Cobalt Ingots over Smooth Stone makes two. {id, count, tag} or null. */
    public static int[] copyCraft(int[] grid, int[] tags) {
        if (grid.length != 9) return null;
        int[] want = {85, 85, 85, 85, TEMPLATE, 85, 85, 25, 85};
        for (int i = 0; i < 9; i++) if ((grid[i] & 0xFFFF) != want[i]) return null;
        int t = tags == null ? 0 : tags[4];
        return t == 0 ? null : new int[]{TEMPLATE, 2, t};
    }
    /** The Smithing Table: two Cobalt Ingots over four Timber Planks. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 2 && p[0] == 85 && p[1] == 85 && p[2] == 10 && p[3] == 10 && p[4] == 10 && p[5] == 10) return new int[]{SMITHING_TABLE, 1};
        return null;
    }

    /** Which templates a place gives: its own patterns first. */
    static int[] templatesFor(String table) {
        if (table == null) return null;
        if (table.contains("shrine") || table.contains("grave")) return new int[]{5, 24, 25};
        if (table.contains("sea") || table.contains("sunken")) return new int[]{7, 12, 14, 30};
        if (table.contains("keep") || table.contains("watchtower") || table.contains("dungeon")) return new int[]{22, 23, 13, 101};
        if (table.contains("monolith") || table.contains("dwarven")) return new int[]{4, 10, 28};
        if (table.contains("sky")) return new int[]{15, 21, 29};
        if (table.contains("village")) return new int[]{1, 2, 8, 26};
        if (table.contains("complex") || table.contains("mineshaft")) return new int[]{16, 19, 9};
        return null;
    }
    /** Gives each template in a freshly filled chest its pattern: the place's own three times in four, else any. */
    public static void dressLoot(String table, int[] ids, int[] tags, Random rng) {
        int[] own = templatesFor(table);
        for (int i = 0; i < ids.length && i < tags.length; i++) {
            if ((ids[i] & 0xFFFF) != TEMPLATE || tags[i] != 0) continue;
            if (own != null && rng.nextInt(4) != 0) tags[i] = own[rng.nextInt(own.length)];
            else tags[i] = rng.nextInt(3) == 0 ? 101 + rng.nextInt(TOOLS.length) : 1 + rng.nextInt(ARMOUR.length);
        }
    }
    /** Tooltip notes: a template's pattern and its lore; a trimmed piece's trim. */
    public static String note(int id, int tag) {
        if ((id & 0xFFFF) == TEMPLATE) return tag == 0 ? " - BLANK" : " - " + nameOf(tag) + (isToolCode(tag) ? " (TOOL)" : " (ARMOUR)") + " - \"" + loreOf(tag) + "\"";
        int[] t = trimOf(tag);
        return t == null ? "" : " - " + nameOf(t[0]) + " TRIM IN " + materialName(t[1]);
    }

    // ---- shapes -------------------------------------------------------------------------------------------------------
    /** A tool trim's pixels over a 16x16 picture (the head up and to the right, the haft down and to the left). */
    public static boolean toolMask(int code, int x, int y, boolean outline) {
        int along = (x + (15 - y)) / 2, d = x - (15 - y);
        return switch (code - 101) {
            case 0 -> along < 7 && along % 2 == 0;
            case 1 -> outline && along > 9 && (x + y) % 2 == 0;
            case 2 -> along < 9 && (x + y) % 3 == 0;
            case 3 -> along < 3;
            case 4 -> Math.abs(d) <= 0 && along >= 4 && along <= 12;
            case 5 -> along > 8 && Math.floorMod(x + (int) Math.round(2 * Math.sin(y * 0.9)), 4) == 0;
            case 6 -> along > 8 && (x * 7 + y * 3) % 9 == 0;
            case 7 -> Math.abs(d) == 1 && (x + y) % 3 != 0;
            case 8 -> { double r = Math.hypot(x - 11, y - 4); yield r > 1.6 && r < 2.8; }
            case 9 -> along < 8 && x % 2 == 0;
            case 10 -> along >= 7 && along <= 8;
            case 11 -> outline;
            case 12 -> outline && along > 8 && (x + y) % 2 == 0;
            case 13 -> along > 5 && (x * 5 + y * 11) % 7 == 0;
            case 14 -> along < 9 && Math.floorMod(along + d, 3) == 0;
            case 15 -> (x == 11 || x == 12) && (y == 3 || y == 4);
            case 16 -> along > 12;
            case 17 -> along == 5 || along == 10;
            case 18 -> outline && along > 8 && (x + y) % 2 == 0;
            default -> (along == 8 || along == 9) && x % 2 == 0;
        };
    }

    /*
     * v0.1.156 trims redrawn: each armour trim is a small hand-drawn emblem (worn on the breastplate, and over the item's
     * picture) and a line pattern that runs along the armour's own seams: round the helm's brow, the pauldrons' lip,
     * the cuffs, the faulds, the belt, the knee and the boot tops. Every trim pixel is shaded: a bright point where light
     * catches the inlay, the metal itself, and a groove of shadow under it, so the trim reads as metal set into the
     * plate rather than paint on top of it.
     */
    static final java.util.Map<String, String[]> EMBLEMS = new java.util.HashMap<>();
    static final java.util.Map<String, String> LINES = new java.util.HashMap<>();
    static void e(String key, String line, String... rows) { EMBLEMS.put(key, rows); LINES.put(key, line); }
    static {
        e("thistle", "diamond", ".+..+.", "+#++#+", ".####.", "..##..", "..#...", "..#...");
        e("stag", "rungs", "#....#", "#.##.#", ".####.", "..++..", "..##..", "..#...");
        e("saltire", "zigzag", "#....#", ".#..#.", "..+#..", "..##..", ".#..#.", "#....#");
        e("rune", "stitch", ".##...", ".#+#..", ".##...", ".#.#..", ".#..#.", ".#....");
        e("knotwork", "knot", ".####.", "#.+#.#", "##..##", "##..##", "#.##.#", ".####.");
        e("void_vein", "wave", "..#...", ".##.#.", "#.###.", ".+##.#", "..#.#.", "...#..");
        e("tidemark", "wave", "..+#..", "..##..", "######", "..##..", "#.##.#", ".####.");
        e("heather", "dots", ".+.+..", "+#+#+.", ".###..", "..#.+.", "..##+.", "..#...");
        e("ridge", "zigzag", "......", "..+...", ".+##..", ".###+.", "######", "######");
        e("keeper", "studs", "......", "..##..", ".#..#.", "#.++.#", ".#..#.", "..##..");
        e("clarsach", "rays", "####..", "#..#..", "#.+.#.", "#..#.#", "#...##", "######");
        e("birlinn", "scales", "..#...", "..##..", "..#+#.", "..#...", "######", ".####.");
        e("wolf", "zigzag", "#....#", "##..##", "######", "#+##+#", ".####.", "..##..");
        e("salmon", "scales", "......", "..###.", "#####+", ".####.", "#.##..", "......");
        e("citadel", "crenel", "#.##.#", "######", ".####.", ".#+##.", ".####.", "######");
        e("undercity", "rungs", ".#..#.", "######", "##..##", "##..##", "##+###", ".#..#.");
        e("nexus", "studs", "..##..", "######", ".#..#.", ".#+.#.", "######", "..##..");
        e("root", "knot", "..##..", "..+#..", ".####.", "#.##.#", "#.#..#", "..#...");
        e("ember", "zigzag", "..#...", ".##.#.", ".####.", "######", "##++##", ".####.");
        e("frost", "diamond", "#.#.#.", ".###..", "##+##.", ".###..", "#.#.#.", "..#...");
        e("storm", "zigzag", "...##.", "..##..", ".#+##.", "...##.", "..##..", ".##...");
        e("crown", "crenel", "#.##.#", "#.##.#", "######", "#+##+#", "######", "......");
        e("claymore", "inlay", "..+#..", "..##..", "..##..", "######", "..##..", "..##..");
        e("ring_cross", "double", "..##..", ".#++#.", "######", ".#++#.", "..##..", "..##..");
        e("triskele", "knot", ".##...", "#..#..", "#.+.##", "##.+.#", "..#..#", "...##.");
        e("tartan", "checks", "..##..", ".#..#.", "#.+#.#", "#.##.#", ".#..#.", "..##..");
        e("mist", "dots", ".####.", "#....#", "#.+#.#", "#.##.#", "#....#", ".####.");
        e("dwarven", "crenel", "######", "##+###", "..##..", "..##..", "..##..", "..##..");
        e("eon", "wave", "######", "#.....", "#.###.", "#.#+#.", "#...#.", "#####.");
        e("lopan", "wave", "#...#.", ".#.#..", "..+...", ".#.#..", "#...#.", "......");
    }

    /** A line pattern's tone at column x of a three-row band (row r 0..2): 0 none, 2 metal, 3 bright. */
    static int band(String style, int x, int r) {
        int m4 = Math.floorMod(x, 4), m3 = Math.floorMod(x, 3), m6 = Math.floorMod(x, 6);
        boolean on = switch (style) {
            case "inlay" -> r == 1;
            case "double" -> r != 1;
            case "dots" -> r == 1 && (x & 1) == 0;
            case "zigzag" -> r == new int[]{2, 1, 0, 1}[m4];
            case "wave" -> r == new int[]{1, 0, 0, 1, 2, 2}[m6];
            case "rungs" -> r != 1 || m3 == 0;
            case "diamond" -> r == 1 || m4 == 2;
            case "knot" -> r == 0 ? m4 != 3 : r == 2 ? m4 != 1 : (m4 == 1 || m4 == 3);
            case "stitch" -> r == 1 && m3 != 2;
            case "studs" -> r == 1 ? m3 != 2 : m3 == 1;
            case "crenel" -> r == 1 || (r == 0 && ((x >> 1) & 1) == 0);
            case "rays" -> m3 == 0 || r == 2;
            case "scales" -> r == 0 ? (m4 == 1 || m4 == 2) : r == 1 && (m4 == 0 || m4 == 3);
            case "checks" -> r == 1 ? (x & 1) == 1 : (x & 1) == 0;
            default -> r == 1;
        };
        if (!on) return 0;
        return (r == 0 || (r == 1 && x == 0)) ? 3 : 2;
    }

    /** The emblem's tone at (x, y) of a 6x6 cell: 0 none, 2 metal, 3 bright. */
    static int emblem(ArmourTrim t, int x, int y) {
        String[] rows = EMBLEMS.get(t.key());
        if (rows == null || x < 0 || y < 0 || x >= 6 || y >= 6) return 0;
        char ch = rows[y].charAt(x);
        return ch == '+' ? 3 : ch == '#' ? 2 : 0;
    }

    /** The trim metal at a pixel before shading below it (0 none, 2 metal, 3 bright). */
    static int metal(int code, int kind, int f, int x, int y, int fw, int fh) {
        ArmourTrim t = ARMOUR[code - 1];
        boolean side = f >= 2, front = f == 3;
        if (x < 0 || y < 0 || x >= fw || y >= fh) return 0;
        if (kind == 4 && side && y < fh - 5) return 0;   // boots cover only the foot
        if (kind == 6 && side && y < fh - 4) return 0;   // the waist only the hips
        if (kind == 1 && front && x >= 1 && x <= fw - 2 && y >= 3) return 0;   // the helmet's open face
        if (!side) return 0;
        String line = LINES.getOrDefault(t.key(), "inlay");
        if (fw == 16 && fh == 16) return emblem(t, x - 5, y - 5);   // over the item's picture
        switch (kind) {
            case 1 -> {
                if (front && y <= 1 && (x == fw / 2 || x == fw / 2 - 1)) return y == 0 && x == fw / 2 - 1 ? 3 : 2;   // the brow mark
                if (front && t.edge() && y >= 3 && (x == 0 || x == fw - 1) && y < fh - 1) return y == 3 ? 3 : 2;
                if (y >= 1 && y <= 2) return band(line, x, y);   /* two rows round the brow */
            }
            case 2 -> {
                if (front && x >= 1 && y >= 2 && y < 8) { int em = emblem(t, x - 1, y - 2); if (em > 0) return em; }
                if (f == 5 && (x == fw / 2 - 1) && y >= 2 && y <= 8 && t.edge()) return y == 2 ? 3 : 2;
                if (y >= 9 && y <= 10) return band(line, x, y - 8);
            }
            case 3 -> {                                                      /* narrow faces: one row of the pattern */
                if (y == 4) return band(line, x, 1);
                if (y == 10 && t.edge()) return band("inlay", x, 1);
            }
            case 4 -> { if (y == fh - 5) return band(line, x, 1); }
            case 5 -> {
                if (front && y == 5 && (x == 1 || x == 2)) return x == 1 ? 3 : 2;   // a stud on the knee cop
                if (y == 8) return band(line, x, 1);
            }
            case 6 -> { if (y == fh - 2 && !front) return band(line, x, 1); if (front && y == fh - 4 && (x == fw / 2 || x == fw / 2 - 1)) return 3; }
            default -> { }
        }
        return 0;
    }

    /** A trim pixel's tone: 0 none, 1 the groove of shadow under the metal, 2 metal, 3 bright. */
    public static int tone(int code, int kind, int f, int x, int y, int fw, int fh) {
        int m = metal(code, kind, f, x, y, fw, fh);
        if (m > 0) return m;
        if (f >= 2 && y > 0 && !(kind == 2 && f == 3 && y <= 8) && metal(code, kind, f, x, y - 1, fw, fh) > 0 && !(kind == 1 && f == 3 && x >= 1 && x <= fw - 2 && y >= 3)
                && !(kind == 4 && y < fh - 5) && !(kind == 6 && y < fh - 4)) return 1;
        return 0;
    }

    /** An armour trim's pixels on one face of a layer box (kind 1 helmet .. 6 waist; face 0 top .. 5 back). */
    public static boolean armourMask(int code, int kind, int f, int x, int y, int fw, int fh) { return tone(code, kind, f, x, y, fw, fh) >= 2; }

    /** A trim's layer picture: grey levels where the trim lies (tinted by its material when drawn), clear elsewhere. */
    static int[] layer(int code, int layer) {
        int[] img = new int[64 * 32];
        if (layer == 1) { box(img, code, 0, 0, 8, 8, 8, 1); box(img, code, 16, 16, 8, 12, 4, 2); box(img, code, 40, 16, 4, 12, 4, 3); box(img, code, 0, 16, 4, 12, 4, 4); }
        else { box(img, code, 0, 16, 4, 12, 4, 5); box(img, code, 16, 16, 8, 12, 4, 6); }
        return img;
    }
    static void box(int[] img, int code, int u, int v, int w, int h, int d, int kind) {
        int[][] faces = {{u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + d + w + d, v + d, w, h}};
        for (int f = 0; f < 6; f++) {
            int fx = faces[f][0], fy = faces[f][1], fw = faces[f][2], fh = faces[f][3];
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                int t = tone(code, kind, f, x, y, fw, fh);
                if (t == 0) continue;
                int k = t == 3 ? 255 : t == 2 ? 196 : 82;
                img[(fy + y) * 64 + fx + x] = 0xFF000000 | k << 16 | k << 8 | k;
            }
        }
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------
    static final Map<Integer, Integer> LAYER_TEX = new HashMap<>();
    static int layerTex(int code, int layer) {
        int k = code * 4 + layer;
        Integer t = LAYER_TEX.get(k);
        if (t == null) { t = MarshintineLeatherArt.upload(layer(code, layer), 64, 32, 0); LAYER_TEX.put(k, t); }
        return t;
    }
    /** Draws a worn piece's trim over its box (slot as in MarshintineArmourArt.part: 0 helmet, 1 chest, 2 sleeve, 3 boot, 4 leg, 5 waist). */
    public static void drawWorn(int tag, int slot, float light, float x0, float y0, float z0, float x1, float y1, float z1) {
        int[] t = trimOf(tag);
        if (t == null || !isArmourCode(t[0])) return;
        int layer = slot >= 4 ? 2 : 1;
        int[] uv = switch (slot) { case 0 -> new int[]{0, 0, 8, 8, 8}; case 1, 5 -> new int[]{16, 16, 8, 12, 4}; case 2 -> new int[]{40, 16, 4, 12, 4}; default -> new int[]{0, 16, 4, 12, 4}; };
        int c = rgbOf(t[1]); float e = 0.004f;
        glEnable(GL_TEXTURE_2D); glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        glBindTexture(GL_TEXTURE_2D, layerTex(t[0], layer));
        glColor3f((c >> 16 & 255) / 255f * light, (c >> 8 & 255) / 255f * light, (c & 255) / 255f * light);
        glPushMatrix(); glScalef(-1f, 1f, -1f);
        MarshintineLeatherArt.texBox(-x1 - e, y0 - e, -z1 - e, -x0 + e, y1 + e, -z0 + e, uv[0], uv[1], uv[2], uv[3], uv[4], 0f);
        glPopMatrix();
        glDisable(GL_ALPHA_TEST); glDisable(GL_TEXTURE_2D);
    }

    /** The trim over an item's picture (16x16 ARGB, clear where it isn't), from the picture's own shape; null when none. */
    static final Map<Long, int[]> OVERLAY = new HashMap<>();
    public static int[] overlay(int id, int tag) {
        int[] t = trimOf(tag);
        if (t == null) return null;
        long k = ((long) (id & 0xFFFF) << 40) ^ ((long) t[0] << 28) ^ t[1];
        int[] o = OVERLAY.get(k);
        if (o != null) return o;
        int[] s = MarshintineAtlasMap.itemSlot(id & 0xFFFF);
        boolean[] op = ExtrudedItemMesh.opaque16(s[0], s[1]);
        if (op == null) return null;
        o = new int[256]; int c = rgbOf(t[1]);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            if (!op[y * 16 + x]) continue;
            boolean outline = !in(op, x - 1, y) || !in(op, x + 1, y) || !in(op, x, y - 1) || !in(op, x, y + 1);
            boolean on = isToolCode(t[0]) ? toolMask(t[0], x, y, outline) : !outline && armourMask(t[0], 2, 3, x, y, 16, 16);
            if (on) { double k2 = (x + y) % 2 == 0 ? 1.0 : 0.86; o[y * 16 + x] = 0xFF000000 | (int) ((c >> 16 & 255) * k2) << 16 | (int) ((c >> 8 & 255) * k2) << 8 | (int) ((c & 255) * k2); }
        }
        OVERLAY.put(k, o);
        return o;
    }
    static boolean in(boolean[] op, int x, int y) { return x >= 0 && y >= 0 && x < 16 && y < 16 && op[y * 16 + x]; }

    static final Map<Long, Integer> OVERLAY_TEX = new HashMap<>();
    static int overlayTex(int id, int tag) {
        int[] t = trimOf(tag); int[] o = overlay(id, tag);
        if (t == null || o == null) return 0;
        long k = ((long) (id & 0xFFFF) << 40) ^ ((long) t[0] << 28) ^ t[1];
        Integer tex = OVERLAY_TEX.get(k);
        if (tex == null) { tex = MarshintineLeatherArt.upload(o, 16, 16, 0); OVERLAY_TEX.put(k, tex); }
        return tex;
    }
    /** The trim drawn over an item's picture in a slot. */
    public static void slotOverlay(int x, int y, int sz, int id, int tag) {
        int tex = overlayTex(id, tag); if (tex == 0) return;
        glEnable(GL_TEXTURE_2D); glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        glBindTexture(GL_TEXTURE_2D, tex); glColor3f(1f, 1f, 1f);
        glBegin(GL_QUADS); glTexCoord2f(0, 0); glVertex2f(x, y); glTexCoord2f(1, 0); glVertex2f(x + sz, y); glTexCoord2f(1, 1); glVertex2f(x + sz, y + sz); glTexCoord2f(0, 1); glVertex2f(x, y + sz); glEnd();
        glDisable(GL_ALPHA_TEST); glDisable(GL_TEXTURE_2D);
    }
    /** The trim over a held (extruded) tool: flat on both faces, just proud of them, in the same space as ExtrudedItemMesh. */
    public static void heldOverlay(int id, int tag, float light) {
        int tex = overlayTex(id, tag); if (tex == 0) return;
        float z = 0.0625f * 0.5f + 0.002f;
        glEnable(GL_TEXTURE_2D); glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        glBindTexture(GL_TEXTURE_2D, tex); glColor3f(light, light, light);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 1); glVertex3f(-0.5f, -0.5f, z); glTexCoord2f(1, 1); glVertex3f(0.5f, -0.5f, z); glTexCoord2f(1, 0); glVertex3f(0.5f, 0.5f, z); glTexCoord2f(0, 0); glVertex3f(-0.5f, 0.5f, z);
        glTexCoord2f(1, 1); glVertex3f(0.5f, -0.5f, -z); glTexCoord2f(0, 1); glVertex3f(-0.5f, -0.5f, -z); glTexCoord2f(0, 0); glVertex3f(-0.5f, 0.5f, -z); glTexCoord2f(1, 0); glVertex3f(0.5f, 0.5f, -z);
        glEnd();
        glDisable(GL_ALPHA_TEST); glDisable(GL_TEXTURE_2D);
    }

    // ---- item pictures ------------------------------------------------------------------------------------------------
    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == SMITHING_TABLE) {
            int iron = 0xFF3A3C44, ironHi = 0xFF5A5E68, wood = 0xFF6E4E2E, woodHi = 0xFF8A6238;
            for (int y = 3; y <= 6; y++) for (int x = 1; x <= 14; x++) t[y * 16 + x] = y == 3 ? ironHi : iron;
            for (int y = 7; y <= 14; y++) for (int x = 2; x <= 13; x++) t[y * 16 + x] = (x == 2 || x == 13) ? wood : ((x + y) % 4 == 0 ? woodHi : wood);
            for (int x = 4; x <= 11; x++) t[10 * 16 + x] = 0xFF2A1E12;
            t[8 * 16 + 5] = 0xFFC8CDD4; t[8 * 16 + 6] = 0xFFC8CDD4; t[9 * 16 + 6] = 0xFF8A6238;   // a little hammer hung on the front
        } else if (id == TEMPLATE) {
            for (int y = 2; y <= 13; y++) for (int x = 3; x <= 12; x++) {
                boolean edge = x == 3 || x == 12 || y == 2 || y == 13;
                t[y * 16 + x] = edge ? 0xFF4A5058 : ((x + y) % 2 == 0 ? 0xFF6E7480 : 0xFF646A76);
            }
            int[][] knot = {{6, 5}, {7, 5}, {8, 5}, {9, 5}, {5, 6}, {10, 6}, {5, 7}, {7, 7}, {8, 7}, {10, 7}, {5, 8}, {7, 8}, {8, 8}, {10, 8}, {5, 9}, {10, 9}, {6, 10}, {7, 10}, {8, 10}, {9, 10}};
            for (int[] k : knot) t[k[1] * 16 + k[0]] = 0xFFD8B860;
        }
        return t;
    }
}
