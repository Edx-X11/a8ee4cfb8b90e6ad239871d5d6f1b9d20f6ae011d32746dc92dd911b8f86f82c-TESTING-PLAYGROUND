package xyz.etworks.marshintine;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The Parchment Map (v0.1.5): which columns of the world the player has charted, one colour code per column.
 *
 * <p>While a Parchment Map is in the inventory, columns around the player are charted a batch at a time. A column's
 * code comes from the world generator's column info (biome, ground height, ocean depth, rivers), so charting never
 * loads chunks. Charted columns are saved per world in {@code realms/<name>_<seed>/maps/region_<rx>_<rz>.dat}
 * (256 x 256 bytes, gzip) and custom pins in {@code maps/pins.txt}.</p>
 */
public final class MarshintineMapData {
    public static final int REGION = 256;
    public static final byte UNKNOWN = 0, DEEP = 1, SHALLOW = 2, RIVER = 3, SAND = 4, GRASS = 5, GRASS_HIGH = 6, FOREST = 7,
            ROCK = 8, SNOW = 9, ICE = 10;
    /** ARGB colours of the codes (index 11 is the coastline ink). */
    public static final int[] COLORS = {0x00000000, 0xFF2D4F86, 0xFF4F8FC2, 0xFF5AA6D8, 0xFFE3CF97, 0xFF8DB86A, 0xFFB2C784,
            0xFF4F7A45, 0xFF9C9690, 0xFFF4F6F8, 0xFFCFE6F2, 0xFF3A2F25,
            /* v0.1.144 scroll charts of the other dimensions (MarshintineLoreScrolls): void, hollowstone, mould, moor, loch, cloud floor, sky isle, Nexus iron, brass, ash */
            0xFF231F2E, 0xFF6E6478, 0xFF5C7A5E, 0xFFA3A982, 0xFFB9CBD2, 0xFFE6ECF3, 0xFF8DBF78, 0xFF5A4A3A, 0xFFC9A04A, 0xFF8A8478,
            0xFFE8DCC0};   /* 22: pale trail ink on dark charts */
    public static final int COAST_INK = 11;
    public static final int MAX_PINS = 16;

    private final Map<Long, byte[]> regions = new HashMap<>();
    private final Set<Long> dirty = new HashSet<>();
    /** Regions known to have no file yet (so lookups do not touch the disk again). */
    private final Set<Long> missing = new HashSet<>();
    public final List<int[]> pins = new ArrayList<>();
    private Path dir;
    private long seed;
    private final MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
    /** Ring scan state: how far the last discovery pass reached. */
    private int scanRing = 0, lastCx = Integer.MIN_VALUE, lastCz = Integer.MIN_VALUE;
    public int revision = 0;

    /** Points the map at a world folder ({@code null} = no world; data is kept in memory only). */
    public void open(Path realmDir, long worldSeed) {
        save();
        regions.clear(); dirty.clear(); pins.clear(); missing.clear();
        dir = realmDir == null ? null : MarshintineRealmLayout.dataDir(realmDir).resolve("maps");   /* v0.1.174 data/maps */
        seed = worldSeed; scanRing = 0; lastCx = lastCz = Integer.MIN_VALUE; revision++;
        loadPins();
    }

    static long key(int rx, int rz) { return ((long) rx << 32) ^ (rz & 0xFFFFFFFFL); }

    byte[] region(int rx, int rz, boolean create) {
        long k = key(rx, rz);
        byte[] r = regions.get(k);
        if (r != null || !create && (dir == null || missing.contains(k))) return r;
        if (dir != null && !missing.contains(k)) {
            Path f = dir.resolve("region_" + rx + "_" + rz + ".dat");
            if (Files.isRegularFile(f)) {
                try (InputStream in = new GZIPInputStream(Files.newInputStream(f))) {
                    byte[] b = in.readAllBytes();
                    if (b.length == REGION * REGION) { regions.put(k, b); return b; }
                } catch (IOException ignored) { }
            }
            missing.add(k);
        }
        if (!create) return null;
        missing.remove(k);
        r = new byte[REGION * REGION];
        regions.put(k, r);
        return r;
    }

