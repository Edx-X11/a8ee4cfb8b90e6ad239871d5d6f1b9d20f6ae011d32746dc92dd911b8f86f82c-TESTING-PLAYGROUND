package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.50: the Drowned Capital's chests, throne, treasury and its own books. Nobody lives there. */
public class V0150CapitalLootTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 129 && MarshintineCapital.loot(), "new realms get the capital's chests (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            long seed = 20261236L; var s = MarshintineCapital.site(seed);
            List<int[]> chests = MarshintineCapital.chests(seed);
            int houses = 0, towers = 0, treasury = 0;
            for (int[] c : chests) { if (c[3] == 0) houses++; else if (c[3] == 1) towers++; else treasury++; }
            check(houses >= 15 && towers >= 1 && treasury == 2, "chests in the houses (" + houses + "), the towers (" + towers + ") and the treasury (" + treasury + ")");
            // generate the chunks that hold them and look
            Map<Long, InfiniteChunkWorld.Chunk> ch = new HashMap<>();
            MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
            int standing = 0, registered = 0, treasuryStanding = 0; Set<String> tables = new TreeSet<>();
            for (int[] c : chests) {
                int x = MarshintineCapital.wx(s, c[0], c[1]), z = MarshintineCapital.wz(s, c[0], c[1]), y = s.y() + c[2];
                int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
                var chunk = ch.computeIfAbsent(InfiniteChunkWorld.key(cx, cz), k -> { var n = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(n, seed); return n; });
                boolean st = (chunk.get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF) == MarshintineOldKeeps.CHEST;
                if (st) { standing++; if (c[3] == 2) treasuryStanding++; }
                String t = MarshintineLootEngine.PENDING_CHEST_LOOT.get(x + "," + y + "," + z);
                if (t != null) { registered++; tables.add(t); }
                if (st) { boolean onFloor = chunk.get(Math.floorMod(x, 16), y - 1, Math.floorMod(z, 16)) != 0; if (!onFloor) { System.out.println("  floating chest at " + x + "," + y + "," + z); } }
            }
            check(standing >= chests.size() * 2 / 3, "most of them stand where planned (" + standing + " of " + chests.size() + "; ruins take the rest)");
            check(registered == standing, "every standing chest has its loot (" + registered + "), and no missing one does");
            check(treasuryStanding >= 1, "the treasury behind the throne has its chests (" + treasuryStanding + " of 2)");
            check(tables.contains("marshintine:hollow_capital_house") && tables.contains("marshintine:hollow_capital_treasury"), "with the city's own loot tables " + tables);
            for (String t : List.of("marshintine:hollow_capital_house", "marshintine:hollow_capital_tower", "marshintine:hollow_capital_treasury")) {
                int books = 0, n = 0; for (int i = 0; i < 200; i++) for (int[] st : MarshintineLootEngine.roll(t, new Random(i), null)) { n++; if (BetaMenuSystem.tagged(st[0])) books++; }
                check(MarshintineLootEngine.has(t) && n > 0, t.substring(12) + " rolls real items (" + n + " stacks in 200 rolls, " + books + " books)");
            }
            // the throne
            int[] seat = MarshintineCapital.blockAt(seed, s, 0, -10, s.y() + 4), back = MarshintineCapital.blockAt(seed, s, 0, -11, s.y() + 7);
            check((seat != null && seat[0] != 0) || (back != null && back[0] != 0), "a throne stands at the north end of the palace hall");
            // the books
            check("capital".equals(MarshintineBooks.familyOf("marshintine:hollow_capital_house")), "capital chests hold the capital's books");
            int lore = MarshintineLoreGen.loreNumber("capital", seed, 1, 2, 3, 4);
            check(lore >= (1 << 29) && "capital".equals(MarshintineLoreGen.familyOfLore(lore)) && MarshintineLoreGen.isGenerated(MarshintineLoreGen.tagFor(lore)) && MarshintineLoreGen.loreNumberOf(MarshintineLoreGen.tagFor(lore)) == lore, "their lore numbers sit in a new range and survive as stack tags");
            boolean oldSame = true;
            for (String f : MarshintineLoreGen.FAMILIES) { int l = MarshintineLoreGen.loreNumber(f, seed, 5, 6, 7, 1); oldSame &= l < (1 << 29) && MarshintineLoreGen.FAMILIES[l & 7].equals(f); }
            check(oldSame, "every older kind of book keeps its old numbers, so books already found never change");
            String text = ""; Set<String> titles = new HashSet<>();
            for (int i = 0; i < 40; i++) { var b = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("capital", seed, i, 70, -i, 0)); titles.add(b.title); text += String.join(" ", b.pages) + " "; check(b.title.length() <= MarshintineBooks.MAX_TITLE, "title fits: " + b.title); if (i > 2) break; }
            for (int i = 3; i < 40; i++) { var b = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("capital", seed, i, 70, -i, 0)); titles.add(b.title); text += String.join(" ", b.pages) + " "; }
            check(titles.size() > 20 && (text.contains("Regent") || text.contains("throne") || text.contains("Ardcraig") || text.contains("lamp")), "generated capital books talk about the city (" + titles.size() + " different titles in 40)");
            boolean hand = true; int capHand = 0;
            for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { if (!MarshintineBooks.FAMILY[k - 1].equals("capital")) continue; var b = MarshintineBooks.prewritten(k); hand &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String p : b.pages) hand &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
            for (int i = 0; i < 300; i++) { int k = MarshintineBooks.pickJournal("marshintine:hollow_capital_treasury", new Random(i)); if (MarshintineBooks.prewritten(k).title.contains("Ardcraig") || MarshintineBooks.prewritten(k).title.contains("Lamplighter") || MarshintineBooks.prewritten(k).title.contains("Decree")) capHand++; }
            check(hand && capHand == 300, "three handwritten books of the city, all within the page limits");
            // nobody lives there
            boolean quiet = true; Random r = new Random(9);
            for (int i = 0; i < 4000; i++) { double ang = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * (MarshintineCapital.R - 14); int x = (int) (s.x() + Math.cos(ang) * d), z = (int) (s.z() + Math.sin(ang) * d); quiet &= MarshintineHollowBiomes.column(seed, x, z) == null; }
            check(quiet, "nothing spawns inside the walls: the Hollow's creatures only rise from isle ground, and the city has none");
            check(MarshintineCapital.inCity(seed, s.x() + 50, s.z()) && !MarshintineCapital.inCity(seed, s.x() + 200, s.z()), "the city's title shows once you pass the wall");
            // older realms keep their capital exactly as it was
            MarshintineWorldgenSettings v128 = MarshintineWorldgenSettings.defaults(); v128.genVersion = 128; MarshintineTerrainGen.active = v128;
            check(MarshintineCapital.chests(seed).isEmpty() && MarshintineCapital.active(), "capitals of v0.1.48 realms get no chests mid-city (no seams)");
            int[] seat128 = MarshintineCapital.blockAt(seed, s, 0, -10, s.y() + 4);
            check(seat128 == null || seat128[0] == 0, "and no throne");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0150 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
