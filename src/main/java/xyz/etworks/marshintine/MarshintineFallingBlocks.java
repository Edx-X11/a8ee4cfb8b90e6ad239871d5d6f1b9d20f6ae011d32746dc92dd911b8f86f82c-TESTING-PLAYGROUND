package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;

/**
 * Sand and gravel gravity: lightweight falling-block entities.
 *
 * Gravity checks are only ever scheduled by gameplay edits ({@link InfiniteChunkWorld#setBlock}): placing a
 * gravity block, or opening the cell under one (air, water or a plant). World generation writes chunks
 * directly and never schedules anything, so generated sand on overhangs stays put until disturbed.
 *
 * Runs at 20 ticks per second: each tick a falling block does vy -= 0.04, vy *= 0.98 (blocks per tick).
 * It falls through air, water and replaceable plants. When the cell below is anything else it lands:
 * on a full cube it is placed back into the grid; on a partial block (slab, lantern, chest, fence ...)
 * it pops off as a collectible item instead.
 */
public final class MarshintineFallingBlocks {
    private MarshintineFallingBlocks() {}

    public static final float TICK_SECONDS = 1f / 20f;
    public static final int MAX_CHECKS_PER_TICK = 512, MAX_ENTITIES = 512;

    public static final class Entity {
        public final int blockId;
        public double x, y, z;   // centre x/z; y = bottom of the cube
        public double prevY;     // y at the previous tick: rendering interpolates between prevY and y (v0.1.4)
        public float vy;
        float light = -1f; int lightTicks;
        public Entity(int blockId, double x, double y, double z) { this.blockId = blockId; this.x = x; this.y = y; this.z = z; this.prevY = y; }
    }

    /** Where landed-on-something-small blocks go (the game adds an item drop). */
    public interface DropSink { void drop(int blockId, double x, double y, double z); }

    public static final List<Entity> ACTIVE = new ArrayList<>();
    /** Pending support checks: packed position -> tick at which to check (collapsing columns wait 2 ticks per block). */
    private static final LinkedHashMap<Long, Long> CHECKS = new LinkedHashMap<>();
    /** Ticks between one block of a column starting to fall and the block above it following. */
    public static final int CASCADE_DELAY_TICKS = 2;
    private static float accumulator = 0f;
    private static long tickNo = 0;
    private static boolean starting = false;
    public static boolean enabled = true;

    /** Clears every falling block and pending check (world unload / new world). */
    public static void clear() { ACTIVE.clear(); CHECKS.clear(); accumulator = 0f; tickNo = 0; }

    /** Fraction of the current 1/20 s tick already elapsed (0..1), for render interpolation. */
    public static float partialTicks() { return Math.max(0f, Math.min(1f, accumulator / TICK_SECONDS)); }

    public static int pendingChecks() { return CHECKS.size(); }

    public static void scheduleCheck(int x, int y, int z) { scheduleCheck(x, y, z, 0); }

