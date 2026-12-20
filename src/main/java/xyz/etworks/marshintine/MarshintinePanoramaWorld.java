package xyz.etworks.marshintine;

import java.util.List;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.17: the title panorama from a real world. The game's own terrain generator builds a patch of land, 13 x 13
 * chunks (208 x 208 blocks), and it is drawn with the real block textures from the terrain atlas as it is in memory.
 *
 * <ul>
 *   <li><b>Whose world</b>: the first realm in your realm list, round its spawn and with the terrain version it was made
 *       with; with no realms yet, a showcase seed, at a spot chosen for a loch below and high ground around.</li>
 *   <li><b>Separate</b>: it has its own chunk world, generated once (about half a second) the first time the title
 *       shows. Nothing is saved, the realm itself is never opened, and the generator settings in use are put back
 *       afterwards.</li>
 *   <li>Faces are written once into a display list; plants are crossed sprites; grass, leaves and water get the usual
 *       tints. If anything goes wrong the painted glen ({@link MarshintinePanorama}) is shown instead.</li>
 * </ul>
 */
public final class MarshintinePanoramaWorld {
    public static final int RADIUS_CHUNKS = 6, SPAN = (RADIUS_CHUNKS * 2 + 1) * 16;
    public static final long SHOWCASE_SEED = 20261220L;

    InfiniteChunkWorld world;
    int cx, cz, eyeY, list, faces;
    boolean failed;
    String source = "";

    /** Picks a showcase spot near the origin: dry ground in the middle, water and high ground nearby (pure). */
    static int[] pickSite(long seed, MarshintineWorldgenSettings s) {
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int[] best = {0, 0}; double bestScore = -1e9;
        for (int r = 0; r <= 1600; r += 64) for (int a = 0; a < 360; a += 30) {
            int x = (int) (Math.cos(Math.toRadians(a)) * r), z = (int) (Math.sin(Math.toRadians(a)) * r);
            MarshintineTerrainGen.column(seed, x, z, s, ci);
            if (ci.ocean || ci.surface < InfiniteChunkWorld.SEA_LEVEL + 2 || ci.surface > InfiniteChunkWorld.SEA_LEVEL + 50) continue;
            int water = 0, lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            for (int k = 0; k < 12; k++) {
                double ang = k * Math.PI / 6;
                for (int d : new int[]{40, 80}) {
                    MarshintineTerrainGen.column(seed, x + (int) (Math.cos(ang) * d), z + (int) (Math.sin(ang) * d), s, ci);
                    if (ci.ocean || ci.surface <= InfiniteChunkWorld.SEA_LEVEL) water++;
                    lo = Math.min(lo, ci.surface); hi = Math.max(hi, ci.surface);
                }
            }
            double score = Math.min(hi - lo, 90) + (water > 0 && water < 12 ? 40 : 0) - (water >= 12 ? 60 : 0) - r / 200.0;
            if (score > bestScore) { bestScore = score; best = new int[]{x, z}; }
        }
        return best;
    }

