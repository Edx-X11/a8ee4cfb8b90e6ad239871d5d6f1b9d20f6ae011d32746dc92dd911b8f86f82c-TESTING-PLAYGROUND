package xyz.etworks.marshintine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.165 chests in the round. A chest is a model now: an oak body with an inset lid, iron corner plates and a latch,
 * its front turned to whoever placed it. Its lid swings open on its hinge while its screen is up and falls shut after.
 * Two chests side by side facing the same way join into one double chest: one long body, one long lid, and the two
 * chests' slots shown together (the second as a panel above the first).
 *
 * <p>State bits: 0..1 the way the front looks (0 N, 1 E, 2 S, 3 W), bit 2 joined, bit 3 which half (0: its partner lies
 * to the front's right, 1: to its left), bits 4..5 its tier (v0.1.166: 0 oak, 1 iron-bound, 2 rose-gold, 3 heartsteel;
 * each tier adds 27 slots, kept as extra records "key#1", "key#2", "key#3").</p>
 */
public final class MarshintineChests {
    private MarshintineChests() { }

    public static final int CHEST = 14, JOINED = 4, HALF = 8;
    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    public static boolean isChest(int id) { return (id & 0xFF) == CHEST; }

    // ------------------------------------------------------------------ v0.1.166 tiers
    public static final int TIER_SHIFT = 4, BAND_COBALT = 769, BAND_ROSE_GOLD = 770, BAND_HEARTSTEEL = 771;
    public static final String[] TIER_NAMES = {"", "IRON-BOUND ", "ROSE-GOLD ", "HEARTSTEEL "};
    public static int tier(int meta) { return meta >> TIER_SHIFT & 3; }
    public static int withTier(int meta, int t) { return (meta & ~(3 << TIER_SHIFT)) | (t & 3) << TIER_SHIFT; }
    /** 27-slot records a chest of a tier holds (1 to 4). */
    public static int pages(int meta) { return tier(meta) + 1; }
    public static String pageKey(String base, int page) { return page == 0 ? base : base + "#" + page; }
    public static boolean isBand(int id) { return id >= BAND_COBALT && id <= BAND_HEARTSTEEL; }
    /** The tier a band raises a chest to (from the tier below). */
    public static int bandTier(int id) { return id - BAND_COBALT + 1; }
    public static String title(int meta, boolean large) { return (large ? "LARGE " : "") + TIER_NAMES[tier(meta)] + "CHEST"; }
    /** The bands a broken chest of a tier gives back (its upgrades, cheapest first). */
    public static int[] refund(int meta) { int t = tier(meta); int[] out = new int[t]; for (int i = 0; i < t; i++) out[i] = BAND_COBALT + i; return out; }

    /**
     * A band used on a chest: raises it (and its other half) one tier, from the tier just below. Returns the bands it
     * takes (1, or 2 for a double chest), 0 when the chest is not the tier below, -1 when a double chest needs a second band.
     */
    public static int upgrade(Cells w, int x, int y, int z, int band, int bandsHeld) {
        int m = w.meta(x, y, z), t = bandTier(band);
        if (!isChest(w.id(x, y, z)) || tier(m) != t - 1) return 0;
        int[] p = partner(w, x, y, z);
        if (p != null && bandsHeld < 2) return -1;
        w.setMeta(x, y, z, withTier(m, t));
        if (p != null) w.setMeta(p[0], p[1], p[2], withTier(w.meta(p[0], p[1], p[2]), t));
        return p != null ? 2 : 1;
    }