    /** Checks (x, y, z) for missing support after {@code delayTicks} ticks (0 = next tick). */
    public static void scheduleCheck(int x, int y, int z, int delayTicks) {
        if (!enabled || y <= InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        long key = MarshintineFluidEngine.pack(x, y, z), due = tickNo + Math.max(0, delayTicks);
        Long old = CHECKS.get(key);
        if (old == null || old > due) CHECKS.put(key, due);
    }

    /** Hook from InfiniteChunkWorld.setBlock (gameplay edits only). */
    public static void onBlockChanged(int x, int y, int z, int newId) {
        if (!enabled) return;
        if (MarshintineBlockProps.isGravityBlock(newId)) scheduleCheck(x, y, z);
        // support removed: a block that starts falling makes the one above follow CASCADE_DELAY_TICKS later
        if (MarshintineBlockProps.letsFallingBlockThrough(newId)) scheduleCheck(x, y + 1, z, starting ? CASCADE_DELAY_TICKS : 0);
    }

    public static void tick(InfiniteChunkWorld w, float dt, DropSink sink) {
        if (w == null) return;
        accumulator = Math.min(accumulator + dt, TICK_SECONDS * 6);
        while (accumulator >= TICK_SECONDS) {
            accumulator -= TICK_SECONDS;
            step(w, sink);
        }
    }

    /** One 1/20 s step: starts blocks whose support vanished, then moves and lands the falling ones. */
    public static void step(InfiniteChunkWorld w, DropSink sink) {
        tickNo++;
        long[] batch = new long[Math.min(CHECKS.size(), MAX_CHECKS_PER_TICK)];
        int n = 0;
        Iterator<Map.Entry<Long, Long>> it = CHECKS.entrySet().iterator();
        while (it.hasNext() && n < batch.length) {
            Map.Entry<Long, Long> en = it.next();
            if (en.getValue() > tickNo) continue;     // not due yet
            batch[n++] = en.getKey(); it.remove();
        }
        for (int i = 0; i < n; i++) { long p = batch[i]; startIfUnsupported(w, MarshintineFluidEngine.ux(p), MarshintineFluidEngine.uy(p), MarshintineFluidEngine.uz(p)); }

        Iterator<Entity> ei = ACTIVE.iterator();
        while (ei.hasNext()) {
            Entity e = ei.next();
            e.prevY = e.y;
            e.vy -= 0.04f;
            e.vy *= 0.98f;
            double ny = e.y + e.vy;
            int gx = (int) Math.floor(e.x), gz = (int) Math.floor(e.z);
            if (ny < InfiniteChunkWorld.MIN_Y - 10) { ei.remove(); continue; }
            if (!w.isAreaLoaded(gx, gz, 0)) { e.y = ny; continue; } // keep falling into unloaded space until it despawns
            // Walk down one cell at a time so fast blocks never tunnel through a floor
            int fromCell = (int) Math.floor(e.y - 1e-6), toCell = (int) Math.floor(ny);
            boolean landed = false;
            for (int cell = fromCell; cell >= toCell; cell--) {
                if (cell < InfiniteChunkWorld.MIN_Y) break;
                int below = w.getBlockIfLoaded(gx, cell, gz) & 0xFF;
                if (!MarshintineBlockProps.letsFallingBlockThrough(below)) {
                    land(w, e, gx, cell + 1, gz, below, sink);
                    landed = true;
                    break;
                }
            }
            if (landed) { ei.remove(); continue; }
            e.y = ny;
        }
    }

    private static void startIfUnsupported(InfiniteChunkWorld w, int x, int y, int z) {
        if (ACTIVE.size() >= MAX_ENTITIES || !w.isAreaLoaded(x, z, 0)) return;
        int id = w.getBlockIfLoaded(x, y, z) & 0xFF;
        if (!MarshintineBlockProps.isGravityBlock(id)) return;
        if (y - 1 < InfiniteChunkWorld.MIN_Y) return;
        int below = w.getBlockIfLoaded(x, y - 1, z) & 0xFF;
        if (!MarshintineBlockProps.letsFallingBlockThrough(below)) return;
        starting = true;
        try { w.setBlock(x, y, z, (byte) 0); }   // this also schedules the block above, CASCADE_DELAY_TICKS later
        finally { starting = false; }
        ACTIVE.add(new Entity(id, x + 0.5, y, z + 0.5));
    }

    private static void land(InfiniteChunkWorld w, Entity e, int gx, int y, int gz, int support, DropSink sink) {
        int at = y < InfiniteChunkWorld.MAX_Y ? (w.getBlockIfLoaded(gx, y, gz) & 0xFF) : -1;
        boolean fullSupport = MarshintineBlockProps.isFullCube(support);
        if (fullSupport && at != -1 && MarshintineBlockProps.letsFallingBlockThrough(at)) {
            w.setBlock(gx, y, gz, (byte) e.blockId);
        } else if (sink != null) {
            sink.drop(e.blockId, gx + 0.5, y + 0.2, gz + 0.5);
        }
    }

    /**
     * Draws every falling block as a 1x1x1 cube with its terrain atlas tiles (terrain texture bound by the caller).
     * The height is interpolated between the last two ticks so the fall is smooth at any frame rate, and each block
     * is lit like terrain at its position (sky x daylight, block light, ambient) with directional face shading.
     */
    public static void render(InfiniteChunkWorld w, double px, double py, double pz, int held, float time) {
        if (ACTIVE.isEmpty()) return;
        float pt = partialTicks();
        glEnable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        for (Entity e : ACTIVE) {
            double ry = e.prevY + (e.y - e.prevY) * pt;
            if (e.light < 0f || ++e.lightTicks >= 4) {
                e.lightTicks = 0;
                e.light = MarshintineEntityLight.emissive(e.blockId) ? 1f : MarshintineEntityLight.sample(w, e.x, ry + 0.5, e.z, px, py, pz, held, time);
            }
            float l = e.light;
            float x0 = (float) (e.x - 0.5), x1 = x0 + 1f, y0 = (float) ry, y1 = y0 + 1f, z0 = (float) (e.z - 0.5), z1 = z0 + 1f;
            int[] top = MarshintineAtlasMap.terrainTile(e.blockId, 0), side = MarshintineAtlasMap.terrainTile(e.blockId, 1), bot = MarshintineAtlasMap.terrainTile(e.blockId, 2);
            quad(top, l * MarshintineEntityLight.SHADE_TOP, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
            quad(bot, l * MarshintineEntityLight.SHADE_BOTTOM, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
            quad(side, l * MarshintineEntityLight.SHADE_Z, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
            quad(side, l * MarshintineEntityLight.SHADE_Z, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
            quad(side, l * MarshintineEntityLight.SHADE_X, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
            quad(side, l * MarshintineEntityLight.SHADE_X, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        }
        glEnd();
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** Older signature (daylight only), kept for callers that have no world at hand. */
    public static void render(float daylight) { render(null, 0, 0, 0, 0, 0f); }

    private static void quad(int[] t, float shade, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        float u0 = t[0] / 16f, v0 = MarshintineAtlasMap.tv(t[1]), u1 = u0 + 1f / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;   // v0.1.13: 16 x 32 sheet
        glColor3f(shade, shade, shade);
        glTexCoord2f(u0, v0); glVertex3f(ax, ay, az);
        glTexCoord2f(u0, v1); glVertex3f(bx, by, bz);
        glTexCoord2f(u1, v1); glVertex3f(cx, cy, cz);
        glTexCoord2f(u1, v0); glVertex3f(dx, dy, dz);
    }
}
