package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.CRC32;

/**
 * v0.1.176 Streaming chunks. A world no longer reads every saved chunk when it opens. Its saved chunks stay in their
 * .rbiregionxli files until something asks for them ({@link InfiniteChunkWorld#getOrCreateChunk}), and changed chunks
 * far from the player are saved and let go ({@link #evict}), so memory follows what is near you, not everything
 * ever built.
 *
 * <p>The rules that keep a build from ever being lost:
 * <ul>
 * <li>A chunk with a saved copy is never generated fresh: {@link #load} always asks the region file first.</li>
 * <li>A changed chunk is snapshotted into {@link #pending} <em>before</em> it leaves the world, so a request in the
 *     moment between eviction and the write gets the snapshot back, never generated land.</li>
 * <li>A snapshot leaves {@link #pending} only after its region was written; a write that fails keeps it, and every
 *     full save writes it again ({@link #pendingSnapshots}).</li>
 * <li>A region whose file can't be read right now is not cached, so the next request tries again.</li>
 * </ul>
 * All writes go through {@link MarshintineRegionXli#save}, which never writes over a file it couldn't read.
 */
public final class MarshintineChunkStream {
    /** Region indexes kept in memory (compressed chunk blobs, a few hundred KB each at most). */
    public static final int REGION_CACHE = 12;

