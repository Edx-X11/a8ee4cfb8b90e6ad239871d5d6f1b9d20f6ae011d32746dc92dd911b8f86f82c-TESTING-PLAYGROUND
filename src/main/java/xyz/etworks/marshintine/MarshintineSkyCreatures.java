package xyz.etworks.marshintine;

import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.99 The Sky's creatures, painted on the new second half of the mob sheet (tiles 128 and up).
 *
 * <ul>
 *   <li><b>Cloud Ram</b> (kind 36, harmless): a ram whose fleece is cloud, with curled gold horns. It grazes the isle tops,
 *       and should it step off an edge its fleece carries it down slowly.</li>
 *   <li><b>Zephyr Ray</b> (kind 37, harmless): a broad pale-blue ray that glides in wide circles between the isles.</li>
 *   <li><b>Shardling</b> (kind 38, hostile): a floating knot of meteorite shards round a Quantum heart, born in the craters
 *       of the fallen stars. It drifts over its crater and darts at anyone who comes within fourteen blocks.</li>
 * </ul>
 */
public final class MarshintineSkyCreatures {
    private MarshintineSkyCreatures() {}

    public static final int RAM = 36, RAY = 37, SHARDLING = 38;
    public static final int MAX_RAMS = 6, MAX_RAYS = 3, MAX_SHARDLINGS = 4;
    public static final double HUNT_RANGE = 14;
    static final float SPAWN_EVERY = 3f;
    static float spawnTimer = 0f;

    public static boolean is(int kind) { return (kind >= RAM && kind <= SHARDLING) || kind == MarshintineBattleTowers.GOLEM; }   /* v0.1.101: and the Tower Golem */
    public static boolean harmless(int kind) { return kind == RAM || kind == RAY; }
    public static boolean hunts(int kind, double dist, double dy) { return kind == MarshintineBattleTowers.GOLEM ? MarshintineBattleTowers.hunts(dist, dy) : kind == SHARDLING && dist < HUNT_RANGE && Math.abs(dy) < 10; }
    public static int damage(int kind) { return kind == MarshintineBattleTowers.GOLEM ? MarshintineBattleTowers.GOLEM_HIT : kind == SHARDLING ? 4 : 0; }
    public static String deathCause(int kind) { return kind == MarshintineBattleTowers.GOLEM ? "CRUSHED BY THE TOWER GOLEM" : kind == SHARDLING ? "CUT TO RIBBONS BY A SHARDLING" : "LOST AMONG THE ISLES"; }

    public static boolean allowed(int dimension, boolean mobSpawning) { return dimension == MarshintineSky.SKY && mobSpawning; }

    // ------------------------------------------------------------------ spawning

    /** Every three seconds one creature may appear: a ram on an isle's grass, a ray in open air, a Shardling in a crater. */
    public static void tick(float dt, boolean ok, boolean hostiles, long seed, double px, double py, double pz, Random rng, MarshintineVoidRifts.World w) {
        spawnTimer -= dt;
        if (!ok || spawnTimer > 0f) return;
        spawnTimer = SPAWN_EVERY;
        int pick = rng.nextInt(3);
        if (pick == 0 && w.alive(RAM) < MAX_RAMS) { double[] at = ramSpot(seed, px, py, pz, rng, w); if (at != null) w.spawn(RAM, at[0], at[1], at[2]); }
        else if (pick == 1 && w.alive(RAY) < MAX_RAYS) { double[] at = raySpot(px, py, pz, rng, w); if (at != null) w.spawn(RAY, at[0], at[1], at[2]); }
        else if (pick == 2 && hostiles && w.alive(SHARDLING) < MAX_SHARDLINGS) { double[] at = shardSpot(seed, px, pz, rng, w); if (at != null) w.spawn(SHARDLING, at[0], at[1], at[2]); }
    }

