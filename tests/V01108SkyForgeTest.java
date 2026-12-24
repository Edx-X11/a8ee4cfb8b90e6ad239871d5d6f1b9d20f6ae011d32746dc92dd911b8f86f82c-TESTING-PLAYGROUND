package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.108 the Sky Forge: sky ore tempers weapons and tools to hit harder. */
public class V01108SkyForgeTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineEnchants.resetRealm();
        final int SWORD = 111, PICK = 15, BOW = 74, Z = MarshintineSky.ZEPHYRITE, S = MarshintineSky.SUNSHARD, F = MarshintineSkyForge.SKY_FORGE;
        int chest = -1; for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) if (MarshintineCombatGear.slotOf(id) == 1) { chest = id; break; }

        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(F);
        check(d != null && MarshintineItemRegistry.LAST_EXTRA == 556 && "sky_forge".equals(d.key), "item 556 is the Sky Forge");
        check(d.placeableBlockId == MarshintineStates114.STONE_HOST && MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, MarshintineSkyForge.S_FORGE) == F, "it places as stone-host state 112 and drops itself");
        int[] top = MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, MarshintineSkyForge.S_FORGE, 1), side = MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, MarshintineSkyForge.S_FORGE, 3);
        check(top != null && side != null && !Arrays.equals(top, side), "it has its own top and side tiles (189, 190)");
        check(MarshintineAtlasExt2.icon16(F) != null, "and an icon");
        int[] grid = {MarshintineSky.SKY_BRICK, S, MarshintineSky.SKY_BRICK, Z, MarshintineAnvil.ANVIL, Z, MarshintineSky.SKY_BRICK, MarshintineSky.SKY_BRICK, MarshintineSky.SKY_BRICK};
        int[] r = MarshintineSkyForge.recipe(grid, 3, 3);
        check(r != null && r[0] == F && r[1] == 1, "craft: Sky Brick, Sunshard, Sky Brick / Zephyrite, Anvil, Zephyrite / three Sky Brick");
        grid[4] = 0; check(MarshintineSkyForge.recipe(grid, 3, 3) == null, "no anvil, no forge");
        String ids = Files.readString(Path.of("IDS.md"));
        check(ids.contains("| 556 | sky_forge |"), "IDS.md lists it");

        MarshintineEnchants.Ench e = MarshintineEnchants.get(MarshintineEnchants.SKYFORGED);
        check(e != null && e.id() == 25 && e.maxLevel() == 5 && e.weight() == 0 && MarshintineEnchants.topLevel(25) == 5, "Skyforged is enchantment 25, I to V, never from the altar");
        check(MarshintineSkyForge.forgeable(SWORD) && MarshintineSkyForge.forgeable(PICK) && MarshintineSkyForge.forgeable(BOW) && !MarshintineSkyForge.forgeable(chest) && !MarshintineSkyForge.forgeable(MarshintineEnchants.BOOK) && !MarshintineSkyForge.forgeable(Z), "swords, tools and the longbow; not armour, books or ore");
        boolean altar = true; Random rng = new Random(5); for (int i = 0; i < 3000; i++) altar &= !MarshintineEnchants.rollBook(i % 3, rng).containsKey(25);
        boolean dress = true; for (int i = 0; i < 300; i++) { int[] it = {SWORD, PICK, BOW, MarshintineEnchants.BOOK}, c = {1, 1, 1, 1}, t = new int[4]; MarshintineSkyRelics.dress(it, c, t, rng, 1f); MarshintineEonTemples.dressLoot(it, c, t, rng); for (int x : t) dress &= !MarshintineEnchants.of(x).containsKey(25); }
        check(altar && dress, "only the forge makes it: not the altar, nor any chest");

        // the ladder of ranks
        int[] ore = {0, Z, Z, Z, S, S}, cnt = {0, 2, 4, 6, 3, 6}, lv = {0, 2, 4, 6, 8, 10};
        boolean ladder = true; for (int k = 1; k <= 5; k++) ladder &= MarshintineSkyForge.oreFor(k) == ore[k] && MarshintineSkyForge.oreCount(k) == cnt[k] && MarshintineSkyForge.levels(k) == lv[k];
        check(ladder, "ranks I-III take 2/4/6 Zephyrite, IV-V take 3/6 Sunshard, and 2 levels a rank");
        int tag = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, Map.of(MarshintineEnchants.SHARPNESS, 3)), 17);
        int zUsed = 0, sUsed = 0, levels = 0;
        for (int k = 1; k <= 5; k++) {
            MarshintineAnvil.Work w = MarshintineSkyForge.work(SWORD, 1, tag, MarshintineSkyForge.oreFor(k), 64, 0);
            check(w != null && w.id() == SWORD && MarshintineSkyForge.rank(w.tag()) == k && w.takeRight() == cnt[k] && w.cost() == lv[k], "temper to rank " + k);
            if (w == null || w.id() == 0) break;
            if (MarshintineSkyForge.oreFor(k) == Z) zUsed += w.takeRight(); else sUsed += w.takeRight(); levels += w.cost();
            tag = w.tag();
        }
        check(zUsed == 12 && sUsed == 9 && levels == 30, "Skyforged V costs 12 Zephyrite, 9 Sunshard and 30 levels in all");
        check(MarshintineEnchants.level(tag, MarshintineEnchants.SHARPNESS) == 3 && MarshintineToolWear.wear(tag) == 17, "tempering keeps the blade's enchantments and wear");
        MarshintineAnvil.Work maxed = MarshintineSkyForge.work(SWORD, 1, tag, S, 64, 0);
        check(maxed != null && maxed.id() == 0 && maxed.note().contains("V"), "rank V is the top: the forge says so");
        MarshintineAnvil.Work wrong = MarshintineSkyForge.work(SWORD, 1, 0, S, 10, 0);
        check(wrong != null && wrong.id() == 0 && wrong.note().contains("2 ZEPHYRITE"), "the wrong ore is refused, with what it needs");
        MarshintineAnvil.Work few = MarshintineSkyForge.work(SWORD, 1, MarshintineEnchants.withSet(0, Map.of(25, 2)), Z, 5, 0);
        check(few != null && few.id() == 0 && few.note().contains("6 ZEPHYRITE") && few.note().contains("5 LAID"), "too little ore says how much more");
        MarshintineAnvil.Work empty = MarshintineSkyForge.work(PICK, 1, 0, 0, 0, 0);
        check(empty != null && empty.id() == 0 && empty.note().startsWith("RANK I NEEDS"), "a tool alone shows what its next rank needs");
        MarshintineAnvil.Work armour = MarshintineSkyForge.work(chest, 1, 0, Z, 10, 0);
        check(armour != null && armour.id() == 0 && armour.note().contains("WEAPONS AND TOOLS"), "armour is refused");
        check(MarshintineSkyForge.work(0, 0, 0, Z, 4, 0) == null, "nothing laid: nothing to do");

        // what it does
        int r3 = MarshintineEnchants.withSet(0, Map.of(25, 3));
        check(MarshintineSkyForge.bonus(r3) == 3f && MarshintineSkyForge.bonus(0) == 0f, "each rank strikes 1 harder");
        check(Math.abs(MarshintineSkyForge.digScale(r3) - 1.18f) < 1e-5 && MarshintineSkyForge.digScale(0) == 1f, "and digs 6% faster");
        check(!MarshintineSkyRelics.isRelicTag(r3) && MarshintineEnchants.describe(r3).equals("SKYFORGED III"), "its tooltip reads SKYFORGED III (not a Sky relic)");
        var j = MarshintineEnchants.join(SWORD, MarshintineEnchants.of(r3), Map.of(MarshintineEnchants.SHARPNESS, 2));
        check(j.result().get(25) == 3 && j.result().get(MarshintineEnchants.SHARPNESS) == 2, "a forged blade still takes books at the anvil");

        // the screen
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("forge"));
        m.skyForge = true; m.anvilIds[0] = SWORD; m.anvilCounts[0] = 1; m.anvilIds[1] = Z; m.anvilCounts[1] = 5;
        MarshintineToolWear.exempt = () -> true;
        check(m.takeAnvil() && MarshintineSkyForge.rank(m.cursorTag) == 1 && m.cursorId == SWORD && m.anvilCounts[1] == 3 && m.anvilIds[0] == 0, "taking from the forge gives the tempered sword and uses 2 Zephyrite");
        m.skyForge = false; m.cursorId = 0; m.anvilIds[0] = SWORD; m.anvilCounts[0] = 1; m.anvilTags[0] = 0;
        check(m.anvilWork() == null, "the anvil itself doesn't temper with ore");

        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String ih = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(g.contains("dmg += MarshintineSkyForge.bonus(") && g.contains("MarshintineSkyForge.digScale(") && g.contains("ar.length > 9 ? ar[9]") && ih.contains("app.heldEnch(MarshintineEnchants.SKYFORGED)}"), "blows, digging and arrows use the rank");
        check(ih.contains("if (MarshintineSkyForge.isForge(hitBlock") && ih.contains("app.menu.skyForge = false; app.menu.screen = BetaMenuSystem.Screen.ANVIL_UI"), "using the forge opens it; using an anvil opens the anvil");

        System.out.println(fails == 0 ? "ALL " + n + " SKY FORGE CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails > 0) System.exit(1);
    }
}
