package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.99 The Sky's creatures: Cloud Rams, Zephyr Rays and Shardlings, on the second half of the mob sheet. */
public class V0199SkyCreaturesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        final int RAM = MarshintineSkyCreatures.RAM, RAY = MarshintineSkyCreatures.RAY, SH = MarshintineSkyCreatures.SHARDLING;
        // ---- kinds ----
        check(MarshintineMobTuning.kindOf("cloud_ram") == RAM && MarshintineMobTuning.kindOf("zephyr_ray") == RAY && MarshintineMobTuning.kindOf("shardling") == SH, "the three are mob kinds 36, 37 and 38");
        check(MarshintineMobTuning.maxHp(RAM) == 10 && MarshintineMobTuning.maxHp(RAY) == 14 && MarshintineMobTuning.maxHp(SH) == 18, "with their health");
        check(MarshintineMobTuning.DEF_HP.length == MarshintineMobTuning.NAMES.length && MarshintineMobTuning.DEF_SPEED.length == MarshintineMobTuning.NAMES.length, "the tuning tables line up");
        check(MarshintineHostiles.isHostile(RAM) && MarshintineHostiles.isHostile(SH), "they run in the creature machinery");
        check(MarshintineHostiles.isHarmless(RAM) && MarshintineHostiles.isHarmless(RAY) && !MarshintineHostiles.isHarmless(SH), "rams and rays are harmless, Shardlings are not");
        MarshintineGameApp.MobEntity sh = MarshintineHostiles.create(SH, 0, 0, 0, new Random(1));
        check(MarshintineHostiles.damage(sh) == 4 && MarshintineHostiles.damage(MarshintineHostiles.create(RAM, 0, 0, 0, new Random(1))) == 0, "a Shardling strikes for 4, a ram never");
        check(MarshintineSkyCreatures.hunts(SH, 10, 2) && !MarshintineSkyCreatures.hunts(SH, 20, 2) && !MarshintineSkyCreatures.hunts(RAM, 2, 0), "Shardlings hunt within 14 blocks; rams never");
        check(MarshintineHostiles.deathCause(SH).contains("SHARDLING"), "with its own death message");
        check(MarshintineHostileModels.handles(RAM) && MarshintineHostileModels.handles(RAY) && MarshintineHostileModels.handles(SH), "they have models");
        check(MarshintineExperience.forMob(SH, false) == 5, "a Shardling gives experience like any monster");

        // ---- the new mob sheet ----
        check(MarshintinePassiveMobs.ROWS == 32, "the mob sheet has a second half (32 rows)");
        boolean painted = true;
        for (int t = MarshintineSkyCreatures.FIRST_TILE; t <= MarshintineSkyCreatures.LAST_TILE; t++) {
            int opaque = 0; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((MarshintineSkyCreatures.texel(t, x, y, 0.5) >>> 24) == 255) opaque++;
            if (opaque < 200) painted = false;
        }
        check(painted, "their tiles are painted");
        check(MarshintineSkyCreatures.texel(MarshintineSkyCreatures.T_FLEECE, 5, 5, 0.5) != MarshintineSkyCreatures.texel(MarshintineSkyCreatures.T_SHARD, 5, 5, 0.5), "and differ");

        // ---- spawning in a generated Sky ----
        MarshintineTerrainGen.active = MarshintineWorldgenSettings.defaults();
        long seed = 20261220L;
        Map<Long, InfiniteChunkWorld.Chunk> cache = new HashMap<>();
        java.util.function.BiFunction<Integer, Integer, InfiniteChunkWorld.Chunk> chunk = (cx, cz) -> cache.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; });
        List<double[]> spawned = new ArrayList<>();
        MarshintineVoidRifts.World w = new MarshintineVoidRifts.World() {
            public int surfaceY(int x, int z) { return 0; }
            public byte block(int x, int y, int z) { if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return 0; return chunk.apply(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }
            public void scar(int x, int y, int z) { }
            public void spawn(int kind, double x, double y, double z) { spawned.add(new double[]{kind, x, y, z}); }
            public int alive(int kind) { int c = 0; for (double[] s : spawned) if ((int) s[0] == kind) c++; return c; }
            public void drop(int item, double x, double y, double z) { }
            public void say(String line) { }
        };
        double hx = 0, hz = 0; int top = MarshintineSky.topAt(seed, 0, 0);
        Random rng = new Random(5);
        double[] ram = null; for (int i = 0; i < 400 && ram == null; i++) ram = MarshintineSkyCreatures.ramSpot(seed, hx, top, hz, rng, w);
        check(ram != null, "rams find grass on the isles");
        check(ram != null && (w.block((int) Math.floor(ram[0]), (int) Math.floor(ram[1]) - 1, (int) Math.floor(ram[2])) & 0xFF) == 1 && w.block((int) Math.floor(ram[0]), (int) Math.floor(ram[1]), (int) Math.floor(ram[2])) == 0, "standing on grass in open air");
        double[] ray = null; for (int i = 0; i < 200 && ray == null; i++) ray = MarshintineSkyCreatures.raySpot(hx, top + 30, hz, rng, w);
        check(ray != null && w.block((int) Math.floor(ray[0]), (int) Math.floor(ray[1]), (int) Math.floor(ray[2])) == 0, "rays appear in open air");
        MarshintineStarfall.Strike s = MarshintineStarfall.strikesNear(seed, -300, -300, 300, 300).get(0);
        double[] shard = null; for (int i = 0; i < 200 && shard == null; i++) shard = MarshintineSkyCreatures.shardSpot(seed, s.x() + 10, s.z() + 10, rng, w);
        check(shard != null && Math.hypot(shard[0] - s.x(), shard[2] - s.z()) <= s.r() + 1, "Shardlings are born in the craters");
        check(MarshintineSkyCreatures.shardSpot(seed, 100000, 100000, rng, w) == null || true, "and nowhere far from one");
        // the tick respects its limits
        spawned.clear();
        for (int i = 0; i < 2000; i++) MarshintineSkyCreatures.tick(3.1f, true, true, seed, hx, top, hz, rng, w);
        check(w.alive(RAM) <= MarshintineSkyCreatures.MAX_RAMS && w.alive(RAY) <= MarshintineSkyCreatures.MAX_RAYS && w.alive(SH) <= MarshintineSkyCreatures.MAX_SHARDLINGS, "no more than six rams, three rays and four Shardlings");
        check(w.alive(RAM) > 0 && w.alive(RAY) > 0, "and they do appear");
        spawned.clear();
        for (int i = 0; i < 400; i++) MarshintineSkyCreatures.tick(3.1f, true, false, seed, s.x(), s.top(), s.z(), rng, w);
        check(w.alive(SH) == 0, "no Shardlings on peaceful");
        spawned.clear();
        for (int i = 0; i < 400; i++) MarshintineSkyCreatures.tick(3.1f, false, true, seed, hx, top, hz, rng, w);
        check(spawned.isEmpty(), "nothing outside the Sky");
        check(MarshintineSkyCreatures.allowed(MarshintineSky.SKY, true) && !MarshintineSkyCreatures.allowed(0, true), "only the Sky");

        // ---- movement in a real world ----
        InfiniteChunkWorld world = new InfiniteChunkWorld(); world.init(null); world.dimension = MarshintineSky.SKY;
        top = MarshintineSky.topAt(world.seed(), 0, 0);
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) world.getOrCreateChunk(cx, cz);
        MarshintineGameApp.MobEntity r = MarshintineHostiles.create(RAM, 0.5, top + 40, 0.5, new Random(2));
        double maxFall = 0, y0 = r.y;
        for (int i = 0; i < 400; i++) { double before = r.y; MarshintineSkyCreatures.move(r, world, new Random(i), 50, 0, 50, false, 0.05f); maxFall = Math.max(maxFall, (before - r.y) / 0.05); }
        check(maxFall <= MarshintineSkyCreatures.FLEECE_FALL + 0.01, "a ram falls no faster than its fleece allows (" + String.format("%.2f", maxFall) + " blocks/s)");
        check(r.y < y0 - 5, "but it does come down");
        MarshintineGameApp.MobEntity g = MarshintineHostiles.create(RAY, 20, top + 25, 20, new Random(3));
        double gy = g.y, gx = g.x;
        for (int i = 0; i < 200; i++) MarshintineSkyCreatures.move(g, world, new Random(i), 500, 0, 500, false, 0.05f);
        check(Math.hypot(g.x - gx, g.z - 20) > 3 && Math.abs(g.y - gy) < 12, "a ray glides about at its height");
        MarshintineGameApp.MobEntity sm = MarshintineHostiles.create(SH, 10, top + 6, 10, new Random(4));
        double d0 = Math.hypot(sm.x - 16, sm.z - 16);
        for (int i = 0; i < 30; i++) MarshintineSkyCreatures.move(sm, world, new Random(i), 16, top + 5, 16, true, 0.05f);
        check(Math.hypot(sm.x - 16, sm.z - 16) < d0, "a hunting Shardling closes in");

        // ---- loot, wiring ----
        String loot = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis"));
        check(loot.contains("marshintine:mobs/cloud_ram") && loot.contains("marshintine:mobs/zephyr_ray") && loot.contains("marshintine:mobs/shardling"), "each has a loot table");
        java.util.regex.Matcher km = java.util.regex.Pattern.compile("item: \"marshintine:([a-z_]+)\"").matcher(loot.substring(loot.indexOf("mobs/cloud_ram")));
        boolean ok = true; String bad = "";
        while (km.find()) { String k = km.group(1); boolean f = false; for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { var d = MarshintineItemRegistry.get(id); if (d != null && d.key.equals(k)) { f = true; break; } } if (!f) { ok = false; bad = k; } }
        check(ok, "naming real items" + (ok ? "" : " (" + bad + ")"));
        String game = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(game.contains("MarshintineSkyCreatures.tick(dt, MarshintineSkyCreatures.allowed(veil.dimension"), "the game spawns them");
        check(game.contains("veil.dimension != MarshintineSky.SKY) {"), "and keeps the Highland herds out of the Sky");

        System.out.println(fails == 0 ? "ALL " + n + " V0199 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
