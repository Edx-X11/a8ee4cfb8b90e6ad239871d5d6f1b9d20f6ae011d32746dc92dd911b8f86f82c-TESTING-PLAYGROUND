package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.41: rope bridges between the Hollow's isles. */
public class V0141HollowBridgesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<String, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static InfiniteChunkWorld.Chunk chunk(long seed, int x, int z) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        return CH.computeIfAbsent(seed + ":" + cx + ":" + cz, k -> { var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(c, seed); return c; });
    }
    static int block(long seed, int x, int y, int z) { return chunk(seed, x, z).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 123 && MarshintineHollowBridges.on(on), "new realms get bridges (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            int seedsWithHome = 0, total = 0;
            for (long s = 1; s <= 60; s++) { if (!MarshintineHollowBridges.home(s).isEmpty()) seedsWithHome++; }
            for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) total += MarshintineHollowBridges.ofCell(20261236L, gx, gz).size();
            check(seedsWithHome >= 54, "nearly every realm has a bridge out from the home island (" + seedsWithHome + " of 60)");
            check(total >= 12, total + " bridges across the archipelago of one realm");
            boolean gentle = true, clear = true;
            for (long s = 1; s <= 20; s++) for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++)
                for (var b : MarshintineHollowBridges.ofCell(s, gx, gz)) {
                    for (double t = b.s1(); t < b.s2(); t += 1) gentle &= Math.abs(b.deckY(t + 1) - b.deckY(t)) <= 1;
                    for (double t = b.s1(); t <= b.s2(); t += 2) { int[] p = b.at(t); clear &= !MarshintineHollowCathedral.near(s, p[0], p[1], 3); }
                    gentle &= b.length() <= MarshintineHollowBridges.SPHERE_SPAN;   // isle to isle 64, into a biosphere 80
                }
            check(gentle, "every bridge rises at most one block a step (no climbs), and none is longer than " + MarshintineHollowBridges.SPHERE_SPAN);
            check(clear, "no bridge runs onto the cathedral's rock");
            long seed = 20261236L;
            for (var b : MarshintineHollowBridges.home(seed)) {
                boolean deck = true, head = true; int lanterns = 0, ropes = 0;
                for (double t = b.s1(); t <= b.s2(); t += 0.5) {
                    int[] p = b.at(t);
                    double sc = (p[0] + 0.5 - b.ax()) * b.ux() + (p[1] + 0.5 - b.az()) * b.uz();   // the column's own place along the bridge
                    int y = b.deckY(sc);
                    deck &= block(seed, p[0], y, p[1]) == MarshintineGameApp.PLANKS;
                    head &= block(seed, p[0], y + 1, p[1]) == 0 && block(seed, p[0], y + 2, p[1]) == 0;
                }
                for (double t = b.s1() - 1; t <= b.s2() + 1; t += 1) for (int side = -3; side <= 3; side++) {
                    int x = (int) Math.floor(b.ax() + b.ux() * t + b.uz() * side * 0.7), z = (int) Math.floor(b.az() + b.uz() * t - b.ux() * side * 0.7);
                    int y = b.deckY(t);
                    for (int k = -7; k <= 4; k++) { int id = block(seed, x, y + k, z); if (id == MarshintineGameApp.LANTERN) lanterns++; }
                }
                check(deck && head, String.format("home bridge, span %.0f: an unbroken plank deck with headroom all the way across", b.length()));
                check(lanterns >= 2, "  with lanterns at its ends (" + lanterns + ")");
            }
            MarshintineHollowBridges.Bridge b0 = MarshintineHollowBridges.home(seed).get(0);
            int[] mid = b0.at((b0.s1() + b0.s2()) / 2);
            InfiniteChunkWorld.Chunk legacy = new InfiniteChunkWorld.Chunk(Math.floorDiv(mid[0], 16), Math.floorDiv(mid[1], 16));
            MarshintineWorldgenSettings lv = MarshintineWorldgenSettings.defaults(); lv.genVersion = 122; MarshintineTerrainGen.active = lv;
            MarshintineHollowBiomes.generate(legacy, seed);
            int planks = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 220; y++) if ((legacy.get(x, y, z) & 0xFF) == MarshintineGameApp.PLANKS) planks++;
            check(planks == 0, "realms made before v0.1.41 generate exactly as before (no bridges)");
            MarshintineHollowBridges.CACHE.clear();
            MarshintineTerrainGen.active = on;
            check(MarshintineHollowBridges.home(seed).get(0).equals(b0), "the same realm always plans the same bridges");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0141 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
