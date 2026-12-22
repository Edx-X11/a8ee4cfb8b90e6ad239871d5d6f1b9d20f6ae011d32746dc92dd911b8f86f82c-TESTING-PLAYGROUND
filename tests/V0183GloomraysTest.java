package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.83: The Depths Awaken, part two. Gloomrays, gloom membrane and the Abyss Lantern. */
public class V0183GloomraysTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static class Flat implements MarshintineVoidRifts.World {
        int spawned = 0; double sx, sy, sz; int alive = 0;
        public int surfaceY(int x, int z) { return -1; }
        public byte block(int x, int y, int z) { return 0; }
        public void scar(int x, int y, int z) { }
        public void spawn(int kind, double x, double y, double z) { if (kind == 33) { spawned++; alive++; sx = x; sy = y; sz = z; } }
        public int alive(int kind) { return kind == 33 ? alive : 0; }
        public void drop(int item, double x, double y, double z) { }
        public void say(String line) { }
    }

    public static void main(String[] a) throws Exception {
        int k = MarshintineGloomrays.GLOOMRAY;
        check(k == 33 && MarshintineMobTuning.kindOf("gloomray") == 33 && MarshintineMobTuning.maxHp(33) == 16, "the Gloomray is creature 33, 16 health");
        check(MarshintineHostiles.isHostile(33) && MarshintineHostileModels.handles(33), "hostile, with its own model");
        var mob = MarshintineHostiles.create(33, 0, -500, 0, new Random(2));
        check(MarshintineHostiles.damage(mob) == 4 && MarshintineHostiles.deathCause(33).contains("GLOOMRAY"), "it strikes for 4");
        check(MarshintineGloomrays.hunts(20, 3, false) && !MarshintineGloomrays.hunts(25, 0, false) && !MarshintineGloomrays.hunts(5, 0, true), "it swoops within 22 blocks, never at a lantern-bearer");
        boolean tex = true; for (int t = 121; t <= 123; t++) tex &= (MarshintineGloomrays.texel(t, 7, 7, 0.5) >>> 24) == 255;
        check(tex, "mob sheet tiles 121..123 are painted");
        String mobs = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis")), scripts = Files.readString(Path.of("scripts/marshintine_mobs.rbis"));
        check(mobs.contains("marshintine:mobs/gloomray") && scripts.contains("game.mob(\"marshintine:gloomray\""), "its loot and its creature entry");

        // ---- where ----
        check(MarshintineGloomrays.allowed(MarshintineOldKeeps.HOLLOW, -500, true, true, 2), "deep in the Hollow by the spires");
        check(!MarshintineGloomrays.allowed(MarshintineOldKeeps.HOLLOW, -300, true, true, 2) && !MarshintineGloomrays.allowed(0, -500, true, true, 2) && !MarshintineGloomrays.allowed(MarshintineOldKeeps.HOLLOW, -500, false, true, 2) && !MarshintineGloomrays.allowed(MarshintineOldKeeps.HOLLOW, -500, true, true, 0), "not in the Underhangs, the Old Valley, an older realm or on peaceful");
        long seed = 20261220L;
        MarshintineAbyss.Spire s = MarshintineAbyss.of(seed, 0, -1);
        check(s != null && s.equals(MarshintineGloomrays.nearest(seed, s.x() + 30, s.z())) && !s.equals(MarshintineGloomrays.nearest(seed, s.x() + 200, s.z() + 200)), "it finds the spire you're near");
        Random rng = new Random(5); int good = 0;
        for (int i = 0; i < 200; i++) {
            double[] p = MarshintineGloomrays.spawnPoint(s, -560, rng);
            if (p == null) continue;
            int up = (int) Math.floor(p[1]) - MarshintineAbyss.BASE_Y; double[] sl = MarshintineAbyss.slice(s, up);
            double d = Math.hypot(p[0] - s.x() - sl[1], p[2] - s.z() - sl[2]);
            if (d >= sl[0] + 5.9 && d <= sl[0] + 14.1 && Math.abs(p[1] - -560) <= 11) good++; else check(false, "a spawn point off its ring: " + Arrays.toString(p));
        }
        check(good > 150, "they come out of the air in a ring beside the spire, near your height (" + good + ")");
        check(MarshintineGloomrays.spawnPoint(s, -100, rng) == null, "never above the spire");
        var s149 = MarshintineWorldgenSettings.defaults(); s149.genVersion = 149; MarshintineTerrainGen.active = s149;
        Flat w = new Flat();
        for (int t = 0; t < 100; t++) MarshintineGloomrays.tick(1f, true, seed, s.x() + 25, -560, s.z(), rng, w);
        check(w.spawned == 4 && w.alive == 4, "four at most (" + w.spawned + ")");
        Flat w2 = new Flat();
        for (int t = 0; t < 100; t++) MarshintineGloomrays.tick(1f, false, seed, s.x() + 25, -560, s.z(), rng, w2);
        check(w2.spawned == 0, "none where they're not allowed");

        // ---- how they fly (in an empty world) ----
        var empty = new InfiniteChunkWorld();
        for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) empty.chunks.put(InfiniteChunkWorld.key(cx, cz), new InfiniteChunkWorld.Chunk(cx, cz));   // open air
        var g = MarshintineHostiles.create(33, 0, -500, 0, new Random(3));
        Random r2 = new Random(4);
        double minR = 1e9, maxR = 0;
        for (int i = 0; i < 400; i++) { MarshintineGloomrays.move(g, empty, r2, 100, -500, 100, false, 0.05f); if (i > 100) { double rr = Math.hypot(g.x - g.targetX, g.z - g.targetZ); minR = Math.min(minR, rr); maxR = Math.max(maxR, rr); } }
        check(minR > 6 && maxR < 12 && Math.abs(g.y - -500) < 4, "unhunting, it wheels in a circle (" + String.format("%.1f..%.1f", minR, maxR) + ")");
        double before = Math.hypot(g.x - 20, g.z - 20);
        for (int i = 0; i < 20; i++) MarshintineGloomrays.move(g, empty, r2, 20, -500, 20, true, 0.05f);
        check(Math.hypot(g.x - 20, g.z - 20) < before - 5, "hunting, it swoops at you fast");
        g.stateTimer = 3f; double y0 = g.y;
        for (int i = 0; i < 20; i++) MarshintineGloomrays.move(g, empty, r2, g.x, g.y - 6, g.z, true, 0.05f);
        check(g.y >= y0 - 0.5, "after a pass it climbs away rather than diving again");

        // ---- items ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 505 && "gloom_membrane".equals(MarshintineItemRegistry.get(504).key) && "abyss_lantern".equals(MarshintineItemRegistry.get(505).key), "504 gloom membrane, 505 Abyss Lantern");
        check(MarshintineAtlasExt2.icon16(504) != null && MarshintineAtlasExt2.icon16(505) != null, "both have icons");
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int M = 504, A = 498;
        int[] o = (int[]) mbr.invoke(null, (Object) new int[]{0, M, 0, M, A, M, 0, M, 0});
        int[] bad = (int[]) mbr.invoke(null, (Object) new int[]{M, 0, M, 0, A, 0, M, 0, M});
        check(o != null && o[0] == 505 && (bad == null || bad[0] != 505), "the lantern crafts membrane-on-the-sides, and only so");
        int[] hl = MarshintineHollowBelow.heldLight(505), nero = MarshintineHollowBelow.heldLight(MarshintineNeroStone.NEROSTONE);
        check(hl != null && hl[0] > nero[0] && hl[1] > nero[1], "it is the brightest light you can carry");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineGloomrays.lanternHeld = (menu.invIds[selectedSlot] & 0xFFFF) == MarshintineGloomrays.ABYSS_LANTERN") && app.contains("MarshintineGloomrays.tick(dt, ok, chunkWorld.seed()"), "the game spawns them and knows when you hold the lantern");
        String ids = Files.readString(Path.of("IDS.md"));
        check(ids.contains("| 504 | gloom_membrane |") && ids.contains("| 505 | abyss_lantern |"), "listed in IDS.md");

        System.out.println(fails == 0 ? "ALL " + n + " V0183 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
