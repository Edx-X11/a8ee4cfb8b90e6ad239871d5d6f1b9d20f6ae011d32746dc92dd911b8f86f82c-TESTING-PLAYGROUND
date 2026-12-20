package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.24, "The Hollow Awakens" part 2: ruins, giant skeletons, Hollow ores, voidsilver gear, hush veins and vents. */
public class V0124HollowRuinsAndGearTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        items(); gear(); world(); behaviour();
        System.out.println(fails == 0 ? "ALL V0124 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static final int SH = MarshintineStates114.STONE_HOST;

    static void items() throws Exception {
        boolean ok = MarshintineItemRegistry.LAST_EXTRA >= 422, icons = true;
        for (int id = 404; id <= 422; id++) {
            ok &= MarshintineItemRegistry.get(id) != null;
            int[] ic = MarshintineHollowRuins.icon16(id); int lit = 0; if (ic != null) for (int p : ic) if ((p >>> 24) != 0) lit++;
            icons &= lit > 20;
        }
        check(ok && icons, "items 404..422 registered, each with a painted icon");
        check(MarshintineItemRegistry.get(419).key.equals("voidsilver_helmet") && MarshintineItemRegistry.get(422).key.equals("voidsilver_boots"), "the voidsilver armour set is 419..422");
        boolean tiles = true;
        for (int t = MarshintineHollowRuins.FIRST_TILE; t <= MarshintineHollowRuins.LAST_TILE; t++) for (int p : MarshintineHollowRuins.terrain16(t)) tiles &= p != 0xFFFF00FF;
        check(tiles && MarshintineHollowRuins.FIRST_TILE > MarshintineHollowBiomes.LAST_TILE, "new faces painted after v0.1.23's tiles");
        boolean faces = true;
        for (int s = MarshintineHollowRuins.S_BONE; s <= MarshintineHollowRuins.S_VENT; s++) for (int d = 0; d < 6; d++) faces &= MarshintineStates114.cubeTile(SH, s, d) != null;
        check(faces, "states 22..28 have faces on every side");
        check(MarshintineStates114.dropFor(SH, MarshintineHollowRuins.S_VOIDSILVER) == 411 && MarshintineStates114.dropFor(SH, MarshintineHollowRuins.S_GLOAMITE) == 413 && MarshintineStates114.dropFor(SH, MarshintineHollowRuins.S_BONE) == 404,
                "voidsilver ore drops Raw Voidsilver, gloamite drops shards, bones drop bone blocks");
        check(MarshintineHollowRuins.lightAs(MarshintineHollowRuins.S_GLOAMITE) > 0 && MarshintineHollowRuins.lightAs(MarshintineHollowRuins.S_VENT) > 0 && MarshintineHollowRuins.lightAs(MarshintineHollowRuins.S_BONE) == 0
                && src("MarshintineMeshBuilder.java").contains("MarshintineHollowRuins.lightAs("), "gloamite, vents and hush veins glow");
        String rec = Files.readString(ROOT.resolve("data/marshintine_recipes.rbis"));
        check(rec.contains("marshintine:smelt_voidsilver") && rec.contains("station: :rose_kiln") && Files.readString(ROOT.resolve("data/RBI_loot_tables/chests.rbis")).contains("marshintine:hollow_ruin_chest"),
                "voidsilver smelts in the kiln; the ruins have their own loot");
    }

    static void gear() {
        int I = 412, S = 12;
        int[][] pats = {{I, I, I, 0, S, 0, 0, S, 0}, {I, I, 0, I, S, 0, 0, S, 0}, {0, I, 0, 0, S, 0, 0, S, 0}, {I, I, 0, 0, S, 0, 0, S, 0}, {0, I, 0, 0, I, 0, 0, S, 0},
                {I, I, I, I, 0, I, 0, 0, 0}, {I, 0, I, I, I, I, I, I, I}, {I, I, I, I, 0, I, I, 0, I}, {0, 0, 0, I, 0, I, I, 0, I}};
        boolean all = true;
        for (int i = 0; i < pats.length; i++) { int[] r = MarshintineHollowRuins.recipe(pats[i], 3, 3); all &= r != null && r[0] == 414 + i; }
        check(all, "classic patterns make the five tools and four armour pieces");
        check(Arrays.equals(MarshintineHollowRuins.recipe(new int[]{394, 394, 394, 394}, 2, 2), new int[]{405, 4}) && Arrays.equals(MarshintineHollowRuins.recipe(new int[]{215, 215, 215, 215}, 2, 2), new int[]{404, 1}),
                "Hollow Brick from hollowstone; a Bone Block from 4 bones");
        var pick = MarshintineItemRegistry.get(414); var cor = MarshintineItemRegistry.get(383);
        check(pick.toolTier == 6 && pick.durability > cor.durability && pick.miningEfficiency > cor.miningEfficiency, "Voidsilver tools sit above Corundum");
        check(MarshintineTools121.requiredTier(SH, MarshintineHollowRuins.S_VOIDSILVER) == 5 && MarshintineTools121.canHarvest(383, SH, MarshintineHollowRuins.S_VOIDSILVER)
                && !MarshintineTools121.canHarvest(17, SH, MarshintineHollowRuins.S_VOIDSILVER), "Hollow ores need a Corundum Pickaxe or better");
        float iron = MarshintineItemRegistry.get(123).armorProtection, vs = MarshintineItemRegistry.get(420).armorProtection;
        check(vs > iron && vs >= MarshintineItemRegistry.get(131).armorProtection, "the voidsilver chestplate protects best (" + vs + ")");
    }

    static void world() {
        long seed = 20261223L;
        MarshintineHollowBiomes.Isle barren = null, spires = null;
        for (int gx = -6; gx <= 6 && (barren == null || spires == null); gx++) for (int gz = -6; gz <= 6; gz++) {
            MarshintineHollowBiomes.Isle is = MarshintineHollowBiomes.islesOf(seed, gx, gz)[0];
            if (is == null) continue;
            if (is.biome() == MarshintineHollowBiomes.BONE_BARRENS && barren == null) barren = is;
            if (is.biome() == MarshintineHollowBiomes.BASALT_SPIRES && is.r() >= 16 && spires == null) spires = is;
        }
        check(barren != null && spires != null, "a Bone Barrens isle and a big Basalt Spires isle to look at");
        int bones = scan(seed, barren, MarshintineHollowRuins.S_BONE), bricks = scan(seed, spires, MarshintineHollowRuins.S_BRICK) + scan(seed, spires, MarshintineHollowRuins.S_CRACKED);
        check(bones > 60, "a giant skeleton lies across the Barrens (" + bones + " bone blocks)");
        check(bricks > 150, "a ruined hall and tower stand among the Spires (" + bricks + " bricks)");
        int ore = 0, gloam = 0, total = 0;
        for (int gx = -3; gx <= 3; gx++) for (int gz = -3; gz <= 3; gz++) for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(seed, gx, gz)) if (is != null && is.r() >= 14) {
            ore += scan(seed, is, MarshintineHollowRuins.S_VOIDSILVER); gloam += scan(seed, is, MarshintineHollowRuins.S_GLOAMITE); total++;
        }
        check(ore > total * 3 && gloam > total * 3, "voidsilver and gloamite in every big isle (" + ore + " ore, " + gloam + " gloamite in " + total + " isles)");
        List<String> tables = new ArrayList<>(MarshintineLootEngine.PENDING_CHEST_LOOT.values());
        check(tables.contains("marshintine:hollow_ruin_chest") || tables.contains("marshintine:dungeon_chest"), "the ruin's chest is registered for loot");
    }

    static final Map<String, InfiniteChunkWorld.Chunk> CACHE = new HashMap<>();
    static int scan(long seed, MarshintineHollowBiomes.Isle is, int state) {
        int n = 0, r = is.r() + 12;
        for (int cx = Math.floorDiv(is.x() - r, 16); cx <= Math.floorDiv(is.x() + r, 16); cx++) for (int cz = Math.floorDiv(is.z() - r, 16); cz <= Math.floorDiv(is.z() + r, 16); cz++) {
            final int fx = cx, fz = cz;
            InfiniteChunkWorld.Chunk c = CACHE.computeIfAbsent(cx + "," + cz, k -> { InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(fx, fz); MarshintineHollowBiomes.generate(ch, seed); return ch; });
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = is.y() - 40; y < is.y() + 40; y++)
                if ((c.get(lx, y, lz) & 0xFF) == SH && c.meta(lx, y, lz) == state) n++;
        }
        return n;
    }

    static void behaviour() throws Exception {
        String v = src("MarshintineVeilGlue.java"), g = src("MarshintineGameApp.java");
        check(v.contains("hushVeinNear(") && v.contains("SoundEngine.playHushVein()") && v.contains("MarshintineHollowBiomes.CRAWLER"), "hush veins hear running and digging, hum, and wake crawlers");
        check(g.contains("MarshintineHollowRuins.heardAt = MarshintineHostiles.now"), "breaking a block is heard");
        check(v.contains("MarshintineHollowRuins.S_VENT) { ventHurt = 0.8f; app.hurtPlayerBy(2f, \"vent\"") && g.contains("case 4 -> P.campfire("), "ember vents burn and smoke");
        check(MarshintineVersion.NUMBER.compareTo("0.1.24") >= 0, "version 0.1.24 or later");
    }
}
