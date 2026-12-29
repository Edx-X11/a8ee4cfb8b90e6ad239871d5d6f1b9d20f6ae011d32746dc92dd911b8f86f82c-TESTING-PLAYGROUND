package xyz.etworks.marshintine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** v0.1.199 Marshintine Development Art: names for every picture, the export, and resource packs replacing any picture. */
public class V01199ArtPackTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static BufferedImage solid(int s, int argb) { BufferedImage b = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB); for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) b.setRGB(x, y, argb); return b; }

    public static void main(String[] args) throws Exception {
        MarshintineItemRegistry.get(1);
        check("safe names", MarshintineArtPack.safe("marshintine:Iron Lantern!").equals("iron_lantern") && MarshintineArtPack.safe("???").equals("unnamed"));
        Map<String, int[]> blocks = MarshintineArtPack.blockNames(), items = MarshintineArtPack.itemNames();
        check("hundreds of named block pictures", blocks.size() > 250);
        check("a block with different faces gets _top, _side and _bottom", blocks.containsKey("alder_log_top") && blocks.containsKey("alder_log_side"));
        check("one picture per tile: no two names point at the same tile", blocks.values().stream().map(c -> c[0] + "," + c[1]).distinct().count() == blocks.size());
        check("every item with an icon is named", items.containsKey("iron_lantern") && items.containsKey("command_core") && items.size() >= MarshintineItemRegistry.all().size() - 50);
        /* replacing pictures in memory */
        int cell = 64, w = 16 * cell; int[] px = new int[w * cell * 64];
        Path root = Files.createTempDirectory("art"), pack = root.resolve("resourcepacks/a_test/marshintine/textures");
        Files.createDirectories(pack.resolve("blocks")); Files.createDirectories(pack.resolve("items"));
        String bn = blocks.keySet().iterator().next(); int[] bc = blocks.get(bn);
        ImageIO.write(solid(16, 0xFFFF0000), "PNG", pack.resolve("blocks/" + bn + ".png").toFile());
        ImageIO.write(solid(128, 0xFF00FF00), "PNG", pack.resolve("blocks/cell_3_40.png").toFile());
        ImageIO.write(solid(8, 0xFF0000FF), "PNG", pack.resolve("blocks/not_a_real_block.png").toFile());
        int n = MarshintineArtPack.applyTerrain(px, w, root);
        check("a pack replaces a block picture by name (a 16 px picture fills a 64 px tile)", n == 2 && px[(bc[1] * cell + 31) * w + bc[0] * cell + 31] == 0xFFFF0000 && px[(bc[1] * cell + 63) * w + bc[0] * cell + 63] == 0xFFFF0000);
        check("and by cell, shrinking a 128 px picture", px[(40 * cell + 10) * w + 3 * cell + 10] == 0xFF00FF00);
        check("unknown names are ignored", px[0] == 0 || bc[0] == 0 && bc[1] == 0);
        /* a later pack wins */
        Path pack2 = root.resolve("resourcepacks/b_later/marshintine/textures/blocks"); Files.createDirectories(pack2);
        ImageIO.write(solid(16, 0xFF123456), "PNG", pack2.resolve(bn + ".png").toFile());
        MarshintineArtPack.applyTerrain(px, w, root);
        check("packs load in name order: the later one wins", px[(bc[1] * cell + 5) * w + bc[0] * cell + 5] == 0xFF123456);
        /* zipped packs */
        Path z = root.resolve("resourcepacks/c_zip.zip");
        try (var fs = FileSystems.newFileSystem(z, Map.of("create", "true"))) { Path d = fs.getPath("/marshintine/textures/blocks"); Files.createDirectories(d); try (var o = Files.newOutputStream(d.resolve(bn + ".png"))) { ImageIO.write(solid(16, 0xFF654321), "PNG", o); } }
        MarshintineArtPack.applyTerrain(px, w, root);
        check("zipped packs work too", px[(bc[1] * cell + 5) * w + bc[0] * cell + 5] == 0xFF654321);
        /* items: a sheet icon */
        int[] ipx = new int[w * cell * 64]; String in = null; int[] ic = null;
        for (Map.Entry<String, int[]> e : items.entrySet()) if (!MarshintineAtlasMap.onIconPage(e.getValue()[1])) { in = e.getKey(); ic = e.getValue(); break; }
        ImageIO.write(solid(32, 0xFFABCDEF), "PNG", pack.resolve("items/" + in + ".png").toFile());
        MarshintineArtPack.applyItems(ipx, w, root);
        check("a pack replaces an item icon", ipx[(ic[1] * cell + 7) * w + ic[0] * cell + 7] == 0xFFABCDEF);
        int[] lc = items.get("iron_lantern");
        ImageIO.write(solid(32, 0xFF778899), "PNG", pack.resolve("items/iron_lantern.png").toFile());
        MarshintineArtPack.applyItems(ipx, w, root);
        check("and icon-page items too", !MarshintineAtlasMap.onIconPage(lc[1]) || MarshintineIconPages.pixel(lc[2], 5, 5) == 0xFF778899);
        BufferedImage half = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB); half.setRGB(0, 0, 0xFFFFFFFF); half.setRGB(1, 0, 0xFF000000); half.setRGB(0, 1, 0x00000000); half.setRGB(1, 1, 0x00000000);
        int[] one = new int[16]; MarshintineArtPack.blit(one, 16, 0, 0, half);
        check("shrinking averages colour by opacity (a clear pixel doesn't darken)", (one[0] >>> 24) > 0 && (one[0] & 0xFF) == 0x7F);
        String app = src("MarshintineGameApp.java");
        check("hooked in after the game paints its sheets, in memory only", app.contains("MarshintineArtPack.applyTerrain(pixels, w,") && app.contains("MarshintineArtPack.applyItems(pixels, w,") && !src("MarshintineArtPack.java").contains("terrain_atlas.png\").toFile(), \"PNG\""));
        check("/artpack export exists", src("SlashCommandSystem.java").contains("case \"artpack\""));

        System.out.println("V01199ArtPackTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01199 ART PACK CHECKS PASSED");
        System.exit(0);
    }
}
