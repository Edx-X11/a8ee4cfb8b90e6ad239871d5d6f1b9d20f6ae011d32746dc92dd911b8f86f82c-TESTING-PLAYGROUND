package xyz.etworks.marshintine;

import org.lwjgl.BufferUtils;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * Passive mobs: Highland Baa (sheep), Highland Coo (shaggy cattle) and night Wisps.
 * Written from scratch. Behaviour follows the familiar sandbox pattern: idle, graze, wander to a
 * nearby spot, step up single blocks, avoid ledges deeper than 3 blocks and open water, follow a
 * player holding wheat or heather, and walk back out into the open when stuck under a roof.
 * Models are textured boxes with a small texture sheet generated at start-up (no image files).
 */
public final class MarshintinePassiveMobs {
    private MarshintinePassiveMobs() {}

    public static final int BAA = 0, COO = 1, WISP = 2, ELDER_COO = 3, CHICKEN = 4, DUCK = 5;
    /** Items birds dropped this frame (eggs): {item id, x*1000, y*1000, z*1000}; the game turns them into drops. */
    public static final java.util.List<double[]> pendingDrops = new java.util.ArrayList<>();
    public static boolean isBird(int kind) { return kind == CHICKEN || kind == DUCK; }
    /** Seconds between eggs: 5 to 10 minutes. */
    public static float nextEggTime(Random rng) { return 300f + rng.nextFloat() * 300f; }
    /** Ultra Elder Coo (v0.1.5): drawn this much bigger than a Coo. */
    public static final float ELDER_SCALE = 1.8f;
    /** Damage an angry Ultra Elder Coo dealt the player this frame (the game applies and clears it). */
    public static int pendingPlayerDamage = 0;
    /** The mob that last hurt the player (tamed wolves go after it). */
    public static MarshintineGameApp.MobEntity lastAttacker = null;
    /** Every mob in the world this frame (wolf packs and targets need it). */
    public static java.util.List<MarshintineGameApp.MobEntity> worldMobs = java.util.List.of();
    /** Birds whose wings beat when they fall. */
    public static boolean flaps(int kind) { return kind == CHICKEN || kind == DUCK || kind == MarshintineWildlife.PUFFIN; }
    static final int IDLE = 0, WANDER = 1, GRAZE = 2, FOLLOW = 3;
    static final float WIDTH = 0.45f;

    // ------------------------------------------------------------------ behaviour

