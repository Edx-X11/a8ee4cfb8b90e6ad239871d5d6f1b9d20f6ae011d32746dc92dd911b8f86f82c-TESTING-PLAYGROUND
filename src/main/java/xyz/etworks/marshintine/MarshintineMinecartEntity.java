package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MarshintineMinecartEntity {

    public enum CartType {
        PASSENGER,
        CHEST_CARGO,
        FURNACE_LOCOMOTIVE,
        APIARY_CART
    }

    public static class Cart {
        public final int id;
        public CartType type;
        public double x, y, z;
        public double vx, vy, vz;
        public float yaw;
        public boolean playerRiding = false;
        public float fuelSeconds = 0f;
        public final int[] cargoIds = new int[9];
        public final int[] cargoCounts = new int[9];
        public Cart coupledLeader = null;

        public Cart(int id, CartType type, double x, double y, double z, float yaw) {
            this.id = id;
            this.type = type;
            this.x = x; this.y = y; this.z = z;
            this.yaw = yaw;
        }
    }

    public static final List<Cart> CARTS = new CopyOnWriteArrayList<>();
    private static int nextCartId = 1;

    public static void reset() {
        CARTS.clear();
        nextCartId = 1;
    }

    public static Cart spawnCart(CartType type, double x, double y, double z, float yaw) {
        Cart c = new Cart(nextCartId++, type, x, y, z, yaw);
        CARTS.add(c);
        return c;
    }

    public static Cart getMountedCart() {
        for (Cart c : CARTS) {
            if (c.playerRiding) return c;
        }
        return null;
    }

    public static void dismountAll() {
        for (Cart c : CARTS) c.playerRiding = false;
    }
}