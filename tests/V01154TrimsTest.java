package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.154 AranTrumrr Trims, banners in books, flags on fence posts. */
public class V01154TrimsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    public static void main(String[] a) throws Exception {
        MarshintineEnchants.resetRealm();
        check("thirty armour trims, twenty tool trims, sixteen materials", MarshintineTrims.ARMOUR.length == 30 && MarshintineTrims.TOOLS.length == 20 && MarshintineTrims.MATERIALS.length == 16);
        Set<String> keys = new HashSet<>(); boolean u = true; for (var t : MarshintineTrims.ARMOUR) u &= keys.add(t.key()); for (var t : MarshintineTrims.TOOLS) u &= keys.add(t.key());
        check("trim keys unique", u);
        boolean frontsKnown = true; for (var t : MarshintineTrims.ARMOUR) frontsKnown &= MarshintineBanners.index(t.front()) >= 0 && MarshintineBanners.index(t.side()) >= 0;
        check("every armour trim's shapes exist", frontsKnown);
        for (int c = 1; c <= 30; c++) { int n = 0; int[] l1 = MarshintineTrims.layer(c, 1), l2 = MarshintineTrims.layer(c, 2); for (int p : l1) if (p != 0) n++; for (int p : l2) if (p != 0) n++; check("armour trim " + c + " shows", n > 20 && n < 1500); }
        for (int c = 101; c <= 120; c++) { int n = 0; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (MarshintineTrims.toolMask(c, x, y, (x + y) % 5 == 0)) n++; check("tool trim " + c + " shows", n >= 2 && n < 200); }
        check("helmet trims leave the face open", !MarshintineTrims.armourMask(1, 1, 3, 3, 5, 8, 8));

        // materials
        check("cobalt is material 1", MarshintineTrims.materialCode(85) == 1);
        int dyeCode = MarshintineTrims.materialCode(217);
        check("a dye gives its own colour", (dyeCode & 0x1000000) != 0 && MarshintineTrims.rgbOf(dyeCode) == MarshintineDyes.rgb(217));
        check("dirt is no material", MarshintineTrims.materialCode(2) == 0);

        // the rules
        check("an armour trim on armour", MarshintineTrims.apply(123, 0, 1, 535) > 0);
        check("an armour trim not on a sword", MarshintineTrims.apply(266, 0, 1, 535) < 0);
        check("a tool trim on a pickaxe", MarshintineTrims.isTool(386) && MarshintineTrims.apply(386, 0, 101, 85) > 0);
        check("a tool trim not on armour", MarshintineTrims.apply(123, 0, 101, 85) < 0);
        check("no material, no trim", MarshintineTrims.apply(123, 0, 1, 2) < 0 && MarshintineTrims.lastWhy.contains("METAL"));
        check("not on the wings", !MarshintineTrims.isArmour(MarshintineEloyion.WINGS));

        // the trim rides in the enchantment record
        int t = MarshintineTrims.apply(123, 0, 3, 412);
        int[] tr = MarshintineTrims.trimOf(t);
        check("the trim is read back", tr != null && tr[0] == 3 && tr[1] == MarshintineTrims.materialCode(412));
        check("a trim is no enchantment", MarshintineEnchants.of(t).isEmpty() && !MarshintineEnchants.any(t));
        int e = MarshintineEnchants.withSet(t, Map.of(MarshintineEnchants.PROTECTION, 3));
        check("enchanting keeps the trim", MarshintineEnchants.level(e, MarshintineEnchants.PROTECTION) == 3 && Arrays.equals(MarshintineTrims.trimOf(e), tr) && MarshintineEnchants.any(e));
        int t2 = MarshintineEnchants.withTrim(e, 7, 1);
        check("a new trim replaces the old, enchantments stay", MarshintineTrims.trimOf(t2)[0] == 7 && MarshintineEnchants.level(t2, MarshintineEnchants.PROTECTION) == 3);
        int cursed = MarshintineCurses.withCurse(123, t2, MarshintineCurses.BINDING);
        check("a curse keeps the trim", MarshintineTrims.trimOf(cursed) != null && MarshintineCurses.anyCurse(cursed));
        int leather = MarshintineCurses.withColour(0, 0xB3262A);
        int lt = MarshintineTrims.apply(259, leather, 2, 87);
        check("dyed leather keeps its colour when trimmed", MarshintineCurses.colourOf(lt) == MarshintineCurses.colourOf(leather) && MarshintineTrims.trimOf(lt)[0] == 2);
        int worn = MarshintineToolWear.WEAR_MASK & 37;
        int tw = MarshintineTrims.apply(386, worn, 105, 85);
        check("a worn tool keeps its wear", MarshintineToolWear.wear(tw) == MarshintineToolWear.wear(worn));
        check("the same trim twice: nothing", MarshintineTrims.apply(123, t, 3, 412) < 0);
        int[] saved = MarshintineEnchants.save(); MarshintineEnchants.resetRealm(); MarshintineEnchants.load(saved);
        check("trims survive world.dat", Arrays.equals(MarshintineTrims.trimOf(t2), new int[]{7, 1}));

