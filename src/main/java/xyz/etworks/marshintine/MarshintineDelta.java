package xyz.etworks.marshintine;

import java.util.Random;

import static org.lwjgl.opengl.GL11.*;
import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.72: the BurTINAIN Delta, from Māddie's original Marshintine handbook ("a foggy, swampy region full of
 * strange creatures; be cautious when traveling here"). Written from scratch.
 *
 * <p>A wide river delta lying a block or two above the sea: low grass and moss banks cut by a braid of shallow
 * channels, mud flats of peat and clay at the water's edge, reed beds along the banks, lily pads on the still water and
 * weeping willows hung with long curtains of vines. A fog lies on it day and night.</p>
 *
 * <p>In that fog drift the <b>Fog Wraiths</b>: pale hooded shapes with lantern-lit eyes and trailing, tattered robes.
 * They hunt anyone who wanders the Delta empty-handed, but, as the handbook says, they shun living plants: carry a
 * sapling, a fern, leaves or flowers in your hotbar and they keep their distance. They fade away in clear daylight.</p>
 *
 * <p>New realms only ({@link #GEN_VERSION}).</p>
 */
public final class MarshintineDelta {
    private MarshintineDelta() {}

    public static final int GEN_VERSION = 143;
    public static final int FOG_WRAITH = 30;
    static final long S_FIELD = 0x44454C31L, S_BRAID_A = 0x42524131L, S_BRAID_B = 0x42524231L, S_POOL = 0x504F4F31L, S_MUD = 0x4D554431L, S_ROLL = 0x524F4C32L;
    static final byte GRASS = 1, DIRT = 2, WATER = 6, LEAVES = 5, LOG = 4, LUSH_MOSS = 94, REEDS = 99, HEATHER = 100, BERRY_BUSH = 101,
            CLAY = (byte) 168, PEAT = (byte) 232, LILY_PAD = (byte) 230, VINES = (byte) 231, RED_TOADSTOOL = (byte) 234, BROWN_TOADSTOOL = (byte) 235, AIR = 0;
    static final int SEA = InfiniteChunkWorld.SEA_LEVEL;

    public static boolean on() { return on(MarshintineTerrainGen.active); }
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    static double field(long seed, int wx, int wz) { return noise2(seed ^ S_FIELD, wx / 1300.0, wz / 1300.0); }
    static boolean climate(double temp, double humid) { return humid > 0.15 && temp > -0.45 && temp < 0.8; }
    static final double THRESHOLD = 0.24;

    /** The Delta at this column, or null. */
    public static BiomeProvider.Biome landBiome(long seed, int wx, int wz, double temp, double humid) {
        if (climate(temp, humid) && field(seed, wx, wz) > THRESHOLD) return BiomeProvider.Biome.BURTINAIN_DELTA;
        return null;
    }

    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    /** 0 outside, rising to 1 a little way in, so the land sinks gently into the delta. */
    static double weight(long seed, int wx, int wz) {
        double n = field(seed, wx, wz);
        if (n <= THRESHOLD) return 0;
        double temp = BiomeProvider.temperature(seed, wx, wz), humid = BiomeProvider.humidity(seed, wx, wz);
        if (!climate(temp, humid)) return 0;
        return smooth((n - THRESHOLD) / 0.16) * smooth((humid - 0.15) / 0.3) * smooth((temp + 0.45) / 0.25) * smooth((0.8 - temp) / 0.25);   // wide bands: the land eases down into the delta
    }

    /** How near a braided channel this column is (0 on the channel's line, rising away from it). */
    static double braid(long seed, int wx, int wz) {
        double a = Math.abs(noise2(seed ^ S_BRAID_A, wx / 58.0, wz / 58.0));
        double b = Math.abs(noise2(seed ^ S_BRAID_B, wx / 41.0 + 13.7, wz / 41.0 - 5.1));
        return Math.min(a, b * 1.15);
    }

    /** The ground: banks a block or two above the sea, channels two deep, pools one deep. */
    public static double ground(long seed, int wx, int wz) {
        double base = SEA + 1.9 + fbm2(seed ^ S_ROLL, wx, wz, 90, 2) * 0.8;   // a block or two above the water
        double r = braid(seed, wx, wz);
        if (r < 0.11) base += (SEA - 2.2 - base) * smooth((0.11 - r) / 0.07);    // a channel, with gently sloping banks
        double pool = noise2(seed ^ S_POOL, wx / 30.0, wz / 30.0);
        if (pool > 0.5) base += (SEA - 1.2 - base) * smooth((pool - 0.5) / 0.1);   // a still pool
        return base;
    }

    public static double heights(long seed, int wx, int wz, double h, double inland) {
        if (inland <= 0.02) return h;
        double w = weight(seed, wx, wz);
        if (w <= 0) return h;
        return h + (ground(seed, wx, wz) - h) * w * Math.min(1, inland * 1.6);
    }

    /** {top, filler} for a Delta column: mud (peat and clay) under and beside the water, grass and moss banks above. */
    public static byte[] surface(long seed, int wx, int wz, int surf) {
        double mud = noise2(seed ^ S_MUD, wx / 7.0, wz / 7.0);
        if (surf < SEA) return new byte[]{mud > 0.1 ? CLAY : PEAT, PEAT};
        if (surf == SEA) return new byte[]{mud > 0.35 ? CLAY : PEAT, PEAT};                  // the mud flats at the water's edge
        return new byte[]{mud > 0.45 ? LUSH_MOSS : GRASS, DIRT};
    }

    static boolean wetBeside(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : d) { int x = lx + o[0], z = lz + o[1]; if (x >= 0 && x <= 15 && z >= 0 && z <= 15 && c.get(x, y, z) == WATER) return true; }
        return false;
    }

    /** Reeds, lily pads, willows, ferns and toadstools. True when the column is handled. */
    static boolean decor(InfiniteChunkWorld.Chunk c, BiomeProvider.Biome b, int surf, int lx, int lz, Random rng) {
        if (b != BiomeProvider.Biome.BURTINAIN_DELTA) return false;
        if (surf + 8 >= InfiniteChunkWorld.MAX_Y) return true;
        byte ground = c.get(lx, surf, lz);
        if (c.get(lx, SEA, lz) == WATER && surf < SEA) {   // open water: lily pads, and willows rooted in the shallows
            if (c.get(lx, SEA + 1, lz) != AIR) return true;
            if (surf == SEA - 1 && lx >= 4 && lx <= 11 && lz >= 4 && lz <= 11 && rng.nextInt(60) == 0) { willow(c, lx, surf, lz, rng); return true; }
            if (rng.nextInt(5) == 0) { c.set(lx, SEA + 1, lz, LILY_PAD); c.setMeta(lx, SEA + 1, lz, rng.nextInt(4)); }
            return true;
        }
        if (c.get(lx, surf + 1, lz) != AIR) return true;
        boolean shore = wetBeside(c, lx, surf, lz) || wetBeside(c, lx, surf + 1, lz);
        if (shore && rng.nextInt(10) < 6) {   // reed beds: two or three tall along every bank
            int h = 2 + rng.nextInt(2);
            for (int i = 1; i <= h; i++) c.set(lx, surf + i, lz, REEDS);
            return true;
        }
        if ((ground == GRASS || ground == LUSH_MOSS) && lx >= 4 && lx <= 11 && lz >= 4 && lz <= 11 && rng.nextInt(70) == 0) { willow(c, lx, surf, lz, rng); return true; }
        int r = rng.nextInt(100);
        if (ground == PEAT || ground == CLAY) { if (r < 4) c.set(lx, surf + 1, lz, BROWN_TOADSTOOL); return true; }
        if (r < 5) c.set(lx, surf + 1, lz, HEATHER);                  // a little heather
        else if (r < 8) c.set(lx, surf + 1, lz, BERRY_BUSH);          // bog myrtle
        else if (r < 9) c.set(lx, surf + 1, lz, RED_TOADSTOOL);
        else if (r < 12) { c.set(lx, surf + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, surf + 1, lz, MarshintineStates114.F_BLUEBELLS); }
        else if (r < 15 && ground == GRASS) { for (int i = 1; i <= 2; i++) c.set(lx, surf + i, lz, REEDS); }   // stray reeds in the wet grass
        return true;
    }

    /**
     * A weeping willow: a short leaning trunk that forks, a broad low dome of leaves, and long curtains of vines hanging
     * from all round its rim almost to the water.
     */
    static void willow(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, Random rng) {
        int h = 4 + rng.nextInt(3);
        int leanX = rng.nextInt(3) - 1, leanZ = rng.nextInt(3) - 1;
        int tx = lx, tz = lz;
        for (int i = 1; i <= h; i++) {
            if (i == h - 1) { tx = clamp(tx + leanX); tz = clamp(tz + leanZ); }
            c.set(tx, surf + i, tz, LOG);
        }
        int top = surf + h, R = 3;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) for (int dy = -1; dy <= 2; dy++) {
            int x = tx + dx, z = tz + dz, y = top + dy;
            if (x < 0 || x > 15 || z < 0 || z > 15) continue;
            double d = dx * dx + dz * dz + (dy - 0.3) * (dy - 0.3) * 3.2;
            if (d > R * R + 1.5 || (dy == -1 && dx * dx + dz * dz < 3)) continue;
            if (c.get(x, y, z) == AIR) c.set(x, y, z, LEAVES);
        }
        for (int dx = -R - 1; dx <= R + 1; dx++) for (int dz = -R - 1; dz <= R + 1; dz++) {   // the curtain round the rim
            int d2 = dx * dx + dz * dz;
            if (d2 < 7 || d2 > 14 || rng.nextInt(3) == 0) continue;
            int x = tx + dx, z = tz + dz;
            if (x < 0 || x > 15 || z < 0 || z > 15) continue;
            int face = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? MarshintineBlockStates.VINE_W : MarshintineBlockStates.VINE_E) : (dz > 0 ? MarshintineBlockStates.VINE_N : MarshintineBlockStates.VINE_S);
            int len = 3 + rng.nextInt(4);
            for (int k = 0; k < len; k++) {
                int y = top - k;
                if (c.get(x, y, z) != AIR) { if (k == 0) continue; break; }
                c.set(x, y, z, VINES); c.setMeta(x, y, z, face);
            }
        }
    }
    static int clamp(int v) { return Math.max(1, Math.min(14, v)); }

    // ---- fog ---------------------------------------------------------------------------------------------------
    /** How thick the Delta's own fog is for a player here (0..0.8), so the haar sits on it day and night. */
    public static float fog(BiomeProvider.Biome b, double y) {
        if (b != BiomeProvider.Biome.BURTINAIN_DELTA) return 0f;
        return (float) (0.8 * Math.max(0.0, Math.min(1.0, (SEA + 40 - y) / 20.0)));
    }

    // ---- the Fog Wraith ----------------------------------------------------------------------------------------
    /** Living plants a wraith shuns: saplings, leaves, ferns, flowers, moss, reeds and bushes. */
    public static boolean isPlant(int item) {
        return switch (item) {
            case 5, 9, 23, 94, 97, 99, 100, 101, 357, 358, 359 -> true;
            default -> false;
        };
    }

    /** True when any hotbar slot holds a living plant. */
    public static boolean carriesPlants(int[] ids) {
        for (int i = 0; i < Math.min(9, ids.length); i++) if (isPlant(ids[i])) return true;
        return false;
    }

    /** Set by the game each frame. */
    public static boolean playerPlants;
    public static float haar;

    /** Spawns in the Delta whenever the fog is thick enough, by day or night. */
    public static boolean spawnHere(BiomeProvider.Biome b, float fog, Random rng) {
        return b == BiomeProvider.Biome.BURTINAIN_DELTA && fog > 0.3f && rng.nextInt(3) != 0;
    }

    /** It fades away once the fog has lifted in daylight. */
    public static boolean fades(float fog, float daylight) { return fog < 0.15f && daylight > 0.6f; }

    /**
     * The wraith's movement: it drifts a little above the ground. Hunting, it glides straight for you; carrying plants,
     * it keeps eight blocks off and circles.
     */
    static void drift(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        double dx0 = px - m.x, dz0 = pz - m.z, dist = Math.hypot(dx0, dz0);
        double tx, ty, tz, sp;
        if (playerPlants && dist < 9) {   // repelled: back away, sideways round you
            double a = Math.atan2(m.z - pz, m.x - px) + 0.6 * dt;
            tx = px + Math.cos(a) * 9.5; tz = pz + Math.sin(a) * 9.5; ty = py + 1.4; sp = 2.6;
        } else if (hunt) { tx = px; ty = py + 0.6; tz = pz; sp = 3.4; }
        else {
            if (m.timer <= 0f) { m.timer = 3.5f; m.targetX = m.x + rng.nextInt(21) - 10; m.targetZ = m.z + rng.nextInt(21) - 10; }
            tx = m.targetX; tz = m.targetZ; ty = groundY(w, m.x, m.y, m.z) + 1.2; sp = 1.1;
        }
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt * 0.7 + Math.sin(m.walkPhase * 0.5) * 0.01, nz = m.z + dz / l * sp * dt;
        double floor = groundY(w, m.x, m.y, m.z);
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else { m.timer = 0f; if (m.y < floor + 3.5 && !MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt; }   // rise over a bank, but never off into the sky
        if (!hunt && m.y > floor + 3.0 && !MarshintinePassiveMobs.collides(w, m.x, m.y - dt, m.z)) m.y -= dt;   // and settle back to the ground mist
        m.vx = m.vy = m.vz = 0;
        float want = (float) Math.toDegrees(Math.atan2(dx0, -dz0));
        if (!hunt && !(playerPlants && dist < 9)) want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw = want; m.bodyYaw += wrap(want - m.bodyYaw) * Math.min(1f, dt * 3f);
        m.walkPhase += dt * 3f; m.walkAmount = 1f;
        if (hunt && !playerPlants && dist < 1.5 && Math.abs(py + 0.6 - m.y) < 1.8) MarshintineHostiles.attack(m, 1.5f);
    }
    static float wrap(float a) { a %= 360f; if (a > 180) a -= 360; if (a < -180) a += 360; return a; }
    static double groundY(InfiniteChunkWorld w, double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        for (int yy = (int) Math.floor(y); yy > (int) y - 24; yy--) { byte b = w.getBlockIfLoaded(bx, yy, bz); if (b != 0 && b != VINES && b != REEDS && b != HEATHER && b != LEAVES) return yy + 1; }
        return y - 24;   // nothing below for a while: sink back down
    }

    // ---- the wraith's look (mob sheet tiles 114..117) ------------------------------------------------------------
    static final int T_HOOD_FACE = 114, T_SHROUD = 115, T_TATTER = 116, T_CLAW = 117;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_HOOD_FACE -> {   // a dark hollow under the hood with two cold lantern eyes
                double cx = x - 7.5, cy = y - 8.5;
                boolean hood = Math.abs(cx) > 5 || y < 3;
                boolean eye = (y >= 7 && y <= 9) && (x == 4 || x == 5 || x == 10 || x == 11);
                boolean core = (y == 8) && (x == 5 || x == 10);
                boolean glow = !eye && (y >= 6 && y <= 10) && (x >= 3 && x <= 6 || x >= 9 && x <= 12);
                if (core) yield MarshintineHostileModels.argb(255, 250, 255, 255);
                if (eye) yield MarshintineHostileModels.argb(255, 150, 232, 255);
                if (glow) yield MarshintineHostileModels.argb(240, 40, 92, 112);   // a cold glow round each eye
                if (hood) yield MarshintineHostileModels.argb(170, (int) (186 + n * 20), (int) (196 + n * 20), (int) (196 + n * 16));
                double dark = Math.min(1, Math.hypot(cx, cy) / 7.0);
                yield MarshintineHostileModels.argb(235, (int) (14 + dark * 40), (int) (22 + dark * 44), (int) (26 + dark * 46));
            }
            case T_SHROUD -> {   // pale grey-green gauze with faint folds
                int fold = (int) (Math.sin(x * 0.9 + n) * 10);
                yield MarshintineHostileModels.argb((int) (110 + n * 40), 178 + fold, 194 + fold, 186 + fold);
            }
            case T_TATTER -> {   // ragged, more see-through toward the bottom, with holes
                boolean hole = MarshintineHostileModels.hash(x, y, 77) < 0.18 + y * 0.03;
                if (hole) yield 0;
                yield MarshintineHostileModels.argb((int) (130 - y * 6 + n * 20), 170, 186, 180);
            }
            case T_CLAW -> MarshintineHostileModels.argb(230, (int) (206 + n * 20), (int) (216 + n * 18), (int) (206 + n * 14));
            default -> 0;
        };
    }

    /** Hood, a shroud tapering to tatters that stream behind it, and long thin arms that reach when it hunts. */
    static void draw(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase, hit = MarshintineHostileModels.strike(m);
        boolean hunting = m.anger > 0 || hit > 0;
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = Math.max(saved, 0.62f);   // it is pale against the fog even at night
        float bob = (float) Math.sin(t * 0.5) * 0.08f;
        glPushMatrix(); glTranslatef(0, 0.55f + bob, 0);
        // the shroud: four tiers, each narrower and swaying more, trailing back
        for (int i = 0; i < 4; i++) {
            float y0 = 0.9f - i * 0.28f, y1 = y0 + 0.3f, half = 0.3f - i * 0.045f;
            float sway = (float) Math.sin(t * 0.9 + i * 0.8) * 0.05f * (i + 1), back = i * 0.06f;
            MarshintinePassiveMobs.boxT(-half + sway, y0, -half * 0.8f + back, half + sway, y1, half * 0.8f + back, T_SHROUD, T_TATTER, T_SHROUD, T_SHROUD, T_SHROUD);
        }
        for (int s = 0; s < 5; s++) {   // tattered streamers below the hem
            float x = -0.2f + s * 0.1f, len = 0.35f + (s % 2) * 0.15f, sway = (float) Math.sin(t * 1.3 + s) * 0.08f;
            MarshintineHostileModels.box(x - 0.035f + sway, 0.06f - len, 0.12f + s % 3 * 0.03f, x + 0.035f + sway, 0.08f, 0.18f + s % 3 * 0.03f, T_TATTER);
        }
        // the hood, leaning forward
        glPushMatrix(); glTranslatef(0, 1.25f, -0.02f); glRotatef(m.headPitch * 0.5f + 8f, 1, 0, 0);
        MarshintinePassiveMobs.boxT(-0.22f, -0.02f, -0.24f, 0.22f, 0.42f, 0.2f, T_SHROUD, T_SHROUD, T_HOOD_FACE, T_SHROUD, T_SHROUD);
        MarshintineHostileModels.box(-0.12f, 0.36f, 0.1f, 0.12f, 0.5f, 0.32f, T_SHROUD);   // the hood's peak, swept back
        glPopMatrix();
        // arms: long and thin; they reach forward when it hunts and rake down when it strikes
        for (int side = -1; side <= 1; side += 2) {
            float reach = hunting ? 70f + (float) Math.sin(t * 2 + side) * 6f : 18f + (float) Math.sin(t * 0.8 + side) * 8f;
            glPushMatrix(); glTranslatef(side * 0.3f, 1.12f, -0.02f); glRotatef(reach - hit * 60f, 1, 0, 0); glRotatef(side * 6f, 0, 0, 1);
            MarshintineHostileModels.box(-0.04f, -0.62f, -0.04f, 0.04f, 0.0f, 0.04f, T_SHROUD);
            glTranslatef(0, -0.62f, 0); glRotatef(18f + hit * 30f, 1, 0, 0);
            for (int f = -1; f <= 1; f++) MarshintineHostileModels.box(f * 0.03f - 0.012f, -0.2f, -0.012f, f * 0.03f + 0.012f, 0.0f, 0.012f, T_CLAW);   // three long fingers
            glPopMatrix();
        }
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
        glDepthMask(true); glDisable(GL_BLEND);
    }
}
