package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.144 Scrolls of the Realm: sealed explorer's charts and lore scrolls in every dimension, and the Veil's cists. */
public class V01144ScrollsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        MarshintineTerrainGen.active = s;
        long seed = 20261225L;
        check(s.genVersion >= MarshintineLoreScrolls.CIST_VERSION && MarshintineWorld114.GEN_VERSION >= 168, "new worlds are generation 168 or later (the cists)");
        // tags
        boolean round = true, distinct = true;
        Set<Integer> seen = new HashSet<>();
        for (int d = 0; d <= 4; d++) for (int c = 0; c < 2; c++) for (int slot = 0; slot < 5; slot++) {
            int t = MarshintineLoreScrolls.tagFor(d, c == 1, seed, 100 * d, 64, -40 * slot, slot);
            if (!MarshintineLoreScrolls.isSealed(t) || MarshintineLoreScrolls.dimOf(t) != d || MarshintineLoreScrolls.isChart(t) != (c == 1) || t >= 0) round = false;
            if (!seen.add(t)) distinct = false;
        }
        check(round, "a sealed scroll's tag keeps its dimension and kind");
        check(distinct, "every chest slot gets its own scroll");
        int lore = MarshintineLoreGen.tagFor(MarshintineLoreGen.loreNumber("hollow", seed, 1, 2, 3, 0)), mpn = MarshintineLoreGen.tagFor(MarshintineLoreGen.loreNumber("mpn", seed, 1, 2, 3, 0));
        check(!MarshintineLoreScrolls.isSealed(lore) && !MarshintineLoreScrolls.isSealed(mpn) && !MarshintineLoreScrolls.isSealed(-3) && !MarshintineLoreScrolls.isSealed(55), "lore books, journals and real books are not sealed scrolls");
        check(MarshintineLoreScrolls.scrollDim(0) == 0 && MarshintineLoreScrolls.scrollDim(MarshintineMistyVeil.VEIL) == 1 && MarshintineLoreScrolls.scrollDim(MarshintineOldKeeps.HOLLOW) == 2
                && MarshintineLoreScrolls.scrollDim(MarshintineSky.SKY) == 3 && MarshintineLoreScrolls.scrollDim(MarshintineNexusHub.NEXUS) == 4, "each dimension writes its own scrolls");
        // places in every dimension
        int[][] at = {{40, 60}, {20, -30}, {300, 200}, {150, -80}, {30, 70}};
        for (int d = 0; d <= 4; d++) {
            List<MarshintineLoreScrolls.Place> ps = MarshintineLoreScrolls.placesNear(d, seed, at[d][0], at[d][1], s);
            boolean sorted = true;
            for (int i = 1; i < ps.size(); i++) if (Math.hypot(ps.get(i).x() - at[d][0], ps.get(i).z() - at[d][1]) < Math.hypot(ps.get(i - 1).x() - at[d][0], ps.get(i - 1).z() - at[d][1])) sorted = false;
            check(ps.size() >= 2 && sorted, MarshintineLoreScrolls.DIM_NAMES[d] + ": real places to point at, nearest first (" + ps.size() + ": " + (ps.isEmpty() ? "" : ps.get(0).name()) + ")");
        }
        check(MarshintineLoreScrolls.placesNear(4, seed, 0, 0, s).stream().filter(p -> p.name().startsWith("THE GATE TO") || p.name().equals("THE QUIET GATE")).count() == 12, "the Nexus charts know all twelve gates");
        // writing
        for (int d = 0; d <= 4; d++) {
            int tc = MarshintineLoreScrolls.tagFor(d, true, seed, at[d][0], 64, at[d][1], 1), tl = MarshintineLoreScrolls.tagFor(d, false, seed, at[d][0], 64, at[d][1], 2);
            MarshintineBooks.Book c = MarshintineLoreScrolls.write(tc, seed, at[d][0], at[d][1], s), l = MarshintineLoreScrolls.write(tl, seed, at[d][0], at[d][1], s);
            MarshintineBooks.Stamp st = c.stamps.values().stream().findFirst().orElse(null);
            boolean fits = true;
            for (MarshintineBooks.Book b : List.of(c, l)) { if (b.title.length() > MarshintineBooks.MAX_TITLE || b.title.isBlank() || b.title.matches(".*\\b(of|the|to|for|a)$") || b.author.isBlank()) fits = false; for (String p : b.pages) if (p.length() > MarshintineBooks.MAX_PAGE_CHARS) fits = false; }
            check(c.kind == 1 && l.kind == 1 && c.signed && l.signed && c.paper == MarshintineLoreScrolls.PAPER[d] && c.ink == MarshintineLoreScrolls.INK[d], MarshintineLoreScrolls.DIM_NAMES[d] + ": signed scrolls on the dimension's paper and ink");
            check(fits, MarshintineLoreScrolls.DIM_NAMES[d] + ": titles and pages fit");
            boolean coloured = st != null && st.pins.size() == 1;
            int landish = 0; if (st != null) for (byte b : st.cells) if (b != 0) landish++;
            check(coloured && landish > 900 && st.label.contains("X ") && st.label.contains("Z ") && st.label.length() <= MarshintineLoreScrolls.LABEL_MAX, MarshintineLoreScrolls.DIM_NAMES[d] + ": the chart is drawn, marked with an X and labelled (" + (st == null ? "none" : st.label) + ")");
            check(l.stamps.isEmpty() && l.pages.size() >= 2, MarshintineLoreScrolls.DIM_NAMES[d] + ": the lore scroll is two or three pages of writing");
            String same = MarshintineBooks.serialize(MarshintineLoreScrolls.write(tc, seed, at[d][0], at[d][1], s));
            check(same.equals(MarshintineBooks.serialize(c)), MarshintineLoreScrolls.DIM_NAMES[d] + ": the same scroll in the same place writes the same words");
            System.out.println("   chart: " + c.title + " / " + c.pages.get(0));
            System.out.println("   lore:  " + l.title + " by " + l.author + " / " + String.join(" | ", l.pages));
        }
        boolean whole = true;
        for (String[] ts : MarshintineLoreScrolls.TITLES) for (String t : ts) if (t.length() > MarshintineBooks.MAX_TITLE) whole = false;
        for (int d = 0; d <= 4; d++) for (MarshintineLoreScrolls.Place p : MarshintineLoreScrolls.placesNear(d, seed, 0, 0, s)) { String t = MarshintineLoreScrolls.chartTitle(p.name()); if (t.length() > MarshintineBooks.MAX_TITLE || t.matches(".*\\b(of|the|to|for|a)$")) whole = false; }
        check(whole, "every title fits whole, never cut off mid-phrase");
        // chart cells use the dimension's own colours
        byte[] hol = MarshintineLoreScrolls.snapshot(2, seed, 0, 0, 8, s), sky = MarshintineLoreScrolls.snapshot(3, seed, 0, 0, 8, s), nex = MarshintineLoreScrolls.snapshot(4, seed, 0, 0, 6, s), veil = MarshintineLoreScrolls.snapshot(1, seed, -120, 72, 4, s);
        check(contains(hol, MarshintineLoreScrolls.VOID) && (contains(hol, MarshintineLoreScrolls.STONE) || contains(hol, MarshintineLoreScrolls.MOULD)), "a Hollow chart shows isles over the void");
        check(contains(sky, MarshintineLoreScrolls.CLOUD) && contains(sky, MarshintineLoreScrolls.ISLE), "a Sky chart shows isles over the cloud floor");
        check(nex[16 * 32 + 16] == MarshintineLoreScrolls.IRON && contains(nex, MarshintineLoreScrolls.BRASS) && contains(nex, MarshintineLoreScrolls.VOID), "a Nexus chart shows the iron sphere, brass and the void");
        check(veil[16 * 32 + 16] == MarshintineLoreScrolls.LOCH && contains(veil, MarshintineLoreScrolls.MOOR), "a Veil chart shows the loch on the moor");
        MarshintineCapital.Site cap = MarshintineCapital.site(seed);
        byte[] capChart = MarshintineLoreScrolls.snapshot(2, seed, cap.x(), cap.z(), 16, s);
        check(capChart[16 * 32 + 16] != MarshintineLoreScrolls.VOID, "a chart of the Drowned Capital shows its plinth, not empty void");
        check(MarshintineMapData.COLORS.length == 23, "eleven new map colours for them (and a pale trail ink)");
        // directions
        check(MarshintineLoreScrolls.compass(0, -10).equals("north") && MarshintineLoreScrolls.compass(10, 0).equals("east") && MarshintineLoreScrolls.compass(-7, 7).equals("south-west"), "north is -Z, east is +X");
        // the Veil's cists
        int cists = 0; boolean ok = true;
        for (int gx = -4; gx <= 4; gx++) for (int gz = -4; gz <= 4; gz++) { int[] c = MarshintineLoreScrolls.cist(seed, gx, gz); if (c != null) { cists++; if (MarshintineMistyVeil.loch(seed, c[0], c[1]) || Math.hypot(c[0] - MarshintineMistyVeil.CAIRN[0], c[1] - MarshintineMistyVeil.CAIRN[1]) < MarshintineMistyVeil.CAIRN_R + 20) ok = false; } }
        check(cists > 20 && cists < 70 && ok, "cists dot the moor, never in a loch or by the Great Cairn (" + cists + " in 81 cells)");
        int[] c0 = null; int cgx = 0, cgz = 0;
        for (int gx = -3; gx <= 3 && c0 == null; gx++) for (int gz = -3; gz <= 3 && c0 == null; gz++) { c0 = MarshintineLoreScrolls.cist(seed, gx, gz); cgx = gx; cgz = gz; }
        InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(Math.floorDiv(c0[0], 16), Math.floorDiv(c0[1], 16));
        MarshintineLootEngine.resetPending();
        MarshintineLoreScrolls.buildCists(ch, seed, s);
        check((ch.get(Math.floorMod(c0[0], 16), c0[2], Math.floorMod(c0[1], 16)) & 0xFF) == 14 && MarshintineLoreScrolls.CIST_LOOT.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(MarshintineStorage.chestKey(c0[0], c0[2], c0[1]))), "a cist hides a chest with the cist's loot");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 167;
        InfiniteChunkWorld.Chunk ch2 = new InfiniteChunkWorld.Chunk(Math.floorDiv(c0[0], 16), Math.floorDiv(c0[1], 16));
        MarshintineLoreScrolls.buildCists(ch2, seed, old);
        check((ch2.get(Math.floorMod(c0[0], 16), c0[2], Math.floorMod(c0[1], 16)) & 0xFF) == 0, "older worlds' Veils are left as they were");
        check(MarshintineLootEngine.has(MarshintineLoreScrolls.CIST_LOOT), "the cist loot table loads");
        // tooltips and the tag fix
        int sealed = MarshintineLoreScrolls.tagFor(2, true, seed, 1, 1, 1, 0);
        List<MarshintineTooltip.Line> tip = MarshintineWriting.tooltip(MarshintineWriting.WRITTEN_SCROLL, sealed, "WRITTEN SCROLL");
        check(tip.get(0).text().equals("SEALED EXPLORER'S CHART") && tip.get(1).text().equals("FROM THE HOLLOW"), "a sealed scroll's tooltip says what it is and where it is from");
        check(MarshintineWriting.tooltip(646, MarshintineLoreScrolls.tagFor(4, false, seed, 1, 1, 1, 0), "X").get(0).text().equals("SEALED LORE SCROLL"), "and a lore scroll says so");
        check(BetaMenuSystem.tagged(645) && BetaMenuSystem.tagged(646) && BetaMenuSystem.keepsTag(646), "bug fix: scrolls keep their writing when moved or picked up");
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("scrolls").resolve("realms.txt"));
        m.addItemLeft(646, 1, 4242);
        int found = -1; for (int i = 0; i < 36; i++) if (m.invIds[i] == 646) found = m.invTags[i];
        check(found == 4242, "a written scroll picked up still holds its writing");
        // wiring
        String src = "src/main/java/xyz/etworks/marshintine/";
        String app = Files.readString(Path.of(src + "MarshintineGameApp.java")), books = Files.readString(Path.of(src + "MarshintineBooks.java")), icw = Files.readString(Path.of(src + "InfiniteChunkWorld.java"));
        check(app.contains("MarshintineLoreScrolls.tagFor(MarshintineLoreScrolls.scrollDim(veil.dimension)"), "chests in every dimension can hold one");
        check(books.indexOf("MarshintineLoreScrolls.isSealed(tag)") < books.indexOf("MarshintineLoreGen.isGenerated(tag)) {   // v0.1.39"), "the seal is broken before the lore-book path sees the tag");
        check(icw.contains("MarshintineLoreScrolls.buildCists("), "the Veil builds its cists");
        System.out.println((fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED"));
        if (fails > 0) System.exit(1);
    }
    static boolean contains(byte[] a, byte v) { for (byte b : a) if (b == v) return true; return false; }
}
