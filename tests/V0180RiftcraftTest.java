package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.80: The Void Awakens, part two. Rift tools and the Rift Anchor. */
public class V0180RiftcraftTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        // ---- items ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 496, "item ids run to " + MarshintineItemRegistry.LAST_EXTRA);
        String[] tools = {"pickaxe", "axe", "shovel", "hoe", "sword"};
        boolean ok = true;
        for (int i = 0; i < 5; i++) { var d = MarshintineItemRegistry.get(491 + i); ok &= d != null && ("rift_" + tools[i]).equals(d.key) && d.isTool() && d.toolTier == 5 && d.maxStack == 1; }
        check(ok, "the five rift tools are 491..495, tier 5");
        var anchor = MarshintineItemRegistry.get(496);
        check(anchor != null && "rift_anchor".equals(anchor.key) && anchor.placeableBlockId == 25 && anchor.placeMeta == MarshintineRiftcraft.S_ANCHOR, "the Rift Anchor is a block (state 84)");
        java.util.Set<Integer> looks = new java.util.HashSet<>(); boolean icons = true;
        for (int i = 491; i <= 496; i++) { int[] ic = MarshintineAtlasExt2.icon16(i); icons &= ic != null; if (ic != null) looks.add(java.util.Arrays.hashCode(ic)); }
        check(icons && looks.size() == 6, "each has its own icon");
        check(MarshintineStates114.dropFor(25, MarshintineRiftcraft.S_ANCHOR) == 496 && MarshintineRiftcraft.lightAs(MarshintineRiftcraft.S_ANCHOR) > 0, "the anchor drops itself and glows");
        int[] top = MarshintineStates114.cubeTile(25, MarshintineRiftcraft.S_ANCHOR, 0), side = MarshintineStates114.cubeTile(25, MarshintineRiftcraft.S_ANCHOR, 3);
        check(top != null && side != null && !java.util.Arrays.equals(top, side), "a seam of light down its sides, an eye on top (tiles 155, 156)");

        // ---- crafting ----
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int R = 489, S = 12, V = 490, N = MarshintineNeroStone.NEROSTONE;
        int[][] g = {{R, R, R, 0, S, 0, 0, S, 0}, {R, R, 0, R, S, 0, 0, S, 0}, {0, R, R, 0, S, R, 0, S, 0}, {0, R, 0, 0, S, 0, 0, S, 0}, {R, R, 0, 0, S, 0, 0, S, 0}, {0, R, 0, 0, R, 0, 0, S, 0}, {V, R, V, R, N, R, V, R, V}};
        int[] want = {491, 492, 492, 493, 494, 495, 496};
        boolean rec = true;
        for (int i = 0; i < g.length; i++) { int[] o = (int[]) mbr.invoke(null, (Object) g[i]); rec &= o != null && o[0] == want[i]; if (o == null || o[0] != want[i]) System.out.println("  grid " + i + " -> " + (o == null ? "null" : o[0])); }
        check(rec, "rift tools and the anchor craft in the grid");
        int[] wrong = (int[]) mbr.invoke(null, (Object) new int[]{V, R, V, R, 7, R, V, R, V});
        check(wrong == null || wrong[0] != 496, "the anchor needs its NeroStone");
        String recipes = Files.readString(Path.of("data/marshintine_recipes.rbis"));
        check(recipes.contains("\"marshintine:rift_anchor\", count: 1") && recipes.contains("\"marshintine:rift_sword\", count: 1"), "and are in the recipe book");

        // ---- the tools ----
        check(MarshintineRiftcraft.isPocketTool(491) && MarshintineRiftcraft.isPocketTool(492) && MarshintineRiftcraft.isPocketTool(493) && !MarshintineRiftcraft.isPocketTool(494) && !MarshintineRiftcraft.isPocketTool(495) && !MarshintineRiftcraft.isPocketTool(17), "the pickaxe, axe and shovel dig into your pack");
        double[] t = MarshintineRiftcraft.throwTo(0, 0, 2, 70, 0);
        check(Math.abs(t[0] - 6.5) < 1e-9 && t[1] == 70 && Math.abs(t[2]) < 1e-9, "the sword throws a creature on, away from you");
        double[] t2 = MarshintineRiftcraft.throwTo(0, 0, 0, 70, -3);
        check(Math.abs(t2[2] + 7.5) < 1e-9, "whichever way it stood");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("if (MarshintineRiftcraft.isPocketTool(digTool)) { menu.giveOrDrop(dropId, n); continue; }"), "dug items go to the pack in the game");
        check((app.contains("held == MarshintineRiftcraft.RIFT_SWORD && MarshintineMobTuning.maxHp(m.kind) < 100") || app.contains("held == MarshintineHeartsteel.HS_SWORD) && MarshintineMobTuning.maxHp(m.kind) < 100")) && app.contains("if (riftThrow && mobs.contains(m))"), "the sword spares the great ones and the dead");

        // ---- the anchor ----
        MarshintineRiftcraft.reset();
        String[] why = new String[1];
        check(MarshintineRiftcraft.recallTo(0, why) == null && why[0].contains("NO RIFT ANCHOR"), "no anchor, no recall");
        MarshintineRiftcraft.placed(100, 70, -40, 0);
        double[] to = MarshintineRiftcraft.recallTo(0, why);
        check(to != null && to[0] == 100.5 && to[1] == 71 && to[2] == -39.5, "recall stands you on top of the anchor");
        check(MarshintineRiftcraft.recallTo(0, why) == null && why[0].contains("NOT CLOSED"), "the tear needs a moment before the next");
        for (int i = 0; i < 40; i++) MarshintineRiftcraft.tick(0.1f);
        check(MarshintineRiftcraft.recallTo(0, why) != null, "then it opens again");
        for (int i = 0; i < 40; i++) MarshintineRiftcraft.tick(0.1f);
        check(MarshintineRiftcraft.recallTo(2, why) == null && why[0].contains("ANOTHER WORLD"), "not across worlds");
        MarshintineRiftcraft.placed(5, 60, 5, 0);
        check(MarshintineRiftcraft.anchor()[0] == 5, "the last anchor set down is the one");
        check(!MarshintineRiftcraft.broken(100, 70, -40, 0) && MarshintineRiftcraft.anchor() != null, "breaking an old one changes nothing");
        check(MarshintineRiftcraft.broken(5, 60, 5, 0) && MarshintineRiftcraft.anchor() == null, "breaking the anchor lets go");
        // saved with the realm
        MarshintineRiftcraft.placed(-7, 90, 12, 0);
        Path dir = Files.createTempDirectory("v0180");
        var w = new MarshintinePlayerData.World(); w.anchor = MarshintineRiftcraft.save();
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintineRiftcraft.reset();
        var back = MarshintinePlayerData.readWorld(dir);
        MarshintineRiftcraft.load(back == null ? null : back.anchor);
        int[] an = MarshintineRiftcraft.anchor();
        check(an != null && an[0] == -7 && an[1] == 90 && an[2] == 12 && an[3] == 0, "the anchor is saved with the realm");
        MarshintineRiftcraft.reset();
        check(app.contains("boolean riftRecall()") && Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java")).contains("app.riftRecall()"), "sneak and use a shard to recall");
        check(app.contains("YOUR RIFT ANCHOR IS GONE"), "a missing anchor is noticed");
        check(app.contains("chunkWorld.getMeta(x, y, z) == MarshintineRiftcraft.S_ANCHOR) { MarshintineRiftcraft.placed("), "setting one down sets your anchor");

        System.out.println(fails == 0 ? "ALL V0180 CHECKS PASSED (" + n + ")" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