    public static void tick(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng,
                            double px, double py, double pz, int heldItem, float dt) {
        if (m.kind == WISP) { tickWisp(m, w, rng, dt); return; }
        if (m.baby && (m.growTimer -= dt) <= 0f) m.baby = false;
        if (isBird(m.kind) && !m.baby) {   // birds lay an egg every 5..10 minutes (v0.1.5)
            if (m.eggTimer < 0) m.eggTimer = nextEggTime(rng);
            m.eggTimer -= dt * (MarshintineMinds.roosting(m) ? MarshintineMinds.ROOST_LAY : 1f);   /* v0.1.259 a hen at roost lays sooner */
            if (m.eggTimer <= 0f) { m.eggTimer = nextEggTime(rng); if (!MarshintineIndustry.layInNest(w, m.x, m.y, m.z)) pendingDrops.add(new double[]{154, m.x, m.y + 0.3, m.z}); }   /* v0.1.263 into a nest box near, if any */
        }

        // Wildlife (v0.1.5) steers itself; jellyfish move entirely on their own
        double wildSpeed = 1.0;
        MarshintineBreeding.held = heldItem;
        if (MarshintineLeads.undead(m.kind) && !m.bond) wildSpeed = MarshintineLeads.steer(m, px, py, pz);   /* v0.1.202 a ridden steed hunts you */
        else if (m.kind == MarshintineGoats.GOAT) wildSpeed = MarshintineGoats.steer(m, w, rng, px, py, pz, dt);   /* v0.1.210 feral goats */
        else if (MarshintineFauna.owns(m.kind)) { wildSpeed = MarshintineFauna.steer(m, w, rng, px, py, pz, dt); if (wildSpeed < 0) return; }   /* v0.1.203 */
        else if (MarshintineWildlife.isWild(m.kind)) {
            wildSpeed = MarshintineWildlife.steer(m, w, rng, worldMobs, px, py, pz, dt);
            if (wildSpeed < 0) return;
        } else if (MarshintineBosses.isBoss(m.kind)) {        // v0.1.9 bosses of the Misty Veil
            wildSpeed = MarshintineBosses.steer(m, w, rng, px, py, pz, dt);
            if (wildSpeed < 0) return;
        } else if (MarshintineHostiles.isHostile(m.kind)) {   // v0.1.6 hostile creatures
            wildSpeed = MarshintineHostiles.steer(m, w, rng, px, py, pz, dt);
            if (wildSpeed < 0) return;
        } else m.driven = false;
        MarshintineMinds.Mind mind = !m.driven && MarshintineMinds.applies(m) ? MarshintineMinds.think(m, w, rng, worldMobs, px, py, pz, dt) : null;   /* v0.1.219 Highland Minds: needs, senses, memory, moods */
        if (mind != null) wildSpeed *= mind.speed();
        // Tempted by wheat (155 in the registry), heather (100) or apples (24) within 8 blocks
        double dpx = px - m.x, dpz = pz - m.z, dist = Math.hypot(dpx, dpz);
        boolean tempting = !MarshintineHostiles.isHostile(m.kind) && (MarshintineBreeding.tempts(m, heldItem) && dist < 8 && Math.abs(py - m.y) < 3 || MarshintineGoats.called(m));   /* v0.1.210 or a horn called it */   /* v0.1.203 each animal follows its own foods */
        if (mind != null && mind.fleeing() && mind.trust < 0.6f) tempting = false;   /* v0.1.219 too frightened for food */
        if (tempting && mind != null) MarshintineMinds.tempted(m, dt);
        // The Ultra Elder Coo is calm until struck; then it charges for a while and butts the player (v0.1.5)
        if (m.kind == ELDER_COO) {
            if (m.timer > 0) m.timer = Math.max(0f, m.timer - dt);
            if (m.hurtTimer > 0.3f) m.timer = 12f;
            if (m.timer > 0 && dist < 24) {
                tempting = false; m.state = FOLLOW; m.targetX = px; m.targetZ = pz;
                m.attackCooldown = Math.max(0f, m.attackCooldown - dt);
                if (dist < 1.9 && Math.abs(py - m.y) < 2.2 && m.attackCooldown <= 0f) { m.attackCooldown = 1.2f; pendingPlayerDamage += 3; lastAttacker = m; m.vy = Math.max(m.vy, 3.0); }
            }
        }
        if (tempting) { m.state = FOLLOW; m.targetX = px; m.targetZ = pz; }
        else if (m.state == FOLLOW && !m.driven && !(m.kind == ELDER_COO && m.timer > 0)) { m.state = IDLE; m.stateTimer = 1f; }

        m.stateTimer -= dt;
        if (!m.driven && m.state != FOLLOW && m.stateTimer <= 0f && (mind == null || !MarshintineMinds.pick(m, mind, w, rng))) pickNextState(m, w, rng);

        // Steering
        double speed = 0;
        if (m.state == WANDER || m.state == FOLLOW) {
            double tx = m.targetX - m.x, tz = m.targetZ - m.z, td = Math.hypot(tx, tz);
            double stopAt = m.state == FOLLOW ? (m.pathActive ? 0.12 : 2.0) : 0.4;   // v0.1.67: a waypoint is walked right up to
            if (td > stopAt) {
                float want = (float) Math.toDegrees(Math.atan2(tx, -tz));
                m.yaw = approachAngle(m.yaw, want, 270f * dt);
                speed = (m.kind == COO ? 1.15 : 1.25) * (m.state == FOLLOW ? 1.25 : 1.0) * (m.baby ? 1.2 : 1.0) * MarshintineMobTuning.speed(m.kind) * wildSpeed;
            } else if (m.state == WANDER) { m.state = IDLE; m.stateTimer = 1f + rng.nextFloat() * 3f; }
        }
        if (m.state == GRAZE) {
            m.graze = Math.min(1f, m.graze + dt * 3f);
            if (m.stateTimer < 0.4f && m.kind == BAA && m.sheared) eatGrass(m, w, rng);
        } else m.graze = Math.max(0f, m.graze - dt * 3f);
        if (mind != null && mind.asleep) m.graze = Math.max(m.graze, 0.5f);   /* v0.1.219 asleep: head down */

        // Head looks at a nearby player
        if (!MarshintineHostiles.isHostile(m.kind)) {   // v0.1.67: monsters turn their own heads (MarshintineHostiles.look)
            float lookTarget = 0f;
            if (dist < 6) lookTarget = clampAngle(wrap((float) Math.toDegrees(Math.atan2(dpx, -dpz)) - m.yaw), 45f);
            m.headYaw = approachAngle(m.headYaw, lookTarget, 180f * dt);
        }

        // Movement with collision, step-up and edge avoidance
        double rad = Math.toRadians(m.yaw);
        double mx = Math.sin(rad) * speed * dt, mz = -Math.cos(rad) * speed * dt;
        if (speed > 0) {
            if (!MarshintineWildlife.surfaceSwimmer(m.kind) && !(m.driven && m.pathDrop) && unsafeAhead(w, m.x + Math.sin(rad) * 0.8, m.y, m.z - Math.cos(rad) * 0.8)) {
                if (m.driven) { mx = mz = 0; m.pathTimer = 0f; }   // v0.1.67: a hunter stops at the edge and plans a way down, no spinning
                else { m.yaw += 90f + rng.nextFloat() * 90f; m.state = IDLE; m.stateTimer = 0.5f; mx = mz = 0; }
            }
        }
        // Knockback from a hit (v0.1.4): slides with collision and dies away quickly
        if (Math.abs(m.vx) + Math.abs(m.vz) > 0.02) {
            double kx = m.vx * dt, kz = m.vz * dt;
            if (!collides(w, m.x + kx, m.y, m.z)) m.x += kx;
            if (!collides(w, m.x, m.y, m.z + kz)) m.z += kz;
            double damp = Math.exp(-7.0 * dt); m.vx *= damp; m.vz *= damp;
        } else { m.vx = 0; m.vz = 0; }
        if (m.hurtTimer > 0) m.hurtTimer = Math.max(0f, m.hurtTimer - dt);
        double sx = m.x, sz = m.z;
        // never let the body centre step out over water, magma or a deep drop (also stops edge sliding)
        boolean guard = m.onGround;
        guard &= !MarshintineWildlife.surfaceSwimmer(m.kind);   // ducks, puffins and seals happily walk into water
        guard &= !(m.driven && m.pathDrop);                      // v0.1.67: a planned drop of up to three blocks
        if (mx != 0 && !collides(w, m.x + mx, m.y, m.z) && !(guard && unsafeStep(w, m.x, m.x + mx, m.y, m.z, m.z))) m.x += mx;
        if (mz != 0 && !collides(w, m.x, m.y, m.z + mz) && !(guard && unsafeStep(w, m.x, m.x, m.y, m.z, m.z + mz))) m.z += mz;
        double wanted = Math.hypot(mx, mz), got = Math.hypot(m.x - sx, m.z - sz);
        boolean moved = got > 1e-6;
        boolean blocked = wanted > 0 && got < wanted * 0.5;
        if (blocked && m.kind == MarshintineWildlife.DEER && m.driven) {   // a fleeing deer swerves round trees (v0.1.5), trying the other side if still stuck
            if (m.flap == 0) m.flap = 1;
            if (m.timer > 0 && m.timer < 0.6f) m.flap = -m.flap;
            if (m.timer <= 0 || m.timer < 0.6f) m.timer = 1.2f;
        }
        if (blocked && m.onGround) {
            // one block in the way with room above it: hop up; otherwise give up on this target
            double lx = Math.sin(rad) * 0.6, lz = -Math.cos(rad) * 0.6;
            if (!collides(w, m.x + lx, m.y + 1.05, m.z + lz) && collides(w, m.x + lx, m.y, m.z + lz) && !fenceIn(w, m.x + lx, m.y, m.z + lz)) m.vy = 8.4;   // v0.1.5: 7.0 only reached 0.875 blocks
            else if (m.state != FOLLOW) { m.yaw += 90f + rng.nextFloat() * 90f; m.state = IDLE; m.stateTimer = 0.6f + rng.nextFloat(); }
            else if (m.driven) m.pathTimer = 0f;   // v0.1.67: blocked on the way: plan again now
        }

        // Gravity, or classic swimming in water (v0.1.5): mobs paddle up to keep their head out and hop onto shores
        boolean swim = !m.isWisp && wetAt(w, m.x, m.y + 0.4, m.z);
        if (MarshintineWildlife.surfaceSwimmer(m.kind) && (swim || wetAt(w, m.x, m.y - 0.1, m.z))) {
            // ducks sit on the water with their body half under, bobbing (Y 64 on lochs and the sea)
            int top = (int) Math.floor(m.y + 0.4);
            while (top > InfiniteChunkWorld.MIN_Y && !wetAt(w, m.x, top, m.z)) top--;
            while (wetAt(w, m.x, top + 1, m.z) && top < InfiniteChunkWorld.MAX_Y - 1) top++;
            double target = top + 1 - 0.28 + Math.sin(m.walkPhase * 0.5 + m.x) * 0.02;
            m.vy += (target - m.y) * 24.0 * dt; m.vy *= Math.exp(-6.0 * dt);
            if (blocked) m.vy = MarshintineSurvival.BREACH_HOP_VY * 0.8;
            m.onGround = true;
        } else if (flaps(m.kind) && !m.onGround && m.vy < 0) {
            // a falling bird flaps: slow descent and no fall damage
            m.vy = Math.max(m.vy - 22.0 * dt, -2.2);
            m.flap += dt * 30f;
        } else if (swim) {
            m.vy = MarshintineSurvival.swimVy(m.vy, wetAt(w, m.x, m.y + 0.85, m.z), dt);
            if (blocked) m.vy = MarshintineSurvival.BREACH_HOP_VY;
        } else m.vy -= 22.0 * dt;
        double ny = m.y + m.vy * dt;
        if (collides(w, m.x, ny, m.z)) {
            if (m.vy < 0) { double base = Math.floor(ny); m.y = !collides(w, m.x, base + 0.5, m.z) ? base + 0.5 : base + 1.0; m.onGround = true; } // land on top of the block (v0.1.155: or a natural slab)
            m.vy = 0;
        } else { m.y = ny; m.onGround = false; }

        float targetWalk = (moved && m.onGround) ? 1f : 0f;
        m.walkAmount += (targetWalk - m.walkAmount) * Math.min(1f, dt * 8f);
        m.walkPhase += dt * 9f * m.walkAmount;
        m.bodyYaw = approachAngle(m.bodyYaw, m.yaw, 360f * dt);
    }

    static boolean wetAt(InfiniteChunkWorld w, double x, double y, double z) {
        int by = (int) Math.floor(y);
        if (by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) return false;
        int b = w.getBlock((int) Math.floor(x), by, (int) Math.floor(z)) & 0xFF;
        return b == 6 || MarshintineWaterlogging.isWaterlogged(b);
    }