        // crafting, loot, tooltips
        check("smithing table recipe", Arrays.equals(MarshintineTrims.recipe(new int[]{85, 85, 10, 10, 10, 10}, 3, 2), new int[]{MarshintineTrims.SMITHING_TABLE, 1}));
        check("a template copied makes two", Arrays.equals(MarshintineTrims.copyCraft(new int[]{85, 85, 85, 85, MarshintineTrims.TEMPLATE, 85, 85, 25, 85}, new int[]{0, 0, 0, 0, 9, 0, 0, 0, 0}), new int[]{MarshintineTrims.TEMPLATE, 2, 9}));
        check("a blank template copies nothing", MarshintineTrims.copyCraft(new int[]{85, 85, 85, 85, MarshintineTrims.TEMPLATE, 85, 85, 25, 85}, new int[9]) == null);
        int[] ids = new int[27], tags = new int[27]; ids[2] = MarshintineTrims.TEMPLATE; ids[8] = MarshintineTrims.TEMPLATE;
        MarshintineTrims.dressLoot("marshintine:sea_temple_chest", ids, tags, new Random(3));
        check("looted templates get patterns", (MarshintineTrims.isArmourCode(tags[2]) || MarshintineTrims.isToolCode(tags[2])) && tags[8] != 0);
        check("template tooltip has its lore", MarshintineTrims.note(MarshintineTrims.TEMPLATE, 1).contains("THISTLE") && MarshintineTrims.note(MarshintineTrims.TEMPLATE, 1).contains("GUARDING"));
        check("trimmed tooltip", MarshintineTrims.note(123, t).contains("SALTIRE TRIM IN VOIDSILVER"));
        check("templates stack only with their like", BetaMenuSystem.byTag(MarshintineTrims.TEMPLATE));

        // the smithing table
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("sm").resolve("realms.txt"));
        m.smithIds[0] = MarshintineTrims.TEMPLATE; m.smithCounts[0] = 1; m.smithTags[0] = 1;
        m.smithIds[1] = 123; m.smithCounts[1] = 1; m.smithIds[2] = 535; m.smithCounts[2] = 3;
        int[] res = MarshintineSmithing.result(m);
        check("the table shows the trimmed piece", res != null && res[0] == 123 && MarshintineTrims.trimOf(res[1])[0] == 1);
        MarshintineSmithing.take(m);
        check("taking it uses the template and one material", m.cursorId == 123 && m.smithIds[0] == 0 && m.smithCounts[2] == 2 && m.smithIds[1] == 0);
        check("table slots take only their own", MarshintineSmithing.fits(0, MarshintineTrims.TEMPLATE) && !MarshintineSmithing.fits(0, 123) && MarshintineSmithing.fits(1, 123) && MarshintineSmithing.fits(2, 217) && !MarshintineSmithing.fits(2, 2));
        check("smithing states", MarshintineDecor.isSmithing(255, 16) && MarshintineDecor.isSmithing(255, 19) && !MarshintineDecor.isSmithing(255, 15) && MarshintineDecor.dropFor(255, 17) == MarshintineTrims.SMITHING_TABLE);
        for (int id = MarshintineTrims.FIRST_ITEM; id <= MarshintineTrims.LAST_ITEM; id++) { check("registered " + id, MarshintineItemRegistry.get(id) != null); int n = 0; for (int p : MarshintineTrims.icon16(id)) if ((p >>> 24) != 0) n++; check("icon " + id, n > 30); }

        // banners in books
        MarshintineBooks.Book b = new MarshintineBooks.Book(); b.id = 5; b.pages.set(0, "hello"); b.banner = 3;
        MarshintineBooks.Book back = MarshintineBooks.parse(MarshintineBooks.serialize(b));
        check("a bound banner is saved with the book", back.banner == 3 && back.pages.get(0).equals("hello"));
        check("an old book has none", MarshintineBooks.parse("id=1\npage.0=x\n").banner == 0);

        System.out.println(fail == 0 ? "ALL " + pass + " TRIMS CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
