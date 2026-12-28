package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * v0.1.66: leaves fall when their tree is cut down.
 *
 * <p>Breaking a log marks every leaf within reach of it. Each marked leaf waits a moment (half a second to six
 * seconds, so a canopy thins over a few seconds instead of vanishing at once), then falls, with its usual drop, if no
 * log is within 4 blocks of it any more. Leaves still held by another trunk stay. Before this, leaves only fell from a
 * slow random test around the player that rarely landed on them and only knew one kind of leaf.
 */
public final class MarshintineLeafDecay {
    private MarshintineLeafDecay() {}

    /** Leaves: valley leaves (all its kinds, told apart by meta) and cherry blossom. */
    public static boolean isLeaf(int id) { return id == 5 || id == 97; }
    /** Logs: every timber log (birch, mossy and the rest share id 4) and the Hollow's timber. */
    public static boolean isLog(int id) { return id == 4 || id == 59; }

    static final int REACH = 4, MARK = 6;

    record Pending(int x, int y, int z, double at) {}

    static final List<Pending> PENDING = new ArrayList<>();
    static final java.util.Set<Long> MARKED = new java.util.HashSet<>();   // each leaf once, however many logs are cut
    static long key(int x, int y, int z) { return ((long) x & 0x1FFFFFF) << 39 | ((long) z & 0x1FFFFFF) << 14 | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFF); }   /* v0.1.175: 14 bits of Y */
    static double clock;

    /** Called when a block is broken: a log marks the leaves round it. */
    public static void blockBroken(InfiniteChunkWorld w, int id, int x, int y, int z, Random rng) {
        if (!isLog(id) || w == null) return;
        for (int dx = -MARK; dx <= MARK; dx++) for (int dy = -MARK; dy <= MARK; dy++) for (int dz = -MARK; dz <= MARK; dz++) {
            int ly = y + dy;
            if (ly < InfiniteChunkWorld.MIN_Y || ly >= InfiniteChunkWorld.MAX_Y) continue;
            if (isLeaf(w.getBlockIfLoaded(x + dx, ly, z + dz) & 0xFF) && PENDING.size() < 4000 && MARKED.add(key(x + dx, ly, z + dz)))
                PENDING.add(new Pending(x + dx, ly, z + dz, clock + 0.5 + rng.nextDouble() * 5.5));
        }
    }

    /** True if a log is within REACH of the leaf (only loaded blocks are looked at). */
    static boolean held(InfiniteChunkWorld w, int x, int y, int z) {
        if (!w.isAreaLoaded(x, z, REACH)) return true;   // part of it unloaded: never decay blind
        for (int dx = -REACH; dx <= REACH; dx++) for (int dy = -REACH; dy <= REACH; dy++) for (int dz = -REACH; dz <= REACH; dz++) {
            int ly = y + dy;
            if (ly < InfiniteChunkWorld.MIN_Y || ly >= InfiniteChunkWorld.MAX_Y) continue;
            int b = w.getBlockIfLoaded(x + dx, ly, z + dz);
            if (isLog(b & 0xFF)) return true;
        }
        return false;
    }

    /** Lets due leaves fall; drop(x, y, z) is told of each one. Returns how many fell. */
    public static int tick(InfiniteChunkWorld w, double dt, Drop drop) {
        clock += dt;
        if (PENDING.isEmpty() || w == null) return 0;
        int fell = 0;
        for (int i = PENDING.size() - 1; i >= 0; i--) {
            Pending p = PENDING.get(i);
            if (p.at() > clock) continue;
            PENDING.remove(i); MARKED.remove(key(p.x(), p.y(), p.z()));
            if (!isLeaf(w.getBlockIfLoaded(p.x(), p.y(), p.z()) & 0xFF) || held(w, p.x(), p.y(), p.z())) continue;
            w.setBlock(p.x(), p.y(), p.z(), (byte) 0);
            if (drop != null) drop.at(p.x(), p.y(), p.z());
            fell++;
        }
        return fell;
    }

    public interface Drop { void at(int x, int y, int z); }

    public static int pending() { return PENDING.size(); }
    public static void reset() { PENDING.clear(); MARKED.clear(); clock = 0; }
}
