package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.219: Highland Minds, part one: the farm animals (Baa, Coo, chickens, ducks) get a mind of their own.
 * <ul>
 *   <li><b>Personality:</b> each animal is a little bold or shy, lively or lazy, sociable or a loner, curious or not.</li>
 *   <li><b>Needs:</b> hunger grows (they look for grass and graze it down), tiredness grows at night (they gather with
 *       the herd and sleep), and sociable ones get lonely away from their own kind and drift back to the herd.</li>
 *   <li><b>Senses:</b> sight in a wide cone in front, blocked by solid blocks; hearing a sprinting player; and touch or
 *       smell close by. A sneaking player is seen only half as far and isn't heard at all.</li>
 *   <li><b>Memory:</b> fear of whoever hurt them (fading over four minutes), trust in whoever feeds them, and a home spot
 *       where they last grazed in peace.</li>
 *   <li><b>Moods:</b> calm, content, curious, wary, frightened, hungry, lonely and asleep. Little marks show the big
 *       ones: Zz over a sleeping animal, ! over a startled one, ? over a curious one. A fright spreads through the herd,
 *       more to the shy.</li>
 * </ul>
 * Animals aren't saved between sessions (only tamed wolves are), so a mind lives as long as its animal does.
 */
public final class MarshintineMinds {
    private MarshintineMinds() {}

    public enum Mood { CALM, CONTENT, CURIOUS, WARY, FRIGHTENED, HUNGRY, LONELY, ASLEEP }
    public static final int MARK_SLEEP = 0, MARK_ALARM = 1, MARK_CURIOUS = 2;

    public static final class Mind {
        public float bold, lively, social, curious;           /* personality, 0..1 */
        public float hunger, tired, lonely;                    /* needs, 0..1 */
        public float fear, trust, alarm;                       /* memory: seconds of fear left, trust 0..1, startle 0..1 */
        public float fleeT, senseT, markT, curiousCool, contentT;
        public boolean sees, hears, asleep;
        public double homeX, homeZ; public boolean hasHome;
        public double mateDist = 99, herdX, herdZ;
        public Mood mood = Mood.CALM;
        public float speed() { return fleeT > 0 ? FLEE_SPEED : 1f; }
        public boolean fleeing() { return fleeT > 0; }
    }

    public static final float FLEE_SPEED = 2.1f, FEAR_SECONDS = 240f, HUNGER_RATE = 1f / 600f, TIRE_RATE = 1f / 90f;
    public static final double SIGHT = 14, HEAR_SPRINT = 9, NEAR = 2.2, CONE_DEG = 120;
    static final WeakHashMap<MarshintineGameApp.MobEntity, Mind> MINDS = new WeakHashMap<>();

    public static boolean applies(MarshintineGameApp.MobEntity m) {
        int k = m.kind;
        return k == MarshintinePassiveMobs.BAA || k == MarshintinePassiveMobs.COO || k == MarshintinePassiveMobs.CHICKEN || k == MarshintinePassiveMobs.DUCK;
    }
    public static Mind of(MarshintineGameApp.MobEntity m) { return MINDS.get(m); }

    /** A new mind with a personality drawn from rng (babies stay close to the herd). */
    public static Mind born(MarshintineGameApp.MobEntity m, Random rng) {
        Mind d = new Mind();
        d.bold = trait(rng); d.lively = trait(rng); d.social = trait(rng); d.curious = trait(rng);
        if (m.baby) d.social = Math.max(d.social, 0.75f);
        if (m.kind == MarshintinePassiveMobs.CHICKEN) d.bold *= 0.7f;   /* hens are flighty */
        if (m.kind == MarshintinePassiveMobs.COO) d.bold = 0.25f + d.bold * 0.75f;   /* coos are steady */
        d.hunger = rng.nextFloat() * 0.5f; d.homeX = m.x; d.homeZ = m.z; d.hasHome = true;
        return d;
    }
    /** Most animals near the middle, a few at the ends. */
    static float trait(Random rng) { return Math.max(0f, Math.min(1f, (rng.nextFloat() + rng.nextFloat() + rng.nextFloat()) / 3f * 1.3f - 0.15f)); }

