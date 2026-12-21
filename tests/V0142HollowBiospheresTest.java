package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.42: biospheres in the Hollow's void. */
public class V0142HollowBiospheresTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<String, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static int block(long seed, int x, int y, int z) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        var c = CH.computeIfAbsent(seed + ":" + cx + ":" + cz, k -> { var cc = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(cc, seed); return cc; });
        return c.get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF;
    }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 124 && MarshintineHollowSpheres.on(on), "new realms get biospheres (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            boolean apart = true, clearOfCathedral = true; int min = 99, max = 0; Set<Integer> kinds = new HashSet<>();
            for (long seed = 1; seed <= 12; seed++) {
                int n = 0;
                for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) {
                    MarshintineHollowSpheres.Sphere s = MarshintineHollowSpheres.of(seed, gx, gz);
                    if (s == null) continue;
                    n++; kinds.add(s.kind());
                    for (int i = 0; i < 24; i++) {   // nothing of any isle under the sphere's footprint
                        double ang = i * Math.PI / 12;
                        for (double rr : new double[]{0, s.r() * 0.5, s.r() + 1}) {
                            int x = s.x() + (int) Math.round(Math.cos(ang) * rr), z = s.z() + (int) Math.round(Math.sin(ang) * rr);
                            apart &= MarshintineHollowBiomes.column(seed, x, z) == null;
                        }
                    }
                    clearOfCathedral &= !MarshintineHollowCathedral.near(seed, s.x(), s.z(), s.r() + 4);
                    apart &= Math.hypot(s.x(), s.z()) > MarshintineOldKeeps.ISLAND_R + s.r() + 20;
                }
                min = Math.min(min, n); max = Math.max(max, n);
            }
            check(min >= 8, "every realm has its biospheres (" + min + " to " + max + " in each of 12 realms)");
            check(kinds.size() == 4, "all four kinds turn up: meadow, loch, pinewood, heather moor");
            check(apart, "no biosphere touches an isle, an islet or the home island");
            check(clearOfCathedral, "none near the cathedral");
            long seed = 20261236L;
            MarshintineHollowSpheres.Sphere s = null, linked = null;
            for (int gx = -8; gx <= 8 && linked == null; gx++) for (int gz = -8; gz <= 8 && linked == null; gz++) {
                MarshintineHollowSpheres.Sphere q = MarshintineHollowSpheres.of(seed, gx, gz);
                if (q == null) continue;
                if (s == null) s = q;
                if (!MarshintineHollowBridges.ofCell(seed, gx, gz).isEmpty()) linked = q;
            }
            int top = MarshintineHollowSpheres.surface(seed, s, s.x() + 3, s.z() - 3);
            int glass = 0, open = 0;
            for (int y = top + 1; y <= s.y() + s.r(); y++) { int id = block(seed, s.x() + 3, y, s.z() - 3); if (id == MarshintineGameApp.CLEAR_GLASS) glass++; if (id == 0) open++; }
            check(glass == 1 && open > 4, "the dome closes over the garden: open air under one pane of glass (" + open + " air, " + glass + " glass)");
            int ground = block(seed, s.x() + 3, top, s.z() - 3);
            check(ground == MarshintineGameApp.GRASS || ground == MarshintineGameApp.DIRT || ground == MarshintineGameApp.WATER || ground == MarshintineGameApp.LOG, "grass (or the loch) underfoot inside");
            check(block(seed, s.x(), s.y() + s.r() - 2, s.z()) == MarshintineGameApp.CRYSTAL_LAMP, "a crystal lamp hangs under the top of the dome");
            int lamps = 0; for (int dx = -s.r(); dx <= s.r(); dx++) for (int dz = -s.r(); dz <= s.r(); dz++) if (block(seed, s.x() + dx, s.y() + (int) (s.r() * 0.5), s.z() + dz) == MarshintineGameApp.CRYSTAL_LAMP) lamps++;
            check(lamps == 8, "a ring of eight lamps in the glass (" + lamps + ")");
            int bottom = s.y() - s.r() + 1; boolean shell = block(seed, s.x(), bottom, s.z()) != 0;
            check(shell && block(seed, s.x(), s.y() - s.r() - 2, s.z()) == 0, "a round bowl of rock underneath, open void below it");
            check(linked != null, "rope bridges lead into some of them");
            MarshintineHollowBridges.Bridge b = null;
            for (var q : MarshintineHollowBridges.ofCell(seed, Math.floorDiv(linked.x(), 96), Math.floorDiv(linked.z(), 96))) if (Math.abs(q.ax() - linked.x() - 0.5) < 1) b = q;
            if (b != null) {
                double sc = b.s1() - 0.5; int[] p = b.at(sc); boolean door = false;
                for (double t = b.s1() - 2; t <= b.s1() + 1; t += 0.5) { int[] q = b.at(t); int y = b.deckY(t); door |= block(seed, q[0], y + 1, q[1]) == 0 && block(seed, q[0], y + 2, q[1]) == 0; }
                check(door, "where a bridge meets the dome there is a doorway through the glass");
            }
            MarshintineWorldgenSettings lv = MarshintineWorldgenSettings.defaults(); lv.genVersion = 123; MarshintineTerrainGen.active = lv;
            InfiniteChunkWorld.Chunk legacy = new InfiniteChunkWorld.Chunk(Math.floorDiv(s.x(), 16), Math.floorDiv(s.z(), 16));
            MarshintineHollowBiomes.generate(legacy, seed);
            int g2 = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 200; y++) if ((legacy.get(x, y, z) & 0xFF) == MarshintineGameApp.CLEAR_GLASS) g2++;
            check(g2 == 0, "realms made before v0.1.42 generate exactly as before");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0142 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
