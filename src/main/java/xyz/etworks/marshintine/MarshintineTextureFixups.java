package xyz.etworks.marshintine;

/**
 * Small fixes applied to atlas pixels in memory as they are uploaded to the GPU. The PNG files on disk
 * are never changed.
 *
 * <ul>
 *   <li>Glow lichen (terrain tile 8,2) was painted on an opaque near-black square; its dark background is
 *       keyed out to alpha 0 (soft edge by brightness) so only the blue glow shows.</li>
 *   <li>Placed heather used the green fern sprite (14,1) while the item showed the purple flower. The item
 *       atlas icon is copied into the empty terrain tile {@link #HEATHER_TILE} and heather points there.</li>
 *   <li>Items whose cell only holds the atlas filler (bread, bowl, wheat, the iron/gold/rose tools, armour, the
 *       v0.1.4 mob loot and the v0.1.5 foods) get original 16x16 icons from {@link MarshintineItemIcons}; crop and
 *       sea-plant items copy their terrain sprite. Only filler cells are painted, never real art, so an icon added to
 *       items_atlas.png later always wins.</li>
 *   <li>v0.1.5: Sea Ice uses a borderless frost-blue tile ({@link #FROST_TILE}) instead of the framed glass tile, and
 *       ladders a wooden rung tile ({@link #LADDER_TILE}), both painted into empty terrain cells.</li>
 * </ul>
 */
public final class MarshintineTextureFixups {
    private MarshintineTextureFixups() {}

    public static final int LICHEN_TILE_X = 8, LICHEN_TILE_Y = 2;
    /** Unused (fully transparent) terrain cell that receives the purple heather sprite. */
    public static final int HEATHER_TILE_X = 10, HEATHER_TILE_Y = 13;
    public static final int[] HEATHER_TILE = {HEATHER_TILE_X, HEATHER_TILE_Y};
    /** Empty terrain cells receiving the v0.1.5 frost ice and wooden ladder tiles. */
    public static final int[] FROST_TILE = {9, 13}, LADDER_TILE = {9, 14};
    /** v0.1.5 Phase B: rose glass and highland bricks. */
    public static final int[] ROSE_GLASS_TILE = {10, 14}, BRICKS_TILE = {11, 13};
    /** v0.1.5 Phase C: cake top, side and the cut face. */
    public static final int[] CAKE_TOP_TILE = {12, 11}, CAKE_SIDE_TILE = {12, 13}, CAKE_INNER_TILE = {14, 0};

    /** Applies the terrain-atlas fixes to ARGB pixels (row-major, w x h). itemsArgb may be null. */
    public static void fixTerrain(int[] argb, int w, int h, int[] itemsArgb, int iw, int ih) {
        if (argb == null || w < 16 || h < 16) return;
        int cell = w / 16;
        keyOutDark(argb, w, LICHEN_TILE_X * cell, LICHEN_TILE_Y * cell, cell);
        if (itemsArgb != null && iw >= 16) {
            int[] slot = MarshintineAtlasMap.itemSlot(100);
            int icell = iw / 16;
            copyCell(itemsArgb, iw, slot[0] * icell, slot[1] * icell, icell, argb, w, HEATHER_TILE_X * cell, HEATHER_TILE_Y * cell, cell);
        }
        paint16(argb, w, FROST_TILE[0] * cell, FROST_TILE[1] * cell, cell, frostTile16(), true);
        paint16(argb, w, GRAVEL_TILE[0] * cell, GRAVEL_TILE[1] * cell, cell, gravelTile16(), true);   // v0.1.17 follow-up
        paint16(argb, w, KELP_TILE[0] * cell, KELP_TILE[1] * cell, cell, kelpTile16(), true);         // v0.1.17 follow-up
        paint16(argb, w, LADDER_TILE[0] * cell, LADDER_TILE[1] * cell, cell, ladderTile16(), true);
        paint16(argb, w, ROSE_GLASS_TILE[0] * cell, ROSE_GLASS_TILE[1] * cell, cell, roseGlassTile16(), true);
        paint16(argb, w, BRICKS_TILE[0] * cell, BRICKS_TILE[1] * cell, cell, bricksTile16(), true);
        paint16(argb, w, CAKE_TOP_TILE[0] * cell, CAKE_TOP_TILE[1] * cell, cell, cakeTile16(0), true);
        paint16(argb, w, CAKE_SIDE_TILE[0] * cell, CAKE_SIDE_TILE[1] * cell, cell, cakeTile16(1), true);
        paint16(argb, w, CAKE_INNER_TILE[0] * cell, CAKE_INNER_TILE[1] * cell, cell, cakeTile16(2), true);
    }

