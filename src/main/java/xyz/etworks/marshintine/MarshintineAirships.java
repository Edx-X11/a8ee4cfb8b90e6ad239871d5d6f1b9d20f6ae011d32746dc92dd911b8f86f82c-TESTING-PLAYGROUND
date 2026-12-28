package xyz.etworks.marshintine;

/**
 * "The Hollow Awakens": airships. v0.1.25 adds the derelicts, broken Hollow airships drifting high between the isles
 * with a ruined gas envelope, a deck, a hold chest and, on some, the Airship Wright's Bench and its blueprints.
 * v0.1.26 makes airships you build at the bench and fly anywhere: the nimble Highland Airship (a passenger ship) and
 * the slower Highland Cargo Ship with a 27-slot hold. Original design; deterministic generation from the realm seed.
 */
public final class MarshintineAirships {
    private MarshintineAirships() {}

    public static final int AIRSHIP_BLUEPRINT = 432, WRIGHT_BENCH = 433, PASSENGER_KIT = 434, CARGO_KIT = 435;
    public static final int FIRST_ITEM = AIRSHIP_BLUEPRINT, LAST_ITEM = CARGO_KIT;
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
        if (MarshintineHollowCathedral.near(seed, x, z, len + 12) || MarshintineCapital.near(seed, x, z, len + 12)) return null;   // v0.1.48: and the capital   // v0.1.36: clear of the cathedral's spires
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

    // ---- v0.1.26: building and flying ---------------------------------------------------------------------------------
    /** What the bench takes for each ship: {item, count} pairs (blueprints first). */
    public static final int[][] PASSENGER_COST = {{AIRSHIP_BLUEPRINT, 1}, {30, 16}, {10, 24}, {MarshintineHollowRuins.VOIDSILVER_INGOT, 4}, {MarshintineHollowRuins.GLOAMITE_SHARD, 4}};
    public static final int[][] CARGO_COST = {{AIRSHIP_BLUEPRINT, 2}, {30, 32}, {10, 48}, {MarshintineHollowRuins.VOIDSILVER_INGOT, 8}, {MarshintineHollowRuins.GLOAMITE_SHARD, 8}, {14, 2}};

    /** A ship: where it is, its heading, its speed and its kind (0 passenger, 1 cargo); id names its hold. */
    public static final class Ship {
        public double x, y, z, vx, vy, vz; public float yaw; public final int kind; public final int id; public int hits; public float hurt, light = 1f, bob;
        /** 2026-12-23: the dimension the ship flies in (ANY_DIM for ships saved before ships knew theirs, until next piloted). */
        public int dim = ANY_DIM;
        public Ship(double x, double y, double z, float yaw, int kind, int id) { this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.kind = kind; this.id = id; }
        public double halfLen() { return kind == 0 ? 3.5 : 5.5; }
        public double halfBeam() { return kind == 0 ? 1.5 : 2.2; }
        public double maxSpeed() { return kind == 0 ? 16 : 10; }
        public double accel() { return kind == 0 ? 6 : 3.5; }
        public double climb() { return kind == 0 ? 5 : 3; }
        public String holdKey() { return "airship:" + id; }
    }

    /** A ship from an airships.dat written before ships kept their dimension: it shows wherever the player is until taken to the helm. */
    public static final int ANY_DIM = Integer.MIN_VALUE;
    /** Is the ship in this dimension (so it is ticked, drawn and can be aimed at)? */
    public static boolean here(Ship s, int dim) { return s.dim == ANY_DIM || s.dim == dim; }
    /** Yaw kept in 0..360 so a long flight never loses float precision. */
    static float wrapYaw(float yaw) { if (!Float.isFinite(yaw)) return 0f; float w = yaw % 360f; return w < 0 ? w + 360f : w; }

    public interface Solid { boolean at(int x, int y, int z); }

    /** Would the ship's hull or envelope overlap something solid at (x, y, z)? */
    public static boolean blocked(Ship s, Solid w, double x, double y, double z) {
        double r = Math.toRadians(s.yaw), fx = Math.sin(r), fz = -Math.cos(r), sx = -fz, sz = fx;
        for (double a = -s.halfLen(); a <= s.halfLen() + 1e-6; a += s.halfLen() / 2)
            for (double b = -s.halfBeam(); b <= s.halfBeam() + 1e-6; b += s.halfBeam())
                for (double h : new double[]{-0.4, 0.8, 3.2, 4.8}) {
                    double px = x + fx * a + sx * b, pz = z + fz * a + sz * b;
                    if (w.at((int) Math.floor(px), (int) Math.floor(y + h), (int) Math.floor(pz))) return true;
                }
        return false;
    }