    /** The code of a column (0 = not charted). */
    public byte get(int x, int z) {
        byte[] r = region(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION), false);
        return r == null ? UNKNOWN : r[Math.floorMod(z, REGION) * REGION + Math.floorMod(x, REGION)];
    }

    public void set(int x, int z, byte code) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        byte[] r = region(rx, rz, true);
        int i = Math.floorMod(z, REGION) * REGION + Math.floorMod(x, REGION);
        if (r[i] != code) { r[i] = code; dirty.add(key(rx, rz)); }
    }

    /** Colour code of a column from the world generator. */
    public static byte classify(MarshintineTerrainGen.ColumnInfo c) {
        BiomeProvider.Biome b = c.biome;
        int sea = InfiniteChunkWorld.SEA_LEVEL;
        if (b == BiomeProvider.Biome.FROZEN_RIVER || b == BiomeProvider.Biome.FROZEN_SEA || b == BiomeProvider.Biome.DEEP_FROZEN_SEA) {
            if (c.ocean || c.surface < sea) return ICE;
        }
        boolean seaBiome = b.name().endsWith("_SEA");
        if (!seaBiome && (b == BiomeProvider.Biome.VALLEY_RIVER || (c.river > 0.5 && c.surface < sea))) return RIVER;
        if (c.ocean || c.surface < sea) return (c.deep || sea - c.surface >= 20) ? DEEP : SHALLOW;
        if (c.bergTop != Integer.MIN_VALUE) return ICE;
        if (c.surface >= 150) return SNOW;
        switch (b) {
            case SNOWY_CRAGS, SNOWY_TUNDRA, SNOWY_SHORE -> { return SNOW; }
            case WINDSWEPT_CRAGS -> { return c.surface >= 120 ? SNOW : ROCK; }
            case OLD_GROWTH_WOODLAND, SNOWY_WOODLAND, REDWOOD_FOREST, ROSEWOOD_FOREST, AUTUMN_WOODS, SILVER_BIRCH_GLADE -> { return FOREST; }
            case BASALT_CAUSEWAY -> { return ROCK; }   // v0.1.14
            default -> { }
        }
        if (c.beach || c.surface <= sea + 2) return SAND;
        return c.surface >= sea + 30 ? GRASS_HIGH : GRASS;
    }

    /**
     * Charts up to {@code budget} new columns around (px, pz), nearest first, within {@code radius} blocks.
     * Returns how many were charted.
     */
    public int discover(int px, int pz, int radius, int budget, MarshintineWorldgenSettings s) {
        if (s == null) return 0;
        if (Math.abs(px - lastCx) > 4 || Math.abs(pz - lastCz) > 4) { scanRing = 0; lastCx = px; lastCz = pz; }
        int done = 0;
        while (scanRing <= radius && done < budget) {
            int r = scanRing;
            for (int dx = -r; dx <= r && done < budget; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r || dx * dx + dz * dz > radius * radius) continue;
                int x = lastCx + dx, z = lastCz + dz;
                if (get(x, z) != UNKNOWN) continue;
                MarshintineTerrainGen.column(seed, x, z, s, ci);
                set(x, z, classify(ci));
                done++;
            }
            if (done < budget) scanRing++;
        }
        if (done > 0) revision++;
        return done;
    }

    /**
     * ARGB pixels of a size x size window centred on (cx, cz), north up, one pixel per block. Uncharted pixels are
     * parchment; water next to land gets a dark coastline.
     */
    public int[] render(int cx, int cz, int size, int parchment) {
        int[] out = new int[size * size];
        int half = size / 2;
        for (int py = 0; py < size; py++) for (int pxl = 0; pxl < size; pxl++) {
            int x = cx - half + pxl, z = cz - half + py;
            byte c = get(x, z);
            int col = c == UNKNOWN ? parchment : COLORS[c];
            if (c != UNKNOWN && isWater(c)) {
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    byte n = get(x + d[0], z + d[1]);
                    if (n != UNKNOWN && !isWater(n)) { col = COLORS[COAST_INK]; break; }
                }
            }
            out[py * size + pxl] = col;
        }
        return out;
    }

    public static boolean isWater(byte c) { return c == DEEP || c == SHALLOW || c == RIVER || c == ICE; }

    /** A 32 x 32 snapshot (one cell per {@code step} blocks) for a book page, codes only. */
    public byte[] snapshot(int cx, int cz, int step) {
        byte[] s = new byte[32 * 32];
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) s[y * 32 + x] = get(cx + (x - 16) * step, cz + (y - 16) * step);
        return s;
    }

    /** A 32 x 32 snapshot straight from the world generator (treasure maps of places never visited). */
    public static byte[] generatedSnapshot(long worldSeed, int cx, int cz, int step, MarshintineWorldgenSettings s) {
        byte[] out = new byte[32 * 32];
        MarshintineTerrainGen.ColumnInfo c = new MarshintineTerrainGen.ColumnInfo();
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            MarshintineTerrainGen.column(worldSeed, cx + (x - 16) * step, cz + (y - 16) * step, s, c);
            out[y * 32 + x] = classify(c);
        }
        return out;
    }

    // ---- pins ----

    /** Adds a pin at (x, z), or removes the pin within 4 blocks. Returns true when one was added. */
    public boolean togglePin(int x, int z) {
        for (Iterator<int[]> it = pins.iterator(); it.hasNext(); ) {
            int[] p = it.next();
            if (Math.abs(p[0] - x) <= 4 && Math.abs(p[1] - z) <= 4) { it.remove(); savePins(); return false; }
        }
        if (pins.size() >= MAX_PINS) pins.remove(0);
        pins.add(new int[]{x, z});
        savePins();
        return true;
    }

    void loadPins() {
        if (dir == null) return;
        Path f = dir.resolve("pins.txt");
        if (!Files.isRegularFile(f)) return;
        try {
            for (String l : Files.readAllLines(f)) {
                String[] p = l.trim().split(",");
                if (p.length == 2) pins.add(new int[]{Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim())});
            }
        } catch (Exception ignored) { }
    }

    void savePins() {
        if (dir == null) return;
        try {
            Files.createDirectories(dir);
            StringBuilder sb = new StringBuilder();
            for (int[] p : pins) sb.append(p[0]).append(',').append(p[1]).append('\n');
            Files.writeString(dir.resolve("pins.txt"), sb.toString());
        } catch (IOException ignored) { }
    }

    /** Writes the charted regions that changed. */
    public void save() {
        if (dir == null || dirty.isEmpty()) { dirty.clear(); return; }
        try {
            Files.createDirectories(dir);
            for (long k : dirty) {
                byte[] r = regions.get(k);
                if (r == null) continue;
                int rx = (int) (k >> 32), rz = (int) k;
                Path f = dir.resolve("region_" + rx + "_" + rz + ".dat"), tmp = f.resolveSibling(f.getFileName() + ".tmp");
                try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(tmp))) { out.write(r); }
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            dirty.clear();
        } catch (IOException e) {
            System.err.println("[MAP] could not save map: " + e.getMessage());
        }
    }
}
