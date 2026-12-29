package xyz.etworks.marshintine;

/**
 * v0.1.155 Highland Skies and Land: <b>natural terrain slabs</b>.
 *
 * <p>Blocky ground climbs in whole blocks. In realms made with v0.1.155 or later (genVersion 172) the generator rounds the
 * land to half blocks where it steps up by one: a column whose true height (the smooth height field before it is cut
 * to whole blocks) lies in the upper half of its block, and that stands beside ground exactly one block higher, gets a
 * half-height slab of its own top block. A gentle hillside then rises in half steps you can walk up without jumping,
 * and the edges of every terrace soften, while flat ground, cliffs and single bumps are left alone.
 *
 * <p>A natural slab is a state of the shape host (255): meta {@code 20 + material}, where material indexes
 * {@link #MATERIALS} (grass, dirt, stone, snow, sand, gravel, moss, mycelium, peat, clay, sandstone). It looks like its
 * material (a grass slab keeps the grass colour of its biome and the green fringe on its sides), digs like it, needs the
 * same tool and drops what the full block drops. The block under a grass slab stays grass, so the ground below keeps its
 * green edge.
 *
 * <p>Nothing here changes old land: chunks generated before genVersion 172 never get slabs.
 */
public final class MarshintineNaturalSlabs {
    private MarshintineNaturalSlabs() {}

    public static final int GEN_VERSION = 172;
    public static final int HOST = MarshintineDecor.SHAPE_HOST, FIRST_META = 20;
    /** The ground each slab copies (index = meta - 20). Append only. */
    public static final byte[] MATERIALS = {1, 2, 3, 32, 57, 98, 94, (byte) 225, (byte) 232, (byte) 168, (byte) 229};
    public static final String[] NAMES = {"GRASS", "DIRT", "STONE", "SNOW", "SAND", "GRAVEL", "LUSH MOSS", "MYCELIUM", "PEAT", "CLAY", "SANDSTONE"};
    public static final int LAST_META = FIRST_META + MATERIALS.length - 1;
    /** The slab's height, and its collision and selection box. */
    public static final float HEIGHT = 0.5f;
    public static final float[] BOX = {0f, 0f, 0f, 1f, HEIGHT, 1f};
    /** How far into its block a column's true height must reach before it is raised by half. */
    public static final double FRAC = 0.5;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    public static boolean isMeta(int meta) { return meta >= FIRST_META && meta <= LAST_META; }
    public static boolean is(int id, int meta) { return MarshintineDecor.dry(id) == HOST && isMeta(meta); }
    /** The block a slab looks and digs like (0 when not a natural slab). */
    public static int material(int meta) { return isMeta(meta) ? MATERIALS[meta - FIRST_META] & 0xFF : 0; }
    /** The slab state for a ground block, or -1 when that ground never gets slabs. */
    public static int metaFor(int ground) {
        for (int i = 0; i < MATERIALS.length; i++) if ((MATERIALS[i] & 0xFF) == (ground & 0xFF)) return FIRST_META + i;
        return -1;
    }
    /** Digs as its material (MarshintinePumpkins.mineAs chain); 0 when not a slab. */
    public static int mineAs(int id, int meta) { return is(id, meta) ? material(meta) : 0; }
    /** What breaking one gives: what the full block gives (grass gives dirt, stone gives cobblestone). */
    public static int drop(int meta) {
        int m = material(meta);
        if (m == 3) return COBBLE_SLAB;   /* v0.1.205 a stone slab gives a cobblestone slab */
        HALVES[m & 255]++;                /* v0.1.205 two half blocks make one: every other slab of a kind drops nothing */
        if ((HALVES[m & 255] & 1) == 0) return 0;
        return m == 1 ? 2 : m;
    }
    /** v0.1.205 how many natural slabs of each material the player has broken (two give one block). */
    static final int[] HALVES = new int[256];
    static final int COBBLE_SLAB = 179;
    /** Footstep and dig sounds come from the material. */
    public static int soundAs(int id, int meta) { return is(id, meta) ? material(meta) : id & 0xFF; }
    /** Height of the solid part of a cell: 0.5 for a slab, else 1 (for drops and mobs landing on it). */
    public static double top(int id, int meta) { return is(id, meta) ? HEIGHT : 1.0; }

    /** Grass and the like under a slab stays as it is (it would otherwise turn to dirt, being covered). */
    public static boolean keepsGrass(int idAbove, int metaAbove) { return is(idAbove, metaAbove); }

    /** Plants that a new slab may take the place of (flowers and heather; crops never). */
    static boolean replaceable(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        int b = c.get(lx, y, lz) & 0xFF;
        if (b == 0) return true;
        int m = c.meta(lx, y, lz);
        if (b == 9) return !MarshintineFarm.isCropMeta(m);
        if (b == 100) return true;
        return b == MarshintineNewBlocks.LILY_PAD && m == MarshintineBlockStates.SNOW_LAYER;   // a snow layer: the slab becomes snow
    }

    /**
     * The generation pass, after every surface feature (so nothing stands on a slab).
     * col is the generator's 18 x 18 column table (with a one-column border round the chunk).
     */
    public static int apply(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col) {
        int placed = 0;
        int[] mark = new int[256];
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            int s = ci.surface;
            mark[lx * 16 + lz] = -1;
            if (ci.ocean || ci.frac < FRAC || s + 2 >= InfiniteChunkWorld.MAX_Y) continue;
            int meta = metaFor(c.get(lx, s, lz));
            if (meta < 0 || !replaceable(c, lx, s + 1, lz) || (c.get(lx, s + 2, lz) != 0 && !replaceable(c, lx, s + 2, lz))) continue;
            if (c.get(lx, s + 1, lz) == MarshintineNewBlocks.LILY_PAD) meta = metaFor(32);
            if (!stepsUp(c, col, lx, lz, s)) continue;
            mark[lx * 16 + lz] = meta;
        }
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int meta = mark[lx * 16 + lz];
            if (meta < 0) continue;
            int s = col[(lx + 1) * 18 + (lz + 1)].surface;
            if (c.get(lx, s + 2, lz) != 0 && replaceable(c, lx, s + 2, lz)) { c.set(lx, s + 2, lz, (byte) 0); c.setMeta(lx, s + 2, lz, 0); }
            c.set(lx, s + 1, lz, (byte) HOST);
            c.setMeta(lx, s + 1, lz, meta);
            placed++;
        }
        return placed;
    }

    /**
     * True when ground exactly one block higher stands on at least one side and none of the four sides is lower: the
     * foot of a step. A slope that climbs a block every column (lower on one side, higher on the other) keeps its clean
     * staircase; one that climbs a block every two columns becomes an even ramp of half steps.
     */
    static boolean stepsUp(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col, int lx, int lz, int s) {
        int ups = 0;
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] q : d) {
            int nx = lx + q[0], nz = lz + q[1];
            MarshintineTerrainGen.ColumnInfo n = col[(nx + 1) * 18 + (nz + 1)];
            if (n.surface < s) return false;
            if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16 && c.get(nx, s, nz) == 0) return false;   /* a cave mouth or a pool beside it: the ground falls away */
            if (n.surface != s + 1 || n.ocean) continue;
            if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16) {   // inside the chunk: the real ground must still be there
                int g = c.get(nx, s + 1, nz) & 0xFF;
                if (g == 0 || metaFor(g) < 0 && !MarshintineMeshBuilder.isCutOccluder((byte) g)) continue;
            }
            ups++;
        }
        return ups > 0;
    }
}
