package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.98 Temples of Eon: marble temples on the Sky's big isles, their blocks, recipes and treasure. */
public class V0198TemplesOfEonTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final int HOST = MarshintineStates114.STONE_HOST;

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 154, "new realms generate at version 154 (temples)");

        // ---- where ----
        int big = 0, temples = 0; boolean onStruck = false, onPeak = false;
        for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, -4000, -4000, 4000, 4000)) {
            MarshintineEonTemples.Temple t = MarshintineEonTemples.temple(i);
            if (i.r() >= 22 && i.peak() == 0) big++;
            if (t != null) { temples++; if (MarshintineStarfall.strike(i) != null) onStruck = true; if (i.peak() > 0) onPeak = true; }
        }
        System.out.println("  temples: " + temples + " on " + big + " big isles");
        check(temples > 20 && temples < big / 5, "temples stand on a few of the big isles");
        check(!onStruck && !onPeak, "never on a star-struck isle or a mountain");
        check(MarshintineEonTemples.temple(MarshintineSky.isle(seed, 0, 0, 7)) == null, "nor the home isle");

        // ---- the plan ----
        MarshintineEonTemples.Temple t = MarshintineEonTemples.templesNear(seed, -900, -900, 900, 900).get(0);
        List<int[]> bl = MarshintineEonTemples.blocks(t);
        int gold = 0, pillars = 0, mosaic = 0, chests = 0, quantum = 0;
        for (int[] b : bl) {
            if (b[3] == 14) chests++;
            if (b[3] == HOST && b[4] == MarshintineEonTemples.S_GOLD_BLOCK) gold++;
            if (b[3] == HOST && b[4] == MarshintineEonTemples.S_PILLAR) pillars++;
            if (b[3] == HOST && b[4] == MarshintineEonTemples.S_MOSAIC) mosaic++;
            if (b[3] == HOST && b[4] == MarshintineStarfall.S_QUANTUM_ORE) quantum++;
        }
        check(chests == 2, "two treasure chests");
        check(gold >= 7, "Astral Gold on the corners and the altar (" + gold + ")");
        check(pillars > 100, "a colonnade of pillars (" + pillars + ")");
        check(mosaic > 40, "a mosaic floor (" + mosaic + ")");
        check(quantum == 4, "glowing stones in the sanctum wall");

        // ---- generated ----
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(Math.floorDiv(t.x(), 16), Math.floorDiv(t.z(), 16));
        MarshintineSky.generate(c, seed);
        int lx = Math.floorMod(t.x(), 16), lz = Math.floorMod(t.z(), 16);
        check((c.get(lx, t.base(), lz) & 0xFF) == HOST && c.meta(lx, t.base(), lz) == MarshintineEonTemples.S_MARBLE, "the lowest step is marble");
        check((c.get(lx, t.base() + 2, lz) & 0xFF) == HOST && c.meta(lx, t.base() + 2, lz) == MarshintineEonTemples.S_MOSAIC, "the sanctum floor is mosaic");
        check(c.get(lx, t.base() + 5, lz) == 0, "and the sanctum is open inside");
        int[] ch = MarshintineEonTemples.chests(t).get(0);
        String key = ch[0] + "," + ch[1] + "," + ch[2];
        InfiniteChunkWorld.Chunk cc = new InfiniteChunkWorld.Chunk(Math.floorDiv(ch[0], 16), Math.floorDiv(ch[2], 16));
        MarshintineSky.generate(cc, seed);
        check((cc.get(Math.floorMod(ch[0], 16), ch[1], Math.floorMod(ch[2], 16)) & 0xFF) == 14, "the chest stands in the sanctum");
        check(MarshintineEonTemples.LOOT.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(key)), "with the temple's loot table");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 153; MarshintineTerrainGen.active = old;
        InfiniteChunkWorld.Chunk o = new InfiniteChunkWorld.Chunk(Math.floorDiv(t.x(), 16), Math.floorDiv(t.z(), 16));
        MarshintineSky.generate(o, seed);
        check(!((o.get(lx, t.base(), lz) & 0xFF) == HOST && o.meta(lx, t.base(), lz) == MarshintineEonTemples.S_MARBLE), "a realm made before v0.1.98 has no temples");
        MarshintineTerrainGen.active = st;

        // ---- blocks, items, recipes ----
        boolean faces = true; for (int m = 106; m <= 109; m++) if (MarshintineStates114.cubeTile(HOST, m, 2) == null) faces = false;
        check(faces, "the four temple blocks have faces");
        check(MarshintineStates114.dropFor(HOST, MarshintineEonTemples.S_GOLD_BLOCK) == MarshintineEonTemples.GOLD_BLOCK && MarshintineTools121.requiredTier(HOST, MarshintineEonTemples.S_GOLD_BLOCK) == 3, "gold blocks drop themselves and need iron");
        boolean items = true, icons = true;
        for (int id = 550; id <= 553; id++) { if (MarshintineItemRegistry.get(id) == null) items = false; if (MarshintineAtlasExt2.icon16(id) == null) icons = false; }
        check(items && icons && MarshintineItemRegistry.LAST_EXTRA >= 553, "items 550 to 553 with icons");
        final int SM = 25, AG = MarshintineStarfall.ASTRAL_GOLD, MB = MarshintineEonTemples.MARBLE, Z = MarshintineSky.ZEPHYRITE;
        check(Arrays.equals(BetaMenuSystem.probeRecipe(new int[]{SM, SM, 0, SM, SM, 0, AG, 0, 0}), new int[]{MB, 4}), "four smooth stone and an Astral Gold make four marble");
        check(BetaMenuSystem.probeRecipe(new int[]{MB, 0, 0, MB, 0, 0, MB, 0, 0})[0] == MarshintineEonTemples.PILLAR, "three marble in a column make pillars");
        check(BetaMenuSystem.probeRecipe(new int[]{MB, MB, 0, MB, MB, 0, Z, 0, 0})[0] == MarshintineEonTemples.MOSAIC, "marble and a Zephyrite make mosaic");
        check(BetaMenuSystem.probeRecipe(new int[]{AG, AG, AG, AG, AG, AG, AG, AG, AG})[0] == MarshintineEonTemples.GOLD_BLOCK, "nine Astral Gold make a block");
        check(Arrays.equals(BetaMenuSystem.probeRecipe(new int[]{MarshintineEonTemples.GOLD_BLOCK, 0, 0, 0, 0, 0, 0, 0, 0}), new int[]{AG, 9}), "which breaks back into nine");
        check(BetaMenuSystem.probeRecipe(new int[]{SM, SM, 0, SM, SM, 0, Z, 0, 0})[0] == MarshintineSky.SKY_BRICK, "the Sky Brick recipe still works");

        // ---- treasure ----
        int[] ids = {MarshintineAstral.SWORD, MarshintineEnchants.BOOK, MarshintineStarfall.ASTRAL_GOLD, 0}, cnts = {1, 1, 5, 0}, tags = new int[4];
        MarshintineEonTemples.dressLoot(ids, cnts, tags, new Random(3));
        check(MarshintineEnchants.level(tags[0], MarshintineEnchants.SHARPNESS) + MarshintineEnchants.level(tags[0], MarshintineEnchants.UNBREAKING) + MarshintineEnchants.level(tags[0], MarshintineEnchants.LOOTING) + MarshintineEnchants.level(tags[0], MarshintineEnchants.KNOCKBACK) + MarshintineEnchants.level(tags[0], MarshintineEnchants.FIRE_ASPECT) + MarshintineEnchants.level(tags[0], MarshintineEnchants.MENDING) + MarshintineEnchants.level(tags[0], MarshintineEnchants.VOIDBANE) + MarshintineEnchants.level(tags[0], MarshintineEnchants.HEARTDRINKER) > 0 && MarshintineToolWear.wear(tags[0]) == 0, "temple gear comes enchanted and unworn");
        check(tags[1] != 0 && tags[2] == 0, "books come enchanted, metal stays plain");
        String loot = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(loot.contains("\"marshintine:temple_of_eon\""), "the temple loot table exists");
        java.util.regex.Matcher km = java.util.regex.Pattern.compile("item: \"marshintine:([a-z_]+)\"").matcher(loot.substring(loot.indexOf("marshintine:temple_of_eon")));
        boolean keysOk = true; String bad = "";
        while (km.find()) { String k = km.group(1); boolean found = false; for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { var d = MarshintineItemRegistry.get(id); if (d != null && d.key.equals(k)) { found = true; break; } } if (!found) { keysOk = false; bad = k; } }
        check(keysOk, "every item in it exists" + (keysOk ? "" : " (" + bad + ")"));
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(g.contains("if (MarshintineEonTemples.LOOT.equals(table)) MarshintineEonTemples.dressLoot("), "the chests' loot is dressed when opened");

        System.out.println(fails == 0 ? "ALL " + n + " V0198 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
