package xyz.etworks.marshintine;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * .rbiregionxli - RBI Regions XL Indexed (Alpha v0.1.174): one region of 32 x 32 chunks, each chunk on its own.
 *
 * <pre>
 * file    = header | index | payload | int crc32(header | index)                     big-endian throughout
 * header  = "RBIXLI01" (8 ASCII bytes) | int version (1) | int minY | int maxY | int chunkCount (0..1024)
 * index   = chunkCount x { short slot (0..1023: (cz &amp; 31) * 32 + (cx &amp; 31)) | int offset | int length
 *                         | int crc32(blob) | long savedAt (ms) }        offsets count from the start of payload
 * payload = blob*, each a raw-deflated chunk:
 * chunk   = int cx | int cz | short blockSections | blockSection* | short stateSections | stateSection*
 * blockSection = int baseY | short paletteSize | int palette[paletteSize] | byte bits | long packed[...]
 *                (as in .rbiregionxlav, but the palette holds each block's own id: a flattened id, an unstated block's
 *                own id (Basalt is 349, see {@link MarshintineUnstated}), or a legacy id)
 * stateSection = int baseY | byte[4096] states  (an unstated block's state is its state within the block)
 * </pre>
 *
 * <p>What it fixes over .rbiregionxlav:</p>
 * <ul>
 *   <li><b>Every chunk has its own checksum.</b> A damaged chunk is skipped and reported; the other 1,023 still load.
 *       (In .rbiregionxlav one bad byte lost the whole region.)</li>
 *   <li><b>A save writes only what changed.</b> Each chunk is encoded and compared with the checksum already on
 *       disk: a region whose chunks are all unchanged is not written at all, and unchanged chunks are copied across
 *       as they are, never decoded.</li>
 *   <li><b>Blocks are stored by their own ids</b>, so a region needs no block's host state to be read.</li>
 *   <li>Chunks can be found without reading the rest of the file, ready for chunks that stream in and out.</li>
 * </ul>
 * Sections are addressed by absolute Y, as before, so a world saved at one height loads into another. Files are
 * written to a temporary name, flushed and moved into place.
 */
public final class MarshintineRegionXli {
    private MarshintineRegionXli() {}

    public static final String EXT = ".rbiregionxli";
    public static final byte[] MAGIC = {'R', 'B', 'I', 'X', 'L', 'I', '0', '1'};
    public static final int VERSION = 1;
    public static final int SLOTS = 32 * 32;

    /** Chunks skipped while reading because their checksum or contents were bad (reported in the log). */
    public static volatile int damagedChunks;
    /** Regions written and left alone by the last saves (tests and the log). */
    public static volatile int written, unchanged;

    /** One chunk's place in a region file. */
    public record Entry(int slot, byte[] blob, int crc, long savedAt) {}

    public static int slotOf(int cx, int cz) { return (Math.floorMod(cz, 32) << 5) | Math.floorMod(cx, 32); }

    public static String fileName(int rx, int rz) { return "r." + rx + "." + rz + EXT; }

    // ------------------------------------------------------------------------------------------------ chunks

    /** Encodes one chunk as a deflated blob. */
    public static byte[] encode(MarshintineRegionStorage.ChunkSnapshot c) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream(1 << 14);
        DataOutputStream out = new DataOutputStream(raw);
        out.writeInt(c.cx); out.writeInt(c.cz);
        int n = 0; for (byte[] s : c.sections) if (s != null) n++;
        // states are rewritten for unstated blocks (their state within the block), so work them out per section first
        byte[][] states = new byte[c.sections.length][];
        if (c.meta != null) for (int s = 0; s < c.meta.length; s++) if (c.meta[s] != null) states[s] = c.meta[s].clone();
        out.writeShort(n);
        for (int s = 0; s < c.sections.length; s++) {
            byte[] blocks = c.sections[s];
            if (blocks == null) continue;
            short[] ext = c.ext == null ? null : c.ext[s];
            byte[] st = states[s];
            int[] ids = new int[4096];
            for (int i = 0; i < 4096; i++) {
                int e = ext == null ? 0 : ext[i] & 0xFFFF;
                if (e != 0) { ids[i] = e; continue; }
                int b = blocks[i] & 0xFF, m = st == null ? 0 : st[i] & 0xFF;
                int own = m == 0 ? 0 : MarshintineUnstated.idOf(b, m);
                if (own != 0) { ids[i] = own; st[i] = (byte) (m - MarshintineUnstated.get(own).base()); }
                else ids[i] = b;
            }
            writeIds(out, InfiniteChunkWorld.sectionBaseY(s), ids);
        }
        int m = 0;
        for (byte[] st : states) if (st != null && any(st)) m++;
        out.writeShort(m);
        for (int s = 0; s < states.length; s++) if (states[s] != null && any(states[s])) { out.writeInt(InfiniteChunkWorld.sectionBaseY(s)); out.write(states[s], 0, 4096); }
        out.flush();
        Deflater d = new Deflater(Deflater.BEST_SPEED, true);
        try {
            d.setInput(raw.toByteArray()); d.finish();
            ByteArrayOutputStream z = new ByteArrayOutputStream(raw.size() / 3 + 64);
            byte[] buf = new byte[1 << 14];
            while (!d.finished()) { int k = d.deflate(buf); z.write(buf, 0, k); }
            return z.toByteArray();
        } finally { d.end(); }
    }

    private static boolean any(byte[] a) { for (byte b : a) if (b != 0) return true; return false; }

    private static void writeIds(DataOutputStream out, int baseY, int[] ids) throws IOException {
        Map<Integer, Integer> index = new HashMap<>();
        int[] palette = new int[4096]; int size = 0;
        int[] slot = new int[4096];
        for (int i = 0; i < 4096; i++) {
            Integer at = index.get(ids[i]);
            if (at == null) { at = size; index.put(ids[i], at); palette[size++] = ids[i]; }
            slot[i] = at;
        }
        out.writeInt(baseY); out.writeShort(size);
        for (int i = 0; i < size; i++) out.writeInt(palette[i]);
        int bits = MarshintineRegionXlav.bitsFor(size);
        out.writeByte(bits);
        if (bits == 0) return;
        int per = 64 / bits;
        long[] packed = new long[(4096 + per - 1) / per];
        for (int i = 0; i < 4096; i++) packed[i / per] |= (long) slot[i] << ((i % per) * bits);
        for (long l : packed) out.writeLong(l);
    }

    /** Decodes one blob into a chunk. Throws on anything malformed. */
    public static InfiniteChunkWorld.Chunk decode(byte[] blob) throws IOException {
        byte[] raw;
        Inflater inf = new Inflater(true);
        try {
            inf.setInput(blob);
            ByteArrayOutputStream o = new ByteArrayOutputStream(blob.length * 4 + 64);
            byte[] buf = new byte[1 << 14];
            while (!inf.finished()) {
                int k = inf.inflate(buf);
                if (k == 0 && (inf.needsInput() || inf.needsDictionary())) throw new IOException("truncated chunk");
                o.write(buf, 0, k);
                if (o.size() > 64 << 20) throw new IOException("chunk too large");
            }
            raw = o.toByteArray();
        } catch (DataFormatException e) { throw new IOException("bad chunk data: " + e.getMessage()); }
        finally { inf.end(); }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
        int cx = in.readInt(), cz = in.readInt();
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
        int n = in.readUnsignedShort();
        int[][] idsBySection = new int[InfiniteChunkWorld.SECTIONS][];
        for (int i = 0; i < n; i++) {
            int baseY = in.readInt();
            int[] ids = MarshintineRegionXlav.readBlockIds(in);
            int s = MarshintineRegionXlav.sectionFor(baseY);
            if (s < 0) { MarshintineRegionXlav.outOfRange++; System.err.println("[REGION] section at Y " + baseY + " of chunk " + cx + "," + cz + " is outside this version's world height"); continue; }
            idsBySection[s] = ids;
        }
        int m = in.readUnsignedShort();
        for (int i = 0; i < m; i++) {
            int baseY = in.readInt(); byte[] st = new byte[4096]; in.readFully(st);
            int s = MarshintineRegionXlav.sectionFor(baseY);
            if (s < 0) continue;
            if (c.meta == null) c.meta = new byte[InfiniteChunkWorld.SECTIONS][];
            c.meta[s] = st;
        }
        for (int s = 0; s < idsBySection.length; s++) {
            int[] ids = idsBySection[s];
            if (ids == null) continue;
            byte[] sec = new byte[4096];
            short[] ext = null;
            byte[] st = c.meta == null ? null : c.meta[s];
            for (int q = 0; q < 4096; q++) {
                int id = ids[q];
                if (id <= 255) { sec[q] = (byte) id; continue; }
                id = MarshintineBlockPalette.remapped(id);
                MarshintineUnstated.Variant u = MarshintineUnstated.get(id);
                if (u != null) {   // an unstated block: its host, in its own state
                    int inner = st == null ? 0 : st[q] & 0xFF;
                    if (st == null) { if (c.meta == null) c.meta = new byte[InfiniteChunkWorld.SECTIONS][]; st = c.meta[s] = new byte[4096]; }
                    sec[q] = (byte) u.host();
                    st[q] = (byte) MarshintineUnstated.resolve(id, inner)[1];
                    continue;
                }
                if (ext == null) ext = new short[4096];
                ext[q] = (short) id; sec[q] = (byte) MarshintineFlatBlocks.carrier(id);
            }
            if (ext != null) { if (c.ext == null) c.ext = new short[InfiniteChunkWorld.SECTIONS][]; c.ext[s] = ext; }
            c.sections[s] = sec;
            if (MarshintineDeepStrata.isDeepSection(s)) { c.deepGen.set(s); c.deepEdited.set(s); }
        }
        c.dirty = true; c.modified = true;
        return c;
    }

    // ------------------------------------------------------------------------------------------------ files

    /** The entries of a region file by slot, or null when it is missing, damaged or not this format. */
    public static Map<Integer, Entry> readIndex(Path path) {
        if (path == null || !Files.isRegularFile(path)) return null;
        try {
            return indexOf(Files.readAllBytes(path), path, new int[1]);
        } catch (Exception e) {
            System.err.println("[REGION] skipped damaged region " + path.getFileName() + ": " + e.getMessage());
            return null;
        }
    }

    /** Maintenance 2026-12-28: a region written by a newer version. Never written over. */
    public static final class NewerRegionException extends IOException {
        NewerRegionException(String m) { super(m); }
    }

    /**
     * The entries of a region file's bytes by slot. Throws {@link NewerRegionException} for a newer format and
     * IOException for a damaged file; {@code skipped[0]} counts entries that pointed outside the file.
     */
    static Map<Integer, Entry> indexOf(byte[] all, Path path, int[] skipped) throws IOException {
        {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(all));
            byte[] magic = new byte[8]; in.readFully(magic);
            if (!Arrays.equals(magic, MAGIC)) throw new IOException("not an RBIXLI01 region");
            int version = in.readInt();
            if (version > VERSION) throw new NewerRegionException("region format v" + version + " is newer than Alpha " + MarshintineVersion.NUMBER);
            if (version != VERSION) throw new IOException("bad region format v" + version);
            in.readInt(); in.readInt();
            int count = in.readInt();
            if (count < 0 || count > SLOTS) throw new IOException("bad chunk count " + count);
            int headLen = 8 + 4 * 4 + count * (2 + 4 + 4 + 4 + 8);
            if (all.length < headLen + 4) throw new IOException("truncated index");
            CRC32 crc = new CRC32(); crc.update(all, 0, headLen);
            int want = ((all[all.length - 4] & 0xFF) << 24) | ((all[all.length - 3] & 0xFF) << 16) | ((all[all.length - 2] & 0xFF) << 8) | (all[all.length - 1] & 0xFF);
            if ((int) crc.getValue() != want) throw new IOException("index checksum mismatch");
            int payloadStart = headLen, payloadEnd = all.length - 4;
            Map<Integer, Entry> out = new TreeMap<>();
            for (int i = 0; i < count; i++) {
                int slot = in.readUnsignedShort(), off = in.readInt(), len = in.readInt(), c = in.readInt();
                long at = in.readLong();
                if (slot >= SLOTS || off < 0 || len < 0 || payloadStart + (long) off + len > payloadEnd) { damagedChunks++; skipped[0]++; System.err.println("[REGION] " + path.getFileName() + ": chunk slot " + slot + " points outside the file"); continue; }
                byte[] blob = Arrays.copyOfRange(all, payloadStart + off, payloadStart + off + len);
                out.put(slot, new Entry(slot, blob, c, at));
            }
            return out;
        }
    }

    /**
     * Maintenance 2026-12-28: the region already on disk, for {@link #save}. Null when there is none. A file that
     * can't be read right now (locked by a sync tool or antivirus) or was written by a newer version throws, so
     * nothing is written over it. A damaged file is kept beside the region as {@code .damaged} (a copy, if only some
     * entries were lost) before the save replaces it.
     */
    static Map<Integer, Entry> existing(Path path) throws IOException {
        if (!Files.exists(path)) return null;
        byte[] all = Files.readAllBytes(path);   // an I/O error propagates: this save skips the region, the next one retries
        int[] skipped = new int[1];
        Map<Integer, Entry> have;
        try { have = indexOf(all, path, skipped); }
        catch (NewerRegionException e) { throw new NewerRegionException(path.getFileName() + ": " + e.getMessage() + "; not writing over it"); }
        catch (IOException | RuntimeException damaged) { keepAside(path, all, damaged.getMessage()); return null; }
        if (skipped[0] > 0) keepAside(path, all, skipped[0] + " chunk entries outside the file");
        return have;
    }

    /** Copies a region's bytes to a free {@code <name>.damaged[N]} beside it. */
    static Path keepAside(Path path, byte[] all, String why) throws IOException {
        Path aside = path.resolveSibling(path.getFileName() + ".damaged");
        for (int i = 2; Files.exists(aside); i++) aside = path.resolveSibling(path.getFileName() + ".damaged" + i);
        Files.write(aside, all, StandardOpenOption.CREATE_NEW);
        System.err.println("[REGION] " + path.getFileName() + " was damaged (" + why + "); kept as " + aside.getFileName() + " before saving");
        return aside;
    }

    /** Every chunk of a region that reads back whole; a damaged chunk is reported and skipped. Null if the file is unusable. */
    public static List<InfiniteChunkWorld.Chunk> parse(Path path) {
        Map<Integer, Entry> idx = readIndex(path);
        if (idx == null) return null;
        List<InfiniteChunkWorld.Chunk> out = new ArrayList<>(idx.size());
        for (Entry e : idx.values()) {
            CRC32 crc = new CRC32(); crc.update(e.blob);
            if ((int) crc.getValue() != e.crc) { damagedChunks++; System.err.println("[REGION] " + path.getFileName() + ": chunk slot " + e.slot + " failed its checksum and was skipped"); continue; }
            try { out.add(decode(e.blob)); }
            catch (Exception ex) { damagedChunks++; System.err.println("[REGION] " + path.getFileName() + ": chunk slot " + e.slot + " could not be read (" + ex.getMessage() + ") and was skipped"); }
        }
        return out;
    }

    /** Loads one region into the world. Returns the chunk count, or -1 if the file is unusable. */
    public static int read(Path path, InfiniteChunkWorld world) {
        List<InfiniteChunkWorld.Chunk> got = parse(path);
        if (got == null) return -1;
        for (InfiniteChunkWorld.Chunk c : got) world.chunks.put(InfiniteChunkWorld.key(c.cx, c.cz), c);
        return got.size();
    }

    /**
     * Saves chunks into a region file, keeping the chunks already in it that weren't given. Each given chunk is
     * encoded and compared with the one on disk; when nothing differs the file is left untouched. Returns true when
     * the file was written.
     */
    public static synchronized boolean save(Path path, List<MarshintineRegionStorage.ChunkSnapshot> chunks) throws IOException {
        Map<Integer, Entry> have = existing(path);   /* maintenance 2026-12-28: never readIndex here (null for a locked, newer or damaged file wiped the region's other chunks) */
        Map<Integer, Entry> next = have == null ? new TreeMap<>() : new TreeMap<>(have);
        boolean changed = have == null && !chunks.isEmpty();
        long now = System.currentTimeMillis();
        for (MarshintineRegionStorage.ChunkSnapshot c : chunks) {
            byte[] blob = encode(c);
            CRC32 crc = new CRC32(); crc.update(blob);
            int slot = slotOf(c.cx, c.cz);
            Entry old = next.get(slot);
            if (old != null && old.crc == (int) crc.getValue() && Arrays.equals(old.blob, blob)) continue;
            next.put(slot, new Entry(slot, blob, (int) crc.getValue(), now));
            changed = true;
        }
        if (!changed) { unchanged++; return false; }
        writeEntries(path, next.values());
        written++;
        return true;
    }

    /** Writes a whole region from scratch (conversions). */
    public static void writeAll(Path path, List<MarshintineRegionStorage.ChunkSnapshot> chunks) throws IOException {
        Map<Integer, Entry> m = new TreeMap<>();
        long now = System.currentTimeMillis();
        for (MarshintineRegionStorage.ChunkSnapshot c : chunks) {
            byte[] blob = encode(c);
            CRC32 crc = new CRC32(); crc.update(blob);
            m.put(slotOf(c.cx, c.cz), new Entry(slotOf(c.cx, c.cz), blob, (int) crc.getValue(), now));
        }
        writeEntries(path, m.values());
    }

    static void writeEntries(Path path, Collection<Entry> entries) throws IOException {
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        DataOutputStream h = new DataOutputStream(head);
        h.write(MAGIC); h.writeInt(VERSION);
        h.writeInt(InfiniteChunkWorld.MIN_Y); h.writeInt(InfiniteChunkWorld.MAX_Y);
        h.writeInt(entries.size());
        int off = 0;
        for (Entry e : entries) {
            h.writeShort(e.slot); h.writeInt(off); h.writeInt(e.blob.length); h.writeInt(e.crc); h.writeLong(e.savedAt);
            off += e.blob.length;
        }
        h.flush();
        byte[] hb = head.toByteArray();
        CRC32 crc = new CRC32(); crc.update(hb);
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(tmp.toFile());
             DataOutputStream d = new DataOutputStream(new BufferedOutputStream(fos, 1 << 16))) {
            d.write(hb);
            for (Entry e : entries) d.write(e.blob);
            d.writeInt((int) crc.getValue());
            d.flush();
            fos.getChannel().force(true);
        }
        try { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException e) { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING); }
        MarshintineChunkStream.regionWritten(path);   /* v0.1.176: streamed worlds read the new file next time */
    }

    /** A chunk as a snapshot, for re-saving chunks read from another file (conversions). */
    public static MarshintineRegionStorage.ChunkSnapshot snapshotOf(InfiniteChunkWorld.Chunk c) {
        MarshintineRegionStorage.ChunkSnapshot cs = new MarshintineRegionStorage.ChunkSnapshot(c.cx, c.cz, c.sections, c.meta);
        cs.ext = c.ext;
        return cs;
    }
}
