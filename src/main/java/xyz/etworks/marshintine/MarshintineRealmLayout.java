package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

/**
 * Alpha v0.1.174: how a realm's folder is laid out, and the one-time move of older realms into it.
 *
 * <pre>
 * &lt;realm&gt;/
 *   realm.rbinbt          the realm's label: format, layout, name, seed, version, height, last played
 *   gamerules.rbis        its game rules (RBIScript, one rule per line; edit here or with /gamerule)
 *   blocks.palette        the id of every block name when it was last saved
 *   datapacks/            its data packs
 *   players/              one file per player (&lt;uuid&gt;.dat) and their Compendium (compendium/&lt;uuid&gt;.txt)
 *   worlds/
 *     highlands/          regions/ (r.X.Z.rbiregionxli), entities/, structures/, stats/
 *     misty_veil/  hollow/  sky/  nexus/
 *   data/                 everything else the realm keeps: world.dat (time, containers, signs), maps, books,
 *                         carved blocks, kilns, hives, beds, banners, waystations, airships, the Nexus gates ...
 *   backups/              copies made before any upgrade
 * </pre>
 *
 * <p>Before v0.1.174 the Highlands were the realm folder itself, the other worlds sat inside it under
 * {@code dimensions/}, and some twenty files of realm state lay loose beside them. {@link #upgrade} copies the whole
 * realm to {@code backups/pre_layout_<time>/} first, then moves every file to its place and converts every region to
 * {@code .rbiregionxli}. It runs once, when an older realm is first opened; nothing is deleted until the copy is made,
 * and a realm whose copy fails is left exactly as it was.</p>
 */
public final class MarshintineRealmLayout {
    private MarshintineRealmLayout() {}

    public static final int LAYOUT = 2;
    public static final String LABEL = "realm.rbinbt", OLD_LABEL = "level.rbinbt";
    public static final String WORLDS = "worlds", DATA = "data", PLAYERS = "players", BACKUPS = "backups", REGIONS = "regions";
    public static final String HIGHLANDS = "highlands";

    /** A world's folder name, from the dimension folder names the code has always used (null = the Highlands). */
    public static String worldName(String dimDir) {
        if (dimDir == null) return HIGHLANDS;
        return switch (dimDir) {
            case MarshintineMistyVeil.DIR -> "misty_veil";
            case MarshintineOldKeeps.DIR -> "hollow";
            case MarshintineSky.DIR -> "sky";
            case MarshintineNexusHub.DIR -> "nexus";
            default -> dimDir.replaceAll("[^a-z0-9_\\-]+", "_");
        };
    }

    public static Path label(Path root) { return root.resolve(LABEL); }
    public static Path data(Path root) { return root == null ? null : root.resolve(DATA); }
    public static Path players(Path root) { return root.resolve(PLAYERS); }
    public static Path worlds(Path root) { return root.resolve(WORLDS); }
    /** A world's folder: {@code worlds/<name>} (dimDir as {@link MarshintineRegionStorage#dimension}, null = the Highlands). */
    public static Path world(Path root, String dimDir) { return worlds(root).resolve(worldName(dimDir)); }
    public static Path regions(Path worldDir) { return worldDir.resolve(REGIONS); }
    /** Where the realm's own state files go: data/, or the realm folder itself while an older realm waits to be moved. */
    public static Path dataDir(Path root) { return root == null ? null : needsUpgrade(root) ? root : data(root); }

    /** True when the realm is laid out the old way and needs {@link #upgrade}. */
    public static boolean needsUpgrade(Path root) {
        if (root == null || !Files.isDirectory(root)) return false;
        if (Files.isRegularFile(label(root)) && layoutOf(root) >= LAYOUT) return false;
        return Files.exists(root.resolve(OLD_LABEL)) || Files.isDirectory(root.resolve("region")) || Files.isDirectory(root.resolve("dimensions"))
                || Files.exists(root.resolve("world.dat")) || Files.exists(root.resolve("realm.dat"));
    }

    /** The layout number in realm.rbinbt (0 when there is none). */
    public static int layoutOf(Path root) {
        try {
            for (String l : Files.readAllLines(label(root), StandardCharsets.UTF_8))
                if (l.startsWith("layout=")) return Integer.parseInt(l.substring(7).trim());
        } catch (Exception ignored) { }
        return 0;
    }

    /** Result of an upgrade, for the log and the tests. */
    public record Report(Path backup, int movedFiles, int regions, int chunks, List<String> problems) {
        public String line() { return "realm moved to the v0.1.174 layout: " + movedFiles + " file(s) moved, " + regions + " region(s) (" + chunks + " chunks) converted; the old realm is in " + backup.getFileName() + (problems.isEmpty() ? "" : "; " + problems.size() + " problem(s): " + problems.get(0)); }
    }

