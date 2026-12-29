package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** v0.1.173 The Great Unstating: blocks that lived in another block's states get their own ids (their items'). */
public class V01173UnstatingTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws IOException { return Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        // ---------------- the table ----------------
        Collection<MarshintineUnstated.Variant> all = MarshintineUnstated.all();
        check("171 unstated blocks (" + all.size() + ")", all.size() == 171);
        boolean own = true, notFlat = true;
        Set<Integer> ids = new HashSet<>();
        for (MarshintineUnstated.Variant v : all) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(v.id());
            own &= d != null && d.key.equals(v.key()) && d.placeableBlockId == v.host() && (d.placeMeta & 0xFF) == v.base() && v.span() >= 1;
            notFlat &= !MarshintineFlatBlocks.isFlat(v.id()) && v.id() > 255 && ids.add(v.id());
        }
        check("each unstated block's id is its own item's", own);
        check("no id twice, none a flattened block", notFlat);
        boolean covered = true;
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) {
            if (!d.block || d.id <= 255 || d.placeableBlockId <= 0 || d.placeableBlockId > 255 || (d.placeMeta & 0xFF) == 0) continue;
            int u = MarshintineUnstated.idOf(d.placeableBlockId, d.placeMeta);
            if (u == 0 || MarshintineUnstated.get(u).base() != (d.placeMeta & 0xFF)) { covered = false; System.out.println("  not unstated: " + d.key); }
        }
        check("every item that placed a state now names an unstated block", covered);
        boolean rows = true;
        for (MarshintineUnstated.Variant v : all) {
            for (int m = v.base(); m < v.base() + v.span(); m++) rows &= MarshintineUnstated.idOf(v.host(), m) == v.id();
            rows &= MarshintineUnstated.idOf(v.host(), 0) == 0;   // state 0 is always the host itself
        }
        check("a variant owns its states up to the next one; state 0 stays the host", rows);
        var basalt = MarshintineUnstated.get(349);
        check("Basalt is block 349: Smooth Stone in state 3", basalt != null && basalt.host() == 25 && basalt.base() == 3 && basalt.span() == 1 && basalt.key().equals("basalt"));
        var carved = MarshintineUnstated.get(454);
        check("a Carved Pumpkin owns the four ways it faces (55..58), the Jack o'Lantern starts at 59",
                carved.base() == 55 && carved.span() == 4 && MarshintineUnstated.idOf(25, 58) == 454 && MarshintineUnstated.idOf(25, 59) == 455);
        check("a coloured torch owns its colour's sixteen states (gold 48..63)", MarshintineUnstated.idOf(13, 48) == 756 && MarshintineUnstated.idOf(13, 53) == 756 && MarshintineUnstated.idOf(13, 64) == 757 && MarshintineUnstated.idOf(13, 5) == 0);
        check("silver birch logs keep their axis (4..7); roofs and the barrel are their own blocks",
                MarshintineUnstated.idOf(4, 6) == 361 && MarshintineUnstated.idOf(4, 2) == 0 && MarshintineUnstated.idOf(53, 130) == 324 && MarshintineUnstated.idOf(53, 127) == 0 && MarshintineUnstated.idOf(10, 1) == 345);
        check("beds and the old trapdoor item stay as they were (their state is not their kind)", MarshintineUnstated.get(728) == null && MarshintineUnstated.get(151) == null);
        check("exists(): unstated ids are blocks now, unknown ids still aren't", MarshintineBlockData.exists(349) && MarshintineBlockData.exists(756) && !MarshintineBlockData.exists(60000) && !MarshintineBlockData.exists(500 + 1000));
        check("resolve: the state within the block, a full owned state, or the default",
                Arrays.equals(MarshintineUnstated.resolve(454, 2), new int[]{25, 57}) && Arrays.equals(MarshintineUnstated.resolve(454, 58), new int[]{25, 58})
                && Arrays.equals(MarshintineUnstated.resolve(454, 200), new int[]{25, 55}) && Arrays.equals(MarshintineUnstated.resolve(25, 7), new int[]{25, 7}));
        check("identity", MarshintineUnstated.identity(25, 3) == 349 && MarshintineUnstated.identity(25, 0) == 25 && MarshintineUnstated.identity(853, 0) == 853 && MarshintineUnstated.identity(1, 0) == 1);

        // ---------------- names ----------------
        check("names: the block's own name, its own state in brackets",
                MarshintineBlockNames.nameOf(349, 0).equals("marshintine:basalt") && MarshintineBlockNames.nameOf(25, 3).equals("marshintine:basalt")
                && MarshintineBlockNames.nameOf(25, 56).equals("marshintine:carved_pumpkin[1]") && MarshintineBlockNames.nameOf(13, 51).equals("marshintine:gold_torch[3]")
                && MarshintineBlockNames.nameOf(25, 0).equals("marshintine:smooth_stone"));
        check("parse: own numbers and own states",
                Arrays.equals(MarshintineBlockNames.parse("349"), new int[]{25, 3}) && Arrays.equals(MarshintineBlockNames.parse("454:2"), new int[]{25, 57})
                && Arrays.equals(MarshintineBlockNames.parse("carved_pumpkin[1]"), new int[]{25, 56}) && Arrays.equals(MarshintineBlockNames.parse("marshintine:basalt"), new int[]{25, 3})
                && Arrays.equals(MarshintineBlockNames.parse("gold_torch[3]"), new int[]{13, 51}) && Arrays.equals(MarshintineBlockNames.parse("25:3"), new int[]{25, 3}));
        boolean round = true;
        for (MarshintineUnstated.Variant v : all) for (int m = v.base(); m < Math.min(256, v.base() + v.span()); m += Math.max(1, v.span() / 4)) {
            int[] back = MarshintineBlockNames.parse(MarshintineBlockNames.nameOf(v.host(), m));
            if (back == null || back[0] != v.host() || back[1] != m) { round = false; System.out.println("  round trip " + v.key() + " " + m + " -> " + MarshintineBlockNames.nameOf(v.host(), m)); break; }
        }
        check("every unstated state's name reads back as the same host and state", round);

        // ---------------- the world ----------------
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getBlock(0, 64, 0);
        w.setBlock(1, 120, 1, 349);
        check("placing 349 stores Smooth Stone in state 3, and the cell says Basalt", w.getBlock(1, 120, 1) == 25 && w.getMeta(1, 120, 1) == 3 && w.identityIfLoaded(1, 120, 1) == 349 && w.getBlockId(1, 120, 1) == 25);
        w.setBlock(2, 120, 1, 454, 2);
        w.setBlockId(3, 120, 1, 756);
        check("with a state, and through setBlockId", w.getMeta(2, 120, 1) == 57 && w.identityIfLoaded(2, 120, 1) == 454 && w.getBlock(3, 120, 1) == 13 && w.getMeta(3, 120, 1) == 48);
        InfiniteChunkWorld.Chunk ch = w.chunks.get(InfiniteChunkWorld.key(0, 0));
        ch.set(4, 120, 1, 345);
        check("a chunk given an unstated id (structures, loaders) stores host and state", ch.get(4, 120, 1) == 10 && ch.meta(4, 120, 1) == 1);
        w.setBlock(5, 120, 1, (byte) 25);
        check("plain Smooth Stone is still itself", w.identityIfLoaded(5, 120, 1) == 25);

        // ---------------- commands ----------------
        String r = MarshintineBlockCommands.run("blockat", new String[]{"1", "120", "1"}, w, 0, 0, 0);
        check("/blockat names the block and both numbers (" + r + ")", r.contains("BASALT") && r.contains("349, STORED AS 25:3"));
        MarshintineBlockCommands.run("setblock", new String[]{"6", "120", "1", "349"}, w, 0, 0, 0);
        check("/setblock takes an unstated block's own number", w.identityIfLoaded(6, 120, 1) == 349);
        for (int i = 0; i < 4; i++) { w.setBlock(i, 121, 3, (byte) 25); w.setMeta(i, 121, 3, 55 + i); }
        w.setBlock(4, 121, 3, 455); w.setBlock(5, 121, 3, 349);
        r = MarshintineBlockCommands.run("fill", new String[]{"0", "121", "3", "5", "121", "3", "drystane", "replace", "carved_pumpkin"}, w, 0, 0, 0);
        check("/fill ... replace carved_pumpkin takes every way it faces, nothing else (" + r + ")", r.startsWith("FILLED 4 ") && w.getBlockId(0, 121, 3) == 772 && w.getBlockId(3, 121, 3) == 772 && w.identityIfLoaded(4, 121, 3) == 455 && w.identityIfLoaded(5, 121, 3) == 349);
        w.setBlock(0, 122, 3, (byte) 25); w.setBlock(1, 122, 3, 349);
        MarshintineBlockCommands.run("fill", new String[]{"0", "122", "3", "1", "122", "3", "drystane", "replace", "smooth_stone"}, w, 0, 0, 0);
        check("replace smooth_stone leaves Basalt alone", w.getBlockId(0, 122, 3) == 772 && w.identityIfLoaded(1, 122, 3) == 349);

        // ---------------- palette ----------------
        Map<Integer, String> cur = MarshintineBlockPalette.current();
        check("blocks.palette lists unstated blocks by their own ids", "marshintine:basalt".equals(cur.get(349)) && "marshintine:gold_torch".equals(cur.get(756)) && "marshintine:smooth_stone".equals(cur.get(25)) && "marshintine:drystane".equals(cur.get(772)));
        Path tmp = Files.createTempDirectory("unstate");
        MarshintineBlockPalette.write(tmp);
        Map<Integer, String> back = MarshintineBlockPalette.read(tmp);
        check("the palette reads back and asks for no moves (saves need no conversion)", back != null && back.equals(cur) && MarshintineBlockPalette.plan(back).isEmpty());
        Map<Integer, String> older = new LinkedHashMap<>(back); older.keySet().removeIf(MarshintineUnstated::isUnstated);
        check("an older realm's palette (no unstated ids) needs nothing moved either", MarshintineBlockPalette.plan(older).isEmpty());

        // ---------------- structures and scripts ----------------
        check("a structure palette naming basalt places Basalt, not plain Smooth Stone", RbiNbtStructureEngine.resolveBlockId("marshintine:basalt") == 349 && RbiNbtStructureEngine.resolveBlockName("basalt") == 25 && RbiNbtStructureEngine.resolveBlockId("timber_planks") == 10);
        String app = src("MarshintineGameApp.java");
        check("scripts read a block's own id; F3 shows it", app.contains("return g.chunkWorld.identityIfLoaded(x, y, z);") && app.contains("chunkWorld.identityIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2])")
                && MarshintineFieldNotes.idName(349).equals("marshintine:basalt") && MarshintineFieldNotes.idName(25).equals("marshintine:smooth_stone"));
        String idsMd = Files.readString(Path.of("IDS.md"), StandardCharsets.UTF_8);
        check("IDS.md explains unstated ids", idsMd.contains("Unstated blocks") && idsMd.contains("349"));

        System.out.println("V01173UnstatingTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01173 TESTS PASSED");
        else System.exit(1);
    }
}
