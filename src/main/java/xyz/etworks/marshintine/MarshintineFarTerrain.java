package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.157 Far Horizons: <b>render distance up to 100 chunks</b>, kept fast.
 *
 * <p>Full chunks (every block, meshed, lit, with mobs and machines) are kept to {@link #NEAR_CAP} chunks round the
 * player, as before. Past them, out to the render distance you choose (up to 100 chunks, 1600 blocks), the land is
 * drawn as <i>far terrain</i>: a light height map of the real generator's ground (the same seed, the same hills, lochs,
 * snow lines, beaches and forests), sampled more coarsely the further away it is, shaded by the sun, and laid into the
 * fog. Mountains on the horizon are the mountains you will walk to.
 * <ul>
 *   <li>The map is made in 256-block tiles on one background thread, from the generator's column function (about
 *       4 microseconds a sample): 4-block samples out to 512 blocks, 8-block to 1024, 16-block beyond. A full 100-chunk
 *       view is about 150 tiles and 100 000 samples, under a second of background work, and it is reused as you move.</li>
 *   <li>Each tile becomes a GL display list once; drawing them all is a few hundred thousand vertices with no work on
 *       the CPU per frame. Tiles under the full chunks are left out (and rebuilt from their kept samples when the edge
 *       of the full chunks moves), and a skirt round each tile hides the seams between coarse and fine tiles.</li>
 *   <li>Sea and lochs lie flat at sea level in their biome's water colour; peaks above the snow line are white; forests
 *       are a darker canopy a few blocks above the ground.</li>
 * </ul>
 * Far terrain is drawn in the overworld only; elsewhere the render distance stops at the full chunks.
 */
public final class MarshintineFarTerrain {
    private MarshintineFarTerrain() {}

    /** Full chunks never reach past this (the far terrain takes over). */
    public static final int NEAR_CAP = 12;
    public static final int MAX_DISTANCE = 100, MIN_DISTANCE = 2;
    public static final int TILE = 256;
    /** The haze's far end this frame in blocks (0 when there is no far land); the terrain shader reads it. */
    public static volatile float fogBlocks = 0f;
    /** Where the haze starts, as a share of its far end: further out with far land, so the land fades gradually. */
    public static float fogStart() { return fogBlocks > 0f ? 0.30f : 0.42f; }

    /** Full-chunk radius for a chosen render distance. */
    public static int nearChunks(int renderDistance) { return Math.max(MIN_DISTANCE, Math.min(NEAR_CAP, renderDistance)); }
    /** True when this render distance draws far terrain. */
    public static boolean far(int renderDistance) { return renderDistance > NEAR_CAP; }
    /** Sample spacing for a tile whose centre is this far (blocks) from the player. */
    public static int step(double dist) { return dist < 512 ? 4 : dist < 1024 ? 8 : 16; }
    /** How far the eye sees (blocks) for a render distance, in the overworld or elsewhere. */
    public static float viewBlocks(int renderDistance, boolean overworld) { return (overworld ? Math.max(MIN_DISTANCE, Math.min(MAX_DISTANCE, renderDistance)) : nearChunks(renderDistance)) * 16f; }

    // ---- colours (pure, for tests) ----------------------------------------------------------------------------
    static final int SAND = 0xD9C899, SNOW = 0xEEF2F6, STONE = 0x8C8F93;

