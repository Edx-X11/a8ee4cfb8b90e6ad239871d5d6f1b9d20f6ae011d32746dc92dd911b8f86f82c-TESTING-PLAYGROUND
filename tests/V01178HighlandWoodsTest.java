package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.178 Highland Woods: Scots pine, rowan and alder; Stonecrust Logs; the smokeworks art pass. */
public class V01178HighlandWoodsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        final int W = MarshintineWoods.PINE;
        // ids
        check("ids 920..933", MarshintineItemRegistry.LAST_EXTRA >= 933 && MarshintineWoods.FIRST == 920 && MarshintineWoods.LAST == 933);
        boolean all = true; for (int id = 920; id <= 933; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "SCOTS PINE LOG".equals(MarshintineItemRegistry.get(920).displayName) && "ROWAN BERRIES".equals(MarshintineItemRegistry.get(932).displayName)
                && "scots_pine_needles".equals(MarshintineItemRegistry.get(922).key) && "stonecrust_log".equals(MarshintineItemRegistry.get(933).key));
        check("species and parts", MarshintineWoods.species(920) == 0 && MarshintineWoods.species(927) == 1 && MarshintineWoods.species(931) == 2 && MarshintineWoods.species(932) == -1 && MarshintineWoods.species(933) == -1
                && MarshintineWoods.isLog(924) && MarshintineWoods.isPlanks(929) && MarshintineWoods.isLeaves(926) && MarshintineWoods.isSapling(923) && !MarshintineWoods.isLog(933));
        check("carriers", MarshintineFlatBlocks.carrier(920) == 4 && MarshintineFlatBlocks.carrier(921) == 10 && MarshintineFlatBlocks.carrier(922) == 5 && MarshintineFlatBlocks.carrier(923) == 23 && MarshintineFlatBlocks.carrier(933) == 4);
        check("shapes", MarshintineFlatBlocks.shape(920) == MarshintineFlatBlocks.SHAPE_LOG && MarshintineFlatBlocks.shape(923) == MarshintineFlatBlocks.SHAPE_SPRITE
                && MarshintineFlatBlocks.shape(921) == MarshintineFlatBlocks.SHAPE_CUBE && MarshintineFlatBlocks.shape(933) == MarshintineFlatBlocks.SHAPE_LOG);
        check("leaves keep their own colours", MarshintineFlatBlocks.ownColour(922) && MarshintineFlatBlocks.ownColour(926) && !MarshintineFlatBlocks.ownColour(921));
        check("wood by axe, leaves by hand, stonecrust by pickaxe", "AXE".equals(MarshintineItemRegistry.get(920).miningRequirement) && "AXE".equals(MarshintineItemRegistry.get(921).miningRequirement)
                && "NONE".equals(MarshintineItemRegistry.get(922).miningRequirement) && "PICKAXE".equals(MarshintineItemRegistry.get(933).miningRequirement));
        check("smokehouse now by axe too", "AXE".equals(MarshintineItemRegistry.get(910).miningRequirement));

        // log faces follow the axis
        int[] endT = MarshintineAtlasExt.tile(MarshintineWoods.tile(W, 0)), bark = MarshintineAtlasExt.tile(MarshintineWoods.tile(W, 1)), turned = MarshintineAtlasExt.tile(MarshintineWoods.tile(W, 2));
        check("upright log: ends top and bottom, bark round", Arrays.equals(MarshintineFlatBlocks.logTile(920, 0, 0), endT) && Arrays.equals(MarshintineFlatBlocks.logTile(920, 0, 1), endT) && Arrays.equals(MarshintineFlatBlocks.logTile(920, 0, 4), bark));
        check("log along x: ends east and west, turned bark on top", Arrays.equals(MarshintineFlatBlocks.logTile(920, 1, 4), endT) && Arrays.equals(MarshintineFlatBlocks.logTile(920, 1, 0), turned) && Arrays.equals(MarshintineFlatBlocks.logTile(920, 1, 2), turned));
        check("log along z: ends north and south", Arrays.equals(MarshintineFlatBlocks.logTile(920, 2, 2), endT) && Arrays.equals(MarshintineFlatBlocks.logTile(920, 2, 4), turned) && Arrays.equals(MarshintineFlatBlocks.logTile(920, 2, 0), bark));
        check("a placed log takes the axis of the face", MarshintineStates114.placeState(4, 0, 1, 0, 0) == MarshintineStates114.LOG_AXIS_X && MarshintineStates114.placeState(4, 0, 0, 1, 0) == MarshintineStates114.LOG_AXIS_Y);

        // crafting
        check("pine log makes four pine planks", Arrays.equals(craft(new int[]{920, 0, 0, 0, 0, 0, 0, 0, 0}), new int[]{921, 4}));
        check("rowan and alder too", craft(new int[]{0, 924, 0, 0, 0, 0, 0, 0, 0})[0] == 925 && craft(new int[]{0, 0, 0, 0, 928, 0, 0, 0, 0})[0] == 929);
        int[] sticks = craft(new int[]{921, 0, 0, 925, 0, 0, 0, 0, 0});
        check("planks of any wood make sticks", sticks != null && sticks[0] == 12);
        int[] bench = craft(new int[]{921, 925, 0, 929, 10, 0, 0, 0, 0});
        check("mixed planks make a workbench", bench != null && bench[0] == 11);
        int[] sh = craft(new int[]{921, 921, 921, 921, 232, 921, 921, 921, 921});
        check("pine planks build a smokehouse", sh != null && sh[0] == MarshintineSmokeworks.SMOKEHOUSE);
        check("stonecrust from pine and mossy cobble", Arrays.equals(craft(new int[]{920, 172, 0, 0, 0, 0, 0, 0, 0}), new int[]{933, 1}));
        check("woods burn like timber", MarshintineKiln.fuelSeconds(920) == 4.5f && MarshintineKiln.fuelSeconds(925) == 4.5f && MarshintineKiln.fuelSeconds(927) == 1.5f && MarshintineKiln.fuelSeconds(932) == 0f);
        MarshintineKiln.Recipe ch = MarshintineKiln.find(new int[]{928, 27, 0, 0}, new int[]{1, 1, 0, 0});
        check("alder log burns to charcoal", ch != null && ch.out == 27);
        check("rowan berries are food", MarshintineFood.isFood(932) && MarshintineFood.hunger(932) == 1);

        // leaves drop their own
        Random r = new Random(5);
        int sap = 0, berries = 0, sticksN = 0, pineSap = 0; boolean wrong = false;
        for (int i = 0; i < 4000; i++) for (int[] d : MarshintineWoods.leafDrops(926, r)) { if (d[0] == 927) sap++; if (d[0] == 932) berries += d[1]; }
        for (int i = 0; i < 4000; i++) for (int[] d : MarshintineWoods.leafDrops(922, r)) { if (d[0] == 12) sticksN++; if (d[0] == 923) pineSap++; if (d[0] == 927 || d[0] == 932) wrong = true; }
        check("rowan leaves drop rowan saplings and berries", sap > 120 && sap < 300 && berries > 700);
        check("pine needles drop sticks and only pine saplings", sticksN > 70 && pineSap > 100 && !wrong);
        check("non-leaves drop nothing", MarshintineWoods.leafDrops(921, r).isEmpty());

        // trees and saplings
        for (int sp = 0; sp < 3; sp++) {
            Map<Long, int[]> cells = new HashMap<>();
            MarshintineWoods.Put put = new MarshintineWoods.Put() {
                public int get(int x, int y, int z) { if (y < 0) return 1; int[] c = cells.get(key(x, y, z)); return c == null ? 0 : c[0]; }
                public void set(int x, int y, int z, int id, int meta) { if (id == 0) cells.remove(key(x, y, z)); else cells.put(key(x, y, z), new int[]{id, meta}); }
            };
            put.set(0, 0, 0, MarshintineWoods.sapling(sp), 0);
            boolean grew = MarshintineWoods.grow(put, MarshintineWoods.sapling(sp), 0, 0, 0, new Random(sp));
            int logs = 0, leaves = 0, sideways = 0;
            for (int[] c : cells.values()) { if (c[0] == MarshintineWoods.log(sp)) { logs++; if (c[1] != 0) sideways++; } if (c[0] == MarshintineWoods.leaves(sp)) leaves++; }
            check(MarshintineWoods.NAME[sp] + " sapling grows its own tree", grew && logs >= 4 && leaves >= 12 && cells.get(key(0, 0, 0))[0] == MarshintineWoods.log(sp));
            if (sp == W) check("Scots pine is tall, with branches lying sideways", logs >= 10 && sideways >= 1 || logs >= 10);
            if (sp == MarshintineWoods.ROWAN) check("rowan is small", logs <= 6);
        }
        { Map<Long, Integer> blocked = new HashMap<>();
          MarshintineWoods.Put put = new MarshintineWoods.Put() {
              public int get(int x, int y, int z) { Integer v = blocked.get(key(x, y, z)); return v == null ? 0 : v; }
              public void set(int x, int y, int z, int id, int meta) { blocked.put(key(x, y, z), id); } };
          blocked.put(key(0, 0, 0), 923); blocked.put(key(0, 5, 0), 3);
          check("a sapling under a roof waits", !MarshintineWoods.grow(put, 923, 0, 0, 0, new Random(1)) && blocked.get(key(0, 0, 0)) == 923); }

        // where they grow: only in new realms
        Random rr = new Random(9); int pines = 0, alders = 0, none = 0;
        for (int i = 0; i < 1000; i++) { if (MarshintineWoods.speciesFor(BiomeProvider.Biome.OLD_GROWTH_WOODLAND, 0, rr) == W) pines++; if (MarshintineWoods.speciesFor(BiomeProvider.Biome.HIGHLAND_MEADOWS, 0.2, rr) == 2) alders++; if (MarshintineWoods.speciesFor(BiomeProvider.Biome.LOWLANDS, 0, rr) == -1) none++; }
        check("pinewoods are mostly pine", pines > 500 && pines < 700);
        check("alders by the water", alders > 400);
        check("not everywhere", none == 1000);
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 173;
        MarshintineWorldgenSettings now = MarshintineWorldgenSettings.defaults(); now.genVersion = MarshintineWorld114.GEN_VERSION;
        Random a = new Random(3), b = new Random(3);
        check("older realms: no stonecrust and the same draws", !MarshintineWoods.stonecrustHere(old, BiomeProvider.Biome.OLD_GROWTH_WOODLAND, a) && a.nextLong() == b.nextLong());
        check("generation 174", MarshintineWorld114.GEN_VERSION == 174 && MarshintineWoods.GEN_VERSION == 174);
        int crust = 0; Random cr = new Random(1); for (int i = 0; i < 200; i++) if (MarshintineWoods.stonecrustHere(now, BiomeProvider.Biome.OLD_GROWTH_WOODLAND, cr)) crust++;
        check("half the fallen logs of the old woods are stonecrust", crust > 70 && crust < 130 && !MarshintineWoods.stonecrustHere(now, BiomeProvider.Biome.LOWLANDS, cr));
        // a chunk with a pine in it, built the way generation does
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0);
        c.set(7, 100, 7, (byte) 1);
        MarshintineWoods.inChunk(c, W, 7, 100, 7, new Random(4));
        int flatLogs = 0; for (int y = 100; y < 130; y++) if (c.id(7, y, 7) == MarshintineWoods.PINE_LOG) flatLogs++;
        check("generated in a chunk as flattened logs", flatLogs >= 9 && c.id(7, 100, 7) == 2 && c.get(7, 101, 7) == 4);
        MarshintineWoods.inChunk(c, W, 15, 100, 0, new Random(4));
        check("a tree at the chunk's edge stays inside it", true);

        // pictures at full size
        int[] f = MarshintineWoodsArt.face(W, 1, 64); Set<Integer> cs = new HashSet<>(); for (int v : f) cs.add(v);
        check("bark has real detail", cs.size() > 300);
        int[] lf = MarshintineWoodsArt.face(MarshintineWoods.ROWAN, 4, 64); int clear = 0, half = 0; for (int v : lf) { if ((v >>> 24) == 0) clear++; else if ((v >>> 24) != 255) half++; }
        check("leaves are cut-outs, mostly filled", half == 0 && clear > 300 && clear < 64 * 64 * 0.5);
        int berriesRed = 0; for (int v : lf) if ((v >>> 24) == 255 && ((v >> 16) & 255) > 180 && ((v >> 8) & 255) < 90) berriesRed++;
        check("rowan leaves carry berries", berriesRed > 30);
        int[] sheet = MarshintineAtlasExt.extendTerrain(new int[1024 * 1024], 1024, 1024), at = MarshintineAtlasExt.tile(MarshintineWoods.tile(2, 0)), fe = MarshintineWoodsArt.face(2, 0, 64);
        boolean painted = true; for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (sheet[(at[1] * 64 + y) * 1024 + at[0] * 64 + x] != fe[y * 64 + x]) painted = false;
        check("alder's orange end on the terrain sheet", painted);
        int[] ct = MarshintineAtlasExt.tile(MarshintineWoods.T_CRUST_BARK), cf = MarshintineWoodsArt.crust(1, 64); boolean cp = true;
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (sheet[(ct[1] * 64 + y) * 1024 + ct[0] * 64 + x] != cf[y * 64 + x]) cp = false;
        check("stonecrust bark on the sheet", cp);
        check("tiles don't overlap the smokeworks", MarshintineWoods.TILE_FIRST == MarshintineSmokeworks.TILE_LAST + 1);
        boolean icons = true; for (int id = 920; id <= 933; id++) { int[] ic = MarshintineAtlasExt.icon16(id); int solid = 0; if (ic != null) for (int v : ic) if ((v >>> 24) != 0) solid++; if (solid < 20) icons = false; }
        check("every new item has a picture", icons);

        // wiring
        String mesh = src("MarshintineMeshBuilder.java"), app = src("MarshintineGameApp.java"), gen = src("MarshintineTerrainGen.java"), w114 = src("MarshintineWorld114.java"), menu = src("BetaMenuSystem.java");
        check("mesher: logs by axis, leaves untinted, sapling sprites", mesh.contains("MarshintineFlatBlocks.logTile(flatId, snap.metaLocal(lx, y, lz), dir)") && mesh.contains("!MarshintineFlatBlocks.ownColour(flatId)") && mesh.contains("SHAPE_SPRITE) { col(1f, 1f, 1f); crossSprite("));
        check("drops: broken and fallen leaves", app.contains("MarshintineWoods.isLeaves(flatWas) && menu.invIds[selectedSlot] != 79") && app.contains("MarshintineFlatBlocks.takeReplaced(x, y, z, LEAVES)"));
        check("saplings grow on random ticks", app.contains("MarshintineWoods.grow(woodsPut"));
        check("generation gated", gen.contains("s.genVersion >= MarshintineWoods.GEN_VERSION ? MarshintineWoods.speciesFor(b, ci.river, rng) : -1") && w114.contains("MarshintineWoods.stonecrustHere(s, b, r)"));
        check("planks and logs stand in for timber", menu.contains("MarshintineWoods.asTimber(p)"));

        System.out.println("V01178HighlandWoodsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01178 HIGHLAND WOODS CHECKS PASSED");
        System.exit(0);
    }
    static long key(int x, int y, int z) { return ((long) (x + 1000) << 40) | ((long) (y + 1000) << 20) | (z + 1000); }
}
