package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.104 the FluxPlains: enormous long, flat isles. */
public class V01104FluxPlainsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 159, "new realms generate at version 159 (FluxPlains)");

        List<MarshintineFluxPlains.Plain> all = new ArrayList<>();
        int cells = 0;
        for (int gx = -8; gx < 8; gx++) for (int gz = -8; gz < 8; gz++) { cells++; MarshintineFluxPlains.Plain p = MarshintineFluxPlains.plain(seed, gx, gz); if (p != null) all.add(p); }
        System.out.println("  " + all.size() + " FluxPlains in " + cells + " cells");
        check(all.size() > cells * 0.2 && all.size() < cells * 0.45, "about one cell in three holds a FluxPlain (fewer where Crokelin fields stand)");
        boolean clear = true;
        for (MarshintineFluxPlains.Plain p : all) {
            double mx = (p.ax() + p.cx()) / 2, mz = (p.az() + p.cz()) / 2;
            if (Math.hypot(mx, mz) < 700 || MarshintineCrokelins.strength(seed, (int) mx, (int) mz) > 0) clear = false;
        }
        check(clear, "never near the home isle or in a Crokelin field");

        MarshintineFluxPlains.Plain p = all.get(0);
        for (MarshintineFluxPlains.Plain q : all) if (q.length() > p.length()) p = q;
        double len = p.length();
        System.out.printf("  the longest: %.0f blocks long, %d across, at Y %d%n", len, p.half() * 2, p.y());
        check(len >= 380 && len <= 800, "FluxPlains are hundreds of blocks long");

        // measure: area, flatness, width vs length
        int cols = 0, minTop = Integer.MAX_VALUE, maxTop = Integer.MIN_VALUE, flat = 0, deepest = 0;
        Map<Integer, Integer> tops = new HashMap<>();
        for (int x = p.minX(); x <= p.maxX(); x += 2) for (int z = p.minZ(); z <= p.maxZ(); z += 2) {
            int[] c = MarshintineFluxPlains.column(p, x, z);
            if (c == null) continue;
            cols++; tops.merge(c[1], 1, Integer::sum);
            if (MarshintineFluxPlains.meadow(p, x, z)) { minTop = Math.min(minTop, c[1]); maxTop = Math.max(maxTop, c[1]); if (Math.abs(c[1] - p.y()) <= 2) flat++; }
            deepest = Math.max(deepest, c[1] - c[0]);
        }
        int meadowCols = 0; for (int x = p.minX(); x <= p.maxX(); x += 2) for (int z = p.minZ(); z <= p.maxZ(); z += 2) if (MarshintineFluxPlains.column(p, x, z) != null && MarshintineFluxPlains.meadow(p, x, z)) meadowCols++;
        System.out.println("  " + (cols * 4) + " blocks of ground; meadow tops from " + minTop + " to " + maxTop + ", " + (100 * flat / Math.max(1, meadowCols)) + "% within 2 blocks of its level; " + deepest + " deep at the spine");
        check(cols * 4 > 20000, "a massive isle (" + (cols * 4) + " blocks of ground)");
        check(maxTop - minTop <= 8, "its meadow is nearly flat (" + (maxTop - minTop) + " blocks from lowest to highest)");
        check(flat >= meadowCols * 0.85, "almost all of it within two blocks of its level");
        check(deepest >= 20 && deepest <= 32, "deep at the spine, shallow at the rim");
        double[] mid = MarshintineFluxPlains.nearest(p, (p.ax() + p.cx()) / 2, (p.az() + p.cz()) / 2);
        check(len / (p.half() * 2.0) > 4.5, "long and narrow (" + String.format("%.1f", len / (p.half() * 2.0)) + " times longer than wide)");
        double[] e = MarshintineFluxPlains.nearest(p, p.ax(), p.az());
        check(MarshintineFluxPlains.column(p, (int) p.ax(), (int) p.az()) == null || MarshintineFluxPlains.halfAt(p, e[1], (int) p.ax(), (int) p.az()) < p.half() * 0.5, "its ends are rounded off");

        // generated chunks
        int cx = (int) Math.floor((p.pts()[24] ) / 16), cz = (int) Math.floor(p.pts()[25] / 16);
        long t0 = System.nanoTime(); int grass = 0, flowers = 0, stone = 0, logs = 0, ores = 0;
        for (int ax = cx - 3; ax <= cx + 3; ax++) for (int az = cz - 3; az <= cz + 3; az++) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(ax, az); MarshintineSky.generate(c, seed);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = p.y() - 40; y < p.y() + 14; y++) {
                int id = c.get(x, y, z) & 0xFF, m = c.meta(x, y, z);
                if (id == 1) grass++; else if (id == 3) stone++; else if (id == MarshintineStates114.FLOWER_HOST || id == 100) flowers++; else if (id == 4) logs++;
                if (id == MarshintineStates114.STONE_HOST && m == MarshintineSky.S_SKYROOT_LOG) logs++;
                if (id == 83 || (id == MarshintineStates114.STONE_HOST && (m == MarshintineSky.S_ZEPHYRITE_ORE || m == MarshintineSky.S_SUNSHARD_ORE))) ores++;
            }
        }
        double ms = (System.nanoTime() - t0) / 1e6 / 49;
        System.out.printf("  49 chunks at its middle: %d grass, %d flowers and ferns, %d stone, %d ore, %d log blocks; %.1f ms per chunk%n", grass, flowers, stone, ores, logs, ms);
        check(grass > 3000, "a grass meadow on top");
        check(flowers > 60, "with flowers and ferns");
        check(stone > grass * 4 && ores > 100, "stone and the Sky's ores beneath");
        check(ms < 40, "and builds quickly");

        int treeLogs = 0;
        for (int k = 1; k < 24; k += 2) {
            int bx = (int) Math.floor(p.pts()[2 * k] / 16), bz = (int) Math.floor(p.pts()[2 * k + 1] / 16);
            for (int ax = bx - 1; ax <= bx + 1; ax++) for (int az = bz - 1; az <= bz + 1; az++) {
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(ax, az); MarshintineSky.generate(c, seed);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = p.y() - 3; y < p.y() + 14; y++) {
                    int id = c.get(x, y, z) & 0xFF; if (id == 4 || (id == MarshintineStates114.STONE_HOST && c.meta(x, y, z) == MarshintineSky.S_SKYROOT_LOG)) treeLogs++;
                }
            }
        }
        System.out.println("  " + treeLogs + " log blocks along its length");
        check(treeLogs > 20, "groves of trees stand here and there along it");

        float[] g = {0.5f, 0.5f, 0.5f}, l = {0.5f, 0.5f, 0.5f};
        MarshintineFluxPlains.tint(seed, (int) p.pts()[24], (int) p.pts()[25], g, l);
        check(Arrays.equals(g, MarshintineFluxPlains.GRASS_TINT) && Arrays.equals(l, MarshintineFluxPlains.LEAF_TINT), "its grass is meadow-green whatever Sky biome it drifts over");
        float[] g2 = {0.5f, 0.5f, 0.5f}, l2 = {0.5f, 0.5f, 0.5f};
        MarshintineFluxPlains.tint(seed, (int) p.pts()[24] + 400, (int) p.pts()[25] + 400, g2, l2);
        check(g2[0] == 0.5f && g2[1] == 0.5f, "and the sky beyond keeps its own colours");

        String[] tt = MarshintineFluxPlains.title(seed, p.pts()[24], p.y() + 2, p.pts()[25]);
        check(tt[1].equals("The FluxPlains") && tt[2].equals("The Sky"), "standing on one, the title reads The FluxPlains");
        String[] ts = MarshintineFluxPlains.title(seed, 0, 400, 0);
        check(ts[2].equals("The Sky") && !ts[1].toUpperCase().contains("SEA") && ts[0].startsWith("sky"), "elsewhere the Sky names its own biome (" + ts[1] + "), never a Highland one");

        // older realms
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 158; MarshintineTerrainGen.active = old;
        check(MarshintineFluxPlains.plainsNear(seed, -20000, -20000, 20000, 20000).isEmpty(), "realms from before 0.1.104 have none");
        MarshintineTerrainGen.active = st;

        System.out.println(fails == 0 ? "ALL " + n + " FLUXPLAINS CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
