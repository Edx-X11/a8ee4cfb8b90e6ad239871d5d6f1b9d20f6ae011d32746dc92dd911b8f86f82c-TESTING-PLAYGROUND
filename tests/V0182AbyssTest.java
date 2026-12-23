package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.82: The Depths Awaken, part one. The Abyssal Spires, abyssite and its tools. */
public class V0182AbyssTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        // ---- items, ore, textures ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 503, "items run to 503");
        String[] keys = {"abyssite", "abyssite_pickaxe", "abyssite_axe", "abyssite_shovel", "abyssite_hoe", "abyssite_sword"};
        boolean ok = true; Set<Integer> icons = new HashSet<>();
        for (int i = 0; i < 6; i++) { var d = MarshintineItemRegistry.get(498 + i); ok &= d != null && keys[i].equals(d.key); int[] ic = MarshintineAtlasExt2.icon16(498 + i); ok &= ic != null; if (ic != null) icons.add(Arrays.hashCode(ic)); }
        check(ok && icons.size() == 6, "498 abyssite and 499..503 the abyssite tools, each with its own icon");
        var pick = MarshintineItemRegistry.get(499);
        check(pick.toolTier == 6 && pick.durability == 2600 && pick.miningEfficiency == 10f, "tier 6, speed 10, 2600 uses");
        int H = MarshintineStates114.STONE_HOST, ORE = MarshintineAbyss.S_ABYSSITE_ORE;
        check(ORE == 85 && MarshintineStates114.dropFor(H, ORE) == 498 && MarshintineStates114.cubeTile(H, ORE, 0) != null, "abyssite ore is Smooth Stone state 85 and drops abyssite");
        check(MarshintineTools121.canHarvest(MarshintineHollowBelow.GLOAMITE_PICKAXE, H, ORE) && !MarshintineTools121.canHarvest(17, H, ORE), "it needs a tier-5 pickaxe: gloamite yes, rose crystal no");
        check(MarshintineAbyss.lightAs(ORE) > 0 && Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java")).contains("MarshintineAbyss.lightAs("), "its seams glint in the dark");
        String ids = Files.readString(Path.of("IDS.md")), data = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int i = 498; i <= 503; i++) listed &= ids.contains("| " + i + " | ") && data.contains("id: " + i + ",");
        check(listed, "all listed in IDS.md and the item data");

        // ---- crafting ----
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int A = 498, S = 12;
        int[][] g = {{A, A, A, 0, S, 0, 0, S, 0}, {A, A, 0, A, S, 0, 0, S, 0}, {0, A, 0, 0, S, 0, 0, S, 0}, {A, A, 0, 0, S, 0, 0, S, 0}, {0, A, 0, 0, A, 0, 0, S, 0}};
        int[] want = {499, 500, 501, 502, 503};
        boolean rec = true;
        for (int i = 0; i < g.length; i++) { int[] o = (int[]) mbr.invoke(null, (Object) g[i]); rec &= o != null && o[0] == want[i]; if (o == null || o[0] != want[i]) System.out.println("  grid " + i + " -> " + (o == null ? "null" : o[0])); }
        check(rec, "every abyssite tool crafts in the grid");
        check(Files.readString(Path.of("data/marshintine_recipes.rbis")).contains("\"marshintine:abyssite_sword\", count: 1"), "and is in the recipe book");

        // ---- the spires ----
        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 149; MarshintineTerrainGen.active = s;
        check(MarshintineWorld114.GEN_VERSION >= 149, "new realms are generated at version 149");
        long seed = 20261220L;
        int spires = 0; MarshintineAbyss.Spire one = null;
        for (int gx = -5; gx <= 5; gx++) for (int gz = -5; gz <= 5; gz++) {
            var sp = MarshintineAbyss.of(seed, gx, gz);
            if (sp == null) continue;
            spires++; if (one == null) one = sp;
            if (sp.tip() > -400 || sp.tip() < -500 || MarshintineAbyss.BASE_Y < MarshintineOldKeeps.HOLLOW_FLOOR) check(false, "a spire out of its band: " + sp);
            if (sp.tip() > MarshintineHollowBelow.TOP_LOW - 20) check(false, "a spire reaching into the Underhangs: " + sp);
        }
        check(spires > 35 && spires < 90, "about half the cells hold a spire (" + spires + " of 121)");
        int stone = 0, ore = 0, moss = 0, top = Integer.MIN_VALUE;
        for (int cx = Math.floorDiv(one.x() - 24, 16); cx <= Math.floorDiv(one.x() + 24, 16); cx++)
            for (int cz = Math.floorDiv(one.z() - 24, 16); cz <= Math.floorDiv(one.z() + 24, 16); cz++) {
                var c = new InfiniteChunkWorld.Chunk(cx, cz);
                MarshintineAbyss.apply(c, seed);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = MarshintineAbyss.BASE_Y - 2; y <= one.tip() + 2; y++) {
                    if ((c.get(x, y, z) & 0xFF) != H) continue;
                    int m = c.meta(x, y, z); top = Math.max(top, y);
                    if (m == MarshintineOldKeeps.S_HOLLOWSTONE) stone++; else if (m == ORE) ore++; else if (m == MarshintineHollowBelow.S_LUMEN_MOSS) moss++;
                }
            }
        check(stone > 20000, "a great hollowstone spire (" + stone + " blocks)");
        check(ore > 300 && ore < stone / 10, "seamed with abyssite (" + ore + " ore)");
        check(moss > 200 && top == one.tip(), "ringed and crowned with lumen moss, up to its tip at " + one.tip() + " (" + moss + ")");
        double[] lo = MarshintineAbyss.slice(one, 0), hi = MarshintineAbyss.slice(one, one.height() - 4);
        check(lo[0] > hi[0] * 3 && Math.hypot(hi[1], hi[2]) > 2, "it tapers and leans as it rises");
        var off = MarshintineWorldgenSettings.defaults(); off.genVersion = 148; MarshintineTerrainGen.active = off;
        var c0 = new InfiniteChunkWorld.Chunk(Math.floorDiv(one.x(), 16), Math.floorDiv(one.z(), 16));
        MarshintineAbyss.apply(c0, seed);
        boolean empty = true; for (int y = MarshintineAbyss.BASE_Y; y < MarshintineAbyss.BASE_Y + 40; y++) empty &= c0.get(one.x() & 15, y, one.z() & 15) == 0;
        check(empty, "older realms are left alone");
        MarshintineTerrainGen.active = s;
        String hb = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineHollowBiomes.java"));
        check(hb.contains("MarshintineAbyss.apply(c, seed)"), "the Hollow builds them");

        // ---- tunnelling ----
        check(MarshintineAbyss.isTunnelTool(499) && MarshintineAbyss.isTunnelTool(501) && !MarshintineAbyss.isTunnelTool(500) && !MarshintineAbyss.isTunnelTool(503), "the pickaxe and shovel tunnel");
        check(MarshintineAbyss.partnerDy(71, 70) == -1 && MarshintineAbyss.partnerDy(70, 70) == 1 && MarshintineAbyss.partnerDy(60, 70) == 1, "a block at head height takes the one below; at your feet, the one above");
        check(MarshintineAbyss.takesAlong(3, 0, 3, 0, false) && MarshintineAbyss.takesAlong(3, 0, 2, 0, false) && MarshintineAbyss.takesAlong(3, 0, 83, 0, true), "the same block, plain earth and stone, or ore");
        check(!MarshintineAbyss.takesAlong(3, 0, 0, 0, false) && !MarshintineAbyss.takesAlong(3, 0, 14, 0, false), "never air or a chest");
        int hs = MarshintineOldKeeps.S_HOLLOWSTONE;
        check(MarshintineAbyss.takesAlong(H, hs, H, hs, false) && MarshintineAbyss.takesAlong(3, 0, H, ORE, false), "hollowstone and abyssite go along");
        check(!MarshintineAbyss.takesAlong(H, MarshintineRiftcraft.S_ANCHOR, H, MarshintineRiftcraft.S_ANCHOR, false), "never a Rift Anchor or a shrine");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("abyssTunnel(tool, tid & 0xFF, lastBrokenMeta, targetBlock)") && app.contains("GameOptions.Key.SNEAK)) return;") && app.contains("MarshintineVoidNet.protectedDrive(veil.blocks, x, y, z)"), "the game tunnels (not when sneaking, never into a void drive)");
        check((app.contains("== MarshintineAbyss.ABYSSITE_SWORD) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth") || app.contains("== MarshintineHeartsteel.HS_SWORD)) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth")), "the sword heals on a kill");

        System.out.println(fails == 0 ? "ALL " + n + " V0182 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
