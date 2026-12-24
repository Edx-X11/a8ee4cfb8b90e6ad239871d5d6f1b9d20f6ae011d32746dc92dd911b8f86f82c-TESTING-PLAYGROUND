package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.101 Battle Towers: eight-floor towers on the sky isles, their guards, and the Tower Golem. */
public class V01101BattleTowersTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final int HOST = MarshintineStates114.STONE_HOST;
    static final Map<Long, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static long seed;

    static InfiniteChunkWorld.Chunk chunk(int cx, int cz) {
        return CH.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; });
    }
    static int id(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }
    static int meta(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).meta(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }

    public static void main(String[] a) throws Exception {
        seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 156, "new realms generate at version 156 (Battle Towers)");

        List<MarshintineBattleTowers.Tower> towers = MarshintineBattleTowers.towersNear(seed, -3000, -3000, 3000, 3000);
        System.out.println("  towers within 3000 blocks: " + towers.size());
        check(towers.size() >= 20 && towers.size() < 900, "Battle Towers stand on the isles");
        boolean clear = true;
        for (MarshintineBattleTowers.Tower t : towers) {
            if (t.x() == 0 && t.z() == 0) clear = false;
            if (MarshintineEonTemples.temple(t.isle()) != null || MarshintineStarfall.strike(t.isle()) != null) clear = false;
            if (t.base() + MarshintineBattleTowers.HEIGHT >= MarshintineSky.TOP) clear = false;
        }
        check(clear, "never on the home isle, a temple's isle or a struck isle, and never through the ceiling");

        MarshintineBattleTowers.Tower t = towers.get(0);
        for (MarshintineBattleTowers.Tower u : towers) if (Math.hypot(u.x(), u.z()) < Math.hypot(t.x(), t.z())) t = u;
        int x = t.x(), z = t.z(), b = t.base();
        System.out.println("  tower at " + x + ", " + b + ", " + z);
        long t0 = System.nanoTime();
        for (int cx = Math.floorDiv(x - 8, 16); cx <= Math.floorDiv(x + 8, 16); cx++) for (int cz = Math.floorDiv(z - 8, 16); cz <= Math.floorDiv(z + 8, 16); cz++) chunk(cx, cz);
        System.out.printf("  %.1f ms per chunk%n", (System.nanoTime() - t0) / 1e6 / CH.size());

        // walls all the way up, a battlemented top
        boolean walls = true;
        for (int dy = 1; dy < MarshintineBattleTowers.HEIGHT; dy += 2) { if (dy % 7 == 3 || dy % 7 == 4) continue; if (id(x + 7, b + dy, z + 1) != HOST) walls = false; }
        check(walls, "Sky Brick walls rise " + MarshintineBattleTowers.HEIGHT + " blocks");
        int merlons = 0, gaps = 0;
        for (int k = 0; k < 44; k++) { double an = k * Math.PI / 22; int bx = x + (int) Math.round(Math.cos(an) * 7), bz = z + (int) Math.round(Math.sin(an) * 7);
            if (Math.hypot(bx - x, bz - z) < 6.5) continue; if (id(bx, b + MarshintineBattleTowers.HEIGHT + 1, bz) == HOST) merlons++; else gaps++; }
        check(merlons > 4 && gaps > 4, "battlements on the roof (" + merlons + " merlons, " + gaps + " gaps)");
        int slits = 0;
        for (int f = 1; f < 8; f++) for (int[] d : new int[][]{{7, 0}, {-7, 0}, {0, 7}, {0, -7}}) if (id(x + d[0], b + f * 7 + 3, z + d[1]) == 0) slits++;
        check(slits >= 24, "arrow slits on every floor (" + slits + ")");
        int[] dd = MarshintineBattleTowers.doorDir(t);
        check(id(x + dd[0] * 7, b + 1, z + dd[1] * 7) == 0 && id(x + dd[0] * 7, b + 2, z + dd[1] * 7) == 0, "a doorway at the foot");
        int floors = 0;
        for (int f = 0; f <= 8; f++) if (id(x + 1, b + f * 7, z) == HOST || id(x - 1, b + f * 7, z) == HOST) floors++;
        check(floors == 9, "eight floors and a roof deck (" + floors + ")");
        int lamps = 0;
        for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) for (int f = 0; f < 8; f++) if (id(x + dx, b + f * 7 + 5, z + dz) == HOST && meta(x + dx, b + f * 7 + 5, z + dz) == MarshintineSky.S_SUNSHARD_ORE) lamps++;
        check(lamps >= 16, "Sunshard lamps in the walls (" + lamps + ")");

        // the stair: a step for every rise, with headroom, all the way to the roof
        boolean climbable = true;
        for (int f = 0; f < 8; f++) for (int k = 1; k <= 7; k++) {
            double an = MarshintineBattleTowers.stairStart(t, f) + (k - 0.5) * MarshintineBattleTowers.STEP;
            int sx = x + (int) Math.floor(Math.cos(an) * 5.0 + 0.5), sz = z + (int) Math.floor(Math.sin(an) * 5.0 + 0.5);
            int sy = b + f * 7 + k;
            if (id(sx, sy, sz) != HOST) { climbable = false; System.out.println("  no step: floor " + f + " step " + k); }
            if (id(sx, sy + 1, sz) != 0 || id(sx, sy + 2, sz) != 0) { climbable = false; System.out.println("  no headroom: floor " + f + " step " + k); }
        }
        check(climbable, "a spiral stair climbs every floor with headroom over each step");

        // chests
        boolean chests = true, loot = true;
        for (int f = 0; f < 8; f++) {
            int[] c = MarshintineBattleTowers.chest(t, f);
            if (id(c[0], c[1], c[2]) != 14) chests = false;
            String want = f == 7 ? MarshintineBattleTowers.LOOT_TOP : MarshintineBattleTowers.LOOT;
            if (!want.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(c[0] + "," + c[1] + "," + c[2]))) loot = false;
            if (id(c[0], c[1] + 1, c[2]) != 0) chests = false;
        }
        check(chests, "a chest on every floor, with room to open it");
        check(loot, "floor chests roll the tower table, the top one the Golem's hoard");
        String chestsData = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis")), mobsData = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis"));
        check(chestsData.contains("\"" + MarshintineBattleTowers.LOOT + "\"") && chestsData.contains("\"" + MarshintineBattleTowers.LOOT_TOP + "\"") && mobsData.contains("marshintine:mobs/tower_golem"), "the loot tables are in the data pack");

        // the guards
        List<double[]> spawned = new ArrayList<>(); int[] golems = {0};
        MarshintineVoidRifts.World w = new MarshintineVoidRifts.World() {
            public int surfaceY(int xx, int zz) { return 0; }
            public byte block(int xx, int yy, int zz) { return (byte) id(xx, yy, zz); }
            public void scar(int xx, int yy, int zz) { }
            public void spawn(int kind, double xx, double yy, double zz) { spawned.add(new double[]{kind, xx, yy, zz}); if (kind == MarshintineBattleTowers.GOLEM) golems[0]++; }
            public int alive(int kind) { return kind == MarshintineBattleTowers.GOLEM ? golems[0] : 0; }
            public void drop(int item, double xx, double yy, double zz) { }
            public void say(String line) { }
        };
        MarshintineBattleTowers.load(null);
        Random rng = new Random(3);
        String said = MarshintineBattleTowers.tick(1f, true, seed, x + 0.5, b + 1, z + 0.5, rng, w);
        check(said != null && spawned.size() == 2, "stepping inside wakes the ground floor's two guards");
        boolean inside = true; for (double[] s : spawned) if (Math.hypot(s[1] - x - 0.5, s[3] - z - 0.5) > 5 || s[2] != b + 1) inside = false;
        check(inside, "the guards rise inside, on that floor");
        spawned.clear();
        MarshintineBattleTowers.tick(1f, true, seed, x + 0.5, b + 1, z + 0.5, rng, w);
        check(spawned.isEmpty(), "and only once");
        MarshintineBattleTowers.tick(1f, false, seed, x + 0.5, b + 7 * 4 + 1, z + 0.5, rng, w);
        check(spawned.isEmpty(), "nothing wakes in peace, creative or spectator");
        MarshintineBattleTowers.tick(1f, true, seed, x + 0.5, b + 7 * 4 + 1, z + 0.5, rng, w);
        boolean spiders = false; for (double[] s : spawned) spiders |= s[0] == MarshintineHostiles.CRAG_SPIDER;
        check(spawned.size() == 3 && spiders, "higher floors have more guards, Crag Spiders among them");
        spawned.clear();
        said = MarshintineBattleTowers.tick(1f, true, seed, x + 0.5, b + 7 * 7 + 1, z + 0.5, rng, w);
        boolean shard = false; for (double[] s : spawned) shard |= s[0] == MarshintineSkyCreatures.SHARDLING;
        check(golems[0] == 1 && shard && said != null && said.contains("GOLEM"), "the top floor wakes Shardlings and the Tower Golem");
        golems[0] = 0;
        MarshintineBattleTowers.tick(1f, true, seed, x + 0.5, b + 7 * 7 + 1, z + 0.5, rng, w);
        check(golems[0] == 0, "a fled Golem does not come straight back");
        check(MarshintineBattleTowers.golemSlain(seed, x + 0.5, b + 50, z - 2), "the Golem falls in its tower");
        MarshintineBattleTowers.golemCooldown = 0f;
        MarshintineBattleTowers.tick(1f, true, seed, x + 0.5, b + 7 * 7 + 1, z + 0.5, rng, w);
        check(golems[0] == 0, "and stays down");
        int[] saved = MarshintineBattleTowers.save();
        MarshintineBattleTowers.load(null);
        check(MarshintineBattleTowers.mask(t) == 0, "a new realm starts with every tower asleep");
        MarshintineBattleTowers.load(saved);
        check((MarshintineBattleTowers.mask(t) & MarshintineBattleTowers.GOLEM_DOWN) != 0 && (MarshintineBattleTowers.mask(t) & 0x91) == 0x91, "cleared floors and the fallen Golem are saved with the realm");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World(); wd.towers = saved;
        Path tmp = Files.createTempDirectory("towr");
        MarshintinePlayerData.writeWorld(tmp, wd);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(tmp);
        check(back != null && Arrays.equals(back.towers, saved), "world.dat keeps the TOWR record");

        // the Golem
        int G = MarshintineBattleTowers.GOLEM;
        check("tower_golem".equals(MarshintineMobTuning.name(G)) && MarshintineMobTuning.maxHp(G) == 400, "the Tower Golem: kind 39, 400 HP");
        check(MarshintineHostiles.isGuardian(G) && !MarshintineHostiles.isHarmless(G) && MarshintineSkyCreatures.damage(G) == 9, "a guardian that hits for 9");
        check(MarshintineExperience.forMob(G, false) == 120, "and is worth a boss's experience");
        check(MarshintineHostileModels.handles(G), "it has its own model");
        InfiniteChunkWorld world = new InfiniteChunkWorld(); world.init(null); world.dimension = MarshintineSky.SKY;
        int gy = MarshintineSky.topAt(world.seed(), 0, 0) + 1;
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) world.getOrCreateChunk(cx, cz);
        MarshintineGameApp.MobEntity g = MarshintineHostiles.create(G, 0.5, gy + 0.01, 0.5, new Random(2));
        double sx = g.x;
        MarshintinePassiveMobs.pendingPlayerDamage = 0;
        for (int i = 0; i < 40; i++) MarshintineBattleTowers.golemMove(g, world, new Random(i), 6.5, gy, 0.5, true, 0.05f);
        check(g.x > sx + 1, "it walks after you (" + String.format("%.1f", g.x - sx) + " blocks)");
        g.growTimer = 0f;
        for (int i = 0; i < 30; i++) MarshintineBattleTowers.golemMove(g, world, new Random(i), g.x + 3, g.y, 0.5, true, 0.05f);
        check(MarshintinePassiveMobs.pendingPlayerDamage >= MarshintineBattleTowers.STOMP_HIT, "and stamps when you are near (" + MarshintinePassiveMobs.pendingPlayerDamage + " damage)");

        // older realms
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 155; MarshintineTerrainGen.active = old;
        InfiniteChunkWorld.Chunk o = new InfiniteChunkWorld.Chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
        MarshintineSky.generate(o, seed);
        check((o.get(Math.floorMod(x, 16), b + 20, Math.floorMod(z, 16)) & 0xFF) == 0, "realms from before 0.1.101 keep their sky as it was");
        MarshintineTerrainGen.active = st;

        System.out.println(fails == 0 ? "ALL " + n + " BATTLE TOWER CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
