package xyz.etworks.marshintine;

import java.util.List;
import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * The ten hostile creatures of Alpha v0.1.6 (original designs): behaviour, spawning rules, textures and models.
 *
 * <pre>
 *  kind  name                hp  damage  where / when
 *   11   PaleSkeer           40    7     anywhere dark, rare; calm until you look at its head
 *   12   Drovi               20    3     caves and the surface at night; burns in sunlight
 *   13   Dreek               20    3     deep oceans and sunken ruins, underwater
 *   14   Skeleton Swordsman  20    5     caves and the surface at night; lunges; burns in sunlight
 *   15   Bog Slime           16/4/1 4/2/0 Peat Bogs at night, caverns below Y 20; splits in two to four
 *   16   Crag Spider         16    2     caves and night; climbs walls; calm in bright daylight
 *   17   Draggs              20    2+poison  Peat Bogs and Old Growth hollows at night; shoots Venom Arrows
 *   18   Lost Miner          20    3     underground Y 0..45; angry when you mine ore near it
 *   19   Pale Miner          24    4     Y -45..-1; hunts by sound (sneak to slip past)
 *   20   Gaunt Miner         40    7     Y -100..-46; slow, heavy blows, hard to knock back
 * </pre>
 * No hostile creature ever spawns on a Fungal Isle.
 */
public final class MarshintineHostiles {
    private MarshintineHostiles() {}

    public static final int PALESKEER = 11, DROVI = 12, DREEK = 13, SKELETON = 14, BOG_SLIME = 15, CRAG_SPIDER = 16, DRAGGS = 17,
            LOST_MINER = 18, PALE_MINER = 19, GAUNT_MINER = 20;
    public static final int FIRST = 11, LAST = 20;

    public static boolean isHostile(int kind) { return (kind >= FIRST && kind <= LAST) || isGuardian(kind); }
    /** v0.1.19: the Sky Citadel guardians (Storm Sentinel 23, Sky Wisp 24) behave as hostile creatures. */
    /** v0.1.87: creatures in this machinery that never harm anyone (the Lantern Moths): they don't count against the monster cap. */
    public static boolean isHarmless(int kind) { return kind == MarshintineLanternMoths.MOTH || kind == MarshintineBees.BEE || MarshintineSkyCreatures.harmless(kind); }   /* v0.1.150: bees too (they sting only when angered) */   /* v0.1.99: and the Cloud Rams and Zephyr Rays */

    public static boolean isGuardian(int kind) { return kind == MarshintineStratosphere.SENTINEL || kind == MarshintineStratosphere.WISP || kind == MarshintineOldKeeps.WARDEN || kind == MarshintineHollowCathedral.WRAITH || kind == MarshintineCapital.REGENT || kind == MarshintineHollowBiomes.CRAWLER || kind == MarshintineHollowBiomes.DRIFTER || kind == MarshintineDelta.FOG_WRAITH || kind == MarshintineVoidRifts.RIFTLING || kind == MarshintineVoidRifts.WARDEN || kind == MarshintineGloomrays.GLOOMRAY || kind == MarshintineLanternMoths.MOTH || kind == MarshintineRootmother.MOTHER || MarshintineSkyCreatures.is(kind) || kind == MarshintineBees.BEE; }   // v0.1.22 Warden, v0.1.23 Hollow creatures: and the Hollow Warden

    /** Melee damage per hit (Bog Slime by size: big, medium, small). */
    public static int damage(MarshintineGameApp.MobEntity m) {
        if (MarshintineSkyCreatures.is(m.kind)) return MarshintineSkyCreatures.damage(m.kind);   /* v0.1.99 */
        return switch (m.kind) {
            case PALESKEER, GAUNT_MINER -> 7;
            case SKELETON -> 5;
            case PALE_MINER -> 4;
            case DROVI, DREEK, LOST_MINER -> 3;
            case BOG_SLIME -> m.collar == 0 ? 4 : m.collar == 1 ? 2 : 0;
            case CRAG_SPIDER, DRAGGS, MarshintineStratosphere.WISP -> 2;
            case MarshintineOldKeeps.WARDEN -> 8;   // v0.1.22
            case MarshintineHollowCathedral.WRAITH -> 7;   // v0.1.38
            case MarshintineCapital.REGENT -> 8;   // v0.1.51
            case MarshintineHollowBiomes.CRAWLER -> 3; case MarshintineHollowBiomes.DRIFTER -> 2;   // v0.1.23
            case MarshintineDelta.FOG_WRAITH -> 3;   // v0.1.72
            case MarshintineVoidRifts.RIFTLING -> 3;   // v0.1.79
            case MarshintineVoidRifts.WARDEN -> 7;   // v0.1.81
            case MarshintineGloomrays.GLOOMRAY -> 4;   // v0.1.83
            case MarshintineLanternMoths.MOTH -> 0;   // v0.1.86: harmless
            case MarshintineRootmother.MOTHER -> 8;   // v0.1.88
            case MarshintineStratosphere.SENTINEL -> 6;   // v0.1.20 balance (7 two-shot players in iron with the storm's help)
            default -> 0;
        };
    }

    public static double slimeHp(int size) { return size == 0 ? 16 : size == 1 ? 4 : 1; }
    public static float slimeScale(int size) { return size == 0 ? 1f : size == 1 ? 0.55f : 0.3f; }

    public static boolean burnsInSun(int kind) { return kind == DROVI || kind == SKELETON; }

    public static String deathCause(int kind) {
        if (MarshintineSkyCreatures.is(kind)) return MarshintineSkyCreatures.deathCause(kind);   /* v0.1.99 */
        if (kind == MarshintineBees.BEE) return "STUNG BY A BEE";   /* v0.1.150 */
        return switch (kind) {
            case PALESKEER -> "TAKEN BY A PALESKEER";
            case DROVI -> "DRAGGED DOWN BY A DROVI";
            case DREEK -> "DROWNED BY A DREEK";
            case SKELETON -> "CUT DOWN BY A SKELETON SWORDSMAN";
            case BOG_SLIME -> "SMOTHERED BY A BOG SLIME";
            case CRAG_SPIDER -> "BITTEN BY A CRAG SPIDER";
            case DRAGGS -> "SHOT BY A DRAGGS";
            case LOST_MINER -> "STRUCK BY A LOST MINER";
            case PALE_MINER -> "FOUND BY A PALE MINER";
            case GAUNT_MINER -> "CRUSHED BY A GAUNT MINER";
            case MarshintineStratosphere.SENTINEL -> "STRUCK DOWN BY A STORM SENTINEL";
            case MarshintineStratosphere.WISP -> "STUNG BY A SKY WISP";
            case MarshintineOldKeeps.WARDEN -> "UNMADE BY THE HOLLOW WARDEN";
            case MarshintineHollowCathedral.WRAITH -> "SILENCED BY THE VESPER WRAITH";
            case MarshintineCapital.REGENT -> "STRUCK FROM THE CENSUS BY THE DROWNED REGENT";
            case MarshintineHollowBiomes.CRAWLER -> "OVERRUN BY A MOULD CRAWLER";
            case MarshintineHollowBiomes.DRIFTER -> "CHOKED BY A SPORE DRIFTER";
            case MarshintineDelta.FOG_WRAITH -> "LOST IN THE FOG TO A FOG WRAITH";
            case MarshintineVoidRifts.RIFTLING -> "TORN THROUGH BY A RIFTLING";   // v0.1.79
            case MarshintineVoidRifts.WARDEN -> "UNMADE BY THE RIFT WARDEN";   // v0.1.81
            case MarshintineGloomrays.GLOOMRAY -> "STRUCK FROM THE DARK BY A GLOOMRAY";   // v0.1.83
            case MarshintineRootmother.MOTHER -> "DRAWN INTO THE ROOTS BY THE ROOTMOTHER";   // v0.1.88
            default -> "SLAIN IN THE HIGHLANDS";
        };
    }