    private static void pickNextState(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng) {
        // Stuck under a roof (cave, overhang)? Head for an open-sky spot first.
        if (MarshintineTerrainRenderer.hasRoofAbove(w, m.x, m.y + 1.2, m.z)) {
            for (int i = 0; i < 10; i++) {
                double tx = m.x + rng.nextInt(20) - 10, tz = m.z + rng.nextInt(20) - 10;
                if (!MarshintineTerrainRenderer.hasRoofAbove(w, tx, m.y + 1.2, tz)) {
                    m.state = WANDER; m.targetX = tx; m.targetZ = tz; m.stateTimer = 10f; return;
                }
            }
        }
        int r = rng.nextInt(10);
        if (r < 4) { m.state = IDLE; m.stateTimer = 2f + rng.nextFloat() * 4f; }
        else if (r < 6 && standingOnGrass(w, m)) { m.state = GRAZE; m.stateTimer = 1.5f + rng.nextFloat() * 2f; }
        else {
            m.state = WANDER; m.stateTimer = 8f;
            m.targetX = m.x + (rng.nextDouble() - 0.5) * 14; m.targetZ = m.z + (rng.nextDouble() - 0.5) * 14;
        }
    }

    private static void eatGrass(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng) {
        int bx = (int) Math.floor(m.x), by = (int) Math.floor(m.y - 0.1), bz = (int) Math.floor(m.z);
        if (w.getBlockIfLoaded(bx, by, bz) == 1) { w.setBlock(bx, by, bz, (byte) 2); m.sheared = false; }
    }

    private static boolean standingOnGrass(InfiniteChunkWorld w, MarshintineGameApp.MobEntity m) {
        return w.getBlockIfLoaded((int) Math.floor(m.x), (int) Math.floor(m.y - 0.1), (int) Math.floor(m.z)) == 1;
    }

    private static void tickWisp(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, float dt) {
        m.stateTimer -= dt;
        if (m.stateTimer <= 0f) { m.stateTimer = 2f + rng.nextFloat() * 3f; m.yaw = rng.nextFloat() * 360f; }
        double rad = Math.toRadians(m.yaw);
        double nx = m.x + Math.sin(rad) * 0.8 * dt, nz = m.z - Math.cos(rad) * 0.8 * dt;
        if (!collides(w, nx, m.y, nz)) { m.x = nx; m.z = nz; } else m.yaw += 120f;
        m.walkPhase += dt;
        m.y += Math.sin(m.walkPhase * 1.7) * 0.25 * dt;
    }

    /** Ledge deeper than 3 blocks, open water or magma ahead. */
    /** True when a move takes the body centre from a safe column into an unsafe one (a hop up counts as safe). */
    private static boolean unsafeStep(InfiniteChunkWorld w, double x0, double x1, double y, double z0, double z1) {
        if ((int) Math.floor(x0) == (int) Math.floor(x1) && (int) Math.floor(z0) == (int) Math.floor(z1)) return false;
        if (solid(w.getBlockIfLoaded((int) Math.floor(x1), (int) Math.floor(y), (int) Math.floor(z1)))) return false;
        return unsafeAhead(w, x1, y, z1);
    }

    private static boolean unsafeAhead(InfiniteChunkWorld w, double x, double y, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        for (int d = 0; d <= 3; d++) {
            byte b = w.getBlockIfLoaded(bx, by - 1 - d, bz);
            if (b == 6 || b == 39 || b == 42) return true;
            if (solid(b)) return false;
        }
        return true;
    }

    static boolean solid(byte b) {
        if (!MarshintineBlockProps.hasCollision(b)) return false; // plants never block mobs
        int d = MarshintineWaterlogging.dryOf(b);
        return MarshintineMeshBuilder.isCutOccluder((byte) d) || d == 65 || d == 66 || d == 67 || d == 68 || d == 22 || d == 179;
    }

    /** v0.1.262 a fence, wall or shut gate where the body would stand: too tall to hop, as for you. */
    static boolean fenceIn(InfiniteChunkWorld w, double x, double y, double z) {
        int x0 = (int) Math.floor(x - WIDTH), x1 = (int) Math.floor(x + WIDTH), z0 = (int) Math.floor(z - WIDTH), z1 = (int) Math.floor(z + WIDTH), by = (int) Math.floor(y);
        for (int bx = x0; bx <= x1; bx++) for (int bz = z0; bz <= z1; bz++) {
            int b = w.getBlockIfLoaded(bx, by, bz) & 0xFF;
            if (MarshintineConnectShapes.isFence(b) || MarshintineConnectShapes.isWall(b) || MarshintineWaterlogging.dryOf((byte) b) == MarshintineConnectShapes.FENCE_GATE) return true;
        }
        return false;
    }
    /** Body box (WIDTH wide, 1.2 tall) intersects a solid or unloaded block. */
    static boolean collides(InfiniteChunkWorld w, double x, double y, double z) {
        int x0 = (int) Math.floor(x - WIDTH), x1 = (int) Math.floor(x + WIDTH);
        int z0 = (int) Math.floor(z - WIDTH), z1 = (int) Math.floor(z + WIDTH);
        int y0 = (int) Math.floor(y), y1 = (int) Math.floor(y + 1.2);
        for (int bx = x0; bx <= x1; bx++) for (int bz = z0; bz <= z1; bz++) {
            if (!w.isAreaLoaded(bx, bz, 0)) return true;
            for (int by = y0; by <= y1; by++) {
                if (by < InfiniteChunkWorld.MIN_Y) return true;
                byte b = w.getBlockIfLoaded(bx, by, bz);
                if ((b & 0xFF) == MarshintineNaturalSlabs.HOST && MarshintineNaturalSlabs.isMeta(w.getMeta(bx, by, bz))) { if (y < by + MarshintineNaturalSlabs.HEIGHT - 1e-6) return true; continue; }   /* v0.1.155 half a block */
                if (solid(b)) return true;
            }
        }
        return false;
    }

    static float wrap(float a) { a %= 360f; if (a > 180f) a -= 360f; if (a < -180f) a += 360f; return a; }
    static float clampAngle(float a, float lim) { return Math.max(-lim, Math.min(lim, a)); }
    static float approachAngle(float cur, float target, float maxStep) {
        float d = wrap(target - cur);
        return cur + Math.max(-maxStep, Math.min(maxStep, d));
    }

    // ------------------------------------------------------------------ texture sheet

    private static int texId = 0;
    // 8 x 8 grid of 16 px tiles in a 128 px sheet
    static final int T_WOOL = 0, T_SKIN = 1, T_DARK = 2, T_HAIR = 3, T_HAIR_LIGHT = 4, T_HORN = 5, T_MUZZLE = 6, T_EYE = 7, T_WISP = 8, T_HOOF = 9,
            T_FEATHER = 10, T_FEATHER_CREAM = 11, T_COMB = 12, T_BEAK = 13, T_DUCK_HEAD = 14, T_DUCK_BREAST = 15, T_DUCK_WING = 16, T_DUCK_BODY = 17,
            T_DUCK_BILL = 18, T_CHICK = 19, T_WOLF = 20, T_WOLF_LIGHT = 21, T_COLLAR_RED = 22, T_COLLAR_PURPLE = 23, T_COLLAR_YELLOW = 24,
            T_EYE_RED = 25, T_DEER = 26, T_DEER_LIGHT = 27, T_PUFFIN = 28, T_SEAL = 29, T_JELLY = 30, T_PUFFIN_BEAK = 31;

