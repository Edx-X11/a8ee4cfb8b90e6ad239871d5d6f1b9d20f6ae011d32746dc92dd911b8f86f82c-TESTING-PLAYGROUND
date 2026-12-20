package xyz.etworks.marshintine;

/**
 * "The Hollow Awakens": airships. v0.1.25 adds the derelicts, broken Hollow airships drifting high between the isles
 * with a ruined gas envelope, a deck, a hold chest and, on some, the Airship Wright's Bench and its blueprints.
 * (v0.1.26 makes airships you can build and fly.) Original design; deterministic from the realm seed.
 */
public final class MarshintineAirships {
    private MarshintineAirships() {}

    public static final int AIRSHIP_BLUEPRINT = 432, WRIGHT_BENCH = 433;
    public static final int FIRST_ITEM = AIRSHIP_BLUEPRINT, LAST_ITEM = WRIGHT_BENCH;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    /** Stone-host state after v0.1.25's network parts (29..34). */
    public static final int S_BENCH = 35;
    public static final int T_BENCH_TOP = 88, T_BENCH_SIDE = 89;
    public static final int FIRST_TILE = 88, LAST_TILE = 89;
    public static final int DERELICT_CELL = 192;
    static final int PLANKS = 10, WOOL = 30, GRATE = 44, LANTERN = 82, CHEST = 14;

    /** A derelict: its bow end (x, z), deck height, length and which way it lies (true = along X). */
    public record Derelict(int x, int y, int z, int len, boolean alongX, boolean bench) {}

