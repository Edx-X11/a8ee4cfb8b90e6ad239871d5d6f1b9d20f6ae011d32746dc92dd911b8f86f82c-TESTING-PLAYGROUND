package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * Alpha v0.1.53: the Void Strands. Here and there in the Hollow a twisted double helix runs from high above the isles
 * down past them into the dark below: two dark strands winding round each other, bound by glowing rungs, wobbling
 * and breathing as they go (nothing in the Hollow is quite straight). Down the middle of each hang three stone fonts
 * of still water, each spilling over its lip in a thin fall into the one below.
 *
 * Written from scratch. Pure: every block comes from the realm seed and the world position, so any chunk can be made
 * on its own. New realms only ({@link #GEN_VERSION}).
 */
public final class MarshintineHollowHelix {
    private MarshintineHollowHelix() {}

    public static final int GEN_VERSION = 130;
    /** From the Hollow's floor to the top of the world (v0.1.53, as the Hollow now spans -900 to 2043). */
    public static final int CELL = 288, Y0 = MarshintineOldKeeps.HOLLOW_FLOOR, Y1 = MarshintineOldKeeps.HOLLOW_CEIL;
    /** How far from its axis a helix can reach, wobble included. */
    public static final int REACH = 26;
    static final int STONE_HOST = MarshintineOldKeeps.STONE_HOST, WATER = MarshintineGameApp.WATER, CRYSTAL_LAMP = MarshintineGameApp.CRYSTAL_LAMP;
    static final int FONT_R = 4, CATCH_R = 6, FONTS = 3;
    /** The strands' glowing bands: luminous bone, bright as a crystal lamp (stone-host state 52, terrain tile 106). */
    public static final int S_STRANDLIGHT = 52, T_STRANDLIGHT = 106;

    /** A helix: axis (x, z), and the phases that make each one twist and wobble its own way. */
    public record Helix(int x, int z, double[] ph, int[] fontY, double[] spoutAng) {}

    static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }
    static boolean active() { return on(MarshintineTerrainGen.active); }

    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }

    /** The helix in cell (gx, gz), or null. */
    public static Helix of(long seed, int gx, int gz) {
        if (!active()) return null;
        long h = hash(seed, gx, gz, 0x4E11C5L);
        if (Math.floorMod(h, 100L) >= 45) return null;
        int x = gx * CELL + 40 + (int) Math.floorMod(h >>> 8, (long) (CELL - 80)), z = gz * CELL + 40 + (int) Math.floorMod(h >>> 24, (long) (CELL - 80));
        if (Math.hypot(x, z) < 220) return null;                                                     // keep the home island's sky clear
        if (MarshintineCapital.near(seed, x, z, REACH + 20)) return null;
        if (MarshintineHollowCathedral.near(seed, x, z, REACH + 20)) return null;
        for (int k = 0; k < 13; k++) {                                                                 // never through an isle
            double a = k * Math.PI * 2 / 12, r = k == 12 ? 0 : REACH - 4;
            if (MarshintineHollowBiomes.column(seed, (int) Math.round(x + Math.cos(a) * r), (int) Math.round(z + Math.sin(a) * r)) != null) return null;
        }
        MarshintineHollowSpheres.Sphere sp = MarshintineHollowSpheres.near(seed, x, z);
        if (sp != null && Math.hypot(sp.x() - x, sp.z() - z) < sp.r() + REACH + 6) return null;
        java.util.Random r = new java.util.Random(h);
        double[] ph = new double[8];
        for (int i = 0; i < ph.length; i++) ph[i] = r.nextDouble() * Math.PI * 2;
        int[] fy = new int[FONTS]; double[] sa = new double[FONTS];
        int top = 150 + r.nextInt(40);
        for (int i = 0; i < FONTS; i++) { fy[i] = top - i * (32 + r.nextInt(14)); sa[i] = r.nextDouble() * Math.PI * 2; }
        return new Helix(x, z, ph, fy, sa);
    }

    /** Every helix whose reach could touch the block column (x, z). */
    static List<Helix> around(long seed, int x, int z) {
        List<Helix> out = new ArrayList<>(1);
        int gx = Math.floorDiv(x, CELL), gz = Math.floorDiv(z, CELL);
        for (int i = gx - 1; i <= gx + 1; i++) for (int j = gz - 1; j <= gz + 1; j++) {
            Helix hx = of(seed, i, j);
            if (hx != null && Math.abs(hx.x() - x) < REACH + 16 && Math.abs(hx.z() - z) < REACH + 16) out.add(hx);
        }
        return out;
    }

    /** The nearest helix to (x, z) within a few cells, or null (for sounds, the showcase and tests). */
    public static Helix nearest(long seed, double x, double z, int cells) {
        Helix best = null; double bd = Double.MAX_VALUE;
        int gx = Math.floorDiv((int) Math.floor(x), CELL), gz = Math.floorDiv((int) Math.floor(z), CELL);
        for (int i = gx - cells; i <= gx + cells; i++) for (int j = gz - cells; j <= gz + cells; j++) {
            Helix hx = of(seed, i, j);
            if (hx == null) continue;
            double d = Math.hypot(hx.x() - x, hx.z() - z);
            if (d < bd) { bd = d; best = hx; }
        }
        return best;
    }

    // ---- shape -----------------------------------------------------------------------------------------------------

    /** The axis at height y: it wanders a few blocks as it goes (the distortion). */
    public static double axisX(Helix h, double y) { return h.x() + 0.5 + 4.5 * Math.sin(y * 0.031 + h.ph()[0]) + 2.0 * Math.sin(y * 0.083 + h.ph()[1]); }
    public static double axisZ(Helix h, double y) { return h.z() + 0.5 + 4.5 * Math.cos(y * 0.027 + h.ph()[2]) + 2.0 * Math.cos(y * 0.071 + h.ph()[3]); }
    /** How far the strands sit from the axis: they breathe in and out. */
    static double radius(Helix h, double y) { return 8.0 + 2.5 * Math.sin(y * 0.045 + h.ph()[4]); }
    /** The twist: about a turn every 48 blocks, hurrying and slowing as it goes. */
    static double angle(Helix h, double y) { return h.ph()[5] + y * (Math.PI * 2 / 48) + 1.1 * Math.sin(y * 0.019 + h.ph()[6]); }

    /** Strand s (0 or 1) at height y, as {x, z}. */
    public static double[] strand(Helix h, double y, int s) {
        double a = angle(h, y) + s * Math.PI, r = radius(h, y);
        return new double[]{axisX(h, y) + Math.cos(a) * r, axisZ(h, y) + Math.sin(a) * r};
    }

    static final double STRAND_R = 1.65, RUNG_R = 0.62;
    /** Lights only where people go: around the isles. Above and below, the strands run on unlit (a chunk mesh can hold only so many lights). */
    public static final int LIT0 = -200, LIT1 = 400;
    static boolean lit(int y) { return y >= LIT0 && y <= LIT1; }
    static final int RUNG_STEP = 5;

    /** Some rungs are gone (broken long ago), and the odd stretch of strand with them. */
    static boolean rungBroken(long seed, Helix h, int y) { return Math.floorMod(hash(seed, h.x() * 31L + y, h.z(), 0x4E12L), 100L) < 14; }

    /** The rung's light: a crystal lamp at its middle (in the lit stretch). */
    static boolean lampRung(int y) { return true; }   // (v0.1.53 renders: every rung needs its lamp to be seen in the dark)

    // ---- writing a chunk -------------------------------------------------------------------------------------------

    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!active()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Helix h : around(seed, x0 + 8, z0 + 8)) write(c, seed, h);
    }

    static void put(InfiniteChunkWorld.Chunk c, int x, int y, int z, int id, int meta) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, meta);
        if (id != WATER) c.setFluidLevel(lx, y, lz, 0);
    }

    static void water(InfiniteChunkWorld.Chunk c, int x, int y, int z, int level) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        c.set(lx, y, lz, (byte) WATER); c.setMeta(lx, y, lz, 0); c.setFluidLevel(lx, y, lz, level);
    }

    static void write(InfiniteChunkWorld.Chunk c, long seed, Helix h) {
        int cx0 = c.cx * 16, cz0 = c.cz * 16;
        int body = MarshintineHollowRuins.S_BONE;
        for (int y = Y0; y <= Y1; y++) {
            // the two strands: a fat, pale rope of bone; in the lit stretch a full band of strandlight every twelve
            // blocks and a single lamp-stone on its outside halfway between
            for (int s = 0; s < 2; s++) {
                double[] p = strand(h, y, s);
                if (p[0] < cx0 - 3 || p[0] > cx0 + 19 || p[1] < cz0 - 3 || p[1] > cz0 + 19) continue;
                if (gap(seed, h, y, s)) continue;
                boolean ring = lit(y) && Math.floorMod(y, 12) == 0, spot = lit(y) && Math.floorMod(y, 12) == 6;
                double ox = p[0] - axisX(h, y), oz = p[1] - axisZ(h, y), ol = Math.max(0.001, Math.hypot(ox, oz));
                int sx = (int) Math.floor(p[0] + ox / ol * 1.2), sz = (int) Math.floor(p[1] + oz / ol * 1.2);   // the outward face
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    int bx = (int) Math.floor(p[0]) + dx, bz = (int) Math.floor(p[1]) + dz;
                    double ex = bx + 0.5 - p[0], ez = bz + 0.5 - p[1];
                    if (ex * ex + ez * ez > STRAND_R * STRAND_R) continue;
                    boolean glow = ring || (spot && bx == sx && bz == sz);
                    put(c, bx, y, bz, STONE_HOST, glow ? S_STRANDLIGHT : body);
                }
            }
            // the rungs between them
            if (Math.floorMod(y, RUNG_STEP) == 0 && !rungBroken(seed, h, y)) {
                double[] a = strand(h, y, 0), b = strand(h, y, 1);
                double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
                boolean lamp = lampRung(y) && lit(y);
                for (double t = 0.12; t <= 0.88; t += 0.5 / Math.max(1, len)) {
                    double px = a[0] + (b[0] - a[0]) * t, pz = a[1] + (b[1] - a[1]) * t;
                    int bx = (int) Math.floor(px), bz = (int) Math.floor(pz);
                    if (bx < cx0 || bx > cx0 + 15 || bz < cz0 || bz > cz0 + 15) continue;
                    if (inFall(h, bx, y, bz)) continue;   // the waterfalls run through
                    boolean mid = Math.abs(t - 0.5) < 0.5 / Math.max(1, len);
                    if (lamp && mid) put(c, bx, y, bz, CRYSTAL_LAMP, 0);
                    else put(c, bx, y, bz, STONE_HOST, body);
                }
            }
        }
        // the fonts down the middle, each spilling into the next (built from the bottom up, so each fall is written last)
        for (int i = FONTS - 1; i >= 0; i--) font(c, h, i);
    }

    /** A short break in a strand now and then: a few blocks of nothing where it has snapped and the two ends hang. */
    static boolean gap(long seed, Helix h, int y, int s) {
        int seg = Math.floorDiv(y, 23);
        long k = hash(seed, h.x() * 7L + seg * 3L + s, h.z(), 0x4E13L);
        if (Math.floorMod(k, 100L) >= 18) return false;
        int at = seg * 23 + 6 + (int) Math.floorMod(k >>> 16, 10L);
        return y >= at && y < at + 2 + (int) Math.floorMod(k >>> 30, 3L);
    }

    // ---- the strandlight block ---------------------------------------------------------------------------------------

    /** Strandlight shines like a crystal lamp. */
    public static int lightAs(int meta) { return meta == S_STRANDLIGHT ? MarshintineGameApp.CRYSTAL_LAMP : 0; }

    static void paintTerrain(int[] sheet, int w, int cell) {
        int[] t = MarshintineAtlasExt.tile(T_STRANDLIGHT); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16());
    }

    /** Luminous bone: pale blue-white, brightest along two twisting grooves that run across it like the strands themselves. */
    public static int[] terrain16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, 0x4E1);
            double a = Math.sin((x + y * 0.5) * Math.PI / 8), b = Math.sin((x - y * 0.5) * Math.PI / 8 + Math.PI);
            boolean groove = Math.abs(y - 8 - a * 5) < 1.1 || Math.abs(y - 8 - b * 5) < 1.1;
            int c = MarshintineOldKeeps.shade(0xFFBFE4F2, 0.86f + g / 160f);
            if (groove) c = MarshintineOldKeeps.shade(0xFFEAFBFF, 1.0f + g / 300f);
            if (!groove && (x + y * 3) % 11 == 0) c = MarshintineOldKeeps.shade(c, 0.84f);
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static int[] cubeTile(int meta, int dir) { return meta == S_STRANDLIGHT ? MarshintineAtlasExt.tile(T_STRANDLIGHT) : null; }

    /** Mined strandlight drops a shard of gloamite (the light goes out of it). */
    public static int dropFor(int meta) { return meta == S_STRANDLIGHT ? MarshintineItemRegistry.idOf("marshintine:gloamite_shard") : 0; }

    // ---- the fonts and their falls -----------------------------------------------------------------------------------

    /** Where the fonts sit: all three one above another (so each fall lands in the next), on the axis where the first hangs. */
    static double[] fontCentre(Helix h, int i) { int y = h.fontY()[0]; return new double[]{Math.floor(axisX(h, y)) + 0.5, Math.floor(axisZ(h, y)) + 0.5}; }

    /** The column the water from font i falls down: just past the lip, on the side of its spout. */
    static int[] fallColumn(Helix h, int i) {
        double[] f = fontCentre(h, i);
        double a = h.spoutAng()[i];
        return new int[]{(int) Math.floor(f[0] + Math.cos(a) * (FONT_R + 1)), (int) Math.floor(f[1] + Math.sin(a) * (FONT_R + 1))};
    }

    static int[] spoutCell(Helix h, int i) {
        double[] f = fontCentre(h, i);
        double a = h.spoutAng()[i];
        return new int[]{(int) Math.floor(f[0] + Math.cos(a) * FONT_R), (int) Math.floor(f[1] + Math.sin(a) * FONT_R)};
    }

    /** Whether (x, y, z) is in one of the helix's falls of water (the rungs leave room for them). */
    static boolean inFall(Helix h, int x, int y, int z) {
        for (int i = 0; i + 1 < FONTS; i++) {
            int[] col = fallColumn(h, i);
            if (x == col[0] && z == col[1] && y <= h.fontY()[i] + 1 && y > h.fontY()[i + 1]) return true;
        }
        return false;
    }

    /**
     * Font i: a round stone basin of still water, rimmed in glowing voidglass. Every font but the last has a notch in
     * its rim: the water runs one block out through it and falls straight down into the next font, whose basin is
     * wide enough to catch it. The whole run is written as it would settle, so the flowing water has nothing to do.
     */
    static void font(InfiniteChunkWorld.Chunk c, Helix h, int i) {
        double[] f = fontCentre(h, i);
        int y = h.fontY()[i];
        boolean last = i == FONTS - 1, first = i == 0;
        int r = first ? FONT_R : CATCH_R;   // every font below the first catches the fall from the one above
        int[] spout = last ? null : spoutCell(h, i), col = last ? null : fallColumn(h, i);
        int body = MarshintineOldKeeps.S_HOLLOWSTONE, glass = MarshintineHollowDepths.S_VOIDGLASS;
        for (int dx = -r - 1; dx <= r + 1; dx++) for (int dz = -r - 1; dz <= r + 1; dz++) {
            int bx = (int) Math.floor(f[0]) + dx, bz = (int) Math.floor(f[1]) + dz;
            double d = Math.hypot(bx + 0.5 - f[0], bz + 0.5 - f[1]);
            if (d > r + 0.95) continue;
            boolean isSpout = spout != null && bx == spout[0] && bz == spout[1];
            if (d > r - 0.05 && !isSpout) {   // the rim, two high, glowing
                put(c, bx, y, bz, STONE_HOST, body); put(c, bx, y + 1, bz, STONE_HOST, glass);
                put(c, bx, y - 1, bz, STONE_HOST, body);
                continue;
            }
            put(c, bx, y - 1, bz, STONE_HOST, body);                     // the floor (a shallow bowl beneath)
            if (d < r * 0.5) put(c, bx, y - 2, bz, STONE_HOST, body);
            water(c, bx, y, bz, MarshintineFluidEngine.SOURCE);          // still water, one deep
            put(c, bx, y + 1, bz, 0, 0);
        }
        if (spout != null) {
            // close every other open side of the notch, so the water leaves by one way only
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = spout[0] + d[0], nz = spout[1] + d[1];
                if (nx == col[0] && nz == col[1]) continue;
                if (Math.hypot(nx + 0.5 - f[0], nz + 0.5 - f[1]) < r - 0.05) continue;   // a cell of the pool
                put(c, nx, y - 1, nz, STONE_HOST, body); put(c, nx, y, nz, STONE_HOST, body); put(c, nx, y + 1, nz, STONE_HOST, glass);
            }
            put(c, spout[0], y - 1, spout[1], STONE_HOST, body);
            water(c, spout[0], y, spout[1], MarshintineFluidEngine.SOURCE);   // the notch holds still water too
            int next = h.fontY()[i + 1];
            water(c, col[0], y, col[1], 1);                                  // over the lip...
            for (int yy = y - 1; yy > next; yy--) water(c, col[0], yy, col[1], MarshintineFluidEngine.FALLING);   // ...and down
        }
    }
}
