package xyz.etworks.marshintine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.75 "Coin and Shrine": the ten gods of Marshintine, their wayside shrines and the coinage of the realm.
 *
 * <p>From Lady A's Traveler's Handbook: "Marshintine has 10 main gods worshipped everywhere. Temples and shrines are
 * common", "Respect local gods and shrines: offending them can bring serious trouble", and the coins: Platinum
 * Crowns, Gold Plated and Silver Plated Copper, Copper and Half Copper. The gods' names and gifts here are our own.
 *
 * <ul>
 *   <li><b>Shrines</b> (generation 146): a small paved court with four lantern posts and a carved shrine stone in the
 *   middle, topped by an offering bowl that bears its god's sign. About one in every 450 x 450 block cell of flat,
 *   dry land has one, on new realms only.</li>
 *   <li><b>Offerings.</b> Use a coin on the bowl: the god answers with a blessing that lasts by the coin's worth
 *   (45 s for a Half Copper up to 25 minutes for a Platinum Crown). An offering to the same god adds time (up to an
 *   hour); another god's blessing replaces it.</li>
 *   <li><b>Offence.</b> Breaking a shrine stone or bowl angers the gods for ten minutes: you tire and hunger faster
 *   and dig slower, and small coins are refused. An offering of silver or better atones.</li>
 * </ul>
 */
public final class MarshintineShrines {
    private MarshintineShrines() {}

    public static final int GEN_VERSION = 146;
    /** Smooth Stone host states: the carved shrine stone, then the ten offering bowls (god = meta - S_BOWL). */
    public static final int S_SHRINE = 69, S_BOWL = 70, GODS = 10;
    public static final int T_SHRINE = 139, T_BOWL_TOP = 140, T_SIGN = 141;   // tiles 141..150: the gods' signs
    public static final int HALF_COPPER = 471, COPPER_COIN = 472, SILVER_COIN = 473, GOLD_COIN = 474, PLATINUM_CROWN = 475;
    public static final int CELL = 320;
    public static final float CURSE_SECONDS = 600f, MAX_BLESSING = 3600f;

    /** The ten gods: name, title and the gift they give. */
    public static final String[] NAMES = {"AODH", "BRIGH", "CAOL", "DAIRE", "EILID", "FEARGHAL", "GORMAL", "LUTH", "MORAG", "SITH"};
    public static final String[] TITLES = {"AODH OF THE HEARTH", "BRIGH OF THE FURROW", "CAOL THE TIDEWALKER", "DAIRE THE STAG",
            "EILID THE WEAVER", "FEARGHAL OF THE BLADE", "GORMAL THE STONE-FATHER", "LUTH OF THE WIND", "MORAG THE MIST-MOTHER", "SITH THE QUIET"};
    public static final String[] GIFTS = {"THE COLD CANNOT TOUCH YOU", "YOUR CROPS GROW TWICE AS FAST", "YOU BREATHE UNDER WATER",
            "YOU RUN LIKE THE STAG", "YOU HUNGER HALF AS FAST", "YOUR BLOWS STRIKE HALF AGAIN AS HARD", "YOU DIG HALF AGAIN AS FAST",
            "YOU FALL AS LIGHT AS A FEATHER", "THE FOG WRAITHS SHUN YOU", "YOUR WOUNDS MEND"};
    public static final int AODH = 0, BRIGH = 1, CAOL = 2, DAIRE = 3, EILID = 4, FEARGHAL = 5, GORMAL = 6, LUTH = 7, MORAG = 8, SITH = 9;
    /** Each god's colour, for the sign on the bowl and the blessing line. */
    static final int[] COLOURS = {0xFFE8772E, 0xFFD9B23C, 0xFF2FA6A0, 0xFF8A5A34, 0xFF9A62C4, 0xFFB9C3CC, 0xFF7C7F86, 0xFFCFE6F4, 0xFFB3A6D6, 0xFF9FD1A0};

    static final byte AIR = 0, GRASS = 1, DIRT = 2, SLATE_WALL = 66, LANTERN = 82, WILD_ROSE = 9,
            COBBLESTONE = (byte) 171, MOSSY_COBBLESTONE = (byte) 172;
    static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    static final long S_SITE = 0x5348524EL;   // "SHRN"
    static final int SEA = InfiniteChunkWorld.SEA_LEVEL;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    public static boolean isBowl(int meta) { return meta >= S_BOWL && meta < S_BOWL + GODS; }
    public static boolean isShrine(int meta) { return meta == S_SHRINE || isBowl(meta); }
    public static int godOf(int meta) { return isBowl(meta) ? meta - S_BOWL : -1; }
    public static boolean isCoin(int id) { return id >= HALF_COPPER && id <= PLATINUM_CROWN; }

