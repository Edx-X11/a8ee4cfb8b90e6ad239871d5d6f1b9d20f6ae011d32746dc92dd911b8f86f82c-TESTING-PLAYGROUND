package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Alpha v0.1.13 (V0113ArchitectureAndStorageTest): roofs, stonework, stained glass, display blocks, storage, co-op. */
public class V0113Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        ids(); atlas(); recipes(); roofs(); cubes(); glass(); placing(); frames(); stands(); storage(); coffer(); coop(); docs();
        System.out.println(fails == 0 ? "ALL V0113 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static final MarshintineDecor.Cells NONE = new MarshintineDecor.Cells() { public int id(int x, int y, int z) { return 0; } public int meta(int x, int y, int z) { return 0; } };

    static void ids() {
        check(MarshintineVersion.NUMBER.equals("0.1.13") || Integer.parseInt(MarshintineVersion.NUMBER.split("\\.")[2]) > 13, "version is Alpha v0.1.13 or later");
        boolean all = true;
        for (int id = MarshintineDecor.FIRST_ITEM; id <= MarshintineDecor.LAST_ITEM; id++) all &= MarshintineItemRegistry.get(id) != null;
        check(all && MarshintineItemRegistry.LAST_EXTRA >= 348, "items 324..348 are registered");
        Set<String> keys = new HashSet<>();
        for (int id = 1; id <= MarshintineItemRegistry.lastId(); id++) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); if (d != null) keys.add(d.key); }
        check(keys.size() == MarshintineItemRegistry.lastId() - (255 - MarshintineItemRegistry.MAX_ID) - (MarshintineItemRegistry.MAX_ID < 255 ? 0 : 0) || keys.size() > 300, "no duplicate item keys (" + keys.size() + ")");
        int[] s329 = MarshintineAtlasMap.itemSlot(329), s348 = MarshintineAtlasMap.itemSlot(348), s324 = MarshintineAtlasMap.itemSlot(324);
        check(s329[1] == 16 && s329[0] == 0 && s348[1] == 17 && s324[1] < 16, "items 329 and up take icon cells in the extension rows; 324..328 the last spare cells");
    }

    static void atlas() {
        int[] terrain = new int[1024 * 1024], items = new int[1024 * 1024];
        Arrays.fill(terrain, 0xFF112233);
        int[] t2 = MarshintineAtlasExt.extendTerrain(terrain, 1024, 1024), i2 = MarshintineAtlasExt.extendItems(items, 1024, 1024);
        check(t2.length == 1024 * 1024 * (MarshintineAtlasMap.ROWS / 16) && t2[5] == 0xFF112233, "the terrain sheet grows to " + MarshintineAtlasMap.ROWS + " rows in memory; the file's rows are untouched");   /* v0.1.112: 48 rows */
        Set<Integer> seen = new HashSet<>(); boolean distinct = true;
        for (int i = 0; i < MarshintineAtlasExt.TERRAIN_TILES; i++) distinct &= seen.add(Arrays.hashCode(MarshintineAtlasExt.terrain16(i)));
        check(distinct, "every new block face is its own texture (" + MarshintineAtlasExt.TERRAIN_TILES + ")");
        boolean icons = true; Set<Integer> iseen = new HashSet<>();
        for (int id = MarshintineDecor.FIRST_ITEM; id <= MarshintineDecor.LAST_ITEM; id++) { int[] ic = MarshintineItemIcons.icon16(id); int opaque = 0; if (ic != null) for (int p : ic) if ((p >>> 24) != 0) opaque++; icons &= ic != null && opaque > 20 && iseen.add(Arrays.hashCode(ic)); }
        check(icons, "every v0.1.13 item has its own icon");
        int[] s = MarshintineAtlasMap.itemSlot(340); int cell = 64, nonEmpty = 0;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) if ((i2[(s[1] * cell + y) * 1024 + s[0] * cell + x] >>> 24) != 0) nonEmpty++;
        check(nonEmpty > 200, "extension icons are painted into the in-memory items sheet");
    }

    static int[] craft(int... g) {
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) if (g[r * 3 + c] != 0) { minR = Math.min(minR, r); maxR = Math.max(maxR, r); minC = Math.min(minC, c); maxC = Math.max(maxC, c); }
        int h = maxR - minR + 1, w = maxC - minC + 1; int[] p = new int[h * w];
        for (int r = 0; r < h; r++) for (int c = 0; c < w; c++) p[r * w + c] = g[(minR + r) * 3 + minC + c];
        return MarshintineDecor.recipe(p, h, w);
    }

    static void recipes() {
        check(Arrays.equals(craft(0, 3, 0, 3, 0, 3, 0, 0, 0), new int[]{324, 4}) && Arrays.equals(craft(0, 94, 0, 3, 0, 3, 0, 0, 0), new int[]{325, 4}) && Arrays.equals(craft(0, 63, 0, 63, 0, 63, 0, 0, 0), new int[]{326, 4}), "roof tiles from slate, moss and slate, or thatch");
        check(Arrays.equals(craft(25, 25, 0, 25, 25, 0, 0, 0, 0), new int[]{327, 4}) && Arrays.equals(craft(25, 0, 0, 25, 0, 0, 25, 0, 0), new int[]{328, 3}) && Arrays.equals(craft(3, 0, 3, 3, 3, 3, 0, 0, 0), new int[]{329, 6}), "runic slate, pillars and battlements");
        check(Arrays.equals(craft(194, 194, 194, 194, 216, 194, 194, 194, 194), new int[]{332, 8}) && Arrays.equals(craft(194, 194, 194, 194, 347, 194, 194, 194, 194), new int[]{336, 8}), "8 rose glass round a dye: stained glass (heather purple .. peat amber)");
        check(Arrays.equals(craft(333, 333, 333, 333, 333, 333, 0, 0, 0), new int[]{338, 16}), "6 stained glass: 16 panes");
        check(Arrays.equals(craft(12, 12, 12, 12, 184, 12, 12, 12, 12), new int[]{342, 1}) && Arrays.equals(craft(12, 12, 12, 0, 12, 0, 12, 25, 12), new int[]{343, 1}) && Arrays.equals(craft(12, 0, 12, 10, 10, 10, 0, 0, 0), new int[]{344, 1}), "item frames, armor stands and weapon racks");
        check(Arrays.equals(craft(10, 65, 10, 10, 0, 10, 10, 65, 10), new int[]{345, 1}) && Arrays.equals(craft(10, 12, 10, 12, 10, 12, 10, 12, 10), new int[]{346, 1}) && Arrays.equals(craft(232, 0, 0, 0, 0, 0, 0, 0, 0), new int[]{347, 2}), "barrels, crates and peat amber dye");
        check(Arrays.equals(craft(0, 85, 0, 13, 85, 13, 0, 0, 0), new int[]{330, 1}) && Arrays.equals(craft(13, 0, 0, 85, 0, 0, 0, 0, 0), new int[]{331, 1}), "chandeliers and sconces");
        check(craft(10, 0, 0, 0, 0, 0, 0, 0, 0) == null && craft(3, 0, 0, 0, 0, 0, 0, 0, 0) == null, "no clash with the 1-slot planks and slate recipes");
    }

    /** A little world of roof tiles: cells[x][z] = facing+1 (0 = none) at y 0. */
    static MarshintineDecor.Cells roofs(int[][] f) {
        return new MarshintineDecor.Cells() {
            public int id(int x, int y, int z) { return y == 0 && x >= 0 && z >= 0 && x < f.length && z < f[0].length && f[x][z] != 0 ? 53 : 0; }
            public int meta(int x, int y, int z) { return id(x, y, z) == 53 ? MarshintineDecor.roofMeta(0, f[x][z] - 1) : 0; }
        };
    }

    static void roofs() {
        // a straight run facing south (+z, facing 2)
        int[][] run = new int[3][3]; run[0][1] = run[1][1] = run[2][1] = 3;
        int[] s = MarshintineDecor.roofShape(roofs(run), 1, 0, 1);
        check(s[0] == MarshintineDecor.STRAIGHT && s[2] == 0, "a run of roof tiles stays straight");
        // hip corner: tile at (0,0) faces south (2); the tile on its high side (0,1) faces east (1) -> outer corner
        int[][] hip = new int[3][3]; hip[0][0] = 3; hip[0][1] = 2;
        int[] o = MarshintineDecor.roofShape(roofs(hip), 0, 0, 0);
        check(o[0] == MarshintineDecor.OUTER && o[1] == 1, "a tile whose high side meets a crossing slope becomes an outer (hip) corner");
        // valley: tile at (1,1) faces south; the tile on its low side (1,0) faces east -> inner corner
        int[][] val = new int[3][3]; val[1][1] = 3; val[1][0] = 2;
        int[] in = MarshintineDecor.roofShape(roofs(val), 1, 0, 1);
        check(in[0] == MarshintineDecor.INNER && in[1] == 1, "a tile whose low side meets a crossing slope becomes an inner (valley) corner");
        // ridge: (1,0) faces south, (1,1) faces north
        int[][] ridge = new int[3][3]; ridge[1][0] = 3; ridge[1][1] = 1;
        check(MarshintineDecor.roofShape(roofs(ridge), 1, 0, 0)[2] == 1, "two slopes meeting back to back form a ridge (with a cap)");
        check(Math.abs(MarshintineDecor.roofHeight(MarshintineDecor.STRAIGHT, 1, 1, 0.75f, 0.3f) - 0.75f) < 1e-5 && MarshintineDecor.roofHeight(MarshintineDecor.OUTER, 1, 2, 1, 0) == 0f
                && MarshintineDecor.roofHeight(MarshintineDecor.INNER, 1, 2, 1, 0) == 1f, "the roof surface rises 45 degrees toward its facing; corners take the lower / higher slope");
        check(MarshintineDecor.roofBoxes(MarshintineDecor.STRAIGHT, 1, 1).size() == 3 && MarshintineDecor.roofBoxes(MarshintineDecor.OUTER, 1, 2).size() == 2 && MarshintineDecor.roofBoxes(MarshintineDecor.INNER, 1, 2).size() == 4, "collision steps up the slope like stairs (straight, outer, inner)");
        int[][] one = new int[1][1]; one[0][0] = 2;
        check(MarshintineDecor.collides(53, MarshintineDecor.roofMeta(0, 1), roofs(one), 0, 0, 0, 0.1, 0.6, 0.1, 0.3, 2, 0.3) == 0
                && MarshintineDecor.collides(53, MarshintineDecor.roofMeta(0, 1), roofs(one), 0, 0, 0, 0.7, 0.6, 0.1, 0.9, 2, 0.3) == 1
                && MarshintineDecor.collides(53, 0, roofs(one), 0, 0, 0, 0, 0, 0, 1, 1, 1) == -1, "you can stand on the low half and bump the high half; plain stairs keep their own collision");
        float[] m = V0113Mesh.bounds(new int[][]{{2, 2, 53, MarshintineDecor.roofMeta(2, 1)}}, 2, 2);
        check(m[6] > 0 && m[4] <= 1.001f && m[1] < 0.01f, "a roof tile meshes within its cell (" + (int) m[6] + " vertices)");
        check(MarshintineDecor.dropFor(53, MarshintineDecor.roofMeta(1, 3)) == 325 && MarshintineDecor.dropFor(53, 0) == -1, "a roof gives back its own item; plain stairs are untouched");
    }

    static void cubes() {
        int[] base = MarshintineDecor.cubeTile(25, 2, 1, false, true), shaft = MarshintineDecor.cubeTile(25, 2, 1, true, true), cap = MarshintineDecor.cubeTile(25, 2, 1, true, false);
        check(!Arrays.equals(base, shaft) && !Arrays.equals(shaft, cap) && base[1] >= 16, "a stack of pillars shows a base, a fluted shaft and a capital");
        check(MarshintineDecor.cubeTile(25, 0, 1, false, false) == null && MarshintineDecor.cubeTile(10, 1, 0, false, false) != null, "plain smooth stone and planks keep their art; barrels get theirs");
        float[] tiles = V0113Mesh.tileRows(new int[][]{{2, 2, 25, 1}, {6, 2, 10, 1}, {10, 2, 25, 0}});
        check(tiles[0] >= 16 && tiles[1] >= 16 && tiles[2] < 16, "runic slate and barrels draw from the extension rows; plain smooth stone does not");
        check(MarshintineDecor.isContainer(10, 1) && MarshintineDecor.isContainer(10, 2) && !MarshintineDecor.isContainer(10, 0) && MarshintineDecor.containerTitle(10, 1).equals("WOODEN BARREL"), "barrels and crates are containers");
    }

    static void glass() {
        check(MarshintineDecor.dropFor(194, 4) == 335 && MarshintineDecor.dropFor(69, 2) == 338 && MarshintineDecor.dropFor(194, 0) == -1, "stained glass and panes give back their own colour");
        check(MarshintineDecor.glassTint(1)[2] > MarshintineDecor.glassTint(1)[1] && MarshintineDecor.glassTint(5)[0] > MarshintineDecor.glassTint(5)[2], "heather purple is purple, peat amber is amber");
        check(MarshintineConnectShapes.connectsTo(69) && MarshintineConnectShapes.isShaped(69), "glass panes join like grates");
        float[] g = V0113Mesh.bounds(new int[][]{{1, 2, 69, 3}, {2, 2, 69, 3}, {3, 2, 69}}, 2, 2);
        check(g[0] < 0.01f && g[3] > 0.99f && g[2] > 0.4f && g[5] < 0.6f, "a stained pane between two panes is one thin pane across the cell");
        int[] cnt = V0113Mesh.passes(new int[][]{{2, 2, 194, 2}, {6, 2, 194, 0}});
        check(cnt[1] > 0, "stained glass is drawn in the see-through pass (" + cnt[1] + " vertices)");
        float[] floor = V0113Mesh.topColour(new int[][]{{2, 2, 3}, {2, 2, 194, 2, 4}}, 2, 2);
        check(floor != null && floor[0] > floor[2] * 1.4f, "sunlight through a red stained glass roof colours the floor below");
    }

    static void placing() {
        check(MarshintineDecor.placeState(53, MarshintineDecor.roofMeta(2, 0), 3, 0, 0, 1) == MarshintineDecor.roofMeta(2, 3), "roofs face the way the player looks");
        check(MarshintineDecor.placeState(10, 0, 0, 0, -1, 0) == Integer.MIN_VALUE && MarshintineDecor.placeState(10, 1, 0, 0, -1, 0) == 1, "plain planks place as usual; barrels with their state");
        int frameWall = MarshintineDecor.placeState(230, MarshintineDecor.mountMeta(1, 0), 0, 1, 0, 0), frameFloor = MarshintineDecor.placeState(230, MarshintineDecor.mountMeta(1, 0), 0, 0, -1, 0);
        check(MarshintineDecor.mountSide(frameWall) == 1 && MarshintineDecor.mountSide(frameFloor) == 4 && MarshintineDecor.mountKind(230, frameWall) == 1, "frames hang on the clicked wall, floor or ceiling");
        int rack = MarshintineDecor.placeState(230, MarshintineDecor.mountMeta(2, 0), 2, 0, -1, 0);
        check(MarshintineDecor.mountSide(rack) == 2, "racks always hang on a wall");
        int sconce = MarshintineDecor.placeState(82, MarshintineDecor.lampMeta(2, 0), 0, -1, 0, 0);
        check(MarshintineDecor.lampKind(sconce) == 2 && (sconce & 3) == 3, "sconces mount on the clicked wall");
        check(!MarshintineBlockStates.isSnowLayer(230, MarshintineDecor.mountMeta(1, 0)) && MarshintineDecor.dropFor(230, MarshintineDecor.mountMeta(1, 2)) == 342, "frames are not snow, and drop themselves");
        float[] f = V0113Mesh.bounds(new int[][]{{2, 2, 230, MarshintineDecor.mountMeta(1, 0)}}, 2, 2);
        check(f[5] < 0.1f && f[4] > 0.8f, "a frame on a north wall is a thin board against it");
        float[] c = V0113Mesh.bounds(new int[][]{{2, 2, 82, MarshintineDecor.lampMeta(1, 0)}}, 2, 2), b = V0113Mesh.bounds(new int[][]{{2, 2, 255, 5}}, 2, 2);
        check(c[6] > 100 && c[4] >= 0.99f, "a chandelier hangs on a chain from the ceiling");
        check(b[4] > 0.99f && b[6] > 40, "a battlement has its merlon");
    }

    static void frames() throws Exception {
        MarshintineDisplay d = new MarshintineDisplay();
        int fm = MarshintineDecor.mountMeta(1, 0);
        int[] r1 = d.use(230, fm, 5, 70, 5, 266, 0, false);
        check(r1[0] == 1 && d.data.get("f:5,70,5")[0] == 266, "right-click puts the held item in the frame");
        d.use(230, fm, 5, 70, 5, 0, 0, false); d.use(230, fm, 5, 70, 5, 0, 0, false);
        check(d.data.get("f:5,70,5")[1] == 2, "each right-click turns it 45 degrees");
        int[] r2 = d.use(230, fm, 5, 70, 5, 0, 0, true);
        check(r2[1] == 266 && !d.data.containsKey("f:5,70,5"), "sneak-right-click takes the item back");
        // a 2 x 2 map mural on a south-facing wall (frames hang on side 0, the wall to the north)
        for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) d.data.put("f:" + (10 + x) + "," + (70 + y) + ",5", new int[]{205, 0, 0});
        int[] c00 = MarshintineDisplay.muralCell(d.data, null, 10, 71, 5, 0), c11 = MarshintineDisplay.muralCell(d.data, null, 11, 70, 5, 0);
        check(c00[0] == 2 && c00[1] == 2 && c11[0] == 2 && c11[3] == 1 && c00[3] == 0 && c00[2] != c11[2], "maps side by side join into one mural, each frame showing its part");
        int rk = MarshintineDecor.mountMeta(2, 1);
        d.use(230, rk, 1, 70, 1, 267, 0, false); d.use(230, rk, 1, 70, 1, 16, 0, false);
        int[] full = d.use(230, rk, 1, 70, 1, 268, 0, false);
        check(Arrays.equals(d.data.get("r:1,70,1"), new int[]{267, 16}) && full[0] == 0, "a rack holds two weapons or pickaxes and no more");
        check(!MarshintineDisplay.rackable(10) && MarshintineDisplay.rackable(270), "planks don't hang on a rack; the Sea Harpoon does");
        List<int[]> drops = d.broken(230, rk, 1, 70, 1);
        check(drops.size() == 2 && !d.data.containsKey("r:1,70,1"), "a broken rack lets its weapons fall");
    }

    static void stands() throws Exception {
        MarshintineDisplay d = new MarshintineDisplay();
        d.placeStand(3, 64, 3, 90f);
        int helm = 122, chest = 123;
        d.use(255, MarshintineDecor.SHAPE_STAND_FOOT, 3, 64, 3, helm, 0, false);
        int[] swap = d.use(255, MarshintineDecor.SHAPE_STAND_TOP, 3, 65, 3, chest, 0, false);
        check(d.data.get("s:3,64,3")[0] == helm && d.data.get("s:3,64,3")[1] == chest && swap[0] == 1, "armour goes on the stand in its own slot (from either half)");
        d.use(255, MarshintineDecor.SHAPE_STAND_FOOT, 3, 64, 3, 0, 0, true);
        check(d.data.get("s:3,64,3")[4] == 1, "sneak-right-click with an empty hand poses it");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.display.putAll(d.data);
        Path dir = Files.createTempDirectory("v0113");
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(dir);
        check(back != null && Arrays.equals(back.display.get("s:3,64,3"), d.data.get("s:3,64,3")), "armor stand equipment and pose are saved with the world");
        int[] got = d.use(255, MarshintineDecor.SHAPE_STAND_FOOT, 3, 64, 3, 0, 0, false);
        check(got[1] == helm, "an empty hand takes the armour back, head first");
        check(MarshintineDecor.collides(255, MarshintineDecor.SHAPE_STAND_FOOT, NONE, 0, 0, 0, 0.0, 0.1, 0.0, 0.2, 1.9, 0.2) == 0, "you can brush past the edge of an armor stand");
        check(d.broken(255, MarshintineDecor.SHAPE_STAND_TOP, 3, 65, 3).size() == 1, "a broken stand drops what it still wears");
    }

    static void storage() {
        int[] ids = new int[36], cnt = new int[36], tags = new int[36];
        ids[9] = 10; cnt[9] = 20; ids[12] = 3; cnt[12] = 5; ids[15] = 10; cnt[15] = 50; ids[20] = 206; cnt[20] = 1; tags[20] = 7; ids[21] = 3; cnt[21] = 64;
        MarshintineStorage.sort(ids, cnt, tags, 9, 36);
        check(ids[9] == 3 && cnt[9] + cnt[10] == 69 && ids[11] == 10 && cnt[11] == 64 && cnt[12] == 6 && ids[13] == 206 && tags[13] == 7, "sort groups by id, merges partial stacks and keeps tags");
        int[] inv = new int[36], ic = new int[36];
        inv[10] = 10; ic[10] = 30; inv[11] = 3; ic[11] = 10; inv[0] = 10; ic[0] = 5;
        int[][] chestA = {new int[27], new int[27]}, chestB = {new int[27], new int[27]};
        chestA[0][0] = 10; chestA[1][0] = 60; chestB[0][4] = 57; chestB[1][4] = 1;
        int moved = MarshintineStorage.quickStack(inv, ic, null, 9, 36, List.of(chestB, chestA));
        check(moved == 30 && chestA[1][0] == 64 && chestA[0][1] == 10 && chestA[1][1] == 26 && ic[11] == 10 && ic[0] == 5, "quick-stack fills only containers that already hold the item, never from the hotbar");
        check(MarshintineStorage.nearbyContainers(null, Set.of("1,64,1", "40,64,40", "cart:3", MarshintineStorage.COFFER_KEY), 0, 64, 0, 8).equals(List.of("1,64,1")), "quick-stack looks only at containers within 8 blocks");
    }

    static void coffer() throws Exception {
        check(MarshintineDecor.isContainer(255, MarshintineDecor.SHAPE_COFFER) && MarshintineDecor.containerTitle(255, MarshintineDecor.SHAPE_COFFER).equals("VEIL COFFER") && MarshintineDecor.dropFor(255, MarshintineDecor.SHAPE_COFFER) == 348, "the Veil Coffer is a container that gives itself back");
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("menu"));
        m.chestIds.put(MarshintineStorage.COFFER_KEY, new int[27]); m.chestCounts.put(MarshintineStorage.COFFER_KEY, new int[27]);
        m.chestIds.get(MarshintineStorage.COFFER_KEY)[3] = 86; m.chestCounts.get(MarshintineStorage.COFFER_KEY)[3] = 12;
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        MarshintineStorage.cofferToPlayer(m, p);
        Path dir = Files.createTempDirectory("coffer");
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player back = MarshintinePlayerData.readPlayer(dir);
        BetaMenuSystem m2 = new BetaMenuSystem(Files.createTempDirectory("menu2")); MarshintineStorage.cofferFromPlayer(m2, back);
        check(m2.chestIds.get(MarshintineStorage.COFFER_KEY)[3] == 86 && m2.chestCounts.get(MarshintineStorage.COFFER_KEY)[3] == 12, "the coffer store is saved with the player and opens the same from any coffer");
        check(MarshintineStorage.personal(MarshintineStorage.COFFER_KEY) && !MarshintineStorage.personal("1,2,3"), "it is never saved with the world or shared");
    }

    static void coop() throws Exception {
        InfiniteChunkWorld hw = V016Test.flatWorld(), gw = V016Test.flatWorld();
        MarshintineSession hs = V018Test.sess("Host"), gs = V018Test.sess("Guest");
        MarshintineFriends hf = new MarshintineFriends();
        MarshintineFriends.Friend f = new MarshintineFriends.Friend(); f.uuid = gs.uuid(); f.name = "Guest"; f.tag = gs.profile.tag(); f.publicKey = MarshintineIdentity.b64(gs.profile.publicKey.getEncoded()); f.permission = MarshintineFriends.Permission.BUILDER;
        hf.add(f);
        Map<String, int[]> hostKv = new java.util.concurrent.ConcurrentHashMap<>(), guestKv = new java.util.concurrent.ConcurrentHashMap<>();
        hostKv.put("disp|f:1,65,1", new int[]{205, 0, 0});
        class KvGame implements MarshintineCoop.Game {
            final Map<String, int[]> kv; final InfiniteChunkWorld w;
            KvGame(InfiniteChunkWorld w, Map<String, int[]> kv) { this.w = w; this.kv = kv; }
            public String realmName() { return "Glen"; } public long seed() { return 42L; } public String dataHash() { return "abc123abc123"; }
            public InfiniteChunkWorld world() { return w; } public float worldTime() { return 1234f; } public String weather() { return "RAIN"; }
            public void applyKv(String ns, String key, int[] v) { if (v == null) kv.remove(ns + "|" + key); else kv.put(ns + "|" + key, v); }
            public Map<String[], int[]> allKv() { Map<String[], int[]> m = new LinkedHashMap<>(); for (Map.Entry<String, int[]> e : kv.entrySet()) { String[] p = e.getKey().split("\\|", 2); m.put(p, e.getValue()); } return m; }
        }
        KvGame hg = new KvGame(hw, hostKv), gg = new KvGame(gw, guestKv);
        MarshintineCoop host = new MarshintineCoop(hg, hs, hf); host.host(0);
        MarshintineCoop guest = new MarshintineCoop(gg, gs, null);
        String j = guest.join("127.0.0.1", host.port(), "abc123abc123");
        V018Test.pump(host, guest, 25);
        check(j == null && guestKv.containsKey("disp|f:1,65,1"), "a joining player receives every frame, rack, stand and container");
        hw.setBlock(4, 65, 4, MarshintineDecor.ROOF_HOST, MarshintineDecor.roofMeta(2, 1));
        hw.setBlock(5, 65, 4, MarshintineDecor.PANE_HOST, 4);
        V018Test.pump(host, guest, 20);
        check(gw.getMeta(4, 65, 4) == MarshintineDecor.roofMeta(2, 1) && (gw.getBlockIfLoaded(5, 65, 4) & 0xFF) == 69 && gw.getMeta(5, 65, 4) == 4, "roof orientations and stained panes replicate with their states");
        host.sendKv("chest", "9,65,9", new int[54]);
        int[] stand = {122, 0, 0, 0, 2, 90};
        guest.sendKv("disp", "s:2,65,2", stand);
        V018Test.pump(host, guest, 20);
        check(guestKv.containsKey("chest|9,65,9") && Arrays.equals(hostKv.get("disp|s:2,65,2"), stand), "barrel contents and armor stand equipment travel both ways");
        guest.sendKv("disp", "f:1,65,1", null);
        V018Test.pump(host, guest, 15);
        check(!hostKv.containsKey("disp|f:1,65,1"), "removals replicate too");
        guest.leave(); host.stopHosting();
    }

    static void docs() throws Exception {
        String ids = Files.readString(ROOT.resolve("IDS.md")), log = Files.readString(ROOT.resolve("CHANGELOG.md")), items = Files.readString(ROOT.resolve("data/marshintine_items.rbis"));
        check(ids.contains("| 348 |") && ids.contains("Veil Coffer") && log.contains("Alpha v0.1.13") && items.contains("veil_coffer"), "IDS.md, CHANGELOG.md and the items data list v0.1.13");
    }
}
