package xyz.etworks.marshintine;

import java.util.*;

/**
 * Highland Minds: animals with a mind of their own.
 * <ul>
 *   <li><b>v0.1.219, the farm:</b> the Baa, the Coo, chickens and ducks.</li>
 *   <li><b>v0.1.220, the wild:</b> red deer, goats, foxes, hares, wildcats, badgers, squirrels, puffins, seals and wild
 *       wolves, each with its own nature. Where they used to bolt as soon as anyone came within a set distance, they now
 *       have to notice you first. Many freeze and stare, then run if you keep coming; how close you get depends on how
 *       bold the animal is, whether you sneak, and whether it trusts you. Holding its food keeps it from bolting.
 *       Foxes, badgers and wildcats sleep by day and roam at night. Wild wolves keep their distance, and curious ones
 *       shadow you from about nine blocks. The floating mood marks of v0.1.219 are gone: moods show in how they act.</li>
 *   <li><b>v0.1.256, the rain:</b> animals mind the weather, each in its own way. Hens, hares, squirrels, foxes and
 *       wildcats run for a roof or a tree and wait the shower out under it; the Coo, the Baa, red deer and goats don't
 *       mind the wet but bunch up with the herd; ducks love it. Sneak and look to see who is sheltering.</li>
 *   <li><b>v0.1.257, snow and thunder:</b> snowfall sends them to cover and into the herd as rain does (ducks don't
 *       care); a lightning strike spooks every animal within 48 blocks by how near it fell: the nearest bolt away from
 *       it, the rest go wary, and sleepers close by wake.</li>
 *   <li><b>v0.1.259, the roost:</b> at nightfall a hen looks for cover (a roof or a tree) and sleeps under it, and a
 *       roosting hen lays half again as often: a hen house pays.</li>
 *   <li><b>v0.1.261, the raid:</b> a hungry hare near crops goes and nibbles one, setting it back a stage (a seedling is
 *       eaten whole), unless a Scarecrow stands within eight blocks.</li>
 * </ul>
 * Every animal has a personality (bold or shy, lively or lazy, sociable or a loner, curious or not), needs (hunger for
 * the grazers, tiredness, company), senses (a wide cone of sight that walls block, hearing a sprinting player, touch
 * close by; sneaking halves sight and silences you), a memory (fear of whoever hurt it, trust in whoever feeds it, a
 * home patch) and a mood. Sneak and look at an animal to read it. Animals aren't saved between sessions (only tamed
 * wolves are), so a mind lives as long as its animal does.
 */
public final class MarshintineMinds {
    private MarshintineMinds() {}

    public enum Mood { CALM, CONTENT, CURIOUS, WARY, FRIGHTENED, HUNGRY, LONELY, ASLEEP }

    /**
     * A species' nature: trait leanings, how far it sees, how close it lets you come before bolting (0: only a rush or
     * a hit sends it), how fast it runs, whether it freezes to stare first, whether it sleeps by day, whether it keeps
     * its distance instead of running (wolves), and whether it grazes.
     */
    public record Species(float bold, float curious, float social, double sight, double flush, float fleeSpeed,
                          boolean stares, boolean nocturnal, boolean keepsDistance, boolean grazes) {}
    static final Species FARM = new Species(0f, 0f, 0f, 1.0, 0, 2.1f, false, false, false, true);
    public static Species species(int kind) {
        if (kind == MarshintineWildlife.DEER) return new Species(-0.25f, -0.1f, 0.25f, 1.3, 9, 2.3f, true, false, false, true);
        if (kind == MarshintineGoats.GOAT) return new Species(0.05f, 0.1f, 0.25f, 1.1, 5, 2.1f, true, false, false, true);
        if (kind == MarshintineWildlife.PUFFIN) return new Species(-0.15f, 0.1f, 0.3f, 0.9, 4, 1.8f, false, false, false, false);
        if (kind == MarshintineWildlife.SEAL) return new Species(-0.1f, 0.15f, 0.2f, 0.8, 4, 1.5f, false, false, false, false);
        if (kind == MarshintineWildlife.WOLF) return new Species(0.15f, 0.15f, 0.3f, 1.2, 0, 1.6f, false, false, true, false);
        if (kind == MarshintineFauna.FOX) return new Species(0f, 0.2f, -0.3f, 1.1, 7, 2.3f, true, true, false, false);
        if (kind == MarshintineFauna.HARE) return new Species(-0.3f, -0.1f, -0.1f, 1.4, 8, 2.8f, true, false, false, true);
        if (kind == MarshintineFauna.WILDCAT) return new Species(-0.2f, 0f, -0.35f, 1.2, 6, 2.2f, false, true, false, false);
        if (kind == MarshintineFauna.BADGER) return new Species(0.15f, -0.1f, -0.3f, 0.7, 3.5, 1.6f, false, true, false, false);
        if (kind == MarshintineFauna.SQUIRREL) return new Species(-0.15f, 0.2f, -0.1f, 1.0, 5, 2.4f, true, false, false, false);
        return FARM;
    }

