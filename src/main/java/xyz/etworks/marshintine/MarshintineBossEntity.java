package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MarshintineBossEntity {

    public static class Boss {
        public final MarshintineUndergroundBossRegistry.BossKind kind;
        public double x, y, z;
        public final double arenaX, arenaY, arenaZ;
        public float hp;
        public final float maxHp;
        public float yaw;
        public float animPhase;
        public float attackCooldown = 2.0f;
        public float hurtTimer = 0f;

        public Boss(MarshintineUndergroundBossRegistry.BossKind kind, double x, double y, double z) {
            this.kind = kind;
            this.x = x; this.y = y; this.z = z;
            this.arenaX = x; this.arenaY = y; this.arenaZ = z;
            this.maxHp = kind.maxHp;
            this.hp = kind.maxHp;
        }

        public boolean isPhaseTwo() {
            return hp <= (maxHp * 0.5f);
        }
    }

    public static final List<Boss> ACTIVE_BOSSES = new CopyOnWriteArrayList<>();

    public static void reset() {
        ACTIVE_BOSSES.clear();
    }

    public static Boss getNearestBoss(double px, double py, double pz, double maxDist) {
        Boss best = null;
        double bestSq = maxDist * maxDist;
        for (Boss b : ACTIVE_BOSSES) {
            double dx = b.x - px, dy = b.y - py, dz = b.z - pz;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestSq) { bestSq = dSq; best = b; }
        }
        return best;
    }
}