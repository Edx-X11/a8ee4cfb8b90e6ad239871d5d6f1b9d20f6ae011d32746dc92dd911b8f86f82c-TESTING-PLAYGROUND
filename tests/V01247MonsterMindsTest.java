package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.247 Highland Minds for monsters. */
public class V01247MonsterMindsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        int DR = MarshintineHostiles.DROVI, SK = MarshintineHostiles.SKELETON;
        check("the night hunters think this way", MarshintineMonsterMinds.senses(DR) && MarshintineMonsterMinds.senses(SK) && MarshintineMonsterMinds.senses(MarshintineHostiles.DRAGGS)
                && MarshintineMonsterMinds.senses(MarshintineHostiles.BOG_SLIME) && MarshintineMonsterMinds.senses(MarshintineHostiles.GAUNT_MINER) && MarshintineMonsterMinds.senses(MarshintineHostiles.CRAG_SPIDER));
        check("bosses and the special creatures keep their own rules", !MarshintineMonsterMinds.senses(MarshintineHostiles.PALESKEER) && !MarshintineMonsterMinds.senses(MarshintineHostiles.PALE_MINER)
                && !MarshintineMonsterMinds.senses(MarshintineHostiles.LOST_MINER) && !MarshintineMonsterMinds.senses(MarshintineOldKeeps.WARDEN));
        check("seen in the open within 16 blocks", MarshintineMonsterMinds.sensed(15, true, false, false, false) && !MarshintineMonsterMinds.sensed(17, true, false, false, false));
        check("not through rock, standing still", !MarshintineMonsterMinds.sensed(10, false, false, false, false));
        check("sneaking halves how far it sees", MarshintineMonsterMinds.sensed(7.5, true, true, true, false) && !MarshintineMonsterMinds.sensed(9, true, true, true, false));
        check("it hears footsteps through rock within 7, sprinting within 14", MarshintineMonsterMinds.sensed(6, false, true, false, false) && !MarshintineMonsterMinds.sensed(9, false, true, false, false)
                && MarshintineMonsterMinds.sensed(13, false, true, false, true) && !MarshintineMonsterMinds.sensed(15, false, true, false, true));
        check("sneaking is silent", !MarshintineMonsterMinds.sensed(4, false, true, true, false) && MarshintineMonsterMinds.hearRange(true, true, true) == 0);
        check("right beside it, it always knows", MarshintineMonsterMinds.sensed(2, false, false, true, false));
        MarshintineMonsterMinds.Sense s = new MarshintineMonsterMinds.Sense();
        check("a new mind knows nothing", !MarshintineMonsterMinds.remembers(s) && !MarshintineMonsterMinds.searching(s));
        MarshintineMonsterMinds.note(s, 10, 70, -4);
        check("once sensed it remembers where, and is hunting not searching", MarshintineMonsterMinds.remembers(s) && !MarshintineMonsterMinds.searching(s) && s.lx == 10 && s.ly == 70 && s.lz == -4);
        MarshintineMonsterMinds.step(s, 2f);
        check("out of sense it searches where you were", MarshintineMonsterMinds.remembers(s) && MarshintineMonsterMinds.searching(s));
        MarshintineMonsterMinds.step(s, MarshintineMonsterMinds.MEMORY);
        check("and gives up after its memory runs out", !MarshintineMonsterMinds.remembers(s) && !MarshintineMonsterMinds.searching(s) && MarshintineMonsterMinds.MEMORY == 12f);
        MarshintineMonsterMinds.Sense h = new MarshintineMonsterMinds.Sense();
        check("living ones back off when badly hurt", MarshintineMonsterMinds.startsRetreat(h, MarshintineHostiles.CRAG_SPIDER, 3, 16) && MarshintineMonsterMinds.startsRetreat(h, MarshintineHostiles.LOST_MINER, 4, 20));
        check("not while healthy, not when dead", !MarshintineMonsterMinds.startsRetreat(h, MarshintineHostiles.CRAG_SPIDER, 10, 16) && !MarshintineMonsterMinds.startsRetreat(h, MarshintineHostiles.CRAG_SPIDER, 0, 16));
        check("the undead and slimes fight on", !MarshintineMonsterMinds.startsRetreat(h, DR, 1, 20) && !MarshintineMonsterMinds.startsRetreat(h, SK, 1, 20) && !MarshintineMonsterMinds.startsRetreat(h, MarshintineHostiles.BOG_SLIME, 1, 16));
        h.retreated = true;
        check("and only once", !MarshintineMonsterMinds.startsRetreat(h, MarshintineHostiles.CRAG_SPIDER, 3, 16));
        String g = src("MarshintineHostiles.java"), mm = src("MarshintineMonsterMinds.java");
        check("the hunters' old eighteen-block sense is replaced for them", g.contains("default -> { if (MarshintineMonsterMinds.senses(m.kind)) return MarshintineMonsterMinds.hunts(m, w, px, py, pz, dist, dt);")
                && g.contains("return m.anger > 0 || (!bright && MarshintineMonsterMinds.hunts(m, w, px, py, pz, dist, dt));"));
        check("searching goes to where you were, looks about there, and never strikes at empty air", g.contains("if (search) { px = sense.lx; py = sense.ly; pz = sense.lz;") && g.contains("/* there, it looks about */")
                && g.contains("boolean close = !search && dist < reach") && g.contains("if (search) return 1.0;") && g.contains("if (!search && dist < 4.5 && dist > 2.0"));
        check("whoever hits it is found, one that finds you calls its kind, sight is checked a few times a second", mm.contains("if (m.hurtTimer > 0.3f) note(s, px, py, pz);")
                && mm.contains("if (fresh) alarm(m, px, py, pz, flatDist);") && mm.contains("o.kind != m.kind") && MarshintineMonsterMinds.LOOK_EVERY == 0.25f);
        check("backing off heads away from you", g.contains("if (MarshintineMonsterMinds.retreating(m, dt)) { m.driven = true; m.state = 3; m.path = null; m.targetX = m.x - dx * 2; m.targetZ = m.z - dz * 2; return 1.3; }"));
        System.out.println("V01247MonsterMindsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01247 MONSTER MINDS CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