    /**
     * Moves an old realm into the new layout (after copying all of it to backups/pre_layout_&lt;time&gt;). Returns null
     * when the realm needs nothing; throws when the backup can't be made (the realm is then untouched).
     */
    public static synchronized Report upgrade(Path root) throws IOException {
        if (!needsUpgrade(root)) return null;
        Path backup = backupAll(root, "pre_layout_");
        List<String> problems = new ArrayList<>();
        int moved = 0, regionsDone = 0, chunks = 0;
        Path data = data(root);
        Files.createDirectories(data);
        // 1. the worlds: the Highlands were the realm itself, the others were dimensions/<dir>/
        List<String[]> worldsToMove = new ArrayList<>();
        worldsToMove.add(new String[]{"", HIGHLANDS});
        Path dims = root.resolve("dimensions");
        if (Files.isDirectory(dims)) try (DirectoryStream<Path> st = Files.newDirectoryStream(dims)) {
            for (Path d : st) if (Files.isDirectory(d)) worldsToMove.add(new String[]{"dimensions/" + d.getFileName(), worldName(d.getFileName().toString())});
        }
        for (String[] w : worldsToMove) {
            Path from = w[0].isEmpty() ? root : root.resolve(w[0]);
            Path to = worlds(root).resolve(w[1]);
            int[] rc = convertRegions(from.resolve("region"), regions(to), problems);
            regionsDone += rc[0]; chunks += rc[1];
            moved += moveIfThere(from.resolve("entities"), to.resolve("entities"));
            moved += moveIfThere(from.resolve("stats"), to.resolve("stats"));
            moved += moveIfThere(from.resolve("data").resolve("world_structures.rbinbt"), to.resolve("structures").resolve("world_structures.rbinbt"));
            if (!w[0].isEmpty()) {   // anything else a dimension folder held stays with its world
                deleteIfEmptyTree(from.resolve("playerdata")); deleteIfEmptyTree(from.resolve("data"));
                try (Stream<Path> rest = Files.list(from)) { for (Path p : rest.toList()) moved += moveIfThere(p, to.resolve(p.getFileName().toString())); }
                deleteIfEmptyTree(from);
            }
        }
        deleteIfEmptyTree(dims);
        // 2. the label
        Path old = root.resolve(OLD_LABEL);
        List<String> lines = new ArrayList<>();
        if (Files.isRegularFile(old)) { for (String l : Files.readAllLines(old, StandardCharsets.UTF_8)) if (!l.startsWith("layout=")) lines.add(l); }
        if (lines.isEmpty() || !lines.get(0).startsWith("format=")) lines.add(0, MarshintineRegionStorage.LEVEL_FORMAT_LINE);
        lines.add(1, "layout=" + LAYOUT);
        MarshintineRegionStorage.writeAtomic(label(root), lines);
        Files.deleteIfExists(old);
        // 3. players: the Compendium joins the player files; an old playerdata/ folder goes to data/
        moved += moveIfThere(root.resolve("compendium"), players(root).resolve("compendium"));
        // 4. everything else loose in the realm folder is realm state: data/
        Set<String> keep = Set.of(LABEL, MarshintineGameRules.FILE, MarshintineBlockPalette.FILE, MarshintineDataPacks.DIR, PLAYERS, WORLDS, DATA, BACKUPS, "region");
        try (Stream<Path> s = Files.list(root)) {
            for (Path p : s.toList()) {
                String n = p.getFileName().toString();
                if (keep.contains(n) || n.endsWith(".tmp")) continue;
                moved += moveIfThere(p, data.resolve(n));
            }
        }
        // the old data/ folder of the Highlands held only world_structures.rbinbt, already moved; anything else in it stays in data/
        deleteIfEmptyTree(root.resolve("region"));
        return new Report(backup, moved, regionsDone, chunks, problems);
    }