    /** The far colour (0xRRGGBB) and height of the ground at one column: {rgb, y}. */
    public static int[] sample(long seed, int x, int z, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo ci) {
        MarshintineTerrainGen.column(seed, x, z, s, ci);
        BiomeProvider.Biome b = ci.biome;
        int sea = InfiniteChunkWorld.SEA_LEVEL;
        if (ci.ocean) {
            float deep = Math.max(0f, Math.min(1f, (sea - ci.surface) / 30f));
            float k = 0.96f - 0.30f * deep;
            return new int[]{rgb(b.waterR * k, b.waterG * k, b.waterB * k), sea};
        }
        int y = ci.surface;
        String name = b.name();
        if (y >= Math.min(s.snowLine, b.snowAbove) || b.snowAbove == Integer.MIN_VALUE) return new int[]{SNOW, y};
        if (ci.beach || name.contains("DESERT") || name.contains("DUNE")) return new int[]{SAND, y};
        if (name.contains("BADLANDS")) return new int[]{0xB46A40, y};
        if (y > s.treeLine) { float t = Math.min(1f, (y - s.treeLine) / 12f); return new int[]{mix(grass(b, 0.58f), STONE, t), y}; }
        if (b.treeRarity < 40) {                                   // woods: a canopy above the ground
            float k = 0.40f + 0.004f * b.treeRarity;
            return new int[]{grass(b, k), y + 5};
        }
        return new int[]{grass(b, 0.60f), y};
    }
    static int grass(BiomeProvider.Biome b, float k) { return rgb(b.grassR * k, b.grassG * k, b.grassB * k); }
    static int rgb(float r, float g, float b) { return (c(r) << 16) | (c(g) << 8) | c(b); }
    static int c(float v) { return Math.max(0, Math.min(255, Math.round(v * 255f))); }
    static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    // ---- tiles ----------------------------------------------------------------------------------------------------
    /** One tile's samples: (n+1) x (n+1) heights and colours at `step` spacing from (x0, z0). */
    static final class Tile {
        final int tx, tz, step, n;
        final float[] h; final int[] col;
        int list; int builtNear = Integer.MIN_VALUE; long builtCentre = Long.MIN_VALUE; int lastUse;
        Tile(int tx, int tz, int step) { this.tx = tx; this.tz = tz; this.step = step; this.n = TILE / step; h = new float[(n + 1) * (n + 1)]; col = new int[(n + 1) * (n + 1)]; }
        int x0() { return tx * TILE; } int z0() { return tz * TILE; }
    }

    /** Fills a tile's samples (background thread). */
    static Tile make(long seed, int tx, int tz, int step, MarshintineWorldgenSettings s) {
        Tile t = new Tile(tx, tz, step);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        for (int j = 0; j <= t.n; j++) for (int i = 0; i <= t.n; i++) {
            int[] sm = sample(seed, t.x0() + i * step, t.z0() + j * step, s, ci);
            t.h[j * (t.n + 1) + i] = sm[1]; t.col[j * (t.n + 1) + i] = sm[0];
        }
        rockOnSteeps(t);
        return t;
    }

    /** Cliffs and steep slopes show bare rock (grass and snow do not cling there), so far mountains read as rock and snow. */
    static void rockOnSteeps(Tile t) {
        int w = t.n + 1; int[] out = t.col.clone();
        for (int j = 0; j < w; j++) for (int i = 0; i < w; i++) {
            float h = t.h[j * w + i], m = 0f;
            if (i > 0) m = Math.max(m, Math.abs(h - t.h[j * w + i - 1])); if (i < w - 1) m = Math.max(m, Math.abs(h - t.h[j * w + i + 1]));
            if (j > 0) m = Math.max(m, Math.abs(h - t.h[(j - 1) * w + i])); if (j < w - 1) m = Math.max(m, Math.abs(h - t.h[(j + 1) * w + i]));
            float slope = m / t.step;
            if (h <= InfiniteChunkWorld.SEA_LEVEL + 0.5f) continue;
            boolean snow = t.col[j * w + i] == SNOW;
            float k = snow ? Math.max(0f, Math.min(1f, (slope - 1.6f) / 1.2f)) : Math.max(0f, Math.min(1f, (slope - 0.9f) / 0.9f));
            if (k > 0f) out[j * w + i] = mix(t.col[j * w + i], STONE, k * 0.85f);
        }
        System.arraycopy(out, 0, t.col, 0, out.length);
    }

    static final Map<Long, Tile> TILES = new HashMap<>();
    static final Set<Long> PENDING = ConcurrentHashMap.newKeySet();
    static final ConcurrentLinkedQueue<Tile> DONE = new ConcurrentLinkedQueue<>();
    static ExecutorService worker;
    static long tilesSeed = Long.MIN_VALUE;
    static int frame;
    static long key(int tx, int tz, int step) { return ((long) tx << 34) ^ ((long) (tz & 0x3FFFFFFF) << 4) ^ step; }

    /** Forgets every tile (a new realm, or the generator changed). */
    public static void reset() {
        for (Tile t : TILES.values()) if (t.list != 0) glDeleteLists(t.list, 1);
        TILES.clear(); PENDING.clear(); DONE.clear();
    }

