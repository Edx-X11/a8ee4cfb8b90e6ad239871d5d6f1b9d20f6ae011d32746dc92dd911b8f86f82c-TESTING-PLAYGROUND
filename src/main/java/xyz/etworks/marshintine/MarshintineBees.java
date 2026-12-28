package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.150 <b>Bees and Honey</b>: bees as Minecraft keeps them, made for the Highlands.
 *
 * <ul>
 *   <li><b>Bees</b> (kind 40) live in Bee Nests on the trees of the meadows and in Beehives you build. By day they fly
 *       out, find a flower within 22 blocks, hover at it gathering pollen (their hind legs carry orange baskets of it),
 *       and fly home. A bee that comes home with pollen adds a level of honey to its hive when it leaves again. They go
 *       home at night and in the rain. On the way back a pollen-laden bee helps the crops it passes over grow.</li>
 *   <li><b>Honey.</b> At five levels honey drips from the hive's mouth. Shears take three honeycomb; a glass bottle takes
 *       a honey bottle. Do it without a campfire under the hive (within five blocks) and every bee of that hive turns on
 *       you. Breaking a hive or striking a bee angers them too.</li>
 *   <li><b>Stings.</b> An angry bee dives at you: two hearts and poison. A bee that has stung loses its sting, and dies
 *       a minute later, as Minecraft's do.</li>
 *   <li><b>Keeping bees.</b> Breed two bees with a flower each (a baby grows up in twenty minutes); bees follow anyone
 *       holding a flower. A Bee Jar catches a bee to carry it, and lets it go, or straight into a hive. A hive or nest
 *       broken with Silk Touch keeps its bees and its honey, so a whole colony can move house.</li>
 *   <li><b>The Honey Extractor</b> sits against a hive. When the hive is full it takes a glass bottle from a chest touching
 *       the extractor, fills it and puts the honey back in that chest (or, with no bottles, the honeycomb). The bees never
 *       mind it.</li>
 *   <li><b>Honey Blocks</b> are sticky: you walk slowly on them, can hardly jump from them, and slide slowly down their
 *       sides, landing without harm. <b>Honeycomb Blocks</b> and <b>Beeswax Blocks</b> build with. <b>Beeswax</b> is
 *       honeycomb rendered in the Rose Kiln: the candles, and the waxing of copper, will use it.</li>
 *   <li>A honey bottle drinks any time: hunger, and it clears poison.</li>
 * </ul>
 * Hives remember their honey and the bees inside in {@code bees.txt} in the realm.
 */
public final class MarshintineBees {
    private MarshintineBees() {}

    // ---- ids ---------------------------------------------------------------------------------------------------------
    public static final int BEE = 40;
    public static final int BEE_NEST = 650, BEEHIVE = 651, HONEYCOMB = 652, HONEY_BOTTLE = 653, GLASS_BOTTLE = 654, BEESWAX = 655,
            HONEY_BLOCK = 656, HONEYCOMB_BLOCK = 657, BEESWAX_BLOCK = 658, BEE_JAR = 659, BEE_JAR_FULL = 660, HONEY_EXTRACTOR = 661;
    public static final int FIRST_ITEM = BEE_NEST, LAST_ITEM = HONEY_EXTRACTOR;
    /** Stone-host states: nest and hive by facing (0..3), each with a full (honey 5) form; then the building blocks. */
    public static final int S_NEST = 140, S_NEST_FULL = 144, S_HIVE = 148, S_HIVE_FULL = 152, S_HONEY = 156, S_COMB = 157, S_WAX = 158, S_EXTRACTOR = 159;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    public static final int T_NEST_TOP = 235, T_NEST_SIDE = 236, T_NEST_FRONT = 237, T_NEST_FRONT_HONEY = 238, T_NEST_BOTTOM = 239,
            T_HIVE_TOP = 240, T_HIVE_SIDE = 241, T_HIVE_FRONT = 242, T_HIVE_FRONT_HONEY = 243, T_HONEY = 244, T_COMB = 245, T_WAX = 246,
            T_EXTRACTOR_SIDE = 247, T_EXTRACTOR_TOP = 248;
    /** v0.1.151: the honey block's darker core, seen through its clear outer skin. */
    public static final int T_HONEY_CORE = 253;
    /** v0.1.151: the honey block's collision box in sixteenths {x0, y0, z0, x1, y1, z1}: you sink two pixels into its top, and it is a pixel in from each side, so you settle against its walls and slide. */
    public static final float[] HONEY_BOX = {1 / 16f, 0f, 1 / 16f, 15 / 16f, 14 / 16f, 15 / 16f};
    public static boolean isHoneyState(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta == S_HONEY; }
    public static final int FIRST_TILE = 235, LAST_TILE = 248;
    /** Mob-sheet tiles for the bee. */
    public static final int M_STRIPES = 140, M_FACE = 141, M_WING = 142, M_LEG = 143, M_FUZZ = 144, M_STING = 145, M_POLLEN = 146, M_EYE = 147;
    public static final int M_FIRST = 140, M_LAST = 147;

    public static final int MAX_HONEY = 5, MAX_BEES = 3, CAMPFIRE = 72, SHEARS = 79;
    public static final double FLOWER_RANGE = 22, HIVE_SEARCH = 20, CALM_BELOW = 5;
    /** Seconds a bee rests inside: with nectar (making honey) and without. */
    public static final float STAY_NECTAR = 120f, STAY_EMPTY = 30f;
    public static final float ANGER_TIME = 25f, STING_DEATH_MIN = 50f, STING_DEATH_MAX = 60f, BABY_GROW = 1200f;
    public static final int NEST_GEN_VERSION = 170;

    public static boolean isNest(int meta) { return meta >= S_NEST && meta < S_NEST + 8; }
    public static boolean isHive(int meta) { return meta >= S_HIVE && meta < S_HIVE + 8; }
    public static boolean isHome(int meta) { return isNest(meta) || isHive(meta); }
    public static boolean isState(int meta) { return meta >= S_NEST && meta <= S_EXTRACTOR; }
    public static boolean isHomeBlock(int id, int meta) { return (id & 0xFF) == STONE_HOST && isHome(meta); }
    public static int facing(int meta) { return meta & 3; }
    public static boolean full(int meta) { return isHome(meta) && ((meta - S_NEST) & 4) != 0; }
    /** The state of a home with this facing and honey. */
    public static int homeState(boolean nest, int facing, int honey) { return (nest ? S_NEST : S_HIVE) + (honey >= MAX_HONEY ? 4 : 0) + (facing & 3); }
    /** The cell in front of a home's mouth, as an offset. */
    public static int[] front(int meta) { int d = MarshintinePumpkins.faceDir(facing(meta)); return switch (d) { case 2 -> new int[]{0, 0, 1}; case 3 -> new int[]{0, 0, -1}; case 4 -> new int[]{1, 0, 0}; default -> new int[]{-1, 0, 0}; }; }
    /** Placing a home or extractor: the mouth turns to the player. */
    public static boolean turnsToPlayer(int baseState) { return baseState == S_NEST || baseState == S_HIVE; }
    public static int placeState(int baseState, double yaw) { return baseState + MarshintineBlockStates.facingFromYaw(yaw); }

    // ---- flowers -------------------------------------------------------------------------------------------------------
    /** Wild rose, gorse, bluebells, thistles and heather are flowers to a bee. */
    public static boolean isFlower(int id, int meta) {
        id &= 0xFF;
        if (id == MarshintineStates114.FLOWER_HOST) return meta == 0 || meta == MarshintineStates114.F_GORSE || meta == MarshintineStates114.F_BLUEBELLS || meta == MarshintineStates114.F_THISTLE;
        return id == MarshintineFarm.HEATHER_FERN;
    }
    /** Items that a bee follows and breeds for. */
    public static boolean isFlowerItem(int item) {
        return item == MarshintineStates114.FLOWER_HOST || item == MarshintineFarm.HEATHER_FERN || item == MarshintineStates114.GORSE || item == MarshintineStates114.BLUEBELLS || item == MarshintineStates114.THISTLE;
    }

    // ---- hives -----------------------------------------------------------------------------------------------------------
    /** One bee resting in a hive. */
    public static final class Resting { public float left; public boolean nectar, baby; public Resting(float left, boolean nectar, boolean baby) { this.left = left; this.nectar = nectar; this.baby = baby; } }
    public static final class Hive {
        public final int dim, x, y, z; public boolean nest; public int honey;
        public final List<Resting> inside = new ArrayList<>();
        public Hive(int dim, int x, int y, int z, boolean nest) { this.dim = dim; this.x = x; this.y = y; this.z = z; this.nest = nest; }
        public String key() { return MarshintineBees.key(dim, x, y, z); }
    }
    public static final Map<String, Hive> HIVES = new LinkedHashMap<>();
    static Path dir; static boolean dirty; static float saveTimer;
    public static String key(int dim, int x, int y, int z) { return dim + ":" + x + "," + y + "," + z; }
    public static Hive hive(int dim, int x, int y, int z) { return HIVES.get(key(dim, x, y, z)); }

    /** Loads a realm's hives (null closes, saving first). */
    public static void open(Path realmDir) {
        if (dirty) save();
        HIVES.clear(); STATE.clear(); GONE.clear(); DIED.clear(); dirty = false; dir = MarshintineRealmLayout.dataDir(realmDir);   /* v0.1.174 data/ */
        if (dir == null) return;
        Path f = dir.resolve("bees.txt");
        if (!Files.isRegularFile(f)) return;
        try {
            for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = l.trim().split("\\|");
                if (p.length < 7) continue;
                try {
                    Hive h = new Hive(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), p[4].equals("n"));
                    h.honey = Math.max(0, Math.min(MAX_HONEY, Integer.parseInt(p[5])));
                    if (!p[6].isEmpty()) for (String b : p[6].split(";")) {
                        String[] q = b.split(",");
                        if (q.length >= 3 && h.inside.size() < MAX_BEES) h.inside.add(new Resting(Float.parseFloat(q[0]), q[1].equals("1"), q[2].equals("1")));
                    }
                    HIVES.put(h.key(), h);
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException ignored) { }
    }

