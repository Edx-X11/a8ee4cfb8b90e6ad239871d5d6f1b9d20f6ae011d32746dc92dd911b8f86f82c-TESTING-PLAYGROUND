package xyz.etworks.marshintine;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * .rbiregionxlav - RBI Regions XLA Vertical (Alpha v0.1.18): the sparse, height-independent region format.
 *
 * <pre>
 * file   = GZIP( body | int crc32(body) )                       big-endian throughout
 * body   = "RBIXLAV1" (8 ASCII bytes) | int version (1) | int minY | int maxY | int sectionCount | int chunkCount | chunk*
 * chunk  = int cx | int cz | short blockSections | blockSection* | short stateSections | stateSection*
 * blockSection = int baseY (absolute world Y of the section's bottom, a multiple of 16 from minY)
 *              | short paletteSize (1..4096) | int palette[paletteSize] (block ids 0..65535: v0.1.170 saves flattened ids here)
 *              | byte bits (0 when the palette has one entry) | long packed[ceil(4096 * bits / 64)]
 *                (index (y &amp; 15) * 256 + x * 16 + z, entries never straddle two longs)
 * stateSection = int baseY | byte[4096] states
 * </pre>
 *
 * Sections are addressed by absolute Y, so a world saved with one height range loads into another (the range only
 * ever grows; a section outside it is reported, not silently lost). All-air sections are
 * skipped. Files are written to a temporary name, flushed to disk and moved into place, so a crash can never leave a
 * half-written region. Older .rbiregionsxla files are read once (migration) and left untouched on disk.
 */
public final class MarshintineRegionXlav {
    public static final String EXT = ".rbiregionxlav";
    public static final byte[] MAGIC = {'R', 'B', 'I', 'X', 'L', 'A', 'V', '1'};
    public static final int VERSION = 1;

    /** Sections read from disk that fell outside the world's current height (reported in the log). */
    public static int outOfRange;

    private MarshintineRegionXlav() {}

    // ------------------------------------------------------------------------------------------------ write

    public static void write(Path path, List<MarshintineRegionStorage.ChunkSnapshot> chunks) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream(1 << 16);
        DataOutputStream out = new DataOutputStream(raw);
        out.write(MAGIC); out.writeInt(VERSION);
        out.writeInt(InfiniteChunkWorld.MIN_Y); out.writeInt(InfiniteChunkWorld.MAX_Y); out.writeInt(InfiniteChunkWorld.SECTIONS);
        out.writeInt(chunks.size());
        for (MarshintineRegionStorage.ChunkSnapshot c : chunks) {
            out.writeInt(c.cx); out.writeInt(c.cz);
            int n = 0; for (byte[] s : c.sections) if (s != null) n++;
            out.writeShort(n);
            for (int s = 0; s < c.sections.length; s++) if (c.sections[s] != null) writeBlocks(out, InfiniteChunkWorld.sectionBaseY(s), c.sections[s], c.ext == null ? null : c.ext[s]);
            int m = 0; if (c.meta != null) for (byte[] s : c.meta) if (s != null) m++;
            out.writeShort(m);
            if (c.meta != null) for (int s = 0; s < c.meta.length; s++) if (c.meta[s] != null) { out.writeInt(InfiniteChunkWorld.sectionBaseY(s)); out.write(c.meta[s], 0, 4096); }
        }
        out.flush();
        byte[] body = raw.toByteArray();
        CRC32 crc = new CRC32(); crc.update(body);
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(tmp.toFile());
             GZIPOutputStream gz = new GZIPOutputStream(new BufferedOutputStream(fos, 1 << 16));
             DataOutputStream d = new DataOutputStream(gz)) {
            d.write(body); d.writeInt((int) crc.getValue());
            d.flush(); gz.finish(); gz.flush();
            fos.getChannel().force(true);
        }
        try { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException e) { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING); }
    }

    static void writeBlocks(DataOutputStream out, int baseY, byte[] blocks) throws IOException { writeBlocks(out, baseY, blocks, null); }

    /**
     * v0.1.170: a section's palette holds full block ids, so a flattened block (above 255) is saved as itself and its
     * carrier byte is never written. The format always allowed int ids; builds before v0.1.170 refuse such a region
     * ("needs a newer build") instead of misreading it.
     */
    static void writeBlocks(DataOutputStream out, int baseY, byte[] blocks, short[] ext) throws IOException {
        int[] ids = new int[4096];
        for (int i = 0; i < 4096; i++) { int e = ext == null ? 0 : ext[i] & 0xFFFF; ids[i] = e != 0 ? e : blocks[i] & 0xFF; }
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
        int bits = bitsFor(size);
        out.writeByte(bits);
        if (bits == 0) return;
        int per = 64 / bits;
        long[] packed = new long[(4096 + per - 1) / per];
        for (int i = 0; i < 4096; i++) packed[i / per] |= (long) slot[i] << ((i % per) * bits);
        for (long l : packed) out.writeLong(l);
    }

    /** Bits needed per entry for a palette of the given size (0 for a single entry). */
    public static int bitsFor(int size) { return size <= 1 ? 0 : 32 - Integer.numberOfLeadingZeros(size - 1); }

    // ------------------------------------------------------------------------------------------------ read

    /** Loads one region into the world. Returns the chunk count, or -1 if the file is damaged or not this format. */
    public static int read(Path path, InfiniteChunkWorld world) {
        List<InfiniteChunkWorld.Chunk> got = parse(path);
        if (got == null) return -1;
        for (InfiniteChunkWorld.Chunk c : got) world.chunks.put(InfiniteChunkWorld.key(c.cx, c.cz), c);
        return got.size();
    }

    /** v0.1.170: the chunks of one region file, or null if it is damaged or not this format. */
    public static List<InfiniteChunkWorld.Chunk> parse(Path path) {
        List<InfiniteChunkWorld.Chunk> got = new ArrayList<>();
        try {
            byte[] all;
            try (InputStream in = new GZIPInputStream(new BufferedInputStream(Files.newInputStream(path), 1 << 16))) { all = in.readAllBytes(); }
            if (all.length < MAGIC.length + 4) throw new IOException("too short");
            int bodyLen = all.length - 4;
            CRC32 crc = new CRC32(); crc.update(all, 0, bodyLen);
            int want = ((all[bodyLen] & 0xFF) << 24) | ((all[bodyLen + 1] & 0xFF) << 16) | ((all[bodyLen + 2] & 0xFF) << 8) | (all[bodyLen + 3] & 0xFF);
            if ((int) crc.getValue() != want) throw new IOException("checksum mismatch");
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(all, 0, bodyLen));
            byte[] magic = new byte[8]; in.readFully(magic);
            if (!Arrays.equals(magic, MAGIC)) throw new IOException("not an RBIXLAV1 region");
            int version = in.readInt();
            if (version != VERSION) throw new IOException("region format v" + version + " is newer than Alpha " + MarshintineVersion.NUMBER);
            in.readInt(); in.readInt(); in.readInt();   // minY, maxY, section count when saved (sections carry absolute Y)
            int count = in.readInt();
            int kept = 0;
            for (int k = 0; k < count; k++) {
                int cx = in.readInt(), cz = in.readInt();
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
                int n = in.readUnsignedShort();
                for (int i = 0; i < n; i++) {
                    int baseY = in.readInt();
                    int[] full = readBlockIds(in);
                    byte[] sec = new byte[4096];
                    short[] ext = null;
                    for (int q = 0; q < 4096; q++) {   // v0.1.170: flattened ids keep their carrier in the byte, the id beside it
                        int id = full[q];
                        if (id <= 255) { sec[q] = (byte) id; continue; }
                        id = MarshintineBlockPalette.remapped(id);
                        if (ext == null) ext = new short[4096];
                        ext[q] = (short) id; sec[q] = (byte) MarshintineFlatBlocks.carrier(id);
                    }
                    int s = sectionFor(baseY);
                    if (s >= 0 && ext != null) { if (c.ext == null) c.ext = new short[InfiniteChunkWorld.SECTIONS][]; c.ext[s] = ext; }
                    if (s >= 0) { c.sections[s] = sec; if (MarshintineDeepStrata.isDeepSection(s)) { c.deepGen.set(s); c.deepEdited.set(s); } }
                    else { outOfRange++; System.err.println("[REGION] section at Y " + baseY + " of chunk " + cx + "," + cz + " is outside this version's world height"); }
                }
                int m = in.readUnsignedShort();
                for (int i = 0; i < m; i++) {
                    int baseY = in.readInt(); byte[] st = new byte[4096]; in.readFully(st);
                    int s = sectionFor(baseY);
                    if (s < 0) continue;
                    if (c.meta == null) c.meta = new byte[InfiniteChunkWorld.SECTIONS][];
                    c.meta[s] = st;
                }
                got.add(c);
                c.dirty = true; c.modified = true;
                kept++;
            }
            return got;
        } catch (Exception e) {
            System.err.println("[REGION] skipped damaged region " + path.getFileName() + ": " + e.getMessage());
            return null;
        }
    }

    /** Legacy reader: the bytes of a section (a flattened id comes back as its carrier). */
    static byte[] readBlocks(DataInputStream in) throws IOException {
        int[] ids = readBlockIds(in);
        byte[] out = new byte[4096];
        for (int i = 0; i < 4096; i++) out[i] = (byte) (ids[i] <= 255 ? ids[i] : MarshintineFlatBlocks.carrier(ids[i]));
        return out;
    }

    /** v0.1.170: the full ids of a section (0..65535; a larger id needs a newer build). */
    static int[] readBlockIds(DataInputStream in) throws IOException {
        int size = in.readUnsignedShort();
        if (size < 1 || size > 4096) throw new IOException("bad palette size " + size);
        int[] palette = new int[size];
        for (int i = 0; i < size; i++) { int id = in.readInt(); if (id < 0 || id > MarshintineFlatBlocks.MAX_ID) throw new IOException("block id " + id + " needs a newer build"); palette[i] = id; }
        int bits = in.readUnsignedByte();
        if (bits != bitsFor(size)) throw new IOException("bad bit width " + bits);
        int[] out = new int[4096];
        if (bits == 0) { Arrays.fill(out, palette[0]); return out; }
        int per = 64 / bits; long mask = (1L << bits) - 1;
        long[] packed = new long[(4096 + per - 1) / per];
        for (int i = 0; i < packed.length; i++) packed[i] = in.readLong();
        for (int i = 0; i < 4096; i++) {
            int idx = (int) ((packed[i / per] >>> ((i % per) * bits)) & mask);
            if (idx >= size) throw new IOException("palette index out of range");
            out[i] = palette[idx];
        }
        return out;
    }

    /** Section index for an absolute section base Y, or -1 when it lies outside this world's height. */
    public static int sectionFor(int baseY) {
        if (baseY < InfiniteChunkWorld.MIN_Y || baseY >= InfiniteChunkWorld.MAX_Y || Math.floorMod(baseY - InfiniteChunkWorld.MIN_Y, 16) != 0) return -1;
        return InfiniteChunkWorld.sectionOf(baseY);
    }
}
