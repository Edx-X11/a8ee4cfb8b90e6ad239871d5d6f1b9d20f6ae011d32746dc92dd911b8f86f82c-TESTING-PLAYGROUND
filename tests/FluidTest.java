package xyz.etworks.marshintine;
public class FluidTest {
    static byte sv(byte[][] secs, int lx, int y, int lz) { byte[] s = secs[InfiniteChunkWorld.sectionOf(y)]; return s == null ? 0 : s[InfiniteChunkWorld.sectionIndex(lx, y, lz)]; }
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) System.exit(1); }
    static InfiniteChunkWorld w;
    static void run(int ticks) { for (int i = 0; i < ticks; i++) MarshintineFluidEngine.step(w); }
    static int countWater(int y0, int y1) { int n = 0; for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) for (int y = y0; y <= y1; y++) if (w.getBlockIfLoaded(x, y, z) == 6) n++; return n; }
    public static void main(String[] a) {
        w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -3; x <= 2; x++) for (int z = -3; z <= 2; z++) w.getOrCreateChunk(x, z);
        int chunksBefore = w.chunks.size();
        // stone platform at y=100 over x,z in [-24,24], air above
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) { w.setBlock(x, 100, z, (byte) 3); for (int y = 101; y < 112; y++) w.setBlock(x, y, z, (byte) 0); }
        MarshintineFluidEngine.reset();
        // 1. a single source spreads 7 blocks in a diamond and stops
        w.setWater(0, 101, 0, 0);
        run(40);
        check(w.getBlock(7, 101, 0) == 6 && w.getFluidLevel(7, 101, 0) == 7 && w.getBlock(8, 101, 0) == 0, "source spreads exactly 7 blocks (level 7 at distance 7, nothing at 8)");
        check(w.getBlock(3, 101, 4) == 6 && w.getBlock(4, 101, 4) == 0, "spread is a diamond (Manhattan distance 7)");
        check(MarshintineFluidEngine.pendingCount() == 0, "the flow settles (no pending updates)");
        int pool = countWater(101, 101);
        check(pool == 113, "113 water cells in the diamond (got " + pool + ")");
        // 2. removing the source dries everything
        w.setBlock(0, 101, 0, (byte) 0);
        run(60);
        check(countWater(101, 101) == 0, "removing the source dries the whole flow");
        // 3. infinite water: two sources with one gap between them on solid ground
        for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) w.setBlock(x, 101, z, (byte) 3);
        for (int x = -1; x <= 1; x++) w.setBlock(x, 101, 0, (byte) 0); // 3-long trough
        w.setWater(-1, 101, 0, 0); w.setWater(1, 101, 0, 0);
        run(10);
        check(w.getBlock(0, 101, 0) == 6 && w.getFluidLevel(0, 101, 0) == 0, "a gap between two sources becomes a new source");
        w.setBlock(0, 101, 0, (byte) 0); run(10);
        check(w.getBlock(0, 101, 0) == 6 && w.getFluidLevel(0, 101, 0) == 0, "taking water from the middle refills it (infinite source)");
        for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) w.setBlock(x, 101, z, (byte) 0);
        run(30);
        // 4. waterfall: source on a pillar falls to the platform and spreads at the bottom
        for (int y = 101; y <= 105; y++) w.setBlock(10, y, 10, (byte) 3);
        w.setWater(10, 106, 10, 0);
        run(60);
        check(w.getBlock(11, 106, 10) == 6 && w.getFluidLevel(11, 106, 10) == 1, "source on a pillar spreads one block sideways");
        check(w.getBlock(11, 103, 10) == 6 && w.getFluidLevel(11, 103, 10) == 8, "then falls down the side as a falling column");
        check(w.getBlock(13, 101, 10) == 6 && w.getFluidLevel(13, 101, 10) == 2, "and spreads again on landing (level 1 at the foot, 2 one further)");
        // 5. save converts flowing water to air, keeps sources
        InfiniteChunkWorld.Chunk ch = w.chunks.get(InfiniteChunkWorld.key(0, 0));
        byte[][] saved = MarshintineRegionStorage.copyChunkBlocks(ch);
        check(sv(saved, 10, 106, 10) == 6 && sv(saved, 11, 106, 10) == 0 && sv(saved, 11, 103, 10) == 0, "saved chunk keeps the source and stores flowing water as air");
        // 6. reload: settle wakes the source and the flow comes back
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) ch.sections[s] = saved[s] == null ? null : saved[s].clone();
        ch.fluid = null;
        MarshintineFluidEngine.reset(); MarshintineFluidEngine.settleLoadedChunk(w, ch); run(60);
        check(w.getBlock(11, 103, 10) == 6 && w.getBlock(13, 101, 10) == 6, "after reload the waterfall re-forms from its source");
        // 7. mesh shows the waterfall: water quads with vertical extent
        MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, ch, 1L, 0, 0, 0, (byte) 0, 0f, true), 1);
        int vertical = 0; for (int q = 0; q < md.waterVertices; q += 4) { float y0 = 1e9f, y1 = -1e9f; for (int i = 0; i < 4; i++) { float yy = md.water[(q + i) * MarshintineMeshBuilder.FLOATS_PER_VERTEX + 1]; y0 = Math.min(y0, yy); y1 = Math.max(y1, yy); } if (y1 - y0 > 0.5f) vertical++; }
        check(vertical >= 8, "waterfall sides are meshed (" + vertical + " vertical water quads)");
        // 8. water never generated a chunk
        check(w.chunks.size() == chunksBefore, "no chunk was generated by water (" + chunksBefore + " -> " + w.chunks.size() + ")");
        // 9. a natural loch left alone stays still
        InfiniteChunkWorld w2 = new InfiniteChunkWorld(); w2.init(null); MarshintineFluidEngine.reset();
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w2.getOrCreateChunk(x, z);
        int moved = 0; for (InfiniteChunkWorld.Chunk c : w2.chunks.values()) if (c.fluid != null) moved++;
        check(MarshintineFluidEngine.pendingCount() == 0 && moved == 0, "freshly generated lochs are static until disturbed");
        System.out.println("ALL FLUID CHECKS PASSED");
    }
}
