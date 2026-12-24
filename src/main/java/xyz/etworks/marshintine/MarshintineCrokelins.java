package xyz.etworks.marshintine;

/**
 * v0.1.103 the Crokelins: stretches of the Sky where the isles crowd together and stand tall.
 *
 * <p>The Sky is divided into regions {@link #REGION} blocks across; about three in ten hold a Crokelin field, strongest
 * at its heart and fading out towards its rim. Inside one:</p>
 * <ul>
 *   <li>isles only grow on every third layer, but nine cells in ten hold one, so they crowd shoulder to shoulder;</li>
 *   <li>each is a <b>Crokelin</b>: a massive pillar of rock up to 115 blocks deep, its sides falling sheer, its top
 *       stepped up into ledges and terraces as much as 25 blocks above its rim;</li>
 *   <li>and because the layers are spaced out, one Crokelin never grows into the next one down.</li>
 * </ul>
 * The rock of a Crokelin's walls carries the Sky's usual ores, so a field is the richest mining in the Sky. The isles
 * keep their biomes, trees, waterfalls and structures. Only realms generated at version 158 or later have them.
 */
public final class MarshintineCrokelins {
    private MarshintineCrokelins() {}

    public static final int VERSION = 158;
    public static final int REGION = 640;
    /** A field's reach from its heart, and the share of regions that hold one. */
    public static final double REACH = 300, CHANCE = 0.30;
    public static final int MAX_DEPTH = 115, MAX_RISE = 25, EVERY = 3;
    public static final double DENSITY = 0.90;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** The heart of the field in region (rx, rz), or null. */
    public static int[] heart(long seed, int rx, int rz) {
        if (rx == 0 && rz == 0) return null;   // the world's middle stays open, round the home isle
        long h = MarshintineSky.hash(seed ^ 0xC20CEL, rx, rz, 11);
        if (MarshintineSky.unit(h) >= CHANCE) return null;
        int m = (int) (REACH * 0.35);
        return new int[]{rx * REGION + m + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 1)) * (REGION - 2 * m)),
                rz * REGION + m + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 2)) * (REGION - 2 * m))};
    }

    /** How strongly a point lies in a Crokelin field: 0 outside, rising smoothly to 1 at a field's heart. */
    public static double strength(long seed, int x, int z) {
        if (!on() || Math.hypot(x, z) < 260) return 0;   // never round the home isle
        if (MarshintineShatteredTower.distance(seed, x, z) < 550) return 0;   /* v0.1.106 nor round the tower */
        if (MarshintineYemoraFortress.distance(seed, x, z) < 400) return 0;   /* v0.1.111 nor round the fortress */
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        double best = 0;
        for (int ax = rx - 1; ax <= rx + 1; ax++) for (int az = rz - 1; az <= rz + 1; az++) {
            int[] c = heart(seed, ax, az);
            if (c == null) continue;
            double d = Math.hypot(x - c[0], z - c[1]) / REACH;
            if (d < 1) best = Math.max(best, 1 - d * d * (3 - 2 * d));
        }
        return best;
    }

    /** True where the field is strong enough to raise Crokelins. */
    public static boolean in(double s) { return s >= 0.25; }

    /** Inside a field, only every third layer grows isles. */
    public static boolean layerGrows(int layer) { return layer % EVERY == 0; }

    /** The chance a cell holds an isle on a growing layer: up to nine in ten at the heart. */
    public static double density(double s) { return 0.52 + (DENSITY - 0.52) * Math.min(1, (s - 0.25) / 0.5); }

    /** How deep a Crokelin hangs, for this strength and a 0..1 roll. */
    public static int depth(double s, double u) {
        double k = Math.min(1, (s - 0.25) / 0.6);
        return (int) Math.round(55 + (MAX_DEPTH - 55) * (0.55 * k + 0.45 * u * k + (1 - k) * 0.2 * u));
    }

    /** How far its terraced top rises above its rim. */
    public static int rise(double s, double u) { return Math.max(1, (int) Math.round(MAX_RISE * Math.min(1, (s - 0.25) / 0.6) * (0.5 + 0.5 * u))); }

    /** A Crokelin's column: sheer walls, a deep central root, and a top stepped into ledges. {bottom, top} */
    static int[] column(MarshintineSky.Isle i, double t, int x, int z, int top) {
        double ledge = Math.max(0, Math.min(1, (1 - t) * 1.7 + 0.15 * MarshintineSky.noise(i.salt() + 61, x / 6.0, z / 6.0)));
        int step = (int) Math.floor(ledge * i.rise() / 4.0) * 4;   // four-block steps
        top += step;
        double hang = i.depth() * (0.58 + 0.42 * (1 - Math.pow(t, 1.6))) * (0.9 + 0.15 * MarshintineSky.noise(i.salt() + 67, x / 5.0, z / 5.0));
        return new int[]{top - Math.max(4, (int) Math.round(hang)), top};
    }
}
