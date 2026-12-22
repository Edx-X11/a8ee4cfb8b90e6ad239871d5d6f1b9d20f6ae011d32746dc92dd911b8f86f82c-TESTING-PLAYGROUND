package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.PriorityQueue;

/**
 * v0.1.67: route finding for hunting creatures.
 *
 * <p>Before this a hunting creature walked straight at the player: it pressed into walls, turned a random way at every
 * ledge and gave up behind a single tree. Now it plans a route over the blocks with A*: walking on any solid floor with
 * two blocks of room (one for small creatures), stepping up one block, dropping up to three, going diagonally only
 * round clear corners, wading through water at a cost, never into lava, magma or quicksand. Crag Spiders may also
 * climb straight up a wall. The search is bounded (a few hundred cells, 24 blocks out), so a creature that cannot reach
 * the player still walks to the closest spot it found.
 */
public final class MarshintineMobPath {
    private MarshintineMobPath() {}

    public static final int RANGE = 24, BUDGET = 900;

    /** A route: cell centres to walk through, in order (feet positions). */
    public record Path(int[][] steps, boolean complete) {
        public int size() { return steps.length; }
    }

    static boolean solidAt(InfiniteChunkWorld w, int x, int y, int z) {
        if (y < InfiniteChunkWorld.MIN_Y) return true;
        if (y >= InfiniteChunkWorld.MAX_Y) return false;
        return MarshintinePassiveMobs.solid(w.getBlockIfLoaded(x, y, z));
    }

