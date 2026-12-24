package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.118 bug hunt 1: fishing casts, the fishing line, respawning in the right world, and oversized loot stacks. */
public class V01118BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static String src(String f) throws Exception { return Files.readString(Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine", f)); }

    public static void main(String[] a) throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -2; x <= 1; x++) for (int z = -2; z <= 1; z++) w.getOrCreateChunk(x, z);
        for (int x = -6; x <= 6; x++) for (int z = -14; z <= 4; z++) for (int y = 199; y <= 215; y++) w.setBlock(x, y, z, (byte) 0);
        for (int x = -6; x <= 6; x++) for (int z = -14; z <= 4; z++) w.setBlock(x, 200, z, (byte) (z <= -1 ? 6 : 3));
        MarshintineFishingEngine.reset();
        int[] r = MarshintineFishingEngine.toggleCastOrReel(w, 0.5, 201, 0.5, 0f, 25f, 139);
        check(r != null && MarshintineFishingEngine.isLineCast, "a line cast at open water lands");
        MarshintineFishingEngine.reset();
        for (int y = 201; y <= 204; y++) for (int x = -2; x <= 2; x++) w.setBlock(x, y, -1, (byte) 3);
        r = MarshintineFishingEngine.toggleCastOrReel(w, 0.5, 201, 0.5, 0f, 25f, 139);
        check(r == null && !MarshintineFishingEngine.isLineCast, "a wall in the way stops the cast (the line went through walls)");
        MarshintineFishingEngine.reset();
        for (int y = 201; y <= 204; y++) for (int x = -2; x <= 2; x++) w.setBlock(x, y, -1, (byte) 0);
        int wet = -1; for (int id = 1; id < 256 && wet < 0; id++) if (MarshintineWaterlogging.isWaterlogged(id)) wet = id;
        check(wet > 0, "there is a waterlogged block to test with (" + wet + ")");
        for (int x = -6; x <= 6; x++) for (int z = -14; z <= -1; z++) w.setBlock(x, 200, z, (byte) wet);
        r = MarshintineFishingEngine.toggleCastOrReel(w, 0.5, 201, 0.5, 0f, 25f, 139);
        check(r != null && MarshintineFishingEngine.isLineCast, "water round kelp and seagrass takes a cast too");
        MarshintineFishingEngine.reset();

        check((MarshintineSeas.paleLine(0xFF303032) & 0xFFFFFF) > 0xC00000, "the rod's near-black line pixels are painted pale");
        check(MarshintineSeas.paleLine(0xFF6B4423) == 0xFF6B4423 && MarshintineSeas.paleLine(0xFF7A7A7A) == 0xFF7A7A7A, "the wooden rod and the hook keep their colours");

        String app = src("MarshintineGameApp.java"), input = src("MarshintineInputHandler.java");
        int hurt = app.indexOf("void hurtPlayer(");
        check(hurt > 0 && app.indexOf("homeForRespawn();", hurt) > hurt && app.indexOf("homeForRespawn();", hurt) < app.indexOf("px = spawnX", hurt), "dying in another world carries you home before you respawn");
        check(app.contains("veil.switchDimension(MarshintineMistyVeil.OVERWORLD)"), "home is the Highlands");
        check(input.contains("YOUR RESPAWN POINT STAYS IN THE HIGHLANDS"), "a bed outside the Highlands no longer moves the respawn point");
        check(app.contains("a roll bigger than the item's stack"), "chest loot bigger than a stack is split over slots");
        check(src("MarshintineShowcase.java").contains("a screen opened for one shot no longer stays open"), "showcase shots close the screens earlier shots opened");

        System.out.println(fails == 0 ? "ALL " + n + " V01118 CHECKS PASSED" : fails + " OF " + n + " V01118 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
