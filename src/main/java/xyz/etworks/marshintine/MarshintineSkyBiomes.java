package xyz.etworks.marshintine;

/**
 * v0.1.94: the Sky's 24 biomes.
 *
 * <p>The Sky is built from the Highlands' own grass, dirt and stone; what makes one stretch of it differ from another
 * is its biome. Biomes are laid out in broad cells (about 420 blocks across, jittered), so whole groups of isles share
 * one, and the grass and leaf colours blend smoothly from one biome into the next the way the Highlands' do.</p>
 *
 * <p>Each biome sets the grass and leaf colours, the trees (Highland oak tinted to the biome, or pale Skyroot), how
 * often a stream spills off an isle's edge, whether its isles rise into mountains (and how high), and snow.</p>
 */
public final class MarshintineSkyBiomes {
    private MarshintineSkyBiomes() {}

    /** Tree kinds. */
    public static final int OAK = 0, SKYROOT = 1, NONE = 2, BLOSSOM = 3;

    /**
     * One biome: name, grass and leaf colours (0..1), trees and how many (per 7-block grid cell), waterfall chance per
     * isle, mountain height (0 for none), snow above this height over the isle's base (0 for none), flowers.
     */
    public record Biome(String name, float[] grass, float[] leaf, int trees, float treeChance, float falls, int mountain, int snow, float flowers, int style) { }

    /** Isle styles: plain grass, ash (grey Ash over basalt), slack (rusted, cinder-dark), moss (mossy, mushrooms and melons), lakes, shattered. */
    public static final int PLAIN = 0, ASH = 1, SLACK = 2, MOSS = 3, LAKES = 4, SHATTERED = 5;

