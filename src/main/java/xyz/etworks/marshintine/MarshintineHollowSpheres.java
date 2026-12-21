package xyz.etworks.marshintine;

/**
 * Alpha v0.1.42: Biospheres of the Hollow. Here and there in the open void between the isles floats a great glass
 * sphere holding a living slice of the Highlands: green grass, heather, a stand of trees, now and then a little loch,
 * on a bowl of dark rock. A crystal lamp hangs at the top of each dome, a ring of them is set into the glass and lantern posts stand in the grass, so they
 * glow like lost gardens in the dark. Rope bridges ({@link MarshintineHollowBridges}) lead in to many of them,
 * through a doorway in the glass.
 *
 * <p>Our own design, inspired by the floating-biosphere idea of the developer's own Minecraft mod (none of its code or
 * art is used). A sphere sits only in an isle cell that has no big isle, well inside the cell, so it never meets an
 * isle, the cathedral or the home island. Realms from {@link #GEN_VERSION} on.
 */
public final class MarshintineHollowSpheres {
    private MarshintineHollowSpheres() {}

    public static final int GEN_VERSION = 124, LIFE_VERSION = 126;
    /** v0.1.64: from this generation version a sphere's water lies level (older realms keep their rolling water, so no seams). */
    public static final int LEVEL_WATER_VERSION = 139;
    static boolean levelWater() { MarshintineWorldgenSettings g = MarshintineTerrainGen.active; return g != null && g.genVersion >= LEVEL_WATER_VERSION; }

    /** The still water level of a sphere's loch or pond: just below the lowest the grass ever lies, so every bank holds it. */
    public static int waterLevel(Sphere s) { return s.y() - 2; }
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    static final int CELL = MarshintineHollowBiomes.ISLE_CELL;
    public static final int MEADOW = 0, LOCH = 1, PINEWOOD = 2, MOOR = 3, SNOWCAP = 4, AUTUMN = 5, SANDS = 6;   // 4..6 only in the Biospheres world type (v0.1.45)
    public static final String[] KINDS = {"meadow", "loch", "pinewood", "heather moor", "snowcap", "autumn wood", "sands"};

    /** A biosphere: centre (the floor's middle), radius and what grows inside. */
    public record Sphere(int x, int y, int z, int r, int kind) {}

    /** The biosphere of an isle cell, or null (about one cell in eight of those inside the isles' reach). */
    public static Sphere of(long seed, int gx, int gz) {
        int cx = gx * CELL + CELL / 2, cz = gz * CELL + CELL / 2;
        if (Math.hypot(cx, cz) > MarshintineHollowBiomes.ISLE_REACH || Math.hypot(cx, cz) < 150) return null;
        MarshintineHollowBiomes.Isle[] isles = MarshintineHollowBiomes.islesOf(seed, gx, gz);
        if (isles[0] != null) return null;   // only where the cell has no big isle
        long h = MarshintineOldKeeps.hash(seed, gx, gz, 0xB10540L);
        if ((h % 100) >= 55) return null;
        int r = 13 + (int) ((h >>> 8) % 8);
        int m = r + 6;
        int x = gx * CELL + m + (int) ((h >>> 12) % (CELL - 2 * m)), z = gz * CELL + m + (int) ((h >>> 24) % (CELL - 2 * m));
        int y = 44 + (int) ((h >>> 36) % 46);
        MarshintineHollowBiomes.Isle s = isles[1];
        if (s != null && Math.hypot(s.x() - x, s.z() - z) < r + s.r() + 8) return null;
        if (MarshintineHollowCathedral.near(seed, x, z, r + 12) || MarshintineCapital.near(seed, x, z, r + 12)) return null;
        return new Sphere(x, y, z, r, (int) ((h >>> 44) & 3));
    }

