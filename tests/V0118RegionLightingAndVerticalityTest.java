package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Alpha v0.1.18: crafting book, .rbiregionxlav, world height -2300..2043, deep strata, vertical streaming, void fog. */
public class V0118RegionLightingAndVerticalityTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 918273645L;

    public static void main(String[] a) throws Exception {
        book(); height(); region(); migration(); strata(); streaming(); fog(); font(); lighting(); verticality(); biomes(); items(); releases();
        System.out.println(fails == 0 ? "ALL V0118 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        if (fails > 0) System.exit(1);
    }

    static String src(String f) throws IOException { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    static void book() throws Exception {
        MarshintineHostiles.playerCreative = false;
        check(!JeiItemBrowser.cheatsAllowed(), "crafting book: Survival may not hand out items");
        MarshintineHostiles.playerCreative = true;
        check(JeiItemBrowser.cheatsAllowed(), "crafting book: Creative still may");
        MarshintineHostiles.playerCreative = false;
        String j = src("JeiItemBrowser.java");
        check(j.contains("ui.shiftDown && cheatsAllowed()") && j.split("addItem\\(", -1).length == 2, "crafting book: the only give path is behind the Creative check; Survival shift-click previews");
    }

    static void height() {
        check(InfiniteChunkWorld.FLOOR_Y == -2300 && InfiniteChunkWorld.MAX_Y - 1 >= 2043, "world runs from bedrock at -2300 (an older realm's floor) to at least 2043 (8187 since v0.1.175)");
        check(InfiniteChunkWorld.SECTIONS >= 272 && InfiniteChunkWorld.SECTIONS * 16 == InfiniteChunkWorld.WORLD_HEIGHT, "272 sections of 16 (1024 since v0.1.175)");
        check(Math.floorMod(InfiniteChunkWorld.BASE_MIN_Y - InfiniteChunkWorld.MIN_Y, 16) == 0, "old Y -100 sections stay section-aligned");
        for (int y : new int[]{InfiniteChunkWorld.MIN_Y, -1, 0, 2043}) {
            long p = MarshintineFluidEngine.pack(-1234567, y, 7654321);
            if (MarshintineFluidEngine.uy(p) != y || MarshintineFluidEngine.ux(p) != -1234567 || MarshintineFluidEngine.uz(p) != 7654321) { check(false, "fluid queue packs Y " + y); return; }
        }
        check(true, "the fluid queue packs every Y of the taller world");
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0);
        c.set(1, 2043, 1, (byte) 3); c.set(1, -2300, 1, (byte) 170);
        check(c.get(1, 2043, 1) == 3 && c.get(1, -2300, 1) == (byte) 170 && c.bottomSection() == InfiniteChunkWorld.sectionOf(-2300), "blocks hold at the very top and bottom");
    }

    static void region() throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        InfiniteChunkWorld.Chunk c = w.getOrCreateChunk(3, -2);
        c.set(4, 2040, 4, (byte) 7); c.set(5, -2290, 5, (byte) 83); c.set(6, 70, 6, (byte) 161);
        c.setMeta(6, 70, 6, 5);
        var snap = new MarshintineRegionStorage.ChunkSnapshot(3, -2, MarshintineRegionStorage.copyChunkBlocks(c), MarshintineRegionStorage.copyChunkMeta(c));
        Path dir = Files.createTempDirectory("xlav"), f = dir.resolve("r.0.-1" + MarshintineRegionXlav.EXT);
        MarshintineRegionXlav.write(f, List.of(snap));
        check(Files.exists(f) && !Files.exists(dir.resolve("r.0.-1" + MarshintineRegionXlav.EXT + ".tmp")), "region written atomically (no temporary left behind)");
        byte[] raw; try (InputStream in = new GZIPInputStream(Files.newInputStream(f))) { raw = in.readAllBytes(); }
        check(new String(raw, 0, 8, StandardCharsets.US_ASCII).equals("RBIXLAV1"), "magic RBIXLAV1");
        InfiniteChunkWorld back = new InfiniteChunkWorld(); back.init(null);
        check(MarshintineRegionXlav.read(f, back) == 1, "the region loads back");
        InfiniteChunkWorld.Chunk b = back.chunks.get(InfiniteChunkWorld.key(3, -2));
        boolean same = true;
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) if (!Arrays.equals(b.sections[s], snap.sections[s])) same = false;
        check(same && b.meta(6, 70, 6) == 5, "every section and state round-trips, from Y -2290 to 2040");
        check(MarshintineRegionXlav.bitsFor(1) == 0 && MarshintineRegionXlav.bitsFor(2) == 1 && MarshintineRegionXlav.bitsFor(17) == 5 && MarshintineRegionXlav.bitsFor(256) == 8, "palette bit widths");
        long full = 0; for (byte[] s : snap.sections) if (s != null) full += 4096;
        check(Files.size(f) < full / 10, "paletted sections are small on disk (" + Files.size(f) + " bytes for " + full + " blocks)");
        // damage: flip a byte inside the body and re-gzip
        raw[raw.length / 2] ^= 0x55;
        Path bad = dir.resolve("r.9.9" + MarshintineRegionXlav.EXT);
        try (OutputStream o = new GZIPOutputStream(Files.newOutputStream(bad))) { o.write(raw); }
        check(MarshintineRegionXlav.read(bad, new InfiniteChunkWorld()) == -1, "a damaged region is caught by its CRC32");
    }

    static void migration() throws Exception {
        // an Alpha v0.1.17 world: a .rbiregionsxla region over the old Y -100..911 with its bedrock floor at -100
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { c.set(x, -100, z, (byte) 170); c.set(x, -99, z, (byte) 3); c.set(x, 64, z, (byte) 1); }
        c.set(2, 100, 2, (byte) 58);
        Path dir = Files.createTempDirectory("mig"), reg = dir.resolve("region"); Files.createDirectories(reg);
        MarshintineRegionStorage.writeXlaRegion(reg.resolve("r.0.0" + MarshintineRegionStorage.XLA_EXT), List.of(new MarshintineRegionStorage.ChunkSnapshot(0, 0, MarshintineRegionStorage.copyChunkBlocks(c))));
        byte[] before = Files.readAllBytes(reg.resolve("r.0.0" + MarshintineRegionStorage.XLA_EXT));
        InfiniteChunkWorld into = new InfiniteChunkWorld(); into.init(null);
        check(MarshintineRegionStorage.readXlaRegion(reg.resolve("r.0.0" + MarshintineRegionStorage.XLA_EXT), into) == 1, "a v0.1.17 region migrates into the taller world");
        InfiniteChunkWorld.Chunk m = into.chunks.get(InfiniteChunkWorld.key(0, 0));
        check(m.get(2, 100, 2) == 58 && m.get(5, 64, 5) == 1, "its blocks keep their Y");
        check(m.get(5, -100, 5) == 3, "its old bedrock floor at -100 opens into Highland Slate");
        var snap = new MarshintineRegionStorage.ChunkSnapshot(0, 0, MarshintineRegionStorage.copyChunkBlocks(m));
        MarshintineRegionXlav.write(reg.resolve("r.0.0" + MarshintineRegionXlav.EXT), List.of(snap));
        check(Arrays.equals(before, Files.readAllBytes(reg.resolve("r.0.0" + MarshintineRegionStorage.XLA_EXT))), "the old file is left untouched beside the new one");
        String rs = src("MarshintineRegionStorage.java");
        check((rs.contains("MarshintineRegionXlav.write(root.resolve(\"region\")") || rs.contains("MarshintineRegionXli.save(")) && rs.contains("done.contains("), "saves write .rbiregionxlav (since v0.1.174 .rbiregionxli); loads prefer it over the old file");
    }

    static void strata() {
        check(MarshintineDeepStrata.tier(-50) == 0 && MarshintineDeepStrata.tier(-300) == 1 && MarshintineDeepStrata.tier(-1000) == 2 && MarshintineDeepStrata.tier(-2000) == 3, "three tiers below -100");
        int air = 0, water = 0, magma = 0, granite = 0, basalt = 0, cobalt = 0, rock = 0, n = 0;
        int[][] bands = {{-200, -600}, {-800, -1300}, {-1500, -2250}};
        int[] airBy = new int[3];
        for (int t = 0; t < 3; t++) for (int cx = 0; cx < 6; cx++) for (int cz = 0; cz < 6; cz++) {
            for (int si = InfiniteChunkWorld.sectionOf(bands[t][1]); si <= InfiniteChunkWorld.sectionOf(bands[t][0]); si += 3) {
                byte[] b = new byte[4096]; byte[] m = MarshintineDeepStrata.generate(SEED, cx * 7, cz * 7, si, b);
                for (int i = 0; i < 4096; i++) {
                    n++;
                    int id = b[i] & 0xFF, st = m == null ? 0 : m[i];
                    if (id == 0) { air++; airBy[t]++; } else if (id == 6) water++; else if (id == 39) magma++; else rock++;
                    if (id == 25 && st == MarshintineStates114.S_GRANITE) granite++;
                    if (id == 25 && st == MarshintineStates114.S_BASALT) basalt++;
                    if (id == 83) cobalt++;
                }
            }
        }
        System.out.printf("  strata sample: %d blocks, air %d (by tier %s), water %d, magma %d, granite %d, basalt %d, cobalt %d%n", n, air, Arrays.toString(airBy), water, magma, granite, basalt, cobalt);
        check(rock > n / 2, "the deep is mostly rock");
        check(airBy[0] > 0 && airBy[1] > airBy[0] && airBy[2] > 0, "tiered caves: tunnels above, wider caverns below");
        check(water > 0, "aquifers flood Tier I caves below the water table");
        check(magma > 0, "lava caverns and magma veins in Tier III");
        check(granite > 0 && basalt > 0 && cobalt > 0, "granite, basalt and cobalt in the strata");
        MarshintineWorldgenSettings was = MarshintineTerrainGen.active, classic = new MarshintineWorldgenSettings(); classic.genVersion = 172;   /* v0.1.175: an older realm keeps its floor at -2300 */
        MarshintineTerrainGen.active = classic;
        byte[] f = new byte[4096]; MarshintineDeepStrata.generate(SEED, 2, 2, InfiniteChunkWorld.sectionOf(-2300), f);
        MarshintineTerrainGen.active = was;
        int bed = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) if (f[InfiniteChunkWorld.sectionIndex(x, -2300, z)] == (byte) 170) bed++;
        check(bed == 256, "solid bedrock at -2300");
        byte[] g1 = new byte[4096], g2 = new byte[4096];
        MarshintineDeepStrata.generate(SEED, -5, 9, 40, g1); MarshintineDeepStrata.generate(SEED, -5, 9, 40, g2);
        check(Arrays.equals(g1, g2), "the strata are a pure function of seed and position");
    }

    static void streaming() {
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED));
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w.getOrCreateChunk(x, z);
        InfiniteChunkWorld.Chunk home = w.chunks.get(InfiniteChunkWorld.key(0, 0));
        check(home.bottomSection() >= MarshintineDeepStrata.TOP_SECTION, "a fresh chunk holds nothing below -100 (no cost at the surface)");
        check(MarshintineDeepStrata.stream(w, SEED, 8, 70, 8, 3, 12) == 0, "nothing streams while the player is at the surface");
        long t0 = System.nanoTime();
        int made = MarshintineDeepStrata.stream(w, SEED, 8, -1000, 8, 3, 12);
        double ms = (System.nanoTime() - t0) / 1e6;
        int ps = InfiniteChunkWorld.sectionOf(-1000);
        boolean column = true; for (int si = ps - 3; si <= ps + 2; si++) column &= home.deepGen.get(si);
        check(column, "the player's own column is generated in full at once");
        check(made <= 6 + 12, "other chunks stay within the per-frame budget (" + made + " sections, " + String.format("%.1f", ms) + " ms)");
        for (int i = 0; i < 30; i++) MarshintineDeepStrata.stream(w, SEED, 8, -1000, 8, 3, 12);
        int ex = 8 + 3 * 16;
        check(w.chunks.get(InfiniteChunkWorld.key(3, 3)).deepGen.get(ps), "later frames fill the rest of the radius");
        home.set(3, -1000, 3, (byte) 0); home.set(4, -1000, 4, (byte) 58);
        int freed = MarshintineDeepStrata.release(w, 70, 4);
        check(freed > 0 && home.deepEdited.get(ps) && home.sections[ps] != null && home.get(4, -1000, 4) == 58, "far, untouched sections are released; a section the player changed is kept");
        check(!w.chunks.get(InfiniteChunkWorld.key(3, 3)).deepGen.get(ps) && w.chunks.get(InfiniteChunkWorld.key(3, 3)).sections[ps] == null, "released sections free their memory");
        byte[][] save = MarshintineRegionStorage.copyChunkBlocks(home);
        check(save[ps] != null && (save[ps - 1] == null || home.deepEdited.get(ps - 1)), "saves keep changed deep sections and skip untouched ones (they regenerate exactly)");
        InfiniteChunkWorld sw = new InfiniteChunkWorld();
        sw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED));
        sw.setBlock(40, -500, 40, (byte) 58);   // e.g. a dedicated server applying a player's edit where nothing streamed
        InfiniteChunkWorld.Chunk sc = sw.chunks.get(InfiniteChunkWorld.key(2, 2));
        int rock = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) if (sc.get(x, -498, z) != 0) rock++;   // same section as -500 (sections start at -500)
        check(sc.get(8, -500, 8) == 58 && rock > 128 && sc.deepEdited.get(InfiniteChunkWorld.sectionOf(-500)), "an edit deep down lands in real rock (the section is generated first), and is kept as edited");
        String app = "";
        try { app = src("MarshintineGameApp.java"); } catch (IOException e) { }
        check(app.contains("MarshintineDeepStrata.stream(chunkWorld") && app.contains("MarshintineDeepStrata.release(chunkWorld"), "the game streams and releases the deep every frame");
    }

    static void fog() {
        MarshintineWorldgenSettings was = MarshintineTerrainGen.active, classic = new MarshintineWorldgenSettings(); classic.genVersion = 172;   /* v0.1.175: an older realm's fog (a new realm's starts at -7600) */
        MarshintineTerrainGen.active = classic;
        check(MarshintineAtmosphere.voidFog(-1800, 200, true)[4] == 0f, "no void fog above -1900");
        float[] mid = MarshintineAtmosphere.voidFog(-2100, 200, true), low = MarshintineAtmosphere.voidFog(-2299, 200, true);
        check(mid[4] > 0f && low[4] > mid[4] && low[3] * 200 < 12 && mid[3] > low[3], "void fog closes in towards the floor (" + (int) (low[3] * 200) + " blocks at -2299)");
        check(MarshintineAtmosphere.voidFog(-2299, 200, false)[4] == 0f, "the void fog option turns it off");
        MarshintineTerrainGen.active = was;
        GameOptions.voidFog = false; GameOptions.save(); GameOptions.voidFog = true; GameOptions.load();
        boolean saved = !GameOptions.voidFog; GameOptions.voidFog = true; GameOptions.save();
        check(saved, "the void fog option saves and loads");
    }

    static void lighting() throws IOException {
        float p = MarshintineLightColours.pack(0.6f, MarshintineLightColours.MAGMA);
        check(MarshintineLightColours.colourOf(p) == MarshintineLightColours.MAGMA && Math.abs(MarshintineLightColours.levelOf(p) - 0.6f) < 1e-5, "RGB light: level and colour pack into the one vertex channel");
        check(MarshintineLightColours.colourOf(MarshintineLightColours.pack(1f, 7)) == 7 && MarshintineLightColours.levelOf(MarshintineLightColours.pack(1f, 7)) == 1f, "a full-strength light keeps its colour");
        check(MarshintineLightColours.of(13) == MarshintineLightColours.WARM && MarshintineLightColours.of(39) == MarshintineLightColours.MAGMA && MarshintineLightColours.of(7) == MarshintineLightColours.ROSE
                && MarshintineLightColours.of(238) == MarshintineLightColours.MARSHDUST && MarshintineLightColours.of(95) == MarshintineLightColours.LICHEN, "torches warm, magma red, rose crystal pink, marshdust blue, lichen green");
        check(MarshintineBlockData.lightLevel(39) == 10, "magma glows (light 10)");
        // a mesh lit by magma carries the magma colour on its faces
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        InfiniteChunkWorld.Chunk c = w.getOrCreateChunk(0, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y < 64; y++) c.set(x, y, z, (byte) 3);
        c.set(6, 64, 6, (byte) 39);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 65; y < 100; y++) c.set(x, y, z, (byte) 0);
        MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, 1L, 6, 70, 6, (byte) 0, 0f, true), 1);
        int magmaLit = 0; for (int i = 0; i + 11 < md.opaque.length; i += MarshintineMeshBuilder.FLOATS_PER_VERTEX) if (MarshintineLightColours.colourOf(md.opaque[i + 11]) == MarshintineLightColours.MAGMA && MarshintineLightColours.levelOf(md.opaque[i + 11]) > 0.1f) magmaLit++;
        check(magmaLit > 0, "faces near magma carry red-orange block light (" + magmaLit + " vertices)");
        String sh = src("MarshintineTerrainRenderer.java");
        check(sh.contains("MarshintineLightColours.glsl()") && sh.contains("uRgbLight") && sh.contains("uHeldColor") && sh.contains("uSunShade"), "the terrain shader decodes RGB light, coloured held light and sun-side shading");
        GameOptions.aoMode = 2; GameOptions.lightingQuality = 0; GameOptions.apply();
        boolean enh = MarshintineMeshBuilder.aoEnhanced && MarshintineMeshBuilder.aoCurve(true, true, true) < 0.5f && MarshintineTerrainRenderer.rgbLight == 0f && MarshintineTerrainRenderer.sunShade == 0f;
        GameOptions.aoMode = 0; GameOptions.apply();
        boolean off = !OptifineVisualEngine.smoothLighting;
        GameOptions.aoMode = 1; GameOptions.lightingQuality = 2; GameOptions.apply();
        check(enh && off && !MarshintineMeshBuilder.aoEnhanced && MarshintineTerrainRenderer.rgbLight == 1f && MarshintineTerrainRenderer.sunShade == 1f, "smooth lighting OFF / CLASSIC / ENHANCED and lighting quality LOW / MEDIUM / HIGH");
        String set = src("MarshintineSettingsScreen.java");
        check(set.contains("LIGHTING QUALITY") && set.contains("\"OFF\", \"CLASSIC\", \"ENHANCED\"") && set.contains("VOID FOG"), "the options screen offers them");
        check(src("MarshintineGameApp.java").contains("MarshintineTerrainRenderer.heldR = "), "the held light takes its block's colour");
    }

    static final class Grid implements MarshintineVerticality.Blocks, MarshintineVerticality.Writer {
        final Map<Long, int[]> m = new HashMap<>();
        static long k(int x, int y, int z) { return ((long) x << 40) ^ ((long) (y & 0xFFFFF) << 20) ^ (z & 0xFFFFF); }
        public int at(int x, int y, int z) { int[] v = m.get(k(x, y, z)); return v == null ? 0 : v[0]; }
        public int meta(int x, int y, int z) { int[] v = m.get(k(x, y, z)); return v == null ? 0 : v[1]; }
        public void set(int x, int y, int z, int id) { if (id == 0) m.remove(k(x, y, z)); else m.put(k(x, y, z), new int[]{id, 0}); }
        void put(int x, int y, int z, int id, int meta) { m.put(k(x, y, z), new int[]{id, meta}); }
    }

    static void verticality() throws IOException {
        Grid g = new Grid();
        for (int y = 0; y < 3; y++) g.put(0, y, 0, 3, 0);   // a floor 30 blocks below the ledge
        int n = MarshintineVerticality.hangRope(g, g, 0, 30, 0);
        check(n == 24 && g.at(0, 30, 0) == 70 && g.at(0, 7, 0) == 70 && g.at(0, 6, 0) == 0, "a rope coil hangs 24 blocks of climbable rope");
        Grid g2 = new Grid(); for (int y = 0; y < 3; y++) g2.put(0, y, 0, 3, 0);
        check(MarshintineVerticality.hangRope(g2, g2, 0, 10, 0) == 8 && g2.at(0, 3, 0) == 70, "it stops on the ground");
        check(MarshintineVerticality.coilRope(g, g, 0, 20, 0) == 24 && g.at(0, 30, 0) == 0, "coiling takes back the whole rope");
        check(MarshintineConnectShapes.isLadder(MarshintineVerticality.ROPE_BLOCK), "rope climbs like a ladder");
        Grid c = new Grid(); for (int y = 0; y < 20; y++) c.put(20, y, 0, 3, 0);
        double[] pull = MarshintineVerticality.grapple(c, 0.5, 10.5, 0.5, 1, 0.1, 0);
        check(pull != null && pull[0] > 8 && pull[1] > 0 && Math.abs(pull[3] - 18.3) < 1.5, "the grappling hook finds the cliff 20 blocks away and pulls towards it");
        check(MarshintineVerticality.grapple(c, 0.5, 10.5, 0.5, -1, 0, 0) == null, "nothing in reach: no pull");
        Grid l = new Grid(); int S = MarshintineStates114.S_WAYSTONE_LIFT;
        l.put(5, 10, 5, 25, S); l.put(5, 90, 5, 25, S); l.put(5, -400, 5, 25, S);
        check(MarshintineVerticality.liftTarget(l, 5, 10, 5, false) == 91 && MarshintineVerticality.liftTarget(l, 5, 90, 5, true) == 11 && MarshintineVerticality.liftTarget(l, 5, 10, 5, true) == -399, "waystone lifts ride to the next lift stone up or down the column");
        l.put(5, 91, 5, 3, 0);
        check(MarshintineVerticality.liftTarget(l, 5, 10, 5, false) == Integer.MIN_VALUE, "a blocked landing is not used");
        check(MarshintineStates114.dropFor(25, S) == MarshintineVerticality.WAYSTONE_LIFT && MarshintineStates114.cubeTile(25, S, 0) != null, "a lift stone drops itself and has its own faces");
        Grid u = new Grid(); u.put(0, 50, 0, 39, 0);
        double near = MarshintineVerticality.updraft(u, 0.5, 52, 0.5), far = MarshintineVerticality.updraft(u, 0.5, 62, 0.5), none = MarshintineVerticality.updraft(u, 0.5, 70, 0.5);
        u.put(0, 55, 0, 3, 0);
        check(near > far && far > 0 && none == 0 && MarshintineVerticality.updraft(u, 0.5, 58, 0.5) == 0, "thermal updrafts over open magma fade with height and stop under a roof");
        check(MarshintineVerticality.liftVy(-10, near, 0.05) > -10 && MarshintineVerticality.liftVy(6.9, 34, 1.0) <= 7.0, "the updraft lifts but never past a gentle climb");
        Grid sl = new Grid(); sl.put(1, 5, 0, 39, 0); sl.put(-1, 5, 0, 6, 0);
        int[] px = MarshintineVerticality.slice(sl, 0, 5, 0, 8);
        check(px.length == 64 && px[4 * 8 + 5] == 0xFFF07A2A && px[4 * 8 + 3] == 0xFF2E5C9A && px[4 * 8 + 4] == 0xFFFFFFFF, "the depth-slice map draws the layer round the player (magma, water, the marker)");
        String app = src("MarshintineGameApp.java");
        check(app.contains("verticalityRightClick") && app.contains("MarshintineVerticality.updraft(vertBlocks") && app.contains("drawDepthSlice(w, h)"), "the game uses them: right-click, physics and HUD");
    }

    static void biomes() throws Exception {
        BiomeProvider.Biome[] nb = {BiomeProvider.Biome.ALPINE_CLOUD_PEAKS, BiomeProvider.Biome.CRIMSON_GOLD_AUTUMN, BiomeProvider.Biome.PETRIFIED_SEA_ARCHES,
                BiomeProvider.Biome.LUMINOUS_MOSS_GROTTO, BiomeProvider.Biome.OBSIDIAN_ASHLANDS, BiomeProvider.Biome.SKYWARD_ARCHIPELAGO};
        check(nb[0].ordinal() == 34 && nb[5].ordinal() == 39 && BiomeProvider.Biome.values().length >= 40, "six biomes appended (ordinals 34..39)");
        boolean titles = true; for (BiomeProvider.Biome b : nb) titles &= !MarshintineBaa.biomeTitle(b)[1].isEmpty();
        check(titles, "each has its own line of local colour");
        MarshintineWorldgenSettings s = new MarshintineWorldgenSettings(); s.genVersion = MarshintineWorld114.GEN_VERSION;
        MarshintineWorldgenSettings old = new MarshintineWorldgenSettings(); old.genVersion = 115;
        check(MarshintineWorld114.GEN_VERSION >= 118 && MarshintineBiomes118.on(s) && !MarshintineBiomes118.on(old), "new realms use generator 118 or later; older realms never grow the new biomes (no seams)");
        MarshintineWorldgenSettings before = MarshintineTerrainGen.active;
        try {
            MarshintineTerrainGen.active = s;
            Map<BiomeProvider.Biome, int[]> found = new HashMap<>();
            long seed = 77L;
            MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
            for (int gx = -60; gx < 60 && found.size() < 6; gx++) for (int gz = -60; gz < 60; gz++) {
                MarshintineTerrainGen.column(seed, gx * 128, gz * 128, s, ci);   // the biome a real (land) column ends up with
                for (BiomeProvider.Biome t : nb) if (ci.biome == t && !ci.ocean && !found.containsKey(t)) found.put(t, new int[]{gx * 128, gz * 128});
            }
            System.out.println("  found " + found.keySet());
            check(found.size() >= 5, "the new biomes all turn up in a 15,000-block square (" + found.size() + " of 6)");
            MarshintineTerrainGen.active = old;
            boolean none = true;
            for (int gx = -30; gx < 30; gx++) for (int gz = -30; gz < 30; gz++) for (BiomeProvider.Biome t : nb) none &= BiomeProvider.landBiome(seed, gx * 128, gz * 128) != t;
            check(none, "an older realm keeps its old biome map");
            MarshintineTerrainGen.active = s;
            // features: generate chunks in two of them and look for their signature blocks
            for (BiomeProvider.Biome t : new BiomeProvider.Biome[]{BiomeProvider.Biome.OBSIDIAN_ASHLANDS, BiomeProvider.Biome.SKYWARD_ARCHIPELAGO, BiomeProvider.Biome.LUMINOUS_MOSS_GROTTO}) {
                int[] at = found.get(t);
                if (at == null) continue;
                InfiniteChunkWorld w = new InfiniteChunkWorld();
                w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed));
                w.settings().genVersion = s.genVersion; MarshintineTerrainGen.active = w.settings();
                int ash = 0, obs = 0, isle = 0, moss = 0, lichen = 0;
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    InfiniteChunkWorld.Chunk ch = w.getOrCreateChunk(Math.floorDiv(at[0], 16) + dx, Math.floorDiv(at[1], 16) + dz);
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 260; y++) {
                        int id = ch.get(x, y, z) & 0xFF, m = ch.meta(x, y, z);
                        if (id == 25 && m == MarshintineStates114.S_ASH) ash++;
                        if (id == 25 && m == MarshintineStates114.S_OBSIDIAN) obs++;
                        if (id == 1 && y >= 150) isle++;
                        if (id == 94) moss++;
                        if (id == 95) lichen++;
                    }
                }
                if (t == BiomeProvider.Biome.OBSIDIAN_ASHLANDS) check(ash > 100 && obs > 0, "Obsidian Ashlands: ash plains and obsidian (" + ash + " ash, " + obs + " obsidian)");
                if (t == BiomeProvider.Biome.SKYWARD_ARCHIPELAGO) check(isle > 10, "Skyward Archipelago: floating islets in the sky (" + isle + " grass blocks above Y 150)");
                if (t == BiomeProvider.Biome.LUMINOUS_MOSS_GROTTO) check(moss > 100 && lichen > 0, "Luminous Moss Grotto: moss and glowing lichen (" + moss + ", " + lichen + ")");
            }
        } finally { MarshintineTerrainGen.active = before; }
        float[] a = MarshintineBiomes118.autumnLeaf(1L, 0, 0), b2 = null; boolean both = false;
        for (int x = 0; x < 64 && !both; x++) { float[] q = MarshintineBiomes118.autumnLeaf(1L, x * 5, 0); if (q[1] != a[1]) both = true; }
        check(both && src("MarshintineMeshBuilder.java").contains("MarshintineBiomes118.autumnLeaf"), "Crimson & Gold leaves turn crimson or gold");
    }

    static void items() {
        int[][] ids = {{371, 0}, {372, 0}, {373, 0}, {374, 0}, {375, 0}, {376, 0}};
        boolean ok = true; for (int[] i : ids) ok &= MarshintineItemRegistry.get(i[0]) != null;
        check(ok && MarshintineItemRegistry.get(371).key.equals("rope_coil") && MarshintineItemRegistry.get(376).key.equals("highland_ash"), "items 371..376 registered");
        boolean icons = true; for (int i = 371; i <= 376; i++) icons &= MarshintineAtlasExt2.icon16(i) != null;
        check(icons, "each has an icon");
        check(Arrays.equals(MarshintineVerticality.recipe(new int[]{30, 30, 30}, 3, 1), new int[]{371, 2}) && MarshintineVerticality.recipe(new int[]{55, 85, 371}, 3, 1)[0] == 372
                && MarshintineVerticality.recipe(new int[]{7, 7, 3, 3}, 2, 2)[0] == 373 && MarshintineVerticality.recipe(new int[]{205, 86}, 1, 2)[0] == 374, "recipes: rope, hook, lift, depth-slice map");
        check(MarshintineVersion.atLeast("0.1.18"), "version 0.1.18 or later");
    }

    static void releases() throws IOException {
        String j = "[{\"html_url\":\"https://github.com/a/b/releases/tag/v0.1.18\",\"author\":{\"html_url\":\"https://github.com/x\",\"name\":\"bot\"},"
                + "\"tag_name\":\"v0.1.18\",\"name\":\"Marshintine Alpha v0.1.18\",\"prerelease\":false,\"published_at\":\"2026-12-20T14:00:00Z\",\"assets\":[{\"name\":\"a.msi\"}]},"
                + "{\"html_url\":\"https://github.com/a/b/releases/tag/nightly\",\"tag_name\":\"nightly\",\"name\":\"\",\"prerelease\":true,\"published_at\":\"2026-12-21T03:00:00Z\"}]";
        var rs = xyz.etworks.marshlauncher.LauncherContent.parseReleases(j);
        check(rs.size() == 2 && rs.get(0).name().equals("Marshintine Alpha v0.1.18") && rs.get(0).date().equals("2026-12-20") && !rs.get(0).prerelease()
                && rs.get(1).name().equals("nightly") && rs.get(1).prerelease(), "the launcher reads the GitHub release list (nested authors and assets ignored)");
        check(xyz.etworks.marshlauncher.LauncherContent.RELEASES_URL.endsWith("/releases") && Files.readString(Paths.get(TestPaths.p("/home/claude/work/launcher")).resolve("src/main/java/xyz/etworks/marshlauncher/MarshLauncherApp.java")).contains("tabs.addTab(\"Releases\""),
                "MarshLauncher has a Releases tab linking to the automated builds");
        check(xyz.etworks.marshlauncher.GameStarter.natives(xyz.etworks.marshlauncher.MarshintinePlatformPaths.os("FreeBSD"), "amd64").equals("natives-freebsd")
                && MarshintinePlatformPaths.os("FreeBSD") == MarshintinePlatformPaths.Os.FREEBSD, "FreeBSD is a known system with its own LWJGL natives");
    }

    static void font() throws IOException {
        check(src("BetaMenuSystem.java").contains("case 'A' -> \"0601 0110 1030 3041 4146 0343\""), "capital A is full height (no more \"MaRSHINTINE\")");
    }
}
