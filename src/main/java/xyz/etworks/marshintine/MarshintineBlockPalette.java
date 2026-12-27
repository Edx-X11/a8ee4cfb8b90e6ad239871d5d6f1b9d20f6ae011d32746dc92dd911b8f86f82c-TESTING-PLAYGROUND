package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

/**
 * Alpha v0.1.170 The Flattening: each realm's block palette, {@code blocks.palette} in the realm folder.
 *
 * <p>The file lists every block id this build knows with its name, one per line ({@code 772 marshintine:drystane}).
 * When a realm is opened, its palette is compared with the game's: a flattened block whose name now has a different
 * id is moved to its new id. Before anything is moved, the realm's region files are copied to
 * {@code backups/pre_palette_<time>}, then every region is rewritten with the new ids and the palette is brought up
 * to date. A name this build doesn't know (a block from a newer version) keeps its id and is drawn as its carrier, so
 * it comes back unharmed when the realm is opened in a build that knows it.</p>
 *
 * <p>Ids are append-only, so today nothing is ever moved: the palette is the safety net that lets ids be reorganised
 * later without scrambling anyone's world.</p>
 */
public final class MarshintineBlockPalette {
    private MarshintineBlockPalette() {}

    public static final String FILE = "blocks.palette";
    public static final int FORMAT = 1;

    /** Old id -> new id while regions are being converted; empty in normal play. */
    private static volatile Map<Integer, Integer> remap = Map.of();

    /** The id a saved flattened id should load as (itself unless a conversion is under way). */
    public static int remapped(int id) { Integer n = remap.get(id); return n == null ? id : n; }

    /** Every id this build names, in order: the legacy blocks that exist, the flattened ones, then the unstated ones (v0.1.173). */
    public static LinkedHashMap<Integer, String> current() {
        LinkedHashMap<Integer, String> m = new LinkedHashMap<>();
        for (int id = 1; id < MarshintineBlockData.MAX; id++) if (MarshintineBlockData.exists(id)) m.put(id, MarshintineBlockNames.nameOf(id, 0));
        for (MarshintineFlatBlocks.Def f : MarshintineFlatBlocks.all()) m.put(f.id(), MarshintineBlockNames.NS + f.key());
        for (MarshintineUnstated.Variant v : MarshintineUnstated.all()) m.put(v.id(), MarshintineBlockNames.NS + v.key());   /* v0.1.173 */
        return m;
    }

    public static void write(Path realmDir) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("# Marshintine block palette: the id each block name had when this realm was last saved.\n");
        sb.append("# Written by Alpha ").append(MarshintineVersion.NUMBER).append(". Do not edit: the game compares it on opening and moves blocks whose ids changed.\n");
        sb.append("format ").append(FORMAT).append('\n');
        for (Map.Entry<Integer, String> e : current().entrySet()) sb.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        MarshintineRegionStorage.writeAtomicBytes(realmDir.resolve(FILE), sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** id -> name as saved, or null when the realm has no palette yet. */
    public static Map<Integer, String> read(Path realmDir) {
        Path f = realmDir.resolve(FILE);
        if (!Files.isRegularFile(f)) return null;
        Map<Integer, String> m = new LinkedHashMap<>();
        try {
            for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                l = l.trim();
                if (l.isEmpty() || l.startsWith("#") || l.startsWith("format")) continue;
                int sp = l.indexOf(' ');
                if (sp <= 0) continue;
                try { m.put(Integer.parseInt(l.substring(0, sp)), l.substring(sp + 1).trim()); } catch (NumberFormatException ignored) {}
            }
        } catch (IOException e) { return null; }
        return m;
    }

    /**
     * The moves a saved palette needs (old id -> new id) for flattened blocks only; legacy ids are frozen and never
     * move. A saved name this build doesn't know keeps its id.
     */
    public static Map<Integer, Integer> plan(Map<Integer, String> saved) {
        Map<Integer, Integer> moves = new LinkedHashMap<>();
        if (saved == null) return moves;
        for (Map.Entry<Integer, String> e : saved.entrySet()) {
            int old = e.getKey();
            if (old <= 255) continue;
            int[] now = MarshintineBlockNames.parse(e.getValue());
            if (MarshintineUnstated.isUnstated(old)) continue;   /* v0.1.173 an unstated block is stored as its host: nothing to move */
            if (now == null || now[0] <= 255 || now[0] == old) continue;
            moves.put(old, now[0]);
        }
        return moves;
    }

