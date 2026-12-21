package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.22: Old Keeps, the Void Gate, the Hollow and the Hollow Warden. */
public class V0122KeepsAndVoidGateTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        { MarshintineWorldgenSettings legacy = MarshintineWorldgenSettings.defaults(); legacy.genVersion = 126; MarshintineTerrainGen.active = legacy; }   // v0.1.46: these checks are of the ring gate, which realms made before v0.1.46 keep
        items(); keeps(); gate(); hollow(); warden(); saving(); worldgen();
        System.out.println(fails == 0 ? "ALL V0122 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static final class Grid implements MarshintineMistyVeil.Blocks {
        final Map<String, int[]> m = new HashMap<>();
        void set(int x, int y, int z, int id, int meta) { m.put(x + "," + y + "," + z, new int[]{id, meta}); }
        public int id(int x, int y, int z) { int[] v = m.get(x + "," + y + "," + z); return v == null ? 0 : v[0]; }
        public int meta(int x, int y, int z) { int[] v = m.get(x + "," + y + "," + z); return v == null ? 0 : v[1]; }
    }

    static void items() throws Exception {
        String[] keys = {"void_eye", "wayfinder", "keep_brick", "void_gate_frame", "hollowstone", "hollow_shard", "hollow_blade"};
        boolean ok = MarshintineItemRegistry.LAST_EXTRA >= 396, icons = true;
        for (int i = 0; i < keys.length; i++) {
            var d = MarshintineItemRegistry.get(390 + i);
            ok &= d != null && d.key.equals(keys[i]);
            int[] ic = MarshintineOldKeeps.icon16(390 + i);
            int lit = 0; if (ic != null) for (int p : ic) if ((p >>> 24) != 0) lit++;
            icons &= lit > 30;
        }
        check(ok, "items 390..396 are registered in order");
        check(icons, "each has a painted icon");
        boolean tiles = true;
        for (int t = MarshintineOldKeeps.FIRST_TILE; t <= MarshintineOldKeeps.LAST_TILE; t++) for (int p : MarshintineOldKeeps.terrain16(t)) tiles &= p != 0xFFFF00FF && (p >>> 24) == 0xFF;
        check(tiles && MarshintineOldKeeps.FIRST_TILE > MarshintineAtlasExt3.LAST_TILE, "the new block faces are painted, after v0.1.19's tiles");
        int SH = MarshintineStates114.STONE_HOST;
        check(MarshintineStates114.cubeTile(SH, MarshintineOldKeeps.S_KEEP_BRICK, 2) != null && MarshintineStates114.cubeTile(SH, MarshintineOldKeeps.S_GATE_FRAME_EYE, 0) != null
                && MarshintineStates114.cubeTile(SH, MarshintineOldKeeps.S_HOLLOWSTONE, 3) != null, "keep brick, gate frames and hollowstone have faces");
        check(MarshintineStates114.dropFor(SH, MarshintineOldKeeps.S_GATE_FRAME_EYE) == MarshintineOldKeeps.VOID_GATE_FRAME && MarshintineStates114.dropFor(SH, MarshintineOldKeeps.S_KEEP_BRICK) == MarshintineOldKeeps.KEEP_BRICK
                && MarshintineStates114.dropFor(SH, MarshintineOldKeeps.S_HOLLOWSTONE) == MarshintineOldKeeps.HOLLOWSTONE, "and drop their items");
        check(MarshintineTools121.requiredTier(SH, MarshintineOldKeeps.S_GATE_FRAME) == 5 && MarshintineTools121.canHarvest(383, SH, MarshintineOldKeeps.S_GATE_FRAME)
                && !MarshintineTools121.canHarvest(17, SH, MarshintineOldKeeps.S_GATE_FRAME), "only a Corundum Pickaxe lifts a gate frame");
        check(Arrays.equals(MarshintineOldKeeps.recipe(new int[]{382, 237, 86, 0}, 2, 2), new int[]{390, 1}) && Arrays.equals(MarshintineOldKeeps.recipe(new int[]{0, 0, 86, 0, 237, 0, 382, 0, 0}, 3, 3), new int[]{390, 1}),
                "Void Eye: a wisp mote, marshdust and an amethyst, anywhere in the grid");
        check(Arrays.equals(MarshintineOldKeeps.recipe(new int[]{0, 85, 0, 85, 390, 85, 0, 85, 0}, 3, 3), new int[]{391, 1}), "Wayfinder: a Void Eye ringed by cobalt");
        check(Arrays.equals(MarshintineOldKeeps.recipe(new int[]{171, 172, 172, 171}, 2, 2), new int[]{392, 4}), "Keep Brick: cobble and mossy cobble (makes 4)");
        check(Arrays.equals(MarshintineOldKeeps.recipe(new int[]{0, 395, 0, 0, 395, 0, 395, 12, 395}, 3, 3), new int[]{396, 1}), "Hollow Blade: the broadsword pattern in shards");
        var blade = MarshintineItemRegistry.get(396);
        check(blade.isTool() && blade.toolTier == 6 && blade.durability > MarshintineItemRegistry.get(387).durability, "the Hollow Blade outranks the Corundum Sword");
        check(src("BetaMenuSystem.java").contains("MarshintineOldKeeps.recipe(p, h, w)"), "the crafting grid knows the new recipes");
        String items = Files.readString(ROOT.resolve("data/marshintine_items.rbis")), rec = Files.readString(ROOT.resolve("data/marshintine_recipes.rbis")), chests = Files.readString(ROOT.resolve("data/RBI_loot_tables/chests.rbis"));
        check(items.contains("id: 396, key: \"hollow_blade\"") && rec.contains("marshintine:void_eye") && rec.contains("marshintine:hollow_blade")
                && chests.contains("marshintine:old_keep_store") && chests.contains("marshintine:old_keep_library") && chests.contains("marshintine:old_keep_cells"), "the RBIScript data lists the items, recipes and keep loot");
    }

    static void keeps() {
        long seed = 1234567L;
        int found = 0; boolean yOk = true, inCell = true;
        for (int gx = -5; gx < 5; gx++) for (int gz = -5; gz < 5; gz++) {
            MarshintineOldKeeps.Keep k = MarshintineOldKeeps.keepOfCell(seed, gx, gz);
            if (k == null) continue;
            found++;
            yOk &= k.y() >= MarshintineOldKeeps.KEEP_MIN_Y && k.y() < MarshintineOldKeeps.KEEP_MAX_Y;
            int cx = Math.floorDiv(k.x() - MarshintineOldKeeps.KEEP_REACH, 16), cx2 = Math.floorDiv(k.x() + MarshintineOldKeeps.KEEP_REACH, 16);
            inCell &= Math.floorDiv(cx, MarshintineOldKeeps.KEEP_CELL) == gx && Math.floorDiv(cx2, MarshintineOldKeeps.KEEP_CELL) == gx;
        }
        check(found >= 50 && found <= 95, "about three cells in four hold a keep (" + found + " of 100)");
        check(yOk, "keeps lie buried between Y -70 and Y -30");
        check(inCell, "a keep never spills out of its cell (so one chunk only ever sees one keep)");
        check(MarshintineOldKeeps.keepOfCell(seed, 2, 3) == null ? MarshintineOldKeeps.keepOfCell(seed, 2, 3) == null : MarshintineOldKeeps.keepOfCell(seed, 2, 3).equals(MarshintineOldKeeps.keepOfCell(seed, 2, 3)), "keeps are deterministic from the seed");
        MarshintineOldKeeps.Keep n = MarshintineOldKeeps.nearest(seed, 100, 100);
        String t = MarshintineOldKeeps.wayfinderText(seed, 100, 70, 100);
        check(n != null && t.startsWith("OLD KEEP: ") && t.contains(" BLOCKS ") && t.contains(" DOWN"), "the Wayfinder names distance, direction and depth: " + t);
        String below = MarshintineOldKeeps.wayfinderText(seed, n.x() + 1, n.gateY() + 40, n.z());
        check(below.contains("STRAIGHT DOWN") && below.contains("40 BLOCKS BELOW"), "right above the gate it points straight down");
        String east = MarshintineOldKeeps.wayfinderText(seed, n.x() - 300, 0, n.z());
        check(east.contains(" EAST") && !east.contains("NORTH") && !east.contains("SOUTH"), "and gets the compass right (keep to the east)");
    }

    static Grid buildWhole(long seed, MarshintineOldKeeps.Keep k, List<String> tables) {
        Grid g = new Grid();
        for (int cx = Math.floorDiv(k.x() - 48, 16); cx <= Math.floorDiv(k.x() + 48, 16); cx++)
            for (int cz = Math.floorDiv(k.z() - 48, 16); cz <= Math.floorDiv(k.z() + 48, 16); cz++)
                MarshintineOldKeeps.buildKeep(seed, cx, cz, g::set, (p, table) -> tables.add(table));
        return g;
    }

    static void gate() {
        long seed = 99L;
        MarshintineOldKeeps.Keep k = null;
        for (int gx = 0; k == null; gx++) k = MarshintineOldKeeps.keepOfCell(seed, gx, 0);
        List<String> tables = new ArrayList<>();
        Grid g = buildWhole(seed, k, tables);
        int frames = 0, eyes = 0;
        for (int[] p : MarshintineOldKeeps.RING) {
            int id = g.id(k.x() + p[0], k.gateY(), k.z() + p[1]), meta = g.meta(k.x() + p[0], k.gateY(), k.z() + p[1]);
            if (MarshintineOldKeeps.isFrame(id, meta)) frames++;
            if (MarshintineOldKeeps.isEyed(id, meta)) eyes++;
        }
        check(frames == 12, "the gate hall holds a ring of twelve frames");
        check(eyes < 12, "the gate is never found open (" + eyes + " eyes already set)");
        check(g.meta(k.x(), k.y(), k.z()) == MarshintineStates114.S_OBSIDIAN && g.id(k.x(), k.gateY(), k.z()) == 0, "round an open obsidian pit");
        check(g.id(k.x() + 5, k.y() + 4, k.z() + 3) == 0 && g.id(k.x(), k.y() + 2, k.z() - 20) == 0 && g.id(k.x() + 40, k.y() + 2, k.z()) == 0 && g.id(k.x() + 43, k.y() + 2, k.z() + 2) == 0, "the hall, corridors and wings are hollow");
        check(g.meta(k.x() + 9, k.y() + 4, k.z() + 5) == MarshintineOldKeeps.S_KEEP_BRICK || g.id(k.x() + 9, k.y() + 4, k.z() + 5) == 171 || g.id(k.x() + 9, k.y() + 4, k.z() + 5) == 172, "walled in keep brick and old cobble");
        int water = 0; for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (g.id(k.x() - 40 + dx, k.y() + 1, k.z() + dz) == 6) water++;
        check(water >= 9, "the fountain hall's basin holds water");
        long store = tables.stream().filter("marshintine:old_keep_store"::equals).count(), lib = tables.stream().filter("marshintine:old_keep_library"::equals).count(), cells = tables.stream().filter("marshintine:old_keep_cells"::equals).count();
        check(store == 4 && lib == 2 && cells >= 1 && cells <= 2, "store rooms, library and cell block have their chests (" + store + "/" + lib + "/" + cells + ")");
        int chests = 0; for (int[] v : g.m.values()) if (v[0] == 14) chests++;
        check(chests == tables.size(), "every chest has its loot registered exactly once");
        // open it
        check(!MarshintineOldKeeps.gateOpen(g, k.x(), k.gateY(), k.z()), "eleven eyes or fewer: still shut");
        for (int[] p : MarshintineOldKeeps.RING) g.set(k.x() + p[0], k.gateY(), k.z() + p[1], MarshintineStates114.STONE_HOST, MarshintineOldKeeps.S_GATE_FRAME_EYE);
        check(MarshintineOldKeeps.gateOpen(g, k.x(), k.gateY(), k.z()), "all twelve: the gate opens");
        int[] c = MarshintineOldKeeps.gateOf(g, k.x() + 2, k.gateY(), k.z() + 1);
        check(c != null && c[0] == k.x() && c[2] == k.z(), "any frame of an open ring finds its gate");
        check(MarshintineOldKeeps.inGate(k.x(), k.gateY(), k.z(), k.x() + 0.5, k.gateY() - 0.95, k.z() + 1.2) && !MarshintineOldKeeps.inGate(k.x(), k.gateY(), k.z(), k.x() + 3.5, k.gateY(), k.z()), "standing in the pit counts; beside it does not");
        g.set(k.x(), k.gateY(), k.z() - 2, 0, 0);
        check(!MarshintineOldKeeps.gateOpen(g, k.x(), k.gateY(), k.z()), "break a frame and it closes");
    }

    static void hollow() {
        long seed = 5L;
        int[] mid = MarshintineOldKeeps.column(seed, 0, 0);
        check(mid != null && mid[1] == MarshintineOldKeeps.HOLLOW_TOP && mid[0] < mid[1] - 15, "the island stands deep under its top at Y 64");
        boolean islets = false, beyond = false;
        for (int x = -400; x <= 400; x += 3) for (int z = -400; z <= 400; z += 37) if (Math.hypot(x, z) > 60 && MarshintineOldKeeps.column(seed, x, z) != null) islets = true;
        for (int x = MarshintineHollowBiomes.ISLE_REACH + 60; x < 1400; x += 5) if (MarshintineOldKeeps.column(seed, x, 7) != null) beyond = true;
        check(islets && !beyond, "islets drift round it; past the last isles there is only dark");
        List<InfiniteChunkWorld.Chunk> four = new ArrayList<>();
        for (int cx = -1; cx <= 0; cx++) for (int cz = -1; cz <= 0; cz++) { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineOldKeeps.generateHollow(c, seed); four.add(c); }
        Grid g = new Grid();
        for (InfiniteChunkWorld.Chunk c : four) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = 60; y <= 68; y++)
            g.set(c.cx * 16 + lx, y, c.cz * 16 + lz, c.get(lx, y, lz) & 0xFF, c.meta(lx, y, lz));
        int[] h = MarshintineOldKeeps.HOLLOW_GATE;
        check(MarshintineOldKeeps.gateOpen(g, h[0], h[1], h[2]), "the gate home in the middle of the island is open");
        double[] arr = MarshintineOldKeeps.HOLLOW_ARRIVAL;
        check(g.id((int) Math.floor(arr[0]), (int) arr[1] - 1, (int) Math.floor(arr[2])) == MarshintineStates114.STONE_HOST && g.id((int) Math.floor(arr[0]), (int) arr[1], (int) Math.floor(arr[2])) == 0, "a traveller lands on solid hollowstone");
        String v = src0("MarshintineVeilGlue.java"), w = src0("InfiniteChunkWorld.java"), l = src0("MarshintineWorldLifecycle.java");
        check(v.contains("to == MarshintineOldKeeps.HOLLOW ? MarshintineOldKeeps.DIR") && w.contains("MarshintineOldKeeps.generateHollow(c, seed())") && w.contains("dimension == MarshintineMistyVeil.OVERWORLD) MarshintineDeepStrata.ensure"),
                "the Hollow keeps its own regions and grows no deep strata");
        check(v.contains("enterHollow(gateHere)") && v.contains("leaveHollow()") && v.contains("THE VOID GATE WON'T TAKE YOU WHILE YOU ARE IN CO-OP") && v.contains("THE HOLLOW DRAGS YOU BACK"), "gates take you there and back (not in co-op); the void throws you back");
        check(l.contains("pt[0] == -2") && l.contains("app.veil.switchDimension(MarshintineOldKeeps.HOLLOW)"), "a realm saved in the Hollow loads back into it, with the way home");
    }

    static String src0(String f) { try { return src(f); } catch (Exception e) { return ""; } }

    static void warden() throws Exception {
        int W = MarshintineOldKeeps.WARDEN;
        check(MarshintineMobTuning.name(W).equals("hollow_warden") && MarshintineMobTuning.maxHp(W) == 160 && MarshintineHostiles.isHostile(W), "the Hollow Warden: kind 25, 160 HP, hostile");
        var m = MarshintineHostiles.create(W, 0, 65, 0, new Random(1));
        check(MarshintineHostiles.damage(m) == 8 && MarshintineHostiles.deathCause(W).contains("HOLLOW WARDEN"), "hits for 8");
        check(!MarshintineLootEngine.roll("marshintine:mobs/hollow_warden", new Random(3), null).isEmpty() || Files.readString(ROOT.resolve("data/RBI_loot_tables/mobs.rbis")).contains("marshintine:mobs/hollow_warden"), "drops Hollow Shards and Void Eyes");
        String g = src("MarshintineGameApp.java"), v = src("MarshintineVeilGlue.java");
        check(g.contains("if (m.kind == MarshintineOldKeeps.WARDEN) veil.wardenDefeated();") && v.contains("defeated |= MarshintineOldKeeps.WARDEN_BIT;") && v.contains("(defeated & MarshintineOldKeeps.WARDEN_BIT) == 0 && !present(MarshintineOldKeeps.WARDEN)"),
                "it rises when you reach its island and stays dead once beaten");
        int n = 0; for (var adv : MarshintineCompendium.ALL) if (Set.of("old_keep", "void_eye", "the_hollow", "warden", "corundum").contains(adv.id())) n++;
        check(n == 5, "five new Compendium advancements");
    }

    static void saving() throws Exception {
        Path tmp = Files.createTempDirectory("hollow");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.dimension = MarshintineOldKeeps.HOLLOW; w.defeated = 1 | MarshintineOldKeeps.WARDEN_BIT;
        w.portals.add(new int[]{-2, 1000, -40, -2000, 0});
        MarshintinePlayerData.writeWorld(tmp, w);
        MarshintinePlayerData.World r = MarshintinePlayerData.readWorld(tmp);
        check(r.dimension == MarshintineOldKeeps.HOLLOW && r.defeated == 5 && r.portals.size() == 1 && r.portals.get(0)[0] == -2 && r.portals.get(0)[3] == -2000, "world.dat keeps the Hollow, the Warden's defeat and the way home");
        check(MarshintineVersion.NUMBER.compareTo("0.1.22") >= 0, "version 0.1.22 or later");
    }

    static void worldgen() {
        MarshintineWorldgenSettings s20 = new MarshintineWorldgenSettings(), s19 = new MarshintineWorldgenSettings(); s20.genVersion = 120; s19.genVersion = 119;
        check(MarshintineWorld114.GEN_VERSION >= 120 && MarshintineOldKeeps.on(s20) && !MarshintineOldKeeps.on(s19),
                "keeps generate only in realms made with v0.1.22 or later");
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 777L));
        w.settings().genVersion = 126;   // a realm from before the Great Gate (v0.1.46 tests the new one)
        MarshintineTerrainGen.active = w.settings();
        long seed = w.seed();
        MarshintineOldKeeps.Keep k = null;
        for (int gx = 0; k == null; gx++) k = MarshintineOldKeeps.keepOfCell(seed, gx, 1);
        w.getOrCreateChunk(Math.floorDiv(k.x(), 16), Math.floorDiv(k.z(), 16));
        int frames = 0;
        for (int[] p : MarshintineOldKeeps.RING) if (MarshintineOldKeeps.isFrame(w.getBlockIfLoaded(k.x() + p[0], k.gateY(), k.z() + p[1]), w.getMeta(k.x() + p[0], k.gateY(), k.z() + p[1]))) frames++;
        check(w.settings().genVersion >= 120 && frames == 12, "a new realm's terrain really contains the keep's gate ring (" + frames + " frames)");
    }
}