    /** Converts every region in a folder (.rbiregionxlav, or older .rbiregionsxla where no newer file exists) into .rbiregionxli files. Returns {regions, chunks}. */
    static int[] convertRegions(Path from, Path to, List<String> problems) throws IOException {
        int regions = 0, chunks = 0;
        if (!Files.isDirectory(from)) return new int[]{0, 0};
        Files.createDirectories(to);
        Map<String, List<InfiniteChunkWorld.Chunk>> byRegion = new TreeMap<>();
        Set<String> modern = new HashSet<>();
        try (DirectoryStream<Path> st = Files.newDirectoryStream(from, "r.*.*" + MarshintineRegionXlav.EXT)) {
            for (Path p : st) {
                String base = stem(p, MarshintineRegionXlav.EXT);
                List<InfiniteChunkWorld.Chunk> got = MarshintineRegionXlav.parse(p);
                if (got == null) { problems.add(p.getFileName() + " could not be read (kept in the backup)"); continue; }
                modern.add(base);
                byRegion.computeIfAbsent(base, k -> new ArrayList<>()).addAll(got);
            }
        }
        try (DirectoryStream<Path> st = Files.newDirectoryStream(from, "r.*.*" + MarshintineRegionStorage.XLA_EXT)) {
            for (Path p : st) {
                String base = stem(p, MarshintineRegionStorage.XLA_EXT);
                if (modern.contains(base)) continue;
                InfiniteChunkWorld tmp = new InfiniteChunkWorld();
                if (MarshintineRegionStorage.readXlaRegion(p, tmp) < 0) { problems.add(p.getFileName() + " could not be read (kept in the backup)"); continue; }
                byRegion.computeIfAbsent(base, k -> new ArrayList<>()).addAll(tmp.chunks.values());
            }
        }
        try (DirectoryStream<Path> st = Files.newDirectoryStream(from, "r.*.*" + MarshintineRegionXli.EXT)) {   // already new (a half-finished earlier run): keep it
            for (Path p : st) { Path dst = to.resolve(p.getFileName()); if (!Files.exists(dst)) Files.move(p, dst); }
        }
        for (Map.Entry<String, List<InfiniteChunkWorld.Chunk>> e : byRegion.entrySet()) {
            List<MarshintineRegionStorage.ChunkSnapshot> snaps = new ArrayList<>();
            for (InfiniteChunkWorld.Chunk c : e.getValue()) snaps.add(MarshintineRegionXli.snapshotOf(c));
            MarshintineRegionXli.writeAll(to.resolve(e.getKey() + MarshintineRegionXli.EXT), snaps);
            regions++; chunks += snaps.size();
        }
        // every old file, read or not, is safe in the backup: clear them out of the realm (an unreadable one was reported)
        try (DirectoryStream<Path> st = Files.newDirectoryStream(from)) {
            for (Path p : st) {
                String n = p.getFileName().toString();
                if (n.endsWith(MarshintineRegionXlav.EXT) || n.endsWith(MarshintineRegionStorage.XLA_EXT) || n.endsWith(".tmp")) Files.deleteIfExists(p);
            }
        }
        deleteIfEmptyTree(from);
        return new int[]{regions, chunks};
    }

    private static String stem(Path p, String ext) { String n = p.getFileName().toString(); return n.substring(0, n.length() - ext.length()); }

    /** Moves a file or folder (merging into a folder that is already there). Returns how many files moved. */
    static int moveIfThere(Path from, Path to) throws IOException {
        if (!Files.exists(from)) return 0;
        if (Files.isDirectory(from)) {
            int n = 0;
            Files.createDirectories(to);
            try (Stream<Path> s = Files.list(from)) { for (Path p : s.toList()) n += moveIfThere(p, to.resolve(p.getFileName().toString())); }
            deleteIfEmptyTree(from);
            if (n == 0) deleteIfEmptyTree(to);   // an empty old folder (playerdata/) isn't carried over
            return n;
        }
        Files.createDirectories(to.getParent());
        if (Files.exists(to)) {   // never overwrite: keep both (maintenance 2026-12-28: nor an earlier .old)
            Path alt = to.resolveSibling(to.getFileName() + ".old");
            for (int i = 2; Files.exists(alt); i++) alt = to.resolveSibling(to.getFileName() + ".old" + i);
            Files.move(from, alt);
        } else Files.move(from, to);
        return 1;
    }

    static void deleteIfEmptyTree(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> s = Files.list(dir)) { for (Path p : s.toList()) if (Files.isDirectory(p)) deleteIfEmptyTree(p); }
        try (Stream<Path> s = Files.list(dir)) { if (s.findAny().isEmpty()) Files.delete(dir); }
    }

    /** Copies the whole realm (except earlier backups) to backups/&lt;prefix&gt;&lt;time&gt;/. */
    public static Path backupAll(Path root, String prefix) throws IOException {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path dest = root.resolve(BACKUPS).resolve(prefix + stamp);
        for (int i = 2; Files.exists(dest); i++) dest = root.resolve(BACKUPS).resolve(prefix + stamp + "_" + i);
        final Path d = dest;
        try (Stream<Path> s = Files.walk(root)) {
            for (Path p : s.toList()) {
                Path rel = root.relativize(p);
                if (rel.toString().isEmpty() || rel.getName(0).toString().equals(BACKUPS) || p.getFileName().toString().endsWith(".tmp")) continue;
                Path to = d.resolve(rel.toString());
                if (Files.isDirectory(p)) Files.createDirectories(to);
                else { Files.createDirectories(to.getParent()); Files.copy(p, to, StandardCopyOption.COPY_ATTRIBUTES); }
            }
        }
        Files.createDirectories(d);
        return d;
    }
}
