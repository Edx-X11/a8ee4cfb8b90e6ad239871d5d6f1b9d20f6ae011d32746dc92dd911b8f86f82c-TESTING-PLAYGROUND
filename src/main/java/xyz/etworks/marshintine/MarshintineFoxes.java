package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.221: foxes and badgers, done properly.
 * <ul>
 *   <li><b>Foxes</b> get a chunkier, friendlier build (a big head with white cheeks and muzzle, tall black-tipped ears,
 *       a thick white-tipped brush, black socks), and snow foxes are white in snowy country. A hungry fox stalks
 *       chickens, ducks and hares in a low crouch, then leaps and pounces. It picks up food, eggs and bones in its mouth
 *       and carries them about, eats what it carries when it's hungry, and lets go of it when hurt or killed. By day it
 *       sleeps curled up with its brush round its nose, in the shade of a tree if it can find one; now and then it sits.</li>
 *   <li><b>Badgers</b> get the same chunky style, sleep curled up by day, dig and forage at night, carry eggs and food in
 *       their mouths, and bite back when hit.</li>
 * </ul>
 * Their minds (MarshintineMinds) still decide when they notice you, run, sleep and wake; this adds what they do.
 */
public final class MarshintineFoxes {
    private MarshintineFoxes() {}

    public static final int FOX = MarshintineFauna.FOX, BADGER = MarshintineFauna.BADGER;
    public static final int SNOW = 1;   /* coat bit: a snow fox */
    static final int EGG = 154, BONE = MarshintineItemRegistry.BONE;
    public static final double LEAP_AT = 3.2, STALK_SPEED = 0.55, LEAP_SPEED = 2.8, PREY_RANGE = 14;
    public static final float BITE = 3f, HUNGER_RATE = 1f / 240f;

    /** What a fox or badger is up to. */
    public static final class Ways {
        public MarshintineGameApp.MobEntity prey; public boolean stalking, leaping, airborne;
        public float guardCheck;   /* v0.1.262 time to the next look for a lamp by its prey */
        public int item, itemTag; public MarshintineGameApp.ItemDrop after;
        public float hunger = 0.3f, sitT, digT, eatT, anger, biteCd, huntCd;
        public int pin;   /* a showcase pose held: 1 asleep, 2 sitting, 3 stalking, 4 digging */
    }
    static final WeakHashMap<MarshintineGameApp.MobEntity, Ways> WAYS = new WeakHashMap<>();
    public static Ways of(MarshintineGameApp.MobEntity m) { return WAYS.computeIfAbsent(m, k -> new Ways()); }
    public static boolean owns(int kind) { return kind == FOX || kind == BADGER; }
    static MarshintineGameApp app;

