package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class MarshintineRegionStorage {

    /** Immutable snapshot of one modified chunk captured on the render thread for async I/O. */
    public static final class ChunkSnapshot {
        public final int cx, cz;
        /** 64 sections of 4096 blocks (null = all air), same layout as {@link InfiniteChunkWorld.Chunk#sections}. */
        public final byte[][] sections;
        /** Block states per section (v0.1.6), null = none. */
        public byte[][] meta;
        public ChunkSnapshot(int cx, int cz, byte[][] sections) { this.cx = cx; this.cz = cz; this.sections = sections; }
        public ChunkSnapshot(int cx, int cz, byte[][] sections, byte[][] meta) { this(cx, cz, sections); this.meta = meta; }
        /** v0.1.170 flattened ids per section (0 = the legacy byte), null = none. */
        public short[][] ext;
    }

    /** v0.1.170: copies a chunk's flattened ids, keeping only sections that hold one (and whose blocks are saved). */
    public static short[][] copyChunkExt(InfiniteChunkWorld.Chunk c, byte[][] savedBlocks) {
        if (c.ext == null) return null;
        short[][] copy = new short[InfiniteChunkWorld.SECTIONS][];
        boolean any = false;
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
            short[] src = c.ext[s];
            if (src == null || savedBlocks[s] == null) continue;
            for (int i = 0; i < 4096; i++) if (src[i] != 0) { copy[s] = src.clone(); any = true; break; }
        }
        return any ? copy : null;
    }

    /** Copies a chunk's block states (v0.1.6), keeping only sections with a non-zero state. */
    public static byte[][] copyChunkMeta(InfiniteChunkWorld.Chunk c) {
        if (c.meta == null) return null;
        byte[][] copy = new byte[InfiniteChunkWorld.SECTIONS][];
        boolean any = false;
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
            byte[] src = c.meta[s];
            if (src == null) continue;
            for (int i = 0; i < 4096; i++) if (src[i] != 0) { copy[s] = src.clone(); any = true; break; }
        }
        return any ? copy : null;
    }

    /** Copies a chunk's sections on the calling thread. Flowing water is saved as air and re-flows on load. */
    public static byte[][] copyChunkBlocks(InfiniteChunkWorld.Chunk c) {
        byte[][] copy = new byte[InfiniteChunkWorld.SECTIONS][];
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
            boolean deep = MarshintineDeepStrata.isDeepSection(s);
            if (deep && c.deepGen.get(s) && !c.deepEdited.get(s)) continue;   // v0.1.18: untouched deep rock regenerates exactly
            byte[] src = c.sections[s];
            if (src == null) { if (deep && c.deepEdited.get(s)) copy[s] = new byte[4096]; continue; }   // a dug-out deep section stays dug out
            byte[] dst = src.clone();
            byte[] fl = c.fluid != null ? c.fluid[s] : null;
            if (fl != null) for (int i = 0; i < 4096; i++) if (dst[i] == MarshintineFluidEngine.WATER && fl[i] != 0) dst[i] = 0;
            boolean empty = true;
            for (int i = 0; i < 4096; i++) if (dst[i] != 0) { empty = false; break; }
            if (!empty || (deep && c.deepEdited.get(s))) copy[s] = dst;
        }
        return copy;
    }

    /** v0.1.9: the dimension whose regions are read and written (null = the Highlands; v0.1.174: worlds/<name>, see {@link MarshintineRealmLayout}). */
    public static volatile String dimension;

    /** v0.1.174: the current world's folder, worlds/&lt;name&gt;/, with its regions/, entities/, structures/ and stats/. */
    public static Path initWorldDirectories(String realmName, long seed) {
        Path root = MarshintineRealmStorage.getRealmFolder(realmName, seed);
        Path world = MarshintineRealmLayout.world(root, dimension);
        try {
            Files.createDirectories(MarshintineRealmLayout.regions(world));
            Files.createDirectories(world.resolve("structures"));
            Files.createDirectories(world.resolve("entities"));
            Files.createDirectories(world.resolve("stats"));
        } catch (Exception ignored) {}
        return world;
    }

    /** v0.1.174: realm.rbinbt, the realm's label (what was level.rbinbt). */
    static List<String> labelLines(String realmName, long seed, long savedAt) {
        List<String> l = new ArrayList<>(Arrays.asList(
            LEVEL_FORMAT_LINE,
            "layout=" + MarshintineRealmLayout.LAYOUT,
            "saveFormat=" + SAVE_FORMAT_VERSION,
            "gameVersion=" + MarshintineVersion.NUMBER,
            "realmName=" + (realmName == null ? "Highland Realm" : realmName),
            "seed=" + seed,
            "minY=" + InfiniteChunkWorld.MIN_Y,
            "maxY=" + InfiniteChunkWorld.MAX_Y,
            "seaLevel=" + InfiniteChunkWorld.SEA_LEVEL,
            "generator=HIGHLAND_VALLEY",
            "regionFormat=" + MarshintineRegionXli.EXT.substring(1),
            "renderDistance=" + MarshintineRenderTuning.renderDistance));
        if (savedAt > 0) l.add("lastPlayed=" + savedAt);
        return l;
    }

    /**
     * Snapshots modified chunks + metadata on the caller thread and writes the realm files on the
     * background save executor. Call MarshintineSaveManager.flush() when synchronous completion is required.
     */
    public static void saveFullRealm(
            String realmName,
            long seed,
            InfiniteChunkWorld world,
            double px, double py, double pz,
            float yaw, float pitch,
            int health, int food,
            int[] invIds, int[] invCounts) {
        final String rn = realmName;
        final int[] invIdsCopy = invIds != null ? invIds.clone() : null;
        final int[] invCountsCopy = invCounts != null ? invCounts.clone() : null;
        final int pipes = MarshintineItemPipeNetwork.NODES.size();
        final int villagers = MarshintineVillagerEntity.VILLAGERS.size();
        final int boats = MarshintineBoatEntity.BOATS.size();
        final int recipes = RecipeUnlockJournal.UNLOCKED.size();
        final long savedAt = System.currentTimeMillis();
        final List<ChunkSnapshot> chunks = new ArrayList<>();
        if (world != null) {
            for (InfiniteChunkWorld.Chunk c : world.chunks.values()) {
                if (!c.modified) continue;
                { byte[][] blk = copyChunkBlocks(c); ChunkSnapshot cs = new ChunkSnapshot(c.cx, c.cz, blk, copyChunkMeta(c)); cs.ext = copyChunkExt(c, blk); chunks.add(cs); }   // v0.1.170 + flattened ids
            }
        }
        if (world != null && world.stream != null)   /* v0.1.176: chunks that left the world and are still waiting for their write */
            for (ChunkSnapshot p : world.stream.pendingSnapshots()) if (!world.chunks.containsKey(InfiniteChunkWorld.key(p.cx, p.cz))) chunks.add(p);
        MarshintineSaveManager.submit(() -> saveFullRealmSnapshot(rn, seed, chunks, px, py, pz, yaw, pitch, health, food,
                invIdsCopy, invCountsCopy, pipes, villagers, boats, recipes, savedAt));
    }

    private static void saveFullRealmSnapshot(
            String realmName, long seed, List<ChunkSnapshot> chunks,
            double px, double py, double pz, float yaw, float pitch, int health, int food,
            int[] invIds, int[] invCounts, int pipes, int villagers, int boats, int recipes, long savedAt) {
        try {
            Path realmRoot = MarshintineRealmStorage.getRealmFolder(realmName, seed);
            if (MarshintineRealmLayout.needsUpgrade(realmRoot)) { System.err.println("[REGION] " + realmRoot.getFileName() + " has not been moved to the v0.1.174 layout yet; not saving over it"); return; }
            Path root = initWorldDirectories(realmName, seed);

            // 1. realm.rbinbt (v0.1.174; was level.rbinbt)
            writeAtomic(MarshintineRealmLayout.label(realmRoot), labelLines(realmName, seed, savedAt));

            // 2. Player state is written separately to player.dat (MarshintinePlayerData)

            // 3. data/world_structures.rbinbt
            writeAtomic(root.resolve("structures").resolve("world_structures.rbinbt"), Arrays.asList(
                "format=RBINBT_DATA_V2",
                "landmarks=mossy_cobble_dungeon,ruined_shrine,solitary_monolith",
                "pipes=" + pipes
            ));

            // 4. entities/entities.rbinbt
            writeAtomic(root.resolve("entities").resolve("entities.rbinbt"), Arrays.asList(
                "format=RBINBT_ENTITIES_V1",
                "villagers=" + villagers,
                "boats=" + boats
            ));

            // 5. stats/advancements.rbinbt
            writeAtomic(root.resolve("stats").resolve("advancements.rbinbt"), Arrays.asList(
                "format=RBINBT_STATS_V1",
                "unlockedRecipes=" + recipes
            ));

            // 6. regions/r.<rx>.<rz>.rbiregionxli (v0.1.174: chunks indexed, a checksum each, only changed regions written; see MarshintineRegionXli)
            if (!chunks.isEmpty()) {
                Map<String, List<ChunkSnapshot>> byRegion = new HashMap<>();
                for (ChunkSnapshot c : chunks) {
                    int rx = Math.floorDiv(c.cx, REGION_CHUNKS);
                    int rz = Math.floorDiv(c.cz, REGION_CHUNKS);
                    byRegion.computeIfAbsent("r." + rx + "." + rz, k -> new ArrayList<>()).add(c);
                }
                for (Map.Entry<String, List<ChunkSnapshot>> e : byRegion.entrySet()) {
                    try { MarshintineRegionXli.save(MarshintineRealmLayout.regions(root).resolve(e.getKey() + MarshintineRegionXli.EXT), e.getValue()); MarshintineChunkStream.written(e.getValue()); }   // v0.1.174; v0.1.176 written snapshots leave the stream's pending list
                    catch (Exception one) { System.err.println("[REGION] " + e.getKey() + " not saved this time: " + one.getMessage()); }   /* maintenance 2026-12-28: one region that can't be written (locked, newer) never stops the others */
                }
            }
        } catch (Exception ex) {
            System.err.println("[REGION] Save error: " + ex);
        }
    }

    /**
     * v0.1.176: opens a world's saved chunks for streaming. Nothing is read up front: a chunk is read from its
     * .rbiregionxli file when it is first asked for. Older region files left beside them (.rbiregionxlav / .rbiregionsxla,
     * which the layout upgrade normally converts) are still read whole, as before.
     */
    public static MarshintineChunkStream openRegions(String realmName, long seed, InfiniteChunkWorld world) {
        if (world == null) return null;
        Path regDir = MarshintineRealmLayout.regions(initWorldDirectories(realmName, seed));
        MarshintineChunkStream s = MarshintineChunkStream.attach(world, regDir);
        try {
            Set<String> modern = new HashSet<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(regDir, "r.*.*" + MarshintineRegionXli.EXT)) {
                for (Path p : stream) { String n = p.getFileName().toString(); modern.add(n.substring(0, n.length() - MarshintineRegionXli.EXT.length())); }
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(regDir, "r.*.*" + MarshintineRegionXlav.EXT)) {
                for (Path p : stream) { String n = p.getFileName().toString(), b = n.substring(0, n.length() - MarshintineRegionXlav.EXT.length()); if (!modern.contains(b) && MarshintineRegionXlav.read(p, world) >= 0) modern.add(b); }
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(regDir, "r.*.*" + XLA_EXT)) {
                for (Path p : stream) { String n = p.getFileName().toString(); if (!modern.contains(n.substring(0, n.length() - XLA_EXT.length()))) readXlaRegion(p, world); }
            }
        } catch (Exception e) {
            System.err.println("[REGION] opening regions: " + e);
        }
        return s;
    }

    /** Reads every saved chunk of a world at once (tools, tests and conversions; the game streams with {@link #openRegions}). */
    public static void loadRegionsIntoWorld(String realmName, long seed, InfiniteChunkWorld world) {
        if (world == null) return;
        try {
            Path regDir = MarshintineRealmLayout.regions(initWorldDirectories(realmName, seed));
            if (!Files.exists(regDir)) return;
            // v0.1.174: .rbiregionxli regions; an older file that somehow sits beside them loads only where no newer one exists
            // (the next save writes it as .rbiregionxli). Realms are converted as a whole by MarshintineRealmLayout.upgrade.
            Set<String> done = new HashSet<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(regDir, "r.*.*" + MarshintineRegionXli.EXT)) {
                for (Path p : stream) if (MarshintineRegionXli.read(p, world) >= 0) { String n = p.getFileName().toString(); done.add(n.substring(0, n.length() - MarshintineRegionXli.EXT.length())); }
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(regDir, "r.*.*" + MarshintineRegionXlav.EXT)) {
                for (Path p : stream) { String n = p.getFileName().toString(), b = n.substring(0, n.length() - MarshintineRegionXlav.EXT.length()); if (!done.contains(b) && MarshintineRegionXlav.read(p, world) >= 0) done.add(b); }
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(regDir, "r.*.*" + XLA_EXT)) {
                for (Path p : stream) { String n = p.getFileName().toString(); if (!done.contains(n.substring(0, n.length() - XLA_EXT.length()))) readXlaRegion(p, world); }
            }
        } catch (Exception e) {
            System.err.println("[REGION] load failed: " + e);
        }
    }

    // ---------------------------------------------------------------- RBI Regions XLA format

    public static final String XLA_EXT = ".rbiregionsxla", LEGACY_EXT = ".rbiregion";
    public static final int XLA_MAGIC = 0x52424958;   // "RBIX"
    /** v2 (Alpha 0.1.2): 64 sections covering Y -100..911. v1 files (Y 0..127) are legacy and refused. */
    /** v3 (Alpha v0.1.6) adds block states; v2 regions still load. */
    public static final int XLA_VERSION = 3;
    /** Whole-world save format. Bump whenever saved worlds stop being readable; older worlds are locked out. */
    public static final int SAVE_FORMAT_VERSION = 3;
    public static final String LEVEL_FORMAT_LINE = "format=RBINBT_LEVEL_V3";

    /**
     * Marks a world folder as current-format right away (before its first full save). v0.1.174: an older realm is
     * first moved to the new layout ({@link MarshintineRealmLayout#upgrade}, after a full backup). Returns the
     * upgrade's log line, or null.
     */
    public static String ensureLevelFile(String realmName, long seed) {
        String note = null;
        try {
            Path root = MarshintineRealmStorage.getRealmFolder(realmName, seed);
            MarshintineRealmLayout.Report r = MarshintineRealmLayout.upgrade(root);
            if (r != null) { note = r.line(); System.out.println("[REALMS] " + realmName + ": " + note); }
            Path label = MarshintineRealmLayout.label(root);
            if (!Files.exists(label)) writeAtomic(label, labelLines(realmName, seed, 0));
        } catch (Exception e) {
            note = "could not move the realm to the new layout (" + e.getMessage() + "); it was left as it was";
            System.err.println("[REALMS] " + realmName + ": " + note);
        }
        return note;
    }

    /**
     * True when a realm folder holds a world saved by an older version (Y 0..127 terrain, byte inventories).
     * Such worlds cannot be opened by this version and are never converted; their files are left untouched.
     */
    /**
     * v0.1.32: writes a small text file all at once: a temp file beside it, then a move over the old one. A crash in
     * the middle leaves the old file whole, never an empty one (an empty level file used to make a realm look legacy).
     */
    public static void writeAtomic(Path file, List<String> lines) throws java.io.IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        try { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
        catch (java.io.IOException atomicUnsupported) { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
    }

    /** v0.1.158: writeAtomic for bytes (a temp file beside it, then a move over the old one). */
    public static void writeAtomicBytes(Path file, byte[] data) throws java.io.IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, data);
        try { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
        catch (java.io.IOException atomicUnsupported) { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
    }

    /** True when the realm's region folder holds region files in today's format (v0.1.18 and later). */
    static boolean hasModernRegions(Path root) {
        Path reg = root.resolve("region");
        if (Files.isDirectory(reg)) try (DirectoryStream<Path> st = Files.newDirectoryStream(reg, "*" + MarshintineRegionXlav.EXT)) { if (st.iterator().hasNext()) return true; } catch (Exception ignored) { }
        Path now = MarshintineRealmLayout.regions(MarshintineRealmLayout.world(root, null));   /* v0.1.174 */
        if (Files.isDirectory(now)) try (DirectoryStream<Path> st = Files.newDirectoryStream(now, "*" + MarshintineRegionXli.EXT)) { if (st.iterator().hasNext()) return true; } catch (Exception ignored) { }
        return false;
    }

    public static boolean isLegacyRealm(String realmName, long seed) {
        try {
            Path root = MarshintineRealmStorage.getRealmFolder(realmName, seed);
            Path level = Files.isRegularFile(MarshintineRealmLayout.label(root)) ? MarshintineRealmLayout.label(root) : root.resolve(MarshintineRealmLayout.OLD_LABEL);   /* v0.1.174 realm.rbinbt */
            if (Files.isRegularFile(level)) {
                for (String line : Files.readAllLines(level, StandardCharsets.UTF_8)) if (line.trim().equals(LEVEL_FORMAT_LINE)) return false;
                // v0.1.32: a damaged or empty level file next to modern regions is a current realm with a broken label:
                // repair the label instead of locking the player out of their world
                if (hasModernRegions(root)) {
                    System.out.println("[REALMS] level.rbinbt of " + realmName + " was damaged; rewriting it");
                    if (level.getFileName().toString().equals(MarshintineRealmLayout.LABEL)) writeAtomic(level, labelLines(realmName, seed, 0));
                    else writeAtomic(level, Arrays.asList(LEVEL_FORMAT_LINE, "saveFormat=" + SAVE_FORMAT_VERSION, "gameVersion=" + MarshintineVersion.NUMBER, "realmName=" + realmName, "seed=" + seed));
                    return false;
                }
                return true;
            }
            // No level file: legacy only if older save data is present
            Path reg = root.resolve("region");
            if (Files.isDirectory(reg)) try (DirectoryStream<Path> st = Files.newDirectoryStream(reg)) { if (st.iterator().hasNext()) return true; }
            return Files.exists(root.resolve("realm.dat")) || Files.exists(root.resolve("playerdata").resolve("local_player.rbinbt"));
        } catch (Exception e) {
            return false;
        }
    }
    public static final int REGION_CHUNKS = 32;       // 32 x 32 chunks per region file
    public static final int SECTION = 16;             // vertical section height

    /**
     * .rbiregionsxla v2 layout (GZIP stream, big-endian):
     *   int magic "RBIX", int version (2), int chunkWidth (16), int minY (-100), int maxY (912),
     *   int sectionHeight (16), int chunkCount
     *   per chunk: int cx, int cz, long sectionMask (bit s set = section s stored; section s starts at minY + 16 s),
     *              for each stored section: 4096 block ids, index (y & 15) * 256 + x * 16 + z, unsigned
     *   v3 (Alpha v0.1.6) only: after a chunk's sections, long stateMask and for each set bit 4096 state bytes
     *   trailer: long CRC32 of everything above
     * Empty (all-air) sections are skipped and files are written to a temporary name then moved into place,
     * so a crash can never leave a half-written region.
     */
    public static void writeXlaRegion(Path path, List<ChunkSnapshot> chunks) throws IOException {
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        CRC32 crc = new CRC32();
        try (DataOutputStream dos = new DataOutputStream(new GZIPOutputStream(new CheckedOutputStream(Files.newOutputStream(tmp), new CRC32()) {}))) {
            DataOutputStream body = new DataOutputStream(new CheckedOutputStream(dos, crc));
            body.writeInt(XLA_MAGIC); body.writeInt(XLA_VERSION);
            // v0.1.18: the legacy layout only covers the old 64 sections (Y -100..923); kept for tools, tests and downgrades
            int s0 = InfiniteChunkWorld.sectionOf(InfiniteChunkWorld.BASE_MIN_Y);
            body.writeInt(16); body.writeInt(InfiniteChunkWorld.BASE_MIN_Y); body.writeInt(InfiniteChunkWorld.BASE_MIN_Y + 1012);
            body.writeInt(SECTION); body.writeInt(chunks.size());
            for (ChunkSnapshot c : chunks) {
                body.writeInt(c.cx); body.writeInt(c.cz);
                long mask = 0L;
                for (int s = 0; s < 64; s++) if (c.sections[s0 + s] != null) mask |= 1L << s;
                body.writeLong(mask);
                for (int s = 0; s < 64; s++) if (c.sections[s0 + s] != null) body.write(c.sections[s0 + s], 0, 4096);
                long mm = 0L;
                if (c.meta != null) for (int s = 0; s < 64; s++) if (c.meta[s0 + s] != null) mm |= 1L << s;
                body.writeLong(mm);
                if (c.meta != null) for (int s = 0; s < 64; s++) if (c.meta[s0 + s] != null) body.write(c.meta[s0 + s], 0, 4096);
            }
            body.flush();
            dos.writeLong(crc.getValue());
        }
        try {
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * v0.1.18 migration: a chunk from an older world sat on a bedrock floor at its bottom (Y -100 .. -97). The world
     * now carries on down to -2300, so that floor becomes Highland Slate and the deep strata open up beneath it.
     */
    static void openOldFloor(InfiniteChunkWorld.Chunk c, int oldMinY) {
        if (oldMinY <= InfiniteChunkWorld.FLOOR_Y) return;
        int si = MarshintineRegionXlav.sectionFor(oldMinY);
        if (si < 0 || c.sections[si] == null) return;
        byte[] sec = c.sections[si];
        for (int i = 0; i < 4 * 256; i++) if (sec[i] == (byte) 170) sec[i] = 3;
    }

    /** Loads one .rbiregionsxla file into the world. Returns the chunk count, or -1 if the file is damaged. */
    public static int readXlaRegion(Path path, InfiniteChunkWorld world) {
        try {
            byte[] all;
            try (InputStream in = new GZIPInputStream(Files.newInputStream(path))) { all = in.readAllBytes(); }
            if (all.length < 8 + 24) throw new IOException("truncated");
            CRC32 crc = new CRC32(); crc.update(all, 0, all.length - 8);
            DataInputStream tail = new DataInputStream(new ByteArrayInputStream(all, all.length - 8, 8));
            if (tail.readLong() != crc.getValue()) throw new IOException("checksum mismatch");
            DataInputStream dis = new DataInputStream(new ByteArrayInputStream(all, 0, all.length - 8));
            if (dis.readInt() != XLA_MAGIC) throw new IOException("not an RBIX region");
            int version = dis.readInt();
            if (version != XLA_VERSION && version != 2) throw new IOException("region format v" + version + " is not supported by Alpha " + MarshintineVersion.NUMBER);
            int width = dis.readInt(), minY = dis.readInt(), maxY = dis.readInt(), section = dis.readInt(), count = dis.readInt();
            if (width != 16 || section != SECTION || Math.floorMod(minY - InfiniteChunkWorld.MIN_Y, SECTION) != 0)
                throw new IOException("unsupported layout");   // v0.1.18: any section-aligned height migrates by absolute Y
            for (int i = 0; i < count; i++) {
                int cx = dis.readInt(), cz = dis.readInt();
                long mask = dis.readLong();
                // The saved chunk replaces generated terrain entirely (missing sections are air)
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
                for (int s = 0; s < 64; s++) {
                    if ((mask & (1L << s)) == 0) continue;
                    byte[] sec = new byte[4096];
                    dis.readFully(sec);
                    int t = MarshintineRegionXlav.sectionFor(minY + s * SECTION);
                    if (t >= 0) c.sections[t] = sec;
                }
                if (version >= 3) {
                    long mm = dis.readLong();
                    for (int s = 0; s < 64; s++) {
                        if ((mm & (1L << s)) == 0) continue;
                        byte[] sec = new byte[4096];
                        dis.readFully(sec);
                        int t = MarshintineRegionXlav.sectionFor(minY + s * SECTION);
                        if (t < 0) continue;
                        if (c.meta == null) c.meta = new byte[InfiniteChunkWorld.SECTIONS][];
                        c.meta[t] = sec;
                    }
                }
                openOldFloor(c, minY);
                world.chunks.put(InfiniteChunkWorld.key(cx, cz), c);
                c.dirty = true;
                c.modified = true;
            }
            return count;
        } catch (Exception e) {
            System.err.println("[REGION] skipped damaged region " + path.getFileName() + ": " + e.getMessage());
            return -1;
        }
    }
}
