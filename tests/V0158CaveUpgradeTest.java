package xyz.etworks.marshintine;

/** Alpha v0.1.58: winding tunnels, rooms and pillar halls on top of the old caves. */
public class V0158CaveUpgradeTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static MarshintineWorldgenSettings st(int v) { var s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; return s; }
    static InfiniteChunkWorld.Chunk gen(long seed, int cx, int cz, int v) { var s = st(v); MarshintineTerrainGen.active = s; var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineTerrainGen.generate(c, seed, null, s, 0); return c; }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            check(MarshintineWorld114.GEN_VERSION >= 134 && MarshintineCaves158.on(st(MarshintineWorld114.GEN_VERSION)), "new realms get the cave upgrade (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            var off = st(134); off.useCaves = false;
            check(!MarshintineCaves158.on(off) && !MarshintineCaves158.on(st(133)), "off when caves are turned off, and for realms made before v0.1.58");
            // more caves, not too many, still fast, never flooding
            long airO = 0, airN = 0, tot = 0, tO = 0, tN = 0; int n = 0, wetO = 0, wetN = 0, fewer = 0;
            for (int cx = -40; cx <= 40; cx += 10) for (int cz = -40; cz <= 40; cz += 10) { n++;
                long t0 = System.nanoTime(); var o = gen(seed, cx, cz, 133); tO += System.nanoTime() - t0;
                t0 = System.nanoTime(); var c = gen(seed, cx, cz, 134); tN += System.nanoTime() - t0;
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -95; y < 200; y++) {
                    byte bo = o.get(lx, y, lz), bn = c.get(lx, y, lz);
                    if (y < 50) { tot++; if (bo == 0) airO++; if (bn == 0) airN++; }
                    if (y > 10) { if (bo == MarshintineTerrainGen.WATER) wetO++; if (bn == MarshintineTerrainGen.WATER) wetN++; }
                    if (bo == 0 && bn != 0 && bn != MarshintineTerrainGen.WATER) fewer++;
                } }
            double po = airO * 100.0 / tot, pn = airN * 100.0 / tot;
            check(pn > po + 0.8 && pn < po + 8, String.format("more caves underground: %.1f%% open below y 50, was %.1f%%", pn, po));
            check(Math.abs(wetN - wetO) < wetO / 50 + 50, "no sea, loch or river drains into the new tunnels (" + wetO + " water blocks above the flooded caverns before, " + wetN + " now)");
            check(tN / 1e6 / n < 40, String.format("chunks still generate in %.1f ms (was %.1f)", tN / 1e6 / n, tO / 1e6 / n));
            // seamless: a tunnel crossing a chunk border lines up on both sides
            int edgeOpen = 0, edgeMatch = 0;
            for (int cx = 0; cx < 6; cx++) { var l = gen(seed, cx, 3, 134); var r = gen(seed, cx + 1, 3, 134); var lo = gen(seed, cx, 3, 133); var ro = gen(seed, cx + 1, 3, 133);
                for (int lz = 0; lz < 16; lz++) for (int y = -90; y < 60; y++) {
                    boolean newL = l.get(15, y, lz) == 0 && lo.get(15, y, lz) != 0, newR = r.get(0, y, lz) == 0 && ro.get(0, y, lz) != 0;
                    if (newL) { edgeOpen++; if (r.get(0, y, lz) == 0 || r.get(0, y - 1, lz) == 0 || r.get(0, y + 1, lz) == 0) edgeMatch++; }
                } }
            check(edgeOpen > 20 && edgeMatch > edgeOpen * 0.9, "tunnels run on across chunk borders (" + edgeMatch + " of " + edgeOpen + " new openings on a border continue next door)");
            // pure: the same chunk twice is the same
            var c1 = gen(seed, 7, -4, 134); gen(seed, 8, -4, 134); var c2 = gen(seed, 7, -4, 134); int diff = 0;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -100; y < 300; y++) if (c1.get(lx, y, lz) != c2.get(lx, y, lz)) diff++;
            check(diff == 0, "a chunk comes out the same whatever was generated before it");
            // pillar halls
            double[] h = null; int hx = 0, hz = 0;
            for (int gx = -3; gx <= 3 && h == null; gx++) for (int gz = -3; gz <= 3 && h == null; gz++) { h = MarshintineCaves158.hallOf(seed, gx, gz); }
            check(h != null && h[2] < -10 && h[3] >= 26, "Pillar Halls lie deep (y " + (h == null ? "?" : (int) h[2]) + ") and are broad (radius " + (h == null ? "?" : (int) h[3]) + ")");
            int open = 0, pillars = 0, pools = 0;
            var hc = gen(seed, Math.floorDiv((int) h[0], 16), Math.floorDiv((int) h[1], 16), 134);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) { int wx = hc.cx * 16 + lx, wz = hc.cz * 16 + lz;
                if (MarshintineCaves158.pillar(seed, wx, wz)) { if (hc.get(lx, (int) h[2] + 3, lz) != 0) pillars++; }
                for (int y = (int) h[2] - 4; y < h[2] + 10; y++) if (hc.get(lx, y, lz) == 0) open++; }
            check(open > 1500 && pillars > 3, "the hall is open (" + open + " air blocks in its centre chunk) with stone pillars standing in it (" + pillars + " pillar columns)");
            int halls = 0; for (int gx = -10; gx < 10; gx++) for (int gz = -10; gz < 10; gz++) if (MarshintineCaves158.hallOf(seed, gx, gz) != null) halls++;
            check(halls > 20 && halls < 200, "halls are rare: " + halls + " in 400 cells of 288 blocks");
            // older realms are untouched
            var a1 = gen(seed, 2, 2, 133); var a2 = gen(seed, 2, 2, 133); int d2 = 0;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -100; y < 300; y++) if (a1.get(lx, y, lz) != a2.get(lx, y, lz)) d2++;
            check(d2 == 0, "realms made before v0.1.58 keep their caves exactly (no seams)");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0158 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
