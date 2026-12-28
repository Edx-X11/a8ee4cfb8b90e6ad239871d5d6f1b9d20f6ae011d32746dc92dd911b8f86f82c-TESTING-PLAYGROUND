package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * World generation knobs read from {@code data/marshintine_worldgen.rbis} (the {@code generation_settings}
 * block and its {@code ore} entries). Missing values keep the defaults below, so a broken or missing file
 * still produces the standard world.
 */
public final class MarshintineWorldgenSettings {

    /** One ore or underground-blob rule: {@code count} veins of up to {@code size} blocks between minY and maxY. */
    public static final class Ore {
        public final String key; public final int blockId, size, count, minY, maxY;
        public final boolean replacesOnlyStone;
        Ore(String key, int blockId, int size, int count, int minY, int maxY, boolean onlyStone) {
            this.key = key; this.blockId = blockId; this.size = size; this.count = count; this.minY = minY; this.maxY = maxY;
            this.replacesOnlyStone = onlyStone;
        }
    }

    // Terrain shape
    public double continentScale = 1300, hillScale = 140, mountainScale = 520, megaPeakScale = 1600;
    public double hillHeight = 12, mountainHeight = 175, megaPeakHeight = 360;
    public int peakLimit = 2036;   /* v0.1.175: the old top of the world - 8, kept so no realm's terrain changes shape (the world is taller now) */
    public int snowLine = 190, treeLine = 175;

    // Oceans
    public double coastThreshold = -0.12, deepThreshold = -0.30, deepTransition = 0.10;
    public int coastalFloorMin = 49, coastalFloorMax = 59;          // 5..15 blocks deep
    public int deepFloorMin = -85, deepFloorMax = -20;              // 80..150 blocks deep
    public int bedrockFloor = InfiniteChunkWorld.FLOOR_Y;           // v0.1.18: bedrock fills FLOOR_Y .. FLOOR_Y + 3 (deep strata)
    public double islandChance = 0.07, iceBergChance = 0.30, seaTempleChance = 0.10;

    // Underground and features (mirrors a classic "customized" world)
    public boolean useCaves = true, useRavines = true, useMineShafts = true, useDungeons = true, useTemples = true;
    public boolean useWaterLakes = true, useLavaLakes = true, useSkyIslands = true;
    /** v0.1.69: false for a realm made with STRUCTURES: OFF (saved in world.dat, see MarshintineWorldStart). */
    public boolean structures = true;
    public int dungeonChance = 8, waterLakeChance = 4, lavaLakeChance = 80, ravineChance = 50;
    public int caveMinY = -95;

    /**
     * Terrain generation version of the world being generated (v0.1.14). Realms created before v0.1.14 keep 113 so
     * their unexplored land still joins seamlessly onto the chunks already saved; new realms use
     * {@link MarshintineWorld114#GEN_VERSION}: spline terrain, the five new biomes, Dwarven Cities and crystal geodes.
     */
    public int genVersion = MarshintineWorld114.GEN_VERSION;
    /** v0.1.20: the realm's world type ({@link MarshintinePresets}); saved in world.dat. */
    public int preset = MarshintinePresets.DEFAULT;

    public List<Ore> ores = new ArrayList<>();

    public static MarshintineWorldgenSettings defaults() {
        MarshintineWorldgenSettings s = new MarshintineWorldgenSettings();
        s.ores = defaultOres();
        return s;
    }

    private static List<Ore> defaultOres() {
        List<Ore> l = new ArrayList<>();
        l.add(new Ore("marshintine:valley_soil", 2, 33, 10, -60, 160, true));
        l.add(new Ore("marshintine:highland_gravel", 98, 33, 8, -100, 160, true));
        l.add(new Ore("marshintine:smooth_stone", 25, 33, 10, -100, 60, true));
        l.add(new Ore("marshintine:coal_ore", 169, 17, 20, -40, 230, true));
        l.add(new Ore("marshintine:deep_cobalt_ore", 83, 9, 20, -100, 40, true));
        l.add(new Ore("marshintine:deep_amethyst_ore", 84, 9, 2, -100, -20, true));
        l.add(new Ore("marshintine:sulfur_stone", 96, 7, 1, -80, -10, true));
        l.add(new Ore("marshintine:rose_crystal", 7, 8, 8, -100, -55, true));
        l.add(new Ore("marshintine:highland_magma", 39, 8, 1, -100, -60, true));
        return l;
    }

