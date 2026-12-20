package xyz.etworks.marshintine;

public class MarshintineBoatBuoyancyPhysics {

    public static void tickBoats(float dt, InfiniteChunkWorld world, boolean fwd, boolean back, boolean left, boolean right) {
        if (world == null || MarshintineBoatEntity.BOATS.isEmpty()) return;

        for (MarshintineBoatEntity.Boat b : MarshintineBoatEntity.BOATS) {
            if (b.moored) {
                b.vx = 0; b.vz = 0;
                continue;
            }

            if (b.playerAboard) {
                if (left) b.yaw -= 82.0f * dt;
                if (right) b.yaw += 82.0f * dt;

                double rad = Math.toRadians(b.yaw);
                double fX = -Math.sin(rad);
                double fZ = Math.cos(rad);

                float sailMult = (b.hull.hasWindSail && b.sailHoisted)
                    ? MarshintineLochWindAndSailing.computeSailEfficiency(b.yaw)
                    : 1.0f;

                if (fwd) {
                    b.vx += fX * 14.0 * sailMult * dt;
                    b.vz += fZ * 14.0 * sailMult * dt;
                    b.oarPhase += dt * 11.0f;
                } else if (back) {
                    b.vx -= fX * 6.5 * dt;
                    b.vz -= fZ * 6.5 * dt;
                    b.oarPhase -= dt * 7.0f;
                }
            }

            int bx = (int) Math.floor(b.x);
            int by = (int) Math.floor(b.y);
            int bz = (int) Math.floor(b.z);

            byte atHull = world.getBlock(bx, by, bz);
            byte belowHull = world.getBlock(bx, by - 1, bz);

            // Cairngorm Cobalt Icebreaker shatters surface Sea Ice (156) into Loch Water (6)
            if (b.hull == MarshintineBoatTypes.HullType.FROST_ICEBREAKER && (atHull & 0xFF) == MarshintineItemRegistry.ICE) {
                world.setBlock(bx, by, bz, (byte) 6);
                atHull = 6;
            }

            boolean inWater = (atHull == 6 || belowHull == 6);
            if (inWater) {
                double waterSurface = (atHull == 6) ? (by + 0.88) : (by - 0.12);
                b.y += (waterSurface - b.y) * Math.min(1.0, dt * 8.0);
                b.vx *= 0.94;
                b.vz *= 0.94;
            } else {
                // Beached drag
                b.vx *= 0.72;
                b.vz *= 0.72;
            }

            double spd = Math.hypot(b.vx, b.vz);
            if (spd > b.hull.maxSpeed) {
                b.vx = (b.vx / spd) * b.hull.maxSpeed;
                b.vz = (b.vz / spd) * b.hull.maxSpeed;
            }

            // Collide safely with solid shoreline walls
            int nbx = (int) Math.floor(b.x + b.vx * dt);
            int nbz = (int) Math.floor(b.z + b.vz * dt);
            byte ahead = world.getBlock(nbx, (int) Math.floor(b.y + 0.3), nbz);
            if (ahead == 0 || ahead == 6 || ahead == 99) {
                b.x += b.vx * dt;
                b.z += b.vz * dt;
            } else {
                b.vx *= -0.25;
                b.vz *= -0.25;
            }
        }
    }
}