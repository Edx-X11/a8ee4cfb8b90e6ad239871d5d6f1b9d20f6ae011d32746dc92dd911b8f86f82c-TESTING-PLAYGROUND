package xyz.etworks.marshintine;

/**
 * Alpha v0.1.147: the particle sprite sheet, drawn in code (no image files): 8 x 8 cells of 16 x 16 pixels, white
 * shapes with alpha, tinted per particle by its colour. All our own pixel art.
 *
 * <p>Sprites: soft dot, pixel square, four-point sparkle, spark streak, four rune glyphs, two leaves, a feather, a smoke
 * puff, a ring, a bubble, a snowflake, a tiny mote, a petal, a brass cog, a flame tongue, a raindrop streak, a star,
 * a diamond, a wisp curl and a crescent.
 *
 * <p><b>Your own sprites.</b> Any 16 x 16 PNG in {@code data/particle_sprites/} is read when the sheet is built: one
 * named like a built-in sprite ({@code leaf_a.png}) replaces it, any other name ({@code ember_heart.png}) is added as a
 * new sprite (up to 64 in all) that particle styles in {@code data/marshintine_particles.rbis} can use by that name.
 * White pixels take the particle's colour; draw in colour to keep your own colours. Larger images are scaled down.
 */
public final class MarshintineParticleSprites {
    private MarshintineParticleSprites() {}

    public static final int CELL = 16, COLS = 8, SIZE = CELL * COLS;
    public static final int DOT = 0, SQUARE = 1, SPARKLE = 2, STREAK = 3, RUNE_A = 4, RUNE_B = 5, RUNE_C = 6, RUNE_D = 7,
            LEAF_A = 8, LEAF_B = 9, FEATHER = 10, PUFF = 11, RING = 12, BUBBLE = 13, SNOWFLAKE = 14, MOTE = 15,
            PETAL = 16, COG = 17, FLAME = 18, DROP = 19, STAR = 20, DIAMOND = 21, CURL = 22, CRESCENT = 23;
    /** v0.1.147: sixteen letters of the enchanting script ({@link MarshintineRunes#PARTICLE_RUNES}), cells 24..39. */
    public static final int GLYPH = 24, GLYPHS = 16;
    public static final int COUNT = GLYPH + GLYPHS;
    static final String[] BUILTIN = {"dot", "square", "sparkle", "streak", "rune_a", "rune_b", "rune_c", "rune_d", "leaf_a", "leaf_b", "feather",
            "puff", "ring", "bubble", "snowflake", "mote", "petal", "cog", "flame", "drop", "star", "diamond", "curl", "crescent",
            "glyph_0", "glyph_1", "glyph_2", "glyph_3", "glyph_4", "glyph_5", "glyph_6", "glyph_7", "glyph_8", "glyph_9", "glyph_10", "glyph_11", "glyph_12", "glyph_13", "glyph_14", "glyph_15"};

    /** Every sprite name, built-in ones first, then any added from {@code data/particle_sprites/}. */
    public static final java.util.List<String> NAMES = new java.util.ArrayList<>(java.util.List.of(BUILTIN));
    /** Pixels read from {@code data/particle_sprites/} by sprite index (ARGB, 16 x 16), replacing or adding to the built-ins. */
    static final java.util.Map<Integer, int[]> CUSTOM = new java.util.HashMap<>();
    /** Bumped whenever the sheet changes, so the renderer uploads it again. */
    public static volatile int revision = 1;

    public static int named(String s) {
        if (s == null) return DOT;
        String n = s.trim().toLowerCase(java.util.Locale.ROOT);
        int c = n.indexOf(':'); if (c >= 0) n = n.substring(c + 1);
        if (n.equals("rune") || n.equals("glyph")) return GLYPH;
        if (n.equals("leaf")) return LEAF_A;
        int i = NAMES.indexOf(n);
        return i >= 0 ? i : DOT;
    }

    /** Reads {@code <dataDir>/particle_sprites/*.png}: same-named ones replace built-ins, others are added. Returns how many were read. */
    public static int loadCustom(java.nio.file.Path dataDir) {
        CUSTOM.clear();
        while (NAMES.size() > BUILTIN.length) NAMES.remove(NAMES.size() - 1);
        int n = 0;
        if (dataDir == null) { revision++; return 0; }
        java.nio.file.Path dir = dataDir.resolve("particle_sprites");
        if (!java.nio.file.Files.isDirectory(dir)) { revision++; return 0; }
        java.util.List<java.nio.file.Path> files = new java.util.ArrayList<>();
        try (java.nio.file.DirectoryStream<java.nio.file.Path> ds = java.nio.file.Files.newDirectoryStream(dir, "*.png")) { for (java.nio.file.Path p : ds) files.add(p); }
        catch (java.io.IOException e) { revision++; return 0; }
        files.sort(null);   // a stable order, so added sprites keep their places
        for (java.nio.file.Path p : files) {
            String name = p.getFileName().toString(); name = name.substring(0, name.length() - 4).toLowerCase(java.util.Locale.ROOT);
            if (!name.matches("[a-z0-9_]{1,32}")) continue;
            int idx = NAMES.indexOf(name);
            if (idx < 0) { if (NAMES.size() >= COLS * COLS) continue; NAMES.add(name); idx = NAMES.size() - 1; }
            int[] px = readPng(p);
            if (px != null) { CUSTOM.put(idx, px); n++; }
        }
        revision++;
        return n;
    }

