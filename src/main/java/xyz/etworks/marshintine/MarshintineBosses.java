package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.9 bosses of the Misty Veil (original designs).
 * <ul>
 *   <li><b>Cairn Colossus</b> (kind 21, 300 HP): a giant of stacked cairn stones that wakes when you step onto the
 *       Great Cairn's dais. It lumbers after you, slams the ground (8 damage and a shove to anyone within 5 blocks,
 *       telegraphed by a 1.2 s wind-up), and hurls boulders when you keep your distance. At half health it calls two
 *       Skeleton Swordsmen out of the ring. Drops the Master Runestone of the Cairn (the Cairn's Ward: a fifth less damage, for good).</li>
 *   <li><b>Abyssal Loch Leviathan</b> (kind 22, 350 HP): a long sea-serpent that circles the Abyssal Loch. It surges
 *       at swimmers and boats (7 damage), raises spouts that throw you upward, and sounds the deep: every 12 s it dives
 *       for 4 s and can't be hurt. Drops the Master Runestone of the Loch.</li>
 * </ul>
 * Each wakes once per realm (the defeat is saved), shows a boss bar, and never despawns.
 */
public final class MarshintineBosses {
    private MarshintineBosses() {}

    public static final int COLOSSUS = 21, LEVIATHAN = 22;
    public static final float SLAM_WINDUP = 1.2f, SLAM_RADIUS = 5f, SLAM_DAMAGE = 8f, LUNGE_DAMAGE = 7f;

    public static boolean isBoss(int kind) { return kind == COLOSSUS || kind == LEVIATHAN; }
    public static String title(int kind) { return kind == COLOSSUS ? "CAIRN COLOSSUS" : "ABYSSAL LOCH LEVIATHAN"; }

    /** What a boss did this tick, for the game to apply: {type, x, y, z, a, b}. type 1 slam, 2 boulder, 3 lunge, 4 spout, 5 summon. */
    public static final List<double[]> EVENTS = new ArrayList<>();
    /** Thrown boulders: {x, y, z, vx, vy, vz, age}. */
    public static final List<double[]> BOULDERS = new ArrayList<>();

    /** Per-boss state lives in the mob's spare fields: timer (attack clock), stateTimer (phase clock), state (phase bits). */
    public static double steer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, float dt) {
        double dx = px - m.x, dz = pz - m.z, dist = Math.hypot(dx, dz);
        m.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        m.bodyYaw += (m.yaw - m.bodyYaw) * Math.min(1f, dt * 3f);
        m.timer -= dt; m.stateTimer += dt;
        if (m.kind == COLOSSUS) {
            float hpFrac = m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(COLOSSUS);
            if ((m.state & 1) == 0 && hpFrac < 0.5f) { m.state |= 1; EVENTS.add(new double[]{5, m.x, m.y, m.z, 0, 0}); }   // calls its guard once
            if ((m.state & 2) != 0) {                                    // winding up a slam
                if (m.stateTimer >= SLAM_WINDUP) { m.state &= ~2; EVENTS.add(new double[]{1, m.x, m.y, m.z, SLAM_RADIUS, SLAM_DAMAGE}); m.timer = 3.5f; }
                m.vx = m.vz = 0; return 0;
            }
            if (m.timer <= 0 && dist < 6) { m.state |= 2; m.stateTimer = 0; return 0; }
            if (m.timer <= 0 && dist > 10 && dist < 40) {                // throw a boulder
                double t = dist / 16.0;
                BOULDERS.add(new double[]{m.x, m.y + 3.2, m.z, dx / t, (py + 1 - (m.y + 3.2)) / t + 9.8 * t / 2, dz / t, 0});
                EVENTS.add(new double[]{2, m.x, m.y + 3, m.z, 0, 0});
                m.timer = 4.5f;
            }
            if (dist > 3.5) { m.targetX = px; m.targetZ = pz; m.driven = true; return 0.9; }
            m.driven = false; return 0;
        }
        // Leviathan: stays in its loch
        double lx = MarshintineMistyVeil.LOCH[0], lz = MarshintineMistyVeil.LOCH[1];
        boolean diving = (m.state & 4) != 0;
        if (m.stateTimer > (diving ? 4 : 12)) { m.state ^= 4; m.stateTimer = 0; diving = !diving; }
        double ang = Math.atan2(m.z - lz, m.x - lx) + dt * 0.35, r = 14;
        double pdl = Math.hypot(px - lx, pz - lz);
        boolean playerInLoch = pdl < MarshintineMistyVeil.LOCH_R;
        double tx = lx + Math.cos(ang) * r, tz = lz + Math.sin(ang) * r;
        if (playerInLoch && !diving) { tx = px; tz = pz; }
        double ty = diving ? MarshintineMistyVeil.GROUND - 16 : MarshintineMistyVeil.GROUND - 1.5;
        double sp = playerInLoch && !diving ? 7.5 : 4.0;
        double ddx = tx - m.x, ddz = tz - m.z, dd = Math.max(0.01, Math.hypot(ddx, ddz));
        m.vx = ddx / dd * sp; m.vz = ddz / dd * sp; m.vy = (ty - m.y) * 1.5;
        m.x += m.vx * dt; m.z += m.vz * dt; m.y += m.vy * dt;
        if (!diving && playerInLoch && m.timer <= 0) {
            if (dist < 3.2 && Math.abs(py - m.y) < 3) { EVENTS.add(new double[]{3, m.x, m.y, m.z, 2.5, LUNGE_DAMAGE}); m.timer = 2.5f; }
            else if (rng.nextInt(3) == 0) { EVENTS.add(new double[]{4, px, MarshintineMistyVeil.GROUND - 1, pz, 3, 2}); m.timer = 5f; }
            else m.timer = 1f;
        }
        return -1;   // it moved itself
    }

    /** Can the boss be hurt right now? (The Leviathan can't while it is deep.) */
    public static boolean vulnerable(MarshintineGameApp.MobEntity m) { return m.kind != LEVIATHAN || (m.state & 4) == 0; }

    /** Boulders fly; returns the ones that landed this tick as {x, y, z}. */
    public static List<double[]> tickBoulders(InfiniteChunkWorld w, float dt) {
        List<double[]> landed = new ArrayList<>();
        for (Iterator<double[]> it = BOULDERS.iterator(); it.hasNext(); ) {
            double[] b = it.next();
            b[4] -= 9.8 * dt; b[0] += b[3] * dt; b[1] += b[4] * dt; b[2] += b[5] * dt; b[6] += dt;
            boolean hit = b[6] > 6 || MarshintineBlockProps.hasCollision(w.getBlockIfLoaded((int) Math.floor(b[0]), (int) Math.floor(b[1]), (int) Math.floor(b[2])));
            if (hit) { it.remove(); landed.add(new double[]{b[0], b[1], b[2]}); }
        }
        return landed;
    }

    // ------------------------------------------------------------------------------------------
    // Drawing (untextured, shaded boxes like the cage figures)
    // ------------------------------------------------------------------------------------------

    public static void draw(MarshintineGameApp.MobEntity m, float time) {
        glDisable(GL_TEXTURE_2D);
        float hurt = m.hurtTimer > 0 ? 0.35f : 0f;
        if (m.kind == COLOSSUS) {
            boolean wind = (m.state & 2) != 0;
            float lift = wind ? Math.min(1f, m.stateTimer / SLAM_WINDUP) * 1.2f : 0f;
            box(-1.0f, 0f, -0.6f, -0.2f, 1.6f, 0.4f, 0.42f + hurt, 0.44f, 0.40f);        // legs
            box(0.2f, 0f, -0.6f, 1.0f, 1.6f, 0.4f, 0.40f + hurt, 0.42f, 0.38f);
            box(-1.3f, 1.6f, -0.9f, 1.3f, 3.6f, 0.8f, 0.50f + hurt, 0.52f, 0.48f);         // stacked body
            box(-0.9f, 2.2f, 0.8f, 0.9f, 3.2f, 0.95f, 0.30f, 0.62f, 0.38f);               // moss
            box(-0.7f, 3.6f, -0.6f, 0.7f, 4.6f, 0.6f, 0.55f + hurt, 0.56f, 0.52f);         // head stone
            box(-0.45f, 3.95f, 0.6f, -0.15f, 4.15f, 0.65f, 0.7f, 0.95f, 0.75f);           // lichen eyes
            box(0.15f, 3.95f, 0.6f, 0.45f, 4.15f, 0.65f, 0.7f, 0.95f, 0.75f);
            box(-2.1f, 1.9f + lift, -0.5f, -1.3f, 3.5f + lift, 0.5f, 0.46f + hurt, 0.47f, 0.43f);   // arms (raised in the wind-up)
            box(1.3f, 1.9f + lift, -0.5f, 2.1f, 3.5f + lift, 0.5f, 0.46f + hurt, 0.47f, 0.43f);
        } else {
            float sway = (float) Math.sin(time * 3) * 0.4f;
            for (int i = 0; i < 9; i++) {
                float z = -i * 1.1f, x = (float) Math.sin(time * 2 + i * 0.7) * 0.5f * (i / 9f), s = 0.9f - i * 0.07f;
                float r = 0.12f + i * 0.01f + hurt, g = 0.30f + i * 0.02f, b = 0.38f + i * 0.02f;
                box(x - s, -s * 0.8f, z - 0.55f, x + s, s * 0.8f, z + 0.55f, r, g, b);
                if (i % 2 == 0) box(x - 0.1f, s * 0.8f, z - 0.3f, x + 0.1f, s * 0.8f + 0.5f, z + 0.3f, 0.5f, 0.9f, 0.95f);   // glowing fins
            }
            box(-1.0f + sway * 0.1f, -0.7f, 0.5f, 1.0f, 0.7f, 2.0f, 0.15f + hurt, 0.34f, 0.42f);                              // head
            box(-0.7f, -0.2f, 1.95f, -0.4f, 0.1f, 2.05f, 0.9f, 1f, 0.6f); box(0.4f, -0.2f, 1.95f, 0.7f, 0.1f, 2.05f, 0.9f, 1f, 0.6f);
        }
    }

    static void box(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
        glColor3f(Math.min(1, r), Math.min(1, g), Math.min(1, b));
        MarshintineMachinesGlue.cubeQuads(x0, y0, z0, x1, y1, z1);
    }
}
