package xyz.etworks.marshintine;

import java.util.*;

public final class BlockLightEngine {
    // Computes smooth 0.0..1.0 block light intensity at a face center from nearby Rose Torches (13), Rose Crystals (7), Rose Kilns (8) & held light
    public static float sampleLight(InfiniteChunkWorld world, double fx, double fy, double fz, double px, double py, double pz, int heldItem, float time) {
        float flicker = 0.94f + (float) Math.sin(time * 11.0 + fx * 1.7 + fz * 2.3) * 0.06f;
        float maxLight = 0f;

        // 1. Handheld dynamic torch / crystal light around player
        if (heldItem == 13 || heldItem == 7 || heldItem == 8) {
            double d = Math.hypot(Math.hypot(fx - px, fy - (py + 1.3)), fz - pz);
            float radius = (heldItem == 13) ? 11.0f : 9.0f;
            if (d < radius) maxLight = Math.max(maxLight, (float) (1.0 - d / radius) * flicker);
        }

        // 2. Scan nearby 7x7x7 block neighborhood for placed light emitters
        if (world != null) {
            int bx = (int) Math.floor(fx), by = (int) Math.floor(fy), bz = (int) Math.floor(fz);
            for (int dx = -6; dx <= 6; dx++) {
                for (int dy = -5; dy <= 5; dy++) {
                    int wy = by + dy;
                    if (wy <= InfiniteChunkWorld.MIN_Y || wy >= InfiniteChunkWorld.MAX_Y) continue;
                    for (int dz = -6; dz <= 6; dz++) {
                        byte b = world.getBlockIfLoaded(bx + dx, wy, bz + dz);
                        int lvl = MarshintineBlockData.lightLevel(b);   // data-driven emitters (v0.1.4)
                        if (lvl > 0 && !MarshintineBlockStates.emitsLight(b & 0xFF, world.getMeta(bx + dx, wy, bz + dz))) lvl = 0;   /* v0.1.151 burnt-out torches, unlit candles */
                        if ((b & 0xFF) == MarshintineStates114.STONE_HOST || (b & 0xFF) == MarshintineStates114.CLUSTER_HOST) { int sl = MarshintineLamps.spawnLight(b & 0xFF, world.getMeta(bx + dx, wy, bz + dz)); if (sl > 0) lvl = sl; }
                        if (lvl > 0) {
                            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                            float rad = lvl >= 14 ? 8.5f : lvl * 0.54f;
                            if (dist < rad) maxLight = Math.max(maxLight, (float) (1.0 - dist / rad) * flicker);
                        }
                    }
                }
            }
        }
        return Math.min(1.0f, maxLight);
    }
}