    /** Flies one step: throttle (-1..1), turn (-1..1), lift (-1..1); an unpiloted ship hangs where it is and slows to a stop. */
    public static void tick(Ship s, Solid w, double throttle, double turn, double lift, double dt) {
        s.yaw = wrapYaw(s.yaw + (float) (turn * (s.kind == 0 ? 70 : 40) * dt));
        double r = Math.toRadians(s.yaw), fx = Math.sin(r), fz = -Math.cos(r);
        s.vx += fx * throttle * s.accel() * dt; s.vz += fz * throttle * s.accel() * dt;
        s.vy += (lift * s.climb() - s.vy) * Math.min(1, 3 * dt);
        double drag = throttle == 0 ? 0.9 : 0.25;
        s.vx -= s.vx * drag * dt; s.vz -= s.vz * drag * dt;
        double sp = Math.hypot(s.vx, s.vz); if (sp > s.maxSpeed()) { s.vx *= s.maxSpeed() / sp; s.vz *= s.maxSpeed() / sp; }
        double nx = s.x + s.vx * dt, ny = s.y + s.vy * dt, nz = s.z + s.vz * dt;
        // 2026-12-23: a ship already wedged in blocks (a block placed in it, or one that grew round it) may move freely until clear; it used to be stuck for good
        boolean stuck = blocked(s, w, s.x, s.y, s.z);
        if (stuck || !blocked(s, w, nx, s.y, s.z)) s.x = nx; else s.vx = 0;
        if (stuck || !blocked(s, w, s.x, s.y, nz)) s.z = nz; else s.vz = 0;
        ny = Math.max(InfiniteChunkWorld.MIN_Y + 10, Math.min(InfiniteChunkWorld.MAX_Y - 10, ny));
        if (stuck || !blocked(s, w, s.x, ny, s.z)) s.y = ny; else s.vy = 0;
        s.bob += (float) dt; s.hurt = Math.max(0, s.hurt - (float) dt);
    }

    /** Where the pilot stands: on the deck, at the helm toward the stern. */
    public static double[] helm(Ship s) {
        double r = Math.toRadians(s.yaw), back = s.halfLen() - 1.2;
        return new double[]{s.x - Math.sin(r) * back, s.y + 0.55, s.z + Math.cos(r) * back};
    }

    /** True when the bench can build that ship from what the inventory holds. */
    public static boolean canBuild(int[] ids, int[] counts, int[][] cost) {
        for (int[] c : cost) { int have = 0; for (int i = 0; i < ids.length; i++) if (ids[i] == c[0]) have += counts[i]; if (have < c[1]) return false; }
        return true;
    }
    /** Takes the cost from the inventory (call canBuild first). */
    public static void pay(int[] ids, int[] counts, int[][] cost) {
        for (int[] c : cost) { int left = c[1]; for (int i = 0; i < ids.length && left > 0; i++) if (ids[i] == c[0]) { int t = Math.min(left, counts[i]); counts[i] -= t; left -= t; if (counts[i] == 0) ids[i] = 0; } }
    }
    public static String costText(int[][] cost) {
        StringBuilder b = new StringBuilder();
        for (int[] c : cost) { var d = MarshintineItemRegistry.get(c[0]); if (b.length() > 0) b.append(", "); b.append(c[1]).append(" ").append(d == null ? "?" : d.displayName); }
        return b.toString();
    }

    // ---- saving ---------------------------------------------------------------------------------------------------
    public static java.nio.file.Path file(java.nio.file.Path realmFolder) { return MarshintineRealmLayout.dataDir(realmFolder).resolve("airships.dat"); }   /* v0.1.174 data/ */
    public static void save(java.nio.file.Path f, java.util.List<Ship> ships) throws java.io.IOException {
        java.nio.file.Files.createDirectories(f.getParent());
        java.nio.file.Path tmp = f.resolveSibling(f.getFileName() + ".tmp");   // v0.1.32: written whole, then moved over the old file
        try (java.io.DataOutputStream o = new java.io.DataOutputStream(new java.io.BufferedOutputStream(java.nio.file.Files.newOutputStream(tmp)))) {
            o.writeInt(0x41534850); o.writeInt(2); o.writeInt(ships.size());
            for (Ship s : ships) { o.writeDouble(s.x); o.writeDouble(s.y); o.writeDouble(s.z); o.writeFloat(s.yaw); o.writeInt(s.kind); o.writeInt(s.id); }
            for (Ship s : ships) o.writeInt(s.dim);   // 2026-12-23, version 2: each ship's dimension, after the version 1 records (older games read the records and stop)
        }
        try { java.nio.file.Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
        catch (java.io.IOException atomicUnsupported) { java.nio.file.Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
    }
    public static java.util.List<Ship> load(java.nio.file.Path f) {
        java.util.List<Ship> out = new java.util.ArrayList<>();
        if (f == null || !java.nio.file.Files.isRegularFile(f)) return out;
        java.util.List<Ship> read = new java.util.ArrayList<>();   // every record, kept (a Ship) or not (null), so the dimensions line up
        try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(java.nio.file.Files.newInputStream(f)))) {
            if (in.readInt() != 0x41534850) return out;
            int version = in.readInt(), n = in.readInt();
            for (int i = 0; i < n && i < 4096; i++) {
                double x = in.readDouble(), y = in.readDouble(), z = in.readDouble(); float yaw = in.readFloat(); int kind = in.readInt(), id = in.readInt();
                boolean ok = Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && (kind == 0 || kind == 1);
                // 2026-12-23: a bad yaw no longer leaves a ship that draws nowhere; a height outside the world comes back inside it
                read.add(ok ? new Ship(x, Math.max(InfiniteChunkWorld.MIN_Y + 10, Math.min(InfiniteChunkWorld.MAX_Y - 10, y)), z, wrapYaw(yaw), kind, id) : null);
            }
            if (version >= 2 && n <= 4096) for (Ship s : read) { int d = in.readInt(); if (s != null) s.dim = d; }
        } catch (java.io.IOException | RuntimeException e) { System.out.println("[AIRSHIPS] unreadable: " + e); }
        for (Ship s : read) if (s != null) out.add(s);   // a cut-short file still gives back every ship read before the cut
        return out;
    }