    public static void save() {
        dirty = false;
        if (dir == null) return;
        List<String> lines = new ArrayList<>();
        for (Hive h : HIVES.values()) {
            StringBuilder s = new StringBuilder();
            s.append(h.dim).append('|').append(h.x).append('|').append(h.y).append('|').append(h.z).append('|').append(h.nest ? 'n' : 'h').append('|').append(h.honey).append('|');
            List<Resting> all = new ArrayList<>(h.inside);   // bees out flying are saved as resting, so none are lost on leaving
            for (Map.Entry<MarshintineGameApp.MobEntity, Bee> e : STATE.entrySet()) { Bee b = e.getValue(); if (all.size() < MAX_BEES && !b.stung && b.hasHome && b.hd == h.dim && b.hx == h.x && b.hy == h.y && b.hz == h.z) all.add(new Resting(5f, b.nectar, e.getKey().baby)); }
            for (int i = 0; i < all.size(); i++) { Resting r = all.get(i); if (i > 0) s.append(';'); s.append(String.format(Locale.ROOT, "%.1f", r.left)).append(',').append(r.nectar ? 1 : 0).append(',').append(r.baby ? 1 : 0); }
            lines.add(s.toString());
        }
        try { Files.createDirectories(dir); MarshintineRegionStorage.writeAtomic(dir.resolve("bees.txt"), lines); } catch (IOException ignored) { }
    }

    /** A home met for the first time: a wild nest comes with its bees (two or three), a built hive empty. */
    public static Hive adopt(int dim, int x, int y, int z, int meta, Random rng) {
        Hive h = hive(dim, x, y, z);
        if (h != null) return h;
        h = new Hive(dim, x, y, z, isNest(meta));
        if (h.nest) { int n = 2 + rng.nextInt(2); for (int i = 0; i < n; i++) h.inside.add(new Resting(rng.nextFloat() * 20f, false, false)); }
        HIVES.put(h.key(), h); dirty = true;
        return h;
    }

    // ---- a bee's mind ------------------------------------------------------------------------------------------------------
    public static final int WANDER = 0, TO_FLOWER = 1, GATHER = 2, HOME = 3, ANGRY = 4, FOLLOW = 5;
    public static final class Bee {
        public boolean hasHome; public int hx, hy, hz;
        /** Maintenance 2026-12-27: the world its home is in (a bee taken out of the world after a change of world goes back to the right hive). */
        public int hd;
        public boolean nectar, stung; public float anger, stingDeath, modeTimer, love, breedWait, cropTimer, searchTimer;
        public int mode = WANDER; public double tx, ty, tz; public boolean targetSet;
    }
    static final Map<MarshintineGameApp.MobEntity, Bee> STATE = new IdentityHashMap<>();
    /** Bees that went into their hive, and bees whose sting has killed them, this frame (the game removes them). */
    static final Set<MarshintineGameApp.MobEntity> GONE = Collections.newSetFromMap(new IdentityHashMap<>()), DIED = Collections.newSetFromMap(new IdentityHashMap<>());
    public static Bee state(MarshintineGameApp.MobEntity m) { return STATE.computeIfAbsent(m, k -> new Bee()); }

    /** The game this frame (set by {@link #tick}). */
    static MarshintineGameApp app;
    static boolean daytime = true, raining = false;
    /** Stings waiting to be dealt to the player this frame. */
    static int pendingStings;

    public static boolean hunts(MarshintineGameApp.MobEntity m) { Bee b = STATE.get(m); return b != null && b.anger > 0 && !b.stung; }
    public static boolean goHome() { return !daytime || raining; }

    // ---- the world, as bees see it -------------------------------------------------------------------------------------------
    static int blockAt(InfiniteChunkWorld w, double x, double y, double z) { return w.getBlockIfLoaded((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)) & 0xFF; }
    static boolean solidAt(InfiniteChunkWorld w, double x, double y, double z) { int b = blockAt(w, x, y, z); return b != 0 && MarshintineBlockProps.hasCollision((byte) b) && b != 6; }

    /** Looks for a flower within reach of (cx, cy, cz): a handful of random tries, as Minecraft's bees do. */
    public static int[] findFlower(InfiniteChunkWorld w, Random rng, double cx, double cy, double cz, double range) {
        int near = (int) Math.min(5, range), bx = (int) Math.floor(cx), by = (int) Math.floor(cy), bz = (int) Math.floor(cz);
        int[] best = null; int bestD = Integer.MAX_VALUE;   // first every flower close by, nearest first
        for (int dx = -near; dx <= near; dx++) for (int dz = -near; dz <= near; dz++) for (int dy = -6; dy <= 6; dy++) {
            int id = w.getBlockIfLoaded(bx + dx, by + dy, bz + dz) & 0xFF;
            if (id == 0 || !isFlower(id, w.getMeta(bx + dx, by + dy, bz + dz))) continue;
            int d = dx * dx + dz * dz + dy * dy;
            if (d < bestD || (d == bestD && rng.nextBoolean())) { bestD = d; best = new int[]{bx + dx, by + dy, bz + dz}; }
        }
        if (best != null && rng.nextFloat() < 0.7f) return best;
        for (int tries = 0; tries < 24; tries++) {
            int x = (int) Math.floor(cx + (rng.nextDouble() * 2 - 1) * range), z = (int) Math.floor(cz + (rng.nextDouble() * 2 - 1) * range);
            for (int dy = 6; dy >= -6; dy--) {
                int y = (int) Math.floor(cy) + dy;
                int id = w.getBlockIfLoaded(x, y, z) & 0xFF;
                if (id != 0 && isFlower(id, w.getMeta(x, y, z))) return new int[]{x, y, z};
            }
        }
        return best;
    }

    /** True when a campfire stands under (x, y, z) within five blocks: its smoke keeps the bees calm. */
    public static boolean calm(InfiniteChunkWorld w, int x, int y, int z) {
        for (int dy = 1; dy <= CALM_BELOW; dy++) {
            int id = w.getBlockIfLoaded(x, y - dy, z) & 0xFF;
            if (id == CAMPFIRE) return true;
            if (id != 0 && MarshintineMeshBuilder.isCutOccluder((byte) id)) return false;   // smoke stops at a solid block
        }
        return false;
    }

    // ---- movement (called through the hostile machinery's steering) ---------------------------------------------------------------
    /** Showcase only: bees hover where they were put, wings beating, for close-ups. */
    static boolean showcaseHover;

