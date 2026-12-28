package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.180 Pottery and Flower Pots, and the larger built-in id space. */
public class V01180PotteryTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        final int C = 168;
        check("ids 998..1058", MarshintineItemRegistry.LAST_EXTRA >= 1058 && MarshintinePottery.FIRST == 998 && MarshintinePottery.LAST == 1058);
        boolean all = true; for (int id = 998; id <= 1058; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "UNFIRED JUG".equals(MarshintineItemRegistry.get(999).displayName) && "TERRACOTTA URN".equals(MarshintineItemRegistry.get(1004).displayName)
                && "COBALT URN".equals(MarshintineItemRegistry.get(1006 + 2 * 8 + 1).displayName) && "STAG URN".equals(MarshintineItemRegistry.get(1048 + 5 + 3).displayName)
                && "SEA GREEN FLOWER POT".equals(MarshintineItemRegistry.get(1037).displayName) && "POTTER'S KNIFE".equals(MarshintineItemRegistry.get(1058).displayName));
        check("pottery is a model on Highland Bricks, mined by hand", MarshintineFlatBlocks.carrier(1002) == 195 && MarshintinePottery.isModel(1057) && !MarshintinePottery.isModel(1058)
                && "NONE".equals(MarshintineItemRegistry.get(1002).miningRequirement));
        check("the knife wears", MarshintineToolWear.max(1058) == 64);

        // the id space
        check("built-ins may go to 16383; mods start at 16384", MarshintineItemRegistry.DYNAMIC_FIRST == 16384 && !MarshintineItemRegistry.isDynamic(1058));
        check("ids past the extension rows map to icon pages and back", MarshintineAtlasMap.pageFirst() == MarshintineAtlasMap.EXT_MAX + 1
                && MarshintineAtlasMap.itemSlot(MarshintineAtlasMap.EXT_MAX + 1)[1] == MarshintineAtlasMap.DYNAMIC_ROW0 && MarshintineIconPages.where(MarshintineAtlasMap.EXT_MAX + 1)[0] == 0
                && MarshintineAtlasMap.itemSlot(MarshintineAtlasMap.EXT_MAX + 18)[0] == 1 && MarshintineAtlasMap.itemSlot(MarshintineAtlasMap.EXT_MAX + 18)[1] == MarshintineAtlasMap.DYNAMIC_ROW0 + 1);
        int dyn = MarshintineItemRegistry.registerDynamic("testmod:clay_thing", "Clay Thing", 64, 0, 0, null);
        check("a mod item gets an id past the built-ins", dyn >= 16384 && MarshintineItemRegistry.isDynamic(dyn));
        String mesh = src("ExtrudedItemMesh.java"), menu = src("BetaMenuSystem.java");
        check("held, dropped and inventory icons read pages from the same start", mesh.contains("MarshintineAtlasMap.pageFirst() + (ty - MarshintineAtlasMap.DYNAMIC_ROW0) * 16 + tx") && menu.contains("MarshintineAtlasMap.pagedId(bid)"));

        // shaping clay
        check("a pot from five clay", Arrays.equals(craft(new int[]{C, 0, C, C, C, C, 0, 0, 0}), new int[]{998, 1}));
        check("a jug", Arrays.equals(craft(new int[]{0, C, 0, C, 0, C, C, C, C}), new int[]{999, 1}));
        check("an urn", Arrays.equals(craft(new int[]{C, 0, C, C, 0, C, C, C, C}), new int[]{1000, 1}));
        check("a flower pot from three", Arrays.equals(craft(new int[]{C, 0, C, 0, C, 0, 0, 0, 0}), new int[]{1001, 1}));
        check("the knife", Arrays.equals(craft(new int[]{141, 0, 0, 12, 0, 0, 0, 0, 0}), new int[]{1058, 1}));
        check("a lone clay still makes nothing new", craft(new int[]{C, 0, 0, 0, 0, 0, 0, 0, 0}) == null || craft(new int[]{C, 0, 0, 0, 0, 0, 0, 0, 0})[0] < 998);

        // firing
        boolean fires = true;
        for (int s = 0; s < 4; s++) { boolean f = false; for (MarshintineKiln.Recipe r : MarshintineKiln.BUILTIN) if (r.inA == 998 + s && r.out == 1002 + s) f = true; if (!f) fires = false; }
        for (int k = 0; k < 10; k++) { boolean f = false; for (MarshintineKiln.Recipe r : MarshintineKiln.BUILTIN) if (r.inA == 1038 + k && r.out == 1048 + k) f = true; if (!f) fires = false; }
        check("the kiln fires every unfired piece, carving kept", fires);

        // glazing
        int[] cob = craft(new int[]{1004, MarshintineDyes.ALL[0].id(), 0, 0, 0, 0, 0, 0, 0});
        check("a terracotta urn and a dye take a glaze", cob != null && MarshintinePottery.shape(cob[0]) == MarshintinePottery.URN && MarshintinePottery.glaze(cob[0]) >= 0);
        int cobalt = 0; for (MarshintineDyes.Dye d : MarshintineDyes.ALL) if (d.key().equals("cobalt_blue_dye")) cobalt = d.id();
        check("cobalt dye gives the cobalt glaze", craft(new int[]{1002, cobalt, 0, 0, 0, 0, 0, 0, 0})[0] == 1006 + 1);
        check("charcoal gives tenmoku, bone white gives ash white", craft(new int[]{27, 1003, 0, 0, 0, 0, 0, 0, 0})[0] == 1006 + 8 + 4 && craft(new int[]{1005, 681, 0, 0, 0, 0, 0, 0, 0})[0] == 1006 + 24 + 5);
        { int[] ug = craft(new int[]{998, cobalt, 0, 0, 0, 0, 0, 0, 0}); check("unfired clay takes no glaze", ug == null || ug[0] == 0); }
        Set<Integer> glazes = new HashSet<>(); for (MarshintineDyes.Dye d : MarshintineDyes.ALL) glazes.add(MarshintinePottery.nearestGlaze(d.id()));
        glazes.add(MarshintinePottery.nearestGlaze(27)); glazes.add(MarshintinePottery.nearestGlaze(215));
        check("every glaze can be made", glazes.size() == 8);

        // carving
        int id = 998; List<Integer> seen = new ArrayList<>();
        for (int i = 0; i < 6; i++) { id = MarshintinePottery.carveNext(id); seen.add(id); }
        check("the knife carves each design in turn, then back to plain", seen.equals(List.of(1038, 1039, 1040, 1041, 1042, 998)));
        check("an urn carves too, a jug doesn't, fired clay doesn't", MarshintinePottery.carveNext(1000) == 1043 && MarshintinePottery.carveNext(999) == 0 && MarshintinePottery.carveNext(1002) == 0);
        check("carved pieces keep their shape and design", MarshintinePottery.shape(1052) == MarshintinePottery.POT && MarshintinePottery.design(1052) == 4 && MarshintinePottery.shape(1055) == MarshintinePottery.URN && MarshintinePottery.design(1055) == 2);

        // flower pots
        check("only fired flower pots plant", MarshintinePottery.isFlowerPot(1005) && MarshintinePottery.isFlowerPot(1033) && !MarshintinePottery.isFlowerPot(1001) && !MarshintinePottery.isFlowerPot(1002));
        MarshintinePottery.PLANTS.clear();
        int[] got = new int[1];
        check("a rose plants", MarshintinePottery.use("1,2,3", 9, got) == 1 && MarshintinePottery.plantAt(1, 2, 3) == 9);
        check("a second plant doesn't fit", MarshintinePottery.use("1,2,3", 358, got) == 0);
        check("an empty hand takes it back", MarshintinePottery.use("1,2,3", 0, got) == 2 && got[0] == 9 && MarshintinePottery.plantAt(1, 2, 3) == 0);
        check("cobble won't grow", MarshintinePottery.use("1,2,3", 4, got) == 0);
        MarshintinePottery.use("4,5,6", MarshintineWoods.ROWAN_SAPLING, got);
        check("breaking gives the plant back", MarshintinePottery.broken("4,5,6") == MarshintineWoods.ROWAN_SAPLING && MarshintinePottery.broken("4,5,6") == 0);
        boolean tiles = true; for (int p : MarshintinePottery.POTTABLE) if (MarshintinePottery.plantTile(p) == null) tiles = false;
        check("every pottable plant has a sprite", tiles);
        Path dir = Files.createTempDirectory("pots");
        MarshintinePottery.open(dir); MarshintinePottery.PLANTS.put("7,8,9", 357); MarshintinePottery.PLANTS.put("d1:1,1,1", 100); MarshintinePottery.save();
        MarshintinePottery.open(dir);
        check("flowerpots.txt round-trips", MarshintinePottery.PLANTS.size() == 2 && MarshintinePottery.PLANTS.get("7,8,9") == 357 && MarshintinePottery.PLANTS.get("d1:1,1,1") == 100);
        Files.writeString(MarshintineRealmLayout.dataDir(dir).resolve("flowerpots.txt"), "1,1,1 4\nbad\n2,2,2 x\n3,3,3 9\n");
        MarshintinePottery.open(dir);
        check("a damaged line or an unplantable id is skipped", MarshintinePottery.PLANTS.size() == 1 && MarshintinePottery.PLANTS.get("3,3,3") == 9);
        MarshintinePottery.open(null);

        // models and pictures
        for (int s = 0; s < 4; s++) {
            boolean in = true; for (float[] b : MarshintinePottery.model(s)) { for (int k = 0; k < 6; k++) if (b[k] < 0 || b[k] > 16) in = false; if (b[0] >= b[3] || b[1] >= b[4] || b[2] >= b[5]) in = false; }
            check(MarshintinePottery.SHAPE_NAME[s] + " model stays in its block", in);
        }
        boolean belly = false; for (float[] b : MarshintinePottery.model(MarshintinePottery.URN)) if (b[6] == 0) belly = true;
        check("the urn has a belly to carve", belly);
        int[] k = MarshintinePottery.face(MarshintinePottery.T_CARVED0 + 3, 64), plain = MarshintinePottery.face(MarshintinePottery.T_TERRACOTTA, 64); int diff = 0;
        for (int i = 0; i < k.length; i++) if (k[i] != plain[i]) diff++;
        check("the stag is cut into the clay", diff > 150 && diff < 1800);
        int[] cel = MarshintinePottery.face(MarshintinePottery.T_GLAZE0, 64); long g = 0, r = 0; for (int c : cel) { g += (c >> 8) & 255; r += (c >> 16) & 255; }
        check("celadon is green", g > r);
        boolean icons = true; for (int i = 998; i <= 1058; i++) { int[] ic = MarshintineAtlasExt.icon16(i); int solid = 0; if (ic != null) for (int v : ic) if ((v >>> 24) != 0) solid++; if (solid < 20) icons = false; }
        check("every piece has a picture", icons);
        int[] sheet = MarshintineAtlasExt.extendTerrain(new int[1024 * 1024], 1024, 1024), at = MarshintineAtlasExt.tile(MarshintinePottery.T_CARVED0 + 2), fr = MarshintinePottery.face(MarshintinePottery.T_CARVED0 + 2, 64);
        boolean painted = true; for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (sheet[(at[1] * 64 + y) * 1024 + at[0] * 64 + x] != fr[y * 64 + x]) painted = false;
        check("the beast on the terrain sheet", painted);
        check("tiles after World of Colour", MarshintinePottery.TILE_FIRST == MarshintineColour.TILE_LAST + 1);

        // wiring
        String app = src("MarshintineGameApp.java"), mb = src("MarshintineMeshBuilder.java"), wl = src("MarshintineWorldLifecycle.java"), mg = src("MarshintineMachinesGlue.java");
        check("knife and flower pots on right-click", app.contains("MarshintinePottery.carveNext(flatHere)") && app.contains("MarshintinePottery.isFlowerPot(flatHere)"));
        check("pots turn to you when set down", app.contains("MarshintinePottery.isModel(flatPlace)"));
        check("drawn as models, never as cubes", mb.contains("emitPottery(s.baseWx + lx, y, s.baseWz + lz") && mb.contains("MarshintinePottery.isModel(snap.extLocal(lx, y, lz))) return false;"));
        check("saved with the realm, spilled when broken", wl.contains("MarshintinePottery.save();") && wl.contains("MarshintinePottery.open(dir);") && mg.contains("MarshintinePottery.broken("));

        System.out.println("V01180PotteryTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01180 POTTERY CHECKS PASSED");
        System.exit(0);
    }
}
