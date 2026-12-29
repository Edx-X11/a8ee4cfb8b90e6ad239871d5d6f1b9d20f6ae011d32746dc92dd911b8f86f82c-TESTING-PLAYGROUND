package xyz.etworks.marshintine;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class MarshintineFrameSteady {
    // ModernFix texture & resource deduplication cache
    private static final Map<String, Integer> TEXTURE_CACHE = new ConcurrentHashMap<>();
    public static int preventedHiccups = 0;

    public static int getOrLoadTexture(Path path, Function<Path, Integer> loader) {
        if (path == null) return 0;
        String key = path.toAbsolutePath().normalize().toString();
        return TEXTURE_CACHE.computeIfAbsent(key, k -> loader.apply(path));
    }

    // ModernFix IntegratedWatchdog frame-delta guard: prevents physics tunneling when dragging window or during GC pauses
    public static float clampDeltaTime(float rawDt) {
        if (rawDt > 0.05f) {
            preventedHiccups++;
            return 0.05f;
        }
        return Math.max(0.0001f, rawDt);
    }

    public static String runCompactAndReport(InfiniteChunkWorld world) {
        long beforeMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
        if (world != null) {
            for (InfiniteChunkWorld.Chunk c : world.chunks.values()) {
                if (!c.modified) MarshintineLightWeave.invalidateChunk(c.cx, c.cz);
            }
        }
        System.gc();
        long afterMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
        return "RBIFIX GC: " + beforeMb + "MB -> " + afterMb + "MB (TEX CACHE: " + TEXTURE_CACHE.size() + ")";
    }
}