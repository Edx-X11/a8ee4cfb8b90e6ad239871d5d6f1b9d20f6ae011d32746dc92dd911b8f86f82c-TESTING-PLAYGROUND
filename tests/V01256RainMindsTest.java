package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.256 Highland Minds mind the rain. */
public class V01256RainMindsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double y, double z) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, y, z); m.yaw = 0; return m; }
    static MarshintineMinds.Mind mind(MarshintineGameApp.MobEntity m) { MarshintineMinds.Mind d = MarshintineMinds.born(m, new Random(1)); d.hunger = 0; d.tired = 0; d.social = 0.5f; MarshintineMinds.MINDS.put(m, d); return d; }
    public static void main(String[] args) throws Exception {
        boolean keep = MarshintineHostiles.raining;
        try {
            check("hens, hares, squirrels, foxes and wildcats shelter", MarshintineMinds.rainWay(MarshintinePassiveMobs.CHICKEN) == MarshintineMinds.RainWay.SHELTER && MarshintineMinds.rainWay(MarshintineFauna.HARE) == MarshintineMinds.RainWay.SHELTER
                    && MarshintineMinds.rainWay(MarshintineFauna.SQUIRREL) == MarshintineMinds.RainWay.SHELTER && MarshintineMinds.rainWay(MarshintineFauna.FOX) == MarshintineMinds.RainWay.SHELTER && MarshintineMinds.rainWay(MarshintineFauna.WILDCAT) == MarshintineMinds.RainWay.SHELTER);
            check("the Coo, the Baa, deer and goats huddle", MarshintineMinds.rainWay(MarshintinePassiveMobs.COO) == MarshintineMinds.RainWay.HUDDLE && MarshintineMinds.rainWay(MarshintinePassiveMobs.BAA) == MarshintineMinds.RainWay.HUDDLE
                    && MarshintineMinds.rainWay(MarshintineWildlife.DEER) == MarshintineMinds.RainWay.HUDDLE && MarshintineMinds.rainWay(MarshintineGoats.GOAT) == MarshintineMinds.RainWay.HUDDLE);
            check("ducks love it; wolves, seals and puffins pay it no mind", MarshintineMinds.rainWay(MarshintinePassiveMobs.DUCK) == MarshintineMinds.RainWay.DABBLE && MarshintineMinds.rainWay(MarshintineWildlife.WOLF) == MarshintineMinds.RainWay.NONE
                    && MarshintineMinds.rainWay(MarshintineWildlife.SEAL) == MarshintineMinds.RainWay.NONE && MarshintineMinds.rainWay(MarshintineWildlife.PUFFIN) == MarshintineMinds.RainWay.NONE);
            InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
            int Y = 400;
            for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) { w.setBlock(x, Y - 1, z, (byte) 1); for (int y = Y; y < Y + 12; y++) w.setBlock(x, y, z, (byte) 0); }
            for (int x = 3; x <= 9; x++) for (int z = -3; z <= 3; z++) w.setBlock(x, Y + 3, z, (byte) 10);   /* a roof of planks */
            MarshintineMinds.player(40, Y, 40, false, false, 1f, 0f);
            MarshintineHostiles.raining = true;
            MarshintineGameApp.MobEntity hen = mob(MarshintinePassiveMobs.CHICKEN, 0.5, Y, 0.5); MarshintineMinds.Mind dh = mind(hen);
            Random rng = new Random(3);
            boolean went = false;
            for (int i = 0; i < 20 && !went; i++) { MarshintineMinds.pick(hen, dh, w, rng); went = hen.state == 1 && hen.targetX >= 2.5 && hen.targetX <= 10 && hen.targetZ >= -3.5 && hen.targetZ <= 4; }
            check("in the rain a hen in the open runs for the roof", went && "running for shelter".equals(dh.weather));
            MarshintineGameApp.MobEntity hen2 = mob(MarshintinePassiveMobs.CHICKEN, 6.5, Y, 0.5); MarshintineMinds.Mind dh2 = mind(hen2);
            check("under the roof it waits the shower out", MarshintineMinds.pick(hen2, dh2, w, rng) && hen2.state == 0 && "sheltering from the rain".equals(dh2.weather));
            check("and the readout says so", MarshintineMinds.describe(dh2).endsWith(", sheltering from the rain"));
            MarshintineGameApp.MobEntity coo = mob(MarshintinePassiveMobs.COO, -10.5, Y, 0.5); MarshintineMinds.Mind dc = mind(coo); dc.mateDist = 8; dc.herdX = -2; dc.herdZ = 0.5;
            check("a Coo away from the herd bunches up", MarshintineMinds.pick(coo, dc, w, rng) && coo.state == 1 && Math.abs(coo.targetX + 2) < 1.5 && "huddling in the rain".equals(dc.weather));
            MarshintineGameApp.MobEntity duck = mob(MarshintinePassiveMobs.DUCK, -5.5, Y, -8.5); MarshintineMinds.Mind dd = mind(duck); dd.contentT = 0;
            MarshintineMinds.pick(duck, dd, w, rng);
            check("a duck in the rain is content", dd.contentT > 0 && "enjoying the rain".equals(dd.weather));
            MarshintineHostiles.raining = false;
            MarshintineGameApp.MobEntity hen3 = mob(MarshintinePassiveMobs.CHICKEN, 0.5, Y, 0.5); MarshintineMinds.Mind dh3 = mind(hen3);
            MarshintineMinds.pick(hen3, dh3, w, rng);
            w.setBlock(-12, Y + 4, -12, (byte) 5);
            check("a tree's leaves are cover now (they weren't for the night animals' shade), open sky isn't", MarshintineMinds.sheltered(w, -11.5, Y + 1.2, -11.5) && MarshintineMinds.sheltered(w, 5.5, Y + 1.2, 0.5) && !MarshintineMinds.sheltered(w, -8.5, Y + 1.2, 8.5));
            check("in dry weather none of it", dh3.weather == null && !MarshintineMinds.describe(dh2).contains("rain"));
        } finally { MarshintineHostiles.raining = keep; }
        System.out.println("V01256RainMindsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01256 RAIN MINDS CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
