package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class MarshintineItemPacketEntity {

    public static class ItemPacket {
        public final int itemId;
        public final int count;
        public double x, y, z;
        public int targetX, targetY, targetZ;
        public float speed;

        public ItemPacket(int itemId, int count, double x, double y, double z, int tx, int ty, int tz, float speed) {
            this.itemId = itemId;
            this.count = count;
            this.x = x; this.y = y; this.z = z;
            this.targetX = tx; this.targetY = ty; this.targetZ = tz;
            this.speed = speed;
        }
    }

    public static final List<ItemPacket> PACKETS = new CopyOnWriteArrayList<>();
    // Stores items delivered into world Storage Chests (14) by pipes ("x,y,z" -> list of int[]{itemId, count})
    public static final Map<String, List<int[]>> PIPED_CHEST_STORAGE = new ConcurrentHashMap<>();

    public static void reset() {
        PACKETS.clear();
        PIPED_CHEST_STORAGE.clear();
    }

    public static void depositIntoChest(int cx, int cy, int cz, int itemId, int count) {
        String k = MarshintineItemPipeNetwork.key(cx, cy, cz);
        List<int[]> list = PIPED_CHEST_STORAGE.computeIfAbsent(k, key -> new ArrayList<>());
        for (int[] stack : list) {
            if (stack[0] == itemId && stack[1] < 64) {
                int add = Math.min(count, 64 - stack[1]);
                stack[1] += add;
                count -= add;
                if (count <= 0) return;
            }
        }
        if (count > 0 && list.size() < 27) {
            list.add(new int[]{itemId, count});
        }
    }

    public static int collectFromChest(int cx, int cy, int cz, BetaMenuSystem menu) {
        String k = MarshintineItemPipeNetwork.key(cx, cy, cz);
        List<int[]> list = PIPED_CHEST_STORAGE.remove(k);
        if (list == null || list.isEmpty() || menu == null) return 0;
        int total = 0;
        for (int[] st : list) {
            menu.giveOrDrop(st[0], st[1]);
            total += st[1];
        }
        return total;
    }
}