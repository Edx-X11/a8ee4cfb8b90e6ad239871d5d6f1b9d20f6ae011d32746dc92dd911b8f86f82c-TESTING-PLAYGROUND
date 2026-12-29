package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.187 flooded caves as cave lakes: lower levels, bigger stretches, ragged rock plugs instead of thin walls. */
public class V01187LakesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static final long SEED = 20261228L;
    static MarshintineWorldgenSettings settings(int v) { MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; MarshintineTerrainGen.active = s; return s; }
    /** {water cells, water cells with air right above (a lake surface), thin walls: single rock cells with water on both sides} */
    static long[] survey(int v) {
        long water = 0, surface = 0, thin = 0;
        for (int cx = 0; cx < 12; cx++) for (int cz = 0; cz < 12; cz++) {
            MarshintineWorldgenSettings s = settings(v); InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineTerrainGen.generate(c, SEED, null, s, 0);
            for (int lx = 1; lx < 15; lx++) for (int lz = 1; lz < 15; lz++) for (int y = -90; y < 30; y++) {
                byte b = c.get(lx, y, lz);
                if (b == 6 && c.meta(lx, y, lz) != MarshintineLava.META) { water++; if (c.get(lx, y + 1, lz) == 0) surface++; }
                else if (b == 3 && ((c.get(lx - 1, y, lz) == 6 && c.get(lx + 1, y, lz) == 0) || (c.get(lx, y, lz - 1) == 6 && c.get(lx, y, lz + 1) == 0))) thin++;
            }
        }
        return new long[]{water, surface, thin};
    }

    public static void main(String[] args) throws Exception {
        check("generation 177", MarshintineWorld114.GEN_VERSION >= 177 && MarshintineCaves186.LAKES_VERSION == 177);
        settings(176);
        check("realms made with v0.1.186 keep their flooded caves exactly", MarshintineCaves186.cell() == 72 && !MarshintineCaves186.lakes());
        settings(177);
        check("new realms: bigger flooded stretches", MarshintineCaves186.cell() == 160 && MarshintineCaves186.lakes());
        int edgeOk = 0, tests = 0;
        for (int x = -2000; x < 2000; x += 37) for (int z = -500; z < 500; z += 41) {
            int mx = Math.floorMod(MarshintineCaves186.warp(SEED, x, z, 0), 160);
            if (mx <= 1) { tests++; if (MarshintineCaves186.nearAquiferEdge(SEED, x, z)) edgeOk++; }
        }
        check("the rock plugs are never paper-thin", tests > 0 && edgeOk == tests);
        long[] old = survey(176), now = survey(177);
        System.out.printf("176: water %d, surface %d, thin %d | 177: water %d, surface %d, thin %d%n", old[0], old[1], old[2], now[0], now[1], now[2]);
        check("flooded caves still have lake surfaces to find", now[1] > 200);
        check("less of the country is drowned to the roof", now[0] < old[0]);
        check("no paper-thin walls between water and air", now[2] < old[2] / 3 + 5);
        settings(MarshintineWorld114.GEN_VERSION);
        System.out.println("V01187LakesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01187 LAKES CHECKS PASSED");
        System.exit(0);
    }
}