    static int ensureTexture() {
        if (texId != 0) return texId;
        int S = 128, H = S * ROWS / 8;
        int[] px = sheetPixels();
        ByteBuffer buf = BufferUtils.createByteBuffer(S * H * 4);
        for (int p : px) { buf.put((byte) (p >> 16)); buf.put((byte) (p >> 8)); buf.put((byte) p); buf.put((byte) (p >>> 24)); }
        buf.flip();
        texId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, S, H, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        return texId;
    }
    /** v0.1.210 the creature sheet's pixels (ARGB, 128 wide, 8 x 32 tiles of 16 px), painted without GL so it can be saved. */
    public static int[] sheetPixels() {
        int S = 128, H = S * ROWS / 8;   // v0.1.67: 8 x 16 tiles (the monsters' detailed tiles are 64..127)
        int[] px = new int[S * H];
        Random r = new Random(7331);
        for (int t = 0; t < 32; t++) {
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                double n = r.nextDouble();
                int c;
                switch (t) {
                    case T_WOOL -> { // creamy curls: soft rings of shade
                        double curl = Math.sin((x + (y % 4) * 2) * 1.6) * Math.cos(y * 1.7);
                        int v = (int) (226 + curl * 14 + n * 10);
                        c = rgb(v, v - 4, v - 14);
                    }
                    case T_SKIN -> c = rgb((int) (206 + n * 14), (int) (176 + n * 12), (int) (156 + n * 10));
                    case T_DARK -> c = rgb((int) (38 + n * 10), (int) (32 + n * 8), (int) (34 + n * 8));
                    case T_HAIR -> { // shaggy ginger: vertical strands
                        double strand = Math.sin(x * 2.3 + Math.sin(y * 0.7) * 1.5);
                        c = rgb((int) (172 + strand * 22 + n * 14), (int) (88 + strand * 12 + n * 8), (int) (42 + n * 8));
                    }
                    case T_HAIR_LIGHT -> {
                        double strand = Math.sin(x * 2.1 + y * 0.3);
                        c = rgb((int) (206 + strand * 18 + n * 10), (int) (124 + strand * 12), (int) (62 + n * 8));
                    }
                    case T_HORN -> { int v = (int) (226 - y * 3 + n * 8); c = rgb(v, v - 8, v - 34); }
                    case T_MUZZLE -> c = rgb((int) (214 + n * 10), (int) (150 + n * 10), (int) (140 + n * 10));
                    case T_EYE -> c = (x > 3 && x < 12 && y > 3 && y < 12) ? rgb(24, 18, 22) : rgb(236, 232, 226);
                    case T_WISP -> { double d = Math.hypot(x - 7.5, y - 7.5) / 8.0; int a = (int) Math.max(0, 255 * (1 - d)); c = argb(a, 250, 150, 210); }
                    case T_FEATHER -> { double f = Math.sin(x * 1.3 + y * 2.1); c = rgb((int) (244 + f * 6 - n * 6), (int) (241 + f * 6 - n * 6), (int) (232 - n * 8)); }
                    case T_FEATHER_CREAM -> { double f = Math.sin(y * 1.9); c = rgb((int) (232 + f * 8), (int) (220 + f * 8), (int) (190 + n * 10)); }
                    case T_COMB -> c = rgb((int) (196 + n * 30), (int) (36 + n * 12), (int) (42 + n * 10));
                    case T_BEAK -> c = rgb((int) (232 + n * 16), (int) (150 + n * 20), (int) (48 + n * 10));
                    case T_DUCK_HEAD -> { double s2 = Math.sin(x * 0.8 + y * 0.5); c = rgb((int) (22 + n * 10), (int) (110 + s2 * 26 + n * 14), (int) (70 + s2 * 18)); }
                    case T_DUCK_BREAST -> c = rgb((int) (128 + n * 18), (int) (66 + n * 10), (int) (40 + n * 8));
                    case T_DUCK_WING -> { boolean bar = y == 6 || y == 7; c = bar ? rgb(70, 88, 170) : rgb((int) (96 + n * 14), (int) (104 + n * 14), (int) (114 + n * 12)); }
                    case T_DUCK_BODY -> c = rgb((int) (170 + n * 16), (int) (160 + n * 14), (int) (146 + n * 12));
                    case T_DUCK_BILL -> c = rgb((int) (230 + n * 14), (int) (196 + n * 16), (int) (60 + n * 12));
                    case T_CHICK -> c = rgb((int) (246 + n * 8), (int) (220 + n * 16), (int) (96 + n * 20));
                    case T_WOLF -> { double s3 = Math.sin(x * 1.7 + y * 0.9); c = rgb((int) (128 + s3 * 14 + n * 14), (int) (126 + s3 * 12 + n * 12), (int) (122 + s3 * 10 + n * 12)); }
                    case T_WOLF_LIGHT -> c = rgb((int) (214 + n * 14), (int) (208 + n * 14), (int) (196 + n * 12));
                    case T_COLLAR_RED -> c = (y == 0 || y == 15) ? rgb(120, 20, 28) : rgb((int) (200 + n * 20), 40, 48);
                    case T_COLLAR_PURPLE -> c = (y == 0 || y == 15) ? rgb(70, 30, 96) : rgb((int) (140 + n * 20), 74, 186);
                    case T_COLLAR_YELLOW -> c = (y == 0 || y == 15) ? rgb(150, 120, 20) : rgb(236, (int) (200 + n * 20), 60);
                    case T_EYE_RED -> c = (x > 3 && x < 12 && y > 3 && y < 12) ? rgb(236, 40, 40) : rgb(60, 14, 14);
                    case T_DEER -> { double s4 = Math.sin(y * 1.3 + x * 0.4); c = rgb((int) (150 + s4 * 10 + n * 14), (int) (82 + s4 * 6 + n * 8), (int) (46 + n * 8)); }
                    case T_DEER_LIGHT -> c = rgb((int) (222 + n * 12), (int) (196 + n * 12), (int) (162 + n * 10));
                    case T_PUFFIN -> c = rgb((int) (30 + n * 12), (int) (30 + n * 12), (int) (36 + n * 12));
                    case T_SEAL -> { boolean spot = ((x * 7 + y * 11) % 13) == 0; c = spot ? rgb(80, 84, 92) : rgb((int) (138 + n * 14), (int) (142 + n * 14), (int) (150 + n * 12)); }
                    case T_JELLY -> { double d = Math.hypot(x - 7.5, y - 7.5) / 8.0; int a = (int) Math.max(60, 230 * (1 - d * 0.7)); c = argb(a, (int) (160 + 90 * (1 - d)), 220, 250); }
                    case T_PUFFIN_BEAK -> c = (x % 5 == 0) ? rgb(240, 200, 60) : rgb((int) (226 + n * 20), 90, 40);
                    default -> c = rgb((int) (58 + n * 10), (int) (46 + n * 8), (int) (40 + n * 8));
                }
                px[(oy + y) * S + ox + x] = c;
            }
        }
        for (int t = 32; t < 64; t++) {   // v0.1.6 hostile creatures
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineHostiles.texel(t, x, y, r.nextDouble());
        }
        for (int t = MarshintineSkyCreatures.FIRST_TILE; t <= MarshintineSkyCreatures.LAST_TILE; t++) {   /* v0.1.99 the Sky's creatures */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9000 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineSkyCreatures.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineChampionArt.M_FIRST; t <= MarshintineChampionArt.M_LAST; t++) {   /* v0.1.211 the champions' plate, ember fleece and ember horn */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9600 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineChampionArt.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineGoats.M2_FIRST; t <= MarshintineGoats.M2_LAST; t++) {   /* v0.1.211 the goat's locks and ears */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9500 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineGoats.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineGoats.M_FIRST; t <= MarshintineGoats.M_LAST; t++) {   /* v0.1.210 the feral goat */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9500 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineGoats.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineFauna.M_FIRST; t <= MarshintineFauna.M_LAST; t++) {   /* v0.1.203 the new animals, the starbell, the finer wolf */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9400 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineFauna.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineLeads.M_FIRST; t <= MarshintineLeads.M_LAST; t++) {   /* v0.1.201 the garron */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9300 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineLeads.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineBees.M_FIRST; t <= MarshintineBees.M_LAST; t++) {   /* v0.1.150 the bee */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9200 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineBees.texel(t, x, y, rt.nextDouble());
        }
        for (int t = MarshintineBattleTowers.FIRST_TILE; t <= MarshintineBattleTowers.LAST_TILE; t++) {   /* v0.1.101 the Tower Golem */
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9100 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineBattleTowers.texel(t, x, y, rt.nextDouble());
        }
        for (int t = 64; t < 128; t++) {   // v0.1.67 the monsters' detailed tiles
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            Random rt = new Random(9000 + t);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[(oy + y) * S + ox + x] = MarshintineHostileModels.texel(t, x, y, rt.nextDouble());
        }
        return px;
    }

    private static int rgb(int r, int g, int b) { return argb(255, r, g, b); }
    private static int argb(int a, int r, int g, int b) {
        r = Math.max(0, Math.min(255, r)); g = Math.max(0, Math.min(255, g)); b = Math.max(0, Math.min(255, b));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ rendering

    static float light = 1f;
    static float hurt = 0f;
    /** Rows of 16 px tiles in the sheet (8 per row). */
    static final int ROWS = 32;   /* v0.1.99: a second half for the Sky's creatures (tiles 128..255) */

    /** Draws every mob. Call with the world modelview matrix current. */
    public static void render(List<MarshintineGameApp.MobEntity> mobs, InfiniteChunkWorld w, double camX, double camZ, float day) {
        if (mobs.isEmpty()) return;
        int tex = ensureTexture();
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT | GL_TEXTURE_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, tex);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        for (MarshintineGameApp.MobEntity m : mobs) {
            if (Math.hypot(m.x - camX, m.z - camZ) > MarshintineRenderTuning.renderDistance * 16 + 8) continue;
            float depth = m.y < 56 ? Math.max(0.25f, (float) (m.y - 16) / 40f) : 1f;
            light = Math.max(0.2f, Math.min(day, depth));
            if (m.kind == MarshintineFauna.STARBELL) light = 0.95f + 0.05f * (float) Math.sin(m.walkPhase * 0.9f);   /* v0.1.203 its own soft light */
            if (m.kind == MarshintineWildlife.JELLYFISH) light = 0.85f + 0.15f * (float) Math.sin(m.walkPhase);   // glows in the dark
            if (m.kind == MarshintineHollowCathedral.WRAITH) light = Math.max(light, 0.78f + 0.08f * (float) Math.sin(m.walkPhase * 0.7));   // v0.1.38: lit by its own lantern
            if (m.kind == MarshintineCapital.REGENT) light = Math.max(light, 0.7f + 0.06f * (float) Math.sin(m.walkPhase * 0.5));   // v0.1.51: lit by its crown
            hurt = m.hurtTimer > 0 ? Math.min(1f, m.hurtTimer / 0.35f) : 0f;
            if (m.kind != WISP && m.kind != MarshintineWildlife.JELLYFISH && m.kind != MarshintineFauna.STARBELL) HorizonShadowRenderer.drawContactShadow(w, m.x, m.y, m.z, m.kind == MarshintineBees.BEE ? 0.14f : m.kind == ELDER_COO ? 0.95f : m.kind == COO ? 0.55f : (isBird(m.kind) || m.kind == MarshintineWildlife.PUFFIN) ? 0.25f : 0.45f);
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, tex);
            glPushMatrix();
            glTranslated(m.x, m.y, m.z);
            glRotatef(-m.bodyYaw, 0, 1, 0);
            if (m.baby) glScalef(0.55f, 0.55f, 0.55f);
            switch (m.kind) {
                case COO -> drawCoo(m);
                case ELDER_COO -> { glScalef(ELDER_SCALE, ELDER_SCALE, ELDER_SCALE); drawCoo(m); }
                case CHICKEN -> drawChicken(m);
                case DUCK -> drawDuck(m);
                case MarshintineWildlife.WOLF -> MarshintineFauna.drawWolf(m, m.collar == MarshintineWildlife.COLLAR_PURPLE ? T_COLLAR_PURPLE : m.collar == MarshintineWildlife.COLLAR_YELLOW ? T_COLLAR_YELLOW : T_COLLAR_RED);   /* v0.1.203 the finer wolf */
                case MarshintineFauna.FOX, MarshintineFauna.HARE, MarshintineFauna.WILDCAT, MarshintineFauna.BADGER, MarshintineFauna.SQUIRREL, MarshintineFauna.STARBELL -> MarshintineFauna.draw(m);   /* v0.1.203 */
                case MarshintineGoats.GOAT -> MarshintineGoats.draw(m);   /* v0.1.210 */
                case MarshintineWildlife.DEER -> drawDeer(m);
                case MarshintineWildlife.PUFFIN -> drawPuffin(m);
                case MarshintineWildlife.SEAL -> drawSeal(m);
                case MarshintineWildlife.JELLYFISH -> drawJelly(m);
                case MarshintineLeads.GARRON, MarshintineLeads.SKELETON_GARRON, MarshintineLeads.BOG_GARRON -> MarshintineLeads.drawGarron(m);   /* v0.1.201; v0.1.202 the undead steeds */
                case WISP -> drawWisp(m);
                default -> { if (MarshintineBosses.isBoss(m.kind)) MarshintineBosses.draw(m, (float) (System.nanoTime() / 1e9)); else if (MarshintineHostiles.isHostile(m.kind)) MarshintineHostiles.draw(m); else drawBaa(m); }
            }
            glPopMatrix();
        }
        glPopAttrib();
    }

    private static void drawBaa(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase) * 32f * m.walkAmount;
        // legs (front pair at -Z)
        float[][] legs = {{-0.17f, -0.30f, 1}, {0.17f, -0.30f, -1}, {-0.17f, 0.30f, -1}, {0.17f, 0.30f, 1}};
        for (float[] l : legs) {
            glPushMatrix(); glTranslatef(l[0], 0.5f, l[1]); glRotatef(swing * l[2], 1, 0, 0);
            box(-0.08f, -0.5f, -0.08f, 0.08f, 0f, 0.08f, T_SKIN);
            box(-0.085f, -0.5f, -0.085f, 0.085f, -0.42f, 0.085f, T_HOOF);
            if (!m.sheared) box(-0.11f, -0.2f, -0.11f, 0.11f, 0.02f, 0.11f, T_WOOL);
            glPopMatrix();
        }
        // body
        box(-0.25f, 0.5f, -0.42f, 0.25f, 0.92f, 0.42f, T_SKIN);
        if (!m.sheared) box(-0.33f, 0.44f, -0.5f, 0.33f, 1.02f, 0.5f, T_WOOL);
        // head on a neck pivot, bowing when grazing
        glPushMatrix();
        glTranslatef(0f, 0.9f, -0.44f);
        glRotatef(-m.headYaw, 0, 1, 0);
        glRotatef(m.graze * 55f, 1, 0, 0);
        box(-0.16f, -0.16f, -0.34f, 0.16f, 0.16f, 0f, T_SKIN);
        if (!m.sheared) box(-0.19f, 0.04f, -0.26f, 0.19f, 0.22f, 0.04f, T_WOOL);
        box(-0.165f, 0.0f, -0.30f, -0.12f, 0.06f, -0.24f, T_EYE);
        box(0.12f, 0.0f, -0.30f, 0.165f, 0.06f, -0.24f, T_EYE);
        box(-0.06f, -0.12f, -0.35f, 0.06f, -0.05f, -0.33f, T_DARK); // nose
        box(-0.26f, 0.02f, -0.14f, -0.16f, 0.07f, -0.06f, T_SKIN);  // ears
        box(0.16f, 0.02f, -0.14f, 0.26f, 0.07f, -0.06f, T_SKIN);
        glPopMatrix();
    }

    static void drawCoo(MarshintineGameApp.MobEntity m) {   /* v0.1.211 also the Ultra Elder Coo champion's body */
        float swing = (float) Math.sin(m.walkPhase * 0.85f) * 26f * m.walkAmount;
        float[][] legs = {{-0.22f, -0.40f, 1}, {0.22f, -0.40f, -1}, {-0.22f, 0.40f, -1}, {0.22f, 0.40f, 1}};
        for (float[] l : legs) {
            glPushMatrix(); glTranslatef(l[0], 0.56f, l[1]); glRotatef(swing * l[2], 1, 0, 0);
            box(-0.1f, -0.56f, -0.1f, 0.1f, 0f, 0.1f, T_HAIR);
            box(-0.105f, -0.56f, -0.105f, 0.105f, -0.46f, 0.105f, T_HOOF);
            glPopMatrix();
        }
        box(-0.36f, 0.56f, -0.58f, 0.36f, 1.22f, 0.58f, T_HAIR);            // body
        box(-0.39f, 0.48f, -0.54f, 0.39f, 0.70f, 0.54f, T_HAIR_LIGHT);      // shaggy skirt
        box(-0.05f, 0.86f, 0.58f, 0.05f, 1.12f, 0.66f, T_HAIR);             // tail root
        box(-0.07f, 0.62f, 0.62f, 0.07f, 0.86f, 0.70f, T_HAIR_LIGHT);       // tail tuft
        glPushMatrix();
        glTranslatef(0f, 1.06f, -0.56f);
        glRotatef(-m.headYaw, 0, 1, 0);
        glRotatef(m.graze * 50f, 1, 0, 0);
        box(-0.2f, -0.26f, -0.36f, 0.2f, 0.16f, 0f, T_HAIR);                 // head
        box(-0.22f, -0.02f, -0.41f, 0.22f, 0.2f, -0.22f, T_HAIR_LIGHT);      // fringe over the eyes
        box(-0.13f, -0.26f, -0.43f, 0.13f, -0.08f, -0.34f, T_MUZZLE);        // muzzle
        box(-0.08f, -0.18f, -0.44f, -0.04f, -0.13f, -0.43f, T_DARK);         // nostrils
        box(0.04f, -0.18f, -0.44f, 0.08f, -0.13f, -0.43f, T_DARK);
        // horns: out to the sides, then up
        box(-0.44f, 0.08f, -0.2f, -0.2f, 0.15f, -0.13f, T_HORN);
        box(-0.48f, 0.08f, -0.2f, -0.41f, 0.3f, -0.13f, T_HORN);
        box(0.2f, 0.08f, -0.2f, 0.44f, 0.15f, -0.13f, T_HORN);
        box(0.41f, 0.08f, -0.2f, 0.48f, 0.3f, -0.13f, T_HORN);
        glPopMatrix();
    }

    /** Original blocky chicken: white and cream feathers, red comb and wattle, orange beak and legs, flapping wings. */
    private static void drawChicken(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase * 1.4f) * 40f * m.walkAmount;
        float wing = m.onGround ? 0f : (float) Math.abs(Math.sin(m.flap)) * 70f;
        int body = m.baby ? T_CHICK : T_FEATHER;
        for (float[] l : new float[][]{{-0.07f, 1}, {0.07f, -1}}) {
            glPushMatrix(); glTranslatef(l[0], 0.24f, 0f); glRotatef(swing * l[1], 1, 0, 0);
            box(-0.02f, -0.24f, -0.02f, 0.02f, 0f, 0.02f, T_BEAK);
            box(-0.05f, -0.24f, -0.07f, 0.05f, -0.22f, 0.03f, T_BEAK);
            glPopMatrix();
        }
        box(-0.13f, 0.24f, -0.17f, 0.13f, 0.48f, 0.19f, body);              // body
        box(-0.09f, 0.34f, 0.17f, 0.09f, 0.54f, 0.25f, T_FEATHER_CREAM);    // tail
        for (int sd = -1; sd <= 1; sd += 2) {                                // wings
            glPushMatrix(); glTranslatef(sd * 0.13f, 0.46f, 0f); glRotatef(sd * -wing, 0, 0, 1);
            box(sd < 0 ? -0.04f : 0f, -0.18f, -0.12f, sd < 0 ? 0f : 0.04f, 0f, 0.15f, T_FEATHER_CREAM);
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0f, 0.44f, -0.14f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(m.graze * 60f, 1, 0, 0);
        box(-0.08f, 0f, -0.12f, 0.08f, 0.2f, 0.02f, body);                    // head
        box(-0.03f, 0.08f, -0.19f, 0.03f, 0.12f, -0.12f, T_BEAK);            // beak
        if (!m.baby) {
            box(-0.02f, 0.2f, -0.1f, 0.02f, 0.27f, 0.0f, T_COMB);            // comb
            box(-0.02f, 0.02f, -0.15f, 0.02f, 0.08f, -0.12f, T_COMB);        // wattle
        }
        box(-0.085f, 0.11f, -0.1f, -0.08f, 0.15f, -0.06f, T_DARK);           // eyes
        box(0.08f, 0.11f, -0.1f, 0.085f, 0.15f, -0.06f, T_DARK);
        glPopMatrix();
    }

    /** Original Highland Duck: emerald head, chestnut breast, slate wings, yellow bill, orange feet. */
    private static void drawDuck(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase * 1.2f) * 34f * m.walkAmount;
        float wing = m.onGround ? 0f : (float) Math.abs(Math.sin(m.flap)) * 60f;
        for (float[] l : new float[][]{{-0.07f, 1}, {0.07f, -1}}) {
            glPushMatrix(); glTranslatef(l[0], 0.18f, 0.02f); glRotatef(swing * l[1], 1, 0, 0);
            box(-0.02f, -0.18f, -0.02f, 0.02f, 0f, 0.02f, T_BEAK);
            box(-0.06f, -0.18f, -0.09f, 0.06f, -0.16f, 0.03f, T_BEAK);
            glPopMatrix();
        }
        int body = m.baby ? T_CHICK : T_DUCK_BODY;
        box(-0.14f, 0.18f, -0.2f, 0.14f, 0.4f, 0.22f, body);                 // body
        if (!m.baby) box(-0.13f, 0.2f, -0.23f, 0.13f, 0.38f, -0.12f, T_DUCK_BREAST);  // chestnut breast
        box(-0.07f, 0.3f, 0.22f, 0.07f, 0.4f, 0.3f, m.baby ? T_CHICK : T_DUCK_WING);   // tail
        for (int sd = -1; sd <= 1; sd += 2) {
            glPushMatrix(); glTranslatef(sd * 0.14f, 0.39f, 0.02f); glRotatef(sd * -wing, 0, 0, 1);
            box(sd < 0 ? -0.035f : 0f, -0.15f, -0.13f, sd < 0 ? 0f : 0.035f, 0f, 0.18f, m.baby ? T_CHICK : T_DUCK_WING);
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0f, 0.36f, -0.17f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(m.graze * 60f, 1, 0, 0);
        box(-0.035f, 0f, -0.06f, 0.035f, 0.14f, 0.02f, m.baby ? T_CHICK : T_DUCK_HEAD);     // neck
        box(-0.075f, 0.12f, -0.12f, 0.075f, 0.28f, 0.03f, m.baby ? T_CHICK : T_DUCK_HEAD);  // head
        box(-0.045f, 0.15f, -0.22f, 0.045f, 0.2f, -0.12f, T_DUCK_BILL);                     // bill
        box(-0.08f, 0.21f, -0.08f, -0.075f, 0.24f, -0.05f, T_DARK);
        box(0.075f, 0.21f, -0.08f, 0.08f, 0.24f, -0.05f, T_DARK);
        glPopMatrix();
    }

    /** Wolf (original): grey coat, pale chest and muzzle, red eyes when angry, dyed collar and a tail showing health. */
    private static void drawWolf(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase * 1.2f) * 36f * m.walkAmount;
        boolean sit = m.sitting;
        float legH = 0.34f;
        float[][] legs = {{-0.1f, -0.24f, 1, 1}, {0.1f, -0.24f, -1, 1}, {-0.1f, 0.24f, -1, 0}, {0.1f, 0.24f, 1, 0}};
        for (float[] l : legs) {
            glPushMatrix(); glTranslatef(l[0], legH, l[1]);
            if (sit && l[3] == 0) glRotatef(-80f, 1, 0, 0); else glRotatef(sit ? 0 : swing * l[2], 1, 0, 0);
            box(-0.05f, -legH, -0.05f, 0.05f, 0f, 0.05f, T_WOLF);
            glPopMatrix();
        }
        glPushMatrix();
        if (sit) { glTranslatef(0f, -0.12f, 0.06f); glRotatef(-24f, 1, 0, 0); }
        box(-0.14f, 0.32f, -0.3f, 0.14f, 0.58f, 0.3f, T_WOLF);               // body
        box(-0.17f, 0.3f, -0.34f, 0.17f, 0.62f, -0.12f, T_WOLF);             // ruff
        box(-0.13f, 0.3f, -0.33f, 0.13f, 0.4f, -0.14f, T_WOLF_LIGHT);        // pale chest
        glPushMatrix(); glTranslatef(0f, 0.52f, 0.3f);                       // tail: angle = health
        glRotatef(-(MarshintineWildlife.tailAngle(m) - 20f) + (m.tamed && !sit ? (float) Math.sin(m.walkPhase * 3 + m.x) * 12f : 0f), 1, 0, 0);
        box(-0.045f, -0.04f, 0f, 0.045f, 0.05f, 0.3f, T_WOLF);
        glPopMatrix();
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, sit ? 0.56f : 0.5f, -0.33f); glRotatef(-m.headYaw, 0, 1, 0);
        box(-0.12f, 0f, -0.18f, 0.12f, 0.22f, 0.02f, T_WOLF);                // head
        box(-0.06f, 0f, -0.3f, 0.06f, 0.1f, -0.18f, T_WOLF_LIGHT);           // muzzle
        box(-0.025f, 0.07f, -0.31f, 0.025f, 0.11f, -0.29f, T_DARK);          // nose
        box(-0.11f, 0.22f, -0.08f, -0.04f, 0.32f, -0.02f, T_WOLF);           // ears
        box(0.04f, 0.22f, -0.08f, 0.11f, 0.32f, -0.02f, T_WOLF);
        int eye = m.anger > 0 ? T_EYE_RED : T_DARK;
        box(-0.1f, 0.12f, -0.185f, -0.05f, 0.16f, -0.18f, eye);
        box(0.05f, 0.12f, -0.185f, 0.1f, 0.16f, -0.18f, eye);
        glPopMatrix();
        if (m.tamed) {
            int collar = m.collar == MarshintineWildlife.COLLAR_PURPLE ? T_COLLAR_PURPLE : m.collar == MarshintineWildlife.COLLAR_YELLOW ? T_COLLAR_YELLOW : T_COLLAR_RED;
            glPushMatrix(); if (sit) glTranslatef(0f, 0.06f, 0f);
            box(-0.155f, 0.48f, -0.37f, 0.155f, 0.54f, -0.27f, collar);
            glPopMatrix();
        }
    }

    /** Red deer (original): russet coat, pale rump and belly; stags carry branching antlers. */
    private static void drawDeer(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase * 1.1f) * 34f * m.walkAmount;
        float[][] legs = {{-0.12f, -0.32f, 1}, {0.12f, -0.32f, -1}, {-0.12f, 0.32f, -1}, {0.12f, 0.32f, 1}};
        for (float[] l : legs) {
            glPushMatrix(); glTranslatef(l[0], 0.66f, l[1]); glRotatef(swing * l[2], 1, 0, 0);
            box(-0.05f, -0.66f, -0.05f, 0.05f, 0f, 0.05f, T_DEER);
            box(-0.055f, -0.66f, -0.055f, 0.055f, -0.6f, 0.055f, T_HOOF);
            glPopMatrix();
        }
        box(-0.18f, 0.64f, -0.42f, 0.18f, 1.0f, 0.42f, T_DEER);              // body
        box(-0.16f, 0.62f, -0.3f, 0.16f, 0.7f, 0.3f, T_DEER_LIGHT);          // belly
        box(-0.12f, 0.72f, 0.4f, 0.12f, 0.98f, 0.46f, T_DEER_LIGHT);         // rump patch
        glPushMatrix(); glTranslatef(0f, 0.92f, -0.38f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(m.graze * 60f, 1, 0, 0);
        box(-0.07f, 0f, -0.12f, 0.07f, 0.42f, 0.04f, T_DEER);                // neck
        box(-0.1f, 0.34f, -0.3f, 0.1f, 0.54f, -0.04f, T_DEER);               // head
        box(-0.06f, 0.34f, -0.38f, 0.06f, 0.46f, -0.28f, T_DEER_LIGHT);      // muzzle
        box(-0.15f, 0.48f, -0.1f, -0.09f, 0.56f, -0.06f, T_DEER);            // ears
        box(0.09f, 0.48f, -0.1f, 0.15f, 0.56f, -0.06f, T_DEER);
        box(-0.105f, 0.44f, -0.22f, -0.1f, 0.48f, -0.18f, T_DARK);
        box(0.1f, 0.44f, -0.22f, 0.105f, 0.48f, -0.18f, T_DARK);
        if (m.stag && !m.baby) for (int sd = -1; sd <= 1; sd += 2) {    // antlers: beam with tines
            box(sd * 0.06f - 0.02f, 0.54f, -0.14f, sd * 0.06f + 0.02f, 0.82f, -0.1f, T_HORN);
            box(sd < 0 ? -0.2f : 0.06f, 0.78f, -0.14f, sd < 0 ? -0.06f : 0.2f, 0.82f, -0.1f, T_HORN);
            box(sd * 0.18f - 0.02f, 0.78f, -0.14f, sd * 0.18f + 0.02f, 0.98f, -0.1f, T_HORN);
            box(sd * 0.1f - 0.02f, 0.66f, -0.24f, sd * 0.1f + 0.02f, 0.7f, -0.1f, T_HORN);
            box(sd * 0.12f - 0.02f, 0.82f, -0.14f, sd * 0.12f + 0.02f, 0.94f, -0.1f, T_HORN);
        }
        glPopMatrix();
    }

    /** Puffin (original): black back, white face and front, bright striped beak, orange feet. */
    private static void drawPuffin(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase * 1.6f) * 40f * m.walkAmount;
        float wing = m.onGround ? 0f : (float) Math.abs(Math.sin(m.flap)) * 70f;
        for (float[] l : new float[][]{{-0.05f, 1}, {0.05f, -1}}) {
            glPushMatrix(); glTranslatef(l[0], 0.1f, 0f); glRotatef(swing * l[1], 1, 0, 0);
            box(-0.02f, -0.1f, -0.02f, 0.02f, 0f, 0.02f, T_BEAK);
            box(-0.04f, -0.1f, -0.07f, 0.04f, -0.08f, 0.02f, T_BEAK);
            glPopMatrix();
        }
        box(-0.09f, 0.1f, -0.1f, 0.09f, 0.36f, 0.1f, T_PUFFIN);               // body
        box(-0.08f, 0.11f, -0.11f, 0.08f, 0.3f, -0.06f, T_FEATHER);          // white front
        for (int sd = -1; sd <= 1; sd += 2) {
            glPushMatrix(); glTranslatef(sd * 0.09f, 0.32f, 0f); glRotatef(sd * -wing, 0, 0, 1);
            box(sd < 0 ? -0.03f : 0f, -0.16f, -0.08f, sd < 0 ? 0f : 0.03f, 0f, 0.09f, T_PUFFIN);
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0f, 0.34f, -0.04f); glRotatef(-m.headYaw, 0, 1, 0);
        box(-0.075f, 0f, -0.08f, 0.075f, 0.14f, 0.06f, T_PUFFIN);            // head
        box(-0.07f, 0.02f, -0.085f, 0.07f, 0.11f, -0.04f, T_FEATHER);        // white cheeks
        box(-0.035f, 0.02f, -0.16f, 0.035f, 0.11f, -0.08f, T_PUFFIN_BEAK);   // beak
        box(-0.072f, 0.07f, -0.07f, -0.07f, 0.1f, -0.05f, T_DARK);
        box(0.07f, 0.07f, -0.07f, 0.072f, 0.1f, -0.05f, T_DARK);
        glPopMatrix();
    }

    /** Grey seal (original): a long spotted body that humps along on land and lolls in the water. */
    private static void drawSeal(MarshintineGameApp.MobEntity m) {
        float hump = (float) Math.sin(m.walkPhase * 1.5f) * 0.06f * m.walkAmount;
        box(-0.2f, 0f, -0.36f, 0.2f, 0.32f + hump, 0.24f, T_SEAL);           // body
        box(-0.14f, 0f, 0.24f, 0.14f, 0.2f, 0.5f, T_SEAL);                   // hind body
        box(-0.2f, 0f, 0.48f, 0.2f, 0.05f, 0.6f, T_SEAL);                    // tail flippers
        box(-0.3f, 0f, -0.2f, -0.18f, 0.05f, -0.06f, T_SEAL);                // fore flippers
        box(0.18f, 0f, -0.2f, 0.3f, 0.05f, -0.06f, T_SEAL);
        glPushMatrix(); glTranslatef(0f, 0.22f + hump, -0.34f); glRotatef(-m.headYaw, 0, 1, 0);
        box(-0.12f, 0f, -0.2f, 0.12f, 0.2f, 0.04f, T_SEAL);                  // head
        box(-0.07f, 0.02f, -0.27f, 0.07f, 0.11f, -0.18f, T_SEAL);            // snout
        box(-0.02f, 0.08f, -0.275f, 0.02f, 0.11f, -0.27f, T_DARK);
        box(-0.09f, 0.12f, -0.205f, -0.04f, 0.17f, -0.2f, T_DARK);
        box(0.04f, 0.12f, -0.205f, 0.09f, 0.17f, -0.2f, T_DARK);
        glPopMatrix();
    }

    /** Glowing jellyfish (original): a pulsing translucent bell with trailing tentacles. */
    private static void drawJelly(MarshintineGameApp.MobEntity m) {
        float pulse = 1f + 0.12f * (float) Math.sin(m.walkPhase);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glPushMatrix(); glScalef(pulse, 1f / pulse, pulse);
        box(-0.22f, 0.25f, -0.22f, 0.22f, 0.5f, 0.22f, T_JELLY);             // bell
        box(-0.16f, 0.5f, -0.16f, 0.16f, 0.58f, 0.16f, T_JELLY);
        glPopMatrix();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float tx = (float) Math.cos(a) * 0.13f, tz = (float) Math.sin(a) * 0.13f;
            float sway = (float) Math.sin(m.walkPhase * 0.7 + i) * 0.05f;
            box(tx - 0.015f + sway, -0.3f, tz - 0.015f, tx + 0.015f + sway, 0.26f, tz + 0.015f, T_JELLY);
        }
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawWisp(MarshintineGameApp.MobEntity m) {
        glDisable(GL_LIGHTING);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glDepthMask(false);
        float pulse = 0.75f + 0.25f * (float) Math.sin(m.walkPhase * 4.0);
        float s = 0.35f * pulse;
        light = 1f;
        // three crossed glowing quads
        float u0 = (T_WISP % 8) / 8f, v0 = (T_WISP / 8) / (float) ROWS, u1 = u0 + 1 / 8f, v1 = v0 + 1f / ROWS;
        glColor4f(1f, 1f, 1f, 0.9f);
        glBegin(GL_QUADS);
        float c = 0.4f;
        glTexCoord2f(u0, v1); glVertex3f(-s, c - s, 0); glTexCoord2f(u1, v1); glVertex3f(s, c - s, 0); glTexCoord2f(u1, v0); glVertex3f(s, c + s, 0); glTexCoord2f(u0, v0); glVertex3f(-s, c + s, 0);
        glTexCoord2f(u0, v1); glVertex3f(0, c - s, -s); glTexCoord2f(u1, v1); glVertex3f(0, c - s, s); glTexCoord2f(u1, v0); glVertex3f(0, c + s, s); glTexCoord2f(u0, v0); glVertex3f(0, c + s, -s);
        glTexCoord2f(u0, v0); glVertex3f(-s, c, -s); glTexCoord2f(u1, v0); glVertex3f(s, c, -s); glTexCoord2f(u1, v1); glVertex3f(s, c, s); glTexCoord2f(u0, v1); glVertex3f(-s, c, s);
        glEnd();
        glDepthMask(true);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_BLEND);
    }

    /** Textured box, each face shaded like terrain (top bright, bottom dark, sides in between). */
    static void box(float x0, float y0, float z0, float x1, float y1, float z1, int tile) { boxT(x0, y0, z0, x1, y1, z1, tile, tile, tile, tile, tile); }

    /**
     * v0.1.67: a box with its own tile on the top, bottom, front (-Z, the way the creature faces), back and sides, so a
     * head can have a painted face and a body a painted front. Shaded per face, with the red flash while hurt.
     */
    static void boxT(float x0, float y0, float z0, float x1, float y1, float z1, int top, int bottom, int front, int back, int side) {
        float L = light, gb = 1f - 0.65f * hurt;   // red flash while hurt
        glBegin(GL_QUADS);
        float[] t = uv(top); glColor3f(L, L * gb, L * gb);
        glTexCoord2f(t[0], t[1]); glVertex3f(x0, y1, z0); glTexCoord2f(t[0], t[3]); glVertex3f(x0, y1, z1); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y1, z1); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y1, z0);
        t = uv(bottom); float b = L * 0.5f; glColor3f(b, b * gb, b * gb);
        glTexCoord2f(t[0], t[1]); glVertex3f(x0, y0, z0); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y0, z0); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y0, z1); glTexCoord2f(t[0], t[3]); glVertex3f(x0, y0, z1);
        float zs = L * 0.86f; glColor3f(zs, zs * gb, zs * gb);
        t = uv(front);   // -Z: u runs from x1 to x0, so the painted face reads the right way round from in front
        glTexCoord2f(t[2], t[3]); glVertex3f(x0, y0, z0); glTexCoord2f(t[0], t[3]); glVertex3f(x1, y0, z0); glTexCoord2f(t[0], t[1]); glVertex3f(x1, y1, z0); glTexCoord2f(t[2], t[1]); glVertex3f(x0, y1, z0);
        t = uv(back);
        glTexCoord2f(t[0], t[3]); glVertex3f(x1, y0, z1); glTexCoord2f(t[2], t[3]); glVertex3f(x0, y0, z1); glTexCoord2f(t[2], t[1]); glVertex3f(x0, y1, z1); glTexCoord2f(t[0], t[1]); glVertex3f(x1, y1, z1);
        t = uv(side); float xs = L * 0.72f; glColor3f(xs, xs * gb, xs * gb);
        glTexCoord2f(t[0], t[3]); glVertex3f(x0, y0, z1); glTexCoord2f(t[2], t[3]); glVertex3f(x0, y0, z0); glTexCoord2f(t[2], t[1]); glVertex3f(x0, y1, z0); glTexCoord2f(t[0], t[1]); glVertex3f(x0, y1, z1);
        glTexCoord2f(t[0], t[3]); glVertex3f(x1, y0, z0); glTexCoord2f(t[2], t[3]); glVertex3f(x1, y0, z1); glTexCoord2f(t[2], t[1]); glVertex3f(x1, y1, z1); glTexCoord2f(t[0], t[1]); glVertex3f(x1, y1, z0);
        glEnd();
    }

    static float[] uv(int tile) { float u0 = (tile % 8) / 8f, v0 = (tile / 8) / (float) ROWS; return new float[]{u0, v0, u0 + 1 / 8f, v0 + 1f / ROWS}; }
}
