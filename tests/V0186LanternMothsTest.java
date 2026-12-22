package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.86: The Depths Awaken, part five. Lantern Moths, glimmer dust and the Moth Jar. */
public class V0186LanternMothsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static class Flat implements MarshintineVoidRifts.World {
        int alive = 0; double sx, sy, sz;
        public int surfaceY(int x, int z) { return -1; }
        public byte block(int x, int y, int z) { return 0; }
        public void scar(int x, int y, int z) { }
        public void spawn(int kind, double x, double y, double z) { if (kind == 34) { alive++; sx = x; sy = y; sz = z; } }
        public int alive(int kind) { return kind == 34 ? alive : 0; }
        public void drop(int item, double x, double y, double z) { }
        public void say(String line) { }
    }

    public static void main(String[] a) throws Exception {
        int k = MarshintineLanternMoths.MOTH;
        check(k == 34 && MarshintineMobTuning.kindOf("lantern_moth") == 34 && MarshintineMobTuning.maxHp(34) == 4, "the Lantern Moth is creature 34, 4 health");
        var mob = MarshintineHostiles.create(34, 0, -850, 0, new Random(1));
        check(MarshintineHostiles.damage(mob) == 0 && MarshintineHostileModels.handles(34), "harmless, with its own model");
        check(MarshintineLanternMoths.hunts(10, 2, true) && !MarshintineLanternMoths.hunts(10, 2, false) && !MarshintineLanternMoths.hunts(20, 0, true), "it follows only a rootheart, within 16 blocks");
        check((MarshintineLanternMoths.texel(124, 3, 3, 0.5) >>> 24) == 255 && (MarshintineLanternMoths.texel(125, 8, 6, 0.5) >>> 24) == 255, "mob sheet tiles 124..125 are painted");
        String mobs = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis")), scripts = Files.readString(Path.of("scripts/marshintine_mobs.rbis"));
        check(mobs.contains("marshintine:mobs/lantern_moth") && scripts.contains("game.mob(\"marshintine:lantern_moth\""), "its loot and its creature entry");
        check(MarshintineLanternMoths.allowed(MarshintineOldKeeps.HOLLOW, true, true) && !MarshintineLanternMoths.allowed(0, true, true) && !MarshintineLanternMoths.allowed(MarshintineOldKeeps.HOLLOW, false, true), "only in the Hollow, in realms with roots (peaceful too)");

        long seed = 20261220L;
        var s151 = MarshintineWorldgenSettings.defaults(); s151.genVersion = 151; MarshintineTerrainGen.active = s151;
        var sp = MarshintineAbyss.of(seed, 0, -1);
        double[] h0 = MarshintineAbyss.heart(MarshintineAbyss.roots(seed, sp)[0]);
        double[] near = MarshintineLanternMoths.nearestHeart(seed, h0[0] + 5, h0[1] + 2, h0[2]);
        check(near != null && Math.abs(near[0] - h0[0]) < 1e-9 && MarshintineLanternMoths.nearestHeart(seed, h0[0], -700, h0[2]) == null, "it finds the rootheart you're near, and none far away");
        Random rng = new Random(9); boolean ring = true;
        for (int i = 0; i < 100; i++) { double[] p = MarshintineLanternMoths.spawnPoint(h0, rng); double d = Math.hypot(p[0] - h0[0], p[2] - h0[2]); ring &= d > MarshintineAbyss.HEART_R + 1.4 && d < MarshintineAbyss.HEART_R + 4.1 && Math.abs(p[1] - h0[1]) < 3; }
        check(ring, "moths come out in the air just beside the heart");
        Flat w = new Flat();
        for (int t = 0; t < 100; t++) MarshintineLanternMoths.tick(1f, true, seed, h0[0] + 5, h0[1], h0[2], rng, w);
        check(w.alive == 6, "six at most (" + w.alive + ")");
        Flat w2 = new Flat();
        for (int t = 0; t < 100; t++) MarshintineLanternMoths.tick(1f, true, seed, h0[0], -700, h0[2], rng, w2);
        check(w2.alive == 0, "none away from the roothearts");

        var air = new InfiniteChunkWorld();
        for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) air.chunks.put(InfiniteChunkWorld.key(cx, cz), new InfiniteChunkWorld.Chunk(cx, cz));
        var m = MarshintineHostiles.create(34, 0, -850, 0, new Random(2));
        double far = 0;
        for (int i = 0; i < 600; i++) { MarshintineLanternMoths.move(m, air, rng, 60, -850, 60, false, 0.05f); far = Math.max(far, Math.hypot(m.x, m.z)); }
        check(far > 1 && far < 5, "left alone, it flutters in small loops near home (" + String.format("%.1f", far) + ")");
        for (int i = 0; i < 300; i++) MarshintineLanternMoths.move(m, air, rng, 20, -850, 20, true, 0.05f);
        double d = Math.hypot(m.x - 20, m.z - 20);
        check(d > 0.8 && d < 2.5, "shown a rootheart, it drifts after you and hovers close (" + String.format("%.1f", d) + ")");

        // ---- items and the jar ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 509 && "glimmer_dust".equals(MarshintineItemRegistry.get(508).key) && "moth_jar".equals(MarshintineItemRegistry.get(509).key) && MarshintineItemRegistry.get(509).placeMeta == 88, "508 glimmer dust, 509 Moth Jar (state 88)");
        int H = MarshintineStates114.STONE_HOST;
        check(MarshintineStates114.cubeTile(H, 88, 0) != null && MarshintineStates114.cubeTile(H, 88, 3) != null && MarshintineStates114.dropFor(H, 88) == 509 && MarshintineLanternMoths.lightAs(88) == MarshintineGameApp.CRYSTAL_LAMP && MarshintineTools121.requiredTier(H, 88) == 0, "the jar has a lid and glass sides, lights like a crystal lamp, and comes back by hand");
        check(MarshintineAtlasExt2.icon16(508) != null && MarshintineAtlasExt2.icon16(509) != null, "both have icons");
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int G = 508, C = MarshintineGameApp.CLEAR_GLASS;
        int[] o = (int[]) mbr.invoke(null, (Object) new int[]{0, G, 0, G, C, G, 0, G, 0});
        check(o != null && o[0] == 509, "the jar crafts: dust on the sides of clear glass");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")), ids = Files.readString(Path.of("IDS.md"));
        check(app.contains("MarshintineLanternMoths.heartHeld = ") && app.contains("MarshintineLanternMoths.tick(dt, moths"), "the game spawns them and tells them about held roothearts");
        check(ids.contains("| 508 | glimmer_dust |") && ids.contains("| 509 | moth_jar |"), "listed in IDS.md");
        System.out.println(fails == 0 ? "ALL " + n + " V0186 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
