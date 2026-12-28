package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** v0.1.177 Smokehouse and Bloomery: smoked food, bog iron, the bloom. */
public class V01177SmokeworksTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    static final class FakeHand implements MarshintineSmokeworks.Hand {
        int id, count; final List<int[]> got = new ArrayList<>(); String last = "";
        FakeHand(int id, int count) { this.id = id; this.count = count; }
        public int held() { return id; }
        public int heldCount() { return count; }
        public void take(int n) { count -= n; if (count <= 0) { count = 0; id = 0; } }
        public void give(int i, int n) { got.add(new int[]{i, n}); }
        public void say(String s) { last = s; }
    }

    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("v01177");
        try { run(tmp); } finally { try (Stream<Path> s = Files.walk(tmp)) { for (Path q : s.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(q); } }
        System.out.println("V01177SmokeworksTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01177 SMOKEWORKS CHECKS PASSED");
        System.exit(0);
    }

    static void run(Path tmp) throws Exception {
        final int SH = MarshintineSmokeworks.SMOKEHOUSE, BL = MarshintineSmokeworks.BLOOMERY;

        // ids and registry
        check("last id is 919 or later", MarshintineItemRegistry.LAST_EXTRA >= 919 && MarshintineItemRegistry.lastId() == MarshintineItemRegistry.LAST_EXTRA);
        for (int id = 910; id <= 919; id++) check("item " + id + " registered", MarshintineItemRegistry.get(id) != null);
        check("names", "SMOKEHOUSE".equals(MarshintineItemRegistry.get(SH).displayName) && "BLOOMERY".equals(MarshintineItemRegistry.get(BL).displayName)
                && "bog_iron".equals(MarshintineItemRegistry.get(912).key) && "smoked_venison".equals(MarshintineItemRegistry.get(916).key));
        check("workshops are flattened blocks", MarshintineFlatBlocks.isFlat(SH) && MarshintineFlatBlocks.isFlat(BL) && !MarshintineFlatBlocks.isFlat(912));
        check("smokehouse digs like planks, bloomery like stone", MarshintineFlatBlocks.mineAs(SH) == 10 && MarshintineFlatBlocks.mineAs(BL) == MarshintineFlatBlocks.STONE_CARRIER);
        check("tiles after Glassworks II", MarshintineSmokeworks.TILE_FIRST == MarshintineGlassworks2.TILE_LAST + 1);

        // crafting
        int[] ring = new int[9]; Arrays.fill(ring, 10); ring[4] = 232;
        check("smokehouse recipe", Arrays.equals(MarshintineFlatBlocks.recipe(ring, 3, 3), new int[]{SH, 1}));
        Arrays.fill(ring, 195); ring[4] = 27;
        check("bloomery recipe", Arrays.equals(MarshintineFlatBlocks.recipe(ring, 3, 3), new int[]{BL, 1}));
        ring[0] = 10;
        check("a wrong ring makes nothing", MarshintineFlatBlocks.recipe(ring, 3, 3) == null || MarshintineFlatBlocks.recipe(ring, 3, 3)[0] != BL);
        check("the grid finds them", findCraft(new int[]{10, 10, 10, 10, 232, 10, 10, 10, 10}) == SH && findCraft(new int[]{195, 195, 195, 195, 27, 195, 195, 195, 195}) == BL);

        // food
        check("smoked mutton outlasts roast", MarshintineFood.saturation(914) > MarshintineFood.saturation(188) && MarshintineFood.hunger(914) >= MarshintineFood.hunger(188));
        check("smoked venison is the best meat", MarshintineFood.saturation(916) >= MarshintineFood.saturation(915) && MarshintineFood.hunger(916) == 9);
        boolean allFood = true; for (int id = 914; id <= 919; id++) if (!MarshintineFood.isFood(id) || MarshintineFood.saturation(id) < 1f) allFood = false;
        check("every smoked food fills and lasts", allFood);
        check("bog iron and blooms are not food", !MarshintineFood.isFood(912) && !MarshintineFood.isFood(913));
        check("smoking table", MarshintineSmokeworks.smoked(182) == 914 && MarshintineSmokeworks.smoked(183) == 915 && MarshintineSmokeworks.smoked(219) == 916
                && MarshintineSmokeworks.smoked(190) == 917 && MarshintineSmokeworks.smoked(600) == 918 && MarshintineSmokeworks.smoked(606) == 607
                && MarshintineSmokeworks.smoked(618) == 619 && MarshintineSmokeworks.smoked(46) == 919 && MarshintineSmokeworks.smoked(620) == 919 && MarshintineSmokeworks.smoked(188) == 0);
        check("peat smoulders longest", MarshintineSmokeworks.smokeFuel(232) > MarshintineSmokeworks.smokeFuel(27) && MarshintineSmokeworks.smokeFuel(1) == 0f);
        check("bloomery burns only charcoal", MarshintineSmokeworks.bloomFuel(27) > 0f && MarshintineSmokeworks.bloomFuel(232) == 0f && MarshintineSmokeworks.bloomFuel(4) == 0f);

        // the smokehouse
        MarshintineSmokeworks.BOXES.clear();
        String k = "5,70,5";
        FakeHand mutton = new FakeHand(182, 5);
        MarshintineSmokeworks.use(SH, k, mutton);
        MarshintineSmokeworks.Box b = MarshintineSmokeworks.peek(k);
        check("hung five", b.in == 5 && b.kind == 182 && mutton.count == 0 && mutton.last.contains("NEEDS PEAT"));
        MarshintineSmokeworks.step(SH, b, 30f);
        check("nothing smokes without fuel", b.cook == 0f && !MarshintineSmokeworks.working(SH, b));
        FakeHand peat = new FakeHand(232, 3);
        MarshintineSmokeworks.use(SH, k, peat);
        check("one peat in", peat.count == 2 && b.fuel == 240f && MarshintineSmokeworks.working(SH, b));
        FakeHand beef = new FakeHand(183, 4);
        MarshintineSmokeworks.use(SH, k, beef);
        check("one kind at a time", beef.count == 4 && b.in == 5 && beef.last.contains("ONE KIND"));
        MarshintineSmokeworks.step(SH, b, 30f);
        FakeHand look = new FakeHand(0, 0);
        MarshintineSmokeworks.use(SH, k, look);
        check("status halfway", look.last.contains("50%") && look.last.contains("RAW MUTTON"));
        MarshintineSmokeworks.step(SH, b, 31f);
        check("smoked", b.in == 0 && b.out == 914 && b.outCount == 5 && Math.abs(b.fuel - 180f) < 0.01f);
        MarshintineSmokeworks.step(SH, b, 100f);
        check("fuel waits when idle", Math.abs(b.fuel - 180f) < 0.01f);
        MarshintineSmokeworks.use(SH, k, beef);
        check("take the smoked out first", beef.count == 4 && beef.last.contains("FIRST"));
        MarshintineSmokeworks.use(SH, k, new FakeHand(182, 20));
        check("more of the same kind may go in", b.in == 16 && b.outCount == 5);
        MarshintineSmokeworks.use(SH, k, look);
        check("an empty hand takes the smoked food", look.got.size() == 1 && look.got.get(0)[0] == 914 && look.got.get(0)[1] == 5 && b.outCount == 0);
        MarshintineSmokeworks.use(SH, k, new FakeHand(182, 1));
        check("full at sixteen", b.in == 16);
        FakeHand herring = new FakeHand(606, 2);
        String k2 = "9,70,9";
        MarshintineSmokeworks.use(SH, k2, herring); MarshintineSmokeworks.use(SH, k2, new FakeHand(27, 1));
        MarshintineSmokeworks.step(SH, MarshintineSmokeworks.peek(k2), 61f);
        check("herring smokes into kippers", MarshintineSmokeworks.peek(k2).out == 607 && MarshintineSmokeworks.peek(k2).outCount == 2);
        FakeHand lots = new FakeHand(232, 64);
        for (int i = 0; i < 20; i++) MarshintineSmokeworks.use(SH, k2, lots);
        check("fuel stops at its cap", MarshintineSmokeworks.peek(k2).fuel <= MarshintineSmokeworks.MAX_FUEL && lots.last.contains("ENOUGH"));

        // the bloomery
        String kb = "20,70,20";
        FakeHand ore = new FakeHand(912, 9);
        MarshintineSmokeworks.use(BL, kb, ore);
        MarshintineSmokeworks.Box bb = MarshintineSmokeworks.peek(kb);
        check("nine bog iron in", bb.in == 9 && ore.count == 0);
        FakeHand pt = new FakeHand(232, 1);
        MarshintineSmokeworks.use(BL, kb, pt);
        check("peat refused", pt.count == 1 && pt.last.contains("CHARCOAL") && bb.fuel == 0f);
        MarshintineSmokeworks.use(BL, kb, new FakeHand(27, 1)); MarshintineSmokeworks.use(BL, kb, new FakeHand(27, 1));
        check("two charcoal", bb.fuel == 60f);
        MarshintineSmokeworks.step(BL, bb, 40f);
        check("a bloom from four", bb.outCount == 1 && bb.out == 913 && bb.in == 5);
        MarshintineSmokeworks.step(BL, bb, 25f);
        check("fire ran out mid-bloom", bb.fuel == 0f && Math.abs(bb.cook - 20f) < 0.01f && bb.outCount == 1);
        MarshintineSmokeworks.use(BL, kb, new FakeHand(27, 1));
        MarshintineSmokeworks.step(BL, bb, 20f);
        check("second bloom", bb.outCount == 2 && bb.in == 1);
        MarshintineSmokeworks.step(BL, bb, 10f);
        check("one lump can't bloom", !MarshintineSmokeworks.working(BL, bb) && bb.outCount == 2);
        Recipe: {
            int[] ids = {913, 27, 0, 0}, counts = {1, 1, 0, 0};
            MarshintineKiln.Recipe r = MarshintineKiln.find(ids, counts);
            check("the kiln reheats a bloom into cobalt", r != null && r.out == 85 && r.inA == 913);
        }

        // saving
        Path realm = tmp.resolve("realm"); Files.createDirectories(realm);
        MarshintineSmokeworks.open(realm);
        check("opening an empty realm forgets the old", MarshintineSmokeworks.BOXES.isEmpty());
        MarshintineSmokeworks.box("1,2,3").kind = 600; MarshintineSmokeworks.box("1,2,3").in = 4; MarshintineSmokeworks.box("1,2,3").fuel = 77f; MarshintineSmokeworks.box("1,2,3").cook = 12f;
        MarshintineSmokeworks.box("d3:4,5,6").out = 913; MarshintineSmokeworks.box("d3:4,5,6").outCount = 3;
        MarshintineSmokeworks.box("7,7,7");   // empty: not saved
        MarshintineSmokeworks.save();
        Path f = MarshintineRealmLayout.dataDir(realm).resolve("smokeworks.txt");
        check("saved in data/", Files.isRegularFile(f) && Files.readAllLines(f).size() == 2);
        Files.writeString(f, Files.readString(f) + "9,9,9 182 999 0 0 NaN -5\nbroken line\n8,8,8 182 x 0 0 1 1\n");
        MarshintineSmokeworks.open(realm);
        MarshintineSmokeworks.Box r1 = MarshintineSmokeworks.peek("1,2,3"), r2 = MarshintineSmokeworks.peek("d3:4,5,6"), r3 = MarshintineSmokeworks.peek("9,9,9");
        check("read back", r1 != null && r1.kind == 600 && r1.in == 4 && r1.fuel == 77f && r1.cook == 12f && r2 != null && r2.out == 913 && r2.outCount == 3);
        check("bad values clamped", r3 != null && r3.in == MarshintineSmokeworks.CAPACITY && r3.fuel == 0f && r3.cook == 0f);
        check("bad lines skipped", MarshintineSmokeworks.peek("8,8,8") == null && MarshintineSmokeworks.BOXES.size() == 3);

        // breaking and ticking
        List<int[]> spill = MarshintineSmokeworks.broken("1,2,3");
        check("broken spills its load", spill.size() == 1 && spill.get(0)[0] == 600 && spill.get(0)[1] == 4 && MarshintineSmokeworks.peek("1,2,3") == null);
        check("nothing to spill elsewhere", MarshintineSmokeworks.broken("100,1,100").isEmpty());
        MarshintineSmokeworks.BOXES.clear();
        MarshintineSmokeworks.box("0,64,0").kind = 182; MarshintineSmokeworks.box("0,64,0").in = 2; MarshintineSmokeworks.box("0,64,0").fuel = 100f;
        MarshintineSmokeworks.box("50,64,0").kind = 182; MarshintineSmokeworks.box("50,64,0").in = 2; MarshintineSmokeworks.box("50,64,0").fuel = 100f;
        MarshintineSmokeworks.box("0,64,50");
        MarshintineStorage.dimension = 0;
        MarshintineSmokeworks.World w = new MarshintineSmokeworks.World() {
            public int flat(int x, int y, int z) { return x == 0 && z == 0 ? SH : x == 50 ? SH : 0; }
            public boolean loaded(int x, int z) { return x < 40; }
        };
        MarshintineSmokeworks.tick(w, 10f);
        check("loaded workshop works", MarshintineSmokeworks.peek("0,64,0").cook == 10f);
        check("unloaded workshop waits", MarshintineSmokeworks.peek("50,64,0").cook == 0f);
        check("a workshop that's gone is forgotten", MarshintineSmokeworks.peek("0,64,50") == null);
        MarshintineSmokeworks.open(null);

        // pictures
        boolean icons = true;
        for (int id = 910; id <= 919; id++) { int[] ic = MarshintineAtlasExt.icon16(id); int solid = 0; if (ic != null) for (int c : ic) if ((c >>> 24) != 0) solid++; if (ic == null || solid < 30) icons = false; }
        check("every new item has a picture", icons);
        boolean faces = true; Set<Integer> seen = new HashSet<>();
        for (int t = MarshintineSmokeworks.TILE_FIRST; t <= MarshintineSmokeworks.TILE_LAST; t++) { int[] fc = MarshintineSmokeworks.face16(t); for (int c : fc) if ((c >>> 24) != 255) faces = false; seen.add(Arrays.hashCode(fc)); }
        check("faces opaque and all different", faces && seen.size() == 6);
        int[] sheet = MarshintineAtlasExt.extendTerrain(new int[256 * 256], 256, 256);
        int[] at = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_BLOOM_SIDE), face = MarshintineSmokeworksArt.face(MarshintineSmokeworks.T_BLOOM_SIDE, 16);
        boolean painted = true; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (sheet[(at[1] * 16 + y) * 256 + at[0] * 16 + x] != face[y * 16 + x]) painted = false;
        check("bloomery face on the terrain sheet", painted);
        int[] big = MarshintineAtlasExt.extendTerrain(new int[1024 * 1024], 1024, 1024), f64 = MarshintineSmokeworksArt.face(MarshintineSmokeworks.T_SMOKE_SIDE, 64);
        int[] at2 = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_SMOKE_SIDE); boolean full = true;
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (big[(at2[1] * 64 + y) * 1024 + at2[0] * 64 + x] != f64[y * 64 + x]) full = false;
        check("faces painted at the atlas's own 64 px, not blown up", full);
        int distinct = 0; { Set<Integer> cs = new HashSet<>(); for (int c : f64) cs.add(c); distinct = cs.size(); }
        check("a 64 px face has real detail", distinct > 400);
        int[] items = MarshintineAtlasExt.extendItems(new int[1024 * 1024], 1024, 1024), ic64 = MarshintineSmokeworksArt.icon(MarshintineSmokeworks.SMOKED_SALMON, 64), sl = MarshintineAtlasMap.itemSlot(MarshintineSmokeworks.SMOKED_SALMON);
        boolean itemFull = true; for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (items[(sl[1] * 64 + y) * 1024 + sl[0] * 64 + x] != ic64[y * 64 + x]) itemFull = false;
        check("item pictures at full size too", itemFull);
        int[] tiles = MarshintineFlatBlocks.tile(SH, 1);
        check("smokehouse sides use its tile", tiles != null && tiles[0] == (MarshintineSmokeworks.T_SMOKE_SIDE & 15) && tiles[1] == 16 + (MarshintineSmokeworks.T_SMOKE_SIDE >> 4));

        // wiring
        String app = src("MarshintineGameApp.java"), in = src("MarshintineInputHandler.java"), glue = src("MarshintineMachinesGlue.java"), life = src("MarshintineWorldLifecycle.java");
        check("ticked and breathing", app.contains("MarshintineSmokeworks.tick(smokeWorld, dt)") && app.contains("MarshintineSmokeworks.breathe(smokeWorld"));
        check("used by right-click", app.contains("MarshintineSmokeworks.use(flatHere"));
        check("raw meat goes in before eating", in.indexOf("MarshintineSmokeworks.isWorkshop(") > 0 && in.indexOf("MarshintineSmokeworks.isWorkshop(") < in.indexOf("app.eatHeld()"));
        check("peat gives bog iron", app.contains("(id & 0xFF) == 232 && worldRng.nextInt(5) == 0") && app.contains("MarshintineSmokeworks.BOG_IRON"));
        check("broken ones spill", glue.contains("MarshintineSmokeworks.broken(MarshintineStorage.chestKey(x, y, z))"));
        check("opened and saved with the realm", life.contains("MarshintineSmokeworks.open(dir)") && life.contains("MarshintineSmokeworks.save();"));
        // models (v0.1.178 art pass)
        check("carrier has no states of its own", MarshintineFlatBlocks.carrier(SH) == 195 && MarshintineFlatBlocks.carrier(BL) == 195);
        check("facing and lit bits", MarshintineSmokeworks.facing(6) == 2 && MarshintineSmokeworks.lit(6) && !MarshintineSmokeworks.lit(2));
        { int[] mm = {0};
          MarshintineSmokeworks.World lw = new MarshintineSmokeworks.World() {
              public int flat(int x, int y, int z) { return SH; } public boolean loaded(int x, int z) { return true; }
              public int meta(int x, int y, int z) { return mm[0]; } public void setMeta(int x, int y, int z, int m) { mm[0] = m; } };
          MarshintineSmokeworks.BOXES.clear(); mm[0] = 3;
          MarshintineSmokeworks.Box lb = MarshintineSmokeworks.box("1,1,1"); lb.kind = 182; lb.in = 2; lb.fuel = 100f;
          MarshintineSmokeworks.tick(lw, 1f);
          check("lit while working, facing kept", mm[0] == (3 | MarshintineSmokeworks.LIT));
          lb.fuel = 0f; MarshintineSmokeworks.tick(lw, 1f);
          check("goes dark when the fire dies", mm[0] == 3);
          MarshintineSmokeworks.BOXES.clear(); }
        String mesh = src("MarshintineMeshBuilder.java");
        check("drawn as models", mesh.contains("emitWorkshop(s.baseWx + lx, y, s.baseWz + lz") && mesh.contains("MarshintineSmokeworks.isWorkshop(snap.extLocal(lx, y, lz))) return false;")
                && mesh.contains("MarshintineSmokeworks.isWorkshop(snap.extLocal(lx, y, lz))) return true;"));
        check("placed facing the player", app.contains("!MarshintineSmokeworks.isWorkshop(block)") && app.contains("MarshintineSmokeworks.isWorkshop(flatPlace)") && app.contains("meta = MarshintineKilns.placeMeta(yaw)"));


    }

    static int findCraft(int[] grid) {
        try {
            java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
            m.setAccessible(true);
            int[] r = (int[]) m.invoke(null, (Object) grid);
            return r == null ? 0 : r[0];
        } catch (Exception e) { return -1; }
    }
}
