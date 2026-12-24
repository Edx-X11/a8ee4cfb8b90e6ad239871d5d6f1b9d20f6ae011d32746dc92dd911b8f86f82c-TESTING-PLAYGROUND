package xyz.etworks.marshintine;

/**
 * v0.1.102 Aerclouds: two new kinds of cloud in the Sky's cloud banks.
 *
 * <ul>
 *   <li><b>Springcloud</b> (state 110, blue): land on it and it throws you back up, higher the harder you fell, never
 *       less than about five blocks. Sneak to land on it softly. A landing on it never hurts.</li>
 *   <li><b>Driftcloud</b> (state 111, pale gold): its warmth holds the air above it. Fall towards one and you sink the
 *       last eight blocks like a feather, at no more than three blocks a second, and land unhurt.</li>
 * </ul>
 * About one bank in eight is a Springcloud and one in twelve a Driftcloud (only in realms made at version 157 or
 * later). Each can be dug with the hand and placed again, and both can be crafted: four Cloudbank and a Zephyrite make
 * four Springcloud, four Cloudbank and a Sunshard make four Driftcloud.
 */
public final class MarshintineAerclouds {
    private MarshintineAerclouds() {}

    public static final int VERSION = 157;
    static final int HOST = MarshintineStates114.STONE_HOST;
    public static final int S_SPRING = 110, S_DRIFT = 111;
    public static final int T_SPRING = 187, T_DRIFT = 188;
    public static final int SPRING = 554, DRIFT = 555;
    public static final int FIRST_ITEM = SPRING, LAST_ITEM = DRIFT;
    /** The least upward speed a Springcloud gives, its cap, and how much of the fall it gives back. */
    public static final double MIN_BOUNCE = 17.0, MAX_BOUNCE = 30.0, GIVE_BACK = 0.85;
    /** How far above a Driftcloud its warmth reaches, and how fast you may fall through it. */
    public static final int DRIFT_REACH = 8;
    public static final double DRIFT_FALL = 3.0;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    public static boolean is(int meta) { return meta == S_SPRING || meta == S_DRIFT; }
    public static boolean spring(int id, int meta) { return (id & 0xFF) == HOST && meta == S_SPRING; }
    public static boolean drift(int id, int meta) { return (id & 0xFF) == HOST && meta == S_DRIFT; }

    /** Which cloud a bank is made of: S_SPRING, S_DRIFT, or the plain cloud. */
    public static int bankKind(long h) {
        if (!on()) return MarshintineSky.S_CLOUD;
        double u = MarshintineSky.unit(MarshintineSky.mix(h + 7));
        return u < 0.125 ? S_SPRING : u < 0.208 ? S_DRIFT : MarshintineSky.S_CLOUD;
    }

    /**
     * Landing on a Springcloud: the upward speed it gives for a landing at this (downward) speed, or 0 when it gives
     * none (sneaking, or barely moving).
     */
    public static double bounceVy(double vy, boolean sneaking) {
        if (sneaking || vy > -1.0) return 0;
        return Math.min(MAX_BOUNCE, Math.max(MIN_BOUNCE, -vy * GIVE_BACK));
    }

    /** The fall speed allowed with a Driftcloud this many blocks below (or none within reach: the speed unchanged). */
    public static double driftVy(double vy, int blocksAbove) {
        if (blocksAbove < 0 || blocksAbove > DRIFT_REACH || vy >= -DRIFT_FALL) return vy;
        return -DRIFT_FALL;
    }

    /**
     * How many blocks above a Driftcloud the feet are (0 = standing on it), or -1 if none lies within reach below.
     * {@code at} gives the block at a height in the player's column as id | meta << 8; the first solid thing below
     * decides.
     */
    public static int driftBelow(java.util.function.IntUnaryOperator at, int feetY) {
        for (int k = 0; k <= DRIFT_REACH; k++) {
            int v = at.applyAsInt(feetY - 1 - k);
            if ((v & 0xFF) == 0) continue;
            return (v & 0xFF) == HOST && (v >>> 8) == S_DRIFT ? k : -1;
        }
        return -1;
    }

    // ------------------------------------------------------------------ blocks

    public static int[] cubeTile(int meta, int dir) {
        int t = meta == S_SPRING ? T_SPRING : meta == S_DRIFT ? T_DRIFT : -1;
        return t < 0 ? null : MarshintineAtlasExt.tile(t);
    }

    public static int dropFor(int meta) { return meta == S_SPRING ? SPRING : meta == S_DRIFT ? DRIFT : 0; }

    /** Four Cloudbank and a Zephyrite make four Springcloud; four Cloudbank and a Sunshard make four Driftcloud. */
    public static int[] recipe(int[] p, int h, int w) {
        int cloud = 0, zeph = 0, sun = 0, other = 0;
        for (int v : p) { if (v == 0) continue; if (v == MarshintineSky.CLOUD) cloud++; else if (v == MarshintineSky.ZEPHYRITE) zeph++; else if (v == MarshintineSky.SUNSHARD) sun++; else other++; }
        if (other > 0 || cloud != 4) return null;
        if (zeph == 1 && sun == 0) return new int[]{SPRING, 4};
        if (sun == 1 && zeph == 0) return new int[]{DRIFT, 4};
        return null;
    }

    // ------------------------------------------------------------------ art

    static int px(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }

    /** Cloud billows in a tint, with a brighter rim of light on the puffs. */
    static int[] puff(int base, int rim, int salt) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double b = Math.sin(x * 0.9 + Math.sin(y * 0.8) * 1.5) * Math.cos(y * 0.95 + x * 0.25);
            int g = px(x, y, salt);
            t[y * 16 + x] = b > 0.55 ? MarshintineSky.col(rim, g, 2) : MarshintineSky.col(base, g, 4);
        }
        return t;
    }
    static int[] springArt() { return puff(0xA8D4F8, 0xE4F4FF, 81); }
    static int[] driftArt() { return puff(0xF6E4AE, 0xFFF8E2, 82); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_SPRING, springArt());
        MarshintinePumpkins.put(sheet, w, cell, T_DRIFT, driftArt());
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case SPRING -> MarshintineAtlasExt.cube(t, springArt(), springArt());
            case DRIFT -> MarshintineAtlasExt.cube(t, driftArt(), driftArt());
            default -> { return null; }
        }
        return t;
    }
}
