package xyz.etworks.marshintine;

import java.util.*;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.191 "Cozy IV": homes worth building. Croft furniture, all flattened models that turn to face you:
 * <ul>
 *   <li><b>Croft Chair</b> and <b>Milking Stool</b>: use one with an empty hand to sit down; sneak to get up.</li>
 *   <li><b>Croft Table</b>: a sturdy plank table (plates, pots and kettles can go on it).</li>
 *   <li><b>Wall Shelf</b>: a plank shelf on brackets with jars, a pot and a few books on it.</li>
 *   <li><b>Stone Fireplace</b>: a fieldstone hearth with a fire burning in it and a mantel shelf. It lights and warms
 *       the room like the Croft Stove, smokes from its top, and heats a pot or kettle stood on its hearthstone (on top).</li>
 *   <li><b>Window Box</b>: a planter of heather and roses.</li>
 *   <li><b>Bunting</b>: a string of little cloth flags hung along the top of a block, lifting in the breeze.</li>
 *   <li><b>Braided Rug</b>: a big round rag rug in heather and moss stripes, flat on the floor and walked over.</li>
 * </ul>
 */
public final class MarshintineHome {
    private MarshintineHome() {}

    public static final int CHAIR = 1213, STOOL = 1214, TABLE = 1215, SHELF = 1216, FIREPLACE = 1217, WINDOW_BOX = 1218, BUNTING = 1219, RUG = 1220;
    public static final int FIRST = 1213, LAST = 1220;
    public static final int T_WOOD = 461, T_STONE = 462, T_WEAVE = 463, T_CLOTH = 464, TILE_FIRST = 461, TILE_LAST = 464;
    static final int SOLID = 195, OPEN = 230, LAMP = 58, SLATE = 3, PLANKS = 10, STICK = 12, WOOL = 30, COBBLE = 171, CAMPFIRE = 72, ROSE = 9, HEATHER = 100, CLAY = 168;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isModel(int id) { return owns(id); }
    public static boolean seat(int id) { return id == CHAIR || id == STOOL; }
    /** How high you sit on a chair or stool (blocks above its floor). */
    public static double seatHeight(int id) { return id == CHAIR ? 0.5 : 0.44; }

    static final String[][] DEFS = {
            {"croft_chair", "CROFT CHAIR", "Craft: Planks in an L with two Sticks for legs. Use it with an empty hand to sit; sneak to stand"},
            {"milking_stool", "MILKING STOOL", "Craft: three Planks over two Sticks. Use it with an empty hand to sit; sneak to stand"},
            {"croft_table", "CROFT TABLE", "Craft: three Planks over two rows of Sticks. Set plates, pots and kettles on it"},
            {"wall_shelf", "WALL SHELF", "Craft: a Plank, a Stick and a Plank in a row. A shelf of jars, a pot and books"},
            {"stone_fireplace", "STONE FIREPLACE", "Craft: eight Cobblestone round a Highland Campfire. Lights and warms the room, and heats a pot or kettle stood on top"},
            {"window_box", "WINDOW BOX", "Craft: a Plank, a Wild Rose, a Heather Fern and a Plank in a row. A planter of heather and roses"},
            {"bunting", "BUNTING", "Craft: a Stick, two Heather Wool and a Stick in a row, for four. Hangs along the top of a block"},
            {"braided_rug", "BRAIDED RUG", "Craft: three Heather Wool in a row with Sea Clay over the middle, for two. A big round rag rug you walk over"}};
    static final int[] CARRIER = {SOLID, SOLID, SOLID, SOLID, LAMP, SOLID, OPEN, OPEN};
    static final int[] TOP = {T_WOOD, T_WOOD, T_WOOD, T_WOOD, T_STONE, T_WOOD, T_CLOTH, T_WEAVE};

