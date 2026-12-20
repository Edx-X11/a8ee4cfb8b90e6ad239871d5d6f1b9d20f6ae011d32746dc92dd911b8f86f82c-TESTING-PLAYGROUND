package xyz.etworks.marshintine;

public class MarshintinePipeSignalValve {

    // Just like vanilla Minecraft Hoppers, powering a Hopper/Pipe node with a Rose-Crystal signal locks it!
    public static boolean isValveLockedBySignal(int x, int y, int z) {
        return MarshintineSignalGraph.isPowered(x, y, z)
            || MarshintineSignalGraph.isPowered(x, y - 1, z);
    }
}