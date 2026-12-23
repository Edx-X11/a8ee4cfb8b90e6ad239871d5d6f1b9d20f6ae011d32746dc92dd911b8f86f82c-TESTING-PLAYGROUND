package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.*;

/** v0.1.95 Helping Hands: the recipe guide finds what you can make and fills the grid; wolves spawn again. */
public class V0195GuideAndWolvesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static boolean live(List<String> lines, String code) {
        for (String l : lines) { int i = l.indexOf(code); if (i < 0) continue; int c = l.indexOf("//"); if (c < 0 || c > i) { int b = l.lastIndexOf("/*", i), e = l.lastIndexOf("*/", i); if (b < 0 || e > b) return true; } }
        return false;
    }
    static Map<Integer, Integer> have(int... kv) { Map<Integer, Integer> m = new HashMap<>(); for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]); return m; }
    static MarshintineRecipeGuide.Recipe find(List<MarshintineRecipeGuide.Recipe> l, int out) { for (MarshintineRecipeGuide.Recipe r : l) if (r.out() == out) return r; return null; }

    public static void main(String[] a) throws Exception {
        MarshintineRecipeGuide.Matcher m = BetaMenuSystem::probeRecipe;

        // ---- discovery ----
        List<MarshintineRecipeGuide.Recipe> logs = MarshintineRecipeGuide.discover(have(4, 3), m);
        MarshintineRecipeGuide.Recipe planks = find(logs, 10);
        check(planks != null && planks.outCount() == 4 && planks.small(), "a log shows four planks, made in the 2x2 grid");
        List<MarshintineRecipeGuide.Recipe> wood = MarshintineRecipeGuide.discover(have(10, 12, 12, 6, 7, 2), m);
        check(find(wood, 11) != null && find(wood, 11).small(), "planks show the workbench (2x2)");
        check(find(wood, 12) != null, "and sticks");
        check(find(wood, 13) != null, "crystal and a stick show torches");
        check(find(wood, 15) != null && !find(wood, 15).small(), "the wooden pickaxe is listed as a workbench recipe");
        check(find(wood, 14) != null, "ten planks show the chest (it takes eight)");
        List<MarshintineRecipeGuide.Recipe> sky = MarshintineRecipeGuide.discover(have(142, 3, 85, 1), m);
        check(find(sky, MarshintineSky.SKY_KEY) != null, "three feathers and an iron ingot show the Sky Key (shapeless)");
        check(find(MarshintineRecipeGuide.discover(have(142, 2, 85, 1), m), MarshintineSky.SKY_KEY) == null, "two feathers are not enough");
        check(MarshintineRecipeGuide.discover(have(), m).isEmpty(), "an empty inventory lists nothing");
        check(sky.stream().filter(r -> r.out() == MarshintineSky.SKY_KEY).count() == 1, "a shapeless recipe is listed once, not once per layout");

        // every listed layout really crafts
        boolean allReal = true;
        for (MarshintineRecipeGuide.Recipe r : wood) { int[] res = BetaMenuSystem.probeRecipe(r.grid()); if (res == null || res[0] != r.out()) allReal = false; }
        check(allReal, "every listed layout really crafts what it says");

        // ---- sets ----
        check(MarshintineRecipeGuide.sets(planks, have(4, 3), 64) == 3, "three logs make planks three times");
        check(MarshintineRecipeGuide.sets(find(wood, 11), have(10, 12), 64) == 3, "twelve planks make three workbenches");
        check(MarshintineRecipeGuide.sets(find(wood, 11), have(10, 12), 2) == 2, "capped by the limit");

        // ---- fill ----
        int[] inv = new int[36], cnt = new int[36], tg = new int[36];
        inv[0] = 10; cnt[0] = 5; inv[5] = 10; cnt[5] = 7;
        int[] g = new int[4], gc = new int[4], gt = new int[4];
        check(MarshintineRecipeGuide.fill(find(wood, 11), 1, 2, g, gc, gt, inv, cnt, tg), "one workbench fills the 2x2 grid");
        check(g[0] == 10 && g[1] == 10 && g[2] == 10 && g[3] == 10 && gc[0] == 1 && gc[3] == 1, "with a plank in each cell");
        check(cnt[0] + cnt[5] == 8, "taken from the inventory");
        BetaMenuSystem menu = new BetaMenuSystem(Path.of("."));
        System.arraycopy(g, 0, menu.craftGrid, 0, 4); System.arraycopy(gc, 0, menu.craftCounts, 0, 4);
        check(menu.getCraftResult()[0] == 11, "and the grid then crafts a workbench");
        check(!MarshintineRecipeGuide.fill(find(wood, 11), 1, 2, g, gc, gt, inv, cnt, tg), "a full grid is not filled over");
        int[] g2 = new int[4], gc2 = new int[4], gt2 = new int[4];
        check(MarshintineRecipeGuide.fill(find(wood, 11), 2, 2, g2, gc2, gt2, inv, cnt, tg) && gc2[0] == 2 && cnt[0] + cnt[5] == 0, "shift fills two sets with the last eight planks");
        int[] g3 = new int[4], gc3 = new int[4], gt3 = new int[4];
        check(!MarshintineRecipeGuide.fill(find(wood, 11), 1, 2, g3, gc3, gt3, inv, cnt, tg) && g3[0] == 0, "with nothing left, nothing moves");
        int[] t9 = new int[9], tc9 = new int[9], tt9 = new int[9];
        int[] inv2 = new int[36], cnt2 = new int[36], tg2 = new int[36]; inv2[0] = 10; cnt2[0] = 3; inv2[1] = 12; cnt2[1] = 2;
        check(!MarshintineRecipeGuide.fill(find(wood, 15), 1, 2, new int[4], new int[4], new int[4], inv2, cnt2, tg2), "a workbench recipe never goes in the 2x2 grid");
        check(MarshintineRecipeGuide.fill(find(wood, 15), 1, 3, t9, tc9, tt9, inv2, cnt2, tg2) && BetaMenuSystem.probeRecipe(t9)[0] == 15, "but fills the workbench grid and crafts the pickaxe");
        // worn or enchanted stacks are used last
        int[] inv3 = new int[36], cnt3 = new int[36], tg3 = new int[36];
        inv3[0] = 4; cnt3[0] = 1; tg3[0] = 77; inv3[1] = 4; cnt3[1] = 1;
        int[] g4 = new int[4], gc4 = new int[4], gt4 = new int[4];
        check(MarshintineRecipeGuide.fill(planks, 1, 2, g4, gc4, gt4, inv3, cnt3, tg3) && gt4[0] == 0 && cnt3[0] == 1, "plain stacks are used before tagged ones");

        // ---- the shape table covers the recipe code ----
        Set<String> shapes = new HashSet<>(Arrays.asList(MarshintineRecipeGuide.SHAPES));
        Pattern eqp = Pattern.compile("\\beq\\(\\s*p\\s*,((?:[^()]|\\([^()]*\\))*)\\)");
        int missing = 0; String firstMissing = "";
        try (var files = Files.list(Path.of("src/main/java/xyz/etworks/marshintine"))) {
            for (Path f : (Iterable<Path>) files::iterator) {
                if (!f.toString().endsWith(".java")) continue;
                Matcher mm = eqp.matcher(Files.readString(f));
                while (mm.find()) {
                    String[] args = mm.group(1).split(",");
                    int len = args.length;
                    if (len != 1 && len != 2 && len != 3 && len != 4 && len != 6 && len != 9) continue;
                    Map<String, Character> roles = new LinkedHashMap<>(); StringBuilder sb = new StringBuilder();
                    for (String s : args) { s = s.trim(); if (s.equals("0")) sb.append('.'); else sb.append(roles.computeIfAbsent(s, k -> (char) ('A' + roles.size()))); }
                    int[][] hw = switch (len) { case 1 -> new int[][]{{1, 1}}; case 2 -> new int[][]{{1, 2}, {2, 1}}; case 3 -> new int[][]{{1, 3}, {3, 1}}; case 4 -> new int[][]{{2, 2}}; case 6 -> new int[][]{{2, 3}, {3, 2}}; default -> new int[][]{{3, 3}}; };
                    for (int[] d : hw) { String k = "" + d[0] + d[1] + sb; if (!shapes.contains(k)) { missing++; if (firstMissing.isEmpty()) firstMissing = f.getFileName() + " " + k; } }
                }
            }
        }
        check(missing == 0, "every recipe shape in the code is in the guide's table" + (missing > 0 ? " (missing " + firstMissing + ")" : ""));

        // ---- a busy inventory searches quickly ----
        Map<Integer, Integer> busy = new HashMap<>();
        int[] kinds = {1, 2, 3, 4, 7, 10, 12, 13, 14, 25, 30, 57, 85, 87, 98, 99, 142, 150, 155, 184, 194, 3, 63, 94, 232};
        for (int k : kinds) busy.put(k, 64);
        long t0 = System.nanoTime();
        List<MarshintineRecipeGuide.Recipe> big = MarshintineRecipeGuide.discover(busy, m);
        double secs = (System.nanoTime() - t0) / 1e9;
        System.out.println("  busy inventory: " + big.size() + " recipes in " + String.format("%.2f", secs) + " s");
        check(big.size() > 30, "a busy inventory lists many recipes (" + big.size() + ")");
        check(secs < 20, "and the search finishes in good time on a slow machine");

        // ---- the UI is wired in ----
        List<String> b = Files.readAllLines(Path.of("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java"));
        check(live(b, "drawRecipeGuide(bx, by);"), "the guide is drawn");
        check(live(b, "clickRecipeGuide(mx, my, px0 - 208, py0)"), "clicks reach it");
        check(live(b, "guideScroll += yoff > 0 ? -1"), "and the wheel scrolls it");
        check(b.stream().noneMatch(l -> l.contains("\"8 SLATE -> ROSE KILN\"")), "the old fixed list is gone");

        // ---- wolves ----
        check(MarshintineWolfPacks.wolfBiome(BiomeProvider.Biome.SNOWY_SPRUCE_FOREST) && MarshintineWolfPacks.wolfBiome(BiomeProvider.Biome.MOSSY_TANGLEWOOD)
                && MarshintineWolfPacks.wolfBiome(BiomeProvider.Biome.OLD_GROWTH_WOODLAND) && MarshintineWolfPacks.wolfBiome(BiomeProvider.Biome.SNOWY_WOODLAND), "wolves roam the spruce, tanglewood, old growth and snowy woods");
        check(!MarshintineWolfPacks.wolfBiome(BiomeProvider.Biome.TEMPERATE_SEA) && !MarshintineWolfPacks.wolfBiome(BiomeProvider.Biome.GOLDEN_DUNES) && !MarshintineWolfPacks.wolfBiome(null), "but not the sea or the dunes");
        int wooded = 0, land = 0; Random rr = new Random(7);
        for (int i = 0; i < 3000; i++) { BiomeProvider.Biome bb = BiomeProvider.getBiomeAt(12345L, rr.nextInt(40000) - 20000, rr.nextInt(40000) - 20000); if (!bb.name().contains("SEA")) { land++; if (MarshintineWolfPacks.wolfBiome(bb)) wooded++; } }
        System.out.println("  wolf country: " + wooded + " of " + land + " land samples");
        check(wooded * 100 / Math.max(1, land) >= 20, "wolf country is at least a fifth of the land (it was about 6%)");
        check(MarshintineWolfPacks.groundOk(1) && MarshintineWolfPacks.groundOk(MarshintineItemRegistry.HIGHLAND_SNOW) && !MarshintineWolfPacks.groundOk(6) && !MarshintineWolfPacks.groundOk(0), "wolves stand on grass and snow, not water or air");
        boolean sizes = true; for (int r = 0; r < 9; r++) { int s = MarshintineWolfPacks.packSize(r); if (s < 2 || s > 4) sizes = false; }
        check(sizes, "packs are two to four wolves");
        check(MarshintineWolfPacks.MAX_MOBS > 18, "packs are not crowded out by sheep and cattle (the old roll stopped at twelve creatures)");
        List<String> gapp = Files.readAllLines(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(live(gapp, "spawnWolfPacks(dt);"), "the pack roll runs every tick");
        check(live(gapp, "if (!MarshintineWolfPacks.wolfBiome(BiomeProvider.getBiomeAt(activeRealmSeed, bx, bz))) return;"), "and checks the biome");
        check(live(gapp, "veil.dimension != 0) return;"), "only in the Highlands");

        System.out.println(fails == 0 ? "ALL " + n + " V0195 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