    /** A grassy spot on an isle top within reach, its grass and open air checked, or null. */
    public static double[] ramSpot(long seed, double px, double py, double pz, Random rng, MarshintineVoidRifts.World w) {
        double a = rng.nextDouble() * Math.PI * 2, d = 16 + rng.nextDouble() * 22;
        int x = (int) Math.floor(px + Math.cos(a) * d), z = (int) Math.floor(pz + Math.sin(a) * d);
        int best = Integer.MIN_VALUE;
        for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, x, z, x, z)) {
            int[] c = MarshintineSky.column(i, x, z);
            if (c != null && Math.abs(c[1] - py) < 40 && c[1] > best) best = c[1];
        }
        if (best == Integer.MIN_VALUE) return null;
        for (int y = best + 3; y >= best - 3; y--) {
            if ((w.block(x, y, z) & 0xFF) == 1 && w.block(x, y + 1, z) == 0 && w.block(x, y + 2, z) == 0) return new double[]{x + 0.5, y + 1, z + 0.5};
        }
        return null;
    }

    /** Open air 20 to 40 blocks out, at about the player's height. */
    public static double[] raySpot(double px, double py, double pz, Random rng, MarshintineVoidRifts.World w) {
        double a = rng.nextDouble() * Math.PI * 2, d = 20 + rng.nextDouble() * 20;
        double x = px + Math.cos(a) * d, y = py + rng.nextDouble() * 16 - 4, z = pz + Math.sin(a) * d;
        for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx += 2) if (w.block((int) Math.floor(x + dx), (int) Math.floor(y + dy), (int) Math.floor(z)) != 0) return null;
        return new double[]{x, y, z};
    }

    /** Over the floor of the nearest crater within 70 blocks, or null. */
    public static double[] shardSpot(long seed, double px, double pz, Random rng, MarshintineVoidRifts.World w) {
        MarshintineStarfall.Strike best = null; double bd = 70;
        for (MarshintineStarfall.Strike s : MarshintineStarfall.strikesNear(seed, (int) px - 70, (int) pz - 70, (int) px + 70, (int) pz + 70)) {
            double d = Math.hypot(s.x() - px, s.z() - pz);
            if (d < bd) { bd = d; best = s; }
        }
        if (best == null) return null;
        double a = rng.nextDouble() * Math.PI * 2, r = rng.nextDouble() * best.r() * 0.6;
        double x = best.x() + Math.cos(a) * r, z = best.z() + Math.sin(a) * r, y = best.top() + 1;
        for (int k = 0; k < 24; k++) { int b = w.block((int) Math.floor(x), (int) Math.floor(y - 1), (int) Math.floor(z)); if (b != 0) break; y -= 1; }
        if (w.block((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)) != 0 || w.block((int) Math.floor(x), (int) Math.floor(y + 1), (int) Math.floor(z)) != 0) return null;
        return new double[]{x, y + 0.6, z};
    }

    // ------------------------------------------------------------------ how they move

    /** Moves the creature; called from MarshintineHostiles.steer in place of the usual walking. */
    public static void move(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        switch (m.kind) {
            case RAM -> graze(m, w, rng, dt);
            case RAY -> glide(m, w, rng, dt);
            case MarshintineBattleTowers.GOLEM -> MarshintineBattleTowers.golemMove(m, w, rng, px, py, pz, hunt, dt);   /* v0.1.101 */
            default -> shard(m, w, rng, px, py, pz, hunt, dt);
        }
    }

    /** Fall speed a ram's fleece allows: never faster than this. */
    public static final double FLEECE_FALL = 2.5;

    static void graze(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, float dt) {
        boolean ground = MarshintinePassiveMobs.collides(w, m.x, m.y - 0.08, m.z);
        if (!ground) {   // carried down on its fleece
            m.vy = Math.max(-FLEECE_FALL, m.vy - 9.0 * dt);
            double ny = m.y + m.vy * dt;
            if (!MarshintinePassiveMobs.collides(w, m.x, ny, m.z)) m.y = ny; else { m.y = Math.floor(m.y) + 0.001; m.vy = 0; }
            m.walkAmount = 0.3f; m.walkPhase += dt * 3f;
            return;
        }
        m.vy = 0;
        m.stateTimer -= dt;
        if (m.stateTimer <= 0f) {   // a new aim: a few blocks off, or a pause to graze
            m.stateTimer = 3f + rng.nextFloat() * 5f;
            if (rng.nextInt(3) == 0) { m.targetX = m.x; m.targetZ = m.z; m.graze = 2f; }
            else { double a = rng.nextDouble() * Math.PI * 2, d = 2 + rng.nextDouble() * 5; m.targetX = m.x + Math.cos(a) * d; m.targetZ = m.z + Math.sin(a) * d; }
        }
        m.graze = Math.max(0f, m.graze - dt);
        double dx = m.targetX - m.x, dz = m.targetZ - m.z, l = Math.hypot(dx, dz);
        if (l < 0.25) { m.walkAmount = Math.max(0f, m.walkAmount - dt * 3f); return; }
        double sp = 0.9 * MarshintineMobTuning.speed(RAM);
        double nx = m.x + dx / l * sp * dt, nz = m.z + dz / l * sp * dt;
        boolean edge = true;   // never walks off an edge on purpose: it wants ground within three blocks below
        for (int k = 1; k <= 3; k++) if (MarshintinePassiveMobs.collides(w, nx, m.y - k, nz)) { edge = false; break; }
        if (edge) { m.targetX = m.x; m.targetZ = m.z; return; }
        if (!MarshintinePassiveMobs.collides(w, nx, m.y, nz)) { m.x = nx; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(w, nx, m.y + 1.05, nz) && !MarshintinePassiveMobs.collides(w, m.x, m.y + 1.05, m.z)) { m.y += 1.0; }   // a step up
        else { m.targetX = m.x; m.targetZ = m.z; }
        float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 5f);
        m.walkAmount = Math.min(1f, m.walkAmount + dt * 3f); m.walkPhase += dt * 7f;
    }

    static void glide(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, float dt) {
        if (m.growTimer == 0f) { m.growTimer = (float) m.y; double a = rng.nextDouble() * Math.PI * 2; m.targetX = m.x - Math.cos(a) * 14; m.targetZ = m.z - Math.sin(a) * 14; }
        double ang = Math.atan2(m.z - m.targetZ, m.x - m.targetX) + 0.35;
        double tx = m.targetX + Math.cos(ang) * 14, tz = m.targetZ + Math.sin(ang) * 14, ty = m.growTimer + Math.sin(m.walkPhase * 0.08) * 3;
        double sp = 3.4, dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else { m.growTimer += 2f; m.targetX += (m.x - m.targetX) * 0.4; m.targetZ += (m.z - m.targetZ) * 0.4; }   // an isle in the way: rise, and draw the circle in
        m.vx = m.vy = m.vz = 0;
        float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 2f);
        m.headPitch = (float) Math.toDegrees(Math.atan2(-dy, Math.hypot(dx, dz))) * 0.5f;
        m.walkPhase += dt * 2.2f; m.walkAmount = 1f;
    }

    static void shard(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        if (m.growTimer == 0f) { m.growTimer = (float) m.y; m.targetX = m.x; m.targetZ = m.z; }   // home: where it was born
        m.stateTimer -= dt;
        double tx, ty, tz, sp;
        if (hunt && m.stateTimer <= 0f) { tx = px; ty = py + 0.9; tz = pz; sp = 4.2; }
        else {
            double ph = m.walkPhase * 0.05;
            tx = m.targetX + Math.sin(ph * 1.2) * 3; tz = m.targetZ + Math.cos(ph) * 3; ty = m.growTimer + 0.5 + Math.sin(ph * 2) * 0.4; sp = 1.6;
        }
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt;
        m.vx = m.vy = m.vz = 0;
        float want = (float) Math.toDegrees(Math.atan2(px - m.x, -(pz - m.z)));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 4f);
        m.walkPhase += dt * (hunt ? 14f : 6f); m.walkAmount = 1f;
        if (hunt && m.stateTimer <= 0f && Math.hypot(px - m.x, pz - m.z) < 1.5 && Math.abs(py + 0.9 - m.y) < 1.6) {
            MarshintineHostiles.attack(m, 1.2f);
            m.stateTimer = 1.4f;   // struck: drift back before the next dart
        }
    }

    // ------------------------------------------------------------------ looks (mob sheet tiles 128..136)

    public static final int T_FLEECE = 128, T_RAM_FACE = 129, T_RAM_SKIN = 130, T_HORN = 131, T_RAY_BACK = 132, T_RAY_BELLY = 133,
            T_RAY_STRIPE = 134, T_SHARD = 135, T_QUANTUM = 136;
    public static final int FIRST_TILE = 128, LAST_TILE = 136;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_FLEECE -> {   // soft cloud billows: white with blue-grey shading in the folds
                double b = Math.sin(x * 1.1 + Math.sin(y * 0.9) * 1.4) * Math.cos(y * 1.2 + x * 0.3);
                int v = (int) (236 + b * 12 + n * 8);
                yield MarshintineHostileModels.rgb(v - 6, v - 2, Math.min(255, v + 6));
            }
            case T_RAM_FACE -> {   // a calm dark-grey face, pale gold eyes, a soft nose
                boolean eye = (Math.abs(x - 4) <= 1 && (y == 6 || y == 7)) || (Math.abs(x - 11) <= 1 && (y == 6 || y == 7));
                boolean pupil = (x == 4 || x == 11) && y == 6;
                boolean nose = y >= 11 && y <= 13 && Math.abs(x - 7.5) < 2.2;
                int v = (int) (70 + n * 14);
                yield pupil ? MarshintineHostileModels.rgb(40, 30, 20) : eye ? MarshintineHostileModels.rgb(236, 210, 120) : nose ? MarshintineHostileModels.rgb(v + 40, v + 26, v + 30) : MarshintineHostileModels.rgb(v, v, v + 8);
            }
            case T_RAM_SKIN -> { int v = (int) (74 + n * 14); yield MarshintineHostileModels.rgb(v, v, v + 8); }
            case T_HORN -> {   // ridged gold horn
                boolean ridge = y % 3 == 0;
                int v = (int) ((ridge ? 180 : 220) + n * 20);
                yield MarshintineHostileModels.rgb(v, (int) (v * 0.82), (int) (v * 0.42));
            }
            case T_RAY_BACK -> {   // pale sky-blue with faint lighter mottles
                double mo = MarshintineHostileModels.vn(x * 0.35, y * 0.35, 131);
                yield MarshintineHostileModels.rgb((int) (120 + mo * 40 + n * 10), (int) (170 + mo * 40 + n * 10), (int) (224 + mo * 20));
            }
            case T_RAY_BELLY -> MarshintineHostileModels.rgb((int) (230 + n * 16), (int) (238 + n * 12), 250);
            case T_RAY_STRIPE -> {   // a band of zephyrite blue
                boolean band = y >= 5 && y <= 10;
                yield band ? MarshintineHostileModels.rgb(50, (int) (130 + n * 30), 240) : texel(T_RAY_BACK, x, y, n);
            }
            case T_SHARD -> {   // glassy meteorite: black with rusty and steel glints
                double g = n;
                yield g > 0.92 ? MarshintineHostileModels.rgb(170, 176, 196) : g < 0.08 ? MarshintineHostileModels.rgb(110, 60, 36) : MarshintineHostileModels.rgb((int) (40 + (y % 4) * 6 + n * 10), (int) (36 + n * 8), (int) (44 + n * 12));
            }
            case T_QUANTUM -> {   // the heart: cyan and magenta checks
                boolean c = ((x / 4) + (y / 4)) % 2 == 0;
                yield c ? MarshintineHostileModels.rgb(70, (int) (230 + n * 25), 230) : MarshintineHostileModels.rgb((int) (220 + n * 30), 80, 240);
            }
            default -> MarshintineHostileModels.rgb(255, 0, 255);
        };
    }

    // ------------------------------------------------------------------ models

    public static void draw(MarshintineGameApp.MobEntity m) {
        switch (m.kind) {
            case RAM -> drawRam(m);
            case RAY -> drawRay(m);
            case MarshintineBattleTowers.GOLEM -> MarshintineBattleTowers.drawGolem(m);   /* v0.1.101 */
            default -> drawShard(m);
        }
    }

    /** A round cloud of fleece on four dark legs, a grey face, and gold horns curling back round the ears. */
    static void drawRam(MarshintineGameApp.MobEntity m) {
        float sw = (float) Math.sin(m.walkPhase) * 28f * m.walkAmount, graze = m.graze > 0 ? 35f : 0f;
        for (int k = 0; k < 4; k++) {   // legs
            float lx = k % 2 == 0 ? -0.17f : 0.17f, lz = k < 2 ? -0.28f : 0.28f, swing = (k == 0 || k == 3) ? sw : -sw;
            glPushMatrix(); glTranslatef(lx, 0.42f, lz); glRotatef(swing, 1, 0, 0);
            MarshintineHostileModels.box(-0.06f, -0.42f, -0.06f, 0.06f, 0f, 0.06f, T_RAM_SKIN);
            glPopMatrix();
        }
        MarshintineHostileModels.box(-0.32f, 0.38f, -0.46f, 0.32f, 0.86f, 0.46f, T_FLEECE);   // the body
        MarshintineHostileModels.box(-0.26f, 0.8f, -0.38f, 0.26f, 0.96f, 0.3f, T_FLEECE);     // a billow on top
        MarshintineHostileModels.box(-0.36f, 0.48f, -0.2f, -0.3f, 0.78f, 0.24f, T_FLEECE);     // and at the flanks
        MarshintineHostileModels.box(0.3f, 0.48f, -0.2f, 0.36f, 0.78f, 0.24f, T_FLEECE);
        glPushMatrix(); glTranslatef(0, 0.78f, -0.46f); glRotatef(graze, 1, 0, 0);   // head, lowered when grazing
        MarshintineHostileModels.face(-0.15f, -0.18f, -0.3f, 0.15f, 0.12f, 0f, T_RAM_FACE, T_RAM_SKIN, T_FLEECE);
        MarshintineHostileModels.box(-0.17f, 0.08f, -0.22f, 0.17f, 0.2f, -0.02f, T_FLEECE);   // a fleece cap
        for (int side = -1; side <= 1; side += 2) {   // horns in three turns
            glPushMatrix(); glTranslatef(side * 0.15f, 0.06f, -0.1f);
            MarshintineHostileModels.box(side > 0 ? 0f : -0.1f, -0.04f, -0.05f, side > 0 ? 0.1f : 0f, 0.06f, 0.08f, T_HORN);
            MarshintineHostileModels.box(side > 0 ? 0.06f : -0.14f, -0.14f, 0.04f, side > 0 ? 0.14f : -0.06f, 0.02f, 0.12f, T_HORN);
            MarshintineHostileModels.box(side > 0 ? 0.02f : -0.1f, -0.2f, -0.06f, side > 0 ? 0.1f : -0.02f, -0.1f, 0.06f, T_HORN);
            glPopMatrix();
        }
        glPopMatrix();
    }

    /** A wide flat ray in sky blue with a zephyrite band, wingtips rippling slowly, a long thin tail. */
    static void drawRay(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase;
        glPushMatrix(); glTranslatef(0, 0.4f, 0); glScalef(1.6f, 1.6f, 1.6f); glRotatef(m.headPitch, 1, 0, 0);
        MarshintinePassiveMobs.boxT(-0.34f, -0.07f, -0.55f, 0.34f, 0.07f, 0.45f, T_RAY_STRIPE, T_RAY_BELLY, T_RAY_BACK, T_RAY_BACK, T_RAY_BACK);
        for (int side = -1; side <= 1; side += 2) {
            float beat = (float) Math.sin(t) * 16f, lag = (float) Math.sin(t - 1.0) * 14f;
            glPushMatrix(); glTranslatef(side * 0.34f, 0, 0); glRotatef(side * beat, 0, 0, 1);
            MarshintinePassiveMobs.boxT(side > 0 ? 0f : -0.75f, -0.035f, -0.42f, side > 0 ? 0.75f : 0f, 0.035f, 0.32f, T_RAY_STRIPE, T_RAY_BELLY, T_RAY_BACK, T_RAY_BACK, T_RAY_BACK);
            glTranslatef(side * 0.75f, 0, 0); glRotatef(side * lag, 0, 0, 1);
            MarshintinePassiveMobs.boxT(side > 0 ? 0f : -0.5f, -0.025f, -0.26f, side > 0 ? 0.5f : 0f, 0.025f, 0.12f, T_RAY_BACK, T_RAY_BELLY, T_RAY_BACK, T_RAY_BACK, T_RAY_BACK);
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0, 0, 0.45f); glRotatef((float) Math.sin(t * 0.6) * 15f, 0, 1, 0);
        MarshintineHostileModels.box(-0.025f, -0.025f, 0f, 0.025f, 0.025f, 1.0f, T_RAY_BACK);
        glPopMatrix();
        glPopMatrix();
    }

    /** Seven meteorite shards turning round a glowing Quantum heart, flaring out as it strikes. */
    static void drawShard(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase, hit = MarshintineHostileModels.strike(m);
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = 1f;
        glPushMatrix(); glTranslatef(0, 0.6f, 0);
        glPushMatrix(); glRotatef(t * 20f, 0, 1, 0); glRotatef(t * 13f, 1, 0, 0);
        MarshintineHostileModels.box(-0.12f, -0.12f, -0.12f, 0.12f, 0.12f, 0.12f, T_QUANTUM);
        glPopMatrix();
        MarshintinePassiveMobs.light = Math.max(saved, 0.6f);
        float spread = 0.34f + hit * 0.25f;
        for (int k = 0; k < 7; k++) {
            double a = k * (Math.PI * 2 / 7) + t * 0.35, tilt = Math.sin(k * 1.7) * 0.6;
            glPushMatrix();
            glTranslatef((float) (Math.cos(a) * spread), (float) (Math.sin(tilt + t * 0.2) * 0.22), (float) (Math.sin(a) * spread));
            glRotatef((float) Math.toDegrees(a), 0, 1, 0); glRotatef(35f + k * 11f, 0, 0, 1);
            MarshintineHostileModels.box(-0.05f, -0.16f, -0.04f, 0.05f, 0.16f, 0.04f, T_SHARD);
            glPopMatrix();
        }
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
    }
}