    /** The boxes that draw a ship, in ship space (x across, y up, z along; the bow is at -z): {x0, y0, z0, x1, y1, z1, block id}. */
    public static float[][] model(int kind) {
        float L = kind == 0 ? 3.5f : 5.5f, B = kind == 0 ? 1.5f : 2.2f;
        java.util.List<float[]> m = new java.util.ArrayList<>();
        m.add(new float[]{-B, -0.6f, -L + 0.6f, B, 0.0f, L, 10});            // hull
        m.add(new float[]{-B + 0.5f, -0.9f, -L + 1.4f, B - 0.5f, -0.6f, L - 0.6f, 10});   // keel
        m.add(new float[]{-0.5f, -0.5f, -L - 0.4f, 0.5f, 0.1f, -L + 0.6f, 10});   // bow
        m.add(new float[]{-B, 0.0f, -L + 0.6f, -B + 0.15f, 0.5f, L, 4});       // port rail
        m.add(new float[]{B - 0.15f, 0.0f, -L + 0.6f, B, 0.5f, L, 4});         // starboard rail
        m.add(new float[]{-B, 0.0f, L - 0.15f, B, 0.5f, L, 4});                // stern rail
        m.add(new float[]{-0.15f, 0.0f, L - 1.6f, 0.15f, 1.1f, L - 1.3f, 4});  // helm post
        m.add(new float[]{-0.5f, 1.0f, L - 1.55f, 0.5f, 1.15f, L - 1.4f, 55}); // wheel
        for (float a : new float[]{-L * 0.6f, 0, L * 0.6f}) m.add(new float[]{-0.08f, 0.0f, a - 0.08f, 0.08f, 3.0f, a + 0.08f, 55});   // rigging posts
        float ex = L * 1.05f, er = kind == 0 ? 1.7f : 2.4f;
        for (int i = 0; i < 7; i++) {   // the envelope: stacked slices that round off at the ends
            float z0 = -ex + i * (2 * ex / 7), z1 = z0 + 2 * ex / 7, mid = (z0 + z1) / 2, k = (float) Math.sqrt(Math.max(0.15, 1 - Math.pow(mid / ex, 2)));
            m.add(new float[]{-er * k, 3.0f + er * (1 - k), z0, er * k, 3.0f + er * (1 + k), z1, 30});
        }
        m.add(new float[]{-0.1f, 3.0f + er, -ex * 0.9f, 0.1f, 3.0f + er * 2 + 0.2f, -ex * 0.5f, 30});   // fin
        if (kind == 1) m.add(new float[]{-B + 0.3f, 0.0f, -L + 1.6f, B - 0.3f, 0.9f, -L + 3.4f, 14});   // the cargo hold's hatch crates
        m.add(new float[]{-0.3f, 0.0f, -L * 0.2f, 0.3f, 0.6f, -L * 0.2f + 0.6f, 49});   // engine lamp
        return m.toArray(new float[0][]);
    }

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
        if (id == PASSENGER_KIT || id == CARGO_KIT) {   // a little airship: envelope over a hull
            boolean cargo = id == CARGO_KIT;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                double e = Math.pow((x - 7.5) / 6.8, 2) + Math.pow((y - 5) / 3.6, 2);
                int c = 0;
                if (e < 1) c = e > 0.75 ? 0xFF6E6A78 : (y < 4 ? 0xFFC8C4D0 : 0xFF9E98AA);
                if (y >= 10 && y <= 12 && x >= (cargo ? 2 : 4) && x <= (cargo ? 13 : 11)) c = y == 10 ? 0xFF9A7A4A : 0xFF6A4A2A;
                if ((x == 5 || x == 10) && (y == 8 || y == 9)) c = 0xFF3A3A3A;
                if (cargo && y == 11 && x >= 6 && x <= 9) c = 0xFFD8B050;
                t[y * 16 + x] = c;
            }
            return t;
        }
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
