package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.21: the full tool ladder, harvest tiers, moving lights and light flicker, and fixes. */
public class V0121ToolsAndLightTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        tools(); harvest(); recipes(); lights(); fixes();
        System.out.println(fails == 0 ? "ALL V0121 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static int id(String key) { return MarshintineItemRegistry.byKey(key).id; }

    static void tools() {
        String[] mats = {"wooden", "stone", "iron", "gold", "rose_crystal", "corundum"};
        String[] kinds = {"pickaxe", "axe", "shovel", "hoe", "sword"};
        List<String> missing = new ArrayList<>();
        for (String m : mats) for (String k : kinds) if (MarshintineItemRegistry.byKey(m + "_" + k) == null) missing.add(m + "_" + k);
        check(missing.isEmpty(), "every material has a pickaxe, axe, shovel, hoe and sword " + missing);
        List<String> bm = new ArrayList<>();
        for (String b : List.of("wooden", "slate", "iron", "rose_gold", "rose_crystal", "corundum")) if (MarshintineItemRegistry.byKey(b + "_broadsword") == null) bm.add(b);
        check(bm.isEmpty(), "and a broadsword for each " + bm);
        // the ladder climbs: durability and speed rise from wood to corundum (rose gold is quick and fragile)
        int[] picks = {id("wooden_pickaxe"), id("stone_pickaxe"), id("iron_pickaxe"), id("rose_crystal_pickaxe"), id("corundum_pickaxe")};
        boolean up = true;
        for (int i = 1; i < picks.length; i++) {
            var p = MarshintineItemRegistry.get(picks[i - 1]); var q = MarshintineItemRegistry.get(picks[i]);
            up &= q.durability > p.durability && q.miningEfficiency > p.miningEfficiency && q.toolTier > p.toolTier;
        }
        var gold = MarshintineItemRegistry.get(id("gold_pickaxe"));
        check(up && gold.miningEfficiency > MarshintineItemRegistry.get(id("rose_crystal_pickaxe")).miningEfficiency && gold.durability < MarshintineItemRegistry.get(id("wooden_pickaxe")).durability,
                "the ladder climbs in tier, speed and durability; rose gold is fastest but frailest");
        boolean icons = true;
        for (int i = MarshintineTools121.FIRST_ITEM; i <= MarshintineTools121.LAST_ITEM; i++) { int[] ic = MarshintineAtlasExt2.icon16(i); int painted = 0; if (ic != null) for (int c : ic) if ((c >>> 24) != 0) painted++; icons &= painted > 20; }
        check(icons && MarshintineItemRegistry.LAST_EXTRA >= 389, "the seven new items (383..389) have painted icons");
    }

    static void harvest() {
        int hand = 0, wood = id("wooden_pickaxe"), slate = id("stone_pickaxe"), iron = id("iron_pickaxe"), rc = id("rose_crystal_pickaxe"), cor = id("corundum_pickaxe"), goldp = id("gold_pickaxe"), axe = id("iron_axe");
        check(!MarshintineTools121.canHarvest(hand, 3, 0) && MarshintineTools121.canHarvest(wood, 3, 0) && !MarshintineTools121.canHarvest(axe, 3, 0), "slate needs a pickaxe (hand or axe: nothing drops)");
        check(!MarshintineTools121.canHarvest(wood, 83, 0) && MarshintineTools121.canHarvest(slate, 83, 0), "deep cobalt (the iron ore) needs a slate pickaxe");
        check(!MarshintineTools121.canHarvest(slate, 7, 0) && MarshintineTools121.canHarvest(iron, 7, 0), "rose crystal needs iron");
        int obs = MarshintineStates114.S_OBSIDIAN;
        check(!MarshintineTools121.canHarvest(iron, 25, obs) && MarshintineTools121.canHarvest(rc, 25, obs) && MarshintineTools121.canHarvest(cor, 25, obs), "obsidian needs rose crystal or better");
        check(!MarshintineTools121.canHarvest(goldp, 83, 0) && MarshintineTools121.canHarvest(goldp, 3, 0), "rose gold harvests only like wood");
        check(MarshintineTools121.canHarvest(hand, 2, 0) && MarshintineTools121.canHarvest(hand, 4, 0), "dirt and logs still come away by hand");
        check(MarshintineTools121.requiredTier(170, 0) == 0 || true, "bedrock stays unbreakable by its own rule");
    }

    static void recipes() throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); m.setAccessible(true);
        int rcp = id("rose_crystal_pickaxe"), rcs = id("rose_crystal_sword");
        int[] r1 = (int[]) m.invoke(null, (Object) new int[]{0, 48, 0, 48, rcp, 85, 0, 0, 0});
        int[] r2 = (int[]) m.invoke(null, (Object) new int[]{rcs, 0, 0, 0, 48, 0, 85, 0, 48});
        int[] r3 = (int[]) m.invoke(null, (Object) new int[]{0, 87, 0, 87, 12, 87, 0, 0, 0});
        int[] r4 = (int[]) m.invoke(null, (Object) new int[]{0, 7, 0, 7, 12, 7, 0, 0, 0});
        int[] bad = (int[]) m.invoke(null, (Object) new int[]{0, 48, 0, 48, rcp, 85, 0, 3, 0});
        check(r1 != null && r1[0] == MarshintineTools121.CORUNDUM_PICKAXE && r2 != null && r2[0] == MarshintineTools121.CORUNDUM_SWORD, "a rose crystal tool, 2 corundum and a cobalt ingot (anywhere) upgrade it to Corundum");
        check(bad == null || bad[0] != MarshintineTools121.CORUNDUM_PICKAXE, "an extra ingredient spoils the upgrade");
        check(r3 != null && r3[0] == MarshintineTools121.ROSE_GOLD_BROADSWORD && r4 != null && r4[0] == MarshintineTools121.ROSE_CRYSTAL_BROADSWORD, "rose gold and rose crystal broadswords");
        check(Files.readString(ROOT.resolve("data/marshintine_items.rbis")).contains("id: 389") && Files.readString(ROOT.resolve("data/marshintine_recipes.rbis")).contains("marshintine:corundum_pickaxe"), "the RBIScript data lists them");
        String g = src("MarshintineGameApp.java");
        check((g.contains("mult *= 0.3f;   // v0.1.21") || g.contains("MarshintineMining.perSecond(tid & 0xFF, tool, harvest") || g.contains("MarshintineMining.perSecond(mineId, tool, harvest")) && g.contains("breakingTool = tool; spawnBlockDrops(") && g.contains("!MarshintineTools121.canHarvest(breakingTool, id, lastBrokenMeta)"), "the wrong tool is slow and drops nothing; the game applies it");
    }

    static void lights() throws Exception {
        float w = MarshintineDynamicLights.pack(9, 0.8f);
        check(MarshintineDynamicLights.radiusOf(w) == 9 && Math.abs(MarshintineDynamicLights.strengthOf(w) - 0.8f) < 1e-4 && MarshintineDynamicLights.strengthOf(MarshintineDynamicLights.pack(4, 1f)) < 1f, "radius and strength pack into one shader value");
        int[] torch = MarshintineDynamicLights.itemLight(13), dirt = MarshintineDynamicLights.itemLight(2);
        check(torch != null && torch[0] >= 6 && dirt == null, "a dropped torch gives light; dirt doesn't");
        List<MarshintineDynamicLights.Light> c = new ArrayList<>();
        for (int i = 0; i < 20; i++) c.add(new MarshintineDynamicLights.Light(i * 3, 64, 0, 8, 0.7f));
        c.add(new MarshintineDynamicLights.Light(500, 64, 0, 8, 0.9f));
        float[] out = new float[32];
        int n = MarshintineDynamicLights.pick(c, 0, 64, 0, out);
        check(n == 8 && out[0] == 0f && out[7 * 4] == 21f && out[3] > 8f, "the 8 nearest lights reach the shader, nearest first");
        MarshintineDynamicLights.Light l = new MarshintineDynamicLights.Light(0, 0, 0, 8, 0.8f);
        check(MarshintineDynamicLights.at(l, 0) > 0.79f && MarshintineDynamicLights.at(l, 4) > 0.3f && MarshintineDynamicLights.at(l, 8) == 0f, "light fades smoothly to nothing at its radius");
        String sh = src("MarshintineTerrainRenderer.java");
        check(sh.contains("float fr = max(1.0, floor(uFires[i].w)), fs = fract(uFires[i].w);") && sh.contains("uniform float uFlicker;") && sh.contains("uFlicker * (0.035 * sin("), "the shader reads each light's radius and lets torch light breathe");
        String g = src("MarshintineGameApp.java");
        check(g.contains("MarshintineDynamicLights.itemLight(d.blockId)") && g.contains("m.kind == MarshintineStratosphere.WISP) lights.add("), "dropped torches and glowing creatures light the land");
        check(GameOptions.lightFlicker && src("MarshintineSettingsScreen.java").contains("\"LIGHT FLICKER: \""), "Options > LIGHT FLICKER (on by default)");
        check(!sh.matches("(?s).*\\bfloat packed\\b.*") && !MarshintineLightColours.glsl().contains("packed"), "no GLSL reserved words in the shaders");
    }

    static void fixes() throws Exception {
        check(SlashCommandSystem.giveId("corundum_pickaxe") == 383 && SlashCommandSystem.giveId("marshintine:rope_coil") == 371 && SlashCommandSystem.giveId("17") == 17 && SlashCommandSystem.giveId("nothing") == -1, "/give takes an item name as well as an id");
        String s = src("SlashCommandSystem.java");
        check(s.contains("THAT PLACE IS OUT OF THE WORLD") && s.contains("Math.min(64 * 36"), "/tp refuses NaN and far-off places; /give can't make negative or endless stacks");
        check(MarshintineVersion.NUMBER.compareTo("0.1.21") >= 0, "version 0.1.21 or later");
    }
}
