package xyz.etworks.marshintine;

/**
 * v0.1.95: wolf packs get their own spawn path.
 *
 * Before this, wolves only came from the general wildlife roll, which ran only while fewer than twelve
 * creatures were loaded (sheep and cattle herds usually filled that) and only in two rare biomes.
 * Now a pack roll runs every few seconds on its own, in any wooded or snowy biome, until a few
 * wild wolves are about.
 */
public final class MarshintineWolfPacks {
    private MarshintineWolfPacks() {}

    /** Seconds between pack rolls. */
    public static final float ROLL_SECONDS = 6f;
    /** One roll in this many places a pack, when the spot qualifies. */
    public static final int ONE_IN = 3;
    /** No new pack while this many wild wolves are loaded. */
    public static final int MAX_WILD = 4;
    /** No new pack while this many creatures of any kind are loaded. */
    public static final int MAX_MOBS = 26;

    /** Biomes where wolf packs roam. */
    public static boolean wolfBiome(BiomeProvider.Biome b) {
        if (b == null) return false;
        switch (b) {
            case OLD_GROWTH_WOODLAND: case SNOWY_WOODLAND: case SNOWY_SPRUCE_FOREST: case MOSSY_TANGLEWOOD:
            case REDWOOD_FOREST: case AUTUMN_WOODS: case ROSEWOOD_FOREST: case SILVER_BIRCH_GLADE:
            case MOUNTAIN_FOREST_EDGE: case SNOWY_TUNDRA: case CRIMSON_GOLD_AUTUMN:
                return true;
            default:
                return false;
        }
    }

    /** Ground a wolf may stand on: grass, dirt, snow, stone, gravel, sand or moss, never water or lava. */
    public static boolean groundOk(int id) {
        return id == 1 || id == 2 || id == 3 || id == 57 || id == 94 || id == 98
                || id == MarshintineItemRegistry.HIGHLAND_SNOW;
    }

    /** Pack size for a roll value in 0..2: two to four wolves. */
    public static int packSize(int roll) { return 2 + Math.floorMod(roll, 3); }
}
