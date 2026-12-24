package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.102 Aerclouds: Springcloud throws you up, Driftcloud lets you sink like a feather. */
public class V01102AercloudsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final int HOST = MarshintineStates114.STONE_HOST;

    static int[] count(long seed, int r) {
        int[] k = new int[3];
        for (int cx = -r; cx < r; cx++) for (int cz = -r; cz < r; cz++) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
            MarshintineSky.generate(c, seed);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = MarshintineSky.LAYER_BASE; y < MarshintineSky.TOP; y++) {
                if ((c.get(x, y, z) & 0xFF) != HOST) continue;
                int m = c.meta(x, y, z);
                if (m == MarshintineSky.S_CLOUD) k[0]++; else if (m == MarshintineAerclouds.S_SPRING) k[1]++; else if (m == MarshintineAerclouds.S_DRIFT) k[2]++;
            }
        }
        return k;
    }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 157, "new realms generate at version 157 (aerclouds)");

        int plain = 0, spring = 0, drift = 0;
        for (int i = 0; i < 20000; i++) { int k = MarshintineAerclouds.bankKind(MarshintineSky.hash(seed, i, 3, 7)); if (k == MarshintineAerclouds.S_SPRING) spring++; else if (k == MarshintineAerclouds.S_DRIFT) drift++; else plain++; }
        System.out.println("  banks: " + plain + " plain, " + spring + " spring, " + drift + " drift");
        check(spring > 2000 && spring < 3000, "about one bank in eight is Springcloud");
        check(drift > 1300 && drift < 2100, "about one in twelve is Driftcloud");

        int[] k = count(seed, 10);
        System.out.println("  blocks in 400 chunks: " + k[0] + " cloud, " + k[1] + " spring, " + k[2] + " drift");
        check(k[1] > 0 && k[2] > 0 && k[0] > k[1] + k[2], "the Sky's banks hold both, among plenty of plain cloud");

        // Springcloud
        check(MarshintineAerclouds.bounceVy(-60, false) == MarshintineAerclouds.MAX_BOUNCE, "a long fall bounces you high, to a cap");
        check(MarshintineAerclouds.bounceVy(-5, false) == MarshintineAerclouds.MIN_BOUNCE, "a small drop still bounces you about five blocks");
        double v = MarshintineAerclouds.bounceVy(-25, false);
        check(v > MarshintineAerclouds.MIN_BOUNCE && v < 30, "in between, it gives back most of the fall (" + v + ")");
        check(MarshintineAerclouds.bounceVy(-20, true) == 0, "sneaking lands softly");
        check(MarshintineAerclouds.bounceVy(-0.5, false) == 0, "and standing on it does nothing");
        double h = MarshintineAerclouds.MIN_BOUNCE * MarshintineAerclouds.MIN_BOUNCE / (2 * 28.0);
        System.out.printf("  least bounce height about %.1f blocks%n", h);
        check(h > 4.5 && h < 6, "the least bounce lifts you about five blocks");

        // Driftcloud
        int feet = 100;
        java.util.function.IntUnaryOperator col = y -> y == 93 ? (HOST | (MarshintineAerclouds.S_DRIFT << 8)) : 0;
        check(MarshintineAerclouds.driftBelow(col, feet) == 6, "a Driftcloud seven blocks down is found (6 blocks of air above it)");
        check(MarshintineAerclouds.driftBelow(col, 110) == -1, "one far below is out of reach");
        java.util.function.IntUnaryOperator roofed = y -> y == 93 ? (HOST | (MarshintineAerclouds.S_DRIFT << 8)) : y == 96 ? MarshintineGameApp.STONE : 0;
        check(MarshintineAerclouds.driftBelow(roofed, feet) == -1, "stone in between blocks its warmth");
        check(MarshintineAerclouds.driftVy(-20, 3) == -MarshintineAerclouds.DRIFT_FALL, "falling towards it, you sink at three blocks a second");
        check(MarshintineAerclouds.driftVy(-1, 3) == -1 && MarshintineAerclouds.driftVy(8, 3) == 8, "slow falls and jumps are left alone");
        check(MarshintineAerclouds.driftVy(-20, -1) == -20, "no cloud below, no help");

        // blocks, items, recipes
        check(MarshintineSky.soft(HOST, MarshintineAerclouds.S_SPRING) && MarshintineSky.soft(HOST, MarshintineAerclouds.S_DRIFT), "landing on either never hurts");
        check(MarshintineStates114.dropFor(HOST, MarshintineAerclouds.S_SPRING) == MarshintineAerclouds.SPRING && MarshintineStates114.dropFor(HOST, MarshintineAerclouds.S_DRIFT) == MarshintineAerclouds.DRIFT, "they drop themselves");
        check(MarshintineStates114.cubeTile(HOST, MarshintineAerclouds.S_SPRING, 2) != null && MarshintineStates114.cubeTile(HOST, MarshintineAerclouds.S_DRIFT, 0) != null, "and have their own textures");
        check(MarshintinePumpkins.mineAs(HOST, MarshintineAerclouds.S_SPRING) == MarshintineGameApp.LEAVES, "they dig as quickly as cloud");
        MarshintineItemRegistry.ItemDef sp = MarshintineItemRegistry.get(MarshintineAerclouds.SPRING), dr = MarshintineItemRegistry.get(MarshintineAerclouds.DRIFT);
        check(sp != null && dr != null && sp.placeMeta == MarshintineAerclouds.S_SPRING && dr.placeMeta == MarshintineAerclouds.S_DRIFT, "items 554 and 555 place them again");
        check(MarshintineAerclouds.icon16(MarshintineAerclouds.SPRING) != null && MarshintineAerclouds.icon16(MarshintineAerclouds.DRIFT) != null, "with icons");
        int C = MarshintineSky.CLOUD, Z = MarshintineSky.ZEPHYRITE, S = MarshintineSky.SUNSHARD;
        check(Arrays.equals(MarshintineAerclouds.recipe(new int[]{C, C, Z, C, C, 0, 0, 0, 0}, 3, 3), new int[]{MarshintineAerclouds.SPRING, 4}), "four Cloudbank and a Zephyrite make four Springcloud");
        check(Arrays.equals(MarshintineAerclouds.recipe(new int[]{S, C, C, C, C}, 1, 5), new int[]{MarshintineAerclouds.DRIFT, 4}), "four Cloudbank and a Sunshard make four Driftcloud");
        check(MarshintineAerclouds.recipe(new int[]{C, C, C, Z}, 2, 2) == null && MarshintineAerclouds.recipe(new int[]{C, C, C, C, Z, S}, 2, 3) == null, "nothing else");
        String rec = Files.readString(Path.of("data/marshintine_recipes.rbis")), items = Files.readString(Path.of("data/marshintine_items.rbis"));
        check(rec.contains("marshintine:springcloud") && rec.contains("marshintine:driftcloud") && items.contains("id: 554") && items.contains("id: 555"), "the data pack lists them");

        // older realms
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 156; MarshintineTerrainGen.active = old;
        int[] ko = count(seed, 6);
        check(ko[1] == 0 && ko[2] == 0 && ko[0] > 0, "realms from before 0.1.102 keep plain clouds");
        MarshintineTerrainGen.active = st;

        System.out.println(fails == 0 ? "ALL " + n + " AERCLOUD CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