    public static final class Mind {
        public Species sp = FARM;
        public float bold, lively, social, curious;           /* personality, 0..1 */
        public float hunger, tired, lonely;                    /* needs, 0..1 */
        public float fear, trust, alarm;                       /* memory: seconds of fear left, trust 0..1, startle 0..1 */
        public float fleeT, senseT, curiousCool, contentT, stareT, stareCool;
        public double stareDist;
        public boolean sees, hears, asleep;
        public double homeX, homeZ; public boolean hasHome;
        public double mateDist = 99, herdX, herdZ;
        public Mood mood = Mood.CALM;
        public String weather;                                 /* v0.1.256 what the rain has it doing, for the readout, or null */
        public boolean roost;                                  /* v0.1.259 a hen asleep under cover */
        public float speed() { return fleeT > 0 ? sp.fleeSpeed() : 1f; }
        public boolean fleeing() { return fleeT > 0; }
        public boolean staring() { return stareT > 0; }
    }

    public static final float FEAR_SECONDS = 240f, HUNGER_RATE = 1f / 600f, TIRE_RATE = 1f / 90f;
    public static final double SIGHT = 14, HEAR_SPRINT = 9, NEAR = 2.2, CONE_DEG = 120, SHADOW = 9;
    static final WeakHashMap<MarshintineGameApp.MobEntity, Mind> MINDS = new WeakHashMap<>();

    static boolean farm(int k) { return k == MarshintinePassiveMobs.BAA || k == MarshintinePassiveMobs.COO || k == MarshintinePassiveMobs.CHICKEN || k == MarshintinePassiveMobs.DUCK; }
    /** Farm animals, and wild ones that aren't tamed, bonded, on a lead, or (wolves) angry. */
    public static boolean applies(MarshintineGameApp.MobEntity m) {
        int k = m.kind;
        if (farm(k)) return true;
        if (m.leash != 0 || m.bond || m.tamed) return false;
        if (k == MarshintineWildlife.WOLF) return m.anger <= 0;
        return species(k) != FARM;
    }
    public static Mind of(MarshintineGameApp.MobEntity m) { return MINDS.get(m); }

    /** A new mind with a personality drawn from rng, leaning as its species does (babies stay close to the herd). */
    public static Mind born(MarshintineGameApp.MobEntity m, Random rng) {
        Mind d = new Mind(); d.sp = species(m.kind);
        d.bold = clamp(trait(rng) + d.sp.bold()); d.lively = trait(rng); d.social = clamp(trait(rng) + d.sp.social()); d.curious = clamp(trait(rng) + d.sp.curious());
        if (m.baby) d.social = Math.max(d.social, 0.75f);
        if (m.kind == MarshintinePassiveMobs.CHICKEN) d.bold *= 0.7f;   /* hens are flighty */
        if (m.kind == MarshintinePassiveMobs.COO) d.bold = 0.25f + d.bold * 0.75f;   /* coos are steady */
        d.hunger = d.sp.grazes() ? rng.nextFloat() * 0.5f : 0f; d.homeX = m.x; d.homeZ = m.z; d.hasHome = true;
        return d;
    }
    /** Most animals near the middle, a few at the ends. */
    static float trait(Random rng) { return clamp((rng.nextFloat() + rng.nextFloat() + rng.nextFloat()) / 3f * 1.3f - 0.15f); }
    static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    // ---- the player, as the animals sense them (set once a frame) -------------------------------------------------------
    static double ppx, ppy, ppz, pvx, pvz; static boolean psprint, psneak; static float daylight = 1f;
    static void player(double x, double y, double z, boolean sprint, boolean sneak, float light, float dt) {
        if (dt > 0) { pvx = (x - ppx) / dt; pvz = (z - ppz) / dt; if (Math.abs(pvx) > 40 || Math.abs(pvz) > 40) pvx = pvz = 0; }
        ppx = x; ppy = y; ppz = z; psprint = sprint; psneak = sneak; daylight = light;
    }
    public static boolean night() { return daylight < 0.2f; }
    /** Time to rest: the night for most, the day for night animals. */
    static boolean restTime(Mind d) { return d.sp.nocturnal() ? daylight > 0.5f : night(); }

