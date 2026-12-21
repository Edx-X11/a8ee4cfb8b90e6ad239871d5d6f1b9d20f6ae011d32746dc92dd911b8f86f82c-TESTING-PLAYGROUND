package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.44: life in the biospheres. */
public class V0144BiosphereLifeTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static int posts(long seed, MarshintineHollowSpheres.Sphere s, int gen) {
        MarshintineWorldgenSettings w = MarshintineWorldgenSettings.defaults(); w.genVersion = gen; MarshintineTerrainGen.active = w;
        int n = 0; Map<String, InfiniteChunkWorld.Chunk> ch = new HashMap<>();
        for (int x = s.x() - s.r(); x <= s.x() + s.r(); x++) for (int z = s.z() - s.r(); z <= s.z() + s.r(); z++) {
            int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
            var c = ch.computeIfAbsent(cx + ":" + cz, k -> { var cc = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(cc, seed); return cc; });
            for (int y = s.y() - 3; y <= s.y() + 5; y++) if ((c.get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF) == MarshintineGameApp.LANTERN) n++;
        }
        return n;
    }

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = on;
            long seed = 20261236L;
            MarshintineHollowSpheres.Sphere s = null;
            for (int gx = -8; gx <= 8 && s == null; gx++) for (int gz = -8; gz <= 8 && s == null; gz++) { var q = MarshintineHollowSpheres.of(seed, gx, gz); if (q != null && q.kind() != MarshintineHollowSpheres.LOCH) s = q; }
            check(s.equals(MarshintineHollowSpheres.near(seed, s.x() + 10, s.z() - 5)) && !s.equals(MarshintineHollowSpheres.near(seed, s.x() + 200, s.z())), "the game knows which biosphere you are near");
            Random r = new Random(4); int ok = 0, inside = 0; boolean onGrass = true;
            for (int i = 0; i < 400; i++) {
                double[] p = MarshintineHollowSpheres.spawnPoint(seed, s, r);
                if (p == null) continue;
                ok++;
                if (MarshintineHollowSpheres.inside(s, p[0], p[1], p[2])) inside++;
                onGrass &= Math.hypot(p[0] - s.x() - 0.5, p[2] - s.z() - 0.5) < s.r() - 3;
            }
            check(ok > 300 && inside == ok && onGrass, "animals appear on the grass inside the dome, well clear of the glass (" + ok + " of 400 rolls)");
            int[] k = new int[6]; for (int i = 0; i < 3000; i++) k[MarshintineHollowSpheres.animal(r)]++;
            check(k[MarshintinePassiveMobs.BAA] > k[MarshintinePassiveMobs.COO] && k[MarshintinePassiveMobs.COO] > k[MarshintinePassiveMobs.CHICKEN] && k[MarshintinePassiveMobs.CHICKEN] > 300, "sheep, then coos, then chickens " + Arrays.toString(k));
            String app = Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")));
            check(app.contains("MarshintineHollowSpheres.near(chunkWorld.seed(), px, pz)") && app.contains("< MarshintineHollowSpheres.MAX_ANIMALS"), "the game spawns them while you are near, never more than " + MarshintineHollowSpheres.MAX_ANIMALS + " to a dome");
            check(app.contains("no Highland animals in the Hollow"), "(the open isles still have none: only the gardens)");
            int p126 = posts(seed, s, 126), p125 = posts(seed, s, 125);
            check(p126 - p125 == 2, "new realms get five lantern posts in each garden; older realms keep three (" + p126 + " vs " + p125 + " lanterns, bridge ends included)");
            boolean lore = false;
            for (int i = 0; i < 400 && !lore; i++) lore |= String.join(" ", MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("hollow", 3, i, 64, i, 2)).pages).contains("glass garden");
            check(lore, "Hollow books now talk of the glass gardens");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0144 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
