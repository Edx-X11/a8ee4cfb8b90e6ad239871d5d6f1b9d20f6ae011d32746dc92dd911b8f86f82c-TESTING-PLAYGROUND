package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.188 Cozy I: the Copper Kettle and teas, the Croft Stove, smoke columns, crackle, light halos, and the optional post effects. */
public class V01188CozyTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        // ids and registration
        check("ids 1205..1212", MarshintineItemRegistry.LAST_EXTRA >= 1212 && MarshintineCozy.FIRST == 1205 && MarshintineCozy.LAST == 1212 && MarshintineCozy.STOVE == 1212);
        boolean all = true; for (int id = 1205; id <= 1212; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "COPPER KETTLE".equals(MarshintineItemRegistry.get(1205).displayName) && "TEACUP".equals(MarshintineItemRegistry.get(1206).displayName)
                && "HONEY TEA".equals(MarshintineItemRegistry.get(1209).displayName) && "CROFT STOVE".equals(MarshintineItemRegistry.get(1212).displayName));
        check("kettle and stove are flattened models", MarshintineFlatBlocks.isFlat(1205) && MarshintineFlatBlocks.isFlat(1212) && MarshintineLarder.isModel(1205) && MarshintineLarder.isModel(1212));
        check("the stove carries a lamp's light", MarshintineFlatBlocks.carrier(1212) == 58 && MarshintineBlockData.lightLevel(58) >= 14);
        check("ids under the dynamic range", MarshintineCozy.LAST < MarshintineItemRegistry.DYNAMIC_FIRST);
        String rbis = Files.readString(Paths.get("data/marshintine_items.rbis"));
        check("items.rbis rows with paged icons", rbis.contains("{ id: 1205, key: \"copper_kettle\"") && rbis.contains("icon: [12, 65542]") && rbis.contains("{ id: 1212, key: \"croft_stove\", name: \"CROFT STOVE\", icon: [3, 65543]"));
        check("IDS.md updated", Files.readString(Paths.get("IDS.md")).contains("| 1212 | croft_stove |") && Files.readString(Paths.get("IDS.md")).contains("| 1205 | copper_kettle |"));
        check("tiles in range, after the Larder's", MarshintineCozy.TILE_FIRST == MarshintineLarder.TILE_LAST + 1 && MarshintineCozy.TILE_LAST < 768);

        // recipes
        int C = MarshintineShrines.COPPER_COIN;
        int[] r = craft(new int[]{12, C, 0, C, C, 0, 0, 0, 0});
        check("kettle: a stick and three copper coins", r != null && r[0] == 1205 && r[1] == 1);
        r = craft(new int[]{C, C, 0, C, 12, 0, 0, 0, 0});
        check("in any corner of the square", r != null && r[0] == 1205);
        r = craft(new int[]{C, C, 0, C, C, 0, 0, 0, 0});
        check("four coins still make a copper block", r != null && r[0] == MarshintineGlassworks2.COPPER_BLOCK);
        r = craft(new int[]{168, 0, 0, 168, 0, 0, 0, 0, 0});
        check("teacups: two clay stacked, for four", r != null && r[0] == 1206 && r[1] == 4);
        r = craft(new int[]{168, 168, 0, 0, 0, 0, 0, 0, 0});
        check("side by side is still plates", r != null && r[0] == MarshintineLarder.PLATE);
        r = craft(new int[]{168, 0, 168, 0, 168, 0, 0, 0, 0});
        check("the clay V is still a flower pot", r != null && r[0] == 1001);
        r = craft(new int[]{85, 85, 85, 85, 72, 85, 85, 85, 85});
        check("stove: cobalt round a campfire", r != null && r[0] == 1212 && r[1] == 1);

        // the kettle
        MarshintineLarder.open(null);
        String key = "k:1,2,3"; int[] got = new int[1]; String[] msg = new String[1];
        check("empty kettle wants water", MarshintineCozy.use(key, 0, true, got, msg) == 0 && msg[0].contains("LOCH WATER") && MarshintineCozy.kettle(key) == null);
        check("a herb before water does nothing", MarshintineCozy.use(key, 100, true, got, msg) == 0 && MarshintineCozy.kettle(key) == null);
        check("water goes in and the bucket comes back", MarshintineCozy.use(key, 77, true, got, msg) == 3 && got[0] == 76 && MarshintineCozy.kettle(key).water);
        check("a stone isn't a sprig", MarshintineCozy.use(key, 3, true, got, msg) == 0 && MarshintineCozy.kettle(key).herb == 0);
        check("heather goes in and names the tea", MarshintineCozy.use(key, 100, true, got, msg) == 1 && msg[0].contains("HEATHER TEA") && MarshintineCozy.kettle(key).herb == 100);
        check("it says when it needs heat", MarshintineCozy.use(key, 0, false, got, msg) == 0 && msg[0].contains("HEAT"));
        MarshintineCozy.tick(15f, k -> false);
        check("no heat, no brewing", MarshintineCozy.kettle(key).time == 0 && MarshintineCozy.kettle(key).cups == 0);
        for (int i = 0; i < 6; i++) MarshintineCozy.tick(4f, k -> true);
        check("over heat it brews four cups and whistles", MarshintineCozy.kettle(key).cups == 4 && MarshintineCozy.kettle(key).tea == MarshintineCozy.HEATHER_TEA
                && MarshintineCozy.takeWhistles().contains(key) && MarshintineLarder.takeChanged().contains(key));
        check("the whistle is taken once", MarshintineCozy.takeWhistles().isEmpty());
        check("it pours only into a teacup", MarshintineCozy.use(key, 0, true, got, msg) == 0 && msg[0].contains("TEACUP"));
        check("a cup takes one", MarshintineCozy.use(key, 1206, true, got, msg) == 3 && got[0] == MarshintineCozy.HEATHER_TEA && MarshintineCozy.kettle(key).cups == 3);
        for (int i = 0; i < 3; i++) MarshintineCozy.use(key, 1206, true, got, msg);
        check("empty after four, and forgotten", MarshintineCozy.kettle(key) == null && msg[0].contains("LAST"));
        MarshintineCozy.use(key, 77, true, got, msg);
        check("honey goes in and the bottle comes back", MarshintineCozy.use(key, MarshintineBees.HONEY_BOTTLE, true, got, msg) == 3 && got[0] == MarshintineBees.GLASS_BOTTLE);
        check("state bits change with what's in it", MarshintineLarder.stateBits(key) != 0);
        Path dir = Files.createTempDirectory("cozy");
        MarshintineLarder.open(dir);
        MarshintineCozy.use(key, 77, true, got, msg); MarshintineCozy.use(key, 24, true, got, msg); MarshintineCozy.tick(3f, k -> true);
        MarshintineLarder.save(); MarshintineLarder.open(dir);
        MarshintineCozy.Kettle k = MarshintineCozy.kettle(key);
        check("kettles survive a save", k != null && k.water && k.herb == 24 && Math.abs(k.time - 3f) < 0.01f);
        String text = Files.readString(MarshintineRealmLayout.dataDir(dir).resolve("larder.txt"));
        check("as K lines in larder.txt", text.contains("K " + key + " 1 24 0 3.0 0"));
        check("a broken kettle gives back an unbrewed sprig", MarshintineCozy.broken(key).size() == 1 && MarshintineCozy.kettle(key) == null);
        Files.write(MarshintineRealmLayout.dataDir(dir).resolve("larder.txt"), List.of("K a 1 0 1207 2 99", "K b 0 100 0 0 0", "K c x", "K", "K d 1 3 0 0 0", "P z 0"));
        MarshintineLarder.open(dir);
        check("bad kettle lines are skipped, cups capped", MarshintineCozy.kettle("a") != null && MarshintineCozy.kettle("a").cups == 4 && MarshintineCozy.kettle("b") == null && MarshintineCozy.kettle("c") == null
                && MarshintineCozy.kettle("d") != null && MarshintineCozy.kettle("d").herb == 0);
        MarshintineLarder.open(null);
        check("open(null) forgets kettles", MarshintineCozy.keys().isEmpty());

        // teas
        check("every herb makes a different tea", new HashSet<>(List.of(MarshintineCozy.teaFor(100), MarshintineCozy.teaFor(102), MarshintineCozy.teaFor(MarshintineBees.HONEY_BOTTLE), MarshintineCozy.teaFor(24), MarshintineCozy.teaFor(MarshintineLarder.GLOWBELL))).size() == 5
                && MarshintineCozy.teaFor(3) == 0 && MarshintineCozy.herbFor(MarshintineCozy.APPLE_TEA) == 24);
        check("teas are food and fill a little", MarshintineFood.isFood(1207) && MarshintineFood.hunger(1207) == 1 && MarshintineFood.hunger(MarshintineCozy.APPLE_TEA) == 2 && MarshintineFood.saturation(1209) > 0);
        MarshintineCozy.warmLeft = 0;
        check("tea warms you, honey tea mends", MarshintineCozy.drink(1207) == 0f && MarshintineCozy.warmLeft == MarshintineCozy.WARM_SECONDS && MarshintineCozy.drink(MarshintineCozy.HONEY_TEA) > 0 && MarshintineCozy.drink(3) == 0f);
        MarshintineCozy.tick(4f, q -> false);
        check("the warmth wears off", Math.abs(MarshintineCozy.warmLeft - (MarshintineCozy.WARM_SECONDS - 4f)) < 0.01f);
        MarshintineCozy.warmLeft = 0;
        check("each tea has its own colour", new HashSet<>(List.of(MarshintineCozy.teaColour(1207), MarshintineCozy.teaColour(1208), MarshintineCozy.teaColour(1209), MarshintineCozy.teaColour(1210), MarshintineCozy.teaColour(1211))).size() == 5);

        // models and pictures
        List<float[]> kp = MarshintineCozy.kettleParts("none", 0), sp = MarshintineCozy.stoveParts(0);
        boolean in = true; for (float[] q : kp) if (q[1] < 0 || q[4] > 16 || q[0] < -1 || q[3] > 17) in = false; for (float[] q : sp) if (q[0] < 0 || q[3] > 16 || q[1] < 0 || q[4] > 16 || q[2] < 0 || q[5] > 16) in = false;
        check("models stay in their block", in && kp.size() > 15 && sp.size() > 20);
        boolean fireDoor = false; for (float[] q : sp) if ((int) q[6] == MarshintineLarder.T_FIRE) fireDoor = true;
        check("the stove shows its fire", fireDoor);
        List<float[]> turned = MarshintineCozy.stoveParts(1);
        check("models turn with their facing", Math.abs(turned.get(4)[0] - (16 - sp.get(4)[5])) < 1e-4 && Math.abs(turned.get(4)[2] - sp.get(4)[0]) < 1e-4);
        double[] tip0 = MarshintineCozy.spoutTip(0), tip2 = MarshintineCozy.spoutTip(2);
        check("steam leaves the spout, which turns too", tip0[4] < 0 && tip2[4] > 0 && Math.abs(tip0[0] - tip2[0]) < 1e-9 && tip0[2] < 0.1 && tip2[2] > 0.9);
        MarshintineCozy.use("m", 77, true, got, msg); MarshintineCozy.use("m", 100, true, got, msg); for (int i = 0; i < 6; i++) MarshintineCozy.tick(4f, q -> true);
        check("a ready kettle shows a bead of tea", MarshintineCozy.kettleParts("m", 0).size() == kp.size() + 1);
        MarshintineLarder.open(null);
        boolean drawn = true;
        for (int id = 1205; id <= 1212; id++) { int[] ic = MarshintineCozy.iconAt(id, 64); int n = 0; for (int c : ic) if ((c >>> 24) != 0) n++; if (n < 300) drawn = false; }
        check("every icon is drawn", drawn);
        check("tea icons differ from the empty cup", !Arrays.equals(MarshintineCozy.iconAt(1207, 32), MarshintineCozy.iconAt(1206, 32)));
        for (int t = MarshintineCozy.TILE_FIRST; t <= MarshintineCozy.TILE_LAST; t++) { int[] f = MarshintineCozy.face(t, 16); boolean op = true; for (int c : f) if ((c >>> 24) != 0xFF) op = false; if (!op) drawn = false; }
        check("tile faces are solid", drawn);

        // smoke, crackle, halos
        check("crackle fades with distance", MarshintineCozy.crackleVolume(0) > MarshintineCozy.crackleVolume(5) && MarshintineCozy.crackleVolume(5) > 0 && MarshintineCozy.crackleVolume(10) == 0 && MarshintineCozy.crackleVolume(30) == 0);
        check("halo falloff: bright middle, soft edge", MarshintineCozy.haloFalloff(0) == 1f && MarshintineCozy.haloFalloff(0.5f) > 0 && MarshintineCozy.haloFalloff(0.5f) < 0.5f && MarshintineCozy.haloFalloff(1f) == 0f);
        MarshintineCozy.HALOS.clear(); for (int i = 0; i < 200; i++) MarshintineCozy.halo(0, 0, 0, 1, 0xFFFFFF, 1);
        check("halos are capped", MarshintineCozy.HALOS.size() == 96);
        MarshintineCozy.HALOS.clear();
        MarshintineParticles P = new MarshintineParticles(512);
        for (int i = 0; i < 400; i++) MarshintineCozy.smoke(P, 0, 64, 0, false, 0.05f, 0.3, 0);
        check("fires breathe smoke", P.live() > 5);

        // options and post effects
        check("halos on, depth of field and colour grade off by default", GameOptions.lightHalos && GameOptions.depthOfField == 0 && GameOptions.colourGrade == 0);
        String opts = src("GameOptions.java"), set = src("MarshintineSettingsScreen.java"), fx = src("MarshintinePostFx.java");
        check("options saved", opts.contains("\"fx.halos\"") && opts.contains("\"fx.dof\"") && opts.contains("\"fx.grade\""));
        check("options buttons", set.contains("\"LIGHT HALOS: \"") && set.contains("\"DEPTH OF FIELD: \"") && set.contains("\"COLOUR GRADE: \""));
        check("post effects only run when wanted", fx.contains("GameOptions.depthOfField > 0 || GameOptions.colourGrade > 0") && fx.contains("depthTex"));
        check("depth of field: sharp in focus, soft away", MarshintinePostFx.circleOfConfusion(10, 10) == 0f && MarshintinePostFx.circleOfConfusion(80, 10) > 0.5f && MarshintinePostFx.circleOfConfusion(0.5f, 10) > 0f);
        float[] g0 = MarshintinePostFx.grade(0.5f, 0.5f, 0.5f, 0), g1 = MarshintinePostFx.grade(0.5f, 0.5f, 0.5f, 1);
        check("grade off changes nothing, warm grade warms grey", g0[0] == 0.5f && g1[0] > g1[2]);
        float[] w1 = MarshintinePostFx.grade(1f, 1f, 1f, 2);
        check("grades stay in range", w1[0] <= 1f && w1[2] >= 0f);

        // glue
        String app = src("MarshintineGameApp.java"), snd = src("SoundEngine.java"), lar = src("MarshintineLarder.java");
        check("kettle used by right-click", app.contains("MarshintineCozy.use(key, held, heated, got, msg)"));
        check("a stove heats pots and kettles", app.contains("MarshintineLarder.heatsBelow(chunkWorld, at[0], at[1], at[2])") && lar.contains("w.getFlatIfLoaded(x, y - 1, z) == MarshintineCozy.STOVE"));
        check("a stove counts as a fire", app.contains("chunkWorld.getFlatIfLoaded(x, y, z) == MarshintineCozy.STOVE") && app.contains("nearFires.add(new int[]{x, y, z, 1})"));
        check("tea keeps the cold off", app.contains("|| MarshintineCozy.warmLeft > 0"));
        check("tea drunk any time, cup back", app.contains("MarshintineCozy.isTea(id) && menu.invCounts[selectedSlot] > 0") && app.contains("menu.giveOrDrop(MarshintineCozy.CUP, 1)"));
        check("halos drawn before the post effects", app.indexOf("MarshintineCozy.renderHalos(") > 0 && app.indexOf("MarshintineCozy.renderHalos(") < app.indexOf("postFx.end(); long stEnt"));
        check("sounds exist", snd.contains("public static void playFireCrackle(double volume)") && snd.contains("public static void playKettleWhistle()") && app.contains("SoundEngine.playKettleWhistle()"));
        check("embers stay out of the stove", app.contains("for (int[] f : nearFires) if (f.length < 4) P.campfire("));

        System.out.println("V01188CozyTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01188 COZY CHECKS PASSED");
        System.exit(0);
    }
}
