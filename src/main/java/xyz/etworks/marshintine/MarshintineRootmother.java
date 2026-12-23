package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.88 "The Depths Awaken", part seven: the Rootmother.
 *
 * <ul>
 *   <li>Break the roothearts of eight different roots in a realm and the roots stir: the next time you break one, the
 *   <b>Rootmother</b> (creature 35) climbs up out of the dark beneath it. A huge bulb of glowing pith wrapped in bark,
 *   with roots trailing beneath it like a jellyfish. 300 health, and a boss bar.</li>
 *   <li>It drifts after you and lashes with its roots (8 a hit, within three and a half blocks). Every ten seconds it
 *   calls two Gloomrays up from the deep.</li>
 *   <li><b>It feeds on the roothearts.</b> Every five seconds, if any rootheart still hangs within fourteen blocks of
 *   it, it draws on it and heals 15. Cut the hearts around it first.</li>
 *   <li>When it falls it leaves the <b>Heartseed</b>, a heap of roothearts and abyssite. Carry the Heartseed and you
 *   heal a point every four seconds. Once it has fallen it stays down in that realm.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineRootmother {
    private MarshintineRootmother() {}

    public static final int MOTHER = 35, HEARTSEED = 515;
    public static final int HEARTS_TO_WAKE = 8;
    public static final double FEED_RANGE = 14;
    public static final int FEED_HEAL = 15;
    static final float FEED_EVERY = 5f, SUMMON_EVERY = 10f;

    /** Distinct roothearts broken in this realm (by their centre), and whether the Rootmother has fallen: saved. */
    static final Set<Long> HEARTS = new HashSet<>();
    static int broken = 0; static boolean motherDown = false;
    /** Gloomrays it calls up, collected by the game each frame. */
    static final List<double[]> SUMMONS = new ArrayList<>();

    public static int broken() { return broken; }
    public static boolean motherDown() { return motherDown; }
    public static int[] save() { return new int[]{broken, motherDown ? 1 : 0}; }
    public static void load(int[] v) { broken = v != null && v.length > 0 ? Math.max(0, v[0]) : 0; motherDown = v != null && v.length > 1 && v[1] != 0; HEARTS.clear(); SUMMONS.clear(); }
    public static void reset() { broken = 0; motherDown = false; HEARTS.clear(); SUMMONS.clear(); }
    public static void slain() { motherDown = true; }

    static long key(double[] c) { return (((long) Math.floor(c[0])) << 40) ^ (((long) Math.floor(c[1]) & 0xFFFFF) << 20) ^ ((long) Math.floor(c[2]) & 0xFFFFF); }

    /**
     * A rootheart block was broken at x,y,z. Counts its heart once. Returns where the Rootmother rises (below the heart)
     * when this is the waking break, else null.
     */
    public static double[] heartBroken(long seed, int x, int y, int z, int alive) {
        double[] c = MarshintineLanternMoths.nearestHeart(seed, x + 0.5, y + 0.5, z + 0.5);
        if (c == null) return null;
        if (HEARTS.add(key(c))) broken++;
        if (motherDown || alive > 0 || broken < HEARTS_TO_WAKE + 1) return null;
        return new double[]{c[0], c[1] - 8, c[2]};
    }

    /** Whether a rootheart still hangs within reach: its centre block is still rootheart. */
    public static double[] feedingHeart(long seed, double x, double y, double z, java.util.function.BiPredicate<double[], Integer> stillThere) {
        MarshintineAbyss.Spire s = MarshintineGloomrays.nearest(seed, x, z);
        if (s == null) return null;
        for (MarshintineAbyss.Root r : MarshintineAbyss.roots(seed, s)) {
            double[] h = MarshintineAbyss.heart(r);
            double d = Math.sqrt((h[0] - x) * (h[0] - x) + (h[1] - y) * (h[1] - y) + (h[2] - z) * (h[2] - z));
            if (d <= FEED_RANGE && stillThere.test(h, MarshintineAbyss.S_ROOTHEART)) return h;
        }
        return null;
    }

    public static boolean hunts(double dist, double dy) { return dist < 48 && Math.abs(dy) < 24; }

    /** Drifts after you a little above your head; lashes close in; feeds and summons on its timers. */
    static void move(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        if (m.name == null) m.name = "THE ROOTMOTHER";
        m.stateTimer -= dt; m.growTimer -= dt;
        if (m.stateTimer <= 0f) {   // feed on a heart nearby
            m.stateTimer = FEED_EVERY;
            double[] h = feedingHeart(w.seed(), m.x, m.y, m.z, (c, meta) -> {
                int bx = (int) Math.floor(c[0]), by = (int) Math.floor(c[1]), bz = (int) Math.floor(c[2]);
                return (w.getBlockIfLoaded(bx, by, bz) & 0xFF) == MarshintineStates114.STONE_HOST && w.getMeta(bx, by, bz) == meta;
            });
            if (h != null && m.hp > 0) {
                m.hp = (float) Math.min(MarshintineMobTuning.maxHp(MOTHER), m.hp + FEED_HEAL);
                for (int i = 0; i <= 8; i++) {   // a line of glints from the heart to it
                    double t = i / 8.0;
                    MarshintineParticles.WORLD.blockBreak((int) Math.floor(h[0] + (m.x - h[0]) * t), (int) Math.floor(h[1] + (m.y - h[1]) * t), (int) Math.floor(h[2] + (m.z - h[2]) * t), 0xF2A868);
                }
            }
        }
        if (hunt && m.growTimer <= 0f) {   // call Gloomrays up from below
            m.growTimer = SUMMON_EVERY;
            for (int i = 0; i < 2; i++) { double a = rng.nextDouble() * Math.PI * 2; SUMMONS.add(new double[]{m.x + Math.cos(a) * 4, m.y - 3, m.z + Math.sin(a) * 4}); }
        }
        double tx = hunt ? px : m.x, ty = hunt ? py + 2.5 : m.y, tz = hunt ? pz : m.z;
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double sp = hunt && l > 3 ? 1.8 : 0.4;
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt;
        m.vx = m.vy = m.vz = 0;
        m.walkPhase += dt; m.walkAmount = 1f;
        float want = (float) Math.toDegrees(Math.atan2(px - m.x, -(pz - m.z)));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt);
        double dist = Math.hypot(px - m.x, pz - m.z);
        if (hunt && dist < 3.5 && Math.abs(py + 1 - m.y) < 4.5) MarshintineHostiles.attack(m, 1.8f);
    }

    // ---- its look (mob sheet tiles 126..127, the last two) --------------------------------------------------------------
    static final int T_BARK = 126, T_PITH = 127;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_BARK -> ((x + y / 3) % 5 == 0) ? MarshintineHostileModels.argb(255, 70, 54, 76) : MarshintineHostileModels.argb(255, (int) (40 + n * 16), (int) (32 + n * 12), (int) (46 + n * 14));
            case T_PITH -> {
                double d = Math.hypot((x % 8) - 3.5, (y % 8) - 3.5);
                yield d < 2 ? MarshintineHostileModels.argb(255, 255, 230, 190) : d < 3.2 ? MarshintineHostileModels.argb(255, 242, 168, 104) : MarshintineHostileModels.argb(255, 176, 96, 58);
            }
            default -> 0;
        };
    }

    /** A glowing bulb of pith in a cage of bark ribs, with eight roots trailing and swaying beneath it. */
    static void draw(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase, hit = MarshintineHostileModels.strike(m);
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = 1f;
        glPushMatrix(); glTranslatef(0, 2.4f + (float) Math.sin(t * 0.8) * 0.2f, 0); glScalef(2.2f, 2.2f, 2.2f);
        float pulse = 1f + (float) Math.sin(t * 2.2) * 0.04f;
        glPushMatrix(); glScalef(pulse, pulse, pulse);
        MarshintinePassiveMobs.boxT(-0.5f, -0.4f, -0.5f, 0.5f, 0.5f, 0.5f, T_PITH, T_PITH, T_PITH, T_PITH, T_PITH);
        glPopMatrix();
        MarshintinePassiveMobs.light = Math.max(saved, 0.5f);
        for (int i = 0; i < 6; i++) {   // bark ribs round the bulb
            glPushMatrix(); glRotatef(i * 60f + t * 4f, 0, 1, 0);
            MarshintineHostileModels.box(0.48f, -0.45f, -0.07f, 0.58f, 0.55f, 0.07f, T_BARK);
            glPopMatrix();
        }
        MarshintineHostileModels.box(-0.3f, 0.5f, -0.3f, 0.3f, 0.62f, 0.3f, T_BARK);   // a cap of bark
        for (int i = 0; i < 8; i++) {   // trailing roots, three joints each, swaying
            float a = i * 45f, sway = (float) Math.sin(t * 1.3 + i) * 14f;
            glPushMatrix(); glRotatef(a, 0, 1, 0); glTranslatef(0.35f, -0.4f, 0);
            glRotatef(sway - 10f - hit * 40f, 0, 0, 1);
            for (int j = 0; j < 3; j++) {
                float len = 0.5f - j * 0.08f, th = 0.07f - j * 0.015f;
                MarshintineHostileModels.box(-th, -len, -th, th, 0f, th, T_BARK);
                glTranslatef(0, -len, 0); glRotatef(sway * 0.6f + 8f, 0, 0, 1);
            }
            glPopMatrix();
        }
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
    }

    // ---- the Heartseed ---------------------------------------------------------------------------------------------------
    public static final float SEED_REGEN_EVERY = 4f;
    static float seedTimer = 0f;
    /** Called each frame: returns health to add (one point every four seconds) while a Heartseed is carried and you are hurt. */
    public static int seedRegen(float dt, boolean carried, boolean hurt) {
        if (!carried || !hurt) { seedTimer = 0f; return 0; }
        seedTimer += dt;
        if (seedTimer < SEED_REGEN_EVERY) return 0;
        seedTimer -= SEED_REGEN_EVERY; return 1;
    }

    public static int[] icon16(int id) {
        if (id != HEARTSEED) return null;
        int[] t = new int[256];
        for (int y = 1; y < 15; y++) for (int x = 3; x < 13; x++) {   // a teardrop seed of pith in a bark husk, sprouting
            double cx = x - 7.5, cy = y - 9.0;
            double r = cy < 0 ? 4.6 + cy * 0.9 : 4.6 - cy * 0.25;
            double d = Math.hypot(cx, cy * 0.9);
            if (Math.abs(cx) > r || y < 4) continue;
            t[y * 16 + x] = d < 1.6 ? 0xFFFFF0D0 : d < 3.0 ? 0xFFF2A868 : Math.abs(cx) > r - 1.2 ? 0xFF46364C : 0xFFB0603A;
        }
        t[3 * 16 + 8] = t[2 * 16 + 9] = 0xFF3AB896; t[1 * 16 + 10] = t[2 * 16 + 10] = 0xFF4AD8B0;   // the sprout
        return t;
    }
}
