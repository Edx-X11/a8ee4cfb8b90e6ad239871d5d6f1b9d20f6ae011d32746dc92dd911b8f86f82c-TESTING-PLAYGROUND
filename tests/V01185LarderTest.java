package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.185 the Highland Larder: four crops, the Cooking Pot, dishes, food set down, and the 3D campfire. */
public class V01185LarderTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static InfiniteChunkWorld world() throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int dx = -32; dx <= 32; dx += 16) for (int dz = -32; dz <= 32; dz += 16) w.getBlock(dx, 70, dz);
        return w;
    }

    public static void main(String[] args) throws Exception {
        // ids
        check("ids 1166..1204", MarshintineItemRegistry.LAST_EXTRA >= 1204 && MarshintineLarder.FIRST == 1166 && MarshintineLarder.LAST == 1199 && MarshintineBottles.PICKLED_C == 1200 && MarshintineBottles.LAST_C == 1204);
        boolean all = true; for (int id = 1166; id <= 1204; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("crops are flattened # shapes", MarshintineFlatBlocks.shape(1166) == MarshintineFlatBlocks.SHAPE_CROP && MarshintineFlatBlocks.shape(1181) == MarshintineFlatBlocks.SHAPE_CROP && MarshintineFlatBlocks.carrier(1170) == 9);
        check("ripe Glowbells carry glowing lichen's light", MarshintineFlatBlocks.carrier(MarshintineLarder.crop(MarshintineLarder.GLOW_K, 3)) == 95 && MarshintineBlockData.lightLevel(95) > 0);
        check("stages and kinds", MarshintineLarder.cropKind(1173) == 1 && MarshintineLarder.stage(1173) == 3 && MarshintineLarder.ripe(1173) && !MarshintineLarder.ripe(1172) && MarshintineLarder.crop(2, 9) == 1177);
        check("names", "COCK-A-LEEKIE".equals(MarshintineItemRegistry.get(1191).displayName) && "KAIL BROSE".equals(MarshintineItemRegistry.get(1196).displayName) && "PICKLED KAIL".equals(MarshintineItemRegistry.get(1200).displayName));
        check("no clash with the Stew Pot's dishes", MarshintineItemRegistry.get(319).key.equals("cullen_skink") && MarshintineLarder.CULLEN_SKINK == 319);

        // food
        check("dishes fill you", MarshintineFood.hunger(MarshintineLarder.HAGGIS) == 10 && MarshintineFood.hunger(MarshintineLarder.KAIL_BROTH) == 6 && MarshintineFood.saturation(MarshintineLarder.HAGGIS) > 1f);
        check("greens are food, seeds aren't", MarshintineFood.isFood(MarshintineLarder.KAIL) && MarshintineFood.isFood(MarshintineLarder.LEEK) && !MarshintineFood.isFood(MarshintineLarder.OATS) && !MarshintineFood.isFood(MarshintineLarder.KAIL_SEEDS));
        check("bowl dishes give the bowl back", MarshintineLarder.inBowl(1190) && MarshintineLarder.inBowl(1196) && !MarshintineLarder.inBowl(1197) && !MarshintineLarder.inBowl(319));
        check("Glowbell dishes sharpen your eyes", MarshintineLarder.glows(1195) && MarshintineLarder.glows(1199) && !MarshintineLarder.glows(1190));
        check("every new food has a pickled kind", MarshintineBottles.pickledOf(MarshintineLarder.KAIL) == 1200 && MarshintineBottles.pickledOf(MarshintineLarder.OATCAKES) == 1204 && MarshintineBottles.rawOf(1203) == MarshintineLarder.HAGGIS);
        check("pickled is a little more filling", MarshintineFood.hunger(1200) == MarshintineFood.hunger(MarshintineLarder.KAIL) + 1);

        // sowing and seeds
        check("what sows what", MarshintineLarder.kindForSeed(1182) == 0 && MarshintineLarder.kindForSeed(1183) == 1 && MarshintineLarder.kindForSeed(1185) == 2 && MarshintineLarder.kindForSeed(1186) == 3 && MarshintineLarder.kindForSeed(1184) == -1);
        Random r = new Random(3); Set<Integer> wild = new HashSet<>(); int none = 0;
        for (int i = 0; i < 2000; i++) { int s = MarshintineLarder.fernSeed(r); if (s == 0) none++; else wild.add(s); }
        check("heather fern gives wild oats, kail seeds and leeks, mostly nothing", wild.equals(Set.of(1182, 1183, 1185)) && none > 1500);
        int bulbs = 0; for (int i = 0; i < 1000; i++) if (MarshintineLarder.lichenBulb(r)) bulbs++;
        check("lichen gives a Glowbell Bulb about one time in five", bulbs > 150 && bulbs < 250);
        List<int[]> ripeKail = MarshintineLarder.drops(1173, false, new Random(1)), young = MarshintineLarder.drops(1171, false, new Random(1));
        check("ripe crops give their harvest, young ones their seed", ripeKail.get(0)[0] == MarshintineLarder.KAIL && ripeKail.get(0)[1] >= 2 && young.size() == 1 && young.get(0)[0] == MarshintineLarder.KAIL_SEEDS);
        check("rich soil gives one more", MarshintineLarder.drops(1169, true, new Random(5)).get(0)[1] == MarshintineLarder.drops(1169, false, new Random(5)).get(0)[1] + 1);
        check("kail and Glowbells grow on when picked, oats and leeks don't", MarshintineLarder.regrows(1) && MarshintineLarder.regrows(3) && !MarshintineLarder.regrows(0) && !MarshintineLarder.regrows(2));

        // growth
        check("Glowbells sulk in the sun", MarshintineLarder.growthRate(3, true, false, false, true, null) < MarshintineLarder.growthRate(3, true, false, false, false, null));
        check("kail and leeks stand the winter better than oats", MarshintineLarder.seasonFactor(1, MarshintineStratosphere.Season.WINTER) > MarshintineLarder.seasonFactor(0, MarshintineStratosphere.Season.WINTER)
                && MarshintineLarder.seasonFactor(2, MarshintineStratosphere.Season.WINTER) > MarshintineLarder.seasonFactor(0, MarshintineStratosphere.Season.WINTER));
        check("dry, poor soil is slower", MarshintineLarder.growthRate(0, false, false, false, true, null) < MarshintineLarder.growthRate(0, true, true, false, true, null));

        // in a world: sow, grow, pick, pop
        InfiniteChunkWorld w = world();
        int x = 3, z = 3, y = 400;
        for (int dy = 0; dy < 90; dy++) { w.setBlock(x, y + 1 + dy, z, 0); w.setBlock(x + 1, y + 1 + dy, z, 0); }
        w.setBlock(x + 1, y, z, 2);
        w.setBlock(x, y, z, 2, MarshintineFarm.farmMeta(true, false));
        check("sowing on farmland", MarshintineLarder.plant(w, x, y, z, MarshintineLarder.KAIL_SEEDS) == 1 && w.getFlatIfLoaded(x, y + 1, z) == 1170);
        check("not twice", MarshintineLarder.plant(w, x, y, z, MarshintineLarder.KAIL_SEEDS) == -1);
        check("not on plain dirt", MarshintineLarder.plant(w, x + 1, y, z, MarshintineLarder.OATS) == -1);
        Random g = new Random(9); int steps = 0;
        while (!MarshintineLarder.ripe(w.getFlatIfLoaded(x, y + 1, z)) && steps < 200000) { MarshintineLarder.tickCrop(w, w.getFlatIfLoaded(x, y + 1, z), x, y + 1, z, 0.5f, false, MarshintineStratosphere.Season.SPRING, g, null); steps++; }
        check("it grows to ripe", MarshintineLarder.ripe(w.getFlatIfLoaded(x, y + 1, z)));
        List<int[]> picked = MarshintineLarder.handPick(w, x, y + 1, z, g);
        check("picking kail leaves the plant", picked != null && picked.get(0)[0] == MarshintineLarder.KAIL && w.getFlatIfLoaded(x, y + 1, z) == MarshintineLarder.crop(1, 1));
        check("bone meal pushes it on", MarshintineLarder.boneMeal(w, x, y + 1, z, g) && MarshintineLarder.stage(w.getFlatIfLoaded(x, y + 1, z)) >= 2);
        int[] got = new int[1];
        w.setBlock(x, y, z, 2, 0);   // the farmland goes
        MarshintineLarder.tickCrop(w, w.getFlatIfLoaded(x, y + 1, z), x, y + 1, z, 0.5f, false, null, g, (a, b, c, item, n) -> got[0] = item);
        check("a crop with no farmland under it pops off and gives its seed", w.getFlatIfLoaded(x, y + 1, z) == 0 && got[0] == MarshintineLarder.KAIL_SEEDS);

        // the pot
        check("dishes match in any order", MarshintineLarder.match(new int[]{1185, 1184, 155, 1184, 0, 0}).result() == MarshintineLarder.KAIL_BROTH
                && MarshintineLarder.match(new int[]{1185, 190, 1185, 0, 0, 0}).result() == MarshintineLarder.COCK_A_LEEKIE);
        check("either meat for stovies, any smoked fish for skink", MarshintineLarder.match(new int[]{460, 189, 460, 1185, 0, 0}).result() == 320 && MarshintineLarder.match(new int[]{607, 460, 1185, 0, 0, 0}).result() == 319);
        check("haggis needs all six", MarshintineLarder.match(new int[]{182, 1182, 1182, 1185, 459, 460}).result() == MarshintineLarder.HAGGIS && MarshintineLarder.match(new int[]{182, 1182, 1182, 1185, 459, 0}) == null);
        check("too much or too little is nothing", MarshintineLarder.match(new int[]{1184, 1184, 1185, 155, 1185, 0}) == null && MarshintineLarder.match(new int[]{1184, 0, 0, 0, 0, 0}) == null);
        boolean distinct = true; Set<String> sigs = new HashSet<>();
        for (MarshintineLarder.Dish d : MarshintineLarder.DISHES) { List<String> k = new ArrayList<>(); for (int[] s : d.needs()) k.add(Arrays.toString(s)); Collections.sort(k); if (!sigs.add(k.toString())) distinct = false; }
        check("no two dishes from the same pot", distinct);
        MarshintineLarder.open(null);
        String key = "10,80,10"; String[] msg = new String[1];
        check("an empty hand on an empty pot says so", MarshintineLarder.usePot(key, 0, true, got, msg) == 0 && msg[0].contains("EMPTY"));
        check("something that isn't an ingredient doesn't go in", MarshintineLarder.usePot(key, 3, true, got, msg) == 0 && MarshintineLarder.pot(key) == null);
        for (int i : new int[]{1184, 1184, 1185}) MarshintineLarder.usePot(key, i, true, got, msg);
        check("ingredients go in", MarshintineLarder.pot(key).count() == 3);
        check("the last one comes back out", MarshintineLarder.usePot(key, 0, true, got, msg) == 2 && got[0] == 1185 && MarshintineLarder.pot(key).count() == 2);
        MarshintineLarder.usePot(key, 1185, true, got, msg); MarshintineLarder.usePot(key, 155, true, got, msg);
        check("it names the dish", msg[0].contains("KAIL BROTH"));
        MarshintineLarder.tick(10f, k -> false);
        check("no fire, no cooking", MarshintineLarder.pot(key).servings == 0 && MarshintineLarder.pot(key).time == 0);
        for (int i = 0; i < 8; i++) MarshintineLarder.tick(4f, k -> true);
        check("over a fire it cooks into three servings", MarshintineLarder.pot(key).servings == 3 && MarshintineLarder.pot(key).result == MarshintineLarder.KAIL_BROTH && MarshintineLarder.takeChanged().contains(key));
        check("broth wants a bowl", MarshintineLarder.usePot(key, 0, true, got, msg) == 0 && msg[0].contains("BOWL"));
        check("a bowl ladles out one", MarshintineLarder.usePot(key, 150, true, got, msg) == 3 && got[0] == MarshintineLarder.KAIL_BROTH && MarshintineLarder.pot(key).servings == 2);
        Path dir = Files.createTempDirectory("larder");
        MarshintineLarder.open(dir); MarshintineLarder.POTS.clear();
        MarshintineLarder.usePot(key, 1182, true, got, msg); MarshintineLarder.usePot(key, 1182, true, got, msg);
        MarshintineLarder.serve("1,2,3", MarshintineLarder.HAGGIS); MarshintineLarder.serve("d1:4,5,6", 457);
        MarshintineLarder.save(); MarshintineLarder.open(dir);
        check("pots and set food survive a save", MarshintineLarder.pot(key) != null && MarshintineLarder.pot(key).count() == 2 && MarshintineLarder.servedAt("1,2,3") == MarshintineLarder.HAGGIS && MarshintineLarder.servedAt("d1:4,5,6") == 457);
        List<int[]> spilt = MarshintineLarder.broken(key);
        check("a broken pot spills what is in it", spilt.size() == 2 && MarshintineLarder.pot(key) == null);
        Files.write(MarshintineRealmLayout.dataDir(dir).resolve("larder.txt"), List.of("P a 3 0 0 0 0 0 5 1190 9", "D b 3", "D c fish", "P"));
        MarshintineLarder.open(dir);
        check("bad lines are skipped, servings capped", MarshintineLarder.pot("a") != null && MarshintineLarder.pot("a").count() == 0 && MarshintineLarder.pot("a").servings == 3 && MarshintineLarder.servedAt("b") == 0);
        check("heat: a campfire, magma, lava, a lit kiln", MarshintineLarder.heats(72, 0, false) && MarshintineLarder.heats(39, 0, false) && MarshintineLarder.heats(6, 0, true) && !MarshintineLarder.heats(8, 0, false) && !MarshintineLarder.heats(3, 0, false));
        MarshintineLarder.open(null);

        // food set down
        check("what can be set down", MarshintineLarder.servable(1197) && MarshintineLarder.servable(457) && MarshintineLarder.servable(147) && MarshintineLarder.servable(320) && !MarshintineLarder.servable(1184) && !MarshintineLarder.servable(3));
        MarshintineLarder.serve("p", 1192);
        check("a set-down bowl dish draws a bowl and its broth", MarshintineLarder.plateParts("p", 0).size() >= 7);
        check("a real plate draws its band", MarshintineLarder.plateParts("q", MarshintineLarder.REAL_PLATE).size() >= 6);
        check("plates keep their mark while their food changes", (MarshintineLarder.stateBits("p") & MarshintineLarder.REAL_PLATE) == 0 && MarshintineLarder.stateBits("p") != 0);
        check("taking it off", MarshintineLarder.unserve("p") == 1192 && MarshintineLarder.unserve("p") == 0);
        check("crops are built in 3D, bigger as they grow", MarshintineLarder.cropModel(1177, 1).size() > MarshintineLarder.cropModel(1174, 1).size() && MarshintineLarder.cropModel(1169, 1).size() > 40 && MarshintineLarder.cropModel(1173, 1).size() > 20);
        check("a field isn't stamped", !Arrays.deepEquals(MarshintineLarder.cropModel(1169, 1).toArray(), MarshintineLarder.cropModel(1169, 2).toArray()));
        int[] fl = MarshintineLarder.face(MarshintineLarder.T_FIRE, 64); int lit = 0; for (int q : fl) if ((q >>> 24) != 0) lit++;
        check("the campfire's flames are a soft picture of licking tongues", lit > 600 && lit < 3000);

        // crafting through the workbench
        check("a cooking pot", Arrays.equals(craft(new int[]{0, 12, 0, 85, 0, 85, 85, 85, 85}), new int[]{MarshintineLarder.POT, 1}));
        check("plates", Arrays.equals(craft(new int[]{168, 168, 0, 0, 0, 0, 0, 0, 0}), new int[]{MarshintineLarder.PLATE, 2}));
        check("oatcakes", Arrays.equals(craft(new int[]{1182, 1182, 1182, 0, 0, 0, 0, 0, 0}), new int[]{MarshintineLarder.OATCAKES, 3}));
        check("Glowbell Tart", Arrays.equals(craft(new int[]{1187, 1187, 0, 145, 155, 0, 0, 0, 0}), new int[]{MarshintineLarder.GLOWBELL_TART, 1}));
        check("cranachan on the workbench", Arrays.equals(craft(new int[]{1182, 102, 653, 0, 0, 0, 0, 0, 0}), new int[]{322, 1}));
        check("kail seeds and Glowbell Bulbs", Arrays.equals(craft(new int[]{1184, 0, 0, 0, 0, 0, 0, 0, 0}), new int[]{1183, 2}) && Arrays.equals(craft(new int[]{1187, 1187, 0, 0, 0, 0, 0, 0, 0}), new int[]{1186, 1}));

        // pictures
        boolean icons = true; Set<String> pics = new HashSet<>();
        for (int id = 1166; id <= 1199; id++) { int[] ic = MarshintineLarder.iconAt(id, 32); int solid = 0; for (int v : ic) if ((v >>> 24) != 0) solid++; if (solid < 40) icons = false; pics.add(Arrays.toString(ic)); }
        check("every Larder item has its own picture", icons && pics.size() == 34);
        int[] sheet = MarshintineAtlasExt.extendTerrain(new int[1024 * 1024], 1024, 1024), at = MarshintineAtlasExt.tile(MarshintineLarder.T_CROP0 + 15), fr = MarshintineLarder.face(MarshintineLarder.T_CROP0 + 15, 64);
        boolean painted = true; for (int yy = 0; yy < 64; yy++) for (int xx = 0; xx < 64; xx++) if (sheet[(at[1] * 64 + yy) * 1024 + at[0] * 64 + xx] != fr[yy * 64 + xx]) painted = false;
        check("ripe Glowbells on the terrain sheet", painted);
        int[] k0 = MarshintineLarder.face(MarshintineLarder.T_CROP0 + 4, 64), k3 = MarshintineLarder.face(MarshintineLarder.T_CROP0 + 7, 64); int n0 = 0, n3 = 0;
        for (int v : k0) if ((v >>> 24) != 0) n0++; for (int v : k3) if ((v >>> 24) != 0) n3++;
        check("crops grow bigger stage by stage", n3 > n0 * 2);

        // wiring
        String app = src("MarshintineGameApp.java"), mesh = src("MarshintineMeshBuilder.java"), farm = src("MarshintineFarm.java"), in = src("MarshintineInputHandler.java"), life = src("MarshintineWorldLifecycle.java"), glue = src("MarshintineMachinesGlue.java");
        check("the farm ticks our crops and keeps their farmland", farm.contains("MarshintineLarder.tickCrop(") && farm.contains("MarshintineLarder.isCrop(w.getFlatIfLoaded(x, y + 1, z))") && farm.contains("MarshintineLarder.boneMeal("));
        check("sowing, picking and the pot in the game", app.contains("MarshintineLarder.plant(chunkWorld") && app.contains("MarshintineLarder.handPick(") && app.contains("boolean larderRightClick()") && in.contains("app.larderRightClick()"));
        check("the larder clicks come before eating", in.indexOf("app.larderRightClick()") < in.indexOf("app.eatHeld()"));
        check("pots simmer each tick", app.contains("MarshintineLarder.tick(dt,"));
        check("bowls come back, Glowbells glow", app.contains("if (MarshintineLarder.inBowl(id)) menu.giveOrDrop(150, 1);") && app.contains("MarshintineLarder.GLOW_SECONDS"));
        check("crops drop their harvest; seeds from ferns and lichen", app.contains("MarshintineLarder.drops(flatWas") && app.contains("MarshintineLarder.fernSeed(") && app.contains("MarshintineLarder.lichenBulb("));
        check("drawn as models and crops", mesh.contains("MarshintineLarder.isModel(s.extLocal(lx, y, lz))") && mesh.contains("MarshintineLarder.isModel(snap.extLocal(lx, y, lz))) return false") && mesh.contains("MarshintineLarder.isModel(snap.extLocal(lx, y, lz))) return true") && mesh.contains("MarshintineLarder.cropModel(d.id()"));
        check("a pot on a campfire sits down on its logs", mesh.contains("MarshintineLarder.ON_FIRE_DROP") && MarshintineLarder.ON_FIRE_DROP > 8 && MarshintineLarder.ON_FIRE_DROP < 13);
        check("the campfire is a model now", mesh.contains("a real campfire: a ring of fieldstones") && !mesh.contains("float pad = (b == CAMPFIRE) ? 0.08f : 0.42f"));
        check("saved with the realm, spilled when broken", life.contains("MarshintineLarder.save()") && life.contains("MarshintineLarder.open(dir)") && glue.contains("MarshintineLarder.broken("));

        System.out.println("V01185LarderTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01185 LARDER CHECKS PASSED");
        System.exit(0);
    }
}
