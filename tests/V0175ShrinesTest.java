package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.75: coins, shrines to the ten gods and their blessings, and Lady A's Traveler's Handbook. */
public class V0175ShrinesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        // ---- coins ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 475, "item ids run to " + MarshintineItemRegistry.LAST_EXTRA);
        String[] keys = {"half_copper", "copper_coin", "silver_plated_copper", "gold_plated_copper", "platinum_crown"};
        boolean itemsOk = true;
        for (int i = 0; i < 5; i++) { var d = MarshintineItemRegistry.get(471 + i); itemsOk &= d != null && keys[i].equals(d.key) && d.maxStack == 64; }
        check(itemsOk, "the five coins are items 471..475, stacking to 64");
        boolean craftWord = false;
        for (int i = 471; i <= 475; i++) craftWord |= MarshintineItemRegistry.get(i).acquisitionSource.startsWith("Craft:");
        check(!craftWord, "coins are found, not crafted from nothing (no \"Craft:\" sources)");
        check(MarshintineShrines.worth(471) < MarshintineShrines.worth(472) && MarshintineShrines.worth(472) < MarshintineShrines.worth(473)
                && MarshintineShrines.worth(473) < MarshintineShrines.worth(474) && MarshintineShrines.worth(474) < MarshintineShrines.worth(475), "dearer coins buy longer blessings");
        int[] r1 = MarshintineShrines.recipe(new int[]{471, 471}, 1, 2), r2 = MarshintineShrines.recipe(new int[]{472}, 1, 1),
                r3 = MarshintineShrines.recipe(new int[]{472, 472, 472, 472, 472, 472, 472, 472, 472}, 3, 3), r4 = MarshintineShrines.recipe(new int[]{475}, 1, 1),
                r5 = MarshintineShrines.recipe(new int[]{474, 474, 474, 474, 474, 474, 474, 474, 474}, 3, 3);
        check(r1 != null && r1[0] == 472 && r1[1] == 1 && r2 != null && r2[0] == 471 && r2[1] == 2, "two Half Coppers make a Copper, and back");
        check(r3 != null && r3[0] == 473 && r4 != null && r4[0] == 474 && r4[1] == 9 && r5 != null && r5[0] == 475, "nine of a coin make the next; one breaks into nine");
        check(MarshintineShrines.recipe(new int[]{471, 472}, 1, 2) == null && MarshintineShrines.recipe(new int[]{471, 471, 471}, 1, 3) == null
                && MarshintineShrines.recipe(new int[]{471}, 1, 1) == null && MarshintineShrines.recipe(new int[]{472, 4}, 1, 2) == null, "no mixed or odd exchanges");
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int[] viaMenu = (int[]) mbr.invoke(null, (Object) new int[]{0, 0, 0, 471, 471, 0, 0, 0, 0});
        check(viaMenu != null && viaMenu[0] == 472, "the crafting grid knows the exchange");
        java.util.Set<Integer> looks = new java.util.HashSet<>(); boolean iconsOk = true;
        for (int i = 471; i <= 475; i++) { int[] ic = MarshintineAtlasExt2.icon16(i); iconsOk &= ic != null && ic.length == 256; if (ic != null) looks.add(java.util.Arrays.hashCode(ic)); }
        check(iconsOk && looks.size() == 5, "each coin has its own icon");
        Path root = Path.of(".");
        String chests = Files.readString(root.resolve("data/RBI_loot_tables/chests.rbis")), mobs = Files.readString(root.resolve("data/RBI_loot_tables/mobs.rbis"));
        int half = chests.split("marshintine:half_copper", -1).length - 1, plat = chests.split("marshintine:platinum_crown", -1).length - 1;
        check(half >= 12 && plat >= 20, "coins in the chests (" + half + " tables with Half Coppers, " + plat + " that may hold a Platinum Crown)");
        check(mobs.contains("marshintine:half_copper"), "the fallen sometimes carry a purse");
        String items = Files.readString(root.resolve("data/marshintine_items.rbis"));
        check(items.contains("id: 475, key: \"platinum_crown\""), "the item data lists the coins");

        // ---- shrine sites ----
        check(MarshintineWorld114.GEN_VERSION >= MarshintineShrines.GEN_VERSION && MarshintineShrines.GEN_VERSION == 146, "generation version " + MarshintineWorld114.GEN_VERSION);
        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 146; MarshintineTerrainGen.active = s;
        var old = MarshintineWorldgenSettings.defaults(); old.genVersion = 145;
        check(MarshintineShrines.on(s) && !MarshintineShrines.on(old), "only new realms get shrines");
        int cells = 0, found = 0; java.util.Set<Integer> gods = new java.util.HashSet<>(); MarshintineShrines.Site near = null;
        for (int gx = -10; gx <= 10; gx++) for (int gz = -10; gz <= 10; gz++) {
            cells++;
            var st = MarshintineShrines.site(seed, gx, gz, s);
            if (st == null) continue;
            found++; gods.add(st.god());
            if (near == null || Math.hypot(st.x(), st.z()) < Math.hypot(near.x(), near.z())) near = st;
            var ci = MarshintineTerrainGen.column(seed, st.x(), st.z(), s, new MarshintineTerrainGen.ColumnInfo());
            if (ci.ocean || ci.river > 0.2 || ci.surface < InfiniteChunkWorld.SEA_LEVEL + 2) { check(false, "a shrine on wet ground at " + st.x() + "," + st.z()); }
        }
        check(found * 100.0 / cells > 10 && found * 100.0 / cells < 45, String.format("shrines in %.0f%% of %d-block cells", found * 100.0 / cells, MarshintineShrines.CELL));
        check(gods.size() == 10, "all ten gods have shrines (" + gods.size() + ")");
        check(MarshintineShrines.site(seed, 3, -2, s) == MarshintineShrines.site(seed, 3, -2, s) || java.util.Objects.equals(MarshintineShrines.find(seed, 3, -2, s), MarshintineShrines.find(seed, 3, -2, s)), "sites are the same every time");

        // ---- one shrine, built ----
        var st = near;
        int stones = 0, bowls = 0, lanterns = 0, smooth = 0, bowlGod = -1, centreStone = 0;
        InfiniteChunkWorld.Chunk[] built = new InfiniteChunkWorld.Chunk[9];
        int k = 0;
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            var c = new InfiniteChunkWorld.Chunk(Math.floorDiv(st.x(), 16) + ox, Math.floorDiv(st.z(), 16) + oz);
            MarshintineTerrainGen.generate(c, seed, null, s, 0);
            built[k++] = c;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int wx = c.cx * 16 + x, wz = c.cz * 16 + z;
                if (Math.abs(wx - st.x()) > 5 || Math.abs(wz - st.z()) > 5) continue;
                for (int y = st.base() - 1; y <= st.base() + 4; y++) {
                    int b = c.get(x, y, z) & 0xFF, m = c.meta(x, y, z);
                    if (b == 25 && m == MarshintineShrines.S_SHRINE) { stones++; if (wx == st.x() && wz == st.z() && y == st.base() + 1) centreStone++; }
                    if (b == 25 && MarshintineShrines.isBowl(m)) { bowls++; bowlGod = MarshintineShrines.godOf(m); }
                    if (b == 82) lanterns++;
                    if (b == 25 && m == 0 && y == st.base()) smooth++;
                }
            }
        }
        check(centreStone == 1 && stones >= 10, "a carved shrine stone in the middle of a shrine-stone floor (" + stones + ")");
        check(bowls == 1 && bowlGod == st.god(), "one offering bowl, bearing its god's sign (" + MarshintineShrines.NAMES[Math.max(0, st.god())] + ")");
        check(lanterns == 4, "four lantern posts (" + lanterns + ")");
        check(smooth >= 30, "a paved court (" + smooth + " smooth stone)");
        int oldShrine = 0;
        MarshintineTerrainGen.active = old;
        var oc = new InfiniteChunkWorld.Chunk(Math.floorDiv(st.x(), 16), Math.floorDiv(st.z(), 16));
        MarshintineTerrainGen.generate(oc, seed, null, old, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 40; y < 220; y++) if ((oc.get(x, y, z) & 0xFF) == 25 && MarshintineShrines.isShrine(oc.meta(x, y, z))) oldShrine++;
        check(oldShrine == 0, "an older realm's chunk has no shrine");
        MarshintineTerrainGen.active = s;
        var off = MarshintineWorldgenSettings.defaults(); off.genVersion = 146; off.structures = false; MarshintineTerrainGen.active = off;
        var nc = new InfiniteChunkWorld.Chunk(Math.floorDiv(st.x(), 16), Math.floorDiv(st.z(), 16));
        MarshintineTerrainGen.generate(nc, seed, null, off, 0);
        int offShrine = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 40; y < 220; y++) if ((nc.get(x, y, z) & 0xFF) == 25 && MarshintineShrines.isShrine(nc.meta(x, y, z))) offShrine++;
        check(offShrine == 0, "STRUCTURES: OFF leaves them out");
        MarshintineTerrainGen.active = s;

        // ---- blocks ----
        int[] top = MarshintineStates114.cubeTile(25, MarshintineShrines.S_BOWL + 3, 0), side = MarshintineStates114.cubeTile(25, MarshintineShrines.S_BOWL + 3, 2), stoneT = MarshintineStates114.cubeTile(25, MarshintineShrines.S_SHRINE, 2);
        check(top != null && side != null && stoneT != null && !java.util.Arrays.equals(top, side) && !java.util.Arrays.equals(side, stoneT), "bowls show a basin on top and their sign on the sides");
        java.util.Set<Integer> signs = new java.util.HashSet<>();
        for (int g = 0; g < 10; g++) signs.add(java.util.Arrays.hashCode(MarshintineShrines.sign16(g)));
        check(signs.size() == 10 && MarshintineShrines.T_SIGN + 9 == 150, "ten different signs on tiles 141..150");
        check(MarshintineStates114.dropFor(25, MarshintineShrines.S_SHRINE) == 171 && MarshintineStates114.dropFor(25, MarshintineShrines.S_BOWL) == 0, "a broken shrine stone leaves cobblestone, a bowl nothing");

        // ---- offerings ----
        MarshintineShrines.reset();
        boolean[] spent = new boolean[1];
        String m1 = MarshintineShrines.offer(MarshintineShrines.EILID, 472, spent);
        check(spent[0] && MarshintineShrines.blessed(MarshintineShrines.EILID) && Math.abs(MarshintineShrines.blessLeft() - 90f) < 0.01 && m1.contains("EILID"), "a Copper Coin to Eilid: 90 seconds of her blessing");
        check(Math.abs(MarshintineShrines.hungerScale() - 0.5f) < 1e-6, "Eilid halves hunger");
        MarshintineShrines.offer(MarshintineShrines.EILID, 473, spent);
        check(Math.abs(MarshintineShrines.blessLeft() - 330f) < 0.01, "a second offering to the same god adds time");
        MarshintineShrines.offer(MarshintineShrines.GORMAL, 471, spent);
        check(MarshintineShrines.blessed(MarshintineShrines.GORMAL) && !MarshintineShrines.blessed(MarshintineShrines.EILID) && Math.abs(MarshintineShrines.blessLeft() - 45f) < 0.01, "another god's blessing replaces it");
        check(MarshintineShrines.miningScale() == 1.5f && MarshintineShrines.damageScale() == 1f, "Gormal speeds digging");
        for (int i = 0; i < 20; i++) MarshintineShrines.offer(MarshintineShrines.GORMAL, 475, spent);
        check(MarshintineShrines.blessLeft() == MarshintineShrines.MAX_BLESSING, "a blessing tops out at an hour");
        MarshintineShrines.reset();
        MarshintineShrines.offer(MarshintineShrines.SITH, 471, spent);
        int mended = 0; for (int i = 0; i < 100; i++) mended += MarshintineShrines.tick(0.1f);
        check(mended == 2, "Sith mends a point every 4 seconds (" + mended + " in 10 s)");
        for (int i = 0; i < 400; i++) MarshintineShrines.tick(0.1f);
        check(MarshintineShrines.blessGod() == -1 && MarshintineShrines.hudLine() == null, "the blessing runs out");
        MarshintineShrines.offer(MarshintineShrines.FEARGHAL, 472, spent);
        check(MarshintineShrines.damageScale() == 1.5f && MarshintineShrines.hudLine().startsWith("BLESSING OF FEARGHAL"), "Fearghal: harder blows, shown on screen");
        MarshintineShrines.reset(); MarshintineShrines.offer(MarshintineShrines.DAIRE, 472, spent);
        boolean daire = MarshintineShrines.speedScale() > 1f;
        MarshintineShrines.reset(); MarshintineShrines.offer(MarshintineShrines.BRIGH, 472, spent);
        check(daire && MarshintineShrines.growthScale() == 2.0, "Daire quickens your feet, Brigh your crops");

        // ---- offence ----
        String w = MarshintineShrines.desecrate();
        check(MarshintineShrines.cursed() && MarshintineShrines.blessGod() == -1 && w.contains("OFFENDED"), "breaking a shrine offends the gods and ends any blessing");
        check(MarshintineShrines.hungerScale() > 1f && MarshintineShrines.miningScale() < 1f && MarshintineShrines.hudLine().startsWith("THE GODS ARE ANGRY"), "their anger: hungrier, slower digging");
        MarshintineShrines.offer(MarshintineShrines.AODH, 472, spent);
        check(!spent[0] && MarshintineShrines.cursed(), "a copper will not atone");
        String m2 = MarshintineShrines.offer(MarshintineShrines.AODH, 473, spent);
        check(spent[0] && !MarshintineShrines.cursed() && m2.contains("FORGIVE"), "silver atones");
        MarshintineShrines.desecrate();
        for (int i = 0; i < 6100; i++) MarshintineShrines.tick(0.1f);
        check(!MarshintineShrines.cursed(), "their anger fades after ten minutes");

        // ---- saving ----
        MarshintineShrines.reset(); MarshintineShrines.offer(MarshintineShrines.LUTH, 474, spent);
        Path dir = Files.createTempDirectory("v0175");
        var wd = new MarshintinePlayerData.World(); wd.favour = MarshintineShrines.save();
        MarshintinePlayerData.writeWorld(dir, wd);
        MarshintineShrines.reset();
        var back = MarshintinePlayerData.readWorld(dir);
        MarshintineShrines.load(back == null ? null : back.favour);
        check(MarshintineShrines.blessed(MarshintineShrines.LUTH) && Math.abs(MarshintineShrines.blessLeft() - 600f) < 0.01, "a blessing is saved with the realm");
        MarshintineShrines.load(new float[]{42, Float.NaN, 99999f});
        check(MarshintineShrines.blessGod() == -1 && MarshintineShrines.curseLeft() == MarshintineShrines.CURSE_SECONDS, "a damaged save is clamped");
        MarshintineShrines.reset();

        // ---- the handbook ----
        int hb = -1;
        for (int i = 1; i <= MarshintineBooks.journalCount(); i++) if (MarshintineBooks.prewritten(i).title.equals("A Traveler's Handbook")) hb = i;
        var book = hb > 0 ? MarshintineBooks.prewritten(hb) : null;
        check(book != null && "Lady A".equals(book.author) && book.pages.size() >= 8, "Lady A's Traveler's Handbook is one of the found books");
        boolean fits = true, neon = false;
        if (book != null) for (String p : book.pages) { fits &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; neon |= p.toLowerCase().contains("neon"); }
        check(fits && !neon && book.pages.get(book.pages.size() - 1).contains("Lady A"), "its pages fit, it is signed, and there is no Neon");
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount() && "classic".equals(MarshintineBooks.FAMILY[hb - 1]), "it turns up in ordinary chests");

        // ---- the game hooks ----
        String app = Files.readString(root.resolve("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String in = Files.readString(root.resolve("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(in.contains("app.shrineRightClick()") && app.contains("boolean shrineRightClick()"), "using a bowl makes an offering");
        check(app.contains("MarshintineShrines.desecrate()") && app.contains("!creative && (tid & 0xFF) == MarshintineStates114.STONE_HOST && MarshintineShrines.isShrine(lastBrokenMeta)"), "breaking a shrine in Survival offends the gods");
        check(app.contains("MarshintineShrines.blessed(MarshintineShrines.AODH)") && app.contains("MarshintineShrines.blessed(MarshintineShrines.CAOL)")
                && app.contains("MarshintineShrines.blessed(MarshintineShrines.LUTH)") && app.contains("MarshintineShrines.blessed(MarshintineShrines.MORAG)")
                && app.contains("MarshintineShrines.speedScale()") && app.contains("MarshintineShrines.damageScale()") && app.contains("MarshintineShrines.miningScale()")
                && app.contains("MarshintineShrines.tick(dt)"), "all ten blessings reach the game");

        System.out.println(fails == 0 ? "ALL V0175 CHECKS PASSED (" + n + ")" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
