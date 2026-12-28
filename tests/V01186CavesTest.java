package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.186 the Caves Overhaul: tunnels, noodles, caverns with pillars, flooded caves, ravines and cave life, top to bottom. */
public class V01186CavesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static final long SEED = 20261228L;

    static MarshintineWorldgenSettings settings(int v) { MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; MarshintineTerrainGen.active = s; return s; }
    static InfiniteChunkWorld.Chunk chunk(int v, int cx, int cz) { MarshintineWorldgenSettings s = settings(v); InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineTerrainGen.generate(c, SEED, null, s, 0); return c; }

    public static void main(String[] args) throws Exception {
        check("a new generation version", MarshintineWorld114.GEN_VERSION >= 176 && MarshintineCaves186.GEN_VERSION == 176);
        check("new realms get it, older ones don't", MarshintineCaves186.on(settings(176)) && !MarshintineCaves186.on(settings(175)));
        MarshintineWorldgenSettings off = settings(176); off.useCaves = false;
        check("caves can still be turned off", !MarshintineCaves186.on(off));

        // the band, Y -100 .. the surface, over a 6 x 6 chunk stretch
        long air = 0, water = 0, lava = 0, total = 0, lichen = 0, spel = 0, moss = 0, toad = 0; long oldAir = 0, oldTotal = 0;
        int N = 6;
        for (int cx = 0; cx < N; cx++) for (int cz = 0; cz < N; cz++) {
            InfiniteChunkWorld.Chunk c = chunk(176, cx, cz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -96; y < 40; y++) {
                byte b = c.get(lx, y, lz); total++;
                if (b == 0) air++; else if (b == 6) { if (c.meta(lx, y, lz) == MarshintineLava.META) lava++; else water++; }
                else if (b == 95) lichen++; else if (b == (byte) 254) spel++; else if (b == 94) moss++; else if (b == (byte) 234 || b == (byte) 235) toad++;
            }
            InfiniteChunkWorld.Chunk o = chunk(175, cx, cz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -96; y < 40; y++) { oldTotal++; if (o.get(lx, y, lz) == 0) oldAir++; }
        }
        double af = air / (double) total;
        System.out.printf("band: air %.3f (was %.3f), water %.4f, lava %.4f, lichen %d, speleothems %d, moss %d, toadstools %d%n", af, oldAir / (double) oldTotal, water / (double) total, lava / (double) total, lichen, spel, moss, toad);
        check("the band is cave country, not hollow: 7..20% open", af > 0.07 && af < 0.20);
        check("some caves are flooded", water > total / 400);
        check("lava lies only in the deepest band caves", lava > 0);
        check("caves are alive: lichen, stalactites and stalagmites, moss and toadstools", lichen > 50 && spel > 100 && moss > 50 && toad > 10);

        // lava only below the lava level, and the water skin
        boolean lavaLow = true;
        for (int cx = 0; cx < 3; cx++) for (int cz = 0; cz < 3; cz++) { InfiniteChunkWorld.Chunk c = chunk(176, cx, cz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -60; y < 60; y++) if (c.get(lx, y, lz) == 6 && c.meta(lx, y, lz) == MarshintineLava.META && y > -30) lavaLow = false; }
        check("no lava up near the surface", lavaLow);
        int dry = 0, wet = 0;
        for (int x = 0; x < 2000; x += 7) for (int z = 0; z < 2000; z += 11) { if (MarshintineCaves186.waterLevel(SEED, x, z, -80, 40) == Integer.MIN_VALUE) dry++; else wet++; }
        check("about a quarter of the country floods", wet > (dry + wet) / 6 && wet < (dry + wet) / 2.5);
        check("flooded stretches have wandering edges", MarshintineCaves186.warp(SEED, 100, 300, 0) != 100 || MarshintineCaves186.warp(SEED, 400, 30, 0) != 400);

        // the open() rules
        float[] v = new float[MarshintineCaves186.F];
        v[MarshintineCaves186.SPAG] = 0.02f; v[MarshintineCaves186.NOODLE] = 1f; v[MarshintineCaves186.CHEESE] = -1f;
        check("a tunnel is open", MarshintineCaves186.open(v, 30));
        v[MarshintineCaves186.SPAG] = 1f; v[MarshintineCaves186.NOODLE] = 0.01f;
        check("noodles stay shut right under the surface", MarshintineCaves186.open(v, 30) && !MarshintineCaves186.open(v, 4));
        v[MarshintineCaves186.NOODLE] = 1f; v[MarshintineCaves186.CHEESE] = 0.8f; v[MarshintineCaves186.PILLAR] = 0f;
        check("caverns open deep, not near the surface", MarshintineCaves186.open(v, 60) && !MarshintineCaves186.open(v, 10));
        v[MarshintineCaves186.PILLAR] = 0.9f;
        check("pillars stand in caverns", !MarshintineCaves186.open(v, 60));
        v[MarshintineCaves186.PILLAR] = 0f; v[MarshintineCaves186.CHEESE] = 0.47f;
        check("caverns grow as you go down", MarshintineCaves186.open(v, 80) && !MarshintineCaves186.open(v, 25));

        // the same every time, and chunks meet
        InfiniteChunkWorld.Chunk a1 = chunk(176, 3, 4), a2 = chunk(176, 3, 4);
        boolean same = true; for (int y = -96; y < 60; y++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) if (a1.get(lx, y, lz) != a2.get(lx, y, lz)) same = false;
        check("pure in the seed and place", same);
        InfiniteChunkWorld.Chunk b1 = chunk(176, 4, 4); int meets = 0, cuts = 0;
        for (int y = -90; y < 30; y++) for (int lz = 0; lz < 16; lz++) { boolean l = a1.get(15, y, lz) == 0, r = b1.get(0, y, lz) == 0; if (l && r) meets++; else if (l != r) cuts++; }
        check("tunnels run on across chunk borders", meets > 0 && cuts < meets * 4 + 40);

        // ravines
        int ravineCols = 0;
        for (int cx = -6; cx < 6; cx++) for (int cz = -6; cz < 6; cz++) { InfiniteChunkWorld.Chunk c = chunk(176, cx, cz);
            for (int lx = 0; lx < 16; lx += 2) for (int lz = 0; lz < 16; lz += 2) { int run = 0, best = 0; for (int y = -80; y < 60; y++) { if (c.get(lx, y, lz) == 0) { run++; best = Math.max(best, run); } else run = 0; } if (best >= 22) ravineCols++; } }
        check("ravines: tall narrow open columns turn up", ravineCols > 10);

        // the deep: the Hushed Deep is cave country now, not one void
        int si = InfiniteChunkWorld.sectionOf(-4700);
        long hushNew = 0, hushOld = 0, deepLichen = 0, n = 0;
        for (int cx = 0; cx < 6; cx++) for (int cz = 0; cz < 6; cz++) {
            settings(176); byte[] b = new byte[4096]; MarshintineDeepStrata.generate(SEED, cx, cz, si, b);
            settings(175); byte[] o = new byte[4096]; MarshintineDeepStrata.generate(SEED, cx, cz, si, o);
            for (int i = 0; i < 4096; i++) { n++; if (b[i] == 0) hushNew++; if (o[i] == 0) hushOld++; if (b[i] == 95) deepLichen++; }
        }
        System.out.printf("Hushed Deep: open %.3f (was %.3f), lichen %d%n", hushNew / (double) n, hushOld / (double) n, deepLichen);
        check("the Hushed Deep is far less hollow", hushNew < hushOld * 0.7 && hushNew / (double) n > 0.05);
        check("and its caves glow with lichen", deepLichen > 20);
        int si1 = InfiniteChunkWorld.sectionOf(-300); long upWater = 0, upAir = 0;
        for (int cx = 0; cx < 8; cx++) for (int cz = 0; cz < 8; cz++) { settings(176); byte[] b = new byte[4096]; MarshintineDeepStrata.generate(SEED, cx, cz, si1, b); for (byte q : b) { if (q == 0) upAir++; if (q == 6) upWater++; } }
        System.out.println("undercroft air " + upAir + " water " + upWater);
        check("the Undercroft has caves and flooded stretches", upAir > 2000 && upWater > 0);
        settings(176);

        // wiring
        String tg = src("MarshintineTerrainGen.java"), ds = src("MarshintineDeepStrata.java");
        check("the band carver is swapped in new realms", tg.contains("if (MarshintineCaves186.on(s)) MarshintineCaves186.carve(c, seed, s, col);") && tg.contains("if (s.useCaves) carveCaves(c, seed, s, col);"));
        check("the deep tiers get cave country, and no more single voids", ds.contains("MarshintineCaves186.deepSection(") && ds.contains("!caves186() && hush > 0.05"));

        System.out.println("V01186CavesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01186 CAVES CHECKS PASSED");
        System.exit(0);
    }
}
