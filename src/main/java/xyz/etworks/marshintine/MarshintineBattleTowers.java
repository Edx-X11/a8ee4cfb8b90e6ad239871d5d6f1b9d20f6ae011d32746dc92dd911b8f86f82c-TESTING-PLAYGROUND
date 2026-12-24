package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.101 Battle Towers: giant stone towers on the Sky's isles.
 *
 * <p>About one isle in fourteen (radius 16 or more, not a mountain, not struck by a star, no temple, never the home isle)
 * carries a round tower of Sky Brick, fifteen blocks across and fifty-seven high:</p>
 * <ul>
 *   <li>eight floors, seven blocks apart, joined by a spiral stair that climbs round the inside of the wall;</li>
 *   <li>arrow slits on every floor, Sunshard lamps set in the wall, a Zephyrite chevron band at each floor;</li>
 *   <li>a chest on every floor, opposite the stair, and on the top floor the tower's treasure;</li>
 *   <li>a battlemented roof.</li>
 * </ul>
 * Each floor has its guards. They wake the first time you set foot on that floor: Skeleton Swordsmen below, Crag
 * Spiders from the fourth floor, Shardlings at the top. On the eighth floor waits the <b>Tower Golem</b> (kind 39,
 * 400 HP), a hulk of Sky Brick round a glowing Sunshard core: it slams anyone in reach and stamps the floor, which
 * hurts everyone within five blocks. Which floors are cleared, and whether the Golem is down, is saved with the realm.
 * Only realms generated at version 156 or later get the towers.
 */
public final class MarshintineBattleTowers {
    private MarshintineBattleTowers() {}

    public static final int VERSION = 156;
    static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14;
    public static final int GOLEM = 39;
    public static final int FLOORS = 8, STOREY = 7, R = 7, HEIGHT = FLOORS * STOREY + 1;
    public static final String LOOT = "marshintine:battle_tower", LOOT_TOP = "marshintine:battle_tower_top";
    /** The Golem's floor bit in a tower's saved mask. */
    public static final int GOLEM_DOWN = 1 << 15;
    static final double STEP = Math.PI / 6;   // each stair step turns thirty degrees

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** A tower: its centre, the level of its ground floor, the way its door faces (0..3), and its isle. */
    public record Tower(int x, int z, int base, int door, MarshintineSky.Isle isle) {
        public long key() { return ((long) x << 32) ^ (z & 0xFFFFFFFFL); }
    }

    /** The tower on an isle, or null. */
    public static Tower tower(MarshintineSky.Isle i) {
        if (i == null || i.r() < 16 || i.peak() > 0 || (i.x() == 0 && i.z() == 0)) return null;
        long h = MarshintineSky.hash(i.salt(), 47, 23, 5);
        if (MarshintineSky.unit(h) >= 0.07) return null;
        if (MarshintineStarfall.strike(i) != null || MarshintineEonTemples.temple(i) != null) return null;
        int[] col = MarshintineSky.column(i, i.x(), i.z());
        if (col == null) return null;
        int top = col[1];
        for (int dx = -R; dx <= R; dx += R) for (int dz = -R; dz <= R; dz += R) { int[] c = MarshintineSky.column(i, i.x() + dx, i.z() + dz); if (c != null) top = Math.max(top, c[1]); }
        if (top + HEIGHT + 4 >= MarshintineSky.TOP) return null;
        return new Tower(i.x(), i.z(), top + 1, (int) (MarshintineSky.mix(h + 3) >>> 62), i);
    }

