package xyz.etworks.marshintine;

public class MarshintineRailJunctionAndSwitch {

    // Guides a moving cart smoothly along connected rails (including 1-block slope steps up/down and junction turnouts)
    public static void steerCartAlongTrack(MarshintineMinecartEntity.Cart cart, float dt) {
        int bx = (int) Math.floor(cart.x);
        int by = (int) Math.floor(cart.y);
        int bz = (int) Math.floor(cart.z);

        MarshintineRailNetwork.RailNode node = MarshintineRailNetwork.getRail(bx, by, bz);
        if (node == null) node = MarshintineRailNetwork.getRail(bx, by - 1, bz);
        if (node == null) node = MarshintineRailNetwork.getRail(bx, by + 1, bz);

        if (node == null) {
            // Off-rail ground friction
            cart.vx *= 0.85;
            cart.vz *= 0.85;
            cart.x += cart.vx * dt;
            cart.z += cart.vz * dt;
            return;
        }

        // Snap height cleanly onto rail bed
        cart.y = node.y + 0.08;

        double speed = Math.hypot(cart.vx, cart.vz);
        if (speed < 0.05) return;

        // Determine cardinal direction of travel
        int dirX = 0, dirZ = 0;
        if (Math.abs(cart.vx) >= Math.abs(cart.vz)) {
            dirX = cart.vx >= 0 ? 1 : -1;
        } else {
            dirZ = cart.vz >= 0 ? 1 : -1;
        }

        // Apply junction switch routing if configured
        if (node.kind == MarshintineRailNetwork.RailKind.JUNCTION_SWITCH && node.turnDir != 0) {
            int leftX = -dirZ, leftZ = dirX;
            int rightX = dirZ, rightZ = -dirX;
            if (node.turnDir == 1 && hasTrackAtAnySlope(node.x + leftX, node.y, node.z + leftZ)) {
                dirX = leftX; dirZ = leftZ;
            } else if (node.turnDir == 2 && hasTrackAtAnySlope(node.x + rightX, node.y, node.z + rightZ)) {
                dirX = rightX; dirZ = rightZ;
            }
        }

        // Auto-curve at 90-degree corners if straight ahead has no rail
        if (!hasTrackAtAnySlope(node.x + dirX, node.y, node.z + dirZ)) {
            int leftX = -dirZ, leftZ = dirX;
            int rightX = dirZ, rightZ = -dirX;
            if (hasTrackAtAnySlope(node.x + leftX, node.y, node.z + leftZ)) {
                dirX = leftX; dirZ = leftZ;
            } else if (hasTrackAtAnySlope(node.x + rightX, node.y, node.z + rightZ)) {
                dirX = rightX; dirZ = rightZ;
            } else {
                // Bounce off dead-end buffer
                dirX = -dirX; dirZ = -dirZ;
            }
        }

        cart.vx = dirX * speed * 0.985;
        cart.vz = dirZ * speed * 0.985;
        cart.yaw = (float) Math.toDegrees(Math.atan2(-dirX, dirZ));

        // Center cart laterally in the track lane
        if (dirX != 0) cart.z += ((node.z + 0.5) - cart.z) * Math.min(1.0, dt * 10.0);
        if (dirZ != 0) cart.x += ((node.x + 0.5) - cart.x) * Math.min(1.0, dt * 10.0);

        cart.x += cart.vx * dt;
        cart.z += cart.vz * dt;
    }

    private static boolean hasTrackAtAnySlope(int x, int y, int z) {
        return MarshintineRailNetwork.isRailAt(x, y, z)
            || MarshintineRailNetwork.isRailAt(x, y + 1, z)
            || MarshintineRailNetwork.isRailAt(x, y - 1, z);
    }
}