    static void register() {
        for (int i = 0; i < DEFS.length; i++)
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(FIRST + i, DEFS[i][0], DEFS[i][1], CARRIER[i], TOP[i], TOP[i], TOP[i], DEFS[i][2],
                    MarshintineFlatBlocks.SHAPE_CUBE, false, FIRST + i == FIREPLACE ? SLATE : CARRIER[i] == OPEN ? OPEN : SOLID, FIRST + i == FIREPLACE ? SLATE : CARRIER[i] == OPEN ? WOOL : PLANKS, 0));
    }

    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{PLANKS, 0, 0, PLANKS, PLANKS, PLANKS, STICK, 0, STICK})) return new int[]{CHAIR, 1};
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{0, 0, PLANKS, PLANKS, PLANKS, PLANKS, STICK, 0, STICK})) return new int[]{CHAIR, 1};
        if (h == 2 && w == 3 && Arrays.equals(p, new int[]{PLANKS, PLANKS, PLANKS, STICK, 0, STICK})) return new int[]{STOOL, 1};
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{PLANKS, PLANKS, PLANKS, STICK, 0, STICK, STICK, 0, STICK})) return new int[]{TABLE, 1};
        if (h == 1 && w == 3 && Arrays.equals(p, new int[]{PLANKS, STICK, PLANKS})) return new int[]{SHELF, 2};
        if (h == 3 && w == 3 && p[4] == CAMPFIRE) { boolean ring = true; for (int i = 0; i < 9; i++) if (i != 4 && p[i] != COBBLE) ring = false; if (ring) return new int[]{FIREPLACE, 1}; }
        if (h == 1 && w == 4) return null;
        if (h == 2 && w == 3 && Arrays.equals(p, new int[]{0, CLAY, 0, WOOL, WOOL, WOOL})) return new int[]{RUG, 2};
        if (h == 1 && w == 3 && Arrays.equals(p, new int[]{STICK, WOOL, STICK})) return new int[]{BUNTING, 4};
        if (h == 2 && w == 2 && Arrays.equals(p, new int[]{ROSE, HEATHER, PLANKS, PLANKS})) return new int[]{WINDOW_BOX, 1};
        return null;
    }

    // ---- models (drawn facing -z, turned by MarshintineCozy.turn) ----------------------------------------------------
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }
    static final float[] OAK = {0.78f, 0.56f, 0.34f}, DARK = {0.55f, 0.38f, 0.22f}, STONE = {0.78f, 0.76f, 0.72f}, SOOT = {0.32f, 0.3f, 0.3f}, WHITE = {1, 1, 1};
    public static List<float[]> parts(int id, int meta) {
        List<float[]> l = new ArrayList<>();
        int W = T_WOOD;
        switch (id) {
            case CHAIR -> {
                for (float[] g : new float[][]{{3, 3}, {11.6f, 3}, {3, 11.6f}, {11.6f, 11.6f}}) l.add(p(g[0], 0, g[1], g[0] + 1.4f, 7.2f, g[1] + 1.4f, W, DARK, 1f));
                l.add(p(2.6f, 7.2f, 2.6f, 13.4f, 8.4f, 13.4f, W, OAK, 1.05f));   // the seat
                l.add(p(3, 8.4f, 11.6f, 4.4f, 17.5f, 13f, W, DARK, 1f)); l.add(p(11.6f, 8.4f, 11.6f, 13f, 17.5f, 13f, W, DARK, 1f));   // back posts
                for (float y : new float[]{11f, 13.6f, 16.2f}) l.add(p(4.4f, y, 11.9f, 11.6f, y + 1.1f, 12.7f, W, OAK, 0.95f));   // three back rails
                l.add(p(4.4f, 2.4f, 3.4f, 11.6f, 3.2f, 4.2f, W, DARK, 0.9f)); l.add(p(4.4f, 2.4f, 11.9f, 11.6f, 3.2f, 12.7f, W, DARK, 0.9f));   // stretchers
            }
            case STOOL -> {
                for (float[] g : new float[][]{{4.2f, 4.2f}, {10.6f, 4.2f}, {7.4f, 11.2f}}) l.add(p(g[0], 0, g[1], g[0] + 1.3f, 6.4f, g[1] + 1.3f, W, DARK, 1f));
                MarshintineLarder.oct(l, 3.2f, 6.4f, 3.2f, 12.8f, 7.6f, 12.8f, 2.6f, W, OAK, 1.05f);   // round seat
            }
            case TABLE -> {
                for (float[] g : new float[][]{{1.2f, 1.2f}, {13.2f, 1.2f}, {1.2f, 13.2f}, {13.2f, 13.2f}}) l.add(p(g[0], 0, g[1], g[0] + 1.6f, 14.2f, g[1] + 1.6f, W, DARK, 1f));
                l.add(p(2.8f, 12.4f, 1.4f, 13.2f, 14.2f, 2.4f, W, DARK, 0.92f)); l.add(p(2.8f, 12.4f, 13.6f, 13.2f, 14.2f, 14.6f, W, DARK, 0.92f));   // aprons
                l.add(p(0, 14.2f, 0, 16, 16, 16, W, OAK, 1.06f));   // the top
            }
            case SHELF -> {
                l.add(p(0.5f, 7f, 10.5f, 15.5f, 8.2f, 16f, W, OAK, 1.05f));   // the board, against the back
                for (float x : new float[]{2.5f, 12.3f}) { l.add(p(x, 4f, 14.6f, x + 1.2f, 7f, 16f, W, DARK, 0.95f)); l.add(p(x, 5.2f, 13.4f, x + 1.2f, 7f, 14.6f, W, DARK, 0.9f)); }   // brackets
                l.add(p(1.4f, 8.2f, 12f, 4.6f, 12.4f, 15.2f, MarshintineCozy.T_CUP, new float[]{0.72f, 0.86f, 0.8f}, 1f));   // a jar
                l.add(p(1.6f, 12.4f, 12.2f, 4.4f, 13f, 15f, W, DARK, 1f));
                l.add(p(5.6f, 8.2f, 12.4f, 8.6f, 11f, 15.4f, MarshintineCozy.T_CUP, new float[]{0.86f, 0.55f, 0.4f}, 1f));   // a pot
                float[][] books = {{9.4f, 0.55f, 0.18f, 0.18f}, {10.6f, 0.22f, 0.35f, 0.55f}, {11.8f, 0.25f, 0.45f, 0.25f}, {13f, 0.6f, 0.45f, 0.2f}};
                int k = 0; for (float[] b : books) { float hgt = 4.2f + (k++ % 2) * 0.8f; l.add(p(b[0], 8.2f, 11.4f, b[0] + 1.1f, 8.2f + hgt, 15.6f, MarshintineCozy.T_BRASS, new float[]{b[1], b[2], b[3]}, 0.8f)); }
            }
            case FIREPLACE -> {
                int S = T_STONE;
                l.add(p(0, 0, 3, 16, 1.2f, 16, S, STONE, 0.92f));   // the hearthstone
                l.add(p(0, 1.2f, 3, 3.2f, 13, 16, S, STONE, 1f)); l.add(p(12.8f, 1.2f, 3, 16, 13, 16, S, STONE, 1f));   // the cheeks
                l.add(p(3.2f, 1.2f, 13, 12.8f, 13, 16, S, SOOT, 0.7f));   // the sooty back
                l.add(p(3.2f, 9.4f, 3, 12.8f, 13, 6, S, STONE, 0.96f));   // the lintel
                l.add(p(-0.6f, 13, 1.6f, 16.6f, 14.4f, 16, W, DARK, 1f));   // the mantel shelf
                l.add(p(0.5f, 14.4f, 4, 15.5f, 16, 16, S, STONE, 1f));   // the chimney breast's start
                l.add(p(4.4f, 1.2f, 6.5f, 11.6f, 2.2f, 10.5f, W, DARK, 0.6f)); l.add(p(5, 2.2f, 7.2f, 11, 3f, 9.8f, W, OAK, 0.7f));   // the logs
                l.add(p(4f, 2.2f, 8.4f, 12f, 9.2f, 8.6f, MarshintineLarder.T_FIRE, WHITE, 1.3f));   // the fire
                l.add(p(7.9f, 2.2f, 5f, 8.1f, 8.6f, 12f, MarshintineLarder.T_FIRE, WHITE, 1.2f));
                l.add(p(1.8f, 14.4f, 2.2f, 3.2f, 15.8f, 3.6f, MarshintineCozy.T_BRASS, new float[]{0.9f, 0.75f, 0.4f}, 1f));   // a candlestick on the mantel
            }
            case WINDOW_BOX -> {
                l.add(p(0.5f, 0, 9.5f, 15.5f, 5.6f, 15.8f, W, OAK, 1f)); l.add(p(0.5f, 5f, 9.2f, 15.5f, 6f, 10.2f, W, DARK, 0.9f));
                l.add(p(1.2f, 4.6f, 10.2f, 14.8f, 5.2f, 15.2f, T_STONE, new float[]{0.45f, 0.32f, 0.22f}, 0.8f));   // soil
                for (int i = 0; i < 6; i++) { float x = 1.8f + i * 2.25f; boolean rose = i % 2 == 0; float hgt = rose ? 9.5f : 8f;
                    l.add(p(x + 0.5f, 5.2f, 12.2f, x + 0.9f, hgt, 12.6f, W, new float[]{0.3f, 0.55f, 0.25f}, 1f));
                    l.add(p(x, hgt - 1.6f, 11.6f, x + 1.4f, hgt, 13.2f, T_CLOTH, rose ? new float[]{0.86f, 0.2f, 0.3f} : new float[]{0.66f, 0.42f, 0.78f}, 1f));
                    l.add(p(x - 0.3f, 6.2f, 11.4f, x + 1.7f, 7.2f, 13.4f, T_CLOTH, new float[]{0.32f, 0.58f, 0.3f}, 0.9f)); }
            }
            case BUNTING -> {
                l.add(p(0, 14.6f, 7.8f, 16, 15f, 8.2f, T_CLOTH, new float[]{0.9f, 0.88f, 0.8f}, 0.9f));   // the cord
                float[][] cols = {{0.85f, 0.2f, 0.25f}, {0.25f, 0.45f, 0.85f}, {0.95f, 0.85f, 0.3f}, {0.3f, 0.65f, 0.35f}};
                for (int i = 0; i < 4; i++) { float x = 0.8f + i * 4f; float[] c = cols[(i + (meta >> 2 & 3)) % 4];
                    for (int r = 0; r < 4; r++) { float w = 2.8f - r * 0.7f; l.add(p(x + (2.8f - w) / 2, 14.6f - (r + 1) * 1.3f, 7.9f, x + (2.8f + w) / 2, 14.6f - r * 1.3f, 8.1f, T_CLOTH, c, 1f - r * 0.04f)); } }
            }
            default -> {   // the rug: rings of colour in a rounded slab, a hair high
                float[][] rings = {{0.5f, 0.52f, 0.36f, 0.62f}, {2.2f, 0.36f, 0.5f, 0.3f}, {3.8f, 0.72f, 0.58f, 0.42f}, {5.4f, 0.45f, 0.3f, 0.55f}, {7f, 0.8f, 0.75f, 0.62f}};
                int k = 0; for (float[] r : rings) { MarshintineLarder.oct(l, r[0], 0, r[0], 16 - r[0], 0.6f + k * 0.04f, 16 - r[0], 4.5f - k * 0.6f, T_WEAVE, new float[]{r[1], r[2], r[3]}, 1f); k++; }
            }
        }
        return MarshintineCozy.turn(l, meta & 3);
    }

    // ---- pictures ------------------------------------------------------------------------------------------------------
    public static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_WOOD -> { float grain = (float) Math.sin((v * 22 + fbm(u, v, 3, 12, 9701, 3) * 4) * Math.PI); int c = mul(0xFFFFFFFF, 0.82f + grain * 0.06f + fbm(u, v, 6, 6, 9703, 2) * 0.1f); if (((int) (v * 4)) != ((int) ((v - 1f / S) * 4)) ) c = mul(c, 0.72f); yield c; }   // boards with seams
                case T_STONE -> { float m = fbm(u, v, 4, 4, 9705, 3); float cell = vnoise(u, v, 5, 5, 9707); int c = mul(0xFFFFFFFF, 0.74f + m * 0.24f); if (Math.abs(cell - 0.5f) < 0.035f) c = mul(c, 0.66f); yield c; }   // fieldstones with mortar
                case T_WEAVE -> { float b = (float) Math.sin(u * S * Math.PI * 0.5) * (float) Math.sin(v * S * Math.PI * 0.5); yield mul(0xFFFFFFFF, 0.86f + b * 0.1f + (rnd(x, y, 9709) - 0.5f) * 0.06f); }
                default -> mul(0xFFFFFFFF, 0.9f + fbm(u, v, 8, 8, 9711, 2) * 0.1f);
            };
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
    }
    /** Icons: the model drawn from the front, three quarters up (a simple orthographic projection of its parts). */
    public static int[] iconAt(int id, int S) { return iconFromParts(parts(id, 2), S, (tile, size) -> tile >= TILE_FIRST && tile <= TILE_LAST ? face(tile, size) : MarshintineCozy.face(tile, size)); }
    /** v0.1.195: draws any model's parts (turned to face +z) as an icon; faces gives a tile's picture. */
    public static int[] iconFromParts(List<float[]> parts, int S, java.util.function.BiFunction<Integer, Integer, int[]> faces) {
        int[] t = new int[S * S]; float[] zb = new float[S * S]; Arrays.fill(zb, -1e9f);
        float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f;
        for (float[] q : parts) { minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[3]); minY = Math.min(minY, q[1] * 0.8f + (16 - q[5]) * 0.3f); maxY = Math.max(maxY, q[4] * 0.8f + (16 - q[2]) * 0.3f); }
        float span = Math.max(maxX - minX, maxY - minY) * 1.08f, cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        for (float[] q : parts) {
            int tile = (int) q[6]; int[] tex = tile == MarshintineLarder.T_FIRE ? null : faces.apply(tile, 16);
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                float wx = cx + ((x + 0.5f) / S - 0.5f) * span, wy = cy + (0.5f - (y + 0.5f) / S) * span;
                if (wx < q[0] || wx > q[3]) continue;
                float fy0 = q[1] * 0.8f + (16 - q[5]) * 0.3f, fy1 = q[4] * 0.8f + (16 - q[5]) * 0.3f, ty1 = q[4] * 0.8f + (16 - q[2]) * 0.3f;
                float depth, shadeK;
                if (wy >= fy0 && wy <= fy1) { depth = q[5]; shadeK = 0.82f; }
                else if (wy > fy1 && wy <= ty1) { depth = q[5] - (wy - fy1) / 0.3f; shadeK = 1.0f; }
                else continue;
                if (depth < zb[y * S + x]) continue;
                int tx = tex == null ? 0xFFFFE090 : tex[((int) (wy * 4) & 15) * 16 + ((int) (wx * 4) & 15)];
                if ((tx >>> 24) == 0) continue;
                zb[y * S + x] = depth;
                t[y * S + x] = 0xFF000000 | (cl(((tx >> 16) & 255) * q[7] * shadeK) << 16) | (cl(((tx >> 8) & 255) * q[8] * shadeK) << 8) | cl((tx & 255) * q[9] * shadeK);
            }
        }
        outline(t, S);
        return t;
    }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
}
