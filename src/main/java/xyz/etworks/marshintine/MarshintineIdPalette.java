package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/**
 * Alpha v0.1.17: a realm's item-id palette, {@code realms/<name>_<seed>/id_palette.dat}. It records which namespaced
 * name every item id meant when the realm was saved, so ids can be handed out freely (mods come and go, and dynamic
 * ids are unbounded) without a realm's inventories changing meaning.
 *
 * <p>When a realm opens, its palette is compared with the ids of this session. An item whose id moved is renumbered
 * everywhere it is kept: inventories, the backpack, armour, chests and barrels, the Veil Coffer, item frames, racks,
 * armour stands and campfires. An item whose mod is gone keeps its id as a "missing" item, shown as such, so it comes
 * back when the mod does. Built-in ids are frozen, so for them nothing ever moves.
 *
 * <p>Format (big-endian): {@code RBIPAL01}, int version (1), int count, then per entry int id and a UTF name, then the
 * CRC32 of everything before it as a long. Written to a temporary file and moved into place.
 */
public final class MarshintineIdPalette {
    private MarshintineIdPalette() {}

    public static final String FILE = "id_palette.dat";
    static final byte[] MAGIC = "RBIPAL01".getBytes(StandardCharsets.US_ASCII);
    public static final String MISSING_PREFIX = "missing:";

    /** id -> namespaced name, of every item this session knows. */
    public static Map<Integer, String> current() {
        Map<Integer, String> m = new TreeMap<>();
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) m.put(d.id, MarshintineItemRegistry.namespaced(d.key));
        return m;
    }

    public static void write(Path file, Map<Integer, String> palette) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(b);
        o.write(MAGIC); o.writeInt(1); o.writeInt(palette.size());
        for (Map.Entry<Integer, String> e : palette.entrySet()) { o.writeInt(e.getKey()); o.writeUTF(e.getValue()); }
        CRC32 crc = new CRC32(); crc.update(b.toByteArray());
        o.writeLong(crc.getValue());
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, b.toByteArray());
        try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
    }

    /** The saved palette, or null when the file is missing or damaged (bad magic, CRC or entries). */
    public static Map<Integer, String> read(Path file) {
        try {
            byte[] all = Files.readAllBytes(file);
            if (all.length < MAGIC.length + 16 || !Arrays.equals(Arrays.copyOf(all, MAGIC.length), MAGIC)) return null;
            CRC32 crc = new CRC32(); crc.update(all, 0, all.length - 8);
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(all));
            in.skipNBytes(MAGIC.length);
            if (in.readInt() != 1) return null;
            int n = in.readInt();
            if (n < 0 || n > 5_000_000) return null;
            Map<Integer, String> m = new TreeMap<>();
            for (int i = 0; i < n; i++) { int id = in.readInt(); String name = in.readUTF(); if (id <= 0 || name.isEmpty()) return null; m.put(id, name); }
            if (in.readLong() != crc.getValue()) return null;
            return m;
        } catch (IOException | RuntimeException e) { return null; }
    }

    /**
     * Compares a saved palette with this session and returns saved id -&gt; id now, for ids that differ. Names that no
     * longer exist are registered again as missing items with their old id when it is free (so nothing is lost).
     */
    public static Map<Integer, Integer> reconcile(Map<Integer, String> saved) {
        Map<Integer, Integer> remap = new HashMap<>();
        if (saved == null) return remap;
        for (Map.Entry<Integer, String> e : saved.entrySet()) {
            int old = e.getKey(); String name = e.getValue();
            String real = name.startsWith(MISSING_PREFIX) ? name.substring(MISSING_PREFIX.length()) : name;
            int now = MarshintineItemRegistry.idOf(real);
            if (now <= 0) {   // its mod is gone: keep it as a missing item under the same name
                now = MarshintineItemRegistry.idOf(MISSING_PREFIX + real);
                if (now <= 0) {
                    MarshintineItemRegistry.reserveDynamic(MISSING_PREFIX + real, old);
                    now = MarshintineItemRegistry.registerDynamic(MISSING_PREFIX + real, "MISSING: " + real, 64, 0, 0, "MISSING");
                    MarshintineIconPages.paint(now, null, 0x6B6B6B, real);
                }
            }
            if (now != old) remap.put(old, now);
        }
        return remap;
    }

    /** One id through a remap (unchanged when not in it). */
    public static int map(Map<Integer, Integer> remap, int id) { Integer v = remap.get(id); return v == null ? id : v; }

    /** Renumbers an id array in place; returns how many changed. */
    public static int apply(Map<Integer, Integer> remap, int[] ids) {
        if (ids == null || remap.isEmpty()) return 0;
        int n = 0;
        for (int i = 0; i < ids.length; i++) { Integer v = remap.get(ids[i]); if (v != null) { ids[i] = v; n++; } }
        return n;
    }

    /** Renumbers the item ids of display records: frames {item, turn, tag}, racks {item, item}, stands {4 armour, pose, yaw}. */
    public static int applyDisplay(Map<Integer, Integer> remap, Map<String, int[]> display) {
        int n = 0;
        for (Map.Entry<String, int[]> e : display.entrySet()) {
            int[] v = e.getValue(); if (v == null) continue;
            int items = e.getKey().startsWith("f:") ? 1 : e.getKey().startsWith("r:") ? 2 : e.getKey().startsWith("s:") ? 4 : 0;
            for (int i = 0; i < Math.min(items, v.length); i++) { Integer m = remap.get(v[i]); if (m != null) { v[i] = m; n++; } }
        }
        return n;
    }

    /** Renumbers campfire contents ({id, seconds} pairs as floats). */
    public static int applyFires(Map<Integer, Integer> remap, Map<String, float[]> fires) {
        int n = 0;
        for (float[] f : fires.values()) for (int i = 0; i + 1 < f.length; i += 2) { Integer m = remap.get((int) f[i]); if (m != null) { f[i] = m; n++; } }
        return n;
    }

    /** v0.1.174: the realm's item palette, data/id_palette.dat. */
    public static Path file(Path realmDir) { return MarshintinePlayerData.inData(realmDir, FILE); }

    /** Opens a realm's palette: reconcile with this session, then save this session's palette. Returns the remap. */
    public static Map<Integer, Integer> open(Path realmDir) {
        Path f = file(realmDir);
        Map<Integer, Integer> remap = reconcile(read(f));
        try { write(f, current()); } catch (IOException e) { System.err.println("[IDS] could not write " + f + ": " + e.getMessage()); }
        return remap;
    }
}
