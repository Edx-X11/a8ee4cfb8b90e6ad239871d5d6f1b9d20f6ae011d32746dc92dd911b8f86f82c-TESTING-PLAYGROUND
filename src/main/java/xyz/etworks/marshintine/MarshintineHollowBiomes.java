package xyz.etworks.marshintine;

/**
 * Alpha v0.1.23, "The Hollow Awakens" part 1: mould and mist.
 *
 * <p>The Hollow (dimension 2, {@link MarshintineOldKeeps}) becomes an archipelago of five biomes (nine from v0.1.29, see
 * {@link MarshintineHollowDepths}), each on its own
 * floating isles: the Mouldfen (soft mould and small mushrooms), the Sporewood (giant grey-capped mushrooms), the
 * Gloomcap Forest (glowing green caps in the dark), the Bone Barrens (pale ash) and the Basalt Spires (columns of
 * basalt). A haze that changes colour with the biome hangs over all of it, spores drift in the air, and Mould
 * Crawlers and Spore Drifters live there. All of it is deterministic from the realm seed, and all of it is original.</p>
 */
public final class MarshintineHollowBiomes {
    private MarshintineHollowBiomes() {}

    // ---- ids (append-only) ----------------------------------------------------------------------------------------
    public static final int HOLLOW_MOULD = 397, FUNGAL_STEM = 398, GREY_CAP = 399, GLOOMCAP = 400, HOLLOW_SHROOM = 401,
            SPORE_TUFT = 402, MOULD_SPORES = 403;
    public static final int FIRST_ITEM = HOLLOW_MOULD, LAST_ITEM = MOULD_SPORES;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST, FLOWER_HOST = MarshintineStates114.FLOWER_HOST;
    /** Stone-host states after v0.1.22's 14..17. */
    public static final int S_MOULD = 18, S_STEM = 19, S_GREY_CAP = 20, S_GLOOMCAP = 21;
    /** Flower-host (sprite) states after gorse, bluebells and thistle. */
    public static final int F_SHROOM = 4, F_SPORE_TUFT = 5;
    /** Terrain extension tiles after v0.1.22's 62..66. */
    public static final int T_MOULD_TOP = 67, T_MOULD_SIDE = 68, T_STEM = 69, T_GREY_CAP = 70, T_GLOOMCAP = 71, T_SHROOM = 72, T_SPORE_TUFT = 73;
    public static final int FIRST_TILE = 67, LAST_TILE = 73;
    /** Creature kinds after the Hollow Warden (25). */
    public static final int CRAWLER = 26, DRIFTER = 27;
    /** A glowing gloomcap lights the land like glow lichen (its id stands in for the colour and reach). */
    public static final int GLOOMCAP_LIGHT_AS = 95;

