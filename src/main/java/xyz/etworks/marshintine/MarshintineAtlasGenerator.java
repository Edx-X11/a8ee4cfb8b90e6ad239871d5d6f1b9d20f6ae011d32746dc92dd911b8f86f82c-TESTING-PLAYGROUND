package xyz.etworks.marshintine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static xyz.etworks.marshintine.MarshintinePixelCanvas.hash;
import static xyz.etworks.marshintine.MarshintinePixelCanvas.periodicNoise;
import static xyz.etworks.marshintine.MarshintinePixelCanvas.rgb;

/**
 * Clean-room procedural atlas builder. Generates the three 1024x1024 atlases
 * (16x16 grid of 64px cells, each cell a 16x16 logical-pixel canvas scaled 4x):
 * terrain_atlas.png, items_atlas.png and gui_atlas.png.
 *
 * Only AWT + pure pixel classes are referenced so this can be run from the command line:
 *   java -cp build/classes/java/main xyz.etworks.marshintine.MarshintineAtlasGenerator [texturesDir]
 */
public final class MarshintineAtlasGenerator {
    public static final String VERSION = "marsh-cleanroom-1";
    private static final String VERSION_FILE = ".atlas_version";
    private static final String[] SHEETS = {"terrain_atlas.png", "items_atlas.png", "gui_atlas.png"};
    private static final int GRID = MarshintineAtlasMap.GRID;
    private static final int CELL = MarshintineAtlasMap.CELL_PX;
    private static final int SCALE = CELL / MarshintinePixelCanvas.W;

    private MarshintineAtlasGenerator() {}

    /** Regenerates the atlases when they are missing or were produced by an older generator revision. */
    public static void ensureAtlases(Path texturesDir) {
        if (texturesDir == null) return;
        try {
            boolean current = true;
            Path stamp = texturesDir.resolve(VERSION_FILE);
            if (!Files.isRegularFile(stamp)) current = false;
            else {
                String v = new String(Files.readAllBytes(stamp), StandardCharsets.UTF_8).trim();
                if (!VERSION.equals(v)) current = false;
            }
            if (current) {
                for (String name : SHEETS) if (!Files.isRegularFile(texturesDir.resolve(name))) current = false;
            }
            if (!current) generate(texturesDir);
        } catch (Throwable t) {
            System.err.println("[Marshintine] Atlas generation skipped: " + t);
        }
    }

    /** Force-writes all three atlas PNGs and the version stamp into {@code texturesDir}. */
    public static void generate(Path texturesDir) throws IOException {
        if (texturesDir == null) throw new IOException("texturesDir is null");
        Files.createDirectories(texturesDir);
        BufferedImage terrain = sheet();
        BufferedImage items = sheet();
        BufferedImage gui = sheet();
        buildTerrain(terrain);
        buildItems(items);
        buildGui(gui);
        if (!java.nio.file.Files.exists(texturesDir.resolve(SHEETS[0]))) /* CUSTOM_ATLAS_LOCK */ if (!texturesDir.resolve(SHEETS[0]).toFile().exists()) ImageIO.write(terrain, "PNG", texturesDir.resolve(SHEETS[0]).toFile());
        if (!java.nio.file.Files.exists(texturesDir.resolve(SHEETS[1]))) ImageIO.write(items, "PNG", texturesDir.resolve(SHEETS[1]).toFile());
        if (!java.nio.file.Files.exists(texturesDir.resolve(SHEETS[2]))) ImageIO.write(gui, "PNG", texturesDir.resolve(SHEETS[2]).toFile());
        Files.write(texturesDir.resolve(VERSION_FILE), (VERSION + "\n").getBytes(StandardCharsets.UTF_8));
    }

    public static void main(String[] args) throws Exception {
        Path target = Paths.get(args.length > 0 ? args[0] : "textures").toAbsolutePath().normalize();
        generate(target);
        System.out.println("Generated Marshintine atlases in " + target);
    }

    private static BufferedImage sheet() {
        return new BufferedImage(MarshintineAtlasMap.SHEET_PX, MarshintineAtlasMap.SHEET_PX, BufferedImage.TYPE_INT_ARGB);
    }

