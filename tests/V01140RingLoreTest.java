package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.140 The Nexus VI: Ring Lore: twelve books of the Nexus and the names of the Ring's gates. */
public class V01140RingLoreTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        String[] titles = {"Timetable of the Ring", "Ring Porter's Rules", "A Tineri Trader's Ledger", "Concourse Guidebook", "The Globe of Tineri", "Gatewright's Notes", "Closing of the Gates", "The Quiet Gate", "Dockmaster's Log", "A Letter Home", "The Crown's Last Decree", "Lamplighter of the Dome"};
        int found = 0;
        for (String t : titles) for (int i = 0; i < MarshintineBooks.JOURNALS.length; i++) if (MarshintineBooks.JOURNALS[i][0].equals(t)) { found++; check(MarshintineBooks.FAMILY[i].equals("nexus"), t + " is a book of the Nexus"); }
        check(found == 12, "twelve new books of the Nexus (" + found + ")");
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.JOURNALS.length, "every book has its family");
        boolean fit = true; for (String[] j : MarshintineBooks.JOURNALS) { if (j[0].length() > 24) fit = false; for (int p = 3; p < j.length; p++) if (j[p].length() > 280) fit = false; }
        check(fit, "every title and page fits the book");
        check(MarshintineBooks.RARE.contains("The Quiet Gate") && MarshintineBooks.RARE.contains("The Crown's Last Decree"), "two of them are rare");
        check(MarshintineBooks.familyOf(MarshintineNexusHub.LOOT_STALL).equals("nexus"), "the Ring's stall chests hold them");
        int nex = 0; Random rng = new Random(5); Set<String> seen = new HashSet<>();
        for (int i = 0; i < 4000; i++) { int k = MarshintineBooks.pickJournal(MarshintineNexusHub.LOOT_STALL, rng); seen.add(MarshintineBooks.JOURNALS[k - 1][0]); }
        for (String t : titles) if (seen.contains(t)) nex++;
        check(nex == 12, "all twelve turn up in the Ring's chests (" + nex + ")");
        check(MarshintineNexusHub.GATE_NAMES.length == 12 && MarshintineNexusHub.GATE_NAMES[MarshintineNexusHub.LIVE_GATE].contains("Undercity"), "twelve named gates, the live one the Undercity line");
        check(MarshintineNexusHub.gateAt(80, 0) == 0 && MarshintineNexusHub.gateAt(0, 80) == 3 && MarshintineNexusHub.gateAt(-80, 0) == 6 && MarshintineNexusHub.gateAt(0, -80) == 9, "gates numbered sunwise from the east");
        check(MarshintineNexusHub.gateMessage(80, 0).contains("Crown City") && MarshintineNexusHub.gateMessage(69, -40).contains("quiet gate"), "a dead gate tells you where it once led");
        String t = String.join(" ", MarshintineBooks.JOURNALS[MarshintineBooks.JOURNALS.length - 6]);
        check(Arrays.stream(MarshintineBooks.JOURNALS).anyMatch(j -> String.join(" ", j).contains("Escoterra") && j[0].equals("The Quiet Gate")), "the quiet gate leads to Escoterra, and Ava Luvien keeps its key");
        String src = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineUndercityPower.java"));
        check(src.contains("MarshintineNexusHub.gateMessage(bx, bz)"), "using a dead gate on the Nexus shows its name");
        // clean tooltips
        int tag = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.UNBREAKING, 3, MarshintineEnchants.MENDING, 1));
        java.util.List<MarshintineTooltip.Line> tip = MarshintineTooltip.forItem("HIGHLAND LONGBOW", tag, "384/384", false, null);
        check(tip.get(0).text().equals("HIGHLAND LONGBOW") && tip.get(0).r() == 1f && tip.get(0).b() < 0.5f, "an enchanted item's name is gold");
        check(tip.stream().anyMatch(l -> l.text().equals("DURABILITY: 384 / 384")) && tip.stream().anyMatch(l -> l.text().equals("ENCHANTMENTS:")), "durability, then an Enchantments heading");
        check(tip.stream().anyMatch(l -> l.text().equals("UNBREAKING III") && l.indent() > 0) && tip.stream().anyMatch(l -> l.text().equals("SOME USES COST NOTHING")), "each enchantment in its own line, with what it does beneath it");
        boolean narrow = true; for (MarshintineTooltip.Line l : tip) if (l.text().length() > 50) narrow = false;
        java.util.List<MarshintineTooltip.Line> lng = MarshintineTooltip.plain("QUICK-STACK INTO NEARBY CHESTS, BARRELS AND CRATES AND ANYTHING ELSE THAT HOLDS ITEMS NEARBY", 1.4f);
        check(narrow && lng.size() >= 2 && MarshintineTooltip.width(lng) < 420, "tips wrap into short lines instead of spanning the screen (" + MarshintineTooltip.width(lng) + " px)");
        check(MarshintineTooltip.forItem("BROKEN PICK", 0, "0/100", true, null).get(1).text().contains("BROKEN"), "a broken tool says so");
        check(MarshintineTooltip.wrap("A B", 10).size() == 1 && MarshintineTooltip.wrap("", 10).size() == 1, "short and empty text stay one line");
        String menu = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java"));
        check(!menu.contains("int tw = hoverTip.length()") && menu.contains("drawRichTip("), "every menu draws the clean tooltip panel");
        System.out.println(fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