    /** Cake tiles (original art): 0 = cream top with berries, 1 = side with dripping icing, 2 = sponge and jam inside. */
    static int[] cakeTile16(int kind) {
        int[] t = new int[256];
        int cream = 0xFFF8F1E4, creamS = 0xFFE9DDC8, sponge = 0xFFE2B66A, spongeS = 0xFFC9964E, jam = 0xFFB52A45, berry = 0xFFC2364A;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = (int) (((x * 37 + y * 91) * 2654435761L) >>> 29) % 4;
            int c;
            if (kind == 0) {
                c = g == 0 ? creamS : cream;
                if ((x == 4 && y == 4) || (x == 11 && y == 5) || (x == 7 && y == 10) || (x == 3 && y == 12) || (x == 12 && y == 12)) c = berry;
            } else if (kind == 1) {
                int drip = 5 + ((x * 7) % 5 == 0 ? 3 : (x % 3 == 0 ? 1 : 0));
                if (y < drip) c = g == 0 ? creamS : cream;
                else if (y == 10 || y == 11) c = jam;
                else c = g == 0 ? spongeS : sponge;
            } else {
                if (y == 7 || y == 8) c = jam;
                else c = g == 0 ? spongeS : sponge;
                if (y < 2) c = cream;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Rose glass: a pink leaded frame with a faint rose wash and one glint (cutout pass, so the wash stays solid). */
    static int[] roseGlassTile16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
            boolean glint = (x - y == 3 || x - y == 4) && x > 4 && x < 11;
            int c = 0;
            if (edge) c = 0xFFB24A7E;
            else if (glint) c = 0xFFFFE0F0;
            else if ((x == 1 || y == 1) ) c = 0xFFE58FB8;
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Highland bricks: warm red-brown courses with pale mortar, offset every other row. Original art. */
    static int[] bricksTile16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int row = y / 4, off = (row % 2) * 4;
            boolean mortar = y % 4 == 3 || ((x + off) % 8) == 7;
            int shade = (((x * 7 + y * 13) * 2654435761L) >>> 29) % 3 == 0 ? 12 : 0;
            t[y * 16 + x] = mortar ? 0xFFC9BBA6 : (0xFF000000 | ((0x9A - shade) << 16) | ((0x4A - shade / 2) << 8) | (0x3A - shade / 2));
        }
        return t;
    }

    /** Frosty translucent sea ice: pale blue body, soft diagonal white streaks, no frame. Original art. */
    /** v0.1.17 follow-up: Highland Gravel and the kelp sprite are repainted in memory (the atlas file is untouched). */
    public static final int[] GRAVEL_TILE = {3, 1}, KELP_TILE = {11, 12};

