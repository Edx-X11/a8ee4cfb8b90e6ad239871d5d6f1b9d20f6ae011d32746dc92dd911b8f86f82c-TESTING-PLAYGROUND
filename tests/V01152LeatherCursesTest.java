package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.152 Leather and Curses: dyed leather armour, the five curses, and the softer candle wax. */
public class V01152LeatherCursesTest {
    static int pass, fail;
    static void check(boolean ok, String what) { if (ok) pass++; else { fail++; System.out.println("FAIL: " + what); } }

    public static void main(String[] a) throws Exception {
        MarshintineEnchants.resetRealm();
        // ---- the leather pieces never wear, so their low tag bits are free for a colour
        boolean noWear = true; for (int id = 258; id <= 261; id++) if (MarshintineToolWear.wears(id) || MarshintineToolWear.max(id) != 0) noWear = false;
        check(noWear, "leather armour never wears (its wear bits hold the colour)");
        check(MarshintineCombatGear.slotOf(258) == 0 && MarshintineCombatGear.slotOf(261) == 3, "the four leather pieces are 258..261");
        int worst = 0; boolean never0 = true;
        Random r = new Random(5);
        for (int i = 0; i < 4000; i++) {
            int rgb = r.nextInt(0x1000000), code = MarshintineCurses.encode(rgb), back = MarshintineCurses.decode(code);
            if (code == 0 || code > MarshintineToolWear.WEAR_MASK) never0 = false;
            for (int s = 0; s < 24; s += 8) worst = Math.max(worst, Math.abs(((rgb >> s) & 255) - ((back >> s) & 255)));
        }
        check(never0, "every colour gets a code that fits the 14 bits and is never 0 (undyed)");
        check(worst <= 17, "colours come back within a shade (worst channel off by " + worst + " of 255)");
        check(MarshintineCurses.encode(0) == 1 && !MarshintineCurses.dyed(0) && MarshintineCurses.colourOf(0) == MarshintineCurses.PLAIN, "black still counts as dyed; tag 0 is plain leather");
        Map<Integer, Integer> prot = new LinkedHashMap<>(); prot.put(MarshintineEnchants.PROTECTION, 3);
        int enchanted = MarshintineEnchants.withSet(0, prot);
        int both = MarshintineCurses.withColour(enchanted, 0x3366AA);
        check(MarshintineEnchants.raw(both, MarshintineEnchants.PROTECTION) == 3 && MarshintineCurses.dyed(both), "dyeing keeps the enchantments");
        Map<Integer, Integer> more = new LinkedHashMap<>(prot); more.put(MarshintineEnchants.FEATHER_FALLING, 2);
        int after = MarshintineEnchants.withSet(both, more);
        check(MarshintineCurses.colourOf(after) == MarshintineCurses.colourOf(both), "and enchanting keeps the colour");

        // ---- dyeing at a crafting grid
        int[] red = MarshintineCurses.dyeCraft(new int[]{259, 217, 0, 0}, new int[4]);
        check(red != null && red[0] == 259 && red[1] == 1 && close(MarshintineCurses.colourOf(red[2]), 0xB3262A), "a chestplate and berry dye make it berry red (" + MarshintineLamps.hex(MarshintineCurses.colourOf(red[2])) + ")");
        int[] mixed = MarshintineCurses.dyeCraft(new int[]{0, 0, 0, 259, 218, 0, 0, 0, 0}, new int[]{0, 0, 0, red[2], 0, 0, 0, 0, 0});
        int mc = MarshintineCurses.colourOf(mixed[2]);
        check(((mc >> 8) & 255) > 0x40 && ((mc >> 16) & 255) > (mc & 255), "dyeing it again with sulfur mixes towards orange (" + MarshintineLamps.hex(mc) + ")");
        int[] washed = MarshintineCurses.dyeCraft(new int[]{259, 465, 0, 0}, new int[]{red[2], 0, 0, 0});
        check(washed != null && !MarshintineCurses.dyed(washed[2]), "Purified Water washes the dye out");
        check(MarshintineCurses.dyeCraft(new int[]{259, 465, 0, 0}, new int[4]) == null, "(plain leather has nothing to wash)");
        check(MarshintineCurses.dyeCraft(new int[]{259, 258, 217, 0}, new int[4]) == null && MarshintineCurses.dyeCraft(new int[]{259, 12, 0, 0}, new int[4]) == null && MarshintineCurses.dyeCraft(new int[]{262, 217, 0, 0}, new int[4]) == null,
                "two pieces, a stick, or armour that isn't leather: nothing");
        boolean all50 = true; for (MarshintineDyes.Dye d : MarshintineDyes.ALL) { int[] o = MarshintineCurses.dyeCraft(new int[]{261, d.id(), 0, 0}, new int[4]); if (o == null || !close(MarshintineCurses.colourOf(o[2]), d.rgb())) all50 = false; }
        check(all50, "every one of the fifty dyes colours leather");
        BetaMenuSystem bm = new BetaMenuSystem(Files.createTempDirectory("leather").resolve("realms.txt"));
        Arrays.fill(bm.tableGrid, 0); bm.tableGrid[4] = 258; bm.tableGrid[5] = 712; bm.tableGridTags[4] = enchanted;
        int[] viaTable = bm.getTableResult();
        check(viaTable != null && viaTable.length == 3 && viaTable[0] == 258 && MarshintineCurses.dyed(viaTable[2]) && MarshintineEnchants.raw(viaTable[2], MarshintineEnchants.PROTECTION) == 3, "the crafting table dyes an enchanted helmet blue and keeps its Protection");
        Arrays.fill(bm.tableGrid, 0); Arrays.fill(bm.tableGridTags, 0); bm.tableGrid[0] = 184; bm.tableGrid[2] = 184; bm.tableGrid[3] = 184; bm.tableGrid[4] = 184; bm.tableGrid[5] = 184; bm.tableGrid[6] = 184; bm.tableGrid[7] = 184; bm.tableGrid[8] = 184;
        int[] chest = bm.getTableResult();
        check(chest != null && chest[0] == 259, "leather still makes a leather chestplate");
        check(MarshintineCurses.note(259, red[2]).contains("HEX ") && MarshintineCurses.note(259, 0).contains("PLAIN") && MarshintineCurses.note(12, 0).isEmpty(), "the tooltip tells the colour");

        // ---- the curses
        int[] ids = {MarshintineCurses.BINDING, MarshintineCurses.VANISHING, MarshintineCurses.BRITTLENESS, MarshintineCurses.BOG, MarshintineCurses.HUNGER};
        boolean defined = true; for (int c : ids) { MarshintineEnchants.Ench e = MarshintineEnchants.get(c); if (e == null || e.id() != c || e.weight() != 0 || !e.name().startsWith("CURSE OF") || e.maxLevel() != 1) defined = false; }
        check(defined, "five curses, ids 34..38, each named, one level, never from the altar");
        check(MarshintineEnchants.ALL.length == 39 && MarshintineEnchants.get(33).id() == 33, "the enchantment list stays in order (append only)");
        Random br = new Random(9); boolean bookCurse = false;
        for (int i = 0; i < 3000; i++) for (int k : MarshintineEnchants.rollBook(i % 3, br).keySet()) if (MarshintineCurses.curse(k)) bookCurse = true;
        check(!bookCurse, "the altar never binds a curse into a book");
        check(MarshintineEnchants.fits(MarshintineCurses.BINDING, 259) && !MarshintineEnchants.fits(MarshintineCurses.BINDING, 89), "Binding goes on armour, not tools");
        check(MarshintineEnchants.fits(MarshintineCurses.VANISHING, 259) && MarshintineEnchants.fits(MarshintineCurses.VANISHING, 89), "Vanishing goes on armour and tools alike");
        check(MarshintineEnchants.fits(MarshintineCurses.BRITTLENESS, 89) && !MarshintineEnchants.fits(MarshintineCurses.BRITTLENESS, 259), "Brittleness goes on things that wear");
        check(MarshintineEnchants.fits(MarshintineCurses.BOG, 261) && MarshintineEnchants.fits(MarshintineCurses.HUNGER, 258), "the Bog and Hunger go on armour");
        int bound = MarshintineCurses.withCurse(259, MarshintineCurses.withColour(0, 0x224488), MarshintineCurses.BINDING);
        check(MarshintineCurses.has(bound, MarshintineCurses.BINDING) && MarshintineCurses.dyed(bound) && MarshintineEnchants.any(bound), "a curse joins the tag and keeps the colour");
        List<MarshintineTooltip.Line> tip = MarshintineTooltip.forItem("LEATHER CHESTPLATE", bound, "", false, null);
        boolean red2 = false; for (MarshintineTooltip.Line l : tip) if (l.text().equals("CURSE OF BINDING") && l.r() == MarshintineTooltip.BAD[0] && l.g() == MarshintineTooltip.BAD[1]) red2 = true;
        check(red2, "curses show in red, with no level number");
        // binding
        int[] arm = {0, 259, 0, 0}, tags = {0, bound, 0, 0};
        MarshintineCurses.equipped(1);
        check(!MarshintineCurses.canRemove(arm, tags, 1) && MarshintineCurses.canRemove(arm, tags, 0), "a bound chestplate won't come off (an empty slot is no matter)");
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("curse").resolve("realms.txt"));
        m.armorIds[1] = 259; m.armorTags[1] = bound;
        m.invIds[3] = 89; m.invCounts[3] = 1; m.invTags[3] = MarshintineCurses.withCurse(89, 0, MarshintineCurses.VANISHING);
        m.invIds[4] = 89; m.invCounts[4] = 1; m.invTags[4] = 0;
        int gone = MarshintineCurses.died(m);
        check(gone == 1 && m.invIds[3] == 0 && m.invIds[4] == 89 && m.armorIds[1] == 259, "on death the vanishing tool is gone; the rest stays (you keep your things here)");
        check(MarshintineCurses.canRemove(m.armorIds, m.armorTags, 1), "and death lifts the binding");
        MarshintineCurses.equipped(1);
        check(!MarshintineCurses.canRemove(m.armorIds, m.armorTags, 1), "put on again, it binds again");
        // the others
        int[] bogArm = {258, 259, 260, 261}, bogTags = {MarshintineCurses.withCurse(258, 0, MarshintineCurses.BOG), MarshintineCurses.withCurse(259, 0, MarshintineCurses.BOG), 0, MarshintineCurses.withCurse(261, 0, MarshintineCurses.HUNGER)};
        check(Math.abs(MarshintineCurses.bogScale(bogArm, bogTags) - 0.8) < 1e-9 && MarshintineCurses.bogScale(bogArm, new int[4]) == 1.0, "two Bog-cursed pieces slow you a fifth");
        check(MarshintineCurses.hungerPerSecond(bogArm, bogTags) > 0 && MarshintineCurses.hungerPerSecond(bogArm, new int[4]) == 0, "a Hunger-cursed piece makes you hungry faster");
        check(MarshintineCurses.brittle(MarshintineCurses.withCurse(89, 0, MarshintineCurses.BRITTLENESS), 3) == 6 && MarshintineCurses.brittle(0, 3) == 3, "a brittle tool wears twice as fast");

