package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.203 Highland Herds: breeding, favourite foods, the finer wolf, five new animals and the starbells. */
public class V01203AnimalsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static MarshintineGameApp.MobEntity mob(int k) { return new MarshintineGameApp.MobEntity(k, 0, 70, 0); }

    public static void main(String[] args) throws Exception {
        String[] names = {"red_fox", "mountain_hare", "wildcat", "badger", "red_squirrel", "starbell"};
        boolean ok = true; for (int i = 0; i < names.length; i++) ok &= MarshintineMobTuning.name(44 + i).equals(names[i]);
        check("six new kinds 44..49, appended", ok && MarshintineMobTuning.NAMES.length >= 50 && MarshintineMobTuning.DEF_HP.length == MarshintineMobTuning.NAMES.length && MarshintineMobTuning.DEF_SPEED.length == MarshintineMobTuning.NAMES.length);
        check("their tiles follow the garron's, inside the sheet", MarshintineFauna.M_FIRST == MarshintineLeads.M_LAST + 1 && MarshintineFauna.M_LAST < MarshintinePassiveMobs.ROWS * 8);
        boolean solid = true, seeThrough = false;
        for (int t = MarshintineFauna.M_FIRST; t <= MarshintineFauna.M_LAST; t++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int a = MarshintineFauna.texel(t, x, y, 0.5) >>> 24;
            boolean glass = t >= MarshintineFauna.F_BELL && t <= MarshintineFauna.F_FRILL;
            if (glass && a < 255) seeThrough = true;
            if (!glass && a != 255) solid = false;
        }
        check("animal tiles are solid, the starbell's partly see-through", solid && seeThrough);

        check("baas and coos like wheat, heather and apples", MarshintineBreeding.likes(MarshintinePassiveMobs.BAA, 155) && MarshintineBreeding.likes(MarshintinePassiveMobs.COO, 100) && MarshintineBreeding.likes(MarshintinePassiveMobs.COO, 24));
        check("hens and ducks like grain", MarshintineBreeding.likes(MarshintinePassiveMobs.CHICKEN, MarshintineLarder.OATS) && MarshintineBreeding.likes(MarshintinePassiveMobs.DUCK, 155));
        check("wolves like meat, wildcats and seals fish", MarshintineBreeding.likes(MarshintineWildlife.WOLF, 182) && MarshintineBreeding.likes(MarshintineFauna.WILDCAT, 600) && MarshintineBreeding.likes(MarshintineWildlife.SEAL, 46));
        check("hares like kail and leeks, squirrels rowan berries", MarshintineBreeding.likes(MarshintineFauna.HARE, MarshintineLarder.KAIL) && MarshintineBreeding.likes(MarshintineFauna.HARE, MarshintineLarder.LEEK) && MarshintineBreeding.likes(MarshintineFauna.SQUIRREL, MarshintineWoods.ROWAN_BERRIES));
        check("starbells like glimmer dust", MarshintineBreeding.likes(MarshintineFauna.STARBELL, 508) && !MarshintineBreeding.likes(MarshintineFauna.STARBELL, 155));
        check("nobody likes stone", !MarshintineBreeding.likes(MarshintinePassiveMobs.COO, 1) && !MarshintineBreeding.likes(MarshintineFauna.FOX, 0));
        check("a coo follows wheat; a wild wolf doesn't follow meat", MarshintineBreeding.tempts(mob(MarshintinePassiveMobs.COO), 155) && !MarshintineBreeding.tempts(mob(MarshintineWildlife.WOLF), 182));
        check("deer come to apples, garrons to oats", MarshintineBreeding.tempts(mob(MarshintineWildlife.DEER), 24) && MarshintineBreeding.tempts(mob(MarshintineLeads.GARRON), MarshintineLarder.OATS));

        MarshintineGameApp.MobEntity coo = mob(MarshintinePassiveMobs.COO);
        check("a grown coo can breed", MarshintineBreeding.canBreed(coo));
        coo.breedCooldown = 10; check("not while resting", !MarshintineBreeding.canBreed(coo));
        MarshintineGameApp.MobEntity calf = mob(MarshintinePassiveMobs.COO); calf.baby = true; check("not while young", !MarshintineBreeding.canBreed(calf));
        MarshintineGameApp.MobEntity wolf = mob(MarshintineWildlife.WOLF);
        check("a wild wolf won't breed, a tamed one will", !MarshintineBreeding.canBreed(wolf) && ((wolf.tamed = true) && MarshintineBreeding.canBreed(wolf)));
        MarshintineGameApp.MobEntity g = mob(MarshintineLeads.GARRON);
        check("a garron must be won over first", !MarshintineBreeding.canBreed(g) && ((g.bond = true) && MarshintineBreeding.canBreed(g)));
        check("the elder coo, bees and undead steeds never breed", !MarshintineBreeding.breeds(MarshintinePassiveMobs.ELDER_COO) && !MarshintineBreeding.breeds(MarshintineBees.BEE) && !MarshintineBreeding.breeds(MarshintineLeads.SKELETON_GARRON));

        MarshintineGameApp.MobEntity a = mob(MarshintineLeads.GARRON), b = mob(MarshintineLeads.GARRON);
        a.bond = b.bond = true; a.coat = 5; b.coat = 5;
        Random r = new Random(3); int same = 0;
        for (int i = 0; i < 200; i++) { MarshintineGameApp.MobEntity y = MarshintineBreeding.young(a, b, r, 0); if (MarshintineLeads.colour(y) == 5) same++; if (!y.baby || !y.bond || y.growTimer != MarshintineBreeding.GROW_SECONDS) same = -9999; }
        check("foals are young, yours, and mostly take after their palomino parents", same > 160);
        MarshintineGameApp.MobEntity wa = mob(MarshintineWildlife.WOLF), wb = mob(MarshintineWildlife.WOLF);
        wa.tamed = wb.tamed = true; wa.coat = 2; wb.coat = 2; wa.collar = MarshintineWildlife.COLLAR_PURPLE;
        MarshintineGameApp.MobEntity pup = MarshintineBreeding.young(wa, wb, new Random(1), 0);
        check("a pup of tamed wolves is tamed, wears its parent's collar", pup.tamed && pup.baby && pup.collar == MarshintineWildlife.COLLAR_PURPLE && pup.coat >= 0 && pup.coat < 4);

        check("arctic wolves in the snow, mostly grey elsewhere", MarshintineFauna.wolfCoat(BiomeProvider.Biome.SNOWY_TUNDRA, new Random(2)) >= 0);
        int arctic = 0, grey = 0; Random rr = new Random(9);
        for (int i = 0; i < 300; i++) { if (MarshintineFauna.wolfCoat(BiomeProvider.Biome.SNOWY_WOODLAND, rr) == 2) arctic++; if (MarshintineFauna.wolfCoat(BiomeProvider.Biome.HIGHLAND_MEADOWS, rr) == 0) grey++; }
        check("…counted", arctic > 200 && grey > 140);
        check("four wolf coats, each its own tile", new HashSet<>(List.of(MarshintineFauna.wolfTile(w(0)), MarshintineFauna.wolfTile(w(1)), MarshintineFauna.wolfTile(w(2)), MarshintineFauna.wolfTile(w(3)))).size() == 4);

        MarshintineGameApp.MobEntity cat = mob(MarshintineFauna.WILDCAT); cat.bond = true; cat.sitting = true;
        Object[] back = MarshintineLeads.parse(MarshintineLeads.line(cat, 0));
        check("a won-over wildcat is kept, sitting and all", MarshintineLeads.keeps(cat) && back != null && ((MarshintineGameApp.MobEntity) back[1]).bond && ((MarshintineGameApp.MobEntity) back[1]).sitting);
        check("a 0.1.202 line still loads", MarshintineLeads.parse("M 41 0 1 70 1 0 10 0 0 0 0 1 0 0 2 0 3 - 0") != null);

        MarshintineGameApp.MobEntity sb = mob(MarshintineFauna.STARBELL); sb.y = 120; sb.hover = 120;
        MarshintineBreeding.held = 0;
        double r1 = MarshintineFauna.steer(sb, null, new Random(1), 0, 70, 0, 0.5f);
        check("a starbell moves itself and stays up", r1 < 0 && sb.y > 110);
        MarshintineBreeding.held = 508;
        for (int i = 0; i < 200; i++) MarshintineFauna.steer(sb, null, new Random(i), 0, 70, 0, 0.5f);
        check("…and sinks to you for glimmer dust", sb.y < 90);
        MarshintineBreeding.held = 0;
        MarshintineGameApp.MobEntity hare = mob(MarshintineFauna.HARE); hare.x = 3; hare.yaw = -90f;   /* v0.1.220: facing you, so it notices */
        double fs = MarshintineFauna.steer(hare, null, new Random(1), 0, 70, 0, 0.05f);
        MarshintineMinds.Mind hm = MarshintineMinds.think(hare, null, new Random(1), List.of(hare), 0, hare.y, 0, 0.05f);
        check("a hare that sees you bolts (its mind decides now)", fs == 1.0 && hm.fleeing() && hm.speed() > 2 && hare.targetX > hare.x);
        MarshintineBreeding.held = MarshintineLarder.KAIL;
        MarshintineGameApp.MobEntity hare2 = mob(MarshintineFauna.HARE); hare2.x = 3;
        MarshintineFauna.steer(hare2, null, new Random(1), 0, 70, 0, 0.05f);
        check("…unless you hold kail", !hare2.driven);
        MarshintineBreeding.held = 0;

        String app = src("MarshintineGameApp.java"), mobs = src("MarshintinePassiveMobs.java"), in = src("MarshintineInputHandler.java"), life = src("MarshintineWorldLifecycle.java");
        check("breeding, wolf coats and starbells tick", app.contains("MarshintineFauna.styleWolves(this); MarshintineBreeding.tick(this, dt); MarshintineFauna.skyTick(this, dt);"));
        check("the old instant breeding is gone", !app.contains("BRED A CALF") && app.contains("return MarshintineBreeding.rightClick(this);"));
        check("food is tried before leads and wolves", in.indexOf("MarshintineBreeding.rightClick(app)") > 0 && in.indexOf("MarshintineBreeding.rightClick(app)") < in.indexOf("MarshintineLeads.rightClick(") && in.indexOf("MarshintineFauna.rightClick(app)") < in.indexOf("app.wolfRightClick()"));
        check("each animal follows its own food", mobs.contains("MarshintineBreeding.tempts(m, heldItem)"));
        check("the finer wolf is drawn", mobs.contains("MarshintineFauna.drawWolf(m,"));
        check("a tamed wolf's coat is saved in its collar's upper bits", life.contains("m.collar + 16 * (m.coat & 3)") && life.contains("m.collar = ((int) v[3]) & 15; m.coat = (((int) v[3]) >> 4) & 3;"));
        check("new animals spawn before the herds", app.indexOf("MarshintineFauna.spawn(this, sx, sz, surf, b,") > 0 && app.indexOf("MarshintineFauna.spawn(this, sx, sz, surf, b,") < app.indexOf("MarshintineLeads.spawnHerd("));
        check("the twins charm still works", src("MarshintineBreeding.java").contains("app.gear.youngPerBreeding()"));

        System.out.println("V01203AnimalsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01203 ANIMALS CHECKS PASSED");
        System.exit(0);
    }
    static MarshintineGameApp.MobEntity w(int c) { MarshintineGameApp.MobEntity m = mob(MarshintineWildlife.WOLF); m.coat = c; return m; }
}