    /**
     * Loads the settings: from the RBIScript host when {@code data/marshintine_worldgen.rbis} registered a
     * {@code game.worldgen(...)} entry (v0.1.4), otherwise from the legacy text format, otherwise the defaults.
     */
    public static MarshintineWorldgenSettings load() {
        MarshintineWorldgenSettings fromScript = fromScript();
        if (fromScript != null) return fromScript;
        return load(Paths.get("data", "marshintine_worldgen.rbis"));
    }

    /** Settings from the host's worldgen and ore registrations, or null when there are none. */
    public static MarshintineWorldgenSettings fromScript() {
        try {
            if (!MarshintineScripting.available()) return null;
            java.util.Map<String, java.util.Map<String, Object>> wg = MarshintineRbisHost.entries("worldgen");
            if (wg.isEmpty()) return null;
            java.util.Map<String, Object> w = wg.values().iterator().next();
            MarshintineWorldgenSettings s = defaults();
            Object gs = w.get("generation_settings");
            StringBuilder text = new StringBuilder();
            if (gs instanceof java.util.Map<?, ?> m) for (java.util.Map.Entry<?, ?> e : m.entrySet()) text.append(e.getKey()).append(": ").append(e.getValue()).append(",\n");
            s.apply(text.toString());
            List<Ore> ores = new ArrayList<>();
            for (java.util.Map.Entry<String, java.util.Map<String, Object>> e : MarshintineRbisHost.entries("ore").entrySet()) {
                java.util.Map<String, Object> o = e.getValue();
                String key = e.getKey();
                int id = MarshintineRbisHost.idOf(o.containsKey("block") ? o.get("block") : key);
                if (id <= 0) { RbiContentLoader.log("WORLDGEN", "Unknown ore block " + key + " (skipped)"); continue; }
                int minY = clampY(num(o.get("min_y"), InfiniteChunkWorld.MIN_Y)), maxY = clampY(num(o.get("max_y"), 64));
                ores.add(new Ore(key, id, Math.max(1, num(o.get("size"), 8)), Math.max(0, num(o.get("count"), 1)),
                        Math.min(minY, maxY), Math.max(minY, maxY), !Boolean.FALSE.equals(o.get("only_in_stone"))));
            }
            if (!ores.isEmpty()) s.ores = ores;
            return s;
        } catch (LinkageError e) {
            return null;
        }
    }

    private static int num(Object o, int def) { return o instanceof Number n ? (int) Math.round(n.doubleValue()) : def; }

    public static MarshintineWorldgenSettings load(Path file) {
        MarshintineWorldgenSettings s = defaults();
        try {
            if (!Files.isRegularFile(file)) return s;
            String src = Files.readString(file, StandardCharsets.UTF_8).replaceAll("(?m)//.*$", "");
            String block = section(src, "generation_settings");
            if (block != null) s.apply(block);
            List<Ore> ores = new ArrayList<>();
            // both the RBIScript form game.ore("id", { ... }) (v0.1.4) and the older ore "id" { ... } blocks
            Matcher m = Pattern.compile("(?:game\\.ore\\(\\s*|\\bore\\s+)\"([^\"]+)\"\\s*,?\\s*\\{([^}]*)\\}").matcher(src);
            while (m.find()) {
                String body = m.group(2);
                String key = m.group(1);
                int id = intVal(body, "block_id", -1);
                if (id < 0) {
                    String bk = key.startsWith("marshintine:") ? key.substring(12) : key;
                    MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.byKey(bk);
                    if (d == null || !d.block) { RbiContentLoader.log("WORLDGEN", "Unknown ore block " + key + " (skipped)"); continue; }
                    id = d.placeableBlockId;
                }
                if (id > 255) { RbiContentLoader.log("WORLDGEN", "Ore block " + key + " is a flattened block; ores must be legacy blocks for now (skipped)"); continue; }   // v0.1.170
                int minY = clampY(intVal(body, "min_y", InfiniteChunkWorld.MIN_Y));
                int maxY = clampY(intVal(body, "max_y", 64));
                ores.add(new Ore(key, id, Math.max(1, intVal(body, "size", 8)), Math.max(0, intVal(body, "count", 1)),
                        Math.min(minY, maxY), Math.max(minY, maxY), !"false".equals(strVal(body, "only_in_stone"))));
            }
            if (!ores.isEmpty()) s.ores = ores;
        } catch (Exception e) {
            RbiContentLoader.log("WARN", "worldgen settings unreadable, using defaults: " + e.getMessage());
            return defaults();
        }
        return s;
    }

