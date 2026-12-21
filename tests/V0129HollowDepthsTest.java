package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.29: four more Hollow biomes (Crystal Shelf, Ashen Hush, Rootwood Hang, Glowmire). */
public class V0129HollowDepthsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }
    static final long SEED = 4242L;
    static final int SH = MarshintineStates114.STONE_HOST;

    public static void main(String[] a) throws Exception {
        biomes(); crystal(); ash(); roots(); mire(); blocks(); wiring();
        System.out.println(fails == 0 ? "ALL V0129 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static MarshintineHollowBiomes.Isle find(int biome, int minR) {
        for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++)
            for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(SEED, gx, gz)) if (is != null && is.biome() == biome && is.r() >= minR) return is;
        return null;
    }

    /** Generates every chunk under an isle and counts blocks with a filter (id, meta, y, isleTop). */
    interface F { boolean test(int id, int meta, int x, int y, int z); }
    static int count(MarshintineHollowBiomes.Isle is, int yLo, int yHi, F f) {
        int n = 0;
        for (int cx = Math.floorDiv(is.x() - is.r() - 6, 16); cx <= Math.floorDiv(is.x() + is.r() + 6, 16); cx++)
            for (int cz = Math.floorDiv(is.z() - is.r() - 6, 16); cz <= Math.floorDiv(is.z() + is.r() + 6, 16); cz++) {
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
                MarshintineHollowBiomes.generate(c, SEED);
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = yLo; y <= yHi; y++)
                    if (f.test(c.get(lx, y, lz) & 0xFF, c.meta(lx, y, lz), cx * 16 + lx, y, cz * 16 + lz)) n++;
            }
        return n;
    }

    static void biomes() {
        int[] count = new int[MarshintineHollowBiomes.NAMES.length]; int isles = 0;
        for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++)
            for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(SEED, gx, gz)) if (is != null) { count[is.biome()]++; isles++; }
        boolean all = true; for (int c : count) all &= c > 0;
        check(MarshintineHollowBiomes.NAMES.length == 9 && all, "nine biomes across " + isles + " isles: " + Arrays.toString(count));
        int seeds = 0; for (long s = 1; s <= 12; s++) { int[] k = new int[9]; for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++) for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(s, gx, gz)) if (is != null) k[is.biome()]++; boolean ok = true; for (int v : k) ok &= v > 0; if (ok) seeds++; }
        check(seeds >= 9, "most worlds have all nine within reach (" + seeds + " of 12 seeds)");
        Set<String> hz = new HashSet<>(); for (float[] h : MarshintineHollowBiomes.HAZE) hz.add(Arrays.toString(h));
        Set<Integer> sp = new HashSet<>(); for (int v : MarshintineHollowBiomes.SPORE) sp.add(v);
        check(MarshintineHollowBiomes.HAZE.length == 9 && hz.size() == 9 && sp.size() == 9, "every biome has its own haze and motes");
        check(MarshintineHollowBiomes.biomeAt(SEED, 3, 3) == MarshintineHollowBiomes.MOULDFEN, "the home island stays in the Mouldfen");
        check(MarshintineHollowDepths.moteRise(MarshintineHollowDepths.ASHEN_HUSH) < 0 && MarshintineHollowDepths.moteRise(MarshintineHollowDepths.GLOWMIRE) > 0
                && MarshintineHollowDepths.hushed(MarshintineHollowDepths.ASHEN_HUSH) && !MarshintineHollowDepths.hushed(MarshintineHollowDepths.GLOWMIRE),
                "ash falls (and the crackle hushes) in the Ashen Hush; spores rise elsewhere");
    }

    static void crystal() {
        MarshintineHollowBiomes.Isle is = find(MarshintineHollowDepths.CRYSTAL_SHELF, 14);
        check(is != null, "a big Crystal Shelf isle exists");
        if (is == null) return;
        int glass = count(is, is.y() - 20, is.y() + 40, (id, m, x, y, z) -> id == SH && m == MarshintineHollowDepths.S_VOIDGLASS);
        Set<Integer> tops = new HashSet<>();
        for (int dx = -is.r() / 2; dx <= is.r() / 2; dx++) for (int dz = -is.r() / 2; dz <= is.r() / 2; dz++) { int[] c = MarshintineHollowBiomes.column(SEED, is.x() + dx, is.z() + dz); if (c != null) tops.add(Math.floorMod(c[1] - is.y(), 3)); }
        check(glass > 25, "voidglass spires grow on the Crystal Shelf (" + glass + " blocks)");
        check(tops.size() == 1, "its ground lies in level shelves three blocks apart");
        int[] c = MarshintineHollowBiomes.column(SEED, is.x(), is.z());
        check(c != null && c[2] == 3, "the shelf is bare hollowstone");
    }

    static void ash() {
        MarshintineHollowBiomes.Isle is = find(MarshintineHollowDepths.ASHEN_HUSH, 14);
        check(is != null, "a big Ashen Hush isle exists");
        if (is == null) return;
        int stems = count(is, is.y() - 15, is.y() + 30, (id, m, x, y, z) -> id == SH && m == MarshintineHollowDepths.S_BLEACHED);
        int caps = count(is, is.y() - 15, is.y() + 30, (id, m, x, y, z) -> id == SH && (m == MarshintineHollowBiomes.S_GREY_CAP || m == MarshintineHollowBiomes.S_GLOOMCAP));
        int[] c = MarshintineHollowBiomes.column(SEED, is.x(), is.z());
        check(stems > 8 && caps == 0 && c != null && c[2] == 1, "the Ashen Hush is ash under bleached, capless stems (" + stems + " stem blocks, no caps)");
    }

    static void roots() {
        MarshintineHollowBiomes.Isle is = find(MarshintineHollowDepths.ROOTWOOD_HANG, 14);
        check(is != null, "a big Rootwood Hang isle exists");
        if (is == null) return;
        int below = count(is, is.y() - 60, is.y() + 2, (id, m, x, y, z) -> {
            if (id != SH || m != MarshintineHollowDepths.S_ROOTS) return false;
            int[] c = MarshintineHollowBiomes.column(SEED, x, z); return c != null && y < c[0];
        });
        int longest = 0;
        for (int dx = -is.r(); dx <= is.r(); dx++) { int[] c = MarshintineHollowBiomes.column(SEED, is.x() + dx, is.z()); if (c == null) continue;
            int cx = Math.floorDiv(is.x() + dx, 16), cz = Math.floorDiv(is.z(), 16); InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(ch, SEED);
            int lx = Math.floorMod(is.x() + dx, 16), lz = Math.floorMod(is.z(), 16), len = 0;
            for (int y = c[0] - 1; y > c[0] - 30 && (ch.get(lx, y, lz) & 0xFF) == SH && ch.meta(lx, y, lz) == MarshintineHollowDepths.S_ROOTS; y--) len++;
            longest = Math.max(longest, len); }
        check(below > 200 && longest >= 8, "roots hang in curtains under the isle (" + below + " blocks, longest " + longest + ")");
        int stems = count(is, is.y() - 5, is.y() + 30, (id, m, x, y, z) -> id == SH && m == MarshintineHollowBiomes.S_STEM);
        check(stems > 10, "tall fungal stems stand on top (" + stems + ")");
    }

    static void mire() {
        MarshintineHollowBiomes.Isle is = find(MarshintineHollowDepths.GLOWMIRE, 14);
        check(is != null, "a big Glowmire isle exists");
        if (is == null) return;
        int moss = count(is, is.y() - 10, is.y() + 10, (id, m, x, y, z) -> id == SH && m == MarshintineHollowDepths.S_GLOWMOSS);
        int sprites = count(is, is.y() - 10, is.y() + 10, (id, m, x, y, z) -> id == MarshintineStates114.FLOWER_HOST);
        int spread = 0; for (int dx = -is.r() / 2; dx <= is.r() / 2; dx++) for (int dz = -is.r() / 2; dz <= is.r() / 2; dz++) { int[] c = MarshintineHollowBiomes.column(SEED, is.x() + dx, is.z() + dz); if (c != null) spread = Math.max(spread, Math.abs(c[1] - is.y())); }
        check(moss > 150 && sprites > 40, "the Glowmire is glowing moss thick with small growth (" + moss + " moss, " + sprites + " plants)");
        check(spread <= 3, "and lies low and flat (" + spread + " blocks of relief)");
        // pools are walled in: every water block has water or solid ground on all four sides and below
        int water = 0, leaks = 0;
        for (long s = 1; s <= 30 && water < 20; s++) {
            for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++) for (MarshintineHollowBiomes.Isle m : MarshintineHollowBiomes.islesOf(s, gx, gz)) {
                if (m == null || m.biome() != MarshintineHollowDepths.GLOWMIRE || m.r() < 12) continue;
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(Math.floorDiv(m.x(), 16), Math.floorDiv(m.z(), 16));
                MarshintineHollowBiomes.generate(c, s);
                for (int lx = 1; lx < 15; lx++) for (int lz = 1; lz < 15; lz++) for (int y = m.y() - 6; y < m.y() + 6; y++) {
                    if ((c.get(lx, y, lz) & 0xFF) != MarshintineGameApp.WATER) continue;
                    water++;
                    if (c.get(lx, y - 1, lz) == 0 || c.get(lx + 1, y, lz) == 0 || c.get(lx - 1, y, lz) == 0 || c.get(lx, y, lz + 1) == 0 || c.get(lx, y, lz - 1) == 0) leaks++;
                }
            }
        }
        check(water > 0 && leaks == 0, "still pools lie in the moss and none can spill into the void (" + water + " water, " + leaks + " open sides)");
    }

    static void blocks() {
        int[] items = {MarshintineHollowDepths.HANGING_ROOTS, MarshintineHollowDepths.VOIDGLASS, MarshintineHollowDepths.GLOWMIRE_MOSS, MarshintineHollowDepths.BLEACHED_STEM};
        int[] states = {MarshintineHollowDepths.S_ROOTS, MarshintineHollowDepths.S_VOIDGLASS, MarshintineHollowDepths.S_GLOWMOSS, MarshintineHollowDepths.S_BLEACHED};
        boolean ok = MarshintineItemRegistry.LAST_EXTRA >= 439;
        for (int i = 0; i < 4; i++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(items[i]);
            ok &= d != null && MarshintineStates114.dropFor(SH, states[i]) == items[i] && MarshintineStates114.cubeTile(SH, states[i], 0) != null && MarshintineStates114.cubeTile(SH, states[i], 2) != null;
            int lit = 0; for (int p : MarshintineHollowDepths.icon16(items[i])) if ((p >>> 24) != 0) lit++;
            ok &= lit > 100;
        }
        check(ok, "items 436..439 are registered, placeable as states 36..39, drop themselves, and have tiles and icons");
        boolean art = true;
        for (int t = MarshintineHollowDepths.FIRST_TILE; t <= MarshintineHollowDepths.LAST_TILE; t++) for (int p : MarshintineHollowDepths.terrain16(t)) art &= p != 0xFFFF00FF;
        check(art, "all six new tiles are painted");
        check(MarshintineHollowDepths.lightAs(MarshintineHollowDepths.S_VOIDGLASS) > 0 && MarshintineHollowDepths.lightAs(MarshintineHollowDepths.S_GLOWMOSS) > 0 && MarshintineHollowDepths.lightAs(MarshintineHollowDepths.S_ROOTS) == 0,
                "voidglass and glowmire moss glow");
        check(MarshintineTools121.requiredTier((byte) SH, MarshintineHollowDepths.S_VOIDGLASS) == 3, "voidglass needs an iron-tier pick, like rose crystal");
        int[] planks = MarshintineHollowDepths.recipe(new int[]{439, 439, 439, 439}, 2, 2), lamp = MarshintineHollowDepths.recipe(new int[]{437, 13}, 2, 1), ladder = MarshintineHollowDepths.recipe(new int[]{436, 436, 436}, 3, 1);
        check(planks != null && planks[0] == 10 && planks[1] == 4 && lamp != null && lamp[0] == 49 && ladder != null && ladder[0] == 70, "recipes: stem planks, a voidglass lamp, root ladders");
    }

    static void wiring() throws Exception {
        String hb = src("MarshintineHollowBiomes.java"), mb = src("MarshintineMeshBuilder.java"), app = src("MarshintineGameApp.java"), vg = src("MarshintineVeilGlue.java"), bm = src("BetaMenuSystem.java");
        check(hb.contains("MarshintineHollowDepths.decorate(c, seed)") && hb.contains("MarshintineHollowDepths.plants(") && mb.contains("MarshintineHollowDepths.lightAs("), "generation and lighting call the new biomes");
        check(app.contains("MarshintineHollowDepths.moteRise(hb)") && app.contains("MarshintineHollowDepths.GLOWMIRE -> \"gloomcap\"") && vg.contains("NAMES.length)"), "motes, music and the all-biomes advancement know all nine");
        check(bm.contains("MarshintineHollowDepths.recipe(p, h, w)"), "the crafting grid knows the new recipes");
        check(app.contains("chilled = !warm && veil.dimension == MarshintineMistyVeil.OVERWORLD && currentBiome != null"), "fix: the cold only bites in the overworld (no frost in the Veil or the Hollow)");
        String it = Files.readString(ROOT.resolve("data/marshintine_items.rbis")), rc = Files.readString(ROOT.resolve("data/marshintine_recipes.rbis"));
        check(it.contains("id: 439, key: \"bleached_stem\"") && rc.contains("marshintine:voidglass_lamp") && rc.contains("marshintine:rose_torch") && rc.contains("marshintine:timber_ladder"), "the RBIScript data lists them");
    }
}
