package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.153 beds in sixteen colours and a Dyeable Bed that mixes any colour from dyes (like the Dyeable Candle), and
 * banner bedsheets: use a banner on a placed bed and its design is laid over the blanket (use it again with an empty
 * hand while sneaking to take the banner back). A placed bed remembers its colour and sheet by place (beds.txt), both
 * halves; the old Highland Bed stays heather-purple as it always was.
 */
public final class MarshintineBeds {
    private MarshintineBeds() {}

    /** The sixteen bed colours, in item order from 728. */
    public static final String[] NAMES = {"WHITE", "ORANGE", "MAGENTA", "LIGHT BLUE", "YELLOW", "LIME", "PINK", "GREY", "LIGHT GREY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"};
    public static final String[] KEYS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "grey", "light_grey", "cyan", "purple", "blue", "brown", "green", "red", "black"};
    public static final int[] RGB = {0xF4F1E8, 0xE0782A, 0xB848A8, 0x5A9AD8, 0xF2CC3A, 0x7CC23A, 0xEE98B8, 0x4E5258, 0x9EA0A2, 0x2A8C98, 0x7A3EB0, 0x34489E, 0x7A5032, 0x56702A, 0xA8302C, 0x1E1C22};
    public static final int HEATHER = 0x8E5AA8;   // the Highland Bed's own blanket

    public static boolean isBed(int id) { int i = id & 0xFFFF; return i == 29 || (i >= MarshintineBanners.FIRST_BED && i <= MarshintineBanners.DYEABLE_BED); }
    /** A bed item's blanket colour (its tag for the Dyeable Bed). */
    public static int rgbOf(int id, int tag) {
        int i = id & 0xFFFF;
        if (i == MarshintineBanners.DYEABLE_BED) return tag != 0 ? MarshintineLamps.rgbOfTag(tag) : 0xF4F1E8;
        if (i >= MarshintineBanners.FIRST_BED && i < MarshintineBanners.DYEABLE_BED) return RGB[i - MarshintineBanners.FIRST_BED];
        return HEATHER;
    }

    // ---- the blanket's picture ----------------------------------------------------------------------------------------
    /** The coloured beds' blanket tile (terrain tile 254): grey so it takes the bed's colour, painted in memory. */
    public static final int T_BLANKET = 254;
    public static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_BLANKET, blanket16()); }
    /**
     * A quilted wool blanket: diamond quilting sewn in darker lines with the wool puffed up between them (lit from the
     * top left), a little weave, a running stitch round the edge and a heavier hem at the bottom where it hangs.
     */
    static int[] blanket16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int u = Math.floorMod(x + y, 8), v = Math.floorMod(x - y, 8);   // diamond cells, 8 across
            double v0 = 214;
            if (u == 0 || v == 0) v0 = 168;                                   // the quilting seams
            else {
                double du = Math.min(u, 8 - u) / 4.0, dv = Math.min(v, 8 - v) / 4.0;
                v0 = 186 + 34 * Math.min(du, dv);                             // each diamond puffs up in its middle
                if (u == 1 || v == 1) v0 += 10;                               // light on the top-left slopes
                if (u == 7 || v == 7) v0 -= 12;                               // shade on the far ones
            }
            if (((x * 3 + y * 5) & 7) == 0) v0 -= 6;                         // the weave
            if ((y == 1 || y == 14) && x % 2 == 0) v0 = 150;                  // a running stitch
            if (y == 15) v0 = 140;                                            // the hem
            int g = (int) Math.max(0, Math.min(255, v0));
            t[y * 16 + x] = 0xFF000000 | g << 16 | g << 8 | g;
        }
        return t;
    }

    // ---- placed beds ------------------------------------------------------------------------------------------------
    /** By place: {blanket rgb, banner tag + 1 (0 = no sheet), the item it drops, its tag}. */
    static final Map<String, int[]> PLACED = new ConcurrentHashMap<>();
    static Path dir;
    static String key(int x, int y, int z) { return MarshintineStorage.dimension + ":" + x + "," + y + "," + z; }

    public static void open(Path realmDir) {
        PLACED.clear(); dir = MarshintineRealmLayout.dataDir(realmDir);   /* v0.1.174 data/ */
        if (dir == null) return;
        Path f = dir.resolve("beds.txt");
        if (!Files.isRegularFile(f)) return;
        try {
            for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = l.trim().split("\\|");
                if (p.length < 8) continue;
                try { PLACED.put(p[0] + ":" + p[1] + "," + p[2] + "," + p[3], new int[]{Integer.parseInt(p[4].replace("#", ""), 16), Integer.parseInt(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7])}); }
                catch (NumberFormatException ignored) { }
            }
        } catch (java.io.IOException ignored) { }
    }
    static void save() {
        if (dir == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, int[]> e : PLACED.entrySet()) {
            String[] k = e.getKey().split("[:,]"); int[] v = e.getValue();
            lines.add(k[0] + "|" + k[1] + "|" + k[2] + "|" + k[3] + "|" + MarshintineLamps.hex(v[0]).substring(1) + "|" + v[1] + "|" + v[2] + "|" + v[3]);
        }
        try { Files.createDirectories(dir); MarshintineRegionStorage.writeAtomic(dir.resolve("beds.txt"), lines); } catch (java.io.IOException ignored) { }
    }

    /** A bed was placed (both halves): remember its colour and what it drops. */
    public static void placed(int x, int y, int z, int hx, int hz, int id, int tag) {
        int i = id & 0xFFFF;
        if (i == 29) return;   // the Highland Bed needs no entry
        int[] v = {rgbOf(i, tag), 0, i, i == MarshintineBanners.DYEABLE_BED ? tag : 0};
        PLACED.put(key(x, y, z), v); PLACED.put(key(hx, y, hz), v.clone());
        save();
    }
    /** The blanket colour of the bed half at a place (the Highland Bed's heather when it has none). Safe from the mesher. */
    public static int blanketAt(int x, int y, int z) { int[] v = PLACED.get(key(x, y, z)); return v == null ? HEATHER : v[0]; }
    public static boolean hasEntry(int x, int y, int z) { return PLACED.containsKey(key(x, y, z)); }
    /** The banner tag laid on the bed at a place, or -1. */
    public static int sheetAt(int x, int y, int z) { int[] v = PLACED.get(key(x, y, z)); return v == null || v[1] == 0 ? -1 : v[1] - 1; }

    /** Lays a banner over the bed (both halves). True when it took it. */
    public static boolean laySheet(int x, int y, int z, int px, int pz, int bannerTag) {
        int[] a = PLACED.get(key(x, y, z));
        if (a == null) { a = new int[]{HEATHER, 0, 29, 0}; }
        if (a[1] != 0) return false;
        a[1] = bannerTag + 1; PLACED.put(key(x, y, z), a);
        int[] b = PLACED.get(key(px, y, pz)); if (b == null) b = a.clone(); b[1] = bannerTag + 1; PLACED.put(key(px, y, pz), b);
        save(); return true;
    }
    /** Takes the sheet off (both halves); the banner's tag, or -1. */
    public static int takeSheet(int x, int y, int z, int px, int pz) {
        int[] a = PLACED.get(key(x, y, z)); if (a == null || a[1] == 0) return -1;
        int t = a[1] - 1; a[1] = 0;
        int[] b = PLACED.get(key(px, y, pz)); if (b != null) b[1] = 0;
        save(); return t;
    }
    /** A bed half was broken: what it drops {id, tag} and the sheet's banner tag (-1 for none); the entries are forgotten. */
    public static int[] broken(int x, int y, int z, int px, int pz) {
        int[] v = PLACED.remove(key(x, y, z)); PLACED.remove(key(px, y, pz));
        save();
        if (v == null) return new int[]{29, 0, -1};
        return new int[]{v[2], v[3], v[1] - 1};
    }

    /**
     * Draws banner sheets over the beds near the player: the design laid along the bed from pillow to foot, over the
     * blanket's top and down its sides. dir: the bed's step from foot to head.
     */
    public static void render(MarshintineGameApp app, double px, double py, double pz, float light) {
        if (PLACED.isEmpty()) return;
        String pre = MarshintineStorage.dimension + ":";
        for (Map.Entry<String, int[]> e : PLACED.entrySet()) {
            int[] v = e.getValue(); if (v[1] == 0 || !e.getKey().startsWith(pre)) continue;
            String[] k = e.getKey().substring(pre.length()).split(",");
            int x, y, z; try { x = Integer.parseInt(k[0]); y = Integer.parseInt(k[1]); z = Integer.parseInt(k[2]); } catch (Exception ex) { continue; }
            if (Math.abs(x - px) > 48 || Math.abs(z - pz) > 48 || Math.abs(y - py) > 32) continue;
            int id = app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF;
            if (id != 29) continue;   // draw once per bed, from its foot
            int meta = app.chunkWorld.getMeta(x, y, z);
            int[] st = (meta & MarshintineBlockStates.BED_ORIENTED) != 0 ? MarshintineBlockStates.bedStep(meta) : new int[]{0, -1};
            drawSheet(x, y, z, st[0], st[1], v[1] - 1, light);
        }
    }

    /**
     * The sheet covers the whole bed, foot to head, with the pillow sitting on it (it lies just above the turned-down
     * strip, so that is hidden too), and hangs down all four sides past the frame. The banner runs along the bed, its
     * top at the pillow; on the sides the design's outer edge folds down, so the drape reads as the same cloth.
     */
    static void drawSheet(int x, int y, int z, int dx, int dz, int bannerTag, float light) {
        float top = y + 0.5625f + 0.006f, low = y + 0.10f;
        glPushMatrix();
        glTranslated(x + 0.5, 0, z + 0.5);
        float ang = dx == 1 ? 90 : dx == -1 ? -90 : dz == 1 ? 0 : 180;
        glRotatef(ang, 0, 1, 0);   // now +z runs from the foot towards the head
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, MarshintineBanners.texture(bannerTag));
        float e = 0.015f, z0 = -0.5f - e, z1 = 1.0f, hx = 0.5f + e;   // up to the turned-down strip, just proud of the bed; the white sheet carries on beyond it
        float fold = 0.14f;   // how much of the design's edge shows on each drape
        float side = light * 0.80f, end = light * 0.72f;
        glBegin(GL_QUADS);
        glColor3f(light, light, light);   // the top: the banner's foot (v=1) at the bed's foot, its top (v=0) under the pillow
        glTexCoord2f(0, 1); glVertex3f(-hx, top, z0); glTexCoord2f(1, 1); glVertex3f(hx, top, z0);
        glTexCoord2f(1, 0); glVertex3f(hx, top, z1); glTexCoord2f(0, 0); glVertex3f(-hx, top, z1);
        glColor3f(side, side, side);      // the left drape: the design's left edge folding down
        glTexCoord2f(fold, 1); glVertex3f(-hx, top, z0); glTexCoord2f(fold, 0); glVertex3f(-hx, top, z1);
        glTexCoord2f(0, 0); glVertex3f(-hx, low, z1); glTexCoord2f(0, 1); glVertex3f(-hx, low, z0);
        glTexCoord2f(1 - fold, 0); glVertex3f(hx, top, z1); glTexCoord2f(1 - fold, 1); glVertex3f(hx, top, z0);   // the right drape
        glTexCoord2f(1, 1); glVertex3f(hx, low, z0); glTexCoord2f(1, 0); glVertex3f(hx, low, z1);
        glColor3f(end, end, end);         // the foot end, and the head end behind the pillow
        glTexCoord2f(0, 1 - fold * 0.5f); glVertex3f(-hx, top, z0); glTexCoord2f(1, 1 - fold * 0.5f); glVertex3f(hx, top, z0);
        glTexCoord2f(1, 1); glVertex3f(hx, low, z0); glTexCoord2f(0, 1); glVertex3f(-hx, low, z0);
        glEnd();
        glDisable(GL_TEXTURE_2D);
        glPopMatrix();
    }

    /** The coloured bed nearest a dye's colour. */
    public static int nearestBed(int rgb) {
        int best = 0; long bd = Long.MAX_VALUE;
        for (int i = 0; i < RGB.length; i++) {
            int r = (RGB[i] >> 16 & 255) - (rgb >> 16 & 255), g = (RGB[i] >> 8 & 255) - (rgb >> 8 & 255), b = (RGB[i] & 255) - (rgb & 255);
            long d = 2L * r * r + 4L * g * g + 3L * b * b;
            if (d < bd) { bd = d; best = i; }
        }
        return MarshintineBanners.FIRST_BED + best;
    }
    /** Shapeless: any bed (but the Dyeable one) and one dye give the bed of the nearest colour; a White Bed and Beeswax give a Dyeable Bed. */
    public static int[] recolour(int[] grid) {
        int bed = -1, dye = -1, wax = -1, n = 0;
        for (int i = 0; i < grid.length; i++) {
            int id = grid[i] & 0xFFFF; if (id == 0) continue; n++;
            if (id == 29 || (id >= MarshintineBanners.FIRST_BED && id < MarshintineBanners.DYEABLE_BED)) { if (bed >= 0) return null; bed = i; }
            else if (id == 655) wax = i;
            else if (MarshintineDyes.rgb(id) >= 0) dye = i;
            else return null;
        }
        if (n != 2 || bed < 0) return null;
        if (wax >= 0) return (grid[bed] & 0xFFFF) == MarshintineBanners.FIRST_BED ? new int[]{MarshintineBanners.DYEABLE_BED, 1} : null;
        if (dye >= 0) return new int[]{nearestBed(MarshintineDyes.rgb(grid[dye])), 1};
        return null;
    }

    /** A Dyeable Bed's colour shown on its picture in a slot. */
    public static void swatch(BetaMenuSystem menu, int x, int y, int sz, int id, int tag) {
        if ((id & 0xFFFF) != MarshintineBanners.DYEABLE_BED || tag == 0) return;
        int c = rgbOf(id, tag);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
        org.lwjgl.opengl.GL11.glColor3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        menu.fillRect(x + sz * 5 / 16, y + sz * 7 / 16, Math.max(1, sz * 10 / 16), Math.max(1, sz * 5 / 16));
        org.lwjgl.opengl.GL11.glColor3f(1f, 1f, 1f);
    }

    /** Crafting the Dyeable Bed with dyes mixes its colour, as with the Dyeable Candle. {id, count, tag} or null. */
    public static int[] dyeCraft(int[] grid, int[] tags) {
        int bed = -1; List<Integer> dyes = new ArrayList<>();
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] == 0) continue;
            if ((grid[i] & 0xFFFF) == MarshintineBanners.DYEABLE_BED) { if (bed >= 0) return null; bed = i; }
            else if (MarshintineDyes.rgb(grid[i]) >= 0) dyes.add(grid[i]);   // the dye items: mix reads their colours
            else return null;
        }
        if (bed < 0 || dyes.isEmpty() || dyes.size() > 8) return null;
        int t = tags == null ? 0 : tags[bed];
        int[] all = new int[dyes.size()]; for (int i = 0; i < all.length; i++) all[i] = dyes.get(i);
        return new int[]{MarshintineBanners.DYEABLE_BED, 1, MarshintineLamps.mix(t, all)};
    }
}
