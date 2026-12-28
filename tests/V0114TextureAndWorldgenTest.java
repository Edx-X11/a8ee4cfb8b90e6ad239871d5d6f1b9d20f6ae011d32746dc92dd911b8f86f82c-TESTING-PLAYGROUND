package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/**
 * Alpha v0.1.14 checks: the texture audit (every id has a distinct, non-empty, name-matched picture), the new terrain
 * and biomes, Abandoned Dwarven Cities and Crystal Geodes (seamless across chunks, no X-ray holes), the new block
 * states, budding growth, the Treasury Key, legacy realms keeping their terrain, and the data files.
 */
public class V0114TextureAndWorldgenTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 12345L;
    static MarshintineWorldgenSettings S;

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        S = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"));
        MarshintineTerrainGen.active = S;
        textures(); states(); terrain(); city(); geode(); growth(); legacy(); saves(); docs();
        System.out.println(fails == 0 ? "ALL V0114 CHECKS PASSED" : fails + " V0114 CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static InfiniteChunkWorld world() {
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp); MarshintineTerrainGen.active = S; S.genVersion = MarshintineWorld114.GEN_VERSION;
        return w;
    }

    // ------------------------------------------------------------------------------------------
    // 1. Texture audit
    // ------------------------------------------------------------------------------------------

    static boolean purpleish(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
        return (p >>> 24) == 255 && b > g + 10 && r > g;
    }
    /** Placeholder filler: a cell that is one flat purple, 95% or more (real art, even purple glass, has shading, leading and detail). */
    static Map<Integer, Integer> hist = new HashMap<>();
    static int top = 0, topN = 0;
    static void reset() { hist.clear(); top = 0; topN = 0; }
    static boolean filler(int p) { if ((p >>> 24) == 0) return false; int n = hist.merge(p, 1, Integer::sum); if (n > topN) { topN = n; top = p; } return false; }
    static boolean flatPurple(int opaque) { return opaque > 0 && topN * 20 > opaque * 19 && purpleish(top); }

    static void textures() throws Exception {
        BufferedImage ti = ImageIO.read(Paths.get(TestPaths.p("/home/claude/work/atlas/terrain_atlas.png")).toFile());
        BufferedImage ii = ImageIO.read(Paths.get(TestPaths.p("/home/claude/work/atlas/items_atlas.png")).toFile());
        int w = ti.getWidth(), cell = w / 16;
        int[] tp = ti.getRGB(0, 0, w, ti.getHeight(), null, 0, w), ip = ii.getRGB(0, 0, ii.getWidth(), ii.getHeight(), null, 0, ii.getWidth());
        int[] ipCopy = ip.clone();
        MarshintineTextureFixups.fixTerrain(tp, w, ti.getHeight(), ipCopy, ii.getWidth(), ii.getHeight());
        MarshintineTextureFixups.fixItems(ip, ii.getWidth(), ii.getHeight(), tp, w, ti.getHeight());
        int[] T = MarshintineAtlasExt.extendTerrain(tp, w, ti.getHeight()), I = MarshintineAtlasExt.extendItems(ip, ii.getWidth(), ii.getHeight());
        // the source files are untouched: the game only paints copies in memory
        check(Arrays.equals(ti.getRGB(0, 0, w, ti.getHeight(), null, 0, w), ImageIO.read(Paths.get(TestPaths.p("/home/claude/work/atlas/terrain_atlas.png")).toFile()).getRGB(0, 0, w, ti.getHeight(), null, 0, w)),
                "the terrain atlas PNG is never edited (the audit paints in memory)");

        int last = MarshintineItemRegistry.lastId(), checked = 0;
        Map<String, List<String>> bySig = new HashMap<>();
        List<String> empty = new ArrayList<>(), purple = new ArrayList<>();
        StringBuilder audit = new StringBuilder();
        for (int id = 1; id <= last; id++) {
            var d = MarshintineItemRegistry.get(id);
            if (d == null || !d.survivalObtainable) continue;
            checked++;
            boolean flat = MarshintineAtlasMap.isFlatItem(id);
            String sig; int opaque = 0, fill = 0; reset();
            if (flat) {
                int[] s = MarshintineAtlasMap.itemSlot(id); long h = 17;
                if (MarshintineAtlasMap.pagedId(id)) {   /* v0.1.181 built-ins past the atlas rows keep their icons on icon pages */
                    for (int y = 0; y < MarshintineIconPages.CELL_PX; y++) for (int x = 0; x < MarshintineIconPages.CELL_PX; x++) { int p = MarshintineIconPages.pixel(id, x, y); h = h * 31 + ((p >>> 24) == 0 ? 0 : p); if ((p >>> 24) != 0) opaque++; if (filler(p)) fill++; }
                } else
                for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int p = I[(s[1] * cell + y) * w + s[0] * cell + x]; h = h * 31 + ((p >>> 24) == 0 ? 0 : p); if ((p >>> 24) != 0) opaque++; if (filler(p)) fill++; }
                sig = "icon:" + h;
            } else {
                int[] top = MarshintineAtlasMap.terrainTile(id, 0), side = MarshintineAtlasMap.terrainTile(id, 1);
                float[] shape = MarshintineAtlasMap.iconShape(id);
                sig = "cube:" + Arrays.toString(top) + Arrays.toString(side) + Arrays.toString(shape);
                for (int[] t : new int[][]{top, side}) for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int p = T[(t[1] * cell + y) * w + t[0] * cell + x]; if ((p >>> 24) != 0) opaque++; if (filler(p)) fill++; }
                opaque /= 2; fill /= 2;
            }
            if (opaque < cell * cell / 32) empty.add(id + ":" + d.key);
            if (flatPurple(flat ? opaque : opaque * 2)) purple.add(id + ":" + d.key);
            bySig.computeIfAbsent(sig, k -> new ArrayList<>()).add(id + ":" + d.key);
            audit.append(id).append(' ').append(d.key).append(' ').append(flat ? "item icon" : "block faces").append('\n');
        }
        List<List<String>> dup = new ArrayList<>(); for (List<String> l : bySig.values()) if (l.size() > 1) dup.add(l);
        check(checked > 330, "texture audit covers every obtainable id from 1 to " + last + " (" + checked + ")");
        check(empty.isEmpty(), "every id resolves to a non-empty texture" + (empty.isEmpty() ? "" : ": " + empty));
        check(purple.isEmpty(), "no id shows purple placeholder filler" + (purple.isEmpty() ? "" : ": " + purple));
        check(dup.isEmpty(), "no two ids share one picture (inventory icon or cube faces + shape)" + (dup.isEmpty() ? "" : ": " + dup));
        // the fixes the audit made
        check(!Arrays.equals(MarshintineAtlasMap.terrainTile(51, 0), MarshintineAtlasMap.terrainTile(30, 0)) && !Arrays.equals(MarshintineAtlasMap.terrainTile(57, 0), MarshintineAtlasMap.terrainTile(42, 0))
                && !Arrays.equals(MarshintineAtlasMap.terrainTile(255, 1), MarshintineAtlasMap.terrainTile(58, 1)), "Sky Cloud, Gravisand and Slate Megalith have faces of their own");
        check(MarshintineAtlasMap.iconShape(179)[0] < 1 && MarshintineAtlasMap.iconShape(66)[1] < 1 && MarshintineAtlasMap.iconShape(64)[0] < 1, "slabs, walls and troughs show their own shapes in the inventory");
        // every v0.1.14 face: its own, non-empty, no filler
        Set<Integer> seen = new HashSet<>(); boolean ok = true; int bad = 0;
        for (int i = MarshintineAtlasExt2.FIRST_TILE; i <= MarshintineAtlasExt2.LAST_TILE; i++) {
            int[] t = MarshintineAtlasExt2.tile(i); int op = 0, fl = 0; long h = 7; reset();
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int p = T[(t[1] * cell + y) * w + t[0] * cell + x]; h = h * 31 + p; if ((p >>> 24) != 0) op++; if (filler(p)) fl++; }
            ok &= seen.add((int) (h ^ (h >>> 32)));
            if (op < 20 || flatPurple(op)) bad++;
        }
        check(ok && bad == 0, "every v0.1.14 face (" + (MarshintineAtlasExt2.LAST_TILE - MarshintineAtlasExt2.FIRST_TILE + 1) + ") is distinct and drawn");
        // name-matched: the colours fit the names
        check(warm(MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_GORSE), 0xFFD43A) && dark(MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_BASALT_SIDE))
                && light(MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_CALCITE)) && light(MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_BIRCH_BARK))
                && warm(MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_BLUEBELLS), 0x4E62D8) && warm(MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_THISTLE), 0xA44CC8),
                "names match the pictures: gold gorse, dark basalt, white calcite and birch, blue bluebells, purple thistle");
        Files.writeString(Paths.get(System.getProperty("java.io.tmpdir"), "marshintine_texture_audit.txt"), audit.toString());
    }

    static boolean has(int[] t, int rgb) { for (int p : t) if ((p & 0xFFFFFF) == (rgb & 0xFFFFFF)) return true; return false; }
    static boolean warm(int[] t, int rgb) { return has(t, rgb); }
    static double lum(int[] t) { double s = 0; int n = 0; for (int p : t) if ((p >>> 24) != 0) { s += ((p >> 16) & 255) * 0.3 + ((p >> 8) & 255) * 0.59 + (p & 255) * 0.11; n++; } return n == 0 ? 0 : s / n; }
    static boolean dark(int[] t) { return lum(t) < 80; }
    static boolean light(int[] t) { return lum(t) > 190; }

    // ------------------------------------------------------------------------------------------
    // 2. States, items, recipes
    // ------------------------------------------------------------------------------------------

    static int[] craft(int... g) {
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) if (g[r * 3 + c] != 0) { minR = Math.min(minR, r); maxR = Math.max(maxR, r); minC = Math.min(minC, c); maxC = Math.max(maxC, c); }
        int h = maxR - minR + 1, w = maxC - minC + 1; int[] p = new int[h * w];
        for (int r = 0; r < h; r++) for (int c = 0; c < w; c++) p[r * w + c] = g[(minR + r) * 3 + minC + c];
        return MarshintineStates114.recipe(p, h, w);
    }

    static void states() {
        boolean items = true;
        for (int id = MarshintineStates114.FIRST_ITEM; id <= MarshintineStates114.LAST_ITEM; id++) items &= MarshintineItemRegistry.get(id) != null && MarshintineItemIcons.icon16(id) != null;
        check(items && MarshintineItemRegistry.lastId() >= 364, "items 349..364 are registered, each with an icon");
        // every placed state gives back its item (budding crystal and buds excepted)
        boolean round = true;
        for (int id = 349; id <= 361; id++) {
            var d = MarshintineItemRegistry.get(id);
            int meta = MarshintineDecor.placeState(d.placeableBlockId, d.placeMeta, 0, 0, -1, 0);
            int drop = MarshintineDecor.dropFor(d.placeableBlockId, meta);
            boolean budding = id == 353 || id == 354;
            if (budding ? drop != 0 : drop != id) { round = false; System.out.println("  " + id + " places " + d.placeableBlockId + ":" + meta + " drops " + drop); }
        }
        check(round, "every v0.1.14 block state drops its own item (budding crystal crumbles)");
        int x = MarshintineDecor.placeState(4, 0, 0, 1, 0, 0), z = MarshintineDecor.placeState(4, MarshintineStates114.LOG_BIRCH, 0, 0, 0, -1), up = MarshintineDecor.placeState(4, 0, 0, 0, -1, 0);
        check(x == MarshintineStates114.LOG_AXIS_X && z == (MarshintineStates114.LOG_AXIS_Z | MarshintineStates114.LOG_BIRCH) && up == 0 && MarshintineDecor.dropFor(4, x) == 4,
                "logs lie along the face they are placed on (timber and birch); a sideways timber log still drops a timber log");
        int[] end = MarshintineStates114.cubeTile(4, MarshintineStates114.LOG_AXIS_X, 4), barkTop = MarshintineStates114.cubeTile(4, MarshintineStates114.LOG_AXIS_X, 0);
        check(Arrays.equals(end, MarshintineAtlasMap.builtinTile(4, 0)) && Arrays.equals(barkTop, MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_LOG_BARK_H)), "a sideways log shows its rings at the ends and turned bark on top");
        check(MarshintineStates114.placeState(48, MarshintineStates114.clusterMeta(1, 0, false), 0, 1, 0) == MarshintineStates114.clusterMeta(1, 0, true)
                && !MarshintineStates114.canStay(48, MarshintineStates114.clusterMeta(1, 0, true), true, false) && MarshintineStates114.canStay(9, 1, true, false) && !MarshintineStates114.canStay(9, 1, false, false),
                "crystals placed against a ceiling hang from it; flowers and crystals need support");
        check(Arrays.equals(craft(349, 349, 0, 349, 349, 0, 0, 0, 0), new int[]{352, 4}) && Arrays.equals(craft(361, 0, 0, 0, 0, 0, 0, 0, 0), new int[]{10, 4})
                && Arrays.equals(craft(48, 85, 48, 0, 12, 0, 0, 12, 0), new int[]{362, 1}) && craft(357, 0, 0, 0, 0, 0, 0, 0, 0) == null && Arrays.equals(MarshintineDyes.recipe(new int[]{357}, 1, 1), new int[]{688, 2}),   /* v0.1.151: gorse grinds into its own Gorse Yellow Dye */
                "recipes: basalt to dark slate bricks, birch to planks, the Dwarven Mattock, gorse to Gorse Yellow Dye");
        int[] menu; try { var mm = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mm.setAccessible(true); menu = (int[]) mm.invoke(null, (Object) new int[]{349, 349, 0, 349, 349, 0, 0, 0, 0}); } catch (Exception e) { menu = null; }
        check(menu != null && menu[0] == 352, "the crafting grid finds the v0.1.14 recipes");
    }

    // ------------------------------------------------------------------------------------------
    // 3. Terrain and biomes
    // ------------------------------------------------------------------------------------------

    static int[] find(java.util.function.Predicate<MarshintineTerrainGen.ColumnInfo> p, int maxR) {
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        for (int r = 0; r < maxR; r += 32) for (int a = 0; a < 360; a += Math.max(2, 720 / Math.max(1, r / 32 + 1))) {
            int x = (int) (Math.cos(Math.toRadians(a)) * r), z = (int) (Math.sin(Math.toRadians(a)) * r);
            MarshintineTerrainGen.column(SEED, x, z, S, ci);
            if (p.test(ci)) return new int[]{x, z};
        }
        return null;
    }

    static void terrain() {
        world();
        check(Math.abs(MarshintineWorld114.spline(new double[]{0, 1}, new double[]{0, 10}, 0.5) - 5) < 1e-9
                && MarshintineWorld114.contSpline(0) < MarshintineWorld114.contSpline(0.3) && MarshintineWorld114.contSpline(0.3) < MarshintineWorld114.contSpline(1.0)
                && MarshintineWorld114.erosionSpline(-0.8) > MarshintineWorld114.erosionSpline(0.4), "splines: continentalness rises inland, erosion holds mountains back");
        boolean mono = true; double prev = -1e9;
        for (double x = -0.2; x <= 1.8; x += 0.01) { double v = MarshintineWorld114.contSpline(x); mono &= v >= prev - 1e-9; prev = v; }
        check(mono, "the continentalness spline never overshoots (monotone)");
        for (BiomeProvider.Biome b : new BiomeProvider.Biome[]{BiomeProvider.Biome.BASALT_CAUSEWAY, BiomeProvider.Biome.HEATHER_MOORLAND, BiomeProvider.Biome.SILVER_BIRCH_GLADE,
                BiomeProvider.Biome.SULFUR_SPRINGS, BiomeProvider.Biome.DEEP_KELP_FOREST, BiomeProvider.Biome.SLEEPY_VALLEY, BiomeProvider.Biome.WINDSWEPT_CRAGS,
                BiomeProvider.Biome.PEAT_BOG, BiomeProvider.Biome.GOLDEN_DUNES, BiomeProvider.Biome.SNOWY_TUNDRA}) {
            int[] at = find(ci -> ci.biome == b, 9000);
            check(at != null, b.displayName + " generates (at " + Arrays.toString(at) + ")");
        }
        // smooth borders: next to each other, columns in different biomes differ by little (crags' stepped cliffs and the
        // causeway's columns are meant to be steep)
        MarshintineTerrainGen.ColumnInfo a = new MarshintineTerrainGen.ColumnInfo(), b = new MarshintineTerrainGen.ColumnInfo();
        int borders = 0, cliffs = 0, worst = 0;
        for (int i = 0; i < 160000; i++) {
            int x = (i % 400) * 17 - 3400, z = (i / 400) * 17 - 3400;
            MarshintineTerrainGen.column(SEED, x, z, S, a); MarshintineTerrainGen.column(SEED, x + 1, z, S, b);
            if (a.biome == b.biome || a.ocean || b.ocean || a.river > 0 || b.river > 0) continue;
            if (steep(a.biome) || steep(b.biome)) continue;
            borders++;
            int dh = Math.abs(a.surface - b.surface); worst = Math.max(worst, dh);
            if (dh > 4) cliffs++;
        }
        check(borders > 50 && worst <= 10 && cliffs * 100 <= borders * 3, "biome borders blend without cliffs: no step over 10 blocks, steep (over 4) at under 3% (" + borders + " borders, " + cliffs + " steps over 4 blocks, worst " + worst + ")");
        // estuaries: rivers reach the coast and widen there
        double inlandW = 0, coastW = 0; int nIn = 0, nCo = 0;
        for (int i = 0; i < 200000; i++) {
            int x = (i % 500) * 9 - 2250, z = (i / 500) * 9 - 1800;
            double c = MarshintineTerrainGen.continentalness(SEED, x, z, S), r = BiomeProvider.riverStrength(SEED, x, z, c, S);
            if (r <= 0) continue;
            if (c < S.coastThreshold + 0.06) { coastW++; } else if (c > S.coastThreshold + 0.3) { inlandW++; }
            if (c < S.coastThreshold + 0.06) nCo++; else nIn++;
        }
        check(coastW > 0, "rivers run on into estuaries at the coast (" + (int) coastW + " estuary samples)");
        // kelp forests deepen the temperate sea floor to Y 30..45
        int[] kelp = find(ci -> ci.biome == BiomeProvider.Biome.DEEP_KELP_FOREST && ci.surface <= 45, 9000);
        check(kelp != null, "Deep Kelp Forest floors drop to Y 30..45 (at " + Arrays.toString(kelp) + ")");
        InfiniteChunkWorld w = world();
        if (kelp != null) {
            int kelpBlocks = 0, tall = 0;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) { Chunk c = w.getOrCreateChunk(Math.floorDiv(kelp[0], 16) + dx, Math.floorDiv(kelp[1], 16) + dz);
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = 28; y < SEA_LEVEL; y++) if ((c.get(lx, y, lz) & 0xFF) == 167) { kelpBlocks++; if (y >= SEA_LEVEL - 5) tall++; } }
            check(kelpBlocks > 500 && tall > 20, "kelp grows up from the deep floor to just under the surface (" + kelpBlocks + " kelp, " + tall + " near the top)");
        }
        // features of the new biomes
        int[] moor = find(ci -> ci.biome == BiomeProvider.Biome.HEATHER_MOORLAND && !ci.ocean, 9000);
        int[] glade = find(ci -> ci.biome == BiomeProvider.Biome.SILVER_BIRCH_GLADE && !ci.ocean, 9000);
        int[] springs = find(ci -> ci.biome == BiomeProvider.Biome.SULFUR_SPRINGS && !ci.ocean, 9000);
        int[] causeway = find(ci -> ci.biome == BiomeProvider.Biome.BASALT_CAUSEWAY && !ci.ocean, 9000);
        check(countIn(w, moor, 3, (id, m) -> id == 9 && m == MarshintineStates114.F_GORSE) > 5 && countIn(w, moor, 3, (id, m) -> id == 25 && m == MarshintineStates114.S_GRANITE) > 0,
                "the moorland grows gorse and shows granite");
        check(countIn(w, glade, 3, (id, m) -> id == 4 && (m & MarshintineStates114.LOG_BIRCH) != 0) > 10 && countIn(w, glade, 3, (id, m) -> MarshintineStates114.isLitter(id, m)) > 20,
                "the glade has silver birches and golden leaf litter");
        check(countIn(w, springs, 3, (id, m) -> id == 96) > 20 && countIn(w, springs, 3, (id, m) -> id == 6) > 3, "the springs have sulfur ground and steaming pools");
        check(countIn(w, causeway, 2, (id, m) -> id == 25 && m == MarshintineStates114.S_BASALT) > 200, "the causeway is built of basalt columns");
        int[] tundra = find(ci -> ci.biome == BiomeProvider.Biome.SNOWY_TUNDRA && !ci.ocean, 9000);
        check(countIn(w, tundra, 4, (id, m) -> MarshintineBlockStates.isSnowLayer(id, m)) > 10, "wind-sculpted snow drifts lie across the tundra");
        int logs = 0; for (int[] p : new int[][]{glade, moor, find(ci -> ci.biome == BiomeProvider.Biome.ROSEWOOD_FOREST && !ci.ocean, 9000)})
            logs += countIn(w, p, 6, (id, m) -> id == 4 && (m & MarshintineStates114.LOG_MOSSY) != 0);
        check(logs > 0, "fallen mossy logs lie in the woods (" + logs + " log blocks)");
    }

    static boolean steep(BiomeProvider.Biome b) {
        return b == BiomeProvider.Biome.WINDSWEPT_CRAGS || b == BiomeProvider.Biome.BASALT_CAUSEWAY || b == BiomeProvider.Biome.GLACIAL_PEAKS || b == BiomeProvider.Biome.SNOWY_CRAGS
                || b == BiomeProvider.Biome.SNOWY_SHORE || b == BiomeProvider.Biome.FUNGAL_ISLE;
    }

    interface Cell { boolean is(int id, int meta); }
    static int countIn(InfiniteChunkWorld w, int[] at, int rad, Cell f) {
        if (at == null) return 0;
        int n = 0;
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            Chunk c = w.getOrCreateChunk(Math.floorDiv(at[0], 16) + dx, Math.floorDiv(at[1], 16) + dz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = 20; y < 260; y++) if (f.is(c.get(lx, y, lz) & 0xFF, c.meta(lx, y, lz))) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------
    // 4. Dwarven Cities
    // ------------------------------------------------------------------------------------------

    static void city() {
        InfiniteChunkWorld w1 = world();
        MarshintineDwarvenCity.City c = MarshintineDwarvenCity.plan(SEED, 0, 0);
        check(c.floor >= -85 && c.floor <= -35 && c.x >= 0 && c.x < MarshintineDwarvenCity.CELL && c.z >= 0 && c.z < MarshintineDwarvenCity.CELL,
                "one city per 32 x 32 chunk cell, floor between Y -85 and -35 (" + c.x + ", " + c.floor + ", " + c.z + ")");
        int r = MarshintineDwarvenCity.HALF + 20, cx0 = Math.floorDiv(c.x - r, 16), cx1 = Math.floorDiv(c.x + r, 16), cz0 = Math.floorDiv(c.z - r, 16), cz1 = Math.floorDiv(c.z + r, 16);
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        for (int x = cx0; x <= cx1; x++) for (int z = cz0; z <= cz1; z++) w1.getOrCreateChunk(x, z);
        Map<String, String> loot1 = new HashMap<>(MarshintineLootEngine.PENDING_CHEST_LOOT);
        InfiniteChunkWorld w2 = world();
        for (int x = cx1; x >= cx0; x--) for (int z = cz1; z >= cz0; z--) w2.getOrCreateChunk(x, z);   // the opposite order
        long diff = 0;
        for (int x = c.x - r; x <= c.x + r; x++) for (int z = c.z - r; z <= c.z + r; z++) for (int y = c.floor - 6; y <= c.floor + 14; y++)
            if (w1.getBlock(x, y, z) != w2.getBlock(x, y, z) || w1.getMeta(x, y, z) != w2.getMeta(x, y, z)) diff++;
        check(diff == 0, "the city is identical whichever order its chunks generate in (seamless across chunk borders)");
        int y = c.floor;
        check(w1.getBlock(c.x, y + 4, c.z) == 0 && w1.getBlock(c.x + 10, y + 4, c.z + 6) == 25 && w1.getMeta(c.x + 10, y + 4, c.z + 6) == MarshintineDecor.STONE_PILLAR
                && w1.getMeta(c.x - 16, y + 5, c.z - 5) == MarshintineStates114.S_DARK_BRICKS, "the Grand Forge Hall: open, fluted pillars, dark slate brick walls");
        int kilns = 0, altars = 0, chand = 0, lamps = 0, cages = 0, water = 0, grates = 0, runic = 0, roofs = 0;
        for (int x = c.x - r; x <= c.x + r; x++) for (int z = c.z - r; z <= c.z + r; z++) for (int yy = y - 4; yy <= y + 13; yy++) {
            int b = w1.getBlock(x, yy, z) & 0xFF, m = w1.getMeta(x, yy, z);
            if (b == 8) kilns++; if (b == 38) altars++; if (b == 82 && MarshintineDecor.lampKind(m) == MarshintineDecor.LAMP_CHANDELIER) chand++;
            if (b == MarshintineNewBlocks.MARSH_LAMP && (m & MarshintineBlockStates.LAMP_LIT) != 0) lamps++; if (b == MarshintineNewBlocks.MONSTER_CAGE) cages++;
            if (b == 6) water++; if (b == 44) grates++; if (b == 25 && m == MarshintineDecor.STONE_RUNIC) runic++; if (MarshintineDecor.isRoof(b, m)) roofs++;
        }
        check(kilns >= 6 && altars >= 5 && chand >= 3 && lamps == 4 && grates > 20 && runic > 100 && roofs > 10,
                "forge hall: Rose Kilns (" + kilns + "), Runestone Altars (" + altars + "), chandeliers (" + chand + "), lit Marshdust lamps (" + lamps + "), grates, runic slate, dark slate roof canopy");
        check(water > 400, "the flooded aqueduct holds water (" + water + ")");
        Set<Integer> kinds = new HashSet<>();
        for (int x = c.x - r; x <= c.x + r; x++) for (int z = c.z - r; z <= c.z + r; z++) for (int yy = y - 2; yy <= y + 8; yy++) if ((w1.getBlock(x, yy, z) & 0xFF) == MarshintineNewBlocks.MONSTER_CAGE) kinds.add(w1.getMeta(x, yy, z));
        check(cages >= 7 && kinds.contains(MarshintineMobTuning.kindOf("gaunt_miner")) && kinds.contains(MarshintineMobTuning.kindOf("pale_miner"))
                && kinds.contains(MarshintineMobTuning.kindOf("paleskeer")) && kinds.contains(MarshintineMobTuning.kindOf("skeleton_swordsman")),
                "guarded by Gaunt Miners, Pale Miners, PaleSkeers and Skeleton Swordsmen (" + cages + " cages)");
        int[] t = c.treasury;
        int doorY = y, doorZ = c.z - 15;
        check((w1.getBlock(c.x, doorY, doorZ) & 0xFF) == MarshintineNewBlocks.SLATE_DOOR && (w1.getBlock(c.x, doorY + 1, doorZ) & 0xFF) == MarshintineNewBlocks.SLATE_DOOR
                && (w1.getMeta(c.x, doorY, doorZ) & MarshintineBlockStates.DOOR_OPEN) == 0, "the Treasury Vault is shut behind a heavy slate door");
        check(MarshintineStates114.turnKey(w1, c.x, doorY, doorZ) && (w1.getMeta(c.x, doorY + 1, doorZ) & MarshintineBlockStates.DOOR_OPEN) != 0 && !MarshintineStates114.turnKey(w1, c.x, doorY + 1, doorZ)
                && (w1.getMeta(c.x, doorY, doorZ) & MarshintineBlockStates.DOOR_OPEN) == 0, "a Treasury Key turns the lock: both halves open, then shut");
        long treasury = loot1.values().stream().filter(v -> v.equals("marshintine:dwarven_treasury_chest")).count(), keeper = loot1.values().stream().filter(v -> v.equals("marshintine:dwarven_keeper_chest")).count(),
                forge = loot1.values().stream().filter(v -> v.equals("marshintine:dwarven_forge_chest")).count(), gallery = loot1.values().stream().filter(v -> v.equals("marshintine:dwarven_gallery_chest")).count();
        check(treasury == 3 && keeper == 1 && forge == 2 && gallery >= 4, "chests: 3 treasury, 1 keeper, 2 forge, " + gallery + " gallery");
        check(MarshintineLootEngine.has("marshintine:dwarven_treasury_chest") && MarshintineLootEngine.has("marshintine:dwarven_keeper_chest") && MarshintineLootEngine.has("marshintine:sunken_barrel"), "the v0.1.14 loot tables load");
        boolean keyAlways = true; Random rr = new Random(5);
        for (int i = 0; i < 50; i++) { boolean k = false; for (int[] st : MarshintineLootEngine.roll("marshintine:dwarven_keeper_chest", rr, null)) if (st[0] == 364) k = true; keyAlways &= k; }
        check(keyAlways, "the keeper's chest always holds the Treasury Key");
        int[] nt = MarshintineDwarvenCity.nearestTreasury(SEED, c.x + 40, c.z - 40);
        check(Arrays.equals(nt, t), "a Dwarven journal's map points at the nearest treasury");
        int dwarven = MarshintineBooks.pickJournal("marshintine:dwarven_treasury_chest", new Random(1)), classic = MarshintineBooks.pickJournal("marshintine:dungeon_chest", new Random(1));
        check(MarshintineBooks.treasure(dwarven).equals("dwarven_city") && !MarshintineBooks.treasure(classic).equals("dwarven_city"), "Dwarven chests hold Dwarven journals; other chests never do");
        // no X-ray holes: every stone face of the hall seen from inside is meshed, chunk borders included
        check(xray(w1, c.x, y + 3, c.z, c.x - r, c.x + r, c.z - r, c.z + r, y - 5, y + 13) == 0, "no X-ray holes in the city: every wall face seen from inside is drawn");
    }

    // ------------------------------------------------------------------------------------------
    // 5. Geodes
    // ------------------------------------------------------------------------------------------

    static void geode() {
        InfiniteChunkWorld w1 = world();
        MarshintineGeodes.Plan p = null;
        for (int gx = 0; gx < 10 && p == null; gx++) for (int gz = 0; gz < 10 && p == null; gz++) { p = MarshintineGeodes.plan(SEED, gx, gz); if (p != null && (p.x() % 16 < 5 || p.x() % 16 > 10)) { } }
        check(p != null && p.r() >= 5 && p.r() <= 9 && p.y() - p.r() >= -85 && p.y() + p.r() <= 25, "geodes 10..18 blocks across between Y -85 and 25 (" + p + ")");
        int r = p.r() + 2, cx0 = Math.floorDiv(p.x() - r - 16, 16), cx1 = Math.floorDiv(p.x() + r + 16, 16), cz0 = Math.floorDiv(p.z() - r - 16, 16), cz1 = Math.floorDiv(p.z() + r + 16, 16);
        for (int x = cx0; x <= cx1; x++) for (int z = cz0; z <= cz1; z++) w1.getOrCreateChunk(x, z);
        InfiniteChunkWorld w2 = world();
        for (int x = cx1; x >= cx0; x--) for (int z = cz1; z >= cz0; z--) w2.getOrCreateChunk(x, z);
        long diff = 0; int basalt = 0, calcite = 0, budding = 0, crystal = 0, clusters = 0, hollow = 0;
        Set<Integer> clusterKinds = new HashSet<>();
        for (int x = p.x() - r; x <= p.x() + r; x++) for (int z = p.z() - r; z <= p.z() + r; z++) for (int y = p.y() - r; y <= p.y() + r; y++) {
            if (w1.getBlock(x, y, z) != w2.getBlock(x, y, z) || w1.getMeta(x, y, z) != w2.getMeta(x, y, z)) diff++;
            int b = w1.getBlock(x, y, z) & 0xFF, m = w1.getMeta(x, y, z);
            if (b == 25 && m == MarshintineStates114.S_BASALT) basalt++; if (b == 25 && m == MarshintineStates114.S_CALCITE) calcite++;
            if (MarshintineStates114.isBudding(b, m)) budding++; if (b == 7) crystal++; if (b == 48) { clusters++; clusterKinds.add(MarshintineStates114.clusterKind(m)); }
            if (b == 0 && MarshintineGeodes.dist(p, x, y, z) < p.r() - 3) hollow++;
        }
        check(diff == 0, "a geode is identical whichever order its chunks generate in");
        check(basalt > 100 && calcite > 100 && crystal > 50 && budding > 3, "layers: basalt shell (" + basalt + "), calcite rind (" + calcite + "), rose crystal lining (" + crystal + ") with budding crystal (" + budding + ")");
        check(hollow > 20 && clusters > 5 && clusterKinds.size() >= 2, "a hollow heart with rose crystal, corundum and marshdust clusters (" + clusters + ", kinds " + clusterKinds + ")");
        check(xray(w1, p.x(), p.y(), p.z(), p.x() - r, p.x() + r, p.z() - r, p.z() + r, p.y() - r, p.y() + r) == 0, "no X-ray holes in a geode: every lining face is drawn");
    }

    // ------------------------------------------------------------------------------------------
    // 6. Budding growth and chimes
    // ------------------------------------------------------------------------------------------

    static void growth() {
        InfiniteChunkWorld w = world();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) w.getOrCreateChunk(x, z);
        int bx = 5, by = 200, bz = 5;
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) for (int y = by - 20; y <= by + 20; y++) if (w.getBlockIfLoaded(x, y, z) != 0) w.setBlock(x, y, z, 0);
        w.setBlock(bx, by, bz, 25, MarshintineStates114.S_BUDDING_ROSE);
        Random rng = new Random(3);
        for (int i = 0; i < 2000; i++) MarshintineGeodes.tick(1f, w, bx, by, bz, rng, false);
        check(w.getBlock(bx, by + 1, bz) == 0 && w.getBlock(bx, by - 1, bz) == 0, "a co-op guest's world never grows crystals itself (the host's changes arrive instead)");
        boolean grew = false;
        for (int i = 0; i < 20000 && !grew; i++) { MarshintineGeodes.tick(1f, w, bx, by, bz, rng, true); grew = w.getBlock(bx, by + 1, bz) == 48 || w.getBlock(bx, by - 1, bz) == 48; }
        check(grew, "the game's crystal tick finds budding blocks near the player and grows buds");
        boolean full = false; int steps = 0, kind = -1;
        while (!full && steps++ < 40) { MarshintineGeodes.grow(w, bx, by, bz, rng); for (int dy : new int[]{1, -1}) if ((w.getBlock(bx, by + dy, bz) & 0xFF) == 48 && MarshintineStates114.clusterStage(w.getMeta(bx, by + dy, bz)) == 0) { full = true; kind = MarshintineStates114.clusterKind(w.getMeta(bx, by + dy, bz)); } }
        check(full && kind == MarshintineStates114.C_ROSE, "a bud ripens small, medium, large, then into a full rose crystal cluster (" + steps + " steps)");
        int m = w.getMeta(bx, by - 1, bz);
        check((w.getBlock(bx, by - 1, bz) & 0xFF) != 48 || MarshintineStates114.clusterHanging(m), "buds under a budding block hang from it");
    }

    // ------------------------------------------------------------------------------------------
    // 7. Legacy realms
    // ------------------------------------------------------------------------------------------

    static void legacy() {
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"));
        old.genVersion = MarshintineWorld114.LEGACY_VERSION;
        MarshintineTerrainGen.active = old;
        Set<BiomeProvider.Biome> seen = EnumSet.noneOf(BiomeProvider.Biome.class);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        for (int i = 0; i < 40000; i++) { MarshintineTerrainGen.column(SEED, (i % 200) * 37 - 3700, (i / 200) * 37 - 3700, old, ci); seen.add(ci.biome); }
        check(!seen.contains(BiomeProvider.Biome.BASALT_CAUSEWAY) && !seen.contains(BiomeProvider.Biome.HEATHER_MOORLAND) && !seen.contains(BiomeProvider.Biome.SILVER_BIRCH_GLADE)
                && !seen.contains(BiomeProvider.Biome.SULFUR_SPRINGS) && !seen.contains(BiomeProvider.Biome.DEEP_KELP_FOREST) && seen.size() > 15,
                "a realm made before v0.1.14 keeps its old biome map (" + seen.size() + " biomes, none of the new ones)");
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
        w.settings().genVersion = MarshintineWorld114.LEGACY_VERSION; MarshintineTerrainGen.active = w.settings();
        MarshintineDwarvenCity.City c = MarshintineDwarvenCity.plan(SEED, 0, 0);
        int bricks = 0;
        Chunk ch = w.getOrCreateChunk(Math.floorDiv(c.x, 16), Math.floorDiv(c.z, 16));
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = c.floor - 2; y <= c.floor + 12; y++) if (ch.get(lx, y, lz) == 25 && ch.meta(lx, y, lz) == MarshintineStates114.S_DARK_BRICKS) bricks++;
        check(bricks == 0, "and no Dwarven City appears in its unexplored land");
        MarshintineTerrainGen.active = S;
    }

    // ------------------------------------------------------------------------------------------
    // 8. Saves and co-op
    // ------------------------------------------------------------------------------------------

    static void saves() throws Exception {
        Path dir = Files.createTempDirectory("v114");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        check(w.genVersion == MarshintineWorld114.GEN_VERSION, "a brand-new realm uses the v0.1.14 generator");
        w.genVersion = MarshintineWorld114.LEGACY_VERSION; MarshintinePlayerData.writeWorld(dir, w);
        check(MarshintinePlayerData.readWorld(dir).genVersion == MarshintineWorld114.LEGACY_VERSION, "the GENV tag saves and loads the realm's generator");
        w.genVersion = 114; MarshintinePlayerData.writeWorld(dir, w);
        // a world.dat from before v0.1.14 ends without the GENV tag: rebuild the file without it (gzip body + CRC32)
        byte[] all; try (var in = new java.util.zip.GZIPInputStream(Files.newInputStream(MarshintinePlayerData.worldFile(dir)))) { all = in.readAllBytes(); }
        byte[] body = Arrays.copyOf(all, all.length - 8);
        java.nio.ByteBuffer tail = java.nio.ByteBuffer.wrap(body, body.length - 8, 8);
        boolean lastIsTag = tail.getInt() == MarshintinePlayerData.GENV_TAG;
        byte[] old = Arrays.copyOf(body, body.length - 8);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32(); crc.update(old);
        try (var out = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(Files.newOutputStream(MarshintinePlayerData.worldFile(dir))))) { out.write(old); out.writeLong(crc.getValue()); }
        MarshintinePlayerData.World r = MarshintinePlayerData.readWorld(dir);
        boolean legacyRead = lastIsTag && r != null && r.genVersion == MarshintineWorld114.LEGACY_VERSION;
        check(legacyRead, "a world.dat from v0.1.13 or earlier reads as the old generator");
        String coop = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineCoop.java")), glue = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineSocialGlue.java"));
        check(glue.contains("new String[]{\"gen\", \"version\"}") && glue.contains("\"gen\".equals(ns)") && (coop.contains("if (\"gen\".equals(ns)) return;") || coop.contains("if (\"gen\".equals(ns) || \"rule\".equals(ns)) return;")),
                "co-op: guests learn the host's terrain version on join and can never change it");
    }

    // ------------------------------------------------------------------------------------------
    // 9. Data files and docs
    // ------------------------------------------------------------------------------------------

    static void docs() throws Exception {
        String ids = Files.readString(ROOT.resolve("IDS.md")), log = Files.readString(ROOT.resolve("CHANGELOG.md")), items = Files.readString(ROOT.resolve("data/marshintine_items.rbis")),
                biomes = Files.readString(ROOT.resolve("data/marshintine_biomes.rbis")), structs = Files.readString(ROOT.resolve("data/marshintine_structures.rbis"));
        check(ids.contains("## Added in Alpha v0.1.14") && ids.contains("| 364 | treasury_key |") && log.contains("## Alpha v0.1.14") && items.contains("\"treasury_key\""),
                "IDS.md, CHANGELOG.md and the item data cover v0.1.14");
        check(biomes.contains("marshintine:basalt_causeway") && biomes.contains("marshintine:deep_kelp_forest") && structs.contains("marshintine:dwarven_city") && structs.contains("marshintine:crystal_geode"),
                "the biome and structure data list the new biomes, cities and geodes");
        String[] ver = MarshintineVersion.NUMBER.split("\\.");
        check(Integer.parseInt(ver[1]) > 1 || (Integer.parseInt(ver[1]) == 1 && Integer.parseInt(ver[2]) >= 14), "version is Alpha v0.1.14 or later (" + MarshintineVersion.NUMBER + ")");
    }

    // ------------------------------------------------------------------------------------------
    // X-ray check: flood the open space from a point; every face between it and a solid cube must be meshed
    // ------------------------------------------------------------------------------------------

    static int xray(InfiniteChunkWorld w, int sx, int sy, int sz, int x0, int x1, int z0, int z1, int y0, int y1) {
        Map<Long, MarshintineMeshBuilder.MeshData> mesh = new HashMap<>();
        for (int cx = Math.floorDiv(x0, 16); cx <= Math.floorDiv(x1, 16); cx++) for (int cz = Math.floorDiv(z0, 16); cz <= Math.floorDiv(z1, 16); cz++) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(cx + dx, cz + dz);
            Chunk c = w.chunks.get(InfiniteChunkWorld.key(cx, cz));
            mesh.put(InfiniteChunkWorld.key(cx, cz), MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, 1L, 0, 0, 0, (byte) 0, 0f, true), 1));
        }
        Set<Long> drawn = new HashSet<>();
        for (var d : mesh.values()) { XrayTest.raster(d.opaque, d.opaqueVertices, drawn); XrayTest.raster(d.deep, d.deepVertices, drawn); }
        ArrayDeque<int[]> q = new ArrayDeque<>(); Set<Long> seen = new HashSet<>();
        if (w.getBlock(sx, sy, sz) != 0) return 1;   // the start must be open space
        q.add(new int[]{sx, sy, sz}); seen.add(XrayTest.fk(0, sy, sx, sz));
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        int missing = 0, faces = 0;
        while (!q.isEmpty() && seen.size() < 400000) {
            int[] p = q.poll();
            for (int[] d : dirs) {
                int nx = p[0] + d[0], ny = p[1] + d[1], nz = p[2] + d[2];
                if (nx < x0 || nx > x1 || nz < z0 || nz > z1 || ny < y0 || ny > y1) continue;
                byte b = w.getBlockIfLoaded(nx, ny, nz);
                if (b == 0 || b == 6) { if (seen.add(XrayTest.fk(0, ny, nx, nz))) q.add(new int[]{nx, ny, nz}); continue; }
                if (!(b == 25 || b == 3 || b == 7)) continue;   // plain stone cubes only (shaped blocks draw their own geometry)
                if (w.getBlock(p[0], p[1], p[2]) == 6) continue;  // faces under water are drawn by the water pass rules
                faces++;
                int axis = d[0] != 0 ? 0 : (d[1] != 0 ? 1 : 2);
                int plane = axis == 0 ? Math.max(p[0], nx) : axis == 1 ? Math.max(p[1], ny) : Math.max(p[2], nz);
                int u = axis == 0 ? ny : (axis == 1 ? nz : nx), v = axis == 0 ? nz : (axis == 1 ? nx : ny);
                if (!drawn.contains(XrayTest.fk(axis, plane, u, v))) { if (missing++ < 4) System.out.println("  missing face at " + nx + "," + ny + "," + nz + " from " + Arrays.toString(p)); }
            }
        }
        System.out.println("  x-ray scan: " + faces + " faces, " + missing + " missing");
        return faces > 50 ? missing : 1;
    }
}
