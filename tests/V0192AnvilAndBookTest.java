package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.92 The Anvil and the Book: experience, enchantments, enchanted books, the anvil and repair shards. */
public class V0192AnvilAndBookTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static Map<Integer, Integer> set(int... kv) { Map<Integer, Integer> m = new LinkedHashMap<>(); for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]); return m; }

    public static void main(String[] a) throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("ench").resolve("realms.txt"));
        MarshintineToolWear.menu = m; boolean[] free = {false}; MarshintineToolWear.exempt = () -> free[0];
        MarshintineToolWear.say = s -> { }; MarshintineToolWear.breakFx = () -> { };
        MarshintineEnchants.resetRealm(); MarshintineExperience.reset();
        final int E = MarshintineEnchants.BOOK, SWORD = 111, PICK = 15, IRON_SWORD = 111;
        Random rng = new Random(9);

        // ---- the enchantments ----
        check(MarshintineEnchants.ALL.length >= 18, MarshintineEnchants.ALL.length + " enchantments");
        boolean idsInOrder = true; for (int i = 0; i < MarshintineEnchants.ALL.length; i++) idsInOrder &= MarshintineEnchants.ALL[i].id() == i;
        check(idsInOrder, "their saved ids run 0.. in order");
        check(MarshintineEnchants.get(MarshintineEnchants.UNBREAKING).name().equals("UNBREAKING") && MarshintineEnchants.get(MarshintineEnchants.MENDING).maxLevel() == 1, "Unbreaking (I-III) and Mending (I) are there");

        // ---- the set table ----
        int t1 = MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 3, MarshintineEnchants.UNBREAKING, 2));
        int t2 = MarshintineEnchants.withSet(0, set(MarshintineEnchants.UNBREAKING, 2, MarshintineEnchants.SHARPNESS, 3));
        check(t1 == t2 && t1 > 0, "the same set always gets the same number, whatever the order");
        check(MarshintineEnchants.level(t1, MarshintineEnchants.SHARPNESS) == 3 && MarshintineEnchants.level(t1, MarshintineEnchants.LOOTING) == 0, "levels read back");
        check(MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 9)) == MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 7)), "levels cap at the top level (VII, past the altar, since v0.1.107)");
        int worn = MarshintineToolWear.withWear(t1, 40);
        check(MarshintineEnchants.level(worn, MarshintineEnchants.SHARPNESS) == 3 && MarshintineToolWear.wear(worn) == 40, "wear and enchantments share the tag without touching");
        check(t1 > 0 && worn > 0, "tags stay positive");
        int[] saved = MarshintineEnchants.save();
        MarshintineEnchants.resetRealm();
        check(!MarshintineEnchants.any(t1), "a fresh realm knows no sets");
        MarshintineEnchants.load(saved);
        check(MarshintineEnchants.level(t1, MarshintineEnchants.UNBREAKING) == 2 && MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 3, MarshintineEnchants.UNBREAKING, 2)) == t1, "the table saves and loads with every number where it was");
        check(MarshintineEnchants.describe(t1).equals("UNBREAKING II, SHARPNESS III"), "described as \"" + MarshintineEnchants.describe(t1) + "\"");

        // ---- what goes where ----
        int boots = -1, helmet = -1, chest = -1;
        for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { int s = MarshintineCombatGear.slotOf(id); if (s == 3 && boots < 0) boots = id; if (s == 0 && helmet < 0) helmet = id; if (s == 1 && chest < 0) chest = id; }
        check(MarshintineEnchants.fits(MarshintineEnchants.SHARPNESS, SWORD) && !MarshintineEnchants.fits(MarshintineEnchants.SHARPNESS, PICK), "Sharpness goes on a sword, not a pickaxe");
        check(MarshintineEnchants.fits(MarshintineEnchants.EFFICIENCY, PICK) && MarshintineEnchants.fits(MarshintineEnchants.FORTUNE, PICK) && !MarshintineEnchants.fits(MarshintineEnchants.LOOTING, PICK), "Efficiency and Fortune go on a pickaxe, Looting doesn't");
        check(boots > 0 && MarshintineEnchants.fits(MarshintineEnchants.FEATHER_FALLING, boots) && !MarshintineEnchants.fits(MarshintineEnchants.FEATHER_FALLING, chest), "Feather Falling only on boots");
        check(helmet > 0 && MarshintineEnchants.fits(MarshintineEnchants.TIDEBREATH, helmet) && MarshintineEnchants.fits(MarshintineEnchants.PROTECTION, chest), "Tidebreath on helmets, Protection on any armour");
        check(MarshintineEnchants.fits(MarshintineEnchants.MENDING, PICK) && !MarshintineEnchants.fits(MarshintineEnchants.MENDING, chest), "Mending goes on things that wear");
        check(MarshintineEnchants.fits(MarshintineEnchants.UPDRAFT, MarshintineStratosphere.HIGHLAND_GLIDER) && MarshintineEnchants.fits(MarshintineEnchants.POWER, 74), "Updraft on the glider, Power on the longbow");
        check(MarshintineEnchants.enchantable(chest) && BetaMenuSystem.keepsTag(chest) && BetaMenuSystem.keepsTag(E), "armour and books keep their tags when they move");
        check(!MarshintineEnchants.enchantable(1) && !MarshintineEnchants.enchantable(12), "blocks and sticks take nothing");

        // ---- joining ----
        var j = MarshintineEnchants.join(SWORD, set(MarshintineEnchants.SHARPNESS, 2), set(MarshintineEnchants.SHARPNESS, 2));
        check(j.result().get(MarshintineEnchants.SHARPNESS) == 3 && j.cost() == 3, "two Sharpness IIs make a III, for 3 levels");
        j = MarshintineEnchants.join(SWORD, set(MarshintineEnchants.SHARPNESS, 4), set(MarshintineEnchants.SHARPNESS, 2));
        check(j.result().get(MarshintineEnchants.SHARPNESS) == 4 && j.cost() == 0, "a lower level adds nothing");
        j = MarshintineEnchants.join(SWORD, set(MarshintineEnchants.SHARPNESS, 1), set(MarshintineEnchants.VOIDBANE, 3));
        check(!j.result().containsKey(MarshintineEnchants.VOIDBANE) && j.skipped() == 1, "Sharpness and Voidbane don't share a blade");
        j = MarshintineEnchants.join(PICK, set(), set(MarshintineEnchants.SILK_TOUCH, 1, MarshintineEnchants.FORTUNE, 2));
        check(j.result().size() == 1, "Silk Touch and Fortune never sit together");
        j = MarshintineEnchants.join(PICK, set(), set(MarshintineEnchants.LOOTING, 2, MarshintineEnchants.EFFICIENCY, 3));
        check(j.result().size() == 1 && j.result().containsKey(MarshintineEnchants.EFFICIENCY) && j.skipped() == 1, "what doesn't fit the tool is left behind");

        // ---- experience ----
        MarshintineExperience.reset();
        check(MarshintineExperience.toNext(0) == 12 && MarshintineExperience.toNext(10) == 52, "each level takes a little longer");
        int up = MarshintineExperience.add(12 + 16 + 5);
        check(up == 2 && MarshintineExperience.level == 2 && MarshintineExperience.points == 5, "33 points make level 2 and 5 over");
        check(!MarshintineExperience.spend(3) && MarshintineExperience.level == 2, "can't spend levels you don't have");
        check(MarshintineExperience.spend(2) && MarshintineExperience.level == 0, "spending takes them");
        MarshintineExperience.level = 21; MarshintineExperience.died();
        check(MarshintineExperience.level == 10 && MarshintineExperience.points == 0, "dying keeps half your levels");
        MarshintineExperience.load(new int[]{7, 3});
        check(Arrays.equals(MarshintineExperience.save(), new int[]{7, 3}), "levels save and load");
        check(MarshintineExperience.forMob(MarshintineVoidRifts.WARDEN, false) > MarshintineExperience.forMob(MarshintineHostiles.FIRST, false) && MarshintineExperience.forMob(MarshintineHostiles.FIRST, true) == 0, "bosses give most, babies nothing");
        check(MarshintineExperience.forBlock(1, 0, false) == 0 && MarshintineExperience.forBlock(MarshintineGameApp.COBALT_ORE, 0, true) > 0, "ores give experience, dirt doesn't");
        MarshintineExperience.ORBS.clear();
        MarshintineExperience.drop(3, 80, 0, 25, rng);
        int total = 0; for (double[] o : MarshintineExperience.ORBS) total += (int) o[3];
        check(total == 25 && MarshintineExperience.ORBS.size() < 25, "a drop of 25 splits into a few motes");
        int got = 0; for (int i = 0; i < 200; i++) got += MarshintineExperience.tick(0.05f, 0, 80, 0);
        check(got == 25 && MarshintineExperience.ORBS.isEmpty(), "the motes drift to a player 3 blocks away and are gathered");

        // ---- mending and unbreaking ----
        for (int s = 0; s < 36; s++) { m.invIds[s] = 0; m.invCounts[s] = 0; m.invTags[s] = 0; }
        int mend = MarshintineEnchants.withSet(0, set(MarshintineEnchants.MENDING, 1));
        m.invIds[2] = PICK; m.invCounts[2] = 1; m.invTags[2] = MarshintineToolWear.withWear(mend, 30);
        m.invIds[5] = PICK; m.invCounts[5] = 1; m.invTags[5] = MarshintineToolWear.withWear(mend, 10);
        int leftover = MarshintineExperience.mend(m, 5, 12);
        check(MarshintineToolWear.wear(m.invTags[5]) == 0 && MarshintineToolWear.wear(m.invTags[2]) == 16 && leftover == 0, "Mending mends the held tool first, then the hotbar, two uses a point");
        m.invTags[2] = mend; m.invTags[5] = mend;
        check(MarshintineExperience.mend(m, 5, 10) == 10, "with nothing to mend it all goes to levels");
        int ub = MarshintineEnchants.withSet(0, set(MarshintineEnchants.UNBREAKING, 3));
        m.invIds[0] = 518; m.invCounts[0] = 1; m.invTags[0] = ub;
        for (int i = 0; i < 1000; i++) MarshintineToolWear.use(0, 1);
        int spent = MarshintineToolWear.wear(m.invTags[0]);
        check(spent > 150 && spent < 400 && MarshintineEnchants.level(m.invTags[0], MarshintineEnchants.UNBREAKING) == 3, "Unbreaking III spends about a quarter of the uses (" + spent + " of 1000)");

        // ---- effects ----
        check(MarshintineEnchants.extraDamage(MarshintineEnchants.withSet(0, set(MarshintineEnchants.VOIDBANE, 4)), 33, false) == 10f && MarshintineEnchants.extraDamage(MarshintineEnchants.withSet(0, set(MarshintineEnchants.VOIDBANE, 4)), 1, false) == 0f, "Voidbane bites the void's creatures only");
        check(MarshintineEnchants.extraDamage(MarshintineEnchants.withSet(0, set(MarshintineEnchants.VOIDBANE, 1)), 1, true) == 2.5f, "and anything met in the Hollow");
        int prot4 = MarshintineEnchants.withSet(0, set(MarshintineEnchants.PROTECTION, 4));
        check(Math.abs(MarshintineEnchants.protectionScale(new int[]{prot4, prot4, prot4, prot4}) - 0.4f) < 1e-4 && MarshintineEnchants.protectionScale(new int[4]) == 1f, "Protection IV on all four takes off 60%, the most it can");
        int fr = 0; for (int i = 0; i < 400; i++) fr = Math.max(fr, MarshintineEnchants.fortuneRoll(3, rng));
        check(fr == 4 && MarshintineEnchants.fortuneRoll(0, rng) == 1, "Fortune III can quadruple an ore");
        int glass = MarshintineGameApp.GRASS;
        check(MarshintineEnchants.silkDrop(glass) == glass || MarshintineBlockData.dropId(glass) == glass, "Silk Touch takes grass whole");
        check(MarshintineEnchants.silkDrop(MarshintineStates114.STONE_HOST) == 0, "but not a stone host (its look is in its meta)");

        // ---- books ----
        boolean ok = true; int[] count = new int[3];
        for (int t = 0; t < 3; t++) for (int i = 0; i < 200; i++) {
            Map<Integer, Integer> b = MarshintineEnchants.rollBook(t, rng);
            ok &= !b.isEmpty() && b.size() <= MarshintineEnchants.TIERS[t][2];
            for (int x : b.keySet()) for (int y : b.keySet()) ok &= x == y || !MarshintineEnchants.conflict(x, y);
            for (var e : b.entrySet()) ok &= e.getValue() >= 1 && e.getValue() <= MarshintineEnchants.get(e.getKey()).maxLevel();
            count[t] += b.size();
        }
        check(ok, "every bound book is sound: no clashes, levels in range, the right number");
        check(count[2] > count[1] && count[1] > count[0], "brighter tiers hold more");
        // the altar
        for (int s = 0; s < 3; s++) { m.enchantSlots[s] = 0; m.enchantCounts[s] = 0; }
        m.enchantSlots[0] = 144; m.enchantCounts[0] = 2; m.enchantSlots[2] = 185; m.enchantCounts[2] = 5;
        MarshintineExperience.reset(); MarshintineExperience.add(400);
        int lv = MarshintineExperience.level;
        check(m.bindingBook() && m.canBind(0) && m.canBind(1), "a book on the altar's base offers binding");
        m.cursorId = 0; m.cursorTag = 0;
        check(m.bind(1) && m.cursorId == E && MarshintineEnchants.any(m.cursorTag), "binding hands over an enchanted book");
        check(MarshintineExperience.level == lv - MarshintineEnchants.TIERS[1][0] && m.enchantCounts[0] == 1 && m.enchantCounts[2] == 3, "and spends the levels, a book and the dust");
        MarshintineExperience.reset();
        check(!m.canBind(0), "no levels, no binding");
        free[0] = true; check(m.canBind(2), "creative binds for nothing"); free[0] = false;

        // ---- the anvil ----
        MarshintineExperience.reset(); MarshintineExperience.add(5000);
        int broken = MarshintineToolWear.withWear(0, MarshintineToolWear.max(IRON_SWORD));
        var w = MarshintineAnvil.work(IRON_SWORD, 1, broken, MarshintineAnvil.REPAIR_SHARD, 9, 0);
        check(w != null && w.takeRight() == 4 && w.cost() == 4 && MarshintineToolWear.wear(w.tag()) == 0, "four shards mend a broken sword whole, a level each (" + (w == null ? "-" : w.takeRight() + " shards") + ")");
        w = MarshintineAnvil.work(IRON_SWORD, 1, broken, MarshintineAnvil.REPAIR_SHARD, 1, 0);
        check(w != null && MarshintineToolWear.left(IRON_SWORD, w.tag()) > 0 && !MarshintineToolWear.isBroken(IRON_SWORD, w.tag()), "one shard brings a broken tool back to use");
        check(MarshintineAnvil.work(IRON_SWORD, 1, 0, MarshintineAnvil.REPAIR_SHARD, 3, 0) == null, "shards do nothing for a new tool");
        int book = MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 3, MarshintineEnchants.LOOTING, 2));
        int keepWear = MarshintineToolWear.withWear(0, 50);
        w = MarshintineAnvil.work(IRON_SWORD, 1, keepWear, E, 1, book);
        check(w != null && w.id() == IRON_SWORD && MarshintineEnchants.level(w.tag(), MarshintineEnchants.SHARPNESS) == 3 && MarshintineEnchants.level(w.tag(), MarshintineEnchants.LOOTING) == 2, "a book puts its enchantments on a sword");
        check(w != null && MarshintineToolWear.wear(w.tag()) == 50 && w.cost() == 3 + 6, "keeping its wear, for the levels they add up to (" + (w == null ? -1 : w.cost()) + ")");
        w = MarshintineAnvil.work(PICK, 1, 0, E, 1, book);
        check(w != null && w.id() == 0 && w.note().contains("FITS"), "a sword's book won't go on a pickaxe");
        int b2 = MarshintineEnchants.withSet(0, set(MarshintineEnchants.UNBREAKING, 3));
        w = MarshintineAnvil.work(E, 1, book, E, 1, b2);
        check(w != null && w.id() == E && MarshintineEnchants.of(w.tag()).size() == 3 && w.cost() == 3, "two books make one for half the cost (" + (w == null ? -1 : w.cost()) + ")");
        int s1 = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 2)), 200), s2 = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 2)), 200);
        w = MarshintineAnvil.work(IRON_SWORD, 1, s1, IRON_SWORD, 1, s2);
        check(w != null && MarshintineEnchants.level(w.tag(), MarshintineEnchants.SHARPNESS) == 3 && MarshintineToolWear.left(IRON_SWORD, w.tag()) == 51 + 51 + 30, "two swords make one, uses and enchantments joined");
        int big = MarshintineEnchants.withSet(0, set(MarshintineEnchants.MENDING, 1, MarshintineEnchants.UNBREAKING, 3, MarshintineEnchants.LOOTING, 3, MarshintineEnchants.HEARTDRINKER, 2, MarshintineEnchants.FIRE_ASPECT, 2));
        w = MarshintineAnvil.work(IRON_SWORD, 1, 0, E, 1, big);
        check(w != null && w.tooCostly() && !MarshintineAnvil.canPay(w), "too much at once is too costly (" + (w == null ? -1 : w.cost()) + " levels)");
        // the anvil screen
        for (int s = 0; s < 2; s++) { m.anvilIds[s] = 0; m.anvilCounts[s] = 0; m.anvilTags[s] = 0; }
        m.anvilIds[0] = IRON_SWORD; m.anvilCounts[0] = 1; m.anvilTags[0] = broken;
        m.anvilIds[1] = MarshintineAnvil.REPAIR_SHARD; m.anvilCounts[1] = 10;
        MarshintineExperience.reset(); MarshintineExperience.add(200); int before = MarshintineExperience.level;
        m.cursorId = 0;
        check(m.takeAnvil() && m.cursorId == IRON_SWORD && MarshintineToolWear.wear(m.cursorTag) == 0, "taking the work puts the mended sword on the cursor");
        check(m.anvilIds[0] == 0 && m.anvilCounts[1] == 6 && MarshintineExperience.level == before - 4, "the sword and four shards are used, and four levels paid");
        m.cursorId = 0;
        MarshintineExperience.reset();
        m.anvilIds[0] = IRON_SWORD; m.anvilCounts[0] = 1; m.anvilTags[0] = broken;
        check(!m.takeAnvil() && m.anvilIds[0] == IRON_SWORD, "without the levels nothing is taken");
        check(m.tagsOf(m.anvilIds) == m.anvilTags && m.tagsOf(m.enchantSlots) == m.enchantTags, "anvil and altar slots keep tags");

        // ---- recipes ----
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int[] shard = (int[]) mbr.invoke(null, (Object) new int[]{85, 0, 0, 3, 0, 0, 0, 0, 0});
        check(shard != null && shard[0] == MarshintineAnvil.REPAIR_SHARD && shard[1] == 2, "a cobalt ingot over slate makes two repair shards");
        int[] anvil = (int[]) mbr.invoke(null, (Object) new int[]{85, 85, 85, 0, 85, 0, 3, 3, 3});
        check(anvil != null && anvil[0] == MarshintineAnvil.ANVIL, "four ingots and three slate make an anvil");
        check(MarshintineItemRegistry.get(MarshintineAnvil.ANVIL).placeableBlockId == MarshintineStates114.STONE_HOST && MarshintineAnvil.dropFor(MarshintineAnvil.S_ANVIL) == MarshintineAnvil.ANVIL, "the anvil places as Smooth Stone state 89 and drops itself");
        check(MarshintineAtlasExt2.icon16(MarshintineAnvil.ANVIL) != null && MarshintineAtlasExt2.icon16(E) != null && MarshintineAtlasExt2.icon16(MarshintineAnvil.REPAIR_SHARD) != null, "all three have icons");
        check(MarshintineItemRegistry.get(E).maxStack == 1 && MarshintineItemRegistry.LAST_EXTRA >= 525, "items 523..525");

        // ---- saves ----
        Path dir = Files.createTempDirectory("ench_save");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.xp = new int[]{13, 7}; p.armorTags[3] = prot4; p.invIds[0] = IRON_SWORD; p.invCounts[0] = 1; p.invTags[0] = t1;
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player q = MarshintinePlayerData.readPlayer(dir);
        check(q != null && q.xp != null && q.xp[0] == 13 && q.xp[1] == 7 && q.armorTags[3] == prot4 && q.invTags[0] == t1, "player.dat keeps levels, armour enchantments and item tags");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World(); wd.ench = MarshintineEnchants.save();
        MarshintinePlayerData.writeWorld(dir, wd);
        MarshintinePlayerData.World wr = MarshintinePlayerData.readWorld(dir);
        check(wr != null && Arrays.equals(wr.ench, wd.ench), "world.dat keeps the set table (ENCH)");
        check(MarshintinePlayerData.VERSION == 3, "the save version is unchanged");

        // ---- source hooks ----
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String lc = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        String in = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(g.contains("MarshintineExperience.drop(targetBlock[0] + 0.5") && g.contains("MarshintineExperience.drop(m.x, m.y, m.z, mxp, worldRng)"), "ores and creatures drop experience");
        check(g.contains("gainXp(got)") && g.contains("MarshintineExperience.mend(menu, selectedSlot, amount)"), "motes are gathered, Mending first");
        check(g.contains("MarshintineEnchants.extraDamage(") && g.contains("MarshintineEnchants.protectionScale(menu.armorTags)") && g.contains("MarshintineEnchants.SILK_TOUCH") && g.contains("MarshintineEnchants.emberSmelt("), "the enchantments act on blows, armour and drops");
        check(g.contains("MarshintineExperience.died();") && lc.contains("MarshintineEnchants.load(w.ench)") && lc.contains("MarshintineExperience.load(p.xp)"), "death and saves are wired");
        check(in.contains("Screen.ANVIL_UI; app.cursorLocked = false") && in.contains("sc == BetaMenuSystem.Screen.ANVIL_UI"), "the anvil opens on right-click and closes with the others");
        check(g.contains("damageMob(am, 4f + 1.5f * (float)"), "arrows hit creatures now");

        System.out.println(fails == 0 ? "ALL " + n + " ANVIL AND BOOK CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
