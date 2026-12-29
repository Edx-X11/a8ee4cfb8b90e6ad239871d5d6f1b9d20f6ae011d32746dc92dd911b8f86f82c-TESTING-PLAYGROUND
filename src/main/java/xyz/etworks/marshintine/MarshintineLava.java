package xyz.etworks.marshintine;

/**
 * Alpha v0.1.60: lava, a real liquid. Every block id is taken, so lava is a <b>kind of fluid cell</b>: a water cell
 * (id 6) whose block state is {@link #META}. It therefore reuses the fluid engine (levels, falling, drying up),
 * swimming and saving, while differing where it matters:
 * <ul>
 *   <li>it draws as an opaque, self-lit molten block (terrain tile {@link #T_LAVA}) and lights the caves round it;</li>
 *   <li>it moves slowly (one fluid step in {@link #SLOW}) and runs only {@link #MAX_FLOW} blocks from a source, and
 *       (v0.1.206) like water, a gap between two lava sources fills in as a new source;</li>
 *   <li>lava and water never mix: lava touching water sets into obsidian (a source) or cobblestone (flowing);</li>
 *   <li>it burns: 2 health every half second while in it, and you keep smouldering for 3 seconds after;</li>
 *   <li>a bucket cannot scoop it (the bucket would melt).</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineLava {
    private MarshintineLava() {}

    public static final int META = 77;
    public static final int T_LAVA = 107;
    public static final int MAX_FLOW = 3, SLOW = 3;
    public static final byte WATER = 6, COBBLESTONE = (byte) 171;

    public static boolean isLava(InfiniteChunkWorld w, int x, int y, int z) {
        return w.getBlockIfLoaded(x, y, z) == WATER && w.getMeta(x, y, z) == META;
    }
    public static boolean isLava(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) { return c.get(lx, y, lz) == WATER && c.meta(lx, y, lz) == META; }
    public static boolean isLava(byte b, int meta) { return b == WATER && meta == META; }

    /** Lava at a level (0 source .. 3, 8 falling) in a loaded world. */
    public static void set(InfiniteChunkWorld w, int x, int y, int z, int level) {
        w.setWater(x, y, z, level);
        w.setMeta(x, y, z, META);
    }

    /** A still lava source written straight into a chunk being generated. */
    public static void place(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        c.set(lx, y, lz, WATER); c.setMeta(lx, y, lz, META); c.setFluidLevel(lx, y, lz, 0);
    }

    /** What lava becomes where water reaches it. */
    public static void quench(InfiniteChunkWorld w, int x, int y, int z, boolean source) {
        if (source) w.setBlock(x, y, z, MarshintineStates114.STONE_HOST, MarshintineStates114.S_OBSIDIAN);
        else w.setBlock(x, y, z, COBBLESTONE);
        SoundEngine.playFizz();
    }

    // ---- the player ---------------------------------------------------------------------------------------------------
    static float burnTimer = 0f, smoulder = 0f;

    /** Burning for the player: call once a frame with whether the body or head is in lava. Returns the damage due. */
    public static int burn(boolean inLava, float dt) {
        if (inLava) smoulder = 3f; else smoulder = Math.max(0f, smoulder - dt);
        if (!inLava && smoulder <= 0f) { burnTimer = 0f; return 0; }
        burnTimer += dt;
        float every = inLava ? 0.5f : 1.0f;
        if (burnTimer < every) return 0;
        burnTimer -= every;
        return inLava ? 2 : 1;
    }
    public static boolean burning() { return smoulder > 0f; }

    // ---- the look ----------------------------------------------------------------------------------------------------
    static void paintTerrain(int[] sheet, int w, int cell) {
        int[] t = MarshintineAtlasExt.tile(T_LAVA); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16());
    }

    /** Molten rock: deep orange with bright yellow veins that wander across it and dark cooling crust in patches. */
    public static int[] terrain16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, 0x1A7A);
            double v = Math.sin(x * 0.7 + Math.sin(y * 0.55) * 2.2) + Math.cos(y * 0.6 + Math.sin(x * 0.45) * 1.8);
            int c;
            if (v > 1.25) c = MarshintineOldKeeps.shade(0xFFFFE070, 0.95f + g / 300f);        // hot veins
            else if (v > 0.55) c = MarshintineOldKeeps.shade(0xFFFF9A22, 0.92f + g / 220f);
            else if (v > -0.9) c = MarshintineOldKeeps.shade(0xFFE2540E, 0.90f + g / 180f);
            else c = MarshintineOldKeeps.shade(0xFF8A2A0A, 0.86f + g / 160f);                 // cooling crust
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Fog for eyes inside lava: close, glowing orange. {r, g, b, murk}. */
    public static float[] fog() { return new float[]{0.92f, 0.38f, 0.06f, 0.06f}; }
}
