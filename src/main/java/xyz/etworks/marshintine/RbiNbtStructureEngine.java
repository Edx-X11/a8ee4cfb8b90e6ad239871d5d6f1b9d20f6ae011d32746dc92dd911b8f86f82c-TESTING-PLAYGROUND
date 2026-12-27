package xyz.etworks.marshintine;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.*;

/**
 * .rbinbt structure blueprints (DataVersion 3954, v0.1.4).
 *
 * <p>Blueprints load from {@code structures/*.rbinbt} (the {@code workingon_struct} drafts folder is skipped). Any of
 * the eight core structures missing there falls back to the copy bundled in the game resources, so worlds always
 * get them. Each file declares its {@code placement_zone}, {@code biomes}, {@code loot_table}, {@code rarity},
 * optional {@code poi_markers}, a palette of registry names and {@code blocks_rle} as {@code [count, paletteIndex,
 * ...]} pairs (palette index 0 is air, 1 the first palette entry). The run lengths must add up to
 * {@code size.x * size.y * size.z}; a short list is padded with air and a long one clamped, and either is reported
 * in the log. {@code data/marshintine_structures.rbis} can override zone, biomes, rarity, loot and enable flags.</p>
 */
public class RbiNbtStructureEngine {

    public static final int DATA_VERSION = 3954;
    /** The eight structures shipped with the game. */
    public static final String[] CORE = {"mossy_cobble_dungeon", "ruined_shrine", "solitary_monolith", "forgotten_grave_mound",
            "sunken_loch_ruin", "valley_village_hut", "abandoned_mineshaft_hub", "crumbling_watchtower_base"};

    public static class RbiNbtBlueprint {
        public String id, source = "";
        public int dataVersion = 0;
        public long seed = 1337L;
        public int sizeX = 1, sizeY = 1, sizeZ = 1;
        public boolean ignoreAir = true;
        public String placementZone = "surface_meadow";
        public String lootTable = "";
        public int rarity = 10;
        public final Set<String> biomes = new LinkedHashSet<>();   // empty = any biome
        public final List<Byte> paletteBlockIds = new ArrayList<>();
        /** v0.1.170: full ids of the palette (a flattened block above 255 keeps its id here; paletteBlockIds holds its carrier). */
        public final List<Integer> paletteFullIds = new ArrayList<>();
        /** v0.1.170: flattened ids per voxel, null when the blueprint has none. */
        public short[] flatVoxels;
        public final List<String> paletteNames = new ArrayList<>();
        public final List<Integer> rleData = new ArrayList<>();
        public final List<Poi> pois = new ArrayList<>();
        public final List<String> problems = new ArrayList<>();
        public int rleTotal;
        byte[] voxels;                                              // decoded, x fastest then z then y
    }

    public record Poi(String type, int dx, int dy, int dz) {}

    public static final List<RbiNbtBlueprint> BLUEPRINTS = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** Points of interest placed by world generation: type -> world positions {x, y, z}. */
    public static final Map<String, List<int[]>> POIS = new ConcurrentHashMap<>();

