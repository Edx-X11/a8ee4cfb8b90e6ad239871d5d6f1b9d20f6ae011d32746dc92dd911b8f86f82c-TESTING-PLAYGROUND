package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL11.*;

public final class MarshintineTextureEngine {
    public static final int TILE_RES = 32; // Modern 32x32 HD voxel tiles (512x512 atlas)
    public static int loadedOverrideCount = 0;

    private static final Map<String, int[]> TILE_SLOTS = new LinkedHashMap<>();
    static {
        TILE_SLOTS.put("highland_grass_top", new int[]{0, 0});
        TILE_SLOTS.put("cairn_stone", new int[]{1, 0});
        TILE_SLOTS.put("peat_soil", new int[]{2, 0});
        TILE_SLOTS.put("grass_soil_side", new int[]{3, 0});
        TILE_SLOTS.put("rosewood_planks", new int[]{4, 0});
        TILE_SLOTS.put("slate_masonry", new int[]{6, 0});
        TILE_SLOTS.put("loch_sand", new int[]{2, 1});
        TILE_SLOTS.put("highland_gravel", new int[]{3, 1});
        TILE_SLOTS.put("rosewood_bark", new int[]{4, 1});
        TILE_SLOTS.put("rosewood_log_top", new int[]{5, 1});
        TILE_SLOTS.put("rose_crystal_ore", new int[]{0, 2});
        TILE_SLOTS.put("deep_cobalt_ore", new int[]{2, 2});
        TILE_SLOTS.put("deep_amethyst_ore", new int[]{3, 2});
        TILE_SLOTS.put("heather_foliage", new int[]{4, 3});
        TILE_SLOTS.put("heather_wool", new int[]{0, 4});
        TILE_SLOTS.put("wild_rose_bloom", new int[]{12, 0});
        TILE_SLOTS.put("loch_water", new int[]{14, 12});
        TILE_SLOTS.put("highland_lantern", new int[]{9, 6});
    }

    public static int buildModernAtlasTexture() {
        int atlasSize = 16 * TILE_RES; // 512x512 HD Atlas
        BufferedImage atlas = new BufferedImage(atlasSize, atlasSize, BufferedImage.TYPE_INT_ARGB);
        Random rng = new Random(774411L);
        loadedOverrideCount = 0;

        // 1. Generate modern 32x32 painterly micro-grain procedural tiles
        for (int ty = 0; ty < 16; ty++) {
            for (int tx = 0; tx < 16; tx++) {
                paintModernTile(atlas, tx, ty, rng);
            }
        }

        // 2. Data-driven resource pack override loader (texturepacks/default/assets/marshintine/textures/block/*.png)
        try {
            Path packDir = Paths.get("texturepacks", "default", "assets", "marshintine", "textures", "block");
            Files.createDirectories(packDir);
            Path meta = Paths.get("texturepacks", "default", "pack.mcmeta");
            if (!Files.exists(meta)) {
                Files.writeString(meta, "{\"pack\":{\"description\":\"Marshintine E_DX Rose 32x32 Data-Driven Texture Pack\",\"pack_format\":34}}\n");
            }
            for (Map.Entry<String, int[]> e : TILE_SLOTS.entrySet()) {
                Path png = packDir.resolve(e.getKey() + ".png");
                int gx = e.getValue()[0] * TILE_RES, gy = e.getValue()[1] * TILE_RES;
                if (Files.exists(png)) {
                    BufferedImage custom = ImageIO.read(png.toFile());
                    if (custom != null) {
                        loadedOverrideCount++;
                        for (int y = 0; y < TILE_RES; y++) for (int x = 0; x < TILE_RES; x++) {
                            int sx = (x * custom.getWidth()) / TILE_RES, sy = (y * custom.getHeight()) / TILE_RES;
                            atlas.setRGB(gx + x, gy + y, custom.getRGB(sx, sy));
                        }
                    }
                } else {
                    // Export default 32x32 tile so artists can easily customize any PNG
                    BufferedImage sub = atlas.getSubimage(gx, gy, TILE_RES, TILE_RES);
                    ImageIO.write(sub, "PNG", png.toFile());
                }
            }
        } catch (Exception ignored) {}

        ByteBuffer buf = BufferUtils.createByteBuffer(atlasSize * atlasSize * 4);
        for (int y = 0; y < atlasSize; y++) {
            for (int x = 0; x < atlasSize; x++) {
                int argb = atlas.getRGB(x, y);
                buf.put((byte) ((argb >> 16) & 0xFF));
                buf.put((byte) ((argb >> 8) & 0xFF));
                buf.put((byte) (argb & 0xFF));
                buf.put((byte) ((argb >> 24) & 0xFF));
            }
        }
        buf.flip();
        int texId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, atlasSize, atlasSize, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        return texId;
    }