    // ------------------------------------------------------------------------------------------
    // What the game tells the AI each frame
    // ------------------------------------------------------------------------------------------

    public static double playerYaw, playerPitch, playerEyeY;
    public static boolean playerSneaking, playerMoving, raining, playerCreative;
    public static float daylight = 1f;
    /** Last ore the player mined: x, y, z and the time (s) it happened. */
    public static double oreX, oreY, oreZ, oreTime = -999, now;
    /** Venom arrows shot this frame: {x, y, z, vx, vy, vz}; the game turns them into projectiles. */
    public static final java.util.List<double[]> pendingArrows = new java.util.ArrayList<>();

    /** Arrow speed and gravity (blocks/s, blocks/s^2). */
    public static final double ARROW_SPEED = 18, ARROW_GRAVITY = 14;

    // ------------------------------------------------------------------------------------------
    // Behaviour
    // ------------------------------------------------------------------------------------------

    static boolean skyAbove(InfiniteChunkWorld w, double x, double y, double z) {
        return !MarshintineTerrainRenderer.hasRoofAbove(w, x, y + 1.5, z);
    }

    /** True when the player is looking at the PaleSkeer's head (within about 7 degrees, up to 48 blocks). */
    public static boolean lookedAt(MarshintineGameApp.MobEntity m, double px, double pz) {
        double hy = m.y + 2.6, dx = m.x - px, dy = hy - playerEyeY, dz = m.z - pz, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > 48 || d < 0.5) return false;
        double yR = Math.toRadians(playerYaw), pR = Math.toRadians(playerPitch);
        double lx = Math.sin(yR) * Math.cos(pR), ly = -Math.sin(pR), lz = -Math.cos(yR) * Math.cos(pR);
        return (dx * lx + dy * ly + dz * lz) / d > Math.cos(Math.toRadians(7));
    }

    /** Is the mob angry with (hunting) the player right now? Updates its anger. */
    static boolean hunting(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, double px, double py, double pz, double dist, float dt) {
        if (m.anger > 0) m.anger = Math.max(0f, m.anger - dt);
        if (m.hurtTimer > 0.3f) m.anger = 30f;   // anything struck fights back
        if (playerCreative) return false;
        if (m.kind == MarshintineBees.BEE) return MarshintineBees.hunts(m);   /* v0.1.150: only an angry bee */
        switch (m.kind) {
            case PALESKEER -> { if (lookedAt(m, px, pz) && m.anger <= 0) { m.anger = 25f; SoundEngine.playMobCall(PALESKEER, dist); } return m.anger > 0; }
            case CRAG_SPIDER -> {   // calm in bright daylight unless provoked
                boolean bright = daylight > 0.6f && skyAbove(w, m.x, m.y, m.z);
                return m.anger > 0 || (!bright && MarshintineMonsterMinds.hunts(m, w, px, py, pz, dist, dt));   /* v0.1.247 it has to sense you */
            }
            case LOST_MINER -> {
                if (now - oreTime < 20 && Math.hypot(oreX - m.x, oreZ - m.z) < 16 && Math.abs(oreY - m.y) < 10) m.anger = 30f;
                return m.anger > 0 || dist < 3;
            }
            case PALE_MINER -> {   // hears footsteps (not sneaking) within 16 blocks and mining within 24
                if (playerMoving && !playerSneaking && dist < 16) m.anger = Math.max(m.anger, 8f);
                if (now - oreTime < 3 && Math.hypot(oreX - m.x, oreZ - m.z) < 24) m.anger = Math.max(m.anger, 15f);
                return m.anger > 0;
            }
            case MarshintineVoidRifts.RIFTLING -> { return MarshintineVoidRifts.hunts(dist, py - m.y); }   // v0.1.79
            case MarshintineVoidRifts.WARDEN -> { return MarshintineVoidRifts.wardenHunts(dist, py - m.y); }   // v0.1.81
            case MarshintineGloomrays.GLOOMRAY -> { return MarshintineGloomrays.hunts(dist, py - m.y); }   // v0.1.83
            case MarshintineRootmother.MOTHER -> { return MarshintineRootmother.hunts(dist, py - m.y); }   // v0.1.88
            case MarshintineLanternMoths.MOTH -> { return MarshintineLanternMoths.hunts(dist, py - m.y); }   // v0.1.86: following a rootheart, never hunting
            case MarshintineSkyCreatures.RAM, MarshintineSkyCreatures.RAY, MarshintineSkyCreatures.SHARDLING, MarshintineBattleTowers.GOLEM -> { return MarshintineSkyCreatures.hunts(m.kind, dist, py - m.y); }   /* v0.1.99 */
            case MarshintineDelta.FOG_WRAITH -> { return !MarshintineDelta.playerPlants && dist < 20 && Math.abs(py - m.y) < 8; }   // v0.1.72: it shuns living plants
            case MarshintineOldKeeps.WARDEN -> { return dist < 40; }   // v0.1.22: it knows you are on its island
            case MarshintineHollowCathedral.WRAITH -> { return dist < 30 && Math.abs(py - m.y) < 9; }   // v0.1.38: anywhere in its crypt
            case MarshintineCapital.REGENT -> { return dist < 32 && Math.abs(py - m.y) < 12; }   // v0.1.51: anywhere in its hall
            default -> { if (MarshintineMonsterMinds.senses(m.kind)) return MarshintineMonsterMinds.hunts(m, w, px, py, pz, dist, dt); return dist < 18 && Math.abs(py - m.y) < 10; }   /* v0.1.247 the night hunters sense you (MarshintineMonsterMinds) */
        }
    }

    /**
     * Steering for hostile creatures (called from MarshintinePassiveMobs.tick). Returns the speed factor, or -1 when
     * the creature moved itself (swimming Dreeks).
     */
    public static double steer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, float dt) {
        m.driven = false; m.pathActive = false; m.pathDrop = false;
        m.swingAnim = Math.max(0f, m.swingAnim - dt * 2.6f);
        m.attackCooldown = Math.max(0f, m.attackCooldown - dt);
        m.timer = Math.max(0f, m.timer - dt);
        double dx = px - m.x, dz = pz - m.z, dist = Math.hypot(dx, dz);
        boolean hunt = hunting(m, w, px, py, pz, dist, dt);
        if (m.kind == DREEK && MarshintinePassiveMobs.wetAt(w, m.x, m.y + 0.5, m.z)) { swim(m, w, rng, px, py, pz, hunt, dt); return -1; }
        if (m.kind == MarshintineDelta.FOG_WRAITH) { MarshintineDelta.drift(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.72
        if (m.kind == MarshintineVoidRifts.RIFTLING) { MarshintineVoidRifts.move(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.79
        if (m.kind == MarshintineVoidRifts.WARDEN) { MarshintineVoidRifts.wardenMove(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.81
        if (m.kind == MarshintineGloomrays.GLOOMRAY) { MarshintineGloomrays.move(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.83
        if (m.kind == MarshintineLanternMoths.MOTH) { MarshintineLanternMoths.move(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.86
        if (m.kind == MarshintineBees.BEE) { MarshintineBees.move(m, w, rng, px, py, pz, dt); return -1; }   /* v0.1.150 */
        if (MarshintineSkyCreatures.is(m.kind)) { MarshintineSkyCreatures.move(m, w, rng, px, py, pz, hunt, dt); return -1; }   /* v0.1.99 */
        if (m.kind == MarshintineRootmother.MOTHER) { MarshintineRootmother.move(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.88
        if (m.kind == MarshintineStratosphere.WISP || m.kind == MarshintineHollowBiomes.DRIFTER) { hover(m, w, rng, px, py, pz, hunt, dt); return -1; }   // v0.1.19 wisps fly; v0.1.23 so do Spore Drifters
        look(m, px, py, pz, dist, hunt, dt);
        if (!hunt) {
            if (seekShade(m, w, rng, dt)) return 1.1;   // v0.1.67: sun-burnt creatures walk into the shade
            if (MarshintineMonsterMinds.senses(m.kind)) MarshintineMonsterMinds.avoidLamps(m, w);   /* v0.1.249 unaware, it keeps out of lamp light */
            m.path = null;
            return 0.8;
        }
        MarshintineMonsterMinds.Sense sense = MarshintineMonsterMinds.of(m);
        boolean search = MarshintineMonsterMinds.senses(m.kind) && MarshintineMonsterMinds.searching(sense);   /* v0.1.247 out of sight: to where it last sensed you */
        if (search) { px = sense.lx; py = sense.ly; pz = sense.lz; dx = px - m.x; dz = pz - m.z; dist = Math.hypot(dx, dz); }
        if (search && dist < 1.5) { m.driven = true; m.state = 3; m.targetX = m.x; m.targetZ = m.z; m.path = null; m.headYaw = MarshintinePassiveMobs.wrap(m.headYaw + 140f * dt); return 0.4; }   /* there, it looks about */
        if (MarshintineMonsterMinds.retreating(m, dt)) { m.driven = true; m.state = 3; m.path = null; m.targetX = m.x - dx * 2; m.targetZ = m.z - dz * 2; return 1.3; }   /* v0.1.247 badly hurt: backs off */
        m.driven = true; m.state = 3; m.targetX = px; m.targetZ = pz;
        route(m, w, rng, px, py, pz, dist, dt);   // v0.1.67: plan a way round walls, trees and drops
        double reach = m.kind == GAUNT_MINER ? 2.7 : m.kind == BOG_SLIME ? 1.3 + 0.6 * (2 - m.collar) * 0.5 : 2.3;   // walkers stop 2 blocks short
        boolean close = !search && dist < reach && Math.abs(py - m.y) < 2.0;   /* (v0.1.247 never at a place you've left) */
        switch (m.kind) {
            case DRAGGS -> {   // keeps its distance and shoots
                if (search) return 1.0;   /* v0.1.247 nothing to shoot at where you were */
                if (dist < 6) { m.targetX = m.x - dx; m.targetZ = m.z - dz; }
                else if (dist < 14) { m.state = 0; m.stateTimer = 0.5f; m.yaw = (float) Math.toDegrees(Math.atan2(dx, -dz)); }
                if (dist < 22 && m.attackCooldown <= 0f) {
                    m.attackCooldown = 2.0f;
                    double sy = m.y + 1.4, ty = py + 1.0, t = dist / ARROW_SPEED;
                    double vy = (ty - sy) / Math.max(0.1, t) + 0.5 * ARROW_GRAVITY * t;
                    double l = Math.max(0.01, dist);
                    pendingArrows.add(new double[]{m.x + dx / l * 0.6, sy, m.z + dz / l * 0.6, dx / l * ARROW_SPEED, vy, dz / l * ARROW_SPEED, m.x, m.z});
                }
                return 1.0;
            }
            case PALESKEER -> {   // blinks around obstacles and closes the gap
                if (m.timer <= 0f && (dist > 10 || m.hurtTimer > 0.3f)) {
                    m.timer = 4f + rng.nextFloat() * 4f;
                    teleportNear(m, w, rng, px, py, pz, 3 + rng.nextInt(5));
                }
            }
            case BOG_SLIME -> {   // hops
                if (m.onGround && m.timer <= 0f) { m.vy = 6.2; m.timer = 0.9f + rng.nextFloat() * 0.6f; }
                if (close) attack(m, 0.8f);
                return m.onGround ? 0 : 1.6;
            }
            case CRAG_SPIDER -> {   // climbs straight up walls
                double r = Math.toRadians(m.yaw), fx = m.x + Math.sin(r) * 0.6, fz = m.z - Math.cos(r) * 0.6;
                if (MarshintinePassiveMobs.collides(w, fx, m.y + 0.1, fz) && dist > 1.5) m.vy = Math.max(m.vy, 3.4);
            }
            case SKELETON -> {   // lunges from a few blocks out
                if (!search && dist < 4.5 && dist > 2.0 && m.onGround && m.timer <= 0f) {
                    m.timer = 2.5f; double l = Math.max(0.01, dist); m.vx += dx / l * 7; m.vz += dz / l * 7; m.vy = 4.5;
                }
            }
            default -> { }
        }
        if (m.kind == MarshintineStratosphere.SENTINEL && dist < 12 && dist > 3 && m.attackCooldown <= 0f && raining) {   // v0.1.19 calls lightning in a storm
            m.attackCooldown = 4f; pendingStrikes.add(new int[]{(int) Math.floor(px), (int) Math.floor(pz)});
        }
        if (m.kind == MarshintineOldKeeps.WARDEN && hunt && dist > 5 && dist < 18 && m.timer <= 0f && m.onGround) {   // v0.1.22: a long, low leap at the player
            m.timer = 6f; double l = Math.max(0.01, dist); m.vx += dx / l * 9; m.vz += dz / l * 9; m.vy = 6.5;
        }
        if (close) attack(m, m.kind == GAUNT_MINER || m.kind == MarshintineStratosphere.SENTINEL || m.kind == MarshintineOldKeeps.WARDEN || m.kind == MarshintineCapital.REGENT ? 1.6f : 1.0f);
        return switch (m.kind) {
            case MarshintineStratosphere.SENTINEL -> 0.7;
            case MarshintineOldKeeps.WARDEN -> 0.9;
            case MarshintineHollowCathedral.WRAITH -> 0.85;
            case MarshintineCapital.REGENT -> m.hp > 0 && m.hp < MarshintineMobTuning.maxHp(m.kind) / 2 ? 1.15 : 0.8;   // v0.1.51: quicker after the Last Decree
            case MarshintineHollowBiomes.CRAWLER -> 1.7;
            case PALESKEER -> 1.6;
            case CRAG_SPIDER -> 1.5;
            case GAUNT_MINER -> 0.85;
            default -> 1.25;
        };
    }

    // ---- v0.1.67: smarter hunting ---------------------------------------------------------------------------------

    /** Room a creature needs: spiders, slimes and crawlers fit through one-block gaps. */
    static int bodyHeight(int kind) { return kind == CRAG_SPIDER || kind == BOG_SLIME || kind == MarshintineHollowBiomes.CRAWLER ? 1 : kind == PALESKEER ? 3 : 2; }

    /** The head turns and tilts to follow the player while it hunts or the player is near. */
    static void look(MarshintineGameApp.MobEntity m, double px, double py, double pz, double dist, boolean hunt, float dt) {
        if (!hunt && dist > 10) { m.headPitch *= Math.max(0f, 1f - dt * 3f); return; }
        float want = (float) Math.toDegrees(Math.atan2(px - m.x, -(pz - m.z)));
        m.headYaw = MarshintinePassiveMobs.approachAngle(m.headYaw, MarshintinePassiveMobs.wrap(want - m.bodyYaw), 240f * dt);
        float pitch = (float) Math.toDegrees(Math.atan2((py + 1.5) - (m.y + 1.6), Math.max(0.5, dist)));
        m.headPitch += (-pitch - m.headPitch) * Math.min(1f, dt * 6f);
    }

    /**
     * Sets the creature's next target on the way to the player: straight at them when the way is open, otherwise along a
     * route planned with {@link MarshintineMobPath} (re-planned about twice a second). Hunters coming from a distance
     * also spread out to either side instead of queuing in a line, and nudge apart rather than standing in each other.
     */
    static void route(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, double dist, float dt) {
        int height = bodyHeight(m.kind);
        double gx = px, gz = pz;
        if (dist > 3.5 && dist < 12 && m.kind != DRAGGS) {   // flank: a side chosen per creature
            double side = ((System.identityHashCode(m) & 1) == 0 ? -1 : 1) * Math.min(2.5, (dist - 3.5) * 0.45);
            double ux = (px - m.x) / dist, uz = (pz - m.z) / dist;
            gx += -uz * side; gz += ux * side;
        }
        for (MarshintineGameApp.MobEntity o : MarshintinePassiveMobs.worldMobs) {   // do not stand inside each other
            if (o == m || !isHostile(o.kind)) continue;
            double ox = m.x - o.x, oz = m.z - o.z, od = Math.hypot(ox, oz);
            if (od > 0.01 && od < 0.9 && Math.abs(o.y - m.y) < 1.5) { m.vx += ox / od * 2.2 * dt * 10; m.vz += oz / od * 2.2 * dt * 10; }
        }
        m.pathTimer -= dt;
        if (Math.abs(py - m.y) < 1.6 && MarshintineMobPath.straightLine(w, m.x, m.y, m.z, gx, gz, height)) {
            m.path = null; m.targetX = gx; m.targetZ = gz; return;
        }
        int fx = (int) Math.floor(m.x), fy = (int) Math.floor(m.y + 0.01), fz = (int) Math.floor(m.z);
        if (m.path == null || m.pathIdx >= m.path.length || m.pathTimer <= 0f) {
            MarshintineMobPath.Path p = MarshintineMobPath.find(w, fx, fy, fz, (int) Math.floor(gx), (int) Math.floor(py + 0.01), (int) Math.floor(gz), height, m.kind == CRAG_SPIDER);
            m.path = p == null || p.size() == 0 ? null : p.steps(); m.pathIdx = 0;
            m.pathTimer = 0.45f + rng.nextFloat() * 0.3f;
        }
        if (m.path == null) return;   // nowhere to go: stay put rather than walk into the wall
        int[] st = m.path[m.pathIdx];
        double cx = st[0] + 0.5, cz = st[2] + 0.5;
        if (Math.hypot(cx - m.x, cz - m.z) < 0.4 && Math.abs(st[1] - m.y) < 1.2) {
            m.pathIdx++;
            if (m.pathIdx >= m.path.length) { m.path = null; return; }
            st = m.path[m.pathIdx]; cx = st[0] + 0.5; cz = st[2] + 0.5;
        }
        m.targetX = cx; m.targetZ = cz; m.pathActive = true;
        m.pathDrop = st[1] < Math.floor(m.y + 0.01);
        if (st[1] > Math.floor(m.y + 0.01) + 1 && m.kind == CRAG_SPIDER) m.vy = Math.max(m.vy, 3.4);   // climb the wall on the route
    }

    /** Drovi and Skeleton Swordsmen caught in daylight walk to the nearest shade (under trees, overhangs, roofs). */
    static boolean seekShade(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, float dt) {
        if (!burnsInSun(m.kind) || daylight < 0.6f || !skyAbove(w, m.x, m.y, m.z)) return false;
        if (m.path == null || m.pathTimer <= -5f) {
            for (int k = 0; k < 14; k++) {
                int tx = (int) Math.floor(m.x) + rng.nextInt(21) - 10, tz = (int) Math.floor(m.z) + rng.nextInt(21) - 10;
                if (skyAbove(w, tx + 0.5, m.y, tz + 0.5)) continue;
                MarshintineMobPath.Path p = MarshintineMobPath.find(w, (int) Math.floor(m.x), (int) Math.floor(m.y + 0.01), (int) Math.floor(m.z), tx, (int) Math.floor(m.y), tz, 2, false);
                if (p != null && p.complete() && p.size() > 0) { m.path = p.steps(); m.pathIdx = 0; m.pathTimer = 0f; break; }
            }
            if (m.path == null) { m.pathTimer = 0f; return false; }
        }
        m.pathTimer -= dt;
        if (m.pathIdx >= m.path.length) { m.path = null; return false; }
        int[] st = m.path[m.pathIdx];
        if (Math.hypot(st[0] + 0.5 - m.x, st[2] + 0.5 - m.z) < 0.4) { m.pathIdx++; if (m.pathIdx >= m.path.length) { m.path = null; return false; } st = m.path[m.pathIdx]; }
        m.driven = true; m.state = 3; m.targetX = st[0] + 0.5; m.targetZ = st[2] + 0.5; m.pathActive = true; m.pathDrop = st[1] < Math.floor(m.y + 0.01);
        return true;
    }

    static void attack(MarshintineGameApp.MobEntity m, float cooldown) {
        if (m.attackCooldown > 0f) return;
        int d = damage(m);
        if (d <= 0) return;
        m.attackCooldown = cooldown;
        m.swingAnim = 1f;   // v0.1.67: the strike animation
        MarshintinePassiveMobs.pendingPlayerDamage += d;
        MarshintinePassiveMobs.lastAttacker = m;
    }

    /** Moves a PaleSkeer to a free 2-block-tall spot about r blocks from the player. */
    static boolean teleportNear(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, int r) {
        for (int k = 0; k < 16; k++) {
            double a = rng.nextDouble() * Math.PI * 2, tx = Math.floor(px + Math.cos(a) * r) + 0.5, tz = Math.floor(pz + Math.sin(a) * r) + 0.5;
            for (int dy = 3; dy >= -3; dy--) {
                double ty = Math.floor(py) + dy;
                if (!MarshintinePassiveMobs.collides(w, tx, ty, tz) && !MarshintinePassiveMobs.collides(w, tx, ty + 1.5, tz) && MarshintinePassiveMobs.collides(w, tx, ty - 0.5, tz)
                        && !MarshintinePassiveMobs.wetAt(w, tx, ty + 0.5, tz)) {
                    m.x = tx; m.y = ty; m.z = tz; m.vx = m.vz = m.vy = 0;
                    return true;
                }
            }
        }
        return false;
    }

    /** Dreeks swim through open water toward a swimming player, otherwise drift near the sea floor. */
    /** Lightning a Storm Sentinel calls down near the player this frame: {x, z}; the game strikes there. */
    public static final java.util.List<int[]> pendingStrikes = new java.util.ArrayList<>();

    /** Sky Wisps drift in the open air, bobbing, and dart in to sting. */
    static void hover(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        double tx, ty, tz;
        if (hunt) { tx = px; ty = py + 1.2; tz = pz; }
        else {
            if (m.timer <= 0f) { m.timer = 2.5f; m.targetX = m.x + rng.nextInt(17) - 8; m.targetZ = m.z + rng.nextInt(17) - 8; }
            tx = m.targetX; ty = m.y + Math.sin(m.walkPhase * 0.4) * 0.6; tz = m.targetZ;
        }
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double sp = hunt ? 4.2 : 1.4;
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt + Math.sin(m.walkPhase) * 0.02, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; } else m.timer = 0f;
        m.vx = m.vy = m.vz = 0;
        m.yaw = (float) Math.toDegrees(Math.atan2(dx, -dz)); m.bodyYaw = m.yaw;
        m.walkPhase += dt * 5f; m.walkAmount = 1f;
        if (hunt && l < 1.6) attack(m, 1.4f);
    }

    static void swim(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        double tx, ty, tz;
        boolean playerWet = MarshintinePassiveMobs.wetAt(w, px, py + 0.5, pz);
        if (hunt && playerWet) { tx = px; ty = py + 0.2; tz = pz; }
        else { if (m.timer <= 0f) { m.timer = 3f; m.targetX = m.x + rng.nextInt(13) - 6; m.targetZ = m.z + rng.nextInt(13) - 6; } tx = m.targetX; ty = m.y + Math.sin(m.walkPhase) * 0.2; tz = m.targetZ; }
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double sp = hunt && playerWet ? 3.2 : 1.2;
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt, nz = m.z + dz / l * sp * dt;
        if (MarshintinePassiveMobs.wetAt(w, nx, ny + 0.5, nz) && !MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else m.timer = 0f;
        m.yaw = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.bodyYaw = m.yaw;
        m.walkPhase += dt * 6f; m.walkAmount = 1f;
        if (hunt && l < 1.8) attack(m, 1.2f);
    }

    // ------------------------------------------------------------------------------------------
    // Spawning
    // ------------------------------------------------------------------------------------------

    /** Light level 0..15 at a cell: sky light scaled by daylight where the sky is open, or the nearest lamp's light. */
    public static int lightAt(InfiniteChunkWorld w, int x, int y, int z, float day) {
        int sky = 0;
        if (!MarshintineTerrainRenderer.hasRoofAbove(w, x + 0.5, y + 0.5, z + 0.5)) sky = Math.round(15 * day);
        int block = 0;
        for (int dx = -7; dx <= 7; dx++) for (int dy = -7; dy <= 7; dy++) for (int dz = -7; dz <= 7; dz++) {
            int d = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
            if (d >= 15) continue;
            int b = w.getBlockIfLoaded(x + dx, y + dy, z + dz) & 0xFF;
            if (b == 0) continue;
            int l = MarshintineBlockData.lightLevel(b);
            if (b == MarshintineStates114.STONE_HOST || b == MarshintineStates114.CLUSTER_HOST) { int sl = MarshintineLamps.spawnLight(b, w.getMeta(x + dx, y + dy, z + dz)); if (sl > 0) { block = Math.max(block, sl - d); continue; } }   /* v0.1.151 lamps and candles keep the dark things off */
            if (l > 0 && MarshintineBlockStates.emitsLight(b, w.getMeta(x + dx, y + dy, z + dz))) block = Math.max(block, l - d);
        }
        return Math.max(sky, block);
    }

    /** The creature to spawn at a dark spot, or -1. */
    public static int pickKind(BiomeProvider.Biome b, int y, boolean surface, boolean water, Random rng) {
        if (b == BiomeProvider.Biome.FUNGAL_ISLE) return -1;
        if (water) return (MarshintineTerrainGen.isDeepSea(b) || b == BiomeProvider.Biome.TEMPERATE_SEA || b == BiomeProvider.Biome.COLD_SEA) ? DREEK : -1;
        int r = rng.nextInt(100);
        if (r < 4) return PALESKEER;
        if (surface) {
            if (b == BiomeProvider.Biome.PEAT_BOG) return r < 40 ? DRAGGS : r < 70 ? BOG_SLIME : r < 85 ? DROVI : SKELETON;
            if (b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND && r < 35) return DRAGGS;
            return r < 40 ? DROVI : r < 68 ? SKELETON : CRAG_SPIDER;
        }
        if (y >= 0 && y <= 45 && r < 35) return LOST_MINER;
        if (y >= -45 && y <= -1 && r < 40) return PALE_MINER;
        if (y <= -46 && r < 35) return GAUNT_MINER;
        if (y < 20 && r > 85) return BOG_SLIME;
        return r < 55 ? DROVI : r < 78 ? SKELETON : CRAG_SPIDER;
    }

    public static MarshintineGameApp.MobEntity create(int kind, double x, double y, double z, Random rng) {
        MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, y, z);
        if (kind == BOG_SLIME) { m.collar = 0; m.hp = (float) slimeHp(0); }
        if (kind == DREEK) m.collar = rng.nextInt(100) < 15 ? 1 : 0;   // 1 = carries a Sea Harpoon
        return m;
    }

    /** A big or medium slime splits into 2..4 smaller ones. */
    public static java.util.List<MarshintineGameApp.MobEntity> split(MarshintineGameApp.MobEntity m, Random rng) {
        java.util.List<MarshintineGameApp.MobEntity> out = new java.util.ArrayList<>();
        if (m.kind != BOG_SLIME || m.collar >= 2) return out;
        int n = 2 + rng.nextInt(3);
        for (int i = 0; i < n; i++) {
            MarshintineGameApp.MobEntity s = new MarshintineGameApp.MobEntity(BOG_SLIME, m.x + rng.nextDouble() - 0.5, m.y + 0.2, m.z + rng.nextDouble() - 0.5);
            s.collar = m.collar + 1; s.hp = (float) slimeHp(s.collar); s.anger = 20f; s.vy = 4;
            out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------
    // Textures (tiles 32..63 of the mob sheet) and models
    // ------------------------------------------------------------------------------------------

    static final int T_SKEER = 32, T_SKEER_EYE = 33, T_DROVI = 34, T_DROVI_RAGS = 35, T_DREEK = 36, T_KELP = 37, T_BONE = 38, T_BONE_DARK = 39,
            T_BLADE = 40, T_SLIME = 41, T_SLIME_CORE = 42, T_SPIDER = 43, T_SPIDER_EYE = 44, T_MOSS = 45, T_HEATHER = 46, T_CANVAS = 47,
            T_MINER_SKIN = 48, T_HELMET = 49, T_LANTERN = 50, T_CHALK = 51, T_MILKY_EYE = 52, T_GAUNT = 53, T_CRYSTAL = 54, T_HANDLE = 55,
            T_RUST = 56, T_BOW = 57, T_HOLLOW = 58, T_HOLLOW_EYE = 59;   // 58, 59: v0.1.22 the Hollow Warden

    /** One texel of the hostile tiles (ARGB). */
    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_SKEER -> { double mist = Math.sin(x * 0.9 + y * 0.4) * 0.5 + 0.5; int v = (int) (196 + mist * 22 + n * 12); yield argb(255, v - 6, v - 4, v + 6); }
            case T_SKEER_EYE -> (x > 2 && x < 13 && y > 4 && y < 11) ? argb(255, 196, 120, 255) : argb(255, 20, 12, 30);
            case T_DROVI -> { double p = Math.sin(x * 1.3) * Math.cos(y * 0.8); yield argb(255, (int) (86 + p * 14 + n * 16), (int) (80 + p * 12 + n * 14), (int) (52 + n * 10)); }
            case T_DROVI_RAGS -> { boolean tartan = (x % 5 == 0) || (y % 6 == 1); yield tartan ? argb(255, 74, 52, 72) : argb(255, (int) (52 + n * 16), (int) (44 + n * 12), (int) (40 + n * 10)); }
            case T_DREEK -> { double s = Math.sin(x * 1.1 + y * 0.7); yield argb(255, (int) (52 + s * 10 + n * 12), (int) (110 + s * 16 + n * 14), (int) (106 + n * 12)); }
            case T_KELP -> { boolean strand = Math.sin(x * 2.2 + y * 0.35) > 0.2; yield strand ? argb(255, (int) (30 + n * 20), (int) (92 + n * 30), (int) (38 + n * 12)) : argb(0, 0, 0, 0); }
            case T_BONE -> { int v = (int) (220 + n * 22); yield argb(255, v, v - 6, v - 22); }
            case T_BONE_DARK -> { int v = (int) (120 + n * 20); yield argb(255, v, v - 8, v - 20); }
            case T_BLADE -> { int v = (int) (170 + (x - y) * 3 + n * 20); yield argb(255, v, v + 4, v + 12); }
            case T_SLIME -> { double c = Math.hypot(x - 7.5, y - 7.5); yield argb(150, (int) (150 + n * 20 - c * 2), (int) (170 + n * 20), (int) (70 + c * 3)); }
            case T_SLIME_CORE -> argb(230, (int) (180 + n * 30), (int) (118 + n * 20), (int) (32 + n * 10));
            case T_SPIDER -> { boolean moss = n > 0.78; yield moss ? argb(255, 70, 112, 54) : argb(255, (int) (58 + n * 18), (int) (60 + n * 18), (int) (70 + n * 18)); }
            case T_SPIDER_EYE -> argb(255, (int) (200 + n * 40), 30, 40);
            case T_MOSS -> argb(255, (int) (52 + n * 30), (int) (104 + n * 40), (int) (40 + n * 16));
            case T_HEATHER -> argb(255, (int) (150 + n * 50), (int) (70 + n * 30), (int) (170 + n * 50));
            case T_CANVAS -> { double w = Math.sin(x * 3.0) * Math.sin(y * 3.0); yield argb(255, (int) (110 + w * 10 + n * 14), (int) (88 + w * 8 + n * 10), (int) (60 + n * 8)); }
            case T_MINER_SKIN -> argb(255, (int) (170 + n * 18), (int) (132 + n * 14), (int) (108 + n * 12));
            case T_HELMET -> { int v = (int) (186 + n * 24 - y * 2); yield argb(255, v, (int) (v * 0.78), (int) (v * 0.36)); }
            case T_LANTERN -> { double d = Math.hypot(x - 7.5, y - 7.5); yield argb(255, 255, (int) Math.max(120, 236 - d * 12), (int) Math.max(40, 150 - d * 14)); }
            case T_CHALK -> { int v = (int) (226 + n * 20); yield argb(255, v, v, v - 8); }
            case T_MILKY_EYE -> (x > 3 && x < 12 && y > 4 && y < 11) ? argb(255, 214, 230, 240) : argb(255, 200, 200, 192);
            case T_GAUNT -> { boolean crack = (x * 7 + y * 3) % 11 == 0; int v = (int) (96 + n * 26); yield crack ? argb(255, 48, 46, 52) : argb(255, v, v - 2, v + 4); }
            case T_CRYSTAL -> argb(255, (int) (236 + n * 18), (int) (120 + n * 40), (int) (176 + n * 40));
            case T_HANDLE -> argb(255, (int) (112 + n * 20), (int) (74 + n * 14), (int) (40 + n * 10));
            case T_RUST -> argb(255, (int) (140 + n * 30), (int) (80 + n * 20), (int) (50 + n * 10));
            case T_BOW -> argb(255, (int) (96 + n * 16), (int) (70 + n * 12), (int) (44 + n * 10));
            case T_HOLLOW -> { boolean speck = n > 0.97; int v = (int) (26 + n * 16); yield speck ? argb(255, 156, 136, 200) : argb(255, v + 6, v, v + 16); }
            case T_HOLLOW_EYE -> { double d = Math.hypot(x - 7.5, y - 7.5); yield d < 5 ? argb(255, (int) Math.max(150, 240 - d * 14), (int) Math.max(110, 220 - d * 20), 255) : argb(255, 30, 22, 44); }
            default -> argb(255, 255, 0, 255);
        };
    }

    private static int argb(int a, int r, int g, int b) {
        r = Math.max(0, Math.min(255, r)); g = Math.max(0, Math.min(255, g)); b = Math.max(0, Math.min(255, b));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, int tile) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, tile); }

    /** Draws a hostile creature (model space: feet at 0, facing -Z). */
    public static void draw(MarshintineGameApp.MobEntity m) {
        if (MarshintineHostileModels.handles(m.kind)) { MarshintineHostileModels.draw(m); return; }   // v0.1.67
        float swing = (float) Math.sin(m.walkPhase) * 38f * m.walkAmount;
        switch (m.kind) {
            case PALESKEER -> humanoid(swing, 2.9f, 0.16f, T_SKEER, T_SKEER, T_SKEER, T_SKEER_EYE, true, m.anger > 0 ? 70f : 0f, -1);
            case DROVI -> { humanoid(swing, 1.85f, 0.22f, T_DROVI, T_DROVI_RAGS, T_DROVI_RAGS, T_DARK_EYE, false, 80f, -1); }
            case DREEK -> {
                humanoid(swing, 1.85f, 0.22f, T_DREEK, T_KELP, T_DREEK, T_DARK_EYE, false, 70f, m.collar == 1 ? 2 : -1);
                box(-0.24f, 1.2f, -0.14f, 0.24f, 1.5f, 0.14f, T_KELP);
            }
            case SKELETON -> humanoid(swing, 1.9f, 0.11f, T_BONE, T_BONE_DARK, T_BONE, T_DARK_EYE, false, m.attackCooldown > 0.5f ? 110f : 20f, 1);
            case BOG_SLIME -> {
                float s = slimeScale(m.collar), squash = m.onGround ? 1f : 1.12f;
                glPushMatrix(); glScalef(s, s * (2f - squash), s);
                box(-0.18f, 0.18f, -0.18f, 0.18f, 0.54f, 0.18f, T_SLIME_CORE);
                glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                box(-0.5f, 0f, -0.5f, 0.5f, 1f, 0.5f, T_SLIME);
                glDisable(GL_BLEND);
                glPopMatrix();
            }
            case CRAG_SPIDER -> spider(m);
            case DRAGGS -> {
                humanoid(swing, 1.9f, 0.11f, T_BONE, T_MOSS, T_BONE_DARK, T_DARK_EYE, false, 85f, 3);
                box(-0.26f, 1.15f, -0.16f, 0.26f, 1.5f, 0.16f, T_MOSS);
                box(-0.12f, 1.85f, -0.1f, 0.06f, 2.02f, 0.08f, T_HEATHER);
            }
            case LOST_MINER -> {
                humanoid(swing, 1.8f, 0.22f, T_MINER_SKIN, T_CANVAS, T_CANVAS, T_DARK_EYE, false, m.anger > 0 ? 100f : 0f, 0);
                box(-0.27f, 1.72f, -0.27f, 0.27f, 1.86f, 0.27f, T_HELMET);
                box(0.24f, 0.92f, -0.08f, 0.36f, 1.08f, 0.06f, T_LANTERN);   // belt lantern
            }
            case PALE_MINER -> {
                humanoid(swing, 1.8f, 0.2f, T_CHALK, T_CANVAS, T_CHALK, T_MILKY_EYE, false, m.anger > 0 ? 100f : 10f, 0);
                box(-0.26f, 1.72f, -0.26f, 0.26f, 1.84f, 0.26f, T_RUST);
            }
            case GAUNT_MINER -> {
                glPushMatrix(); glScalef(1.15f, 1.15f, 1.15f);
                humanoid(swing * 0.6f, 2.0f, 0.24f, T_GAUNT, T_GAUNT, T_GAUNT, T_MILKY_EYE, false, m.attackCooldown > 1f ? 120f : 30f, 4);
                box(-0.3f, 1.3f, 0.05f, -0.1f, 1.55f, 0.25f, T_CRYSTAL);
                box(0.12f, 1.1f, 0.06f, 0.3f, 1.4f, 0.22f, T_CRYSTAL);
                glPopMatrix();
            }
            case MarshintineStratosphere.SENTINEL -> {   // a tall cloud-stone warden with a rod-tipped spear
                glPushMatrix(); glScalef(1.2f, 1.2f, 1.2f);
                humanoid(swing * 0.5f, 2.2f, 0.26f, T_CHALK, T_GAUNT, T_GAUNT, T_SKEER_EYE, false, m.attackCooldown > 1f ? 120f : 25f, 2);
                box(-0.34f, 1.55f, -0.2f, 0.34f, 1.85f, 0.2f, T_HELMET);    // shoulder plates
                box(-0.06f, 2.5f, -0.06f, 0.06f, 2.85f, 0.06f, T_BLADE);    // crest rod
                glPopMatrix();
            }
            case MarshintineOldKeeps.WARDEN -> {   // v0.1.22: a towering figure of hollowstone with a violet eye and a crown of shards
                glPushMatrix(); glScalef(1.45f, 1.45f, 1.45f);
                humanoid(swing * 0.45f, 2.3f, 0.3f, T_HOLLOW, T_HOLLOW, T_HOLLOW, T_HOLLOW_EYE, true, m.attackCooldown > 1f ? 130f : 20f, -1);
                box(-0.36f, 1.6f, -0.22f, 0.36f, 1.9f, 0.22f, T_HOLLOW);
                for (int i = -2; i <= 2; i++) box(i * 0.1f - 0.03f, 2.42f, -0.03f, i * 0.1f + 0.03f, 2.6f + (2 - Math.abs(i)) * 0.09f, 0.03f, T_HOLLOW_EYE);
                glPopMatrix();
            }
            case MarshintineHollowCathedral.WRAITH -> {   // v0.1.38: a tall hooded figure in grave-pale robes, eyes like coals, a lantern held out
                float hover = (float) Math.sin(m.walkPhase * 0.5) * 0.08f;
                glPushMatrix(); glTranslatef(0, 0.15f + hover, 0); glScalef(1.35f, 1.35f, 1.35f);
                humanoid(swing * 0.2f, 2.3f, 0.26f, T_CHALK, T_CHALK, T_CHALK, T_HOLLOW_EYE, true, m.attackCooldown > 1f ? 115f : 35f, -1);
                box(-0.32f, 0.0f, -0.26f, 0.32f, 1.25f, 0.26f, T_CHALK);              // the robe's skirt, hiding the legs
                box(-0.3f, 1.95f, -0.3f, 0.3f, 2.55f, 0.32f, T_BONE_DARK);            // the hood
                box(-0.18f, 2.05f, -0.34f, 0.18f, 2.4f, -0.3f, T_DARK_EYE);           // the shadow under it
                box(-0.12f, 2.18f, -0.35f, -0.04f, 2.24f, -0.33f, T_HOLLOW_EYE);       // two coal eyes
                box(0.04f, 2.18f, -0.35f, 0.12f, 2.24f, -0.33f, T_HOLLOW_EYE);
                box(0.42f, 0.95f, -0.62f, 0.62f, 1.2f, -0.42f, T_LANTERN);            // the lantern
                glPopMatrix();
            }
            case MarshintineCapital.REGENT -> {   // v0.1.51: a tall, gaunt ruler in a dark, rotted robe of state, a crown of gold and gloamite, a sceptre
                float sway = (float) Math.sin(m.walkPhase * 0.4) * 0.04f;
                glPushMatrix(); glTranslatef(0, sway, 0); glScalef(1.5f, 1.5f, 1.5f);
                humanoid(swing * 0.3f, 2.35f, 0.27f, T_GAUNT, T_BONE_DARK, T_BONE_DARK, T_HOLLOW_EYE, true, m.attackCooldown > 1f ? 125f : 30f, -1);
                box(-0.36f, 0.0f, -0.28f, 0.36f, 1.3f, 0.28f, T_BONE_DARK);           // the robe of state, to the floor
                box(-0.38f, 1.25f, -0.3f, 0.38f, 1.32f, 0.3f, T_LANTERN);              // its gold hem at the waist
                box(-0.42f, 1.62f, -0.3f, 0.42f, 1.9f, 0.3f, T_CHALK);                 // a pale ermine mantle on the shoulders
                box(-0.24f, 2.38f, -0.24f, 0.24f, 2.48f, 0.24f, T_LANTERN);           // the crown's band
                for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k += 2) {
                    box(i * 0.18f - 0.03f, 2.48f, k * 0.21f - 0.03f, i * 0.18f + 0.03f, 2.62f + (i == 0 ? 0.06f : 0f), k * 0.21f + 0.03f, T_LANTERN);   // its points
                }
                box(-0.05f, 2.5f, -0.27f, 0.05f, 2.6f, -0.24f, T_HOLLOW_EYE);         // the gloamite at its front
                box(0.5f, 0.2f, -0.5f, 0.56f, 1.7f, -0.44f, T_LANTERN);               // the sceptre's shaft
                box(0.45f, 1.7f, -0.55f, 0.61f, 1.86f, -0.39f, T_CRYSTAL);             // and its head
                glPopMatrix();
            }
            case MarshintineHollowBiomes.CRAWLER -> {   // v0.1.23: a low, many-legged clump of mould with a pale eye-spot
                float k = (float) Math.sin(m.walkPhase * 2.2) * 0.06f;
                box(-0.42f, 0.12f + k, -0.5f, 0.42f, 0.42f + k, 0.5f, T_MOSS);
                box(-0.3f, 0.42f + k, -0.36f, 0.3f, 0.56f + k, 0.3f, T_HOLLOW);
                box(-0.1f, 0.3f + k, -0.56f, 0.1f, 0.44f + k, -0.5f, T_HOLLOW_EYE);
                for (int i = 0; i < 3; i++) for (int s = -1; s <= 1; s += 2) {
                    float z = -0.32f + i * 0.32f, lift = (float) Math.abs(Math.sin(m.walkPhase * 2.2 + i + s)) * 0.12f;
                    box(s * 0.42f, lift, z - 0.05f, s * 0.42f + s * 0.26f, 0.22f + lift, z + 0.05f, T_HOLLOW);
                }
            }
            case MarshintineHollowBiomes.DRIFTER -> {   // v0.1.23: a bobbing puffball trailing spore threads
                float bob = (float) Math.sin(m.walkPhase * 0.7) * 0.15f;
                glPushMatrix(); glTranslatef(0, 0.9f + bob, 0);
                box(-0.32f, -0.26f, -0.32f, 0.32f, 0.3f, 0.32f, T_MOSS);
                box(-0.2f, 0.3f, -0.2f, 0.2f, 0.42f, 0.2f, T_HOLLOW);
                for (int i = 0; i < 4; i++) { float a = i * 1.57f + m.walkPhase * 0.3f; float x = (float) Math.cos(a) * 0.18f, z = (float) Math.sin(a) * 0.18f; box(x - 0.03f, -0.75f, z - 0.03f, x + 0.03f, -0.26f, z + 0.03f, T_HOLLOW_EYE); }
                glPopMatrix();
            }
            case MarshintineStratosphere.WISP -> {   // a glowing mote with a soft halo
                float bob = (float) Math.sin(m.walkPhase) * 0.12f;
                glPushMatrix(); glTranslatef(0, 0.6f + bob, 0);
                box(-0.16f, -0.16f, -0.16f, 0.16f, 0.16f, 0.16f, T_LANTERN);
                glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
                box(-0.32f, -0.32f, -0.32f, 0.32f, 0.32f, 0.32f, T_SLIME);
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_BLEND);
                glPopMatrix();
            }
            default -> { }
        }
    }

    static final int T_DARK_EYE = 2;   // the passive sheet's dark tile

    /**
     * A humanoid of the given height: legs, body, arms (raised by armRaise degrees when attacking) and head.
     * tool: -1 none, 0 pickaxe, 1 broadsword, 2 harpoon, 3 bow, 4 mattock.
     */
    static void humanoid(float swing, float height, float limb, int skin, int body, int legsTile, int eyes, boolean longArms, float armRaise, int tool) {
        float k = height / 1.85f, legLen = 0.82f * k, bodyTop = legLen + 0.66f * k, half = 0.24f * Math.max(0.75f, k * 0.8f);
        for (int side = -1; side <= 1; side += 2) {
            glPushMatrix(); glTranslatef(side * 0.11f, legLen, 0f); glRotatef(swing * side, 1, 0, 0);
            box(-limb / 2, -legLen, -limb / 2, limb / 2, 0f, limb / 2, legsTile);
            glPopMatrix();
        }
        box(-half, legLen, -0.13f, half, bodyTop, 0.13f, body);
        float armLen = (longArms ? 1.0f : 0.68f) * k;
        for (int side = -1; side <= 1; side += 2) {
            glPushMatrix(); glTranslatef(side * (half + limb / 2), bodyTop - 0.06f, 0f);
            glRotatef(-swing * side + (side == 1 ? armRaise : armRaise * 0.6f), 1, 0, 0);   /* v0.1.202 fix: raised arms come up in front, not behind */
            box(-limb / 2, -armLen, -limb / 2, limb / 2, 0f, limb / 2, skin);
            if (side == 1 && tool >= 0) toolInHand(tool, armLen);
            glPopMatrix();
        }
        float hs = 0.24f * Math.min(1.1f, Math.max(0.8f, k * 0.85f));
        box(-hs, bodyTop, -hs, hs, bodyTop + hs * 2, hs, skin);
        box(-hs * 0.7f, bodyTop + hs * 1.05f, -hs - 0.01f, -hs * 0.15f, bodyTop + hs * 1.35f, -hs, eyes);
        box(hs * 0.15f, bodyTop + hs * 1.05f, -hs - 0.01f, hs * 0.7f, bodyTop + hs * 1.35f, -hs, eyes);
    }

    static void toolInHand(int tool, float armLen) {
        glPushMatrix(); glTranslatef(0f, -armLen + 0.06f, -0.04f);
        switch (tool) {
            case 0 -> { box(-0.025f, -0.05f, -0.55f, 0.025f, 0.0f, 0.05f, T_HANDLE); box(-0.03f, -0.08f, -0.6f, 0.03f, 0.14f, -0.52f, T_RUST); }
            case 1 -> { box(-0.025f, -0.04f, -0.12f, 0.025f, 0.02f, 0.04f, T_HANDLE); box(-0.09f, -0.04f, -0.16f, 0.09f, 0.0f, -0.12f, T_BLADE); box(-0.04f, -0.03f, -0.82f, 0.04f, 0.0f, -0.16f, T_BLADE); }
            case 2 -> { box(-0.02f, -0.02f, -0.9f, 0.02f, 0.02f, 0.3f, T_HANDLE); box(-0.04f, -0.04f, -1.05f, 0.04f, 0.04f, -0.9f, T_BLADE); }
            case 3 -> { box(-0.02f, -0.4f, -0.1f, 0.02f, 0.4f, -0.05f, T_BOW); }
            case 4 -> { box(-0.03f, -0.05f, -0.75f, 0.03f, 0.0f, 0.05f, T_HANDLE); box(-0.08f, -0.1f, -0.82f, 0.08f, 0.2f, -0.68f, T_GAUNT); }
            default -> { }
        }
        glPopMatrix();
    }

    static void spider(MarshintineGameApp.MobEntity m) {
        float swing = (float) Math.sin(m.walkPhase * 1.6f) * 22f * m.walkAmount;
        box(-0.3f, 0.3f, 0.0f, 0.3f, 0.75f, 0.65f, T_SPIDER);        // abdomen
        box(-0.2f, 0.3f, -0.38f, 0.2f, 0.6f, 0.02f, T_SPIDER);       // body
        box(-0.16f, 0.32f, -0.66f, 0.16f, 0.58f, -0.36f, T_SPIDER);  // head
        box(-0.12f, 0.46f, -0.67f, -0.04f, 0.52f, -0.66f, T_SPIDER_EYE);
        box(0.04f, 0.46f, -0.67f, 0.12f, 0.52f, -0.66f, T_SPIDER_EYE);
        for (int i = 0; i < 4; i++) for (int side = -1; side <= 1; side += 2) {
            glPushMatrix(); glTranslatef(side * 0.18f, 0.48f, -0.3f + i * 0.13f);
            glRotatef(side * (35f - i * 22f) + swing * ((i % 2 == 0) ? 1 : -1), 0, 1, 0);
            glRotatef(-side * 35f, 0, 0, 1);
            box(side > 0 ? 0f : -0.75f, -0.03f, -0.03f, side > 0 ? 0.75f : 0f, 0.03f, 0.03f, T_SPIDER);
            glPopMatrix();
        }
    }
}