    public static void move(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, float dt) {
        Bee b = state(m);
        if (showcaseHover) { m.walkPhase += dt * 40f; return; }
        m.walkPhase += dt * 40f;   // the wing beat
        if (m.baby && (m.growTimer -= dt) <= 0f) m.baby = false;
        if (b.stung) { b.stingDeath -= dt; if (b.stingDeath <= 0f) { DIED.add(m); return; } }
        b.love = Math.max(0f, b.love - dt); b.breedWait = Math.max(0f, b.breedWait - dt);
        if (b.anger > 0) b.anger = Math.max(0f, b.anger - dt);
        Hive home = b.hasHome ? HIVES.get(key(dimension(), b.hx, b.hy, b.hz)) : null;
        if (b.hasHome && (home == null || !isHomeBlock(w.getBlockIfLoaded(b.hx, b.hy, b.hz), w.getMeta(b.hx, b.hy, b.hz)))) { b.hasHome = false; home = null; }
        if (!b.hasHome && (b.searchTimer -= dt) <= 0f) { b.searchTimer = 4f; findHome(w, m, b); }

        int held = app == null ? 0 : app.menu.invIds[app.selectedSlot] & 0xFFFF;
        double dpx = px - m.x, dpz = pz - m.z, dPlayer = Math.sqrt(dpx * dpx + dpz * dpz + (py + 1 - m.y) * (py + 1 - m.y));
        if (b.anger > 0 && !b.stung) b.mode = ANGRY;
        else if (b.mode == ANGRY) b.mode = WANDER;
        if (b.mode != ANGRY && b.mode != HOME && isFlowerItem(held) && dPlayer < 8) b.mode = FOLLOW;
        else if (b.mode == FOLLOW && (!isFlowerItem(held) || dPlayer > 10)) b.mode = WANDER;
        if (b.mode != ANGRY && b.hasHome && (goHome() || b.nectar && b.mode == WANDER)) b.mode = HOME;

        double speed = 2.2;
        switch (b.mode) {
            case ANGRY -> {
                speed = 3.6;
                b.tx = px; b.ty = py + 1.1; b.tz = pz; b.targetSet = true;
                m.attackCooldown = Math.max(0f, m.attackCooldown - dt);
                if (dPlayer < 0.9 && m.attackCooldown <= 0f && app != null && !app.creative && !app.spectator) {
                    pendingStings++; b.stung = true; b.anger = 0; b.nectar = false;
                    b.stingDeath = STING_DEATH_MIN + rng.nextFloat() * (STING_DEATH_MAX - STING_DEATH_MIN);
                    b.mode = WANDER; b.targetSet = false;
                }
            }
            case FOLLOW -> { b.tx = px + Math.sin(m.walkPhase * 0.01) * 1.2; b.ty = py + 1.6; b.tz = pz + Math.cos(m.walkPhase * 0.01) * 1.2; b.targetSet = true; speed = 2.4; }
            case HOME -> {
                if (!b.hasHome) { b.mode = WANDER; break; }
                int meta = w.getMeta(b.hx, b.hy, b.hz); int[] f = front(meta);
                b.tx = b.hx + 0.5 + f[0] * 0.6; b.ty = b.hy + 0.5; b.tz = b.hz + 0.5 + f[2] * 0.6; b.targetSet = true;
                double dh = dist(m.x, m.y + 0.2, m.z, b.tx, b.ty, b.tz);
                if (dh < 0.7) { enter(m, b, home); return; }
            }
            case TO_FLOWER -> {
                b.modeTimer -= dt;
                double df = dist(m.x, m.y, m.z, b.tx, b.ty, b.tz);
                if (df < 0.5) { b.mode = GATHER; b.modeTimer = 2.5f + rng.nextFloat() * 3f; }
                else if (b.modeTimer <= 0f) { b.mode = WANDER; b.targetSet = false; }
            }
            case GATHER -> {
                b.modeTimer -= dt; speed = 0.6;
                int id = w.getBlockIfLoaded((int) Math.floor(b.tx), (int) Math.floor(b.ty - 0.6), (int) Math.floor(b.tz)) & 0xFF;
                if (!isFlower(id, w.getMeta((int) Math.floor(b.tx), (int) Math.floor(b.ty - 0.6), (int) Math.floor(b.tz)))) { b.mode = WANDER; b.targetSet = false; break; }
                if (rng.nextFloat() < dt * 6f) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.MOTE.ordinal(), m.x, m.y - 0.1, m.z, (rng.nextFloat() - 0.5) * 0.3, -0.2, (rng.nextFloat() - 0.5) * 0.3, 0xF4C430, 0.7f, 1.2f);
                if (b.modeTimer <= 0f) { b.nectar = true; b.mode = b.hasHome ? HOME : WANDER; b.targetSet = false; if (app != null) MarshintineScripting.fire("bee_pollinated", Map.of("x", m.x, "y", m.y, "z", m.z)); }
            }
            default -> {   // WANDER
                b.modeTimer -= dt;
                if (!b.targetSet || b.modeTimer <= 0f || dist(m.x, m.y, m.z, b.tx, b.ty, b.tz) < 0.6) {
                    b.modeTimer = 3f + rng.nextFloat() * 3f;
                    double cx = b.hasHome ? b.hx + 0.5 : m.x, cy = b.hasHome ? b.hy : m.y, cz = b.hasHome ? b.hz + 0.5 : m.z;
                    int[] fl = !b.nectar && daytime && !raining && rng.nextFloat() < 0.6f ? findFlower(w, rng, cx, cy, cz, b.hasHome ? FLOWER_RANGE : 10) : null;
                    if (fl != null) { b.mode = TO_FLOWER; b.tx = fl[0] + 0.5; b.ty = fl[1] + 0.85; b.tz = fl[2] + 0.5; b.modeTimer = 30f; }
                    else {
                        double r = b.hasHome ? 8 : 6;
                        b.tx = cx + (rng.nextDouble() * 2 - 1) * r; b.tz = cz + (rng.nextDouble() * 2 - 1) * r;
                        b.ty = groundBelow(w, b.tx, Math.max(cy, m.y) + 3, b.tz) + 1.5 + rng.nextDouble() * 2;
                    }
                    b.targetSet = true;
                }
            }
        }
        if (b.nectar && (b.cropTimer -= dt) <= 0f) { b.cropTimer = 1f; pollinateCrops(w, rng, m); }
        if (b.nectar && rng.nextFloat() < dt * 1.5f) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.MOTE.ordinal(), m.x, m.y, m.z, 0, -0.3, 0, 0xF4B830, 0.5f, 1.0f);
        if (b.mode == GATHER) { b.tx += Math.sin(m.walkPhase * 0.05) * dt * 0.2; b.tz += Math.cos(m.walkPhase * 0.05) * dt * 0.2; }
        fly(m, w, b, speed, dt);
    }

    static double dist(double ax, double ay, double az, double bx, double by, double bz) { double x = ax - bx, y = ay - by, z = az - bz; return Math.sqrt(x * x + y * y + z * z); }
    static int dimension() { return app == null ? 0 : app.veil.dimension; }

    static double groundBelow(InfiniteChunkWorld w, double x, double fromY, double z) {
        for (int y = (int) Math.floor(fromY); y > fromY - 12; y--) if (solidAt(w, x, y, z) || (w.getBlockIfLoaded((int) Math.floor(x), y, (int) Math.floor(z)) & 0xFF) == 6) return y;
        return fromY - 4;
    }

    /** Steers towards the target, smoothly, sliding round blocks and climbing over them; bobs as bees do. */
    static void fly(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Bee b, double speed, float dt) {
        double dx = b.tx - m.x, dy = b.ty - m.y, dz = b.tz - m.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double wx = 0, wy = 0, wz = 0;
        if (d > 0.05) { wx = dx / d * speed; wy = dy / d * speed; wz = dz / d * speed; }
        double k = Math.min(1.0, dt * 3.0);
        m.vx += (wx - m.vx) * k; m.vy += (wy - m.vy) * k; m.vz += (wz - m.vz) * k;
        double bob = Math.sin(m.walkPhase * 0.08) * 0.25;
        double nx = m.x + m.vx * dt, ny = m.y + (m.vy + bob) * dt, nz = m.z + m.vz * dt;
        if (solidAt(w, nx, m.y + 0.15, m.z)) { nx = m.x; m.vx *= -0.3; m.vy = Math.max(m.vy, 1.2); b.targetSet = b.mode != WANDER && b.targetSet; }
        if (solidAt(w, m.x, m.y + 0.15, nz)) { nz = m.z; m.vz *= -0.3; m.vy = Math.max(m.vy, 1.2); }
        if (solidAt(w, nx, ny + 0.15, nz) || solidAt(w, nx, ny, nz)) { ny = m.y; m.vy = solidAt(w, m.x, m.y - 0.1, m.z) ? 1.0 : -0.5; }
        m.x = nx; m.y = ny; m.z = nz;
        double h = Math.hypot(m.vx, m.vz);
        if (h > 0.08) { float want = (float) Math.toDegrees(Math.atan2(m.vx, -m.vz)); float diff = ((want - m.bodyYaw) % 360 + 540) % 360 - 180; m.bodyYaw += diff * Math.min(1f, dt * 8f); m.yaw = m.bodyYaw; }
        m.walkAmount = (float) Math.min(1.0, h / 2.5);
        m.onGround = false;
    }

    static void findHome(InfiniteChunkWorld w, MarshintineGameApp.MobEntity m, Bee b) {
        Hive best = null; double bd = HIVE_SEARCH;
        for (Hive h : HIVES.values()) {
            if (h.dim != dimension()) continue;
            double d = dist(m.x, m.y, m.z, h.x + 0.5, h.y + 0.5, h.z + 0.5);
            if (d < bd && h.inside.size() + homedOutside(h) < MAX_BEES) { best = h; bd = d; }
        }
        if (best != null) { b.hasHome = true; b.hd = best.dim; b.hx = best.x; b.hy = best.y; b.hz = best.z; }
    }

    static int homedOutside(Hive h) {
        int n = 0;
        for (Map.Entry<MarshintineGameApp.MobEntity, Bee> e : STATE.entrySet()) { Bee b = e.getValue(); if (b.hasHome && b.hd == h.dim && b.hx == h.x && b.hy == h.y && b.hz == h.z) n++; }
        return n;
    }

    /** A bee reaches its hive's mouth and goes in to rest. */
    static void enter(MarshintineGameApp.MobEntity m, Bee b, Hive h) {
        if (h == null || h.inside.size() >= MAX_BEES) { b.hasHome = false; b.mode = WANDER; return; }
        h.inside.add(new Resting(b.nectar ? STAY_NECTAR : STAY_EMPTY, b.nectar, m.baby));
        dirty = true;
        GONE.add(m);   // removed by the game this frame
        STATE.remove(m);
    }

    /** A bee far from the player goes quietly back into its hive (if it has one with room) instead of vanishing. */
    public static void sendHome(MarshintineGameApp.MobEntity m) {
        returnHome(m, STATE.remove(m));
    }

    /** Maintenance 2026-12-27: puts a bee that left the world back into its own hive (in the world its hive is in). */
    static boolean returnHome(MarshintineGameApp.MobEntity m, Bee b) {
        if (b == null || !b.hasHome || b.stung) return false;
        Hive h = HIVES.get(key(b.hd, b.hx, b.hy, b.hz));
        if (h == null || h.inside.size() >= MAX_BEES) return false;
        h.inside.add(new Resting(b.nectar ? STAY_NECTAR : STAY_EMPTY, b.nectar, m.baby)); dirty = true;
        return true;
    }

    /** Maintenance 2026-12-27: a bee was killed (the game calls this from damageMob), so it is not sent home. */
    public static void killed(MarshintineGameApp.MobEntity m) { STATE.remove(m); GONE.remove(m); DIED.remove(m); }

    /**
     * Maintenance 2026-12-27: bees the game took out of the world without telling us (a change of world, the Nexus,
     * the far-despawn sweep) go back into their hives instead of being forgotten. Killed bees were already removed.
     */
    static void settleRemoved(Collection<MarshintineGameApp.MobEntity> mobs) {
        if (STATE.isEmpty()) return;
        Set<MarshintineGameApp.MobEntity> live = Collections.newSetFromMap(new IdentityHashMap<>());
        live.addAll(mobs);
        for (Iterator<Map.Entry<MarshintineGameApp.MobEntity, Bee>> it = STATE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<MarshintineGameApp.MobEntity, Bee> e = it.next();
            MarshintineGameApp.MobEntity m = e.getKey(); Bee b = e.getValue();   // read before remove: an IdentityHashMap entry dies with it
            if (live.contains(m)) continue;
            it.remove();
            returnHome(m, b);
        }
    }

    /** A pollen-laden bee passing over a crop may help it along one age. */
    static void pollinateCrops(InfiniteChunkWorld w, Random rng, MarshintineGameApp.MobEntity m) {
        int x = (int) Math.floor(m.x), z = (int) Math.floor(m.z);
        for (int dy = 0; dy <= 2; dy++) {
            int y = (int) Math.floor(m.y) - dy;
            int id = w.getBlockIfLoaded(x, y, z) & 0xFF, meta = w.getMeta(x, y, z);
            if (MarshintineFarm.isCrop(id, meta)) {
                int age = MarshintineFarm.age(meta);
                if (age < MarshintineFarm.RIPE && rng.nextInt(10) == 0) {
                    w.setMeta(x, y, z, MarshintineFarm.cropMeta(MarshintineFarm.kind(meta), age + 1));
                    MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.GLINT.ordinal(), x + 0.5, y + 0.6, z + 0.5, 0, 0.4, 0, 0x9CE06A, 0.8f, 0.8f);
                }
                return;
            }
        }
    }

    // ---- the game's turn ---------------------------------------------------------------------------------------------------------
    static float scanTimer;

    /** Every frame: hives let their bees out, stings land, homes near the player are found, honey drips. */
    public static void tick(MarshintineGameApp g, float dt) {
        app = g;
        double sun = Math.cos(g.worldTime * Math.PI * 2.0);
        daytime = sun > -0.15 || g.veil.dimension == MarshintineSky.SKY;
        raining = g.weather.current == WeatherSystem.Weather.RAIN || g.weather.current == WeatherSystem.Weather.SNOW;
        InfiniteChunkWorld w = g.chunkWorld;
        // stings
        while (pendingStings > 0) {
            pendingStings--;
            g.hurtPlayerBy(2f, "STUNG BY A BEE", g.px, g.pz);
            int diff = GameOptions.effectiveDifficulty();
            if (diff >= 2) g.poisonTimer = Math.max(g.poisonTimer, diff >= 3 ? 18f : 10f);
            MarshintineScripting.fire("bee_stung", Map.of("difficulty", (long) diff));
        }
        // bees that went home, or died after stinging
        for (Iterator<MarshintineGameApp.MobEntity> it = g.mobs.iterator(); it.hasNext(); ) {
            MarshintineGameApp.MobEntity m = it.next();
            if (m.kind != BEE) continue;
            if (GONE.remove(m)) { it.remove(); continue; }
            if (DIED.remove(m)) { MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SMOKE.ordinal(), m.x, m.y, m.z, 0, 0.3, 0, 0x9A9080, 0.5f, 1f); STATE.remove(m); it.remove(); }
        }
        settleRemoved(g.mobs);   // maintenance 2026-12-27: was STATE.keySet().removeIf(...), which lost every bee taken away by a change of world
        // find homes near the player
        if ((scanTimer -= dt) <= 0f) { scanTimer = 2f; scan(g); }
        // hives
        for (Hive h : HIVES.values()) {
            if (h.dim != g.veil.dimension || Math.abs(h.x - g.px) > 96 || Math.abs(h.z - g.pz) > 96) continue;
            int id = w.getBlockIfLoaded(h.x, h.y, h.z), meta = w.getMeta(h.x, h.y, h.z);
            if (!isHomeBlock(id, meta)) continue;   // not loaded, or gone (a break removes the entry)
            for (Iterator<Resting> it = h.inside.iterator(); it.hasNext(); ) {
                Resting r = it.next();
                r.left -= dt;
                if (r.left > 0 || goHome()) continue;
                int[] f = front(meta);
                if (solidAt(w, h.x + f[0] + 0.5, h.y + 0.5, h.z + f[2] + 0.5)) continue;   // its mouth is blocked
                MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(BEE, h.x + 0.5 + f[0] * 0.8, h.y + 0.3, h.z + 0.5 + f[2] * 0.8);
                m.baby = r.baby; if (m.baby) m.growTimer = BABY_GROW * 0.5f;
                Bee b = state(m); b.hasHome = true; b.hd = h.dim; b.hx = h.x; b.hy = h.y; b.hz = h.z;
                g.mobs.add(m);
                if (r.nectar && h.honey < MAX_HONEY) { h.honey++; setHomeBlock(w, h); }
                it.remove(); dirty = true;
            }
            if (h.honey >= MAX_HONEY) {
                if (extract(g, h)) continue;
                if (g.worldRng.nextFloat() < dt * 0.8f) { int[] f = front(meta); MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.GENERIC.ordinal(), h.x + 0.5 + f[0] * 0.52 + (g.worldRng.nextFloat() - 0.5) * 0.5, h.y + 0.2, h.z + 0.5 + f[2] * 0.52 + (g.worldRng.nextFloat() - 0.5) * 0.5, 0, -0.6, 0, 0xE8A020, 0.5f, 1.4f); }   // honey drips
            }
        }
        if (dirty && (saveTimer -= dt) <= 0f) { saveTimer = 10f; save(); }
    }

    static void scan(MarshintineGameApp g) {
        InfiniteChunkWorld w = g.chunkWorld;
        int cx = (int) Math.floor(g.px), cy = (int) Math.floor(g.py), cz = (int) Math.floor(g.pz);
        for (int x = cx - 16; x <= cx + 16; x++) for (int z = cz - 16; z <= cz + 16; z++) for (int y = cy - 8; y <= cy + 12; y++) {
            int id = w.getBlockIfLoaded(x, y, z) & 0xFF;
            if (id != STONE_HOST) continue;
            int meta = w.getMeta(x, y, z);
            if (isHome(meta)) adopt(g.veil.dimension, x, y, z, meta, g.worldRng);
        }
    }

    /** Keeps the block showing the right face for the honey in it. */
    static void setHomeBlock(InfiniteChunkWorld w, Hive h) {
        int meta = w.getMeta(h.x, h.y, h.z);
        int want = homeState(h.nest, facing(meta), h.honey);
        if (want != meta) w.setBlock(h.x, h.y, h.z, STONE_HOST, want);
    }

    // ---- the Honey Extractor ----------------------------------------------------------------------------------------------------
    static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** A full hive with an extractor against it: bottle the honey into a chest by the extractor. True when it did. */
    public static boolean extract(MarshintineGameApp g, Hive h) {
        InfiniteChunkWorld w = g.chunkWorld;
        for (int[] s : SIDES) {
            int ex = h.x + s[0], ey = h.y + s[1], ez = h.z + s[2];
            if ((w.getBlockIfLoaded(ex, ey, ez) & 0xFF) != STONE_HOST || w.getMeta(ex, ey, ez) != S_EXTRACTOR) continue;
            for (int[] t : SIDES) {
                int cx = ex + t[0], cy = ey + t[1], cz = ez + t[2];
                if ((w.getBlockIfLoaded(cx, cy, cz) & 0xFF) != MarshintineGameApp.CHEST) continue;
                String k = MarshintineStorage.adopt(g.menu, MarshintineStorage.chestKey(cx, cy, cz));
                int[] ids = g.menu.chestIds.computeIfAbsent(k, q -> new int[27]), cnt = g.menu.chestCounts.computeIfAbsent(k, q -> new int[27]);
                if (bottleInto(ids, cnt)) {
                    h.honey = 0; setHomeBlock(w, h); dirty = true;
                    g.social.containerChanged(k);
                    MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.GLINT.ordinal(), ex + 0.5, ey + 1.0, ez + 0.5, 0, 0.5, 0, 0xF0B030, 0.9f, 1f);
                    MarshintineScripting.fire("honey_extracted", Map.of("x", (long) ex, "y", (long) ey, "z", (long) ez));
                    return true;
                }
            }
        }
        return false;
    }

    /** Swaps one glass bottle for a honey bottle in a chest, or with no bottles puts in three honeycomb. False when there's no room. */
    public static boolean bottleInto(int[] ids, int[] cnt) {
        int bottle = -1;
        for (int i = 0; i < ids.length; i++) if (ids[i] == GLASS_BOTTLE && cnt[i] > 0) { bottle = i; break; }
        if (bottle >= 0) {
            int dest = slotFor(ids, cnt, HONEY_BOTTLE, 1, 16);
            if (dest < 0 && cnt[bottle] == 1) dest = bottle;   // the bottle's own slot frees up
            if (dest < 0) return false;
            cnt[bottle]--; if (cnt[bottle] == 0) ids[bottle] = 0;
            if (ids[dest] == 0) { ids[dest] = HONEY_BOTTLE; cnt[dest] = 1; } else cnt[dest]++;
            return true;
        }
        int dest = slotFor(ids, cnt, HONEYCOMB, 3, 64);
        if (dest < 0) return false;
        if (ids[dest] == 0) { ids[dest] = HONEYCOMB; cnt[dest] = 3; } else cnt[dest] += 3;
        return true;
    }
    static int slotFor(int[] ids, int[] cnt, int id, int n, int max) {
        for (int i = 0; i < ids.length; i++) if (ids[i] == id && cnt[i] + n <= max) return i;
        for (int i = 0; i < ids.length; i++) if (ids[i] == 0 || cnt[i] == 0) { ids[i] = 0; cnt[i] = 0; return i; }
        return -1;
    }

    // ---- the player's hands ------------------------------------------------------------------------------------------------------
    /** Right-click: honey bottles, bee jars, harvesting, breeding. True when it did something. */
    public static boolean rightClick(MarshintineGameApp g) {
        int slot = g.selectedSlot, held = g.menu.invIds[slot] & 0xFFFF;
        InfiniteChunkWorld w = g.chunkWorld;
        if (held == HONEY_BOTTLE && g.menu.invCounts[slot] > 0) {   // drink
            g.hungerState.eat(6, 1.2f); g.playerHunger = g.hungerState.hunger; g.poisonTimer = 0f;
            g.consumeHeld(); g.menu.giveOrDrop(GLASS_BOTTLE, 1);
            SoundEngine.playPop(); g.swingTimer = 1f;
            MarshintineScripting.fire("honey_drunk", Map.of("hunger", (long) g.hungerState.hunger));
            return true;
        }
        MarshintineGameApp.MobEntity aimed = g.aimedMob(3.5);
        if (aimed != null && aimed.kind == BEE) {
            Bee b = state(aimed);
            if (held == BEE_JAR) {   // catch it
                g.mobs.remove(aimed); STATE.remove(aimed);
                g.consumeHeld(); g.menu.giveOrDrop(BEE_JAR_FULL, 1, jarTag(aimed.baby, b.nectar));
                SoundEngine.playPop(); g.swingTimer = 1f;
                MarshintineScripting.fire("bee_caught", Map.of());
                return true;
            }
            if (isFlowerItem(held) && !aimed.baby && b.breedWait <= 0f && b.anger <= 0f) {   // breed
                b.love = 30f; g.consumeHeld(); g.swingTimer = 1f;
                MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.GLINT.ordinal(), aimed.x, aimed.y + 0.4, aimed.z, 0, 0.6, 0, 0xFF7090, 1f, 1f);
                for (MarshintineGameApp.MobEntity o : g.mobs) {
                    if (o == aimed || o.kind != BEE || o.baby) continue;
                    Bee ob = state(o);
                    if (ob.love > 0f && dist(o.x, o.y, o.z, aimed.x, aimed.y, aimed.z) < 8) {
                        MarshintineGameApp.MobEntity baby = new MarshintineGameApp.MobEntity(BEE, (o.x + aimed.x) / 2, (o.y + aimed.y) / 2, (o.z + aimed.z) / 2);
                        baby.baby = true; baby.growTimer = BABY_GROW;
                        Bee bb = state(baby); bb.hasHome = b.hasHome; bb.hd = b.hd; bb.hx = b.hx; bb.hy = b.hy; bb.hz = b.hz;
                        g.mobs.add(baby); b.love = 0; ob.love = 0; b.breedWait = 300f; ob.breedWait = 300f;
                        MarshintineExperience.drop(baby.x, baby.y, baby.z, 1 + g.worldRng.nextInt(4), g.worldRng);
                        MarshintineScripting.fire("bee_bred", Map.of());
                        break;
                    }
                }
                return true;
            }
        }
        if (g.targetBlock == null) return false;
        int tx = g.targetBlock[0], ty = g.targetBlock[1], tz = g.targetBlock[2];
        int id = w.getBlockIfLoaded(tx, ty, tz) & 0xFF, meta = w.getMeta(tx, ty, tz);
        if (held == BEE_JAR_FULL) {   // release a bee: into the hive clicked, or into the air in front
            int tag = g.menu.invTags[slot];
            if (isHomeBlock(id, meta)) {
                Hive h = adopt(g.veil.dimension, tx, ty, tz, meta, g.worldRng);
                if (h.inside.size() >= MAX_BEES) { g.chat.addMessage("THIS HIVE IS FULL (THREE BEES)"); return true; }
                h.inside.add(new Resting(STAY_EMPTY * 0.5f, jarNectar(tag), jarBaby(tag))); dirty = true;
            } else {
                int[] at = g.placeBlock != null ? g.placeBlock : new int[]{tx, ty + 1, tz};
                MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(BEE, at[0] + 0.5, at[1] + 0.3, at[2] + 0.5);
                m.baby = jarBaby(tag); if (m.baby) m.growTimer = BABY_GROW; state(m).nectar = jarNectar(tag);
                g.mobs.add(m);
            }
            g.consumeHeld(); g.menu.giveOrDrop(BEE_JAR, 1);
            SoundEngine.playPop(); g.swingTimer = 1f;
            MarshintineScripting.fire("bee_released", Map.of());
            return true;
        }
        if (!isHomeBlock(id, meta)) return false;
        Hive h = adopt(g.veil.dimension, tx, ty, tz, meta, g.worldRng);
        boolean shears = held == SHEARS, bottle = held == GLASS_BOTTLE;
        if (!shears && !bottle) return false;
        if (h.honey < MAX_HONEY) { g.chat.addMessage("THE HIVE IS NOT FULL YET (HONEY " + h.honey + " OF " + MAX_HONEY + ")"); return true; }
        if (shears) {
            for (int i = 0; i < 3; i++) g.drops.add(new MarshintineGameApp.ItemDrop(HONEYCOMB, tx + 0.5 + front(meta)[0] * 0.7, ty + 0.5, tz + 0.5 + front(meta)[2] * 0.7));
            MarshintineToolWear.use(slot, 1);
        } else { g.consumeHeld(); g.menu.giveOrDrop(HONEY_BOTTLE, 1); }
        h.honey = 0; setHomeBlock(w, h); dirty = true;
        SoundEngine.playPop(); g.swingTimer = 1f;
        boolean quiet = calm(w, tx, ty, tz);
        if (!quiet) angerHive(g, h, true);
        MarshintineScripting.fire("honey_harvested", Map.of("calm", quiet, "shears", shears));
        if (quiet) MarshintineScripting.fire("honey_calm", Map.of());
        return true;
    }

    public static int jarTag(boolean baby, boolean nectar) { return 1 | (baby ? 2 : 0) | (nectar ? 4 : 0); }
    public static boolean jarBaby(int tag) { return (tag & 2) != 0; }
    public static boolean jarNectar(int tag) { return (tag & 4) != 0; }

    /** Every bee of a hive turns on the player: those outside, and (when {@code release}) those inside come out angry. */
    public static void angerHive(MarshintineGameApp g, Hive h, boolean release) {
        for (MarshintineGameApp.MobEntity m : g.mobs) {
            if (m.kind != BEE) continue;
            Bee b = state(m);
            if ((b.hasHome && b.hx == h.x && b.hy == h.y && b.hz == h.z) || dist(m.x, m.y, m.z, h.x + 0.5, h.y + 0.5, h.z + 0.5) < 6) if (!b.stung) b.anger = ANGER_TIME;
        }
        if (!release) return;
        int meta = g.chunkWorld.getMeta(h.x, h.y, h.z); int[] f = isHome(meta) ? front(meta) : new int[]{0, 1, 0};
        for (Resting r : h.inside) {
            MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(BEE, h.x + 0.5 + f[0] * 0.8, h.y + 0.5 + f[1] * 0.8, h.z + 0.5 + f[2] * 0.8);
            m.baby = r.baby; Bee b = state(m); b.anger = ANGER_TIME; b.hasHome = true; b.hd = h.dim; b.hx = h.x; b.hy = h.y; b.hz = h.z;
            g.mobs.add(m);
        }
        h.inside.clear(); dirty = true;
    }

    /** A bee was struck: it and the bees round it get angry. */
    public static void struck(MarshintineGameApp g, MarshintineGameApp.MobEntity m) {
        if (m.kind != BEE) return;
        for (MarshintineGameApp.MobEntity o : g.mobs) if (o.kind == BEE && dist(o.x, o.y, o.z, m.x, m.y, m.z) < 12) { Bee b = state(o); if (!b.stung) b.anger = ANGER_TIME; }
    }

    /** A block was broken (by hand or blast). Homes: Silk Touch keeps the colony in the item; otherwise the bees come out. */
    public static void broken(MarshintineGameApp g, int meta, int x, int y, int z) {
        if (!isHome(meta)) return;
        Hive h = HIVES.remove(key(g.veil.dimension, x, y, z));
        if (h == null) h = new Hive(g.veil.dimension, x, y, z, isNest(meta));
        boolean silk = byHand(g, x, y, z) && g.heldEnch(MarshintineEnchants.SILK_TOUCH) > 0;   // maintenance 2026-12-27: a blast never keeps the colony, whatever the player holds
        dirty = true;
        if (silk) {
            if (!g.creative) { MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(h.nest ? BEE_NEST : BEEHIVE, x + 0.5, y + 0.4, z + 0.5); d.tag = homeTag(h.inside, h.honey); g.drops.add(d); }
            if (!h.inside.isEmpty()) MarshintineScripting.fire("bees_moved", Map.of("bees", (long) h.inside.size()));
            return;
        }
        if (!h.nest && !g.creative) g.drops.add(new MarshintineGameApp.ItemDrop(BEEHIVE, x + 0.5, y + 0.4, z + 0.5));   // a nest crumbles; a hive comes away
        boolean quiet = calm(g.chunkWorld, x, y, z);
        HIVES.put(h.key(), h);   // so angerHive can release the bees (front taken from the old state)
        if (!quiet) angerHive(g, h, true);
        else for (Resting r : h.inside) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(BEE, x + 0.5, y + 0.5, z + 0.5); m.baby = r.baby; g.mobs.add(m); }
        HIVES.remove(h.key());
    }

    /** Maintenance 2026-12-27: the block being broken is the one the player is mining (not a blast elsewhere). */
    static boolean byHand(MarshintineGameApp g, int x, int y, int z) {
        int[] t = g.targetBlock;
        return t != null && t[0] == x && t[1] == y && t[2] == z;
    }

    /** A home's item tag: bees inside (0..3, with which carry nectar and which are babies) and its honey. */
    public static int homeTag(List<Resting> inside, int honey) {
        int t = 1 << 15 | (Math.min(MAX_BEES, inside.size()) & 3) | (Math.min(MAX_HONEY, honey) << 2);
        for (int i = 0; i < Math.min(MAX_BEES, inside.size()); i++) { if (inside.get(i).nectar) t |= 1 << (5 + i); if (inside.get(i).baby) t |= 1 << (8 + i); }
        return t;
    }
    public static int tagBees(int tag) { return (tag & (1 << 15)) == 0 ? 0 : tag & 3; }
    public static int tagHoney(int tag) { return (tag & (1 << 15)) == 0 ? 0 : (tag >> 2) & 7; }

    /** A home was placed: one carried with Silk Touch brings its bees and honey with it. */
    public static void placed(MarshintineGameApp g, int x, int y, int z, int meta, int tag) {
        if (!isHome(meta)) return;
        Hive h = new Hive(g.veil.dimension, x, y, z, isNest(meta));
        int n = tagBees(tag);
        for (int i = 0; i < n; i++) h.inside.add(new Resting(5f + i * 4f, (tag & (1 << (5 + i))) != 0, (tag & (1 << (8 + i))) != 0));
        h.honey = tagHoney(tag);
        HIVES.put(h.key(), h); dirty = true;
        setHomeBlock(g.chunkWorld, h);
    }

    // ---- honey blocks ---------------------------------------------------------------------------------------------------------
    public static boolean isHoney(InfiniteChunkWorld w, int x, int y, int z) { return (w.getBlockIfLoaded(x, y, z) & 0xFF) == STONE_HOST && w.getMeta(x, y, z) == S_HONEY; }
    static boolean slideTold;

    /**
     * The player against honey: slow on top of it, a weak jump from it, and a slow slide down its sides that ends any
     * fall. Returns {vx, vy, vz, resetFall (1/0)}.
     */
    public static double[] honey(InfiniteChunkWorld w, double px, double py, double pz, double vx, double vy, double vz, boolean onGround) {
        int fx = (int) Math.floor(px), fz = (int) Math.floor(pz);
        boolean on = isHoney(w, fx, (int) Math.floor(py - 0.08), fz);
        double reset = 0;
        if (on) { vx *= 0.4; vz *= 0.4; if (vy > 3) vy *= 0.5; }
        else if (!onGround && vy < 0) {
            double r = 0.36;
            int by = (int) Math.floor(py + 0.5);
            boolean side = isHoney(w, (int) Math.floor(px + r), by, fz) || isHoney(w, (int) Math.floor(px - r), by, fz) || isHoney(w, fx, by, (int) Math.floor(pz + r)) || isHoney(w, fx, by, (int) Math.floor(pz - r));
            if (side) {
                vy = Math.max(vy, -1.0); reset = 1;   /* v0.1.151 a slow, even slide, as in Minecraft */
                if (!slideTold) { slideTold = true; MarshintineScripting.fire("honey_slide", Map.of()); }
                if (Math.random() < 0.15) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.GENERIC.ordinal(), px, py + 0.4, pz, 0, -0.4, 0, 0xE8A020, 0.4f, 0.8f);
            }
        }
        return new double[]{vx, vy, vz, reset};
    }

    // ---- crafting --------------------------------------------------------------------------------------------------------------
    public static int[] recipe(int[] g, int h, int w) {
        if (g == null) return null;
        final int P = 10, C = HONEYCOMB, G = 26, B = GLASS_BOTTLE, H = HONEY_BOTTLE, HB = HONEY_BLOCK, IRON = 85, CH = MarshintineGameApp.CHEST;
        if (h == 3 && w == 3 && Arrays.equals(g, new int[]{P, P, P, C, C, C, P, P, P})) return new int[]{BEEHIVE, 1};
        if (h == 2 && w == 3 && Arrays.equals(g, new int[]{G, 0, G, 0, G, 0})) return new int[]{GLASS_BOTTLE, 3};
        if (h == 2 && w == 2 && Arrays.equals(g, new int[]{H, H, H, H})) return new int[]{HONEY_BLOCK, 1};
        if (h == 2 && w == 2 && Arrays.equals(g, new int[]{C, C, C, C})) return new int[]{HONEYCOMB_BLOCK, 1};
        if (h == 2 && w == 2 && Arrays.equals(g, new int[]{BEESWAX, BEESWAX, BEESWAX, BEESWAX})) return new int[]{BEESWAX_BLOCK, 1};
        if (h == 3 && w == 3 && Arrays.equals(g, new int[]{0, B, 0, B, HB, B, 0, B, 0})) return new int[]{HONEY_BOTTLE, 4};
        if (h == 3 && w == 3 && Arrays.equals(g, new int[]{0, G, 0, G, C, G, 0, G, 0})) return new int[]{BEE_JAR, 1};
        if (h == 3 && w == 3 && Arrays.equals(g, new int[]{IRON, B, IRON, P, CH, P, P, P, P})) return new int[]{HONEY_EXTRACTOR, 1};
        return null;
    }

    // ---- worldgen -------------------------------------------------------------------------------------------------------------
    static boolean nestBiome(BiomeProvider.Biome b) {
        return b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.LOWLANDS || b == BiomeProvider.Biome.SILVER_BIRCH_GLADE;
    }
    /** v0.1.151 (generation 171): wild nests in the heather moors and the woods too, a little rarer in the woods. */
    public static final int WIDER_NEST_VERSION = 171;
    static boolean heathOrWood(BiomeProvider.Biome b) {
        return b == BiomeProvider.Biome.HEATHER_MOORLAND || b == BiomeProvider.Biome.AUTUMN_WOODS || b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND
                || b == BiomeProvider.Biome.REDWOOD_FOREST || b == BiomeProvider.Biome.ROSEWOOD_FOREST || b == BiomeProvider.Biome.MOSSY_TANGLEWOOD;
    }
    /** Nest chance out of 32 for a tree in this biome (0 = none). */
    static int nestChance(BiomeProvider.Biome b, int gen) {
        if (gen < NEST_GEN_VERSION) return 0;
        if (nestBiome(b)) return 2;
        if (gen >= WIDER_NEST_VERSION && heathOrWood(b)) return b == BiomeProvider.Biome.HEATHER_MOORLAND ? 2 : 1;
        return 0;
    }

    /**
     * After a tree grows in the meadows, the lowlands or a birch glade: about one tree in twenty (generation 170 and up) has
     * a bee nest hung on its trunk just under the leaves, its mouth facing out. Decided by a hash, so nothing else moves.
     */
    public static boolean maybeNest(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s, BiomeProvider.Biome b, int lx, int surf, int lz) {
        int chance = s == null ? 0 : nestChance(b, s.genVersion);
        if (chance <= 0) return false;
        long h = MarshintineNoise.hash(seed ^ 0xBEE5L, c.cx * 16 + lx, c.cz * 16 + lz);
        if ((h & 31) >= chance) return false;   // 2 in 32 in the meadows and moors, 1 in 32 in the woods
        int top = surf;
        while (c.get(lx, top + 1, lz) == (byte) 4) top++;   // the trunk (timber log)
        if (top - surf < 3) return false;
        int y = top - 2;
        int side = (int) ((h >>> 8) & 3);
        int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        for (int k = 0; k < 4; k++) {
            int[] d = dirs[(side + k) & 3];
            int nx = lx + d[0], nz = lz + d[1];
            if (nx < 0 || nx > 15 || nz < 0 || nz > 15 || c.get(nx, y, nz) != 0) continue;
            int facing = d[1] == 1 ? 0 : d[0] == 1 ? 3 : d[1] == -1 ? 2 : 1;   // the mouth looks away from the trunk
            c.set(nx, y, nz, (byte) STONE_HOST); c.setMeta(nx, y, nz, homeState(true, facing, 0));
            return true;
        }
        return false;
    }

    // ---- blocks and art --------------------------------------------------------------------------------------------------------
    public static int[] cubeTile(int meta, int dir) {
        if (isHome(meta)) {
            boolean nest = isNest(meta), f = full(meta);
            if (dir == 0) return MarshintineAtlasExt.tile(nest ? T_NEST_TOP : T_HIVE_TOP);
            if (dir == 1) return MarshintineAtlasExt.tile(nest ? T_NEST_BOTTOM : T_HIVE_TOP);
            if (dir == MarshintinePumpkins.faceDir(facing(meta))) return MarshintineAtlasExt.tile(nest ? (f ? T_NEST_FRONT_HONEY : T_NEST_FRONT) : (f ? T_HIVE_FRONT_HONEY : T_HIVE_FRONT));
            return MarshintineAtlasExt.tile(nest ? T_NEST_SIDE : T_HIVE_SIDE);
        }
        return switch (meta) {
            case S_HONEY -> MarshintineAtlasExt.tile(T_HONEY);
            case S_COMB -> MarshintineAtlasExt.tile(T_COMB);
            case S_WAX -> MarshintineAtlasExt.tile(T_WAX);
            case S_EXTRACTOR -> MarshintineAtlasExt.tile(dir <= 1 ? T_EXTRACTOR_TOP : T_EXTRACTOR_SIDE);
            default -> null;
        };
    }
    /** Homes drop through {@link #broken} (they carry their bees); the rest drop themselves. */
    public static int dropFor(int meta) {
        if (isHome(meta)) return 0;
        return switch (meta) { case S_HONEY -> HONEY_BLOCK; case S_COMB -> HONEYCOMB_BLOCK; case S_WAX -> BEESWAX_BLOCK; case S_EXTRACTOR -> HONEY_EXTRACTOR; default -> 0; };
    }

    static int rgb(int r, int g, int b) { return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b); }
    static int argb(int a, int r, int g, int b) { return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b); }
    static int clamp(int v) { return v < 0 ? 0 : Math.min(255, v); }
    static double n(int x, int y, int s) { long h = MarshintineNoise.hash(0x5EEDL + s, x, y); return ((h >>> 11) & 0xFFFF) / 65535.0; }

    /** Woven papery nest wall: tan and brown bands with fibres. */
    static int[] nestSide16(boolean front, boolean honey) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double band = Math.sin(y * 1.3 + Math.sin(x * 0.7) * 0.8);
            double nn = n(x, y, 1);
            int v = (int) (170 + band * 22 + nn * 18);
            t[y * 16 + x] = rgb(v, (int) (v * 0.74), (int) (v * 0.42));
            if (y == 0 || y == 15) t[y * 16 + x] = rgb(112, 78, 40);
        }
        if (front) {
            for (int y = 9; y <= 12; y++) for (int x = 5; x <= 10; x++) {
                boolean hole = (y >= 10 && y <= 11 && x >= 6 && x <= 9) || (y == 9 && x >= 7 && x <= 8) || (y == 12 && x >= 7 && x <= 8);
                if (hole) t[y * 16 + x] = rgb(36, 22, 12);
                else if (Math.abs(x - 7.5) <= 2.6) t[y * 16 + x] = rgb(140, 98, 50);
            }
            if (honey) for (int[] d : new int[][]{{6, 13}, {6, 14}, {9, 13}, {9, 14}, {9, 15}, {7, 13}, {4, 12}, {11, 12}, {11, 13}}) t[d[1] * 16 + d[0]] = rgb(240, 168, 30);
        }
        return t;
    }
    static int[] nestTop16(boolean bottom) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double r = Math.hypot(x - 7.5, y - 7.5);
            double ring = Math.sin(r * 1.9);
            int v = (int) ((bottom ? 140 : 182) + ring * 18 + n(x, y, 2) * 16);
            t[y * 16 + x] = rgb(v, (int) (v * 0.73), (int) (v * 0.4));
            if (r < 1.6) t[y * 16 + x] = rgb(120, 84, 42);
        }
        return t;
    }
    static int plank(int x, int y, int s) {
        double grain = Math.sin(x * 0.9 + n(0, y / 4, s) * 6) * 0.5 + 0.5;
        int v = (int) (176 + grain * 22 + n(x, y, s) * 14);
        if (y % 4 == 3) v -= 46;
        return rgb(v, (int) (v * 0.77), (int) (v * 0.5));
    }
    /** A wooden hive: horizontal boards, a dark frame. */
    static int[] hiveSide16(boolean front, boolean honey) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = plank(x, y, 3);
            if (x == 0 || x == 15 || y == 0 || y == 15) c = rgb(110, 78, 46);
            t[y * 16 + x] = c;
        }
        if (front) {
            for (int x = 4; x <= 11; x++) { t[9 * 16 + x] = rgb(92, 64, 36); t[11 * 16 + x] = rgb(92, 64, 36); }
            for (int x = 5; x <= 10; x++) t[10 * 16 + x] = rgb(30, 20, 12);   // the entrance slot
            for (int x = 3; x <= 12; x++) t[12 * 16 + x] = rgb(150, 112, 66);   // the landing board
            if (honey) {
                for (int[] d : new int[][]{{3, 4}, {4, 4}, {5, 5}, {11, 4}, {12, 4}, {12, 5}, {6, 13}, {6, 14}, {9, 13}, {9, 14}, {9, 15}, {4, 6}, {12, 6}}) t[d[1] * 16 + d[0]] = rgb(242, 172, 34);
                for (int x = 5; x <= 10; x++) t[10 * 16 + x] = rgb(196, 120, 20);
            }
        }
        return t;
    }
    static int[] hiveTop16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = plank(y, x, 4);
            if (x == 0 || x == 15 || y == 0 || y == 15) c = rgb(110, 78, 46);
            if ((x == 2 || x == 13) && y > 1 && y < 14) c = rgb(124, 88, 52);
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** A honey block: a clear amber rim round a deeper amber heart. */
    static int[] honey16() {
        // v0.1.151: the clear outer skin, see-through amber with a brighter rim and a highlight (drawn in the see-through pass)
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean rim = x == 0 || x == 15 || y == 0 || y == 15;
            double sheen = (x + y) < 9 ? 1 : 0;
            int r = rim ? 250 : 238, g = rim ? 184 : 158, b = rim ? 52 : 30;
            g += (int) (n(x, y, 5) * 12) + (int) (sheen * 18); r = Math.min(255, r + (int) (sheen * 8));
            int a = rim ? 200 : 120 + (int) (n(x, y, 15) * 18);
            if (x == 3 && y >= 3 && y <= 6 || y == 3 && x >= 3 && x <= 6) { r = 255; g = 240; b = 160; a = 220; }   // a highlight
            t[y * 16 + x] = argb(a, r, g, b);
        }
        return t;
    }
    /** v0.1.151: the honey block's core: deeper amber, still a little see-through, with slow bubbles. */
    static int[] honeyCore16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = n(x / 3, y / 3, 21);
            int r = (int) (214 + d * 20), g = (int) (118 + d * 26), b = (int) (14 + d * 10);
            boolean bubble = (x == 5 && y == 10) || (x == 11 && y == 4) || (x == 9 && y == 12) || (x == 3 && y == 4);
            if (bubble) { r = 252; g = 214; b = 110; }
            t[y * 16 + x] = argb(bubble ? 230 : 200, r, g, b);
        }
        return t;
    }
    /** Honeycomb: hexagonal cells, golden walls round darker amber honey. */
    static int[] comb16(boolean wax) {
        // a staggered grid of cell centres that wraps at the tile's edges; walls where two cells meet
        int[] t = new int[256];
        double[][] centres = new double[16][];
        int k = 0;
        for (int row = 0; row < 4; row++) for (int col = 0; col < 4; col++) centres[k++] = new double[]{col * 4 + (row % 2) * 2 + 1.5, row * 4 + 1.5};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d1 = 99, d2 = 99;
            for (double[] c : centres) {
                double dx = Math.abs(x - c[0]), dy = Math.abs(y - c[1]);
                dx = Math.min(dx, 16 - dx); dy = Math.min(dy, 16 - dy);
                double d = Math.sqrt(dx * dx + dy * dy * 1.3);
                if (d < d1) { d2 = d1; d1 = d; } else if (d < d2) d2 = d;
            }
            boolean wall = d2 - d1 < 0.85;
            int c;
            if (wax) { int v = (int) (234 + n(x, y, 6) * 12 - (wall ? 22 : 0)); c = rgb(v, (int) (v * 0.88), (int) (v * 0.55)); }
            else if (wall) c = rgb((int) (248 + n(x, y, 7) * 7), (int) (196 + n(x, y, 7) * 20), 70);
            else { double deep = Math.min(1, d1 / 2.2); c = rgb((int) (230 - deep * 30), (int) (150 - deep * 40), (int) (30 - deep * 10)); }
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** The Honey Extractor: a riveted iron box with a honey window and a brass tap. */
    static int[] extractor16(boolean top) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int v = (int) (128 + n(x, y, 9) * 18);
            int c = rgb(v, v + 4, v + 10);
            if (x == 0 || x == 15 || y == 0 || y == 15) c = rgb(70, 72, 80);
            if ((x == 2 || x == 13) && (y == 2 || y == 13)) c = rgb(200, 204, 212);   // rivets
            if (!top && x >= 4 && x <= 11 && y >= 3 && y <= 8) c = (y <= 4) ? rgb(250, 214, 110) : rgb(232, 150, 26);   // the honey window
            if (!top && x >= 7 && x <= 8 && y >= 9 && y <= 13) c = rgb(214, 170, 70);   // the tap
            if (!top && y == 13 && x >= 6 && x <= 9) c = rgb(184, 140, 50);
            if (top && (x % 3 == 1) && y > 2 && y < 13) c = rgb(60, 62, 70);   // a grate
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_NEST_TOP, nestTop16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_NEST_BOTTOM, nestTop16(true));
        MarshintinePumpkins.put(sheet, w, cell, T_NEST_SIDE, nestSide16(false, false));
        MarshintinePumpkins.put(sheet, w, cell, T_NEST_FRONT, nestSide16(true, false));
        MarshintinePumpkins.put(sheet, w, cell, T_NEST_FRONT_HONEY, nestSide16(true, true));
        MarshintinePumpkins.put(sheet, w, cell, T_HIVE_TOP, hiveTop16());
        MarshintinePumpkins.put(sheet, w, cell, T_HIVE_SIDE, hiveSide16(false, false));
        MarshintinePumpkins.put(sheet, w, cell, T_HIVE_FRONT, hiveSide16(true, false));
        MarshintinePumpkins.put(sheet, w, cell, T_HIVE_FRONT_HONEY, hiveSide16(true, true));
        MarshintinePumpkins.put(sheet, w, cell, T_HONEY, honey16());
        MarshintinePumpkins.put(sheet, w, cell, T_HONEY_CORE, honeyCore16());   /* v0.1.151 */
        MarshintinePumpkins.put(sheet, w, cell, T_COMB, comb16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_WAX, comb16(true));
        MarshintinePumpkins.put(sheet, w, cell, T_EXTRACTOR_SIDE, extractor16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_EXTRACTOR_TOP, extractor16(true));
    }

    static int[] bottle16(int fill) {
        int[] t = new int[256];
        for (int y = 2; y < 16; y++) for (int x = 3; x < 13; x++) {
            boolean neck = y < 6, body = y >= 6;
            int half = neck ? (y < 3 ? 2 : 1) : (y < 8 ? 3 + (y - 6) : y > 13 ? 4 : 5);
            if (Math.abs(x - 7.5) > half + 0.5) continue;
            boolean edge = Math.abs(x - 7.5) > half - 0.5 || y == 15 || y == 2;
            int c = edge ? argb(255, 190, 214, 226) : argb(110, 210, 232, 244);
            if (y == 2) c = rgb(150, 110, 70);   // the cork
            if (fill != 0 && body && y >= 8 && !edge) c = fill;
            if (fill != 0 && body && y >= 8 && !edge && x == 6 && y < 12) c = rgb(255, 226, 120);
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static int[] icon16(int id) {
        int[] c = new int[256];
        switch (id) {
            case BEE_NEST -> MarshintineAtlasExt.cube(c, nestTop16(false), nestSide16(true, false));
            case BEEHIVE -> MarshintineAtlasExt.cube(c, hiveTop16(), hiveSide16(true, false));
            case HONEY_BLOCK -> MarshintineAtlasExt.cube(c, honey16(), honey16());
            case HONEYCOMB_BLOCK -> MarshintineAtlasExt.cube(c, comb16(false), comb16(false));
            case BEESWAX_BLOCK -> MarshintineAtlasExt.cube(c, comb16(true), comb16(true));
            case HONEY_EXTRACTOR -> MarshintineAtlasExt.cube(c, extractor16(true), extractor16(false));
            case GLASS_BOTTLE -> c = bottle16(0);
            case HONEY_BOTTLE -> c = bottle16(rgb(236, 156, 24));
            case HONEYCOMB -> {   // a broken piece of comb
                int[] comb = comb16(false);
                for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) if (Math.abs(x - 7.5) + Math.abs(y - 7.5) * 0.9 < 7.2) c[y * 16 + x] = comb[y * 16 + x];
            }
            case BEESWAX -> {   // a rounded bar of pale wax
                for (int y = 5; y < 12; y++) for (int x = 2; x < 14; x++) {
                    boolean corner = (x == 2 || x == 13) && (y == 5 || y == 11);
                    if (corner) continue;
                    int v = (int) (236 - (y - 5) * 6 + n(x, y, 10) * 8);
                    c[y * 16 + x] = y == 5 ? rgb(255, 246, 200) : rgb(v, (int) (v * 0.86), (int) (v * 0.5));
                }
            }
            case BEE_JAR, BEE_JAR_FULL -> {
                for (int y = 3; y < 15; y++) for (int x = 3; x < 13; x++) {
                    boolean edge = x == 3 || x == 12 || y == 14 || y == 3;
                    c[y * 16 + x] = y <= 4 ? rgb(150, 110, 70) : edge ? argb(255, 190, 214, 226) : argb(90, 210, 232, 244);
                }
                if (id == BEE_JAR_FULL) {
                    for (int y = 8; y <= 11; y++) for (int x = 6; x <= 10; x++) c[y * 16 + x] = ((x - 6) % 2 == 0) ? rgb(240, 194, 52) : rgb(40, 30, 20);
                    c[7 * 16 + 7] = argb(200, 230, 240, 255); c[7 * 16 + 9] = argb(200, 230, 240, 255); c[9 * 16 + 5] = rgb(30, 20, 14);
                }
            }
            default -> { return null; }
        }
        return c;
    }

    // ---- the bee's looks (mob sheet tiles 140..147) ---------------------------------------------------------------------------
    public static int texel(int t, int x, int y, double nn) {
        return switch (t) {
            case M_STRIPES -> {   // fuzzy gold and black bands running round the abdomen
                boolean black = (x / 3) % 2 == 1;
                int fuzz = (int) (nn * 26);
                yield black ? rgb(34 + fuzz / 3, 26 + fuzz / 3, 20) : rgb(236 - fuzz, 188 - fuzz, 52);
            }
            case M_FUZZ -> { int f = (int) (nn * 30); yield rgb(214 - f, 162 - f, 64 - f / 2); }   // the thorax's tawny fur
            case M_FACE -> {   // the face between the eyes: fur, mandibles at the bottom
                int f = (int) (nn * 24);
                if (y >= 12 && (x == 5 || x == 6 || x == 9 || x == 10)) yield rgb(60, 40, 24);
                yield rgb(196 - f, 146 - f, 60);
            }
            case M_EYE -> {   // a big compound eye: glossy black with a facet sheen and a highlight
                boolean facet = (x + y) % 3 == 0;
                boolean shine = x >= 3 && x <= 5 && y >= 3 && y <= 5;
                yield shine ? rgb(200, 210, 230) : facet ? rgb(44, 40, 56) : rgb(18, 14, 24);
            }
            case M_WING -> {   // see-through, veined
                boolean vein = x == 3 || y == 4 || y == 10 || (x == 9 && y < 10) || Math.abs(x - y) == 6;
                boolean edge = x == 0 || x == 15 || y == 0 || y == 15;
                yield vein || edge ? argb(220, 120, 130, 150) : argb(90, 220, 236, 255);
            }
            case M_LEG -> rgb((int) (40 + nn * 18), (int) (30 + nn * 12), 22);
            case M_STING -> y < 8 ? rgb(54, 40, 30) : rgb(20, 16, 12);
            case M_POLLEN -> rgb((int) (240 + nn * 15), (int) (150 + nn * 30), 30);
            default -> rgb(255, 0, 255);
        };
    }

    /**
     * The bee: a striped abdomen with its sting, a furred thorax, a round head with two great compound eyes, a face and
     * mandibles, two antennae with clubbed tips, two pairs of veined wings beating fast, and three pairs of jointed legs
     * that tuck up in flight (the hind ones carry pollen baskets when it has been to a flower). Angry bees glare red-eyed.
     * Front is -Z. About half a block long.
     */
    public static void draw(MarshintineGameApp.MobEntity m) {
        Bee b = STATE.get(m);
        boolean angry = b != null && b.anger > 0 && !b.stung, nectar = b != null && b.nectar, stung = b != null && b.stung;
        float beat = (float) Math.sin(m.walkPhase * 1.0) * 38f;
        float bob = (float) Math.sin(m.walkPhase * 0.08) * 0.03f;
        glTranslatef(0, 0.12f + bob, 0);
        if (angry) glRotatef(8f, 1, 0, 0);   // nose down, diving
        // abdomen: a striped box and a smaller tail end
        MarshintineHostileModels.box(-0.115f, 0.0f, 0.02f, 0.115f, 0.22f, 0.27f, M_STRIPES);
        MarshintineHostileModels.box(-0.085f, 0.03f, 0.27f, 0.085f, 0.19f, 0.33f, M_STRIPES);
        if (!stung) MarshintineHostileModels.box(-0.012f, 0.09f, 0.33f, 0.012f, 0.115f, 0.39f, M_STING);
        // thorax
        MarshintineHostileModels.box(-0.1f, 0.03f, -0.1f, 0.1f, 0.22f, 0.03f, M_FUZZ);
        // head with face and eyes
        MarshintinePassiveMobs.boxT(-0.09f, 0.04f, -0.24f, 0.09f, 0.2f, -0.1f, M_FUZZ, M_FUZZ, M_FACE, M_FUZZ, M_FUZZ);
        int eye = angry ? MarshintinePassiveMobs.T_EYE_RED : M_EYE;
        MarshintineHostileModels.box(-0.105f, 0.07f, -0.23f, -0.075f, 0.17f, -0.13f, eye);
        MarshintineHostileModels.box(0.075f, 0.07f, -0.23f, 0.105f, 0.17f, -0.13f, eye);
        // antennae: a stalk and a club each, swaying
        float sway = (float) Math.sin(m.walkPhase * 0.03) * 10f;
        for (int sd = -1; sd <= 1; sd += 2) {
            glPushMatrix(); glTranslatef(sd * 0.04f, 0.19f, -0.22f); glRotatef(-35f + sway * sd, 1, 0, 0); glRotatef(sd * 18f, 0, 0, 1);
            MarshintineHostileModels.box(-0.008f, 0f, -0.008f, 0.008f, 0.1f, 0.008f, M_LEG);
            MarshintineHostileModels.box(-0.016f, 0.09f, -0.022f, 0.016f, 0.12f, 0.01f, M_LEG);
            glPopMatrix();
        }
        // legs: three pairs under the thorax, tucked back in flight
        for (int pair = 0; pair < 3; pair++) {
            float lz = -0.07f + pair * 0.06f;
            for (int sd = -1; sd <= 1; sd += 2) {
                glPushMatrix(); glTranslatef(sd * 0.07f, 0.04f, lz); glRotatef(30f + pair * 8f, 1, 0, 0); glRotatef(sd * 15f, 0, 0, 1);
                MarshintineHostileModels.box(-0.01f, -0.09f, -0.01f, 0.01f, 0f, 0.01f, M_LEG);
                if (pair == 2 && nectar) MarshintineHostileModels.box(-0.022f, -0.08f, -0.018f, 0.022f, -0.04f, 0.022f, M_POLLEN);   // pollen baskets
                glPopMatrix();
            }
        }
        // wings: two pairs, see-through, beating
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        for (int sd = -1; sd <= 1; sd += 2) {
            glPushMatrix(); glTranslatef(sd * 0.05f, 0.22f, -0.04f); glRotatef(sd * beat, 0, 0, 1);
            MarshintineHostileModels.box(sd < 0 ? -0.24f : 0f, 0f, -0.04f, sd < 0 ? 0f : 0.24f, 0.004f, 0.13f, M_WING);   // fore wing
            glPopMatrix();
            glPushMatrix(); glTranslatef(sd * 0.05f, 0.215f, 0.05f); glRotatef(sd * beat * 0.85f, 0, 0, 1);
            MarshintineHostileModels.box(sd < 0 ? -0.16f : 0f, 0f, 0f, sd < 0 ? 0f : 0.16f, 0.004f, 0.11f, M_WING);   // hind wing
            glPopMatrix();
        }
        glDepthMask(true); glDisable(GL_BLEND);
    }
}
