package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.88: The Depths Awaken, part seven. The Rootmother and the Heartseed. */
public class V0188RootmotherTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        int k = MarshintineRootmother.MOTHER;
        check(k == 35 && MarshintineMobTuning.kindOf("rootmother") == 35 && MarshintineMobTuning.maxHp(35) == 300, "the Rootmother is creature 35, 300 health");
        var mob = MarshintineHostiles.create(35, 0, -840, 0, new Random(1));
        check(MarshintineHostiles.isHostile(35) && MarshintineHostileModels.handles(35) && MarshintineHostiles.damage(mob) == 8 && MarshintineHostiles.deathCause(35).contains("ROOTMOTHER"), "hostile, its own model, 8 a hit");
        check((MarshintineRootmother.texel(126, 3, 3, 0.5) >>> 24) == 255 && (MarshintineRootmother.texel(127, 3, 3, 0.5) >>> 24) == 255, "mob sheet tiles 126..127 (the last two) are painted");
        String mobs = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis")), scripts = Files.readString(Path.of("scripts/marshintine_mobs.rbis")), glue = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        check(mobs.contains("marshintine:mobs/rootmother") && mobs.contains("marshintine:heartseed") && scripts.contains("game.mob(\"marshintine:rootmother\"") && glue.contains("\"THE ROOTMOTHER\""), "its loot (with the Heartseed), creature entry and boss bar");

        // ---- waking ----
        long seed = 20261220L;
        var s151 = MarshintineWorldgenSettings.defaults(); s151.genVersion = 151; MarshintineTerrainGen.active = s151;
        MarshintineRootmother.reset();
        List<double[]> hearts = new ArrayList<>();
        for (int gx = -3; gx <= 3 && hearts.size() < 12; gx++) for (int gz = -3; gz <= 3 && hearts.size() < 12; gz++) {
            var s = MarshintineAbyss.of(seed, gx, gz); if (s == null) continue;
            for (var r : MarshintineAbyss.roots(seed, s)) hearts.add(MarshintineAbyss.heart(r));
        }
        check(hearts.size() >= 10, "enough roothearts to test with (" + hearts.size() + ")");
        double[] h0 = hearts.get(0);
        for (int i = 0; i < 20; i++) MarshintineRootmother.heartBroken(seed, (int) Math.floor(h0[0]) + (i % 2), (int) Math.floor(h0[1]), (int) Math.floor(h0[2]), 0);
        check(MarshintineRootmother.broken() == 1, "breaking many blocks of one heart counts it once");
        double[] rise = null;
        for (int i = 1; i < 8; i++) rise = MarshintineRootmother.heartBroken(seed, (int) Math.floor(hearts.get(i)[0]), (int) Math.floor(hearts.get(i)[1]), (int) Math.floor(hearts.get(i)[2]), 0);
        check(MarshintineRootmother.broken() == 8 && rise == null, "eight hearts: the roots stir, but nothing yet");
        double[] h8 = hearts.get(8);
        check(MarshintineRootmother.heartBroken(seed, (int) Math.floor(h8[0]), (int) Math.floor(h8[1]), (int) Math.floor(h8[2]), 1) == null, "not while one is already about");
        double[] h9 = hearts.get(9);
        rise = MarshintineRootmother.heartBroken(seed, (int) Math.floor(h9[0]), (int) Math.floor(h9[1]), (int) Math.floor(h9[2]), 0);
        check(rise != null && rise[1] < h9[1] - 4 && Math.abs(rise[0] - h9[0]) < 1e-9, "the next heart wakes it, rising from below that heart");
        MarshintineRootmother.slain();
        check(MarshintineRootmother.motherDown() && MarshintineRootmother.heartBroken(seed, (int) Math.floor(hearts.get(10)[0]), (int) Math.floor(hearts.get(10)[1]), (int) Math.floor(hearts.get(10)[2]), 0) == null, "once it has fallen it stays down");
        int[] sv = MarshintineRootmother.save();
        MarshintineRootmother.reset();
        MarshintineRootmother.load(sv);
        check(MarshintineRootmother.motherDown() && MarshintineRootmother.broken() == sv[0], "saved and loaded with the realm");
        Path dir = Files.createTempDirectory("v188");
        var wd = new MarshintinePlayerData.World(); wd.deep = new int[]{9, 1};
        MarshintinePlayerData.writeWorld(dir, wd);
        var back = MarshintinePlayerData.readWorld(dir);
        check(back != null && back.deep != null && back.deep[0] == 9 && back.deep[1] == 1, "through a real world.dat (DEEP tag)");
        MarshintineRootmother.reset();
        check(!MarshintineRootmother.motherDown() && MarshintineRootmother.broken() == 0, "a new realm starts from nothing");

        // ---- feeding ----
        var sp = MarshintineAbyss.of(seed, 0, -1);
        double[] hh = MarshintineAbyss.heart(MarshintineAbyss.roots(seed, sp)[0]);
        check(MarshintineRootmother.feedingHeart(seed, hh[0] + 6, hh[1], hh[2], (c, m) -> true) != null, "it feeds on a heart within fourteen blocks");
        check(MarshintineRootmother.feedingHeart(seed, hh[0] + 6, hh[1], hh[2], (c, m) -> false) == null, "not on a heart that's been cut away");
        check(MarshintineRootmother.feedingHeart(seed, hh[0], hh[1] + 40, hh[2], (c, m) -> true) == null, "nor from far off");
        String src = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineRootmother.java"));
        check(src.contains("m.hp + FEED_HEAL") && src.contains("SUMMONS.add") && src.contains("m.name = \"THE ROOTMOTHER\""), "it heals by feeding, summons Gloomrays and is named");

        // ---- the Heartseed ----
        check("heartseed".equals(MarshintineItemRegistry.get(515).key) && MarshintineItemRegistry.get(515).maxStack == 1 && MarshintineAtlasExt2.icon16(515) != null, "515 the Heartseed, one to a slot, with an icon");
        int healed = 0; for (int i = 0; i < 400; i++) healed += MarshintineRootmother.seedRegen(0.05f, true, true);
        check(healed >= 4 && healed <= 5, "carried while hurt, it heals a point every four seconds (" + healed + " in 20 s)");
        int none = 0; for (int i = 0; i < 400; i++) none += MarshintineRootmother.seedRegen(0.05f, true, false) + MarshintineRootmother.seedRegen(0.05f, false, true);
        check(none == 0, "not when you're whole, nor when you don't carry it");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("rootheartBroken(targetBlock)") && app.contains("MarshintineRootmother.slain()") && app.contains("MarshintineRootmother.seedRegen(dt, seed,") && app.contains("MarshintineRootmother.SUMMONS"), "the game wakes it, knows when it falls, heals with the seed and spawns its Gloomrays");
        check(Files.readString(Path.of("IDS.md")).contains("| 515 | heartseed |"), "listed in IDS.md");
        System.out.println(fails == 0 ? "ALL " + n + " V0188 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
