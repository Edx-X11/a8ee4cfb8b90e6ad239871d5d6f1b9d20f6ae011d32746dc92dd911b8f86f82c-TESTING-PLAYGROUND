package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.7 fireworks: Firework Stars and Firework Rockets, their flight and their bursts.
 *
 * <p>A star's look and a rocket's flight live in the item tag:
 * <pre>
 *   bits 0..4  colours: 1 Heather Purple, 2 Berry Red, 4 Sulfur Yellow, 8 Rose Pink, 16 Sea Cyan
 *   bit 5      twinkle (Glow Dust)       bit 6 large ball (Feather)       bit 7 star shape (Rose Crystal Shard)
 *   bits 8..9  flight 1..3 (Sulfur Crystals in the rocket)                bit 10 the rocket carries a star
 * </pre>
 * Recipes (shapeless, any grid): Star = 1 Sulfur Crystal + 1..5 dyes (+ Glow Dust / Feather / Rose Crystal Shard);
 * Rocket = 1 Paper + 1..3 Sulfur Crystals (+ 1 Firework Star) gives 3 rockets.
 */
public final class MarshintineFireworks {
    public MarshintineFireworks() {}

    public static final int ROSE_PINK_DYE = 282, SEA_CYAN_DYE = 283, STAR = 284, ROCKET = 285;
    public static final int TWINKLE = 32, LARGE = 64, SHAPE_STAR = 128, HAS_STAR = 1024;
    static final int SULFUR = 196, PAPER = 143, GLOW_DUST = 185, FEATHER = 142, SHARD = 186;
    static final int[] DYES = {216, 217, 218, ROSE_PINK_DYE, SEA_CYAN_DYE};
    public static final String[] COLOUR_NAMES = {"HEATHER PURPLE", "BERRY RED", "SULFUR YELLOW", "ROSE PINK", "SEA CYAN"};
    public static final float[][] RGB = {{0.66f, 0.40f, 0.86f}, {0.86f, 0.16f, 0.22f}, {1.0f, 0.86f, 0.22f}, {1.0f, 0.55f, 0.72f}, {0.30f, 0.90f, 0.92f}};

    public static int flight(int tag) { return Math.max(1, (tag >> 8) & 3); }

    /** Shapeless firework recipes over a crafting grid; returns {id, count, tag} or null. Tags are those of the grid slots. */
    public static int[] craft(int[] grid, int[] tags) {
        int sulfur = 0, paper = 0, stars = 0, starTag = 0, colours = 0, twinkle = 0, large = 0, shape = 0, other = 0;
        for (int i = 0; i < grid.length; i++) {
            int id = grid[i];
            if (id == 0) continue;
            if (id == SULFUR) sulfur++;
            else if (id == PAPER) paper++;
            else if (id == STAR) { stars++; starTag = tags == null || i >= tags.length ? 0 : tags[i]; }
            else if (id == GLOW_DUST) twinkle++;
            else if (id == FEATHER) large++;
            else if (id == SHARD) shape++;
            else {
                int d = dyeIndex(id);
                if (d < 0) other++; else colours |= 1 << d;
            }
        }
        if (other > 0) return null;
        if (paper == 1 && sulfur >= 1 && sulfur <= 3 && stars <= 1 && colours == 0 && twinkle + large + shape == 0) {
            int tag = (sulfur << 8) | (stars == 1 ? HAS_STAR | (starTag & 0xFF) : 0);
            return new int[]{ROCKET, 3, tag};
        }
        if (paper == 0 && stars == 0 && sulfur == 1 && colours != 0 && twinkle <= 1 && large <= 1 && shape <= 1) {
            int tag = colours | (twinkle > 0 ? TWINKLE : 0) | (large > 0 ? LARGE : 0) | (shape > 0 ? SHAPE_STAR : 0);
            return new int[]{STAR, 1, tag};
        }
        return null;
    }

    static int dyeIndex(int id) { for (int i = 0; i < DYES.length; i++) if (DYES[i] == id) return i; return -1; }

    /** A short description of a star or rocket for the tooltip. */
    public static String describe(int id, int tag) {
        StringBuilder sb = new StringBuilder();
        if (id == ROCKET) { sb.append("FLIGHT ").append(flight(tag)); if ((tag & HAS_STAR) == 0) return sb.toString(); sb.append(" - "); }
        for (int i = 0; i < 5; i++) if ((tag & (1 << i)) != 0) sb.append(COLOUR_NAMES[i]).append(' ');
        if ((tag & LARGE) != 0) sb.append("LARGE ");
        if ((tag & SHAPE_STAR) != 0) sb.append("STAR-SHAPED ");
        if ((tag & TWINKLE) != 0) sb.append("TWINKLING ");
        return sb.toString().trim();
    }

    // ------------------------------------------------------------------------------------------
    // Flight and bursts
    // ------------------------------------------------------------------------------------------

