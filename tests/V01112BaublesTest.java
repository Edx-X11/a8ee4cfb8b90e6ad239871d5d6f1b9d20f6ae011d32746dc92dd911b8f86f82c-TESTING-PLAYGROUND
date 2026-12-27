package xyz.etworks.marshintine;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.112 Baubles: the eight accessory slots, heart canisters, packs on the back, their effects, recipes, loot and saving. */
public class V01112BaublesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        // ---- items, icons, the atlas
        boolean named = true, icons = true; Set<Integer> art = new HashSet<>();
        for (int id = MarshintineBaubles.FIRST_ITEM; id <= MarshintineBaubles.LAST_ITEM; id++) {
            var d = MarshintineItemRegistry.get(id); named &= d != null;
            int[] ic = MarshintineItemIcons.icon16(id); icons &= ic != null; if (ic != null) art.add(Arrays.hashCode(ic));
        }
        check(named && MarshintineItemRegistry.LAST_EXTRA >= 595 && MarshintineBaubles.LAST_ITEM - MarshintineBaubles.FIRST_ITEM == 24, "items 571..595: shards, canisters, packs and 22 baubles");
        check(icons && art.size() == 25, "each has its own icon (" + art.size() + " distinct)");
        check(MarshintineAtlasMap.ROWS >= 48 /* v0.1.171 raised it to 64 */ && MarshintineAtlasMap.EXT_MAX >= 595 && MarshintineAtlasMap.itemSlot(595)[1] == 32 && MarshintineAtlasMap.itemSlot(584)[1] == 31, "the item sheet grew to 48 rows; 595 sits in row 32");
        int[] ext = MarshintineAtlasExt.extendItems(new int[512 * 512], 512, 512);
        check(ext.length == 512 * 512 * (MarshintineAtlasMap.ROWS / 16), "the extended sheet is ROWS / 16 times the file's height (three in v0.1.112, four since v0.1.171)");
        { int[] s = MarshintineAtlasMap.itemSlot(MarshintineBaubles.CIRCLET); int cell = 32, x0 = s[0] * cell, y0 = s[1] * cell, lit = 0;
          for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) if ((ext[(y0 + y) * 512 + x0 + x] >>> 24) != 0) lit++;
          check(lit > 60, "the Circlet's icon is painted in its new cell (" + lit + " pixels)"); }
        String ids = Files.readString(Path.of("IDS.md")), items = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int i = 571; i <= 595; i++) listed &= ids.contains("| " + i + " |") && items.contains("id: " + i + ",");
        check(listed, "IDS.md and the items data list them all");
        int[] s595 = MarshintineAtlasMap.itemSlot(595);
        check(items.contains("id: 595, key: \"highland_circlet\", name: \"HIGHLAND CIRCLET\", icon: [" + s595[0] + ", " + s595[1] + "]"), "the data's icon cell matches the atlas map");

        // ---- slots
        int[] kinds = {MarshintineBaubles.AMULET, MarshintineBaubles.RING, MarshintineBaubles.RING, MarshintineBaubles.BELT, MarshintineBaubles.CHARM, MarshintineBaubles.CHARM, MarshintineBaubles.BACK, MarshintineBaubles.HEAD};
        check(Arrays.equals(kinds, MarshintineBaubles.SLOT_KIND), "slots: amulet, two rings, belt, two charms, back, head");
        boolean kindsOk = MarshintineBaubles.kindOf(577) == MarshintineBaubles.AMULET && MarshintineBaubles.kindOf(585) == MarshintineBaubles.RING && MarshintineBaubles.kindOf(587) == MarshintineBaubles.BELT
                && MarshintineBaubles.kindOf(593) == MarshintineBaubles.CHARM && MarshintineBaubles.kindOf(576) == MarshintineBaubles.BACK && MarshintineBaubles.kindOf(595) == MarshintineBaubles.HEAD
                && MarshintineBaubles.kindOf(571) < 0 && MarshintineBaubles.kindOf(572) < 0 && MarshintineBaubles.kindOf(1) < 0;
        check(kindsOk, "each bauble knows its slot; shards and canisters are not worn");
        check(MarshintineBaubles.fits(6, MarshintineEloyion.WINGS) && MarshintineBaubles.fits(4, MarshintineBaubles.ROSE_CHARM) && !MarshintineBaubles.fits(0, 581) && MarshintineBaubles.fits(2, 581), "the Wings go on the back, the Rose Gold Charm in a charm slot, rings only in ring slots");

        // ---- effects
        MarshintineBaubles.reset();
        check(MarshintineBaubles.bonusMaxHp() == 0 && MarshintineBaubles.hitScale() == 1f && MarshintineBaubles.digScale() == 1f && MarshintineBaubles.speedScale() == 1.0 && MarshintineBaubles.fall(9) == 9
                && MarshintineBaubles.airScale() == 1f && MarshintineBaubles.meleeBonus() == 0f && MarshintineBaubles.pullScale() == 1.0 && MarshintineBaubles.hungerScale() == 1f && MarshintineBaubles.xp(8) == 8
                && MarshintineBaubles.harvestBonus() == 0 && MarshintineBaubles.biteScale() == 1f && MarshintineBaubles.regen(100f, true) == 0, "with nothing worn, nothing changes");
        int[] worn = {577, 582, 582, 587, 589, 592, 576, 595};
        MarshintineBaubles.sync(worn, 3, 1);
        check(MarshintineBaubles.bonusMaxHp() == 3 * 2 + 4 + 4, "three Heartglass and one Eon canister and the Locket: +7 hearts (" + MarshintineBaubles.bonusMaxHp() + ")");
        check(Math.abs(MarshintineBaubles.digScale() - 1.4f) < 1e-5 && MarshintineBaubles.count(582) == 2, "two Miner's Bands dig 40% faster");
        check(MarshintineBaubles.fall(10) == 5 && Math.abs(MarshintineBaubles.hitScale() - 0.9f) < 1e-5 && MarshintineBaubles.hungerScale() == 0.7f, "the Feather Charm halves falls, the Rowan Charm softens blows, the Drover's Belt slows hunger");
        int mended = 0; for (int t = 0; t < 80; t++) mended += MarshintineBaubles.regen(0.1f, true);
        check(mended == 1 && MarshintineBaubles.regen(0.1f, false) == 0, "the Circlet mends one in eight seconds, and only when hurt");
        MarshintineBaubles.sync(new int[]{580, 583, 583, 586, 593, 591, MarshintineEloyion.WINGS, 594}, 0, 0);
        check(MarshintineBaubles.burn(5, new Random(1)) == 0 && Math.abs(MarshintineBaubles.hitScale() - 0.88f) < 1e-5 && MarshintineBaubles.pullScale() == 3.0 && MarshintineBaubles.meleeBonus() == 1f
                && MarshintineBaubles.jumpScale() > 1.0 && MarshintineBaubles.biteScale() > 1.5f, "two Ember Rings stop burning; Warding, Forager, Wolf-fang, Hare and the Fisher's Cap all work");
        check(MarshintineEloyion.wingsOn(new int[4]) && MarshintineEloyion.mayFly(false, false, new int[4]), "the Eloyion Wings fly from the back slot too");
        MarshintineBaubles.sync(new int[]{579, 581, 584, 0, 590, 0, 0, 0}, 0, 0);
        check(MarshintineBaubles.xp(8) == 10 && Math.abs(MarshintineBaubles.speedScale() - 1.1) < 1e-9 && MarshintineBaubles.airScale() == 2f, "the Seeker's Amulet, the Stag's Ring and the Loch Ring");
        int extra = 0; Random lr = new Random(3); for (int i = 0; i < 4000; i++) extra += MarshintineBaubles.extraLootRolls(lr);
        check(extra > 480 && extra < 720, "the Luckpenny gives about 15% more loot rolls (" + extra + "/4000)");
        MarshintineBaubles.sync(new int[]{578, 0, 0, 0, 0, 0, 0, 0}, 0, 0);
        check(Math.abs(MarshintineEloyion.doubleChance(new int[4]) - 0.25) < 1e-9 && MarshintineEloyion.doubleChance(new int[]{566, 567, 568, 569}) == 1.0, "the Amulet of the Furrow adds a quarter to the double harvest (capped at certain)");
        MarshintineBaubles.reset();
        check(!MarshintineEloyion.wingsOn(new int[4]) && MarshintineEloyion.doubleChance(new int[4]) == 0, "and with it off, the old rules stand");

        // ---- canisters and shards
        check(Arrays.equals(MarshintineBaubles.useCanister(572, 0, 0), new int[]{1, 0}) && MarshintineBaubles.useCanister(572, 10, 0) == null && Arrays.equals(MarshintineBaubles.useCanister(573, 10, 4), new int[]{10, 5}) && MarshintineBaubles.useCanister(573, 0, 5) == null && MarshintineBaubles.useCanister(571, 0, 0) == null,
                "canisters: ten Heartglass and five Eon at most");
        Random sr = new Random(7); int got = 0; for (int i = 0; i < 10000; i++) got += MarshintineBaubles.shards(MarshintineHostiles.FIRST, false, sr);
        int boss = MarshintineBaubles.shards(MarshintineBosses.COLOSSUS, false, sr);
        check(got > 220 && got < 380 && boss >= 2 && boss <= 4 && MarshintineBaubles.shards(MarshintinePassiveMobs.CHICKEN, false, sr) == 0 && MarshintineBaubles.shards(MarshintineHostiles.FIRST, true, sr) == 0,
                "Heart Shards: about 3% of monsters (" + got + "/10000), 2..4 from a boss, none from animals");

        // ---- packs
        check(MarshintineBaubles.capacity(false, 0) == 0 && MarshintineBaubles.capacity(true, 0) == 18 && MarshintineBaubles.capacity(false, 574) == 18 && MarshintineBaubles.capacity(true, 575) == 27 && MarshintineBaubles.capacity(false, 576) == 36,
                "the old backpack opens 18; a Satchel 18, a Rucksack 27, a Delver's Pack 36");
        int[] back = new int[18], pack = new int[18];
        check(MarshintineBaubles.mayChangeBack(false, 576, 0, back, pack), "an empty pack comes off");
        pack[12] = 3;   // slot 30: past a Rucksack's 27
        check(!MarshintineBaubles.mayChangeBack(false, 576, 575, back, pack) && !MarshintineBaubles.mayChangeBack(true, 576, 0, back, pack), "a pack holding things past the new size stays on");
        pack[12] = 0; back[3] = 1;
        check(MarshintineBaubles.mayChangeBack(true, 574, 0, back, pack) && !MarshintineBaubles.mayChangeBack(false, 574, 0, back, pack), "the first 18 are the old backpack's: they may stay when it is carried");

        // ---- recipes, through the real crafting grid
        Method mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        List<String> bad = new ArrayList<>(); Set<Integer> made = new HashSet<>();
        for (int[] ex : MarshintineBaubles.examples()) {
            int[] g = Arrays.copyOfRange(ex, 1, 10);
            int[] o = (int[]) mbr.invoke(null, (Object) g);
            if (o == null || o[0] != ex[0]) bad.add(ex[0] + "->" + (o == null ? "null" : o[0])); else made.add(ex[0]);
            if (ex[0] >= MarshintineBaubles.FEATHER_CHARM && ex[0] <= MarshintineBaubles.WOLF_FANG) {   // a charm placed in the left column still crafts
                int[] left = {g[1], 0, 0, g[4], 0, 0, g[7], 0, 0}; int[] ol = (int[]) mbr.invoke(null, (Object) left);
                if (ol == null || ol[0] != ex[0]) bad.add(ex[0] + " (left column)");
            }
        }
        check(bad.isEmpty() && made.size() == 24, "every bauble, pack and canister crafts in the table (" + made.size() + ")" + (bad.isEmpty() ? "" : " " + bad));
        int[] notRing = {0, 85, 0, 85, 86, 85, 0, 85, 1};
        check(MarshintineBaubles.recipe(notRing, 3, 3) == null, "a ring's plus with a stray corner is not a ring");

        // ---- the menu: slots, clicks, packs
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("baub"));
        m.screen = BetaMenuSystem.Screen.INVENTORY;
        m.cursorId = 581; m.cursorCount = 1; m.clickBauble(0);
        check(m.baubleIds[0] == 0 && m.cursorId == 581, "a ring won't go in the amulet slot");
        m.clickBauble(1);
        check(m.baubleIds[1] == 581 && m.cursorId == 0, "it goes in a ring slot");
        m.cursorId = 576; m.cursorCount = 1; m.clickBauble(6);
        check(m.baubleIds[6] == 576 && m.backpackCapacity() == 36, "a Delver's Pack on the back opens 36 backpack slots");
        m.packIds[10] = 1; m.packCounts[10] = 5; m.clickBauble(6);
        check(m.baubleIds[6] == 576 && m.cursorId == 0, "it won't come off while its own slots hold things");
        m.packIds[10] = 0; m.packCounts[10] = 0; m.clickBauble(6);
        check(m.baubleIds[6] == 0 && m.cursorId == 576 && m.backpackCapacity() == 0, "emptied, it comes off");
        m.cursorId = 0; m.cursorCount = 0;
        m.invIds[3] = 589; m.invCounts[3] = 1; m.shiftDown = true; m.tryShiftMoveInv(3); m.shiftDown = false;
        check(m.baubleIds[4] == 589 && m.invIds[3] == 0, "shift-click puts a charm on");
        m.clearAllItems();
        check(m.baubleIds[4] == 0 && m.heartCanisters == 0, "a cleared realm has no baubles");

        // ---- saving
        Path dir = Files.createTempDirectory("baubsave");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.x = 1; p.y = 80; p.z = 2; p.health = 30; p.hunger = 20;
        p.baubles[0] = 577; p.baubles[6] = 575; p.baubleTags[1] = 99; p.hearts = 4; p.eons = 2; p.packIds[3] = 1; p.packCounts[3] = 7; p.packTags[3] = 5;
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player q = MarshintinePlayerData.readPlayer(dir);
        check(q != null && q.baubles[0] == 577 && q.baubles[6] == 575 && q.baubleTags[1] == 99 && q.hearts == 4 && q.eons == 2 && q.packIds[3] == 1 && q.packCounts[3] == 7 && q.packTags[3] == 5,
                "player.dat keeps the baubles, canisters and the pack's slots");
        Path dir2 = Files.createTempDirectory("baubsave2");
        MarshintinePlayerData.Player plain = new MarshintinePlayerData.Player(); plain.y = 80; plain.health = 20; plain.hunger = 20;
        MarshintinePlayerData.writePlayer(dir2, plain);
        byte[] raw = Files.readAllBytes(MarshintinePlayerData.playerFile(dir2));
        boolean noTag = true; for (int i = 0; i + 3 < raw.length; i++) if (raw[i] == 'B' && raw[i + 1] == 'A' && raw[i + 2] == 'U' && raw[i + 3] == 'B') noTag = false;
        check(noTag && MarshintinePlayerData.VERSION == 3, "a player without baubles writes no BAUB tag (the format and VERSION are unchanged)");
        BetaMenuSystem m2 = new BetaMenuSystem(Files.createTempDirectory("baub2"));
        q.baubles[2] = 577;   // an amulet in a ring slot is refused on load
        MarshintineBaubles.fromPlayer(m2, q);
        check(m2.baubleIds[0] == 577 && m2.baubleIds[2] == 0 && m2.heartCanisters == 4 && MarshintineBaubles.bonusMaxHp() == 4 * 2 + 2 * 4 + 4, "loading puts them back (and refuses a bauble in the wrong slot)");
        MarshintineBaubles.reset();

        // ---- the hooks in the game
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String[] hooks = {"MarshintineBaubles.sync(menu.baubleIds", "+ MarshintineBaubles.bonusMaxHp()", "MarshintineBaubles.regen(dt", "MarshintineBaubles.fall(dmg)", "* MarshintineBaubles.digScale()",
                "spd *= MarshintineBaubles.speedScale()", "8.4 * MarshintineBaubles.jumpScale()", "* MarshintineBaubles.airScale()", "MarshintineBaubles.burn(", "* MarshintineBaubles.hitScale()",
                "1.8 * MarshintineBaubles.pullScale()", "+ MarshintineBaubles.meleeBonus()", "MarshintineBaubles.extraLootRolls(worldRng)", "MarshintineBaubles.shards(m.kind", "boolean useCanister()",
                "hIdx < hMax"};
        List<String> missing = new ArrayList<>(); for (String h : hooks) if (!g.contains(h)) missing.add(h);
        check(missing.isEmpty(), "every effect reaches the game (" + (hooks.length - missing.size()) + "/" + hooks.length + ")" + (missing.isEmpty() ? "" : " missing " + missing));
        check(Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineHunger.java")).contains("MarshintineBaubles.hungerScale()")
                && Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineExperience.java")).contains("MarshintineBaubles.xp(amount)")
                && Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineFishingEngine.java")).contains("MarshintineBaubles.biteScale()")
                && Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java")).contains("app.useCanister()"), "hunger, experience, fishing and the canister's use are hooked too");
        String lw = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java")), sg = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineSocialGlue.java"));
        check(lw.contains("MarshintineBaubles.toPlayer(app.menu, p)") && lw.contains("MarshintineBaubles.fromPlayer(app.menu, p)") && sg.contains("MarshintineBaubles.toPlayer(app.menu, p)") && sg.contains("MarshintineBaubles.fromPlayer(app.menu, p)"), "single-player and multiplayer saves both carry them");

        // ---- loot
        String loot = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        List<String> unfound = new ArrayList<>();
        for (int id = 571; id <= 595; id++) { String k = MarshintineItemRegistry.get(id).key; if (!loot.contains("marshintine:" + k + "\"")) unfound.add(k); }
        check(unfound.isEmpty(), "every bauble, pack, shard and canister lies in some chest" + (unfound.isEmpty() ? "" : ": " + unfound));
        int eonAt = loot.indexOf("marshintine:eon_canister\"", loot.indexOf("game.loot_table(\"marshintine:crypt_of_eons_heart\""));
        check(eonAt > 0 && eonAt < loot.indexOf("game.loot_table(\"marshintine:sky_farm\""), "the Heart of the Crypt of Eons holds Eon Canisters");

        System.out.println(fails == 0 ? "ALL " + n + " BAUBLES CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