    /** The Hollow's biomes. */
    public static final int MOULDFEN = 0, SPOREWOOD = 1, GLOOMCAP_FOREST = 2, BONE_BARRENS = 3, BASALT_SPIRES = 4;
    public static final String[] NAMES = {"Mouldfen", "Sporewood", "Gloomcap Forest", "Bone Barrens", "Basalt Spires",
            "Crystal Shelf", "Ashen Hush", "Rootwood Hang", "Glowmire"};   // v0.1.29: 5..8 in MarshintineHollowDepths
    /** Haze colour per biome (r, g, b). */
    static final float[][] HAZE = {{0.10f, 0.12f, 0.07f}, {0.11f, 0.08f, 0.12f}, {0.04f, 0.10f, 0.08f}, {0.13f, 0.12f, 0.11f}, {0.08f, 0.06f, 0.09f},
            MarshintineHollowDepths.HAZE[0], MarshintineHollowDepths.HAZE[1], MarshintineHollowDepths.HAZE[2], MarshintineHollowDepths.HAZE[3]};
    /** Spore colours per biome. */
    static final int[] SPORE = {0xB8D890, 0xC8A8E8, 0x88F0B0, 0xE8E0D0, 0xB098C8,
            MarshintineHollowDepths.MOTE[0], MarshintineHollowDepths.MOTE[1], MarshintineHollowDepths.MOTE[2], MarshintineHollowDepths.MOTE[3]};

    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }
    static double unit(long h) { return ((h >>> 11) & 0xFFFFF) / (double) 0xFFFFF; }

    /** Smooth value noise in 0..1. */
    static double noise(long seed, double x, double z, double scale, long salt) {
        double fx = x / scale, fz = z / scale;
        int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        double tx = fx - x0, tz = fz - z0;
        tx = tx * tx * (3 - 2 * tx); tz = tz * tz * (3 - 2 * tz);
        double a = unit(hash(seed, x0, z0, salt)), b = unit(hash(seed, x0 + 1, z0, salt)), c = unit(hash(seed, x0, z0 + 1, salt)), d = unit(hash(seed, x0 + 1, z0 + 1, salt));
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }

    // ---- the isles ------------------------------------------------------------------------------------------------
    public static final int ISLE_CELL = 96, ISLE_REACH = 700;
    /** A floating isle: centre, radius, top height and biome. */
    public record Isle(int x, int y, int z, int r, int biome) {}

    /** The big isle and the small islet of a 96 x 96 cell (either may be null). The middle cell holds the home island. */
    public static Isle[] islesOf(long seed, int gx, int gz) {
        Isle[] out = new Isle[2];
        long h = hash(seed, gx, gz, 0x1515L);
        int cx = gx * ISLE_CELL + ISLE_CELL / 2, cz = gz * ISLE_CELL + ISLE_CELL / 2;
        if (Math.hypot(cx, cz) > ISLE_REACH) return out;
        int biome = biomeOfCell(seed, gx, gz);
        boolean home = Math.abs(gx * ISLE_CELL + ISLE_CELL / 2) < ISLE_CELL && Math.abs(gz * ISLE_CELL + ISLE_CELL / 2) < ISLE_CELL;
        if ((h & 7) < 6) {
            int r = 14 + (int) ((h >>> 3) % 17);
            int x = gx * ISLE_CELL + r + 4 + (int) ((h >>> 9) % (ISLE_CELL - 2 * r - 8)), z = gz * ISLE_CELL + r + 4 + (int) ((h >>> 21) % (ISLE_CELL - 2 * r - 8));
            int y = 34 + (int) ((h >>> 33) % 70);
            Isle big = new Isle(x, y, z, r, biome);
            if ((!home || Math.hypot(x, z) > MarshintineOldKeeps.ISLAND_R + r + 10) && !MarshintineHollowCathedral.near(seed, x, z, r + 10) && !MarshintineCapital.near(seed, x, z, r + 10)) out[0] = big;   // v0.1.36: none on the cathedral's grounds
        }
        long g = hash(seed, gx, gz, 0x5A11L);
        if ((g & 3) != 0) {
            int r = 4 + (int) ((g >>> 2) % 6);
            int x = gx * ISLE_CELL + r + 2 + (int) ((g >>> 8) % (ISLE_CELL - 2 * r - 4)), z = gz * ISLE_CELL + r + 2 + (int) ((g >>> 20) % (ISLE_CELL - 2 * r - 4));
            int y = 30 + (int) ((g >>> 32) % 90);
            Isle small = new Isle(x, y, z, r, biome);
            boolean clear = out[0] == null || Math.hypot(x - out[0].x(), z - out[0].z()) > out[0].r() + r + 6;
            if (clear && Math.hypot(x, z) > MarshintineOldKeeps.ISLAND_R + r + 10 && !MarshintineHollowCathedral.near(seed, x, z, r + 10) && !MarshintineCapital.near(seed, x, z, r + 10)) out[1] = small;
        }
        return out;
    }

    /** Biomes come in regions of a few cells. */
    static int biomeOfCell(long seed, int gx, int gz) {
        double n = noise(seed, gx, gz, 3.2, 0xB10E), m = noise(seed, gx, gz, 2.1, 0xB10F);
        double k = noise(seed, gx, gz, 2.6, 0xB110);   // v0.1.29: each old biome shares its regions with a new one
        if (n < 0.28) return k < 0.62 ? BONE_BARRENS : MarshintineHollowDepths.ASHEN_HUSH;
        if (n > 0.74) return k < 0.62 ? BASALT_SPIRES : MarshintineHollowDepths.CRYSTAL_SHELF;
        if (m < 0.36) return k < 0.62 ? MOULDFEN : MarshintineHollowDepths.GLOWMIRE;
        if (m < 0.66) return k < 0.62 ? SPOREWOOD : MarshintineHollowDepths.ROOTWOOD_HANG;
        return GLOOMCAP_FOREST;
    }

    /** The biome at a place: the nearest isle's, or the Mouldfen round the home island. */
    public static int biomeAt(long seed, double x, double z) {
        if (Math.hypot(x, z) < MarshintineOldKeeps.ISLAND_R + 20) return MOULDFEN;
        int gx = Math.floorDiv((int) Math.floor(x), ISLE_CELL), gz = Math.floorDiv((int) Math.floor(z), ISLE_CELL);
        return biomeOfCell(seed, gx, gz);
    }

    /** Solid run of a Hollow column: {bottom, top, surface kind, biome}, or null for open void. Surface kinds: 0 mould, 1 ash, 2 basalt, 3 hollowstone. */
    public static int[] column(long seed, int x, int z) {
        double d = Math.hypot(x + 0.5, z + 0.5);
        if (d <= MarshintineOldKeeps.ISLAND_R) {   // the home island: hollowstone under a skin of mould
            long h = hash(seed, x, z, 0x401L);
            int top = MarshintineOldKeeps.HOLLOW_TOP - ((h & 15) == 0 && d > 10 ? 1 : 0);
            int depth = (int) ((1 - d / MarshintineOldKeeps.ISLAND_R) * 22) + 3 + (int) ((h >>> 8) & 3);
            boolean mould = d > 4.5 && noise(seed, x, z, 7, 0x3A) > 0.42;
            return new int[]{top - depth, top, mould ? 0 : 3, MOULDFEN};
        }
        if (d > ISLE_REACH + 40) return null;
        int gx = Math.floorDiv(x, ISLE_CELL), gz = Math.floorDiv(z, ISLE_CELL);
        for (Isle is : islesOf(seed, gx, gz)) {
            if (is == null) continue;
            double e = Math.hypot(x - is.x(), z - is.z());
            double wobble = (noise(seed, x, z, 9, 0x77) - 0.5) * is.r() * 0.35;
            if (e > is.r() + wobble) continue;
            double t = 1 - e / Math.max(1, is.r() + wobble);
            int hill = (int) Math.round((noise(seed, x, z, 14, 0x91) - 0.35) * (is.r() > 10 ? 9 : 3) * Math.min(1, t * 2.5));
            int top = is.biome() >= MarshintineHollowDepths.CRYSTAL_SHELF ? MarshintineHollowDepths.shapeTop(seed, is.biome(), is.y(), hill, x, z) : is.y() + hill;
            int depth = (int) (t * is.r() * 0.95) + 2 + (int) (hash(seed, x, z, 0xDE) & 3);
            int kind = switch (is.biome()) { case BONE_BARRENS -> 1; case BASALT_SPIRES -> 2; default -> is.biome() >= MarshintineHollowDepths.CRYSTAL_SHELF ? MarshintineHollowDepths.kind(is.biome()) : 0; };
            if (is.biome() == BASALT_SPIRES) {   // columns of basalt rise from the isle in crowded spires
                double sp = noise(seed, x, z, 5, 0xBA5);
                if (sp > 0.62) top += (int) ((sp - 0.62) * 60 * Math.min(1, t * 2));
            }
            return new int[]{top - depth, top, kind, is.biome()};
        }
        return null;
    }

    // ---- writing a chunk ------------------------------------------------------------------------------------------
    /** Fills a chunk of the Hollow (replaces v0.1.22's plainer generator; the home island and its gate are unchanged). */
    public static void generate(InfiniteChunkWorld.Chunk c, long seed) {
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz;
            int[] col = column(seed, x, z);
            if (col == null) continue;
            for (int y = col[0]; y <= col[1]; y++) {
                int state = MarshintineOldKeeps.S_HOLLOWSTONE;
                if (y > col[1] - 3) state = switch (col[2]) { case 1 -> MarshintineStates114.S_ASH; case 2 -> MarshintineStates114.S_BASALT; default -> state; };
                if (y == col[1] && col[2] == 0) state = S_MOULD;
                if (y == col[1] && col[2] == MarshintineHollowDepths.KIND_GLOWMOSS) state = MarshintineHollowDepths.S_GLOWMOSS;   // v0.1.29
                set(c, lx, y, lz, STONE_HOST, state);
            }
            plants(c, seed, lx, lz, x, z, col);
        }
        // giant mushrooms (they reach across chunk edges, so every nearby one writes its share)
        for (int gx = Math.floorDiv(c.cx * 16 - 6, 7); gx <= Math.floorDiv(c.cx * 16 + 21, 7); gx++)
            for (int gz = Math.floorDiv(c.cz * 16 - 6, 7); gz <= Math.floorDiv(c.cz * 16 + 21, 7); gz++) mushroom(c, seed, gx, gz);
        MarshintineHollowDepths.decorate(c, seed);   // v0.1.29: crystal spires, dead stems, hanging roots
        MarshintineHollowRuins.decorate(c, seed);   // v0.1.24: ores, veins, vents, giant skeletons and ruins
        MarshintineAirships.decorate(c, seed);   // v0.1.25: derelict airships high between the isles
        MarshintineCapital.apply(c, seed);   // v0.1.48: the Drowned Capital
        MarshintineHollowSpheres.apply(c, seed);   // v0.1.42: biospheres in the void
        MarshintineHollowBridges.apply(c, seed);   // v0.1.41: rope bridges between the isles
        MarshintineOreOrbs.apply(c, seed);   // v0.1.43: ore orbs hanging in the void
        MarshintineHollowHelix.apply(c, seed);   // v0.1.53: the Void Strands
        MarshintineHollowThorns.apply(c, seed);   // v0.1.54: the Thorns
        MarshintineHollowBelow.apply(c, seed);   // v0.1.77: the Underhangs far below the isles
        MarshintineAbyss.apply(c, seed);   // v0.1.82: the Abyssal Spires below them
        MarshintineHollowCathedral.apply(c, seed);   // v0.1.36: the Hollow Cathedral on its rock
        // the home island's pillars, lamps and gate (as in v0.1.22)
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3;
            int px = (int) Math.round(Math.cos(a) * 20), pz = (int) Math.round(Math.sin(a) * 20);
            for (int y = MarshintineOldKeeps.HOLLOW_TOP + 1; y <= MarshintineOldKeeps.HOLLOW_TOP + 9; y++) MarshintineOldKeeps.local(c, px, y, pz, STONE_HOST, MarshintineOldKeeps.S_HOLLOWSTONE);
            MarshintineOldKeeps.local(c, px, MarshintineOldKeeps.HOLLOW_TOP + 10, pz, MarshintineOldKeeps.CRYSTAL_LAMP, 0);
        }
        int[] g = MarshintineOldKeeps.HOLLOW_GATE;
        if (MarshintineGreatGate.on(MarshintineTerrainGen.active)) {   // v0.1.46: the home arch, always open
            MarshintineGreatGate.arch((x, y, z, id, meta) -> MarshintineOldKeeps.local(c, x, y, z, id, meta), g[0], MarshintineOldKeeps.HOLLOW_TOP, MarshintineGreatGate.HOME_PLANE);
            double[] a = MarshintineOldKeeps.HOLLOW_ARRIVAL;
            for (int y = (int) a[1]; y <= a[1] + 2; y++) clearLocal(c, (int) Math.floor(a[0]), y, (int) Math.floor(a[2]));
            return;
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            MarshintineOldKeeps.local(c, g[0] + dx, MarshintineOldKeeps.HOLLOW_TOP, g[2] + dz, STONE_HOST, MarshintineStates114.S_OBSIDIAN);
            for (int y = g[1]; y <= g[1] + 2; y++) clearLocal(c, g[0] + dx, y, g[2] + dz);
        }
        for (int[] p : MarshintineOldKeeps.RING) MarshintineOldKeeps.local(c, g[0] + p[0], g[1], g[2] + p[1], STONE_HOST, MarshintineOldKeeps.S_GATE_FRAME_EYE);
        // keep the landing clear of growth
        double[] a = MarshintineOldKeeps.HOLLOW_ARRIVAL;
        for (int y = (int) a[1]; y <= a[1] + 2; y++) clearLocal(c, (int) Math.floor(a[0]), y, (int) Math.floor(a[2]));
    }

    static void set(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int id, int meta) { c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, meta); }
    static void clearLocal(InfiniteChunkWorld.Chunk c, int x, int y, int z) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        c.set(lx, y, lz, (byte) 0); c.setMeta(lx, y, lz, 0);
    }

    /** Small mushrooms, spore tufts and the odd lamp on a column's top. */
    static void plants(InfiniteChunkWorld.Chunk c, long seed, int lx, int lz, int x, int z, int[] col) {
        if (col[2] == 2 || Math.hypot(x + 0.5, z + 0.5) < 5) return;
        if (col[3] >= MarshintineHollowDepths.CRYSTAL_SHELF) { MarshintineHollowDepths.plants(c, seed, lx, lz, x, z, col); return; }   // v0.1.29
        long h = hash(seed, x, z, 0x9A7);
        int r = (int) (h & 255), y = col[1] + 1;
        int shroom = switch (col[3]) { case MOULDFEN -> 22; case SPOREWOOD -> 14; case GLOOMCAP_FOREST -> 10; default -> 3; };
        int tuft = switch (col[3]) { case MOULDFEN -> 30; case BONE_BARRENS -> 10; default -> 16; };
        if (r < shroom) set(c, lx, y, lz, FLOWER_HOST, F_SHROOM);
        else if (r < shroom + tuft) set(c, lx, y, lz, FLOWER_HOST, F_SPORE_TUFT);
        else if (col[3] == GLOOMCAP_FOREST && r < shroom + tuft + 3) set(c, lx, y, lz, STONE_HOST, S_GLOOMCAP);   // a single glowing cap on the ground
    }

    /** One giant mushroom per 7 x 7 grid cell, where the ground suits it. */
    static void mushroom(InfiniteChunkWorld.Chunk c, long seed, int gx, int gz) {
        long h = hash(seed, gx, gz, 0x5400L);
        int x = gx * 7 + 1 + (int) (h % 5), z = gz * 7 + 1 + (int) ((h >>> 8) % 5);
        if (Math.hypot(x, z) < MarshintineOldKeeps.ISLAND_R - 4 && Math.hypot(x, z) < 12) return;   // keep the gate yard open
        int[] col = column(seed, x, z);
        if (col == null || col[2] != 0) return;
        int chance = switch (col[3]) { case SPOREWOOD -> 70; case GLOOMCAP_FOREST -> 60; case MOULDFEN -> 14; case MarshintineHollowDepths.ROOTWOOD_HANG -> 45; default -> 0; };
        if ((int) ((h >>> 16) % 100) >= chance) return;
        boolean glow = col[3] == GLOOMCAP_FOREST || ((h >>> 24) & 7) == 0;
        int stem = 4 + (int) ((h >>> 28) % (col[3] == SPOREWOOD ? 8 : 5)), rad = 2 + (int) ((h >>> 34) % 2) + (stem > 8 ? 1 : 0);
        int capState = glow ? S_GLOOMCAP : S_GREY_CAP, y0 = col[1] + 1;
        for (int y = y0; y < y0 + stem; y++) MarshintineOldKeeps.local(c, x, y, z, STONE_HOST, S_STEM);
        int top = y0 + stem;
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > rad + 0.4) continue;
            MarshintineOldKeeps.local(c, x + dx, top, z + dz, STONE_HOST, capState);
            if (d > rad - 0.8) MarshintineOldKeeps.local(c, x + dx, top - 1, z + dz, STONE_HOST, capState);   // the cap's drooping rim
        }
        if (rad >= 3) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) MarshintineOldKeeps.local(c, x + dx, top + 1, z + dz, STONE_HOST, capState);
    }

    // ---- haze, spores and sound -----------------------------------------------------------------------------------
    /** The haze colour at the player, blended toward the dark at depth. */
    public static float[] haze(long seed, double x, double y, double z) {
        float[] h = HAZE[biomeAt(seed, x, z)];
        float k = y < 0 ? 0.6f : 1f;
        return new float[]{h[0] * k, h[1] * k, h[2] * k};
    }
    public static int sporeColour(long seed, double x, double z) { return SPORE[biomeAt(seed, x, z)]; }

    // ---- recipes ------------------------------------------------------------------------------------------------------
    /** Mould Spores on Highland Slate spread mould (2); a Gloomcap between two Iron Rods makes a lantern; a Fungal Stem splits into 3 planks. */
    public static int[] recipe(int[] p, int h, int w) {
        int n = 0, spores = 0, mould = 0, stem = 0;
        for (int v : p) if (v != 0) { n++; if (v == MOULD_SPORES) spores++; else if (v == HOLLOW_MOULD) mould++; else if (v == FUNGAL_STEM) stem++; }
        if (n == 2 && spores == 1 && p.length > 0 && count(p, 3) == 1) return new int[]{HOLLOW_MOULD, 2};   // spores spread mould onto slate
        if (h == 3 && w == 3 && p[4] == GLOOMCAP && p[1] == 55 && p[7] == 55 && p[3] == 0 && p[5] == 0 && p[0] == 0 && p[2] == 0 && p[6] == 0 && p[8] == 0) return new int[]{82, 1};   // gloomcap in an iron frame: a lantern
        if (n == 1 && stem == 1) return new int[]{10, 3};   // a fungal stem splits into timber planks
        return null;
    }
    static int count(int[] p, int id) { int k = 0; for (int v : p) if (v == id) k++; return k; }

    // ---- art --------------------------------------------------------------------------------------------------------
    static int grain(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int shade(int argb, float f) { return MarshintineOldKeeps.shade(argb, f); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) {
            int[] t = MarshintineAtlasExt.tile(i);
            MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i));
        }
    }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        int[] stone = MarshintineOldKeeps.terrain16(MarshintineOldKeeps.T_HOLLOW);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = grain(x, y, i), c = 0;
            switch (i) {
                case T_MOULD_TOP -> {   // soft grey-green mould with pale fuzz and violet specks
                    c = shade(0xFF56604A, 0.8f + g / 110f);
                    if (grain(x, y, 31) > 27) c = 0xFFB8C8A0;
                    if (grain(x, y, 47) == 31) c = 0xFF8E6AB0;
                }
                case T_MOULD_SIDE -> {   // hollowstone with mould creeping over the top edge
                    int fringe = 3 + (grain(x, 0, 9) % 3);
                    c = y < fringe ? shade(0xFF56604A, 0.8f + g / 110f) : stone[y * 16 + x];
                    if (y == fringe && (g & 1) == 0) c = 0xFF3E4636;
                }
                case T_STEM -> {   // pale fibrous stalk
                    c = shade(0xFFD8D0C0, 0.82f + g / 140f);
                    if ((x + (y / 5)) % 4 == 0) c = shade(c, 0.86f);
                    if (grain(x, y, 61) > 29) c = 0xFFB0A894;
                }
                case T_GREY_CAP -> {   // dusky grey-violet cap with pale spots
                    c = shade(0xFF6C5E74, 0.82f + g / 120f);
                    double sx = (x + 3) % 7 - 3, sy = (y + (x / 7) * 3) % 7 - 3;
                    if (sx * sx + sy * sy < 2.2) c = 0xFFD6CCDC;
                }
                case T_GLOOMCAP -> {   // deep teal cap that glows green through its gills
                    c = shade(0xFF1E5A4C, 0.8f + g / 110f);
                    double sx = (x + 2) % 6 - 2.5, sy = (y + 1) % 6 - 2.5;
                    if (sx * sx + sy * sy < 2.0) c = 0xFF9CFFC8;
                    else if (g > 26) c = 0xFF4CD89A;
                }
                case T_SHROOM -> {   // a little mushroom sprite (transparent round it)
                    boolean stalk = x >= 7 && x <= 8 && y >= 8 && y <= 15;
                    double d = Math.hypot(x - 7.5, (y - 7.0) * 1.6);
                    boolean cap = y <= 8 && y >= 3 && d < 6;
                    c = cap ? (grain(x, y, 3) > 27 ? 0xFFE0D8E8 : 0xFF8A6A9E) : stalk ? 0xFFD8D0C0 : 0;
                    if (x >= 2 && x <= 4 && y >= 11) { double e = Math.hypot(x - 3, (y - 11.5) * 1.6); if (y <= 12 && e < 2.2) c = 0xFF8A6A9E; else if (x == 3 && y > 12) c = 0xFFD8D0C0; }
                }
                case T_SPORE_TUFT -> {   // thin pale stalks with spore heads
                    for (int s = 0; s < 4; s++) {
                        int sx = 3 + s * 3, top = 4 + (s * 5) % 6;
                        if (x == sx && y >= top + 1) c = 0xFFA8B890;
                        if (Math.abs(x - sx) <= 1 && Math.abs(y - top) <= 1) c = (s & 1) == 0 ? 0xFFD8F0B0 : 0xFFC8B0E8;
                    }
                }
                default -> c = 0xFFFF00FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Item icons of 397..403. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case HOLLOW_MOULD -> MarshintineAtlasExt.cube(t, terrain16(T_MOULD_TOP), terrain16(T_MOULD_SIDE));
            case FUNGAL_STEM -> MarshintineAtlasExt.cube(t, terrain16(T_STEM), terrain16(T_STEM));
            case GREY_CAP -> MarshintineAtlasExt.cube(t, terrain16(T_GREY_CAP), terrain16(T_GREY_CAP));
            case GLOOMCAP -> MarshintineAtlasExt.cube(t, terrain16(T_GLOOMCAP), terrain16(T_GLOOMCAP));
            case HOLLOW_SHROOM -> System.arraycopy(terrain16(T_SHROOM), 0, t, 0, 256);
            case SPORE_TUFT -> System.arraycopy(terrain16(T_SPORE_TUFT), 0, t, 0, 256);
            case MOULD_SPORES -> {   // a little cloth pouch of pale green spores
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, (y - 9) * 1.1);
                    int c = 0;
                    if (d < 5.5) c = shade(0xFF8A7A5E, 0.85f + grain(x, y, 4) / 140f);
                    if (y >= 3 && y <= 4 && x >= 6 && x <= 9) c = 0xFF5E5240;
                    if (y < 3 && (x == 6 || x == 9 || x == 7)) c = 0xFFC8E8A0;
                    t[y * 16 + x] = c;
                }
            }
            default -> { return null; }
        }
        return t;
    }
}
