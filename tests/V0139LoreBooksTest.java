package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.39: books of lore and riddles: handwritten families, and books generated for each chest. */
public class V0139LoreBooksTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        handwritten(); generated(); resolving();
        System.out.println(fails == 0 ? "ALL V0139 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static boolean cleanText(String s) {
        for (char c : s.toCharArray()) if (!(Character.isLetterOrDigit(c) || " .,;:'!?-()\n".indexOf(c) >= 0)) return false;
        return true;
    }

    static void handwritten() {
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.JOURNALS.length, "every handwritten book has a family (" + MarshintineBooks.JOURNALS.length + " books)");
        check(MarshintineBooks.JOURNALS[0][0].equals("Notes from the Glen") && MarshintineBooks.JOURNALS[5][0].equals("The Last Forgemaster") && MarshintineBooks.JOURNALS[7][0].equals("Runes of the Grand Forge"),
                "the old journals keep their numbers, so books already in chests and pockets still open as themselves");
        boolean fits = true, chars = true; int lore = 0;
        for (int i = 8; i < 26; i++) {   // the v0.1.39 books (v0.1.50 added three more after them)
            String[] j = MarshintineBooks.JOURNALS[i]; lore++;
            fits &= j[0].length() <= MarshintineBooks.MAX_TITLE;
            for (int p = 3; p < j.length; p++) { fits &= j[p].length() <= MarshintineBooks.MAX_PAGE_CHARS; chars &= cleanText(j[p].replace("{CATHEDRAL}", "X 1, Z 2")); }
        }
        check(lore == 18, "18 new handwritten books");
        check(fits && chars, "every title and page fits the book and uses letters the book font has");
        Map<String, String> fam = new LinkedHashMap<>();
        fam.put("marshintine:hollow_cathedral_chest", "cathedral"); fam.put("marshintine:hollow_cathedral_treasury", "cathedral"); fam.put("marshintine:hollow_ruin_chest", "hollow");
        fam.put("marshintine:hollow_airship_chest", "hollow"); fam.put("marshintine:old_keep_library", "keep"); fam.put("marshintine:abandoned_village_chest", "village");
        fam.put("marshintine:village_cellar_chest", "village"); fam.put("marshintine:complex_floor_3", "deep"); fam.put("marshintine:mineshaft_chest", "deep");
        fam.put("marshintine:sky_island_chest", "sky"); fam.put("marshintine:dwarven_treasury_chest", "dwarven"); fam.put("marshintine:ruined_shrine_chest", "classic");
        boolean ok = true; for (var e : fam.entrySet()) ok &= MarshintineBooks.familyOf(e.getKey()).equals(e.getValue());
        check(ok, "each kind of chest has its own family of books");
        Random r = new Random(3); boolean own = true;
        for (var e : fam.entrySet()) for (int i = 0; i < 40; i++) { int k = MarshintineBooks.pickJournal(e.getKey(), r); own &= MarshintineBooks.FAMILY[k - 1].equals(e.getValue()); }
        check(own, "and handwritten books only turn up where they belong (the cathedral's in the cathedral)");
    }

    static void generated() {
        Set<String> texts = new HashSet<>(), titles = new HashSet<>();
        boolean fits = true, chars = true, pages = true, stable = true, signed = true;
        int n = 0;
        for (int f = 0; f < MarshintineLoreGen.FAMILIES.length; f++) for (int i = 0; i < 1500; i++) {
            int lore = MarshintineLoreGen.loreNumber(MarshintineLoreGen.FAMILIES[f], 77L + i % 5, i * 31, 64 + i % 40, -i * 17, i % 27);
            MarshintineBooks.Book b = MarshintineLoreGen.generate(lore);
            n++;
            StringBuilder all = new StringBuilder(b.title + "|" + b.author);
            for (String p : b.pages) { all.append('|').append(p); fits &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS && !p.isBlank(); chars &= cleanText(p); }
            fits &= b.title.length() <= MarshintineBooks.MAX_TITLE && !b.title.isBlank();
            chars &= cleanText(b.title) && cleanText(b.author);
            pages &= b.pages.size() >= 2 && b.pages.size() <= 5;
            signed &= b.signed;
            texts.add(all.toString()); titles.add(b.title);
            if (i < 50) stable &= String.join("|", MarshintineLoreGen.generate(lore).pages).equals(String.join("|", b.pages));
        }
        check(texts.size() >= n * 0.99, texts.size() + " different books out of " + n + " chests: practically every one unique");
        check(titles.size() > 150, titles.size() + " different titles");
        check(fits && chars && pages && signed, "all fit their pages, use only the book font's letters, run 2 to 5 pages and are signed");
        boolean prose = true; String bad = "";
        for (int i = 0; i < 6000; i++) {
            MarshintineBooks.Book b = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber(MarshintineLoreGen.FAMILIES[i % 8], 3, i, 64, -i, i % 27));
            String all = b.title + " | " + String.join(" | ", b.pages);
            for (String w : new String[]{" of of", "the the", "behind of", "beneath of", " no a ", " no an ", "copper stone", "ash stone", " the$"})
                if (w.endsWith("$") ? b.title.endsWith(w.substring(0, w.length() - 1)) || b.title.endsWith(" of") : all.contains(w)) { prose = false; bad = w + " in: " + all; }
        }
        check(prose, "no broken phrases (doubled words, cut-off titles) " + bad);
        check(stable, "the same chest always writes the same book");
        // a family's books speak of their own places
        boolean apt = true;
        for (int i = 0; i < 300; i++) {
            String c = String.join(" ", MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("cathedral", 5, i, 70, i, 0)).pages);
            apt &= !c.contains("spider gallery") && !c.contains("high pass");
        }
        check(apt, "the cathedral's books never talk about the mines or the high pass");
        int hints = 0; for (int i = 0; i < 300; i++) { String c = String.join(" ", MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("hollow", 9, i, 70, i, 1)).pages); if (c.contains("crawlers") && c.contains("dig") || c.contains("Voidglass over a torch") || c.contains("oidglass over a torch") || c.contains("loamite grows") || c.contains("Wayfinder")) hints++; }
        check(hints > 40, "about a third carry a true hint (" + hints + " of 300 Hollow books)");
        // tags
        int lore = MarshintineLoreGen.loreNumber("keep", 1, 2, 3, 4, 5);
        int tag = MarshintineLoreGen.tagFor(lore);
        check(tag < 0 && MarshintineLoreGen.isGenerated(tag) && MarshintineLoreGen.loreNumberOf(tag) == lore, "a generated book's tag is one negative number that gives its lore back");
        boolean old = true; for (int k = 1; k <= MarshintineBooks.JOURNALS.length; k++) old &= !MarshintineLoreGen.isGenerated(-k);
        check(old && lore < (1 << 29), "handwritten journal tags are never mistaken for generated ones");
    }

    static void resolving() throws Exception {
        Path dir = Files.createTempDirectory("books139");
        MarshintineBooks.open(dir);
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            int lore = MarshintineLoreGen.loreNumber("cathedral", 9, 10, 70, 10, 2);
            MarshintineBooks.Book b = MarshintineBooks.resolve(MarshintineLoreGen.tagFor(lore), 9, 0, 0, null);
            check(b.id > 0 && b.pages.equals(MarshintineLoreGen.generate(lore).pages) && Files.exists(MarshintineRealmLayout.dataDir(dir).resolve("books").resolve("book_" + b.id + ".dat")), "opening one makes it a real book of the world, saved");
            MarshintineBooks.Book again = MarshintineBooks.load(b.id);
            check(again != null && again.pages.equals(b.pages) && again.title.equals(b.title), "and it reads back the same");
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            MarshintineHollowCathedral.Site s = MarshintineHollowCathedral.site(9);
            String filled = MarshintineBooks.fillIn("at {CATHEDRAL}, a bell", 9);
            check(filled.equals("at X " + MarshintineHollowCathedral.wx(s, 26, 0) + ", Z " + MarshintineHollowCathedral.wz(s, 26, 0) + ", a bell"), "the Gatekeeper's Primer gives this world's cathedral: " + filled);
            MarshintineWorldgenSettings legacy = MarshintineWorldgenSettings.defaults(); legacy.genVersion = 121; MarshintineTerrainGen.active = legacy;
            check(MarshintineBooks.fillIn("at {CATHEDRAL}", 9).equals("at the far edge of the isles"), "(in an older realm, with no cathedral, it stays vague)");
        } finally { MarshintineTerrainGen.active = old; MarshintineBooks.open(null); }
        String app = Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")));
        check(app.contains("MarshintineLoreGen.tagFor(MarshintineLoreGen.loreNumber(MarshintineBooks.familyOf(table), activeRealmSeed, wx, wy, wz, slot))") || app.contains("MarshintineLoreGen.tagFor(MarshintineLoreGen.loreNumber(MarshintineNexus.bookFamily(table, wx, wz, slot), activeRealmSeed, wx, wy, wz, slot))"), "chests write two books in three for themselves");   /* v0.1.135: the family now goes through MarshintineNexus.bookFamily (one village book in four is the MPN's) */
        String loot = Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/data/RBI_loot_tables/chests.rbis")));
        check(loot.contains("chance: 0.80, count: [1, 1] },   // v0.1.39: the cathedral's books") && loot.contains("chance: 1.0, count: [1, 1] },   // v0.1.39: always a book in the treasury"), "the cathedral holds more books, and the treasury always one");
    }
}
