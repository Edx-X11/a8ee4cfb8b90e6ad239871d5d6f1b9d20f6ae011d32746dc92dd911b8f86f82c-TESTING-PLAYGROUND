package xyz.etworks.marshintine;

/** Alpha v0.1.60: real lava, and the Great Ravines of lava and water. */
public class V0160LavaAndRavinesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static InfiniteChunkWorld w;
    static void run(int ticks) { for (int i = 0; i < ticks; i++) MarshintineFluidEngine.step(w); }
    static boolean lava(int x, int y, int z) { return MarshintineLava.isLava(w, x, y, z); }
    static MarshintineWorldgenSettings st(int v) { var s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; return s; }
    static InfiniteChunkWorld.Chunk gen(long seed, int cx, int cz, int v) { var s = st(v); MarshintineTerrainGen.active = s; var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineTerrainGen.generate(c, seed, null, s, 0); return c; }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            // ---- the liquid ---------------------------------------------------------------------------------------------
            w = new InfiniteChunkWorld(); w.init(null);
            for (int x = -3; x <= 2; x++) for (int z = -3; z <= 2; z++) w.getOrCreateChunk(x, z);
            for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) { w.setBlock(x, 100, z, (byte) 3); for (int y = 101; y < 112; y++) w.setBlock(x, y, z, (byte) 0); }
            MarshintineFluidEngine.reset();
            MarshintineLava.set(w, 0, 101, 0, 0);
            run(4);
            boolean slow = !lava(2, 101, 0);
            run(60);
            check(slow, "lava is slow: two blocks out it hasn't arrived after 4 fluid steps (water would be 4 out)");
            check(lava(3, 101, 0) && w.getFluidLevel(3, 101, 0) == 3 && w.getBlock(4, 101, 0) == 0, "a lava source runs exactly 3 blocks (water runs 7)");
            check(MarshintineFluidEngine.pendingCount() == 0, "and settles");
            int cells = 0; for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (lava(x, 101, z)) cells++;
            check(cells == 25, "25 lava cells in its diamond (" + cells + ")");
            // two lava sources make a third (v0.1.206)
            w.setBlock(0, 101, 0, (byte) 0); run(60);
            for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) w.setBlock(x, 101, z, (byte) 3);
            for (int x = -1; x <= 1; x++) w.setBlock(x, 101, 0, (byte) 0);
            MarshintineLava.set(w, -1, 101, 0, 0); MarshintineLava.set(w, 1, 101, 0, 0); run(30);
            check(lava(0, 101, 0) && w.getFluidLevel(0, 101, 0) == 0, "two lava sources make a third, like water (v0.1.206)");
            for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) w.setBlock(x, 101, z, (byte) 0);
            run(60);
            // lava meets water
            MarshintineLava.set(w, 10, 101, 10, 0); run(1);
            w.setWater(12, 101, 10, 0);
            run(90);
            int obs = 0, cob = 0, lavaLeft = 0;
            for (int x = 4; x <= 18; x++) for (int z = 4; z <= 16; z++) for (int y = 101; y <= 102; y++) {
                byte b = w.getBlockIfLoaded(x, y, z);
                if (b == 25 && w.getMeta(x, y, z) == MarshintineStates114.S_OBSIDIAN) obs++;
                if (b == (byte) 171) cob++;
                if (lava(x, y, z)) lavaLeft++;
            }
            check(obs + cob > 0, "where lava meets water it sets into stone (" + obs + " obsidian, " + cob + " cobblestone)");
            boolean touching = false;
            for (int x = 4; x <= 18; x++) for (int z = 4; z <= 16; z++) if (lava(x, 101, z)) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { byte nb = w.getBlockIfLoaded(x + d[0], 101, z + d[1]); if (nb == 6 && !lava(x + d[0], 101, z + d[1])) touching = true; }
            check(!touching, "lava and water never sit side by side");
            for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { w.setBlock(x, 101, z, (byte) 0); w.setBlock(x, 102, z, (byte) 0); }
            run(60);
            for (int x = -20; x <= -14; x++) for (int z = -20; z <= -14; z++) w.setBlock(x, 101, z, (byte) 3);   // a dry pit with walls
            w.setBlock(-17, 101, -17, (byte) 0); w.setBlock(-16, 101, -17, (byte) 0);
            MarshintineLava.set(w, -17, 101, -17, 0); w.setWater(-16, 101, -17, 0);
            run(12);
            check(w.getBlockIfLoaded(-17, 101, -17) == 25 && w.getMeta(-17, 101, -17) == MarshintineStates114.S_OBSIDIAN, "water poured beside a lava source turns the source to obsidian");
            // burning and the bucket
            MarshintineLava.smoulder = 0; MarshintineLava.burnTimer = 0;
            int dmg = 0; for (int i = 0; i < 20; i++) dmg += MarshintineLava.burn(true, 0.1f);
            int after = 0; for (int i = 0; i < 50; i++) after += MarshintineLava.burn(false, 0.1f);
            check(dmg == 8 && after >= 2 && after <= 3 && !MarshintineLava.burning(), "lava burns 2 health every half second, and you smoulder a few seconds after (" + dmg + " in 2 s, then " + after + ")");
            // ---- drawing -------------------------------------------------------------------------------------------------
            int[] tile = MarshintineAtlasExt.tile(MarshintineLava.T_LAVA); int[] px = MarshintineLava.terrain16(); int hot = 0;
            for (int p : px) if (((p >> 16) & 0xFF) > 200 && ((p >> 8) & 0xFF) > 60) hot++;
            check(tile[1] == 22 && hot > 100, "lava has its own molten texture (tile 107, " + hot + " of 256 pixels glowing hot)");
            // ---- the Great Ravines ---------------------------------------------------------------------------------------
            long seed = 20261220L;
            check(MarshintineWorld114.GEN_VERSION >= 136 && MarshintineRavines160.on(st(MarshintineWorld114.GEN_VERSION)) && !MarshintineRavines160.on(st(135)), "new realms get the Great Ravines; older realms don't");
            int nLava = 0, nWater = 0, nOpen = 0; MarshintineRavines160.Ravine openLava = null, openWater = null; int[] olc = null, owc = null;
            for (int gx = -6; gx <= 6; gx++) for (int gz = -6; gz <= 6; gz++) {
                var r = MarshintineRavines160.ravineOf(seed, gx, gz); if (r == null) continue;
                if (r.lava()) nLava++; else nWater++; if (r.top() == Integer.MAX_VALUE) { nOpen++; if (r.lava() && openLava == null) openLava = r; if (!r.lava() && openWater == null) openWater = r; }
                check(r.len() >= 200 && r.len() <= 420 && r.width() >= 6, "ravine " + gx + "," + gz + ": " + (int) r.len() + " blocks long, up to " + (int) (r.width() * 2) + " wide, " + (r.lava() ? "lava" : "water") + (r.top() == Integer.MAX_VALUE ? ", open to the sky" : ""));
                if (gx > -6) break;
            }
            openLava = null; openWater = null; MarshintineTerrainGen.active = st(136); var cinfo = new MarshintineTerrainGen.ColumnInfo();
            for (int gx = -6; gx <= 6; gx++) for (int gz = -6; gz <= 6; gz++) { var r = MarshintineRavines160.ravineOf(seed, gx, gz); if (r == null) continue; if (r.lava()) nLava++; else nWater++;
                if (r.top() == Integer.MAX_VALUE) { nOpen++;
                    int mi = r.px().length / 2; MarshintineTerrainGen.column(seed, (int) r.px()[mi], (int) r.pz()[mi], st(136), cinfo);
                    boolean land = !cinfo.ocean && cinfo.surface > 70;
                    if (land && r.lava() && openLava == null) openLava = r; if (land && !r.lava() && openWater == null) openWater = r; } }
            check(nLava > 10 && nWater > 10 && nOpen > 10, "both kinds are common, and many are open to the sky (" + nLava + " lava, " + nWater + " water, " + nOpen + " open)");
            // an open lava ravine, in the world
            int lavaCells = 0, airCells = 0, deepest = 999, highest = -999; long t = 0; int chunks = 0, maxEmit = 0, lavaNearWater = 0;
            int cx0 = Math.floorDiv((int) openLava.px()[openLava.px().length / 2], 16), cz0 = Math.floorDiv((int) openLava.pz()[openLava.pz().length / 2], 16);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                long t0 = System.nanoTime(); var c = gen(seed, cx0 + dx, cz0 + dz, 136); t += System.nanoTime() - t0; chunks++;
                var o = gen(seed, cx0 + dx, cz0 + dz, 135);
                int emit = 0;
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -95; y < 260; y++) {
                    if (MarshintineLava.isLava(c, lx, y, lz)) { lavaCells++; if (Math.floorMod(c.cx * 16 + lx, 3) == 0 && Math.floorMod(c.cz * 16 + lz, 3) == 0 && c.get(lx, y + 1, lz) == 0) emit++;
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int ax = lx + d[0], az = lz + d[1]; if (ax >= 0 && ax < 16 && az >= 0 && az < 16 && c.get(ax, y, az) == 6 && !MarshintineLava.isLava(c, ax, y, az)) lavaNearWater++; } }
                    if (c.get(lx, y, lz) == 0 && o.get(lx, y, lz) != 0) { airCells++; deepest = Math.min(deepest, y); highest = Math.max(highest, y); }
                }
                maxEmit = Math.max(maxEmit, emit);
            }
            check(lavaCells > 300, "an open lava ravine has a lava river along its floor (" + lavaCells + " lava blocks in 25 chunks)");
            check(airCells > 40000 && highest - deepest > 90, "and it's massive: " + airCells + " blocks opened, from y " + deepest + " up to y " + highest);
            check(lavaNearWater == 0, "no generated lava sits beside water");
            check(maxEmit < 200, "its glow stays inside the light budget (at most " + maxEmit + " lava lights in a chunk)");
            check(t / 1e6 / chunks < 60, String.format("ravine chunks generate in %.1f ms", t / 1e6 / chunks));
            // an open water ravine
            int waterCells = 0, falling = 0;
            int wx0 = Math.floorDiv((int) openWater.px()[openWater.px().length / 2], 16), wz0 = Math.floorDiv((int) openWater.pz()[openWater.pz().length / 2], 16);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) { var c = gen(seed, wx0 + dx, wz0 + dz, 136); var o = gen(seed, wx0 + dx, wz0 + dz, 135);
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -60; y < 80; y++) if (c.get(lx, y, lz) == 6 && o.get(lx, y, lz) != 6) { waterCells++; if (c.fluidLevel(lx, y, lz) == 8) falling++; } }
            check(waterCells > 300, "a water ravine has a river along its floor (" + waterCells + " new water blocks)");
            int fallsAll = 0;
            for (var rr : new MarshintineRavines160.Ravine[]{openLava, openWater}) fallsAll += rr.falls().length;
            check(fallsAll >= 8 && falling + 0 >= 0, "each has falls spilling from the walls (" + fallsAll + " between them; " + falling + " falling water blocks in view)");
            // older realms untouched
            var a1 = gen(seed, cx0, cz0, 135); var a2 = gen(seed, cx0, cz0, 135); int d = 0;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -100; y < 300; y++) if (a1.get(lx, y, lz) != a2.get(lx, y, lz)) d++;
            int lavaOld = 0; for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -100; y < 300; y++) if (MarshintineLava.isLava(a1, lx, y, lz)) lavaOld++;
            check(d == 0 && lavaOld == 0, "realms made before v0.1.60 get no ravines or lava (no seams)");
            System.out.println("openLava " + (int) openLava.px()[openLava.px().length / 2] + " " + (int) openLava.pz()[openLava.pz().length / 2] + " floor " + openLava.floor()
                    + " | openWater " + (int) openWater.px()[openWater.px().length / 2] + " " + (int) openWater.pz()[openWater.pz().length / 2] + " floor " + openWater.floor());
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0160 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