    private static void blit(BufferedImage sheet, int col, int row, MarshintinePixelCanvas canvas) {
        int ox = col * CELL, oy = row * CELL;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int argb = canvas.px[y * 16 + x];
                int px = ox + x * SCALE, py = oy + y * SCALE;
                for (int dy = 0; dy < SCALE; dy++) {
                    for (int dx = 0; dx < SCALE; dx++) sheet.setRGB(px + dx, py + dy, argb);
                }
            }
        }
    }

    /** Coherent filler tile for unused atlas cells (terrain: neutral slate; items/gui: dark plum-slate). */
    private static MarshintinePixelCanvas fillerTile(int seed, boolean plum) {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                float n = periodicNoise(x, y, 4, seed) * 0.55f + periodicNoise(x, y, 8, seed + 17) * 0.45f;
                int h = hash(x, y, seed + 3);
                int v = (int) (n * 16f) + (h & 7) - 4;
                if (plum) c.set(x, y, rgb(40 + v, 31 + (v * 3) / 4, 52 + v));
                else c.set(x, y, rgb(50 + v, 49 + v, 55 + v));
            }
        }
        return c;
    }

    // ------------------------------------------------------------------ terrain

    private static void buildTerrain(BufferedImage sheet) {
        MarshintinePixelCanvas[][] t = new MarshintinePixelCanvas[GRID][GRID];

        // row 0: natural ground, plants and base stone
        t[0][0] = MarshintineGenTiles.grassTop();
        t[1][0] = MarshintineGenTiles.stone();
        t[2][0] = MarshintineGenTiles.dirt();
        t[3][0] = MarshintineGenTiles.grassSide();
        t[4][0] = MarshintineGenDecor.planks();
        t[5][0] = MarshintineGenTiles.ironRodTile();
        t[6][0] = MarshintineGenTiles.smoothStone();
        t[7][0] = MarshintineGenTiles.sulfurStone();
        t[8][0] = MarshintineGenTiles.lushMoss();
        t[9][0] = MarshintineGenTiles.cobble(true, 3);
        t[10][0] = MarshintineGenTiles.cobble(false, 5);
        t[11][0] = MarshintineGenTiles.brickTile(4, 0);
        t[12][0] = MarshintineGenDecor.roseFlower();
        t[13][0] = MarshintineGenDecor.corundum();
        t[14][0] = MarshintineGenDecor.glowLichen();
        t[15][0] = MarshintineGenDecor.sapling();

        // row 1: cloud, sand, timber, chest and extra masonry
        t[0][1] = MarshintineGenTiles.cobble(true, 9);
        t[1][1] = MarshintineGenTiles.skyCloud();
        t[2][1] = MarshintineGenTiles.quicksand();
        t[3][1] = MarshintineGenTiles.gravel();
        t[4][1] = MarshintineGenDecor.logSide();
        t[5][1] = MarshintineGenDecor.logTop();
        t[6][1] = MarshintineGenTiles.cobble(false, 13);
        t[7][1] = MarshintineGenTiles.brickTile(7, 1);
        t[8][1] = MarshintineGenTiles.pathTile(2);
        t[9][1] = MarshintineGenDecor.chestTop();
        t[10][1] = MarshintineGenTiles.glowstoneLampTile();
        t[11][1] = MarshintineGenDecor.chestSide();
        t[12][1] = MarshintineGenTiles.brickTile(11, 2);
        t[13][1] = MarshintineGenTiles.pathTile(6);
        t[14][1] = MarshintineGenTiles.cobble(true, 17);
        t[15][1] = MarshintineGenTiles.thickSnowSide();

        // row 2: ore, plants, work stations, extra masonry
        t[0][2] = MarshintineGenTiles.cobble(false, 21);
        t[1][2] = MarshintineGenTiles.quicksand();
        t[2][2] = MarshintineGenTiles.cobaltOre();
        t[3][2] = MarshintineGenTiles.amethystOre();
        t[4][2] = MarshintineGenTiles.brickTile(15, 1);
        t[5][2] = MarshintineGenTiles.pathTile(10);
        t[6][2] = MarshintineGenTiles.cobble(true, 25);
        t[7][2] = MarshintineGenDecor.heatherFern();
        t[8][2] = MarshintineGenDecor.berryBush();
        t[9][2] = MarshintineGenTiles.pathTile(14);
        t[10][2] = MarshintineGenDecor.bookshelfSide();
        t[11][2] = MarshintineGenDecor.craftingTop();
        t[12][2] = MarshintineGenTiles.brickTile(19, 3);
        t[13][2] = MarshintineGenTiles.cobble(false, 29);
        t[14][2] = MarshintineGenDecor.tinkerTop();
        t[15][2] = MarshintineGenTiles.cobble(true, 33);

        // row 3: glass, crystals, leaves, lamps and work stations
        t[0][3] = MarshintineGenTiles.pathTile(18);
        t[1][3] = MarshintineGenTiles.glass();
        t[2][3] = MarshintineGenTiles.glowstoneLampTile();
        t[3][3] = MarshintineGenTiles.roseCrystal();
        t[4][3] = MarshintineGenTiles.leavesBase();
        t[5][3] = MarshintineGenTiles.cherryLeaves();
        t[6][3] = MarshintineGenDecor.stoneLamp();
        t[7][3] = MarshintineGenTiles.brickTile(23, 0);
        t[8][3] = MarshintineGenDecor.kilnSide();
        t[9][3] = MarshintineGenTiles.cobble(false, 37);
        t[10][3] = MarshintineGenTiles.cobble(true, 41);
        t[11][3] = MarshintineGenDecor.craftingSide();
        t[12][3] = MarshintineGenTiles.brickTile(27, 2);
        t[13][3] = MarshintineGenDecor.kilnTop();
        t[14][3] = MarshintineGenDecor.tinkerSide();
        t[15][3] = MarshintineGenTiles.pathTile(22);

        // row 4: wool, potato, snow, stool, reeds, jukebox, trough
        t[0][4] = MarshintineGenTiles.wool();
        t[1][4] = MarshintineGenDecor.tinyPotatoTile();
        t[2][4] = MarshintineGenTiles.snow();
        t[3][4] = MarshintineGenTiles.thickSnowSide();
        t[4][4] = MarshintineGenTiles.cobble(true, 49);
        t[5][4] = MarshintineGenTiles.cobble(false, 45);
        t[6][4] = MarshintineGenTiles.brickTile(31, 1);
        t[7][4] = MarshintineGenTiles.pathTile(26);
        t[8][4] = MarshintineGenDecor.timberStoolTop();
        t[9][4] = MarshintineGenDecor.sugarReeds();
        t[10][4] = MarshintineGenDecor.jukeboxSide();
        t[11][4] = MarshintineGenDecor.jukeboxTop();
        t[12][4] = MarshintineGenDecor.troughTop();
        t[13][4] = MarshintineGenTiles.cobble(false, 53);
        t[14][4] = MarshintineGenTiles.brickTile(35, 2);
        t[15][4] = MarshintineGenTiles.pathTile(30);

        // row 5: rose torch sprite, ladder, iron grate and extra masonry
        t[0][5] = MarshintineGenDecor.torch();
        t[1][5] = MarshintineGenTiles.cobble(true, 61);
        t[2][5] = MarshintineGenTiles.brickTile(39, 0);
        t[3][5] = MarshintineGenDecor.ladder();
        t[4][5] = MarshintineGenTiles.cobble(false, 65);
        t[5][5] = MarshintineGenDecor.ironGrate();
        t[6][5] = MarshintineGenTiles.cobble(true, 69);
        t[7][5] = MarshintineGenTiles.brickTile(43, 1);
        t[8][5] = MarshintineGenTiles.pathTile(34);
        t[9][5] = MarshintineGenTiles.cobble(false, 73);
        t[10][5] = MarshintineGenTiles.cobble(true, 77);
        t[11][5] = MarshintineGenTiles.brickTile(47, 2);
        t[12][5] = MarshintineGenTiles.pathTile(38);
        t[13][5] = MarshintineGenTiles.cobble(false, 81);
        t[14][5] = MarshintineGenTiles.cobble(true, 85);
        t[15][5] = MarshintineGenTiles.pathTile(42);

        // row 6: stone lamp, thatch, crystal lamp, lanterns
        t[0][6] = MarshintineGenTiles.cobble(false, 89);
        t[1][6] = MarshintineGenTiles.brickTile(51, 3);
        t[2][6] = MarshintineGenTiles.cobble(true, 93);
        t[3][6] = MarshintineGenTiles.pathTile(46);
        t[4][6] = MarshintineGenTiles.cobble(false, 97);
        t[5][6] = MarshintineGenTiles.brickTile(55, 0);
        t[6][6] = MarshintineGenTiles.cobble(true, 101);
        t[7][6] = MarshintineGenTiles.pathTile(50);
        t[8][6] = MarshintineGenTiles.thatch();
        t[9][6] = MarshintineGenDecor.crystalLamp();
        t[10][6] = MarshintineGenDecor.lantern();
        t[11][6] = MarshintineGenDecor.paperLantern();
        t[12][6] = MarshintineGenTiles.cobble(false, 105);
        t[13][6] = MarshintineGenTiles.brickTile(59, 1);
        t[14][6] = MarshintineGenTiles.cobble(true, 109);
        t[15][6] = MarshintineGenTiles.pathTile(54);

        // rows 7..11: beds, enchanting table, spare masonry
        for (int row = 7; row <= 11; row++) {
            for (int col = 0; col < GRID; col++) {
                int s = 200 + row * 16 + col;
                if (((row + col) & 1) == 0) t[col][row] = MarshintineGenTiles.cobble((row & 2) == 0, s);
                else t[col][row] = (col & 2) == 0 ? MarshintineGenTiles.brickTile(s, col % 3) : MarshintineGenTiles.pathTile(s);
            }
        }
        t[6][8] = MarshintineGenDecor.bedHeadTop();
        t[7][8] = MarshintineGenDecor.bedFootTop();
        t[6][9] = MarshintineGenDecor.bedHeadSide();
        t[7][9] = MarshintineGenDecor.bedFootSide();
        t[6][10] = MarshintineGenDecor.enchantTop();
        t[6][11] = MarshintineGenDecor.enchantSide();

        // rows 12..14: water, magma, campfire sprite, spare masonry
        for (int row = 12; row <= 14; row++) {
            for (int col = 0; col < GRID; col++) {
                int s = 400 + row * 16 + col;
                if (col == 14) continue;
                if (((row + col) & 1) == 0) t[col][row] = MarshintineGenTiles.cobble((row & 1) == 0, s);
                else t[col][row] = (col & 2) == 0 ? MarshintineGenTiles.brickTile(s, col % 3) : MarshintineGenTiles.pathTile(s);
            }
        }
        t[14][12] = MarshintineGenTiles.water();
        t[13][14] = MarshintineGenTiles.magma();
        t[12][14] = MarshintineGenDecor.campfireFlame();
        t[14][13] = MarshintineGenTiles.cobble(false, 500);
        t[14][14] = MarshintineGenTiles.brickTile(501, 1);

        // row 15: breaking-crack multiplicative overlays (cols 0..9), spare masonry elsewhere
        for (int col = 0; col < GRID; col++) {
            if (col <= 9) t[col][15] = MarshintineGenDecor.crackOverlay(col);
            else t[col][15] = (col & 1) == 0 ? MarshintineGenTiles.cobble(true, 600 + col) : MarshintineGenTiles.brickTile(600 + col, col % 3);
        }

        for (int row = 0; row < GRID; row++) {
            for (int col = 0; col < GRID; col++) {
                MarshintinePixelCanvas c = t[col][row];
                if (c == null) c = fillerTile(700 + row * 16 + col, false);
                blit(sheet, col, row, c);
            }
        }
    }

    // ------------------------------------------------------------------ items

    private static MarshintinePixelCanvas iconFor(int id) {
        MarshintinePixelCanvas c = MarshintineGenIconsA.icon(id);
        if (c == null) c = MarshintineGenIconsB.icon(id);
        if (c == null) c = MarshintineGenIconsC.icon(id);
        return c;
    }

    private static void buildItems(BufferedImage sheet) {
        MarshintinePixelCanvas[][] icons = new MarshintinePixelCanvas[GRID][GRID];
        for (int id = 1; id <= 102; id++) {
            MarshintinePixelCanvas c = iconFor(id);
            if (c == null) {
                System.err.println("[Marshintine] missing item icon for id " + id);
                c = fillerTile(900 + id, false);
            }
            int[] slot = MarshintineAtlasMap.itemSlot(id);
            icons[slot[0]][slot[1]] = c;
        }
        for (int row = 0; row < GRID; row++) {
            for (int col = 0; col < GRID; col++) {
                MarshintinePixelCanvas c = icons[col][row];
                if (c == null) c = fillerTile(950 + row * 16 + col, true);
                blit(sheet, col, row, c);
            }
        }
    }

    // ------------------------------------------------------------------ gui

    private static void buildGui(BufferedImage sheet) {
        for (int row = 0; row < GRID; row++) {
            for (int col = 0; col < GRID; col++) {
                MarshintinePixelCanvas c = MarshintineGenGui.widget(col, row);
                if (c == null) c = fillerTile(1300 + row * 16 + col, true);
                blit(sheet, col, row, c);
            }
        }
    }
}
