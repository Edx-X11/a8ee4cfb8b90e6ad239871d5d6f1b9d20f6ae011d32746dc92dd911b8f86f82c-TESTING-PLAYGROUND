package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.40 audit: every item stacks only as high as its own limit, and dropped items do not pile up forever. */
public class V0140StacksAndDropsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static BetaMenuSystem menu() throws Exception { return new BetaMenuSystem(Files.createTempDirectory("v0140").resolve("realms.txt")); }

    public static void main(String[] a) throws Exception {
        stacks(); drops(); lore();
        System.out.println(fails == 0 ? "ALL V0140 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void stacks() throws Exception {
        check(BetaMenuSystem.cap(29) == 1 && BetaMenuSystem.cap(154) == 16 && BetaMenuSystem.cap(1) == 64, "a bed stacks to 1, an egg to 16, stone to 64");
        BetaMenuSystem m = menu();
        int left = m.addItemLeft(29, 3, 0);
        int beds = 0, slots = 0; for (int i = 0; i < 36; i++) if (m.invIds[i] == 29) { beds += m.invCounts[i]; slots++; check(m.invCounts[i] <= 1, "  bed slot " + i + " holds " + m.invCounts[i]); }
        check(left == 0 && beds == 3 && slots == 3, "three beds picked up take three slots, not one stack of three");
        BetaMenuSystem e = menu();
        e.addItemLeft(154, 40, 0);
        boolean ok = true; int eggs = 0; for (int i = 0; i < 36; i++) if (e.invIds[i] == 154) { ok &= e.invCounts[i] <= 16; eggs += e.invCounts[i]; }
        check(ok && eggs == 40, "forty eggs become stacks of at most sixteen");
        BetaMenuSystem f = menu();
        for (int i = 0; i < 36; i++) { f.invIds[i] = 79; f.invCounts[i] = 1; }   // full of shears
        check(!f.hasRoom(79) && f.addItemLeft(79, 1, 0) == 1, "a full inventory of shears has no room for one more (they never stack)");
        BetaMenuSystem g = menu(); g.addItemLeft(1, 100, 0);
        check(g.invCounts[0] == 64 && g.invCounts[1] == 36, "ordinary blocks still stack to 64");
        int dyn = MarshintineItemRegistry.registerDynamic("v0140_test_item", "TEST", 8, 0f, 0, "MISCELLANEOUS");
        check(BetaMenuSystem.cap(dyn) == 8, "a modded item's own stack size is kept");
        String src = Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java")));
        check(!java.util.regex.Pattern.compile("[cC]ount(s\\[\\w+\\])? *(!=|<|>=|==) *64|Math\\.min\\(64 - ").matcher(src).find(), "no stacking code is left with a fixed 64");
    }

    static void drops() {
        MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(1, 0, 70, 0);
        d.age = 299; check(!MarshintineGameApp.dropExpired(d), "a drop lasts five minutes");
        d.age = 301; check(MarshintineGameApp.dropExpired(d), "and then goes");
        MarshintineGameApp.ItemDrop book = new MarshintineGameApp.ItemDrop(207, 0, 70, 0); book.tag = 12; book.age = 9999;
        check(!MarshintineGameApp.dropExpired(book), "a written book never times out (it is one of a kind)");
        MarshintineGameApp.ItemDrop fall = new MarshintineGameApp.ItemDrop(207, 0, InfiniteChunkWorld.MIN_Y - 100, 0); fall.tag = 3;
        check(MarshintineGameApp.dropExpired(fall), "anything that falls out of the bottom of the world is gone at once");
        List<MarshintineGameApp.ItemDrop> many = new ArrayList<>();
        for (int i = 0; i < 2300; i++) { MarshintineGameApp.ItemDrop x = new MarshintineGameApp.ItemDrop(1, i, 70, 0); x.age = i; many.add(x); }
        MarshintineGameApp.ItemDrop keep = new MarshintineGameApp.ItemDrop(207, 0, 70, 0); keep.tag = 5; keep.age = 5000; many.add(0, keep);
        MarshintineGameApp.trimDrops(many);
        float oldest = 0; for (var x : many) if (x != keep) oldest = Math.max(oldest, x.age);
        check(many.size() == MarshintineGameApp.MAX_DROPS && many.contains(keep) && oldest < 2000, "too many drops: the oldest ordinary ones go first, books stay (" + many.size() + ")");
    }

    static void lore() {
        boolean prose = true;
        for (int i = 0; i < 4000; i++) {
            MarshintineBooks.Book b = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber(MarshintineLoreGen.FAMILIES[i % 8], 11, i, 64, i, 1));
            String all = String.join(" ", b.pages);
            prose &= !all.contains("behind of") && !all.contains("the the") && !b.title.endsWith(" the") && !b.title.endsWith(" of");
        }
        check(prose, "generated books: the grammar fixes hold");
    }
}
