package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.97 The Astral Forge: astral alloy, tools and armour, and the Chunk Loader Stone. */
public class V0197AstralForgeTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static int[] craft(int... g) { int[] r = BetaMenuSystem.probeRecipe(g); return r == null ? new int[]{0, 0} : r; }
    static boolean live(String src, String code) {
        for (String l : src.split("\n")) { int i = l.indexOf(code); if (i < 0) continue; int c = l.indexOf("//"); if (c < 0 || c > i) { int b = l.lastIndexOf("/*", i), e = l.lastIndexOf("*/", i); if (b < 0 || e > b) return true; } }
        return false;
    }

    public static void main(String[] a) throws Exception {
        final int M = MarshintineStarfall.ASTRAL_METAL, G = MarshintineStarfall.ASTRAL_GOLD, A = MarshintineAstral.ALLOY, S = 12;
        final int MET = MarshintineStarfall.METEORITE, Q = MarshintineStarfall.QUANTUM_SHARD;

        // ---- recipes ----
        check(Arrays.equals(craft(M, M, G, 0, 0, 0, 0, 0, 0), new int[]{A, 2}), "two Astral Metal and an Astral Gold make two Alloy");
        check(craft(G, 0, 0, 0, M, 0, 0, 0, M)[0] == A, "in any layout");
        check(craft(M, G, G, 0, 0, 0, 0, 0, 0)[0] != A && craft(M, M, 0, 0, 0, 0, 0, 0, 0)[0] != A, "but not with the wrong mix");
        check(craft(A, A, A, 0, S, 0, 0, S, 0)[0] == MarshintineAstral.PICKAXE, "alloy makes the Astral Pickaxe");
        check(craft(A, A, 0, A, S, 0, 0, S, 0)[0] == MarshintineAstral.AXE, "the axe");
        check(craft(0, A, 0, 0, S, 0, 0, S, 0)[0] == MarshintineAstral.SHOVEL, "the shovel");
        check(craft(A, A, 0, 0, S, 0, 0, S, 0)[0] == MarshintineAstral.HOE, "the hoe");
        check(craft(0, A, 0, 0, A, 0, 0, S, 0)[0] == MarshintineAstral.SWORD, "the sword");
        check(craft(A, A, A, A, 0, A, 0, 0, 0)[0] == MarshintineAstral.HELMET, "the helmet");
        check(craft(A, 0, A, A, A, A, A, A, A)[0] == MarshintineAstral.CHESTPLATE, "the chestplate");
        check(craft(A, A, A, A, 0, A, A, 0, A)[0] == MarshintineAstral.LEGGINGS, "the leggings");
        check(craft(A, 0, A, A, 0, A, 0, 0, 0)[0] == MarshintineAstral.BOOTS, "the boots");
        check(craft(MET, MET, MET, MET, Q, MET, MET, MET, MET)[0] == MarshintineAstral.CHUNK_LOADER, "eight Meteorite round a Quantum Shard make a Chunk Loader Stone");
        List<MarshintineRecipeGuide.Recipe> guide = MarshintineRecipeGuide.discover(Map.of(M, 4, G, 2, S, 4), BetaMenuSystem::probeRecipe);
        check(guide.stream().anyMatch(r -> r.out() == A), "the recipe guide finds the alloy");

        // ---- items ----
        boolean items = true, icons = true;
        for (int id = MarshintineAstral.FIRST_ITEM; id <= MarshintineAstral.LAST_ITEM; id++) { if (MarshintineItemRegistry.get(id) == null) items = false; if (MarshintineAtlasExt2.icon16(id) == null) icons = false; }
        check(items && MarshintineItemRegistry.LAST_EXTRA >= 549, "items 539 to 549 are registered");
        check(icons, "with icons");
        MarshintineItemRegistry.ItemDef pick = MarshintineItemRegistry.get(MarshintineAstral.PICKAXE);
        check(pick.isTool() && pick.toolTier == 6 && MarshintineTools121.harvestLevel(MarshintineAstral.PICKAXE) == 6, "the pickaxe is tier 6");
        check(MarshintineCombatGear.slotOf(MarshintineAstral.HELMET) == 0 && MarshintineCombatGear.slotOf(MarshintineAstral.BOOTS) == 3, "the armour goes in its slots");
        check(MarshintineCombatGear.points(new int[]{545, 546, 547, 548}) >= 25 - 0.01 || MarshintineCombatGear.points(new int[]{545, 546, 547, 548}) == MarshintineCombatGear.MAX_POINTS, "the full set gives strong armour");
        check(MarshintineCombatGear.colourOf(MarshintineAstral.CHESTPLATE) == 0xA8C0EC, "and shows blue-silver on the model");

        // ---- perks ----
        BetaMenuSystem menu = new BetaMenuSystem(Files.createTempDirectory("v0197"));
        MarshintineToolWear.menu = menu;
        menu.invIds[0] = MarshintineAstral.PICKAXE; menu.invCounts[0] = 1; menu.invTags[0] = 0;
        MarshintineSky.active = true;
        for (int i = 0; i < 50; i++) MarshintineToolWear.use(0, 2);
        check(MarshintineToolWear.wear(menu.invTags[0]) == 0, "an astral tool never wears in the Sky");
        MarshintineSky.active = false;
        MarshintineToolWear.use(0, 2);
        check(MarshintineToolWear.wear(menu.invTags[0]) == 2, "but does in the Highlands");
        menu.invIds[1] = 415; menu.invCounts[1] = 1; MarshintineSky.active = true; MarshintineToolWear.use(1, 3);
        check(MarshintineToolWear.wear(menu.invTags[1]) == 3, "other tools still wear in the Sky");
        int[] set = {545, 546, 547, 548};
        check(MarshintineAstral.fall(10, set) == 0, "the full set takes all fall damage in the Sky");
        MarshintineSky.active = false;
        check(MarshintineAstral.fall(10, set) == 5, "and halves it elsewhere");
        check(MarshintineAstral.fall(10, new int[]{545, 546, 547, 0}) == 10, "three pieces do nothing");
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(live(g, "dmg = MarshintineAstral.fall(dmg, menu.armorIds);"), "the fall damage code uses it");

        // ---- chunk loaders ----
        MarshintineAstral.load(null);
        MarshintineAstral.noteMeta(0, -100, 70, 250, MarshintineStates114.STONE_HOST, MarshintineAstral.S_CHUNK_LOADER);
        check(MarshintineAstral.loaders().size() == 1 && Arrays.equals(MarshintineAstral.loaders().get(0), new int[]{0, -100, 70, 250}), "placing a loader registers it (negative coordinates too)");
        check(MarshintineAstral.covers(0, -100, 250) && MarshintineAstral.covers(0, -100 + 12, 250 - 12), "it covers its chunk and the ones around");
        check(!MarshintineAstral.covers(0, -100 + 60, 250) && !MarshintineAstral.covers(3, -100, 250), "but not further, nor another dimension");
        check(MarshintineAstral.heldChunks(0).size() == 9, "a 3x3 square of chunks");
        MarshintineAstral.noteMeta(0, 5, 70, 5, MarshintineStates114.STONE_HOST, MarshintineStarfall.S_METEORITE);
        check(MarshintineAstral.loaders().size() == 1, "other blocks don't register");
        int[] saved = MarshintineAstral.save();
        MarshintineAstral.load(null); check(MarshintineAstral.loaders().isEmpty(), "a new realm starts with none");
        MarshintineAstral.load(saved); check(MarshintineAstral.loaders().size() == 1 && MarshintineAstral.covers(0, -100, 250), "they save and load with the realm");
        MarshintineAstral.noteBlock(0, -100, 70, 250); check(MarshintineAstral.loaders().isEmpty(), "breaking it removes it");
        String w = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/InfiniteChunkWorld.java"));
        check(live(w, "MarshintineAstral.noteBlock(dimension, wx, wy, wz);") && live(w, "MarshintineAstral.noteMeta(dimension, wx, wy, wz, c.get(lx, wy, lz), meta & 0xFF);"), "the world tells the loaders about changes");
        check(live(Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineFarm.java")), "!MarshintineAstral.covers(w.dimension, x, z)"), "farms near a loader keep growing");
        check(live(g, "MarshintineAstral.keepLoaded(chunkWorld);"), "and its chunks are kept loaded");
        String pd = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintinePlayerData.java"));
        check(pd.contains("CLDR_TAG") && pd.contains("w.loaders = new int[n]"), "world.dat stores them");
        check(MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, MarshintineAstral.S_CHUNK_LOADER, 2) != null && MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, MarshintineAstral.S_CHUNK_LOADER) == MarshintineAstral.CHUNK_LOADER, "the loader block has faces and drops itself");
        check(MarshintineAstral.lightAs(MarshintineAstral.S_CHUNK_LOADER) != 0, "and glows");
        check(Files.readString(Path.of("data/RBI_loot_tables/chests.rbis")).contains("\"marshintine:chunk_loader_stone\""), "ruined Sky Gates sometimes hold one");
        check(Files.readString(Path.of("IDS.md")).contains("| 549 | chunk_loader_stone |"), "IDS.md lists the new ids");

        System.out.println(fails == 0 ? "ALL " + n + " V0197 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
