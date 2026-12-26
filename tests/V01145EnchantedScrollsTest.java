package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.145 Enchanted Scrolls: one enchantment at no more than half its top level, bound at the altar from a blank scroll, used at the anvil. */
public class V01145EnchantedScrollsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        int S = MarshintineEnchantedScrolls.ENCHANTED_SCROLL, SH = MarshintineEnchants.SHARPNESS, UB = MarshintineEnchants.UNBREAKING;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(S);
        check(d != null && d.displayName.equals("ENCHANTED SCROLL") && d.maxStack == 1 && MarshintineItemRegistry.LAST_EXTRA >= 647, "a new item: the Enchanted Scroll (647), one per slot");
        check(BetaMenuSystem.keepsTag(S) && MarshintineLibrary.isBook(S), "it keeps its enchantment when moved, and goes on shelves and lecterns");
        // the limit
        check(MarshintineEnchantedScrolls.cap(SH) == 3 && MarshintineEnchantedScrolls.cap(UB) == 2 && MarshintineEnchantedScrolls.cap(MarshintineEnchants.MENDING) == 1, "a scroll holds at most half the top level, rounded up (Sharpness III of V, Unbreaking II of III, Mending I)");
        check(MarshintineEnchantedScrolls.fromBook(SH, 5) == 3 && MarshintineEnchantedScrolls.fromBook(SH, 1) == 1 && MarshintineEnchantedScrolls.fromBook(SH, 4) == 2, "a book's level, written on a scroll, is about half");
        boolean noRelic = true, noElder = true;
        for (int e = 0; e < 64; e++) { if (MarshintineEnchants.get(e) == null) continue; if (MarshintineEnchants.relic(e) && MarshintineEnchantedScrolls.scrollable(e)) noRelic = false; if (MarshintineElder.elder(e) && MarshintineEnchantedScrolls.scrollable(e)) noElder = false; }
        check(noRelic && noElder, "relics and Elder enchantments are never written on scrolls");
        // rolls
        Random r = new Random(7);
        boolean one = true, capped = true, weaker = true;
        int bookSum = 0, scrollSum = 0;
        for (int i = 0; i < 400; i++) {
            int tier = i % 3;
            Map<Integer, Integer> m = MarshintineEnchantedScrolls.roll(tier, r);
            if (m.size() != 1) one = false;
            for (Map.Entry<Integer, Integer> e : m.entrySet()) { if (e.getValue() > MarshintineEnchantedScrolls.cap(e.getKey()) || !MarshintineEnchantedScrolls.scrollable(e.getKey())) capped = false; scrollSum += e.getValue(); }
            for (int v : MarshintineEnchants.rollBook(tier, r).values()) bookSum += v;
        }
        check(one, "a scroll always holds exactly one enchantment");
        check(capped, "and never above the scroll limit");
        check(scrollSum * 2 < bookSum, "scrolls are much weaker than books overall (" + scrollSum + " levels against " + bookSum + ")");
        // altar costs
        boolean cheaper = true;
        for (int t = 0; t < 3; t++) if (MarshintineEnchantedScrolls.bindLevels(t) >= MarshintineEnchants.TIERS[t][0] || MarshintineEnchantedScrolls.bindDust(t) > MarshintineEnchants.TIERS[t][1] || MarshintineEnchantedScrolls.bindLevels(t) < 1) cheaper = false;
        check(cheaper, "binding a scroll costs about half a book's levels, and no more dust");
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("escroll").resolve("realms.txt"));
        MarshintineToolWear.exempt = () -> true;
        m.enchantSlots[0] = MarshintineWriting.SCROLL; m.enchantCounts[0] = 1; m.enchantTags[0] = 0; m.enchantSlots[2] = 185; m.enchantCounts[2] = 4;
        check(m.bindingBook() && m.bindingScroll() && m.canBind(2), "a blank scroll on the altar's base binds");
        m.enchantTags[0] = 77;
        check(!m.bindingScroll(), "a scroll with writing on it is not taken (its words would be lost)");
        m.enchantTags[0] = 0;
        check(m.bind(1) && m.cursorId == S && MarshintineEnchants.of(m.cursorTag).size() == 1 && m.enchantSlots[0] == 0 && m.enchantCounts[2] == 4 - MarshintineEnchantedScrolls.bindDust(1), "binding hands over an enchanted scroll and spends the scroll and the dust");
        m.cursorId = 0; m.enchantSlots[0] = 144; m.enchantCounts[0] = 1; m.enchantCounts[2] = 4;
        check(m.bind(0) && m.cursorId == MarshintineEnchants.BOOK, "a plain book still binds a book");
        // anvil
        int blade = 0;
        for (int id = 1; id < 700 && blade == 0; id++) if (MarshintineEnchants.enchantable(id) && MarshintineEnchants.fits(SH, id)) blade = id;
        int sh1 = MarshintineEnchants.withSet(0, Map.of(SH, 1)), sh2 = MarshintineEnchants.withSet(0, Map.of(SH, 2)), sh3 = MarshintineEnchants.withSet(0, Map.of(SH, 3));
        MarshintineAnvil.Work w = MarshintineAnvil.work(blade, 1, 0, S, 1, sh2);
        check(blade != 0 && w != null && w.id() == blade && MarshintineEnchants.level(w.tag(), SH) == 2, "a scroll goes onto a blade like a book");
        MarshintineAnvil.Work wb = MarshintineAnvil.work(blade, 1, 0, MarshintineEnchants.BOOK, 1, sh2);
        check(w.cost() < wb.cost() || (w.cost() == 1 && wb.cost() <= 2), "and costs fewer levels than a book (" + w.cost() + " against " + wb.cost() + ")");
        MarshintineAnvil.Work up = MarshintineAnvil.work(blade, 1, sh2, S, 1, sh2);
        check(up != null && MarshintineEnchants.level(up.tag(), SH) == 3, "a scroll can lift a matching enchantment a level, up to the scroll limit");
        MarshintineAnvil.Work stop = MarshintineAnvil.work(blade, 1, sh3, S, 1, sh3);
        check(stop != null && stop.id() == 0, "but never past it: Sharpness III and a III scroll stay III (" + (stop == null ? "" : stop.note()) + ")");
        MarshintineAnvil.Work high = MarshintineAnvil.work(blade, 1, MarshintineEnchants.withSet(0, Map.of(SH, 5)), S, 1, sh1);
        check(high != null && high.id() == 0, "and it never lowers a stronger enchantment");
        MarshintineAnvil.Work both = MarshintineAnvil.work(S, 1, sh2, S, 1, sh2);
        check(both != null && both.id() == S && MarshintineEnchants.level(both.tag(), SH) == 3 && both.cost() > 0, "two matching scrolls make one a level higher");
        MarshintineAnvil.Work top = MarshintineAnvil.work(S, 1, sh3, S, 1, sh3);
        check(top != null && top.id() == 0, "up to the scroll limit");
        MarshintineAnvil.Work odd = MarshintineAnvil.work(S, 1, sh1, S, 1, sh2);
        check(odd != null && odd.id() == 0 && odd.note().contains("MATCH"), "scrolls that don't match won't combine");
        MarshintineAnvil.Work ontoBook = MarshintineAnvil.work(MarshintineEnchants.BOOK, 1, MarshintineEnchants.withSet(0, Map.of(UB, 1)), S, 1, sh2);
        check(ontoBook != null && ontoBook.id() == MarshintineEnchants.BOOK && MarshintineEnchants.level(ontoBook.tag(), SH) == 2 && MarshintineEnchants.level(ontoBook.tag(), UB) == 1, "a scroll can be added to an enchanted book");
        check(MarshintineAnvil.work(4, 1, 0, S, 1, sh2) == null, "not onto things that can't be enchanted");
        check(MarshintineAnvil.work(blade, 1, 0, MarshintineEnchants.BOOK, 1, sh2).id() == blade, "books work as before");
        // looks
        int[] icon = MarshintineEnchantedScrolls.icon16();
        check(icon != null && !Arrays.equals(icon, MarshintineWriting.scroll16(true)), "it has its own icon (a violet ribbon and a gold seal)");
        List<MarshintineTooltip.Line> tip = MarshintineTooltip.forItem("ENCHANTED SCROLL", sh2, "", false, MarshintineEnchantedScrolls.note(S));
        boolean hasEnch = false, hasNote = false;
        for (MarshintineTooltip.Line l : tip) { if (l.text().startsWith("SHARPNESS II")) hasEnch = true; if (l.text().contains("WEAKER THAN A BOOK")) hasNote = true; }
        check(hasEnch && hasNote, "the tooltip shows the enchantment and says it is weaker than a book");
        // wiring
        String src = "src/main/java/xyz/etworks/marshintine/";
        String app = Files.readString(Path.of(src + "MarshintineGameApp.java")), anvil = Files.readString(Path.of(src + "MarshintineAnvil.java"));
        check(Files.readString(Path.of(src + "BetaMenuSystem.java")).split("MarshintineEnchantedScrolls.note\\(id\\)", -1).length >= 3, "both tooltip paths add the scroll note"); check(app.contains("MarshintineEnchantedScrolls.roll(") && anvil.indexOf("MarshintineEnchantedScrolls.is(rid)") < anvil.indexOf("if (rid == BOOK)"), "old chests can hold them, and the anvil checks for scrolls first");
        check(Files.readString(Path.of("IDS.md")).contains("| 647 |"), "IDS.md lists 647");
        System.out.println((fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED"));
        if (fails > 0) System.exit(1);
    }
}
