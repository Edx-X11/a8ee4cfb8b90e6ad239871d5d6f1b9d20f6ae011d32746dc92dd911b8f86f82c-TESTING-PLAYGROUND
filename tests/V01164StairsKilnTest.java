package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.164 Stairs and Fire: stairs join into corners like Minecraft's; every kiln keeps its own slots and fire. */
public class V01164StairsKilnTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        MarshintineStorage.dimension = 0;
        // ---- joining, as a rule ----
        int[] none = {-1, -1, -1, -1};
        check("a lone stair stays straight", Arrays.equals(MarshintineMasonry.joinStair(0, d -> none[d]), new int[]{2, 0}));
        int[] backRight = {1, -1, -1, -1};   // behind a north stair: one facing east
        check("a crossways stair behind makes an outer corner", Arrays.equals(MarshintineMasonry.joinStair(0, d -> backRight[d]), new int[]{3, 0}));
        int[] backLeft = {3, -1, -1, -1};
        check("turned the other way, the corner turns too", Arrays.equals(MarshintineMasonry.joinStair(0, d -> backLeft[d]), new int[]{3, 3}));
        int[] frontRight = {-1, -1, 1, -1};
        check("a crossways stair in front makes an inner corner", Arrays.equals(MarshintineMasonry.joinStair(0, d -> frontRight[d]), new int[]{4, 0}));
        int[] frontLeft = {-1, -1, 3, -1};
        check("and the other inner corner", Arrays.equals(MarshintineMasonry.joinStair(0, d -> frontLeft[d]), new int[]{4, 3}));
        int[] sameWay = {0, -1, 2, -1};
        check("stairs in line don't turn", Arrays.equals(MarshintineMasonry.joinStair(0, d -> sameWay[d]), new int[]{2, 0}));
        int[] blocked = {1, 0, -1, 0};   // the side the corner would open to holds a stair like this one
        check("no corner where a stair beside would be broken by it", Arrays.equals(MarshintineMasonry.joinStair(0, d -> d == 0 ? 1 : d == 3 ? 0 : -1), new int[]{2, 0}));
        // the corner shapes stay true to their names
        MarshintineMasonry.Carve outer = MarshintineMasonry.stair(3, 0, 0, false, new int[]{3, 0});
        check("an outer corner stands tall only in its far corner (north-east)", outer.at(12, 12, 2) && !outer.at(3, 12, 2) && !outer.at(12, 12, 12) && outer.at(3, 2, 12));
        MarshintineMasonry.Carve inner = MarshintineMasonry.stair(3, 0, 0, false, new int[]{4, 0});
        check("an inner corner stands tall but for its near-left corner", inner.at(3, 12, 2) && inner.at(12, 12, 12) && !inner.at(3, 12, 12));
        check("both remember they are stairs, laid north", MarshintineMasonry.isAutoStair(outer) && MarshintineMasonry.laidFacing(outer) == 0 && MarshintineMasonry.laidFacing(inner) == 0);
        check("a corner breaks back into stairs", MarshintineMasonry.tagShape(MarshintineMasonry.breakDrops(outer).get(0)[2]) == 2);
        check("bench corner stairs (not laid as stairs) keep their shape", !MarshintineMasonry.isAutoStair(MarshintineMasonry.shaped(3, 0, 3, 0, false)));
        MarshintineMasonry.Carve up = MarshintineMasonry.stair(3, 0, 1, true, new int[]{2, 1});
        check("upside-down stairs know it", MarshintineMasonry.upsideDown(up) && !MarshintineMasonry.upsideDown(outer));
        // codes survive saving
        check("an auto stair's record survives saving", MarshintineMasonry.isAutoStair(MarshintineMasonry.decode(MarshintineMasonry.encode(outer))) && MarshintineMasonry.laidFacing(MarshintineMasonry.decode(MarshintineMasonry.encode(up))) == 1);

        // ---- joining, in a world ----
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        w.getOrCreateChunk(0, 0);
        int Y = 300;
        java.util.function.BiConsumer<int[], Integer> lay = (p, d) -> { MarshintineMasonry.put(p[0], Y, p[1], MarshintineMasonry.stair(3, 0, d, false, new int[]{2, d})); w.setBlock(p[0], Y, p[1], MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED); MarshintineMasonryPlay.restairAround(w, p[0], Y, p[1], true); };
        lay.accept(new int[]{5, 5}, 0);   // a north stair
        lay.accept(new int[]{5, 4}, 1);   // behind it, one facing east
        MarshintineMasonry.Carve c = MarshintineMasonry.get(5, Y, 5);
        check("laying a crossways stair behind turns the first into an outer corner", MarshintineMasonry.shapeOf(c.shape) == 3);
        // break it: the first goes back to straight
        MarshintineMasonry.put(5, Y, 4, null); w.setBlock(5, Y, 4, (byte) 0, 0); MarshintineMasonryPlay.restairAround(w, 5, Y, 4, false);
        check("breaking it straightens the first again", MarshintineMasonry.shapeOf(MarshintineMasonry.get(5, Y, 5).shape) == 2);
        lay.accept(new int[]{8, 8}, 0); lay.accept(new int[]{8, 9}, 3);   // in front of a north stair, one facing west
        check("a crossways stair in front makes an inner corner", MarshintineMasonry.shapeOf(MarshintineMasonry.get(8, Y, 8).shape) == 4);
        MarshintineMasonry.put(11, Y, 11, MarshintineMasonry.stair(3, 0, 0, true, new int[]{2, 0})); w.setBlock(11, Y, 11, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED);
        lay.accept(new int[]{11, 10}, 1);
        check("stairs only join others the same way up", MarshintineMasonry.shapeOf(MarshintineMasonry.get(11, Y, 11).shape) == 2);

        // ---- kilns ----
        Path tmp = Files.createTempDirectory("v01164");
        MarshintineKilns.open(tmp);
        BetaMenuSystem menu = new BetaMenuSystem(tmp);
        String k1 = MarshintineStorage.chestKey(2, Y, 2), k2 = MarshintineStorage.chestKey(4, Y, 2);
        w.setBlock(2, Y, 2, (byte) 8, 2); w.setBlock(4, Y, 2, (byte) 8, 0);
        MarshintineKilns.Box b1 = MarshintineKilns.box(k1);
        b1.ids[MarshintineKiln.IN_A] = 3; b1.counts[MarshintineKiln.IN_A] = 4; b1.ids[MarshintineKiln.FUEL] = 27; b1.counts[MarshintineKiln.FUEL] = 1;
        MarshintineKilns.World view = new MarshintineKilns.World() {
            public int id(int x, int y, int z) { return w.getBlockIfLoaded(x, y, z) & 0xFF; }
            public int meta(int x, int y, int z) { return w.getMeta(x, y, z); }
            public boolean loaded(int x, int z) { return w.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); }
            public void setMeta(int x, int y, int z, int m) { w.setMeta(x, y, z, m); }
        };
        menu.screen = BetaMenuSystem.Screen.IN_GAME;
        for (int i = 0; i < 50; i++) MarshintineKilns.tick(menu, view, 0.1f);   // five seconds away
        check("a kiln cooks while nobody looks at it", b1.ids[MarshintineKiln.OUT] == 25 && b1.counts[MarshintineKiln.OUT] >= 1);
        check("a burning kiln shows it in its state, keeping its facing", MarshintineKilns.lit(w.getMeta(2, Y, 2)) && MarshintineKilns.facing(w.getMeta(2, Y, 2)) == 2);
        check("a burning kiln lights the room", MarshintineLamps.emitAs(8, w.getMeta(2, Y, 2)) != 0 && MarshintineLamps.emitAs(8, 2) == 0);
        check("the other kiln has nothing in it", MarshintineKilns.peek(k2) == null && !MarshintineKilns.lit(w.getMeta(4, Y, 2)));
        // open the second, put something in, close: the first keeps its own
        MarshintineKilns.open(menu, k2); menu.screen = BetaMenuSystem.Screen.KILN_UI;
        check("opening a kiln shows its own slots", menu.kilnCounts[MarshintineKiln.IN_A] == 0);
        menu.kilnSlots[MarshintineKiln.IN_A] = 2; menu.kilnCounts[MarshintineKiln.IN_A] = 3;
        menu.screen = BetaMenuSystem.Screen.IN_GAME; MarshintineKilns.tick(menu, view, 0.01f);
        check("closing puts the slots back in that kiln", MarshintineKilns.peek(k2).counts[MarshintineKiln.IN_A] == 3 && menu.kilnCounts[MarshintineKiln.IN_A] == 0);
        MarshintineKilns.open(menu, k1);
        check("and the first kiln still holds its own", menu.kilnSlots[MarshintineKiln.OUT] == 25);
        menu.screen = BetaMenuSystem.Screen.IN_GAME; MarshintineKilns.tick(menu, view, 0.01f);
        // burn out
        for (int i = 0; i < 400; i++) MarshintineKilns.tick(menu, view, 0.1f);
        check("when its fire dies it goes dark", !MarshintineKilns.lit(w.getMeta(2, Y, 2)));
        // saving
        MarshintineKilns.save(menu);
        MarshintineKilns.open(null);
        check("a closed realm has no kilns", MarshintineKilns.peek(k1) == null);
        MarshintineKilns.open(tmp);
        check("kilns come back with the realm", MarshintineKilns.peek(k1) != null && MarshintineKilns.peek(k1).ids[MarshintineKiln.OUT] == 25 && MarshintineKilns.peek(k2).counts[MarshintineKiln.IN_A] == 3);
        // breaking spills
        List<int[]> spill = MarshintineKilns.broken(menu, k2);
        check("a broken kiln spills what it held and is forgotten", spill.size() == 1 && spill.get(0)[0] == 2 && spill.get(0)[1] == 3 && MarshintineKilns.peek(k2) == null);
        w.setBlock(4, Y, 2, (byte) 0, 0); MarshintineKilns.box(k2);
        MarshintineKilns.tick(menu, view, 0.01f);
        check("a kiln whose block is gone is forgotten", MarshintineKilns.peek(k2) == null);
        check("a kiln is placed with its mouth to you", MarshintineKilns.placeMeta(0) == 2 && MarshintineKilns.placeMeta(90) == 3);

        System.out.println("== V01164StairsKilnTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
