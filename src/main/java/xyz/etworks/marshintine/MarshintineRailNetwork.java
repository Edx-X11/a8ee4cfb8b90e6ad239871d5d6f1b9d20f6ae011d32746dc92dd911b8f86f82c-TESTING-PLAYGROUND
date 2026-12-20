package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineRailNetwork {

    public enum RailKind {
        STANDARD,
        POWERED_BOOSTER,
        DETECTOR,
        JUNCTION_SWITCH,
        STATION_STOP
    }

    public static class RailNode {
        public final int x, y, z;
        public RailKind kind;
        public int turnDir = 0; // 0 = straight, 1 = left, 2 = right

        public RailNode(int x, int y, int z, RailKind kind) {
            this.x = x; this.y = y; this.z = z;
            this.kind = kind;
        }
    }

    public static final Map<String, RailNode> RAILS = new ConcurrentHashMap<>();

    public static void reset() {
        RAILS.clear();
    }

    public static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    public static RailNode getRail(int x, int y, int z) {
        return RAILS.get(key(x, y, z));
    }

    // Place or upgrade a rail track on top of any solid block using Sticks (12), Cobalt Ingot (85), Rose Crystal (7), or Slate Wall (66)
    public static String tryPlaceOrUpgradeRail(InfiniteChunkWorld world, int bx, int by, int bz, int heldId) {
        if (world == null) return null;
        int ry = by + 1;
        if (ry >= 125) return null;

        String k = key(bx, ry, bz);
        RailNode existing = RAILS.get(k);

        if (existing != null) {
            if (heldId == 85 && existing.kind != RailKind.POWERED_BOOSTER) {
                existing.kind = RailKind.POWERED_BOOSTER;
                return "[RAILWAY] UPGRADED TO ROSE-COBALT BOOSTER RAIL!";
            }
            if (heldId == 7 && existing.kind != RailKind.DETECTOR) {
                existing.kind = RailKind.DETECTOR;
                return "[RAILWAY] UPGRADED TO CRYSTAL DETECTOR RAIL!";
            }
            if (heldId == 66 && existing.kind != RailKind.STATION_STOP) {
                existing.kind = RailKind.STATION_STOP;
                return "[RAILWAY] UPGRADED TO HIGHLAND STATION STOP RAIL!";
            }
            if (heldId == 12) {
                existing.kind = RailKind.JUNCTION_SWITCH;
                existing.turnDir = (existing.turnDir + 1) % 3;
                String dirName = existing.turnDir == 0 ? "STRAIGHT" : (existing.turnDir == 1 ? "LEFT" : "RIGHT");
                return "[RAILWAY] JUNCTION SWITCH SET TO: " + dirName;
            }
            return null;
        }

        // Lay new standard timber-iron rail when holding Sticks (12) on solid ground
        byte ground = world.getBlock(bx, by, bz);
        if (heldId == 12 && ground != 0 && ground != 6 && world.getBlock(bx, ry, bz) == 0) {
            RAILS.put(k, new RailNode(bx, ry, bz, RailKind.STANDARD));
            return "[RAILWAY] LAID HIGHLAND TIMBER-IRON RAIL AT (" + bx + ", " + ry + ", " + bz + ")";
        }
        return null;
    }

    public static boolean isRailAt(int x, int y, int z) {
        return RAILS.containsKey(key(x, y, z));
    }
}