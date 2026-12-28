package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.146 Waystations and Warp Scrolls: the Worlds Waystones network, warp scrolls and waystation towers. */
public class V01146WaystationsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        long seed = 20261225L;
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        MarshintineTerrainGen.active = s;
        MarshintineItemRegistry.ItemDef w = MarshintineItemRegistry.get(648), sc = MarshintineItemRegistry.get(649);
        check(w != null && w.displayName.equals("WAYSTATION") && w.placeableBlockId == MarshintineStates114.STONE_HOST && sc != null && sc.displayName.equals("WARP SCROLL") && sc.maxStack == 1, "two new items: the Waystation (placed as a block) and the Warp Scroll");
        check(MarshintineItemRegistry.LAST_EXTRA >= 649 && MarshintineWorld114.GEN_VERSION >= 169, "the item list reaches 649; new worlds are generation 169 or later");
        check(Arrays.equals(MarshintineWaystations.recipe(new int[]{0, 273, 0, 3, 7, 3, 3, 3, 3}, 3, 3), new int[]{648, 1}) && MarshintineWaystations.recipe(new int[]{3, 3, 3, 3, 3, 3, 3, 3, 3}, 3, 3) == null, "crafted from a skeer shard over a rose crystal, set in Highland Slate");
        // states
        for (int m : new int[]{MarshintineWaystations.S_BASE, MarshintineWaystations.S_TOP, MarshintineWaystations.S_TOP_LIT})
            check(MarshintineStates114.cubeTile(25, m, 2) != null && MarshintineStates114.dropFor(25, m) == 648, "state " + m + " has faces and drops the waystation");
        check(!Arrays.equals(MarshintineStates114.cubeTile(25, MarshintineWaystations.S_TOP, 2), MarshintineStates114.cubeTile(25, MarshintineWaystations.S_TOP_LIT, 2)) && MarshintineWaystations.lightAs(MarshintineWaystations.S_TOP_LIT) > 0 && MarshintineWaystations.lightAs(MarshintineWaystations.S_TOP) == 0, "a woken waystation's runes light up");
        check(!Arrays.equals(MarshintineWaystations.runes16(false), MarshintineWaystations.runes16(true)) && MarshintineWaystations.icon16(648) != null && MarshintineWaystations.icon16(649) != null, "art: dark and lit runes, and both icons");
        // the registry
        Path realm = Files.createTempDirectory("ways");
        MarshintineWaystations.open(realm);
        MarshintineWaystations.Station a1 = MarshintineWaystations.register(seed, 0, 10, 70, 20, 1, 0);
        MarshintineWaystations.Station a2 = MarshintineWaystations.register(seed, MarshintineOldKeeps.HOLLOW, 300, 140, 200, 25, MarshintineOldKeeps.S_HOLLOWSTONE);
        MarshintineWaystations.Station a3 = MarshintineWaystations.register(seed, 0, -50, 66, 5, 2, 0);
        check(MarshintineWaystations.register(seed, 0, 10, 70, 20, 1, 0) == a1, "the same stone is one waystation");
        check(!a1.name.isBlank() && !a1.name.equals(a3.name) && a1.name.length() <= MarshintineWaystations.NAME_MAX, "each gets a name of its place (" + a1.name + ", " + a2.name + ", " + a3.name + ")");
        check(MarshintineWaystations.network().isEmpty(), "waystations that were never woken don't show in the Worlds Waystones");
        a1.active = true; a2.active = true;
        check(MarshintineWaystations.network().size() == 2 && MarshintineWaystations.network().contains(a2), "woken ones do, from every dimension");
        MarshintineWaystations.Scroll ws = new MarshintineWaystations.Scroll(7, a2.id, "To the Glass");
        MarshintineWaystations.SCROLLS.put(7, ws);
        MarshintineWaystations.save();
        MarshintineWaystations.open(null);
        check(MarshintineWaystations.STATIONS.isEmpty(), "closing the realm forgets them");
        MarshintineWaystations.open(realm);
        MarshintineWaystations.Station b2 = MarshintineWaystations.at(MarshintineOldKeeps.HOLLOW, 300, 140, 200);
        check(MarshintineWaystations.STATIONS.size() == 3 && b2 != null && b2.active && b2.name.equals(a2.name) && b2.iconId == 25 && b2.iconMeta == MarshintineOldKeeps.S_HOLLOWSTONE, "they are saved with the realm: place, dimension, name, woken, and the block under them");
        check(MarshintineWaystations.SCROLLS.get(7) != null && MarshintineWaystations.SCROLLS.get(7).name().equals("To the Glass"), "warp scrolls are saved too");
        MarshintineWaystations.Station n4 = MarshintineWaystations.register(seed, 0, 99, 70, 99, 1, 0);
        check(n4.id > b2.id, "new waystations never reuse an id");
        MarshintineWaystations.remove(0, 99, 70, 99);
        check(MarshintineWaystations.at(0, 99, 70, 99) == null, "a broken waystation leaves the network");
        Files.writeString(MarshintineRealmLayout.dataDir(realm).resolve("waystations.txt"), "garbage\n3|0|x|1|2|1|1|0|Bad\n" + Files.readString(MarshintineRealmLayout.dataDir(realm).resolve("waystations.txt")) + "1|0|0|0|0|1|1|0|Duplicate id\n");
        MarshintineWaystations.open(realm);
        check(MarshintineWaystations.STATIONS.size() == 3, "a damaged line or a repeated id is skipped, not a crash");
        // names
        MarshintineWaystations.Station dup = new MarshintineWaystations.Station(); dup.name = "Rowan Cairn"; MarshintineWaystations.STATIONS.add(dup);
        check(MarshintineWaystations.uniqueName("Rowan Cairn").equals("Rowan Cairn II"), "two waystations never share a name");
        MarshintineWaystations.STATIONS.remove(dup);
        check(MarshintineWaystations.clean("A|B\nC").equals("A/B C") && MarshintineWaystations.clean("x".repeat(60)).length() == MarshintineWaystations.NAME_MAX, "names are kept safe for the save file and short enough to show");
        check(!MarshintineWaystations.nameFor(seed, MarshintineOldKeeps.HOLLOW, 5, 5).isBlank() && !MarshintineWaystations.nameFor(seed, MarshintineNexusHub.NEXUS, 5, 5).isBlank(), "names in every dimension");
        // icons
        check(MarshintineWaystations.iconItem(1, 0) == 1 && MarshintineWaystations.iconItem(0, 0) == 3 && MarshintineWaystations.iconItem(25, MarshintineLibrary.S_LECTERN) == MarshintineLibrary.LECTERN, "the screen shows the block a waystation stands on (Smooth Stone states as what they drop)");
        // tooltips
        List<MarshintineTooltip.Line> tip = MarshintineWaystations.tooltip(7);
        check(tip.get(0).text().equals("TO THE GLASS") && tip.stream().anyMatch(l -> l.text().contains(a2.name.toUpperCase(Locale.ROOT)) && l.text().contains("HOLLOW")), "a warp scroll says its name and where it goes");
        check(MarshintineWaystations.tooltip(999).stream().anyMatch(l -> l.text().contains("bind")), "an unbound one says how to bind it");
        check(BetaMenuSystem.keepsTag(649), "a warp scroll keeps its binding when moved");
        // towers
        int towers = 0; MarshintineWaystations.Tower t0 = null;
        for (int gx = -3; gx <= 3; gx++) for (int gz = -3; gz <= 3; gz++) { MarshintineWaystations.Tower t = MarshintineWaystations.tower(seed, gx, gz, s); if (t != null) { towers++; if (t0 == null) t0 = t; } }
        check(towers >= 8 && towers <= 35, "waystation towers dot the Highlands (" + towers + " in 49 cells)");
        InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(Math.floorDiv(t0.x(), 16), Math.floorDiv(t0.z(), 16));
        MarshintineLootEngine.resetPending();
        MarshintineWaystations.generateTowers(ch, seed, s);
        int lx = Math.floorMod(t0.x(), 16), lz = Math.floorMod(t0.z(), 16), roof = t0.base() + MarshintineWaystations.TOWER_H;
        check((ch.get(lx, roof + 1, lz) & 0xFF) == 25 && ch.meta(lx, roof + 1, lz) == MarshintineWaystations.S_BASE && ch.meta(lx, roof + 2, lz) == MarshintineWaystations.S_TOP, "a tower has a sleeping waystation on its roof (" + t0.name() + ")");
        check(MarshintineLootEngine.PENDING_CHEST_LOOT.containsValue(MarshintineWaystations.TOWER_LOOT) || Math.floorMod(t0.x() + 1, 16) == 0, "and a chest for its keeper's things");
        check(MarshintineLootEngine.has(MarshintineWaystations.TOWER_LOOT), "the tower loot table loads");
        check(t0.name().equals(MarshintineWaystations.nameFor(seed, 0, t0.x(), t0.z())), "a tower's waystation takes the tower's name when woken");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 168;
        InfiniteChunkWorld.Chunk ch2 = new InfiniteChunkWorld.Chunk(Math.floorDiv(t0.x(), 16), Math.floorDiv(t0.z(), 16));
        MarshintineWaystations.generateTowers(ch2, seed, old);
        check((ch2.get(lx, roof + 1, lz) & 0xFF) == 0, "older worlds get no towers");
        // wiring
        String src = "src/main/java/xyz/etworks/marshintine/";
        String in = Files.readString(Path.of(src + "MarshintineInputHandler.java")), app = Files.readString(Path.of(src + "MarshintineGameApp.java")), menu = Files.readString(Path.of(src + "BetaMenuSystem.java"));
        check(in.indexOf("MarshintineWaystations.rightClick(app)") >= 0 && in.indexOf("MarshintineWaystations.rightClick(app)") < in.indexOf("app.phaseCRightClick(win)"), "right-click reaches waystations before a scroll in hand opens as a book");
        check(app.contains("MarshintineWaystations.S_TOP); MarshintineWaystations.placed(") && app.contains("void openWaystones("), "placing sets both halves; the screen opens");
        check(menu.contains("WAYSTONE_UI") && MarshintineWaystations.TITLE.equals("WORLDS WAYSTONES") && MarshintineWaystations.PER_PAGE == 27, "the Worlds Waystones screen: a chest-like grid of 27 a page");
        check(!MarshintineSubsystemOrchestrator.waystonesEnabled, "the old prototype crystal-lamp waystones are retired");
        check(Files.readString(Path.of(src + "MarshintineMeshBuilder.java")).contains("emitWaystation("), "it is drawn as a 3D model");
        check(Files.readString(Path.of("IDS.md")).contains("| 648 |") && Files.readString(Path.of("IDS.md")).contains("| 649 |"), "IDS.md lists 648 and 649");
        System.out.println((fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED"));
        if (fails > 0) System.exit(1);
    }
}
