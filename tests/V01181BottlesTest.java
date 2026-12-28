package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.181 Bottles, Jars and the Press: sea shale and its glass, the press, jars and crocks, pickling every food. */
public class V01181BottlesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        final int B = MarshintineBottles.FIRST;
        check("ids 1059..1135", MarshintineItemRegistry.LAST_EXTRA >= 1135 && B == 1059 && MarshintineBottles.LAST == 1135 && MarshintineBottles.FOODS.length == 66);
        boolean all = true; for (int id = 1059; id <= 1135; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "SEA SHALE".equals(MarshintineItemRegistry.get(1059).displayName) && "THE PRESS".equals(MarshintineItemRegistry.get(1062).displayName)
                && "PICKLED NEEP".equals(MarshintineItemRegistry.get(MarshintineBottles.pickledOf(459)).displayName) && "PICKLED EGG".equals(MarshintineItemRegistry.get(MarshintineBottles.pickledOf(154)).displayName)
                && "PICKLED SAMPHIRE".equals(MarshintineItemRegistry.get(1135).displayName) && "PICKLED HERRING".equals(MarshintineItemRegistry.get(MarshintineBottles.pickledOf(606)).displayName));
        Set<Integer> seen = new HashSet<>(); boolean unique = true; for (int f : MarshintineBottles.FOODS) if (!seen.add(f)) unique = false;
        check("each food pickles once", unique);
        boolean everyFood = true;
        for (int id = 1; id < 1059; id++) if (MarshintineFood.isFood(id) && id != 145 && !MarshintineBottles.pickleable(id)) { everyFood = false; System.out.println("  no pickle for " + id); }
        check("every food in the game (but sugar) has a pickled kind", everyFood);
        boolean better = true;
        for (int i = 0; i < MarshintineBottles.FOODS.length; i++) {
            int raw = MarshintineBottles.FOODS[i], pk = MarshintineBottles.PICKLED0 + i;
            if (!MarshintineFood.isFood(pk)) better = false;
            if (MarshintineFood.isFood(raw) && (MarshintineFood.HUNGER[pk] < Math.min(10, MarshintineFood.HUNGER[raw]) || MarshintineFood.SAT[pk] < MarshintineFood.SAT[raw] - 0.001f)) better = false;
        }
        check("pickled food fills at least as well and keeps you full longer", better);
        check("shale is stone, its glass is glass, the press is timber", MarshintineFlatBlocks.mineAs(1059) == 3 && MarshintineFlatBlocks.carrier(1060) == 26 && "AXE".equals(MarshintineItemRegistry.get(1062).miningRequirement));
        check("models, not cubes", MarshintineBottles.isModel(1062) && MarshintineBottles.isModel(1069) && !MarshintineBottles.isModel(1059) && !MarshintineBottles.isModel(1070));

        // the id space at work: pickles past 1096 live on icon pages
        check("pickles past the atlas rows sit on icon pages", MarshintineAtlasMap.pagedId(1100) && MarshintineAtlasMap.onIconPage(MarshintineAtlasMap.itemSlot(1135)[1]) && !MarshintineAtlasMap.pagedId(1096));
        boolean icons = true; for (int id = 1059; id <= 1135; id++) { int[] ic = MarshintineAtlasExt.icon16(id); int solid = 0; if (ic != null) for (int v : ic) if ((v >>> 24) != 0) solid++; if (solid < 20) icons = false; }
        check("everything has a picture", icons);
        MarshintineIconPages.resetForTests();
        MarshintineAtlasExt.paintPagedBuiltins();
        int painted = 0; for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) if ((MarshintineIconPages.pixel(1120, x, y) >>> 24) != 0) painted++;
        check("a paged pickle is painted on its page", painted > 100);

        // crafting and firing
        check("the press", Arrays.equals(craft(new int[]{10, 85, 10, 0, 55, 0, 10, 10, 10}), new int[]{1062, 1}));
        boolean fires = false, f2 = false, f3 = false;
        for (MarshintineKiln.Recipe r : MarshintineKiln.BUILTIN) { if (r.inA == 1059 && r.out == 1060) fires = true; if (r.inA == 1066 && r.out == 1067) f2 = true; if (r.inA == 1068 && r.out == 1069) f3 = true; }
        check("the kiln fires shale to glass and clay to stoneware", fires && f2 && f3);

        // the press
        int bottles = 0, jars = MarshintineBottles.JARS;
        check("bottle mode: clear glass makes two glass bottles", Arrays.equals(MarshintineBottles.press(bottles, 26), new int[]{654, 2, 1}));
        check("jar mode: a glass jar", Arrays.equals(MarshintineBottles.press(jars, 26), new int[]{1063, 1, 1}));
        check("sea shale glass: bottles and jars", MarshintineBottles.press(bottles, 1060)[0] == 1064 && MarshintineBottles.press(jars, 1060)[0] == 1065);
        check("clay: a bottle from one, a crock from two", Arrays.equals(MarshintineBottles.press(bottles, 168), new int[]{1066, 1, 1}) && Arrays.equals(MarshintineBottles.press(jars, 168), new int[]{1068, 1, 2}));
        check("anything else isn't pressed", MarshintineBottles.press(bottles, 4) == null);

        // pickling
        MarshintineBottles.open(null);
        int[] out = new int[1]; String[] msg = new String[1];
        check("food needs brine first", MarshintineBottles.use("1,64,1", 459, out, msg) == 0 && msg[0].contains("BRINE"));
        check("sea salt makes brine", MarshintineBottles.use("1,64,1", 1061, out, msg) == 1 && MarshintineBottles.jar("1,64,1").brine);
        check("salt twice does nothing", MarshintineBottles.use("1,64,1", 1061, out, msg) == 0);
        for (int i = 0; i < 8; i++) MarshintineBottles.use("1,64,1", 459, out, msg);
        check("eight neeps go in, no more", MarshintineBottles.jar("1,64,1").count == 8 && MarshintineBottles.use("1,64,1", 459, out, msg) == 0);
        check("one kind at a time", MarshintineBottles.use("1,64,1", 460, out, msg) == 0 || MarshintineBottles.jar("1,64,1").count == 8);
        for (int i = 0; i < 300; i++) MarshintineBottles.tick(1f);
        check("after a while in brine they pickle", MarshintineBottles.jar("1,64,1").pickled && MarshintineBottles.takeRipened().contains("1,64,1"));
        check("the jar shows it", MarshintineBottles.metaBits("1,64,1") == (MarshintineBottles.HAS | MarshintineBottles.PICKLED));
        check("an empty hand takes a pickled neep out", MarshintineBottles.use("1,64,1", 0, out, msg) == 2 && out[0] == MarshintineBottles.pickledOf(459) && MarshintineBottles.jar("1,64,1").count == 7);
        check("a broken jar spills what's left", MarshintineBottles.broken("1,64,1").get(0)[1] == 7 && MarshintineBottles.jar("1,64,1") == null);
        MarshintineBottles.use("2,64,2", MarshintineBottles.pickledOf(606), out, msg);
        check("pickles already made are kept in a jar, no brine needed", MarshintineBottles.jar("2,64,2").count == 1 && MarshintineBottles.jar("2,64,2").pickled);
        MarshintineBottles.use("2,64,2", 0, out, msg);
        check("and the last one out leaves it empty", MarshintineBottles.jar("2,64,2") == null && out[0] == MarshintineBottles.pickledOf(606));
        MarshintineBottles.use("3,64,3", 1061, out, msg); MarshintineBottles.use("3,64,3", 606, out, msg);
        MarshintineBottles.tick(100f);
        check("a huge tick (a pause) is ignored", !MarshintineBottles.jar("3,64,3").pickled && MarshintineBottles.jar("3,64,3").time == 0);
        MarshintineBottles.tick(2f);
        check("raw food taken back out is still raw", MarshintineBottles.use("3,64,3", 0, out, msg) == 2 && out[0] == 606);
        Path dir = Files.createTempDirectory("jars");
        MarshintineBottles.open(dir);
        MarshintineBottles.use("5,6,7", 1061, out, msg); MarshintineBottles.use("5,6,7", 154, out, msg); MarshintineBottles.use("5,6,7", 154, out, msg); MarshintineBottles.tick(3f);
        MarshintineBottles.use("d1:1,2,3", MarshintineBottles.pickledOf(102), out, msg);
        MarshintineBottles.save(); MarshintineBottles.open(dir);
        MarshintineBottles.Jar j = MarshintineBottles.jar("5,6,7");
        check("jars.txt round-trips", j != null && j.food == 154 && j.count == 2 && j.brine && !j.pickled && Math.abs(j.time - 3f) < 0.01f && MarshintineBottles.jar("d1:1,2,3").pickled);
        Files.writeString(MarshintineRealmLayout.dataDir(dir).resolve("jars.txt"), "1,1,1 4 3 1 0 0\nbad\n2,2,2 459 99 1 0 NaN\n");
        MarshintineBottles.open(dir);
        check("an unpicklable food is dropped; counts and times are kept in range", MarshintineBottles.jar("1,1,1") == null && MarshintineBottles.jar("2,2,2").count == 8 && MarshintineBottles.jar("2,2,2").time == 0);
        MarshintineBottles.open(null);

        // shores
        check("generation 175 (or later)", MarshintineWorld114.GEN_VERSION >= 175 && MarshintineBottles.GEN_VERSION == 175);
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0);
        int laid = 0;
        for (int wx = 0; wx < 400 && laid == 0; wx++) {
            c.set(0, 65, 0, (byte) 57); c.set(0, 64, 0, (byte) 57); c.set(0, 63, 0, (byte) 3);
            if (MarshintineBottles.shore(c, 12345L, 0, 65, 0, wx * 7, wx * 3, (byte) 57)) laid++;
        }
        check("sea shale lays down on a sandy shore somewhere", laid > 0 && c.id(0, 65, 0) == 1059 && c.id(0, 64, 0) == 1059);
        check("but never far above or below the sea", !MarshintineBottles.shore(c, 1L, 1, 90, 1, 0, 0, (byte) 57) && !MarshintineBottles.shore(c, 1L, 1, 40, 1, 0, 0, (byte) 57));
        float lo = 1, hi = 0; for (int i = 0; i < 2000; i++) { float n = MarshintineBottles.shoreNoise(99, i * 5, i * 11); lo = Math.min(lo, n); hi = Math.max(hi, n); }
        check("shore noise is smooth and in range", lo >= 0 && hi <= 1 && hi - lo > 0.4f && Math.abs(MarshintineBottles.shoreNoise(99, 100, 100) - MarshintineBottles.shoreNoise(99, 101, 100)) < 0.25f);

        // models and pictures
        for (int id = 1062; id <= 1069; id++) {
            boolean in = true; for (float[] q : MarshintineBottles.parts(id, 0, 0, 0, 0)) { for (int k = 0; k < 6; k++) if (q[k] < 0 || q[k] > 18) in = false; if (q[0] >= q[3] || q[1] >= q[4] || q[2] >= q[5]) in = false; }
            check(MarshintineItemRegistry.get(id).displayName + " model is sound", in);
        }
        check("the press shows its mould", MarshintineBottles.parts(1062, MarshintineBottles.JARS, 0, 0, 0).size() != MarshintineBottles.parts(1062, 0, 0, 0, 0).size());
        MarshintineBottles.use("0,0,0", MarshintineBottles.pickledOf(460), out, msg);
        check("a jar with tatties in it draws them", MarshintineBottles.parts(1063, 4, 0, 0, 0).size() > MarshintineBottles.parts(1063, 0, 9, 9, 9).size());
        MarshintineBottles.broken("0,0,0");
        int[] jg = MarshintineBottles.face(MarshintineBottles.T_JAR_GLASS, 64); int clear = 0; for (int v : jg) if ((v >>> 24) == 0) clear++;
        check("jar glass is mostly clear, so you see in", clear > 3000);
        int[] sh = MarshintineBottles.face(MarshintineBottles.T_SHALE, 64); long br = 0; for (int v : sh) br += ((v >> 16) & 255) + ((v >> 8) & 255) + (v & 255);
        check("shale is dark", br / sh.length < 260);

        // wiring
        String app = src("MarshintineGameApp.java"), mb = src("MarshintineMeshBuilder.java"), wl = src("MarshintineWorldLifecycle.java"), mg = src("MarshintineMachinesGlue.java"), tg = src("MarshintineTerrainGen.java"), food = src("MarshintineFood.java");
        check("press and jars on right-click, jars tick", app.contains("flatHere == MarshintineBottles.PRESS") && app.contains("MarshintineBottles.isJar(flatHere)") && app.contains("tickJars(dt);"));
        check("salt from shale", app.contains("flatWas == MarshintineBottles.SHALE && worldRng.nextInt(3) == 0"));
        check("drawn as parts", mb.contains("emitParts(s.baseWx + lx, y, s.baseWz + lz") && mb.contains("MarshintineBottles.isModel(snap.extLocal(lx, y, lz))) return false;"));
        check("saved, spilled, generated", wl.contains("MarshintineBottles.save();") && mg.contains("MarshintineBottles.broken(") && tg.contains("s.genVersion >= MarshintineBottles.GEN_VERSION"));
        check("the food table reaches past id 1024", food.contains("static final int N = MarshintineItemRegistry.DYNAMIC_FIRST;"));

        System.out.println("V01181BottlesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01181 BOTTLES CHECKS PASSED");
        System.exit(0);
    }
}
