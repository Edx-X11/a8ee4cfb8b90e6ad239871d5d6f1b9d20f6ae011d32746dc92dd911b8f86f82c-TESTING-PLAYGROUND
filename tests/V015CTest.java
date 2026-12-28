package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.5 Phase C checks: stack tags, books, explorer journals, parchment map, birds and eggs, cake. */
public class V015CTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 12345L;

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        registry();
        tags();
        books();
        journals();
        map();
        cake();
        birds();
        System.out.println(fails == 0 ? "ALL V015 PHASE C CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void registry() {
        check(MarshintineItemRegistry.MAX_ID >= 214 && MarshintineItemRegistry.get(205).key.equals("parchment_map") && MarshintineItemRegistry.get(214).key.equals("cake_block_1"),
                "ids append-only up to 214 (map 205, books 206-207, cake block 208-214)");
        check(!MarshintineFood.isFood(146), "the cake item is placed, not eaten from the hand");
        boolean icons = MarshintineItemIcons.has(205) && MarshintineItemIcons.has(206) && MarshintineItemIcons.has(207);
        check(icons, "map, book & quill and signed journal have drawn icons");
    }

    static void tags() throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v015tags"));
        m.clearAllItems();
        check(m.addItem(206, 1, 7) && m.addItem(206, 1, 9), "two books go into the inventory");
        int s7 = -1, s9 = -1; for (int i = 0; i < 36; i++) { if (m.invIds[i] == 206 && m.invTags[i] == 7) s7 = i; if (m.invIds[i] == 206 && m.invTags[i] == 9) s9 = i; }
        check(s7 >= 0 && s9 >= 0 && s7 != s9 && m.invCounts[s7] == 1, "books never stack: each keeps its own bookId (" + s7 + ", " + s9 + ")");
        // pick up book 7 and drop it on book 9: they swap, tags too
        java.lang.reflect.Method swap = BetaMenuSystem.class.getDeclaredMethod("swapSlot", int[].class, int[].class, boolean.class, int.class);
        swap.setAccessible(true);
        swap.invoke(m, m.invIds, m.invCounts, false, s7);
        check(m.cursorId == 206 && m.cursorTag == 7 && m.invIds[s7] == 0, "picking a book up carries its tag on the cursor");
        swap.invoke(m, m.invIds, m.invCounts, false, s9);
        check(m.invTags[s9] == 7 && m.cursorTag == 9 && m.cursorCount == 1, "dropping it on the other book swaps them (no merging)");
        swap.invoke(m, m.invIds, m.invCounts, false, 20);
        check(m.invIds[20] == 206 && m.invTags[20] == 9 && m.cursorId == 0, "placing it in an empty slot keeps the tag");
        // into a chest with shift-click and back
        m.activeChestKey = "1,2,3"; m.screen = BetaMenuSystem.Screen.CHEST_UI;
        m.chestIds.put("1,2,3", new int[27]); m.chestCounts.put("1,2,3", new int[27]);
        java.lang.reflect.Method qm = BetaMenuSystem.class.getDeclaredMethod("quickMove", int[].class, int[].class, int.class, int[].class, int[].class, int.class, int.class);
        qm.setAccessible(true);
        qm.invoke(m, m.invIds, m.invCounts, 20, m.chestIds.get("1,2,3"), m.chestCounts.get("1,2,3"), 0, 27);
        check(m.chestIds.get("1,2,3")[0] == 206 && m.tagsOf(m.chestIds.get("1,2,3"))[0] == 9 && m.invIds[20] == 0, "shift-click moves a book into a chest with its tag");
        // saves
        Path dir = Files.createTempDirectory("v015tagsave");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player(); p.y = 70; p.health = 20; p.hunger = 20;
        p.invIds[3] = 207; p.invCounts[3] = 1; p.invTags[3] = 42; p.backpackTags[5] = -2;
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player r = MarshintinePlayerData.readPlayer(dir);
        check(r != null && r.invTags[3] == 42 && r.backpackTags[5] == -2, "player.dat keeps book tags (TAGS)");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.chestIds.put("4,5,6", new int[27]); w.chestCounts.put("4,5,6", new int[27]); w.chestTags.put("4,5,6", new int[27]); w.chestTags.get("4,5,6")[2] = 11;
        w.boats.add(new double[]{1, 64, 1, 0});
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World rw = MarshintinePlayerData.readWorld(dir);
        check(rw != null && rw.chestTags.get("4,5,6")[2] == 11 && rw.boats.size() == 1, "world.dat keeps chest book tags (CTAG) next to the boats");
    }

    static void books() throws Exception {
        Path realm = Files.createTempDirectory("v015books");
        MarshintineBooks.open(realm);
        MarshintineBooks.Book b = MarshintineBooks.create();
        check(b.id == 1 && Files.isRegularFile(MarshintineRealmLayout.dataDir(realm).resolve("books/book_1.dat"))   /* v0.1.174 data/books */, "a new Book & Quill gets id 1 and books/book_1.dat");
        check(MarshintineBooks.create().id == 2, "ids count up");
        MarshintineBookScreen sc = new MarshintineBookScreen();
        sc.open(b, 0);
        for (char c : "Dear diary = the loch".toCharArray()) sc.typeChar(c);
        sc.key(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, org.lwjgl.glfw.GLFW.GLFW_PRESS);
        for (char c : "was calm.".toCharArray()) sc.typeChar(c);
        sc.key(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE, org.lwjgl.glfw.GLFW.GLFW_PRESS);
        check(b.pages.get(0).equals("Dear diary = the loch\nwas calm"), "typing, Enter and Backspace edit the page (" + b.pages.get(0).replace("\n", "|") + ")");
        sc.key(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, org.lwjgl.glfw.GLFW.GLFW_PRESS);
        check(sc.spread == 2 && b.pages.size() >= 3, "Next turns to a fresh spread");
        for (int i = 0; i < 400; i++) sc.typeChar('a');
        check(b.pages.get(2).length() <= MarshintineBooks.MAX_PAGE_CHARS && MarshintineBookScreen.wrap(b.pages.get(2)).size() <= MarshintineBookScreen.LINES, "a page stops filling when it is full");
        MarshintineMapData md = new MarshintineMapData(); md.open(null, SEED);
        md.discover(100, 100, 40, 100000, MarshintineTerrainGen.active == null ? (MarshintineTerrainGen.active = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"))) : MarshintineTerrainGen.active);
        MarshintineBooks.embedMap(b, 1, md, 100, 100, List.of(new int[]{110, 96}, new int[]{900, 900}));
        MarshintineBooks.Stamp st = b.stamps.get(1);
        int known = 0; for (byte c : st.cells) if (c != 0) known++;
        check(st != null && st.pins.size() == 1 && st.pins.get(0)[0] == 10 && known > 200, "Embed Map stamps the charted land and the pins in range onto the page (" + known + " cells)");
        MarshintineBooks.sign(b, "  Loch Log  ", "Wolfe");
        MarshintineBooks.save(b);
        MarshintineBooks.Book back = MarshintineBooks.load(b.id);
        check(back.signed && back.title.equals("Loch Log") && back.author.equals("Wolfe") && back.pages.get(0).equals("Dear diary = the loch\nwas calm")
                && back.stamps.containsKey(1) && Arrays.equals(back.stamps.get(1).cells, st.cells), "a signed book round-trips: title, author, text (with = and newlines) and the map stamp");
        check(!MarshintineBooks.type(back, 0, "x"), "signed journals are read only");
        MarshintineBooks.open(null);
    }

    static void journals() throws Exception {
        Path realm = Files.createTempDirectory("v015journal");
        MarshintineBooks.open(realm);
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        int sky = -1, sea = -1;
        for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { if (MarshintineBooks.treasure(k).equals("sky_island") && sky < 0) sky = k; if (MarshintineBooks.treasure(k).equals("sea_temple") && sea < 0) sea = k; }
        MarshintineBooks.Book j = MarshintineBooks.resolve(-sky, SEED, 0, 0, s);
        MarshintineBooks.Stamp st = j.stamps.get(j.pages.size() - 1);
        int[] isl = MarshintineBooks.nearestSkyIsland(SEED, 0, 0);
        check(j.signed && j.id > 0 && st != null && st.cx == isl[0] && st.label.startsWith("SKY ISLAND"), "a sky island journal gets a treasure map of the nearest island (" + st.label + ")");
        int[] temple = MarshintineBooks.nearestSeaTemple(SEED, 0, 0, s);
        check(temple != null, "a sea temple is found for the sea journal (" + (temple == null ? "none" : temple[0] + "," + temple[1]) + ")");
        if (temple != null) {
            InfiniteChunkWorld w = new InfiniteChunkWorld();
            w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED));
            MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
            int tcx = Math.floorDiv(temple[0], 16), tcz = Math.floorDiv(temple[1], 16);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(tcx + dx, tcz + dz);
            boolean templeChest = MarshintineLootEngine.PENDING_CHEST_LOOT.values().stream().anyMatch(v -> v.equals("marshintine:sea_temple_chest"));
            check(templeChest, "...and a real ruined sea temple generates where the map points");
        }
        MarshintineBooks.Book sj = MarshintineBooks.resolve(-sea, SEED, 0, 0, s);
        check(sj.stamps.size() == 1 && sj.stamps.values().iterator().next().label.startsWith("SEA TEMPLE"), "the sea journal's last page is the temple map");
        Random rng = new Random(3); int journals = 0;
        for (int i = 0; i < 400; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:watchtower_chest", rng, null)) if (e[0] == 207) journals++;
        check(journals > 60 && journals < 200, "watchtower chests hold explorer journals now and then (" + journals + " in 400)");
        MarshintineBooks.open(null);
    }

    static void map() throws Exception {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        WorldgenTest.S = s;
        Path realm = Files.createTempDirectory("v015map");
        MarshintineMapData md = new MarshintineMapData(); md.open(realm, SEED);
        int[] coast = WorldgenTest.find(c -> c.biome == BiomeProvider.Biome.TEMPERATE_SEA && !c.deep && c.surface > 50);
        int n = md.discover(coast[0], coast[1], 48, 100000, s);
        check(n > 6000, "carrying the map charts the land around you (" + n + " columns)");
        Map<Byte, Integer> kinds = new TreeMap<>();
        for (int dx = -48; dx <= 48; dx++) for (int dz = -48; dz <= 48; dz++) kinds.merge(md.get(coast[0] + dx, coast[1] + dz), 1, Integer::sum);
        check(kinds.getOrDefault(MarshintineMapData.SHALLOW, 0) > 0, "shallow shelves are charted " + kinds);
        int[] px = md.render(coast[0], coast[1], 96, 0xFFE6D8B4);
        int ink = 0; for (int c : px) if (c == MarshintineMapData.COLORS[MarshintineMapData.COAST_INK]) ink++;
        boolean land = kinds.keySet().stream().anyMatch(k -> k != 0 && !MarshintineMapData.isWater(k));
        check(!land || ink > 0, "coastlines are inked where water meets land (" + ink + " px)");
        int[] deep = WorldgenTest.find(c -> c.ocean && c.deep);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        MarshintineTerrainGen.column(SEED, deep[0], deep[1], s, ci);
        check(MarshintineMapData.classify(ci) == MarshintineMapData.DEEP, "deep shelves are charted dark blue");
        int[] peak = WorldgenTest.find(c -> !c.ocean && c.surface >= 160);
        MarshintineTerrainGen.column(SEED, peak[0], peak[1], s, ci);
        check(MarshintineMapData.classify(ci) == MarshintineMapData.SNOW, "snow peaks are white");
        int[] river = WorldgenTest.find(c -> c.biome == BiomeProvider.Biome.VALLEY_RIVER);
        MarshintineTerrainGen.column(SEED, river[0], river[1], s, ci);
        check(MarshintineMapData.classify(ci) == MarshintineMapData.RIVER, "rivers are their own blue");
        check(md.togglePin(coast[0], coast[1]) && md.pins.size() == 1 && !md.togglePin(coast[0] + 2, coast[1] - 1) && md.pins.isEmpty(), "Sneak + use with the map drops a pin; again near it removes it");
        md.togglePin(5, 6);
        md.save();
        long files = Files.list(MarshintineRealmLayout.dataDir(realm).resolve("maps"))   /* v0.1.174 data/maps */.filter(p -> p.getFileName().toString().startsWith("region_")).count();
        MarshintineMapData again = new MarshintineMapData(); again.open(realm, SEED);
        check(files > 0 && again.get(coast[0], coast[1]) == md.get(coast[0], coast[1]) && again.get(coast[0], coast[1]) != 0 && again.pins.size() == 1,
                "charted columns and pins are saved per world under realms/<name>_<seed>/maps/ (" + files + " region files)");
    }

    static void cake() throws Exception {
        float[] full = MarshintineConnectShapes.cakeBox(208), last = MarshintineConnectShapes.cakeBox(214);
        check(MarshintineConnectShapes.cakeSlices(208) == 7 && MarshintineConnectShapes.cakeSlices(214) == 1, "a placed cake goes from 7 slices to 1");
        check(Math.abs((full[3] - full[0]) - 14f / 16f) < 1e-6 && Math.abs((last[3] - last[0]) - 2f / 16f) < 1e-6 && full[4] == 0.5f, "each slice eaten shrinks it visibly by 2/16");
        check(MarshintineBlockProps.selectionBox(211)[0] > 0.3f && MarshintineConnectShapes.isShaped(210), "its outline and collision follow the remaining cake");
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v015cake"));
        int[] g = {153, 153, 153, 145, 154, 102, 155, 155, 155};
        System.arraycopy(g, 0, m.tableGrid, 0, 9);
        check(m.getTableResult()[0] == 146, "cake recipe: milk buckets / sugar or berries, egg / wheat");
        MarshintineHunger h = new MarshintineHunger(); h.hunger = 10; h.saturation = 0;
        for (int i = 0; i < 7; i++) h.eat(MarshintineGameApp.CAKE_SLICE_HUNGER, MarshintineGameApp.CAKE_SLICE_SATURATION);
        check(h.hunger == 20, "seven slices restore up to 14 hunger");
    }

    static void birds() throws Exception {
        check(MarshintineMobTuning.maxHp(MarshintinePassiveMobs.CHICKEN) == 4 && MarshintineMobTuning.name(MarshintinePassiveMobs.DUCK).equals("duck"), "chicken and duck are mob kinds 4 and 5 (4 HP)");
        Random rng = new Random(5); int feathers = 0, poultry = 0;
        for (int i = 0; i < 100; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/chicken", rng, null)) { if (e[0] == 142) feathers += e[1]; if (e[0] == 190) poultry += e[1]; }
        check(feathers > 50 && poultry == 100, "chickens drop feathers and raw poultry");
        WorldgenTest.S = MarshintineTerrainGen.active;
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED));
        WorldgenTest.w = w;
        int[] land = WorldgenTest.find(c -> !c.ocean && c.biome == BiomeProvider.Biome.HIGHLAND_MEADOWS && c.surface > 66 && c.surface < 90 && c.river <= 0);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.getOrCreateChunk(Math.floorDiv(land[0], 16) + dx, Math.floorDiv(land[1], 16) + dz);
        int gy = w.findSurfaceY(land[0], land[1]);
        search:   // open sky over the drop (a tree crown overhead would catch the hen)
        for (int rr = 0; rr <= 12; rr++) for (int ox = -rr; ox <= rr; ox++) for (int oz = -rr; oz <= rr; oz++) {
            int tx = land[0] + ox, tz = land[1] + oz, ty = w.findSurfaceY(tx, tz); boolean open = (w.getBlock(tx, ty, tz) & 0xFF) == 1;
            for (int y = ty + 1; y <= ty + 14 && open; y++) open = w.getBlock(tx, y, tz) == 0;
            if (open) { land = new int[]{tx, tz}; gy = ty; break search; }
        }
        MarshintineGameApp.MobEntity hen = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.CHICKEN, land[0] + 0.5, gy + 12, land[1] + 0.5);
        double minVy = 0; Random r = new Random(1);
        for (int i = 0; i < 200; i++) { MarshintinePassiveMobs.tick(hen, w, r, land[0] + 30, gy, land[1] + 30, 0, 0.05f); minVy = Math.min(minVy, hen.vy); }
        check(minVy >= -2.25 && hen.onGround && Math.abs(hen.y - (gy + 1)) < 0.05, "a falling chicken flaps down slowly (" + String.format("%.2f", minVy) + " b/s) and lands");
        MarshintinePassiveMobs.pendingDrops.clear();
        for (int i = 0; i < 1300; i++) MarshintinePassiveMobs.tick(hen, w, r, land[0] + 30, gy, land[1] + 30, 0, 0.5f);
        long eggs = MarshintinePassiveMobs.pendingDrops.stream().filter(d -> d[0] == 154).count();
        check(eggs >= 1 && eggs <= 3, "a hen lays an egg every 5..10 minutes (" + eggs + " in 650 s)");
        int[] sea = WorldgenTest.find(c -> c.ocean && !c.deep && c.surface < 56 && c.biome == BiomeProvider.Biome.TEMPERATE_SEA);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(Math.floorDiv(sea[0], 16) + dx, Math.floorDiv(sea[1], 16) + dz);
        MarshintineGameApp.MobEntity duck = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.DUCK, sea[0] + 0.5, 66, sea[1] + 0.5);
        double lo = 99, hi = -99;
        for (int i = 0; i < 300; i++) { MarshintinePassiveMobs.tick(duck, w, r, sea[0] + 40, 64, sea[1] + 40, 0, 0.05f); if (i > 150) { lo = Math.min(lo, duck.y); hi = Math.max(hi, duck.y); } }
        check(lo > 64.55 && hi < 64.9, "a duck sits on the sea (top water block Y 64), body half under (" + String.format("%.2f..%.2f", lo, hi) + ")");
    }
}