    // ---- the player, as the animals sense them (set once a frame) -------------------------------------------------------
    static double ppx, ppy, ppz, pvx, pvz; static boolean psprint, psneak; static float daylight = 1f;
    static void player(double x, double y, double z, boolean sprint, boolean sneak, float light, float dt) {
        if (dt > 0) { pvx = (x - ppx) / dt; pvz = (z - ppz) / dt; if (Math.abs(pvx) > 40 || Math.abs(pvz) > 40) pvx = pvz = 0; }
        ppx = x; ppy = y; ppz = z; psprint = sprint; psneak = sneak; daylight = light;
    }
    public static boolean night() { return daylight < 0.2f; }

    // ---- floating marks over heads: {x, y, z, age, kind} -----------------------------------------------------------------
    public static final List<double[]> MARKS = new ArrayList<>();
    static void mark(MarshintineGameApp.MobEntity m, int kind) {
        if (MARKS.size() < 64) MARKS.add(new double[]{m.x, m.y + MarshintineBreeding.height(m) + 0.15, m.z, 0, kind});
    }
    static void ageMarks(float dt) { MARKS.removeIf(k -> (k[3] += dt) > (k[4] == MARK_SLEEP ? 2.2 : 1.4)); }

    /** Senses: can this animal see the player (front cone, nothing solid between), hear them, or feel them close by? */
    static boolean seesPlayer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, double d) {
        double range = psneak ? SIGHT * 0.5 : SIGHT;
        if (d > range) return false;
        float toward = (float) Math.toDegrees(Math.atan2(ppx - m.x, -(ppz - m.z)));
        if (Math.abs(MarshintinePassiveMobs.wrap(toward - m.yaw)) > CONE_DEG) return false;
        return clearLine(w, m.x, m.y + 0.9, m.z, ppx, ppy + 1.5, ppz);
    }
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

    /**
     * One step of thinking, before the animal moves: needs, senses, memory and mood. May send it running (state WANDER
     * with a target away from the player). Returns the mind, made on first use.
     */
    public static Mind think(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, List<MarshintineGameApp.MobEntity> others, float dt) {
        Mind d = MINDS.get(m);
        if (d == null) { d = born(m, rng); MINDS.put(m, d); }
        d.hunger = Math.min(1f, d.hunger + HUNGER_RATE * dt * (0.7f + d.lively * 0.6f));
        if (m.state == 2) d.hunger = Math.max(0f, d.hunger - dt * 0.12f);   /* GRAZE */
        if (night()) d.tired = Math.min(1f, d.tired + TIRE_RATE * dt * (1.3f - d.lively * 0.6f));
        else d.tired = Math.max(0f, d.tired - dt / 20f);
        if (d.fear > 0) d.fear = Math.max(0f, d.fear - dt);
        d.alarm = Math.max(0f, d.alarm - dt * 0.25f);
        if (d.fleeT > 0) d.fleeT -= dt;
        if (d.curiousCool > 0) d.curiousCool -= dt;
        if (d.contentT > 0) d.contentT -= dt;
        double dpx = ppx - m.x, dpz = ppz - m.z, dist = Math.hypot(dpx, dpz);

        if (m.hurtTimer > 0.3f && d.fear < FEAR_SECONDS - 1f) {   /* just hurt: remember it, and run */
            d.fear = FEAR_SECONDS; d.trust = Math.max(0f, d.trust - 0.5f); d.asleep = false;
            startle(m, d, rng, 1f); spread(m, others, rng);
        }

        if ((d.senseT -= dt) <= 0f) {
            d.senseT = 0.25f + rng.nextFloat() * 0.1f;
            boolean near = dist < NEAR && Math.abs(ppy - m.y) < 2.5;
            d.sees = !d.asleep && seesPlayer(m, w, dist);
            d.hears = !psneak && psprint && dist < HEAR_SPRINT * (d.asleep ? 0.45 : 1.0);
            boolean senses = d.sees || d.hears || near;
            herd(m, d, others);
            d.lonely = d.mateDist > 6 ? Math.min(1f, d.lonely + 0.01f) : Math.max(0f, d.lonely - 0.05f);
            if (senses && d.asleep && (d.hears || near && !psneak)) { d.asleep = false; d.alarm = Math.max(d.alarm, 0.4f); }
            if (senses && !d.asleep && d.fleeT <= 0) {
                double closing = dist > 0.01 ? -(pvx * dpx + pvz * dpz) / dist : 0;   /* the player's speed toward it */
                boolean feared = d.fear > 0 && dist < 10 + d.fear / FEAR_SECONDS * 6;
                boolean rushed = closing > 3.2 && dist < 6 && d.trust < 0.5f;
                if (feared) startle(m, d, rng, 1f);
                else if (rushed) {
                    d.alarm = Math.min(1f, d.alarm + 0.55f * (1.2f - d.bold));
                    if (d.alarm > 0.5f) { startle(m, d, rng, d.alarm); spread(m, others, rng); }
                    else d.mood = Mood.WARY;
                }
            }
        }
        if (m.state == 2 && d.fear <= 0 && d.alarm < 0.2f) { d.homeX = m.x; d.homeZ = m.z; d.hasHome = true; }
        d.mood = moodOf(d);
        if ((d.markT -= dt) <= 0f && d.asleep) { d.markT = 2.4f + rng.nextFloat(); mark(m, MARK_SLEEP); }
        return d;
    }

    static Mood moodOf(Mind d) {
        if (d.asleep) return Mood.ASLEEP;
        if (d.fleeT > 0 || d.fear > FEAR_SECONDS - 20) return Mood.FRIGHTENED;
        if (d.alarm > 0.2f || d.fear > 0) return Mood.WARY;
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
        if (d.fleeT <= 0) mark(m, MARK_ALARM);
        d.fleeT = 2.5f + how * 2f; d.alarm = Math.max(d.alarm, how); d.asleep = false; d.mood = Mood.FRIGHTENED;
    }

    /** A fright spreads to farm animals within eight blocks, more to the shy. */
    static void spread(MarshintineGameApp.MobEntity from, List<MarshintineGameApp.MobEntity> others, Random rng) {
        if (others == null) return;
        for (MarshintineGameApp.MobEntity o : others) {
            if (o == from || !applies(o)) continue;
            double dd = Math.hypot(o.x - from.x, o.z - from.z);
            if (dd > 8 || Math.abs(o.y - from.y) > 4) continue;
            Mind od = MINDS.get(o); if (od == null) continue;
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
     * What to do next, when the old plan has run out: sleep, eat, rejoin the herd, look at the player, or wander as its
     * nature says. False leaves it to the old choice (idle, graze, wander, or out from under a roof).
     */
    public static boolean pick(MarshintineGameApp.MobEntity m, Mind d, InfiniteChunkWorld w, Random rng) {
        if (d.fleeT > 0) return false;
        double dist = Math.hypot(ppx - m.x, ppz - m.z);
        if (d.asleep && !night() && d.tired < 0.15f + d.lively * 0.1f) d.asleep = false;
        if (d.asleep) { m.state = 0; m.stateTimer = 4f + rng.nextFloat() * 2f; return true; }
        if (night() && d.tired > 0.45f) {
            if (d.mateDist < 4.5 || d.social < 0.35f || d.mateDist > 24) { d.asleep = true; m.state = 0; m.stateTimer = 5f; mark(m, MARK_SLEEP); d.markT = 2.4f; return true; }
            return goTo(m, d.herdX, d.herdZ, 1.5, rng, 8f);
        }
        if (d.lonely > 0.5f && d.social > 0.35f && d.mateDist < 99) return goTo(m, d.herdX, d.herdZ, 2.0, rng, 8f);
        if (d.hunger > 0.6f) {
            if (onGrass(w, m)) { m.state = 2; m.stateTimer = 2.5f + rng.nextFloat() * 2f; return true; }
            double[] g = findGrass(w, m, d, rng);
            if (g != null) return goTo(m, g[0], g[1], 0.3, rng, 8f);
        }
        boolean calm = d.fear <= 0 && d.alarm < 0.15f;
        if (calm && d.curiousCool <= 0 && d.curious > 0.55f && dist > 3.5 && dist < 12 && Math.abs(ppy - m.y) < 3 && Math.hypot(pvx, pvz) < 2.5 && (d.sees || d.trust > 0.3f) && rng.nextFloat() < d.curious * 0.6f) {
            double ux = (m.x - ppx) / dist, uz = (m.z - ppz) / dist;
            m.state = 1; m.targetX = ppx + ux * 3; m.targetZ = ppz + uz * 3; m.stateTimer = 8f;
            d.curiousCool = 45f + rng.nextFloat() * 30f; d.mood = Mood.CURIOUS; mark(m, MARK_CURIOUS);
            return true;
        }
        int r = rng.nextInt(10);
        float idleShare = 5.5f - d.lively * 3f;
        if (r < idleShare) { m.state = 0; m.stateTimer = (2f + rng.nextFloat() * 4f) * (1.5f - d.lively); return true; }
        if (r < idleShare + 2 && onGrass(w, m)) { m.state = 2; m.stateTimer = 1.5f + rng.nextFloat() * 2f; return true; }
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
        d.hunger = 0f; d.trust = Math.min(1f, d.trust + 0.25f); d.fear = Math.max(0f, d.fear - 60f); d.alarm = 0f; d.contentT = 30f; d.mood = Mood.CONTENT;
    }
    /** Walking after food in the player's hand slowly builds trust. */
    static void tempted(MarshintineGameApp.MobEntity m, float dt) { Mind d = MINDS.get(m); if (d != null && d.fear <= 0) d.trust = Math.min(1f, d.trust + dt * 0.004f); }

    public static String describe(Mind d) {
        if (d == null) return "";
        String p = (d.bold > 0.6f ? "bold" : d.bold < 0.35f ? "shy" : "steady") + ", " + (d.lively > 0.6f ? "lively" : d.lively < 0.35f ? "lazy" : "easy-going")
                + ", " + (d.social > 0.6f ? "sociable" : d.social < 0.35f ? "a loner" : "friendly") + (d.curious > 0.6f ? ", curious" : "");
        return p + " - " + d.mood.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
    // ---- drawing the marks ----------------------------------------------------------------------------------------------
    /** Little pixel letters, rows top to bottom. */
    static final String[] GLYPH_Z = {"#####", "...#.", "..#..", ".#...", "#####"};
    static final String[] GLYPH_BANG = {"##", "##", "##", "..", "##"};
    static final String[] GLYPH_ASK = {".###.", "#...#", "...#.", "..#..", ".....", "..#.."};
    /** The marks, facing a camera turned yaw degrees: Zz rising and drifting, ! popping up, ? bobbing. */
    static void renderMarks(float yaw) {
        if (MARKS.isEmpty()) return;
        double r = Math.toRadians(yaw), rx = Math.cos(r), rz = Math.sin(r);
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT); glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE);
        glBegin(GL_QUADS);
        for (double[] k : MARKS) {
            double age = k[3]; int kind = (int) k[4];
            if (kind == MARK_SLEEP) {
                for (int z = 0; z < 2; z++) {
                    double a = age - z * 0.5; if (a < 0) continue;
                    float fade = (float) Math.max(0, 1 - a / 1.8);
                    glColor3f(0.62f + 0.3f * (1 - fade), 0.74f + 0.2f * (1 - fade), 0.95f);
                    if (fade <= 0.05f) continue;
                    glyph(GLYPH_Z, k[0] + rx * (0.12 + a * 0.18), k[1] + a * 0.35, k[2] + rz * (0.12 + a * 0.18), rx, rz, (z == 0 ? 0.034 : 0.026) * (0.6 + fade * 0.4));
                }
            } else if (kind == MARK_ALARM) {
                double pop = Math.min(1, age * 6), up = Math.min(0.25, age * 0.6);
                glColor3f(1f, 0.82f, 0.25f);
                glyph(GLYPH_BANG, k[0], k[1] + up, k[2], rx, rz, 0.04 * pop);
            } else {
                double bob = Math.sin(age * 7) * 0.04;
                glColor3f(0.95f, 0.95f, 0.98f);
                glyph(GLYPH_ASK, k[0], k[1] + 0.1 + bob, k[2], rx, rz, 0.032 * Math.min(1, age * 5));
            }
        }
        glEnd(); glPopAttrib(); glColor3f(1f, 1f, 1f);
    }
    static void glyph(String[] g, double cx, double cy, double cz, double rx, double rz, double px) {
        int w = g[0].length(), h = g.length;
        for (int row = 0; row < h; row++) for (int col = 0; col < w; col++) {
            if (g[row].charAt(col) != '#') continue;
            double u0 = (col - w / 2.0) * px, u1 = u0 + px, v1 = (h / 2.0 - row) * px, v0 = v1 - px;
            glVertex3d(cx + rx * u0, cy + v0, cz + rz * u0); glVertex3d(cx + rx * u1, cy + v0, cz + rz * u1);
            glVertex3d(cx + rx * u1, cy + v1, cz + rz * u1); glVertex3d(cx + rx * u0, cy + v1, cz + rz * u0);
        }
    }
}
