package xyz.etworks.marshintine;

import java.util.List;
import java.util.Random;

/**
 * Wildlife behaviour (v0.1.5): wolves, red deer, puffins, seals and jellyfish. Each tick decides where the animal
 * wants to go (state, target) and leaves walking, swimming and collision to {@link MarshintinePassiveMobs}.
 *
 * <p>Wolves (classic rules, original code): packs in Old Growth and Snowy Woodland, neutral until one is struck, then
 * the whole pack nearby turns on the player with red eyes. A wild wolf offered a bone is tamed one time in three
 * (hearts and a red collar). Tamed wolves follow, sit on a right click, teleport to the player when more than 12
 * blocks behind, attack what the player hits or what hurts the player, wag a tail whose angle shows their health
 * and are healed by meat. Dyes recolour the collar.</p>
 */
public final class MarshintineWildlife {
    private MarshintineWildlife() {}

    public static final int WOLF = 6, DEER = 7, PUFFIN = 8, SEAL = 9, JELLYFISH = 10;
    public static final double WOLF_WILD_HP = 8, WOLF_TAME_HP = 20;
    public static final double TELEPORT_DIST = 12, FOLLOW_DIST = 3, ANGER_RADIUS = 16;
    public static final float ANGER_TIME = 30f, BITE_COOLDOWN = 1.0f, TAME_CHANCE = 1f / 3f;
    public static final int WOLF_BITE_PLAYER = 2, WOLF_BITE_MOB = 3;
    /** Collar colours: 0 red (berry dye, the default), 1 purple (heather), 2 yellow (sulfur). */
    public static final int COLLAR_RED = 0, COLLAR_PURPLE = 1, COLLAR_YELLOW = 2;

    /** Wolf bites on other mobs this frame: the game applies them (attacker, victim). */
    public static final java.util.List<MarshintineGameApp.MobEntity[]> pendingBites = new java.util.ArrayList<>();

    public static boolean isWild(int kind) { return kind >= WOLF && kind <= JELLYFISH; }
    /** Animals that float on the water surface. */
    public static boolean surfaceSwimmer(int kind) { return kind == MarshintinePassiveMobs.DUCK || kind == PUFFIN || kind == SEAL; }

    public static int collarFor(int dye) { return dye == 216 ? COLLAR_PURPLE : dye == 218 ? COLLAR_YELLOW : dye == 217 ? COLLAR_RED : -1; }
    public static boolean isMeat(int id) { return id == 182 || id == 183 || id == 188 || id == 189 || id == 190 || id == 191 || id == 219 || id == 220 || id == 47; }
    public static double maxHp(MarshintineGameApp.MobEntity m) { if (m.kind == MarshintineHostiles.BOG_SLIME) return MarshintineHostiles.slimeHp(m.collar); return m.kind == WOLF ? (m.tamed ? WOLF_TAME_HP : WOLF_WILD_HP) : MarshintineMobTuning.maxHp(m.kind); }

    /** Angers a struck wild wolf and every wild wolf within 16 blocks of it. */
    public static void angerPack(MarshintineGameApp.MobEntity struck, List<MarshintineGameApp.MobEntity> mobs) {
        for (MarshintineGameApp.MobEntity w : mobs)
            if (w.kind == WOLF && !w.tamed && Math.hypot(w.x - struck.x, w.z - struck.z) <= ANGER_RADIUS) w.anger = ANGER_TIME;
    }

    /** Points every tamed, standing wolf at a mob (what the player hit, or what hurt the player). */
    public static void setPackTarget(MarshintineGameApp.MobEntity target, List<MarshintineGameApp.MobEntity> mobs) {
        if (target == null || (target.kind == WOLF && target.tamed)) return;
        for (MarshintineGameApp.MobEntity w : mobs) if (w.kind == WOLF && w.tamed && !w.sitting) w.target = target;
    }

    /** Tries to tame with a bone; true when it took. */
    public static boolean tryTame(MarshintineGameApp.MobEntity w, Random rng) {
        if (w.kind != WOLF || w.tamed || w.anger > 0) return false;
        if (rng.nextFloat() >= TAME_CHANCE) return false;
        w.tamed = true; w.sitting = true; w.collar = COLLAR_RED; w.hp = (float) WOLF_TAME_HP; w.target = null;
        return true;
    }

    /** Tail angle in degrees from horizontal: 70 at full health down to 0 near death. */
    public static float tailAngle(MarshintineGameApp.MobEntity m) {
        double hp = m.hp < 0 ? maxHp(m) : m.hp;
        return (float) (70.0 * Math.max(0, Math.min(1, hp / maxHp(m))));
    }

