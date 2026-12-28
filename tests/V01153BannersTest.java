package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.153 Banners, Looms and Beds: patterns, designs, flags, the loom's rules, beds and sheets, drawn patterns, loot. */
public class V01153BannersTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        // patterns
        check("at least 500 patterns (10x Minecraft's)", MarshintineBanners.PATTERNS.size() >= 500);
        Set<String> keys = new HashSet<>(); boolean uniq = true, sized = true, nonEmpty = true;
        for (MarshintineBanners.Pattern p : MarshintineBanners.PATTERNS) {
            uniq &= keys.add(p.key()); sized &= p.mask().length == 800;
            int n = 0; for (boolean b : p.mask()) if (b) n++; nonEmpty &= n > 0 && n < 800;
        }
        check("pattern keys unique", uniq); check("masks 20x40", sized); check("no empty or full mask", nonEmpty);
        int[] perScroll = new int[MarshintineBanners.SCROLLS.length]; for (var p : MarshintineBanners.PATTERNS) perScroll[p.scroll()]++;
        check("most patterns free at the loom", perScroll[0] >= 250);
        for (int s = 1; s < perScroll.length; s++) check("scroll " + s + " has patterns", perScroll[s] >= 6);
        check("a five-pointed star is filled in its middle and empty at its notch", MarshintineBanners.star(0, 0, 5) && !MarshintineBanners.star(0, 4.6, 5));

        // designs
        Path realm = Files.createTempDirectory("ban");
        MarshintineBanners.open(realm);
        MarshintineBanners.Design d = MarshintineBanners.plain(0x1E3A2A).with(MarshintineBanners.index("saltire_4"), 0xF4F1E8).with(MarshintineBanners.index("thistle"), 0x8E4FB8);
        check("two layers", d.layers() == 2);
        MarshintineBanners.Design back = MarshintineBanners.Design.parse(d.line());
        check("a design survives its saved line", back.equals(d));
        check("tag 0 is a plain white banner", MarshintineBanners.designOf(0).layers() == 0 && MarshintineBanners.designOf(0).base() == MarshintineBanners.WHITE);
        int t1 = MarshintineBanners.tagOf(d), t2 = MarshintineBanners.tagOf(MarshintineBanners.Design.parse(d.line()));
        check("the same design keeps one tag", t1 == t2 && t1 > 0);
        check("banners.txt written", Files.readString(MarshintineRealmLayout.dataDir(realm).resolve("banners.txt")).contains("saltire_4:#F4F1E8"));
        MarshintineBanners.open(realm);
        check("designs reload with their tags", MarshintineBanners.designOf(t1).equals(d));
        MarshintineBanners.Design full = MarshintineBanners.plain(0);
        for (int i = 0; i < 20; i++) full = full.with(i, 0xFFFFFF);
        check("never more than 16 layers", full.layers() == 16);
        check("undo takes the last layer off", d.withoutLast().layers() == 1 && d.withoutLast().patterns()[0] == MarshintineBanners.index("saltire_4"));
        check("an unknown pattern in a saved line is left out", MarshintineBanners.Design.parse("#FFFFFF|no_such_pattern:#000000|cross_4:#FF0000").layers() == 1);
        int[] px = MarshintineBanners.picture(MarshintineBanners.plain(0xFF0000).with(MarshintineBanners.index("half_left"), 0x0000FF));
        check("picture: the layer covers its half", (px[20 * 20 + 2] & 0xFF) > 150 && (px[20 * 20 + 17] >> 16 & 0xFF) > 150);

        // crafting
        int[] grid = {MarshintineBanners.BANNER, 217, 0, 0}; int[] tags = {0, 0, 0, 0};
        int[] r = MarshintineBanners.dyeCraft(grid, tags);
        check("banner + dye: the base colour", r != null && MarshintineBanners.designOf(r[2]).base() == MarshintineDyes.rgb(217));
        check("a patterned banner takes no new base", MarshintineBanners.dyeCraft(grid, new int[]{t1, 0, 0, 0}) == null);
        check("banner recipe", Arrays.equals(MarshintineBanners.recipe(new int[]{30, 30, 30, 30, 30, 30, 0, 12, 0}, 3, 3), new int[]{MarshintineBanners.BANNER, 1}));
        check("loom recipe", Arrays.equals(MarshintineBanners.recipe(new int[]{140, 140, 10, 10}, 2, 2), new int[]{MarshintineBanners.LOOM, 1}));

        // flags
        check("over 130 flags", MarshintineFlags.ALL.size() >= 130);
        int[] cats = new int[4]; boolean allKnown = true, within = true; Set<String> fk = new HashSet<>(); boolean fu = true;
        for (MarshintineFlags.Flag f : MarshintineFlags.ALL) {
            cats[f.category()]++; fu &= fk.add(f.key());
            String[] parts = f.line().split("\\|");
            for (int i = 1; i < parts.length; i++) allKnown &= MarshintineBanners.index(parts[i].substring(0, parts[i].lastIndexOf(':'))) >= 0;
            within &= f.design().layers() <= 16;
        }
        check("every flag's patterns exist", allKnown); check("flags within 16 layers", within); check("flag keys unique", fu);
        check("all four flag pages filled", cats[0] >= 80 && cats[1] >= 12 && cats[2] >= 12 && cats[3] >= 12);
        Path gr = Files.createTempDirectory("flags"); Files.createDirectories(gr.resolve("data"));
        Files.writeString(gr.resolve("data/banner_flags.txt"), "# a pack's flag\nREALMS OF MARSHINTINE|my_clan|My Clan|#123456|cross_4:#FFFFFF\n");
        MarshintineFlags.loadExtra(gr);
        check("a pack can add flags", MarshintineFlags.ALL.stream().anyMatch(f -> f.key().equals("my_clan") && f.name().equals("MY CLAN") && f.category() == 3));

        // the loom
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("lm").resolve("realms.txt"));
        MarshintineLoom.page = 0; MarshintineLoom.selected = -1;
        check("no banner: nothing to weave", MarshintineLoom.result(m) == null);
        m.loomIds[0] = MarshintineBanners.BANNER; m.loomCounts[0] = 1; m.loomTags[0] = 0;
        MarshintineLoom.selected = MarshintineBanners.index("cross_4");
        check("no dye: nothing to weave", MarshintineLoom.result(m) == null);
        m.loomIds[1] = 217; m.loomCounts[1] = 3;
        int[] res = MarshintineLoom.result(m);
        check("pattern + dye: one layer, one dye", res != null && res[1] == 1 && MarshintineBanners.designOf(res[0]).layers() == 1);
        MarshintineLoom.take(m);
        check("taking it uses the banner and one dye", m.cursorId == MarshintineBanners.BANNER && m.loomIds[0] == 0 && m.loomCounts[1] == 2);
        List<Integer> free = MarshintineLoom.offered(m);
        m.loomIds[2] = MarshintineBanners.PATTERN_SCROLL; m.loomCounts[2] = 1; m.loomTags[2] = 1;
        List<Integer> withScroll = MarshintineLoom.offered(m);
        check("a scroll adds its own patterns", withScroll.size() > free.size() && withScroll.contains(MarshintineBanners.index("thistle")) && !free.contains(MarshintineBanners.index("thistle")));
        MarshintineLoom.page = 1; int uk = -1; for (int i = 0; i < MarshintineFlags.ALL.size(); i++) if (MarshintineFlags.ALL.get(i).key().equals("united_kingdom")) uk = i;
        MarshintineLoom.selected = uk;
        m.loomIds[0] = MarshintineBanners.BANNER; m.loomCounts[0] = 1; m.loomTags[0] = t1;
        check("a flag needs a plain banner", MarshintineLoom.result(m) == null);
        m.loomTags[0] = 0; m.loomCounts[1] = 2;
        check("a flag needs a dye for each layer", MarshintineLoom.result(m) == null);
        m.loomCounts[1] = 8;
        res = MarshintineLoom.result(m);
        check("the Union flag: four layers, four dyes", res != null && res[1] == 4 && MarshintineBanners.designOf(res[0]).equals(MarshintineFlags.ALL.get(uk).design()));
        check("loom slots take only their own", MarshintineLoom.fits(0, MarshintineBanners.BANNER) && !MarshintineLoom.fits(0, 217) && MarshintineLoom.fits(1, 217) && MarshintineLoom.fits(2, MarshintineBanners.PATTERN_SCROLL) && !MarshintineLoom.fits(2, 1));

        // drawn patterns
        Path lib = Files.createTempDirectory("lib");
        MarshintineBanners.loadLibrary(lib);
        boolean[] mask = new boolean[800]; for (int i = 0; i < 800; i += 7) mask[i] = true;
        int before = MarshintineBanners.PATTERNS.size();
        int ci = MarshintineBanners.addCustom(mask);
        check("a drawn pattern becomes a pattern", ci == before && MarshintineBanners.pattern(ci).key().startsWith("custom_"));
        check("the same drawing is kept once", MarshintineBanners.addCustom(mask) == ci);
        check("an empty drawing is not kept", MarshintineBanners.addCustom(new boolean[800]) == -1);
        check("banner_patterns.txt written", Files.isRegularFile(lib.resolve("banner_patterns.txt")));
        check("pack/unpack round trip", Arrays.equals(MarshintineBanners.unpack(MarshintineBanners.pack(mask)), mask));
        MarshintineBanners.Design cd = MarshintineBanners.plain(0).with(ci, 0xFFFFFF);
        check("a design with a drawn pattern survives its line", MarshintineBanners.Design.parse(cd.line()).equals(cd));
        int mt = MarshintineBanners.tagOf(MarshintineBanners.plain(0xF4F1E8).with(0, 0));
        check("drawn patterns serve on the loom", MarshintineLoom.offered(m).contains(ci));

        // beds
        check("sixteen bed colours", MarshintineBeds.RGB.length == 16 && MarshintineBeds.NAMES.length == 16);
        check("bed + red dye: the red bed", Arrays.equals(MarshintineBeds.recolour(new int[]{29, 217, 0, 0}), new int[]{MarshintineBanners.FIRST_BED + 14, 1}));
        check("white bed + beeswax: the dyeable bed", Arrays.equals(MarshintineBeds.recolour(new int[]{MarshintineBanners.FIRST_BED, 655, 0, 0}), new int[]{MarshintineBanners.DYEABLE_BED, 1}));
        check("a coloured bed + beeswax: nothing", MarshintineBeds.recolour(new int[]{MarshintineBanners.FIRST_BED + 3, 655, 0, 0}) == null);
        int[] mix = MarshintineBeds.dyeCraft(new int[]{MarshintineBanners.DYEABLE_BED, 217, 0, 0}, new int[]{0, 0, 0, 0});
        check("dyeable bed + dye mixes", mix != null && MarshintineBeds.rgbOf(MarshintineBanners.DYEABLE_BED, mix[2]) == MarshintineDyes.rgb(217));
        Path br = Files.createTempDirectory("beds");
        MarshintineBeds.open(br);
        MarshintineBeds.placed(1, 64, 1, 1, 0, MarshintineBanners.FIRST_BED + 11, 0);
        check("both halves know their colour", MarshintineBeds.blanketAt(1, 64, 1) == MarshintineBeds.RGB[11] && MarshintineBeds.blanketAt(1, 64, 0) == MarshintineBeds.RGB[11]);
        check("a sheet goes on", MarshintineBeds.laySheet(1, 64, 1, 1, 0, t1) && MarshintineBeds.sheetAt(1, 64, 0) == t1);
        check("a second sheet does not", !MarshintineBeds.laySheet(1, 64, 1, 1, 0, t1));
        MarshintineBeds.open(br);
        check("beds.txt reloads colours and sheets", MarshintineBeds.blanketAt(1, 64, 0) == MarshintineBeds.RGB[11] && MarshintineBeds.sheetAt(1, 64, 1) == t1);
        int[] gone = MarshintineBeds.broken(1, 64, 0, 1, 1);
        check("a broken bed gives itself and its sheet", gone[0] == MarshintineBanners.FIRST_BED + 11 && gone[2] == t1 && !MarshintineBeds.hasEntry(1, 64, 1));
        check("the Highland Bed keeps heather", MarshintineBeds.blanketAt(9, 9, 9) == MarshintineBeds.HEATHER && MarshintineBeds.broken(9, 9, 9, 9, 9)[0] == 29);
        check("isBed", MarshintineBeds.isBed(29) && MarshintineBeds.isBed(MarshintineBanners.DYEABLE_BED) && !MarshintineBeds.isBed(30));

        // loot, blocks, items
        int[] ids = new int[27], lt = new int[27]; ids[3] = MarshintineBanners.PATTERN_SCROLL;
        MarshintineBanners.dressLoot("marshintine:sea_temple_chest", ids, lt, new Random(5));
        check("a looted scroll gets a set", lt[3] >= 1 && lt[3] < MarshintineBanners.SCROLLS.length);
        check("the sea gives sky and sea", MarshintineBanners.scrollFor("marshintine:sea_temple_chest") == 5 && MarshintineBanners.scrollFor("marshintine:monolith_cache") == 3);
        check("banners and scrolls stack only with their like", BetaMenuSystem.byTag(MarshintineBanners.BANNER) && BetaMenuSystem.byTag(MarshintineBanners.PATTERN_SCROLL) && BetaMenuSystem.byTag(MarshintineBanners.DYEABLE_BED));
        check("banner states", MarshintineDecor.isBanner(255, 9) && MarshintineDecor.isBanner(255, 11) && !MarshintineDecor.isBanner(255, 6) && MarshintineDecor.isLoom(255, 14));
        check("a banner drops from its display, the loom as itself", MarshintineDecor.dropFor(255, 9) == 0 && MarshintineDecor.dropFor(255, 13) == MarshintineBanners.LOOM);
        for (int id = MarshintineBanners.FIRST_ITEM; id <= MarshintineBanners.LAST_ITEM; id++) {
            check("registered " + id, MarshintineItemRegistry.get(id) != null);
            int n = 0; for (int p : MarshintineBanners.icon16(id)) if ((p >>> 24) != 0) n++;
            check("icon " + id, n > 20);
        }
        check("tooltip notes", MarshintineBanners.note(MarshintineBanners.BANNER, t1).contains("2 LAYERS") && MarshintineBanners.note(MarshintineBanners.PATTERN_SCROLL, 4).contains("TARTAN"));

        // display keys of other worlds survive a save and load (they were dropped before)
        Map<String, int[]> dm = new HashMap<>(); dm.put("d2|b:1,2,3", new int[]{5, 90, 1}); dm.put("b:4,5,6", new int[]{0, 0, 0}); dm.put("s:1,1,1", new int[]{0, 0, 0, 0, 0, 0});
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); MarshintineDisplay.write(new java.io.DataOutputStream(bo), dm);
        Map<String, int[]> back2 = new HashMap<>(); MarshintineDisplay.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bo.toByteArray())), back2);
        check("banner entries and other worlds' entries reload", back2.containsKey("d2|b:1,2,3") && back2.containsKey("b:4,5,6") && back2.size() == 3);

        System.out.println(fail == 0 ? "ALL " + pass + " BANNERS CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
