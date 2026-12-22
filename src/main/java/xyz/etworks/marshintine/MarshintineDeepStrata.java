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
 * Everything is a pure function of the seed and position, so a released section comes back exactly the same.
 */
public final class MarshintineDeepStrata {
    private MarshintineDeepStrata() {}

    public static final int TIER2_Y = -700, TIER3_Y = -1400, VOID_FOG_Y = -1900;
    /** Sections 0 .. TOP_SECTION - 1 are deep strata; TOP_SECTION is the first one generated with the chunk (Y -100). */
    public static final int TOP_SECTION = InfiniteChunkWorld.sectionOf(InfiniteChunkWorld.BASE_MIN_Y);
    static final byte AIR = 0, SLATE = 3, WATER = 6, HOST = 25, MAGMA = 39, COBALT = 83, AMETHYST = 84, ROSE = 7, BEDROCK = (byte) 170;
    static final long S_CAVE_A = 0x44454550_41L, S_CAVE_B = 0x44454550_42L, S_CAVERN = 0x44454550_43L, S_AQUA = 0x44454550_44L,
            S_ROCK = 0x44454550_45L, S_ORE = 0x44454550_46L, S_TABLE = 0x44454550_47L;

    /** Which strata tier a Y lies in: 1, 2 or 3 (0 above the strata). */
    public static int tier(int y) { return y >= InfiniteChunkWorld.BASE_MIN_Y ? 0 : y >= TIER2_Y ? 1 : y >= TIER3_Y ? 2 : 3; }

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
        if (baseY + 15 < InfiniteChunkWorld.FLOOR_Y) return null;   // under the bedrock: never seen
        // Coarse 4x4x4 lattice of the cave fields, interpolated (5 x 5 x 5 samples per section)
        double[] tunA = lattice(seed ^ S_CAVE_A, bx, baseY, bz, 36, 22), tunB = lattice(seed ^ S_CAVE_B, bx, baseY, bz, 36, 22);
        double[] cav = lattice(seed ^ S_CAVERN, bx, baseY, bz, 70, 40), rock = lattice(seed ^ S_ROCK, bx, baseY, bz, 40, 28);
        byte[] meta = null;
        for (int ly = 0; ly < 16; ly++) {
            int y = baseY + ly, t = tier(y);
            if (y < InfiniteChunkWorld.FLOOR_Y) continue;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int wx = bx + lx, wz = bz + lz, i = (ly << 8) | (lx << 4) | lz;
                if (y <= InfiniteChunkWorld.FLOOR_Y + (int) (hash(seed ^ 0x4245L, wx, wz) & 3)) { out[i] = BEDROCK; continue; }
                double a = sample(tunA, lx, ly, lz), b = sample(tunB, lx, ly, lz), cv = sample(cav, lx, ly, lz), rk = sample(rock, lx, ly, lz);
                boolean tunnel = Math.abs(a) < (t == 1 ? 0.075 : 0.055) && Math.abs(b) < (t == 1 ? 0.075 : 0.055);
                boolean cavern = t >= 2 && cv > (t == 3 ? 0.30 : 0.40);
                boolean nearFloor = y <= InfiniteChunkWorld.FLOOR_Y + 6;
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
        if (MarshintineWorldStart.structures(MarshintineTerrainGen.active)) {   // v0.1.69: STRUCTURES: OFF leaves the deep bare
            meta = MarshintineShatteredEcho.fill(seed, cx, cz, baseY, out, meta);   // v0.1.61 the Shattered Echo
            meta = MarshintineDeepSpheres.fill(seed, cx, cz, baseY, out, meta);     // v0.1.63 the Kept Gardens
            meta = MarshintineEmberForge.fill(seed, cx, cz, baseY, out, meta);      // v0.1.76 the Keepers' forges
        }
        return meta;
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
