package xyz.etworks.marshintine;

import java.util.List;

public class MarshintineMinecartPhysicsLoop {

    public static void resetAll() {
        MarshintineRailNetwork.reset();
        MarshintineMinecartEntity.reset();
        MarshintineRailSignalBridge.reset();
    }

    public static void tickAll(float dt, InfiniteChunkWorld world, boolean forwardPressed, boolean backPressed, float playerYaw) {
        if (MarshintineMinecartEntity.CARTS.isEmpty()) return;

        MarshintineRailSignalBridge.tickRailSignals(world);

        List<MarshintineMinecartEntity.Cart> list = MarshintineMinecartEntity.CARTS;
        for (int i = 0; i < list.size(); i++) {
            MarshintineMinecartEntity.Cart c = list.get(i);

            if (c.playerRiding) {
                double rad = Math.toRadians(playerYaw);
                if (forwardPressed) {
                    c.vx += -Math.sin(rad) * 14.0 * dt;
                    c.vz += Math.cos(rad) * 14.0 * dt;
                } else if (backPressed) {
                    c.vx *= 0.85;
                    c.vz *= 0.85;
                }
            }

            MarshintineLocomotiveEngine.tickLocomotiveAndCoupling(c, dt);
            MarshintineRailJunctionAndSwitch.steerCartAlongTrack(c, dt);
            MarshintineStationAndLoaderEngine.processStationInteractions(world, c, dt);

            // Cart-to-cart elastic collision bump (for uncoupled carts)
            for (int j = i + 1; j < list.size(); j++) {
                MarshintineMinecartEntity.Cart other = list.get(j);
                if (c.coupledLeader == other || other.coupledLeader == c) continue;
                double dx = other.x - c.x, dz = other.z - c.z;
                double dist = Math.hypot(dx, dz);
                if (dist > 0.01 && dist < 0.95) {
                    double tvx = c.vx, tvz = c.vz;
                    c.vx = other.vx * 0.9; c.vz = other.vz * 0.9;
                    other.vx = tvx * 0.9; other.vz = tvz * 0.9;
                }
            }
        }
    }
}