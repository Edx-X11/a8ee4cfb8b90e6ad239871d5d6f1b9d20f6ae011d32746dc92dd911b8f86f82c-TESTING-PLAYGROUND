package xyz.etworks.marshintine;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Highland Minds for monsters (Alpha v0.1.247).
 *
 * <p>The night hunters (Drovi, Skeleton Swordsmen, Draggs, Bog Slimes, Gaunt Miners, and Crag Spiders in the dark) used
 * to know where you were from eighteen blocks away, through rock. Now they have to sense you:</p>
 * <ul>
 *   <li><b>sight:</b> a clear line from their eyes to yours, within 16 blocks (8 while you sneak);</li>
 *   <li><b>hearing:</b> your footsteps within 7 blocks, or 14 while you sprint (nothing while you sneak);</li>
 *   <li><b>touch:</b> anything within two and a half blocks, and whoever hits them.</li>
 * </ul>
 * <p>Once they have sensed you they remember where for {@link #MEMORY} seconds: out of sight, they go to the last place
 * they sensed you and look about there, then give up. One that finds you calls its own kind within twelve blocks.
 * The living ones (miners, spiders and Draggs) back off for a few seconds when badly hurt, once, then come back; the
 * undead and slimes fight on.</p>
 *
 * <p><b>v0.1.248:</b> the Hollow's Mould Crawlers think this way too, and sneaking while looking at one of these creatures
 * tells you what it knows of you: unaware, hunting you, searching where it last sensed you, or backing off.</p>
 *
 * <p><b>v0.1.249:</b> lantern light keeps them off. A creature of these that hasn't sensed you won't wander into ground a
 * lamp lights to {@link #SHUN_LIGHT} or more (about four blocks from a lantern): it turns back. Hunting, it comes anyway.</p>
 *
 * <p><b>v0.1.250:</b> cave dwellers (the Gaunt Miner and the Hollow's Mould Crawler) live in the dark. With no light on you they
 * see you only close by ({@link #DARK_SIGHT}); carry a light, or stand in lamp light, and they see you from far off
 * ({@link #GLOW_SIGHT}), sneaking or not. Their hearing is everyone's.</p>
 *
 * <p>Minds aren't saved: they live as long as the creature does, like the animals' (MarshintineMinds).</p>
 */
public final class MarshintineMonsterMinds {
    private MarshintineMonsterMinds() {}

    public static final double SIGHT = 16, SNEAK_SIGHT = 8, HEAR_WALK = 7, HEAR_SPRINT = 14, TOUCH = 2.5, CALL = 12;
    public static final float MEMORY = 12f, RETREAT = 5f, LOOK_EVERY = 0.25f;
    public static final int SHUN_LIGHT = 11;
    public static final double DARK_SIGHT = 6, DARK_SNEAK_SIGHT = 3, GLOW_SIGHT = 24;   /* v0.1.250 cave dwellers' eyes */
    public static final int GLOW_LIGHT = 8;   /* lamp light on you this bright shows you to them */
    /** v0.1.250: whether you hold something that gives light (set each frame by the game). */
    public static volatile boolean playerCarriesLight;   /* v0.1.249 lamp light it won't wander into */

    /** What a monster knows: where it last sensed you, how long ago, and whether it has already backed off once. */
    public static final class Sense {
        public double lx, ly, lz;
        public float ago = 999f, check, retreat;
        public boolean retreated;
        public double checkedX = Double.NaN, checkedZ = Double.NaN;   /* v0.1.249 the last wander target it looked at for lamp light */
    }
    static final Map<MarshintineGameApp.MobEntity, Sense> SENSES = new WeakHashMap<>();

    /** Which creatures think this way. */
    public static boolean senses(int kind) {
        return kind == MarshintineHostiles.DROVI || kind == MarshintineHostiles.SKELETON || kind == MarshintineHostiles.DRAGGS
                || kind == MarshintineHostiles.BOG_SLIME || kind == MarshintineHostiles.GAUNT_MINER || kind == MarshintineHostiles.CRAG_SPIDER
                || kind == MarshintineHollowBiomes.CRAWLER;   /* v0.1.248 */
    }
    /** Which back off when badly hurt: the living, not the undead, slimes or anything else. */
    public static boolean fleesWhenHurt(int kind) {
        return kind == MarshintineHostiles.LOST_MINER || kind == MarshintineHostiles.PALE_MINER || kind == MarshintineHostiles.CRAG_SPIDER || kind == MarshintineHostiles.DRAGGS;
    }
    public static double sightRange(boolean sneaking) { return sneaking ? SNEAK_SIGHT : SIGHT; }
    /** v0.1.250: the cave dwellers, who see in the dark by your light. */
    public static boolean caveDweller(int kind) { return kind == MarshintineHostiles.GAUNT_MINER || kind == MarshintineHollowBiomes.CRAWLER; }
    /** How far a creature of this kind sees you: a cave dweller by whether you glow, the rest as before. */
    public static double sightRange(int kind, boolean sneaking, boolean glowing) {
        if (!caveDweller(kind)) return sightRange(sneaking);
        return glowing ? GLOW_SIGHT : sneaking ? DARK_SNEAK_SIGHT : DARK_SIGHT;
    }
    private static long glowAtMs; private static int glowX = Integer.MIN_VALUE, glowY, glowZ; private static boolean glowLamp;
    /** Whether you glow: a light in hand, or lamp light on you (looked up at most twice a second, as it's costly). */
    static boolean playerGlows(InfiniteChunkWorld w, double px, double py, double pz) {
        if (playerCarriesLight) return true;
        int x = (int) Math.floor(px), y = (int) Math.floor(py + 0.5), z = (int) Math.floor(pz);
        long now = System.currentTimeMillis();
        synchronized (SENSES) {
            if (x != glowX || y != glowY || z != glowZ || now - glowAtMs > 500) {
                glowLamp = MarshintineHostiles.lightAt(w, x, y, z, 0f) >= GLOW_LIGHT;
                glowX = x; glowY = y; glowZ = z; glowAtMs = now;
            }
            return glowLamp;
        }
    }
    public static double hearRange(boolean moving, boolean sneaking, boolean sprinting) { return !moving || sneaking ? 0 : sprinting ? HEAR_SPRINT : HEAR_WALK; }
    /** Whether a monster this far away (three dimensions) senses you, given whether it has a clear line to you. */
    public static boolean sensed(double dist, boolean clearLine, boolean moving, boolean sneaking, boolean sprinting) {
        if (dist < TOUCH) return true;
        if (dist < hearRange(moving, sneaking, sprinting)) return true;
        return clearLine && dist < sightRange(sneaking);
    }
    /** It senses you at (x, y, z) now. */
    public static void note(Sense s, double x, double y, double z) { s.lx = x; s.ly = y; s.lz = z; s.ago = 0f; }
    /** Time passes. */
    public static void step(Sense s, float dt) { s.ago += dt; if (s.retreat > 0) s.retreat = Math.max(0f, s.retreat - dt); }
    public static boolean remembers(Sense s) { return s != null && s.ago < MEMORY; }
    /** It remembers you but hasn't sensed you just now: it's going to where you were. */
    public static boolean searching(Sense s) { return remembers(s) && s.ago > LOOK_EVERY * 2.5f; }
    /** Whether it should start backing off: living, badly hurt (under three tenths of its health), and not yet once. */
    public static boolean startsRetreat(Sense s, int kind, double hp, double maxHp) { return s != null && !s.retreated && fleesWhenHurt(kind) && hp > 0 && hp < maxHp * 0.3; }

    /** Whether lamp light this bright turns a wandering creature back (v0.1.249). */
    public static boolean shuns(int lampLight) { return lampLight >= SHUN_LIGHT; }
    /** The wander target turned back the other way from where it stands. */
    public static double[] turnedBack(double x, double z, double tx, double tz) { return new double[]{x - (tx - x), z - (tz - z)}; }
    /** Wandering, unaware: a new target in lamp light is turned back (each new target is looked at once, as lamp light is costly to find). */
    static void avoidLamps(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w) {
        if (m.state != MarshintinePassiveMobs.WANDER) return;
        Sense s = sense(m);
        if (m.targetX == s.checkedX && m.targetZ == s.checkedZ) return;
        int lamp = MarshintineHostiles.lightAt(w, (int) Math.floor(m.targetX), (int) Math.floor(m.y + 0.5), (int) Math.floor(m.targetZ), 0f);   /* day 0: lamps only, not the sun */
        if (shuns(lamp)) { double[] t = turnedBack(m.x, m.z, m.targetX, m.targetZ); m.targetX = t[0]; m.targetZ = t[1]; }
        s.checkedX = m.targetX; s.checkedZ = m.targetZ;
    }

    /** What it knows of you, for the sneak-and-look line (v0.1.248). */
    public static String describe(Sense s) {
        if (s != null && s.retreat > 0) return "backing off";
        if (!remembers(s)) return "unaware of you";
        return searching(s) ? "searching where it last sensed you" : "hunting you";
    }
    /** Whether the sneak-and-look line has something to say about this creature. */
    public static boolean readable(MarshintineGameApp.MobEntity m) { return m != null && (senses(m.kind) || fleesWhenHurt(m.kind) && of(m) != null); }
    public static String describe(MarshintineGameApp.MobEntity m) { return describe(of(m)); }

    public static Sense of(MarshintineGameApp.MobEntity m) { synchronized (SENSES) { return SENSES.get(m); } }
    static Sense sense(MarshintineGameApp.MobEntity m) { synchronized (SENSES) { return SENSES.computeIfAbsent(m, k -> new Sense()); } }

    /** The hunt test for the creatures that think this way: called from MarshintineHostiles.hunting each frame. */
    static boolean hunts(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, double px, double py, double pz, double flatDist, float dt) {
        Sense s = sense(m);
        step(s, dt);
        if (m.hurtTimer > 0.3f) note(s, px, py, pz);   /* whoever hits it, it knows where they are */
        s.check -= dt;
        if (s.check <= 0f) {
            s.check = LOOK_EVERY + (System.identityHashCode(m) & 7) * 0.01f;   /* spread the looking over the frames */
            double dist = Math.sqrt(flatDist * flatDist + (py - m.y) * (py - m.y));
            boolean glow = caveDweller(m.kind) && dist < GLOW_SIGHT && playerGlows(w, px, py, pz);   /* v0.1.250 */
            double sight = sightRange(m.kind, MarshintineHostiles.playerSneaking, glow);
            boolean line = dist < sight && MarshintineMinds.clearLine(w, m.x, m.y + 1.5, m.z, px, py + 1.6, pz);
            if (sensed(dist, line && dist < sight, MarshintineHostiles.playerMoving, MarshintineHostiles.playerSneaking, MarshintineMinds.psprint) || (line && dist < sight)) {
                boolean fresh = !remembers(s);
                note(s, px, py, pz);
                if (fresh) alarm(m, px, py, pz, flatDist);
            }
        }
        return remembers(s);
    }

    /** One that has just found you calls its own kind near it, who then know where you are too. */
    static void alarm(MarshintineGameApp.MobEntity m, double px, double py, double pz, double dist) {
        int called = 0;
        for (MarshintineGameApp.MobEntity o : MarshintinePassiveMobs.worldMobs) {
            if (o == m || o.kind != m.kind || o.hp <= 0 || Math.hypot(o.x - m.x, o.z - m.z) > CALL || Math.abs(o.y - m.y) > 6) continue;
            Sense os = sense(o);
            if (!remembers(os)) { note(os, px, py, pz); called++; }
        }
        if (called > 0) SoundEngine.playMobCall(m.kind, dist);
    }

    /** Backing off: true while it should be getting away from you (its steering then heads the other way). */
    static boolean retreating(MarshintineGameApp.MobEntity m, float dt) {
        Sense s = of(m);
        if (s == null) { if (!fleesWhenHurt(m.kind)) return false; s = sense(m); }
        if (startsRetreat(s, m.kind, m.hp, MarshintineMobTuning.maxHp(m.kind))) { s.retreated = true; s.retreat = RETREAT; }
        if (s.retreat > 0 && !senses(m.kind)) s.retreat = Math.max(0f, s.retreat - dt);   /* the minds above step themselves; the miners don't */
        return s.retreat > 0;
    }
}