    /** Legacy ids whose saved name differs from today's (should never happen: logged as a warning). */
    public static List<String> legacyMismatches(Map<Integer, String> saved) {
        List<String> out = new ArrayList<>();
        if (saved == null) return out;
        for (Map.Entry<Integer, String> e : saved.entrySet()) {
            int id = e.getKey();
            if (id <= 0 || id > 255 || !MarshintineBlockData.exists(id)) continue;
            String now = MarshintineBlockNames.nameOf(id, 0);
            if (!now.equals(e.getValue())) out.add(id + " was " + e.getValue() + ", now " + now);
        }
        return out;
    }

    /**
     * Opens a realm's palette: converts its regions if ids moved (after a backup), then writes the current palette.
     * Returns a line for the log, or null when there was nothing to say.
     */
    public static String open(Path realmDir) {
        if (realmDir == null) return null;
        Map<Integer, String> saved = read(realmDir);
        String note = null;
        for (String w : legacyMismatches(saved)) System.err.println("[PALETTE] block " + w);
        Map<Integer, Integer> moves = plan(saved);
        if (!moves.isEmpty()) {
            try {
                Path backup = backup(realmDir);
                int n = convert(realmDir, moves);
                note = "moved " + moves.size() + " block id(s) in " + n + " region file(s); the old regions are in " + realmDir.relativize(backup);
            } catch (IOException e) {
                System.err.println("[PALETTE] could not convert " + realmDir.getFileName() + ": " + e.getMessage());
                return "conversion failed (" + e.getMessage() + "); the realm was left as it was";
            }
        } else if (saved == null && Files.exists(realmDir.resolve("world.dat"))) note = "palette written for an older realm (no blocks needed moving)";
        try { write(realmDir); } catch (IOException e) { System.err.println("[PALETTE] could not write " + FILE + ": " + e.getMessage()); }
        return note;
    }

    static List<Path> regions(Path realmDir) throws IOException {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(realmDir)) return out;
        try (Stream<Path> s = Files.walk(realmDir)) {
            s.filter(p -> p.getFileName().toString().endsWith(MarshintineRegionXlav.EXT))
             .filter(p -> !realmDir.relativize(p).toString().replace('\\', '/').startsWith("backups/"))
             .forEach(out::add);
        }
        Collections.sort(out);
        return out;
    }

    /** Copies every region file to backups/pre_palette_<time>, keeping their folders. */
    static Path backup(Path realmDir) throws IOException {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path dest = realmDir.resolve("backups").resolve("pre_palette_" + stamp);
        for (Path r : regions(realmDir)) {
            Path to = dest.resolve(realmDir.relativize(r).toString());
            Files.createDirectories(to.getParent());
            Files.copy(r, to, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.createDirectories(dest);
        Path pal = realmDir.resolve(FILE);
        if (Files.isRegularFile(pal)) Files.copy(pal, dest.resolve(FILE), StandardCopyOption.REPLACE_EXISTING);
        return dest;
    }

    /** Rewrites every region with the moved ids. A region that can't be read is left alone. Returns how many changed. */
    static synchronized int convert(Path realmDir, Map<Integer, Integer> moves) throws IOException {
        int done = 0;
        remap = Map.copyOf(moves);
        try {
            for (Path r : regions(realmDir)) {
                List<InfiniteChunkWorld.Chunk> chunks = MarshintineRegionXlav.parse(r);
                if (chunks == null) continue;
                List<MarshintineRegionStorage.ChunkSnapshot> out = new ArrayList<>();
                for (InfiniteChunkWorld.Chunk c : chunks) {
                    MarshintineRegionStorage.ChunkSnapshot cs = new MarshintineRegionStorage.ChunkSnapshot(c.cx, c.cz, c.sections, c.meta);
                    cs.ext = c.ext;
                    out.add(cs);
                }
                MarshintineRegionXlav.write(r, out);
                done++;
            }
        } finally { remap = Map.of(); }
        return done;
    }
}
