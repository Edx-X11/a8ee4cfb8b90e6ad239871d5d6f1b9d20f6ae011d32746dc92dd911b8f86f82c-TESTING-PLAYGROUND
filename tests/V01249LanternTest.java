package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.249 lantern light keeps unaware night hunters off. */
public class V01249LanternTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        check("bright lamp light turns them back", MarshintineMonsterMinds.shuns(15) && MarshintineMonsterMinds.shuns(11) && MarshintineMonsterMinds.SHUN_LIGHT == 11);
        check("dim light doesn't", !MarshintineMonsterMinds.shuns(10) && !MarshintineMonsterMinds.shuns(0));
        double[] t = MarshintineMonsterMinds.turnedBack(10, 5, 14, 2);
        check("turned back the other way, as far", t[0] == 6 && t[1] == 8);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 120;
        for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) { for (int y = Y; y < Y + 8; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 3); }
        int lantern = -1; for (int b = 1; b < 256; b++) if (MarshintineBlockData.lightLevel(b) >= 14 && MarshintineBlockStates.emitsLight(b, 0)) { lantern = b; break; }
        w.setBlock(6, Y, 0, (byte) lantern);
        check("a lamp lights the ground by it, and not far off (lamps only, not the sun)", lantern > 0 && MarshintineHostiles.lightAt(w, 5, Y, 0, 0f) >= 11 && MarshintineHostiles.lightAt(w, -6, Y, 0, 0f) < 11);
        MarshintineGameApp.MobEntity d = MarshintineHostiles.create(MarshintineHostiles.DROVI, 0.5, Y, 0.5, new java.util.Random(1));
        d.state = MarshintinePassiveMobs.WANDER; d.targetX = 5.5; d.targetZ = 0.5;
        MarshintineMonsterMinds.avoidLamps(d, w);
        check("a Drovi wandering toward the lamp turns back", d.targetX < 0.5);
        double tx = d.targetX;
        MarshintineMonsterMinds.avoidLamps(d, w);
        check("and doesn't keep flipping (each target is looked at once)", d.targetX == tx);
        d.targetX = -5.5; d.targetZ = 0.5;
        MarshintineMonsterMinds.avoidLamps(d, w);
        check("wandering into the dark it carries on", d.targetX == -5.5);
        d.state = MarshintinePassiveMobs.IDLE; d.targetX = 5.5;
        MarshintineMonsterMinds.avoidLamps(d, w);
        check("standing about it doesn't care", d.targetX == 5.5);
        String g = src("MarshintineHostiles.java");
        check("only while it isn't hunting", g.contains("if (MarshintineMonsterMinds.senses(m.kind)) MarshintineMonsterMinds.avoidLamps(m, w);") && g.indexOf("avoidLamps(m, w)") < g.indexOf("m.driven = true; m.state = 3; m.targetX = px; m.targetZ = pz;"));
        System.out.println("V01249LanternTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01249 LANTERN CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