    /** The sphere whose cell holds (x, z), if (x, z) is inside its floor; {bottom, top} of the ground there. */
    public static int[] floor(long seed, int x, int z) {
        Sphere s = of(seed, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        if (s == null) return null;
        double d = Math.hypot(x + 0.5 - s.x(), z + 0.5 - s.z());
        if (d > s.r() - 1.2) return null;
        return new int[]{s.y() - (int) Math.sqrt(Math.max(0, s.r() * s.r() - d * d)), surface(seed, s, x, z)};
    }

    /** The grass level inside a sphere: gently rolling, a little dip for the loch. */
    static int surface(long seed, Sphere s, int x, int z) {
        double n = MarshintineHollowBiomes.noise(seed, x, z, 7, 0xB105);
        int y = s.y() + (int) Math.round((n - 0.5) * 3);
        if (s.kind() == MOOR) y += (int) Math.round((MarshintineHollowBiomes.noise(seed, x, z, 4, 0xB106) - 0.5) * 2);
        return y;
    }

    /** Is this column a loch? (Loch spheres have a big one in the middle, meadows a small pond.) */
    static boolean water(long seed, Sphere s, int x, int z) {
        double d = Math.hypot(x + 0.5 - s.x(), z + 0.5 - s.z());
        double n = MarshintineHollowBiomes.noise(seed, x, z, 5, 0xB107);
        if (s.kind() == LOCH) return d < s.r() * 0.5 + (n - 0.5) * 4;
        if (s.kind() == MEADOW) return d < 3.2 + (n - 0.5) * 2 && Math.hypot(x - s.x() - 4, z - s.z() + 3) < 3.5;
        return false;
    }

    // ---- life (v0.1.44) --------------------------------------------------------------------------------------------------------
    /** Highland animals in a biosphere: at most this many in any one dome. */
    public static final int MAX_ANIMALS = 5;
    /** Sheep, coos and chickens in these shares (of 100). */
    public static final int BAA_SHARE = 45, COO_SHARE = 30;

    /** The biosphere the player is near (within 48 blocks of its centre), or null. */
    public static Sphere near(long seed, double px, double pz) {
        Sphere best = null; double bd = 48;
        int gx = Math.floorDiv((int) Math.floor(px), CELL), gz = Math.floorDiv((int) Math.floor(pz), CELL);
        for (int i = gx - 1; i <= gx + 1; i++) for (int j = gz - 1; j <= gz + 1; j++) {
            Sphere s = of(seed, i, j);
            if (s == null) continue;
            double d = Math.hypot(s.x() + 0.5 - px, s.z() + 0.5 - pz);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    /** A spot on a sphere's grass for an animal to appear {x, y (feet), z}, or null when the roll finds water or the edge. */
    public static double[] spawnPoint(long seed, Sphere s, java.util.Random rng) {
        double a = rng.nextDouble() * Math.PI * 2, d = Math.sqrt(rng.nextDouble()) * (s.r() - 4);
        int x = (int) Math.floor(s.x() + 0.5 + Math.cos(a) * d), z = (int) Math.floor(s.z() + 0.5 + Math.sin(a) * d);
        if (water(seed, s, x, z)) return null;
        return new double[]{x + 0.5, surface(seed, s, x, z) + 1.0, z + 0.5};
    }

    /** Is a point inside a sphere's dome (for counting who lives there)? */
    public static boolean inside(Sphere s, double x, double y, double z) {
        return Math.sqrt(Math.pow(x - s.x() - 0.5, 2) + Math.pow(y - s.y(), 2) + Math.pow(z - s.z() - 0.5, 2)) < s.r();
    }

    /** Which animal: 0 baa, 1 coo, 4 chicken (the PassiveMobs kinds). */
    public static int animal(java.util.Random rng) {
        int r = rng.nextInt(100);
        return r < BAA_SHARE ? MarshintinePassiveMobs.BAA : r < BAA_SHARE + COO_SHARE ? MarshintinePassiveMobs.COO : MarshintinePassiveMobs.CHICKEN;
    }

    // ---- writing a chunk ----------------------------------------------------------------------------------------------------
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on(MarshintineTerrainGen.active)) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        Sphere s = of(seed, Math.floorDiv(x0, CELL), Math.floorDiv(z0, CELL));
        if (s == null) return;
        int posts = MarshintineTerrainGen.active != null && MarshintineTerrainGen.active.genVersion >= LIFE_VERSION ? 5 : 3;   // v0.1.44: brighter gardens
        write(c, seed, s, posts, false);
    }

    /** v0.1.45: writes one sphere's share of a chunk (shared by the Hollow and the Biospheres world type). */
    public static void write(InfiniteChunkWorld.Chunk c, long seed, Sphere s, int posts, boolean overworld) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (x0 + 15 < s.x() - s.r() - 1 || x0 > s.x() + s.r() + 1 || z0 + 15 < s.z() - s.r() - 1 || z0 > s.z() + s.r() + 1) return;
        int r = s.r();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            double dx = x + 0.5 - s.x(), dz = z + 0.5 - s.z(), hd = Math.hypot(dx, dz);
            if (hd > r + 0.6) continue;
            int surf = surface(seed, s, x, z);
            boolean wet = water(seed, s, x, z);
            boolean level = wet && levelWater();
            int wl = waterLevel(s);
            // v0.1.64: a level loch, its bed shelving deeper towards the middle (was: water up to each column's own grass height)
            int bed = level ? wl - (s.kind() == LOCH ? 4 : 2) : 0;   // a flat bed: no rings of depth showing through the water
            for (int y = s.y() - r; y <= s.y() + r; y++) {
                double dy = y + 0.5 - s.y(), d = Math.sqrt(hd * hd + dy * dy);
                if (d > r + 0.1) continue;
                if (level && y > bed && y <= Math.max(surf, wl)) {   // v0.1.64: still water up to the loch's one level, air above it
                    if (d > r - 1.2) { put(c, x, y, z, MarshintineOldKeeps.STONE_HOST, MarshintineOldKeeps.S_HOLLOWSTONE); if (overworld) put(c, x, y, z, MarshintineGameApp.STONE, 0); }
                    else put(c, x, y, z, y <= wl ? MarshintineGameApp.WATER : MarshintineGameApp.AIR, 0);
                    continue;
                }
                if (level && y == bed) { put(c, x, y, z, d > r - 1.2 ? MarshintineGameApp.STONE : MarshintineGameApp.DIRT, 0); continue; }
                if (y <= surf) {   // the bowl of rock and soil
                    int top = wet ? surf - 2 : surf;
                    if (d > r - 1.2) { if (overworld) put(c, x, y, z, MarshintineGameApp.STONE, 0); else put(c, x, y, z, MarshintineOldKeeps.STONE_HOST, MarshintineOldKeeps.S_HOLLOWSTONE); }
                    else if (wet && y > top) put(c, x, y, z, MarshintineGameApp.WATER, 0);
                    else if (y == top) put(c, x, y, z, wet ? MarshintineGameApp.DIRT : topBlock(s.kind()), 0);
                    else if (y > top - 3) put(c, x, y, z, s.kind() == SANDS ? MarshintineGameApp.GRAVISAND : MarshintineGameApp.DIRT, 0);
                    else put(c, x, y, z, MarshintineGameApp.STONE, 0);
                } else if (d > r - 0.9) put(c, x, y, z, MarshintineGameApp.CLEAR_GLASS, 0);   // the dome
                else put(c, x, y, z, MarshintineGameApp.AIR, 0);
            }
            if (!wet && hd < r - 2) plant(c, seed, s, x, surf + 1, z, hd);
        }
        trees(c, seed, s);
        // the light: a crystal lamp under the top of the dome and three lantern posts in the grass
        put(c, s.x(), s.y() + r - 2, s.z(), MarshintineGameApp.CRYSTAL_LAMP, 0);
        put(c, s.x(), s.y() + r - 1, s.z(), MarshintineGameApp.CLEAR_GLASS, 0);
        // a ring of crystal lamps set into the dome halfway up, so the garden glows from far across the void
        int ry = s.y() + (int) (r * 0.5);
        double rr = Math.sqrt(r * r - (ry + 0.5 - s.y()) * (ry + 0.5 - s.y())) - 1.4;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            put(c, s.x() + (int) Math.round(Math.cos(a) * rr), ry, s.z() + (int) Math.round(Math.sin(a) * rr), MarshintineGameApp.CRYSTAL_LAMP, 0);
        }
        for (int i = 0; i < posts; i++) {
            double a = i * Math.PI * 2 / posts + (s.x() & 7);
            int px = s.x() + (int) Math.round(Math.cos(a) * r * 0.55), pz = s.z() + (int) Math.round(Math.sin(a) * r * 0.55);
            if (water(seed, s, px, pz)) continue;
            int y = surface(seed, s, px, pz) + 1;
            put(c, px, y, pz, MarshintineGameApp.TIMBER_FENCE, 0);
            put(c, px, y + 1, pz, MarshintineGameApp.LANTERN, 0);
        }
    }

    /** The ground a kind is covered in. */
    static int topBlock(int kind) { return kind == SNOWCAP ? MarshintineGameApp.SNOW_BLOCK : kind == SANDS ? MarshintineGameApp.GRAVISAND : MarshintineGameApp.GRASS; }

    static void put(InfiniteChunkWorld.Chunk c, int x, int y, int z, int id, int meta) { MarshintineOldKeeps.local(c, x, y, z, id, meta); }

    static void plant(InfiniteChunkWorld.Chunk c, long seed, Sphere s, int x, int y, int z, double hd) {
        long h = MarshintineOldKeeps.hash(seed, x, z, 0xB108);
        int r = (int) (h % 100);
        switch (s.kind()) {
            case MOOR -> { if (r < 26) put(c, x, y, z, MarshintineGameApp.HEATHER_FERN, 0); else if (r < 30) put(c, x, y, z, MarshintineGameApp.BERRY_BUSH, 0); else if (r < 33) put(c, x, y, z, MarshintineGameApp.ROSE_FLOWER, 0); }
            case PINEWOOD -> { if (r < 6) put(c, x, y, z, MarshintineGameApp.HEATHER_FERN, 0); }
            case SNOWCAP, SANDS -> { if (r < 2) put(c, x, y, z, MarshintineGameApp.BERRY_BUSH, 0); }
            case AUTUMN -> { if (r < 4) put(c, x, y, z, MarshintineGameApp.ROSE_FLOWER, 0); else if (r < 9) put(c, x, y, z, MarshintineGameApp.BERRY_BUSH, 0); }
            default -> { if (r < 7) put(c, x, y, z, MarshintineGameApp.ROSE_FLOWER, 0); else if (r < 12) put(c, x, y, z, MarshintineGameApp.HEATHER_FERN, 0); }
        }
    }

    /** Trees on a 5 x 5 grid, kept clear of the glass. */
    static void trees(InfiniteChunkWorld.Chunk c, long seed, Sphere s) {
        int chance = switch (s.kind()) { case PINEWOOD -> 70; case AUTUMN -> 45; case MEADOW -> 22; case LOCH -> 18; case SNOWCAP -> 12; case SANDS -> 0; default -> 6; };
        int leaves = s.kind() == AUTUMN ? MarshintineGameApp.CHERRY_LEAVES : MarshintineGameApp.LEAVES;
        for (int gx = (s.x() - s.r()) / 5 - 1; gx <= (s.x() + s.r()) / 5 + 1; gx++) for (int gz = (s.z() - s.r()) / 5 - 1; gz <= (s.z() + s.r()) / 5 + 1; gz++) {
            long h = MarshintineOldKeeps.hash(seed, gx, gz, 0xB109);
            if ((h % 100) >= chance) continue;
            int x = gx * 5 + (int) ((h >>> 8) % 3), z = gz * 5 + (int) ((h >>> 12) % 3);
            double hd = Math.hypot(x + 0.5 - s.x(), z + 0.5 - s.z());
            if (hd > s.r() - 5 || water(seed, s, x, z)) continue;
            int y = surface(seed, s, x, z) + 1;
            boolean pine = s.kind() == PINEWOOD || s.kind() == SNOWCAP;
            int trunk = pine ? 6 + (int) ((h >>> 16) % 3) : 4 + (int) ((h >>> 16) % 2);
            // keep the crown inside the dome
            while (trunk > 3 && Math.sqrt(hd * hd + Math.pow(y + trunk + 2 - s.y(), 2)) > s.r() - 2.5) trunk--;
            for (int k = 0; k < trunk; k++) put(c, x, y + k, z, MarshintineGameApp.LOG, 0);
            int top = y + trunk;
            for (int dy = -2; dy <= 1; dy++) {
                int rad = pine ? Math.max(0, 1 - dy / 2) + (dy == -2 ? 1 : 0) : (dy >= 1 ? 1 : 2);
                for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
                    if (Math.abs(ax) + Math.abs(az) > rad + (pine ? 0 : 1)) continue;
                    if (ax == 0 && az == 0 && dy < 1) continue;
                    double d = Math.sqrt(Math.pow(x + ax + 0.5 - s.x(), 2) + Math.pow(z + az + 0.5 - s.z(), 2) + Math.pow(top + dy + 0.5 - s.y(), 2));
                    if (d < s.r() - 1.5) put(c, x + ax, top + dy, z + az, leaves, 0);
                }
            }
            put(c, x, top, z, leaves, 0);
        }
    }
}
