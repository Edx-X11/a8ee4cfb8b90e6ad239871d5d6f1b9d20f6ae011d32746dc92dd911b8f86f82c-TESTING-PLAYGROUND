package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** v0.1.176 Streaming chunks: saved chunks are read when asked for, changed chunks far away are saved and let go. */
public class V01176StreamingChunksTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    static InfiniteChunkWorld fresh() { InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); return w; }

    static void wipe(Path p) throws Exception {
        if (!Files.exists(p)) return;
        try (Stream<Path> s = Files.walk(p)) { for (Path q : s.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(q); }
    }

    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("v01176");
        try { run(tmp); } finally { wipe(tmp); }
        System.out.println("V01176StreamingChunksTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01176 STREAMING CHECKS PASSED");
        System.exit(0);
    }

    static void run(Path tmp) throws Exception {
        Path regions = tmp.resolve("regions");
        Files.createDirectories(regions);

        // 1. a world with two changed chunks in two regions, saved the normal way
        InfiniteChunkWorld a = fresh();
        MarshintineChunkStream sa = MarshintineChunkStream.attach(a, regions);
        a.setBlock(3, 200, 4, (byte) 45);
        a.setBlock(40 * 16 + 1, 210, 40 * 16 + 2, (byte) 46);
        for (InfiniteChunkWorld.Chunk c : a.chunks.values()) c.modified = c.modified || (c.cx == 0 && c.cz == 0) || (c.cx == 40 && c.cz == 40);
        for (int[] cc : new int[][]{{0, 0}, {40, 40}}) {
            InfiniteChunkWorld.Chunk c = a.chunks.get(InfiniteChunkWorld.key(cc[0], cc[1]));
            MarshintineRegionXli.save(sa.regionOf(c.cx, c.cz), List.of(MarshintineRegionXli.snapshotOf(c)));
        }
        check("two region files written", Files.exists(regions.resolve("r.0.0.rbiregionxli")) && Files.exists(regions.resolve("r.1.1.rbiregionxli")));

        // 2. a new world reads nothing up front
        InfiniteChunkWorld b = fresh();
        MarshintineChunkStream sb = MarshintineChunkStream.attach(b, regions);
        check("nothing read at open", b.chunks.isEmpty());
        check("has() sees the saved chunk", sb.has(0, 0) && sb.has(40, 40));
        check("has() is false for land never saved", !sb.has(7, 7));
        int before = MarshintineChunkStream.loaded;
        check("saved block comes back on demand", b.getBlock(3, 200, 4) == 45);
        check("read counted", MarshintineChunkStream.loaded == before + 1);
        check("streamed chunk counts as changed", b.chunks.get(InfiniteChunkWorld.key(0, 0)).modified);
        check("far saved chunk comes back too", b.getBlock(40 * 16 + 1, 210, 40 * 16 + 2) == 46);
        check("unsaved land is generated", b.getOrCreateChunk(7, 7) != null && !b.chunks.get(InfiniteChunkWorld.key(7, 7)).modified);
        check("only asked-for chunks are in memory", b.chunks.size() == 3);

        // 3. eviction of a changed chunk: pending first, then written, then readable by a new world
        b.setBlock(5, 220, 5, (byte) 47);
        InfiniteChunkWorld.Chunk c00 = b.chunks.get(InfiniteChunkWorld.key(0, 0));
        check("evict changed chunk", MarshintineChunkStream.evict(b, c00));
        check("left the world", !b.chunks.containsKey(InfiniteChunkWorld.key(0, 0)));
        MarshintineSaveManager.flush();
        check("written and no longer pending", sb.pendingCount() == 0);
        InfiniteChunkWorld c = fresh();
        MarshintineChunkStream.attach(c, regions);
        check("edit made before eviction survives a reopen", c.getBlock(5, 220, 5) == 47 && c.getBlock(3, 200, 4) == 45);

        // 4. back from pending before the write: edits made after coming back are never overwritten
        InfiniteChunkWorld d = fresh();
        MarshintineChunkStream sd = MarshintineChunkStream.attach(d, regions);
        d.setBlock(6, 230, 6, (byte) 48);
        InfiniteChunkWorld.Chunk d00 = d.chunks.get(InfiniteChunkWorld.key(0, 0));
        MarshintineRegionStorage.ChunkSnapshot stale = MarshintineRegionXli.snapshotOf(d00);
        stale = new MarshintineRegionStorage.ChunkSnapshot(0, 0, MarshintineRegionStorage.copyChunkBlocks(d00), MarshintineRegionStorage.copyChunkMeta(d00));
        d.chunks.remove(InfiniteChunkWorld.key(0, 0));
        sd.pending.put(InfiniteChunkWorld.key(0, 0), stale);
        check("pending snapshot read back", d.getBlock(6, 230, 6) == 48);
        check("taken out of pending once back", sd.pendingCount() == 0);
        d.setBlock(6, 231, 6, (byte) 49);
        sd.writePending(sd.regionOf(0, 0));   /* the queued write finds nothing stale to write */
        InfiniteChunkWorld.Chunk back = d.chunks.get(InfiniteChunkWorld.key(0, 0));
        MarshintineRegionXli.save(sd.regionOf(0, 0), List.of(MarshintineRegionXli.snapshotOf(back)));
        InfiniteChunkWorld e = fresh();
        MarshintineChunkStream.attach(e, regions);
        check("newest edit is what's on disk", e.getBlock(6, 231, 6) == 49 && e.getBlock(6, 230, 6) == 48);

        // 5. an unchanged chunk just leaves
        InfiniteChunkWorld.Chunk gen = d.getOrCreateChunk(9, 9);
        check("unchanged chunk evicted without a snapshot", MarshintineChunkStream.evict(d, gen) && sd.pendingCount() == 0);

        // 6. a world with no stream keeps its changed chunks
        InfiniteChunkWorld solo = fresh();
        InfiniteChunkWorld.Chunk sc = solo.getOrCreateChunk(1, 1); sc.modified = true;
        check("no stream: changed chunk stays", !MarshintineChunkStream.evict(solo, sc) && solo.chunks.containsKey(InfiniteChunkWorld.key(1, 1)));

        // 7. a region that can't be written keeps its chunks in memory and full saves carry them
        Path locked = tmp.resolve("locked");
        Files.createDirectories(locked.resolve("r.0.0.rbiregionxli"));   /* a folder where the file should be: every read fails */
        InfiniteChunkWorld f = fresh();
        MarshintineChunkStream sf = MarshintineChunkStream.attach(f, locked);
        f.setBlock(2, 240, 2, (byte) 50);
        int failedBefore = MarshintineChunkStream.failedWrites;
        check("evicted", MarshintineChunkStream.evict(f, f.chunks.get(InfiniteChunkWorld.key(0, 0))));
        MarshintineSaveManager.flush();
        check("failed write counted", MarshintineChunkStream.failedWrites > failedBefore);
        check("failed write keeps the snapshot", sf.pendingCount() == 1 && sf.pendingSnapshots().size() == 1);
        check("still readable while unwritten", f.getBlock(2, 240, 2) == 50);
        check("taken back by the world", sf.pendingCount() == 0);
        check("evicted again", MarshintineChunkStream.evict(f, f.chunks.get(InfiniteChunkWorld.key(0, 0))));
        MarshintineSaveManager.flush();
        InfiniteChunkWorld f2 = fresh();
        MarshintineChunkStream sf2 = MarshintineChunkStream.attach(f2, locked);
        check("reopening takes over unwritten snapshots", sf2.pendingCount() == 1);
        wipe(locked.resolve("r.0.0.rbiregionxli"));
        sf2.writePending(sf2.regionOf(0, 0));
        check("written once the region is free", sf2.pendingCount() == 0 && Files.isRegularFile(locked.resolve("r.0.0.rbiregionxli")));
        InfiniteChunkWorld f3 = fresh();
        MarshintineChunkStream.attach(f3, locked);
        check("and readable after", f3.getBlock(2, 240, 2) == 50);

        // 8. a damaged chunk entry is generated again, not a crash
        Path bad = tmp.resolve("bad");
        Files.createDirectories(bad);
        InfiniteChunkWorld g = fresh();
        MarshintineChunkStream sg = MarshintineChunkStream.attach(g, bad);
        g.setBlock(1, 250, 1, (byte) 51);
        MarshintineRegionXli.save(sg.regionOf(0, 0), List.of(MarshintineRegionXli.snapshotOf(g.chunks.get(InfiniteChunkWorld.key(0, 0)))));
        byte[] all = Files.readAllBytes(sg.regionOf(0, 0));
        int headLen = 8 + 16 + 22;
        all[headLen + 5] ^= 0x55;   /* inside the chunk blob; the index checksum still holds */
        Files.write(sg.regionOf(0, 0), all);
        MarshintineChunkStream.regionWritten(sg.regionOf(0, 0));
        int dmg = MarshintineRegionXli.damagedChunks;
        InfiniteChunkWorld g2 = fresh();
        MarshintineChunkStream.attach(g2, bad);
        check("damaged chunk regenerated", g2.getOrCreateChunk(0, 0) != null && MarshintineRegionXli.damagedChunks > dmg);

        // 9. cache follows writes
        InfiniteChunkWorld h = fresh();
        MarshintineChunkStream sh = MarshintineChunkStream.attach(h, regions);
        check("cached read", sh.has(0, 0) && !sh.has(2, 2));
        InfiniteChunkWorld.Chunk n22 = new InfiniteChunkWorld.Chunk(2, 2);
        n22.sections[InfiniteChunkWorld.sectionOf(100)] = new byte[4096]; n22.sections[InfiniteChunkWorld.sectionOf(100)][0] = 4;
        MarshintineRegionXli.save(sh.regionOf(2, 2), List.of(MarshintineRegionXli.snapshotOf(n22)));
        check("a write refreshes the cached index", sh.has(2, 2));

        // 10. evictFar keeps what's near and streams out the rest
        InfiniteChunkWorld m = fresh();
        MarshintineChunkStream sm = MarshintineChunkStream.attach(m, tmp.resolve("many"));
        Files.createDirectories(tmp.resolve("many"));
        for (int x = 0; x < 20; x++) for (int z = 0; z < 20; z++) { m.setBlock(x * 16, 300, z * 16, (byte) 4); }
        check("400 changed chunks", m.chunks.size() == 400);
        int gone = MarshintineChunkStream.evictFar(m, List.of(new int[]{0, 0}), 2);
        MarshintineSaveManager.flush();
        check("far chunks let go", gone == 400 - 9 && m.chunks.size() == 9);
        check("all written", sm.pendingCount() == 0);
        boolean allBack = true;
        for (int x = 0; x < 20; x++) for (int z = 0; z < 20; z++) if (m.getBlock(x * 16, 300, z * 16) != 4) allBack = false;
        check("every build comes back", allBack);

        // 11. saved water wakes when a chunk streams in
        Path wet = tmp.resolve("wet"); Files.createDirectories(wet);
        InfiniteChunkWorld w = fresh();
        MarshintineChunkStream sw = MarshintineChunkStream.attach(w, wet);
        w.setBlock(8, 320, 8, (byte) 6);
        MarshintineRegionXli.save(sw.regionOf(0, 0), List.of(MarshintineRegionXli.snapshotOf(w.chunks.get(InfiniteChunkWorld.key(0, 0)))));
        InfiniteChunkWorld w2 = fresh();
        MarshintineChunkStream sw2 = MarshintineChunkStream.attach(w2, wet);
        w2.getOrCreateChunk(0, 0);
        check("streamed chunk queued for water", !sw2.justLoaded.isEmpty());
        check("water woken on the main thread", MarshintineFluidEngine.wakeStreamed(w2) == 1 && sw2.justLoaded.isEmpty());

        // 12. full saves carry pending snapshots; the game streams; the pool and server let changed chunks go
        String rs = src("MarshintineRegionStorage.java"), lc = src("MarshintineWorldLifecycle.java"), vg = src("MarshintineVeilGlue.java"),
               ds = src("MarshintineDedicatedServer.java"), fp = src("MarshintineChunkPool.java"), xl = src("MarshintineRegionXli.java"), cw = src("InfiniteChunkWorld.java");
        check("full save includes pending", rs.contains("world.stream.pendingSnapshots()") && rs.contains("MarshintineChunkStream.written(e.getValue())"));
        check("game opens realms streamed", lc.contains("openRegions(") && !lc.contains("loadRegionsIntoWorld(") && vg.contains("openRegions(") && ds.contains("openRegions("));
        check("pool streams changed chunks, not a loader's", fp.contains("MarshintineChunkStream.evict(world, c)") && fp.contains("MarshintineAstral.covers("));
        check("server streams changed chunks", ds.contains("MarshintineChunkStream.evictFar(world, at, props.keepRadius)") && ds.contains("heldChunks"));
        check("every region write refreshes streams", xl.contains("MarshintineChunkStream.regionWritten(path)"));
        check("saved copy before generation", cw.indexOf("st.load(cx, cz)") > 0 && cw.indexOf("st.load(cx, cz)") < cw.indexOf("c = new Chunk(cx, cz);"));
        check("saves still go through save/existing", src("MarshintineChunkStream.java").contains("MarshintineRegionXli.save(region, mine)"));
    }
}
