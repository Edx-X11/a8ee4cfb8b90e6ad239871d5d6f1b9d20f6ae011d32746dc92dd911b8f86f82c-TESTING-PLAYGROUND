package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.85: The Depths Awaken, part four. The spires' roots and their roothearts. */
public class V0185RootsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        int H = MarshintineStates114.STONE_HOST;
        check(MarshintineWorld114.GEN_VERSION >= 151, "new realms are generated at version 151");
        check(MarshintineAbyss.S_ABYSS_ROOT == 86 && MarshintineAbyss.S_ROOTHEART == 87, "Smooth Stone states 86 (abyss root) and 87 (rootheart)");
        check(MarshintineStates114.dropFor(H, 86) == 507 && MarshintineStates114.dropFor(H, 87) == 506 && MarshintineStates114.cubeTile(H, 86, 0) != null && MarshintineStates114.cubeTile(H, 87, 0) != null, "they have faces and drop their items");
        check(MarshintineAbyss.lightAs(87) == MarshintineGameApp.TORCH && MarshintineAbyss.lightAs(85) == 48 && MarshintineTools121.requiredTier(H, 87) == 0, "roothearts glow, and come away by hand");
        var heart = MarshintineItemRegistry.get(506); var root = MarshintineItemRegistry.get(507);
        check(heart != null && "rootheart".equals(heart.key) && heart.foodRestore >= 9, "506 rootheart: the most filling food in the Hollow (" + (heart == null ? 0 : heart.foodRestore) + ")");
        check(root != null && "abyss_root".equals(root.key) && root.placeMeta == 86, "507 abyss root, a building block");
        check(MarshintineAtlasExt2.icon16(506) != null && MarshintineAtlasExt2.icon16(507) != null, "both have icons");
        String ids = Files.readString(Path.of("IDS.md")), data = Files.readString(Path.of("data/marshintine_items.rbis"));
        check(ids.contains("| 506 | rootheart |") && ids.contains("| 507 | abyss_root |") && data.contains("id: 506,") && data.contains("id: 507,"), "listed in IDS.md and the item data");

        // ---- the roots ----
        var s151 = MarshintineWorldgenSettings.defaults(); s151.genVersion = 151; MarshintineTerrainGen.active = s151;
        MarshintineAbyss.Spire sp = MarshintineAbyss.of(seed, 0, -1);
        var roots = MarshintineAbyss.roots(seed, sp);
        check(roots.length >= 4 && roots.length <= 6, roots.length + " roots");
        boolean shape = true;
        for (var r : roots) {
            double[] st = r.path()[0], en = r.path()[r.path().length - 1];
            shape &= st[1] > MarshintineAbyss.BASE_Y - 1 && en[1] < MarshintineAbyss.BASE_Y - 35 && en[1] > MarshintineOldKeeps.HOLLOW_FLOOR + 20;
            shape &= Math.hypot(en[0] - sp.x(), en[2] - sp.z()) > Math.hypot(st[0] - sp.x(), st[2] - sp.z()) + 6;
            shape &= st[3] > en[3] + 1;
        }
        check(shape, "each leaves the base, spreads out, thins, and drops 40..100 blocks, never into the void");
        int rootBlocks = 0, hearts = 0, low = 0;
        Map<Long, InfiniteChunkWorld.Chunk> m = new HashMap<>();
        for (int cx = Math.floorDiv(sp.x() - 40, 16); cx <= Math.floorDiv(sp.x() + 40, 16); cx++)
            for (int cz = Math.floorDiv(sp.z() - 40, 16); cz <= Math.floorDiv(sp.z() + 40, 16); cz++) {
                var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineAbyss.apply(c, seed); m.put(InfiniteChunkWorld.key(cx, cz), c);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = MarshintineOldKeeps.HOLLOW_FLOOR; y < MarshintineAbyss.BASE_Y + 3; y++) {
                    if ((c.get(x, y, z) & 0xFF) != H) continue;
                    int me = c.meta(x, y, z);
                    if (me == 86) rootBlocks++; else if (me == 87) { hearts++; low = Math.min(low, y); }
                }
            }
        check(rootBlocks > 600, "the roots are built (" + rootBlocks + " blocks)");
        check(hearts > roots.length * 25, "each ends in a rootheart bulb (" + hearts + " blocks)");
        boolean centred = true;
        for (var r : roots) { double[] hc = MarshintineAbyss.heart(r); var c = m.get(InfiniteChunkWorld.key(Math.floorDiv((int) Math.floor(hc[0]), 16), Math.floorDiv((int) Math.floor(hc[2]), 16))); int x = (int) Math.floor(hc[0]), y = (int) Math.floor(hc[1]), z = (int) Math.floor(hc[2]); centred &= c != null && (c.get(x & 15, y, z & 15) & 0xFF) == H && c.meta(x & 15, y, z & 15) == 87; }
        check(centred, "a heart hangs at every root's tip");
        // the spire itself is untouched by its roots
        boolean spire = true;
        for (int y = MarshintineAbyss.BASE_Y; y < MarshintineAbyss.BASE_Y + 20; y++) { int k = MarshintineAbyss.at(seed, sp, sp.x(), y, sp.z()); var c = m.get(InfiniteChunkWorld.key(Math.floorDiv(sp.x(), 16), Math.floorDiv(sp.z(), 16))); if (k == 1) spire &= c.meta(sp.x() & 15, y, sp.z() & 15) == MarshintineOldKeeps.S_HOLLOWSTONE; }
        check(spire, "roots grow only into the air, never through the spire");
        var s150 = MarshintineWorldgenSettings.defaults(); s150.genVersion = 150; MarshintineTerrainGen.active = s150;
        var en = roots[0].path()[roots[0].path().length / 2];
        var c2 = new InfiniteChunkWorld.Chunk(Math.floorDiv((int) en[0], 16), Math.floorDiv((int) en[2], 16)); MarshintineAbyss.apply(c2, seed);
        check(c2.get((int) Math.floor(en[0]) & 15, (int) Math.floor(en[1]), (int) Math.floor(en[2]) & 15) == 0, "realms from before v0.1.85 keep their spires rootless");
        // tunnelling takes roots along
        check(MarshintineAbyss.takesAlong(H, 86, H, 86, false), "an abyssite pickaxe tunnels through root");

        System.out.println(fails == 0 ? "ALL " + n + " V0185 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
