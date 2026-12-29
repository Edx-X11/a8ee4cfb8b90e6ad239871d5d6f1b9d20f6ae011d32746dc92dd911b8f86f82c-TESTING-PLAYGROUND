package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.189 Cozy II: glimmers, flutterbies, lamp moths, the dawn chorus and blossom petals. */
public class V01189CrittersTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    /** A meadow: grass at y 64 with roses every third block, water at x > 20, a wall at x = -10. */
    static final MarshintineCritters.Env MEADOW = new MarshintineCritters.Env() {
        public int block(int x, int y, int z) {
            if (x == -10 && y >= 64 && y < 70) return 3;
            if (y == 64) return x > 20 ? 6 : 1;
            if (y == 65 && x <= 20 && Math.floorMod(x + z, 3) == 0) return 9;
            return y < 64 ? 2 : 0;
        }
        public boolean solid(int x, int y, int z) { int b = block(x, y, z); return b != 0 && b != 9 && b != 6; }
    };
    static void run(float seconds, float daylight, boolean rain, MarshintineStratosphere.Season s, boolean over, boolean on, List<double[]> lights) {
        for (float t = 0; t < seconds; t += 0.05f) MarshintineCritters.tick(0.05f, MEADOW, 0, 66, 0, daylight, rain, s, over, on, lights);
    }

    public static void main(String[] args) throws Exception {
        var SUM = MarshintineStratosphere.Season.SUMMER; var WIN = MarshintineStratosphere.Season.WINTER;
        check("no glimmers by day, in rain or winter", MarshintineCritters.glimmersWanted(0.8f, false, SUM) == 0 && MarshintineCritters.glimmersWanted(-0.9f, true, SUM) == 0 && MarshintineCritters.glimmersWanted(-0.9f, false, WIN) == 0);
        check("most on summer nights", MarshintineCritters.glimmersWanted(-0.9f, false, SUM) == MarshintineCritters.MAX_GLIMMERS && MarshintineCritters.glimmersWanted(-0.9f, false, MarshintineStratosphere.Season.SPRING) < MarshintineCritters.MAX_GLIMMERS);
        check("dusk brings them out bit by bit", MarshintineCritters.glimmersWanted(-0.05f, false, SUM) > 0 && MarshintineCritters.glimmersWanted(-0.05f, false, SUM) < MarshintineCritters.glimmersWanted(-0.5f, false, SUM));
        check("flutterbies on dry days", MarshintineCritters.flutterbiesWanted(0.9f, false, SUM) > 0 && MarshintineCritters.flutterbiesWanted(-0.5f, false, SUM) == 0 && MarshintineCritters.flutterbiesWanted(0.9f, true, SUM) == 0 && MarshintineCritters.flutterbiesWanted(0.9f, false, WIN) == 0);
        check("moths only at night", MarshintineCritters.mothsWanted(-0.5f, false) > 0 && MarshintineCritters.mothsWanted(0.5f, false) == 0);

        MarshintineCritters.clear();
        run(20, -0.9f, false, SUM, true, true, List.of());
        int g = MarshintineCritters.count(MarshintineCritters.Kind.GLIMMER);
        check("a summer night fills the meadow with glimmers", g > 20 && g <= MarshintineCritters.MAX_GLIMMERS);
        boolean near = true, low = true;
        for (MarshintineCritters.Critter c : MarshintineCritters.LIVE) { if (Math.hypot(c.x, c.z) > MarshintineCritters.RANGE + 4) near = false; if (c.y < 64.5 || c.y > 69) low = false; }
        check("they stay round you, a little over the grass", near && low);
        check("none walk through the wall", MarshintineCritters.LIVE.stream().noneMatch(c -> MEADOW.solid((int) Math.floor(c.x), (int) Math.floor(c.y), (int) Math.floor(c.z))));
        float mn = 1, mx = 0; MarshintineCritters.Critter one = MarshintineCritters.LIVE.get(0);
        for (int i = 0; i < 200; i++) { one.phase += 0.05f; mn = Math.min(mn, one.glow()); mx = Math.max(mx, one.glow()); }
        check("each glimmer blinks", mx > 0.8f && mn < 0.1f && mn > 0f);
        run(20, 0.9f, false, SUM, true, true, List.of());
        check("dawn sends them home", MarshintineCritters.count(MarshintineCritters.Kind.GLIMMER) == 0);
        check("and the flutterbies come out", MarshintineCritters.count(MarshintineCritters.Kind.FLUTTERBY) > 4);
        boolean rested = false;
        for (int i = 0; i < 1200 && !rested; i++) { run(0.05f, 0.9f, false, SUM, true, true, List.of()); for (MarshintineCritters.Critter c : MarshintineCritters.LIVE) if (c.rest > 0) rested = true; }
        check("a flutterby settles on a flower now and then", rested);
        check("flutterbies come in different colours", MarshintineCritters.WINGS.length == 5 && new HashSet<>(Arrays.stream(MarshintineCritters.WINGS).map(w -> w[0]).toList()).size() == 5);
        run(20, 0.9f, false, SUM, true, false, List.of());
        check("switched off, they fade away", MarshintineCritters.LIVE.isEmpty());
        run(20, 0.9f, false, SUM, false, true, List.of());
        check("only in the Highlands", MarshintineCritters.LIVE.isEmpty());
        double[] torch = {3.5, 66.8, 3.5};
        run(20, -0.8f, true, SUM, true, true, List.of(torch));
        int moths = MarshintineCritters.count(MarshintineCritters.Kind.MOTH);
        check("no moths out in the rain", moths == 0);
        boolean circle;
        run(20, -0.8f, false, SUM, true, true, List.of(torch));
        moths = MarshintineCritters.count(MarshintineCritters.Kind.MOTH);
        circle = true; for (MarshintineCritters.Critter c : MarshintineCritters.LIVE) if (c.kind == MarshintineCritters.Kind.MOTH && Math.hypot(c.x - torch[0], c.z - torch[2]) > 1.2) circle = false;
        check("lamp moths circle the light", moths > 3 && circle);
        run(30, -0.8f, false, SUM, true, true, List.of());
        check("when the light goes they go", MarshintineCritters.count(MarshintineCritters.Kind.MOTH) == 0);
        MarshintineCritters.clear();
        for (int i = 0; i < 200; i++) MarshintineCritters.tick(0.05f, MEADOW, 0, 66, 0, -0.9f, false, SUM, true, true, List.of());
        for (int i = 0; i < 60; i++) MarshintineCritters.tick(0.5f, MEADOW, 400, 66, 0, -0.9f, false, SUM, true, true, List.of());
        check("walk away and the old ones fade out", MarshintineCritters.LIVE.stream().allMatch(c -> Math.abs(c.x - 400) < MarshintineCritters.RANGE + 6));
        MarshintineCritters.clear();

        // the dawn chorus
        Set<String> moor = Set.of("moor");
        MarshintineAmbience.dawn = 0f;
        double d0 = 0; Random r = new Random(1); for (int i = 0; i < 50; i++) d0 += MarshintineAmbience.nextCallDelay(r);
        MarshintineAmbience.dawn = 1f;
        double d1 = 0; r = new Random(1); for (int i = 0; i < 50; i++) d1 += MarshintineAmbience.nextCallDelay(r);
        check("birds call far more often at dawn", d1 < d0 / 3);
        check("songbirds at dawn on the moor", MarshintineAmbience.callFor(moor, new Random(3)) == MarshintineAmbience.Call.SONGBIRD);
        check("but not in rain", MarshintineAmbience.callFor(Set.of("moor", "rain"), new Random(3)) == null);
        MarshintineAmbience.dawn = 0f;

        // petals, options, glue
        check("blossom sheds more petals", MarshintineCritters.PETAL_BOOST >= 2f);
        check("little lives on by default", GameOptions.littleLives);
        String opts = src("GameOptions.java"), set = src("MarshintineSettingsScreen.java"), app = src("MarshintineGameApp.java");
        check("option saved and shown", opts.contains("\"fx.critters\"") && set.contains("\"LITTLE LIVES: \""));
        check("ticked from the game with the world's light", app.contains("MarshintineCritters.tick(dt, new MarshintineCritters.Env()") && app.contains("GameOptions.littleLives, flames)"));
        check("drawn before the post effects", app.indexOf("MarshintineCritters.render(") > 0 && app.indexOf("MarshintineCritters.render(") < app.indexOf("postFx.end(); long stEnt"));
        check("dawn set from the sun", app.contains("MarshintineAmbience.dawn = "));
        check("petal boost used", app.contains("leafRate * MarshintineCritters.PETAL_BOOST"));
        check("drawing reads no world", !src("MarshintineCritters.java").substring(src("MarshintineCritters.java").indexOf("// ---- drawing")).contains("env."));

        System.out.println("V01189CrittersTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01189 CRITTERS CHECKS PASSED");
        System.exit(0);
    }
}
