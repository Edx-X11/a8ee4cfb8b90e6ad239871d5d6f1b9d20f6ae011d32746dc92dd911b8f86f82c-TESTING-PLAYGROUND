package xyz.etworks.marshintine;

public final class BiomeProvider {
    public enum Biome {
        //  name                      grass rgb             height trees heather berries snowAbove baa coo
        HIGHLAND_MEADOWS("HIGHLAND MEADOWS", 0.42f, 0.78f, 0.35f, 1.0, 140, 0.05, 0.010, NO_SNOW, 1.0, 1.0),
        ROSEWOOD_FOREST("ROSEWOOD FOREST", 0.32f, 0.66f, 0.30f, 1.15, 22, 0.04, 0.010, NO_SNOW, 0.4, 0.4),
        AUTUMN_WOODS("AUTUMN MAPLE WOODS", 0.78f, 0.56f, 0.24f, 1.10, 26, 0.03, 0.012, NO_SNOW, 0.4, 0.5),
        REDWOOD_FOREST("GIANT REDWOOD FOREST", 0.28f, 0.58f, 0.28f, 1.35, 34, 0.03, 0.008, NO_SNOW, 0.2, 0.3),
        MISTY_LOCHS("MISTY LOCHS", 0.38f, 0.72f, 0.44f, 0.55, 240, 0.04, 0.008, NO_SNOW, 0.6, 0.8),
        SNOWY_CRAGS("SNOWY CRAG PEAKS", 0.52f, 0.68f, 0.56f, 1.85, 320, 0.01, 0.0, NO_SNOW, 0.3, 0.2),
        // v0.1.4 land biomes (temperature x humidity x continentalness x river noise)
        WINDSWEPT_CRAGS("WINDSWEPT CRAGS", 0.46f, 0.62f, 0.40f, 2.25, 110, 0.03, 0.0, 140, 0.6, 0.2),
        SLEEPY_VALLEY("SLEEPY VALLEY", 0.50f, 0.80f, 0.34f, 0.30, 420, 0.30, 0.030, NO_SNOW, 3.0, 3.0),
        OLD_GROWTH_WOODLAND("OLD GROWTH WOODLAND", 0.26f, 0.52f, 0.26f, 1.20, 9, 0.12, 0.015, NO_SNOW, 0.3, 0.5),
        SNOWY_TUNDRA("SNOWY TUNDRA", 0.62f, 0.74f, 0.70f, 0.45, 700, 0.01, 0.0, ALWAYS_SNOW, 0.4, 0.2),
        SNOWY_SHORE("SNOWY SHORE", 0.60f, 0.72f, 0.68f, 0.3, 0, 0.0, 0.0, ALWAYS_SNOW, 0.0, 0.0),
        FROZEN_RIVER("FROZEN RIVER", 0.58f, 0.72f, 0.66f, 0.3, 0, 0.0, 0.0, ALWAYS_SNOW, 0.0, 0.0, 0.48f, 0.64f, 0.90f, false, false),
        SNOWY_WOODLAND("SNOWY WOODLAND", 0.55f, 0.70f, 0.62f, 0.90, 8, 0.02, 0.0, ALWAYS_SNOW, 0.2, 0.2),
        VALLEY_RIVER("VALLEY RIVER", 0.40f, 0.76f, 0.38f, 0.3, 0, 0.0, 0.0, NO_SNOW, 0.0, 0.0, 0.30f, 0.56f, 0.90f, false, false),
        // Ocean biomes: temperature x depth. Water tint is the colour multiplied into the water tile.
        FROZEN_SEA("FROZEN SEA", 0.52f, 0.68f, 0.56f, 0.6, 9999, 0.56f, 0.70f, 0.86f, false),
        DEEP_FROZEN_SEA("DEEP FROZEN SEA", 0.52f, 0.68f, 0.56f, 0.6, 9999, 0.42f, 0.55f, 0.78f, true),
        COLD_SEA("ICEBERG SEA", 0.48f, 0.70f, 0.52f, 0.6, 9999, 0.40f, 0.58f, 0.86f, false),
        DEEP_COLD_SEA("DEEP ICEBERG SEA", 0.48f, 0.70f, 0.52f, 0.6, 9999, 0.30f, 0.45f, 0.80f, true),
        TEMPERATE_SEA("TEMPERATE SEA", 0.42f, 0.76f, 0.38f, 0.6, 9999, 0.32f, 0.56f, 0.92f, false),
        DEEP_TEMPERATE_SEA("DEEP TEMPERATE SEA", 0.42f, 0.76f, 0.38f, 0.6, 9999, 0.22f, 0.40f, 0.84f, true),
        TROPICAL_SEA("TROPICAL SEA", 0.40f, 0.82f, 0.32f, 0.6, 9999, 0.26f, 0.80f, 0.88f, false),
        DEEP_TROPICAL_SEA("DEEP TROPICAL SEA", 0.40f, 0.82f, 0.32f, 0.6, 9999, 0.16f, 0.52f, 0.86f, true),
        CORAL_SEA("CORAL SEA", 0.40f, 0.82f, 0.32f, 0.6, 9999, 0.30f, 0.86f, 0.84f, false),
        DEEP_CORAL_SEA("DEEP CORAL SEA", 0.40f, 0.82f, 0.32f, 0.6, 9999, 0.18f, 0.58f, 0.84f, true),
        // v0.1.6 land biomes (appended so saved ordinals and data arrays keep their meaning)
        PEAT_BOG("PEAT BOG", 0.36f, 0.44f, 0.20f, 0.25, 70, 0.10, 0.004, NO_SNOW, 0.2, 0.2, 0.30f, 0.36f, 0.17f, false, false),   // visual polish: darker olive
        FUNGAL_ISLE("FUNGAL ISLE", 0.56f, 0.50f, 0.62f, 0.6, 0, 0.0, 0.0, NO_SNOW, 0.0, 0.0),
        GOLDEN_DUNES("GOLDEN DUNES", 0.76f, 0.70f, 0.36f, 0.7, 0, 0.0, 0.0, NO_SNOW, 0.0, 0.0),
        MOSSY_TANGLEWOOD("MOSSY TANGLEWOOD", 0.30f, 0.72f, 0.22f, 1.25, 5, 0.02, 0.04, NO_SNOW, 0.1, 0.2),
        GLACIAL_PEAKS("GLACIAL PEAKS", 0.60f, 0.72f, 0.74f, 2.6, 0, 0.0, 0.0, ALWAYS_SNOW, 0.0, 0.0),
        // v0.1.14 biomes (appended; generated only in realms made with v0.1.14 or later, see MarshintineWorld114)
        BASALT_CAUSEWAY("BASALT CAUSEWAY", 0.40f, 0.64f, 0.36f, 0.6, 0, 0.02, 0.0, NO_SNOW, 0.2, 0.1),
        HEATHER_MOORLAND("HEATHER & GORSE MOORLAND", 0.56f, 0.60f, 0.32f, 0.9, 0, 0.32, 0.01, NO_SNOW, 1.6, 0.8),
        SILVER_BIRCH_GLADE("SILVER BIRCH GLADE", 0.74f, 0.72f, 0.28f, 0.8, 14, 0.03, 0.02, NO_SNOW, 1.4, 0.4),
        SULFUR_SPRINGS("THERMAL SULFUR SPRINGS", 0.58f, 0.60f, 0.30f, 0.5, 0, 0.0, 0.0, NO_SNOW, 0.0, 0.0),
        DEEP_KELP_FOREST("DEEP KELP FOREST", 0.42f, 0.76f, 0.38f, 0.6, 9999, 0.22f, 0.50f, 0.66f, false),
        // v0.1.18 biomes (appended; generated only in realms made with v0.1.18 or later, see MarshintineBiomes118)
        ALPINE_CLOUD_PEAKS("ALPINE CLOUD-PEAKS", 0.50f, 0.66f, 0.52f, 2.2, 0, 0.0, 0.0, NO_SNOW, 0.3, 0.0),
        CRIMSON_GOLD_AUTUMN("CRIMSON & GOLD AUTUMN HIGHLANDS", 0.70f, 0.62f, 0.30f, 1.0, 6, 0.05, 0.05, NO_SNOW, 1.0, 0.6),
        PETRIFIED_SEA_ARCHES("PETRIFIED SEA-ARCH COAST", 0.46f, 0.66f, 0.40f, 0.6, 0, 0.02, 0.0, NO_SNOW, 0.3, 0.1),
        LUMINOUS_MOSS_GROTTO("LUMINOUS MOSS GROTTO", 0.30f, 0.66f, 0.40f, 0.8, 18, 0.0, 0.02, NO_SNOW, 0.2, 0.2),
        OBSIDIAN_ASHLANDS("OBSIDIAN ASHLANDS", 0.52f, 0.50f, 0.44f, 0.7, 0, 0.0, 0.0, NO_SNOW, 0.0, 0.0),
        SKYWARD_ARCHIPELAGO("SKYWARD ARCHIPELAGO", 0.42f, 0.74f, 0.40f, 0.9, 24, 0.10, 0.02, NO_SNOW, 1.2, 0.5),
        // v0.1.57 biomes (appended; generated only in realms made with v0.1.57 or later, see MarshintineBiomes157)
        SNOWY_SPRUCE_FOREST("SNOWY SPRUCE FOREST", 0.48f, 0.66f, 0.56f, 1.15, 3, 0.0, 0.004, ALWAYS_SNOW, 0.2, 0.2),
        MOUNTAIN_FOREST_EDGE("MOUNTAIN FOREST EDGE", 0.34f, 0.60f, 0.36f, 1.75, 6, 0.03, 0.008, 150, 0.5, 0.3),
        EXTREME_HILLS("EXTREME HILLS", 0.44f, 0.66f, 0.42f, 3.1, 70, 0.02, 0.0, 175, 0.9, 0.2),
        // v0.1.68 (appended; realms made with v0.1.68 or later, see MarshintineBiomes168)
        LOWLANDS("LOWLANDS", 0.50f, 0.82f, 0.36f, 0.6, 340, 0.0, 0.004, NO_SNOW, 1.5, 1.4),
        // v0.1.72 (appended; realms made with v0.1.72 or later, see MarshintineDelta)
        BURTINAIN_DELTA("BURTINAIN DELTA", 0.40f, 0.60f, 0.30f, 0.3, 90, 0.0, 0.0, NO_SNOW, 0.2, 0.4, 0.30f, 0.46f, 0.38f, false, false),
        // v0.1.73 (appended; realms made with v0.1.73 or later, see MarshintineLopan)
        LOPAN_ISLES("LOPAN ISLES", 0.38f, 0.84f, 0.34f, 0.5, 0, 0.0, 0.004, NO_SNOW, 0.6, 0.3, 0.20f, 0.78f, 0.86f, false, false),
        // v0.1.74 (appended; realms made with v0.1.74 or later, see MarshintineBiomes174)
        BADLANDS("BADLANDS", 0.72f, 0.60f, 0.34f, 0.8, 0, 0.0, 0.0, NO_SNOW, 0.0, 0.0),
        STONE_SPIRES("STONE SPIRES", 0.40f, 0.76f, 0.38f, 1.5, 0, 0.0, 0.004, NO_SNOW, 0.6, 0.2);

