package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.162 Hammer and Names: the Mason's Hammer, the cut outline, carved outlines, coloured books, named items. */
public class V01162HammerTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        MarshintineStorage.dimension = 0;
        // ---- the hammer ----
        MarshintineItemRegistry.ItemDef h = MarshintineItemRegistry.get(768);
        check("items run to 768 or beyond", MarshintineItemRegistry.LAST_EXTRA >= 768);
        check("the Mason's Hammer is registered as a tool", h != null && "masons_hammer".equals(h.key) && MarshintineMasonry.MASON_HAMMER == 768);
        int hn = 0; for (int p : MarshintineMasonryArt.icon16(768)) if (p != 0) hn++;
        check("it has its own picture", hn > 20);
        check("the atlas finds the hammer's picture", MarshintineAtlasExt2.icon16(768) != null);
        check("the ink items keep their own pictures", Arrays.equals(MarshintineAtlasExt2.icon16(767), MarshintineInk.icon16(767)) && Arrays.equals(MarshintineAtlasExt2.icon16(760), MarshintineInk.icon16(760)));
        int[] r1 = MarshintineMasonryArt.recipe(new int[]{85, 85, 12, 0}, 2, 2), r2 = MarshintineMasonryArt.recipe(new int[]{85, 85, 0, 12}, 2, 2);
        check("two cobalt ingots over a stick make it (either side)", r1 != null && r1[0] == 768 && r2 != null && r2[0] == 768);
        check("the chisel's recipe is untouched", MarshintineMasonryArt.recipe(new int[]{85, 12}, 2, 1)[0] == MarshintineMasonry.MASON_CHISEL);
        check("it counts as a masonry tool", MarshintineMasonryPlay.isTool(768) && MarshintineMasonry.isItem(768) && !MarshintineMasonry.isItem(760));
        check("its name says how it cuts", MarshintineMasonryArt.nameFor(768, 0).contains("CUTS"));

        // ---- what a cut takes ----
        int[] b = MarshintineMasonry.cutBounds(8, 3, 4, 5, 2, 0);
        check("a single cut takes one part", Arrays.equals(b, new int[]{3, 4, 5, 4, 5, 6}));
        b = MarshintineMasonry.cutBounds(8, 3, 4, 5, 2, 1);
        check("a small-cube cut takes the 2x2x2 it lies in", Arrays.equals(b, new int[]{2, 4, 4, 4, 6, 6}));
        b = MarshintineMasonry.cutBounds(8, 3, 4, 5, 0, 2);
        check("a layer cut from above takes the whole layer", Arrays.equals(b, new int[]{0, 4, 0, 8, 5, 8}));
        b = MarshintineMasonry.cutBounds(8, 3, 4, 5, 4, 2);
        check("a layer cut from the side takes its slice", Arrays.equals(b, new int[]{3, 0, 0, 4, 8, 8}));
        // the outline matches what the cut really removes
        boolean agree = true;
        for (int mode = 0; mode < 3; mode++) for (int dir = 0; dir < 6; dir++) {
            MarshintineMasonry.Carve full = MarshintineMasonry.full(1, 0, 8);
            Object[] res = MarshintineMasonry.cut(full, 5, 2, 6, dir, mode);
            MarshintineMasonry.Carve after = res == null ? null : (MarshintineMasonry.Carve) res[0];
            int[] bb = MarshintineMasonry.cutBounds(8, 5, 2, 6, dir, mode);
            for (int y = 0; y < 8; y++) for (int z = 0; z < 8; z++) for (int x = 0; x < 8; x++) {
                boolean inside = x >= bb[0] && x < bb[3] && y >= bb[1] && y < bb[4] && z >= bb[2] && z < bb[5];
                boolean gone = after == null || !after.at(x, y, z);
                if (inside != gone) agree = false;
            }
        }
        check("the outline shows exactly what each cut removes", agree);

        // ---- a carving's outline ----
        MarshintineMasonry.Carve slab = MarshintineMasonry.shaped(1, 0, 0, 0, false);
        float[] sb = MarshintineMasonry.bounds(slab);
        check("a slab's outline is half a block high", sb[0] == 0 && sb[1] == 0 && sb[3] == 1 && Math.abs(sb[4] - 0.5f) < 1e-6 && sb[5] == 1);
        MarshintineMasonry.Carve post = MarshintineMasonry.shaped(1, 0, 8, 0, false);
        float[] pb = MarshintineMasonry.bounds(post);
        check("a post's outline hugs the post", pb[0] > 0 && pb[3] < 1 && pb[4] == 1);
        check("a slab shades what lies beneath it", slab.shades() && MarshintineMasonry.shaped(1, 0, 0, 0, true).shades() && MarshintineMasonry.shaped(1, 0, 2, 0, false).shades());
        check("a post or a wall lets the sun past", !post.shades() && !MarshintineMasonry.shaped(1, 0, 5, 0, false).shades());
        MarshintineMasonry.Carve holed = MarshintineMasonry.full(1, 0, 8);
        for (int y = 7; y >= 0 && holed != null; y--) { Object[] r = MarshintineMasonry.cut(holed, 3, y, 3, 0, 0); holed = r == null ? null : (MarshintineMasonry.Carve) r[0]; }
        check("a block with a hole right through lets light in", holed != null && !holed.shades() && MarshintineMasonry.full(1, 0, 8).shades());
        float[] none = MarshintineMasonry.bounds(null);
        check("an unknown carving keeps the whole block", none[3] == 1 && none[4] == 1 && none[5] == 1);

        // ---- colour in books and scrolls ----
        List<String> w = MarshintineBookScreen.wrap("&cRed words &9then blue words that run on and on past the edge of the page");
        int longest = 0; for (String l : w) longest = Math.max(longest, MarshintineInk.visible(l));
        check("colour codes take no room when a page wraps", w.size() >= 2 && longest <= MarshintineBookScreen.LINE_CHARS);
        String joined = String.join(" ", w);
        check("no colour code is split by the wrap", MarshintineInk.plain(joined).equals(MarshintineInk.plain(joined)) && !joined.contains("& ") && !w.get(0).endsWith("&"));
        List<String> plainWrap = MarshintineBookScreen.wrap("plain words only here");
        check("pages without codes wrap as before", plainWrap.size() == 1 && plainWrap.get(0).equals("plain words only here"));
        List<MarshintineInk.Run> carried = MarshintineInk.runs("still red", 0xB3262A);
        check("a colour carries onto the next line", carried.size() == 1 && carried.get(0).rgb() == 0xB3262A);
        check("&r puts the ink back", MarshintineInk.runs("a&rb", 0xB3262A).get(1).rgb() == -1);
        List<String> nl = MarshintineInk.wrap("&eline one\nline two", 40);
        check("new lines stay new lines", nl.size() == 2);

        // ---- named items ----
        Path tmp = Files.createTempDirectory("v01162");
        MarshintineEnchants.resetRealm();
        MarshintineItemNames.open(tmp);
        check("a blank name is nothing", MarshintineItemNames.intern("   ") == 0 && MarshintineItemNames.clean("&c").isEmpty());
        int tag = MarshintineItemNames.withName(0, "Old Morag");
        check("an item takes a name", "Old Morag".equals(MarshintineItemNames.of(tag)));
        check("a name does not glint like an enchantment", !MarshintineEnchants.any(tag) && MarshintineEnchants.of(tag).isEmpty());
        Map<Integer, Integer> sharp = new LinkedHashMap<>(); sharp.put(MarshintineEnchants.UNBREAKING, 2);
        int ench = MarshintineEnchants.withSet(tag, sharp);
        check("enchanting keeps the name", "Old Morag".equals(MarshintineItemNames.of(ench)) && MarshintineEnchants.raw(ench, MarshintineEnchants.UNBREAKING) == 2);
        int worn = MarshintineToolWear.withWear(ench, 17);
        int renamed = MarshintineItemNames.withName(worn, "&6Gold Digger");
        check("renaming keeps enchantments and wear", "&6Gold Digger".equals(MarshintineItemNames.of(renamed)) && MarshintineEnchants.raw(renamed, MarshintineEnchants.UNBREAKING) == 2 && MarshintineToolWear.wear(renamed) == 17);
        int trimmed = MarshintineEnchants.withTrim(renamed, 3, 2);
        check("a trim keeps the name", "&6Gold Digger".equals(MarshintineItemNames.of(trimmed)) && MarshintineEnchants.trimOf(trimmed) != null);
        int bare = MarshintineItemNames.withName(trimmed, "");
        check("a blank name takes it off, keeping the rest", MarshintineItemNames.of(bare) == null && MarshintineEnchants.trimOf(bare) != null && MarshintineEnchants.raw(bare, MarshintineEnchants.UNBREAKING) == 2);
        check("the same name is the same number", MarshintineItemNames.withName(0, "Old Morag") == tag);
        check("names are capped", MarshintineInk.visible(MarshintineItemNames.clean("x".repeat(80))) == MarshintineItemNames.MAX_VISIBLE);
        check("shown names stand in for the item's own", MarshintineItemNames.shown("IRON SWORD", tag).equals("Old Morag") && MarshintineItemNames.shown("IRON SWORD", 0).equals("IRON SWORD"));
        check("the tooltip still says what it is", MarshintineItemNames.note("IRON SWORD", tag).contains("IRON SWORD") && MarshintineItemNames.note("IRON SWORD", 0).isEmpty());

        // anvil
        MarshintineAnvil.Work wk = MarshintineItemNames.rename(null, 20, 1, 0, "Beira");
        check("the anvil names an item for a level", wk != null && wk.id() == 20 && wk.cost() == 1 && "Beira".equals(MarshintineItemNames.of(wk.tag())) && wk.takeLeft() == 1 && wk.takeRight() == 0);
        check("an untouched name does nothing", MarshintineItemNames.rename(null, 20, 1, tag, "Old Morag") == null && MarshintineItemNames.rename(null, 20, 1, 0, "") == null);
        MarshintineAnvil.Work off = MarshintineItemNames.rename(null, 20, 1, tag, "");
        check("taking a name off is free", off != null && off.cost() == 0 && MarshintineItemNames.of(off.tag()) == null);
        check("plain stacks can't take a name (they lose tags when moved)", MarshintineItemNames.rename(null, 3, 40, 0, "Highland Stone") == null);
        MarshintineAnvil.Work book = MarshintineItemNames.rename(null, MarshintineEnchants.BOOK, 1, 0, "Gran's Recipes");
        check("a book can", book != null && "Gran's Recipes".equals(MarshintineItemNames.of(book.tag())));
        MarshintineAnvil.Work base = new MarshintineAnvil.Work(20, 1, ench, 3, 1, 1, "");
        MarshintineAnvil.Work both = MarshintineItemNames.rename(base, 20, 1, tag, "Wee Sgian");
        check("naming on top of other work costs one more", both.cost() == 4 && "Wee Sgian".equals(MarshintineItemNames.of(both.tag())) && MarshintineEnchants.raw(both.tag(), MarshintineEnchants.UNBREAKING) == 2);
        check("other work with the name unchanged costs the same", MarshintineItemNames.rename(base, 20, 1, tag, "Old Morag") == base);
        check("no name field leaves the anvil as it was", MarshintineItemNames.rename(base, 20, 1, tag, null) == base);

        // the realm keeps its names
        Path f = MarshintineRealmLayout.dataDir(tmp).resolve("item_names.txt");
        check("names are written to item_names.txt", Files.isRegularFile(f) && Files.readAllLines(f).contains("Old Morag"));
        int[] save = MarshintineEnchants.save();
        MarshintineItemNames.open(null); MarshintineEnchants.resetRealm();
        check("a closed realm has no names", MarshintineItemNames.of(tag) == null);
        MarshintineEnchants.load(save); MarshintineItemNames.open(tmp);
        check("names come back with the realm", "Old Morag".equals(MarshintineItemNames.of(tag)) && "&6Gold Digger".equals(MarshintineItemNames.of(renamed)));
        // co-op
        Map<String, int[]> rec = MarshintineItemNames.allRecords();
        MarshintineItemNames.open(null);
        for (Map.Entry<String, int[]> e : rec.entrySet()) MarshintineItemNames.applyRemote(e.getKey(), e.getValue());
        check("another player's names land at the same numbers", "Old Morag".equals(MarshintineItemNames.of(tag)));
        MarshintineItemNames.applyRemote("bad", new int[]{65}); MarshintineItemNames.applyRemote("n-4", new int[]{65}); MarshintineItemNames.applyRemote("n999999999", new int[]{65});
        check("bad remote names are ignored", "Old Morag".equals(MarshintineItemNames.of(tag)));
        // tooltip width ignores codes
        List<MarshintineTooltip.Line> lines = List.of(new MarshintineTooltip.Line("&6abc", 1, 1, 1, 1f, 0));
        check("a coloured name's tooltip is as wide as its letters", MarshintineTooltip.width(lines) == 18 + 18);

        System.out.println("== V01162HammerTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