        // ---- loot
        Random lr = new Random(11); int leather = 0, dyedN = 0, cursed = 0, cursedBooks = 0, pristineCurses = 0;
        for (int t = 0; t < 400; t++) {
            int[] ci = {258, 261, 89, MarshintineEnchants.BOOK, 12}, ct = {0, 0, 0, MarshintineEnchants.withSet(0, prot), 0};
            MarshintineCurses.dressLoot(ci, ct, lr, false);
            for (int i = 0; i < 2; i++) { leather++; if (MarshintineCurses.dyed(ct[i])) dyedN++; }
            if (MarshintineCurses.anyCurse(ct[2])) cursed++;
            if (MarshintineCurses.anyCurse(ct[3])) cursedBooks++;
            int[] pt = {0, 0, 0, 0, 0}; MarshintineCurses.dressLoot(new int[]{258, 261, 89, 0, 0}, pt, lr, true);
            for (int v : pt) if (MarshintineCurses.anyCurse(v)) pristineCurses++;
        }
        check(dyedN > leather / 2 && dyedN < leather, "most leather in chests comes in old colours (" + dyedN + " of " + leather + ")");
        check(cursed > 30 && cursed < 120, "about one old tool in six is cursed (" + cursed + " of 400)");
        check(cursedBooks > 20 && cursedBooks < 90, "about one enchanted book in eight carries a curse (" + cursedBooks + " of 400)");
        check(pristineCurses == 0, "temple, crown and Golem treasure is never cursed");
        int templeCurse = 0; Random tr = new Random(3);
        for (int t = 0; t < 400; t++) { int[] ti = {89, 259}, tt = new int[2]; MarshintineEonTemples.dressLoot(ti, new int[2], tt, tr); for (int v : tt) if (MarshintineCurses.anyCurse(v)) templeCurse++; }
        check(templeCurse == 0, "temple dressing never picks a curse");
        String chests = Files.readString(Paths.get("data/RBI_loot_tables/chests.rbis"));
        check(chests.contains("marshintine:leather_helmet") && chests.contains("marshintine:leather_chestplate") && chests.contains("marshintine:leather\""), "chests hold leather and leather armour");
        check(Files.readString(Paths.get("data/RBI_loot_tables/mobs.rbis")).contains("marshintine:leather"), "coos drop leather");

