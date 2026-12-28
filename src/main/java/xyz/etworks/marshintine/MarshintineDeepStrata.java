package xyz.etworks.marshintine;

import java.util.*;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * The deep strata (Alpha v0.1.18): everything from the old -100 floor down to the bedrock at Y -2300, generated a
 * 16-block section at a time as something comes near (vertical streaming) and released again when it is far away and
 * nobody has changed it.
 *
 * <ul>
 *   <li><b>Tier I, the Undercroft</b> (-101 .. -700): Highland Slate with granite bodies; narrow winding tunnels and
 *       <b>aquifers</b> - flooded caves below a local water table that changes from place to place.</li>
 *   <li><b>Tier II, the Basalt Deeps</b> (-700 .. -1400): basalt and slate; wide open caverns; richer cobalt and amethyst.</li>
 *   <li><b>Tier III, the Ember Abyss</b> (-1400 .. -2300): basalt shot through with magma veins; huge <b>lava caverns</b>
 *       whose floors are lakes of glowing magma; rose crystal. Below -1900 the void fog closes in.</li>
 *   <li>The bedrock floor: solid at -2300, ragged up to -2297.</li>
 * </ul>
 * v0.1.175 the Taller World: in a realm made since, the Ember Abyss opens downwards instead, into three more tiers,
 * and the floor lies at -8180:
 * <ul>
 *   <li><b>Tier IV, the Crystal Halls</b> (-2300 .. -3600): tall halls in basalt and calcite, their walls skinned with
 *       budding corundum and their floors grown with corundum clusters; rose crystal in seams.</li>
 *   <li><b>Tier V, the Hushed Deep</b> (-3600 .. -5800): the greatest voids under the world, kilometres of open dark
 *       held up by slate pillars, with little ore and no water.</li>
 *   <li><b>Tier VI, the Root Fire</b> (-5800 .. -8180): obsidian and basalt over seas of magma; ember garnets.
 *       The void fog closes in from -7600.</li>
 * </ul>
 * Everything is a pure function of the seed and position, so a released section comes back exactly the same.
 */
public final class MarshintineDeepStrata {
    private MarshintineDeepStrata() {}

    public static final int TIER2_Y = -700, TIER3_Y = -1400, VOID_FOG_Y = -1900;
    /** v0.1.175: the deeper tiers (realms made since; generation version {@link #DEEPER_VERSION}). */
    public static final int TIER4_Y = -2300, TIER5_Y = -3600, TIER6_Y = -5800, DEEP_VOID_FOG_Y = -7600, DEEPER_VERSION = 173;
    static final long S_HALL = 0x44454550_48L, S_HUSH = 0x44454550_49L, S_SEA = 0x44454550_4AL;

    /** True when a realm has the deeper strata (made since v0.1.175, the normal world). */
    public static boolean deeper(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= DEEPER_VERSION && s.preset == 0; }

    /** Where the void fog starts in a realm. */
    public static int voidFogY(MarshintineWorldgenSettings s) { return deeper(s) ? DEEP_VOID_FOG_Y : VOID_FOG_Y; }
    /** Sections 0 .. TOP_SECTION - 1 are deep strata; TOP_SECTION is the first one generated with the chunk (Y -100). */
    public static final int TOP_SECTION = InfiniteChunkWorld.sectionOf(InfiniteChunkWorld.BASE_MIN_Y);
    static final byte AIR = 0, SLATE = 3, WATER = 6, HOST = 25, MAGMA = 39, COBALT = 83, AMETHYST = 84, ROSE = 7, BEDROCK = (byte) 170;
    static final long S_CAVE_A = 0x44454550_41L, S_CAVE_B = 0x44454550_42L, S_CAVERN = 0x44454550_43L, S_AQUA = 0x44454550_44L,
            S_ROCK = 0x44454550_45L, S_ORE = 0x44454550_46L, S_TABLE = 0x44454550_47L;

    /** Which strata tier a Y lies in: 1, 2 or 3 (0 above the strata). */
    public static int tier(int y) { return y >= InfiniteChunkWorld.BASE_MIN_Y ? 0 : y >= TIER2_Y ? 1 : y >= TIER3_Y ? 2 : y >= TIER4_Y ? 3 : y >= TIER5_Y ? 4 : y >= TIER6_Y ? 5 : 6; }