    public final Path regions;
    /** Changed chunks that left the world and are waiting for their region write. */
    final ConcurrentHashMap<Long, MarshintineRegionStorage.ChunkSnapshot> pending = new ConcurrentHashMap<>();
    /** Chunks read from disk since the main thread last looked (their saved water is woken there). */
    public final ConcurrentLinkedQueue<InfiniteChunkWorld.Chunk> justLoaded = new ConcurrentLinkedQueue<>();
    private final LinkedHashMap<Path, Map<Integer, MarshintineRegionXli.Entry>> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Path, Map<Integer, MarshintineRegionXli.Entry>> e) { return size() > REGION_CACHE; }
    };

    public static volatile int loaded, evicted, failedWrites;

    private static final Set<MarshintineChunkStream> OPEN = Collections.newSetFromMap(new ConcurrentHashMap<>());

    MarshintineChunkStream(Path regions) { this.regions = regions.toAbsolutePath().normalize(); }

    /** Gives a world its saved chunks on demand. Returns the stream. */
    public static MarshintineChunkStream attach(InfiniteChunkWorld world, Path regions) {
        MarshintineSaveManager.flush();   /* writes queued by an earlier visit land before anything is read */
        MarshintineChunkStream s = new MarshintineChunkStream(regions);
        for (Iterator<MarshintineChunkStream> it = OPEN.iterator(); it.hasNext(); ) {   /* a world opened again takes over snapshots that could not be written yet */
            MarshintineChunkStream o = it.next();
            if (o.pending.isEmpty() && o != world.stream) { it.remove(); continue; }   /* nothing left to write: done with */
            if (!o.regions.equals(s.regions)) continue;
            s.pending.putAll(o.pending);
            it.remove();
        }
        world.stream = s;
        OPEN.add(s);
        return s;
    }

    public static void detach(InfiniteChunkWorld world) {
        if (world == null || world.stream == null) return;
        OPEN.remove(world.stream);
        world.stream = null;
    }

    Path regionOf(int cx, int cz) {
        return regions.resolve(MarshintineRegionXli.fileName(Math.floorDiv(cx, MarshintineRegionStorage.REGION_CHUNKS), Math.floorDiv(cz, MarshintineRegionStorage.REGION_CHUNKS)));
    }

    /** The saved copy of a chunk, or null when it has none (then it is generated). Safe from any thread. */
    public InfiniteChunkWorld.Chunk load(int cx, int cz) {
        long k = InfiniteChunkWorld.key(cx, cz);
        MarshintineRegionStorage.ChunkSnapshot snap = pending.get(k);
        try {
            if (snap != null) return mark(MarshintineRegionXli.decode(MarshintineRegionXli.encode(snap)));
            MarshintineRegionXli.Entry e = entry(regionOf(cx, cz), MarshintineRegionXli.slotOf(cx, cz));
            if (e == null) return null;
            CRC32 crc = new CRC32(); crc.update(e.blob());
            if ((int) crc.getValue() != e.crc()) { MarshintineRegionXli.damagedChunks++; System.err.println("[REGION] chunk " + cx + "," + cz + " failed its checksum; it was generated again"); return null; }
            return mark(MarshintineRegionXli.decode(e.blob()));
        } catch (Exception ex) {
            MarshintineRegionXli.damagedChunks++;
            System.err.println("[REGION] chunk " + cx + "," + cz + " could not be read (" + ex.getMessage() + ")");
            return null;
        }
    }

    private InfiniteChunkWorld.Chunk mark(InfiniteChunkWorld.Chunk c) {
        loaded++;
        justLoaded.add(c);
        if ((loaded & 255) == 0) while (justLoaded.size() > 2048) justLoaded.poll();   /* nobody draining (water off, server): don't grow forever */
        return c;
    }

    /** True when a chunk has a saved copy (pending or on disk). */
    public boolean has(int cx, int cz) {
        if (pending.containsKey(InfiniteChunkWorld.key(cx, cz))) return true;
        return entry(regionOf(cx, cz), MarshintineRegionXli.slotOf(cx, cz)) != null;
    }

    private MarshintineRegionXli.Entry entry(Path region, int slot) {
        Map<Integer, MarshintineRegionXli.Entry> idx;
        synchronized (cache) { idx = cache.get(region); }
        if (idx == null) {
            if (!Files.exists(region)) idx = Collections.emptyMap();
            else {
                idx = MarshintineRegionXli.readIndex(region);
                if (idx == null) return null;   /* unreadable right now: not cached, asked again next time */
            }
            synchronized (cache) { cache.put(region, idx); }
        }
        return idx.get(slot);
    }

    /** Forgets a region's cached index (it was just written). */
    void forget(Path region) {
        synchronized (cache) { cache.remove(region); }
    }

    /** Called by every region write. */
    static void regionWritten(Path region) {
        Path abs = region.toAbsolutePath().normalize();
        for (MarshintineChunkStream s : OPEN) s.forget(abs);
    }

    /** Snapshots waiting for their write, so a full save writes them too. */
    public List<MarshintineRegionStorage.ChunkSnapshot> pendingSnapshots() { return new ArrayList<>(pending.values()); }

    public int pendingCount() { return pending.size(); }

    /** A region's snapshots were written: they leave {@link #pending} (only those exact snapshots). */
    public static void written(List<MarshintineRegionStorage.ChunkSnapshot> snaps) {
        for (MarshintineChunkStream s : OPEN)
            for (MarshintineRegionStorage.ChunkSnapshot c : snaps) s.pending.remove(InfiniteChunkWorld.key(c.cx, c.cz), c);
    }

    /**
     * Lets a chunk go. An unchanged chunk simply leaves (it generates the same again). A changed one is snapshotted
     * into {@link #pending} first and saved on the save thread. Returns true when the chunk left the world.
     * Call from the thread that edits the world.
     */
    public static boolean evict(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c) {
        long k = InfiniteChunkWorld.key(c.cx, c.cz);
        if (!c.modified) return world.chunks.remove(k, c);
        MarshintineChunkStream s = world.stream;
        if (s == null) return false;   /* nowhere to stream it back from: it stays */
        byte[][] blk = MarshintineRegionStorage.copyChunkBlocks(c);
        MarshintineRegionStorage.ChunkSnapshot snap = new MarshintineRegionStorage.ChunkSnapshot(c.cx, c.cz, blk, MarshintineRegionStorage.copyChunkMeta(c));
        snap.ext = MarshintineRegionStorage.copyChunkExt(c, blk);
        s.pending.put(k, snap);
        if (!world.chunks.remove(k, c)) { s.pending.remove(k, snap); return false; }
        evicted++;
        final Path region = s.regionOf(c.cx, c.cz);
        MarshintineSaveManager.submit(() -> s.writePending(region));
        return true;
    }

    /** Writes every pending snapshot of one region (more may have joined since the task was queued). */
    void writePending(Path region) {
        List<MarshintineRegionStorage.ChunkSnapshot> mine = new ArrayList<>();
        for (MarshintineRegionStorage.ChunkSnapshot c : pending.values()) if (regionOf(c.cx, c.cz).equals(region)) mine.add(c);
        if (mine.isEmpty()) return;
        try {
            MarshintineRegionXli.save(region, mine);
            written(mine);
        } catch (Exception e) {
            failedWrites++;
            System.err.println("[REGION] " + region.getFileName() + " not written yet (" + e.getMessage() + "); its chunks stay in memory and the next save tries again");
        }
    }

    /** Lets go of every chunk farther than {@code keep} chunks from all the given chunk positions. Returns the count. */
    public static int evictFar(InfiniteChunkWorld world, List<int[]> near, int keep) {
        int n = 0;
        for (InfiniteChunkWorld.Chunk c : new ArrayList<>(world.chunks.values())) {
            boolean close = false;
            for (int[] p : near) if (Math.abs(c.cx - p[0]) <= keep && Math.abs(c.cz - p[1]) <= keep) { close = true; break; }
            if (!close && evict(world, c)) n++;
        }
        return n;
    }
}
