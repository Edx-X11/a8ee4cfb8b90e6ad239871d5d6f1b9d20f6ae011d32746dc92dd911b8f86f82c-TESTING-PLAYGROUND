package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.79 "The Void Awakens", part one: rifts.
 *
 * <p>Since the Void Gates were opened, the void has been pressing at the world from the other side. On dark nights, out
 * under the open sky, the air can tear: a <b>rift</b> opens a little way from you, a ragged violet seam standing
 * upright above a scorch of <b>void scar</b> on the ground. For two minutes <b>Riftlings</b> come through it, small
 * jagged things of shard and light that flicker from place to place as they hunt. Then the rift closes, leaving its
 * scar and a few <b>rift shards</b> behind; Riftlings that are left behind fade at dawn.
 *
 * <ul>
 *   <li>Rifts open only at night, in the overworld, where the sky is open, never on Peaceful or with mob spawning off,
 *   and one at a time. A rift tries to open about every 30 seconds of night, one time in ten.</li>
 *   <li>A rift sends up to six Riftlings, no more than four at once.</li>
 *   <li>Void scar (Smooth Stone state 83, tile 154) is dark, cracked stone with violet light in the cracks; it can be
 *   mined and placed. Rift shards (item 489) are the start of the void's own materials.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineVoidRifts {
    private MarshintineVoidRifts() {}

    public static final int RIFTLING = 31, WARDEN = 32;   // v0.1.81: the Rift Warden
    public static final int VOID_HEART = 497;
    public static final int GREAT_AFTER = 3;   // rifts survived before a Great Rift
    public static final int S_VOID_SCAR = 83, T_VOID_SCAR = 154;
    public static final int RIFT_SHARD = 489, VOID_SCAR = 490;
    public static final float LIFE = 120f, SPAWN_EVERY = 7f, TRY_EVERY = 30f;
    public static final int MAX_SPAWNS = 6, MAX_ALIVE = 4, ONE_IN = 10;

    /** An open rift: its foot, how long it has been open, how many Riftlings it has sent and when the next comes. */
    public static final class Rift {
        public final int x, y, z; public float age, nextSpawn = 2f; public int sent;
        public boolean great;   // v0.1.81: a Great Rift brings the Rift Warden and stays open until it falls
        Rift(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
        public boolean open() { return age < LIFE; }
    }

    // ---- v0.1.81: the Rift Warden --------------------------------------------------------------------------------------
    /** How many rifts this realm has seen close, and whether its Warden has fallen (both saved with the realm). */
    static int closed = 0; static boolean wardenDown = false;
    /** Set by the game when the Warden dies; read when its Great Rift closes. */
    static boolean wardenSlain = false;
    /** Riftlings the Warden calls through, collected by tick() each frame. */
    static final List<double[]> SUMMONS = new ArrayList<>();

    public static int closed() { return closed; }
    public static boolean wardenDown() { return wardenDown; }
    /** The Warden fell. v0.1.90: only counts while a Great Rift is open, so a Warden met any other way can't close a later rift for free. */
    public static void wardenSlain() { for (Rift r : RIFTS) if (r.great) { wardenSlain = true; return; } }
    /** v0.1.90: the player left this world: its open rifts (and anything queued) stay behind rather than ticking on in the next. */
    public static void leaveWorld() { RIFTS.clear(); SUMMONS.clear(); wardenSlain = false; }
    public static int[] save() { return new int[]{closed, wardenDown ? 1 : 0}; }
    public static void load(int[] v) { closed = v != null && v.length > 0 ? Math.max(0, v[0]) : 0; wardenDown = v != null && v.length > 1 && v[1] != 0; wardenSlain = false; RIFTS.clear(); SUMMONS.clear(); tryTimer = 0f; }
    /** The next rift will be a Great Rift: enough rifts have closed, and the Warden still stands. */
    public static boolean greatDue() { return closed >= GREAT_AFTER && !wardenDown; }

    public static final List<Rift> RIFTS = new ArrayList<>();
    static float tryTimer = 0f;

    public static void reset() { RIFTS.clear(); tryTimer = 0f; SUMMONS.clear(); wardenSlain = false; }
    /** A new realm: nothing seen yet. */
    public static void resetRealm() { reset(); closed = 0; wardenDown = false; }

    /** The game's side of things, so the rifts can be tested without a window. */
    public interface World {
        int surfaceY(int x, int z);
        byte block(int x, int y, int z);
        void scar(int x, int y, int z);           // turns the block into void scar
        void spawn(int kind, double x, double y, double z);
        int alive(int kind);
        void drop(int item, double x, double y, double z);
        void say(String line);
    }

    /** True while the night and the place allow a rift. */
    public static boolean allowed(boolean night, boolean overworld, boolean openSky, boolean spawning, int difficulty) {
        return night && overworld && openSky && spawning && difficulty > 0;
    }

    /** One frame. Returns the rift that opened this frame, if any. */
    public static Rift tick(float dt, boolean allowed, double px, double py, double pz, Random rng, World w) {
        Rift opened = null;
        // open one?
        if (allowed && RIFTS.isEmpty()) {
            tryTimer += dt;
            if (tryTimer >= TRY_EVERY) {
                tryTimer = 0f;
                if (rng.nextInt(ONE_IN) == 0) opened = open(px, pz, rng, w);
            }
        } else tryTimer = 0f;
        // the Warden's summons
        for (double[] s : SUMMONS) if (w.alive(RIFTLING) < MAX_ALIVE + 2) w.spawn(RIFTLING, s[0], s[1], s[2]);
        SUMMONS.clear();
        // the open rifts
        for (Rift r : new ArrayList<>(RIFTS)) {
            r.age += dt;
            if (r.great && wardenSlain) r.age = Math.max(r.age, LIFE);   // its Warden fell: the Great Rift closes now
            boolean held = r.great && !wardenSlain && w.alive(WARDEN) > 0;   // a Great Rift stays open while its Warden stands
            if (r.great && r.age < 3f && r.sent == 0 && w.alive(WARDEN) == 0) {   // the Warden comes through first
                w.spawn(WARDEN, r.x + 0.5, r.y + 2.0, r.z + 0.5); r.sent++;
                w.say("SOMETHING VAST IS COMING THROUGH THE GREAT RIFT");
            }
            if (r.open() || held) {
                r.nextSpawn -= dt;
                if (r.nextSpawn <= 0f) {
                    r.nextSpawn = SPAWN_EVERY;
                    if (r.sent < MAX_SPAWNS && w.alive(RIFTLING) < MAX_ALIVE) {
                        double a = rng.nextDouble() * Math.PI * 2;
                        w.spawn(RIFTLING, r.x + 0.5 + Math.cos(a) * 1.5, r.y + 1.2, r.z + 0.5 + Math.sin(a) * 1.5);
                        r.sent++;
                    }
                }
            } else {   // it closes
                int n = 2 + rng.nextInt(3);
                if (r.great && wardenSlain) {   // the Warden fell: the Great Rift gives up its heart
                    n = 6 + rng.nextInt(4);
                    w.drop(VOID_HEART, r.x + 0.5, r.y + 1.0, r.z + 0.5);
                    wardenDown = true;
                    w.say("THE RIFT WARDEN IS DEFEATED. THE GREAT RIFT CLOSES AND LEAVES ITS HEART BEHIND");
                } else w.say(r.great ? "THE GREAT RIFT CLOSES. ITS WARDEN WILL RETURN" : "THE RIFT CLOSES. RIFT SHARDS LIE IN ITS SCAR");
                for (int i = 0; i < n; i++) w.drop(RIFT_SHARD, r.x + 0.5, r.y + 1.0, r.z + 0.5);
                closed++;
                wardenSlain = false;
                RIFTS.remove(r);
            }
        }
        return opened;
    }

    /** Tears the air open 20 to 36 blocks from the player, on open ground. */
    static Rift open(double px, double pz, Random rng, World w) {
        for (int tries = 0; tries < 8; tries++) {
            double a = rng.nextDouble() * Math.PI * 2, d = 20 + rng.nextDouble() * 16;
            int x = (int) Math.floor(px + Math.cos(a) * d), z = (int) Math.floor(pz + Math.sin(a) * d);
            Rift r = openAt(x, z, rng, w);
            if (r != null) {
                if (greatDue()) { r.great = true; w.say(where(px, pz, x, z).replace("THE AIR TEARS OPEN", "A GREAT RIFT TEARS THE SKY")); }
                else w.say(where(px, pz, x, z));
                return r;
            }
        }
        return null;
    }

    /** Opens a rift on the ground at (x, z), if the ground there will take one; null if not. */
    public static Rift openAt(int x, int z, Random rng, World w) {
        int y = w.surfaceY(x, z);
        if (y <= InfiniteChunkWorld.SEA_LEVEL || y >= InfiniteChunkWorld.MAX_Y - 8) return null;
        byte g = w.block(x, y, z);
        if (g == 6 || g == 0 || w.block(x, y + 1, z) != 0 || w.block(x, y + 2, z) != 0) return null;   // not on water, and with room to stand
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (dx * dx + dz * dz > 5) continue;
            if (dx * dx + dz * dz > 2 && rng.nextInt(3) == 0) continue;   // a ragged edge
            int sy = w.surfaceY(x + dx, z + dz);
            if (Math.abs(sy - y) <= 2 && w.block(x + dx, sy, z + dz) != 6) w.scar(x + dx, sy, z + dz);
        }
        Rift r = new Rift(x, y, z);
        RIFTS.add(r);
        return r;
    }

    static String where(double px, double pz, int x, int z) {
        double a = Math.toDegrees(Math.atan2(x + 0.5 - px, -(z + 0.5 - pz)));
        String[] dirs = {"NORTH", "NORTH-EAST", "EAST", "SOUTH-EAST", "SOUTH", "SOUTH-WEST", "WEST", "NORTH-WEST"};
        String dir = dirs[(int) Math.floorMod(Math.round(a / 45.0), 8)];
        return "THE AIR TEARS OPEN TO THE " + dir + ". SOMETHING IS COMING THROUGH";
    }

    // ---- the Riftling ------------------------------------------------------------------------------------------------
    /** Riftlings hunt anyone within 24 blocks. */
    public static boolean hunts(double dist, double dy) { return dist < 24 && Math.abs(dy) < 10; }
    /** And fade away at dawn. */
    public static boolean fades(float daylight) { return daylight > 0.6f; }

    /**
     * Movement: it hangs a block or so above the ground and darts at you; every few seconds it flickers, vanishing and
     * reappearing a few blocks to one side.
     */
    static void move(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        double dx0 = px - m.x, dz0 = pz - m.z, dist = Math.hypot(dx0, dz0);
        m.stateTimer -= dt;
        if (hunt && m.stateTimer <= 0f && dist > 3) {   // flicker sideways
            m.stateTimer = 2.5f + rng.nextFloat() * 2.5f;
            double side = Math.atan2(dz0, dx0) + (rng.nextBoolean() ? 1 : -1) * (0.9 + rng.nextDouble() * 0.6), hop = 3 + rng.nextDouble() * 2;
            double nx = m.x + Math.cos(side) * hop, nz = m.z + Math.sin(side) * hop, ny = MarshintineDelta.groundY(w, nx, m.y + 2, nz) + 1.0;
            if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) {
                MarshintineParticles.WORLD.portal((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), true, 0.5f);
                m.x = nx; m.y = ny; m.z = nz;
                MarshintineParticles.WORLD.portal((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz), false, 0.5f);
            }
        }
        double tx, ty, tz, sp;
        if (hunt) { tx = px; ty = py + 0.5; tz = pz; sp = 3.8; }
        else {
            if (m.timer <= 0f) { m.timer = 2.5f; m.targetX = m.x + rng.nextInt(13) - 6; m.targetZ = m.z + rng.nextInt(13) - 6; }
            tx = m.targetX; tz = m.targetZ; ty = MarshintineDelta.groundY(w, m.x, m.y, m.z) + 1.0; sp = 1.4;
        }
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt * 0.8, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else { m.timer = 0f; if (!MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt; }
        double floor = MarshintineDelta.groundY(w, m.x, m.y, m.z);
        if (m.y > floor + 2.5 && !MarshintinePassiveMobs.collides(w, m.x, m.y - dt, m.z)) m.y -= dt;
        m.vx = m.vy = m.vz = 0;
        float want = (float) Math.toDegrees(Math.atan2(hunt ? dx0 : dx, hunt ? -dz0 : -dz));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 5f);
        m.walkPhase += dt * 4f; m.walkAmount = 1f;
        if (hunt && dist < 1.4 && Math.abs(py + 0.5 - m.y) < 1.8) MarshintineHostiles.attack(m, 1.2f);
    }

    // ---- the Rift Warden's ways ------------------------------------------------------------------------------------------
    /** The Warden hunts anyone within 40 blocks. */
    public static boolean wardenHunts(double dist, double dy) { return dist < 40 && Math.abs(dy) < 16; }

    /**
     * It floats two blocks up and bears down on you; every six seconds it steps through behind you, and every nine it
     * calls two Riftlings through.
     */
    static void wardenMove(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        if (m.name == null) m.name = "THE RIFT WARDEN";   // named: it never wanders off
        double dx0 = px - m.x, dz0 = pz - m.z, dist = Math.hypot(dx0, dz0);
        m.stateTimer -= dt; m.growTimer -= dt;
        if (hunt && m.stateTimer <= 0f) {   // step through behind you
            m.stateTimer = 6f;
            double back = Math.atan2(pz - m.z, px - m.x), bx = px + Math.cos(back) * 4, bz = pz + Math.sin(back) * 4, by = MarshintineDelta.groundY(w, bx, py + 3, bz) + 2.0;
            if (!MarshintinePassiveMobs.collides(w, bx, by, bz) && !MarshintinePassiveMobs.collides(w, bx, by + 1.5, bz)) {
                MarshintineParticles.WORLD.rift((int) Math.floor(m.x), (int) Math.floor(m.y) - 1, (int) Math.floor(m.z), 0.4f, 0f);
                m.x = bx; m.y = by; m.z = bz;
                MarshintineParticles.WORLD.rift((int) Math.floor(m.x), (int) Math.floor(m.y) - 1, (int) Math.floor(m.z), 0.4f, 0f);
            }
        }
        if (hunt && m.growTimer <= 0f) {   // call Riftlings through
            m.growTimer = 9f;
            for (int i = 0; i < 2; i++) { double a = rng.nextDouble() * Math.PI * 2; SUMMONS.add(new double[]{m.x + Math.cos(a) * 2, m.y, m.z + Math.sin(a) * 2}); }
        }
        double tx = hunt ? px : m.x, tz = hunt ? pz : m.z, ty = (hunt ? py : MarshintineDelta.groundY(w, m.x, m.y, m.z)) + 2.0, sp = hunt && dist > 2.4 ? 2.4 : 0.6;
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt * 0.7, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt;
        m.vx = m.vy = m.vz = 0;
        float want = (float) Math.toDegrees(Math.atan2(dx0, -dz0));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 2f);
        m.walkPhase += dt * 2f; m.walkAmount = 1f;
        if (hunt && dist < 2.8 && Math.abs(py + 1 - m.y) < 2.8) MarshintineHostiles.attack(m, 1.6f);
    }

    /** A great slow core crowned with shards, two long shard-arms, and its eye; three times a Riftling's size. */
    static void drawWarden(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase, hit = MarshintineHostileModels.strike(m);
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = Math.max(saved, 0.85f);
        glPushMatrix(); glTranslatef(0, 1.6f + (float) Math.sin(t * 0.6) * 0.12f, 0); glScalef(2.6f, 2.6f, 2.6f);
        glPushMatrix(); glRotatef(t * 8f % 360f, 0, 1, 0); glRotatef(18f, 1, 0, 1);
        MarshintinePassiveMobs.boxT(-0.24f, -0.24f, -0.24f, 0.24f, 0.24f, 0.24f, T_CORE, T_CORE, T_CORE, T_CORE, T_CORE);
        glPopMatrix();
        MarshintineHostileModels.box(-0.11f, -0.08f, -0.27f, 0.11f, 0.12f, -0.24f, T_EYE);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        for (int i = 0; i < 6; i++) {   // the crown
            float a = t * 12f + i * 60f;
            glPushMatrix(); glRotatef(a, 0, 1, 0); glTranslatef(0.3f, 0.32f + (float) Math.sin(t + i) * 0.03f, 0); glRotatef(-20f, 0, 0, 1);
            MarshintineHostileModels.box(-0.03f, -0.02f, -0.03f, 0.03f, 0.2f + (i % 2) * 0.08f, 0.03f, T_SHARD);
            glPopMatrix();
        }
        for (int side = -1; side <= 1; side += 2) {   // the arms rake down when it strikes
            glPushMatrix(); glTranslatef(side * 0.34f, 0.05f, 0); glRotatef(side * (20f + (float) Math.sin(t * 0.8) * 6f), 0, 0, 1); glRotatef(-30f + hit * 80f, 1, 0, 0);
            MarshintineHostileModels.box(-0.04f, -0.5f, -0.04f, 0.04f, 0.0f, 0.04f, T_SHARD);
            glTranslatef(0, -0.5f, 0); glRotatef(25f, 1, 0, 0);
            MarshintineHostileModels.box(-0.03f, -0.28f, -0.03f, 0.03f, 0.0f, 0.03f, T_SHARD);
            glPopMatrix();
        }
        glDepthMask(true); glDisable(GL_BLEND);
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
    }

    // ---- its look (mob sheet tiles 118..120) --------------------------------------------------------------------------
    static final int T_CORE = 118, T_EYE = 119, T_SHARD = 120;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_CORE -> {   // dark violet crystal with bright cracks
                boolean crack = MarshintineHostileModels.hash(x, y, 31) < 0.12 || (x + y) % 7 == 0;
                yield crack ? MarshintineHostileModels.argb(255, 230, 170, 255) : MarshintineHostileModels.argb(255, (int) (52 + n * 20), (int) (22 + n * 10), (int) (88 + n * 26));
            }
            case T_EYE -> {   // one white eye, slitted
                double cx = x - 7.5, cy = y - 7.5, d = Math.hypot(cx, cy * 1.6);
                if (d < 2.2 && Math.abs(cx) < 0.9) yield MarshintineHostileModels.argb(255, 40, 0, 70);
                if (d < 4.2) yield MarshintineHostileModels.argb(255, 250, 240, 255);
                if (d < 5.2) yield MarshintineHostileModels.argb(255, 190, 120, 255);
                yield MarshintineHostileModels.argb(255, (int) (52 + n * 20), 22, (int) (88 + n * 26));
            }
            case T_SHARD -> MarshintineHostileModels.argb((int) (150 + n * 60), (int) (170 + n * 40), (int) (110 + n * 30), 255);
            default -> 0;
        };
    }

    /** A jagged core with one eye, ringed by four shards that orbit and splay out when it strikes. */
    static void draw(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase, hit = MarshintineHostileModels.strike(m);
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = Math.max(saved, 0.8f);   // it shines with its own light
        float bob = (float) Math.sin(t * 0.9) * 0.08f;
        glPushMatrix(); glTranslatef(0, 0.55f + bob, 0);
        glPushMatrix(); glRotatef(t * 20f % 360f, 0, 1, 0); glRotatef(18f, 1, 0, 1);
        MarshintinePassiveMobs.boxT(-0.2f, -0.2f, -0.2f, 0.2f, 0.2f, 0.2f, T_CORE, T_CORE, T_CORE, T_CORE, T_CORE);
        glPopMatrix();
        MarshintineHostileModels.box(-0.1f, -0.1f, -0.23f, 0.1f, 0.1f, -0.2f, T_EYE);   // the eye, always on you
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        for (int i = 0; i < 4; i++) {
            float a = t * 40f + i * 90f, out = 0.38f + hit * 0.25f + (float) Math.sin(t + i) * 0.04f;
            glPushMatrix(); glRotatef(a, 0, 1, 0); glTranslatef(out, (float) Math.sin(t * 1.3 + i) * 0.12f, 0); glRotatef(30f + i * 15f, 0, 0, 1);
            MarshintineHostileModels.box(-0.04f, -0.16f, -0.04f, 0.04f, 0.16f, 0.04f, T_SHARD);
            glPopMatrix();
        }
        glDepthMask(true); glDisable(GL_BLEND);
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
    }

    // ---- blocks and items -----------------------------------------------------------------------------------------------
    public static int[] scar16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, 0x5CA);
            boolean crack = Math.abs((x * 3 + y * 5) % 11 - 5) == 0 && g > 8 || (Math.abs(x - y) == 3 && g > 18);
            t[y * 16 + x] = crack ? (g > 22 ? 0xFFE8B4FF : 0xFFA660E0) : MarshintineOldKeeps.shade(0xFF231C2A, 0.85f + g / 140f);
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_VOID_SCAR, scar16()); }
    public static int[] cubeTile(int meta, int dir) { return meta == S_VOID_SCAR ? MarshintineAtlasExt.tile(T_VOID_SCAR) : null; }
    public static int dropFor(int meta) { return meta == S_VOID_SCAR ? VOID_SCAR : 0; }
    /** The scar's cracks give a faint violet light, like gloamite. */
    public static int lightAs(int meta) { return meta == S_VOID_SCAR ? 48 : 0; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == VOID_SCAR) { MarshintineAtlasExt.cube(t, scar16(), scar16()); return t; }
        if (id == VOID_HEART) {   // a dark faceted heart with a bright core and a crack of light
            boolean[] in = new boolean[256];
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                double X = (x - 7.5) / 6.6, Y = -(y - 8.9) / 6.2, q = X * X + Y * Y - 1;
                in[y * 16 + x] = q * q * q - X * X * Y * Y * Y <= 0;
            }
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                if (!in[y * 16 + x]) continue;
                boolean rim = x == 0 || x == 15 || y == 0 || y == 15 || !in[y * 16 + x - 1] || !in[y * 16 + x + 1] || !in[(y - 1) * 16 + x] || !in[(y + 1) * 16 + x];
                double d = Math.hypot(x - 7.5, y - 7.5);
                t[y * 16 + x] = rim ? 0xFF1A0A30 : d < 1.6 ? 0xFFF4E6FF : (x == 7 || x == 8) && y > 3 && y < 12 ? 0xFFC080FF
                        : (x < 7 && y < 7) ? 0xFF8A5AC8 : (x - y > 1) ? 0xFF2E1450 : 0xFF5A2E94;
            }
            return t;
        }
        if (id != RIFT_SHARD) return null;
        for (int y = 1; y < 15; y++) for (int x = 3; x < 13; x++) {   // a long jagged shard, leaning
            double u = (x - 8) + (y - 8) * 0.45, w = 2.6 - Math.abs(y - 8) * 0.16;
            if (Math.abs(u) > w) continue;
            t[y * 16 + x] = Math.abs(u) < 0.7 ? 0xFFF4E6FF : u < 0 ? 0xFFB070F0 : 0xFF5A2A9A;
        }
        return t;
    }
}
