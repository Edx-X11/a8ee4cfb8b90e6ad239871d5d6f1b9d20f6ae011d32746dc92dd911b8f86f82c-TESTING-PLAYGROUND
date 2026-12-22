package xyz.etworks.marshintine;

import java.util.List;

/** v0.1.68: the Lowlands, wide flat grassland for building. */
public class V0168LowlandsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) {
        long seed = 20261220L;
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), InfiniteChunkWorld.SEA_LEVEL, 1.0, true, seed));
        MarshintineTerrainGen.active = w.settings();
        check(w.settings().genVersion >= MarshintineBiomes168.GEN_VERSION, "new realms are made with the Lowlands (version " + w.settings().genVersion + ")");
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        // find the middle of a Lowlands: a spot where the weight is full for 48 blocks round
        int fx = Integer.MIN_VALUE, fz = 0, found = 0;
        outer:
        for (int r = 0; r < 12000; r += 160) for (int k = 0; k < 24; k++) {
            int x = (int) (Math.cos(k * Math.PI / 12) * r), z = (int) (Math.sin(k * Math.PI / 12) * r);
            if (MarshintineBiomes168.weight(seed, x, z) < 0.99) continue;
            boolean all = true;
            for (int dx = -48; dx <= 48 && all; dx += 16) for (int dz = -48; dz <= 48 && all; dz += 16) all = MarshintineBiomes168.weight(seed, x + dx, z + dz) > 0.99;
            if (!all) continue;
            MarshintineTerrainGen.column(seed, x, z, w.settings(), ci);
            if (ci.biome != BiomeProvider.Biome.LOWLANDS) continue;
            fx = x; fz = z; found++;
            break outer;
        }
        check(fx != Integer.MIN_VALUE, "the Lowlands are found within 12 km of spawn (" + fx + ", " + fz + ")");
        if (fx == Integer.MIN_VALUE) { System.out.println(fails + " of " + n + " V0168 CHECKS FAILED"); System.exit(1); }
        // flatness: surface heights over 64 x 64 blocks inside
        double sum = 0, sq = 0; int cnt = 0, lo = 999, hi = -999, wet = 0, steps = 0;
        int prev = Integer.MIN_VALUE;
        for (int dx = -32; dx < 32; dx += 2) for (int dz = -32; dz < 32; dz += 2) {
            MarshintineTerrainGen.column(seed, fx + dx, fz + dz, w.settings(), ci);
            int s = ci.surface;
            if (s < InfiniteChunkWorld.SEA_LEVEL + 1) { wet++; continue; }   // ponds and their margins are meant to dip
            sum += s; sq += s * s; cnt++; lo = Math.min(lo, s); hi = Math.max(hi, s);
        }
        for (int dx = -32; dx < 32; dx++) {
            MarshintineTerrainGen.column(seed, fx + dx, fz, w.settings(), ci);
            if (prev != Integer.MIN_VALUE && Math.abs(ci.surface - prev) > 1 && ci.surface >= InfiniteChunkWorld.SEA_LEVEL && prev >= InfiniteChunkWorld.SEA_LEVEL) steps++;
            prev = ci.surface;
        }
        double mean = sum / cnt, sd = Math.sqrt(Math.max(0, sq / cnt - mean * mean));
        check(wet < (cnt + wet) * 0.2, "most of it is dry land (" + wet + " of " + (cnt + wet) + " samples are pond)");
        check(sd < 2.2, "the Lowlands are flat: heights vary by " + String.format("%.2f", sd) + " (sd) over 64 x 64 blocks");
        check(mean > InfiniteChunkWorld.SEA_LEVEL + 2 && mean < InfiniteChunkWorld.SEA_LEVEL + 10, "and lie a few blocks above the sea (mean Y " + String.format("%.1f", mean) + ")");
        check(steps <= 3, "walking 64 blocks across them meets at most a few steps of more than one block (" + steps + ")");
        // the edge: the biome fades into the land round it with no cliff
        int maxStep = 0; int edges = 0;
        for (int r = 0; r < 12000 && edges < 6; r += 97) for (int k = 0; k < 12 && edges < 6; k++) {
            int x = (int) (Math.cos(k * Math.PI / 6) * r), z = (int) (Math.sin(k * Math.PI / 6) * r);
            double wgt = MarshintineBiomes168.weight(seed, x, z);
            if (wgt < 0.3 || wgt > 0.7) continue;
            edges++;
            for (int dx = -6; dx < 6; dx++) {
                MarshintineTerrainGen.column(seed, x + dx, z, w.settings(), ci); int s0 = ci.ocean ? -1 : ci.surface;
                MarshintineTerrainGen.column(seed, x + dx + 1, z, w.settings(), ci); int s1 = ci.ocean ? -1 : ci.surface;
                if (s0 > 0 && s1 > 0) maxStep = Math.max(maxStep, Math.abs(s1 - s0));
            }
        }
        check(edges > 0 && maxStep <= 4, "at the edges the land blends in, no cliff (largest step " + maxStep + " over " + edges + " edges)");
        // generate real chunks: grass top, flowers in drifts, ferns, few trees, ponds somewhere
        int cx0 = Math.floorDiv(fx, 16), cz0 = Math.floorDiv(fz, 16);
        int flowers = 0, kinds = 0, ferns = 0, logs = 0, grass = 0, cols = 0;
        boolean[] seen = new boolean[8];
        for (int cx = cx0 - 4; cx <= cx0 + 4; cx++) for (int cz = cz0 - 4; cz <= cz0 + 4; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = (cx0 - 3) * 16; x < (cx0 + 4) * 16; x++) for (int z = (cz0 - 3) * 16; z < (cz0 + 4) * 16; z++) {
            int top = w.highestBlockIfLoaded(x, z); if (top == Integer.MIN_VALUE) continue;
            cols++;
            for (int y = top; y > top - 14; y--) {
                int b = w.getBlockIfLoaded(x, y, z) & 0xFF;
                if (b == 9) { flowers++; int m = w.getMeta(x, y, z); if (m < 8 && !seen[m]) { seen[m] = true; kinds++; } }
                if (b == 100) ferns++;
                if (b == 4) { logs++; break; }
                if (b == 1) { grass++; break; }
            }
        }
        check(grass > cols * 0.75, "the ground is grass (" + grass + " of " + cols + " columns)");
        check(flowers > cols * 0.03 && kinds >= 3, "flowers grow, in at least three kinds (" + flowers + " flowers, " + kinds + " kinds)");
        check(ferns > cols * 0.01, "a little heather grows in the grass (" + ferns + ")");
        check(logs < cols * 0.02, "trees stand far apart (" + logs + " trunk columns)");
        int ponds = 0;
        for (int dx = -600; dx <= 600 && ponds == 0; dx += 3) for (int dz = -600; dz <= 600 && ponds == 0; dz += 3) {
            if (MarshintineBiomes168.weight(seed, fx + dx, fz + dz) < 0.99) continue;
            MarshintineTerrainGen.column(seed, fx + dx, fz + dz, w.settings(), ci);
            if (ci.surface < InfiniteChunkWorld.SEA_LEVEL) ponds++;   // a column below the sea inside the Lowlands is a pond
        }
        check(ponds > 0, "shallow ponds lie here and there");
        check(MarshintineBaa.class != null && BiomeProvider.Biome.LOWLANDS.baaWeight > 1 && BiomeProvider.Biome.LOWLANDS.cooWeight > 1, "sheep and cattle graze it more than most places");
        // realms made before v0.1.68 keep their land
        w.settings().genVersion = 139;
        MarshintineTerrainGen.column(seed, fx, fz, w.settings(), ci);
        check(ci.biome != BiomeProvider.Biome.LOWLANDS, "realms made before v0.1.68 have no Lowlands (" + ci.biome + ")");
        System.out.println(fails == 0 ? "ALL V0168 CHECKS PASSED (" + n + ")" : fails + " of " + n + " V0168 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
