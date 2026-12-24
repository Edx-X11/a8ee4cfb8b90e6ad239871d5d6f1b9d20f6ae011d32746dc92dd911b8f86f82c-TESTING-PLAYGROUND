package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.115 The Five by name: the knights of Yemora as the lore names them, the lost names, and why the villages stand empty. */
public class V01115TheFiveTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static String family(String fam) { StringBuilder b = new StringBuilder(); for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals(fam)) { var bk = MarshintineBooks.prewritten(k); b.append(bk.title).append(' ').append(bk.author).append(' ').append(String.join(" ", bk.pages)).append(' '); } return b.toString(); }

    public static void main(String[] a) {
        StringBuilder every = new StringBuilder(); boolean fit = true;
        for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { var b = MarshintineBooks.prewritten(k); every.append(b.title).append(b.author).append(String.join(" ", b.pages)); fit &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String p : b.pages) fit &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
        String all = every.toString();
        check(!all.contains("Aonghas") && !all.contains("Ealasaid") && !all.contains("Seumas") && !all.contains("Tomas") && !all.contains("Bride"), "the old placeholder names are gone from every book");
        String y = family("yemora");
        String[][] five = {{"Ava Luvien", "Death and Woe", "Key Keeper"}, {"Skarini Asfell", "Light and Life", "Meadowland"}, {"Zariel FurrTail", "Void and Magic", "Guardian of Realms"},
                {"Scortin Van Douric", "Knight of the Sea", "Lopan"}, {"Smerkin Vasteel Croti", "Eloyion", "Candle of Eons"}};
        for (String[] k : five) check(y.contains(k[0]) && y.contains(k[1]) && y.contains(k[2]), k[0] + ": " + k[1] + ", " + k[2]);
        check(y.contains("lost to the sands of time") && y.contains("two hundred and twelve"), "the many other knights are remembered only as lost names");
        check(y.contains("the fleets burned") && y.contains("Every inch of the world was touched"), "the war reached the seas and Lopan");
        String v = family("village");
        check(v.contains("barley failed") && v.contains("Grey Cough") && v.contains("Nexus") && v.contains("free cities"), "the villages stand empty from war, famine, the grey cough and the crossing through the Nexus");
        int vil = 0, yem = 0; for (String f : MarshintineBooks.FAMILY) { if (f.equals("village")) vil++; if (f.equals("yemora")) yem++; }
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount() && vil == 8 && yem == 22, vil + " village books and " + yem + " Archive books, one family each");
        check(fit, "every title and page fits a book");
        int rares = 0; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { String t = MarshintineBooks.prewritten(k).title; if ((t.equals("The Candle of Eons") || t.equals("What the Nexus Is") || t.equals("Zariel to the Archive")) && MarshintineBooks.rare(k)) rares++; }
        check(rares == 3, "the Candle of Eons, What the Nexus Is and Zariel to the Archive are rare finds");
        Random r = new Random(9); Set<String> seen = new HashSet<>(); boolean onlyVillage = true;
        for (int i = 0; i < 3000; i++) { int k = MarshintineBooks.pickJournal("marshintine:abandoned_village_chest", r); onlyVillage &= MarshintineBooks.FAMILY[k - 1].equals("village"); seen.add(MarshintineBooks.prewritten(k).title); }
        check(onlyVillage && seen.contains("Left Behind") && seen.contains("What the Nexus Is"), "abandoned village chests hold the village books, the rare one too (" + seen.size() + " seen)");
        System.out.println(fails == 0 ? "ALL " + n + " FIVE CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
