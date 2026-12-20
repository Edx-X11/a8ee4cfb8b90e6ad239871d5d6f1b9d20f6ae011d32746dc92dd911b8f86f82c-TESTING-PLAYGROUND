package xyz.etworks.marshintine;

/**
 * Light for things drawn outside the terrain mesh (v0.1.4): dropped items, falling blocks. Matches the terrain
 * shader: {@code max(sky * daylight, block, ambient)} with the same brightness curve, so a dropped log in a dark
 * cave is dark and one beside a torch is lit. Samples at {@code (floor(x), floor(y + 0.25), floor(z))}.
 */
public final class MarshintineEntityLight {
    private MarshintineEntityLight() {}

    /** Face shades used for entity cubes: top, bottom, north/south, east/west. */
    public static final float SHADE_TOP = 1.0f, SHADE_BOTTOM = 0.5f, SHADE_Z = 0.8f, SHADE_X = 0.62f;

    public static float sample(InfiniteChunkWorld w, double x, double y, double z, double px, double py, double pz, int held, float time) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y + 0.25), bz = (int) Math.floor(z);
        float sky = skyAt(w, bx, by, bz);
        float blk = w == null ? 0f : BlockLightEngine.sampleLight(w, bx + 0.5, by + 0.5, bz + 0.5, px, py, pz, held, time);
        float l = Math.max(Math.max(sky * MarshintineTerrainRenderer.daylight, blk), MarshintineTerrainRenderer.minAmbient);
        return curve(l);
    }

    /** The terrain shader's brightness curve: mix(l, sqrt(l), brightness * 0.55). */
    public static float curve(float l) {
        l = Math.max(0f, Math.min(1f, l));
        float t = MarshintineTerrainRenderer.brightness * 0.55f;
        return l + ((float) Math.sqrt(l) - l) * t;
    }

    /**
     * Sky light 0..1: full under open sky, fading with sideways distance to the nearest open column (light spilling
     * under an overhang), and 0 deep under cover. Unloaded columns count as open.
     */
    public static float skyAt(InfiniteChunkWorld w, int x, int y, int z) {
        if (w == null) return 1f;
        float best = 0f;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int d = Math.abs(dx) + Math.abs(dz);
            if (d > 4) continue;
            float v = 1f - d * 0.2f;
            if (v <= best) continue;
            int top = w.highestBlockIfLoaded(x + dx, z + dz);
            if (top == Integer.MIN_VALUE || y > top) best = v;
        }
        return best;
    }

    /** True for items that glow on their own (torches, lanterns, crystals, glow dust): always drawn full bright. */
    public static boolean emissive(int itemId) {
        int id = itemId & 0xFF;
        return MarshintineBlockData.lightLevel(id) > 0 || id == MarshintineItemRegistry.GLOW_DUST || id == MarshintineItemRegistry.ROSE_CRYSTAL_SHARD;
    }
}
