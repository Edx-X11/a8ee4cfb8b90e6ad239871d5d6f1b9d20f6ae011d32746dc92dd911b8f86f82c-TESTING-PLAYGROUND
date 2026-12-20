package xyz.etworks.marshintine;

import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Visual polish pass (after v0.1.12): the twelve playtest fixes plus the standing-stone placement fix. */
public class VisualPolishTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static InfiniteChunkWorld mw;

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        snow(); icebergs(); bog(); books(); cake(); bed(); grates(); sensor(); names(); titles(); loot(); misc(); standingStones();
        System.out.println(fails == 0 ? "ALL POLISH CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------------------------------------
    // Mesh helper: blocks placed in open air at Y 105 in chunk (500, 500), vertex bounds per cell
    // ---------------------------------------------------------------------------------------------
    static float[] mesh(int[][] blocks, int x, int z) {
        if (mw == null) {
            mw = new InfiniteChunkWorld(); mw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 12345L));
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) mw.getOrCreateChunk(500 + dx, 500 + dz);
        }
        Chunk c = mw.chunks.get(key(500, 500));
        for (int y = 60; y <= 140; y++) for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++) { c.set(i, y, k, (byte) (y == 100 ? 3 : 0)); c.setMeta(i, y, k, 0); }
        int bx = 8000, bz = 8000;
        for (int[] b : blocks) { mw.setBlock(bx + b[0], 105, bz + b[1], (byte) b[2]); if (b.length > 3) mw.setMeta(bx + b[0], 105, bz + b[1], b[3]); }
        MarshintineMeshBuilder.MeshData m = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(mw, c, 12345L, 0, 70, 0, 0, 0f, true), 1);
        float[] r = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f, 0};
        for (float[] v : new float[][]{m.opaque, m.translucent}) {
            int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
            for (int i = 0; i + F <= v.length; i += F) {
                float vx = v[i] - bx - x, vy = v[i + 1] - 105, vz = v[i + 2] - bz - z;
                if (vx >= -0.01 && vx <= 1.01 && vz >= -0.01 && vz <= 1.01 && vy > -0.01 && vy <= 1.5) {
                    r[6]++; r[0] = Math.min(r[0], vx); r[1] = Math.min(r[1], vy); r[2] = Math.min(r[2], vz); r[3] = Math.max(r[3], vx); r[4] = Math.max(r[4], vy); r[5] = Math.max(r[5], vz);
                }
            }
        }
        return r;
    }

    // 1. Snow only in the cold, as thin layers that melt
    static void snow() {
        check(WeatherSystem.snowsAt(BiomeProvider.Biome.SNOWY_TUNDRA, 70) && WeatherSystem.snowsAt(BiomeProvider.Biome.FROZEN_SEA, 64)
                && WeatherSystem.snowsAt(BiomeProvider.Biome.GLACIAL_PEAKS, 150) && WeatherSystem.snowsAt(BiomeProvider.Biome.FROZEN_RIVER, 63),
                "the cold biomes get snow");
        check(!WeatherSystem.snowsAt(BiomeProvider.Biome.SLEEPY_VALLEY, 80) && !WeatherSystem.snowsAt(BiomeProvider.Biome.PEAT_BOG, 64)
                && !WeatherSystem.snowsAt(BiomeProvider.Biome.GOLDEN_DUNES, 70), "temperate and warm biomes get rain");
        check(WeatherSystem.snowsAt(BiomeProvider.Biome.SLEEPY_VALLEY, 140) && !WeatherSystem.snowsAt(BiomeProvider.Biome.SLEEPY_VALLEY, 139), "anywhere from Y 140 up gets snow");
        WeatherSystem ws = new WeatherSystem(); ws.current = WeatherSystem.Weather.SNOW;
        ws.tick(0.01f, BiomeProvider.Biome.SLEEPY_VALLEY, 80);
        boolean rain = ws.current == WeatherSystem.Weather.RAIN;
        ws.tick(0.01f, BiomeProvider.Biome.SNOWY_TUNDRA, 80);
        check(rain && ws.current == WeatherSystem.Weather.SNOW, "the same front falls as rain in the valley and snow in the tundra (even after /weather snow)");
        ws.current = WeatherSystem.Weather.CLEAR; ws.tick(0.01f, BiomeProvider.Biome.SNOWY_TUNDRA, 80);
        check(ws.current == WeatherSystem.Weather.CLEAR, "clear weather stays clear");
        int lay = MarshintineBaa.driftStep(1, 0, true, true, true, 0), leaves = MarshintineBaa.driftStep(5, 0, true, true, true, 1);
        check(lay == MarshintineBaa.LAY && leaves == MarshintineBaa.LAY, "snowfall lays a snow layer on grass and leaves");
        check(MarshintineBaa.driftStep(1, 0, false, false, true, 0) == MarshintineBaa.NONE, "no snow settles where it is not cold");
        check(MarshintineBaa.driftStep(6, 0, true, true, true, 0) == MarshintineBaa.NONE, "snowfall never turns water into a sea-ice cube");
        int one = MarshintineBlockStates.snowLayerMeta(1), four = MarshintineBlockStates.snowLayerMeta(4);
        check(MarshintineBlockStates.isSnowLayer(230, one) && MarshintineBlockStates.snowLayers(one) == 1 && MarshintineBlockStates.snowLayers(four) == 4
                && !MarshintineBlockStates.isSnowLayer(230, 2), "snow layers are a state of block 230 (1..4 layers), lily pads stay lily pads");
        check(MarshintineBaa.driftStep(230, one, true, true, true, 0) == MarshintineBaa.DEEPEN && MarshintineBaa.driftStep(230, four, true, true, true, 0) == MarshintineBaa.NONE,
                "layers slowly deepen to 4 (8/16) and no further");
        check(MarshintineBaa.driftStep(230, one, false, false, true, 0) == MarshintineBaa.MELT && MarshintineBaa.driftStep(230, one, false, true, true, 0) == MarshintineBaa.NONE,
                "layers melt once the weather clears above freezing, and stay put in the cold");
        check(MarshintineBaa.driftStep(32, MarshintineBaa.DRIFT, false, false, true, 0) == MarshintineBaa.OLD_DRIFT
                && MarshintineBaa.driftStep(156, MarshintineBaa.DRIFT, false, false, true, 0) == MarshintineBaa.OLD_ICE
                && MarshintineBaa.driftStep(32, 0, false, false, true, 0) == MarshintineBaa.NONE, "old weather cubes are cleared; generated snow and ice are left alone");
        check(!MarshintineBlockProps.hasCollision(230), "a snow layer never blocks the player");
        float[] m1 = mesh(new int[][]{{2, 2, 230, one}}, 2, 2), m4 = mesh(new int[][]{{2, 2, 230, four}}, 2, 2);
        check(Math.abs(m1[4] - 0.125f) < 0.01 && Math.abs(m4[4] - 0.5f) < 0.01 && m1[0] < 0.01 && m1[3] > 0.99, "a 1-layer carpet is 2/16 tall, 4 layers 8/16, edge to edge");
    }

    // 2. Icebergs decided at the berg's centre
    static void icebergs() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        long seed = 12345L; int whole = 0, crossing = 0, bergs = 0;
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        Set<String> cells = new HashSet<>();
        for (int x = -4000; x < 4000 && crossing < 3; x += 6) for (int z = -4000; z < 4000 && crossing < 3; z += 97) {
            MarshintineTerrainGen.column(seed, x, z, s, ci);
            if (ci.bergTop == Integer.MIN_VALUE) continue;
            bergs++;
            BiomeProvider.Biome b = ci.biome;
            boolean coldCol = b == BiomeProvider.Biome.COLD_SEA || b == BiomeProvider.Biome.DEEP_COLD_SEA || b == BiomeProvider.Biome.FROZEN_SEA || b == BiomeProvider.Biome.DEEP_FROZEN_SEA;
            if (!coldCol) crossing++;
        }
        check(bergs > 20, "icebergs still generate (" + bergs + " berg columns sampled)");
        // determinism and chunk independence: the same column computed twice, before and after other columns, agrees
        int same = 0, tot = 0;
        for (int x = -4000; x < 4000 && tot < 200; x += 6) for (int z = -4000; z < 4000 && tot < 200; z += 97) {
            MarshintineTerrainGen.column(seed, x, z, s, ci);
            if (ci.bergTop == Integer.MIN_VALUE) continue;
            int t1 = ci.bergTop, b1 = ci.bergBottom; tot++;
            MarshintineTerrainGen.column(seed, x + 17, z - 5, s, ci);
            MarshintineTerrainGen.column(seed, x, z, s, ci);
            if (ci.bergTop == t1 && ci.bergBottom == b1) same++;
        }
        check(tot > 0 && same == tot, "berg columns are pure functions of position (" + same + "/" + tot + ")");
        System.out.println("     (berg columns whose own biome is not a cold sea: " + crossing + ")");
    }

    // 3. Peat Bog channels
    static void bog() {
        int wet = 0, n = 0, d1 = 0, d3 = 0, badWet = 0, badDry = 0;
        for (long seed : new long[]{12345L, 9L}) for (int x = 0; x < 900; x += 3) for (int z = 0; z < 900; z += 3) {
            n++;
            double w = MarshintineTerrainGen.bogWetness(seed, x, z);
            int surf = (int) Math.floor(MarshintineTerrainGen.bogHeight(seed, x, z));
            if (w >= MarshintineTerrainGen.BOG_WET) { wet++; if (surf < 61 || surf > 63) badWet++; if (surf == 63) d1++; if (surf == 61) d3++; }
            else if (surf < 64 || surf > 66) badDry++;
        }
        double f = wet / (double) n;
        check(f >= 0.45 && f <= 0.55, "channels and pools cover about half a bog (" + String.format("%.1f%%", f * 100) + ")");
        check(badWet == 0 && d1 > 0 && d3 > 0, "water is 1..3 deep over beds at Y 61..63 (surface Y 64)");
        check(badDry == 0, "between the channels the ground rises into hummocks at Y 64..66");
        // channels are continuous: neighbouring wet cells link up (most wet cells have a wet 4-neighbour)
        int linked = 0, wc = 0;
        for (int x = 0; x < 400; x++) for (int z = 0; z < 400; z += 7) {
            if (MarshintineTerrainGen.bogWetness(12345L, x, z) < MarshintineTerrainGen.BOG_WET) continue;
            wc++;
            if (MarshintineTerrainGen.bogWetness(12345L, x + 1, z) >= MarshintineTerrainGen.BOG_WET || MarshintineTerrainGen.bogWetness(12345L, x, z + 1) >= MarshintineTerrainGen.BOG_WET
                    || MarshintineTerrainGen.bogWetness(12345L, x - 1, z) >= MarshintineTerrainGen.BOG_WET || MarshintineTerrainGen.bogWetness(12345L, x, z - 1) >= MarshintineTerrainGen.BOG_WET) linked++;
        }
        check(wc > 0 && linked >= wc * 0.97, "the water forms connected winding channels, not single-cell puddles");
        BiomeProvider.Biome b = BiomeProvider.Biome.PEAT_BOG;
        check(b.waterR < 0.34f && b.waterG < 0.40f && b.grassG < 0.50f, "darker olive bog water and foliage");
    }

    // 4. Floating altar books
    static void books() {
        check(Math.abs(MarshintineAltarBooks.faceYaw(0, 1)) < 0.01 && Math.abs(MarshintineAltarBooks.faceYaw(1, 0) - 90) < 0.01, "books turn their pages toward the viewer");
        float lo = 99, hi = -99;
        for (double t = 0; t < 10; t += 0.05) { float y = MarshintineAltarBooks.bookY(70, t, 5L) - 71; lo = Math.min(lo, y); hi = Math.max(hi, y); }
        check(lo > 0.58f && hi < 0.72f && hi - lo > 0.08f, "the book hovers about 0.65 above the table and bobs");
        check(MarshintineAltarBooks.openTarget(2) == 1f && MarshintineAltarBooks.openTarget(12) < 0.1f && MarshintineAltarBooks.openTarget(6) > 0.3f, "it opens as a player approaches");
        check(MarshintineAltarBooks.approachAngle(170, -170, 5) == 175f && MarshintineAltarBooks.approachAngle(0, 3, 5) == 3f, "it turns the short way round");
    }

    // 5. Cake
    static void cake() {
        float[] full = mesh(new int[][]{{2, 2, 208}}, 2, 2), last = mesh(new int[][]{{2, 2, 214}}, 2, 2);
        check(Math.abs(full[0] - 1 / 16f) < 0.01 && Math.abs(full[3] - 15 / 16f) < 0.01 && Math.abs(full[2] - 1 / 16f) < 0.01, "a whole cake is inset 1/16 from each edge (14/16 wide)");
        check(full[4] > 0.55f && full[4] < 0.7f, "it is half a block tall with berries on top (" + full[4] + ")");
        check(Math.abs(last[3] - last[0] - 2 / 16f) < 0.01 && last[4] <= 0.51f, "the last bite is 2/16 wide");
        float[] box = MarshintineConnectShapes.cakeBox(211);
        check(Math.abs(box[3] - box[0] - 8 / 16f) < 0.001 && box[4] == 0.5f, "each bite takes 2/16");
    }

    // 6. Bed
    static void bed() throws Exception {
        int[] n = MarshintineBlockStates.bedStep(MarshintineBlockStates.bedMeta(0)), e = MarshintineBlockStates.bedStep(MarshintineBlockStates.bedMeta(1));
        check(n[0] == 0 && n[1] == -1 && e[0] == 1 && e[1] == 0, "both halves record the foot-to-head direction");
        check(!MarshintineDayCycle.canSleep(6000) && MarshintineDayCycle.canSleep(18000) && MarshintineDayCycle.canSleep(13000) && !MarshintineDayCycle.canSleep(23500), "beds work only at night");
        double mid = MarshintineDayCycle.sleepTicks(18000, 0.5f);
        check(MarshintineDayCycle.sleepTicks(18000, 0f) == 18000 && mid > 18000 && mid < 24000 && MarshintineDayCycle.sleepTicks(18000, 1f) == 0, "sleep eases the clock forward to sunrise (tick 0)");
        MarshintineGameApp app = bare();
        InfiniteChunkWorld w = V016Test.flatWorld(); set(app, "chunkWorld", w);
        // two beds side by side, both pointing north (-z)
        w.setBlock(4, 65, 4, 29, MarshintineBlockStates.bedMeta(0)); w.setBlock(4, 65, 3, 31, MarshintineBlockStates.bedMeta(0));
        w.setBlock(5, 65, 4, 29, MarshintineBlockStates.bedMeta(0)); w.setBlock(5, 65, 3, 31, MarshintineBlockStates.bedMeta(0));
        int[] p1 = app.bedPartner(4, 65, 4, false, MarshintineBlockStates.bedMeta(0)), p2 = app.bedPartner(5, 65, 3, true, MarshintineBlockStates.bedMeta(0));
        check(p1 != null && p1[0] == 4 && p1[2] == 3 && p2 != null && p2[0] == 5 && p2[2] == 4, "mining either half breaks exactly its own partner, never the bed beside it");
        float[] head = mesh(new int[][]{{2, 2, 29, MarshintineBlockStates.bedMeta(0)}, {2, 1, 31, MarshintineBlockStates.bedMeta(0)}}, 2, 1);
        check(head[4] > 0.6f, "the head end has a pillow");
    }

    // 7. Grates
    static void grates() {
        check(MarshintineConnectShapes.connectsTo(44) && MarshintineConnectShapes.isShaped(44), "iron grates join walls, fences and each other");
        List<float[]> lone = MarshintineConnectShapes.pane(0), run = MarshintineConnectShapes.pane(0b1100);
        boolean thin = true; for (float[] b : run) thin &= Math.min(b[3] - b[0], b[5] - b[2]) <= 2 / 16f + 1e-4;
        check(lone.size() == 3 && run.size() == 1 && thin, "a straight run is one 2/16 pane; a lone grate shows a cross");
        float[] g = mesh(new int[][]{{2, 2, 44}, {3, 2, 44}, {4, 2, 67}}, 3, 2), f = mesh(new int[][]{{2, 2, 44}, {3, 2, 44}, {4, 2, 67}}, 4, 2);
        check(g[2] > 0.4f && g[5] < 0.6f && g[0] < 0.01f && g[3] > 0.99f, "a grate between a grate and a fence is a thin pane spanning both sides");
        check(f[0] < 0.01f, "the fence reaches an arm to the grate");
        float[] gone = mesh(new int[][]{{3, 2, 0}, {4, 2, 67}}, 3, 2);
        check(gone[6] == 0, "a broken grate leaves no strip of mesh behind");
    }

    // 8. Sensor
    static void sensor() {
        float[] day = mesh(new int[][]{{2, 2, 252, 0}}, 2, 2), night = mesh(new int[][]{{2, 2, 252, MarshintineBlockStates.SENSOR_NIGHT}}, 2, 2);
        check(day[4] <= 6 / 16f + 0.005f && night[4] <= 6 / 16f + 0.005f && day[0] < 0.01 && day[3] > 0.99, "the Daylight/Night Sensor is a low 6/16 slab");
        float[] amber = MarshintineMeshBuilder.sensorTint(0), indigo = MarshintineMeshBuilder.sensorTint(MarshintineBlockStates.SENSOR_NIGHT);
        check(amber[0] > amber[2] + 0.5f && indigo[2] > indigo[0] + 0.4f, "warm amber crystal by day, cool indigo by night");
    }

    // 9. Names
    static void names() throws Exception {
        check(MarshintineItemRegistry.get(241).displayName.equals("STONE PRESSURE PLATE"), "block 241 is the STONE PRESSURE PLATE");
        check(BetaMenuSystem.blockFullName(257).equals("WOODEN PRESSURE PLATE") && BetaMenuSystem.blockFullName(294).equals(MarshintineItemRegistry.get(294).displayName),
                "hover names of items above 255 are their own (not the block 256 lower)");
        String data = Files.readString(ROOT.resolve("data/marshintine_blocks.rbis")), ids = Files.readString(ROOT.resolve("IDS.md"));
        check(data.contains("name: \"Stone Pressure Plate\"") && ids.contains("| 241 | Stone Pressure Plate |"), "data and IDS.md agree");
    }

    // 10. Titles
    static void titles() {
        check(MarshintineBaa.CREAM[0] > 0.95f && MarshintineBaa.CREAM[1] > 0.9f && MarshintineBaa.SHADOW[0] < 0.1f, "bright cream title text with a dark shadow");
        check(MarshintineBaa.PANEL[2] > MarshintineBaa.PANEL[1] && MarshintineBaa.PANEL[0] < 0.2f && MarshintineBaa.PANEL[3] > 0.3f && MarshintineBaa.PANEL[3] < 0.8f, "a translucent dark-purple panel behind it");
        float[] p = MarshintineBaa.titlePanel(1280, 144, "PEAT BOG", "A DAMP LOWLAND");
        check(p[0] < 640 - 8 * 9 && p[2] > 640 + 8 * 9 && p[1] < 144 && p[3] > 144 + 30, "the panel frames the title and subtitle");
    }

    // 11. Loot persists by coordinate
    static void loot() throws Exception {
        MarshintineLootEngine.resetPending();
        MarshintineLootEngine.registerLootChest(10, 40, 10, "marshintine:ruined_shrine_chest");
        MarshintineLootEngine.registerLootChest(900, 40, 900, "marshintine:ruined_shrine_chest");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.pendingLoot.putAll(MarshintineLootEngine.PENDING_CHEST_LOOT);
        Path dir = Files.createTempDirectory("polishloot");
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(dir);
        check(back != null && back.pendingLoot.size() == 2 && "marshintine:ruined_shrine_chest".equals(back.pendingLoot.get("900,40,900")), "unopened structure chests are saved with the world (PLOT tag)");
        List<int[]> a1 = MarshintineLootEngine.rollChestLootIfPending(10, 40, 10, 77L);
        check(!a1.isEmpty() && MarshintineLootEngine.PENDING_CHEST_LOOT.containsKey("900,40,900"), "opening one chest leaves every other structure chest full");
        MarshintineLootEngine.registerLootChest(10, 40, 10, "marshintine:ruined_shrine_chest");
        List<int[]> a2 = MarshintineLootEngine.rollChestLootIfPending(10, 40, 10, 77L), b1 = MarshintineLootEngine.rollChestLootIfPending(900, 40, 900, 77L);
        check(Arrays.deepEquals(a1.toArray(new int[0][]), a2.toArray(new int[0][])) && !Arrays.deepEquals(a1.toArray(new int[0][]), b1.toArray(new int[0][])),
                "loot is seeded by world seed and the chest's own coordinates");
        check(MarshintineLootEngine.rollChestLootIfPending(10, 40, 10, 77L).isEmpty(), "a chest rolls its loot once");
        MarshintineLootEngine.resetPending();
    }

    // 12. LAN, seats, swimming, murk
    static void misc() throws Exception {
        LanMultiplayer lan = new LanMultiplayer();
        int port = 39000 + new Random().nextInt(2000);
        lan.startHosting(port);
        boolean hosting = lan.isHosting();
        LanMultiplayer guest = new LanMultiplayer();
        boolean joined = guest.connectTo("127.0.0.1", lan.getActivePort());
        guest.sendPose("tester", 1, 70, 2, 0, 0);
        Thread.sleep(400);
        check(hosting && joined && lan.peers.containsKey("tester"), "Open to LAN starts hosting and accepts a player");
        guest.stop(); lan.stop();
        SlashCommandSystem chat = new SlashCommandSystem();
        Thread[] ts = new Thread[4]; boolean[] err = {false};
        for (int i = 0; i < 4; i++) { ts[i] = new Thread(() -> { try { for (int k = 0; k < 2000; k++) chat.addMessage("line " + k); } catch (Throwable t) { err[0] = true; } }); ts[i].start(); }
        for (Thread t : ts) t.join();
        check(!err[0], "chat lines from network threads can't crash the game");
        check(MarshintineGameApp.SEAT_DROP == 0.48, "riders sit 0.48 lower");
        byte[] stroke = SoundEngine.waterSamples(true, 0.1, 3L), splash = SoundEngine.waterSamples(false, 0.1, 3L);
        int zc = 0; for (int i = 1; i < stroke.length; i++) if ((stroke[i] >= 0) != (stroke[i - 1] >= 0)) zc++;
        double rate = zc / (double) stroke.length;
        check(stroke.length > splash.length && splash.length > 4000 && rate < 0.08, "swimming is a soft, dark swoosh (zero-crossing rate " + String.format("%.3f", rate) + "), not a gritty crunch");
        float[] top = MarshintineAtmosphere.underwaterFog(63, 1f, 200f), deep = MarshintineAtmosphere.underwaterFog(10, 1f, 200f), mid = MarshintineAtmosphere.underwaterFog(40, 1f, 200f);
        check(top[3] > mid[3] && mid[3] > deep[3] && deep[3] * 200 < 9 && top[3] * 200 > 25, "the sea closes in with depth (" + (int) (top[3] * 200) + " -> " + (int) (deep[3] * 200) + " blocks)");
        check(top[2] > mid[2] && mid[2] > deep[2], "and darkens with depth");
    }

    // Standing-stone items (runestone block, cauldron, Cairn Lift, Stew Pot) can be placed
    static void standingStones() throws Exception {
        MarshintineGameApp app = bare();
        MarshintineMachinesGlue mg = new MarshintineMachinesGlue(app);
        boolean all = true;
        for (int m : new int[]{MarshintineBlockStates.STONE_RUNESTONE, MarshintineBlockStates.STONE_CAULDRON, MarshintineBlockStates.STONE_LIFT, MarshintineBlockStates.STONE_POT})
            all &= mg.placeMeta(MarshintineNewBlocks.STANDING_STONE, m, 0, -1, 0, 0, 64, 0) == m;
        check(all, "runestone blocks, cauldrons, Cairn Lifts and Stew Pots place with their own state");
    }

    static MarshintineGameApp bare() throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        return (MarshintineGameApp) ((sun.misc.Unsafe) f.get(null)).allocateInstance(MarshintineGameApp.class);
    }

    static void set(Object o, String name, Object v) throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        sun.misc.Unsafe u = (sun.misc.Unsafe) f.get(null);
        Field t = o.getClass().getDeclaredField(name);
        u.putObject(o, u.objectFieldOffset(t), v);
    }
}
