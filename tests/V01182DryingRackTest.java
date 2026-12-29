package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.182 The Drying Rack: jerky, dried fish, leather from hides, Monster Jerky; and their pickled kinds. */
public class V01182DryingRackTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        check("ids 1136..1153", MarshintineItemRegistry.LAST_EXTRA >= 1153 && MarshintineDrying.FIRST == 1136 && MarshintineDrying.LAST == 1145 && MarshintineBottles.LAST_B == 1153);
        boolean all = true; for (int id = 1136; id <= 1153; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "DRYING RACK".equals(MarshintineItemRegistry.get(1136).displayName) && "MONSTER JERKY".equals(MarshintineItemRegistry.get(1145).displayName)
                && "STOCKFISH".equals(MarshintineItemRegistry.get(1144).displayName) && "PICKLED MONSTER JERKY".equals(MarshintineItemRegistry.get(1153).displayName));
        check("the rack is a timber model", MarshintineDrying.isModel(1136) && "AXE".equals(MarshintineItemRegistry.get(1136).miningRequirement));
        check("the rack's recipe", Arrays.equals(craft(new int[]{10, 12, 10, 140, 140, 140, 10, 0, 10}), new int[]{1136, 1}));

        // what dries to what
        check("meat to jerky", MarshintineDrying.driesTo(183) == 1139 && MarshintineDrying.driesTo(182) == 1140 && MarshintineDrying.driesTo(219) == 1141 && MarshintineDrying.driesTo(190) == 1142);
        check("salmon to dried salmon, other fish to stockfish", MarshintineDrying.driesTo(600) == 1143 && MarshintineDrying.driesTo(606) == 1144 && MarshintineDrying.driesTo(46) == 1144 && MarshintineDrying.driesTo(620) == 1144);
        check("a hide to leather, monster flesh to monster jerky", MarshintineDrying.driesTo(1137) == 184 && MarshintineDrying.driesTo(1138) == 1145);
        check("cooked food and stone don't hang", MarshintineDrying.driesTo(189) == 0 && MarshintineDrying.driesTo(601) == 0 && MarshintineDrying.driesTo(4) == 0);

        // food
        check("jerky is food that keeps you full", MarshintineFood.isFood(1139) && MarshintineFood.SAT[1139] >= 1.0f && MarshintineFood.HUNGER[1141] == 6);
        check("monster flesh fills little", MarshintineFood.isFood(1138) && MarshintineFood.SAT[1138] < 0.2f);
        Random rng = new Random(7); int sickFlesh = 0, sickJerky = 0, sickBeef = 0;
        for (int i = 0; i < 1000; i++) { if (MarshintineDrying.poisonOnEat(1138, rng) > 0) sickFlesh++; if (MarshintineDrying.poisonOnEat(1145, rng) > 0) sickJerky++; if (MarshintineDrying.poisonOnEat(1139, rng) > 0) sickBeef++; }
        check("monster flesh poisons most of the time, its jerky seldom, beef jerky never", sickFlesh > 700 && sickJerky > 80 && sickJerky < 230 && sickBeef == 0);
        check("the dried foods pickle too (a second run past the first pickles)", MarshintineBottles.pickledOf(1139) == 1147 && MarshintineBottles.rawOf(1153) == 1145 && MarshintineBottles.isPickled(1146) && !MarshintineBottles.isPickled(1136)
                && MarshintineFood.isFood(1150) && MarshintineFood.HUNGER[1147] >= MarshintineFood.HUNGER[1139]);
        check("bottles don't claim the rack's ids", !MarshintineBottles.owns(1136) && !MarshintineBottles.owns(1145) && MarshintineBottles.owns(1146) && MarshintineBottles.owns(1135));

        // the rack
        MarshintineDrying.open(null);
        int[] out = new int[1]; String[] msg = new String[1];
        for (int id : new int[]{183, 1137, 606, 1138}) check("hang " + id, MarshintineDrying.use("0,64,0", id, out, msg) == 1);
        check("four pegs, no more", MarshintineDrying.use("0,64,0", 182, out, msg) == 0 && "THE RACK IS FULL".equals(msg[0]));
        check("bread won't hang", MarshintineDrying.use("1,64,1", 47, out, msg) == 0 && MarshintineDrying.rack("1,64,1") == null);
        int before = MarshintineDrying.stateBits("0,64,0");
        for (int i = 0; i < 200; i++) MarshintineDrying.tick(1f, true);
        check("nothing dries in the rain", MarshintineDrying.rack("0,64,0").item[0] == 183 && MarshintineDrying.rack("0,64,0").time[0] == 0);
        MarshintineDrying.tick(30f, false);
        check("a long pause doesn't count", MarshintineDrying.rack("0,64,0").time[0] == 0);
        for (int i = 0; i < 160; i++) MarshintineDrying.tick(1f, false);
        MarshintineDrying.Rack r = MarshintineDrying.rack("0,64,0");
        check("in dry air everything turns", r.item[0] == 1139 && r.item[1] == 184 && r.item[2] == 1144 && r.item[3] == 1145);
        check("and the rack redraws", MarshintineDrying.takeChanged().contains("0,64,0") && MarshintineDrying.stateBits("0,64,0") != before && (MarshintineDrying.stateBits("0,64,0") & 3) == 0);
        check("an empty hand takes the first piece down", MarshintineDrying.use("0,64,0", 0, out, msg) == 2 && out[0] == 1139 && r.item[0] == 0);
        check("jerky can hang again for show, already dry", MarshintineDrying.use("0,64,0", 1139, out, msg) == 1 && MarshintineDrying.rack("0,64,0").time[0] == MarshintineDrying.DRY_SECONDS);
        check("breaking a rack drops all four", MarshintineDrying.broken("0,64,0").size() == 4 && MarshintineDrying.rack("0,64,0") == null);
        Path dir = Files.createTempDirectory("drying");
        MarshintineDrying.open(dir);
        MarshintineDrying.use("5,6,7", 219, out, msg); MarshintineDrying.tick(2.5f, false); MarshintineDrying.use("d1:1,2,3", 600, out, msg);
        MarshintineDrying.save(); MarshintineDrying.open(dir);
        check("drying.txt round-trips", MarshintineDrying.rack("5,6,7").item[0] == 219 && Math.abs(MarshintineDrying.rack("5,6,7").time[0] - 2.5f) < 0.01f && MarshintineDrying.rack("d1:1,2,3").item[0] == 600);
        Files.writeString(MarshintineRealmLayout.dataDir(dir).resolve("drying.txt"), "1,1,1 4 0 0 0 0 0 0 0\nshort 1\n2,2,2 183 NaN 0 0 0 0 0 0\n");
        MarshintineDrying.open(dir);
        check("damaged lines and stone are skipped; times kept in range", MarshintineDrying.rack("1,1,1") == null && MarshintineDrying.rack("2,2,2").item[0] == 183 && MarshintineDrying.rack("2,2,2").time[0] == 0);
        MarshintineDrying.open(null);

        // loot
        String loot = Files.readString(Paths.get("data/RBI_loot_tables/mobs.rbis"));
        check("coos and deer give raw hide", loot.contains("marshintine:mobs/coo\", rolls: 0, entries: [\n    { item: \"marshintine:raw_hide\"") && loot.contains("marshintine:mobs/red_deer\", rolls: 0, entries: [\n    { item: \"marshintine:raw_hide\""));
        int flesh = 0; for (String mob : new String[]{"drovi", "dreek", "draggs", "crag_spider", "lost_miner", "pale_miner", "gaunt_miner"}) if (loot.contains("marshintine:mobs/" + mob + "\", rolls: 0, entries: [\n    { item: \"marshintine:monster_flesh\"")) flesh++;
        check("the flesh-and-blood monsters give monster flesh", flesh == 7);
        check("the loot engine knows the new keys", MarshintineItemRegistry.byKey("raw_hide") != null && MarshintineItemRegistry.byKey("monster_flesh") != null);

        // the model and pictures
        boolean sound = true; for (float[] q : MarshintineDrying.parts(0, 0, 0)) { for (int k = 0; k < 6; k++) if (q[k] < 0 || q[k] > 16) sound = false; if (q[0] >= q[3] || q[1] >= q[4] || q[2] >= q[5]) sound = false; }
        check("the rack's model stays in its block", sound);
        MarshintineDrying.use("0,0,0", 1137, out, msg);
        check("a hanging hide is drawn", MarshintineDrying.parts(0, 0, 0).size() > MarshintineDrying.parts(9, 9, 9).size());
        MarshintineDrying.broken("0,0,0");
        Set<Long> pics = new HashSet<>(); boolean icons = true;
        for (int id = 1136; id <= 1153; id++) { int[] ic = MarshintineAtlasExt.pagedArt(id, 32); long h = 17; int solid = 0; for (int v : ic) { h = h * 31 + v; if ((v >>> 24) != 0) solid++; } if (solid < 40 || !pics.add(h)) icons = false; }
        check("every new item has a picture of its own", icons);

        // wiring
        String app = src("MarshintineGameApp.java"), mb = src("MarshintineMeshBuilder.java"), wl = src("MarshintineWorldLifecycle.java"), mg = src("MarshintineMachinesGlue.java");
        check("hang, take down, dry, poison", app.contains("flatHere == MarshintineDrying.RACK") && (app.contains("MarshintineDrying.tick(dt, weather.current == WeatherSystem.Weather.RAIN)") || app.contains("MarshintineDrying.tick(dt, this::rainOnRack)")) && app.contains("MarshintineDrying.poisonOnEat(id, worldRng)"));
        check("drawn, saved, spilled", mb.contains("s.extLocal(lx, y, lz) == MarshintineDrying.RACK") && wl.contains("MarshintineDrying.save();") && mg.contains("MarshintineDrying.broken("));

        System.out.println("V01182DryingRackTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01182 DRYING RACK CHECKS PASSED");
        System.exit(0);
    }
}
