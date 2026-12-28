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
    /** v0.1.158 FAR LAND DETAIL: 0 LOW, 1 MEDIUM, 2 HIGH (GameOptions.farDetail). */
    public static int step(double dist) { return step(dist, GameOptions.farDetail); }
    public static int step(double dist, int detail) {
        /* v0.1.159: every level a step finer than v0.1.158 */
        if (detail >= 2) return dist < 384 ? 1 : dist < 768 ? 2 : dist < 1536 ? 4 : 8;
        if (detail == 1) return dist < 224 ? 1 : dist < 512 ? 2 : dist < 1024 ? 4 : 8;
        return dist < 384 ? 2 : dist < 768 ? 4 : dist < 1536 ? 8 : 16;
    }
    public static final String[] DETAIL_NAMES = {"LOW", "MEDIUM", "HIGH"};
    /** How far the eye sees (blocks) for a render distance, in the overworld or elsewhere. */
    public static float viewBlocks(int renderDistance, boolean overworld) { return (overworld ? Math.max(MIN_DISTANCE, Math.min(MAX_DISTANCE, renderDistance)) : nearChunks(renderDistance)) * 16f; }

    // ---- colours (pure, for tests) ----------------------------------------------------------------------------
    static final int SAND = 0xD9C899, SNOW = 0xEEF2F6, STONE = 0x8C8F93;

    // ---- block colours: the real textures' own colours (v0.1.158) --------------------------------------------------
    /** Average colour of every block's top and side picture in the terrain atlas (0 until the game has filled them). */
    static final int[] TOP = new int[256], SIDE = new int[256];
    static volatile boolean coloursReady;
    /** Fills the block colours once from the terrain atlas (main thread: atlas(id, face) reads the texture). */
    public static void fillColours(java.util.function.IntBinaryOperator atlas) {
        if (coloursReady) return;
        for (int id = 0; id < 256; id++) {
            TOP[id] = atlas.applyAsInt(id, 0) & 0xFFFFFF; SIDE[id] = atlas.applyAsInt(id, 1) & 0xFFFFFF;
            float avg = lum(TOP[id]);
            for (int q = 0; q < 4; q++) { int qc = atlas.applyAsInt(id, 2 + q) & 0xFFFFFF; SPECK[id * 4 + q] = avg <= 0f || qc == 0 ? 1f : Math.max(0.78f, Math.min(1.22f, lum(qc) / avg)); }
        }
        coloursReady = true;
    }
    /** v0.1.159: how much lighter or darker each quarter of a block's texture is than its average (1 when unknown). */
    static final float[] SPECK = new float[1024];
    static { java.util.Arrays.fill(SPECK, 1f); }
    static float lum(int rgb) { return ((rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255)) / 2550f; }
    /**
     * v0.1.159 texture speckle: a far cell takes the brightness of one quarter of its block's own texture, picked by
     * place, so stone looks patchy, sand smooth and grass mottled, as the blocks do, instead of one flat paint. Softened
     * for coarse cells, which stand for many blocks.
     */
    static int speck(int id, int c, int wx, int wz, int step) {
        int q = (int) (hash01(wx, wz, 0x5EC + step) * 4) & 3;
        float k = SPECK[(id & 0xFF) * 4 + q], soft = step <= 1 ? 1f : step == 2 ? 0.8f : step == 4 ? 0.6f : 0.45f;
        return scale(c, 1f + (k - 1f) * soft);
    }
    /** The block a generated far cell stands for (for its speckle). */
    static int blockOf(int type) { return switch (type) { case T_SNOW -> 32; case T_SAND -> 57; case T_ROCK -> 3; case T_GROUND -> 1; default -> 0; }; }
    static int top(int id, int fallback) { return coloursReady && TOP[id & 0xFF] != 0 ? TOP[id & 0xFF] : fallback; }
    static int sideOf(int id, int fallback) { return coloursReady && SIDE[id & 0xFF] != 0 ? SIDE[id & 0xFF] : fallback; }
    /** A grey texture tinted the way the near terrain tints it (grass and leaves take the biome's colour). */
    static int tint(int texture, float r, float g, float b) { return rgb((texture >> 16 & 255) / 255f * r, (texture >> 8 & 255) / 255f * g, (texture & 255) / 255f * b); }

    static final int T_GROUND = 0, T_WATER = 1, T_SNOW = 2, T_SAND = 3, T_ROCK = 4, T_CLAY = 5;
    static final int DIRT = 0x6E5236;

    /** The far look of one column: {rgb, ground y, type, tree rarity (999 for none)}. */
    public static int[] sample(long seed, int x, int z, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo ci) {
        MarshintineTerrainGen.column(seed, x, z, s, ci);
        BiomeProvider.Biome b = ci.biome;
        int sea = InfiniteChunkWorld.SEA_LEVEL;
        if (ci.ocean) {
            float deep = Math.max(0f, Math.min(1f, (sea - ci.surface) / 30f));
            float k = 0.96f - 0.30f * deep;
            return new int[]{rgb(b.waterR * k, b.waterG * k, b.waterB * k), sea, T_WATER, 999};
        }
        int y = ci.surface;
        String name = b.name();
        if (y >= Math.min(s.snowLine, b.snowAbove) || b.snowAbove == Integer.MIN_VALUE) return new int[]{top(32, SNOW), y, T_SNOW, 999};
        if (ci.beach || name.contains("DESERT") || name.contains("DUNE")) return new int[]{top(57, SAND), y, T_SAND, 999};
        if (name.contains("BADLANDS")) return new int[]{0xB46A40, y, T_CLAY, 999};
        if (y > s.treeLine) { float t = Math.min(1f, (y - s.treeLine) / 12f); return new int[]{mix(grassTop(b), top(3, STONE), t), y, t > 0.5f ? T_ROCK : T_GROUND, 999}; }
        return new int[]{grassTop(b), y, T_GROUND, b.treeRarity};
    }
    static int grass(BiomeProvider.Biome b, float k) { return rgb(b.grassR * k, b.grassG * k, b.grassB * k); }
    /** The grass top as the near terrain shows it: the texture's colour under the biome's tint. */
    static int grassTop(BiomeProvider.Biome b) { return coloursReady ? tint(TOP[1], b.grassR, b.grassG, b.grassB) : grass(b, 0.60f); }
    static int leafTop(BiomeProvider.Biome b) { return coloursReady ? tint(TOP[5], b.grassR * 1.15f, b.grassG * 1.2f, b.grassB * 1.1f) : grass(b, 0.5f); }
    static int rgb(float r, float g, float b) { return (c(r) << 16) | (c(g) << 8) | c(b); }
    static int c(float v) { return Math.max(0, Math.min(255, Math.round(v * 255f))); }
    static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
    static int scale(int rgb, float k) { return rgb((rgb >> 16 & 255) / 255f * k, (rgb >> 8 & 255) / 255f * k, (rgb & 255) / 255f * k); }
    static float hash01(int x, int z, int salt) { long h = MarshintineNoise.hash(0x46415254L + salt, x, z); return ((h >>> 11) & 0xFFFF) / 65535f; }

    /** How many cells of a wooded biome carry a tree crown (rarity is the biome's: lower means more trees). */
    public static float treeChance(int rarity) { return rarity >= 999 ? 0f : Math.max(0f, Math.min(0.8f, 0.88f - 0.012f * rarity)); }

    // ---- tiles ----------------------------------------------------------------------------------------------------
    /**
     * One tile: (n+2) x (n+2) cells of `step` blocks (a ring of neighbours round the n x n it draws), each with the
     * height of its top, the colour of its top and of its sides, and whether it is water.
     */
    static final class Tile {
        final int tx, tz, step, n, w;
        final float[] h; final int[] col, side; final boolean[] water;
        int list; int builtNear = Integer.MIN_VALUE; long builtCentre = Long.MIN_VALUE; int lastUse;
        Tile(int tx, int tz, int step) { this.tx = tx; this.tz = tz; this.step = step; this.n = TILE / step; this.w = n + 2; h = new float[w * w]; col = new int[w * w]; side = new int[w * w]; water = new boolean[w * w]; }
        int x0() { return tx * TILE; } int z0() { return tz * TILE; }
        int at(int i, int j) { return (j + 1) * w + (i + 1); }
    }

    /**
     * Fills a tile (background thread). v0.1.158: the far land is built like the near land, in columns: each cell is a
     * flat top with real sides down to its lower neighbours (grass over earth, snow over rock), so cliffs, terraces and
     * shores keep their shape. Woods get single tree crowns, steep ground shows rock, each cell's colour varies a little
     * like blocks do, and hollows sit a shade darker.
     */
    static Tile make(long seed, int tx, int tz, int step, MarshintineWorldgenSettings s) {
        Tile t = new Tile(tx, tz, step);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int w = t.w; float[] ground = new float[w * w]; int[] type = new int[w * w], rare = new int[w * w];
        boolean[] real = new boolean[w * w], treeOk = new boolean[w * w]; int[] realSide = new int[w * w], realId = new int[w * w], leafCol = new int[w * w];
        loadRegions(t.x0() - step, t.z0() - step, t.x0() + TILE + step, t.z0() + TILE + step);
        for (int j = -1; j <= t.n; j++) for (int i = -1; i <= t.n; i++) {
            int[] sm = sample(seed, t.x0() + i * step + step / 2, t.z0() + j * step + step / 2, s, ci);
            int k = t.at(i, j);
            leafCol[k] = coloursReady ? leafTop(ci.biome) : grass(ci.biome, 0.5f);   /* v0.1.159: each cell's own biome (was the last sampled one) */
            ground[k] = sm[1] + (sm[2] == T_WATER ? 0 : 1); t.col[k] = sm[0]; type[k] = sm[2]; rare[k] = sm[3]; t.water[k] = sm[2] == T_WATER;
            int[] cap = captured(t.x0() + i * step, t.z0() + j * step, step);   /* v0.1.158 land you have seen: the real blocks, trees and buildings */
            if (cap != null) {
                BiomeProvider.Biome bi = ci.biome;
                int id = cap[1];
                real[k] = true; ground[k] = cap[0]; t.water[k] = id == 6; realId[k] = id;
                if (id == 6) t.col[k] = rgb(bi.waterR * 0.9f, bi.waterG * 0.9f, bi.waterB * 0.9f);
                else if (id == 1) t.col[k] = grassTop(bi);
                else if (id == 5) t.col[k] = leafTop(bi);
                else t.col[k] = top(id, 0x8A8A8A);
                realSide[k] = id == 1 ? sideOf(2, DIRT) : id == 5 ? scale(t.col[k], 0.8f) : sideOf(id, scale(t.col[k], 0.8f));
            }
        }
        for (int j = -1; j <= t.n; j++) for (int i = -1; i <= t.n; i++) {
            int k = t.at(i, j), wx = t.x0() + i * step, wz = t.z0() + j * step;
            float h = ground[k];
            int c = t.col[k];
            if (real[k]) { t.h[k] = h; t.side[k] = realSide[k]; t.col[k] = t.water[k] ? c : speck(realId[k], c, wx, wz, step); continue; }
            if (!t.water[k]) {
                float m = 0f, around = 0f; int nn = 0;
                int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] q : d) { int ii = i + q[0], jj = j + q[1]; if (ii < -1 || jj < -1 || ii > t.n || jj > t.n) continue; float g = ground[t.at(ii, jj)]; m = Math.max(m, Math.abs(h - g)); around += g; nn++; }
                float slope = m / step;
                float rock = type[k] == T_SNOW ? Math.max(0f, Math.min(1f, (slope - 1.6f) / 1.2f)) : type[k] == T_GROUND ? Math.max(0f, Math.min(1f, (slope - 0.9f) / 0.9f)) : 0f;
                if (rock > 0f) c = mix(c, STONE, rock * 0.85f);
                if (nn > 0 && h < around / nn - 0.6f) c = scale(c, 0.9f);                    // hollows sit in shade
                c = speck(rock > 0.5f ? 3 : blockOf(type[k]), c, wx, wz, step);                /* v0.1.159: the texture's own speckle (four shades, so flat runs still merge) */
                int sideCol = switch (type[k]) {
                    case T_SNOW -> mix(STONE, SNOW, 0.25f);
                    case T_SAND -> scale(SAND, 0.82f);
                    case T_CLAY -> scale(0xB46A40, 0.8f);
                    case T_ROCK -> scale(STONE, 0.85f);
                    default -> rock > 0.5f ? sideOf(3, scale(STONE, 0.85f)) : sideOf(2, mix(DIRT, c, 0.18f));
                };
                if (step >= 4) treeOk[k] = false;
                else treeOk[k] = type[k] == T_GROUND && rock < 0.5f;
                if (step >= 4 && type[k] == T_GROUND && rock < 0.5f && hash01(wx, wz, 77 + step) < treeChance(rare[k])) {   // a tree crown
                    float leaf = 0.86f + 0.14f * hash01(wx, wz, 91);
                    c = scale(leafCol[k], leaf); sideCol = scale(c, 0.8f);
                    h += 3 + Math.min(step, 4) + (int) (hash01(wx, wz, 93) * 3);
                }
                t.side[k] = sideCol;
            }
            t.h[k] = h; t.col[k] = c;
        }
        if (step <= 2) crowns(t, ground, rare, treeOk, real, leafCol);
        shadeCorners(t);
        return t;
    }

    /**
     * v0.1.159 round tree crowns for fine cells (1 and 2 blocks): trees stand on a jittered 5-block grid in world space,
     * so neighbouring tiles agree, and each lifts a round crown (a 5 x 5 disc for single blocks, a plus for 2-block cells)
     * above its ground, highest in the middle, with a shade of its own.
     */
    static void crowns(Tile t, float[] ground, int[] rare, boolean[] treeOk, boolean[] real, int[] leafCol) {
        int step = t.step, G = 5;
        int x0 = t.x0() - step - 3, z0 = t.z0() - step - 3, x1 = t.x0() + TILE + step + 3, z1 = t.z0() + TILE + step + 3;
        for (int gz = Math.floorDiv(z0, G); gz <= Math.floorDiv(z1, G); gz++) for (int gx = Math.floorDiv(x0, G); gx <= Math.floorDiv(x1, G); gx++) {
            int cx = gx * G + (int) (hash01(gx, gz, 301) * G), cz = gz * G + (int) (hash01(gx, gz, 302) * G);
            int ci0 = Math.floorDiv(cx - t.x0(), step), cj0 = Math.floorDiv(cz - t.z0(), step);
            int ki = Math.max(-1, Math.min(t.n, ci0)), kj = Math.max(-1, Math.min(t.n, cj0));
            int kc = t.at(ki, kj);
            /* the tree's own odds come from where it stands (the clamped cell stands in when it is off the tile) */
            if (!treeOk[kc] || real[kc] || hash01(gx, gz, 303) >= treeChance(rare[kc]) * 1.15f) continue;
            float leaf = 0.84f + 0.16f * hash01(gx, gz, 304);
            int crown = scale(leafCol[kc], leaf);
            int tall = 4 + (int) (hash01(gx, gz, 305) * 3);
            int r = step == 1 ? 2 : 1;
            for (int dj = -r; dj <= r; dj++) for (int di = -r; di <= r; di++) {
                int d2 = di * di + dj * dj; if (d2 > r * r + (r > 1 ? 1 : 0)) continue;
                int ii = ci0 + di, jj = cj0 + dj;
                if (ii < -1 || jj < -1 || ii > t.n || jj > t.n) continue;
                int k = t.at(ii, jj);
                if (!treeOk[k] || real[k] || t.water[k]) continue;
                float top = ground[k] + tall + (d2 == 0 ? 1 : 0) - (d2 > 2 ? 1 : 0);
                if (top <= t.h[k]) continue;
                t.h[k] = top; t.col[k] = speck(5, d2 > 2 ? scale(crown, 0.92f) : crown, cx + di, cz + dj, 1); t.side[k] = scale(crown, 0.78f);
            }
        }
    }

    /** v0.1.159: a top at the foot of a rise sits in its shade, so terraces, cliffs and crowns show depth from afar. */
    static void shadeCorners(Tile t) {
        int w = t.w; float[] h = t.h;
        int[] out = t.col.clone();
        for (int j = 0; j < t.n; j++) for (int i = 0; i < t.n; i++) {
            int k = t.at(i, j); if (t.water[k]) continue;
            int up = 0;
            if (h[k + 1] >= h[k] + 1) up++; if (h[k - 1] >= h[k] + 1) up++; if (h[k + w] >= h[k] + 1) up++; if (h[k - w] >= h[k] + 1) up++;
            if (up > 0) out[k] = scale(t.col[k], 1f - 0.075f * up);
        }
        System.arraycopy(out, 0, t.col, 0, out.length);
    }

    // ---- the land you have seen (v0.1.158): real tops, kept with the realm --------------------------------------------
    /**
     * Every full chunk the game has meshed in the overworld leaves its surface here: for each column the height of its
     * topmost solid, leafy or watery block and that block. Far tiles use it before the generator's guess, so towns,
     * keeps, trees, lochs and everything you have built stand on the horizon as they really are. It is saved in the
     * realm's far_lod folder (one file per 32 x 32 chunks), so the far land of a realm you come back to is ready at once.
     */
    static final class Cap { final short[] h = new short[256]; final byte[] id = new byte[256]; }
    static final ConcurrentHashMap<Long, Cap> CAP = new ConcurrentHashMap<>();
    static final Map<Long, Integer> CAP_REV = new HashMap<>();
    static final Set<Long> LOADED_REGIONS = ConcurrentHashMap.newKeySet(), DIRTY_REGIONS = ConcurrentHashMap.newKeySet();
    static final Set<Long> STALE = ConcurrentHashMap.newKeySet();
    static volatile java.nio.file.Path farDir;
    static long ck(int cx, int cz) { return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL); }

    /** Opens a realm's far-land store (null closes it, saving first). */
    public static void open(java.nio.file.Path realmFolder) {
        save();
        CAP.clear(); CAP_REV.clear(); LOADED_REGIONS.clear(); DIRTY_REGIONS.clear(); STALE.clear();
        farDir = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("far_lod");   /* v0.1.174 data/far_lod */
        reset();
    }

    /** True for blocks the far land shows (solid ground, leaves, water); grass tufts, flowers and torches are seen through. */
    static boolean shows(int b) { return b == 5 || b == 6 || b == 156 || b == 157 || MarshintineMeshBuilder.isCutOccluder((byte) b); }

    /** Records one meshed chunk's surface. */
    public static void capture(InfiniteChunkWorld.Chunk c) {
        Cap cap = new Cap();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int y = c.columnTop(lx, lz), id = 0;
            while (y >= InfiniteChunkWorld.MIN_Y) {
                if (c.sections[InfiniteChunkWorld.sectionOf(y)] == null) { y = InfiniteChunkWorld.sectionBaseY(InfiniteChunkWorld.sectionOf(y)) - 1; continue; }   /* v0.1.175: skip empty sections (the world is 16,384 tall) */
                int b = c.get(lx, y, lz) & 0xFF;
                if (b == MarshintineNaturalSlabs.HOST && MarshintineNaturalSlabs.isMeta(c.meta(lx, y, lz))) { id = MarshintineNaturalSlabs.material(c.meta(lx, y, lz)); break; }
                if (b != 0 && shows(b)) { id = b; break; }
                y--;
            }
            int i = lx * 16 + lz;
            cap.h[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, y + 1)); cap.id[i] = (byte) id;
        }
        CAP.put(ck(c.cx, c.cz), cap);
        DIRTY_REGIONS.add(ck(Math.floorDiv(c.cx, 32), Math.floorDiv(c.cz, 32)));
        int tx = Math.floorDiv(c.cx * 16, TILE), tz = Math.floorDiv(c.cz * 16, TILE);
        for (int st : new int[]{1, 2, 4, 8, 16}) STALE.add(key(tx, tz, st));
    }

    /** Captures a few chunks that are newly meshed or changed (call from the render loop, overworld only). */
    public static void captureSome(InfiniteChunkWorld w, int max) {
        if (farDir == null) return;
        int done = 0;
        for (InfiniteChunkWorld.Chunk c : w.chunks.values()) {
            if (!c.meshComplete) continue;
            Long k = ck(c.cx, c.cz); Integer rev = CAP_REV.get(k);
            if (rev != null && rev == c.meshRevision) continue;
            CAP_REV.put(k, c.meshRevision);
            capture(c);
            if (++done >= max) break;
        }
    }

    /**
     * The real top of a cell of `step` blocks from (x0, z0), when the land there has been seen: {height, block}. A cell
     * shows its tallest column (so a lone tree or a tower is not lost in a coarse cell). Null when not all seen.
     */
    static int[] captured(int x0, int z0, int step) {
        if (CAP.isEmpty()) return null;
        int best = Integer.MIN_VALUE, bid = 0;
        for (int dz = 0; dz < step; dz += Math.max(1, step / 4)) for (int dx = 0; dx < step; dx += Math.max(1, step / 4)) {
            int x = x0 + dx, z = z0 + dz;
            Cap c = CAP.get(ck(Math.floorDiv(x, 16), Math.floorDiv(z, 16)));
            if (c == null) return null;
            int i = Math.floorMod(x, 16) * 16 + Math.floorMod(z, 16);
            int h = c.h[i];
            if (h > best) { best = h; bid = c.id[i] & 0xFF; }
        }
        return new int[]{best, bid};
    }

    static java.nio.file.Path regionFile(int rx, int rz) { java.nio.file.Path d = farDir; return d == null ? null : d.resolve("r." + rx + "." + rz + ".lod"); }

    /** Reads the saved far land for every region the area touches (once each; background thread). */
    static void loadRegions(int x0, int z0, int x1, int z1) {
        if (farDir == null) return;
        for (int rz = Math.floorDiv(z0, 512); rz <= Math.floorDiv(z1, 512); rz++) for (int rx = Math.floorDiv(x0, 512); rx <= Math.floorDiv(x1, 512); rx++) {
            long rk = ck(rx, rz);
            if (!LOADED_REGIONS.add(rk)) continue;
            java.nio.file.Path f = regionFile(rx, rz);
            if (f == null || !java.nio.file.Files.isRegularFile(f)) continue;
            try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(java.nio.file.Files.newInputStream(f))))) {
                if (in.readInt() != 0x4C4F4431) continue;   // "LOD1"
                int n = in.readInt();
                for (int q = 0; q < n && q < 1024; q++) {
                    int cx = in.readInt(), cz = in.readInt(); Cap c = new Cap();
                    for (int i = 0; i < 256; i++) c.h[i] = in.readShort();
                    in.readFully(c.id);
                    CAP.putIfAbsent(ck(cx, cz), c);
                }
            } catch (Exception e) { System.err.println("[FAR] could not read " + f.getFileName() + ": " + e); }
        }
    }

    /** Saves the far land seen since the last save (each region file written whole, then moved into place). */
    public static void save() {
        java.nio.file.Path d = farDir;
        if (d == null || DIRTY_REGIONS.isEmpty()) return;
        for (Long rk : new ArrayList<>(DIRTY_REGIONS)) {
            DIRTY_REGIONS.remove(rk);
            int rx = (int) (rk >> 32), rz = (int) (long) rk;
            loadRegions(rx * 512, rz * 512, rx * 512 + 511, rz * 512 + 511);
            List<long[]> keys = new ArrayList<>();
            for (int cz = rz * 32; cz < rz * 32 + 32; cz++) for (int cx = rx * 32; cx < rx * 32 + 32; cx++) if (CAP.containsKey(ck(cx, cz))) keys.add(new long[]{cx, cz});
            try {
                java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                try (java.io.DataOutputStream out = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(bytes))) {
                    out.writeInt(0x4C4F4431); out.writeInt(keys.size());
                    for (long[] kk : keys) { Cap c = CAP.get(ck((int) kk[0], (int) kk[1])); out.writeInt((int) kk[0]); out.writeInt((int) kk[1]); for (short h : c.h) out.writeShort(h); out.write(c.id); }
                }
                MarshintineRegionStorage.writeAtomicBytes(regionFile(rx, rz), bytes.toByteArray());
            } catch (java.io.IOException e) { System.err.println("[FAR] could not save: " + e); }
        }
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
        for (int i = 0; i < 6; i++) { Tile t = DONE.poll(); if (t == null) break; long k = key(t.tx, t.tz, t.step); PENDING.remove(k); if (t.tx == Integer.MIN_VALUE) continue; Tile old = TILES.put(k, t); if (old != null && old.list != 0) glDeleteLists(old.list, 1); }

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
                for (int st : new int[]{16, 8, 4, 2}) { if (st <= w[2]) continue; Tile o = TILES.get(key(w[0], w[1], st)); if (o != null) { t = o; break; } }
                long ask = k; int askStep = w[2];
                if (t == null && w[2] < 8) { ask = key(w[0], w[1], 8); askStep = 8; }   /* v0.1.158 nothing there yet: a quick coarse tile first, the fine one after */
                /* v0.1.159: the fine tile is only asked for once something is drawn there, so far places are never starved
                   behind a queue of fine tiles (holes in the land at HIGH) */
                if (!PENDING.contains(ask) && asked < 4) {
                    final long kk = ask; PENDING.add(kk); asked++;
                    final int tx = w[0], tz = w[1], st = askStep;
                    worker.submit(() -> { try { DONE.add(make(seed, tx, tz, st, s)); } catch (Throwable e) { PENDING.remove(kk); System.err.println("[FAR] " + e); } });
                }
                if (t == null) continue;
            }
            if (t.step == w[2] && STALE.contains(k) && !PENDING.contains(k) && asked < 4) {   /* newly seen land: rebuild it, drawing the old tile meanwhile */
                STALE.remove(k); PENDING.add(k); asked++;
                final int tx = w[0], tz = w[1], st = w[2];
                worker.submit(() -> { try { DONE.add(make(seed, tx, tz, st, s)); } catch (Throwable e) { PENDING.remove(k); } });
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

    /**
     * Emits a tile's columns (inside a display list): flat tops (a row of equal neighbours as one quad), and sides
     * wherever a neighbour is lower, shaded darker towards their foot the way light dies in a gully.
     */
    static void emit(Tile t, int pcx, int pcz, int near) {
        int n = t.n, st = t.step;
        glBegin(GL_QUADS);
        for (int j = 0; j < n; j++) {
            int i = 0;
            while (i < n) {
                float x0 = t.x0() + i * st, z0 = t.z0() + j * st, z1 = z0 + st;
                int k = t.at(i, j);
                if (underNear(x0 + st / 2.0, z0 + st / 2.0, pcx, pcz, near)) { i++; continue; }
                int e = i + 1;
                while (e < n && t.h[t.at(e, j)] == t.h[k] && t.col[t.at(e, j)] == t.col[k] && t.water[t.at(e, j)] == t.water[k]
                        && !underNear(t.x0() + e * st + st / 2.0, z0 + st / 2.0, pcx, pcz, near)) e++;
                float x1 = t.x0() + e * st, h = t.h[k];
                col(t.col[k], 1f); glNormal3f(0, 1, 0);
                glVertex3f(x0, h, z1); glVertex3f(x1, h, z1); glVertex3f(x1, h, z0); glVertex3f(x0, h, z0);
                for (int q = i; q < e; q++) {
                    int kq = t.at(q, j);
                    if (t.water[kq]) continue;
                    float qx0 = t.x0() + q * st, qx1 = qx0 + st;
                    side(t, kq, q + 1, j, h, qx1, z1, qx1, z0, 1, 0, n);
                    side(t, kq, q - 1, j, h, qx0, z0, qx0, z1, -1, 0, n);
                    side(t, kq, q, j + 1, h, qx0, z1, qx1, z1, 0, 1, n);
                    side(t, kq, q, j - 1, h, qx1, z0, qx0, z0, 0, -1, n);
                }
                i = e;
            }
        }
        glEnd();
    }
    /** One side of a column, down to its neighbour (and a little further at the tile's edge, to hide seams). */
    static void side(Tile t, int k, int ni, int nj, float h, float ax, float az, float bx, float bz, float nx, float nz, int n) {
        float nh = t.h[t.at(ni, nj)];
        boolean edge = ni < 0 || nj < 0 || ni >= n || nj >= n;
        float bottom = edge ? Math.min(nh, h) - 6f : nh;
        if (bottom >= h - 0.01f) return;
        bottom = Math.max(bottom, h - 64f);
        float foot = Math.max(0.58f, 1f - (h - bottom) * 0.035f);
        glNormal3f(nx, 0, nz);
        col(t.side[k], 1f); glVertex3f(ax, h, az);
        col(t.side[k], foot); glVertex3f(ax, bottom, az); glVertex3f(bx, bottom, bz);
        col(t.side[k], 1f); glVertex3f(bx, h, bz);
    }
    static void col(int rgb, float k) { glColor3f((rgb >> 16 & 255) / 255f * k, (rgb >> 8 & 255) / 255f * k, (rgb & 255) / 255f * k); }
}
