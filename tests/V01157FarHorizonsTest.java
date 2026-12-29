package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.157 Far Horizons: render distance 2..100 with far terrain past the full chunks, and Perlin clouds. */
public class V01157FarHorizonsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        // ---- distances ----
        check("render distance reaches 100", MarshintineFarTerrain.MAX_DISTANCE == 100 && MarshintineFarTerrain.MIN_DISTANCE == 2);
        check("full chunks stop at 12", MarshintineFarTerrain.nearChunks(100) == 12 && MarshintineFarTerrain.nearChunks(8) == 8 && MarshintineFarTerrain.nearChunks(1) == 2);
        check("far land only past 12", !MarshintineFarTerrain.far(12) && MarshintineFarTerrain.far(13));
        check("coarser further out", MarshintineFarTerrain.step(100) == 1 && MarshintineFarTerrain.step(700) == 4 && MarshintineFarTerrain.step(1500) == 8);
        check("the eye sees the whole distance in the overworld", MarshintineFarTerrain.viewBlocks(100, true) == 1600f);
        check("elsewhere it stops at the full chunks", MarshintineFarTerrain.viewBlocks(100, false) == 192f);
        int rd0 = GameOptions.renderDistance;
        GameOptions.renderDistance = 64; GameOptions.apply();
        check("the full chunks follow the setting, capped", MarshintineRenderTuning.renderDistance == 12);
        GameOptions.renderDistance = 7; GameOptions.apply();
        check("a short distance is all full chunks", MarshintineRenderTuning.renderDistance == 7);
        GameOptions.renderDistance = rd0; GameOptions.apply();

        // ---- tiles ----
        List<int[]> w100 = MarshintineFarTerrain.wanted(0, 0, 100), w20 = MarshintineFarTerrain.wanted(5000, -300, 20);
        check("a 100-chunk view is a modest number of tiles", w100.size() > 100 && w100.size() < 220);
        boolean inReach = true, stepsOk = true;
        for (int[] t : w100) {
            double cx = (t[0] + 0.5) * 256, cz = (t[1] + 0.5) * 256;
            inReach &= Math.hypot(Math.max(0, Math.abs(cx) - 128), Math.max(0, Math.abs(cz) - 128)) <= 1600;
            stepsOk &= t[2] == MarshintineFarTerrain.step(Math.hypot(cx, cz));
        }
        check("every tile is within reach", inReach);
        check("every tile has the detail its distance asks", stepsOk);
        check("a smaller view needs fewer tiles", w20.size() < w100.size() && w20.size() >= 4);
        check("cells under the full chunks are left out", MarshintineFarTerrain.underNear(8, 8, 0, 0, 12) && !MarshintineFarTerrain.underNear(16 * 13, 8, 0, 0, 12));

        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        long seed = 20261227L;
        long t0 = System.nanoTime(); int samples = 0;
        MarshintineFarTerrain.Tile fine = MarshintineFarTerrain.make(seed, 0, -1, 4, s);
        samples += fine.h.length;
        for (int i = 0; i < 6; i++) samples += MarshintineFarTerrain.make(seed, i + 1, -1, 16, s).h.length;
        double ms = (System.nanoTime() - t0) / 1e6;
        check("a tile holds its cells and a ring of neighbours", fine.h.length == 66 * 66 && fine.col.length == 66 * 66 && fine.side.length == 66 * 66);
        System.out.printf("  %d samples in %.1f ms (%.2f us each)%n", samples, ms, ms * 1000 / samples);
        check("tiles are quick to make", ms * 1000 / samples < 60);
        double est = 0; for (int[] t : w100) est += Math.pow(256 / t[2] + 1, 2);
        check("a full 100-chunk view stays under 800 000 samples (MEDIUM, v0.1.159)", est < 800000);

        // ---- colours ----
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        boolean seaOk = true, sawSea = false, sawLand = false, snowOk = true, sawSnow = false, landOk = true;
        for (int i = 0; i < 4000; i++) {
            int x = (i * 7919) % 20000 - 10000, z = (i * 104729) % 20000 - 10000;
            int[] sm = MarshintineFarTerrain.sample(seed, x, z, s, ci);
            if (ci.ocean) { sawSea = true; seaOk &= sm[1] == InfiniteChunkWorld.SEA_LEVEL && (sm[0] & 255) >= (sm[0] >> 16 & 255); }
            else {
                sawLand = true; landOk &= sm[1] == ci.surface;
                if (ci.surface >= s.snowLine) { sawSnow = true; snowOk &= sm[0] == MarshintineFarTerrain.SNOW; }
            }
        }
        check("the sea lies flat at sea level, blue", sawSea && seaOk);
        check("land follows the real ground", sawLand && landOk);
        check("peaks above the snow line are white", !sawSnow || snowOk);
        int[] t1 = MarshintineFarTerrain.sample(seed, 1234, 5678, s, ci), t2 = MarshintineFarTerrain.sample(seed, 1234, 5678, s, ci);
        check("the same ground every time", Arrays.equals(t1, t2));

        // ---- clouds ----
        int N = 128; int[] tx = MarshintineVolumetricClouds.noiseTexels(N, 7L);
        for (int ch : new int[]{8, 16}) {
            int below = 0; for (int p : tx) if (((p >>> ch) & 255) < 128) below++;
            double frac = below / (double) (N * N);
            check("cloud shape noise is evenly spread (" + ch + ")", frac > 0.45 && frac < 0.55);
        }
        float[] pf = MarshintineVolumetricClouds.perlin(64, 3L, 4, 5, 0.55f);
        double edge = 0, inner = 0;
        for (int y = 0; y < 64; y++) { edge += Math.abs(pf[y * 64] - pf[y * 64 + 63]); inner += Math.abs(pf[y * 64 + 30] - pf[y * 64 + 31]); }
        check("Perlin layers tile without a seam", edge <= inner * 2.2 + 0.5);
        check("the clouds are drawn from Perlin layers", MarshintineVolumetricClouds.FS.contains("smoothstep(1.0 - cov"));

        System.out.println(fail == 0 ? "ALL " + pass + " FAR HORIZONS CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