    /** The tiles a view needs: {tx, tz, step} for every tile within reach whose step matches its distance. */
    public static List<int[]> wanted(double px, double pz, int renderDistance) {
        List<int[]> out = new ArrayList<>();
        double reach = renderDistance * 16.0;
        int t0x = (int) Math.floor((px - reach) / TILE), t1x = (int) Math.floor((px + reach) / TILE);
        int t0z = (int) Math.floor((pz - reach) / TILE), t1z = (int) Math.floor((pz + reach) / TILE);
        for (int tz = t0z; tz <= t1z; tz++) for (int tx = t0x; tx <= t1x; tx++) {
            double cx = tx * TILE + TILE / 2.0, cz = tz * TILE + TILE / 2.0;
            double nearest = Math.hypot(Math.max(0, Math.abs(px - cx) - TILE / 2.0), Math.max(0, Math.abs(pz - cz) - TILE / 2.0));
            if (nearest > reach) continue;
            out.add(new int[]{tx, tz, step(Math.hypot(px - cx, pz - cz))});
        }
        return out;
    }

    /**
     * Draws the far terrain (world modelview current, fog set). Asks the background thread for missing tiles, uploads
     * finished ones (a few a frame), and skips the ground under the full chunks.
     */
    public static void render(long seed, double px, double py, double pz, int renderDistance, float day, float[] sun) {
        if (!far(renderDistance)) return;
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        if (seed != tilesSeed) { reset(); tilesSeed = seed; }
        if (worker == null) worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "far-terrain"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });
        frame++;
        for (int i = 0; i < 6; i++) { Tile t = DONE.poll(); if (t == null) break; long k = key(t.tx, t.tz, t.step); PENDING.remove(k); if (t.tx == Integer.MIN_VALUE) continue; TILES.put(k, t); }

        int near = nearChunks(renderDistance);
        int pcx = (int) Math.floor(px / 16.0), pcz = (int) Math.floor(pz / 16.0);
        long centre = ((long) pcx << 32) ^ (pcz & 0xFFFFFFFFL);
        List<int[]> want = wanted(px, pz, renderDistance);
        want.sort(Comparator.comparingDouble(w -> Math.hypot(px - (w[0] + 0.5) * TILE, pz - (w[1] + 0.5) * TILE)));

        glPushAttrib(GL_ENABLE_BIT | GL_LIGHTING_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_ALPHA_TEST); glDisable(GL_BLEND); glDisable(GL_CULL_FACE);
        glEnable(GL_LIGHTING); glEnable(GL_LIGHT0); glEnable(GL_COLOR_MATERIAL); glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);
        glEnable(GL_NORMALIZE);
        float amb = 0.16f + 0.40f * day, dif = 0.50f * day;
        glLightModelfv(GL_LIGHT_MODEL_AMBIENT, new float[]{amb, amb, amb * 1.04f, 1f});
        glLightfv(GL_LIGHT0, GL_POSITION, new float[]{sun[0], Math.max(0.15f, sun[1]), sun[2] + 0.35f, 0f});
        glLightfv(GL_LIGHT0, GL_DIFFUSE, new float[]{dif, dif * 0.97f, dif * 0.92f, 1f});
        glLightfv(GL_LIGHT0, GL_AMBIENT, new float[]{0f, 0f, 0f, 1f});
        int asked = 0;
        for (int[] w : want) {
            long k = key(w[0], w[1], w[2]);
            Tile t = TILES.get(k);
            if (t == null) {
                // draw a coarser tile already made while the right one is on its way
                for (int st : new int[]{16, 8, 4}) { Tile o = TILES.get(key(w[0], w[1], st)); if (o != null) { t = o; break; } }
                if (!PENDING.contains(k) && asked < 4) {
                    PENDING.add(k); asked++;
                    final int tx = w[0], tz = w[1], st = w[2];
                    worker.submit(() -> { try { DONE.add(make(seed, tx, tz, st, s)); } catch (Throwable e) { PENDING.remove(k); System.err.println("[FAR] " + e); } });
                }
                if (t == null) continue;
            }
            t.lastUse = frame;
            if (t.list == 0 || t.builtNear != near || (t.builtCentre != centre && touchesNear(t, pcx, pcz, near + 2))) {
                if (t.list == 0) t.list = glGenLists(1);
                glNewList(t.list, GL_COMPILE); emit(t, pcx, pcz, near); glEndList();
                t.builtNear = near; t.builtCentre = centre;
            }
            glCallList(t.list);
        }
        glPopAttrib();
        if (frame % 600 == 0) evict();
    }

    /** Drops tiles not drawn for a while (and their lists). */
    static void evict() {
        Iterator<Map.Entry<Long, Tile>> it = TILES.entrySet().iterator();
        while (it.hasNext()) { Tile t = it.next().getValue(); if (frame - t.lastUse > 1200) { if (t.list != 0) glDeleteLists(t.list, 1); it.remove(); } }
    }

    /** True when a tile overlaps the square of full chunks (with a margin of chunks). */
    static boolean touchesNear(Tile t, int pcx, int pcz, int chunks) {
        int x0 = (pcx - chunks) * 16, x1 = (pcx + chunks + 1) * 16, z0 = (pcz - chunks) * 16, z1 = (pcz + chunks + 1) * 16;
        return t.x0() < x1 && t.x0() + TILE > x0 && t.z0() < z1 && t.z0() + TILE > z0;
    }

    /** True when a cell's centre lies where full chunks are drawn (so the far terrain leaves it out). */
    public static boolean underNear(double x, double z, int pcx, int pcz, int near) {
        int cx = (int) Math.floor(x / 16.0), cz = (int) Math.floor(z / 16.0);
        return Math.abs(cx - pcx) < near && Math.abs(cz - pcz) < near;
    }

    /** Emits a tile's quads, normals and skirts (inside a display list). */
    static void emit(Tile t, int pcx, int pcz, int near) {
        int n = t.n, st = t.step, w = n + 1;
        glBegin(GL_QUADS);
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            double cx = t.x0() + (i + 0.5) * st, cz = t.z0() + (j + 0.5) * st;
            if (underNear(cx, cz, pcx, pcz, near)) continue;
            int a = j * w + i, b = a + 1, c = a + w + 1, d = a + w;
            float x0 = t.x0() + i * st, x1 = x0 + st, z0 = t.z0() + j * st, z1 = z0 + st;
            vert(t, d, x0, z1, st, w); vert(t, c, x1, z1, st, w); vert(t, b, x1, z0, st, w); vert(t, a, x0, z0, st, w);
        }
        // skirts down the tile's edges, so coarse and fine neighbours never show a crack
        for (int e = 0; e < 4; e++) for (int i = 0; i < n; i++) {
            int a, b; float ax, az, bx, bz;
            switch (e) {
                case 0 -> { a = i; b = i + 1; ax = t.x0() + i * st; az = t.z0(); bx = ax + st; bz = az; }
                case 1 -> { a = n * w + i + 1; b = n * w + i; ax = t.x0() + (i + 1) * st; az = t.z0() + TILE; bx = ax - st; bz = az; }
                case 2 -> { a = (i + 1) * w; b = i * w; ax = t.x0(); az = t.z0() + (i + 1) * st; bx = ax; bz = az - st; }
                default -> { a = i * w + n; b = (i + 1) * w + n; ax = t.x0() + TILE; az = t.z0() + i * st; bx = ax; bz = az + st; }
            }
            if (underNear((ax + bx) / 2.0, (az + bz) / 2.0, pcx, pcz, near)) continue;
            col(t.col[a], 0.8f); glNormal3f(0, 1, 0);
            glVertex3f(ax, t.h[a] + 1, az); glVertex3f(bx, t.h[b] + 1, bz);
            glVertex3f(bx, t.h[b] - 24, bz); glVertex3f(ax, t.h[a] - 24, az);
        }
        glEnd();
    }
    static void vert(Tile t, int k, float x, float z, int st, int w) {
        int i = k % w, j = k / w;
        float hl = t.h[j * w + Math.max(0, i - 1)], hr = t.h[j * w + Math.min(w - 1, i + 1)];
        float hu = t.h[Math.max(0, j - 1) * w + i], hd = t.h[Math.min(w - 1, j + 1) * w + i];
        glNormal3f((hl - hr) / (2f * st), 1f, (hu - hd) / (2f * st));
        col(t.col[k], 1f);
        glVertex3f(x, t.h[k] + 1, z);
    }
    static void col(int rgb, float k) { glColor3f((rgb >> 16 & 255) / 255f * k, (rgb >> 8 & 255) / 255f * k, (rgb & 255) / 255f * k); }
}
