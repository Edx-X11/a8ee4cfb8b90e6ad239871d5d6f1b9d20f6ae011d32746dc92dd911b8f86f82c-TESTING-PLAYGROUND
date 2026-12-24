package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.103 the Crokelins: crowded fields of tall, sheer isles, and a Sky where the sun never sets. */
public class V01103CrokelinsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 158, "new realms generate at version 158 (Crokelins)");

        int regions = 0, fields = 0;
        for (int rx = -20; rx < 20; rx++) for (int rz = -20; rz < 20; rz++) { regions++; if (MarshintineCrokelins.heart(seed, rx, rz) != null) fields++; }
        System.out.println("  fields: " + fields + " of " + regions + " regions");
        check(fields > regions * 0.22 && fields < regions * 0.38, "about three regions in ten hold a Crokelin field");
        check(MarshintineCrokelins.strength(seed, 0, 0) == 0 && MarshintineCrokelins.strength(seed, 150, -120) == 0, "never round the home isle");
        MarshintineSky.Isle home = MarshintineSky.isle(seed, 0, 0, 7);
        check(home != null && !home.crokelin() && home.r() == 34, "the home isle is as it was");

        // find a field's heart and compare its isles with ordinary sky
        int[] heart = null;
        for (int rx = -6; rx < 6 && heart == null; rx++) for (int rz = -6; rz < 6 && heart == null; rz++) heart = MarshintineCrokelins.heart(seed, rx, rz);
        check(heart != null, "a field is near spawn");
        System.out.println("  field heart at " + heart[0] + ", " + heart[1]);
        check(MarshintineCrokelins.strength(seed, heart[0], heart[1]) > 0.99, "strongest at its heart");
        check(MarshintineCrokelins.strength(seed, heart[0] + 400, heart[1]) < MarshintineCrokelins.strength(seed, heart[0] + 100, heart[1]) || MarshintineCrokelins.strength(seed, heart[0] + 400, heart[1]) == 0, "fading towards its rim");

        int ccx = Math.floorDiv(heart[0], MarshintineSky.CELL), ccz = Math.floorDiv(heart[1], MarshintineSky.CELL);
        int crok = 0, cells = 0, deepest = 0, tallest = 0; long massC = 0, massN = 0; boolean onlyThird = true, inSky = true;
        List<MarshintineSky.Isle> ci = new ArrayList<>();
        for (int cx = ccx - 1; cx <= ccx + 1; cx++) for (int cz = ccz - 1; cz <= ccz + 1; cz++) for (int l = 0; l < MarshintineSky.LAYERS; l++) {
            if (MarshintineCrokelins.strength(seed, cx * MarshintineSky.CELL + MarshintineSky.CELL / 2, cz * MarshintineSky.CELL + MarshintineSky.CELL / 2) < 0.6) continue;   // the field's strong middle
            if (l % 3 == 0) cells++;
            MarshintineSky.Isle i = MarshintineSky.isle(seed, cx, cz, l);
            if (i == null) continue;
            if (l % 3 != 0) onlyThird = false;
            if (!i.crokelin()) continue;
            crok++; ci.add(i);
            deepest = Math.max(deepest, i.depth()); tallest = Math.max(tallest, i.rise());
            for (int x = i.x() - i.r() - 8; x <= i.x() + i.r() + 8; x += 2) for (int z = i.z() - i.r() - 8; z <= i.z() + i.r() + 8; z += 2) {
                int[] c = MarshintineSky.column(i, x, z); if (c == null) continue;
                massC += c[1] - c[0]; if (c[1] >= MarshintineSky.TOP || c[0] < MarshintineSky.LOWEST - 200) inSky = false;
            }
        }
        System.out.println("  at the heart: " + crok + " Crokelins in " + cells + " cell-layers, deepest " + deepest + ", highest terraces " + tallest);
        check(onlyThird, "only every third layer grows isles there");
        check(cells > 0 && crok >= cells * 0.7, "and nearly every cell on those layers holds one (crowded)");
        check(deepest >= 90 && deepest <= MarshintineCrokelins.MAX_DEPTH + 5, "Crokelins hang deep (" + deepest + " blocks)");
        check(tallest >= 15 && tallest <= MarshintineCrokelins.MAX_RISE, "with terraces rising up to " + MarshintineCrokelins.MAX_RISE + " blocks");
        check(inSky, "all inside the Sky's height");

        // ordinary sky for comparison
        int far = 0; double far0 = 0;
        for (int cx = -40; cx < 40 && far < 1; cx++) for (int cz = -40; cz < 40 && far < 1; cz++) {
            int x = cx * MarshintineSky.CELL + 56, z = cz * MarshintineSky.CELL + 56;
            if (Math.hypot(x, z) < 400 || MarshintineCrokelins.strength(seed, x, z) > 0 || MarshintineCrokelins.strength(seed, x + 300, z) > 0 || MarshintineCrokelins.strength(seed, x - 300, z) > 0 || MarshintineCrokelins.strength(seed, x, z + 300) > 0 || MarshintineCrokelins.strength(seed, x, z - 300) > 0) continue;
            for (int ax = cx - 1; ax <= cx + 1; ax++) for (int az = cz - 1; az <= cz + 1; az++) for (int l = 0; l < MarshintineSky.LAYERS; l++) {
                MarshintineSky.Isle i = MarshintineSky.isle(seed, ax, az, l);
                if (i == null) continue;
                if (i.crokelin()) far0 = -1;
                for (int x2 = i.x() - i.r() - 8; x2 <= i.x() + i.r() + 8; x2 += 2) for (int z2 = i.z() - i.r() - 8; z2 <= i.z() + i.r() + 8; z2 += 2) { int[] c = MarshintineSky.column(i, x2, z2); if (c != null) massN += c[1] - c[0]; }
            }
            far++;
        }
        System.out.println("  rock in nine cells: field " + massC + ", ordinary sky " + massN);
        check(far0 == 0 && massN > 0, "ordinary sky has no Crokelins");
        check(massC > massN * 1.3, "a field holds far more rock than ordinary sky (denser)");

        // shape: sheer walls and stepped tops
        MarshintineSky.Isle big = ci.get(0);
        for (MarshintineSky.Isle i : ci) if (i.depth() > big.depth()) big = i;
        int[] mid = MarshintineSky.column(big, big.x(), big.z());
        int[] edge = null;
        for (int d = big.r(); d > 0 && edge == null; d--) edge = MarshintineSky.column(big, big.x() + d, big.z());
        System.out.println("  centre column " + Arrays.toString(mid) + ", rim column " + Arrays.toString(edge));
        check(mid != null && edge != null && edge[1] - edge[0] >= big.depth() * 0.45, "the walls fall sheer: even the rim is " + (edge[1] - edge[0]) + " blocks deep");
        check(mid[1] > edge[1], "the top steps up towards the middle");
        Set<Integer> tops = new TreeSet<>();
        for (int d = 0; d < big.r(); d++) { int[] c = MarshintineSky.column(big, big.x() + d, big.z()); if (c != null) tops.add(c[1] - big.top()); }
        check(tops.size() >= 3, "in ledges (" + tops + ")");

        // never grows into the Crokelin below
        boolean apart = true;
        for (MarshintineSky.Isle i : ci) for (MarshintineSky.Isle j : ci) {
            if (i == j || i.top() <= j.top()) continue;
            for (int x = j.x() - j.r(); x <= j.x() + j.r(); x += 3) for (int z = j.z() - j.r(); z <= j.z() + j.r(); z += 3) {
                int[] ca = MarshintineSky.column(i, x, z), cb = MarshintineSky.column(j, x, z);
                if (ca != null && cb != null && ca[0] <= cb[1] && Math.abs(i.top() - j.top()) > 100) apart = false;
            }
        }
        check(apart, "a Crokelin never grows into the one a few layers down");

        // generation speed and blocks
        long t0 = System.nanoTime(); int solid = 0;
        int bx = Math.floorDiv(big.x(), 16), bz = Math.floorDiv(big.z(), 16);
        for (int cx = bx - 1; cx <= bx + 1; cx++) for (int cz = bz - 1; cz <= bz + 1; cz++) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed);
            for (int y = MarshintineSky.LOWEST; y < MarshintineSky.TOP; y++) if ((c.get(8, y, 8) & 0xFF) != 0) solid++;
        }
        double ms = (System.nanoTime() - t0) / 1e6 / 9;
        System.out.printf("  %.1f ms per chunk in a field%n", ms);
        check(solid > 150, "the generated chunks are full of rock (" + solid + " solid in nine columns)");
        check(ms < 60, "and build quickly enough");

        // structures still fit
        boolean towerOk = true;
        for (MarshintineSky.Isle i : ci) { MarshintineBattleTowers.Tower t = MarshintineBattleTowers.tower(i); if (t != null && t.base() + MarshintineBattleTowers.HEIGHT >= MarshintineSky.TOP) towerOk = false; }
        check(towerOk, "towers on Crokelins stay under the ceiling");

        // always day
        check(MarshintineSky.sunPhase(MarshintineSky.SKY, 0.5f) == MarshintineSky.DAY_PHASE, "in the Sky it is always day, even at the realm's midnight");
        check(Math.cos(MarshintineSky.DAY_PHASE * Math.PI * 2) > 0.85, "a bright late morning");
        check(MarshintineSky.sunPhase(0, 0.5f) == 0.5f, "the Highlands keep their nights");

        // older realms
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 157; MarshintineTerrainGen.active = old;
        boolean none = true;
        for (int cx = ccx - 1; cx <= ccx + 1; cx++) for (int cz = ccz - 1; cz <= ccz + 1; cz++) for (int l = 0; l < MarshintineSky.LAYERS; l++) { MarshintineSky.Isle i = MarshintineSky.isle(seed, cx, cz, l); if (i != null && i.crokelin()) none = false; }
        check(none && MarshintineCrokelins.strength(seed, heart[0], heart[1]) == 0, "realms from before 0.1.103 keep their sky as it was");
        MarshintineTerrainGen.active = st;

        System.out.println(fails == 0 ? "ALL " + n + " CROKELIN CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
