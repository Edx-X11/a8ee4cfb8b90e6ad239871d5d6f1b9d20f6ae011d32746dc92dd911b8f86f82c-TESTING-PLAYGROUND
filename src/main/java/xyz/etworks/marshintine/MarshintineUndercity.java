package xyz.etworks.marshintine;

/**
 * v0.1.136 "The Nexus II: The Undercity Station". Beneath the Highlands the Marshintine Portal Network built its great
 * stations: halls the size of a small city, thirteen levels deep, that were at once a station on the line to the Nexus,
 * a market, a hotel and a garden, all lit by a false sky and a false sun painted across the vault. Since the war they
 * have stood empty. Their platforms wait for a Nexus Portal Key, which was the traveller's ticket through the gate.
 *
 * <p>Layout, around a centre (sx, sz), 168 blocks across, from Y -95 to Y 11:
 * <ul>
 *   <li><b>The Great Vault</b>: a round atrium 60 blocks across, open through all thirteen levels. Its ceiling is the false
 *       sky (MPN sky panels) with a sun of NeroStone at its heart and a lattice of NeroStone stars, so the gardens on the
 *       floor below get their daylight.</li>
 *   <li><b>The gardens</b> on level 1: lawn, flowers, a ring path, six trees and a round pond under the sun.</li>
 *   <li><b>Billboards</b> of red and violet glow-glass in amber frames face the vault from the galleries: broken now,
 *       panes fallen and leaves creeping over them.</li>
 *   <li><b>Galleries</b> on every level, railed in glass and lit with lanterns, look down into the vault. Stairs climb
 *       the east gallery from odd levels and the west from even ones.</li>
 *   <li><b>Level 1</b> is the platform hall: pillars, and the Nexus line's track across the station.</li>
 *   <li><b>Levels 2 to 5</b> are the market concourse: stalls with counters, and here and there a trader's chest.</li>
 *   <li><b>Levels 6 to 11</b> are the hotel: rooms with a bed, a stool and a lamp.</li>
 *   <li><b>Levels 12 and 13</b> are the MPN's offices: shelves, desks and the stationmaster's chests.</li>
 *   <li><b>The way in</b>: a small brick station house on the surface over a shaft that drops to the top level.</li>
 * </ul>
 * Built with the chunk, a pure function of seed and position; new realms only ({@link #GEN_VERSION}). Written from
 * scratch.
 */
public final class MarshintineUndercity {
    private MarshintineUndercity() {}

    public static final int GEN_VERSION = 166;
    /** v0.1.137 "The City Wakes": the breaker cabinets, the security hall at the platforms, and billboards that wait dark for the power. */
    public static final int WAKE_VERSION = 167;
    public static final int CELL = 2400, F = 84, LEVELS = 13, LH = 8, Y0 = -94, TOP = Y0 + LEVELS * LH, RA = 30;
    static final long S_UC = 0x55434954L;

    // blocks
    static final int AIR = 0, GRASS = 1, DIRT = 2, LOG = 4, LEAVES = 5, WATER = 6, ROSE = 9, PLANKS = 10, CHEST = 14, WOOL = 30,
            BOOKSHELF = 40, STOOL = 61, PAPER_LANTERN = 62, GLASS_PANE = 69, LADDER = 70, LANTERN = 82, HEATHER = 100, HOST = 25;
    static final int RAIL = MarshintineNewBlocks.RAIL, COBWEB = MarshintineNewBlocks.COBWEB;

    // ---- the station's own blocks: Smooth Stone states, with tiles painted in memory ----
    public static final int S_SKY_PANEL = 114, S_BRASS = 115, S_TILE = 116, S_CRADLE = 117, S_DEAD_PORTAL = 118;
    public static final int T_SKY_PANEL = 207, T_BRASS = 208, T_TILE = 209, T_CRADLE = 210, T_DEAD_PORTAL = 211;
    // v0.1.137: the city's machinery
    public static final int S_BREAKER_OFF = 119, S_BREAKER_ON = 120, S_CRADLE_LIT = 121, S_LIVE_PORTAL = 122, S_DEAD_SIGN = 123, S_GATE = 124;
    public static final int T_BREAKER_OFF = 212, T_BREAKER_ON = 213, T_CRADLE_LIT = 214, T_LIVE_PORTAL = 215, T_DEAD_SIGN = 216, T_GATE = 217;
    public static final int SKY_PANEL = 638, BRASS_PLATE = 639, STATION_TILE = 640, VOID_STAR = 641;
    static final int VOID_EYE = 390, VOIDSILVER = 412, GLOAMITE = 413;
    public static final String LOOT_LOCKER = "marshintine:mpn_maintenance_locker";
    public static final String LOOT_MARKET = "marshintine:mpn_market_chest", LOOT_HOTEL = "marshintine:mpn_hotel_chest", LOOT_OFFICE = "marshintine:mpn_office_chest";

