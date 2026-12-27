package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.152 leather armour that looks and feels like Minecraft's.
 *
 * <p>As in Minecraft, every leather picture comes in two parts: a <b>base</b> in shades of grey, which takes the dye
 * colour (plain leather is Minecraft's own brown, #A06540), and an <b>overlay</b> drawn over it untinted, for the parts
 * that never take dye (laces, buckles, the darker trim). There are four item pictures (16 x 16) and two armour layers
 * (64 x 32, Minecraft's armour layout: layer 1 for the helmet, chestplate and boots, layer 2 for the leggings).
 *
 * <p>The pictures here are original, painted in code. A resource pack in Minecraft's layout (a folder or a .zip under
 * {@code resourcepacks/} in the game folder, holding {@code assets/minecraft/textures/item/leather_*.png} and
 * {@code assets/minecraft/textures/models/armor/leather_layer_*.png}) replaces them: each file found is used instead.
 *
 * <p>Worn armour (on the inventory figure and on armour stands) is drawn as textured boxes with Minecraft's box layout.
 */
public final class MarshintineLeatherArt {
    private MarshintineLeatherArt() {}

    public static final int PLAIN = 0x8E5236;   /* undyed: a deep saddle brown */
    static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    /** Pictures: [piece] base and overlay (16 x 16, ARGB); armour layers 1 and 2, base and overlay (64 x 32). */
    static int[][] itemBase = new int[4][], itemOver = new int[4][];
    static int[] layer1, layer1Over, layer2, layer2Over;
    /** Where each picture came from, for the log and the tests ("painted" or a pack's name). */
    public static String source = "painted";
    static boolean ready;

    // ---- loading -----------------------------------------------------------------------------------------------------
    /** Paints the originals, then takes whatever a resource pack in the game folder offers in their place. */
    public static synchronized void load(Path gameRoot) {
        for (int i = 0; i < 4; i++) { itemBase[i] = paintItemBase(i); itemOver[i] = paintItemOver(i); }
        layer1 = paintLayer(1, false); layer1Over = paintLayer(1, true); layer2 = paintLayer(2, false); layer2Over = paintLayer(2, true);
        source = "painted";
        if (gameRoot != null) {
            Path packs = gameRoot.resolve("resourcepacks");
            if (Files.isDirectory(packs)) {
                try (var list = Files.list(packs)) {
                    for (Path p : (Iterable<Path>) list.sorted()::iterator) if (takeFrom(p)) { source = p.getFileName().toString(); break; }
                } catch (Exception ignored) { }
            }
        }
        ready = true;
        ICONS.clear(); glDirty = true;
    }
    static void ensure() { if (!ready) load(null); }

    /** Reads leather pictures from a pack folder or zip; true when any was found. */
    static boolean takeFrom(Path pack) {
        boolean any = false;
        String item = "assets/minecraft/textures/item/", armor = "assets/minecraft/textures/models/armor/";
        try {
            ZipFile zip = Files.isRegularFile(pack) && pack.toString().toLowerCase().endsWith(".zip") ? new ZipFile(pack.toFile()) : null;
            if (zip == null && !Files.isDirectory(pack)) return false;
            try {
                for (int i = 0; i < 4; i++) {
                    int[] b = read(pack, zip, item + "leather_" + PIECES[i] + ".png", 16, 16), o = read(pack, zip, item + "leather_" + PIECES[i] + "_overlay.png", 16, 16);
                    if (b != null) { itemBase[i] = b; any = true; }
                    if (o != null) { itemOver[i] = o; any = true; }
                }
                int[] t;
                if ((t = read(pack, zip, armor + "leather_layer_1.png", 64, 32)) != null) { layer1 = t; any = true; }
                if ((t = read(pack, zip, armor + "leather_layer_1_overlay.png", 64, 32)) != null) { layer1Over = t; any = true; }
                if ((t = read(pack, zip, armor + "leather_layer_2.png", 64, 32)) != null) { layer2 = t; any = true; }
                if ((t = read(pack, zip, armor + "leather_layer_2_overlay.png", 64, 32)) != null) { layer2Over = t; any = true; }
            } finally { if (zip != null) zip.close(); }
        } catch (Exception e) { return any; }
        return any;
    }

    /** One picture from a pack, scaled to w x h by nearest pixel (packs may be higher resolution); null when absent. */
    static int[] read(Path pack, ZipFile zip, String name, int w, int h) {
        try {
            BufferedImage img;
            if (zip != null) { ZipEntry e = zip.getEntry(name); if (e == null) return null; try (InputStream in = zip.getInputStream(e)) { img = ImageIO.read(in); } }
            else { Path f = pack.resolve(name); if (!Files.isRegularFile(f)) return null; img = ImageIO.read(f.toFile()); }
            if (img == null) return null;
            int[] out = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out[y * w + x] = img.getRGB(x * img.getWidth() / w, y * img.getHeight() / h);
            return out;
        } catch (Exception e) { return null; }
    }

    // ---- the painted originals ---------------------------------------------------------------------------------------
    static double n(int x, int y, int s) { long h = MarshintineNoise.hash(0x1EA7L + s, x, y); return ((h >>> 11) & 0xFFFF) / 65535.0; }
    static int grey(int v, int a) { v = Math.max(0, Math.min(255, v)); return (a << 24) | (v << 16) | (v << 8) | v; }
    static int rgb(int r, int g, int b) { return 0xFF000000 | (Math.max(0, Math.min(255, r)) << 16) | (Math.max(0, Math.min(255, g)) << 8) | Math.max(0, Math.min(255, b)); }
    static final int LACE = rgb(66, 42, 26), LACE_HI = rgb(98, 66, 40), BUCKLE = rgb(176, 178, 184), BUCKLE_LO = rgb(116, 118, 126);
    /* v0.1.153 reinforced leather: undyed straps and riveted steel fittings over dyeable leather panels */
    static final int STRAP = rgb(58, 34, 24), STRAP_HI = rgb(88, 54, 36), STEEL_HI = rgb(226, 228, 232), STEEL = rgb(172, 174, 182), STEEL_LO = rgb(104, 106, 116);

    /** The four item shapes, as rows of 16 characters ('#' leather, '.' empty). */
    static final String[][] SHAPES = {
            {"................", "................", "................", "....########....", "...##########...", "..############..", "..############..", "..####....####..",
             "..###......###..", "..###......###..", "..##........##..", "................", "................", "................", "................", "................"},
            {"................", "..####....####..", ".######..######.", ".##############.", ".##############.", ".###.#######.##.", ".###.#######.##.", "..##.#######.#..",
             "....########....", "....########....", "....########....", "....########....", "....########....", "....########....", "................", "................"},
            {"................", "................", "...##########...", "...##########...", "...##########...", "...####..####...", "...####..####...", "...####..####...",
             "...####..####...", "...###....###...", "...###....###...", "...###....###...", "...###....###...", "...###....###...", "................", "................"},
            {"................", "................", "................", "................", "................", "..###.....###...", "..###.....###...", "..###.....###...",
             "..###.....###...", "..###.....###...", "..#####...#####.", ".######..######.", ".######..######.", "................", "................", "................"}};

    static boolean in(int piece, int x, int y) { return x >= 0 && x < 16 && y >= 0 && y < 16 && SHAPES[piece][y].charAt(x) == '#'; }

    /** Seams pressed into the leather (they take the dye, only darker): panels, quilting and the crown seam. */
    static boolean seam(int piece, int x, int y) {
        return switch (piece) {
            case 0 -> (x == 7 || x == 8) && y >= 3 && y <= 5;
            case 1 -> (y >= 8 && y <= 12 && x >= 5 && x <= 10 && (x + y) % 3 == 0) || (y == 4 && (x == 3 || x == 12));
            case 2 -> (y == 6 && (x == 4 || x == 11)) || (x == 7 && y >= 3 && y <= 4) || (x == 8 && y >= 3 && y <= 4);
            default -> y == 9 && (x == 3 || x == 11);
        };
    }

    /** Base: dark, rich grey leather (so dyes stay deep), lit from the top left, darker at its edges, with grain and seams. */
    static int[] paintItemBase(int piece) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            if (!in(piece, x, y)) continue;
            boolean edge = !in(piece, x - 1, y) || !in(piece, x + 1, y) || !in(piece, x, y - 1) || !in(piece, x, y + 1);
            boolean shadow = !in(piece, x + 1, y) || !in(piece, x, y + 1);
            int v = (int) (210 - y * 2.4 - (edge ? (shadow ? 96 : 58) : 0));   /* v0.1.153 crisp: no grain */
            if (!edge && (!in(piece, x - 1, y - 1) || !in(piece, x, y - 1) || !in(piece, x - 1, y))) v += 22;   // a lit rim along the top and left
            if (seam(piece, x, y)) v -= 46;
            t[y * 16 + x] = grey(v, 255);
        }
        return t;
    }

    static void put(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }
    /** A round rivet: a bright head over its shadow. */
    static void rivet(int[] t, int x, int y) { put(t, x, y, STEEL_HI); put(t, x, y + 1, STEEL_LO); }

    /** Overlay: what never takes dye: riveted steel fittings, undyed straps, buckles and soles. */
    static int[] paintItemOver(int piece) {
        int[] t = new int[256];
        switch (piece) {
            case 0 -> {   // helmet: a steel brow band with rivets, a riveted crown ridge, laced cheek guards
                for (int x = 2; x <= 13; x++) if (in(0, x, 7)) put(t, x, 7, x == 2 || x == 13 ? STEEL_LO : STEEL);
                for (int x = 3; x <= 12; x++) if (in(0, x, 6)) put(t, x, 6, (x % 3 == 0) ? STEEL_HI : t[6 * 16 + x]);
                put(t, 7, 3, STEEL_HI); put(t, 8, 3, STEEL); put(t, 7, 4, STEEL_LO);
                for (int y = 8; y <= 9; y++) { put(t, 3, y, STRAP); put(t, 12, y, STRAP); }
                put(t, 3, 10, STEEL); put(t, 12, 10, STEEL);
            }
            case 1 -> {   // chestplate: steel-trimmed pauldrons, a strap across the chest with its buckle, the belt
                for (int x = 2; x <= 5; x++) { put(t, x, 1, STEEL_HI); put(t, 10 + (x - 2), 1, STEEL_HI); }
                put(t, 1, 2, STEEL_LO); put(t, 14, 2, STEEL_LO);
                rivet(t, 2, 3); rivet(t, 13, 3);
                for (int i = 0; i < 6; i++) put(t, 5 + i, 4 + i, (i & 1) == 0 ? STRAP : STRAP_HI);   // the cross strap
                put(t, 7, 6, STEEL_HI); put(t, 8, 6, STEEL); put(t, 8, 7, STEEL_LO);                   // its buckle
                for (int x = 4; x <= 11; x++) put(t, x, 12, STRAP);
                put(t, 7, 12, BUCKLE); put(t, 8, 12, BUCKLE); put(t, 8, 13, BUCKLE_LO);
            }
            case 2 -> {   // leggings: the belt with a steel buckle, riveted knee plates
                for (int x = 3; x <= 12; x++) put(t, x, 2, STRAP);
                put(t, 7, 2, STEEL_HI); put(t, 8, 2, STEEL); put(t, 8, 3, STEEL_LO);
                put(t, 4, 3, STEEL_HI); put(t, 11, 3, STEEL_HI);
                for (int x = 3; x <= 5; x++) { put(t, x, 9, STEEL_HI); put(t, x, 10, STEEL_LO); }
                for (int x = 10; x <= 12; x++) { put(t, x, 9, STEEL_HI); put(t, x, 10, STEEL_LO); }
                put(t, 4, 9, STEEL);   put(t, 11, 9, STEEL);
            }
            default -> {  // boots: steel toe caps, strapped and riveted cuffs, dark soles
                for (int x = 1; x <= 6; x++) put(t, x, 12, STRAP);
                for (int x = 9; x <= 14; x++) put(t, x, 12, STRAP);
                put(t, 1, 11, STEEL); put(t, 2, 11, STEEL_HI); put(t, 9, 11, STEEL); put(t, 10, 11, STEEL_HI);
                put(t, 2, 10, STEEL_LO); put(t, 10, 10, STEEL_LO);
                for (int x = 2; x <= 4; x++) { put(t, x, 6, STRAP); put(t, x + 8, 6, STRAP); }
                put(t, 3, 6, STEEL_HI); put(t, 11, 6, STEEL_HI);
            }
        }
        return t;
    }

    /** Paints every face of one Minecraft box (u, v, w, h, d) in a 64-wide sheet. kind: 1 helmet, 2 chest, 3 arm, 4 boots, 5 leg, 6 waist. */
    static void box(int[] img, int u, int v, int w, int h, int d, boolean over, int kind, int unused, boolean bootsOnly) {
        int[][] faces = {{u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + d + w + d, v + d, w, h}};
        for (int f = 0; f < 6; f++) {
            int fx = faces[f][0], fy = faces[f][1], fw = faces[f][2], fh = faces[f][3];
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                int px = fx + x, py = fy + y;
                if (px < 0 || px >= 64 || py < 0 || py >= 32) continue;
                boolean side = f >= 2, front = f == 3;
                if (bootsOnly && ((side && y < fh - 5) || f == 0)) continue;   // boots cover only the foot of the leg
                if (kind == 6 && ((side && y < fh - 4) || f == 0)) continue;   // the waist: only round the hips
                if (kind == 1 && front && x >= 1 && x <= fw - 2 && y >= 3) continue;   /* v0.1.153 the helmet leaves the face open, as Minecraft's cap does */
                boolean edge = x == 0 || y == 0 || x == fw - 1 || y == fh - 1;
                if (!over) {
                    int val = (int) (206 - (edge ? 46 : 0) - (side ? y * 1.3 : 0) + (side && x == 1 && !edge ? 12 : 0));   /* v0.1.153 crisp: no grain, a clean outline */
                    if (front && (kind == 2 || kind == 5) && y > 2 && y < fh - 2 && (x + y) % 4 == 0) val -= 26;   // quilted padding
                    if (side && kind == 1 && y == fh - 4) val -= 30;                                               // the seam above the brow
                    if (kind == 6 && side && y == fh - 4) val -= 28;
                    img[py * 64 + px] = grey(val, 255);
                } else {
                    int c = 0;
                    switch (kind) {
                        case 1 -> {   // helmet: brow band with rivets, riveted crown ridge
                            if (side && y == fh - 3) c = (x % 3 == 1) ? STEEL_HI : STEEL;
                            if (side && y == fh - 2 && x % 3 == 1) c = STEEL_LO;
                            if (f == 0 && (x == fw / 2 || x == fw / 2 - 1)) c = (y % 3 == 1) ? STEEL_HI : STEEL;
                        }
                        case 2 -> {   // chest: steel trim at the collar, corner rivets, a cross strap with a buckle, the belt
                            if (side && y == 0) c = STEEL;
                            if (front && (y == 1) && (x == 1 || x == fw - 2)) c = STEEL_HI;
                            if (front && y >= 2 && y <= 8 && x == y - 1) c = (y & 1) == 0 ? STRAP : STRAP_HI;
                            if (front && y == 5 && (x == 3 || x == 4)) c = STEEL_HI;
                            if (side && y == 10) c = (front && (x == fw / 2 || x == fw / 2 - 1)) ? BUCKLE : STRAP;
                            if (front && y == 11 && x == fw / 2) c = BUCKLE_LO;
                        }
                        case 3 -> {   // arm: a riveted steel pauldron and a strapped bracer
                            if (f == 0) c = (x + y) % 3 == 0 ? STEEL_HI : STEEL;
                            if (side && y <= 1) c = y == 0 ? STEEL_HI : STEEL;
                            if (side && y == 2) c = STEEL_LO;
                            if (side && y == 1 && x == fw / 2) c = STEEL_HI;
                            if (side && y == fh - 4) c = STRAP;
                            if (side && y == fh - 4 && x == fw / 2) c = STEEL;
                        }
                        case 4 -> {   // boots: soles, steel toe caps, a strapped cuff with a rivet
                            if (side && y == fh - 1) c = STRAP;
                            if (front && (y == fh - 3 || y == fh - 2)) c = y == fh - 3 ? STEEL_HI : STEEL;
                            if (side && y == fh - 5) c = (x == fw / 2) ? STEEL_HI : STRAP;
                        }
                        case 5 -> {   // leg: riveted knee plate, a garter strap
                            if (front && (y == 5 || y == 6)) c = y == 5 ? STEEL_HI : STEEL_LO;
                            if (front && y == 5 && x == fw / 2) c = STEEL;
                            if (side && y == 9) c = STRAP;
                        }
                        default -> {  // waist: the belt and its buckle, rivets
                            if (side && y == fh - 3) c = (front && (x == fw / 2 || x == fw / 2 - 1)) ? STEEL_HI : STRAP;
                            if (front && y == fh - 2 && x == fw / 2) c = STEEL_LO;
                            if (side && !front && y == fh - 3 && x % 3 == 0) c = STEEL;
                        }
                    }
                    if (c != 0) img[py * 64 + px] = c;
                }
            }
        }
    }

    /** Minecraft armour layers: 1 = helmet (0,0 8x8x8), chest (16,16 8x12x4), arms (40,16 4x12x4), boots (0,16 legs' feet); 2 = leggings (0,16 legs; 16,16 waist). */
    static int[] paintLayer(int layer, boolean over) {
        int[] img = new int[64 * 32];
        if (layer == 1) {
            box(img, 0, 0, 8, 8, 8, over, 1, -1, false);
            box(img, 16, 16, 8, 12, 4, over, 2, 10, false);
            box(img, 40, 16, 4, 12, 4, over, 3, -2, false);
            box(img, 0, 16, 4, 12, 4, over, 4, -2, true);
        } else {
            box(img, 0, 16, 4, 12, 4, over, 5, -2, false);
            box(img, 16, 16, 8, 12, 4, over, 6, 1, false);
        }
        return img;
    }

    // ---- pictures in colour ------------------------------------------------------------------------------------------
    /** An item picture in a colour: the base tinted, the overlay over it. */
    public static int[] icon(int piece, int rgb) {
        ensure();
        int[] b = itemBase[piece], o = itemOver[piece], out = new int[256];
        int cr = rgb >> 16 & 255, cg = rgb >> 8 & 255, cb = rgb & 255;
        for (int i = 0; i < 256; i++) {
            int p = b[i], a = p >>> 24;
            int r = (p >> 16 & 255) * cr / 255, g = (p >> 8 & 255) * cg / 255, bl = (p & 255) * cb / 255;
            int q = o[i], qa = q >>> 24;
            if (qa > 0) { r = (r * (255 - qa) + (q >> 16 & 255) * qa) / 255; g = (g * (255 - qa) + (q >> 8 & 255) * qa) / 255; bl = (bl * (255 - qa) + (q & 255) * qa) / 255; a = Math.max(a, qa); }
            out[i] = a == 0 ? 0 : (a << 24) | (r << 16) | (g << 8) | bl;
        }
        return out;
    }
    public static int pieceOf(int id) { return (id & 0xFFFF) - MarshintineCurses.LEATHER_FIRST; }

    /** Paints the plain leather pictures into the item sheet in memory, over the old ones (the atlas file is never written). */
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int i = 0; i < 4; i++) {
            int[] s = MarshintineAtlasMap.itemSlot(MarshintineCurses.LEATHER_FIRST + i);
            MarshintineAtlasExt.paint(sheet, w, s[0] * cell, s[1] * cell, cell, icon(i, PLAIN));
        }
    }

    // ---- drawing (render thread) --------------------------------------------------------------------------------------
    static final Map<Integer, Integer> ICONS = new HashMap<>();
    static int texL1, texL1o, texL2, texL2o;
    static volatile boolean glDirty = true;

    static int upload(int[] px, int w, int h, int reuse) {
        int id = reuse != 0 ? reuse : glGenTextures();
        glBindTexture(GL_TEXTURE_2D, id);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        ByteBuffer buf = MemoryUtil.memAlloc(w * h * 4);
        for (int argb : px) buf.put((byte) (argb >>> 16)).put((byte) (argb >>> 8)).put((byte) argb).put((byte) (argb >>> 24));
        buf.flip();
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        MemoryUtil.memFree(buf);
        return id;
    }
    static void glReady() {
        ensure();
        if (!glDirty) return;
        for (int id : ICONS.values()) glDeleteTextures(id);
        ICONS.clear();
        texL1 = upload(layer1, 64, 32, texL1); texL1o = upload(layer1Over, 64, 32, texL1o); texL2 = upload(layer2, 64, 32, texL2); texL2o = upload(layer2Over, 64, 32, texL2o);
        glDirty = false;
    }

    /** Draws a leather piece's picture in a colour into a slot (cached per piece and colour). */
    public static void drawIcon(int x, int y, int sz, int id, int rgb) {
        glReady();
        int piece = pieceOf(id);
        if (piece < 0 || piece > 3) return;
        int key = (piece << 24) | (rgb & 0xFFFFFF);
        Integer tex = ICONS.get(key);
        if (tex == null) { if (ICONS.size() > 512) { for (int t : ICONS.values()) glDeleteTextures(t); ICONS.clear(); } tex = upload(icon(piece, rgb), 16, 16, 0); ICONS.put(key, tex); }
        boolean blend = glIsEnabled(GL_BLEND);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, tex); glColor4f(1f, 1f, 1f, 1f);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(x, y); glTexCoord2f(1, 0); glVertex2f(x + sz, y); glTexCoord2f(1, 1); glVertex2f(x + sz, y + sz); glTexCoord2f(0, 1); glVertex2f(x, y + sz);
        glEnd();
        glDisable(GL_TEXTURE_2D);
        if (!blend) glDisable(GL_BLEND);
    }

    /**
     * A box textured with one Minecraft box (u, v, w, h, d on a 64 x 32 layer). Faces: top, bottom, the four sides; the
     * front looks along -z. {@code vFrom} trims the sides to their lower part (the boots), 0 for all of it.
     */
    static void texBox(float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int w, int h, int d, float vFrom) {
        float U = 1 / 64f, V = 1 / 32f;
        float sTop = v + d + vFrom * h;   // where the sides start (trimmed for boots)
        glBegin(GL_QUADS);
        // top (u+d, v) and bottom (u+d+w, v), each w x d
        quad(x1, y1, z0, x0, y1, z0, x0, y1, z1, x1, y1, z1, (u + d) * U, v * V, (u + d + w) * U, (v + d) * V);
        quad(x1, y0, z1, x0, y0, z1, x0, y0, z0, x1, y0, z0, (u + d + w) * U, v * V, (u + d + w + w) * U, (v + d) * V);
        // front, facing -z (u+d, v+d); back, facing +z (u+2d+w, v+d)
        quad(x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, (u + d) * U, sTop * V, (u + d + w) * U, (v + d + h) * V);
        quad(x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, (u + d + w + d) * U, sTop * V, (u + d + w + d + w) * U, (v + d + h) * V);
        // the figure's right side, at +x (u, v+d); its left, at -x (u+d+w, v+d)
        quad(x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, u * U, sTop * V, (u + d) * U, (v + d + h) * V);
        quad(x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, (u + d + w) * U, sTop * V, (u + d + w + d) * U, (v + d + h) * V);
        glEnd();
    }
    /** A quad by its corners as seen from outside: top left, top right, bottom right, bottom left. */
    static void quad(float tlx, float tly, float tlz, float trx, float try_, float trz, float brx, float bry, float brz, float blx, float bly, float blz, float u0, float v0, float u1, float v1) {
        glTexCoord2f(u0, v0); glVertex3f(tlx, tly, tlz); glTexCoord2f(u1, v0); glVertex3f(trx, try_, trz);
        glTexCoord2f(u1, v1); glVertex3f(brx, bry, brz); glTexCoord2f(u0, v1); glVertex3f(blx, bly, blz);
    }

    /** Draws one textured leather part twice: the base tinted by the colour (shaded by the light), then the overlay. */
    static void part(int base, int over, float shade, int rgb, float light, float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int w, int h, int d, float vFrom) {
        glEnable(GL_TEXTURE_2D); glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        float k = shade * light;
        glPushMatrix(); glScalef(-1f, 1f, -1f);   /* v0.1.153: turned to face +z like the skin model (front +z, right -x) */
        { float t = x0; x0 = -x1; x1 = -t; t = z0; z0 = -z1; z1 = -t; }
        glBindTexture(GL_TEXTURE_2D, base);
        glColor3f((rgb >> 16 & 255) / 255f * k, (rgb >> 8 & 255) / 255f * k, (rgb & 255) / 255f * k);
        texBox(x0, y0, z0, x1, y1, z1, u, v, w, h, d, vFrom);
        glBindTexture(GL_TEXTURE_2D, over);
        glColor3f(k, k, k);
        float e = 0.002f;
        texBox(x0 - e, y0 - e, z0 - e, x1 + e, y1 + e, z1 + e, u, v, w, h, d, vFrom);
        glPopMatrix();
        glDisable(GL_ALPHA_TEST); glDisable(GL_TEXTURE_2D);
    }

    /** The colour leather in an armour slot shows (its dye, or Minecraft's plain brown). */
    public static int colourFor(int tag) { return MarshintineCurses.dyed(tag) ? MarshintineCurses.colourOf(tag) : PLAIN; }

    /** A leather helmet on a head box. */
    public static void helmet(int tag, float light, float x0, float y0, float z0, float x1, float y1, float z1) { glReady(); part(texL1, texL1o, 1f, colourFor(tag), light, x0, y0, z0, x1, y1, z1, 0, 0, 8, 8, 8, 0f); }
    /** A leather chestplate's body. */
    public static void chest(int tag, float light, float x0, float y0, float z0, float x1, float y1, float z1) { glReady(); part(texL1, texL1o, 1f, colourFor(tag), light, x0, y0, z0, x1, y1, z1, 16, 16, 8, 12, 4, 0f); }
    /** A leather chestplate's sleeve. */
    public static void sleeve(int tag, float light, float x0, float y0, float z0, float x1, float y1, float z1) { glReady(); part(texL1, texL1o, 0.9f, colourFor(tag), light, x0, y0, z0, x1, y1, z1, 40, 16, 4, 12, 4, 0f); }
    /** One leg of leather leggings. */
    public static void leg(int tag, float light, float x0, float y0, float z0, float x1, float y1, float z1) { glReady(); part(texL2, texL2o, 0.92f, colourFor(tag), light, x0, y0, z0, x1, y1, z1, 0, 16, 4, 12, 4, 0f); }
    /** One leather boot (the foot of the leg box on layer 1). */
    public static void boot(int tag, float light, float x0, float y0, float z0, float x1, float y1, float z1) { glReady(); part(texL1, texL1o, 0.86f, colourFor(tag), light, x0, y0, z0, x1, y1, z1, 0, 16, 4, 12, 4, 0f); }

    /** The leggings' waist: the body box, painted only round the hips. */
    public static void waist(int tag, float light, float x0, float y0, float z0, float x1, float y1, float z1) { glReady(); part(texL2, texL2o, 0.92f, colourFor(tag), light, x0, y0, z0, x1, y1, z1, 16, 16, 8, 12, 4, 0f); }
}
