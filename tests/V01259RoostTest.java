package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.259 hens go to roost at night, and a roosting hen lays sooner. */
public class V01259RoostTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double y, double z) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, y, z); m.yaw = 0; return m; }
    static MarshintineMinds.Mind mind(MarshintineGameApp.MobEntity m, float tired) { MarshintineMinds.Mind d = MarshintineMinds.born(m, new Random(1)); d.hunger = 0; d.tired = tired; d.social = 0.5f; MarshintineMinds.MINDS.put(m, d); return d; }
    public static void main(String[] args) throws Exception {
        boolean keepR = MarshintineHostiles.raining, keepS = MarshintineMinds.snowing;
        try {
            MarshintineHostiles.raining = false; MarshintineMinds.snowing = false;
            InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
            int Y = 400;
            for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) { w.setBlock(x, Y - 1, z, (byte) 1); for (int y = Y; y < Y + 12; y++) w.setBlock(x, y, z, (byte) 0); }
            for (int x = 3; x <= 9; x++) for (int z = -3; z <= 3; z++) w.setBlock(x, Y + 3, z, (byte) 10);   /* a hen house roof */
            MarshintineMinds.player(40, Y, 40, false, false, 0.05f, 0f);   /* night */
            Random rng = new Random(9);
            MarshintineGameApp.MobEntity hen = mob(MarshintinePassiveMobs.CHICKEN, 0.5, Y, 0.5); MarshintineMinds.Mind dh = mind(hen, 0.5f);
            boolean went = false;
            for (int i = 0; i < 20 && !went; i++) { MarshintineMinds.pick(hen, dh, w, rng); went = hen.state == 1 && hen.targetX >= 2.5 && hen.targetX <= 10 && hen.targetZ >= -3.5 && hen.targetZ <= 4; }
            check("at night a hen out in the open heads for the hen house", went && !dh.asleep);
            MarshintineGameApp.MobEntity hen2 = mob(MarshintinePassiveMobs.CHICKEN, 6.5, Y, 0.5); MarshintineMinds.Mind d2 = mind(hen2, 0.5f);
            check("under it she goes to roost", MarshintineMinds.pick(hen2, d2, w, rng) && d2.asleep && d2.roost && MarshintineMinds.roosting(hen2));
            check("and the readout says so", MarshintineMinds.describe(d2).contains(" - roosting"));
            MarshintineGameApp.MobEntity coo = mob(MarshintinePassiveMobs.COO, 0.5, Y, 6.5); MarshintineMinds.Mind dc = mind(coo, 0.5f);
            MarshintineMinds.pick(coo, dc, w, rng);
            check("only hens roost", !dc.roost && !MarshintineMinds.roosting(coo));
            check("a roosting hen lays half again as often", MarshintineMinds.ROOST_LAY == 1.5f);
            MarshintineMinds.player(40, Y, 40, false, false, 1f, 0f);   /* morning */
            d2.tired = 0f; MarshintineMinds.pick(hen2, d2, w, rng);
            check("come morning she's up and off the roost", !d2.asleep && !d2.roost && !MarshintineMinds.roosting(hen2));
            String pm = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintinePassiveMobs.java"));
            check("the egg timer runs faster at roost", pm.contains("m.eggTimer -= dt * (MarshintineMinds.roosting(m) ? MarshintineMinds.ROOST_LAY : 1f);"));
        } finally { MarshintineHostiles.raining = keepR; MarshintineMinds.snowing = keepS; }
        System.out.println("V01259RoostTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01259 ROOST CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