    public static void loadAllStructures() {
        List<RbiNbtBlueprint> loaded = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Path dir = Paths.get("structures");
        if (Files.isDirectory(dir)) {
            try (var stream = Files.list(dir)) {
                for (Path p : stream.filter(f -> f.toString().toLowerCase(Locale.ROOT).endsWith(".rbinbt")).sorted().toList()) {
                    try {
                        RbiNbtBlueprint bp = parseRbiNbt(Files.readString(p, StandardCharsets.UTF_8));
                        bp.source = "structures/" + p.getFileName();
                        if (bp.sizeX > 0 && bp.sizeY > 0 && bp.sizeZ > 0 && ids.add(bp.id)) loaded.add(bp);
                    } catch (Exception e) { RbiContentLoader.log("STRUCT", "Unreadable " + p.getFileName() + ": " + e.getMessage()); }
                }
            } catch (Exception ignored) { }
        }
        for (String name : CORE) {
            if (ids.contains("marshintine:" + name)) continue;
            try (InputStream in = RbiNbtStructureEngine.class.getResourceAsStream("/structures/" + name + ".rbinbt")) {
                if (in == null) continue;
                RbiNbtBlueprint bp = parseRbiNbt(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                bp.source = "(built-in) " + name + ".rbinbt";
                if (ids.add(bp.id)) loaded.add(bp);
            } catch (Exception ignored) { }
        }
        BLUEPRINTS.clear();
        BLUEPRINTS.addAll(loaded);
        for (RbiNbtBlueprint bp : loaded) for (String p : bp.problems) RbiContentLoader.log("STRUCT", bp.source + ": " + p);
        RbiContentLoader.log("STRUCT", "Loaded " + loaded.size() + " .rbinbt structures");
    }

    public static RbiNbtBlueprint find(String id) {
        for (RbiNbtBlueprint bp : BLUEPRINTS) if (bp.id.equals(id)) return bp;
        return null;
    }

    /** v0.1.170: the full block id at a blueprint cell (a flattened id above 255, else the byte read unsigned). */
    public static int voxelId(RbiNbtBlueprint bp, int dx, int dy, int dz) {
        if (dx < 0 || dy < 0 || dz < 0 || dx >= bp.sizeX || dy >= bp.sizeY || dz >= bp.sizeZ || bp.voxels == null) return 0;
        int i = (dy * bp.sizeZ + dz) * bp.sizeX + dx;
        if (bp.flatVoxels != null && bp.flatVoxels[i] != 0) return bp.flatVoxels[i] & 0xFFFF;
        return bp.voxels[i] & 0xFF;
    }

    /** Block at a blueprint cell (air outside the box). */
    public static byte voxel(RbiNbtBlueprint bp, int dx, int dy, int dz) {
        if (dx < 0 || dy < 0 || dz < 0 || dx >= bp.sizeX || dy >= bp.sizeY || dz >= bp.sizeZ || bp.voxels == null) return 0;
        return bp.voxels[(dy * bp.sizeZ + dz) * bp.sizeX + dx];
    }

    private static final Pattern P_ID = Pattern.compile("rbinbt\\s+\"([^\"]+)\"");
    private static final Pattern P_DV = Pattern.compile("\"DataVersion\"\\s*:\\s*int\\s*=\\s*(\\d+)");
    private static final Pattern P_SEED = Pattern.compile("\"seed\"\\s*:\\s*long\\s*=\\s*(-?\\d+)L?");
    private static final Pattern P_SIZE = Pattern.compile("\"size\"\\s*:\\s*int_array\\s*=\\s*I;\\[([^\\]]+)\\]");
    private static final Pattern P_AIR = Pattern.compile("\"ignore_air\"\\s*:\\s*byte\\s*=\\s*(\\d+)b?");
    private static final Pattern P_ZONE = Pattern.compile("\"placement_zone\"\\s*:\\s*string\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern P_LOOT = Pattern.compile("\"loot_table\"\\s*:\\s*string\\s*=\\s*\"([^\"]*)\"");
    private static final Pattern P_RARITY = Pattern.compile("\"rarity\"\\s*:\\s*int\\s*=\\s*(\\d+)");
    private static final Pattern P_BIOMES = Pattern.compile("\"biomes\"\\s*:\\s*list\\s*=\\s*\\[([^\\]]*)\\]");
    private static final Pattern P_QUOTED = Pattern.compile("\"([^\"]+)\"");
    private static final Pattern P_POI = Pattern.compile("\"type\"\\s*:\\s*string\\s*=\\s*\"([^\"]+)\"\\s*;\\s*\"offset\"\\s*:\\s*int_array\\s*=\\s*I;\\[([^\\]]+)\\]");
    private static final Pattern P_NAME = Pattern.compile("\"Name\"\\s*:\\s*string\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern P_RLE = Pattern.compile("\"blocks_rle\"\\s*:\\s*int_array\\s*=\\s*I;\\[([^\\]]+)\\]");

    public static RbiNbtBlueprint parseRbiNbt(String text) {
        RbiNbtBlueprint bp = new RbiNbtBlueprint();
        Matcher m = P_ID.matcher(text);
        bp.id = m.find() ? m.group(1) : "marshintine:unknown_structure";
        if ((m = P_DV.matcher(text)).find()) bp.dataVersion = Integer.parseInt(m.group(1));
        if (bp.dataVersion < DATA_VERSION) bp.problems.add("DataVersion " + bp.dataVersion + " is older than " + DATA_VERSION + " (loaded anyway)");
        if ((m = P_SEED.matcher(text)).find()) bp.seed = Long.parseLong(m.group(1));
        if ((m = P_SIZE.matcher(text)).find()) {
            String[] parts = m.group(1).split(",");
            if (parts.length >= 3) {
                bp.sizeX = Math.max(1, Math.min(14, Integer.parseInt(parts[0].trim())));
                bp.sizeY = Math.max(1, Math.min(64, Integer.parseInt(parts[1].trim())));
                bp.sizeZ = Math.max(1, Math.min(14, Integer.parseInt(parts[2].trim())));
            }
        }
        if ((m = P_AIR.matcher(text)).find()) bp.ignoreAir = Integer.parseInt(m.group(1)) != 0;
        if ((m = P_ZONE.matcher(text)).find()) bp.placementZone = zone(m.group(1));
        else bp.problems.add("no placement_zone (using surface_meadow)");
        if ((m = P_LOOT.matcher(text)).find()) bp.lootTable = m.group(1);
        if ((m = P_RARITY.matcher(text)).find()) bp.rarity = Math.max(1, Integer.parseInt(m.group(1)));
        if ((m = P_BIOMES.matcher(text)).find()) {
            Matcher q = P_QUOTED.matcher(m.group(1));
            while (q.find()) { String b = q.group(1); if (!b.equals("*") && !b.equals("marshintine:*")) bp.biomes.add(b.contains(":") ? b : "marshintine:" + b); }
        }
        m = P_POI.matcher(text);
        while (m.find()) {
            String[] o = m.group(2).split(",");
            if (o.length >= 3) bp.pois.add(new Poi(m.group(1), Integer.parseInt(o[0].trim()), Integer.parseInt(o[1].trim()), Integer.parseInt(o[2].trim())));
        }

        bp.paletteBlockIds.add((byte) 0); bp.paletteFullIds.add(0);
        bp.paletteNames.add("marshintine:air");
        int pal = text.indexOf("\"palette\"");
        m = P_NAME.matcher(pal >= 0 ? text.substring(pal) : text);
        while (m.find()) {
            String name = m.group(1);
            int id = resolveBlockId(name);
            if (id < 0) { bp.problems.add("unknown palette block " + name + " (placed as Highland Slate)"); id = 3; }
            bp.paletteNames.add(name);
            bp.paletteBlockIds.add((byte) (id > 255 ? (MarshintineUnstated.isUnstated(id) ? MarshintineUnstated.host(id) : MarshintineFlatBlocks.carrier(id)) : id)); bp.paletteFullIds.add(id);   // v0.1.170 flattened blocks keep their id
        }

        if ((m = P_RLE.matcher(text)).find()) {
            for (String tok : m.group(1).split(",")) {
                String t = tok.trim();
                if (!t.isEmpty()) bp.rleData.add(Integer.parseInt(t));
            }
        }
        decode(bp);
        return bp;
    }

    /** Decodes the RLE into voxels, padding short data with air and clamping long data. */
    static void decode(RbiNbtBlueprint bp) {
        int total = bp.sizeX * bp.sizeY * bp.sizeZ;
        byte[] v = new byte[total];
        int cursor = 0, sum = 0;
        if (bp.rleData.size() % 2 != 0) bp.problems.add("blocks_rle has an odd number of values (last one ignored)");
        for (int r = 0; r + 1 < bp.rleData.size(); r += 2) {
            int count = Math.max(0, bp.rleData.get(r));
            int palIdx = bp.rleData.get(r + 1);
            sum += count;
            byte id; int full = 0;
            if (palIdx >= 0 && palIdx < bp.paletteBlockIds.size()) { id = bp.paletteBlockIds.get(palIdx); full = palIdx < bp.paletteFullIds.size() ? bp.paletteFullIds.get(palIdx) : 0; }
            else { id = 0; bp.problems.add("palette index " + palIdx + " out of range (placed as air)"); }
            if (full > 255 && bp.flatVoxels == null) bp.flatVoxels = new short[total];
            for (int k = 0; k < count && cursor < total; k++) { if (full > 255) bp.flatVoxels[cursor] = (short) full; v[cursor++] = id; }
        }
        bp.rleTotal = sum;
        if (sum < total) bp.problems.add("blocks_rle covers " + sum + " of " + total + " voxels (padded with air)");
        else if (sum > total) bp.problems.add("blocks_rle covers " + sum + " voxels but the box has " + total + " (extra clamped)");
        bp.voxels = v;
    }

    static String zone(String z) {
        return switch (z) {
            case "surface" -> "surface_meadow";
            default -> z;
        };
    }

    /** Registry id of a palette name ("marshintine:key", legacy aliases accepted), or -1. */
    public static int resolveBlockId(String name) {
        String clean = name.toLowerCase(Locale.ROOT);
        if (clean.startsWith("marshintine:")) clean = clean.substring(12);
        if (clean.equals("air")) return 0;
        if (clean.equals("water") || clean.equals("loch_water")) return 6;
        String key = MarshintineScripting.alias(clean);
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.byKey(key);
        if (d == null || !d.block) return -1;
        if (MarshintineUnstated.isUnstated(d.id)) return d.id;   /* v0.1.173 "basalt" is Basalt, not the Smooth Stone it is stored in */
        return d.placeableBlockId > 0 ? d.placeableBlockId : d.id;
    }

    /** Legacy helper kept for older callers: unknown names become Highland Slate. */
    public static byte resolveBlockName(String name) {
        int id = resolveBlockId(name);
        return (byte) (id < 0 ? 3 : id > 255 ? (MarshintineUnstated.isUnstated(id) ? MarshintineUnstated.host(id) : MarshintineFlatBlocks.carrier(id)) : id);   /* v0.1.173 never wrap a big id */
    }

    // ------------------------------------------------------------------------------------------------
    // Placement
    // ------------------------------------------------------------------------------------------------

    /** Surface ruins placed on the shared grid (v0.1.5). */
    public static final String[] SURFACE_RUINS = {"marshintine:crumbling_watchtower_base", "marshintine:forgotten_grave_mound",
            "marshintine:solitary_monolith", "marshintine:valley_village_hut"};
    /** Grid cell size in chunks, and how far the candidate chunk may sit from the cell corner (0..SPREAD-1). */
    public static final int RUIN_CELL = 14, RUIN_SPREAD = 4;

    public static boolean isSurfaceRuin(String id) {
        for (String r : SURFACE_RUINS) if (r.equals(id)) return true;
        return false;
    }

    static long mixRuin(long seed, int gx, int gz) {
        long h = seed ^ 0x5255494E53L ^ (gx * 0x9E3779B97F4A7C15L) ^ (gz * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** The candidate chunk {cx, cz} of a grid cell. */
    public static int[] ruinCandidate(long worldSeed, int gx, int gz) {
        long h = mixRuin(worldSeed, gx, gz);
        return new int[]{gx * RUIN_CELL + (int) Math.floorMod(h, (long) RUIN_SPREAD), gz * RUIN_CELL + (int) Math.floorMod(h >>> 8, (long) RUIN_SPREAD)};
    }

    /** Which ruin a grid cell holds (an index into SURFACE_RUINS), or -1 when the cell stays empty. */
    public static int ruinKind(long worldSeed, int gx, int gz) {
        long h = mixRuin(worldSeed, gx, gz);
        double chance = MarshintineStructureRules.dbl("marshintine:surface_ruins", "cell_chance", 0.8);
        if (((h >>> 20) & 0xFFFF) / 65536.0 >= chance) return -1;
        return (int) Math.floorMod(h >>> 40, (long) SURFACE_RUINS.length);
    }

    /** True when chunk (cx, cz) is its cell's candidate and the cell holds this ruin. */
    public static boolean surfaceRuinCandidate(long worldSeed, int cx, int cz, String id) {
        int gx = Math.floorDiv(cx, RUIN_CELL), gz = Math.floorDiv(cz, RUIN_CELL);
        int[] cand = ruinCandidate(worldSeed, gx, gz);
        if (cand[0] != cx || cand[1] != cz) return false;
        int k = ruinKind(worldSeed, gx, gz);
        return k >= 0 && SURFACE_RUINS[k].equals(id);
    }

    public static void tryPlaceRbiNbtStructures(InfiniteChunkWorld.Chunk c, long worldSeed, int worldType) {
        if (BLUEPRINTS.isEmpty() || c == null) return;
        int cx = c.cx, cz = c.cz;
        for (RbiNbtBlueprint bp : BLUEPRINTS) {
            if (!MarshintineStructureRules.enabled(bp.id, true)) continue;
            long h = worldSeed ^ bp.seed ^ (cx * 341873128712L) ^ (cz * 132897987541L);
            h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            h ^= (h >>> 31);
            if (isSurfaceRuin(bp.id)) {
                // v0.1.5: surface ruins share one 14x14-chunk grid, one candidate chunk per cell (>= 10 chunks apart)
                if (!surfaceRuinCandidate(worldSeed, cx, cz, bp.id)) continue;
            } else {
                int rarity = Math.max(1, MarshintineStructureRules.intVal(bp.id, "rarity", bp.rarity));
                if (Math.floorMod(h, (long) rarity) != 0) continue;
            }
            String zone = MarshintineStructureRules.str(bp.id, "zone", bp.placementZone);

            int maxOx = Math.max(1, 15 - bp.sizeX), maxOz = Math.max(1, 15 - bp.sizeZ);
            int ox = 1 + (int) Math.floorMod(h >> 8, (long) maxOx);
            int oz = 1 + (int) Math.floorMod(h >> 16, (long) maxOz);
            if (ox + bp.sizeX > 15 || oz + bp.sizeZ > 15) continue;

            Set<String> biomes = MarshintineStructureRules.biomes(bp.id);
            if (biomes == null) biomes = bp.biomes;
            if (!biomes.isEmpty()) {
                String here = MarshintineBiomeConfig.id(BiomeProvider.getBiomeAt(worldSeed, cx * 16 + ox + bp.sizeX / 2, cz * 16 + oz + bp.sizeZ / 2));
                if (!biomes.contains(here)) continue;
            }
            int baseY = findBase(c, bp, zone, ox, oz);
            if (baseY == Integer.MIN_VALUE) continue;
            if (baseY < InfiniteChunkWorld.MIN_Y + 6 || baseY + bp.sizeY >= InfiniteChunkWorld.MAX_Y - 2) continue;
            String loot = MarshintineStructureRules.str(bp.id, "loot_table", bp.lootTable);
            stampBlueprint(c, bp, ox, baseY, oz, loot, !zone.equals("underground_cavern"));
        }
    }

    /** Y of the structure's bottom layer for a zone, or MIN_VALUE when this spot does not fit. */
    static int findBase(InfiniteChunkWorld.Chunk c, RbiNbtBlueprint bp, String zone, int ox, int oz) {
        int sea = InfiniteChunkWorld.SEA_LEVEL;
        int[][] corners = {{ox, oz}, {ox + bp.sizeX - 1, oz}, {ox, oz + bp.sizeZ - 1}, {ox + bp.sizeX - 1, oz + bp.sizeZ - 1}};
        switch (zone) {
            case "underground_cavern" -> {
                for (int y = 40; y >= -80; y--) {
                    if (c.get(ox, y, oz) == 0 && solidStone(c.get(ox, y - 1, oz)) && c.get(ox, y + 1, oz) == 0) return y - 1;
                }
                return Integer.MIN_VALUE;
            }
            case "underwater_loch" -> {
                if (c.get(ox, sea, oz) != 6) return Integer.MIN_VALUE;
                int floor = Integer.MIN_VALUE;
                for (int y = sea; y >= sea - 40; y--) { byte b = c.get(ox, y, oz); if (b != 6 && !plant(b)) { floor = y; break; } }
                if (floor == Integer.MIN_VALUE || floor > sea - 3) return Integer.MIN_VALUE;
                for (int[] k : corners) { int f = groundBelow(c, k[0], sea, k[1]); if (Math.abs(f - floor) > 2) return Integer.MIN_VALUE; }
                return floor;
            }
            default -> {   // surface_meadow, surface_ridge
                int top = groundBelow(c, ox, Math.min(c.topY() + 1, InfiniteChunkWorld.MAX_Y - 1), oz);
                if (top < sea + 1) return Integer.MIN_VALUE;
                byte g = c.get(ox, top, oz);
                boolean ridge = zone.equals("surface_ridge");
                if (ridge) { if (top < sea + 12 || !(g == 1 || g == 3 || g == 32 || g == 98)) return Integer.MIN_VALUE; }
                else if (!(g == 1 || g == 2) || top > sea + 70) return Integer.MIN_VALUE;
                int lo = top, hi = top;
                for (int[] k : corners) { int f = groundBelow(c, k[0], top + 6, k[1]); lo = Math.min(lo, f); hi = Math.max(hi, f); }
                if (hi - lo > (ridge ? 3 : 2)) return Integer.MIN_VALUE;
                return top;
            }
        }
    }

    private static int groundBelow(InfiniteChunkWorld.Chunk c, int x, int fromY, int z) {
        for (int y = fromY; y > InfiniteChunkWorld.MIN_Y + 1; y--) {
            byte b = c.get(x, y, z);
            if (b != 0 && b != 6 && !plant(b) && b != 5 && b != 4) return y;
        }
        return InfiniteChunkWorld.MIN_Y;
    }

    private static boolean plant(byte b) { return MarshintineBlockProps.isReplaceableVegetation(b); }
    private static boolean solidStone(byte b) { int id = b & 0xFF; return id == 3 || id == 25 || id == 98 || id == 2 || id == 169 || id == 83 || id == 171 || id == 172; }

    private static void stampBlueprint(InfiniteChunkWorld.Chunk c, RbiNbtBlueprint bp, int ox, int oy, int oz, String loot, boolean foundation) {
        for (int dy = 0; dy < bp.sizeY; dy++) for (int dz = 0; dz < bp.sizeZ; dz++) for (int dx = 0; dx < bp.sizeX; dx++) {
            byte id = voxel(bp, dx, dy, dz);
            if (id == 0 && bp.ignoreAir) continue;
            int bx = ox + dx, by = oy + dy, bz = oz + dz;
            if (bx < 0 || bx > 15 || bz < 0 || bz > 15 || by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) continue;
            // underwater ruins keep their water instead of carving air pockets
            if (id == 0 && c.get(bx, by, bz) == 6) continue;
            int real = id == 27 ? 14 : voxelId(bp, dx, dy, dz);   // legacy blueprints marked chests with id 27 (Charcoal); v0.1.170 flattened ids
            c.set(bx, by, bz, real);
            if (real == 14) MarshintineLootEngine.registerLootChest(c.cx * 16 + bx, by, c.cz * 16 + bz,
                    loot == null || loot.isEmpty() ? "marshintine:ruined_shrine_chest" : loot);
            // rest the bottom layer on the ground: no floating corners on slopes
            if (dy == 0 && foundation && id != 0) {
                for (int y = by - 1, n = 0; y > InfiniteChunkWorld.MIN_Y + 1 && n < 6; y--, n++) {
                    byte below = c.get(bx, y, bz);
                    if (below != 0 && below != 6 && !plant(below)) break;
                    c.set(bx, y, bz, 171);
                }
            }
        }
        for (Poi p : bp.pois) {
            int bx = ox + p.dx(), by = oy + p.dy(), bz = oz + p.dz();
            if (bx < 0 || bx > 15 || bz < 0 || bz > 15) continue;
            String type = p.type().startsWith("marshintine:") ? p.type() : "marshintine:" + p.type();
            // make sure the marked block is really there (a kiln for rose_kiln, bedding for glassmaker_bed)
            if (type.equals("marshintine:rose_kiln") && c.get(bx, by, bz) != 8) c.set(bx, by, bz, 8);
            if (type.equals("marshintine:glassmaker_bed") && c.get(bx, by, bz) == 0) c.set(bx, by, bz, 30);
            POIS.computeIfAbsent(type, k -> java.util.Collections.synchronizedList(new ArrayList<>()))
                    .add(new int[]{c.cx * 16 + bx, by, c.cz * 16 + bz});
        }
    }

    /** Nearest generated point of interest of a type, or null. */
    public static int[] nearestPoi(String type, double x, double z) {
        List<int[]> l = POIS.get(type.startsWith("marshintine:") ? type : "marshintine:" + type);
        if (l == null) return null;
        int[] best = null; double bd = Double.MAX_VALUE;
        synchronized (l) {
            for (int[] p : l) { double d = (p[0] - x) * (p[0] - x) + (p[2] - z) * (p[2] - z); if (d < bd) { bd = d; best = p; } }
        }
        return best;
    }
}