        public final String displayName;
        public final float grassR, grassG, grassB;
        public final float waterR, waterG, waterB;
        public final double heightScale;
        public final int treeRarity;
        public final boolean ocean, deep;
        public final double heather, berries, baaWeight, cooWeight;
        /** Snow covers the ground above this Y ({@link #NO_SNOW}: only above the world snow line). */
        public final int snowAbove;

        Biome(String displayName, float grassR, float grassG, float grassB, double heightScale, int treeRarity,
              double heather, double berries, int snowAbove, double baa, double coo) {
            this(displayName, grassR, grassG, grassB, heightScale, treeRarity, heather, berries, snowAbove, baa, coo,
                    0.36f, 0.58f, 0.92f, false, false);
        }
        Biome(String displayName, float grassR, float grassG, float grassB, double heightScale, int treeRarity,
              float waterR, float waterG, float waterB, boolean deep) {
            this(displayName, grassR, grassG, grassB, heightScale, treeRarity, 0, 0, NO_SNOW, 0, 0, waterR, waterG, waterB, true, deep);
        }
        Biome(String displayName, float grassR, float grassG, float grassB, double heightScale, int treeRarity,
              double heather, double berries, int snowAbove, double baa, double coo,
              float waterR, float waterG, float waterB, boolean ocean, boolean deep) {
            this.displayName = displayName; this.grassR = grassR; this.grassG = grassG; this.grassB = grassB;
            this.heightScale = heightScale; this.treeRarity = treeRarity;
            this.waterR = waterR; this.waterG = waterG; this.waterB = waterB; this.ocean = ocean; this.deep = deep;
            this.heather = heather; this.berries = berries; this.snowAbove = snowAbove; this.baaWeight = baa; this.cooWeight = coo;
        }