    /** Every 27-slot record a chest's screen shows, in order: the left half's pages, then the right half's. */
    public static java.util.List<String> view(Cells w, int x, int y, int z, java.util.function.Function<int[], String> keyOf) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int m = w.meta(x, y, z);
        int[] p = partner(w, x, y, z), first = new int[]{x, y, z}, second = p;
        if (p != null && (m & HALF) != 0) { first = p; second = new int[]{x, y, z}; }   // the half whose partner lies to its right comes first
        for (int[] c : second == null ? new int[][]{first} : new int[][]{first, second}) {
            String base = keyOf.apply(c);
            for (int i = 0; i < pages(w.meta(c[0], c[1], c[2])); i++) out.add(pageKey(base, i));
        }
        return out;
    }

    /** Crafting: eight ingots round a plank make a band (cobalt, rose gold, heartsteel). */
    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3 || p[4] != 10) return null;
        int ing = p[0];
        for (int i = 0; i < 9; i++) if (i != 4 && p[i] != ing) return null;
        if (ing == 85) return new int[]{BAND_COBALT, 1};
        if (ing == 87) return new int[]{BAND_ROSE_GOLD, 1};
        if (ing == MarshintineHeartsteel.HEARTSTEEL) return new int[]{BAND_HEARTSTEEL, 1};
        return null;
    }

    /** The bands' pictures: a hooped strap of metal with rivets. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        int base, hi, lo;
        switch (id) {
            case BAND_COBALT -> { base = 0xFF7A8EA8; hi = 0xFFC4D2E4; lo = 0xFF465468; }
            case BAND_ROSE_GOLD -> { base = 0xFFE0A07A; hi = 0xFFFFD8B8; lo = 0xFF9A5E44; }
            default -> { base = 0xFFA8323A; hi = 0xFFE47078; lo = 0xFF5E1418; }
        }
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = (y - 7.5) * 1.35, r = Math.sqrt(dx * dx + dy * dy);
            if (r > 7.2 || r < 4.4) continue;
            t[y * 16 + x] = r > 6.5 ? lo : (dy < -1 && r < 5.4) ? hi : base;
        }
        for (int[] rv : new int[][]{{2, 7}, {13, 7}, {7, 2}, {8, 13}}) t[rv[1] * 16 + rv[0]] = hi;
        return t;
    }

    /** Edging and latch colours for a tier: dark oak, cobalt iron, rose gold, heartsteel. */
    static float[] edgeColour(int meta) {
        return switch (tier(meta)) { case 1 -> new float[]{0.56f, 0.62f, 0.70f}; case 2 -> new float[]{1.18f, 0.74f, 0.66f}; case 3 -> new float[]{0.66f, 0.18f, 0.22f}; default -> EDGE; };
    }
    static float[] boardColour(int meta) { return tier(meta) == 3 ? new float[]{0.62f, 0.42f, 0.34f} : OAK; }
    public static int facing(int meta) { return meta & 3; }
    public static boolean joined(int meta) { return (meta & JOINED) != 0; }
    /** The direction (0 N, 1 E, 2 S, 3 W) of a front's right, as you look at the chest. */
    public static int rightOf(int f) { return (f + 3) & 3; }
    /** Where a joined chest's partner lies. */
    public static int partnerDir(int meta) { return (meta & HALF) == 0 ? rightOf(facing(meta)) : (rightOf(facing(meta)) + 2) & 3; }

    /** The world a chest sees: ids and states, and setting a state. */
    public interface Cells { int id(int x, int y, int z); int meta(int x, int y, int z); void setMeta(int x, int y, int z, int meta); }

    /**
     * The state for a chest placed here facing the player (its front turned to them), joining an unpaired chest
     * beside it that faces the same way; the partner's state is set to match.
     */
    public static int place(Cells w, int x, int y, int z, double yaw) {
        int f = (MarshintineBlockStates.facingFromYaw(yaw) + 2) & 3;
        int right = rightOf(f), left = (right + 2) & 3;
        for (int side = 0; side < 2; side++) {
            int d = side == 0 ? right : left;
            int nx = x + DX[d], nz = z + DZ[d];
            if (!isChest(w.id(nx, y, nz))) continue;
            int nm = w.meta(nx, y, nz);
            if (facing(nm) != f || joined(nm) || tier(nm) != 0) continue;   // a new chest is oak: it joins only an oak chest
            // this one's partner is at d: if d is the right, this is the half whose partner lies right (bit 3 clear)
            int me = f | JOINED | (d == right ? 0 : HALF);
            w.setMeta(nx, y, nz, f | JOINED | (d == right ? HALF : 0));
            return me;
        }
        return f;
    }

    /** A chest was broken: its partner becomes a single chest again. */
    public static void broken(Cells w, int x, int y, int z, int meta) {
        if (!joined(meta)) return;
        int d = partnerDir(meta), nx = x + DX[d], nz = z + DZ[d];
        if (isChest(w.id(nx, y, nz))) w.setMeta(nx, y, nz, facing(w.meta(nx, y, nz)));
    }

    /** The partner of a joined chest ({x, y, z}), or null. */
    public static int[] partner(Cells w, int x, int y, int z) {
        int m = w.meta(x, y, z);
        if (!isChest(w.id(x, y, z)) || !joined(m)) return null;
        int d = partnerDir(m), nx = x + DX[d], nz = z + DZ[d];
        if (!isChest(w.id(nx, y, nz)) || !joined(w.meta(nx, y, nz)) || facing(w.meta(nx, y, nz)) != facing(m)) return null;
        return new int[]{nx, y, nz};
    }

    // ------------------------------------------------------------------ the lid

    /** How far each open lid is raised (0 shut .. 1 open), by place. */
    static final Map<Long, float[]> LIDS = new ConcurrentHashMap<>();
    /** Lids held open whatever the screen (the showcase's open chests). */
    public static final java.util.Set<Long> HELD_OPEN = ConcurrentHashMap.newKeySet();
    public static void holdOpen(int x, int y, int z) { HELD_OPEN.add(key(x, y, z)); LIDS.putIfAbsent(key(x, y, z), new float[]{1f}); }
    static long key(int x, int y, int z) { return ((long) x & 0x1FFFFFFL) << 39 | ((long) z & 0x1FFFFFFL) << 14 | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFFL); }   /* v0.1.175: 14 bits of Y (the 12 wrapped outside -2048..2047) */
    static int kx(long k) { return (int) (k >> 39); }
    static int kz(long k) { return (int) ((k << 25) >> 39); }
    static int ky(long k) { return (int) (k & 0x3FFF) + InfiniteChunkWorld.MIN_Y; }

    /** True while a chest's lid is up (the mesher leaves the lid out; it is drawn each frame instead). */
    public static boolean lidUp(int x, int y, int z) { return LIDS.containsKey(key(x, y, z)); }

    /** Raises the lids of the chest (and its partner) whose screen is open and lowers the rest; asks for a redraw when one starts or stops moving. */
    public static void tick(Cells w, InfiniteChunkWorld world, int[] open, float dt) {
        int[] partner = open == null ? null : partner(w, open[0], open[1], open[2]);
        if (open != null) { LIDS.computeIfAbsent(key(open[0], open[1], open[2]), k -> { remesh(world, open[0], open[2]); SoundEngine.playChest(true); return new float[]{0f}; }); }
        if (partner != null) LIDS.computeIfAbsent(key(partner[0], partner[1], partner[2]), k -> { remesh(world, partner[0], partner[2]); return new float[]{0f}; });
        boolean shut = false;
        for (var it = LIDS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            long k = e.getKey(); int x = kx(k), y = ky(k), z = kz(k);
            boolean up = HELD_OPEN.contains(k) || (open != null && x == open[0] && y == open[1] && z == open[2]) || (partner != null && x == partner[0] && y == partner[1] && z == partner[2]);
            float[] a = e.getValue();
            a[0] = up ? Math.min(1f, a[0] + dt * 4f) : a[0] - dt * 3.2f;
            if (!isChest(w.id(x, y, z)) || a[0] <= 0f) { it.remove(); remesh(world, x, z); if (a[0] <= 0f && isChest(w.id(x, y, z)) && !shut) { shut = true; SoundEngine.playChest(false); } }   /* one thud for a double chest's two lids */
        }
    }
    static void remesh(InfiniteChunkWorld w, int x, int z) { if (w != null) MarshintineMasonryPlay.remesh(w, x, z); }

    /** The lid box (in 16ths, front on the south side) for a chest's state: an inset lid, full width on a joined side. */
    public static float[] lidBox(int meta) {
        float[] b = body(meta);
        return new float[]{b[0], 10, b[2], b[3], 14, b[5]};
    }
    static final float[] OAK = {0.86f, 0.68f, 0.48f}, EDGE = {0.50f, 0.36f, 0.24f}, INSIDE = {0.34f, 0.26f, 0.19f}, IRON = {0.50f, 0.50f, 0.54f};
    static float[] part(float x0, float y0, float z0, float x1, float y1, float z1, float[] c, boolean iron) { return new float[]{x0, y0, z0, x1, y1, z1, c[0], c[1], c[2], iron ? 1 : 0}; }

    /**
     * The body's parts (16ths, front south): {x0, y0, z0, x1, y1, z1, r, g, b, iron}. A hollow box with walls a board
     * thick and a floor, its inside in shade; darker edging up the corners and round the rim. On a joined side the wall,
     * corner edging and rim end stop at the block's edge, so the halves read as one chest.
     */
    public static java.util.List<float[]> bodyParts(int meta) {
        float[] b = body(meta);
        float[] OAK = boardColour(meta), EDGE = edgeColour(meta); boolean metal = tier(meta) > 0;
        float x0 = b[0], x1 = b[3], z0 = b[2], z1 = b[5], top = b[4];
        boolean openL = joined(meta) && (meta & HALF) != 0, openR = joined(meta) && (meta & HALF) == 0;   // the model's -x / +x side meets the other half
        java.util.List<float[]> out = new java.util.ArrayList<>();
        out.add(part(x0, 0, z0, x1, 1, z1, OAK, false));                         // the bottom boards
        out.add(part(x0, 1, z0, x1, top, z0 + 1, OAK, false));                   // the back wall
        out.add(part(x0, 1, z1 - 1, x1, top, z1, OAK, false));                   // the front wall
        if (!openL) out.add(part(x0, 1, z0 + 1, x0 + 1, top, z1 - 1, OAK, false));   // the side walls
        if (!openR) out.add(part(x1 - 1, 1, z0 + 1, x1, top, z1 - 1, OAK, false));
        float ix0 = openL ? x0 : x0 + 1, ix1 = openR ? x1 : x1 - 1;
        out.add(part(ix0, 1, z0 + 1, ix1, 1.05f, z1 - 1, INSIDE, false));        // the floor inside, in shade
        out.add(part(ix0, 1.05f, z0 + 1, ix1, top - 0.02f, z0 + 1.04f, INSIDE, false));   // linings, so the walls' inner faces lie in shade
        out.add(part(ix0, 1.05f, z1 - 1.04f, ix1, top - 0.02f, z1 - 1, INSIDE, false));
        if (!openL) out.add(part(x0 + 1, 1.05f, z0 + 1.04f, x0 + 1.04f, top - 0.02f, z1 - 1.04f, INSIDE, false));
        if (!openR) out.add(part(x1 - 1.04f, 1.05f, z0 + 1.04f, x1 - 1, top - 0.02f, z1 - 1.04f, INSIDE, false));
        float e = 0.12f;   // edging stands proud of the boards
        for (float zz : new float[]{z0, z1}) {
            if (!openL) out.add(part(x0 - e, 0, zz == z0 ? z0 - e : z1 - 1.2f, x0 + 1.2f, top, zz == z0 ? z0 + 1.2f : z1 + e, EDGE, metal));
            if (!openR) out.add(part(x1 - 1.2f, 0, zz == z0 ? z0 - e : z1 - 1.2f, x1 + e, top, zz == z0 ? z0 + 1.2f : z1 + e, EDGE, metal));
        }
        out.add(part(x0 + (openL ? 0 : 1.2f), top - 1, z1 - 0.02f, x1 - (openR ? 0 : 1.2f), top, z1 + e, EDGE, metal));   // the rim along the front
        out.add(part(x0 + (openL ? 0 : 1.2f), 0, z1 - 0.02f, x1 - (openR ? 0 : 1.2f), 1, z1 + e, EDGE, metal));            // and the plinth
        return out;
    }

    /** The lid's parts (16ths, front south, closed): the boards, a dark edge round them, and the latch. */
    public static java.util.List<float[]> lidParts(int meta) {
        float[] lb = lidBox(meta), lt = latch(meta);
        boolean openL = joined(meta) && (meta & HALF) != 0, openR = joined(meta) && (meta & HALF) == 0;
        float[] OAK = boardColour(meta), EDGE = edgeColour(meta); boolean metal = tier(meta) > 0;
        java.util.List<float[]> out = new java.util.ArrayList<>();
        out.add(part(lb[0], lb[1], lb[2], lb[3], lb[4], lb[5], OAK, false));
        float e = 0.12f;
        out.add(part(lb[0] + (openL ? 0 : -e), lb[1], lb[5] - 1, lb[3] + (openR ? 0 : e), lb[1] + 1, lb[5] + e, EDGE, metal));   // the lid's front lip
        if (!openL) out.add(part(lb[0] - e, lb[1], lb[2], lb[0] + 1, lb[1] + 1, lb[5] - 1, EDGE, metal));
        if (!openR) out.add(part(lb[3] - 1, lb[1], lb[2], lb[3] + e, lb[1] + 1, lb[5] - 1, EDGE, metal));
        out.add(part(lt[0], lt[1], lt[2], lt[3], lt[4], lt[5], metal ? EDGE : IRON, true));
        return out;
    }

    /** The latch (16ths, front south): in the middle of a single chest, or half of it at each joined half's shared edge. */
    public static float[] latch(int meta) {
        if (!joined(meta)) return new float[]{7, 7.5f, 15, 9, 11, 16};
        return (meta & HALF) == 0 ? new float[]{15, 7.5f, 15, 16, 11, 16} : new float[]{0, 7.5f, 15, 1, 11, 16};
    }
    /** The body box (16ths, front south) for a state: 1..15 across, or out to the edge on the side its partner is. */
    public static float[] body(int meta) {
        float x0 = 1, x1 = 15;
        if (joined(meta)) { if ((meta & HALF) == 0) x1 = 16; else x0 = 0; }   // the model's front is south: its right, as you face it, is +x
        return new float[]{x0, 0, 1, x1, 10, 15};
    }

    /** Draws every raised lid, swung up about its hinge at the back. Called in the world pass with the terrain atlas bound. */
    public static void renderLids(Cells w, int atlasTex, double px, double py, double pz, int held, float time, InfiniteChunkWorld world) {
        if (LIDS.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);   // leave the GL as it was (the screens drawn after rely on it)
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, atlasTex); glDisable(GL_CULL_FACE);
        int[] oak = MarshintineAtlasMap.terrainTile(10, 0), iron = MarshintineAtlasMap.terrainTile(25, 0);
        for (var e : LIDS.entrySet()) {
            long k = e.getKey(); int x = kx(k), y = ky(k), z = kz(k);
            int m = w.meta(x, y, z);
            float l = MarshintineEntityLight.sample(world, x + 0.5, y + 0.9, z + 0.5, px, py, pz, held, time);
            float t = e.getValue()[0], ease = 1f - (1f - t) * (1f - t);
            glPushMatrix();
            glTranslatef(x + 0.5f, y, z + 0.5f);
            glRotatef(-90f * ((facing(m) + 2) & 3), 0, 1, 0);   // turn the south-front model to its facing
            glTranslatef(-0.5f, 0, -0.5f);
            float[] lb = lidBox(m);
            float hingeY = lb[1] / 16f, hingeZ = lb[2] / 16f;   // the hinge: the lid's bottom back edge, on the body's top
            glTranslatef(0, hingeY, hingeZ); glRotatef(-88f * ease, 1, 0, 0); glTranslatef(0, -hingeY, -hingeZ);
            glBegin(GL_QUADS);
            for (float[] p : lidParts(m)) {
                int[] tile = p[9] > 0 ? iron : oak;
                box(p[0] / 16f, p[1] / 16f, p[2] / 16f, p[3] / 16f, p[4] / 16f, p[5] / 16f, tile, tile, l, p[6], p[7], p[8]);
            }
            glEnd();
            glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    static void box(float x0, float y0, float z0, float x1, float y1, float z1, int[] side, int[] top, float l, float r, float g, float b) {
        face(top, l * 1.00f, r, g, b, x0, z0, x1, z1, new float[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0});
        face(top, l * 0.50f, r, g, b, x0, z0, x1, z1, new float[]{x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1});
        face(side, l * 0.80f, r, g, b, x0, 1 - y1, x1, 1 - y0, new float[]{x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1});
        face(side, l * 0.80f, r, g, b, x0, 1 - y1, x1, 1 - y0, new float[]{x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0});
        face(side, l * 0.60f, r, g, b, z0, 1 - y1, z1, 1 - y0, new float[]{x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0});
        face(side, l * 0.60f, r, g, b, z0, 1 - y1, z1, 1 - y0, new float[]{x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1});
    }
    /** One quad with the part (a0, b0)..(a1, b1) of a tile (0..1 within the tile). */
    static void face(int[] t, float shade, float r, float g, float b, float a0, float b0, float a1, float b1, float[] p) {
        float[] ua = MarshintineMeshBuilder.inTile(a0, a1), vb = MarshintineMeshBuilder.inTile(b0, b1);
        float u0 = (t[0] + ua[0]) / 16f, u1 = (t[0] + ua[1]) / 16f;
        float v0 = MarshintineAtlasMap.tv(t[1]) + vb[0] * MarshintineAtlasMap.ROW_V, v1 = MarshintineAtlasMap.tv(t[1]) + vb[1] * MarshintineAtlasMap.ROW_V;
        glColor3f(Math.min(1f, shade * r), Math.min(1f, shade * g), Math.min(1f, shade * b));
        glTexCoord2f(u0, v0); glVertex3f(p[0], p[1], p[2]);
        glTexCoord2f(u0, v1); glVertex3f(p[3], p[4], p[5]);
        glTexCoord2f(u1, v1); glVertex3f(p[6], p[7], p[8]);
        glTexCoord2f(u1, v0); glVertex3f(p[9], p[10], p[11]);
    }
}