    /** Seconds of blessing a coin buys. */
    public static float worth(int coin) {
        return switch (coin) { case HALF_COPPER -> 45f; case COPPER_COIN -> 90f; case SILVER_COIN -> 240f; case GOLD_COIN -> 600f; case PLATINUM_CROWN -> 1500f; default -> 0f; };
    }

    // ---- sites -----------------------------------------------------------------------------------------------------
    /** {centreX, centreZ, baseY, god} of the shrine in cell (gx, gz), or null. */
    record Site(int x, int z, int base, int god) {}
    static final Site NONE = new Site(0, 0, Integer.MIN_VALUE, -1);
    static final Map<String, Site> CACHE = new ConcurrentHashMap<>();

    static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }

    static Site site(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        String key = seed + ":" + gx + ":" + gz + ":" + s.treeLine;
        Site c = CACHE.get(key);
        if (c != null) return c == NONE ? null : c;
        Site made = find(seed, gx, gz, s);
        if (CACHE.size() > 4096) CACHE.clear();
        CACHE.put(key, made == null ? NONE : made);
        return made;
    }

    static Site find(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        long h = cellHash(seed, gx, gz);
        if ((h & 1023) >= 600) return null;   // about three cells in five hold a shrine, where the ground allows
        for (int k = 0; k < 4; k++) {         // up to four spots in the cell are tried for level, dry ground
            long r = mix(h + k * 0x632BE59BD9B4E019L);
            int x = gx * CELL + 32 + (int) Long.remainderUnsigned(r >>> 4, CELL - 64), z = gz * CELL + 32 + (int) Long.remainderUnsigned(r >>> 24, CELL - 64);
            MarshintineTerrainGen.ColumnInfo ci = MarshintineTerrainGen.column(seed, x, z, s, new MarshintineTerrainGen.ColumnInfo());
            if (!dryLand(ci, s)) continue;
            int base = ci.surface, lo = base, hi = base; boolean ok = true;
            for (int[] d : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}, {0, -5}, {0, 5}, {-5, 0}, {5, 0}}) {
                MarshintineTerrainGen.ColumnInfo e = MarshintineTerrainGen.column(seed, x + d[0], z + d[1], s, new MarshintineTerrainGen.ColumnInfo());
                if (!dryLand(e, s)) { ok = false; break; }
                lo = Math.min(lo, e.surface); hi = Math.max(hi, e.surface);
            }
            if (!ok || hi - lo > 4) continue;   // only on fairly level ground (the court is levelled)
            return new Site(x, z, base, godFor(ci.biome, r >>> 44));
        }
        return null;
    }

    static long cellHash(long seed, int gx, int gz) { return mix(seed ^ S_SITE ^ (gx * 0x9E3779B97F4A7C15L) ^ (gz * 0xC2B2AE3D27D4EB4FL)); }

    static boolean dryLand(MarshintineTerrainGen.ColumnInfo ci, MarshintineWorldgenSettings s) {
        if (ci.ocean || ci.beach || ci.islandDist >= 0 || ci.river > 0.2 || ci.lopan || ci.fungal) return false;
        if (ci.biome == BiomeProvider.Biome.BURTINAIN_DELTA || ci.biome == BiomeProvider.Biome.PEAT_BOG) return false;
        return ci.surface >= SEA + 2 && ci.surface <= s.treeLine - 4 && ci.surface + 6 < InfiniteChunkWorld.MAX_Y;
    }

    /** Different gods are favoured in different places: the cold keeps Aodh, the fields Brigh, the hills Gormal. */
    static int godFor(BiomeProvider.Biome b, long r) {
        int pick = (int) (r % 100), any = (int) ((r >>> 8) % GODS);
        if (b != null && b.cold() && pick < 45) return AODH;
        if (b != null) {
            String n = b.name();
            if ((n.contains("MEADOW") || n.contains("LOWLAND") || n.contains("VALLEY")) && pick < 35) return BRIGH;
            if ((n.contains("CRAG") || n.contains("MOUNTAIN") || n.contains("SPIRE") || n.contains("BADLANDS")) && pick < 35) return n.contains("BADLANDS") ? FEARGHAL : GORMAL;
            if ((n.contains("WOOD") || n.contains("FOREST") || n.contains("TANGLE")) && pick < 35) return DAIRE;
        }
        return any;
    }

    /** The shrine whose court (radius 5) holds column (wx, wz), or null. */
    static Site siteAt(long seed, int wx, int wz, MarshintineWorldgenSettings s) {
        for (int gx = Math.floorDiv(wx - 5, CELL); gx <= Math.floorDiv(wx + 5, CELL); gx++)
            for (int gz = Math.floorDiv(wz - 5, CELL); gz <= Math.floorDiv(wz + 5, CELL); gz++) {
                Site st = site(seed, gx, gz, s);
                if (st != null && Math.abs(wx - st.x) <= 5 && Math.abs(wz - st.z) <= 5) return st;
            }
        return null;
    }

    /** Builds the parts of any shrine that fall in this chunk (after the land is decorated). */
    public static void generate(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s) {
        if (!on(s)) return;
        int bx = c.cx * 16, bz = c.cz * 16;
        int g0x = Math.floorDiv(bx - 8, CELL), g1x = Math.floorDiv(bx + 23, CELL), g0z = Math.floorDiv(bz - 8, CELL), g1z = Math.floorDiv(bz + 23, CELL);
        for (int gx = g0x; gx <= g1x; gx++) for (int gz = g0z; gz <= g1z; gz++) {
            if ((cellHash(seed, gx, gz) & 1023) >= 600) continue;   // a cheap test first, so most chunks never ask for terrain columns
            Site st = site(seed, gx, gz, s);
            if (st != null && st.x + 7 >= bx && st.x - 7 <= bx + 15 && st.z + 7 >= bz && st.z - 7 <= bz + 15) build(c, st);
        }
    }

    static void build(InfiniteChunkWorld.Chunk c, Site st) {
        int base = st.base;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int dx = c.cx * 16 + lx - st.x, dz = c.cz * 16 + lz - st.z, ax = Math.abs(dx), az = Math.abs(dz), ring = Math.max(ax, az);
            if (ring > 7) continue;
            if (ring > 5) {   // two terrace steps, so a court cut into a slope has no bare wall of dirt
                int cap = base + (ring - 5) * 2;
                if (c.get(lx, cap, lz) == AIR) continue;
                int top = cap;
                while (top + 1 < InfiniteChunkWorld.MAX_Y && top < cap + 24 && c.get(lx, top + 1, lz) != AIR) top++;
                byte t = c.get(lx, top, lz);
                if (t == GRASS || t == DIRT || t == 3 || t == 98 || t == COBBLESTONE) {   // only earth and rock, not trees
                    for (int y = cap + 1; y <= top; y++) { c.set(lx, y, lz, AIR); c.setMeta(lx, y, lz, 0); }
                    c.set(lx, cap, lz, GRASS); c.setMeta(lx, cap, lz, 0);
                }
                continue;
            }
            for (int y = base + 1; y <= base + 14; y++) { c.set(lx, y, lz, AIR); c.setMeta(lx, y, lz, 0); }
            if (ring == 5) {   // a level green edge, with roses left by pilgrims
                for (int y = base - 3; y < base; y++) if (c.get(lx, y, lz) == AIR) c.set(lx, y, lz, DIRT);
                c.set(lx, base, lz, GRASS); c.setMeta(lx, base, lz, 0);
                if (((dx * 31 + dz * 17 + st.god) & 7) == 0) c.set(lx, base + 1, lz, WILD_ROSE);
                continue;
            }
            for (int y = base - 3; y < base; y++) if (c.get(lx, y, lz) == AIR || c.get(lx, y, lz) == GRASS) { c.set(lx, y, lz, COBBLESTONE); c.setMeta(lx, y, lz, 0); }
            if (ring == 4) { c.set(lx, base, lz, (((dx * 7 + dz * 13) & 3) == 0) ? MOSSY_COBBLESTONE : COBBLESTONE); c.setMeta(lx, base, lz, 0); }
            else if (ring >= 2) { c.set(lx, base, lz, (byte) STONE_HOST); c.setMeta(lx, base, lz, 0); }   // smooth stone
            else { c.set(lx, base, lz, (byte) STONE_HOST); c.setMeta(lx, base, lz, S_SHRINE); }
            if (ax == 3 && az == 3) {   // four lantern posts
                c.set(lx, base + 1, lz, SLATE_WALL); c.set(lx, base + 2, lz, SLATE_WALL); c.set(lx, base + 3, lz, LANTERN);
            }
            if (dx == 0 && dz == 0) {   // the shrine stone and its offering bowl
                c.set(lx, base + 1, lz, (byte) STONE_HOST); c.setMeta(lx, base + 1, lz, S_SHRINE);
                c.set(lx, base + 2, lz, (byte) STONE_HOST); c.setMeta(lx, base + 2, lz, S_BOWL + st.god);
            }
        }
    }

    // ---- favour: blessings and the gods' anger -----------------------------------------------------------------
    static int blessGod = -1;
    static float blessLeft = 0f, curseLeft = 0f, regenTimer = 0f;

    public static int blessGod() { return blessLeft > 0f ? blessGod : -1; }
    public static float blessLeft() { return blessLeft; }
    public static float curseLeft() { return curseLeft; }
    public static boolean blessed(int god) { return blessLeft > 0f && blessGod == god; }
    public static boolean cursed() { return curseLeft > 0f; }

    /**
     * Lays a coin in god's bowl. Returns the message to show; the coin is spent when {@code spent[0]} comes back true.
     */
    public static String offer(int god, int coin, boolean[] spent) {
        spent[0] = false;
        if (god < 0 || god >= GODS || !isCoin(coin)) return null;
        if (curseLeft > 0f) {
            if (coin < SILVER_COIN) return TITLES[god] + " TURNS AWAY. THE GODS ARE STILL ANGRY: ONLY SILVER OR BETTER WILL ATONE";
            curseLeft = 0f; spent[0] = true;
            return "YOUR OFFERING IS ACCEPTED. THE GODS FORGIVE YOU";
        }
        float add = worth(coin);
        if (blessGod == god && blessLeft > 0f) blessLeft = Math.min(MAX_BLESSING, blessLeft + add);
        else { blessGod = god; blessLeft = add; }
        spent[0] = true;
        return TITLES[god] + " HEARS YOU: " + GIFTS[god] + " (" + clock(blessLeft) + ")";
    }

    /** The gods are offended: breaking a shrine. Returns the warning to show. */
    public static String desecrate() {
        curseLeft = CURSE_SECONDS; blessLeft = 0f; blessGod = -1;
        return "THE GODS ARE OFFENDED. YOU FEEL THEIR ANGER (MAKE AN OFFERING OF SILVER OR BETTER TO ATONE)";
    }

    /** Ticks the timers; returns the hit points Sith's blessing mends this frame. */
    public static int tick(float dt) {
        if (curseLeft > 0f) curseLeft = Math.max(0f, curseLeft - dt);
        if (blessLeft > 0f) { blessLeft = Math.max(0f, blessLeft - dt); if (blessLeft == 0f) blessGod = -1; }
        if (blessed(SITH)) { regenTimer += dt; if (regenTimer >= 4f) { regenTimer -= 4f; return 1; } } else regenTimer = 0f;
        return 0;
    }

    // effects other systems ask for
    public static float hungerScale() { return (blessed(EILID) ? 0.5f : 1f) * (cursed() ? 1.6f : 1f); }
    public static float miningScale() { return blessed(GORMAL) ? 1.5f : cursed() ? 0.7f : 1f; }
    public static float damageScale() { return blessed(FEARGHAL) ? 1.5f : 1f; }
    public static float speedScale() { return blessed(DAIRE) ? 1.3f : 1f; }
    public static double growthScale() { return blessed(BRIGH) ? 2.0 : 1.0; }

    public static String clock(float s) { int t = (int) Math.ceil(s); return (t / 60) + ":" + String.format("%02d", t % 60); }

    /** The line shown at the top left while blessed or cursed, or null. */
    public static String hudLine() {
        if (curseLeft > 0f) return "THE GODS ARE ANGRY " + clock(curseLeft);
        if (blessLeft > 0f && blessGod >= 0) return "BLESSING OF " + NAMES[blessGod] + " " + clock(blessLeft);
        return null;
    }
    public static int hudColour() { return curseLeft > 0f ? 0xFFE05A4A : blessGod >= 0 ? COLOURS[blessGod] : 0xFFFFFFFF; }

    /** {god, blessing seconds, anger seconds} for the realm save. */
    public static float[] save() { return new float[]{blessGod, blessLeft, curseLeft}; }
    public static void load(float[] v) {
        if (v == null || v.length < 3) { blessGod = -1; blessLeft = 0f; curseLeft = 0f; return; }
        int g = (int) v[0];
        blessGod = g >= 0 && g < GODS ? g : -1;
        blessLeft = blessGod >= 0 && Float.isFinite(v[1]) ? Math.max(0f, Math.min(MAX_BLESSING, v[1])) : 0f;
        curseLeft = Float.isFinite(v[2]) ? Math.max(0f, Math.min(CURSE_SECONDS, v[2])) : 0f;
        regenTimer = 0f;
    }
    public static void reset() { load(null); }

    // ---- textures --------------------------------------------------------------------------------------------------
    /** Carved shrine stone: pale grey-green, a sunk border and a ring knot in the middle. */
    public static int[] shrine16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float k = 0.9f + MarshintineOldKeeps.grain(x, y, 0x5A1) / 260f;
            boolean edge = x == 0 || y == 0 || x == 15 || y == 15, inner = x == 2 || y == 2 || x == 13 || y == 13;
            if (edge) k *= 0.72f; else if (inner && x >= 2 && x <= 13 && y >= 2 && y <= 13) k *= 0.84f;
            double d = Math.hypot(x - 7.5, y - 7.5);
            if (Math.abs(d - 3.6) < 0.6) k *= 0.8f;
            t[y * 16 + x] = MarshintineOldKeeps.shade(0xFFA9B0A2, k);
        }
        return t;
    }

    /** The bowl's top: the shrine stone with a dark basin and a few coins shining in it. */
    public static int[] bowlTop16() {
        int[] t = shrine16();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            if (d < 5.6) t[y * 16 + x] = MarshintineOldKeeps.shade(0xFF3E3A36, 0.9f + MarshintineOldKeeps.grain(x, y, 0xB0) / 300f);
            else if (d < 6.6) t[y * 16 + x] = MarshintineOldKeeps.shade(0xFF8C8F86, 1f);
        }
        int[][] coins = {{6, 6, 0xFFC77B3F}, {9, 8, 0xFFD8D8DC}, {7, 9, 0xFFE2B84A}};
        for (int[] cn : coins) for (int oy = 0; oy < 2; oy++) for (int ox = 0; ox < 2; ox++) t[(cn[1] + oy) * 16 + cn[0] + ox] = ox + oy == 0 ? MarshintineOldKeeps.shade(cn[2], 1.25f) : cn[2];
        return t;
    }

    /** 8 x 8 signs of the gods, inlaid in their colour on the sides of the bowl. */
    static final String[][] SIGNS = {
            {"...#....", "..##....", "..###...", ".#####..", ".##.##..", "##..###.", ".##.##..", "..###..."},   // Aodh: a flame
            {"#..#..#.", ".#.#.#..", "..###...", "...#....", "...#....", "..###...", ".#.#.#..", "...#...."},   // Brigh: a sheaf
            {"........", ".##..##.", "#..##..#", "........", ".##..##.", "#..##..#", "........", "........"},   // Caol: waves
            {"#.....#.", "#.#.#.#.", ".##.##..", "..###...", "...#....", "..###...", "..#.#...", "........"},   // Daire: antlers
            {"#.#.#.#.", ".#.#.#.#", "#.#.#.#.", ".#.#.#.#", "#.#.#.#.", ".#.#.#.#", "#.#.#.#.", ".#.#.#.#"},   // Eilid: a weave
            {"...#....", "...#....", "...#....", "...#....", "...#....", ".#####..", "...#....", "...#...."},   // Fearghal: a blade
            {"........", "...#....", "..###...", ".##.##..", ".#...#..", "##...##.", "#######.", "........"},   // Gormal: a mountain
            {".####...", "#....#..", "#.##..#.", "#.#.#.#.", "#..#..#.", ".#...#..", "..###...", "........"},   // Luth: a spiral wind
            {"........", "######..", "........", ".######.", "........", "######..", "........", ".######."},   // Morag: mist banks
            {"..###...", ".##.....", "##......", "##......", "##......", ".##.....", "..###...", "........"},   // Sith: a crescent moon
    };

    public static int[] sign16(int god) {
        int[] t = shrine16(), col = {COLOURS[god]};
        String[] g = SIGNS[god];
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) if (g[y].charAt(x) == '#') {
            for (int oy = 0; oy < 1; oy++) {
                int px = 4 + x, py = 4 + y;
                t[py * 16 + px] = MarshintineOldKeeps.shade(col[0], 0.95f + ((x + y) & 1) * 0.1f);
            }
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_SHRINE, shrine16());
        MarshintinePumpkins.put(sheet, w, cell, T_BOWL_TOP, bowlTop16());
        for (int g = 0; g < GODS; g++) MarshintinePumpkins.put(sheet, w, cell, T_SIGN + g, sign16(g));
    }

    public static int[] cubeTile(int meta, int dir) {
        if (meta == S_SHRINE) return MarshintineAtlasExt.tile(T_SHRINE);
        if (!isBowl(meta)) return null;
        return MarshintineAtlasExt.tile(dir == 0 ? T_BOWL_TOP : dir == 1 ? T_SHRINE : T_SIGN + meta - S_BOWL);
    }

    /** The shrine stone crumbles to cobblestone; the bowls break to nothing. */
    public static int dropFor(int meta) { return meta == S_SHRINE ? (COBBLESTONE & 0xFF) : 0; }

    // ---- coin icons ------------------------------------------------------------------------------------------------
    public static int[] icon16(int id) {
        if (!isCoin(id)) return null;
        int face = switch (id) { case SILVER_COIN -> 0xFFD2D4DA; case GOLD_COIN -> 0xFFE4BC48; case PLATINUM_CROWN -> 0xFFE8EEF2; default -> 0xFFC2753C; };
        int rim = id == PLATINUM_CROWN ? 0xFFB6C2CC : 0xFF9A5A2C;   // plated coins keep their copper edge
        int[] c = new int[256];
        double r = id == HALF_COPPER ? 5.2 : 6.2;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            if (d > r) continue;
            if (id == HALF_COPPER && x > 7) continue;   // a coin cut in half along its middle
            boolean edge = d > r - 1.1;
            float k = 1f + (float) ((7.5 - x) + (7.5 - y)) * 0.025f;
            c[y * 16 + x] = MarshintineOldKeeps.shade(edge ? rim : face, k);
        }
        if (id == PLATINUM_CROWN) {   // a little crown struck on its face
            String[] crown = {"#.#.#", "#####", "#####"};
            for (int y = 0; y < 3; y++) for (int x = 0; x < 5; x++) if (crown[y].charAt(x) == '#') c[(6 + y) * 16 + 5 + x] = 0xFF8F9AA6;
        } else if (id != HALF_COPPER) {   // a stamped ring
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { double d = Math.hypot(x - 7.5, y - 7.5); if (Math.abs(d - 3.2) < 0.45 && c[y * 16 + x] != 0) c[y * 16 + x] = MarshintineOldKeeps.shade(face, 0.78f); }
        }
        return c;
    }

    // ---- changing money --------------------------------------------------------------------------------------------
    /**
     * Shapeless exchange at a crafting grid: 2 Half Copper = 1 Copper, 9 Copper = 1 Silver Plated, 9 Silver = 1 Gold
     * Plated, 9 Gold = 1 Platinum Crown (a full grid); and one coin alone breaks down into the smaller ones.
     */
    public static int[] recipe(int[] p, int h, int w) {
        int kind = 0, n = 0;
        for (int v : p) {
            if (v == 0) continue;
            if (!isCoin(v) || (kind != 0 && v != kind)) return null;
            kind = v; n++;
        }
        if (kind == 0) return null;
        if (n == 1) return switch (kind) {
            case COPPER_COIN -> new int[]{HALF_COPPER, 2};
            case SILVER_COIN -> new int[]{COPPER_COIN, 9};
            case GOLD_COIN -> new int[]{SILVER_COIN, 9};
            case PLATINUM_CROWN -> new int[]{GOLD_COIN, 9};
            default -> null;
        };
        if (n == 2 && kind == HALF_COPPER) return new int[]{COPPER_COIN, 1};
        if (n == 9) return switch (kind) { case COPPER_COIN -> new int[]{SILVER_COIN, 1}; case SILVER_COIN -> new int[]{GOLD_COIN, 1}; case GOLD_COIN -> new int[]{PLATINUM_CROWN, 1}; default -> null; };
        return null;
    }

}
