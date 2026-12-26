package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.107 Sky Relics: high enchantments found only in Sky loot. */
public class V01107SkyRelicsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static Map<Integer, Integer> set(int... kv) { Map<Integer, Integer> m = new LinkedHashMap<>(); for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]); return m; }

    public static void main(String[] a) throws Exception {
        MarshintineEnchants.resetRealm();
        final int SWORD = 111, PICK = 15, BOW = 74, GLIDER = MarshintineStratosphere.HIGHLAND_GLIDER, BOOK = MarshintineEnchants.BOOK;
        int boots = -1, helmet = -1, chest = -1;
        for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { int s = MarshintineCombatGear.slotOf(id); if (s == 3 && boots < 0) boots = id; if (s == 0 && helmet < 0) helmet = id; if (s == 1 && chest < 0) chest = id; }

        check(MarshintineEnchants.ALL.length >= 25, MarshintineEnchants.ALL.length + " enchantments: 18 classic, 7 relics (and from v0.1.108 the forge's temper)");
        boolean inOrder = true; for (int i = 0; i < MarshintineEnchants.ALL.length; i++) inOrder &= MarshintineEnchants.ALL[i].id() == i;
        check(inOrder, "ids stay in order (append only)");
        boolean relicsOk = true, classicOk = true;
        for (MarshintineEnchants.Ench e : MarshintineEnchants.ALL) { if (MarshintineEnchants.relic(e.id()) || MarshintineElder.elder(e.id()) || MarshintineCurses.curse(e.id())) relicsOk &= e.weight() == 0;   /* v0.1.152: curses are found, never rolled, too */ else classicOk &= e.weight() > 0; }   /* v0.1.141: the elder enchantments of the Nexus are found, never rolled, like the relics */
        check(relicsOk && classicOk && MarshintineSkyRelics.RELICS.length == 7, "the seven relics have no altar weight; the classics all do");

        Random rng = new Random(7);
        boolean altarClean = true;
        for (int i = 0; i < 4000; i++) for (int k : MarshintineEnchants.rollBook(i % 3, rng).keySet()) altarClean &= !MarshintineEnchants.relic(k);
        check(altarClean, "the altar never gives a relic in 4,000 books");
        boolean templeClean = true, ruinClean = true;
        for (int i = 0; i < 600; i++) {
            int[] ids = {SWORD, PICK, BOW, GLIDER, chest, boots}, c = {1, 1, 1, 1, 1, 1}, t = new int[6], t2 = new int[6];
            MarshintineEonTemples.dressLoot(ids, c, t, rng); MarshintineSkyGate.dressLoot(ids, c, t2, rng);
            for (int x : t) for (int k : MarshintineEnchants.of(x).keySet()) templeClean &= !MarshintineEnchants.relic(k);
            for (int x : t2) for (int k : MarshintineEnchants.of(x).keySet()) ruinClean &= !MarshintineEnchants.relic(k);
        }
        check(templeClean && ruinClean, "temple and gate-ruin dressing never hand out relics on their own");

        check(MarshintineEnchants.fits(MarshintineEnchants.SKYREND, SWORD) && !MarshintineEnchants.fits(MarshintineEnchants.SKYREND, PICK), "Skyrend goes on blades");
        check(MarshintineEnchants.fits(MarshintineEnchants.EONWARD, chest) && MarshintineEnchants.fits(MarshintineEnchants.EONWARD, boots) && !MarshintineEnchants.fits(MarshintineEnchants.EONWARD, SWORD), "Eonward goes on armour");
        check(MarshintineEnchants.fits(MarshintineEnchants.CLOUDSTEP, boots) && !MarshintineEnchants.fits(MarshintineEnchants.CLOUDSTEP, chest), "Cloudstep only on boots");
        check(MarshintineEnchants.fits(MarshintineEnchants.AETHERMEND, PICK) && !MarshintineEnchants.fits(MarshintineEnchants.AETHERMEND, chest), "Aethermend on things that wear");
        check(MarshintineEnchants.fits(MarshintineEnchants.GALEWING, GLIDER) && !MarshintineEnchants.fits(MarshintineEnchants.GALEWING, SWORD), "Galewing only on the glider");
        check(MarshintineEnchants.fits(MarshintineEnchants.SKYHARVEST, PICK) && !MarshintineEnchants.fits(MarshintineEnchants.SKYHARVEST, SWORD), "Skyharvest on diggers");
        check(MarshintineEnchants.fits(MarshintineEnchants.STARSHOT, BOW) && !MarshintineEnchants.fits(MarshintineEnchants.STARSHOT, SWORD), "Starshot on the bow");
        check(MarshintineEnchants.conflict(MarshintineEnchants.SILK_TOUCH, MarshintineEnchants.SKYHARVEST), "Skyharvest and Silk Touch don't mix");

        check(MarshintineSkyRelics.beyond(MarshintineEnchants.SHARPNESS) == 7 && MarshintineSkyRelics.beyond(MarshintineEnchants.PROTECTION) == 6 && MarshintineSkyRelics.beyond(MarshintineEnchants.MENDING) == 1 && MarshintineSkyRelics.beyond(MarshintineEnchants.SKYREND) == 3, "beyond the altar: Sharpness to VII, Protection to VI; Mending and relics stay at their top");
        check(MarshintineEnchants.roman(7).equals("VII") && MarshintineEnchants.roman(10).equals("X"), "numerals go to X");
        int st = MarshintineEnchants.withSet(0, set(MarshintineEnchants.SHARPNESS, 7, MarshintineEnchants.SKYREND, 2));
        check(MarshintineEnchants.describe(st).contains("SHARPNESS VII") && MarshintineEnchants.describe(st).contains("SKYREND II"), "tooltips read SHARPNESS VII, SKYREND II");

        // the anvil keeps past-the-altar levels and joins relic books
        var j = MarshintineEnchants.join(SWORD, set(MarshintineEnchants.SHARPNESS, 7), set(MarshintineEnchants.SHARPNESS, 7));
        check(j.result().get(MarshintineEnchants.SHARPNESS) == 7, "joining two Sharpness VII keeps VII (the anvil can't go higher, and never lowers it)");
        j = MarshintineEnchants.join(SWORD, set(MarshintineEnchants.SHARPNESS, 3), set(MarshintineEnchants.SKYREND, 3));
        check(j.result().get(MarshintineEnchants.SKYREND) == 3 && j.result().get(MarshintineEnchants.SHARPNESS) == 3 && j.cost() == 15, "a Skyrend III book joins onto a sword for 15 levels");
        j = MarshintineEnchants.join(SWORD, set(MarshintineEnchants.SKYREND, 2), set(MarshintineEnchants.SKYREND, 2));
        check(j.result().get(MarshintineEnchants.SKYREND) == 3, "two Skyrend II make III");

        // dressing Sky chests
        int relicGear = 0, past = 0, books = 0, gearSeen = 0, chests = 400; boolean fitsOk = true, noClash = true, wearKept = true;
        for (int i = 0; i < chests; i++) {
            int[] ids = new int[27], cnts = new int[27], tags = new int[27];
            ids[0] = SWORD; ids[1] = PICK; ids[2] = BOOK; ids[3] = boots; ids[4] = 46; for (int k = 0; k < 5; k++) cnts[k] = 1;
            tags[1] = MarshintineToolWear.withWear(0, 40);
            tags[2] = MarshintineEnchants.withSet(0, set(MarshintineEnchants.UNBREAKING, 1));
            MarshintineSkyRelics.dress(ids, cnts, tags, rng, MarshintineSkyRelics.richness(MarshintineSkyCrypts.LOOT));
            for (int k = 0; k < 27; k++) {
                if (ids[k] == 0) continue;
                Map<Integer, Integer> m = MarshintineEnchants.of(tags[k]);
                if (ids[k] != BOOK && k < 4) gearSeen++;
                for (var e : m.entrySet()) {
                    if (MarshintineEnchants.relic(e.getKey())) { if (ids[k] == BOOK) books++; else relicGear++; }
                    if (MarshintineSkyRelics.pastAltar(e.getKey(), e.getValue())) past++;
                    fitsOk &= MarshintineEnchants.fits(e.getKey(), ids[k]);
                    for (var f : m.keySet()) noClash &= f.equals(e.getKey()) || !MarshintineEnchants.conflict(f, e.getKey());
                }
            }
            wearKept &= MarshintineToolWear.wear(tags[1]) == 40;
            if (!MarshintineEnchants.of(tags[4]).isEmpty()) wearKept = false;
        }
        check(relicGear > chests * 0.6 && relicGear < chests * 1.6, "crypt gear gains relics about a third of the time (" + relicGear + " in " + gearSeen + ")");
        check(books > chests * 0.25, "crypt books turn to relic books (" + books + " in " + chests + ")");
        check(past > chests * 0.3, "and some gear goes past the altar (" + past + ")");
        check(fitsOk && noClash, "everything placed fits its item and nothing clashes");
        check(wearKept, "dressing keeps a tool's wear, and plain items stay plain");
        int[] ids = new int[27], cnts = new int[27], tags = new int[27]; ids[0] = SWORD; cnts[0] = 1;
        int got = MarshintineSkyRelics.dress(ids, cnts, tags, new Random(3), MarshintineSkyRelics.richness(MarshintineShatteredTower.LOOT_CROWN));
        boolean swordRelic = false; for (int k : MarshintineEnchants.of(tags[0]).keySet()) swordRelic |= MarshintineEnchants.relic(k);
        check(got >= 1 && swordRelic, "the Crown Treasury always gives relics");
        int emptyGot = 0; for (int i = 0; i < 200; i++) { int[] e = new int[27], ec = new int[27], et = new int[27]; e[0] = 46; ec[0] = 3; if (MarshintineSkyRelics.dress(e, ec, et, rng, 0.35f) > 0) { emptyGot++; boolean ok = e[1] == BOOK && ec[1] == 1; if (!ok) fitsOk = false; } }
        check(emptyGot > 40 && emptyGot < 110 && fitsOk, "a chest with no gear still keeps a relic book about a third of the time (" + emptyGot + "/200)");
        check(MarshintineSkyRelics.richness("marshintine:tower_crown") > MarshintineSkyRelics.richness(MarshintineSkyCrypts.LOOT) && MarshintineSkyRelics.richness(MarshintineSkyCrypts.LOOT) > MarshintineSkyRelics.richness(null), "the harder the place, the richer the chest");

        // effects
        int rend2 = MarshintineEnchants.withSet(0, set(MarshintineEnchants.SKYREND, 2));
        check(MarshintineSkyRelics.rend(rend2, false) == 3f && MarshintineSkyRelics.rend(rend2, true) == 6f && MarshintineSkyRelics.rend(0, true) == 0f, "Skyrend II: +3, and +6 in the Sky");
        int[] prot = {MarshintineEnchants.withSet(0, set(MarshintineEnchants.PROTECTION, 6)), MarshintineEnchants.withSet(0, set(MarshintineEnchants.PROTECTION, 6)), MarshintineEnchants.withSet(0, set(MarshintineEnchants.PROTECTION, 6)), MarshintineEnchants.withSet(0, set(MarshintineEnchants.PROTECTION, 6))};
        check(Math.abs(MarshintineEnchants.protectionScale(prot) - 0.4f) < 1e-4, "Protection alone still stops at 60% off, even at VI");
        int[] ward = prot.clone(); ward[1] = MarshintineEnchants.withSet(0, set(MarshintineEnchants.PROTECTION, 6, MarshintineEnchants.EONWARD, 3));
        check(Math.abs(MarshintineEnchants.protectionScale(ward) - 0.25f) < 1e-4, "Eonward lifts the cap to 75% off");
        check(Math.abs(MarshintineEnchants.protectionScale(new int[]{MarshintineEnchants.withSet(0, set(MarshintineEnchants.EONWARD, 2)), 0, 0, 0}) - 0.9f) < 1e-4, "each Eonward level takes 5% off");
        check(MarshintineSkyRelics.cloudstep(10, 0) == 10 && MarshintineSkyRelics.cloudstep(10, 1) == 5 && MarshintineSkyRelics.cloudstep(10, 2) == 0, "Cloudstep I halves a fall, II takes it all");
        double[] v1 = {0, -1, 0}, v2 = {0, -1, 0};
        for (int i = 0; i < 60; i++) { MarshintineStratosphere.glide(v1, 90, 0, 0.05, false); MarshintineStratosphere.glide(v2, 90, 0, 0.05, false, MarshintineSkyRelics.galewing(3)); }
        check(Math.abs(v2[0] / v1[0] - 1.36) < 0.01, "Galewing III glides 36% faster and settles there (" + String.format("%.2f", v2[0] / v1[0]) + ")");
        int dbl = 0; Random hr = new Random(11); for (int i = 0; i < 10000; i++) if (MarshintineSkyRelics.harvest(2, hr)) dbl++;
        check(dbl > 2100 && dbl < 2700 && !MarshintineSkyRelics.harvest(0, hr), "Skyharvest II doubles about a quarter of drops (" + dbl + "/10000)");
        check(Math.abs(MarshintineSkyRelics.starshotSpeed(3) - 1.45) < 1e-9 && MarshintineSkyRelics.starshotDamage(3) == 6f, "Starshot III: arrows 45% faster and 6 harder");

        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("relic"));
        m.invIds[0] = PICK; m.invCounts[0] = 1; m.invTags[0] = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, set(MarshintineEnchants.AETHERMEND, 1)), 5);
        m.invIds[20] = SWORD; m.invCounts[20] = 1; m.invTags[20] = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, set(MarshintineEnchants.AETHERMEND, 1)), 1);
        m.invIds[1] = PICK; m.invCounts[1] = 1; m.invTags[1] = MarshintineToolWear.withWear(0, 5);
        check(MarshintineSkyRelics.aethermend(m) == 2 && MarshintineToolWear.wear(m.invTags[0]) == 4 && MarshintineToolWear.wear(m.invTags[20]) == 0 && MarshintineToolWear.wear(m.invTags[1]) == 5, "Aethermend mends a use on each carried relic item, and nothing else");
        check(MarshintineSkyRelics.aethermend(m) == 1 && MarshintineEnchants.level(m.invTags[0], MarshintineEnchants.AETHERMEND) == 1, "fully mended items rest, and keep the enchantment");

        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String ih = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(g.contains("if (veil.dimension == MarshintineSky.SKY) MarshintineSkyRelics.dress("), "every chest opened in the Sky is dressed");
        check(g.contains("MarshintineSkyRelics.rend(") && g.contains("MarshintineSkyRelics.cloudstep(") && g.contains("MarshintineSkyRelics.aethermend(menu)") && g.contains("MarshintineSkyRelics.galewing(") && g.contains("MarshintineSkyRelics.harvest(") && g.contains("MarshintineSkyRelics.starshotDamage(") && ih.contains("MarshintineSkyRelics.starshotSpeed("), "all seven relics act in play");

        System.out.println(fails == 0 ? "ALL " + n + " SKY RELIC CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails > 0) System.exit(1);
    }
}
