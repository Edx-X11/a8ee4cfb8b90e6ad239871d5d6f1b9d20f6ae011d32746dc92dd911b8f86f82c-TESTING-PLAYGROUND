package xyz.etworks.marshintine;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Alpha v0.1.6 checks. Phase A: block states, region v3 saves, the five new biomes and their blocks. */
public class V016Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static InfiniteChunkWorld w;
    static MarshintineWorldgenSettings S;

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        S = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"));
        w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, WorldgenTest.SEED));
        MarshintineTerrainGen.active = S; WorldgenTest.S = S; WorldgenTest.w = w;
        phaseA();
        for (String extra : a) runExtra(extra);
        System.out.println(fails == 0 ? "ALL V016 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void runExtra(String phase) throws Exception {
        try { V016Test.class.getDeclaredMethod("phase" + phase).invoke(null); }
        catch (NoSuchMethodException e) { System.out.println("(no phase " + phase + ")"); }
        catch (java.lang.reflect.InvocationTargetException e) { throw (Exception) e.getCause(); }
    }

    static void phaseA() throws Exception {
        check(Integer.parseInt(MarshintineVersion.NUMBER.substring(4)) >= 6, "version is Alpha 0.1.6 or later");
        String[] keys = {"mycelium", "red_mushroom_cap", "brown_mushroom_cap", "mushroom_stem", "sandstone", "lily_pad", "climbing_vines", "peat", "scrub_bush", "red_toadstool", "brown_toadstool"};
        boolean ok = true; for (int i = 0; i < keys.length; i++) ok &= MarshintineItemRegistry.get(225 + i).key.equals(keys[i]);
        check(ok && MarshintineItemRegistry.MAX_ID >= 244, "ids 225..235 are the new biome blocks (append-only)");
        check(MarshintineBlockProps.isFullCube(225) && MarshintineBlockProps.isFullCube(229) && !MarshintineBlockData.passable(229) && MarshintineBlockData.passable(231)
                && MarshintineBlockData.passable(233) && MarshintineConnectShapes.isLadder(231), "sandstone and mycelium are solid cubes; vines and scrub are walk-through; vines climb");
        check(Arrays.equals(MarshintineAtlasMap.terrainTile(225, 0), new int[]{14, 4}) && Arrays.equals(MarshintineAtlasMap.terrainTile(229, 1), new int[]{0, 12}),
                "mycelium and sandstone use their own atlas art");

        // block states
        Chunk c = new Chunk(0, 0);
        c.set(3, 70, 4, (byte) 237); c.setMeta(3, 70, 4, 9);
        check(c.meta(3, 70, 4) == 9 && c.meta(3, 71, 4) == 0, "chunks keep a state byte per block");
        InfiniteChunkWorld sw = new InfiniteChunkWorld(); sw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 7L));
        sw.chunks.put(key(0, 0), c);
        sw.setBlock(3, 70, 4, 229);
        check(sw.getMeta(3, 70, 4) == 0, "placing a new block resets the state");
        sw.setBlock(5, 70, 5, 239, MarshintineBlockStates.repeater(2, 3, true));
        int m = sw.getMeta(5, 70, 5);
        check(MarshintineBlockStates.repFacing(m) == 2 && MarshintineBlockStates.repDelay(m) == 3 && (m & MarshintineBlockStates.REP_POWERED) != 0, "setBlock with a state stores it (repeater facing 2, delay 3, powered)");

        // region v3 round trip and v2 compatibility
        Path dir = Files.createTempDirectory("v016reg");
        Path f = dir.resolve("r.0.0.rbiregionsxla");
        MarshintineRegionStorage.writeXlaRegion(f, List.of(new MarshintineRegionStorage.ChunkSnapshot(0, 0, MarshintineRegionStorage.copyChunkBlocks(c), MarshintineRegionStorage.copyChunkMeta(c))));
        InfiniteChunkWorld rw = new InfiniteChunkWorld(); rw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 7L));
        int n = MarshintineRegionStorage.readXlaRegion(f, rw);
        check(n == 1 && (rw.chunks.get(key(0, 0)).get(5, 70, 5) & 0xFF) == 239 && rw.getMeta(5, 70, 5) == m, "region v3 saves and loads block states");
        Path v2 = dir.resolve("old.rbiregionsxla");
        writeV2(v2, c);
        InfiniteChunkWorld ow = new InfiniteChunkWorld(); ow.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 7L));
        check(MarshintineRegionStorage.readXlaRegion(v2, ow) == 1 && (ow.chunks.get(key(0, 0)).get(5, 70, 5) & 0xFF) == 239 && ow.getMeta(5, 70, 5) == 0,
                "an Alpha v0.1.5 (v2) region still loads, with default states");

        biomes();
        meshes();
    }

    /** Writes a region the way Alpha v0.1.5 did (format v2, no states). */
    static void writeV2(Path path, Chunk c) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        DataOutputStream body = new DataOutputStream(raw);
        body.writeInt(0x52424958); body.writeInt(2); body.writeInt(16); body.writeInt(-100); body.writeInt(912); body.writeInt(16); body.writeInt(1);   // a real v0.1.5 file: Y -100..911
        body.writeInt(0); body.writeInt(0);
        int s0 = sectionOf(-100);
        long mask = 0; for (int s = 0; s < 64; s++) if (c.sections[s0 + s] != null) mask |= 1L << s;
        body.writeLong(mask);
        for (int s = 0; s < 64; s++) if (c.sections[s0 + s] != null) body.write(c.sections[s0 + s]);
        body.flush();
        CRC32 crc = new CRC32(); crc.update(raw.toByteArray());
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(path)))) { out.write(raw.toByteArray()); out.writeLong(crc.getValue()); }
    }

    static int[] findBiome(BiomeProvider.Biome b) {
        return WorldgenTest.find(ci -> ci.biome == b);
    }

    static int[] counts(int x, int z, int rad) {
        int[] cnt = new int[256];
        for (Chunk ch : WorldgenTest.area(x, z, rad)) for (byte[] s : ch.sections) if (s != null) for (byte v : s) cnt[v & 0xFF]++;
        return cnt;
    }

    static void biomes() {
        int[] dune = findBiome(BiomeProvider.Biome.GOLDEN_DUNES);
        check(dune != null, "Golden Dunes exist (" + Arrays.toString(dune) + ")");
        if (dune != null) {
            int[] cnt = counts(dune[0], dune[1], 2);
            check(cnt[57] > 2000 && cnt[229] > 2000, "dunes are sand over a sandstone shelf (" + cnt[57] + " sand, " + cnt[229] + " sandstone)");
            MarshintineTerrainGen.ColumnInfo ci = MarshintineTerrainGen.column(WorldgenTest.SEED, dune[0], dune[1], S, null);
            check(!ci.ocean && ci.surface >= 64 && ci.surface <= 90, "dunes roll between sea level and Y 90 (" + ci.surface + ")");
        }
        int[] glac = findBiome(BiomeProvider.Biome.GLACIAL_PEAKS);
        check(glac != null, "Glacial Peaks exist");
        if (glac != null) {
            int hi = 0; MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
            for (int dx = -300; dx <= 300; dx += 6) for (int dz = -300; dz <= 300; dz += 6) {
                MarshintineTerrainGen.column(WorldgenTest.SEED, glac[0] + dx, glac[1] + dz, S, ci);
                if (ci.biome == BiomeProvider.Biome.GLACIAL_PEAKS) hi = Math.max(hi, ci.surface);
            }
            check(hi >= 200, "glacial ranges climb high (peak Y " + hi + ")");
            int[] cnt = counts(glac[0], glac[1], 1);
            check(cnt[157] > 1000 && cnt[32] > 100, "glaciers are packed ice under snow (" + cnt[157] + " ice, " + cnt[32] + " snow)");
        }
        int[] bog = findBiome(BiomeProvider.Biome.PEAT_BOG);
        check(bog != null, "Peat Bogs exist");
        if (bog != null) {
            int[] cnt = counts(bog[0], bog[1], 3);
            check(cnt[232] > 200 && cnt[230] > 0 && cnt[231] > 0, "bogs have peat, lily pads and vine-hung trees (" + cnt[232] + "/" + cnt[230] + "/" + cnt[231] + ")");
            BiomeProvider.Biome b = BiomeProvider.Biome.PEAT_BOG;
            check(b.waterG < 0.55f && b.waterB < 0.35f, "bog water is murky olive");
        }
        int[] tangle = findBiome(BiomeProvider.Biome.MOSSY_TANGLEWOOD);
        check(tangle != null, "Mossy Tanglewood exists");
        if (tangle != null) {
            int[] cnt = counts(tangle[0], tangle[1], 2);
            check(cnt[231] > 100 && cnt[4] > 1000 && cnt[94] > 50, "tanglewood: tall trees, hanging vines and moss (" + cnt[4] + " logs, " + cnt[231] + " vines)");
        }
        int[] fung = null; MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        outer:
        for (int x = -4000; x < 4000; x += 4) for (int z = -4000; z < 4000; z += 4) {
            MarshintineTerrainGen.column(WorldgenTest.SEED, x, z, S, ci);
            if (ci.fungal && ci.islandDist >= 0 && ci.islandDist < 2) { fung = new int[]{x, z}; break outer; }
        }
        check(fung != null && ci.biome == BiomeProvider.Biome.FUNGAL_ISLE, "one survival island in four is a Fungal Isle");
        if (fung != null) {
            int[] cnt = counts(fung[0], fung[1], 1);
            check(cnt[225] > 40 && cnt[226] + cnt[227] + cnt[234] + cnt[235] > 4 && cnt[4] == 0, "Fungal Isles: mycelium, mushrooms and no trees (" + cnt[225] + " mycelium)");
        }
    }

    static void meshes() {
        int cx = 500, cz = 500;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(cx + dx, cz + dz);
        Chunk ch = w.chunks.get(key(cx, cz));
        int y = 300;
        int[] ids = {230, 231, 237, 238, 239, 240, 241, 242, 243, 244};
        for (int i = 0; i < ids.length; i++) { ch.set(1 + i, y, 4, (byte) ids[i]); }
        ch.set(1, y - 1, 4, (byte) 6);
        MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, ch, 12345L, 0, 70, 0, 0, 0f, true), 1);
        int[] perBlock = new int[ids.length];
        for (float[] q : RenderTest.quads(md.opaque, md.opaqueVertices)) {
            if (q[1] < y - 0.01f || q[4] > y + 1.01f) continue;
            int lx = (int) Math.floor(q[0] - cx * 16 + 0.001f);
            if (lx >= 1 && lx <= ids.length) perBlock[lx - 1]++;
        }
        boolean all = true; for (int v : perBlock) all &= v > 0;
        check(all, "every v0.1.6 shaped block draws geometry " + Arrays.toString(perBlock));
        ch.setMeta(3, y, 4, 15);
        MarshintineMeshBuilder.MeshData lit = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, ch, 12345L, 0, 70, 0, 0, 0f, true), 2);
        float dim = wireColour(md, cx * 16 + 3, y), bright = wireColour(lit, cx * 16 + 3, y);
        check(bright > dim + 0.3f, "powered Marshdust glows brighter (" + String.format("%.2f -> %.2f", dim, bright) + ")");
    }

    static float wireColour(MarshintineMeshBuilder.MeshData md, int wx, int y) {
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        for (int v = 0; v < md.opaqueVertices; v++) {
            float x = md.opaque[v * F], yy = md.opaque[v * F + 1];
            if (x >= wx && x <= wx + 1 && Math.abs(yy - (y + 0.02f)) < 0.005f) return md.opaque[v * F + 5];
        }
        return -1;
    }

    // ------------------------------------------------------------------------------------------
    // Phase B: Marshdust logic, mechanisms, mod crates
    // ------------------------------------------------------------------------------------------

    static InfiniteChunkWorld flatWorld() {
        InfiniteChunkWorld fw = new InfiniteChunkWorld();
        fw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 99L));
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) {
            Chunk c = new Chunk(cx, cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y <= 64; y++) c.set(x, y, z, (byte) 3);
            fw.chunks.put(key(cx, cz), c);
        }
        fw.logic = new MarshintineMarshdust(fw);
        return fw;
    }

    static void ticks(InfiniteChunkWorld fw, int n) { for (int i = 0; i < n; i++) fw.logic.update(MarshintineMarshdust.TICK); }

    static void phaseB() throws Exception {
        InfiniteChunkWorld fw = flatWorld();
        int y = 65;
        fw.setBlock(0, y, 0, 34);                                   // lever (off)
        for (int x = 1; x <= 17; x++) fw.setBlock(x, y, 0, 237);   // a 17-block wire
        fw.setBlock(18, y, 0, 244);                                // marsh lamp at the far end
        fw.setBlock(5, y, 0 + 1, 244);                             // a lamp beside the wire
        ticks(fw, 3);
        check(fw.getMeta(1, y, 0) == 0 && (fw.getMeta(5, y, 1) & 1) == 0, "an off lever leaves the wire dark");
        fw.setBlock(0, y, 0, 37);                                  // lever on
        ticks(fw, 3);
        check(MarshintineBlockStates.power(fw.getMeta(1, y, 0)) == 15 && MarshintineBlockStates.power(fw.getMeta(2, y, 0)) == 14
                && MarshintineBlockStates.power(fw.getMeta(15, y, 0)) == 1 && MarshintineBlockStates.power(fw.getMeta(16, y, 0)) == 0,
                "wire carries 15 and loses 1 per block (15, 14 ... 1, 0)");
        check((fw.getMeta(5, y, 1) & MarshintineBlockStates.LAMP_LIT) != 0 && (fw.getMeta(18, y, 0) & MarshintineBlockStates.LAMP_LIT) == 0,
                "a lamp beside live wire lights; one past the signal's reach stays dark");
        // repeater boosts back to 15 after its delay
        fw.setBlock(16, y, 0, 239, MarshintineBlockStates.repeater(1, 3, false));   // facing east, delay 3
        ticks(fw, 2);
        check((fw.getMeta(16, y, 0) & MarshintineBlockStates.REP_POWERED) == 0, "a repeater waits for its delay");
        ticks(fw, 4);
        check((fw.getMeta(16, y, 0) & MarshintineBlockStates.REP_POWERED) != 0 && MarshintineBlockStates.power(fw.getMeta(17, y, 0)) == 15
                && (fw.getMeta(18, y, 0) & MarshintineBlockStates.LAMP_LIT) != 0, "after the delay the repeater boosts the signal back to 15 and the far lamp lights");
        // diode: power the front of a repeater, the back stays dark
        InfiniteChunkWorld dw = flatWorld();
        dw.setBlock(0, y, 0, 237); dw.setBlock(1, y, 0, 239, MarshintineBlockStates.repeater(3, 1, false)); dw.setBlock(2, y, 0, 237); dw.setBlock(3, y, 0, 37);
        ticks(dw, 6);
        check(MarshintineBlockStates.power(dw.getMeta(2, y, 0)) == 15 && MarshintineBlockStates.power(dw.getMeta(0, y, 0)) == 15, "a repeater passes a signal forward (west)");
        InfiniteChunkWorld dw2 = flatWorld();
        dw2.setBlock(0, y, 0, 237); dw2.setBlock(1, y, 0, 239, MarshintineBlockStates.repeater(1, 1, false)); dw2.setBlock(2, y, 0, 237); dw2.setBlock(3, y, 0, 37);
        ticks(dw2, 6);
        check(MarshintineBlockStates.power(dw2.getMeta(0, y, 0)) == 0 && (dw2.getMeta(1, y, 0) & MarshintineBlockStates.REP_POWERED) == 0, "...but never backwards (diode)");
        // torch inverter: torch on the side of a block, wire powering the block switches it off
        InfiniteChunkWorld tw = flatWorld();
        tw.setBlock(4, y, 4, 3);                                    // a block
        tw.setBlock(5, y, 4, 238, 3);                               // torch mounted on its east face (block to the west)
        tw.setBlock(6, y, 4, 244);                                  // lamp driven by the torch
        ticks(tw, 3);
        check((tw.getMeta(5, y, 4) & MarshintineBlockStates.TORCH_OFF) == 0 && (tw.getMeta(6, y, 4) & 1) != 0, "a Marshdust torch is a constant source (the lamp beside it lights)");
        tw.setBlock(3, y, 4, 237); tw.setBlock(2, y, 4, 37);         // lever -> wire -> block
        ticks(tw, 4);
        check((tw.getMeta(5, y, 4) & MarshintineBlockStates.TORCH_OFF) != 0 && (tw.getMeta(6, y, 4) & 1) == 0, "powering the block it hangs on turns the torch off (inverter)");
        // step up one block
        InfiniteChunkWorld sw2 = flatWorld();
        sw2.setBlock(0, y, 0, 37); sw2.setBlock(1, y, 0, 237); sw2.setBlock(2, y, 0, 3); sw2.setBlock(2, y + 1, 0, 237); sw2.setBlock(3, y, 0, 3); sw2.setBlock(3, y + 1, 0, 237);
        ticks(sw2, 3);
        check(MarshintineBlockStates.power(sw2.getMeta(3, y + 1, 0)) == 13, "wire climbs a one-block step (" + MarshintineBlockStates.power(sw2.getMeta(3, y + 1, 0)) + ")");
        // button: pressed for 1 s
        InfiniteChunkWorld bw = flatWorld();
        bw.setBlock(1, y, 1, 3); bw.setBlock(2, y, 1, 240, 3); bw.setBlock(1, y, 2, 244);
        ticks(bw, 2);
        bw.logic.pressButton(2, y, 1);
        ticks(bw, 2);
        boolean litDuring = (bw.getMeta(1, y, 2) & 1) != 0;
        ticks(bw, 25);
        check(litDuring && (bw.getMeta(1, y, 2) & 1) == 0 && (bw.getMeta(2, y, 1) & MarshintineBlockStates.BTN_PRESSED) == 0, "a stone button powers the block it is on for one second");
        // pressure plate + timber door + slate door + trapdoor + gate
        InfiniteChunkWorld pw = flatWorld();
        pw.setBlock(3, y, 3, 241); pw.setBlock(4, y, 3, 33); pw.setBlock(4, y + 1, 3, 33);
        pw.setBlock(2, y, 3, 242, 0); pw.setBlock(2, y + 1, 3, 242, MarshintineBlockStates.DOOR_TOP);
        pw.setBlock(3, y, 4, 243, 0); pw.setBlock(3, y, 2, 68);
        ticks(pw, 2);
        pw.logic.stepOnPlate(3, y, 3);
        ticks(pw, 2);
        check(pw.getBlock(4, y, 3) == 36 && pw.getBlock(4, y + 1, 3) == 36, "a pressure plate opens the timber door beside it (both halves)");
        check((pw.getMeta(2, y, 3) & MarshintineBlockStates.DOOR_OPEN) != 0 && (pw.getMeta(2, y + 1, 3) & MarshintineBlockStates.DOOR_OPEN) != 0, "...and the heavy slate door");
        check((pw.getMeta(3, y, 4) & MarshintineBlockStates.TRAP_OPEN) != 0 && pw.getBlock(3, y, 2) == 71, "...and the trapdoor and fence gate");
        ticks(pw, 15);
        check(pw.getBlock(4, y, 3) == 33 && (pw.getMeta(2, y, 3) & MarshintineBlockStates.DOOR_OPEN) == 0, "stepping off lets everything close again");
        pw.setBlock(4, y, 3, 36); pw.setBlock(4, y + 1, 3, 36);    // opened by hand
        ticks(pw, 5);
        check(pw.getBlock(4, y, 3) == 36, "an unpowered door opened by hand stays open (only signal changes move it)");
        // pop-off
        InfiniteChunkWorld ow = flatWorld();
        ow.setBlock(7, y, 7, 237); ow.setBlock(8, y + 1, 7, 3); ow.setBlock(9, y + 1, 7, 240, 3);
        ticks(ow, 1);
        ow.setBlock(7, y - 1, 7, 0); ow.setBlock(8, y + 1, 7, 0);
        ticks(ow, 1);
        boolean wireGone = ow.getBlock(7, y, 7) == 0, btnGone = ow.getBlock(9, y + 1, 7) == 0;
        check(wireGone && btnGone && ow.logic.popped.size() == 2, "wire and buttons pop off when their support goes");
        // repeater delay cycling
        ow.setBlock(10, y, 10, 239, MarshintineBlockStates.repeater(0, 4, false));
        ow.logic.cycleRepeater(10, y, 10);
        check(MarshintineBlockStates.repDelay(ow.getMeta(10, y, 10)) == 1, "right-clicking a repeater cycles its delay 1..4");
        // recipes
        BetaMenuSystem menu = new BetaMenuSystem(Files.createTempDirectory("v016b"));
        int[][] rec = {{237, 0, 0, 12, 0, 0, 0, 0, 0, 238}, {238, 237, 238, 3, 3, 3, 0, 0, 0, 239}, {3, 0, 0, 0, 0, 0, 0, 0, 0, 240}, {10, 0, 0, 0, 0, 0, 0, 0, 0, 256},
                {3, 3, 0, 0, 0, 0, 0, 0, 0, 241}, {10, 10, 0, 0, 0, 0, 0, 0, 0, 257}, {3, 3, 0, 3, 3, 0, 3, 3, 0, 242}, {0, 237, 0, 237, 82, 237, 0, 237, 0, 244}, {57, 57, 0, 57, 57, 0, 0, 0, 0, 229}};
        boolean allRec = true; StringBuilder miss = new StringBuilder();
        for (int[] r : rec) { System.arraycopy(r, 0, menu.tableGrid, 0, 9); int[] res = menu.getTableResult(); if (res == null || res[0] != r[9]) { allRec = false; miss.append(r[9]).append(' '); } }
        check(allRec, "crafting: Marshdust torch, repeater, buttons, plates, slate door, marsh lamp, sandstone " + miss);
        check(MarshintineItemRegistry.get(256).placeableBlockId == 240 && MarshintineItemRegistry.get(256).placeMeta == MarshintineBlockStates.BTN_WOOD
                && MarshintineItemRegistry.get(151).placeableBlockId == 243, "wooden button (item 256) places a wooden-state button; the trapdoor item places block 243");
        check(MarshintineAtlasMap.isFlatItem(256) && Arrays.equals(MarshintineAtlasMap.itemSlot(256), new int[]{1, 0}) && MarshintineItemIcons.has(256) && MarshintineItemIcons.has(237),
                "items above 255 get icons in borrowed atlas cells");
        // ore
        int[] cnt = counts(0, 0, 3);
        check(cnt[236] > 10, "Marshdust Ore generates underground (" + cnt[236] + " in a 7x7 chunk area)");

        // mod crates
        Path root = Files.createTempDirectory("v016mods");
        Files.createDirectories(root.resolve("data")); Files.createDirectories(root.resolve("scripts"));
        Files.copy(ROOT.resolve("data/marshintine_blocks.rbis"), root.resolve("data/marshintine_blocks.rbis"));
        Files.copy(ROOT.resolve("data/marshintine_items.rbis"), root.resolve("data/marshintine_items.rbis"));
        Path src = Files.createTempDirectory("v016modsrc");
        Files.createDirectories(src.resolve("data"));
        Files.writeString(src.resolve("data/baa_test_mod.rbis"), "game.structure(\"baa:test_tower\", { enabled: true, rarity: 40 })\n");
        Files.createDirectories(root.resolve("mods"));
        packCrate(src, root.resolve("mods/baa_mod.rbicrate"));
        Files.copy(root.resolve("mods/baa_mod.rbicrate"), root.resolve("mods/tampered.rbicrate"));
        tamper(root.resolve("mods/tampered.rbicrate"));
        Files.writeString(root.resolve("mods/junk.rbicrate"), "not a crate");
        MarshintineRbisHost.Result r = MarshintineRbisHost.loadAll(root);
        boolean mountedGood = MarshintineModCrates.mounted().stream().anyMatch(m -> m.name.equals("baa_mod"));
        check(mountedGood && MarshintineModCrates.mounted().size() == 1, "a valid .rbicrate in mods/ is verified and mounted (" + MarshintineModCrates.mounted().size() + ")");
        check(MarshintineModCrates.problems().size() == 2 && r.problems.stream().anyMatch(p -> p.contains("tampered")), "tampered and broken crates are refused with a warning " + MarshintineModCrates.problems());
        check(MarshintineStructureRules.enabled("baa:test_tower", false), "the mounted crate's data file is loaded with the game data");
        MarshintineScripting.loadAll(ROOT);
    }

    static void packCrate(Path src, Path out) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream(); PrintStream ps = new PrintStream(buf);
        xyz.etworks.rbiscript.runtime.Interpreter in = new xyz.etworks.rbiscript.runtime.Interpreter(ps, ps, false);
        in.globals.define("src_dir", src.toString()); in.globals.define("out_file", out.toString());
        in.runProgram(new xyz.etworks.rbiscript.lang.Source("pack.rbis", null, "import crate\ncrate.pack(src_dir, out_file, kind: \"generic\", name: \"Baa Test Mod\")\n"));
    }

    static void tamper(Path crate) throws Exception {
        Path tmp = crate.resolveSibling("t.zip");
        try (ZipInputStream zin = new ZipInputStream(Files.newInputStream(crate)); ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(tmp))) {
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                byte[] d = zin.readAllBytes();
                ZipEntry n = new ZipEntry(e.getName());
                if (e.getName().equals("mimetype")) { n.setMethod(ZipEntry.STORED); n.setSize(d.length); CRC32 c = new CRC32(); c.update(d); n.setCrc(c.getValue()); }
                if (e.getName().startsWith("files/")) d = new String(d).replace("40", "1").getBytes();
                zout.putNextEntry(n); zout.write(d); zout.closeEntry();
            }
        }
        Files.move(tmp, crate, StandardCopyOption.REPLACE_EXISTING);
    }

    // ------------------------------------------------------------------------------------------
    // Phase C: creative catalog, game mode saves, armour, broadswords, harpoon, shields
    // ------------------------------------------------------------------------------------------

    static void phaseC() throws Exception {
        List<Integer> all = MarshintineCatalogScreen.entries(0, "");
        check(all.size() > 150 && all.contains(256) && all.contains(272) && !all.contains(36) && !all.contains(243), "the catalog lists every obtainable block and item (" + all.size() + "), not technical states");
        List<Integer> red = MarshintineCatalogScreen.entries(3, "");
        check(red.contains(237) && red.contains(239) && !red.contains(1), "the Marshdust tab holds signal parts");
        List<Integer> combat = MarshintineCatalogScreen.entries(4, "");
        check(combat.contains(268) && combat.contains(262) && combat.contains(271), "the Combat tab holds broadswords, armour and shields");
        List<Integer> s = MarshintineCatalogScreen.entries(0, "broad");
        check(s.size() == 4 && s.containsAll(List.of(266, 267, 268, 269)), "search finds the four broadswords " + s);
        // clicking: pick a stack, drop it in the hotbar, swap back, bin it
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v016c")); m.clearAllItems();
        MarshintineCatalogScreen cat = m.catalog; cat.open(); cat.tab = 0; cat.query = "sandstone";
        int w = 1280, h = 720, gx = cat.px0(w) + 16, gy = cat.py0(h) + 50, hy = gy + MarshintineCatalogScreen.ROWS * MarshintineCatalogScreen.CELL + 22;
        cat.click(m, gx + 10, gy + 10, w, h, false, 0);
        check(m.cursorId == 229 && m.cursorCount == 64, "clicking an entry picks up a full stack");
        cat.click(m, gx + 2 * MarshintineCatalogScreen.CELL + 10, hy + 10, w, h, false, 0);
        check(m.invIds[2] == 229 && m.invCounts[2] == 64 && m.cursorId == 0, "clicking a hotbar slot puts it there");
        cat.click(m, gx + 10, gy + 10, w, h, true, 5);
        check(m.invIds[5] == 229, "shift-click fills the selected hotbar slot directly");
        cat.click(m, gx + 2 * MarshintineCatalogScreen.CELL + 10, hy + 10, w, h, false, 0);
        cat.click(m, gx + 100, gy + 100, w, h, false, 0);
        check(m.cursorId == 0 && m.invIds[2] == 0, "picking up a hotbar stack and clicking the grid throws it away");
        cat.swallowChar = true; cat.typeChar('e'); cat.query = ""; cat.typeChar('x');
        check(cat.query.equals("x"), "the key that opened the catalog does not type into the search");
        // armour
        check(MarshintineCombatGear.slotOf(258) == 0 && MarshintineCombatGear.slotOf(263) == 1 && MarshintineCombatGear.slotOf(124) == 2 && MarshintineCombatGear.slotOf(137) == 3 && MarshintineCombatGear.slotOf(268) == -1,
                "every armour piece knows its slot");
        int[] leather = {258, 259, 260, 261}, corundum = {262, 263, 264, 265}, iron = {122, 123, 124, 125};
        check(MarshintineCombatGear.points(leather) == 7 && MarshintineCombatGear.points(iron) == 15 && MarshintineCombatGear.points(corundum) == 20, "leather 7, iron 15, corundum-trimmed 20 armour points");
        check(Math.abs(MarshintineCombatGear.reduce(10, 20) - 2f) < 1e-4 && Math.abs(MarshintineCombatGear.reduce(10, 7) - 7.2f) < 1e-4 && MarshintineCombatGear.reduce(10, 0) == 10,
                "each point takes 4% off (full corundum: 80%)");
        // shield
        check(MarshintineCombatGear.inFront(0, 0, 0, 0, -3) && !MarshintineCombatGear.inFront(0, 0, 0, 0, 3) && MarshintineCombatGear.inFront(0, 0, 90, 3, 0),
                "a shield faces where you look");
        check(MarshintineCombatGear.blockFraction(272) == 1f && Math.abs(MarshintineCombatGear.blockFraction(271) - 2f / 3f) < 1e-6 && MarshintineCombatGear.blockFraction(268) == 0, "iron shields stop the whole hit, wooden ones two thirds");
        // harpoon: in air it arcs down; underwater it keeps going
        InfiniteChunkWorld fw = flatWorld();
        MarshintineCombatGear.Harpoon air = new MarshintineCombatGear.Harpoon(0, 90, 0, 22, 0, 0);
        for (int i = 0; i < 20; i++) MarshintineCombatGear.step(air, fw, 0.05f);
        check(air.y < 88 && air.x > 15, "a thrown harpoon arcs through the air (" + String.format("%.1f, %.1f", air.x, air.y) + ")");
        for (int x = -2; x < 40; x++) for (int y = 66; y < 72; y++) fw.setBlock(x, y, 0, 6);
        MarshintineCombatGear.Harpoon wet = new MarshintineCombatGear.Harpoon(0.5, 69.5, 0.5, 22, 0, 0);
        for (int i = 0; i < 20; i++) MarshintineCombatGear.step(wet, fw, 0.05f);
        check(wet.x > 15 && wet.y > 67, "underwater it flies true (" + String.format("%.1f, %.1f", wet.x, wet.y) + ")");
        MarshintineCombatGear.Harpoon wall = new MarshintineCombatGear.Harpoon(0.5, 65.5, 5.5, 0, -30, 0);
        for (int i = 0; i < 5; i++) MarshintineCombatGear.step(wall, fw, 0.05f);
        check(wall.stuck, "and sticks when it hits the ground");
        // saves
        Path dir = Files.createTempDirectory("v016csave");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player(); p.y = 70; p.health = 20; p.hunger = 20;
        p.armor[0] = 258; p.armor[3] = 265; p.gameMode = 1; p.invIds[0] = 268; p.invCounts[0] = 1;
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player r = MarshintinePlayerData.readPlayer(dir);
        check(r.armor[0] == 258 && r.armor[3] == 265 && r.armor[1] == 0 && r.gameMode == 1 && r.invIds[0] == 268, "player.dat keeps armour, the game mode and items above 255");
        MarshintinePlayerData.Player plain = new MarshintinePlayerData.Player(); plain.y = 70; plain.health = 20;
        MarshintinePlayerData.writePlayer(dir, plain);
        check(MarshintinePlayerData.readPlayer(dir).gameMode == -1, "a player without a saved mode follows the realm's default");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World(); wd.spawnY = 70; wd.gameMode = 1;
        MarshintinePlayerData.writeWorld(dir, wd);
        check(MarshintinePlayerData.readWorld(dir).gameMode == 1, "world.dat remembers a Creative realm");
        // recipes
        BetaMenuSystem cm = new BetaMenuSystem(Files.createTempDirectory("v016cr"));
        int[][] rec = {
            {184, 184, 184, 184, 0, 184, 0, 0, 0, 258}, {48, 0, 48, 48, 48, 48, 48, 48, 48, 263}, {85, 85, 85, 85, 0, 85, 85, 0, 85, 124}, {184, 0, 184, 184, 0, 184, 0, 0, 0, 261},
            {0, 10, 0, 0, 10, 0, 10, 12, 10, 266}, {0, 48, 0, 0, 48, 0, 48, 12, 48, 269}, {0, 0, 85, 0, 12, 0, 12, 0, 0, 270}, {10, 85, 10, 10, 10, 10, 0, 10, 0, 271}, {85, 10, 85, 85, 85, 85, 0, 85, 0, 272}};
        boolean ok = true; StringBuilder bad = new StringBuilder();
        for (int[] rc : rec) { System.arraycopy(rc, 0, cm.tableGrid, 0, 9); int[] res = cm.getTableResult(); if (res == null || res[0] != rc[9]) { ok = false; bad.append(rc[9]).append(' '); } }
        check(ok, "crafting: armour patterns for every material, broadswords, harpoon and shields " + bad);
        boolean icons = true; for (int id = 258; id <= 272; id++) icons &= MarshintineItemIcons.has(id) && MarshintineAtlasMap.isFlatItem(id);
        check(icons, "all new gear has icons");
        // /gamemode
        final String[] mode = {""};
        SlashCommandSystem chat = new SlashCommandSystem();
        SlashCommandSystem.CommandHost host = (SlashCommandSystem.CommandHost) java.lang.reflect.Proxy.newProxyInstance(V016Test.class.getClassLoader(), new Class[]{SlashCommandSystem.CommandHost.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setGameMode")) { mode[0] = (String) args[0]; return "OK"; }
                    if (method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                    return method.getReturnType() == String.class ? "" : null;
                });
        chat.open(true); for (char ch : "gamemode creative".toCharArray()) chat.typeChar(ch);
        chat.submit("Tester", host);
        check(mode[0].equals("creative"), "/gamemode creative reaches the game");
    }

    // ------------------------------------------------------------------------------------------
    // Phase D: hostile creatures
    // ------------------------------------------------------------------------------------------

    static MarshintineGameApp.MobEntity hostile(int kind, double x, double y, double z) { return MarshintineHostiles.create(kind, x, y, z, new Random(1)); }

    static void runMob(MarshintineGameApp.MobEntity m, InfiniteChunkWorld fw, double px, double py, double pz, int steps) {
        Random r = new Random(3);
        MarshintinePassiveMobs.worldMobs = new ArrayList<>(List.of(m));
        for (int i = 0; i < steps; i++) MarshintinePassiveMobs.tick(m, fw, r, px, py, pz, 0, 0.05f);
    }

    static void phaseD() throws Exception {
        String[] names = {"paleskeer", "drovi", "dreek", "skeleton_swordsman", "bog_slime", "crag_spider", "draggs", "lost_miner", "pale_miner", "gaunt_miner"};
        boolean ok = true; for (int k = 0; k < 10; k++) ok &= MarshintineMobTuning.name(11 + k).equals(names[k]);
        check(ok && MarshintineMobTuning.maxHp(11) == 40 && MarshintineMobTuning.maxHp(20) == 40 && MarshintineMobTuning.maxHp(12) == 20, "mob kinds 11..20 are the ten hostile creatures");
        boolean tex = true; for (int t = 32; t <= 57; t++) tex &= MarshintineHostiles.texel(t, 7, 7, 0.5) != 0xFFFF00FF;
        check(tex, "every hostile texture tile is painted (no magenta)");
        // spawn rules
        Random r = new Random(4);
        check(MarshintineHostiles.pickKind(BiomeProvider.Biome.FUNGAL_ISLE, 70, true, false, r) == -1, "nothing hostile spawns on a Fungal Isle");
        check(MarshintineHostiles.pickKind(BiomeProvider.Biome.DEEP_TEMPERATE_SEA, 20, false, true, r) == MarshintineHostiles.DREEK, "Dreeks spawn in deep water");
        int miners = 0, pale = 0, gaunt = 0, bog = 0;
        for (int i = 0; i < 400; i++) {
            if (MarshintineHostiles.pickKind(BiomeProvider.Biome.HIGHLAND_MEADOWS, 30, false, false, r) == MarshintineHostiles.LOST_MINER) miners++;
            if (MarshintineHostiles.pickKind(BiomeProvider.Biome.HIGHLAND_MEADOWS, -20, false, false, r) == MarshintineHostiles.PALE_MINER) pale++;
            if (MarshintineHostiles.pickKind(BiomeProvider.Biome.HIGHLAND_MEADOWS, -80, false, false, r) == MarshintineHostiles.GAUNT_MINER) gaunt++;
            int b = MarshintineHostiles.pickKind(BiomeProvider.Biome.PEAT_BOG, 65, true, false, r); if (b == MarshintineHostiles.DRAGGS || b == MarshintineHostiles.BOG_SLIME) bog++;
        }
        check(miners > 80 && pale > 90 && gaunt > 80, "Lost, Pale and Gaunt Miners keep to their depths (" + miners + "/" + pale + "/" + gaunt + " of 400)");
        check(bog > 220, "Peat Bog nights bring Draggs and Bog Slimes (" + bog + "/400)");
        int leakedMiners = 0; for (int i = 0; i < 400; i++) { int k = MarshintineHostiles.pickKind(BiomeProvider.Biome.HIGHLAND_MEADOWS, 70, true, false, r); if (k >= 18) leakedMiners++; }
        check(leakedMiners == 0, "miners never spawn on the surface");
        // light
        InfiniteChunkWorld fw = flatWorld();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) fw.setBlock(x, 70, z, 3);   // a roof
        check(MarshintineHostiles.lightAt(fw, 0, 65, 0, 1f) == 0, "under a roof with no lamps it is pitch dark (0)");
        check(MarshintineHostiles.lightAt(fw, 20, 65, 20, 1f) == 15 && MarshintineHostiles.lightAt(fw, 20, 65, 20, 0f) == 0, "open sky: 15 by day, 0 at night");
        fw.setBlock(2, 65, 0, 13);
        check(MarshintineHostiles.lightAt(fw, 0, 65, 0, 1f) > 7, "a torch two blocks away keeps spawns away");
        // chasing and hitting
        InfiniteChunkWorld cw = flatWorld();
        MarshintineHostiles.playerCreative = false; MarshintinePassiveMobs.pendingPlayerDamage = 0;
        MarshintineGameApp.MobEntity drovi = hostile(MarshintineHostiles.DROVI, 0.5, 65, 0.5);
        runMob(drovi, cw, 8.5, 65, 0.5, 120);
        check(MarshintinePassiveMobs.pendingPlayerDamage >= 3 && MarshintinePassiveMobs.lastAttacker == drovi, "a Drovi walks up and strikes (" + MarshintinePassiveMobs.pendingPlayerDamage + ")");
        check(MarshintineHostiles.burnsInSun(MarshintineHostiles.DROVI) && MarshintineHostiles.burnsInSun(MarshintineHostiles.SKELETON) && !MarshintineHostiles.burnsInSun(MarshintineHostiles.CRAG_SPIDER), "Drovi and Skeleton Swordsmen burn in sunlight");
        MarshintineHostiles.playerCreative = true; MarshintinePassiveMobs.pendingPlayerDamage = 0;
        MarshintineGameApp.MobEntity calm = hostile(MarshintineHostiles.DROVI, 0.5, 65, 4.5);
        runMob(calm, cw, 0.5, 65, 6.5, 60);
        check(MarshintinePassiveMobs.pendingPlayerDamage == 0, "nothing attacks a player in Creative");
        MarshintineHostiles.playerCreative = false;
        // PaleSkeer gaze
        MarshintineGameApp.MobEntity skeer = hostile(MarshintineHostiles.PALESKEER, 0.5, 65, -10.5);
        MarshintineHostiles.playerEyeY = 65 + 1.62; MarshintineHostiles.playerPitch = Math.toDegrees(-Math.atan2(2.6 - 1.62, 11)); MarshintineHostiles.playerYaw = 0;
        check(MarshintineHostiles.lookedAt(skeer, 0.5, 0.5), "looking at a PaleSkeer's head is noticed");
        MarshintineHostiles.playerYaw = 90;
        check(!MarshintineHostiles.lookedAt(skeer, 0.5, 0.5), "looking away is not");
        MarshintineHostiles.playerYaw = 180; MarshintinePassiveMobs.pendingPlayerDamage = 0;
        runMob(skeer, cw, 0.5, 65, 0.5, 40);
        check(skeer.anger == 0 && MarshintinePassiveMobs.pendingPlayerDamage == 0, "an unprovoked PaleSkeer leaves you alone");
        boolean tp = MarshintineHostiles.teleportNear(skeer, cw, new Random(2), 30.5, 65, 30.5, 5);
        check(tp && Math.hypot(skeer.x - 30.5, skeer.z - 30.5) < 7 && skeer.y >= 65, "PaleSkeers blink to open ground near you");
        // spider climbs
        InfiniteChunkWorld sw = flatWorld();
        for (int y = 65; y < 70; y++) for (int z = -3; z <= 3; z++) sw.setBlock(3, y, z, 3);
        MarshintineGameApp.MobEntity spider = hostile(MarshintineHostiles.CRAG_SPIDER, 1.5, 65, 0.5);
        MarshintineHostiles.daylight = 0f;
        runMob(spider, sw, 8.5, 70, 0.5, 80);
        check(spider.y > 67, "a Crag Spider climbs straight up a wall (" + String.format("%.1f", spider.y) + ")");
        // slime hops and splits
        MarshintineGameApp.MobEntity slime = hostile(MarshintineHostiles.BOG_SLIME, 0.5, 65, 0.5);
        double maxY = 0; Random rr = new Random(5); MarshintinePassiveMobs.worldMobs = new ArrayList<>(List.of(slime));
        for (int i = 0; i < 60; i++) { MarshintinePassiveMobs.tick(slime, cw, rr, 6.5, 65, 0.5, 0, 0.05f); maxY = Math.max(maxY, slime.y); }
        check(maxY > 65.4 && slime.hp == 16, "a big Bog Slime (16 health) hops toward you");
        List<MarshintineGameApp.MobEntity> kids = MarshintineHostiles.split(slime, new Random(6));
        List<MarshintineGameApp.MobEntity> grand = MarshintineHostiles.split(kids.get(0), new Random(7));
        check(kids.size() >= 2 && kids.size() <= 4 && kids.get(0).collar == 1 && kids.get(0).hp == 4 && grand.get(0).hp == 1 && MarshintineHostiles.split(grand.get(0), new Random(8)).isEmpty(),
                "Bog Slimes split 16 -> 4 -> 1 health, 2..4 at a time");
        check(MarshintineHostiles.damage(grand.get(0)) == 0 && MarshintineHostiles.damage(slime) == 4, "the smallest slimes are harmless");
        // Draggs shoots
        MarshintineHostiles.pendingArrows.clear();
        MarshintineGameApp.MobEntity draggs = hostile(MarshintineHostiles.DRAGGS, 0.5, 65, 0.5);
        runMob(draggs, cw, 10.5, 65, 0.5, 50);
        check(!MarshintineHostiles.pendingArrows.isEmpty() && MarshintineHostiles.pendingArrows.get(0)[3] > 0, "a Draggs keeps its distance and looses venom arrows at you");
        // Lost Miner guards ore
        MarshintinePassiveMobs.pendingPlayerDamage = 0;
        MarshintineGameApp.MobEntity lost = hostile(MarshintineHostiles.LOST_MINER, 0.5, 65, 0.5);
        MarshintineHostiles.now = 100; MarshintineHostiles.oreTime = -999;
        runMob(lost, cw, 6.5, 65, 0.5, 60);
        boolean calmMiner = MarshintinePassiveMobs.pendingPlayerDamage == 0;
        MarshintineHostiles.oreX = 3; MarshintineHostiles.oreY = 65; MarshintineHostiles.oreZ = 0; MarshintineHostiles.oreTime = 100;
        runMob(lost, cw, 6.5, 65, 0.5, 120);
        check(calmMiner && MarshintinePassiveMobs.pendingPlayerDamage > 0, "a Lost Miner ignores you until you mine ore nearby");
        // Pale Miner hears footsteps
        MarshintinePassiveMobs.pendingPlayerDamage = 0;
        MarshintineGameApp.MobEntity pale2 = hostile(MarshintineHostiles.PALE_MINER, 0.5, 65, 0.5);
        MarshintineHostiles.oreTime = -999; MarshintineHostiles.playerMoving = true; MarshintineHostiles.playerSneaking = true;
        runMob(pale2, cw, 5.5, 65, 0.5, 80);
        boolean sneakSafe = MarshintinePassiveMobs.pendingPlayerDamage == 0;
        MarshintineHostiles.playerSneaking = false;
        runMob(pale2, cw, 5.5, 65, 0.5, 120);
        check(sneakSafe && MarshintinePassiveMobs.pendingPlayerDamage > 0, "a Pale Miner can't hear you sneak, but hunts you when you walk");
        check(MarshintineHostiles.damage(hostile(MarshintineHostiles.GAUNT_MINER, 0, 0, 0)) == 7, "Gaunt Miners hit hardest (7)");
        // Dreek swims
        InfiniteChunkWorld ww = flatWorld();
        for (int x = -2; x < 20; x++) for (int z = -3; z < 4; z++) for (int y = 65; y < 72; y++) ww.setBlock(x, y, z, 6);
        MarshintineGameApp.MobEntity dreek = hostile(MarshintineHostiles.DREEK, 0.5, 66, 0.5);
        runMob(dreek, ww, 12.5, 67, 0.5, 60);
        check(dreek.x > 5 && MarshintinePassiveMobs.wetAt(ww, dreek.x, dreek.y + 0.5, dreek.z), "a Dreek swims after a swimming player (" + String.format("%.1f", dreek.x) + ")");
        // loot
        Random lr = new Random(10);
        int shards = 0, silk = 0, crystal = 0, flesh = 0;
        for (int i = 0; i < 100; i++) {
            for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/paleskeer", lr, null)) if (e[0] == 273) shards += e[1];
            for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/crag_spider", lr, null)) if (e[0] == 278) silk += e[1];
            for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/gaunt_miner", lr, null)) if (e[0] == 186) crystal += e[1];
            for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/drovi", lr, null)) if (e[0] == 274) flesh += e[1];
        }
        check(shards > 30 && silk > 60 && crystal >= 100 && flesh > 60, "loot: skeer shards, spider silk, rose crystal shards, cured flesh (" + shards + "/" + silk + "/" + crystal + "/" + flesh + ")");
        int bones = 0; for (int i = 0; i < 100; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/skeleton_swordsman", lr, null)) if (e[0] == 215) bones += e[1];
        check(bones >= 100, "Skeleton Swordsmen reliably drop bones for taming wolves (" + bones + "/100)");
        check(MarshintineFood.isFood(274) && !MarshintineFood.isFood(280) && !MarshintineFood.isFood(268), "cured flesh is food; venom arrows and broadswords are not (no 8-bit id clashes)");
        boolean icons = true; for (int id = 273; id <= 281; id++) icons &= MarshintineItemIcons.has(id);
        check(icons && MarshintineCombatGear.slotOf(281) == 0 && MarshintineCombatGear.points(new int[]{281, 0, 0, 0}) == 2, "drops have icons; the Miner's Lantern Helm is a helmet");
        BetaMenuSystem cm = new BetaMenuSystem(Files.createTempDirectory("v016d"));
        int[][] rec = {{276, 276, 276, 276, 276, 276, 276, 276, 276, 85}, {278, 0, 0, 0, 0, 0, 0, 0, 0, 140}, {279, 279, 0, 279, 279, 0, 0, 0, 0, 94}, {258, 0, 0, 82, 0, 0, 0, 0, 0, 281}};
        boolean rok = true; for (int[] rc : rec) { System.arraycopy(rc, 0, cm.tableGrid, 0, 9); int[] res = cm.getTableResult(); rok &= res != null && res[0] == rc[9]; }
        check(rok, "crafting: scraps to an ingot, silk to string, moss clumps, the lantern helm");
    }
}
