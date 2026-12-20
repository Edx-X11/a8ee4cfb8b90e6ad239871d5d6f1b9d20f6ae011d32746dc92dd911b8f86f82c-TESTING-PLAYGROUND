package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MarshintineBoatEntity {

    public static class Boat {
        public final int id;
        public final MarshintineBoatTypes.HullType hull;
        public double x, y, z;
        public double vx, vy, vz;
        public float yaw;
        public float oarPhase = 0f;
        public boolean sailHoisted = true;
        public boolean moored = false;
        public boolean playerAboard = false;
        public final int[] holdIds = new int[12];
        public final int[] holdCounts = new int[12];

        public Boat(int id, MarshintineBoatTypes.HullType hull, double x, double y, double z, float yaw) {
            this.id = id;
            this.hull = hull;
            this.x = x; this.y = y; this.z = z;
            this.yaw = yaw;
        }
    }

    public static final List<Boat> BOATS = new CopyOnWriteArrayList<>();
    private static int nextBoatId = 1;

    public static void reset() {
        BOATS.clear();
        nextBoatId = 1;
    }

    public static Boat spawnBoat(MarshintineBoatTypes.HullType hull, double x, double y, double z, float yaw) {
        Boat b = new Boat(nextBoatId++, hull, x, y, z, yaw);
        BOATS.add(b);
        return b;
    }

    public static Boat getAboardBoat() {
        for (Boat b : BOATS) {
            if (b.playerAboard) return b;
        }
        return null;
    }

    public static void disembarkAll() {
        for (Boat b : BOATS) b.playerAboard = false;
    }
}