    public static Derelict derelictOf(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, 0xA125L);
        if (h % 10 >= 4) return null;
        int len = 22 + (int) ((h >>> 4) % 13);
        int x = gx * DERELICT_CELL + 20 + (int) ((h >>> 12) % (DERELICT_CELL - 40 - len)), z = gz * DERELICT_CELL + 20 + (int) ((h >>> 24) % (DERELICT_CELL - 40 - len));
        if (Math.hypot(x, z) < 80 || Math.hypot(x, z) > MarshintineHollowBiomes.ISLE_REACH) return null;   // away from the home island, inside the isles
        int y = 112 + (int) ((h >>> 36) % 30);
        return new Derelict(x, y, z, len, ((h >>> 44) & 1) == 0, ((h >>> 45) & 3) != 0);
    }

    interface W { void set(int x, int y, int z, int id, int meta); }

    /** Writes the parts of nearby derelicts that fall in chunk c. */
    public static void decorate(InfiniteChunkWorld.Chunk c, long seed) {
        W w = (x, y, z, id, meta) -> MarshintineOldKeeps.local(c, x, y, z, id, meta);
        int gx0 = Math.floorDiv(c.cx * 16 - 60, DERELICT_CELL), gx1 = Math.floorDiv(c.cx * 16 + 75, DERELICT_CELL);
        int gz0 = Math.floorDiv(c.cz * 16 - 60, DERELICT_CELL), gz1 = Math.floorDiv(c.cz * 16 + 75, DERELICT_CELL);
        for (int gx = gx0; gx <= gx1; gx++) for (int gz = gz0; gz <= gz1; gz++) {
            Derelict d = derelictOf(seed, gx, gz);
            if (d != null) build(seed, d, w, c);
        }
    }

    /** Hull, deck, masts, a torn envelope on rigging, the hold chest and (on most) the Wright's Bench. */
    public static void build(long seed, Derelict d, W out, InfiniteChunkWorld.Chunk c) {
        int L = d.len();
        W w = (a, y, b, id, meta) -> { if (d.alongX()) out.set(d.x() + a, y, d.z() + b, id, meta); else out.set(d.x() + b, y, d.z() + a, id, meta); };
        for (int a = 0; a <= L; a++) {
            double f = a / (double) L, taper = Math.sin(Math.PI * Math.min(1, f * 1.15));
            int half = (int) Math.round(3.4 * taper), keel = (int) Math.round(3 * taper);
            for (int b = -half; b <= half; b++) {
                long hb = MarshintineOldKeeps.hash(seed, d.x() + a, d.z() + b, 0xD11);
                boolean hole = (hb & 15) == 0;
                if (!hole) w.set(a, d.y(), b, PLANKS, 0);   // deck
                int depth = keel - (int) Math.round(Math.abs(b) * 0.7);
                for (int k = 1; k <= depth; k++) if ((Math.abs(b) == half || k == depth) && (hb >>> k & 7) != 0) w.set(a, d.y() - k, b, PLANKS, 0);   // hull shell
                if (Math.abs(b) == half && a % 2 == 0 && (hb & 3) != 0) w.set(a, d.y() + 1, b, PLANKS, 0);   // gunwale
            }
        }
        // masts and rigging up to the envelope
        int ey = d.y() + 10;
        for (int m : new int[]{L / 4, L / 2, 3 * L / 4}) {
            for (int y = d.y() + 1; y < ey - 3; y++) w.set(m, y, 0, STONE_HOST, MarshintineHollowBiomes.S_STEM);
            for (int s = -1; s <= 1; s += 2) for (int y = d.y() + 1; y < ey - 2; y++) if (y % 2 == 0) w.set(m, y, s * 3, GRATE, 0);
        }
        // the envelope: a long hollow shell of grey wool, torn open in places
        double rx = L * 0.48, ry = 4.2, rz = 4.6, cxA = L / 2.0;
        for (int a = -2; a <= L + 2; a++) for (int y = (int) (ey - ry - 1); y <= ey + ry + 1; y++) for (int b = -6; b <= 6; b++) {
            double q = Math.pow((a - cxA) / rx, 2) + Math.pow((y - ey) / ry, 2) + Math.pow(b / rz, 2);
            if (q > 1.0 || q < 0.72) continue;
            long ht = MarshintineOldKeeps.hash(seed, d.x() + a * 7, d.z() + b * 13, y);
            if ((ht % 100) < 22) continue;   // the tears
            w.set(a, y, b, WOOL, 0);
        }
        // the hold: a chest, a lantern, and the bench on the deck
        w.set(L / 2 + 2, d.y() + 1, 1, CHEST, 0);
        int[] chest = world(d, L / 2 + 2, 1);
        if (c != null && chest[0] >> 4 == c.cx && chest[1] >> 4 == c.cz)
            MarshintineLootEngine.registerLootChest(chest[0], d.y() + 1, chest[1], MarshintineLootEngine.has("marshintine:hollow_airship_chest") ? "marshintine:hollow_airship_chest" : "marshintine:dungeon_chest");
        w.set(L / 2 - 2, d.y() + 1, -1, LANTERN, 0);
        if (d.bench()) w.set(L / 2 + 4, d.y() + 1, -1, STONE_HOST, S_BENCH);
    }

    static int[] world(Derelict d, int a, int b) { return d.alongX() ? new int[]{d.x() + a, d.z() + b} : new int[]{d.x() + b, d.z() + a}; }

    // ---- art --------------------------------------------------------------------------------------------------------
    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) { int[] t = MarshintineAtlasExt.tile(i); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i)); }
    }
    public static int[] terrain16(int i) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, i), c;
            int wood = MarshintineOldKeeps.shade(0xFF7A5A3A, 0.85f + g / 150f);
            if (i == T_BENCH_TOP) {   // a workbench top with a pinned blueprint and a brass rule
                boolean paper = x >= 3 && x <= 12 && y >= 3 && y <= 10;
                c = paper ? ((x == 5 || y == 6 || (x + y) % 7 == 0) ? 0xFF2A5AA8 : 0xFFD8E4F4) : (y == 13 && x > 1 && x < 14 ? 0xFFD8B050 : wood);
            } else {   // the bench's side: drawers and a gloamite lamp
                boolean drawer = (y >= 4 && y <= 7 || y >= 9 && y <= 12) && x >= 2 && x <= 13;
                c = y < 2 ? 0xFF5A3E26 : drawer ? (x == 7 || x == 8 ? 0xFFD8B050 : MarshintineOldKeeps.shade(wood, 0.8f)) : wood;
                if (x >= 12 && y <= 2) c = 0xFFB890FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }
    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == WRIGHT_BENCH) { MarshintineAtlasExt.cube(t, terrain16(T_BENCH_TOP), terrain16(T_BENCH_SIDE)); return t; }
        if (id == AIRSHIP_BLUEPRINT) {   // a rolled blueprint with an airship sketched on it
            for (int y = 2; y <= 13; y++) for (int x = 2; x <= 13; x++) {
                int c = 0xFF2A5AA8;
                if (y == 2 || y == 13) c = 0xFF1A3A78;
                double e = Math.pow((x - 7.5) / 4.5, 2) + Math.pow((y - 6) / 2.2, 2);
                if (Math.abs(e - 1) < 0.25) c = 0xFFE8F0FF;
                if (y == 10 && x >= 5 && x <= 10) c = 0xFFE8F0FF;
                if ((x == 6 || x == 9) && (y == 8 || y == 9)) c = 0xFFE8F0FF;
                t[y * 16 + x] = c;
            }
            return t;
        }
        return null;
    }
}
