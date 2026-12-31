package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.248 monster minds: the Mould Crawler, and reading a monster. */
public class V01248MonsterReadTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        check("the Mould Crawler has to sense you too", MarshintineMonsterMinds.senses(MarshintineHollowBiomes.CRAWLER) && MarshintineMonsterMinds.senses(MarshintineHostiles.DROVI));
        check("the Spore Drifter (it floats, with its own rules) doesn't", !MarshintineMonsterMinds.senses(MarshintineHollowBiomes.DRIFTER));
        MarshintineMonsterMinds.Sense s = new MarshintineMonsterMinds.Sense();
        check("a creature that hasn't sensed you reads unaware", "unaware of you".equals(MarshintineMonsterMinds.describe(s)) && "unaware of you".equals(MarshintineMonsterMinds.describe((MarshintineMonsterMinds.Sense) null)));
        MarshintineMonsterMinds.note(s, 1, 2, 3);
        check("one that senses you reads hunting", "hunting you".equals(MarshintineMonsterMinds.describe(s)));
        MarshintineMonsterMinds.step(s, 3f);
        check("one that's lost you reads searching", "searching where it last sensed you".equals(MarshintineMonsterMinds.describe(s)));
        s.retreat = 2f;
        check("one backing off says so", "backing off".equals(MarshintineMonsterMinds.describe(s)));
        MarshintineMonsterMinds.step(s, 30f);
        check("and once it's forgotten you, unaware again", "unaware of you".equals(MarshintineMonsterMinds.describe(s)));
        String g = src("MarshintineGameApp.java");
        check("sneak and look at one to read it, like an animal", g.contains("String mindLine = md != null ? MarshintineMinds.describe(md) : MarshintineMonsterMinds.readable(am) ? MarshintineMonsterMinds.describe(am) : null;")
                && g.contains("if (mindLine != null) {"));
        check("nothing to read on creatures with their own rules", !MarshintineMonsterMinds.readable(null));
        System.out.println("V01248MonsterReadTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01248 MONSTER READ CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
