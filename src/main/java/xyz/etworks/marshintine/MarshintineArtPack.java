package xyz.etworks.marshintine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * v0.1.199 the art pack: "Marshintine Development Art", the game's own look as a resource pack anyone can paint over.
 * <ul>
 *   <li>{@link #export} builds the block and item sheets exactly as the game does in memory (the atlas files plus every
 *       tile painted in code) and writes every tile as its own named PNG, with an index, a pack.rbis and a readme.</li>
 *   <li>{@link #applyTerrain} and {@link #applyItems} let any pack in {@code resourcepacks/} replace any tile by name:
 *       {@code marshintine/textures/blocks/NAME.png} and {@code marshintine/textures/items/NAME.png}, at any size
 *       (fitted to the sheet's tile size). Packs load in name order, so a later pack wins.</li>
 * </ul>
 * Nothing is ever written over the atlas files: packs change the pictures in memory only.
 */
public final class MarshintineArtPack {
    public static final String PACK_NAME = "Marshintine Development Art", PACK_DIR = "marshintine_development_art";
    public static final int COLS = 16;
    static final String[] FACE = {"top", "side", "bottom"};

    // ---- naming ---------------------------------------------------------------------------------------------------------
    /** A file-safe name: lower case, letters, digits and underscores. */
    public static String safe(String s) {
        String t = s.toLowerCase(Locale.ROOT).replace("marshintine:", "").replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return t.isEmpty() ? "unnamed" : t;
    }

    /**
     * Every named block tile: name to {column, row} on the terrain sheet. A block whose faces share one picture gets one
     * name; otherwise NAME_top, NAME_side and NAME_bottom. The first block to use a tile names it; a tile no block names
     * (art painted for models: kettles, furniture, lanterns, cores...) is named cell_COL_ROW.
     */
    public static Map<String, int[]> blockNames() {
        Map<String, int[]> out = new LinkedHashMap<>();
        Set<Long> named = new HashSet<>();
        for (int id = 1; id <= 255; id++) {
            String key = safe(MarshintineBlockNames.nameOf(id, 0));
            if (key.equals("unnamed") || key.startsWith("unknown")) continue;
            int[][] f = new int[3][];
            try { for (int k = 0; k < 3; k++) f[k] = MarshintineAtlasMap.terrainTile(id, k); } catch (RuntimeException e) { continue; }
            addFaces(out, named, key, f);
        }
        for (int id = 256; id <= MarshintineItemRegistry.LAST_EXTRA; id++) {
            if (!MarshintineFlatBlocks.isFlat(id)) continue;
            MarshintineFlatBlocks.Def d = MarshintineFlatBlocks.get(id);
            int[][] f = {MarshintineFlatBlocks.tile(id, 0), MarshintineFlatBlocks.tile(id, 1), MarshintineFlatBlocks.tile(id, 2)};
            addFaces(out, named, safe(d.key()), f);
        }
        return out;
    }
    static void addFaces(Map<String, int[]> out, Set<Long> named, String key, int[][] f) {
        if (f[0] == null || f[1] == null || f[2] == null) return;
        boolean same = Arrays.equals(f[0], f[1]) && Arrays.equals(f[1], f[2]);
        for (int k = 0; k < (same ? 1 : 3); k++) {
            if (k > 0 && Arrays.equals(f[k], f[k - 1]) || k == 2 && Arrays.equals(f[2], f[0])) continue;
            long cell = ((long) f[k][0] << 32) | f[k][1];
            if (!named.add(cell)) continue;
            String n = same ? key : key + "_" + FACE[k];
            if (out.containsKey(n)) n = n + "_" + f[k][0] + "_" + f[k][1];
            out.put(n, new int[]{f[k][0], f[k][1]});
        }
    }
    /** Every item with an icon: name to {column, row} (rows past the sheet are icon-page items). */
    public static Map<String, int[]> itemNames() {
        Map<String, int[]> out = new LinkedHashMap<>();
        List<MarshintineItemRegistry.ItemDef> defs = new ArrayList<>(MarshintineItemRegistry.all());
        defs.sort(Comparator.comparingInt(d -> d.id));
        for (MarshintineItemRegistry.ItemDef d : defs) {
            int[] s; try { s = MarshintineAtlasMap.itemSlot(d.id); } catch (RuntimeException e) { continue; }
            if (s == null) continue;
            String n = safe(d.key); if (out.containsKey(n)) n = n + "_" + d.id;
            out.put(n, new int[]{s[0], s[1], d.id});
        }
        return out;
    }

    // ---- building the sheets as the game does ---------------------------------------------------------------------------
    static int[] read(Path p, int[] wh) throws IOException {
        BufferedImage img = ImageIO.read(p.toFile());
        wh[0] = img.getWidth(); wh[1] = img.getHeight();
        int[] px = new int[wh[0] * wh[1]]; img.getRGB(0, 0, wh[0], wh[1], px, 0, wh[0]); return px;
    }
    /** The terrain sheet as the game builds it in memory: {pixels, width}. */
    public static Object[] terrainSheet(Path textures) throws IOException {
        int[] wh = new int[2], iwh = new int[2];
        int[] px = read(textures.resolve("terrain_atlas.png"), wh);
        int[] items = null; try { items = read(textures.resolve("items_atlas.png"), iwh); } catch (IOException ignored) { }
        MarshintineTextureFixups.fixTerrain(px, wh[0], wh[1], items, iwh[0], iwh[1]);
        px = MarshintineAtlasExt.extendTerrain(px, wh[0], wh[1]);
        return new Object[]{px, wh[0]};
    }
    /** The item sheet as the game builds it in memory: {pixels, width}. */
    public static Object[] itemSheet(Path textures) throws IOException {
        int[] wh = new int[2];
        Path p = textures.resolve("items_atlas.png");
        int[] px = read(p, wh);
        int[][] terr = MarshintineTextureFixups.readSiblingTerrain(p);
        if (terr != null) MarshintineTextureFixups.fixItems(px, wh[0], wh[1], terr[0], terr[1][0], terr[1][1]); else MarshintineTextureFixups.fixItems(px, wh[0], wh[1]);
        px = MarshintineAtlasExt.extendItems(px, wh[0], wh[1]);
        return new Object[]{px, wh[0]};
    }
    static BufferedImage cell(int[] px, int w, int col, int row) {
        int c = w / COLS; BufferedImage b = new BufferedImage(c, c, BufferedImage.TYPE_INT_ARGB);
        if ((row + 1) * c * w > px.length) return b;
        for (int y = 0; y < c; y++) for (int x = 0; x < c; x++) b.setRGB(x, y, px[(row * c + y) * w + col * c + x]);
        return b;
    }
    static boolean empty(BufferedImage b) {
        for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) if ((b.getRGB(x, y) >>> 24) != 0) return false;
        return true;
    }

    // ---- exporting ------------------------------------------------------------------------------------------------------
    /** Writes the whole pack to {@code out}; returns how many pictures it wrote. */
    public static int export(Path gameRoot, Path out) throws IOException {
        Path tex = gameRoot.resolve("textures");
        Path base = out.resolve("marshintine").resolve("textures");
        Files.createDirectories(base.resolve("blocks")); Files.createDirectories(base.resolve("items")); Files.createDirectories(base.resolve("gui")); Files.createDirectories(base.resolve("environment"));
        List<String> index = new ArrayList<>();
        index.add("# Marshintine Development Art: every picture, where it sits on the game's sheets, and what uses it.");
        index.add("# kind | file | column,row on the sheet | used by");
        int n = 0;
        Object[] ts = terrainSheet(tex); int[] tpx = (int[]) ts[0]; int tw = (int) ts[1];
        Set<Long> done = new HashSet<>();
        for (Map.Entry<String, int[]> e : blockNames().entrySet()) {
            int[] c = e.getValue(); BufferedImage img = cell(tpx, tw, c[0], c[1]);
            if (empty(img)) continue;
            ImageIO.write(img, "PNG", base.resolve("blocks").resolve(e.getKey() + ".png").toFile()); n++;
            done.add(((long) c[0] << 32) | c[1]);
            index.add("block | blocks/" + e.getKey() + ".png | " + c[0] + "," + c[1] + " | " + e.getKey());
        }
        int rows = tpx.length / (tw * (tw / COLS));
        for (int r = 0; r < rows; r++) for (int col = 0; col < COLS; col++) {
            if (done.contains(((long) col << 32) | r)) continue;
            BufferedImage img = cell(tpx, tw, col, r);
            if (empty(img)) continue;
            String name = "cell_" + col + "_" + r;
            ImageIO.write(img, "PNG", base.resolve("blocks").resolve(name + ".png").toFile()); n++;
            index.add("block | blocks/" + name + ".png | " + col + "," + r + " | model or effect art (kettles, furniture, lanterns, cores, crops...)");
        }
        Object[] is = itemSheet(tex); int[] ipx = (int[]) is[0]; int iw = (int) is[1];
        for (Map.Entry<String, int[]> e : itemNames().entrySet()) {
            int[] c = e.getValue(); BufferedImage img;
            if (MarshintineAtlasMap.onIconPage(c[1])) {
                int cp = MarshintineIconPages.CELL_PX; img = new BufferedImage(cp, cp, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < cp; y++) for (int x = 0; x < cp; x++) img.setRGB(x, y, MarshintineIconPages.pixel(c[2], x, y));
            } else img = cell(ipx, iw, c[0], c[1]);
            if (empty(img)) continue;
            ImageIO.write(img, "PNG", base.resolve("items").resolve(e.getKey() + ".png").toFile()); n++;
            index.add("item | items/" + e.getKey() + ".png | " + (MarshintineAtlasMap.onIconPage(c[1]) ? "icon page" : c[0] + "," + c[1]) + " | item " + c[2]);
        }
        if (Files.exists(tex.resolve("gui_atlas.png"))) { Files.copy(tex.resolve("gui_atlas.png"), base.resolve("gui").resolve("gui_atlas.png"), StandardCopyOption.REPLACE_EXISTING); n++; }
        Path env = tex.resolve("environment");
        if (Files.isDirectory(env)) try (var s = Files.list(env)) { for (Path p : s.filter(q -> q.toString().endsWith(".png")).toList()) { Files.copy(p, base.resolve("environment").resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING); n++; } }
        Files.write(out.resolve("index.txt"), index, StandardCharsets.UTF_8);
        Files.writeString(out.resolve("pack.rbis"), "# a Marshintine resource pack\npack = {\n  name: \"" + PACK_NAME + "\",\n  version: \"" + MarshintineVersion.NUMBER + "\",\n  tile_px: " + (tw / COLS) + ",\n  about: \"The game's own look, every picture as a file to paint over.\"\n}\n", StandardCharsets.UTF_8);
        Files.writeString(out.resolve("README.md"), readme(tw / COLS, n), StandardCharsets.UTF_8);
        return n;
    }
    static String readme(int px, int n) {
        return "# " + PACK_NAME + "\n\nThe look of Marshintine " + MarshintineVersion.NUMBER + " as a resource pack: " + n + " pictures, each its own PNG, ready to paint over.\n\n"
                + "- `marshintine/textures/blocks/`: block faces. One picture per block, or NAME_top, NAME_side and NAME_bottom. Files called `cell_COL_ROW` are art for models (kettles, furniture, lanterns, cores, crops).\n"
                + "- `marshintine/textures/items/`: item icons.\n- `marshintine/textures/gui/`: the menu and HUD sheet.\n- `marshintine/textures/environment/`: sky pictures such as the clouds.\n- `index.txt`: every file, where it sits on the game's sheets and what uses it.\n\n"
                + "Tiles are " + px + " px. You can paint at any size (16, 32, 64 or more): the game fits each picture to its sheet.\n\n"
                + "To try your changes, put this folder (or a zip of it) in the game's `resourcepacks` folder and restart. Only the files you change need to stay: delete the rest and the game uses its own.\n\n"
                + "See the Making Art wiki page for a full guide.\n";
    }

    // ---- applying packs -------------------------------------------------------------------------------------------------
    static final Map<Path, FileSystem> ZIPS = new HashMap<>();
    /** Each pack's picture folders, in name order (folders and zips). */
    static List<Path> packRoots(Path gameRoot) {
        List<Path> roots = new ArrayList<>();
        Path dir = gameRoot == null ? null : gameRoot.resolve("resourcepacks");
        if (dir == null || !Files.isDirectory(dir)) return roots;
        try (var s = Files.list(dir)) {
            for (Path p : s.sorted().toList()) {
                try {
                    if (Files.isDirectory(p)) roots.add(p);
                    else if (p.toString().toLowerCase(Locale.ROOT).endsWith(".zip")) { FileSystem fs = ZIPS.get(p); if (fs == null || !fs.isOpen()) { fs = FileSystems.newFileSystem(p); ZIPS.put(p, fs); }   /* one open zip per pack, reused (v0.1.200 audit: no handle leak on each reload) */ Path top = fs.getPath("/"); try (var t = Files.list(top)) { List<Path> kids = t.toList(); roots.add(kids.size() == 1 && Files.isDirectory(kids.get(0)) && !kids.get(0).getFileName().toString().startsWith("marshintine") ? kids.get(0) : top); } }
                } catch (Exception ignored) { }
            }
        } catch (IOException ignored) { }
        return roots;
    }
    /** Copies a picture of any size into a cell of {@code c} pixels: shrunk by averaging, or grown by repeating pixels. */
    public static void blit(int[] px, int w, int col, int row, BufferedImage src) {
        int c = w / COLS, sw = src.getWidth(), sh = src.getHeight();
        if ((row + 1) * c * w > px.length || sw <= 0 || sh <= 0) return;
        for (int y = 0; y < c; y++) for (int x = 0; x < c; x++) {
            int x0 = x * sw / c, x1 = Math.max(x0 + 1, (x + 1) * sw / c), y0 = y * sh / c, y1 = Math.max(y0 + 1, (y + 1) * sh / c);
            long a = 0, r = 0, g = 0, b = 0; int k = 0;
            for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) { int p = src.getRGB(xx, yy); int al = p >>> 24; a += al; r += ((p >> 16) & 255) * al; g += ((p >> 8) & 255) * al; b += (p & 255) * al; k++; }
            int out = a == 0 ? 0 : (int) (a / k) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a);
            px[(row * c + y) * w + col * c + x] = out;
        }
    }
    static int applied;
    /** Replaces block tiles from every pack; returns how many it replaced. */
    public static int applyTerrain(int[] px, int w, Path gameRoot) {
        List<Path> roots = packRoots(gameRoot); if (roots.isEmpty()) return 0;
        Map<String, int[]> names = blockNames(); int n = 0;
        for (Path root : roots) n += applyDir(px, w, root.resolve("marshintine/textures/blocks"), names);
        if (n > 0) System.out.println("[ARTPACK] " + n + " block pictures from resource packs");
        return n;
    }
    /** Replaces item icons (sheet and icon pages) from every pack; returns how many it replaced. */
    public static int applyItems(int[] px, int w, Path gameRoot) {
        List<Path> roots = packRoots(gameRoot); if (roots.isEmpty()) return 0;
        Map<String, int[]> names = itemNames(); int n = 0;
        for (Path root : roots) {
            Path d = root.resolve("marshintine/textures/items"); if (!Files.isDirectory(d)) continue;
            try (var s = Files.list(d)) {
                for (Path p : s.filter(q -> q.toString().toLowerCase(Locale.ROOT).endsWith(".png")).toList()) {
                    String nm = p.getFileName().toString(); nm = nm.substring(0, nm.length() - 4);
                    int[] c = names.get(nm); if (c == null) continue;
                    BufferedImage img = readImg(p); if (img == null) continue;
                    if (MarshintineAtlasMap.onIconPage(c[1])) MarshintineIconPages.paint(c[2], fit(img, MarshintineIconPages.CELL_PX), 0, null);
                    else blit(px, w, c[0], c[1], img);
                    n++;
                }
            } catch (IOException ignored) { }
        }
        if (n > 0) System.out.println("[ARTPACK] " + n + " item pictures from resource packs");
        return n;
    }
    static int applyDir(int[] px, int w, Path d, Map<String, int[]> names) {
        if (!Files.isDirectory(d)) return 0; int n = 0;
        try (var s = Files.list(d)) {
            for (Path p : s.filter(q -> q.toString().toLowerCase(Locale.ROOT).endsWith(".png")).toList()) {
                String nm = p.getFileName().toString(); nm = nm.substring(0, nm.length() - 4);
                int[] c = names.get(nm);
                if (c == null && nm.startsWith("cell_")) { String[] q = nm.split("_"); try { c = new int[]{Integer.parseInt(q[1]), Integer.parseInt(q[2])}; } catch (RuntimeException e) { c = null; } }
                if (c == null || c[0] < 0 || c[0] >= COLS) continue;
                BufferedImage img = readImg(p); if (img == null) continue;
                blit(px, w, c[0], c[1], img); n++;
            }
        } catch (IOException ignored) { }
        return n;
    }
    static BufferedImage readImg(Path p) {
        try (InputStream in = Files.newInputStream(p)) { BufferedImage b = ImageIO.read(in); return b != null && b.getWidth() <= 1024 && b.getHeight() <= 1024 ? b : null; } catch (Exception e) { return null; }
    }
    static BufferedImage fit(BufferedImage src, int c) {
        int[] px = new int[COLS * c * c]; blit(px, COLS * c, 0, 0, src);
        BufferedImage b = new BufferedImage(c, c, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < c; y++) for (int x = 0; x < c; x++) b.setRGB(x, y, px[y * COLS * c + x]);
        return b;
    }
}
