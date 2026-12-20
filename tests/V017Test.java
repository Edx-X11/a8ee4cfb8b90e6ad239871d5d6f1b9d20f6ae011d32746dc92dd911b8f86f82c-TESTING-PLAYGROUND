package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
import static xyz.etworks.marshintine.MarshintineNewBlocks.*;

/** Alpha v0.1.7 checks: rails and carts, machines, sensors, charges, fireworks, cages and the underground structures. */
public class V017Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        MarshintineWorldgenSettings S = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"));
        MarshintineTerrainGen.active = S;
        registry();
        rails();
        pistons();
        hoppersAndDispensers();
        sensors();
        charges();
        fireworks();
        cages();
        structures(S);
        System.out.println(fails == 0 ? "ALL V017 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static InfiniteChunkWorld flat() { return V016Test.flatWorld(); }
    static void ticks(InfiniteChunkWorld w, int n) { V016Test.ticks(w, n); }

    static void registry() {
        check(Integer.parseInt(MarshintineVersion.NUMBER.substring(4)) >= 7, "version is Alpha 0.1.7 or later");
        String[] keys = {"monster_cage", "rail", "cobweb", "piston", "piston_head", "hopper", "dispenser", "daylight_sensor", "sulfur_blasting_charge", "slate_speleothem"};
        boolean ok = true; for (int i = 0; i < keys.length; i++) ok &= MarshintineItemRegistry.get(245 + i) != null && MarshintineItemRegistry.get(245 + i).key.equals(keys[i]);
        check(ok, "blocks 245..254 are the v0.1.7 blocks (append-only)");
        String[] items = {"rose_pink_dye", "sea_cyan_dye", "firework_star", "firework_rocket", "minecart", "chest_minecart", "powered_rail", "detector_rail", "sticky_piston", "dropper", "player_sensor", "name_tag"};
        ok = true; for (int i = 0; i < items.length; i++) ok &= MarshintineItemRegistry.get(282 + i) != null && MarshintineItemRegistry.get(282 + i).key.equals(items[i]);
        check(ok && MarshintineItemRegistry.LAST_EXTRA >= 293, "items 282..293 are the v0.1.7 items");
        boolean icons = true; for (int id = 282; id <= 293; id++) icons &= MarshintineItemIcons.icon16(id) != null;
        check(icons, "every v0.1.7 item has an icon");
        check(!MarshintineBlockData.passable(PISTON) && !MarshintineBlockData.passable(MONSTER_CAGE) && MarshintineBlockData.passable(RAIL) && MarshintineBlockData.passable(COBWEB),
                "machines and cages are solid; rails and cobwebs are walk-through");
        int[] g = new int[9];
        int I = 85, S = 12;
        System.arraycopy(new int[]{I, 0, I, I, S, I, I, 0, I}, 0, g, 0, 9);
        check(Arrays.equals(BetaMenuSystem.machineRecipe(g, 3, 3), new int[]{246, 16}), "6 ingots around a stick make 16 rails");
        check(Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{277, 248}, 2, 1), new int[]{290, 1}), "slime globule over a piston makes a sticky piston");
        check(Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{I, 0, I, I, I, I}, 2, 3), new int[]{286, 1}), "5 ingots in a U make a minecart");
        check(Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{196, 57, 196, 57, 196, 57, 196, 57, 196}, 3, 3), new int[]{253, 1}), "sulfur and sand in a checker make a blasting charge");
    }

    // ------------------------------------------------------------------------------------------

    static MarshintineRails.World rw(InfiniteChunkWorld w, boolean[] power) {
        return new MarshintineRails.World() {
            public int id(int x, int y, int z) { return w.getBlockIfLoaded(x, y, z) & 0xFF; }
            public int meta(int x, int y, int z) { return w.getMeta(x, y, z); }
            public void setMeta(int x, int y, int z, int m) { w.setMeta(x, y, z, m); }
            public boolean solid(int x, int y, int z) { return MarshintineBlockProps.hasCollision(w.getBlockIfLoaded(x, y, z)) && id(x, y, z) != RAIL; }
            public boolean powered(int x, int y, int z) { return power[0]; }
        };
    }

    static void placeRail(InfiniteChunkWorld w, MarshintineRails.World r, int x, int y, int z, int kind) {
        int shape = MarshintineRails.pickShape(r, x, y, z, kind != 0, MarshintineBlockStates.RAIL_NS);
        w.setBlock(x, y, z, RAIL, shape | kind);
        MarshintineRails.reshapeAround(r, x, y, z);
    }

    static void rails() {
        InfiniteChunkWorld w = flat();
        boolean[] pw = {false};
        MarshintineRails.World r = rw(w, pw);
        int y = 65;
        for (int z = 0; z <= 8; z++) placeRail(w, r, 2, y, z, 0);
        check(MarshintineBlockStates.railShape(w.getMeta(2, y, 4)) == MarshintineBlockStates.RAIL_NS, "a line of rails runs north-south");
        for (int x = 3; x <= 8; x++) placeRail(w, r, x, y, 8, 0);
        int corner = MarshintineBlockStates.railShape(w.getMeta(2, y, 8));
        check(corner == MarshintineBlockStates.RAIL_NE, "the corner rail curves (north and east)");
        w.setBlock(9, y, 8, 3); placeRail(w, r, 9, y + 1, 8, 0);
        check(MarshintineBlockStates.railShape(w.getMeta(8, y, 8)) == MarshintineBlockStates.RAIL_UP_E, "a rail next to a higher rail slopes up to it");
        // a cart rolls along the line and round the corner
        MarshintineRails.Cart c = new MarshintineRails.Cart(2.5, y + 0.0625, 0.5, false);
        c.hx = 0; c.hz = 1; c.speed = 6;
        Set<Long> occ = new HashSet<>();
        double maxZ = 0;
        for (int i = 0; i < 80; i++) { MarshintineRails.tick(c, r, 0.05, occ); maxZ = Math.max(maxZ, c.z); }
        check(c.x > 4 && Math.abs(c.z - 8.5) < 0.05 && maxZ < 9.1, "a pushed cart follows the line and turns the corner (" + String.format("%.2f,%.2f", c.x, c.z) + ")");
        // powered rails: boost when powered, brake when not
        InfiniteChunkWorld w2 = flat(); boolean[] p2 = {true}; MarshintineRails.World r2 = rw(w2, p2);
        for (int x = -10; x <= 25; x++) placeRail(w2, r2, x, y, 4, MarshintineBlockStates.RAIL_POWERED);
        MarshintineRails.Cart b = new MarshintineRails.Cart(0.5, y + 0.0625, 4.5, false); b.hx = 1; b.hz = 0; b.speed = 0.5;
        for (int i = 0; i < 20; i++) MarshintineRails.tick(b, r2, 0.05, occ);
        check(b.speed > 5, "a powered rail speeds a cart up (" + String.format("%.1f", b.speed) + " m/s)");
        p2[0] = false;
        for (int i = 0; i < 20; i++) MarshintineRails.tick(b, r2, 0.05, occ);
        check(b.speed < 0.01, "an unpowered powered rail brakes the cart to a stop");
        // detector rail
        InfiniteChunkWorld w3 = flat(); MarshintineRails.World r3 = rw(w3, new boolean[]{false});
        for (int x = 0; x <= 6; x++) placeRail(w3, r3, x, y, 2, x == 3 ? MarshintineBlockStates.RAIL_DETECTOR : 0);
        MarshintineRails.Cart d = new MarshintineRails.Cart(3.5, y + 0.0625, 2.5, false);
        Set<Long> on = new HashSet<>(), oc = new HashSet<>();
        MarshintineRails.tick(d, r3, 0.05, oc); MarshintineRails.updateDetectors(r3, on, oc);
        check(w3.logic.mech.sourceLevel(3, y, 2) == 15, "a detector rail under a cart gives a full signal");
        w3.setBlock(3, y, 3, MARSHDUST_WIRE, 0); w3.setBlock(3, y, 4, MARSHDUST_WIRE, 0);
        ticks(w3, 3);
        check(MarshintineBlockStates.power(w3.getMeta(3, y, 4)) == 14, "the detector rail powers wire beside it");
        oc.clear(); MarshintineRails.updateDetectors(r3, on, oc);
        check(w3.logic.mech.sourceLevel(3, y, 2) == 0, "it switches off when the cart leaves");
    }

    // ------------------------------------------------------------------------------------------

    static void pistons() {
        InfiniteChunkWorld w = flat();
        int y = 65;
        w.setBlock(0, y, 0, PISTON, 5);   // facing east
        for (int x = 1; x <= 3; x++) w.setBlock(x, y, 0, 171);
        check(w.logic.mech.extend(0, y, 0), "a piston extends");
        check((w.getBlockIfLoaded(1, y, 0) & 0xFF) == PISTON_HEAD && (w.getBlockIfLoaded(4, y, 0) & 0xFF) == 171 && (w.getBlockIfLoaded(2, y, 0) & 0xFF) == 171,
                "it pushes the line of three blocks one step and puts its head out");
        w.logic.mech.retract(0, y, 0);
        check((w.getBlockIfLoaded(1, y, 0) & 0xFF) == 0 && (w.getBlockIfLoaded(2, y, 0) & 0xFF) == 171, "a plain piston leaves the blocks where they are");
        // limit
        InfiniteChunkWorld w2 = flat();
        w2.setBlock(-10, y, 5, PISTON, 5);
        for (int x = -9; x <= 3; x++) w2.setBlock(x, y, 5, 171);   // 13 blocks
        check(!w2.logic.mech.extend(-10, y, 5), "13 blocks are too many to push");
        w2.setBlock(3, y, 5, 0);
        check(w2.logic.mech.extend(-10, y, 5), "12 blocks can be pushed");
        // sticky
        InfiniteChunkWorld w3 = flat();
        w3.setBlock(0, y, 0, PISTON, 5 | MarshintineBlockStates.PISTON_STICKY);
        w3.setBlock(1, y, 0, 229);
        w3.logic.mech.extend(0, y, 0);
        w3.logic.mech.retract(0, y, 0);
        check((w3.getBlockIfLoaded(1, y, 0) & 0xFF) == 229 && (w3.getBlockIfLoaded(2, y, 0) & 0xFF) == 0, "a sticky piston pulls the block back");
        w3.setBlock(1, y, 0, 170);
        check(!w3.logic.mech.extend(0, y, 0), "bedrock can't be pushed");
        // driven by a lever
        InfiniteChunkWorld w4 = flat();
        w4.setBlock(0, y, 0, PISTON, 5); w4.setBlock(1, y, 0, 171); w4.setBlock(-1, y, 0, 34);
        ticks(w4, 2);
        w4.setBlock(-1, y, 0, 37);
        ticks(w4, 2);
        check((w4.getBlockIfLoaded(2, y, 0) & 0xFF) == 171, "a lever beside a piston fires it");
        w4.setBlock(-1, y, 0, 34);
        ticks(w4, 2);
        check((w4.getMeta(0, y, 0) & MarshintineBlockStates.PISTON_EXTENDED) == 0 && (w4.getBlockIfLoaded(1, y, 0) & 0xFF) == 0, "turning it off pulls the head in");
    }

    // ------------------------------------------------------------------------------------------

    static final Map<String, int[]> IDS = new HashMap<>(), CNT = new HashMap<>(), TAGS = new HashMap<>();
    static final List<double[]> SHOT = new ArrayList<>(), DROPPED = new ArrayList<>(), ROCKETS = new ArrayList<>();
    static double[] player = null;
    static float day = 1f;

    static MarshintineMechanisms.Host host() {
        return new MarshintineMechanisms.Host() {
            public void dropItem(int id, int count, int tag, double x, double y, double z, double vx, double vy, double vz) { DROPPED.add(new double[]{id, count, x, y, z}); }
            public void shootArrow(int itemId, double x, double y, double z, double vx, double vy, double vz) { SHOT.add(new double[]{itemId, vx, vy, vz}); }
            public void launchRocket(int tag, double x, double y, double z, double vx, double vy, double vz) { ROCKETS.add(new double[]{tag, x, y, z}); }
            public float daylight() { return day; }
            public double[] playerPos() { return player; }
            public int[] containerIds(String k) { return IDS.computeIfAbsent(k, kk -> new int[27]); }
            public int[] containerCounts(String k) { return CNT.computeIfAbsent(k, kk -> new int[27]); }
            public int[] containerTags(String k) { return TAGS.computeIfAbsent(k, kk -> new int[27]); }
        };
    }

    static void hoppersAndDispensers() {
        InfiniteChunkWorld w = flat();
        w.logic.mech.host = host();
        int y = 65;
        w.setBlock(0, y + 1, 0, 14);                // chest on top
        w.setBlock(0, y, 0, HOPPER, 0);             // hopper pointing down
        w.setBlock(0, y - 1, 0, 14);                // chest below
        IDS.computeIfAbsent("0," + (y + 1) + ",0", k -> new int[27])[0] = 10; CNT.computeIfAbsent("0," + (y + 1) + ",0", k -> new int[27])[0] = 5;
        ticks(w, 60);
        int below = CNT.get("0," + (y - 1) + ",0")[0];
        check(below == 5 && IDS.get("0," + (y - 1) + ",0")[0] == 10, "a hopper moves a stack from the chest above to the chest below (" + below + ")");
        // locked by a signal
        IDS.get("0," + (y + 1) + ",0")[0] = 7; CNT.get("0," + (y + 1) + ",0")[0] = 4;
        w.setBlock(1, y, 0, 37);   // lever on
        ticks(w, 40);
        check(CNT.get("0," + (y + 1) + ",0")[0] == 4, "a powered hopper is locked");
        // dispenser shoots arrows, dropper throws items
        InfiniteChunkWorld w2 = flat();
        w2.logic.mech.host = host();
        w2.setBlock(0, y, 0, DISPENSER, 5);
        String k = "0," + y + ",0";
        IDS.computeIfAbsent(k, kk -> new int[27])[0] = 75; CNT.computeIfAbsent(k, kk -> new int[27])[0] = 3;
        w2.setBlock(-1, y, 0, 34); ticks(w2, 2); w2.setBlock(-1, y, 0, 37); ticks(w2, 2);
        check(SHOT.size() == 1 && SHOT.get(0)[1] > 10 && CNT.get(k)[0] == 2, "a dispenser fires one arrow east on a rising signal");
        ticks(w2, 10);
        check(SHOT.size() == 1, "and only once while the signal stays on");
        w2.setBlock(3, y, 3, DISPENSER, 5 | MarshintineBlockStates.DISP_DROPPER);
        String dk = "3," + y + ",3";
        IDS.computeIfAbsent(dk, kk -> new int[27])[0] = 10; CNT.computeIfAbsent(dk, kk -> new int[27])[0] = 2;
        w2.logic.mech.fire(3, y, 3);
        check(DROPPED.size() == 1 && DROPPED.get(0)[0] == 10 && CNT.get(dk)[0] == 1, "a dropper throws one item out");
        IDS.get(dk)[0] = MarshintineFireworks.ROCKET; CNT.get(dk)[0] = 1;
        w2.setBlock(3, y, 3, DISPENSER, 5);
        w2.logic.mech.fire(3, y, 3);
        check(ROCKETS.size() == 1, "a dispenser launches firework rockets");
    }

    // ------------------------------------------------------------------------------------------

    static void sensors() {
        InfiniteChunkWorld w = flat();
        w.logic.mech.host = host();
        int y = 65;
        w.setBlock(0, y, 0, SENSOR, 0);
        w.setBlock(1, y, 0, MARSHDUST_WIRE, 0); w.setBlock(2, y, 0, MARSHDUST_WIRE, 0);
        day = 1f; ticks(w, 25);
        check((w.getMeta(0, y, 0) & 15) == 15 && MarshintineBlockStates.power(w.getMeta(1, y, 0)) == 15, "a daylight sensor at noon gives 15");
        day = 0.4f; ticks(w, 25);
        check((w.getMeta(0, y, 0) & 15) == 6 && MarshintineBlockStates.power(w.getMeta(1, y, 0)) == 6 && MarshintineBlockStates.power(w.getMeta(2, y, 0)) == 5, "its level follows the light (6) and wire carries that level");
        w.logic.mech.toggleSensor(0, y, 0);
        day = 0f; ticks(w, 25);
        check((w.getMeta(0, y, 0) & 15) == 15, "night mode is full at midnight");
        w.setBlock(5, y, 5, SENSOR, MarshintineBlockStates.SENSOR_PLAYER);
        player = new double[]{5.5, y - 0.4, 5.5}; ticks(w, 25);
        int near = w.getMeta(5, y, 5) & 15;
        player = new double[]{5.5 + 4.5, y - 0.4, 5.5}; ticks(w, 25);
        int mid = w.getMeta(5, y, 5) & 15;
        player = new double[]{5.5 + 9, y - 0.4, 5.5}; ticks(w, 25);
        int far = w.getMeta(5, y, 5) & 15;
        check(near == 15 && mid > 0 && mid < 15 && far == 0, "a player sensor gives 15 close by, less further off and nothing past 6 blocks (" + near + "/" + mid + "/" + far + ")");
        check(MarshintineMechanisms.playerLevel(6) == 1 && MarshintineMechanisms.playerLevel(6.1) == 0, "the player sensor reaches exactly 6 blocks");
    }

    // ------------------------------------------------------------------------------------------

    static void charges() {
        InfiniteChunkWorld w = flat();
        w.logic.mech.host = host();
        int y = 64;
        w.setBlock(0, y + 1, 0, BLASTING_CHARGE);
        w.setBlock(2, y + 1, 0, BLASTING_CHARGE);
        w.setBlock(0, y - 1, 1, 170);
        w.setBlock(-1, y + 1, 0, 37);
        ticks(w, 2);
        check(w.logic.mech.primed.size() == 1 && (w.getBlockIfLoaded(0, y + 1, 0) & 0xFF) == 0, "a signal lights a blasting charge");
        ticks(w, 70);
        check(w.logic.mech.primed.size() == 1, "the fuse burns for about 4 seconds");
        ticks(w, 15);
        check((w.getBlockIfLoaded(0, y, 0) & 0xFF) == 0 && (w.getBlockIfLoaded(0, y - 1, 1) & 0xFF) == 170, "the blast clears stone but not bedrock");
        check(w.logic.mech.primed.size() == 1 && (w.getBlockIfLoaded(2, y + 1, 0) & 0xFF) == 0, "a charge caught in the blast lights too (chain)");
        check(!DROPPED.isEmpty(), "some blasted blocks drop as items");
    }

    // ------------------------------------------------------------------------------------------

    static void fireworks() {
        int[] g = {196, 216, 283, 185, 142, 0, 0, 0, 0};
        int[] star = MarshintineFireworks.craft(g, null);
        check(star != null && star[0] == MarshintineFireworks.STAR && (star[2] & 1) != 0 && (star[2] & 16) != 0 && (star[2] & MarshintineFireworks.TWINKLE) != 0 && (star[2] & MarshintineFireworks.LARGE) != 0,
                "sulfur + heather + sea cyan + glow dust + feather make a large twinkling two-colour star");
        int[] g2 = {143, 196, 196, MarshintineFireworks.STAR, 0, 0, 0, 0, 0}, t2 = {0, 0, 0, star[2], 0, 0, 0, 0, 0};
        int[] rocket = MarshintineFireworks.craft(g2, t2);
        check(rocket != null && rocket[0] == MarshintineFireworks.ROCKET && rocket[1] == 3 && MarshintineFireworks.flight(rocket[2]) == 2 && (rocket[2] & MarshintineFireworks.HAS_STAR) != 0,
                "paper + 2 sulfur + the star make 3 flight-2 rockets carrying it");
        check(MarshintineFireworks.craft(new int[]{143, 196, 196, 196, 196, 0, 0, 0, 0}, null) == null, "four sulfur is too much");
        MarshintineFireworks f = new MarshintineFireworks();
        f.launch(rocket[2], 0, 70, 0, 0, 0, 0);
        double top = 0;
        for (int i = 0; i < 100 && f.bursts.isEmpty(); i++) { f.tick(0.05f); for (MarshintineFireworks.Rocket r : f.rockets) top = Math.max(top, r.y); }
        check(!f.bursts.isEmpty() && top > 85, "the rocket climbs and bursts (" + (int) top + ")");
        long coloured = f.sparks.stream().filter(s -> !s.trail).count();
        check(coloured >= 200 && f.flash > 0.9f, "a large star bursts into hundreds of sparks with a flash (" + coloured + ")");
        MarshintineFireworks p = new MarshintineFireworks();
        p.launch(1 << 8, 0, 70, 0, 0, 0, 0);
        for (int i = 0; i < 100 && p.bursts.isEmpty(); i++) p.tick(0.05f);
        check(p.sparks.stream().noneMatch(s -> !s.trail), "a rocket without a star just pops");
    }

    // ------------------------------------------------------------------------------------------

    static void cages() {
        InfiniteChunkWorld w = flat();
        int y = 65;
        w.setBlock(0, y, 0, MONSTER_CAGE, MarshintineHostiles.DROVI);
        List<double[]> spawned = new ArrayList<>();
        int[] light = {0};
        MarshintineMonsterCage.Host h = new MarshintineMonsterCage.Host() {
            public int id(int x, int yy, int z) { return w.getBlockIfLoaded(x, yy, z) & 0xFF; }
            public boolean solid(int x, int yy, int z) { return MarshintineBlockProps.hasCollision(w.getBlockIfLoaded(x, yy, z)); }
            public int light(int x, int yy, int z) { return light[0]; }
            public int countNear(int kind, double x, double yy, double z, double r) { int n = 0; for (double[] s : spawned) if (Math.abs(s[0] - x) < r && Math.abs(s[2] - z) < r) n++; return n; }
            public void spawn(int kind, double x, double yy, double z) { spawned.add(new double[]{x, yy, z, kind}); }
        };
        MarshintineMonsterCage cage = new MarshintineMonsterCage(5);
        for (int i = 0; i < 2000; i++) cage.tick(h, 0, y, 0, MarshintineHostiles.DROVI, 40, y, 0, 0.1f);
        check(spawned.isEmpty(), "a cage sleeps while nobody is within 16 blocks");
        for (int i = 0; i < 4000; i++) cage.tick(h, 0, y, 0, MarshintineHostiles.DROVI, 6, y, 0, 0.1f);
        int cap = MarshintineMonsterCage.cap(0, y, 0);
        check(!spawned.isEmpty() && spawned.size() <= cap, "with a player near it raises creatures up to its cap of " + cap + " (" + spawned.size() + ")");
        boolean close = true; for (double[] s : spawned) close &= Math.abs(s[0] - 0.5) <= 4.5 && Math.abs(s[2] - 0.5) <= 4.5 && s[3] == MarshintineHostiles.DROVI;
        check(close, "they appear within 4 blocks and are the cage's creature");
        spawned.clear(); light[0] = 12;
        MarshintineMonsterCage lit = new MarshintineMonsterCage(6);
        for (int i = 0; i < 4000; i++) lit.tick(h, 0, y, 0, MarshintineHostiles.DROVI, 6, y, 0, 0.1f);
        check(spawned.isEmpty(), "torchlight around a cage keeps it quiet");
    }

    // ------------------------------------------------------------------------------------------

    static void structures(MarshintineWorldgenSettings S) {
        long seed = WorldgenTest.SEED;
        // find a complex
        MarshintineDeepStructures.Complex cx = null;
        for (int gx = -3; gx <= 3 && cx == null; gx++) for (int gz = -3; gz <= 3 && cx == null; gz++) cx = MarshintineDeepStructures.complexFor(seed, gx * 24, gz * 24);
        check(cx != null, "a roguelike complex is planned in the grid cells around spawn");
        if (cx != null) {
            int cages = 0, chests = 0, doors = 0;
            for (int f = 0; f < 5; f++) for (MarshintineDeepStructures.Room[] row : cx.rooms[f]) for (MarshintineDeepStructures.Room r : row) {
                if (r.module != null && r.module.cage) cages++; if (r.module != null) chests += r.module.chests; for (boolean d : r.door) if (d) doors++;
            }
            check(cx.floors.length == 5 && cx.floors[0] == 35 && cx.floors[4] == -85 && cages > 3 && doors >= 5 * 24 * 2, "it has five floors of joined rooms with cages (" + cages + " cages, " + doors / 2 + " doorways)");
            // paint the chunk at its centre and check the tower and stairs
            Chunk c = gen(seed, S, Math.floorDiv(cx.x, 16), Math.floorDiv(cx.z, 16));
            int lx = Math.floorMod(cx.x, 16), lz = Math.floorMod(cx.z, 16);
            int air = 0; for (int yy = cx.floors[4]; yy < cx.surface; yy++) if (c.get(Math.floorMod(lx + 1, 16), yy, lz) == 0) air++;
            check(air > (cx.surface - cx.floors[4]) / 3, "a spiral stair shaft runs down from the tower to the bottom floor");
            boolean bricks = false; for (int yy = cx.surface + 1; yy < cx.surface + 10; yy++) bricks |= c.get(Math.floorMod(lx - 2, 16), yy, lz) == (byte) 195;
            check(bricks, "the entrance tower stands on the surface");
        }
        // slate rooms, mineshafts and speleothems over an area
        int rooms = 0, fences = 0, rails = 0, webs = 0, spel = 0, cagesFound = 0;
        for (int x = -6; x < 6; x++) for (int z = -6; z < 6; z++) {
            Chunk c = gen(seed, S, x, z);
            for (int s = 0; s < SECTIONS; s++) {
                byte[] sec = c.sections[s]; if (sec == null) continue;
                for (byte b : sec) {
                    int v = b & 0xFF;
                    if (v == MONSTER_CAGE) cagesFound++; else if (v == 67) fences++; else if (v == RAIL) rails++; else if (v == COBWEB) webs++; else if (v == SPELEOTHEM) spel++;
                }
            }
        }
        check(cagesFound > 0, "monster cages generate underground (" + cagesFound + " in 144 chunks)");
        check(fences > 20 && rails > 10 && webs > 0, "mineshafts with timber sets, rails and cobwebs generate (" + fences + " posts, " + rails + " rails, " + webs + " webs)");
        check(spel > 50, "stalactites and stalagmites dress the caves (" + spel + ")");
        int shafts = 0; for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) if (!MarshintineDeepStructures.shaftPlan(seed, i, j).isEmpty()) shafts++;
        check(shafts >= 5 && shafts <= 22, "about half the 8x8-chunk regions hold a mineshaft system (" + shafts + "/25)");
        check(!MarshintineDeepStructures.PENDING_CARTS.isEmpty(), "mineshafts leave chest minecarts for the game to place");
    }

    static Chunk gen(long seed, MarshintineWorldgenSettings S, int cx, int cz) {
        Chunk c = new Chunk(cx, cz);
        MarshintineTerrainGen.generate(c, seed, new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed), S, 0);
        return c;
    }
}
