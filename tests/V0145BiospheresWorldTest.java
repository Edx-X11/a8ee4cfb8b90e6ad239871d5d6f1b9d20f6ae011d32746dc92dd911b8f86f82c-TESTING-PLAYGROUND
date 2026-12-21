package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.45: the Biospheres world type. */
public class V0145BiospheresWorldTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<String, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static int block(long seed, int x, int y, int z) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        var c = CH.computeIfAbsent(seed + ":" + cx + ":" + cz, k -> { var cc = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineBiosphereWorld.generate(cc, seed); return cc; });
        return c.get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF;
    }

    public static void main(String[] a) {
        check(MarshintinePresets.of("biospheres") == MarshintinePresets.BIOSPHERES && MarshintinePresets.NAMES[MarshintinePresets.BIOSPHERES].equals("BIOSPHERES"), "a sixth world type, BIOSPHERES, for Create Realm, the launcher and the server");
        check(MarshintinePresets.empty(MarshintinePresets.BIOSPHERES), "no normal land, strata or structures under it");
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.preset = MarshintinePresets.BIOSPHERES;
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(5, -3);
        check(MarshintinePresets.generate(c, s, 9L) && (c.get(3, 40, 3) & 0xFF) == MarshintineGameApp.WATER && (c.get(3, MarshintineBiosphereWorld.SEA_LEVEL + 1, 3) & 0xFF) != MarshintineGameApp.WATER, "the preset writes its own chunks: a calm sea below");
        long seed = 20261245L;
        double[] sp = MarshintinePresets.spawn(MarshintinePresets.BIOSPHERES);
        int ground = -1; for (int y = (int) sp[1]; y > (int) sp[1] - 6; y--) { int id = block(seed, (int) Math.floor(sp[0]), y, (int) Math.floor(sp[2])); if (id != 0) { ground = id; break; } }
        check(ground == MarshintineGameApp.GRASS || ground == MarshintineGameApp.ROSE_FLOWER || ground == MarshintineGameApp.HEATHER_FERN, "you start on the grass of a meadow dome in the middle (found " + ground + ")");
        check(MarshintineBiosphereWorld.sphere(seed, 0, 0).kind() == MarshintineHollowSpheres.MEADOW, "the first dome is always a gentle meadow");
        Set<Integer> kinds = new HashSet<>(); double slope = 0; boolean inCell = true;
        for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) {
            var q = MarshintineBiosphereWorld.sphere(seed, gx, gz); kinds.add(q.kind());
            inCell &= q.x() - q.r() > gx * MarshintineBiosphereWorld.CELL && q.x() + q.r() < (gx + 1) * MarshintineBiosphereWorld.CELL && q.z() - q.r() > gz * MarshintineBiosphereWorld.CELL && q.z() + q.r() < (gz + 1) * MarshintineBiosphereWorld.CELL;
            for (var n : new MarshintineHollowSpheres.Sphere[]{MarshintineBiosphereWorld.sphere(seed, gx + 1, gz), MarshintineBiosphereWorld.sphere(seed, gx, gz + 1)}) {
                double span = Math.hypot(n.x() - q.x(), n.z() - q.z()) - q.r() - n.r() + 6;
                slope = Math.max(slope, Math.abs(n.y() - q.y()) / Math.max(1, span));
            }
        }
        check(kinds.size() == 7, "seven kinds of dome: meadow, loch, pinewood, heather moor, snowcap, autumn wood and sands (" + kinds.size() + ")");
        check(inCell, "every dome sits wholly in its own square of the grid, so domes never run into each other");
        check(slope < 0.65, String.format("neighbouring domes stay close in height, so every bridge is walkable (steepest %.2f)", slope));
        var a0 = MarshintineBiosphereWorld.sphere(seed, 0, 0); var a1 = MarshintineBiosphereWorld.sphere(seed, 1, 0);
        int mx = (a0.x() + a1.x()) / 2, mz = (a0.z() + a1.z()) / 2, deck = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 60; y < 120; y++) if (block(seed, mx + dx, y, mz + dz) == MarshintineGameApp.PLANKS) deck++;
        check(deck > 0, "a rope bridge runs between neighbouring domes");
        int orbs = 0; for (int gx = -6; gx <= 6; gx++) for (int gz = -6; gz <= 6; gz++) if (MarshintineBiosphereWorld.orb(seed, gx, gz) != null) orbs++;
        check(orbs > 30 && orbs < 100, "ore orbs hang between them (" + orbs + " in 169 squares)");
        var near = MarshintineBiosphereWorld.near(seed, a0.x() + 5, a0.z() + 2);
        check(a0.equals(near), "the game knows which dome you are in (for its animals)");
        int snowTop = 0;
        for (int gx = -8; gx <= 8 && snowTop == 0; gx++) for (int gz = -8; gz <= 8 && snowTop == 0; gz++) { var q = MarshintineBiosphereWorld.sphere(seed, gx, gz); if (q.kind() == MarshintineHollowSpheres.SNOWCAP) { for (int y = q.y() + 4; y > q.y() - 4; y--) { int id = block(seed, q.x() + 2, y, q.z() + 2); if (id != 0 && id != MarshintineGameApp.LOG && id != MarshintineGameApp.LEAVES) { snowTop = id; break; } } } }
        check(snowTop == MarshintineGameApp.SNOW_BLOCK || snowTop == MarshintineGameApp.BERRY_BUSH, "snowcap domes are snow-covered (" + snowTop + ")");
        System.out.println(fails == 0 ? "ALL V0145 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