    /** v0.1.175: the name of a tier, for the Compendium and the F3 screen. */
    public static String tierName(int t) {
        return switch (t) { case 1 -> "THE UNDERCROFT"; case 2 -> "THE BASALT DEEPS"; case 3 -> "THE EMBER ABYSS"; case 4 -> "THE CRYSTAL HALLS"; case 5 -> "THE HUSHED DEEP"; case 6 -> "THE ROOT FIRE"; default -> ""; };
    }

    /** v0.1.186: whether the realm being made has the Caves Overhaul. */
    static boolean caves186() { return MarshintineCaves186.on(MarshintineTerrainGen.active); }

    public static boolean isDeepSection(int si) { return si >= 0 && si < TOP_SECTION; }

    // ------------------------------------------------------------------------------------------------ streaming

    /** Generates one deep section of a chunk if it has not been yet. Returns true when it generated something. */
    public static boolean ensure(InfiniteChunkWorld.Chunk c, long seed, int si) {
        if (!isDeepSection(si) || c.deepGen.get(si)) return false;
        if (MarshintineTerrainGen.active != null && MarshintinePresets.empty(MarshintineTerrainGen.active.preset)) { c.deepGen.set(si); return false; }   // v0.1.20 Superflat / Skyblock
        c.deepGen.set(si);
        if (c.sections[si] != null) { c.deepEdited.set(si); return false; }   // saved by a player: keep it as it is
        byte[] blocks = new byte[4096];
        byte[] meta = generate(seed, c.cx, c.cz, si, blocks);
        boolean any = false; for (byte b : blocks) if (b != 0) { any = true; break; }
        if (any) c.sections[si] = blocks;
        if (meta != null) { if (c.meta == null) c.meta = new byte[InfiniteChunkWorld.SECTIONS][]; c.meta[si] = meta; }
        c.dirty = true;
        StarlightNibbleEngine.invalidateChunk(c.cx, c.cz);
        return true;
    }