    /** A PNG scaled (nearest) to 16 x 16 ARGB, or null when it can't be read. */
    static int[] readPng(java.nio.file.Path p) {
        try {
            if (java.nio.file.Files.size(p) > 1_000_000) return null;
            java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(p.toFile());
            if (im == null || im.getWidth() < 1 || im.getHeight() < 1 || im.getWidth() > 1024 || im.getHeight() > 1024) return null;
            int[] out = new int[CELL * CELL];
            for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) out[y * CELL + x] = im.getRGB(x * im.getWidth() / CELL, y * im.getHeight() / CELL);
            return out;
        } catch (Exception e) { return null; }
    }

    /** UV corners {u0, v0, u1, v1} of a sprite. */
    public static float[] uv(int sprite) {
        int s = Math.floorMod(sprite, COLS * COLS), cx = s % COLS, cy = s / COLS;
        float e = 0.5f / SIZE;   // half a texel in, so neighbours never bleed
        return new float[]{cx / (float) COLS + e, cy / (float) COLS + e, (cx + 1) / (float) COLS - e, (cy + 1) / (float) COLS - e};
    }

    /** The whole sheet, ARGB, row-major (SIZE x SIZE). */
    public static int[] sheet() {
        int[] out = new int[SIZE * SIZE];
        for (int s = 0; s < COLS * COLS; s++) {
            int ox = (s % COLS) * CELL, oy = (s / COLS) * CELL;
            int[] own = CUSTOM.get(s);
            if (own != null) { for (int y = 0; y < CELL; y++) System.arraycopy(own, y * CELL, out, (oy + y) * SIZE + ox, CELL); continue; }
            if (s >= COUNT) continue;
            float[] a = cell(s);
            for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) {
                int al = Math.max(0, Math.min(255, Math.round(a[y * CELL + x] * 255)));
                out[(oy + y) * SIZE + ox + x] = (al << 24) | 0xFFFFFF;
            }
        }
        return out;
    }

    /** One cell's alpha (0..1), 16 x 16. */
    public static float[] cell(int s) {
        float[] a = new float[CELL * CELL];
        if (s >= GLYPH && s < GLYPH + GLYPHS) {   // a letter of the enchanting script, two pixels a stroke, centred
            String[] g = MarshintineRunes.glyph(MarshintineRunes.PARTICLE_RUNES[s - GLYPH]);
            for (int gy = 0; gy < 7; gy++) for (int gx = 0; gx < 5; gx++) if (g[gy].charAt(gx) == '1')
                for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) a[(1 + gy * 2 + dy) * CELL + 3 + gx * 2 + dx] = 1f;
            return a;
        }
        for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) {
            float fx = (x + 0.5f) / CELL * 2 - 1, fy = (y + 0.5f) / CELL * 2 - 1, r = (float) Math.hypot(fx, fy);
            float v = switch (s) {
                case DOT -> soft(r, 0.95f, 2.2f);
                case SQUARE -> Math.abs(fx) < 0.75f && Math.abs(fy) < 0.75f ? 1f : 0f;
                case SPARKLE -> Math.max(Math.max(line(fx, fy, 0.10f), line(fy, fx, 0.10f)) * (1 - r), soft(r, 0.35f, 2f));
                case STREAK -> Math.abs(fx) < 0.16f ? Math.max(0f, 1 - Math.abs(fy) * 0.95f) : 0f;
                case RUNE_A, RUNE_B, RUNE_C, RUNE_D -> glyph(s - RUNE_A, x, y);
                case LEAF_A -> leaf(fx, fy, 0.55f);
                case LEAF_B -> leaf(fy, -fx, 0.42f);
                case FEATHER -> feather(fx, fy);
                case PUFF -> soft(r, 0.9f, 1.4f) * (0.75f + 0.25f * (float) Math.sin(fx * 7 + fy * 5));
                case RING -> Math.max(0f, 1 - Math.abs(r - 0.7f) * 6f);
                case BUBBLE -> Math.max(Math.max(0f, 1 - Math.abs(r - 0.72f) * 7f) * 0.9f, (Math.hypot(fx + 0.3, fy + 0.3) < 0.18) ? 1f : 0f);
                case SNOWFLAKE -> snow(fx, fy, r);
                case MOTE -> soft(r, 0.45f, 2.5f);
                case PETAL -> (float) (Math.pow(fx / 0.55, 2) + Math.pow((fy + 0.1) / 0.85, 2) < 1 ? 1 - Math.max(0, fy) * 0.4 : 0);
                case COG -> cog(fx, fy, r);
                case FLAME -> flame(fx, fy);
                case DROP -> Math.abs(fx) < 0.12f + Math.max(0, fy) * 0.18f && fy > -0.9f ? 1f : 0f;
                case STAR -> star(fx, fy);
                case DIAMOND -> Math.abs(fx) + Math.abs(fy) < 0.8f ? 1 - (Math.abs(fx) + Math.abs(fy)) * 0.5f : 0f;
                case CURL -> curl(fx, fy, r);
                case CRESCENT -> r < 0.8f && Math.hypot(fx - 0.32, fy + 0.12) > 0.62f ? 1f : 0f;
                default -> 0f;
            };
            a[y * CELL + x] = Math.max(0f, Math.min(1f, v));
        }
        return a;
    }

    static float soft(float r, float edge, float pow) { return r >= edge ? 0f : (float) Math.pow(1 - r / edge, pow); }
    static float line(float along, float across, float w) { return Math.abs(across) < w && Math.abs(along) < 0.95f ? 1f : 0f; }
    static float leaf(float fx, float fy, float w) {
        float half = (float) (w * Math.cos(fy * Math.PI / 2));           // pointed at both ends
        if (fy < -0.92f || fy > 0.92f || Math.abs(fx) > half) return fy > 0.6f && Math.abs(fx) < 0.06f ? 0.9f : 0f;   // with a stalk
        return Math.abs(fx) < 0.05f ? 0.7f : 1f;                           // the midrib a little lighter
    }
    static float feather(float fx, float fy) {
        float rx = fx * 0.8f + fy * 0.6f, ry = -fx * 0.6f + fy * 0.8f;     // laid on a slant
        if (Math.abs(rx) < 0.04f && Math.abs(ry) < 0.95f) return 1f;
        float vane = 0.32f * (float) Math.cos(ry * Math.PI / 2);
        return Math.abs(rx) < vane && ry > -0.85f ? 0.8f - Math.abs(rx) : 0f;
    }
    static float snow(float fx, float fy, float r) {
        if (r > 0.92f) return 0f;
        double ang = Math.atan2(fy, fx);
        double arm = Math.abs(Math.sin(ang * 3));                         // six arms
        return arm < 0.18 || r < 0.18f ? 1f : (arm < 0.32 && r > 0.45f && r < 0.62f) ? 0.8f : 0f;
    }
    static float cog(float fx, float fy, float r) {
        double ang = Math.atan2(fy, fx);
        float outer = 0.66f + (Math.cos(ang * 8) > 0.3 ? 0.24f : 0f);
        return r < outer && r > 0.26f ? 1f : 0f;
    }
    static float flame(float fx, float fy) {
        float w = (float) ((1 - (fy + 1) / 2) * 0.7 * Math.sqrt(Math.max(0, (fy + 1) / 2) * 2));
        return Math.abs(fx + Math.sin(fy * 3) * 0.12f) < w ? 1f - (fy + 1) * 0.25f : 0f;
    }
    static float star(float fx, float fy) {
        double ang = Math.atan2(fy, fx), r = Math.hypot(fx, fy);
        double edge = 0.42 + 0.48 * Math.pow(Math.abs(Math.cos(ang * 2.5)), 6);
        return r < edge ? 1f : 0f;
    }
    static float curl(float fx, float fy, float r) {
        double ang = Math.atan2(fy, fx);
        double want = 0.25 + (ang + Math.PI) / (2 * Math.PI) * 0.6;       // a spiral
        return Math.abs(r - want) < 0.12 ? (float) (1 - Math.abs(r - want) * 6) : 0f;
    }
    /** Four rune glyphs on a 5 x 7 grid, two pixels a stroke, centred. */
    static final String[][] OLD_GLYPHS = {
            {"1...1", "11.11", "1.1.1", "..1..", "..1..", "..1..", "..1.."},
            {"11111", "1....", "1.111", "1...1", "1.111", "1....", "11111"},
            {"..1..", ".1.1.", "1...1", "11111", "1...1", ".1.1.", "..1.."},
            {"1....", "11...", "1.1..", "1..1.", "1...1", "1....", "11111"}};
    static float glyph(int g, int x, int y) {
        int gx = (x - 3) / 2, gy = (y - 1) / 2;
        if (x < 3 || y < 1 || gx < 0 || gx >= 5 || gy < 0 || gy >= 7) return 0f;
        return OLD_GLYPHS[g][gy].charAt(gx) == '1' ? 1f : 0f;
    }
}