    /** The false sky glows softly, like a lantern, so the vault's ceiling reads as a bright sky (the NeroStone sun and stars give the daylight below). */
    public static int lightAs(int meta) { return meta == S_SKY_PANEL || meta == S_BREAKER_ON || meta == S_CRADLE_LIT || meta == S_LIVE_PORTAL ? LANTERN : 0; }
    public static boolean isState(int meta) { return meta >= S_SKY_PANEL && meta <= S_GATE; }
    public static int[] cubeTile(int meta, int dir) {
        return switch (meta) {
            case S_SKY_PANEL -> MarshintineAtlasExt.tile(T_SKY_PANEL);
            case S_BRASS -> MarshintineAtlasExt.tile(T_BRASS);
            case S_TILE -> MarshintineAtlasExt.tile(T_TILE);
            case S_CRADLE -> MarshintineAtlasExt.tile(T_CRADLE);
            case S_DEAD_PORTAL -> MarshintineAtlasExt.tile(T_DEAD_PORTAL);
            case S_BREAKER_OFF -> MarshintineAtlasExt.tile(dir <= 1 ? T_BRASS : T_BREAKER_OFF);
            case S_BREAKER_ON -> MarshintineAtlasExt.tile(dir <= 1 ? T_BRASS : T_BREAKER_ON);
            case S_CRADLE_LIT -> MarshintineAtlasExt.tile(T_CRADLE_LIT);
            case S_LIVE_PORTAL -> MarshintineAtlasExt.tile(T_LIVE_PORTAL);
            case S_DEAD_SIGN -> MarshintineAtlasExt.tile(T_DEAD_SIGN);
            case S_GATE -> MarshintineAtlasExt.tile(T_GATE);
            default -> null;
        };
    }
    /** The Void Star (v0.1.136): four gloamite shards round a Void Eye, voidsilver at the corners. */
    public static int[] recipe(int[] g, int h, int w) {
        if (g == null || h != 3 || w != 3 || g.length != 9) return null;
        int[] want = {VOIDSILVER, GLOAMITE, VOIDSILVER, GLOAMITE, VOID_EYE, GLOAMITE, VOIDSILVER, GLOAMITE, VOIDSILVER};
        for (int i = 0; i < 9; i++) if (g[i] != want[i]) return null;
        return new int[]{VOID_STAR, 1};
    }
    /** The Void Star's icon: a small black star with violet light bleeding from its points. */
    public static int[] starIcon16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            double star = 2.6 + 4.2 * Math.pow(Math.max(0, Math.cos(a * 2.5 * 2) * 0.5 + 0.5), 3);
            if (r < star) t[y * 16 + x] = r < 2.2 ? 0xFF0C0814 : r < star - 1 ? 0xFF2A1A44 : 0xFFA078F8;
            else if (r < star + 1.2) t[y * 16 + x] = 0x80A078F8;
        }
        return t;
    }
    public static int dropFor(int meta) { return meta == S_SKY_PANEL ? SKY_PANEL : meta == S_BRASS ? BRASS_PLATE : meta == S_TILE ? STATION_TILE : 0; }

    static int g(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int shade(int base, int gr, int spread) {
        int r = (base >> 16) & 255, gg = (base >> 8) & 255, b = base & 255, d = (gr - 16) * spread / 16;
        return 0xFF000000 | (Math.max(0, Math.min(255, r + d)) << 16) | (Math.max(0, Math.min(255, gg + d)) << 8) | Math.max(0, Math.min(255, b + d));
    }
    /** The false sky: soft blue, paler towards the bottom, with wisps of painted cloud. */
    static int[] skyPanel16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int base = y < 8 ? 0x6FA8E8 : 0x84B8EE;
            boolean wisp = (y == 5 && x >= 3 && x <= 9) || (y == 6 && x >= 5 && x <= 12) || (y == 12 && x >= 9 && x <= 14) || (y == 13 && x >= 1 && x <= 4);
            t[y * 16 + x] = wisp ? shade(0xE8F2FC, g(x, y, 61), 3) : shade(base, g(x, y, 62), 4);
        }
        return t;
    }
    /** Brass plate: warm metal with a riveted border and a polished streak. */
    static int[] brass16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
            boolean rivet = (x == 2 || x == 13) && (y == 2 || y == 13);
            int c = edge ? 0xFF8A5A22 : rivet ? 0xFFF8E098 : shade(0xC8923C, g(x, y, 63), 6);
            if (!edge && !rivet && x + y >= 8 && x + y <= 10) c = 0xFFE8B860;
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** Station floor tile: cream and teal, in a diagonal check. */
    static int[] tile16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean teal = ((x / 4) + (y / 4)) % 2 == 0;
            boolean grout = x % 4 == 0 || y % 4 == 0;
            t[y * 16 + x] = grout ? 0xFF6E6A60 : shade(teal ? 0x3E8C88 : 0xE6DCC2, g(x, y, 64), 3);
        }
        return t;
    }
    /** The empty Starcradle: a brass cup with a dark, star-shaped hollow in it, waiting. */
    static int[] cradle16() {
        int[] t = brass16();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            double star = 3.2 + 2.2 * Math.max(0, Math.cos(a * 5));
            if (r < star) t[y * 16 + x] = r < 2 ? 0xFF1A1028 : 0xFF2C1E3E;
        }
        return t;
    }
    /** A dead portal: dark violet glass with a faint, frozen swirl. */
    static int[] deadPortal16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            boolean swirl = Math.abs(Math.sin(a * 2 + r * 0.7)) < 0.18;
            t[y * 16 + x] = swirl ? shade(0x3A2A5C, g(x, y, 65), 3) : shade(0x161024, g(x, y, 66), 3);
        }
        return t;
    }
    /** A breaker: a brass panel with a big lever and a lamp, dark (thrown down) or lit green (thrown up). */
    static int[] breaker16(boolean on) {
        int[] t = brass16();
        for (int y = 3; y <= 13; y++) for (int x = 4; x <= 11; x++) t[y * 16 + x] = (x == 4 || x == 11 || y == 3 || y == 13) ? 0xFF5A3A16 : 0xFF2A2420;
        for (int i = 0; i < 6; i++) { int y = on ? 5 + i : 6 + i, x = 7; t[y * 16 + x] = 0xFFD8D0C0; t[y * 16 + x + 1] = 0xFFB0A898; }
        int ky = on ? 5 : 11;
        for (int x = 6; x <= 9; x++) t[ky * 16 + x] = 0xFF9A1A1A;
        int lamp = on ? 0xFF7CFF8A : 0xFF2E3A30;
        t[1 * 16 + 7] = lamp; t[1 * 16 + 8] = lamp; t[2 * 16 + 7] = lamp; t[2 * 16 + 8] = lamp;
        return t;
    }
    /** The Starcradle with a Void Star set in it: violet light pouring out of the star-shaped hollow. */
    static int[] cradleLit16() {
        int[] t = brass16();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            double star = 3.2 + 2.2 * Math.max(0, Math.cos(a * 5));
            if (r < star) t[y * 16 + x] = r < 1.6 ? 0xFFFFF4FF : r < 3 ? 0xFFD8B8FF : 0xFFA078F8;
            else if (r < star + 1.3) t[y * 16 + x] = shade(0xE8C070, g(x, y, 67), 3);
        }
        return t;
    }
    /** A live portal: the swirl turning again, violet into teal, bright at the heart. */
    static int[] livePortal16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            double sw = Math.abs(Math.sin(a * 2 + r * 0.7));
            int c = sw < 0.22 ? 0x9CF0E8 : sw < 0.5 ? 0x8A5CE8 : 0x4A2A9C;
            if (r < 2.2) c = 0xF0E8FF;
            t[y * 16 + x] = shade(c, g(x, y, 68), 3);
        }
        return t;
    }
    /** A dead billboard pane: dark smoked glass, with the ghost of a painted letter. */
    static int[] deadSign16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean ghost = (y >= 4 && y <= 11 && (x == 4 || x == 11)) || (y == 7 && x > 4 && x < 11) || (y == 4 && x > 4 && x < 11);
            t[y * 16 + x] = ghost ? shade(0x3A2630, g(x, y, 69), 2) : shade(0x1C1820, g(x, y, 70), 3);
        }
        return t;
    }
    /** A ticket gate: brass bars across the lane, with the Network's mark at the middle. */
    static int[] gate16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean bar = x % 4 == 1 || x % 4 == 2, rail = y == 1 || y == 14 || y == 7 || y == 8;
            t[y * 16 + x] = rail ? 0xFF8A5A22 : bar ? shade(0xD8A04A, g(x, y, 71), 5) : 0xFF2A2018;
            if (Math.hypot(x - 7.5, y - 7.5) < 2.2) t[y * 16 + x] = 0xFFF0C868;
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_BREAKER_OFF, breaker16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_BREAKER_ON, breaker16(true));
        MarshintinePumpkins.put(sheet, w, cell, T_CRADLE_LIT, cradleLit16());
        MarshintinePumpkins.put(sheet, w, cell, T_LIVE_PORTAL, livePortal16());
        MarshintinePumpkins.put(sheet, w, cell, T_DEAD_SIGN, deadSign16());
        MarshintinePumpkins.put(sheet, w, cell, T_GATE, gate16());
        MarshintinePumpkins.put(sheet, w, cell, T_CRADLE, cradle16());
        MarshintinePumpkins.put(sheet, w, cell, T_DEAD_PORTAL, deadPortal16());
        MarshintinePumpkins.put(sheet, w, cell, T_SKY_PANEL, skyPanel16());
        MarshintinePumpkins.put(sheet, w, cell, T_BRASS, brass16());
        MarshintinePumpkins.put(sheet, w, cell, T_TILE, tile16());
    }
    /** Item icons: the face of each block. */
    public static int[] icon16(int id) { return id == SKY_PANEL ? skyPanel16() : id == BRASS_PLATE ? brass16() : id == STATION_TILE ? tile16() : null; }

    // ---- where the stations are ----
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0 && MarshintineWorldStart.structures(s); }

    public record Station(int x, int z) {}

    /** The station of a cell, if it has one (one cell in two, never within 400 blocks of the world's middle). */
    public static Station of(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, S_UC);
        if (Math.floorMod(h, 2) != 0) return null;
        int x = gx * CELL + F + 40 + (int) Math.floorMod(h >>> 8, CELL - 2 * F - 80), z = gz * CELL + F + 40 + (int) Math.floorMod(h >>> 24, CELL - 2 * F - 80);
        if (Math.hypot(x, z) < 400) return null;
        return new Station(x, z);
    }

    /** The station whose footprint holds (x, z), or null. */
    public static Station at(long seed, int x, int z) {
        Station s = of(seed, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        if (s == null) return null;
        return Math.abs(x - s.x()) <= F + 10 && Math.abs(z - s.z()) <= F + 10 ? s : null;
    }

    /** Inside the station's halls (for titles, the Compendium and keeping the dark out of the vault). */
    public static Station inside(long seed, double x, double y, double z) {
        if (!on(MarshintineTerrainGen.active)) return null;
        Station s = at(seed, (int) Math.floor(x), (int) Math.floor(z));
        if (s == null) return null;
        return Math.abs(x - s.x()) < F && Math.abs(z - s.z()) < F && y > Y0 - 1 && y < TOP ? s : null;
    }
    /** In the Great Vault itself. */
    public static boolean inVault(Station s, double x, double z) { return s != null && Math.hypot(x - s.x() - 0.5, z - s.z() - 0.5) < RA; }

    /**
     * The air in a station, for the fog: soft sky-blue in the Great Vault (lit by the false sun, so it follows the day like
     * NeroStone does), a dim warm haze in the halls. {r, g, b, scale}: scale stretches the fog so the false sky, a hundred
     * blocks overhead, can be seen.
     */
    public static float[] fog(Station s, double x, double z, float day) { return fog(s, x, z, day, false); }
    /** v0.1.137: once the city wakes, the vault stays bright through the night and the halls take on a warm glow. */
    public static float[] fog(Station s, double x, double z, float day, boolean powered) { return fog(s, x, TOP, z, day, powered); }
    /**
     * v0.1.137: with the eye's height. In the lower half of the vault a blue haze closes in (its end some 85 blocks off at
     * the garden floor), so the false sky a hundred blocks up fades into distance like a real one and the far galleries
     * soften; from the middle level up the air clears again (2.6 times the usual reach).
     */
    public static float[] fog(Station s, double x, double y, double z, float day, boolean powered) {
        float d = Math.max(powered ? 0.8f : 0.35f, day);
        if (inVault(s, x, z)) {
            // low in the vault the haze is a dim, smoky blue-grey, so the far halls at the garden's edge sink into murk
            // instead of shining like open sky; it brightens to the false sky's blue as the air clears higher up
            float t = vaultHazeLift(y);
            return new float[]{(0.24f + 0.28f * t) * d, (0.28f + 0.38f * t) * d, (0.36f + 0.50f * t) * d, vaultFogScale(y, MarshintineRenderTuning.renderDistance)};
        }
        return powered ? new float[]{0.24f, 0.19f, 0.14f, 1.9f} : new float[]{0.10f, 0.09f, 0.08f, 1.4f};
    }

    /** The vault's fog reach as a multiple of the usual one: about 85 blocks at the floor, rising smoothly to 2.6 times by the middle level. */
    /** 0 at the vault floor, 1 from the middle level up (smoothstep). */
    public static float vaultHazeLift(double y) {
        double t = Math.max(0, Math.min(1, (y - Y0) / (LEVELS * LH * 0.5)));
        return (float) (t * t * (3 - 2 * t));
    }
    public static float vaultFogScale(double y, int renderDistance) {
        float usual = Math.max(1, renderDistance) * 15.5f;
        float low = Math.min(2.6f, 85f / usual);
        double t = Math.max(0, Math.min(1, (y - Y0) / (LEVELS * LH * 0.5)));
        t = t * t * (3 - 2 * t);
        return (float) (low + (2.6f - low) * t);
    }

    public static String[] title(long seed, double x, double y, double z) {
        Station s = inside(seed, x, y, z);
        if (s == null) return null;
        int level = Math.max(1, Math.min(LEVELS, (int) Math.floor((y - Y0) / LH) + 1));
        String what = level == 1 ? "The platforms" : level <= 5 ? "The market concourse" : level <= 11 ? "The station hotel" : "The Network's offices";
        return new String[]{"undercity", "The Undercity Station", what + " (level " + level + " of 13)"};
    }

    // ---- building ----
    /** What a level holds. */
    public enum Kind { PLATFORMS, MARKET, HOTEL, OFFICES }
    public static Kind kind(int level) { return level == 0 ? Kind.PLATFORMS : level <= 4 ? Kind.MARKET : level <= 10 ? Kind.HOTEL : Kind.OFFICES; }

    static final int[] TREES = new int[12];   // six trees on a ring: dx, dz pairs
    static { for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3 + 0.3; TREES[i * 2] = (int) Math.round(Math.cos(a) * 17); TREES[i * 2 + 1] = (int) Math.round(Math.sin(a) * 17); } }

    /** Is (dx, y, dz) part of a stair run? Odd-numbered levels (0, 2, ...) climb the east gallery, the others the west. */
    static int stairStep(int dx, int dz, int k) {
        boolean east = k % 2 == 0;
        int ax = east ? dx : -dx - 1;
        if (ax < RA + 1 || ax > RA + 3 || dz < 0 || dz > 7) return -1;
        return dz;   // the step's height above the level's floor, less one
    }

    /** The block at (x, y, z) relative to a station, as {id, meta}, or null to leave the ground as it is. */
    public static int[] block(long seed, Station st, int x, int y, int z) { return block(seed, st, x, y, z, false); }
    /** With wakes (realms of {@link #WAKE_VERSION} and later): the breaker cabinets, the security hall and dark billboards. */
    public static int[] block(long seed, Station st, int x, int y, int z, boolean wakes) {
        int dx = x - st.x(), dz = z - st.z();
        if (Math.abs(dx) > F || Math.abs(dz) > F || y < Y0 - 1 || y > TOP + 1) return null;
        // the way in: the shaft from the station house comes down through the roof into the top level's north-east room
        if (shaftBox(dx, dz) && y > TOP - LH) return shaftBlock(dx, dz, y);
        if (y == Y0 - 1 || y == TOP + 1 || Math.abs(dx) == F || Math.abs(dz) == F) return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
        double r = Math.hypot(dx + 0.5, dz + 0.5);
        int k = Math.floorDiv(y - Y0, LH), ly = Math.floorMod(y - Y0, LH);
        long h = MarshintineOldKeeps.hash(seed, x, z, S_UC ^ (k * 131L + 7));
        if (r < RA) return vault(seed, dx, y, dz, r, h, k, ly);
        if (y == TOP) return new int[]{HOST, S_BRASS};   // the vault's roof beyond the sky: brass
        if (wakes) { int[] bc = breakerCabinet(dx, dz, k, ly); if (bc != null) return bc; }
        // stairs and the holes above them
        if (k >= 1 && ly == 0 && stairStep(dx, dz, k - 1) >= 0 && stairStep(dx, dz, k - 1) <= 6) return new int[]{AIR, 0};
        int st0 = k < LEVELS - 1 ? stairStep(dx, dz, k) : -1;
        if (st0 >= 0 && ly >= 1) return ly == st0 + 1 ? new int[]{HOST, S_TILE} : ly <= st0 ? new int[]{HOST, MarshintineStates114.S_DARK_BRICKS} : new int[]{AIR, 0};
        Kind kind = kind(k);
        if (r < RA + 5) {   // the gallery
            if (ly == 0) return new int[]{HOST, S_TILE};
            int seg = (int) Math.floor((Math.atan2(dz + 0.5, dx + 0.5) + Math.PI) / (Math.PI * 2) * 96);
            if (r < RA + 1) {
                if (ly == 1) return seg % 8 == 0 ? new int[]{LANTERN, 0} : (Math.floorMod(h, 23) == 0 ? new int[]{AIR, 0} : new int[]{GLASS_PANE, 0});   // a pane or two has fallen
                return new int[]{AIR, 0};
            }
            if (r >= RA + 4 && seg % 6 == 0) return new int[]{HOST, S_BRASS};   // brass pillars round the outer edge
            if (r >= RA + 4) { int[] bb = billboard(seg, k, ly, h); if (bb != null) return wakes && bb[0] == HOST && (bb[1] == MarshintineHollowCathedral.S_RED || bb[1] == MarshintineHollowCathedral.S_VIOLET) ? new int[]{HOST, S_DEAD_SIGN} : bb; }
            return new int[]{AIR, 0};
        }
        if (kind == Kind.PLATFORMS) { if (wakes) { int[] sec = security(dx, dz, ly); if (sec != null) return sec; } return platforms(x, y, z, dx, dz, ly, h); }
        return rooms(seed, st, x, y, z, dx, dz, k, ly, kind, h);
    }

    /**
     * The great glowing billboards round the vault, facing the gardens: amber frames round panels of red and violet
     * glow-glass. Broken now: panes gone, leaves growing over their feet. (v0.1.137 will set some of them flickering.)
     */
    static int[] billboard(int seg, int k, int ly, long h) {
        int b = Math.floorMod(seg + k * 7, 24);
        if (k > 9 || b < 1 || b > 5 || ly < 3 || ly > 6) return null;
        int board = Math.floorMod(seg / 24 + k, 2);
        if (Math.floorMod(h >>> 9, 5) == 0) return new int[]{AIR, 0};                         // a fallen pane
        if (ly == 3 && Math.floorMod(h >>> 13, 3) == 0) return new int[]{LEAVES, 0};           // overgrown from below
        if (ly == 3 || ly == 6 || b == 1 || b == 5) return new int[]{HOST, MarshintineHollowCathedral.S_AMBER};
        return new int[]{HOST, board == 0 ? MarshintineHollowCathedral.S_RED : MarshintineHollowCathedral.S_VIOLET};
    }

    // ---- v0.1.137: the breakers and the security hall ----
    /** The three breakers, due east of the sun on levels 3, 8 and 12 (k = 2, 7, 11), in the order the morning trains ran. */
    public static final int[] BREAKER_K = {2, 7, 11};
    public static final String[] BREAKER_NAMES = {"market", "hotel", "offices"};
    public static final int BREAKER_DX = RA + 4, BREAKER_DZ = -1, BREAKER_LY = 2;
    /** Which breaker (0..2) a level holds, or -1. */
    public static int breakerIndex(int k) { for (int i = 0; i < 3; i++) if (BREAKER_K[i] == k) return i; return -1; }
    /** The world position of breaker i of a station. */
    public static int[] breakerPos(Station st, int i) { return new int[]{st.x() + BREAKER_DX, Y0 + BREAKER_K[i] * LH + BREAKER_LY, st.z() + BREAKER_DZ}; }
    /** A brass cabinet on the gallery's outer edge, with the breaker in its face and an amber lamp above. */
    static int[] breakerCabinet(int dx, int dz, int k, int ly) {
        if (breakerIndex(k) < 0 || dx != BREAKER_DX || dz < BREAKER_DZ - 1 || dz > BREAKER_DZ + 1 || ly < 1 || ly > 4) return null;
        if (ly == 4) return dz == BREAKER_DZ ? new int[]{HOST, MarshintineHollowCathedral.S_AMBER} : new int[]{HOST, S_BRASS};
        if (dz == BREAKER_DZ && ly == BREAKER_LY) return new int[]{HOST, S_BREAKER_OFF};
        return new int[]{HOST, S_BRASS};
    }

    /** The security line across the platform hall, between the concourse (south) and the platforms (north). */
    public static final int SECURITY_Z = -47;
    /** Is dx the middle of a ticket lane (one every fourteen blocks, twelve in all)? */
    public static boolean gateLane(int dx) { return Math.floorMod(dx + F, 14) == 7; }
    /**
     * Airport security, as the Network built it: a wall of glass on brass across the hall, broken by twelve lanes. Each
     * lane has railed queues on both sides, a scanner arch of brass with an amber lamp in its lintel, and a ticket gate
     * of brass bars that opens for a Nexus Portal Key.
     */
    static int[] security(int dx, int dz, int ly) {
        if (dz < SECURITY_Z - 3 || dz > SECURITY_Z + 3 || ly == 0 || ly > 5 || Math.abs(dx) >= F) return null;
        int a = Math.floorMod(dx + F, 14);
        if (dz == SECURITY_Z) {
            if (a == 7) return ly <= 2 ? new int[]{HOST, S_GATE} : ly == 4 ? new int[]{HOST, MarshintineHollowCathedral.S_AMBER} : ly == 5 ? new int[]{HOST, S_BRASS} : new int[]{AIR, 0};   // the gate, the scanner's lamp
            if (a == 6 || a == 8) return ly <= 5 ? new int[]{HOST, S_BRASS} : new int[]{AIR, 0};   // the scanner arch's legs
            if (ly == 1) return new int[]{HOST, S_BRASS};
            return ly <= 3 ? new int[]{GLASS_PANE, 0} : new int[]{AIR, 0};
        }
        if ((a == 5 || a == 9) && ly == 1) return new int[]{GLASS_PANE, 0};   // the queue rails
        if (a == 0 && ly == 1 && dz == SECURITY_Z + 2) return new int[]{LANTERN, 0};
        return new int[]{AIR, 0};
    }

    /** The sky bridges that cross the vault: east to west on level 5, north to south on level 10. */
    public static final int BRIDGE_A = 4, BRIDGE_B = 9;
    static int[] vault(long seed, int dx, int y, int dz, double r, long h, int k, int ly) {
        if (k == BRIDGE_A || k == BRIDGE_B) {
            int across = k == BRIDGE_A ? dz : dx;
            if (Math.abs(across) <= 1 && ly == 0) return new int[]{HOST, S_TILE};
            if (Math.abs(across) == 2 && ly == 0) return new int[]{HOST, S_BRASS};
            if (Math.abs(across) == 2 && ly == 1) return Math.floorMod(dx + dz, 9) == 0 ? new int[]{LANTERN, 0} : new int[]{GLASS_PANE, 0};
            if (Math.abs(across) == 2 && ly == 0) return new int[]{HOST, S_BRASS};
        }
        // greenery trailing down from the galleries' edges
        if (r >= RA - 1.2 && y > Y0 + 3 && y < TOP - 2 && ly <= 3 && Math.floorMod(MarshintineOldKeeps.hash(seed, dx, dz, S_UC ^ 0x7E), 7) == 0 && ly <= (int) Math.floorMod(MarshintineOldKeeps.hash(seed, dx, dz + k, S_UC ^ 0x7F), 5)) return new int[]{LEAVES, 0};
        // the Starcradle: an empty brass pedestal in the middle of the pond, under the false sun (v0.1.137 wakes it)
        if (dx == 0 && dz == 0 && y >= Y0 && y <= Y0 + 2) return new int[]{HOST, S_BRASS};
        if (dx == 0 && dz == 0 && y == Y0 + 3) return new int[]{HOST, S_CRADLE};
        if (y == TOP) {   // the false sky
            if (r < 5) return new int[]{HOST, MarshintineNeroStone.S_NEROSTONE};   // the sun
            if (Math.floorMod(dx, 4) == 0 && Math.floorMod(dz, 4) == 0) return new int[]{HOST, MarshintineNeroStone.S_NEROSTONE};   // stars of daylight, so the whole garden is lit
            return new int[]{HOST, S_SKY_PANEL};
        }
        if (y == Y0) {
            if (r < 6) return new int[]{WATER, 0};
            if (r >= 9 && r < 10.6) return new int[]{HOST, S_TILE};
            return new int[]{GRASS, 0};
        }
        if (y == Y0 - 1 && r < 6) return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
        if (y > Y0 && y <= Y0 + 9) {   // trees and flowers
            for (int i = 0; i < 6; i++) {
                int tx = TREES[i * 2], tz = TREES[i * 2 + 1];
                int ddx = dx - tx, ddz = dz - tz;
                if (ddx == 0 && ddz == 0 && y <= Y0 + 5) return new int[]{LOG, 0};
                double dd = Math.sqrt(ddx * ddx + ddz * ddz + Math.pow(y - (Y0 + 6), 2) * 1.6);
                if (y >= Y0 + 4 && dd < 2.9) return new int[]{LEAVES, 0};
            }
            if (y == Y0 + 1 && r > 10.6 && r < RA - 2) {
                int f = (int) Math.floorMod(h >>> 5, 12);
                if (f == 0) return new int[]{ROSE, 0};
                if (f == 1) return new int[]{HEATHER, 0};
            }
        }
        return new int[]{AIR, 0};
    }

    /** The Nexus line: the track's middle row, the two platforms either side, and the wall of portal arches behind the far one. */
    public static final int TRACK_Z = -60, ARCH_Z = -67;
    static int[] platforms(int x, int y, int z, int dx, int dz, int ly, long h) {
        boolean track = dz >= TRACK_Z - 2 && dz <= TRACK_Z + 2;
        if (dz < ARCH_Z) return maintenance(x, y, z, dx, dz, ly, h);   // behind the arches: the maintenance tunnels
        if (dz == ARCH_Z) return archWall(dx, ly);
        if (ly == 0) {
            if (track) return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
            if (dz == TRACK_Z + 3 || dz == TRACK_Z - 3) return new int[]{HOST, S_BRASS};   // the platform edges, brass
            return new int[]{HOST, S_TILE};
        }
        if (track) return ly == 1 && dz == TRACK_Z ? new int[]{RAIL, 0} : new int[]{AIR, 0};
        if ((dz == TRACK_Z + 3 || dz == TRACK_Z - 3) && ly == 1 && Math.floorMod(dx, 12) == 0) return new int[]{LANTERN, 0};   // lamps along the platform edges
        if (dz == TRACK_Z + 6 && ly == 1 && Math.floorMod(dx, 7) == 3 && Math.floorMod(dx, 21) != 3) return new int[]{STOOL, 0};   // benches where the travellers waited
        if (dz == TRACK_Z + 6 && Math.floorMod(dx, 21) == 3 && ly <= 3) return ly == 3 ? new int[]{LANTERN, 0} : new int[]{HOST, S_BRASS};   // lamp posts
        if (dz <= TRACK_Z + 8 && dz >= ARCH_Z) return new int[]{AIR, 0};   // keep the platforms clear of the hall's pillars
        if (Math.floorMod(dx + F, 14) == 0 && Math.floorMod(dz + F, 14) == 0) return new int[]{HOST, S_BRASS};   // the hall's pillars
        if (ly == LH - 1 && Math.floorMod(dx + F, 14) == 7 && Math.floorMod(dz + F, 14) == 7) return new int[]{LANTERN, 0};
        return new int[]{AIR, 0};
    }

    /**
     * The wall behind the far platform: an arch every fourteen blocks, five wide and six high, framed in brass, with an
     * amber keystone. Inside each arch a dead portal to the Nexus: dark glass that no longer goes anywhere.
     */
    static int[] archWall(int dx, int ly) {
        int a = Math.floorMod(dx + F, 14);
        if (ly == 0) return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
        if (a == 12 && ly <= 2 && Math.floorMod(dx + F, 42) == 40) return new int[]{AIR, 0};   // a staff door through to the maintenance tunnels
        if ((a == 11 || a == 13) && ly <= 3 && Math.floorMod(dx + F, 42) >= 39 && Math.floorMod(dx + F, 42) <= 41) return new int[]{HOST, S_BRASS};
        if (a == 12 && ly == 3 && Math.floorMod(dx + F, 42) == 40) return new int[]{HOST, S_BRASS};
        boolean inArch = a >= 4 && a <= 8 && ly <= 6, frame = a == 4 || a == 8 || ly == 6;
        if (inArch && ly == 6 && a == 6) return new int[]{HOST, MarshintineHollowCathedral.S_AMBER};   // the keystone
        if (inArch && frame) return new int[]{HOST, S_BRASS};
        if (inArch) return new int[]{HOST, S_DEAD_PORTAL};
        return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
    }

    /**
     * The maintenance tunnels behind the arch wall: a long low service way of bare brick, brass pipes along the ceiling,
     * a dim lamp here and there, and the engineers' lockers along the back wall. Now and then a locker still holds a
     * spare Void Star, the one thing that can wake the city.
     */
    static int[] maintenance(int x, int y, int z, int dx, int dz, int ly, long h) {
        if (ly == 0 || ly >= 5) return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};          // floor and a low ceiling
        if (ly == 4 && (dz == ARCH_Z - 2 || dz == ARCH_Z - 5)) return new int[]{HOST, S_BRASS};     // two runs of brass pipe
        if (dz == -F + 1) {                                                                          // the locker bank on the back wall
            int slot = Math.floorMod(dx + F, 5);
            if (ly == 1 && slot == 2) { chest(x, y, z, LOOT_LOCKER); return new int[]{CHEST, 0}; }
            return ly <= 3 ? new int[]{HOST, S_BRASS} : new int[]{AIR, 0};
        }
        if (ly == 3 && dz == ARCH_Z - 8 && Math.floorMod(dx + F, 16) == 8) return new int[]{LANTERN, 0};
        if (ly == 3 && Math.floorMod(h >>> 17, 29) == 0) return new int[]{COBWEB, 0};
        return new int[]{AIR, 0};
    }

    static int[] rooms(long seed, Station st, int x, int y, int z, int dx, int dz, int k, int ly, Kind kind, long h) {
        int gx = Math.floorMod(dx + F, 14), gz = Math.floorMod(dz + F, 14);
        int floorId = kind == Kind.MARKET ? S_TILE : -1;
        if (ly == 0) return floorId >= 0 ? new int[]{HOST, floorId} : new int[]{PLANKS, 0};
        boolean corridor = gx < 3 || gz < 3;
        if (corridor) {
            if (ly == LH - 1 && gx == 1 && gz == 1) return new int[]{LANTERN, 0};
            return new int[]{AIR, 0};
        }
        boolean wall = gx == 3 || gx == 13 || gz == 3 || gz == 13;
        if (wall) {
            if (gx == 3 && (gz == 7 || gz == 8) && ly <= 2) return new int[]{AIR, 0};   // the door
            if (kind == Kind.MARKET && gx == 3 && gz > 4 && gz < 12 && ly <= 3) return new int[]{AIR, 0};   // stalls are open to the concourse
            if ((gz == 3 || gz == 13) && gx > 5 && gx < 11 && ly == 2 && kind == Kind.HOTEL) return new int[]{GLASS_PANE, 0};   // hotel windows on the inner walls
            return kind == Kind.HOTEL ? new int[]{PLANKS, 0} : new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
        }
        long rh = MarshintineOldKeeps.hash(seed, x - gx, z - gz, S_UC ^ (k * 977L + 3));   // one roll per room
        if (ly == LH - 1 && gx == 4 && gz == 4 && Math.floorMod(rh, 4) == 0) return new int[]{COBWEB, 0};
        if (ly == LH - 1 && gx == 8 && gz == 8) return new int[]{LANTERN, 0};
        if (ly == 1) switch (kind) {
            case MARKET -> {
                if (gx == 5 && gz >= 5 && gz <= 11) return new int[]{PLANKS, 0};   // the counter
                if (gx == 11 && gz == 11 && Math.floorMod(rh >>> 4, 5) == 0) { chest(x, y, z, LOOT_MARKET); return new int[]{CHEST, 0}; }
                if (gx == 11 && gz == 5 && Math.floorMod(rh >>> 7, 2) == 0) return new int[]{PAPER_LANTERN, 0};
            }
            case HOTEL -> {
                if (gz == 11 && (gx == 10 || gx == 11)) return new int[]{WOOL, 0};   // the bed
                if (gx == 6 && gz == 6) return new int[]{STOOL, 0};
                if (gx == 11 && gz == 9) return new int[]{PAPER_LANTERN, 0};
                if (gx == 5 && gz == 11 && Math.floorMod(rh >>> 4, 5) == 0) { chest(x, y, z, LOOT_HOTEL); return new int[]{CHEST, 0}; }
            }
            case OFFICES -> {
                if (gz == 8 && gx >= 6 && gx <= 9) return new int[]{PLANKS, 0};   // the desk
                if (gx == 9 && gz == 10 && Math.floorMod(rh >>> 4, 4) == 0) { chest(x, y, z, LOOT_OFFICE); return new int[]{CHEST, 0}; }
            }
            default -> { }
        }
        if (kind == Kind.OFFICES && gx == 12 && ly <= 3) return new int[]{BOOKSHELF, 0};   // shelves along the back wall
        return new int[]{AIR, 0};
    }

    static void chest(int x, int y, int z, String table) { MarshintineLootEngine.registerLootChest(x, y, z, table); }

    // ---- the way in ----
    static boolean inShaft(int dx, int dz) { return dx >= F - 9 && dx <= F - 3 && dz >= -F + 3 && dz <= -F + 9; }
    static boolean shaftCore(int dx, int dz) { return dx >= F - 7 && dx <= F - 5 && dz >= -F + 5 && dz <= -F + 7; }
    /** The shaft and its brick lining (5 x 5). */
    static boolean shaftBox(int dx, int dz) { return dx >= F - 8 && dx <= F - 4 && dz >= -F + 4 && dz <= -F + 8; }
    static int[] shaftBlock(int dx, int dz, int y) {
        int ly = Math.floorMod(y - Y0, LH);
        if (y < TOP && ly == 0) return new int[]{HOST, S_TILE};   // the top level's floor
        if (shaftCore(dx, dz)) return dx == F - 6 && dz == -F + 5 ? new int[]{LADDER, 0} : new int[]{AIR, 0};
        if (y < TOP && dx == F - 8 && dz == -F + 6 && ly <= 2) return new int[]{AIR, 0};   // the way out into the room, west
        return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
    }

    /** Writes the station's share of a chunk (the halls, the shaft up through the ground, and the station house on top). */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s, int[] surface) {
        if (!on(s)) return;
        int bx = c.cx * 16, bz = c.cz * 16;
        Station st = null;
        for (int[] p : new int[][]{{bx + 8, bz + 8}, {bx, bz}, {bx + 15, bz + 15}, {bx + 15, bz}, {bx, bz + 15}}) { st = at(seed, p[0], p[1]); if (st != null) break; }
        if (st == null) return;
        boolean wakes = s.genVersion >= WAKE_VERSION;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz, dx = x - st.x(), dz = z - st.z();
            if (Math.abs(dx) > F || Math.abs(dz) > F) continue;
            for (int y = Y0 - 1; y <= TOP + 1; y++) {
                int[] b = block(seed, st, x, y, z, wakes);
                if (b == null) continue;
                c.set(lx, y, lz, b[0]); c.setMeta(lx, y, lz, b[1]);
            }
            if (inShaft(dx, dz)) {   // up through the ground to the station house
                int top = surface == null ? 64 : surface[lx * 16 + lz];
                int base = Math.max(top, InfiniteChunkWorld.SEA_LEVEL);   // over water the house stands on a brick pier
                for (int y = TOP + 1; y <= base + 5; y++) {
                    int[] b = houseBlock(dx, dz, y, top, base);
                    if (b == null) continue;
                    c.set(lx, y, lz, b[0]); c.setMeta(lx, y, lz, b[1]);
                }
            }
        }
    }

    /** The shaft through the ground, and on the surface a small brick station house with a brass roof. */
    static int[] houseBlock(int dx, int dz, int y, int ground) { return houseBlock(dx, dz, y, ground, ground); }
    static int[] houseBlock(int dx, int dz, int y, int ground, int base) {
        boolean core = shaftCore(dx, dz), ring = dx == F - 8 || dx == F - 4 || dz == -F + 4 || dz == -F + 8;
        boolean outer = dx == F - 9 || dx == F - 3 || dz == -F + 3 || dz == -F + 9;
        if (y <= ground) {
            if (core) return dx == F - 6 && dz == -F + 5 ? new int[]{LADDER, 0} : new int[]{AIR, 0};
            if (ring) return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
            return y == ground ? new int[]{HOST, S_TILE} : null;
        }
        if (y <= base) {   // the pier through the water
            if (core) return dx == F - 6 && dz == -F + 5 ? new int[]{LADDER, 0} : new int[]{AIR, 0};
            return y == base && !ring ? new int[]{HOST, S_TILE} : new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
        }
        int up = y - base;
        if (up == 5) return new int[]{HOST, S_BRASS};   // the roof
        if (outer) {
            if (dx == F - 9 && (dz == -F + 6) && up <= 2) return new int[]{AIR, 0};   // the doorway, facing west
            if (up == 2 && (dz == -F + 3 || dz == -F + 9) && dx == F - 6) return new int[]{GLASS_PANE, 0};
            return new int[]{HOST, MarshintineStates114.S_DARK_BRICKS};
        }
        if (core && up == 1 && !(dx == F - 6 && dz == -F + 5)) return new int[]{AIR, 0};
        if (up == 4 && dx == F - 6 && dz == -F + 6) return new int[]{LANTERN, 0};
        if (core) return dx == F - 6 && dz == -F + 5 && up <= 1 ? new int[]{LADDER, 0} : new int[]{AIR, 0};
        return new int[]{AIR, 0};
    }
}
