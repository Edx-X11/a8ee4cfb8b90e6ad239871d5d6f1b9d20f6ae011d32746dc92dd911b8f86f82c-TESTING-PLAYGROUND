package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.109 the Sky Gardens: Sky crops, glowvines, melons, the farmsteads and the Farmer's Logs. */
public class V01109SkyGardensTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static InfiniteChunkWorld w;
    static final int Y = 400;
    static void load(int x, int z) { for (int dx = -32; dx <= 32; dx += 16) for (int dz = -32; dz <= 32; dz += 16) w.getBlock(x + dx, 70, z + dz); }
    static void plot(int x0, int z0) { for (int x = x0 - 3; x <= x0 + 3; x++) for (int z = z0 - 3; z <= z0 + 3; z++) { w.setBlock(x, Y - 1, z, 3); w.setBlock(x, Y, z, 1); for (int y = Y + 1; y < Y + 6; y++) w.setBlock(x, y, z, 0); } }
    static int meta(int x, int y, int z) { return w.getMeta(x, y, z); }
    static int id(int x, int y, int z) { return w.getBlockIfLoaded(x, y, z) & 0xFF; }
    static final MarshintineStratosphere.Season SUMMER = MarshintineStratosphere.Season.SUMMER, WINTER = MarshintineStratosphere.Season.WINTER;

    static int ripenTicks(int dim, int x, int z, int seedItem, Random rng) {
        w.dimension = dim; plot(x, z); MarshintineFarm.reset();
        w.setBlock(x + 2, Y, z, MarshintineGameApp.WATER);
        MarshintineFarm.till(w, x, Y, z, 106);
        MarshintineFarm.plant(w, x, Y, z, seedItem);
        int t = 0; while (MarshintineFarm.age(meta(x, Y + 1, z)) < 7 && t < 60000) { MarshintineFarm.tick(w, 0.5f, x, z, false, WINTER, rng, null); t++; }
        return t;
    }

    public static void main(String[] a) throws Exception {
        Random rng = new Random(9);
        String[] names = {"BLOOM SEEDS", "BLOOMGRAIN", "BLOOMER BREAD", "SKY CARROT", "GOLDEN CARROT", "MELON SEEDS", "MELON SLICE", "MELON", "GLOW BERRIES"};
        boolean named = true, icons = true;
        for (int i = 0; i < names.length; i++) { var d = MarshintineItemRegistry.get(557 + i); named &= d != null && names[i].equals(d.displayName); icons &= MarshintineAtlasExt2.icon16(557 + i) != null; }
        check(named && MarshintineItemRegistry.LAST_EXTRA >= 565, "items 557..565 are the Sky Gardens' nine");
        check(icons, "each has its own icon");
        check(MarshintineFood.hunger(559) == 7 && MarshintineFood.hunger(561) == 9 && MarshintineFood.hunger(560) == 3 && MarshintineFood.hunger(563) == 2 && MarshintineFood.hunger(565) == 2 && !MarshintineFood.isFood(557), "bloomer bread, golden carrots, carrots, melon and glow berries are food; seeds aren't");
        check(MarshintineItemRegistry.get(564).placeableBlockId == MarshintineStates114.STONE_HOST && MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, MarshintineSkyFarm.S_MELON) == 564, "a melon places as state 113 and drops itself");
        check(MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, 113, 1) != null && !Arrays.equals(MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, 113, 1), MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, 113, 3)), "melons have their own top and side");
        String ids = Files.readString(Path.of("IDS.md")), items = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int i = 557; i <= 565; i++) listed &= ids.contains("| " + i + " |") && items.contains("id: " + i + ",");
        check(listed, "IDS.md and the items data list all nine");

        // the crops
        int[] kinds = {MarshintineFarm.BLOOM, MarshintineFarm.SKYCARROT, MarshintineFarm.MELON_STEM}, seeds = {557, 560, 562};
        boolean round = true, sky = true, sprites = true;
        for (int k = 0; k < 3; k++) {
            round &= MarshintineFarm.kindForItem(seeds[k]) == kinds[k] && MarshintineFarm.seedFor(kinds[k]) == seeds[k];
            sky &= MarshintineFarm.skyCrop(kinds[k]);
            for (int age = 0; age <= 7; age++) { int[] t = MarshintineFarm.spriteTile(MarshintineFarm.cropMeta(kinds[k], age)); sprites &= t != null && Arrays.equals(t, MarshintineAtlasExt.tile(191 + k * 4 + MarshintineFarm.stage(age))); }
        }
        check(round && sky && !MarshintineFarm.skyCrop(MarshintineFarm.BARLEY), "bloom seeds, sky carrots and melon seeds plant the three Sky crops");
        check(sprites, "their sprites are tiles 191..202, four stages each");
        check(MarshintineFarm.cropMeta(MarshintineFarm.MELON_STEM, 7) == 119 && !MarshintineFarm.isCropMeta(MarshintineSkyFarm.F_VINE) && MarshintineFarm.isCropMeta(96), "crop states run to 119; glowvines (120, 121) are their own");
        boolean painted = true; for (int k = 4; k <= 6; k++) for (int s = 0; s < 4; s++) { int c = 0; for (int p : MarshintineSkyFarm.crop16(k, s)) if (p != 0) c++; painted &= c > 3; }
        check(painted, "every Sky crop stage is drawn");
        List<int[]> bd = MarshintineFarm.drops(MarshintineFarm.BLOOM, 7, false, SUMMER, rng), cd = MarshintineFarm.drops(MarshintineFarm.SKYCARROT, 7, true, SUMMER, rng), md = MarshintineFarm.drops(MarshintineFarm.MELON_STEM, 7, false, SUMMER, rng);
        check(bd.stream().anyMatch(s -> s[0] == 558) && bd.stream().anyMatch(s -> s[0] == 557) && cd.get(0)[0] == 560 && cd.get(0)[1] >= 3 && md.get(0)[0] == 562, "ripe bloomgrain gives grain and seed; carrots give carrots (more on rich soil); a melon stem gives seed");
        check(MarshintineFarm.seasonFactor(MarshintineFarm.BLOOM, WINTER) == 1.0 && MarshintineFarm.seasonFactor(MarshintineFarm.SKYCARROT, SUMMER) == 1.0, "Sky crops know no seasons");

        w = new InfiniteChunkWorld(); w.init(null);
        load(0, 0); load(64, 0);
        int skyT = ripenTicks(MarshintineSky.SKY, 0, 0, 557, new Random(3));
        int lowT = ripenTicks(0, 64, 0, 557, new Random(3));
        check(skyT < 60000 && lowT > skyT * 2, "bloomgrain ripens in " + String.format("%.0f", skyT * 0.5 / 60) + " minutes in the Sky, " + String.format("%.0f", lowT * 0.5 / 60) + " below the clouds");
        w.dimension = MarshintineSky.SKY;

        // melons
        plot(0, 20); MarshintineFarm.reset(); w.setBlock(2, Y, 20, MarshintineGameApp.WATER);
        MarshintineFarm.till(w, 0, Y, 20, 106); MarshintineFarm.plant(w, 0, Y, 20, 562);
        w.setMeta(0, Y + 1, 20, MarshintineFarm.cropMeta(MarshintineFarm.MELON_STEM, 7)); MarshintineFarm.track(0, Y + 1, 20);
        int set = 0; for (int i = 0; i < 6000 && set == 0; i++) { MarshintineFarm.tick(w, 0.5f, 0, 20, false, SUMMER, rng, null); for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (MarshintineSkyFarm.isMelon(id(s[0], Y + 1, 20 + s[1]), meta(s[0], Y + 1, 20 + s[1]))) set++; }
        check(set == 1, "a ripe melon stem sets a melon beside it");
        int pumpkins = 0; for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (MarshintinePumpkins.isPlainPumpkin(id(s[0], Y + 1, 20 + s[1]), meta(s[0], Y + 1, 20 + s[1]))) pumpkins++;
        check(pumpkins == 0, "and never a pumpkin");
        check(MarshintineFarm.handPick(w, 0, Y + 1, 20, rng, SUMMER) == null, "a melon stem can't be hand-picked");

        // recipes
        int[] bread = MarshintineSkyFarm.recipe(new int[]{558, 558, 558}, 1, 3);
        int[] gold = new int[9]; Arrays.fill(gold, MarshintineStarfall.ASTRAL_GOLD); gold[4] = 560;
        int[] gc = MarshintineSkyFarm.recipe(gold, 3, 3);
        int[] sl = MarshintineSkyFarm.recipe(new int[]{564}, 1, 1), ms = MarshintineSkyFarm.recipe(new int[]{563}, 1, 1);
        check(bread != null && bread[0] == 559 && gc != null && gc[0] == 561 && sl != null && sl[0] == 563 && sl[1] == 7 && ms != null && ms[0] == 562, "recipes: bloomer bread, golden carrot, seven slices, a seed from a slice");
        gold[0] = 85; check(MarshintineSkyFarm.recipe(gold, 3, 3) == null, "a golden carrot needs all eight golds");

        // glowvines
        plot(0, 40); MarshintineFarm.reset();
        w.setBlock(0, Y + 5, 40, 3);   // a ceiling
        check(MarshintineSkyFarm.hang(w, 0, Y + 5, 40) && MarshintineSkyFarm.isVine(id(0, Y + 4, 40), meta(0, Y + 4, 40)), "glow berries hang a vine under a block");
        check(MarshintineSkyFarm.hang(w, 0, Y + 4, 40) && meta(0, Y + 3, 40) == MarshintineSkyFarm.F_VINE, "and under a vine, to make it longer");
        int rp = 0; while (meta(0, Y + 3, 40) != MarshintineSkyFarm.F_VINE_RIPE && rp < 20000) { MarshintineFarm.tick(w, 0.5f, 0, 40, false, SUMMER, rng, null); rp++; }
        check(meta(0, Y + 3, 40) == MarshintineSkyFarm.F_VINE_RIPE && rp * 0.5 / 60 < 30, "a vine ripens in " + String.format("%.1f", rp * 0.5 / 60) + " minutes");
        check(MarshintineSkyFarm.lightAs(MarshintineSkyFarm.F_VINE_RIPE) != 0 && MarshintineSkyFarm.lightAs(MarshintineSkyFarm.F_VINE) == 0, "ripe vines glow, unripe ones don't");
        int got = MarshintineSkyFarm.pick(w, 0, Y + 3, 40, rng);
        check(got >= 1 && got <= 2 && meta(0, Y + 3, 40) == MarshintineSkyFarm.F_VINE, "picking gives one or two berries and the vine starts again");
        check(MarshintineSkyFarm.pick(w, 0, Y + 3, 40, rng) == 0, "an unripe vine gives nothing");
        check(MarshintineStates114.dropFor(MarshintineStates114.FLOWER_HOST, MarshintineSkyFarm.F_VINE_RIPE) == 565 && MarshintineStates114.dropFor(MarshintineStates114.FLOWER_HOST, MarshintineSkyFarm.F_VINE) == 0, "a broken ripe vine drops berries, an unripe one nothing");
        check(MarshintineStates114.spriteTile(MarshintineStates114.FLOWER_HOST, MarshintineSkyFarm.F_VINE_RIPE) != null, "vines have sprites");
        w.setBlock(0, Y + 5, 40, 0); w.setBlock(0, Y + 4, 40, 0);
        MarshintineFarm.track(0, Y + 3, 40);
        MarshintineFarm.tick(w, 0.5f, 0, 40, false, SUMMER, rng, null);
        check(id(0, Y + 3, 40) == 0, "a vine with nothing above it falls");

        // audit fix: each dimension keeps its own farms
        MarshintineFarm.reset();
        w.dimension = 0; plot(0, 60); MarshintineFarm.till(w, 0, Y, 60, 106); MarshintineFarm.plant(w, 0, Y, 60, MarshintineFarm.BARLEY_SEEDS);
        int valley = MarshintineFarm.tracked(0);
        w.dimension = MarshintineSky.SKY; for (int y = Y - 1; y <= Y + 2; y++) w.setBlock(0, y, 60, 0);   // the same x, y, z in the Sky: open air
        for (int i = 0; i < 40; i++) MarshintineFarm.tick(w, 0.5f, 0, 60, false, SUMMER, rng, null);
        check(valley == 2 && MarshintineFarm.tracked(0) == 2, "ticking the Sky no longer forgets the Highland farm at the same coordinates");
        w.setBlock(0, Y + 5, 60, 3); MarshintineSkyFarm.hang(w, 0, Y + 5, 60);
        List<int[]> saved = MarshintineFarm.save();
        check(saved.stream().anyMatch(p -> p[1] == Y + 4 + MarshintineFarm.DIM_STRIDE * MarshintineSky.SKY) && saved.stream().anyMatch(p -> p[1] == Y), "saved farms carry their dimension in y (old saves read as the Highlands)");
        MarshintineFarm.load(saved);
        check(MarshintineFarm.tracked(0) == 2 && MarshintineFarm.tracked(MarshintineSky.SKY) == 1, "and load back into the right dimension");
        List<int[]> old = List.of(new int[]{5, -2000, 5}, new int[]{6, 2000, 6});
        MarshintineFarm.load(old);
        check(MarshintineFarm.tracked(0) == 2, "deep and high positions from an old save stay in the Highlands");
        String fsrc = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineFarm.java"));
        check(fsrc.contains("for (int k = 0; k < BLOOM; k++) for (int s = 0; s < 4; s++) MarshintinePumpkins.put(sheet, w, cell, T_CROP + k * 4 + s"), "the valley crop painter stops at its own four crops (the Sky crops must not paint over tiles 133..144)");

        // the farmsteads and the glowvines under the isles
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 162 && st.genVersion >= 162, "new realms generate at version 162 (the Sky Gardens)");
        List<MarshintineSkyFarm.Farm> farms = new ArrayList<>(); int isles = 0, big = 0;
        for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, -3000, -3000, 3000, 3000)) { isles++; if (i.r() >= 13) big++; MarshintineSkyFarm.Farm f = MarshintineSkyFarm.farm(i); if (f != null) farms.add(f); }
        check(farms.size() >= 3 && farms.size() < big * 0.2, farms.size() + " farmsteads on " + big + " large isles (of " + isles + ")");
        MarshintineSkyFarm.Farm f = farms.get(0);
        Map<Long, InfiniteChunkWorld.Chunk> ch = new HashMap<>();
        java.util.function.BiFunction<Integer, Integer, InfiniteChunkWorld.Chunk> chunk = (cx, cz) -> ch.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; });
        java.util.function.Function<int[], int[]> at = p -> { InfiniteChunkWorld.Chunk c = chunk.apply(Math.floorDiv(p[0], 16), Math.floorDiv(p[2], 16)); return new int[]{c.get(Math.floorMod(p[0], 16), p[1], Math.floorMod(p[2], 16)) & 0xFF, c.meta(Math.floorMod(p[0], 16), p[1], Math.floorMod(p[2], 16))}; };
        int[] chestP = f.chest();
        check(at.apply(chestP)[0] == 14, "the farmer's chest stands in the cottage");
        int crops = 0, water = 0, melons = 0, pond = 0, walls = 0, scare = 0, farmland = 0;
        for (int u = 0; u < MarshintineSkyFarm.W; u++) for (int v = 0; v < MarshintineSkyFarm.D; v++) {
            int x = f.x0() + u, z = f.z0() + v;
            for (int dy = -2; dy <= 8; dy++) {
                int[] b = at.apply(new int[]{x, f.level() + dy, z});
                if (MarshintineFarm.isCrop(b[0], b[1]) && MarshintineFarm.skyCrop(MarshintineFarm.kind(b[1]))) crops++;
                if (MarshintineFarm.isFarmland(b[0], b[1])) farmland++;
                if (b[0] == 6 && u >= 8) water++;
                if (b[0] == 6 && u < 8) pond++;
                if (MarshintineSkyFarm.isMelon(b[0], b[1])) melons++;
                if (b[0] == MarshintineStates114.STONE_HOST && b[1] == MarshintineSky.S_SKYROOT_PLANKS && u <= 6 && v <= 6 && dy >= 1 && dy <= 3) walls++;
                if (b[0] == MarshintineStates114.STONE_HOST && b[1] == MarshintinePumpkins.S_JACK) scare++;
            }
        }
        check(walls > 30, "a skyroot cottage (" + walls + " wall blocks)");
        check(farmland == 48 && crops >= 40, "a field of " + farmland + " farmland with " + crops + " Sky crops on it");
        check(water >= 8, "watered by a channel (" + water + ")");
        check(melons >= 2, "melons by the stems and in the cottage (" + melons + ")");
        check(pond >= 12, "a pond to fish in (" + pond + " water)");
        check(scare == 1, "and a scarecrow with a jack o' lantern for a head");
        int vines = 0, ripe = 0;
        for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) { InfiniteChunkWorld.Chunk c = chunk.apply(cx, cz); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 400; y++) { if ((c.get(x, y, z) & 0xFF) != 9) continue; int m = c.meta(x, y, z); if (m == MarshintineSkyFarm.F_VINE) vines++; if (m == MarshintineSkyFarm.F_VINE_RIPE) { vines++; ripe++; } } }
        check(vines > 100 && ripe > vines * 0.2 && ripe < vines * 0.5, vines + " glowvines hang under the isles near home, " + ripe + " ripe");
        String data = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(data.contains("\"" + MarshintineSkyFarm.LOOT + "\"") && data.contains("marshintine:fishing_rod\",     chance: 0.6"), "the farmstead loot table is in the data pack, fishing rod and all");

        // the Farmer's Logs
        int farm = 0, rare = 0; Set<String> authors = new HashSet<>();
        for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("farm")) { farm++; if (MarshintineBooks.rare(k)) rare++; authors.add(MarshintineBooks.prewritten(k).author); }
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount(), "every journal has a family");
        check(farm == 29 && rare == 6, farm + " Farmer's Logs, " + rare + " of them rare");
        check(authors.size() >= 8, "written by " + authors.size() + " hands");
        check(MarshintineBooks.familyOf(MarshintineSkyFarm.LOOT).equals("farm"), "farmstead chests hold Farmer's Logs");
        boolean fits = true; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { MarshintineBooks.Book b = MarshintineBooks.prewritten(k); fits &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String p : b.pages) fits &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
        check(fits, "every title and page fits a book");
        int rares = 0, picks = 4000; Random pr = new Random(5); Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < picks; i++) { int k = MarshintineBooks.pickJournal(MarshintineSkyFarm.LOOT, pr); seen.add(k); if (MarshintineBooks.rare(k)) rares++; if (!MarshintineBooks.FAMILY[k - 1].equals("farm")) fails += 0 * 0 + 1; }
        check(rares > picks * 0.08 && rares < picks * 0.16 && seen.size() == 29, "about one in eight is a rare find (" + rares + "/" + picks + "), and all 29 turn up");
        boolean noRareElsewhere = true; for (int i = 0; i < 500; i++) noRareElsewhere &= !MarshintineBooks.FAMILY[MarshintineBooks.pickJournal("marshintine:sky_crypt", pr) - 1].equals("farm");
        check(noRareElsewhere, "other chests never hold Farmer's Logs");
        String all = ""; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("farm")) all += String.join(" ", MarshintineBooks.prewritten(k).pages) + " ";
        check(all.contains("War of Realms") && all.contains("Ardmeadow") && all.contains("Badlands") && all.contains("Brigh") && all.contains("Lopan") && !all.contains("Neon"), "they tell of the War of Realms, the Ardmeadow that became the Badlands, Brigh and Lopan");
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(g.contains("MarshintineSkyFarm.LOOT.equals(table) ? -MarshintineBooks.pickJournal") || g.contains("MarshintineSkyFarm.LOOT.equals(table) || "), "every book in a farmstead chest is a Farmer's Log");
        check(g.contains("MarshintineSkyFarm.pick(chunkWorld") && g.contains("MarshintineSkyFarm.hang(chunkWorld") && g.contains("MarshintineSkyFarm.BLOOM_SEEDS"), "picking, hanging vines and seeds from the Sky's ferns are wired in");

        System.out.println(fails == 0 ? "ALL " + n + " SKY GARDENS CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails > 0) System.exit(1);
    }
}
