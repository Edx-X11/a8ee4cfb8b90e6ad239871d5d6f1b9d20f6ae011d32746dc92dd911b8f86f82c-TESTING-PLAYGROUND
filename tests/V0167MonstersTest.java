package xyz.etworks.marshintine;

import java.util.List;
import java.util.Random;

/** v0.1.67: monsters find their way to the player, and wear their new models. */
public class V0167MonstersTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static InfiniteChunkWorld w;
    static final int Y = 400;   // a test floor high in the empty sky

    static void floor() {
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { w.setBlock(x, Y - 1, z, (byte) 3); for (int y = Y; y < Y + 8; y++) w.setBlock(x, y, z, (byte) 0); }
    }

    public static void main(String[] a) {
        w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -3; x <= 2; x++) for (int z = -3; z <= 2; z++) w.getOrCreateChunk(x, z);
        floor();

        // ---- routes ----
        // a wall from z -8 to 8 at x = 0, three high: the way round is past its end
        for (int z = -8; z <= 8; z++) for (int y = Y; y < Y + 3; y++) w.setBlock(0, y, z, (byte) 3);
        MarshintineMobPath.Path p = MarshintineMobPath.find(w, -5, Y, 0, 5, Y, 0, 2, false);
        check(p != null && p.complete(), "a route is found round a wall");
        boolean ok = true; int[] prev = {-5, Y, 0};
        for (int[] s : p.steps()) { ok &= MarshintineMobPath.standable(w, s[0], s[1], s[2], 2) && Math.abs(s[0] - prev[0]) <= 1 && Math.abs(s[2] - prev[2]) <= 1; prev = s; }
        check(ok, "every step of it can be stood on and follows the last (" + p.size() + " steps)");
        check(p.size() >= 18, "and it goes round the end of the wall, not through it");
        check(!MarshintineMobPath.straightLine(w, -5.5, Y, 0.5, 5.5, 0.5, 2), "the straight line through the wall is seen as blocked");
        floor();
        check(MarshintineMobPath.straightLine(w, -5.5, Y, 0.5, 5.5, 0.5, 2), "with the wall gone the way is straight");
        // a one-block step up and a three-block drop are fine, a four-block drop is not
        for (int x = 0; x <= 6; x++) for (int z = -3; z <= 3; z++) w.setBlock(x, Y, z, (byte) 3);
        p = MarshintineMobPath.find(w, -3, Y, 0, 4, Y + 1, 0, 2, false);
        check(p != null && p.complete(), "a creature steps up one block on its route");
        floor();
        for (int x = 1; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = Y - 4; y < Y; y++) w.setBlock(x, y, z, (byte) 0);   // a pit 4 deep
        for (int x = 1; x <= 12; x++) for (int z = -12; z <= 12; z++) w.setBlock(x, Y - 5, z, (byte) 3);
        p = MarshintineMobPath.find(w, -2, Y, 0, 6, Y - 4, 0, 2, false);
        check(p == null || !p.complete(), "no creature plans a four-block drop");
        for (int x = 1; x <= 12; x++) for (int z = -12; z <= 12; z++) w.setBlock(x, Y - 4, z, (byte) 3);   // now 3 deep
        p = MarshintineMobPath.find(w, -2, Y, 0, 6, Y - 3, 0, 2, false);
        check(p != null && p.complete(), "but a three-block drop is fine");
        floor(); for (int x = 1; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = Y - 5; y < Y - 1; y++) w.setBlock(x, y, z, (byte) 3);
        // lava across the way, with a bridge of stone at one end
        for (int z = -20; z <= 20; z++) { MarshintineLava.set(w, 0, Y - 1, z, 0); w.setBlock(0, Y, z, (byte) 0); }
        w.setBlock(0, Y - 1, 15, 3, 0);
        p = MarshintineMobPath.find(w, -5, Y, 0, 5, Y, 0, 2, false);
        boolean lavaFree = p != null; if (p != null) for (int[] s : p.steps()) lavaFree &= !(s[0] == 0 && s[2] != 15);
        check(lavaFree && p.complete(), "a route never crosses lava (it takes the bridge)");
        for (int z = -20; z <= 20; z++) w.setBlock(0, Y - 1, z, 3, 0);
        floor();
        // a crag spider climbs a 4-high wall the others must walk round
        for (int z = -20; z <= 20; z++) for (int y = Y; y < Y + 4; y++) w.setBlock(0, y, z, (byte) 3);
        p = MarshintineMobPath.find(w, -3, Y, 0, 3, Y, 0, 1, true);
        check(p != null && p.complete(), "a Crag Spider climbs straight over a wall");
        MarshintineMobPath.Path walker = MarshintineMobPath.find(w, -3, Y, 0, 3, Y, 0, 2, false);
        check(walker == null || !walker.complete(), "where a walker can find no way");
        floor();

        // ---- a real hunt: a Drovi behind a wall gets to the player ----
        for (int z = -6; z <= 6; z++) for (int y = Y; y < Y + 3; y++) w.setBlock(0, y, z, (byte) 3);
        MarshintineHostiles.daylight = 0f; MarshintineHostiles.playerCreative = false;
        Random rng = new Random(3);
        /* v0.1.247 monsters have to sense you now (MarshintineMonsterMinds): a still, quiet player behind the wall stays hidden */
        MarshintineGameApp.MobEntity quiet = MarshintineHostiles.create(MarshintineHostiles.DROVI, -4.5, Y, 0.5, new Random(4));
        MarshintinePassiveMobs.worldMobs = List.of(quiet);
        MarshintineHostiles.playerMoving = false; MarshintineHostiles.playerSneaking = false; MarshintineMinds.psprint = false;
        double quietClosest = 99;
        for (int i = 0; i < 20 * 10; i++) { MarshintinePassiveMobs.tick(quiet, w, new Random(i), 4.5, Y, 0.5, 0, 0.05f); quietClosest = Math.min(quietClosest, Math.hypot(quiet.x - 4.5, quiet.z - 0.5)); MarshintinePassiveMobs.pendingPlayerDamage = 0; }
        check(quietClosest > 4.0, "v0.1.247: a Drovi can't find a still, quiet player behind a wall (closest " + String.format("%.1f", quietClosest) + ")");
        /* ...but a sprinting one is heard through it (14 blocks), and then the hunt goes round the wall as before */
        MarshintineHostiles.playerMoving = true; MarshintineMinds.psprint = true;
        MarshintineGameApp.MobEntity d = MarshintineHostiles.create(MarshintineHostiles.DROVI, -4.5, Y, 0.5, rng);
        MarshintinePassiveMobs.worldMobs = List.of(d);
        double px = 4.5, py = Y, pz = 0.5; float maxTurn = 0; float lastYaw = d.yaw; double closest = 99;
        for (int i = 0; i < 20 * 20; i++) {
            MarshintinePassiveMobs.tick(d, w, rng, px, py, pz, 0, 0.05f);
            maxTurn = Math.max(maxTurn, Math.abs(MarshintinePassiveMobs.wrap(d.yaw - lastYaw))); lastYaw = d.yaw;
            closest = Math.min(closest, Math.hypot(d.x - px, d.z - pz));
            MarshintinePassiveMobs.pendingPlayerDamage = 0;
        }
        check(closest < 2.6, "a hunting Drovi gets round the wall to the player within 20 s (closest " + String.format("%.1f", closest) + ")");
        MarshintineHostiles.playerMoving = false; MarshintineMinds.psprint = false;
        check(maxTurn <= 14f, "it turns smoothly, no sudden spins (largest turn in a frame " + String.format("%.1f", maxTurn) + " degrees)");
        // two hunters do not end up standing in one another
        floor();
        MarshintineGameApp.MobEntity s1 = MarshintineHostiles.create(MarshintineHostiles.SKELETON, -6.5, Y, 0.5, rng), s2 = MarshintineHostiles.create(MarshintineHostiles.SKELETON, -6.5, Y, 0.8, rng);
        MarshintinePassiveMobs.worldMobs = List.of(s1, s2);
        for (int i = 0; i < 200; i++) { MarshintinePassiveMobs.tick(s1, w, rng, px, py, pz, 0, 0.05f); MarshintinePassiveMobs.tick(s2, w, rng, px, py, pz, 0, 0.05f); MarshintinePassiveMobs.pendingPlayerDamage = 0; }
        check(Math.hypot(s1.x - s2.x, s1.z - s2.z) > 0.6, "two hunters spread out instead of standing in each other (" + String.format("%.2f", Math.hypot(s1.x - s2.x, s1.z - s2.z)) + ")");
        // a hunter at a sheer 6-block ledge stops there, facing on, instead of spinning round
        floor();
        for (int x = 1; x <= 20; x++) for (int z = -20; z <= 20; z++) for (int y = Y - 8; y < Y; y++) w.setBlock(x, y, z, (byte) 0);
        MarshintineGameApp.MobEntity e = MarshintineHostiles.create(MarshintineHostiles.SKELETON, -0.5, Y, 0.5, rng);
        MarshintinePassiveMobs.worldMobs = List.of(e); e.yaw = 90; e.bodyYaw = 90;
        float yaw0 = e.yaw; double ex0 = e.x;
        for (int i = 0; i < 60; i++) { MarshintinePassiveMobs.tick(e, w, rng, 8.5, Y - 6, 0.5, 0, 0.05f); MarshintinePassiveMobs.pendingPlayerDamage = 0; }
        check(e.y > Y - 0.5 && Math.abs(MarshintinePassiveMobs.wrap(e.yaw - yaw0)) < 30, "a hunter does not walk off a sheer drop, nor spin away from it");

        // ---- models and their tiles ----
        for (int k = MarshintineHostiles.FIRST; k <= MarshintineHostiles.LAST; k++) check(MarshintineHostileModels.handles(k), "creature " + k + " has its new model");
        int painted = 0;
        for (int t = 64; t <= MarshintineHostileModels.T_STRING; t++) { int c = MarshintineHostileModels.texel(t, 7, 7, 0.5); if (c != MarshintineHostileModels.rgb(100, 45, 100)) painted++; }
        check(painted == MarshintineHostileModels.T_STRING - 63, "every new tile is painted (" + painted + ")");
        int face = 0; for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (MarshintineHostileModels.texel(MarshintineHostileModels.T_SKULL_FACE, x, y, 0.5) == MarshintineHostileModels.rgb(255, 120, 40)) face++;
        check(face > 2, "the skull's sockets glow like embers");
        int holes = 0; for (int y = 0; y < 16; y++) if ((MarshintineHostileModels.texel(MarshintineHostileModels.T_RIBS, 5, y, 0.5) >>> 24) == 0) holes++;
        check(holes >= 6, "you can see between the ribs");
        check(MarshintinePassiveMobs.ROWS >= 16, "the mob sheet has room for at least 128 tiles");

        System.out.println(fails == 0 ? "ALL V0167 CHECKS PASSED (" + n + ")" : fails + " of " + n + " V0167 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