    /** Generates the patch (call on the main thread, before any realm is loaded). realms may be empty. */
    public void build(List<BetaMenuSystem.RealmEntry> realms) {
        MarshintineWorldgenSettings before = MarshintineTerrainGen.active;
        try {
            long seed = SHOWCASE_SEED; int genVersion = MarshintineWorld114.GEN_VERSION; double sx = Double.NaN, sz = Double.NaN;
            if (realms != null) for (BetaMenuSystem.RealmEntry r : realms) {
                if (r.isLegacy()) continue;
                MarshintinePlayerData.World w = MarshintinePlayerData.readWorld(MarshintineRealmStorage.getRealmFolder(r.name, r.numericSeed));
                if (w == null) continue;
                seed = r.numericSeed; genVersion = w.genVersion; sx = w.spawnX; sz = w.spawnZ; source = r.name;
                break;
            }
            RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), InfiniteChunkWorld.SEA_LEVEL, 1.0, true, seed);
            world = new InfiniteChunkWorld(); world.init(lp);
            world.settings().genVersion = genVersion;
            MarshintineTerrainGen.active = world.settings();
            int[] site = Double.isNaN(sx) ? pickSite(seed, world.settings()) : new int[]{(int) Math.floor(sx), (int) Math.floor(sz)};
            if (source.isEmpty()) source = "showcase seed " + seed;
            cx = Math.floorDiv(site[0], 16); cz = Math.floorDiv(site[1], 16);
            for (int x = -RADIUS_CHUNKS; x <= RADIUS_CHUNKS; x++) for (int z = -RADIUS_CHUNKS; z <= RADIUS_CHUNKS; z++) world.getOrCreateChunk(cx + x, cz + z);
            int top = world.highestBlockIfLoaded(cx * 16 + 8, cz * 16 + 8);
            eyeY = Math.max(InfiniteChunkWorld.SEA_LEVEL, top) + 22;
            // v0.1.17 follow-up: a spawn on a hillside put the camera inside the slope as it turned; rise clear of
            // everything within 30 blocks so the turn always looks out over the land
            int near = 0;
            for (int dx = -30; dx <= 30; dx += 2) for (int dz = -30; dz <= 30; dz += 2)
                if (dx * dx + dz * dz <= 900) near = Math.max(near, world.highestBlockIfLoaded(cx * 16 + 8 + dx, cz * 16 + 8 + dz));
            eyeY = Math.min(InfiniteChunkWorld.MAX_Y - 8, Math.max(eyeY, near + 7));
        } catch (RuntimeException e) {
            failed = true; world = null;
            System.err.println("[PANORAMA] could not build the world panorama: " + e);
        } finally {
            MarshintineTerrainGen.active = before;
        }
    }

    public boolean ready() { return !failed && (list != 0 || world != null); }

    static boolean see(int id) { return id == 0 || id == 6 || MarshintineAtlasMap.isCutoutTile(id) || id == 5 || id == 97; }

    /** Counts (draw = false) or emits the visible faces. Pure apart from GL when draw is true. */
    int emit(boolean draw) {
        if (world == null) return 0;
        int n = 0, x0 = (cx - RADIUS_CHUNKS) * 16, z0 = (cz - RADIUS_CHUNKS) * 16;
        int[][] dirs = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int x = x0; x < x0 + SPAN; x++) for (int z = z0; z < z0 + SPAN; z++) {
            int top = world.highestBlockIfLoaded(x, z);
            if (top == Integer.MIN_VALUE) continue;
            int bottom = Math.max(InfiniteChunkWorld.MIN_Y, Math.min(top, InfiniteChunkWorld.SEA_LEVEL) - 6);
            for (int y = bottom; y <= top + 1 && y < InfiniteChunkWorld.MAX_Y; y++) {
                int id = world.getBlockIfLoaded(x, y, z) & 0xFF;
                if (id == 0) continue;
                if (MarshintineAtlasMap.isCrossSprite(id)) { n += 2; if (draw) cross(x, y, z, id); continue; }
                for (int d = 0; d < 6; d++) {
                    int nx = x + dirs[d][0], ny = y + dirs[d][1], nz = z + dirs[d][2];
                    if (nx < x0 || nz < z0 || nx >= x0 + SPAN || nz >= z0 + SPAN) { if (d != 0) continue; }
                    int nb = ny < InfiniteChunkWorld.MIN_Y || ny >= InfiniteChunkWorld.MAX_Y ? 0 : world.getBlockIfLoaded(nx, ny, nz) & 0xFF;
                    if (id == 6 ? !(d == 0 && nb == 0) : !see(nb) || nb == id) continue;
                    n++;
                    if (draw) face(x, y, z, d, id);
                }
            }
        }
        return n;
    }

    static float[] tint(int id, int face) {
        if (id == 1 && face == 0) return new float[]{0.56f, 0.80f, 0.40f};
        if (id == 5 || id == 97) return new float[]{0.42f, 0.70f, 0.32f};
        if (id == 6) return new float[]{0.30f, 0.52f, 0.86f};
        return new float[]{1f, 1f, 1f};
    }

    static void uv(int id, int faceKind, float[] out) {
        int[] t = MarshintineAtlasMap.terrainTile(id, faceKind);
        out[0] = t[0] / 16f; out[1] = MarshintineAtlasMap.tv(t[1]); out[2] = out[0] + 1f / 16f; out[3] = out[1] + MarshintineAtlasMap.ROW_V;
    }

    static void face(int x, int y, int z, int d, int id) {
        int fk = d == 0 ? 0 : d == 1 ? 2 : 1;
        float[] t = new float[4]; uv(id, fk, t);
        float shade = d == 0 ? 1f : d == 1 ? 0.5f : d == 2 || d == 3 ? 0.80f : 0.68f;
        float[] c = tint(id, fk);
        glColor4f(c[0] * shade, c[1] * shade, c[2] * shade, id == 6 ? 0.78f : 1f);
        float x0 = x, x1 = x + 1, y0 = y, y1 = id == 6 ? y + 0.88f : y + 1, z0 = z, z1 = z + 1;
        switch (d) {
            case 0 -> { glTexCoord2f(t[0], t[1]); glVertex3f(x0, y1, z0); glTexCoord2f(t[0], t[3]); glVertex3f(x0, y1, z1); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y1, z1); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y1, z0); }
            case 1 -> { glTexCoord2f(t[0], t[1]); glVertex3f(x0, y0, z0); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y0, z0); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y0, z1); glTexCoord2f(t[0], t[3]); glVertex3f(x0, y0, z1); }
            case 2 -> { glTexCoord2f(t[0], t[3]); glVertex3f(x1, y0, z0); glTexCoord2f(t[0], t[1]); glVertex3f(x1, y1, z0); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y1, z1); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y0, z1); }
            case 3 -> { glTexCoord2f(t[2], t[3]); glVertex3f(x0, y0, z0); glTexCoord2f(t[0], t[3]); glVertex3f(x0, y0, z1); glTexCoord2f(t[0], t[1]); glVertex3f(x0, y1, z1); glTexCoord2f(t[2], t[1]); glVertex3f(x0, y1, z0); }
            case 4 -> { glTexCoord2f(t[0], t[3]); glVertex3f(x0, y0, z1); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y0, z1); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y1, z1); glTexCoord2f(t[0], t[1]); glVertex3f(x0, y1, z1); }
            default -> { glTexCoord2f(t[2], t[3]); glVertex3f(x0, y0, z0); glTexCoord2f(t[2], t[1]); glVertex3f(x0, y1, z0); glTexCoord2f(t[0], t[1]); glVertex3f(x1, y1, z0); glTexCoord2f(t[0], t[3]); glVertex3f(x1, y0, z0); }
        }
    }

    static void cross(int x, int y, int z, int id) {
        float[] t = new float[4]; uv(id, 1, t);
        glColor4f(0.9f, 0.9f, 0.9f, 1f);
        float a = 0.15f, b = 0.85f;
        glTexCoord2f(t[0], t[3]); glVertex3f(x + a, y, z + a); glTexCoord2f(t[2], t[3]); glVertex3f(x + b, y, z + b); glTexCoord2f(t[2], t[1]); glVertex3f(x + b, y + 1, z + b); glTexCoord2f(t[0], t[1]); glVertex3f(x + a, y + 1, z + a);
        glTexCoord2f(t[0], t[3]); glVertex3f(x + a, y, z + b); glTexCoord2f(t[2], t[3]); glVertex3f(x + b, y, z + a); glTexCoord2f(t[2], t[1]); glVertex3f(x + b, y + 1, z + a); glTexCoord2f(t[0], t[1]); glVertex3f(x + a, y + 1, z + b);
    }

    /** Draws the patch with the current projection and a camera turned by angle (degrees) round its middle. */
    void draw(int terrainTex, float angle) {
        if (!ready() || terrainTex == 0) return;
        if (list == 0) {
            list = glGenLists(1);
            glNewList(list, GL_COMPILE);
            glBegin(GL_QUADS); faces = emit(true); glEnd();
            glEndList();
            world = keepWorld ? world : null;   // the blocks are in the list now
        }
        glMatrixMode(GL_MODELVIEW); glPushMatrix(); glLoadIdentity();
        glRotatef(12f, 1, 0, 0);
        glRotatef(angle, 0, 1, 0);
        glTranslatef(-(cx * 16 + 8f), -eyeY, -(cz * 16 + 8f));
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTex);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.4f);
        glDisable(GL_CULL_FACE);
        glCallList(list);
        glDisable(GL_ALPHA_TEST); glDisable(GL_TEXTURE_2D);
        glPopMatrix();
    }

    /** Tests keep the world after drawing. */
    boolean keepWorld;
}
