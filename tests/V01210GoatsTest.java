package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.210 Feral goats, drinking horns and the 27 horns. */
public class V01210GoatsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        check("the goat is mob kind 50, a feral goat", MarshintineGoats.GOAT == 50 && MarshintineMobTuning.name(50).equals("feral_goat") && MarshintineMobTuning.maxHp(50) == 14);
        check("goats breed and come to wheat, oats and kail", MarshintineBreeding.breeds(50) && MarshintineBreeding.likes(50, 155) && MarshintineBreeding.likes(50, MarshintineLarder.OATS) && MarshintineBreeding.likes(50, MarshintineLarder.KAIL));
        check("27 horns", MarshintineGoats.HORNS.length == 27 && MarshintineGoats.LAST == 1263 && MarshintineItemRegistry.LAST_EXTRA == 1263);
        Set<String> keys = new HashSet<>(); Set<Integer> ings = new HashSet<>(); Set<Double> notes = new HashSet<>(); boolean reg = true;
        for (int i = 0; i < 27; i++) {
            keys.add((String) MarshintineGoats.HORNS[i][0]); ings.add(MarshintineGoats.ingredient(i)); notes.add((Double) MarshintineGoats.HORNS[i][6]);
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(1237 + i);
            reg &= d != null && d.key.equals(MarshintineGoats.HORNS[i][0]) && d.acquisitionSource.startsWith("Craft: a Goat Horn and ");
        }
        check("each horn has its own key and its own ingredient", keys.size() == 27 && ings.size() == 27 && !ings.contains(184) && !ings.contains(0));
        check("the horns are registered", reg && MarshintineItemRegistry.get(1234).key.equals("goat_horn") && MarshintineItemRegistry.get(1235).key.equals("drinking_horn") && MarshintineItemRegistry.get(1236).key.equals("filled_drinking_horn"));
        check("they sound many different notes", notes.size() >= 20);
        int[] dh = MarshintineGoats.recipe(new int[]{1234, 184}, 1, 2), dh2 = MarshintineGoats.recipe(new int[]{184, 0, 0, 1234}, 2, 2);
        check("a goat horn and leather make a drinking horn, any way round", dh != null && dh[0] == 1235 && dh2 != null && dh2[0] == 1235);
        boolean all = true; for (int i = 0; i < 27; i++) { int[] r = MarshintineGoats.recipe(new int[]{MarshintineGoats.ingredient(i), 1234}, 1, 2); all &= r != null && r[0] == 1237 + i; }
        check("a goat horn and each ingredient make its horn", all);
        check("nothing else does", MarshintineGoats.recipe(new int[]{1234, 1234}, 1, 2) == null && MarshintineGoats.recipe(new int[]{1234, 155, 155}, 1, 3) == null && MarshintineGoats.recipe(new int[]{3, 155}, 1, 2) == null);
        int[] ale = MarshintineGoats.craft(new int[]{1235, 155, 0, 0}, new int[4]), mead = MarshintineGoats.craft(new int[]{145, 1235, 0, 0}, new int[4]);
        int[] whisky = MarshintineGoats.craft(new int[]{1235, 155, 27, 0}, new int[4]), pot = MarshintineGoats.craft(new int[]{1235, 0, 304, 0}, new int[4]);
        check("ale, mead and whisky: three drafts", ale != null && ale[0] == 1236 && MarshintineGoats.what(ale[2]) == 1 && MarshintineGoats.drafts(ale[2]) == 3
                && mead != null && MarshintineGoats.what(mead[2]) == 2 && whisky != null && MarshintineGoats.what(whisky[2]) == 3);
        check("a potion: two drafts", pot != null && MarshintineGoats.what(pot[2]) == 4 + 3 && MarshintineGoats.drafts(pot[2]) == 2);
        check("a horn can't hold two things", MarshintineGoats.craft(new int[]{1235, 155, 145, 0}, new int[4]) == null && MarshintineGoats.craft(new int[]{1235, 304, 155, 0}, new int[4]) == null && MarshintineGoats.craft(new int[]{1235, 3, 0, 0}, new int[4]) == null);
        check("what a horn holds is named", MarshintineGoats.contents(MarshintineGoats.tagOf(3, 2)).equals("WHISKY") && MarshintineGoats.contents(MarshintineGoats.tagOf(1, 3)).equals("HEATHER ALE"));
        /* icons */
        boolean icons = true; for (int id = 1234; id <= 1263; id++) { int[] ic = MarshintineGoats.iconAt(id, 64); int opaque = 0; for (int c : ic) if ((c >>> 24) != 0) opaque++; icons &= opaque > 200; }
        check("every horn has a picture", icons);
        int[] a = MarshintineGoats.iconAt(1237, 64), b = MarshintineGoats.iconAt(1250, 64);
        check("the horns' bands tell them apart", !Arrays.equals(a, b));
        /* the goat itself */
        MarshintineGameApp.MobEntity g = new MarshintineGameApp.MobEntity(50, 0, 0, 0);
        g.coat = 2 | MarshintineGoats.BILLY;
        check("a billy is a billy, a kid isn't", MarshintineGoats.billy(g) && !MarshintineGoats.billy(new MarshintineGameApp.MobEntity(50, 0, 0, 0)));
        Set<Integer> tex = new HashSet<>(); for (int t = 210; t <= 217; t++) tex.add(MarshintineGoats.texel(t, 5, 5, 0.3));
        check("its coat, horn, hoof, eye, nose and shag tiles are all different", tex.size() == 8);
        int eye = MarshintineGoats.texel(MarshintineGoats.G_EYE, 7, 7, 0), iris = MarshintineGoats.texel(MarshintineGoats.G_EYE, 7, 5, 0);
        check("a goat's eye is gold with a bar for a pupil", (eye & 0xFF) < 30 && ((iris >> 16) & 255) > 180);
        /* wiring */
        String pm = src("MarshintinePassiveMobs.java"), app = src("MarshintineGameApp.java");
        check("goats steer, draw and paint their tiles", pm.contains("MarshintineGoats.steer(m, w, rng, px, py, pz, dt)") && pm.contains("case MarshintineGoats.GOAT -> MarshintineGoats.draw(m);") && pm.contains("MarshintineGoats.texel(t, x, y"));
        check("goats spawn, tick and leave horns", app.contains("MarshintineGoats.spawn(this, sx, sz, surf, b)") && app.contains("MarshintineGoats.tick(this, dt)") && app.contains("MarshintineGoats.died(this, m)"));
        check("called animals come whatever they were doing", pm.contains("|| MarshintineGoats.called(m));"));
        check("horns are blown, drinking horns filled and recipes found", src("MarshintineInputHandler.java").contains("MarshintineGoats.rightClick(app)") && src("BetaMenuSystem.java").contains("MarshintineGoats.craft(grid, tags)") && src("MarshintineCozy.java").contains("MarshintineGoats.recipe(p, h, w)"));
        check("a billy's charge does no harm on Peaceful", src("MarshintineGoats.java").contains("if (GameOptions.effectiveDifficulty() > 0) { MarshintinePassiveMobs.pendingPlayerDamage += 2;"));
        check("three new feats", src("MarshintineCompendium.java").contains("event:goat_horn_found") && src("MarshintineCompendium.java").contains("event:horn_blown") && src("MarshintineCompendium.java").contains("event:horn_drunk"));
        System.out.println("V01210GoatsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01210 GOATS CHECKS PASSED");
    }
}
