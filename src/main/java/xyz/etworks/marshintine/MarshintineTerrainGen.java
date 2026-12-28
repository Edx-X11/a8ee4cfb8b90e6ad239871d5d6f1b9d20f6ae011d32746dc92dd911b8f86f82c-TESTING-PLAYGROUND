package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Terrain for the Y -100 .. 912 world.
 *
 * Height comes from a continentalness field: inland it rises into hills, ridged mountain chains and rare
 * mega peaks (soft-limited, never above {@code peakLimit}); offshore it drops to a 5..15 deep coastal shelf
 * and, further out, plunges down a steep continental slope to an abyssal floor 80..150 blocks deep.
 *
 * Everything that spans chunk borders (icebergs, survival islands, ravines) is defined by a world-wide rule
 * evaluated per column, so a chunk only ever writes its own blocks and neighbouring chunks always match.
 */
public final class MarshintineTerrainGen {
    /** v0.1.18: this generator fills the classic band; its floor is the old -100 (the deep strata are generated below). */
    private static final int MIN_Y = InfiniteChunkWorld.BASE_MIN_Y;

    private MarshintineTerrainGen() {}

    // Block ids (see IDS.md)
    public static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, WATER = 6, ROSE_CRYSTAL = 7,
            WILD_ROSE = 9, CHEST = 14, SMOOTH_STONE = 25, SNOW = 32, MAGMA = 39, QUICKSAND = 42, CORUNDUM = 48, CRYSTAL_LAMP = 49,
            SAND = 57, SLATE_WALL = 66, LANTERN = 82, COBALT_ORE = 83, AMETHYST_ORE = 84, LUSH_MOSS = 94, GLOW_LICHEN = 95,
            SULFUR = 96, GRAVEL = 98, HEATHER = 100, BERRY_BUSH = 101;
    public static final byte ICE = (byte) 156, PACKED_ICE = (byte) 157, BARLEY_RIPE = (byte) 161,
            CORAL_PINK = (byte) 162, CORAL_BLUE = (byte) 163, CORAL_YELLOW = (byte) 164, CORAL_FAN = (byte) 165,
            SEA_GRASS = (byte) 166, KELP = (byte) 167, CLAY = (byte) 168, COAL_ORE = (byte) 169, BEDROCK = (byte) 170,
            COBBLESTONE = (byte) 171, MOSSY_COBBLESTONE = (byte) 172;
    public static final byte PLANKS = 10, TIMBER_FENCE = 67, WL_TIMBER_SLAB = (byte) 173, WL_TIMBER_FENCE = (byte) 174;

    private static final long S_CONT = 0x434F4E54L, S_HILL = 0x48494C4CL, S_RIDGE = 0x52494447L, S_EROS = 0x45524F53L,
            S_MEGA = 0x4D454741L, S_DEEP = 0x44454550L, S_SHELF = 0x5348454CL, S_OTEMP = 0x4F54454DL, S_CAVE_A = 0x43415641L,
            S_CAVE_B = 0x43415642L, S_CAVERN = 0x4341564EL, S_PATCH = 0x50415443L, S_SNOW = 0x534E4F57L, S_BERG = 0x42455247L,
            S_ISLE = 0x49534C45L, S_RAVINE = 0x52415649L, S_REEF = 0x52454546L, S_CRAG = 0x43524147L, S_VALE = 0x56414C45L,
            S_TUNDRA_ICE = 0x54494345L, S_CLEARING = 0x434C4541L,
            S_BOGH = 0x424F4748L, S_GLAC = 0x474C4148L, S_DUNE = 0x44554E45L, S_OASIS = 0x4F415349L, S_TANGLE = 0x54414E47L;
    // v0.1.6 blocks
    public static final byte MYCELIUM = (byte) 225, RED_CAP = (byte) 226, BROWN_CAP = (byte) 227, MUSHROOM_STEM = (byte) 228,
            SANDSTONE = (byte) 229, LILY_PAD = (byte) 230, VINES = (byte) 231, PEAT = (byte) 232, SCRUB_BUSH = (byte) 233,
            RED_TOADSTOOL = (byte) 234, BROWN_TOADSTOOL = (byte) 235, MARSHDUST_ORE = (byte) 236, REEDS = 99;

    /** Settings used by {@link BiomeProvider} lookups (set whenever a world starts generating). */
    static volatile MarshintineWorldgenSettings active = MarshintineWorldgenSettings.defaults();

    // ------------------------------------------------------------------------------------------
    // World-wide column rules (pure functions of seed and x/z)
    // ------------------------------------------------------------------------------------------

    public static double continentalness(long seed, int wx, int wz) {
        return continentalness(seed, wx, wz, active);
    }

    public static double continentalness(long seed, int wx, int wz, MarshintineWorldgenSettings s) {
        double c = fbm2(seed ^ S_CONT, wx, wz, s.continentScale, 5) * 1.65 - 0.02;
        // Keep the spawn area on land: lift continentalness gently near the origin
        double d = Math.sqrt((double) wx * wx + (double) wz * wz);
        if (d < 400) c = Math.max(c, lerp(0.18, c, smoothstep(150, 400, d)));
        return c;
    }

    /** Ocean temperature in about [-1, 1]: frozen .. coral. */
    public static double oceanTemperature(long seed, int wx, int wz) {
        return fbm2(seed ^ S_OTEMP, wx, wz, 1300, 3) * 1.6;
    }

    /** Terrain description of one column. */
    public static final class ColumnInfo {
        public double cont;
        public int surface;            // highest solid ground block (sea floor under water)
        public boolean ocean;          // water above the ground up to SEA_LEVEL
        public boolean deep;           // deep-ocean variant (floor below the continental shelf)
        public boolean beach;
        public BiomeProvider.Biome biome;
        public int bergTop = Integer.MIN_VALUE, bergBottom;  // iceberg ice span (inclusive) when present
        public boolean bergSpire;      // peak column (snow-capped)
        public boolean bergRim;        // outer ring of the berg: clear sea-ice accents at the waterline
        public double islandDist = -1;  // distance to an island centre inside its radius, else -1
        public boolean islandSkirt;     // sea floor raised by an island's underwater slopes (a seamount)
        public double river;            // river noise 0..1 where a river carves this column (v0.1.4)
        public boolean fungal;          // part of a Fungal Isle (v0.1.6)
        public boolean lopan;           // part of the Lopan Isles or their shallows (v0.1.73)
        public double frac;             /* v0.1.155 how far into its top block the smooth height reaches (0..1): natural slabs */
    }

    public static ColumnInfo column(long seed, int wx, int wz, MarshintineWorldgenSettings s, ColumnInfo out) {
        if (out == null) out = new ColumnInfo();
        double c = continentalness(seed, wx, wz, s);
        out.cont = c;
        out.bergTop = Integer.MIN_VALUE; out.islandDist = -1; out.bergSpire = false; out.bergRim = false; out.islandSkirt = false;
        out.river = 0; out.fungal = false; out.lopan = false;

        double h;
        double oceanFloor = oceanFloor(seed, wx, wz, c, s);
        if (c < s.coastThreshold) {
            h = oceanFloor;
        } else {
            double land = landHeight(seed, wx, wz, c, s);
            double coastT = smoothstep(s.coastThreshold, s.coastThreshold + 0.10, c);
            h = lerp(s.coastalFloorMax, land, coastT);
        }

        // Survival islands rise out of open sea
        double isle = islandHeight(seed, wx, wz, s, out);
        if (isle > h) { h = isle; out.islandSkirt = out.islandDist < 0; }
        // v0.1.73: the Lopan Isles, archipelagos in the warmer open seas
        if (c < s.coastThreshold) { double lop = MarshintineLopan.height(seed, wx, wz, s); if (lop > h) { h = lop; out.lopan = true; out.islandDist = -1; out.islandSkirt = false; } }

        // Rivers wind through the lowlands down to sea level (v0.1.4)
        if (c >= s.coastThreshold && out.islandDist < 0) {
            double r = riverCarve(seed, wx, wz, c, s, h);
            if (r > 0) {
                out.river = r;
                double bed = SEA_LEVEL - 1 - 3 * r;
                h = lerp(h, Math.min(h, bed), smoothstep(0, 0.6, r));
            }
        }

        int surf = (int) Math.floor(h);
        out.frac = h - surf;   /* v0.1.155 MarshintineNaturalSlabs */
        surf = Math.max(MIN_Y + 6, Math.min(s.peakLimit, surf));
        out.surface = surf;
        out.ocean = surf < SEA_LEVEL;
        out.deep = c < s.deepThreshold - s.deepTransition * 0.5 && out.islandDist < 0;
        out.beach = !out.ocean && surf <= SEA_LEVEL + 2 && c < s.coastThreshold + 0.11;
        out.biome = BiomeProvider.biomeFor(seed, wx, wz, c, out.ocean || (c < s.coastThreshold && out.islandDist < 0), out.deep);
        if (out.fungal && out.islandDist >= 0) out.biome = BiomeProvider.Biome.FUNGAL_ISLE;
        if (out.lopan && surf >= SEA_LEVEL) out.biome = BiomeProvider.Biome.LOPAN_ISLES;   // v0.1.73
        // Peat Bog pools sit below sea level inland: still the bog, not a sea (v0.1.6)
        if (c >= s.coastThreshold && out.islandDist < 0 && out.river < 0.35 && surf >= SEA_LEVEL - 3
                && BiomeProvider.landBiome(seed, wx, wz) == BiomeProvider.Biome.PEAT_BOG) { out.biome = BiomeProvider.Biome.PEAT_BOG; out.ocean = false; out.deep = false; out.beach = false; }
        // v0.1.72: the Delta's channels and pools are the Delta, not the sea (and no sand beaches along them)
        if (MarshintineDelta.on(s) && c >= s.coastThreshold && out.islandDist < 0 && out.river < 0.35 && surf >= SEA_LEVEL - 4
                && BiomeProvider.landBiome(seed, wx, wz) == BiomeProvider.Biome.BURTINAIN_DELTA) { out.biome = BiomeProvider.Biome.BURTINAIN_DELTA; out.ocean = false; out.deep = false; out.beach = false; }
        if (out.river > 0.35 && surf <= SEA_LEVEL) { out.biome = BiomeProvider.riverBiome(seed, wx, wz); out.deep = false; out.beach = false; }
        else if (out.beach && BiomeProvider.coldShore(seed, wx, wz)) out.biome = BiomeProvider.Biome.SNOWY_SHORE;
        if (out.ocean && out.islandDist < 0) icebergAt(seed, wx, wz, s, out);
        return out;
    }

    private static double oceanFloor(long seed, int wx, int wz, double c, MarshintineWorldgenSettings s) {
        double shelfT = smoothstep(s.coastThreshold, s.deepThreshold, c);
        double shelf = lerp(s.coastalFloorMax, s.coastalFloorMin, shelfT) + fbm2(seed ^ S_SHELF, wx, wz, 60, 3) * 2.0;
        double deepN = 0.5 + 0.5 * fbm2(seed ^ S_DEEP, wx, wz, 320, 4) * 1.4;
        double deepFloor = lerp(s.deepFloorMax, s.deepFloorMin, Math.max(0, Math.min(1, deepN)));
        double d = smoothstep(s.deepThreshold, s.deepThreshold - s.deepTransition, c);
        double floor = lerp(shelf, deepFloor, d);
        if (MarshintineWorld114.on(s) && d < 0.5) floor = MarshintineWorld114.kelpFloor(seed, wx, wz, floor);   // v0.1.14 Deep Kelp Forests
        return floor;
    }

    /** River strength at a column after fading out on high ground (rivers only cut the lowlands). */
    public static double riverCarve(long seed, int wx, int wz, double c, MarshintineWorldgenSettings s, double landH) {
        double r = BiomeProvider.riverStrength(seed, wx, wz, c, s);
        if (r <= 0) return 0;
        return r * smoothstep(SEA_LEVEL + 40, SEA_LEVEL + 14, landH);
    }

    /** True when a river really runs through this column (used by biome lookups such as F3 and water tint). */
    public static boolean riverAt(long seed, int wx, int wz, MarshintineWorldgenSettings s) {
        double c = continentalness(seed, wx, wz, s);
        if (c < s.coastThreshold || BiomeProvider.riverStrength(seed, wx, wz, c, s) <= 0.35) return false;
        return riverCarve(seed, wx, wz, c, s, landHeight(seed, wx, wz, c, s)) > 0.35;
    }

    private static final int[][] BLEND = {{0, 0}, {-28, 0}, {28, 0}, {0, -28}, {0, 28}, {-20, -20}, {20, 20}, {-20, 20}, {20, -20}};