    private static void paintModernTile(BufferedImage img, int tx, int ty, Random rng) {
        int gx = tx * TILE_RES, gy = ty * TILE_RES;
        for (int y = 0; y < TILE_RES; y++) {
            for (int x = 0; x < TILE_RES; x++) {
                int r = 148, g = 144, b = 156, a = 255;
                int wave = (int) (Math.sin(x * 0.45 + ty) * 6 + Math.cos(y * 0.45 + tx) * 6);
                int grain = rng.nextInt(15) - 7 + wave;

                if (tx == 0 && ty == 0) { // Lush Highland Grass Top (32x32 fine heather blades)
                    int blade = ((x * 3 + y * 5) % 7 == 0) ? 14 : 0;
                    r = 212 + grain + blade; g = 228 + grain + blade; b = 216 + grain;
                } else if (tx == 1 && ty == 0) { // Layered Cairn Stone
                    int strata = (y % 8 == 0) ? -14 : 0;
                    r = 132 + grain + strata; g = 130 + grain + strata; b = 142 + grain + strata;
                } else if (tx == 2 && ty == 0) { // Rich Highland Peat Soil
                    r = 118 + grain; g = 84 + grain; b = 62 + grain;
                } else if (tx == 3 && ty == 0) { // Grass Overhang on Peat Soil
                    if (y < 6 + ((x * 7) % 4)) { r = 214 + grain; g = 228 + grain; b = 218 + grain; }
                    else { r = 118 + grain; g = 84 + grain; b = 62 + grain; }
                } else if (tx == 4 && ty == 0) { // Beveled Rosewood Planks
                    boolean seam = (y % 8 == 0) || (x == 0 && (y / 8) % 2 == 0) || (x == 16 && (y / 8) % 2 == 1);
                    int wood = (int) (Math.sin(x * 0.25 + (y / 8) * 1.7) * 9);
                    r = (seam ? 112 : 178) + grain / 2 + wood; g = (seam ? 76 : 126) + grain / 2 + wood; b = (seam ? 60 : 92) + grain / 2;
                } else if (tx == 6 && ty == 0) { // Beveled Highland Slate Bricks
                    boolean mortar = (y % 8 == 0) || ((x + (y / 8) * 8) % 16 == 0);
                    r = mortar ? 86 : (124 + grain); g = mortar ? 84 : (122 + grain); b = mortar ? 96 : (136 + grain);
                } else if (tx == 2 && ty == 1) { // Silky Loch Sand
                    r = 224 + grain / 2; g = 212 + grain / 2; b = 172 + grain / 2;
                } else if (tx == 4 && ty == 1) { // Deep Furrowed Rosewood Bark
                    int ridge = (x % 4 == 0) ? -18 : 8;
                    r = 96 + ridge + grain / 2; g = 66 + ridge + grain / 2; b = 54 + ridge / 2;
                } else if (tx == 0 && ty == 2) { // Faceted E_DX Rose Crystal Ore
                    boolean gem = Math.hypot(x - 10, y - 10) < 4.5 || Math.hypot(x - 22, y - 21) < 4.2 || Math.hypot(x - 19, y - 9) < 3.0;
                    r = gem ? 248 : (130 + grain); g = gem ? 118 : (128 + grain); b = gem ? 186 : (140 + grain);
                } else if (tx == 2 && ty == 2) { // Deep Highland Cobalt Ore
                    boolean gem = Math.hypot(x - 11, y - 12) < 4.5 || Math.hypot(x - 21, y - 20) < 4.2;
                    r = gem ? 64 : (112 + grain); g = gem ? 148 : (112 + grain); b = gem ? 246 : (126 + grain);
                } else if (tx == 3 && ty == 2) { // Deep Amethyst Ore
                    boolean gem = Math.hypot(x - 10, y - 20) < 4.5 || Math.hypot(x - 22, y - 11) < 4.5;
                    r = gem ? 198 : (112 + grain); g = gem ? 102 : (112 + grain); b = gem ? 245 : (126 + grain);
                } else if (tx == 4 && ty == 3) { // Airy Botanical Foliage
                    boolean hole = ((x * 5 + y * 3) % 11 == 0);
                    a = hole ? 0 : 255;
                    r = 210 + grain; g = 226 + grain; b = 214 + grain;
                } else if (tx == 12 && ty == 0) { // Wild Rose Cross Billboard
                    double d = Math.hypot(x - 16, y - 11);
                    if (d < 6.5) { r = 246; g = 114; b = 182; a = 255; }
                    else if (Math.abs(x - 16) <= 1 && y >= 15) { r = 74; g = 168; b = 88; a = 255; }
                    else { a = 0; }
                } else if (tx == 14 && ty == 12) { // Translucent Loch Water
                    r = 72 + wave; g = 168 + wave; b = 226 + wave; a = 210;
                } else {
                    r += grain; g += grain; b += grain;
                }
                int argb = ((a & 0xFF) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
                img.setRGB(gx + x, gy + y, argb);
            }
        }
    }

    public static int buildModernItemsTexture() {
        int atlasSize = 16 * TILE_RES; // 512x512 HD Item Atlas
        BufferedImage img = new BufferedImage(atlasSize, atlasSize, BufferedImage.TYPE_INT_ARGB);
        try {
            Path itemDir = Paths.get("texturepacks", "default", "assets", "marshintine", "textures", "item");
            Files.createDirectories(itemDir);
            Path sheetPng = itemDir.resolve("items_sheet.png");
            if (Files.exists(sheetPng)) {
                BufferedImage sheet = ImageIO.read(sheetPng.toFile());
                if (sheet != null) {
                    for (int y = 0; y < atlasSize; y++) for (int x = 0; x < atlasSize; x++) {
                        img.setRGB(x, y, sheet.getRGB((x * sheet.getWidth()) / atlasSize, (y * sheet.getHeight()) / atlasSize));
                    }
                    loadedOverrideCount++;
                }
            }
        } catch (Exception ignored) {}

        // Crisp 32x32 painterly outlined fallback sprites for tools, gems, ingots, relics & foods
        for (int ty = 0; ty < 16; ty++) {
            for (int tx = 0; tx < 16; tx++) {
                int gx = tx * TILE_RES, gy = ty * TILE_RES;
                if (((img.getRGB(gx + 16, gy + 16) >> 24) & 0xFF) != 0) continue;
                paintModernItemTile(img, tx, ty);
            }
        }

        ByteBuffer buf = BufferUtils.createByteBuffer(atlasSize * atlasSize * 4);
        for (int y = 0; y < atlasSize; y++) for (int x = 0; x < atlasSize; x++) {
            int argb = img.getRGB(x, y);
            buf.put((byte) ((argb >> 16) & 0xFF)); buf.put((byte) ((argb >> 8) & 0xFF));
            buf.put((byte) (argb & 0xFF)); buf.put((byte) ((argb >> 24) & 0xFF));
        }
        buf.flip();
        int texId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, atlasSize, atlasSize, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        return texId;
    }

    private static void paintModernItemTile(BufferedImage img, int tx, int ty) {
        int gx = tx * TILE_RES, gy = ty * TILE_RES;
        int cr = 245, cg = 115, cb = 184; // E_DX Rose default
        if (tx == 2 && ty == 6) { cr = 72; cg = 162; cb = 248; }       // Cobalt Vein Hammer
        else if (tx == 2 && ty == 5) { cr = 198; cg = 110; cb = 246; } // Amethyst Excavator
        else if (tx == 2 && ty == 4) { cr = 248; cg = 156; cb = 186; } // Rose Gold Cleaver
        else if (tx == 7 && ty == 2) { cr = 248; cg = 176; cb = 168; } // Rose Gold Ingot
        else if (tx == 7 && ty == 3) { cr = 250; cg = 128; cb = 194; } // Rose Gold Vitality Charm
        else if (tx == 10 && ty == 2) { cr = 132; cg = 72; cb = 168; } // Infernal Loot Bag
        else if (tx == 10 && ty == 0) { cr = 236; cg = 58; cb = 96; }  // Highland Apple / Roseberries

        boolean isTool = (ty >= 4 && ty <= 7 && tx <= 3);
        for (int y = 0; y < TILE_RES; y++) for (int x = 0; x < TILE_RES; x++) {
            int a = 0, r = cr, g = cg, b = cb;
            if (isTool) {
                // Diagonal wooden handle + outlined metallic head
                if (Math.abs((TILE_RES - 1 - x) - y) <= 1 && x >= 5 && x <= 20 && y >= 11 && y <= 26) {
                    a = 255; r = 148; g = 98; b = 62;
                }
                double headDist = Math.hypot(x - 22, y - 9);
                if (headDist < 6.8) {
                    a = 255;
                    boolean edge = headDist > 5.2;
                    r = edge ? 42 : Math.min(255, cr + (24 - x) * 4);
                    g = edge ? 34 : Math.min(255, cg + (24 - x) * 4);
                    b = edge ? 48 : Math.min(255, cb + (24 - x) * 4);
                }
            } else {
                // Outlined beveled gem / ingot / relic silhouette
                double d = Math.hypot(x - 16, y - 16);
                if (d < 9.5) {
                    a = 255;
                    boolean outline = d > 7.8;
                    boolean highlight = (x + y < 26);
                    r = outline ? 44 : Math.min(255, cr + (highlight ? 26 : -14));
                    g = outline ? 36 : Math.min(255, cg + (highlight ? 26 : -14));
                    b = outline ? 50 : Math.min(255, cb + (highlight ? 26 : -14));
                }
            }
            img.setRGB(gx + x, gy + y, ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
        }
    }
    public static int buildModernWidgetsTexture() {
        int texSize = 384; // Exact 12x12 grid at 32x32 per tile matching your widgets.png sheet
        BufferedImage img = new BufferedImage(texSize, texSize, BufferedImage.TYPE_INT_ARGB);
        boolean loadedSheet = false;

        try {
            Path guiDir = Paths.get("texturepacks", "default", "assets", "marshintine", "textures", "gui");
            Files.createDirectories(guiDir);
            Path widgetsPng = guiDir.resolve("widgets.png");
            if (!Files.exists(widgetsPng)) {
                widgetsPng = guiDir.resolve("gui_sheet.png");
            }
            if (Files.exists(widgetsPng)) {
                BufferedImage sheet = ImageIO.read(widgetsPng.toFile());
                if (sheet != null) {
                    int copyW = Math.min(texSize, sheet.getWidth());
                    int copyH = Math.min(texSize, sheet.getHeight());
                    for (int y = 0; y < copyH; y++) {
                        for (int x = 0; x < copyW; x++) {
                            img.setRGB(x, y, sheet.getRGB(x, y));
                        }
                    }
                    loadedSheet = true;
                    loadedOverrideCount++;
                }
            }
        } catch (Exception ignored) {}

        // Crisp procedural fallback for 10-stage break cracks, HUD hearts/armor, and hotbar slots
        if (!loadedSheet) {
            paintDefaultWidgets(img);
        }

        ByteBuffer buf = BufferUtils.createByteBuffer(texSize * texSize * 4);
        for (int y = 0; y < texSize; y++) {
            for (int x = 0; x < texSize; x++) {
                int argb = img.getRGB(x, y);
                buf.put((byte) ((argb >> 16) & 0xFF));
                buf.put((byte) ((argb >> 8) & 0xFF));
                buf.put((byte) (argb & 0xFF));
                buf.put((byte) ((argb >> 24) & 0xFF));
            }
        }
        buf.flip();

        int texId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, texSize, texSize, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        return texId;
    }

    private static void paintDefaultWidgets(BufferedImage img) {
        // Row 0 (cols 0..9): 10-stage block break cracks
        for (int stage = 1; stage <= 9; stage++) {
            int gx = stage * TILE_RES;
            int branches = stage * 2;
            for (int b = 0; b < branches; b++) {
                double angle = (b * Math.PI * 2.0) / branches + (stage * 0.35);
                int len = 4 + stage * 2;
                for (int r = 1; r <= len; r++) {
                    int px = clamp(16 + (int) Math.round(Math.cos(angle) * r));
                    int py = clamp(16 + (int) Math.round(Math.sin(angle) * r));
                    img.setRGB(gx + px, py, 0xCC1E1A24);
                }
            }
        }

        // Row 1: Empty heart (col 0), Half heart (col 1), Full Rose heart (col 2), Shield (col 4)
        for (int col = 0; col <= 2; col++) {
            int gx = col * TILE_RES, gy = TILE_RES;
            for (int y = 6; y < 28; y++) {
                for (int x = 4; x < 28; x++) {
                    double nx = (x - 16) / 10.0;
                    double ny = (15 - y) / 10.0;
                    double eq = Math.pow(nx * nx + ny * ny - 0.65, 3) - nx * nx * ny * ny * ny;
                    if (eq <= 0.0) {
                        boolean border = eq > -0.14;
                        boolean filled = (col == 2) || (col == 1 && x <= 16);
                        int argb = border ? 0xFF281E30 : (filled ? 0xFFF564A8 : 0xFF3E344A);
                        img.setRGB(gx + x, gy + y, argb);
                    }
                }
            }
        }

        paintPainterlyExtendedWidgets(img);
        // Row 2: 9-slot Hotbar strip (cols 0..8) & Pink Glow Selector Frame (col 9)
        for (int slot = 0; slot < 9; slot++) {
            int gx = slot * TILE_RES, gy = 2 * TILE_RES;
            for (int y = 0; y < TILE_RES; y++) {
                for (int x = 0; x < TILE_RES; x++) {
                    boolean edge = (x < 2 || x >= TILE_RES - 2 || y < 2 || y >= TILE_RES - 2);
                    img.setRGB(gx + x, gy + y, edge ? 0xFF2B2436 : 0xFF3D344A);
                }
            }
        }
        int selX = 9 * TILE_RES, selY = 2 * TILE_RES;
        for (int y = 0; y < TILE_RES; y++) {
            for (int x = 0; x < TILE_RES; x++) {
                boolean outer = (x < 3 || x >= TILE_RES - 3 || y < 3 || y >= TILE_RES - 3);
                if (outer) {
                    img.setRGB(selX + x, selY + y, 0xFFFF88CC);
                }
            }
        }
    }
    public static void exportDefaultSheetsIfMissing(BufferedImage terrainImg, BufferedImage itemsImg, BufferedImage widgetsImg) {
        try {
            if (terrainImg != null) {
                Path p = Paths.get("texturepacks", "default", "assets", "marshintine", "textures", "block", "terrain_sheet.png");
                Files.createDirectories(p.getParent());
                if (!Files.exists(p)) ImageIO.write(terrainImg, "PNG", p.toFile());
            }
            if (itemsImg != null) {
                Path p = Paths.get("texturepacks", "default", "assets", "marshintine", "textures", "item", "items_sheet.png");
                Files.createDirectories(p.getParent());
                if (!Files.exists(p)) ImageIO.write(itemsImg, "PNG", p.toFile());
            }
            if (widgetsImg != null) {
                Path p = Paths.get("texturepacks", "default", "assets", "marshintine", "textures", "gui", "widgets.png");
                Files.createDirectories(p.getParent());
                if (!Files.exists(p)) ImageIO.write(widgetsImg, "PNG", p.toFile());
            }
        } catch (Exception ignored) {}
    }

    private static void paintPainterlyExtendedWidgets(BufferedImage img) {
        // Row 1 extra HUD icons matching your GUI sheet:
        // Col 3: Poison/Wither Heart, Col 4: Gold/Rose Shield, Col 5: Broken Shield,
        // Col 6-8: Air Bubbles (Full, Popping, Empty), Col 9: Roast Drumstick, Col 10: Rose Pearl
        drawShieldIcon(img, 4 * TILE_RES, TILE_RES, false);
        drawShieldIcon(img, 5 * TILE_RES, TILE_RES, true);
        drawBubbleIcon(img, 6 * TILE_RES, TILE_RES, 0);
        drawBubbleIcon(img, 7 * TILE_RES, TILE_RES, 1);
        drawBubbleIcon(img, 8 * TILE_RES, TILE_RES, 2);
        drawDrumstickIcon(img, 9 * TILE_RES, TILE_RES);
        drawRosePearlIcon(img, 10 * TILE_RES, TILE_RES);

        // Row 2 cols 10-12: Crosshair variants (+, dotted +, target reticle)
        int[] crossCols = {10, 11, 12};
        for (int idx = 0; idx < crossCols.length; idx++) {
            int gx = crossCols[idx] * TILE_RES, gy = 2 * TILE_RES;
            for (int i = 7; i <= 24; i++) {
                if (idx == 1 && (i % 3 == 0)) continue;
                img.setRGB(gx + 16, gy + i, 0xFF282034);
                img.setRGB(gx + 15, gy + i, 0xFFF8EFF6);
                img.setRGB(gx + i, gy + 16, 0xFF282034);
                img.setRGB(gx + i, gy + 15, 0xFFF8EFF6);
            }
            if (idx == 2) {
                for (int a = 0; a < 360; a += 10) {
                    double rad = Math.toRadians(a);
                    int rx = clamp(16 + (int) Math.round(Math.cos(rad) * 9));
                    int ry = clamp(16 + (int) Math.round(Math.sin(rad) * 9));
                    img.setRGB(gx + rx, gy + ry, 0xFFF572B5);
                }
            }
        }

        // Row 3 cols 0-4: Furnace/Kiln Progress Arrows & Campfire/Kiln Flame (Unlit & Rose-Lit)
        for (int step = 0; step < 3; step++) {
            int gx = step * TILE_RES, gy = 3 * TILE_RES;
            int fillX = (step == 0) ? 0 : (step == 1 ? 16 : 28);
            for (int y = 11; y <= 20; y++) {
                for (int x = 4; x <= 26; x++) {
                    boolean inShaft = (y >= 13 && y <= 18 && x <= 18);
                    boolean inHead = (x > 18 && Math.abs(y - 16) <= (27 - x) / 2);
                    if (inShaft || inHead) {
                        boolean lit = (x <= fillX);
                        img.setRGB(gx + x, gy + y, lit ? 0xFFF572B5 : 0xFF3E354B);
                    }
                }
            }
        }
        for (int lit = 0; lit <= 1; lit++) {
            int gx = (3 + lit) * TILE_RES, gy = 3 * TILE_RES;
            for (int y = 8; y < 27; y++) {
                for (int x = 8; x < 24; x++) {
                    double d = Math.hypot((x - 16) * 1.1, (y - 19) * 0.85);
                    if (d < 8.5) {
                        int c = (lit == 0) ? 0xFF2E2738 : (d < 4.2 ? 0xFFFFD8EC : 0xFFF564A8);
                        img.setRGB(gx + x, gy + y, c);
                    }
                }
            }
        }

        // Row 8 cols 0-4: Status Effect Badges (Sword Attack, Hearts Regen, Night Vision Eye, Poison, Rose Charm)
        int[] badgeColors = {0xFFE86A8C, 0xFFF572B5, 0xFF6AB8F8, 0xFF68D46E, 0xFFD884F8};
        for (int b = 0; b < badgeColors.length; b++) {
            int gx = b * 18, gy = 8 * TILE_RES;
            for (int y = 0; y < 18; y++) {
                for (int x = 0; x < 18; x++) {
                    boolean border = (x == 0 || x == 17 || y == 0 || y == 17);
                    boolean innerGlyph = (x >= 6 && x <= 11 && y >= 6 && y <= 11);
                    img.setRGB(gx + x, gy + y, border ? 0xFF282032 : (innerGlyph ? badgeColors[b] : 0xFF3E344A));
                }
            }
        }
    }

    private static void drawShieldIcon(BufferedImage img, int gx, int gy, boolean broken) {
        for (int y = 5; y < 28; y++) {
            int halfW = (y < 18) ? 10 : Math.max(1, 10 - (y - 17));
            for (int x = 16 - halfW; x <= 16 + halfW; x++) {
                if (broken && Math.abs((x - 14) - (y - 14) / 2) <= 1) continue;
                boolean rim = (x == 16 - halfW || x == 16 + halfW || y == 5 || y == 27);
                int c = rim ? 0xFF2B2236 : (broken ? 0xFF6C647A : 0xFFF2B86B);
                img.setRGB(gx + x, gy + y, c);
            }
        }
    }

    private static void drawBubbleIcon(BufferedImage img, int gx, int gy, int state) {
        for (int y = 6; y < 26; y++) {
            for (int x = 6; x < 26; x++) {
                double d = Math.hypot(x - 16, y - 16);
                if (d <= 9.5) {
                    if (state == 2 && d < 7.5) continue;
                    if (state == 1 && x > 18 && y < 15) continue;
                    boolean rim = d > 7.8;
                    int c = rim ? 0xFF3A78B8 : (x < 14 && y < 14 ? 0xFFE8F8FF : 0xFF98D8FF);
                    img.setRGB(gx + x, gy + y, c);
                }
            }
        }
    }

    private static void drawDrumstickIcon(BufferedImage img, int gx, int gy) {
        for (int y = 6; y < 26; y++) {
            for (int x = 6; x < 26; x++) {
                double meat = Math.hypot(x - 13, y - 13);
                boolean bone = (x >= 17 && y >= 17 && Math.abs(x - y) <= 2 && x <= 24);
                if (meat <= 6.5) {
                    img.setRGB(gx + x, gy + y, meat > 5.0 ? 0xFF3A221C : 0xFFC87444);
                } else if (bone) {
                    img.setRGB(gx + x, gy + y, 0xFFF4EAD8);
                }
            }
        }
    }

    private static void drawRosePearlIcon(BufferedImage img, int gx, int gy) {
        for (int y = 6; y < 26; y++) {
            for (int x = 6; x < 26; x++) {
                double d = Math.hypot(x - 16, y - 16);
                if (d <= 9.0) {
                    boolean rim = d > 7.4;
                    int c = rim ? 0xFF342238 : (d < 4.5 ? 0xFFFFC4E4 : 0xFFF572B5);
                    img.setRGB(gx + x, gy + y, c);
                }
            }
        }
    }
    // Exact (col, row) lookup on your 16x16 terrain_sheet.png (2nd image)
    public static int[] getTerrainSheetTile(int blockId) {
        switch (blockId) {
            case 3:  return new int[]{0, 0};  // Stone
            case 2:  return new int[]{2, 0};  // Dirt
            case 1:  return new int[]{3, 0};  // Grass
            case 10: return new int[]{4, 0};  // Planks
            case 66: return new int[]{5, 0};  // Slate Wall / Stone Brick
            case 7:  return new int[]{8, 0};  // Rose Crystal Block
            case 4:  return new int[]{4, 1};  // Highland Log (bark)
            case 27: return new int[]{10, 1}; // Chest
            case 83: return new int[]{0, 2};  // Deep Cobalt / Gold-Cobalt Ore
            case 84: return new int[]{1, 2};  // Deep Amethyst / Rose Ore
            case 48: return new int[]{3, 2};  // Enchanting / Bookshelf Table
            case 94: return new int[]{4, 2};  // Lush Cave Moss Cobble
            case 39: return new int[]{13, 3}; // Rose Kiln (lit)
            case 88: return new int[]{14, 3}; // Tinker Station
            case 45: return new int[]{2, 4};  // Ice
            case 95: return new int[]{5, 4};  // Glowing Cave Lichen
            case 99: return new int[]{9, 4};  // Loch Sugar Reeds
            case 13: return new int[]{0, 5};  // Rose Torch
            case 65: return new int[]{3, 5};  // Timber Fence
            case 100: return new int[]{8, 5}; // Heather Fern
            case 5:  return new int[]{15, 7}; // Highland Leaves
            case 30: return new int[]{1, 8};  // Heather Wool (red/rose)
            case 97: return new int[]{2, 8};  // Cherry Blossom / Rose Wool
            case 101: return new int[]{12, 11}; // Highland Berry Bush
            case 6:  return new int[]{13, 11}; // Loch Water
            case 42: return new int[]{13, 14}; // Magma
            default: return new int[]{blockId % 16, (blockId / 16) % 16};
        }
    }

    // Exact (col, row) lookup on your 16x16 items_sheet.png (1st image)
    public static int[] getItemSheetTile(int itemId) {
        switch (itemId) {
            case 12: return new int[]{1, 0};  // Sticks
            case 85: return new int[]{3, 0};  // Cobalt Ingot
            case 15: return new int[]{4, 0};  // Stone Pickaxe
            case 16: return new int[]{5, 0};  // Stone Axe
            case 17: return new int[]{6, 0};  // Stone Shovel
            case 89: return new int[]{8, 0};  // Cobalt / Rose Vein Hammer & Pick
            case 90: return new int[]{10, 0}; // Amethyst Excavator
            case 91: return new int[]{13, 0}; // Rose Gold Cleaver
            case 86: return new int[]{0, 2};  // Highland Amethyst Cluster
            case 87: return new int[]{1, 2};  // Rose Gem / Ingot
            case 102: return new int[]{9, 2}; // Sweet Roseberries
            case 82: return new int[]{0, 3};  // Highland Lantern
            case 76: return new int[]{2, 3};  // Empty Bucket
            case 77: return new int[]{3, 3};  // Water Bucket
            case 46: return new int[]{8, 3};  // Fresh Loch Trout
            case 24: return new int[]{12, 3}; // Highland Apple
            case 78: return new int[]{5, 4};  // Compass
            case 40: return new int[]{7, 4};  // Paper / Scroll
            case 79: return new int[]{0, 5};  // Shears
            case 81: return new int[]{7, 5};  // Spyglass
            case 93: return new int[]{2, 10}; // Rose Gold Vitality Charm
            case 92: return new int[]{0, 11}; // Infernal Loot Bag
            case 41: return new int[]{1, 11}; // Quark Backpack / Bedroll
            default: return new int[]{itemId % 16, (itemId / 16) % 16};
        }
    }
    public static void generateAndSaveAllThreeSheets() {
        try {
            Path base = Paths.get("texturepacks", "default", "assets", "marshintine", "textures");
            Path blockPath = base.resolve("block").resolve("terrain_sheet.png");
            Path itemPath = base.resolve("item").resolve("items_sheet.png");
            Path guiPath = base.resolve("gui").resolve("widgets.png");
            Files.createDirectories(blockPath.getParent());
            Files.createDirectories(itemPath.getParent());
            Files.createDirectories(guiPath.getParent());

            if (!Files.exists(blockPath)) {
                BufferedImage tImg = buildProceduralTerrainSheet();
                /* CUSTOM_ATLAS_LOCK */ if (!blockPath.toFile().exists()) ImageIO.write(tImg, "PNG", blockPath.toFile());
            }
            if (!Files.exists(itemPath)) {
                BufferedImage iImg = buildProceduralItemsSheet();
                ImageIO.write(iImg, "PNG", itemPath.toFile());
            }
            if (!Files.exists(guiPath)) {
                BufferedImage wImg = new BufferedImage(384, 384, BufferedImage.TYPE_INT_ARGB);
                paintDefaultWidgets(wImg);
                ImageIO.write(wImg, "PNG", guiPath.toFile());
            }
        } catch (Exception ignored) {}
    }

    public static BufferedImage buildProceduralTerrainSheet() {
        int size = 16 * TILE_RES; // 512x512 (16x16 grid of 32x32 tiles)
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        java.util.Random rng = new java.util.Random(42019L);

        // Paint rich 32x32 painterly tiles across all 16x16 slots
        for (int ty = 0; ty < 16; ty++) {
            for (int tx = 0; tx < 16; tx++) {
                int gx = tx * TILE_RES, gy = ty * TILE_RES;
                int baseR = 118, baseG = 122, baseB = 132;
                boolean outlined = true;

                if (tx == 3 && ty == 0) { baseR = 96; baseG = 158; baseB = 82; }         // Grass
                else if (tx == 2 && ty == 0) { baseR = 126; baseG = 92; baseB = 64; }    // Dirt
                else if (tx == 4 && ty == 0) { baseR = 168; baseG = 122; baseB = 76; }   // Planks
                else if (tx == 5 && ty == 0) { baseR = 104; baseG = 114; baseB = 112; }  // Mossy/Slate Brick
                else if (tx == 8 && ty == 0) { baseR = 242; baseG = 108; baseB = 178; }  // Rose Crystal
                else if (tx == 4 && ty == 1) { baseR = 94; baseG = 72; baseB = 54; }     // Highland Log
                else if (tx == 10 && ty == 1) { baseR = 156; baseG = 108; baseB = 62; }  // Chest
                else if (tx == 0 && ty == 2) { baseR = 88; baseG = 148; baseB = 228; }   // Deep Cobalt Ore
                else if (tx == 1 && ty == 2) { baseR = 188; baseG = 96; baseB = 232; }   // Deep Amethyst Ore
                else if (tx == 4 && ty == 2) { baseR = 86; baseG = 146; baseB = 78; }    // Lush Cave Moss
                else if (tx == 13 && ty == 3) { baseR = 238; baseG = 96; baseB = 168; }  // Rose Kiln (lit)
                else if (tx == 2 && ty == 4) { baseR = 158; baseG = 212; baseB = 246; }  // Ice
                else if (tx == 5 && ty == 4) { baseR = 96; baseG = 216; baseB = 148; }   // Glowing Lichen
                else if (tx == 1 && ty == 8) { baseR = 184; baseG = 58; baseB = 88; }    // Heather Wool
                else if (tx == 2 && ty == 8) { baseR = 245; baseG = 132; baseB = 192; }  // Cherry Blossom Wool
                else if (tx == 15 && ty == 7) { baseR = 76; baseG = 138; baseB = 72; }   // Highland Leaves
                else if (tx == 13 && ty == 11) { baseR = 84; baseG = 148; baseB = 236; outlined = false; } // Loch Water
                else if (tx == 13 && ty == 14) { baseR = 232; baseG = 94; baseB = 42; outlined = false; }  // Magma

                for (int y = 0; y < TILE_RES; y++) {
                    for (int x = 0; x < TILE_RES; x++) {
                        int n = rng.nextInt(25) - 12;
                        boolean mortar = outlined && ((x == 0 || y == 0) || ((y == 16) && ((x + (ty * 7)) % 16 == 0)));
                        int r = clamp(mortar ? baseR - 36 : baseR + n);
                        int g = clamp(mortar ? baseG - 36 : baseG + n);
                        int b = clamp(mortar ? baseB - 32 : baseB + n);

                        // Grass turf top cap on (3,0)
                        if (tx == 3 && ty == 0 && y > 9) {
                            r = clamp(124 + n); g = clamp(90 + n); b = clamp(62 + n);
                        }
                        // Embedded crystal / ore flecks on (0,2), (1,2), (8,0)
                        if ((tx == 0 && ty == 2) || (tx == 1 && ty == 2) || (tx == 8 && ty == 0)) {
                            double d = Math.hypot((x % 12) - 6, (y % 12) - 6);
                            if (d < 3.2) {
                                r = (tx == 0) ? 92 : (tx == 1 ? 214 : 255);
                                g = (tx == 0) ? 186 : (tx == 1 ? 128 : 164);
                                b = (tx == 0) ? 255 : (tx == 1 ? 250 : 218);
                            }
                        }
                        int alpha = (tx == 13 && ty == 11) ? 215 : 255;
                        img.setRGB(gx + x, gy + y, ((alpha & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
                    }
                }
            }
        }
        return img;
    }
    public static BufferedImage buildProceduralItemsSheet() {
        int size = 16 * TILE_RES;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int ty = 0; ty < 16; ty++) {
            for (int tx = 0; tx < 16; tx++) {
                paintModernItemTile(img, tx, ty);
            }
        }
        return img;
    }
    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
}