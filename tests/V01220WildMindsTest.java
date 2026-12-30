package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.220 Highland Minds, part two: the wild animals notice, stare, keep their distance, and keep their own hours. */
public class V01220WildMindsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double z) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, 64, z); m.yaw = 0; return m; }
    static MarshintineMinds.Mind mind(MarshintineGameApp.MobEntity m, float bold, float curious) {
        MarshintineMinds.Mind d = MarshintineMinds.born(m, new Random(1)); d.bold = bold; d.lively = 0.5f; d.social = 0.2f; d.curious = curious; d.hunger = 0; MarshintineMinds.MINDS.put(m, d); return d;
    }
    static void at(double x, double z, boolean sprint, boolean sneak) { MarshintineMinds.player(x, 64, z, sprint, sneak, MarshintineMinds.daylight, 0f); MarshintineMinds.pvx = 0; MarshintineMinds.pvz = 0; }
    static void step(MarshintineGameApp.MobEntity m, MarshintineMinds.Mind d, float dt) { d.senseT = 0; MarshintineMinds.think(m, null, new Random(3), List.of(m), dt); }

    public static void main(String[] args) throws Exception {
        int DEER = MarshintineWildlife.DEER, WOLF = MarshintineWildlife.WOLF;
        boolean wild = true;
        for (int k : new int[]{DEER, MarshintineGoats.GOAT, MarshintineFauna.FOX, MarshintineFauna.HARE, MarshintineFauna.WILDCAT, MarshintineFauna.BADGER, MarshintineFauna.SQUIRREL, MarshintineWildlife.PUFFIN, MarshintineWildlife.SEAL, WOLF})
            if (!MarshintineMinds.applies(mob(k, 0, 0))) wild = false;
        check("the wild animals have minds", wild);
        MarshintineGameApp.MobEntity tame = mob(WOLF, 0, 0); tame.tamed = true;
        MarshintineGameApp.MobEntity angry = mob(WOLF, 0, 0); angry.anger = 10;
        MarshintineGameApp.MobEntity led = mob(DEER, 0, 0); led.leash = 1;
        MarshintineGameApp.MobEntity cat = mob(MarshintineFauna.WILDCAT, 0, 0); cat.bond = true;
        check("not the tamed, the angry, the led or the bonded; not starbells or jellyfish", !MarshintineMinds.applies(tame) && !MarshintineMinds.applies(angry) && !MarshintineMinds.applies(led) && !MarshintineMinds.applies(cat)
                && !MarshintineMinds.applies(mob(MarshintineFauna.STARBELL, 0, 0)) && !MarshintineMinds.applies(mob(MarshintineWildlife.JELLYFISH, 0, 0)));
        MarshintineMinds.Species sd = MarshintineMinds.species(DEER), sf = MarshintineMinds.species(MarshintineFauna.FOX), sw = MarshintineMinds.species(WOLF);
        check("natures: deer stare and graze, foxes keep the night, wolves keep their distance", sd.stares() && sd.grazes() && sf.nocturnal() && !sf.grazes() && sw.keepsDistance() && sw.flush() == 0);
        MarshintineGameApp.MobEntity shyDeer = mob(DEER, 0, 0); MarshintineGameApp.MobEntity boldDeer = mob(DEER, 0, 0);
        check("deer lean shy", MarshintineMinds.born(shyDeer, new Random(5)).bold < MarshintineMinds.born(boldDeer, new Random(5)).bold + 0.3f);

        MarshintineMinds.daylight = 1f; MarshintineBreeding.held = 0;
        // a deer notices, freezes to stare, and bolts when you come on
        MarshintineGameApp.MobEntity deer = mob(DEER, 0, 0); MarshintineMinds.Mind dd = mind(deer, 0.35f, 0.1f);
        double flush = MarshintineMinds.flushDistance(dd);
        at(0, -(flush * 1.5), false, false); step(deer, dd, 0.05f);
        check("seen at a distance: it freezes and stares", dd.staring() && !dd.fleeing() && deer.state == 0 && dd.mood == MarshintineMinds.Mood.WARY);
        at(3, -(flush * 1.5), false, false); MarshintineMinds.think(deer, null, new Random(3), List.of(deer), 0.4f);
        check("while it stares it turns to face you", deer.yaw > 1f);
        at(0, -(flush * 1.5 - 2.5), false, false); MarshintineMinds.think(deer, null, new Random(3), List.of(deer), 0.05f);
        check("come on, and it bolts", dd.fleeing() && !dd.staring() && deer.state == 1 && dd.speed() == sd.fleeSpeed());
        MarshintineGameApp.MobEntity deer2 = mob(DEER, 0, 0); MarshintineMinds.Mind d2 = mind(deer2, 0.35f, 0.1f);
        at(0, -(flush * 1.5), false, false); step(deer2, d2, 0.05f);
        for (int i = 0; i < 80 && d2.staring(); i++) MarshintineMinds.think(deer2, null, new Random(3), List.of(deer2), 0.05f);
        check("stand still and it settles again", !d2.staring() && !d2.fleeing() && d2.stareCool > 0);
        MarshintineGameApp.MobEntity deer3 = mob(DEER, 0, 0); MarshintineMinds.Mind d3 = mind(deer3, 0.35f, 0.1f);
        at(0, 7, false, false); step(deer3, d3, 0.05f);
        check("walking up behind it, unheard: it doesn't know", !d3.staring() && !d3.fleeing());
        at(0, 5, true, false); step(deer3, d3, 0.05f);
        check("but it hears you sprint", d3.hears && (d3.fleeing() || d3.staring() || d3.alarm > 0));
        MarshintineMinds.player(0, 64, 0, false, true, 1f, 0f);
        double sneaky = MarshintineMinds.flushDistance(dd);
        MarshintineMinds.player(0, 64, 0, false, false, 1f, 0f);
        check("sneaking gets you much closer", sneaky < flush * 0.6);
        int deerFood = 0; for (int id = 1; id < 4096 && deerFood == 0; id++) if (MarshintineBreeding.likes(DEER, id)) deerFood = id;
        MarshintineGameApp.MobEntity deer4 = mob(DEER, 0, 0); MarshintineMinds.Mind d4 = mind(deer4, 0.35f, 0.1f);
        MarshintineBreeding.held = deerFood; at(0, -(flush * 0.6), false, false); step(deer4, d4, 0.05f);
        check("holding its food, it lets you come", deerFood != 0 && !d4.fleeing() && !d4.staring());
        MarshintineBreeding.held = 0;
        MarshintineGameApp.MobEntity deer5 = mob(DEER, 0, 0); MarshintineMinds.Mind d5 = mind(deer5, 0.35f, 0.1f);
        at(0, -(flush * 0.6), false, false); step(deer5, d5, 0.05f);
        check("without it, that close it bolts", d5.fleeing());

        // wolves keep their distance, and the curious shadow you
        MarshintineGameApp.MobEntity wolf = mob(WOLF, 0, 0); MarshintineMinds.Mind dw = mind(wolf, 0.5f, 0.1f);
        at(0, -4, false, false); step(wolf, dw, 0.05f);
        check("a wolf too close steps back, watching, without running", !dw.fleeing() && wolf.state == 1 && wolf.targetZ > 2 && dw.mood == MarshintineMinds.Mood.WARY);
        MarshintineGameApp.MobEntity cw = mob(WOLF, 0, 100); MarshintineMinds.Mind dcw = mind(cw, 0.6f, 1f);
        at(0, 82, false, false); step(cw, dcw, 0.05f);
        boolean shadow = false; Random pr = new Random(11);
        for (int i = 0; i < 40 && !shadow; i++) { cw.state = 0; if (MarshintineMinds.pick(cw, dcw, null, pr) && cw.state == 1 && Math.abs(Math.hypot(cw.targetX, cw.targetZ - 82) - MarshintineMinds.SHADOW) < 0.01) shadow = true; }
        check("a curious wolf shadows you from about nine blocks", shadow);

        // night animals
        MarshintineGameApp.MobEntity fox = mob(MarshintineFauna.FOX, 0, 300); MarshintineMinds.Mind df = mind(fox, 0.5f, 0.1f);
        at(500, 500, false, false); MarshintineMinds.daylight = 1f;
        for (int i = 0; i < 60; i++) MarshintineMinds.think(fox, null, new Random(3), List.of(fox), 1f);
        check("a fox grows tired by day and sleeps", df.tired > 0.45f && MarshintineMinds.pick(fox, df, null, new Random(1)) && df.asleep);
        MarshintineMinds.daylight = 0.05f;
        for (int i = 0; i < 40; i++) MarshintineMinds.think(fox, null, new Random(3), List.of(fox), 1f);
        check("and wakes to roam at night", MarshintineMinds.pick(fox, df, null, new Random(1)) && !df.asleep && df.hunger == 0f);
        MarshintineMinds.daylight = 1f;
        MarshintineGameApp.MobEntity hare = mob(MarshintineFauna.HARE, 0, 400); MarshintineMinds.Mind dh = mind(hare, 0.2f, 0.1f);
        at(0, 403, false, false); hare.hurtTimer = 0.5f; MarshintineMinds.think(hare, null, new Random(3), List.of(hare), 0.05f);
        check("a hurt hare runs fastest of all", dh.fleeing() && dh.speed() >= 2.8f);

        String fa = src("MarshintineFauna.java"), wl = src("MarshintineWildlife.java");
        check("the old fixed-distance flee steps aside for a mind", fa.contains("if (MarshintineMinds.applies(m)) return 1.0;") && wl.contains("if (!MarshintineMinds.applies(m) && dist < 10") && fa.contains("if (daylight && !MarshintineMinds.applies(m))"));
        check("no floating mood marks", !src("MarshintineGameApp.java").contains("renderMarks") && !src("MarshintineShowcase.java").contains("MarshintineMinds.MARKS"));

        System.out.println("V01220WildMindsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01220 WILD MINDS CHECKS PASSED");
        System.exit(0);
    }
}