    /** Rounded river pebbles in mixed greys, slate-blues and warm browns, each lit from the top left; tiles seamlessly. */
    static int[] gravelTile16() {
        int[] t = new int[256];
        int[][] peb = {{2,2,3,2},{8,1,2,2},{13,3,3,2},{5,6,2,2},{10,6,3,3},{1,9,2,3},{6,11,3,2},{12,11,2,2},{15,8,2,2},{3,14,2,2},{9,14,3,2},{14,15,2,2},{7,8,1,1},{0,5,1,1}};
        int[] hue = {0xFF8C8A86, 0xFF6F7378, 0xFF9A8A74, 0xFF7E7C79, 0xFF5F6670, 0xFFA39C90, 0xFF85786A, 0xFF73706C, 0xFF969491, 0xFF6A6F75, 0xFF8F8270, 0xFF7B7F83, 0xFFA8A49C, 0xFF676461};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = (((x * 73 + y * 151) * 2654435761L) >>> 29 & 7) > 5 ? 0xFF3E3A36 : 0xFF4A4541;   // gritty bed between stones
            double best = 9;
            int c = g;
            for (int i = 0; i < peb.length; i++) {
                int dx = ((x - peb[i][0] + 24) & 15) - 8, dy = ((y - peb[i][1] + 24) & 15) - 8;
                double e = (dx * dx) / (double) (peb[i][2] * peb[i][2]) + (dy * dy) / (double) (peb[i][3] * peb[i][3]);
                if (e <= 1.0 && e < best) {
                    best = e;
                    float k = 1f;
                    if (dx + dy < -1 && e < 0.55) k = 1.18f;          // highlight
                    else if (dx + dy > 0 && e > 0.45) k = 0.74f;      // shade towards the lower right
                    if (e > 0.82) k *= 0.82f;                          // soft rim
                    c = shade(hue[i], k);
                }
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** A continuous kelp frond: a stalk down the middle (so stacked kelp joins up) with alternating ribbon blades. */
    static int[] kelpTile16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) {
            int sx = 7 + ((y >> 2) & 1);                               // the stalk sways one pixel
            t[y * 16 + sx] = 0xFF4E5A22; t[y * 16 + sx + 1] = 0xFF3C4718;
            boolean left = (y & 7) < 4;
            int base = left ? sx - 1 : sx + 2, dir = left ? -1 : 1, len = 3 + ((y * 5) % 3);
            int band = y & 3;
            if (band == 1 || band == 2) for (int k = 0; k < len; k++) {
                int x = base + dir * k;
                if (x < 0 || x > 15) break;
                int col = k == len - 1 ? 0xFF6E7A2E : (band == 1 ? 0xFF627229 : 0xFF566424);
                t[y * 16 + x] = col;
            }
            if ((y & 7) == 6) t[y * 16 + (left ? sx - 1 : sx + 2)] = 0xFF8A7A2C;   // a gas bladder
        }
        return t;
    }