        // ---- wiring
        String app = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")), menu = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java"));
        check(app.contains("menu.armorTags[slot] = menu.invTags[selectedSlot];") && app.contains("menu.invTags[selectedSlot] = oldTag;"), "fixed: putting armour on with a right-click keeps its tags");
        check(app.contains("MarshintineCurses.died(menu)") && app.contains("MarshintineCurses.bogScale(") && app.contains("MarshintineCurses.hungerPerSecond(") && app.contains("MarshintineCurses.dressLoot("), "death, the Bog, Hunger and chest loot are wired");
        check(menu.contains("MarshintineCurses.canRemove(armorIds, armorTags, a)") && menu.contains("MarshintineCurses.dyeCraft(tableGrid, tableGridTags)") && menu.contains("MarshintineCurses.swatch(this"), "the armour slots, crafting and slot pictures are wired");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineToolWear.java")).contains("MarshintineCurses.brittle("), "Brittleness is wired into wear");

        // ---- softer candles
        boolean soft = true;
        for (int c = 2; c < 16; c++) { float[] w = MarshintineLamps.WAX[c]; float mx = Math.max(w[0], Math.max(w[1], w[2])), mn = Math.min(w[0], Math.min(w[1], w[2])); if (mx > 0 && (mx - mn) / mx > 0.86f) soft = false; }
        check(soft, "the sixteen candle colours are rich wax shades, never pure neon");
        check(MarshintineMeshBuilder.softWax(MarshintineLightColours.pack(1f, 0)) <= MarshintineLightColours.pack(0.72f, 0) + 1e-6f, "a lit candle never lights its own wax past soft");

        System.out.println(fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed");
        if (fail > 0) System.exit(1);
    }

    static boolean close(int a, int b) { for (int s = 0; s < 24; s += 8) if (Math.abs(((a >> s) & 255) - ((b >> s) & 255)) > 17) return false; return true; }
}