    public static boolean isPrey(int kind) { return kind == MarshintinePassiveMobs.CHICKEN || kind == MarshintinePassiveMobs.DUCK || kind == MarshintineFauna.HARE; }
    /** What it will pick up: food, eggs and (a fox) bones. */
    public static boolean wants(int kind, int id) {
        if (id <= 0) return false;
        if (id == EGG) return true;
        if (kind == FOX && id == BONE) return true;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        return d != null && d.isEdible();
    }
    static boolean edible(int id) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); return id == EGG || d != null && d.isEdible(); }
    static boolean asleep(MarshintineGameApp.MobEntity m) { Ways w = WAYS.get(m); if (w != null && w.pin == 1) return true; MarshintineMinds.Mind d = MarshintineMinds.of(m); return d != null && d.asleep; }

    /** Once a frame: coats, hunger, items picked up, eaten and let go, bites, digging and sitting. */
    static void tick(MarshintineGameApp a, float dt) {
        app = a;
        for (MarshintineGameApp.MobEntity m : new ArrayList<>(a.mobs)) {
            if (!owns(m.kind)) continue;
            if (!m.styled) { m.styled = true; if (m.kind == FOX && snowy(a, m)) m.coat |= SNOW; }
            Ways f = of(m);
            if (f.pin != 0) continue;
            if (m.hurtTimer > 0.3f) {   /* hurt: lets go of what it carries; a badger turns on you */
                letGo(a, m, f);
                f.prey = null; f.stalking = f.leaping = false; f.sitT = f.digT = 0;
                if (m.kind == BADGER && !m.bond) f.anger = 8f;
            }
            if (f.anger > 0) f.anger = Math.max(0f, f.anger - dt);
            if (f.biteCd > 0) f.biteCd -= dt;
            if (f.huntCd > 0) f.huntCd -= dt;
            if (asleep(m)) { f.prey = null; f.stalking = f.leaping = false; f.sitT = f.digT = 0; continue; }
            f.hunger = Math.min(1f, f.hunger + HUNGER_RATE * dt);
            if (f.sitT > 0) { f.sitT -= dt; if (m.walkAmount > 0.3f) f.sitT = 0; }
            if (f.digT > 0) { f.digT -= dt; m.graze = Math.max(m.graze, 0.8f); }
            if (f.item != 0 && edible(f.item) && f.hunger > 0.25f) {   /* eats what it carries */
                f.eatT += dt;
                if (f.eatT > 3f) { f.item = 0; f.itemTag = 0; f.eatT = 0; f.hunger = 0f; SoundEngine.playPop(); }
            } else f.eatT = 0;
            if (f.item == 0 && f.after == null) {   /* something it wants lying about? */
                MarshintineGameApp.ItemDrop best = null; double bd = 8;
                for (MarshintineGameApp.ItemDrop d : a.drops) {
                    if (!wants(m.kind, d.blockId) || Math.abs(d.y - m.y) > 3) continue;
                    double dd = Math.hypot(d.x - m.x, d.z - m.z); if (dd < bd) { bd = dd; best = d; }
                }
                f.after = best;
            }
            if (f.after != null) {
                if (!a.drops.contains(f.after) || f.item != 0) f.after = null;
                else if (Math.hypot(f.after.x - m.x, f.after.z - m.z) < 0.9 && Math.abs(f.after.y - m.y) < 1.5) {
                    f.item = f.after.blockId; f.itemTag = f.after.tag; a.drops.remove(f.after); f.after = null; SoundEngine.playPop();
                }
            }
            if (m.kind == FOX && f.prey == null && f.huntCd <= 0 && f.hunger > 0.5f && f.after == null) f.prey = findPrey(a, m);
            if (f.prey != null && (!a.mobs.contains(f.prey) || Math.hypot(f.prey.x - m.x, f.prey.z - m.z) > PREY_RANGE + 6)) {
                if (!a.mobs.contains(f.prey)) f.hunger = Math.max(0f, f.hunger - 0.5f);   /* caught it */
                f.prey = null; f.stalking = f.leaping = false; f.huntCd = 6f;
            }
            if (f.prey != null && !f.leaping && (f.guardCheck -= dt) <= 0f) { f.guardCheck = 1f; if (giveUp(a.chunkWorld, f)) f.huntCd = 6f; }   /* v0.1.262 its prey ran into lamp light */
            if (f.leaping) {   /* in the air; on landing, the pounce */
                if (!m.onGround) f.airborne = true;
                else if (f.airborne) {
                    f.leaping = f.airborne = false; f.huntCd = 1.5f;
                    if (f.prey != null && Math.hypot(f.prey.x - m.x, f.prey.z - m.z) < 1.4 && Math.abs(f.prey.y - m.y) < 1.5) a.damageMob(f.prey, BITE, false);
                }
            }
            if (f.prey == null && f.after == null && f.anger <= 0 && m.state == 0 && m.walkAmount < 0.1f && f.sitT <= 0 && f.digT <= 0 && a.worldRng.nextFloat() < dt * 0.08f) {
                if (m.kind == BADGER && MarshintineMinds.night()) f.digT = 2.5f + a.worldRng.nextFloat() * 2f; else f.sitT = 4f + a.worldRng.nextFloat() * 5f;
            }
        }
    }
    static boolean snowy(MarshintineGameApp a, MarshintineGameApp.MobEntity m) {
        BiomeProvider.Biome b = BiomeProvider.getBiomeAt(a.activeRealmSeed, (int) Math.floor(m.x), (int) Math.floor(m.z));
        return b == BiomeProvider.Biome.SNOWY_WOODLAND || b == BiomeProvider.Biome.SNOWY_SPRUCE_FOREST || b == BiomeProvider.Biome.SNOWY_TUNDRA || b == BiomeProvider.Biome.SNOWY_CRAGS;
    }
    /** v0.1.262 lamp light this bright at a bird keeps a fox off it: the crofter's lantern by the hen run. */
    public static final int GUARD_LIGHT = 11;
    /** Whether a lamp (not the sun) lights the spot a creature stands on brightly enough to guard it from foxes. */
    public static boolean lampGuarded(InfiniteChunkWorld w, double x, double y, double z) {
        return w != null && MarshintineHostiles.lightAt(w, (int) Math.floor(x), (int) Math.floor(y + 0.3), (int) Math.floor(z), 0f) >= GUARD_LIGHT;
    }
    static MarshintineGameApp.MobEntity findPrey(MarshintineGameApp a, MarshintineGameApp.MobEntity m) { return pickPrey(a.mobs, m, a.chunkWorld); }
    /** The nearest prey it can see that no lamp guards (v0.1.262), or null. */
    static MarshintineGameApp.MobEntity pickPrey(List<MarshintineGameApp.MobEntity> mobs, MarshintineGameApp.MobEntity m, InfiniteChunkWorld w) {
        MarshintineGameApp.MobEntity best = null; double bd = PREY_RANGE;
        for (MarshintineGameApp.MobEntity o : mobs) {
            if (o == m || !isPrey(o.kind) || o.name != null || o.leash != 0 || Math.abs(o.y - m.y) > 3) continue;
            double d = Math.hypot(o.x - m.x, o.z - m.z);
            if (d < bd && MarshintineMinds.clearLine(w, m.x, m.y + 0.4, m.z, o.x, o.y + 0.3, o.z) && !lampGuarded(w, o.x, o.y, o.z)) { bd = d; best = o; }
        }
        return best;
    }
    /** v0.1.262 the prey it's stalking stands in lamp light: it gives up the hunt. */
    static boolean giveUp(InfiniteChunkWorld w, Ways f) {
        if (f.prey == null || f.leaping || !lampGuarded(w, f.prey.x, f.prey.y, f.prey.z)) return false;
        f.prey = null; f.stalking = false; return true;
    }
    /** Drops what it carries where it stands. */
    static void letGo(MarshintineGameApp a, MarshintineGameApp.MobEntity m, Ways f) {
        if (f.item == 0) return;
        MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(f.item, m.x, m.y + 0.3, m.z); d.tag = f.itemTag;
        a.drops.add(d); f.item = 0; f.itemTag = 0;
    }
    /** Killed: what it carried falls too. */
    static void died(MarshintineGameApp a, MarshintineGameApp.MobEntity m) { Ways f = WAYS.get(m); if (f != null) letGo(a, m, f); }

    /**
     * Steering, before its mind: a badger's temper, the hunt (stalk, then leap), fetching something it wants, or sitting
     * and digging. Returns the speed, or NaN to leave it to its mind.
     */
    static double steer(MarshintineGameApp.MobEntity m, double px, double py, double pz, float dt) {
        Ways f = of(m);
        double dpx = px - m.x, dpz = pz - m.z, dist = Math.hypot(dpx, dpz);
        if (m.kind == BADGER && f.anger > 0 && dist < 16 && Math.abs(py - m.y) < 3) {   /* bites back */
            m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = px; m.targetZ = pz;
            if (dist < 1.3 && Math.abs(py - m.y) < 1.6 && f.biteCd <= 0) {
                f.biteCd = 1.3f;
                if (GameOptions.effectiveDifficulty() > 0) { MarshintinePassiveMobs.pendingPlayerDamage += 2; MarshintinePassiveMobs.lastAttacker = m; }
            }
            return 1.7;
        }
        if (asleep(m)) return Double.NaN;
        MarshintineMinds.Mind mind = MarshintineMinds.of(m);
        boolean trusted = mind != null && mind.trust >= 0.5f;
        if ((f.prey != null || f.after != null) && dist < 5 && !trusted && !MarshintineBreeding.likes(m.kind, MarshintineBreeding.held)) { f.prey = null; f.after = null; f.stalking = f.leaping = false; return Double.NaN; }   /* you came too close: its mind takes over */
        if (f.leaping && f.prey != null) { m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = f.prey.x; m.targetZ = f.prey.z; return LEAP_SPEED; }
        if (f.prey != null) {
            double d = Math.hypot(f.prey.x - m.x, f.prey.z - m.z);
            m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = f.prey.x; m.targetZ = f.prey.z; f.sitT = f.digT = 0;
            if (d <= LEAP_AT && m.onGround && f.huntCd <= 0) { f.leaping = true; f.airborne = false; f.stalking = false; m.vy = 6.4; return LEAP_SPEED; }
            f.stalking = d > LEAP_AT;
            return d > LEAP_AT ? STALK_SPEED : 0.2;
        }
        f.stalking = false;
        if (f.after != null) { m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = f.after.x; m.targetZ = f.after.z; f.sitT = f.digT = 0; return 1.1; }
        if (f.sitT > 0 || f.digT > 0) { m.driven = true; m.state = 0; m.stateTimer = 1f; return 0; }
        return Double.NaN;
    }

    // ---- the look -------------------------------------------------------------------------------------------------------
    static void b(float x0, float y0, float z0, float x1, float y1, float z1, int t) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, t); }

    public static void drawFox(MarshintineGameApp.MobEntity m) {
        Ways f = of(m); boolean sleep = asleep(m), snow = (m.coat & SNOW) != 0;
        int main = snow ? MarshintineFauna.F_FOX_WHITE : MarshintineFauna.F_FOX, pale = snow ? MarshintineFauna.F_BADGER_WHITE : MarshintineFauna.F_FOX_WHITE, dark = MarshintineFauna.F_FOX_BLACK;
        float t = MarshintineFauna.time(m);
        if (sleep) {   /* curled up: low, legs tucked, nose on its paws, the brush round the front */
            float breathe = (float) Math.sin(t * 1.6f) * 0.006f;
            b(-0.16f, 0.0f, -0.2f, 0.16f, 0.24f + breathe, 0.24f, main);
            b(-0.14f, 0.0f, -0.22f, 0.14f, 0.14f, -0.1f, pale);
            glPushMatrix(); glTranslatef(0.17f, 0.08f, 0.2f); glRotatef(-90f, 1, 0, 0); glRotatef(-14f, 0, 0, 1);   /* the brush, wrapped forward along its side to its nose */
            b(-0.08f, 0f, -0.08f, 0.08f, 0.32f, 0.08f, main); b(-0.07f, 0.32f, -0.07f, 0.07f, 0.44f, 0.07f, pale);
            glPopMatrix();
            glPushMatrix(); glTranslatef(-0.04f, 0.12f, -0.2f); glRotatef(25f, 0, 1, 0); glRotatef(18f, 1, 0, 0);
            foxHead(m, f, main, pale, dark, true, t);
            glPopMatrix();
            return;
        }
        boolean stalk = f.stalking || f.pin == 3;
        float drop = stalk ? 0.08f : 0f, pitch = 0f, sitTilt = 0f;
        if (f.leaping && !m.onGround) pitch = (float) Math.max(-35, Math.min(30, -m.vy * 6));
        if (f.sitT > 0 || f.pin == 2) sitTilt = 32f;
        glPushMatrix(); glTranslatef(0f, -drop, 0f);
        if (pitch != 0) { glTranslatef(0f, 0.3f, 0f); glRotatef(pitch, 1, 0, 0); glTranslatef(0f, -0.3f, 0f); }
        if (sitTilt > 0) { glTranslatef(0f, 0.12f, 0.2f); glRotatef(sitTilt, 1, 0, 0); glTranslatef(0f, -0.12f, -0.2f); }
        MarshintineFauna.legs(m, 0.2f, 0.09f, -0.17f, 0.17f, 0.1f, 0.1f, 0.075f, main, dark, stalk ? 22f : 34f);
        b(-0.15f, 0.18f, -0.25f, 0.15f, 0.44f, 0.25f, main);                         /* a chunky body */
        b(-0.13f, 0.17f, -0.26f, 0.13f, 0.34f, -0.12f, pale);                        /* the white chest */
        float sw = (float) Math.sin(t * 1.5f) * 7f + (float) Math.sin(m.walkPhase * 0.6f) * 9f * m.walkAmount;
        glPushMatrix(); glTranslatef(0f, 0.38f, 0.24f); glRotatef(stalk ? 96f : 112f - sitTilt, 1, 0, 0); glRotatef(sw, 0, 0, 1);   /* the brush: thick, white at the tip */
        b(-0.09f, -0.02f, -0.09f, 0.09f, 0.36f, 0.09f, main); b(-0.075f, 0.36f, -0.075f, 0.075f, 0.5f, 0.075f, pale);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, 0.46f, -0.24f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef((stalk ? 14f : -6f) + m.graze * 30f - sitTilt * 0.6f, 1, 0, 0);
        foxHead(m, f, main, pale, dark, false, t);
        glPopMatrix();
        glPopMatrix();
    }
    static void foxHead(MarshintineGameApp.MobEntity m, Ways f, int main, int pale, int dark, boolean shut, float t) {
        b(-0.17f, -0.1f, -0.22f, 0.17f, 0.14f, 0.02f, main);                         /* a big round head */
        b(-0.185f, -0.11f, -0.2f, -0.06f, 0.0f, 0.0f, pale); b(0.06f, -0.11f, -0.2f, 0.185f, 0.0f, 0.0f, pale);   /* white cheeks */
        b(-0.075f, -0.1f, -0.34f, 0.075f, -0.0f, -0.21f, pale);                      /* the muzzle */
        b(-0.03f, -0.035f, -0.345f, 0.03f, 0.005f, -0.33f, MarshintinePassiveMobs.T_DARK);   /* nose */
        for (int sd = -1; sd <= 1; sd += 2) {
            float ex0 = sd < 0 ? -0.13f : 0.07f, ex1 = sd < 0 ? -0.07f : 0.13f;
            if (shut) b(ex0, 0.025f, -0.226f, ex1, 0.035f, -0.218f, MarshintinePassiveMobs.T_DARK);   /* asleep: eyes shut */
            else { b(ex0, 0.01f, -0.226f, ex1, 0.055f, -0.218f, MarshintineFauna.W_EYE); b(sd < 0 ? -0.105f : 0.085f, 0.015f, -0.229f, sd < 0 ? -0.085f : 0.105f, 0.05f, -0.226f, MarshintinePassiveMobs.T_DARK); }
            float flick = shut ? 0f : (float) Math.max(0, Math.sin(t * 1.1f + sd) - 0.94) * 250f;
            glPushMatrix(); glTranslatef(sd * 0.1f, 0.14f, -0.07f); glRotatef(-sd * 8f, 0, 0, 1); glRotatef(flick - (shut ? 20f : 0f), 1, 0, 0);
            b(-0.05f, 0f, -0.03f, 0.05f, 0.1f, 0.03f, main); b(-0.035f, 0.1f, -0.025f, 0.035f, 0.15f, 0.025f, dark);   /* tall ears, black tips */
            glPopMatrix();
        }
        if (f.item != 0 && !shut) mouthItem(f.item, 0f, -0.08f, -0.36f);
    }

    public static void drawBadger(MarshintineGameApp.MobEntity m) {
        Ways f = of(m); boolean sleep = asleep(m);
        int grey = MarshintineFauna.F_BADGER, black = MarshintineFauna.F_BADGER_BLACK, white = MarshintineFauna.F_BADGER_WHITE;
        float t = MarshintineFauna.time(m);
        if (sleep) {   /* a round sleeping lump, its striped face resting on the ground beside it */
            float breathe = (float) Math.sin(t * 1.4f) * 0.006f;
            b(-0.18f, 0.0f, -0.2f, 0.18f, 0.2f + breathe, 0.26f, grey);
            b(-0.15f, 0.2f + breathe, -0.16f, 0.15f, 0.27f + breathe, 0.22f, grey);
            b(-0.17f, 0.0f, -0.22f, 0.17f, 0.05f, 0.24f, black);
            b(0.12f, 0.02f, 0.22f, 0.2f, 0.08f, 0.3f, grey);   /* the stub of a tail, tucked round */
            glPushMatrix(); glTranslatef(-0.05f, 0.1f, -0.2f); glRotatef(28f, 0, 1, 0); glRotatef(12f, 1, 0, 0);
            badgerHead(f, grey, black, white, true);
            glPopMatrix();
            return;
        }
        boolean dig = f.digT > 0 || f.pin == 4;
        float waddle = (float) Math.sin(m.walkPhase * 1.1f) * 4f * m.walkAmount;
        glPushMatrix();
        if (dig) { glTranslatef(0f, 0.1f, -0.25f); glRotatef(-12f, 1, 0, 0); glTranslatef(0f, -0.1f, 0.25f); }
        if (dig) { float scrab = (float) Math.sin(t * 22f) * 0.02f; glTranslatef(0f, Math.abs(scrab), 0f); }
        MarshintineFauna.legs(m, 0.14f, 0.12f, -0.2f, 0.2f, 0.07f, 0.07f, 0.09f, black, black, 24f);
        glPushMatrix(); glRotatef(waddle, 0, 0, 1);
        b(-0.19f, 0.1f, -0.3f, 0.19f, 0.36f, 0.3f, grey);                            /* low, broad and grizzled */
        b(-0.17f, 0.08f, -0.28f, 0.17f, 0.14f, 0.28f, black);                        /* dark legs and belly */
        b(-0.05f, 0.26f, 0.3f, 0.05f, 0.32f, 0.38f, grey);                           /* stubby tail */
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, 0.28f, -0.33f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(dig ? 40f : -8f, 1, 0, 0);
        badgerHead(f, grey, black, white, false);
        glPopMatrix();
        glPopMatrix();
    }
    static void badgerHead(Ways f, int grey, int black, int white, boolean shut) {
        b(-0.15f, -0.11f, -0.22f, 0.15f, 0.12f, 0.02f, white);                       /* a big white face */
        b(-0.1f, -0.1f, -0.225f, -0.045f, 0.125f, 0.02f, black); b(0.045f, -0.1f, -0.225f, 0.1f, 0.125f, 0.02f, black);   /* the black stripes, over the eyes */
        b(-0.15f, -0.11f, -0.06f, 0.15f, 0.12f, 0.02f, grey);                        /* grizzled behind */
        b(-0.065f, -0.11f, -0.34f, 0.065f, -0.01f, -0.21f, white);                   /* the long snout */
        b(-0.035f, -0.06f, -0.345f, 0.035f, -0.015f, -0.335f, MarshintinePassiveMobs.T_DARK);
        if (shut) { b(-0.09f, 0.015f, -0.228f, -0.055f, 0.025f, -0.224f, white); b(0.055f, 0.015f, -0.228f, 0.09f, 0.025f, -0.224f, white); }
        else { b(-0.085f, 0.0f, -0.23f, -0.06f, 0.035f, -0.224f, MarshintinePassiveMobs.T_DARK); b(0.06f, 0.0f, -0.23f, 0.085f, 0.035f, -0.224f, MarshintinePassiveMobs.T_DARK); }
        for (int sd = -1; sd <= 1; sd += 2) { b(sd * 0.11f - 0.035f, 0.1f, -0.06f, sd * 0.11f + 0.035f, 0.16f, -0.01f, grey); b(sd * 0.11f - 0.035f, 0.16f, -0.06f, sd * 0.11f + 0.035f, 0.18f, -0.01f, white); }   /* little white-tipped ears */
        if (f.item != 0 && !shut) mouthItem(f.item, 0f, -0.09f, -0.36f);
    }
    /** The carried item, crossways in the mouth. */
    static void mouthItem(int id, float x, float y, float z) {
        if (app == null) return;
        glPushMatrix(); glTranslatef(x, y, z); glRotatef(62f, 0, 1, 0); glRotatef(-20f, 0, 0, 1); glScalef(0.34f, 0.34f, 0.34f); glTranslatef(-0.5f, -0.5f, -0.03f);
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        app.drawItemModel(id, MarshintinePassiveMobs.light, 0, 0);
        glPopAttrib();
        glPopMatrix();
    }
}