    static int shade(int argb, float k) {
        int r = Math.min(255, (int) (((argb >> 16) & 255) * k)), g = Math.min(255, (int) (((argb >> 8) & 255) * k)), b = Math.min(255, (int) ((argb & 255) * k));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    static int[] frostTile16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int d = (x + y) & 15, d2 = (x - y + 32) % 11;
            double n = (((x * 73 + y * 151) * 2654435761L) >>> 28 & 15) / 15.0;      // small fixed grain
            int r = 168, g = 214, b = 240, a = 150;
            if (d == 3 || d == 4 || d == 11) { r = 232; g = 246; b = 255; a = 185; }   // main streaks
            else if (d2 == 0) { r = 206; g = 236; b = 252; a = 168; }                  // fine cross streaks
            r = (int) (r - n * 10); g = (int) (g - n * 8);
            t[y * 16 + x] = (a << 24) | (r << 16) | (g << 8) | b;
        }
        return t;
    }

    /** Wooden ladder: two side rails and four rungs on a transparent background. Original art. */
    static int[] ladderTile16() {
        int[] t = new int[256];
        int dark = 0xFF5A3A1E, mid = 0xFF8E5F35, light = 0xFFB98451;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = 0;
            if (x == 2 || x == 13) c = dark;
            else if (x == 3 || x == 12) c = mid;
            boolean rung = (y % 4 == 1 || y % 4 == 2) && x >= 2 && x <= 13;
            if (rung) c = (y % 4 == 1) ? light : mid;
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Scales a 16x16 icon into a cell; when overwrite is false only transparent pixels are filled. */
    static void paint16(int[] dst, int stride, int cx, int cy, int cell, int[] icon, boolean overwrite) {
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int i = (cy + y) * stride + cx + x;
            if (i < 0 || i >= dst.length) continue;
            if (!overwrite && (dst[i] >>> 24) != 0) continue;
            dst[i] = icon[(y * 16 / cell) * 16 + x * 16 / cell];
        }
    }

    /** Turns near-black pixels transparent with a soft ramp: brightness 0..40 -> alpha 0, 40..90 -> ramps up. */
    static void keyOutDark(int[] argb, int stride, int x0, int y0, int size) {
        for (int y = y0; y < y0 + size; y++) for (int x = x0; x < x0 + size; x++) {
            int i = y * stride + x;
            if (i < 0 || i >= argb.length) continue;
            int p = argb[i];
            int a = (p >>> 24) & 0xFF, r = (p >>> 16) & 0xFF, g = (p >>> 8) & 0xFF, b = p & 0xFF;
            int bright = Math.max(r, Math.max(g, b));
            int na = bright <= 40 ? 0 : (bright >= 90 ? a : a * (bright - 40) / 50);
            argb[i] = (na << 24) | (p & 0xFFFFFF);
        }
    }

    /** Nearest-neighbour copy of one square cell into another (sizes may differ). Only fills transparent target pixels. */
    static void copyCell(int[] src, int sStride, int sx, int sy, int sSize, int[] dst, int dStride, int dx, int dy, int dSize) {
        for (int y = 0; y < dSize; y++) for (int x = 0; x < dSize; x++) {
            int di = (dy + y) * dStride + dx + x;
            int si = (sy + y * sSize / dSize) * sStride + sx + x * sSize / dSize;
            if (di < 0 || di >= dst.length || si < 0 || si >= src.length) continue;
            if (((dst[di] >>> 24) & 0xFF) != 0) continue; // never paint over existing art
            dst[di] = src[si];
        }
    }

    /** Items that show their terrain sprite in the inventory (crops and sea plants). */
    static final int[] SPRITE_ITEMS = {158, 159, 160, 161, 165, 166, 167, 230, 231, 233, 234, 235, 238, 246, 247, 254};

    public static void fixItems(int[] argb, int w, int h) { fixItems(argb, w, h, null, 0, 0); }

    /**
     * Paints icons into item cells that only hold the atlas filler: drawn icons from {@link MarshintineItemIcons},
     * and crop / sea-plant sprites copied from the terrain atlas when its pixels are given.
     */
    public static void fixItems(int[] argb, int w, int h, int[] terrain, int tw, int th) {
        if (argb == null || w < 16 || h < 16) return;
        int cell = w / 16;
        for (int id = 1; id < 256; id++) {
            int[] icon = MarshintineItemIcons.icon16(id);
            if (icon == null) continue;
            int[] slot = MarshintineAtlasMap.itemSlot(id);
            int cx = slot[0] * cell, cy = slot[1] * cell;
            if (!isFiller(argb, w, cx, cy, 0, 0, cell)) continue;
            paint16(argb, w, cx, cy, cell, icon, true);
        }
        // Items above 255 (v0.1.6) borrow the never-shown cells of cube blocks: always paint their icons there
        for (int id = MarshintineAtlasMap.FIRST_EXTRA; id <= MarshintineAtlasMap.MAX_EXTRA; id++) {
            if (MarshintineItemRegistry.get(id) == null) continue;
            int[] icon = MarshintineItemIcons.icon16(id);
            if (icon == null) continue;
            int[] slot = MarshintineAtlasMap.itemSlot(id);
            int cx = slot[0] * cell, cy = slot[1] * cell;
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) argb[(cy + y) * w + cx + x] = 0;
            paint16(argb, w, cx, cy, cell, icon, true);
        }
        if (terrain != null && tw >= 16) {
            int tc = tw / 16;
            for (int id : SPRITE_ITEMS) {
                int[] slot = MarshintineAtlasMap.itemSlot(id);
                int cx = slot[0] * cell, cy = slot[1] * cell;
                if (!isFiller(argb, w, cx, cy, 0, 0, cell)) continue;
                int[] t = MarshintineAtlasMap.builtinTile(id, 0);
                for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) argb[(cy + y) * w + cx + x] = 0;
                copyCell(terrain, tw, t[0] * tc, t[1] * tc, tc, argb, w, cx, cy, cell);
            }
        }
    }

    /** Reads the terrain atlas next to an items atlas (for sprite items), or null. */
    public static int[][] readSiblingTerrain(java.nio.file.Path itemsAtlas) {
        try {
            java.awt.image.BufferedImage t = javax.imageio.ImageIO.read(itemsAtlas.resolveSibling("terrain_atlas.png").toFile());
            if (t == null) return null;
            int tw = t.getWidth(), th = t.getHeight();
            return new int[][]{t.getRGB(0, 0, tw, th, null, 0, tw), {tw, th}};
        } catch (Exception e) { return null; }
    }

    /** True when the cell is empty or only holds the atlas's dark purple filler (every pixel opaque and dark). */
    static boolean isFiller(int[] argb, int w, int cx, int cy, int fx, int fy, int cell) {
        int empty = 0, filler = 0, n = cell * cell;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int p = argb[(cy + y) * w + cx + x];
            int a = p >>> 24, r = (p >>> 16) & 0xFF, g = (p >>> 8) & 0xFF, b = p & 0xFF;
            if (a == 0) empty++;
            else if (a == 255 && r >= 25 && r <= 80 && g >= 20 && g <= 70 && b >= 35 && b <= 95 && b >= g) filler++;
        }
        return empty == n || filler == n;
    }
}
