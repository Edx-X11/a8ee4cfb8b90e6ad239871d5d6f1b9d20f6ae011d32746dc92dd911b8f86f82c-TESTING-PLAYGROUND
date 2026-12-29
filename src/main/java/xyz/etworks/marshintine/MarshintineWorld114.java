package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.14 terrain: multi-spline shaping, the five new biomes and the small details that make the land feel lived
 * in. Realms created before v0.1.14 keep {@link #LEGACY_VERSION} terrain (their saved chunks would not join onto new
 * land otherwise); everything here only runs when {@link MarshintineWorldgenSettings#genVersion} is
 * {@link #SPLINE_VERSION} or later.
 * <p>
 * Shaping uses three noise fields, each passed through a spline (a smooth curve through hand-placed points):
 * <ul>
 *   <li>continentalness: how far inland. Beaches and flats at the coast, rising gently to the uplands;</li>
 *   <li>erosion: where mountains may rise. Low erosion lets the ridges through, high erosion flattens the land;</li>
 *   <li>peaks and valleys: a folded noise that lifts ridgelines and lowers valley floors between them.</li>
 * </ul>
 * Foothills (where the mountain mask is starting to rise) are terraced in patches. Every biome-specific height is
 * blended over the 56-block footprint the terrain generator already uses, so biome borders never form cliffs.
 */
public final class MarshintineWorld114 {
    /** v0.1.18: this generator fills the classic band; its floor is the old -100 (the deep strata are generated below). */
    private static final int MIN_Y = InfiniteChunkWorld.BASE_MIN_Y;

    private MarshintineWorld114() {}

    /** The newest generator (v0.1.15 adds abandoned villages on top of the v0.1.14 terrain) and the one before v0.1.14. */
    public static final int GEN_VERSION = 178, LEGACY_VERSION = 113;   /* 178: weathered moorland granite (MOOR_VERSION) */
    public static final int MOOR_VERSION = 178;
    static boolean moor178(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= MOOR_VERSION; }
    static final int UNUSED_178 = 0;   /* 177: flooded caves as lakes, held by ragged rock plugs (MarshintineCaves186.LAKES_VERSION) */   /* 176: the Caves Overhaul (MarshintineCaves186) */   /* 175: Sea Shale along the shores (MarshintineBottles) */   /* 174: Highland Woods: Scots pine, rowan and alder in the woods and by the water (MarshintineWoods) */   // 173: the Taller World's deeper strata, tiers IV .. VI down to the bedrock at -8180 (MarshintineDeepStrata.DEEPER_VERSION); 172: natural terrain slabs where the land steps up by one (MarshintineNaturalSlabs); 171: sea lamps in the sea temples, old torches in the mineshafts, wild nests in the moors and woods (MarshintineLamps, MarshintineBees); 170: bee nests on meadow, lowland and birch trees (MarshintineBees); 169: waystation towers (MarshintineWaystations); 168: the scribes' cists in the Misty Veil (MarshintineLoreScrolls); 167: the Undercity wakes (breakers, security hall, dark billboards); 166: the Undercity Stations (MarshintineUndercity); 165: the Grand Gateway and the ruined Fortress of Yemora; 164: the Fortress of Yemora and the Crypt of Eons (MarshintineYemoraFortress); 163: the Eloyion statues and the Crown's Sky Forge (MarshintineEloyion); 162: the Sky Gardens' farmsteads and glowvines (MarshintineSkyFarm); 161: the Shattered Tower of Marshintine (MarshintineShatteredTower); 160: the Sky Crypts (MarshintineSkyCrypts); 159: the FluxPlains (MarshintineFluxPlains); 158: the Crokelin fields (MarshintineCrokelins); 157: Springcloud and Driftcloud banks (MarshintineAerclouds); 156: the Battle Towers (MarshintineBattleTowers); 155: biosphere rings and Sky Outposts (MarshintineSkyDomes); 154: the Temples of Eon (MarshintineEonTemples); 153: meteor-struck sky isles (MarshintineStarfall); 152: ruined Sky Gates in the Highlands (v0.1.94); 151: the spires' roots; 150: the Climbers' Rests in the spires; 149: the Abyssal Spires (MarshintineAbyss); 148: the Underhangs below the Hollow (MarshintineHollowBelow); 147: the Ember Forges and ember garnets (MarshintineEmberForge); 146: shrines to the ten gods (MarshintineShrines); 145: the Badlands and the Stone Spires (MarshintineBiomes174); 144: the Lopan Isles (MarshintineLopan); 143: the BurTINAIN Delta (MarshintineDelta); 142: wild pumpkin patches, neeps and tatties (MarshintineFarm.WILD_VERSION); 141: rugged Lowlands, knolls and boulders (MarshintineBiomes168.RUGGED_VERSION); 140: the Lowlands (MarshintineBiomes168); 139: level water in every biosphere (MarshintineHollowSpheres.LEVEL_WATER_VERSION); 138: the Kept Gardens (MarshintineDeepSpheres); 137: the Shattered Echo (MarshintineShatteredEcho); 136: lava, and the Great Ravines (MarshintineLava, MarshintineRavines160); 135: Frostvaults, Mushroom Grottos, The Old Bones (MarshintineCaveBiomes159); 134: classic winding tunnels, rooms and pillar halls (MarshintineCaves158); 133: Snowy Spruce Forest, Mountain Forest Edge, Extreme Hills (MarshintineBiomes157); 132: classic 3D overhangs (MarshintineOverhangs); 131: the Thorns (MarshintineHollowThorns); 130: the Void Strands (MarshintineHollowHelix); 129: capital chests, throne and treasury (MarshintineCapital.LOOT_VERSION); 128: the Drowned Capital (MarshintineCapital); 127: the Great Gate (MarshintineGreatGate); 126: biosphere lantern posts (MarshintineHollowSpheres.LIFE_VERSION); 125: ore orbs (MarshintineOreOrbs); 124: Hollow biospheres (MarshintineHollowSpheres); 123: Hollow rope bridges (MarshintineHollowBridges); 122: the Hollow Cathedral (MarshintineHollowCathedral); 121: cave biomes (MarshintineCaveBiomes); 118: the v0.1.18 biomes (MarshintineBiomes118); 119: Sky Citadels (MarshintineStratosphere); 120: Old Keeps (MarshintineOldKeeps)
    public static final int SPLINE_VERSION = 114;

    static final long S_PV = 0x50565631L, S_TERR = 0x54455252L, S_SPRING = 0x5350524EL, S_BASALT = 0x4241534CL,
            S_MOOR = 0x4D4F4F52L, S_MOOR2 = 0x4D4F4F32L, S_MOOR3 = 0x4D4F4F33L, S_BIRCH = 0x42495243L, S_KELP = 0x4B454C50L,
            S_HEX = 0x48455843L, S_POOL = 0x504F4F4CL, S_FLOWER = 0x464C5752L, S_DRIFT = 0x44524654L, S_DETAIL = 0x44455441L,
            S_GLADE = 0x474C4144L;

    public static boolean on() { return on(MarshintineTerrainGen.active); }
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= SPLINE_VERSION; }

    // ------------------------------------------------------------------------------------------
    // Splines
    // ------------------------------------------------------------------------------------------

    /** Monotone cubic interpolation through the points (xs ascending); flat beyond the ends. */
    static double spline(double[] xs, double[] ys, double x) {
        int n = xs.length;
        if (x <= xs[0]) return ys[0];
        if (x >= xs[n - 1]) return ys[n - 1];
        int i = 0;
        while (x > xs[i + 1]) i++;
        double h = xs[i + 1] - xs[i], t = (x - xs[i]) / h;
        double d0 = slope(xs, ys, i), d1 = slope(xs, ys, i + 1);
        double t2 = t * t, t3 = t2 * t;
        return (2 * t3 - 3 * t2 + 1) * ys[i] + (t3 - 2 * t2 + t) * h * d0 + (-2 * t3 + 3 * t2) * ys[i + 1] + (t3 - t2) * h * d1;
    }

    /** Tangent at point i (Fritsch-Carlson style: zero at local extremes, so the curve never overshoots). */
    private static double slope(double[] xs, double[] ys, int i) {
        int n = xs.length;
        if (i == 0) return (ys[1] - ys[0]) / (xs[1] - xs[0]);
        if (i == n - 1) return (ys[n - 1] - ys[n - 2]) / (xs[n - 1] - xs[n - 2]);
        double a = (ys[i] - ys[i - 1]) / (xs[i] - xs[i - 1]), b = (ys[i + 1] - ys[i]) / (xs[i + 1] - xs[i]);
        if (a * b <= 0) return 0;
        return 2 / (1 / a + 1 / b);
    }

    private static final double[] CONT_X = {0.00, 0.05, 0.12, 0.25, 0.45, 0.70, 1.00, 1.60};
    private static final double[] CONT_Y = {2.0, 3.5, 7.0, 14.0, 22.0, 28.0, 33.0, 40.0};
    private static final double[] EROS_X = {-1.00, -0.45, -0.22, 0.05, 0.32, 0.60};
    private static final double[] EROS_Y = {1.20, 1.00, 0.85, 0.50, 0.10, 0.00};
    private static final double[] PV_X = {-1.0, -0.5, 0.0, 0.4, 0.75, 1.0};
    private static final double[] PV_Y = {-7.0, -3.0, 0.0, 4.0, 9.0, 14.0};

    /** Base height above sea level for a column dc = continentalness past the coast. */
    public static double contSpline(double dc) { return spline(CONT_X, CONT_Y, dc); }
    /** How much of the mountain ridges an erosion value lets through (0..1.2). */
    public static double erosionSpline(double e) { return spline(EROS_X, EROS_Y, e); }

    /** Folded peaks-and-valleys noise in [-1, 1]: 1 along ridgelines, -1 down the valley floors. */
    public static double pv(long seed, int wx, int wz) {
        double n = fbm2(seed ^ S_PV, wx, wz, 380, 4) * 1.4;
        return 1 - Math.abs(3 * Math.abs(n) - 2);
    }

    /** Height change from peaks and valleys; valley floors never sink below the sea (no stray inland seas). */
    public static double peaksValleys(long seed, int wx, int wz, double erosion, double h) {
        double d = spline(PV_X, PV_Y, pv(seed, wx, wz)) * lerp(0.6, 1.25, Math.min(1, erosionSpline(erosion)));
        if (d < 0) d = Math.max(d, Math.min(0, SEA_LEVEL + 1 - h));
        return d;
    }

    /** Terraced foothills: in patches where the mountains begin, the slope breaks into flats and short risers. */
    public static double terrace(long seed, int wx, int wz, double h, double mtnMask) {
        double f = smoothstep(0.08, 0.25, mtnMask) * smoothstep(0.75, 0.42, mtnMask) * smoothstep(0.02, 0.22, fbm2(seed ^ S_TERR, wx, wz, 300, 2));
        if (f <= 0) return h;
        double band = smoothstep(SEA_LEVEL + 8, SEA_LEVEL + 16, h) * smoothstep(SEA_LEVEL + 125, SEA_LEVEL + 100, h);
        if (band <= 0) return h;
        double step = 7, k = Math.floor(h / step), fr = h / step - k;
        double th = (k + smoothstep(0.55, 0.85, fr)) * step;
        return lerp(h, th, f * band * 0.85);
    }

    // ------------------------------------------------------------------------------------------
    // Continuous biome blend weights
    // ------------------------------------------------------------------------------------------

    /** Order of the blend weights: height scale, then the share of each biome with a shape of its own. */
    public static final int W_HS = 0, W_VALLEY = 1, W_CRAG = 2, W_BOG = 3, W_GLAC = 4, W_DUNE = 5, W_MOOR = 6, W_BIRCH = 7, W_SPRING = 8, W_BASALT = 9, W_N = 10;
    static final int LATTICE = 8;
    private static final int[][] BLEND = {{0, 0}, {-28, 0}, {28, 0}, {0, -28}, {0, 28}, {-20, -20}, {20, 20}, {-20, 20}, {20, -20}};

    private static final class WeightCache { final long[] key = new long[4096]; final long[] seed = new long[4096]; final double[][] val = new double[4096][]; }
    private static final ThreadLocal<WeightCache> CACHE = ThreadLocal.withInitial(WeightCache::new);

    /** Raw footprint weights at a lattice point (9 point samples, as the old generator used per column). */
    static double[] latticeWeights(long seed, int x, int z) {
        WeightCache c = CACHE.get();
        long k = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        int slot = (int) (MarshintineNoise.mix(k ^ seed) & 4095);
        if (c.val[slot] != null && c.key[slot] == k && c.seed[slot] == seed) return c.val[slot];
        double[] w = new double[W_N];
        for (int[] o : BLEND) {
            BiomeProvider.Biome b = BiomeProvider.landBiome(seed, x + o[0], z + o[1]);
            w[W_HS] += b.heightScale;
            switch (b) {
                case SLEEPY_VALLEY -> w[W_VALLEY]++; case WINDSWEPT_CRAGS -> w[W_CRAG]++; case PEAT_BOG -> w[W_BOG]++; case GLACIAL_PEAKS -> w[W_GLAC]++;
                case GOLDEN_DUNES -> w[W_DUNE]++; case HEATHER_MOORLAND -> w[W_MOOR]++; case SILVER_BIRCH_GLADE -> w[W_BIRCH]++; case SULFUR_SPRINGS -> w[W_SPRING]++;
                case BASALT_CAUSEWAY -> w[W_BASALT]++;
                default -> { }
            }
        }
        for (int i = 0; i < W_N; i++) w[i] /= BLEND.length;
        c.key[slot] = k; c.seed[slot] = seed; c.val[slot] = w;
        return w;
    }

    /**
     * Biome blend weights at a column, bilinearly interpolated between the footprint weights of the surrounding 8-block
     * lattice points. Point samples jump by a ninth whenever one crosses a border, and on a mountainside such a jump in a
     * biome's share became a cliff; interpolated, every weight changes smoothly from column to column, so the biome
     * shapes blend in without steps (v0.1.14).
     */
    public static double[] blendWeights(long seed, int wx, int wz) {
        int gx = Math.floorDiv(wx, LATTICE), gz = Math.floorDiv(wz, LATTICE);
        double tx = (wx - gx * LATTICE) / (double) LATTICE, tz = (wz - gz * LATTICE) / (double) LATTICE;
        double sx = tx * tx * (3 - 2 * tx), sz = tz * tz * (3 - 2 * tz);
        double[] a = latticeWeights(seed, gx * LATTICE, gz * LATTICE), b = latticeWeights(seed, (gx + 1) * LATTICE, gz * LATTICE),
                c = latticeWeights(seed, gx * LATTICE, (gz + 1) * LATTICE), d = latticeWeights(seed, (gx + 1) * LATTICE, (gz + 1) * LATTICE);
        double[] w = new double[W_N];
        for (int i = 0; i < W_N; i++) w[i] = lerp(lerp(a[i], b[i], sx), lerp(c[i], d[i], sx), sz);
        return w;
    }

    // ------------------------------------------------------------------------------------------
    // Biomes
    // ------------------------------------------------------------------------------------------

    /** One of the v0.1.14 land biomes at this column, or null to fall through to the older biome map. */
    public static BiomeProvider.Biome newLandBiome(long seed, int wx, int wz, double temp, double humid) {
        if (temp > -0.35 && temp < 0.75 && noise2(seed ^ S_SPRING, wx / 480.0, wz / 480.0) > 0.50) return BiomeProvider.Biome.SULFUR_SPRINGS;
        if (temp > -0.50 && temp < 0.80 && noise2(seed ^ S_BASALT, wx / 700.0, wz / 700.0) > 0.18) {
            MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
            double c = MarshintineTerrainGen.continentalness(seed, wx, wz, s);
            if (c >= s.coastThreshold - 0.02 && c < s.coastThreshold + 0.07) return BiomeProvider.Biome.BASALT_CAUSEWAY;
        }
        if (temp > -0.25 && temp < 0.35 && humid > -0.75 && humid < 0.20 && noise2(seed ^ S_MOOR, wx / 900.0, wz / 900.0) > 0.15) return BiomeProvider.Biome.HEATHER_MOORLAND;
        if (humid > 0.25 && temp > -0.55 && temp < 0.35 && noise2(seed ^ S_BIRCH, wx / 750.0, wz / 750.0) > 0.15) return BiomeProvider.Biome.SILVER_BIRCH_GLADE;
        return null;
    }

    /** Deep Kelp Forest weight in temperate shallows (0..1, smooth, so the deeper floor blends in without cliffs). */
    public static double kelpWeight(long seed, int wx, int wz) {
        return smoothstep(0.0, 0.25, noise2(seed ^ S_KELP, wx / 420.0, wz / 420.0));
    }

    /** Sea floor depth change for kelp forests: down to about Y 30..45 in their heart. */
    public static double kelpFloor(long seed, int wx, int wz, double floor) {
        double t = MarshintineTerrainGen.oceanTemperature(seed, wx, wz);
        double temperate = smoothstep(-0.20, -0.10, t) * smoothstep(0.27, 0.17, t);
        double w = kelpWeight(seed, wx, wz) * temperate;
        if (w <= 0) return floor;
        double target = 36 + fbm2(seed ^ S_KELP, wx, wz, 50, 2) * 6;
        return lerp(floor, Math.min(floor, target), smoothstep(0.0, 1.0, w));
    }

    /** Column of the hexagonal causeway grid (size ~2.3 blocks) that contains (x, z), hashed to 0..1. */
    public static double hexCell(long seed, int wx, int wz) {
        double size = 2.3;
        double q = (Math.sqrt(3) / 3 * wx - wz / 3.0) / size, r = (2.0 / 3 * wz) / size;
        double cx = q, cz = r, cy = -q - r;
        double rx = Math.round(cx), rz = Math.round(cz), ry = Math.round(cy);
        double dx = Math.abs(rx - cx), dy = Math.abs(ry - cy), dz = Math.abs(rz - cz);
        if (dx > dy && dx > dz) rx = -ry - rz; else if (dy <= dz) rz = -rx - ry;
        return unit(hash(seed ^ S_HEX, (int) rx, (int) rz));
    }

    /** Height of a basalt column top: stepped hexagons rising inland from the waterline. */
    public static double causewayHeight(long seed, int wx, int wz, double c, MarshintineWorldgenSettings s) {
        double inland = smoothstep(s.coastThreshold - 0.02, s.coastThreshold + 0.07, c);
        double cell = hexCell(seed, wx, wz);
        return SEA_LEVEL - 1 + inland * 9 + Math.floor(cell * 4);
    }

    /** Spring pool depth at a column: 0 (dry) up to 3 in the middle of a pool. */
    public static int poolDepth(long seed, int wx, int wz) {
        double n = noise2(seed ^ S_POOL, wx / 11.0, wz / 11.0) + 0.35 * noise2(seed ^ (S_POOL + 1), wx / 4.0, wz / 4.0);
        return n < 0.42 ? 0 : n < 0.55 ? 1 : n < 0.68 ? 2 : 3;
    }

    /**
     * Applies the new biomes' shapes to a land height h, each weighted by its share of the blend footprint
     * ({@code moorW, birchW, springW, basaltW} in 0..1).
     */
    public static double biomeHeights(long seed, int wx, int wz, double h, double inland, double c, MarshintineWorldgenSettings s,
                                      double moorW, double birchW, double springW, double basaltW) {
        if (moorW > 0) {   // rolling uplands with low swells where the granite tors stand
            double target = SEA_LEVEL + 12 + fbm2(seed ^ S_MOOR2, wx, wz, 120, 3) * 9 + Math.max(0, ridged2(seed ^ S_MOOR3, wx, wz, 260, 3) - 0.55) * 34;
            h = lerp(h, target, smoothstep(0.0, 0.8, moorW) * inland);
        }
        if (birchW > 0) h = lerp(h, SEA_LEVEL + 6 + fbm2(seed ^ S_GLADE, wx, wz, 80, 3) * 5, smoothstep(0.0, 0.8, birchW) * inland);
        if (springW > 0) h = lerp(h, SEA_LEVEL + 3 + fbm2(seed ^ S_SPRING, wx, wz, 40, 2) * 2.5, smoothstep(0.0, 0.8, springW) * Math.max(inland, 0.4));
        if (basaltW > 0) h = lerp(h, causewayHeight(seed, wx, wz, c, s), smoothstep(0.0, 0.7, basaltW));
        return h;
    }

    // ------------------------------------------------------------------------------------------
    // Surface materials (called at the end of each column fill)
    // ------------------------------------------------------------------------------------------

    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, WATER = 6, SMOOTH = 25, CLAY = (byte) 168,
            SULFUR = 96, MAGMA = 39, PEAT = (byte) 232, GRAVEL = 98, MOSS = 94, MOSSY_COBBLE = (byte) 172, SNOW = 32,
            KELP = (byte) 167, SEA_GRASS = (byte) 166, REEDS = 99, FLOWER = 9, LILY = (byte) 230, PLANKS = 10, SLAB = 65;

    static void stone(Chunk c, int lx, int y, int lz, int state) { c.set(lx, y, lz, SMOOTH); c.setMeta(lx, y, lz, state); }
    static void plain(Chunk c, int lx, int y, int lz, byte id) { c.set(lx, y, lz, id); c.setMeta(lx, y, lz, 0); }

    /**
     * Top of the basalt column covering (wx, wz) (v0.1.17 follow-up). The ground is split into small hexagonal cells
     * (about 3 blocks across, packed with no gaps); every block of a cell shares one height, so neighbouring columns
     * step by a block or two. A gentle ramp lifts the field from just under the waterline out at sea to a few blocks
     * above it inland, and only about one cell in fourteen is a sunken gap. Never lower than the land already there.
     */
    static int causewayTop(long seed, int wx, int wz, int surf) {
        if (surf < SEA_LEVEL - 14) return surf;                       // deep water: leave the sea bed alone
        double q = (wx * 0.57735 - wz / 3.0) / 1.6, r = wz * (2.0 / 3.0) / 1.6;   // axial hex coords, size 1.6 (about 3 blocks across)
        double cx = q, cz = -q - r, cy = r;
        long rx = Math.round(cx), ry = Math.round(cy), rz = Math.round(cz);
        double ddx = Math.abs(rx - cx), ddy = Math.abs(ry - cy), ddz = Math.abs(rz - cz);
        if (ddx > ddy && ddx > ddz) rx = -ry - rz; else if (ddy > ddz) ry = -rx - rz;
        long h = hash(seed ^ S_BASALT ^ 0x48455843L, (int) rx, (int) ry);
        double ramp = Math.max(-1.0, Math.min(1.0, (surf - (SEA_LEVEL - 4)) / 8.0)) + noise2(seed ^ S_BASALT, wx / 26.0, wz / 26.0) * 0.6;
        int cellTop = SEA_LEVEL + (int) Math.round(ramp * 3.0) + (int) ((h >>> 8) % 3) - ((h >>> 16) % 14 == 0 ? 3 : 0);
        return Math.max(surf, Math.min(cellTop, SEA_LEVEL + 7));
    }

    public static void surface(Chunk c, long seed, MarshintineWorldgenSettings s, int wx, int wz, int lx, int lz,
                               MarshintineTerrainGen.ColumnInfo ci, int slope) {
        int surf = ci.surface;
        switch (ci.biome) {
            case BASALT_CAUSEWAY -> {   // v0.1.17 follow-up: a dense field of packed hexagonal columns stepping down into the sea
                int top = causewayTop(seed, wx, wz, surf);
                int from = Math.max(MIN_Y + 5, Math.min(surf - 6, SEA_LEVEL - 8));
                for (int y = from; y <= top; y++) stone(c, lx, y, lz, MarshintineStates114.S_BASALT);
                if (top > SEA_LEVEL + 6 && (hash(seed ^ S_BASALT, wx, wz) & 7) == 0) plain(c, lx, top, lz, GRASS);   // turf on the high columns
            }
            case HEATHER_MOORLAND -> {
                if (ci.ocean) return;
                for (int y = surf - 3; y < surf; y++) if (c.get(lx, y, lz) == DIRT) plain(c, lx, y, lz, PEAT);   // peaty soil
                if (slope >= (moor178(s) ? 4 : 3) && surf > SEA_LEVEL + 4) stone(c, lx, surf, lz, MarshintineStates114.S_GRANITE);   // bare granite on steep ground (v0.1.205: only the steepest)
                else if ((hash(seed ^ S_MOOR, wx, wz) & 31) == 0) plain(c, lx, surf, lz, PEAT);
            }
            case SULFUR_SPRINGS -> {
                if (ci.ocean) return;
                double patch = noise2(seed ^ S_SPRING, wx / 7.0, wz / 7.0);
                byte top = patch > 0.35 ? SULFUR : patch > 0.0 ? CLAY : patch > -0.3 ? GRAVEL : GRASS;
                plain(c, lx, surf, lz, top);
                for (int y = surf - 3; y < surf; y++) plain(c, lx, y, lz, (y & 1) == 0 ? CLAY : SULFUR);
                int d = surf > SEA_LEVEL ? poolDepth(seed, wx, wz) : 0;
                if (d > 0) {   // a steaming pool: water over a clay bed, a magma vent at the bottom of the deepest
                    for (int y = surf - d + 1; y <= surf; y++) plain(c, lx, y, lz, WATER);
                    plain(c, lx, surf - d, lz, d == 3 && (hash(seed ^ S_POOL, wx, wz) & 7) == 0 ? MAGMA : (patch > 0.2 ? SULFUR : CLAY));
                }
            }
            case OBSIDIAN_ASHLANDS, ALPINE_CLOUD_PEAKS, PETRIFIED_SEA_ARCHES, LUMINOUS_MOSS_GROTTO -> MarshintineBiomes118.surface(c, seed, wx, wz, lx, lz, ci, slope);   // v0.1.18
            default -> { }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Features (called after the surface decoration of each chunk)
    // ------------------------------------------------------------------------------------------

    public static void decorate(Chunk c, long seed, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo[] col, int worldType) {
        Random r = new Random(MarshintineNoise.mix(seed ^ S_DETAIL ^ (c.cx * 0x9E3779B1L) ^ (c.cz * 0x85EBCA77L)));
        int bx = c.cx * 16, bz = c.cz * 16;
        MarshintineTerrainGen.ColumnInfo mid = col[(8 + 1) * 18 + (8 + 1)];
        // ---- per column: flowers, gorse, leaf litter, cattails, kelp, snow drifts
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            int surf = ci.surface, wx = bx + lx, wz = bz + lz;
            if (surf + 2 >= MAX_Y) continue;
            BiomeProvider.Biome b = ci.biome;
            if (b == BiomeProvider.Biome.DEEP_KELP_FOREST && ci.ocean) { kelpColumn(c, lx, surf, lz, r); continue; }
            if (ci.ocean || ci.islandDist >= 0) continue;
            byte ground = c.get(lx, surf, lz), above = c.get(lx, surf + 1, lz);
            if (above != AIR) continue;
            if (ground == GRASS) {
                double patch = noise2(seed ^ S_FLOWER, wx / 13.0, wz / 13.0);
                switch (b) {
                    case HEATHER_MOORLAND -> {
                        int roll = r.nextInt(100);
                        if (roll < 6) flower(c, lx, surf + 1, lz, MarshintineStates114.F_GORSE);
                        else if (roll < 7) flower(c, lx, surf + 1, lz, MarshintineStates114.F_THISTLE);
                    }
                    case SILVER_BIRCH_GLADE -> {
                        if (r.nextInt(100) < 28) litter(c, lx, surf + 1, lz);
                        else if (patch > 0.35 && r.nextInt(4) == 0) flower(c, lx, surf + 1, lz, MarshintineStates114.F_BLUEBELLS);
                    }
                    case HIGHLAND_MEADOWS, SLEEPY_VALLEY, ROSEWOOD_FOREST, AUTUMN_WOODS -> {   // wildflower patches
                        if (patch > 0.45 && r.nextInt(5) == 0) {
                            int pick = (int) (hash(seed ^ S_FLOWER, wx >> 3, wz >> 3) % 3);
                            if (pick == 0) flower(c, lx, surf + 1, lz, MarshintineStates114.F_BLUEBELLS);
                            else if (pick == 1) flower(c, lx, surf + 1, lz, MarshintineStates114.F_THISTLE);
                            else plain(c, lx, surf + 1, lz, FLOWER);
                        }
                    }
                    default -> { }
                }
                // cattails: reeds along still water in the lowlands
                if (c.get(lx, surf + 1, lz) == AIR && surf <= SEA_LEVEL + 2 && nextToWater(c, lx, surf, lz) && r.nextInt(3) == 0
                        && (b == BiomeProvider.Biome.MISTY_LOCHS || b == BiomeProvider.Biome.SLEEPY_VALLEY || b == BiomeProvider.Biome.VALLEY_RIVER
                        || b == BiomeProvider.Biome.HEATHER_MOORLAND || b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.PEAT_BOG
                        || b == BiomeProvider.Biome.SILVER_BIRCH_GLADE)) {
                    int hgt = 1 + r.nextInt(2);
                    for (int k = 1; k <= hgt; k++) plain(c, lx, surf + k, lz, REEDS);
                }
            }
            if (ground == SNOW && (b == BiomeProvider.Biome.SNOWY_TUNDRA || b == BiomeProvider.Biome.SNOWY_WOODLAND)) snowDrift(c, seed, lx, surf, lz, wx, wz);
        }
        // ---- per chunk: trees and larger features
        if (mid.biome == BiomeProvider.Biome.SILVER_BIRCH_GLADE) glade(c, col, r);
        fallenLog(c, col, r, s);
        boulder(c, col, r, s);
        if (mid.biome == BiomeProvider.Biome.HEATHER_MOORLAND && r.nextInt(moor178(s) ? 8 : 3) == 0) tor(c, col, r, s);   /* v0.1.205 tors far rarer */
        seaStack(c, seed, s, col, r);
        if (mid.biome == BiomeProvider.Biome.DEEP_KELP_FOREST && r.nextInt(5) == 0) sunkenBarrels(c, col, r);
        MarshintineBiomes118.decorate(c, seed, col);   // v0.1.18 islets, sea arches and stacks, cloud wisps, sinkholes
    }

    static boolean nextToWater(Chunk c, int lx, int y, int lz) {
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : d) { int x = lx + o[0], z = lz + o[1]; if (x < 0 || x > 15 || z < 0 || z > 15) continue; if (c.get(x, y, z) == WATER || c.get(x, y - 1, z) == WATER && c.get(x, y, z) == AIR) return true; }
        return false;
    }

    static void flower(Chunk c, int lx, int y, int lz, int kind) { c.set(lx, y, lz, FLOWER); c.setMeta(lx, y, lz, kind); }
    static void litter(Chunk c, int lx, int y, int lz) { c.set(lx, y, lz, LILY); c.setMeta(lx, y, lz, MarshintineStates114.litterMeta()); }

    /** Kelp grows up from the floor to a few blocks below the surface; sea grass between the stalks. */
    static void kelpColumn(Chunk c, int lx, int surf, int lz, Random r) {
        if (c.get(lx, surf + 1, lz) != WATER) return;
        int roll = r.nextInt(100);
        if (roll < 34) {
            int top = SEA_LEVEL - 1 - r.nextInt(4);
            for (int y = surf + 1; y <= top; y++) { if (c.get(lx, y, lz) != WATER) break; plain(c, lx, y, lz, KELP); }
        } else if (roll < 62) plain(c, lx, surf + 1, lz, SEA_GRASS);
    }

    /** Wind-sculpted snow: long ridges of snow layers across the tundra, a full drift block where they pile highest. */
    static void snowDrift(Chunk c, long seed, int lx, int surf, int lz, int wx, int wz) {
        double along = wx * 0.80 + wz * 0.60, across = -wx * 0.60 + wz * 0.80;
        double ridge = Math.sin(across * 0.21 + fbm2(seed ^ S_DRIFT, wx, wz, 40, 2) * 3.0) * 0.5 + 0.5;
        ridge *= smoothstep(-0.1, 0.4, noise2(seed ^ S_DRIFT, along / 60.0, across / 25.0));
        int layers = (int) Math.floor(ridge * 6.5);   // 0..6: up to 4 layers, then a snow block plus layers
        if (layers <= 0) return;
        int y = surf + 1;
        if (layers > 4) { plain(c, lx, y, lz, SNOW); y++; layers -= 4; }
        if (y < MAX_Y) { c.set(lx, y, lz, LILY); c.setMeta(lx, y, lz, MarshintineBlockStates.snowLayerMeta(layers)); }
    }

    /** Silver birches: slim white trunks with small golden crowns; the glade keeps open clearings between stands. */
    static void glade(Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        int n = 2 + r.nextInt(4);
        for (int k = 0; k < n; k++) {
            int lx = 2 + r.nextInt(12), lz = 2 + r.nextInt(12);
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (ci.biome != BiomeProvider.Biome.SILVER_BIRCH_GLADE || ci.ocean) continue;
            int surf = ci.surface;
            if (c.get(lx, surf, lz) != GRASS) continue;
            birch(c, lx, surf, lz, r);
        }
    }

    public static void birch(Chunk c, int lx, int surf, int lz, Random r) {
        int th = 6 + r.nextInt(4);
        if (surf + th + 3 >= MAX_Y) return;
        plain(c, lx, surf, lz, DIRT);
        for (int y = surf + 1; y <= surf + th; y++) { c.set(lx, y, lz, LOG); c.setMeta(lx, y, lz, MarshintineStates114.LOG_BIRCH); }
        int crown = surf + th - 3;
        for (int y = crown; y <= surf + th + 1; y++) {
            int rad = y >= surf + th ? 1 : 2;
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                int x = lx + dx, z = lz + dz;
                if (x < 0 || x > 15 || z < 0 || z > 15) continue;
                if (Math.abs(dx) == rad && Math.abs(dz) == rad && (rad == 1 || r.nextInt(3) != 0)) continue;   // round the crown
                if (c.get(x, y, z) == AIR) plain(c, x, y, z, LEAVES);
            }
        }
    }

    /** A fallen mossy log lying across flat ground in woods and meadows (one chunk in several). */
    static void fallenLog(Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r, MarshintineWorldgenSettings s) {
        if (r.nextInt(7) != 0) return;
        int lx = 3 + r.nextInt(10), lz = 3 + r.nextInt(10);
        MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
        BiomeProvider.Biome b = ci.biome;
        boolean woods = b == BiomeProvider.Biome.ROSEWOOD_FOREST || b == BiomeProvider.Biome.AUTUMN_WOODS || b == BiomeProvider.Biome.REDWOOD_FOREST
                || b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND || b == BiomeProvider.Biome.MOSSY_TANGLEWOOD || b == BiomeProvider.Biome.SILVER_BIRCH_GLADE
                || b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.SLEEPY_VALLEY;
        if (!woods || ci.ocean) return;
        boolean alongX = r.nextBoolean();
        int len = 3 + r.nextInt(3), surf = ci.surface;
        int meta = (alongX ? MarshintineStates114.LOG_AXIS_X : MarshintineStates114.LOG_AXIS_Z) | MarshintineStates114.LOG_MOSSY
                | (b == BiomeProvider.Biome.SILVER_BIRCH_GLADE ? MarshintineStates114.LOG_BIRCH : 0);
        for (int k = 0; k < len; k++) {   // only on flat, open ground
            int x = alongX ? lx + k - len / 2 : lx, z = alongX ? lz : lz + k - len / 2;
            if (x < 1 || x > 14 || z < 1 || z > 14) return;
            MarshintineTerrainGen.ColumnInfo cj = col[(x + 1) * 18 + (z + 1)];
            if (cj.surface != surf || c.get(x, surf + 1, z) != AIR || !MarshintineMeshBuilder.isCutOccluder(c.get(x, surf, z))) return;
        }
        boolean crust = MarshintineWoods.stonecrustHere(s, b, r);   /* v0.1.178 Stonecrust Logs (generation 174 on) */
        for (int k = 0; k < len; k++) {
            int x = alongX ? lx + k - len / 2 : lx, z = alongX ? lz : lz + k - len / 2;
            if (crust) { c.set(x, surf + 1, z, MarshintineWoods.STONECRUST_LOG); c.setMeta(x, surf + 1, z, meta & 3); }
            else { c.set(x, surf + 1, z, LOG); c.setMeta(x, surf + 1, z, meta); }
            if (r.nextInt(3) == 0) {   // ferns and mushrooms grow along it
                int sx = alongX ? x : x + (r.nextBoolean() ? 1 : -1), sz = alongX ? z + (r.nextBoolean() ? 1 : -1) : z;
                if (c.get(sx, surf + 1, sz) == AIR && c.get(sx, surf, sz) == GRASS) plain(c, sx, surf + 1, sz, r.nextBoolean() ? (byte) 100 : (byte) 234);
            }
        }
    }

    /** A boulder outcrop half sunk into meadows, valleys and moorland. */
    static void boulder(Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r, MarshintineWorldgenSettings s) {
        if (r.nextInt(6) != 0) return;
        int lx = 4 + r.nextInt(8), lz = 4 + r.nextInt(8);
        MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
        BiomeProvider.Biome b = ci.biome;
        if (ci.ocean || !(b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.SLEEPY_VALLEY || b == BiomeProvider.Biome.HEATHER_MOORLAND
                || b == BiomeProvider.Biome.WINDSWEPT_CRAGS || b == BiomeProvider.Biome.MISTY_LOCHS)) return;
        boolean granite = b == BiomeProvider.Biome.HEATHER_MOORLAND;
        boolean weathered = granite && moor178(s);   /* v0.1.205 moorland boulders: fewer, smaller, sunk and mossy, not great granite blobs */
        if (weathered && r.nextInt(2) == 0) return;
        double rad = weathered ? 1.0 + r.nextDouble() * 0.8 : 1.5 + r.nextDouble() * 1.2;
        int surf = ci.surface;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = -2; dy <= 3; dy++) {
            int x = lx + dx, z = lz + dz, y = surf + dy;
            if (Math.sqrt(dx * dx + dz * dz + dy * dy * 1.4) > rad || y >= MAX_Y) continue;
            if (weathered) { if (dy > 1) continue; int k = r.nextInt(6); if (k == 0) plain(c, x, y, z, MOSSY_COBBLE); else if (k == 1) plain(c, x, y, z, STONE); else stone(c, x, y, z, MarshintineStates114.S_GRANITE); }
            else if (granite) stone(c, x, y, z, MarshintineStates114.S_GRANITE);
            else plain(c, x, y, z, r.nextInt(3) == 0 ? MOSSY_COBBLE : STONE);
        }
    }

    /** A granite tor: stacked, rounded slabs on a moorland swell. */
    static void tor(Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r, MarshintineWorldgenSettings s) {
        int lx = 5 + r.nextInt(6), lz = 5 + r.nextInt(6);
        MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
        if (ci.ocean || ci.biome != BiomeProvider.Biome.HEATHER_MOORLAND) return;
        boolean small = moor178(s);   /* v0.1.205 a smaller, rougher tor */
        int y = ci.surface, slabs = small ? 2 + r.nextInt(3) : 3 + r.nextInt(4);
        for (int sl = 0; sl < slabs && y + 2 < MAX_Y; sl++) {
            int rad = Math.max(1, (small ? 2 : 3) - sl / 2 - r.nextInt(2)), h = 1 + r.nextInt(2);
            int ox = r.nextInt(3) - 1, oz = r.nextInt(3) - 1;
            for (int dy = 0; dy < h; dy++, y++) for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + 1) continue;
                stone(c, lx + ox + dx, y + 1, lz + oz + dz, MarshintineStates114.S_GRANITE);
            }
        }
    }

    /** Basalt sea stacks just off a causeway: tall columns rising from the sea floor, turf on the tallest. */
    static void seaStack(Chunk c, long seed, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        int lx = 5 + r.nextInt(6), lz = 5 + r.nextInt(6);
        MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
        if (!ci.ocean || ci.deep || r.nextInt(3) != 0) return;
        int wx = c.cx * 16 + lx, wz = c.cz * 16 + lz;
        if (noise2(seed ^ S_BASALT, wx / 700.0, wz / 700.0) <= 0.18 || ci.cont < s.coastThreshold - 0.08) return;
        int top = SEA_LEVEL + 6 + r.nextInt(18), rad = 1 + r.nextInt(3);
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            if (dx * dx + dz * dz > rad * rad + 1) continue;
            int x = lx + dx, z = lz + dz, floor = col[(x + 1) * 18 + (z + 1)].surface;
            int colTop = top - (int) (hexCell(seed, c.cx * 16 + x, c.cz * 16 + z) * 3);
            for (int y = floor; y <= colTop && y < MAX_Y; y++) stone(c, x, y, z, MarshintineStates114.S_BASALT);
            if (top > SEA_LEVEL + 14 && dx == 0 && dz == 0) plain(c, x, colTop, z, GRASS);
        }
    }

    /** Sunken barrels on the kelp forest floor, around the planks of a wrecked boat. */
    static void sunkenBarrels(Chunk c, MarshintineTerrainGen.ColumnInfo[] col, Random r) {
        int lx = 4 + r.nextInt(8), lz = 4 + r.nextInt(8);
        MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
        if (!ci.ocean || ci.biome != BiomeProvider.Biome.DEEP_KELP_FOREST) return;
        int n = 1 + r.nextInt(2);
        for (int k = 0; k < n; k++) {
            int x = lx + k * 2, z = lz + (k == 1 ? 1 : 0);
            int y = col[(x + 1) * 18 + (z + 1)].surface + 1;
            if (c.get(x, y, z) != WATER && c.get(x, y, z) != KELP && c.get(x, y, z) != SEA_GRASS) continue;
            c.set(x, y, z, PLANKS); c.setMeta(x, y, z, MarshintineDecor.WOOD_BARREL);
            MarshintineLootEngine.registerLootChest(c.cx * 16 + x, y, c.cz * 16 + z, "marshintine:sunken_barrel");
        }
        for (int k = -2; k <= 2; k++) {   // a few planks of the boat they fell from
            int x = lx + k, z = lz - 2;
            if (x < 0 || x > 15 || z < 0) continue;
            int y = col[(x + 1) * 18 + (z + 1)].surface + 1;
            if (c.get(x, y, z) == WATER && r.nextInt(3) != 0) plain(c, x, y, z, r.nextBoolean() ? PLANKS : SLAB);
        }
    }
}