    static boolean dangerAt(InfiniteChunkWorld w, int x, int y, int z) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return false;
        int b = w.getBlockIfLoaded(x, y, z) & 0xFF;
        if (b == 39 || b == 42) return true;   // magma, bog quicksand
        return b == 6 && MarshintineLava.isLava(w, x, y, z);
    }

    static boolean wetAt(InfiniteChunkWorld w, int x, int y, int z) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return false;
        return (w.getBlockIfLoaded(x, y, z) & 0xFF) == 6;
    }

    /** Can a creature of this height stand with its feet in cell (x, y, z)? */
    public static boolean standable(InfiniteChunkWorld w, int x, int y, int z, int height) {
        if (!w.isAreaLoaded(x, z, 0)) return false;
        for (int k = 0; k < height; k++) if (solidAt(w, x, y + k, z) || dangerAt(w, x, y + k, z)) return false;
        if (dangerAt(w, x, y - 1, z)) return false;
        return solidAt(w, x, y - 1, z) || wetAt(w, x, y, z);   // floor, or swimming
    }

    static long key(int x, int y, int z) { return ((long) (x & 0x1FFFFF) << 42) | ((long) (z & 0x1FFFFF) << 21) | (y & 0x1FFFFF); }

    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    /**
     * Plans a route from feet cell s to the cell nearest t. height is the room the creature needs (1 or 2), climber lets
     * it go up walls. Returns null when the start is not standable (it is falling or wedged).
     */
    public static Path find(InfiniteChunkWorld w, int sx, int sy, int sz, int tx, int ty, int tz, int height, boolean climber) {
        if (!standable(w, sx, sy, sz, height)) {
            if (standable(w, sx, sy + 1, sz, height)) sy++;
            else return null;
        }
        // a target in the air (the player jumping, flying) is aimed at the ground under it
        for (int k = 0; k < 4 && ty > InfiniteChunkWorld.MIN_Y && !solidAt(w, tx, ty - 1, tz) && !wetAt(w, tx, ty, tz); k++) ty--;
        record Node(int x, int y, int z, double g, double f, Node parent) {}
        PriorityQueue<Node> open = new PriorityQueue<>((p, q) -> Double.compare(p.f(), q.f()));
        HashMap<Long, Double> best = new HashMap<>();
        Node start = new Node(sx, sy, sz, 0, h(sx, sy, sz, tx, ty, tz), null);
        open.add(start); best.put(key(sx, sy, sz), 0.0);
        Node closest = start; double closestH = start.f();
        int expanded = 0;
        while (!open.isEmpty() && expanded < BUDGET) {
            Node n = open.poll();
            if (n.g() > best.getOrDefault(key(n.x(), n.y(), n.z()), Double.MAX_VALUE) + 1e-9) continue;
            expanded++;
            double hn = h(n.x(), n.y(), n.z(), tx, ty, tz);
            if (hn < closestH) { closestH = hn; closest = n; }
            if (n.x() == tx && n.z() == tz && Math.abs(n.y() - ty) <= 1) { closest = n; closestH = 0; break; }
            for (int[] d : DIRS) {
                int nx = n.x() + d[0], nz = n.z() + d[1];
                if (Math.abs(nx - sx) > RANGE || Math.abs(nz - sz) > RANGE) continue;
                boolean diag = d[0] != 0 && d[1] != 0;
                if (diag && (!clearColumn(w, n.x() + d[0], n.y(), n.z(), height) || !clearColumn(w, n.x(), n.y(), n.z() + d[1], height))) continue;
                int ny = Integer.MIN_VALUE; double cost = diag ? 1.414 : 1.0;
                if (standable(w, nx, n.y(), nz, height)) ny = n.y();
                else if (!diag && standable(w, nx, n.y() + 1, nz, height) && !solidAt(w, n.x(), n.y() + height, n.z())) { ny = n.y() + 1; cost += 0.6; }
                else if (!diag && clearColumn(w, nx, n.y(), nz, height)) {
                    for (int drop = 1; drop <= (climber ? 6 : 3); drop++) if (standable(w, nx, n.y() - drop, nz, height)) { ny = n.y() - drop; cost += 0.3 * drop; break; }   // climbers go down walls too
                } else if (climber && !diag) {   // a wall: climb it, up to 6 blocks
                    for (int up = 2; up <= 6; up++) {
                        if (solidAt(w, n.x(), n.y() + up + height - 2, n.z())) break;
                        if (standable(w, nx, n.y() + up, nz, height)) { ny = n.y() + up; cost += 0.5 * up; break; }
                    }
                }
                if (ny == Integer.MIN_VALUE) continue;
                if (wetAt(w, nx, ny, nz)) cost += 2.5;   // wading is slow; go round if there is a way
                double g = n.g() + cost;
                long k = key(nx, ny, nz);
                if (g >= best.getOrDefault(k, Double.MAX_VALUE)) continue;
                best.put(k, g);
                open.add(new Node(nx, ny, nz, g, g + h(nx, ny, nz, tx, ty, tz), n));
            }
        }
        List<int[]> steps = new ArrayList<>();
        for (Node n = closest; n != null && n != start; n = n.parent()) steps.add(0, new int[]{n.x(), n.y(), n.z()});
        return new Path(steps.toArray(new int[0][]), closestH == 0);
    }

    static boolean clearColumn(InfiniteChunkWorld w, int x, int y, int z, int height) {
        for (int k = 0; k < height; k++) if (solidAt(w, x, y + k, z) || dangerAt(w, x, y + k, z)) return false;
        return true;
    }

    static double h(int x, int y, int z, int tx, int ty, int tz) {
        int dx = Math.abs(x - tx), dz = Math.abs(z - tz);
        return Math.max(dx, dz) + 0.414 * Math.min(dx, dz) + Math.abs(y - ty) * 0.5;
    }

    /**
     * True when a creature can simply walk straight to the target: the line is open at its body height and every cell on
     * it has floor within one block (no route needed).
     */
    public static boolean straightLine(InfiniteChunkWorld w, double x0, double y0, double z0, double x1, double z1, int height) {
        double dx = x1 - x0, dz = z1 - z0, len = Math.hypot(dx, dz);
        int steps = (int) Math.ceil(len / 0.5);
        int y = (int) Math.floor(y0 + 0.01);
        for (int i = 1; i <= steps; i++) {
            int cx = (int) Math.floor(x0 + dx * i / steps), cz = (int) Math.floor(z0 + dz * i / steps);
            if (standable(w, cx, y, cz, height)) continue;
            if (standable(w, cx, y + 1, cz, height)) { y++; continue; }
            if (standable(w, cx, y - 1, cz, height)) { y--; continue; }
            return false;
        }
        return true;
    }
}