    public static final class Rocket {
        public double x, y, z, vx, vy, vz; public float life; public final int tag; public float age;
        public Rocket(int tag, double x, double y, double z, double vx, double vy, double vz) {
            this.tag = tag; this.x = x; this.y = y; this.z = z; this.vx = vx; this.vy = vy; this.vz = vz;
            this.life = 0.55f + 0.45f * flight(tag) + (float) ((x * 13 + z * 7) % 1 + 1) % 1 * 0.2f;
        }
    }

    public static final class Spark {
        public double x, y, z, vx, vy, vz; public float life, max, r, g, b; public boolean twinkle, trail;
    }

    public final List<Rocket> rockets = new ArrayList<>();
    public final List<Spark> sparks = new ArrayList<>();
    /** Light of the last burst (0..1), fading; the game brightens the sky and nearby entities with it. */
    public float flash;
    public float[] flashRgb = {1, 1, 1};
    /** Bursts this tick {x, y, z} (for the sound). */
    public final List<double[]> bursts = new ArrayList<>();
    private final Random rng = new Random(0xF12EL);
    public static final int MAX_SPARKS = 3000;

    public void launch(int tag, double x, double y, double z, double vx, double vy, double vz) {
        rockets.add(new Rocket(tag, x, y, z, vx * 0.3 + (rng.nextDouble() - 0.5) * 0.6, 6 + vy, vz * 0.3 + (rng.nextDouble() - 0.5) * 0.6));
    }

    public void tick(float dt) {
        bursts.clear();
        flash = Math.max(0, flash - dt * 2.2f);
        for (Iterator<Rocket> it = rockets.iterator(); it.hasNext(); ) {
            Rocket r = it.next();
            r.age += dt;
            r.vy = Math.min(26, r.vy + 22 * dt);
            r.x += r.vx * dt; r.y += r.vy * dt; r.z += r.vz * dt;
            if (sparks.size() < MAX_SPARKS) {   // smoke trail
                Spark s = new Spark(); s.x = r.x; s.y = r.y; s.z = r.z; s.vx = (rng.nextDouble() - 0.5) * 0.4; s.vy = -1; s.vz = (rng.nextDouble() - 0.5) * 0.4;
                s.life = s.max = 0.5f; s.r = s.g = s.b = 0.9f; s.trail = true; sparks.add(s);
            }
            if (r.age >= r.life) { it.remove(); burst(r); }
        }
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark s = it.next();
            s.life -= dt;
            if (s.life <= 0) { it.remove(); continue; }
            double drag = Math.pow(0.35, dt);
            s.vx *= drag; s.vy = s.vy * drag - (s.trail ? 0 : 3.5 * dt); s.vz *= drag;
            s.x += s.vx * dt; s.y += s.vy * dt; s.z += s.vz * dt;
        }
    }

    /** The explosion of a rocket: a ball (or a five-pointed star) of sparks in the star's colours. */
    public void burst(Rocket r) {
        bursts.add(new double[]{r.x, r.y, r.z});
        int tag = r.tag;
        if ((tag & HAS_STAR) == 0) return;   // a plain rocket just pops
        List<float[]> cols = new ArrayList<>();
        for (int i = 0; i < 5; i++) if ((tag & (1 << i)) != 0) cols.add(RGB[i]);
        if (cols.isEmpty()) cols.add(new float[]{1, 1, 1});
        boolean large = (tag & LARGE) != 0, star = (tag & SHAPE_STAR) != 0, tw = (tag & TWINKLE) != 0;
        double speed = large ? 14 : 8;
        int n = large ? 220 : 120;
        for (int i = 0; i < n && sparks.size() < MAX_SPARKS; i++) {
            double dx, dy, dz;
            if (star) {   // points of a five-pointed star in a vertical plane facing a random way
                double a = i * Math.PI * 2 / n, k = 0.55 + 0.45 * Math.pow(Math.abs(Math.cos(a * 2.5)), 6);
                double face = (r.tag * 0.37) % Math.PI;
                dx = Math.cos(a) * k * Math.cos(face); dz = Math.cos(a) * k * Math.sin(face); dy = Math.sin(a) * k;
            } else {
                double u = rng.nextDouble() * 2 - 1, th = rng.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u);
                dx = s * Math.cos(th); dy = u; dz = s * Math.sin(th);
            }
            Spark sp = new Spark();
            sp.x = r.x; sp.y = r.y; sp.z = r.z;
            double v = speed * (0.85 + rng.nextDouble() * 0.3);
            sp.vx = dx * v; sp.vy = dy * v; sp.vz = dz * v;
            float[] c = cols.get(i % cols.size());
            sp.r = c[0]; sp.g = c[1]; sp.b = c[2];
            sp.life = sp.max = (large ? 2.0f : 1.5f) + rng.nextFloat() * 0.4f;
            sp.twinkle = tw;
            sparks.add(sp);
        }
        flash = 1f;
        flashRgb = cols.get(0);
    }

    /** Is a spark drawn this frame (twinkling sparks blink near the end of their life)? */
    public static boolean visible(Spark s, float time) {
        if (!s.twinkle || s.life > s.max * 0.5f) return true;
        return ((int) ((time + s.x * 3 + s.z * 5) * 14)) % 2 == 0;
    }
}
