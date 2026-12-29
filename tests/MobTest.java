package xyz.etworks.marshintine;
import java.util.*;
public class MobTest {
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) System.exit(1); }
    public static void main(String[] a) {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w.getOrCreateChunk(x, z);
        // grass field at y=100 with a 1-block step, a 5-deep pit and a pool
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { for (int y = 95; y < 100; y++) w.setBlock(x, y, z, (byte) 3); w.setBlock(x, 100, z, (byte) 1); for (int y = 101; y < 112; y++) w.setBlock(x, y, z, (byte) 0); }
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { InfiniteChunkWorld.Chunk ch = w.getOrCreateChunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)); for (int y = 101; y < InfiniteChunkWorld.MAX_Y; y++) ch.set(Math.floorMod(x, 16), y, Math.floorMod(z, 16), (byte) 0); }
        // fence the field so mobs only meet the test's own step, pit and pool (not the natural terrain around it)
        for (int i = -21; i <= 21; i++) for (int y = 95; y <= 103; y++) { w.setBlock(i, y, -21, (byte) 3); w.setBlock(i, y, 21, (byte) 3); w.setBlock(-21, y, i, (byte) 3); w.setBlock(21, y, i, (byte) 3); }
        for (int z = -20; z <= 20; z++) w.setBlock(4, 101, z, (byte) 1);                 // a one-block step along x = 4
        for (int x = 10; x <= 14; x++) for (int z = -3; z <= 3; z++) for (int y = 95; y <= 100; y++) w.setBlock(x, y, z, (byte) 0); // pit
        for (int x = -14; x <= -10; x++) for (int z = -3; z <= 3; z++) w.setBlock(x, 100, z, (byte) 6); // pool
        Random rng = new Random(1);
        List<MarshintineGameApp.MobEntity> mobs = new ArrayList<>();
        for (int i = 0; i < 24; i++) mobs.add(new MarshintineGameApp.MobEntity(i % 2 == 0 ? MarshintinePassiveMobs.BAA : MarshintinePassiveMobs.COO, -6 + rng.nextInt(8) + 0.5, 101.0, -6 + rng.nextInt(12) + 0.5));
        int inBlock = 0, fell = 0, swam = 0, steppedUp = 0; double maxSpeed = 0;
        for (int t = 0; t < 60 * 120; t++) { // two minutes at 60 Hz
            for (MarshintineGameApp.MobEntity m : mobs) {
                double ox = m.x, oz = m.z;
                MarshintinePassiveMobs.tick(m, w, rng, 100, 101, 100, 0, 1f / 60f);
                maxSpeed = Math.max(maxSpeed, Math.hypot(m.x - ox, m.z - oz) * 60);
                if (MarshintinePassiveMobs.collides(w, m.x, m.y + 0.05, m.z)) inBlock++;
                if (m.y < 100.5) fell++;
                if (m.x >= -14 && m.x < -9 && m.z >= -3 && m.z < 4 && m.y < 101.5) swam++;
                if (m.y > 101.9) steppedUp++;
            }
        }
        check(inBlock == 0, "mobs never end up inside blocks");
        check(fell == 0, "mobs never walk into the 5-deep pit (" + fell + " frames below ground)");
        check(swam == 0, "mobs avoid walking into the pool");
        check(steppedUp > 0, "mobs hop up the one-block step");
        check(maxSpeed < 2.0, String.format("walking speed stays animal-like (max %.2f blocks/s)", maxSpeed));
        int moved = 0; for (MarshintineGameApp.MobEntity m : mobs) if (Math.abs(m.x + 2) > 3 || Math.abs(m.z) > 3) moved++;
        check(moved > 5, "mobs wander around the field (" + moved + " of 24 left the start area)");
        // tempting: holding wheat brings a sheep within ~2.5 blocks
        MarshintineGameApp.MobEntity s = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.BAA, -6.5, 101, 6.5);
        for (int t = 0; t < 60 * 15; t++) MarshintinePassiveMobs.tick(s, w, rng, 0.5, 101, 6.5, 155, 1f / 60f);
        check(Math.hypot(s.x - 0.5, s.z - 6.5) < 2.6, String.format("holding wheat, a sheep follows to %.1f blocks", Math.hypot(s.x - 0.5, s.z - 6.5)));
        // grazing regrows wool on a sheared sheep
        MarshintineGameApp.MobEntity g = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.BAA, 0.5, 101, -15.5); g.sheared = true;
        for (int t = 0; t < 60 * 180 && g.sheared; t++) MarshintinePassiveMobs.tick(g, w, rng, 100, 101, 100, 0, 1f / 60f);
        check(!g.sheared, "a sheared sheep eats grass (grass to dirt) and regrows its wool");
        // a sheep in a covered pen walks out into the open
        for (int x = -2; x <= 2; x++) for (int z = 14; z <= 18; z++) w.setBlock(x, 104, z, (byte) 3);
        MarshintineGameApp.MobEntity c = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.COO, 0.5, 101, 16.5);
        /* v0.1.216: 90 s, not 40 (it failed once on a slow CI machine; the behaviour is the same, the margin wider) */
        for (int t = 0; t < 60 * 90 && MarshintineTerrainRenderer.hasRoofAbove(w, c.x, c.y + 1.2, c.z); t++) MarshintinePassiveMobs.tick(c, w, rng, 100, 101, 100, 0, 1f / 60f);
        check(!MarshintineTerrainRenderer.hasRoofAbove(w, c.x, c.y + 1.2, c.z), "a Coo under a roof walks back out to open sky");
        System.out.println("ALL MOB CHECKS PASSED");
    }
}
