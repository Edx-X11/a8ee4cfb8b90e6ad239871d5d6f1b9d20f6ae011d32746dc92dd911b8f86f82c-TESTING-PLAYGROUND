package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.56: classic 3D terrain: overhangs, arches and outcrops on wild high ground, nothing touched elsewhere. */
public class V0156OverhangsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static InfiniteChunkWorld.Chunk gen(long seed, int cx, int cz, int ver) {
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = ver;
        var c = new InfiniteChunkWorld.Chunk(cx, cz);
        MarshintineTerrainGen.generate(c, seed, null, s, 0);
        return c;
    }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = s;
            check(MarshintineWorld114.GEN_VERSION >= 132 && MarshintineOverhangs.on(s), "new realms get the classic 3D terrain (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            // where it applies
            var ci = new MarshintineTerrainGen.ColumnInfo(); int land = 0, strong = 0, none = 0;
            for (int x = -2400; x <= 2400; x += 40) for (int z = -2400; z <= 2400; z += 40) {
                MarshintineTerrainGen.column(seed, x, z, s, ci);
                if (ci.ocean || ci.surface < 66) continue;
                land++; double A = MarshintineOverhangs.strength(seed, x, z, ci.surface, 4, ci.biome);
                if (A > 6) strong++; if (A < 1.5) none++;
            }
            check(strong > land / 50 && none > land / 2, "wild where the land is high and steep (" + strong + " of " + land + " land samples strongly), calm over most of it (" + none + ")");
            boolean calm = true;
            for (var b : new BiomeProvider.Biome[]{BiomeProvider.Biome.SLEEPY_VALLEY, BiomeProvider.Biome.PEAT_BOG, BiomeProvider.Biome.GOLDEN_DUNES}) calm &= MarshintineOverhangs.strength(seed, 0, 0, 160, 9, b) == 0;
            calm &= MarshintineOverhangs.strength(seed, 0, 0, InfiniteChunkWorld.SEA_LEVEL + 3, 9, BiomeProvider.Biome.HIGHLAND_MEADOWS) == 0;
            check(calm, "never in valleys, bogs or dunes, nor near the sea");
            // a wild spot: real overhangs, dressed ground, the sea untouched
            int[] spot = {-304, -16};
            int cx = Math.floorDiv(spot[0], 16), cz = Math.floorDiv(spot[1], 16);
            int over = 0, bareTops = 0, grassTops = 0, oGrass = 0, oBare = 0, changed = 0, waterDiff = 0, floaters = 0; long t = 0; int n = 0;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                var o = gen(seed, cx + dx, cz + dz, 131);
                long t0 = System.nanoTime(); var c = gen(seed, cx + dx, cz + dz, 132); t += System.nanoTime() - t0; n++;
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                    boolean solidAbove = false; int lastSolid = -999;
                    for (int y = 320; y > 70; y--) {
                        byte b = c.get(lx, y, lz), ob = o.get(lx, y, lz);
                        if ((b == MarshintineTerrainGen.WATER) != (ob == MarshintineTerrainGen.WATER)) waterDiff++;
                        if (b != ob) changed++;
                        boolean sol = b == MarshintineTerrainGen.STONE || b == MarshintineTerrainGen.DIRT || b == MarshintineTerrainGen.GRASS;
                        if (!sol && solidAbove && c.get(lx, y - 1, lz) != 0) over++;
                        if (sol && c.get(lx, y + 1, lz) == 0) { if (b == MarshintineTerrainGen.GRASS) grassTops++; else if (b == MarshintineTerrainGen.STONE) bareTops++; }
                        if (o.get(lx, y + 1, lz) == 0) { if (ob == MarshintineTerrainGen.GRASS) oGrass++; else if (ob == MarshintineTerrainGen.STONE) oBare++; }
                        if (sol) solidAbove = true;
                    }
                }
            }
            check(changed > 2000 && over > 30, "in wild crags the land leans out: " + over + " overhanging spots in 25 chunks (" + changed + " blocks reshaped)");
            double nr = grassTops / (double) Math.max(1, grassTops + bareTops), or = oGrass / (double) Math.max(1, oGrass + oBare);
            check(grassTops > 500 && Math.abs(nr - or) < 0.15, String.format("the new ledges and tops are dressed like the land around them (%.0f%% grass now, %.0f%% before; %d grassy tops, was %d)", nr * 100, or * 100, grassTops, oGrass));
            check(waterDiff < 40, "rivers, lochs and the sea are left as they were (" + waterDiff + " water blocks differ)");
            check(t / 1e6 / n < 60, String.format("chunks there still generate in %.1f ms", t / 1e6 / n));
            // a calm spot stays byte for byte as before
            int calmX = 0, calmZ = 0; boolean found = false;
            for (int x = -2000; x <= 2000 && !found; x += 64) for (int z = -2000; z <= 2000 && !found; z += 64) { MarshintineTerrainGen.column(seed, x, z, s, ci); if (ci.biome == BiomeProvider.Biome.SLEEPY_VALLEY) { calmX = x; calmZ = z; found = true; } }
            var c1 = gen(seed, Math.floorDiv(calmX, 16), Math.floorDiv(calmZ, 16), 131); var c2 = gen(seed, Math.floorDiv(calmX, 16), Math.floorDiv(calmZ, 16), 132);
            int diff = 0; for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -100; y < 400; y++) if (c1.get(lx, y, lz) != c2.get(lx, y, lz)) diff++;
            check(found && diff == 0, "a Sleepy Valley chunk is exactly as before (" + diff + " blocks differ)");
            // older realms keep their terrain
            MarshintineWorldgenSettings v131 = MarshintineWorldgenSettings.defaults(); v131.genVersion = 131;
            check(!MarshintineOverhangs.on(v131), "realms made before v0.1.56 keep their hills as they are (no seams)");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0156 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