    private static double landHeight(long seed, int wx, int wz, double c, MarshintineWorldgenSettings s) {
        double inland = smoothstep(s.coastThreshold, s.coastThreshold + 0.45, c);
        // Biome shape blended over a ~56 block footprint so biome borders never leave cliffs
        double hs = 0, valleyW = 0, cragW = 0, bogW = 0, glacW = 0, duneW = 0, moorW = 0, birchW = 0, springW = 0, basaltW = 0;
        boolean v114 = MarshintineWorld114.on(s);
        if (v114) {   // v0.1.14: smoothly interpolated weights (no steps where a sample crosses a border)
            double[] bw = MarshintineWorld114.blendWeights(seed, wx, wz);
            hs = bw[MarshintineWorld114.W_HS] * BLEND.length; valleyW = bw[MarshintineWorld114.W_VALLEY] * BLEND.length; cragW = bw[MarshintineWorld114.W_CRAG] * BLEND.length;
            bogW = bw[MarshintineWorld114.W_BOG] * BLEND.length; glacW = bw[MarshintineWorld114.W_GLAC] * BLEND.length; duneW = bw[MarshintineWorld114.W_DUNE] * BLEND.length;
            moorW = bw[MarshintineWorld114.W_MOOR] * BLEND.length; birchW = bw[MarshintineWorld114.W_BIRCH] * BLEND.length; springW = bw[MarshintineWorld114.W_SPRING] * BLEND.length;
            basaltW = bw[MarshintineWorld114.W_BASALT] * BLEND.length;
        } else for (int[] o : BLEND) {
            BiomeProvider.Biome b = BiomeProvider.landBiome(seed, wx + o[0], wz + o[1]);
            hs += b.heightScale;
            switch (b) {   // v0.1.14 biomes
                case HEATHER_MOORLAND -> moorW++; case SILVER_BIRCH_GLADE -> birchW++; case SULFUR_SPRINGS -> springW++; case BASALT_CAUSEWAY -> basaltW++;
                default -> { }
            }
            if (b == BiomeProvider.Biome.SLEEPY_VALLEY) valleyW++;
            if (b == BiomeProvider.Biome.WINDSWEPT_CRAGS) cragW++;
            if (b == BiomeProvider.Biome.PEAT_BOG) bogW++;
            if (b == BiomeProvider.Biome.GLACIAL_PEAKS) glacW++;
            if (b == BiomeProvider.Biome.GOLDEN_DUNES) duneW++;
        }
        hs /= BLEND.length; valleyW /= BLEND.length; cragW /= BLEND.length; bogW /= BLEND.length; glacW /= BLEND.length; duneW /= BLEND.length;
        moorW /= BLEND.length; birchW /= BLEND.length; springW /= BLEND.length; basaltW /= BLEND.length;
        // v0.1.14: the base height follows the continentalness spline (beach flats, then a gentle rise inland)
        double base = v114 ? SEA_LEVEL + MarshintineWorld114.contSpline(c - s.coastThreshold) : SEA_LEVEL + 3 + inland * 22;
        double hills = fbm2(seed ^ S_HILL, wx, wz, s.hillScale, 5) * s.hillHeight * hs;
        double ridge = ridged2(seed ^ S_RIDGE, wx, wz, s.mountainScale, 5);
        double erosion = fbm2(seed ^ S_EROS, wx, wz, 760, 3);
        double mtnMask = smoothstep(0.0, 0.26, c - s.coastThreshold) * (v114 ? MarshintineWorld114.erosionSpline(erosion) : smoothstep(0.32, -0.22, erosion));
        double mountains = mtnMask * Math.pow(ridge, 1.8) * s.mountainHeight;
        double megaMask = smoothstep(0.42, 0.78, fbm2(seed ^ S_MEGA, wx, wz, s.megaPeakScale, 3) * 1.6);
        double mega = megaMask * mtnMask * Math.pow(ridge, 1.7) * s.megaPeakHeight;
        double h = base + hills + mountains * (1 - valleyW) + mega * (1 - valleyW);
        if (v114) {   // peaks and valleys, then terraced foothills
            h += MarshintineWorld114.peaksValleys(seed, wx, wz, erosion, h) * inland * (1 - valleyW);
            h = MarshintineWorld114.terrace(seed, wx, wz, h, mtnMask);
        }
        // Windswept Crags: extra broken ridges and stepped cliffs
        if (cragW > 0) {
            double cr = ridged2(seed ^ S_CRAG, wx, wz, 90, 4);
            double steps = Math.floor(cr * 9) / 9.0;
            h += cragW * (Math.pow(cr, 1.3) * 46 + steps * 18) * smoothstep(0.0, 0.12, c - s.coastThreshold);
        }
        // Sleepy Valley: soft rolling hills held between Y 66 and 82
        if (valleyW > 0) {
            double roll = 66 + 8 + fbm2(seed ^ S_VALE, wx, wz, 70, 3) * 9;
            roll = Math.max(66, Math.min(82, roll));
            h = lerp(h, roll, smoothstep(0.0, 0.7, valleyW) * inland);
        }
        // Glacial Peaks (v0.1.6): jagged ice ranges from about Y 150 to 350+
        if (glacW > 0) {
            double g = ridged2(seed ^ S_GLAC, wx, wz, 180, 5);
            double peak = 140 + Math.pow(g, 1.35) * 230 + fbm2(seed ^ S_GLAC, wx, wz, 40, 3) * 14;
            h = lerp(h, Math.max(h, peak), smoothstep(0.0, 0.85, glacW) * inland);
        }
        // Golden Dunes (v0.1.6): long rolling sand ridges between Y 66 and 84
        if (duneW > 0) {
            double duneRidge = Math.abs(Math.sin(wx * 0.045 + fbm2(seed ^ S_DUNE, wx, wz, 90, 2) * 3.0)) * 9;
            double dune = 68 + duneRidge + fbm2(seed ^ S_DUNE, wx, wz, 60, 3) * 5;
            h = lerp(h, dune, smoothstep(0.0, 0.8, duneW) * inland);
        }
        // Peat Bog (v0.1.6): nearly flat wet ground at Y 62..66, murky pools where the noise dips
        if (v114 && (moorW > 0 || birchW > 0 || springW > 0 || basaltW > 0))
            h = MarshintineWorld114.biomeHeights(seed, wx, wz, h, inland, c, s, moorW, birchW, springW, basaltW);
        if (bogW > 0) h = lerp(h, bogHeight(seed, wx, wz), smoothstep(0.0, 0.75, bogW) * smoothstep(s.coastThreshold, s.coastThreshold + 0.06, c));   // visual polish: channels and hummocks, flat right to the coast
        if (MarshintineBiomes157.on(s)) h = MarshintineBiomes157.heights(seed, wx, wz, h, inland);   // v0.1.57 Extreme Hills
        if (MarshintineBiomes168.on(s)) h = MarshintineBiomes168.heights(seed, wx, wz, h, inland, s);   // v0.1.68 the Lowlands lie flat (v0.1.69: rougher)
        if (MarshintineDelta.on(s)) h = MarshintineDelta.heights(seed, wx, wz, h, inland);   // v0.1.72 the BurTINAIN Delta: banks and braided channels
        h = MarshintineBiomes174.heights(seed, wx, wz, h, inland, s);   // v0.1.74 Badlands mesas and hoodoos; the Stone Spires
        // Soft ceiling: compress anything above 600 so peaks never reach the build limit
        double soft = s.peakLimit - 60;
        if (h > soft) h = soft + (h - soft) * 60.0 / (60.0 + (h - soft));
        return h;
    }

    private static final int ISLE_CELL = 192;

