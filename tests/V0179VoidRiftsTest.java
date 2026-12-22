package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.79: The Void Awakens, part one. Void rifts, Riftlings, rift shards and void scar. */
public class V0179VoidRiftsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    /** A flat grass world at y 80 for the rifts to work in. */
    static class Flat implements MarshintineVoidRifts.World {
        final Set<String> scars = new HashSet<>(); final List<double[]> spawned = new ArrayList<>(); final List<Integer> drops = new ArrayList<>();
        final List<String> said = new ArrayList<>(); int killed = 0;
        public int surfaceY(int x, int z) { return 80; }
        public byte block(int x, int y, int z) { return y <= 80 ? (byte) 1 : 0; }
        public void scar(int x, int y, int z) { scars.add(x + "," + y + "," + z); }
        public void spawn(int kind, double x, double y, double z) { spawned.add(new double[]{kind, x, y, z}); }
        public int alive(int kind) { return spawned.size() - killed; }
        public void drop(int item, double x, double y, double z) { drops.add(item); }
        public void say(String line) { said.add(line); }
    }

    public static void main(String[] a) throws Exception {
        // ---- items and blocks ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 490 && "rift_shard".equals(MarshintineItemRegistry.get(489).key) && "void_scar".equals(MarshintineItemRegistry.get(490).key), "items 489 rift shard and 490 void scar");
        check(MarshintineAtlasExt2.icon16(489) != null && MarshintineAtlasExt2.icon16(490) != null, "both have icons");
        check(MarshintineStates114.dropFor(25, MarshintineVoidRifts.S_VOID_SCAR) == 490 && MarshintineStates114.cubeTile(25, MarshintineVoidRifts.S_VOID_SCAR, 0) != null, "void scar is a block of its own (state 83, tile 154)");
        check(MarshintineVoidRifts.lightAs(MarshintineVoidRifts.S_VOID_SCAR) > 0 && Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java")).contains("MarshintineVoidRifts.lightAs("), "its cracks give a faint light");

        // ---- the Riftling ----
        int k = MarshintineVoidRifts.RIFTLING;
        check(k == 31 && MarshintineMobTuning.kindOf("riftling") == 31 && MarshintineMobTuning.maxHp(31) == 10, "the Riftling is creature 31, 10 health");
        check(MarshintineHostiles.isHostile(31) && MarshintineHostileModels.handles(31), "hostile, with its own model");
        var mob = MarshintineHostiles.create(31, 0, 80, 0, new Random(1));
        check(MarshintineHostiles.damage(mob) == 3 && MarshintineHostiles.deathCause(31).contains("RIFTLING"), "it hits for 3, and you know what killed you");
        check(MarshintineVoidRifts.hunts(10, 1) && !MarshintineVoidRifts.hunts(30, 0) && !MarshintineVoidRifts.hunts(5, 14), "it hunts within 24 blocks");
        check(MarshintineVoidRifts.fades(0.8f) && !MarshintineVoidRifts.fades(0.2f), "and fades at dawn");
        java.util.Set<Integer> tex = new HashSet<>();
        for (int t : new int[]{MarshintineVoidRifts.T_CORE, MarshintineVoidRifts.T_EYE, MarshintineVoidRifts.T_SHARD}) {
            int[] px = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = MarshintineVoidRifts.texel(t, x, y, 0.5);
            tex.add(Arrays.hashCode(px));
        }
        check(tex.size() == 3 && MarshintineVoidRifts.T_SHARD <= 127, "three textures of its own, inside the mob sheet");
        String mobs = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis")), scripts = Files.readString(Path.of("scripts/marshintine_mobs.rbis"));
        check(mobs.contains("marshintine:mobs/riftling") && scripts.contains("game.mob(\"marshintine:riftling\""), "its loot and its entry in the creature data");

        // ---- when rifts may open ----
        check(MarshintineVoidRifts.allowed(true, true, true, true, 2), "a dark night under the open sky");
        check(!MarshintineVoidRifts.allowed(false, true, true, true, 2) && !MarshintineVoidRifts.allowed(true, false, true, true, 2)
                && !MarshintineVoidRifts.allowed(true, true, false, true, 2) && !MarshintineVoidRifts.allowed(true, true, true, false, 2)
                && !MarshintineVoidRifts.allowed(true, true, true, true, 0), "never by day, in the Veil or Hollow, under cover, with spawning off, or on Peaceful");

        // ---- a rift's life ----
        MarshintineVoidRifts.reset();
        Flat w = new Flat(); Random rng = new Random(7);
        int opens = 0; float t = 0;
        for (; t < 3600 && MarshintineVoidRifts.RIFTS.isEmpty(); t += 0.5f) if (MarshintineVoidRifts.tick(0.5f, true, 0, 81, 0, rng, w) != null) opens++;
        check(opens == 1 && MarshintineVoidRifts.RIFTS.size() == 1, "a rift opens in time (" + (int) t + " s of night)");
        var r = MarshintineVoidRifts.RIFTS.get(0);
        double d = Math.hypot(r.x + 0.5, r.z + 0.5);
        check(d >= 19 && d <= 37, "20 to 36 blocks away (" + (int) d + ")");
        check(w.scars.size() >= 5 && w.scars.size() <= 21, "it scars the ground round it (" + w.scars.size() + " blocks)");
        check(!w.said.isEmpty() && w.said.get(0).startsWith("THE AIR TEARS OPEN TO THE "), "you're told which way: " + w.said.get(0));
        int before = w.spawned.size();
        for (float s = 0; s < 60; s += 0.5f) MarshintineVoidRifts.tick(0.5f, true, 0, 81, 0, rng, w);
        check(w.spawned.size() > before && w.spawned.stream().allMatch(s -> s[0] == 31), "Riftlings come through (" + w.spawned.size() + ")");
        check(w.alive(31) <= MarshintineVoidRifts.MAX_ALIVE, "no more than four at once");
        check(MarshintineVoidRifts.RIFTS.size() == 1, "only one rift at a time");
        w.killed = w.spawned.size();   // the player clears them; more come
        for (float s = 0; s < 70; s += 0.5f) MarshintineVoidRifts.tick(0.5f, true, 0, 81, 0, rng, w);
        check(w.spawned.size() <= MarshintineVoidRifts.MAX_SPAWNS && w.spawned.size() >= 5, "six at most from one rift (" + w.spawned.size() + ")");
        check(MarshintineVoidRifts.RIFTS.isEmpty(), "it closes after two minutes");
        long shards = w.drops.stream().filter(i -> i == MarshintineVoidRifts.RIFT_SHARD).count();
        check(shards >= 2 && shards <= 4 && w.said.get(w.said.size() - 1).contains("CLOSES"), "and leaves rift shards behind (" + shards + ")");
        MarshintineVoidRifts.reset(); Flat w2 = new Flat();
        for (float s = 0; s < 3600; s += 0.5f) MarshintineVoidRifts.tick(0.5f, false, 0, 81, 0, rng, w2);
        check(MarshintineVoidRifts.RIFTS.isEmpty() && w2.scars.isEmpty(), "nothing opens while rifts aren't allowed");
        Flat sea = new Flat() { public byte block(int x, int y, int z) { return y <= 80 ? (byte) 6 : 0; } };
        check(MarshintineVoidRifts.openAt(5, 5, rng, sea) == null, "never on water");
        MarshintineVoidRifts.reset();

        // ---- the game hooks ----
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineVoidRifts.tick(dt, ok, px, py, pz, worldRng, riftWorld)") && app.contains("MarshintineParticles.WORLD.rift("), "the game ticks the rifts and draws them");
        check(app.contains("m.kind == MarshintineVoidRifts.RIFTLING && MarshintineVoidRifts.fades(day)"), "Riftlings fade at dawn in the game");
        check(app.contains("lights.add(new MarshintineDynamicLights.Light(r.x + 0.5, r.y + 2.0, r.z + 0.5"), "a rift lights its surroundings");
        String life = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        check(life.contains("MarshintineVoidRifts.reset();") || life.contains("MarshintineVoidRifts.load(w.rifts)"), "rifts don't follow you into another realm");

        System.out.println(fails == 0 ? "ALL V0179 CHECKS PASSED (" + n + ")" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
