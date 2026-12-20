package xyz.etworks.marshintine;
public class P15Test {
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) System.exit(1); }
    public static void main(String[] a) {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) w.getOrCreateChunk(x, z);
        // a flat test pad at y=70: stone floor, air above, a pool of water 5 blocks to the north (-Z)
        for (int x = -3; x <= 3; x++) for (int z = -12; z <= 3; z++) { w.setBlock(x, 69, z, (byte) 3); for (int y = 70; y < 80; y++) w.setBlock(x, y, z, (byte) 0); }
        for (int x = -2; x <= 2; x++) for (int z = -10; z <= -5; z++) w.setBlock(x, 69, z, (byte) 6);
        double px = 0.5, py = 70, pz = 0.5; float yawNorth = 0f, pitchDown = 20f;
        MarshintineFishingEngine.isLineCast = false;
        check(MarshintineFishingEngine.toggleCastOrReel(w, px, py, pz, yawNorth, pitchDown, 56) == null, "Pickarang (56) does not cast a fishing line");
        int[] r = MarshintineFishingEngine.toggleCastOrReel(w, px, py, pz, yawNorth, pitchDown, 139);
        check(r != null && MarshintineFishingEngine.isLineCast && MarshintineFishingEngine.bobberZ < -4, "fishing rod casts forward (yaw 0 = north) into the water in front (bobber z=" + String.format("%.1f", MarshintineFishingEngine.bobberZ) + ")");
        MarshintineFishingEngine.isLineCast = false;
        check(MarshintineFishingEngine.toggleCastOrReel(w, px, py, pz, 180f, pitchDown, 12) == null, "facing away from the water casts nothing (the old code cast behind you)");
        check(MarshintineFishingEngine.toggleCastOrReel(w, px, py, pz, yawNorth, pitchDown, 3) == null, "holding a block never casts or reels");
        // tilling
        w.setBlock(2, 69, 2, (byte) 1);
        check(!MarshintineFarmingEngine.tryTillSoil(w, 2, 69, 2, 17), "Rose Crystal Pickaxe (17) does not till");
        check(MarshintineFarmingEngine.tryTillSoil(w, 2, 69, 2, 19), "Stone Shovel (19) tills grass into farmland");
        w.setBlock(1, 69, 2, (byte) 1);
        check(MarshintineFarmingEngine.tryTillSoil(w, 1, 69, 2, MarshintineItemRegistry.byKey("wooden_hoe").id), "wooden hoe tills");
        // berry bush prunes and regrows instead of giving endless berries
        w.setBlock(-2, 70, 2, (byte) 101);
        int got = MarshintineForagingEngine.harvestBerryBush(w, -2, 70, 2);
        check(got >= 2 && w.getBlock(-2, 70, 2) == 100 && MarshintineForagingEngine.harvestBerryBush(w, -2, 70, 2) == 0, "berry bush gives " + got + " berries once, then must regrow");
        for (int i = 0; i < 70; i++) MarshintineForagingEngine.tick(1f, w);
        check(w.getBlock(-2, 70, 2) == 101, "berry bush regrows within 60 s");
        // waystones
        String s1 = MarshintineWaystoneEngine.interactWaystone(0, 70, -1);
        check(s1.startsWith("ATTUNED"), "crystal lamp attunes a waystone: " + s1);
        System.out.println("ALL P15 CHECKS PASSED");
    }
}