    private static final ConcurrentHashMap<Long, List<Tower>> CELLS = new ConcurrentHashMap<>();
    private static volatile long cellSeed = Long.MIN_VALUE;
    static List<Tower> cellTowers(long seed, int cx, int cz) {
        if (seed != cellSeed || CELLS.size() > 40000) { CELLS.clear(); cellSeed = seed; }
        return CELLS.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> {
            List<Tower> l = new ArrayList<>();
            for (int layer = 0; layer < MarshintineSky.LAYERS; layer++) { Tower t = tower(MarshintineSky.isle(seed, cx, cz, layer)); if (t != null) l.add(t); }
            return l;
        });
    }

    public static List<Tower> towersNear(long seed, int x0, int z0, int x1, int z1) {
        List<Tower> out = new ArrayList<>();
        int c = MarshintineSky.CELL, m = R + 2;
        for (int cx = Math.floorDiv(x0 - m - c, c); cx <= Math.floorDiv(x1 + m + c, c); cx++)
            for (int cz = Math.floorDiv(z0 - m - c, c); cz <= Math.floorDiv(z1 + m + c, c); cz++)
                for (Tower t : cellTowers(seed, cx, cz))
                    if (t.x() + m >= x0 && t.x() - m <= x1 && t.z() + m >= z0 && t.z() - m <= z1) out.add(t);
        return out;
    }

    /** The angle the stair starts at on floor f: the spiral carries on from the floor below. */
    static double stairStart(Tower t, int f) { return t.door() * Math.PI / 2 + Math.PI / 4 + f * STOREY * STEP; }

    /** Which stair step (1..7) a cell at this angle and radius belongs to on floor f, or 0. */
    static int stepAt(Tower t, int f, double ang, double r) {
        if (r < 3.6 || r >= 6.5) return 0;
        double a = ang - stairStart(t, f);
        a = ((a % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2);
        int k = (int) (a / STEP) + 1;
        return k <= STOREY ? k : 0;
    }

    /** Where floor f's chest stands, opposite the stair. The top floor's chest stands at the middle. */
    public static int[] chest(Tower t, int f) {
        int y = t.base() + f * STOREY + 1;
        if (f == FLOORS - 1) return new int[]{t.x() + 1, y, t.z()};
        double a = stairStart(t, f) + STOREY * STEP + (Math.PI * 2 - STOREY * STEP) / 2;
        return new int[]{t.x() + (int) Math.round(Math.cos(a) * 5), y, t.z() + (int) Math.round(Math.sin(a) * 5)};
    }

    /** Which way the door faces, as a step in x and z. */
    static int[] doorDir(Tower t) { return switch (t.door()) { case 0 -> new int[]{0, 1}; case 1 -> new int[]{1, 0}; case 2 -> new int[]{0, -1}; default -> new int[]{-1, 0}; }; }

    /**
     * Every block of a tower in the column at (x, z), as {y, id, meta} pairs (air included). id -1 is footing: only
     * where there is air below the ground floor.
     */
    public static List<int[]> column(Tower t, int x, int z) {
        List<int[]> out = new ArrayList<>();
        int dx = x - t.x(), dz = z - t.z();
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r >= R + 0.5) return out;
        double ang = Math.atan2(dz, dx);
        boolean wall = r >= R - 0.5;
        long g = MarshintineSky.hash(x, z, 9091, t.base());
        int[] dd = doorDir(t);
        boolean doorCol = (dd[0] != 0 ? Integer.signum(dx) == dd[0] && Math.abs(dz) <= 1 : Integer.signum(dz) == dd[1] && Math.abs(dx) <= 1) && wall;
        for (int dy = -1; dy >= -12; dy--) out.add(new int[]{t.base() + dy, -1, MarshintineSky.S_SKY_BRICK});
        for (int dy = 0; dy <= HEIGHT + 1; dy++) {
            int y = t.base() + dy, f = Math.min(FLOORS - 1, Math.max(0, (dy - 1) / STOREY)), local = dy - f * STOREY;
            int id = 0, meta = 0;
            if (wall) {
                if (dy < HEIGHT) {
                    id = HOST; meta = MarshintineSky.unit(MarshintineSky.mix(g + dy)) < 0.22 ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineSky.S_SKY_BRICK;
                    if (dy % STOREY == 0) meta = MarshintineSky.S_CHEVRON;   // a band at every floor
                    boolean slit = (local == 3 || local == 4) && dy > STOREY / 2 && (Math.abs(dx) == 0 || Math.abs(dz) == 0 || Math.abs(Math.abs(dx) - Math.abs(dz)) == 0);
                    if (slit && !(f == 0 && doorCol)) id = meta = 0;
                    if (local == 5 && Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1 && Math.abs(dx) >= 3 && Math.abs(dz) >= 3) { id = HOST; meta = MarshintineSky.S_SUNSHARD_ORE; }   // lamps
                    if (doorCol && dy >= 1 && dy <= 3) id = meta = 0;
                } else if (dy == HEIGHT) { id = HOST; meta = MarshintineSky.S_SKY_BRICK; }
                else if (dy == HEIGHT + 1 && ((int) Math.round((ang + Math.PI) / (Math.PI * 2) * 22)) % 2 == 0) { id = HOST; meta = MarshintineSky.S_SKY_BRICK; }   // battlements
            } else {
                if (dy % STOREY == 0 && dy < HEIGHT) {   // a floor (the last one is the roof deck)
                    id = HOST; meta = MarshintineSky.S_SKY_BRICK;
                    if (dy > 0) {   // the stairwell through it, over the top of the stair below
                        int k = stepAt(t, dy / STOREY - 1, ang, r);
                        if (k >= 4 && k <= 6) id = meta = 0;
                    }
                }
                if (id == 0 && dy > 0 && dy < HEIGHT) {   // a stair step
                    int k = stepAt(t, f, ang, r);
                    if (k > 0 && local == k) { id = HOST; meta = MarshintineSky.S_SKY_BRICK; }
                }
            }
            out.add(new int[]{y, id, meta});
        }
        return out;
    }

    /** Builds the towers whose blocks fall in this Sky chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Tower t : towersNear(seed, x0, z0, x0 + 15, z0 + 15)) {
            for (int lx = Math.max(0, t.x() - R - x0); lx <= Math.min(15, t.x() + R - x0); lx++)
                for (int lz = Math.max(0, t.z() - R - z0); lz <= Math.min(15, t.z() + R - z0); lz++)
                    for (int[] b : column(t, x0 + lx, z0 + lz)) {
                        if (b[0] < InfiniteChunkWorld.MIN_Y || b[0] >= InfiniteChunkWorld.MAX_Y) continue;
                        if (b[1] == -1) { if (c.get(lx, b[0], lz) == 0) { c.set(lx, b[0], lz, (byte) HOST); c.setMeta(lx, b[0], lz, b[2]); } continue; }
                        c.set(lx, b[0], lz, (byte) b[1]); c.setMeta(lx, b[0], lz, b[2]);
                    }
            for (int f = 0; f < FLOORS; f++) {
                int[] ch = chest(t, f);
                if (ch[0] < x0 || ch[0] > x0 + 15 || ch[2] < z0 || ch[2] > z0 + 15) continue;
                c.set(ch[0] - x0, ch[1], ch[2] - z0, (byte) CHEST); c.setMeta(ch[0] - x0, ch[1], ch[2] - z0, 0);
                MarshintineLootEngine.registerLootChest(ch[0], ch[1], ch[2], f == FLOORS - 1 ? LOOT_TOP : LOOT);
            }
        }
    }

    // ------------------------------------------------------------------ the guards

    /** Per tower: which floors' guards have woken (bit f), and GOLEM_DOWN once the Golem has fallen. */
    static final Map<Long, Integer> STATE = new HashMap<>();
    static float scan = 0f, golemCooldown = 0f;

    public static int mask(Tower t) { return STATE.getOrDefault(t.key(), 0); }

    /** The tower the point stands in, or null. */
    public static Tower inside(long seed, double x, double y, double z) {
        for (Tower t : towersNear(seed, (int) Math.floor(x), (int) Math.floor(z), (int) Math.floor(x), (int) Math.floor(z)))
            if (Math.hypot(x - t.x() - 0.5, z - t.z() - 0.5) < R - 0.5 && y >= t.base() && y < t.base() + HEIGHT) return t;
        return null;
    }

    /** Which floor (0..7) a height is on in a tower. */
    public static int floorOf(Tower t, double y) { return Math.max(0, Math.min(FLOORS - 1, (int) Math.floor((y - t.base() - 1) / STOREY))); }

    /** The guards of floor f: Skeleton Swordsmen, Crag Spiders from the fourth floor, Shardlings on the seventh. */
    public static int[] guards(int f) {
        int n = 2 + f / 3;
        int[] k = new int[n];
        for (int i = 0; i < n; i++) k[i] = f >= 6 && i % 2 == 0 ? MarshintineSkyCreatures.SHARDLING : f >= 3 && i % 2 == 1 ? MarshintineHostiles.CRAG_SPIDER : MarshintineHostiles.SKELETON;
        return k;
    }

    /**
     * Twice a second: when you stand on a floor whose guards have not woken, they wake round you. On the top floor the
     * Golem rises, unless it has fallen. Returns a line for the chat, or null.
     */
    public static String tick(float dt, boolean ok, long seed, double px, double py, double pz, Random rng, MarshintineVoidRifts.World w) {
        scan -= dt; golemCooldown = Math.max(0f, golemCooldown - dt);
        if (!ok || scan > 0f || !on()) return null;
        scan = 0.5f;
        Tower t = inside(seed, px, py, pz);
        if (t == null) return null;
        int f = floorOf(t, py), m = mask(t);
        String said = null;
        if ((m & (1 << f)) == 0) {
            STATE.put(t.key(), m | (1 << f));
            int y = t.base() + f * STOREY + 1;
            for (int kind : guards(f)) {
                double a = rng.nextDouble() * Math.PI * 2, d = 1.5 + rng.nextDouble() * 2;
                w.spawn(kind, t.x() + 0.5 + Math.cos(a) * d, y, t.z() + 0.5 + Math.sin(a) * d);
            }
            said = f == 0 ? "THE TOWER WAKES. ITS GUARDS STIR ABOVE YOU" : "THE GUARDS OF FLOOR " + (f + 1) + " RISE";
        }
        if (f == FLOORS - 1 && (mask(t) & GOLEM_DOWN) == 0 && w.alive(GOLEM) == 0 && golemCooldown <= 0f) {
            golemCooldown = 20f;
            w.spawn(GOLEM, t.x() + 0.5, t.base() + f * STOREY + 1, t.z() - 2.5);
            said = "THE TOWER GOLEM TEARS ITSELF FROM THE FLOOR";
        }
        return said;
    }

    /** The Golem fell here: its tower is conquered for good. Returns true if it stood in a tower. */
    public static boolean golemSlain(long seed, double x, double y, double z) {
        Tower t = inside(seed, x, y, z);
        if (t == null) return false;
        STATE.put(t.key(), mask(t) | GOLEM_DOWN);
        return true;
    }

    /** Saved as {x, z, mask} triples. */
    public static int[] save() {
        int[] out = new int[STATE.size() * 3]; int i = 0;
        for (Map.Entry<Long, Integer> e : STATE.entrySet()) { out[i++] = (int) (e.getKey() >> 32); out[i++] = (int) (long) e.getKey(); out[i++] = e.getValue(); }
        return out;
    }
    public static void load(int[] v) {
        STATE.clear(); scan = 0f; golemCooldown = 0f;
        if (v == null) return;
        for (int i = 0; i + 2 < v.length; i += 3) STATE.put(((long) v[i] << 32) ^ (v[i + 1] & 0xFFFFFFFFL), v[i + 2]);
    }

    // ------------------------------------------------------------------ the Tower Golem

    public static final double GOLEM_RANGE = 24;
    public static final float STOMP_EVERY = 7f, STOMP_WINDUP = 1.0f, STOMP_RADIUS = 5f;
    public static final int GOLEM_HIT = 9, STOMP_HIT = 6;

    public static boolean hunts(double dist, double dy) { return dist < GOLEM_RANGE && Math.abs(dy) < 8; }

    /** Walks after you, slams when close, and every seven seconds rears up and stamps. */
    static void golemMove(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        if (m.name == null) m.name = "THE TOWER GOLEM";
        boolean ground = MarshintinePassiveMobs.collides(w, m.x, m.y - 0.08, m.z);
        if (!ground) {
            m.vy = Math.max(-20, m.vy - 22 * dt);
            double ny = m.y + m.vy * dt;
            if (!MarshintinePassiveMobs.collides(w, m.x, ny, m.z)) m.y = ny; else { m.y = Math.floor(m.y) + 0.001; m.vy = 0; }
        } else m.vy = 0;
        double dx = px - m.x, dz = pz - m.z, dist = Math.hypot(dx, dz);
        float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 3f);
        m.growTimer -= dt;
        if (m.state == 7) {   // rearing for a stamp
            m.stateTimer -= dt; m.walkAmount = 0f;
            if (m.stateTimer <= 0f) {
                m.state = 0; m.growTimer = STOMP_EVERY;
                for (int k = 0; k < 16; k++) { double a = k * Math.PI / 8; MarshintineParticles.WORLD.blockBreak((int) Math.floor(m.x + Math.cos(a) * 3), (int) Math.floor(m.y - 0.5), (int) Math.floor(m.z + Math.sin(a) * 3), 0xC8C0A8); }
                if (dist < STOMP_RADIUS && Math.abs(py - m.y) < 2.5) { MarshintinePassiveMobs.pendingPlayerDamage += STOMP_HIT; MarshintinePassiveMobs.lastAttacker = m; }
            }
            return;
        }
        if (hunt && m.growTimer <= 0f && dist < 7) { m.state = 7; m.stateTimer = STOMP_WINDUP; return; }
        if (hunt && dist > 2.4) {
            double sp = 1.6 * MarshintineMobTuning.speed(GOLEM);
            double nx = m.x + dx / dist * sp * dt, nz = m.z + dz / dist * sp * dt;
            if (!MarshintinePassiveMobs.collides(w, nx, m.y, nz)) { m.x = nx; m.z = nz; }
            else if (ground && !MarshintinePassiveMobs.collides(w, nx, m.y + 1.05, nz) && !MarshintinePassiveMobs.collides(w, m.x, m.y + 1.05, m.z)) m.y += 1.0;
            else if (!MarshintinePassiveMobs.collides(w, nx, m.y, m.z)) m.x = nx;
            else if (!MarshintinePassiveMobs.collides(w, m.x, m.y, nz)) m.z = nz;
            m.walkAmount = Math.min(1f, m.walkAmount + dt * 3f); m.walkPhase += dt * 4f;
        } else m.walkAmount = Math.max(0f, m.walkAmount - dt * 3f);
        m.vx = m.vz = 0;
        if (hunt && dist < 3.2 && Math.abs(py - m.y) < 3) MarshintineHostiles.attack(m, 1.6f);
    }

    // looks: mob sheet tiles 137..139
    public static final int T_GOLEM_STONE = 137, T_GOLEM_FACE = 138, T_GOLEM_CORE = 139;
    public static final int FIRST_TILE = 137, LAST_TILE = 139;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_GOLEM_STONE -> {   // pale Sky Brick courses with gold-trimmed joints
                boolean joint = y % 4 == 3 || (x + (y / 4) * 4) % 8 == 7;
                int v = (int) (200 + n * 22);
                yield joint ? MarshintineHostileModels.rgb(176, 150, 92) : MarshintineHostileModels.rgb(v, v - 4, v - 14);
            }
            case T_GOLEM_FACE -> {   // a heavy brow over two burning Sunshard eyes
                boolean eye = y >= 6 && y <= 8 && (Math.abs(x - 4) <= 1 || Math.abs(x - 11) <= 1);
                boolean brow = y == 4 || y == 5;
                boolean mouth = y == 12 && x >= 4 && x <= 11;
                int v = (int) (190 + n * 20);
                yield eye ? MarshintineHostileModels.rgb(255, 214, 110) : brow ? MarshintineHostileModels.rgb(v - 50, v - 54, v - 64) : mouth ? MarshintineHostileModels.rgb(70, 60, 50) : MarshintineHostileModels.rgb(v, v - 4, v - 14);
            }
            case T_GOLEM_CORE -> {   // the Sunshard heart
                double d = Math.hypot(x - 7.5, y - 7.5);
                yield d < 3 ? MarshintineHostileModels.rgb(255, 248, 210) : d < 5.5 ? MarshintineHostileModels.rgb(255, (int) (200 + n * 30), 90) : MarshintineHostileModels.rgb(220, 140, 50);
            }
            default -> MarshintineHostileModels.rgb(255, 0, 255);
        };
    }

    /** A hulk of brick three blocks tall: stumpy legs, a broad chest round a glowing core, long arms, a small head. */
    static void drawGolem(MarshintineGameApp.MobEntity m) {
        float sw = (float) Math.sin(m.walkPhase) * 24f * m.walkAmount, hit = MarshintineHostileModels.strike(m);
        float rear = m.state == 7 ? (1f - Math.max(0f, m.stateTimer) / STOMP_WINDUP) : 0f;
        glPushMatrix(); glScalef(1.5f, 1.5f, 1.5f);
        for (int s = -1; s <= 1; s += 2) {   // legs
            glPushMatrix(); glTranslatef(s * 0.22f, 0.7f, 0); glRotatef(s * sw, 1, 0, 0);
            MarshintineHostileModels.box(-0.16f, -0.7f, -0.17f, 0.16f, 0f, 0.17f, T_GOLEM_STONE);
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0, 0.7f, 0); glRotatef(-rear * 18f, 1, 0, 0);
        MarshintineHostileModels.box(-0.5f, 0f, -0.3f, 0.5f, 0.95f, 0.3f, T_GOLEM_STONE);   // chest
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = 1f;
        MarshintineHostileModels.box(-0.16f, 0.36f, -0.34f, 0.16f, 0.68f, -0.28f, T_GOLEM_CORE);   // the core, always lit
        glPushMatrix(); glTranslatef(0, 0.95f, -0.04f);
        MarshintineHostileModels.face(-0.2f, 0f, -0.22f, 0.2f, 0.36f, 0.18f, T_GOLEM_FACE, T_GOLEM_STONE, T_GOLEM_STONE);   // head
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
        for (int s = -1; s <= 1; s += 2) {   // arms, swinging down to strike or raised to stamp
            glPushMatrix(); glTranslatef(s * 0.62f, 0.85f, 0);
            glRotatef(-s * sw * 0.6f - hit * 110f - rear * 150f, 1, 0, 0);
            MarshintineHostileModels.box(-0.14f, -1.0f, -0.15f, 0.14f, 0.1f, 0.15f, T_GOLEM_STONE);
            MarshintineHostileModels.box(-0.18f, -1.22f, -0.19f, 0.18f, -0.9f, 0.19f, T_GOLEM_STONE);   // fists
            glPopMatrix();
        }
        glPopMatrix();
        glPopMatrix();
    }
}