    public List<Ore> oresView() { return Collections.unmodifiableList(ores); }

    private void apply(String b) {
        continentScale = dbl(b, "continent_scale", continentScale);
        hillScale = dbl(b, "hill_scale", hillScale);
        mountainScale = dbl(b, "mountain_scale", mountainScale);
        megaPeakScale = dbl(b, "mega_peak_scale", megaPeakScale);
        hillHeight = dbl(b, "hill_height", hillHeight);
        mountainHeight = dbl(b, "mountain_height", mountainHeight);
        megaPeakHeight = dbl(b, "mega_peak_height", megaPeakHeight);
        peakLimit = Math.min(InfiniteChunkWorld.MAX_Y - 8, intVal(b, "peak_limit", peakLimit));
        snowLine = intVal(b, "snow_line", snowLine);
        treeLine = intVal(b, "tree_line", treeLine);
        coastThreshold = dbl(b, "coast_threshold", coastThreshold);
        deepThreshold = dbl(b, "deep_ocean_threshold", deepThreshold);
        deepTransition = Math.max(0.02, dbl(b, "deep_ocean_transition", deepTransition));
        coastalFloorMin = clampY(intVal(b, "coastal_floor_min", coastalFloorMin));
        coastalFloorMax = clampY(intVal(b, "coastal_floor_max", coastalFloorMax));
        deepFloorMin = Math.max(InfiniteChunkWorld.MIN_Y + 10, intVal(b, "deep_floor_min", deepFloorMin));
        deepFloorMax = clampY(intVal(b, "deep_floor_max", deepFloorMax));
        islandChance = dbl(b, "island_chance", islandChance);
        iceBergChance = dbl(b, "iceberg_chance", iceBergChance);
        seaTempleChance = dbl(b, "sea_temple_chance", seaTempleChance);
        useCaves = bool(b, "use_caves", useCaves);
        useRavines = bool(b, "use_ravines", useRavines);
        useMineShafts = bool(b, "use_mineshafts", useMineShafts);
        useDungeons = bool(b, "use_dungeons", useDungeons);
        useTemples = bool(b, "use_temples", useTemples);
        useWaterLakes = bool(b, "use_water_lakes", useWaterLakes);
        useLavaLakes = bool(b, "use_lava_lakes", useLavaLakes);
        useSkyIslands = bool(b, "use_sky_islands", useSkyIslands);
        dungeonChance = Math.max(0, intVal(b, "dungeon_chance", dungeonChance));
        waterLakeChance = Math.max(1, intVal(b, "water_lake_chance", waterLakeChance));
        lavaLakeChance = Math.max(1, intVal(b, "lava_lake_chance", lavaLakeChance));
        ravineChance = Math.max(1, intVal(b, "ravine_chance", ravineChance));
        caveMinY = clampY(intVal(b, "cave_min_y", caveMinY));
    }

    private static int clampY(int y) { return Math.max(InfiniteChunkWorld.MIN_Y, Math.min(InfiniteChunkWorld.MAX_Y - 1, y)); }

    /** Text between the braces of {@code name ... { ... }}, honouring nested braces. */
    private static String section(String src, String name) {
        int at = src.indexOf(name);
        if (at < 0) return null;
        int open = src.indexOf('{', at);
        if (open < 0) return null;
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            char ch = src.charAt(i);
            if (ch == '{') depth++;
            else if (ch == '}' && --depth == 0) return src.substring(open + 1, i);
        }
        return null;
    }

    private static String strVal(String b, String key) {
        Matcher m = Pattern.compile("\\b" + key + "\\s*:\\s*\"?([A-Za-z0-9_.:\\-]+)\"?").matcher(b);
        return m.find() ? m.group(1) : null;
    }
    private static double dbl(String b, String key, double def) {
        String v = strVal(b, key);
        try { return v == null ? def : Double.parseDouble(v); } catch (NumberFormatException e) { return def; }
    }
    private static int intVal(String b, String key, int def) { return (int) Math.round(dbl(b, key, def)); }
    private static boolean bool(String b, String key, boolean def) {
        String v = strVal(b, key);
        return v == null ? def : "true".equalsIgnoreCase(v);
    }
}
