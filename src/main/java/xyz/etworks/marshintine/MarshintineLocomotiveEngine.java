package xyz.etworks.marshintine;

public class MarshintineLocomotiveEngine {

    public static void tickLocomotiveAndCoupling(MarshintineMinecartEntity.Cart cart, float dt) {
        if (cart == null) return;

        // 1. Furnace Locomotive self-propulsion while fueled
        if (cart.type == MarshintineMinecartEntity.CartType.FURNACE_LOCOMOTIVE && cart.fuelSeconds > 0f) {
            cart.fuelSeconds = Math.max(0f, cart.fuelSeconds - dt);
            double rad = Math.toRadians(cart.yaw);
            double targetSpeed = 7.2;
            cart.vx = -Math.sin(rad) * targetSpeed;
            cart.vz = Math.cos(rad) * targetSpeed;
        }

        // 2. Coupled trailer cart follows its leader at 1.35-block spacing
        if (cart.coupledLeader != null) {
            MarshintineMinecartEntity.Cart lead = cart.coupledLeader;
            if (!MarshintineMinecartEntity.CARTS.contains(lead)) {
                cart.coupledLeader = null;
                return;
            }
            double dx = lead.x - cart.x;
            double dz = lead.z - cart.z;
            double dist = Math.hypot(dx, dz);
            if (dist > 1.35 && dist < 12.0) {
                double pull = (dist - 1.35) * 8.0;
                cart.vx = (dx / dist) * pull;
                cart.vz = (dz / dist) * pull;
            }
        }
    }

    // Link two adjacent carts into a multi-car Highland Train
    public static String coupleNearestCarts(double px, double pz) {
        MarshintineMinecartEntity.Cart a = null, b = null;
        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            if (Math.hypot(c.x - px, c.z - pz) <= 5.0) {
                if (a == null) a = c;
                else if (b == null) { b = c; break; }
            }
        }
        if (a != null && b != null) {
            b.coupledLeader = a;
            return "[RAILWAY] COUPLED CART #" + b.id + " TO LEADER CART #" + a.id + "!";
        }
        return "[RAILWAY] PLACE TWO CARTS WITHIN 5 BLOCKS TO COUPLE A TRAIN.";
    }
}