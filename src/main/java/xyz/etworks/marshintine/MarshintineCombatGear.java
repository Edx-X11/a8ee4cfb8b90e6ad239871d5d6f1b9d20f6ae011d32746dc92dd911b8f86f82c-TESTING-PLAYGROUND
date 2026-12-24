package xyz.etworks.marshintine;

/**
 * Armour, shields and the Sea Harpoon (Alpha v0.1.6).
 *
 * <ul>
 *   <li>Four armour slots (helmet, chestplate, leggings, boots). Each piece gives its {@code armorProtection} in armour
 *       points (shown as half-icons on the 10-icon armour bar); every point takes 4% off damage from mobs, arrows and
 *       blasts, up to 80% at 20 points. Falling, drowning, starving and suffocating ignore armour.</li>
 *   <li>Holding right-click with a shield raises it: hits from the front are blocked (iron: all of the damage,
 *       wooden: two thirds) and walking slows to sneaking speed.</li>
 *   <li>The Sea Harpoon is a strong melee weapon that can also be thrown (right-click); it flies true underwater.</li>
 * </ul>
 */
public final class MarshintineCombatGear {
    private MarshintineCombatGear() {}

    public static final int HELMET = 0, CHEST = 1, LEGS = 2, BOOTS = 3;
    public static final int WOODEN_SHIELD = 271, IRON_SHIELD = 272, SEA_HARPOON = 270;
    public static final float PER_POINT = 0.04f, MAX_POINTS = 20f;

    /** Which armour slot an item goes in, or -1. */
    public static int slotOf(int id) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        if (d == null || !"ARMOR".equals(d.toolClass)) return -1;
        if (id == MarshintineEloyion.WINGS) return CHEST;   /* v0.1.110 the wings go on the back */
        String k = d.key;
        if (k.endsWith("_helmet") || k.endsWith("_helm")) return HELMET;
        if (k.endsWith("_chestplate")) return CHEST;
        if (k.endsWith("_leggings")) return LEGS;
        if (k.endsWith("_boots")) return BOOTS;
        return -1;
    }

    /** v0.1.93: the colour a worn piece shows on the inventory model, by its set. */
    public static int colourOf(int id) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        String k = d == null ? "" : d.key;
        if (k.startsWith("iron_")) return 0xC8CDD4;
        if (k.startsWith("gold_")) return 0xE8C24A;
        if (k.startsWith("rose_crystal_") || k.startsWith("rose_glass")) return 0xF08AB8;
        if (k.startsWith("wool_")) return 0xE6DFD2;
        if (k.startsWith("leather_")) return 0x8A5A34;
        if (k.startsWith("corundum_trimmed_")) return 0xB8323C;
        if (k.startsWith("voidsilver_")) return 0x6E5AA8;
        if (k.startsWith("astral_")) return 0xA8C0EC;   /* v0.1.97 */
        if (k.startsWith("harvesters_")) return 0xD8B860;   /* v0.1.110 */
        if (k.startsWith("eloyion_")) return 0xF4F2E8;
        if (k.startsWith("miners_lantern")) return 0x9A7A48;
        return 0x9A9AA4;
    }

    public static float points(int[] armor) {
        float p = 0;
        for (int id : armor) { MarshintineItemRegistry.ItemDef d = id > 0 ? MarshintineItemRegistry.get(id) : null; if (d != null) p += d.armorProtection; }
        return Math.min(MAX_POINTS, p);
    }

    /** Damage left after armour. */
    public static float reduce(float dmg, float points) { return dmg * (1f - PER_POINT * Math.min(MAX_POINTS, points)); }

    public static boolean isShield(int id) { return id == WOODEN_SHIELD || id == IRON_SHIELD; }

    /** Fraction of a frontal hit a raised shield stops. */
    public static float blockFraction(int id) { return id == IRON_SHIELD ? 1f : id == WOODEN_SHIELD ? 2f / 3f : 0f; }

    /** True when the attacker at (ax, az) is in front of a player at (px, pz) looking along yaw (degrees). */
    public static boolean inFront(double px, double pz, double yaw, double ax, double az) {
        double r = Math.toRadians(yaw), lx = Math.sin(r), lz = -Math.cos(r);
        double dx = ax - px, dz = az - pz, l = Math.hypot(dx, dz);
        if (l < 1e-6) return true;
        return (dx * lx + dz * lz) / l > 0.2;
    }

    /** A thrown harpoon. */
    public static final class Harpoon {
        public double x, y, z, vx, vy, vz; public float age; public boolean stuck; public int durability;
        public Harpoon(double x, double y, double z, double vx, double vy, double vz) { this.x = x; this.y = y; this.z = z; this.vx = vx; this.vy = vy; this.vz = vz; }
    }

    public static final double THROW_SPEED = 22, WATER_DRAG = 0.15, GRAVITY = 14;

    /** Steps a thrown harpoon; returns true when it hit something solid this step. */
    public static boolean step(Harpoon h, InfiniteChunkWorld w, float dt) {
        if (h.stuck) { h.age += dt; return false; }
        h.age += dt;
        boolean wet = MarshintinePassiveMobs.wetAt(w, h.x, h.y, h.z);
        h.vy -= (wet ? GRAVITY * 0.2 : GRAVITY) * dt;
        if (wet) { double d = Math.exp(-WATER_DRAG * dt); h.vx *= d; h.vy *= d; h.vz *= d; }   // flies true underwater
        double nx = h.x + h.vx * dt, ny = h.y + h.vy * dt, nz = h.z + h.vz * dt;
        byte b = w.getBlockIfLoaded((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz));
        if (MarshintineBlockProps.hasCollision(b) && b != 6) { h.stuck = true; return true; }
        h.x = nx; h.y = ny; h.z = nz;
        return false;
    }
}