    private static double islandHeight(long seed, int wx, int wz, MarshintineWorldgenSettings s, ColumnInfo out) {
        int gx = Math.floorDiv(wx, ISLE_CELL), gz = Math.floorDiv(wz, ISLE_CELL);
        double best = Double.NEGATIVE_INFINITY;
        double islandChance = MarshintineStructureRules.enabled("marshintine:survival_island", true)
                ? MarshintineStructureRules.dbl("marshintine:survival_island", "chance", s.islandChance) : 0;
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            long hsh = hash(seed ^ S_ISLE, gx + ox, gz + oz);
            if (unit(hsh) >= islandChance) continue;
            int cxw = (gx + ox) * ISLE_CELL + 40 + (int) ((hsh >>> 8) % (ISLE_CELL - 80));
            int czw = (gz + oz) * ISLE_CELL + 40 + (int) ((hsh >>> 24) % (ISLE_CELL - 80));
            // Centre the trunk column away from chunk edges so the tree canopy never crosses a border
            cxw = (cxw & ~15) + 6 + (int) ((hsh >>> 40) & 3);
            czw = (czw & ~15) + 6 + (int) ((hsh >>> 44) & 3);
            if (continentalness(seed, cxw, czw, s) > s.coastThreshold - 0.08) continue; // open sea only
            double r = 9 + (hsh >>> 50) % 6;
            double d = Math.hypot(wx - cxw, wz - czw);
            double wobble = noise2(seed ^ S_ISLE, wx * 0.11, wz * 0.11) * 1.6;
            double hgt;
            if (d < r + wobble) {
                double t = d / (r + wobble);
                hgt = SEA_LEVEL + 1 + 4.5 * (1 - t * t);
                out.islandDist = d;
                out.fungal = ((hsh >>> 56) & 3) == 0;   // one island in four is a Fungal Isle (v0.1.6)
            } else {
                hgt = SEA_LEVEL + 1 - (d - r - wobble) * 1.4;
            }
            if (hgt > best) best = hgt;
        }
        return best;
    }

    private static final int BERG_CELL = 48;

    /**
     * Icebergs: wide, grounded bodies that straddle the waterline. Each berg has an irregular outline (radius
     * 7..14 plus noise), is widest around Y 55..68, rises into jagged peaks and ridges up to Y 72..88 and
     * reaches down to Y 35..55 below the surface (never past the sea floor). The body is opaque packed ice
     * with snow on top; clear sea ice only rims it at the waterline.
     */
    /** True when the berg seeded at (cxw, czw) exists: cold water at its centre (frozen seas carry fewer, larger fields). */
    static boolean bergCentre(long seed, int cxw, int czw, long hsh, MarshintineWorldgenSettings s) {
        double t = oceanTemperature(seed, cxw, czw);
        if (t >= -0.15) return false;
        return t >= -0.45 || unit(hsh) < s.iceBergChance * 0.45;
    }

    // ------------------------------------------------------------------------------------------
    // Peat Bog channels (visual polish)
    // ------------------------------------------------------------------------------------------

    static final long S_BOGCH = 0x42434831L, S_BOGCH2 = 0x42434832L, S_BOGP = 0x424F4750L, S_HUMM = 0x48554D4DL;
    /** Wetness at or above this is open water: tuned so channels and pools cover about half of a bog. */
    public static final double BOG_WET = 0.515, BOG_BANK = 0.43;

    /**
     * Bog wetness: two networks of winding channels (the zero lines of low-frequency noise, so they meander and join
     * up) plus broad pools where a third noise is high. Pure and continuous, so channels run straight across chunks.
     */
    public static double bogWetness(long seed, int wx, int wz) {
        double c1 = 1.0 - Math.abs(fbm2(seed ^ S_BOGCH, wx, wz, 54, 2)) * 3.2;
        double c2 = 1.0 - Math.abs(fbm2(seed ^ S_BOGCH2, wx + 911, wz - 377, 33, 2)) * 3.6;
        double pools = fbm2(seed ^ S_BOGP, wx, wz, 24, 2);
        return Math.max(Math.max(c1, c2 * 0.92), 0.0) * 0.72 + pools * 0.55;
    }

    /**
     * Bog ground height: open water sits on beds at Y 61..63 (1 to 3 blocks of water up to Y 64, deeper toward the
     * middle of a channel); between them the peat rises into mossy hummocks at Y 64..66.
     */
    public static double bogHeight(long seed, int wx, int wz) {
        double w = bogWetness(seed, wx, wz);
        if (w >= BOG_WET) return SEA_LEVEL - 0.5 - Math.min(1.0, (w - BOG_WET) / 0.30) * 2.4;   // floors to 63..61
        double hummock = Math.max(0.0, fbm2(seed ^ S_HUMM, wx, wz, 9, 2)) * 2.6;
        double nearWater = smoothstep(BOG_BANK, BOG_WET, w);                                   // banks flatten toward the water
        return SEA_LEVEL + 0.3 + hummock * (1.0 - nearWater);
    }

    private static void icebergAt(long seed, int wx, int wz, MarshintineWorldgenSettings s, ColumnInfo out) {
        // Visual polish: whether a berg exists, and how likely, is decided at the berg's own centre (from the smooth
        // ocean temperature, as the biome map does), never per column, so a berg crossing a sea-biome edge or a chunk
        // border is generated whole instead of being sliced off where the column's biome changes.
        if (oceanTemperature(seed, wx, wz) >= 0.0) return;   // warm water: no berg reaches this far (temperature varies over ~1300 blocks)
        int gx = Math.floorDiv(wx, BERG_CELL), gz = Math.floorDiv(wz, BERG_CELL);
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            long hsh = hash(seed ^ S_BERG, gx + ox, gz + oz);
            if (unit(hsh) >= s.iceBergChance) continue;
            int cxw = (gx + ox) * BERG_CELL + 12 + (int) ((hsh >>> 8) % (BERG_CELL - 24));
            int czw = (gz + oz) * BERG_CELL + 12 + (int) ((hsh >>> 24) % (BERG_CELL - 24));
            double r = 7 + (hsh >>> 40) % 8;                                        // 7..14
            double dx = wx - cxw, dz = wz - czw;
            if (dx * dx + dz * dz > (r * 1.34 + 2) * (r * 1.34 + 2)) continue;      // quick reject before the centre test
            if (!bergCentre(seed, cxw, czw, hsh, s)) continue;
            double ang = Math.atan2(dz, dx);
            // lumpy outline: low-frequency lobes plus fine noise
            double lobe = 1.0 + 0.22 * Math.sin(ang * 3 + ((hsh >>> 4) & 7)) + 0.12 * Math.sin(ang * 5 + ((hsh >>> 12) & 7));
            double d = Math.hypot(dx, dz) / lobe + noise2(seed ^ S_BERG, wx * 0.21, wz * 0.21) * 1.4;
            if (d >= r) continue;
            double t = d / r;                                                        // 0 centre .. 1 edge
            int peak = 8 + (int) ((hsh >>> 48) % 17);                                // peak 72..88
            double ridge = Math.abs(noise2(seed ^ (S_BERG + 11), wx * 0.18, wz * 0.18)); // jagged ridges
            double prof = Math.pow(1 - t, 1.25) * (0.62 + 0.55 * ridge);
            int top = SEA_LEVEL + 1 + (int) Math.round(peak * Math.min(1.0, prof));
            if (t > 0.86) top = SEA_LEVEL + 1;                                      // shelf of ice at the edge
            int depth = 9 + (int) ((hsh >>> 56) % 21);                               // bottom 35..55
            int bottom = SEA_LEVEL - (int) Math.round(depth * Math.pow(Math.max(0, 1 - t * t), 0.6));
            bottom = Math.min(SEA_LEVEL - 1, Math.max(out.surface + 1, bottom));
            if (top > out.bergTop) {
                out.bergTop = top; out.bergBottom = bottom;
                out.bergSpire = top >= SEA_LEVEL + 3; out.bergRim = t > 0.80;
            } else if (out.bergTop != Integer.MIN_VALUE) {
                out.bergBottom = Math.min(out.bergBottom, bottom);
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Chunk generation
    // ------------------------------------------------------------------------------------------

    public static void generate(Chunk c, long seed, RbiContentLoader.LoadedProject project,
                                MarshintineWorldgenSettings s, int worldType) {
        active = s;
        if (MarshintinePresets.generate(c, s, seed)) return;   // v0.1.20 Superflat and Skyblock
        int bx = c.cx * 16, bz = c.cz * 16;
        ColumnInfo[] col = new ColumnInfo[18 * 18];
        for (int x = -1; x <= 16; x++) for (int z = -1; z <= 16; z++)
            col[(x + 1) * 18 + (z + 1)] = column(seed, bx + x, bz + z, s, null);
        Random rng = new Random(mix(seed ^ (c.cx * 341873128712L + c.cz * 132897987541L)));

        // 1. Base column fill
        int[] slopes = new int[256];
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            slopes[lx * 16 + lz] = slopeAt(col, lx, lz);
            fillColumn(c, seed, s, bx + lx, bz + lz, lx, lz, ci, slopes[lx * 16 + lz], rng);
        }
        if (MarshintineOverhangs.on(s)) MarshintineOverhangs.shape(c, seed, s, col, slopes);   // v0.1.56: classic 3D overhangs on wild high ground

        // 2. Carvers
        if (MarshintineCaves186.on(s)) MarshintineCaves186.carve(c, seed, s, col);   /* v0.1.186 the Caves Overhaul: tunnels, noodles, caverns with pillars, flooded caves, ravines, cave life */
        else {
        if (s.useCaves) carveCaves(c, seed, s, col);
        if (MarshintineCaves158.on(s)) MarshintineCaves158.carve(c, seed, s, col);   // v0.1.58 winding tunnels, rooms, pillar halls
        if (s.useRavines) carveRavines(c, seed, s, col);
        }

        // 3. Ores and underground blobs
        placeOres(c, seed, s);

        // 4. Underground features, each kept at least 4 blocks below the lowest ground (or sea floor) of the chunk
        int minGround = Integer.MAX_VALUE;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) minGround = Math.min(minGround, col[(lx + 1) * 18 + (lz + 1)].surface);
        int roof = minGround - 4;
        if (s.useLavaLakes) lavaPool(c, seed, s, roof);
        if (s.useDungeons) mossyDungeons(c, seed, s, roof);
        decorateCaves(c, rng);
        if (MarshintineCaveBiomes.on(s)) MarshintineCaveBiomes.apply(c, seed, roof);   // v0.1.30 cave biomes and echoing chasms
        if (MarshintineCaveBiomes159.on(s)) MarshintineCaveBiomes159.apply(c, seed, roof);   // v0.1.59 Frostvaults, Mushroom Grottos, The Old Bones
        if (MarshintineRavines160.on(s)) MarshintineRavines160.generate(c, seed, col);   // v0.1.60 Great Ravines of lava and water
        if (MarshintineWorld114.on(s)) MarshintineGeodes.generate(c, seed, worldType, roof);   // v0.1.14 Crystal and Corundum Geodes
        else geode(c, seed, worldType, roof);
        // v0.1.7: branching timbered mineshafts replace the old straight shafts; slate rooms, complexes, speleothems
        MarshintineDeepStructures.generate(c, seed, roof, s.useMineShafts, s.useDungeons, s.genVersion);   /* v0.1.151 knows the version */
        if (MarshintineWorld114.on(s) && s.useDungeons) MarshintineDwarvenCity.generate(c, seed);   // v0.1.14 Abandoned Dwarven Cities
        boolean structures = MarshintineWorldStart.structures(s);   // v0.1.69: STRUCTURES: OFF
        if (structures) MarshintineUndergroundDungeonGen.carveSubterraneanBossArena(c, seed, roof);

        // 5. Oceans
        decorateSeabed(c, seed, col, rng);
        if (s.useTemples) seaTemple(c, seed, s, col);

        // 6. Land surface
        if (s.useWaterLakes) waterLake(c, seed, s, col);
        surfaceDecor(c, seed, s, col, rng, worldType);
        if (MarshintineWorld114.on(s)) MarshintineWorld114.decorate(c, seed, s, col, worldType);   // v0.1.14 biome features and details
        if (structures) MarshintineVillages.generate(c, seed, s);   // v0.1.15 abandoned villages (realms made with v0.1.15 or later)
        if (structures) MarshintineShrines.generate(c, seed, s);   // v0.1.75 wayside shrines to the ten gods
        if (structures) MarshintineWaystations.generateTowers(c, seed, s);   /* v0.1.146 waystation towers */
        if (structures) MarshintineSkyGate.ruins(c, seed, s);   // v0.1.94 ruined Sky Gates
        islandDecor(c, seed, col);
        if (structures) {
            landmarks(c, seed, s, col, project, rng);
            RbiNbtStructureEngine.tryPlaceRbiNbtStructures(c, seed, worldType);
        }
        if (s.useSkyIslands) MarshintineSkyIslandsGen.generateSkyIslands(c, seed, worldType);
        if (s.preset == MarshintinePresets.DEEP_CAVERN && c.cx == 0 && c.cz == 0) MarshintinePresets.carveDeepRoom(c, seed);   // v0.1.20
        if (structures && MarshintineStratosphere.on(s)) MarshintineStratosphere.buildCitadel(seed, c.cx, c.cz, (x, y, z, id, meta) -> {   // v0.1.19 Sky Citadels
            int lx = x - c.cx * 16, lz = z - c.cz * 16;
            c.set(lx, y, lz, id);
            if (meta != 0) c.setMeta(lx, y, lz, meta);
        });
        if (MarshintineOldKeeps.on(s)) MarshintineOldKeeps.buildKeep(seed, c.cx, c.cz, (x, y, z, id, meta) -> {   // v0.1.22 Old Keeps
            int lx = x - c.cx * 16, lz = z - c.cz * 16;
            c.set(lx, y, lz, id);
            c.setMeta(lx, y, lz, meta);
        }, (p, table) -> MarshintineLootEngine.registerLootChest(p[0], p[1], p[2], MarshintineLootEngine.has(table) ? table : "marshintine:dungeon_chest"));

        if (MarshintineUndercity.on(s)) {   /* v0.1.136 the Undercity Stations of the Marshintine Portal Network */
            int[] sf = new int[256];
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) sf[lx * 16 + lz] = col[(lx + 1) * 18 + (lz + 1)].surface;
            MarshintineUndercity.apply(c, seed, s, sf);
        }
        if (MarshintineNaturalSlabs.on(s)) MarshintineNaturalSlabs.apply(c, col);   /* v0.1.155 half steps where the land climbs by one */
        anchorSeaPlants(c);
        c.trimEmptySections();
    }

    private static int slopeAt(ColumnInfo[] col, int lx, int lz) {
        int h = col[(lx + 1) * 18 + (lz + 1)].surface, m = 0;
        m = Math.max(m, Math.abs(h - col[(lx + 2) * 18 + (lz + 1)].surface));
        m = Math.max(m, Math.abs(h - col[lx * 18 + (lz + 1)].surface));
        m = Math.max(m, Math.abs(h - col[(lx + 1) * 18 + (lz + 2)].surface));
        m = Math.max(m, Math.abs(h - col[(lx + 1) * 18 + lz].surface));
        return m;
    }

    private static void fillColumn(Chunk c, long seed, MarshintineWorldgenSettings s, int wx, int wz, int lx, int lz,
                                   ColumnInfo ci, int slope, Random rng) {
        int surf = ci.surface;
        BiomeProvider.Biome b = ci.biome;
        byte top, filler; int fillerDepth;
        int snowLine = s.snowLine + (int) Math.round(noise2(seed ^ S_SNOW, wx * 0.05, wz * 0.05) * 14);

        int biomeSnow = MarshintineBiomeConfig.get().snowAbove[b.ordinal()];
        if (ci.ocean) {
            byte[] mats = seabedMaterials(seed, wx, wz, ci);
            top = mats[0]; filler = mats[1]; fillerDepth = mats[2];
        } else if (b == BiomeProvider.Biome.SNOWY_SHORE) {
            top = (hash(seed ^ S_SNOW, wx, wz) & 3) == 0 ? GRAVEL : SNOW; filler = GRAVEL; fillerDepth = 3;
        } else if (b == BiomeProvider.Biome.GLACIAL_PEAKS) {
            // Glacial Peaks (v0.1.6): snowfields over packed ice, bare blue ice on the steep faces
            top = slope >= 4 ? PACKED_ICE : SNOW; filler = PACKED_ICE; fillerDepth = 3 + (int) (hash(seed ^ S_GLAC, wx, wz) & 3);
        } else if (b == BiomeProvider.Biome.GOLDEN_DUNES) {
            top = SAND; filler = SAND; fillerDepth = 4;
        } else if (b == BiomeProvider.Biome.PEAT_BOG) {
            double patch = noise2(seed ^ S_BOGH, wx / 9.0, wz / 9.0), wet = bogWetness(seed, wx, wz);
            if (surf < SEA_LEVEL) top = patch > 0.15 ? CLAY : PEAT;                 // channel and pool beds
            else if (wet >= BOG_BANK) top = patch > 0.0 ? CLAY : PEAT;              // visual polish: clay and peat banks
            else if (surf >= SEA_LEVEL + 1) top = patch > -0.35 ? LUSH_MOSS : PEAT; // mossy peat hummocks
            else top = patch > 0.45 ? PEAT : (patch < -0.55 ? CLAY : GRASS);
            filler = PEAT; fillerDepth = 3;
        } else if (b == BiomeProvider.Biome.BURTINAIN_DELTA) {   // v0.1.72: mud flats, grass and moss banks
            byte[] tf = MarshintineDelta.surface(seed, wx, wz, surf); top = tf[0]; filler = tf[1]; fillerDepth = 3;
        } else if (ci.beach || (ci.islandDist >= 0 && surf <= SEA_LEVEL + 2)) {
            top = SAND; filler = SAND; fillerDepth = 4;
        } else if (biomeSnow != BiomeProvider.NO_SNOW && surf >= biomeSnow && surf < snowLine) {
            // Snowy land biomes (and Windswept Crags above Y 140): snow over soil, bare stone on steep faces
            boolean tundraIce = b == BiomeProvider.Biome.SNOWY_TUNDRA && slope <= 1 && surf <= SEA_LEVEL + 24
                    && noise2(seed ^ S_TUNDRA_ICE, wx / 18.0, wz / 18.0) > 0.42;
            top = tundraIce ? ICE : (slope >= 5 ? STONE : SNOW);
            filler = b == BiomeProvider.Biome.WINDSWEPT_CRAGS ? STONE : DIRT; fillerDepth = b == BiomeProvider.Biome.WINDSWEPT_CRAGS ? 1 : 3;
        } else if (b == BiomeProvider.Biome.WINDSWEPT_CRAGS && slope >= 3 && surf > SEA_LEVEL + 6) {
            top = (hash(seed ^ S_CRAG, wx, wz) & 7) == 0 ? GRAVEL : STONE; filler = STONE; fillerDepth = 1;
        } else if (surf >= snowLine) {
            top = slope >= 5 ? STONE : SNOW; filler = STONE; fillerDepth = 1;
        } else if (slope >= 5 && surf > SEA_LEVEL + 12) {
            top = STONE; filler = STONE; fillerDepth = 1;
        } else if (surf > s.treeLine && slope >= 3) {
            top = GRAVEL; filler = STONE; fillerDepth = 2;
        } else {
            top = GRASS; filler = DIRT; fillerDepth = 3 + (int) (hash(seed, wx, wz) & 1);
            if (b == BiomeProvider.Biome.MISTY_LOCHS && surf <= SEA_LEVEL + 1 && (hash(seed ^ 7, wx, wz) & 15) == 0) top = QUICKSAND;
        }

        // Bedrock floor (solid at MIN_Y, ragged up to MIN_Y + 3)
        long bh = hash(seed ^ 0x4245L, wx, wz);
        int bedTop = s.bedrockFloor + (int) (bh & 3);
        for (int y = MIN_Y; y <= Math.min(bedTop, surf); y++) c.set(lx, y, lz, BEDROCK);
        for (int y = Math.max(bedTop + 1, MIN_Y); y <= surf - fillerDepth; y++) c.set(lx, y, lz, STONE);   // v0.1.18: bedrock is deep below now
        for (int y = Math.max(bedTop + 1, surf - fillerDepth + 1); y < surf; y++) c.set(lx, y, lz, filler);
        if (surf > bedTop) c.set(lx, surf, lz, top);
        if (b == BiomeProvider.Biome.GOLDEN_DUNES)   // sandstone shelf under the dune sand
            for (int y = Math.max(bedTop + 1, surf - fillerDepth - 6); y <= surf - fillerDepth; y++) c.set(lx, y, lz, SANDSTONE);

        // Water body
        if (surf < SEA_LEVEL) {
            boolean frozen = b == BiomeProvider.Biome.FROZEN_SEA || b == BiomeProvider.Biome.DEEP_FROZEN_SEA || b == BiomeProvider.Biome.FROZEN_RIVER;
            for (int y = surf + 1; y <= SEA_LEVEL; y++) c.set(lx, y, lz, WATER);
            if (frozen && ci.islandDist < 0) c.set(lx, SEA_LEVEL, lz, ICE);
        }

        // Iceberg: solid packed ice, snow on everything above Y 65, clear ice only on the rim at the waterline
        if (ci.bergTop != Integer.MIN_VALUE) {
            for (int y = ci.bergBottom; y <= ci.bergTop; y++) c.set(lx, y, lz, PACKED_ICE);
            if (ci.bergTop > SEA_LEVEL) {
                c.set(lx, ci.bergTop, lz, SNOW);
                if (ci.bergTop >= SEA_LEVEL + 4 && (hash(seed ^ S_SNOW, wx, wz) & 3) != 0) c.set(lx, ci.bergTop - 1, lz, SNOW);
            }
            if (ci.bergRim) for (int y = Math.max(ci.bergBottom, SEA_LEVEL - 1); y <= Math.min(ci.bergTop - 1, SEA_LEVEL + 1); y++) c.set(lx, y, lz, ICE);
        }
        if (MarshintineWorld114.on(s)) MarshintineWorld114.surface(c, seed, s, wx, wz, lx, lz, ci, slope);   // v0.1.14 basalt, peat and granite, springs
    }

    /** {top, filler, fillerDepth} for a sea floor column, following the ocean biome matrix. */
    private static byte[] seabedMaterials(long seed, int wx, int wz, ColumnInfo ci) {
        double p1 = noise2(seed ^ S_PATCH, wx / 22.0, wz / 22.0);
        double p2 = noise2(seed ^ (S_PATCH + 1), wx / 17.0, wz / 17.0);
        switch (ci.biome) {
            case FROZEN_RIVER: case VALLEY_RIVER:   // river beds: gravel with clay banks
                return new byte[]{p1 > 0.25 ? CLAY : GRAVEL, GRAVEL, 2};
            case FROZEN_SEA: case DEEP_FROZEN_SEA:
            case COLD_SEA: case DEEP_COLD_SEA:
                return new byte[]{p1 > 0.35 ? STONE : GRAVEL, GRAVEL, 3};
            case TROPICAL_SEA: case CORAL_SEA:
                return new byte[]{SAND, SAND, 4};
            case DEEP_TROPICAL_SEA: case DEEP_CORAL_SEA:
                return new byte[]{p1 > 0.3 ? GRAVEL : SAND, SAND, 3};
            case DEEP_TEMPERATE_SEA:
                return new byte[]{p1 > 0.0 ? GRAVEL : STONE, GRAVEL, 2};
            default: // classic temperate seabed: patches of sand, gravel and clay
                if (ci.surface >= 48 && p2 > 0.32) return new byte[]{CLAY, CLAY, 2};
                if (p1 > 0.22) return new byte[]{GRAVEL, GRAVEL, 3};
                return new byte[]{SAND, SAND, 3};
        }
    }

    // ------------------------------------------------------------------------------------------
    // Carvers
    // ------------------------------------------------------------------------------------------

    private static boolean carvable(byte b) {
        return b == STONE || b == DIRT || b == GRASS || b == GRAVEL || b == SAND || b == CLAY || b == SNOW
                || b == COAL_ORE || b == COBALT_ORE || b == AMETHYST_ORE || b == SMOOTH_STONE || b == SULFUR;
    }

    /** May a carver open this cell? Never under or next to water, and never through a thin roof under the sea. */
    static boolean mayCarve(Chunk c, ColumnInfo ci, int lx, int y, int lz) {
        if (y <= MIN_Y + 4) return false;
        if (ci.ocean || ci.surface <= SEA_LEVEL + 2) { if (y > ci.surface - 8) return false; }
        if (y > ci.surface) return false;
        return carvable(c.get(lx, y, lz));
    }

    private static void carveCaves(Chunk c, long seed, MarshintineWorldgenSettings s, ColumnInfo[] col) {
        int maxTop = MIN_Y;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) maxTop = Math.max(maxTop, col[(lx + 1) * 18 + (lz + 1)].surface);
        int y0 = Math.max(s.caveMinY, MIN_Y + 4) & ~3, y1 = maxTop + 4;
        int ny = (y1 - y0) / 4 + 2;
        int bx = c.cx * 16, bz = c.cz * 16;
        float[] ax0 = new float[ny], ax1 = new float[ny], bx0 = new float[ny], bx1 = new float[ny];
        // Sample the cave fields on a 4-block lattice and interpolate (keeps generation fast at any height)
        float[] fa = new float[5 * 5 * ny], fb = new float[5 * 5 * ny], fc = new float[5 * 5 * ny];
        for (int i = 0; i < 5; i++) for (int k = 0; k < 5; k++) for (int j = 0; j < ny; j++) {
            double x = bx + i * 4, y = y0 + j * 4, z = bz + k * 4;
            int idx = (i * 5 + k) * ny + j;
            fa[idx] = (float) fbm3(seed ^ S_CAVE_A, x, y, z, 70, 46, 2);
            fb[idx] = (float) fbm3(seed ^ S_CAVE_B, x, y, z, 70, 46, 2);
            fc[idx] = y < 40 ? (float) noise3(seed ^ S_CAVERN, x / 64.0, y / 34.0, z / 64.0) : -1f;
        }
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            int top = Math.min(ci.surface, y1 - 1);
            int i0 = lx >> 2, k0 = lz >> 2; float tx = (lx & 3) / 4f, tz = (lz & 3) / 4f;
            // v0.1.47: the x part of the lattice interpolation once per column, not per block (the same float steps, so the same caves)
            int jn = Math.min(ny, Math.max(0, ((top - y0) >> 2) + 2));   // only the lattice rows this column reaches
            lineX(fa, i0, k0, tx, ny, jn, ax0, ax1); lineX(fb, i0, k0, tx, ny, jn, bx0, bx1);
            for (int y = y0; y <= top; y++) {
                int j0 = (y - y0) >> 2; float ty = ((y - y0) & 3) / 4f;
                float a = tri2(ax0, ax1, j0, ty, tz), b = tri2(bx0, bx1, j0, ty, tz);
                // Tunnels narrow near the surface so entrances stay modest
                float t = 0.075f * (y > ci.surface - 12 ? 0.6f : 1f);
                boolean open = Math.abs(a) < t && Math.abs(b) < t;
                if (!open && y < 40) open = tri(fc, i0, k0, j0, tx, ty, tz, ny) > 0.42f;
                if (!open || !mayCarve(c, ci, lx, y, lz)) continue;
                c.set(lx, y, lz, y <= MIN_Y + 12 ? MAGMA : AIR);   // deep caves pool with magma
                // Re-grass exposed dirt below an opened grass column
                if (y == ci.surface && c.get(lx, y - 1, lz) == DIRT) c.set(lx, y - 1, lz, GRASS);
            }
        }
    }

    /** The x-interpolated lattice values of one column for every j, at k (x0) and k + 1 (x1), exactly as tri() makes them. */
    private static void lineX(float[] f, int i, int k, float tx, int ny, int jn, float[] x0, float[] x1) {
        for (int j = 0; j < jn; j++) {
            int a = (i * 5 + k) * ny + j, b = ((i + 1) * 5 + k) * ny + j, cc = (i * 5 + k + 1) * ny + j, d = ((i + 1) * 5 + k + 1) * ny + j;
            x0[j] = f[a] + (f[b] - f[a]) * tx; x1[j] = f[cc] + (f[d] - f[cc]) * tx;
        }
    }

    /** tri() from lineX's values: the y and z steps, in tri()'s order. */
    private static float tri2(float[] x0, float[] x1, int j, float ty, float tz) {
        float x00 = x0[j], x01 = x1[j], x10 = x0[j + 1], x11 = x1[j + 1];
        float y0 = x00 + (x10 - x00) * ty, y1 = x01 + (x11 - x01) * ty;
        return y0 + (y1 - y0) * tz;
    }

    private static float tri(float[] f, int i, int k, int j, float tx, float ty, float tz, int ny) {
        int a = (i * 5 + k) * ny + j, b = ((i + 1) * 5 + k) * ny + j, cc = (i * 5 + k + 1) * ny + j, d = ((i + 1) * 5 + k + 1) * ny + j;
        float x00 = f[a] + (f[b] - f[a]) * tx, x01 = f[cc] + (f[d] - f[cc]) * tx;
        float x10 = f[a + 1] + (f[b + 1] - f[a + 1]) * tx, x11 = f[cc + 1] + (f[d + 1] - f[cc + 1]) * tx;
        float y0 = x00 + (x10 - x00) * ty, y1 = x01 + (x11 - x01) * ty;
        return y0 + (y1 - y0) * tz;
    }

    private static final int RAVINE_CELL = 128;

    private static void carveRavines(Chunk c, long seed, MarshintineWorldgenSettings s, ColumnInfo[] col) {
        int bx = c.cx * 16, bz = c.cz * 16;
        int gx0 = Math.floorDiv(bx - 100, RAVINE_CELL), gx1 = Math.floorDiv(bx + 116, RAVINE_CELL);
        int gz0 = Math.floorDiv(bz - 100, RAVINE_CELL), gz1 = Math.floorDiv(bz + 116, RAVINE_CELL);
        for (int gx = gx0; gx <= gx1; gx++) for (int gz = gz0; gz <= gz1; gz++) {
            long h = hash(seed ^ S_RAVINE, gx, gz);
            if (Math.floorMod(h, s.ravineChance) > 2) continue;           // about 3 in ravineChance cells
            double sx = gx * RAVINE_CELL + unit(mix(h)) * RAVINE_CELL, sz = gz * RAVINE_CELL + unit(mix(h + 1)) * RAVINE_CELL;
            double ang = unit(mix(h + 2)) * Math.PI * 2, len = 40 + unit(mix(h + 3)) * 60;
            double ex = sx + Math.cos(ang) * len, ez = sz + Math.sin(ang) * len;
            int midY = -40 + (int) (unit(mix(h + 4)) * 90);
            double halfH = 14 + unit(mix(h + 5)) * 16;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                double px = bx + lx + 0.5, pz = bz + lz + 0.5;
                double vx = ex - sx, vz = ez - sz;
                double t = Math.max(0, Math.min(1, ((px - sx) * vx + (pz - sz) * vz) / (vx * vx + vz * vz)));
                double d = Math.hypot(px - (sx + vx * t), pz - (sz + vz * t));
                double w = 1.2 + 3.2 * Math.sin(Math.PI * t);
                if (d >= w) continue;
                ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
                double k = 1 - (d / w) * (d / w);
                int lo = (int) (midY - halfH * k), hi = (int) (midY + halfH * k * 1.4);
                for (int y = lo; y <= hi; y++) {
                    if (!mayCarve(c, ci, lx, y, lz)) continue;
                    c.set(lx, y, lz, y <= MIN_Y + 12 ? MAGMA : AIR);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Ores (vein = chain of shrinking blobs along a short random segment; replaces stone only)
    // ------------------------------------------------------------------------------------------

    private static void placeOres(Chunk c, long seed, MarshintineWorldgenSettings s) {
        int oi = 0;
        for (MarshintineWorldgenSettings.Ore ore : s.ores) {
            Random r = new Random(mix(seed ^ (c.cx * 0x632BE59BD9B4E019L) ^ (c.cz * 0x8CB92BA72F3D8DD7L) ^ (++oi * 0x9E3779B97F4A7C15L)));
            for (int n = 0; n < ore.count; n++) {
                int x = r.nextInt(16), z = r.nextInt(16);
                int y = ore.minY + r.nextInt(Math.max(1, ore.maxY - ore.minY + 1));
                vein(c, r, x, y, z, ore.size, (byte) ore.blockId, ore.replacesOnlyStone);
            }
        }
        // Peat Bogs (v0.1.6): a shallow band of Marshdust Ore 8..24 blocks under the bog
        if (BiomeProvider.landBiome(seed, c.cx * 16 + 8, c.cz * 16 + 8) == BiomeProvider.Biome.PEAT_BOG) {
            Random r = new Random(mix(seed ^ 0x4D415253L ^ (c.cx * 31L + c.cz * 1009L)));
            for (int n = 0; n < 4; n++) vein(c, r, r.nextInt(16), SEA_LEVEL - 8 - r.nextInt(17), r.nextInt(16), 6, MARSHDUST_ORE, true);
        }
    }

    private static void vein(Chunk c, Random r, int x, int y, int z, int size, byte id, boolean onlyStone) {
        double ang = r.nextDouble() * Math.PI, spread = size / 8.0;
        double x0 = x + Math.sin(ang) * spread, x1 = x - Math.sin(ang) * spread;
        double z0 = z + Math.cos(ang) * spread, z1 = z - Math.cos(ang) * spread;
        double y0 = y + r.nextInt(3) - 1, y1 = y + r.nextInt(3) - 1;
        int steps = Math.max(1, size);
        for (int i = 0; i < steps; i++) {
            double f = (double) i / steps;
            double cx = x0 + (x1 - x0) * f, cy = y0 + (y1 - y0) * f, cz = z0 + (z1 - z0) * f;
            double rad = ((Math.sin(Math.PI * f) + 1) * r.nextDouble() * size / 16.0 + 1) / 2.0;
            int ax = (int) Math.floor(cx - rad), bx2 = (int) Math.floor(cx + rad);
            int ay = (int) Math.floor(cy - rad), by2 = (int) Math.floor(cy + rad);
            int az = (int) Math.floor(cz - rad), bz2 = (int) Math.floor(cz + rad);
            for (int px = Math.max(0, ax); px <= Math.min(15, bx2); px++) {
                double dx = (px + 0.5 - cx) / rad, dxx = dx * dx;
                if (dxx >= 1) continue;   // v0.1.47: the whole row is outside (the sum below can only be larger)
                for (int py = Math.max(MIN_Y + 4, ay); py <= Math.min(MAX_Y - 1, by2); py++) {
                    byte[] sec = c.sections[(py - InfiniteChunkWorld.MIN_Y) >> 4];
                    if (sec == null) continue;   // v0.1.47: an empty section is all air, which no vein replaces (output unchanged)
                    double dy = (py + 0.5 - cy) / rad, dxy = dxx + dy * dy;
                    if (dxy >= 1) continue;
                    for (int pz = Math.max(0, az); pz <= Math.min(15, bz2); pz++) {
                        double dz = (pz + 0.5 - cz) / rad;
                        if (dxy + dz * dz >= 1) continue;
                        byte cur = sec[InfiniteChunkWorld.sectionIndex(px, py, pz)];
                        if (cur == STONE || (!onlyStone && carvable(cur))) c.set(px, py, pz, id);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Underground features
    // ------------------------------------------------------------------------------------------

    private static void lavaPool(Chunk c, long seed, MarshintineWorldgenSettings s, int roof) {
        long h = hash(seed ^ 0x4C415641L, c.cx, c.cz);
        if (Math.floorMod(h, s.lavaLakeChance) != 0) return;
        int cx = 4 + (int) ((h >>> 8) & 7), cz = 4 + (int) ((h >>> 12) & 7), cy = -90 + (int) ((h >>> 16) % 70);
        if (cy + 3 > roof) return;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -2; dy <= 3; dy++) {
            double e = (dx * dx) / 16.0 + (dz * dz) / 16.0 + (dy * dy) / (dy < 0 ? 4.0 : 9.0);
            if (e >= 1) continue;
            int x = cx + dx, z = cz + dz, y = cy + dy;
            if (x < 0 || x > 15 || z < 0 || z > 15 || c.get(x, y, z) == BEDROCK) continue;
            c.set(x, y, z, dy <= 0 ? MAGMA : AIR);
        }
    }

    /** Classic small mossy rooms: valid only where the room touches 1..5 openings (so they join caves). */
    private static void mossyDungeons(Chunk c, long seed, MarshintineWorldgenSettings s, int roof) {
        Random r = new Random(mix(seed ^ 0x44554E47L ^ (c.cx * 31L) ^ (c.cz * 1_000_003L)));
        if (!MarshintineStructureRules.enabled("marshintine:dungeon", true)) return;
        String dungeonLoot = MarshintineStructureRules.str("marshintine:dungeon", "loot_table", "marshintine:dungeon_chest");
        if (!MarshintineLootEngine.has(dungeonLoot)) dungeonLoot = "marshintine:ruined_shrine_chest";
        int attempts = MarshintineStructureRules.intVal("marshintine:dungeon", "attempts", s.dungeonChance);
        for (int a = 0; a < attempts; a++) {
            int x = 4 + r.nextInt(8), z = 4 + r.nextInt(8), y = -80 + r.nextInt(140);
            int hx = 2 + r.nextInt(2), hz = 2 + r.nextInt(2);
            if (y + 4 > roof) continue;
            int openings = 0; boolean solidFloor = true;
            for (int dx = -hx - 1; dx <= hx + 1; dx++) for (int dz = -hz - 1; dz <= hz + 1; dz++) for (int dy = -1; dy <= 4; dy++) {
                byte b = c.get(x + dx, y + dy, z + dz);
                if ((dy == -1 || dy == 4) && !MarshintineMeshBuilder.isCutOccluder(b)) solidFloor = false;
                boolean wall = Math.abs(dx) == hx + 1 || Math.abs(dz) == hz + 1;
                if (wall && dy == 0 && b == AIR && c.get(x + dx, y + 1, z + dz) == AIR) openings++;
            }
            if (!solidFloor || openings < 1 || openings > 5) continue;
            for (int dx = -hx - 1; dx <= hx + 1; dx++) for (int dz = -hz - 1; dz <= hz + 1; dz++) for (int dy = -1; dy <= 4; dy++) {
                int px = x + dx, py = y + dy, pz = z + dz;
                boolean wall = Math.abs(dx) == hx + 1 || Math.abs(dz) == hz + 1 || dy == -1 || dy == 4;
                if (wall) {
                    if (c.get(px, py, pz) != AIR || dy == -1) c.set(px, py, pz, (dy == -1 && r.nextInt(4) != 0) || r.nextInt(3) == 0 ? MOSSY_COBBLESTONE : COBBLESTONE);
                } else c.set(px, py, pz, AIR);
            }
            int chests = 1 + r.nextInt(2);
            for (int k = 0; k < chests; k++) {
                int px = x + (k == 0 ? -hx : hx), pz = z;
                c.set(px, y, pz, CHEST);
                MarshintineLootEngine.registerLootChest(c.cx * 16 + px, y, c.cz * 16 + pz, dungeonLoot);
            }
            c.set(x, y, z, LANTERN);
            return; // at most one per chunk
        }
    }

    private static void decorateCaves(Chunk c, Random rng) {
        int topSec = c.topSection();
        if (topSec < 0) return;
        int maxY = Math.min(sectionBaseY(topSec) + 15, 200);
        for (int lx = 1; lx < 15; lx++) for (int lz = 1; lz < 15; lz++) {
            for (int y = MIN_Y + 6; y < maxY; y++) {
                if (c.get(lx, y, lz) != AIR) continue;
                byte above = c.get(lx, y + 1, lz), below = c.get(lx, y - 1, lz);
                if (above == STONE && c.get(lx, y + 2, lz) == STONE) {
                    int roll = rng.nextInt(48);
                    if (roll == 0 && c.get(lx, y - 1, lz) == AIR) c.set(lx, y, lz, STONE);
                    else if (roll == 1) c.set(lx, y, lz, GLOW_LICHEN);
                }
                if (below == STONE && y < 20 && isEnclosed(c, lx, y, lz)) {
                    double cave = Math.sin((c.cx * 16 + lx) * 0.03) + Math.cos((c.cz * 16 + lz) * 0.03);
                    if (cave > 0.65) {
                        c.set(lx, y - 1, lz, LUSH_MOSS);
                        if (rng.nextInt(9) == 0) c.set(lx, y, lz, GLOW_LICHEN);
                    } else if (cave < -0.65 && rng.nextInt(3) == 0) c.set(lx, y - 1, lz, SULFUR);
                    else if (y < -20 && rng.nextInt(70) == 0) { c.set(lx, y, lz, ROSE_CRYSTAL); if (c.get(lx, y + 1, lz) == AIR) c.set(lx, y + 1, lz, CORUNDUM); }
                }
            }
        }
    }

    /** True when the cell has rock overhead within 12 blocks (i.e. it is inside a cave, not open sky). */
    private static boolean isEnclosed(Chunk c, int lx, int y, int lz) {
        for (int d = 1; d <= 12; d++) if (MarshintineMeshBuilder.isCutOccluder(c.get(lx, y + d, lz))) return true;
        return false;
    }

    private static void geode(Chunk c, long seed, int worldType, int roof) {
        long h = hash(seed ^ 0x47454F44L, c.cx, c.cz);
        int mod = worldType == 4 ? 4 : 12;
        if (Math.floorMod(h, mod) != 0) return;
        int gx = 7, gy = -70 + (int) ((h >>> 20) % 60), gz = 7;
        if (gy + 5 > roof) return;
        for (int dx = -4; dx <= 4; dx++) for (int dy = -4; dy <= 4; dy++) for (int dz = -4; dz <= 4; dz++) {
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d <= 4.2 && d > 3.0) c.set(gx + dx, gy + dy, gz + dz, SULFUR);
            else if (d <= 3.0 && d > 1.9) c.set(gx + dx, gy + dy, gz + dz, (worldType == 4 || ((dx + dz) & 1) == 0) ? ROSE_CRYSTAL : AMETHYST_ORE);
            else if (d <= 1.9) c.set(gx + dx, gy + dy, gz + dz, AIR);
        }
        c.set(gx, gy - 1, gz, CHEST);
        MarshintineLootEngine.registerLootChest(c.cx * 16 + gx, gy - 1, c.cz * 16 + gz, "marshintine:geode_chamber_chest");
    }

    // ------------------------------------------------------------------------------------------
    // Oceans: seabed life, vents, reefs and ruined temples
    // ------------------------------------------------------------------------------------------

    public static final int VENT_TOP = -40, VENT_BOTTOM = -85, VENT_RARITY = 170;

    static boolean isDeepSea(BiomeProvider.Biome b) {
        return b == BiomeProvider.Biome.DEEP_TEMPERATE_SEA || b == BiomeProvider.Biome.DEEP_TROPICAL_SEA || b == BiomeProvider.Biome.DEEP_CORAL_SEA
                || b == BiomeProvider.Biome.DEEP_COLD_SEA || b == BiomeProvider.Biome.DEEP_FROZEN_SEA;
    }

    /**
     * A hydrothermal vent (v0.1.5): a magma vent is a magma chimney with a sulfur crust around its foot; a sulfur vent
     * is a sulfur stone chimney with a glowing magma mouth. The game draws bubble columns rising from vent tops.
     */
    static void vent(Chunk c, ColumnInfo[] col, int lx, int f, int lz, Random rng) {
        boolean sulfurVent = rng.nextBoolean();
        int hgt = 1 + rng.nextInt(3);
        for (int k = 1; k <= hgt; k++) c.set(lx, f + k, lz, sulfurVent ? (k == hgt ? MAGMA : SULFUR) : MAGMA);
        for (int d = 0; d < 4; d++) {
            int nx = lx + (d == 0 ? 1 : d == 1 ? -1 : 0), nz = lz + (d == 2 ? 1 : d == 3 ? -1 : 0);
            if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16) c.set(nx, col[(nx + 1) * 18 + (nz + 1)].surface, nz, sulfurVent ? MAGMA : SULFUR);
        }
    }

    private static void decorateSeabed(Chunk c, long seed, ColumnInfo[] col, Random rng) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (!ci.ocean || ci.islandDist >= 0) continue;
            int f = ci.surface, depth = SEA_LEVEL - f;
            if (c.get(lx, f + 1, lz) != WATER) continue;
            int wx = bx + lx, wz = bz + lz;
            // Hydrothermal vents (v0.1.5): on deep floors between Y -40 and -85, any deep sea
            if (f <= VENT_TOP && f >= VENT_BOTTOM && isDeepSea(ci.biome) && rng.nextInt(VENT_RARITY) == 0) { vent(c, col, lx, f, lz, rng); continue; }
            switch (ci.biome) {
                case TEMPERATE_SEA:
                    if (rng.nextInt(9) == 0) c.set(lx, f + 1, lz, SEA_GRASS);
                    else if (depth > 7 && rng.nextInt(30) == 0) kelp(c, lx, f + 1, lz, depth, rng);
                    break;
                case DEEP_TEMPERATE_SEA:
                    if (rng.nextInt(40) == 0) kelp(c, lx, f + 1, lz, Math.min(depth, 26), rng);
                    break;
                case TROPICAL_SEA:
                    if (rng.nextInt(3) == 0) c.set(lx, f + 1, lz, SEA_GRASS);
                    else if (depth > 8 && rng.nextInt(12) == 0) kelp(c, lx, f + 1, lz, depth, rng);
                    break;
                case DEEP_TROPICAL_SEA:
                    if (rng.nextInt(14) == 0) kelp(c, lx, f + 1, lz, Math.min(depth, 30), rng);
                    break;
                case CORAL_SEA: {
                    if (f < 40 || f > 61) { if (rng.nextInt(5) == 0) c.set(lx, f + 1, lz, SEA_GRASS); break; }
                    double reef = noise2(seed ^ S_REEF, wx / 9.0, wz / 9.0);
                    int mound = reef > 0.05 ? (int) ((reef - 0.05) * 9) : 0;
                    mound = Math.min(mound, Math.max(0, depth - 3));
                    for (int k = 1; k <= mound; k++) c.set(lx, f + k, lz, coralColour(seed, wx, f + k, wz));
                    int topY = f + mound + 1;
                    if (topY < SEA_LEVEL - 1 && c.get(lx, topY, lz) == WATER) {
                        int roll = rng.nextInt(4);
                        if (roll == 0) c.set(lx, topY, lz, CORAL_FAN);
                        else if (roll == 1) c.set(lx, topY, lz, SEA_GRASS);
                    }
                    break;
                }
                case DEEP_CORAL_SEA: {
                    // Reef walls on the continental drop-off: coral where the floor falls steeply
                    int slope = slopeAt(col, lx, lz);
                    if (slope >= 4) for (int y = Math.max(f - 3, 18); y <= Math.min(f, 58); y++) {
                        if (c.get(lx, y, lz) != AIR && c.get(lx, y, lz) != WATER) c.set(lx, y, lz, coralColour(seed, wx, y, wz));
                    }
                    if (f >= 20 && f <= 58 && rng.nextInt(5) == 0) c.set(lx, f + 1, lz, CORAL_FAN);
                    else if (rng.nextInt(30) == 0) kelp(c, lx, f + 1, lz, Math.min(depth, 24), rng);
                    break;
                }
                default: // frozen and cold seas: sparse kelp in the shallows
                    if (depth > 6 && depth < 30 && rng.nextInt(60) == 0) kelp(c, lx, f + 1, lz, depth, rng);
            }
        }
    }

    private static byte coralColour(long seed, int wx, int y, int wz) {
        double n = noise3(seed ^ (S_REEF + 7), wx / 6.0, y / 6.0, wz / 6.0);
        return n > 0.18 ? CORAL_PINK : (n < -0.18 ? CORAL_BLUE : CORAL_YELLOW);
    }

    /** Kelp column rooted on the first solid seabed block at or below y-1 (never floating), contiguous upward. */
    private static void kelp(Chunk c, int lx, int y, int lz, int depth, Random rng) {
        int base = y;
        while (base > MIN_Y + 1 && c.get(lx, base - 1, lz) == WATER) base--;   // seabed was carved lower: follow it down
        if (!anchors(c.get(lx, base - 1, lz))) return;
        int h = 2 + rng.nextInt(Math.max(1, depth - 3));
        for (int k = 0; k < h && base + k < SEA_LEVEL - 1; k++) {
            if (c.get(lx, base + k, lz) != WATER) break;
            c.set(lx, base + k, lz, KELP);
        }
    }

    /** Solid enough for a sea plant to grow on (not water, air, ice, another plant). */
    private static boolean anchors(byte b) {
        return b != AIR && b != WATER && b != ICE && b != KELP && b != SEA_GRASS && b != CORAL_FAN && b != BARLEY_RIPE;
    }

    /**
     * Final check after every feature ran (carvers, temples, icebergs): a sea plant whose support was
     * removed turns back into water, and kelp keeps only the part of its column that touches its root.
     */
    private static void anchorSeaPlants(Chunk c) {
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            for (int y = MIN_Y + 1; y <= SEA_LEVEL; y++) {
                byte b = c.get(lx, y, lz);
                if (b != KELP && b != SEA_GRASS && b != CORAL_FAN) continue;
                byte below = c.get(lx, y - 1, lz);
                boolean ok = anchors(below) || (b == KELP && below == KELP);
                if (!ok) c.set(lx, y, lz, WATER);
            }
        }
    }

    /** Partially collapsed slate-and-cobble temple on the sea floor, with an ocean-loot chest. */
    /**
     * True when chunk (cx, cz) would hold a ruined sea temple, decided from column info alone (no chunk is generated).
     * Used by explorer journals to draw treasure maps (v0.1.5).
     */
    public static boolean seaTempleChunk(long seed, int cx, int cz, MarshintineWorldgenSettings s) {
        long h = hash(seed ^ 0x54454D50L, cx, cz);
        if (!MarshintineStructureRules.enabled("marshintine:ruined_sea_temple", true)) return false;
        if (unit(h) >= MarshintineStructureRules.dbl("marshintine:ruined_sea_temple", "chance", s.seaTempleChance)) return false;
        ColumnInfo ci = new ColumnInfo();
        int floor = Integer.MAX_VALUE;
        for (int lx = 2; lx <= 12; lx += 2) for (int lz = 2; lz <= 12; lz += 2) {
            column(seed, cx * 16 + lx, cz * 16 + lz, s, ci);
            if (!ci.ocean || ci.islandDist >= 0 || ci.bergTop != Integer.MIN_VALUE) return false;
            floor = Math.min(floor, ci.surface);
        }
        return floor <= SEA_LEVEL - 10;
    }

    private static void seaTemple(Chunk c, long seed, MarshintineWorldgenSettings s, ColumnInfo[] col) {
        long h = hash(seed ^ 0x54454D50L, c.cx, c.cz);
        if (!MarshintineStructureRules.enabled("marshintine:ruined_sea_temple", true)) return;
        if (unit(h) >= MarshintineStructureRules.dbl("marshintine:ruined_sea_temple", "chance", s.seaTempleChance)) return;
        int floor = Integer.MAX_VALUE, top = Integer.MIN_VALUE;
        for (int lx = 2; lx <= 12; lx++) for (int lz = 2; lz <= 12; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (!ci.ocean || ci.islandDist >= 0 || ci.bergTop != Integer.MIN_VALUE) return;
            floor = Math.min(floor, ci.surface); top = Math.max(top, ci.surface);
        }
        if (floor > SEA_LEVEL - 10) return;
        boolean v114 = MarshintineWorld114.on(s);
        if (v114 && top - floor > 8) return;   // v0.1.14: only on a fairly level floor (kelp forests drop steeply)
        int y0 = floor + 1;
        if (v114)   // v0.1.14: clear the seabed that rises over the platform, so the temple is never buried
            for (int lx = 1; lx <= 13; lx++) for (int lz = 1; lz <= 13; lz++) for (int y = y0 + 1; y <= Math.min(SEA_LEVEL, y0 + 9); y++)
                if (c.get(lx, y, lz) != WATER && c.get(lx, y, lz) != AIR) { c.set(lx, y, lz, WATER); c.setMeta(lx, y, lz, 0); }
        Random r = new Random(h);
        for (int lx = 2; lx <= 12; lx++) for (int lz = 2; lz <= 12; lz++) {
            // Foundation down to the seabed, then the platform
            for (int y = col[(lx + 1) * 18 + (lz + 1)].surface + 1; y < y0; y++) c.set(lx, y, lz, COBBLESTONE);
            c.set(lx, y0, lz, r.nextInt(3) == 0 ? MOSSY_COBBLESTONE : COBBLESTONE);
            boolean edge = lx == 2 || lx == 12 || lz == 2 || lz == 12;
            boolean corner = (lx == 2 || lx == 12) && (lz == 2 || lz == 12);
            boolean door = (lx == 7 && (lz == 2 || lz == 12)) || (lz == 7 && (lx == 2 || lx == 12));
            boolean inner = (lx == 5 || lx == 9) && lz >= 5 && lz <= 9 || (lz == 5 || lz == 9) && lx >= 5 && lx <= 9;
            int wallH = corner ? 7 : edge ? 5 : inner ? 4 : 0;
            for (int k = 1; k <= wallH; k++) {
                if (door && k <= 3) continue;
                if (inner && lx == 7 && k <= 2) continue;          // inner doorway
                // Collapse: higher courses are increasingly missing
                if (k > 2 && r.nextInt(10) < (k - 2) * 2) continue;
                byte m = corner ? SLATE_WALL : (r.nextInt(3) == 0 ? MOSSY_COBBLESTONE : COBBLESTONE);
                c.set(lx, y0 + k, lz, m);
            }
            if (corner && c.get(lx, y0 + 7, lz) == SLATE_WALL) {
                if (s.genVersion >= MarshintineLamps.GEN_VERSION) { c.set(lx, y0 + 8, lz, (byte) MarshintineLamps.STONE); c.setMeta(lx, y0 + 8, lz, MarshintineLamps.S_SEA_LAMP); }   /* v0.1.151 sea lamps crown the corners */
                else c.set(lx, y0 + 8, lz, CRYSTAL_LAMP);
            }
            if (s.genVersion >= MarshintineLamps.GEN_VERSION && (lx == 4 || lx == 10) && (lz == 4 || lz == 10)) { c.set(lx, y0, lz, (byte) MarshintineLamps.STONE); c.setMeta(lx, y0, lz, MarshintineLamps.S_SEA_LAMP); }   /* v0.1.151 and light the floor from below */
            // Inner roof, half fallen in
            if (lx >= 5 && lx <= 9 && lz >= 5 && lz <= 9 && r.nextInt(2) == 0) c.set(lx, y0 + 5, lz, COBBLESTONE);
        }
        // Rubble and life
        for (int k = 0; k < 10; k++) {
            int lx = 1 + r.nextInt(14), lz = 1 + r.nextInt(14);
            int y = col[(lx + 1) * 18 + (lz + 1)].surface + 1;
            if (c.get(lx, y, lz) == WATER) c.set(lx, y, lz, r.nextBoolean() ? MOSSY_COBBLESTONE : SEA_GRASS);
        }
        c.set(7, y0 + 1, 7, CHEST);
        MarshintineLootEngine.registerLootChest(c.cx * 16 + 7, y0 + 1, c.cz * 16 + 7,
                MarshintineStructureRules.str("marshintine:ruined_sea_temple", "loot_table", "marshintine:sea_temple_chest"));
        // Everything inside the footprint that is not stone is sea water
        for (int lx = 1; lx <= 13; lx++) for (int lz = 1; lz <= 13; lz++) for (int y = y0 + 1; y <= Math.min(SEA_LEVEL, y0 + 9); y++)
            if (c.get(lx, y, lz) == AIR) c.set(lx, y, lz, WATER);
    }

    // ------------------------------------------------------------------------------------------
    // Land surface
    // ------------------------------------------------------------------------------------------

    private static void waterLake(Chunk c, long seed, MarshintineWorldgenSettings s, ColumnInfo[] col) {
        long h = hash(seed ^ 0x4C414B45L, c.cx, c.cz);
        if (Math.floorMod(h, s.waterLakeChance * 4) != 0) return;
        int cx = 5 + (int) ((h >>> 8) % 6), cz = 5 + (int) ((h >>> 16) % 6);
        double rx = 3 + (h >>> 24) % 3, rz = 3 + (h >>> 28) % 3;
        int rim = Integer.MAX_VALUE;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            double e = sq((lx - cx) / rx) + sq((lz - cz) / rz);
            if (e < 1.0 || e > 1.6) continue;
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (ci.ocean || ci.beach || ci.surface >= s.snowLine) return;
            rim = Math.min(rim, ci.surface);
        }
        if (rim == Integer.MAX_VALUE || rim <= SEA_LEVEL) return;
        int level = rim - 1;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            double e = sq((lx - cx) / rx) + sq((lz - cz) / rz);
            if (e >= 1.0) continue;
            int bottom = level - (int) Math.round(3 * (1 - e));
            int surf = col[(lx + 1) * 18 + (lz + 1)].surface;
            for (int y = bottom + 1; y <= Math.max(surf, level); y++) c.set(lx, y, lz, y <= level ? WATER : AIR);
            c.set(lx, bottom, lz, e > 0.6 ? SAND : CLAY);
        }
    }

    private static double sq(double v) { return v * v; }

    private static void surfaceDecor(Chunk c, long seed, MarshintineWorldgenSettings s, ColumnInfo[] col, Random rng, int worldType) {
        MarshintineBiomeConfig.Snapshot cfg = MarshintineBiomeConfig.get();
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (ci.ocean || ci.islandDist >= 0 || ci.river > 0.35) continue;
            int surf = ci.surface;
            byte ground = c.get(lx, surf, lz);
            if (ci.beach && !ci.biome.cold() && s.genVersion >= MarshintineBottles.GEN_VERSION && MarshintineBottles.shore(c, seed, lx, surf, lz, bx + lx, bz + lz, ground)) continue;   /* v0.1.181 sea shale on the shore (generation 175) */
            if (newBiomeDecor(c, seed, ci, lx, surf, lz, ground, rng, worldType)) continue;   // v0.1.6 biomes
            boolean snowy = ground == SNOW && ci.biome.cold();
            if ((ground != GRASS && !snowy) || c.get(lx, surf + 1, lz) != AIR) continue;
            if (surf > s.treeLine) { if (!snowy && rng.nextInt(60) == 0) c.set(lx, surf + 1, lz, HEATHER); continue; }
            BiomeProvider.Biome b = ci.biome;
            int i = b.ordinal();
            int rarity = MarshintineBiomes157.rarity(b, cfg.treeRarity[i], surf);   // v0.1.57: the mountain forest thins going up
            if (b == BiomeProvider.Biome.SNOWY_WOODLAND && noise2(seed ^ S_CLEARING, (bx + lx) / 38.0, (bz + lz) / 38.0) > 0.38) rarity = 0; // clearings
            int margin = b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND ? 3 : b == BiomeProvider.Biome.MOSSY_TANGLEWOOD ? 4 : 2;
            if (rarity > 0 && lx >= margin && lx <= 15 - margin && lz >= margin && lz <= 15 - margin && rng.nextInt(rarity) == 0) {
                int wood = s.genVersion >= MarshintineWoods.GEN_VERSION ? MarshintineWoods.speciesFor(b, ci.river, rng) : -1;   /* v0.1.178 Highland Woods (generation 174 on) */
                if (wood >= 0) { MarshintineWoods.inChunk(c, wood, lx, surf, lz, rng); continue; }
                biomeTree(c, b, lx, surf, lz, rng);
                MarshintineBees.maybeNest(c, seed, s, b, lx, surf, lz);   /* v0.1.150 bee nests on meadow trees (generation 170) */
                continue;
            }
            if (snowy || worldType == 2) continue;
            if (MarshintineFarm.wildDecor(c, seed, bx + lx, surf, bz + lz, lx, lz, rng)) continue;   // v0.1.71 wild pumpkin patches, neeps and tatties
            if (MarshintineBiomes168.decor(c, seed, b, bx + lx, surf, bz + lz, lx, lz, rng)) continue;   // v0.1.68 Lowland flowers
            double p = rng.nextDouble();
            double heather = cfg.heather[i], berries = cfg.berries[i];
            double rose = (b == BiomeProvider.Biome.SLEEPY_VALLEY || b == BiomeProvider.Biome.HIGHLAND_MEADOWS) ? 0.05 : 0.02;
            if (p < heather) c.set(lx, surf + 1, lz, HEATHER);
            else if (p < heather + berries) c.set(lx, surf + 1, lz, BERRY_BUSH);
            else if (p < heather + berries + rose) c.set(lx, surf + 1, lz, WILD_ROSE);
            else if ((b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.SLEEPY_VALLEY) && rng.nextInt(240) == 0) c.set(lx, surf + 1, lz, BARLEY_RIPE);
        }
        oldGrowthBoulders(c, seed, col);
        cragFeatures(c, seed, col);
        duneFeatures(c, seed, col);
    }

    // ------------------------------------------------------------------------------------------
    // v0.1.6 biomes: Peat Bog, Golden Dunes, Mossy Tanglewood, Fungal Isle decoration
    // ------------------------------------------------------------------------------------------

    /** Handles the columns of the new biomes that are not plain grass. Returns true when the column is done. */
    private static boolean newBiomeDecor(Chunk c, long seed, ColumnInfo ci, int lx, int surf, int lz, byte ground, Random rng, int worldType) {
        BiomeProvider.Biome b = ci.biome;
        if (MarshintineLopan.decor(c, seed, b, c.cx * 16 + lx, surf, c.cz * 16 + lz, lx, lz, rng, active)) return true;
        if (MarshintineBiomes174.decor(c, seed, b, c.cx * 16 + lx, surf, c.cz * 16 + lz, lx, lz, rng)) return true;   // v0.1.74 banded cliffs, scars, spires   // v0.1.73 springs, the Fountain of Elders, rose trees
        if (MarshintineDelta.decor(c, b, surf, lx, lz, rng)) return true;   // v0.1.72 reeds, lily pads, willows
        if (b == BiomeProvider.Biome.GOLDEN_DUNES) {
            if (ground == SAND && c.get(lx, surf + 1, lz) == AIR && rng.nextInt(55) == 0) c.set(lx, surf + 1, lz, SCRUB_BUSH);
            return true;
        }
        if (b == BiomeProvider.Biome.PEAT_BOG) {
            if (surf < SEA_LEVEL) {   // murky channel: lily pads on the still water, bog trees in the shallows
                if (surf == SEA_LEVEL - 1 && lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12 && c.get(lx, SEA_LEVEL, lz) == WATER && rng.nextInt(34) == 0) {
                    bogTree(c, lx, surf, lz, rng);   // visual polish: vine-draped trees growing out of the water
                    return true;
                }
                if (c.get(lx, SEA_LEVEL, lz) == WATER && c.get(lx, SEA_LEVEL + 1, lz) == AIR && rng.nextInt(4) == 0) {
                    c.set(lx, SEA_LEVEL + 1, lz, LILY_PAD); c.setMeta(lx, SEA_LEVEL + 1, lz, rng.nextInt(4));
                }
                return true;
            }
            if (ground == LUSH_MOSS && c.get(lx, surf + 1, lz) == AIR) {   // hummocks: heather, toadstools, the odd crooked tree
                int r = rng.nextInt(60);
                if (r == 0 && lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12) bogTree(c, lx, surf, lz, rng);
                else if (r < 3) c.set(lx, surf + 1, lz, RED_TOADSTOOL);
                else if (r < 11) c.set(lx, surf + 1, lz, HEATHER);
                return true;
            }
            if (ground == PEAT && c.get(lx, surf + 1, lz) == AIR) {
                int r = rng.nextInt(40);
                if (r == 0) c.set(lx, surf + 1, lz, BROWN_TOADSTOOL);
                else if (r < 4) c.set(lx, surf + 1, lz, HEATHER);
                return true;
            }
            if (ground == CLAY) {
                if (c.get(lx, surf + 1, lz) == AIR && rng.nextInt(9) == 0 && nextToWater(c, lx, surf, lz)) for (int k = 1; k <= 1 + rng.nextInt(2); k++) c.set(lx, surf + k, lz, REEDS);
                return true;
            }
            return false;
        }
        if (b == BiomeProvider.Biome.MOSSY_TANGLEWOOD && ground == GRASS && c.get(lx, surf + 1, lz) == AIR && worldType != 2) {
            int r = rng.nextInt(100);
            if (r < 6) { c.set(lx, surf, lz, LUSH_MOSS); return true; }                 // mossy undergrowth
            if (r < 12) { c.set(lx, surf + 1, lz, LEAVES); return true; }               // low leafy shrubs
        }
        return false;
    }

    private static boolean nextToWater(Chunk c, int lx, int y, int lz) {
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : d) {
            int x = lx + o[0], z = lz + o[1];
            if (x < 0 || x > 15 || z < 0 || z > 15) continue;
            if (c.get(x, y, z) == WATER || c.get(x, y + 1, z) == WATER) return true;
        }
        return false;
    }

    /** Hangs vines from a leaf block down to the ground (clinging to the face toward the trunk). */
    private static void hangVine(Chunk c, int x, int y, int z, int face, int maxLen) {
        if (x < 0 || x > 15 || z < 0 || z > 15) return;
        for (int k = 0; k < maxLen; k++) {
            int yy = y - k;
            if (c.get(x, yy, z) != AIR) return;
            c.set(x, yy, z, VINES); c.setMeta(x, yy, z, face);
        }
    }

    /** Peat Bog tree: a short crooked trunk, a lopsided crown and vines trailing into the water. */
    private static void bogTree(Chunk c, int lx, int surf, int lz, Random rng) {
        int th = 3 + rng.nextInt(3);
        int x = lx, z = lz;
        c.set(x, surf, z, DIRT);
        for (int ty = 1; ty <= th; ty++) {
            c.set(x, surf + ty, z, LOG);
            if (ty == th - 1 && rng.nextBoolean()) {   // a crooked branch
                int dx = rng.nextBoolean() ? 1 : -1;
                if (x + dx >= 1 && x + dx <= 14) { c.set(x + dx, surf + ty, z, LOG); }
            }
        }
        int top = surf + th;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 2; dy++) {
            int r = dy == 2 ? 1 : 3;
            if (dx * dx + dz * dz > r * r + 1 || rng.nextInt(7) == 0) continue;
            int px = x + dx, pz = z + dz;
            if (px < 0 || px > 15 || pz < 0 || pz > 15) continue;
            if (c.get(px, top + dy, pz) == AIR) c.set(px, top + dy, pz, LEAVES);
        }
        // vines on the crown's outer edge
        int[][] rim = {{3, 0, 4}, {-3, 0, 8}, {0, 3, 1}, {0, -3, 2}, {2, 2, 4}, {-2, -2, 8}};
        for (int[] r : rim) if (rng.nextInt(3) != 0) hangVine(c, x + r[0] + Integer.signum(r[0]), top, z + r[1] + Integer.signum(r[1]), r[2], 2 + rng.nextInt(4));
    }

    /** Mossy Tanglewood giant: 2x2 trunk 14..22 tall, a wide flat canopy, vines down the trunk and the canopy rim. */
    private static void tangleTree(Chunk c, int lx, int surf, int lz, Random rng) {
        boolean giant = rng.nextInt(3) != 0;
        int th = giant ? 14 + rng.nextInt(9) : 7 + rng.nextInt(4);
        int w = giant ? 2 : 1;
        for (int dx = 0; dx < w; dx++) for (int dz = 0; dz < w; dz++) {
            c.set(lx + dx, surf, lz + dz, DIRT);
            for (int ty = 1; ty <= th; ty++) c.set(lx + dx, surf + ty, lz + dz, LOG);
        }
        int top = surf + th;
        int R = giant ? 4 : 3;
        for (int layer = -1; layer <= 1; layer++) {
            int r = layer == 1 ? R - 2 : layer == 0 ? R : R - 1;
            for (int dx = -r; dx <= r + w - 1; dx++) for (int dz = -r; dz <= r + w - 1; dz++) {
                double ddx = dx - (w - 1) / 2.0, ddz = dz - (w - 1) / 2.0;
                if (ddx * ddx + ddz * ddz > (r + 0.5) * (r + 0.5)) continue;
                int px = lx + dx, pz = lz + dz;
                if (px < 0 || px > 15 || pz < 0 || pz > 15) continue;
                if (c.get(px, top + layer, pz) == AIR) c.set(px, top + layer, pz, LEAVES);
            }
        }
        // vines down each side of the trunk and from the canopy rim
        for (int ty = 2; ty < th; ty++) {
            if (rng.nextInt(3) == 0 && lx - 1 >= 0) { if (c.get(lx - 1, surf + ty, lz) == AIR) { c.set(lx - 1, surf + ty, lz, VINES); c.setMeta(lx - 1, surf + ty, lz, 8); } }
            if (rng.nextInt(3) == 0 && lx + w <= 15) { if (c.get(lx + w, surf + ty, lz) == AIR) { c.set(lx + w, surf + ty, lz, VINES); c.setMeta(lx + w, surf + ty, lz, 4); } }
        }
        for (int k = 0; k < 6; k++) {
            double a = rng.nextDouble() * Math.PI * 2;
            int px = lx + (int) Math.round(Math.cos(a) * (R + 1)), pz = lz + (int) Math.round(Math.sin(a) * (R + 1));
            int face = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? 4 : 8) : (Math.sin(a) > 0 ? 1 : 2);
            hangVine(c, px, top - 1, pz, face, 3 + rng.nextInt(6));
        }
    }

    /** Giant mushroom for Fungal Isles: a pale stem under a red dome or a broad flat brown cap. */
    private static void giantMushroom(Chunk c, int lx, int surf, int lz, Random rng) {
        boolean red = rng.nextBoolean();
        int h = 5 + rng.nextInt(4);
        for (int y = 1; y <= h; y++) c.set(lx, surf + y, lz, MUSHROOM_STEM);
        int top = surf + h;
        if (red) {
            for (int dy = -2; dy <= 1; dy++) {
                int r = dy == 1 ? 1 : 2;
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (dy < 1 && Math.abs(dx) < r && Math.abs(dz) < r && dy < 0) continue;   // hollow under the dome
                    int px = lx + dx, pz = lz + dz;
                    if (px < 0 || px > 15 || pz < 0 || pz > 15) continue;
                    if (c.get(px, top + dy, pz) == AIR) c.set(px, top + dy, pz, RED_CAP);
                }
            }
        } else {
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
                int px = lx + dx, pz = lz + dz;
                if (px < 0 || px > 15 || pz < 0 || pz > 15) continue;
                if (c.get(px, top + 1, pz) == AIR) c.set(px, top + 1, pz, BROWN_CAP);
            }
        }
    }

    /** Golden Dunes: rare oasis pools ringed with reeds, and half-buried sandstone ruins with a chest. */
    private static void duneFeatures(Chunk c, long seed, ColumnInfo[] col) {
        long h = hash(seed ^ S_OASIS, c.cx, c.cz);
        int ox = 5 + (int) ((h >>> 4) % 6), oz = 5 + (int) ((h >>> 12) % 6);
        ColumnInfo ci = col[(ox + 1) * 18 + (oz + 1)];
        if (ci.biome != BiomeProvider.Biome.GOLDEN_DUNES || ci.ocean) return;
        int bx = c.cx * 16, bz = c.cz * 16;
        if ((h & 31) == 0 && MarshintineStructureRules.enabled("marshintine:dune_oasis", true)) {
            int surf = ci.surface;
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                int x = ox + dx, z = oz + dz;
                if (d > 4.2) continue;
                for (int y = surf + 1; y <= surf + 8; y++) c.set(x, y, z, AIR);   // flatten the hollow
                if (d <= 2.8) {
                    int depth = d < 1.5 ? 2 : 1;
                    for (int y = surf - depth + 1; y <= surf; y++) c.set(x, y, z, WATER);
                    c.set(x, surf - depth, z, CLAY);
                } else {
                    c.set(x, surf, z, GRASS);
                    if ((hash(seed ^ S_OASIS, bx + x, bz + z) & 1) == 0) { c.set(x, surf + 1, z, REEDS); c.set(x, surf + 2, z, REEDS); }
                }
            }
        } else if (((h >>> 20) & 63) == 0 && MarshintineStructureRules.enabled("marshintine:dune_ruin", true)) {
            int surf = ci.surface, base = surf - 3;
            for (int dx = -3; dx <= 3; dx++) for (int dz = -2; dz <= 2; dz++) {
                int x = ox + dx, z = oz + dz;
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 2;
                c.set(x, base, z, SANDSTONE);
                for (int y = base + 1; y <= base + 4; y++) {
                    if (wall) { if ((hash(seed ^ S_DUNE, bx + x, y * 7 + bz + z) & 7) != 0 || y < surf) c.set(x, y, z, SANDSTONE); }
                    else c.set(x, y, z, y <= surf - 1 && (hash(seed ^ S_DUNE, bx + x, bz + z + y) & 1) == 0 ? SAND : AIR);
                }
            }
            c.set(ox, base + 1, oz, CHEST);
            MarshintineLootEngine.registerLootChest(bx + ox, base + 1, bz + oz,
                    MarshintineStructureRules.str("marshintine:dune_ruin", "loot_table", "marshintine:desert_ruin_chest"));
        }
    }

    /** v0.1.57: the tree builders, for the new biomes' trees. */
    static final MarshintineBiomes157.TreeKit TREES = new MarshintineBiomes157.TreeKit() {
        public void pine(Chunk c, int lx, int surf, int lz, int th, boolean snow, Random rng) { MarshintineTerrainGen.pine(c, lx, surf, lz, th, snow, rng); }
        public void bigConifer(Chunk c, int lx, int surf, int lz, Random rng) { MarshintineTerrainGen.bigConifer(c, lx, surf, lz, rng); }
        public void oak(Chunk c, int lx, int surf, int lz, Random rng) { MarshintineTerrainGen.tree(c, lx, surf, lz, rng); }
        public void snowCap(Chunk c, int lx, int fromY, int lz, int r) { MarshintineTerrainGen.snowCap(c, lx, fromY, lz, r); }
    };

    private static void biomeTree(Chunk c, BiomeProvider.Biome b, int lx, int surf, int lz, Random rng) {
        if (MarshintineBiomes157.tree(c, b, lx, surf, lz, rng, TREES)) return;   // v0.1.57
        if (MarshintineBiomes168.tree(c, b, lx, surf, lz, rng, TREES)) return;   // v0.1.68
        switch (b) {
            case OLD_GROWTH_WOODLAND -> { if (rng.nextInt(3) != 0) bigConifer(c, lx, surf, lz, rng); else pine(c, lx, surf, lz, 8 + rng.nextInt(4), false, rng); }
            case SNOWY_WOODLAND -> { if (rng.nextInt(3) == 0) { tree(c, lx, surf, lz, rng); snowCap(c, lx, surf + 8, lz, 2); } else pine(c, lx, surf, lz, 6 + rng.nextInt(4), true, rng); }
            case SNOWY_TUNDRA -> pine(c, lx, surf, lz, 4 + rng.nextInt(2), true, rng);
            case WINDSWEPT_CRAGS -> pine(c, lx, surf, lz, 4 + rng.nextInt(3), false, rng);
            case PEAT_BOG -> bogTree(c, lx, surf, lz, rng);
            case MOSSY_TANGLEWOOD -> tangleTree(c, lx, surf, lz, rng);
            case SILVER_BIRCH_GLADE -> MarshintineWorld114.birch(c, lx, surf, lz, rng);   // v0.1.14
            default -> tree(c, lx, surf, lz, rng);
        }
    }

    /** Slim conifer: single trunk, stacked rings of leaves narrowing to a spike; optionally snow on the tiers. */
    private static void pine(Chunk c, int lx, int surf, int lz, int th, boolean snow, Random rng) {
        c.set(lx, surf, lz, DIRT);
        for (int ty = 1; ty <= th; ty++) c.set(lx, surf + ty, lz, LOG);
        int top = surf + th + 1;
        c.set(lx, top, lz, LEAVES);
        for (int y = surf + 3; y <= top - 1; y++) {
            int fromTop = top - y;
            int r = fromTop % 3 == 0 ? 1 : Math.min(2, 1 + fromTop / 3);
            if (fromTop <= 1) r = 1;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > r + (r > 1 ? 0 : 1) || (dx == 0 && dz == 0)) continue;
                if (c.get(lx + dx, y, lz + dz) == AIR) c.set(lx + dx, y, lz + dz, LEAVES);
            }
        }
        if (snow) snowCap(c, lx, top + 1, lz, 2);
    }

    /** Old growth giant: 2x2 trunk, 12..17 tall, broad conical crown. */
    private static void bigConifer(Chunk c, int lx, int surf, int lz, Random rng) {
        int th = 12 + rng.nextInt(6);
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) {
            c.set(lx + dx, surf, lz + dz, DIRT);
            for (int ty = 1; ty <= th; ty++) c.set(lx + dx, surf + ty, lz + dz, LOG);
        }
        int top = surf + th + 2;
        for (int y = surf + th / 2; y <= top; y++) {
            int fromTop = top - y;
            int r = Math.min(3, 1 + fromTop / 3) - ((fromTop % 3 == 2 && fromTop > 3) ? 1 : 0);
            for (int dx = -r; dx <= r + 1; dx++) for (int dz = -r; dz <= r + 1; dz++) {
                double ddx = dx - 0.5, ddz = dz - 0.5;
                if (ddx * ddx + ddz * ddz > (r + 0.6) * (r + 0.6)) continue;
                int x = lx + dx, z = lz + dz;
                if (x < 0 || x > 15 || z < 0 || z > 15) continue;
                if (c.get(x, y, z) == AIR) c.set(x, y, z, LEAVES);
            }
        }
    }

    private static void snowCap(Chunk c, int lx, int fromY, int lz, int r) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int x = lx + dx, z = lz + dz;
            if (x < 0 || x > 15 || z < 0 || z > 15) continue;
            for (int y = fromY + 2; y >= fromY - 10; y--) {
                byte b = c.get(x, y, z);
                if (b == LEAVES) { if (c.get(x, y + 1, z) == AIR) c.set(x, y + 1, z, SNOW); break; }
                if (b != AIR) break;
            }
        }
    }

    /** Mossy Cobblestone boulders on the Old Growth Woodland floor. */
    private static void oldGrowthBoulders(Chunk c, long seed, ColumnInfo[] col) {
        long h = hash(seed ^ 0x424F554CL, c.cx, c.cz);
        if ((h & 3) != 0) return;
        int ox = 3 + (int) ((h >>> 4) % 10), oz = 3 + (int) ((h >>> 12) % 10);
        ColumnInfo ci = col[(ox + 1) * 18 + (oz + 1)];
        if (ci.biome != BiomeProvider.Biome.OLD_GROWTH_WOODLAND || ci.ocean || c.get(ox, ci.surface, oz) != GRASS) return;
        if (!MarshintineStructureRules.enabled("marshintine:mossy_boulder", true)) return;
        int r = 1 + (int) ((h >>> 20) & 1);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) for (int dy = 0; dy <= r; dy++) {
            if (dx * dx + dz * dz + dy * dy * 2 > r * r + 1) continue;
            int x = ox + dx, z = oz + dz;
            int ground = col[(x + 1) * 18 + (z + 1)].surface;
            byte m = ((h >>> (24 + ((dx + dz + dy) & 7))) & 1) == 0 ? MOSSY_COBBLESTONE : COBBLESTONE;
            c.set(x, ground + 1 + dy, z, dy == r ? MOSSY_COBBLESTONE : m);
            if (dy == r && c.get(x, ground + 2 + dy, z) == AIR && ((h >>> 40) & 1) == 0) c.set(x, ground + 2 + dy, z, LUSH_MOSS);
        }
    }

    /**
     * Windswept Crags: rock ledges jutting from cliff faces (overhangs) and ore pockets exposed in the rock. Each steep
     * column pushes a stone lip into the lower neighbour at a few noise-chosen heights.
     */
    private static void cragFeatures(Chunk c, long seed, ColumnInfo[] col) {
        int bx = c.cx * 16, bz = c.cz * 16;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (ci.biome != BiomeProvider.Biome.WINDSWEPT_CRAGS || ci.ocean) continue;
            int surf = ci.surface;
            for (int[] d : dirs) {
                int nx = lx + d[0], nz = lz + d[1];
                if (nx < 0 || nx > 15 || nz < 0 || nz > 15) continue;
                int nSurf = col[(nx + 1) * 18 + (nz + 1)].surface;
                if (surf - nSurf < 6) continue;
                for (int y = nSurf + 3; y <= surf - 2; y++) {
                    long hh = hash(seed ^ S_CRAG, bx + nx, y * 31 + bz + nz);
                    if ((hh & 15) != 0) continue;
                    int len = 1 + (int) ((hh >>> 8) & 1);
                    for (int k = 0; k < len; k++) {
                        int x = lx + d[0] * (k + 1), z = lz + d[1] * (k + 1);
                        if (x < 0 || x > 15 || z < 0 || z > 15) break;
                        if (c.get(x, y, z) == AIR) c.set(x, y, z, STONE);
                        if (k == len - 1 && c.get(x, y + 1, z) == AIR && y + 1 >= ci.surface - 2) c.set(x, y + 1, z, GRAVEL);
                    }
                }
            }
            // Ore pockets in the cliff skin
            long oh = hash(seed ^ 0x4F524550L, bx + lx, bz + lz);
            if ((oh & 63) == 0 && slopeAt(col, lx, lz) >= 4) {
                int y = surf - 1 - (int) ((oh >>> 8) % 5);
                byte ore = ((oh >>> 16) & 3) == 0 ? COBALT_ORE : COAL_ORE;
                for (int dy = 0; dy < 2; dy++) if (c.get(lx, y + dy, lz) == STONE) c.set(lx, y + dy, lz, ore);
            }
        }
    }

    private static void tree(Chunk c, int lx, int surf, int lz, Random rng) {
        int th = 4 + rng.nextInt(3);
        for (int ty = 1; ty <= th; ty++) c.set(lx, surf + ty, lz, LOG);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = th - 1; dy <= th + 1; dy++)
            if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - th) <= 3 && c.get(lx + dx, surf + dy, lz + dz) == AIR)
                c.set(lx + dx, surf + dy, lz + dz, LEAVES);
    }

    /** Survival islands: grass crown, a tree or two, a heather/barley patch and some exposed stone and coal. */
    private static void islandDecor(Chunk c, long seed, ColumnInfo[] col) {
        int centreX = -1, centreZ = -1; double best = 99;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (ci.islandDist < 0) continue;
            int surf = ci.surface;
            long h = hash(seed ^ 0x49534C44L, c.cx * 16 + lx, c.cz * 16 + lz);
            if (surf > SEA_LEVEL + 2 && ci.fungal) {   // Fungal Isle (v0.1.6): mycelium, toadstools, giant mushrooms
                c.set(lx, surf, lz, MYCELIUM);
                for (int y = surf - 3; y < surf; y++) c.set(lx, y, lz, DIRT);
                int roll = (int) (h & 31);
                if (roll < 2) c.set(lx, surf + 1, lz, RED_TOADSTOOL);
                else if (roll < 4) c.set(lx, surf + 1, lz, BROWN_TOADSTOOL);
                else if (roll == 4 && lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12 && ci.islandDist < 7)
                    giantMushroom(c, lx, surf, lz, new Random(h));
                continue;
            }
            if (surf > SEA_LEVEL + 2) {
                c.set(lx, surf, lz, GRASS);
                for (int y = surf - 3; y < surf; y++) c.set(lx, y, lz, DIRT);
                if (ci.islandDist < best) { best = ci.islandDist; centreX = lx; centreZ = lz; }
                int roll = (int) (h & 31);
                if (roll < 3) c.set(lx, surf + 1, lz, HEATHER);
                else if (roll < 5) c.set(lx, surf + 1, lz, BARLEY_RIPE);
                else if (roll == 5) c.set(lx, surf + 1, lz, WILD_ROSE);
            } else if (surf >= SEA_LEVEL && ((h >>> 8) & 7) == 0) {
                c.set(lx, surf, lz, STONE);
                c.set(lx, surf - 1, lz, ((h >>> 12) & 1) == 0 ? COAL_ORE : STONE);
                if (((h >>> 14) & 3) == 0) c.set(lx, surf, lz, COAL_ORE);
            }
        }
        if (centreX < 0 || best > 1.5) return;      // only the chunk holding the island centre plants trees
        if (col[(centreX + 1) * 18 + (centreZ + 1)].fungal) return;   // Fungal Isles grow mushrooms instead
        Random r = new Random(hash(seed ^ 0x54524545L, c.cx, c.cz));
        int surf = col[(centreX + 1) * 18 + (centreZ + 1)].surface;
        if (centreX >= 2 && centreX <= 13 && centreZ >= 2 && centreZ <= 13) tree(c, centreX, surf, centreZ, r);
        int ox = centreX + (r.nextBoolean() ? 3 : -3);
        if (ox >= 2 && ox <= 13 && r.nextBoolean()) {
            int s2 = col[(ox + 1) * 18 + (centreZ + 1)].surface;
            if (c.get(ox, s2, centreZ) == GRASS) tree(c, ox, s2, centreZ, r);
        }
    }

    /** Hidden altars, loch piers, erratics and .rbinbt landmarks from the project. */
    private static void landmarks(Chunk c, long seed, MarshintineWorldgenSettings s, ColumnInfo[] col,
                                  RbiContentLoader.LoadedProject project, Random rng) {
        int cx = c.cx, cz = c.cz;
        ColumnInfo mid = col[9 * 18 + 9];
        if (Math.floorMod((cx * 73428767) ^ (cz * 912931) ^ 1337420, 36) == 0 && !mid.ocean && mid.surface > SEA_LEVEL + 4
                && mid.surface < s.snowLine && slopeAt(col, 8, 8) <= 2) {
            int surfY = mid.surface;
            int[][] pillars = {{4, 8, 4}, {12, 8, 4}, {8, 4, 5}, {8, 12, 5}, {5, 5, 3}, {11, 11, 3}};
            for (int[] p : pillars) {
                for (int dy = 1; dy <= p[2]; dy++) c.set(p[0], surfY + dy, p[1], STONE);
                c.set(p[0], surfY + p[2] + 1, p[1], SLATE_WALL);
            }
            c.set(8, surfY, 8, CHEST);
            MarshintineLootEngine.registerLootChest(cx * 16 + 8, surfY, cz * 16 + 8, "marshintine:ruined_shrine_chest");
            c.set(8, surfY + 1, 8, ROSE_CRYSTAL);
            c.set(8, surfY + 2, 8, LANTERN);
        }
        // Angler pier on shallow loch/sea water next to land
        int pierRarity = MarshintineStructureRules.enabled("marshintine:sea_platform", true) ? Math.max(1, MarshintineStructureRules.intVal("marshintine:sea_platform", "rarity", 28)) : Integer.MAX_VALUE;
        if (Math.floorMod((cx * 19349663) ^ (cz * 83492791) ^ 1337420, pierRarity) == 0 && c.get(8, SEA_LEVEL, 8) == WATER
                && c.get(8, SEA_LEVEL + 1, 8) == AIR && SEA_LEVEL - mid.surface <= 6 && StructureLayoutOptimizer.tryClaimStructureSector(cx, cz)) {
            // Plank deck just above the water
            for (int px = 5; px <= 11; px++) for (int pz = 6; pz <= 10; pz++) c.set(px, SEA_LEVEL + 1, pz, PLANKS);
            // Pilings: timber fence posts from the loch bed up through the deck; under water they are waterlogged
            int[][] pilings = {{5, 6}, {11, 6}, {5, 10}, {11, 10}, {8, 6}, {8, 10}};
            for (int[] pl : pilings) {
                for (int y = col[(pl[0] + 1) * 18 + (pl[1] + 1)].surface + 1; y <= SEA_LEVEL; y++) {
                    byte here = c.get(pl[0], y, pl[1]);
                    c.set(pl[0], y, pl[1], here == WATER ? WL_TIMBER_FENCE : TIMBER_FENCE);
                }
            }
            // Corner rail posts on the deck; the lantern stands on top of one instead of floating
            int[][] posts = {{5, 6}, {11, 6}, {5, 10}, {11, 10}};
            for (int[] pt : posts) c.set(pt[0], SEA_LEVEL + 2, pt[1], TIMBER_FENCE);
            c.set(5, SEA_LEVEL + 3, 6, LANTERN);
            c.set(11, SEA_LEVEL + 2, 8, CHEST);
            // Boat landing: a step of waterlogged timber slabs at sea level along both open sides of the deck
            for (int px = 5; px <= 11; px++) for (int pz : new int[]{5, 11}) {
                if (c.get(px, SEA_LEVEL, pz) == WATER && c.get(px, SEA_LEVEL + 1, pz) == AIR) c.set(px, SEA_LEVEL, pz, WL_TIMBER_SLAB);
            }
        }
        // Glacial mossy erratics
        long h = mix(seed ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ 0x474C414349414CL);
        if (Math.floorMod(h, 5) == 0) {
            int ox = 4 + (int) ((h >>> 8) & 7), oz = 4 + (int) ((h >>> 16) & 7);
            ColumnInfo ci = col[(ox + 1) * 18 + (oz + 1)];
            boolean flat = true;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                if (Math.abs(col[(ox + dx + 1) * 18 + (oz + dz + 1)].surface - ci.surface) > 1) flat = false;
            if (!ci.ocean && flat) {
                int y = ci.surface;
                for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 5) continue;
                    c.set(ox + dx, y + dy, oz + dz, dy == 2 ? LUSH_MOSS : STONE);
                    // never leave a gap under the boulder: rest every column on the ground
                    if (dy == 0) for (int yy = y - 1; yy > col[(ox + dx + 1) * 18 + (oz + dz + 1)].surface; yy--) c.set(ox + dx, yy, oz + dz, STONE);
                }
            }
        }
        // (.rbinbt structures themselves are placed by RbiNbtStructureEngine with their zones and biome filters)
    }
}
