package xyz.etworks.marshintine;

public class MarshintineBossAiAndCombat {

    public static void tickBosses(float dt, double px, double py, double pz) {
        for (MarshintineBossEntity.Boss b : MarshintineBossEntity.ACTIVE_BOSSES) {
            if (b.hurtTimer > 0f) b.hurtTimer = Math.max(0f, b.hurtTimer - dt);
            if (b.attackCooldown > 0f) b.attackCooldown = Math.max(0f, b.attackCooldown - dt);

            double dx = px - b.x;
            double dy = py - b.y;
            double dz = pz - b.z;
            double dist = Math.hypot(dx, dz);

            // Despawn if player leaves underground cavern completely
            if (py > 52.0 || dist > 48.0) {
                MarshintineBossEntity.ACTIVE_BOSSES.remove(b);
                continue;
            }

            b.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float speed = b.isPhaseTwo() ? 3.4f : 2.3f;
            if (dist > 2.2) {
                double nx = b.x + (dx / dist) * speed * dt;
                double nz = b.z + (dz / dist) * speed * dt;
                // Keep boss tethered inside its underground chamber
                if (Math.hypot(nx - b.arenaX, nz - b.arenaZ) <= 7.5) {
                    b.x = nx;
                    b.z = nz;
                    b.animPhase += dt * 7.5f;
                }
            }
        }
    }

    // Raycast melee hit against active underground Bosses
    public static String tryAttackBoss(double px, double py, double pz, float yawDeg, float pitchDeg, float damage, BetaMenuSystem menu) {
        if (MarshintineBossEntity.ACTIVE_BOSSES.isEmpty()) return null;

        double yawRad = Math.toRadians(yawDeg);
        double pitchRad = Math.toRadians(pitchDeg);
        double dx = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dy = -Math.sin(pitchRad);
        double dz = Math.cos(yawRad) * Math.cos(pitchRad);

        for (MarshintineBossEntity.Boss b : MarshintineBossEntity.ACTIVE_BOSSES) {
            double toX = b.x - px, toY = (b.y + 1.4) - (py + 1.55), toZ = b.z - pz;
            double proj = toX * dx + toY * dy + toZ * dz;
            if (proj < 0.2 || proj > 4.6) continue;

            double perpSq = (toX * toX + toY * toY + toZ * toZ) - proj * proj;
            if (perpSq <= 1.25 * 1.25) {
                b.hp -= damage;
                b.hurtTimer = 0.25f;
                if (b.hp <= 0f) {
                    MarshintineBossEntity.ACTIVE_BOSSES.remove(b);
                    return MarshintineBossLootAndRelics.grantBossVictoryRewards(b, menu);
                }
                return "[BOSS] STRUCK " + b.kind.title.toUpperCase() + " (" + (int) Math.ceil(b.hp) + "/" + (int) b.maxHp + " HP)";
            }
        }
        return null;
    }
}