    // ---- the rain (v0.1.256) -------------------------------------------------------------------------------------------
    public enum RainWay { NONE, SHELTER, HUDDLE, DABBLE }
    /** How a kind takes the rain. */
    public static RainWay rainWay(int kind) {
        if (kind == MarshintinePassiveMobs.CHICKEN || kind == MarshintineFauna.HARE || kind == MarshintineFauna.SQUIRREL || kind == MarshintineFauna.FOX || kind == MarshintineFauna.WILDCAT) return RainWay.SHELTER;
        if (kind == MarshintinePassiveMobs.COO || kind == MarshintinePassiveMobs.BAA || kind == MarshintineWildlife.DEER || kind == MarshintineGoats.GOAT) return RainWay.HUDDLE;
        if (kind == MarshintinePassiveMobs.DUCK) return RainWay.DABBLE;
        return RainWay.NONE;
    }
    /** v0.1.256: cover overhead, for rain or the day's sleep: a solid roof, or a tree's leaves (the renderer's roof test
     *  leaves out leaves and logs, so a tree was never cover). */
    public static boolean sheltered(InfiniteChunkWorld w, double x, double eyeY, double z) {
        if (w == null) return false;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        InfiniteChunkWorld.Chunk c = w.chunks.get(InfiniteChunkWorld.key(Math.floorDiv(bx, 16), Math.floorDiv(bz, 16)));
        if (c == null) return false;
        int top = c.columnTop(Math.floorMod(bx, 16), Math.floorMod(bz, 16));
        for (int y = (int) Math.floor(eyeY) + 1; y <= top && y <= eyeY + 24; y++) {
            int f = w.getBlockIdIfLoaded(bx, y, bz);
            if (f <= 0) continue;
            if (MarshintineLeafDecay.isLeaf(f) || MarshintineWoods.isLeaves(f)) return true;
            if (f < 256 && f != 4 && f != 6 && MarshintineMeshBuilder.isCutOccluder((byte) f)) return true;
        }
        return false;
    }
    /** Whether it's raining where the animals are (set by the game each frame). */
    static boolean raining() { return MarshintineHostiles.raining; }
    /** v0.1.257: whether it's snowing (set by the game each frame). */
    public static volatile boolean snowing = false;
    /** How a kind takes the snow: as the rain, but ducks don't care. */
    public static RainWay snowWay(int kind) { RainWay r = rainWay(kind); return r == RainWay.DABBLE ? RainWay.NONE : r; }

    // ---- thunder (v0.1.257) ---------------------------------------------------------------------------------------------
    public static final double THUNDER_REACH = 48;
    /** How much a strike this far off frightens an animal: 1 close by, 0 at THUNDER_REACH. */
    public static float thunderFright(double dist) { return dist >= THUNDER_REACH ? 0f : (float) (1 - dist / THUNDER_REACH); }
    /** A lightning strike at (sx, sz): every minded animal in reach is spooked by how near it fell. */
    public static void thunder(double sx, double sz, List<MarshintineGameApp.MobEntity> mobs, Random rng) {
        if (mobs == null) return;
        for (MarshintineGameApp.MobEntity o : new ArrayList<>(mobs)) {
            if (!applies(o)) continue;
            Mind d = MINDS.get(o); if (d == null) continue;
            float how = thunderFright(Math.hypot(o.x - sx, o.z - sz));
            if (how <= 0f) continue;
            float scare = Math.min(1f, how * (1.25f - d.bold));
            if (d.asleep && how > 0.3f) d.asleep = false;
            d.alarm = Math.max(d.alarm, scare);
            if (scare > 0.45f && !d.asleep) fleeFrom(o, d, rng, scare, sx, sz);
            else if (scare > 0.1f) d.mood = Mood.WARY;
        }
    }
    /** Off it goes, away from a place (not the player). */
    static void fleeFrom(MarshintineGameApp.MobEntity m, Mind d, Random rng, float how, double fx, double fz) {
        double ax = m.x - fx, az = m.z - fz, l = Math.hypot(ax, az);
        if (l < 0.01) { double a = rng.nextDouble() * Math.PI * 2; ax = Math.cos(a); az = Math.sin(a); l = 1; }
        double run = 6 + how * 6;
        m.state = 1; m.targetX = m.x + ax / l * run; m.targetZ = m.z + az / l * run; m.stateTimer = 5f;
        d.fleeT = 2.5f + how * 2f; d.stareT = 0; d.mood = Mood.FRIGHTENED;
    }
    /** In the rain: shelter, huddle or dabble. True when that decided what it does next. */
    static boolean rain(MarshintineGameApp.MobEntity m, Mind d, InfiniteChunkWorld w, Random rng) {
        RainWay way = raining() ? rainWay(m.kind) : snowing ? snowWay(m.kind) : RainWay.NONE;   /* v0.1.257 the snow too */
        String wet = raining() ? "rain" : "snow";
        if (way == RainWay.NONE) { d.weather = null; return false; }
        if (way == RainWay.DABBLE) { d.weather = "enjoying the rain"; d.contentT = Math.max(d.contentT, 6f); return false; }
        if (way == RainWay.HUDDLE) {
            d.weather = "huddling in the " + wet;
            if (d.mateDist < 99 && d.mateDist > 2.5) return goTo(m, d.herdX, d.herdZ, 1.5, rng, 8f);
            return false;
        }
        if (w == null) return false;
        if (sheltered(w, m.x, m.y + 1.2, m.z)) { d.weather = "sheltering from the " + wet; m.state = 0; m.stateTimer = 3f + rng.nextFloat() * 2f; return true; }
        for (int i = 0; i < 16; i++) {
            double sx = Math.floor(m.x) + rng.nextInt(21) - 10 + 0.5, sz = Math.floor(m.z) + rng.nextInt(21) - 10 + 0.5;
            if (sheltered(w, sx, m.y + 1.2, sz)) { d.weather = "running for shelter"; return goTo(m, sx, sz, 0.5, rng, 10f); }
        }
        d.weather = "out in the " + wet;
        return false;
    }

