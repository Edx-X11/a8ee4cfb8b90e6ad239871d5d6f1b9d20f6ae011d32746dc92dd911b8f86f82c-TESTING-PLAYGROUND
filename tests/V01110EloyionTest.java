package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.110 the Eloyion: statues in the tower, the Crown's Sky Forge, the Eloyion Wings, the Harvester's set and the parchments. */
public class V01110EloyionTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<Long, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static long seed;
    static InfiniteChunkWorld.Chunk chunk(int cx, int cz) { return CH.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; }); }
    static int id(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }
    static int meta(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).meta(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }

    public static void main(String[] a) throws Exception {
        String[] names = {"HARVESTER'S HELMET", "HARVESTER'S CHESTPLATE", "HARVESTER'S LEGGINGS", "HARVESTER'S BOOTS", "ELOYION WINGS"};
        boolean named = true, icons = true;
        for (int i = 0; i < 5; i++) { var d = MarshintineItemRegistry.get(566 + i); named &= d != null && names[i].equals(d.displayName) && "ARMOR".equals(d.toolClass); icons &= MarshintineAtlasExt2.icon16(566 + i) != null; }
        check(named && MarshintineItemRegistry.LAST_EXTRA == 570, "items 566..570: the Harvester's set and the Eloyion Wings");
        check(icons, "each has an icon");
        boolean slots = true; for (int i = 0; i < 4; i++) slots &= MarshintineCombatGear.slotOf(566 + i) == i;
        check(slots && MarshintineCombatGear.slotOf(570) == 1, "the set fills the four slots; the wings go in the chest slot");
        int[][] shapes = {{558, 558, 558, 558, 0, 558}, {558, 0, 558, 558, 558, 558, 558, 558, 558}, {558, 558, 558, 558, 0, 558, 558, 0, 558}, {558, 0, 558, 558, 0, 558}};
        int[] hs = {2, 3, 3, 2}; boolean rec = true;
        for (int s = 0; s < 4; s++) { int[] o = BetaMenuSystem.armourRecipe(shapes[s], hs[s], 3); rec &= o != null && o[0] == 566 + s; }
        check(rec, "bloomgrain in the armour patterns weaves the Harvester's set");
        String ids = Files.readString(Path.of("IDS.md")), items = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int i = 566; i <= 570; i++) listed &= ids.contains("| " + i + " |") && items.contains("id: " + i + ",");
        check(listed, "IDS.md and the items data list all five");

        // the Harvester's set
        int[] none = {0, 0, 0, 0}, two = {566, 567, 0, 0}, full = {566, 567, 568, 569};
        check(MarshintineEloyion.doubleChance(none) == 0 && Math.abs(MarshintineEloyion.doubleChance(two) - 0.30) < 1e-9 && MarshintineEloyion.doubleChance(full) == 0.75, "15% a piece, 75% for the whole set");
        Random rng = new Random(4); int doubled = 0; for (int i = 0; i < 10000; i++) if (MarshintineEloyion.harvestMultiplier(full, rng) == 2) doubled++;
        int plain = 0; for (int i = 0; i < 1000; i++) if (MarshintineEloyion.harvestMultiplier(none, rng) != 1) plain++;
        check(doubled > 7200 && doubled < 7800 && plain == 0, "the full set doubles about three harvests in four (" + doubled + "/10000); bare-handed, never");
        check(MarshintineEloyion.harvesterPieces(new int[]{567, 566, 0, 0}) == 0, "pieces count only in their own slots");

        // the wings
        int[] wings = {0, 570, 0, 0};
        check(MarshintineEloyion.wingsOn(wings) && !MarshintineEloyion.wingsOn(full) && MarshintineEloyion.mayFly(false, false, wings) && !MarshintineEloyion.mayFly(false, false, full) && MarshintineEloyion.mayFly(true, false, none), "the wings let you fly in Survival; without them only Creative and Spectator do");
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(g.contains("(creative || (menu != null && MarshintineEloyion.wingsOn(menu.armorIds))) && !spectator && jumpTapTimer > 0f") && g.contains("if (!MarshintineEloyion.mayFly(creative, spectator, menu == null ? null : menu.armorIds)) flying = false;"), "two taps of jump take off; taking the wings off lands you");
        check(g.contains("if (flying) peakFallY = py;"), "flying never builds up fall damage");
        int hooks = 0; for (String h : new String[]{"s[1] * (MarshintineFarm.age(lastBrokenMeta) >= MarshintineFarm.RIPE ? MarshintineEloyion.harvestMultiplier", "dropItem(x, y, z, s[0], s[1] * hv)", "gb * MarshintineEloyion.harvestMultiplier", "MarshintineSkyFarm.BLOOM_SEEDS, MarshintineEloyion.harvestMultiplier", "BARLEY_SEEDS, MarshintineEloyion.harvestMultiplier", "harvest[1] * hvm"}) if (g.contains(h)) hooks++;
        check(hooks == 6, "the set's luck reaches every harvest: crops broken and picked, glow berries, seeds from ferns and grass, the old crops (" + hooks + "/6)");
        String data = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        int crown = data.indexOf("game.loot_table(\"marshintine:tower_crown\""), rel = data.indexOf("game.loot_table(\"marshintine:shattered_tower\"");
        check(data.indexOf("marshintine:eloyion_wings\",  chance: 0.12", crown) > crown && data.indexOf("marshintine:eloyion_wings\",  chance: 0.01", rel) > rel && data.indexOf("eloyion_wings") >= data.indexOf("game.loot_table(\"marshintine:crypt_of_eons_heart\""), "the wings lie in the Crown Treasury (12% a chest) and almost never in a reliquary (1%)");
        int elsewhere = 0, i0 = 0; while ((i0 = data.indexOf("eloyion_wings", i0 + 1)) > 0) elsewhere++;
        check(elsewhere == 3 && data.contains("marshintine:crypt_of_eons_heart"), "and elsewhere only at the Heart of Eons (v0.1.111)");

        // the statues and the crown
        seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 163 && st.genVersion >= 163, "new realms generate at version 163 (the Eloyion)");
        MarshintineShatteredTower.Tower t = MarshintineShatteredTower.tower(seed);
        int galleries = 0, statues = 0, standing = 0, wingsOk = 0, clearStair = 0;
        for (int y = -80; y < MarshintineShatteredTower.CROWN; y += 40) {
            List<double[]> ss = MarshintineEloyion.statues(t, y);
            if (!ss.isEmpty()) galleries++;
            for (double[] s : ss) {
                statues++;
                List<int[]> bl = MarshintineEloyion.statueBlocks(s);
                boolean all = true; for (int[] b : bl) all &= id(b[0], b[1], b[2]) == MarshintineStates114.STONE_HOST && meta(b[0], b[1], b[2]) == b[3];
                if (all) standing++;
                if (bl.stream().filter(b -> b[3] == MarshintineEonTemples.S_GOLD_BLOCK).count() == 2) wingsOk++;
                double r = Math.hypot(s[0] - t.x() - 0.5, s[2] - t.z() - 0.5);
                if (r < MarshintineShatteredTower.radius(y) - 7.5 && r > 4) clearStair++;
                if (id((int) Math.floor(s[0]), y, (int) Math.floor(s[2])) != MarshintineStates114.STONE_HOST) all = false;
            }
        }
        check(galleries >= 10 && statues == galleries * 4, galleries + " galleries, four stone Eloyion on each (" + statues + ")");
        check(standing == statues, "every statue stands in the generated tower (" + standing + "/" + statues + ")");
        check(wingsOk == statues, "each with its wings half-spread, gilded at the tips");
        check(clearStair == statues, "and none stands on the stair or in the heart");
        List<double[]> cs = MarshintineEloyion.statues(t, MarshintineShatteredTower.CROWN);
        boolean crownStand = cs.size() == 2; for (double[] s : cs) for (int[] b : MarshintineEloyion.statueBlocks(s)) crownStand &= id(b[0], b[1], b[2]) == MarshintineStates114.STONE_HOST && meta(b[0], b[1], b[2]) == b[3];
        check(crownStand, "two more guard the Crown Treasury");
        int[] f = MarshintineEloyion.crownForge(t);
        check(MarshintineSkyForge.isForge(id(f[0], f[1], f[2]), meta(f[0], f[1], f[2])), "the Crown's Sky Forge stands between the treasury chests");
        int[] heart = {t.x(), f[1], t.z()};
        check(id(heart[0], heart[1], heart[2]) != 0 && !MarshintineSkyForge.isForge(id(heart[0], heart[1], heart[2]), meta(heart[0], heart[1], heart[2])), "and the Quantum Heart still burns beside it");
        for (int[] c : MarshintineShatteredTower.crownChests(t)) check(id(c[0], c[1], c[2]) == 14, "a treasury chest is still in place");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 162; MarshintineTerrainGen.active = old;
        check(MarshintineEloyion.statues(t, 120).isEmpty(), "realms from before 0.1.110 keep their towers as they were");
        MarshintineTerrainGen.active = st;

        // the parchments
        int crypt = 0, rare = 0; String all = "";
        for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("crypt")) { crypt++; if (MarshintineBooks.rare(k)) rare++; all += String.join(" ", MarshintineBooks.prewritten(k).pages) + " "; }
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount(), "every journal has a family");
        check(crypt == 10 && rare == 3, crypt + " Eloyion parchments, " + rare + " rare");
        check(all.contains("Vesprinc") && all.contains("Garden of Hollow") && all.contains("Deronxin") && all.contains("anruni Eloyion") && all.contains("Yemora") && all.contains("Escoterra") && all.contains("between the void and light"), "they tell of Vesprinc, the Deronxin, the anruni Eloyion, the Five of Yemora and Escoterra");
        check(MarshintineBooks.familyOf(MarshintineShatteredTower.LOOT).equals("crypt") && MarshintineBooks.familyOf(MarshintineShatteredTower.LOOT_CROWN).equals("crypt") && MarshintineBooks.familyOf(MarshintineSkyCrypts.LOOT).equals("crypt"), "the tower's and the crypts' chests hold them");
        String farm = ""; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("farm")) farm += String.join(" ", MarshintineBooks.prewritten(k).pages);
        check(farm.contains("Lord Vesprinc's host came out of the Garden of Hollow") && farm.contains("the Deronxin's work"), "the Farmer's Logs name Vesprinc's war too");
        boolean fits = true; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { MarshintineBooks.Book b = MarshintineBooks.prewritten(k); fits &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String p : b.pages) fits &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
        check(fits, "every title and page fits a book");

        System.out.println(fails == 0 ? "ALL " + n + " ELOYION CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails > 0) System.exit(1);
    }
}
