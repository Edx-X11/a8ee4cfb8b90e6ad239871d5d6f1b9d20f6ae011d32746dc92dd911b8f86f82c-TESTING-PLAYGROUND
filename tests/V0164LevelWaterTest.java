package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.64: a biosphere's loch lies level and still. */
public class V0164LevelWaterTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static MarshintineWorldgenSettings st(int v) { var s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; return s; }

    /** Water surfaces and leaks of one sphere written into scratch chunks: {distinct surface heights, leaks, water cells}. */
    static int[] survey(long seed, MarshintineHollowSpheres.Sphere s, boolean overworld) {
        Map<Long, InfiniteChunkWorld.Chunk> cs = new HashMap<>();
        for (int cx = Math.floorDiv(s.x() - s.r() - 2, 16); cx <= Math.floorDiv(s.x() + s.r() + 2, 16); cx++)
            for (int cz = Math.floorDiv(s.z() - s.r() - 2, 16); cz <= Math.floorDiv(s.z() + s.r() + 2, 16); cz++) {
                var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowSpheres.write(c, seed, s, 5, overworld); cs.put(InfiniteChunkWorld.key(cx, cz), c); }
        java.util.function.BiFunction<int[], Integer, Integer> id = (xz, y) -> { var c = cs.get(InfiniteChunkWorld.key(Math.floorDiv(xz[0], 16), Math.floorDiv(xz[1], 16))); return c == null ? -1 : c.get(Math.floorMod(xz[0], 16), y, Math.floorMod(xz[1], 16)) & 0xFF; };
        Set<Integer> tops = new TreeSet<>(); int leaks = 0, cells = 0;
        for (int x = s.x() - s.r(); x <= s.x() + s.r(); x++) for (int z = s.z() - s.r(); z <= s.z() + s.r(); z++) for (int y = s.y() - s.r(); y <= s.y() + s.r(); y++) {
            if (id.apply(new int[]{x, z}, y) != 6) continue; cells++;
            if (id.apply(new int[]{x, z}, y + 1) != 6) tops.add(y);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (id.apply(new int[]{x + d[0], z + d[1]}, y) == 0) leaks++;
            if (id.apply(new int[]{x, z}, y - 1) == 0) leaks++;
        }
        return new int[]{tops.size(), leaks, cells, tops.isEmpty() ? 0 : tops.iterator().next()};
    }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            var loch = new MarshintineHollowSpheres.Sphere(1000, -935, 2000, 30, MarshintineHollowSpheres.LOCH);
            var meadow = new MarshintineHollowSpheres.Sphere(3000, 60, 2000, 20, MarshintineHollowSpheres.MEADOW);
            MarshintineTerrainGen.active = st(138);
            int[] before = survey(seed, loch, false);
            MarshintineTerrainGen.active = st(139);
            check(MarshintineWorld114.GEN_VERSION >= 139, "new realms get level water");
            int[] l = survey(seed, loch, false), m = survey(seed, meadow, false), o = survey(seed, loch, true);
            check(before[0] > 1, "before: the loch's surface lay at " + before[0] + " different heights (the broken steps)");
            check(l[0] == 1 && l[3] == MarshintineHollowSpheres.waterLevel(loch), "a loch now lies at one level (" + l[2] + " water blocks, surface y " + l[3] + ")");
            check(l[1] == 0, "and every bank holds it: no water beside or above open air (" + l[1] + " leaks)");
            check(m[0] <= 1 && m[1] == 0, "a meadow's pond too (" + m[2] + " water blocks)");
            check(o[0] == 1 && o[1] == 0, "and in the Biospheres world type");
            check(l[2] > 600, "the loch is still a real loch, deeper in the middle");
            MarshintineTerrainGen.active = st(138);
            int[] again = survey(seed, loch, false);
            check(Arrays.equals(before, again), "realms made before v0.1.64 keep their water as it was (no seams)");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0164 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
