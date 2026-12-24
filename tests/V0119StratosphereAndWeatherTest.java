package xyz.etworks.marshintine;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.19: thin air, cirrus, Sky Citadels, glider, wind skiff, thunderstorms, lightning rods, seasons. */
public class V0119StratosphereAndWeatherTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 20261220L;

    public static void main(String[] a) throws Exception {
        air(); citadels(); generation(); glider(); skiff(); seasons(); storms(); rods(); keys(); items(); wiring(); audit(); guardians(); skiffBoat(); drawing();
        System.out.println(fails == 0 ? "ALL V0119 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        if (fails > 0) System.exit(1);
    }

    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    static void air() {
        check(MarshintineStratosphere.jumpVy(8.4, 899) == 8.4 && Math.abs(MarshintineStratosphere.jumpVy(8.4, 900) - 10.5) < 1e-9, "jumps are 1.25x stronger from Y 900 up");
        double sum = 0; int n = 0, clear = 0, thick = 0;
        for (int x = 0; x < 4000; x += 13) for (int z = 0; z < 4000; z += 17) {
            double c = MarshintineStratosphere.cirrus(SEED, x, z, 0); sum += c; n++;
            if (c == 0) clear++; if (c > 0.8) thick++;
        }
        check(clear > n / 5 && thick > 0 && sum / n < 0.6, "the cirrus layer is patchy: clear gaps and thick streaks (" + clear + " clear, " + thick + " thick of " + n + ")");
        check(MarshintineStratosphere.cirrus(SEED, 100, 100, 0) != MarshintineStratosphere.cirrus(SEED, 100, 100, 60) || MarshintineStratosphere.cirrus(SEED, 300, 100, 0) != MarshintineStratosphere.cirrus(SEED, 300, 100, 60),
                "cirrus drifts with the wind");
        check(MarshintineStratosphere.CIRRUS_Y == 1100, "cirrus at Y 1100");
    }

    static void citadels() {
        Set<String> seen = new HashSet<>(); boolean inCell = true, heights = true, same = true;
        for (int gx = -6; gx <= 6; gx++) for (int gz = -6; gz <= 6; gz++) {
            int cx = gx * 36 + 5, cz = gz * 36 + 30;
            MarshintineStratosphere.Citadel c = MarshintineStratosphere.citadelIn(SEED, cx, cz);
            same &= c.equals(MarshintineStratosphere.citadelIn(SEED, gx * 36, gz * 36 + 35));
            inCell &= Math.floorDiv(Math.floorDiv(c.x(), 16), 36) == gx && Math.floorDiv(Math.floorDiv(c.z(), 16), 36) == gz;
            heights &= c.y() >= MarshintineStratosphere.CITADEL_MIN_Y && c.y() + c.floors() * 7 + 4 < MarshintineStratosphere.CITADEL_MAX_Y && c.y() - c.radius() >= MarshintineStratosphere.CITADEL_MIN_Y - 10;
            seen.add(c.x() + "," + c.z());
        }
        check(same && seen.size() == 169, "one citadel per 36x36-chunk cell, the same from any chunk of the cell");
        check(inCell, "each citadel stands inside its own cell");
        check(heights, "citadels float between Y 1200 and 1950");
        MarshintineStratosphere.Citadel c = MarshintineStratosphere.citadelIn(SEED, 0, 0);
        int[] count = new int[4]; boolean inside = true; int far = 0;
        Map<Long, int[]> blocks = new HashMap<>();
        for (int cx = Math.floorDiv(c.x(), 16) - 3; cx <= Math.floorDiv(c.x(), 16) + 3; cx++) for (int cz = Math.floorDiv(c.z(), 16) - 3; cz <= Math.floorDiv(c.z(), 16) + 3; cz++) {
            final int fcx = cx, fcz = cz; final boolean[] ok = {true};
            MarshintineStratosphere.buildCitadel(SEED, cx, cz, (x, y, z, id, m) -> {
                if (Math.floorDiv(x, 16) != fcx || Math.floorDiv(z, 16) != fcz) ok[0] = false;
                blocks.put(MarshintineMarshdust.pack(x, y, z), new int[]{id, m});
            });
            inside &= ok[0];
        }
        far = MarshintineStratosphere.buildCitadel(SEED, Math.floorDiv(c.x(), 16) + 10, Math.floorDiv(c.z(), 16), (x, y, z, id, m) -> { });
        for (int[] v : blocks.values()) {
            if (v[0] == 25 && v[1] == MarshintineStratosphere.S_CITADEL_BRICK) count[0]++;
            if (v[0] == 25 && v[1] == MarshintineStratosphere.S_LIGHTNING_ROD) count[1]++;
            if (v[0] == 82) count[2]++;
            if (v[0] == 70) count[3]++;
        }
        check(inside && far == 0, "a chunk only gets its own part of a citadel, and far chunks none");
        check(count[0] > 1500 && count[1] == 3 && count[2] == c.floors() && count[3] > 10,
                "a citadel: brick platform, walls, towers and keep (" + count[0] + " bricks), a lantern per floor, a ladder shaft and a lightning rod");
        int[] door = blocks.get(MarshintineMarshdust.pack(c.x(), c.y() + 1, c.z() - 6));
        check(door == null || door[0] == 0, "the keep has a doorway");
    }

    static void generation() {
        MarshintineWorldgenSettings before = MarshintineTerrainGen.active;
        try {
            check(MarshintineWorld114.GEN_VERSION >= 119 && new MarshintineWorldgenSettings().genVersion == MarshintineWorld114.GEN_VERSION, "new realms are made with generation version 119 or later");
            MarshintineStratosphere.Citadel c = MarshintineStratosphere.citadelIn(SEED, 0, 0);
            int[] bricks = new int[2];
            for (int v = 0; v < 2; v++) {
                InfiniteChunkWorld w = new InfiniteChunkWorld();
                w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED));
                w.settings().genVersion = v == 0 ? 119 : 118; MarshintineTerrainGen.active = w.settings();
                InfiniteChunkWorld.Chunk ch = w.getOrCreateChunk(Math.floorDiv(c.x(), 16), Math.floorDiv(c.z(), 16));
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = c.y() - 30; y < c.y() + 50; y++)
                    if ((ch.get(x, y, z) & 0xFF) == 25 && ch.meta(x, y, z) == MarshintineStratosphere.S_CITADEL_BRICK) bricks[v]++;
            }
            check(bricks[0] > 100, "a v0.1.19 realm generates the citadel high in the sky (" + bricks[0] + " bricks in its middle chunk)");
            check(bricks[1] == 0, "an older realm gets no citadels (its terrain never changes)");
        } finally { MarshintineTerrainGen.active = before; }
    }

    static void glider() {
        double[] v = {0, -20, 0};
        boolean g = MarshintineStratosphere.glide(v, 0, 0, 0.05, false);
        for (int i = 0; i < 40; i++) MarshintineStratosphere.glide(v, 0, 0, 0.05, false);
        check(g && Math.abs(v[1] - MarshintineStratosphere.GLIDE_FALL) < 0.05, "a glider caps the fall at 2.4 blocks/s");
        check(v[2] < -7 && Math.abs(v[0]) < 1e-6, "and carries you forward the way you look (yaw 0 is -Z)");
        double[] e = {0, -2, 0}; MarshintineStratosphere.glide(e, 90, 0, 0.05, false);
        check(e[0] > 7, "yaw 90 glides towards +X");
        double[] u = {0, -2.4, 0}; for (int i = 0; i < 20; i++) MarshintineStratosphere.glide(u, 0, 9.0, 0.05, false);
        check(u[1] > 0, "an updraft lifts the glider");
        check(!MarshintineStratosphere.glide(new double[]{0, -3, 0}, 0, 0, 0.05, true) && !MarshintineStratosphere.glide(new double[]{0, 5, 0}, 0, 0, 0.05, false), "no gliding on the ground or while rising");
    }

    static void skiff() {
        double[] wind = {0, 1};   // blowing towards +X
        double[] run = MarshintineStratosphere.skiffVelocity(90, wind), beat = MarshintineStratosphere.skiffVelocity(270, wind);
        check(run[0] > 0 && beat[0] < 0 && Math.hypot(run[0], run[1]) > 2 * Math.hypot(beat[0], beat[1]), "the wind skiff runs fastest before the wind (" + Math.round(Math.hypot(run[0], run[1])) + " vs " + Math.round(Math.hypot(beat[0], beat[1])) + ")");
        double[] calm = MarshintineStratosphere.skiffVelocity(90, new double[]{0, 0});
        check(Math.hypot(calm[0], calm[1]) > 0 && Math.hypot(calm[0], calm[1]) < Math.hypot(run[0], run[1]), "and still drifts in a calm");
        double[] w1 = MarshintineStratosphere.wind(SEED, 100, 64, false), w2 = MarshintineStratosphere.wind(SEED, 100, 64, true);
        check(w2[1] > w1[1] && MarshintineStratosphere.SKIFF_SEATS == 2, "storms blow harder; the skiff seats two");
    }

    static void seasons() {
        MarshintineStratosphere.Season[] want = {MarshintineStratosphere.Season.SPRING, MarshintineStratosphere.Season.SUMMER, MarshintineStratosphere.Season.AUTUMN, MarshintineStratosphere.Season.WINTER};
        boolean ok = true;
        for (int d = 0; d < 56; d++) ok &= MarshintineStratosphere.season(d, true) == want[(d / 7) % 4];
        check(ok, "seasons turn every 7 days: spring, summer, autumn, winter");
        check(MarshintineStratosphere.season(25, false) == MarshintineStratosphere.Season.SUMMER, "with seasons off it is always summer");
        check(MarshintineStratosphere.snowLineShift(MarshintineStratosphere.Season.WINTER) < 0 && MarshintineStratosphere.snowLineShift(MarshintineStratosphere.Season.SUMMER) > 0, "winter brings the snow line down");
        check(MarshintineStratosphere.foliageTint(MarshintineStratosphere.Season.AUTUMN)[0] > 1 && MarshintineStratosphere.foliageTint(MarshintineStratosphere.Season.AUTUMN)[2] < 1, "autumn turns foliage golden");
        check(GameOptions.seasons, "seasons are on by default");
    }

    static void storms() {
        int summer = 0, winter = 0;
        for (long s = 0; s < 300; s++) {
            MarshintineStratosphere.Storms a = new MarshintineStratosphere.Storms(s), b = new MarshintineStratosphere.Storms(s);
            a.timeLeft = 0; b.timeLeft = 0;
            a.tick(0.1f, true, MarshintineStratosphere.Season.SUMMER, 0, 0); b.tick(0.1f, true, MarshintineStratosphere.Season.WINTER, 0, 0);
            if (a.storming) summer++; if (b.storming) winter++;
        }
        check(summer > winter * 2 && summer > 30, "thunderstorms come mostly in summer (" + summer + " vs " + winter + " of 300)");
        MarshintineStratosphere.Storms s1 = new MarshintineStratosphere.Storms(SEED), s2 = new MarshintineStratosphere.Storms(SEED);
        s1.storming = s2.storming = true; s1.timeLeft = s2.timeLeft = 1e9f;
        List<String> h1 = new ArrayList<>(), h2 = new ArrayList<>(); boolean near = true;
        for (int i = 0; i < 6000; i++) {
            int[] p = s1.tick(0.1f, true, MarshintineStratosphere.Season.SUMMER, 500, -300), q = s2.tick(0.1f, true, MarshintineStratosphere.Season.SUMMER, 500, -300);
            if (p != null) { h1.add(p[0] + "," + p[1]); near &= Math.hypot(p[0] - 500, p[1] + 300) < 100; }
            if (q != null) h2.add(q[0] + "," + q[1]);
        }
        check(h1.size() > 20 && h1.equals(h2), "a storm throws lightning every few seconds, the same for the same seed (" + h1.size() + " strikes in 10 minutes)");
        check(near, "strikes land within 100 blocks of the player");
        MarshintineStratosphere.Storms dry = new MarshintineStratosphere.Storms(SEED); dry.storming = true;
        int strikes = 0; for (int i = 0; i < 3000; i++) if (dry.tick(0.1f, false, MarshintineStratosphere.Season.SUMMER, 0, 0) != null) strikes++;
        check(strikes == 0 && !dry.storming, "no rain, no storm");
    }

    static void rods() {
        Map<Long, int[]> world = new HashMap<>();
        world.put(MarshintineMarshdust.pack(20, 70, 5), new int[]{25, MarshintineStratosphere.S_LIGHTNING_ROD});
        MarshintineVerticality.Blocks b = new MarshintineVerticality.Blocks() {
            public int at(int x, int y, int z) { int[] v = world.get(MarshintineMarshdust.pack(x, y, z)); return v != null ? v[0] : y <= 64 ? 3 : 0; }
            public int meta(int x, int y, int z) { int[] v = world.get(MarshintineMarshdust.pack(x, y, z)); return v != null ? v[1] : 0; }
        };
        java.util.function.IntBinaryOperator top = (x, z) -> world.containsKey(MarshintineMarshdust.pack(x, 70, z)) ? 70 : 64;
        int[] hit = MarshintineStratosphere.strikeTarget(b, top, 0, 0);
        check(hit[3] == 1 && hit[0] == 20 && hit[1] == 70 && hit[2] == 5, "lightning within 32 blocks jumps to the rod");
        int[] miss = MarshintineStratosphere.strikeTarget(b, top, 60, 0);
        check(miss[3] == 0 && miss[0] == 60 && miss[1] == 64, "farther away it strikes the ground");
        MarshintineStratosphere.strikeRod(20, 70, 5);
        boolean on = MarshintineStratosphere.rodCharged(20, 70, 5) && !MarshintineStratosphere.rodCharged(20, 71, 5);
        for (int i = 0; i < MarshintineStratosphere.ROD_PULSE_TICKS - 1; i++) MarshintineStratosphere.tickRods();
        boolean still = MarshintineStratosphere.rodCharged(20, 70, 5);
        MarshintineStratosphere.tickRods();
        check(on && still && !MarshintineStratosphere.rodCharged(20, 70, 5), "a struck rod pulses for " + MarshintineStratosphere.ROD_PULSE_TICKS + " Marshdust ticks, then goes quiet");
        // a real wire next to a struck rod carries full strength
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        w.getOrCreateChunk(0, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y < 70; y++) w.setBlock(x, y, z, (byte) (y < 64 ? 3 : 0));
        w.setBlock(4, 64, 4, (byte) 25); w.setMeta(4, 64, 4, MarshintineStratosphere.S_LIGHTNING_ROD);
        for (int x = 5; x <= 9; x++) w.setBlock(x, 64, 4, (byte) MarshintineNewBlocks.MARSHDUST_WIRE);
        MarshintineMarshdust md = new MarshintineMarshdust(w);
        md.update(0.2f);
        int quiet = MarshintineBlockStates.power(w.getMeta(5, 64, 4));
        MarshintineStratosphere.strikeRod(4, 64, 4);
        md.update(0.06f);
        int p5 = MarshintineBlockStates.power(w.getMeta(5, 64, 4)), p9 = MarshintineBlockStates.power(w.getMeta(9, 64, 4));
        for (int i = 0; i < 20; i++) md.update(0.06f);
        int after = MarshintineBlockStates.power(w.getMeta(5, 64, 4));
        check(quiet == 0 && p5 == 15 && p9 == 11 && after == 0, "a wire beside the struck rod carries a 15-strength pulse that fades (" + quiet + " -> " + p5 + "/" + p9 + " -> " + after + ")");
    }

    static void keys() {
        boolean ok = true;
        for (int y : new int[]{InfiniteChunkWorld.MIN_Y, -2100, -1, 0, 1999, InfiniteChunkWorld.MAX_Y - 1}) for (int x : new int[]{-16_000_000, -1, 0, 7, 16_000_000}) {
            long k = MarshintineMarshdust.pack(x, y, -x / 2);
            ok &= MarshintineMarshdust.ux(k) == x && MarshintineMarshdust.uy(k) == y && MarshintineMarshdust.uz(k) == -x / 2;
        }
        check(ok, "Marshdust keys hold the whole realm height (-2308..2043) without wrapping");
        check(MarshintineMarshdust.pack(3, -2300, 3) != MarshintineMarshdust.pack(3, 1796, 3), "a circuit at the bottom of the world no longer collides with one 4096 blocks up");
    }

    static void items() throws Exception {
        String[] keys = {"highland_glider", "wind_skiff", "lightning_rod", "storm_core", "citadel_brick", "wisp_mote"};
        boolean ok = true, icons = true;
        for (int i = 0; i < 6; i++) { var d = MarshintineItemRegistry.get(377 + i); ok &= d != null && d.key.equals(keys[i]); icons &= MarshintineAtlasExt2.icon16(377 + i) != null; }
        check(ok && MarshintineItemRegistry.LAST_EXTRA >= 382, "items 377..382 registered");
        check(icons, "each has an icon");
        check(MarshintineStates114.dropFor(25, MarshintineStratosphere.S_LIGHTNING_ROD) == 379 && MarshintineStates114.dropFor(25, MarshintineStratosphere.S_CITADEL_BRICK) == 381, "rods and citadel brick drop themselves");
        check(MarshintineStates114.cubeTile(25, MarshintineStratosphere.S_LIGHTNING_ROD, 0) != null && MarshintineStates114.cubeTile(25, MarshintineStratosphere.S_CITADEL_BRICK, 3) != null, "and have their own faces");
        boolean opaque = true; for (int t = 59; t <= 61; t++) for (int px : MarshintineAtlasExt3.terrain16(t)) opaque &= (px >>> 24) == 0xFF;
        check(opaque, "the new faces are fully painted");
        Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); m.setAccessible(true);
        int[][][] grids = {
                {{30, 30, 30, 55, 0, 55, 0, 0, 0}, {377, 1}},
                {{0, 30, 0, 0, 55, 0, 10, 10, 10}, {378, 1}},
                {{55, 0, 0, 55, 0, 0, 85, 0, 0}, {379, 1}},
                {{3, 3, 0, 3, 380, 0, 0, 0, 0}, {381, 4}},
        };
        boolean rec = true; StringBuilder got = new StringBuilder();
        for (int[][] g : grids) { int[] r = (int[]) m.invoke(null, (Object) g[0]); got.append(Arrays.toString(r)); rec &= r != null && r[0] == g[1][0] && r[1] == g[1][1]; }
        check(rec, "recipes reach the crafting grid: glider, skiff, lightning rod, citadel brick " + got);
        String rbis = Files.readString(ROOT.resolve("data/marshintine_recipes.rbis"));
        check(rbis.contains("marshintine:highland_glider") && rbis.contains("marshintine:citadel_brick") && Files.readString(ROOT.resolve("data/marshintine_items.rbis")).contains("id: 382"), "the RBIScript data lists the new items and recipes");
        check(MarshintineVersion.atLeast("0.1.19"), "version 0.1.19 or later");
    }

    static void guardians() throws Exception {
        check(MarshintineStratosphere.SENTINEL == 23 && MarshintineStratosphere.WISP == 24 && MarshintineMobTuning.name(21).equals("cairn_colossus"), "guardians take kinds 23 and 24 (the bosses keep 21 and 22)");
        check(MarshintineHostiles.isHostile(23) && MarshintineHostiles.isHostile(24) && !MarshintineHostiles.isHostile(21), "guardians fight like hostile creatures; bosses stay bosses");
        check(MarshintineMobTuning.maxHp(23) == 40 && MarshintineMobTuning.maxHp(24) == 8 && MarshintineMobTuning.name(23).equals("storm_sentinel") && MarshintineMobTuning.name(24).equals("sky_wisp"), "Storm Sentinel 40 HP, Sky Wisp 8 HP");
        String loot = Files.readString(ROOT.resolve("data/RBI_loot_tables/mobs.rbis"));
        check(loot.contains("marshintine:mobs/storm_sentinel") && loot.contains("marshintine:storm_core") && loot.contains("marshintine:mobs/sky_wisp") && loot.contains("marshintine:wisp_mote"), "Sentinels drop Storm Cores, Wisps drop Wisp Motes");
        check(MarshintineHostiles.deathCause(23).contains("STORM SENTINEL") && MarshintineHostiles.damage(new MarshintineGameApp.MobEntity(23, 0, 0, 0)) >= 6, "Sentinels hit hard and name your death");
        // a wisp flies: no gravity, it closes on the player in open air
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getOrCreateChunk(0, 0);
        MarshintineGameApp.MobEntity m = MarshintineHostiles.create(24, 4.5, 1500, 4.5, new Random(1));
        MarshintineHostiles.playerCreative = false;
        double d0 = Math.hypot(m.x - 12, m.z - 12);
        for (int i = 0; i < 40; i++) MarshintineHostiles.steer(m, w, new Random(i), 12, 1500, 12, 0.05f);
        check(Math.abs(m.y - 1500) < 4 && Math.hypot(m.x - 12, m.z - 12) < d0 - 3, "a Sky Wisp hovers and darts at you (no falling)");
        String g = src("MarshintineGameApp.java");
        check(g.contains("trySpawnGuardian()") && g.contains("MarshintineStratosphere.guardianAt(chunkWorld.seed()") && g.contains("MarshintineHostiles.pendingStrikes"), "guardians spawn round the citadels and Sentinels call lightning");
        check(src("MarshintineHostiles.java").contains("case MarshintineStratosphere.SENTINEL -> {   // a tall cloud-stone warden"), "both have models");
    }

    static void skiffBoat() {
        MarshintineCurrach.Blocks sea = (x, y, z) -> y <= 63 ? 6 : 0;
        double[] wind = {Math.PI / 2, 1};   // blowing towards +Z
        MarshintineCurrach.Boat run = new MarshintineCurrach.Boat(0.5, 63.82, 0.5, 180, true), beat = new MarshintineCurrach.Boat(0.5, 63.82, 0.5, 0, true);
        for (int i = 0; i < 200; i++) { MarshintineCurrach.tickSkiff(run, sea, true, false, 0, wind, 0.05); MarshintineCurrach.tickSkiff(beat, sea, true, false, 0, wind, 0.05); }
        check(run.z > 30 && run.z - 0.5 > 2 * Math.abs(beat.z - 0.5), "a Wind Skiff under sail runs fast downwind and slowly upwind (" + Math.round(run.z) + " vs " + Math.round(beat.z) + " blocks in 10 s)");
        MarshintineCurrach.Boat still = new MarshintineCurrach.Boat(0.5, 63.82, 0.5, 180, true);
        for (int i = 0; i < 100; i++) MarshintineCurrach.tickSkiff(still, sea, false, false, 0, wind, 0.05);
        check(Math.abs(still.z - 0.5) < 2, "with the sail down it stays put");
        MarshintineCurrach.Boat back = MarshintineCurrach.fromSaved(1, 2, 3, MarshintineCurrach.savedYaw(run));
        MarshintineCurrach.Boat oldBoat = MarshintineCurrach.fromSaved(1, 2, 3, 270f);
        check(back.skiff && Math.abs(back.yaw - 180) < 1e-3 && !oldBoat.skiff && oldBoat.yaw == 270f, "skiffs save and load as skiffs; old saves' currachs stay currachs");
        String g; try { g = src("MarshintineGameApp.java"); } catch (Exception e) { g = ""; }
        check(g.contains("heldBoat == MarshintineStratosphere.WIND_SKIFF") && g.contains("new ItemDrop(b.skiff ? MarshintineStratosphere.WIND_SKIFF : MarshintineItemRegistry.WOODEN_CURRACH"), "the skiff item launches a skiff, and a broken boat drops the right item (the currach used to drop id -54)");
    }

    static void drawing() throws Exception {
        List<double[]> b = MarshintineStratosphere.boltPath(SEED, 10, 70, -4);
        double[] end = b.get(b.size() - 1);
        check(b.size() > 10 && b.get(0)[1] >= 130 && Math.abs(end[0] - 10.5) < 1e-9 && Math.abs(end[1] - 71) < 1e-9, "a lightning bolt runs from the clouds down to the struck block");
        String g = src("MarshintineGameApp.java");
        check(g.contains("drawCirrus(time, day)") && g.contains("drawBolt();"), "the cirrus veil and the bolt are drawn");
        check(g.contains("MarshintineMeshBuilder.seasonTint = ") && src("MarshintineMeshBuilder.java").contains("seasonTint[0]"), "seasons tint grass and leaves (the land re-meshes when the season turns)");
        check(!MarshintineLightColours.glsl().matches("(?s).*\\bpacked\\b.*"), "audit: the terrain shader no longer uses the GLSL reserved word 'packed' (Mesa, AMD and Intel rejected it)");
        check(g.contains("if (hideHud) { glDisable(GL_TEXTURE_2D); return; }") && (g.contains("!sleeping && !hideHud) drawHand()") || g.contains("!sleeping && !hideHud && GameOptions.showHand) drawHand()") || g.contains("!sleeping && !hideHud && !spectator && GameOptions.showHand) drawHand()")), "audit: F1 hides the HUD and hand (the key toggled a flag nothing read)");
    }

    static void audit() throws Exception {
        String lan = src("LanMultiplayer.java"), coop = src("MarshintineCoop.java"), g = src("MarshintineGameApp.java");
        check(lan.contains("one malformed broadcast must not stop discovery") && lan.contains("port < 1 || port > 65535") && lan.contains("MAX_DISCOVERED"), "audit: a bad LAN broadcast is skipped, not fatal; the server list is bounded");
        check(lan.contains("peers.size() >= MAX_PEERS") && g.contains("b[1] >= InfiniteChunkWorld.MIN_Y && b[1] < InfiniteChunkWorld.MAX_Y"), "audit: legacy LAN peers and block edits are bounded to the world");
        check(coop.contains("sl < 0 || sl > d.length") && coop.contains("catch (RuntimeException e) {   // audit"), "audit: co-op state frames are size-checked; a bad host message disconnects cleanly");
    }

    static void wiring() throws Exception {
        String g = src("MarshintineGameApp.java");
        check(g.contains("MarshintineStratosphere.jumpVy(8.4, py)") || g.contains("MarshintineStratosphere.jumpVy(8.4 * MarshintineBaubles.jumpScale(), py)"), "the game uses the thin-air jump");   /* v0.1.112: with the Hare's-foot Charm */
        check(g.contains("MarshintineStratosphere.glide(gv, yaw") && g.contains("peakFallY = py;   // no fall damage while gliding"), "holding the glider glides (and stops fall damage)");
        check(g.contains("tickStorms(dt)") && g.contains("MarshintineStratosphere.strikeRod(") && g.contains("SoundEngine.playThunder(dist)"), "storms strike, thunder sounds, rods take the strike");
        check(g.contains("snowLineShift(season())"), "winter snow reaches the weather");
        check(src("MarshintineSettingsScreen.java").contains("\"SEASONS: \""), "Options has a seasons switch");
        check(src("MarshintineTerrainGen.java").contains("MarshintineStratosphere.buildCitadel(seed, c.cx, c.cz"), "terrain generation builds the citadels");
        check(src("MarshintineMarshdust.java").contains("MarshintineStratosphere.rodCharged(x, y, z)"), "Marshdust treats a struck rod as a source");
    }
}
