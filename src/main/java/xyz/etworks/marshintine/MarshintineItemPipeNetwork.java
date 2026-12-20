package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineItemPipeNetwork {

    public enum NodeKind {
        HOPPER_INTAKE,
        CONDUIT_PIPE,
        FILTER_SORTER,
        SPEED_EXTRACTOR
    }

    public static class PipeNode {
        public final int x, y, z;
        public NodeKind kind;
        public int filterItemId = 0; // 0 = accept all items
        public float cooldown = 0f;

        public PipeNode(int x, int y, int z, NodeKind kind) {
            this.x = x; this.y = y; this.z = z;
            this.kind = kind;
        }
    }

    public static final Map<String, PipeNode> NODES = new ConcurrentHashMap<>();

    public static void reset() {
        NODES.clear();
    }

    public static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    public static PipeNode getNode(int x, int y, int z) {
        return NODES.get(key(x, y, z));
    }

    public static void putNode(int x, int y, int z, NodeKind kind) {
        NODES.put(key(x, y, z), new PipeNode(x, y, z, kind));
    }
}