    /**
     * Steering for wildlife. Returns the speed factor to use (0 = stand still), sets m.driven so the generic idle /
     * wander logic leaves the animal alone, and returns {@code -1} when the animal moved itself (jellyfish).
     */
    public static double steer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, List<MarshintineGameApp.MobEntity> mobs,
                               double px, double py, double pz, float dt) {
        m.driven = false;
        double dpx = px - m.x, dpz = pz - m.z, dist = Math.hypot(dpx, dpz);
        switch (m.kind) {
            case WOLF -> {
                m.attackCooldown = Math.max(0f, m.attackCooldown - dt);
                if (m.anger > 0) m.anger = Math.max(0f, m.anger - dt);
                if (!m.tamed) {
                    if (m.anger > 0 && dist < 32) {
                        m.driven = true; m.state = 3; m.targetX = px; m.targetZ = pz;
                        if (dist < 1.6 && Math.abs(py - m.y) < 1.6 && m.attackCooldown <= 0f) {
                            m.attackCooldown = BITE_COOLDOWN; MarshintinePassiveMobs.pendingPlayerDamage += WOLF_BITE_PLAYER; MarshintinePassiveMobs.lastAttacker = m;
                        }
                        return 1.7;
                    }
                    return 1.0;
                }
                // tamed
                if (m.target != null && (!mobs.contains(m.target) || Math.hypot(m.target.x - m.x, m.target.z - m.z) > 24)) m.target = null;
                if (m.sitting) { m.driven = true; m.state = 0; m.stateTimer = 5f; return 0; }
                if (m.target != null) {
                    m.driven = true; m.state = 3; m.targetX = m.target.x; m.targetZ = m.target.z;
                    if (Math.hypot(m.target.x - m.x, m.target.z - m.z) < 1.5 && Math.abs(m.target.y - m.y) < 1.6 && m.attackCooldown <= 0f) {
                        m.attackCooldown = BITE_COOLDOWN; pendingBites.add(new MarshintineGameApp.MobEntity[]{m, m.target});
                    }
                    return 1.8;
                }
                if (dist > TELEPORT_DIST) {   // catch up: appear next to the player on free ground
                    for (int k = 0; k < 8; k++) {
                        double tx = px + rng.nextInt(5) - 2 + 0.5, tz = pz + rng.nextInt(5) - 2 + 0.5;
                        if (Math.hypot(tx - px, tz - pz) < 1.2) continue;
                        if (!MarshintinePassiveMobs.collides(w, tx, py, tz) && MarshintinePassiveMobs.collides(w, tx, py - 0.6, tz)) { m.x = tx; m.y = py; m.z = tz; m.vy = 0; break; }
                    }
                    return 0;
                }
                m.driven = true;
                if (dist > FOLLOW_DIST) { m.state = 3; m.targetX = px; m.targetZ = pz; return dist > 6 ? 1.8 : 1.3; }
                m.state = 0; m.stateTimer = 1f;
                return 0;
            }
            case DEER -> {
                if (!MarshintineMinds.applies(m) && dist < 10 && Math.abs(py - m.y) < 6 && !MarshintineBreeding.likes(DEER, MarshintineBreeding.held)) {   /* v0.1.220: a deer with a mind notices, stares, then bolts (MarshintineMinds) */   // flee: run directly away (v0.1.203: not from its food)
                    m.driven = true; m.state = 3;
                    double l = Math.max(0.01, dist), ax = -dpx / l, az = -dpz / l;
                    if (m.timer > 0) {   // swerve while something blocks the way
                        m.timer = Math.max(0f, m.timer - dt);
                        double s = m.flap < 0 ? -1 : 1, c = Math.cos(1.3), sn = Math.sin(1.3) * s;
                        double rx = ax * c - az * sn, rz = ax * sn + az * c; ax = rx; az = rz;
                    }
                    m.targetX = m.x + ax * 8; m.targetZ = m.z + az * 8;
                    return 2.2;
                }
                return 1.0;
            }
            case SEAL -> { return 0.55; }
            case PUFFIN -> { return 0.9; }
            case JELLYFISH -> { driftJelly(m, w, rng, dt); return -1; }
            default -> { return 1.0; }
        }
    }

    /** Jellyfish: pulse upward now and then and sink slowly, drifting, always staying in water. */
    static void driftJelly(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, float dt) {
        m.flap += dt;
        if (m.flap > 2.4f + (m.x * 13 % 1)) { m.flap = 0; m.vy = 1.1; m.yaw += rng.nextFloat() * 60 - 30; }
        m.vy = Math.max(-0.35, m.vy - 1.2 * dt);
        double r = Math.toRadians(m.yaw), sp = 0.25 + Math.max(0, m.vy) * 0.3;
        double nx = m.x + Math.sin(r) * sp * dt, ny = m.y + m.vy * dt, nz = m.z - Math.cos(r) * sp * dt;
        if (MarshintinePassiveMobs.wetAt(w, nx, ny + 0.3, nz) && MarshintinePassiveMobs.wetAt(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else { m.yaw += 150; m.vy = -0.2; }
        m.walkPhase += dt * 3f;
    }
}
