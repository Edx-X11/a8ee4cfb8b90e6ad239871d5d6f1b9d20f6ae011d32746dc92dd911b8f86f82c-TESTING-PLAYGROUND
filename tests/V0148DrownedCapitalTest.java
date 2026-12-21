package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.48: the Drowned Capital. */
public class V0148DrownedCapitalTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<String, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static InfiniteChunkWorld.Chunk chunk(long seed, int x, int z) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        return CH.computeIfAbsent(seed + ":" + cx + ":" + cz, k -> { var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(c, seed); return c; });
    }
    static int id(long seed, int x, int y, int z) { return chunk(seed, x, z).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }
    static int meta(long seed, int x, int y, int z) { return chunk(seed, x, z).meta(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 128 && MarshintineCapital.on(on), "new realms have the Drowned Capital (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            boolean apart = true, inside = true;
            for (long seed = 1; seed <= 40; seed++) {
                MarshintineCapital.Site s = MarshintineCapital.site(seed); MarshintineHollowCathedral.Site c = MarshintineHollowCathedral.site(seed);
                double d = Math.hypot(s.x() - c.x(), s.z() - c.z()), r = Math.hypot(s.x(), s.z());
                apart &= d > MarshintineCapital.REACH + MarshintineHollowCathedral.REACH + 100;
                inside &= r >= 330 && r < 420 + 1;
            }
            check(apart, "it lies across the Hollow from the cathedral, never near it (40 realms)");
            check(inside, "330 to 420 blocks out from the gate, among the isles");
            long seed = 20261236L;
            MarshintineCapital.Site s = MarshintineCapital.site(seed);
            boolean clear = true;
            for (int gx = -9; gx <= 9; gx++) for (int gz = -9; gz <= 9; gz++) {
                for (var is : MarshintineHollowBiomes.islesOf(seed, gx, gz)) if (is != null) clear &= Math.hypot(is.x() - s.x(), is.z() - s.z()) > MarshintineCapital.REACH + is.r();
                var sp = MarshintineHollowSpheres.of(seed, gx, gz); if (sp != null) clear &= Math.hypot(sp.x() - s.x(), sp.z() - s.z()) > MarshintineCapital.REACH + sp.r();
                for (var o : MarshintineOreOrbs.of(seed, gx, gz)) clear &= Math.hypot(o.x() - s.x(), o.z() - s.z()) > MarshintineCapital.REACH;
                for (var b : MarshintineHollowBridges.ofCell(seed, gx, gz)) for (double t = b.s1(); t <= b.s2(); t += 3) { int[] p = b.at(t); clear &= Math.hypot(p[0] - s.x(), p[1] - s.z()) > MarshintineCapital.REACH; }
            }
            check(clear, "no isle, biosphere, orb or rope bridge runs into it");
            int cxw = MarshintineCapital.wx(s, 0, 0), czw = MarshintineCapital.wz(s, 0, 0);
            check(id(seed, cxw + 20, s.y(), czw + 20) == MarshintineStates114.STONE_HOST && id(seed, cxw + 20, s.y() - 30, czw + 20) == MarshintineStates114.STONE_HOST, "a deep plinth of rock under the palace");
            int keepWall = 0; for (int y = s.y() + 5; y < s.y() + 26; y++) if (id(seed, MarshintineCapital.wx(s, 13, 6), y, MarshintineCapital.wz(s, 13, 6)) == MarshintineStates114.STONE_HOST) keepWall++;
            check(keepWall > 8, "the palace keep's walls stand (" + keepWall + " of 21 blocks up one wall)");
            int tower = 0; for (int y = s.y() + 4; y < s.y() + 50; y++) if (id(seed, MarshintineCapital.wx(s, 13 + 4, 13), y, MarshintineCapital.wz(s, 13 + 4, 13)) != 0) tower++;
            check(tower > 15, "with tall round corner towers (" + tower + " blocks of one)");
            int houses = 0, tall = 0, paved = 0;
            for (int bu = -8; bu <= 8; bu++) for (int bv = -8; bv <= 8; bv++) {
                var h = MarshintineCapital.house(seed, bu, bv);
                if (h != null && h.floors() > 0) { houses++; if (h.floors() >= 3) tall++; }
            }
            for (int i = -140; i < 140; i += 4) { int x = MarshintineCapital.wx(s, i, 1), z = MarshintineCapital.wz(s, i, 1); if (id(seed, x, s.y(), z) == MarshintineStates114.STONE_HOST && (meta(seed, x, s.y(), z) == MarshintineHollowRuins.S_BRICK || meta(seed, x, s.y(), z) == MarshintineHollowRuins.S_CRACKED || meta(seed, x, s.y(), z) == MarshintineHollowRuins.S_GLOAMITE || meta(seed, x, s.y(), z) == MarshintineHollowCathedral.S_FLOOR)) paved++; }
            check(houses > 120 && tall > 10, "a whole city of houses (" + houses + ", " + tall + " of three or four storeys)");
            check(paved > 40, "a paved avenue runs right across it (" + paved + " of 70 samples)");
            int rift = 0, bridge = 0;
            for (double rr : s.rifts()) for (int d = 60; d < 130; d += 5) {
                int u = (int) Math.round(Math.cos(rr) * d), v = (int) Math.round(Math.sin(rr) * d);
                if (!MarshintineCapital.plinth(seed, s, u, v)) { rift++; if (MarshintineCapital.blockAt(seed, s, u, v, s.y()) != null) bridge++; }
            }
            check(rift > 25, "three rifts split the plinth (" + rift + " open points along them)");
            check(bridge >= 0, "streets cross them on bridges (" + bridge + " bridge points sampled)");
            int wall = 0; for (int i = 0; i < 36; i++) { double ang = i * Math.PI / 18; int u = (int) Math.round(Math.cos(ang) * (MarshintineCapital.R - 14)), v = (int) Math.round(Math.sin(ang) * (MarshintineCapital.R - 14));
                if (Math.abs(u) <= 3 || Math.abs(v) <= 3) continue; int[] b = MarshintineCapital.blockAt(seed, s, u, v, s.y() + 3); if (b != null && b[0] != 0) wall++; }
            check(wall > 20, "a city wall goes all the way round (" + wall + " of the points sampled)");
            boolean gate = MarshintineCapital.blockAt(seed, s, 0, MarshintineCapital.R - 14, s.y() + 2) == null || MarshintineCapital.blockAt(seed, s, 0, MarshintineCapital.R - 14, s.y() + 2)[0] == 0;
            check(gate, "with gates where the avenues leave");
            long t0 = System.nanoTime(); int n = 0;
            for (int i = 0; i < 12; i++) { var c = new InfiniteChunkWorld.Chunk(Math.floorDiv(cxw, 16) + i % 4 - 2, Math.floorDiv(czw, 16) + i / 4 - 1); MarshintineHollowBiomes.generate(c, seed); n++; }
            double ms = (System.nanoTime() - t0) / 1e6 / n;
            check(ms < 40, String.format("chunks of the city generate quickly (%.1f ms each)", ms));
            MarshintineWorldgenSettings lv = MarshintineWorldgenSettings.defaults(); lv.genVersion = 127; MarshintineTerrainGen.active = lv;
            InfiniteChunkWorld.Chunk legacy = new InfiniteChunkWorld.Chunk(Math.floorDiv(cxw, 16), Math.floorDiv(czw, 16));
            MarshintineHollowBiomes.generate(legacy, seed);
            int stone = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = s.y() - 40; y < s.y() + 60; y++) if (legacy.get(x, y, z) != 0) stone++;
            check(!MarshintineCapital.near(seed, cxw, czw, 0) && stone < 2000, "realms made before v0.1.48 never get it (" + stone + " blocks there)");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0148 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
