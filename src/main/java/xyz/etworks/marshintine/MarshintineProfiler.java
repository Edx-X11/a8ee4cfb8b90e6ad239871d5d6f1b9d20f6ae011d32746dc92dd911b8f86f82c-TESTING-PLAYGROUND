package xyz.etworks.marshintine;

import java.util.*;

/**
 * v0.1.197 the frame profiler behind the Field Notes frame wheel. Code wraps the work it does in {@link #start()} and
 * {@link #end(String, long)} with a path such as {@code "tick/creatures/hostiles"}; each frame the times add up in a tree
 * under "frame". The wheel shows the children of one node at a time (F3+1..9 opens a slice, F3+0 goes back up), each with
 * its share of its parent and of the whole frame, the way a profiler pie should. Times are smoothed so the wheel reads
 * steadily; anything a node spent that its children don't account for is shown as "unspecified".
 */
public final class MarshintineProfiler {
    public static final class Node {
        public final String name; public final Node parent;
        public final Map<String, Node> kids = new LinkedHashMap<>();
        long frameNs; public double avgMs; public int calls, avgCalls;
        Node(String name, Node parent) { this.name = name; this.parent = parent; }
        public String path() { return parent == null ? name : parent.path() + "/" + name; }
    }
    public static final Node ROOT = new Node("frame", null);
    public static Node current = ROOT;
    static long lastFrame;
    public static final int MAX_KIDS = 64, MAX_DEPTH = 6;

    public static long start() { return System.nanoTime(); }
    public static void end(String path, long t0) { add(path, System.nanoTime() - t0); }

    /** Adds time to a node (made on first use). Paths are relative to "frame". */
    public static void add(String path, long ns) {
        Node n = ROOT; int depth = 0;
        for (String seg : path.split("/")) {
            if (seg.isEmpty()) continue;
            if (++depth > MAX_DEPTH) break;
            Node k = n.kids.get(seg);
            if (k == null) { if (n.kids.size() >= MAX_KIDS) return; k = new Node(seg, n); n.kids.put(seg, k); }
            n = k;
        }
        n.frameNs += Math.max(0, ns); n.calls++;
    }

    /** Ends a frame: the whole frame's time goes on the root, and every node's average moves towards this frame. */
    public static void endFrame() {
        long now = System.nanoTime();
        if (lastFrame != 0) ROOT.frameNs = now - lastFrame;
        lastFrame = now;
        settle(ROOT);
    }
    static void settle(Node n) {
        double ms = n.frameNs / 1e6;
        n.avgMs = n.avgMs == 0 ? ms : n.avgMs * 0.92 + ms * 0.08;
        n.avgCalls = n.calls; n.frameNs = 0; n.calls = 0;
        for (Node k : n.kids.values()) settle(k);
    }

    /** One slice of the wheel: name, milliseconds, share of the parent, share of the frame, and its node (null for "unspecified"). */
    public record Slice(String name, double ms, double ofParent, double ofFrame, Node node) { }

    /** The slices of a node, biggest first, with "unspecified" for time its children don't cover. */
    public static List<Slice> slices(Node n) {
        List<Slice> out = new ArrayList<>();
        double total = Math.max(1e-6, n.avgMs), frame = Math.max(1e-6, ROOT.avgMs), sum = 0;
        for (Node k : n.kids.values()) { sum += k.avgMs; out.add(new Slice(k.name, k.avgMs, k.avgMs / total, k.avgMs / frame, k)); }
        out.sort((a, b) -> Double.compare(b.ms, a.ms));
        double rest = n.avgMs - sum;
        if (!n.kids.isEmpty() && rest > total * 0.005) out.add(new Slice("unspecified", rest, rest / total, rest / frame, null));
        if (n.kids.isEmpty()) out.add(new Slice(n.name, n.avgMs, 1, n.avgMs / frame, null));
        double cover = 0; for (Slice s : out) cover += s.ofParent;
        if (cover > 1.0001) { List<Slice> f = new ArrayList<>(); for (Slice s : out) f.add(new Slice(s.name, s.ms, s.ofParent / cover, s.ofFrame, s.node)); out = f; }   /* children can overlap a little */
        return out;
    }

    /** F3+1..9 opens that slice; F3+0 goes back up a level. */
    public static void select(int digit) {
        if (digit == 0) { if (current.parent != null) current = current.parent; return; }
        List<Slice> s = slices(current);
        if (digit - 1 < s.size() && s.get(digit - 1).node() != null && !s.get(digit - 1).node().kids.isEmpty()) current = s.get(digit - 1).node();
    }

    /** The breadcrumb of the node open on the wheel ("frame > tick > creatures"). */
    public static String crumb() { return current.path().replace("/", " > ").toUpperCase(Locale.ROOT); }

    public static void reset() { ROOT.kids.clear(); ROOT.avgMs = 0; current = ROOT; lastFrame = 0; }
}
