package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.219 Highland Minds, part one: the farm animals' personalities, needs, senses, memory and moods. */
public class V01219MindsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double z) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, 64, z); m.yaw = 0; return m; }
    static MarshintineMinds.Mind mind(MarshintineGameApp.MobEntity m, float bold, float lively, float social, float curious) {
        MarshintineMinds.Mind d = MarshintineMinds.born(m, new Random(1)); d.bold = bold; d.lively = lively; d.social = social; d.curious = curious; d.hunger = 0; MarshintineMinds.MINDS.put(m, d); return d;
    }
    static void calmPlayer(double x, double z) { MarshintineMinds.player(x, 64, z, false, false, 1f, 0f); MarshintineMinds.pvx = 0; MarshintineMinds.pvz = 0; }

    public static void main(String[] args) throws Exception {
        Random rng = new Random(7);
        check("farm animals have minds, others don't", MarshintineMinds.applies(mob(MarshintinePassiveMobs.BAA, 0, 0)) && MarshintineMinds.applies(mob(MarshintinePassiveMobs.COO, 0, 0))
                && MarshintineMinds.applies(mob(MarshintinePassiveMobs.CHICKEN, 0, 0)) && MarshintineMinds.applies(mob(MarshintinePassiveMobs.DUCK, 0, 0))
                && !MarshintineMinds.applies(mob(MarshintinePassiveMobs.WISP, 0, 0)) && !MarshintineMinds.applies(mob(MarshintinePassiveMobs.ELDER_COO, 0, 0)));
        double sum = 0, sq = 0; boolean inRange = true; int n = 300;
        for (int i = 0; i < n; i++) { MarshintineMinds.Mind d = MarshintineMinds.born(mob(0, 0, 0), rng); for (float t : new float[]{d.bold, d.lively, d.social, d.curious}) if (t < 0 || t > 1) inRange = false; sum += d.bold; sq += d.bold * d.bold; }
        double mean = sum / n, sd = Math.sqrt(sq / n - mean * mean);
        check("personalities vary, within 0..1", inRange && sd > 0.12 && mean > 0.3 && mean < 0.7);
        MarshintineGameApp.MobEntity kid = mob(0, 0, 0); kid.baby = true;
        check("babies stay close to the herd", MarshintineMinds.born(kid, rng).social >= 0.75f);

        calmPlayer(100, 100);
        MarshintineGameApp.MobEntity a = mob(0, 0, 0); MarshintineMinds.Mind da = mind(a, 0.5f, 0.5f, 0.5f, 0.1f);
        for (int i = 0; i < 600; i++) MarshintineMinds.think(a, null, rng, List.of(a), 1f);
        check("hunger grows over minutes", da.hunger > 0.6f);
        a.state = 2; for (int i = 0; i < 60; i++) MarshintineMinds.think(a, null, rng, List.of(a), 0.1f);
        check("grazing eats it down", da.hunger < 0.6f);

        // senses
        MarshintineGameApp.MobEntity s = mob(0, 0, 0); s.yaw = 0;   /* facing -z */
        calmPlayer(0, -8);
        check("sees a player in front", MarshintineMinds.seesPlayer(s, null, 8));
        calmPlayer(0, 8);
        check("doesn't see one right behind", !MarshintineMinds.seesPlayer(s, null, 8));
        MarshintineMinds.player(0, 64, -10, false, true, 1f, 0f);
        check("a sneaking player is seen only half as far", !MarshintineMinds.seesPlayer(s, null, 10) && MarshintineMinds.seesPlayer(s, null, 6.5));

        // memory: hurt, flee, fear spreads to the shy
        calmPlayer(0, 3);
        MarshintineGameApp.MobEntity hurt = mob(0, 0, 0), shy = mob(0, 4, 0), bold = mob(0, -4, 0);
        MarshintineMinds.Mind dh = mind(hurt, 0.5f, 0.5f, 0.5f, 0.2f), ds = mind(shy, 0.05f, 0.5f, 0.5f, 0.2f), db = mind(bold, 1f, 0.5f, 0.5f, 0.2f);
        List<MarshintineGameApp.MobEntity> herd = List.of(hurt, shy, bold);
        MarshintineMinds.MARKS.clear();
        hurt.hurtTimer = 0.5f; MarshintineMinds.think(hurt, null, rng, herd, 0.05f);
        check("hurt: remembers it, runs away from the player, faster", dh.fear > 200 && hurt.state == 1 && hurt.targetZ < hurt.z - 4 && dh.speed() > 2f && dh.fleeing());
        check("a ! shows over it", MarshintineMinds.MARKS.stream().anyMatch(k -> k[4] == MarshintineMinds.MARK_ALARM));
        check("the fright spreads to the shy, less to the bold", ds.fleeing() && ds.alarm > db.alarm);
        check("frightened mood", MarshintineMinds.moodOf(dh) == MarshintineMinds.Mood.FRIGHTENED);
        check("too frightened for food (source)", src("MarshintinePassiveMobs.java").contains("if (mind != null && mind.fleeing() && mind.trust < 0.6f) tempting = false;"));

        // rushed by a sprinting player: the shy bolt, the bold stand and watch
        MarshintineGameApp.MobEntity sh = mob(0, 0, 0), bo = mob(0, 30, 0);
        MarshintineMinds.Mind dsh = mind(sh, 0.05f, 0.5f, 0.5f, 0.1f), dbo = mind(bo, 1f, 0.5f, 0.5f, 0.1f);
        MarshintineMinds.player(0, 64, -4.5, true, false, 1f, 0f); MarshintineMinds.pvx = 0; MarshintineMinds.pvz = 6;   /* running at the shy one */
        dsh.senseT = 0; MarshintineMinds.think(sh, null, rng, List.of(sh), 0.05f);
        MarshintineMinds.player(30, 64, -4.5, true, false, 1f, 0f); MarshintineMinds.pvx = 0; MarshintineMinds.pvz = 6;
        dbo.senseT = 0; MarshintineMinds.think(bo, null, rng, List.of(bo), 0.05f);
        check("rushed: the shy bolt, the bold only grow wary", dsh.fleeing() && !dbo.fleeing() && dbo.alarm > 0);
        MarshintineGameApp.MobEntity tr = mob(0, 60, 0); MarshintineMinds.Mind dtr = mind(tr, 0.05f, 0.5f, 0.5f, 0.1f);
        MarshintineMinds.fed(tr, rng); MarshintineMinds.fed(tr, rng);
        MarshintineMinds.player(60, 64, -4.5, true, false, 1f, 0f); MarshintineMinds.pvx = 0; MarshintineMinds.pvz = 6;
        dtr.senseT = 0; MarshintineMinds.think(tr, null, rng, List.of(tr), 0.05f);
        check("fed: content, trusting, and not spooked by a run", dtr.trust >= 0.5f && !dtr.fleeing() && MarshintineMinds.moodOf(dtr) == MarshintineMinds.Mood.CONTENT && dtr.hunger < 0.01f);

        // night: gather and sleep, Zz
        calmPlayer(200, 200); MarshintineMinds.daylight = 0.05f;
        MarshintineGameApp.MobEntity s1 = mob(0, 0, 100), s2 = mob(0, 3, 100);
        MarshintineMinds.Mind d1 = mind(s1, 0.5f, 0.5f, 0.8f, 0.1f); mind(s2, 0.5f, 0.5f, 0.8f, 0.1f);
        for (int i = 0; i < 80; i++) MarshintineMinds.think(s1, null, rng, List.of(s1, s2), 1f);
        MarshintineMinds.MARKS.clear(); s1.stateTimer = 0;
        check("tired at night beside the herd: falls asleep", MarshintineMinds.pick(s1, d1, null, rng) && d1.asleep && s1.state == 0);
        check("Zz over it", MarshintineMinds.MARKS.stream().anyMatch(k -> k[4] == MarshintineMinds.MARK_SLEEP) && MarshintineMinds.moodOf(d1) == MarshintineMinds.Mood.ASLEEP);
        MarshintineMinds.player(0, 64, 101.5, true, false, 0.05f, 0f); d1.senseT = 0; MarshintineMinds.think(s1, null, rng, List.of(s1, s2), 0.05f);
        check("a sprinting player close by wakes it", !d1.asleep);
        MarshintineGameApp.MobEntity far = mob(0, 0, 300), farMate = mob(0, 14, 300);
        MarshintineMinds.Mind df = mind(far, 0.5f, 0.5f, 0.9f, 0.1f); mind(farMate, 0.5f, 0.5f, 0.9f, 0.1f); df.tired = 0.8f;
        calmPlayer(500, 500); MarshintineMinds.daylight = 0.05f; df.senseT = 0; MarshintineMinds.think(far, null, rng, List.of(far, farMate), 0.05f);
        check("tired but far from the herd: walks to it first", MarshintineMinds.pick(far, df, null, rng) && !df.asleep && far.state == 1 && far.targetX > 4);
        MarshintineMinds.daylight = 1f; d1.asleep = true; d1.tired = 0.05f;
        check("wakes in the morning", MarshintineMinds.pick(s1, d1, null, rng) && !d1.asleep);

        // lonely and curious
        MarshintineGameApp.MobEntity lo = mob(0, 0, 500), mate = mob(0, 12, 500);
        MarshintineMinds.Mind dl = mind(lo, 0.5f, 0.5f, 0.9f, 0f); mind(mate, 0.5f, 0.5f, 0.9f, 0f);
        calmPlayer(900, 900);
        for (int i = 0; i < 400; i++) { dl.senseT = 0; MarshintineMinds.think(lo, null, rng, List.of(lo, mate), 0.25f); }
        check("lonely and sociable: goes back to the herd", dl.lonely > 0.5f && MarshintineMinds.pick(lo, dl, null, rng) && lo.state == 1 && lo.targetX > 7);
        MarshintineGameApp.MobEntity cu = mob(0, 0, 700); MarshintineMinds.Mind dc = mind(cu, 0.9f, 0.5f, 0.2f, 1f);
        calmPlayer(0, 692); dc.senseT = 0; MarshintineMinds.think(cu, null, rng, List.of(cu), 0.05f);
        boolean went = false; MarshintineMinds.MARKS.clear(); Random pr = new Random(99);
        for (int i = 0; i < 40 && !went; i++) { dc.curiousCool = 0; if (MarshintineMinds.pick(cu, dc, null, pr) && cu.state == 1 && Math.abs(Math.hypot(cu.targetX - 0, cu.targetZ - 692) - 3) < 0.01) went = true; }
        check("curious: comes to look at a still player, with a ?", went && MarshintineMinds.MARKS.stream().anyMatch(k -> k[4] == MarshintineMinds.MARK_CURIOUS));

        check("described", MarshintineMinds.describe(dsh).startsWith("shy,") && MarshintineMinds.describe(dsh).contains(" - "));
        MarshintineMinds.MARKS.clear(); MarshintineMinds.mark(cu, 1); MarshintineMinds.ageMarks(2f);
        check("marks fade", MarshintineMinds.MARKS.isEmpty());

        String pm = src("MarshintinePassiveMobs.java"), app = src("MarshintineGameApp.java");
        check("wired into the farm animals' thinking", pm.contains("MarshintineMinds.think(m, w, rng, worldMobs, dt)") && pm.contains("!MarshintineMinds.pick(m, mind, w, rng)") && pm.contains("wildSpeed *= mind.speed()"));
        check("the game tells them about the player, ages and draws marks, and shows a mind to a sneaking look", app.contains("MarshintineMinds.player(px, py, pz, spr, snk,") && app.contains("MarshintineMinds.ageMarks(dt)") && app.contains("MarshintineMinds.renderMarks(yaw)") && app.contains("MarshintineMinds.describe(md)"));
        check("feeding counts", src("MarshintineBreeding.java").split("MarshintineMinds.fed\\(m, app.worldRng\\)", -1).length == 3);

        System.out.println("V01219MindsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01219 MINDS CHECKS PASSED");
        System.exit(0);
    }
}
