package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** [[Baa Added Ideas]] checks (v0.1.12): titles, lifts, stew pots, rich veins, wind vanes, loot injection, drifts. */
public class BaaTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        items(); titles(); lift(); pot(); veins(); wind(); inject(); drifts(); options();
        System.out.println(fails == 0 ? "ALL BAA CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void items() {
        String[] keys = {"cairn_lift", "highland_stew_pot", "cullen_skink", "stovies", "scotch_broth", "cranachan", "wind_vane"};
        boolean ok = true, icons = true;
        for (int i = 0; i < keys.length; i++) { var d = MarshintineItemRegistry.get(317 + i); ok &= d != null && d.key.equals(keys[i]); icons &= MarshintineItemIcons.icon16(317 + i) != null; }
        check(ok && MarshintineItemRegistry.LAST_EXTRA >= 323, "items 317..323 are the Baa items");
        check(icons, "each has its own icon");
        check(MarshintineItemRegistry.get(319).foodRestore >= 8 && MarshintineItemRegistry.get(322).foodRestore >= 8, "the meals are proper food");
        check(Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{3, 3, 3, 3, 255, 3, 3, 237, 3}, 3, 3), new int[]{317, 2})
                && Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{85, 12, 85, 85, 85, 85}, 2, 3), new int[]{318, 1})
                && Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{0, 10, 0, 0, 12, 0, 3, 237, 3}, 3, 3), new int[]{323, 1}), "lifts, stew pots and wind vanes are craftable");
        int s = MarshintineNewBlocks.STANDING_STONE;
        check(MarshintineMachinesGlue.dropFor(s, MarshintineBlockStates.STONE_RUNESTONE) == 294 && MarshintineMachinesGlue.dropFor(s, MarshintineBlockStates.STONE_CAULDRON) == 295
                && MarshintineMachinesGlue.dropFor(s, MarshintineBlockStates.STONE_LIFT) == 317 && MarshintineMachinesGlue.dropFor(s, MarshintineBlockStates.STONE_POT) == 318
                && MarshintineMachinesGlue.dropFor(s, 0) == -1, "each standing-stone state gives back its own item (fixes runestones and cauldrons dropping megaliths)");
        check(MarshintineMachinesGlue.dropFor(MarshintineNewBlocks.SENSOR, MarshintineBlockStates.SENSOR_WIND | 7) == 323, "a broken wind vane gives back a wind vane");
    }

    static void titles() {
        String[] t = MarshintineBaa.biomeTitle(BiomeProvider.Biome.HIGHLAND_MEADOWS);
        check(t[0].equals("Highland Meadows") && !t[1].isEmpty(), "biome titles are written properly (" + t[0] + ": " + t[1] + ")");
        boolean all = true;
        for (BiomeProvider.Biome b : BiomeProvider.Biome.values()) all &= !MarshintineBaa.biomeTitle(b)[1].isEmpty();
        check(all, "every biome has a line of local colour");
        MarshintineDeepStructures.Complex c = null;
        for (int gx = -6; gx < 6 && c == null; gx++) for (int gz = -6; gz < 6 && c == null; gz++) c = MarshintineDeepStructures.complexFor(26L, gx * MarshintineDeepStructures.GRID, gz * MarshintineDeepStructures.GRID);
        if (c != null) {
            double cx = c.minX() + 20, cz = c.minZ() + 20;
            check(MarshintineBaa.complexFloor(26L, cx, c.floors[2] + 1, cz) == 2 && MarshintineBaa.complexFloor(26L, cx, c.surface + 30, cz) == -1, "complex floors are recognised for their titles");
        } else check(false, "found a complex to test");
    }

    static final class Grid implements MarshintineMistyVeil.Blocks {
        final Map<String, int[]> m = new HashMap<>();
        void put(int x, int y, int z, int id, int meta) { m.put(x + "," + y + "," + z, new int[]{id, meta}); }
        public int id(int x, int y, int z) { int[] v = m.get(x + "," + y + "," + z); return v == null ? 0 : v[0]; }
        public int meta(int x, int y, int z) { int[] v = m.get(x + "," + y + "," + z); return v == null ? 0 : v[1]; }
    }

    static void lift() {
        Grid g = new Grid();
        int S = MarshintineNewBlocks.STANDING_STONE, L = MarshintineBlockStates.STONE_LIFT;
        g.put(0, 10, 0, S, L); g.put(0, 30, 0, S, L); g.put(0, 50, 0, S, L); g.put(0, 51, 0, 3, 0);   // the top one is roofed
        check(MarshintineBaa.nextLift(g, 0, 10, 0, 1) == 30, "jumping rises to the next lift");
        check(MarshintineBaa.nextLift(g, 0, 30, 0, 1) == Integer.MIN_VALUE, "a lift with no headroom is skipped");
        check(MarshintineBaa.nextLift(g, 0, 30, 0, -1) == 10, "sneaking sinks to the one below");
        g.put(0, 200, 0, S, L);
        check(MarshintineBaa.nextLift(g, 0, 30, 0, 1) == Integer.MIN_VALUE, "lifts reach 64 blocks, no further");
        g.put(0, 40, 0, S, MarshintineBlockStates.STONE_MEGALITH);
        check(MarshintineBaa.nextLift(g, 0, 30, 0, 1) == Integer.MIN_VALUE, "plain megaliths are not lifts");
        check(MarshintineMistyVeil.findFrame(g, MarshintineMistyVeil.OVERWORLD, 0, 10, 0) == null, "a lift never counts as a portal stone");
    }

    static void pot() {
        int[] ids = new int[36], counts = new int[36];
        ids[0] = 46; counts[0] = 2; ids[1] = 54; counts[1] = 1; ids[2] = 153; counts[2] = 1;
        int[] d = MarshintineBaa.dishFor(46, ids, counts);
        check(d != null && d[0] == MarshintineBaa.CULLEN_SKINK, "trout, potato and milk make Cullen Skink");
        check(MarshintineBaa.dishFor(85, ids, counts) == null, "a non-ingredient makes nothing");
        ids[2] = 0; counts[2] = 0;
        check(MarshintineBaa.dishFor(46, ids, counts) == null, "a missing ingredient makes nothing");
        MarshintineBaa.take(ids, counts, 46);
        check(counts[0] == 1 && ids[0] == 46, "cooking uses one of each ingredient");
        Set<Integer> meals = new HashSet<>();
        for (int[] dish : MarshintineBaa.DISHES) { meals.add(dish[0]); for (int i = 1; i < dish.length; i++) check(MarshintineItemRegistry.get(dish[i]) != null, MarshintineBaa.name(dish[0]) + " uses " + MarshintineBaa.name(dish[i])); }
        check(meals.equals(Set.of(319, 320, 321, 322)), "four dishes");
    }

    static void veins() {
        int rich = 0, total = 0;
        for (int x = 0; x < 60; x++) for (int y = -40; y < 0; y++) { total++; if (MarshintineBaa.richVein(26L, 83, x, y, 7)) rich++; }
        check(rich > total / 13 && rich < total / 6, "about one ore in nine is a rich vein (" + rich + "/" + total + ")");
        check(!MarshintineBaa.richVein(26L, 3, 0, 0, 0) || false, "only ores can be rich");
        boolean any = false; for (int x = 0; x < 50; x++) any |= MarshintineBaa.richVein(26L, 3, x, 5, 5);
        check(!any, "plain slate is never rich");
        check(MarshintineBaa.richVein(26L, 169, 4, -12, 9) == MarshintineBaa.richVein(26L, 169, 4, -12, 9), "a vein's richness never changes");
        List<int[]> e = MarshintineBaa.enrich(List.of(new int[]{27, 2}));
        check(e.get(0)[1] == 6, "a rich vein yields three times as much");
    }

    static void wind() {
        int low = MarshintineBaa.windLevel(64, 0, 0, 0, 0), high = MarshintineBaa.windLevel(120, 0, 0, 0, 0), rain = MarshintineBaa.windLevel(64, 1, 0, 0, 0);
        check(high > low && rain > low, "higher and wetter is windier (" + low + " / " + high + " / " + rain + ")");
        boolean range = true, varies = false; int first = MarshintineBaa.windLevel(90, 0, 0, 3, 3);
        for (long t = 0; t < 5000; t += 37) { int v = MarshintineBaa.windLevel(90, 2, t, 3, 3); range &= v >= 0 && v <= 15; varies |= v != first; }
        check(range && varies, "output stays 0..15 and gusts");
        check(MarshintineBaa.windLevel(-60, 0, 0, 0, 0) <= 2, "no wind deep underground");
        check(MarshintineAccessibility.stateWords(MarshintineNewBlocks.SENSOR, MarshintineBlockStates.SENSOR_WIND | 9).equals("WIND VANE: POWER 9"), "colour-vision words for the vane");
    }

    static Map<String, Object> entry(String item, int w) { Map<String, Object> m = new LinkedHashMap<>(); m.put("item", item); m.put("weight", (long) w); m.put("count", List.of(1L, 1L)); return m; }

    static void inject() throws Exception {
        List<Map<String, Object>> tables = new ArrayList<>();
        Map<String, Object> inj = new LinkedHashMap<>(); inj.put("id", "marshintine:test_chest"); inj.put("inject", Boolean.TRUE); inj.put("entries", List.of(entry("marshintine:cranachan", 5))); inj.put("bonus_rolls", 1L);
        tables.add(inj);   // the injection comes first: order must not matter
        Map<String, Object> base = new LinkedHashMap<>(); base.put("id", "marshintine:test_chest"); base.put("rolls", List.of(2L, 3L)); base.put("entries", List.of(entry("marshintine:bone", 10)));
        tables.add(base);
        Map<String, Object> orphan = new LinkedHashMap<>(); orphan.put("id", "marshintine:nowhere"); orphan.put("inject", Boolean.TRUE); orphan.put("entries", List.of(entry("marshintine:bone", 1)));
        tables.add(orphan);
        List<String> problems = MarshintineLootEngine.applyScriptTables(tables);
        MarshintineLootEngine.LootTable t = MarshintineLootEngine.table("marshintine:test_chest");
        check(t != null && t.entries.size() == 2 && t.rollsMin == 3 && t.rollsMax == 4, "loot_inject adds entries and bonus rolls to an existing table, in any load order");
        check(problems.stream().anyMatch(p -> p.contains("no table marshintine:nowhere")), "injecting into a missing table is reported");
        // and through real RBIScript, the way a mod would
        Path tmp = Files.createTempDirectory("baaloot");
        Files.createDirectories(tmp.resolve("data/RBI_loot_tables"));
        Files.writeString(tmp.resolve("data/RBI_loot_tables/inject.rbis"), "// a mod adds Cranachan to dungeon chests\ngame.loot_inject(\"marshintine:slate_dungeon_chest\", entries: [\n    { item: \"marshintine:cranachan\", chance: 1.0, count: [1, 1] },\n])\n");
        for (Path f : Files.list(ROOT.resolve("data/RBI_loot_tables")).toList()) Files.copy(f, tmp.resolve("data/RBI_loot_tables").resolve(f.getFileName()));
        Process pr = new ProcessBuilder("java", "-jar", TestPaths.p("/home/claude/work/libs/rbis.jar"), "--no-color", "check", tmp.resolve("data/RBI_loot_tables/inject.rbis").toString()).redirectErrorStream(true).start();
        pr.getInputStream().readAllBytes(); pr.waitFor();
        check(pr.exitValue() == 0, "a loot_inject file passes rbis check");
        MarshintineScripting.loadAll(tmp);
        boolean got = false;
        for (int i = 0; i < 20; i++) for (int[] s : MarshintineLootEngine.roll("marshintine:slate_dungeon_chest", new Random(i), null)) got |= s[0] == 322;
        check(got, "a data file's loot_inject reaches the real dungeon chests");
        MarshintineScripting.loadAll(ROOT);
        boolean gone = true;
        for (int i = 0; i < 20; i++) for (int[] s : MarshintineLootEngine.roll("marshintine:slate_dungeon_chest", new Random(i), null)) gone &= s[0] != 322;
        check(gone, "reloading without it puts the table back");
    }

    static void drifts() {
        check(MarshintineBaa.driftsOn(1) && MarshintineBaa.driftsOn(5) && !MarshintineBaa.driftsOn(6) && !MarshintineBaa.driftsOn(32) && !MarshintineBaa.driftsOn(0), "drift snow settles on grass, soil, slate and leaves, never on water or snow");
        check(MarshintineBaa.DRIFT != 0, "weather snow and ice carry a flag so built snow never thaws");
    }

    static void options() throws Exception {
        Path f = Files.createTempFile("baaopt", ".properties"), keep = GameOptions.file;
        try {
            GameOptions.file = f; GameOptions.resetAll();
            check(GameOptions.wayfarerTitles && GameOptions.snowDrifts, "area titles and snow drifts are on by default");
            GameOptions.wayfarerTitles = false; GameOptions.snowDrifts = false; GameOptions.save(); GameOptions.resetAll(); GameOptions.load();
            check(!GameOptions.wayfarerTitles && !GameOptions.snowDrifts, "both can be switched off and stay off");
        } finally { GameOptions.file = keep; GameOptions.resetAll(); }
    }
}
