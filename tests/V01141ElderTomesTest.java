package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.141 The Nexus VII: The Elder Tomes: six elder enchantments, the Archive of the Network, and its chests. */
public class V01141ElderTomesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static boolean is(int[] v, int id, int meta) { return v != null && v[0] == id && v[1] == meta; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        // the enchantments
        for (int e : MarshintineElder.ALL) {
            MarshintineEnchants.Ench d = MarshintineEnchants.get(e);
            check(d != null && d.id() == e && d.weight() == 0 && d.name().length() > 0 && d.what().length() > 0, "elder enchantment " + (d == null ? e : d.name()) + " exists and never comes from the altar");
        }
        boolean altar = false; Random rng = new Random(3);
        for (int i = 0; i < 3000; i++) for (int t = 0; t < 3; t++) for (int k : MarshintineEnchants.of(MarshintineEnchants.withSet(0, MarshintineEnchants.rollBook(t, rng))).keySet()) if (MarshintineElder.elder(k)) altar = true;
        check(!altar, "no altar book ever rolls an elder enchantment (9000 books)");
        int boots = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.GATEWALKER, 1));
        check(MarshintineEnchants.level(boots, MarshintineEnchants.SWIFTNESS) == 2 && MarshintineEnchants.level(boots, MarshintineEnchants.FEATHER_FALLING) == 2 && MarshintineEnchants.level(boots, MarshintineEnchants.CLOUDSTEP) == 1, "Gatewalker counts as Swiftness II, Feather Falling II and Cloudstep I");
        int both = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.GATEWALKER, 1, MarshintineEnchants.SWIFTNESS, 3));
        check(MarshintineEnchants.level(both, MarshintineEnchants.SWIFTNESS) == 5 && MarshintineEnchants.raw(both, MarshintineEnchants.SWIFTNESS) == 3, "on top of what the item already has: Swiftness III + Gatewalker = V, past the altar's III");
        int sword = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.HEARTFLAME, 2));
        check(MarshintineEnchants.level(sword, MarshintineEnchants.FIRE_ASPECT) == 2 && MarshintineEnchants.level(sword, MarshintineEnchants.HEARTDRINKER) == 2, "Heartflame II: Fire Aspect II and Heartdrinker II");
        int pick = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.KEYWRIGHT, 1, MarshintineEnchants.SILK_TOUCH, 1));
        check(MarshintineEnchants.level(pick, MarshintineEnchants.EFFICIENCY) == 2 && MarshintineEnchants.level(pick, MarshintineEnchants.FORTUNE) == 0, "Keywright digs faster, but adds no Fortune to a silk-touch tool");
        int plate = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.AEGIS, 2));
        check(MarshintineEnchants.level(plate, MarshintineEnchants.PROTECTION) == 2 && MarshintineEnchants.level(plate, MarshintineEnchants.EONWARD) == 2, "Tineri's Aegis II: Protection II and Eonward II");
        int seal = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.VOIDSEALED, 1));
        check(MarshintineEnchants.level(seal, MarshintineEnchants.UNBREAKING) == 3 && MarshintineEnchants.level(seal, MarshintineEnchants.AETHERMEND) == 1, "Voidsealed: Unbreaking III and Aethermend");
        int bow = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.DOCKMASTER, 2));
        check(MarshintineEnchants.level(bow, MarshintineEnchants.POWER) == 4 && MarshintineEnchants.level(bow, MarshintineEnchants.STARSHOT) == 2, "Dockmaster's Eye II: Power IV and Starshot II");
        check(MarshintineEnchants.level(0, MarshintineEnchants.SWIFTNESS) == 0 && MarshintineEnchants.level(boots, MarshintineElder.GATEWALKER) == 1, "plain items are untouched, and an elder enchantment reads as itself");
        check(MarshintineElder.countsAs(MarshintineElder.GATEWALKER, 1).equals("COUNTS AS SWIFTNESS +2, FEATHER FALLING +2, CLOUDSTEP +1"), "its tooltip says what it counts as");
        // tooltips
        int tomeTag = MarshintineEnchants.withSet(0, Map.of(MarshintineElder.HEARTFLAME, 1));
        List<MarshintineTooltip.Line> tip = MarshintineTooltip.forItem("ENCHANTED BOOK", tomeTag, "", false, null);
        check(tip.get(0).text().equals("NEXUS ELDER TOME") && tip.stream().anyMatch(l -> l.text().equals("ELDER ENCHANTMENT OF THE NEXUS")), "a book with an elder enchantment is a Nexus Elder Tome");
        check(tip.stream().anyMatch(l -> l.text().startsWith("COUNTS AS FIRE ASPECT")), "and shows what it counts as");
        check(!MarshintineSkyRelics.isRelicTag(tomeTag) && MarshintineElder.isElderTag(tomeTag) && !MarshintineElder.isElderTag(boots + 0 * 0 - boots), "elder is not a Sky relic");
        // tomes and chests
        Set<Integer> seen = new HashSet<>(); boolean single = true;
        for (int i = 0; i < 600; i++) { Map<Integer, Integer> t = MarshintineElder.tome(rng); if (t.size() != 1) single = false; for (Map.Entry<Integer, Integer> e : t.entrySet()) { seen.add(e.getKey()); if (e.getValue() < 1 || e.getValue() > MarshintineEnchants.get(e.getKey()).maxLevel()) single = false; } }
        check(single && seen.size() == 6, "a tome holds one elder enchantment at a fair level, and all six turn up");
        int[] ids = new int[27], cnts = new int[27], tags = new int[27]; ids[0] = 5; cnts[0] = 3;
        int put = MarshintineElder.dress(ids, cnts, tags, new Random(9));
        int books = 0; for (int i = 0; i < 27; i++) if (ids[i] == MarshintineEnchants.BOOK && MarshintineElder.isElderTag(tags[i])) books++;
        check(put >= 1 && put <= 2 && books == put && ids[0] == 5, "an Archive chest always holds an Elder Tome (sometimes two), and keeps what it rolled");
        // the Archive
        int B = MarshintineNexusHub.BASE, F = B + MarshintineNexusHub.ARCHIVE_FLOOR;
        int shelves = 0, chests = 0, tiles = 0;
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) {
            if (is(MarshintineNexusHub.block(x, F, z), 25, MarshintineUndercity.S_TILE)) tiles++;
            int[] c = MarshintineNexusHub.block(x, F + 1, z); if (c != null && c[0] == 14) chests++;
            for (int y = F + 1; y <= F + 8; y++) { int[] v = MarshintineNexusHub.block(x, y, z); if (v != null && v[0] == 40) shelves++; }
        }
        check(tiles > 2000 && shelves > 1500, "a round library under the Concourse (" + tiles + " tiles, " + shelves + " shelves)");
        check(chests == 4, "four Archive chests (" + chests + ")");
        int ladders = 0; for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) if (MarshintineNexusHub.hatch(x, z)) { boolean all = true; for (int y = F + 1; y <= B; y++) if (!is(MarshintineNexusHub.block(x, y, z), 70, 0)) all = false; if (all) ladders++; }
        check(ladders == 4, "four hatches in the plaza with ladders all the way down (" + ladders + ")");
        check(MarshintineNexusHub.title(20, F + 2, 5)[2].contains("Archive"), "its title: the Archive of the Network");
        check(MarshintineBooks.familyOf(MarshintineElder.LOOT_ARCHIVE).equals("nexus"), "its papers are the Nexus's own books");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineElder.LOOT_ARCHIVE.equals(table)) MarshintineElder.dress("), "Archive chests are dressed with Elder Tomes when opened");
        String rbis = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(rbis.contains("game.loot_table(\"marshintine:nexus_archive_chest\""), "the Archive has its own loot table");
        System.out.println(fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
