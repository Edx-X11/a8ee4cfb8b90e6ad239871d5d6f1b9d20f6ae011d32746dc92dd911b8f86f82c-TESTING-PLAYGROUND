package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.143 The Writer's Desk: scrolls, the Writer's Table, dyed paper and ink, dyed signs and ink-coloured tooltips. */
public class V01143WritersDeskTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        MarshintineItemRegistry.ItemDef t = MarshintineItemRegistry.get(644), s = MarshintineItemRegistry.get(645), w = MarshintineItemRegistry.get(646);
        check(t != null && t.displayName.equals("WRITER'S TABLE") && s != null && s.displayName.equals("SCROLL") && w != null && w.displayName.equals("WRITTEN SCROLL"), "three new items: Writer's Table, Scroll, Written Scroll");
        check(MarshintineItemRegistry.LAST_EXTRA == 646, "the item list ends at 646");
        check(s != null && s.maxStack == 1 && w != null && w.maxStack == 1, "scrolls do not stack (each holds its own writing)");
        int S = MarshintineItemRegistry.STICK, P = MarshintineItemRegistry.PAPER, F = MarshintineItemRegistry.FEATHER, B = MarshintineItemRegistry.BOOK;
        check(Arrays.equals(MarshintineWriting.recipe(new int[]{S, P, S}, 3, 1), new int[]{645, 1}), "stick, paper, stick rolls a scroll");
        boolean cols = true;
        for (int c = 0; c < 3; c++) { int[] g = new int[9]; g[c] = S; g[3 + c] = P; g[6 + c] = S; if (!Arrays.equals(MarshintineWriting.recipe(g, 3, 3), new int[]{645, 1})) cols = false; }
        check(cols, "the scroll works in any column of the 3x3 grid");
        check(Arrays.equals(MarshintineWriting.recipe(new int[]{0, F, 0, 10, B, 10, 10, 0, 10}, 3, 3), new int[]{644, 1}), "a feather on a book on planks makes the Writer's Table");
        check(MarshintineWriting.recipe(new int[]{P, S, P}, 3, 1) == null && MarshintineWriting.recipe(new int[]{10, 10, 10, 10, 10, 10, 10, 10, 10}, 3, 3) == null, "other grids make nothing here");
        // saving
        MarshintineBooks.Book b = new MarshintineBooks.Book();
        b.title = "THE ROAD TO LOPAN"; b.author = "MADDIE"; b.signed = true; b.kind = 1; b.paper = 2; b.ink = 4; b.pages.clear(); b.pages.add("NORTH OF THE LOCH");
        MarshintineBooks.Book back = MarshintineBooks.parse(MarshintineBooks.serialize(b));
        check(back != null && back.kind == 1 && back.paper == 2 && back.ink == 4 && back.title.equals("THE ROAD TO LOPAN") && back.pages.get(0).equals("NORTH OF THE LOCH"), "a scroll keeps its kind, paper and ink through a save");
        MarshintineBooks.Book plain = new MarshintineBooks.Book(); plain.pages.clear(); plain.pages.add("HELLO");
        String ps = MarshintineBooks.serialize(plain);
        check(!ps.contains("kind=") && !ps.contains("paper=") && !ps.contains("ink="), "an undyed book saves exactly as before (no new fields)");
        MarshintineBooks.Book pb = MarshintineBooks.parse(ps);
        check(pb != null && pb.kind == 0 && pb.paper == -1 && pb.ink == -1, "older books load as plain books");
        MarshintineBooks.Book bad = MarshintineBooks.parse(MarshintineBooks.serialize(b).replace("paper=2", "paper=99"));
        check(bad != null && bad.paper == -1, "a dye out of range loads as plain paper");
        // dyes
        check(MarshintineWriting.DYES.length == 8 && MarshintineWriting.DYE_NAMES.length == 8 && MarshintineWriting.PAPER.length == 8 && MarshintineWriting.INK.length == 8, "eight dyes, each with a paper and an ink colour");
        boolean allDye = true;
        for (int d = 0; d < 8; d++) if (MarshintineWriting.dyeIndex(MarshintineWriting.DYES[d]) != d || MarshintineItemRegistry.get(MarshintineWriting.DYES[d]) == null) allDye = false;
        check(allDye, "each dye is a real item and maps back to its index");
        check(MarshintineWriting.dyeIndex(4) == -1 && MarshintineWriting.validDye(8) == -1 && MarshintineWriting.validDye(-3) == -1, "anything else is not a dye");
        check(MarshintineWriting.paper(b) == MarshintineWriting.PAPER[2] && MarshintineWriting.ink(plain) == MarshintineWriting.PLAIN_INK, "a book's colours come from its dyes, else plain");
        Set<String> inks = new HashSet<>();
        for (float[] c : MarshintineWriting.INK) inks.add(Arrays.toString(c));
        check(inks.size() == 8, "eight different inks");
        // signs
        check(MarshintineWriting.signColour("2|HELLO") == -1, "an old sign has plain ink");
        String dyed = MarshintineWriting.withSignColour("2|HELLO\nTHERE", 1);
        check(dyed.equals("2,1|HELLO\nTHERE") && MarshintineWriting.signColour(dyed) == 1, "dye adds its colour after the facing");
        check(MarshintineWriting.withSignColour(dyed, 4).equals("2,4|HELLO\nTHERE"), "dyeing again replaces the colour");
        check(MarshintineWriting.withSignColour(dyed, -1).equals("2|HELLO\nTHERE"), "and clearing it leaves the old format");
        check(MarshintineWriting.signColour("2|A,B") == -1, "a comma in the writing is not a colour");
        check(MarshintineSigns.decodeFacing("3,5|X") == MarshintineSigns.decodeFacing("3|X"), "the facing reads the same with a colour");
        // block
        check(MarshintineStates114.cubeTile(25, MarshintineWriting.S_TABLE, 0) != null && !Arrays.equals(MarshintineStates114.cubeTile(25, MarshintineWriting.S_TABLE, 0), MarshintineStates114.cubeTile(25, MarshintineWriting.S_TABLE, 2)), "the table has a desk top and plain sides");
        check(MarshintineStates114.dropFor(25, MarshintineWriting.S_TABLE) == 644, "it drops itself");
        check(MarshintineWriting.icon16(644) != null && MarshintineWriting.icon16(645) != null && !Arrays.equals(MarshintineWriting.icon16(645), MarshintineWriting.icon16(646)), "icons for all three (the written scroll shows writing)");
        check(MarshintineWriting.writable(645) && MarshintineWriting.writable(MarshintineItemRegistry.BOOK_AND_QUILL) && !MarshintineWriting.writable(4), "books and scrolls can be written in");
        check(MarshintineLibrary.isBook(645) && MarshintineLibrary.isBook(646), "scrolls go on shelves and lecterns");
        // tooltip
        MarshintineWriting.CACHE.put(987654, b);
        List<MarshintineTooltip.Line> tip = MarshintineWriting.tooltip(646, 987654, "WRITTEN SCROLL");
        check(!tip.isEmpty() && tip.get(0).text().equals("THE ROAD TO LOPAN") && tip.get(0).r() == MarshintineWriting.INK[4][0] && tip.get(0).b() == MarshintineWriting.INK[4][2], "the tooltip shows the title in the scroll's ink");
        check(tip.size() >= 3 && tip.get(1).text().contains("BY MADDIE") && tip.get(2).text().contains("SULFUR PAPER"), "who wrote it and what it is dyed with");
        b.ink = 6; MarshintineWriting.forget(987654); MarshintineWriting.CACHE.put(987654, b);
        check(MarshintineWriting.tooltip(646, 987654, "X").get(0).r() != MarshintineWriting.INK[6][0], "charcoal ink is shown in gold so it can be read on the dark panel");
        check(MarshintineWriting.tooltip(645, 0, "SCROLL").get(0).text().equals("SCROLL"), "a blank scroll just shows its name");
        // wiring
        String src = "src/main/java/xyz/etworks/marshintine/";
        String in = Files.readString(Path.of(src + "MarshintineInputHandler.java")), menu = Files.readString(Path.of(src + "BetaMenuSystem.java")), app = Files.readString(Path.of(src + "MarshintineGameApp.java"));
        check(in.contains("MarshintineWriting.rightClick(app)") && in.indexOf("MarshintineWriting.rightClick(app)") < in.indexOf("MarshintineSigns.isSign(hitBlock)"), "right-click: a dye on a sign is handled before sign editing");
        check(menu.contains("MarshintineWriting.recipe(") && menu.contains("MarshintineWriting.tooltip("), "the workbench and tooltips know about it");
        check(app.contains("MarshintineWriting.forget") && app.contains("WRITTEN_SCROLL"), "signing a scroll makes a Written Scroll and refreshes its tooltip");
        String ids = Files.readString(Path.of("IDS.md"));
        check(ids.contains("| 644 |") && ids.contains("| 645 |") && ids.contains("| 646 |"), "IDS.md lists 644 to 646");
        System.out.println((fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED"));
        if (fails > 0) System.exit(1);
    }
}