    static float[] c(int rgb) { return new float[]{((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f}; }

    public static final Biome[] ALL = {
        new Biome("ROLLING BAA FIELDS",       c(0x8FE07A), c(0x6FC85E), OAK,     0.04f, 0.25f, 0,   0,  0.08f, PLAIN),
        new Biome("CLOUDBERRY HEATH",         c(0xB08ACF), c(0x8A6AA8), OAK,     0.08f, 0.15f, 0,   0,  0.10f, PLAIN),
        new Biome("GOLDEN STEPPE",            c(0xE3CF6A), c(0xC8B24E), NONE,    0.00f, 0.10f, 0,   0,  0.03f, PLAIN),
        new Biome("AURORA GLADE",             c(0x6FE0C8), c(0x4CC0B0), SKYROOT, 0.30f, 0.30f, 0,   0,  0.05f, PLAIN),
        new Biome("ROSEPETAL ISLES",          c(0xF2A6C8), c(0xF08AB8), BLOSSOM, 0.22f, 0.20f, 0,   0,  0.14f, PLAIN),
        new Biome("SKY MOUNTAINS",            c(0xA8D0A0), c(0x88B890), SKYROOT, 0.08f, 0.15f, 160, 70, 0.02f, PLAIN),
        new Biome("SUNSPIRE HIGHLANDS",       c(0xE8A048), c(0xD08838), OAK,     0.10f, 0.20f, 110, 0,  0.04f, PLAIN),
        new Biome("SLUMBERING WOODS",         c(0x4E9A5A), c(0x3E8048), OAK,     0.60f, 0.30f, 0,   0,  0.03f, PLAIN),
        new Biome("FLOATING LAKES OF RANDOLF",c(0x5CC0A8), c(0x48A890), OAK,     0.10f, 0.85f, 0,   0,  0.05f, LAKES),
        new Biome("LAVENDER DRIFT",           c(0xC4A8F0), c(0xA88ADC), SKYROOT, 0.15f, 0.20f, 0,   0,  0.12f, PLAIN),
        new Biome("CRACKED ASHHEAP",          c(0x9A9690), c(0x7A7670), NONE,    0.00f, 0.00f, 40,  0,  0.00f, ASH),
        new Biome("SILVERLEAF",               c(0xB8C8B8), c(0xC8D8D0), SKYROOT, 0.28f, 0.25f, 0,   0,  0.04f, PLAIN),
        new Biome("JADE TERRACES",            c(0x48B888), c(0x389C70), OAK,     0.16f, 0.45f, 45,  0,  0.05f, PLAIN),
        new Biome("MOONMOSS",                 c(0xC8DCF8), c(0xA8C4F0), SKYROOT, 0.18f, 0.20f, 0,   0,  0.06f, PLAIN),
        new Biome("AMBER WILDS",              c(0xE0B048), c(0xC89030), OAK,     0.24f, 0.20f, 0,   0,  0.05f, PLAIN),
        new Biome("CORAL REACH",              c(0xF08868), c(0xE87058), BLOSSOM, 0.14f, 0.30f, 0,   0,  0.08f, PLAIN),
        new Biome("WILLOWMERE",               c(0xA8D85A), c(0x90C048), OAK,     0.26f, 0.90f, 0,   0,  0.05f, LAKES),
        new Biome("STARFALL BARRENS",         c(0x7A6A9A), c(0x5E4E80), NONE,    0.00f, 0.05f, 0,   0,  0.00f, SHATTERED),
        new Biome("SHATTERED ECHOHILL",       c(0x8C9AA0), c(0x6E7C84), SKYROOT, 0.06f, 0.15f, 70,  0,  0.02f, SHATTERED),
        new Biome("BLOOMSPIRE",               c(0x9AE868), c(0x7ED050), BLOSSOM, 0.20f, 0.30f, 30,  0,  0.22f, PLAIN),
        new Biome("DUSKGLOW",                 c(0x6A5CC8), c(0x5A4CB0), SKYROOT, 0.20f, 0.20f, 0,   0,  0.06f, PLAIN),
        new Biome("MOSSY MELONS AND MUSHROOM FIELDS", c(0x6CB850), c(0x58A040), OAK, 0.06f, 0.40f, 0, 0, 0.18f, MOSS),
        new Biome("CORRODED SLACK",           c(0x8A5A3A), c(0x6E4A30), NONE,    0.00f, 0.10f, 30,  0,  0.00f, SLACK),
        new Biome("MOUNTAINS OF MADNESS",     c(0x56605A), c(0x40504A), SKYROOT, 0.05f, 0.30f, 230, 110,0.00f, PLAIN),
    };

    public static final int STARFALL = 17, SKY_MOUNTAINS = 5, MADNESS = 23, ECHOHILL = 18;
    static final int CELL = 420;

    static long mix(long v) { return MarshintineSky.mix(v); }
    static double unit(long h) { return MarshintineSky.unit(h); }

    /** The biome index at a point (nearest jittered cell centre). */
    public static int at(long seed, double x, double z) {
        int gx = (int) Math.floor(x / CELL), gz = (int) Math.floor(z / CELL);
        double best = Double.MAX_VALUE; int pick = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            long h = MarshintineSky.hash(seed ^ 0xB10E5L, gx + dx, gz + dz, 0);
            double cx = (gx + dx + 0.15 + 0.7 * unit(h)) * CELL, cz = (gz + dz + 0.15 + 0.7 * unit(mix(h + 1))) * CELL;
            double d = (cx - x) * (cx - x) + (cz - z) * (cz - z);
            if (d < best) { best = d; pick = (int) Long.remainderUnsigned(mix(h + 2), ALL.length); }
        }
        return pick;
    }

    public static Biome biome(long seed, double x, double z) { return ALL[at(seed, x, z)]; }

    /** Grass colour blended over the neighbourhood, so biomes fade into each other (as the Highlands' do). */
    public static float[] blendedGrass(long seed, int x, int z) { return blend(seed, x, z, true); }
    public static float[] blendedLeaf(long seed, int x, int z) { return blend(seed, x, z, false); }

    static float[] blend(long seed, int x, int z, boolean grass) {
        float r = 0, g = 0, b = 0; int n = 0;
        for (int dx = -48; dx <= 48; dx += 24) for (int dz = -48; dz <= 48; dz += 24) {
            float[] c = grass ? ALL[at(seed, x + dx, z + dz)].grass() : ALL[at(seed, x + dx, z + dz)].leaf();
            r += c[0]; g += c[1]; b += c[2]; n++;
        }
        return new float[]{r / n, g / n, b / n};
    }
}