    /**
     * Vertical streaming round the player: generates the deep sections from 3 below to 2 above the player's, in the
     * loaded chunks within {@code radius} chunks, nearest first, at most {@code budget} sections (the player's own column
     * is always done in full so the ground under their feet exists). Returns how many were generated.
     */
    public static int stream(InfiniteChunkWorld world, long seed, double px, double py, double pz, int radius, int budget) {
        int ps = InfiniteChunkWorld.sectionOf((int) Math.floor(Math.max(InfiniteChunkWorld.MIN_Y, Math.min(InfiniteChunkWorld.MAX_Y - 1, py))));
        if (ps - 3 >= TOP_SECTION) return 0;
        int pcx = Math.floorDiv((int) Math.floor(px), 16), pcz = Math.floorDiv((int) Math.floor(pz), 16), made = 0;
        for (int r = 0; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                InfiniteChunkWorld.Chunk c = world.chunks.get(InfiniteChunkWorld.key(pcx + dx, pcz + dz));
                if (c == null) continue;
                for (int si = Math.max(0, ps - 3); si <= Math.min(TOP_SECTION - 1, ps + 2); si++) {
                    if (r > 0 && made >= budget) return made;
                    if (ensure(c, seed, si)) { made++; touchNeighbours(world, c); }
                }
            }
        }
        return made;
    }

    /**
     * v0.1.64: a new deep section changes what the chunks beside it see across their borders (a neighbour meshed before
     * this section existed saw open air there, and drew water walls and cave faces along the border). Ask the already
     * meshed neighbours to mesh again.
     */
    static void touchNeighbours(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            InfiniteChunkWorld.Chunk n = world.chunks.get(InfiniteChunkWorld.key(c.cx + dx, c.cz + dz));
            if (n != null && n.meshRevision > 0) n.dirty = true;
        }
    }

    /** Releases generated deep sections nobody changed that lie more than {@code keep} sections from the player's. */
    public static int release(InfiniteChunkWorld world, double py, int keep) {
        int ps = InfiniteChunkWorld.sectionOf((int) Math.floor(Math.max(InfiniteChunkWorld.MIN_Y, Math.min(InfiniteChunkWorld.MAX_Y - 1, py))));
        int freed = 0;
        for (InfiniteChunkWorld.Chunk c : world.chunks.values()) {
            if (c.deepGen.isEmpty()) continue;
            for (int si = c.deepGen.nextSetBit(0); si >= 0 && si < TOP_SECTION; si = c.deepGen.nextSetBit(si + 1)) {
                if (Math.abs(si - ps) <= keep || c.deepEdited.get(si)) continue;
                c.sections[si] = null;
                if (c.meta != null) c.meta[si] = null;
                if (c.fluid != null) c.fluid[si] = null;
                c.deepGen.clear(si);
                c.dirty = true;
                freed++;
            }
        }
        return freed;
    }

    // ------------------------------------------------------------------------------------------------ generation

    /** Fills one section (blocks indexed like a chunk section); returns its states, or null when it has none. */
    public static byte[] generate(long seed, int cx, int cz, int si, byte[] out) {
        int baseY = InfiniteChunkWorld.sectionBaseY(si), bx = cx * 16, bz = cz * 16;
        final int floor = InfiniteChunkWorld.floorY();   // v0.1.175: -2300, or -8180 in a realm with the deeper strata
        if (baseY + 15 < floor) return null;   // under the bedrock: never seen
        if (baseY + 15 < TIER4_Y) return generateDeeper(seed, cx, cz, baseY, out, floor);   // v0.1.175 tiers IV .. VI (only reached in a deeper realm)
        // Coarse 4x4x4 lattice of the cave fields, interpolated (5 x 5 x 5 samples per section)
        double[] tunA = lattice(seed ^ S_CAVE_A, bx, baseY, bz, 36, 22), tunB = lattice(seed ^ S_CAVE_B, bx, baseY, bz, 36, 22);
        double[] cav = lattice(seed ^ S_CAVERN, bx, baseY, bz, 70, 40), rock = lattice(seed ^ S_ROCK, bx, baseY, bz, 40, 28);
        byte[] meta = null;
        for (int ly = 0; ly < 16; ly++) {
            int y = baseY + ly, t = tier(y);
            if (y < floor) continue;
            if (y < TIER4_Y) { byte[][] mh = {meta}; generateDeeperRow(seed, bx, bz, y, ly, out, floor, mh); meta = mh[0]; continue; }   // the -2304 .. -2301 rows of the section that straddles the old floor (deeper realms only)
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int wx = bx + lx, wz = bz + lz, i = (ly << 8) | (lx << 4) | lz;
                if (y <= floor + (int) (hash(seed ^ 0x4245L, wx, wz) & 3)) { out[i] = BEDROCK; continue; }
                double a = sample(tunA, lx, ly, lz), b = sample(tunB, lx, ly, lz), cv = sample(cav, lx, ly, lz), rk = sample(rock, lx, ly, lz);
                boolean tunnel = Math.abs(a) < (t == 1 ? 0.075 : 0.055) && Math.abs(b) < (t == 1 ? 0.075 : 0.055);
                boolean cavern = t >= 2 && cv > (t == 3 ? 0.30 : caves186() && t == 2 ? 0.56 : 0.40);   /* v0.1.186: the Basalt Deeps' caverns are smaller, and cave country runs between them */
                boolean nearFloor = y <= floor + 6;
                if ((tunnel || cavern) && !nearFloor && y < InfiniteChunkWorld.BASE_MIN_Y - 3) {
                    if (t == 1 && y <= waterTable(seed, wx, wz)) out[i] = WATER;                  // aquifer
                    else if (t == 3 && cavern && cv < 0.38 && y <= lakeLevel(seed, wx, wz)) out[i] = MAGMA;   // lava lake
                    else out[i] = AIR;
                    continue;
                }
                // Solid rock, by tier
                int state = 0; byte id = SLATE;
                if (t == 1) { if (rk > 0.35) { id = HOST; state = MarshintineStates114.S_GRANITE; } }
                else if (t == 2) { if (rk > -0.15) { id = HOST; state = MarshintineStates114.S_BASALT; } }
                else { id = HOST; state = MarshintineStates114.S_BASALT; if (Math.abs(rk) < 0.03) { id = MAGMA; state = 0; } }
                long h = hash(seed ^ S_ORE, wx, y, wz);
                int roll = (int) ((h >>> 20) & 1023);
                if (roll < (t == 1 ? 3 : t == 2 ? 6 : 4)) { id = COBALT; state = 0; }
                else if (roll < (t == 1 ? 4 : t == 2 ? 9 : 7)) { id = AMETHYST; state = 0; }
                else if (t == 3 && roll < 10) { id = ROSE; state = 0; }
                else if (t == 3 && MarshintineEmberForge.garnet(roll)) { id = HOST; state = MarshintineEmberForge.S_GARNET_ORE; }   // v0.1.76 ember garnets (new realms)
                out[i] = id;
                if (state != 0) { if (meta == null) meta = new byte[4096]; meta[i] = (byte) state; }
            }
        }
        if (caves186()) meta = MarshintineCaves186.deepSection(seed, cx, cz, baseY, out, meta, floor);   /* v0.1.186 cave country in the deep */
        if (MarshintineWorldStart.structures(MarshintineTerrainGen.active)) {   // v0.1.69: STRUCTURES: OFF leaves the deep bare
            meta = MarshintineShatteredEcho.fill(seed, cx, cz, baseY, out, meta);   // v0.1.61 the Shattered Echo
            meta = MarshintineDeepSpheres.fill(seed, cx, cz, baseY, out, meta);     // v0.1.63 the Kept Gardens
            meta = MarshintineEmberForge.fill(seed, cx, cz, baseY, out, meta);      // v0.1.76 the Keepers' forges
        }
        return meta;
    }

    // ------------------------------------------------------------------------------------------------ v0.1.175 the deeper tiers

    /** Fills a section wholly below Y -2300 (tiers IV .. VI). */
    static byte[] generateDeeper(long seed, int cx, int cz, int baseY, byte[] out, int floor) {
        byte[][] meta = {null};
        int bx = cx * 16, bz = cz * 16;
        for (int ly = 0; ly < 16; ly++) { int y = baseY + ly; if (y >= floor) generateDeeperRow(seed, bx, bz, y, ly, out, floor, meta); }
        if (caves186()) meta[0] = MarshintineCaves186.deepSection(seed, cx, cz, baseY, out, meta[0], floor);   /* v0.1.186 cave country in the deep */
        return meta[0];
    }

    /**
     * One row of blocks (16 x 16) in tiers IV .. VI. Pure in (seed, x, y, z), sampled from 3D noise directly, so rows of
     * the same section don't depend on each other. {@code meta[0]} receives the states.
     */
    static void generateDeeperRow(long seed, int bx, int bz, int y, int ly, byte[] out, int floor, byte[][] meta) {
        int t = tier(y);
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int wx = bx + lx, wz = bz + lz, i = (ly << 8) | (lx << 4) | lz;
            if (y <= floor + (int) (hash(seed ^ 0x4245L, wx, wz) & 3)) { out[i] = BEDROCK; continue; }
            boolean nearFloor = y <= floor + 6;
            byte id; int state = 0;
            long h = hash(seed ^ S_ORE, wx, y, wz);
            int roll = (int) ((h >>> 20) & 1023);
            if (t == 4) {   // the Crystal Halls: tall halls (stretched in Y), skinned with crystal
                double hall = noise3(seed ^ S_HALL, wx / 64.0, y / 90.0, wz / 64.0), rk = noise3(seed ^ S_ROCK, wx / 40.0, y / 28.0, wz / 40.0);
                if (hall > 0.30 && !nearFloor) {
                    boolean onFloor = noise3(seed ^ S_HALL, wx / 64.0, (y - 1) / 90.0, wz / 64.0) <= 0.30;
                    out[i] = onFloor && roll < 40 ? (byte) 48 : AIR;   // corundum clusters grow from the hall floors
                    continue;
                }
                if (hall > 0.25) {   // the crystal skin, in broad patches of corundum and calcite
                    double patch = noise3(seed ^ S_HALL ^ 0x51L, wx / 9.0, y / 9.0, wz / 9.0);
                    id = HOST; state = patch > -0.15 ? MarshintineStates114.S_BUDDING_CORUNDUM : MarshintineStates114.S_CALCITE;
                }
                else { id = HOST; state = rk > 0.2 ? MarshintineStates114.S_CALCITE : MarshintineStates114.S_BASALT; }
                if (roll < 5) { id = ROSE; state = 0; }
                else if (roll < 9) { id = AMETHYST; state = 0; }
            } else if (t == 5) {   // the Hushed Deep: vast voids round slate pillars
                double hush = noise3(seed ^ S_HUSH, wx / 150.0, y / 110.0, wz / 150.0);
                double pillar = noise2(seed ^ S_HUSH ^ 0x50L, wx / 22.0, wz / 22.0);
                if (!caves186() && hush > 0.05 && pillar < 0.55 && !nearFloor && y > TIER6_Y + 8) { out[i] = AIR; continue; }   /* v0.1.186: no more single giant voids; the cave country is carved after */
                id = SLATE;
                if (pillar >= 0.55 && pillar < 0.575 && hush > 0.05 && (hash(seed ^ S_HUSH, wx, y >> 2, wz) & 7) == 0) { out[i] = MAGMA; continue; }   // ember seams glow faintly in the pillars' skins
                if (roll < 2) { id = COBALT; }
                else if (roll < 3) { id = AMETHYST; }
            } else {   // the Root Fire: obsidian crust over magma seas
                double cav = noise3(seed ^ S_CAVERN, wx / 80.0, y / 46.0, wz / 80.0), rk = noise3(seed ^ S_ROCK, wx / 40.0, y / 28.0, wz / 40.0);
                if (cav > 0.28 && !nearFloor) {
                    out[i] = y <= seaLevel(seed, wx, wz) ? MAGMA : AIR;
                    continue;
                }
                id = HOST; state = rk > 0.1 ? MarshintineStates114.S_OBSIDIAN : MarshintineStates114.S_BASALT;
                if (Math.abs(rk) < 0.025) { id = MAGMA; state = 0; }
                else if (MarshintineEmberForge.garnet(roll)) { state = MarshintineEmberForge.S_GARNET_ORE; }
                else if (roll < 4) { id = ROSE; state = 0; }
            }
            out[i] = id;
            if (state != 0) {
                if (meta[0] == null) meta[0] = new byte[4096];
                meta[0][i] = (byte) state;
            }
        }
    }

    /** v0.1.175: the surface of the magma seas of the Root Fire, about -7900 .. -7300. */
    public static int seaLevel(long seed, int wx, int wz) {
        return -7600 + (int) Math.round(fbm2(seed ^ S_SEA, wx, wz, 420, 2) * 300);
    }

    /** The local aquifer water table (Tier I): water fills caves below it. Varies between about -620 and -140. */
    public static int waterTable(long seed, int wx, int wz) {
        return -380 + (int) Math.round(fbm2(seed ^ S_TABLE, wx, wz, 260, 2) * 240);
    }

    /** The magma lake surface in a Tier III cavern, about -2240 .. -1620. */
    public static int lakeLevel(long seed, int wx, int wz) {
        return -1930 + (int) Math.round(fbm2(seed ^ S_AQUA, wx, wz, 300, 2) * 310);
    }

    static double[] lattice(long seed, int bx, int by, int bz, double scale, double yScale) {
        double[] v = new double[125];
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) for (int z = 0; z < 5; z++)
            v[(x * 5 + y) * 5 + z] = noise3(seed, (bx + x * 4) / scale, (by + y * 4) / yScale, (bz + z * 4) / scale);
        return v;
    }

    static double sample(double[] v, int lx, int ly, int lz) {
        int x0 = lx >> 2, y0 = ly >> 2, z0 = lz >> 2;
        double fx = (lx & 3) / 4.0, fy = (ly & 3) / 4.0, fz = (lz & 3) / 4.0;
        double c000 = v[(x0 * 5 + y0) * 5 + z0], c100 = v[((x0 + 1) * 5 + y0) * 5 + z0];
        double c010 = v[(x0 * 5 + y0 + 1) * 5 + z0], c110 = v[((x0 + 1) * 5 + y0 + 1) * 5 + z0];
        double c001 = v[(x0 * 5 + y0) * 5 + z0 + 1], c101 = v[((x0 + 1) * 5 + y0) * 5 + z0 + 1];
        double c011 = v[(x0 * 5 + y0 + 1) * 5 + z0 + 1], c111 = v[((x0 + 1) * 5 + y0 + 1) * 5 + z0 + 1];
        double x00 = c000 + (c100 - c000) * fx, x10 = c010 + (c110 - c010) * fx, x01 = c001 + (c101 - c001) * fx, x11 = c011 + (c111 - c011) * fx;
        double y0v = x00 + (x10 - x00) * fy, y1v = x01 + (x11 - x01) * fy;
        return y0v + (y1v - y0v) * fz;
    }
}
