package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.250 cave dwellers see in the dark by your light. */
public class V01250CaveEyesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static boolean finds(InfiniteChunkWorld w, int kind, double px, double pz) {
        MarshintineGameApp.MobEntity m = MarshintineHostiles.create(kind, 0.5, Y, 0.5, new java.util.Random(3));
        return MarshintineMonsterMinds.hunts(m, w, px, Y, pz, Math.hypot(px - 0.5, pz - 0.5), 0.3f);
    }
    static final int Y = 400;
    public static void main(String[] args) throws Exception {
        int G = MarshintineHostiles.GAUNT_MINER, C = MarshintineHollowBiomes.CRAWLER;
        check("the Gaunt Miner and Mould Crawler are cave dwellers; the Drovi isn't", MarshintineMonsterMinds.caveDweller(G) && MarshintineMonsterMinds.caveDweller(C) && !MarshintineMonsterMinds.caveDweller(MarshintineHostiles.DROVI));
        check("in the dark they see only close by", MarshintineMonsterMinds.sightRange(G, false, false) == 6 && MarshintineMonsterMinds.sightRange(G, true, false) == 3);
        check("you glow, they see you far off, sneaking or not", MarshintineMonsterMinds.sightRange(C, false, true) == 24 && MarshintineMonsterMinds.sightRange(C, true, true) == 24);
        check("others' eyes are as before", MarshintineMonsterMinds.sightRange(MarshintineHostiles.DROVI, false, true) == 16 && MarshintineMonsterMinds.sightRange(MarshintineHostiles.DROVI, true, false) == 8);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -3; x <= 2; x++) for (int z = -3; z <= 2; z++) w.getOrCreateChunk(x, z);
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) { w.setBlock(x, Y - 1, z, (byte) 3); for (int y = Y; y < Y + 8; y++) w.setBlock(x, y, z, (byte) 0); }
        MarshintineHostiles.playerMoving = false; MarshintineHostiles.playerSneaking = false; MarshintineMinds.psprint = false;
        MarshintineMonsterMinds.playerCarriesLight = false;
        check("a still player in the dark 12 blocks off goes unseen by a Gaunt Miner", !finds(w, G, 12.5, 0.5));
        check("but a Drovi sees them", finds(w, MarshintineHostiles.DROVI, 12.5, 0.5));
        check("still in the dark, 4 blocks off, it sees them", finds(w, G, 4.5, 0.5));
        MarshintineMonsterMinds.playerCarriesLight = true;
        check("a light in hand shows them at 20 blocks", finds(w, G, 20.5, 0.5));
        MarshintineHostiles.playerSneaking = true;
        check("sneaking doesn't hide a light", finds(w, C, 20.5, 0.5));
        check("but not past 24", !finds(w, C, 26.5, 0.5));
        MarshintineHostiles.playerSneaking = false;
        MarshintineMonsterMinds.playerCarriesLight = false;
        int lantern = -1; for (int b = 1; b < 256; b++) if (MarshintineBlockData.lightLevel(b) >= 14 && MarshintineBlockStates.emitsLight(b, 0)) { lantern = b; break; }
        w.setBlock(-14, Y, 1, (byte) lantern);
        check("standing in lamp light shows them too", lantern > 0 && finds(w, G, -14.5, 0.5));
        String g = src("MarshintineGameApp.java");
        check("the game says when you hold a light", g.contains("MarshintineMonsterMinds.playerCarriesLight = held > 0 && (MarshintineHollowBelow.heldLight(held) != null || MarshintineDynamicLights.itemLight(held) != null);"));
        System.out.println("V01250CaveEyesTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01250 CAVE EYES CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