    // ---- the roost (v0.1.259) ------------------------------------------------------------------------------------------
    public static final float ROOST_LAY = 1.5f;   /* a roosting hen's egg comes this much sooner */
    /** At night a hen goes to cover and sleeps there. True when that decided what it does next. */
    static boolean roost(MarshintineGameApp.MobEntity m, Mind d, InfiniteChunkWorld w, Random rng) {
        if (sheltered(w, m.x, m.y + 1.2, m.z)) {
            if (d.tired < 0.25f) return false;
            d.asleep = true; d.roost = true; m.state = 0; m.stateTimer = 5f;
            return true;
        }
        if (d.tired < 0.15f) return false;
        for (int i = 0; i < 16; i++) {
            double sx = Math.floor(m.x) + rng.nextInt(21) - 10 + 0.5, sz = Math.floor(m.z) + rng.nextInt(21) - 10 + 0.5;
            if (sheltered(w, sx, m.y + 1.2, sz)) return goTo(m, sx, sz, 0.5, rng, 10f);
        }
        return false;
    }
    /** Whether this hen is asleep at roost (its egg comes sooner). */
    public static boolean roosting(MarshintineGameApp.MobEntity m) { Mind d = MINDS.get(m); return d != null && d.asleep && d.roost; }

    /** Senses: can this animal see the player (front cone, nothing solid between)? */
    static boolean seesPlayer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, double d, double sightMul) {
        double range = (psneak ? SIGHT * 0.5 : SIGHT) * sightMul;
        if (d > range) return false;
        float toward = (float) Math.toDegrees(Math.atan2(ppx - m.x, -(ppz - m.z)));
        if (Math.abs(MarshintinePassiveMobs.wrap(toward - m.yaw)) > CONE_DEG) return false;
        return clearLine(w, m.x, m.y + 0.9, m.z, ppx, ppy + 1.5, ppz);
    }
    static boolean seesPlayer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, double d) { return seesPlayer(m, w, d, 1.0); }
    static boolean clearLine(InfiniteChunkWorld w, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (w == null) return true;
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int steps = (int) Math.ceil(len / 0.5);
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            int bx = (int) Math.floor(x0 + dx * t), by = (int) Math.floor(y0 + dy * t), bz = (int) Math.floor(z0 + dz * t);
            byte b = w.getBlockIfLoaded(bx, by, bz);
            if (b != 0 && MarshintineMeshBuilder.isCutOccluder(b)) return false;
        }
        return true;
    }
    /** How close the player may come before this animal bolts (0: it doesn't, on sight alone). */
    public static double flushDistance(Mind d) {
        if (d.sp.flush() <= 0) return 0;
        return d.sp.flush() * (1.35 - d.bold) * (psneak ? 0.55 : 1.0) * (d.trust > 0.5f ? 0.3 : 1.0);
    }
    /** Holding this animal's food: it won't bolt on sight. */
    static boolean food(MarshintineGameApp.MobEntity m) { return MarshintineBreeding.likes(m.kind, MarshintineBreeding.held); }

    /**
     * One step of thinking, before the animal moves: needs, senses, memory and mood. May send it running (state WANDER
     * with a target away from the player), freeze it to stare, or (a wolf) step it back. Returns the mind.
     */
    public static Mind think(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, List<MarshintineGameApp.MobEntity> others, double px, double py, double pz, float dt) {
        ppx = px; ppy = py; ppz = pz;   /* where the caller says the player is (the speed and sneaking come from the frame) */
        return think(m, w, rng, others, dt);
    }
    public static Mind think(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, List<MarshintineGameApp.MobEntity> others, float dt) {
        Mind d = MINDS.get(m);
        if (d == null) { d = born(m, rng); MINDS.put(m, d); }
        if (d.sp.grazes()) d.hunger = Math.min(1f, d.hunger + HUNGER_RATE * dt * (0.7f + d.lively * 0.6f));
        if (m.state == 2) d.hunger = Math.max(0f, d.hunger - dt * 0.12f);   /* GRAZE */
        if (restTime(d)) d.tired = Math.min(1f, d.tired + TIRE_RATE * dt * (1.3f - d.lively * 0.6f));
        else d.tired = Math.max(0f, d.tired - dt / 20f);
        if (d.fear > 0) d.fear = Math.max(0f, d.fear - dt);
        d.alarm = Math.max(0f, d.alarm - dt * 0.25f);
        if (d.fleeT > 0) d.fleeT -= dt;
        if (d.curiousCool > 0) d.curiousCool -= dt;
        if (d.contentT > 0) d.contentT -= dt;
        if (d.stareCool > 0) d.stareCool -= dt;
        double dpx = ppx - m.x, dpz = ppz - m.z, dist = Math.hypot(dpx, dpz);

        if (m.hurtTimer > 0.3f && d.fear < FEAR_SECONDS - 1f) {   /* just hurt: remember it, and run */
            d.fear = FEAR_SECONDS; d.trust = Math.max(0f, d.trust - 0.5f); d.asleep = false; d.stareT = 0;
            startle(m, d, rng, 1f); spread(m, others, rng);
        }

        if (d.stareT > 0) {   /* frozen, watching: turn to face the player */
            d.stareT -= dt;
            m.state = 0; m.stateTimer = Math.max(m.stateTimer, 0.5f);
            m.yaw = MarshintinePassiveMobs.approachAngle(m.yaw, (float) Math.toDegrees(Math.atan2(dpx, -dpz)), 200f * dt);
            boolean closer = dist < d.stareDist - 1.5;
            if (closer || psprint && !psneak) { d.stareT = 0; d.stareCool = 20f; startle(m, d, rng, 0.8f); spread(m, others, rng); }
            else if (d.stareT <= 0) { d.stareCool = 25f + rng.nextFloat() * 20f; d.alarm *= 0.5f; }
        }

        if ((d.senseT -= dt) <= 0f) {
            d.senseT = 0.25f + rng.nextFloat() * 0.1f;
            boolean near = dist < NEAR && Math.abs(ppy - m.y) < 2.5;
            d.sees = !d.asleep && seesPlayer(m, w, dist, d.sp.sight());
            d.hears = !psneak && psprint && dist < HEAR_SPRINT * d.sp.sight() * (d.asleep ? 0.45 : 1.0);
            boolean senses = d.sees || d.hears || near;
            herd(m, d, others);
            d.lonely = d.mateDist > 6 ? Math.min(1f, d.lonely + 0.01f) : Math.max(0f, d.lonely - 0.05f);
            if (senses && d.asleep && (d.hears || near && !psneak)) { d.asleep = false; d.alarm = Math.max(d.alarm, 0.4f); }
            if (senses && !d.asleep && d.fleeT <= 0 && d.stareT <= 0 && Math.abs(ppy - m.y) < 6) {
                double closing = dist > 0.01 ? -(pvx * dpx + pvz * dpz) / dist : 0;   /* the player's speed toward it */
                boolean feared = d.fear > 0 && dist < 10 + d.fear / FEAR_SECONDS * 6;
                boolean rushed = closing > 3.2 && dist < 6 && d.trust < 0.5f;
                double flush = food(m) ? 0 : flushDistance(d);
                if (feared) startle(m, d, rng, 1f);
                else if (d.sp.keepsDistance()) {
                    if (dist < 5 && d.trust < 0.5f && !food(m)) backOff(m, d, rng);
                } else if (flush > 0 && dist < flush) { startle(m, d, rng, 0.9f); spread(m, others, rng); }
                else if (d.sp.stares() && flush > 0 && dist < flush * 1.9 && d.stareCool <= 0) {
                    d.stareT = 1.2f + rng.nextFloat() * 1.6f * (1.2f - d.bold); d.stareDist = dist; d.alarm = Math.max(d.alarm, 0.3f); d.mood = Mood.WARY;
                } else if (rushed) {
                    d.alarm = Math.min(1f, d.alarm + 0.55f * (1.2f - d.bold));
                    if (d.alarm > 0.5f) { startle(m, d, rng, d.alarm); spread(m, others, rng); }
                    else d.mood = Mood.WARY;
                }
            }
        }
        if (m.state == 2 && d.fear <= 0 && d.alarm < 0.2f) { d.homeX = m.x; d.homeZ = m.z; d.hasHome = true; }
        d.mood = moodOf(d);
        return d;
    }

    static Mood moodOf(Mind d) {
        if (d.asleep) return Mood.ASLEEP;
        if (d.fleeT > 0 || d.fear > FEAR_SECONDS - 20) return Mood.FRIGHTENED;
        if (d.stareT > 0 || d.alarm > 0.2f || d.fear > 0) return Mood.WARY;
        if (d.contentT > 0) return Mood.CONTENT;
        if (d.mood == Mood.CURIOUS && d.curiousCool > 20) return Mood.CURIOUS;
        if (d.hunger > 0.7f) return Mood.HUNGRY;
        if (d.lonely > 0.6f && d.social > 0.35f) return Mood.LONELY;
        return d.trust > 0.5f ? Mood.CONTENT : Mood.CALM;
    }

    /** Off it goes, away from the player, faster the more frightened. */
    static void startle(MarshintineGameApp.MobEntity m, Mind d, Random rng, float how) {
        double ax = m.x - ppx, az = m.z - ppz, l = Math.max(0.01, Math.hypot(ax, az));
        double run = 6 + how * 5 + (1 - d.bold) * 3;
        float jitter = (rng.nextFloat() - 0.5f) * 0.9f;
        double c = Math.cos(jitter), s = Math.sin(jitter), ux = ax / l, uz = az / l;
        m.state = 1; m.targetX = m.x + (ux * c - uz * s) * run; m.targetZ = m.z + (ux * s + uz * c) * run; m.stateTimer = 5f;
        d.fleeT = 2.5f + how * 2f; d.alarm = Math.max(d.alarm, how); d.asleep = false; d.stareT = 0; d.mood = Mood.FRIGHTENED;
    }
    /** A wolf doesn't run: it steps back to a distance it likes, watching. */
    static void backOff(MarshintineGameApp.MobEntity m, Mind d, Random rng) {
        double ax = m.x - ppx, az = m.z - ppz, l = Math.max(0.01, Math.hypot(ax, az));
        m.state = 1; m.targetX = m.x + ax / l * 4; m.targetZ = m.z + az / l * 4; m.stateTimer = 3f;
        d.alarm = Math.max(d.alarm, 0.3f); d.mood = Mood.WARY;
    }

    /** A fright spreads to minded animals within eight blocks, more to the shy. */
    static void spread(MarshintineGameApp.MobEntity from, List<MarshintineGameApp.MobEntity> others, Random rng) {
        if (others == null) return;
        for (MarshintineGameApp.MobEntity o : others) {
            if (o == from || !applies(o)) continue;
            double dd = Math.hypot(o.x - from.x, o.z - from.z);
            if (dd > 8 || Math.abs(o.y - from.y) > 4) continue;
            Mind od = MINDS.get(o); if (od == null || od.sp.keepsDistance()) continue;
            od.alarm = Math.min(1f, od.alarm + 0.7f * (1.15f - od.bold) * (float) (1 - dd / 10));
            if (od.alarm > 0.45f && od.fleeT <= 0 && od.trust < 0.7f) startle(o, od, rng, od.alarm * 0.8f);
        }
    }

    /** The nearest of its own kind, and the middle of the herd within sixteen blocks. */
    static void herd(MarshintineGameApp.MobEntity m, Mind d, List<MarshintineGameApp.MobEntity> others) {
        d.mateDist = 99; double sx = 0, sz = 0; int n = 0;
        if (others != null) for (MarshintineGameApp.MobEntity o : others) {
            if (o == m || o.kind != m.kind) continue;
            double dd = Math.hypot(o.x - m.x, o.z - m.z);
            if (dd > 16 || Math.abs(o.y - m.y) > 6) continue;
            d.mateDist = Math.min(d.mateDist, dd); sx += o.x; sz += o.z; n++;
        }
        if (n > 0) { d.herdX = sx / n; d.herdZ = sz / n; } else { d.herdX = m.x; d.herdZ = m.z; }
    }

    /**
     * What to do next, when the old plan has run out: sleep, eat, rejoin the herd, look at (or shadow) the player, or
     * wander as its nature says. False leaves it to the old choice.
     */
    public static boolean pick(MarshintineGameApp.MobEntity m, Mind d, InfiniteChunkWorld w, Random rng) {
        if (d.fleeT > 0 || d.stareT > 0) return false;
        double dist = Math.hypot(ppx - m.x, ppz - m.z);
        boolean rest = restTime(d);
        if (d.asleep && !rest && d.tired < 0.15f + d.lively * 0.1f) { d.asleep = false; d.roost = false; }
        if (d.asleep) { m.state = 0; m.stateTimer = 4f + rng.nextFloat() * 2f; return true; }
        if (rain(m, d, w, rng)) return true;   /* v0.1.256 the weather comes before the rest */
        if (rest && m.kind == MarshintinePassiveMobs.CHICKEN && w != null && roost(m, d, w, rng)) return true;   /* v0.1.259 */
        if (rest && d.tired > 0.3f && d.sp.nocturnal() && w != null && !sheltered(w, m.x, m.y + 1.2, m.z)) {   /* v0.1.221 night animals find shade under a tree first */
            for (int i = 0; i < 12; i++) {
                double sx = m.x + rng.nextInt(21) - 10, sz = m.z + rng.nextInt(21) - 10;
                if (sheltered(w, sx, m.y + 1.2, sz)) return goTo(m, sx, sz, 0.5, rng, 10f);   /* v0.1.256 leaves count now */
            }
        }
        if (rest && d.tired > 0.45f) {
            if (d.mateDist < 4.5 || d.social < 0.35f || d.mateDist > 24) { d.asleep = true; m.state = 0; m.stateTimer = 5f; return true; }
            return goTo(m, d.herdX, d.herdZ, 1.5, rng, 8f);
        }
        if (d.lonely > 0.5f && d.social > 0.35f && d.mateDist < 99) return goTo(m, d.herdX, d.herdZ, 2.0, rng, 8f);
        if (m.kind == MarshintineFauna.HARE && d.hunger > 0.6f && w != null && raid(m, d, w, rng)) return true;   /* v0.1.261 */
        if (d.sp.grazes() && d.hunger > 0.6f) {
            if (onGrass(w, m)) { m.state = 2; m.stateTimer = 2.5f + rng.nextFloat() * 2f; return true; }
            double[] g = findGrass(w, m, d, rng);
            if (g != null) return goTo(m, g[0], g[1], 0.3, rng, 8f);
        }
        boolean calm = d.fear <= 0 && d.alarm < 0.15f;
        if (d.sp.keepsDistance() && calm && d.curious > 0.55f && dist > SHADOW + 2 && dist < 28 && Math.abs(ppy - m.y) < 5 && rng.nextFloat() < d.curious * 0.5f) {   /* a curious wolf shadows you */
            double ux = (m.x - ppx) / dist, uz = (m.z - ppz) / dist;
            m.state = 1; m.targetX = ppx + ux * SHADOW; m.targetZ = ppz + uz * SHADOW; m.stateTimer = 8f; d.mood = Mood.CURIOUS; d.curiousCool = 30f;
            return true;
        }
        double comeTo = d.sp.flush() > 0 ? Math.max(3.0, flushDistance(d) + 1.5) : 3.0;
        if (!d.sp.keepsDistance() && calm && d.curiousCool <= 0 && d.curious > 0.55f && dist > comeTo + 0.5 && dist < 12 && Math.abs(ppy - m.y) < 3 && Math.hypot(pvx, pvz) < 2.5 && (d.sees || d.trust > 0.3f) && rng.nextFloat() < d.curious * 0.6f) {
            double ux = (m.x - ppx) / dist, uz = (m.z - ppz) / dist;
            m.state = 1; m.targetX = ppx + ux * comeTo; m.targetZ = ppz + uz * comeTo; m.stateTimer = 8f;
            d.curiousCool = 45f + rng.nextFloat() * 30f; d.mood = Mood.CURIOUS;
            return true;
        }
        int r = rng.nextInt(10);
        float idleShare = 5.5f - d.lively * 3f;
        if (r < idleShare) { m.state = 0; m.stateTimer = (2f + rng.nextFloat() * 4f) * (1.5f - d.lively); return true; }
        if (d.sp.grazes() && r < idleShare + 2 && onGrass(w, m)) { m.state = 2; m.stateTimer = 1.5f + rng.nextFloat() * 2f; return true; }
        double reach = 14 * (0.55 + d.lively * 0.8) * (d.social > 0.6f ? 0.8 : 1.15);
        double cx = m.x, cz = m.z;
        if (d.hasHome && Math.hypot(m.x - d.homeX, m.z - d.homeZ) > 20) { cx = (m.x + d.homeX) / 2; cz = (m.z + d.homeZ) / 2; }   /* don't stray too far from home */
        m.state = 1; m.stateTimer = 8f;
        m.targetX = cx + (rng.nextDouble() - 0.5) * reach; m.targetZ = cz + (rng.nextDouble() - 0.5) * reach;
        return true;
    }
    static boolean goTo(MarshintineGameApp.MobEntity m, double x, double z, double near, Random rng, float t) {
        if (Math.hypot(x - m.x, z - m.z) <= near) { m.state = 0; m.stateTimer = 1.5f + rng.nextFloat() * 2f; return true; }
        m.state = 1; m.targetX = x + (rng.nextDouble() - 0.5) * near; m.targetZ = z + (rng.nextDouble() - 0.5) * near; m.stateTimer = t; return true;
    }
    static boolean onGrass(InfiniteChunkWorld w, MarshintineGameApp.MobEntity m) {
        return w != null && w.getBlockIfLoaded((int) Math.floor(m.x), (int) Math.floor(m.y - 0.1), (int) Math.floor(m.z)) == 1;
    }
    // ---- the raid (v0.1.261) ------------------------------------------------------------------------------------------
    /** A crop a hungry hare could raid near it (not by a scarecrow), as {x, y, z}, or null: a few looks, no search. */
    static int[] findCrop(InfiniteChunkWorld w, MarshintineGameApp.MobEntity m, Random rng) {
        int y0 = (int) Math.floor(m.y + 0.1);
        for (int i = 0; i < 16; i++) {
            int x = (int) Math.floor(m.x) + rng.nextInt(17) - 8, z = (int) Math.floor(m.z) + rng.nextInt(17) - 8;
            for (int dy = -1; dy <= 1; dy++) {
                int y = y0 + dy;
                if (!MarshintineFarm.isCrop(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) continue;
                if (MarshintineIndustry.scarecrowNear(w, x, y, z)) return null;   /* it won't go near */
                return new int[]{x, y, z};
            }
        }
        return null;
    }
    /** Nibble a crop: back one stage, or a seedling gone. */
    public static void nibble(InfiniteChunkWorld w, int x, int y, int z) {
        int m = w.getMeta(x, y, z);
        if (!MarshintineFarm.isCrop(w.getBlockIfLoaded(x, y, z), m)) return;
        int age = MarshintineFarm.age(m);
        if (age <= 0) w.setBlock(x, y, z, 0, 0);
        else w.setMeta(x, y, z, MarshintineFarm.cropMeta(MarshintineFarm.kind(m), age - 1));
    }
    /** A hungry hare raids a crop: goes to it, then nibbles. True when that decided what it does next. */
    static boolean raid(MarshintineGameApp.MobEntity m, Mind d, InfiniteChunkWorld w, Random rng) {
        int fx = (int) Math.floor(m.x), fz = (int) Math.floor(m.z), fy = (int) Math.floor(m.y + 0.1);
        if (MarshintineFarm.isCrop(w.getBlockIfLoaded(fx, fy, fz), w.getMeta(fx, fy, fz)) && !MarshintineIndustry.scarecrowNear(w, fx, fy, fz)) {
            nibble(w, fx, fy, fz); d.hunger = 0f; d.contentT = 10f; m.state = 2; m.stateTimer = 2f + rng.nextFloat(); return true;
        }
        int[] c = findCrop(w, m, rng);
        return c != null && goTo(m, c[0] + 0.5, c[2] + 0.5, 0.3, rng, 8f);
    }

    /** Grass near home first, then near itself: a few looks, no search. */
    static double[] findGrass(InfiniteChunkWorld w, MarshintineGameApp.MobEntity m, Mind d, Random rng) {
        if (w == null) return null;
        for (int i = 0; i < 12; i++) {
            boolean home = i < 4 && d.hasHome;
            double bx = (home ? d.homeX : m.x) + rng.nextInt(17) - 8, bz = (home ? d.homeZ : m.z) + rng.nextInt(17) - 8;
            int x = (int) Math.floor(bx), z = (int) Math.floor(bz), y0 = (int) Math.floor(m.y - 0.1);
            for (int dy = -2; dy <= 2; dy++) {
                if (w.getBlockIfLoaded(x, y0 + dy, z) == 1 && w.getBlockIfLoaded(x, y0 + dy + 1, z) == 0) return new double[]{x + 0.5, z + 0.5};
            }
        }
        return null;
    }

    /** Fed by the player: hungry no more, more trusting, content for a while. */
    public static void fed(MarshintineGameApp.MobEntity m, Random rng) {
        Mind d = MINDS.get(m); if (d == null) { d = born(m, rng); MINDS.put(m, d); }
        d.hunger = 0f; d.trust = Math.min(1f, d.trust + 0.25f); d.fear = Math.max(0f, d.fear - 60f); d.alarm = 0f; d.contentT = 30f; d.stareT = 0; d.mood = Mood.CONTENT;
    }
    /** Walking after food in the player's hand slowly builds trust. */
    static void tempted(MarshintineGameApp.MobEntity m, float dt) { Mind d = MINDS.get(m); if (d != null && d.fear <= 0) d.trust = Math.min(1f, d.trust + dt * 0.004f); }

    public static String describe(Mind d) {
        if (d == null) return "";
        String p = (d.bold > 0.6f ? "bold" : d.bold < 0.35f ? "shy" : "steady") + ", " + (d.lively > 0.6f ? "lively" : d.lively < 0.35f ? "lazy" : "easy-going")
                + ", " + (d.social > 0.6f ? "sociable" : d.social < 0.35f ? "a loner" : "friendly") + (d.curious > 0.6f ? ", curious" : "");
        return p + " - " + (d.asleep && d.roost ? "roosting" : d.mood.name().toLowerCase(Locale.ROOT).replace('_', ' ')) + (d.weather != null && (raining() || snowing) ? ", " + d.weather : "");   /* v0.1.256 (v0.1.257 and snow) */
    }
}