        /** Snowy biomes: snow ground cover, snow weather, frozen water. */
        public boolean cold() {
            return this == SNOWY_CRAGS || this == GLACIAL_PEAKS || this == SNOWY_TUNDRA || this == SNOWY_SHORE || this == FROZEN_RIVER || this == SNOWY_WOODLAND || this == SNOWY_SPRUCE_FOREST
                    || this == FROZEN_SEA || this == DEEP_FROZEN_SEA;
        }
        public boolean river() { return this == FROZEN_RIVER || this == VALLEY_RIVER; }
    }

    static final int NO_SNOW = Integer.MAX_VALUE, ALWAYS_SNOW = Integer.MIN_VALUE;

    private static final long S_RIVER = 0x52495645L, S_RIVER2 = 0x52495632L, S_VALLEY = 0x534C5650L,
            S_BOG = 0x424F4721L, S_GLACIER = 0x474C4143L;

    public static float[] sampleBlendedGrass(long seed, int wx, int wz) {
        float r = 0f, g = 0f, b = 0f;
        MarshintineBiomeConfig.Snapshot cfg = MarshintineBiomeConfig.get();
        for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) {
            float[] c = cfg.grass[landBiome(seed, wx + dx, wz + dz).ordinal()];
            r += c[0]; g += c[1]; b += c[2];
        }
        return new float[]{r / 25f, g / 25f, b / 25f};
    }

    /** Biome at a column, oceans and rivers included. */
    public static Biome getBiomeAt(long seed, int wx, int wz) {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        double c = MarshintineTerrainGen.continentalness(seed, wx, wz, s);
        boolean ocean = c < s.coastThreshold;
        Biome b = biomeFor(seed, wx, wz, c, ocean, c < s.deepThreshold - s.deepTransition * 0.5);
        if (!ocean && riverStrength(seed, wx, wz, c, s) > 0.35 && MarshintineTerrainGen.riverAt(seed, wx, wz, s)) return riverBiome(seed, wx, wz);
        return b;
    }

    public static Biome biomeFor(long seed, int wx, int wz, double cont, boolean ocean, boolean deep) {
        if (!ocean) return landBiome(seed, wx, wz);
        double t = MarshintineTerrainGen.oceanTemperature(seed, wx, wz);
        if (t < -0.45) return deep ? Biome.DEEP_FROZEN_SEA : Biome.FROZEN_SEA;
        if (t < -0.15) return deep ? Biome.DEEP_COLD_SEA : Biome.COLD_SEA;
        if (t < 0.22) return deep ? Biome.DEEP_TEMPERATE_SEA : MarshintineWorld114.on() && MarshintineWorld114.kelpWeight(seed, wx, wz) > 0.5 ? Biome.DEEP_KELP_FOREST : Biome.TEMPERATE_SEA;
        if (t < 0.48) return deep ? Biome.DEEP_TROPICAL_SEA : Biome.TROPICAL_SEA;
        return deep ? Biome.DEEP_CORAL_SEA : Biome.CORAL_SEA;
    }

    /** Land temperature in about [-2, 2] (cheap trig field, also used for tinting every column). */
    public static double temperature(long seed, int wx, int wz) {
        double s1 = (seed & 0xFFFF) * 0.003, s2 = ((seed >>> 16) & 0xFFFF) * 0.003;
        return Math.sin(wx * 0.0065 + s1) + Math.cos(wz * 0.0065 - s2);
    }

    /** Land humidity in about [-2, 2]. */
    public static double humidity(long seed, int wx, int wz) {
        double s1 = (seed & 0xFFFF) * 0.003, s2 = ((seed >>> 16) & 0xFFFF) * 0.003;
        return Math.cos(wx * 0.0055 - s2) + Math.sin(wz * 0.0075 + s1);
    }

    /** Land biome from temperature and humidity (rivers and shores are added on top by the terrain columns). */
    public static Biome landBiome(long seed, int wx, int wz) {
        double temp = temperature(seed, wx, wz), humid = humidity(seed, wx, wz);
        if (MarshintineBiomes157.on()) { Biome nb = MarshintineBiomes157.landBiome(seed, wx, wz, temp, humid); if (nb != null) return nb; }   // v0.1.57
        if (MarshintineBiomes174.on(MarshintineTerrainGen.active)) { Biome nb = MarshintineBiomes174.landBiome(seed, wx, wz, temp, humid); if (nb != null) return nb; }   // v0.1.74 the Badlands, the Stone Spires
        if (MarshintineDelta.on()) { Biome nb = MarshintineDelta.landBiome(seed, wx, wz, temp, humid); if (nb != null) return nb; }   // v0.1.72 the BurTINAIN Delta
        if (MarshintineBiomes168.on()) { Biome nb = MarshintineBiomes168.landBiome(seed, wx, wz, temp, humid); if (nb != null) return nb; }   // v0.1.68 the Lowlands
        if (MarshintineBiomes118.on()) { Biome nb = MarshintineBiomes118.landBiome(seed, wx, wz, temp, humid); if (nb != null) return nb; }   // v0.1.18
        if (MarshintineWorld114.on()) { Biome nb = MarshintineWorld114.newLandBiome(seed, wx, wz, temp, humid); if (nb != null) return nb; }   // v0.1.14
        if (temp < -0.75) {
            // Glacial Peaks (v0.1.6): broad ice ranges rising out of the tundra
            if (humid > -0.45 && humid < 0.45 && MarshintineNoise.noise2(seed ^ S_GLACIER, wx / 900.0, wz / 900.0) > 0.05) return Biome.GLACIAL_PEAKS;
            if (humid > 0.35) return Biome.SNOWY_WOODLAND;
            if (humid < -0.35) return Biome.SNOWY_CRAGS;
            return Biome.SNOWY_TUNDRA;
        }
        if (temp < -0.30 && humid < -0.15) return Biome.WINDSWEPT_CRAGS;
        // v0.1.6: hot and dry -> Golden Dunes; hot and wet -> Mossy Tanglewood; mild, damp lowland basins -> Peat Bog
        if (temp > 0.85 && humid < -0.55) return Biome.GOLDEN_DUNES;
        if (temp > 0.70 && humid > 0.50) return Biome.MOSSY_TANGLEWOOD;
        if (humid > 0.10 && temp > -0.30 && temp < 0.60 && MarshintineNoise.noise2(seed ^ S_BOG, wx / 650.0, wz / 650.0) > 0.22) return Biome.PEAT_BOG;
        // Sleepy Valley: broad mild basins from their own low-frequency field (regions several hundred blocks across)
        if (temp > -0.15 && humid > -0.8 && humid < 0.6 && MarshintineNoise.noise2(seed ^ S_VALLEY, wx / 1000.0, wz / 1000.0) > 0.12)
            return Biome.SLEEPY_VALLEY;
        if (humid > 0.95) return Biome.REDWOOD_FOREST;
        if (humid > 0.70 && temp < 0.15) return Biome.OLD_GROWTH_WOODLAND;
        if (humid > 0.45 && temp > 0.15) return Biome.AUTUMN_WOODS;
        if (humid > 0.55) return Biome.ROSEWOOD_FOREST;
        if (temp > 0.65 && humid < -0.25) return Biome.MISTY_LOCHS;
        return Biome.HIGHLAND_MEADOWS;
    }

    /**
     * River noise: 1 on a river's centre line, falling to 0 about 6..9 blocks away. Rivers are the zero contour of a
     * low-frequency noise field (so they wind and never end abruptly); they fade out on high ground and near the coast,
     * where the sea takes over.
     */
    public static double riverStrength(long seed, int wx, int wz, double cont, MarshintineWorldgenSettings s) {
        boolean v114 = MarshintineWorld114.on(s);
        double inland = v114 ? MarshintineNoise.smoothstep(s.coastThreshold - 0.01, s.coastThreshold + 0.05, cont)   // v0.1.14: estuaries reach the sea
                : MarshintineNoise.smoothstep(s.coastThreshold + 0.02, s.coastThreshold + 0.12, cont);
        if (inland <= 0) return 0;
        double n = MarshintineNoise.noise2(seed ^ S_RIVER, wx / 340.0, wz / 340.0)
                + 0.35 * MarshintineNoise.noise2(seed ^ S_RIVER2, wx / 90.0, wz / 90.0);
        double width = 0.030;
        if (v114) {   // v0.1.14 estuaries: rivers widen as they reach the sea
            width *= 1.0 + 2.4 * (1.0 - MarshintineNoise.smoothstep(s.coastThreshold + 0.02, s.coastThreshold + 0.20, cont));
        }
        double d = Math.abs(n);
        if (d >= width) return 0;
        double t = 1 - d / width;
        return t * t * (3 - 2 * t) * inland;
    }

    /** Frozen river in cold country, a plain valley river elsewhere. */
    public static Biome riverBiome(long seed, int wx, int wz) {
        return temperature(seed, wx, wz) < -0.45 ? Biome.FROZEN_RIVER : Biome.VALLEY_RIVER;
    }

    /** Beach biome: snow-and-gravel shores in cold country. */
    public static boolean coldShore(long seed, int wx, int wz) { return temperature(seed, wx, wz) < -0.45; }

    /** Aurora strength for the sky at a position: 0 in warm lands, up to 1.6 over tundra. */
    public static float auroraStrength(long seed, int wx, int wz) {
        Biome b = getBiomeAt(seed, wx, wz);
        if (b == Biome.SNOWY_TUNDRA) return 1.6f;
        if (b.cold()) return 1.2f;
        double t = temperature(seed, wx, wz);
        return (float) Math.max(0.35, Math.min(1.0, 0.6 - t * 0.4));
    }
}
